package com.example.ui.chaharbarg

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.theme.ChaharBargCaptureTeal
import com.example.ui.theme.ChaharBargSurEmerald
import com.example.ui.theme.SaffronGold
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.session.LiveSessionUiSnapshot

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChaharBargResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    cbState: ChaharBargMatchState,
    onAdvanceNextHand: () -> Unit,
    onReturnToLobby: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
    onReplaySoloMatch: () -> Unit = onReturnToLobby
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val room = snapshot.roomState
    val isMatchFinished = cbState.phase == ChaharBargPhase.MATCH_FINISHED
    val isSoloAiSession = remember(room.activeParticipants, snapshot.localPlayerId) {
        val active = room.activeParticipants
        active.any { BotPlayerCatalog.isBotPlayerId(it.playerId) } &&
            active.all { it.playerId == snapshot.localPlayerId || BotPlayerCatalog.isBotPlayerId(it.playerId) }
    }
    val isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val canControlMatch = room.mode != RoomGovernanceMode.PLAYER_HOST || isHumanHost
    val lastHand = cbState.completedHands.lastOrNull()

    GameBackdropScaffold(gameId = "chahar_barg") {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99060B14))
    )
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("chahar_barg_results_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Text(
                        text = if (isMatchFinished) {
                            "نتیجه نهایی چهاربرگ / پاسور"
                        } else {
                            "دست ${PersianDigits.format(cbState.handIndex)} • خلاصه امتیازات"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                },
                actions = {
                    IconButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج از اتاق"
                        )
                    }
                }
            )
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
                    .navigationBarsPadding()
                    .testTag("chahar_barg_results_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (room.activeVote?.isOpen == true) {
                    item(key = "cb_res_early_vote") {
                        ChaharBargEarlyTerminationBanner(
                            vote = room.activeVote,
                            localPlayerId = snapshot.localPlayerId,
                            onVote = onCastEarlyTerminationVote
                        )
                    }
                }

                item(key = "cb_winner_card") {
                    val topStanding = cbState.standings.firstOrNull()
                    val winnerText = if (cbState.isTeamMode && topStanding != null) {
                        val winningTeam = cbState.teamAssignmentsByPlayer[topStanding.playerId]
                        winningTeam?.titleFa ?: "تیم برتر"
                    } else {
                        topStanding?.playerId?.let {
                            room.participants[it]?.displayName ?: it.value
                        } ?: "نامشخص"
                    }

                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chahar_barg_winner_banner"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = Color(0xEB0B1322),
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.2.dp, SaffronGold.copy(alpha = 0.72f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = SaffronGold
                                )
                                Text(
                                    text = if (isMatchFinished) {
                                        "قهرمان نهایی: $winnerText"
                                    } else {
                                        "پیشتاز تا پایان دست ${PersianDigits.format(cbState.handIndex)}: $winnerText"
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                            }
                            if (lastHand != null) {
                                Text(
                                    text = lastHand.finishReasonFa,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFE6ECF6)
                                )
                                if (lastHand.leftoverTableCardsSwept.isNotEmpty()) {
                                    Text(
                                        text = "جاروی آخر زمین: ${PersianDigits.format(lastHand.leftoverTableCardsSwept.size)} کارت به آخرین جمع‌کننده رسید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFB8C4D8)
                                    )
                                }
                            }
                        }
                    }
                }

                if (lastHand != null) {
                    val myScorerKey = cbState.scorerKeyFor(snapshot.localPlayerId)
                    val cardPaperBg = Color.White
                    val cardPrimaryInk = Color(0xFF1C1B1F)
                    val cardMutedInk = Color(0xFF74777F)
                    val cardCrimsonAccent = Color(0xFFB71C1C)

                    item(key = "cb_hand_breakdown") {
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cb_hand_breakdown_card"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = cardPaperBg,
                                contentColor = cardPrimaryInk
                            ),
                            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "دست ${PersianDigits.format(lastHand.handIndex)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cardPrimaryInk,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (lastHand.scorerBreakdowns.size == 2) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        lastHand.scorerBreakdowns.forEach { bd ->
                                            val isMySide = bd.scorerKey == myScorerKey
                                            val sideLabel = when {
                                                lastHand.isTeamMode && isMySide -> "امتیاز ما"
                                                lastHand.isTeamMode -> "امتیاز حریف"
                                                isMySide -> "امتیاز شما"
                                                else -> room.participants[bd.memberPlayerIds.firstOrNull()]?.displayName ?: "حریف"
                                            }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                                            ) {
                                                Text(
                                                    text = sideLabel,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cardPrimaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = PersianDigits.format(bd.cumulativeAfterHand),
                                                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 38.sp),
                                                    fontWeight = FontWeight.Black,
                                                    color = if (isMySide) Color(0xFF0A4F4D) else cardPrimaryInk
                                                )
                                                Text(
                                                    text = "\u2066+${PersianDigits.format(bd.handTotalPoints)}\u2069 این دست",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cardMutedInk
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = Color(0xFFE6E8EE))
                                }

                                lastHand.scorerBreakdowns.forEach { bd ->
                                    val isMySide = bd.scorerKey == myScorerKey
                                    val memberNames = bd.memberPlayerIds.joinToString(" و ") { pid ->
                                        room.participants[pid]?.displayName ?: pid.value.take(6)
                                    }
                                    val header = if (bd.scorerKey.startsWith("TEAM_")) {
                                        val prefix = if (isMySide) "امتیاز ما" else "امتیاز حریف"
                                        "$prefix • $memberNames"
                                    } else {
                                        memberNames.ifBlank { bd.scorerKey }
                                    }
                                    val scoringCards = remember(cbState.capturedCardsByScorer, bd.scorerKey) {
                                        chaharBargScoringCardsForDisplay(
                                            cbState.capturedCardsByScorer[bd.scorerKey].orEmpty()
                                        )
                                    }
                                    OutlinedCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("cb_breakdown_card_${bd.scorerKey}"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.outlinedCardColors(
                                            containerColor = Color(0xFFFAFBFD),
                                            contentColor = cardPrimaryInk
                                        ),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isMySide) ChaharBargCaptureTeal.copy(alpha = 0.55f) else Color(0xFFE0E4EC)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = header,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cardPrimaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "\u2066+${PersianDigits.format(bd.handTotalPoints)}\u2069 (کل: ${PersianDigits.format(bd.cumulativeAfterHand)})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isMySide) Color(0xFF0A665F) else cardCrimsonAccent
                                                )
                                            }

                                            // چک‌لیست کلاسیک و خوانای امتیازات دست (مورد کسب‌شده برجسته و باقی محو)
                                            FlowRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                ChaharBargScoreChecklistChip(
                                                    label = "هفت خاج",
                                                    earned = bd.mostClubsPoints > 0,
                                                    detail = "${PersianDigits.format(bd.clubCount)} گشنیز"
                                                )
                                                ChaharBargScoreChecklistChip(
                                                    label = "۱۰ لو",
                                                    earned = bd.hasTenDiamonds
                                                )
                                                ChaharBargScoreChecklistChip(
                                                    label = "۲ لو",
                                                    earned = bd.hasTwoClubs
                                                )
                                                ChaharBargScoreChecklistChip(
                                                    label = "${PersianDigits.format(bd.jackCount)} سرباز",
                                                    earned = bd.jackCount > 0
                                                )
                                                ChaharBargScoreChecklistChip(
                                                    label = "${PersianDigits.format(bd.aceCount)} آس",
                                                    earned = bd.aceCount > 0
                                                )
                                                ChaharBargScoreChecklistChip(
                                                    label = "${PersianDigits.format(bd.normalSurCount)} سور",
                                                    earned = bd.normalSurCount > 0,
                                                    highlightGold = bd.normalSurCount > 0
                                                )
                                                if (bd.jackSurCount > 0 || cbState.config.allowJackSur) {
                                                    ChaharBargScoreChecklistChip(
                                                        label = "${PersianDigits.format(bd.jackSurCount)} سور سرباز",
                                                        earned = bd.jackSurCount > 0,
                                                        highlightGold = bd.jackSurCount > 0
                                                    )
                                                }
                                            }

                                            if (scoringCards.isNotEmpty()) {
                                                HorizontalDivider(color = Color(0xFFE6E8EE))
                                                Text(
                                                    text = "کارت‌های امتیازآور (${PersianDigits.format(scoringCards.size)} برگ از ${PersianDigits.format(bd.capturedCount)}):",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cardMutedInk
                                                )
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    LazyRow(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("cb_scoring_cards_strip_${bd.scorerKey}"),
                                                        horizontalArrangement = Arrangement.spacedBy((-10).dp)
                                                    ) {
                                                        items(scoringCards) { card ->
                                                            StandardPlayingCardFace(
                                                                card = card,
                                                                cardWidth = 40.dp,
                                                                cardHeight = 56.dp
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "cb_standings") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "جدول رده‌بندی مسابقه",
                                style = MaterialTheme.typography.titleMedium
                            )
                            cbState.standings.forEach { st ->
                                val name = room.participants[st.playerId]?.displayName ?: st.playerId.value
                                val teamLabel = cbState.teamAssignmentsByPlayer[st.playerId]?.titleFa?.let { " ($it)" }.orEmpty()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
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
                                            text = "رتبه ${PersianDigits.format(st.rank)} — $name$teamLabel",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${PersianDigits.format(st.totalScore)} امتیاز",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "cb_results_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!isMatchFinished) {
                            Button(
                                onClick = onAdvanceNextHand,
                                enabled = canControlMatch,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFB71C1C),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("cb_next_hand_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ادامه بازی (شروع دست بعدی)", fontWeight = FontWeight.Bold)
                            }
                        } else if (isSoloAiSession) {
                            Button(
                                onClick = onReplaySoloMatch,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFB71C1C),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("cb_replay_solo_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("بازی مجدد", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onRequestLeaveRoom,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xD90B1322),
                                    contentColor = Color.White
                                ),
                                border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("cb_return_home_button")
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("بازگشت به خانه", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onReturnToLobby,
                                enabled = canControlMatch,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFB71C1C),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("cb_return_to_lobby_button")
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("بازگشت به لابی اتاق", fontWeight = FontWeight.Bold)
                            }
                        }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChaharBargEarlyTerminationBanner(
    vote: EarlyTerminationVoteState,
    localPlayerId: PlayerId,
    onVote: (Boolean) -> Unit
) {
    val myChoice = vote.votes[localPlayerId]
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cb_early_vote_banner"),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "رأی‌گیری پایان زودهنگام چهاربرگ",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onVote(true) },
                    enabled = myChoice == null,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cb_early_vote_yes")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("موافق")
                }
                OutlinedButton(
                    onClick = { onVote(false) },
                    enabled = myChoice == null,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cb_early_vote_no")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ادامه بازی")
                }
            }
        }
    }
}

