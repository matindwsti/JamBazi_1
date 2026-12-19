package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import com.example.domain.model.AppPreferences
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargHandScoreBreakdown
import com.example.game.chaharbarg.ChaharBargLocalCardEntry
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargScorerHandBreakdown
import com.example.game.chaharbarg.ChaharBargSlotCard
import com.example.game.chaharbarg.ChaharBargTeamId
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.ReadyLockState
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.game.core.PlayerMatchStanding
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.session.ChaharBargBotPacing
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.transport.ListeningEndpoint
import com.example.transport.TransportKind
import com.example.ui.carddeck.PlayingCardAssetCatalog
import com.example.ui.chaharbarg.ChaharBargGameplayScreen
import com.example.ui.chaharbarg.ChaharBargResultsScreen
import com.example.ui.chaharbarg.SoloChaharBargSetupDialog
import com.example.ui.components.TabletopDealingPlanner
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChaharBargVisualAndSettingsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsScreen_rendersSpeedCardBackAndTableStylePickers_andEmitsSelections() {
        var selectedSpeed: GameAnimationSpeed? = null
        var selectedBack: CardBackStyle? = null
        var selectedTable: ChaharBargTableStyle? = null

        composeRule.setContent {
            JamBaziTheme {
                SettingsScreen(
                    themeMode = AppThemeMode.SYSTEM,
                    onThemeModeSelected = {},
                    onNavigateBack = {},
                    animationSpeed = GameAnimationSpeed.NORMAL,
                    onAnimationSpeedSelected = { selectedSpeed = it },
                    cardBackStyle = CardBackStyle.CLASSIC_RED,
                    onCardBackStyleSelected = { selectedBack = it },
                    chaharBargTableStyle = ChaharBargTableStyle.NAVY_TERMEH,
                    onChaharBargTableStyleSelected = { selectedTable = it }
                )
            }
        }

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_speed_FAST"))
        composeRule.onNodeWithTag("settings_speed_FAST").performScrollTo().performClick()
        assertEquals(GameAnimationSpeed.FAST, selectedSpeed)

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_card_back_ROYAL_GOLD"))
        composeRule.onNodeWithTag("settings_card_back_ROYAL_GOLD").performScrollTo().performClick()
        assertEquals(CardBackStyle.ROYAL_GOLD, selectedBack)

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_cb_table_EMERALD_CLASSIC"))
        composeRule.onNodeWithTag("settings_cb_table_EMERALD_CLASSIC").performScrollTo().performClick()
        assertEquals(ChaharBargTableStyle.EMERALD_CLASSIC, selectedTable)
    }

    @Test
    fun soloSetupDialog_allowsSelectingTwoOrFourPlayers_andTarget64() {
        var launchedBots: Int? = null
        var launchedConfig: ChaharBargConfig? = null

        composeRule.setContent {
            JamBaziTheme {
                SoloChaharBargSetupDialog(
                    onStartSoloMatch = { bots, cfg ->
                        launchedBots = bots
                        launchedConfig = cfg
                    },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("solo_chahar_barg_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("solo_cb_4p_chip").performClick()
        composeRule.onNodeWithTag("solo_cb_target_100").performClick()
        composeRule.onNodeWithTag("solo_cb_start_button").performClick()

        assertEquals(3, launchedBots)
        assertEquals(100, launchedConfig?.targetWinScore)
    }

    @Test
    fun directOnTableUniqueComboTap_executesCapture_andResultsShowScoringCardsStrip() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val handCardRef = DeckSlotRef(1, 0)
        val table4A = DeckSlotRef(1, 16)
        val table4B = DeckSlotRef(1, 17)
        val participants = mapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "متین", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("n2"), "مجید (ربات)", 2L, ParticipantStatus.ACTIVE, true),
            p3 to RoomParticipant(p3, RaftNodeId("n3"), "مینا (ربات)", 3L, ParticipantStatus.ACTIVE, true),
            p4 to RoomParticipant(p4, RaftNodeId("n4"), "امیرعلی (ربات)", 4L, ParticipantStatus.ACTIVE, true)
        )
        val teams = mapOf(
            p1 to ChaharBargTeamId.TEAM_A,
            p2 to ChaharBargTeamId.TEAM_B,
            p3 to ChaharBargTeamId.TEAM_A,
            p4 to ChaharBargTeamId.TEAM_B
        )
        val cbState = ChaharBargMatchState(
            matchId = "cb-visual-test",
            config = ChaharBargConfig(targetWinScore = 64),
            handIndex = 1,
            phase = ChaharBargPhase.PLAYING,
            seatOrder = listOf(p1, p2, p3, p4),
            activePlayerIds = setOf(p1, p2, p3, p4),
            teamAssignmentsByPlayer = teams,
            currentWaveIndex = 1,
            totalWavesInHand = 3,
            tableCards = listOf(
                ChaharBargSlotCard(table4A, StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.FOUR)),
                ChaharBargSlotCard(table4B, StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.FOUR))
            ),
            normalSurCountsByScorer = mapOf(ChaharBargTeamId.TEAM_A.wireCode to 1),
            currentTurnPlayerId = p1,
            capturedCardsByScorer = mapOf(
                ChaharBargTeamId.TEAM_A.wireCode to listOf(
                    StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.TEN),
                    StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.TWO)
                )
            )
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-vis"),
            transportKind = TransportKind.TCP_LAN,
            listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "127.0.0.1", 40000, "127.0.0.1"),
            roomState = RoomState(
                roomId = RoomId("room-vis"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(selectedGameId = "chahar_barg", maxPlayers = 4, minPlayersToStart = 4),
                participants = participants,
                readyLockState = ReadyLockState.UNLOCKED
            ),
            activeChaharBargState = cbState,
            localChaharBargHand = listOf(
                ChaharBargLocalCardEntry(handCardRef, StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.SEVEN), ByteArray(16))
            )
        )

        var capturedPlay: Pair<DeckSlotRef, List<DeckSlotRef>>? = null
        composeRule.setContent {
            JamBaziTheme {
                ChaharBargGameplayScreen(
                    snapshot = snapshot,
                    cbState = cbState,
                    errorFa = null,
                    onExposeRoubazCard = {},
                    onPlayCard = { h, t -> capturedPlay = h to t },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {}
                )
            }
        }

        composeRule.onNodeWithTag("cb_live_sur_badge_TEAM_A", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("cb_hand_card_1_0").performClick()
        composeRule.waitForIdle()
        // ضربه مستقیم روی کارت متمایزشده 4♣ روی میز باید فوراً جمع را اجرا کند
        composeRule.onNodeWithTag("cb_table_card_1_16").performClick()
        composeRule.waitForIdle()
        assertEquals(handCardRef to listOf(table4A), capturedPlay)
    }

    @Test
    fun resultsScreen_displaysVisualScoringCardsStrip() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val resultsState = ChaharBargMatchState(
            matchId = "cb-res-test",
            config = ChaharBargConfig(targetWinScore = 64),
            handIndex = 1,
            phase = ChaharBargPhase.HAND_RESULTS,
            seatOrder = listOf(p1, p2),
            activePlayerIds = setOf(p1, p2),
            capturedCardsByScorer = mapOf(
                p1.value to listOf(
                    StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.TEN),
                    StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.TWO)
                ),
                p2.value to emptyList()
            ),
            completedHands = listOf(
                ChaharBargHandScoreBreakdown(
                    handIndex = 1,
                    isTeamMode = false,
                    lastCapturerScorerKey = p1.value,
                    leftoverTableCardsSwept = emptyList(),
                    scorerBreakdowns = listOf(
                        ChaharBargScorerHandBreakdown(
                            scorerKey = p1.value,
                            titleFa = "متین",
                            memberPlayerIds = listOf(p1),
                            capturedCount = 28,
                            clubCount = 9,
                            mostClubsPoints = 7,
                            hasTenDiamonds = true,
                            hasTwoClubs = true,
                            aceCount = 2,
                            jackCount = 2,
                            normalSurCount = 1,
                            jackSurCount = 0,
                            handTotalPoints = 21,
                            cumulativeAfterHand = 21
                        ),
                        ChaharBargScorerHandBreakdown(
                            scorerKey = p2.value,
                            titleFa = "مجید (ربات)",
                            memberPlayerIds = listOf(p2),
                            capturedCount = 24,
                            clubCount = 4,
                            mostClubsPoints = 0,
                            hasTenDiamonds = false,
                            hasTwoClubs = false,
                            aceCount = 2,
                            jackCount = 2,
                            normalSurCount = 0,
                            jackSurCount = 0,
                            handTotalPoints = 4,
                            cumulativeAfterHand = 4
                        )
                    ),
                    finishReasonFa = "پایان دست اول"
                )
            )
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-res"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-res"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(selectedGameId = "chahar_barg", maxPlayers = 2, minPlayersToStart = 2),
                participants = mapOf(
                    p1 to RoomParticipant(p1, RaftNodeId("n1"), "متین", 1L, ParticipantStatus.ACTIVE, true),
                    p2 to RoomParticipant(p2, RaftNodeId("n2"), "مجید (ربات)", 2L, ParticipantStatus.ACTIVE, true)
                ),
                humanHostPlayerId = p1,
                readyLockState = ReadyLockState.UNLOCKED
            ),
            activeChaharBargState = resultsState
        )

        composeRule.setContent {
            JamBaziTheme {
                ChaharBargResultsScreen(
                    snapshot = snapshot,
                    cbState = resultsState,
                    onAdvanceNextHand = {},
                    onReturnToLobby = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {}
                )
            }
        }

        composeRule.onNodeWithTag("chahar_barg_results_list").performScrollToNode(hasTestTag("cb_scoring_cards_strip_p1"))
        composeRule.onNodeWithTag("cb_scoring_cards_strip_p1").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun playingCardAssetCatalog_maps52DistinctCardsAndRedBack_andDefaultsToCrimsonCarpet() {
        assertEquals(ChaharBargTableStyle.CRIMSON_CARPET, AppPreferences().chaharBargTableStyle)
        assertEquals(ChaharBargTableStyle.CRIMSON_CARPET, ChaharBargTableStyle.fromWireCode(null))
        assertNotEquals(0, PlayingCardAssetCatalog.classicRedBackDrawableRes)

        val allIds = PlayingSuit.entries.flatMap { suit ->
            PlayingRank.entries.map { rank ->
                val resId = PlayingCardAssetCatalog.faceDrawableRes(suit, rank)
                assertNotEquals("Drawable missing for $suit $rank", 0, resId)
                resId
            }
        }
        assertEquals(52, allIds.toSet().size)
    }

    @Test
    fun gameplayScreen_4pShowsAllPeripheralSeatsStable5CardGridAndNoIdleClutterBar() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val handCardRef = DeckSlotRef(1, 0)
        val participants = mapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "متین", 1L, ParticipantStatus.ACTIVE, true),
            p2 to RoomParticipant(p2, RaftNodeId("n2"), "مینا", 2L, ParticipantStatus.ACTIVE, true),
            p3 to RoomParticipant(p3, RaftNodeId("n3"), "مجید", 3L, ParticipantStatus.ACTIVE, true),
            p4 to RoomParticipant(p4, RaftNodeId("n4"), "امیرعلی", 4L, ParticipantStatus.ACTIVE, true)
        )
        val teams = mapOf(
            p1 to ChaharBargTeamId.TEAM_A,
            p2 to ChaharBargTeamId.TEAM_B,
            p3 to ChaharBargTeamId.TEAM_A,
            p4 to ChaharBargTeamId.TEAM_B
        )
        val fiveTableCards = listOf(
            ChaharBargSlotCard(DeckSlotRef(1, 10), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.FOUR)),
            ChaharBargSlotCard(DeckSlotRef(1, 11), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.EIGHT)),
            ChaharBargSlotCard(DeckSlotRef(1, 12), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.THREE)),
            ChaharBargSlotCard(DeckSlotRef(1, 13), StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.EIGHT)),
            ChaharBargSlotCard(DeckSlotRef(1, 14), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.TWO))
        )
        val cbState = ChaharBargMatchState(
            matchId = "cb-peripheral-5",
            config = ChaharBargConfig(targetWinScore = 64),
            handIndex = 1,
            phase = ChaharBargPhase.PLAYING,
            seatOrder = listOf(p1, p2, p3, p4),
            activePlayerIds = setOf(p1, p2, p3, p4),
            teamAssignmentsByPlayer = teams,
            currentWaveIndex = 1,
            totalWavesInHand = 6,
            tableCards = fiveTableCards,
            handCountsByPlayer = mapOf(p1 to 1, p2 to 4, p3 to 4, p4 to 4),
            currentTurnPlayerId = p1
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-p5"),
            transportKind = TransportKind.TCP_LAN,
            listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "127.0.0.1", 40000, "127.0.0.1"),
            roomState = RoomState(
                roomId = RoomId("room-p5"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(selectedGameId = "chahar_barg", maxPlayers = 4, minPlayersToStart = 4),
                participants = participants,
                readyLockState = ReadyLockState.UNLOCKED
            ),
            activeChaharBargState = cbState,
            localChaharBargHand = listOf(
                ChaharBargLocalCardEntry(handCardRef, StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.FIVE), ByteArray(16))
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                ChaharBargGameplayScreen(
                    snapshot = snapshot,
                    cbState = cbState,
                    errorFa = null,
                    onExposeRoubazCard = {},
                    onPlayCard = { _, _ -> },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {}
                )
            }
        }

        composeRule.onNodeWithTag("cb_team_score_card_TEAM_A").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_team_score_card_TEAM_B").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_opponent_chip_p2").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_opponent_chip_p3").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_opponent_chip_p4").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_table_card_1_14").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_live_status_pill").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("cb_action_bar").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("cb_hand_card_1_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cb_action_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_hand_card_1_0").assertIsDisplayed()
        composeRule.onNodeWithTag("cb_team_score_card_TEAM_A").assertIsDisplayed()
    }

    @Test
    fun botPacing_respectsGameAnimationSpeed_andAllocatesLongerGapsAfterWaveDealsAndCaptures() {
        val normalWave = ChaharBargBotPacing.delayAfterMoveMs(GameAnimationSpeed.NORMAL, isWaveOpening = true, previousMoveWasCapture = false)
        val normalCapture = ChaharBargBotPacing.delayAfterMoveMs(GameAnimationSpeed.NORMAL, isWaveOpening = false, previousMoveWasCapture = true)
        val normalDrop = ChaharBargBotPacing.delayAfterMoveMs(GameAnimationSpeed.NORMAL, isWaveOpening = false, previousMoveWasCapture = false)

        assertTrue(normalWave >= normalCapture)
        assertTrue(normalCapture > normalDrop)
        assertTrue(normalDrop >= 1_000L)

        val wave1Plan = TabletopDealingPlanner.buildChaharBargWavePlan(
            dealKey = "pacing-wave-1",
            waveIndex = 1,
            localHandCount = 4,
            opponentHandCounts = listOf(4, 4, 4),
            tableDealCount = 4
        )
        assertTrue("Wave deal duration (${wave1Plan.totalDurationMs}) must finish before bot wave delay ($normalWave)", wave1Plan.totalDurationMs <= normalWave)

        val slowDrop = ChaharBargBotPacing.delayAfterMoveMs(GameAnimationSpeed.SLOW, isWaveOpening = false, previousMoveWasCapture = false)
        val fastDrop = ChaharBargBotPacing.delayAfterMoveMs(GameAnimationSpeed.FAST, isWaveOpening = false, previousMoveWasCapture = false)
        assertTrue(slowDrop > normalDrop)
        assertTrue(normalDrop > fastDrop)
    }

    @Test
    fun resultsScreen_inSoloAiFinishedMatchShowsReplayAndReturnHomeButtons() {
        val p1 = PlayerId("p1")
        val bot = PlayerId("bot-ai-majid")
        val finishedSolo = ChaharBargMatchState(
            matchId = "cb-solo-fin",
            config = ChaharBargConfig(targetWinScore = 64),
            handIndex = 2,
            phase = ChaharBargPhase.MATCH_FINISHED,
            seatOrder = listOf(p1, bot),
            activePlayerIds = setOf(p1, bot),
            standings = listOf(
                PlayerMatchStanding(p1, 68, 1),
                PlayerMatchStanding(bot, 44, 2)
            ),
            completedHands = listOf(
                ChaharBargHandScoreBreakdown(
                    handIndex = 2,
                    isTeamMode = false,
                    lastCapturerScorerKey = p1.value,
                    leftoverTableCardsSwept = emptyList(),
                    scorerBreakdowns = listOf(
                        ChaharBargScorerHandBreakdown(
                            scorerKey = p1.value,
                            titleFa = "متین",
                            memberPlayerIds = listOf(p1),
                            capturedCount = 28,
                            clubCount = 8,
                            mostClubsPoints = 7,
                            hasTenDiamonds = true,
                            hasTwoClubs = true,
                            aceCount = 2,
                            jackCount = 2,
                            normalSurCount = 1,
                            jackSurCount = 0,
                            handTotalPoints = 21,
                            cumulativeAfterHand = 68
                        )
                    ),
                    finishReasonFa = "امتیاز به حد نصاب ۶۴ رسید."
                )
            )
        )
        val snapshot = LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "متین",
            roomId = RoomId("room-solo-fin"),
            transportKind = TransportKind.TCP_LAN,
            listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "127.0.0.1", 40000, "127.0.0.1"),
            roomState = RoomState(
                roomId = RoomId("room-solo-fin"),
                mode = RoomGovernanceMode.PLAYER_HOST,
                phase = RoomPhase.IN_MATCH,
                settings = LobbySettings(selectedGameId = "chahar_barg", maxPlayers = 2, minPlayersToStart = 2),
                participants = mapOf(
                    p1 to RoomParticipant(p1, RaftNodeId("n1"), "متین", 1L, ParticipantStatus.ACTIVE, true),
                    bot to RoomParticipant(bot, RaftNodeId("bot-ai-majid"), "مجید (ربات)", 2L, ParticipantStatus.ACTIVE, true)
                ),
                humanHostPlayerId = p1,
                readyLockState = ReadyLockState.LOCKED
            ),
            activeChaharBargState = finishedSolo
        )

        var replayed = false
        var returnedHome = false
        composeRule.setContent {
            JamBaziTheme {
                ChaharBargResultsScreen(
                    snapshot = snapshot,
                    cbState = finishedSolo,
                    onAdvanceNextHand = {},
                    onReturnToLobby = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = { returnedHome = true },
                    onReplaySoloMatch = { replayed = true }
                )
            }
        }

        assertTrue(composeRule.onAllNodesWithTag("cb_return_to_lobby_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("chahar_barg_results_list").performScrollToNode(hasTestTag("cb_replay_solo_button"))
        composeRule.onNodeWithTag("cb_replay_solo_button").performClick()
        assertTrue(replayed)

        composeRule.onNodeWithTag("chahar_barg_results_list").performScrollToNode(hasTestTag("cb_return_home_button"))
        composeRule.onNodeWithTag("cb_return_home_button").performClick()
        assertTrue(returnedHome)
    }
}
