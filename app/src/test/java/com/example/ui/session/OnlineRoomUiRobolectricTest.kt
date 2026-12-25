package com.example.ui.session

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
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
    fun createRoomScreen_onlineMode_validatesAndSubmitsTrimmedEndpoint() {
        var submittedEndpoint: String? = null
        var lastEndpointChange: String? = null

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
                        onRelayEndpointChange = { lastEndpointChange = it },
                        onCreateOnlineRoomClick = { submittedEndpoint = it }
                    )
                }
            }
        }

        // Switch to Online mode
        composeRule.onNodeWithTag("create_mode_online_chip").performClick()
        composeRule.onNodeWithTag("create_room_title").assertTextContains("ساخت اتاق آنلاین")

        // Scroll LazyColumn to online relay settings & verify HPKE security pill
        composeRule.onNodeWithTag("create_room_list").performScrollToKey("online_relay_settings")
        composeRule.onNodeWithTag("online_relay_endpoint_input").assertIsDisplayed()
        composeRule.onNodeWithTag("online_hpke_security_pill").assertIsDisplayed()

        // Blank endpoint is rejected with Persian validation error
        composeRule.onNodeWithTag("create_room_list").performScrollToKey("submit")
        composeRule.onNodeWithTag("create_online_submit_button").performClick()
        composeRule.onNodeWithTag("create_room_list").performScrollToNode(hasTestTag("create_online_validation_error"))
        composeRule.onNodeWithTag("create_online_validation_error").assertIsDisplayed()
        assertNull(submittedEndpoint)

        // Malformed scheme is rejected
        composeRule.onNodeWithTag("create_room_list").performScrollToKey("online_relay_settings")
        composeRule.onNodeWithTag("online_relay_endpoint_input").performTextInput("http://bad-host:7443")
        composeRule.onNodeWithTag("create_room_list").performScrollToKey("submit")
        composeRule.onNodeWithTag("create_online_submit_button").performClick()
        composeRule.onNodeWithTag("create_room_list").performScrollToNode(hasTestTag("create_online_validation_error"))
        composeRule.onNodeWithTag("create_online_validation_error").assertIsDisplayed()
        assertNull(submittedEndpoint)

        // Valid tls:// endpoint with surrounding whitespace submits trimmed
        composeRule.onNodeWithTag("create_room_list").performScrollToKey("online_relay_settings")
        composeRule.onNodeWithTag("online_relay_endpoint_input").performTextClearance()
        composeRule.onNodeWithTag("online_relay_endpoint_input")
            .performTextInput("  tls://relay.example.com:7443  ")
        composeRule.onNodeWithTag("create_room_list").performScrollToKey("submit")
        composeRule.onNodeWithTag("create_online_submit_button").performClick()
        assertEquals("tls://relay.example.com:7443", submittedEndpoint)
        assertEquals("tls://relay.example.com:7443", lastEndpointChange)
    }

    @Test
    fun joinRoomScreen_onlineMode_normalizesPersianDigitsAndValidates() {
        var joinedCode: String? = null
        var joinedEndpoint: String? = null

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
                        onJoinOnlineRoomClick = { code, endpoint ->
                            joinedCode = code
                            joinedEndpoint = endpoint
                        }
                    )
                }
            }
        }

        // Switch to Online mode
        composeRule.onNodeWithTag("join_mode_online_chip").performClick()
        composeRule.onNodeWithTag("join_room_title").assertTextContains("پیوستن به اتاق آنلاین")

        // Reject fewer than 6 digits
        composeRule.onNodeWithTag("online_room_code_input").performScrollTo().performTextInput("۱۲۳۴۵")
        composeRule.onNodeWithTag("join_online_submit_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("join_online_validation_error").performScrollTo().assertIsDisplayed()
        assertNull(joinedCode)

        // Accept Persian digits with dash and normalize to ASCII 6-digit code
        composeRule.onNodeWithTag("online_room_code_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("online_room_code_input").performScrollTo().performTextInput("۱۲۳-۴۵۶")
        composeRule.onNodeWithTag("online_room_code_hint").performScrollTo().assertTextContains("123-456", substring = true)
        composeRule.onNodeWithTag("online_hpke_security_pill").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("join_online_submit_button").performScrollTo().performClick()

        assertEquals("123456", joinedCode)
        assertEquals("tcp://192.168.1.10:7443", joinedEndpoint)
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
