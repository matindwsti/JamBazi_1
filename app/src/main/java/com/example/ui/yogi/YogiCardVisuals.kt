package com.example.ui.yogi

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.yogi.YogiCard
import com.example.game.yogi.YogiCardColor
import com.example.game.yogi.YogiPoseGraphic
import com.example.ui.theme.YogiCardOnVivid
import com.example.ui.theme.YogiGreenBorderDark
import com.example.ui.theme.YogiGreenDeep
import com.example.ui.theme.YogiGreenSurfaceDark
import com.example.ui.theme.YogiGreenSurfaceLight
import com.example.ui.theme.YogiGreenVivid
import com.example.ui.theme.YogiOrangeBorderDark
import com.example.ui.theme.YogiOrangeDeep
import com.example.ui.theme.YogiOrangeSurfaceDark
import com.example.ui.theme.YogiOrangeSurfaceLight
import com.example.ui.theme.YogiOrangeVivid
import com.example.ui.theme.YogiPhysicalBadgeGold
import com.example.ui.theme.YogiPhysicalBadgeIndigo

/**
 * کارت حرکتی تصویرسازی‌شده بازی «یوگی» در دو تم سبز (وضعیت ثابت) و نارنجی (تماس و تعادل).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YogiIllustratedCard(
    card: YogiCard,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val dark = isSystemInDarkTheme()
    val isGreen = card.color == YogiCardColor.GREEN
    val headerColor = if (isGreen) YogiGreenVivid else YogiOrangeVivid
    val borderColor = if (dark) {
        if (isGreen) YogiGreenBorderDark else YogiOrangeBorderDark
    } else {
        if (isGreen) YogiGreenDeep else YogiOrangeDeep
    }
    val surfaceBg = if (dark) {
        if (isGreen) YogiGreenSurfaceDark else YogiOrangeSurfaceDark
    } else {
        if (isGreen) YogiGreenSurfaceLight else YogiOrangeSurfaceLight
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("yogi_card_${card.id}"),
        shape = RoundedCornerShape(if (compact) 16.dp else 22.dp),
        color = surfaceBg,
        border = BorderStroke(if (compact) 1.5.dp else 2.dp, borderColor),
        tonalElevation = if (compact) 1.dp else 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // نوار رنگی بالای کارت (سبز یا نارنجی)
            Surface(
                color = headerColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (compact) 10.dp else 14.dp,
                            vertical = if (compact) 6.dp else 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${card.color.subtitleFa} • ${card.color.titleFa}",
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = YogiCardOnVivid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = YogiCardOnVivid.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = card.bodyZone.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = YogiCardOnVivid,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (compact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, borderColor.copy(alpha = 0.5f)),
                        modifier = Modifier.size(58.dp)
                    ) {
                        YogiPoseIllustration(
                            poseIconType = card.poseIconType,
                            color = card.color,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = card.titleFa,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (card.requiresPhysicalCard) {
                            YogiPhysicalCardBadge(cardId = card.id)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (card.requiresPhysicalCard || card.isCustom) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (card.requiresPhysicalCard) {
                                YogiPhysicalCardBadge(cardId = card.id)
                            }
                            if (card.isCustom) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "کارت سفارشی",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, borderColor.copy(alpha = 0.45f)),
                        modifier = Modifier.size(124.dp)
                    ) {
                        YogiPoseIllustration(
                            poseIconType = card.poseIconType,
                            color = card.color,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                        )
                    }

                    Text(
                        text = card.titleFa,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = card.instructionFa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun YogiPhysicalCardBadge(
    cardId: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("yogi_physical_badge_$cardId"),
        shape = RoundedCornerShape(999.dp),
        color = YogiPhysicalBadgeIndigo
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Style,
                contentDescription = null,
                tint = YogiPhysicalBadgeGold,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "نیاز به کارت واقعی \uD83C\uDCCF",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = YogiCardOnVivid
            )
        }
    }
}

/**
 * تصویرسازی برداری پویا روی Canvas برای نمایش واضح وضعیت بدن/دست روی کارت‌های «یوگی».
 */
@Composable
fun YogiPoseIllustration(
    poseIconType: YogiPoseGraphic,
    color: YogiCardColor,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val accent = if (color == YogiCardColor.GREEN) {
        if (isDark) YogiGreenBorderDark else YogiGreenVivid
    } else {
        if (isDark) YogiOrangeBorderDark else YogiOrangeVivid
    }
    val secondary = if (color == YogiCardColor.GREEN) {
        if (isDark) YogiGreenVivid else YogiGreenDeep
    } else {
        if (isDark) YogiOrangeVivid else YogiOrangeDeep
    }
    val ink = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier) {
        drawYogiPoseGraphic(
            poseIconType = poseIconType,
            accent = accent,
            secondary = secondary,
            ink = ink,
            onCardContrast = YogiCardOnVivid
        )
    }
}
