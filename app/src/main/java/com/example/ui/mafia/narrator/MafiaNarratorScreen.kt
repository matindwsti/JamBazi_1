package com.example.ui.mafia.narrator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.mafia.narrator.MafiaNarratorEngine
import com.example.game.mafia.narrator.MafiaNarratorState
import com.example.game.mafia.narrator.NarratorFaction
import com.example.game.mafia.narrator.NarratorPhase
import com.example.game.mafia.narrator.NarratorRole
import com.example.ui.components.GameAtmosphericBackdrop
import com.example.ui.components.GameTableAtmosphere

/**
 * صفحه داشبورد کامل حالت «راوی اختیاری مافیا» (God-Mode).
 * تمام منطق توزیع نقش، ترتیب شب، حل‌وفصل صبح و تشخیص برنده مستقیماً از [MafiaNarratorEngine] می‌آید.
 */
@Composable
fun MafiaNarratorScreen(
    state: MafiaNarratorState,
    timerRemainingSec: Int?,
    isTimerRunning: Boolean,
    errorFa: String?,
    onConfirmCurrentPlayerSawRole: () -> Unit,
    onRecordMafiaTarget: (String?) -> Unit,
    onRecordDoctorSave: (String?) -> Unit,
    onRecordDetectiveQuery: (String?) -> Unit,
    onAdvanceAfterDetective: () -> Unit,
    onRecordSniperAction: (String?) -> Unit,
    onProceedFromMorningToDay: () -> Unit,
    onToggleDiscussionTimer: () -> Unit,
    onStartDefenseTimerPreset: () -> Unit,
    onResetDiscussionTimer: () -> Unit,
    onStartDayVoting: () -> Unit,
    onAdjustDayVote: (String, Int) -> Unit,
    onResolveDayElimination: (String?) -> Unit,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        GameAtmosphericBackdrop(
            atmosphere = GameTableAtmosphere.NOCTURNAL_MAFIA,
            modifier = modifier
                .fillMaxSize()
                .testTag("mafia_narrator_screen")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MafiaNarratorPhaseHeader(state = state)

                    if (!errorFa.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MafiaNarratorPalette.CrimsonContainer,
                            border = BorderStroke(1.dp, MafiaNarratorPalette.CrimsonAccent)
                        ) {
                            Text(
                                text = errorFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MafiaNarratorPalette.CrimsonOnContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }

                    // کشوی محرمانه نقش‌ها فقط در فازهای مدیریت راوی نمایش داده می‌شود و پیش‌فرض بسته است.
                    if (state.phase != NarratorPhase.ROLE_DISTRIBUTION &&
                        state.phase != NarratorPhase.MATCH_FINISHED
                    ) {
                        MafiaNarratorRolesPeekDrawer(state = state)
                    }

                    when (state.phase) {
                        NarratorPhase.ROLE_DISTRIBUTION -> RoleDistributionCard(
                            state = state,
                            onConfirmSeen = onConfirmCurrentPlayerSawRole
                        )
                        NarratorPhase.NIGHT_MAFIA -> NightMafiaCard(
                            state = state,
                            onConfirm = onRecordMafiaTarget
                        )
                        NarratorPhase.NIGHT_DOCTOR -> NightDoctorCard(
                            state = state,
                            onConfirm = onRecordDoctorSave
                        )
                        NarratorPhase.NIGHT_DETECTIVE -> NightDetectiveCard(
                            state = state,
                            onQuery = onRecordDetectiveQuery,
                            onContinue = onAdvanceAfterDetective
                        )
                        NarratorPhase.NIGHT_SNIPER -> NightSniperCard(
                            state = state,
                            onConfirmShot = onRecordSniperAction
                        )
                        NarratorPhase.MORNING_REPORT -> MorningReportCard(
                            state = state,
                            onProceed = onProceedFromMorningToDay
                        )
                        NarratorPhase.DAY_DISCUSSION -> DayDiscussionCard(
                            state = state,
                            timerRemainingSec = timerRemainingSec ?: state.config.dayDiscussionSec,
                            isTimerRunning = isTimerRunning,
                            onToggleTimer = onToggleDiscussionTimer,
                            onStartDefensePreset = onStartDefenseTimerPreset,
                            onResetTimer = onResetDiscussionTimer,
                            onStartVoting = onStartDayVoting
                        )
                        NarratorPhase.DAY_VOTING -> DayVotingCard(
                            state = state,
                            onAdjustVote = onAdjustDayVote,
                            onConfirmElimination = onResolveDayElimination
                        )
                        NarratorPhase.MATCH_FINISHED -> MatchFinishedCard(
                            state = state,
                            onRematch = onRematch,
                            onExit = onExit
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun RoleDistributionCard(
    state: MafiaNarratorState,
    onConfirmSeen: () -> Unit
) {
    val player = state.currentDistributionPlayer ?: return
    val isLastPlayer = state.distributionCursorIndex >= state.players.lastIndex
    val factionColor = factionAccentColor(player.faction)
    val mafiaMates = if (player.role.isMafiaFaction) {
        state.players.filter { it.role.isMafiaFaction && it.playerId != player.playerId }
    } else {
        emptyList()
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MafiaNarratorPalette.ObsidianSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, factionColor.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "نوبت ${PersianDigits.format(state.distributionCursorIndex + 1)} از ${PersianDigits.format(state.players.size)}",
                style = MaterialTheme.typography.labelLarge,
                color = MafiaNarratorPalette.TextMuted
            )

            Text(
                text = player.displayName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MafiaNarratorPalette.TextPrimary,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = CircleShape,
                color = factionContainerColor(player.faction),
                border = BorderStroke(1.dp, factionColor.copy(alpha = 0.65f))
            ) {
                Text(
                    text = "جناح ${player.faction.titleFa}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = factionOnContainerColor(player.faction),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Text(
                text = player.role.titleFa,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = factionColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("narrator_revealed_role_title")
            )

            Text(
                text = player.role.shortDescriptionFa,
                style = MaterialTheme.typography.bodyMedium,
                color = MafiaNarratorPalette.TextMuted,
                textAlign = TextAlign.Center
            )

            if (mafiaMates.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MafiaNarratorPalette.CrimsonContainer,
                    border = BorderStroke(1.dp, MafiaNarratorPalette.CrimsonAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "هم‌تیمی‌های مافیا: ${mafiaMates.joinToString("، ") { it.displayName }}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MafiaNarratorPalette.CrimsonOnContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onConfirmSeen,
                colors = ButtonDefaults.buttonColors(
                    containerColor = factionColor,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("narrator_confirm_role_button")
            ) {
                Text(
                    text = if (isLastPlayer) {
                        "نقشم را دیدم — تحویل به ${state.narratorName}"
                    } else {
                        "نقشم را دیدم — نفر بعدی"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NightMafiaCard(
    state: MafiaNarratorState,
    onConfirm: (String?) -> Unit
) {
    var selectedTargetId by remember(state.roundNumber, state.phase) { mutableStateOf<String?>(null) }
    var noKillSelected by remember(state.roundNumber, state.phase) { mutableStateOf(false) }

    NarratorPhasePanel(
        icon = Icons.Filled.NightsStay,
        title = "مافیا چشم باز می‌کند",
        subtitle = "هدف شلیک امشب تیم مافیا را انتخاب کنید (فقط بازیکنان غیرمافیایی زنده).",
        accentColor = MafiaNarratorPalette.CrimsonAccent
    ) {
        val candidates = state.players.filter { !it.role.isMafiaFaction }
        candidates.forEach { seat ->
            MafiaNarratorTargetCard(
                seat = seat,
                selected = !noKillSelected && selectedTargetId == seat.playerId,
                enabled = true,
                accentColor = MafiaNarratorPalette.CrimsonAccent,
                onClick = {
                    noKillSelected = false
                    selectedTargetId = seat.playerId
                },
                modifier = Modifier.testTag("narrator_target_${seat.playerId}")
            )
        }

        Surface(
            onClick = {
                noKillSelected = true
                selectedTargetId = null
            },
            shape = RoundedCornerShape(14.dp),
            color = if (noKillSelected) {
                MafiaNarratorPalette.AmberContainer
            } else {
                MafiaNarratorPalette.ObsidianElevated
            },
            border = BorderStroke(
                if (noKillSelected) 1.5.dp else 1.dp,
                if (noKillSelected) MafiaNarratorPalette.AmberAccent else MafiaNarratorPalette.SlateOutline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("narrator_mafia_no_kill_option")
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "بدون شلیک امشب",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (noKillSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (noKillSelected) {
                        MafiaNarratorPalette.AmberOnContainer
                    } else {
                        MafiaNarratorPalette.TextPrimary
                    }
                )
            }
        }

        Button(
            onClick = { onConfirm(if (noKillSelected) null else selectedTargetId) },
            enabled = noKillSelected || selectedTargetId != null,
            colors = ButtonDefaults.buttonColors(
                containerColor = MafiaNarratorPalette.CrimsonAccent,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("narrator_night_confirm_button")
        ) {
            Text(
                text = "تأیید انتخاب مافیا",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun NightDoctorCard(
    state: MafiaNarratorState,
    onConfirm: (String?) -> Unit
) {
    val doctorSeat = state.alivePlayerWithRole(NarratorRole.DOCTOR)
    val remainingSelfSaves = (state.config.maxDoctorSelfSaves - state.doctorSelfSavesUsed).coerceAtLeast(0)
    var selectedTargetId by remember(state.roundNumber, state.phase) { mutableStateOf<String?>(null) }

    NarratorPhasePanel(
        icon = Icons.Filled.LocalHospital,
        title = "نوبت دکتر",
        subtitle = "انتخاب کنید دکتر امشب کدام بازیکن زنده را نجات دهد.",
        accentColor = MafiaNarratorPalette.EmeraldAccent
    ) {
        NarratorStatPill(
            icon = Icons.Filled.LocalHospital,
            label = "خودنجاتی باقی‌مانده: ${PersianDigits.format(remainingSelfSaves)} از ${PersianDigits.format(state.config.maxDoctorSelfSaves)}",
            containerColor = if (state.canDoctorSelfSaveNow) {
                MafiaNarratorPalette.EmeraldContainer
            } else {
                MafiaNarratorPalette.CrimsonContainer
            },
            contentColor = if (state.canDoctorSelfSaveNow) {
                MafiaNarratorPalette.EmeraldOnContainer
            } else {
                MafiaNarratorPalette.CrimsonOnContainer
            }
        )

        state.players.forEach { seat ->
            val isSelf = seat.playerId == doctorSeat?.playerId
            val allowed = seat.isAlive && (!isSelf || state.canDoctorSelfSaveNow)
            val subtitle = when {
                isSelf && !state.canDoctorSelfSaveNow -> "سقف خودنجاتی مصرف شده"
                isSelf -> "دکتر (خودنجاتی)"
                else -> null
            }
            MafiaNarratorTargetCard(
                seat = seat,
                selected = selectedTargetId == seat.playerId,
                enabled = allowed,
                subtitleFa = subtitle,
                accentColor = MafiaNarratorPalette.EmeraldAccent,
                onClick = { selectedTargetId = seat.playerId },
                modifier = Modifier.testTag("narrator_target_${seat.playerId}")
            )
        }

        Button(
            onClick = { onConfirm(selectedTargetId) },
            enabled = selectedTargetId != null,
            colors = ButtonDefaults.buttonColors(
                containerColor = MafiaNarratorPalette.EmeraldAccent,
                contentColor = Color(0xFF042F2E)
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("narrator_night_confirm_button")
        ) {
            Text(
                text = "تأیید انتخاب دکتر",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun NightDetectiveCard(
    state: MafiaNarratorState,
    onQuery: (String?) -> Unit,
    onContinue: () -> Unit
) {
    val detectiveSeat = state.alivePlayerWithRole(NarratorRole.DETECTIVE)
    val queryResultPositive = state.nightDraft.detectiveQueryPositive
    val queriedSeat = state.nightDraft.detectiveQueryTargetId?.let(state::playerById)
    var selectedTargetId by remember(state.roundNumber, state.phase) { mutableStateOf<String?>(null) }

    NarratorPhasePanel(
        icon = Icons.Filled.Search,
        title = "نوبت کارآگاه",
        subtitle = if (queryResultPositive == null) {
            "بازیکنی را که کارآگاه استعلام گرفته انتخاب کنید."
        } else {
            "نتیجه را به کارآگاه نشان دهید (پدرخوانده منفی برمی‌گردد)."
        },
        accentColor = Color(0xFF38BDF8)
    ) {
        if (queryResultPositive == null) {
            state.players
                .filter { it.playerId != detectiveSeat?.playerId }
                .forEach { seat ->
                    MafiaNarratorTargetCard(
                        seat = seat,
                        selected = selectedTargetId == seat.playerId,
                        enabled = true,
                        accentColor = Color(0xFF38BDF8),
                        onClick = { selectedTargetId = seat.playerId },
                        modifier = Modifier.testTag("narrator_target_${seat.playerId}")
                    )
                }

            Button(
                onClick = { onQuery(selectedTargetId) },
                enabled = selectedTargetId != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0284C7),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("narrator_night_confirm_button")
            ) {
                Text(
                    text = "استعلام کارآگاه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = { onQuery(null) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("narrator_detective_skip_button")
            ) {
                Text("عبور بدون استعلام", color = MafiaNarratorPalette.TextPrimary)
            }
        } else {
            val badgeContainer = if (queryResultPositive) {
                MafiaNarratorPalette.CrimsonContainer
            } else {
                MafiaNarratorPalette.EmeraldContainer
            }
            val badgeAccent = if (queryResultPositive) {
                MafiaNarratorPalette.CrimsonAccent
            } else {
                MafiaNarratorPalette.EmeraldAccent
            }
            val badgeTextColor = if (queryResultPositive) {
                MafiaNarratorPalette.CrimsonOnContainer
            } else {
                MafiaNarratorPalette.EmeraldOnContainer
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = badgeContainer,
                border = BorderStroke(2.dp, badgeAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("narrator_detective_result_badge")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (queriedSeat != null) {
                        Text(
                            text = "بازیکن استعلام‌شده: ${queriedSeat.displayName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = badgeTextColor.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = state.nightDraft.detectiveBadgeFa.orEmpty(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeTextColor,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0284C7),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("narrator_detective_continue_button")
            ) {
                Text(
                    text = "ادامه شب",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun NightSniperCard(
    state: MafiaNarratorState,
    onConfirmShot: (String?) -> Unit
) {
    val sniperSeat = state.alivePlayerWithRole(NarratorRole.SNIPER)
    var selectedTargetId by remember(state.roundNumber, state.phase) { mutableStateOf<String?>(null) }

    NarratorPhasePanel(
        icon = Icons.Filled.Lock,
        title = "نوبت تک‌تیرانداز",
        subtitle = "شلیک به مافیا او را حذف می‌کند؛ خطا به شهروند باعث حذف تک‌تیرانداز می‌شود.",
        accentColor = MafiaNarratorPalette.AmberAccent
    ) {
        NarratorStatPill(
            icon = Icons.Filled.Lock,
            label = "تیر باقی‌مانده: ${PersianDigits.format(state.sniperShotsRemaining)} از ${PersianDigits.format(state.config.maxSniperShots)}",
            containerColor = MafiaNarratorPalette.AmberContainer,
            contentColor = MafiaNarratorPalette.AmberOnContainer
        )

        state.players
            .filter { it.playerId != sniperSeat?.playerId }
            .forEach { seat ->
                MafiaNarratorTargetCard(
                    seat = seat,
                    selected = selectedTargetId == seat.playerId,
                    enabled = true,
                    accentColor = MafiaNarratorPalette.AmberAccent,
                    onClick = { selectedTargetId = seat.playerId },
                    modifier = Modifier.testTag("narrator_target_${seat.playerId}")
                )
            }

        Button(
            onClick = { onConfirmShot(selectedTargetId) },
            enabled = selectedTargetId != null,
            colors = ButtonDefaults.buttonColors(
                containerColor = MafiaNarratorPalette.AmberAccent,
                contentColor = Color(0xFF1F1600)
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("narrator_night_confirm_button")
        ) {
            Text(
                text = "ثبت شلیک",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedButton(
            onClick = { onConfirmShot(null) },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MafiaNarratorPalette.SlateOutline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("narrator_sniper_skip_button")
        ) {
            Text(
                text = "عدم شلیک (حفظ تیر)",
                color = MafiaNarratorPalette.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun MorningReportCard(
    state: MafiaNarratorState,
    onProceed: () -> Unit
) {
    val report = state.lastMorningReport
    val hasWinner = remember(state.players) { MafiaNarratorEngine.checkWinner(state.players) != null }
    var showPrivateNotes by remember(state.roundNumber, state.phase) { mutableStateOf(false) }

    NarratorPhasePanel(
        icon = Icons.Filled.WbSunny,
        title = "گزارش صبح — دور ${PersianDigits.format(state.roundNumber)}",
        subtitle = "متن زیر برای خواندن در جمع آماده است.",
        accentColor = MafiaNarratorPalette.AmberAccent
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MafiaNarratorPalette.ObsidianElevated,
            border = BorderStroke(1.5.dp, MafiaNarratorPalette.AmberAccent.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("narrator_public_morning_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "اعلام عمومی",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MafiaNarratorPalette.AmberAccent
                )
                Text(
                    text = report?.publicMorningSummaryFa ?: "گزارشی ثبت نشده است.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MafiaNarratorPalette.TextPrimary
                )
                if (state.config.revealEliminatedRoleOnExit && report != null && report.eliminatedPlayerIds.isNotEmpty()) {
                    HorizontalDivider(color = MafiaNarratorPalette.SlateOutline)
                    report.eliminatedPlayerIds.mapNotNull(state::playerById).forEach { seat ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "نقش ${seat.displayName}:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MafiaNarratorPalette.TextMuted
                            )
                            MafiaNarratorRoleChip(role = seat.role)
                        }
                    }
                }
            }
        }

        // یادداشت محرمانه راوی به‌صورت پیش‌فرض کاملاً بسته است و تا لمس دکمه در درخت Compose رندر نمی‌شود.
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MafiaNarratorPalette.ObsidianElevated.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MafiaNarratorPalette.SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    onClick = { showPrivateNotes = !showPrivateNotes },
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("narrator_private_notes_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "یادداشت محرمانه راوی",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MafiaNarratorPalette.TextPrimary
                        )
                        Icon(
                            imageVector = if (showPrivateNotes) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MafiaNarratorPalette.TextMuted
                        )
                    }
                }

                if (showPrivateNotes && report != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HorizontalDivider(color = MafiaNarratorPalette.SlateOutline)
                        report.narratorPrivateNotesFa.forEach { note ->
                            Text(
                                text = "• $note",
                                style = MaterialTheme.typography.bodySmall,
                                color = MafiaNarratorPalette.TextMuted
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onProceed,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (hasWinner) MafiaNarratorPalette.EmeraldAccent else MafiaNarratorPalette.AmberAccent,
                contentColor = Color(0xFF0F172A)
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("narrator_proceed_morning_button")
        ) {
            Text(
                text = if (hasWinner) "مشاهده نتیجه نهایی بازی" else "شروع بحث روز",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DayDiscussionCard(
    state: MafiaNarratorState,
    timerRemainingSec: Int,
    isTimerRunning: Boolean,
    onToggleTimer: () -> Unit,
    onStartDefensePreset: () -> Unit,
    onResetTimer: () -> Unit,
    onStartVoting: () -> Unit
) {
    val isLowTime = timerRemainingSec in 1..15
    val timerColor = when {
        timerRemainingSec == 0 -> MafiaNarratorPalette.CrimsonAccent
        isLowTime -> MafiaNarratorPalette.AmberAccent
        else -> MafiaNarratorPalette.TextPrimary
    }

    NarratorPhasePanel(
        icon = Icons.Filled.Timer,
        title = "گفتگوی روز",
        subtitle = "زمان‌سنج گفتگو یا دفاعیه را برای مدیریت جمع کنترل کنید.",
        accentColor = Color(0xFF60A5FA)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MafiaNarratorPalette.ObsidianElevated,
            border = BorderStroke(1.5.dp, timerColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatNarratorTimerFa(timerRemainingSec),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = timerColor,
                    modifier = Modifier.testTag("narrator_discussion_timer_text")
                )
                Text(
                    text = if (isTimerRunning) "در حال شمارش" else "متوقف",
                    style = MaterialTheme.typography.labelMedium,
                    color = MafiaNarratorPalette.TextMuted
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onToggleTimer,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2563EB),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("narrator_timer_toggle_button")
            ) {
                Icon(
                    imageVector = if (isTimerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isTimerRunning) "توقف" else "شروع", maxLines = 1)
            }
            OutlinedButton(
                onClick = onResetTimer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MafiaNarratorPalette.SlateOutline),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("narrator_timer_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "بازنشانی زمان‌سنج",
                    tint = MafiaNarratorPalette.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        OutlinedButton(
            onClick = onStartDefensePreset,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MafiaNarratorPalette.AmberAccent.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("narrator_defense_preset_button")
        ) {
            Text(
                text = "تایمر دفاعیه (${PersianDigits.format(state.config.defenseSec)} ثانیه)",
                color = MafiaNarratorPalette.AmberAccent,
                fontWeight = FontWeight.SemiBold
            )
        }

        Button(
            onClick = onStartVoting,
            colors = ButtonDefaults.buttonColors(
                containerColor = MafiaNarratorPalette.CrimsonAccent,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("narrator_start_voting_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Gavel,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "ورود به رأی‌گیری روز",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DayVotingCard(
    state: MafiaNarratorState,
    onAdjustVote: (String, Int) -> Unit,
    onConfirmElimination: (String?) -> Unit
) {
    var selectedEliminationId by remember(state.roundNumber, state.phase) { mutableStateOf<String?>(null) }
    val aliveSeats = state.alivePlayers
    val maxVotes = aliveSeats.maxOfOrNull { state.dayVoteCounts[it.playerId] ?: 0 } ?: 0

    NarratorPhasePanel(
        icon = Icons.Filled.Gavel,
        title = "رأی‌گیری روز",
        subtitle = "رأی‌های جمع را بشمارید و بازیکن خروجی (یا بدون خروج) را ثبت کنید.",
        accentColor = MafiaNarratorPalette.CrimsonAccent
    ) {
        aliveSeats.forEach { seat ->
            val votes = state.dayVoteCounts[seat.playerId] ?: 0
            val isTop = maxVotes > 0 && votes == maxVotes
            val isSelected = selectedEliminationId == seat.playerId
            val borderColor = when {
                isSelected -> MafiaNarratorPalette.CrimsonAccent
                isTop -> MafiaNarratorPalette.AmberAccent
                else -> MafiaNarratorPalette.SlateOutline
            }
            val bgColor = when {
                isSelected -> MafiaNarratorPalette.CrimsonContainer.copy(alpha = 0.7f)
                isTop -> MafiaNarratorPalette.AmberContainer.copy(alpha = 0.45f)
                else -> MafiaNarratorPalette.ObsidianElevated
            }

            Surface(
                onClick = { selectedEliminationId = seat.playerId },
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = BorderStroke(if (isSelected || isTop) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("narrator_vote_row_${seat.playerId}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = seat.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected || isTop) FontWeight.Bold else FontWeight.Medium,
                            color = MafiaNarratorPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isTop) {
                            Text(
                                text = "بیشترین رأی",
                                style = MaterialTheme.typography.labelSmall,
                                color = MafiaNarratorPalette.AmberAccent
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { onAdjustVote(seat.playerId, -1) },
                            enabled = votes > 0,
                            modifier = Modifier.testTag("narrator_vote_minus_${seat.playerId}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "کاهش رأی ${seat.displayName}",
                                tint = if (votes > 0) MafiaNarratorPalette.TextPrimary else MafiaNarratorPalette.TextMuted
                            )
                        }
                        Text(
                            text = PersianDigits.format(votes),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MafiaNarratorPalette.TextPrimary,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .testTag("narrator_vote_count_${seat.playerId}")
                        )
                        IconButton(
                            onClick = { onAdjustVote(seat.playerId, 1) },
                            modifier = Modifier.testTag("narrator_vote_plus_${seat.playerId}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "افزایش رأی ${seat.displayName}",
                                tint = MafiaNarratorPalette.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = { onConfirmElimination(selectedEliminationId) },
            enabled = selectedEliminationId != null,
            colors = ButtonDefaults.buttonColors(
                containerColor = MafiaNarratorPalette.CrimsonAccent,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("narrator_confirm_elimination_button")
        ) {
            Text(
                text = "حذف بازیکن انتخاب‌شده",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedButton(
            onClick = { onConfirmElimination(null) },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MafiaNarratorPalette.SlateOutline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("narrator_skip_elimination_button")
        ) {
            Text(
                text = "بدون خروج امروز (شروع شب بعد)",
                color = MafiaNarratorPalette.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MatchFinishedCard(
    state: MafiaNarratorState,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    val winner = state.winnerFaction ?: NarratorFaction.CITIZEN
    val winnerAccent = factionAccentColor(winner)
    var showLogs by remember(state.rngSeed) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("narrator_finished_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = factionContainerColor(winner),
            border = BorderStroke(2.dp, winnerAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = winnerAccent.copy(alpha = 0.22f),
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = winnerAccent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Text(
                    text = "برنده: ${winner.titleFa}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = factionOnContainerColor(winner),
                    textAlign = TextAlign.Center
                )
                if (!state.winReasonFa.isNullOrBlank()) {
                    Text(
                        text = state.winReasonFa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = factionOnContainerColor(winner).copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MafiaNarratorPalette.ObsidianSurface.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, MafiaNarratorPalette.SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "افشای کامل نقش‌ها",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MafiaNarratorPalette.TextPrimary
                )
                state.players.forEach { seat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MafiaNarratorPalette.ObsidianElevated, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = seat.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (seat.isAlive) {
                                    MafiaNarratorPalette.TextPrimary
                                } else {
                                    MafiaNarratorPalette.TextMuted
                                },
                                textDecoration = if (seat.isAlive) null else TextDecoration.LineThrough,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (seat.isAlive) {
                                    "زنده تا پایان"
                                } else {
                                    val reason = seat.eliminationReason?.titleFa ?: "حذف شده"
                                    val rd = seat.eliminatedOnRound?.let { " • دور ${PersianDigits.format(it)}" }.orEmpty()
                                    "$reason$rd"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MafiaNarratorPalette.TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        MafiaNarratorRoleChip(role = seat.role)
                    }
                }
            }
        }

        if (state.roundLogs.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MafiaNarratorPalette.ObsidianSurface.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, MafiaNarratorPalette.SlateOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { showLogs = !showLogs },
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("narrator_round_logs_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "تاریخچه کامل دورها (${PersianDigits.format(state.roundLogs.size)})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MafiaNarratorPalette.TextPrimary
                            )
                            Icon(
                                imageVector = if (showLogs) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = MafiaNarratorPalette.TextMuted
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showLogs,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            state.roundLogs.forEach { log ->
                                HorizontalDivider(color = MafiaNarratorPalette.SlateOutline)
                                Text(
                                    text = "دور ${PersianDigits.format(log.roundNumber)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MafiaNarratorPalette.AmberAccent
                                )
                                Text(
                                    text = "صبح: ${log.publicMorningSummaryFa}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MafiaNarratorPalette.TextPrimary
                                )
                                log.narratorPrivateNotesFa.forEach { note ->
                                    Text(
                                        text = "  • $note",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MafiaNarratorPalette.TextMuted
                                    )
                                }
                                if (log.dayEliminationSummaryFa.isNotBlank()) {
                                    Text(
                                        text = "روز: ${log.dayEliminationSummaryFa}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MafiaNarratorPalette.TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onExit,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MafiaNarratorPalette.SlateOutline),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("narrator_exit_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    tint = MafiaNarratorPalette.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("خروج", color = MafiaNarratorPalette.TextPrimary, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onRematch,
                colors = ButtonDefaults.buttonColors(
                    containerColor = winnerAccent,
                    contentColor = Color(0xFF0F172A)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("narrator_rematch_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("بازی مجدد", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NarratorPhasePanel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MafiaNarratorPalette.ObsidianSurface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.18f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MafiaNarratorPalette.TextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MafiaNarratorPalette.TextMuted
                    )
                }
            }

            content()
        }
    }
}
