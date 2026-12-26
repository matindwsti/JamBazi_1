package com.example.ui.motion

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val xFraction: Float,
    val startYFraction: Float,
    val speedY: Float,
    val driftX: Float,
    val spinSpeed: Float,
    val sizePx: Float,
    val color: Color,
    val isCircle: Boolean
)

/**
 * Lightweight 60fps Canvas confetti celebration overlay with gravity, spin, and festive palette.
 */
@Composable
fun ConfettiCannonOverlay(
    active: Boolean,
    modifier: Modifier = Modifier,
    particleCount: Int = 56,
    durationMs: Int = 2600,
    colors: List<Color> = listOf(
        Color(0xFFF59E0B),
        Color(0xFF10B981),
        Color(0xFF3B82F6),
        Color(0xFFEF4444),
        Color(0xFF8B5CF6),
        Color(0xFFEC4899)
    )
) {
    if (!active) return

    val particles = remember(particleCount) {
        val rng = Random(4701)
        List(particleCount) {
            ConfettiParticle(
                xFraction = rng.nextFloat(),
                startYFraction = -0.15f - rng.nextFloat() * 0.35f,
                speedY = 0.85f + rng.nextFloat() * 0.9f,
                driftX = (rng.nextFloat() - 0.5f) * 0.25f,
                spinSpeed = (rng.nextFloat() - 0.5f) * 720f,
                sizePx = 8f + rng.nextFloat() * 10f,
                color = colors[rng.nextInt(colors.size)],
                isCircle = rng.nextBoolean()
            )
        }
    }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(active) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = durationMs, easing = LinearEasing))
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        val fade = if (t > 0.78f) ((1f - t) / 0.22f).coerceIn(0f, 1f) else 1f
        particles.forEach { p ->
            val x = (p.xFraction + p.driftX * t) * size.width
            val y = (p.startYFraction + p.speedY * (t * 0.65f + t * t * 0.7f)) * size.height
            if (y in -30f..(size.height + 30f)) {
                rotate(degrees = p.spinSpeed * t, pivot = Offset(x, y)) {
                    if (p.isCircle) {
                        drawCircle(
                            color = p.color.copy(alpha = fade),
                            radius = p.sizePx * 0.45f,
                            center = Offset(x, y)
                        )
                    } else {
                        drawRect(
                            color = p.color.copy(alpha = fade),
                            topLeft = Offset(x - p.sizePx / 2f, y - p.sizePx / 4f),
                            size = Size(p.sizePx, p.sizePx * 0.5f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Animated rising and fading delta pill (`+۲۰۰ سکه`, `-۶۰ سکه`, `+۱۰ امتیاز`) anchored over events.
 */
@Composable
fun FloatingDeltaPopup(
    text: String,
    trigger: Any?,
    modifier: Modifier = Modifier,
    positive: Boolean = true,
    durationMs: Int = 1100
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger, text) {
        if (trigger == null || text.isBlank()) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = durationMs, easing = FastOutSlowInEasing))
    }

    if (progress.value >= 0.99f || text.isBlank()) return

    val bgColor = if (positive) Color(0xFF059669) else Color(0xFFDC2626)
    val t = progress.value
    val alpha = when {
        t < 0.15f -> t / 0.15f
        t > 0.70f -> ((1f - t) / 0.30f).coerceIn(0f, 1f)
        else -> 1f
    }

    Surface(
        modifier = modifier.graphicsLayer {
            translationY = -t * 72f
            scaleX = if (t < 0.18f) 0.75f + (t / 0.18f) * 0.30f else 1.0f
            scaleY = scaleX
            this.alpha = alpha
        },
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        contentColor = Color.White,
        shadowElevation = 6.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

/**
 * Animated countdown timer bar that shifts emerald -> amber -> crimson and pulses during
 * the final 5 seconds.
 */
@Composable
fun PulsingUrgentTimerBar(
    remainingSeconds: Int,
    totalSeconds: Int,
    modifier: Modifier = Modifier,
    barHeight: Dp = 10.dp
) {
    val safeTotal = totalSeconds.coerceAtLeast(1)
    val fraction = (remainingSeconds.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val isUrgent = remainingSeconds in 1..5

    val targetColor = when {
        fraction > 0.5f -> Color(0xFF10B981) // Emerald
        fraction > 0.25f -> Color(0xFFF59E0B) // Amber
        else -> Color(0xFFEF4444) // Crimson
    }
    val barColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 280),
        label = "timer_bar_color"
    )

    val pulseTransition = rememberInfiniteTransition(label = "timer_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isUrgent) 1.05f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "timer_pulse_scale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .graphicsLayer {
                scaleY = if (isUrgent) pulseScale else 1f
            }
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.14f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillWidth = size.width * fraction
            drawRoundRect(
                color = barColor,
                topLeft = Offset.Zero,
                size = Size(fillWidth, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
        }
    }
}

enum class ImpactBurstStyle {
    WATER_SPLASH,
    EXPLOSION,
    STARBURST
}

/**
 * Animated expanding burst ring + radial droplets/rays for Battleship hits, Dots & Boxes claims,
 * and special Monopoly/board tile events.
 */
@Composable
fun ImpactBurstEffect(
    trigger: Any?,
    style: ImpactBurstStyle = ImpactBurstStyle.STARBURST,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger == null) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
    }

    if (progress.value >= 0.99f) return

    val primaryColor = when (style) {
        ImpactBurstStyle.WATER_SPLASH -> Color(0xFF38BDF8)
        ImpactBurstStyle.EXPLOSION -> Color(0xFFF97316)
        ImpactBurstStyle.STARBURST -> Color(0xFFFACC15)
    }
    val secondaryColor = when (style) {
        ImpactBurstStyle.WATER_SPLASH -> Color(0xFFE0F2FE)
        ImpactBurstStyle.EXPLOSION -> Color(0xFFEF4444)
        ImpactBurstStyle.STARBURST -> Color(0xFFFEF08A)
    }

    Canvas(modifier = modifier.size(size)) {
        val t = progress.value
        val alpha = (1f - t).coerceIn(0f, 1f)
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val maxR = this.size.minDimension / 2f

        // Shockwave ring
        drawCircle(
            color = primaryColor.copy(alpha = alpha * 0.85f),
            radius = maxR * (0.2f + 0.8f * t),
            center = center,
            style = Stroke(width = (10f * (1f - t)).coerceAtLeast(1f))
        )

        // Radial rays / droplets
        val rayCount = 8
        for (i in 0 until rayCount) {
            val angle = (2.0 * Math.PI * i) / rayCount
            val dist = maxR * (0.25f + 0.72f * t)
            val px = center.x + (cos(angle) * dist).toFloat()
            val py = center.y + (sin(angle) * dist).toFloat()
            drawCircle(
                color = secondaryColor.copy(alpha = alpha),
                radius = (7f * (1f - t * 0.7f)).coerceAtLeast(2f),
                center = Offset(px, py)
            )
        }
    }
}
