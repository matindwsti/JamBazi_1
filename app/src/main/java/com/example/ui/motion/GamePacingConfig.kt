package com.example.ui.motion

import com.example.domain.model.GameAnimationSpeed

/**
 * پیکربندی سراسری ریتم بازی، انیمیشن‌ها و مکث ربات‌ها در کل برنامه (Phase 51).
 *
 * مقداردهی‌ها به‌گونه‌ای تنظیم شده‌اند که حتی روی سرعت «متعادل» تمام حرکت‌های تاس،
 * پرش مهره‌ها، بالا رفتن از پله، سر خوردن از مار و چرخش کارت‌ها کاملاً خوانا و خوش‌ریتم باشند.
 * در تست‌های واحد می‌توان از [instantForTests] = `true` برای اجرای آنی و قطعی استفاده کرد.
 */
object GamePacingConfig {

    /**
     * پرچم مخصوص تست‌های واحد/Robolectric جهت حذف تاخیرهای انیمیشن UI.
     */
    @Volatile
    var instantForTests: Boolean = false

    /**
     * پروفایل کامل زمان‌بندی بر اساس تنظیم سرعت فعلی کاربر.
     */
    data class Profile(
        val speed: GameAnimationSpeed,
        val botBaseThinkDelayMs: Long,
        val botPostActionPauseMs: Long,
        val diceRollDurationMs: Int,
        val diceSettleHoldMs: Long,
        val pawnHopPerTileMs: Int,
        val ladderClimbMs: Int,
        val snakeSlideMs: Int,
        val cardFlyMs: Int,
        val trickTablePauseMs: Long,
        val trickSweepMs: Int,
        val boardSpecialCuePauseMs: Long,
        val captureArcMs: Int
    )

    fun forSpeed(speed: GameAnimationSpeed): Profile = Profile(
        speed = speed,
        botBaseThinkDelayMs = botBaseThinkDelayMs(speed),
        botPostActionPauseMs = botPostActionPauseMs(speed),
        diceRollDurationMs = diceRollDurationMs(speed),
        diceSettleHoldMs = diceSettleHoldMs(),
        pawnHopPerTileMs = pawnHopPerTileMs(speed),
        ladderClimbMs = ladderClimbMs(speed),
        snakeSlideMs = snakeSlideMs(speed),
        cardFlyMs = cardFlyMs(speed),
        trickTablePauseMs = trickTablePauseMs(),
        trickSweepMs = trickSweepMs(),
        boardSpecialCuePauseMs = boardSpecialCuePauseMs(),
        captureArcMs = captureArcMs(speed)
    )

    fun botBaseThinkDelayMs(speed: GameAnimationSpeed): Long =
        if (instantForTests) 0L else when (speed) {
            GameAnimationSpeed.SLOW -> 1_800L
            GameAnimationSpeed.NORMAL -> 1_150L
            GameAnimationSpeed.FAST -> 650L
        }

    fun botPostActionPauseMs(speed: GameAnimationSpeed): Long =
        if (instantForTests) 0L else when (speed) {
            GameAnimationSpeed.SLOW -> 900L
            GameAnimationSpeed.NORMAL -> 600L
            GameAnimationSpeed.FAST -> 350L
        }

    fun diceRollDurationMs(speed: GameAnimationSpeed): Int =
        if (instantForTests) 0 else when (speed) {
            GameAnimationSpeed.SLOW -> 1_350
            GameAnimationSpeed.NORMAL -> 1_100
            GameAnimationSpeed.FAST -> 750
        }

    fun diceSettleHoldMs(): Long = if (instantForTests) 0L else 480L

    fun pawnHopPerTileMs(speed: GameAnimationSpeed): Int =
        if (instantForTests) 0 else when (speed) {
            GameAnimationSpeed.SLOW -> 360
            GameAnimationSpeed.NORMAL -> 290
            GameAnimationSpeed.FAST -> 200
        }

    fun ladderClimbMs(speed: GameAnimationSpeed): Int =
        if (instantForTests) 0 else when (speed) {
            GameAnimationSpeed.SLOW -> 1_050
            GameAnimationSpeed.NORMAL -> 850
            GameAnimationSpeed.FAST -> 600
        }

    fun snakeSlideMs(speed: GameAnimationSpeed): Int =
        if (instantForTests) 0 else when (speed) {
            GameAnimationSpeed.SLOW -> 1_150
            GameAnimationSpeed.NORMAL -> 950
            GameAnimationSpeed.FAST -> 650
        }

