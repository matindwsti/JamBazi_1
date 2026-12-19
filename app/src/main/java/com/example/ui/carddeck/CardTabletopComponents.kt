package com.example.ui.carddeck

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.PersianCarpetCrimsonDeep
import com.example.ui.theme.PersianCarpetCrimsonLight
import com.example.ui.theme.PersianCarpetGoldThread
import com.example.ui.theme.PersianCarpetIndigoSpandrel
import com.example.ui.theme.PersianCarpetIndigoToranj
import com.example.ui.theme.PersianCarpetIvoryThread
import com.example.ui.theme.PlayingCardBackGoldTrim
import com.example.ui.theme.PlayingCardBackIndigo
import com.example.ui.theme.UnoCardIvoryRim
import com.example.ui.theme.UnoFlipDarkArenaBack
import com.example.ui.theme.UnoFlipDarkArenaRim
import com.example.ui.theme.UnoObsidianBack
import com.example.ui.theme.UnoPurpleVivid
import com.example.ui.theme.UnoRedVivid
import com.example.ui.theme.UnoYellowVivid
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * سطح میز بازی با طرح اصیل فرش ایرانی (لاکی و لاجوردی با ترنج مرکزی، لچک‌های گوشه و حاشیه سنتی)
 * و حجاب کنتراست ملایم در مرکز برای خوانایی کامل کارت‌های عاجی در هر دو تم روشن و تاریک.
 */
