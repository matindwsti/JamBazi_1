package com.example.ui.snakesandladders

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import com.example.core.gameapi.DefaultGameRegistry
import com.example.domain.model.BotDifficulty
import com.example.domain.model.MatchOutcomeAttribution
import com.example.domain.model.MatchPlayMode
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.snakesandladders.SnakesAndLaddersCommand
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersFinishRule
import com.example.game.snakesandladders.SnakesAndLaddersMode
import com.example.game.snakesandladders.SnakesAndLaddersPhase
import com.example.game.snakesandladders.SnakesAndLaddersPlayerState
import com.example.game.snakesandladders.SnakesAndLaddersRulesConfig
import com.example.game.snakesandladders.SnakesAndLaddersSpecialTile
import com.example.game.snakesandladders.SnakesAndLaddersState
import com.example.game.snakesandladders.SnakesAndLaddersStateMachine
import com.example.game.snakesandladders.SnakesAndLaddersTurnEvent
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.session.CompletedMatchRecordExtractor
import com.example.ui.gamedetail.GameDetailScreen
import com.example.ui.passandplay.PassAndPlayHostScreen
import com.example.ui.passandplay.PassAndPlaySessionController
import com.example.ui.theme.JamBaziTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class SnakesAndLaddersUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val p1 = PlayerId("p1")
    private val p2 = PlayerId("p2")
    private val participants = listOf(
        GameParticipantSnapshot(p1, "آرش", 1L, ParticipantStatus.ACTIVE),
        GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
    )

    private fun ctx(seq: Long) = GameSessionContext(
        roomId = RoomId("sl-ui-test"),
        governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
        humanHostPlayerId = null,
        participants = participants.associateBy { it.playerId },
        logIndex = seq,
        logTerm = 1L
    )

    private fun renderRtl(content: @androidx.compose.runtime.Composable () -> Unit) {
        composeRule.setContent {
            JamBaziTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    content()
                }
            }
        }
    }

    @Test
    fun gameplayScreen_rendersClassicAndPartyChallengePillsBoardAndPlayerChips() {
        val partySm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(
                mode = SnakesAndLaddersMode.PARTY_CHALLENGE,
                finishRule = SnakesAndLaddersFinishRule.EXACT_STAY
            ),
            initialParticipants = participants,
            matchSeed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        )

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = partySm.state,
                localPlayerId = p1,
                isSharedDevice = true,
                onRollDice = {},
                onChooseSwapTarget = {},
                onRematch = {},
                onExit = {}
            )
        }

        composeRule.onNodeWithTag("snakes_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_mode_pill").assertIsDisplayed()
        composeRule.onNodeWithText("چالشی دورهمی").assertIsDisplayed()
        composeRule.onNodeWithText("توقف برای عدد دقیق").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_board_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_player_chip_p2").assertIsDisplayed()
    }

    @Test
    fun rollDiceButton_triggersCallbackAndShowsFloatingEventBanner() {
        var rollCount = 0
        val sm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(mode = SnakesAndLaddersMode.CLASSIC),
            initialParticipants = participants,
            matchSeed = byteArrayOf(9, 8, 7, 6, 5, 4, 3, 2),
            fixedDiceSequence = listOf(4)
        )
        sm.applyCommand(ctx(1), ActionId("r1"), SnakesAndLaddersCommand.RollDice(p1))

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = sm.state,
                localPlayerId = p2,
                isSharedDevice = true,
                onRollDice = { rollCount += 1 },
                onChooseSwapTarget = {},
                onRematch = {},
                onExit = {}
            )
        }

        composeRule.onNodeWithTag("snakes_event_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_dice_face").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_roll_dice_button").performClick()
        assertEquals(1, rollCount)
    }

    @Test
    fun swapChoiceOverlay_invokesOpponentTargetAndSkipCallbacks() {
        val chosenTargets = mutableListOf<String?>()
        val swapState = SnakesAndLaddersState(
            players = listOf(
                SnakesAndLaddersPlayerState(p1, "آرش", seatIndex = 0, colorIndex = 0, position = 26),
                SnakesAndLaddersPlayerState(p2, "سارا", seatIndex = 1, colorIndex = 1, position = 62)
            ),
            activeSeatIndex = 0,
            phase = SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE,
            lastDiceValue = 3,
            lastEvent = SnakesAndLaddersTurnEvent(
                actorId = p1,
                diceValue = 3,
                fromPosition = 23,
                landedPosition = 26,
                finalPosition = 26,
                triggeredSpecial = SnakesAndLaddersSpecialTile.SWAP_CHOICE,
                summaryFa = "آرش به خانه جابه‌جایی تاکتیکی (۲۶) رسید."
            ),
            rulesConfig = SnakesAndLaddersRulesConfig(mode = SnakesAndLaddersMode.PARTY_CHALLENGE)
        )

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = swapState,
                localPlayerId = p1,
                isSharedDevice = true,
                onRollDice = {},
                onChooseSwapTarget = { chosenTargets += it },
                onRematch = {},
                onExit = {}
            )
        }

        composeRule.onNodeWithTag("snakes_swap_choice_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_swap_target_p2").performClick()
        composeRule.onNodeWithTag("snakes_swap_skip_button").performClick()
        assertEquals(listOf("p2", null), chosenTargets)
    }

    @Test
    fun matchFinishedCard_rendersStandingsAndTriggersRematchAndExit() {
        var rematched = 0
        var exited = 0
        val finishedState = SnakesAndLaddersState(
            players = listOf(
                SnakesAndLaddersPlayerState(p1, "آرش", seatIndex = 0, colorIndex = 0, position = 100, laddersClimbed = 3),
                SnakesAndLaddersPlayerState(p2, "سارا", seatIndex = 1, colorIndex = 1, position = 74, snakesBitten = 2)
            ),
            activeSeatIndex = 0,
            phase = SnakesAndLaddersPhase.MATCH_FINISHED,
            winnerPlayerId = p1,
            standings = SnakesAndLaddersStateMachine.computeStandings(
                listOf(
                    SnakesAndLaddersPlayerState(p1, "آرش", seatIndex = 0, colorIndex = 0, position = 100, laddersClimbed = 3),
                    SnakesAndLaddersPlayerState(p2, "سارا", seatIndex = 1, colorIndex = 1, position = 74, snakesBitten = 2)
                ),
                winnerId = p1
            )
        )

        renderRtl {
            SnakesAndLaddersGameplayScreen(
                state = finishedState,
                localPlayerId = p1,
                isSharedDevice = true,
                onRollDice = {},
                onChooseSwapTarget = {},
                onRematch = { rematched += 1 },
                onExit = { exited += 1 }
            )
        }

        composeRule.onNodeWithTag("snakes_finished_section").assertIsDisplayed()
        composeRule.onNodeWithText("برنده: آرش!").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_rematch_button").performClick()
        composeRule.onNodeWithTag("snakes_exit_button").performClick()
        assertEquals(1, rematched)
        assertEquals(1, exited)
    }

    @Test
    fun passAndPlayHostScreen_launchesOpenBoardWithoutPrivacyCurtainAndSoloBotStepsCleanly() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = SnakesAndLaddersConstants.GAME_ID,
            playerNames = listOf("آرش", "سارا"),
            seed = 4242L
        )

        renderRtl {
            val state by controller.uiState.collectAsState()
            state?.let {
                PassAndPlayHostScreen(
                    uiState = it,
                    controller = controller,
                    onExitToHome = {}
                )
            }
        }

        assertTrue(composeRule.onAllNodesWithTag("pnp_handoff_overlay").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("pnp_host_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("snakes_roll_dice_button").performClick()

        val afterRoll = requireNotNull(controller.uiState.value)
        assertNull(afterRoll.pendingPrivacyHandoffForPlayerId)
        assertNotNull(afterRoll.snapshot.activeSnakesAndLaddersState?.lastDiceValue)

        // Verify Solo-AI bot turn & stats attribution
        controller.startSoloSnakesAndLaddersMatch(
            botCount = 1,
            rulesConfig = SnakesAndLaddersRulesConfig(mode = SnakesAndLaddersMode.PARTY_CHALLENGE),
            botDifficulty = BotDifficulty.HARD,
            humanDisplayName = "آرش",
            seed = 1234L
        )
        val soloInitial = requireNotNull(controller.uiState.value)
        assertTrue(soloInitial.isSoloAiMode)
        assertEquals(1, soloInitial.botPlayerIds.size)
        assertEquals(BotDifficulty.HARD, soloInitial.botDifficulty)
        val humanId = soloInitial.playerIds.first()
        val soloRecord = CompletedMatchRecordExtractor.extractPassAndPlayMatchRecord(
            matchId = "solo:sl:1",
            gameId = SnakesAndLaddersConstants.GAME_ID,
            snapshot = soloInitial.snapshot,
            playerNames = soloInitial.playerNames,
            orderedPlayerIds = soloInitial.playerIds,
            isSoloAi = true,
            botDifficulty = BotDifficulty.HARD,
            humanPlayerId = humanId
        )
        assertNotNull(soloRecord)
        assertEquals(MatchPlayMode.SOLO_AI, soloRecord!!.mode)
        assertEquals(BotDifficulty.HARD, soloRecord.botDifficulty)
        assertEquals(MatchOutcomeAttribution.PERSONAL_LOSS, soloRecord.attribution)
    }

    @Test
    fun gameDetailScreen_showsBothSoloAiAndPassAndPlayButtonsForSnakesAndLadders() {
        val registry = DefaultGameRegistry.create()
        val game = requireNotNull(registry.findById(SnakesAndLaddersConstants.GAME_ID)).metadata

        renderRtl {
            GameDetailScreen(
                game = game,
                onNavigateBack = {},
                onCreateRoomWithGame = {},
                onStartSoloSnakesAndLadders = { _, _, _ -> },
                onStartPassAndPlay = {}
            )
        }

        composeRule.onNodeWithTag("game_detail_pass_and_play_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("بازی روی یک گوشی («مار و پله»)").assertIsDisplayed()
        composeRule.onNodeWithTag("game_detail_solo_bot_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("بازی تک‌نفره با هوش مصنوعی (مار و پله)").assertIsDisplayed()
    }
}
