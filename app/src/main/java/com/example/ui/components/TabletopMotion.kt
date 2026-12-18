package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * درخشش ملایم و کم‌مصرف برای نشان‌گر نوبت فعال بازیکن بدون جابه‌جایی چیدمان.
 * وقتی `isTurn == false` باشد هیچ Transition فعالی نگه داشته نمی‌شود.
 */
fun Modifier.activeTurnGlow(
    isTurn: Boolean,
    glowColor: Color,
    cornerRadius: Dp = 14.dp
): Modifier {
    if (!isTurn) return this
    return composed {
        val transition = rememberInfiniteTransition(label = "turn_glow")
        val pulseAlpha by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "turn_glow_alpha"
        )
        drawBehind {
            val radiusPx = cornerRadius.toPx()
            drawRoundRect(
                color = glowColor.copy(alpha = pulseAlpha * 0.35f),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 6.dp.toPx())
            )
        }
    }
}

/**
 * انتقال نرم برای تغییر کارت روی میز بازی.
 */
@Composable
fun <T> AnimatedTabletopCard(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    AnimatedContent(
        targetState = targetState,
        transitionSpec = {
            (fadeIn(animationSpec = tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(180)))
                .togetherWith(fadeOut(animationSpec = tween(140)))
        },
        modifier = modifier,
        label = "tabletop_card_transition"
    ) { state ->
        content(state)
    }
}

private data class ConfettiParticle(
    val startXFraction: Float,
    val angleRad: Float,
    val speed: Float,
    val radiusDp: Float,
    val color: Color
)

/**
 * جشن بصری کوتاه (۲٫۵ ثانیه) در پایان مسابقه با مصرف باتری نزدیک به صفر؛
 * کاملاً غیرمسدودکننده است تا کلیک روی دکمه‌های صفحه نتایج بدون اختلال انجام شود.
 */
@Composable
fun VictoryCelebrationOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2_400, easing = FastOutSlowInEasing)
        )
    }

    val particles = remember {
        val palette = listOf(
            Color(0xFFD99B26),
            Color(0xFF0F8B8D),
            Color(0xFF1F9D55),
            Color(0xFFD94F3D),
            Color(0xFF5E35B1)
        )
        List(28) { idx ->
            val fraction = (idx + 1) / 29f
            val angle = (-1.15f + (idx % 9) * 0.28f)
            ConfettiParticle(
                startXFraction = fraction,
                angleRad = angle,
                speed = 0.55f + (idx % 5) * 0.14f,
                radiusDp = 3.5f + (idx % 3) * 1.5f,
                color = palette[idx % palette.size]
            )
        }
    }

    val t = progress.value
    if (t >= 1f) return
    val fadeAlpha = if (t > 0.72f) ((1f - t) / 0.28f).coerceIn(0f, 1f) else 1f

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("victory_celebration_overlay")
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        particles.forEach { p ->
            val originX = w * p.startXFraction
            val dx = sin(p.angleRad) * w * 0.18f * t * p.speed
            val dy = (cos(p.angleRad) * 0.15f * h * t) + (h * 0.55f * t * p.speed)
            val x = originX + dx
            val y = (h * 0.08f) + dy
            if (y in 0f..h) {
                drawCircle(
                    color = p.color.copy(alpha = fadeAlpha * 0.85f),
                    radius = p.radiusDp.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
    }
}
