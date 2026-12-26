package com.example.ui.sheryadetnare

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.sheryadetnare.ReciteJudgeOutcome
import com.example.game.sheryadetnare.SherYadetNareMode
import com.example.game.sheryadetnare.SherYadetNareOutcome
import com.example.game.sheryadetnare.SherYadetNarePhase
import com.example.game.sheryadetnare.SherYadetNareState
import com.example.governance.PlayerId
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.FloatingDeltaPopup
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar
import com.example.ui.theme.GameSurfaceTheme
import com.example.ui.theme.GameTableBackground

private val GoldBorder = Color(0xFFD9A441)
private val SuccessEmerald = Color(0xFF15803D)
private val ErrorCrimson = Color(0xFFB91C1C)

/**
 * صفحه کامل ۳ فازه بازی «شعر یادت نره» (RTL-first، سازگار با گوشی‌های ۳۶۰×۶۴۰).
 * تمامی قواعد، امتیازدهی و زمان‌بندی‌ها از [SherYadetNareState] خوانده می‌شوند.
 */
@Composable
fun SherYadetNareGameplayScreen(
    state: SherYadetNareState,
    logicalNowMs: Long,
    localPlayerId: PlayerId?,
    canActThisTurn: Boolean,
    botPlayerIds: Set<PlayerId> = emptySet(),
    onUseHint: () -> Unit,
    onSubmitChoice: (Int) -> Unit,
    onJudgeRecite: (ReciteJudgeOutcome) -> Unit,
    onNextTurn: () -> Unit,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePlayer = state.activePlayerId?.let { state.players[it] }
    val isActiveBot = state.activePlayerId in botPlayerIds
    val remainingSec = state.remainingTurnSeconds(logicalNowMs) ?: state.config.turnDurationSec
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val isFinished = state.phase == SherYadetNarePhase.MATCH_FINISHED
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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top scoreboard strip
        SherYadetNareScoreboardStrip(
            turnOrder = state.turnOrder,
            players = state.players,
            activePlayerId = state.activePlayerId,
            botPlayerIds = botPlayerIds
        )

        when (state.phase) {
            SherYadetNarePhase.AWAITING_ANSWER -> {
                val prompt = state.currentPrompt ?: return@GameTableBackground
                val hintsRemaining = activePlayer?.hintsRemaining ?: 0
                val canUseHint = canActThisTurn && !isActiveBot && hintsRemaining > 0 && !state.usedHintThisTurn

                // Active player banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isActiveBot) {
                                "نوبت ربات: ${activePlayer?.displayName.orEmpty()}"
                            } else {
                                "نوبت: ${activePlayer?.displayName.orEmpty()}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.config.mode.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }

                // Logical countdown timer bar
                SherYadetNareTimerBar(
                    remainingSeconds = remainingSec,
                    totalSeconds = state.config.turnDurationSec
                )
                PulsingUrgentTimerBar(
                    remainingSeconds = remainingSec,
                    totalSeconds = state.config.turnDurationSec,
                    barHeight = 8.dp
                )

                // Illuminated masked couplet card
                IlluminatedCoupletCard(
                    couplet = prompt.couplet,
                    firstHemistich = prompt.maskedFirstHemistichFa,
                    secondHemistich = prompt.maskedSecondHemistichFa,
                    isRevealed = false,
                    roundNumber = state.roundNumber
                )

                if (state.config.mode == SherYadetNareMode.MISSING_WORD_CHOICE) {
                    // 50/50 Hint button
                    OutlinedButton(
                        onClick = onUseHint,
                        enabled = canUseHint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sher_use_hint_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (canUseHint) GoldBorder else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TipsAndUpdates,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.usedHintThisTurn) {
                                "راهنمایی ۵۰/۵۰ فعال شد (۷۰٪ امتیاز)"
                            } else {
                                "راهنمایی ۵۰/۵۰ (${PersianDigits.format(hintsRemaining)})"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 4 large tappable option cards
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        prompt.optionsFa.forEachIndexed { idx, optionText ->
                            val isEliminated = idx in state.eliminatedOptionIndices
                            val enabled = canActThisTurn && !isActiveBot && !isEliminated
                            Surface(
                                onClick = {
                                    GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                                    onSubmitChoice(idx)
                                },
                                enabled = enabled,
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    isEliminated -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                                },
                                border = BorderStroke(
                                    width = 1.2.dp,
                                    color = if (isEliminated) {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    } else {
                                        GoldBorder.copy(alpha = 0.55f)
                                    }
                                ),
                                tonalElevation = if (isEliminated) 0.dp else 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("sher_option_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isEliminated) {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = PersianDigits.format(idx + 1),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isEliminated) {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = optionText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (isEliminated) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (isEliminated) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // PARTY_RECITE mode
                    var showJudgePeek by remember(state.turnNumber) { mutableStateOf(false) }

                    OutlinedButton(
                        onClick = onUseHint,
                        enabled = canUseHint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sher_use_hint_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.TipsAndUpdates, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.usedHintThisTurn) {
                                "سرنخ ادبی نمایش داده شد (۷۰٪ امتیاز)"
                            } else {
                                "راهنمایی (${PersianDigits.format(hintsRemaining)})"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (state.revealedHintTextFa != null || state.revealedFirstLetterFa != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x28D9A441),
                            border = BorderStroke(1.dp, GoldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                state.revealedFirstLetterFa?.takeIf { it.isNotBlank() }?.let { letter ->
                                    Text(
                                        text = "حرف نخست: «$letter»",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                state.revealedHintTextFa?.takeIf { it.isNotBlank() }?.let { hint ->
                                    Text(
                                        text = hint,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Collapsed-by-default answer peek for judge/group
                    Surface(
                        onClick = { showJudgePeek = !showJudgePeek },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sher_judge_peek_toggle")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (showJudgePeek) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (showJudgePeek) "پنهان‌کردن پاسخ داور" else "نمایش پاسخ برای داور",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (showJudgePeek) {
                                Text(
                                    text = "پاسخ درست: «${prompt.couplet.missingPhraseFa}»",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SuccessEmerald
                                )
                            }
                        }
                    }

                    // Judge confirmation buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BeveledGameButton(
                            text = "درست!",
                            onClick = {
                                GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                                onJudgeRecite(ReciteJudgeOutcome.CORRECT)
                            },
                            enabled = canActThisTurn || (localPlayerId != null && localPlayerId != state.activePlayerId),
                            icon = Icons.Filled.CheckCircle,
                            topColor = SuccessEmerald,
                            bottomLipColor = Color(0xFF065F46),
                            contentColor = Color.White,
                            cornerRadius = 16.dp,
                            lipDepth = 5.dp,
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) {}
                                .testTag("sher_judge_correct_button")
                        )

                        BeveledGameButton(
                            text = "خطا! (یادت رفت)",
                            onClick = {
                                GameSfxSynthesizer.play(GameSfxCue.HIT_EXPLOSION)
                                onJudgeRecite(ReciteJudgeOutcome.FORGOT)
                            },
                            enabled = canActThisTurn || (localPlayerId != null && localPlayerId != state.activePlayerId),
                            icon = Icons.Filled.ErrorOutline,
                            topColor = ErrorCrimson,
                            bottomLipColor = Color(0xFF991B1B),
                            contentColor = Color.White,
                            cornerRadius = 16.dp,
                            lipDepth = 5.dp,
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) {}
                                .testTag("sher_judge_forgot_button")
                        )
                    }
                }
            }

            SherYadetNarePhase.TURN_REVEAL -> {
                val record = state.lastTurnRecord ?: return@GameTableBackground
                val totalEarned = record.pointsAwarded + record.streakBonusAwarded
                val (bannerTitle, bannerColor) = when (record.outcome) {
                    SherYadetNareOutcome.CORRECT -> "آفرین! درست بود" to SuccessEmerald
                    SherYadetNareOutcome.CORRECT_WITH_HINT -> "درست با راهنمایی" to Color(0xFF0E7490)
                    SherYadetNareOutcome.WRONG_ANSWER -> "پاسخ نادرست" to ErrorCrimson
                    SherYadetNareOutcome.TIME_EXPIRED -> "پایان زمان" to Color(0xFFB45309)
                    SherYadetNareOutcome.SKIPPED -> "یادت رفت!" to ErrorCrimson
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bannerColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.4.dp, bannerColor.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = bannerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = bannerColor
                        )
                        Text(
                            text = if (totalEarned > 0) {
                                "+${PersianDigits.format(totalEarned)} امتیاز" +
                                    if (record.streakBonusAwarded > 0) {
                                        " (شامل +${PersianDigits.format(record.streakBonusAwarded)} زنجیره)"
                                    } else {
                                        ""
                                    }
                            } else {
                                "بدون امتیاز در این نوبت"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    var coupletFlipped by remember(record.turnNumber) {
                        mutableStateOf(!animationsEnabled || GamePacingConfig.instantForTests)
                    }
                    LaunchedEffect(record.turnNumber, animationsEnabled) {
                        if (!coupletFlipped) coupletFlipped = true
                    }
                    Card3DFlip(
                        isFaceUp = coupletFlipped,
                        flipDurationMs = if (GamePacingConfig.instantForTests || !animationsEnabled) 0 else 520,
                        backContent = {
                            IlluminatedCoupletCard(
                                couplet = record.couplet,
                                firstHemistich = record.couplet.firstHemistichFa,
                                secondHemistich = record.couplet.secondHemistichFa,
                                isRevealed = false,
                                roundNumber = record.roundNumber
                            )
                        },
                        frontContent = {
                            IlluminatedCoupletCard(
                                couplet = record.couplet,
                                firstHemistich = record.couplet.firstHemistichFa,
                                secondHemistich = record.couplet.secondHemistichFa,
                                isRevealed = true,
                                roundNumber = record.roundNumber
                            )
                        }
                    )
                    if (totalEarned > 0 && animationsEnabled && !GamePacingConfig.instantForTests) {
                        FloatingDeltaPopup(
                            text = "+${PersianDigits.format(totalEarned)} امتیاز!",
                            trigger = "sher_pts_${record.turnNumber}_$totalEarned",
                            positive = true,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .zIndex(10f)
                        )
                    }
                }

                if (record.couplet.hintTextFa.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = record.couplet.hintTextFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Button(
                    onClick = onNextTurn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("sher_next_turn_button")
                ) {
                    Text(
                        text = "نوبت بعدی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            SherYadetNarePhase.MATCH_FINISHED -> {
                val winnerNames = state.winningPlayerIds
                    .mapNotNull { state.players[it]?.displayName }
                    .distinct()
                    .joinToString(" و ")
                    .ifBlank { "—" }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sher_finished_section"),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0x28D9A441),
                        border = BorderStroke(1.8.dp, GoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = GoldBorder,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (state.isTie) "مسابقه مساوی شد!" else "قهرمان شب شعر!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = winnerNames,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    state.standings.forEach { st ->
                        val ps = state.players[st.playerId]
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            border = BorderStroke(
                                width = if (st.rank == 1) 1.5.dp else 1.dp,
                                color = if (st.rank == 1) GoldBorder else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "#${PersianDigits.format(st.rank)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        color = if (st.rank == 1) GoldBorder else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column {
                                        Text(
                                            text = ps?.displayName ?: st.playerId.value,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (ps != null) {
                                            Text(
                                                text = "درست: ${PersianDigits.format(ps.correctCount)} • بهترین زنجیره: ${PersianDigits.format(ps.bestStreak)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${PersianDigits.format(st.totalScore)} امتیاز",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPlayAgain,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sher_play_again_button")
                        ) {
                            Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("بازی مجدد", fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = onExit,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sher_exit_button")
                        ) {
                            Text("خروج", fontWeight = FontWeight.Bold)
                        }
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
