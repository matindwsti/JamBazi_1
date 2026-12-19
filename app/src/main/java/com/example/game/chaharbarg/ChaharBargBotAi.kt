package com.example.game.chaharbarg

import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard

/**
 * تصمیم انتخاب‌شده توسط هوش مصنوعی چهاربرگ / پاسور برای نوبت فعلی ربات.
 */
data class ChaharBargBotPlayDecision(
    val cardEntry: ChaharBargLocalCardEntry,
    val captureTableSlotRefs: List<DeckSlotRef>
)

/**
 * موتور تصمیم‌گیری هوشمند و قطعی ربات چهاربرگ / پاسور.
 *
 * اولویت‌بندی حرکت‌ها:
 * ۱. سور سرباز (+۱۰) و سور عادی (+۵، به‌ویژه در صورت فعال بودن حذف سور حریف)
 * ۲. کارت‌های پرارزش ۱۰ خشت (+۳)، ۲ خاج (+۲)، آس‌ها (+۱)، سربازها (+۱) و کسب حداقل ۷ خاج (+۷)
 * ۳. نگهداری سرباز در صورت نبود صید ارزشمند و پرهیز از انداختن کارت امتیازی یا ایجاد موقعیت سور آسان برای حریف
 */
object ChaharBargBotAi {

    fun chooseRoubazSlot(handEntries: List<ChaharBargLocalCardEntry>): ChaharBargLocalCardEntry? {
        if (handEntries.isEmpty()) return null
        return handEntries.minByOrNull { entry ->
            roubazRevealCost(entry.card)
        }
    }

    fun choosePlayMove(
        matchState: ChaharBargMatchState,
        handEntries: List<ChaharBargLocalCardEntry>
    ): ChaharBargBotPlayDecision? {
        if (handEntries.isEmpty()) return null

        val myPlayerId = matchState.currentTurnPlayerId ?: return null
        val myScorerKey = matchState.scorerKeyFor(myPlayerId)
        val myClubCount = matchState.capturedCardsByScorer[myScorerKey]
            .orEmpty()
            .count { it.suit == PlayingSuit.CLUBS }
        val opponentHasSur = matchState.normalSurCountsByScorer.any { (k, c) -> k != myScorerKey && c > 0 }
        val tableByRef = matchState.tableCards.associateBy { it.slotRef }
        val isLastWave = matchState.totalWavesInHand > 0 && matchState.currentWaveIndex >= matchState.totalWavesInHand
        val isLastCardOfWave = handEntries.size <= 1 && matchState.handCountsByPlayer.all { (pid, c) ->
            pid == myPlayerId || c == 0
        }
        val opponentExposedRanks = matchState.roubazExposedCardsByPlayer
            .filterKeys { matchState.scorerKeyFor(it) != myScorerKey }
            .values
            .map { it.card.rank }
            .toSet()

        var bestDecision: ChaharBargBotPlayDecision? = null
        var bestScore = Int.MIN_VALUE

        for (entry in handEntries) {
            val captureSubsets = matchState.legalCaptureOptionsFor(entry.card)
            if (captureSubsets.isNotEmpty()) {
                for (subset in captureSubsets) {
                    val capturedCards = subset.mapNotNull { tableByRef[it]?.card }
                    val score = scoreCaptureOption(
                        playedCard = entry.card,
                        capturedCards = capturedCards,
                        remainingTableAfter = matchState.tableCards.size - subset.size,
                        myClubCount = myClubCount,
                        opponentHasSur = opponentHasSur,
                        config = matchState.config,
                        isLastWave = isLastWave,
                        isLastCardOfWave = isLastCardOfWave
                    )
                    if (score > bestScore) {
                        bestScore = score
                        bestDecision = ChaharBargBotPlayDecision(
                            cardEntry = entry,
                            captureTableSlotRefs = subset
                        )
                    }
                }
            } else if (matchState.canDropCard(entry.card)) {
                val score = scoreDropOption(
                    droppedCard = entry.card,
                    tableCards = matchState.tableCards.map { it.card },
                    myClubCount = myClubCount,
                    opponentExposedRanks = opponentExposedRanks
                )
                if (score > bestScore) {
                    bestScore = score
                    bestDecision = ChaharBargBotPlayDecision(
                        cardEntry = entry,
                        captureTableSlotRefs = emptyList()
                    )
                }
            }
        }

        // پشتیبان ایمن برای حالتی که هیچ جمع قانونی نباشد (همیشه حداقل یک برگ را می‌توان انداخت یا انتخاب اول)
        if (bestDecision != null) return bestDecision
        val fallback = handEntries.first()
        val firstCapture = matchState.legalCaptureOptionsFor(fallback.card).firstOrNull().orEmpty()
        return ChaharBargBotPlayDecision(fallback, firstCapture)
    }

    private fun roubazRevealCost(card: StandardPlayingCard): Int {
        var cost = 0
        if (card.rank == PlayingRank.TEN && card.suit == PlayingSuit.DIAMONDS) cost += 120
        if (card.rank == PlayingRank.TWO && card.suit == PlayingSuit.CLUBS) cost += 90
        if (card.rank == PlayingRank.JACK) cost += 75
        if (card.rank == PlayingRank.ACE) cost += 50
        if (card.suit == PlayingSuit.CLUBS) cost += 35
        return cost
    }

