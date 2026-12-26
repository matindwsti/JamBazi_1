package com.example.ui.sheryadetnare

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.BotDifficulty
import com.example.game.sheryadetnare.PoetryCollection
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNareMode
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.ui.session.BotDifficultyPillRow

/**
 * پنجره راه‌اندازی فوری بازی تک‌نفره «شعر یادت نره» با هوش مصنوعی
 * (۱ تا ۳ ربات، سطح سختی، تعداد دور و انتخاب مجموعه‌های شعر — همیشه در حالت ۴گزینه‌ای خودکار).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoloSherYadetNareSetupDialog(
    onStartSoloMatch: (botCount: Int, config: SherYadetNareRulesConfig, difficulty: BotDifficulty) -> Unit,
    onDismiss: () -> Unit,
    initialDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    onOpenAudioLocal: (() -> Unit)? = null,
    onOpenAudioOnline: (() -> Unit)? = null
) {
    var botCount by remember { mutableIntStateOf(1) }
    var roundsPerPlayer by remember { mutableIntStateOf(SherYadetNareConstants.DEFAULT_ROUNDS_PER_PLAYER) }
    var difficulty by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }
    var selectedCollections by remember { mutableStateOf(PoetryCollection.entries.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("solo_sher_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "بازی تک‌نفره شعر یادت نره با ربات",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onOpenAudioLocal != null || onOpenAudioOnline != null) {
                    Text(
                        text = "یا حالت‌های حدس آهنگ را امتحان کنید",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onOpenAudioLocal != null) {
                            SherSetupChipSurface(
                                label = "حالت ۲: حدس آهنگ از حافظه گوشی (آفلاین + هوش صوتی)",
                                selected = false,
                                onClick = {
                                    onDismiss()
                                    onOpenAudioLocal()
                                },
                                testTag = "solo_sher_open_audio_local",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (onOpenAudioOnline != null) {
                            SherSetupChipSurface(
                                label = "حالت ۳: حدس آهنگ آنلاین (پخش ۳۰ ثانیه‌ای)",
                                selected = false,
                                onClick = {
                                    onDismiss()
                                    onOpenAudioOnline()
                                },
                                testTag = "solo_sher_open_audio_online",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.size(2.dp))
                }
                Text(
                    text = "تعداد بازیکنان",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2, 3).forEach { bots ->
                        val totalPlayers = bots + 1
                        SherSetupChipSurface(
                            label = "${PersianDigits.format(totalPlayers)} نفره",
                            selected = botCount == bots,
                            onClick = { botCount = bots },
                            testTag = "solo_sher_${totalPlayers}p_chip",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "تعداد دور هر بازیکن",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (SherYadetNareConstants.MIN_ROUNDS_PER_PLAYER..SherYadetNareConstants.MAX_ROUNDS_PER_PLAYER).forEach { rounds ->
                        SherSetupChipSurface(
                            label = "${PersianDigits.format(rounds)} دور",
                            selected = roundsPerPlayer == rounds,
                            onClick = { roundsPerPlayer = rounds },
                            testTag = "solo_sher_rounds_${rounds}_chip",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "سطح هوش مصنوعی",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                BotDifficultyPillRow(
                    selected = difficulty,
                    onSelected = { difficulty = it },
                    testTagPrefix = "solo_sher_difficulty_"
                )

                Text(
                    text = "مجموعه‌های شعر",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PoetryCollection.entries.forEach { collection ->
                        val isSelected = collection in selectedCollections
                        SherSetupChipSurface(
                            label = collection.labelFa,
                            selected = isSelected,
                            onClick = {
                                selectedCollections = if (isSelected && selectedCollections.size > 1) {
                                    selectedCollections - collection
                                } else {
                                    selectedCollections + collection
                                }
                            },
                            testTag = "solo_sher_col_${collection.wireCode}"
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStartSoloMatch(
                        botCount,
                        SherYadetNareRulesConfig(
                            mode = SherYadetNareMode.MISSING_WORD_CHOICE,
                            roundsPerPlayer = roundsPerPlayer,
                            enabledCollections = selectedCollections.ifEmpty { PoetryCollection.entries.toSet() }
                        ),
                        difficulty
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("solo_sher_start_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("شروع فوری بازی")
            }
        },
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
private fun SherSetupChipSurface(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = MaterialTheme.shapes.small,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = if (selected) {
            BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
