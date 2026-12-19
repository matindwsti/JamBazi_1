package com.example.ui.yogi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.yogi.YogiMatchState
import com.example.governance.RoomGovernanceMode
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.theme.YogiCardOnVivid
import com.example.ui.theme.YogiGreenVivid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YogiResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    ygState: YogiMatchState,
    onReturnToLobby: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val room = snapshot.roomState
    val isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val canReturnLobby = room.mode != RoomGovernanceMode.PLAYER_HOST || isHumanHost

    GameBackdropScaffold(gameId = "yogi") {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("yogi_results_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                title = {
                    Text(
                        text = "نتیجه نهایی یوگی",
                        style = MaterialTheme.typography.titleLarge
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
                    .testTag("yogi_results_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (room.activeVote?.isOpen == true) {
                    item(key = "yg_res_early_vote") {
                        EarlyTerminationVoteBanner(
                            roomState = room,
                            localPlayerId = snapshot.localPlayerId,
                            nowMonotonicMs = snapshot.currentMonotonicMs,
                            onCastVote = onCastEarlyTerminationVote,
                            syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                            syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN]
                        )
                    }
                }

                item(key = "yg_winner_banner") {
                    val winnerNames = ygState.standings
                        .filter { it.rank == 1 }
                        .map { st -> ygState.participants[st.playerId]?.displayName ?: st.playerId.value }

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yg_winner_banner"),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = if (winnerNames.isNotEmpty()) {
                                        "قهرمان یوگی: ${winnerNames.joinToString("، ")}"
                                    } else {
                                        "پایان مسابقه یوگی"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = ygState.finishReason?.titleFa ?: "مسابقه یوگی به پایان رسید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                item(key = "yg_standings_card") {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yg_standings_card"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "جدول رده‌بندی پایداری",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            ygState.standings.forEach { st ->
                                val name = ygState.participants[st.playerId]?.displayName ?: st.playerId.value
                                val maxHeld = ygState.maxConstraintsHeldByPlayer[st.playerId] ?: 0
                                val turns = ygState.turnsSurvivedByPlayer[st.playerId] ?: 0
                                val isWinner = st.rank == 1

                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isWinner) {
                                        YogiGreenVivid.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                                    border = if (isWinner) BorderStroke(1.dp, YogiGreenVivid) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("yg_standing_row_${st.playerId.value}")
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
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isWinner) YogiGreenVivid else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = PersianDigits.format(st.rank),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isWinner) {
                                                            YogiCardOnVivid
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                            }
                                            Column {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "بیشترین کارت هم‌زمان: ${PersianDigits.format(maxHeld)} • نوبت پایدار: ${PersianDigits.format(turns)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "yg_return_lobby") {
                    Button(
                        onClick = onReturnToLobby,
                        enabled = canReturnLobby,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("yg_return_to_lobby_button")
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (canReturnLobby) {
                                "بازگشت به لابی اتاق"
                            } else {
                                "در انتظار بازگشت میزبان به لابی..."
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
    }

    if (showLeaveDialog) {
        YogiLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
fun YogiLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("خروج امن از اتاق") },
        text = { Text("با خروج امن، نوبت یا هماهنگ‌سازی به بازیکن بعدی منتقل می‌شود. ادامه می‌دهید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("خروج امن")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف")
            }
        }
    )
}
