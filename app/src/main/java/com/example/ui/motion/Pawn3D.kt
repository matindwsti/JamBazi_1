package com.example.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Custom Canvas-drawn 3D board-game pawn/meeple silhouette with broad circular base,
 * contact shadow, tapered shaded body, left-side specular highlight, and glossy spherical head.
 */
@Composable
fun Pawn3D(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    highlightBorder: Boolean = false
) {
    val darker = remember(color) {
        Color(
            red = (color.red * 0.58f).coerceIn(0f, 1f),
            green = (color.green * 0.58f).coerceIn(0f, 1f),
            blue = (color.blue * 0.58f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val lighter = remember(color) {
        Color(
            red = (color.red + (1f - color.red) * 0.45f).coerceIn(0f, 1f),
            green = (color.green + (1f - color.green) * 0.45f).coerceIn(0f, 1f),
            blue = (color.blue + (1f - color.blue) * 0.45f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f

        // Contact shadow ellipse beneath base
        drawOval(
            color = Color.Black.copy(alpha = 0.30f),
            topLeft = Offset(w * 0.14f, h * 0.80f),
            size = Size(w * 0.72f, h * 0.18f)
        )

        // Optional active turn halo ring
        if (highlightBorder) {
            drawOval(
                color = Color.White.copy(alpha = 0.9f),
                topLeft = Offset(w * 0.10f, h * 0.74f),
                size = Size(w * 0.80f, h * 0.22f),
                style = Stroke(width = w * 0.055f)
            )
        }

        // Broad circular base cylinder
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(darker, color, lighter, darker),
                startX = w * 0.16f,
                endX = w * 0.84f
            ),
            topLeft = Offset(w * 0.16f, h * 0.70f),
            size = Size(w * 0.68f, h * 0.20f)
        )

        // Tapered pawn body path
        val bodyPath = Path().apply {
            moveTo(cx - w * 0.27f, h * 0.78f)
            quadraticTo(cx - w * 0.14f, h * 0.46f, cx - w * 0.10f, h * 0.36f)
            lineTo(cx + w * 0.10f, h * 0.36f)
            quadraticTo(cx + w * 0.14f, h * 0.46f, cx + w * 0.27f, h * 0.78f)
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
                colors = listOf(lighter, color, darker),
                startY = h * 0.34f,
                endY = h * 0.82f
            )
        )

        // Left-side specular highlight strip on body
        val shinePath = Path().apply {
            moveTo(cx - w * 0.14f, h * 0.72f)
            quadraticTo(cx - w * 0.09f, h * 0.52f, cx - w * 0.06f, h * 0.41f)
            lineTo(cx - w * 0.02f, h * 0.41f)
            quadraticTo(cx - w * 0.04f, h * 0.52f, cx - w * 0.08f, h * 0.72f)
            close()
        }
        drawPath(path = shinePath, color = Color.White.copy(alpha = 0.42f))

        // Collar ring
        drawOval(
            color = lighter.copy(alpha = 0.85f),
            topLeft = Offset(cx - w * 0.14f, h * 0.33f),
            size = Size(w * 0.28f, h * 0.075f)
        )

        // Spherical head with radial 3D shine
        val headCenter = Offset(cx, h * 0.22f)
        val headRadius = w * 0.19f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.95f), lighter, color, darker),
                center = Offset(headCenter.x - headRadius * 0.32f, headCenter.y - headRadius * 0.34f),
                radius = headRadius * 1.65f
            ),
            radius = headRadius,
            center = headCenter
        )
    }
}

/**
 * Expanding ring ripple emitted beneath a pawn upon landing on a tile.
 */
@Composable
fun TileImpactRipple(
    center: Offset,
    color: Color,
    trigger: Any?,
    modifier: Modifier = Modifier,
    maxRadiusPx: Float = 42f
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger == null) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 360, easing = LinearEasing))
    }
    if (progress.value < 0.99f) {
        Canvas(modifier = modifier) {
            val radius = maxRadiusPx * (0.25f + 0.75f * progress.value)
            val alpha = (1f - progress.value).coerceIn(0f, 1f) * 0.7f
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = radius,
                center = center,
                style = Stroke(width = 3.5f * (1f - progress.value * 0.6f))
            )
        }
    }
}

/**
 * Animates a [Pawn3D] hopping step-by-step across a sequence of board coordinates (in px)
 * with a parabolic vertical jump arc (`sin(pi * t)`), subtle squash-and-stretch on landing,
 * and an expanding [TileImpactRipple].
 */
@Composable
fun AnimatedHoppingPawn(
    pathPointsPx: List<Offset>,
    color: Color,
    modifier: Modifier = Modifier,
    pawnSize: Dp = 36.dp,
    jumpHeightPx: Float = 26f,
    stepDurationMs: Int = 220,
    highlightBorder: Boolean = false,
    onStepLanded: ((stepIndex: Int) -> Unit)? = null
) {
    if (pathPointsPx.isEmpty()) return

    var currentOffset by remember { mutableStateOf(pathPointsPx.first()) }
    var rippleTrigger by remember { mutableStateOf<Int?>(null) }
    val hopProgress = remember { Animatable(0f) }
    val squashY = remember { Animatable(1f) }
    val stretchX = remember { Animatable(1f) }

    LaunchedEffect(pathPointsPx) {
        if (pathPointsPx.size == 1) {
            currentOffset = pathPointsPx.first()
            return@LaunchedEffect
        }
        var from = pathPointsPx.first()
        currentOffset = from
        for (i in 1 until pathPointsPx.size) {
            val to = pathPointsPx[i]
            hopProgress.snapTo(0f)
            hopProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = stepDurationMs, easing = LinearEasing)
            ) {
                val t = value
                val x = from.x + (to.x - from.x) * t
                val y = from.y + (to.y - from.y) * t - sin(PI * t).toFloat() * jumpHeightPx
                currentOffset = Offset(x, y)
            }
            // Landing squash-and-stretch + ripple
            rippleTrigger = i
            onStepLanded?.invoke(i)
            squashY.snapTo(0.82f)
            stretchX.snapTo(1.16f)
            squashY.animateTo(1f, tween(110))
            stretchX.animateTo(1f, tween(110))
            from = to
            currentOffset = to
        }
    }

    Box(modifier = modifier) {
        TileImpactRipple(
            center = currentOffset,
            color = color,
            trigger = rippleTrigger
        )
        Pawn3D(
            color = color,
            size = pawnSize,
            highlightBorder = highlightBorder,
            modifier = Modifier
                .offset {
                    IntOffset(
                        currentOffset.x.roundToInt(),
                        currentOffset.y.roundToInt()
                    )
                }
                .graphicsLayer {
                    scaleX = stretchX.value
                    scaleY = squashY.value
                }
        )
    }
}
