package com.example.session.runtime

import com.example.game.core.GameParticipantSnapshot
import com.example.game.dotsandboxes.DotsAndBoxesBinaryCodec
import com.example.game.dotsandboxes.DotsAndBoxesCommand
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.khafashi.KhafashiBinaryCodec
import com.example.game.khafashi.KhafashiCommand
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.khafashi.KhafashiPhase
import com.example.game.yogi.YogiBinaryCodec
import com.example.game.yogi.YogiCommand
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiMatchState
import com.example.game.yogi.YogiPhase
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceCodec
import com.example.governance.RoomGovernanceCommand
import com.example.governance.RoomId
import com.example.governance.RoomState
import com.example.governance.VoteResolution
import com.example.raft.core.ProposalResult
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.SyncedTimerKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTimerCoordinatorTest {

    private val roomId = RoomId("room-timer-test")
    private val p1 = PlayerId("p1")
    private val p2 = PlayerId("p2")
    private val participantsMap = linkedMapOf(
        p1 to GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
        p2 to GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
    )
    private val turnOrder = listOf(p1, p2)

    private fun newDotsAndBoxesState(turnStartedAtMs: Long?): DotsAndBoxesMatchState =
        DotsAndBoxesMatchState(
            config = DotsAndBoxesConfig(turnTimeLimitMs = 10_000L),
            phase = DotsAndBoxesPhase.PLAYING,
            participants = participantsMap,
            turnOrder = turnOrder,
            currentTurnPlayerId = p1,
            turnSequenceNumber = 3L,
            turnStartedAtLogicalMs = turnStartedAtMs,
            horizontalEdges = emptyList(),
            verticalEdges = emptyList(),
            boxOwners = emptyList(),
            scores = mapOf(p1 to 0, p2 to 0)
        )

    @Test
    fun computeSyncedTimersSnapshot_returnsEmptyWhenIdle_andComputesAndClampsActiveTimers() {
        val coordinator = SessionTimerCoordinator()

        // No room state -> empty
        assertTrue(
            coordinator.computeSyncedTimersSnapshot(
                SessionTimerInput(activeRoomId = roomId, roomState = null),
                nowMs = 1_000L
            ).isEmpty()
        )

        // Idle room with no active vote or games -> empty
        val idleRoom = RoomState(roomId = roomId)
        assertTrue(
            coordinator.computeSyncedTimersSnapshot(
                SessionTimerInput(activeRoomId = roomId, roomState = idleRoom),
                nowMs = 1_000L
            ).isEmpty()
        )

        // Active early termination vote + active Dots & Boxes turn
        val openVote = EarlyTerminationVoteState(
            voteId = "vote-1",
            proposedBy = p1,
            startedAtLogicalMs = 10_000L,
            expiresAtLogicalMs = 25_000L,
            eligibleVoters = setOf(p1, p2),
            votes = mapOf(p1 to true),
            resolution = VoteResolution.OPEN
        )
        val dbState = newDotsAndBoxesState(turnStartedAtMs = 10_000L)
        val activeInput = SessionTimerInput(
            activeRoomId = roomId,
            roomState = idleRoom.copy(activeVote = openVote),
            dotsAndBoxes = dbState
        )

        // Anchored within 250ms skew tolerance -> anchors to 10_000L
        val midSnapshot = coordinator.computeSyncedTimersSnapshot(activeInput, nowMs = 10_100L)
        assertEquals(14_900L, midSnapshot[SyncedTimerKeys.EARLY_TERMINATION_VOTE])
        assertEquals(9_900L, midSnapshot[SyncedTimerKeys.DOTS_AND_BOXES_TURN])

        // Past both deadlines -> clamped at 0L
        val expiredSnapshot = coordinator.computeSyncedTimersSnapshot(activeInput, nowMs = 30_000L)
        assertEquals(0L, expiredSnapshot[SyncedTimerKeys.EARLY_TERMINATION_VOTE])
        assertEquals(0L, expiredSnapshot[SyncedTimerKeys.DOTS_AND_BOXES_TURN])

        // Cooldown is emitted only while remaining > 0L
        val failedVote = openVote.copy(resolution = VoteResolution.EXPIRED_TIMEOUT)
        val cooldownInput = SessionTimerInput(
            activeRoomId = roomId,
            roomState = idleRoom.copy(
                activeVote = null,
                lastCompletedVote = failedVote,
                nextEarlyTerminationAllowedAtMs = 60_000L
            )
        )
        val activeCooldown = coordinator.computeSyncedTimersSnapshot(cooldownInput, nowMs = 30_000L)
        assertEquals(30_000L, activeCooldown[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN])
        val expiredCooldown = coordinator.computeSyncedTimersSnapshot(cooldownInput, nowMs = 65_000L)
        assertFalse(SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN in expiredCooldown)
    }

    @Test
    fun localAnchoredRemainingMs_respectsSkewTolerance_andResetClearsAnchors() {
        val coordinator = SessionTimerCoordinator()

        // Within 250ms of remote start -> anchors to remote start (1_000L)
        assertEquals(
            4_800L,
            coordinator.localAnchoredRemainingMs("k1", remoteStartedAtMs = 1_000L, durationMs = 5_000L, nowMs = 1_200L)
        )
        // More than 250ms ahead of remote start -> anchors to local nowMs (5_000L)
        assertEquals(
            5_000L,
            coordinator.localAnchoredRemainingMs("k2", remoteStartedAtMs = 1_000L, durationMs = 5_000L, nowMs = 5_000L)
        )
        assertEquals(
            4_000L,
            coordinator.localAnchoredRemainingMs("k2", remoteStartedAtMs = 1_000L, durationMs = 5_000L, nowMs = 6_000L)
        )

        // reset() clears anchors so k2 re-anchors cleanly to 10_000L
        coordinator.reset()
        assertEquals(
            5_000L,
            coordinator.localAnchoredRemainingMs("k2", remoteStartedAtMs = 1_000L, durationMs = 5_000L, nowMs = 10_000L)
        )
    }

    @Test
    fun driveLogicalTimeouts_isStrictNoOpWhenNotLeaderWithCommittedNoOp() {
        val coordinator = SessionTimerCoordinator()
        val expiredVote = EarlyTerminationVoteState(
            voteId = "vote-no-op",
            proposedBy = p1,
            startedAtLogicalMs = 1_000L,
            expiresAtLogicalMs = 5_000L,
            eligibleVoters = setOf(p1, p2),
            votes = mapOf(p1 to true),
            resolution = VoteResolution.OPEN
        )
        val input = SessionTimerInput(
            activeRoomId = roomId,
            roomState = RoomState(roomId = roomId, activeVote = expiredVote)
        )
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        var callbacksCalled = 0

        coordinator.driveLogicalTimeouts(
            input = input,
            isLeaderWithCommittedNoOp = false,
            nowMs = 50_000L,
            isActionApplied = { false },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(1L, 1L, id)
            },
            onDriveUnoTimeout = { callbacksCalled++ },
            onDriveHaftKhabisTimeout = { callbacksCalled++ },
            onDriveChaharBargTimeout = { callbacksCalled++ },
            onDriveHokmTimeout = { callbacksCalled++ }
        )

        assertTrue(proposed.isEmpty())
        assertEquals(0, callbacksCalled)
    }

    @Test
    fun driveLogicalTimeouts_dispatchesExpectedCommands_invokesCardCallbacks_andDeduplicatesAppliedActions() {
        val coordinator = SessionTimerCoordinator()
        val expiredVote = EarlyTerminationVoteState(
            voteId = "vote-exp",
            proposedBy = p1,
            startedAtLogicalMs = 1_000L,
            expiresAtLogicalMs = 5_000L,
            eligibleVoters = setOf(p1, p2),
            votes = mapOf(p1 to true),
            resolution = VoteResolution.OPEN
        )
        val dbState = newDotsAndBoxesState(turnStartedAtMs = 1_000L).copy(turnSequenceNumber = 2L)
        val khState = KhafashiMatchState(
            matchId = "kh-1",
            config = KhafashiConfig(turnTimerSeconds = 10),
            phase = KhafashiPhase.COUNTING,
            participants = participantsMap,
            turnOrder = turnOrder,
            currentTurnPlayerId = p1,
            currentStep = 4,
            swapNumberA = 3,
            swapNumberB = 6,
            activeRules = emptyList(),
            remainingNumberPool = emptyList(),
            remainingMissionPool = emptyList(),
            mistakesByPlayer = mapOf(p1 to 0, p2 to 0),
            completedRunsCount = 0,
            roundAttemptSeq = 1,
            turnSequenceNumber = 7L,
            turnStartedAtLogicalMs = 1_000L
        )
        val ygState = YogiMatchState(
            matchId = "yg-1",
            config = YogiConfig(poseAdoptTimerSeconds = 10),
            phase = YogiPhase.POSE_ADOPT,
            participants = participantsMap,
            turnOrder = turnOrder,
            currentTurnPlayerId = p1,
            deckRemaining = emptyList(),
            activeConstraintsByPlayer = emptyMap(),
            livesRemainingByPlayer = mapOf(p1 to 2, p2 to 2),
            maxConstraintsHeldByPlayer = mapOf(p1 to 0, p2 to 0),
            turnsSurvivedByPlayer = mapOf(p1 to 0, p2 to 0),
            turnSequenceNumber = 5L,
            phaseStartedAtLogicalMs = 1_000L
        )
        val input = SessionTimerInput(
            activeRoomId = roomId,
            roomState = RoomState(roomId = roomId, activeVote = expiredVote),
            dotsAndBoxes = dbState,
            khafashi = khState,
            yogi = ygState
        )

        val applied = HashSet<ActionId>()
        val proposed = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val cardCallbacks = mutableListOf<String>()

        // Anchor timers first at t=1_000L so t=12_000L crosses all deadlines
        coordinator.computeSyncedTimersSnapshot(input, nowMs = 1_000L)

        coordinator.driveLogicalTimeouts(
            input = input,
            isLeaderWithCommittedNoOp = true,
            nowMs = 12_000L,
            isActionApplied = { it in applied },
            proposeCommand = { id, env ->
                applied += id
                proposed += id to env
                ProposalResult.Accepted(proposed.size.toLong(), 1L, id)
            },
            onDriveUnoTimeout = { cardCallbacks += "uno" },
            onDriveHaftKhabisTimeout = { cardCallbacks += "hk" },
            onDriveChaharBargTimeout = { cardCallbacks += "cb" },
            onDriveHokmTimeout = { cardCallbacks += "hokm" }
        )

        assertEquals(4, proposed.size)
        assertEquals(listOf("uno", "hk", "cb", "hokm"), cardCallbacks)
        assertTrue(
            RoomGovernanceCodec.decodeFromEnvelope(proposed[0].second)
                is RoomGovernanceCommand.ResolveEarlyTerminationTimeout
        )
        assertTrue(
            DotsAndBoxesBinaryCodec.decodeFromEnvelope(proposed[1].second)
                is DotsAndBoxesCommand.ExpireTurnTimer
        )
        assertTrue(
            KhafashiBinaryCodec.decodeFromEnvelope(proposed[2].second)
                is KhafashiCommand.ExpireStepTimer
        )
        assertTrue(
            YogiBinaryCodec.decodeFromEnvelope(proposed[3].second)
                is YogiCommand.ExpirePoseTimer
        )

        // Second tick with same applied set MUST NOT double-enqueue any timeout command
        proposed.clear()
        coordinator.driveLogicalTimeouts(
            input = input,
            isLeaderWithCommittedNoOp = true,
            nowMs = 13_000L,
            isActionApplied = { it in applied },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(99L, 1L, id)
            }
        )
        assertTrue(proposed.isEmpty())

        // Dots & Boxes with null turnStartedAtLogicalMs emits StartTurnClock
        val unstartedDbInput = SessionTimerInput(
            activeRoomId = roomId,
            roomState = RoomState(roomId = roomId),
            dotsAndBoxes = dbState.copy(turnStartedAtLogicalMs = null)
        )
        coordinator.driveLogicalTimeouts(
            input = unstartedDbInput,
            isLeaderWithCommittedNoOp = true,
            nowMs = 14_000L,
            isActionApplied = { it in applied },
            proposeCommand = { id, env ->
                proposed += id to env
                ProposalResult.Accepted(100L, 1L, id)
            }
        )
        assertEquals(1, proposed.size)
        assertTrue(
            DotsAndBoxesBinaryCodec.decodeFromEnvelope(proposed.single().second)
                is DotsAndBoxesCommand.StartTurnClock
        )
    }
}
