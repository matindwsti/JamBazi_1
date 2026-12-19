package com.example.game.haftkhabis

import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.governance.PlayerId

/**
 * موتور تصمیم‌گیری هوشمند و آفلاین برای ربات‌های بازی «هفت خبیث».
 *
 * اولویت‌های استراتژیک:
 * ۱. پاسخ به جریمه انباشتی با ۷ خبیث در صورت مجاز بودن، وگرنه پذیرش جریمه.
 * ۲. اولویت بازی با کارت‌های عادی هم‌خال/هم‌رتبه و ذخیره کارت سرباز (تغییر خال) برای لحظات ضروری.
 * ۳. انتخاب خال پرتکرارترِ دست ربات هنگام تغییر خال با سرباز یا انتخاب خال آغازین.
 * ۴. هدف‌گیری هوشمند حریف با کمترین کارت هنگام بازی کارت ۲ جریمه و اعلام خودکار «تک کارت!».
 * ۵. تضمین کامل عدم تولید حرکت غیرقانونی مطابق [HaftKhabisMatchState.isCardPlayable].
 */
object HaftKhabisBotAi {

    sealed interface BotDecision {
        data class ChooseOpeningSuit(val suit: PlayingSuit) : BotDecision
        data class PlayCard(
            val entry: HaftKhabisLocalCardEntry,
            val chosenWildSuit: PlayingSuit? = null,
            val penaltyTargetPlayerId: PlayerId? = null
        ) : BotDecision
        data object DrawFromPile : BotDecision
        data object PassAfterDraw : BotDecision
        data object AcceptPendingPenalty : BotDecision
        data class CatchSingleCard(val targetPlayerId: PlayerId) : BotDecision
    }

    fun chooseOpeningSuit(handEntries: List<HaftKhabisLocalCardEntry>): PlayingSuit {
        val nonJack = handEntries.filter { it.card.rank != PlayingRank.JACK }
        val pool = nonJack.ifEmpty { handEntries }
        return pool.groupingBy { it.card.suit }
            .eachCount()
            .maxWithOrNull(compareBy<Map.Entry<PlayingSuit, Int>> { it.value }.thenBy { it.key.ordinal })
            ?.key ?: PlayingSuit.HEARTS
    }

    fun chooseNextMove(
        state: HaftKhabisMatchState,
        botId: PlayerId,
        handEntries: List<HaftKhabisLocalCardEntry>
    ): BotDecision? {
        if (state.pendingDrawRequest != null || state.dealerUnavailable) return null

        // اگر حریفی با ۱ کارت بدون اعلام تک‌کارت آسیب‌پذیر باشد، مچ‌گیری می‌کنیم
        if (state.phase == HaftKhabisPhase.PLAYING && state.config.enforceSingleCardCallout) {
            val vulnerable = state.singleCardVulnerablePlayerId
            if (vulnerable != null &&
                vulnerable != botId &&
                (state.handCountsByPlayer[vulnerable] ?: 0) == 1 &&
                vulnerable !in state.singleCardCalledPlayers
            ) {
                return BotDecision.CatchSingleCard(vulnerable)
            }
        }

        if (state.currentTurnPlayerId != botId) return null

        return when (state.phase) {
            HaftKhabisPhase.OPENING_SUIT_PICK -> {
                BotDecision.ChooseOpeningSuit(chooseOpeningSuit(handEntries))
            }
            HaftKhabisPhase.PLAYING -> choosePlayingMove(state, botId, handEntries)
            HaftKhabisPhase.DEALING_PENDING,
            HaftKhabisPhase.ROUND_REVEAL_PENDING,
            HaftKhabisPhase.ROUND_RESULTS,
            HaftKhabisPhase.MATCH_FINISHED -> null
        }
    }

    private fun choosePlayingMove(
        state: HaftKhabisMatchState,
        botId: PlayerId,
        handEntries: List<HaftKhabisLocalCardEntry>
    ): BotDecision {
        // ۱. تصمیم اجباری برای کارت تازه کشیده‌شده از دسته
        val drawn = state.drawnPlayableChoice
        if (drawn != null && drawn.playerId == botId) {
            val drawnEntry = handEntries.firstOrNull { it.slotRef == drawn.drawnSlotRef }
            if (drawnEntry != null && state.isCardPlayable(drawnEntry.card)) {
                return buildPlayDecision(state, botId, drawnEntry, handEntries)
            }
            return BotDecision.PassAfterDraw
        }

        // ۲. پاسخ به جریمه انباشتی فعال (+۲ کارت خبیث ۷)
        if (state.pendingDrawCount > 0) {
            val stackSeven = handEntries
                .filter { state.isCardPlayable(it.card) }
                .maxByOrNull { scoreSuitSupport(it, handEntries) }
            return if (stackSeven != null) {
                buildPlayDecision(state, botId, stackSeven, handEntries)
            } else {
                BotDecision.AcceptPendingPenalty
            }
        }

        // ۳. بازی عادی با ارزیابی تاکتیکی کارت‌های مجاز
        val legalPlays = handEntries.filter { state.isCardPlayable(it.card) }
        if (legalPlays.isEmpty()) {
            return BotDecision.DrawFromPile
        }

        val bestEntry = if (handEntries.size == 1) {
            legalPlays.first()
        } else {
            val minOpponentCount = state.activePlayerIds
                .filter { it != botId }
                .minOfOrNull { state.handCountsByPlayer[it] ?: 7 } ?: 7
            val nextOpponentCount = nextSeatCount(state, botId)

            legalPlays.maxByOrNull { entry ->
                scorePlayableCard(
                    entry = entry,
                    handEntries = handEntries,
                    config = state.config,
                    minOpponentCount = minOpponentCount,
                    nextOpponentCount = nextOpponentCount
                )
            } ?: legalPlays.first()
        }

        return buildPlayDecision(state, botId, bestEntry, handEntries)
    }

