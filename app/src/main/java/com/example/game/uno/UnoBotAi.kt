package com.example.game.uno

import com.example.game.carddeck.DeckSlotRef
import com.example.governance.PlayerId

sealed interface UnoBotAction {
    data class ChooseOpeningWildColor(val chosenColor: UnoCardColor) : UnoBotAction
    data class ChooseColorRouletteColor(val chosenColor: UnoCardColor) : UnoBotAction
    data object ChallengeWildDrawFour : UnoBotAction
    data object DeclineWildDrawFourChallenge : UnoBotAction
    data object CallUno : UnoBotAction
    data class CatchForgotUno(val targetPlayerId: PlayerId) : UnoBotAction
    data class PlayCard(
        val entry: UnoLocalCardEntry,
        val chosenWildColor: UnoCardColor?,
        val targetPlayerId: PlayerId?
    ) : UnoBotAction

    data class PlayDiscardAll(
        val mainEntry: UnoLocalCardEntry,
        val extraMatchingEntries: List<UnoLocalCardEntry>
    ) : UnoBotAction

    data object PassAfterDraw : UnoBotAction
    data object AcceptPendingPenalty : UnoBotAction
    data object DrawFromPile : UnoBotAction
}

/**
 * هوش مصنوعی آفلاین بازی «اونو» با پشتیبانی کامل از همه حالت‌ها
 * (کلاسیک، انباشتن مهمانی، فلیپ دوطرفه، بی‌رحمی و آل وایلد).
 */
object UnoBotAi {

    fun chooseMostAbundantColor(
        hand: List<UnoLocalCardEntry>,
        flipSide: UnoFlipSide,
        excludingSlot: DeckSlotRef? = null
    ): UnoCardColor {
        val sideColors = UnoCardColor.colorsForSide(flipSide)
        val counts = LinkedHashMap<UnoCardColor, Int>(sideColors.size)
        for (color in sideColors) {
            counts[color] = 0
        }
        for (entry in hand) {
            if (entry.slotRef == excludingSlot) continue
            val c = entry.card.color
            if (c in counts) {
                counts[c] = (counts[c] ?: 0) + 1
            }
        }
        return counts.maxByOrNull { it.value }?.key ?: sideColors.first()
    }

