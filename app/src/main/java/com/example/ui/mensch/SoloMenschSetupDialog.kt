package com.example.ui.mensch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.mensch.MenschConfig

/**
 * پنجره راه‌اندازی فوری بازی تک‌نفره «منچ» با هوش مصنوعی (۲، ۳ یا ۴ نفره).
 */
@Composable
fun SoloMenschSetupDialog(
    onStartSoloMatch: (botCount: Int, config: MenschConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var botCount by remember { mutableIntStateOf(3) }
    var threeRollsWhenEmpty by remember { mutableStateOf(true) }
    var tripleSixForfeitsTurn by remember { mutableStateOf(true) }
    var safeStartSquares by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("solo_mensch_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "بازی تک‌نفره منچ با ربات",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "بدون نیاز به شبکه؛ بلافاصله با ربات‌های هوشمند روی صفحه ۴۰ خانه‌ای منچ بازی کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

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
                        FilterChip(
                            selected = botCount == bots,
                            onClick = { botCount = bots },
                            label = {
                                Text(
                                    text = "${PersianDigits.format(totalPlayers)} نفره",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("solo_mensch_${totalPlayers}p_chip")
                        )
                    }
                }

                SoloMenschOptionRow(
                    label = "۳ بار تاس در زمین خالی",
                    checked = threeRollsWhenEmpty,
                    onCheckedChange = { threeRollsWhenEmpty = it },
                    testTag = "solo_mensch_three_rolls_switch"
                )
                SoloMenschOptionRow(
                    label = "سوختن نوبت با ۳ تا ۶ پیاپی",
                    checked = tripleSixForfeitsTurn,
                    onCheckedChange = { tripleSixForfeitsTurn = it },
                    testTag = "solo_mensch_triple_six_switch"
                )
                SoloMenschOptionRow(
                    label = "امن بودن خانه شروع حریف",
                    checked = safeStartSquares,
                    onCheckedChange = { safeStartSquares = it },
                    testTag = "solo_mensch_safe_start_switch"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onStartSoloMatch(
                        botCount,
                        MenschConfig(
                            threeRollsWhenEmpty = threeRollsWhenEmpty,
                            tripleSixForfeitsTurn = tripleSixForfeitsTurn,
                            safeStartSquares = safeStartSquares
                        )
                    )
                },
                modifier = Modifier.testTag("solo_mensch_start_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("شروع فوری بازی")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
private fun SoloMenschOptionRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
