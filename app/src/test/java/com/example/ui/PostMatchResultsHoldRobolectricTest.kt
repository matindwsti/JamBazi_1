package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.components.PostMatchFinalCardHoldOverlay
import com.example.ui.components.rememberPostMatchResultsHold
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PostMatchResultsHoldRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mountAlreadyFinished_skipsHoldImmediately() {
        var lastHoldValue = true
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val hold = rememberPostMatchResultsHold(
                        matchKey = "m1:h1",
                        isFinished = true,
                        holdDurationMs = 2_800L
                    )
                    lastHoldValue = hold.showFinalTableHold
                    if (hold.showFinalTableHold) {
                        PostMatchFinalCardHoldOverlay(onSkipHold = hold.skipHold)
                    } else {
                        Text("نتایج", modifier = Modifier.testTag("results_marker"))
                    }
                }
            }
        }
        composeRule.waitForIdle()
        assertFalse(lastHoldValue)
        composeRule.onNodeWithTag("results_marker").assertIsDisplayed()
        composeRule.onNodeWithTag("post_match_hold_overlay").assertDoesNotExist()
    }

    @Test
    fun liveTransitionToFinished_holdsTableThenSkipButtonExitsImmediately() {
        var isFinished by mutableStateOf(false)
        var lastHoldValue = false
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val hold = rememberPostMatchResultsHold(
                        matchKey = "m2:h1",
                        isFinished = isFinished,
                        holdDurationMs = 2_800L
                    )
                    lastHoldValue = hold.showFinalTableHold
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!isFinished || hold.showFinalTableHold) {
                            Text("میز بازی", modifier = Modifier.testTag("gameplay_marker"))
                            if (hold.showFinalTableHold) {
                                PostMatchFinalCardHoldOverlay(
                                    onSkipHold = hold.skipHold,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        } else {
                            Text("نتایج", modifier = Modifier.testTag("results_marker"))
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithTag("gameplay_marker").assertIsDisplayed()
        assertFalse(lastHoldValue)

        composeRule.runOnIdle { isFinished = true }
        composeRule.waitForIdle()

        assertTrue(lastHoldValue)
        composeRule.onNodeWithTag("gameplay_marker").assertIsDisplayed()
        composeRule.onNodeWithTag("post_match_hold_overlay").assertIsDisplayed()
        composeRule.onNodeWithText("کارت آخر بازی شد — نمایش نتایج...").assertIsDisplayed()

        composeRule.onNodeWithTag("post_match_skip_hold_button").performClick()
        composeRule.waitForIdle()

        assertFalse(lastHoldValue)
        composeRule.onNodeWithTag("results_marker").assertIsDisplayed()
        composeRule.onNodeWithTag("post_match_hold_overlay").assertDoesNotExist()
    }

    @Test
    fun liveTransitionToFinished_autoAdvancesAfterHoldDuration() {
        var isFinished by mutableStateOf(false)
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val hold = rememberPostMatchResultsHold(
                        matchKey = "m3:h1",
                        isFinished = isFinished,
                        holdDurationMs = 2_000L
                    )
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!isFinished || hold.showFinalTableHold) {
                            Text("میز بازی", modifier = Modifier.testTag("gameplay_marker"))
                            if (hold.showFinalTableHold) {
                                PostMatchFinalCardHoldOverlay(
                                    onSkipHold = hold.skipHold,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        } else {
                            Text("نتایج", modifier = Modifier.testTag("results_marker"))
                        }
                    }
                }
            }
        }

        // First settle initial active state so rememberPostMatchResultsHold observes isFinished = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gameplay_marker").assertIsDisplayed()

        // Pause autoAdvance to inspect the active hold window deterministically
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnIdle { isFinished = true }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("post_match_hold_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("gameplay_marker").assertIsDisplayed()

        // Advance past the 2_000ms hold window -> transitions automatically to Results
        composeRule.mainClock.autoAdvance = true
        composeRule.mainClock.advanceTimeBy(1_700L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("results_marker").assertIsDisplayed()
        composeRule.onNodeWithTag("post_match_hold_overlay").assertDoesNotExist()
    }
}
