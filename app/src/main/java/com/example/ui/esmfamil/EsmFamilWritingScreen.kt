package com.example.ui.esmfamil

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.CompactGamePhaseTimerPill
import com.example.ui.components.GameAtmosphereOverlay
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.components.GameTableAtmosphere
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.components.rememberSyncedCountdownRemainingMs
import com.example.ui.motion.PulsingUrgentTimerBar
import com.example.ui.session.LocalSessionChatAction

private val PERSIAN_ALPHABET_WHEEL_LETTERS = listOf(
    "ا", "ب", "پ", "ت", "ج", "چ", "د", "ر", "س", "ش", "ع", "ف", "ک", "گ", "ل", "م", "ن", "و", "ه", "ی"
)

/**
 * صفحه نوشتن پاسخ‌ها (`WRITING`) و حالت قفل هم‌زمان و جمع‌آوری (`LOCKED_COLLECTING`) بازی «اسم فامیل».
 * تمام پاسخ‌ها تا لحظه استاپ/قفل به‌طور محلی در `LocalPrivateDraftController` نگهداری می‌شوند.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EsmFamilWritingScreen(
    snapshot: LiveSessionUiSnapshot,
    esmState: EsmFamilMatchState,
    onDraftChanged: (category: String, value: String) -> Unit,
    onPressStop: () -> Unit,
    onProposeEarlyTermination: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val round = esmState.currentRound ?: return
    val isLockedCollecting = esmState.phase == EsmFamilRoundPhase.LOCKED_COLLECTING
    val hasLocalPressedStop = snapshot.localPlayerId in round.stopVotes ||
        snapshot.localPlayerId in round.flushedPlayers
    val inputsEnabled = !isLockedCollecting && !hasLocalPressedStop
    val draftEntries = snapshot.localDraftSnapshot?.entries.orEmpty()
    var showMenu by remember { mutableStateOf(false) }

    val roundTimeLimitMs = esmState.config.roundTimeLimitMs
    val fallbackRemainingMs = roundTimeLimitMs?.let { limitMs ->
        val elapsed = (snapshot.currentMonotonicMs - round.startedAtLogicalMs).coerceAtLeast(0L)
        (limitMs - elapsed).coerceAtLeast(0L)
    }
    val baseRoundRemainingMs = if (esmState.phase == EsmFamilRoundPhase.WRITING && roundTimeLimitMs != null) {
        snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.ESMFAMIL_ROUND] ?: fallbackRemainingMs
    } else {
        null
    }
    val liveRemainingMs = rememberSyncedCountdownRemainingMs(
        phaseInstanceKey = "esm:${snapshot.roomState.roomId?.value}:${snapshot.roomState.completedMatchCount}:${round.roundIndex}:${round.startedAtLogicalMs}",
        baseRemainingMs = baseRoundRemainingMs,
        isActive = esmState.phase == EsmFamilRoundPhase.WRITING && roundTimeLimitMs != null
    )

    val tabletopAnimationsEnabled = LocalTabletopAnimationsEnabled.current
    var wheelSkipped by remember(round.roundIndex, round.startedAtLogicalMs) { mutableStateOf(false) }
    val wheelProgress = remember(round.roundIndex, round.startedAtLogicalMs) { Animatable(0f) }
    val badgePopScale = remember(round.roundIndex, round.startedAtLogicalMs) { Animatable(1f) }
    LaunchedEffect(round.roundIndex, round.startedAtLogicalMs, tabletopAnimationsEnabled, wheelSkipped) {
        if (!tabletopAnimationsEnabled || wheelSkipped || isLockedCollecting || hasLocalPressedStop) {
            wheelProgress.snapTo(12f)
            badgePopScale.snapTo(1f)
        } else {
            wheelProgress.snapTo(0f)
            wheelProgress.animateTo(
                targetValue = 12f,
                animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
            )
            badgePopScale.snapTo(1.14f)
            badgePopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }
    val wheelStep = wheelProgress.value.toInt().coerceIn(0, 12)
    val wheelSpinning = tabletopAnimationsEnabled && !wheelSkipped && wheelStep < 12 && !isLockedCollecting && !hasLocalPressedStop
    val wheelSpinLetter = PERSIAN_ALPHABET_WHEEL_LETTERS[(round.roundIndex * 3 + wheelStep) % PERSIAN_ALPHABET_WHEEL_LETTERS.size]
    val wheelRingRotation = if (wheelSpinning) (wheelProgress.value / 12f) * 360f else 0f

    GameBackdropScaffold(
        gameId = "esm_famil",
        modifier = modifier
    ) {
    GameAtmosphereOverlay(
        atmosphere = GameTableAtmosphere.DAYLIGHT_COUNCIL,
        overlayAlpha = 0.28f
    )
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("esm_famil_writing_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
                ),
                title = {
                    Column {
                        Text(
                            text = "راند ${PersianDigits.format(round.roundIndex)} از ${PersianDigits.format(esmState.config.totalRounds)}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.testTag("writing_round_indicator")
                        )
                        Text(
                            text = "اسم فامیل • پیش‌نویس خصوصی محلی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    LocalSessionChatAction.current?.invoke()
                    if (liveRemainingMs != null) {
                        CompactGamePhaseTimerPill(
                            remainingMs = liveRemainingMs,
                            urgentThresholdSec = 5,
                            warningThresholdSec = 15,
                            unitSuffix = "ث",
                            testTag = "round_timer_chip",
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("in_game_menu_button")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "گزینه‌های مسابقه")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("درخواست پایان زودهنگام بازی") },
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onProposeEarlyTermination()
                                },
                                modifier = Modifier.testTag("early_termination_menu_button")
                            )
                            DropdownMenuItem(
                                text = { Text("خروج امن از اتاق") },
                                onClick = {
                                    showMenu = false
                                    onRequestLeaveRoom()
                                },
                                modifier = Modifier.testTag("in_game_leave_menu_button")
                            )
                        }
                    }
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onPressStop,
                        enabled = inputsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .heightIn(min = 56.dp)
                            .testTag("press_stop_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = if (isLockedCollecting) Icons.Filled.Lock else Icons.Filled.PanTool,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        val btnLabel = when {
                            isLockedCollecting -> "قفل شد! در حال جمع‌آوری پاسخ‌ها..."
                            hasLocalPressedStop -> "استپ شما ثبت شد — منتظر سایر بازیکنان"
                            else -> "استپ!"
                        }
                        Text(
                            text = btnLabel,
                            style = MaterialTheme.typography.titleMedium
                        )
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
                    .testTag("writing_category_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // بنر رأی‌گیری پایان زودهنگام یا کول‌داون در صورت فعال بودن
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

                // نوار زمان‌بندی پویا با پالس در ۵ ثانیه پایانی
                if (liveRemainingMs != null && roundTimeLimitMs != null && esmState.phase == EsmFamilRoundPhase.WRITING) {
                    item(key = "pulsing_timer_bar") {
                        val remSec = ((liveRemainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
                        val totSec = ((roundTimeLimitMs + 999L) / 1_000L).toInt().coerceAtLeast(1)
                        PulsingUrgentTimerBar(
                            remainingSeconds = remSec,
                            totalSeconds = totSec,
                            barHeight = 8.dp
                        )
                    }
                }

                // برگه‌ی دفترچه با مهر قرمز حرف هدف فارسی و پیشرفت استپ (با گردونه الفبای قابل رد کردن)
                item(key = "letter_header") {
                    EsmFamilNotebookSheetSurface(
                        showSpiralBinding = true,
                        showMarginLine = true,
                        lineSpacingDp = 24.dp,
                        cornerRadius = 22.dp,
                        contentPaddingTop = 26.dp,
                        contentPaddingBottom = 16.dp,
                        contentPaddingStart = 24.dp,
                        contentPaddingEnd = 16.dp,
                        modifier = Modifier.pointerInput(wheelSpinning) {
                            if (wheelSpinning) {
                                detectTapGestures { wheelSkipped = true }
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            EsmFamilStampedLetterSeal(
                                letter = round.letter,
                                scale = if (wheelSpinning) 0.96f else badgePopScale.value,
                                rotationDegrees = if (wheelSpinning) (wheelRingRotation - 360f) else -4f,
                                wheelSpinning = wheelSpinning
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "حرف این راند: «${round.letter}»",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = EsmFamilNotebookPalette.InkPrimary
                                    )
                                    if (wheelSpinning) {
                                        Surface(
                                            shape = CircleShape,
                                            color = EsmFamilNotebookPalette.PenAmberSoft,
                                            border = BorderStroke(1.dp, EsmFamilNotebookPalette.PenAmber)
                                        ) {
                                            Text(
                                                text = wheelSpinLetter,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = EsmFamilNotebookPalette.PenAmber,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = EsmFamilNotebookPalette.SealCrimsonFill,
                                    border = BorderStroke(1.dp, EsmFamilNotebookPalette.SealCrimson.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "استپ: ${PersianDigits.format(round.stopVotes.size)} از ${PersianDigits.format(round.effectiveStopThreshold)} نفر",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EsmFamilNotebookPalette.SealCrimson,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("stop_progress_chip")
                                    )
                                }
                            }
                        }
                    }
                }

                // بنر قفل هم‌زمان در مرحله LOCKED_COLLECTING
                if (isLockedCollecting) {
                    item(key = "locked_banner") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("locked_collecting_banner"),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "قفل شد! در حال جمع‌آوری پاسخ‌ها...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = "پاسخ ثبت‌شده: ${PersianDigits.format(round.flushedPlayers.size)} از ${PersianDigits.format(esmState.activePlayerIds.size)} بازیکن",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // فیلدهای ورودی هر ستون (کاملاً RTL با وضعیت هم‌زمان محلی برای جلوگیری از پرش مکان‌نما)
                itemsIndexed(
                    items = esmState.config.categories,
                    key = { index, category -> "${snapshot.roomState.roomId?.value}-${round.roundIndex}-${round.startedAtLogicalMs}-$index-$category" }
                ) { index, category ->
                    val draftValue = draftEntries[category].orEmpty()
                    var localFieldValue by remember(snapshot.roomState.roomId?.value, round.roundIndex, round.startedAtLogicalMs, category) {
                        mutableStateOf(
                            TextFieldValue(
                                text = draftValue,
                                selection = TextRange(draftValue.length)
                            )
                        )
                    }
                    var hasEditedLocally by remember(snapshot.roomState.roomId?.value, round.roundIndex, round.startedAtLogicalMs, category) {
                        mutableStateOf(draftValue.isNotEmpty())
                    }

                    // فقط هنگام بازیابی اولیه یا پس از قفل‌شدن دور همگام‌سازی کن؛ هرگز وسط تایپ فعال بازیکن بازنویسی نکن
                    LaunchedEffect(draftValue, inputsEnabled) {
                        if (!inputsEnabled) {
                            if (draftValue != localFieldValue.text) {
                                localFieldValue = TextFieldValue(
                                    text = draftValue,
                                    selection = TextRange(draftValue.length)
                                )
                            }
                        } else if (!hasEditedLocally && draftValue.isNotEmpty()) {
                            localFieldValue = TextFieldValue(
                                text = draftValue,
                                selection = TextRange(draftValue.length)
                            )
                            hasEditedLocally = true
                        }
                    }

                    EsmFamilNotebookSheetSurface(
                        showSpiralBinding = false,
                        showMarginLine = true,
                        lineSpacingDp = 26.dp,
                        cornerRadius = 14.dp,
                        contentPaddingTop = 8.dp,
                        contentPaddingBottom = 8.dp,
                        contentPaddingStart = 24.dp,
                        contentPaddingEnd = 10.dp
                    ) {
                        OutlinedTextField(
                            value = localFieldValue,
                            onValueChange = { nextValue ->
                                hasEditedLocally = true
                                localFieldValue = nextValue
                                onDraftChanged(category, nextValue.text)
                            },
                            enabled = inputsEnabled,
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(
                                textDirection = TextDirection.Rtl,
                                color = EsmFamilNotebookPalette.InkPrimary,
                                fontWeight = FontWeight.Medium
                            ),
                            label = {
                                Text(
                                    text = "${PersianDigits.format(index + 1)}. $category",
                                    color = EsmFamilNotebookPalette.SealCrimson,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            placeholder = {
                                Text(
                                    text = "واژه‌ای با حرف «${round.letter}»...",
                                    color = EsmFamilNotebookPalette.InkPlaceholder
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = EsmFamilNotebookPalette.InkPrimary,
                                unfocusedTextColor = EsmFamilNotebookPalette.InkPrimary,
                                disabledTextColor = EsmFamilNotebookPalette.InkSecondary,
                                focusedBorderColor = EsmFamilNotebookPalette.SealCrimson,
                                unfocusedBorderColor = EsmFamilNotebookPalette.RuledLine.copy(alpha = 0.7f),
                                disabledBorderColor = EsmFamilNotebookPalette.PaperEdge,
                                cursorColor = EsmFamilNotebookPalette.SealCrimson,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedLabelColor = EsmFamilNotebookPalette.SealCrimson,
                                unfocusedLabelColor = EsmFamilNotebookPalette.InkSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("draft_input_$index")
                        )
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
