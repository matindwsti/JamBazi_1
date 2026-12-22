package com.example.domain.model

import com.example.ui.theme.AppThemeMode

enum class GameAnimationSpeed(
    val wireCode: String,
    val titleFa: String,
    val durationMultiplier: Float
) {
    SLOW("SLOW", "آرام", 1.45f),
    NORMAL("NORMAL", "معمولی", 1.0f),
    FAST("FAST", "تند", 0.62f);

    fun scaleDurationMs(baseMs: Int): Int =
        (baseMs * durationMultiplier).toInt().coerceAtLeast(80)

    fun botDelayAfterDropMs(): Long = when (this) {
        SLOW -> 2300L
        NORMAL -> 1600L
        FAST -> 950L
    }

    fun botDelayAfterCaptureMs(): Long = when (this) {
        SLOW -> 3100L
        NORMAL -> 2300L
        FAST -> 1450L
    }

    fun botDelayAfterWaveDealMs(): Long = when (this) {
        SLOW -> 3300L
        NORMAL -> 2500L
        FAST -> 1550L
    }

    fun botThinkDelayMs(): Long = botDelayAfterDropMs()

    companion object {
        fun fromWireCode(raw: String?): GameAnimationSpeed =
            entries.firstOrNull { it.wireCode == raw } ?: NORMAL
    }
}

enum class CardBackStyle(
    val wireCode: String,
    val titleFa: String
) {
    CLASSIC_RED("CLASSIC_RED", "کلاسیک قرمز"),
    NAVY_SHAMSEH("NAVY_SHAMSEH", "شمسه لاجوردی"),
    PERSIAN_TURQUOISE("PERSIAN_TURQUOISE", "فیروزه‌ای ایرانی"),
    ROYAL_GOLD("ROYAL_GOLD", "طلایی سلطنتی");

    companion object {
        fun fromWireCode(raw: String?): CardBackStyle =
            entries.firstOrNull { it.wireCode == raw } ?: CLASSIC_RED
    }
}

enum class ChaharBargTableStyle(
    val wireCode: String,
    val titleFa: String
) {
    CRIMSON_CARPET("CRIMSON_CARPET", "فرش سنتی لاکی"),
    NAVY_TERMEH("NAVY_TERMEH", "ترمه لاجوردی"),
    VELVET_BURGUNDY("VELVET_BURGUNDY", "مخمل زرشکی"),
    EMERALD_CLASSIC("EMERALD_CLASSIC", "مخمل زمردی کلاسیک");

    companion object {
        fun fromWireCode(raw: String?): ChaharBargTableStyle =
            entries.firstOrNull { it.wireCode == raw } ?: CRIMSON_CARPET
    }
}

/**
 * تنظیمات سطح برنامه که در DataStore Preferences ذخیره می‌شوند.
 * هیچ داده حساس بازی، کلید امنیتی یا راز اتاق در این مدل قرار نمی‌گیرد.
 */
data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val tabletopAnimationsEnabled: Boolean = true,
    val animationSpeed: GameAnimationSpeed = GameAnimationSpeed.NORMAL,
    val cardBackStyle: CardBackStyle = CardBackStyle.CLASSIC_RED,
    val chaharBargTableStyle: ChaharBargTableStyle = ChaharBargTableStyle.CRIMSON_CARPET
)
