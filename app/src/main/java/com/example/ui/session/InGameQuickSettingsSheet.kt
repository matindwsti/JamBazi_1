package com.example.ui.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConstants
import com.example.ui.carddeck.CardBackPatternCanvas

/**
 * پنل سریع تنظیمات در میانه بازی (سرعت بازی، صدا، بازخورد لمسی، پشت کارت و طرح میز).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InGameQuickSettingsSheet(
    gameId: String,
    prefs: InGamePreferencesUiState,
    onAnimationSpeedSelected: (GameAnimationSpeed) -> Unit,
    onSoundEffectsToggled: (Boolean) -> Unit,
    onHapticsToggled: (Boolean) -> Unit,
    onTabletopAnimationsToggled: (Boolean) -> Unit,
    onCardBackStyleSelected: (CardBackStyle) -> Unit,
    onChaharBargTableStyleSelected: (ChaharBargTableStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val showCardBackPicker = gameId == ChaharBargConstants.GAME_ID ||
        gameId == HaftKhabisConstants.GAME_ID ||
        gameId == HokmConstants.GAME_ID
    val showTableStylePicker = gameId == ChaharBargConstants.GAME_ID ||
        gameId == HokmConstants.GAME_ID

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("in_game_quick_settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تنظیمات سریع میز بازی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("quick_settings_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "بستن تنظیمات سریع"
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            // ۱. سرعت بازی (مقیاس هم‌زمان انیمیشن‌ها و ریتم ربات‌ها)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Speed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "سرعت بازی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameAnimationSpeed.entries.forEach { speed ->
                    FilterChip(
                        selected = prefs.animationSpeed == speed,
                        onClick = { onAnimationSpeedSelected(speed) },
                        label = {
                            Text(
                                text = speed.titleFa,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_settings_speed_${speed.wireCode}")
                    )
                }
            }

            HorizontalDivider()

            // ۲. افکت صوتی، ویبره و انیمیشن‌های میز
            QuickToggleRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "افکت‌های صوتی",
                subtitle = "صدای پخش کارت، خط، سور و نوبت",
                checked = prefs.soundEffectsEnabled,
                onCheckedChange = onSoundEffectsToggled,
                testTag = "quick_settings_sound_switch"
            )
            QuickToggleRow(
                icon = Icons.Filled.Vibration,
                title = "بازخورد لمسی (ویبره)",
                subtitle = "لرزش ملایم روی لمس‌ها، سور و بستن مربع",
                checked = prefs.hapticsEnabled,
                onCheckedChange = onHapticsToggled,
                testTag = "quick_settings_haptics_switch"
            )
            QuickToggleRow(
                icon = Icons.Filled.AutoAwesomeMotion,
                title = "انیمیشن‌های پیشرفته میز",
                subtitle = "پخش قوسی کارت‌ها و افکت‌های حرکتی",
                checked = prefs.tabletopAnimationsEnabled,
                onCheckedChange = onTabletopAnimationsToggled,
                testTag = "quick_settings_animations_switch"
            )

            // ۳. طرح پشت کارت (چهاربرگ و هفت خبیث)
            if (showCardBackPicker) {
                HorizontalDivider()
                Text(
                    text = "طرح پشت کارت‌ها",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardBackStyle.entries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { style ->
                                val selected = prefs.cardBackStyle == style
                                Surface(
                                    onClick = { onCardBackStyleSelected(style) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_settings_card_back_${style.wireCode}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CardBackPatternCanvas(
                                            style = style,
                                            modifier = Modifier
                                                .size(width = 40.dp, height = 56.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                        Text(
                                            text = style.titleFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ۴. طرح پس‌زمینه میز بازی (چهاربرگ و حکم)
            if (showTableStylePicker) {
                HorizontalDivider()
                Text(
                    text = if (gameId == HokmConstants.GAME_ID) "طرح پس‌زمینه میز حکم" else "طرح پس‌زمینه میز چهاربرگ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChaharBargTableStyle.entries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { style ->
                                val selected = prefs.chaharBargTableStyle == style
                                Surface(
                                    onClick = { onChaharBargTableStyleSelected(style) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_settings_table_style_${style.wireCode}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        QuickTableSwatchPreview(
                                            style = style,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Text(
                                            text = style.titleFa,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun QuickToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun QuickTableSwatchPreview(
    style: ChaharBargTableStyle,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val (outer, inner, gold) = when (style) {
            ChaharBargTableStyle.CRIMSON_CARPET -> Triple(Color(0xFF4F0B14), Color(0xFF8C1626), Color(0xFFD9B25F))
            ChaharBargTableStyle.NAVY_TERMEH -> Triple(Color(0xFF0A1630), Color(0xFF1A3468), Color(0xFFD9B25F))
            ChaharBargTableStyle.VELVET_BURGUNDY -> Triple(Color(0xFF2B0815), Color(0xFF5D132E), Color(0xFFE0B469))
            ChaharBargTableStyle.EMERALD_CLASSIC -> Triple(Color(0xFF08291C), Color(0xFF135539), Color(0xFFD8B86A))
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(inner, outer),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = maxOf(size.width, size.height) * 0.72f
            )
        )
        drawCircle(
            color = gold.copy(alpha = 0.75f),
            radius = minOf(size.width, size.height) * 0.30f,
            style = Stroke(width = 1.4.dp.toPx())
        )
    }
}