    private fun scoreCaptureOption(
        playedCard: StandardPlayingCard,
        capturedCards: List<StandardPlayingCard>,
        remainingTableAfter: Int,
        myClubCount: Int,
        opponentHasSur: Boolean,
        config: ChaharBargConfig,
        isLastWave: Boolean,
        isLastCardOfWave: Boolean
    ): Int {
        val allWon = capturedCards + playedCard
        var score = 1_500

        // ارزیابی سور واقعی مطابق تنظیمات بازی
        val surAllowedTiming = (config.allowSurOnLastCardOfWave || !isLastCardOfWave) &&
            (config.allowSurOnFinalWave || !isLastWave)
        if (remainingTableAfter == 0 && capturedCards.isNotEmpty() && surAllowedTiming) {
            if (playedCard.rank == PlayingRank.JACK) {
                val singleJackHit = capturedCards.size == 1 && capturedCards.first().rank == PlayingRank.JACK
                val jackSurAllowed = config.allowJackSurTenPoints &&
                    (!config.requireSingleJackForJackSur || singleJackHit)
                if (jackSurAllowed) {
                    score += 50_000
                    if (config.cancelOpponentSurOnSur && opponentHasSur) score += 8_000
                }
            } else {
                score += 25_000
                if (config.cancelOpponentSurOnSur && opponentHasSur) score += 8_000
            }
        }

        // ارزش کارت‌های جمع‌شده + خود کارت بازی‌شده
        for (card in allWon) {
            if (card.rank == PlayingRank.TEN && card.suit == PlayingSuit.DIAMONDS) score += 3_200
            if (card.rank == PlayingRank.TWO && card.suit == PlayingSuit.CLUBS) score += 2_200
            if (card.rank == PlayingRank.ACE) score += 950
            if (card.rank == PlayingRank.JACK) score += 900
            if (card.suit == PlayingSuit.CLUBS) {
                score += if (myClubCount < 7) 900 else 120
            }
        }

        // پاداش جزئی به جمع‌های چندکارتی (پیشروی سریع‌تر در تعداد برگ و گشنیز)
        score += capturedCards.size * 75

        // اگر با سرباز فقط کارت‌های بی‌ارزش تک‌تایی جمع می‌شود، کمی میل به نگهداشتن سرباز داشته باش
        if (playedCard.rank == PlayingRank.JACK) {
            val capturedHighValue = capturedCards.any {
                it.suit == PlayingSuit.CLUBS ||
                    it.rank == PlayingRank.ACE ||
                    it.rank == PlayingRank.JACK ||
                    (it.rank == PlayingRank.TEN && it.suit == PlayingSuit.DIAMONDS)
            }
            if (!capturedHighValue && capturedCards.size <= 1) {
                score -= 700
            }
        }

        return score
    }

    private fun scoreDropOption(
        droppedCard: StandardPlayingCard,
        tableCards: List<StandardPlayingCard>,
        myClubCount: Int,
        opponentExposedRanks: Set<PlayingRank>
    ): Int {
        var score = 0
        if (droppedCard.rank == PlayingRank.TEN && droppedCard.suit == PlayingSuit.DIAMONDS) score -= 6_000
        if (droppedCard.rank == PlayingRank.TWO && droppedCard.suit == PlayingSuit.CLUBS) score -= 4_000
        if (droppedCard.rank == PlayingRank.JACK) score -= 2_600
        if (droppedCard.rank == PlayingRank.ACE) score -= 1_900
        if (droppedCard.suit == PlayingSuit.CLUBS) {
            score -= if (myClubCount < 7) 900 else 180
        }

        // پرهیز از انداختن کارت عددی <= ۱۰ روی زمین خالی که سور آسان می‌دهد
        if (tableCards.isEmpty() && droppedCard.rank.numericOrder in 1..10) {
            score -= 1_800
        }

        // اگر مجموع جدید زمین به ≤ ۱۱ برسد ریسک سور حریف در نوبت بعد بالا می‌رود
        val numericAfter = tableCards.filter { it.rank.numericOrder in 1..10 }.sumOf { it.rank.numericOrder } +
            (if (droppedCard.rank.numericOrder in 1..10) droppedCard.rank.numericOrder else 0)
        if (droppedCard.rank.numericOrder in 1..10 && numericAfter in 1..10) {
            score -= 450
        }

        // اگر کارت روباز حریف می‌تواند بلافاصله این کارت را جمع کند
        val matchingRank = when (droppedCard.rank) {
            PlayingRank.QUEEN -> PlayingRank.QUEEN
            PlayingRank.KING -> PlayingRank.KING
            PlayingRank.JACK -> null
            else -> PlayingRank.entries.firstOrNull {
                it.numericOrder in 1..10 && it.numericOrder + droppedCard.rank.numericOrder == 11
            }
        }
        if (matchingRank != null && matchingRank in opponentExposedRanks) {
            score -= 750
        }

        return score
    }
}
