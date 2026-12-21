package com.example.session.games.lifecycle

import com.example.domain.model.GameAnimationSpeed

/**
 * Shared bot turn pacing helper for card games (`Uno`, `HaftKhabis`, `ChaharBarg`).
 *
 * Pure and stateless — safe to call from any actor-confined lifecycle driver.
 */
internal object CardGameBotPacing {
    fun delayAfterMoveMs(
        speed: GameAnimationSpeed,
        isWaveOpening: Boolean,
        previousMoveWasCapture: Boolean
    ): Long = when {
        isWaveOpening -> speed.botDelayAfterWaveDealMs()
        previousMoveWasCapture -> speed.botDelayAfterCaptureMs()
        else -> speed.botDelayAfterDropMs()
    }
}
