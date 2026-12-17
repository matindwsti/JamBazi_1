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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.45f)),
                        modifier = Modifier.size(54.dp)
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

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, borderColor.copy(alpha = 0.4f)),
                        modifier = Modifier.size(104.dp)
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
    val accent = if (color == YogiCardColor.GREEN) YogiGreenVivid else YogiOrangeVivid
    val secondary = if (color == YogiCardColor.GREEN) YogiGreenDeep else YogiOrangeDeep
    val ink = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeThin = (w * 0.06f).coerceAtLeast(2f)
        val strokeBold = (w * 0.085f).coerceAtLeast(3f)

        fun drawHead(cx: Float, cy: Float, r: Float, tiltDeg: Float = 0f) {
            drawCircle(
                color = accent.copy(alpha = 0.16f),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = ink,
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = strokeThin)
            )
            val dx = r * 0.32f
            val eyeY = cy - r * 0.12f + (if (tiltDeg != 0f) r * 0.1f else 0f)
            drawCircle(color = ink, radius = r * 0.1f, center = Offset(cx - dx, eyeY))
            drawCircle(color = ink, radius = r * 0.1f, center = Offset(cx + dx, eyeY))
        }

        fun drawHandPad(cx: Float, cy: Float, rx: Float, ry: Float, fill: Color = accent) {
            drawOval(
                color = fill,
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            drawOval(
                color = secondary,
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = strokeThin * 0.7f)
            )
        }

        when (poseIconType) {
            YogiPoseGraphic.HAND_ON_HEAD -> {
                drawHead(w * 0.5f, h * 0.58f, w * 0.24f)
                drawHandPad(w * 0.5f, h * 0.26f, w * 0.18f, h * 0.09f)
                drawLine(
                    color = accent,
                    start = Offset(w * 0.22f, h * 0.62f),
                    end = Offset(w * 0.36f, h * 0.28f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
            }
            YogiPoseGraphic.FINGER_ON_NOSE -> {
                drawHead(w * 0.5f, h * 0.48f, w * 0.25f)
                drawCircle(color = accent, radius = w * 0.07f, center = Offset(w * 0.5f, h * 0.53f))
                drawLine(
                    color = accent,
                    start = Offset(w * 0.76f, h * 0.84f),
                    end = Offset(w * 0.53f, h * 0.56f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
            }
            YogiPoseGraphic.CHIN_ON_FIST -> {
                drawHead(w * 0.5f, h * 0.38f, w * 0.23f)
                drawCircle(color = accent, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.72f))
                drawCircle(
                    color = secondary,
                    radius = w * 0.13f,
                    center = Offset(w * 0.5f, h * 0.72f),
                    style = Stroke(width = strokeThin)
                )
            }
            YogiPoseGraphic.ELBOW_TUCKED -> {
                // نیم‌تنه و آرنج چسبیده به پهلو
                drawHead(w * 0.5f, h * 0.24f, w * 0.14f)
                drawRoundRect(
                    color = ink.copy(alpha = 0.15f),
                    topLeft = Offset(w * 0.33f, h * 0.40f),
                    size = Size(w * 0.34f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.1f, w * 0.1f)
                )
                val armPath = Path().apply {
                    moveTo(w * 0.67f, h * 0.44f)
                    lineTo(w * 0.74f, h * 0.68f)
                    lineTo(w * 0.56f, h * 0.74f)
                }
                drawPath(
                    path = armPath,
                    color = accent,
                    style = Stroke(width = strokeBold, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            YogiPoseGraphic.HAND_ABOVE_HEAD -> {
                drawHead(w * 0.5f, h * 0.66f, w * 0.18f)
                drawLine(
                    color = accent,
                    start = Offset(w * 0.66f, h * 0.76f),
                    end = Offset(w * 0.55f, h * 0.18f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
                drawHandPad(w * 0.54f, h * 0.16f, w * 0.11f, h * 0.08f)
            }
            YogiPoseGraphic.FIST_CLOSED -> {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(w * 0.30f, h * 0.28f),
                    size = Size(w * 0.40f, h * 0.38f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                )
                drawLine(
                    color = YogiCardOnVivid,
                    start = Offset(w * 0.35f, h * 0.46f),
                    end = Offset(w * 0.65f, h * 0.46f),
                    strokeWidth = strokeThin,
                    cap = StrokeCap.Round
                )
                drawRect(
                    color = secondary,
                    topLeft = Offset(w * 0.40f, h * 0.66f),
                    size = Size(w * 0.20f, h * 0.18f)
                )
            }
            YogiPoseGraphic.HAND_ON_SHOULDER -> {
                drawHead(w * 0.5f, h * 0.26f, w * 0.15f)
                drawLine(
                    color = ink,
                    start = Offset(w * 0.22f, h * 0.50f),
                    end = Offset(w * 0.78f, h * 0.50f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accent,
                    start = Offset(w * 0.74f, h * 0.78f),
                    end = Offset(w * 0.30f, h * 0.49f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
                drawHandPad(w * 0.28f, h * 0.48f, w * 0.11f, h * 0.08f)
            }
            YogiPoseGraphic.FINGERS_PINCH -> {
                drawCircle(
                    color = accent,
                    radius = w * 0.18f,
                    center = Offset(w * 0.5f, h * 0.46f),
                    style = Stroke(width = strokeBold)
                )
                drawCircle(
                    color = secondary,
                    radius = w * 0.06f,
                    center = Offset(w * 0.34f, h * 0.46f)
                )
            }
            YogiPoseGraphic.HEAD_TILT -> {
                drawHead(w * 0.55f, h * 0.48f, w * 0.24f, tiltDeg = 18f)
                drawLine(
                    color = accent,
                    start = Offset(w * 0.20f, h * 0.28f),
                    end = Offset(w * 0.34f, h * 0.18f),
                    strokeWidth = strokeThin,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accent,
                    start = Offset(w * 0.20f, h * 0.28f),
                    end = Offset(w * 0.24f, h * 0.42f),
                    strokeWidth = strokeThin,
                    cap = StrokeCap.Round
                )
            }
            YogiPoseGraphic.HAND_ON_KNEE -> {
                val legPath = Path().apply {
                    moveTo(w * 0.26f, h * 0.48f)
                    lineTo(w * 0.58f, h * 0.48f)
                    lineTo(w * 0.58f, h * 0.84f)
                }
                drawPath(
                    path = legPath,
                    color = ink,
                    style = Stroke(width = strokeBold, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawHandPad(w * 0.58f, h * 0.44f, w * 0.14f, h * 0.09f)
            }
            YogiPoseGraphic.THUMB_UP -> {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(w * 0.32f, h * 0.46f),
                    size = Size(w * 0.38f, h * 0.34f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                drawLine(
                    color = accent,
                    start = Offset(w * 0.46f, h * 0.48f),
                    end = Offset(w * 0.46f, h * 0.18f),
                    strokeWidth = strokeBold * 1.3f,
                    cap = StrokeCap.Round
                )
            }
            YogiPoseGraphic.VICTORY_FINGERS -> {
                drawLine(
                    color = accent,
                    start = Offset(w * 0.46f, h * 0.54f),
                    end = Offset(w * 0.32f, h * 0.18f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accent,
                    start = Offset(w * 0.54f, h * 0.54f),
                    end = Offset(w * 0.68f, h * 0.18f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = secondary,
                    topLeft = Offset(w * 0.34f, h * 0.52f),
                    size = Size(w * 0.32f, h * 0.28f),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
                )
            }
            YogiPoseGraphic.EAR_HOLD -> {
                drawHead(w * 0.48f, h * 0.46f, w * 0.22f)
                drawOval(
                    color = accent,
                    topLeft = Offset(w * 0.67f, h * 0.38f),
                    size = Size(w * 0.13f, h * 0.20f)
                )
                drawLine(
                    color = accent,
                    start = Offset(w * 0.80f, h * 0.80f),
                    end = Offset(w * 0.74f, h * 0.54f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
            }
            YogiPoseGraphic.TWO_HANDS_TOUCH -> {
                drawHandPad(w * 0.36f, h * 0.50f, w * 0.14f, h * 0.24f)
                drawHandPad(w * 0.64f, h * 0.50f, w * 0.14f, h * 0.24f, fill = secondary)
                drawCircle(
                    color = YogiPhysicalBadgeGold,
                    radius = w * 0.07f,
                    center = Offset(w * 0.50f, h * 0.50f)
                )
            }
            YogiPoseGraphic.PHYSICAL_CARD_BALANCE -> {
                // کارت واقعی متعادل روی دست/بازو
                drawLine(
                    color = ink,
                    start = Offset(w * 0.20f, h * 0.66f),
                    end = Offset(w * 0.80f, h * 0.66f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = YogiPhysicalBadgeIndigo,
                    topLeft = Offset(w * 0.32f, h * 0.24f),
                    size = Size(w * 0.36f, h * 0.36f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )
                drawCircle(
                    color = YogiPhysicalBadgeGold,
                    radius = w * 0.08f,
                    center = Offset(w * 0.50f, h * 0.42f)
                )
            }
            YogiPoseGraphic.POSTURE_STANCE -> {
                drawHead(w * 0.5f, h * 0.20f, w * 0.12f)
                drawLine(
                    color = ink,
                    start = Offset(w * 0.5f, h * 0.32f),
                    end = Offset(w * 0.5f, h * 0.60f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accent,
                    start = Offset(w * 0.5f, h * 0.60f),
                    end = Offset(w * 0.36f, h * 0.86f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accent,
                    start = Offset(w * 0.5f, h * 0.60f),
                    end = Offset(w * 0.66f, h * 0.80f),
                    strokeWidth = strokeBold,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
