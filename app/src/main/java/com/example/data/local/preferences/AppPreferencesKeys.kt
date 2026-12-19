package com.example.data.local.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * کلیدهای تایپ‌شده برای تنظیمات سبک و غیرحساس برنامه در DataStore Preferences.
 * هرگز نباید گذرواژه، کلید خصوصی رمزنگاری، راز اتاق یا پاسخ مخفی بازی در این فایل ذخیره شود.
 */
object AppPreferencesKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val TABLETOP_ANIMATIONS_ENABLED = booleanPreferencesKey("tabletop_animations_enabled")
    val GAME_ANIMATION_SPEED = stringPreferencesKey("game_animation_speed")
    val CARD_BACK_STYLE = stringPreferencesKey("card_back_style")
    val CHAHAR_BARG_TABLE_STYLE = stringPreferencesKey("chahar_barg_table_style")
}
