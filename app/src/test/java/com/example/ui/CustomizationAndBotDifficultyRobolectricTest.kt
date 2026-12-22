package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.repository.InMemoryAppPreferencesRepository
import com.example.domain.model.BotDifficulty
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.TableThemeOverride
import com.example.game.hokm.HokmConstants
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
import com.example.ui.components.GameTableAtmosphere
import com.example.ui.components.resolve
import com.example.ui.home.SoloAiGamePickerDialog
import com.example.ui.session.InGamePreferencesUiState
import com.example.ui.session.InGameQuickSettingsSheet
import com.example.ui.session.RoomLobbyScreen
import com.example.ui.theme.JamBaziTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-mdpi")
class CustomizationAndBotDifficultyRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tableThemeOverride_preservesVictoryGold_andOverridesOthers() {
        assertEquals(
            GameTableAtmosphere.VICTORY_GOLD,
            TableThemeOverride.EMERALD_FELT.resolve(GameTableAtmosphere.VICTORY_GOLD)
        )
        assertEquals(
            GameTableAtmosphere.VICTORY_GOLD,
            TableThemeOverride.NOCTURNAL_DARK.resolve(GameTableAtmosphere.VICTORY_GOLD)
        )
        assertEquals(
            GameTableAtmosphere.EMERALD_FELT,
            TableThemeOverride.AUTO.resolve(GameTableAtmosphere.EMERALD_FELT)
        )
        assertEquals(
            GameTableAtmosphere.ROYAL_BURGUNDY,
            TableThemeOverride.ROYAL_BURGUNDY.resolve(GameTableAtmosphere.EMERALD_FELT)
        )
        assertEquals(
            GameTableAtmosphere.MIDNIGHT_TABLE,
            TableThemeOverride.MIDNIGHT_TABLE.resolve(GameTableAtmosphere.EMERALD_FELT)
        )
    }

    @Test
    fun inMemoryPreferences_persistsAllNewCustomizationFields() = runBlocking {
        val repo = InMemoryAppPreferencesRepository()
        repo.setBotDifficulty(BotDifficulty.HARD)
        repo.setTableThemeOverride(TableThemeOverride.ROYAL_BURGUNDY)
        repo.setCardBackTheme(GlobalCardBackTheme.ROYAL_GOLD)
        repo.setLargeCardMode(true)

        val prefs = repo.preferences.first()
        assertEquals(BotDifficulty.HARD, prefs.botDifficulty)
        assertEquals(TableThemeOverride.ROYAL_BURGUNDY, prefs.tableThemeOverride)
        assertEquals(GlobalCardBackTheme.ROYAL_GOLD, prefs.cardBackTheme)
        assertTrue(prefs.largeCardMode)
    }

    @Test
    fun inGameQuickSettingsSheet_rendersOn360dp_andInvokesAllCallbacks() {
        var speedSelected: GameAnimationSpeed? = null
        var difficultySelected: BotDifficulty? = null
        var themeSelected: TableThemeOverride? = null
        var cardBackSelected: GlobalCardBackTheme? = null
        var largeCardToggled: Boolean? = null
        var soundToggled: Boolean? = null
        var hapticsToggled: Boolean? = null

        composeRule.setContent {
            JamBaziTheme {
                InGameQuickSettingsSheet(
                    gameId = HokmConstants.GAME_ID,
                    prefs = InGamePreferencesUiState(),
                    showBotDifficulty = true,
                    onAnimationSpeedSelected = { speedSelected = it },
                    onSoundEffectsToggled = { soundToggled = it },
                    onHapticsToggled = { hapticsToggled = it },
                    onTabletopAnimationsToggled = {},
                    onCardBackStyleSelected = {},
                    onChaharBargTableStyleSelected = {},
                    onBotDifficultySelected = { difficultySelected = it },
                    onTableThemeOverrideSelected = { themeSelected = it },
                    onCardBackThemeSelected = { cardBackSelected = it },
                    onLargeCardModeToggled = { largeCardToggled = it },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("in_game_quick_settings_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_settings_speed_${GameAnimationSpeed.FAST.wireCode}")
            .performScrollTo()
            .performClick()
        assertEquals(GameAnimationSpeed.FAST, speedSelected)

        composeRule.onNodeWithTag("quick_settings_bot_difficulty_${BotDifficulty.HARD.wireCode}")
            .performScrollTo()
            .performClick()
        assertEquals(BotDifficulty.HARD, difficultySelected)

        composeRule.onNodeWithTag("quick_settings_table_theme_${TableThemeOverride.ROYAL_BURGUNDY.wireCode}")
            .performScrollTo()
            .performClick()
        assertEquals(TableThemeOverride.ROYAL_BURGUNDY, themeSelected)

        composeRule.onNodeWithTag("quick_settings_global_card_back_${GlobalCardBackTheme.ROYAL_GOLD.wireCode}")
            .performScrollTo()
            .performClick()
        assertEquals(GlobalCardBackTheme.ROYAL_GOLD, cardBackSelected)

        composeRule.onNodeWithTag("quick_settings_large_card_switch")
            .performScrollTo()
            .performClick()
        assertEquals(true, largeCardToggled)

        composeRule.onNodeWithTag("quick_settings_sound_switch")
            .performScrollTo()
            .performClick()
        assertEquals(false, soundToggled)

        composeRule.onNodeWithTag("quick_settings_haptics_switch")
            .performScrollTo()
            .performClick()
        assertEquals(false, hapticsToggled)
    }

    @Test
    fun soloAiGamePickerDialog_showsBotDifficultySelector_andInvokesCallback() {
        var selectedDifficulty: BotDifficulty? = null

        composeRule.setContent {
            JamBaziTheme {
                SoloAiGamePickerDialog(
                    onGameSelected = {},
                    onDismiss = {},
                    botDifficulty = BotDifficulty.MEDIUM,
                    onBotDifficultySelected = { selectedDifficulty = it }
                )
            }
        }

        composeRule.onNodeWithTag("solo_bot_difficulty_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_bot_difficulty_${BotDifficulty.HARD.wireCode}")
            .performClick()
        assertEquals(BotDifficulty.HARD, selectedDifficulty)
    }

    @Test
    fun roomLobbyScreen_showsCustomizationCard_difficultyPills_andQuickSettingsButton() {
        val roomId = RoomId("room-custom-01")
        val localPeer = PeerId("peer-local")
        val localPlayer = PlayerId("player-local")
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            roomId = roomId,
            localPeerId = localPeer,
            localPlayerId = localPlayer,
            roomState = RoomState(
                roomId = roomId,
                mode = RoomGovernanceMode.PLAYER_HOST,
                humanHostPlayerId = localPlayer,
                settings = LobbySettings(
                    selectedGameId = HokmConstants.GAME_ID,
                    maxPlayers = 4,
                    minPlayersToStart = 2
                ),
                participants = mapOf(
                    localPlayer to RoomParticipant(
                        playerId = localPlayer,
                        nodeId = RaftNodeId(localPeer.value),
                        displayName = "علی",
                        joinOrder = 1L,
                        status = ParticipantStatus.ACTIVE,
                        isReady = true
                    )
                )
            )
        )
        var pickedDifficulty: BotDifficulty? = null
        var quickSettingsOpened = false

        composeRule.setContent {
            JamBaziTheme {
                RoomLobbyScreen(
                    snapshot = snapshot,
                    errorFa = null,
                    statusMessageFa = null,
                    onToggleReady = {},
                    onOpenGameSettings = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onRequestLeaveRoom = {},
                    botDifficulty = BotDifficulty.MEDIUM,
                    onBotDifficultySelected = { pickedDifficulty = it },
                    onOpenQuickSettings = { quickSettingsOpened = true }
                )
            }
        }

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_customization_card"))

        composeRule.onNodeWithTag("lobby_bot_difficulty_${BotDifficulty.HARD.wireCode}")
            .assertIsDisplayed()
            .performClick()
        assertEquals(BotDifficulty.HARD, pickedDifficulty)

        composeRule.onNodeWithTag("lobby_quick_settings_button")
            .assertIsDisplayed()
            .performClick()
        assertTrue(quickSettingsOpened)
    }
}