    fun cardFlyMs(speed: GameAnimationSpeed): Int =
        if (instantForTests) 0 else when (speed) {
            GameAnimationSpeed.SLOW -> 560
            GameAnimationSpeed.NORMAL -> 480
            GameAnimationSpeed.FAST -> 320
        }

    fun trickTablePauseMs(): Long = if (instantForTests) 0L else 750L

    fun trickSweepMs(): Int = if (instantForTests) 0 else 550

    /**
     * مکث کوتاه و هیجان‌انگیز پیش از بالا رفتن از پله یا لرزش روی سر مار.
     */
    fun boardSpecialCuePauseMs(): Long = if (instantForTests) 0L else 400L

    /**
     * زمان پرواز کمانی مهره زده‌شده به حیاط شروع در منچ.
     */
    fun captureArcMs(speed: GameAnimationSpeed): Int =
        if (instantForTests) 0 else when (speed) {
            GameAnimationSpeed.SLOW -> 780
            GameAnimationSpeed.NORMAL -> 620
            GameAnimationSpeed.FAST -> 440
        }

    /**
     * زمان مکث ربات پس از انداختن کارت معمولی (هم‌راستا با بازی‌های کارتی).
     */
    fun botDelayAfterDropMs(speed: GameAnimationSpeed): Long =
        botBaseThinkDelayMs(speed) + botPostActionPauseMs(speed)

    /**
     * زمان مکث ربات پس از جمع کردن کارت/تصاحب روی میز.
     */
    fun botDelayAfterCaptureMs(speed: GameAnimationSpeed): Long =
        if (instantForTests) 0L else when (speed) {
            GameAnimationSpeed.SLOW -> 3_400L
            GameAnimationSpeed.NORMAL -> 2_400L
            GameAnimationSpeed.FAST -> 1_500L
        }

    /**
     * زمان مکث ربات پس از پخش دست جدید.
     */
    fun botDelayAfterWaveDealMs(speed: GameAnimationSpeed): Long =
        if (instantForTests) 0L else when (speed) {
            GameAnimationSpeed.SLOW -> 3_600L
            GameAnimationSpeed.NORMAL -> 2_600L
            GameAnimationSpeed.FAST -> 1_600L
        }

    /**
     * زمان‌بندی ربات حکم با حفظ کامل ترتیب و دقت قراردادهای فاز ۲۷.
     */
    fun hokmDelayAfterEventMs(
        speed: GameAnimationSpeed,
        isTrumpSelection: Boolean,
        previousMoveCompletedTrick: Boolean
    ): Long {
        if (instantForTests) return 0L
        return when {
            previousMoveCompletedTrick -> when (speed) {
                GameAnimationSpeed.SLOW -> 3_200L
                GameAnimationSpeed.NORMAL -> 2_400L
                GameAnimationSpeed.FAST -> 1_500L
            }
            isTrumpSelection -> when (speed) {
                GameAnimationSpeed.SLOW -> 2_500L
                GameAnimationSpeed.NORMAL -> 1_900L
                GameAnimationSpeed.FAST -> 1_250L
            }
            else -> when (speed) {
                GameAnimationSpeed.SLOW -> 2_200L
                GameAnimationSpeed.NORMAL -> 1_550L
                GameAnimationSpeed.FAST -> 950L
            }
        }
    }

    /**
     * زمان مکث پیش از جمع شدن دست در بازی‌های کارتی (حکم و چهاربرگ).
     */
    fun trickRevealAndSweepTotalMs(): Int =
        if (instantForTests) 0 else trickTablePauseMs().toInt() + trickSweepMs()

    /**
     * نمایش کارت شانس/خزانه در مونوپولی پس از فرود کامل مهره.
     */
    fun chanceCardDisplayMs(speed: GameAnimationSpeed): Long =
        if (instantForTests) 0L else when (speed) {
            GameAnimationSpeed.SLOW -> 3_000L
            GameAnimationSpeed.NORMAL -> 2_400L
            GameAnimationSpeed.FAST -> 1_700L
        }

    /**
     * تاخیر ربات منچ پیش از تاس ریختن (با در نظر گرفتن حرکت قبلی مهره در صورت نیاز).
     */
    fun menschDelayBeforeRollMs(speed: GameAnimationSpeed): Long =
        botBaseThinkDelayMs(speed)

    /**
     * تاخیر ربات منچ پیش از انتخاب مهره، پس از پایان چرخش و مکث تاس.
     */
    fun menschDelayBeforeMoveMs(speed: GameAnimationSpeed): Long =
        diceRollDurationMs(speed).toLong() + diceSettleHoldMs() + botPostActionPauseMs(speed)
}
