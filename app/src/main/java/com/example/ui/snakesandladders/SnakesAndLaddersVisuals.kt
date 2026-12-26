package com.example.ui.snakesandladders

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.snakesandladders.NormalizedTilePoint
import com.example.game.snakesandladders.SnakesAndLaddersBoard
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersMode
import com.example.game.snakesandladders.SnakesAndLaddersPlayerState
import com.example.game.snakesandladders.SnakesAndLaddersSpecialTile
import com.example.game.snakesandladders.SnakesAndLaddersState
import com.example.governance.PlayerId
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import com.example.ui.motion.TileImpactRipple
import com.example.ui.motion.drawTurnedPawn3D
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val SnakesBoardWoodLight = Color(0xFF7B4A26)
private val SnakesBoardWoodMid = Color(0xFF543016)
private val SnakesBoardWoodDark = Color(0xFF2E1709)
private val SnakesBoardGoldTrim = Color(0xFFE0B24C)
private val SnakesTileCream = Color(0xFFFFF8E7)
private val SnakesTileMint = Color(0xFFD2EDD5)
private val SnakesTileHoney = Color(0xFFFCE7B2)
private val SnakesTileGoal = Color(0xFFF5B82E)
private val SnakesTileStart = Color(0xFFD96B43)

private val SnakesPlayerPalette: List<Color> = listOf(
    Color(0xFFE11D48), // یاقوتی
    Color(0xFF2563EB), // آبی سلطنتی
    Color(0xFFF59E0B), // طلایی
    Color(0xFF10B981)  // زمردی
)

fun snakesPlayerColor(colorIndex: Int): Color =
    SnakesPlayerPalette[colorIndex.floorMod(SnakesPlayerPalette.size)]

private fun Int.floorMod(modulus: Int): Int {
    val r = this % modulus
    return if (r < 0) r + modulus else r
}

fun snakesSpecialTileColor(tile: SnakesAndLaddersSpecialTile): Color = when (tile) {
    SnakesAndLaddersSpecialTile.SHIELD -> Color(0xFF0284C7)
    SnakesAndLaddersSpecialTile.BONUS_ROLL -> Color(0xFFD97706)
    SnakesAndLaddersSpecialTile.SWAP_CHOICE -> Color(0xFF7C3AED)
    SnakesAndLaddersSpecialTile.FREEZE_TURN -> Color(0xFF0D9488)
}

/**
 * وضعیت بصری متحرک هر مهره روی صفحه ۱۰×۱۰ مار و پله (نرمال‌شده ۰..۱).
 */
data class SnakesPawnVisualState(
    val xNorm: Float,
    val yNorm: Float,
    val liftNorm: Float = 0f,
    val scaleMultiplier: Float = 1f,
    val shakeOffsetXNorm: Float = 0f
)

/**
 * موج دایره‌ای فرود مهره در خانه مقصد.
 */
data class SnakesBoardRipple(
    val xNorm: Float,
    val yNorm: Float,
    val color: Color,
    val triggerSeq: Int
)

/**
 * افکت جرقه/برخورد روی پایه پله یا سر مار.
 */
data class SnakesBoardBurst(
    val xNorm: Float,
    val yNorm: Float,
    val style: ImpactBurstStyle,
    val triggerSeq: Int
)

/**
 * نقاط کنترل منحنی مکعبی بزیه مشترک بین رسم بدنه مار و انیمیشن سر خوردن مهره روی آن.
 */
data class SnakesCubicCurve(
    val p0: Offset,
    val c1: Offset,
    val c2: Offset,
    val p3: Offset
)

/**
 * محاسبه منحنی مکعبی بزیه یک مار در فضای نرمال‌شده (`0..1`) یا پیکسل (`side`).
 * تضمین می‌کند مهره دقیقاً روی خط بدنه مار سر می‌خورد!
 */
