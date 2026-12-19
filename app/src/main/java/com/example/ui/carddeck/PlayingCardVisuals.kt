package com.example.ui.carddeck

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.domain.model.CardBackStyle
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.theme.CardSelectionEmerald
import com.example.ui.theme.CardSelectionGold
import com.example.ui.theme.PlayingCardBackGoldTrim
import com.example.ui.theme.PlayingCardBackIndigo
import com.example.ui.theme.PlayingCardBackIndigoInner
import com.example.ui.theme.PlayingCardBlackSuit
import com.example.ui.theme.PlayingCardGoldHighlight
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.PlayingCardIvoryRim
import com.example.ui.theme.PlayingCardRedSuit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class PipCoordinate(
    val xFraction: Float,
    val yFraction: Float,
    val inverted: Boolean = false
)

private fun pipLayoutForRank(rank: PlayingRank): List<PipCoordinate> = when (rank) {
    PlayingRank.TWO -> listOf(
        PipCoordinate(0.50f, 0.17f, false),
        PipCoordinate(0.50f, 0.83f, true)
    )
    PlayingRank.THREE -> listOf(
        PipCoordinate(0.50f, 0.16f, false),
        PipCoordinate(0.50f, 0.50f, false),
        PipCoordinate(0.50f, 0.84f, true)
    )
    PlayingRank.FOUR -> listOf(
        PipCoordinate(0.28f, 0.18f, false),
        PipCoordinate(0.72f, 0.18f, false),
        PipCoordinate(0.28f, 0.82f, true),
        PipCoordinate(0.72f, 0.82f, true)
    )
    PlayingRank.FIVE -> listOf(
        PipCoordinate(0.28f, 0.18f, false),
        PipCoordinate(0.72f, 0.18f, false),
        PipCoordinate(0.50f, 0.50f, false),
        PipCoordinate(0.28f, 0.82f, true),
        PipCoordinate(0.72f, 0.82f, true)
    )
    PlayingRank.SIX -> listOf(
        PipCoordinate(0.28f, 0.17f, false),
        PipCoordinate(0.72f, 0.17f, false),
        PipCoordinate(0.28f, 0.50f, false),
        PipCoordinate(0.72f, 0.50f, false),
        PipCoordinate(0.28f, 0.83f, true),
        PipCoordinate(0.72f, 0.83f, true)
    )
    PlayingRank.SEVEN -> listOf(
        PipCoordinate(0.28f, 0.17f, false),
        PipCoordinate(0.72f, 0.17f, false),
        PipCoordinate(0.50f, 0.34f, false),
        PipCoordinate(0.28f, 0.50f, false),
        PipCoordinate(0.72f, 0.50f, false),
        PipCoordinate(0.28f, 0.83f, true),
        PipCoordinate(0.72f, 0.83f, true)
    )
    PlayingRank.EIGHT -> listOf(
        PipCoordinate(0.28f, 0.17f, false),
        PipCoordinate(0.72f, 0.17f, false),
        PipCoordinate(0.50f, 0.34f, false),
        PipCoordinate(0.28f, 0.50f, false),
        PipCoordinate(0.72f, 0.50f, false),
        PipCoordinate(0.50f, 0.66f, true),
        PipCoordinate(0.28f, 0.83f, true),
        PipCoordinate(0.72f, 0.83f, true)
    )
    PlayingRank.NINE -> listOf(
        PipCoordinate(0.28f, 0.15f, false),
        PipCoordinate(0.72f, 0.15f, false),
        PipCoordinate(0.28f, 0.38f, false),
        PipCoordinate(0.72f, 0.38f, false),
        PipCoordinate(0.50f, 0.50f, false),
        PipCoordinate(0.28f, 0.62f, true),
        PipCoordinate(0.72f, 0.62f, true),
        PipCoordinate(0.28f, 0.85f, true),
        PipCoordinate(0.72f, 0.85f, true)
    )
    PlayingRank.TEN -> listOf(
        PipCoordinate(0.28f, 0.15f, false),
        PipCoordinate(0.72f, 0.15f, false),
        PipCoordinate(0.50f, 0.27f, false),
        PipCoordinate(0.28f, 0.38f, false),
        PipCoordinate(0.72f, 0.38f, false),
        PipCoordinate(0.28f, 0.62f, true),
        PipCoordinate(0.72f, 0.62f, true),
        PipCoordinate(0.50f, 0.73f, true),
        PipCoordinate(0.28f, 0.85f, true),
        PipCoordinate(0.72f, 0.85f, true)
    )
    else -> emptyList()
}

