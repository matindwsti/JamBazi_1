package com.example.ui.chaharbarg

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargTeamId
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.carddeck.FannedCardsRow
import com.example.ui.carddeck.StandardPlayingCardBack
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.carddeck.TabletopOpponentsPerimeter
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.components.LocalCardBackStyle
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.RadialBurstEffectOverlay
import com.example.ui.components.SyncedCountdownPill
import com.example.ui.components.TabletopDealingOverlay
import com.example.ui.components.TabletopDealingPlanner
import com.example.ui.components.activeTurnGlow
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.components.rememberTabletopDealController
import com.example.ui.feedback.JamBaziFeedbackController
import com.example.ui.feedback.JamBaziSoundEffect
import com.example.ui.feedback.LocalJamBaziFeedback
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
import kotlin.math.roundToInt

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

private sealed interface ChaharBargFlightEvent {
    val id: Int
    val actorId: PlayerId

    data class DropCard(
        override val id: Int,
        override val actorId: PlayerId,
        val card: StandardPlayingCard,
        val targetSlotRef: DeckSlotRef,
        val targetIndex: Int,
        val totalTableCards: Int
    ) : ChaharBargFlightEvent

    data class CaptureCards(
        override val id: Int,
        override val actorId: PlayerId,
        val playedCard: StandardPlayingCard,
        val capturedCards: List<Pair<Int, StandardPlayingCard>>,
        val prevTableTotal: Int
    ) : ChaharBargFlightEvent
}

