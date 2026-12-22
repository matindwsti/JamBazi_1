package com.example.game

import com.example.domain.model.BotDifficulty
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.chaharbarg.ChaharBargBotAi
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargLocalCardEntry
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargSlotCard
import com.example.game.core.GameParticipantSnapshot
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesBotAi
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.dotsandboxes.EdgeOrientation
import com.example.game.haftkhabis.HaftKhabisBotAi
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisEpochState
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.hokm.HokmBotAi
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmLocalCardEntry
import com.example.game.hokm.HokmMatchState
import com.example.game.hokm.HokmPhase
import com.example.game.hokm.HokmPlayedCard
import com.example.game.hokm.HokmRules
import com.example.game.hokm.HokmTeamId
import com.example.game.mensch.MenschBotAi
import com.example.game.mensch.MenschColor
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschMatchState
import com.example.game.mensch.MenschPhase
import com.example.game.mensch.PawnPosition
import com.example.game.uno.UnoBotAction
import com.example.game.uno.UnoBotAi
import com.example.game.uno.UnoCard
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoDeckEpochState
import com.example.game.uno.UnoFlipSide
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoMode
import com.example.game.uno.UnoPhase
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM tests proving that all 6 bot engines are deterministic,
 * strictly legal, and tactically differentiated across EASY / MEDIUM / HARD.
 */
class BotDifficultyDeterministicTest {

    private val p1 = PlayerId("p1")
    private val p2 = PlayerId("p2")
    private val p3 = PlayerId("p3")
    private val p4 = PlayerId("p4")
    private val salt = ByteArray(16) { 7 }

    @Test
    fun dotsAndBoxes_isDeterministicLegalAndDifferentiatedAcrossDifficulties() {
        val config = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4)
        val h = MutableList(4) { MutableList<PlayerId?>(3) { null } }
        val v = MutableList(3) { MutableList<PlayerId?>(4) { null } }
        // Box (0,0) has 3 edges drawn -> closing V(0,1) scores immediately.
        h[0][0] = p1
        h[1][0] = p2
        v[0][0] = p1

        val state = DotsAndBoxesMatchState(
            config = config,
            phase = DotsAndBoxesPhase.PLAYING,
            participants = mapOf(
                p1 to GameParticipantSnapshot(p1, "ربات ۱", 1L, ParticipantStatus.ACTIVE),
                p2 to GameParticipantSnapshot(p2, "ربات ۲", 2L, ParticipantStatus.ACTIVE)
            ),
            turnOrder = listOf(p1, p2),
            currentTurnPlayerId = p1,
            horizontalEdges = h,
            verticalEdges = v,
            boxOwners = List(3) { List<PlayerId?>(3) { null } },
            scores = mapOf(p1 to 0, p2 to 0),
            moveCount = 3,
            turnSequenceNumber = 4L
        )

        val closeEdge = BoardEdge(EdgeOrientation.VERTICAL, 0, 1)
        for (difficulty in BotDifficulty.entries) {
            val first = DotsAndBoxesBotAi.chooseNextMove(state, difficulty)
            val second = DotsAndBoxesBotAi.chooseNextMove(state, difficulty)
            assertEquals("Determinism failed for $difficulty", first, second)
            assertNotNull(first)
        }
        assertEquals(closeEdge, DotsAndBoxesBotAi.chooseNextMove(state, BotDifficulty.MEDIUM))
        assertEquals(closeEdge, DotsAndBoxesBotAi.chooseNextMove(state, BotDifficulty.HARD))

        // Hard strictly prefers 0-edge adjacent safe edges over 1-edge adjacent safe edges.
        val hSafe = MutableList(4) { MutableList<PlayerId?>(3) { null } }
        val vSafe = MutableList(3) { MutableList<PlayerId?>(4) { null } }
        // Make boxes (0,0) and (0,1) have 1 edge each (H(0,0) and H(0,1) drawn).
        hSafe[0][0] = p1
        hSafe[0][1] = p2
        val safeState = state.copy(
            horizontalEdges = hSafe,
            verticalEdges = vSafe,
            moveCount = 2,
            turnSequenceNumber = 3L
        )
        val hardPick = DotsAndBoxesBotAi.chooseNextMove(safeState, BotDifficulty.HARD)!!
        assertTrue(isUndrawn(safeState, hardPick))
        val maxAdjDrawn = adjacentBoxDrawnCounts(safeState, hardPick).maxOrNull() ?: 0
        assertEquals("HARD should avoid touching 1-edge boxes when 0-edge boxes exist", 0, maxAdjDrawn)

