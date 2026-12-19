package com.example.ui.uno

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.util.PersianDigits
import com.example.game.uno.UnoCard
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoWildDrawFourChallengeState
import com.example.governance.PlayerId
import com.example.governance.RoomParticipant
import com.example.ui.theme.CardSelectionEmerald
import com.example.ui.theme.CardSelectionGold
import com.example.ui.theme.UnoBlueDeep
import com.example.ui.theme.UnoBlueTintDark
import com.example.ui.theme.UnoBlueTintLight
import com.example.ui.theme.UnoBlueVivid
import com.example.ui.theme.UnoCardIvoryRim
import com.example.ui.theme.UnoCardOnColor
import com.example.ui.theme.UnoFlipDarkArenaBack
import com.example.ui.theme.UnoFlipDarkArenaRim
import com.example.ui.theme.UnoGreenDeep
import com.example.ui.theme.UnoGreenTintDark
import com.example.ui.theme.UnoGreenTintLight
import com.example.ui.theme.UnoGreenVivid
import com.example.ui.theme.UnoObsidianBack
import com.example.ui.theme.UnoObsidianCard
import com.example.ui.theme.UnoOrangeDeep
import com.example.ui.theme.UnoOrangeTintDark
import com.example.ui.theme.UnoOrangeTintLight
import com.example.ui.theme.UnoOrangeVivid
import com.example.ui.theme.UnoPenaltyCrimson
import com.example.ui.theme.UnoPinkDeep
import com.example.ui.theme.UnoPinkTintDark
import com.example.ui.theme.UnoPinkTintLight
import com.example.ui.theme.UnoPinkVivid
import com.example.ui.theme.UnoPurpleDeep
import com.example.ui.theme.UnoPurpleTintDark
import com.example.ui.theme.UnoPurpleTintLight
import com.example.ui.theme.UnoPurpleVivid
import com.example.ui.theme.UnoRedDeep
import com.example.ui.theme.UnoRedTintDark
import com.example.ui.theme.UnoRedTintLight
import com.example.ui.theme.UnoRedVivid
import com.example.ui.theme.UnoTealDeep
import com.example.ui.theme.UnoTealTintDark
import com.example.ui.theme.UnoTealTintLight
import com.example.ui.theme.UnoTealVivid
import com.example.ui.theme.UnoYellowDeep
import com.example.ui.theme.UnoYellowInk
import com.example.ui.theme.UnoYellowTintDark
import com.example.ui.theme.UnoYellowTintLight
import com.example.ui.theme.UnoYellowVivid

internal data class UnoVisualStyle(
    val fill: Color,
    val deepBorder: Color,
    val onFill: Color,
    val softTint: Color
)

@Composable
internal fun unoColorStyle(color: UnoCardColor?): UnoVisualStyle {
    val isDark = isSystemInDarkTheme()
    return remember(color, isDark) {
        when (color) {
            UnoCardColor.RED -> UnoVisualStyle(
                fill = UnoRedVivid,
                deepBorder = UnoRedDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoRedTintDark else UnoRedTintLight
            )
            UnoCardColor.BLUE -> UnoVisualStyle(
                fill = UnoBlueVivid,
                deepBorder = UnoBlueDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoBlueTintDark else UnoBlueTintLight
            )
            UnoCardColor.YELLOW -> UnoVisualStyle(
                fill = UnoYellowVivid,
                deepBorder = UnoYellowDeep,
                onFill = UnoYellowInk,
                softTint = if (isDark) UnoYellowTintDark else UnoYellowTintLight
            )
            UnoCardColor.GREEN -> UnoVisualStyle(
                fill = UnoGreenVivid,
                deepBorder = UnoGreenDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoGreenTintDark else UnoGreenTintLight
            )
            UnoCardColor.PINK -> UnoVisualStyle(
                fill = UnoPinkVivid,
                deepBorder = UnoPinkDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoPinkTintDark else UnoPinkTintLight
            )
            UnoCardColor.TEAL -> UnoVisualStyle(
                fill = UnoTealVivid,
                deepBorder = UnoTealDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoTealTintDark else UnoTealTintLight
            )
            UnoCardColor.ORANGE -> UnoVisualStyle(
                fill = UnoOrangeVivid,
                deepBorder = UnoOrangeDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoOrangeTintDark else UnoOrangeTintLight
            )
            UnoCardColor.PURPLE -> UnoVisualStyle(
                fill = UnoPurpleVivid,
                deepBorder = UnoPurpleDeep,
                onFill = UnoCardOnColor,
                softTint = if (isDark) UnoPurpleTintDark else UnoPurpleTintLight
            )
            UnoCardColor.WILD, null -> UnoVisualStyle(
                fill = UnoObsidianCard,
                deepBorder = UnoObsidianBack,
                onFill = UnoCardOnColor,
                softTint = UnoObsidianCard.copy(alpha = 0.25f)
            )
        }
    }
}

