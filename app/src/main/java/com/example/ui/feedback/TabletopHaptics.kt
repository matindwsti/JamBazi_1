package com.example.ui.feedback

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import com.example.ui.session.LocalTabletopHapticsEnabled

/**
 * Tactile haptic helper for tabletop interactions, strictly honoring the user's haptics toggle
 * and guarding Android View/Compose haptic APIs so Robolectric tests remain safe.
 */
@Stable
class TabletopHaptics(
    private val enabled: Boolean,
    private val hapticFeedback: HapticFeedback,
    private val view: View?
) {
    /**
     * Subtle click for selecting a card, tapping a combo suggestion, or drawing a line segment.
     */
    fun lightTap() {
        if (!enabled) return
        runCatching {
            val performed = view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) == true
            if (!performed) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    /**
     * Pronounced celebratory pulse for Sur, Jack Sur, capturing a box, calling UNO, or winning.
     */
    fun accentPulse() {
        if (!enabled) return
        runCatching {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }
}

@Composable
fun rememberTabletopHaptics(
    enabled: Boolean = LocalTabletopHapticsEnabled.current
): TabletopHaptics {
    val hapticFeedback = LocalHapticFeedback.current
    val view = runCatching { LocalView.current }.getOrNull()
    return remember(enabled, hapticFeedback, view) {
        TabletopHaptics(
            enabled = enabled,
            hapticFeedback = hapticFeedback,
            view = view
        )
    }
}
