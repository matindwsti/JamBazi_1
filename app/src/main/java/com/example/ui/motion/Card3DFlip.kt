package com.example.ui.motion

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

/**
 * Smooth 3D perspective card flip (`rotationY` from `0f` to `180f` with `cameraDistance = 12f * density`).
 * Cleanly swaps [backContent] and [frontContent] at `90f` with a subtle dynamic lift and shadow.
 */
@Composable
fun Card3DFlip(
    isFaceUp: Boolean,
    frontContent: @Composable BoxScope.() -> Unit,
    backContent: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    flipDurationMs: Int = 420
) {
    val density = LocalDensity.current.density
    val rotation by animateFloatAsState(
        targetValue = if (isFaceUp) 180f else 0f,
        animationSpec = tween(durationMillis = flipDurationMs, easing = FastOutSlowInEasing),
        label = "card_3d_flip_rotation"
    )
    // Lift peak occurs right at 90 degrees mid-flip
    val midFlipFactor = sin(Math.toRadians(rotation.toDouble())).toFloat().let(::abs)
    val flipScale = 1f + midFlipFactor * 0.08f
    val dynamicElevation = (4f + midFlipFactor * 14f) * density

    Box(
        modifier = modifier.graphicsLayer {
            rotationY = rotation
            scaleX = flipScale
            scaleY = flipScale
            shadowElevation = dynamicElevation
            cameraDistance = 12f * density
        },
        contentAlignment = Alignment.Center
    ) {
        if (rotation <= 90f) {
            backContent()
        } else {
            Box(
                modifier = Modifier.graphicsLayer {
                    rotationY = 180f
                },
                contentAlignment = Alignment.Center,
                content = frontContent
            )
        }
    }
}

/**
 * Spring hover/selection lift + subtle play arc for cards in a player's hand so selected or
 * played cards glide smoothly instead of snapping abruptly.
 */
fun Modifier.cardPlayArc(
    isSelected: Boolean,
    isPlayingToTable: Boolean = false,
    liftOffset: Dp = (-18).dp,
    playTravelY: Dp = (-120).dp,
    tiltDegrees: Float = 0f
): Modifier = composed {
    val density = LocalDensity.current.density
    val targetOffsetY = when {
        isPlayingToTable -> playTravelY
        isSelected -> liftOffset
        else -> 0.dp
    }
    val offsetY by animateDpAsState(
        targetValue = targetOffsetY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "card_play_arc_y"
    )
    val scale by animateFloatAsState(
        targetValue = when {
            isPlayingToTable -> 1.08f
            isSelected -> 1.05f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "card_play_arc_scale"
    )
    val rotationZ by animateFloatAsState(
        targetValue = if (isPlayingToTable) tiltDegrees * 0.4f else tiltDegrees,
        animationSpec = tween(durationMillis = 220),
        label = "card_play_arc_rot"
    )

    graphicsLayer {
        translationY = offsetY.toPx()
        scaleX = scale
        scaleY = scale
        this.rotationZ = rotationZ
        shadowElevation = if (isSelected || isPlayingToTable) 10f * density else 2f * density
    }
}
