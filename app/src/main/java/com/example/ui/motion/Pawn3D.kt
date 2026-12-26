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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * تابع مشترک رسم مهره سه‌بعدی خراطی‌شده و براق (اکریلیک/چوب صیقلی) روی Canvas،
 * قابل استفاده هم در کامپوننت [Pawn3D] و هم مستقیماً روی تخته‌های منچ و مار و پله.
 *
 * @param baseCenter نقطه مرکز پایه مهره روی سطح تخته.
 * @param pawnSize اندازه کل مربع مهره (ارتفاع و عرض).
 */
fun DrawScope.drawTurnedPawn3D(
    baseCenter: Offset,
    pawnSize: Float,
    color: Color,
    highlightBorder: Boolean = false,
    haloPulseScale: Float = 1f,
    liftPx: Float = 0f,
    shadowScale: Float = 1f,
    shadowAlpha: Float = 0.38f
) {
    val deepShadow = lerp(color, Color.Black, 0.52f)
    val darker = lerp(color, Color.Black, 0.34f)
    val midBright = lerp(color, Color.White, 0.28f)
    val specular = lerp(color, Color.White, 0.72f)

    val groundY = baseCenter.y
    val cx = baseCenter.x
    val h = pawnSize
    val w = pawnSize

    // ۱. سایه تماس بیضوی نرم زیر مهره (روی سطح میز باقی می‌ماند وقتی مهره می‌پرد)
    val shW = w * 0.68f * shadowScale
    val shH = h * 0.20f * shadowScale
    val shCenter = Offset(cx + w * 0.03f, groundY + h * 0.015f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = shadowAlpha), Color.Black.copy(alpha = shadowAlpha * 0.45f), Color.Transparent),
            center = shCenter,
            radius = (shW * 0.60f).coerceAtLeast(1f)
        ),
        topLeft = Offset(shCenter.x - shW / 2f, shCenter.y - shH / 2f),
        size = Size(shW, shH)
    )

    // ۲. هاله طلایی درخشان دور مهره‌های فعال یا قابل انتخاب
    if (highlightBorder) {
        val haloW = w * 0.88f * haloPulseScale
        val haloH = h * 0.26f * haloPulseScale
        drawOval(
            color = Color(0xFFFACC15).copy(alpha = 0.38f),
            topLeft = Offset(cx - haloW / 2f, groundY - haloH * 0.52f),
            size = Size(haloW, haloH)
        )
        drawOval(
            color = Color(0xFFFEF08A).copy(alpha = 0.94f),
            topLeft = Offset(cx - haloW * 0.46f, groundY - haloH * 0.48f),
            size = Size(haloW * 0.92f, haloH * 0.92f),
            style = Stroke(width = (w * 0.055f).coerceAtLeast(1.8f))
        )
    }

    // مختصات عمودی بدنه پس از اعمال ارتفاع پرش
    val footY = groundY - liftPx

    // ۳. حلقه پایه پهن لبه‌تراش‌شده (ضخامت جانبی تیره + سطح منحنی استوانه‌ای)
    val baseW = w * 0.66f
    val baseH = h * 0.19f
    val baseTopY = footY - baseH * 0.72f
    val skirtOffset = h * 0.048f

    // دیواره زیرین تیره پایه (اثر لبه‌تراش)
    drawOval(
        brush = Brush.horizontalGradient(
            colors = listOf(deepShadow, darker, deepShadow),
            startX = cx - baseW / 2f,
            endX = cx + baseW / 2f
        ),
        topLeft = Offset(cx - baseW / 2f, baseTopY + skirtOffset),
        size = Size(baseW, baseH)
    )
    // سطح براق بالایی پایه
    drawOval(
        brush = Brush.horizontalGradient(
            colors = listOf(darker, midBright, color, darker, deepShadow),
            startX = cx - baseW / 2f,
            endX = cx + baseW / 2f
        ),
        topLeft = Offset(cx - baseW / 2f, baseTopY),
        size = Size(baseW, baseH)
    )
    // لبه نورانی بالا-چپ پایه
    drawOval(
        color = Color.White.copy(alpha = 0.48f),
        topLeft = Offset(cx - baseW * 0.48f, baseTopY + baseH * 0.05f),
        size = Size(baseW * 0.96f, baseH * 0.88f),
        style = Stroke(width = (w * 0.022f).coerceAtLeast(0.8f))
    )

    // ۴. بدنه باریک و خمیده خراطی‌شده با سایه‌روشن استوانه‌ای واقعی
    val neckY = footY - h * 0.50f
    val bodyBaseY = footY - h * 0.09f
    val bodyBaseHalfW = w * 0.27f
    val bodyNeckHalfW = w * 0.095f

    val bodyPath = Path().apply {
        moveTo(cx - bodyBaseHalfW, bodyBaseY)
        cubicTo(
            cx - w * 0.19f, footY - h * 0.24f,
            cx - w * 0.115f, footY - h * 0.39f,
            cx - bodyNeckHalfW, neckY
        )
        lineTo(cx + bodyNeckHalfW, neckY)
        cubicTo(
            cx + w * 0.115f, footY - h * 0.39f,
            cx + w * 0.19f, footY - h * 0.24f,
            cx + bodyBaseHalfW, bodyBaseY
        )
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.horizontalGradient(
            colors = listOf(darker, midBright, color, darker, deepShadow),
            startX = cx - bodyBaseHalfW,
            endX = cx + bodyBaseHalfW
        )
    )
    // سایه تماس ملایم روی گلوگاه از سر و طوق
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.30f), Color.Transparent, Color.Black.copy(alpha = 0.14f)),
            startY = neckY,
            endY = bodyBaseY
        )
    )
    drawPath(
        path = bodyPath,
        color = deepShadow.copy(alpha = 0.48f),
        style = Stroke(width = (w * 0.02f).coerceAtLeast(0.75f), join = StrokeJoin.Round)
    )

    // نوار انعکاس نور عمودی صیقلی روی سمت چپ بدنه
    val shinePath = Path().apply {
        moveTo(cx - w * 0.145f, bodyBaseY - h * 0.04f)
        cubicTo(
            cx - w * 0.11f, footY - h * 0.26f,
            cx - w * 0.075f, footY - h * 0.39f,
            cx - w * 0.055f, neckY + h * 0.04f
        )
        lineTo(cx - w * 0.018f, neckY + h * 0.04f)
        cubicTo(
            cx - w * 0.032f, footY - h * 0.39f,
            cx - w * 0.055f, footY - h * 0.26f,
            cx - w * 0.078f, bodyBaseY - h * 0.04f
        )
        close()
    }
    drawPath(path = shinePath, color = Color.White.copy(alpha = 0.50f))

    // ۵. طوق گردنی تراش‌خورده زیر سر مهره
    val collarW = w * 0.30f
    val collarH = h * 0.072f
    drawOval(
        brush = Brush.horizontalGradient(
            colors = listOf(darker, specular, midBright, darker),
            startX = cx - collarW / 2f,
            endX = cx + collarW / 2f
        ),
        topLeft = Offset(cx - collarW / 2f, neckY - collarH * 0.42f),
        size = Size(collarW, collarH)
    )
    drawOval(
        color = deepShadow.copy(alpha = 0.5f),
        topLeft = Offset(cx - collarW / 2f, neckY - collarH * 0.42f),
        size = Size(collarW, collarH),
        style = Stroke(width = (w * 0.018f).coerceAtLeast(0.7f))
    )

    // ۶. سر کروی براق مهره با بازتاب نور استودیویی بالا-چپ و لبه برگشت نور
    val headRadius = w * 0.205f
    val headCenter = Offset(cx, neckY - headRadius * 0.72f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                specular,
                color,
                darker,
                deepShadow
            ),
            center = Offset(headCenter.x - headRadius * 0.34f, headCenter.y - headRadius * 0.36f),
            radius = headRadius * 1.72f
        ),
        radius = headRadius,
        center = headCenter
    )
    drawCircle(
        color = deepShadow.copy(alpha = 0.55f),
        radius = headRadius,
        center = headCenter,
        style = Stroke(width = (w * 0.022f).coerceAtLeast(0.8f))
    )
    // لکه براق شیشه‌ای بالا-چپ سر مهره
    drawOval(
        color = Color.White.copy(alpha = 0.86f),
        topLeft = Offset(headCenter.x - headRadius * 0.54f, headCenter.y - headRadius * 0.62f),
        size = Size(headRadius * 0.50f, headRadius * 0.32f)
    )
    // بازتاب نور لطیف پایین-راست (rim bounce)
    drawCircle(
        color = midBright.copy(alpha = 0.45f),
        radius = headRadius * 0.16f,
        center = Offset(headCenter.x + headRadius * 0.42f, headCenter.y + headRadius * 0.42f)
    )
}

