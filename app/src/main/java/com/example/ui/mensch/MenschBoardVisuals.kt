package com.example.ui.mensch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import com.example.game.mensch.MenschColor
import com.example.game.mensch.MenschConstants
import com.example.ui.theme.SaffronGold

/**
 * پالت رنگ غنی و گرم رومیزی منچ (یاقوتی، یاقوت کبود، زمردی، کهربایی).
 */
internal fun menschRichPrimary(color: MenschColor): Color = when (color) {
    MenschColor.RED -> Color(0xFFD62839)
    MenschColor.BLUE -> Color(0xFF2058D6)
    MenschColor.GREEN -> Color(0xFF159447)
    MenschColor.YELLOW -> Color(0xFFE5A408)
}

internal fun menschRichDark(color: MenschColor): Color = when (color) {
    MenschColor.RED -> Color(0xFF7D111C)
    MenschColor.BLUE -> Color(0xFF103080)
    MenschColor.GREEN -> Color(0xFF0A5226)
    MenschColor.YELLOW -> Color(0xFF8A5D03)
}

internal fun menschRichHighlight(color: MenschColor): Color = when (color) {
    MenschColor.RED -> Color(0xFFFF7A85)
    MenschColor.BLUE -> Color(0xFF78A9FF)
    MenschColor.GREEN -> Color(0xFF63E69A)
    MenschColor.YELLOW -> Color(0xFFFFE57F)
}

/**
 * رسم صفحه کلاسیک چوبی منچ با قاب گردویی صیقلی، سطح عاجی گرم، چهار حیاط فرورفته،
 * مسیر ۴۰ خانه‌ای با نشان‌های شروع و سپر امن، ستون‌های پایان با فلش جهت‌دار و مرکز چهارمثلثی زرین.
 */
