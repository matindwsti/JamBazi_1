package com.example.ui.uno

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.ui.theme.UnoBlueVivid
import com.example.ui.theme.UnoGreenVivid
import com.example.ui.theme.UnoOrangeVivid
import com.example.ui.theme.UnoPinkVivid
import com.example.ui.theme.UnoPurpleVivid
import com.example.ui.theme.UnoRedVivid
import com.example.ui.theme.UnoTealVivid
import com.example.ui.theme.UnoYellowVivid

/**
 * لایه پس‌زمینه چندلایه کارت واقعی اونو روی Canvas:
 * گرادیان رنگی عمیق، درخشش مورب لمینت، و بیضی سفید کلاسیک کج با سایه و حاشیه ظریف.
 */
@Composable
internal fun UnoCardLayeredBackdropCanvas(
    cardFill: Color,
    deepBorder: Color,
    ovalFill: Color,
    ovalRim: Color,
    isWild: Boolean,
    isDarkFlipSide: Boolean,
    isDimmed: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // ۱. گرادیان بدنه کارت (از گوشه بالا-چپ روشن‌تر تا پایین-راست عمیق‌تر)
        val bodyBrush = if (isWild && !isDarkFlipSide) {
            Brush.linearGradient(
                colors = listOf(
                    lerp(cardFill, Color(0xFF3A4154), if (isDimmed) 0.1f else 0.45f),
                    cardFill,
                    lerp(cardFill, Color.Black, 0.35f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    lerp(cardFill, Color.White, if (isDimmed) 0.05f else 0.19f),
                    cardFill,
                    lerp(deepBorder, cardFill, 0.25f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        }
        drawRect(brush = bodyBrush)

        // ۲. درخشش مورب ظریف شبیه روکش لمینت کارت‌های فیزیکی
        val glossPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.86f, 0f)
            quadraticTo(w * 0.42f, h * 0.28f, 0f, h * 0.62f)
            close()
        }
        drawPath(
            path = glossPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDimmed) 0.06f else 0.18f),
                    Color.White.copy(alpha = 0f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w * 0.62f, h * 0.45f)
            )
        )

        // ۳. سایه نرم و بیضی کلاسیک کج (-26 درجه)
        val ovalW = w * 0.84f
        val ovalH = h * 0.60f
        val cx = w * 0.5f
        val cy = h * 0.5f
        val ovalRect = Rect(
            left = cx - ovalW / 2f,
            top = cy - ovalH / 2f,
            right = cx + ovalW / 2f,
            bottom = cy + ovalH / 2f
        )
        val strokeW = (minOf(w, h) * 0.028f).coerceIn(1.2f, 3.2f)

        rotate(degrees = -26f, pivot = Offset(cx, cy)) {
            // سایه زیر بیضی
            drawOval(
                color = Color.Black.copy(alpha = if (isDimmed) 0.14f else 0.24f),
                topLeft = Offset(ovalRect.left + w * 0.025f, ovalRect.top + h * 0.025f),
                size = ovalRect.size
            )

            val ovalPath = Path().apply { addOval(ovalRect) }
            if (isWild) {
                drawWildSegmentedOval(
                    ovalRect = ovalRect,
                    ovalPath = ovalPath,
                    isDarkPalette = isDarkFlipSide,
                    isMuted = isDimmed
                )
            } else {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = if (isDarkFlipSide) {
                            listOf(lerp(ovalFill, Color.White, 0.08f), ovalFill)
                        } else {
                            listOf(Color.White, lerp(ovalFill, Color(0xFFEBE4D8), 0.26f))
                        },
                        center = Offset(cx - ovalW * 0.12f, cy - ovalH * 0.15f),
                        radius = ovalW * 0.72f
                    ),
                    topLeft = ovalRect.topLeft,
                    size = ovalRect.size
                )
            }

            // لبه بیرونی بیضی با کنتراست تمیز
            drawOval(
                color = ovalRim,
                topLeft = ovalRect.topLeft,
                size = ovalRect.size,
                style = Stroke(width = strokeW)
            )

            // درخشش داخلی ملایم لبه بالا
            drawArc(
                color = Color.White.copy(alpha = if (isDimmed) 0.10f else 0.36f),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(ovalRect.left + strokeW * 1.4f, ovalRect.top + strokeW * 1.4f),
                size = Size(ovalRect.width - strokeW * 2.8f, ovalRect.height - strokeW * 2.8f),
                style = Stroke(width = strokeW * 0.6f, cap = StrokeCap.Round)
            )
        }

        // ۴. کادر داخلی بسیار ظریف لب‌گرد
        drawRect(
            color = Color.White.copy(alpha = if (isDimmed) 0.12f else 0.28f),
            style = Stroke(width = 1f)
        )
    }
}

