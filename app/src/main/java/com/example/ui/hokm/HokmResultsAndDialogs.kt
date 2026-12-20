package com.example.ui.hokm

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.hokm.HokmMatchState
import com.example.game.hokm.HokmPhase
import com.example.game.hokm.HokmTeamId
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.theme.ChaharBargSurEmerald
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldInkFallback

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HokmResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    hokmState: HokmMatchState,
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
    val isMatchFinished = hokmState.phase == HokmPhase.MATCH_FINISHED
    val isSoloAiSession = remember(room.activeParticipants, snapshot.localPlayerId) {
        val active = room.activeParticipants
        active.any { BotPlayerCatalog.isBotPlayerId(it.playerId) } &&
            active.all { it.playerId == snapshot.localPlayerId || BotPlayerCatalog.isBotPlayerId(it.playerId) }
    }
    val isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val canControlMatch = room.mode != RoomGovernanceMode.PLAYER_HOST || isHumanHost
    val lastHand = hokmState.completedHands.lastOrNull()

    com.example.ui.components.GameBackdropScaffold(gameId = "hokm") {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x99060B14))
        )
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("hokm_results_screen"),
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
                                "نتیجه نهایی بازی حکم"
                            } else {
                                "دست ${PersianDigits.format(hokmState.handIndex)} • خلاصه دست"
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
                        .testTag("hokm_results_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (room.activeVote?.isOpen == true) {
                        item(key = "hokm_res_early_vote") {
                            HokmEarlyTerminationBanner(
                                vote = room.activeVote,
                                localPlayerId = snapshot.localPlayerId,
                                onVote = onCastEarlyTerminationVote
                            )
                        }
                    }

                    item(key = "hokm_winner_card") {
                        val topStanding = hokmState.standings.firstOrNull()
                        val winnerText = if (hokmState.isTeamMode && topStanding != null) {
                            val myTeam = hokmState.teamAssignmentsByPlayer[snapshot.localPlayerId]
                            val winTeam = hokmState.teamAssignmentsByPlayer[topStanding.playerId]
                            if (winTeam == myTeam) "تیم ما (${winTeam?.titleFa ?: ""})" else winTeam?.titleFa ?: "تیم برتر"
                        } else {
                            topStanding?.playerId?.let {
                                room.participants[it]?.displayName ?: it.value
                            } ?: "نامشخص"
                        }

                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hokm_winner_banner"),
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
                                            "پیشتاز تا پایان دست ${PersianDigits.format(hokmState.handIndex)}: $winnerText"
                                        },
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                }
                                if (lastHand != null) {
                                    if (lastHand.isKot || lastHand.isHakemKot) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (lastHand.isHakemKot) SaffronGold else ChaharBargSurEmerald,
                                            modifier = Modifier.testTag("hokm_kot_badge")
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
                                                    tint = if (lastHand.isHakemKot) SaffronGoldInkFallback else PlayingCardIvoryFace
                                                )
                                                Text(
                                                    text = if (lastHand.isHakemKot) {
                                                        "حاکم‌کُت! +${PersianDigits.format(lastHand.pointsAwarded)} امتیاز"
                                                    } else {
                                                        "کُت! +${PersianDigits.format(lastHand.pointsAwarded)} امتیاز"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Black,
                                                    color = if (lastHand.isHakemKot) SaffronGoldInkFallback else PlayingCardIvoryFace
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = lastHand.finishReasonFa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFE6ECF6)
                                    )
                                }
                            }
                        }
                    }

                    if (lastHand != null) {
                        val myScorerKey = hokmState.scorerKeyFor(snapshot.localPlayerId)
                        val hakemName = room.participants[lastHand.hakemPlayerId]?.displayName
                            ?: lastHand.hakemPlayerId.value.take(6)

                        item(key = "hokm_hand_breakdown") {
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hokm_hand_breakdown_card"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF1C1B1F)
                                ),
                                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "جزئیات دست ${PersianDigits.format(lastHand.handIndex)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFF3EFE6),
                                            border = BorderStroke(0.8.dp, Color(0xFFD6BA80))
                                        ) {
                                            Text(
                                                text = "حکم: ${lastHand.trumpSuit.titleFa} ${lastHand.trumpSuit.symbol}\uFE0E • حاکم: $hakemName",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (lastHand.trumpSuit.isRed) Color(0xFFB71C1C) else Color(0xFF1C1B1F),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = Color(0xFFE6E8EE))

                                    if (lastHand.tricksByScorer.size == 2) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            lastHand.tricksByScorer.entries.forEach { (key, tricks) ->
                                                val isMySide = key == myScorerKey
                                                val sideLabel = when {
                                                    lastHand.isTeamMode && isMySide -> "تیم ما"
                                                    lastHand.isTeamMode -> "تیم حریف"
                                                    isMySide -> "شما"
                                                    else -> room.participants[PlayerId(key)]?.displayName ?: "حریف"
                                                }
                                                val cumScore = lastHand.cumulativeAfterHand[key] ?: 0
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = sideLabel,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${PersianDigits.format(cumScore)}/${PersianDigits.format(hokmState.config.targetMatchPoints)}",
                                                        style = MaterialTheme.typography.headlineMedium,
                                                        fontWeight = FontWeight.Black,
                                                        color = if (isMySide) Color(0xFF0A4F4D) else Color(0xFF1C1B1F)
                                                    )
                                                    Text(
                                                        text = "${PersianDigits.format(tricks)} دست برده",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFF5D6472)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        lastHand.tricksByScorer.entries.forEach { (key, tricks) ->
                                            val name = room.participants[PlayerId(key)]?.displayName ?: key.take(6)
                                            val cumScore = lastHand.cumulativeAfterHand[key] ?: 0
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${PersianDigits.format(tricks)} دست • کل: ${PersianDigits.format(cumScore)}/${PersianDigits.format(hokmState.config.targetMatchPoints)}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color(0xFF0A4F4D)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "hokm_standings") {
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
                                    text = "جدول امتیازات مسابقه (هدف: ${PersianDigits.format(hokmState.config.targetMatchPoints)} دست)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                hokmState.standings.forEach { st ->
                                    val name = room.participants[st.playerId]?.displayName ?: st.playerId.value
                                    val teamLabel = hokmState.teamAssignmentsByPlayer[st.playerId]?.let { team ->
                                        val isMyTeam = team == hokmState.teamAssignmentsByPlayer[snapshot.localPlayerId]
                                        if (isMyTeam) " (تیم ما)" else " (تیم حریف)"
                                    }.orEmpty()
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

                    item(key = "hokm_results_actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!isMatchFinished) {
                                val nextHakemName = hokmState.hakemPlayerId?.let {
                                    if (it == snapshot.localPlayerId) "شما" else room.participants[it]?.displayName ?: it.value.take(6)
                                } ?: ""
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
                                        .testTag("hokm_next_hand_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (nextHakemName.isNotBlank()) {
                                            "شروع دست بعدی (حاکم: $nextHakemName)"
                                        } else {
                                            "ادامه بازی (شروع دست بعدی)"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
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
                                        .testTag("hokm_replay_solo_button")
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
                                        .testTag("hokm_return_home_button")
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
                                        .testTag("hokm_return_to_lobby_button")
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
        HokmLeaveConfirmDialog(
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
fun HokmEarlyTerminationBanner(
    vote: EarlyTerminationVoteState,
    localPlayerId: PlayerId,
    onVote: (Boolean) -> Unit
) {
    val myChoice = vote.votes[localPlayerId]
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hokm_early_vote_banner"),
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
                    text = "رأی‌گیری پایان زودهنگام حکم",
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
                        .testTag("hokm_early_vote_yes")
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
                        .testTag("hokm_early_vote_no")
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
fun HokmLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("خروج از بازی حکم") },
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
