package com.example.game.hokm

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
    fun chooseTrumpSuit(initialHand: List<StandardPlayingCard>): PlayingSuit {
        if (initialHand.isEmpty()) return PlayingSuit.SPADES
        val bySuit = initialHand.groupBy { it.suit }

        var bestSuit = PlayingSuit.SPADES
        var bestScore = Double.NEGATIVE_INFINITY
        var bestTopStrength = -1

        for (suit in PlayingSuit.entries) {
            val cards = bySuit[suit].orEmpty()
            if (cards.isEmpty()) continue
            var score = cards.size * 3.0
            if (cards.size >= 3) {
                score += (cards.size - 2) * 3.5
            }
            for (card in cards) {
                score += when (card.rank) {
                    PlayingRank.ACE -> 5.0
                    PlayingRank.KING -> 3.5
                    PlayingRank.QUEEN -> 2.5
                    PlayingRank.JACK -> 1.5
                    PlayingRank.TEN -> 1.0
                    else -> 0.25 + HokmRules.rankStrength(card.rank) * 0.01
                }
            }
            val topStrength = cards.maxOf { HokmRules.rankStrength(it.rank) }
            if (score > bestScore || (score == bestScore && topStrength > bestTopStrength)) {
                bestScore = score
                bestTopStrength = topStrength
                bestSuit = suit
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
        handEntries: List<HokmLocalCardEntry>
    ): HokmLocalCardEntry? {
        val legal = HokmRules.legalEntries(handEntries, matchState.currentTrick)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val trumpSuit = matchState.trumpSuit ?: return legal.first()
        val trick = matchState.currentTrick

        if (trick.isEmpty()) {
            return chooseLeadCard(legal = legal, trumpSuit = trumpSuit)
        }

        val leadSuit = trick.first().card.suit
        val currentBestPlay = HokmRules.resolveTrickWinner(trick, trumpSuit)
        val remainingActorsAfterMe = (matchState.seatOrder.size - trick.size - 1).coerceAtLeast(0)

        // آگاهی از یار در بازی ۴ نفره شراکتی
        val partnerWinning = matchState.isTeamMode &&
            matchState.scorerKeyFor(currentBestPlay.playerId) == matchState.scorerKeyFor(botPlayerId)
        val partnerCardStrong = currentBestPlay.card.suit == trumpSuit ||
            currentBestPlay.card.rank == PlayingRank.ACE ||
            currentBestPlay.card.rank == PlayingRank.KING

        if (partnerWinning && (remainingActorsAfterMe == 0 || partnerCardStrong)) {
            return lowestDiscardCard(legal = legal, trumpSuit = trumpSuit)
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
                // کم‌ارزش‌ترین برگه برنده برای صرفه‌جویی در آس/شاه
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
        return lowestDiscardCard(legal = legal, trumpSuit = trumpSuit)
    }

    private fun chooseLeadCard(
        legal: List<HokmLocalCardEntry>,
        trumpSuit: PlayingSuit
    ): HokmLocalCardEntry {
        val nonTrumpAces = legal.filter { it.card.suit != trumpSuit && it.card.rank == PlayingRank.ACE }
        if (nonTrumpAces.isNotEmpty()) {
            val countsBySuit = legal.groupingBy { it.card.suit }.eachCount()
            return nonTrumpAces.minByOrNull { countsBySuit[it.card.suit] ?: 0 } ?: nonTrumpAces.first()
        }

        val trumpCards = legal.filter { it.card.suit == trumpSuit }
        if (trumpCards.size >= 4 && trumpCards.any { it.card.rank == PlayingRank.ACE || it.card.rank == PlayingRank.KING }) {
            return trumpCards.maxByOrNull { HokmRules.rankStrength(it.card.rank) } ?: trumpCards.first()
        }

        val nonTrumpCards = legal.filter { it.card.suit != trumpSuit }
        if (nonTrumpCards.isNotEmpty()) {
            // اگر K و Q هم‌خال داریم، K را بازی کن
            val bySuit = nonTrumpCards.groupBy { it.card.suit }
            val kingWithQueen = bySuit.values.firstOrNull { suitCards ->
                suitCards.any { it.card.rank == PlayingRank.KING } &&
                    suitCards.any { it.card.rank == PlayingRank.QUEEN }
            }?.firstOrNull { it.card.rank == PlayingRank.KING }
            if (kingWithQueen != null) return kingWithQueen

            // در غیر این صورت از کوتاه‌ترین خال غیرحکم، کمترین کارت را بازی کن تا خال خالی شود
            return nonTrumpCards.minWithOrNull(
                compareBy<HokmLocalCardEntry> { bySuit[it.card.suit]?.size ?: Int.MAX_VALUE }
                    .thenBy { HokmRules.rankStrength(it.card.rank) }
            ) ?: nonTrumpCards.first()
        }

        return legal.minByOrNull { HokmRules.rankStrength(it.card.rank) } ?: legal.first()
    }

    private fun lowestDiscardCard(
        legal: List<HokmLocalCardEntry>,
        trumpSuit: PlayingSuit
    ): HokmLocalCardEntry {
        val nonTrumps = legal.filter { it.card.suit != trumpSuit }
        if (nonTrumps.isNotEmpty()) {
            val countsBySuit = nonTrumps.groupingBy { it.card.suit }.eachCount()
            return nonTrumps.minWithOrNull(
                compareBy<HokmLocalCardEntry> { HokmRules.rankStrength(it.card.rank) }
                    .thenBy { countsBySuit[it.card.suit] ?: 0 }
            ) ?: nonTrumps.first()
        }
        return legal.minByOrNull { HokmRules.rankStrength(it.card.rank) } ?: legal.first()
    }
}
