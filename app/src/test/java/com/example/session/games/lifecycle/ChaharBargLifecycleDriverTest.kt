package com.example.session.games.lifecycle

import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.game.chaharbarg.ChaharBargBinaryCodec
import com.example.game.chaharbarg.ChaharBargCommand
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargDealGenerator
import com.example.game.chaharbarg.ChaharBargLastSurEvent
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargMode
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargStateMachine
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HpkeHiddenStateSealerHook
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
import org.junit.Assert.assertTrue
import org.junit.Test

class ChaharBargLifecycleDriverTest {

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

    private val roomId = RoomId("room-cb-driver")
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
        config: ChaharBargConfig = ChaharBargConfig(
            mode = ChaharBargMode.CLASSIC_62,
            targetWinScore = 64,
            turnTimerSeconds = 20
        ),
        p1: PlayerId = dealerId,
        p2: PlayerId = botId
    ): ChaharBargStateMachine {
        val parts = participantsMap(p1, p2)
        return ChaharBargStateMachine(
            rawConfig = config,
            initialParticipants = parts.values.toList(),
            matchSeed = byteArrayOf(11, 22, 33, 44, 55, 66, 77, 88)
        )
    }

    private fun dealInitialHand(
        sm: ChaharBargStateMachine,
        keyPairs: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
        seed: Long = 501L
    ): ChaharBargMatchState {
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val parts = participantsMap(sm.state.seatOrder[0], sm.state.seatOrder[1])
        val generated = ChaharBargDealGenerator.generateAndSealHandDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            handIndex = sm.state.handIndex,
            seatOrder = sm.state.seatOrder,
            dealerPlayerId = dealerId,
            startingPlayerId = sm.state.startingPlayerId ?: sm.state.seatOrder.first(),
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = sealer,
            random = DeterministicRandom(seed)
        ).getOrThrow()
        assertTrue(
            sm.applyCommand(
                sessionContext(parts, logIndex = 2L),
                ActionId("cb-deal-init"),
                generated.command
            ) is GameTransitionOutcome.Applied
        )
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
        val driver = ChaharBargLifecycleDriver(SessionBotCoordinator())
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()

        // 1. In HAND_DEAL_PENDING, non-leader MUST NOT propose a deal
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
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(proposed.isEmpty())
        assertTrue(enqueued.isEmpty())
        assertTrue(driver.localHand().isEmpty())

        // 2. After initial deal, non-leader decrypts and caches its 4-card hand
        val playing = dealInitialHand(sm, keyPairs, seed = 502L)
        assertEquals(ChaharBargPhase.PLAYING, playing.phase)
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
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertEquals(4, driver.localHand().size)
        assertTrue(proposed.isEmpty())
        assertTrue(enqueued.isEmpty())

        // Non-leader MUST NOT propose turn timeouts
        driver.driveTurnTimeout(
            roomId = roomId,
            cb = playing,
            localPlayerId = peerId,
            localHpkeKeyPair = keyPairs.getValue(peerId),
            sealerHook = sealer,
            isLeaderWithCommittedNoOp = false,
            nowMs = 99_000L,
            localAnchoredRemainingMs = { _, _, _, _ -> 0L },
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(3L, 1L, id)
            }
        )
        assertTrue(proposed.isEmpty())

        // 3. Leaving IN_MATCH clears local hand and dealer secrets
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
            proposeCommand = { id, _ -> ProposalResult.Accepted(4L, 1L, id) },
            enqueueCommand = { _, _ -> },
            onErrorFa = {},
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(driver.localHand().isEmpty())
        assertFalse(driver.hasDealerSecrets())
    }

    @Test
    fun leader_dealsSchedulesWaveDealWithPacing_dispatchesTimeoutAndClearsSecrets() {
        val keyPairs = mapOf(
            dealerId to PrivatePayloadSealer.generateRecipientKeyPair(),
            botId to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sm = newStateMachine()
        val parts = participantsMap()
        val botCoordinator = SessionBotCoordinator()
        botCoordinator.setAnimationSpeed(GameAnimationSpeed.NORMAL)
        val driver = ChaharBargLifecycleDriver(botCoordinator)
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val errors = mutableListOf<String>()

        // 1. Leader deals in HAND_DEAL_PENDING and caches dealer secrets
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(601L),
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
        val dealCmd = ChaharBargBinaryCodec.decodeFromEnvelope(proposed.single().second)
        assertTrue(dealCmd is ChaharBargCommand.CommitHandDeal)
        assertTrue(
            sm.applyCommand(sessionContext(parts, logIndex = 2L), proposed.single().first, dealCmd)
                is GameTransitionOutcome.Applied
        )

        // 2. Leader proposes dealer-backed ExpireTurnTimer when anchored remaining time hits 0
        proposed.clear()
        driver.driveTurnTimeout(
            roomId = roomId,
            cb = sm.state,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            sealerHook = sealer,
            isLeaderWithCommittedNoOp = true,
            nowMs = 30_000L,
            localAnchoredRemainingMs = { _, _, _, _ -> 0L },
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(2L, 1L, id)
            }
        )
        assertEquals(1, proposed.size)
        val timeoutCmd = ChaharBargBinaryCodec.decodeFromEnvelope(proposed.single().second)
        assertTrue(timeoutCmd is ChaharBargCommand.ExpireTurnTimer)

        // 3. WAVE_DEAL_PENDING waits for CardGameBotPacing delay before enqueuing CommitWaveDeal
        val emptyHandsState = sm.state.copy(
            phase = ChaharBargPhase.WAVE_DEAL_PENDING,
            handSlotRefsByPlayer = sm.state.seatOrder.associateWith { emptyList() },
            currentTurnPlayerId = null
        )
        val expectedGap = CardGameBotPacing.delayAfterMoveMs(
            speed = GameAnimationSpeed.NORMAL,
            isWaveOpening = false,
            previousMoveWasCapture = false
        )
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = emptyHandsState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(602L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 5_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(3L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = { errors += it },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(enqueued.isEmpty())
        assertEquals(5_000L + expectedGap, driver.pendingWaveDealReadyAtMs())

        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = emptyHandsState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(603L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 5_000L + expectedGap,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(4L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = { errors += it },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(errors.isEmpty())
        assertEquals(1, enqueued.size)
        assertTrue(ChaharBargBinaryCodec.decodeFromEnvelope(enqueued.single().second) is ChaharBargCommand.CommitWaveDeal)

        // 4. clearSecrets() empties local hand and dealer secrets
        driver.clearSecrets()
        assertTrue(driver.localHand().isEmpty())
        assertFalse(driver.hasDealerSecrets())
    }

    @Test
    fun leader_botRoubazAndPlayRespectPacing_andSurEmoteDoesNotDuplicate() {
        val keyPairs = mapOf(
            dealerId to PrivatePayloadSealer.generateRecipientKeyPair(),
            botId to PrivatePayloadSealer.generateRecipientKeyPair()
        )
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sm = newStateMachine(
            config = ChaharBargConfig(
                mode = ChaharBargMode.OPEN_FACE,
                targetWinScore = 64,
                turnTimerSeconds = 20
            )
        )
        val dealt = dealInitialHand(sm, keyPairs, seed = 701L)
        assertEquals(ChaharBargPhase.WAVE_ROUBAZ_EXPOSE, dealt.phase)

        val botCoordinator = SessionBotCoordinator()
        botCoordinator.setAnimationSpeed(GameAnimationSpeed.NORMAL)
        val driver = ChaharBargLifecycleDriver(botCoordinator)
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val emitted = mutableListOf<Triple<String, PlayerId, List<String>>>()

        val expectedOpeningDelay = CardGameBotPacing.delayAfterMoveMs(
            speed = GameAnimationSpeed.NORMAL,
            isWaveOpening = true,
            previousMoveWasCapture = false
        )

        // Tick 1: schedules bot roubaz expose; nothing enqueued yet
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = dealt,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(702L),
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
        assertEquals(10_000L + expectedOpeningDelay, botCoordinator.scheduledTurnReadyAtMs())

        // Tick 2 at deadline: bot dispatches ExposeRoubazCard
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = dealt,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(703L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 10_000L + expectedOpeningDelay,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(2L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(1, enqueued.size)
        assertTrue(ChaharBargBinaryCodec.decodeFromEnvelope(enqueued.single().second) is ChaharBargCommand.ExposeRoubazCard)

        // Transition to bot PLAYING turn and trigger a Sur event
        enqueued.clear()
        val playState = dealt.copy(
            phase = ChaharBargPhase.PLAYING,
            currentTurnPlayerId = botId,
            turnCounter = dealt.turnCounter + 1,
            lastSurEvent = ChaharBargLastSurEvent(
                playerId = botId,
                scorerKey = botId.value,
                pointsAwarded = 5,
                isJackSur = false,
                waveIndex = dealt.currentWaveIndex,
                turnCounter = dealt.turnCounter + 1
            )
        )
        val expectedPlayDelay = CardGameBotPacing.delayAfterMoveMs(
            speed = GameAnimationSpeed.NORMAL,
            isWaveOpening = false,
            previousMoveWasCapture = false
        )
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = playState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(704L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 15_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(3L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(1, emitted.size)
        assertEquals(botId, emitted.single().second)
        assertEquals(listOf("cool", "fire"), emitted.single().third)
        assertTrue(enqueued.isEmpty())
        assertEquals(15_000L + expectedPlayDelay, botCoordinator.scheduledTurnReadyAtMs())

        // At deadline, bot dispatches PlayCard and does NOT duplicate Sur emote
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = playState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(705L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 15_000L + expectedPlayDelay,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(4L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {},
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(1, emitted.size)
        assertEquals(1, enqueued.size)
        assertTrue(ChaharBargBinaryCodec.decodeFromEnvelope(enqueued.single().second) is ChaharBargCommand.PlayCard)

        // reset() clears local hand cache and pending wave deadline
        driver.reset()
        assertTrue(driver.localHand().isEmpty())
        assertEquals(0L, driver.pendingWaveDealReadyAtMs())
    }
}
