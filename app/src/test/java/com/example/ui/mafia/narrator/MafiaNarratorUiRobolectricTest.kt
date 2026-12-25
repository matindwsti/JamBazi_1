package com.example.ui.mafia.narrator

import androidx.compose.runtime.produceState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.domain.model.MatchOutcomeAttribution
import com.example.domain.model.MatchPlayMode
import com.example.domain.model.PartyTournamentEngine
import com.example.domain.model.TournamentPlayer
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.narrator.MafiaNarratorConfig
import com.example.game.mafia.narrator.MafiaNarratorConstants
import com.example.game.mafia.narrator.MafiaNarratorEngine
import com.example.game.mafia.narrator.NarratorFaction
import com.example.game.mafia.narrator.NarratorPhase
import com.example.game.mafia.narrator.NarratorRole
import com.example.session.CompletedMatchRecordExtractor
import com.example.ui.home.PassAndPlaySetupSheet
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
@Config(sdk = [36], qualifiers = "w360dp-h640dp-mdpi")
class MafiaNarratorUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sixPlayers = listOf("آرش", "سارا", "امید", "مینا", "رضا", "نگار")

    @Test
    fun passAndPlaySetupSheet_defaultsToNarratorless_andInvokesStandardCallback() {
        var standardCalledWith: Pair<String, List<String>>? = null
        var narratorCalled = false

        composeRule.setContent {
            JamBaziTheme {
                PassAndPlaySetupSheet(
                    gameId = MafiaConstants.GAME_ID,
                    onBackToPicker = {},
                    onDismiss = {},
                    onStartPassAndPlayMatch = { gameId, names -> standardCalledWith = gameId to names },
                    onStartMafiaNarratorMatch = { _, _, _ -> narratorCalled = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_mode_narratorless_chip").assertIsSelected()
        composeRule.onNodeWithTag("mafia_mode_narrator_chip").assertIsNotSelected()
        composeRule.onNodeWithTag("mafia_narrator_name_input").assertDoesNotExist()

        composeRule.onNodeWithTag("pass_and_play_setup_start_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(MafiaConstants.GAME_ID, standardCalledWith?.first)
        assertEquals(false, narratorCalled)
    }

    @Test
    fun passAndPlaySetupSheet_switchesToNarratorMode_andLaunchesWithConfig() {
        var standardCalled = false
        var capturedNarratorName: String? = null
        var capturedConfig: MafiaNarratorConfig? = null
        var capturedPlayers: List<String> = emptyList()

        composeRule.setContent {
            JamBaziTheme {
                PassAndPlaySetupSheet(
                    gameId = MafiaConstants.GAME_ID,
                    onBackToPicker = {},
                    onDismiss = {},
                    onStartPassAndPlayMatch = { _, _ -> standardCalled = true },
                    onStartMafiaNarratorMatch = { names, narratorName, config ->
                        capturedPlayers = names
                        capturedNarratorName = narratorName
                        capturedConfig = config
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_mode_narrator_chip")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_mode_narrator_chip").assertIsSelected()
        composeRule.onNodeWithTag("mafia_narrator_name_input")
            .performScrollTo()
            .performTextClearance()
        composeRule.onNodeWithTag("mafia_narrator_name_input")
            .performTextInput("مانی")
        composeRule.onNodeWithTag("mafia_narrator_toggle_reveal_role")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pass_and_play_setup_start_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(false, standardCalled)
        assertEquals("مانی", capturedNarratorName)
        assertEquals(true, capturedConfig?.revealEliminatedRoleOnExit)
        assertTrue(capturedPlayers.isNotEmpty())
    }

    @Test
    fun mafiaNarratorHostFlow_privacyCurtain_detectiveBadge_privateNotes_andStatsExtraction() {
        val controller = PassAndPlaySessionController()
        controller.startMafiaNarratorMatch(
            playerNames = sixPlayers,
            narratorName = "مانی",
            config = MafiaNarratorConfig(
                includeGodfather = true,
                includeSniper = false,
                revealEliminatedRoleOnExit = true
            ),
            seed = 2026L
        )

        composeRule.setContent {
            val state = produceState(initialValue = controller.uiState.value) {
                controller.uiState.collect { value = it }
            }
            JamBaziTheme {
                state.value?.let { current ->
                    PassAndPlayHostScreen(
                        uiState = current,
                        controller = controller,
                        onExitToHome = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Privacy curtain locks for each player during ROLE_DISTRIBUTION
        for (idx in sixPlayers.indices) {
            composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
            composeRule.onNodeWithTag("pnp_handoff_title").assertTextContains(sixPlayers[idx], substring = true)
            composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("narrator_revealed_role_title").assertIsDisplayed()
            composeRule.onNodeWithTag("narrator_roles_peek_toggle").assertDoesNotExist()
            composeRule.onNodeWithTag("narrator_confirm_role_button")
                .performScrollTo()
                .performClick()
            composeRule.waitForIdle()
        }

        // 2. Right after last player confirms, one-time handoff curtain locks for Narrator
        assertEquals(NarratorPhase.NIGHT_MAFIA, controller.uiState.value!!.activeMafiaNarratorState?.phase)
        composeRule.onNodeWithTag("pnp_handoff_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("pnp_handoff_title").assertTextContains("مانی", substring = true)
        composeRule.onNodeWithTag("pnp_handoff_confirm_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mafia_narrator_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("narrator_roles_peek_toggle").assertIsDisplayed()

        // 3. Night 1: Mafia targets a citizen (keep Doctor and Detective alive for clean flow)
        val initialState = controller.uiState.value!!.activeMafiaNarratorState!!
        val citizenVictim = initialState.players.first { it.role == NarratorRole.CITIZEN }
        val detectiveSeat = initialState.players.first { it.role == NarratorRole.DETECTIVE }
        val godfatherSeat = initialState.players.first { it.role == NarratorRole.GODFATHER }
        val mafiaSeat = initialState.players.first { it.role == NarratorRole.MAFIA }

        composeRule.onNodeWithTag("narrator_target_${citizenVictim.playerId}")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("narrator_night_confirm_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        // Doctor saves detective (different from citizenVictim so kill succeeds)
        assertEquals(NarratorPhase.NIGHT_DOCTOR, controller.uiState.value!!.activeMafiaNarratorState?.phase)
        composeRule.onNodeWithTag("narrator_target_${detectiveSeat.playerId}")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("narrator_night_confirm_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        // Detective queries Godfather -> must show NEGATIVE badge!
        assertEquals(NarratorPhase.NIGHT_DETECTIVE, controller.uiState.value!!.activeMafiaNarratorState?.phase)
        composeRule.onNodeWithTag("narrator_target_${godfatherSeat.playerId}")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("narrator_night_confirm_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("narrator_detective_result_badge")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains(MafiaNarratorConstants.DETECTIVE_NEGATIVE_BADGE_FA, substring = true)
        composeRule.onNodeWithTag("narrator_detective_continue_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        // 4. Morning report: private notes hidden by default until toggled
        val morningState = controller.uiState.value!!.activeMafiaNarratorState!!
        assertEquals(NarratorPhase.MORNING_REPORT, morningState.phase)
        val firstPrivateNote = morningState.lastMorningReport!!.narratorPrivateNotesFa.first()
        composeRule.onNodeWithTag("narrator_public_morning_card").assertIsDisplayed()
        composeRule.onNodeWithText(firstPrivateNote, substring = true).assertDoesNotExist()

        composeRule.onNodeWithTag("narrator_private_notes_toggle")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(firstPrivateNote, substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        // 5. Day discussion -> Day voting -> eliminate Mafia
        composeRule.onNodeWithTag("narrator_proceed_morning_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("narrator_discussion_timer_text").assertIsDisplayed()

        composeRule.onNodeWithTag("narrator_start_voting_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("narrator_vote_plus_${mafiaSeat.playerId}")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("narrator_vote_row_${mafiaSeat.playerId}")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("narrator_confirm_elimination_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        // 6. Round 2 starts directly with NO narrator privacy curtain!
        assertEquals(2, controller.uiState.value!!.activeMafiaNarratorState?.roundNumber)
        assertEquals(NarratorPhase.NIGHT_MAFIA, controller.uiState.value!!.activeMafiaNarratorState?.phase)
        assertNull(controller.uiState.value!!.pendingPrivacyHandoffForPlayerId)
        assertTrue(composeRule.onAllNodesWithTag("pnp_handoff_overlay").fetchSemanticsNodes().isEmpty())

        // Mafia skips kill -> Doctor saves Detective -> Detective skips -> Morning -> Day Vote Godfather -> Citizens win!
        composeRule.onNodeWithTag("narrator_mafia_no_kill_option")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("narrator_night_confirm_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("narrator_target_${detectiveSeat.playerId}")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("narrator_night_confirm_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("narrator_detective_skip_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("narrator_proceed_morning_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("narrator_start_voting_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("narrator_vote_row_${godfatherSeat.playerId}")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("narrator_confirm_elimination_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        // 7. Match Finished + CompletedMatchRecordExtractor & PartyTournamentEngine integration
        val finishedUiState = controller.uiState.value!!
        val finalState = finishedUiState.activeMafiaNarratorState!!
        assertEquals(NarratorPhase.MATCH_FINISHED, finalState.phase)
        assertEquals(NarratorFaction.CITIZEN, finalState.winnerFaction)
        assertTrue(finishedUiState.isMatchFinished)
        composeRule.onNodeWithTag("narrator_finished_section").assertIsDisplayed()

        val record = CompletedMatchRecordExtractor.extractPassAndPlayMatchRecord(
            matchId = "pnp:mafia:narrator-test",
            gameId = MafiaConstants.GAME_ID,
            snapshot = finishedUiState.snapshot,
            playerNames = finishedUiState.playerNames,
            orderedPlayerIds = finishedUiState.playerIds,
            completedAtEpochMs = 1_700_000_000_000L,
            mafiaNarratorState = finalState
        )
        assertNotNull(record)
        assertEquals(MatchPlayMode.PASS_AND_PLAY, record!!.mode)
        assertEquals(MatchOutcomeAttribution.GROUP_SHARED, record.attribution)
        assertEquals(6, record.playerCount)

        val tournamentPlayers = sixPlayers.mapIndexed { idx, name ->
            TournamentPlayer(id = "tp_$idx", name = name)
        }
        val (winnerIds, _) = PartyTournamentEngine.extractWinnersFromPassAndPlayMatch(
            matchRecord = record,
            tournamentPlayers = tournamentPlayers
        )
        val expectedCitizenCount = finalState.players.count { it.faction == NarratorFaction.CITIZEN }
        assertEquals(expectedCitizenCount, winnerIds.size)
        assertEquals(NarratorFaction.CITIZEN, MafiaNarratorEngine.checkWinner(finalState.players))
    }

    @Test
    fun mafiaNarrator_dayVotingSkip_advancesToNextNightWithoutCurtain() {
        val controller = PassAndPlaySessionController()
        controller.startMafiaNarratorMatch(
            playerNames = sixPlayers,
            narratorName = "راوی",
            config = MafiaNarratorConfig(includeGodfather = true, includeSniper = false),
            seed = 77L
        )
        // Finish distribution + narrator handoff
        repeat(sixPlayers.size) {
            controller.confirmPrivacyHandoff()
            controller.confirmNarratorCurrentPlayerSawRole()
        }
        controller.confirmPrivacyHandoff()
        controller.recordNarratorMafiaTarget(null)
        controller.recordNarratorDoctorSave(null)
        controller.recordNarratorDetectiveQuery(null)
        controller.proceedNarratorFromMorningToDay()
        controller.startNarratorDayVoting()

        composeRule.setContent {
            val state = produceState(initialValue = controller.uiState.value) {
                controller.uiState.collect { value = it }
            }
            JamBaziTheme {
                state.value?.let { current ->
                    PassAndPlayHostScreen(
                        uiState = current,
                        controller = controller,
                        onExitToHome = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("narrator_skip_elimination_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        val uiState = controller.uiState.value!!
        assertEquals(2, uiState.activeMafiaNarratorState?.roundNumber)
        assertEquals(NarratorPhase.NIGHT_MAFIA, uiState.activeMafiaNarratorState?.phase)
        assertNull(uiState.pendingPrivacyHandoffForPlayerId)
        composeRule.onNodeWithTag("mafia_narrator_screen").assertIsDisplayed()
    }
}
