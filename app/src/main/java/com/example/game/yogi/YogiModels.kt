package com.example.game.yogi

import com.example.core.gameapi.ConfigValidationResult
import com.example.core.util.PersianDigits
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.governance.PlayerId

object YogiConstants {
    const val GAME_ID: String = "yogi"
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 12

    const val DEFAULT_POSE_TIMER_SEC: Int = 15
    val ALLOWED_POSE_TIMERS_SEC: Set<Int> = setOf(0, 10, 15, 20)

    const val DEFAULT_LIVES: Int = 1
    val ALLOWED_LIVES: Set<Int> = setOf(1, 2, 3)

    const val MAX_CUSTOM_CARDS: Int = 15
    const val MAX_CUSTOM_CARD_CHARS: Int = 64

    const val KEY_MODE: String = "yg_mode"
    const val KEY_INCLUDE_PHYSICAL_CARDS: String = "yg_physical_cards"
    const val KEY_LIVES_PER_PLAYER: String = "yg_lives"
    const val KEY_POSE_TIMER_SEC: String = "yg_pose_timer_sec"
    const val KEY_CUSTOM_CARDS: String = "yg_custom_cards"
}

/**
 * سه حالت رسمی بازی «یوگی»:
 * - [CLASSIC_ELIMINATION]: هر نوبت ۱ کارت، با ۱ خطا حذف می‌شوی؛ آخرین نفر برنده است.
 * - [GURU_DOUBLE]: هر نوبت ۲ کارت همزمان کشیده می‌شود برای هرج‌ومرج خنده‌دار!
 * - [PARTY_LIVES]: هر بازیکن ۲ یا ۳ جان دارد؛ در خطا فقط جدیدترین کارت حذف می‌شود تا بازی ادامه یابد.
 */
enum class YogiMode(
    val wireCode: String,
    val titleFa: String,
    val subtitleFa: String,
    val cardsPerTurn: Int,
    val defaultLives: Int
) {
    CLASSIC_ELIMINATION(
        wireCode = "classic",
        titleFa = "کلاسیک حذفی",
        subtitleFa = "هر نوبت ۱ کارت • آخرین نفر برنده",
        cardsPerTurn = 1,
        defaultLives = 1
    ),
    GURU_DOUBLE(
        wireCode = "guru",
        titleFa = "حرفه‌ای / گورو",
        subtitleFa = "هر نوبت ۲ کارت هم‌زمان!",
        cardsPerTurn = 2,
        defaultLives = 1
    ),
    PARTY_LIVES(
        wireCode = "party_lives",
        titleFa = "دورهمی چندجانه",
        subtitleFa = "۲ یا ۳ جان • حذف جدیدترین کارت در خطا",
        cardsPerTurn = 1,
        defaultLives = 2
    );

    companion object {
        fun fromWireCode(code: String?): YogiMode? =
            entries.firstOrNull { it.wireCode == code }
    }
}

