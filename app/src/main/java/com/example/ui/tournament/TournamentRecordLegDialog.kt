package com.example.ui.tournament

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.PartyTournamentState
import com.example.domain.model.TournamentLeg
import com.example.domain.model.TournamentScoringPreset

/**
 * دیالوگ مشترک ثبت نتیجه مرحله (هم برای ثبت دستی و هم برای تأیید خودکار
 * پس از بازگشت از یک بازی Pass-and-Play پایان‌یافته).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TournamentRecordLegDialog(
    tournament: PartyTournamentState,
    leg: TournamentLeg,
    initialWinnerIds: List<String> = emptyList(),
    summaryNoteFa: String = "",
    onConfirm: (winnerIds: List<String>, runnerUpIds: List<String>, noteFa: String) -> Unit,
    onDismiss: () -> Unit
) {
    val validIds = remember(tournament.players) { tournament.players.map { it.id }.toSet() }
    var selectedWinners by remember(tournament.tournamentId, leg.legIndex, initialWinnerIds) {
        mutableStateOf(initialWinnerIds.filter { it in validIds }.toSet())
    }
    var selectedRunnerUp by remember(tournament.tournamentId, leg.legIndex) {
        mutableStateOf<String?>(null)
    }

    val isTeamGame = remember(leg.gameId, tournament.players.size) {
        isTeamScoringLeg(leg.gameId, tournament.players.size)
    }
    val showRunnerUpSection = tournament.scoringPreset == TournamentScoringPreset.CLASSIC_PODIUM &&
        !isTeamGame &&
        selectedWinners.size == 1
    val gameTitle = remember(leg.gameId) { tournamentGameTitleFa(leg.gameId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("tournament_record_leg_dialog"),
        containerColor = TournamentPalette.ObsidianElevated,
        titleContentColor = TournamentPalette.OnObsidianPrimary,
        textContentColor = TournamentPalette.OnObsidianPrimary,
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(TournamentPalette.GoldRich.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = TournamentPalette.GoldAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ثبت نتیجه مرحله ${PersianDigits.format(leg.legIndex + 1)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$gameTitle • ${tournament.scoringPreset.titleFa}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TournamentPalette.OnObsidianSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (summaryNoteFa.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TournamentPalette.EmeraldSoft,
                        border = BorderStroke(1.dp, TournamentPalette.EmeraldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .semantics(mergeDescendants = true) {}
                            .testTag("tournament_record_note_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = TournamentPalette.EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = summaryNoteFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = TournamentPalette.OnObsidianPrimary
                            )
                        }
                    }
                }

                Text(
                    text = if (isTeamGame) {
                        "برندگان (اعضای تیم برنده را انتخاب کنید):"
                    } else {
                        "برنده یا برندگان مشترک را انتخاب کنید:"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TournamentPalette.GoldAccent
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tournament.players.forEach { player ->
                        val isSelected = player.id in selectedWinners
                        Surface(
                            onClick = {
                                selectedWinners = if (isSelected) {
                                    selectedWinners - player.id
                                } else {
                                    selectedWinners + player.id
                                }
                                if (selectedRunnerUp in selectedWinners || selectedWinners.size != 1) {
                                    selectedRunnerUp = null
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                TournamentPalette.GoldRich.copy(alpha = 0.24f)
                            } else {
                                TournamentPalette.ObsidianDeep
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    TournamentPalette.GoldAccent
                                } else {
                                    TournamentPalette.ObsidianBorder
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("tournament_winner_chip_${player.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = TournamentPalette.GoldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = player.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        TournamentPalette.GoldAccent
                                    } else {
                                        TournamentPalette.OnObsidianPrimary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (showRunnerUpSection) {
                    val runnerUpCandidates = tournament.players.filter { it.id !in selectedWinners }
                    if (runnerUpCandidates.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "نفر دوم (اختیاری — ۲ امتیاز):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TournamentPalette.OnObsidianSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                runnerUpCandidates.forEach { player ->
                                    val isRunnerUp = selectedRunnerUp == player.id
                                    Surface(
                                        onClick = {
                                            selectedRunnerUp = if (isRunnerUp) null else player.id
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isRunnerUp) {
                                            TournamentPalette.EmeraldSoft
                                        } else {
                                            TournamentPalette.ObsidianDeep
                                        },
                                        border = BorderStroke(
                                            width = if (isRunnerUp) 1.5.dp else 1.dp,
                                            color = if (isRunnerUp) {
                                                TournamentPalette.EmeraldAccent
                                            } else {
                                                TournamentPalette.ObsidianBorder
                                            }
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .testTag("tournament_runner_up_chip_${player.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (isRunnerUp) {
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = null,
                                                    tint = TournamentPalette.EmeraldAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = player.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isRunnerUp) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isRunnerUp) {
                                                    TournamentPalette.EmeraldAccent
                                                } else {
                                                    TournamentPalette.OnObsidianPrimary
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (tournament.scoringPreset == TournamentScoringPreset.CLASSIC_PODIUM &&
                    (isTeamGame || selectedWinners.size > 1)
                ) {
                    Text(
                        text = "در بازی‌های تیمی یا چندبرنده‌ای، امتیاز نفر دوم محاسبه نمی‌شود (برنده ۳ و سایرین ۱ امتیاز).",
                        style = MaterialTheme.typography.labelSmall,
                        color = TournamentPalette.OnObsidianSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val orderedWinners = tournament.players
                        .filter { it.id in selectedWinners }
                        .map { it.id }
                    val winnerNames = tournament.players
                        .filter { it.id in selectedWinners }
                        .map { it.name }
                    val runnerUpIds = if (showRunnerUpSection && selectedRunnerUp != null) {
                        listOf(selectedRunnerUp!!)
                    } else {
                        emptyList()
                    }
                    val note = summaryNoteFa.trim().ifEmpty {
                        if (winnerNames.isNotEmpty()) "برنده: ${winnerNames.joinToString(" و ")}" else ""
                    }
                    onConfirm(orderedWinners, runnerUpIds, note)
                },
                enabled = selectedWinners.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TournamentPalette.GoldRich,
                    contentColor = TournamentPalette.ObsidianDeep,
                    disabledContainerColor = TournamentPalette.ObsidianBorder,
                    disabledContentColor = TournamentPalette.OnObsidianSecondary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("tournament_confirm_record_button")
            ) {
                Text("ثبت در جدول", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("tournament_cancel_record_button")
            ) {
                Text("فعلاً نه", color = TournamentPalette.OnObsidianSecondary)
            }
        }
    )
}
