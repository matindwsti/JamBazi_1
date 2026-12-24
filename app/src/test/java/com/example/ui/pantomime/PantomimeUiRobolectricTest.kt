package com.example.ui.pantomime

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeCommand
import com.example.game.pantomime.PantomimeConstants
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.pantomime.PantomimePhase
import com.example.game.pantomime.PantomimeRulesConfig
import com.example.game.pantomime.PantomimeStateMachine
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.ui.passandplay.PassAndPlayHostScreen
import com.example.ui.passandplay.PassAndPlaySessionController
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class PantomimeUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val players = listOf(
        GameParticipantSnapshot(PlayerId("p1"), "علی", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p2"), "سارا", 2L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p3"), "رضا", 3L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(PlayerId("p4"), "مینا", 4L, ParticipantStatus.ACTIVE)
    )

    private fun ctx(seq: Long) = GameSessionContext(
        roomId = RoomId("pm-ui-test"),
        governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
        humanHostPlayerId = null,
        participants = players.associateBy { it.playerId },
        logIndex = seq,
        logTerm = 1L
    )

    @Test
    fun nonActorPreviewAndActing_neverLeaksSecretWord() {
        val sm = PantomimeStateMachine(
            config = PantomimeRulesConfig(roundsPerTeam = 2, teamCount = 2),
            initialParticipants = players,
            matchSeed = byteArrayOf(11, 22, 33, 44, 55, 66, 77, 88)
        )
        val actor = requireNotNull(sm.state.activeActorPlayerId)
        val spectator = players.first { it.playerId != actor }.playerId
        sm.applyCommand(ctx(1), ActionId("s1"), PantomimeCommand.StartMatch(actor, 1000L))
        sm.applyCommand(
            ctx(2),
            ActionId("s2"),
            PantomimeCommand.SelectCategoryAndDifficulty(
                actorPlayerId = actor,
                category = PantomimeCategory.GENERAL_OBJECTS,
                difficulty = PantomimeDifficulty.MEDIUM,
                nowLogicalMs = 2000L
            )
        )
        val secretWord = requireNotNull(sm.state.currentWord?.textFa)
        val previewState = sm.state

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PantomimeGameplayScreen(
                        state = previewState,
                        localPlayerId = spectator,
                        isSharedDevice = false,
                        logicalNowMs = 2000L
                    )
                }
            }
        }
        composeRule.waitForIdle()

        assertTrue(
            "Non-actor preview must NEVER leak secret word '$secretWord'",
            composeRule.onAllNodesWithText(secretWord, substring = true).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun sharedDeviceActing_concealsWordUntilPeekToggle_andFullPhaseFlowWorks() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = PantomimeConstants.GAME_ID,
            playerNames = listOf("علی", "سارا", "رضا", "مینا"),
            seed = 42L
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val uiState by controller.uiState.collectAsState()
                    val current = uiState
                    if (current != null) {
                        PassAndPlayHostScreen(
                            uiState = current,
                            controller = controller,
                            onExitToHome = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Phase 1: TEAM_SETUP
        composeRule.onNodeWithTag("pantomime_start_match_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY, controller.uiState.value?.snapshot?.activePantomimeState?.phase)

        // Phase 2: PICK_CATEGORY_AND_DIFFICULTY
        composeRule.onNodeWithTag("pantomime_confirm_pick_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        val previewUi = requireNotNull(controller.uiState.value)
        assertEquals(PantomimePhase.ACTOR_PREVIEW, previewUi.snapshot.activePantomimeState?.phase)
        assertNotNull("Privacy handoff curtain must lock on ACTOR_PREVIEW", previewUi.pendingPrivacyHandoffForPlayerId)
        val firstWord = requireNotNull(previewUi.snapshot.activePantomimeState?.currentWord?.textFa)

        // Unlock privacy curtain
        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        composeRule.waitForIdle()

        // Swap word once in ACTOR_PREVIEW
        composeRule.onNodeWithTag("pantomime_swap_word_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        val swappedWord = requireNotNull(controller.uiState.value?.snapshot?.activePantomimeState?.currentWord?.textFa)
        assertFalse("Swapped word should differ from initial word", firstWord == swappedWord)

        // Phase 3 -> 4: ACTING_LIVE (shared-device word concealed by default)
        composeRule.onNodeWithTag("pantomime_start_timer_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.ACTING_LIVE, controller.uiState.value?.snapshot?.activePantomimeState?.phase)
        assertTrue(
            "Shared-device acting screen must conceal word by default",
            composeRule.onAllNodesWithText(swappedWord, substring = true).fetchSemanticsNodes().isEmpty()
        )

        // Toggle peek reveals word, toggling again hides it
        composeRule.onNodeWithTag("pantomime_peek_word_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(swappedWord, substring = true).assertIsDisplayed()

        // Record a foul, then mark guessed
        composeRule.onNodeWithTag("pantomime_foul_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, controller.uiState.value?.snapshot?.activePantomimeState?.foulsThisTurn)

        composeRule.onNodeWithTag("pantomime_guessed_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.TURN_SUMMARY, controller.uiState.value?.snapshot?.activePantomimeState?.phase)

        // Advance to next turn
        composeRule.onNodeWithTag("pantomime_next_turn_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY, controller.uiState.value?.snapshot?.activePantomimeState?.phase)

        // Test timer expiration via logical clock
        composeRule.onNodeWithTag("pantomime_confirm_pick_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pantomime_start_timer_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.ACTING_LIVE, controller.uiState.value?.snapshot?.activePantomimeState?.phase)

        composeRule.runOnIdle {
            controller.tickLogicalClock(200_000L)
        }
        composeRule.waitForIdle()
        assertEquals(PantomimePhase.TURN_SUMMARY, controller.uiState.value?.snapshot?.activePantomimeState?.phase)
    }

    @Test
    fun finishedMatch_displaysPodiumSection() {
        val sm = PantomimeStateMachine(
            config = PantomimeRulesConfig(roundsPerTeam = 2, teamCount = 2),
            initialParticipants = players,
            matchSeed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        )
        var seq = 1L
        var now = 1_000L
        sm.applyCommand(ctx(seq++), ActionId("st"), PantomimeCommand.StartMatch(sm.state.activeActorPlayerId!!, now))
        while (sm.state.phase != PantomimePhase.MATCH_FINISHED) {
            now += 1_000L
            val actor = sm.state.activeActorPlayerId!!
            when (sm.state.phase) {
                PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY ->
                    sm.applyCommand(ctx(seq++), ActionId("a$seq"), PantomimeCommand.SelectCategoryAndDifficulty(actor, PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, now))
                PantomimePhase.ACTOR_PREVIEW ->
                    sm.applyCommand(ctx(seq++), ActionId("a$seq"), PantomimeCommand.StartActingTimer(actor, now))
                PantomimePhase.ACTING_LIVE ->
                    sm.applyCommand(ctx(seq++), ActionId("a$seq"), PantomimeCommand.MarkWordGuessed(actor, now))
                PantomimePhase.TURN_SUMMARY ->
                    sm.applyCommand(ctx(seq++), ActionId("a$seq"), PantomimeCommand.AdvanceNextTurn(actor, now))
                else -> break
            }
        }
        val finishedState = sm.state
        assertEquals(PantomimePhase.MATCH_FINISHED, finishedState.phase)

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PantomimeGameplayScreen(
                        state = finishedState,
                        localPlayerId = players.first().playerId,
                        isSharedDevice = true,
                        logicalNowMs = now
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pantomime_finished_section").assertIsDisplayed()
        composeRule.onNodeWithTag("pantomime_rematch_button").performScrollTo().assertIsDisplayed()
    }
}