@Composable
private fun ChaharBargScoreChecklistChip(
    label: String,
    earned: Boolean,
    detail: String? = null,
    highlightGold: Boolean = false
) {
    val bgColor = when {
        earned && highlightGold -> Color(0xFFFFF4D1)
        earned -> Color(0xFFE7F5EE)
        else -> Color(0xFFF3F4F7)
    }
    val textColor = when {
        earned && highlightGold -> Color(0xFF7B5400)
        earned -> Color(0xFF145A32)
        else -> Color(0xFF9EA2AC)
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (earned) 1.dp else 0.7.dp,
            color = if (earned) textColor.copy(alpha = 0.45f) else Color(0xFFE2E4EA)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (earned) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = if (detail != null) "$label • $detail" else label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (earned) FontWeight.Bold else FontWeight.Normal,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

private fun chaharBargScoringCardsForDisplay(
    captured: List<StandardPlayingCard>
): List<StandardPlayingCard> {
    if (captured.isEmpty()) return emptyList()
    return captured.filter { card ->
        card.suit == PlayingSuit.CLUBS ||
            card.rank == PlayingRank.ACE ||
            card.rank == PlayingRank.JACK ||
            (card.rank == PlayingRank.TEN && card.suit == PlayingSuit.DIAMONDS)
    }.sortedBy { card ->
        when {
            card.rank == PlayingRank.TEN && card.suit == PlayingSuit.DIAMONDS -> 0
            card.rank == PlayingRank.TWO && card.suit == PlayingSuit.CLUBS -> 1
            card.rank == PlayingRank.JACK -> 2
            card.rank == PlayingRank.ACE -> 3
            else -> 4 + card.rank.numericOrder
        }
    }
}

@Composable
fun ChaharBargLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("خروج از بازی چهاربرگ") },
        text = { Text("آیا مطمئن هستید که می‌خواهید اتاق بازی را ترک کنید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("خروج از اتاق")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ادامه بازی")
            }
        }
    )
}
