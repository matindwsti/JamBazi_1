package com.example.ui.mensch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.mensch.MenschColor
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschMatchState
import com.example.game.mensch.MenschMoveEvent
import com.example.game.mensch.MenschPhase
import com.example.game.mensch.MenschRules
import com.example.game.mensch.PawnPosition
import com.example.governance.PlayerId
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.carddeck.shortTabletopPlayerName
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.GameAtmosphereOverlay
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.GameTableAtmosphere
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.TabletopEmoteOverlayLayer
import com.example.ui.components.TabletopEmoteTriggerButton
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.session.LocalInGameUtilityHudActions
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.SaffronGold
import kotlin.math.roundToInt

/**
 * مختصات شبکه ۱۱×۱۱ برای ۴۰ خانه مسیر بیرونی منچ (ساعتگرد از خانه شروع قرمز ۰).
 */
private val MENSCH_TRACK_COORDS: List<Pair<Float, Float>> = listOf(
    0.5f to 4.5f, 1.5f to 4.5f, 2.5f to 4.5f, 3.5f to 4.5f, 4.5f to 4.5f, // 0..4 (Red Entry = 0)
    4.5f to 3.5f, 4.5f to 2.5f, 4.5f to 1.5f, 4.5f to 0.5f, 5.5f to 0.5f, // 5..9
    6.5f to 0.5f, 6.5f to 1.5f, 6.5f to 2.5f, 6.5f to 3.5f, 6.5f to 4.5f, // 10..14 (Blue Entry = 10)
    7.5f to 4.5f, 8.5f to 4.5f, 9.5f to 4.5f, 10.5f to 4.5f, 10.5f to 5.5f, // 15..19
    10.5f to 6.5f, 9.5f to 6.5f, 8.5f to 6.5f, 7.5f to 6.5f, 6.5f to 6.5f, // 20..24 (Green Entry = 20)
    6.5f to 7.5f, 6.5f to 8.5f, 6.5f to 9.5f, 6.5f to 10.5f, 5.5f to 10.5f, // 25..29
    4.5f to 10.5f, 4.5f to 9.5f, 4.5f to 8.5f, 4.5f to 7.5f, 4.5f to 6.5f, // 30..34 (Yellow Entry = 30)
    3.5f to 6.5f, 2.5f to 6.5f, 1.5f to 6.5f, 0.5f to 6.5f, 0.5f to 5.5f  // 35..39
)

private val HOME_YARD_SLOTS: Map<MenschColor, List<Pair<Float, Float>>> = mapOf(
    MenschColor.RED to listOf(1.15f to 1.15f, 2.85f to 1.15f, 1.15f to 2.85f, 2.85f to 2.85f),
    MenschColor.BLUE to listOf(8.15f to 1.15f, 9.85f to 1.15f, 8.15f to 2.85f, 9.85f to 2.85f),
    MenschColor.GREEN to listOf(8.15f to 8.15f, 9.85f to 8.15f, 8.15f to 9.85f, 9.85f to 9.85f),
    MenschColor.YELLOW to listOf(1.15f to 8.15f, 2.85f to 8.15f, 1.15f to 9.85f, 2.85f to 9.85f)
)

private val FINISH_LANE_COORDS: Map<MenschColor, List<Pair<Float, Float>>> = mapOf(
    MenschColor.RED to listOf(1.5f to 5.5f, 2.5f to 5.5f, 3.5f to 5.5f, 4.5f to 5.5f),
    MenschColor.BLUE to listOf(5.5f to 1.5f, 5.5f to 2.5f, 5.5f to 3.5f, 5.5f to 4.5f),
    MenschColor.GREEN to listOf(9.5f to 5.5f, 8.5f to 5.5f, 7.5f to 5.5f, 6.5f to 5.5f),
    MenschColor.YELLOW to listOf(5.5f to 9.5f, 5.5f to 8.5f, 5.5f to 7.5f, 5.5f to 6.5f)
)

private fun menschColorPrimary(color: MenschColor): Color = when (color) {
    MenschColor.RED -> Color(0xFFD62839)
    MenschColor.BLUE -> Color(0xFF2563EB)
    MenschColor.GREEN -> Color(0xFF16A34A)
    MenschColor.YELLOW -> Color(0xFFEAB308)
}

private fun menschColorDark(color: MenschColor): Color = when (color) {
    MenschColor.RED -> Color(0xFF8C1420)
    MenschColor.BLUE -> Color(0xFF163D99)
    MenschColor.GREEN -> Color(0xFF0E6430)
    MenschColor.YELLOW -> Color(0xFF9C7204)
}

private fun gridCoordForPosition(
    color: MenschColor,
    pawnIndex: Int,
    pos: PawnPosition
): Pair<Float, Float> = when (pos) {
    PawnPosition.HomeBase -> HOME_YARD_SLOTS.getValue(color)[pawnIndex.coerceIn(0, 3)]
    is PawnPosition.Track -> {
        val globalIdx = MenschRules.globalTrackIndex(color.entryTrackIndex, pos.stepsFromEntry)
        MENSCH_TRACK_COORDS[globalIdx]
    }
    is PawnPosition.FinishLane -> FINISH_LANE_COORDS.getValue(color)[pos.slot.coerceIn(0, 3)]
}