@Composable
internal fun MattelUnoCardFace(
    card: UnoCard,
    isPlayable: Boolean = false,
    isSelected: Boolean = false,
    isDimmed: Boolean = false,
    cardWidth: Dp = 78.dp,
    cardHeight: Dp = 114.dp,
    oppositeSideCard: UnoCard? = null,
    isDarkFlipSide: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val style = unoColorStyle(card.color)
    val dimMixTarget = Color(0xFF232732)
    val cardFill = if (isDimmed) lerp(style.fill, dimMixTarget, 0.54f) else style.fill
    val cardOnFill = if (isDimmed) lerp(style.onFill, Color(0xFFB8BECB), 0.32f) else style.onFill
    val innerRimColor = when {
        isSelected -> CardSelectionEmerald
        isDimmed -> Color(0xFF7B8292)
        isDarkFlipSide -> UnoFlipDarkArenaRim.copy(alpha = 0.85f)
        else -> UnoCardIvoryRim.copy(alpha = 0.85f)
    }
    val targetLift = when {
        isSelected -> (-16).dp
        isPlayable -> (-5).dp
        else -> 0.dp
    }
    val liftOffset by animateDpAsState(
        targetValue = targetLift,
        animationSpec = spring(),
        label = "unoCardLift"
    )
    val outerBorder = when {
        isSelected -> BorderStroke(3.dp, CardSelectionGold)
        isPlayable -> BorderStroke(2.5.dp, UnoCardIvoryRim)
        isDimmed -> BorderStroke(1.5.dp, lerp(style.deepBorder, Color(0xFF454B59), 0.45f))
        isDarkFlipSide -> BorderStroke(1.5.dp, UnoFlipDarkArenaRim.copy(alpha = 0.7f))
        else -> BorderStroke(1.5.dp, style.deepBorder)
    }

    val badgeText = card.value.shortBadge
    val centerFontSize = when {
        badgeText.length >= 4 -> 13.sp
        badgeText.length == 3 -> 15.sp
        badgeText.length == 2 -> 19.sp
        else -> 28.sp
    }
    val cornerFontSize = if (badgeText.length >= 3) 9.5.sp else 12.sp

    val cardContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cardFill)
                .padding(5.dp)
                .border(
                    width = if (isSelected) 2.dp else 1.5.dp,
                    color = innerRimColor,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(5.dp)
        ) {
            // نشانگر گوشه بالا
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                fontSize = cornerFontSize,
                fontWeight = FontWeight.Black,
                color = cardOnFill,
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopStart)
            )

            // نشان تیک واضح در صورت انتخاب کارت
            if (isSelected) {
                Surface(
                    shape = CircleShape,
                    color = CardSelectionEmerald,
                    border = BorderStroke(1.5.dp, UnoCardIvoryRim),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(if (oppositeSideCard != null) Alignment.BottomStart else Alignment.TopEnd)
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

            // پیش‌نمایش سمت مقابل کارت در حالت فلیپ (فقط برای دست خود بازیکن)
            if (oppositeSideCard != null) {
                val oppStyle = unoColorStyle(oppositeSideCard.color)
                val oppFill = if (isDimmed) lerp(oppStyle.fill, dimMixTarget, 0.54f) else oppStyle.fill
                val oppOnFill = if (isDimmed) lerp(oppStyle.onFill, Color(0xFFB8BECB), 0.32f) else oppStyle.onFill
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = oppFill,
                    border = BorderStroke(1.dp, innerRimColor),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = oppositeSideCard.value.shortBadge,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = oppOnFill,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                    )
                }
            }

            // مدال بیضی مرکزی الهام‌گرفته از Mattel UNO (کاملاً مات بدون نفوذ کارت‌های مجاور)
            val ovalFillColor = when {
                card.value.isWild -> if (isDimmed) lerp(UnoObsidianBack, dimMixTarget, 0.35f) else UnoObsidianBack
                isDarkFlipSide -> lerp(cardFill, UnoFlipDarkArenaBack, 0.35f)
                else -> lerp(cardFill, Color.White, if (isDimmed) 0.12f else 0.22f)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(width = cardWidth * 0.72f, height = cardHeight * 0.56f)
                    .rotate(-18f)
                    .clip(RoundedCornerShape(50))
                    .background(ovalFillColor)
                    .border(
                        width = 1.5.dp,
                        color = if (isDimmed) innerRimColor else UnoCardIvoryRim.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (card.value.isWild) {
                    UnoWildQuadrantsMiniBadge(
                        isDarkSide = isDarkFlipSide || card.color.isDarkColor,
                        isMuted = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(
                    modifier = Modifier
                        .rotate(18f)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = badgeText,
                        fontSize = centerFontSize,
                        lineHeight = centerFontSize,
                        fontWeight = FontWeight.Black,
                        color = cardOnFill,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    if (card.value.isActionOrWild) {
                        Text(
                            text = card.value.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.sp,
                            lineHeight = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cardOnFill,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // نشانگر گوشه پایین
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                fontSize = cornerFontSize,
                fontWeight = FontWeight.Black,
                color = cardOnFill,
                maxLines = 1,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = cardFill,
            border = outerBorder,
            shadowElevation = when {
                isSelected -> 12.dp
                isPlayable -> 7.dp
                isDimmed -> 1.dp
                else -> 2.dp
            },
            modifier = modifier
                .offset(y = liftOffset)
                .size(width = cardWidth, height = cardHeight)
        ) {
            cardContent()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cardFill,
            border = outerBorder,
            shadowElevation = if (isDimmed) 1.dp else 4.dp,
            modifier = modifier
                .size(width = cardWidth, height = cardHeight)
        ) {
            cardContent()
        }
    }
}

@Composable
internal fun MattelUnoCardBack(
    remainingSlots: Int,
    pendingDrawCount: Int,
    pendingSkipPassActive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 96.dp,
    cardHeight: Dp = 136.dp,
    isDarkFlipSide: Boolean = false
) {
    val backBg = if (isDarkFlipSide) UnoFlipDarkArenaBack else UnoObsidianBack
    val rimColor = if (isDarkFlipSide) UnoFlipDarkArenaRim else UnoCardIvoryRim
    val ovalBg = if (isDarkFlipSide) UnoPurpleVivid else UnoRedVivid
    val ovalBorder = if (isDarkFlipSide) UnoTealVivid else UnoYellowVivid
    Box(modifier = Modifier.size(width = cardWidth, height = cardHeight)) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(16.dp),
            color = backBg,
            border = BorderStroke(
                width = if (enabled) 2.5.dp else 1.5.dp,
                color = if (enabled) ovalBorder else rimColor.copy(alpha = 0.6f)
            ),
            shadowElevation = if (enabled) 6.dp else 2.dp,
            modifier = modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .border(
                        width = 1.5.dp,
                        color = rimColor.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = cardWidth * 0.75f, height = cardHeight * 0.37f)
                        .rotate(-18f)
                        .clip(RoundedCornerShape(50))
                        .background(ovalBg)
                        .border(1.5.dp, ovalBorder, RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isDarkFlipSide) "تاریک" else "اونو",
                        style = if (cardHeight < 110.dp) {
                            MaterialTheme.typography.titleSmall
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        fontWeight = FontWeight.Black,
                        color = if (isDarkFlipSide) UnoCardOnColor else UnoYellowVivid,
                        modifier = Modifier.rotate(18f)
                    )
                }

                if (pendingDrawCount <= 0 && pendingSkipPassActive) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = UnoYellowVivid,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "پرش ⊘",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = UnoYellowInk,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = if (pendingDrawCount > 0 || pendingSkipPassActive) {
                        "پذیرش جریمه"
                    } else {
                        "${PersianDigits.format(remainingSlots)} کارت"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = UnoCardIvoryRim,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 5.dp)
                )
            }
        }

        if (pendingDrawCount > 0) {
            Surface(
                shape = CircleShape,
                color = UnoPenaltyCrimson,
                border = BorderStroke(1.5.dp, UnoCardIvoryRim),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .testTag("uno_pending_penalty_badge")
            ) {
                Text(
                    text = "+${PersianDigits.format(pendingDrawCount)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = UnoCardOnColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
internal fun UnoWildQuadrantsMiniBadge(
    isDarkSide: Boolean = false,
    isMuted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val raw1 = if (isDarkSide) UnoPinkVivid else UnoRedVivid
    val raw2 = if (isDarkSide) UnoTealVivid else UnoBlueVivid
    val raw3 = if (isDarkSide) UnoOrangeVivid else UnoYellowVivid
    val raw4 = if (isDarkSide) UnoPurpleVivid else UnoGreenVivid
    val c1 = if (isMuted) lerp(raw1, UnoObsidianBack, 0.65f) else raw1
    val c2 = if (isMuted) lerp(raw2, UnoObsidianBack, 0.65f) else raw2
    val c3 = if (isMuted) lerp(raw3, UnoObsidianBack, 0.65f) else raw3
    val c4 = if (isMuted) lerp(raw4, UnoObsidianBack, 0.65f) else raw4
    Column(modifier = modifier) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f).fillMaxSize().background(c1))
            Box(modifier = Modifier.weight(1f).fillMaxSize().background(c2))
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f).fillMaxSize().background(c3))
            Box(modifier = Modifier.weight(1f).fillMaxSize().background(c4))
        }
    }
}

