package com.example.game.snakesandladders

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

/**
 * ثابت‌های کلیدی و کلیدهای پیکربندی بازی «مار و پله».
 */
object SnakesAndLaddersConstants {
    const val GAME_ID: String = "snakes_and_ladders"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 4
    const val BOARD_SIZE: Int = 100
    const val GRID_DIM: Int = 10
    const val MAX_SHIELDS_PER_PLAYER: Int = 2
    const val MAX_EVENT_HISTORY: Int = 24
    const val MIN_DICE: Int = 1
    const val MAX_DICE: Int = 6

    const val KEY_MODE: String = "sl_mode"
    const val KEY_FINISH_RULE: String = "sl_finish_rule"
    const val KEY_EXTRA_TURN_ON_SIX: String = "sl_extra_turn_on_six"
    const val KEY_TRIPLE_SIX_FORFEITS: String = "sl_triple_six_forfeits"
}

/**
 * حالت‌های بازی «مار و پله».
 */
enum class SnakesAndLaddersMode(
    val wireCode: String,
    val titleFa: String,
    val descriptionFa: String
) {
    CLASSIC(
        wireCode = "classic",
        titleFa = "کلاسیک",
        descriptionFa = "صفحه اصیل ۱۰×۱۰ مار و پله بدون خانه‌های ویژه."
    ),
    PARTY_CHALLENGE(
        wireCode = "party_challenge",
        titleFa = "چالشی دورهمی",
        descriptionFa = "همراه با ۸ خانه ویژه: سپر ضد مار، تاس جایزه، جابه‌جایی تاکتیکی و توقف یک نوبت."
    );

    companion object {
        fun fromWireCode(code: String?): SnakesAndLaddersMode? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * قانون رسیدن به خانه ۱۰۰ هنگام اضافه‌آمدن عدد تاس.
 */
enum class SnakesAndLaddersFinishRule(
    val wireCode: String,
    val titleFa: String,
    val descriptionFa: String
) {
    BOUNCE_BACK(
        wireCode = "bounce_back",
        titleFa = "برگشت از ۱۰۰",
        descriptionFa = "اگر عدد تاس از ۱۰۰ بیشتر شود، باقیمانده حرکت به سمت عقب برمی‌گردد."
    ),
    EXACT_STAY(
        wireCode = "exact_stay",
        titleFa = "توقف برای عدد دقیق",
        descriptionFa = "اگر عدد تاس از ۱۰۰ بیشتر شود، مهره در جای خود باقی می‌ماند."
    );

    companion object {
        fun fromWireCode(code: String?): SnakesAndLaddersFinishRule? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * خانه‌های ویژه حالت «چالشی دورهمی».
 */
enum class SnakesAndLaddersSpecialTile(
    val wireCode: String,
    val titleFa: String,
    val shortLabelFa: String
) {
    SHIELD(
        wireCode = "shield",
        titleFa = "سپر ضد مار",
        shortLabelFa = "سپر"
    ),
    BONUS_ROLL(
        wireCode = "bonus_roll",
        titleFa = "تاس جایزه",
        shortLabelFa = "جایزه"
    ),
    SWAP_CHOICE(
        wireCode = "swap_choice",
        titleFa = "جابه‌جایی تاکتیکی",
        shortLabelFa = "جابه‌جایی"
    ),
    FREEZE_TURN(
        wireCode = "freeze_turn",
        titleFa = "توقف یک نوبت",
        shortLabelFa = "توقف"
    );

    companion object {
        fun fromWireCode(code: String?): SnakesAndLaddersSpecialTile? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * فازهای چرخه حیات یک مسابقه «مار و پله».
 */
enum class SnakesAndLaddersPhase {
    AWAITING_ROLL,
    AWAITING_SWAP_CHOICE,
    MATCH_FINISHED
}

/**
 * دلیل پایان مسابقه.
 */
enum class SnakesAndLaddersFinishReason(val titleFa: String) {
    REACHED_GOAL("یکی از بازیکنان به خانه ۱۰۰ رسید."),
    INSUFFICIENT_ACTIVE_PLAYERS("تعداد بازیکنان فعال برای ادامه بازی کافی نیست."),
    EARLY_TERMINATION("مسابقه زودتر از موعد به پایان رسید.")
}

/**
 * تنظیمات قطعی و قابل اعتبارسنجی یک مسابقه «مار و پله».
 */
data class SnakesAndLaddersRulesConfig(
    val mode: SnakesAndLaddersMode = SnakesAndLaddersMode.CLASSIC,
    val finishRule: SnakesAndLaddersFinishRule = SnakesAndLaddersFinishRule.BOUNCE_BACK,
    val extraTurnOnSix: Boolean = true,
    val tripleSixForfeitsTurn: Boolean = true
) {
    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in SnakesAndLaddersConstants.MIN_PLAYERS..SnakesAndLaddersConstants.MAX_PLAYERS) {
            errors += "بازی «مار و پله» برای ${PersianDigits.format(SnakesAndLaddersConstants.MIN_PLAYERS)} تا ${PersianDigits.format(SnakesAndLaddersConstants.MAX_PLAYERS)} بازیکن طراحی شده است."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        SnakesAndLaddersConstants.KEY_MODE to mode.wireCode,
        SnakesAndLaddersConstants.KEY_FINISH_RULE to finishRule.wireCode,
        SnakesAndLaddersConstants.KEY_EXTRA_TURN_ON_SIX to extraTurnOnSix.toString(),
        SnakesAndLaddersConstants.KEY_TRIPLE_SIX_FORFEITS to tripleSixForfeitsTurn.toString()
    )

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<SnakesAndLaddersRulesConfig> = runCatching {
            val modeRaw = raw[SnakesAndLaddersConstants.KEY_MODE]?.trim()
            val mode = if (modeRaw.isNullOrEmpty()) {
                SnakesAndLaddersMode.CLASSIC
            } else {
                SnakesAndLaddersMode.fromWireCode(modeRaw)
                    ?: throw IllegalArgumentException("Unknown snakes_and_ladders mode: $modeRaw")
            }

            val finishRaw = raw[SnakesAndLaddersConstants.KEY_FINISH_RULE]?.trim()
            val finishRule = if (finishRaw.isNullOrEmpty()) {
                SnakesAndLaddersFinishRule.BOUNCE_BACK
            } else {
                SnakesAndLaddersFinishRule.fromWireCode(finishRaw)
                    ?: throw IllegalArgumentException("Unknown snakes_and_ladders finishRule: $finishRaw")
            }

            val extraTurnOnSix = raw[SnakesAndLaddersConstants.KEY_EXTRA_TURN_ON_SIX]
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { it.toBooleanStrict() }
                ?: true

            val tripleSixForfeits = raw[SnakesAndLaddersConstants.KEY_TRIPLE_SIX_FORFEITS]
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { it.toBooleanStrict() }
                ?: true

            SnakesAndLaddersRulesConfig(
                mode = mode,
                finishRule = finishRule,
                extraTurnOnSix = extraTurnOnSix,
                tripleSixForfeitsTurn = tripleSixForfeits
            )
        }
    }
}

/**
 * وضعیت یک بازیکن روی صفحه «مار و پله».
 */
data class SnakesAndLaddersPlayerState(
    val playerId: PlayerId,
    val displayName: String,
    val seatIndex: Int,
    val colorIndex: Int,
    val position: Int = 0,
    val shields: Int = 0,
    val frozenTurns: Int = 0,
    val laddersClimbed: Int = 0,
    val snakesBitten: Int = 0,
    val shieldsUsed: Int = 0,
    val swapsMade: Int = 0,
    val rollCount: Int = 0,
    val isActive: Boolean = true
)

/**
 * گزارش ساختاریافته آخرین حرکت برای انیمیشن گام‌به‌گام و بنر فارسی UI.
 */
data class SnakesAndLaddersTurnEvent(
    val actorId: PlayerId,
    val diceValue: Int,
    val fromPosition: Int,
    val landedPosition: Int,
    val finalPosition: Int,
    val climbedLadder: Pair<Int, Int>? = null,
    val bittenBySnake: Pair<Int, Int>? = null,
    val blockedByShield: Boolean = false,
    val triggeredSpecial: SnakesAndLaddersSpecialTile? = null,
    val swappedWithPlayerId: String? = null,
    val bouncedBack: Boolean = false,
    val tripleSixForfeited: Boolean = false,
    val extraTurnGranted: Boolean = false,
    val skippedFrozenTurn: Boolean = false,
    val summaryFa: String
)

/**
 * وضعیت تغییرناپذیر و قطعی یک مسابقه «مار و پله».
 */
data class SnakesAndLaddersState(
    val players: List<SnakesAndLaddersPlayerState>,
    val activeSeatIndex: Int = 0,
    val phase: SnakesAndLaddersPhase = SnakesAndLaddersPhase.AWAITING_ROLL,
    val consecutiveSixes: Int = 0,
    val lastDiceValue: Int? = null,
    val lastEvent: SnakesAndLaddersTurnEvent? = null,
    val turnNumber: Int = 1,
    val eventHistory: List<SnakesAndLaddersTurnEvent> = emptyList(),
    val winnerPlayerId: PlayerId? = null,
    val rankedPlayerIds: List<PlayerId> = emptyList(),
    val standings: List<PlayerMatchStanding> = emptyList(),
    val participants: Map<PlayerId, GameParticipantSnapshot> = emptyMap(),
    val rulesConfig: SnakesAndLaddersRulesConfig = SnakesAndLaddersRulesConfig(),
    val rngSeed: Long = 0L,
    val rngStep: Int = 0,
    val finishReason: SnakesAndLaddersFinishReason? = null
) {
    val activePlayer: SnakesAndLaddersPlayerState?
        get() = players.getOrNull(activeSeatIndex)

    fun playerById(playerId: PlayerId): SnakesAndLaddersPlayerState? =
        players.firstOrNull { it.playerId == playerId }

    fun eligibleSwapTargets(actorId: PlayerId): List<SnakesAndLaddersPlayerState> =
        players.filter { it.isActive && it.playerId != actorId }
}
