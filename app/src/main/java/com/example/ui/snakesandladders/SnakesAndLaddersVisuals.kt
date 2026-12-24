package com.example.ui.snakesandladders

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.snakesandladders.SnakesAndLaddersBoard
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersMode
import com.example.game.snakesandladders.SnakesAndLaddersPlayerState
import com.example.game.snakesandladders.SnakesAndLaddersSpecialTile
import com.example.game.snakesandladders.SnakesAndLaddersState
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val SnakesBoardWoodFrame = Color(0xFF4A2B15)
private val SnakesBoardGoldTrim = Color(0xFFD9A441)
private val SnakesTileLight = Color(0xFFF6EBD2)
private val SnakesTileDark = Color(0xFF28634B)
private val SnakesTileMid = Color(0xFFD9B87A)
private val SnakesTileGoal = Color(0xFFE0A835)
private val SnakesTileStart = Color(0xFFBA6542)

private val SnakesPlayerPalette: List<Color> = listOf(
    Color(0xFFD93848), // Ruby Red
    Color(0xFF2563EB), // Royal Blue
    Color(0xFFEAB308), // Saffron Gold
    Color(0xFF10B981)  // Emerald Green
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
 * صفحه ۱۰×۱۰ مارپیچی «مار و پله» با Canvas اختصاصی درون چیدمان صریح LTR
 * تا مختصات خانه‌های ۱..۱۰۰، مارها، پله‌ها و مهره‌ها در رابط RTL برعکس نشوند.
 * بدون هیچ `rememberInfiniteTransition`.
 */
@Composable
fun SnakesAndLaddersBoardView(
    state: SnakesAndLaddersState,
    modifier: Modifier = Modifier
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
            shape = RoundedCornerShape(16.dp),
            color = SnakesBoardWoodFrame,
            border = BorderStroke(2.dp, SnakesBoardGoldTrim),
            shadowElevation = 6.dp,
            modifier = modifier
                .aspectRatio(1f)
                .testTag("snakes_board_canvas")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val side = minOf(size.width, size.height)
                    if (side <= 4f) return@Canvas
                    val cell = side / SnakesAndLaddersConstants.GRID_DIM.toFloat()

                    // 1. Draw 10x10 serpentine tiles
                    drawSerpentineTiles(
                        side = side,
                        cell = cell,
                        isPartyMode = isPartyMode,
                        persianLabels = persianLabels,
                        numberPaint = numberPaint,
                        badgePaint = badgePaint
                    )

                    // 2. Draw wooden ladders behind snakes and pawns
                    for ((bottom, top) in SnakesAndLaddersBoard.LADDERS) {
                        val pStart = SnakesAndLaddersBoard.tileCenterNormalized(bottom)
                        val pEnd = SnakesAndLaddersBoard.tileCenterNormalized(top)
                        drawWoodenLadder(
                            start = Offset(pStart.xNorm * side, pStart.yNorm * side),
                            end = Offset(pEnd.xNorm * side, pEnd.yNorm * side),
                            cell = cell
                        )
                    }

                    // 3. Draw curved emerald & coral snakes
                    SnakesAndLaddersBoard.SNAKES.entries.forEachIndexed { idx, (head, tail) ->
                        val pHead = SnakesAndLaddersBoard.tileCenterNormalized(head)
                        val pTail = SnakesAndLaddersBoard.tileCenterNormalized(tail)
                        drawCurvedSnake(
                            head = Offset(pHead.xNorm * side, pHead.yNorm * side),
                            tail = Offset(pTail.xNorm * side, pTail.yNorm * side),
                            cell = cell,
                            flipCurve = idx % 2 == 0,
                            useCoralAccent = idx % 3 == 1
                        )
                    }

                    // 4. Draw pawns grouped by tile with multi-pawn clustering offset
                    drawPlayersOnBoard(
                        players = state.players,
                        activePlayerId = activePlayerId,
                        side = side,
                        cell = cell
                    )

                    // 5. Crisp outer gold border around the grid
                    drawRect(
                        color = SnakesBoardGoldTrim.copy(alpha = 0.85f),
                        topLeft = Offset.Zero,
                        size = Size(side, side),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSerpentineTiles(
    side: Float,
    cell: Float,
    isPartyMode: Boolean,
    persianLabels: Array<String>,
    numberPaint: Paint,
    badgePaint: Paint
) {
    val dim = SnakesAndLaddersConstants.GRID_DIM
    numberPaint.textSize = (cell * 0.255f).coerceAtLeast(8f)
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
            val fill = when {
                tile == SnakesAndLaddersConstants.BOARD_SIZE -> SnakesTileGoal
                tile == 1 -> SnakesTileStart
                special != null -> snakesSpecialTileColor(special).copy(alpha = 0.28f)
                (row + col) % 2 == 0 -> SnakesTileLight
                tile % 5 == 0 -> SnakesTileMid.copy(alpha = 0.62f)
                else -> SnakesTileDark
            }
            drawRect(
                color = if (special != null) Color(0xFFF6EFE0) else fill,
                topLeft = topLeft,
                size = Size(cell, cell)
            )
            if (special != null) {
                drawRect(
                    color = fill,
                    topLeft = topLeft,
                    size = Size(cell, cell)
                )
            }

            // Subtle inner tile grid stroke
            drawRect(
                color = Color(0x2E3B2314),
                topLeft = topLeft,
                size = Size(cell, cell),
                style = Stroke(width = 0.7f)
            )

            // Draw Persian tile number
            val isDarkBg = fill == SnakesTileDark || fill == SnakesTileStart
            numberPaint.color = when {
                tile == SnakesAndLaddersConstants.BOARD_SIZE -> Color(0xFF2B1805).toArgb()
                isDarkBg -> Color(0xFFF8F2E4).toArgb()
                else -> Color(0xFF2B1D12).toArgb()
            }
            drawContext.canvas.nativeCanvas.drawText(
                persianLabels[tile],
                topLeft.x + cell - cell * 0.1f,
                topLeft.y + cell * 0.28f,
                numberPaint
            )

            // Special tile badge strictly in PARTY_CHALLENGE mode
            if (special != null) {
                val badgeColor = snakesSpecialTileColor(special)
                val center = Offset(topLeft.x + cell * 0.5f, topLeft.y + cell * 0.64f)
                val r = cell * 0.26f
                drawCircle(color = badgeColor, radius = r, center = center)
                drawCircle(color = Color.White.copy(alpha = 0.9f), radius = r, center = center, style = Stroke(width = 1.2f))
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
                // Crown-like star dot on tile 100
                drawCircle(
                    color = Color(0xFFFFF8DC),
                    radius = cell * 0.16f,
                    center = Offset(topLeft.x + cell * 0.36f, topLeft.y + cell * 0.68f)
                )
                drawCircle(
                    color = Color(0xFF78350F),
                    radius = cell * 0.08f,
                    center = Offset(topLeft.x + cell * 0.36f, topLeft.y + cell * 0.68f)
                )
            }
        }
    }
}

private fun DrawScope.drawWoodenLadder(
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
    val halfWidth = cell * 0.18f

    val sLeft = Offset(start.x + nx * halfWidth, start.y + ny * halfWidth)
    val sRight = Offset(start.x - nx * halfWidth, start.y - ny * halfWidth)
    val eLeft = Offset(end.x + nx * halfWidth, end.y + ny * halfWidth)
    val eRight = Offset(end.x - nx * halfWidth, end.y - ny * halfWidth)
    val shadowShift = Offset(1.5f, 2f)

    // Shadow under rails
    drawLine(Color(0x40000000), sLeft + shadowShift, eLeft + shadowShift, cell * 0.11f, StrokeCap.Round)
    drawLine(Color(0x40000000), sRight + shadowShift, eRight + shadowShift, cell * 0.11f, StrokeCap.Round)

    // Rungs
    val rungCount = (dist / (cell * 0.42f)).toInt().coerceIn(3, 14)
    for (i in 1 until rungCount) {
        val t = i.toFloat() / rungCount.toFloat()
        val rStart = Offset(sLeft.x + (eLeft.x - sLeft.x) * t, sLeft.y + (eLeft.y - sLeft.y) * t)
        val rEnd = Offset(sRight.x + (eRight.x - sRight.x) * t, sRight.y + (eRight.y - sRight.y) * t)
        drawLine(Color(0xFF5A3314), rStart, rEnd, cell * 0.105f, StrokeCap.Round)
        drawLine(Color(0xFFF6D485), rStart, rEnd, cell * 0.055f, StrokeCap.Round)
    }

    // Outer wooden rails
    drawLine(Color(0xFF4F2B11), sLeft, eLeft, cell * 0.125f, StrokeCap.Round)
    drawLine(Color(0xFF4F2B11), sRight, eRight, cell * 0.125f, StrokeCap.Round)
    drawLine(Color(0xFFE5B14B), sLeft, eLeft, cell * 0.068f, StrokeCap.Round)
    drawLine(Color(0xFFE5B14B), sRight, eRight, cell * 0.068f, StrokeCap.Round)
}

private fun DrawScope.drawCurvedSnake(
    head: Offset,
    tail: Offset,
    cell: Float,
    flipCurve: Boolean,
    useCoralAccent: Boolean
) {
    val dx = tail.x - head.x
    val dy = tail.y - head.y
    val dist = hypot(dx, dy)
    if (dist < 1f) return
    val nx = -dy / dist
    val ny = dx / dist
    val bendSign = if (flipCurve) 1f else -1f
    val amp = (cell * 0.72f).coerceAtMost(dist * 0.35f) * bendSign

    val c1 = Offset(head.x + dx * 0.3f + nx * amp, head.y + dy * 0.3f + ny * amp)
    val c2 = Offset(head.x + dx * 0.7f - nx * amp, head.y + dy * 0.7f - ny * amp)

    val path = Path().apply {
        moveTo(head.x, head.y)
        cubicTo(c1.x, c1.y, c2.x, c2.y, tail.x, tail.y)
    }
    val shadowPath = Path().apply {
        moveTo(head.x + 1.5f, head.y + 2f)
        cubicTo(c1.x + 1.5f, c1.y + 2f, c2.x + 1.5f, c2.y + 2f, tail.x + 1.5f, tail.y + 2f)
    }

    val bodyColor = if (useCoralAccent) Color(0xFFC24136) else Color(0xFF177A52)
    val stripeColor = if (useCoralAccent) Color(0xFFF6C26B) else Color(0xFFEF6C5D)
    val headOutline = if (useCoralAccent) Color(0xFF7F1D1D) else Color(0xFF0E4931)

    drawPath(shadowPath, color = Color(0x3D000000), style = Stroke(width = cell * 0.25f, cap = StrokeCap.Round))
    drawPath(path, color = headOutline, style = Stroke(width = cell * 0.23f, cap = StrokeCap.Round))
    drawPath(path, color = bodyColor, style = Stroke(width = cell * 0.175f, cap = StrokeCap.Round))
    drawPath(
        path,
        color = stripeColor,
        style = Stroke(
            width = cell * 0.085f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.16f, cell * 0.18f))
        )
    )

    // Snake head
    val angle = atan2(head.y - c1.y, head.x - c1.x)
    val headR = cell * 0.22f
    drawCircle(color = headOutline, radius = headR * 1.1f, center = head)
    drawCircle(color = bodyColor, radius = headR, center = head)

    // Tiny golden eyes
    val eyeOffset = headR * 0.42f
    val eyeAngle1 = angle + 0.6f
    val eyeAngle2 = angle - 0.6f
    val eye1 = Offset(head.x + cos(eyeAngle1) * eyeOffset, head.y + sin(eyeAngle1) * eyeOffset)
    val eye2 = Offset(head.x + cos(eyeAngle2) * eyeOffset, head.y + sin(eyeAngle2) * eyeOffset)
    drawCircle(color = Color(0xFFFDE047), radius = headR * 0.25f, center = eye1)
    drawCircle(color = Color(0xFFFDE047), radius = headR * 0.25f, center = eye2)
    drawCircle(color = Color(0xFF111827), radius = headR * 0.11f, center = eye1)
    drawCircle(color = Color(0xFF111827), radius = headR * 0.11f, center = eye2)

    // Forked red tongue peeking out
    val tongueTip = Offset(head.x + cos(angle) * headR * 1.65f, head.y + sin(angle) * headR * 1.65f)
    val fork1 = Offset(tongueTip.x + cos(angle + 0.55f) * headR * 0.38f, tongueTip.y + sin(angle + 0.55f) * headR * 0.38f)
    val fork2 = Offset(tongueTip.x + cos(angle - 0.55f) * headR * 0.38f, tongueTip.y + sin(angle - 0.55f) * headR * 0.38f)
    drawLine(Color(0xFFEF4444), head + Offset(cos(angle) * headR, sin(angle) * headR), tongueTip, 1.8f, StrokeCap.Round)
    drawLine(Color(0xFFEF4444), tongueTip, fork1, 1.4f, StrokeCap.Round)
    drawLine(Color(0xFFEF4444), tongueTip, fork2, 1.4f, StrokeCap.Round)
}