private fun DrawScope.drawWildSegmentedOval(
    ovalRect: Rect,
    ovalPath: Path,
    isDarkPalette: Boolean,
    isMuted: Boolean
) {
    val rawColors = if (isDarkPalette) {
        listOf(UnoPinkVivid, UnoTealVivid, UnoOrangeVivid, UnoPurpleVivid)
    } else {
        listOf(UnoRedVivid, UnoBlueVivid, UnoYellowVivid, UnoGreenVivid)
    }
    val mutedMix = Color(0xFF20242F)
    val c1 = if (isMuted) lerp(rawColors[0], mutedMix, 0.52f) else rawColors[0]
    val c2 = if (isMuted) lerp(rawColors[1], mutedMix, 0.52f) else rawColors[1]
    val c3 = if (isMuted) lerp(rawColors[2], mutedMix, 0.52f) else rawColors[2]
    val c4 = if (isMuted) lerp(rawColors[3], mutedMix, 0.52f) else rawColors[3]

    val halfW = ovalRect.width / 2f
    val halfH = ovalRect.height / 2f
    val cx = ovalRect.center.x
    val cy = ovalRect.center.y

    clipPath(ovalPath) {
        drawRect(color = c1, topLeft = ovalRect.topLeft, size = Size(halfW, halfH))
        drawRect(color = c2, topLeft = Offset(cx, ovalRect.top), size = Size(halfW, halfH))
        drawRect(color = c3, topLeft = Offset(ovalRect.left, cy), size = Size(halfW, halfH))
        drawRect(color = c4, topLeft = Offset(cx, cy), size = Size(halfW, halfH))

        // خطوط جداکننده سفید ظریف بین چهار ربع رنگ
        val dividerW = (minOf(ovalRect.width, ovalRect.height) * 0.04f).coerceIn(1f, 2.5f)
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(cx, ovalRect.top),
            end = Offset(cx, ovalRect.bottom),
            strokeWidth = dividerW
        )
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(ovalRect.left, cy),
            end = Offset(ovalRect.right, cy),
            strokeWidth = dividerW
        )
        // درخشش شیشه‌ای روی بیضی چندرنگ
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(cx - ovalRect.width * 0.16f, cy - ovalRect.height * 0.2f),
                radius = ovalRect.width * 0.55f
            ),
            topLeft = ovalRect.topLeft,
            size = ovalRect.size
        )
    }
}

/**
 * آیکون‌های برداری کلاسیک اونو (پرش، تغییر جهت، کشیدن +۲، وحشی +۴، فلیپ، رولت رنگ و...).
 * اگر این تابع برای یک مقدار کارت گلیف برداری نداشته باشد (مثلاً اعداد ۰ تا ۹)، `false` برمی‌گرداند.
 */
internal fun hasUnoCanvasGlyph(value: UnoCardValue): Boolean = when (value) {
    UnoCardValue.SKIP,
    UnoCardValue.REVERSE,
    UnoCardValue.DRAW_ONE,
    UnoCardValue.DRAW_TWO,
    UnoCardValue.DRAW_FOUR,
    UnoCardValue.DRAW_FIVE,
    UnoCardValue.FLIP,
    UnoCardValue.SKIP_EVERYONE,
    UnoCardValue.SKIP_TWO,
    UnoCardValue.DISCARD_ALL,
    UnoCardValue.WILD_DRAW_TWO,
    UnoCardValue.WILD_DRAW_FOUR,
    UnoCardValue.WILD_DRAW_SIX,
    UnoCardValue.WILD_DRAW_TEN,
    UnoCardValue.WILD_REVERSE_DRAW_FOUR,
    UnoCardValue.WILD_TARGETED_DRAW_TWO,
    UnoCardValue.WILD_SKIP,
    UnoCardValue.WILD_REVERSE,
    UnoCardValue.WILD_FORCED_SWAP,
    UnoCardValue.WILD_DRAW_COLOR,
    UnoCardValue.WILD_COLOR_ROULETTE -> true
    else -> false
}