/**
 * مهره سه‌بعدی خراطی‌شده و براق (اکریلیک/چوب صیقلی) قابل استفاده در نوار بازیکن و تخته بازی.
 */
@Composable
fun Pawn3D(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    highlightBorder: Boolean = false,
    haloPulseScale: Float = 1f
) {
    Canvas(modifier = modifier.size(size)) {
        drawTurnedPawn3D(
            baseCenter = Offset(this.size.width / 2f, this.size.height * 0.88f),
            pawnSize = this.size.minDimension,
            color = color,
            highlightBorder = highlightBorder,
            haloPulseScale = haloPulseScale
        )
    }
}

/**
 * حلقه موجی درحال گسترش زیر مهره هنگام فرود روی هر خانه.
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
        if (GamePacingConfig.instantForTests) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 360, easing = LinearEasing))
    }
    if (progress.value < 0.99f) {
        Canvas(modifier = modifier) {
            val radius = maxRadiusPx * (0.25f + 0.75f * progress.value)
            val alpha = (1f - progress.value).coerceIn(0f, 1f) * 0.75f
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = radius,
                center = center,
                style = Stroke(width = 3.5f * (1f - progress.value * 0.55f))
            )
        }
    }
}

/**
 * انیمیشن جهش پله‌به‌پله مهره [Pawn3D] روی لیستی از مختصات پیکسل با قوس سهمی،
 * لرزش ظریف فشردگی هنگام فرود و حلقه موج [TileImpactRipple].
 */