@Composable
fun PersianCarpetTableSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val crimsonField = if (isDark) PersianCarpetCrimsonDeep else PersianCarpetCrimsonLight
    val crimsonEdge = Color(0xFF3E0A10)
    val indigoToranj = PersianCarpetIndigoToranj
    val indigoSpandrel = PersianCarpetIndigoSpandrel
    val goldThread = PersianCarpetGoldThread
    val ivoryThread = PersianCarpetIvoryThread
    val centerVeilAlpha = if (isDark) 0.28f else 0.16f

    Surface(
        modifier = modifier,
        shape = shape,
        color = crimsonField,
        border = BorderStroke(2.dp, goldThread.copy(alpha = 0.85f)),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@drawBehind

                    // ۱. زمینه لاکی با گرادیان عمق بافت
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(crimsonField, crimsonEdge),
                            center = Offset(w * 0.5f, h * 0.5f),
                            radius = maxOf(w, h) * 0.72f
                        )
                    )

                    // ۲. بافت ریز تار و پود فرش
                    val weaveStep = 14.dp.toPx()
                    val weaveColor = Color.Black.copy(alpha = 0.08f)
                    var x = 0f
                    while (x < w) {
                        drawLine(weaveColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                        x += weaveStep
                    }
                    var y = 0f
                    while (y < h) {
                        drawLine(weaveColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                        y += weaveStep
                    }

                    // ۳. حاشیه سنتی لاجوردی با نقوش لوزی طلایی/عاجی
                    val borderInset = 8.dp.toPx()
                    val innerInset = 20.dp.toPx()
                    drawRoundRect(
                        color = indigoToranj.copy(alpha = 0.92f),
                        topLeft = Offset(borderInset, borderInset),
                        size = Size((w - borderInset * 2).coerceAtLeast(0f), (h - borderInset * 2).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 10.dp.toPx())
                    )
                    drawRoundRect(
                        color = goldThread.copy(alpha = 0.75f),
                        topLeft = Offset(innerInset, innerInset),
                        size = Size((w - innerInset * 2).coerceAtLeast(0f), (h - innerInset * 2).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawRoundRect(
                        color = ivoryThread.copy(alpha = 0.55f),
                        topLeft = Offset(innerInset + 3.dp.toPx(), innerInset + 3.dp.toPx()),
                        size = Size(
                            (w - (innerInset + 3.dp.toPx()) * 2).coerceAtLeast(0f),
                            (h - (innerInset + 3.dp.toPx()) * 2).coerceAtLeast(0f)
                        ),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // نقطه‌بافی طلایی در حاشیه لاجوردی
                    val motifSpacing = 18.dp.toPx()
                    val dotRadius = 2.dp.toPx()
                    var mx = innerInset
                    while (mx <= w - innerInset) {
                        drawCircle(goldThread.copy(alpha = 0.75f), dotRadius, Offset(mx, borderInset))
                        drawCircle(goldThread.copy(alpha = 0.75f), dotRadius, Offset(mx, h - borderInset))
                        mx += motifSpacing
                    }
                    var my = innerInset
                    while (my <= h - innerInset) {
                        drawCircle(goldThread.copy(alpha = 0.75f), dotRadius, Offset(borderInset, my))
                        drawCircle(goldThread.copy(alpha = 0.75f), dotRadius, Offset(w - borderInset, my))
                        my += motifSpacing
                    }

                    // ۴. لچک‌های چهار گوشه (Spandrels)
                    val spandrelSize = minOf(w, h) * 0.16f
                    val corners = listOf(
                        Triple(Offset(innerInset, innerInset), Offset(innerInset + spandrelSize, innerInset), Offset(innerInset, innerInset + spandrelSize)),
                        Triple(Offset(w - innerInset, innerInset), Offset(w - innerInset - spandrelSize, innerInset), Offset(w - innerInset, innerInset + spandrelSize)),
                        Triple(Offset(innerInset, h - innerInset), Offset(innerInset + spandrelSize, h - innerInset), Offset(innerInset, h - innerInset - spandrelSize)),
                        Triple(Offset(w - innerInset, h - innerInset), Offset(w - innerInset - spandrelSize, h - innerInset), Offset(w - innerInset, h - innerInset - spandrelSize))
                    )
                    corners.forEach { (a, b, c) ->
                        val p = Path().apply {
                            moveTo(a.x, a.y)
                            lineTo(b.x, b.y)
                            lineTo(c.x, c.y)
                            close()
                        }
                        drawPath(p, indigoSpandrel.copy(alpha = 0.85f))
                        drawPath(p, goldThread.copy(alpha = 0.65f), style = Stroke(width = 1.4.dp.toPx()))
                    }

                    // ۵. ترنج و سرترنج مرکزی لاجوردی با نقوش طلایی
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    val rx = minOf(w * 0.25f, 88.dp.toPx())
                    val ry = minOf(h * 0.28f, 68.dp.toPx())
                    val toranjPath = Path().apply {
                        moveTo(cx, cy - ry)
                        cubicTo(cx + rx * 0.55f, cy - ry * 0.85f, cx + rx * 0.9f, cy - ry * 0.45f, cx + rx, cy)
                        cubicTo(cx + rx * 0.9f, cy + ry * 0.45f, cx + rx * 0.55f, cy + ry * 0.85f, cx, cy + ry)
                        cubicTo(cx - rx * 0.55f, cy + ry * 0.85f, cx - rx * 0.9f, cy + ry * 0.45f, cx - rx, cy)
                        cubicTo(cx - rx * 0.9f, cy - ry * 0.45f, cx - rx * 0.55f, cy - ry * 0.85f, cx, cy - ry)
                        close()
                    }
                    drawPath(toranjPath, indigoToranj.copy(alpha = 0.72f))
                    drawPath(toranjPath, goldThread.copy(alpha = 0.65f), style = Stroke(width = 1.8.dp.toPx()))

                    // سرترنج بالا و پایین
                    val sarRadius = minOf(rx, ry) * 0.24f
                    listOf(cy - ry - sarRadius * 0.85f, cy + ry + sarRadius * 0.85f).forEach { sy ->
                        if (sy - sarRadius > innerInset && sy + sarRadius < h - innerInset) {
                            drawCircle(indigoSpandrel.copy(alpha = 0.78f), sarRadius, Offset(cx, sy))
                            drawCircle(goldThread.copy(alpha = 0.6f), sarRadius, Offset(cx, sy), style = Stroke(width = 1.2.dp.toPx()))
                        }
                    }

                    // ۶. گل هشت‌پر ظریف درون ترنج
                    val innerStarR = minOf(rx, ry) * 0.46f
                    for (i in 0 until 8) {
                        val angle = i * (PI / 4.0)
                        val ex = cx + (cos(angle) * innerStarR).toFloat()
                        val ey = cy + (sin(angle) * innerStarR).toFloat()
                        drawLine(
                            color = goldThread.copy(alpha = 0.45f),
                            start = Offset(cx, cy),
                            end = Offset(ex, ey),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                    drawCircle(
                        color = ivoryThread.copy(alpha = 0.4f),
                        radius = innerStarR * 0.55f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // ۷. حجاب کنتراست ملایم در مرکز برای خوانایی کارت‌ها
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = centerVeilAlpha),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = maxOf(w, h) * 0.55f
                        ),
                        topLeft = Offset(innerInset, innerInset),
                        size = Size((w - innerInset * 2).coerceAtLeast(0f), (h - innerInset * 2).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    )
                },
            content = content
        )
    }
}

/**
 * میز دایره‌ای/شعاعی پرانرژی برای «اونو» با تغییر رنگ نرم بر اساس رنگ فعال،
 * حالت شب UNO Flip و کمان‌های برجسته جهت گردش ساعت‌گرد / پادساعت‌گرد.
 */
@Composable
fun UnoRadialPartyTable(
    activeRingColor: Color,
    isClockwise: Boolean,
    isDarkFlipSide: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val animatedCore by animateColorAsState(
        targetValue = if (isDarkFlipSide) UnoFlipDarkArenaBack else activeRingColor,
        animationSpec = tween(durationMillis = 320),
        label = "unoTableCore"
    )
    val animatedRim by animateColorAsState(
        targetValue = activeRingColor,
        animationSpec = tween(durationMillis = 320),
        label = "unoTableRim"
    )

    val centerColor = if (isDarkFlipSide) {
        UnoFlipDarkArenaBack
    } else if (isDark) {
        animatedCore.copy(alpha = 0.34f)
    } else {
        animatedCore.copy(alpha = 0.24f)
    }
    val edgeColor = if (isDarkFlipSide) {
        Color(0xFF0E081B)
    } else if (isDark) {
        Color(0xFF0E1422)
    } else {
        animatedCore.copy(alpha = 0.08f)
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = if (isDarkFlipSide) UnoFlipDarkArenaBack else MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, animatedRim.copy(alpha = 0.85f)),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@drawBehind
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    val radius = maxOf(w, h) * 0.65f

                    // گرادیان شعاعی درخشان میز اونو
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                animatedRim.copy(alpha = if (isDarkFlipSide) 0.42f else 0.36f),
                                centerColor,
                                edgeColor
                            ),
                            center = Offset(cx, cy),
                            radius = radius
                        )
                    )

                    // پرتوهای ملایم آفتابی (Sunburst rays)
                    val rayCount = 12
                    val rayColor = if (isDarkFlipSide) {
                        animatedRim.copy(alpha = 0.14f)
                    } else {
                        animatedRim.copy(alpha = 0.11f)
                    }
                    for (i in 0 until rayCount) {
                        val a1 = (i * (2.0 * PI / rayCount))
                        val a2 = a1 + (PI / rayCount) * 0.45
                        val rayPath = Path().apply {
                            moveTo(cx, cy)
                            lineTo(cx + (cos(a1) * radius).toFloat(), cy + (sin(a1) * radius).toFloat())
                            lineTo(cx + (cos(a2) * radius).toFloat(), cy + (sin(a2) * radius).toFloat())
                            close()
                        }
                        drawPath(rayPath, rayColor)
                    }

                    // حلقه مرکزی و کمان‌های جهت چرخش ساعت‌گرد / پادساعت‌گرد پیرامون کارت‌های وسط
                    val orbitDiameter = minOf(w * 0.72f, h * 0.80f).coerceAtLeast(120.dp.toPx())
                    val orbitLeft = cx - orbitDiameter / 2f
                    val orbitTop = cy - orbitDiameter / 2f
                    val arrowColor = if (isDarkFlipSide) UnoFlipDarkArenaRim.copy(alpha = 0.85f) else animatedRim.copy(alpha = 0.85f)
                    val strokeW = 3.2.dp.toPx()

                    drawCircle(
                        color = arrowColor.copy(alpha = 0.18f),
                        radius = orbitDiameter / 2f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    // دو کمان متقارن دور دسته وسط با سرپیکان واضح
                    val arcConfigs = listOf(-42f to 84f, 138f to 84f)
                    arcConfigs.forEach { (startDeg, sweepDeg) ->
                        drawArc(
                            color = arrowColor,
                            startAngle = startDeg,
                            sweepAngle = sweepDeg,
                            useCenter = false,
                            topLeft = Offset(orbitLeft, orbitTop),
                            size = Size(orbitDiameter, orbitDiameter),
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        val tipDeg = if (isClockwise) startDeg + sweepDeg else startDeg
                        val tangentSign = if (isClockwise) 1.0 else -1.0
                        val rad = tipDeg * (PI / 180.0)
                        val r = orbitDiameter / 2f
                        val tx = cx + (cos(rad) * r).toFloat()
                        val ty = cy + (sin(rad) * r).toFloat()
                        val tangentAngle = rad + tangentSign * (PI / 2.0)
                        val arrowLen = 9.dp.toPx()
                        val spread = 0.55
                        val p1x = tx - (cos(tangentAngle - spread) * arrowLen).toFloat()
                        val p1y = ty - (sin(tangentAngle - spread) * arrowLen).toFloat()
                        val p2x = tx - (cos(tangentAngle + spread) * arrowLen).toFloat()
                        val p2y = ty - (sin(tangentAngle + spread) * arrowLen).toFloat()
                        val headPath = Path().apply {
                            moveTo(tx, ty)
                            lineTo(p1x, p1y)
                            lineTo(p2x, p2y)
                            close()
                        }
                        drawPath(headPath, arrowColor)
                    }
                },
            content = content
        )
    }
}

