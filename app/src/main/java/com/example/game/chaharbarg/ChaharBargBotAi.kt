package com.example.game.chaharbarg

import com.example.domain.model.BotDifficulty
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

    fun chooseRoubazSlot(
        handEntries: List<ChaharBargLocalCardEntry>,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): ChaharBargLocalCardEntry? {
        if (handEntries.isEmpty()) return null
        if (difficulty == BotDifficulty.EASY && handEntries.size >= 2) {
            val seed = handEntries.fold(37) { acc, e -> acc * 31 + e.card.toCode().hashCode() }
            if (deterministicBucket(seed) < 45) {
                val ordered = handEntries.sortedBy { roubazRevealCost(it.card) }
                return ordered[1 + (deterministicHash(seed + 11) % (ordered.size - 1))]
            }
        }
        return handEntries.minByOrNull { entry ->
            roubazRevealCost(entry.card)
        }
    }

    fun choosePlayMove(
        matchState: ChaharBargMatchState,
        handEntries: List<ChaharBargLocalCardEntry>,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): ChaharBargBotPlayDecision? {
        if (handEntries.isEmpty()) return null

        val myPlayerId = matchState.currentTurnPlayerId ?: return null
        val myScorerKey = matchState.scorerKeyFor(myPlayerId)
        val myClubCount = matchState.capturedCardsByScorer[myScorerKey]
            .orEmpty()
            .count { it.suit == PlayingSuit.CLUBS }
        val oppClubCount = matchState.capturedCardsByScorer
            .filterKeys { it != myScorerKey }
            .values
            .maxOfOrNull { cards -> cards.count { it.suit == PlayingSuit.CLUBS } } ?: 0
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

        val candidates = ArrayList<Pair<ChaharBargBotPlayDecision, Int>>()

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
                        oppClubCount = oppClubCount,
                        opponentHasSur = opponentHasSur,
                        config = matchState.config,
                        isLastWave = isLastWave,
                        isLastCardOfWave = isLastCardOfWave,
                        difficulty = difficulty
                    )
                    candidates += ChaharBargBotPlayDecision(
                        cardEntry = entry,
                        captureTableSlotRefs = subset
                    ) to score
                }
            } else if (matchState.canDropCard(entry.card)) {
                val score = scoreDropOption(
                    droppedCard = entry.card,
                    tableCards = matchState.tableCards.map { it.card },
                    myClubCount = myClubCount,
                    oppClubCount = oppClubCount,
                    opponentExposedRanks = opponentExposedRanks,
                    difficulty = difficulty
                )
                candidates += ChaharBargBotPlayDecision(
                    cardEntry = entry,
                    captureTableSlotRefs = emptyList()
                ) to score
            }
        }

        if (candidates.isNotEmpty()) {
            if (difficulty == BotDifficulty.EASY && candidates.size >= 2) {
                val seed = matchState.handIndex * 73856093 xor
                    (matchState.currentWaveIndex * 19349663) xor
                    (matchState.turnCounter * 83492791) xor
                    (myPlayerId.value.hashCode() * 297121507) xor
                    (handEntries.size * 49979687)
                if (deterministicBucket(seed) < 45) {
                    val ordered = candidates.sortedBy { it.second }
                    val pickIdx = deterministicHash(seed + 19) % (ordered.size - 1)
                    return ordered[pickIdx].first
                }
            } else if (difficulty == BotDifficulty.MEDIUM && matchState.turnCounter > 0 && candidates.size >= 2) {
                val seed = matchState.handIndex * 73856093 xor
                    (matchState.currentWaveIndex * 19349663) xor
                    (matchState.turnCounter * 83492791) xor
                    (myPlayerId.value.hashCode() * 297121507) xor
                    (handEntries.size * 49979687)
                if (deterministicBucket(seed) < 18) {
                    val ordered = candidates.sortedBy { it.second }
                    val pickIdx = deterministicHash(seed + 31) % (ordered.size - 1)
                    return ordered[pickIdx].first
                }
            }
            return candidates.maxByOrNull { it.second }?.first
        }

        // پشتیبان ایمن برای حالتی که هیچ جمع قانونی نباشد (همیشه حداقل یک برگ را می‌توان انداخت یا انتخاب اول)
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
        oppClubCount: Int,
        opponentHasSur: Boolean,
        config: ChaharBargConfig,
        isLastWave: Boolean,
        isLastCardOfWave: Boolean,
        difficulty: BotDifficulty
    ): Int {
        val isHard = difficulty == BotDifficulty.HARD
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
                    score += if (isHard) 60_000 else 50_000
                    if (config.cancelOpponentSurOnSur && opponentHasSur) score += if (isHard) 12_000 else 8_000
                }
            } else {
                score += if (isHard) 32_000 else 25_000
                if (config.cancelOpponentSurOnSur && opponentHasSur) score += if (isHard) 12_000 else 8_000
            }
        }

        val clubsRaceStillLive = myClubCount < 7 && oppClubCount < 7
        // ارزش کارت‌های جمع‌شده + خود کارت بازی‌شده
        for (card in allWon) {
            if (card.rank == PlayingRank.TEN && card.suit == PlayingSuit.DIAMONDS) score += if (isHard) 4_800 else 3_200
            if (card.rank == PlayingRank.TWO && card.suit == PlayingSuit.CLUBS) score += if (isHard) 3_400 else 2_200
            if (card.rank == PlayingRank.ACE) score += if (isHard) 1_400 else 950
            if (card.rank == PlayingRank.JACK) score += if (isHard) 1_300 else 900
            if (card.suit == PlayingSuit.CLUBS) {
                score += when {
                    isHard && clubsRaceStillLive && oppClubCount >= 5 -> 1_850
                    isHard && clubsRaceStillLive -> 1_400
                    isHard -> 40 // رقابت ۷ گشنیز تمام شده است
                    myClubCount < 7 -> 900
                    else -> 120
                }
            }
        }

        // پاداش جزئی به جمع‌های چندکارتی (پیشروی سریع‌تر در تعداد برگ و گشنیز)
        score += capturedCards.size * if (isHard) 130 else 75

        // اگر با سرباز فقط کارت‌های بی‌ارزش تک‌تایی جمع می‌شود، کمی میل به نگهداشتن سرباز داشته باش
        if (playedCard.rank == PlayingRank.JACK) {
            val capturedHighValue = capturedCards.any {
                (it.suit == PlayingSuit.CLUBS && (!isHard || clubsRaceStillLive)) ||
                    it.rank == PlayingRank.ACE ||
                    it.rank == PlayingRank.JACK ||
                    (it.rank == PlayingRank.TEN && it.suit == PlayingSuit.DIAMONDS)
            }
            if (!capturedHighValue && capturedCards.size <= 1) {
                score -= if (isHard) 1_750 else 700
            }
        }

        return score
    }

    private fun scoreDropOption(
        droppedCard: StandardPlayingCard,
        tableCards: List<StandardPlayingCard>,
        myClubCount: Int,
        oppClubCount: Int,
        opponentExposedRanks: Set<PlayingRank>,
        difficulty: BotDifficulty
    ): Int {
        val isHard = difficulty == BotDifficulty.HARD
        val clubsRaceStillLive = myClubCount < 7 && oppClubCount < 7
        var score = 0
        if (droppedCard.rank == PlayingRank.TEN && droppedCard.suit == PlayingSuit.DIAMONDS) score -= if (isHard) 8_500 else 6_000
        if (droppedCard.rank == PlayingRank.TWO && droppedCard.suit == PlayingSuit.CLUBS) score -= if (isHard) 6_000 else 4_000
        if (droppedCard.rank == PlayingRank.JACK) score -= if (isHard) 3_800 else 2_600
        if (droppedCard.rank == PlayingRank.ACE) score -= if (isHard) 2_800 else 1_900
        if (droppedCard.suit == PlayingSuit.CLUBS) {
            score -= when {
                isHard && clubsRaceStillLive && oppClubCount >= 5 -> 1_800
                isHard && clubsRaceStillLive -> 1_400
                isHard -> 40
                myClubCount < 7 -> 900
                else -> 180
            }
        }

        // پرهیز از انداختن کارت عددی <= ۱۰ روی زمین خالی که سور آسان می‌دهد
        if (tableCards.isEmpty() && droppedCard.rank.numericOrder in 1..10) {
            score -= if (isHard) 3_200 else 1_800
        }

        // اگر مجموع جدید زمین به ≤ ۱۱ برسد ریسک سور حریف در نوبت بعد بالا می‌رود
        val numericAfter = tableCards.filter { it.rank.numericOrder in 1..10 }.sumOf { it.rank.numericOrder } +
            (if (droppedCard.rank.numericOrder in 1..10) droppedCard.rank.numericOrder else 0)
        if (droppedCard.rank.numericOrder in 1..10 && numericAfter in 1..10) {
            score -= if (isHard) 1_400 else 450
        }

        // در حالت حرفه‌ای: اگر با انداختن این برگ مجموع زمین دقیقاً به ۱۱ یا ≤ ۱۱ می‌رسد و یک کارت شاه/بی‌بی هم نیست، جریمه بیشتری بده
        if (isHard && tableCards.size == 1 && droppedCard.rank.numericOrder in 1..10) {
            val tableRank = tableCards.first().rank
            if (tableRank.numericOrder in 1..10 && tableRank.numericOrder + droppedCard.rank.numericOrder <= 10) {
                score -= 1_100
            }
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
            score -= if (isHard) 1_800 else 750
        }

        return score
    }

    private fun deterministicBucket(seed: Int): Int = deterministicHash(seed) % 100

    private fun deterministicHash(seed: Int): Int {
        var h = seed * -1640531527
        h = h xor (h ushr 16)
        h *= 0x7feb352d
        h = h xor (h ushr 15)
        return h and 0x7FFFFFFF
    }
}
