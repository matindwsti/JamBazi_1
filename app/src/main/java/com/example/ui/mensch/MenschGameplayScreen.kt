package com.example.ui.mensch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.Dice3D
import com.example.ui.motion.FeltDiceTray
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import com.example.ui.motion.TileImpactRipple
import com.example.ui.session.LocalInGameUtilityHudActions
import com.example.ui.session.LocalSessionChatAction
import com.example.ui.theme.SaffronGold
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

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

private fun menschColorPrimary(color: MenschColor): Color = menschRichPrimary(color)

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
    val currentSpeed by rememberUpdatedState(animationSpeed)
    val currentAnimationsEnabled by rememberUpdatedState(animationsEnabled)
    val currentColorMap by rememberUpdatedState(menschState.colorByPlayer)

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

    // صف بدون لغو برای انیمیشن گام‌به‌گام پرش مهره‌ها و پرواز کمانی مهره زده‌شده به حیاط شروع
    data class MenschVisualOverride(
        val gridX: Float,
        val gridY: Float,
        val liftGridUnits: Float = 0f,
        val scaleMultiplier: Float = 1f
    )
    data class MenschLandingRippleState(
        val gridX: Float,
        val gridY: Float,
        val color: Color,
        val seq: Int
    )
    data class MenschCaptureBurstState(
        val gridX: Float,
        val gridY: Float,
        val style: ImpactBurstStyle,
        val seq: Int
    )
    data class QueuedMenschAnim(
        val evt: MenschMoveEvent,
        val waitDiceRoll: Boolean,
        val actorColor: MenschColor?,
        val victimColor: MenschColor?
    )

    val lastEvt = menschState.lastMoveEvent
    val visualOverrides = remember { mutableStateMapOf<Pair<PlayerId, Int>, MenschVisualOverride>() }
    var landingRipple by remember { mutableStateOf<MenschLandingRippleState?>(null) }
    var captureBurst by remember { mutableStateOf<MenschCaptureBurstState?>(null) }
    var effectSeq by remember { mutableIntStateOf(0) }
    var isAnimatingMove by remember { mutableStateOf(false) }

    var lastEnqueuedEventSeq by remember { mutableLongStateOf(lastEvt?.eventSeq ?: -1L) }
    var lastEnqueuedRollCounter by remember { mutableLongStateOf(menschState.rollCounter) }
    val animChannel = remember { Channel<QueuedMenschAnim>(Channel.UNLIMITED) }

    LaunchedEffect(animChannel) {
        val anim = Animatable(0f)
        for (item in animChannel) {
            isAnimatingMove = true
            try {
                if (!currentAnimationsEnabled || GamePacingConfig.instantForTests) {
                    visualOverrides.clear()
                    continue
                }
                val evt = item.evt
                val actorColor = item.actorColor
                val pawnIdx = evt.pawnIndex
                val fromPos = evt.fromPos
                val toPos = evt.toPos
                val victimId = evt.capturedPlayerId
                val victimIdx = evt.capturedPawnIndex
                val victimColor = item.victimColor

                // اگر مهره‌ای زده شده، پیش از رسیدن مهاجم مهره قربانی را روی خانه تصادف نگه می‌داریم
                if (victimId != null && victimIdx != null && victimColor != null && toPos != null) {
                    val (vx, vy) = gridCoordForPosition(victimColor, victimIdx, toPos)
                    visualOverrides[victimId to victimIdx] = MenschVisualOverride(vx, vy)
                }
                if (pawnIdx != null && fromPos != null && actorColor != null) {
                    val (fx, fy) = gridCoordForPosition(actorColor, pawnIdx, fromPos)
                    visualOverrides[evt.actorPlayerId to pawnIdx] = MenschVisualOverride(fx, fy)
                }

                // مرحله ۱: انتظار برای چرخش و مکث خوانای تاس سه‌بعدی
                if (item.waitDiceRoll) {
                    delay(GamePacingConfig.diceRollDurationMs(currentSpeed).toLong() + GamePacingConfig.diceSettleHoldMs())
                }

                // مرحله ۲: پرش خانه‌به‌خانه مهره با قوس سهمی، موج فرود و صدای پرش در هر خانه
                if (pawnIdx != null && fromPos != null && toPos != null && actorColor != null) {
                    val path = buildStepCoordinatesPath(actorColor, pawnIdx, fromPos, toPos)
                    val perTileMs = GamePacingConfig.pawnHopPerTileMs(currentSpeed)
                    val actorColorVal = menschRichPrimary(actorColor)
                    for (i in 0 until path.lastIndex) {
                        val (ax, ay) = path[i]
                        val (bx, by) = path[i + 1]
                        anim.snapTo(0f)
                        anim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = perTileMs, easing = LinearEasing)
                        ) {
                            val t = value
                            visualOverrides[evt.actorPlayerId to pawnIdx] = MenschVisualOverride(
                                gridX = ax + (bx - ax) * t,
                                gridY = ay + (by - ay) * t,
                                liftGridUnits = sin(PI * t).toFloat() * 0.52f,
                                scaleMultiplier = 1f + sin(PI * t).toFloat() * 0.08f
                            )
                        }
                        effectSeq += 1
                        landingRipple = MenschLandingRippleState(
                            gridX = bx,
                            gridY = by,
                            color = actorColorVal,
                            seq = effectSeq
                        )
                        GameSfxSynthesizer.play(GameSfxCue.PAWN_HOP)
                    }
                    visualOverrides.remove(evt.actorPlayerId to pawnIdx)

                    // مرحله ۳: انفجار و پرواز کمانی مهره زده‌شده به حیاط شروع
                    if (victimId != null && victimIdx != null && victimColor != null) {
                        val (sx, sy) = gridCoordForPosition(victimColor, victimIdx, toPos)
                        val (hx, hy) = HOME_YARD_SLOTS.getValue(victimColor)[victimIdx.coerceIn(0, 3)]
                        effectSeq += 1
                        captureBurst = MenschCaptureBurstState(
                            gridX = sx,
                            gridY = sy,
                            style = ImpactBurstStyle.EXPLOSION,
                            seq = effectSeq
                        )
                        GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                        haptics.lightTap()
                        val arcMs = GamePacingConfig.captureArcMs(currentSpeed)
                        anim.snapTo(0f)
                        anim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = arcMs, easing = FastOutSlowInEasing)
                        ) {
                            val t = value
                            visualOverrides[victimId to victimIdx] = MenschVisualOverride(
                                gridX = sx + (hx - sx) * t,
                                gridY = sy + (hy - sy) * t,
                                liftGridUnits = sin(PI * t).toFloat() * 2.1f,
                                scaleMultiplier = 1f + sin(PI * t).toFloat() * 0.25f
                            )
                        }
                        visualOverrides.remove(victimId to victimIdx)
                    } else if (evt.enteredFinishLane) {
                        val (fx, fy) = gridCoordForPosition(actorColor, pawnIdx, toPos)
                        effectSeq += 1
                        captureBurst = MenschCaptureBurstState(
                            gridX = fx,
                            gridY = fy,
                            style = ImpactBurstStyle.STARBURST,
                            seq = effectSeq
                        )
                        GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                    }
                }
            } finally {
                visualOverrides.clear()
                isAnimatingMove = false
            }
        }
    }

    LaunchedEffect(lastEvt?.eventSeq, menschState.rollCounter) {
        val rollChanged = menschState.rollCounter > lastEnqueuedRollCounter
        if (rollChanged) {
            lastEnqueuedRollCounter = menschState.rollCounter
            if (currentAnimationsEnabled && !GamePacingConfig.instantForTests) {
                GameSfxSynthesizer.play(GameSfxCue.DICE_ROLL)
            }
        }
        if (lastEvt != null && lastEvt.eventSeq != lastEnqueuedEventSeq) {
            lastEnqueuedEventSeq = lastEvt.eventSeq
            animChannel.trySend(
                QueuedMenschAnim(
                    evt = lastEvt,
                    waitDiceRoll = rollChanged,
                    actorColor = currentColorMap[lastEvt.actorPlayerId],
                    victimColor = lastEvt.capturedPlayerId?.let { currentColorMap[it] }
                )
            )
        }
    }

    // هاله پالس‌دار زنده و واضح روی مهره‌های مجاز هنگام نوبت حرکت بازیکن
    val haloScale = if (canLocalMove && animationsEnabled && !GamePacingConfig.instantForTests) {
        val pulseTransition = rememberInfiniteTransition(label = "mensch_legal_pulse")
        val animated by pulseTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.24f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mensch_legal_pulse_scale"
        )
        animated
    } else {
        1.04f
    }

    val statusTextFa = remember(menschState, localId) {
        buildLiveMenschStatusText(menschState, localId)
    }

    val isMatchOver = menschState.phase == MenschPhase.MATCH_OVER
    LaunchedEffect(isMatchOver) {
        if (isMatchOver) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }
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

                // ۳. صفحه کلاسیک ۴۰ خانه‌ای منچ با تعامل لمسی دقیق (در مرکز، بدون اسکرول و بدون پرش عمودی)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    MenschBoardCanvasWithOverlay(
                        menschState = menschState,
                        localPlayerId = localId,
                        canLocalMove = canLocalMove && !isAnimatingMove,
                        legalHaloScale = haloScale,
                        visualOverrides = visualOverrides.mapValues { (_, v) -> Triple(v.gridX to v.gridY, v.liftGridUnits, v.scaleMultiplier) },
                        landingRipple = landingRipple?.let { Triple(it.gridX to it.gridY, it.color, it.seq) },
                        captureBurst = captureBurst?.let { Triple(it.gridX to it.gridY, it.style, it.seq) },
                        onMovePawn = { pawnIdx ->
                            haptics.lightTap()
                            onMovePawn(pawnIdx)
                        },
                        modifier = Modifier
                            .aspectRatio(1f)
                            .fillMaxSize()
                    )

                    androidx.compose.animation.AnimatedVisibility(
                        visible = momentBannerInfo != null && !isCompactViewport && !isAnimatingMove,
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(180)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp, start = 12.dp, end = 12.dp)
                            .zIndex(8f)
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

                    if (animationsEnabled && !isAnimatingMove && lastEvt != null && (lastEvt.capturedPlayerId != null || lastEvt.rolledValue == 6)) {
                        FloatingDeltaPopup(
                            text = if (lastEvt.capturedPlayerId != null) "زد!" else "۶ جایزه!",
                            trigger = lastEvt.eventSeq,
                            positive = lastEvt.capturedPlayerId == null || lastEvt.actorPlayerId == localId,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(bottom = 52.dp)
                                .zIndex(9f)
                        )
                    }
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
                        rollCounter = menschState.rollCounter,
                        enabled = canLocalRoll,
                        isLocalTurn = isLocalTurn,
                        isAwaitingMove = canLocalMove,
                        compact = isCompactViewport,
                        onClick = {
                            haptics.lightTap()
                            onRollDice()
                        }
                    )
                }
            }

            ConfettiCannonOverlay(
                active = isMatchOver && animationsEnabled,
                modifier = Modifier.zIndex(20f)
            )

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
    visualOverrides: Map<Pair<PlayerId, Int>, Triple<Pair<Float, Float>, Float, Float>>,
    landingRipple: Triple<Pair<Float, Float>, Color, Int>?,
    captureBurst: Triple<Pair<Float, Float>, ImpactBurstStyle, Int>?,
    onMovePawn: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val legalSet = remember(menschState.legalPawnIndices, canLocalMove) {
        if (canLocalMove) menschState.legalPawnIndices.toSet() else emptySet()
    }

    // محاسبه موقعیت بصری تمام مهره‌ها (با اعمال حرکت خانه‌به‌خانه، پرواز کمانی مهره زده‌شده و جابه‌جایی جزئی در خانه‌های مشترک)
    data class RenderedPawn(
        val playerId: PlayerId,
        val color: MenschColor,
        val pawnIndex: Int,
        val gridX: Float,
        val gridY: Float,
        val liftGridUnits: Float,
        val scaleMultiplier: Float,
        val isLegal: Boolean,
        val isMoving: Boolean
    )

    val renderedPawns = remember(menschState, visualOverrides, legalSet) {
        val rawList = ArrayList<RenderedPawn>(16)
        val cellBuckets = HashMap<Pair<Int, Int>, MutableList<Int>>()

        for (pid in menschState.turnOrder) {
            val color = menschState.colorByPlayer[pid] ?: continue
            val pawns = menschState.pawnsByPlayer[pid].orEmpty()
            pawns.forEachIndexed { idx, pos ->
                val override = visualOverrides[pid to idx]
                val (gx, gy) = override?.first ?: gridCoordForPosition(color, idx, pos)
                val lift = override?.second ?: 0f
                val scale = override?.third ?: 1f

                val outIdx = rawList.size
                rawList += RenderedPawn(
                    playerId = pid,
                    color = color,
                    pawnIndex = idx,
                    gridX = gx,
                    gridY = gy,
                    liftGridUnits = lift,
                    scaleMultiplier = scale,
                    isLegal = pid == localPlayerId && idx in legalSet,
                    isMoving = override != null
                )
                if (override == null) {
                    val bucketKey = (gx * 10f).roundToInt() to (gy * 10f).roundToInt()
                    cellBuckets.getOrPut(bucketKey) { mutableListOf() }.add(outIdx)
                }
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

                drawRealisticMenschBoard(
                    trackCoords = MENSCH_TRACK_COORDS,
                    homeYardSlots = HOME_YARD_SLOTS,
                    finishLaneCoords = FINISH_LANE_COORDS,
                    safeStartSquares = menschState.config.safeStartSquares
                )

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
                                    color = SaffronGold.copy(alpha = 0.30f),
                                    radius = cell * 0.42f * legalHaloScale.coerceIn(0.95f, 1.15f),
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

                // رسم مهره‌های خراطی‌شده سه‌بعدی با سایه زمین ثابت و ارتفاع پرش/پرواز کمانی
                renderedPawns
                    .sortedWith(compareBy<RenderedPawn> { it.isMoving }.thenBy { it.gridY })
                    .forEach { pawn ->
                        drawTurnedTabletopPawn(
                            center = Offset(pawn.gridX * cell, pawn.gridY * cell),
                            cell = cell,
                            color = pawn.color,
                            isLegal = pawn.isLegal,
                            legalHaloScale = legalHaloScale,
                            liftPx = pawn.liftGridUnits * cell,
                            scaleMultiplier = pawn.scaleMultiplier
                        )
                    }
            }

            // موج فرود روی خانه هر پرش
            landingRipple?.let { (coord, color, seq) ->
                TileImpactRipple(
                    center = Offset(coord.first * cellPx, coord.second * cellPx),
                    color = color,
                    trigger = seq,
                    maxRadiusPx = cellPx * 0.65f,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // انفجار برخورد دقیقاً روی خانه تصادف مهره‌ها
            captureBurst?.let { (coord, style, seq) ->
                val burstSizeDp = with(density) { (cellPx * 2.5f).toDp() }
                val burstHalfPx = with(density) { burstSizeDp.toPx() / 2f }
                ImpactBurstEffect(
                    trigger = seq,
                    style = style,
                    size = burstSizeDp,
                    modifier = Modifier
                        .absoluteOffset {
                            IntOffset(
                                x = (coord.first * cellPx - burstHalfPx).roundToInt(),
                                y = (coord.second * cellPx - burstHalfPx).roundToInt()
                            )
                        }
                        .zIndex(7f)
                )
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

@Composable
private fun MenschDiceTrayButton(
    rollValue: Int,
    rollCounter: Long,
    enabled: Boolean,
    isLocalTurn: Boolean,
    isAwaitingMove: Boolean,
    compact: Boolean,
    onClick: () -> Unit
) {
    val dieSize = if (compact) 40.dp else 46.dp
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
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
            .heightIn(min = if (compact) 48.dp else 54.dp)
            .testTag("mensch_roll_dice_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeltDiceTray(
                feltCenterColor = Color(0xFF165B33),
                feltEdgeColor = Color(0xFF0A2A1A),
                accentGoldColor = if (enabled) Color(0xFFFFF3C4) else SaffronGold.copy(alpha = 0.7f)
            ) {
                Box(modifier = Modifier.padding(2.dp)) {
                    Dice3D(
                        value = rollValue,
                        size = dieSize,
                        rollTrigger = if (animationsEnabled) rollCounter else null,
                        crimsonFaces = setOf(1, 6),
                        hapticsEnabled = false
                    )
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