internal fun snakeCubicCurveFor(
    headTile: Int,
    tailTile: Int,
    side: Float = 1f
): SnakesCubicCurve {
    val pHeadNorm = SnakesAndLaddersBoard.tileCenterNormalized(headTile)
    val pTailNorm = SnakesAndLaddersBoard.tileCenterNormalized(tailTile)
    val head = Offset(pHeadNorm.xNorm * side, pHeadNorm.yNorm * side)
    val tail = Offset(pTailNorm.xNorm * side, pTailNorm.yNorm * side)
    val cell = side / SnakesAndLaddersConstants.GRID_DIM.toFloat()

    val idx = SnakesAndLaddersBoard.SNAKES.keys.indexOf(headTile).coerceAtLeast(0)
    val flipCurve = idx % 2 == 0

    val dx = tail.x - head.x
    val dy = tail.y - head.y
    val dist = hypot(dx, dy).coerceAtLeast(1e-4f)
    val nx = -dy / dist
    val ny = dx / dist
    val bendSign = if (flipCurve) 1f else -1f
    val amp = (cell * 0.78f).coerceAtMost(dist * 0.36f) * bendSign

    val c1 = Offset(head.x + dx * 0.30f + nx * amp, head.y + dy * 0.30f + ny * amp)
    val c2 = Offset(head.x + dx * 0.70f - nx * amp, head.y + dy * 0.70f - ny * amp)
    return SnakesCubicCurve(p0 = head, c1 = c1, c2 = c2, p3 = tail)
}

internal fun evalCubicBezier(curve: SnakesCubicCurve, t: Float): Offset {
    val u = (1f - t.coerceIn(0f, 1f))
    val tt = t.coerceIn(0f, 1f)
    val b0 = u * u * u
    val b1 = 3f * u * u * tt
    val b2 = 3f * u * tt * tt
    val b3 = tt * tt * tt
    return Offset(
        x = b0 * curve.p0.x + b1 * curve.c1.x + b2 * curve.c2.x + b3 * curve.p3.x,
        y = b0 * curve.p0.y + b1 * curve.c1.y + b2 * curve.c2.y + b3 * curve.p3.y
    )
}

internal fun snakesTileCenterNormWithStartOffset(tile: Int): NormalizedTilePoint {
    if (tile <= 0) {
        val base = SnakesAndLaddersBoard.tileCenterNormalized(1)
        return NormalizedTilePoint(base.xNorm - 0.015f, base.yNorm + 0.022f)
    }
    return SnakesAndLaddersBoard.tileCenterNormalized(tile.coerceIn(1, SnakesAndLaddersConstants.BOARD_SIZE))
}

/**
 * صفحه ۱۰×۱۰ مارپیچی سه‌بعدی «مار و پله» با قاب چوبی گردویی، خانه‌های شاد شماره‌گذاری‌شده،
 * نردبان‌های چوبی سه‌بعدی، مارهای خمیده و بانمک با دم باریک‌شونده و مهره‌های خراطی‌شده [drawTurnedPawn3D].
 */