data class YogiConfig(
    val mode: YogiMode = YogiMode.CLASSIC_ELIMINATION,
    val includePhysicalCardChallenges: Boolean = false,
    val livesPerPlayer: Int = mode.defaultLives,
    val poseAdoptTimerSeconds: Int = YogiConstants.DEFAULT_POSE_TIMER_SEC,
    val customCards: List<YogiCustomCardSpec> = emptyList()
) {
    val poseAdoptTimerMs: Long?
        get() = if (poseAdoptTimerSeconds > 0) poseAdoptTimerSeconds * 1_000L else null

    fun sanitizedCustomCards(): List<YogiCustomCardSpec> =
        customCards.mapNotNull { spec ->
            val cleaned = spec.titleFa.replace('\r', ' ').replace('\n', ' ').replace('|', ' ').trim()
            cleaned.takeIf { it.isNotEmpty() }?.let {
                spec.copy(titleFa = it.take(YogiConstants.MAX_CUSTOM_CARD_CHARS))
            }
        }.take(YogiConstants.MAX_CUSTOM_CARDS)

    fun validate(playerCount: Int): ConfigValidationResult {
        val errors = mutableListOf<String>()
        if (playerCount !in YogiConstants.MIN_PLAYERS..YogiConstants.MAX_PLAYERS) {
            errors += "بازی «یوگی» برای ${PersianDigits.format(YogiConstants.MIN_PLAYERS)} تا ${PersianDigits.format(YogiConstants.MAX_PLAYERS)} بازیکن طراحی شده است."
        }
        if (livesPerPlayer !in YogiConstants.ALLOWED_LIVES) {
            errors += "تعداد جان هر بازیکن باید ۱، ۲ یا ۳ باشد."
        }
        if (poseAdoptTimerSeconds !in YogiConstants.ALLOWED_POSE_TIMERS_SEC) {
            errors += "زمان اجرای حرکت باید ۱۰، ۱۵، ۲۰ ثانیه یا بدون تایمر باشد."
        }
        if (customCards.size > YogiConstants.MAX_CUSTOM_CARDS) {
            errors += "حداکثر ${PersianDigits.format(YogiConstants.MAX_CUSTOM_CARDS)} کارت سفارشی مجاز است."
        }
        if (customCards.any { it.titleFa.trim().isEmpty() }) {
            errors += "متن کارت سفارشی نمی‌تواند خالی باشد."
        }
        if (customCards.any { it.titleFa.trim().length > YogiConstants.MAX_CUSTOM_CARD_CHARS }) {
            errors += "طول هر کارت سفارشی حداکثر ${PersianDigits.format(YogiConstants.MAX_CUSTOM_CARD_CHARS)} نویسه است."
        }
        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }

    fun toRawConfigMap(): Map<String, String> = mapOf(
        YogiConstants.KEY_MODE to mode.wireCode,
        YogiConstants.KEY_INCLUDE_PHYSICAL_CARDS to includePhysicalCardChallenges.toString(),
        YogiConstants.KEY_LIVES_PER_PLAYER to livesPerPlayer.toString(),
        YogiConstants.KEY_POSE_TIMER_SEC to poseAdoptTimerSeconds.toString(),
        YogiConstants.KEY_CUSTOM_CARDS to sanitizedCustomCards().joinToString("\n") { spec ->
            "${spec.color.wireCode}|${if (spec.requiresPhysicalCard) "1" else "0"}|${spec.titleFa}"
        }
    )

    companion object {
        fun fromRawConfigMap(raw: Map<String, String>): Result<YogiConfig> = runCatching {
            val mode = raw[YogiConstants.KEY_MODE]
                ?.let { YogiMode.fromWireCode(it.trim()) }
                ?: YogiMode.CLASSIC_ELIMINATION
            val includePhysical = raw[YogiConstants.KEY_INCLUDE_PHYSICAL_CARDS]
                ?.trim()?.lowercase()?.toBooleanStrictOrNull()
                ?: false
            val lives = raw[YogiConstants.KEY_LIVES_PER_PLAYER]?.trim()?.toInt()
                ?: mode.defaultLives
            val timerSec = raw[YogiConstants.KEY_POSE_TIMER_SEC]?.trim()?.toInt()
                ?: YogiConstants.DEFAULT_POSE_TIMER_SEC
            val customRaw = raw[YogiConstants.KEY_CUSTOM_CARDS].orEmpty()
            val customList = if (customRaw.isBlank()) {
                emptyList()
            } else {
                customRaw.split('\n').mapNotNull { line ->
                    val trimmed = line.trim()
                    if (trimmed.isEmpty()) return@mapNotNull null
                    val parts = trimmed.split('|', limit = 3)
                    if (parts.size == 3) {
                        val color = YogiCardColor.fromWireCode(parts[0]) ?: YogiCardColor.GREEN
                        val physical = parts[1] == "1"
                        val title = parts[2].trim()
                        if (title.isEmpty()) null else YogiCustomCardSpec(title, color, physical)
                    } else {
                        YogiCustomCardSpec(titleFa = trimmed)
                    }
                }
            }
            YogiConfig(
                mode = mode,
                includePhysicalCardChallenges = includePhysical,
                livesPerPlayer = lives,
                poseAdoptTimerSeconds = timerSec,
                customCards = customList
            )
        }
    }
}

enum class YogiPhase {
    TURN_DRAW,
    POSE_ADOPT,
    VIOLATION_REVIEW,
    SUDDEN_DEATH_HOLD,
    MATCH_FINISHED
}