internal fun DrawScope.drawRealisticMenschBoard(
    trackCoords: List<Pair<Float, Float>>,
    homeYardSlots: Map<MenschColor, List<Pair<Float, Float>>>,
    finishLaneCoords: Map<MenschColor, List<Pair<Float, Float>>>,
    safeStartSquares: Boolean
) {
    val side = minOf(size.width, size.height)
    val cell = side / 11f
    val outerCorner = CornerRadius(cell * 0.68f, cell * 0.68f)
    val framePad = cell * 0.22f
    val innerCorner = CornerRadius(cell * 0.48f, cell * 0.48f)

    // ۱. سایه نرم زیر کل تخته چوبی روی میز
    drawRoundRect(
        color = Color(0x55000000),
        topLeft = Offset(cell * 0.04f, cell * 0.10f),
        size = Size(side - cell * 0.04f, side - cell * 0.02f),
        cornerRadius = outerCorner
    )

    // ۲. قاب بیرونی چوب گردو با لبه‌تراشی نور/سایه
    val woodPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = 0f,
                top = 0f,
                right = side,
                bottom = side,
                cornerRadius = outerCorner
            )
        )
    }
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF7C4A27), Color(0xFF542E15), Color(0xFF2F170A)),
            start = Offset.Zero,
            end = Offset(side, side)
        ),
        topLeft = Offset.Zero,
        size = Size(side, side),
        cornerRadius = outerCorner
    )

    // بافت ظریف رگه‌های چوب روی قاب
    clipPath(woodPath) {
        val grainColor = Color(0x18FFFFFF)
        val darkGrain = Color(0x1E000000)
        for (i in 0 until 14) {
            val y = side * (i / 14f)
            drawLine(
                color = if (i % 2 == 0) grainColor else darkGrain,
                start = Offset(0f, y),
                end = Offset(side, y + cell * 0.22f),
                strokeWidth = cell * 0.045f
            )
        }
    }

    // خط براق بالا-چپ قاب
    drawRoundRect(
        color = Color(0x55FFDCA8),
        topLeft = Offset(1.5f, 1.5f),
        size = Size(side - 3f, side - 3f),
        cornerRadius = outerCorner,
        style = Stroke(width = 2.0f)
    )

    // ۳. سطح بازی عاجی/پارچمنت گرم با نوار برنجی دور آن
    val boardTopLeft = Offset(framePad, framePad)
    val boardSize = Size(side - framePad * 2f, side - framePad * 2f)
    val center = Offset(side / 2f, side / 2f)
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFCF2), Color(0xFFF4E8CD), Color(0xFFE7D4B0)),
            center = center,
            radius = side * 0.68f
        ),
        topLeft = boardTopLeft,
        size = boardSize,
        cornerRadius = innerCorner
    )
    // نوار ظریف برنجی
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFE4BE68), Color(0xFF9F7128), Color(0xFFD5A94C))
        ),
        topLeft = boardTopLeft,
        size = boardSize,
        cornerRadius = innerCorner,
        style = Stroke(width = (cell * 0.065f).coerceIn(2f, 4f))
    )

    // ۴. چهار حیاط شروع (قرمز بالا-چپ، آبی بالا-راست، سبز پایین-راست، زرد پایین-چپ)
    drawRealisticCornerYard(MenschColor.RED, 0f, 0f, cell, homeYardSlots.getValue(MenschColor.RED))
    drawRealisticCornerYard(MenschColor.BLUE, 7f, 0f, cell, homeYardSlots.getValue(MenschColor.BLUE))
    drawRealisticCornerYard(MenschColor.GREEN, 7f, 7f, cell, homeYardSlots.getValue(MenschColor.GREEN))
    drawRealisticCornerYard(MenschColor.YELLOW, 0f, 7f, cell, homeYardSlots.getValue(MenschColor.YELLOW))

    // ۵. ریل اتصال ظریف بین ۴۰ خانه مسیر
    for (i in 0 until MenschConstants.TRACK_SIZE) {
        val (ax, ay) = trackCoords[i]
        val (bx, by) = trackCoords[(i + 1) % MenschConstants.TRACK_SIZE]
        drawLine(
            color = Color(0xFF8C6B43).copy(alpha = 0.42f),
            start = Offset(ax * cell, ay * cell),
            end = Offset(bx * cell, by * cell),
            strokeWidth = cell * 0.14f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFD9C39E).copy(alpha = 0.72f),
            start = Offset(ax * cell, ay * cell),
            end = Offset(bx * cell, by * cell),
            strokeWidth = cell * 0.06f,
            cap = StrokeCap.Round
        )
    }

    // ۶. مسیر ۴۰ خانه دایره‌ای با پدهای لمینت و نشان‌های امن/شروع
    val entryColors = mapOf(
        MenschColor.RED.entryTrackIndex to MenschColor.RED,
        MenschColor.BLUE.entryTrackIndex to MenschColor.BLUE,
        MenschColor.GREEN.entryTrackIndex to MenschColor.GREEN,
        MenschColor.YELLOW.entryTrackIndex to MenschColor.YELLOW
    )
    // نشان‌های جهت‌دار ورود به ستون خانه پایان
    val finishEntryPointers = mapOf(
        39 to MenschColor.RED,
        9 to MenschColor.BLUE,
        19 to MenschColor.GREEN,
        29 to MenschColor.YELLOW
    )

    trackCoords.forEachIndexed { idx, (gx, gy) ->
        val c = Offset(gx * cell, gy * cell)
        val r = cell * 0.38f
        val entryColor = entryColors[idx]
        val pointerColor = finishEntryPointers[idx]

        // سایه زیر پد خانه
        drawCircle(
            color = Color(0x28472E14),
            radius = r,
            center = Offset(c.x, c.y + cell * 0.035f)
        )

        if (entryColor != null) {
            val fill = menschRichPrimary(entryColor)
            val dark = menschRichDark(entryColor)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(lerp(fill, Color.White, 0.2f), fill, dark),
                    center = Offset(c.x - r * 0.25f, c.y - r * 0.25f),
                    radius = r * 1.45f
                ),
                radius = r,
                center = c
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.90f),
                radius = r,
                center = c,
                style = Stroke(width = (cell * 0.055f).coerceAtLeast(1.8f))
            )
            if (safeStartSquares) {
                drawMiniShieldMark(c, r * 0.52f, Color.White.copy(alpha = 0.42f))
            }
            drawTrackEntryArrow(c, r * 0.54f, entryColor)
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFF6EFE0), Color(0xFFE4D6BC)),
                    center = Offset(c.x - r * 0.22f, c.y - r * 0.25f),
                    radius = r * 1.35f
                ),
                radius = r,
                center = c
            )
            drawCircle(
                color = Color(0xFF8C704D),
                radius = r,
                center = c,
                style = Stroke(width = (cell * 0.045f).coerceAtLeast(1.5f))
            )
            if (pointerColor != null) {
                drawTrackEntryArrow(c, r * 0.46f, pointerColor, tintOverride = menschRichPrimary(pointerColor))
            } else if (safeStartSquares && idx % 10 == 5) {
                drawMultiPointStar(c, r * 0.34f, r * 0.16f, 4, Color(0xFFC59B3E).copy(alpha = 0.72f))
            }
        }
    }

    // ۷. چهار ستون رنگی پایان با کانال‌های فرورفته و پدهای براق
    finishLaneCoords.forEach { (mColor, coords) ->
        val fill = menschRichPrimary(mColor)
        val dark = menschRichDark(mColor)
        val first = coords.first()
        val last = coords.last()
        drawLine(
            color = fill.copy(alpha = 0.24f),
            start = Offset(first.first * cell, first.second * cell),
            end = Offset(last.first * cell, last.second * cell),
            strokeWidth = cell * 0.62f,
            cap = StrokeCap.Round
        )
        coords.forEachIndexed { slotIdx, (gx, gy) ->
            val c = Offset(gx * cell, gy * cell)
            val r = cell * 0.34f
            drawCircle(
                color = Color(0x26000000),
                radius = r,
                center = Offset(c.x, c.y + cell * 0.025f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(lerp(fill, Color.White, 0.42f), fill.copy(alpha = 0.88f), dark),
                    center = Offset(c.x - r * 0.2f, c.y - r * 0.25f),
                    radius = r * 1.35f
                ),
                radius = r,
                center = c
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.82f),
                radius = r,
                center = c,
                style = Stroke(width = (cell * 0.045f).coerceAtLeast(1.5f))
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.30f),
                radius = r * 0.32f,
                center = Offset(c.x - r * 0.14f, c.y - r * 0.16f)
            )
            if (slotIdx < 3) {
                val (nx, ny) = coords[slotIdx + 1]
                drawLine(
                    color = Color.White.copy(alpha = 0.5f),
                    start = c,
                    end = Offset(nx * cell, ny * cell),
                    strokeWidth = cell * 0.05f
                )
            }
        }
    }

    // ۸. مرکز کلاسیک ۴ مثلثی همگرا + مدال زرین تاج‌دار
    drawCenterFinishHub(cell)
}

