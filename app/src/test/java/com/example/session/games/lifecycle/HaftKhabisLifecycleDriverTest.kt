package com.example.session.games.lifecycle

import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.PlayingSuit
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.haftkhabis.HaftKhabisBinaryCodec
import com.example.game.haftkhabis.HaftKhabisCommand
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisDealGenerator
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisMode
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.haftkhabis.HaftKhabisStateMachine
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

class HaftKhabisLifecycleDriverTest {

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

    private val roomId = RoomId("room-hk-driver")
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
        config: HaftKhabisConfig = HaftKhabisConfig(
            mode = HaftKhabisMode.STANDARD_IRANIAN,
            penaltyLimit = 0,
            turnTimerSeconds = 15
        ),
        p1: PlayerId = dealerId,
        p2: PlayerId = botId
    ): HaftKhabisStateMachine {
        val parts = participantsMap(p1, p2)
        return HaftKhabisStateMachine(
            rawConfig = config,
            initialParticipants = parts.values.toList(),
            matchSeed = byteArrayOf(8, 7, 6, 5, 4, 3, 2, 1)
        )
    }

    private fun dealAndAdvanceToPlaying(
        sm: HaftKhabisStateMachine,
        keyPairs: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
        seed: Long = 505L
    ): HaftKhabisMatchState {
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val parts = participantsMap(sm.state.seatOrder[0], sm.state.seatOrder[1])
        val deal = HaftKhabisDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            roundIndex = sm.state.roundIndex,
            seatOrder = sm.state.seatOrder,
            dealerPlayerId = dealerId,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = sealer,
            random = DeterministicRandom(seed)
        ).getOrThrow()
        assertTrue(
            sm.applyCommand(
                sessionContext(parts, logIndex = 2L),
                ActionId("hk-deal-1"),
                deal.command
            ) is GameTransitionOutcome.Applied
        )
        if (sm.state.phase == HaftKhabisPhase.OPENING_SUIT_PICK) {
            val starter = sm.state.currentTurnPlayerId!!
            assertTrue(
                sm.applyCommand(
                    sessionContext(parts, logIndex = 3L),
                    ActionId("hk-open-suit-1"),
                    HaftKhabisCommand.ChooseOpeningSuit(starter, PlayingSuit.HEARTS, 2_100L)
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
        val driver = HaftKhabisLifecycleDriver(botCoordinator)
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
            securityRandom = DeterministicRandom(21L),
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
        val playing = dealAndAdvanceToPlaying(sm, keyPairs, seed = 606L)
        assertEquals(HaftKhabisPhase.PLAYING, playing.phase)
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = playing,
            localPlayerId = peerId,
            localHpkeKeyPair = keyPairs.getValue(peerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(22L),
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
            hk = playing,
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
            securityRandom = DeterministicRandom(23L),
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
        val driver = HaftKhabisLifecycleDriver(botCoordinator)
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
            securityRandom = DeterministicRandom(707L),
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
        val dealCmd = HaftKhabisBinaryCodec.decodeFromEnvelope(proposed.single().second)
        assertTrue(dealCmd is HaftKhabisCommand.CommitInitialDeal)
        assertTrue(
            sm.applyCommand(sessionContext(parts, logIndex = 2L), proposed.single().first, dealCmd)
                is GameTransitionOutcome.Applied
        )

        if (sm.state.phase == HaftKhabisPhase.OPENING_SUIT_PICK) {
            sm.applyCommand(
                sessionContext(parts, logIndex = 3L),
                ActionId("open-suit"),
                HaftKhabisCommand.ChooseOpeningSuit(sm.state.currentTurnPlayerId!!, PlayingSuit.SPADES, 2_100L)
            )
        }

        // 2. Request a confidential draw (or accept pending penalty if opening card was 7)
        val drawPlayer = sm.state.currentTurnPlayerId!!
        val reqCmd = if (sm.state.pendingDrawCount > 0) {
            HaftKhabisCommand.AcceptPendingPenalty(drawPlayer, 2_200L)
        } else {
            HaftKhabisCommand.RequestDrawFromPile(drawPlayer, 2_200L)
        }
        assertTrue(
            sm.applyCommand(sessionContext(parts, logIndex = 4L), ActionId("hk-req-draw-1"), reqCmd)
                is GameTransitionOutcome.Applied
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
            securityRandom = DeterministicRandom(708L),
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
        val fulfillCmd = HaftKhabisBinaryCodec.decodeFromEnvelope(enqueued.single().second)
        assertTrue(fulfillCmd is HaftKhabisCommand.FulfillSealedDraw)
        assertTrue(
            sm.applyCommand(sessionContext(parts, logIndex = 5L), enqueued.single().first, fulfillCmd)
                is GameTransitionOutcome.Applied
        )

        // 3. Leader proposes ExpireTurnTimer when anchored remaining time hits 0
        proposed.clear()
        driver.driveTurnTimeout(
            hk = sm.state,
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
        val timeoutCmd = HaftKhabisBinaryCodec.decodeFromEnvelope(proposed.single().second)
        assertTrue(timeoutCmd is HaftKhabisCommand.ExpireTurnTimer)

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
        val playing = dealAndAdvanceToPlaying(sm, keyPairs, seed = 808L)
        val botCoordinator = SessionBotCoordinator()
        botCoordinator.setAnimationSpeed(GameAnimationSpeed.NORMAL)
        val driver = HaftKhabisLifecycleDriver(botCoordinator)
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val emitted = mutableListOf<Triple<String, PlayerId, List<String>>>()

        val botTurnState = playing.copy(
            currentTurnPlayerId = botId,
            turnCounter = 1,
            pendingDrawCount = 2,
            singleCardCalledPlayers = setOf(botId),
            pendingDrawRequest = null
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
            securityRandom = DeterministicRandom(809L),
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
            securityRandom = DeterministicRandom(810L),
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
        assertTrue(enqueued.single().first.value.startsWith("hk-bot-"))

        // Advance turnCounter with singleCardCalledPlayers non-empty -> emits bot emote once
        val progressedState = botTurnState.copy(turnCounter = 2)
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = progressedState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(811L),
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
            securityRandom = DeterministicRandom(812L),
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
