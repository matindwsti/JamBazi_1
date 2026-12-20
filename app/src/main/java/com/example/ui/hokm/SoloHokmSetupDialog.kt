package com.example.ui.hokm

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.hokm.HokmConfig

/**
 * پنجره راه‌اندازی فوری بازی تک‌نفره «حکم» با هوش مصنوعی (۲، ۳ یا ۴ نفره شراکتی).
 */
@Composable
fun SoloHokmSetupDialog(
    onStartSoloMatch: (botCount: Int, config: HokmConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var botCount by remember { mutableIntStateOf(3) }
    var targetMatchPoints by remember { mutableIntStateOf(7) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("solo_hokm_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "بازی تک‌نفره حکم با ربات",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "بدون نیاز به وای‌فای، بلوتوث یا هات‌اسپات؛ بلافاصله با هوش مصنوعی حکم بازی کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "تعداد بازیکنان میز",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        1 to "۲ نفره",
                        2 to "۳ نفره",
                        3 to "۴ نفره شراکتی"
                    ).forEach { (bots, label) ->
                        FilterChip(
                            selected = botCount == bots,
                            onClick = { botCount = bots },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("solo_hokm_${bots + 1}p_chip")
                        )
                    }
                }

                Text(
                    text = "تعداد دست لازم برای برد کل",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3, 5, 7).forEach { value ->
                        val label = if (value == 7) "۷ دست (اصلی)" else "${PersianDigits.format(value)} دست"
                        FilterChip(
                            selected = targetMatchPoints == value,
                            onClick = { targetMatchPoints = value },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("solo_hokm_target_$value")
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
                        HokmConfig(targetMatchPoints = targetMatchPoints)
                    )
                },
                modifier = Modifier.testTag("solo_hokm_start_button")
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