@Composable
internal fun UnoCardCenterVectorGlyph(
    value: UnoCardValue,
    inkColor: Color,
    cardColor: UnoCardColor,
    isDarkFlipSide: Boolean,
    isDimmed: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val minDim = minOf(size.width, size.height)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val shadow = Color.Black.copy(alpha = if (isDimmed) 0.14f else 0.25f)
        val palette = if (isDarkFlipSide) {
            listOf(UnoPinkVivid, UnoTealVivid, UnoOrangeVivid, UnoPurpleVivid)
        } else {
            listOf(UnoRedVivid, UnoBlueVivid, UnoGreenVivid, UnoYellowVivid)
        }

        when (value) {
            UnoCardValue.SKIP, UnoCardValue.WILD_SKIP -> {
                drawSkipGlyph(Offset(cx, cy), minDim * 0.36f, inkColor, shadow)
            }
            UnoCardValue.SKIP_EVERYONE -> {
                drawSkipGlyph(Offset(cx - minDim * 0.08f, cy - minDim * 0.06f), minDim * 0.28f, inkColor.copy(alpha = 0.65f), shadow)
                drawSkipGlyph(Offset(cx + minDim * 0.08f, cy + minDim * 0.06f), minDim * 0.28f, inkColor, shadow)
            }
            UnoCardValue.SKIP_TWO -> {
                drawSkipGlyph(Offset(cx - minDim * 0.1f, cy), minDim * 0.29f, inkColor, shadow)
                drawSkipGlyph(Offset(cx + minDim * 0.15f, cy), minDim * 0.21f, inkColor, shadow)
            }
            UnoCardValue.REVERSE, UnoCardValue.WILD_REVERSE, UnoCardValue.WILD_FORCED_SWAP -> {
                drawReverseArrowsGlyph(Offset(cx, cy), minDim * 0.40f, inkColor, shadow)
            }
            UnoCardValue.FLIP -> {
                drawFlipGlyph(Offset(cx, cy), minDim * 0.36f, inkColor, shadow)
            }
            UnoCardValue.DRAW_ONE -> {
                drawFannedMiniCards(
                    center = Offset(cx, cy),
                    sizeUnit = minDim * 0.56f,
                    colors = listOf(inkColor),
                    isDimmed = isDimmed
                )
            }
            UnoCardValue.DRAW_TWO -> {
                drawFannedMiniCards(
                    center = Offset(cx, cy),
                    sizeUnit = minDim * 0.58f,
                    colors = listOf(
                        lerp(inkColor, Color.Black, 0.12f),
                        inkColor
                    ),
                    isDimmed = isDimmed
                )
            }
            UnoCardValue.DRAW_FOUR, UnoCardValue.DRAW_FIVE -> {
                drawFannedMiniCards(
                    center = Offset(cx, cy),
                    sizeUnit = minDim * 0.60f,
                    colors = listOf(inkColor, lerp(inkColor, Color.White, 0.15f), inkColor, lerp(inkColor, Color.Black, 0.1f)),
                    isDimmed = isDimmed
                )
            }
            UnoCardValue.WILD_DRAW_TWO -> {
                drawFannedMiniCards(
                    center = Offset(cx, cy),
                    sizeUnit = minDim * 0.60f,
                    colors = listOf(palette[0], palette[1]),
                    isDimmed = isDimmed
                )
            }
            UnoCardValue.WILD_DRAW_FOUR,
            UnoCardValue.WILD_DRAW_SIX,
            UnoCardValue.WILD_DRAW_TEN,
            UnoCardValue.WILD_REVERSE_DRAW_FOUR -> {
                drawFannedMiniCards(
                    center = Offset(cx, cy),
                    sizeUnit = minDim * 0.62f,
                    colors = palette,
                    isDimmed = isDimmed
                )
            }
            UnoCardValue.WILD_TARGETED_DRAW_TWO -> {
                drawFannedMiniCards(
                    center = Offset(cx, cy - minDim * 0.04f),
                    sizeUnit = minDim * 0.52f,
                    colors = listOf(palette[0], palette[2]),
                    isDimmed = isDimmed
                )
                drawTargetCrosshair(Offset(cx, cy), minDim * 0.36f, Color.White)
            }
            UnoCardValue.DISCARD_ALL -> {
                val baseColor = if (cardColor == UnoCardColor.WILD) palette[1] else inkColor
                drawFannedMiniCards(
                    center = Offset(cx, cy),
                    sizeUnit = minDim * 0.54f,
                    colors = listOf(
                        baseColor.copy(alpha = 0.7f),
                        baseColor.copy(alpha = 0.85f),
                        baseColor
                    ),
                    isDimmed = isDimmed
                )
            }
            UnoCardValue.WILD_DRAW_COLOR -> {
                drawFannedMiniCards(
                    center = Offset(cx, cy),
                    sizeUnit = minDim * 0.56f,
                    colors = listOf(palette[0], palette[3], palette[1]),
                    isDimmed = isDimmed
                )
            }
            UnoCardValue.WILD_COLOR_ROULETTE -> {
                drawRouletteRing(Offset(cx, cy), minDim * 0.34f, palette, isDimmed)
            }
            else -> Unit
        }
    }
}

