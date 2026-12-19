package com.example.ui.chaharbarg

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargTeamId
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.carddeck.FannedCardsRow
import com.example.ui.carddeck.FannedMiniatureCardBacks
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.carddeck.TabletopOpponentsPerimeter
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.RadialBurstEffectOverlay
import com.example.ui.components.SyncedCountdownPill
import com.example.ui.components.TabletopDealingOverlay
import com.example.ui.components.TabletopDealingPlanner
import com.example.ui.components.activeTurnGlow
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.components.rememberTabletopDealController
import com.example.ui.session.ErrorMessageCard
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.CardSelectionEmerald
import com.example.ui.theme.ChaharBargCaptureTeal
import com.example.ui.theme.ChaharBargSurEmerald
import com.example.ui.theme.PlayingCardBackGoldTrim
import com.example.ui.theme.PlayingCardBlackSuit
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.PlayingCardRedSuit
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldInkFallback
import kotlinx.coroutines.delay

private val ComboHighlightPalette = listOf(
    Color(0xFFE53935),
    Color(0xFF1E88E5),
    Color(0xFF00897B),
    Color(0xFFFB8C00),
    Color(0xFF8E24AA),
    Color(0xFF00ACC1)
)

private fun chaharBargRankEquationLabel(rank: PlayingRank): String = when (rank) {
    PlayingRank.ACE -> "آس"
    PlayingRank.JACK -> "سرباز"
    PlayingRank.QUEEN -> "بی‌بی"
    PlayingRank.KING -> "شاه"
    else -> rank.faceBadge
}

