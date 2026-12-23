package com.example.ui.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GameQuickGuideCatalog
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.TableThemeOverride
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConstants
import com.example.game.uno.UnoConstants
import com.example.ui.carddeck.CardBackPatternCanvas
import com.example.ui.components.GameQuickGuideSheet

/**
 * پنل سریع تنظیمات در میانه بازی و لابی (سرعت بازی، سطح هوش مصنوعی، تم میز، پشت کارت، خوانایی کارت، صدا و ویبره).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onDismiss: () -> Unit,
    showBotDifficulty: Boolean = true,
    onBotDifficultySelected: (BotDifficulty) -> Unit = {},
    onTableThemeOverrideSelected: (TableThemeOverride) -> Unit = {},
    onCardBackThemeSelected: (GlobalCardBackTheme) -> Unit = {},
    onLargeCardModeToggled: (Boolean) -> Unit = {},
    onOpenQuickGuide: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasQuickGuide = remember(gameId) {
        gameId.isNotBlank() && GameQuickGuideCatalog.guideFor(gameId) != null
    }
    var showFallbackQuickGuide by remember(gameId) { mutableStateOf(false) }
    val showCardBackPicker = gameId == ChaharBargConstants.GAME_ID ||
        gameId == HaftKhabisConstants.GAME_ID ||
        gameId == HokmConstants.GAME_ID
    val showGlobalCardBackThemePicker = gameId.isBlank() ||
        showCardBackPicker ||
        gameId == UnoConstants.GAME_ID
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
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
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
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hasQuickGuide) {
                    FilledTonalButton(
                        onClick = {
                            if (onOpenQuickGuide != null) {
                                onOpenQuickGuide()
                            } else {
                                showFallbackQuickGuide = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("in_game_open_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "آموزش سریع قوانین این بازی",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HorizontalDivider()
                }

                // ۱. سرعت بازی (مقیاس هم‌زمان انیمیشن‌ها و ریتم ربات‌ها)
                QuickSectionHeader(icon = Icons.Filled.Speed, title = "سرعت بازی")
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
                                .heightIn(min = 48.dp)
                                .testTag("quick_settings_speed_${speed.wireCode}")
                        )
                    }
                }

                // ۲. سطح هوش مصنوعی ربات‌ها (در بازی‌های دارای ربات / لابی)
                if (showBotDifficulty) {
                    HorizontalDivider()
                    QuickSectionHeader(icon = Icons.Filled.SmartToy, title = "سطح هوش مصنوعی ربات‌ها")
                    BotDifficultyPillRow(
                        selected = prefs.botDifficulty,
                        onSelected = onBotDifficultySelected,
                        testTagPrefix = "quick_settings_bot_difficulty_"
                    )
                }

                HorizontalDivider()

                // ۳. تم اتمسفر میز بازی (زنده روی همه ۱۲ بازی)
                QuickSectionHeader(icon = Icons.Filled.ColorLens, title = "فضای رنگی میز بازی")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TableThemeOverride.entries.forEach { theme ->
                        FilterChip(
                            selected = prefs.tableThemeOverride == theme,
                            onClick = { onTableThemeOverrideSelected(theme) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(tableThemeSwatchColor(theme))
                                )
                            },
                            label = {
                                Text(
                                    text = theme.titleFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quick_settings_table_theme_${theme.wireCode}")
                        )
                    }
                }

                // ۴. تم سراسری پشت کارت (حکم، چهاربرگ، هفت خبیث، اونو)
                if (showGlobalCardBackThemePicker) {
                    HorizontalDivider()
                    QuickSectionHeader(icon = Icons.Filled.Style, title = "تم پشت کارت‌ها")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GlobalCardBackTheme.entries.forEach { theme ->
                            FilterChip(
                                selected = prefs.cardBackTheme == theme,
                                onClick = { onCardBackThemeSelected(theme) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(globalCardBackSwatchColor(theme))
                                    )
                                },
                                label = {
                                    Text(
                                        text = theme.titleFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("quick_settings_global_card_back_${theme.wireCode}")
                            )
                        }
                    }
                }

                HorizontalDivider()

                // ۵. خوانایی کارت‌ها، افکت صوتی، ویبره و انیمیشن‌های میز
                QuickToggleRow(
                    icon = Icons.Filled.ZoomIn,
                    title = "کارت‌های بزرگ و خوانا",
                    subtitle = "افزایش وضوح اعداد و حاشیه کارت‌ها",
                    checked = prefs.largeCardMode,
                    onCheckedChange = onLargeCardModeToggled,
                    testTag = "quick_settings_large_card_switch"
                )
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

                // ۶. طرح پشت کارت (چهاربرگ، حکم و هفت خبیث)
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

                // ۷. طرح پس‌زمینه میز بازی (چهاربرگ و حکم)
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
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showFallbackQuickGuide) {
        GameQuickGuideSheet(
            gameId = gameId,
            onDismiss = { showFallbackQuickGuide = false }
        )
    }
}

@Composable
fun BotDifficultyPillRow(
    selected: BotDifficulty,
    onSelected: (BotDifficulty) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "bot_difficulty_"
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BotDifficulty.entries.forEach { level ->
            FilterChip(
                selected = selected == level,
                onClick = { onSelected(level) },
                label = {
                    Text(
                        text = level.titleFa,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected == level) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("$testTagPrefix${level.wireCode}")
            )
        }
    }
}

@Composable
private fun QuickSectionHeader(
    icon: ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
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

private fun tableThemeSwatchColor(theme: TableThemeOverride): Color = when (theme) {
    TableThemeOverride.AUTO -> Color(0xFFD8B46C)
    TableThemeOverride.EMERALD_FELT -> Color(0xFF1E7B5B)
    TableThemeOverride.ROYAL_BURGUNDY -> Color(0xFF8E2448)
    TableThemeOverride.MIDNIGHT_TABLE -> Color(0xFF2E54A3)
    TableThemeOverride.NOCTURNAL_DARK -> Color(0xFF232B45)
}

private fun globalCardBackSwatchColor(theme: GlobalCardBackTheme): Color = when (theme) {
    GlobalCardBackTheme.CLASSIC_PERSIAN -> Color(0xFFB71C1C)
    GlobalCardBackTheme.ROYAL_GOLD -> Color(0xFFE0B44A)
    GlobalCardBackTheme.MIDNIGHT_GEOMETRIC -> Color(0xFF2D5CA8)
    GlobalCardBackTheme.CRIMSON_VELVET -> Color(0xFF7B1633)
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
