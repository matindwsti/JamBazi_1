package com.example.ui.esmfamil

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomState
import com.example.governance.VoteResolution
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.MatchVictoryHeader
import com.example.ui.components.SyncedCountdownPill
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground

private val ALLOWED_SCORE_OPTIONS = listOf(
    EsmFamilConstants.SCORE_INVALID,
    EsmFamilConstants.SCORE_DUPLICATE,
    EsmFamilConstants.SCORE_UNIQUE,
    EsmFamilConstants.SCORE_SOLO_UNIQUE
)

/**
 * صفحه بررسی و امتیازدهی `{0, 5, 10, 20}` (`REVIEW_AND_SCORING`).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EsmFamilReviewAndScoringScreen(
    snapshot: LiveSessionUiSnapshot,
    esmState: EsmFamilMatchState,
    onSetWordScore: (targetPlayerId: PlayerId, category: String, score: Int) -> Unit,
    onApproveScores: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val round = esmState.currentRound ?: return
    val categories = esmState.config.categories
    var selectedCategoryIndex by rememberSaveable(round.roundIndex) { mutableIntStateOf(0) }
    val safeCategoryIndex = selectedCategoryIndex.coerceIn(0, (categories.size - 1).coerceAtLeast(0))
    val activeCategory = categories.getOrElse(safeCategoryIndex) { "" }

    val room = snapshot.roomState
    val isHostMode = room.mode == RoomGovernanceMode.PLAYER_HOST
    val isLocalHumanHost = isHostMode && room.humanHostPlayerId == snapshot.localPlayerId
    val canEditScores = !isHostMode || isLocalHumanHost
    val hasLocalApproved = snapshot.localPlayerId in round.scoreApprovals
    val activeCount = esmState.activePlayerIds.size.coerceAtLeast(1)
    val requiredApprovals = (activeCount / 2) + 1
    var showMenu by remember { mutableStateOf(false) }

    val orderedPlayers = remember(esmState.participants) {
        esmState.participants.values.sortedWith(
            compareBy({ it.joinOrder }, { it.playerId.value })
        )
    }

    GameTableBackground(
        theme = GameSurfaceTheme.PAPER_NOTEBOOK,
        modifier = modifier
    ) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("esm_famil_review_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EsmFamilNotebookPalette.PaperTop.copy(alpha = 0.94f),
                    titleContentColor = EsmFamilNotebookPalette.InkPrimary,
                    actionIconContentColor = EsmFamilNotebookPalette.SealCrimson
                ),
                title = {
                    Column {
                        Text(
                            text = "داوری راند ${PersianDigits.format(round.roundIndex)} • حرف «${round.letter}»",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EsmFamilNotebookPalette.InkPrimary
                        )
                        Text(
                            text = if (isHostMode) {
                                if (isLocalHumanHost) "امتیازدهی توسط شما (میزبان)" else "منتظر تأیید میزبان اتاق"
                            } else {
                                "تأیید جمعی: ${PersianDigits.format(round.scoreApprovals.size)} از ${PersianDigits.format(requiredApprovals)} رأی لازم"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = EsmFamilNotebookPalette.InkSecondary,
                            modifier = Modifier.testTag("scoring_approval_status")
                        )
                    }
                },
                actions = {
                    LocalSessionChatAction.current?.invoke()
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("review_menu_button")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "گزینه‌های مسابقه")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("درخواست پایان زودهنگام بازی") },
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onProposeEarlyTermination()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("خروج امن از اتاق") },
                                onClick = {
                                    showMenu = false
                                    onRequestLeaveRoom()
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                color = EsmFamilNotebookPalette.PaperBottom.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, EsmFamilNotebookPalette.PaperEdge),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val canApprove = if (isHostMode) isLocalHumanHost else !hasLocalApproved
                    val label = when {
                        isHostMode && !isLocalHumanHost -> "منتظر نهایی‌سازی توسط میزبان..."
                        hasLocalApproved && !isHostMode -> "تأیید شما ثبت شد — منتظر اکثریت"
                        else -> "تأیید امتیازهای این راند"
                    }
                    BeveledGameButton(
                        text = label,
                        onClick = onApproveScores,
                        enabled = canApprove,
                        icon = Icons.Filled.CheckCircle,
                        topColor = Color(0xFF15803D),
                        bottomLipColor = Color(0xFF14532D),
                        contentColor = Color.White,
                        cornerRadius = 16.dp,
                        lipDepth = 5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .testTag("approve_scores_button")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("review_player_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "early_term_banner") {
                    EarlyTerminationVoteBanner(
                        roomState = snapshot.roomState,
                        localPlayerId = snapshot.localPlayerId,
                        nowMonotonicMs = snapshot.currentMonotonicMs,
                        onCastVote = onCastEarlyTerminationVote,
                        syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                        syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                    )
                }

                // تب‌های انتخاب ستون
                item(key = "category_tabs") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_category_tabs")
                    ) {
                        itemsIndexed(categories) { idx, cat ->
                            FilterChip(
                                selected = idx == safeCategoryIndex,
                                onClick = { selectedCategoryIndex = idx },
                                label = { Text(cat) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("review_category_tab_$idx")
                            )
                        }
                    }
                }

                // کارت پاسخ و چیپ‌های امتیاز {0, 5, 10, 20} برای هر بازیکن در ستون فعال
                items(
                    items = orderedPlayers,
                    key = { it.playerId.value }
                ) { player ->
                    val word = round.answersByPlayer[player.playerId]?.get(activeCategory).orEmpty().trim()
                    val suggested = round.suggestedScores[player.playerId]?.get(activeCategory) ?: 0
                    val assigned = round.assignedScores[player.playerId]?.get(activeCategory) ?: suggested

                    EsmFamilNotebookSheetSurface(
                        showSpiralBinding = false,
                        showMarginLine = true,
                        lineSpacingDp = 24.dp,
                        cornerRadius = 16.dp,
                        contentPaddingTop = 12.dp,
                        contentPaddingBottom = 12.dp,
                        contentPaddingStart = 24.dp,
                        contentPaddingEnd = 14.dp,
                        modifier = Modifier.testTag("review_word_card_${player.playerId.value}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = player.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EsmFamilNotebookPalette.SealCrimson
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val stampPop = remember(player.playerId.value, safeCategoryIndex) { Animatable(1f) }
                                    val animEnabled = LocalTabletopAnimationsEnabled.current
                                    LaunchedEffect(assigned, animEnabled) {
                                        if (animEnabled && !GamePacingConfig.instantForTests) {
                                            stampPop.snapTo(1.32f)
                                            stampPop.animateTo(
                                                targetValue = 1f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        } else {
                                            stampPop.snapTo(1f)
                                        }
                                    }
                                    EsmFamilScoreInkBadge(
                                        score = suggested,
                                        labelPrefix = "پیشنهاد خودکار:"
                                    )
                                    EsmFamilScoreInkBadge(
                                        score = assigned,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = stampPop.value
                                            scaleY = stampPop.value
                                            rotationZ = -6f
                                        }
                                    )
                                }
                            }

                            Text(
                                text = word.ifEmpty { "— (بدون پاسخ)" },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    textDirection = TextDirection.Rtl,
                                    fontWeight = if (word.isEmpty()) FontWeight.Normal else FontWeight.SemiBold
                                ),
                                color = if (word.isEmpty()) {
                                    EsmFamilNotebookPalette.InkPlaceholder
                                } else {
                                    EsmFamilNotebookPalette.InkPrimary
                                }
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ALLOWED_SCORE_OPTIONS.forEach { scoreOption ->
                                    val isSelected = assigned == scoreOption
                                    val inkColor = esmFamilScoreInkColor(scoreOption)
                                    val animEnabled = LocalTabletopAnimationsEnabled.current
                                    val stampBounce = remember(player.playerId.value, safeCategoryIndex, scoreOption) {
                                        Animatable(1f)
                                    }
                                    LaunchedEffect(isSelected, animEnabled) {
                                        if (isSelected && animEnabled) {
                                            stampBounce.snapTo(1.22f)
                                            stampBounce.animateTo(
                                                targetValue = 1f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        } else {
                                            stampBounce.snapTo(1f)
                                        }
                                    }
                                    val selectedScale by animateFloatAsState(
                                        targetValue = if (isSelected && animEnabled) 1.04f else 1f,
                                        label = "scoreStampScale"
                                    )
                                    FilterChip(
                                        selected = isSelected,
                                        enabled = canEditScores,
                                        onClick = {
                                            onSetWordScore(player.playerId, activeCategory, scoreOption)
                                        },
                                        label = {
                                            Text(
                                                text = PersianDigits.format(scoreOption),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = Color.Transparent,
                                            labelColor = EsmFamilNotebookPalette.InkSecondary,
                                            selectedContainerColor = inkColor,
                                            selectedLabelColor = Color.White,
                                            disabledContainerColor = Color.Transparent,
                                            disabledLabelColor = EsmFamilNotebookPalette.InkSecondary.copy(alpha = 0.6f),
                                            disabledSelectedContainerColor = inkColor.copy(alpha = 0.85f)
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = canEditScores,
                                            selected = isSelected,
                                            borderColor = EsmFamilNotebookPalette.PaperEdge,
                                            selectedBorderColor = inkColor,
                                            borderWidth = 1.dp,
                                            selectedBorderWidth = 1.5.dp
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .graphicsLayer {
                                                val s = selectedScale * stampBounce.value
                                                scaleX = s
                                                scaleY = s
                                            }
                                            .testTag("score_chip_${player.playerId.value}_${safeCategoryIndex}_$scoreOption")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
    }
}

/**
 * صفحه نتایج راند (`ROUND_RESULTS`) و جدول نهایی پایان مسابقه (`MATCH_FINISHED`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EsmFamilScoreboardScreen(
    snapshot: LiveSessionUiSnapshot,
    esmState: EsmFamilMatchState,
    onNextRound: () -> Unit,
    onReturnToLobby: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMatchFinished = esmState.phase == EsmFamilRoundPhase.MATCH_FINISHED
    val round = esmState.currentRound
    val latestCompleted = esmState.completedRounds.lastOrNull()
    val roundTotals = round?.roundTotals?.takeIf { it.isNotEmpty() }
        ?: latestCompleted?.roundTotals.orEmpty()
    val room = snapshot.roomState
    val isHostMode = room.mode == RoomGovernanceMode.PLAYER_HOST
    val isLocalHumanHost = isHostMode && room.humanHostPlayerId == snapshot.localPlayerId
    val canAdvance = !isHostMode || isLocalHumanHost

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    GameTableBackground(
        theme = if (isMatchFinished) GameSurfaceTheme.ROYAL_PARLOR else GameSurfaceTheme.PAPER_NOTEBOOK,
        modifier = modifier
    ) {
    ConfettiCannonOverlay(
        active = isMatchFinished && animationsEnabled && !GamePacingConfig.instantForTests,
        modifier = Modifier.zIndex(20f)
    )
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("esm_famil_scoreboard_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isMatchFinished) {
                        Color(0xD80E222A)
                    } else {
                        EsmFamilNotebookPalette.PaperTop.copy(alpha = 0.94f)
                    },
                    titleContentColor = if (isMatchFinished) Color(0xFFFFF8E8) else EsmFamilNotebookPalette.InkPrimary
                ),
                title = {
                    Text(
                        text = if (isMatchFinished) {
                            "نتیجه نهایی مسابقه اسم فامیل"
                        } else {
                            "نتیجه راند ${PersianDigits.format(round?.roundIndex ?: esmState.completedRounds.size)} از ${PersianDigits.format(esmState.config.totalRounds)}"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("scoreboard_title")
                    )
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isMatchFinished) {
                        Button(
                            onClick = onReturnToLobby,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .testTag("return_to_lobby_button")
                        ) {
                            Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("بازگشت به لابی / بازی مجدد")
                        }
                    } else {
                        Button(
                            onClick = onNextRound,
                            enabled = canAdvance,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .testTag("next_round_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (canAdvance) "راند بعدی" else "منتظر میزبان برای راند بعدی...")
                        }
                    }

                    OutlinedButton(
                        onClick = onRequestLeaveRoom,
                        modifier = Modifier
                            .heightIn(min = 54.dp)
                            .testTag("scoreboard_leave_button")
                    ) {
                        Text("خروج")
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("scoreboard_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "early_term_banner") {
                    EarlyTerminationVoteBanner(
                        roomState = snapshot.roomState,
                        localPlayerId = snapshot.localPlayerId,
                        nowMonotonicMs = snapshot.currentMonotonicMs,
                        onCastVote = onCastEarlyTerminationVote,
                        syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                        syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                    )
                }

                if (isMatchFinished) {
                    item(key = "winner_banner") {
                        val winners = esmState.standings.filter { it.rank == 1 }
                        val winnerNames = winners.mapNotNull { esmState.participants[it.playerId]?.displayName }
                            .joinToString(" و ")
                        MatchVictoryHeader(
                            titleFa = winnerNames.ifBlank { "پایان مسابقه" },
                            subtitleFa = if (winners.size > 1) "برندگان مشترک مسابقه" else "برنده مسابقه",
                            accentColor = Color(0xFFF0B849),
                            icon = Icons.Filled.EmojiEvents,
                            modifier = Modifier.testTag("match_winner_card")
                        )
                    }
                }

                items(
                    items = esmState.standings,
                    key = { it.playerId.value }
                ) { standing ->
                    val name = esmState.participants[standing.playerId]?.displayName ?: standing.playerId.value
                    val roundPts = roundTotals[standing.playerId] ?: 0
                    val isWinner = standing.rank == 1

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("standing_row_${standing.playerId.value}"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (isWinner) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isWinner) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = PersianDigits.format(standing.rank),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isWinner) {
                                                MaterialTheme.colorScheme.onTertiary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                                Column {
                                    Text(text = name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "امتیاز این راند: +${PersianDigits.format(roundPts)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }

                            Text(
                                text = "${PersianDigits.format(standing.totalScore)} امتیاز",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("standing_total_${standing.playerId.value}")
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * بنر زنده رأی‌گیری پایان زودهنگام بازی (مهلت ۲۰ ثانیه، اکثریت قاطع و دوره انتظار ۳۰ ثانیه).
 */