/**
 * چیدمان بادبزنی و هم‌پوشان کارت‌های دست بازیکن بدون اسکرول افقی برای دست‌های معمول.
 * کارت انتخاب‌شده با zIndex بالاتر روی همسایه‌ها می‌آید تا لمس و دید آن کاملاً بی‌نقص باشد.
 */
@Composable
fun <T> FannedCardsRow(
    items: List<T>,
    cardWidth: Dp,
    cardHeight: Dp,
    isSelected: (T) -> Boolean,
    modifier: Modifier = Modifier,
    isPlayable: (T) -> Boolean = { false },
    liftHeadroom: Dp = 18.dp,
    maxFanAngleDeg: Float = 7.5f,
    cardContent: @Composable (index: Int, item: T) -> Unit
) {
    if (items.isEmpty()) return

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        val count = items.size
        val availableWidth = maxWidth - 8.dp
        val maxStep = cardWidth + 6.dp
        val step = if (count <= 1) {
            0.dp
        } else {
            val rawFitStep = (availableWidth - cardWidth) / (count - 1)
            rawFitStep.coerceIn(14.dp, maxStep)
        }
        val totalSpanWidth = cardWidth + step * (count - 1).coerceAtLeast(0)
        val containerWidth = totalSpanWidth.coerceAtMost(availableWidth)
        val midIndex = (count - 1) / 2f
        val fanStepDeg = if (count <= 1) 0f else (maxFanAngleDeg * 2f / (count - 1).coerceAtLeast(1)).coerceAtMost(4.5f)
        val arcDropMax = if (count <= 2) 0.dp else 6.dp

        val bottomHeadroom = 6.dp

        Box(
            modifier = Modifier
                .size(width = containerWidth, height = cardHeight + liftHeadroom + arcDropMax + bottomHeadroom),
            contentAlignment = Alignment.BottomStart
        ) {
            items.forEachIndexed { idx, item ->
                val selected = isSelected(item)
                val playable = isPlayable(item)
                val delta = idx - midIndex
                val normalized = if (midIndex <= 0f) 0f else delta / midIndex
                val fanAngle = if (selected) 0f else delta * fanStepDeg
                val arcOffsetY = if (selected) 0.dp else (arcDropMax * (abs(normalized) * abs(normalized)))
                val xOffset = if (count == 1) {
                    ((containerWidth - cardWidth) / 2f).coerceAtLeast(0.dp)
                } else {
                    step * idx
                }
                val cardZIndex = when {
                    selected -> (count * 2 + 40).toFloat()
                    playable -> (count + 10 + idx).toFloat()
                    else -> idx.toFloat()
                }

                Box(
                    modifier = Modifier
                        .offset(x = xOffset, y = -(arcDropMax - arcOffsetY) - bottomHeadroom)
                        .zIndex(cardZIndex)
                        .graphicsLayer {
                            rotationZ = fanAngle
                        }
                ) {
                    cardContent(idx, item)
                }
            }
        }
    }
}