@Composable
fun AnimatedHoppingPawn(
    pathPointsPx: List<Offset>,
    color: Color,
    modifier: Modifier = Modifier,
    pawnSize: Dp = 36.dp,
    jumpHeightPx: Float = 26f,
    stepDurationMs: Int = 260,
    highlightBorder: Boolean = false,
    onStepLanded: ((stepIndex: Int) -> Unit)? = null,
    onFinished: (() -> Unit)? = null
) {
    if (pathPointsPx.isEmpty()) return

    var currentOffset by remember { mutableStateOf(pathPointsPx.first()) }
    var rippleTrigger by remember { mutableStateOf<Int?>(null) }
    var squashScaleX by remember { mutableFloatStateOf(1f) }
    var squashScaleY by remember { mutableFloatStateOf(1f) }
    val hopProgress = remember { Animatable(0f) }

    LaunchedEffect(pathPointsPx) {
        if (pathPointsPx.size == 1 || GamePacingConfig.instantForTests || stepDurationMs <= 0) {
            currentOffset = pathPointsPx.last()
            squashScaleX = 1f
            squashScaleY = 1f
            onFinished?.invoke()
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
                // کشیدگی ملایم در اوج و فشردگی سریع در لحظه فرود بدون افزودن تاخیر اضافی
                val landSquash = if (t > 0.84f) {
                    val u = (t - 0.84f) / 0.16f
                    sin(u * PI).toFloat() * 0.18f
                } else {
                    -sin(t * PI).toFloat() * 0.06f
                }
                squashScaleX = 1f + landSquash
                squashScaleY = 1f - landSquash
            }
            squashScaleX = 1f
            squashScaleY = 1f
            rippleTrigger = i
            onStepLanded?.invoke(i)
            from = to
            currentOffset = to
        }
        onFinished?.invoke()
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
                    scaleX = squashScaleX
                    scaleY = squashScaleY
                }
        )
    }
}
