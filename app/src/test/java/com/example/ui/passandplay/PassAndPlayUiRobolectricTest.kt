package com.example.ui.passandplay

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.mafia.MafiaConstants
import com.example.game.spy.SpyConstants
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.JamBaziTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-mdpi")
class PassAndPlayUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun launchMenschFromHome_showsBoardAndTurnStripWithoutPrivacyHandoff() {
        val registry = DefaultGameRegistry.create()
        val viewModel = HomeViewModel(registry)

        composeRule.setContent {
            AppRoot(gameRegistry = registry, homeViewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_pass_and_play_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pass_and_play_picker_item_mensch")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pass_and_play_setup_start_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_turn_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertDoesNotExist()
    }

    @Test
    fun mafiaPassAndPlay_unlocksRoleAndRelocksAfterAcknowledge() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = MafiaConstants.GAME_ID,
            playerNames = listOf("الف", "ب", "پ", "ت", "ث"),
            seed = 123L
        )

        composeRule.setContent {
            val state = androidx.compose.runtime.produceState(initialValue = controller.uiState.value) {
                controller.uiState.collect { value = it }
            }
            JamBaziTheme {
                state.value?.let { current ->
                    PassAndPlayHostScreen(
                        uiState = current,
                        controller = controller,
                        onExitToHome = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pnp_handoff_overlay").assertDoesNotExist()
        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_ack_role_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("mafia_revealed_role_title").assertDoesNotExist()
    }

    @Test
    fun spyAndDotsAndBoxes_renderCleanlyOnNarrowPhoneViewport() {
        val spyController = PassAndPlaySessionController()
        spyController.startMatch(
            gameId = SpyConstants.GAME_ID,
            playerNames = listOf("یک", "دو", "سه", "چهار"),
            seed = 55L
        )
        val dotsController = PassAndPlaySessionController()
        dotsController.startMatch(
            gameId = DotsAndBoxesConstants.GAME_ID,
            playerNames = listOf("آبی", "قرمز"),
            seed = 55L
        )

        val activeMode = androidx.compose.runtime.mutableStateOf("spy")
        composeRule.setContent {
            val spyState = androidx.compose.runtime.produceState(initialValue = spyController.uiState.value) {
                spyController.uiState.collect { value = it }
            }
            val dotsState = androidx.compose.runtime.produceState(initialValue = dotsController.uiState.value) {
                dotsController.uiState.collect { value = it }
            }
            JamBaziTheme {
                if (activeMode.value == "spy") {
                    spyState.value?.let {
                        PassAndPlayHostScreen(uiState = it, controller = spyController, onExitToHome = {})
                    }
                } else {
                    dotsState.value?.let {
                        PassAndPlayHostScreen(uiState = it, controller = dotsController, onExitToHome = {})
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()

        composeRule.runOnIdle { activeMode.value = "dots" }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_turn_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertDoesNotExist()
    }
}
