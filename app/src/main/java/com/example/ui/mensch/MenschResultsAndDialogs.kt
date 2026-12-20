package com.example.ui.mensch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.mensch.MenschColor
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschFinishReason
import com.example.game.mensch.MenschMatchState
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.carddeck.shortTabletopPlayerName
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.theme.SaffronGold

private fun resultColorAccent(color: MenschColor?): Color = when (color) {
    MenschColor.RED -> Color(0xFFD62839)
    MenschColor.BLUE -> Color(0xFF2563EB)
    MenschColor.GREEN -> Color(0xFF16A34A)
    MenschColor.YELLOW -> Color(0xFFEAB308)
    null -> Color(0xFF64748B)
}

/**
 * صفحه نتایج نهایی و جدول رتبه‌بندی بازی «منچ» با کنتراست بالا و جریان بازی مجدد تک‌نفره.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenschResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    menschState: MenschMatchState,
    onReturnToLobby: () -> Unit,
    onReplaySoloMatch: () -> Unit = {},
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val winners = menschState.standings.filter { it.rank == 1 }
    val winnerNames = winners.joinToString(" و ") { standing ->
        val pid = standing.playerId
        val raw = menschState.participants[pid]?.displayName ?: pid.value
        shortTabletopPlayerName(raw, pid).first
    }

    val isSoloAiSession = snapshot.roomState.participants.values.any {
        it.playerId != snapshot.localPlayerId && BotPlayerCatalog.isBotPlayerId(it.playerId)
    } && snapshot.roomState.participants.values.count { !BotPlayerCatalog.isBotPlayerId(it.playerId) } <= 1

    val finishReasonText = when (menschState.finishReason) {
        MenschFinishReason.ALL_PAWNS_FINISHED ->
            "تمام ۴ مهره برنده به خانه پایان رسیدند."
        MenschFinishReason.EARLY_TERMINATION ->
            "مسابقه با رأی‌گیری پایان زودهنگام به اتمام رسید."
        MenschFinishReason.INSUFFICIENT_ACTIVE_PLAYERS ->
            "مسابقه به دلیل کاهش تعداد بازیکنان فعال به پایان رسید."
        null -> "مسابقه منچ به پایان رسید."
    }

    GameBackdropScaffold(gameId = MenschConstants.GAME_ID) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("mensch_results_screen"),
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
                                text = "نتیجه نهایی منچ",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = finishReasonText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD6DEEC)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onRequestLeaveRoom,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mensch_results_leave_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "خروج امن از اتاق",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSoloAiSession) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 720.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onReplaySoloMatch,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("mensch_replay_solo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("بازی مجدد")
                                }
                                OutlinedButton(
                                    onClick = onRequestLeaveRoom,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("mensch_return_home_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Home,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("بازگشت به خانه")
                                }
                            }
                        } else {
                            Button(
                                onClick = onReturnToLobby,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 720.dp)
                                    .heightIn(min = 54.dp)
                                    .testTag("mensch_return_to_lobby_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "بازگشت به لابی اتاق",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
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
                        .testTag("mensch_results_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "winner_card") {
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mensch_winner_card"),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = Color(0xEB0E1E24),
                                contentColor = Color.White
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = SaffronGold,
                                    modifier = Modifier.size(40.dp)
                                )
                                Column {
                                    Text(
                                        text = if (winners.size > 1) "برندگان مشترک منچ" else "برنده مسابقه منچ",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SaffronGold
                                    )
                                    Text(
                                        text = winnerNames.ifBlank { "پایان مسابقه" },
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    items(
                        items = menschState.standings,
                        key = { it.playerId.value }
                    ) { standing ->
                        val name = menschState.participants[standing.playerId]?.displayName
                            ?: standing.playerId.value
                        val color = menschState.colorByPlayer[standing.playerId]
                        val accent = resultColorAccent(color)
                        val finished = menschState.finishedCountFor(standing.playerId)
                        val captures = menschState.capturesByPlayer[standing.playerId] ?: 0
                        val isWinner = standing.rank == 1
                        val isYou = standing.playerId == snapshot.localPlayerId

                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mensch_standing_${standing.playerId.value}"),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(
                                    alpha = if (isWinner) 0.97f else 0.92f
                                )
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(accent, CircleShape)
                                            .border(
                                                width = if (isWinner) 2.5.dp else 1.dp,
                                                color = if (isWinner) SaffronGold else Color.White.copy(alpha = 0.7f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = PersianDigits.format(standing.rank),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (isYou) "$name (شما)" else name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val colorLabel = color?.titleFa ?: "—"
                                        Text(
                                            text = "رنگ $colorLabel • زدن مهره: ${PersianDigits.format(captures)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = accent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "${PersianDigits.format(finished)}/۴ مهره",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
