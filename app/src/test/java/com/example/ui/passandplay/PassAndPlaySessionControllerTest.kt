package com.example.ui.passandplay

import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.EdgeOrientation
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiPhase
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPhase
import com.example.game.mafia.MafiaRole
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschPhase
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyRoundPhase
import com.example.game.yogi.YogiConstants
import com.example.game.yogi.YogiPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassAndPlaySessionControllerTest {

    @Test
    fun startsAllSixGamesCleanlyWithExpectedInitialPrivacyState() {
        val controller = PassAndPlaySessionController()

        val configs = listOf(
            Triple(MenschConstants.GAME_ID, listOf("علی", "سارا"), false),
            Triple(DotsAndBoxesConstants.GAME_ID, listOf("رضا", "مینا"), false),
            Triple(KhafashiConstants.GAME_ID, listOf("امید", "نگار", "سینا"), false),
            Triple(YogiConstants.GAME_ID, listOf("پویا", "هستی", "مهسا"), false),
            Triple(MafiaConstants.GAME_ID, listOf("الف", "ب", "پ", "ت", "ث"), true),
            Triple(SpyConstants.GAME_ID, listOf("یک", "دو", "سه", "چهار"), true)
        )

        for ((gameId, names, expectsHandoff) in configs) {
            controller.startMatch(gameId = gameId, playerNames = names, seed = 42L)
            val state = controller.uiState.value
            assertNotNull("Expected state for $gameId", state)
            assertEquals(gameId, state!!.gameId)
            assertNull("Unexpected error on start for $gameId: ${state.errorFa}", state.errorFa)
            assertTrue("Expected activePlayerId in playerIds for $gameId", state.activePlayerId in state.playerIds)
            if (expectsHandoff) {
                assertEquals("Expected handoff lock for $gameId", state.activePlayerId, state.pendingPrivacyHandoffForPlayerId)
                assertNull(state.snapshot.localMafiaRoleCard)
                assertNull(state.snapshot.localSpyRoleCard)
            } else {
                assertNull("Did not expect handoff lock for $gameId", state.pendingPrivacyHandoffForPlayerId)
            }
        }
    }

    @Test
    fun menschRollsMovesWhenLegalAndRematches() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = MenschConstants.GAME_ID,
            playerNames = listOf("آرش", "الناز"),
            seed = 7L
        )
        val initial = controller.uiState.value!!
        assertNull(initial.pendingPrivacyHandoffForPlayerId)
        assertEquals(MenschPhase.AWAITING_ROLL, initial.snapshot.activeMenschState?.phase)

        controller.rollMenschDice()
        val afterRoll = controller.uiState.value!!
        assertNull(afterRoll.errorFa)
        val menschState = afterRoll.snapshot.activeMenschState!!
        assertTrue(menschState.rollCounter >= 1L)
        if (menschState.phase == MenschPhase.AWAITING_MOVE && menschState.legalPawnIndices.isNotEmpty()) {
            controller.moveMenschPawn(menschState.legalPawnIndices.first())
            assertNull(controller.uiState.value!!.errorFa)
        }

        controller.rematch()
        val rematched = controller.uiState.value!!
        assertEquals(MenschPhase.AWAITING_ROLL, rematched.snapshot.activeMenschState?.phase)
        assertEquals(0L, rematched.snapshot.activeMenschState?.rollCounter)
    }

    @Test
    fun dotsAndBoxesClaimsEdgeAndPassesTurnToNextPlayer() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = DotsAndBoxesConstants.GAME_ID,
            playerNames = listOf("کامران", "رها"),
            seed = 11L
        )
        val before = controller.uiState.value!!
        val firstTurn = before.activePlayerId

        controller.claimDotsAndBoxesEdge(BoardEdge(EdgeOrientation.HORIZONTAL, row = 0, col = 0))
        val after = controller.uiState.value!!
        assertNull(after.errorFa)
        assertEquals(1, after.snapshot.activeDotsAndBoxesState?.moveCount)
        assertTrue(after.activePlayerId != firstTurn)
    }

    @Test
    fun mafiaEnforcesPrivacyHandoffAcrossRoleRevealVotingDefenseAndNightResolution() {
        val controller = PassAndPlaySessionController()
        val names = listOf("علی", "بهار", "پارسا", "تارا", "جواد", "حمید")
        controller.startMatch(gameId = MafiaConstants.GAME_ID, playerNames = names, seed = 2026L)

        // Role reveal: every player is locked behind handoff and sees their card only after confirm
        val rolesByPlayer = linkedMapOf<String, MafiaRole>()
        for (i in names.indices) {
            val expectedPid = "pnp_$i"
            val locked = controller.uiState.value!!
            assertEquals(MafiaPhase.ROLE_REVEAL, locked.snapshot.activeMafiaState?.phase)
            assertEquals(expectedPid, locked.activePlayerId.value)
            assertEquals(expectedPid, locked.pendingPrivacyHandoffForPlayerId?.value)
            assertNull("Role card must stay hidden before confirm", locked.snapshot.localMafiaRoleCard)

            controller.confirmPrivacyHandoff()
            val unlocked = controller.uiState.value!!
            assertNull(unlocked.pendingPrivacyHandoffForPlayerId)
            val card = unlocked.snapshot.localMafiaRoleCard
            assertNotNull("Expected HPKE-decrypted role card for $expectedPid", card)
            rolesByPlayer[expectedPid] = card!!.role

            controller.acknowledgeMafiaRoleSeen()
            assertNull(controller.uiState.value!!.errorFa)
        }

        // Now all players saw their roles -> Day discussion (no handoff lock)
        val discussion = controller.uiState.value!!
        assertEquals(MafiaPhase.DAY_DISCUSSION, discussion.snapshot.activeMafiaState?.phase)
        assertNull(discussion.pendingPrivacyHandoffForPlayerId)
        assertNull(discussion.snapshot.localMafiaRoleCard)

        controller.advanceMafiaDiscussion()
        val voting = controller.uiState.value!!
        assertEquals(MafiaPhase.DAY_VOTING, voting.snapshot.activeMafiaState?.phase)
        assertTrue(voting.showsQuickPlayerSwitcher)
        assertNull(voting.pendingPrivacyHandoffForPlayerId)

        // All alive players vote for target (target votes for second player to avoid CANNOT_VOTE_FOR_SELF)
        val aliveIds = voting.snapshot.activeMafiaState!!.alivePlayerIds.toList()
        val target = aliveIds.first()
        val fallbackTarget = aliveIds.last()
        for (voter in aliveIds) {
            if (controller.uiState.value!!.snapshot.activeMafiaState?.phase != MafiaPhase.DAY_VOTING) break
            controller.selectActivePlayer(voter)
            controller.castMafiaDayVote(if (voter == target) fallbackTarget else target)
            assertNull(controller.uiState.value!!.errorFa)
        }

        // Handle optional defense and elimination vote
        if (controller.uiState.value!!.snapshot.activeMafiaState?.phase == MafiaPhase.DEFENSE) {
            controller.finishMafiaDefense()
            assertNull(controller.uiState.value!!.errorFa)
        }
        if (controller.uiState.value!!.snapshot.activeMafiaState?.phase == MafiaPhase.ELIMINATION_VOTE) {
            val elimVoters = controller.uiState.value!!.snapshot.activeMafiaState!!.alivePlayerIds.toList()
            for (voter in elimVoters) {
                if (controller.uiState.value!!.snapshot.activeMafiaState?.phase != MafiaPhase.ELIMINATION_VOTE) break
                controller.selectActivePlayer(voter)
                controller.castMafiaEliminationVote(approveElimination = false)
                assertNull(controller.uiState.value!!.errorFa)
            }
        }

        // Should now be in NIGHT_ACTIONS with strict handoff lock per alive player
        val nightStart = controller.uiState.value!!
        assertEquals(MafiaPhase.NIGHT_ACTIONS, nightStart.snapshot.activeMafiaState?.phase)
        val nightOrder = nightStart.snapshot.activeMafiaState!!.alivePlayerIds.toList()
        for (ignored in nightOrder.indices) {
            val cur = controller.uiState.value!!
            if (cur.snapshot.activeMafiaState?.phase != MafiaPhase.NIGHT_ACTIONS) break
            val pid = cur.activePlayerId
            assertEquals(pid, cur.pendingPrivacyHandoffForPlayerId)
            assertNull(cur.snapshot.localMafiaRoleCard)

            controller.confirmPrivacyHandoff()
            val unlocked = controller.uiState.value!!
            val role = unlocked.snapshot.localMafiaRoleCard!!.role
            val otherTarget = nightOrder.firstOrNull { it != pid }
            val actionType = when (role) {
                MafiaRole.GODFATHER, MafiaRole.MAFIA -> MafiaNightActionType.MAFIA_VOTE_KILL
                MafiaRole.DOCTOR -> MafiaNightActionType.DOCTOR_SAVE
                MafiaRole.DETECTIVE -> MafiaNightActionType.DETECTIVE_INSPECT
                MafiaRole.SNIPER -> MafiaNightActionType.SNIPER_SHOOT
                MafiaRole.CITIZEN -> MafiaNightActionType.CITIZEN_SLEEP
            }
            val actionTarget = when (actionType) {
                MafiaNightActionType.CITIZEN_SLEEP -> null
                MafiaNightActionType.SNIPER_SHOOT -> null // hold shot
                MafiaNightActionType.DOCTOR_SAVE -> pid
                else -> otherTarget
            }
            controller.submitMafiaNightAction(actionType, actionTarget)
            assertNull("Night action failed for $pid ($role): ${controller.uiState.value!!.errorFa}", controller.uiState.value!!.errorFa)
        }

        val morning = controller.uiState.value!!
        assertTrue(
            "Expected MORNING_REPORT or FINISHED, got ${morning.snapshot.activeMafiaState?.phase}",
            morning.snapshot.activeMafiaState?.phase == MafiaPhase.MORNING_REPORT ||
                morning.snapshot.activeMafiaState?.phase == MafiaPhase.FINISHED
        )

        controller.rematch()
        val rematched = controller.uiState.value!!
        assertEquals(MafiaPhase.ROLE_REVEAL, rematched.snapshot.activeMafiaState?.phase)
        assertNotNull(rematched.pendingPrivacyHandoffForPlayerId)
        assertNull(rematched.snapshot.localMafiaRoleCard)
    }

    @Test
    fun spyEnforcesPrivacyHandoffAcrossRoleRevealDiscussionAndVoting() {
        val controller = PassAndPlaySessionController()
        val names = listOf("نوید", "سمیرا", "فرهاد", "لیلا")
        controller.startMatch(gameId = SpyConstants.GAME_ID, playerNames = names, seed = 99L)

        var spyCount = 0
        for (i in names.indices) {
            val locked = controller.uiState.value!!
            assertEquals(SpyRoundPhase.ROLE_REVEAL, locked.snapshot.activeSpyState?.phase)
            assertEquals("pnp_$i", locked.pendingPrivacyHandoffForPlayerId?.value)
            assertNull(locked.snapshot.localSpyRoleCard)

            controller.confirmPrivacyHandoff()
            val card = controller.uiState.value!!.snapshot.localSpyRoleCard
            assertNotNull("Expected HPKE-decrypted Spy card for pnp_$i", card)
            if (card!!.isSpy) spyCount++

            controller.acknowledgeSpyRoleSeen()
            assertNull(controller.uiState.value!!.errorFa)
        }
        assertTrue("Expected at least 1 spy", spyCount >= 1)

        val discussion = controller.uiState.value!!
        assertEquals(SpyRoundPhase.DISCUSSION, discussion.snapshot.activeSpyState?.phase)
        assertNull(discussion.pendingPrivacyHandoffForPlayerId)
        assertNull(discussion.snapshot.localSpyRoleCard)

        val accused = discussion.snapshot.roomState.participants.keys.first { it != discussion.activePlayerId }
        controller.startSpyAccusationVote(accused)
        assertNull(controller.uiState.value!!.errorFa)
        assertEquals(SpyRoundPhase.VOTING, controller.uiState.value!!.snapshot.activeSpyState?.phase)

        controller.rematch()
        assertEquals(SpyRoundPhase.ROLE_REVEAL, controller.uiState.value!!.snapshot.activeSpyState?.phase)
        assertNotNull(controller.uiState.value!!.pendingPrivacyHandoffForPlayerId)
    }

    @Test
    fun khafashiStartsCountingAndAdvancesTurn() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = KhafashiConstants.GAME_ID,
            playerNames = listOf("آیدا", "کیان", "سحر"),
            seed = 15L
        )
        assertEquals(KhafashiPhase.INITIAL_SWAP_PREVIEW, controller.uiState.value!!.snapshot.activeKhafashiState?.phase)
        controller.startKhafashiCountingRound()
        val counting = controller.uiState.value!!
        assertNull(counting.errorFa)
        assertEquals(KhafashiPhase.COUNTING, counting.snapshot.activeKhafashiState?.phase)
        val firstTurn = counting.activePlayerId

        controller.completeKhafashiCountStep(expectedStep = 1)
        val afterStep = controller.uiState.value!!
        assertNull(afterStep.errorFa)
        assertTrue(afterStep.activePlayerId != firstTurn)

        controller.rematch()
        assertEquals(KhafashiPhase.INITIAL_SWAP_PREVIEW, controller.uiState.value!!.snapshot.activeKhafashiState?.phase)
    }

    @Test
    fun yogiDrawsAdoptsPoseAndAdvancesTurn() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = YogiConstants.GAME_ID,
            playerNames = listOf("میلاد", "نسترن", "یاسمین"),
            seed = 21L
        )
        val initial = controller.uiState.value!!
        assertEquals(YogiPhase.TURN_DRAW, initial.snapshot.activeYogiState?.phase)
        val firstTurn = initial.activePlayerId

        controller.drawYogiCard()
        val afterDraw = controller.uiState.value!!
        assertNull(afterDraw.errorFa)
        assertEquals(YogiPhase.POSE_ADOPT, afterDraw.snapshot.activeYogiState?.phase)

        controller.confirmYogiPoseAdopted()
        val afterAdopt = controller.uiState.value!!
        assertNull(afterAdopt.errorFa)
        assertTrue(afterAdopt.activePlayerId != firstTurn)

        controller.rematch()
        assertEquals(YogiPhase.TURN_DRAW, controller.uiState.value!!.snapshot.activeYogiState?.phase)
    }
}