@Composable
fun ChaharBargDealingPendingScreen(
    cbState: ChaharBargMatchState,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    GameBackdropScaffold(gameId = "chahar_barg") {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("chahar_barg_dealing_screen"),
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
                        text = "بُر زدن دسته‌کارت چهاربرگ",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "در حال پخش ۴ کارت زمین (بدون سرباز) و ۴ کارت موج ۱ دست ${PersianDigits.format(cbState.handIndex)}...",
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
        ChaharBargLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
private fun ChaharBargOpponentSeatChip(
    pid: PlayerId,
    snapshot: LiveSessionUiSnapshot,
    cbState: ChaharBargMatchState,
    localId: PlayerId,
    compactVertical: Boolean,
    modifier: Modifier = Modifier
) {
    val pName = snapshot.roomState.participants[pid]?.displayName ?: pid.value.take(6)
    val count = cbState.handCountsByPlayer[pid] ?: 0
    val isTurn = cbState.phase == ChaharBargPhase.PLAYING && cbState.currentTurnPlayerId == pid
    val roubaz = cbState.roubazExposedCardsByPlayer[pid]
    val oppTeam = cbState.teamAssignmentsByPlayer[pid]
    val teamTag = if (oppTeam != null) {
        if (oppTeam == cbState.teamAssignmentsByPlayer[localId]) "یار" else "حریف"
    } else null

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isTurn) Color(0xE62E230B) else Color(0xCC0D1528),
        border = BorderStroke(
            width = if (isTurn) 2.dp else 1.dp,
            color = if (isTurn) SaffronGold else Color(0x55FFFFFF)
        ),
        shadowElevation = if (isTurn) 4.dp else 1.dp,
        modifier = modifier
            .activeTurnGlow(isTurn = isTurn, glowColor = SaffronGold, cornerRadius = 14.dp)
            .semantics(mergeDescendants = true) {}
            .testTag("cb_opponent_chip_${pid.value}")
    ) {
        Column(
            horizontalAlignment = if (compactVertical) Alignment.CenterHorizontally else Alignment.Start,
            modifier = Modifier.padding(horizontal = if (compactVertical) 6.dp else 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (compactVertical) {
                PlayerAvatarBadge(
                    avatarToken = snapshot.participantAvatars[pid],
                    displayName = pName,
                    fallbackSeed = pid.value,
                    size = 22.dp,
                    isTurn = isTurn
                )
                FannedMiniatureCardBacks(
                    cardCount = count,
                    isUnoStyle = false
                )
                Text(
                    text = if (teamTag != null) "$pName ($teamTag)" else pName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isTurn) "نوبت | ${PersianDigits.format(count)}" else "${PersianDigits.format(count)} برگ",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isTurn) SaffronGold else Color(0xFFD0D8E8),
                    fontWeight = if (isTurn) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerAvatarBadge(
                        avatarToken = snapshot.participantAvatars[pid],
                        displayName = pName,
                        fallbackSeed = pid.value,
                        size = 24.dp,
                        isTurn = isTurn
                    )
                    FannedMiniatureCardBacks(
                        cardCount = count,
                        isUnoStyle = false
                    )
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = if (teamTag != null) "$pName ($teamTag)" else pName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isTurn) "نوبت | ${PersianDigits.format(count)} برگ" else "${PersianDigits.format(count)} برگ",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isTurn) SaffronGold else Color(0xFFD0D8E8),
                            fontWeight = if (isTurn) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
            if (roubaz != null) {
                val suitColor = if (roubaz.card.suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PlayingCardIvoryFace,
                    border = BorderStroke(1.dp, PlayingCardBackGoldTrim),
                    modifier = Modifier.testTag("cb_roubaz_badge_${pid.value}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = suitColor
                        )
                        Text(
                            text = roubaz.card.shortBadge(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = suitColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChaharBargGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    cbState: ChaharBargMatchState,
    errorFa: String?,
    onExposeRoubazCard: (DeckSlotRef) -> Unit,
    onPlayCard: (DeckSlotRef, List<DeckSlotRef>) -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localId = snapshot.localPlayerId
    val room = snapshot.roomState
    val localHand = snapshot.localChaharBargHand
    val isMyTurn = cbState.phase == ChaharBargPhase.PLAYING && cbState.currentTurnPlayerId == localId
    val isRoubazPhase = cbState.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE
    val isWavePending = cbState.phase == ChaharBargPhase.WAVE_DEAL_PENDING
    val hasExposedRoubazThisWave = localId in cbState.roubazExposedCardsByPlayer.keys

    var showLeaveDialog by remember { mutableStateOf(false) }
    var selectedHandSlotRef by remember { mutableStateOf<DeckSlotRef?>(null) }
    var selectedTableSlotRefs by remember { mutableStateOf<List<DeckSlotRef>>(emptyList()) }

    BackHandler { showLeaveDialog = true }

    // همگام‌سازی کارت انتخاب‌شده با دست فعلی و پاک‌سازی در تغییر فاز/موج/نوبت
    LaunchedEffect(cbState.phase, cbState.currentWaveIndex, cbState.turnCounter, localHand) {
        if (selectedHandSlotRef != null && localHand.none { it.slotRef == selectedHandSlotRef }) {
            selectedHandSlotRef = null
            selectedTableSlotRefs = emptyList()
        } else if (!isMyTurn && !isRoubazPhase) {
            selectedHandSlotRef = null
            selectedTableSlotRefs = emptyList()
        }
    }

    val selectedHandEntry = remember(selectedHandSlotRef, localHand) {
        selectedHandSlotRef?.let { ref -> localHand.firstOrNull { it.slotRef == ref } }
    }

    val legalCaptureOptions = remember(selectedHandEntry, cbState.tableCards, cbState.config.limitMaxThreeCardsPerCapture) {
        if (selectedHandEntry != null && isMyTurn) {
            cbState.legalCaptureOptionsFor(selectedHandEntry.card)
        } else {
            emptyList()
        }
    }
    val validTableCandidates = remember(legalCaptureOptions) {
        legalCaptureOptions.flatten().toSet()
    }

    val turnTimerMs = cbState.config.turnTimerMs
    val timerStarted = if (isRoubazPhase) cbState.phaseStartedAtLogicalMs else cbState.turnStartedAtLogicalMs
    val isTimerPhase = cbState.phase == ChaharBargPhase.PLAYING || isRoubazPhase
    val isTimerActive = turnTimerMs != null && isTimerPhase
    val baseRemainingMs = if (turnTimerMs != null && isTimerPhase) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.CHAHAR_BARG_TURN] ?: run {
            val elapsed = (snapshot.currentMonotonicMs - timerStarted).coerceAtLeast(0L)
            (turnTimerMs - elapsed).coerceAtLeast(0L)
        }
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "cb:${cbState.matchId}:${cbState.handIndex}:${cbState.currentWaveIndex}:${cbState.turnCounter}:${cbState.phase}:$timerStarted",
        baseRemainingMs = baseRemainingMs,
        isActive = isTimerActive
    )

    val opponents = remember(cbState.seatOrder, localId) {
        cbState.seatOrder.filter { it != localId }
    }
    val dealKey = "cb:${cbState.matchId}:${cbState.handIndex}:${cbState.currentWaveIndex}"
    val dealPlan = remember(dealKey, localHand.isNotEmpty(), opponents.size) {
        TabletopDealingPlanner.buildChaharBargWavePlan(
            dealKey = dealKey,
            waveIndex = cbState.currentWaveIndex,
            localHandCount = localHand.size,
            opponentHandCounts = opponents.map { cbState.handCountsByPlayer[it] ?: 4 },
            tableDealCount = if (cbState.currentWaveIndex == 1) cbState.tableCards.size.coerceIn(0, 6) else 0
        )
    }
    val dealController = rememberTabletopDealController(dealKey = dealKey, plan = dealPlan)

    val totalCapturedCards = remember(cbState.capturedCardsByScorer) {
        cbState.capturedCardsByScorer.values.sumOf { it.size }
    }
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current
    val sweepProgress = remember { Animatable(1f) }
    var previousCapturedCount by remember(cbState.matchId, cbState.handIndex) { mutableStateOf(totalCapturedCards) }
    var lastCaptureTowardLocal by remember { mutableStateOf(true) }
    var lastCaptureTargetBiasX by remember { mutableStateOf(0.5f) }
    LaunchedEffect(totalCapturedCards, animationsEnabled, animationSpeed) {
        if (animationsEnabled && totalCapturedCards > previousCapturedCount) {
            lastCaptureTowardLocal = cbState.lastCapturerScorerKey == cbState.scorerKeyFor(localId)
            val oppIdx = opponents.indexOfFirst { cbState.scorerKeyFor(it) == cbState.lastCapturerScorerKey }
            lastCaptureTargetBiasX = when {
                lastCaptureTowardLocal -> 0.5f
                opponents.size == 3 && oppIdx == 0 -> 0.86f
                opponents.size == 3 && oppIdx == 2 -> 0.14f
                else -> 0.5f
            }
            sweepProgress.snapTo(0f)
            sweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = animationSpeed.scaleDurationMs(380),
                    easing = FastOutSlowInEasing
                )
            )
        }
        previousCapturedCount = totalCapturedCards
    }

    var showWaveToast by remember(dealKey) { mutableStateOf(animationsEnabled) }
    LaunchedEffect(dealKey, animationsEnabled, animationSpeed) {
        if (animationsEnabled) {
            showWaveToast = true
            delay(animationSpeed.scaleDurationMs(1250).toLong())
            showWaveToast = false
        } else {
            showWaveToast = false
        }
    }

    val surTriggerKey = cbState.lastSurEvent
        ?.takeIf { it.turnCounter == cbState.turnCounter }
        ?.let { "${it.waveIndex}:${it.turnCounter}:${it.playerId.value}" }

    GameBackdropScaffold(gameId = "chahar_barg") {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("chahar_barg_gameplay_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0x66060B16),
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text(
                            text = "چهاربرگ • دست ${PersianDigits.format(cbState.handIndex)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val targetLabel = if (cbState.config.targetWinScore == 0) {
                            "تک‌دستی"
                        } else {
                            "هدف ${PersianDigits.format(cbState.config.targetWinScore)}"
                        }
                        Text(
                            text = "${cbState.config.mode.titleFa} • $targetLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE0E4EC),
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
                            testTag = "cb_turn_timer_chip",
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .semantics(mergeDescendants = true) {}
                        )
                    }
                    if (room.activeVote == null) {
                        IconButton(
                            onClick = onProposeEarlyTermination,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("cb_early_termination_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = "پیشنهاد پایان زودهنگام بازی"
                            )
                        }
                    }
                    IconButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("cb_leave_room_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج از اتاق",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isCompactViewport = maxHeight < 500.dp
            val tableCardW = if (isCompactViewport) 54.dp else 64.dp
            val tableCardH = if (isCompactViewport) 78.dp else 94.dp
            val handCardW = if (isCompactViewport) 58.dp else 72.dp
            val handCardH = if (isCompactViewport) 84.dp else 106.dp
            val sectionGap = if (isCompactViewport) 6.dp else 10.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(sectionGap)
            ) {
                if (room.activeVote?.isOpen == true) {
                    ChaharBargEarlyTerminationBanner(
                        vote = room.activeVote,
                        localPlayerId = localId,
                        onVote = onCastEarlyTerminationVote
                    )
                }

                if (cbState.dealerUnavailable) {
                    ErrorMessageCard(
                        message = "پخش‌کننده کارت‌ها از اتاق خارج شده است؛ در حال بستن ایمن بازی...",
                        testTag = "cb_dealer_unavailable_banner"
                    )
                } else if (!errorFa.isNullOrBlank()) {
                    ErrorMessageCard(
                        message = errorFa,
                        testTag = "cb_error_banner"
                    )
                }

                // نوار فوق‌العاده جمع‌وجور امتیاز + نشانگر زنده سور + شمارنده موج روی میز تمام‌صفحه
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xBD0D1528),
                        border = BorderStroke(0.8.dp, Color(0x55D9B25F)),
                        modifier = Modifier
                            .semantics(mergeDescendants = true) {}
                            .testTag("cb_wave_badge")
                    ) {
                        Text(
                            text = "موج ${PersianDigits.format(cbState.currentWaveIndex)}/${PersianDigits.format(cbState.totalWavesInHand)} • ${PersianDigits.format(cbState.remainingDeckCardsCount())}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF6E7C1),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }

                    if (cbState.isTeamMode) {
                        val myTeam = cbState.teamAssignmentsByPlayer[localId]
                        ChaharBargTeamId.entries.forEach { teamId ->
                            val isMyTeam = teamId == myTeam
                            val totalScore = cbState.cumulativeScoresByScorer[teamId.wireCode] ?: 0
                            val capturedCnt = cbState.capturedCardsByScorer[teamId.wireCode]?.size ?: 0
                            val normalSurs = cbState.normalSurCountsByScorer[teamId.wireCode] ?: 0
                            val jackSurs = cbState.jackSurCountsByScorer[teamId.wireCode] ?: 0
                            val surPoints = normalSurs * 5 + jackSurs * 10
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isMyTeam) Color(0xCF0B3B3A) else Color(0xBD101726),
                                    border = BorderStroke(
                                        width = if (isMyTeam) 1.4.dp else 0.9.dp,
                                        color = if (isMyTeam) ChaharBargCaptureTeal else Color(0x44FFFFFF)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics(mergeDescendants = true) {}
                                        .testTag("cb_team_score_card_${teamId.wireCode}")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Groups,
                                                contentDescription = null,
                                                tint = if (isMyTeam) Color(0xFF7CE8DF) else Color(0xFFD5DCE8),
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = if (isMyTeam) "امتیاز ما" else "امتیاز حریف",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (surPoints > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFF070B14),
                                                    border = BorderStroke(1.dp, SaffronGold),
                                                    modifier = Modifier.testTag("cb_live_sur_badge_${teamId.wireCode}")
                                                ) {
                                                    Text(
                                                        text = PersianDigits.format(surPoints),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Black,
                                                        color = SaffronGold,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "کل: ${PersianDigits.format(totalScore)} • برگ: ${PersianDigits.format(capturedCnt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFD9E1EE),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val myKey = cbState.scorerKeyFor(localId)
                        val myCum = cbState.cumulativeScoresByScorer[myKey] ?: 0
                        val myCap = cbState.capturedCardsByScorer[myKey]?.size ?: 0
                        val mySurPoints = (cbState.normalSurCountsByScorer[myKey] ?: 0) * 5 +
                            (cbState.jackSurCountsByScorer[myKey] ?: 0) * 10
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xCF0B3B3A),
                                border = BorderStroke(1.2.dp, ChaharBargCaptureTeal),
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics(mergeDescendants = true) {}
                                    .testTag("cb_my_score_badge")
                            ) {
                                Text(
                                    text = "امتیاز شما: ${PersianDigits.format(myCum)} • برگ: ${PersianDigits.format(myCap)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                            if (mySurPoints > 0) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xE60B0F1A),
                                    border = BorderStroke(1.2.dp, SaffronGold)
                                ) {
                                    Text(
                                        text = "سور ${PersianDigits.format(mySurPoints)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = SaffronGold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // چیدمان پیرامونی واقعی: در ۴ نفره یار بالا و دو حریف در چپ و راست؛ در ۲ نفره حریف بالا
                val isPartnershipFourSeats = opponents.size == 3
                val topOpponents = remember(opponents, isPartnershipFourSeats) {
                    if (isPartnershipFourSeats) listOf(opponents[1]) else opponents
                }
                val rightOpponent = if (isPartnershipFourSeats) opponents[0] else null
                val leftOpponent = if (isPartnershipFourSeats) opponents[2] else null

                TabletopOpponentsPerimeter(
                    opponentCount = topOpponents.size,
                    modifier = Modifier.testTag("cb_opponents_strip")
                ) { idx, seatMod ->
                    val pid = topOpponents[idx]
                    ChaharBargOpponentSeatChip(
                        pid = pid,
                        snapshot = snapshot,
                        cbState = cbState,
                        localId = localId,
                        compactVertical = false,
                        modifier = seatMod
                    )
                }

                // آماده‌سازی رنگ ترکیب‌های مجاز مستقیم روی کارت‌های زمین
                val tableByRef = remember(cbState.tableCards) {
                    cbState.tableCards.associateBy { it.slotRef }
                }
                val distinctComboOptions = remember(legalCaptureOptions, tableByRef) {
                    legalCaptureOptions
                        .sortedBy { it.size }
                        .distinctBy { refs ->
                            refs.mapNotNull { tableByRef[it]?.card?.rank?.faceBadge }
                                .sorted()
                                .joinToString("+") + "_${refs.size}_${refs.toSet()}"
                        }
                        .take(6)
                }

                val centerArenaContent: @Composable (Modifier) -> Unit = { arenaModifier ->
                    Box(
                        modifier = arenaModifier.testTag("cb_table_arena"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isCompactViewport) 4.dp else 8.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (showWaveToast) {
                                val dealerName = cbState.dealerPlayerId?.let {
                                    room.participants[it]?.displayName
                                }
                                val toastLabel = when {
                                    cbState.handIndex == 1 && cbState.currentWaveIndex == 1 && cbState.turnCounter <= 1 && !dealerName.isNullOrBlank() ->
                                        "قرعه‌کشی شروع: پخش با $dealerName • دست اول"
                                    cbState.currentWaveIndex == 1 && cbState.turnCounter <= 1 ->
                                        "دست ${PersianDigits.format(cbState.handIndex)} • پخش کارت‌ها"
                                    else ->
                                        "موج ${PersianDigits.format(cbState.currentWaveIndex)} از ${PersianDigits.format(cbState.totalWavesInHand)}"
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xD9091020),
                                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.7f)),
                                    modifier = Modifier.testTag("cb_wave_toast_pill")
                                ) {
                                    Text(
                                        text = toastLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SaffronGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            val surEvent = cbState.lastSurEvent
                            if (surEvent != null && surEvent.turnCounter == cbState.turnCounter) {
                                val surName = room.participants[surEvent.playerId]?.displayName ?: "بازیکن"
                                val surScale by animateFloatAsState(
                                    targetValue = 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "cbSurScale"
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (surEvent.isJackSur) SaffronGold else ChaharBargSurEmerald,
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = surScale
                                            scaleY = surScale
                                        }
                                        .semantics(mergeDescendants = true) {}
                                        .testTag("cb_sur_celebration_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                            tint = if (surEvent.isJackSur) SaffronGoldInkFallback else PlayingCardIvoryFace
                                        )
                                        Text(
                                            text = if (surEvent.isJackSur) {
                                                "سور سرباز! +۱۰ امتیاز برای $surName"
                                            } else {
                                                "سور! +۵ امتیاز برای $surName"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Black,
                                            color = if (surEvent.isJackSur) SaffronGoldInkFallback else PlayingCardIvoryFace,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            if (isRoubazPhase) {
                                val exposedCount = cbState.roubazExposedCardsByPlayer.size
                                val totalNeeded = cbState.activePlayerIds.size
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (!hasExposedRoubazThisWave) {
                                        Color(0xD93B2A07)
                                    } else {
                                        Color(0xCC0D182C)
                                    },
                                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cb_roubaz_prompt_banner")
                                ) {
                                    Text(
                                        text = if (!hasExposedRoubazThisWave) {
                                            "چهاربرگ روباز: ۱ کارت از دست انتخاب کنید (${PersianDigits.format(exposedCount)}/${PersianDigits.format(totalNeeded)})"
                                        } else {
                                            "کارت روباز ثبت شد؛ منتظر بقیه (${PersianDigits.format(exposedCount)}/${PersianDigits.format(totalNeeded)})..."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            if (cbState.tableCards.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0x99080E1B),
                                    border = BorderStroke(0.8.dp, Color(0x44FFFFFF)),
                                    modifier = Modifier.testTag("cb_empty_table_badge")
                                ) {
                                    Text(
                                        text = "زمین خالی است — کارت بعدی روی زمین قرار می‌گیرد.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFE5EAF2),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                    )
                                }
                            } else {
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cb_table_cards_row"),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    cbState.tableCards.forEachIndexed { tableIdx, slotCard ->
                                        val isChosen = slotCard.slotRef in selectedTableSlotRefs
                                        val isCandidate = slotCard.slotRef in validTableCandidates
                                        val isJackLock = selectedHandEntry?.card?.rank == PlayingRank.JACK
                                        val isTableRevealed = dealController.isTableCardRevealed(tableIdx)

                                        val matchingComboIndices = if (isMyTurn && selectedHandEntry != null && distinctComboOptions.size > 1 && !isJackLock) {
                                            distinctComboOptions.mapIndexedNotNull { cIdx, refs ->
                                                if (slotCard.slotRef in refs) cIdx else null
                                            }
                                        } else {
                                            emptyList()
                                        }
                                        val comboTint = if (!isChosen && matchingComboIndices.isNotEmpty()) {
                                            ComboHighlightPalette[matchingComboIndices.first() % ComboHighlightPalette.size]
                                        } else {
                                            null
                                        }

                                        StandardPlayingCardFace(
                                            card = slotCard.card,
                                            cardWidth = tableCardW,
                                            cardHeight = tableCardH,
                                            isSelected = isChosen,
                                            isPlayable = isCandidate && !isChosen,
                                            isDimmed = selectedHandEntry != null && isMyTurn && !isCandidate,
                                            highlightTint = comboTint,
                                            onClick = if (isMyTurn && selectedHandEntry != null && isCandidate && !isJackLock) {
                                                {
                                                    val matchedUniqueCombo = if (
                                                        matchingComboIndices.size == 1 &&
                                                        selectedTableSlotRefs.isEmpty()
                                                    ) {
                                                        distinctComboOptions[matchingComboIndices.first()]
                                                    } else null
                                                    if (matchedUniqueCombo != null) {
                                                        val handRef = selectedHandEntry.slotRef
                                                        selectedHandSlotRef = null
                                                        selectedTableSlotRefs = emptyList()
                                                        onPlayCard(handRef, matchedUniqueCombo)
                                                    } else {
                                                        selectedTableSlotRefs = when (selectedHandEntry.card.rank) {
                                                            PlayingRank.QUEEN, PlayingRank.KING -> {
                                                                if (slotCard.slotRef in selectedTableSlotRefs) {
                                                                    emptyList()
                                                                } else {
                                                                    listOf(slotCard.slotRef)
                                                                }
                                                            }
                                                            else -> {
                                                                if (slotCard.slotRef in selectedTableSlotRefs) {
                                                                    selectedTableSlotRefs - slotCard.slotRef
                                                                } else {
                                                                    selectedTableSlotRefs + slotCard.slotRef
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            } else null,
                                            modifier = Modifier
                                                .graphicsLayer { alpha = if (isTableRevealed) 1f else 0f }
                                                .testTag(
                                                    "cb_table_card_${slotCard.slotRef.deckEpoch}_${slotCard.slotRef.slotIndex}"
                                                )
                                        )
                                    }
                                }
                            }

                            if (cbState.lastActionBannerFa.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xBD0A111F),
                                    border = BorderStroke(0.7.dp, Color(0x33FFFFFF))
                                ) {
                                    Text(
                                        text = cbState.lastActionBannerFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFEDF1F7),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (isPartnershipFourSeats && rightOpponent != null && leftOpponent != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChaharBargOpponentSeatChip(
                            pid = rightOpponent,
                            snapshot = snapshot,
                            cbState = cbState,
                            localId = localId,
                            compactVertical = true,
                            modifier = Modifier.widthIn(min = 64.dp, max = 88.dp)
                        )
                        centerArenaContent(Modifier.weight(1f))
                        ChaharBargOpponentSeatChip(
                            pid = leftOpponent,
                            snapshot = snapshot,
                            cbState = cbState,
                            localId = localId,
                            compactVertical = true,
                            modifier = Modifier.widthIn(min = 64.dp, max = 88.dp)
                        )
                    }
                } else {
                    centerArenaContent(Modifier.fillMaxWidth())
                }

                // نوار اقدام جمع‌وجور روی میز (بدون پوشش پس‌زمینه فرش)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cb_action_bar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val turnPlayerName = cbState.currentTurnPlayerId?.let {
                            room.participants[it]?.displayName ?: it.value.take(6)
                        }
                        when {
                            isWavePending -> {
                                Text(
                                    text = "در حال پخش موج بعدی (۴ کارت برای هر بازیکن)...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("cb_wave_dealing_notice")
                                )
                            }
                            isRoubazPhase -> {
                                val chosen = selectedHandEntry
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            hasExposedRoubazThisWave -> "منتظر انتخاب کارت روباز سایر بازیکنان..."
                                            chosen != null -> "کارت انتخاب‌شده: ${chosen.card.displayTitleFa()}"
                                            else -> "یک کارت از دست خود انتخاب کنید"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Button(
                                        onClick = {
                                            chosen?.let { entry ->
                                                selectedHandSlotRef = null
                                                onExposeRoubazCard(entry.slotRef)
                                            }
                                        },
                                        enabled = !hasExposedRoubazThisWave && chosen != null,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("cb_confirm_roubaz_button")
                                    ) {
                                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("رو کردن کارت", maxLines = 1)
                                    }
                                }
                            }
                            isMyTurn -> {
                                val chosen = selectedHandEntry
                                if (chosen == null) {
                                    Text(
                                        text = "نوبت شماست! یک کارت را لمس کنید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    val canCapture = selectedTableSlotRefs.isNotEmpty() &&
                                        cbState.isCaptureSubsetValid(chosen.card, selectedTableSlotRefs)
                                    val hasLegalCaptureOrSweep = legalCaptureOptions.isNotEmpty()
                                    val canDrop = cbState.canDropCard(chosen.card) && !hasLegalCaptureOrSweep

                                    // نشانگر زنده جمع انتخاب‌شده / راهنمای ترکیب
                                    val selectedCards = selectedTableSlotRefs.mapNotNull { tableByRef[it]?.card }
                                    val liveStatusText = when (chosen.card.rank) {
                                        PlayingRank.JACK -> if (hasLegalCaptureOrSweep) {
                                            "جارو با سرباز: جمع ${PersianDigits.format(selectedTableSlotRefs.size)} برگ غیرتصویری ✓"
                                        } else {
                                            "سرباز — کارتی برای جارو روی زمین نیست (می‌توانید روی زمین بیندازید)"
                                        }
                                        PlayingRank.QUEEN, PlayingRank.KING -> when {
                                            canCapture -> "جمع همتای ${chosen.card.rank.titleFa} ✓"
                                            hasLegalCaptureOrSweep -> "یک ${chosen.card.rank.titleFa} از زمین انتخاب کنید (انداختن غیرفعال است)"
                                            else -> "همتای ${chosen.card.rank.titleFa} روی زمین نیست — می‌توانید روی زمین بیندازید"
                                        }
                                        else -> {
                                            val playedVal = chosen.card.rank.numericOrder
                                            val chosenEqLabel = chaharBargRankEquationLabel(chosen.card.rank)
                                            if (selectedCards.isNotEmpty()) {
                                                val tableExpr = selectedCards.joinToString(" + ") {
                                                    chaharBargRankEquationLabel(it.rank)
                                                }
                                                val total = playedVal + selectedCards.sumOf { it.rank.numericOrder }
                                                if (total == 11 && canCapture) {
                                                    "مجموع انتخاب: \u2066$chosenEqLabel + $tableExpr = ۱۱ ✓\u2069"
                                                } else if (total < 11) {
                                                    val needed = 11 - total
                                                    "مجموع انتخاب: \u2066$chosenEqLabel + $tableExpr = ${PersianDigits.format(total)}\u2069 (نیاز به ${PersianDigits.format(needed)} دیگر)"
                                                } else {
                                                    "مجموع انتخاب: \u2066$chosenEqLabel + $tableExpr = ${PersianDigits.format(total)}\u2069 (بیشتر از ۱۱)"
                                                }
                                            } else if (hasLegalCaptureOrSweep) {
                                                "ترکیب جمع مجاز موجود است — از ترکیب‌های پیشنهادی یا کارت‌های زمین انتخاب کنید"
                                            } else {
                                                "هیچ ترکیبی به ۱۱ نمی‌رسد — کارت را روی زمین بیندازید"
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (canCapture) {
                                            CardSelectionEmerald.copy(alpha = 0.16f)
                                        } else if (hasLegalCaptureOrSweep) {
                                            SaffronGold.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (canCapture) CardSelectionEmerald else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .semantics(mergeDescendants = true) {}
                                            .testTag("cb_capture_sum_pill")
                                    ) {
                                        Text(
                                            text = liveStatusText,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }

                                    if (distinctComboOptions.size > 1) {
                                        val isDarkTheme = isSystemInDarkTheme()
                                        val redChipSuitColor = if (isDarkTheme) Color(0xFFFF8A80) else PlayingCardRedSuit
                                        FlowRow(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("cb_combo_chips_row"),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            distinctComboOptions.forEachIndexed { idx, comboRefs ->
                                                val isComboActive = selectedTableSlotRefs.toSet() == comboRefs.toSet()
                                                val comboCards = comboRefs.mapNotNull { tableByRef[it]?.card }
                                                val chipDefaultInk = if (isComboActive) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                                                Surface(
                                                    onClick = {
                                                        selectedTableSlotRefs = if (isComboActive) emptyList() else comboRefs
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (isComboActive) {
                                                        ChaharBargSurEmerald
                                                    } else {
                                                        MaterialTheme.colorScheme.secondaryContainer
                                                    },
                                                    border = BorderStroke(
                                                        width = if (isComboActive) 2.dp else 1.dp,
                                                        color = if (isComboActive) SaffronGold else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .semantics(mergeDescendants = true) {}
                                                        .testTag("cb_combo_chip_$idx")
                                                ) {
                                                    val chipTint = ComboHighlightPalette[idx % ComboHighlightPalette.size]
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = chipTint,
                                                            modifier = Modifier.size(8.dp)
                                                        ) {}
                                                        if (isComboActive) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Check,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                        comboCards.forEachIndexed { cardIdx, comboCard ->
                                                            if (cardIdx > 0) {
                                                                Text(
                                                                    text = "+",
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = chipDefaultInk
                                                                )
                                                            }
                                                            val cardChipColor = when {
                                                                isComboActive -> Color.White
                                                                comboCard.suit.isRed -> redChipSuitColor
                                                                else -> chipDefaultInk
                                                            }
                                                            Text(
                                                                text = "${comboCard.rank.faceBadge}${comboCard.suit.symbol}\uFE0E",
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontWeight = FontWeight.Bold,
                                                                color = cardChipColor
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val refs = selectedTableSlotRefs
                                                selectedHandSlotRef = null
                                                selectedTableSlotRefs = emptyList()
                                                onPlayCard(chosen.slotRef, refs)
                                            },
                                            enabled = canCapture,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ChaharBargSurEmerald,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("cb_capture_confirm_button")
                                        ) {
                                            if (canCapture) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            Text(
                                                text = if (chosen.card.rank == PlayingRank.JACK) {
                                                    "جارو با سرباز"
                                                } else {
                                                    "جمع (${PersianDigits.format(selectedTableSlotRefs.size)})"
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                selectedHandSlotRef = null
                                                selectedTableSlotRefs = emptyList()
                                                onPlayCard(chosen.slotRef, emptyList())
                                            },
                                            enabled = canDrop,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("cb_drop_card_button")
                                        ) {
                                            Text(
                                                text = if (hasLegalCaptureOrSweep) "انداختن (غیرفعال)" else "انداختن روی زمین",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                Text(
                                    text = "نوبت بازیکن «${turnPlayerName ?: "دیگر"}» است...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // دست بادبزنی بازیکن بدون برچسب مزاحم روی کارت
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x990A111F)
                    ) {
                        Text(
                            text = "دست شما (${PersianDigits.format(localHand.size)} برگ)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    if (localHand.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "کارت‌های این موج تمام شدند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        val canTapHand = isMyTurn || (isRoubazPhase && !hasExposedRoubazThisWave)
                        FannedCardsRow(
                            items = localHand,
                            cardWidth = handCardW,
                            cardHeight = handCardH,
                            isSelected = { selectedHandSlotRef == it.slotRef },
                            isPlayable = { isMyTurn && cbState.legalCaptureOptionsFor(it.card).isNotEmpty() },
                            modifier = Modifier.testTag("cb_local_hand_row")
                        ) { handIdx, entry ->
                            val isSelected = selectedHandSlotRef == entry.slotRef
                            val hasAnyCapture = isMyTurn && cbState.legalCaptureOptionsFor(entry.card).isNotEmpty()
                            val isHandRevealed = dealController.isLocalCardRevealed(handIdx, localHand.size)

                            StandardPlayingCardFace(
                                card = entry.card,
                                cardWidth = handCardW,
                                cardHeight = handCardH,
                                isSelected = isSelected,
                                isPlayable = hasAnyCapture,
                                isDimmed = selectedHandSlotRef != null && !isSelected,
                                specialTagFa = null,
                                onClick = if (canTapHand) {
                                    {
                                        if (selectedHandSlotRef == entry.slotRef) {
                                            selectedHandSlotRef = null
                                            selectedTableSlotRefs = emptyList()
                                        } else {
                                            selectedHandSlotRef = entry.slotRef
                                            selectedTableSlotRefs = if (isMyTurn) {
                                                val opts = cbState.legalCaptureOptionsFor(entry.card)
                                                if (opts.size == 1) opts.first() else emptyList()
                                            } else {
                                                emptyList()
                                            }
                                        }
                                    }
                                } else null,
                                modifier = Modifier
                                    .graphicsLayer { alpha = if (isHandRevealed) 1f else 0f }
                                    .testTag(
                                        "cb_hand_card_${entry.slotRef.deckEpoch}_${entry.slotRef.slotIndex}"
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
    if (sweepProgress.value < 1f) {
        val t = sweepProgress.value
        val fade = (1f - t).coerceIn(0f, 1f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val startY = size.height * 0.45f
            val endY = if (lastCaptureTowardLocal) {
                size.height * 0.84f
            } else if (lastCaptureTargetBiasX != 0.5f) {
                size.height * 0.46f
            } else {
                size.height * 0.14f
            }
            val targetX = size.width * lastCaptureTargetBiasX
            val x = size.width * 0.5f + (targetX - size.width * 0.5f) * t
            val y = startY + (endY - startY) * t
            val wCard = 38.dp.toPx()
            val hCard = 54.dp.toPx()
            drawRoundRect(
                color = ChaharBargCaptureTeal.copy(alpha = fade * 0.85f),
                topLeft = Offset(x - wCard / 2f, y - hCard / 2f),
                size = Size(wCard, hCard),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawRoundRect(
                color = SaffronGold.copy(alpha = fade * 0.9f),
                topLeft = Offset(x - wCard / 2f, y - hCard / 2f),
                size = Size(wCard, hCard),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    }
    RadialBurstEffectOverlay(
        triggerKey = surTriggerKey,
        colors = listOf(SaffronGold, ChaharBargSurEmerald, PlayingCardIvoryFace)
    )
    TabletopDealingOverlay(controller = dealController, isUnoStyle = false)
    }

    if (showLeaveDialog) {
        ChaharBargLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
private fun ChaharBargOpponentSeatChip(
    pid: PlayerId,
    snapshot: LiveSessionUiSnapshot,
    cbState: ChaharBargMatchState,
    localId: PlayerId,
    compactVertical: Boolean,
    modifier: Modifier = Modifier
) {
    val pName = snapshot.roomState.participants[pid]?.displayName ?: pid.value.take(6)
    val count = cbState.handCountsByPlayer[pid] ?: 0
    val isTurn = cbState.phase == ChaharBargPhase.PLAYING && cbState.currentTurnPlayerId == pid
    val roubaz = cbState.roubazExposedCardsByPlayer[pid]
    val oppTeam = cbState.teamAssignmentsByPlayer[pid]
    val teamTag = if (oppTeam != null) {
        if (oppTeam == cbState.teamAssignmentsByPlayer[localId]) "یار" else "حریف"
    } else null

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isTurn) Color(0xE62E230B) else Color(0xCC0D1528),
        border = BorderStroke(
            width = if (isTurn) 2.dp else 1.dp,
            color = if (isTurn) SaffronGold else Color(0x55FFFFFF)
        ),
        shadowElevation = if (isTurn) 4.dp else 1.dp,
        modifier = modifier
            .activeTurnGlow(isTurn = isTurn, glowColor = SaffronGold, cornerRadius = 14.dp)
            .semantics(mergeDescendants = true) {}
            .testTag("cb_opponent_chip_${pid.value}")
    ) {
        Column(
            horizontalAlignment = if (compactVertical) Alignment.CenterHorizontally else Alignment.Start,
            modifier = Modifier.padding(horizontal = if (compactVertical) 6.dp else 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (compactVertical) {
                PlayerAvatarBadge(
                    avatarToken = snapshot.participantAvatars[pid],
                    displayName = pName,
                    fallbackSeed = pid.value,
                    size = 22.dp,
                    isTurn = isTurn
                )
                FannedMiniatureCardBacks(
                    cardCount = count,
                    isUnoStyle = false
                )
                Text(
                    text = if (teamTag != null) "$pName ($teamTag)" else pName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isTurn) "نوبت | ${PersianDigits.format(count)}" else "${PersianDigits.format(count)} برگ",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isTurn) SaffronGold else Color(0xFFD0D8E8),
                    fontWeight = if (isTurn) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerAvatarBadge(
                        avatarToken = snapshot.participantAvatars[pid],
                        displayName = pName,
                        fallbackSeed = pid.value,
                        size = 24.dp,
                        isTurn = isTurn
                    )
                    FannedMiniatureCardBacks(
                        cardCount = count,
                        isUnoStyle = false
                    )
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = if (teamTag != null) "$pName ($teamTag)" else pName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isTurn) "نوبت | ${PersianDigits.format(count)} برگ" else "${PersianDigits.format(count)} برگ",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isTurn) SaffronGold else Color(0xFFD0D8E8),
                            fontWeight = if (isTurn) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
            if (roubaz != null) {
                val suitColor = if (roubaz.card.suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PlayingCardIvoryFace,
                    border = BorderStroke(1.dp, PlayingCardBackGoldTrim),
                    modifier = Modifier.testTag("cb_roubaz_badge_${pid.value}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = suitColor
                        )
                        Text(
                            text = roubaz.card.shortBadge(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = suitColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
