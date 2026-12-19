package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.SavedGameConfigPreset

/**
 * بخش مدیریت پیش‌تنظیم‌های محلی برای صفحات تنظیمات هر بازی:
 * ذخیره، بارگذاری تک‌لمسی و حذف تنظیمات بدون نیاز به اینترنت.
 */
@Composable
fun GameConfigPresetsCard(
    presets: List<SavedGameConfigPreset>,
    onApplyPreset: (SavedGameConfigPreset) -> Unit,
    onSavePreset: (presetNameFa: String) -> Unit,
    onDeletePreset: (presetId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var nameErrorFa by remember { mutableStateOf<String?>(null) }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("game_presets_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "پیش‌تنظیم‌های ذخیره‌شده",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                FilledTonalButton(
                    onClick = {
                        presetNameInput = ""
                        nameErrorFa = null
                        showSaveDialog = true
                    },
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("save_preset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ذخیره تنظیمات", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (presets.isEmpty()) {
                Text(
                    text = "هنوز پیش‌تنظیمی برای این بازی ذخیره نشده است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("empty_presets_hint")
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(presets, key = { it.id }) { preset ->
                        InputChip(
                            selected = false,
                            onClick = { onApplyPreset(preset) },
                            modifier = Modifier.testTag("preset_chip_${preset.id}"),
                            label = {
                                Text(
                                    text = preset.presetNameFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { onDeletePreset(preset.id) },
                                    modifier = Modifier
                                        .size(24.dp)
                                        .testTag("delete_preset_${preset.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "حذف ${preset.presetNameFa}",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            modifier = Modifier.testTag("save_preset_dialog"),
            title = { Text("ذخیره پیش‌تنظیم جدید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = {
                            presetNameInput = it.take(32)
                            nameErrorFa = null
                        },
                        singleLine = true,
                        label = { Text("نام پیش‌تنظیم (مثلاً دورهمی سریع)") },
                        isError = nameErrorFa != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_name_input")
                    )
                    nameErrorFa?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = presetNameInput.trim()
                        if (trimmed.isEmpty()) {
                            nameErrorFa = "لطفاً یک نام فارسی برای پیش‌تنظیم بنویسید."
                        } else {
                            onSavePreset(trimmed)
                            showSaveDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_preset_button")
                ) {
                    Text("ذخیره")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}