private fun DrawScope.drawRealisticCornerYard(
    color: MenschColor,
    startCol: Float,
    startRow: Float,
    cell: Float,
    slots: List<Pair<Float, Float>>
) {
    val primary = menschRichPrimary(color)
    val dark = menschRichDark(color)
    val highlight = menschRichHighlight(color)
    val inset = cell * 0.26f
    val topLeft = Offset(startCol * cell + inset, startRow * cell + inset)
    val boxSize = Size(4f * cell - inset * 2f, 4f * cell - inset * 2f)
    val corner = CornerRadius(cell * 0.48f, cell * 0.48f)

    // سایه بیرونی حیاط
    drawRoundRect(
        color = Color(0x36000000),
        topLeft = Offset(topLeft.x + 1.5f, topLeft.y + 3f),
        size = boxSize,
        cornerRadius = corner
    )
    // قاب رنگی عمیق
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(lerp(primary, highlight, 0.25f), primary, dark),
            start = topLeft,
            end = Offset(topLeft.x + boxSize.width, topLeft.y + boxSize.height)
        ),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = corner
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.65f),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = corner,
        style = Stroke(width = 1.8f)
    )

    // پنل داخلی عاجی حیاط
    val innerPad = cell * 0.34f
    val innerTopLeft = Offset(topLeft.x + innerPad, topLeft.y + innerPad)
    val innerSize = Size(boxSize.width - innerPad * 2f, boxSize.height - innerPad * 2f)
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFDF7), Color(0xFFF3E9D2)),
            center = Offset(innerTopLeft.x + innerSize.width / 2f, innerTopLeft.y + innerSize.height / 2f),
            radius = innerSize.width * 0.72f
        ),
        topLeft = innerTopLeft,
        size = innerSize,
        cornerRadius = CornerRadius(cell * 0.34f, cell * 0.34f)
    )
    drawRoundRect(
        color = dark.copy(alpha = 0.45f),
        topLeft = innerTopLeft,
        size = innerSize,
        cornerRadius = CornerRadius(cell * 0.34f, cell * 0.34f),
        style = Stroke(width = 1.5f)
    )

    // چهار جایگاه فرورفته دایره‌ای با سایه داخلی
    slots.forEach { (gx, gy) ->
        val c = Offset(gx * cell, gy * cell)
        val r = cell * 0.42f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFD8CCB4), Color(0xFFF7F0E0)),
                center = Offset(c.x + r * 0.14f, c.y + r * 0.18f),
                radius = r * 1.15f
            ),
            radius = r,
            center = c
        )
        drawCircle(
            color = primary.copy(alpha = 0.78f),
            radius = r,
            center = c,
            style = Stroke(width = (cell * 0.06f).coerceAtLeast(1.8f))
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.7f),
            radius = r * 0.72f,
            center = Offset(c.x - r * 0.06f, c.y - r * 0.06f),
            style = Stroke(width = 1.1f)
        )
    }
}