private fun DrawScope.drawPlayersOnBoard(
    players: List<SnakesAndLaddersPlayerState>,
    activePlayerId: com.example.governance.PlayerId?,
    side: Float,
    cell: Float
) {
    // Players at position 0 sit just off tile 1 visually clustered near bottom-left start edge
    val grouped = players.groupBy { if (it.position <= 0) 1 else it.position.coerceIn(1, SnakesAndLaddersConstants.BOARD_SIZE) }
    val clusterOffsets = listOf(
        Offset(-0.18f, -0.16f),
        Offset(0.18f, -0.16f),
        Offset(-0.18f, 0.18f),
        Offset(0.18f, 0.18f)
    )

    for ((tile, occupants) in grouped) {
        val baseNorm = SnakesAndLaddersBoard.tileCenterNormalized(tile)
        val base = Offset(baseNorm.xNorm * side, baseNorm.yNorm * side)
        occupants.forEachIndexed { idx, player ->
            val offset = if (occupants.size == 1) {
                Offset.Zero
            } else {
                val raw = clusterOffsets[idx % clusterOffsets.size]
                Offset(raw.x * cell, raw.y * cell)
            }
            val startShift = if (player.position <= 0) Offset(-cell * 0.12f, cell * 0.18f) else Offset.Zero
            val center = base + offset + startShift
            val isActive = player.playerId == activePlayerId
            val pawnRadius = if (occupants.size == 1) cell * 0.25f else cell * 0.19f
            val pawnColor = snakesPlayerColor(player.colorIndex)

            // Static active player halo (zero rememberInfiniteTransition)
            if (isActive) {
                drawCircle(
                    color = Color(0xFFFDE047).copy(alpha = 0.42f),
                    radius = pawnRadius * 1.48f,
                    center = center
                )
                drawCircle(
                    color = Color(0xFFFACC15),
                    radius = pawnRadius * 1.48f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Ground shadow
            drawCircle(
                color = Color(0x55000000),
                radius = pawnRadius,
                center = center + Offset(1.2f, 2.2f)
            )
            // Glossy token body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(pawnColor.copy(alpha = 0.92f), pawnColor, Color(0xFF1F2937).copy(alpha = 0.55f)),
                    center = center - Offset(pawnRadius * 0.28f, pawnRadius * 0.28f),
                    radius = pawnRadius * 1.4f
                ),
                radius = pawnRadius,
                center = center
            )
            drawCircle(
                color = if (player.position <= 0) Color(0xFFE5E7EB) else Color.White,
                radius = pawnRadius,
                center = center,
                style = Stroke(width = if (isActive) 2.2f else 1.6f)
            )
            // Specular highlight dot
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = pawnRadius * 0.26f,
                center = center - Offset(pawnRadius * 0.3f, pawnRadius * 0.3f)
            )

            // Mini shield indicator dot if player holds a shield
            if (player.shields > 0) {
                val sc = Offset(center.x + pawnRadius * 0.72f, center.y - pawnRadius * 0.72f)
                drawCircle(color = Color(0xFF0284C7), radius = pawnRadius * 0.42f, center = sc)
                drawCircle(color = Color.White, radius = pawnRadius * 0.42f, center = sc, style = Stroke(width = 1.2f))
            }
            // Mini frost dot if player is frozen
            if (player.frozenTurns > 0) {
                val fc = Offset(center.x - pawnRadius * 0.72f, center.y - pawnRadius * 0.72f)
                drawCircle(color = Color(0xFF0D9488), radius = pawnRadius * 0.4f, center = fc)
                drawCircle(color = Color(0xFFCCFBF1), radius = pawnRadius * 0.4f, center = fc, style = Stroke(width = 1.2f))
            }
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