@Composable
internal fun UnoWildColorPickerDialog(
    title: String,
    subtitle: String,
    colors: List<UnoCardColor> = UnoCardColor.PLAYABLE_COLORS,
    onSelectColor: (UnoCardColor) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("uno_wild_color_dialog"),
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
                UnoColorGridSelector(
                    testTagPrefix = "uno_wild_color",
                    colors = colors,
                    onSelectColor = onSelectColor
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف")
            }
        }
    )
}

@Composable
internal fun UnoColorGridSelector(
    testTagPrefix: String,
    colors: List<UnoCardColor> = UnoCardColor.PLAYABLE_COLORS,
    onSelectColor: (UnoCardColor) -> Unit
) {
    val rows = remember(colors) { colors.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { color ->
                    val style = unoColorStyle(color)
                    Button(
                        onClick = { onSelectColor(color) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = style.fill,
                            contentColor = style.onFill
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("${testTagPrefix}_${color.wireCode}")
                    ) {
                        Text(
                            text = color.titleFa,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun UnoTargetPlayerDialog(
    dialogTestTag: String,
    itemTagPrefix: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    candidates: List<RoomParticipant>,
    handCountsByPlayer: Map<PlayerId, Int>,
    onSelectTarget: (PlayerId) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(dialogTestTag),
        icon = { Icon(icon, contentDescription = null) },
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall
                )
                candidates.forEach { p ->
                    val count = handCountsByPlayer[p.playerId] ?: 0
                    ElevatedCard(
                        onClick = { onSelectTarget(p.playerId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("${itemTagPrefix}_${p.playerId.value}"),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = p.displayName,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${PersianDigits.format(count)} کارت",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف")
            }
        }
    )
}

@Composable
internal fun UnoSevenSwapTargetDialog(
    candidates: List<RoomParticipant>,
    handCountsByPlayer: Map<PlayerId, Int>,
    onSelectTarget: (PlayerId) -> Unit,
    onDismiss: () -> Unit
) {
    UnoTargetPlayerDialog(
        dialogTestTag = "uno_seven_swap_dialog",
        itemTagPrefix = "uno_swap_target",
        title = "قانون ۷: تعویض دست",
        subtitle = "انتخاب کنید دست فعلی‌تان با کدام بازیکن جابه‌جا شود:",
        icon = Icons.Filled.SwapHoriz,
        candidates = candidates,
        handCountsByPlayer = handCountsByPlayer,
        onSelectTarget = onSelectTarget,
        onDismiss = onDismiss
    )
}

@Composable
internal fun UnoWildDrawFourChallengeDialog(
    challenge: UnoWildDrawFourChallengeState,
    offenderName: String,
    strictPartyPenalty: Boolean,
    canStackPlus4: Boolean,
    onChallenge: () -> Unit,
    onDecline: () -> Unit,
    onDismissToStack: () -> Unit
) {
    val offenderPenalty = if (strictPartyPenalty) 6 else 4
    Dialog(
        onDismissRequest = { if (canStackPlus4) onDismissToStack() else onDecline() }
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .heightIn(max = 520.dp)
                .testTag("uno_wd4_challenge_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Text(
                        text = "چالش بلوف +۴ وحشی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "بازیکن «$offenderName» کارت +۴ وحشی بازی کرد (رنگ قبلی میز: ${challenge.priorActiveColor.titleFa}).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "اگر کارت هم‌رنگ ${challenge.priorActiveColor.titleFa} در دست داشت (بلوف)، او +${PersianDigits.format(offenderPenalty)} کارت جریمه می‌کشد؛ در غیر این صورت شما +۶ کارت می‌کشید!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onChallenge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("uno_wd4_challenge_button")
                    ) {
                        Text(
                            text = "به چالش کشیدن (+۴ بلوف!)",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onDecline,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("uno_wd4_decline_button")
                    ) {
                        Text(
                            text = "پذیرش جریمه (+۴)",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (canStackPlus4) {
                        FilledTonalButton(
                            onClick = onDismissToStack,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("uno_wd4_dismiss_to_stack_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Layers,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "یا انباشتن +۴ از دست",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
