package com.example.ui.yogi

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.yogi.YogiCard
import com.example.game.yogi.YogiCardColor
import com.example.game.yogi.YogiPoseGraphic
import com.example.ui.theme.YogiCardOnVivid
import com.example.ui.theme.YogiGreenBorderDark
import com.example.ui.theme.YogiGreenDeep
import com.example.ui.theme.YogiGreenVivid
import com.example.ui.theme.YogiOrangeBorderDark
import com.example.ui.theme.YogiOrangeDeep
import com.example.ui.theme.YogiOrangeVivid
import com.example.ui.theme.YogiPhysicalBadgeGold
import com.example.ui.theme.YogiPhysicalBadgeIndigo

private object YogiDeckPalette {
    val CardRimWhite = Color(0xFFFFFCF7)
    val GreenTop = Color(0xFF28B56E)
    val GreenBottom = Color(0xFF137A48)
    val OrangeTop = Color(0xFFF58A29)
    val OrangeBottom = Color(0xFFC45210)
    val InkOnCard = Color(0xFF18201C)
    val InkMuted = Color(0xFF3F4A44)
    val BackDeep = Color(0xFF1F2B56)
    val BackMid = Color(0xFF2F3F7A)
    val BackGold = Color(0xFFF0C45A)
}

/**
 * کارت حرکتی دست‌ساز بازی «یوگی» با لبه‌ی سفید ضخیم، بدنه‌ی رنگی براق روی `Canvas`،
 * بازتاب نور مورب و نشانگرهای گوشه‌ای (سبز: وضعیت ثابت، نارنجی: تماس و تعادل).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YogiIllustratedCard(
    card: YogiCard,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val isGreen = card.color == YogiCardColor.GREEN
    val outerCr = if (compact) 16.dp else 24.dp
    val rimWidth = if (compact) 4.dp else 6.dp
    val topColor = if (isGreen) YogiDeckPalette.GreenTop else YogiDeckPalette.OrangeTop
    val bottomColor = if (isGreen) YogiDeckPalette.GreenBottom else YogiDeckPalette.OrangeBottom
    val deepBorder = if (isGreen) YogiGreenDeep else YogiOrangeDeep

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = if (compact) 3.dp else 7.dp, shape = RoundedCornerShape(outerCr))
            .clip(RoundedCornerShape(outerCr))
            .testTag("yogi_card_${card.id}")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val crPx = outerCr.toPx()
            val rimPx = rimWidth.toPx()

            // قاب سفید ضخیم مانند کارت‌های فیزیکی بازی‌های رومیزی
            drawRoundRect(
                color = YogiDeckPalette.CardRimWhite,
                cornerRadius = CornerRadius(crPx, crPx)
            )

            // پنل رنگی داخلی اشباع‌شده
            val innerCr = (outerCr - rimWidth / 1.5f).coerceAtLeast(8.dp).toPx()
            val innerPath = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = rimPx,
                        top = rimPx,
                        right = w - rimPx,
                        bottom = h - rimPx,
                        cornerRadius = CornerRadius(innerCr, innerCr)
                    )
                )
            }
            clipPath(innerPath) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topColor, bottomColor),
                        startY = rimPx,
                        endY = h - rimPx
                    )
                )

                // بازتاب نور مورب روی کارت
                val sheen = Path().apply {
                    moveTo(0f, h * 0.25f)
                    lineTo(w * 0.65f, 0f)
                    lineTo(w * 0.92f, 0f)
                    lineTo(0f, h * 0.56f)
                    close()
                }
                drawPath(path = sheen, color = Color.White.copy(alpha = 0.14f))

                // دایره‌های تزیینی کم‌رنگ گوشه‌ها
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = h * 0.42f,
                    center = Offset(w * 0.92f, h * 0.95f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = h * 0.24f,
                    center = Offset(w * 0.08f, h * 0.12f)
                )

                // خط مرزی نازک سفید داخل لبه‌ی رنگی
                val inset = rimPx + 3.dp.toPx()
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.40f),
                    topLeft = Offset(inset, inset),
                    size = Size(w - inset * 2f, h - inset * 2f),
                    cornerRadius = CornerRadius(innerCr - 3.dp.toPx(), innerCr - 3.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // حاشیه‌ی بیرونی ظریف
            drawRoundRect(
                color = deepBorder.copy(alpha = 0.45f),
                cornerRadius = CornerRadius(crPx, crPx),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(rimWidth + if (compact) 4.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            // نوار بالای کارت با عنوان دسته و ناحیه بدن
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = YogiCardOnVivid.copy(alpha = 0.28f),
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isGreen) "●" else "◆",
                                style = MaterialTheme.typography.labelSmall,
                                color = YogiCardOnVivid
                            )
                        }
                    }
                    Text(
                        text = "${card.color.subtitleFa} • ${card.color.titleFa}",
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = YogiCardOnVivid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = YogiCardOnVivid.copy(alpha = 0.24f),
                    border = BorderStroke(0.8.dp, YogiCardOnVivid.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = card.bodyZone.titleFa,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = YogiCardOnVivid,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            if (compact) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = YogiDeckPalette.CardRimWhite.copy(alpha = 0.96f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isGreen) Color(0xFFE7F6EE) else Color(0xFFFFF1E4),
                            border = BorderStroke(1.2.dp, deepBorder.copy(alpha = 0.35f)),
                            modifier = Modifier.size(54.dp)
                        ) {
                            YogiPoseIllustration(
                                poseIconType = card.poseIconType,
                                color = card.color,
                                onLightWell = true,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(5.dp)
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
                                color = YogiDeckPalette.InkOnCard
                            )
                            if (card.requiresPhysicalCard) {
                                YogiPhysicalCardBadge(cardId = card.id)
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = YogiDeckPalette.CardRimWhite.copy(alpha = 0.97f),
                    border = BorderStroke(1.dp, Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                            shape = RoundedCornerShape(22.dp),
                            color = if (isGreen) Color(0xFFE7F6EE) else Color(0xFFFFF1E4),
                            border = BorderStroke(1.8.dp, deepBorder.copy(alpha = 0.42f)),
                            modifier = Modifier.size(128.dp)
                        ) {
                            YogiPoseIllustration(
                                poseIconType = card.poseIconType,
                                color = card.color,
                                onLightWell = true,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                            )
                        }

                        Text(
                            text = card.titleFa,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = YogiDeckPalette.InkOnCard,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = card.instructionFa,
                            style = MaterialTheme.typography.bodyMedium,
                            color = YogiDeckPalette.InkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * دسته‌کارت سه‌بعدی پشت‌رو رسم‌شده روی `Canvas` برای بخش کشیدن کارت در «یوگی».
 */
