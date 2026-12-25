package com.example.ui.tajershahr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.game.tajershahr.TajerBoardTile
import com.example.game.tajershahr.TajerColorGroup
import com.example.game.tajershahr.TajerPlayerState
import com.example.game.tajershahr.TajerShahrBoardAndDecks
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.tajershahr.TajerShahrState
import com.example.game.tajershahr.TajerTileType

/**
 * پالت رنگی ۸ گروه شهری و ۶ مهره تاجر در بازی «تاجرشهر».
 */
object TajerShahrPalette {
    val EmeraldDeep = Color(0xFF0A2E23)
    val EmeraldMid = Color(0xFF114B39)
    val AntiqueGold = Color(0xFFD9A441)
    val SoftGold = Color(0xFFF6D98B)
    val Parchment = Color(0xFFF8F1DF)
    val ParchmentDark = Color(0xFFECE0C3)
    val InkDark = Color(0xFF1E2924)
    val MortgageTint = Color(0xFF64748B)
    val DangerRed = Color(0xFFB91C1C)

    val playerPawnColors: List<Color> = listOf(
        Color(0xFFE11D48), // زرشکی
        Color(0xFF0284C7), // آبی
        Color(0xFF16A34A), // سبز
        Color(0xFFD97706), // کهربایی
        Color(0xFF7C3AED), // بنفش
        Color(0xFF0F766E)  // فیروزه‌ای
    )

    fun colorForGroup(group: TajerColorGroup?): Color = when (group) {
        TajerColorGroup.BROWN -> Color(0xFF7C4A2D)
        TajerColorGroup.SKY -> Color(0xFF2EA0D8)
        TajerColorGroup.MAGENTA -> Color(0xFFC0267D)
        TajerColorGroup.ORANGE -> Color(0xFFE07A16)
        TajerColorGroup.RED -> Color(0xFFC92A2A)
        TajerColorGroup.YELLOW -> Color(0xFFEAB308)
        TajerColorGroup.EMERALD -> Color(0xFF0D9468)
        TajerColorGroup.ROYAL_BLUE -> Color(0xFF1E3A8A)
        null -> EmeraldMid
    }

    fun pawnColorForIndex(playerIndex: Int): Color =
        playerPawnColors[playerIndex.mod(playerPawnColors.size)]
}

/**
 * تخته تعاملی ۲۴‌خانه‌ای دورهمی (محیط ۷×۷ با حیاط مرکزی ۵×۵).
 * چیدمان ساعتی قفل‌شده روی LTR:
 * - ردیف بالا: ۰..۶
 * - ستون راست: ۷..۱۱
 * - ردیف پایین: ۱۸..۱۲
 * - ستون چپ: ۲۳..۱۹
 */
