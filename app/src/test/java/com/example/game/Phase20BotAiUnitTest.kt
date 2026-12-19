package com.example.game

import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.haftkhabis.HaftKhabisBotAi
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisEpochState
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisPhase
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
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase20BotAiUnitTest {

    private val pHuman = PlayerId("human-1")
    private val pBot = PlayerId("bot-ai-majid")
    private val pOther = PlayerId("bot-ai-mina")

    @Test
    fun botCatalog_providesSevenBots_andPreservesInitialThreeIds() {
        assertEquals(7, BotPlayerCatalog.catalog.size)
        assertEquals(
            listOf("bot-ai-majid", "bot-ai-mina", "bot-ai-amirali"),
            BotPlayerCatalog.catalog.take(3).map { it.playerId.value }
        )
        assertTrue(BotPlayerCatalog.catalog.all { BotPlayerCatalog.isBotPlayerId(it.playerId) })
    }

    @Test
    fun haftKhabisBotAi_respectsOpeningSuit_penaltyStacking_jackConservation_andTwoTarget() {
        val salt = ByteArray(16) { 1 }
        val hand = listOf(
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 0), StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.JACK), salt),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 1), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.NINE), salt),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 2), StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.THREE), salt),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 3), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.TWO), salt)
        )
        // ۱. انتخاب خال آغازین بیشترین خال غیرسرباز (دل)
        assertEquals(PlayingSuit.HEARTS, HaftKhabisBotAi.chooseOpeningSuit(hand))

        // ۲. ذخیره سرباز وقتی کارت عادی مجاز (۹ دل روی ۵ دل) در دست است
        val baseState = buildHkState(
            phase = HaftKhabisPhase.PLAYING,
            topCard = StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.FIVE),
            activeSuit = PlayingSuit.HEARTS,
            handCounts = mapOf(pHuman to 1, pBot to hand.size, pOther to 5)
        )
        val normalMove = HaftKhabisBotAi.chooseNextMove(baseState, pBot, hand)
        assertTrue(normalMove is HaftKhabisBotAi.BotDecision.PlayCard)
        val playedNormal = normalMove as HaftKhabisBotAi.BotDecision.PlayCard
        assertEquals(PlayingRank.NINE, playedNormal.entry.card.rank)

        // ۳. پاسخ به جریمه ۷ خبیث: وقتی ۷ دارد انباشت می‌کند، وقتی ندارد می‌پذیرد
        val sevenHand = listOf(
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 4), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.SEVEN), salt),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 5), StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.FOUR), salt)
        )
        val penaltyState = baseState.copy(
            topDiscardCard = StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.SEVEN),
            activeSuit = PlayingSuit.SPADES,
            pendingDrawCount = 2
        )
        val stackMove = HaftKhabisBotAi.chooseNextMove(penaltyState, pBot, sevenHand)
        assertTrue(stackMove is HaftKhabisBotAi.BotDecision.PlayCard)
        assertEquals(PlayingRank.SEVEN, (stackMove as HaftKhabisBotAi.BotDecision.PlayCard).entry.card.rank)

        val acceptMove = HaftKhabisBotAi.chooseNextMove(penaltyState, pBot, listOf(hand[1]))
        assertEquals(HaftKhabisBotAi.BotDecision.AcceptPendingPenalty, acceptMove)

        // ۴. وقتی فقط ۲ خبیث مجاز است، کم‌کارت‌ترین حریف را هدف می‌گیرد
        val twoOnlyHand = listOf(
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 3), StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.TWO), salt),
            HaftKhabisLocalCardEntry(DeckSlotRef(1, 6), StandardPlayingCard(PlayingSuit.DIAMONDS, PlayingRank.FOUR), salt)
        )
        val clubsState = baseState.copy(
            topDiscardCard = StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.FIVE),
            activeSuit = PlayingSuit.CLUBS
        )
        val twoMove = HaftKhabisBotAi.chooseNextMove(clubsState, pBot, twoOnlyHand) as HaftKhabisBotAi.BotDecision.PlayCard
        assertEquals(PlayingRank.TWO, twoMove.entry.card.rank)
        assertEquals(pHuman, twoMove.penaltyTargetPlayerId)
    }

    @Test
    fun unoBotAi_handlesClassicStackingCallUno_andAllVariantsCleanly() {
        val salt = ByteArray(16) { 2 }
        // ۱. انتخاب رنگ آغازین در OPENING_WILD_COLOR
        val openingState = buildUnoState(phase = UnoPhase.OPENING_WILD_COLOR, mode = UnoMode.PARTY_STACKING)
        val mixedHand = listOf(
            UnoLocalCardEntry(DeckSlotRef(1, 0), UnoCard(UnoCardColor.GREEN, UnoCardValue.THREE), salt),
            UnoLocalCardEntry(DeckSlotRef(1, 1), UnoCard(UnoCardColor.GREEN, UnoCardValue.FIVE), salt),
            UnoLocalCardEntry(DeckSlotRef(1, 2), UnoCard(UnoCardColor.RED, UnoCardValue.TWO), salt)
        )
        val openAction = UnoBotAi.chooseNextMove(openingState, pBot, mixedHand)
        assertEquals(UnoBotAction.ChooseOpeningWildColor(UnoCardColor.GREEN), openAction)

        // ۲. اعلام خودکار تک‌کارت وقتی ربات ۲ کارت دارد
        val twoCardState = buildUnoState(phase = UnoPhase.PLAYING, mode = UnoMode.PARTY_STACKING)
        val twoCards = listOf(
            UnoLocalCardEntry(DeckSlotRef(1, 0), UnoCard(UnoCardColor.RED, UnoCardValue.NINE), salt),
            UnoLocalCardEntry(DeckSlotRef(1, 1), UnoCard(UnoCardColor.BLUE, UnoCardValue.ONE), salt)
        )
        assertEquals(UnoBotAction.CallUno, UnoBotAi.chooseNextMove(twoCardState, pBot, twoCards))

        // پس از اعلام تک‌کارت، کارت رنگی مجاز را بازی می‌کند
        val afterUnoState = twoCardState.copy(unoCalledPlayers = setOf(pBot))
        val playTwo = UnoBotAi.chooseNextMove(afterUnoState, pBot, twoCards)
        assertTrue(playTwo is UnoBotAction.PlayCard)
        assertEquals(UnoCardColor.RED, (playTwo as UnoBotAction.PlayCard).entry.card.color)

        // ۳. No Mercy: اولویت تخلیه هم‌رنگ (DISCARD_ALL) و انباشت جریمه بزرگ‌تر (+4 روی +2)
        val noMercyHand = listOf(
            UnoLocalCardEntry(DeckSlotRef(1, 10), UnoCard(UnoCardColor.RED, UnoCardValue.DISCARD_ALL), salt),
            UnoLocalCardEntry(DeckSlotRef(1, 11), UnoCard(UnoCardColor.RED, UnoCardValue.SEVEN), salt),
            UnoLocalCardEntry(DeckSlotRef(1, 12), UnoCard(UnoCardColor.WILD, UnoCardValue.WILD_DRAW_SIX), salt)
        )
        val noMercyState = buildUnoState(phase = UnoPhase.PLAYING, mode = UnoMode.NO_MERCY)
        val discardAllAction = UnoBotAi.chooseNextMove(noMercyState, pBot, noMercyHand)
        assertTrue(discardAllAction is UnoBotAction.PlayDiscardAll)
        assertEquals(1, (discardAllAction as UnoBotAction.PlayDiscardAll).extraMatchingEntries.size)

        val noMercyPenaltyState = noMercyState.copy(
            topDiscardCard = UnoCard(UnoCardColor.RED, UnoCardValue.DRAW_TWO),
            pendingDrawCount = 2,
            pendingDrawCardValue = UnoCardValue.DRAW_TWO
        )
        val stackPenalty = UnoBotAi.chooseNextMove(noMercyPenaltyState, pBot, noMercyHand)
        assertTrue(stackPenalty is UnoBotAction.PlayCard)
        assertEquals(UnoCardValue.WILD_DRAW_SIX, (stackPenalty as UnoBotAction.PlayCard).entry.card.value)

        // ۴. Flip سمت تاریک: انتخاب رنگ معتبر سمت تاریک
        val flipDarkState = buildUnoState(
            phase = UnoPhase.PLAYING,
            mode = UnoMode.FLIP,
            flipSide = UnoFlipSide.DARK,
            topCard = UnoCard(UnoCardColor.TEAL, UnoCardValue.FIVE),
            activeColor = UnoCardColor.TEAL
        ).copy(unoCalledPlayers = setOf(pBot))
        val darkWildOnly = listOf(
            UnoLocalCardEntry(DeckSlotRef(1, 20), UnoCard(UnoCardColor.WILD, UnoCardValue.WILD), salt),
            UnoLocalCardEntry(DeckSlotRef(1, 21), UnoCard(UnoCardColor.PURPLE, UnoCardValue.TWO), salt)
        )
        val darkPlay = UnoBotAi.chooseNextMove(flipDarkState, pBot, darkWildOnly) as UnoBotAction.PlayCard
        assertEquals(UnoCardColor.PURPLE, darkPlay.chosenWildColor)
    }

    private fun buildHkState(
        phase: HaftKhabisPhase,
        topCard: StandardPlayingCard,
        activeSuit: PlayingSuit,
        handCounts: Map<PlayerId, Int>
    ): HaftKhabisMatchState = HaftKhabisMatchState(
        matchId = "hk-test",
        config = HaftKhabisConfig(),
        roundIndex = 1,
        phase = phase,
        seatOrder = listOf(pHuman, pBot, pOther),
        activePlayerIds = setOf(pHuman, pBot, pOther),
        dealerPlayerId = pHuman,
        currentEpoch = HaftKhabisEpochState(
            deckEpoch = 1,
            slotCommitments = List(52) { ByteArray(32) },
            fullDeckCommitmentHash = ByteArray(32),
            dealerSealedDeckEnvelope = byteArrayOf(1),
            totalSlots = 52,
            nextDrawCursor = 22
        ),
        handCountsByPlayer = handCounts,
        topDiscardCard = topCard,
        activeSuit = activeSuit,
        currentTurnPlayerId = pBot
    )

    private fun buildUnoState(
        phase: UnoPhase,
        mode: UnoMode,
        flipSide: UnoFlipSide = UnoFlipSide.LIGHT,
        topCard: UnoCard = UnoCard(UnoCardColor.RED, UnoCardValue.FOUR),
        activeColor: UnoCardColor = UnoCardColor.RED
    ): UnoMatchState = UnoMatchState(
        matchId = "uno-test",
        config = UnoConfig(mode = mode),
        roundIndex = 1,
        phase = phase,
        seatOrder = listOf(pHuman, pBot, pOther),
        activePlayerIds = setOf(pHuman, pBot, pOther),
        dealerPlayerId = pHuman,
        currentEpoch = UnoDeckEpochState(
            deckEpoch = 1,
            slotCommitments = List(112) { ByteArray(32) },
            fullDeckCommitmentHash = ByteArray(32),
            dealerSealedDeckEnvelope = byteArrayOf(1),
            totalSlots = 112,
            nextDrawCursor = 22
        ),
        handCountsByPlayer = mapOf(pHuman to 4, pBot to 3, pOther to 5),
        topDiscardCard = topCard,
        activeColor = activeColor,
        activeFlipSide = flipSide,
        currentTurnPlayerId = pBot
    )
}