@Composable
fun YogiDeckStackCard(
    remainingCount: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(78.dp)
            .height(98.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val layerOffsets = listOf(6.dp.toPx(), 3.dp.toPx(), 0f)
            layerOffsets.forEachIndexed { idx, offset ->
                val isTop = idx == layerOffsets.lastIndex
                val rectW = w - 8.dp.toPx()
                val rectH = h - 8.dp.toPx()
                val left = offset
                val top = (layerOffsets.size - 1 - idx) * 2.5.dp.toPx()
                val cr = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                drawRoundRect(
                    color = if (isTop) YogiDeckPalette.CardRimWhite else Color(0xFFDDE2EE),
                    topLeft = Offset(left, top),
                    size = Size(rectW, rectH),
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = Color(0x40000000),
                    topLeft = Offset(left, top),
                    size = Size(rectW, rectH),
                    cornerRadius = cr,
                    style = Stroke(width = 1.dp.toPx())
                )
                if (isTop) {
                    val pad = 4.dp.toPx()
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(YogiDeckPalette.BackMid, YogiDeckPalette.BackDeep)
                        ),
                        topLeft = Offset(left + pad, top + pad),
                        size = Size(rectW - pad * 2f, rectH - pad * 2f),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    val cx = left + rectW / 2f
                    val cy = top + rectH / 2f
                    drawCircle(
                        color = YogiDeckPalette.BackGold.copy(alpha = 0.28f),
                        radius = 20.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    drawCircle(
                        color = YogiDeckPalette.BackGold.copy(alpha = 0.16f),
                        radius = 14.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(end = 6.dp, bottom = 4.dp)
        ) {
            Text(
                text = PersianDigits.format(remainingCount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = YogiDeckPalette.BackGold
            )
            Text(
                text = "کارت",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f)
            )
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
    modifier: Modifier = Modifier,
    onLightWell: Boolean = false
) {
    val isDark = isSystemInDarkTheme()
    val accent = if (onLightWell) {
        if (color == YogiCardColor.GREEN) YogiGreenVivid else YogiOrangeVivid
    } else if (color == YogiCardColor.GREEN) {
        if (isDark) YogiGreenBorderDark else YogiGreenVivid
    } else {
        if (isDark) YogiOrangeBorderDark else YogiOrangeVivid
    }
    val secondary = if (onLightWell) {
        if (color == YogiCardColor.GREEN) YogiGreenDeep else YogiOrangeDeep
    } else if (color == YogiCardColor.GREEN) {
        if (isDark) YogiGreenVivid else YogiGreenDeep
    } else {
        if (isDark) YogiOrangeVivid else YogiOrangeDeep
    }
    val ink = if (onLightWell) YogiDeckPalette.InkOnCard else MaterialTheme.colorScheme.onSurface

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
