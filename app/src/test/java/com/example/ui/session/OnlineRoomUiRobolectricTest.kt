package com.example.ui.session

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.governance.RoomId
import com.example.security.PeerId
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomParticipant
import com.example.governance.RoomState
import com.example.raft.model.RaftNodeId
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.transport.TransportKind
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-mdpi")
class OnlineRoomUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun createRoomScreen_onlineMode_showsComingSoonAndDisablesSubmit() {
        var submittedEndpoint: String? = null

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    CreateRoomScreen(
                        uiState = SessionScreenUiState(
                            displayNameInput = "سارا",
                            selectedGameId = "tajer_shahr"
                        ),
                        onDisplayNameChange = {},
                        onGovernanceModeSelected = {},
                        onMaxPlayersChange = {},
                        onTransportModeSelected = {},
                        onPermissionsResult = {},
                        onRefreshNetwork = {},
                        onCreateRoomClick = {},
                        onNavigateBack = {},
                        onCreateOnlineRoomClick = { submittedEndpoint = it }
                    )
                }
            }
        }

        // Badge «به‌زودی» is visible on the Online tab chip
        composeRule.onNodeWithTag("online_coming_soon_badge", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("create_mode_online_chip")
            .assertTextContains("به‌زودی", substring = true)

        // Switch to Online mode
        composeRule.onNodeWithTag("create_mode_online_chip").performClick()
        composeRule.onNodeWithTag("create_room_title").assertTextContains("ساخت اتاق آنلاین")

        // Coming Soon notice card & HPKE pill are displayed; raw relay URL field is hidden
        composeRule.onNodeWithTag("create_room_list").performScrollToKey("online_relay_settings")
        composeRule.onNodeWithTag("online_create_coming_soon_card").assertIsDisplayed()
        composeRule.onNodeWithTag("online_hpke_security_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("online_relay_endpoint_input").assertDoesNotExist()

        // Submit button is disabled and never triggers callback
        composeRule.onNodeWithTag("create_room_list").performScrollToKey("submit")
        composeRule.onNodeWithTag("create_online_submit_button").assertIsDisplayed().assertIsNotEnabled()
        assertNull(submittedEndpoint)
    }

    @Test
    fun joinRoomScreen_onlineMode_showsComingSoonAndDisablesSubmit() {
        var joinedCode: String? = null

        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    JoinRoomScreen(
                        uiState = SessionScreenUiState(
                            displayNameInput = "علی",
                            onlineRelayEndpoint = "tcp://192.168.1.10:7443"
                        ),
                        onDisplayNameChange = {},
                        onTransportModeSelected = {},
                        onPermissionsResult = {},
                        onRefreshNetwork = {},
                        onStartDiscovery = {},
                        onStopDiscovery = {},
                        onJoinDiscoveredRoom = {},
                        onManualInputChange = {},
                        onJoinManualClick = {},
                        onNavigateBack = {},
                        onJoinOnlineRoomClick = { code, _ -> joinedCode = code }
                    )
                }
            }
        }

        // Badge «به‌زودی» is visible on the Online tab chip
        composeRule.onNodeWithTag("online_coming_soon_badge", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("join_mode_online_chip")
            .assertTextContains("به‌زودی", substring = true)

        // Switch to Online mode
        composeRule.onNodeWithTag("join_mode_online_chip").performClick()
        composeRule.onNodeWithTag("join_room_title").assertTextContains("پیوستن به اتاق آنلاین")

        // Coming Soon notice card & HPKE pill are displayed; raw inputs are hidden
        composeRule.onNodeWithTag("join_room_list").performScrollToKey("online_join_card")
        composeRule.onNodeWithTag("online_join_coming_soon_card").assertIsDisplayed()
        composeRule.onNodeWithTag("online_hpke_security_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("online_relay_endpoint_input").assertDoesNotExist()
        composeRule.onNodeWithTag("online_room_code_input").assertDoesNotExist()

        // Submit button is disabled and never triggers callback
        composeRule.onNodeWithTag("join_online_submit_button").assertIsDisplayed().assertIsNotEnabled()
        assertNull(joinedCode)
    }

    @Test
    fun roomLobbyScreen_onlineRelay_displaysBadgeFormattedCodeAndCopyAction() {
        val localPlayerId = PlayerId("p1")
        val localPeerId = PeerId("peer-1")
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            transportKind = TransportKind.ONLINE_RELAY,
            roomId = RoomId("online-482915"),
            localPeerId = localPeerId,
            localPlayerId = localPlayerId,
            localDisplayName = "سارا",
            compactJoinCode = "482915",
            roomState = RoomState(
                mode = RoomGovernanceMode.PLAYER_HOST,
                humanHostPlayerId = localPlayerId,
                participants = mapOf(
                    localPlayerId to RoomParticipant(
                        playerId = localPlayerId,
                        nodeId = RaftNodeId("peer-1"),
                        displayName = "سارا",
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

        composeRule.onNodeWithTag("lobby_online_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_online_room_code").assertIsDisplayed().assertTextContains("482-915")
        composeRule.onNodeWithTag("lobby_share_online_code_button").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_copy_online_code_button").assertIsDisplayed().performClick()

        val context = ApplicationProvider.getApplicationContext<Context>()
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copied = cm.primaryClip?.getItemAt(0)?.text?.toString()
        assertEquals("482915", copied)
    }
}