private fun buildStepCoordinatesPath(
    color: MenschColor,
    pawnIndex: Int,
    fromPos: PawnPosition,
    toPos: PawnPosition
): List<Pair<Float, Float>> {
    val coords = mutableListOf<Pair<Float, Float>>()
    coords += gridCoordForPosition(color, pawnIndex, fromPos)
    when (fromPos) {
        PawnPosition.HomeBase -> {
            coords += gridCoordForPosition(color, pawnIndex, toPos)
        }
        is PawnPosition.Track -> {
            val endSteps = when (toPos) {
                is PawnPosition.Track -> toPos.stepsFromEntry
                is PawnPosition.FinishLane -> MenschConstants.TRACK_SIZE + toPos.slot
                PawnPosition.HomeBase -> fromPos.stepsFromEntry
            }
            for (s in (fromPos.stepsFromEntry + 1)..endSteps) {
                val intermediate = if (s < MenschConstants.TRACK_SIZE) {
                    PawnPosition.Track(s)
                } else {
                    PawnPosition.FinishLane(s - MenschConstants.TRACK_SIZE)
                }
                coords += gridCoordForPosition(color, pawnIndex, intermediate)
            }
        }
        is PawnPosition.FinishLane -> {
            if (toPos is PawnPosition.FinishLane) {
                for (slot in (fromPos.slot + 1)..toPos.slot) {
                    coords += gridCoordForPosition(color, pawnIndex, PawnPosition.FinishLane(slot))
                }
            } else {
                coords += gridCoordForPosition(color, pawnIndex, toPos)
            }
        }
    }
    return coords
}

/**
 * صفحه گیم‌پلی تمام‌صفحه و قفل‌شده (بدون اسکرول عمودی) بازی کلاسیک «منچ».
 */
