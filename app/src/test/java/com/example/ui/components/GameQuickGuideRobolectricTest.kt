package com.example.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import com.example.domain.model.GameQuickGuideCatalog
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.hokm.HokmConstants
import com.example.game.mafia.MafiaConstants
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomState
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.session.InGamePreferencesUiState
import com.example.ui.session.InGameQuickSettingsSheet
import com.example.ui.session.RoomLobbyScreen
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-mdpi")
class GameQuickGuideRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun quickGuideSheet_rendersRepresentativeGames_andNavigatesSteps() {
        val sampleGameIds = listOf(
            HokmConstants.GAME_ID,
            MafiaConstants.GAME_ID,
            ChaharBargConstants.GAME_ID,
            DotsAndBoxesConstants.GAME_ID
        )
        var activeGameId by mutableStateOf(sampleGameIds.first())
        var markedSeenCount = 0

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    GameQuickGuideSheet(
                        gameId = activeGameId,
                        onDismiss = {},
                        onMarkSeen = { markedSeenCount++ }
                    )
                }
            }
        }

        sampleGameIds.forEachIndexed { idx, gameId ->
            activeGameId = gameId
            composeRule.waitForIdle()
            val guide = requireNotNull(GameQuickGuideCatalog.guideFor(gameId))

            composeRule.onNodeWithTag("game_quick_guide_sheet").assertIsDisplayed()
            composeRule.onNodeWithTag("guide_title").assertTextContains(guide.titleFa)
            composeRule.onNodeWithTag("guide_prev_step_button").assertIsNotEnabled()
            composeRule.onNodeWithTag("guide_step_card_1").assertIsDisplayed()

            // Forward through all steps
            for (step in 1 until guide.steps.size) {
                composeRule.onNodeWithTag("guide_next_step_button").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("guide_step_card_${step + 1}").assertIsDisplayed()
            }

            // Last step exposes pro tip + quick check + done button
            composeRule.onNodeWithTag("guide_pro_tip_card").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("guide_quick_check_card").performScrollTo().assertIsDisplayed()

            // Go back one step then forward again
            composeRule.onNodeWithTag("guide_prev_step_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("guide_step_card_${guide.steps.size - 1}").assertIsDisplayed()

            composeRule.onNodeWithTag("guide_next_step_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("guide_done_button").performClick()
            assertTrue("Expected onMarkSeen for $gameId", markedSeenCount == idx + 1)
        }
    }

    @Test
    fun quickGuideSheet_evaluatesCorrectAndIncorrectQuickCheckAnswers() {
        val guide = requireNotNull(GameQuickGuideCatalog.guideFor(HokmConstants.GAME_ID))
        val wrongIndex = if (guide.quickCheck.correctOptionIndex == 0) 1 else 0
        val rightIndex = guide.quickCheck.correctOptionIndex

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    GameQuickGuideSheet(
                        gameId = HokmConstants.GAME_ID,
                        onDismiss = {}
                    )
                }
            }
        }
        repeat(guide.steps.size - 1) {
            composeRule.onNodeWithTag("guide_next_step_button").performClick()
            composeRule.waitForIdle()
        }

        // Wrong option gives friendly explanation
        composeRule.onNodeWithTag("guide_quiz_option_$wrongIndex").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guide_quiz_feedback")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("نزدیک بود!", substring = true)

        // Switching to correct option updates feedback immediately
        composeRule.onNodeWithTag("guide_quiz_option_$rightIndex").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guide_quiz_feedback")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("آفرین، کاملاً درست است!", substring = true)
    }

    @Test
    fun inGameQuickSettingsSheet_opensQuickGuideViaTopButton() {
        var guideRequested = false
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    InGameQuickSettingsSheet(
                        gameId = HokmConstants.GAME_ID,
                        prefs = InGamePreferencesUiState(),
                        onAnimationSpeedSelected = {},
                        onSoundEffectsToggled = {},
                        onHapticsToggled = {},
                        onTabletopAnimationsToggled = {},
                        onCardBackStyleSelected = {},
                        onChaharBargTableStyleSelected = {},
                        onOpenQuickGuide = { guideRequested = true },
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("in_game_open_guide_button").assertIsDisplayed().performClick()
        assertTrue(guideRequested)
    }

    @Test
    fun inGameQuickSettingsSheet_fallbackOpensGuideDirectly() {
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    InGameQuickSettingsSheet(
                        gameId = MafiaConstants.GAME_ID,
                        prefs = InGamePreferencesUiState(),
                        onAnimationSpeedSelected = {},
                        onSoundEffectsToggled = {},
                        onHapticsToggled = {},
                        onTabletopAnimationsToggled = {},
                        onCardBackStyleSelected = {},
                        onChaharBargTableStyleSelected = {},
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("in_game_open_guide_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_quick_guide_sheet").assertIsDisplayed()
    }

    @Test
    fun roomLobbyScreen_quickGuideButtonOpensSheetForSelectedGame() {
        val localPlayer = PlayerId("p1")
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            roomId = RoomId("RM35A"),
            localPeerId = PeerId("peer1"),
            localPlayerId = localPlayer,
            roomState = RoomState(
                roomId = RoomId("RM35A"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                humanHostPlayerId = localPlayer,
                settings = LobbySettings(selectedGameId = HokmConstants.GAME_ID),
                participants = mapOf(
                    localPlayer to RoomParticipant(
                        playerId = localPlayer,
                        nodeId = RaftNodeId("node1"),
                        displayName = "میزبان",
                        joinOrder = 1L,
                        status = ParticipantStatus.ACTIVE,
                        isReady = true
                    )
                )
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    RoomLobbyScreen(
                        snapshot = snapshot,
                        errorFa = null,
                        statusMessageFa = null,
                        onToggleReady = {},
                        onOpenGameSettings = {},
                        onStartMatch = {},
                        onKickPlayer = {},
                        onTransferHost = {},
                        onRequestLeaveRoom = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lobby_list").performScrollToNode(hasTestTag("lobby_quick_guide_button"))
        composeRule.onNodeWithTag("lobby_quick_guide_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_quick_guide_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("guide_title").assertTextContains("حکم")
    }
}