private fun DrawScope.drawSuitGlyph(
    suit: PlayingSuit,
    center: Offset,
    radius: Float,
    color: Color,
    inverted: Boolean = false
) {
    rotate(degrees = if (inverted) 180f else 0f, pivot = center) {
        val cx = center.x
        val cy = center.y
        when (suit) {
            PlayingSuit.DIAMONDS -> {
                val p = Path().apply {
                    moveTo(cx, cy - radius * 1.05f)
                    lineTo(cx + radius * 0.84f, cy)
                    lineTo(cx, cy + radius * 1.05f)
                    lineTo(cx - radius * 0.84f, cy)
                    close()
                }
                drawPath(p, color)
            }
            PlayingSuit.HEARTS -> {
                val r = radius
                val p = Path().apply {
                    moveTo(cx, cy + r * 0.96f)
                    cubicTo(
                        cx - r * 1.15f, cy + r * 0.20f,
                        cx - r * 1.10f, cy - r * 0.88f,
                        cx, cy - r * 0.34f
                    )
                    cubicTo(
                        cx + r * 1.10f, cy - r * 0.88f,
                        cx + r * 1.15f, cy + r * 0.20f,
                        cx, cy + r * 0.96f
                    )
                    close()
                }
                drawPath(p, color)
            }
            PlayingSuit.SPADES -> {
                val r = radius
                val head = Path().apply {
                    moveTo(cx, cy - r * 1.02f)
                    cubicTo(
                        cx + r * 1.12f, cy - r * 0.14f,
                        cx + r * 1.06f, cy + r * 0.72f,
                        cx, cy + r * 0.30f
                    )
                    cubicTo(
                        cx - r * 1.06f, cy + r * 0.72f,
                        cx - r * 1.12f, cy - r * 0.14f,
                        cx, cy - r * 1.02f
                    )
                    close()
                }
                drawPath(head, color)
                val stem = Path().apply {
                    moveTo(cx - r * 0.14f, cy + r * 0.18f)
                    lineTo(cx + r * 0.14f, cy + r * 0.18f)
                    lineTo(cx + r * 0.34f, cy + r * 0.96f)
                    lineTo(cx - r * 0.34f, cy + r * 0.96f)
                    close()
                }
                drawPath(stem, color)
            }
            PlayingSuit.CLUBS -> {
                val r = radius
                val lobeR = r * 0.44f
                drawCircle(color, radius = lobeR, center = Offset(cx, cy - r * 0.44f))
                drawCircle(color, radius = lobeR, center = Offset(cx - r * 0.46f, cy + r * 0.14f))
                drawCircle(color, radius = lobeR, center = Offset(cx + r * 0.46f, cy + r * 0.14f))
                val stem = Path().apply {
                    moveTo(cx - r * 0.13f, cy + r * 0.08f)
                    lineTo(cx + r * 0.13f, cy + r * 0.08f)
                    lineTo(cx + r * 0.34f, cy + r * 0.96f)
                    lineTo(cx - r * 0.34f, cy + r * 0.96f)
                    close()
                }
                drawPath(stem, color)
            }
        }
    }
}