@Composable
fun MenschGameplayScreen(
    snapshot: LiveSessionUiSnapshot,
    menschState: MenschMatchState,
    onRollDice: () -> Unit,
    onMovePawn: (Int) -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var isEmoteStripOpen by remember { mutableStateOf(false) }
    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current

    BackHandler { showLeaveDialog = true }

    val localId = snapshot.localPlayerId
    val isLocalTurn = menschState.currentTurnPlayerId == localId
    val canLocalRoll = isLocalTurn && menschState.phase == MenschPhase.AWAITING_ROLL
    val canLocalMove = isLocalTurn && menschState.phase == MenschPhase.AWAITING_MOVE

    val playerByColor = remember(menschState.colorByPlayer) {
        menschState.colorByPlayer.entries.associate { (pid, color) -> color to pid }
    }

    val turnTimeLimitMs = menschState.config.turnTimeLimitMs
    val fallbackRemainingMs = turnTimeLimitMs?.let { limitMs ->
        val startedAt = menschState.turnStartedAtLogicalMs
        if (startedAt == null) limitMs
        else (limitMs - (snapshot.currentMonotonicMs - startedAt).coerceAtLeast(0L)).coerceAtLeast(0L)
    }
    val baseRemainingMs = if (turnTimeLimitMs != null) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.MENSCH_TURN] ?: fallbackRemainingMs
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "mensch:${snapshot.roomState.roomId?.value}:${snapshot.roomState.completedMatchCount}:${menschState.turnSequenceNumber}:${menschState.turnStartedAtLogicalMs}",
        baseRemainingMs = baseRemainingMs,
        isActive = turnTimeLimitMs != null && menschState.phase != MenschPhase.MATCH_OVER
    )

    // انیمیشن گام‌به‌گام حرکت مهره روی صفحه (محدود با Animatable، بدون rememberInfiniteTransition)
    val lastEvt = menschState.lastMoveEvent
    val movingPawnStepProgress = remember { Animatable(1f) }
    val movingPawnPath = remember(lastEvt?.eventSeq) {
        val evt = lastEvt
        if (evt != null && evt.pawnIndex != null && evt.fromPos != null && evt.toPos != null) {
            val actorColor = menschState.colorByPlayer[evt.actorPlayerId]
            if (actorColor != null) {
                buildStepCoordinatesPath(actorColor, evt.pawnIndex, evt.fromPos, evt.toPos)
            } else emptyList()
        } else emptyList()
    }
    LaunchedEffect(lastEvt?.eventSeq, animationsEnabled) {
        if (movingPawnPath.size > 1 && animationsEnabled) {
            movingPawnStepProgress.snapTo(0f)
            val totalMs = ((movingPawnPath.size - 1) * 115 * animationSpeed.durationMultiplier)
                .toInt()
                .coerceIn(140, 750)
            movingPawnStepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = totalMs, easing = LinearEasing)
            )
        } else {
            movingPawnStepProgress.snapTo(1f)
        }
    }

    // پالس محدود برای برجسته‌سازی مهره‌های مجاز هنگام انتخاب حرکت
    val legalHaloPulse = remember { Animatable(1f) }
    LaunchedEffect(menschState.turnSequenceNumber, canLocalMove, animationsEnabled) {
        if (canLocalMove && animationsEnabled) {
            legalHaloPulse.snapTo(0.96f)
            legalHaloPulse.animateTo(1.22f, tween(220, easing = FastOutSlowInEasing))
            legalHaloPulse.animateTo(1.04f, tween(220, easing = FastOutSlowInEasing))
        } else {
            legalHaloPulse.snapTo(1.04f)
        }
    }

    // انیمیشن چرخش محدود تاس هنگام ریختن
    val diceShakeAnim = remember { Animatable(0f) }
    LaunchedEffect(menschState.rollCounter, animationsEnabled) {
        if (menschState.rollCounter > 0L && animationsEnabled) {
            diceShakeAnim.snapTo(-18f)
            diceShakeAnim.animateTo(14f, tween(90))
            diceShakeAnim.animateTo(-8f, tween(80))
            diceShakeAnim.animateTo(0f, tween(90))
        } else {
            diceShakeAnim.snapTo(0f)
        }
    }

    val statusTextFa = remember(menschState, localId) {
        buildLiveMenschStatusText(menschState, localId)
    }

    val isMatchOver = menschState.phase == MenschPhase.MATCH_OVER
    val momentBannerInfo = remember(lastEvt?.eventSeq, menschState.phase, localId) {
        val evt = lastEvt ?: return@remember null
        val actorName = if (evt.actorPlayerId == localId) "شما" else {
            val raw = menschState.participants[evt.actorPlayerId]?.displayName ?: evt.actorPlayerId.value
            shortTabletopPlayerName(raw, evt.actorPlayerId).first
        }
        when {
            evt.capturedPlayerId != null -> {
                val victimName = if (evt.capturedPlayerId == localId) "شما" else {
                    val raw = menschState.participants[evt.capturedPlayerId]?.displayName ?: evt.capturedPlayerId.value
                    shortTabletopPlayerName(raw, evt.capturedPlayerId).first
                }
                Triple(
                    "$actorName مهره $victimName را زد!",
                    if (evt.bonusRollGranted) "جایزه تاس دوباره!" else "مهره به خانه شروع برگشت",
                    Color(0xFFE05263)
                )
            }
            evt.forfeitedTripleSix -> Triple(
                "سه بار ۶ پیاپی!",
                "نوبت $actorName سوخت",
                Color(0xFFF0A83C)
            )
            evt.bonusRollGranted || evt.rolledValue == 6 -> Triple(
                if (evt.actorPlayerId == localId) "تاس ۶ آوردید!" else "$actorName تاس ۶ آورد!",
                if (evt.bonusRollGranted) "فرصت تاس جایزه فعال شد" else "می‌توانید مهره جدید وارد کنید",
                SaffronGold
            )
            else -> null
        }
    }

    GameBackdropScaffold(gameId = MenschConstants.GAME_ID) {
        GameAtmosphereOverlay(
            atmosphere = if (isMatchOver) GameTableAtmosphere.VICTORY_GOLD else GameTableAtmosphere.EMERALD_FELT,
            overlayAlpha = if (isMatchOver) 0.72f else 0.42f
        )
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("mensch_gameplay_screen")
        ) {
            val isCompactViewport = maxHeight < 580.dp || maxWidth < 360.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = if (isCompactViewport) 4.dp else 6.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 4.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ۱. نوار HUD فشرده بالا
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xCC0A0F1A),
                        border = BorderStroke(0.9.dp, Color(0x44FFFFFF)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column {
                                Text(
                                    text = "منچ",
                                    style = if (isCompactViewport) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                val ruleTag = if (menschState.config.safeStartSquares) "خانه امن" else "۴۰ خانه کلاسیک"
                                Text(
                                    text = ruleTag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(0xFFD6DEEC),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LocalInGameUtilityHudActions.current?.invoke()
                        LocalSessionChatAction.current?.invoke()
                        if (liveRemainingMs != null) {
                            CompactGamePhaseTimerPill(
                                remainingMs = liveRemainingMs,
                                urgentThresholdSec = 4,
                                unitSuffix = "ث",
                                testTag = "mensch_turn_timer_chip"
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xCC0A0F1A),
                            border = BorderStroke(0.8.dp, Color(0x44FFFFFF))
                        ) {
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("mensch_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "منوی بازی",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("پیشنهاد پایان زودهنگام") },
                                        leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            onProposeEarlyTermination()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("خروج امن از اتاق") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            showLeaveDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                EarlyTerminationVoteBanner(
                    roomState = snapshot.roomState,
                    localPlayerId = localId,
                    nowMonotonicMs = snapshot.currentMonotonicMs,
                    onCastVote = onCastEarlyTerminationVote,
                    syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                    syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                )

                // ۲. نشان‌های دو گوشه بالا (قرمز در چپ، آبی در راست منطبق با تخته)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MenschCornerSeatBadge(
                            color = MenschColor.RED,
                            playerId = playerByColor[MenschColor.RED],
                            snapshot = snapshot,
                            menschState = menschState,
                            compact = isCompactViewport,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        MenschCornerSeatBadge(
                            color = MenschColor.BLUE,
                            playerId = playerByColor[MenschColor.BLUE],
                            snapshot = snapshot,
                            menschState = menschState,
                            compact = isCompactViewport,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = momentBannerInfo != null && !isCompactViewport,
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(180)) + shrinkVertically()
                ) {
                    momentBannerInfo?.let { (titleFa, subtitleFa, accentColor) ->
                        GameMomentBanner(
                            titleFa = titleFa,
                            subtitleFa = subtitleFa,
                            icon = Icons.Filled.AutoAwesome,
                            accentColor = accentColor,
                            modifier = Modifier.testTag("mensch_moment_banner")
                        )
                    }
                }

                // ۳. صفحه کلاسیک ۴۰ خانه‌ای منچ با تعامل لمسی دقیق (در مرکز، بدون اسکرول)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    MenschBoardCanvasWithOverlay(
                        menschState = menschState,
                        localPlayerId = localId,
                        canLocalMove = canLocalMove,
                        legalHaloScale = legalHaloPulse.value,
                        movingEvent = lastEvt,
                        movingPath = movingPawnPath,
                        movingProgress = movingPawnStepProgress.value,
                        onMovePawn = { pawnIdx ->
                            haptics.lightTap()
                            onMovePawn(pawnIdx)
                        },
                        modifier = Modifier
                            .aspectRatio(1f)
                            .fillMaxSize()
                    )
                }

                // ۴. نشان‌های دو گوشه پایین (زرد در چپ، سبز در راست منطبق با تخته)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MenschCornerSeatBadge(
                            color = MenschColor.YELLOW,
                            playerId = playerByColor[MenschColor.YELLOW],
                            snapshot = snapshot,
                            menschState = menschState,
                            compact = isCompactViewport,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        MenschCornerSeatBadge(
                            color = MenschColor.GREEN,
                            playerId = playerByColor[MenschColor.GREEN],
                            snapshot = snapshot,
                            menschState = menschState,
                            compact = isCompactViewport,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // ۵. نوار وضعیت زنده و تاس تعاملی پایین صفحه
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isCompactViewport) 2.dp else 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TabletopEmoteTriggerButton(
                        isOpen = isEmoteStripOpen,
                        onToggle = { isEmoteStripOpen = !isEmoteStripOpen },
                        compact = isCompactViewport
                    )

                    val statusBorderColor by animateColorAsState(
                        targetValue = when {
                            momentBannerInfo != null && isCompactViewport -> momentBannerInfo.third
                            isLocalTurn -> SaffronGold
                            else -> Color(0x38FFFFFF)
                        },
                        animationSpec = tween(durationMillis = 240),
                        label = "mensch_status_border"
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xD90A0F1A),
                        border = BorderStroke(
                            width = if (isLocalTurn || (momentBannerInfo != null && isCompactViewport)) 1.3.dp else 0.8.dp,
                            color = statusBorderColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = if (isCompactViewport) 44.dp else 48.dp)
                            .testTag("mensch_live_status_pill")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = statusTextFa,
                                style = if (isCompactViewport) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    MenschDiceTrayButton(
                        rollValue = menschState.currentRoll ?: lastEvt?.rolledValue ?: 6,
                        enabled = canLocalRoll,
                        isLocalTurn = isLocalTurn,
                        isAwaitingMove = canLocalMove,
                        shakeDegrees = diceShakeAnim.value,
                        compact = isCompactViewport,
                        onClick = {
                            haptics.lightTap()
                            onRollDice()
                        }
                    )
                }
            }

            TabletopEmoteOverlayLayer(
                localPlayerId = localId,
                seatOrder = menschState.turnOrder,
                isStripOpen = isEmoteStripOpen,
                onDismissStrip = { isEmoteStripOpen = false },
                peripheralSeatLayout = true,
                topClearance = 52.dp,
                bottomStripClearance = if (isCompactViewport) 98.dp else 110.dp,
                bottomBubbleClearance = if (isCompactViewport) 104.dp else 116.dp,
                compactViewport = isCompactViewport
            )
        }
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("خروج از بازی منچ") },
            text = { Text("آیا مطمئن هستید که می‌خواهید بازی را ترک کرده و به صفحه اصلی بازگردید؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveDialog = false
                        onRequestLeaveRoom()
                    }
                ) {
                    Text("بله، خروج")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text("ادامه بازی")
                }
            }
        )
    }
}

