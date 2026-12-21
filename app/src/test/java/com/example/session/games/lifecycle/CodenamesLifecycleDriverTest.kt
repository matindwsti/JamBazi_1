package com.example.session.games.lifecycle

import com.example.game.codenames.CodenamesBinaryCodec
import com.example.game.codenames.CodenamesCommand
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesDealGenerator
import com.example.game.codenames.CodenamesMatchFinishReason
import com.example.game.codenames.CodenamesMode
import com.example.game.codenames.CodenamesPhase
import com.example.game.codenames.CodenamesStateMachine
import com.example.game.codenames.CodenamesTeamRole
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodenamesLifecycleDriverTest {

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

    private val roomId = RoomId("room-cn-driver")
    private val dealerId = PlayerId("p1")

    private fun classicParticipants(): List<GameParticipantSnapshot> =
        (1..4).map { idx ->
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

    private fun setupClassicToDealing(
        parts: List<GameParticipantSnapshot>,
        seed: ByteArray = byteArrayOf(10, 20, 30, 40, 50, 60, 70, 80)
    ): CodenamesStateMachine {
        val sm = CodenamesStateMachine(
            rawConfig = CodenamesConfig(mode = CodenamesMode.CLASSIC_TEAMS, turnTimerSeconds = 60),
            initialParticipants = parts,
            matchSeed = seed
        )
        val ctx = context(parts, 1L)
        val roles = listOf(
            parts[0].playerId to CodenamesTeamRole.RED_SPYMASTER,
            parts[1].playerId to CodenamesTeamRole.RED_OPERATIVE,
            parts[2].playerId to CodenamesTeamRole.BLUE_SPYMASTER,
            parts[3].playerId to CodenamesTeamRole.BLUE_OPERATIVE
        )
        roles.forEachIndexed { i, (pid, role) ->
            assertTrue(
                sm.applyCommand(
                    ctx,
                    ActionId("assign-$i"),
                    CodenamesCommand.AssignTeamRole(pid, pid, role, 1_000L + i)
                ) is GameTransitionOutcome.Applied
            )
        }
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("lock-teams"),
                CodenamesCommand.LockTeamsToStartDeal(dealerId, 1_100L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(CodenamesPhase.DEALING_PENDING, sm.state.phase)
        return sm
    }

    @Test
    fun nonLeaderSpymaster_opensAndCachesKeycard_operativeStaysBlind_andClearsOnExit() {
        val parts = classicParticipants()
        val blueSpymaster = parts[2].playerId
        val blueOperative = parts[3].playerId
        val keyPairs = keyPairsFor(parts)
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sealer = HpkeHiddenStateSealerHook()
        val sm = setupClassicToDealing(parts)
        val spymasterDriver = CodenamesLifecycleDriver()
        val operativeDriver = CodenamesLifecycleDriver()
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()

        // 1. In DEALING_PENDING, non-leader spymaster MUST NOT propose deal
        spymasterDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = blueSpymaster,
            localHpkeKeyPair = keyPairs.getValue(blueSpymaster),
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
        assertNull(spymasterDriver.localKeycard())

        // 2. Commit deal -> spymaster opens private keycard, operative stays blind
        val generated = CodenamesDealGenerator.generateAndSealDeal(
            roomId = roomId,
            matchState = sm.state,
            usedNormalizedWords = emptySet(),
            dealerPlayerId = dealerId,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 2_000L,
            sealerHook = sealer,
            random = DeterministicRandom(12L)
        ).getOrThrow()
        assertTrue(
            sm.applyCommand(context(parts, 2L), ActionId("cn-deal-init"), generated.command)
                is GameTransitionOutcome.Applied
        )
        assertEquals(CodenamesPhase.SPYMASTER_CLUE, sm.state.phase)

        spymasterDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = blueSpymaster,
            localHpkeKeyPair = keyPairs.getValue(blueSpymaster),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(13L),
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
        assertNotNull(spymasterDriver.localKeycard())
        assertTrue(proposed.isEmpty())
        assertTrue(enqueued.isEmpty())

        operativeDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = blueOperative,
            localHpkeKeyPair = keyPairs.getValue(blueOperative),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(14L),
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = 2_500L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(3L, 1L, id) },
            enqueueCommand = { _, _ -> },
            onErrorFa = {}
        )
        assertNull(operativeDriver.localKeycard())

        // 3. Leaving IN_MATCH clears local keycard immediately
        spymasterDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.LOBBY,
            state = sm.state,
            localPlayerId = blueSpymaster,
            localHpkeKeyPair = keyPairs.getValue(blueSpymaster),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(15L),
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = 3_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(4L, 1L, id) },
            enqueueCommand = { _, _ -> },
            onErrorFa = {}
        )
        assertNull(spymasterDriver.localKeycard())
        assertFalse(spymasterDriver.hasDealerSecrets())
    }

    @Test
    fun leader_dealsTracksUsedWordsAcrossSecretsClear_andDispatchesCardAndFullReveals() {
        val parts = classicParticipants()
        val keyPairs = keyPairsFor(parts)
        val pubKeys = keyPairs.mapValues { it.value.exportPublicKey() }
        val sealer = HpkeHiddenStateSealerHook()
        val sm = setupClassicToDealing(parts)
        val driver = CodenamesLifecycleDriver()
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val errors = mutableListOf<String>()

        // 1. Leader seals & proposes deal in DEALING_PENDING
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(101L),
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
        val dealCmd = CodenamesBinaryCodec.decodeFromEnvelope(proposed.single().second)
        assertTrue(dealCmd is CodenamesCommand.CommitCodenamesDeal)
        assertTrue(
            sm.applyCommand(context(parts, 2L), proposed.single().first, dealCmd)
                is GameTransitionOutcome.Applied
        )

        // 2. Drive once after deal -> records all 25 board words in usedNormalizedWords()
        val guessState = sm.state.copy(
            phase = CodenamesPhase.OPERATIVE_GUESS,
            pendingRevealCardIndex = 0
        )
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = guessState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(102L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 3_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(2L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = { errors += it }
        )
        assertTrue(errors.isEmpty())
        assertEquals(25, driver.usedNormalizedWords().size)
        assertEquals(1, enqueued.size)
        val revealCardCmd = CodenamesBinaryCodec.decodeFromEnvelope(enqueued.single().second)
        assertTrue(revealCardCmd is CodenamesCommand.RevealGuessedCard)
        assertEquals(0, (revealCardCmd as CodenamesCommand.RevealGuessedCard).cardIndex)

        // 3. In MATCH_FINISHED without full reveal -> enqueues CommitFullBoardReveal
        enqueued.clear()
        val finishedState = sm.state.copy(
            phase = CodenamesPhase.MATCH_FINISHED,
            fullBoardRevealed = false,
            finishReason = CodenamesMatchFinishReason.CLASSIC_ALL_CARDS_FOUND
        )
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = finishedState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(103L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 4_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(3L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = { errors += it }
        )
        assertTrue(errors.isEmpty())
        assertEquals(1, enqueued.size)
        assertTrue(
            CodenamesBinaryCodec.decodeFromEnvelope(enqueued.single().second)
                is CodenamesCommand.CommitFullBoardReveal
        )

        // 4. dealerUnavailable = true -> leader proposes CancelRoundDealerUnavailable
        proposed.clear()
        val unavailState = sm.state.copy(dealerUnavailable = true)
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = unavailState,
            localPlayerId = dealerId,
            localHpkeKeyPair = keyPairs.getValue(dealerId),
            verifiedHpkePublicKeys = pubKeys,
            sealerHook = sealer,
            securityRandom = DeterministicRandom(104L),
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 5_000L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(4L, 1L, id)
            },
            enqueueCommand = { _, _ -> },
            onErrorFa = { errors += it }
        )
        assertEquals(1, proposed.size)
        assertTrue(
            CodenamesBinaryCodec.decodeFromEnvelope(proposed.single().second)
                is CodenamesCommand.CancelRoundDealerUnavailable
        )

        // 5. clearSecrets() and reset() preserve room-scoped usedNormalizedWords()
        driver.clearSecrets()
        driver.reset()
        assertNull(driver.localKeycard())
        assertFalse(driver.hasDealerSecrets())
        assertEquals(25, driver.usedNormalizedWords().size)
    }
}