/**
 * نمایش مینیاتوری پشت‌کارت‌های بادبزنی حریفان (بدون افشای هیچ کارتی).
 */
@Composable
fun FannedMiniatureCardBacks(
    cardCount: Int,
    isUnoStyle: Boolean = false,
    isDarkFlipSide: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visibleCount = cardCount.coerceIn(0, 4)
    if (visibleCount == 0) {
        Text(
            text = "۰",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    val backColor = when {
        isUnoStyle && isDarkFlipSide -> UnoFlipDarkArenaBack
        isUnoStyle -> UnoObsidianBack
        else -> PlayingCardBackIndigo
    }
    val borderColor = when {
        isUnoStyle && isDarkFlipSide -> UnoFlipDarkArenaRim
        isUnoStyle -> UnoCardIvoryRim
        else -> PlayingCardBackGoldTrim
    }
    val accentColor = when {
        isUnoStyle && isDarkFlipSide -> UnoPurpleVivid
        isUnoStyle -> UnoRedVivid
        else -> PlayingCardBackGoldTrim
    }

    val miniW = 14.dp
    val miniH = 20.dp
    val step = 6.dp
    val totalW = miniW + step * (visibleCount - 1)
    val mid = (visibleCount - 1) / 2f

    Box(
        modifier = modifier.size(width = totalW + 4.dp, height = miniH + 3.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        for (i in 0 until visibleCount) {
            val angle = (i - mid) * 7f
            Box(
                modifier = Modifier
                    .offset(x = step * i + 2.dp, y = (-1).dp)
                    .zIndex(i.toFloat())
                    .graphicsLayer { rotationZ = angle }
                    .size(width = miniW, height = miniH)
                    .clip(RoundedCornerShape(3.dp))
                    .background(backColor)
                    .border(1.dp, borderColor.copy(alpha = 0.85f), RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 7.dp, height = 4.dp)
                        .graphicsLayer { rotationZ = -20f }
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.9f))
                        .border(0.6.dp, if (isUnoStyle && !isDarkFlipSide) UnoYellowVivid else borderColor, CircleShape)
                )
            }
        }
    }
}

/**
 * چیدمان پیرامونی صندلی حریفان در بالای میز (متناسب با تعداد بازیکنان و صفحه‌های فشرده).
 */
@Composable
fun TabletopOpponentsPerimeter(
    opponentCount: Int,
    modifier: Modifier = Modifier,
    itemContent: @Composable (index: Int, modifier: Modifier) -> Unit
) {
    if (opponentCount <= 0) return

    when {
        opponentCount == 1 -> {
            Box(
                modifier = modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                itemContent(0, Modifier)
            }
        }
        opponentCount <= 3 -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top
            ) {
                for (i in 0 until opponentCount) {
                    itemContent(i, Modifier.weight(1f, fill = false))
                }
            }
        }
        else -> {
            val rows = (0 until opponentCount).toList().chunked(3)
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEach { rowIndices ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Top
                    ) {
                        rowIndices.forEach { idx ->
                            itemContent(idx, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