@Composable
private fun MenschCornerSeatBadge(
    color: MenschColor,
    playerId: PlayerId?,
    snapshot: LiveSessionUiSnapshot,
    menschState: MenschMatchState,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    if (playerId == null) {
        Spacer(modifier = modifier)
        return
    }
    val participant = menschState.participants[playerId]
    val rawName = participant?.displayName ?: playerId.value
    val (shortName, isBot) = shortTabletopPlayerName(rawName, playerId)
    val isTurn = menschState.currentTurnPlayerId == playerId
    val isYou = playerId == snapshot.localPlayerId
    val finished = menschState.finishedCountFor(playerId)
    val accent = menschColorPrimary(color)
    val avatarToken = snapshot.participantAvatars[playerId]
        ?: BotPlayerCatalog.avatarTokenFor(playerId)
        ?: if (isYou) snapshot.localAvatarToken else null

    val seatContainerColor by animateColorAsState(
        targetValue = if (isTurn) Color(0xEC101A2C) else Color(0xBF0A0F1A),
        animationSpec = tween(durationMillis = 240),
        label = "mensch_seat_bg"
    )
    val seatBorderColor by animateColorAsState(
        targetValue = if (isTurn) SaffronGold else accent.copy(alpha = 0.72f),
        animationSpec = tween(durationMillis = 240),
        label = "mensch_seat_border"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = seatContainerColor,
            border = BorderStroke(
                width = if (isTurn) 1.8.dp else 1.dp,
                color = seatBorderColor
            ),
            shadowElevation = if (isTurn) 5.dp else 1.dp,
            modifier = modifier.testTag("mensch_seat_badge_${color.name.lowercase()}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 22.dp else 26.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.25f))
                        .border(1.5.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    PlayerAvatarBadge(
                        avatarToken = avatarToken,
                        displayName = shortName,
                        size = if (compact) 20.dp else 24.dp
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (isYou) "شما ($shortName)" else shortName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compact) 10.sp else 11.sp
                            ),
                            fontWeight = if (isTurn) FontWeight.Bold else FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isBot) {
                            Icon(
                                imageVector = Icons.Filled.SmartToy,
                                contentDescription = null,
                                tint = Color(0xFF93C5FD),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        repeat(MenschConstants.PAWNS_PER_PLAYER) { idx ->
                            val done = idx < finished
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 6.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(if (done) accent else Color.Transparent)
                                    .border(1.dp, accent.copy(alpha = if (done) 1f else 0.55f), CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${PersianDigits.format(finished)}/۴",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = if (isTurn) SaffronGold else Color(0xFFD6DEEC)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenschBoardCanvasWithOverlay(
    menschState: MenschMatchState,
    localPlayerId: PlayerId,
    canLocalMove: Boolean,
    legalHaloScale: Float,
    movingEvent: MenschMoveEvent?,
    movingPath: List<Pair<Float, Float>>,
    movingProgress: Float,
    onMovePawn: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val legalSet = remember(menschState.legalPawnIndices, canLocalMove) {
        if (canLocalMove) menschState.legalPawnIndices.toSet() else emptySet()
    }

    // محاسبه موقعیت بصری تمام مهره‌ها (با اعمال انیمیشن گام‌به‌گام برای مهره در حال حرکت و جابه‌جایی جزئی در خانه‌های مشترک)
    data class RenderedPawn(
        val playerId: PlayerId,
        val color: MenschColor,
        val pawnIndex: Int,
        val gridX: Float,
        val gridY: Float,
        val isLegal: Boolean
    )

    val renderedPawns = remember(menschState, movingEvent?.eventSeq, movingPath, movingProgress, legalSet) {
        val rawList = ArrayList<RenderedPawn>(16)
        val cellBuckets = HashMap<Pair<Int, Int>, MutableList<Int>>()

        for (pid in menschState.turnOrder) {
            val color = menschState.colorByPlayer[pid] ?: continue
            val pawns = menschState.pawnsByPlayer[pid].orEmpty()
            pawns.forEachIndexed { idx, pos ->
                val isAnimatingThis = movingEvent != null &&
                    movingEvent.actorPlayerId == pid &&
                    movingEvent.pawnIndex == idx &&
                    movingPath.size > 1 &&
                    movingProgress < 1f

                val (gx, gy) = if (isAnimatingThis) {
                    val scaled = movingProgress * (movingPath.size - 1)
                    val segIdx = scaled.toInt().coerceIn(0, movingPath.lastIndex - 1)
                    val frac = (scaled - segIdx).coerceIn(0f, 1f)
                    val (ax, ay) = movingPath[segIdx]
                    val (bx, by) = movingPath[segIdx + 1]
                    (ax + (bx - ax) * frac) to (ay + (by - ay) * frac)
                } else {
                    gridCoordForPosition(color, idx, pos)
                }

                val bucketKey = (gx * 10f).roundToInt() to (gy * 10f).roundToInt()
                val outIdx = rawList.size
                rawList += RenderedPawn(
                    playerId = pid,
                    color = color,
                    pawnIndex = idx,
                    gridX = gx,
                    gridY = gy,
                    isLegal = pid == localPlayerId && idx in legalSet
                )
                cellBuckets.getOrPut(bucketKey) { mutableListOf() }.add(outIdx)
            }
        }

        // اگر دو مهره از رنگ‌های متفاوت روی یک خانه امن هم‌زمان ایستاده‌اند، کمی از هم فاصله بگیرند
        for ((_, indices) in cellBuckets) {
            if (indices.size > 1) {
                val offsets = listOf(-0.16f to -0.16f, 0.16f to 0.16f, 0.16f to -0.16f, -0.16f to 0.16f)
                indices.forEachIndexed { order, listIdx ->
                    val (ox, oy) = offsets[order % offsets.size]
                    val item = rawList[listIdx]
                    rawList[listIdx] = item.copy(gridX = item.gridX + ox, gridY = item.gridY + oy)
                }
            }
        }
        rawList.toList()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier.testTag("mensch_board_canvas"),
            contentAlignment = Alignment.TopStart
        ) {
            val boardSizePx = with(LocalDensity.current) { minOf(maxWidth, maxHeight).toPx() }
            val cellPx = boardSizePx / 11f
            val density = LocalDensity.current

        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = minOf(size.width, size.height)
            val cell = side / 11f
            val pad = cell * 0.12f

            // قاب چوبی گرم و صفحه عاجی منچ
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF5D341B), Color(0xFF3E2010))
                ),
                topLeft = Offset.Zero,
                size = Size(side, side),
                cornerRadius = CornerRadius(cell * 0.65f, cell * 0.65f)
            )
            drawRoundRect(
                color = Color(0xFFF6EED9),
                topLeft = Offset(pad, pad),
                size = Size(side - pad * 2f, side - pad * 2f),
                cornerRadius = CornerRadius(cell * 0.52f, cell * 0.52f)
            )
            drawRoundRect(
                color = Color(0xFFB8863B),
                topLeft = Offset(pad, pad),
                size = Size(side - pad * 2f, side - pad * 2f),
                cornerRadius = CornerRadius(cell * 0.52f, cell * 0.52f),
                style = Stroke(width = 2.5f)
            )

            // چهار خانه مبدا در چهار گوشه
            drawCornerYard(MenschColor.RED, 0f, 0f, cell)
            drawCornerYard(MenschColor.BLUE, 7f, 0f, cell)
            drawCornerYard(MenschColor.GREEN, 7f, 7f, cell)
            drawCornerYard(MenschColor.YELLOW, 0f, 7f, cell)

            // مسیر اتصال ظریف بین خانه‌های اصلی
            for (i in 0 until MenschConstants.TRACK_SIZE) {
                val (ax, ay) = MENSCH_TRACK_COORDS[i]
                val (bx, by) = MENSCH_TRACK_COORDS[(i + 1) % MenschConstants.TRACK_SIZE]
                drawLine(
                    color = Color(0xFFAA926A).copy(alpha = 0.55f),
                    start = Offset(ax * cell, ay * cell),
                    end = Offset(bx * cell, by * cell),
                    strokeWidth = cell * 0.08f
                )
            }

            // ۴۰ خانه دایره‌ای مسیر اصلی
            val entryColors = mapOf(
                MenschColor.RED.entryTrackIndex to MenschColor.RED,
                MenschColor.BLUE.entryTrackIndex to MenschColor.BLUE,
                MenschColor.GREEN.entryTrackIndex to MenschColor.GREEN,
                MenschColor.YELLOW.entryTrackIndex to MenschColor.YELLOW
            )
            MENSCH_TRACK_COORDS.forEachIndexed { idx, (gx, gy) ->
                val center = Offset(gx * cell, gy * cell)
                val r = cell * 0.37f
                val entryColor = entryColors[idx]
                if (entryColor != null) {
                    val accent = menschColorPrimary(entryColor)
                    drawCircle(color = accent, radius = r, center = center)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = r,
                        center = center,
                        style = Stroke(width = 2.2f)
                    )
                    if (menschState.config.safeStartSquares) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.45f),
                            radius = r * 0.48f,
                            center = center,
                            style = Stroke(width = 1.6f)
                        )
                    }
                    drawEntryArrow(center = center, radius = r * 0.55f, color = entryColor)
                } else {
                    drawCircle(color = Color(0xFFFFFDF7), radius = r, center = center)
                    drawCircle(
                        color = Color(0xFF8C7355),
                        radius = r,
                        center = center,
                        style = Stroke(width = 1.8f)
                    )
                }
            }

            // ۴ خط پایان رنگی
            FINISH_LANE_COORDS.forEach { (mColor, coords) ->
                val accent = menschColorPrimary(mColor)
                coords.forEachIndexed { slotIdx, (gx, gy) ->
                    val center = Offset(gx * cell, gy * cell)
                    val r = cell * 0.34f
                    drawCircle(color = accent.copy(alpha = 0.24f), radius = r, center = center)
                    drawCircle(
                        color = accent,
                        radius = r,
                        center = center,
                        style = Stroke(width = 2.2f)
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.5f),
                        radius = r * 0.35f,
                        center = center
                    )
                    if (slotIdx < 3) {
                        val (nx, ny) = coords[slotIdx + 1]
                        drawLine(
                            color = accent.copy(alpha = 0.45f),
                            start = center,
                            end = Offset(nx * cell, ny * cell),
                            strokeWidth = cell * 0.06f
                        )
                    }
                }
            }

            // نشان زرین مرکز تخته
            val mid = Offset(5.5f * cell, 5.5f * cell)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF6D97A), Color(0xFFC89B3C)),
                    center = mid,
                    radius = cell * 0.7f
                ),
                radius = cell * 0.58f,
                center = mid
            )
            drawCircle(
                color = Color(0xFF6B4812),
                radius = cell * 0.58f,
                center = mid,
                style = Stroke(width = 2.2f)
            )
            drawFourPointStar(center = mid, outerR = cell * 0.34f, innerR = cell * 0.14f, color = Color(0xFF5A390B))

            // پیش‌نمایش مقصد مهره‌های مجاز هنگام نوبت حرکت
            if (canLocalMove && menschState.currentRoll != null) {
                val roll = menschState.currentRoll
                val localColor = menschState.colorByPlayer[localPlayerId]
                val localPawns = menschState.pawnsByPlayer[localPlayerId].orEmpty()
                if (localColor != null) {
                    legalSet.forEach { idx ->
                        val target = MenschRules.targetPositionForMove(localPawns[idx], roll)
                        if (target != null) {
                            val (tx, ty) = gridCoordForPosition(localColor, idx, target)
                            drawCircle(
                                color = SaffronGold.copy(alpha = 0.32f),
                                radius = cell * 0.42f,
                                center = Offset(tx * cell, ty * cell)
                            )
                            drawCircle(
                                color = SaffronGold,
                                radius = cell * 0.42f,
                                center = Offset(tx * cell, ty * cell),
                                style = Stroke(width = 2.4f)
                            )
                        }
                    }
                }
            }

            // رسم مهره‌های بازیکنان با سایه سه‌بعدی و درخشش مهره‌های مجاز
            renderedPawns.forEach { pawn ->
                val center = Offset(pawn.gridX * cell, pawn.gridY * cell)
                val radius = cell * 0.30f
                val fill = menschColorPrimary(pawn.color)
                val dark = menschColorDark(pawn.color)

                if (pawn.isLegal) {
                    drawCircle(
                        color = SaffronGold.copy(alpha = 0.38f),
                        radius = radius * 1.42f * legalHaloScale,
                        center = center
                    )
                    drawCircle(
                        color = Color.White,
                        radius = radius * 1.24f * legalHaloScale,
                        center = center,
                        style = Stroke(width = 2.6f)
                    )
                }

                // سایه زیر مهره
                drawCircle(
                    color = Color(0x4D000000),
                    radius = radius * 1.05f,
                    center = Offset(center.x + cell * 0.04f, center.y + cell * 0.06f)
                )
                // بدنه اصلی مهره
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(fill, dark),
                        center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                        radius = radius * 1.4f
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.0f)
                )
                // برجستگی داخلی
                drawCircle(
                    color = Color.White.copy(alpha = 0.32f),
                    radius = radius * 0.44f,
                    center = Offset(center.x - radius * 0.14f, center.y - radius * 0.16f)
                )
            }
        }

        // لایه لمسی دقیق روی مهره‌های مجاز برای ضربه زدن و تست‌پذیری Compose
        val hitSizeDp = with(density) { (cellPx * 1.15f).toDp().coerceAtLeast(36.dp) }
        val hitHalfPx = with(density) { hitSizeDp.toPx() / 2f }

        renderedPawns.forEach { pawn ->
            val centerX = pawn.gridX * cellPx
            val centerY = pawn.gridY * cellPx
            val pawnRoleLabel = "مهره ${PersianDigits.format(pawn.pawnIndex + 1)} ${pawn.color.titleFa}"
            Box(
                modifier = Modifier
                    .absoluteOffset {
                        IntOffset(
                            x = (centerX - hitHalfPx).roundToInt(),
                            y = (centerY - hitHalfPx).roundToInt()
                        )
                    }
                    .size(hitSizeDp)
                    .zIndex(if (pawn.isLegal) 5f else 1f)
                    .clip(CircleShape)
                    .semantics {
                        contentDescription = pawnRoleLabel
                    }
                    .testTag("mensch_pawn_${pawn.color.name.lowercase()}_${pawn.pawnIndex}")
                    .then(
                        if (pawn.isLegal) {
                            Modifier.clickable(role = Role.Button) {
                                onMovePawn(pawn.pawnIndex)
                            }
                        } else {
                            Modifier
                        }
                    )
            )
        }
        }
    }
}