    fun chooseNextMove(
        state: UnoMatchState,
        botId: PlayerId,
        botHand: List<UnoLocalCardEntry>
    ): UnoBotAction? {
        if (botId in state.eliminatedPlayerIds) return null

        if (state.phase == UnoPhase.OPENING_WILD_COLOR) {
            if (state.currentTurnPlayerId != botId) return null
            return UnoBotAction.ChooseOpeningWildColor(
                chooseMostAbundantColor(botHand, state.activeFlipSide)
            )
        }

        if (state.phase != UnoPhase.PLAYING) return null
        if (state.pendingDrawRequest != null || state.pendingHandTransfer != null) return null

        val activeSeats = state.nonEliminatedSeats
        val activeOpponents = activeSeats.filter { it != botId }

        // ۱. انتخاب رنگ در رولت رنگ (No Mercy)
        if (state.pendingColorRouletteTargetId != null) {
            if (state.pendingColorRouletteTargetId != botId) return null
            return UnoBotAction.ChooseColorRouletteColor(
                chooseMostAbundantColor(botHand, state.activeFlipSide)
            )
        }

        // ۲. پاسخ به چالش +۴ وحشی
        val challenge = state.pendingWildDrawFourChallenge
        if (challenge != null) {
            if (challenge.challengeRequested || challenge.challengerPlayerId != botId) {
                return null
            }
            if (state.config.effectiveStackPlus4OnPlus4) {
                val stackPlus4 = botHand.firstOrNull {
                    it.card.value == UnoCardValue.WILD_DRAW_FOUR && state.isPlayableCard(it.card)
                }
                if (stackPlus4 != null) {
                    if (botHand.size == 2 && state.config.enforceUnoCallout && botId !in state.unoCalledPlayers) {
                        return UnoBotAction.CallUno
                    }
                    val chosenColor = if (stackPlus4.card.value.requiresWildColorSelection(state.config.mode)) {
                        chooseMostAbundantColor(botHand, state.activeFlipSide, stackPlus4.slotRef)
                    } else null
                    return UnoBotAction.PlayCard(stackPlus4, chosenColor, null)
                }
            }
            val offenderCount = state.handCountsByPlayer[challenge.offenderPlayerId] ?: 0
            val shouldChallenge = offenderCount >= 2 &&
                ((state.turnCounter + challenge.challengeSeq + botHand.size) % 3 == 0)
            return if (shouldChallenge) {
                UnoBotAction.ChallengeWildDrawFour
            } else {
                UnoBotAction.DeclineWildDrawFourChallenge
            }
        }

        if (state.currentTurnPlayerId != botId) return null

        // ۳. تصمیم‌گیری درباره کارت کشیده‌شده در همین نوبت
        val drawnChoice = state.drawnPlayableChoice
        if (drawnChoice != null) {
            if (drawnChoice.playerId != botId) return null
            val drawnEntry = botHand.firstOrNull { it.slotRef == drawnChoice.drawnSlotRef }
            return if (drawnEntry != null && state.isPlayableCard(drawnEntry.card, forDrawnOnlyCheck = true)) {
                buildPlayAction(state, botId, botHand, drawnEntry, activeOpponents)
            } else {
                UnoBotAction.PassAfterDraw
            }
        }

        // ۴. مچ‌گیری حریف آسیب‌پذیر که تک‌کارت را اعلام نکرده است
        val vulnerableId = state.unoVulnerablePlayerId
        if (state.config.enforceUnoCallout &&
            vulnerableId != null &&
            vulnerableId != botId &&
            vulnerableId in activeOpponents &&
            state.handCountsByPlayer[vulnerableId] == 1 &&
            vulnerableId !in state.unoCalledPlayers
        ) {
            return UnoBotAction.CatchForgotUno(vulnerableId)
        }

        // ۵. پاسخ به جریمه انباشتی یا پرش قابل انباشت
        if (state.pendingDrawCount > 0 || state.pendingSkipPassActive) {
            val stackCandidates = botHand.filter { state.isPlayableCard(it.card) }
            if (stackCandidates.isEmpty()) {
                return UnoBotAction.AcceptPendingPenalty
            }
            if (botHand.size == 2 && state.config.enforceUnoCallout && botId !in state.unoCalledPlayers) {
                return UnoBotAction.CallUno
            }
            val nextPlayer = nextSeat(activeSeats, botId, state.playDirection, steps = 1)
            val nextCount = state.handCountsByPlayer[nextPlayer] ?: 7
            val chosen = stackCandidates.maxByOrNull { candidate ->
                var score = if (candidate.card.value.isWild) -40 else 30
                if (nextCount <= 2) {
                    score += candidate.card.value.drawPenaltyAmount * 12
                } else {
                    score -= candidate.card.value.drawPenaltyAmount * 5
                }
                score
            } ?: stackCandidates.first()
            return buildPlayAction(state, botId, botHand, chosen, activeOpponents)
        }

        // ۶. نوبت عادی بازی
        val legalCards = botHand.filter { state.isPlayableCard(it.card) }
        if (legalCards.isEmpty()) {
            return UnoBotAction.DrawFromPile
        }

        if (botHand.size == 2 && state.config.enforceUnoCallout && botId !in state.unoCalledPlayers) {
            return UnoBotAction.CallUno
        }

        val chosenEntry = pickBestNormalPlay(
            state = state,
            botId = botId,
            botHand = botHand,
            legalCards = legalCards,
            activeSeats = activeSeats,
            activeOpponents = activeOpponents
        )
        return buildPlayAction(state, botId, botHand, chosenEntry, activeOpponents)
    }

    private fun buildPlayAction(
        state: UnoMatchState,
        botId: PlayerId,
        botHand: List<UnoLocalCardEntry>,
        entry: UnoLocalCardEntry,
        activeOpponents: List<PlayerId>
    ): UnoBotAction {
        if (entry.card.value == UnoCardValue.DISCARD_ALL && state.config.mode == UnoMode.NO_MERCY) {
            val extras = botHand.filter {
                it.slotRef != entry.slotRef && it.card.color == entry.card.color
            }
            return UnoBotAction.PlayDiscardAll(mainEntry = entry, extraMatchingEntries = extras)
        }
        val wildColor = if (entry.card.value.requiresWildColorSelection(state.config.mode)) {
            chooseMostAbundantColor(botHand, state.activeFlipSide, entry.slotRef)
        } else {
            null
        }
        val targetId = if (entry.card.value.requiresTargetPlayer(state.config) && activeOpponents.isNotEmpty()) {
            pickTargetOpponent(state, botId, entry.card.value, activeOpponents)
        } else {
            null
        }
        return UnoBotAction.PlayCard(
            entry = entry,
            chosenWildColor = wildColor,
            targetPlayerId = targetId
        )
    }

