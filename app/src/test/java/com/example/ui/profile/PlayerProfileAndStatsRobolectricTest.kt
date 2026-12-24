package com.example.ui.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.data.repository.InMemoryAppPreferencesRepository
import com.example.domain.model.BotDifficulty
import com.example.domain.model.MatchPlayMode
import com.example.domain.model.PlayerMatchRecord
import com.example.domain.model.PlayerStatsArchive
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-mdpi")
class PlayerProfileAndStatsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyProfileScreen_rendersCleanlyWithoutCrashes() {
        composeRule.setContent {
            JamBaziTheme {
                PlayerProfileAndStatsScreen(
                    displayName = "",
                    avatarToken = "",
                    archive = PlayerStatsArchive(),
                    onUpdateProfile = { _, _ -> },
                    onClearStats = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("player_profile_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_display_name").assertTextContains("بازیکن میزبان")
        composeRule.onNodeWithTag("profile_rank_badge").assertTextContains("تازه‌وارد جمع")
        composeRule.onNodeWithTag("profile_kpi_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_stats_list")
            .performScrollToNode(hasTestTag("profile_empty_state_card"))
        composeRule.onNodeWithTag("profile_empty_state_card").assertIsDisplayed()
    }

    @Test
    fun populatedProfileScreen_displaysKpisAchievementsAndMixedHistory() {
        var archive = PlayerStatsArchive()
        val matches = listOf(
            PlayerMatchRecord(
                matchId = "solo_1",
                gameId = "hokm",
                mode = MatchPlayMode.SOLO_AI,
                didLocalPlayerWin = true,
                winnerDisplayName = "متین",
                playerCount = 4,
                botDifficulty = BotDifficulty.HARD,
                completedAtEpochMs = 1_700_000_001_000L
            ),
            PlayerMatchRecord(
                matchId = "pnp_1",
                gameId = "mensch",
                mode = MatchPlayMode.PASS_AND_PLAY,
                didLocalPlayerWin = false,
                winnerDisplayName = "الهام",
                playerCount = 3,
                botDifficulty = null,
                completedAtEpochMs = 1_700_000_002_000L
            ),
            PlayerMatchRecord(
                matchId = "lan_1",
                gameId = "mafia",
                mode = MatchPlayMode.LOCAL_NETWORK,
                didLocalPlayerWin = true,
                winnerDisplayName = "متین",
                playerCount = 6,
                botDifficulty = null,
                completedAtEpochMs = 1_700_000_003_000L
            )
        )
        matches.forEach { archive = archive.record(it).first }

        composeRule.setContent {
            JamBaziTheme {
                PlayerProfileAndStatsScreen(
                    displayName = "متین",
                    avatarToken = "crown|gold",
                    archive = archive,
                    onUpdateProfile = { _, _ -> },
                    onClearStats = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_display_name").assertTextContains("متین")
        composeRule.onNodeWithTag("profile_achievement_counter").assertTextContains("۲ از ۸ دستاورد")
        composeRule.onNodeWithTag("profile_rank_badge").assertTextContains("بازیکن فعال")
        composeRule.onNodeWithTag("profile_kpi_total_matches").assertIsDisplayed()

        composeRule.onNodeWithTag("profile_stats_list")
            .performScrollToNode(hasTestTag("achievement_card_first_victory"))
        composeRule.onNodeWithTag("achievement_card_first_victory").assertIsDisplayed()
        composeRule.onNodeWithText("ثبت اولین پیروزی").assertIsDisplayed()

        composeRule.onNodeWithTag("profile_stats_list")
            .performScrollToNode(hasTestTag("achievement_card_hard_ai_slayer"))
        composeRule.onNodeWithTag("achievement_card_hard_ai_slayer").assertIsDisplayed()

        composeRule.onNodeWithTag("profile_stats_list")
            .performScrollToNode(hasTestTag("profile_recent_history_section"))
        composeRule.onNodeWithTag("profile_recent_history_section").assertIsDisplayed()

        composeRule.onNodeWithTag("profile_stats_list")
            .performScrollToNode(hasTestTag("profile_history_item_pnp_1"))
        composeRule.onNodeWithTag("profile_history_item_pnp_1").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_history_badge_pnp_1").assertTextContains("برنده: الهام")
        composeRule.onNodeWithText("تک‌گوشی").assertIsDisplayed()
        composeRule.onNodeWithText("دورهمی روی یک گوشی • برنده: الهام", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("profile_stats_list")
            .performScrollToNode(hasTestTag("profile_history_item_solo_1"))
        composeRule.onNodeWithTag("profile_history_item_solo_1").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_history_badge_solo_1").assertTextContains("برد")
        composeRule.onNodeWithText("سطح حرفه‌ای").assertIsDisplayed()
    }

    @Test
    fun editProfileDialog_updatesDisplayName() {
        var savedName = ""
        var savedToken = ""
        composeRule.setContent {
            JamBaziTheme {
                PlayerProfileAndStatsScreen(
                    displayName = "بازیکن میزبان",
                    avatarToken = "fox|emerald",
                    archive = PlayerStatsArchive(),
                    onUpdateProfile = { name, token ->
                        savedName = name
                        savedToken = token
                    },
                    onClearStats = {},
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_edit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_edit_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_edit_name_input").performTextClearance()
        composeRule.onNodeWithTag("profile_edit_name_input").performTextInput("آرش")
        composeRule.onNodeWithTag("profile_edit_save_button").performClick()
        composeRule.waitForIdle()

        assertEquals("آرش", savedName)
        assertEquals("fox|emerald", savedToken)
    }

    @Test
    fun homeScreen_profileButtonNavigatesToPlayerProfileAndReturnsHome() {
        val registry = DefaultGameRegistry.create()
        val prefsRepo = InMemoryAppPreferencesRepository()
        val homeVm = HomeViewModel(
            gameRegistry = registry,
            appPreferencesRepository = prefsRepo
        )

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                appPreferencesRepository = prefsRepo,
                homeViewModel = homeVm
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_profile_stats_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("player_profile_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_screen_title").assertTextContains("پروفایل و دستاوردها")

        composeRule.onNodeWithTag("profile_stats_back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_title").assertIsDisplayed()
    }
}
