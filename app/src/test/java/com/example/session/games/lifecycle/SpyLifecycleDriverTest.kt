package com.example.session.games.lifecycle

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.spy.SpyBinaryCodec
import com.example.game.spy.SpyCommand
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyDealerSecretBundle
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyMrWhiteWordGuess
import com.example.game.spy.SpyRoundDealGenerator
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpySheriffShot
import com.example.game.spy.SpyStateMachine
import com.example.game.spy.SpyVariantMode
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpyLifecycleDriverTest {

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

    private val roomId = RoomId("room-spy-driver")
    private val dealerId = PlayerId("p1")

    private fun participants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun keyPairsFor(parts: List<GameParticipantSnapshot>): Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair> =
        parts.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }

    private fun context(parts: List<GameParticipantSnapshot>, logIndex: Long = 1L): GameSessionContext =
        GameSessionContext(
            roomId = roomId,
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = dealerId,
            participants = parts.associateBy { it.playerId },
            logIndex = logIndex,
            logTerm = 1L
        )

    private fun dealRound(
        sm: SpyStateMachine,
        parts: List<GameParticipantSnapshot>,
        keyPairs: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
        sealer: HpkeHiddenStateSealerHook,
        seed: Long = 123L
    ): SpyDealerSecretBundle {
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val generated = SpyRoundDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            roundIndex = sm.state.currentRoundIndex,
            config = sm.state.config,
            participants = sm.state.participants,
            usedLocationIds = sm.state.usedLocationIds,
            dealerPlayerId = dealerId,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = sealer,
            random = DeterministicRandom(seed)
        ).getOrThrow()
        assertTrue(
            sm.applyCommand(context(parts, 2L), ActionId("spy-init-deal"), generated.command)
                is GameTransitionOutcome.Applied
        )
        return generated.secretBundle
    }

    @Test
    fun nonLeader_opensAndCachesLocalRoleCard_doesNotDispatchLeaderCommands_andClearsOnExit() {
        val parts = participants(4)
        val peerId = parts[1].playerId
        val keyPairs = keyPairsFor(parts)
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sealer = HpkeHiddenStateSealerHook()
        val sm = SpyStateMachine(
            config = SpyConfig(variantMode = SpyVariantMode.SIMPLE_LOCATION, spyCount = 1, totalRounds = 2),
            initialParticipants = parts,
            matchSeed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        )
        val driver = SpyLifecycleDriver()
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()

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
            onErrorFa = {}
        )
        assertTrue(proposed.isEmpty())
        assertTrue(enqueued.isEmpty())
        assertNull(driver.localRoleCard())

        // 2. After dealer seals the round, non-leader opens & caches its own role card
        dealRound(sm, parts, keyPairs, sealer)
        assertEquals(SpyRoundPhase.ROLE_REVEAL, sm.state.phase)
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = peerId,
            localHpkeKeyPair = keyPairs.getValue(peerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(12L),
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = 2_500L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(2L, 1L, id)
            },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = {}
        )
        assertNotNull(driver.localRoleCard())
        assertTrue(proposed.isEmpty())
        assertTrue(enqueued.isEmpty())

        // 3. Leaving IN_MATCH clears local role card immediately
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.LOBBY,
            state = sm.state,
            localPlayerId = peerId,
            localHpkeKeyPair = keyPairs.getValue(peerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(13L),
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = 3_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(3L, 1L, id) },
            enqueueCommand = { _, _ -> },
            onErrorFa = {}
        )
        assertNull(driver.localRoleCard())
        assertFalse(driver.hasDealerSecrets())
    }

    @Test
    fun leader_dealsDispatchesCommitRoundReveal_cancelsOnDealerUnavailable_andClearsSecrets() {
        val parts = participants(4)
        val keyPairs = keyPairsFor(parts)
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sealer = HpkeHiddenStateSealerHook()
        val sm = SpyStateMachine(
            config = SpyConfig(variantMode = SpyVariantMode.SIMPLE_LOCATION, spyCount = 1, totalRounds = 2),
            initialParticipants = parts,
            matchSeed = byteArrayOf(9, 8, 7, 6, 5, 4, 3, 2)
        )
        val driver = SpyLifecycleDriver()
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val errors = mutableListOf<String>()

        // 1. Leader deals sealed roles in DEALING_PENDING
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(21L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 2_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(1L, 1L, id)
            },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = { errors += it }
        )
        assertTrue(errors.isEmpty())
        assertEquals(1, proposed.size)
        assertTrue(driver.hasDealerSecrets())
        val dealCmd = SpyBinaryCodec.decodeFromEnvelope(proposed.single().second)
        assertTrue(dealCmd is SpyCommand.CommitSealedRoundDeal)
        assertTrue(
            sm.applyCommand(context(parts, 2L), proposed.single().first, dealCmd)
                is GameTransitionOutcome.Applied
        )

        // 2. When awaitingReveal = true, dealer enqueues CommitRoundReveal verified by state machine
        val awaitingRevealState: SpyMatchState = sm.state.copy(
            currentRound = sm.state.currentRound!!.copy(awaitingReveal = true)
        )
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = awaitingRevealState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(22L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 4_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(2L, 1L, id)
            },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = { errors += it }
        )
        assertTrue(errors.isEmpty())
        assertEquals(1, enqueued.size)
        val revealCmd = SpyBinaryCodec.decodeFromEnvelope(enqueued.single().second)
        assertTrue(revealCmd is SpyCommand.CommitRoundReveal)

        // 3. When dealerUnavailable = true, leader proposes CancelRoundDealerUnavailable
        proposed.clear()
        val unavailState = sm.state.copy(
            currentRound = sm.state.currentRound!!.copy(dealerUnavailable = true)
        )
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = unavailState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(23L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 5_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(3L, 1L, id)
            },
            enqueueCommand = { _, _ -> },
            onErrorFa = { errors += it }
        )
        assertEquals(1, proposed.size)
        assertTrue(SpyBinaryCodec.decodeFromEnvelope(proposed.single().second) is SpyCommand.CancelRoundDealerUnavailable)

        // 4. clearSecrets() clears both cached role card and dealer secret bundle
        driver.clearSecrets()
        assertNull(driver.localRoleCard())
        assertFalse(driver.hasDealerSecrets())
    }

    @Test
    fun dealer_dispatchesSheriffShotElimination_andMrWhiteGuessTransitions() {
        // Part A: Sheriff shot eliminates one of 2 spies -> ResolveSheriffShotElimination
        val parts6 = participants(6)
        val kp6 = keyPairsFor(parts6)
        val pk6 = kp6.mapValues { it.value.exportPublicKey() }
        val sealer = HpkeHiddenStateSealerHook()
        val smBlack = SpyStateMachine(
            config = SpyConfig(
                variantMode = SpyVariantMode.BLACK_SPY,
                spyCount = 2,
                totalRounds = 2,
                enableSheriff = true,
                enableJoker = true
            ),
            initialParticipants = parts6,
            matchSeed = byteArrayOf(5, 5, 5, 5, 1, 2, 3, 4)
        )
        val bundleBlack = dealRound(smBlack, parts6, kp6, sealer, seed = 333L)
        val sheriffId = bundleBlack.revealPayload.sheriffPlayerId!!
        val targetSpy = bundleBlack.revealPayload.spyPlayerIds.first { it != bundleBlack.revealPayload.jokerPlayerId }
        val shotState = smBlack.state.copy(
            currentRound = smBlack.state.currentRound!!.copy(
                pendingSheriffShot = SpySheriffShot(
                    shooterPlayerId = sheriffId,
                    targetPlayerId = targetSpy,
                    shotAtLogicalMs = 3_000L
                )
            )
        )
        val blackDriver = SpyLifecycleDriver()
        val blackEnqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        blackDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = shotState,
            localPlayerId = dealerId,
            localHpkeKeyPair = kp6.getValue(dealerId),
            verifiedHpkePublicKeys = pk6,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(334L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 3_100L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(1L, 1L, id) },
            enqueueCommand = { id, env -> blackEnqueued += id to env },
            onErrorFa = {}
        )
        assertEquals(1, blackEnqueued.size)
        val shotCmd = SpyBinaryCodec.decodeFromEnvelope(blackEnqueued.single().second)
        assertTrue(shotCmd is SpyCommand.ResolveSheriffShotElimination)
        assertEquals(targetSpy, (shotCmd as SpyCommand.ResolveSheriffShotElimination).eliminatedSpyPlayerId)

        // Part B: MR_WHITE mode -> indicting Mr. White opens guess; wrong guess eliminates Mr. White when another non-citizen remains
        val smMr = SpyStateMachine(
            config = SpyConfig(
                variantMode = SpyVariantMode.MR_WHITE,
                spyCount = 2,
                totalRounds = 2,
                enableUndercoverInMrWhite = true
            ),
            initialParticipants = parts6,
            matchSeed = byteArrayOf(7, 7, 7, 7, 1, 2, 3, 4)
        )
        val bundleMr = dealRound(smMr, parts6, kp6, sealer, seed = 444L)
        val mrWhiteId = bundleMr.revealPayload.mrWhitePlayerId!!
        val mrDriver = SpyLifecycleDriver()
        val mrEnqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()

        val indictedState = smMr.state.copy(
            currentRound = smMr.state.currentRound!!.copy(
                awaitingIndictmentResolution = true,
                indictedPlayerId = mrWhiteId,
                pendingMrWhiteGuess = null
            )
        )
        mrDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = indictedState,
            localPlayerId = dealerId,
            localHpkeKeyPair = kp6.getValue(dealerId),
            verifiedHpkePublicKeys = pk6,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(445L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 4_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(1L, 1L, id) },
            enqueueCommand = { id, env -> mrEnqueued += id to env },
            onErrorFa = {}
        )
        assertEquals(1, mrEnqueued.size)
        assertTrue(SpyBinaryCodec.decodeFromEnvelope(mrEnqueued.single().second) is SpyCommand.OpenMrWhiteGuess)

        mrEnqueued.clear()
        val wrongGuessState = smMr.state.copy(
            currentRound = smMr.state.currentRound!!.copy(
                awaitingReveal = true,
                pendingMrWhiteGuessMode = true,
                caughtSpyPlayerId = mrWhiteId,
                pendingMrWhiteGuess = SpyMrWhiteWordGuess(
                    guesserPlayerId = mrWhiteId,
                    guessedWordFa = "کلمه‌ی_کاملا_اشتباه_تستی",
                    guessedAtLogicalMs = 4_500L
                )
            )
        )
        mrDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = wrongGuessState,
            localPlayerId = dealerId,
            localHpkeKeyPair = kp6.getValue(dealerId),
            verifiedHpkePublicKeys = pk6,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(446L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 4_600L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(2L, 1L, id) },
            enqueueCommand = { id, env -> mrEnqueued += id to env },
            onErrorFa = {}
        )
        assertEquals(1, mrEnqueued.size)
        val mrCmd = SpyBinaryCodec.decodeFromEnvelope(mrEnqueued.single().second)
        assertTrue(mrCmd is SpyCommand.ResolveMultiEliminationStep)
    }
}
