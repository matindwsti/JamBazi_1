package com.example.ui.carddeck

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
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

/**
 * نمایش لمسی و خوانای روی کارت استاندارد ۵۲ برگی (مشترک برای «هفت خبیث» و «چهاربرگ»).
 */
@Composable
fun StandardPlayingCardFace(
    card: StandardPlayingCard,
    modifier: Modifier = Modifier,
    isPlayable: Boolean = false,
    isDimmed: Boolean = false,
    isSelected: Boolean = false,
    specialTagFa: String? = null,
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
    val cardSurfaceColor = if (isDimmed) Color(0xFFDDD7CA) else PlayingCardIvoryFace
    val targetLift = when {
        isSelected -> (-16).dp
        isPlayable -> (-4).dp
        else -> 0.dp
    }
    val liftOffset by animateDpAsState(
        targetValue = targetLift,
        animationSpec = spring(),
        label = "playingCardLift"
    )
    val borderStroke = when {
        isSelected -> BorderStroke(3.dp, CardSelectionGold)
        isPlayable -> BorderStroke(2.dp, PlayingCardGoldHighlight.copy(alpha = 0.9f))
        isDimmed -> BorderStroke(1.5.dp, Color(0xFFB3AC9E))
        else -> BorderStroke(1.5.dp, PlayingCardIvoryRim)
    }

    val rankLabel = card.rank.faceBadge
    val isCompactCard = cardWidth <= 64.dp || cardHeight <= 92.dp
    val cornerFontSize = when {
        rankLabel.length >= 2 && isCompactCard -> 9.5.sp
        rankLabel.length >= 2 -> 10.5.sp
        isCompactCard -> 11.sp
        else -> 12.5.sp
    }
    val cornerSuitSize = if (isCompactCard) 9.5.sp else 10.5.sp
    val centerSuitSize = (cardHeight.value * 0.22f).coerceIn(17f, 24f).sp
    val cornerPipLineHeight = if (isCompactCard) 10.5.sp else 12.sp
    val innerPad = if (isCompactCard) 4.dp else 5.dp

    val innerContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cardSurfaceColor)
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = 1.5.dp,
                            color = CardSelectionEmerald.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else Modifier
                )
                .padding(innerPad)
        ) {
            // شاخص گوشه بالا
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = rankLabel,
                    fontSize = cornerFontSize,
                    lineHeight = cornerPipLineHeight,
                    fontWeight = FontWeight.ExtraBold,
                    color = suitColor,
                    maxLines = 1
                )
                Text(
                    text = "${card.suit.symbol}\uFE0E",
                    fontSize = cornerSuitSize,
                    lineHeight = cornerPipLineHeight,
                    color = suitColor
                )
            }

            // نشان تیک واضح در زمان انتخاب کارت
            if (isSelected) {
                Surface(
                    shape = CircleShape,
                    color = CardSelectionEmerald,
                    border = BorderStroke(1.5.dp, PlayingCardIvoryFace),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "انتخاب‌شده",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            // برچسب کارت ویژه (مانند «خبیث» یا «جمع!») — در صورت انتخاب شدن کارت به پایین-چپ منتقل می‌شود تا با تیک هم‌پوشانی نداشته باشد
            if (specialTagFa != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isDimmed) Color(0xFFCFC8B9) else Color(0xFFF0E7D5),
                    modifier = Modifier.align(if (isSelected) Alignment.BottomStart else Alignment.TopEnd)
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

            // نماد و رتبه مرکزی کارت (با فاصله کافی از شاخص‌های گوشه)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(vertical = if (isCompactCard) 12.dp else 14.dp)
            ) {
                Text(
                    text = "${card.suit.symbol}\uFE0E",
                    fontSize = centerSuitSize,
                    lineHeight = centerSuitSize,
                    color = suitColor,
                    textAlign = TextAlign.Center
                )
                if (card.rank in setOf(PlayingRank.ACE, PlayingRank.JACK, PlayingRank.QUEEN, PlayingRank.KING)) {
                    Text(
                        text = card.rank.titleFa,
                        fontSize = if (isCompactCard) 9.sp else 10.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = suitColor,
                        maxLines = 1
                    )
                }
            }

            // شاخص گوشه پایین
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                Text(
                    text = "${card.suit.symbol}\uFE0E",
                    fontSize = cornerSuitSize,
                    lineHeight = cornerPipLineHeight,
                    color = suitColor
                )
                Text(
                    text = rankLabel,
                    fontSize = cornerFontSize,
                    lineHeight = cornerPipLineHeight,
                    fontWeight = FontWeight.ExtraBold,
                    color = suitColor,
                    maxLines = 1
                )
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

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = cardSurfaceColor,
            border = borderStroke,
            shadowElevation = when {
                isSelected -> 12.dp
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
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = cardSurfaceColor),
            elevation = CardDefaults.elevatedCardElevation(
                defaultElevation = when {
                    isSelected -> 12.dp
                    isPlayable -> 6.dp
                    isDimmed -> 1.dp
                    else -> 3.dp
                }
            ),
            modifier = cardModifier.border(borderStroke, RoundedCornerShape(14.dp))
        ) {
            innerContent()
        }
    }
}

/**
 * پشت کارت با قاب لاجوردی و حاشیه زعفرانی برای دسته کشیدن و دست حریفان.
 */
@Composable
fun StandardPlayingCardBack(
    modifier: Modifier = Modifier,
    cardWidth: Dp = 74.dp,
    cardHeight: Dp = 108.dp,
    remainingCount: Int? = null,
    badgeText: String? = null,
    isDimmed: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val outerBackColor = if (isDimmed) Color(0xFF1C2436) else PlayingCardBackIndigo
    val innerBackColor = if (isDimmed) Color(0xFF263149) else PlayingCardBackIndigoInner
    val trimBorderColor = if (isDimmed) Color(0xFFB59A5B) else PlayingCardBackGoldTrim
    val labelTextColor = if (isDimmed) Color(0xFFEBD9A8) else PlayingCardBackGoldTrim
    val pipColor = if (isDimmed) Color(0xFFDDE3EF) else PlayingCardIvoryFace

    val content: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(outerBackColor)
                .padding(5.dp)
                .border(
                    width = 1.5.dp,
                    color = trimBorderColor,
                    shape = RoundedCornerShape(10.dp)
                )
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(innerBackColor, RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("♠\uFE0E", color = pipColor, fontSize = 11.sp)
                        Text("♥\uFE0E", color = labelTextColor, fontSize = 11.sp)
                    }
                    Text(
                        text = badgeText ?: "جمع‌بازی",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = labelTextColor,
                        maxLines = 1
                    )
                    if (remainingCount != null) {
                        Text(
                            text = "${PersianDigits.format(remainingCount)} برگ",
                            style = MaterialTheme.typography.labelSmall,
                            color = pipColor,
                            maxLines = 1
                        )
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
            shape = RoundedCornerShape(14.dp),
            color = outerBackColor,
            border = BorderStroke(1.5.dp, trimBorderColor),
            shadowElevation = 5.dp,
            modifier = backModifier
        ) {
            content()
        }
    } else {
        ElevatedCard(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = outerBackColor),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            modifier = backModifier.border(
                BorderStroke(1.5.dp, trimBorderColor),
                RoundedCornerShape(14.dp)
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
