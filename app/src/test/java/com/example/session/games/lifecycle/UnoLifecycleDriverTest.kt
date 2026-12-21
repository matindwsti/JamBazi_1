package com.example.session.games.lifecycle

import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.uno.UnoBinaryCodec
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCommand
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoDealGenerator
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoMode
import com.example.game.uno.UnoPhase
import com.example.game.uno.UnoStateMachine
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.ProposalResult
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import com.example.session.games.SessionBotCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnoLifecycleDriverTest {

    private class DeterministicRandom(private var seed: Long) : SecurityRandom {
        override fun nextBytes(size: Int): ByteArray {
            val out = ByteArray(size)
            for (i in 0 until size) {
                seed = seed * 6364136223846793005L + 1442695040888963407L
                out[i] = ((seed ushr 24) and 0xFFL).toByte()
            }
            return out
        }
    }

    private val roomId = RoomId("room-uno-driver")
    private val dealerId = PlayerId("human-dealer")
    private val botId = BotPlayerCatalog.catalog[0].playerId
    private val sealer = HpkeHiddenStateSealerHook()

    private fun participantsMap(
        p1: PlayerId = dealerId,
        p2: PlayerId = botId
    ): Map<PlayerId, GameParticipantSnapshot> = linkedMapOf(
        p1 to GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
        p2 to GameParticipantSnapshot(p2, "ربات", 2L, ParticipantStatus.ACTIVE)
    )

    private fun sessionContext(
        participants: Map<PlayerId, GameParticipantSnapshot>,
        logIndex: Long = 1L
    ): GameSessionContext = GameSessionContext(
        roomId = roomId,
        governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
        humanHostPlayerId = dealerId,
        participants = participants,
        logIndex = logIndex,
        logTerm = 1L
    )

    private fun newStateMachine(
        config: UnoConfig = UnoConfig(mode = UnoMode.PARTY_STACKING, targetWinScore = 0, turnTimerSeconds = 15),
        p1: PlayerId = dealerId,
        p2: PlayerId = botId
    ): UnoStateMachine {
        val parts = participantsMap(p1, p2)
        return UnoStateMachine(
            rawConfig = config,
            initialParticipants = parts.values.toList(),
            matchSeed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        )
    }

    private fun dealAndAdvanceToPlaying(
        sm: UnoStateMachine,
        keyPairs: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
        seed: Long = 101L
    ): UnoMatchState {
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val parts = participantsMap(sm.state.seatOrder[0], sm.state.seatOrder[1])
        val deal = UnoDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            roundIndex = sm.state.roundIndex,
            seatOrder = sm.state.seatOrder,
            dealerPlayerId = dealerId,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = sealer,
            random = DeterministicRandom(seed),
            mode = sm.state.config.mode
        ).getOrThrow()
        assertTrue(
            sm.applyCommand(
                sessionContext(parts, logIndex = 2L),
                ActionId("deal-1"),
                deal.command
            ) is GameTransitionOutcome.Applied
        )
        if (sm.state.phase == UnoPhase.OPENING_WILD_COLOR) {
            val starter = sm.state.currentTurnPlayerId!!
            assertTrue(
                sm.applyCommand(
                    sessionContext(parts, logIndex = 3L),
                    ActionId("open-color-1"),
                    UnoCommand.ChooseOpeningWildColor(starter, UnoCardColor.RED, 2_100L)
                ) is GameTransitionOutcome.Applied
            )
        }
        return sm.state
    }

    @Test
    fun nonLeader_opensAndCachesLocalHand_doesNotDispatchLeaderCommands_andClearsSecretsOnExit() {
        val peerId = PlayerId("human-guest")
        val keyPairs = mapOf(
            dealerId to PrivatePayloadSealer.generateRecipientKeyPair(),
            peerId to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sm = newStateMachine(p1 = dealerId, p2 = peerId)
        val botCoordinator = SessionBotCoordinator()
        val driver = UnoLifecycleDriver(botCoordinator)
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val emotes = mutableListOf<String>()

        // 1. In DEALING_PENDING, non-leader MUST NOT propose a deal
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = peerId,
            localHpkeKeyPair = keyPairs.getValue(peerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(11L),
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = 2_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(1L, 1L, id)
            },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, _, _, _ -> emotes += key }
        )
        assertTrue(proposed.isEmpty())
        assertTrue(enqueued.isEmpty())
        assertTrue(driver.localHand().isEmpty())

        // 2. Once dealt, non-leader decrypts and caches its own HPKE-sealed hand
        val playing = dealAndAdvanceToPlaying(sm, keyPairs, seed = 202L)
        assertEquals(UnoPhase.PLAYING, playing.phase)
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = playing,
            localPlayerId = peerId,
            localHpkeKeyPair = keyPairs.getValue(peerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(12L),
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = 3_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(2L, 1L, id)
            },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, _, _, _ -> emotes += key }
        )
        assertEquals(7, driver.localHand().size)
        assertTrue(proposed.isEmpty())
        assertTrue(enqueued.isEmpty())

        // Non-leader MUST NOT propose turn timeouts either
        driver.driveTurnTimeout(
            uno = playing,
            isLeaderWithCommittedNoOp = false,
            nowMs = 99_000L,
            localAnchoredRemainingMs = { _, _, _, _ -> 0L },
            isActionApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(3L, 1L, id)
            }
        )
        assertTrue(proposed.isEmpty())

        // 3. Leaving IN_MATCH clears local hand cache immediately
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.LOBBY,
            state = playing,
            localPlayerId = peerId,
            localHpkeKeyPair = keyPairs.getValue(peerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(13L),
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = 4_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env -> ProposalResult.Accepted(4L, 1L, id) },
            enqueueCommand = { _, _ -> },
            onErrorFa = {},
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(driver.localHand().isEmpty())
        assertFalse(driver.hasDealerSecrets())
    }

    @Test
    fun leader_dealsFulfillsDrawDispatchesTimeoutAndClearsSecrets() {
        val keyPairs = mapOf(
            dealerId to PrivatePayloadSealer.generateRecipientKeyPair(),
            botId to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sm = newStateMachine()
        val parts = participantsMap()
        val botCoordinator = SessionBotCoordinator()
        val driver = UnoLifecycleDriver(botCoordinator)
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val errors = mutableListOf<String>()

        // 1. Leader deals in DEALING_PENDING and caches dealer secret bundle
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(303L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 2_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(1L, 1L, id)
            },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = { errors += it },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(errors.isEmpty())
        assertEquals(1, proposed.size)
        assertTrue(driver.hasDealerSecrets())
        val dealCmd = UnoBinaryCodec.decodeFromEnvelope(proposed.single().second)
        assertTrue(dealCmd is UnoCommand.CommitInitialDeal)
        assertTrue(
            sm.applyCommand(sessionContext(parts, logIndex = 2L), proposed.single().first, dealCmd)
                is GameTransitionOutcome.Applied
        )

        if (sm.state.phase == UnoPhase.OPENING_WILD_COLOR) {
            sm.applyCommand(
                sessionContext(parts, logIndex = 3L),
                ActionId("open-color"),
                UnoCommand.ChooseOpeningWildColor(sm.state.currentTurnPlayerId!!, UnoCardColor.BLUE, 2_100L)
            )
        }

        // 2. Leader fulfills pending draw request using cached dealer secrets
        val turnPlayer = sm.state.currentTurnPlayerId!!
        assertTrue(
            sm.applyCommand(
                sessionContext(parts, logIndex = 4L),
                ActionId("req-draw-1"),
                UnoCommand.RequestDrawFromPile(turnPlayer, 2_200L)
            ) is GameTransitionOutcome.Applied
        )
        assertNotNull(sm.state.pendingDrawRequest)

        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(304L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 2_300L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(2L, 1L, id)
            },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = { errors += it },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(errors.isEmpty())
        assertEquals(1, enqueued.size)
        val fulfillCmd = UnoBinaryCodec.decodeFromEnvelope(enqueued.single().second)
        assertTrue(fulfillCmd is UnoCommand.FulfillSealedDraw)
        assertTrue(
            sm.applyCommand(sessionContext(parts, logIndex = 5L), enqueued.single().first, fulfillCmd)
                is GameTransitionOutcome.Applied
        )

        // 3. Leader proposes ExpireTurnTimer when anchored remaining time hits 0
        proposed.clear()
        driver.driveTurnTimeout(
            uno = sm.state,
            isLeaderWithCommittedNoOp = true,
            nowMs = 25_000L,
            localAnchoredRemainingMs = { _, _, _, _ -> 0L },
            isActionApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(3L, 1L, id)
            }
        )
        assertEquals(1, proposed.size)
        val timeoutCmd = UnoBinaryCodec.decodeFromEnvelope(proposed.single().second)
        assertTrue(timeoutCmd is UnoCommand.ExpireTurnTimer)

        // 4. clearSecrets() empties both local hand and dealer secrets
        driver.clearSecrets()
        assertTrue(driver.localHand().isEmpty())
        assertFalse(driver.hasDealerSecrets())
    }

    @Test
    fun leader_botTurnRespectsCoordinatorPacing_andBotEmotesDoNotDuplicate() {
        val keyPairs = mapOf(
            dealerId to PrivatePayloadSealer.generateRecipientKeyPair(),
            botId to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sm = newStateMachine()
        val playing = dealAndAdvanceToPlaying(sm, keyPairs, seed = 404L)
        val botCoordinator = SessionBotCoordinator()
        botCoordinator.setAnimationSpeed(GameAnimationSpeed.NORMAL)
        val driver = UnoLifecycleDriver(botCoordinator)
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val emitted = mutableListOf<Triple<String, PlayerId, List<String>>>()

        // Force a bot turn state with unoCalledPlayers populated for emote testing
        val botTurnState = playing.copy(
            currentTurnPlayerId = botId,
            turnCounter = 1,
            pendingDrawCount = 2,
            unoCalledPlayers = setOf(botId),
            pendingDrawRequest = null,
            pendingHandTransfer = null
        )

        val expectedDelay = CardGameBotPacing.delayAfterMoveMs(
            speed = GameAnimationSpeed.NORMAL,
            isWaveOpening = true,
            previousMoveWasCapture = false
        )

        // Tick 1: schedules bot turn; no command enqueued yet
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = botTurnState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(405L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 10_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(1L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertTrue(enqueued.isEmpty())
        assertEquals(10_000L + expectedDelay, botCoordinator.scheduledTurnReadyAtMs())

        // Tick 2 at deadline: bot dispatches its chosen move
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = botTurnState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(406L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 10_000L + expectedDelay,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(2L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(1, enqueued.size)
        assertTrue(enqueued.single().first.value.startsWith("uno-bot-"))

        // Advance turnCounter with pendingDrawCount >= 2 -> emits bot emote once
        val progressedState = botTurnState.copy(turnCounter = 2)
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = progressedState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(407L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 12_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(3L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(1, emitted.size)
        assertEquals(botId, emitted.single().second)
        assertEquals(listOf("fire", "cool"), emitted.single().third)

        // Unchanged state MUST NOT duplicate bot emote
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = progressedState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(408L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 13_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(4L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(1, emitted.size)

        // reset() clears local hand and round tracking
        driver.reset()
        assertTrue(driver.localHand().isEmpty())
    }
}
