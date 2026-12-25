package com.example.game.sheryadetnare

import com.example.domain.model.BotDifficulty
import com.example.governance.PlayerId

/**
 * تصمیم‌یار هوشمند و کاملاً قطعی ۳ سطحی (آسان / متوسط / سخت) برای حریف ربات در «شعر یادت نره».
 *
 * ویژگی‌ها:
 * - فقط با حالت فعلی و بذر قطعی تصمیم می‌گیرد (بدون تصادفی‌سازی غیرقابل بازپخش).
 * - هرگز گزینه حذف‌شده با راهنمای ۵۰/۵۰ را انتخاب نمی‌کند.
 * - `EASY`: ~۵۰٪ دقت | `MEDIUM`: ~۷۲٪ دقت + راهنمای گاه‌به‌گاه | `HARD`: ~۸۸٪ دقت + راهنمای هوشمند روی ابیات سخت.
 */
object SherYadetNareBot {

    fun chooseNextCommand(
        state: SherYadetNareState,
        botPlayerId: PlayerId,
        difficulty: BotDifficulty,
        nowLogicalMs: Long
    ): SherYadetNareCommand? {
        return when (state.phase) {
            SherYadetNarePhase.MATCH_FINISHED -> null

            SherYadetNarePhase.TURN_REVEAL -> {
                val activeParticipant = state.participants[botPlayerId]
                if (activeParticipant?.isActive == true) {
                    SherYadetNareCommand.AdvanceNextTurn(
                        actorPlayerId = botPlayerId,
                        nowLogicalMs = nowLogicalMs
                    )
                } else {
                    null
                }
            }

            SherYadetNarePhase.AWAITING_ANSWER -> {
                if (state.activePlayerId != botPlayerId) return null
                val prompt = state.currentPrompt ?: return null
                val botState = state.players[botPlayerId] ?: return null
                val decisionSeed = SherYadetNareStateMachine.mixSeed(
                    state.rngSeed,
                    state.turnNumber * 31 + state.rngStep + difficulty.ordinal * 17
                )
                val roll = ((decisionSeed ushr 1) % 100L).toInt()

                // تصمیم برای استفاده از راهنما پیش از پاسخ
                val shouldUseHint = !state.usedHintThisTurn && botState.hintsRemaining > 0 && when (difficulty) {
                    BotDifficulty.EASY -> false
                    BotDifficulty.MEDIUM -> prompt.couplet.difficulty == PoetryDifficulty.HARD && roll < 30
                    BotDifficulty.HARD -> prompt.couplet.difficulty == PoetryDifficulty.HARD && roll < 55
                }
                if (shouldUseHint) {
                    return SherYadetNareCommand.UseHint(
                        actorPlayerId = botPlayerId,
                        nowLogicalMs = nowLogicalMs
                    )
                }

                val accuracyThreshold = when (difficulty) {
                    BotDifficulty.EASY -> 50
                    BotDifficulty.MEDIUM -> 72
                    BotDifficulty.HARD -> 88
                }
                val bonusForHint = if (state.usedHintThisTurn) 10 else 0
                val answerRoll = ((SherYadetNareStateMachine.mixSeed(decisionSeed, 7) ushr 1) % 100L).toInt()
                val willAnswerCorrectly = answerRoll < (accuracyThreshold + bonusForHint).coerceAtMost(98)

                if (state.config.mode == SherYadetNareMode.PARTY_RECITE) {
                    SherYadetNareCommand.JudgeReciteOutcome(
                        judgePlayerId = botPlayerId,
                        outcome = if (willAnswerCorrectly) {
                            ReciteJudgeOutcome.CORRECT
                        } else {
                            ReciteJudgeOutcome.FORGOT
                        },
                        nowLogicalMs = nowLogicalMs
                    )
                } else {
                    val optionIndex = if (willAnswerCorrectly) {
                        prompt.correctOptionIndex
                    } else {
                        val validWrongIndices = prompt.optionsFa.indices.filter {
                            it != prompt.correctOptionIndex && it !in state.eliminatedOptionIndices
                        }
                        if (validWrongIndices.isNotEmpty()) {
                            val wrongPick = ((SherYadetNareStateMachine.mixSeed(decisionSeed, 13) ushr 1) %
                                validWrongIndices.size.toLong()).toInt()
                            validWrongIndices[wrongPick]
                        } else {
                            prompt.correctOptionIndex
                        }
                    }
                    SherYadetNareCommand.SubmitChoice(
                        actorPlayerId = botPlayerId,
                        optionIndex = optionIndex,
                        nowLogicalMs = nowLogicalMs
                    )
                }
            }
        }
    }
}