private fun DrawScope.drawCornerYard(
    color: MenschColor,
    startCol: Float,
    startRow: Float,
    cell: Float
) {
    val accent = menschColorPrimary(color)
    val dark = menschColorDark(color)
    val inset = cell * 0.18f
    val topLeft = Offset(startCol * cell + inset, startRow * cell + inset)
    val boxSize = Size(4f * cell - inset * 2f, 4f * cell - inset * 2f)

    drawRoundRect(
        brush = Brush.linearGradient(colors = listOf(accent, dark)),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = CornerRadius(cell * 0.45f, cell * 0.45f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.72f),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = CornerRadius(cell * 0.45f, cell * 0.45f),
        style = Stroke(width = 2.0f)
    )

    HOME_YARD_SLOTS.getValue(color).forEach { (gx, gy) ->
        val c = Offset(gx * cell, gy * cell)
        drawCircle(color = Color(0xFFFDF8EC), radius = cell * 0.42f, center = c)
        drawCircle(
            color = dark.copy(alpha = 0.65f),
            radius = cell * 0.42f,
            center = c,
            style = Stroke(width = 1.8f)
        )
    }
}

private fun DrawScope.drawEntryArrow(
    center: Offset,
    radius: Float,
    color: MenschColor
) {
    val (dx, dy) = when (color) {
        MenschColor.RED -> 1f to 0f
        MenschColor.BLUE -> 0f to 1f
        MenschColor.GREEN -> -1f to 0f
        MenschColor.YELLOW -> 0f to -1f
    }
    val px = -dy
    val py = dx
    val path = Path().apply {
        moveTo(center.x + dx * radius, center.y + dy * radius)
        lineTo(center.x - dx * radius * 0.55f + px * radius * 0.6f, center.y - dy * radius * 0.55f + py * radius * 0.6f)
        lineTo(center.x - dx * radius * 0.55f - px * radius * 0.6f, center.y - dy * radius * 0.55f - py * radius * 0.6f)
        close()
    }
    drawPath(path = path, color = Color.White.copy(alpha = 0.9f))
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerR: Float,
    innerR: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - outerR)
        lineTo(center.x + innerR, center.y - innerR)
        lineTo(center.x + outerR, center.y)
        lineTo(center.x + innerR, center.y + innerR)
        lineTo(center.x, center.y + outerR)
        lineTo(center.x - innerR, center.y + innerR)
        lineTo(center.x - outerR, center.y)
        lineTo(center.x - innerR, center.y - innerR)
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
private fun MenschDiceTrayButton(
    rollValue: Int,
    enabled: Boolean,
    isLocalTurn: Boolean,
    isAwaitingMove: Boolean,
    shakeDegrees: Float,
    compact: Boolean,
    onClick: () -> Unit
) {
    val dieSize = if (compact) 36.dp else 42.dp
    val tactileScale by animateFloatAsState(
        targetValue = when {
            enabled -> 1.04f
            isLocalTurn && isAwaitingMove -> 1.0f
            else -> 0.97f
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "mensch_dice_scale"
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = when {
            enabled -> SaffronGold
            isLocalTurn && isAwaitingMove -> Color(0xFF1A2A42)
            else -> Color(0xCC121A2B)
        },
        border = BorderStroke(
            width = if (enabled) 1.5.dp else 1.dp,
            color = if (enabled) Color(0xFFFFF3C4) else Color(0x45FFFFFF)
        ),
        shadowElevation = if (enabled) 6.dp else 2.dp,
        modifier = Modifier
            .graphicsLayer {
                scaleX = tactileScale
                scaleY = tactileScale
            }
            .heightIn(min = if (compact) 44.dp else 50.dp)
            .testTag("mensch_roll_dice_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(dieSize)
                    .graphicsLayer { rotationZ = shakeDegrees }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawRoundRect(
                        color = Color(0x33000000),
                        topLeft = Offset(2f, 3f),
                        size = Size(w - 2f, h - 2f),
                        cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF3ECE0))
                        ),
                        topLeft = Offset.Zero,
                        size = Size(w - 2f, h - 2f),
                        cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
                    )
                    drawRoundRect(
                        color = Color(0xFFC8A65B),
                        topLeft = Offset.Zero,
                        size = Size(w - 2f, h - 2f),
                        cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
                        style = Stroke(width = 1.6f)
                    )
                    val pipColor = if (rollValue == 6) Color(0xFFC62828) else Color(0xFF1A2233)
                    val pipR = w * 0.088f
                    val pips = diePipNormalizedOffsets(rollValue)
                    pips.forEach { (px, py) ->
                        drawCircle(
                            color = pipColor,
                            radius = pipR,
                            center = Offset((w - 2f) * px, (h - 2f) * py)
                        )
                    }
                }
            }

            Text(
                text = when {
                    enabled -> "تاس بریز"
                    isAwaitingMove && isLocalTurn -> "انتخاب مهره"
                    else -> "تاس ${PersianDigits.format(rollValue)}"
                },
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) Color(0xFF1B1404) else Color.White,
                maxLines = 1
            )
        }
    }
}