    private fun pickBestNormalPlay(
        state: UnoMatchState,
        botId: PlayerId,
        botHand: List<UnoLocalCardEntry>,
        legalCards: List<UnoLocalCardEntry>,
        activeSeats: List<PlayerId>,
        activeOpponents: List<PlayerId>
    ): UnoLocalCardEntry {
        val colorFreq = HashMap<UnoCardColor, Int>()
        for (item in botHand) {
            if (!item.card.color.isWildPlaceholder) {
                colorFreq[item.card.color] = (colorFreq[item.card.color] ?: 0) + 1
            }
        }
        val nextOpponent = nextSeat(activeSeats, botId, state.playDirection, steps = 1)
        val nextOppCount = state.handCountsByPlayer[nextOpponent] ?: 7
        val minOppCount = activeOpponents.minOfOrNull { state.handCountsByPlayer[it] ?: 99 } ?: 99
        val remainingAfterPlay = botHand.size - 1

        return legalCards.maxByOrNull { candidate ->
            val card = candidate.card
            val v = card.value
            var score = 0

            // آخرین کارت برنده است و بلافاصله راند را تمام می‌کند
            if (remainingAfterPlay == 0) {
                score += 1000
                if (!v.isWild) score += 20
            }

            // تخلیه هم‌رنگ در No Mercy
            if (v == UnoCardValue.DISCARD_ALL && state.config.mode == UnoMode.NO_MERCY) {
                val extraCount = botHand.count { it.slotRef != candidate.slotRef && it.card.color == card.color }
                score += 220 + extraCount * 55
            }

            // حفظ کارت‌های وحشی و +۴/+۶/+۱۰ برای لحظات نیاز
            if (v.isWild && state.config.mode != UnoMode.ALL_WILD) {
                score -= when (v) {
                    UnoCardValue.WILD_DRAW_FOUR,
                    UnoCardValue.WILD_DRAW_SIX,
                    UnoCardValue.WILD_DRAW_TEN,
                    UnoCardValue.WILD_REVERSE_DRAW_FOUR -> 90
                    else -> 55
                }
            } else {
                score += 40
            }

            // اولویت حمله وقتی بازیکن بعدی نزدیک برنده شدن است
            val isOffensiveAction = v == UnoCardValue.DRAW_ONE ||
                v == UnoCardValue.DRAW_TWO ||
                v == UnoCardValue.DRAW_FOUR ||
                v == UnoCardValue.DRAW_FIVE ||
                v == UnoCardValue.WILD_DRAW_TWO ||
                v == UnoCardValue.WILD_DRAW_FOUR ||
                v == UnoCardValue.WILD_DRAW_SIX ||
                v == UnoCardValue.WILD_DRAW_TEN ||
                v == UnoCardValue.WILD_DRAW_COLOR ||
                v == UnoCardValue.WILD_REVERSE_DRAW_FOUR ||
                v == UnoCardValue.WILD_TARGETED_DRAW_TWO ||
                v == UnoCardValue.SKIP ||
                v == UnoCardValue.WILD_SKIP ||
                v == UnoCardValue.SKIP_TWO ||
                v == UnoCardValue.SKIP_EVERYONE ||
                v == UnoCardValue.WILD_COLOR_ROULETTE ||
                ((v == UnoCardValue.REVERSE || v == UnoCardValue.WILD_REVERSE) && activeSeats.size == 2)

            if (isOffensiveAction) {
                score += if (nextOppCount <= 2) 140 else 18
            }

            // بررسی سود/زیان تعویض دست (۷ یا تعویض اجباری آل وایلد)
            if (remainingAfterPlay > 0 && (v == UnoCardValue.WILD_FORCED_SWAP ||
                    (v == UnoCardValue.SEVEN && state.config.effectiveSevenZeroRule))
            ) {
                score += if (minOppCount < remainingAfterPlay) 110 else -65
            }

            // آب کردن کارت‌های پر‌امتیاز زودتر و هم‌راستایی با رنگ فراوان دست
            score += card.pointValue / 2
            score += (colorFreq[card.color] ?: 0) * 8

            score
        } ?: legalCards.first()
    }

    private fun pickTargetOpponent(
        state: UnoMatchState,
        botId: PlayerId,
        cardValue: UnoCardValue,
        activeOpponents: List<PlayerId>
    ): PlayerId {
        if (cardValue == UnoCardValue.WILD_TARGETED_DRAW_TWO ||
            cardValue == UnoCardValue.WILD_FORCED_SWAP ||
            (cardValue == UnoCardValue.SEVEN && state.config.effectiveSevenZeroRule)
        ) {
            return activeOpponents.minByOrNull { state.handCountsByPlayer[it] ?: 99 }
                ?: activeOpponents.first()
        }
        return activeOpponents.firstOrNull { it != botId } ?: activeOpponents.first()
    }

    private fun nextSeat(
        activeSeats: List<PlayerId>,
        fromPlayerId: PlayerId,
        direction: UnoPlayDirection,
        steps: Int = 1
    ): PlayerId? {
        if (activeSeats.isEmpty()) return null
        val idx = activeSeats.indexOf(fromPlayerId)
        if (idx < 0) return activeSeats.firstOrNull()
        val n = activeSeats.size
        val targetIdx = ((idx + direction.step * steps) % n + n) % n
        return activeSeats[targetIdx]
    }
}
