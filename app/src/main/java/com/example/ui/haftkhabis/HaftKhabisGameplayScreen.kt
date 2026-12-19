package com.example.ui.haftkhabis

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.haftkhabis.HaftKhabisPlayDirection
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.carddeck.FannedCardsRow
import com.example.ui.carddeck.FannedMiniatureCardBacks
import com.example.ui.carddeck.PersianCarpetTableSurface
import com.example.ui.carddeck.PlayingSuitChipBadge
import com.example.ui.carddeck.StandardPlayingCardBack
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.carddeck.TabletopOpponentsPerimeter
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.RadialBurstEffectOverlay
import com.example.ui.components.SyncedCountdownPill
import com.example.ui.components.TabletopDealingOverlay
import com.example.ui.components.TabletopDealingPlanner
import com.example.ui.components.activeTurnGlow
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.components.rememberTabletopDealController
import com.example.ui.components.rememberTabletopImpactShakePx
import com.example.ui.session.ErrorMessageCard
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.CardSelectionEmerald
import com.example.ui.theme.ChaharBargSurEmerald
import com.example.ui.theme.HaftKhabisPenaltyRed
import com.example.ui.theme.PlayingCardBlackSuit
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.PlayingCardRedSuit
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldInkFallback

@Composable
fun HaftKhabisDealingPendingScreen(
    hkState: HaftKhabisMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    GameBackdropScaffold(gameId = "haft_khabis") {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("haft_khabis_dealing_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            ElevatedCard(
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 420.dp),
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "بُر زدن دسته‌کارت هفت خبیث",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "در حال پخش دست ۷ کارتی راند ${PersianDigits.format(hkState.roundIndex)}...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("خروج از اتاق")
                    }
                }
            }
        }
    }
    }

    if (showLeaveDialog) {
        HaftKhabisLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaftKhabisGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    hkState: HaftKhabisMatchState,
    errorFa: String?,
    onChooseOpeningSuit: (PlayingSuit) -> Unit,
    onPlayCard: (DeckSlotRef, PlayingSuit?, PlayerId?) -> Unit,
    onDrawCard: () -> Unit,
    onPlayDrawnCard: (PlayingSuit?, PlayerId?) -> Unit,
    onPassAfterDraw: () -> Unit,
    onAcceptPenalty: () -> Unit,
    onCallSingleCard: () -> Unit,
    onCatchForgotSingleCard: (PlayerId) -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localId = snapshot.localPlayerId
    val room = snapshot.roomState
    val localHand = snapshot.localHaftKhabisHand
    val isMyTurn = hkState.currentTurnPlayerId == localId
    val hasPendingDealOp = hkState.pendingDrawRequest != null

    var showLeaveDialog by remember { mutableStateOf(false) }
    var selectedHandSlotRef by remember { mutableStateOf<DeckSlotRef?>(null) }
    var pendingJackEntry by remember { mutableStateOf<HaftKhabisLocalCardEntry?>(null) }
    var pendingJackIsDrawn by remember { mutableStateOf(false) }
    var pendingTwoEntry by remember { mutableStateOf<HaftKhabisLocalCardEntry?>(null) }
    var pendingTwoIsDrawn by remember { mutableStateOf(false) }

    BackHandler { showLeaveDialog = true }

    val drawnChoice = hkState.drawnPlayableChoice?.takeIf { it.playerId == localId }
    val drawnEntry = remember(drawnChoice, localHand) {
        drawnChoice?.let { ch -> localHand.firstOrNull { it.slotRef == ch.drawnSlotRef } }
    }

    LaunchedEffect(hkState.phase, hkState.roundIndex, hkState.turnCounter, localHand, isMyTurn, drawnChoice) {
        if (selectedHandSlotRef != null &&
            (localHand.none { it.slotRef == selectedHandSlotRef } || !isMyTurn || drawnChoice != null)
        ) {
            selectedHandSlotRef = null
        }
    }

    val turnTimerMs = hkState.config.turnTimerMs
    val isTimerPhase = hkState.phase == HaftKhabisPhase.PLAYING || hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK
    val isTimerActive = turnTimerMs != null && isTimerPhase
    val baseRemainingMs = if (turnTimerMs != null && isTimerPhase) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.HAFT_KHABIS_TURN] ?: run {
            val elapsed = (snapshot.currentMonotonicMs - hkState.turnStartedAtLogicalMs).coerceAtLeast(0L)
            (turnTimerMs - elapsed).coerceAtLeast(0L)
        }
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "hk:${hkState.matchId}:${hkState.roundIndex}:${hkState.turnCounter}:${hkState.phase}:${hkState.turnStartedAtLogicalMs}",
        baseRemainingMs = baseRemainingMs,
        isActive = isTimerActive
    )

    val opponents = remember(hkState.seatOrder, localId) {
        hkState.seatOrder.filter { it != localId }
    }

    val hasPlayableInHand = remember(
        localHand,
        hkState.phase,
        hkState.topDiscardCard,
        hkState.activeSuit,
        hkState.pendingDrawCount,
        hkState.eightBonusActiveForPlayerId,
        hkState.config
    ) {
        localHand.any { hkState.isCardPlayable(it.card) }
    }

    val selectedHandEntry = remember(selectedHandSlotRef, localHand) {
        selectedHandSlotRef?.let { ref -> localHand.firstOrNull { it.slotRef == ref } }
    }
    val canPlaySelectedEntry = selectedHandEntry != null &&
        isMyTurn &&
        hkState.phase == HaftKhabisPhase.PLAYING &&
        !hasPendingDealOp &&
        drawnChoice == null &&
        hkState.isCardPlayable(selectedHandEntry.card)

    val triggerPlayEntry: (HaftKhabisLocalCardEntry, Boolean) -> Unit = { entry, isDrawn ->
        selectedHandSlotRef = null
        val isWinningCard = localHand.size <= 1
        when {
            !isWinningCard && entry.card.rank == PlayingRank.JACK -> {
                pendingJackEntry = entry
                pendingJackIsDrawn = isDrawn
            }
            !isWinningCard && entry.card.rank == PlayingRank.TWO &&
                hkState.config.enableTwoTargetPenalty &&
                opponents.isNotEmpty() -> {
                pendingTwoEntry = entry
                pendingTwoIsDrawn = isDrawn
            }
            isDrawn -> onPlayDrawnCard(null, null)
            else -> onPlayCard(entry.slotRef, null, null)
        }
    }

    val showCallSingleFab = hkState.phase == HaftKhabisPhase.PLAYING &&
        hkState.config.enforceSingleCardCallout &&
        isMyTurn &&
        !hasPendingDealOp &&
        drawnChoice == null &&
        hkState.pendingDrawCount == 0 &&
        localHand.size == 2 &&
        hasPlayableInHand &&
        localId !in hkState.singleCardCalledPlayers

    val dealKey = "hk:${hkState.matchId}:${hkState.roundIndex}"
    val dealPlan = remember(dealKey, localHand.isNotEmpty(), opponents.size) {
        TabletopDealingPlanner.buildRoundRobinDealPlan(
            dealKey = dealKey,
            localHandCount = localHand.size,
            opponentHandCounts = opponents.map { hkState.handCountsByPlayer[it] ?: 7 },
            includeStarterTableCard = true
        )
    }
    val dealController = rememberTabletopDealController(dealKey = dealKey, plan = dealPlan)

    val topCard = hkState.topDiscardCard
    val topRank = topCard?.rank
    val isEvilCardActive = topRank == PlayingRank.SEVEN || topRank == PlayingRank.ACE || topRank == PlayingRank.JACK
    val evilTriggerKey = if (topCard != null && isEvilCardActive && hkState.turnCounter > 0) {
        "hk_evil:${hkState.roundIndex}:${hkState.turnCounter}:${topCard.toCode()}"
    } else null
    val shakeOffsetPx = rememberTabletopImpactShakePx(triggerKey = evilTriggerKey)

    val targetSuitTint = when (hkState.activeSuit) {
        PlayingSuit.HEARTS, PlayingSuit.DIAMONDS -> PlayingCardRedSuit
        PlayingSuit.SPADES, PlayingSuit.CLUBS -> SaffronGold
        null -> Color.Transparent
    }
    val animatedSuitTint by animateColorAsState(
        targetValue = targetSuitTint,
        animationSpec = tween(durationMillis = 360),
        label = "hkSuitAmbientTint"
    )

    GameBackdropScaffold(
        gameId = "haft_khabis",
        ambientTintColor = if (hkState.activeSuit != null) animatedSuitTint else null
    ) {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationX = shakeOffsetPx }
            .testTag("haft_khabis_gameplay_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                title = {
                    Column {
                        Text(
                            text = "هفت خبیث • راند ${PersianDigits.format(hkState.roundIndex)}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val limitLabel = if (hkState.config.penaltyLimit == 0) {
                            "تک‌دستی"
                        } else {
                            "سقف ${PersianDigits.format(hkState.config.penaltyLimit)} منفی"
                        }
                        Text(
                            text = "${hkState.config.mode.titleFa} • $limitLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    LocalSessionChatAction.current?.invoke()
                    if (liveRemainingMs != null) {
                        SyncedCountdownPill(
                            remainingMs = liveRemainingMs,
                            urgentThresholdSec = 3,
                            normalContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            normalContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            unitSuffix = "ث",
                            shape = MaterialTheme.shapes.small,
                            textStyle = MaterialTheme.typography.labelMedium,
                            iconSizeDp = 14,
                            testTag = "hk_turn_timer_chip",
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onProposeEarlyTermination,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hk_propose_early_term_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = "پیشنهاد پایان زودهنگام بازی"
                        )
                    }
                    IconButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hk_leave_room_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج امن از اتاق"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (showCallSingleFab) {
                FloatingActionButton(
                    onClick = onCallSingleCard,
                    containerColor = HaftKhabisPenaltyRed,
                    contentColor = PlayingCardIvoryFace,
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("hk_call_single_card_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null)
                        Text(
                            text = "تک کارت!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isCompactViewport = maxHeight < 500.dp
            val hasBottomBar = (drawnChoice != null && isMyTurn) || (selectedHandEntry != null && canPlaySelectedEntry)
            val isTightBudget = maxHeight < 660.dp || hasBottomBar || !errorFa.isNullOrBlank() || room.activeVote?.isOpen == true
            val centerCardWidth = when {
                isCompactViewport -> 58.dp
                isTightBudget -> 68.dp
                else -> 78.dp
            }
            val centerCardHeight = when {
                isCompactViewport -> 82.dp
                isTightBudget -> 94.dp
                else -> 108.dp
            }
            val handCardWidth = when {
                isCompactViewport -> 56.dp
                isTightBudget -> 62.dp
                else -> 68.dp
            }
            val handCardHeight = when {
                isCompactViewport -> 80.dp
                isTightBudget -> 90.dp
                else -> 100.dp
            }
            val handLiftHeadroom = if (isCompactViewport || isTightBudget) 12.dp else 16.dp
            val sectionGap = if (isCompactViewport || isTightBudget) 4.dp else 7.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = if (isCompactViewport || isTightBudget) 4.dp else 6.dp),
                verticalArrangement = Arrangement.spacedBy(sectionGap)
            ) {
                if (room.activeVote?.isOpen == true) {
                    HaftKhabisEarlyTerminationBanner(
                        vote = room.activeVote,
                        localPlayerId = localId,
                        onVote = onCastEarlyTerminationVote
                    )
                }

                if (hkState.dealerUnavailable) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "پخش‌کننده کارت‌ها از اتاق خارج شده است؛ بازی با امتیازهای قبلی بسته می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                if (!errorFa.isNullOrBlank()) {
                    ErrorMessageCard(message = errorFa, testTag = "hk_error_banner")
                }

                // چیدمان پیرامونی حریفان با پشت‌کارت‌های بادبزنی
                TabletopOpponentsPerimeter(
                    opponentCount = opponents.size,
                    modifier = Modifier.testTag("hk_opponents_strip")
                ) { idx, seatMod ->
                    val oppId = opponents[idx]
                    val oppName = room.participants[oppId]?.displayName ?: oppId.value.take(10)
                    val count = hkState.handCountsByPlayer[oppId] ?: 0
                    val cumPts = hkState.cumulativePenaltyScores[oppId] ?: 0
                    val isTurn = hkState.currentTurnPlayerId == oppId
                    val calledSingle = oppId in hkState.singleCardCalledPlayers
                    val isVulnerable = hkState.singleCardVulnerablePlayerId == oppId &&
                        count == 1 &&
                        !calledSingle &&
                        hkState.config.enforceSingleCardCallout &&
                        !hasPendingDealOp

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isTurn) {
                            SaffronGold.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isTurn) 2.dp else 1.dp,
                            color = if (isTurn) SaffronGold else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shadowElevation = if (isTurn) 4.dp else 1.dp,
                        modifier = seatMod
                            .activeTurnGlow(isTurn = isTurn, glowColor = SaffronGold, cornerRadius = 14.dp)
                            .testTag("hk_opponent_badge_${oppId.value}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PlayerAvatarBadge(
                                    avatarToken = snapshot.participantAvatars[oppId],
                                    displayName = oppName,
                                    fallbackSeed = oppId.value,
                                    size = 24.dp,
                                    isTurn = isTurn
                                )
                                FannedMiniatureCardBacks(
                                    cardCount = count,
                                    isUnoStyle = false
                                )
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = oppName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${PersianDigits.format(count)} کارت" +
                                            if (hkState.config.isMultiRound) " | ${PersianDigits.format(cumPts)} منفی" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (isTurn || calledSingle) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isTurn) {
                                        Text(
                                            text = "نوبت بازی",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (calledSingle) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = HaftKhabisPenaltyRed
                                        ) {
                                            Text(
                                                text = "تک کارت!",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PlayingCardIvoryFace,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (isVulnerable) {
                                Button(
                                    onClick = { onCatchForgotSingleCard(oppId) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HaftKhabisPenaltyRed,
                                        contentColor = PlayingCardIvoryFace
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("hk_catch_single_${oppId.value}")
                                ) {
                                    Text(
                                        text = "مچ‌گیری تک‌کارت!",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // میدان مرکزی با سطح فرش ایرانی (طرح ترنج لاکی و لاجوردی)
                PersianCarpetTableSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hk_center_arena"),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (isCompactViewport || isTightBudget) 10.dp else 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompactViewport || isTightBudget) 5.dp else 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val activeSuit = hkState.activeSuit
                            if (activeSuit != null) {
                                PlayingSuitChipBadge(
                                    suit = activeSuit,
                                    modifier = Modifier.testTag("hk_active_suit_badge")
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.testTag("hk_active_suit_badge")
                                ) {
                                    Text(
                                        text = "انتخاب خال آغازین",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (hkState.pendingDrawCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = HaftKhabisPenaltyRed,
                                        modifier = Modifier.testTag("hk_pending_penalty_badge")
                                    ) {
                                        Text(
                                            text = "+${PersianDigits.format(hkState.pendingDrawCount)} کارت",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = PlayingCardIvoryFace,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.testTag("hk_direction_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val isCw = hkState.playDirection == HaftKhabisPlayDirection.CLOCKWISE
                                        Icon(
                                            imageVector = if (isCw) Icons.Filled.RotateRight else Icons.Filled.RotateLeft,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isCw) "ساعت‌گرد" else "پادساعت‌گرد",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (hkState.eightBonusActiveForPlayerId != null &&
                            hkState.eightBonusActiveForPlayerId == hkState.currentTurnPlayerId
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SaffronGold,
                                modifier = Modifier.testTag("hk_eight_bonus_badge")
                            ) {
                                Text(
                                    text = "نوبت جایزه کارت ۸ فعال است!",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SaffronGoldInkFallback,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val hasOpeningPrompt = hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK && isMyTurn

                        if (hkState.lastActionBannerFa.isNotBlank() && !hasOpeningPrompt) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = hkState.lastActionBannerFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("hk_action_banner")
                                )
                            }
                        }

                        val drawBlockedByPlayable = isMyTurn &&
                            hkState.phase == HaftKhabisPhase.PLAYING &&
                            !hasPendingDealOp &&
                            drawnChoice == null &&
                            hkState.pendingDrawCount == 0 &&
                            hasPlayableInHand

                        val drawClickable = isMyTurn &&
                            hkState.phase == HaftKhabisPhase.PLAYING &&
                            !hasPendingDealOp &&
                            drawnChoice == null &&
                            (hkState.pendingDrawCount > 0 || !hasPlayableInHand)

                        val renderCenterPiles: @Composable () -> Unit = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StandardPlayingCardBack(
                                    cardWidth = centerCardWidth,
                                    cardHeight = centerCardHeight,
                                    remainingCount = hkState.remainingDrawPileCount(),
                                    badgeText = when {
                                        hkState.pendingDrawCount > 0 -> "+${PersianDigits.format(hkState.pendingDrawCount)}"
                                        drawBlockedByPlayable -> "کارت دارید"
                                        else -> "کشیدن"
                                    },
                                    isDimmed = drawBlockedByPlayable,
                                    onClick = if (drawClickable) {
                                        {
                                            if (hkState.pendingDrawCount > 0) {
                                                onAcceptPenalty()
                                            } else {
                                                onDrawCard()
                                            }
                                        }
                                    } else null,
                                    modifier = Modifier.testTag("hk_draw_pile_button")
                                )

                                val topCard = hkState.topDiscardCard
                                if (topCard != null) {
                                    StandardPlayingCardFace(
                                        card = topCard,
                                        specialTagFa = HaftKhabisMatchState.specialCardBadgeFa(topCard, hkState.config),
                                        cardWidth = centerCardWidth,
                                        cardHeight = centerCardHeight,
                                        modifier = Modifier.testTag("hk_top_discard_card")
                                    )
                                }
                            }
                        }

                        if (!hasOpeningPrompt) {
                            renderCenterPiles()
                        }

                        if (drawBlockedByPlayable) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, CardSelectionEmerald.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("hk_draw_blocked_hint")
                            ) {
                                Text(
                                    text = "کارت قابل بازی دارید — یکی از کارت‌های روشن را انتخاب کنید",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (hkState.phase == HaftKhabisPhase.OPENING_SUIT_PICK) {
                            if (isMyTurn) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("hk_opening_suit_picker")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "کارت آغازین سرباز است — خال فعال میز را انتخاب کنید:",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        PlayingSuitGridSelector(
                                            testTagPrefix = "hk_opening_suit",
                                            onSelectSuit = onChooseOpeningSuit
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                                ) {
                                    Text(
                                        text = "در انتظار انتخاب خال آغازین توسط بازیکن اول...",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        } else if (isMyTurn &&
                            hkState.phase == HaftKhabisPhase.PLAYING &&
                            hkState.pendingDrawCount > 0 &&
                            !hasPendingDealOp &&
                            drawnChoice == null
                        ) {
                            Button(
                                onClick = onAcceptPenalty,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HaftKhabisPenaltyRed,
                                    contentColor = PlayingCardIvoryFace
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("hk_accept_penalty_button")
                            ) {
                                Text(
                                    text = "پذیرش جریمه (+${PersianDigits.format(hkState.pendingDrawCount)} کارت)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            val turnOwnerName = hkState.currentTurnPlayerId?.let { pid ->
                                if (pid == localId) {
                                    "نوبت شماست!"
                                } else {
                                    "نوبت ${room.participants[pid]?.displayName ?: pid.value.take(8)}"
                                }
                            } ?: ""
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (isMyTurn) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    modifier = Modifier.testTag("hk_turn_banner")
                                ) {
                                    Text(
                                        text = if (hasPendingDealOp) {
                                            "در حال پخش کارت..."
                                        } else {
                                            turnOwnerName
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isMyTurn) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                if (localId in hkState.singleCardCalledPlayers) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = SaffronGold
                                    ) {
                                        Text(
                                            text = "تک کارت اعلام شد ✓",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SaffronGoldInkFallback,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (hasOpeningPrompt) {
                            renderCenterPiles()
                        }
                    }
                }

                // نوار تصمیم کارت کشیده‌شده (منتقل‌شده به بالای دست شما تا میز پوشانده نشود)
                if (drawnChoice != null && isMyTurn) {
                    val drawnCard = drawnEntry?.card
                    val canPlayDrawn = drawnCard != null && hkState.isCardPlayable(drawnCard)
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, CardSelectionEmerald.copy(alpha = 0.7f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hk_drawn_choice_bar")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (drawnCard != null) {
                                    "کارت کشیده‌شده: ${drawnCard.displayTitleFa()}"
                                } else {
                                    "در حال آماده‌سازی کارت کشیده‌شده..."
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val entry = drawnEntry ?: return@Button
                                        triggerPlayEntry(entry, true)
                                    },
                                    enabled = canPlayDrawn,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("hk_play_drawn_button")
                                ) {
                                    Text(
                                        text = "بازی کردن کارت",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = onPassAfterDraw,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("hk_pass_after_draw_button")
                                ) {
                                    Text(
                                        text = "رد کردن نوبت",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else if (selectedHandEntry != null && canPlaySelectedEntry) {
                    // نوار تأیید لمس دوم در بالای دست برای بازی سریع یا لغو انتخاب
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, CardSelectionEmerald),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hk_selected_card_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "انتخاب: ${selectedHandEntry.card.displayTitleFa()} (برای بازی دوباره لمس کنید)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { triggerPlayEntry(selectedHandEntry, false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChaharBargSurEmerald,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hk_play_selected_button")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("بازی کردن", maxLines = 1)
                            }
                        }
                    }
                }

                // دست بادبزنی کارت‌های بازیکن در پایین بدون اسکرول افقی
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "دست شما (${PersianDigits.format(localHand.size)} کارت)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    val drawnCanBePlayed = drawnEntry?.card?.let { hkState.isCardPlayable(it) } == true
                    FannedCardsRow(
                        items = localHand,
                        cardWidth = handCardWidth,
                        cardHeight = handCardHeight,
                        isSelected = {
                            selectedHandSlotRef == it.slotRef || (isMyTurn && drawnChoice?.drawnSlotRef == it.slotRef)
                        },
                        isPlayable = { entry ->
                            isMyTurn && hkState.phase == HaftKhabisPhase.PLAYING && !hasPendingDealOp && (
                                (drawnChoice == null && hkState.isCardPlayable(entry.card)) ||
                                    (drawnChoice?.drawnSlotRef == entry.slotRef && drawnCanBePlayed)
                                )
                        },
                        liftHeadroom = handLiftHeadroom,
                        modifier = Modifier.testTag("hk_local_hand_list")
                    ) { idx, entry ->
                        val isDrawnEntry = isMyTurn && drawnChoice?.drawnSlotRef == entry.slotRef
                        val canPlayCard = isMyTurn &&
                            hkState.phase == HaftKhabisPhase.PLAYING &&
                            !hasPendingDealOp &&
                            drawnChoice == null &&
                            hkState.isCardPlayable(entry.card)
                        val isSelected = selectedHandSlotRef == entry.slotRef
                        val isCardRevealed = dealController.isLocalCardRevealed(idx, localHand.size)
                        StandardPlayingCardFace(
                            card = entry.card,
                            isSelected = isSelected || isDrawnEntry,
                            isPlayable = (canPlayCard && !isSelected) || (isDrawnEntry && drawnCanBePlayed),
                            isDimmed = (isMyTurn && drawnChoice != null && !isDrawnEntry) ||
                                (isMyTurn && !canPlayCard && drawnChoice == null) ||
                                (selectedHandSlotRef != null && !isSelected),
                            specialTagFa = HaftKhabisMatchState.specialCardBadgeFa(entry.card, hkState.config),
                            cardWidth = handCardWidth,
                            cardHeight = handCardHeight,
                            onClick = if (canPlayCard) {
                                {
                                    if (isSelected) {
                                        triggerPlayEntry(entry, false)
                                    } else {
                                        selectedHandSlotRef = entry.slotRef
                                    }
                                }
                            } else null,
                            modifier = Modifier
                                .graphicsLayer { alpha = if (isCardRevealed) 1f else 0f }
                                .testTag("hk_hand_card_$idx")
                        )
                    }
                }
            }
        }
    }
    RadialBurstEffectOverlay(
        triggerKey = evilTriggerKey,
        colors = listOf(HaftKhabisPenaltyRed, SaffronGold, PlayingCardIvoryFace)
    )
    TabletopDealingOverlay(controller = dealController, isUnoStyle = false)
    }

    val jackEntry = pendingJackEntry
    if (jackEntry != null) {
        HaftKhabisSuitPickerDialog(
            onSelectSuit = { suit ->
                val isDrawn = pendingJackIsDrawn
                pendingJackEntry = null
                pendingJackIsDrawn = false
                if (isDrawn) {
                    onPlayDrawnCard(suit, null)
                } else {
                    onPlayCard(jackEntry.slotRef, suit, null)
                }
            },
            onDismiss = {
                pendingJackEntry = null
                pendingJackIsDrawn = false
            }
        )
    }

    val twoEntry = pendingTwoEntry
    if (twoEntry != null) {
        val candidates = opponents.mapNotNull { room.participants[it] }
        HaftKhabisTwoTargetDialog(
            candidates = candidates,
            handCountsByPlayer = hkState.handCountsByPlayer,
            onSelectTarget = { targetId ->
                val isDrawn = pendingTwoIsDrawn
                pendingTwoEntry = null
                pendingTwoIsDrawn = false
                if (isDrawn) {
                    onPlayDrawnCard(null, targetId)
                } else {
                    onPlayCard(twoEntry.slotRef, null, targetId)
                }
            },
            onDismiss = {
                pendingTwoEntry = null
                pendingTwoIsDrawn = false
            }
        )
    }

    if (showLeaveDialog) {
        HaftKhabisLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
internal fun PlayingSuitGridSelector(
    testTagPrefix: String,
    onSelectSuit: (PlayingSuit) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayingSuit.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { suit ->
                    val ink = if (suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
                    OutlinedButton(
                        onClick = { onSelectSuit(suit) },
                        border = BorderStroke(1.5.dp, ink.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PlayingCardIvoryFace,
                            contentColor = ink
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_${suit.wireCode}")
                    ) {
                        Text(
                            text = "${suit.titleFa} ${suit.symbol}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
