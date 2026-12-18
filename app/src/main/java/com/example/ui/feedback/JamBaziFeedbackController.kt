package com.example.ui.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.R
import java.util.EnumMap

/**
 * افکت‌های صوتی کوتاه و سبک گیم‌پلی «جمع‌بازی».
 */
enum class JamBaziSoundEffect {
    CARD_PLAY,
    TURN_ALERT,
    WIN,
    PENALTY
}

/**
 * کنترلر سبک صدا (`SoundPool`) و بازخورد لمسی (`Haptics`) که مستقیماً به ترجیحات
 * `soundEffectsEnabled` و `hapticsEnabled` در DataStore متصل است.
 */
class JamBaziFeedbackController(context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    private var soundPool: SoundPool? = null
    private val soundIds = EnumMap<JamBaziSoundEffect, Int>(JamBaziSoundEffect::class.java)
    private var initialized: Boolean = false

    @Synchronized
    private fun ensureSoundPoolInitialized() {
        if (initialized) return
        initialized = true
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(attrs)
                .build()
            soundPool = pool
            soundIds[JamBaziSoundEffect.CARD_PLAY] = pool.load(appContext, R.raw.sfx_card_play, 1)
            soundIds[JamBaziSoundEffect.TURN_ALERT] = pool.load(appContext, R.raw.sfx_turn_alert, 1)
            soundIds[JamBaziSoundEffect.WIN] = pool.load(appContext, R.raw.sfx_win, 1)
            soundIds[JamBaziSoundEffect.PENALTY] = pool.load(appContext, R.raw.sfx_penalty, 1)
        }
    }

    fun playCue(
        effect: JamBaziSoundEffect,
        view: View? = null,
        strongHaptic: Boolean = false
    ) {
        if (soundEnabled) {
            ensureSoundPoolInitialized()
            val id = soundIds[effect]
            if (id != null && id > 0) {
                runCatching {
                    soundPool?.play(id, 0.7f, 0.7f, 1, 0, 1.0f)
                }
            }
        }
        if (hapticsEnabled && view != null) {
            runCatching {
                val flag = if (strongHaptic) {
                    HapticFeedbackConstants.LONG_PRESS
                } else {
                    HapticFeedbackConstants.KEYBOARD_TAP
                }
                view.performHapticFeedback(flag)
            }
        }
    }

    fun triggerHapticOnly(view: View?, strong: Boolean = false) {
        if (!hapticsEnabled || view == null) return
        runCatching {
            val flag = if (strong) {
                HapticFeedbackConstants.LONG_PRESS
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            }
            view.performHapticFeedback(flag)
        }
    }

    @Synchronized
    fun release() {
        runCatching { soundPool?.release() }
        soundPool = null
        soundIds.clear()
        initialized = false
    }
}

val LocalJamBaziFeedback = staticCompositionLocalOf<JamBaziFeedbackController?> { null }
