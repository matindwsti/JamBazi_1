package com.example.ui.tajershahr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.tajershahr.TajerBoardTile
import com.example.game.tajershahr.TajerPlayerState
import com.example.game.tajershahr.TajerShahrBoardAndDecks
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.tajershahr.TajerShahrState
import com.example.game.tajershahr.TajerShahrStateMachine
import com.example.game.tajershahr.TajerTileType
import com.example.game.tajershahr.TajerTurnPhase
import com.example.ui.components.GameBackdropScaffold

/**
 * صفحه گیم‌پلی RTL و واکنش‌گرا برای بازی «تاجرشهر» (بهینه برای صفحه‌های فشرده مثل `360×640`).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TajerShahrGameplayScreen(
    state: TajerShahrState,
    canActNow: Boolean = true,
    botPlayerIds: Set<String> = emptySet(),
    errorFa: String? = null,
    onRollDice: () -> Unit = {},
    onBuyProperty: () -> Unit = {},
    onSkipBuyProperty: () -> Unit = {},
    onBuildHouse: (Int) -> Unit = {},
    onSellHouse: (Int) -> Unit = {},
    onMortgageProperty: (Int) -> Unit = {},
    onUnmortgageProperty: (Int) -> Unit = {},
    onPayJailFine: () -> Unit = {},
    onUseJailFreeCard: () -> Unit = {},
    onPayDebt: () -> Unit = {},
    onDeclareBankruptcy: () -> Unit = {},
    onEndTurn: () -> Unit = {},
    onRematch: () -> Unit = {},
    onExit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var inspectedTileIndex by remember { mutableStateOf<Int?>(null) }
    var showPortfolioSheet by remember { mutableStateOf(false) }

    val activePlayer = state.activePlayer
    val activeIsBot = activePlayer != null && activePlayer.playerId in botPlayerIds

    GameBackdropScaffold(
        gameId = TajerShahrConstants.GAME_ID,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top compact player strip
            TajerPlayerStrip(
                state = state,
                botPlayerIds = botPlayerIds
            )

            // Optional error feedback
            if (!errorFa.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TajerShahrPalette.DangerRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, TajerShahrPalette.DangerRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = TajerShahrPalette.DangerRed,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Interactive 24-tile 7x7 board
            TajerShahrBoardGrid(
                state = state,
                onTileClick = { idx -> inspectedTileIndex = idx }
            )

            // Contextual bottom action dock
            when (state.phase) {
                TajerTurnPhase.AWAITING_ROLL -> {
                    TajerRollDock(
                        state = state,
                        activePlayer = activePlayer,
                        canActNow = canActNow,
                        activeIsBot = activeIsBot,
                        onRollDice = onRollDice,
                        onPayJailFine = onPayJailFine,
                        onUseJailFreeCard = onUseJailFreeCard,
                        onOpenPortfolio = { showPortfolioSheet = true }
                    )
                }
                TajerTurnPhase.AWAITING_BUY_DECISION -> {
                    TajerBuyDecisionDock(
                        state = state,
                        activePlayer = activePlayer,
                        canActNow = canActNow,
                        activeIsBot = activeIsBot,
                        onBuyProperty = onBuyProperty,
                        onSkipBuyProperty = onSkipBuyProperty
                    )
                }
                TajerTurnPhase.AWAITING_DEBT_RESOLUTION -> {
                    TajerDebtResolutionDock(
                        state = state,
                        activePlayer = activePlayer,
                        canActNow = canActNow,
                        activeIsBot = activeIsBot,
                        onPayDebt = onPayDebt,
                        onOpenPortfolio = { showPortfolioSheet = true },
                        onDeclareBankruptcy = onDeclareBankruptcy
                    )
                }
                TajerTurnPhase.AWAITING_END_TURN -> {
                    TajerEndTurnDock(
                        state = state,
                        activePlayer = activePlayer,
                        canActNow = canActNow,
                        activeIsBot = activeIsBot,
                        onOpenPortfolio = { showPortfolioSheet = true },
                        onEndTurn = onEndTurn
                    )
                }
                TajerTurnPhase.MATCH_FINISHED -> {
                    TajerMatchFinishedCard(
                        state = state,
                        onRematch = onRematch,
                        onExit = onExit
                    )
                }
            }
        }
    }

    // Tile inspector bottom sheet
    inspectedTileIndex?.let { tileIdx ->
        val tile = TajerShahrBoardAndDecks.tileAt(tileIdx)
        TajerTileInspectorSheet(
            tile = tile,
            state = state,
            canActNow = canActNow,
            onBuildHouse = onBuildHouse,
            onSellHouse = onSellHouse,
            onMortgageProperty = onMortgageProperty,
            onUnmortgageProperty = onUnmortgageProperty,
            onDismiss = { inspectedTileIndex = null }
        )
    }

    // Portfolio manager bottom sheet
    if (showPortfolioSheet && activePlayer != null) {
        TajerPortfolioSheet(
            player = activePlayer,
            state = state,
            canActNow = canActNow,
            onBuildHouse = onBuildHouse,
            onSellHouse = onSellHouse,
            onMortgageProperty = onMortgageProperty,
            onUnmortgageProperty = onUnmortgageProperty,
            onDismiss = { showPortfolioSheet = false }
        )
    }
}

@Composable
private fun TajerPlayerStrip(
    state: TajerShahrState,
    botPlayerIds: Set<String>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("tajer_player_strip"),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        state.players.forEachIndexed { idx, player ->
            val isActive = idx == state.activePlayerIndex && state.phase != TajerTurnPhase.MATCH_FINISHED
            val pawnColor = TajerShahrPalette.pawnColorForIndex(idx)
            val netWorth = state.netWorthOf(player.playerId)
            val isBot = player.playerId in botPlayerIds

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                    player.isBankrupt -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    isActive -> TajerShahrPalette.EmeraldDeep
                    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                },
                border = BorderStroke(
                    width = if (isActive) 1.8.dp else 1.dp,
                    color = if (isActive) pawnColor else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("tajer_player_chip_${player.playerId}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (player.isBankrupt) Color.Gray else pawnColor)
                        )
                        Text(
                            text = if (isBot) "${player.displayName} (ربات)" else player.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (player.inJail && !player.isBankrupt) {
                            Text(
                                text = "• زندان",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) TajerShahrPalette.SoftGold else TajerShahrPalette.DangerRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (player.isBankrupt) {
                            Text(
                                text = "• ورشکسته",
                                style = MaterialTheme.typography.labelSmall,
                                color = TajerShahrPalette.DangerRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "نقد: ${PersianDigits.format(player.cash)} • کل: ${PersianDigits.format(netWorth)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) TajerShahrPalette.SoftGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TajerRollDock(
    state: TajerShahrState,
    activePlayer: TajerPlayerState?,
    canActNow: Boolean,
    activeIsBot: Boolean,
    onRollDice: () -> Unit,
    onPayJailFine: () -> Unit,
    onUseJailFreeCard: () -> Unit,
    onOpenPortfolio: () -> Unit
) {
    val ownedCount = activePlayer?.let { state.propertiesOwnedBy(it.playerId).size } ?: 0
    TajerDockContainer {
        if (!canActNow || activeIsBot) {
            TajerWaitingLabel(activePlayer?.displayName, activeIsBot)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activePlayer?.inJail == true) {
                    Text(
                        text = "در زندان هستید — جفت بیاورید، جریمه ${PersianDigits.format(TajerShahrConstants.JAIL_FINE)} سکه بپردازید یا از کارت آزادی استفاده کنید.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TajerShahrPalette.DangerRed,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPayJailFine,
                            enabled = activePlayer.cash >= TajerShahrConstants.JAIL_FINE,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tajer_pay_jail_fine_button")
                        ) {
                            Text("جریمه ۵۰", maxLines = 1)
                        }
                        if (activePlayer.jailFreeCards > 0) {
                            OutlinedButton(
                                onClick = onUseJailFreeCard,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tajer_use_jail_card_button")
                            ) {
                                Text("کارت آزادی", maxLines = 1)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (ownedCount > 0) {
                        OutlinedButton(
                            onClick = onOpenPortfolio,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tajer_open_portfolio_button")
                        ) {
                            Icon(Icons.Filled.HomeWork, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("املاک", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = onRollDice,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TajerShahrPalette.EmeraldMid,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tajer_roll_dice_button")
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تاس بریز", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun TajerBuyDecisionDock(
    state: TajerShahrState,
    activePlayer: TajerPlayerState?,
    canActNow: Boolean,
    activeIsBot: Boolean,
    onBuyProperty: () -> Unit,
    onSkipBuyProperty: () -> Unit
) {
    val tile = state.pendingBuyTileIndex?.let { TajerShahrBoardAndDecks.tileAt(it) }
    val groupColor = TajerShahrPalette.colorForGroup(tile?.colorGroup)
    val canAfford = tile != null && activePlayer != null && activePlayer.cash >= tile.price

    TajerDockContainer {
        if (tile == null) return@TajerDockContainer
        Column(
            modifier = Modifier.testTag("tajer_buy_offer_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(groupColor)
                    )
                    Column {
                        Text(
                            text = "پیشنهاد خرید: ${tile.nameFa}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val baseRent = tile.rentLevels.firstOrNull() ?: 0
                        Text(
                            text = "اجاره پایه: ${PersianDigits.format(baseRent)} • انحصاری: ${PersianDigits.format(baseRent * 2)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TajerShahrPalette.SoftGold.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = "${PersianDigits.format(tile.price)} سکه",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.EmeraldDeep,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (!canActNow || activeIsBot) {
                TajerWaitingLabel(activePlayer?.displayName, activeIsBot)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSkipBuyProperty,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tajer_skip_buy_button")
                    ) {
                        Text("رد کردن", maxLines = 1)
                    }
                    Button(
                        onClick = onBuyProperty,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TajerShahrPalette.EmeraldMid,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("tajer_buy_property_button")
                    ) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("خرید ملک", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun TajerDebtResolutionDock(
    state: TajerShahrState,
    activePlayer: TajerPlayerState?,
    canActNow: Boolean,
    activeIsBot: Boolean,
    onPayDebt: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onDeclareBankruptcy: () -> Unit
) {
    val debt = state.pendingDebt ?: return
    val creditorName = debt.creditorId?.let { state.playerById(it)?.displayName } ?: "بانک"
    val canPay = activePlayer != null && activePlayer.cash >= debt.amount

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.8.dp, TajerShahrPalette.DangerRed),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tajer_debt_banner")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = null,
                    tint = TajerShahrPalette.DangerRed,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "بدهی ${PersianDigits.format(debt.amount)} سکه به $creditorName (${debt.reasonFa})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TajerShahrPalette.DangerRed
                )
            }

            if (!canActNow || activeIsBot) {
                TajerWaitingLabel(activePlayer?.displayName, activeIsBot)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onPayDebt,
                        enabled = canPay,
                        colors = ButtonDefaults.buttonColors(containerColor = TajerShahrPalette.EmeraldMid),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tajer_pay_debt_button")
                    ) {
                        Text("پرداخت بدهی", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenPortfolio,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tajer_debt_manage_button")
                    ) {
                        Text("فروش / رهن", maxLines = 1)
                    }
                }
                TextButton(
                    onClick = onDeclareBankruptcy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("tajer_declare_bankruptcy_button")
                ) {
                    Text("اعلام ورشکستگی", color = TajerShahrPalette.DangerRed, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TajerEndTurnDock(
    state: TajerShahrState,
    activePlayer: TajerPlayerState?,
    canActNow: Boolean,
    activeIsBot: Boolean,
    onOpenPortfolio: () -> Unit,
    onEndTurn: () -> Unit
) {
    val hasDoublesRoll = activePlayer != null && !activePlayer.inJail && state.consecutiveDoubles in 1..2
    val ownedCount = activePlayer?.let { state.propertiesOwnedBy(it.playerId).size } ?: 0

    TajerDockContainer {
        if (!canActNow || activeIsBot) {
            TajerWaitingLabel(activePlayer?.displayName, activeIsBot)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (ownedCount > 0) {
                    OutlinedButton(
                        onClick = onOpenPortfolio,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tajer_open_portfolio_button")
                    ) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مدیریت املاک", maxLines = 1)
                    }
                }
                Button(
                    onClick = onEndTurn,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasDoublesRoll) TajerShahrPalette.AntiqueGold else TajerShahrPalette.EmeraldMid,
                        contentColor = if (hasDoublesRoll) TajerShahrPalette.EmeraldDeep else Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("tajer_end_turn_button")
                ) {
                    Text(
                        text = if (hasDoublesRoll) "تاس مجدد (جفت)" else "پایان نوبت",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TajerMatchFinishedCard(
    state: TajerShahrState,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(2.dp, TajerShahrPalette.AntiqueGold),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tajer_finished_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "پایان مسابقه تاجرشهر",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = TajerShahrPalette.EmeraldDeep,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            state.endReason?.let { reason ->
                Text(
                    text = reason.titleFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            state.standings.forEach { st ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (st.rank == 1) {
                        TajerShahrPalette.SoftGold.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tajer_standing_${st.playerId}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${PersianDigits.format(st.rank)}. ${st.displayName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (st.rank == 1) FontWeight.Black else FontWeight.SemiBold
                        )
                        Text(
                            text = if (st.isBankrupt) {
                                "ورشکسته"
                            } else {
                                "کل: ${PersianDigits.format(st.netWorth)} • نقد: ${PersianDigits.format(st.cash)} • ${PersianDigits.format(st.propertiesCount)} ملک"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (st.isBankrupt) TajerShahrPalette.DangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("tajer_exit_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("بازگشت")
                }
                Button(
                    onClick = onRematch,
                    colors = ButtonDefaults.buttonColors(containerColor = TajerShahrPalette.EmeraldMid),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("tajer_rematch_button")
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("بازی مجدد", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TajerDockContainer(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.2.dp, TajerShahrPalette.AntiqueGold.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            content()
        }
    }
}

@Composable
private fun TajerWaitingLabel(displayName: String?, isBot: Boolean) {
    val msg = if (isBot) {
        "در حال تصمیم‌گیری ربات (${displayName.orEmpty()})..."
    } else {
        "نوبت ${displayName.orEmpty()} است؛ لطفاً صبر کنید."
    }
    Text(
        text = msg,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TajerTileInspectorSheet(
    tile: TajerBoardTile,
    state: TajerShahrState,
    canActNow: Boolean,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgageProperty: (Int) -> Unit,
    onUnmortgageProperty: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ownership = state.properties[tile.index]
    val ownerName = ownership?.let { state.playerById(it.ownerId)?.displayName }
    val active = state.activePlayer

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("tajer_tile_inspector_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tile.type == TajerTileType.PROPERTY) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(TajerShahrPalette.colorForGroup(tile.colorGroup))
                    )
                }
                Text(
                    text = tile.nameFa,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (tile.type == TajerTileType.PROPERTY) {
                val curRent = ownership?.let { TajerShahrStateMachine.calculateRent(state, tile, it) }
                    ?: tile.rentLevels.firstOrNull()
                    ?: 0
                Text(
                    text = "قیمت خرید: ${PersianDigits.format(tile.price)} سکه • هزینه ساخت خانه: ${PersianDigits.format(tile.houseCost)} سکه",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "ارزش رهن: ${PersianDigits.format(tile.mortgageValue)} • هزینه فک رهن: ${PersianDigits.format(tile.unmortgageCost)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "مالک: ${ownerName ?: "آزاد"} • اجاره فعلی: ${PersianDigits.format(curRent)} سکه",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (ownership != null) {
                    val lvlText = when {
                        ownership.isMortgaged -> "در رهن"
                        ownership.level == TajerShahrConstants.MAX_BUILDING_LEVEL -> "کاروانسرا (سطح ۵)"
                        else -> "${PersianDigits.format(ownership.level)} خانه"
                    }
                    Text(text = "وضعیت ساختمان: $lvlText", style = MaterialTheme.typography.bodySmall)
                }
                if (canActNow && active != null && ownership != null && ownership.ownerId == active.playerId) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val group = tile.colorGroup
                        val canBuild = group != null &&
                            (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN) &&
                            state.ownsFullGroup(active.playerId, group) &&
                            !state.groupHasMortgage(group) &&
                            ownership.level < TajerShahrConstants.MAX_BUILDING_LEVEL &&
                            ownership.level <= state.groupMinLevel(group) &&
                            active.cash >= tile.houseCost
                        val canSell = group != null &&
                            (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN || state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION) &&
                            ownership.level > 0 &&
                            ownership.level >= state.groupMaxLevel(group)
                        val canMortgage = group != null &&
                            (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN || state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION) &&
                            !ownership.isMortgaged &&
                            state.groupMaxLevel(group) == 0
                        val canUnmortgage =
                            (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN) &&
                                ownership.isMortgaged &&
                                active.cash >= tile.unmortgageCost

                        Button(
                            onClick = { onBuildHouse(tile.index) },
                            enabled = canBuild,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("ساخت") }
                        OutlinedButton(
                            onClick = { onSellHouse(tile.index) },
                            enabled = canSell,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("فروش خانه") }
                        OutlinedButton(
                            onClick = { onMortgageProperty(tile.index) },
                            enabled = canMortgage,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("رهن ملک") }
                        OutlinedButton(
                            onClick = { onUnmortgageProperty(tile.index) },
                            enabled = canUnmortgage,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("فک رهن") }
                    }
                }
            } else {
                val info = when (tile.type) {
                    TajerTileType.START -> "با عبور یا فرود روی میدان آزادی ${PersianDigits.format(state.rules.goSalary)} سکه پاداش می‌گیرید."
                    TajerTileType.JAIL -> "ملاقات آزاد است؛ زندانیان با جفت، جریمه ۵۰ سکه‌ای یا کارت آزادی خارج می‌شوند."
                    TajerTileType.FREE_PARKING -> "توقفگاه رایگان بدون هزینه و جریمه."
                    TajerTileType.GO_TO_JAIL -> "مستقیم به خانه زندان منتقل می‌شوید."
                    TajerTileType.CHANCE -> "یک کارت تصادفی شانس می‌کشید."
                    TajerTileType.TREASURY -> "یک کارت تصادفی خزانه بازار می‌کشید."
                    TajerTileType.TAX -> "مبلغ ${PersianDigits.format(tile.taxAmount)} سکه مالیات به بانک می‌پردازید."
                    TajerTileType.PROPERTY -> ""
                }
                Text(text = info, style = MaterialTheme.typography.bodyMedium)
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 48.dp)
            ) {
                Text("بستن")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TajerPortfolioSheet(
    player: TajerPlayerState,
    state: TajerShahrState,
    canActNow: Boolean,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgageProperty: (Int) -> Unit,
    onUnmortgageProperty: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val owned = state.propertiesOwnedBy(player.playerId)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("tajer_portfolio_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "مدیریت املاک ${player.displayName} (نقد: ${PersianDigits.format(player.cash)} سکه)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (owned.isEmpty()) {
                Text(
                    text = "هنوز ملکی خریداری نکرده‌اید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                owned.forEach { (tile, own) ->
                    val group = tile.colorGroup
                    val canBuild = canActNow && group != null &&
                        (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN) &&
                        state.ownsFullGroup(player.playerId, group) &&
                        !state.groupHasMortgage(group) &&
                        own.level < TajerShahrConstants.MAX_BUILDING_LEVEL &&
                        own.level <= state.groupMinLevel(group) &&
                        player.cash >= tile.houseCost
                    val canSell = canActNow && group != null &&
                        (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN || state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION) &&
                        own.level > 0 &&
                        own.level >= state.groupMaxLevel(group)
                    val canMortgage = canActNow && group != null &&
                        (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN || state.phase == TajerTurnPhase.AWAITING_DEBT_RESOLUTION) &&
                        !own.isMortgaged &&
                        state.groupMaxLevel(group) == 0
                    val canUnmortgage = canActNow &&
                        (state.phase == TajerTurnPhase.AWAITING_ROLL || state.phase == TajerTurnPhase.AWAITING_END_TURN) &&
                        own.isMortgaged &&
                        player.cash >= tile.unmortgageCost

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, TajerShahrPalette.colorForGroup(group).copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tajer_portfolio_item_${tile.index}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(TajerShahrPalette.colorForGroup(group))
                                    )
                                    Text(
                                        text = tile.nameFa,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (own.isMortgaged) {
                                        "رهن (${PersianDigits.format(tile.unmortgageCost)})"
                                    } else {
                                        "سطح ${PersianDigits.format(own.level)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (own.isMortgaged) TajerShahrPalette.DangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = { onBuildHouse(tile.index) },
                                    enabled = canBuild,
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("tajer_build_btn_${tile.index}")
                                ) {
                                    Text("ساخت (${PersianDigits.format(tile.houseCost)})", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { onSellHouse(tile.index) },
                                    enabled = canSell,
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("tajer_sell_btn_${tile.index}")
                                ) {
                                    Text("فروش (+${PersianDigits.format(tile.houseSellValue)})", style = MaterialTheme.typography.labelSmall)
                                }
                                if (own.isMortgaged) {
                                    OutlinedButton(
                                        onClick = { onUnmortgageProperty(tile.index) },
                                        enabled = canUnmortgage,
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("tajer_unmortgage_btn_${tile.index}")
                                    ) {
                                        Text("فک رهن", style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onMortgageProperty(tile.index) },
                                        enabled = canMortgage,
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("tajer_mortgage_btn_${tile.index}")
                                    ) {
                                        Text("رهن (+${PersianDigits.format(tile.mortgageValue)})", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 48.dp)
            ) {
                Text("بستن")
            }
        }
    }
}