private fun DrawScope.drawCourtArtwork(
    card: StandardPlayingCard,
    suitColor: Color,
    isDimmed: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 4f || h <= 4f) return

    val gold = if (isDimmed) Color(0xFFB59A5B) else Color(0xFFD4A024)
    val navy = if (isDimmed) Color(0xFF475577) else Color(0xFF1D3566)
    val crimson = if (isDimmed) Color(0xFF9C5E5C) else Color(0xFFB7242A)
    val frameFill = if (isDimmed) Color(0xFFD3CCB9) else Color(0xFFF6EFE0)
    val skin = if (isDimmed) Color(0xFFCBBBA4) else Color(0xFFEBD2B0)

    drawRoundRect(
        color = frameFill,
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawRoundRect(
        color = gold,
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        style = Stroke(width = 1.4.dp.toPx())
    )
    drawRoundRect(
        color = navy.copy(alpha = 0.72f),
        topLeft = Offset(2.2.dp.toPx(), 2.2.dp.toPx()),
        size = Size((w - 4.4.dp.toPx()).coerceAtLeast(1f), (h - 4.4.dp.toPx()).coerceAtLeast(1f)),
        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
        style = Stroke(width = 0.8.dp.toPx())
    )

    // خط تقارن دوطرفه (Double-Headed Royal Court)
    drawLine(
        color = gold.copy(alpha = 0.75f),
        start = Offset(3.dp.toPx(), h * 0.5f),
        end = Offset(w - 3.dp.toPx(), h * 0.5f),
        strokeWidth = 1.1.dp.toPx()
    )

    val robePrimary = if (card.suit.isRed) crimson else navy
    val sashColor = gold
    val cx = w * 0.5f

    for (mirrored in listOf(false, true)) {
        rotate(degrees = if (mirrored) 180f else 0f, pivot = Offset(cx, h * 0.5f)) {
            // شنل و ردای سلطنتی نیمه بالایی
            val robePath = Path().apply {
                moveTo(w * 0.16f, h * 0.485f)
                lineTo(w * 0.24f, h * 0.31f)
                lineTo(w * 0.76f, h * 0.31f)
                lineTo(w * 0.84f, h * 0.485f)
                close()
            }
            drawPath(robePath, robePrimary)

            // شال طلایی متقاطع
            drawLine(
                color = sashColor,
                start = Offset(w * 0.24f, h * 0.48f),
                end = Offset(w * 0.74f, h * 0.32f),
                strokeWidth = 2.dp.toPx()
            )

            // صورت کلاسیک درباری
            val faceCenter = Offset(cx, h * 0.245f)
            val faceR = minOf(w, h) * 0.135f
            drawCircle(skin, radius = faceR, center = faceCenter)
            drawCircle(navy.copy(alpha = 0.4f), radius = faceR, center = faceCenter, style = Stroke(width = 0.7.dp.toPx()))

            // نماد ویژه بر اساس رتبه (شاه / بی‌بی / سرباز)
            when (card.rank) {
                PlayingRank.KING -> {
                    val crown = Path().apply {
                        moveTo(cx - faceR * 1.05f, faceCenter.y - faceR * 0.5f)
                        lineTo(cx - faceR * 1.1f, faceCenter.y - faceR * 1.55f)
                        lineTo(cx - faceR * 0.45f, faceCenter.y - faceR * 1.05f)
                        lineTo(cx, faceCenter.y - faceR * 1.78f)
                        lineTo(cx + faceR * 0.45f, faceCenter.y - faceR * 1.05f)
                        lineTo(cx + faceR * 1.1f, faceCenter.y - faceR * 1.55f)
                        lineTo(cx + faceR * 1.05f, faceCenter.y - faceR * 0.5f)
                        close()
                    }
                    drawPath(crown, gold)
                    drawCircle(crimson, radius = faceR * 0.18f, center = Offset(cx, faceCenter.y - faceR * 1.12f))
                    // شمشیر/عصای سلطنتی کنار تصویر
                    drawLine(
                        color = gold,
                        start = Offset(w * 0.80f, h * 0.44f),
                        end = Offset(w * 0.84f, h * 0.16f),
                        strokeWidth = 1.6.dp.toPx()
                    )
                }
                PlayingRank.QUEEN -> {
                    val tiara = Path().apply {
                        moveTo(cx - faceR * 0.9f, faceCenter.y - faceR * 0.52f)
                        lineTo(cx - faceR * 0.55f, faceCenter.y - faceR * 1.38f)
                        lineTo(cx, faceCenter.y - faceR * 1.62f)
                        lineTo(cx + faceR * 0.55f, faceCenter.y - faceR * 1.38f)
                        lineTo(cx + faceR * 0.9f, faceCenter.y - faceR * 0.52f)
                        close()
                    }
                    drawPath(tiara, gold)
                    drawCircle(suitColor, radius = faceR * 0.28f, center = Offset(w * 0.78f, h * 0.22f))
                }
                else -> {
                    // کلاه و پر سرباز + تبرزین
                    val cap = Path().apply {
                        moveTo(cx - faceR * 1.0f, faceCenter.y - faceR * 0.45f)
                        lineTo(cx - faceR * 0.7f, faceCenter.y - faceR * 1.32f)
                        lineTo(cx + faceR * 0.9f, faceCenter.y - faceR * 1.08f)
                        lineTo(cx + faceR * 1.0f, faceCenter.y - faceR * 0.45f)
                        close()
                    }
                    drawPath(cap, navy)
                    drawLine(
                        color = gold,
                        start = Offset(w * 0.20f, h * 0.44f),
                        end = Offset(w * 0.22f, h * 0.14f),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
            }

            // نماد خال در گوشه کادر درباری
            drawSuitGlyph(
                suit = card.suit,
                center = Offset(w * 0.78f, h * 0.14f),
                radius = minOf(w, h) * 0.085f,
                color = suitColor
            )
        }
    }
}

/**
 * نمایش اصیل و خوانای روی کارت ۵۲ برگی استاندارد (طراحی کلاسیک پاسور ایرانی با چیدمان واقعی خال‌ها و شاه/بی‌بی/سرباز).
 */
@Composable
fun StandardPlayingCardFace(
    card: StandardPlayingCard,
    modifier: Modifier = Modifier,
    isPlayable: Boolean = false,
    isDimmed: Boolean = false,
    isSelected: Boolean = false,
    specialTagFa: String? = null,
    highlightTint: Color? = null,
    cardWidth: Dp = 76.dp,
    cardHeight: Dp = 112.dp,
    onClick: (() -> Unit)? = null
) {
    val baseSuitColor = if (card.suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
    val suitColor = when {
        isDimmed && card.suit.isRed -> Color(0xFF9C5E5C)
        isDimmed -> Color(0xFF5D6370)
        else -> baseSuitColor
    }
    val cardSurfaceColor = when {
        highlightTint != null -> lerp(PlayingCardIvoryFace, highlightTint, 0.26f)
        isDimmed -> Color(0xFFDDD7CA)
        else -> PlayingCardIvoryFace
    }
    val targetLift = when {
        isSelected -> (-14).dp
        highlightTint != null -> (-6).dp
        isPlayable -> (-4).dp
        else -> 0.dp
    }
    val liftOffset by animateDpAsState(
        targetValue = targetLift,
        animationSpec = spring(),
        label = "playingCardLift"
    )
    val borderStroke = when {
        isSelected -> BorderStroke(2.8.dp, CardSelectionGold)
        highlightTint != null -> BorderStroke(2.6.dp, highlightTint)
        isPlayable -> BorderStroke(1.8.dp, PlayingCardGoldHighlight.copy(alpha = 0.85f))
        isDimmed -> BorderStroke(1.2.dp, Color(0xFFB3AC9E))
        else -> BorderStroke(1.2.dp, PlayingCardIvoryRim)
    }

    val rankLabel = card.rank.faceBadge
    val isCompactCard = cardWidth <= 60.dp || cardHeight <= 88.dp
    val isMiniCard = cardWidth <= 44.dp || cardHeight <= 62.dp
    val cornerFontSize = when {
        isMiniCard -> 8.sp
        rankLabel.length >= 2 && isCompactCard -> 9.sp
        rankLabel.length >= 2 -> 10.sp
        isCompactCard -> 10.5.sp
        else -> 12.sp
    }
    val cornerPipDp = when {
        isMiniCard -> 6.dp
        isCompactCard -> 7.5.dp
        else -> 8.5.dp
    }
    val cornerPad = when {
        isMiniCard -> 2.5.dp
        isCompactCard -> 3.5.dp
        else -> 4.5.dp
    }

    val innerContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cardSurfaceColor)
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = 1.4.dp,
                            color = CardSelectionEmerald.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else Modifier
                )
                .padding(cornerPad)
        ) {
            // شاخص گوشه بالا-چپ (اصلی)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = rankLabel,
                    fontSize = cornerFontSize,
                    lineHeight = cornerFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    color = suitColor,
                    maxLines = 1
                )
                Canvas(modifier = Modifier.size(cornerPipDp)) {
                    drawSuitGlyph(
                        suit = card.suit,
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.45f,
                        color = suitColor
                    )
                }
            }

            // برچسب ویژه فقط در صورت ارسال صریح (مثلاً در هفت خبیث، نه در چهاربرگ)
            if (specialTagFa != null && !isMiniCard) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isDimmed) Color(0xFFCFC8B9) else Color(0xFFF0E7D5),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = specialTagFa,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = suitColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            // ناحیه مرکزی کارت با فاصله ایمن از شاخص‌های دو گوشه
            val centerPadH = when {
                isMiniCard -> 6.dp
                isCompactCard -> 10.dp
                else -> 12.dp
            }
            val centerPadV = when {
                isMiniCard -> 4.dp
                isCompactCard -> 7.dp
                else -> 9.dp
            }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = centerPadH, vertical = centerPadV)
            ) {
                val cw = size.width
                val ch = size.height
                if (cw <= 4f || ch <= 4f) return@Canvas
                when (card.rank) {
                    PlayingRank.ACE -> {
                        val aceR = minOf(cw, ch) * 0.38f
                        val c = Offset(cw * 0.5f, ch * 0.5f)
                        if (card.suit == PlayingSuit.SPADES) {
                            val ringColor = if (isDimmed) Color(0xFF9C895B) else Color(0xFFC89B2B)
                            drawCircle(
                                color = ringColor.copy(alpha = 0.38f),
                                radius = aceR * 1.32f,
                                center = c,
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                            drawCircle(
                                color = suitColor.copy(alpha = 0.16f),
                                radius = aceR * 1.12f,
                                center = c,
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        drawSuitGlyph(
                            suit = card.suit,
                            center = c,
                            radius = aceR,
                            color = suitColor
                        )
                    }
                    PlayingRank.JACK, PlayingRank.QUEEN, PlayingRank.KING -> {
                        drawCourtArtwork(
                            card = card,
                            suitColor = suitColor,
                            isDimmed = isDimmed
                        )
                    }
                    else -> {
                        val pips = pipLayoutForRank(card.rank)
                        val pipR = (minOf(cw, ch) * if (pips.size >= 8) 0.125f else 0.145f)
                        for (pip in pips) {
                            drawSuitGlyph(
                                suit = card.suit,
                                center = Offset(cw * pip.xFraction, ch * pip.yFraction),
                                radius = pipR,
                                color = suitColor,
                                inverted = pip.inverted
                            )
                        }
                    }
                }
            }

            // شاخص گوشه پایین-راست (معکوس ۱۸۰ درجه طبق استاندارد پاسور)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .graphicsLayer { rotationZ = 180f }
            ) {
                Text(
                    text = rankLabel,
                    fontSize = cornerFontSize,
                    lineHeight = cornerFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    color = suitColor,
                    maxLines = 1
                )
                Canvas(modifier = Modifier.size(cornerPipDp)) {
                    drawSuitGlyph(
                        suit = card.suit,
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.45f,
                        color = suitColor
                    )
                }
            }
        }
    }

    val a11yDesc = card.displayTitleFa()
    val cardModifier = modifier
        .size(width = cardWidth, height = cardHeight)
        .offset(y = liftOffset)
        .semantics(mergeDescendants = true) {
            contentDescription = a11yDesc
        }

    val shape = RoundedCornerShape(if (isMiniCard) 7.dp else 13.dp)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = cardSurfaceColor,
            border = borderStroke,
            shadowElevation = when {
                isSelected -> 12.dp
                highlightTint != null -> 8.dp
                isPlayable -> 6.dp
                isDimmed -> 1.dp
                else -> 3.dp
            },
            modifier = cardModifier
        ) {
            innerContent()
        }
    } else {
        ElevatedCard(
            shape = shape,
            colors = CardDefaults.elevatedCardColors(containerColor = cardSurfaceColor),
            elevation = CardDefaults.elevatedCardElevation(
                defaultElevation = when {
                    isSelected -> 12.dp
                    highlightTint != null -> 8.dp
                    isPlayable -> 6.dp
                    isDimmed -> 1.dp
                    else -> 3.dp
                }
            ),
            modifier = cardModifier.border(borderStroke, shape)
        ) {
            innerContent()
        }
    }
}

