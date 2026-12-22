package com.example.game.hokm

import com.example.domain.model.BotDifficulty
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.governance.PlayerId

/**
 * هوش مصنوعی قطعی و آگاه به یار برای بازی «حکم» (۲، ۳ و ۴ نفره شراکتی).
 */
object HokmBotAi {

    /**
     * انتخاب بهینه خال حکم از روی ۵ کارت اول حاکم.
     */
    fun chooseTrumpSuit(
        initialHand: List<StandardPlayingCard>,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): PlayingSuit {
        if (initialHand.isEmpty()) return PlayingSuit.SPADES
        val bySuit = initialHand.groupBy { it.suit }
        val scoredSuits = mutableListOf<Pair<PlayingSuit, Double>>()

        var bestSuit = PlayingSuit.SPADES
        var bestScore = Double.NEGATIVE_INFINITY
        var bestTopStrength = -1

        for (suit in PlayingSuit.entries) {
            val cards = bySuit[suit].orEmpty()
            if (cards.isEmpty()) continue
            var score = cards.size * when (difficulty) {
                BotDifficulty.HARD -> 3.6
                else -> 3.0
            }
            if (cards.size >= 3) {
                val extraMult = if (difficulty == BotDifficulty.HARD) 4.5 else 3.5
                score += (cards.size - 2) * extraMult
            }
            for (card in cards) {
                score += when (difficulty) {
                    BotDifficulty.HARD -> when (card.rank) {
                        PlayingRank.ACE -> 6.5
                        PlayingRank.KING -> 4.5
                        PlayingRank.QUEEN -> 2.8
                        PlayingRank.JACK -> 1.8
                        PlayingRank.TEN -> 1.2
                        else -> 0.25 + HokmRules.rankStrength(card.rank) * 0.015
                    }
                    else -> when (card.rank) {
                        PlayingRank.ACE -> 5.0
                        PlayingRank.KING -> 3.5
                        PlayingRank.QUEEN -> 2.5
                        PlayingRank.JACK -> 1.5
                        PlayingRank.TEN -> 1.0
                        else -> 0.25 + HokmRules.rankStrength(card.rank) * 0.01
                    }
                }
            }
            if (difficulty == BotDifficulty.HARD && cards.size == 1 && cards.first().rank != PlayingRank.ACE) {
                score -= 2.0
            }
            scoredSuits += suit to score
            val topStrength = cards.maxOf { HokmRules.rankStrength(it.rank) }
            if (score > bestScore || (score == bestScore && topStrength > bestTopStrength)) {
                bestScore = score
                bestTopStrength = topStrength
                bestSuit = suit
            }
        }

        if (difficulty == BotDifficulty.EASY && scoredSuits.size >= 2) {
            val seed = initialHand.fold(17) { acc, c -> acc * 31 + c.toCode().hashCode() }
            if (deterministicBucket(seed) < 45) {
                val ordered = scoredSuits.sortedBy { it.second }
                return ordered[deterministicHash(seed + 7) % (ordered.size - 1)].first
            }
        }
        return bestSuit
    }

    /**
     * انتخاب هوشمند کارت بعدی صرفاً از میان کارت‌های مجاز (رعایت خال زمینه، آگاهی از یار در ۴ نفره، و ذخیره حکم‌ها).
     */
    fun chooseCard(
        matchState: HokmMatchState,
        botPlayerId: PlayerId,
        handEntries: List<HokmLocalCardEntry>,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): HokmLocalCardEntry? {
        val legal = HokmRules.legalEntries(handEntries, matchState.currentTrick)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val trumpSuit = matchState.trumpSuit ?: return legal.first()
        val trick = matchState.currentTrick

        if (difficulty == BotDifficulty.EASY) {
            val seed = turnSeed(matchState, botPlayerId, legal)
            if (deterministicBucket(seed) < 45) {
                val nonTrumps = legal.filter { it.card.suit != trumpSuit }.ifEmpty { legal }
                val ordered = nonTrumps.sortedBy { HokmRules.rankStrength(it.card.rank) }
                return ordered[deterministicHash(seed + 13) % ordered.size]
            }
        }

        if (trick.isEmpty()) {
            return chooseLeadCard(legal = legal, trumpSuit = trumpSuit, difficulty = difficulty)
        }

        val leadSuit = trick.first().card.suit
        val currentBestPlay = HokmRules.resolveTrickWinner(trick, trumpSuit)
        val remainingActorsAfterMe = (matchState.seatOrder.size - trick.size - 1).coerceAtLeast(0)

        // آگاهی از یار در بازی ۴ نفره شراکتی
        val partnerWinning = matchState.isTeamMode &&
            matchState.scorerKeyFor(currentBestPlay.playerId) == matchState.scorerKeyFor(botPlayerId)
        val partnerCardStrong = currentBestPlay.card.suit == trumpSuit ||
            currentBestPlay.card.rank == PlayingRank.ACE ||
            currentBestPlay.card.rank == PlayingRank.KING ||
            (difficulty == BotDifficulty.HARD && currentBestPlay.card.rank == PlayingRank.QUEEN)

        if (partnerWinning && (remainingActorsAfterMe == 0 || partnerCardStrong || difficulty == BotDifficulty.HARD)) {
            return lowestDiscardCard(legal = legal, trumpSuit = trumpSuit, difficulty = difficulty)
        }

        // کارت‌هایی که می‌توانند کارت برنده فعلی روی میز را بزنند
        val winningOptions = legal.filter { entry ->
            HokmRules.cardBeats(
                candidate = entry.card,
                currentBest = currentBestPlay.card,
                leadSuit = leadSuit,
                trumpSuit = trumpSuit
            )
        }

        if (winningOptions.isNotEmpty()) {
            val followingLead = legal.first().card.suit == leadSuit
            return if (followingLead) {
                // در حالت حرفه‌ای وقتی آخرین نفر هستیم دقیقاً کمترین کارت برنده را می‌زنیم
                winningOptions.minByOrNull { HokmRules.rankStrength(it.card.rank) }
            } else {
                // بریدن خال حریف با ضعیف‌ترین حکم برنده
                winningOptions
                    .filter { it.card.suit == trumpSuit }
                    .minByOrNull { HokmRules.rankStrength(it.card.rank) }
                    ?: winningOptions.minByOrNull { HokmRules.rankStrength(it.card.rank) }
            }
        }

        // ناتوان از بردن دست: رد کردن ضعیف‌ترین کارت غیرحکم
        return lowestDiscardCard(legal = legal, trumpSuit = trumpSuit, difficulty = difficulty)
    }