private fun DrawScope.drawCenterFinishHub(cell: Float) {
    val left = 4.68f * cell
    val top = 4.68f * cell
    val right = 6.32f * cell
    val bottom = 6.32f * cell
    val mid = Offset(5.5f * cell, 5.5f * cell)
    val hubCorner = CornerRadius(cell * 0.22f, cell * 0.22f)

    // سایه مرکز
    drawRoundRect(
        color = Color(0x30000000),
        topLeft = Offset(left + 1.5f, top + 2.5f),
        size = Size(right - left, bottom - top),
        cornerRadius = hubCorner
    )

    val hubPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                cornerRadius = hubCorner
            )
        )
    }

    clipPath(hubPath) {
        val triangles = listOf(
            MenschColor.RED to listOf(Offset(left, top), Offset(left, bottom), mid),
            MenschColor.BLUE to listOf(Offset(left, top), Offset(right, top), mid),
            MenschColor.GREEN to listOf(Offset(right, top), Offset(right, bottom), mid),
            MenschColor.YELLOW to listOf(Offset(left, bottom), Offset(right, bottom), mid)
        )
        triangles.forEach { (mColor, pts) ->
            val p = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                lineTo(pts[1].x, pts[1].y)
                lineTo(pts[2].x, pts[2].y)
                close()
            }
            drawPath(
                path = p,
                brush = Brush.linearGradient(
                    colors = listOf(menschRichPrimary(mColor), menschRichDark(mColor)),
                    start = pts[0],
                    end = mid
                )
            )
            drawPath(
                path = p,
                color = Color.White.copy(alpha = 0.85f),
                style = Stroke(width = 1.6f, join = StrokeJoin.Round)
            )
        }
    }

    drawRoundRect(
        color = Color(0xFF6B4812),
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top),
        cornerRadius = hubCorner,
        style = Stroke(width = 2.0f)
    )

    // مدال زرین مرکزی با ستاره
    val medallionR = cell * 0.42f
    drawCircle(
        color = Color(0x55000000),
        radius = medallionR,
        center = Offset(mid.x + 1f, mid.y + 2f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF3B0), Color(0xFFF0BE45), Color(0xFF9F6D14)),
            center = Offset(mid.x - medallionR * 0.25f, mid.y - medallionR * 0.25f),
            radius = medallionR * 1.4f
        ),
        radius = medallionR,
        center = mid
    )
    drawCircle(
        color = Color(0xFF5A390B),
        radius = medallionR,
        center = mid,
        style = Stroke(width = 1.8f)
    )
    drawMultiPointStar(
        center = mid,
        outerR = medallionR * 0.62f,
        innerR = medallionR * 0.28f,
        points = 4,
        color = Color(0xFF5A390B)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.65f),
        radius = medallionR * 0.14f,
        center = Offset(mid.x - medallionR * 0.22f, mid.y - medallionR * 0.22f)
    )
}