@Composable
fun SnakesAndLaddersBoardView(
    state: SnakesAndLaddersState,
    modifier: Modifier = Modifier,
    visualOverrides: Map<PlayerId, SnakesPawnVisualState> = emptyMap(),
    landingRipple: SnakesBoardRipple? = null,
    activeBurst: SnakesBoardBurst? = null
) {
    val numberPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val badgePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val persianLabels = remember {
        Array(SnakesAndLaddersConstants.BOARD_SIZE + 1) { tile ->
            if (tile == 0) "" else PersianDigits.format(tile)
        }
    }

    val isPartyMode = state.rulesConfig.mode == SnakesAndLaddersMode.PARTY_CHALLENGE
    val activePlayerId = state.activePlayer?.playerId

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SnakesBoardWoodDark,
            border = BorderStroke(
                width = 2.5.dp,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFFE599), SnakesBoardGoldTrim, Color(0xFF9C6B19), SnakesBoardGoldTrim)
                )
            ),
            shadowElevation = 10.dp,
            modifier = modifier
                .aspectRatio(1f)
                .testTag("snakes_board_canvas")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(7.dp)
            ) {
                val sidePx = with(LocalDensity.current) { minOf(maxWidth, maxHeight).toPx() }
                val density = LocalDensity.current

                // لایه پس‌زمینه چوب گردو و سایه فرورفته دور تخته
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val side = minOf(size.width, size.height)
                    if (side <= 4f) return@Canvas
                    val cell = side / SnakesAndLaddersConstants.GRID_DIM.toFloat()

                    // بافت چوبی قاب بیرونی (در صورت مشاهده حاشیه)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(SnakesBoardWoodLight, SnakesBoardWoodMid, SnakesBoardWoodDark)
                        ),
                        size = Size(side, side)
                    )

                    // ۱. خانه‌های شاد ۱۰×۱۰ مارپیچی
                    drawSerpentineTiles(
                        cell = cell,
                        isPartyMode = isPartyMode,
                        persianLabels = persianLabels,
                        numberPaint = numberPaint,
                        badgePaint = badgePaint
                    )

                    // ۲. نردبان‌های چوبی سه‌بعدی با ریل موازی، سایه و میخ‌های برنجی
                    for ((bottom, top) in SnakesAndLaddersBoard.LADDERS) {
                        val pStart = SnakesAndLaddersBoard.tileCenterNormalized(bottom)
                        val pEnd = SnakesAndLaddersBoard.tileCenterNormalized(top)
                        drawWoodenLadder3D(
                            start = Offset(pStart.xNorm * side, pStart.yNorm * side),
                            end = Offset(pEnd.xNorm * side, pEnd.yNorm * side),
                            cell = cell
                        )
                    }

                    // ۳. مارهای خمیده و بانمک با بدن باریک‌شونده و منحنی دقیق بزیه
                    SnakesAndLaddersBoard.SNAKES.entries.forEachIndexed { idx, (head, tail) ->
                        val curve = snakeCubicCurveFor(head, tail, side)
                        drawIllustratedSnake3D(
                            curve = curve,
                            cell = cell,
                            paletteIndex = idx % 3
                        )
                    }

                    // ۴. مهره‌های سه‌بعدی خراطی‌شده [Pawn3D] با چیدمان گروهی و ارتفاع پرش/صعود/لغزش
                    drawTurnedPlayersOnBoard(
                        players = state.players,
                        activePlayerId = activePlayerId,
                        visualOverrides = visualOverrides,
                        side = side,
                        cell = cell
                    )

                    // ۵. حاشیه زرین ظریف و سایه داخلی دور صفحه بازی
                    drawRect(
                        color = SnakesBoardGoldTrim.copy(alpha = 0.90f),
                        topLeft = Offset.Zero,
                        size = Size(side, side),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // موج فرود روی خانه مقصد
                landingRipple?.let { ripple ->
                    TileImpactRipple(
                        center = Offset(ripple.xNorm * sidePx, ripple.yNorm * sidePx),
                        color = ripple.color,
                        trigger = ripple.triggerSeq,
                        maxRadiusPx = sidePx / 10f * 0.72f,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // انفجار/جرقه روی پایه پله یا سر مار
                activeBurst?.let { burst ->
                    val burstSizeDp = with(density) { (sidePx / 10f * 2.2f).toDp() }
                    val burstHalfPx = with(density) { burstSizeDp.toPx() / 2f }
                    ImpactBurstEffect(
                        trigger = burst.triggerSeq,
                        style = burst.style,
                        size = burstSizeDp,
                        modifier = Modifier.offset {
                            IntOffset(
                                x = (burst.xNorm * sidePx - burstHalfPx).roundToInt(),
                                y = (burst.yNorm * sidePx - burstHalfPx).roundToInt()
                            )
                        }
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSerpentineTiles(
    cell: Float,
    isPartyMode: Boolean,
    persianLabels: Array<String>,
    numberPaint: Paint,
    badgePaint: Paint
) {
    val dim = SnakesAndLaddersConstants.GRID_DIM
    numberPaint.textSize = (cell * 0.27f).coerceAtLeast(8f)
    badgePaint.textSize = (cell * 0.29f).coerceAtLeast(9f)

    for (row in 0 until dim) {
        for (col in 0 until dim) {
            val tile = SnakesAndLaddersBoard.gridCoordToTile(rowFromTop = row, colFromLeft = col)
            val special = if (isPartyMode) {
                SnakesAndLaddersBoard.specialTileAt(tile, SnakesAndLaddersMode.PARTY_CHALLENGE)
            } else {
                null
            }
            val topLeft = Offset(col * cell, row * cell)
            val baseFill = when {
                tile == SnakesAndLaddersConstants.BOARD_SIZE -> SnakesTileGoal
                tile == 1 -> SnakesTileStart
                special != null -> lerp(SnakesTileCream, snakesSpecialTileColor(special), 0.26f)
                (row + col) % 2 == 0 -> SnakesTileCream
                tile % 5 == 0 -> SnakesTileHoney
                else -> SnakesTileMint
            }

            // گرادیان ظریف و گرم برای برجسته‌شدن هر خانه
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(lerp(baseFill, Color.White, 0.25f), baseFill, lerp(baseFill, Color(0xFF785A34), 0.08f)),
                    startY = topLeft.y,
                    endY = topLeft.y + cell
                ),
                topLeft = topLeft,
                size = Size(cell, cell)
            )

            // خط ظریف جداکننده و لبه روشن بالا
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = topLeft + Offset(1f, 1f),
                end = topLeft + Offset(cell - 1f, 1f),
                strokeWidth = 1f
            )
            drawRect(
                color = Color(0x324A2E14),
                topLeft = topLeft,
                size = Size(cell, cell),
                style = Stroke(width = 0.8f)
            )

            // شماره فارسی خوانا
            numberPaint.color = when {
                tile == 1 -> Color.White.toArgb()
                tile == SnakesAndLaddersConstants.BOARD_SIZE -> Color(0xFF451A03).toArgb()
                else -> Color(0xFF2D2116).toArgb()
            }
            drawContext.canvas.nativeCanvas.drawText(
                persianLabels[tile],
                topLeft.x + cell - cell * 0.11f,
                topLeft.y + cell * 0.30f,
                numberPaint
            )

            if (special != null) {
                val badgeColor = snakesSpecialTileColor(special)
                val center = Offset(topLeft.x + cell * 0.5f, topLeft.y + cell * 0.65f)
                val r = cell * 0.25f
                drawCircle(color = Color(0x35000000), radius = r, center = center + Offset(0.8f, 1.4f))
                drawCircle(color = badgeColor, radius = r, center = center)
                drawCircle(color = Color.White.copy(alpha = 0.92f), radius = r, center = center, style = Stroke(width = 1.2f))
                val symbol = when (special) {
                    SnakesAndLaddersSpecialTile.SHIELD -> "س"
                    SnakesAndLaddersSpecialTile.BONUS_ROLL -> "+"
                    SnakesAndLaddersSpecialTile.SWAP_CHOICE -> "⇄"
                    SnakesAndLaddersSpecialTile.FREEZE_TURN -> "❄"
                }
                badgePaint.color = Color.White.toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    symbol,
                    center.x,
                    center.y + badgePaint.textSize * 0.36f,
                    badgePaint
                )
            } else if (tile == SnakesAndLaddersConstants.BOARD_SIZE) {
                // تاج زرین کوچک روی خانه ۱۰۰
                val crownCenter = Offset(topLeft.x + cell * 0.38f, topLeft.y + cell * 0.68f)
                val cw = cell * 0.28f
                val ch = cell * 0.18f
                val crown = Path().apply {
                    moveTo(crownCenter.x - cw, crownCenter.y + ch * 0.6f)
                    lineTo(crownCenter.x - cw * 0.9f, crownCenter.y - ch * 0.7f)
                    lineTo(crownCenter.x - cw * 0.35f, crownCenter.y)
                    lineTo(crownCenter.x, crownCenter.y - ch * 1.1f)
                    lineTo(crownCenter.x + cw * 0.35f, crownCenter.y)
                    lineTo(crownCenter.x + cw * 0.9f, crownCenter.y - ch * 0.7f)
                    lineTo(crownCenter.x + cw, crownCenter.y + ch * 0.6f)
                    close()
                }
                drawPath(crown, color = Color(0xFFFFFBEB))
                drawPath(crown, color = Color(0xFF92400E), style = Stroke(width = 1.3f))
            }
        }
    }
}

private fun DrawScope.drawWoodenLadder3D(
    start: Offset,
    end: Offset,
    cell: Float
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx, dy)
    if (dist < 1f) return
    val nx = -dy / dist
    val ny = dx / dist
    val halfWidth = cell * 0.19f

    val sLeft = Offset(start.x + nx * halfWidth, start.y + ny * halfWidth)
    val sRight = Offset(start.x - nx * halfWidth, start.y - ny * halfWidth)
    val eLeft = Offset(end.x + nx * halfWidth, end.y + ny * halfWidth)
    val eRight = Offset(end.x - nx * halfWidth, end.y - ny * halfWidth)
    val shadowShift = Offset(cell * 0.08f, cell * 0.11f)

    // سایه نرم افتاده زیر نردبان روی صفحه
    drawLine(Color(0x38000000), sLeft + shadowShift, eLeft + shadowShift, cell * 0.13f, StrokeCap.Round)
    drawLine(Color(0x38000000), sRight + shadowShift, eRight + shadowShift, cell * 0.13f, StrokeCap.Round)

    // پله‌های چوبی با سایه‌روشن استوانه‌ای و سایه زیر هر پله
    val rungCount = (dist / (cell * 0.42f)).toInt().coerceIn(3, 14)
    for (i in 1 until rungCount) {
        val t = i.toFloat() / rungCount.toFloat()
        val rStart = Offset(sLeft.x + (eLeft.x - sLeft.x) * t, sLeft.y + (eLeft.y - sLeft.y) * t)
        val rEnd = Offset(sRight.x + (eRight.x - sRight.x) * t, sRight.y + (eRight.y - sRight.y) * t)
        drawLine(Color(0x30000000), rStart + Offset(0f, cell * 0.045f), rEnd + Offset(0f, cell * 0.045f), cell * 0.095f, StrokeCap.Round)
        drawLine(Color(0xFF5A3012), rStart, rEnd, cell * 0.11f, StrokeCap.Round)
        drawLine(Color(0xFFD99B3E), rStart, rEnd, cell * 0.068f, StrokeCap.Round)
        drawLine(Color(0xFFFFE6A8), rStart, rEnd, cell * 0.025f, StrokeCap.Round)
    }

    // ریل‌های موازی چوبی سه‌بعدی (لبه تیره، بدنه گرم، برق نور بالا)
    listOf(sLeft to eLeft, sRight to eRight).forEach { (a, b) ->
        drawLine(Color(0xFF47250D), a, b, cell * 0.135f, StrokeCap.Round)
        drawLine(Color(0xFFBF7D28), a, b, cell * 0.088f, StrokeCap.Round)
        drawLine(Color(0xFFFDE3A2), a - Offset(nx * 0.8f, ny * 0.8f), b - Offset(nx * 0.8f, ny * 0.8f), cell * 0.032f, StrokeCap.Round)
    }

    // پرچ‌های برنجی محل اتصال پله به ریل
    for (i in 1 until rungCount) {
        val t = i.toFloat() / rungCount.toFloat()
        val rStart = Offset(sLeft.x + (eLeft.x - sLeft.x) * t, sLeft.y + (eLeft.y - sLeft.y) * t)
        val rEnd = Offset(sRight.x + (eRight.x - sRight.x) * t, sRight.y + (eRight.y - sRight.y) * t)
        drawCircle(color = Color(0xFF3E1F0A), radius = cell * 0.028f, center = rStart)
        drawCircle(color = Color(0xFF3E1F0A), radius = cell * 0.028f, center = rEnd)
    }
}