    private fun buildPlayDecision(
        state: HaftKhabisMatchState,
        botId: PlayerId,
        chosenEntry: HaftKhabisLocalCardEntry,
        handEntries: List<HaftKhabisLocalCardEntry>
    ): BotDecision.PlayCard {
        val isWinningLastCard = handEntries.size <= 1
        val wildSuit = if (!isWinningLastCard && chosenEntry.card.rank == PlayingRank.JACK) {
            val remaining = handEntries.filter { it.slotRef != chosenEntry.slotRef }
            chooseOpeningSuit(remaining)
        } else {
            null
        }
        val twoTarget = if (!isWinningLastCard &&
            chosenEntry.card.rank == PlayingRank.TWO &&
            state.config.enableTwoTargetPenalty
        ) {
            state.activePlayerIds
                .filter { it != botId }
                .minWithOrNull(
                    compareBy<PlayerId> { state.handCountsByPlayer[it] ?: Int.MAX_VALUE }
                        .thenBy { it.value }
                )
        } else {
            null
        }
        return BotDecision.PlayCard(
            entry = chosenEntry,
            chosenWildSuit = wildSuit,
            penaltyTargetPlayerId = twoTarget
        )
    }

    private fun scorePlayableCard(
        entry: HaftKhabisLocalCardEntry,
        handEntries: List<HaftKhabisLocalCardEntry>,
        config: HaftKhabisConfig,
        minOpponentCount: Int,
        nextOpponentCount: Int
    ): Int {
        val card = entry.card
        var score = 0
        val remaining = handEntries.filter { it.slotRef != entry.slotRef }

        // همیشه کارت‌های عادی را بر سرباز (تغییر خال) اولویت بده تا سرباز برای نجات یا ۲× ذخیره بماند
        if (card.rank == PlayingRank.JACK) {
            score -= 60
        } else {
            score += 40
        }

        // خال‌هایی که در بقیه دست بیشتر تکرار شده‌اند را تقویت کن تا کنترل دست حفظ شود
        score += scoreSuitSupport(entry, remaining) * 14

        // در حالت امتیاز منفی، رها شدن از کارت‌های پرارزش با امتیاز منفی زیاد مهم‌تر است
        val penaltyWeight = if (config.mode == HaftKhabisMode.NEGATIVE_POINTS) 2 else 1
        score += HaftKhabisMatchState.cardPenaltyPoints(card) * penaltyWeight

        // کارت‌های کنترلی وقتی حریف نزدیک برد است اولویت بالاتری می‌گیرند
        val threatNext = nextOpponentCount <= 2
        val threatAny = minOpponentCount <= 2
        when (card.rank) {
            PlayingRank.EIGHT -> {
                if (config.enableEightExtraTurn && remaining.any { it.card.suit == card.suit || it.card.rank == PlayingRank.EIGHT }) {
                    score += 34
                }
            }
            PlayingRank.SEVEN -> {
                score += if (threatNext) 38 else 16
            }
            PlayingRank.ACE -> {
                score += if (threatNext) 34 else 14
            }
            PlayingRank.TWO -> {
                if (config.enableTwoTargetPenalty) {
                    score += if (threatAny) 30 else 12
                }
            }
            PlayingRank.TEN -> {
                score += if (threatNext) 22 else 8
            }
            else -> Unit
        }
        return score
    }

    private fun scoreSuitSupport(
        entry: HaftKhabisLocalCardEntry,
        remaining: List<HaftKhabisLocalCardEntry>
    ): Int = remaining.count { it.card.suit == entry.card.suit && it.card.rank != PlayingRank.JACK }

    private fun nextSeatCount(state: HaftKhabisMatchState, botId: PlayerId): Int {
        val seats = state.seatOrder
        if (seats.size <= 1) return 7
        val idx = seats.indexOf(botId)
        if (idx < 0) return 7
        val n = seats.size
        val nextIdx = ((idx + state.playDirection.step) % n + n) % n
        val nextId = seats[nextIdx]
        return state.handCountsByPlayer[nextId] ?: 7
    }
}