private fun diePipNormalizedOffsets(value: Int): List<Pair<Float, Float>> = when (value.coerceIn(1, 6)) {
    1 -> listOf(0.5f to 0.5f)
    2 -> listOf(0.28f to 0.28f, 0.72f to 0.72f)
    3 -> listOf(0.26f to 0.26f, 0.5f to 0.5f, 0.74f to 0.74f)
    4 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f)
    5 -> listOf(0.26f to 0.26f, 0.74f to 0.26f, 0.5f to 0.5f, 0.26f to 0.74f, 0.74f to 0.74f)
    else -> listOf(
        0.28f to 0.24f, 0.72f to 0.24f,
        0.28f to 0.50f, 0.72f to 0.50f,
        0.28f to 0.76f, 0.72f to 0.76f
    )
}

private fun buildLiveMenschStatusText(
    state: MenschMatchState,
    localId: PlayerId
): String {
    fun nameFor(pid: PlayerId): String {
        if (pid == localId) return "شما"
        val raw = state.participants[pid]?.displayName ?: pid.value
        return shortTabletopPlayerName(raw, pid).first
    }

    val evt = state.lastMoveEvent
    val turnPlayerId = state.currentTurnPlayerId
    val turnName = turnPlayerId?.let(::nameFor) ?: "—"

    if (evt != null) {
        val actorName = nameFor(evt.actorPlayerId)
        if (evt.timedOutAutoPass) {
            return "زمان $actorName تمام شد؛ نوبت $turnName است."
        }
        if (evt.capturedPlayerId != null) {
            val victimName = nameFor(evt.capturedPlayerId)
            val suffix = if (evt.bonusRollGranted) " و تاس جایزه ۶ دارد!" else " • نوبت $turnName"
            return "$actorName مهره $victimName را زد$suffix"
        }
        if (evt.forfeitedTripleSix) {
            return "$actorName ۳ بار پیاپی ۶ آورد؛ نوبت $turnName"
        }
        if (evt.noLegalMoves) {
            return if (evt.emptyMaxAttempts > 0 && state.currentTurnPlayerId == evt.actorPlayerId) {
                val nextAttempt = (evt.emptyAttemptNumber + 1).coerceAtMost(evt.emptyMaxAttempts)
                "تاس ${PersianDigits.format(evt.rolledValue)} — تلاش ${PersianDigits.format(nextAttempt)} از ${PersianDigits.format(evt.emptyMaxAttempts)} برای آوردن ۶ ($actorName)"
            } else {
                "تاس ${PersianDigits.format(evt.rolledValue)} — هیچ حرکت مجازی نیست؛ نوبت $turnName"
            }
        }
        if (evt.enteredFinishLane && state.phase == MenschPhase.AWAITING_ROLL) {
            return "$actorName مهره‌ای را به خانه پایان رساند! نوبت $turnName"
        }
    }

    return when (state.phase) {
        MenschPhase.AWAITING_ROLL -> {
            if (state.emptyRollAttemptsUsed > 0) {
                val attemptNum = state.emptyRollAttemptsUsed + 1
                "نوبت $turnName — تلاش ${PersianDigits.format(attemptNum)} از ${PersianDigits.format(MenschConstants.MAX_EMPTY_ROLL_ATTEMPTS)} برای آوردن ۶"
            } else if (evt?.bonusRollGranted == true && evt.actorPlayerId == turnPlayerId) {
                if (turnPlayerId == localId) "تاس ۶ جایزه! دوباره تاس بریزید"
                else "$turnName تاس ۶ جایزه دارد!"
            } else {
                if (turnPlayerId == localId) "نوبت شماست؛ تاس بریزید"
                else "نوبت $turnName برای تاس ریختن"
            }
        }
        MenschPhase.AWAITING_MOVE -> {
            val rollStr = PersianDigits.format(state.currentRoll ?: 0)
            if (turnPlayerId == localId) {
                "تاس $rollStr آمد؛ روی یک مهره درخشان بزنید"
            } else {
                "$turnName تاس $rollStr آورد و در حال حرکت است..."
            }
        }
        MenschPhase.MATCH_OVER -> "مسابقه منچ به پایان رسید!"
    }
}