private fun DrawScope.drawIllustratedSnake3D(
    curve: SnakesCubicCurve,
    cell: Float,
    paletteIndex: Int
) {
    val (bodyColor, stripeColor, darkOutline, bellyColor) = when (paletteIndex) {
        0 -> listOf(Color(0xFF16A34A), Color(0xFFFEF08A), Color(0xFF064E3B), Color(0xFF4ADE80)) // زمردی و زرد
        1 -> listOf(Color(0xFFEA580C), Color(0xFFFDE047), Color(0xFF7C2D12), Color(0xFFFB923C)) // نارنجی و طلایی
        else -> listOf(Color(0xFF7C3AED), Color(0xFFF472B6), Color(0xFF4C1D95), Color(0xFFA78BFA)) // بنفش و صورتی
    }

    // رسم بدن باریک‌شونده با نمونه‌برداری دقیق روی منحنی مکعبی بزیه
    val segments = 28
    val pts = Array(segments + 1) { i ->
        evalCubicBezier(curve, i.toFloat() / segments.toFloat())
    }

    // ۱. سایه نرم روی زمین زیر بدن مار
    val shadowOff = Offset(cell * 0.05f, cell * 0.08f)
    for (i in 0 until segments) {
        val t = i.toFloat() / segments.toFloat()
        val width = cell * (0.28f * (1f - t * 0.72f))
        drawLine(
            color = Color(0x36000000),
            start = pts[i] + shadowOff,
            end = pts[i + 1] + shadowOff,
            strokeWidth = width * 1.05f,
            cap = StrokeCap.Round
        )
    }

    // ۲. حاشیه تیره بیرونی
    for (i in 0 until segments) {
        val t = i.toFloat() / segments.toFloat()
        val width = cell * (0.26f * (1f - t * 0.72f))
        drawLine(
            color = darkOutline,
            start = pts[i],
            end = pts[i + 1],
            strokeWidth = width,
            cap = StrokeCap.Round
        )
    }

    // ۳. بدنه اصلی شاد و رنگارنگ + لکه‌ها/نوارهای فلس‌دار متناوب
    for (i in 0 until segments) {
        val t = i.toFloat() / segments.toFloat()
        val width = cell * (0.20f * (1f - t * 0.72f))
        drawLine(
            color = bodyColor,
            start = pts[i],
            end = pts[i + 1],
            strokeWidth = width,
            cap = StrokeCap.Round
        )
        if (i in 2 until segments - 2 && i % 2 == 0) {
            drawCircle(
                color = stripeColor.copy(alpha = 0.88f),
                radius = width * 0.34f,
                center = (pts[i] + pts[i + 1]) * 0.5f
            )
        }
        // خط برق ظریف روی پشت مار برای حس حجم سه‌بعدی
        if (i < segments - 4) {
            drawLine(
                color = bellyColor.copy(alpha = 0.45f),
                start = pts[i] - Offset(0f, width * 0.16f),
                end = pts[i + 1] - Offset(0f, width * 0.16f),
                strokeWidth = (width * 0.22f).coerceAtLeast(1f),
                cap = StrokeCap.Round
            )
        }
    }

    // ۴. سر بانمک و گوشتی مار با چشمان درشت طلایی و زبان دوشاخه
    val head = curve.p0
    val angle = atan2(head.y - curve.c1.y, head.x - curve.c1.x)
    val headR = cell * 0.245f

    // سایه سر
    drawCircle(color = Color(0x40000000), radius = headR * 1.08f, center = head + shadowOff)
    // زبان قرمز دوشاخه
    val tongueStart = head + Offset(cos(angle) * headR * 0.85f, sin(angle) * headR * 0.85f)
    val tongueTip = head + Offset(cos(angle) * headR * 1.72f, sin(angle) * headR * 1.72f)
    val fork1 = tongueTip + Offset(cos(angle + 0.55f) * headR * 0.42f, sin(angle + 0.55f) * headR * 0.42f)
    val fork2 = tongueTip + Offset(cos(angle - 0.55f) * headR * 0.42f, sin(angle - 0.55f) * headR * 0.42f)
    drawLine(Color(0xFFEF4444), tongueStart, tongueTip, (cell * 0.042f).coerceAtLeast(1.8f), StrokeCap.Round)
    drawLine(Color(0xFFEF4444), tongueTip, fork1, (cell * 0.032f).coerceAtLeast(1.4f), StrokeCap.Round)
    drawLine(Color(0xFFEF4444), tongueTip, fork2, (cell * 0.032f).coerceAtLeast(1.4f), StrokeCap.Round)

    // گنبد سر با سایه‌روشن سه‌بعدی
    drawCircle(color = darkOutline, radius = headR * 1.12f, center = head)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(bellyColor, bodyColor, darkOutline),
            center = head - Offset(headR * 0.28f, headR * 0.28f),
            radius = headR * 1.6f
        ),
        radius = headR,
        center = head
    )

    // دو چشم درشت بامزه با مردمک و برق سفید
    val eyeOffset = headR * 0.48f
    listOf(angle + 0.58f, angle - 0.58f).forEach { eyeAngle ->
        val eye = Offset(head.x + cos(eyeAngle) * eyeOffset, head.y + sin(eyeAngle) * eyeOffset)
        drawCircle(color = Color.White, radius = headR * 0.30f, center = eye)
        drawCircle(color = Color(0xFF0F172A), radius = headR * 0.16f, center = eye + Offset(cos(angle) * headR * 0.06f, sin(angle) * headR * 0.06f))
        drawCircle(color = Color.White, radius = headR * 0.07f, center = eye - Offset(headR * 0.08f, headR * 0.08f))
    }
}