    private fun chooseLeadCard(
        legal: List<HokmLocalCardEntry>,
        trumpSuit: PlayingSuit,
        difficulty: BotDifficulty
    ): HokmLocalCardEntry {
        val nonTrumpAces = legal.filter { it.card.suit != trumpSuit && it.card.rank == PlayingRank.ACE }
        if (nonTrumpAces.isNotEmpty()) {
            val countsBySuit = legal.groupingBy { it.card.suit }.eachCount()
            return nonTrumpAces.minByOrNull { countsBySuit[it.card.suit] ?: 0 } ?: nonTrumpAces.first()
        }

        val trumpCards = legal.filter { it.card.suit == trumpSuit }
        val trumpLeadThreshold = if (difficulty == BotDifficulty.HARD) 3 else 4
        if (trumpCards.size >= trumpLeadThreshold &&
            trumpCards.any { it.card.rank == PlayingRank.ACE || it.card.rank == PlayingRank.KING }
        ) {
            return trumpCards.maxByOrNull { HokmRules.rankStrength(it.card.rank) } ?: trumpCards.first()
        }

        val nonTrumpCards = legal.filter { it.card.suit != trumpSuit }
        if (nonTrumpCards.isNotEmpty()) {
            val bySuit = nonTrumpCards.groupBy { it.card.suit }
            // اگر K و Q هم‌خال داریم، K را بازی کن
            val kingWithQueen = bySuit.values.firstOrNull { suitCards ->
                suitCards.any { it.card.rank == PlayingRank.KING } &&
                    suitCards.any { it.card.rank == PlayingRank.QUEEN }
            }?.firstOrNull { it.card.rank == PlayingRank.KING }
            if (kingWithQueen != null) return kingWithQueen

            if (difficulty == BotDifficulty.HARD) {
                // در حالت حرفه‌ای: اگر تک‌برگ غیرحکم ضعیف داریم، برای خالی‌کردن خال و بریدن با حکم پیش می‌رویم
                val singletonLow = bySuit.values
                    .filter { it.size == 1 && it.first().card.rank != PlayingRank.KING && it.first().card.rank != PlayingRank.QUEEN }
                    .map { it.first() }
                    .minByOrNull { HokmRules.rankStrength(it.card.rank) }
                if (singletonLow != null && trumpCards.isNotEmpty()) {
                    return singletonLow
                }
            }

            // از کوتاه‌ترین خال غیرحکم، کمترین کارت را بازی کن تا خال خالی شود
            return nonTrumpCards.minWithOrNull(
                compareBy<HokmLocalCardEntry> { bySuit[it.card.suit]?.size ?: Int.MAX_VALUE }
                    .thenBy { HokmRules.rankStrength(it.card.rank) }
            ) ?: nonTrumpCards.first()
        }

        return legal.minByOrNull { HokmRules.rankStrength(it.card.rank) } ?: legal.first()
    }

    private fun lowestDiscardCard(
        legal: List<HokmLocalCardEntry>,
        trumpSuit: PlayingSuit,
        difficulty: BotDifficulty
    ): HokmLocalCardEntry {
        val nonTrumps = legal.filter { it.card.suit != trumpSuit }
        if (nonTrumps.isNotEmpty()) {
            val countsBySuit = nonTrumps.groupingBy { it.card.suit }.eachCount()
            return if (difficulty == BotDifficulty.HARD) {
                nonTrumps.minWithOrNull(
                    compareBy<HokmLocalCardEntry> { HokmRules.rankStrength(it.card.rank) }
                        .thenBy { countsBySuit[it.card.suit] ?: 0 }
                ) ?: nonTrumps.first()
            } else {
                nonTrumps.minWithOrNull(
                    compareBy<HokmLocalCardEntry> { HokmRules.rankStrength(it.card.rank) }
                        .thenBy { countsBySuit[it.card.suit] ?: 0 }
                ) ?: nonTrumps.first()
            }
        }
        return legal.minByOrNull { HokmRules.rankStrength(it.card.rank) } ?: legal.first()
    }

    private fun turnSeed(
        matchState: HokmMatchState,
        botPlayerId: PlayerId,
        legal: List<HokmLocalCardEntry>
    ): Int {
        var h = matchState.handIndex * 73856093
        h = h xor (matchState.turnCounter * 19349663)
        h = h xor (matchState.currentTrick.size * 83492791)
        h = h xor (botPlayerId.value.hashCode() * 297121507)
        h = h xor (legal.size * 49979687)
        return h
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
