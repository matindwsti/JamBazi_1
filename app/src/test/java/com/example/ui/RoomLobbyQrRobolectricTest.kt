package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomState
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.session.ConnectedPeerSummary
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.transport.CompactJoinCode
import com.example.transport.ListeningEndpoint
import com.example.transport.PeerEndpointAddress
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind
import com.example.ui.session.RoomLobbyScreen
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomLobbyQrRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w360dp-h640dp-mdpi")
    fun lobbyScreen_showsQrButton_opensDialogWithCanvasAndCode_andShowsSasBadgeOnlyForVerifiedPeer() {
        val roomId = RoomId("room-qr-01")
        val joinCode = CompactJoinCode.encode("192.168.43.1", 45123, roomId).getOrThrow()
        val localPeer = PeerId("peer-local")
        val verifiedRemotePeer = PeerId("peer-verified")
        val unverifiedRemotePeer = PeerId("peer-unverified")
        val localPlayer = PlayerId("player-local")
        val verifiedPlayer = PlayerId("player-verified")
        val unverifiedPlayer = PlayerId("player-unverified")

        val roomState = RoomState(
            roomId = roomId,
            mode = RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = localPlayer,
            settings = LobbySettings(
                selectedGameId = "mafia",
                maxPlayers = 8,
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
                ),
                verifiedPlayer to RoomParticipant(
                    playerId = verifiedPlayer,
                    nodeId = RaftNodeId(verifiedRemotePeer.value),
                    displayName = "سارا",
                    joinOrder = 2L,
                    status = ParticipantStatus.ACTIVE,
                    isReady = false
                ),
                unverifiedPlayer to RoomParticipant(
                    playerId = unverifiedPlayer,
                    nodeId = RaftNodeId(unverifiedRemotePeer.value),
                    displayName = "رضا",
                    joinOrder = 3L,
                    status = ParticipantStatus.ACTIVE,
                    isReady = false
                )
            )
        )

        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            roomId = roomId,
            localPeerId = localPeer,
            localPlayerId = localPlayer,
            roomState = roomState,
            compactJoinCode = joinCode,
            listeningEndpoint = ListeningEndpoint(
                transportKind = TransportKind.TCP_LAN,
                bindHost = "0.0.0.0",
                port = 45123,
                advertisedHost = "192.168.43.1"
            ),
            verifiedPeers = listOf(
                ConnectedPeerSummary(
                    peerId = verifiedRemotePeer,
                    connectionId = TransportConnectionId("conn-1"),
                    remoteAddress = PeerEndpointAddress.TcpAddress("192.168.43.2", 45123),
                    listeningHost = "192.168.43.2",
                    listeningPort = 45123
                )
            )
        )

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
                    onRequestLeaveRoom = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Click QR button at top of lobby header first
        composeRule.onNodeWithTag("lobby_show_qr_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_qr_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_qr_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_qr_code_text")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains(joinCode)
        composeRule.onNodeWithTag("lobby_qr_copy_button")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("lobby_qr_dismiss_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lobby_qr_dialog").assertDoesNotExist()

        // Scroll to participant rows and verify only the 1 verified remote peer gets the SAS verified badge
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("participant_row_player-verified"))
        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("participant_row_player-unverified"))
        assertEquals(
            1,
            composeRule.onAllNodesWithText("تأیید‌شده SAS").fetchSemanticsNodes().size
        )
    }
}
