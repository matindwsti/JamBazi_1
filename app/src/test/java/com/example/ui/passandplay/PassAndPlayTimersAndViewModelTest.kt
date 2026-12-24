package com.example.ui.passandplay

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.example.domain.model.AppPreferences
import com.example.domain.model.PlayerMatchRecord
import com.example.domain.repository.AppPreferencesRepository
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.EdgeOrientation
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.MafiaPhase
import com.example.game.mafia.MafiaRole
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpySecretRole
import com.example.governance.PlayerId
import com.example.session.SyncedTimerKeys
import com.example.ui.theme.AppThemeMode
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassAndPlayTimersAndViewModelTest {

    private val mafiaPlayers = listOf("علی", "بهار", "پارسا", "تارا", "جواد", "حمید")
    private val spyPlayers = listOf("یک", "دو", "سه", "چهار")

    @Test
    fun tickLogicalClock_pausesCompletelyDuringPrivacyHandoff() {
        val mafia = PassAndPlaySessionController()
        mafia.startMatch(MafiaConstants.GAME_ID, mafiaPlayers, seed = 101L)
        val mafiaLocked = mafia.uiState.value!!
        assertNotNull(mafiaLocked.pendingPrivacyHandoffForPlayerId)
        val mafiaClockBefore = mafiaLocked.snapshot.currentMonotonicMs
        val mafiaRemainingBefore = mafiaLocked.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]!!

        mafia.tickLogicalClock(5_000_000L)
        val mafiaAfterTick = mafia.uiState.value!!
        assertEquals(MafiaPhase.ROLE_REVEAL, mafiaAfterTick.snapshot.activeMafiaState?.phase)
        assertEquals(mafiaClockBefore, mafiaAfterTick.snapshot.currentMonotonicMs)
        assertEquals(
            mafiaRemainingBefore,
            mafiaAfterTick.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]
        )

        val spy = PassAndPlaySessionController()
        spy.startMatch(SpyConstants.GAME_ID, spyPlayers, seed = 102L)
        val spyLocked = spy.uiState.value!!
        assertNotNull(spyLocked.pendingPrivacyHandoffForPlayerId)
        val spyClockBefore = spyLocked.snapshot.currentMonotonicMs

        spy.tickLogicalClock(5_000_000L)
        val spyAfterTick = spy.uiState.value!!
        assertEquals(SpyRoundPhase.ROLE_REVEAL, spyAfterTick.snapshot.activeSpyState?.phase)
        assertEquals(spyClockBefore, spyAfterTick.snapshot.currentMonotonicMs)
    }

    @Test
    fun mafia_roleRevealGraceAndDiscussionAndDayVotingAndNightActionsAndMorningReportExpireCleanly() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(MafiaConstants.GAME_ID, mafiaPlayers, seed = 2027L)

        // Unlock first player so the handoff curtain is lifted, then expire ROLE_REVEAL grace.
        controller.confirmPrivacyHandoff()
        val revealRemaining = controller.uiState.value!!.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]!!
        assertTrue(revealRemaining > 0L)

        // Non-positive ticks are ignored.
        val clockBeforeNoOp = controller.uiState.value!!.snapshot.currentMonotonicMs
        controller.tickLogicalClock(0L)
        controller.tickLogicalClock(-5_000L)
        assertEquals(clockBeforeNoOp, controller.uiState.value!!.snapshot.currentMonotonicMs)

        // Advance past ROLE_REVEAL grace -> DAY_DISCUSSION.
        controller.tickLogicalClock(revealRemaining)
        val discussion = controller.uiState.value!!
        assertEquals(MafiaPhase.DAY_DISCUSSION, discussion.snapshot.activeMafiaState?.phase)
        assertNull(discussion.errorFa)

        // Tick 10 seconds inside DAY_DISCUSSION and verify synced timer decreases live.
        val discRemaining0 = discussion.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]!!
        controller.tickLogicalClock(10_000L)
        val discRemaining1 = controller.uiState.value!!.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]!!
        assertEquals(discRemaining0 - 10_000L, discRemaining1)

        // Advance to exact DAY_DISCUSSION deadline -> DAY_VOTING.
        controller.tickLogicalClock(discRemaining1)
        val dayVoting = controller.uiState.value!!
        assertEquals(MafiaPhase.DAY_VOTING, dayVoting.snapshot.activeMafiaState?.phase)
        assertNull(dayVoting.errorFa)

        // Expire DAY_VOTING with no votes -> NIGHT_ACTIONS (locked behind first player's handoff).
        val voteRemaining = dayVoting.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]!!
        controller.tickLogicalClock(voteRemaining)
        val nightLocked = controller.uiState.value!!
        assertEquals(MafiaPhase.NIGHT_ACTIONS, nightLocked.snapshot.activeMafiaState?.phase)
        assertNotNull(nightLocked.pendingPrivacyHandoffForPlayerId)
        assertNull(nightLocked.snapshot.localMafiaRoleCard)

        // Confirm handoff does NOT expire while locked; ticking while locked must be ignored.
        val nightClockLocked = nightLocked.snapshot.currentMonotonicMs
        controller.tickLogicalClock(999_999L)
        assertEquals(nightClockLocked, controller.uiState.value!!.snapshot.currentMonotonicMs)
        assertEquals(MafiaPhase.NIGHT_ACTIONS, controller.uiState.value!!.snapshot.activeMafiaState?.phase)

        // Unlock night handoff, then expire NIGHT_ACTIONS -> dealer resolution runs once -> MORNING_REPORT.
        controller.confirmPrivacyHandoff()
        val nightRemaining = controller.uiState.value!!.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]!!
        controller.tickLogicalClock(nightRemaining)
        val morning = controller.uiState.value!!
        assertEquals(MafiaPhase.MORNING_REPORT, morning.snapshot.activeMafiaState?.phase)
        assertNotNull(morning.snapshot.activeMafiaState?.lastMorningReport)
        val morningRoundNumber = morning.snapshot.activeMafiaState!!.lastMorningReport!!.roundNumber
        assertNull(morning.errorFa)

        // Duplicate tick before morning deadline does NOT re-resolve night or change report round.
        val morningRemaining0 = morning.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]!!
        controller.tickLogicalClock(1_000L)
        val morningAfterSmallTick = controller.uiState.value!!
        assertEquals(MafiaPhase.MORNING_REPORT, morningAfterSmallTick.snapshot.activeMafiaState?.phase)
        assertEquals(morningRoundNumber, morningAfterSmallTick.snapshot.activeMafiaState?.lastMorningReport?.roundNumber)
        assertEquals(
            morningRemaining0 - 1_000L,
            morningAfterSmallTick.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]
        )

        // Expire MORNING_REPORT -> advances to Day 2 DAY_DISCUSSION.
        val morningRemaining1 = morningAfterSmallTick.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]!!
        controller.tickLogicalClock(morningRemaining1)
        val day2 = controller.uiState.value!!
        assertEquals(MafiaPhase.DAY_DISCUSSION, day2.snapshot.activeMafiaState?.phase)
        assertEquals(2, day2.snapshot.activeMafiaState?.dayRound)
        assertNull(day2.errorFa)
    }

    @Test
    fun mafia_defenseAndEliminationVoteTimeoutsAdvanceCleanlyWithoutDuplicateErrors() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(MafiaConstants.GAME_ID, mafiaPlayers, seed = 2028L)

        // Reveal all roles normally so we can nominate a suspect into DEFENSE -> ELIMINATION_VOTE.
        for (i in mafiaPlayers.indices) {
            controller.confirmPrivacyHandoff()
            controller.acknowledgeMafiaRoleSeen()
        }
        assertEquals(MafiaPhase.DAY_DISCUSSION, controller.uiState.value!!.snapshot.activeMafiaState?.phase)
        controller.advanceMafiaDiscussion()
        assertEquals(MafiaPhase.DAY_VOTING, controller.uiState.value!!.snapshot.activeMafiaState?.phase)

        // Unanimously nominate player pnp_1 so state enters DEFENSE.
        val suspect = PlayerId("pnp_1")
        for (i in mafiaPlayers.indices) {
            val voter = controller.uiState.value!!.activePlayerId
            controller.castMafiaDayVote(if (voter == suspect) null else suspect)
        }
        val defense = controller.uiState.value!!
        assertEquals(MafiaPhase.DEFENSE, defense.snapshot.activeMafiaState?.phase)
        assertNull(defense.pendingPrivacyHandoffForPlayerId)

        val defenseRemaining = defense.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]!!
        controller.tickLogicalClock(defenseRemaining)
        val elimVote = controller.uiState.value!!
        assertEquals(MafiaPhase.ELIMINATION_VOTE, elimVote.snapshot.activeMafiaState?.phase)
        assertNull(elimVote.errorFa)

        // Repeat a small tick and verify no duplicate transition error occurs.
        val elimRemaining0 = elimVote.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MAFIA_PHASE]!!
        controller.tickLogicalClock(2_000L)
        assertEquals(MafiaPhase.ELIMINATION_VOTE, controller.uiState.value!!.snapshot.activeMafiaState?.phase)
        assertNull(controller.uiState.value!!.errorFa)

        // Expire ELIMINATION_VOTE with no votes -> transitions cleanly to NIGHT_ACTIONS (with handoff lock).
        controller.tickLogicalClock(elimRemaining0 - 2_000L)
        val afterElimTimeout = controller.uiState.value!!
        assertEquals(MafiaPhase.NIGHT_ACTIONS, afterElimTimeout.snapshot.activeMafiaState?.phase)
        assertNotNull(afterElimTimeout.pendingPrivacyHandoffForPlayerId)
        assertNull(afterElimTimeout.errorFa)
    }

    @Test
    fun spy_roleRevealDiscussionVotingAndFinalVotingAndGuessTimeoutsAdvanceCleanly() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(SpyConstants.GAME_ID, spyPlayers, seed = 3030L)

        // Unlock first player and expire ROLE_REVEAL grace -> DISCUSSION.
        controller.confirmPrivacyHandoff()
        val spyRevealGrace = controller.uiState.value!!.snapshot.activeSpyState!!.config.roleRevealGraceMs
        controller.tickLogicalClock(spyRevealGrace + 1_000L)
        val discussion = controller.uiState.value!!
        assertEquals(SpyRoundPhase.DISCUSSION, discussion.snapshot.activeSpyState?.phase)
        assertNull(discussion.errorFa)

        // Verify live discussion timer decreases on tick.
        val discRemaining0 = discussion.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.SPY_DISCUSSION]!!
        controller.tickLogicalClock(5_000L)
        val discRemaining1 = controller.uiState.value!!.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.SPY_DISCUSSION]!!
        assertEquals(discRemaining0 - 5_000L, discRemaining1)

        // Start mid-round accusation vote and let voting timer expire back to DISCUSSION.
        val accused = PlayerId("pnp_2")
        controller.startSpyAccusationVote(accused)
        val voting = controller.uiState.value!!
        assertEquals(SpyRoundPhase.VOTING, voting.snapshot.activeSpyState?.phase)
        val voteRemaining0 = voting.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.SPY_VOTE]!!
        assertTrue(voteRemaining0 > 0L)
        controller.tickLogicalClock(2_000L)
        assertEquals(
            voteRemaining0 - 2_000L,
            controller.uiState.value!!.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.SPY_VOTE]
        )
        controller.tickLogicalClock(voteRemaining0)
        val backToDiscussion = controller.uiState.value!!
        assertEquals(SpyRoundPhase.DISCUSSION, backToDiscussion.snapshot.activeSpyState?.phase)
        assertNull(backToDiscussion.errorFa)

        // Expire remaining DISCUSSION timer -> FINAL_VOTING.
        val discLeft = backToDiscussion.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.SPY_DISCUSSION]!!
        controller.tickLogicalClock(discLeft)
        val finalVoting = controller.uiState.value!!
        assertEquals(SpyRoundPhase.FINAL_VOTING, finalVoting.snapshot.activeSpyState?.phase)
        assertNull(finalVoting.errorFa)

        // Expire FINAL_VOTING with no votes -> dealer commits reveal cleanly.
        val finalVoteLeft = finalVoting.snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.SPY_VOTE]!!
        controller.tickLogicalClock(finalVoteLeft)
        val afterFinalVote = controller.uiState.value!!
        assertTrue(
            "Expected ROUND_REVEAL or MATCH_FINISHED after final vote timeout, got ${afterFinalVote.snapshot.activeSpyState?.phase}",
            afterFinalVote.snapshot.activeSpyState?.phase == SpyRoundPhase.ROUND_REVEAL ||
                afterFinalVote.snapshot.activeSpyState?.phase == SpyRoundPhase.MATCH_FINISHED
        )
        assertNull(afterFinalVote.errorFa)

        // Repeated ticks after round reveal/end are safe no-ops.
        val revealClock = afterFinalVote.snapshot.currentMonotonicMs
        controller.tickLogicalClock(10_000L)
        assertNull(controller.uiState.value!!.errorFa)
        assertTrue(controller.uiState.value!!.snapshot.currentMonotonicMs >= revealClock)
    }

    @Test
    fun spy_lastChanceGuessTimeoutTriggersDealerRevealOnce() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(SpyConstants.GAME_ID, spyPlayers, seed = 4040L)

        var spyPlayerId: PlayerId? = null
        for (i in spyPlayers.indices) {
            val pid = controller.uiState.value!!.activePlayerId
            controller.confirmPrivacyHandoff()
            val card = controller.uiState.value!!.snapshot.localSpyRoleCard
            assertNotNull(card)
            if (card!!.secretRole == SpySecretRole.SPY) {
                spyPlayerId = pid
            }
            controller.acknowledgeSpyRoleSeen()
        }
        assertNotNull("Expected a spy role to be dealt", spyPlayerId)
        assertEquals(SpyRoundPhase.DISCUSSION, controller.uiState.value!!.snapshot.activeSpyState?.phase)

        // Accuse and unanimously indict the real spy so round enters SPY_GUESS.
        controller.startSpyAccusationVote(spyPlayerId!!)
        val voters = controller.uiState.value!!.snapshot.activeSpyState!!.activePlayerIds - spyPlayerId!!
        for (voter in voters) {
            if (controller.uiState.value!!.snapshot.activeSpyState?.phase != SpyRoundPhase.VOTING) break
            controller.selectActivePlayer(voter)
            controller.castSpyVote(spyPlayerId)
        }
        val guessState = controller.uiState.value!!
        assertEquals(SpyRoundPhase.SPY_GUESS, guessState.snapshot.activeSpyState?.phase)
        val deadline = guessState.snapshot.activeSpyState!!.currentRound!!.spyGuessDeadlineLogicalMs!!
        val nowMs = guessState.snapshot.currentMonotonicMs
        val remaining = (deadline - nowMs).coerceAtLeast(0L)

        controller.tickLogicalClock(remaining)
        val afterGuessTimeout = controller.uiState.value!!
        assertEquals(SpyRoundPhase.ROUND_REVEAL, afterGuessTimeout.snapshot.activeSpyState?.phase)
        assertNotNull(afterGuessTimeout.snapshot.activeSpyState?.currentRound?.revealedOutcome)
        assertNull(afterGuessTimeout.errorFa)

        // Duplicate tick past timeout must remain stable and never mutate outcome.
        val outcomeBefore = afterGuessTimeout.snapshot.activeSpyState?.currentRound?.revealedOutcome
        controller.tickLogicalClock(30_000L)
        assertEquals(outcomeBefore, controller.uiState.value!!.snapshot.activeSpyState?.currentRound?.revealedOutcome)
        assertNull(controller.uiState.value!!.errorFa)
    }

    @Test
    fun passAndPlayViewModel_persistsOnlyNonSensitiveFlagsDetectsProcessDeathAndClearsOnDispose() {
        // 1. Fresh match stores ONLY non-sensitive metadata in SavedStateHandle.
        val activeHandle = SavedStateHandle()
        val vm = PassAndPlayViewModel(activeHandle)
        assertNull(vm.processDeathNoticeGameId.value)

        vm.startMatch(MafiaConstants.GAME_ID, mafiaPlayers, seed = 555L)
        assertNotNull(vm.uiState.value)
        assertEquals(
            setOf(PassAndPlayViewModel.KEY_HAD_ACTIVE_MATCH, PassAndPlayViewModel.KEY_LAST_GAME_ID),
            activeHandle.keys()
        )
        assertEquals(true, activeHandle.get<Boolean>(PassAndPlayViewModel.KEY_HAD_ACTIVE_MATCH))
        assertEquals(MafiaConstants.GAME_ID, activeHandle.get<String>(PassAndPlayViewModel.KEY_LAST_GAME_ID))
        // Ensure no role/key material appears anywhere in SavedStateHandle values.
        val serializedValues = activeHandle.keys().joinToString("|") { activeHandle.get<Any>(it).toString() }
        assertFalse(serializedValues.contains(MafiaRole.MAFIA.name))
        assertFalse(serializedValues.contains(MafiaRole.DOCTOR.name))
        assertFalse(serializedValues.contains(MafiaRole.DETECTIVE.name))

        // 2. Simulating ViewModel disposal via ViewModelStore.clear() calls clearSession().
        val store = ViewModelStore()
        store.put("pnp", vm)
        store.clear()
        assertNull("onCleared() must clear PassAndPlaySessionController state", vm.uiState.value)

        // 3. Simulating OS process death: brand-new ViewModel gets non-sensitive handle with hadActiveMatch=true.
        val restoredHandle = SavedStateHandle(
            mapOf(
                PassAndPlayViewModel.KEY_HAD_ACTIVE_MATCH to true,
                PassAndPlayViewModel.KEY_LAST_GAME_ID to MafiaConstants.GAME_ID
            )
        )
        val recreatedVm = PassAndPlayViewModel(restoredHandle)
        assertNull(recreatedVm.uiState.value)
        assertEquals(MafiaConstants.GAME_ID, recreatedVm.processDeathNoticeGameId.value)
        assertEquals(false, restoredHandle.get<Boolean>(PassAndPlayViewModel.KEY_HAD_ACTIVE_MATCH))
        assertNull(restoredHandle.get<String>(PassAndPlayViewModel.KEY_LAST_GAME_ID))

        recreatedVm.dismissProcessDeathNotice()
        assertNull(recreatedVm.processDeathNoticeGameId.value)

        // 4. Clean exit clears recovery flags so next launch does NOT trigger notice.
        recreatedVm.startMatch(SpyConstants.GAME_ID, spyPlayers, seed = 666L)
        assertEquals(true, restoredHandle.get<Boolean>(PassAndPlayViewModel.KEY_HAD_ACTIVE_MATCH))
        recreatedVm.exitSession()
        assertNull(recreatedVm.uiState.value)
        assertEquals(false, restoredHandle.get<Boolean>(PassAndPlayViewModel.KEY_HAD_ACTIVE_MATCH))
        val afterCleanExitVm = PassAndPlayViewModel(restoredHandle)
        assertNull(afterCleanExitVm.processDeathNoticeGameId.value)
    }

    @Test
    fun passAndPlayViewModel_immediateExitAndRematchCompletePersistence() = runBlocking {
        val repo = RecordingAppPreferencesRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = PassAndPlayViewModel(
                savedStateHandle = SavedStateHandle(),
                appPreferencesRepository = repo,
                clockEpochMs = { 1_700_000_000_000L },
                persistenceScope = scope
            )

            // (a) Immediate exit right after match finishes still persists in-flight write.
            val gate1 = CompletableDeferred<Unit>()
            repo.writeGate = gate1
            vm.startMatch(DotsAndBoxesConstants.GAME_ID, listOf("سارا", "علی"), seed = 1L)
            finishDotsAndBoxesMatch(vm.controller)
            assertTrue(vm.uiState.value!!.isMatchFinished)
            vm.exitSession()
            assertNull(vm.uiState.value)
            gate1.complete(Unit)
            withTimeout(2_000L) {
                while (repo.recorded.isEmpty()) kotlinx.coroutines.yield()
            }
            assertEquals(1, repo.recorded.size)
            val firstMatchId = repo.recorded.first().matchId

            // (b) Immediate rematch right after match finishes preserves previous finished record.
            val gate2 = CompletableDeferred<Unit>()
            repo.writeGate = gate2
            vm.startMatch(DotsAndBoxesConstants.GAME_ID, listOf("سارا", "علی"), seed = 2L)
            finishDotsAndBoxesMatch(vm.controller)
            vm.rematch()
            assertFalse(vm.uiState.value!!.isMatchFinished)
            gate2.complete(Unit)
            withTimeout(2_000L) {
                while (repo.recorded.size < 2) kotlinx.coroutines.yield()
            }
            assertEquals(2, repo.recorded.size)
            assertNotEquals(firstMatchId, repo.recorded[1].matchId)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun passAndPlayViewModel_deduplicatesEmissionsAndRetriesAfterTransientFailure() = runBlocking {
        val repo = RecordingAppPreferencesRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = PassAndPlayViewModel(
                savedStateHandle = SavedStateHandle(),
                appPreferencesRepository = repo,
                clockEpochMs = { 1_700_000_100_000L },
                persistenceScope = scope
            )

            // Fail first write transiently -> matchId must NOT be marked recorded!
            repo.failNextWrites = 1
            vm.startMatch(DotsAndBoxesConstants.GAME_ID, listOf("سارا", "علی"), seed = 10L)
            finishDotsAndBoxesMatch(vm.controller)
            assertEquals(1, repo.attemptedWrites)
            assertEquals(0, repo.recorded.size)

            // Re-emitting finished state (via exitSession enqueue) retries and succeeds once.
            vm.exitSession()
            assertEquals(2, repo.attemptedWrites)
            assertEquals(1, repo.recorded.size)

            // Duplicate emissions for an already-persisted finished match stay idempotent.
            vm.startMatch(DotsAndBoxesConstants.GAME_ID, listOf("مریم", "حسین"), seed = 11L)
            finishDotsAndBoxesMatch(vm.controller)
            val savedAfterFinish = repo.recorded.size
            assertEquals(2, savedAfterFinish)
            vm.exitSession()
            assertEquals(savedAfterFinish, repo.recorded.size)
            assertEquals(3, repo.attemptedWrites)
        } finally {
            scope.cancel()
        }
    }

    private fun finishDotsAndBoxesMatch(controller: PassAndPlaySessionController) {
        val state0 = controller.uiState.value!!.snapshot.activeDotsAndBoxesState!!
        val rows = state0.config.dotsRows
        val cols = state0.config.dotsCols
        for (r in 0 until rows) {
            for (c in 0 until cols - 1) {
                if (controller.uiState.value?.isMatchFinished == true) return
                controller.claimDotsAndBoxesEdge(BoardEdge(EdgeOrientation.HORIZONTAL, r, c))
            }
        }
        for (r in 0 until rows - 1) {
            for (c in 0 until cols) {
                if (controller.uiState.value?.isMatchFinished == true) return
                controller.claimDotsAndBoxesEdge(BoardEdge(EdgeOrientation.VERTICAL, r, c))
            }
        }
    }

    private class RecordingAppPreferencesRepository : AppPreferencesRepository {
        override val preferences: Flow<AppPreferences> = MutableStateFlow(AppPreferences())
        val recorded = mutableListOf<PlayerMatchRecord>()
        var attemptedWrites: Int = 0
        var failNextWrites: Int = 0
        var writeGate: CompletableDeferred<Unit>? = null

        override suspend fun setThemeMode(mode: AppThemeMode) = Unit
        override suspend fun setSoundEffectsEnabled(enabled: Boolean) = Unit
        override suspend fun setHapticsEnabled(enabled: Boolean) = Unit

        override suspend fun recordPlayerMatch(record: PlayerMatchRecord): Boolean {
            attemptedWrites += 1
            writeGate?.await()
            if (failNextWrites > 0) {
                failNextWrites -= 1
                throw IOException("Transient DataStore write failure")
            }
            if (recorded.any { it.matchId == record.matchId }) return false
            recorded.add(record)
            return true
        }
    }
}
