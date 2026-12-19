package com.example.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.PlayerMatchStanding
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.haftkhabis.HaftKhabisEpochState
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisMode
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.haftkhabis.HaftKhabisRoundScoreBreakdown
import com.example.game.uno.UnoCard
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoDeckEpochState
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoMode
import com.example.game.uno.UnoPhase
import com.example.game.uno.UnoRoundScoreBreakdown
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.ReadyLockState
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.transport.TransportKind
import com.example.ui.gamedetail.GameDetailScreen
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.RoomLobbyScreen
import com.example.ui.session.SessionScreenUiState
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class Phase20HaftKhabisAndUnoUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val localId = PlayerId("human-1")
    private val botProfiles = BotPlayerCatalog.catalog.take(3)

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp")
    fun haftKhabis_compactViewport4Players_showsPeripheralSeatsAndLiveStatusWithoutScrolling() {
        val seats = listOf(localId) + botProfiles.map { it.playerId }
        val participants = buildSoloParticipants(seats)
        val hand = listOf(
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 0), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.NINE), ByteArray(16) { 1 }),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 1), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.KING), ByteArray(16) { 2 }),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 2), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.JACK), ByteArray(16) { 3 })
        )
        val hkState = HaftKhabisMatchState(
            matchId = "hk-p20",
            config = HaftKhabisConfig(mode = HaftKhabisMode.NEGATIVE_POINTS, penaltyLimit = 100),
            roundIndex = 1,
            phase = HaftKhabisPhase.PLAYING,
            seatOrder = seats,
            activePlayerIds = seats.toSet(),
            dealerPlayerId = localId,
            currentEpoch = HaftKhabisEpochState(1, List(52) { ByteArray(32) }, ByteArray(32), byteArrayOf(1), 52, 30),
            handCountsByPlayer = seats.associateWith { if (it == localId) hand.size else 5 },
            topDiscardCard = StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.FOUR),
            activeSuit = PlayingSuit.HEARTS,
            currentTurnPlayerId = localId,
            lastActionBannerFa = "مینا ۴ دل انداخت • نوبت شماست",
            standings = seats.mapIndexed { idx, pid -> PlayerMatchStanding(pid, 0, idx + 1) }
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-local"),
            localPlayerId = localId,
            localDisplayName = "شما",
            roomId = RoomId("room-hk-p20"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-hk-p20"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                humanHostPlayerId = localId,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(HaftKhabisConstants.GAME_ID, 4, 4),
                participants = participants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeGameId = HaftKhabisConstants.GAME_ID,
            activeHaftKhabisState = hkState,
            localHaftKhabisHand = hand,
            verifiedHpkeKeyCount = 4
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(liveSnapshot = snapshot),
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {}
                )
            }
        }

        composeRule.onNodeWithTag("haft_khabis_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hk_opponents_strip").assertIsDisplayed()
        botProfiles.forEach { bot ->
            composeRule.onNodeWithTag("hk_opponent_badge_${bot.playerId.value}").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("hk_center_arena").assertIsDisplayed()
        composeRule.onNodeWithTag("hk_live_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("hk_hand_card_0").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp")
    fun uno_compactViewport4Players_showsPeripheralSeatsAndLiveStatusWithoutScrolling() {
        val seats = listOf(localId) + botProfiles.map { it.playerId }
        val participants = buildSoloParticipants(seats)
        val hand = listOf(
            UnoLocalCardEntry(DeckSlotRef(1, 0), UnoCard(UnoCardColor.BLUE, UnoCardValue.SEVEN), ByteArray(16) { 1 }),
            UnoLocalCardEntry(DeckSlotRef(1, 1), UnoCard(UnoCardColor.RED, UnoCardValue.DRAW_TWO), ByteArray(16) { 2 }),
            UnoLocalCardEntry(DeckSlotRef(1, 2), UnoCard(UnoCardColor.WILD, UnoCardValue.WILD), ByteArray(16) { 3 })
        )
        val unoState = UnoMatchState(
            matchId = "uno-p20",
            config = UnoConfig(mode = UnoMode.PARTY_STACKING, targetWinScore = 100),
            roundIndex = 1,
            phase = UnoPhase.PLAYING,
            seatOrder = seats,
            activePlayerIds = seats.toSet(),
            dealerPlayerId = localId,
            currentEpoch = UnoDeckEpochState(1, List(108) { ByteArray(32) }, ByteArray(32), byteArrayOf(1), 108, 30),
            handCountsByPlayer = seats.associateWith { if (it == localId) hand.size else 6 },
            topDiscardCard = UnoCard(UnoCardColor.BLUE, UnoCardValue.FIVE),
            activeColor = UnoCardColor.BLUE,
            currentTurnPlayerId = localId,
            lastActionBannerFa = "مجید ۵ آبی بازی کرد",
            standings = seats.mapIndexed { idx, pid -> PlayerMatchStanding(pid, 0, idx + 1) }
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-local"),
            localPlayerId = localId,
            localDisplayName = "شما",
            roomId = RoomId("room-uno-p20"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-uno-p20"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                humanHostPlayerId = localId,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(UnoConstants.GAME_ID, 4, 4),
                participants = participants,
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeGameId = UnoConstants.GAME_ID,
            activeUnoState = unoState,
            localUnoHand = hand,
            verifiedHpkeKeyCount = 4
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(liveSnapshot = snapshot),
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {}
                )
            }
        }

        composeRule.onNodeWithTag("uno_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_opponents_strip").assertIsDisplayed()
        botProfiles.forEach { bot ->
            composeRule.onNodeWithTag("uno_opponent_badge_${bot.playerId.value}").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("uno_center_arena").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_live_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("uno_hand_card_0").assertIsDisplayed()
    }

    @Test
    fun soloUnoResults_showReplayAndReturnHome_andTriggerCallbacks() {
        val seats = listOf(localId) + botProfiles.map { it.playerId }
        val participants = buildSoloParticipants(seats)
        var replayed = false
        var leftRoom = false

        val unoFinished = UnoMatchState(
            matchId = "uno-fin",
            config = UnoConfig(),
            roundIndex = 1,
            phase = UnoPhase.MATCH_FINISHED,
            seatOrder = seats,
            activePlayerIds = seats.toSet(),
            dealerPlayerId = localId,
            standings = seats.mapIndexed { i, p -> PlayerMatchStanding(p, if (i == 0) 65 else 0, i + 1) },
            completedRounds = listOf(
                UnoRoundScoreBreakdown(
                    roundIndex = 1,
                    winnerPlayerId = localId,
                    pointsAwarded = 65,
                    opponentRemainingPoints = emptyMap(),
                    revealedRemainingHands = emptyMap(),
                    finishReasonFa = "شما تمام کارت‌ها را بازی کردید!"
                )
            )
        )
        val unoSnap = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-local"),
            localPlayerId = localId,
            localDisplayName = "شما",
            roomId = RoomId("room-solo-uno-fin"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-solo-uno-fin"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                humanHostPlayerId = localId,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(UnoConstants.GAME_ID, 4, 4),
                participants = participants
            ),
            activeGameId = UnoConstants.GAME_ID,
            activeUnoState = unoFinished
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(liveSnapshot = unoSnap),
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onReplaySoloMatch = { replayed = true },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = { leftRoom = true }
                )
            }
        }

        composeRule.onNodeWithTag("uno_results_list").performScrollToNode(hasTestTag("uno_replay_solo_button"))
        composeRule.onNodeWithTag("uno_replay_solo_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("uno_return_home_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(replayed)
        assertTrue(leftRoom)
    }

    @Test
    fun soloHaftKhabisResults_showReplayAndReturnHome_andTriggerCallbacks() {
        val seats = listOf(localId) + botProfiles.map { it.playerId }
        val participants = buildSoloParticipants(seats)
        var replayed = false
        var leftRoom = false

        val hkFinished = HaftKhabisMatchState(
            matchId = "hk-fin",
            config = HaftKhabisConfig(),
            roundIndex = 1,
            phase = HaftKhabisPhase.MATCH_FINISHED,
            seatOrder = seats,
            activePlayerIds = seats.toSet(),
            dealerPlayerId = localId,
            standings = seats.mapIndexed { i, p -> PlayerMatchStanding(p, i * 10, i + 1) },
            completedRounds = listOf(
                HaftKhabisRoundScoreBreakdown(
                    roundIndex = 1,
                    winnerPlayerId = localId,
                    winningCard = StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.FOUR),
                    jackFinishMultiplierApplied = false,
                    opponentPenaltyPoints = emptyMap(),
                    revealedRemainingHands = emptyMap(),
                    finishReasonFa = "شما برنده شدید!"
                )
            )
        )
        val hkSnap = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-local"),
            localPlayerId = localId,
            localDisplayName = "شما",
            roomId = RoomId("room-solo-hk-fin"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-solo-hk-fin"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                humanHostPlayerId = localId,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(HaftKhabisConstants.GAME_ID, 4, 4),
                participants = participants
            ),
            activeGameId = HaftKhabisConstants.GAME_ID,
            activeHaftKhabisState = hkFinished
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(liveSnapshot = hkSnap),
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onReplaySoloMatch = { replayed = true },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = { leftRoom = true }
                )
            }
        }

        composeRule.onNodeWithTag("haft_khabis_results_list").performScrollToNode(hasTestTag("hk_replay_solo_button"))
        composeRule.onNodeWithTag("hk_replay_solo_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("hk_return_home_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(replayed)
        assertTrue(leftRoom)
    }

    @Test
    fun gameDetail_soloCardDialog_emitsSelectedConfigForUno() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = DefaultGameRegistry.create(
            drawableResourceValidator = AndroidDrawableResourceValidator(context)
        ).catalogGames()
        val unoMeta = catalog.first { it.id == UnoConstants.GAME_ID }
        var soloUnoStarted: Pair<Int, UnoMode>? = null

        composeRule.setContent {
            JamBaziTheme {
                GameDetailScreen(
                    game = unoMeta,
                    onNavigateBack = {},
                    onCreateRoomWithGame = {},
                    onStartSoloUno = { bots, cfg -> soloUnoStarted = bots to cfg.mode }
                )
            }
        }

        composeRule.onNodeWithTag("game_detail_list").performScrollToNode(hasTestTag("game_detail_solo_bot_button"))
        composeRule.onNodeWithTag("game_detail_solo_bot_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("solo_uno_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_card_2p_chip").performClick()
        composeRule.onNodeWithTag("solo_uno_mode_NO_MERCY").performClick()
        composeRule.onNodeWithTag("solo_card_start_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1 to UnoMode.NO_MERCY, soloUnoStarted)
    }

    @Test
    fun roomLobby_exposesAddBotButtonForHaftKhabis() {
        var addedLobbyBot = false
        val p1 = PlayerId("p1")
        val lobbySnapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("peer-1"),
            localPlayerId = p1,
            localDisplayName = "میزبان",
            roomId = RoomId("room-hk-lobby"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-hk-lobby"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                humanHostPlayerId = p1,
                phase = RoomPhase.LOBBY,
                settings = LobbySettings(HaftKhabisConstants.GAME_ID, 6, 2),
                participants = mapOf(
                    p1 to RoomParticipant(p1, RaftNodeId("n1"), "میزبان", 1L, ParticipantStatus.ACTIVE, true)
                ),
                readyLockState = ReadyLockState.UNLOCKED
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                RoomLobbyScreen(
                    snapshot = lobbySnapshot,
                    errorFa = null,
                    statusMessageFa = null,
                    onToggleReady = {},
                    onOpenGameSettings = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onRequestLeaveRoom = {},
                    onAddBotPlayer = { addedLobbyBot = true }
                )
            }
        }
        composeRule.onNodeWithTag("lobby_list").performScrollToNode(hasTestTag("lobby_add_bot_button"))
        composeRule.onNodeWithText("افزودن ربات هوشمند به صندلی خالی (هفت خبیث)").assertIsDisplayed()
        composeRule.onNodeWithTag("lobby_add_bot_button").performClick()
        composeRule.waitForIdle()
        assertTrue(addedLobbyBot)
    }

    private fun buildSoloParticipants(seats: List<PlayerId>): Map<PlayerId, RoomParticipant> =
        seats.mapIndexed { index, pid ->
            val name = if (pid == localId) {
                "شما"
            } else {
                botProfiles.firstOrNull { it.playerId == pid }?.displayNameFa ?: pid.value
            }
            pid to RoomParticipant(
                playerId = pid,
                nodeId = RaftNodeId("n-${index + 1}"),
                displayName = name,
                joinedOrder = index + 1L,
                status = ParticipantStatus.ACTIVE,
                isReady = true
            )
        }.toMap()
}