private fun Modifier.verticalRotatedTextLayout(degrees: Float): Modifier =
    this.layout { measurable, constraints ->
        val placeable = measurable.measure(
            Constraints(
                minWidth = 0,
                maxWidth = constraints.maxHeight,
                minHeight = 0,
                maxHeight = constraints.maxWidth
            )
        )
        layout(placeable.height, placeable.width) {
            placeable.placeWithLayer(
                x = (placeable.height - placeable.width) / 2,
                y = (placeable.width - placeable.height) / 2
            ) {
                rotationZ = degrees
            }
        }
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

    // چرخش ترتیب نشستن بر اساس بازیکن محلی: [راست، بالا (یار)، چپ]
    val opponents = remember(cbState.seatOrder, localId) {
        val idx = cbState.seatOrder.indexOf(localId)
        if (idx >= 0) {
            (1 until cbState.seatOrder.size).map { offset ->
                cbState.seatOrder[(idx + offset) % cbState.seatOrder.size]
            }
        } else {
            cbState.seatOrder.filter { it != localId }
        }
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

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current
    val feedback: JamBaziFeedbackController? = LocalJamBaziFeedback.current
    val view = LocalView.current

    // موتور انیمیشن واقعی حرکت کارت بازی‌شده و مکث/جاروی کارت‌های جمع‌شده
    var previousObservedState by remember(cbState.matchId, cbState.handIndex) {
        mutableStateOf<ChaharBargMatchState?>(null)
    }
    var activeFlight by remember(cbState.matchId, cbState.handIndex) {
        mutableStateOf<ChaharBargFlightEvent?>(null)
    }
    var hiddenDropSlotRef by remember(cbState.matchId, cbState.handIndex) {
        mutableStateOf<DeckSlotRef?>(null)
    }
    val flightProgress = remember { Animatable(1f) }

    LaunchedEffect(cbState.turnCounter, cbState.currentWaveIndex, cbState.tableCards, animationsEnabled, animationSpeed) {
        val prev = previousObservedState
        previousObservedState = cbState
        if (prev == null || !animationsEnabled) {
            activeFlight = null
            hiddenDropSlotRef = null
            flightProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (cbState.turnCounter > prev.turnCounter && cbState.currentWaveIndex == prev.currentWaveIndex) {
            val actorId = prev.currentTurnPlayerId ?: localId
            val curRefs = cbState.tableCards.map { it.slotRef }.toSet()
            val removedWithIdx = prev.tableCards.mapIndexedNotNull { idx, sc ->
                if (sc.slotRef !in curRefs) idx to sc.card else null
            }
            if (removedWithIdx.isNotEmpty()) {
                val actorKey = prev.scorerKeyFor(actorId)
                val prevSize = prev.capturedCardsByScorer[actorKey]?.size ?: 0
                val curPile = cbState.capturedCardsByScorer[actorKey].orEmpty()
                val added = if (curPile.size > prevSize) curPile.drop(prevSize) else emptyList()
                val playedCard = added.lastOrNull()
                if (playedCard != null) {
                    activeFlight = ChaharBargFlightEvent.CaptureCards(
                        id = cbState.turnCounter,
                        actorId = actorId,
                        playedCard = playedCard,
                        capturedCards = removedWithIdx,
                        prevTableTotal = prev.tableCards.size
                    )
                    hiddenDropSlotRef = null
                    feedback?.playCue(JamBaziSoundEffect.CARD_FLICK, view = view, strongHaptic = false)
                    flightProgress.snapTo(0f)
                    flightProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = animationSpeed.scaleDurationMs(780),
                            easing = FastOutSlowInEasing
                        )
                    )
                }
            } else if (cbState.tableCards.size == prev.tableCards.size + 1) {
                val droppedSlot = cbState.tableCards.last()
                activeFlight = ChaharBargFlightEvent.DropCard(
                    id = cbState.turnCounter,
                    actorId = actorId,
                    card = droppedSlot.card,
                    targetSlotRef = droppedSlot.slotRef,
                    targetIndex = cbState.tableCards.lastIndex,
                    totalTableCards = cbState.tableCards.size
                )
                hiddenDropSlotRef = droppedSlot.slotRef
                feedback?.playCue(JamBaziSoundEffect.CARD_FLICK, view = view, strongHaptic = false)
                flightProgress.snapTo(0f)
                flightProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = animationSpeed.scaleDurationMs(260),
                        easing = FastOutSlowInEasing
                    )
                )
            }
            activeFlight = null
            hiddenDropSlotRef = null
        }
    }

    var showWaveToast by remember(dealKey) { mutableStateOf(animationsEnabled) }
    LaunchedEffect(dealKey, animationsEnabled, animationSpeed) {
        if (animationsEnabled) {
            showWaveToast = true
            delay(animationSpeed.scaleDurationMs(1050).toLong())
            showWaveToast = false
        } else {
            showWaveToast = false
        }
    }

    val surTriggerKey = cbState.lastSurEvent
        ?.takeIf { it.turnCounter == cbState.turnCounter }
        ?.let { "${it.waveIndex}:${it.turnCounter}:${it.playerId.value}" }

    val isPartnershipFourSeats = opponents.size == 3
    val topOpponents = remember(opponents, isPartnershipFourSeats) {
        if (isPartnershipFourSeats) listOf(opponents[1]) else opponents
    }
    val rightOpponent = if (isPartnershipFourSeats) opponents[0] else null
    val leftOpponent = if (isPartnershipFourSeats) opponents[2] else null

    GameBackdropScaffold(gameId = "chahar_barg") {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            if (activeFlight != null && ev.changes.any { it.pressed && !it.previousPressed }) {
                                activeFlight = null
                                hiddenDropSlotRef = null
                            }
                        }
                    }
                }
                .testTag("chahar_barg_gameplay_screen")
        ) {
            val fullWidth = maxWidth
            val fullHeight = maxHeight
            val isCompactViewport = fullHeight < 500.dp || fullWidth < 340.dp
            val tableCardW = if (isCompactViewport) 50.dp else 66.dp
            val tableCardH = if (isCompactViewport) 72.dp else 94.dp
            val handCardW = if (isCompactViewport) 62.dp else 82.dp
            val handCardH = if (isCompactViewport) 88.dp else 116.dp
            val tableGap = if (isCompactViewport) 6.dp else 8.dp
            val topEstimatedH = if (isCompactViewport) 82.dp else 98.dp
            val handEstimatedH = if (isCompactViewport) 94.dp else 128.dp
            val arenaMinHeight = (fullHeight - topEstimatedH - handEstimatedH)
                .coerceAtLeast(if (isCompactViewport) 170.dp else 280.dp)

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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ۱. نوار گوشه‌های بالا: امتیاز ما (چپ) + یار/حریف بالا (وسط) + امتیاز حریف (راست) بدون هدر اضافی
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            // گوشه چپ بالا: امتیاز ما + نشانگر دایره‌ای سور + موج و چت
                            Column(
                                modifier = Modifier.align(Alignment.TopStart),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    if (cbState.isTeamMode) {
                                        val myTeam = cbState.teamAssignmentsByPlayer[localId] ?: ChaharBargTeamId.TEAM_A
                                        val myScore = cbState.cumulativeScoresByScorer[myTeam.wireCode] ?: 0
                                        val mySurPoints = (cbState.normalSurCountsByScorer[myTeam.wireCode] ?: 0) * 5 +
                                            (cbState.jackSurCountsByScorer[myTeam.wireCode] ?: 0) * 10
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            CornerScorePill(
                                                title = "امتیاز ما",
                                                score = myScore,
                                                isMySide = true,
                                                compact = isCompactViewport,
                                                modifier = Modifier.testTag("cb_team_score_card_${myTeam.wireCode}")
                                            )
                                            if (mySurPoints > 0) {
                                                CornerSurCircleBadge(
                                                    surPoints = mySurPoints,
                                                    modifier = Modifier.testTag("cb_live_sur_badge_${myTeam.wireCode}")
                                                )
                                            }
                                        }
                                    } else {
                                        val myKey = cbState.scorerKeyFor(localId)
                                        val myCum = cbState.cumulativeScoresByScorer[myKey] ?: 0
                                        val mySurPoints = (cbState.normalSurCountsByScorer[myKey] ?: 0) * 5 +
                                            (cbState.jackSurCountsByScorer[myKey] ?: 0) * 10
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            CornerScorePill(
                                                title = "امتیاز شما",
                                                score = myCum,
                                                isMySide = true,
                                                compact = isCompactViewport,
                                                modifier = Modifier.testTag("cb_my_score_badge")
                                            )
                                            if (mySurPoints > 0) {
                                                CornerSurCircleBadge(
                                                    surPoints = mySurPoints,
                                                    modifier = Modifier.testTag("cb_live_sur_badge_$myKey")
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    LocalSessionChatAction.current?.let { chatTrigger ->
                                        Box(
                                            modifier = Modifier.size(32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            chatTrigger()
                                        }
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0x9E070B14),
                                            border = BorderStroke(0.7.dp, Color(0x44D9B25F)),
                                            modifier = Modifier
                                                .semantics(mergeDescendants = true) {}
                                                .testTag("cb_wave_badge")
                                        ) {
                                            Text(
                                                text = "موج ${PersianDigits.format(cbState.currentWaveIndex)}/${PersianDigits.format(cbState.totalWavesInHand)} • ${PersianDigits.format(cbState.remainingDeckCardsCount())}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFF6E7C1),
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (liveRemainingMs != null) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            SyncedCountdownPill(
                                                remainingMs = liveRemainingMs,
                                                urgentThresholdSec = 3,
                                                normalContainerColor = Color(0xBD0D1528),
                                                normalContentColor = Color.White,
                                                unitSuffix = "ث",
                                                shape = RoundedCornerShape(8.dp),
                                                textStyle = MaterialTheme.typography.labelSmall,
                                                iconSizeDp = 12,
                                                testTag = "cb_turn_timer_chip",
                                                modifier = Modifier.semantics(mergeDescendants = true) {}
                                            )
                                        }
                                    }
                                }
                            }

                            // بالا وسط: کارت‌های نیمه‌پیدای یار یا حریف بالا
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = if (topOpponents.size >= 2) 44.dp else 0.dp)
                                ) {
                                    TabletopOpponentsPerimeter(
                                        opponentCount = topOpponents.size,
                                        modifier = Modifier.testTag("cb_opponents_strip")
                                    ) { idx, seatMod ->
                                        ChaharBargOpponentSeatChip(
                                            pid = topOpponents[idx],
                                            snapshot = snapshot,
                                            cbState = cbState,
                                            localId = localId,
                                            compactVertical = false,
                                            modifier = seatMod
                                        )
                                    }
                                }
                            }

                            // گوشه راست بالا: امتیاز حریف + نشانگر سور + آیکن‌های ظریف پایان/خروج
                            Column(
                                modifier = Modifier.align(Alignment.TopEnd),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    if (cbState.isTeamMode) {
                                        val myTeam = cbState.teamAssignmentsByPlayer[localId] ?: ChaharBargTeamId.TEAM_A
                                        val oppTeam = if (myTeam == ChaharBargTeamId.TEAM_A) {
                                            ChaharBargTeamId.TEAM_B
                                        } else {
                                            ChaharBargTeamId.TEAM_A
                                        }
                                        val oppScore = cbState.cumulativeScoresByScorer[oppTeam.wireCode] ?: 0
                                        val oppSurPoints = (cbState.normalSurCountsByScorer[oppTeam.wireCode] ?: 0) * 5 +
                                            (cbState.jackSurCountsByScorer[oppTeam.wireCode] ?: 0) * 10
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (oppSurPoints > 0) {
                                                CornerSurCircleBadge(
                                                    surPoints = oppSurPoints,
                                                    modifier = Modifier.testTag("cb_live_sur_badge_${oppTeam.wireCode}")
                                                )
                                            }
                                            CornerScorePill(
                                                title = "امتیاز حریف",
                                                score = oppScore,
                                                isMySide = false,
                                                compact = isCompactViewport,
                                                modifier = Modifier.testTag("cb_team_score_card_${oppTeam.wireCode}")
                                            )
                                        }
                                    } else if (opponents.isNotEmpty()) {
                                        val primaryOppId = opponents.first()
                                        val oppKey = cbState.scorerKeyFor(primaryOppId)
                                        val oppScore = cbState.cumulativeScoresByScorer[oppKey] ?: 0
                                        val oppSurPoints = (cbState.normalSurCountsByScorer[oppKey] ?: 0) * 5 +
                                            (cbState.jackSurCountsByScorer[oppKey] ?: 0) * 10
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (oppSurPoints > 0) {
                                                CornerSurCircleBadge(
                                                    surPoints = oppSurPoints,
                                                    modifier = Modifier.testTag("cb_live_sur_badge_$oppKey")
                                                )
                                            }
                                            CornerScorePill(
                                                title = "امتیاز حریف",
                                                score = oppScore,
                                                isMySide = false,
                                                compact = isCompactViewport
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (room.activeVote == null) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0x8A070B14),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            IconButton(
                                                onClick = onProposeEarlyTermination,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .testTag("cb_early_termination_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Flag,
                                                    contentDescription = "پیشنهاد پایان زودهنگام بازی",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0x8A070B14),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        IconButton(
                                            onClick = { showLeaveDialog = true },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .testTag("cb_leave_room_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                                contentDescription = "خروج از اتاق",
                                                tint = Color(0xFFFF8A80),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (room.activeVote?.isOpen == true) {
                    Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)) {
                        ChaharBargEarlyTerminationBanner(
                            vote = room.activeVote,
                            localPlayerId = localId,
                            onVote = onCastEarlyTerminationVote
                        )
                    }
                }

                if (cbState.dealerUnavailable) {
                    Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)) {
                        ErrorMessageCard(
                            message = "پخش‌کننده کارت‌ها از اتاق خارج شده است؛ در حال بستن ایمن بازی...",
                            testTag = "cb_dealer_unavailable_banner"
                        )
                    }
                } else if (!errorFa.isNullOrBlank()) {
                    Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)) {
                        ErrorMessageCard(
                            message = errorFa,
                            testTag = "cb_error_banner"
                        )
                    }
                }

                // ۲. عرصه باز فرش ایرانی + بازیکنان لبه چپ/راست + شبکه ۴ستونی ثابت وسط زمین
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = arenaMinHeight)
                        .testTag("cb_table_arena")
                ) {
                    if (isPartnershipFourSeats && leftOpponent != null && rightOpponent != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .matchParentSize()
                                    .zIndex(2f)
                            ) {
                                ChaharBargSideOpponentSeat(
                                    pid = leftOpponent,
                                    snapshot = snapshot,
                                    cbState = cbState,
                                    localId = localId,
                                    isLeftEdge = true,
                                    modifier = Modifier.align(Alignment.CenterStart)
                                )
                                ChaharBargSideOpponentSeat(
                                    pid = rightOpponent,
                                    snapshot = snapshot,
                                    cbState = cbState,
                                    localId = localId,
                                    isLeftEdge = false,
                                    modifier = Modifier.align(Alignment.CenterEnd)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isPartnershipFourSeats) 34.dp else 10.dp,
                                vertical = 6.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (showWaveToast) {
                            val dealerName = cbState.dealerPlayerId?.let {
                                room.participants[it]?.displayName
                            }
                            val toastLabel = when {
                                cbState.handIndex == 1 && cbState.currentWaveIndex == 1 && cbState.turnCounter <= 1 && !dealerName.isNullOrBlank() ->
                                    "قرعه‌کشی شروع: پخش با $dealerName"
                                cbState.currentWaveIndex == 1 && cbState.turnCounter <= 1 ->
                                    "دست ${PersianDigits.format(cbState.handIndex)}"
                                else ->
                                    "موج ${PersianDigits.format(cbState.currentWaveIndex)} از ${PersianDigits.format(cbState.totalWavesInHand)}"
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xBD080D18),
                                border = BorderStroke(0.9.dp, SaffronGold.copy(alpha = 0.7f)),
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
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = if (surEvent.isJackSur) SaffronGoldInkFallback else PlayingCardIvoryFace
                                    )
                                    Text(
                                        text = if (surEvent.isJackSur) {
                                            "سور سرباز! +۱۰ برای $surName"
                                        } else {
                                            "سور! +۵ برای $surName"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Black,
                                        color = if (surEvent.isJackSur) SaffronGoldInkFallback else PlayingCardIvoryFace,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // شبکه ۴ستونی ثابت کارت‌های زمین (اضافه شدن کارت پنجم ردیف اول را جابه‌جا نمی‌کند)
                        if (cbState.tableCards.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x8A070B14),
                                border = BorderStroke(0.8.dp, Color(0x3DFFFFFF)),
                                modifier = Modifier.testTag("cb_empty_table_badge")
                            ) {
                                Text(
                                    text = "زمین خالی است",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFF0F4FA),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        } else {
                            val rows = cbState.tableCards.chunked(4)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cb_table_cards_row"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(tableGap)
                            ) {
                                rows.forEachIndexed { rowIdx, rowCards ->
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(tableGap, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            rowCards.forEachIndexed { colIdx, slotCard ->
                                                val tableIdx = rowIdx * 4 + colIdx
                                                val isChosen = slotCard.slotRef in selectedTableSlotRefs
                                                val isCandidate = slotCard.slotRef in validTableCandidates
                                                val isJackLock = selectedHandEntry?.card?.rank == PlayingRank.JACK
                                                val isTableRevealed = dealController.isTableCardRevealed(tableIdx) &&
                                                    slotCard.slotRef != hiddenDropSlotRef

                                                val matchingComboIndices = if (
                                                    isMyTurn &&
                                                    selectedHandEntry != null &&
                                                    distinctComboOptions.size > 1 &&
                                                    !isJackLock
                                                ) {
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
                                                            } else {
                                                                null
                                                            }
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
                                                    } else {
                                                        null
                                                    },
                                                    modifier = Modifier
                                                        .graphicsLayer { alpha = if (isTableRevealed) 1f else 0f }
                                                        .testTag(
                                                            "cb_table_card_${slotCard.slotRef.deckEpoch}_${slotCard.slotRef.slotIndex}"
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ۳. نوار اقدام زمینه‌ای (فقط هنگام انتخاب کارت توسط بازیکن یا فاز روباز — در حالت عادی کاملاً پنهان!)
                val showContextualActionBar = isWavePending ||
                    isRoubazPhase ||
                    (isMyTurn && selectedHandEntry != null)

                if (showContextualActionBar) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xD60B101C),
                        border = BorderStroke(0.9.dp, Color(0x4DFFFFFF)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("cb_action_bar")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when {
                                isWavePending -> {
                                    Text(
                                        text = "در حال پخش موج بعدی (۴ کارت برای هر بازیکن)...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SaffronGold,
                                        modifier = Modifier.testTag("cb_wave_dealing_notice")
                                    )
                                }
                                isRoubazPhase -> {
                                    val chosen = selectedHandEntry
                                    val exposedCount = cbState.roubazExposedCardsByPlayer.size
                                    val totalNeeded = cbState.activePlayerIds.size
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = when {
                                                hasExposedRoubazThisWave ->
                                                    "کارت روباز ثبت شد؛ منتظر بقیه (${PersianDigits.format(exposedCount)}/${PersianDigits.format(totalNeeded)})..."
                                                chosen != null ->
                                                    "روباز: ${chosen.card.displayTitleFa()}"
                                                else ->
                                                    "چهاربرگ روباز: ۱ کارت انتخاب کنید (${PersianDigits.format(exposedCount)}/${PersianDigits.format(totalNeeded)})"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("cb_roubaz_prompt_banner"),
                                            maxLines = 2,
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
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SaffronGold,
                                                contentColor = SaffronGoldInkFallback
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .testTag("cb_confirm_roubaz_button")
                                        ) {
                                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("رو کردن کارت", maxLines = 1)
                                        }
                                    }
                                }
                                isMyTurn && selectedHandEntry != null -> {
                                    val chosen = selectedHandEntry
                                    val canCapture = selectedTableSlotRefs.isNotEmpty() &&
                                        cbState.isCaptureSubsetValid(chosen.card, selectedTableSlotRefs)
                                    val hasLegalCaptureOrSweep = legalCaptureOptions.isNotEmpty()
                                    val canDrop = cbState.canDropCard(chosen.card) && !hasLegalCaptureOrSweep

                                    val selectedCards = selectedTableSlotRefs.mapNotNull { tableByRef[it]?.card }
                                    val liveStatusText = when (chosen.card.rank) {
                                        PlayingRank.JACK -> if (hasLegalCaptureOrSweep) {
                                            "جارو با سرباز: جمع ${PersianDigits.format(selectedTableSlotRefs.size)} برگ غیرتصویری ✓"
                                        } else {
                                            "سرباز — کارتی برای جارو نیست (انداختن مجاز است)"
                                        }
                                        PlayingRank.QUEEN, PlayingRank.KING -> when {
                                            canCapture -> "جمع همتای ${chosen.card.rank.titleFa} ✓"
                                            hasLegalCaptureOrSweep -> "یک ${chosen.card.rank.titleFa} روی زمین انتخاب کنید"
                                            else -> "همتای ${chosen.card.rank.titleFa} روی زمین نیست — می‌توانید بیندازید"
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
                                                "روی کارت‌های رنگیِ زمین یا گزینه‌های زیر بزنید"
                                            } else {
                                                "ترکیبی به ۱۱ نمی‌رسد — کارت را روی زمین بیندازید"
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = when {
                                            canCapture -> ChaharBargSurEmerald.copy(alpha = 0.28f)
                                            hasLegalCaptureOrSweep -> SaffronGold.copy(alpha = 0.22f)
                                            else -> Color(0x661C2436)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (canCapture) CardSelectionEmerald else Color(0x44FFFFFF)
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
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }

                                    if (distinctComboOptions.size > 1) {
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
                                                val chipDefaultInk = Color.White
                                                Surface(
                                                    onClick = {
                                                        selectedTableSlotRefs = if (isComboActive) emptyList() else comboRefs
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (isComboActive) ChaharBargSurEmerald else Color(0xCC161F30),
                                                    border = BorderStroke(
                                                        width = if (isComboActive) 1.8.dp else 1.dp,
                                                        color = if (isComboActive) SaffronGold else Color(0x55FFFFFF)
                                                    ),
                                                    modifier = Modifier
                                                        .heightIn(min = 44.dp)
                                                        .semantics(mergeDescendants = true) {}
                                                        .testTag("cb_combo_chip_$idx")
                                                ) {
                                                    val chipTint = ComboHighlightPalette[idx % ComboHighlightPalette.size]
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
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
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                        }
                                                        comboCards.forEachIndexed { cardIdx, comboCard ->
                                                            if (cardIdx > 0) {
                                                                Text(
                                                                    text = "+",
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = chipDefaultInk
                                                                )
                                                            }
                                                            val cardChipColor = when {
                                                                isComboActive -> Color.White
                                                                comboCard.suit.isRed -> Color(0xFFFF8A80)
                                                                else -> Color.White
                                                            }
                                                            Text(
                                                                text = "${comboCard.rank.faceBadge}${comboCard.suit.symbol}\uFE0E",
                                                                style = MaterialTheme.typography.labelMedium,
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
                                                .heightIn(min = 44.dp)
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
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = Color.White,
                                                disabledContentColor = Color(0x88CCCCCC)
                                            ),
                                            border = BorderStroke(
                                                1.dp,
                                                if (canDrop) Color(0xAAFFFFFF) else Color(0x44FFFFFF)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 44.dp)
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
                        }
                    }
                }

                // ۴. بادبزن بزرگ کارت‌های بازیکن محلی چسبیده به پایین صفحه (چپ‌به‌راست مثل دست واقعی پاسور)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = if (isCompactViewport) 2.dp else 4.dp,
                            bottom = if (isCompactViewport) 4.dp else 10.dp
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (localHand.isEmpty()) {
                        Spacer(
                            modifier = Modifier
                                .height(handCardH * 0.4f)
                                .testTag("cb_local_hand_row")
                        )
                    } else {
                        val canTapHand = isMyTurn || (isRoubazPhase && !hasExposedRoubazThisWave)
                        FannedCardsRow(
                            items = localHand,
                            cardWidth = handCardW,
                            cardHeight = handCardH,
                            maxStepFraction = 0.72f,
                            maxFanAngleDeg = 6.5f,
                            forceLtrFan = true,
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
                                } else {
                                    null
                                },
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

            // ۵. لایه پرواز واقعی کارت از صندلی به خانه زمین + مکث جمع + جارو به لبه برنده
            ChaharBargCardFlightOverlay(
                event = activeFlight,
                progress = flightProgress.value,
                localId = localId,
                opponents = opponents,
                tableCardW = tableCardW,
                tableCardH = tableCardH,
                tableGap = tableGap
            )

            RadialBurstEffectOverlay(
                triggerKey = surTriggerKey,
                colors = listOf(SaffronGold, ChaharBargSurEmerald, PlayingCardIvoryFace)
            )
            TabletopDealingOverlay(
                controller = dealController,
                isUnoStyle = false,
                peripheralSideSeats = true
            )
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
private fun ChaharBargCardFlightOverlay(
    event: ChaharBargFlightEvent?,
    progress: Float,
    localId: PlayerId,
    opponents: List<PlayerId>,
    tableCardW: Dp,
    tableCardH: Dp,
    tableGap: Dp
) {
    if (event == null || progress >= 1f) return
    val density = LocalDensity.current

    fun actorAnchorNorm(actorId: PlayerId): Offset {
        if (actorId == localId) return Offset(0.50f, 0.87f)
        val idx = opponents.indexOf(actorId)
        return when {
            opponents.size == 3 && idx == 0 -> Offset(0.94f, 0.48f)
            opponents.size == 3 && idx == 1 -> Offset(0.50f, 0.05f)
            opponents.size == 3 && idx == 2 -> Offset(0.06f, 0.48f)
            else -> Offset(0.50f, 0.05f)
        }
    }

    fun slotCenterPx(index: Int, total: Int, wPx: Float, hPx: Float, cardWPx: Float, cardHPx: Float, gapPx: Float): Offset {
        val totalSafe = total.coerceAtLeast(1)
        val row = index / 4
        val col = index % 4
        val totalRows = ((totalSafe - 1) / 4) + 1
        val colsInRow = if (row == totalRows - 1) ((totalSafe - 1) % 4) + 1 else 4
        val x = wPx * 0.50f + (col - (colsInRow - 1) * 0.5f) * (cardWPx + gapPx)
        val y = hPx * 0.46f + (row - (totalRows - 1) * 0.5f) * (cardHPx + gapPx)
        return Offset(x, y)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val cardWPx = with(density) { tableCardW.toPx() }
        val cardHPx = with(density) { tableCardH.toPx() }
        val gapPx = with(density) { tableGap.toPx() }
        val halfW = cardWPx * 0.5f
        val halfH = cardHPx * 0.5f

        val actorNorm = actorAnchorNorm(event.actorId)
        val origin = Offset(wPx * actorNorm.x, hPx * actorNorm.y)

        when (event) {
            is ChaharBargFlightEvent.DropCard -> {
                val target = slotCenterPx(event.targetIndex, event.totalTableCards, wPx, hPx, cardWPx, cardHPx, gapPx)
                val eased = 1f - (1f - progress) * (1f - progress)
                val pos = Offset(
                    x = origin.x + (target.x - origin.x) * eased,
                    y = origin.y + (target.y - origin.y) * eased - kotlin.math.sin(eased * kotlin.math.PI).toFloat() * hPx * 0.04f
                )
                StandardPlayingCardFace(
                    card = event.card,
                    cardWidth = tableCardW,
                    cardHeight = tableCardH,
                    isPlayable = true,
                    modifier = Modifier
                        .absoluteOffset {
                            IntOffset((pos.x - halfW).roundToInt(), (pos.y - halfH).roundToInt())
                        }
                        .graphicsLayer { rotationZ = (1f - eased) * 10f }
                )
            }
            is ChaharBargFlightEvent.CaptureCards -> {
                val capturedCenters = event.capturedCards.map { (idx, _) ->
                    slotCenterPx(idx, event.prevTableTotal, wPx, hPx, cardWPx, cardHPx, gapPx)
                }
                val centroid = if (capturedCenters.isNotEmpty()) {
                    Offset(
                        x = capturedCenters.map { it.x }.average().toFloat(),
                        y = capturedCenters.map { it.y }.average().toFloat()
                    )
                } else {
                    Offset(wPx * 0.5f, hPx * 0.46f)
                }
                val playedRestPos = Offset(centroid.x + cardWPx * 0.24f, centroid.y + cardHPx * 0.24f)

                val flyInEnd = 0.28f
                val sweepStart = 0.64f
                val sweepT = if (progress > sweepStart) {
                    val raw = ((progress - sweepStart) / (1f - sweepStart)).coerceIn(0f, 1f)
                    raw * raw * (3f - 2f * raw)
                } else {
                    0f
                }
                val fadeAlpha = if (progress > sweepStart) (1f - sweepT * 0.78f).coerceIn(0.22f, 1f) else 1f
                val highlightScale = if (progress in flyInEnd..sweepStart) 1.05f else 1f

                // کارت‌های جدول در حال جمع شدن (با درخشش کوتاه قبل از پرواز)
                event.capturedCards.forEachIndexed { idx, (_, capCard) ->
                    val startSlot = capturedCenters[idx]
                    val curPos = Offset(
                        x = startSlot.x + (origin.x - startSlot.x) * sweepT,
                        y = startSlot.y + (origin.y - startSlot.y) * sweepT
                    )
                    StandardPlayingCardFace(
                        card = capCard,
                        cardWidth = tableCardW,
                        cardHeight = tableCardH,
                        highlightTint = ChaharBargSurEmerald,
                        isSelected = true,
                        modifier = Modifier
                            .absoluteOffset {
                                IntOffset((curPos.x - halfW).roundToInt(), (curPos.y - halfH).roundToInt())
                            }
                            .graphicsLayer {
                                scaleX = highlightScale
                                scaleY = highlightScale
                                alpha = fadeAlpha
                            }
                    )
                }

                // کارت بازی‌شده: ابتدا از صندلی به میز پرواز کرده، لحظه‌ای مکث می‌کند و سپس همراه جمع‌شدنی‌ها برمی‌گردد
                val playedPos = when {
                    progress < flyInEnd -> {
                        val t = (progress / flyInEnd).coerceIn(0f, 1f)
                        val eased = 1f - (1f - t) * (1f - t)
                        Offset(
                            x = origin.x + (playedRestPos.x - origin.x) * eased,
                            y = origin.y + (playedRestPos.y - origin.y) * eased
                        )
                    }
                    progress <= sweepStart -> playedRestPos
                    else -> Offset(
                        x = playedRestPos.x + (origin.x - playedRestPos.x) * sweepT,
                        y = playedRestPos.y + (origin.y - playedRestPos.y) * sweepT
                    )
                }
                StandardPlayingCardFace(
                    card = event.playedCard,
                    cardWidth = tableCardW,
                    cardHeight = tableCardH,
                    highlightTint = SaffronGold,
                    isPlayable = true,
                    modifier = Modifier
                        .absoluteOffset {
                            IntOffset((playedPos.x - halfW).roundToInt(), (playedPos.y - halfH).roundToInt())
                        }
                        .graphicsLayer {
                            scaleX = highlightScale
                            scaleY = highlightScale
                            alpha = fadeAlpha
                            rotationZ = if (progress < flyInEnd) (1f - progress / flyInEnd) * 12f else 6f
                        }
                )
            }
        }
    }
}

@Composable
private fun CornerScorePill(
    title: String,
    score: Int,
    isMySide: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0x9E070B14),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (isMySide) Color(0x70FFFFFF) else Color(0x4DFFFFFF)
        ),
        modifier = modifier.semantics(mergeDescendants = true) {}
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 4.dp else 5.dp
            )
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 10.sp else 11.sp),
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF3F6FC),
                maxLines = 1
            )
            Text(
                text = PersianDigits.format(score),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = if (compact) 13.sp else 15.sp),
                fontWeight = FontWeight.Black,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CornerSurCircleBadge(
    surPoints: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color(0xEB070B14),
        border = BorderStroke(1.2.dp, SaffronGold),
        modifier = modifier.size(26.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = PersianDigits.format(surPoints),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Black,
                color = SaffronGold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChaharBargSideOpponentSeat(
    pid: PlayerId,
    snapshot: LiveSessionUiSnapshot,
    cbState: ChaharBargMatchState,
    localId: PlayerId,
    isLeftEdge: Boolean,
    modifier: Modifier = Modifier
) {
    val room = snapshot.roomState
    val pName = room.participants[pid]?.displayName ?: pid.value.take(6)
    val count = cbState.handCountsByPlayer[pid] ?: 0
    val isTurn = cbState.phase == ChaharBargPhase.PLAYING && cbState.currentTurnPlayerId == pid
    val roubaz = cbState.roubazExposedCardsByPlayer[pid]
    val backStyle = LocalCardBackStyle.current
    val visibleCount = count.coerceIn(0, 4)

    Column(
        modifier = modifier,
        horizontalAlignment = if (isLeftEdge) Alignment.Start else Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .clipToBounds(),
            contentAlignment = if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd
        ) {
            // پشت کارت‌های نیمه‌پیدا که از لبه کناری میز بیرون زده‌اند
            if (visibleCount > 0) {
                Column(
                    verticalArrangement = Arrangement.spacedBy((-18).dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset(x = if (isLeftEdge) (-2).dp else 2.dp)
                ) {
                    repeat(visibleCount) {
                        Box(
                            modifier = Modifier
                                .size(width = 32.dp, height = 22.dp)
                                .graphicsLayer { rotationZ = if (isLeftEdge) 90f else -90f }
                        ) {
                            StandardPlayingCardBack(
                                cardWidth = 22.dp,
                                cardHeight = 32.dp,
                                backStyle = backStyle
                            )
                        }
                    }
                }
            }

            // نوار باریک نام بازیکن چسبیده به لبه کناری
            Surface(
                shape = RoundedCornerShape(
                    topStart = if (isLeftEdge) 0.dp else 8.dp,
                    bottomStart = if (isLeftEdge) 0.dp else 8.dp,
                    topEnd = if (isLeftEdge) 8.dp else 0.dp,
                    bottomEnd = if (isLeftEdge) 8.dp else 0.dp
                ),
                color = if (isTurn) Color(0xEB2E230B) else Color(0xBD070B14),
                border = BorderStroke(
                    width = if (isTurn) 1.6.dp else 0.8.dp,
                    color = if (isTurn) SaffronGold else Color(0x55FFFFFF)
                ),
                modifier = Modifier
                    .align(if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd)
                    .activeTurnGlow(isTurn = isTurn, glowColor = SaffronGold, cornerRadius = 8.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$pName، ${PersianDigits.format(count)} برگ" +
                            if (isTurn) "، نوبت" else ""
                    }
                    .testTag("cb_opponent_chip_${pid.value}")
            ) {
                Text(
                    text = pName,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (isTurn) SaffronGold else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 3.dp, vertical = 6.dp)
                        .verticalRotatedTextLayout(if (isLeftEdge) -90f else 90f)
                        .widthIn(min = 44.dp, max = 92.dp)
                )
            }
        }

        if (roubaz != null) {
            val suitColor = if (roubaz.card.suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = PlayingCardIvoryFace,
                border = BorderStroke(1.dp, PlayingCardBackGoldTrim),
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .testTag("cb_roubaz_badge_${pid.value}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(10.dp),
                        tint = suitColor
                    )
                    Text(
                        text = roubaz.card.shortBadge(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = suitColor,
                        maxLines = 1
                    )
                }
            }
        }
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
    val isPartner = oppTeam != null && oppTeam == cbState.teamAssignmentsByPlayer[localId]
    val backStyle = LocalCardBackStyle.current
    val visibleBacks = count.coerceIn(0, 4)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            if (visibleBacks > 0) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-10).dp),
                        modifier = Modifier
                            .padding(bottom = 10.dp)
                            .height(24.dp)
                            .clipToBounds()
                    ) {
                        repeat(visibleBacks) {
                            Box(modifier = Modifier.offset(y = (-12).dp)) {
                                StandardPlayingCardBack(
                                    cardWidth = 26.dp,
                                    cardHeight = 36.dp,
                                    backStyle = backStyle
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (isTurn) Color(0xEB2E230B) else Color(0xBD070B14),
                border = BorderStroke(
                    width = if (isTurn) 1.6.dp else 0.8.dp,
                    color = if (isTurn) SaffronGold else Color(0x55FFFFFF)
                ),
                modifier = Modifier
                    .activeTurnGlow(isTurn = isTurn, glowColor = SaffronGold, cornerRadius = 7.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$pName، ${PersianDigits.format(count)} برگ" +
                            if (isTurn) "، نوبت" else ""
                    }
                    .testTag("cb_opponent_chip_${pid.value}")
            ) {
                Text(
                    text = if (isPartner) "$pName (یار)" else pName,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compactVertical) 10.sp else 11.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (isTurn) SaffronGold else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        if (roubaz != null) {
            val suitColor = if (roubaz.card.suit.isRed) PlayingCardRedSuit else PlayingCardBlackSuit
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = PlayingCardIvoryFace,
                border = BorderStroke(1.dp, PlayingCardBackGoldTrim),
                modifier = Modifier.testTag("cb_roubaz_badge_${pid.value}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(11.dp),
                        tint = suitColor
                    )
                    Text(
                        text = roubaz.card.shortBadge(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = suitColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