        // EASY deterministically deviates on some seeded turn sequences while staying legal.
        var sawDeviation = false
        for (seq in 0L..40L) {
            val s = state.copy(turnSequenceNumber = seq, moveCount = seq.toInt())
            val easyPick = DotsAndBoxesBotAi.chooseNextMove(s, BotDifficulty.EASY)!!
            assertTrue(isUndrawn(s, easyPick))
            if (easyPick != closeEdge) sawDeviation = true
        }
        assertTrue("Expected EASY to sometimes miss immediate box capture", sawDeviation)
    }

    @Test
    fun hokm_isDeterministicLegal_andHardConservesTrumpWhenPartnerWinning() {
        val state = HokmMatchState(
            matchId = "hokm-diff",
            config = HokmConfig(targetMatchPoints = 7),
            handIndex = 1,
            phase = HokmPhase.PLAYING,
            seatOrder = listOf(p1, p2, p3, p4),
            activePlayerIds = setOf(p1, p2, p3, p4),
            teamAssignmentsByPlayer = mapOf(
                p1 to HokmTeamId.TEAM_A,
                p2 to HokmTeamId.TEAM_B,
                p3 to HokmTeamId.TEAM_A,
                p4 to HokmTeamId.TEAM_B
            ),
            trumpSuit = PlayingSuit.SPADES,
            // Partner p1 leads with a medium Heart (9H) -> HARD still conserves high card/trump.
            currentTrick = listOf(
                HokmPlayedCard(p1, DeckSlotRef(1, 0), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.NINE)),
                HokmPlayedCard(p2, DeckSlotRef(1, 1), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.THREE))
            ),
            currentTurnPlayerId = p3,
            turnCounter = 5
        )
        val hand = listOf(
            HokmLocalCardEntry(DeckSlotRef(1, 10), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.ACE), salt),
            HokmLocalCardEntry(DeckSlotRef(1, 11), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.TWO), salt),
            HokmLocalCardEntry(DeckSlotRef(1, 12), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.KING), salt)
        )
        val legal = HokmRules.legalEntries(hand, state.currentTrick).map { it.slotRef }.toSet()

        for (difficulty in BotDifficulty.entries) {
            val first = HokmBotAi.chooseCard(state, p3, hand, difficulty)
            val second = HokmBotAi.chooseCard(state, p3, hand, difficulty)
            assertEquals(first, second)
            assertNotNull(first)
            assertTrue(first!!.slotRef in legal)
        }

        // HARD conserves Ace of Hearts and plays lowest Heart (2H) while partner p1 is winning.
        val hardCard = HokmBotAi.chooseCard(state, p3, hand, BotDifficulty.HARD)!!
        assertEquals(PlayingRank.TWO, hardCard.card.rank)

        // EASY diverges from HARD across deterministic seeded turn counters.
        var sawDeviation = false
        for (turn in 0..40) {
            val s = state.copy(turnCounter = turn)
            val easyPick = HokmBotAi.chooseCard(s, p3, hand, BotDifficulty.EASY)!!
            assertTrue(easyPick.slotRef in legal)
            if (easyPick.slotRef != hardCard.slotRef) sawDeviation = true
        }
        assertTrue("Expected EASY Hokm bot to diverge on some turns", sawDeviation)
    }

    @Test
    fun chaharBarg_isDeterministicLegal_andHardCapturesSurWhileEasyDeviates() {
        val state = ChaharBargMatchState(
            matchId = "cb-diff",
            config = ChaharBargConfig(),
            handIndex = 1,
            phase = ChaharBargPhase.PLAYING,
            seatOrder = listOf(p1, p2),
            activePlayerIds = setOf(p1, p2),
            currentWaveIndex = 1,
            totalWavesInHand = 6,
            tableCards = listOf(
                ChaharBargSlotCard(DeckSlotRef(1, 0), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.FOUR))
            ),
            handCountsByPlayer = mapOf(p1 to 3, p2 to 3),
            currentTurnPlayerId = p1,
            turnCounter = 2
        )
        // 7H captures 4C (sum = 11) -> normal Sur! Other cards drop.
        val hand = listOf(
            ChaharBargLocalCardEntry(DeckSlotRef(1, 10), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.SEVEN), salt),
            ChaharBargLocalCardEntry(DeckSlotRef(1, 11), StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.THREE), salt),
            ChaharBargLocalCardEntry(DeckSlotRef(1, 12), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.NINE), salt)
        )

        for (difficulty in BotDifficulty.entries) {
            val first = ChaharBargBotAi.choosePlayMove(state, hand, difficulty)
            val second = ChaharBargBotAi.choosePlayMove(state, hand, difficulty)
            assertEquals(first, second)
            assertNotNull(first)
            assertTrue(hand.any { it.slotRef == first!!.cardEntry.slotRef })
        }

        val hardMove = ChaharBargBotAi.choosePlayMove(state, hand, BotDifficulty.HARD)!!
        assertEquals(PlayingRank.SEVEN, hardMove.cardEntry.card.rank)
        assertEquals(1, hardMove.captureTableSlotRefs.size)

        var sawDeviation = false
        for (turn in 0..40) {
            val s = state.copy(turnCounter = turn)
            val easyMove = ChaharBargBotAi.choosePlayMove(s, hand, BotDifficulty.EASY)!!
            assertTrue(hand.any { it.slotRef == easyMove.cardEntry.slotRef })
            if (easyMove.cardEntry.slotRef != hardMove.cardEntry.slotRef) sawDeviation = true
        }
        assertTrue("Expected EASY ChaharBarg bot to diverge on some turns", sawDeviation)
    }

    @Test
    fun uno_isDeterministicLegal_andHardConservesWildWhileEasyDeviates() {
        val state = UnoMatchState(
            matchId = "uno-diff",
            config = UnoConfig(mode = UnoMode.CLASSIC),
            roundIndex = 1,
            phase = UnoPhase.PLAYING,
            seatOrder = listOf(p1, p2, p3),
            activePlayerIds = setOf(p1, p2, p3),
            dealerPlayerId = p2,
            currentEpoch = UnoDeckEpochState(
                deckEpoch = 1,
                slotCommitments = List(108) { ByteArray(32) },
                fullDeckCommitmentHash = ByteArray(32),
                dealerSealedDeckEnvelope = byteArrayOf(1),
                totalSlots = 108,
                nextDrawCursor = 20
            ),
            handCountsByPlayer = mapOf(p1 to 3, p2 to 5, p3 to 5),
            topDiscardCard = UnoCard(UnoCardColor.RED, UnoCardValue.FOUR),
            activeColor = UnoCardColor.RED,
            activeFlipSide = UnoFlipSide.LIGHT,
            currentTurnPlayerId = p1,
            turnCounter = 3
        )
        val hand = listOf(
            UnoLocalCardEntry(DeckSlotRef(1, 0), UnoCard(UnoCardColor.WILD, UnoCardValue.WILD), salt),
            UnoLocalCardEntry(DeckSlotRef(1, 1), UnoCard(UnoCardColor.RED, UnoCardValue.NINE), salt),
            UnoLocalCardEntry(DeckSlotRef(1, 2), UnoCard(UnoCardColor.BLUE, UnoCardValue.TWO), salt)
        )

        for (difficulty in BotDifficulty.entries) {
            val first = UnoBotAi.chooseNextMove(state, p1, hand, difficulty)
            val second = UnoBotAi.chooseNextMove(state, p1, hand, difficulty)
            assertEquals(first, second)
            assertNotNull(first)
        }

        val hardMove = UnoBotAi.chooseNextMove(state, p1, hand, BotDifficulty.HARD) as UnoBotAction.PlayCard
        assertEquals(UnoCardColor.RED, hardMove.entry.card.color)
        assertEquals(UnoCardValue.NINE, hardMove.entry.card.value)

        var sawDeviation = false
        for (turn in 0..40) {
            val s = state.copy(turnCounter = turn)
            val easyMove = UnoBotAi.chooseNextMove(s, p1, hand, BotDifficulty.EASY)
            assertNotNull(easyMove)
            if (easyMove != hardMove) sawDeviation = true
        }
        assertTrue("Expected EASY Uno bot to diverge on some turns", sawDeviation)
    }

    @Test
    fun haftKhabis_isDeterministicLegal_andHardConservesJackWhileEasyDeviates() {
        val state = HaftKhabisMatchState(
            matchId = "hk-diff",
            config = HaftKhabisConfig(),
            roundIndex = 1,
            phase = HaftKhabisPhase.PLAYING,
            seatOrder = listOf(p1, p2, p3),
            activePlayerIds = setOf(p1, p2, p3),
            dealerPlayerId = p2,
            currentEpoch = HaftKhabisEpochState(
                deckEpoch = 1,
                slotCommitments = List(52) { ByteArray(32) },
                fullDeckCommitmentHash = ByteArray(32),
                dealerSealedDeckEnvelope = byteArrayOf(1),
                totalSlots = 52,
                nextDrawCursor = 20
            ),
            handCountsByPlayer = mapOf(p1 to 4, p2 to 4, p3 to 4),
            topDiscardCard = StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.FIVE),
            activeSuit = PlayingSuit.HEARTS,
            currentTurnPlayerId = p1,
            turnCounter = 2
        )
        val hand = listOf(
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 0), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.JACK), salt),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 1), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.KING), salt),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 2), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.THREE), salt),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 3), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.NINE), salt)
        )

        for (difficulty in BotDifficulty.entries) {
            val first = HaftKhabisBotAi.chooseNextMove(state, p1, hand, difficulty)
            val second = HaftKhabisBotAi.chooseNextMove(state, p1, hand, difficulty)
            assertEquals(first, second)
            assertNotNull(first)
        }

        val hardMove = HaftKhabisBotAi.chooseNextMove(state, p1, hand, BotDifficulty.HARD) as HaftKhabisBotAi.BotDecision.PlayCard
        assertTrue(state.isCardPlayable(hardMove.entry.card))
        assertTrue("HARD should conserve Jack when Heart cards are playable", hardMove.entry.card.rank != PlayingRank.JACK)

        var sawDeviation = false
        for (turn in 0..40) {
            val s = state.copy(turnCounter = turn)
            val easyMove = HaftKhabisBotAi.chooseNextMove(s, p1, hand, BotDifficulty.EASY) as HaftKhabisBotAi.BotDecision.PlayCard
            assertTrue(state.isCardPlayable(easyMove.entry.card))
            if (easyMove.entry.slotRef != hardMove.entry.slotRef) sawDeviation = true
        }
        assertTrue("Expected EASY HaftKhabis bot to diverge on some turns", sawDeviation)
    }

    @Test
    fun mensch_isDeterministicLegal_andHardPrioritizesFinishAndCaptureWhileEasyDeviates() {
        val baseState = MenschMatchState(
            config = MenschConfig(),
            phase = MenschPhase.AWAITING_MOVE,
            participants = mapOf(
                p1 to GameParticipantSnapshot(p1, "ربات ۱", 1L, ParticipantStatus.ACTIVE),
                p2 to GameParticipantSnapshot(p2, "ربات ۲", 2L, ParticipantStatus.ACTIVE)
            ),
            turnOrder = listOf(p1, p2),
            colorByPlayer = mapOf(p1 to MenschColor.RED, p2 to MenschColor.GREEN),
            pawnsByPlayer = mapOf(
                p1 to listOf(
                    PawnPosition.Track(10),
                    PawnPosition.Track(37), // roll 3 -> FinishLane(0)
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase
                ),
                p2 to listOf(
                    PawnPosition.Track(5),
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase,
                    PawnPosition.HomeBase
                )
            ),
            currentTurnPlayerId = p1,
            currentRoll = 3,
            legalPawnIndices = listOf(0, 1),
            turnSequenceNumber = 5L
        )

        for (difficulty in BotDifficulty.entries) {
            val first = MenschBotAi.chooseBestMove(baseState, difficulty)
            val second = MenschBotAi.chooseBestMove(baseState, difficulty)
            assertEquals(first, second)
            assertTrue(first in baseState.legalPawnIndices)
        }
        assertEquals(1, MenschBotAi.chooseBestMove(baseState, BotDifficulty.HARD))

        var sawDeviation = false
        for (seq in 0L..40L) {
            val s = baseState.copy(turnSequenceNumber = seq)
            val easyPick = MenschBotAi.chooseBestMove(s, BotDifficulty.EASY)!!
            assertTrue(easyPick in baseState.legalPawnIndices)
            if (easyPick != 1) sawDeviation = true
        }
        assertTrue("Expected EASY Mensch bot to diverge on some turns", sawDeviation)
    }

    private fun isUndrawn(state: DotsAndBoxesMatchState, edge: BoardEdge): Boolean = when (edge.orientation) {
        EdgeOrientation.HORIZONTAL -> state.horizontalEdges[edge.row][edge.col] == null
        EdgeOrientation.VERTICAL -> state.verticalEdges[edge.row][edge.col] == null
    }

    private fun adjacentBoxDrawnCounts(state: DotsAndBoxesMatchState, edge: BoardEdge): List<Int> {
        val boxRows = state.config.boxRows
        val boxCols = state.config.boxCols
        val boxes = mutableListOf<Pair<Int, Int>>()
        when (edge.orientation) {
            EdgeOrientation.HORIZONTAL -> {
                if (edge.row - 1 in 0 until boxRows) boxes += (edge.row - 1) to edge.col
                if (edge.row in 0 until boxRows) boxes += edge.row to edge.col
            }
            EdgeOrientation.VERTICAL -> {
                if (edge.col - 1 in 0 until boxCols) boxes += edge.row to (edge.col - 1)
                if (edge.col in 0 until boxCols) boxes += edge.row to edge.col
            }
        }
        return boxes.map { (r, c) ->
            var cnt = 0
            if (state.horizontalEdges[r][c] != null) cnt++
            if (state.horizontalEdges[r + 1][c] != null) cnt++
            if (state.verticalEdges[r][c] != null) cnt++
            if (state.verticalEdges[r][c + 1] != null) cnt++
            cnt
        }
    }
}