private fun DrawScope.drawTurnedPlayersOnBoard(
    players: List<SnakesAndLaddersPlayerState>,
    activePlayerId: PlayerId?,
    visualOverrides: Map<PlayerId, SnakesPawnVisualState>,
    side: Float,
    cell: Float
) {
    val clusterOffsets = listOf(
        Offset(-0.20f, -0.08f),
        Offset(0.20f, -0.08f),
        Offset(-0.20f, 0.20f),
        Offset(0.20f, 0.20f)
    )

    val staticGroups = players
        .filter { it.playerId !in visualOverrides }
        .groupBy { if (it.position <= 0) 1 else it.position.coerceIn(1, SnakesAndLaddersConstants.BOARD_SIZE) }

    data class DrawCmd(
        val baseCenter: Offset,
        val pawnSizePx: Float,
        val color: Color,
        val isActive: Boolean,
        val liftPx: Float,
        val shadowScale: Float,
        val shadowAlpha: Float,
        val hasShield: Boolean,
        val isFrozen: Boolean,
        val sortY: Float
    )

    val drawList = ArrayList<DrawCmd>(players.size)

    players.forEach { player ->
        val override = visualOverrides[player.playerId]
        val isActive = player.playerId == activePlayerId
        val pawnColor = snakesPlayerColor(player.colorIndex)

        if (override != null) {
            val baseCenter = Offset(
                x = (override.xNorm + override.shakeOffsetXNorm) * side,
                y = override.yNorm * side + cell * 0.22f
            )
            val liftPx = override.liftNorm * side
            val pawnSizePx = cell * 0.72f * override.scaleMultiplier
            drawList += DrawCmd(
                baseCenter = baseCenter,
                pawnSizePx = pawnSizePx,
                color = pawnColor,
                isActive = true,
                liftPx = liftPx,
                shadowScale = (1f - override.liftNorm * 3.5f).coerceIn(0.55f, 1f),
                shadowAlpha = (0.42f - override.liftNorm * 2.2f).coerceIn(0.16f, 0.44f),
                hasShield = player.shields > 0,
                isFrozen = player.frozenTurns > 0,
                sortY = 10_000f + baseCenter.y
            )
        } else {
            val tileKey = if (player.position <= 0) 1 else player.position.coerceIn(1, SnakesAndLaddersConstants.BOARD_SIZE)
            val siblings = staticGroups[tileKey].orEmpty()
            val idx = siblings.indexOfFirst { it.playerId == player.playerId }.coerceAtLeast(0)
            val baseNorm = snakesTileCenterNormWithStartOffset(player.position)
            val off = if (siblings.size <= 1) Offset.Zero else clusterOffsets[idx % clusterOffsets.size] * cell
            val center = Offset(baseNorm.xNorm * side + off.x, baseNorm.yNorm * side + off.y + cell * 0.22f)
            val pawnSizePx = if (siblings.size <= 1) cell * 0.70f else cell * 0.56f
            drawList += DrawCmd(
                baseCenter = center,
                pawnSizePx = pawnSizePx,
                color = pawnColor,
                isActive = isActive,
                liftPx = 0f,
                shadowScale = 1f,
                shadowAlpha = 0.38f,
                hasShield = player.shields > 0,
                isFrozen = player.frozenTurns > 0,
                sortY = center.y
            )
        }
    }

    drawList.sortedBy { it.sortY }.forEach { cmd ->
        drawTurnedPawn3D(
            baseCenter = cmd.baseCenter,
            pawnSize = cmd.pawnSizePx,
            color = cmd.color,
            highlightBorder = cmd.isActive,
            liftPx = cmd.liftPx,
            shadowScale = cmd.shadowScale,
            shadowAlpha = cmd.shadowAlpha
        )
        // نشان کوچک سپر / یخ کنار سر مهره
        val badgeR = cmd.pawnSizePx * 0.16f
        val headY = cmd.baseCenter.y - cmd.liftPx - cmd.pawnSizePx * 0.62f
        if (cmd.hasShield) {
            val sc = Offset(cmd.baseCenter.x + cmd.pawnSizePx * 0.28f, headY)
            drawCircle(color = Color(0xFF0284C7), radius = badgeR, center = sc)
            drawCircle(color = Color.White, radius = badgeR, center = sc, style = Stroke(width = 1.2f))
        }
        if (cmd.isFrozen) {
            val fc = Offset(cmd.baseCenter.x - cmd.pawnSizePx * 0.28f, headY)
            drawCircle(color = Color(0xFF0D9488), radius = badgeR, center = fc)
            drawCircle(color = Color(0xFFCCFBF1), radius = badgeR, center = fc, style = Stroke(width = 1.2f))
        }
    }
}

