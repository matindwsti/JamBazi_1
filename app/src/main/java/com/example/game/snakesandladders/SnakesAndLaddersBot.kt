package com.example.game.snakesandladders

import com.example.domain.model.BotDifficulty

/**
 * هوش مصنوعی سبک و قطعی برای بازی «مار و پله» (سازگار با `EASY`، `MEDIUM` و `HARD`).
 */
object SnakesAndLaddersBot {

    /**
     * تصمیم‌گیری بعدی ربات برای بازیکن فعال؛ اگر بازی تمام شده باشد `null` برمی‌گرداند.
     */
    fun chooseNextCommand(
        state: SnakesAndLaddersState,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): SnakesAndLaddersCommand? {
        val actor = state.activePlayer ?: return null
        return when (state.phase) {
            SnakesAndLaddersPhase.AWAITING_ROLL ->
                SnakesAndLaddersCommand.RollDice(actorPlayerId = actor.playerId)
            SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE ->
                SnakesAndLaddersCommand.ChooseSwapTarget(
                    actorPlayerId = actor.playerId,
                    targetPlayerId = chooseSwapTargetId(state, difficulty)
                )
            SnakesAndLaddersPhase.MATCH_FINISHED -> null
        }
    }

    /**
     * انتخاب هوشمند هدف جابه‌جایی در خانه ویژه `SWAP_CHOICE`:
     * - `HARD`: همیشه با جلوترین حریفی که دقیقاً از خود ربات جلوتر است جابه‌جا می‌شود؛ اگر خودش پیشتاز باشد انصراف می‌دهد.
     * - `MEDIUM`: تنها زمانی که حداقل ۸ خانه از جلوترین حریف عقب‌تر باشد جابه‌جا می‌شود.
     * - `EASY`: ممکن است انتخاب غیربهینه (مثلاً جابه‌جایی با حریف نزدیک‌تر یا انصراف) داشته باشد.
     */
    fun chooseSwapTargetId(
        state: SnakesAndLaddersState,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): String? {
        val actor = state.activePlayer ?: return null
        val opponents = state.eligibleSwapTargets(actor.playerId)
        if (opponents.isEmpty()) return null

        val leaderAhead = opponents
            .filter { it.position > actor.position }
            .maxWithOrNull(compareBy<SnakesAndLaddersPlayerState> { it.position }.thenBy { -it.seatIndex })

        return when (difficulty) {
            BotDifficulty.HARD -> leaderAhead?.playerId?.value
            BotDifficulty.MEDIUM -> {
                if (leaderAhead != null && (leaderAhead.position - actor.position) >= 8) {
                    leaderAhead.playerId.value
                } else {
                    null
                }
            }
            BotDifficulty.EASY -> {
                val deterministicBucket = ((state.rngSeed xor state.rngStep.toLong() xor actor.seatIndex.toLong()) and Long.MAX_VALUE) % 10L
                when {
                    deterministicBucket < 4L -> null
                    deterministicBucket < 7L -> {
                        // Sub-optimal pick: closest opponent (even if behind)
                        opponents.minByOrNull { it.position }?.playerId?.value
                    }
                    else -> leaderAhead?.playerId?.value
                }
            }
        }
    }
}