private fun DrawScope.drawTrackEntryArrow(
    center: Offset,
    radius: Float,
    color: MenschColor,
    tintOverride: Color = Color.White.copy(alpha = 0.92f)
) {
    val (dx, dy) = when (color) {
        MenschColor.RED -> 1f to 0f
        MenschColor.BLUE -> 0f to 1f
        MenschColor.GREEN -> -1f to 0f
        MenschColor.YELLOW -> 0f to -1f
    }
    val px = -dy
    val py = dx
    val path = Path().apply {
        moveTo(center.x + dx * radius, center.y + dy * radius)
        lineTo(center.x - dx * radius * 0.55f + px * radius * 0.65f, center.y - dy * radius * 0.55f + py * radius * 0.65f)
        lineTo(center.x - dx * radius * 0.28f, center.y - dy * radius * 0.28f)
        lineTo(center.x - dx * radius * 0.55f - px * radius * 0.65f, center.y - dy * radius * 0.55f - py * radius * 0.65f)
        close()
    }
    drawPath(path = path, color = tintOverride)
}

private fun DrawScope.drawMiniShieldMark(
    center: Offset,
    radius: Float,
    color: Color
) {
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.78f, center.y - radius * 0.55f)
        lineTo(center.x + radius * 0.62f, center.y + radius * 0.32f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.62f, center.y + radius * 0.32f)
        lineTo(center.x - radius * 0.78f, center.y - radius * 0.55f)
        close()
    }
    drawPath(path = p, color = color, style = Stroke(width = 1.5f, join = StrokeJoin.Round))
}

