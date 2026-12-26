package com.example.ui.pantomime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeConstants
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.pantomime.PantomimePhase
import com.example.game.pantomime.PantomimeState
import com.example.game.pantomime.PantomimeTeam
import com.example.game.pantomime.PantomimeTurnOutcome
import com.example.governance.PlayerId
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground

/**
 * صفحه جامع ۶ مرحله‌ای بازی «پانتومیم» با طراحی صحنه تئاتر، ضد-افشای واژه (Pass-and-Play و LAN)،
 * و سازگاری کامل با گوشی‌های ۳۶۰×۶۴۰ و جهت RTL.
 */
@Composable
fun PantomimeGameplayScreen(
    state: PantomimeState,
    localPlayerId: PlayerId,
    isSharedDevice: Boolean,
    logicalNowMs: Long,
    onAssignTeam: (PlayerId, String) -> Unit = { _, _ -> },
    onChangeTeamCount: (Int) -> Unit = {},
    onStartMatch: () -> Unit = {},
    onSelectCategoryAndDifficulty: (PantomimeCategory, PantomimeDifficulty) -> Unit = { _, _ -> },
    onSwapWord: () -> Unit = {},
    onStartActingTimer: () -> Unit = {},
    onMarkGuessed: () -> Unit = {},
    onRecordFoul: () -> Unit = {},
    onSkipTurn: () -> Unit = {},
    onNextTurn: () -> Unit = {},
    onRematch: () -> Unit = {},
    onExit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isLocalActor = isSharedDevice || (state.activeActorPlayerId != null && state.activeActorPlayerId == localPlayerId)
    val actorName = state.activeActorPlayerId?.let { state.seats[it]?.displayName } ?: "اجراکننده"
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val isFinished = state.phase == PantomimePhase.MATCH_FINISHED
    LaunchedEffect(isFinished) {
        if (isFinished) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

    GameTableBackground(
        theme = GameSurfaceTheme.PARTY_STAGE,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.phase != PantomimePhase.TEAM_SETUP && state.phase != PantomimePhase.MATCH_FINISHED) {
                PantomimeScoreboardBar(
                    teams = state.teams,
                    activeTeamIndex = state.activeTeamIndex,
                    roundNumber = state.roundNumber,
                    totalRounds = state.config.roundsPerTeam
                )
            }

            when (state.phase) {
                PantomimePhase.TEAM_SETUP -> PantomimeTeamSetupSection(
                    state = state,
                    onAssignTeam = onAssignTeam,
                    onChangeTeamCount = onChangeTeamCount,
                    onStartMatch = onStartMatch
                )

                PantomimePhase.PICK_CATEGORY_AND_DIFFICULTY -> PantomimePickSection(
                    state = state,
                    actorName = actorName,
                    isLocalActor = isLocalActor,
                    onSelectCategoryAndDifficulty = onSelectCategoryAndDifficulty
                )

                PantomimePhase.ACTOR_PREVIEW -> PantomimeActorPreviewSection(
                    state = state,
                    actorName = actorName,
                    isLocalActor = isLocalActor,
                    onSwapWord = onSwapWord,
                    onStartActingTimer = onStartActingTimer
                )

                PantomimePhase.ACTING_LIVE -> PantomimeActingLiveSection(
                    state = state,
                    actorName = actorName,
                    isSharedDevice = isSharedDevice,
                    isLocalActor = isLocalActor,
                    logicalNowMs = logicalNowMs,
                    onMarkGuessed = onMarkGuessed,
                    onRecordFoul = onRecordFoul,
                    onSkipTurn = onSkipTurn
                )

                PantomimePhase.TURN_SUMMARY -> PantomimeTurnSummarySection(
                    state = state,
                    onNextTurn = onNextTurn
                )

                PantomimePhase.MATCH_FINISHED -> PantomimeFinishedSection(
                    state = state,
                    onRematch = onRematch,
                    onExit = onExit
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
        ConfettiCannonOverlay(
            active = isFinished && animationsEnabled,
            modifier = Modifier.zIndex(20f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PantomimeTeamSetupSection(
    state: PantomimeState,
    onAssignTeam: (PlayerId, String) -> Unit,
    onChangeTeamCount: (Int) -> Unit,
    onStartMatch: () -> Unit
) {
    val activePlayersCount = state.seats.values.count { it.isActive }
    val allTeamsHaveTwo = state.teams.size >= PantomimeConstants.MIN_TEAMS &&
        state.teams.all { team -> team.memberPlayerIds.count { state.seats[it]?.isActive == true } >= 2 }

    TheaterSpotlightCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "چیدمان تیم‌های پانتومیم",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = PantomimePalette.IvoryText
            )
            Text(
                text = "هر تیم باید حداقل ۲ بازیکن داشته باشد. روی نام هر بازیکن بزنید تا به تیم بعدی منتقل شود.",
                style = MaterialTheme.typography.bodyMedium,
                color = PantomimePalette.IvoryMuted
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "تعداد تیم:",
                    style = MaterialTheme.typography.labelLarge,
                    color = PantomimePalette.StageGold
                )
                (PantomimeConstants.MIN_TEAMS..PantomimeConstants.MAX_TEAMS).forEach { count ->
                    val supported = activePlayersCount >= count * 2
                    FilterChip(
                        selected = state.teams.size == count,
                        onClick = { if (supported) onChangeTeamCount(count) },
                        enabled = supported,
                        label = {
                            Text(
                                text = "${PersianDigits.format(count)} تیم",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PantomimePalette.StageGold,
                            selectedLabelColor = PantomimePalette.VelvetDeep,
                            labelColor = PantomimePalette.IvoryText
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pantomime_team_count_$count")
                    )
                }
            }
        }
    }

    state.teams.forEachIndexed { idx, team ->
        val accent = PantomimePalette.teamColor(team.colorToken)
        val nextTeam = state.teams[(idx + 1) % state.teams.size]
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = PantomimePalette.VelvetCard,
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(accent, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = team.nameFa,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PantomimePalette.IvoryText
                        )
                    }
                    Text(
                        text = "${PersianDigits.format(team.memberPlayerIds.size)} نفر",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (team.memberPlayerIds.size >= 2) {
                            PantomimePalette.IvoryMuted
                        } else {
                            Color(0xFFFCA5A5)
                        }
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    team.memberPlayerIds.forEach { pid ->
                        val seat = state.seats[pid] ?: return@forEach
                        Surface(
                            onClick = { onAssignTeam(pid, nextTeam.teamId) },
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.50f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pantomime_player_chip_${pid.value}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = seat.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PantomimePalette.IvoryText
                                )
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = "انتقال به تیم دیگر",
                                    tint = PantomimePalette.IvoryMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Button(
        onClick = onStartMatch,
        enabled = allTeamsHaveTwo,
        colors = ButtonDefaults.buttonColors(
            containerColor = PantomimePalette.StageGold,
            contentColor = PantomimePalette.VelvetDeep
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("pantomime_start_match_button")
    ) {
        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "شروع مسابقه پانتومیم",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PantomimePickSection(
    state: PantomimeState,
    actorName: String,
    isLocalActor: Boolean,
    onSelectCategoryAndDifficulty: (PantomimeCategory, PantomimeDifficulty) -> Unit
) {
    val enabledCategories = remember(state.config.enabledCategories) {
        PantomimeCategory.entries.filter { it in state.config.enabledCategories }
    }
    var selectedCategory by remember(state.turnNumber) {
        mutableStateOf(state.selectedCategory ?: enabledCategories.firstOrNull() ?: PantomimeCategory.GENERAL_OBJECTS)
    }
    var selectedDifficulty by remember(state.turnNumber) {
        mutableStateOf(state.selectedDifficulty ?: PantomimeDifficulty.MEDIUM)
    }
    val activeTeam = state.activeTeam
    val teamAccent = PantomimePalette.teamColor(activeTeam?.colorToken ?: "gold")

    TheaterSpotlightCard(highlightColor = teamAccent) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "نوبت ${activeTeam?.nameFa ?: "تیم فعال"} • اجراکننده: $actorName",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = PantomimePalette.IvoryText
            )
            Text(
                text = if (isLocalActor) {
                    "دسته‌بندی و سطح سختی واژه این نوبت را انتخاب کنید."
                } else {
                    "منتظر بمانید تا $actorName دسته و سطح سختی را انتخاب کند..."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = PantomimePalette.IvoryMuted
            )
        }
    }

    if (isLocalActor) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = PantomimePalette.VelvetCard,
            border = BorderStroke(1.dp, PantomimePalette.VelvetBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "۱. انتخاب دسته‌بندی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PantomimePalette.StageGold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    enabledCategories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = cat.labelFa,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PantomimePalette.StageGold,
                                selectedLabelColor = PantomimePalette.VelvetDeep,
                                labelColor = PantomimePalette.IvoryText
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pantomime_category_${cat.wireCode}")
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = PantomimePalette.VelvetCard,
            border = BorderStroke(1.dp, PantomimePalette.VelvetBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "۲. انتخاب سختی و امتیاز",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PantomimePalette.StageGold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PantomimeDifficulty.entries.forEach { diff ->
                        val isSelected = selectedDifficulty == diff
                        val accent = PantomimePalette.difficultyColor(diff)
                        val durationSec = state.config.durationSecFor(diff)
                        Surface(
                            onClick = { selectedDifficulty = diff },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) accent.copy(alpha = 0.28f) else PantomimePalette.VelvetDeep.copy(alpha = 0.75f),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) accent else Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 82.dp)
                                .testTag("pantomime_difficulty_${diff.wireCode}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = diff.labelFa,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Black,
                                    color = PantomimePalette.IvoryText
                                )
                                Text(
                                    text = "${PersianDigits.format(diff.points)}+ امتیاز",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Text(
                                    text = "${PersianDigits.format(durationSec)} ثانیه",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PantomimePalette.IvoryMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { onSelectCategoryAndDifficulty(selectedCategory, selectedDifficulty) },
            colors = ButtonDefaults.buttonColors(
                containerColor = PantomimePalette.StageGold,
                contentColor = PantomimePalette.VelvetDeep
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("pantomime_confirm_pick_button")
        ) {
            Text(
                text = "دریافت واژه مخفی",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun PantomimeActorPreviewSection(
    state: PantomimeState,
    actorName: String,
    isLocalActor: Boolean,
    onSwapWord: () -> Unit,
    onStartActingTimer: () -> Unit
) {
    val activeTeam = state.activeTeam
    val teamAccent = PantomimePalette.teamColor(activeTeam?.colorToken ?: "gold")
    val word = state.currentWord
    val difficulty = state.selectedDifficulty ?: word?.difficulty ?: PantomimeDifficulty.MEDIUM
    val category = state.selectedCategory ?: word?.category

    if (!isLocalActor) {
        // Anti-leak: non-actors NEVER render currentWord.textFa or hintTagFa anywhere!
        TheaterSpotlightCard(highlightColor = teamAccent) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "واژه مخفی است",
                    tint = PantomimePalette.StageGold,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "$actorName در حال آماده شدن است",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = PantomimePalette.IvoryText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "واژه فقط برای اجراکننده نمایش داده می‌شود. پس از شروع تایمر آماده حدس‌زدن باشید!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PantomimePalette.IvoryMuted,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (category != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = category.labelFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = PantomimePalette.IvoryText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    PantomimeDifficultyBadge(difficulty = difficulty)
                }
            }
        }
        return
    }

    val canSwap = state.config.allowOneWordSwap && !state.usedSwapThisTurn
    TheaterSpotlightCard(highlightColor = PantomimePalette.StageGold) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "فقط برای شما — $actorName",
                style = MaterialTheme.typography.labelLarge,
                color = PantomimePalette.StageGold,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (category != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = category.labelFa,
                            style = MaterialTheme.typography.labelMedium,
                            color = PantomimePalette.IvoryText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                PantomimeDifficultyBadge(difficulty = difficulty)
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFFFF8E8),
                border = BorderStroke(2.dp, PantomimePalette.StageGoldDeep)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = word?.textFa.orEmpty(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = PantomimePalette.VelvetDeep,
                        textAlign = TextAlign.Center
                    )
                    if (!word?.hintTagFa.isNullOrBlank()) {
                        Text(
                            text = "راهنمای اجرا: ${word.hintTagFa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF6B3E16),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Text(
                text = "زمان اجرا: ${PersianDigits.format(state.turnDurationSec)} ثانیه • سقف خطا: ${PersianDigits.format(state.config.maxFoulsPerTurn)}",
                style = MaterialTheme.typography.labelLarge,
                color = PantomimePalette.IvoryMuted
            )
        }
    }

    if (canSwap) {
        OutlinedButton(
            onClick = onSwapWord,
            border = BorderStroke(1.2.dp, PantomimePalette.StageGold),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("pantomime_swap_word_button")
        ) {
            Icon(
                imageVector = Icons.Filled.SwapHoriz,
                contentDescription = null,
                tint = PantomimePalette.StageGold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "تعویض واژه (۱ فرصت)",
                color = PantomimePalette.StageGold,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Button(
        onClick = onStartActingTimer,
        colors = ButtonDefaults.buttonColors(
            containerColor = PantomimePalette.SuccessEmerald,
            contentColor = Color(0xFF062511)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("pantomime_start_timer_button")
    ) {
        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "شروع تایمر اجرا",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun PantomimeActingLiveSection(
    state: PantomimeState,
    actorName: String,
    isSharedDevice: Boolean,
    isLocalActor: Boolean,
    logicalNowMs: Long,
    onMarkGuessed: () -> Unit,
    onRecordFoul: () -> Unit,
    onSkipTurn: () -> Unit
) {
    // On Pass-and-Play (shared device), conceal the word by default behind an explicit peek toggle.
    var isWordRevealedForActor by remember(state.turnNumber) { mutableStateOf(false) }
    val remainingSec = state.remainingTurnSeconds(logicalNowMs) ?: 0
    val word = state.currentWord
    val difficulty = state.selectedDifficulty ?: word?.difficulty ?: PantomimeDifficulty.MEDIUM
    val activeTeam = state.activeTeam
    val teamAccent = PantomimePalette.teamColor(activeTeam?.colorToken ?: "gold")
    val showWordText = if (isSharedDevice) isWordRevealedForActor else isLocalActor

    TheaterSpotlightCard(highlightColor = teamAccent) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "اجرای $actorName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PantomimePalette.IvoryText
                )
                PantomimeDifficultyBadge(difficulty = difficulty)
            }

            PantomimeCountdownRing(
                remainingSec = remainingSec,
                totalSec = state.turnDurationSec
            )

            PantomimeFoulPipsRow(
                foulsCount = state.foulsThisTurn,
                maxFouls = state.config.maxFoulsPerTurn
            )

            if (isSharedDevice) {
                val animationsEnabled = LocalTabletopAnimationsEnabled.current
                val flipMs = if (GamePacingConfig.instantForTests || !animationsEnabled) 0 else 520
                Card3DFlip(
                    isFaceUp = isWordRevealedForActor,
                    flipDurationMs = flipMs,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pantomime_peek_word_button"),
                    backContent = {
                        Surface(
                            onClick = { isWordRevealedForActor = true },
                            shape = RoundedCornerShape(18.dp),
                            color = PantomimePalette.VelvetDeep.copy(alpha = 0.90f),
                            border = BorderStroke(1.5.dp, PantomimePalette.StageGold.copy(alpha = 0.78f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = "نمایش موقت واژه",
                                    tint = PantomimePalette.StageGold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "واژه پنهان است — برای یادآوری بزنید",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Black,
                                    color = PantomimePalette.StageGold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    },
                    frontContent = {
                        Surface(
                            onClick = { isWordRevealedForActor = false },
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFFFFF8E8),
                            border = BorderStroke(2.dp, PantomimePalette.StageGoldDeep),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VisibilityOff,
                                    contentDescription = "پنهان‌کردن واژه",
                                    tint = PantomimePalette.VelvetDeep
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = word?.textFa.orEmpty(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    color = PantomimePalette.VelvetDeep,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                )
            } else if (isLocalActor) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFF8E8),
                    border = BorderStroke(1.5.dp, PantomimePalette.StageGoldDeep)
                ) {
                    Text(
                        text = word?.textFa.orEmpty(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = PantomimePalette.VelvetDeep,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            } else {
                // LAN non-actor anti-leak: never emit word text
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = PantomimePalette.VelvetDeep.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = "دسته: ${state.selectedCategory?.labelFa.orEmpty()} — سریع حدس بزنید!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PantomimePalette.IvoryMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }

    BeveledGameButton(
        text = "حدس درست! (${PersianDigits.format(difficulty.points)}+ امتیاز)",
        onClick = {
            GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
            onMarkGuessed()
        },
        icon = Icons.Filled.CheckCircle,
        topColor = Color(0xFF10B981),
        bottomLipColor = Color(0xFF047857),
        contentColor = Color.White,
        cornerRadius = 18.dp,
        lipDepth = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pantomime_guessed_button")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BeveledGameButton(
            text = "خطا!",
            onClick = {
                GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                onRecordFoul()
            },
            icon = Icons.Filled.Warning,
            topColor = Color(0xFFEF4444),
            bottomLipColor = Color(0xFF991B1B),
            contentColor = Color.White,
            cornerRadius = 16.dp,
            lipDepth = 5.dp,
            modifier = Modifier
                .weight(1f)
                .testTag("pantomime_foul_button")
        )
        BeveledGameButton(
            text = "پاس",
            onClick = {
                GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                onSkipTurn()
            },
            icon = Icons.Filled.SkipNext,
            topColor = Color(0xFF6366F1),
            bottomLipColor = Color(0xFF3730A3),
            contentColor = Color.White,
            cornerRadius = 16.dp,
            lipDepth = 5.dp,
            modifier = Modifier
                .weight(1f)
                .testTag("pantomime_skip_button")
        )
    }
}

@Composable
private fun PantomimeTurnSummarySection(
    state: PantomimeState,
    onNextTurn: () -> Unit
) {
    val record = state.lastTurnRecord
    val outcomeColor = when (record?.outcome) {
        PantomimeTurnOutcome.GUESSED_CORRECT -> PantomimePalette.SuccessEmerald
        PantomimeTurnOutcome.FAILED_FOULS,
        PantomimeTurnOutcome.TIME_EXPIRED -> PantomimePalette.DangerCrimson
        else -> PantomimePalette.WarningAmber
    }
    val actorName = record?.actorPlayerId?.let { state.seats[it]?.displayName } ?: "اجراکننده"
    val teamName = state.teams.firstOrNull { it.teamId == record?.teamId }?.nameFa ?: "تیم"

    Box(modifier = Modifier.fillMaxWidth()) {
    TheaterSpotlightCard(highlightColor = outcomeColor) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = record?.outcome?.labelFa ?: "پایان نوبت",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = outcomeColor
            )
            Text(
                text = "$teamName • $actorName",
                style = MaterialTheme.typography.titleMedium,
                color = PantomimePalette.IvoryText
            )
            if (record != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFF8E8),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = record.word.textFa,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = PantomimePalette.VelvetDeep,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${record.word.category.labelFa} • ${record.word.difficulty.labelFa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF6B3E16)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryStatPill(
                        label = "امتیاز نوبت",
                        value = if (record.pointsAwarded > 0) "+${PersianDigits.format(record.pointsAwarded)}" else PersianDigits.format(record.pointsAwarded),
                        accent = outcomeColor
                    )
                    SummaryStatPill(
                        label = "خطاها",
                        value = PersianDigits.format(record.foulsCount),
                        accent = if (record.foulsCount > 0) PantomimePalette.DangerCrimson else PantomimePalette.IvoryMuted
                    )
                    SummaryStatPill(
                        label = "زمان مانده",
                        value = "${PersianDigits.format(record.remainingSeconds)}ث",
                        accent = PantomimePalette.StageGold
                    )
                }
            }
        }
        }
        val animEnabled = LocalTabletopAnimationsEnabled.current
        if (record != null && record.pointsAwarded != 0 && animEnabled && !GamePacingConfig.instantForTests) {
            FloatingDeltaPopup(
                text = if (record.pointsAwarded > 0) {
                    "+${PersianDigits.format(record.pointsAwarded)} امتیاز!"
                } else {
                    "${PersianDigits.format(record.pointsAwarded)} امتیاز"
                },
                trigger = "pm_pts_${state.turnNumber}_${record.pointsAwarded}",
                positive = record.pointsAwarded > 0,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(10f)
            )
        }
    }

    Button(
        onClick = onNextTurn,
        colors = ButtonDefaults.buttonColors(
            containerColor = PantomimePalette.StageGold,
            contentColor = PantomimePalette.VelvetDeep
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("pantomime_next_turn_button")
    ) {
        Icon(imageVector = Icons.Filled.SkipNext, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        val isLastTurn = state.completedTurnsCount >= state.totalPlannedTurns
        Text(
            text = if (isLastTurn) "مشاهده نتایج نهایی" else "نوبت بعدی",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun PantomimeFinishedSection(
    state: PantomimeState,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    val winnerNames = state.teamStandings
        .filter { it.teamId in state.winningTeamIds }
        .joinToString(" و ") { it.nameFa }
    val mvpNames = state.mvpPlayerIds
        .mapNotNull { state.seats[it]?.displayName }
        .joinToString("، ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pantomime_finished_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TheaterSpotlightCard(highlightColor = PantomimePalette.StageGold) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "جام قهرمانی",
                    tint = PantomimePalette.StageGold,
                    modifier = Modifier.size(52.dp)
                )
                Text(
                    text = if (state.isTie) "تساوی هیجان‌انگیز!" else "برنده: $winnerNames",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = PantomimePalette.StageGold,
                    textAlign = TextAlign.Center
                )
                if (mvpNames.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = PantomimePalette.StageGold.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, PantomimePalette.StageGold.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "بهترین اجراکننده (MVP): $mvpNames",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PantomimePalette.IvoryText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Team standings podium
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = PantomimePalette.VelvetCard,
            border = BorderStroke(1.dp, PantomimePalette.VelvetBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "رده‌بندی نهایی تیم‌ها",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PantomimePalette.StageGold
                )
                state.teamStandings.forEach { standing ->
                    val teamColor = PantomimePalette.teamColor(
                        state.teams.firstOrNull { it.teamId == standing.teamId }?.colorToken ?: "gold"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(teamColor.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "#${PersianDigits.format(standing.rank)}  ${standing.nameFa}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PantomimePalette.IvoryText
                        )
                        Text(
                            text = "${PersianDigits.format(standing.score)} امتیاز • ${PersianDigits.format(standing.correctGuesses)} درست",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PantomimePalette.StageGold
                        )
                    }
                }
            }
        }

        // Turn history log
        if (state.turnHistory.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = PantomimePalette.VelvetCard,
                border = BorderStroke(1.dp, PantomimePalette.VelvetBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "گزارش نوبت‌ها",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PantomimePalette.StageGold
                    )
                    state.turnHistory.forEachIndexed { idx, rec ->
                        if (idx > 0) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        }
                        val actor = state.seats[rec.actorPlayerId]?.displayName ?: "بازیکن"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.word.textFa,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PantomimePalette.IvoryText
                                )
                                Text(
                                    text = "$actor • ${rec.outcome.labelFa}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PantomimePalette.IvoryMuted
                                )
                            }
                            Text(
                                text = if (rec.pointsAwarded > 0) "+${PersianDigits.format(rec.pointsAwarded)}" else PersianDigits.format(rec.pointsAwarded),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = if (rec.pointsAwarded > 0) PantomimePalette.SuccessEmerald else PantomimePalette.IvoryMuted
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onRematch,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PantomimePalette.StageGold,
                    contentColor = PantomimePalette.VelvetDeep
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("pantomime_rematch_button")
            ) {
                Icon(imageVector = Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("بازی مجدد", fontWeight = FontWeight.Black)
            }
            OutlinedButton(
                onClick = onExit,
                border = BorderStroke(1.2.dp, PantomimePalette.IvoryMuted.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("pantomime_exit_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    tint = PantomimePalette.IvoryText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("خروج", color = PantomimePalette.IvoryText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SummaryStatPill(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PantomimePalette.IvoryMuted
        )
    }
}