@Composable
fun EarlyTerminationVoteBanner(
    roomState: RoomState,
    localPlayerId: PlayerId,
    nowMonotonicMs: Long,
    onCastVote: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    syncedVoteRemainingMs: Long? = null,
    syncedCooldownRemainingMs: Long? = null
) {
    val activeVote = roomState.activeVote
    if (activeVote != null && activeVote.isOpen) {
        val rawVoteRemainMs = syncedVoteRemainingMs
            ?: (activeVote.expiresAtLogicalMs - nowMonotonicMs).coerceAtLeast(0L)
        val liveVoteRemainMs = rememberSyncedCountdownRemainingMs(
            phaseInstanceKey = "early_vote:${activeVote.voteId}:${activeVote.startedAtLogicalMs}",
            baseRemainingMs = rawVoteRemainMs,
            isActive = true
        ) ?: rawVoteRemainMs
        val myVote = activeVote.votes[localPlayerId]
        val proposerName = roomState.participants[activeVote.proposedBy]?.displayName ?: "بازیکن"

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("early_termination_vote_banner"),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "رأی‌گیری پایان زودهنگام بازی",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    SyncedCountdownPill(
                        remainingMs = liveVoteRemainMs,
                        urgentThresholdSec = 3,
                        normalContainerColor = MaterialTheme.colorScheme.errorContainer,
                        normalContentColor = MaterialTheme.colorScheme.onErrorContainer,
                        unitSuffix = " ثانیه",
                        textStyle = MaterialTheme.typography.labelLarge,
                        testTag = "early_term_countdown"
                    )
                }
                Text(
                    text = "پیشنهاد $proposerName • موافق: ${PersianDigits.format(activeVote.yesVotesCount)} از ${PersianDigits.format(activeVote.requiredYesVotes)} رأی لازم (مخالف: ${PersianDigits.format(activeVote.noVotesCount)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                if (myVote == null && localPlayerId in activeVote.eligibleVoters) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onCastVote(true) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("early_term_yes_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text("موافقم (پایان بازی)")
                        }
                        OutlinedButton(
                            onClick = { onCastVote(false) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("early_term_no_button")
                        ) {
                            Text("مخالفم (ادامه)")
                        }
                    }
                } else {
                    Text(
                        text = if (myVote == true) "رأی شما: موافق پایان بازی" else "رأی شما: مخالف (ادامه بازی)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
        return
    }

    // نمایش بازخورد دوره انتظار ۳۰ ثانیه‌ای پس از رد یا انقضای رأی‌گیری قبلی
    val lastVote = roomState.lastCompletedVote
    val rawCooldownRemainingMs = syncedCooldownRemainingMs
        ?: (roomState.nextEarlyTerminationAllowedAtMs - nowMonotonicMs)
    val isCooldownActive = lastVote != null &&
        rawCooldownRemainingMs > 0L &&
        (lastVote.resolution == VoteResolution.FAILED_REJECTED || lastVote.resolution == VoteResolution.EXPIRED_TIMEOUT)
    val liveCooldownMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "early_cooldown:${lastVote?.voteId}:${roomState.nextEarlyTerminationAllowedAtMs}",
        baseRemainingMs = rawCooldownRemainingMs.coerceAtLeast(0L),
        isActive = isCooldownActive
    )
    if (isCooldownActive && liveCooldownMs != null && liveCooldownMs > 0L) {
        val cooldownSec = ((liveCooldownMs + 999L) / 1_000L).toInt().coerceAtLeast(1)
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("early_termination_cooldown_banner"),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Text(
                text = "رأی‌گیری پایان زودهنگام تصویب نشد. درخواست بعدی تا ${PersianDigits.format(cooldownSec)} ثانیه دیگر ممکن است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