private fun DrawScope.drawMultiPointStar(
    center: Offset,
    outerR: Float,
    innerR: Float,
    points: Int,
    color: Color
) {
    val path = Path()
    val total = points * 2
    for (i in 0 until total) {
        val angle = (-Math.PI / 2.0) + (i * Math.PI / points)
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + (kotlin.math.cos(angle) * r).toFloat()
        val y = center.y + (kotlin.math.sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

/**
 * مهره سه‌بعدی خراطی‌شده و براق منچ روی Canvas:
 * سایه بیضوی روی زمین، پایه پهن لبه‌دار، بدنه مخروطی با سایه‌روشن استوانه‌ای،
 * طوق گردن، سر کروی براق و نقطه بازتاب نور سفید.
 */
internal fun DrawScope.drawTurnedTabletopPawn(
    center: Offset,
    cell: Float,
    color: MenschColor,
    isLegal: Boolean,
    legalHaloScale: Float
) {
    val baseRadius = cell * 0.30f
    val fill = menschRichPrimary(color)
    val dark = menschRichDark(color)
    val bright = menschRichHighlight(color)
    val pawnLift = cell * 0.08f
    val baseY = center.y + cell * 0.14f

    // حلقه درخشش محدود برای مهره‌های قابل حرکت
    if (isLegal) {
        drawCircle(
            color = SaffronGold.copy(alpha = 0.42f),
            radius = baseRadius * 1.48f * legalHaloScale,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.96f),
            radius = baseRadius * 1.28f * legalHaloScale,
            center = center,
            style = Stroke(width = (cell * 0.068f).coerceAtLeast(2.2f))
        )
    }

    // ۱. سایه بیضوی نرم زیر مهره
    drawOval(
        color = Color(0x52000000),
        topLeft = Offset(center.x - baseRadius * 0.95f + cell * 0.05f, baseY - baseRadius * 0.36f + cell * 0.05f),
        size = Size(baseRadius * 2.05f, baseRadius * 0.95f)
    )

    // ۲. پایه گرد لبه‌دار (ضخامت سه‌بعدی)
    val rimH = baseRadius * 0.42f
    drawOval(
        color = dark,
        topLeft = Offset(center.x - baseRadius, baseY - rimH * 0.2f),
        size = Size(baseRadius * 2f, rimH * 1.5f)
    )
    drawOval(
        brush = Brush.horizontalGradient(
            colors = listOf(bright, fill, dark),
            startX = center.x - baseRadius,
            endX = center.x + baseRadius
        ),
        topLeft = Offset(center.x - baseRadius, baseY - rimH * 0.55f),
        size = Size(baseRadius * 2f, rimH * 1.5f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.65f),
        topLeft = Offset(center.x - baseRadius, baseY - rimH * 0.55f),
        size = Size(baseRadius * 2f, rimH * 1.5f),
        style = Stroke(width = 1.2f)
    )

    // ۳. بدنه مخروطی خراطی‌شده با سایه‌روشن استوانه‌ای چپ‌به‌راست
    val neckY = center.y - cell * 0.13f - pawnLift * 0.3f
    val neckHalfW = baseRadius * 0.34f
    val bodyHalfW = baseRadius * 0.78f
    val bodyPath = Path().apply {
        moveTo(center.x - bodyHalfW, baseY - rimH * 0.08f)
        quadraticTo(
            center.x - baseRadius * 0.46f,
            (baseY + neckY) * 0.52f,
            center.x - neckHalfW,
            neckY
        )
        lineTo(center.x + neckHalfW, neckY)
        quadraticTo(
            center.x + baseRadius * 0.46f,
            (baseY + neckY) * 0.52f,
            center.x + bodyHalfW,
            baseY - rimH * 0.08f
        )
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.horizontalGradient(
            colors = listOf(bright, fill, fill, dark),
            startX = center.x - bodyHalfW,
            endX = center.x + bodyHalfW
        )
    )
    drawPath(
        path = bodyPath,
        color = dark.copy(alpha = 0.75f),
        style = Stroke(width = 1.1f, join = StrokeJoin.Round)
    )

    // ۴. طوق ظریف زیر سر مهره
    val collarW = baseRadius * 0.92f
    val collarH = baseRadius * 0.28f
    drawOval(
        brush = Brush.horizontalGradient(
            colors = listOf(bright, fill, dark),
            startX = center.x - collarW / 2f,
            endX = center.x + collarW / 2f
        ),
        topLeft = Offset(center.x - collarW / 2f, neckY - collarH * 0.35f),
        size = Size(collarW, collarH)
    )

    // ۵. سر کروی براق مهره + بازتاب نور سفید
    val headR = baseRadius * 0.56f
    val headCenter = Offset(center.x, neckY - headR * 0.62f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.95f), bright, fill, dark),
            center = Offset(headCenter.x - headR * 0.34f, headCenter.y - headR * 0.34f),
            radius = headR * 1.6f
        ),
        radius = headR,
        center = headCenter
    )
    drawCircle(
        color = dark.copy(alpha = 0.72f),
        radius = headR,
        center = headCenter,
        style = Stroke(width = 1.2f)
    )
    // نقطه برق سفید شیشه‌ای روی سر مهره
    drawOval(
        color = Color.White.copy(alpha = 0.88f),
        topLeft = Offset(headCenter.x - headR * 0.48f, headCenter.y - headR * 0.56f),
        size = Size(headR * 0.44f, headR * 0.28f)
    )
}

