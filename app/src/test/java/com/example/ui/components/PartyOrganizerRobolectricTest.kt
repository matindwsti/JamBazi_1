package com.example.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import com.example.core.gameapi.DefaultGameRegistry
import com.example.domain.model.SavedPartyRoster
import com.example.game.mensch.MenschConstants
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeUiState
import com.example.ui.home.PassAndPlaySetupSheet
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-mdpi")
class PartyOrganizerRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleRoster = SavedPartyRoster(
        id = "team_thursday",
        name = "پنج‌شنبه‌ها",
        playerNames = listOf("سارا", "علی", "نگار", "رضا"),
        updatedAtEpochMs = 1_700_000_000_000L
    )

    @Test
    fun homeScreen_displaysPartyOrganizerChipAlongsideProfile_onNarrowPhone() {
        var clicked = false
        val games = DefaultGameRegistry.create().catalogGames()
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HomeScreen(
                        uiState = HomeUiState(catalogGames = games),
                        onCreateRoomClick = {},
                        onJoinRoomClick = {},
                        onOpenSettings = {},
                        onGameClick = {},
                        onOpenPartyOrganizer = { clicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("home_profile_stats_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_party_organizer_button").assertIsDisplayed().performClick()
        assertTrue(clicked)
    }

    @Test
    fun partyOrganizerSheet_pickerTab_rollsGameAndOpensQuickGuide() {
        val games = DefaultGameRegistry.create().catalogGames()
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PartyOrganizerSheet(
                        catalogGames = games,
                        savedRosters = listOf(sampleRoster),
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("party_organizer_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("party_picker_count_plus").performClick()
        composeRule.onNodeWithTag("party_picker_count_value").assertTextContains("۵")
        composeRule.onNodeWithTag("party_filter_PASS_AND_PLAY").performClick()
        composeRule.onNodeWithTag("party_roll_game_button").performClick()
        composeRule.onNodeWithTag("party_picked_game_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("party_picked_quick_guide_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("game_quick_guide_sheet").assertIsDisplayed()
    }

    @Test
    fun partyOrganizerSheet_shufflerTab_picksStarterAndSplitsBalancedTeams() {
        val games = DefaultGameRegistry.create().catalogGames()
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PartyOrganizerSheet(
                        catalogGames = games,
                        savedRosters = listOf(sampleRoster),
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("party_tab_shuffler").performClick()
        composeRule.onNodeWithTag("party_saved_rosters_row").assertIsDisplayed()
        composeRule.onNodeWithTag("party_shuffler_name_input").performScrollTo().performTextInput("کیان")
        composeRule.onNodeWithTag("party_shuffler_add_button").performClick()
        composeRule.onNodeWithTag("party_pick_starter_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("party_starter_result_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("party_team_count_3").performScrollTo().performClick()
        composeRule.onNodeWithTag("party_split_teams_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("party_teams_result_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun passAndPlaySetupSheet_loadsSavedRoster_shufflesAndSavesNewRoster() {
        var savedName: String? = null
        var savedPlayers: List<String> = emptyList()

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PassAndPlaySetupSheet(
                        gameId = MenschConstants.GAME_ID,
                        onBackToPicker = {},
                        onDismiss = {},
                        onStartPassAndPlayMatch = { _, _ -> },
                        savedRosters = listOf(sampleRoster),
                        onSaveRoster = { name, players ->
                            savedName = name
                            savedPlayers = players
                        }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("pnp_saved_rosters_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_saved_roster_chip_${sampleRoster.id}").performClick()
        composeRule.onNodeWithTag("pass_and_play_player_name_0").assertTextContains("سارا")
        composeRule.onNodeWithTag("pnp_shuffle_order_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("pnp_save_roster_button").performScrollTo().performClick()

        composeRule.onNodeWithTag("save_party_roster_dialog").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("save_party_roster_name_input").performScrollTo().performTextInput("تیم شب")
        composeRule.onNodeWithTag("save_party_roster_confirm_button").performScrollTo().performClick()

        assertEquals("تیم شب", savedName)
        assertEquals(4, savedPlayers.size)
        assertEquals(sampleRoster.playerNames.sorted(), savedPlayers.sorted())
    }
}