/**
 * تاس عاجی خوانا با نقطه‌های واضح برای نمایش آخرین عدد تاس روی میز.
 */
@Composable
fun SnakesDiceFace(
    value: Int,
    modifier: Modifier = Modifier
) {
    val safeVal = value.coerceIn(1, 6)
    Canvas(modifier = modifier) {
        val side = minOf(size.width, size.height)
        val topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f)
        val corner = CornerRadius(side * 0.2f, side * 0.2f)
        drawRoundRect(
            color = Color(0x33000000),
            topLeft = topLeft + Offset(0f, side * 0.05f),
            size = Size(side, side),
            cornerRadius = corner
        )
        drawRoundRect(
            color = Color(0xFFFFFCF3),
            topLeft = topLeft,
            size = Size(side, side),
            cornerRadius = corner
        )
        drawRoundRect(
            color = Color(0xFFD6BA80),
            topLeft = topLeft,
            size = Size(side, side),
            cornerRadius = corner,
            style = Stroke(width = 1.8.dp.toPx())
        )
        val pipColor = if (safeVal == 6) Color(0xFFB91C1C) else Color(0xFF1F2937)
        val pipR = side * 0.095f
        val pips: List<Pair<Float, Float>> = when (safeVal) {
            1 -> listOf(0.5f to 0.5f)
            2 -> listOf(0.28f to 0.28f, 0.72f to 0.72f)
            3 -> listOf(0.26f to 0.26f, 0.5f to 0.5f, 0.74f to 0.74f)
            4 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f)
            5 -> listOf(0.26f to 0.26f, 0.74f to 0.26f, 0.5f to 0.5f, 0.26f to 0.74f, 0.74f to 0.74f)
            else -> listOf(
                0.28f to 0.24f, 0.72f to 0.24f,
                0.28f to 0.5f, 0.72f to 0.5f,
                0.28f to 0.76f, 0.72f to 0.76f
            )
        }
        pips.forEach { (fx, fy) ->
            drawCircle(
                color = pipColor,
                radius = pipR,
                center = Offset(topLeft.x + side * fx, topLeft.y + side * fy)
            )
        }
    }
}