@Composable
fun TajerShahrBoardGrid(
    state: TajerShahrState,
    onTileClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePlayerIndex = state.activePlayerIndex
    val playerIndexById = state.players.mapIndexed { idx, p -> p.playerId to idx }.toMap()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("tajer_board_grid"),
        shape = RoundedCornerShape(14.dp),
        color = TajerShahrPalette.EmeraldDeep,
        border = BorderStroke(2.dp, TajerShahrPalette.AntiqueGold.copy(alpha = 0.85f)),
        shadowElevation = 4.dp
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Top row: 0..6
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (idx in 0..6) {
                        TajerBoardTileCell(
                            tile = TajerShahrBoardAndDecks.tileAt(idx),
                            state = state,
                            occupants = state.players.filter { !it.isBankrupt && it.position == idx },
                            playerIndexById = playerIndexById,
                            onClick = { onTileClick(idx) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }

                // Middle 5 rows: Left column (23 downTo 19) + 5x5 Center Hub + Right column (7..11)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(5f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Left column: 23 downTo 19
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (idx in 23 downTo 19) {
                            TajerBoardTileCell(
                                tile = TajerShahrBoardAndDecks.tileAt(idx),
                                state = state,
                                occupants = state.players.filter { !it.isBankrupt && it.position == idx },
                                playerIndexById = playerIndexById,
                                onClick = { onTileClick(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }
                    }

                    // Center 5x5 Hub
                    TajerBoardCenterHub(
                        state = state,
                        activePawnColor = TajerShahrPalette.pawnColorForIndex(activePlayerIndex),
                        modifier = Modifier
                            .weight(5f)
                            .fillMaxHeight()
                    )

                    // Right column: 7..11
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (idx in 7..11) {
                            TajerBoardTileCell(
                                tile = TajerShahrBoardAndDecks.tileAt(idx),
                                state = state,
                                occupants = state.players.filter { !it.isBankrupt && it.position == idx },
                                playerIndexById = playerIndexById,
                                onClick = { onTileClick(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }
                    }
                }

                // Bottom row: 18 downTo 12
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (idx in 18 downTo 12) {
                        TajerBoardTileCell(
                            tile = TajerShahrBoardAndDecks.tileAt(idx),
                            state = state,
                            occupants = state.players.filter { !it.isBankrupt && it.position == idx },
                            playerIndexById = playerIndexById,
                            onClick = { onTileClick(idx) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TajerBoardTileCell(
    tile: TajerBoardTile,
    state: TajerShahrState,
    occupants: List<TajerPlayerState>,
    playerIndexById: Map<String, Int>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ownership = state.properties[tile.index]
    val ownerColor = ownership?.let { own ->
        playerIndexById[own.ownerId]?.let { TajerShahrPalette.pawnColorForIndex(it) }
    }
    val isPendingBuy = state.pendingBuyTileIndex == tile.index
    val bgColor = when {
        ownership?.isMortgaged == true -> Color(0xFFD9DEE3)
        tile.type == TajerTileType.START -> Color(0xFFE7F5E9)
        tile.type == TajerTileType.JAIL -> Color(0xFFECEFF1)
        tile.type == TajerTileType.FREE_PARKING -> Color(0xFFFEF3C7)
        tile.type == TajerTileType.GO_TO_JAIL -> Color(0xFFFEE2E2)
        tile.type == TajerTileType.CHANCE -> Color(0xFFE0F2FE)
        tile.type == TajerTileType.TREASURY -> Color(0xFFF3E8FF)
        tile.type == TajerTileType.TAX -> Color(0xFFFFE4E6)
        else -> TajerShahrPalette.Parchment
    }
    val borderColor = when {
        isPendingBuy -> TajerShahrPalette.AntiqueGold
        ownerColor != null -> ownerColor
        else -> TajerShahrPalette.AntiqueGold.copy(alpha = 0.35f)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(4.dp))
                .background(bgColor)
                .border(
                    width = if (isPendingBuy || ownerColor != null) 1.5.dp else 0.7.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(4.dp)
                )
                .clickable(onClick = onClick)
                .testTag("tajer_tile_${tile.index}")
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (tile.type == TajerTileType.PROPERTY) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .background(TajerShahrPalette.colorForGroup(tile.colorGroup)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ownership != null && ownership.level > 0) {
                            Text(
                                text = if (ownership.level == TajerShahrConstants.MAX_BUILDING_LEVEL) {
                                    "★"
                                } else {
                                    "•".repeat(ownership.level)
                                },
                                fontSize = 6.sp,
                                lineHeight = 6.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(2.dp))
                }

                Text(
                    text = shortTileLabelFa(tile),
                    fontSize = 7.5.sp,
                    lineHeight = 8.5.sp,
                    fontWeight = if (tile.type != TajerTileType.PROPERTY) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (ownership?.isMortgaged == true) {
                        TajerShahrPalette.MortgageTint
                    } else {
                        TajerShahrPalette.InkDark
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.padding(horizontal = 1.dp)
                )

                if (occupants.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 1.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        occupants.take(4).forEach { occ ->
                            val idx = playerIndexById[occ.playerId] ?: 0
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 0.5.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(TajerShahrPalette.pawnColorForIndex(idx))
                                    .border(0.6.dp, Color.White, CircleShape)
                            )
                        }
                        if (occupants.size > 4) {
                            Text(
                                text = "+",
                                fontSize = 6.sp,
                                fontWeight = FontWeight.Black,
                                color = TajerShahrPalette.InkDark
                            )
                        }
                    }
                } else if (ownership?.isMortgaged == true) {
                    Text(
                        text = "رهن",
                        fontSize = 6.5.sp,
                        lineHeight = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = TajerShahrPalette.DangerRed,
                        modifier = Modifier.padding(bottom = 1.dp)
                    )
                } else if (ownerColor != null) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 1.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(ownerColor)
                    )
                } else if (tile.type == TajerTileType.PROPERTY) {
                    Text(
                        text = PersianDigits.format(tile.price),
                        fontSize = 6.5.sp,
                        lineHeight = 7.sp,
                        color = TajerShahrPalette.InkDark.copy(alpha = 0.72f),
                        modifier = Modifier.padding(bottom = 1.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        }
    }
}

@Composable
private fun TajerBoardCenterHub(
    state: TajerShahrState,
    activePawnColor: Color,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .padding(4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF155C46), TajerShahrPalette.EmeraldDeep)
                    )
                )
                .border(1.2.dp, TajerShahrPalette.AntiqueGold.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header: Title + round counter
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "تاجرشهر",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = TajerShahrPalette.SoftGold
                    )
                    val roundText = if (state.rules.maxRounds > 0) {
                        "دور ${PersianDigits.format(state.roundNumber)} از ${PersianDigits.format(state.rules.maxRounds)}"
                    } else {
                        "دور ${PersianDigits.format(state.roundNumber)} (نامحدود)"
                    }
                    Text(
                        text = roundText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD6E9E1),
                        modifier = Modifier.testTag("tajer_round_label")
                    )
                }

                // Active player + Dice pair
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.activePlayer?.let { active ->
                        Surface(
                            shape = CircleShape,
                            color = activePawnColor.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, activePawnColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(activePawnColor)
                                )
                                Text(
                                    text = active.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val dice = state.lastDice
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("tajer_dice_row")
                    ) {
                        TajerDieFace(value = dice?.first)
                        TajerDieFace(value = dice?.second)
                    }
                }

                // Event ticker
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(0.6.dp, TajerShahrPalette.AntiqueGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.lastEvent?.summaryFa ?: "برای شروع مسابقه تاس بریزید.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TajerShahrPalette.Parchment,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                            .testTag("tajer_event_ticker")
                    )
                }
            }
        }
    }
}

@Composable
private fun TajerDieFace(value: Int?) {
    Surface(
        modifier = Modifier.size(34.dp),
        shape = RoundedCornerShape(7.dp),
        color = TajerShahrPalette.Parchment,
        border = BorderStroke(1.2.dp, TajerShahrPalette.AntiqueGold),
        shadowElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = value?.let { PersianDigits.format(it) } ?: "؟",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = TajerShahrPalette.EmeraldDeep
            )
        }
    }
}

private fun shortTileLabelFa(tile: TajerBoardTile): String = when (tile.type) {
    TajerTileType.START -> "شروع"
    TajerTileType.JAIL -> "زندان"
    TajerTileType.FREE_PARKING -> "پارک"
    TajerTileType.GO_TO_JAIL -> "برو\nزندان"
    TajerTileType.CHANCE -> "شانس"
    TajerTileType.TREASURY -> "خزانه"
    TajerTileType.TAX -> "مالیات"
    TajerTileType.PROPERTY -> tile.nameFa
}
