package com.example.session.games.lifecycle

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.mafia.MafiaBinaryCodec
import com.example.game.mafia.MafiaCommand
import com.example.game.mafia.MafiaConfig
import com.example.game.mafia.MafiaDealGenerator
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaNightActionPayload
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPhase
import com.example.game.mafia.MafiaRole
import com.example.game.mafia.MafiaStateMachine
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.ProposalResult
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.security.CryptoSecureRandom
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MafiaLifecycleDriverTest {

    private val roomId = RoomId("room-mafia-driver-test")
    private val sealer = HpkeHiddenStateSealerHook()
    private val random = CryptoSecureRandom()
    private val p1 = PlayerId("p1")
    private val p2 = PlayerId("p2")
    private val p3 = PlayerId("p3")
    private val p4 = PlayerId("p4")
    private val p5 = PlayerId("p5")
    private val allPlayers = listOf(p1, p2, p3, p4, p5)
    private val participantList = allPlayers.mapIndexed { idx, pid ->
        GameParticipantSnapshot(
            playerId = pid,
            displayName = "بازیکن ${idx + 1}",
            joinOrder = (idx + 1).toLong(),
            status = ParticipantStatus.ACTIVE
        )
    }
    private val participants = participantList.associateBy { it.playerId }

    private fun makeKeys(): Pair<
        Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
        Map<PlayerId, HpkePublicKey>
        > {
        val pairs = LinkedHashMap<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>()
        val pubs = LinkedHashMap<PlayerId, HpkePublicKey>()
        for (pid in allPlayers) {
            val kp = PrivatePayloadSealer.generateRecipientKeyPair()
            pairs[pid] = kp
            pubs[pid] = kp.exportPublicKey()
        }
        return pairs to pubs
    }

    private fun makeContext(logIndex: Long = 1L): GameSessionContext = GameSessionContext(
        roomId = roomId,
        governanceMode = RoomGovernanceMode.PLAYER_HOST,
        humanHostPlayerId = p1,
        participants = participants,
        logIndex = logIndex,
        logTerm = 1L
    )

    private fun apply(
        sm: MafiaStateMachine,
        cmd: MafiaCommand,
        logIndex: Long
    ): MafiaMatchState {
        val outcome = sm.applyCommand(makeContext(logIndex), ActionId("act-$logIndex"), cmd)
        assertTrue("Expected Applied outcome for $cmd, got $outcome", outcome is GameTransitionOutcome.Applied)
        return sm.state
    }

    private fun explicitDealMachine(
        config: MafiaConfig,
        roleByPlayer: Map<PlayerId, MafiaRole>,
        keys: Map<PlayerId, HpkePublicKey>
    ): Pair<MafiaStateMachine, MafiaDealGenerator.GeneratedRoleDeal> {
        val sm = MafiaStateMachine(
            config = config,
            initialParticipants = participantList,
            matchSeed = ByteArray(16) { (it + 3).toByte() }
        )
        val deal = MafiaDealGenerator.sealExplicitRoleDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            roleByPlayer = roleByPlayer,
            dealerPlayerId = p1,
            verifiedHpkeKeys = keys,
            nowLogicalMs = 1_100L,
            sealerHook = sealer,
            random = random
        ).getOrThrow()
        apply(sm, deal.command, 2L)
        return sm to deal
    }

    @Test
    fun leaderDealsOnce_andNonLeaderNeverDealsOrCancels() {
        val (pairs, pubs) = makeKeys()
        val initial = MafiaStateMachine(
            config = MafiaConfig(),
            initialParticipants = participantList,
            matchSeed = ByteArray(16) { (it + 1).toByte() }
        ).state

        val followerDriver = MafiaLifecycleDriver()
        val followerProposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val followerEnqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        followerDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = initial,
            localPlayerId = p2,
            localHpkeKeyPair = pairs.getValue(p2),
            verifiedHpkePublicKeys = pubs,
            sealerHook = sealer,
            securityRandom = random,
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = 1_200L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, env ->
                followerProposed += id to env
                ProposalResult.Accepted(1L, 1L, id)
            },
            enqueueCommand = { id, env -> followerEnqueued += id to env },
            onErrorFa = { throw AssertionError("Unexpected error: $it") }
        )
        assertTrue(followerProposed.isEmpty())
        assertTrue(followerEnqueued.isEmpty())
        assertFalse(followerDriver.hasDealerSecrets())

        val leaderDriver = MafiaLifecycleDriver()
        val leaderProposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val applied = HashSet<ActionId>()
        leaderDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = initial,
            localPlayerId = p1,
            localHpkeKeyPair = pairs.getValue(p1),
            verifiedHpkePublicKeys = pubs,
            sealerHook = sealer,
            securityRandom = random,
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 1_200L,
            isActionPendingOrApplied = { it in applied },
            proposeCommand = { id, env ->
                leaderProposed += id to env
                ProposalResult.Accepted(1L, 1L, id)
            },
            enqueueCommand = { _, _ -> throw AssertionError("Deal should use proposeCommand") },
            onErrorFa = { throw AssertionError("Unexpected error: $it") }
        )
        assertEquals(1, leaderProposed.size)
        assertTrue(leaderDriver.hasDealerSecrets())
        val dealCmd = MafiaBinaryCodec.decodeFromEnvelope(leaderProposed.single().second)
        assertTrue(dealCmd is MafiaCommand.CommitSealedRoleDeal)

        // Second drive before Raft applies must NOT double-propose
        leaderDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = initial,
            localPlayerId = p1,
            localHpkeKeyPair = pairs.getValue(p1),
            verifiedHpkePublicKeys = pubs,
            sealerHook = sealer,
            securityRandom = random,
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = 1_300L,
            isActionPendingOrApplied = { it in applied },
            proposeCommand = { id, env ->
                leaderProposed += id to env
                ProposalResult.Accepted(2L, 1L, id)
            },
            enqueueCommand = { _, _ -> },
            onErrorFa = { throw AssertionError("Unexpected error: $it") }
        )
        assertEquals(1, leaderProposed.size)
    }

    @Test
    fun dealerResolvesNight_detectiveOpensPrivateReport_andSecretsClearProperly() {
        val (pairs, pubs) = makeKeys()
        val roles = mapOf(
            p1 to MafiaRole.CITIZEN,
            p2 to MafiaRole.DETECTIVE,
            p3 to MafiaRole.DOCTOR,
            p4 to MafiaRole.GODFATHER,
            p5 to MafiaRole.CITIZEN
        )
        val (sm, _) = explicitDealMachine(MafiaConfig(), roles, pubs)
        var logIdx = 3L

        // Ack all players -> DAY_DISCUSSION -> DAY_VOTING -> tie -> NIGHT_ACTIONS
        for (pid in allPlayers) {
            apply(sm, MafiaCommand.AcknowledgeRoleSeen(pid, 1_200L + logIdx), logIdx++)
        }
        assertEquals(MafiaPhase.DAY_DISCUSSION, sm.state.phase)
        apply(sm, MafiaCommand.ExpireDiscussionTimer(1, sm.state.phaseDeadlineLogicalMs), logIdx++)
        assertEquals(MafiaPhase.DAY_VOTING, sm.state.phase)
        apply(sm, MafiaCommand.FinalizeDayVoting(1, forceOnTimeout = true, sm.state.phaseDeadlineLogicalMs), logIdx++)
        assertEquals(MafiaPhase.NIGHT_ACTIONS, sm.state.phase)

        // Submit valid sealed night actions for all 5 players (doctor self-saves, detective inspects godfather p4)
        val nightActions = mapOf(
            p1 to MafiaNightActionPayload(1, p1, MafiaNightActionType.CITIZEN_SLEEP, null),
            p2 to MafiaNightActionPayload(1, p2, MafiaNightActionType.DETECTIVE_INSPECT, p4),
            p3 to MafiaNightActionPayload(1, p3, MafiaNightActionType.DOCTOR_SAVE, p3),
            p4 to MafiaNightActionPayload(1, p4, MafiaNightActionType.MAFIA_VOTE_KILL, p3),
            p5 to MafiaNightActionPayload(1, p5, MafiaNightActionType.CITIZEN_SLEEP, null)
        )
        for ((actor, payload) in nightActions) {
            val sealed = MafiaDealGenerator.sealNightActionForDealer(
                roomId = roomId,
                matchId = sm.state.matchId,
                dealerPlayerId = p1,
                dealerHpkePublicKey = pubs.getValue(p1),
                payload = payload
            ).getOrThrow()
            apply(
                sm,
                MafiaCommand.SubmitSealedNightAction(actor, 1, sealed, sm.state.lastEventLogicalMs + 10L),
                logIdx++
            )
        }
        assertEquals(MafiaPhase.NIGHT_RESOLVE_PENDING, sm.state.phase)

        // Non-leader detective can open role card but does NOT enqueue resolution
        val detectiveDriver = MafiaLifecycleDriver()
        val detectiveEnqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        detectiveDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = p2,
            localHpkeKeyPair = pairs.getValue(p2),
            verifiedHpkePublicKeys = pubs,
            sealerHook = sealer,
            securityRandom = random,
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = sm.state.lastEventLogicalMs + 20L,
            isActionPendingOrApplied = { false },
            proposeCommand = { _, _ -> throw AssertionError("Non-leader must not propose") },
            enqueueCommand = { id, env -> detectiveEnqueued += id to env },
            onErrorFa = { throw AssertionError("Unexpected error: $it") }
        )
        assertEquals(MafiaRole.DETECTIVE, detectiveDriver.localRoleCard()?.role)
        assertTrue(detectiveEnqueued.isEmpty())

        // Dealer resolves night
        val dealerDriver = MafiaLifecycleDriver()
        val dealerEnqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        dealerDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = p1,
            localHpkeKeyPair = pairs.getValue(p1),
            verifiedHpkePublicKeys = pubs,
            sealerHook = sealer,
            securityRandom = random,
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = sm.state.lastEventLogicalMs + 20L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(1L, 1L, id) },
            enqueueCommand = { id, env -> dealerEnqueued += id to env },
            onErrorFa = { throw AssertionError("Unexpected error: $it") }
        )
        assertEquals(1, dealerEnqueued.size)
        val nightCmd = MafiaBinaryCodec.decodeFromEnvelope(dealerEnqueued.single().second) as MafiaCommand.CommitNightResolution
        assertTrue(nightCmd.morningReport.wasQuietNight)
        assertNotNull(nightCmd.sealedDetectiveReport)
        assertNotNull(nightCmd.updatedDealerSealedEnvelope)
        assertNull(nightCmd.finalRevealPayload)

        // Apply night resolution and verify updated dealer secret bundle persists doctor self-save
        apply(sm, nightCmd, logIdx++)
        assertEquals(MafiaPhase.MORNING_REPORT, sm.state.phase)
        val reopenedBundle = MafiaDealGenerator.openDealerSecretBundle(
            roomId = roomId,
            matchState = sm.state,
            dealerPlayerId = p1,
            dealerHpkeKeyPair = pairs.getValue(p1),
            sealerHook = sealer
        ).getOrThrow()
        assertEquals(1, reopenedBundle.doctorSelfSavesUsed)
        assertEquals(p3, reopenedBundle.lastDoctorSaveTargetId)

        // Detective opens sealed report (Godfather appears as non-mafia = false!)
        detectiveDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = p2,
            localHpkeKeyPair = pairs.getValue(p2),
            verifiedHpkePublicKeys = pubs,
            sealerHook = sealer,
            securityRandom = random,
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = sm.state.lastEventLogicalMs + 30L,
            isActionPendingOrApplied = { false },
            proposeCommand = { _, _ -> throw AssertionError("Non-leader must not propose") },
            enqueueCommand = { id, env -> detectiveEnqueued += id to env },
            onErrorFa = { throw AssertionError("Unexpected error: $it") }
        )
        assertEquals(1, detectiveDriver.localDetectiveReports().size)
        val report = detectiveDriver.localDetectiveReports().single()
        assertEquals(1, report.nightRound)
        assertEquals(p4, report.targetPlayerId)
        assertFalse(report.isMafiaResult)

        // Non-detective citizen p5 cannot populate detective reports
        val citizenDriver = MafiaLifecycleDriver()
        citizenDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = p5,
            localHpkeKeyPair = pairs.getValue(p5),
            verifiedHpkePublicKeys = pubs,
            sealerHook = sealer,
            securityRandom = random,
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = sm.state.lastEventLogicalMs + 30L,
            isActionPendingOrApplied = { false },
            proposeCommand = { _, _ -> throw AssertionError("Non-leader must not propose") },
            enqueueCommand = { _, _ -> },
            onErrorFa = { throw AssertionError("Unexpected error: $it") }
        )
        assertEquals(MafiaRole.CITIZEN, citizenDriver.localRoleCard()?.role)
        assertTrue(citizenDriver.localDetectiveReports().isEmpty())

        // Leaving IN_MATCH clears local secrets
        detectiveDriver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.LOBBY,
            state = sm.state,
            localPlayerId = p2,
            localHpkeKeyPair = pairs.getValue(p2),
            verifiedHpkePublicKeys = pubs,
            sealerHook = sealer,
            securityRandom = random,
            isLeader = false,
            isLeaderWithCommittedNoOp = false,
            nowMs = sm.state.lastEventLogicalMs + 40L,
            isActionPendingOrApplied = { false },
            proposeCommand = { _, _ -> throw AssertionError("Unexpected") },
            enqueueCommand = { _, _ -> },
            onErrorFa = { throw AssertionError("Unexpected error: $it") }
        )
        assertNull(detectiveDriver.localRoleCard())
        assertTrue(detectiveDriver.localDetectiveReports().isEmpty())

        dealerDriver.clearSecrets()
        assertFalse(dealerDriver.hasDealerSecrets())
        assertNull(dealerDriver.localRoleCard())
    }

    @Test
    fun dealerCommitsDayElimination_withRevealAndGameOverVerification() {
        val (pairs, pubs) = makeKeys()
        val roles = mapOf(
            p1 to MafiaRole.CITIZEN,
            p2 to MafiaRole.DETECTIVE,
            p3 to MafiaRole.DOCTOR,
            p4 to MafiaRole.GODFATHER,
            p5 to MafiaRole.CITIZEN
        )
        val (sm, _) = explicitDealMachine(
            MafiaConfig(enableDefensePhase = false, revealEliminatedRole = true),
            roles,
            pubs
        )
        var logIdx = 3L
        for (pid in allPlayers) {
            apply(sm, MafiaCommand.AcknowledgeRoleSeen(pid, 1_200L + logIdx), logIdx++)
        }
        apply(sm, MafiaCommand.ExpireDiscussionTimer(1, sm.state.phaseDeadlineLogicalMs), logIdx++)
        // All 4 citizens vote out godfather p4 -> game ends when dealer commits result
        for (pid in listOf(p1, p2, p3, p5)) {
            apply(sm, MafiaCommand.CastDayVote(pid, 1, p4, sm.state.lastEventLogicalMs + 10L), logIdx++)
        }
        apply(sm, MafiaCommand.CastDayVote(p4, 1, p1, sm.state.lastEventLogicalMs + 10L), logIdx++)
        assertEquals(p4, sm.state.pendingDayEliminationPlayerId)

        val driver = MafiaLifecycleDriver()
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            state = sm.state,
            localPlayerId = p1,
            localHpkeKeyPair = pairs.getValue(p1),
            verifiedHpkePublicKeys = pubs,
            sealerHook = sealer,
            securityRandom = random,
            isLeader = true,
            isLeaderWithCommittedNoOp = true,
            nowMs = sm.state.lastEventLogicalMs + 20L,
            isActionPendingOrApplied = { false },
            proposeCommand = { id, _ -> ProposalResult.Accepted(1L, 1L, id) },
            enqueueCommand = { id, env -> enqueued += id to env },
            onErrorFa = { throw AssertionError("Unexpected error: $it") }
        )

        assertEquals(1, enqueued.size)
        val cmd = MafiaBinaryCodec.decodeFromEnvelope(enqueued.single().second) as MafiaCommand.CommitDayEliminationResult
        assertEquals(p4, cmd.eliminatedPlayerId)
        assertEquals(MafiaRole.GODFATHER, cmd.revealedRole)
        assertNotNull(cmd.finalRevealPayload)
        assertNotNull(cmd.salt)

        val finished = apply(sm, cmd, logIdx)
        assertEquals(MafiaPhase.FINISHED, finished.phase)
    }
}