enum class YogiViolationReason(
    val wireCode: String,
    val titleFa: String
) {
    POSE_BROKEN("pose_broken", "شکستن وضعیت حرکتی"),
    TIMER_EXPIRED("timer_expired", "اتمام مهلت اجرای حرکت"),
    SELF_FORFEIT("self_forfeit", "انصراف بازیکن از نگه داشتن وضعیت");

    companion object {
        fun fromWireCode(code: String?): YogiViolationReason =
            entries.firstOrNull { it.wireCode == code } ?: POSE_BROKEN
    }
}

data class YogiPendingViolation(
    val targetPlayerId: PlayerId,
    val reporterPlayerId: PlayerId?,
    val reason: YogiViolationReason,
    val returnPhase: YogiPhase,
    val reportedAtLogicalMs: Long
)

enum class YogiFinishReason(val titleFa: String) {
    LAST_SURVIVOR("آخرین بازیکن پایدار قهرمان یوگی شد!"),
    SHARED_ENDURANCE_VICTORY("همه بازماندگان در چالش پایداری مشترک پیروز شدند!"),
    INSUFFICIENT_ACTIVE_PLAYERS("کمتر از ۲ بازیکن فعال در اتاق باقی ماند."),
    EARLY_TERMINATION("بازی با رأی بازیکنان زودتر به پایان رسید.")
}

/**
 * وضعیت کامل، قطعی و تغییرناپذیر (Immutable) یک مسابقه «یوگی».
 */
data class YogiMatchState(
    val matchId: String,
    val config: YogiConfig,
    val phase: YogiPhase,
    val participants: Map<PlayerId, GameParticipantSnapshot>,
    val turnOrder: List<PlayerId>,
    val currentTurnPlayerId: PlayerId?,
    val deckRemaining: List<YogiCard>,
    val pendingDrawnCards: List<YogiCard> = emptyList(),
    val activeConstraintsByPlayer: Map<PlayerId, List<YogiCard>>,
    val livesRemainingByPlayer: Map<PlayerId, Int>,
    val eliminatedOrder: List<PlayerId> = emptyList(),
    val maxConstraintsHeldByPlayer: Map<PlayerId, Int>,
    val turnsSurvivedByPlayer: Map<PlayerId, Int>,
    val pendingViolation: YogiPendingViolation? = null,
    val turnSequenceNumber: Long = 0L,
    val phaseStartedAtLogicalMs: Long? = null,
    val lastEventLogicalMs: Long = 0L,
    val standings: List<PlayerMatchStanding> = emptyList(),
    val endedEarly: Boolean = false,
    val finishReason: YogiFinishReason? = null
) {
    val activePlayerIds: Set<PlayerId>
        get() = participants.values.filter { it.isActive }.mapTo(LinkedHashSet()) { it.playerId }

    val livingPlayerIds: List<PlayerId>
        get() = turnOrder.filter { pid ->
            participants[pid]?.isActive == true &&
                (livesRemainingByPlayer[pid] ?: 0) > 0 &&
                pid !in eliminatedOrder
        }

    fun isPlayerEliminated(playerId: PlayerId): Boolean =
        (livesRemainingByPlayer[playerId] ?: 0) <= 0 || playerId in eliminatedOrder

    fun constraintsFor(playerId: PlayerId): List<YogiCard> =
        activeConstraintsByPlayer[playerId].orEmpty()

    fun hasAnyReportableConstraint(playerId: PlayerId): Boolean {
        if (isPlayerEliminated(playerId) || participants[playerId]?.isActive != true) return false
        if (constraintsFor(playerId).isNotEmpty()) return true
        return phase == YogiPhase.POSE_ADOPT &&
            currentTurnPlayerId == playerId &&
            pendingDrawnCards.isNotEmpty()
    }

    val winnerPlayerIds: Set<PlayerId>
        get() = standings.filter { it.rank == 1 }.mapTo(LinkedHashSet()) { it.playerId }

    fun remainingPoseAdoptTimeMs(nowMs: Long): Long? {
        val limitMs = config.poseAdoptTimerMs ?: return null
        if (phase != YogiPhase.POSE_ADOPT) return null
        val started = phaseStartedAtLogicalMs ?: return limitMs
        val elapsed = (nowMs - started).coerceAtLeast(0L)
        return (limitMs - elapsed).coerceAtLeast(0L)
    }
}