/**
 * تاس سه‌بعدی لبه‌دار و عاجی روی میز با گودی نقطه‌ها و تاکید یاقوتی برای ۱ و ۶.
 */
@Composable
internal fun RealisticTabletopDieFace(
    value: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val depth = h * 0.11f
        val faceSize = Size(w - 2f, h - depth - 2f)
        val corner = CornerRadius(w * 0.22f, w * 0.22f)

        // سایه نرم زمین
        drawRoundRect(
            color = Color(0x45000000),
            topLeft = Offset(2f, depth + 2f),
            size = faceSize,
            cornerRadius = corner
        )

        // دیواره ضخامت سه‌بعدی پایین تاس
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFCBBBA0), Color(0xFF9E8A6A)),
                startY = faceSize.height * 0.6f,
                endY = h
            ),
            topLeft = Offset(1f, depth),
            size = faceSize,
            cornerRadius = corner
        )

        // رویه عاجی براق تاس
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFF8F2E4), Color(0xFFEAE0CA)),
                start = Offset.Zero,
                end = Offset(faceSize.width, faceSize.height)
            ),
            topLeft = Offset(1f, 1f),
            size = faceSize,
            cornerRadius = corner
        )

        // حاشیه ظریف داخلی فرورفته
        drawRoundRect(
            color = Color(0xFFCCB074),
            topLeft = Offset(1f, 1f),
            size = faceSize,
            cornerRadius = corner,
            style = Stroke(width = 1.5f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.72f),
            topLeft = Offset(3.5f, 3.5f),
            size = Size(faceSize.width - 5f, faceSize.height - 5f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
            style = Stroke(width = 1f)
        )

        // نقطه‌های گود (قرمز یاقوتی برای ۱ و ۶، ذغالی عمیق برای ۲ تا ۵)
        val pipColor = if (value == 1 || value == 6) Color(0xFFC62828) else Color(0xFF1A2233)
        val pipR = if (value == 1) w * 0.135f else w * 0.088f
        val pips = diePipNormalizedOffsets(value)
        pips.forEach { (px, py) ->
            val center = Offset(1f + faceSize.width * px, 1f + faceSize.height * py)
            // حاشیه روشن پایین گودی نقطه برای حس عمق
            drawCircle(
                color = Color.White.copy(alpha = 0.8f),
                radius = pipR * 1.05f,
                center = Offset(center.x, center.y + 0.9f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(lerp(pipColor, Color.Black, 0.35f), pipColor),
                    center = Offset(center.x - pipR * 0.2f, center.y - pipR * 0.25f),
                    radius = pipR * 1.25f
                ),
                radius = pipR,
                center = center
            )
        }
    }
}

internal fun diePipNormalizedOffsets(value: Int): List<Pair<Float, Float>> = when (value.coerceIn(1, 6)) {
    1 -> listOf(0.5f to 0.5f)
    2 -> listOf(0.28f to 0.28f, 0.72f to 0.72f)
    3 -> listOf(0.26f to 0.26f, 0.5f to 0.5f, 0.74f to 0.74f)
    4 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f)
    5 -> listOf(0.26f to 0.26f, 0.74f to 0.26f, 0.5f to 0.5f, 0.26f to 0.74f, 0.74f to 0.74f)
    else -> listOf(
        0.28f to 0.24f, 0.72f to 0.24f,
        0.28f to 0.50f, 0.72f to 0.50f,
        0.28f to 0.76f, 0.72f to 0.76f
    )
}