/**
 * بوم الگوی برداری قابل استفاده مجدد برای ۴ طرح پشت کارت (هم روی میز بازی و هم در پیش‌نمایش تنظیمات).
 */
@Composable
fun CardBackPatternCanvas(
    style: CardBackStyle,
    isDimmed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val (bg, line, accent) = when (style) {
        CardBackStyle.CLASSIC_RED -> Triple(
            if (isDimmed) Color(0xFF7D2E2E) else Color(0xFFB71C1C),
            Color(0xFFFDF7EC),
            Color(0xFFFFD580)
        )
        CardBackStyle.NAVY_SHAMSEH -> Triple(
            if (isDimmed) Color(0xFF1C2436) else PlayingCardBackIndigo,
            if (isDimmed) Color(0xFFB59A5B) else PlayingCardBackGoldTrim,
            PlayingCardBackIndigoInner
        )
        CardBackStyle.PERSIAN_TURQUOISE -> Triple(
            if (isDimmed) Color(0xFF1F5456) else Color(0xFF0E7C7B),
            Color(0xFFF6F1DE),
            Color(0xFF194B50)
        )
        CardBackStyle.ROYAL_GOLD -> Triple(
            if (isDimmed) Color(0xFF2B261E) else Color(0xFF211C14),
            Color(0xFFE0B44A),
            Color(0xFF7A5618)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas
        val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        drawRoundRect(color = bg, cornerRadius = corner)

        val pad = 3.dp.toPx()
        drawRoundRect(
            color = line.copy(alpha = 0.8f),
            topLeft = Offset(pad, pad),
            size = Size((w - pad * 2).coerceAtLeast(1f), (h - pad * 2).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )

        val cx = w * 0.5f
        val cy = h * 0.5f
        when (style) {
            CardBackStyle.CLASSIC_RED -> {
                val step = 6.dp.toPx().coerceAtLeast(5f)
                var d = -h
                while (d < w + h) {
                    drawLine(
                        color = line.copy(alpha = 0.28f),
                        start = Offset(d, pad),
                        end = Offset(d + h, h - pad),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    drawLine(
                        color = line.copy(alpha = 0.28f),
                        start = Offset(d + h, pad),
                        end = Offset(d, h - pad),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    d += step
                }
                val r = minOf(w, h) * 0.22f
                drawCircle(color = accent.copy(alpha = 0.9f), radius = r, center = Offset(cx, cy), style = Stroke(width = 1.2.dp.toPx()))
                drawCircle(color = line.copy(alpha = 0.85f), radius = r * 0.45f, center = Offset(cx, cy))
            }
            CardBackStyle.NAVY_SHAMSEH -> {
                val r = minOf(w, h) * 0.28f
                drawCircle(color = accent, radius = r, center = Offset(cx, cy))
                for (i in 0 until 8) {
                    val ang = i * (PI / 4.0)
                    val ex = cx + (cos(ang) * r).toFloat()
                    val ey = cy + (sin(ang) * r).toFloat()
                    drawLine(color = line.copy(alpha = 0.85f), start = Offset(cx, cy), end = Offset(ex, ey), strokeWidth = 1.1.dp.toPx())
                }
                drawCircle(color = line, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.2.dp.toPx()))
            }
            CardBackStyle.PERSIAN_TURQUOISE -> {
                val r = minOf(w, h) * 0.28f
                drawCircle(color = accent.copy(alpha = 0.7f), radius = r, center = Offset(cx, cy))
                val diamond = Path().apply {
                    moveTo(cx, cy - r * 1.1f)
                    lineTo(cx + r * 0.9f, cy)
                    lineTo(cx, cy + r * 1.1f)
                    lineTo(cx - r * 0.9f, cy)
                    close()
                }
                drawPath(diamond, line.copy(alpha = 0.9f), style = Stroke(width = 1.2.dp.toPx()))
                drawCircle(color = line.copy(alpha = 0.85f), radius = r * 0.36f, center = Offset(cx, cy))
            }
            CardBackStyle.ROYAL_GOLD -> {
                val innerPad = 6.dp.toPx()
                drawRoundRect(
                    color = accent.copy(alpha = 0.55f),
                    topLeft = Offset(innerPad, innerPad),
                    size = Size((w - innerPad * 2).coerceAtLeast(1f), (h - innerPad * 2).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                val r = minOf(w, h) * 0.26f
                drawSuitGlyph(PlayingSuit.SPADES, Offset(cx, cy), r * 0.72f, line)
            }
        }
    }
}

/**
 * پشت کارت با حاشیه سفید کلاسیک و الگوی قابل انتخاب توسط بازیکن.
 */
@Composable
fun StandardPlayingCardBack(
    modifier: Modifier = Modifier,
    cardWidth: Dp = 74.dp,
    cardHeight: Dp = 108.dp,
    remainingCount: Int? = null,
    badgeText: String? = null,
    isDimmed: Boolean = false,
    backStyle: CardBackStyle = LocalCardBackStyle.current,
    onClick: (() -> Unit)? = null
) {
    val labelTextColor = PlayingCardIvoryFace
    val pillScrim = Color(0xCC111827)

    val content: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PlayingCardIvoryFace)
                .padding(3.5.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
            ) {
                CardBackPatternCanvas(style = backStyle, isDimmed = isDimmed)
                if (badgeText != null || remainingCount != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pillScrim)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        if (badgeText != null) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = labelTextColor,
                                maxLines = 1
                            )
                        }
                        if (remainingCount != null) {
                            Text(
                                text = "${PersianDigits.format(remainingCount)} برگ",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFD580),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    val backModifier = modifier
        .size(width = cardWidth, height = cardHeight)
        .semantics(mergeDescendants = true) {
            contentDescription = if (remainingCount != null) {
                "دسته کشیدن با ${PersianDigits.format(remainingCount)} برگ"
            } else {
                "پشت کارت"
            }
        }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(13.dp),
            color = PlayingCardIvoryFace,
            border = BorderStroke(1.2.dp, PlayingCardIvoryRim),
            shadowElevation = 5.dp,
            modifier = backModifier
        ) {
            content()
        }
    } else {
        ElevatedCard(
            shape = RoundedCornerShape(13.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = PlayingCardIvoryFace),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            modifier = backModifier.border(
                BorderStroke(1.2.dp, PlayingCardIvoryRim),
                RoundedCornerShape(13.dp)
            )
        ) {
            content()
        }
    }
}

/**
 * نشانگر کوچک خال فعال برای میز بازی (هماهنگ با تم روز و شب).
 */
@Composable
fun PlayingSuitChipBadge(
    suit: PlayingSuit,
    modifier: Modifier = Modifier,
    prefixFa: String = "خال فعال"
) {
    val isDark = isSystemInDarkTheme()
    val suitColor = if (suit.isRed) {
        if (isDark) Color(0xFFFF7B72) else PlayingCardRedSuit
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, suitColor.copy(alpha = 0.55f)),
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .testTag("playing_suit_badge_${suit.wireCode}")
    ) {
        Text(
            text = "$prefixFa: ${suit.titleFa} ${suit.symbol}\uFE0E",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = suitColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