private fun DrawScope.drawSkipGlyph(
    center: Offset,
    radius: Float,
    color: Color,
    shadowColor: Color
) {
    val strokeW = (radius * 0.28f).coerceAtLeast(2.2f)
    val shadowOffset = Offset(radius * 0.09f, radius * 0.11f)
    val slashDelta = radius * 0.70f

    // سایه
    drawCircle(
        color = shadowColor,
        radius = radius,
        center = center + shadowOffset,
        style = Stroke(width = strokeW)
    )
    drawLine(
        color = shadowColor,
        start = Offset(center.x - slashDelta + shadowOffset.x, center.y + slashDelta + shadowOffset.y),
        end = Offset(center.x + slashDelta + shadowOffset.x, center.y - slashDelta + shadowOffset.y),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )

    // دایره اصلی و خط مورب
    drawCircle(
        color = color,
        radius = radius,
        center = center,
        style = Stroke(width = strokeW)
    )
    drawLine(
        color = color,
        start = Offset(center.x - slashDelta, center.y + slashDelta),
        end = Offset(center.x + slashDelta, center.y - slashDelta),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawReverseArrowsGlyph(
    center: Offset,
    halfSpan: Float,
    color: Color,
    shadowColor: Color
) {
    val strokeW = (halfSpan * 0.24f).coerceAtLeast(2f)
    val arrowLen = halfSpan * 0.44f
    val yOffset = halfSpan * 0.32f

    fun drawSingleArrow(dxDir: Float, yCenter: Float, drawColor: Color, shift: Offset) {
        val tailX = center.x - dxDir * halfSpan * 0.65f + shift.x
        val headX = center.x + dxDir * halfSpan * 0.46f + shift.x
        val tipX = center.x + dxDir * halfSpan * 0.96f + shift.x
        val y = yCenter + shift.y

        val linePath = Path().apply {
            moveTo(tailX, y - dxDir * halfSpan * 0.14f)
            quadraticTo(
                center.x + shift.x,
                y - dxDir * halfSpan * 0.22f,
                headX,
                y
            )
        }
        drawPath(
            path = linePath,
            color = drawColor,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val headPath = Path().apply {
            moveTo(tipX, y)
            lineTo(headX - dxDir * arrowLen * 0.12f, y - arrowLen * 0.68f)
            lineTo(headX - dxDir * arrowLen * 0.12f, y + arrowLen * 0.68f)
            close()
        }
        drawPath(path = headPath, color = drawColor)
    }

    val shadowShift = Offset(halfSpan * 0.08f, halfSpan * 0.09f)
    // پیکان بالا (راست‌به‌چپ / چپ‌به‌راست)
    drawSingleArrow(1f, center.y - yOffset, shadowColor, shadowShift)
    drawSingleArrow(-1f, center.y + yOffset, shadowColor, shadowShift)
    drawSingleArrow(1f, center.y - yOffset, color, Offset.Zero)
    drawSingleArrow(-1f, center.y + yOffset, color, Offset.Zero)
}

private fun DrawScope.drawFlipGlyph(
    center: Offset,
    radius: Float,
    color: Color,
    shadowColor: Color
) {
    val strokeW = (radius * 0.24f).coerceAtLeast(2f)
    val arcRect = Rect(
        left = center.x - radius,
        top = center.y - radius,
        right = center.x + radius,
        bottom = center.y + radius
    )
    drawArc(
        color = shadowColor,
        startAngle = 210f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = arcRect.topLeft + Offset(2f, 2f),
        size = arcRect.size,
        style = Stroke(width = strokeW, cap = StrokeCap.Round)
    )
    drawArc(
        color = color,
        startAngle = 210f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = arcRect.topLeft,
        size = arcRect.size,
        style = Stroke(width = strokeW, cap = StrokeCap.Round)
    )
    drawArc(
        color = color,
        startAngle = 30f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = arcRect.topLeft,
        size = arcRect.size,
        style = Stroke(width = strokeW, cap = StrokeCap.Round)
    )
    val head = radius * 0.34f
    drawPath(
        path = Path().apply {
            moveTo(center.x + radius * 0.94f, center.y - radius * 0.30f)
            lineTo(center.x + radius * 0.94f - head, center.y - radius * 0.30f - head * 0.7f)
            lineTo(center.x + radius * 0.94f + head * 0.1f, center.y - radius * 0.30f - head * 0.9f)
            close()
        },
        color = color
    )
    drawPath(
        path = Path().apply {
            moveTo(center.x - radius * 0.94f, center.y + radius * 0.30f)
            lineTo(center.x - radius * 0.94f + head, center.y + radius * 0.30f + head * 0.7f)
            lineTo(center.x - radius * 0.94f - head * 0.1f, center.y + radius * 0.30f + head * 0.9f)
            close()
        },
        color = color
    )
}

private fun DrawScope.drawFannedMiniCards(
    center: Offset,
    sizeUnit: Float,
    colors: List<Color>,
    isDimmed: Boolean
) {
    val cardW = sizeUnit * 0.56f
    val cardH = sizeUnit * 0.80f
    val corner = CornerRadius(cardW * 0.16f, cardW * 0.16f)
    val rimW = (cardW * 0.09f).coerceIn(1.2f, 2.8f)
    val count = colors.size
    val fanStepDeg = if (count >= 4) 14f else 16f
    val startDeg = -((count - 1) * fanStepDeg) / 2f

    colors.forEachIndexed { idx, rawColor ->
        val angle = startDeg + idx * fanStepDeg
        val shiftX = (idx - (count - 1) / 2f) * (cardW * if (count >= 4) 0.28f else 0.38f)
        val shiftY = -idx * (cardH * 0.05f) + (cardH * 0.04f)
        val cardCenter = Offset(center.x + shiftX, center.y + shiftY)
        val fill = if (isDimmed) lerp(rawColor, Color(0xFF232732), 0.45f) else rawColor
        val topLeft = Offset(cardCenter.x - cardW / 2f, cardCenter.y - cardH / 2f)

        rotate(degrees = angle, pivot = cardCenter) {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.28f),
                topLeft = Offset(topLeft.x + rimW * 0.9f, topLeft.y + rimW * 1.1f),
                size = Size(cardW, cardH),
                cornerRadius = corner
            )
            drawRoundRect(
                color = Color.White,
                topLeft = topLeft,
                size = Size(cardW, cardH),
                cornerRadius = corner
            )
            val innerPad = rimW * 1.1f
            drawRoundRect(
                color = fill,
                topLeft = Offset(topLeft.x + innerPad, topLeft.y + innerPad),
                size = Size(cardW - innerPad * 2f, cardH - innerPad * 2f),
                cornerRadius = CornerRadius(cardW * 0.11f, cardW * 0.11f)
            )
            // درخشش ظریف روی مینی‌کارت
            drawOval(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(cardCenter.x - cardW * 0.28f, cardCenter.y - cardH * 0.22f),
                size = Size(cardW * 0.56f, cardH * 0.44f)
            )
        }
    }
}

private fun DrawScope.drawTargetCrosshair(
    center: Offset,
    radius: Float,
    color: Color
) {
    val sw = (radius * 0.12f).coerceAtLeast(1.4f)
    drawCircle(color = color, radius = radius * 0.72f, center = center, style = Stroke(width = sw))
    drawLine(color = color, start = Offset(center.x - radius, center.y), end = Offset(center.x - radius * 0.4f, center.y), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(color = color, start = Offset(center.x + radius * 0.4f, center.y), end = Offset(center.x + radius, center.y), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(color = color, start = Offset(center.x, center.y - radius), end = Offset(center.x, center.y - radius * 0.4f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(color = color, start = Offset(center.x, center.y + radius * 0.4f), end = Offset(center.x, center.y + radius), strokeWidth = sw, cap = StrokeCap.Round)
}

private fun DrawScope.drawRouletteRing(
    center: Offset,
    radius: Float,
    palette: List<Color>,
    isDimmed: Boolean
) {
    val strokeW = (radius * 0.36f).coerceAtLeast(3f)
    val rect = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
    palette.forEachIndexed { idx, raw ->
        val color = if (isDimmed) lerp(raw, Color(0xFF232732), 0.45f) else raw
        drawArc(
            color = color,
            startAngle = idx * 90f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = rect.topLeft,
            size = rect.size,
            style = Stroke(width = strokeW)
        )
    }
    drawCircle(color = Color.White, radius = radius + strokeW * 0.5f, center = center, style = Stroke(width = 1.4f))
    drawCircle(color = Color(0xFF14161D), radius = radius * 0.58f, center = center)
}

/**
 * پشت کارت واقعی اونو با قاب سفید، بیضی قرمز کج، حاشیه طلایی دوبل و درخشش لمینت.
 */
@Composable
internal fun UnoCardBackCanvas(
    backBg: Color,
    ovalBg: Color,
    ovalBorder: Color,
    isDarkFlipSide: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    lerp(backBg, Color(0xFF2C3242), 0.55f),
                    backBg,
                    Color(0xFF0A0C12)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // الگوی ظریف لوزی/خط‌کشی روی پشت کارت تاریک
        val glossPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.85f, 0f)
            quadraticTo(w * 0.35f, h * 0.30f, 0f, h * 0.58f)
            close()
        }
        drawPath(
            path = glossPath,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                start = Offset.Zero,
                end = Offset(w * 0.6f, h * 0.45f)
            )
        )

        val cx = w * 0.5f
        val cy = h * 0.48f
        val ovalW = w * 0.84f
        val ovalH = h * 0.44f
        val rect = Rect(cx - ovalW / 2f, cy - ovalH / 2f, cx + ovalW / 2f, cy + ovalH / 2f)
        val rimW = (minOf(w, h) * 0.032f).coerceIn(1.2f, 3f)

        rotate(degrees = -26f, pivot = Offset(cx, cy)) {
            drawOval(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(rect.left + w * 0.03f, rect.top + h * 0.03f),
                size = rect.size
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        lerp(ovalBg, Color.White, 0.22f),
                        ovalBg,
                        lerp(ovalBg, Color.Black, if (isDarkFlipSide) 0.25f else 0.34f)
                    ),
                    center = Offset(cx - ovalW * 0.1f, cy - ovalH * 0.15f),
                    radius = ovalW * 0.7f
                ),
                topLeft = rect.topLeft,
                size = rect.size
            )
            // حاشیه طلایی دوبل دور بیضی
            drawOval(
                color = ovalBorder,
                topLeft = rect.topLeft,
                size = rect.size,
                style = Stroke(width = rimW)
            )
            drawOval(
                color = Color.White.copy(alpha = 0.32f),
                topLeft = Offset(rect.left + rimW * 1.3f, rect.top + rimW * 1.3f),
                size = Size(rect.width - rimW * 2.6f, rect.height - rimW * 2.6f),
                style = Stroke(width = (rimW * 0.42f).coerceAtLeast(0.8f))
            )
        }
    }
}
