package com.example.ui.snakesandladders

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.snakesandladders.SnakesAndLaddersPhase
import com.example.game.snakesandladders.SnakesAndLaddersPlayerState
import com.example.game.snakesandladders.SnakesAndLaddersState
import com.example.governance.PlayerId
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.Dice3D
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.ImpactBurstEffect
import com.example.ui.motion.ImpactBurstStyle
import com.example.ui.theme.SaffronGold

/**
 * صفحه گیم‌پلی تمام‌صفحه «مار و پله» — کاملاً RTL، سازگار با `360×640`،
 * همراه با بنر شناور رویدادها (`zIndex(8f)`) بدون پرش عمودی صفحه بازی،
 * پنل انتخاب هدف جابه‌جایی تاکتیکی و صفحه پایان بازی.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SnakesAndLaddersGameplayScreen(
    state: SnakesAndLaddersState,
    localPlayerId: PlayerId,
    isSharedDevice: Boolean,
    onRollDice: () -> Unit,
    onChooseSwapTarget: (targetPlayerId: String?) -> Unit,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    botPlayerIds: Set<PlayerId> = emptySet(),
    errorFa: String? = null
) {
    val activePlayer = state.activePlayer
    val canActNow = activePlayer != null && (isSharedDevice || activePlayer.playerId == localPlayerId) &&
        activePlayer.playerId !in botPlayerIds
    val isAwaitingRoll = state.phase == SnakesAndLaddersPhase.AWAITING_ROLL
    val isAwaitingSwap = state.phase == SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE
    val isFinished = state.phase == SnakesAndLaddersPhase.MATCH_FINISHED
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val haptics = rememberTabletopHaptics()
    val lastEvt = state.lastEvent
    LaunchedEffect(isFinished) {
        if (isFinished) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }
    LaunchedEffect(state.turnNumber, lastEvt?.summaryFa) {
        if (lastEvt != null && state.turnNumber > 0) {
            when {
                lastEvt.summaryFa.contains("مار") -> GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                lastEvt.summaryFa.contains("پله") -> GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
            }
        }
    }

    GameBackdropScaffold(
        gameId = SnakesAndLaddersConstants.GAME_ID,
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("snakes_gameplay_screen")
        ) {
            val isCompact = maxHeight < 660.dp || maxWidth < 360.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 10.dp, vertical = if (isCompact) 4.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ۱. نوار فشرده حالت بازی و قانون خانه ۱۰۰
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xD91A2E25),
                        border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("snakes_mode_pill")
                    ) {
                        Text(
                            text = state.rulesConfig.mode.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFF8E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xD918202C),
                        border = BorderStroke(0.9.dp, Color(0x44FFFFFF)),
                        modifier = Modifier.testTag("snakes_finish_rule_pill")
                    ) {
                        Text(
                            text = state.rulesConfig.finishRule.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD6DEEC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC141B24),
                        border = BorderStroke(0.8.dp, Color(0x38FFFFFF))
                    ) {
                        Text(
                            text = "نوبت ${PersianDigits.format(state.turnNumber)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE5E7EB),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                // ۲. نوار وضعیت بازیکنان (۲ تا ۴ بازیکن)
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("snakes_player_strip"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    state.players.forEach { player ->
                        SnakesPlayerStatusChip(
                            player = player,
                            isActive = !isFinished && player.playerId == activePlayer?.playerId,
                            isBot = player.playerId in botPlayerIds,
                            compact = isCompact
                        )
                    }
                }

                if (!errorFa.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // ۳. صفحه اصلی ۱۰×۱۰ با بنر شناور رویداد (بدون پرش عمودی صفحه)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    SnakesAndLaddersBoardView(
                        state = state,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 2.dp)
                    )

                    // بنر شناور و نیمه‌شفاف روی لبه بالای صفحه بازی
                    val lastSummary = state.lastEvent?.summaryFa?.takeIf { it.isNotBlank() }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = lastSummary != null && !isFinished && !isAwaitingSwap,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp, start = 14.dp, end = 14.dp)
                            .zIndex(8f)
                    ) {
                        if (lastSummary != null) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xD9101B18),
                                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.7f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier.testTag("snakes_event_banner")
                            ) {
                                Text(
                                    text = lastSummary,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (isCompact) 11.sp else 12.sp
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFFFFBF0),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // پوشش انتخاب هدف جابه‌جایی تاکتیکی (SWAP_CHOICE)
                    if (isAwaitingSwap && activePlayer != null) {
                        val targets = state.eligibleSwapTargets(activePlayer.playerId)
                        SnakesSwapChoiceOverlay(
                            actorName = activePlayer.displayName,
                            targets = targets,
                            enabled = canActNow,
                            onChooseTarget = { targetId -> onChooseSwapTarget(targetId) },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(12.dp)
                                .zIndex(10f)
                        )
                    }

                    // کارت نتیجه نهایی مسابقه (MATCH_FINISHED)
                    if (isFinished) {
                        SnakesFinishedOverlayCard(
                            state = state,
                            onRematch = onRematch,
                            onExit = onExit,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(10.dp)
                                .zIndex(12f)
                        )
                    }

                    if (animationsEnabled && lastEvt != null && !isFinished && (lastEvt.summaryFa.contains("مار") || lastEvt.summaryFa.contains("پله"))) {
                        val isLadder = lastEvt.summaryFa.contains("پله")
                        ImpactBurstEffect(
                            trigger = Pair(state.turnNumber, lastEvt.summaryFa),
                            style = if (isLadder) ImpactBurstStyle.STARBURST else ImpactBurstStyle.EXPLOSION,
                            size = 110.dp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .zIndex(9f)
                        )
                        FloatingDeltaPopup(
                            text = if (isLadder) "پله!" else "مار!",
                            trigger = Pair(state.turnNumber, lastEvt.summaryFa),
                            positive = isLadder,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(bottom = 44.dp)
                                .zIndex(11f)
                        )
                    }
                }

                // ۴. کنترل پایین: تاس خوانا + دکمه «ریختن تاس»
                if (!isFinished) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xE011191D),
                        border = BorderStroke(
                            width = if (canActNow && isAwaitingRoll) 1.5.dp else 0.9.dp,
                            color = if (canActNow && isAwaitingRoll) SaffronGold else Color(0x44FFFFFF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (isCompact) 2.dp else 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = if (isCompact) 6.dp else 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Dice3D(
                                value = state.lastDiceValue ?: 6,
                                size = if (isCompact) 42.dp else 48.dp,
                                rollTrigger = if (animationsEnabled) Pair(state.turnNumber, state.lastDiceValue) else null,
                                crimsonFaces = setOf(1, 6),
                                hapticsEnabled = false,
                                modifier = Modifier.testTag("snakes_dice_face")
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isAwaitingSwap -> "انتخاب جابه‌جایی برای ${activePlayer?.displayName.orEmpty()}"
                                        activePlayer != null && activePlayer.playerId in botPlayerIds ->
                                            "نوبت ربات: ${activePlayer.displayName}..."
                                        activePlayer != null -> "نوبت ${activePlayer.displayName}"
                                        else -> "در انتظار نوبت"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        state.consecutiveSixes > 0 ->
                                            "۶ پیاپی: ${PersianDigits.format(state.consecutiveSixes)} (سه ۶ = سوختن نوبت)"
                                        state.lastDiceValue != null ->
                                            "آخرین تاس: ${PersianDigits.format(state.lastDiceValue)}"
                                        else -> "برای شروع روی دکمه ریختن تاس بزنید"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD1D5DB),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = {
                                    haptics.lightTap()
                                    GameSfxSynthesizer.play(GameSfxCue.DICE_ROLL)
                                    onRollDice()
                                },
                                enabled = canActNow && isAwaitingRoll,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SaffronGold,
                                    contentColor = Color(0xFF1F1304)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("snakes_roll_dice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Casino,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ریختن تاس",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            ConfettiCannonOverlay(
                active = isFinished && animationsEnabled,
                modifier = Modifier.zIndex(20f)
            )
        }
    }
}

@Composable
private fun SnakesPlayerStatusChip(
    player: SnakesAndLaddersPlayerState,
    isActive: Boolean,
    isBot: Boolean,
    compact: Boolean
) {
    val accent = snakesPlayerColor(player.colorIndex)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) Color(0xEC1B2C24) else Color(0xCC12171E),
        border = BorderStroke(
            width = if (isActive) 1.6.dp else 0.9.dp,
            color = if (isActive) SaffronGold else accent.copy(alpha = 0.65f)
        ),
        modifier = Modifier.testTag("snakes_player_chip_${player.playerId.value}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(1.dp, Color.White, CircleShape)
            )
            Text(
                text = player.displayName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 78.dp)
            )
            if (isBot) {
                Icon(
                    imageVector = Icons.Filled.SmartToy,
                    contentDescription = "ربات",
                    tint = Color(0xFF93C5FD),
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = "خانه ${PersianDigits.format(player.position)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (isActive) SaffronGold else Color(0xFFD1D5DB),
                maxLines = 1
            )
            if (player.shields > 0) {
                Text(
                    text = "🛡${PersianDigits.format(player.shields)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color(0xFF7DD3FC),
                    maxLines = 1
                )
            }
            if (player.frozenTurns > 0) {
                Text(
                    text = "❄",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color(0xFF5EEAD4),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SnakesSwapChoiceOverlay(
    actorName: String,
    targets: List<SnakesAndLaddersPlayerState>,
    enabled: Boolean,
    onChooseTarget: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 8.dp),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 340.dp)
            .testTag("snakes_swap_choice_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "جابه‌جایی تاکتیکی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "$actorName، می‌توانید جای مهره خود را با یکی از حریفان عوض کنید:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            targets.forEach { target ->
                val accent = snakesPlayerColor(target.colorIndex)
                Surface(
                    onClick = { onChooseTarget(target.playerId.value) },
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("snakes_swap_target_${target.playerId.value}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Text(
                                text = target.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "خانه ${PersianDigits.format(target.position)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = { onChooseTarget(null) },
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("snakes_swap_skip_button")
            ) {
                Text("رد کردن جابه‌جایی")
            }
        }
    }
}

@Composable
private fun SnakesFinishedOverlayCard(
    state: SnakesAndLaddersState,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val winner = state.winnerPlayerId?.let { state.playerById(it) }
    val rankedPlayers = if (state.rankedPlayerIds.isNotEmpty()) {
        state.rankedPlayerIds.mapNotNull { state.playerById(it) }
    } else {
        state.players.sortedByDescending { it.position }
    }

    ElevatedCard(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .testTag("snakes_finished_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = SaffronGold.copy(alpha = 0.2f),
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFFB45309),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = if (winner != null) "برنده: ${winner.displayName}!" else "پایان مسابقه",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            state.finishReason?.let { reason ->
                Text(
                    text = reason.titleFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            rankedPlayers.forEachIndexed { idx, p ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (idx == 0) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${PersianDigits.format(idx + 1)}.",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(snakesPlayerColor(p.colorIndex))
                                )
                                Text(
                                    text = p.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "خانه ${PersianDigits.format(p.position)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "پله: ${PersianDigits.format(p.laddersClimbed)} • مار: ${PersianDigits.format(p.snakesBitten)} • سپر: ${PersianDigits.format(p.shieldsUsed)} • جابه‌جایی: ${PersianDigits.format(p.swapsMade)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("snakes_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("خروج")
                }
                Button(
                    onClick = onRematch,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("snakes_rematch_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("بازی مجدد")
                }
            }
        }
    }
}
