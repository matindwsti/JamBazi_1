package com.example.ui.tajershahr

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.tajershahr.TajerBoardTile
import com.example.game.tajershahr.TajerCard
import com.example.game.tajershahr.TajerCardDeckType
import com.example.game.tajershahr.TajerColorGroup
import com.example.game.tajershahr.TajerPlayerState
import com.example.game.tajershahr.TajerShahrBoardAndDecks
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.tajershahr.TajerShahrState
import com.example.game.tajershahr.TajerTileType
import com.example.ui.motion.AnimatedHoppingPawn
import com.example.ui.motion.Card3DFlip
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.Pawn3D
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * پالت پرنشاط سه‌بعدی بازی «مونوپولی» (چمن زمردی شطرنجی، عاجی، طلایی و رنگ‌های کلاسیک محله‌ها).
 */
object TajerShahrPalette {
    val EmeraldDeep = Color(0xFF0A3A28)
    val EmeraldMid = Color(0xFF15803D)
    val LawnLight = Color(0xFF6BBF23)
    val LawnDark = Color(0xFF56A818)
    val LawnShadow = Color(0xFF2F6A0C)
    val AntiqueGold = Color(0xFFF59E0B)
    val SoftGold = Color(0xFFFDE68A)
    val Parchment = Color(0xFFFFFDF7)
    val ParchmentBorder = Color(0xFFCBD5E1)
    val InkDark = Color(0xFF0F172A)
    val InkMuted = Color(0xFF475569)
    val MortgageTint = Color(0xFF64748B)
    val DangerRed = Color(0xFFDC2626)
    val NavyPanel = Color(0xFF112A46)
    val NavyPanelBright = Color(0xFF193C64)
    val DeckBlue = Color(0xFF1D4ED8)
    val DeckBlueDark = Color(0xFF1E3A8A)
    val DeckRed = Color(0xFFDC2626)
    val DeckRedDark = Color(0xFF991B1B)

    // Corner tile vibrant themes
    val StartGreen = Color(0xFF16A34A)
    val StartBg = Color(0xFFDCFCE7)
    val JailOrange = Color(0xFFEA580C)
    val JailBg = Color(0xFFFFEDD5)
    val ParkingBlue = Color(0xFF0284C7)
    val ParkingBg = Color(0xFFE0F2FE)
    val GoToJailPurple = Color(0xFF6D28D9)
    val GoToJailBg = Color(0xFFEDE9FE)

    val playerPawnColors: List<Color> = listOf(
        Color(0xFFE11D48), // زرشکی
        Color(0xFF2563EB), // آبی
        Color(0xFF16A34A), // سبز
        Color(0xFFEAB308), // طلایی
        Color(0xFF9333EA), // بنفش
        Color(0xFF0D9488)  // فیروزه‌ای
    )

    fun colorForGroup(group: TajerColorGroup?): Color = when (group) {
        TajerColorGroup.BROWN -> Color(0xFF8B4513)
        TajerColorGroup.SKY -> Color(0xFF0EA5E9)
        TajerColorGroup.MAGENTA -> Color(0xFFD946EF)
        TajerColorGroup.ORANGE -> Color(0xFFF97316)
        TajerColorGroup.RED -> Color(0xFFEF4444)
        TajerColorGroup.YELLOW -> Color(0xFFFACC15)
        TajerColorGroup.EMERALD -> Color(0xFF10B981)
        TajerColorGroup.ROYAL_BLUE -> Color(0xFF2563EB)
        null -> EmeraldMid
    }

    fun pawnColorForIndex(playerIndex: Int): Color =
        playerPawnColors[playerIndex.mod(playerPawnColors.size)]
}

/**
 * جهت لبه رنگی هر خانه ملک روی تخته ۷×۷ تا نوار رنگی همیشه رو به مرکز تخته باشد.
 */
enum class TileEdgeOrientation {
    CORNER,
    TOP_ROW,    // نوار در پایین (رو به مرکز)
    RIGHT_COL,  // نوار در چپ (رو به مرکز)
    BOTTOM_ROW, // نوار در بالا (رو به مرکز)
    LEFT_COL    // نوار در راست (رو به مرکز)
}

/**
 * نام تمیز بازیکن بدون تکرار پسوند `(ربات)` — منبع اصلی رفع باگ `مجید (ربات) (ربات)`.
 */
fun cleanPlayerDisplayName(rawName: String): String =
    rawName
        .replace(Regex("\\s*\\(ربات\\)\\s*"), " ")
        .trim()
        .ifEmpty { rawName.trim() }

/**
 * تخته تعاملی ۲۴‌خانه‌ای مونوپولی ایرانی با چمن شطرنجی سه‌بعدی، درختان، دسته‌کارت‌های زاویه‌دار،
 * نوارهای رنگی رو به مرکز، خانه‌های سه‌بعدی، کارت‌برگردان ۳D و حرکت جهشی مهره‌ها.
 */
@Composable
fun TajerShahrBoardGrid(
    state: TajerShahrState,
    onTileClick: (Int) -> Unit,
    soundEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val playerIndexById = remember(state.players) {
        state.players.mapIndexed { idx, p -> p.playerId to idx }.toMap()
    }

    // Track hopping animation when a player moves along the board perimeter
    var prevPositions by remember { mutableStateOf(state.players.associate { it.playerId to it.position }) }
    var activeHopPlayerId by remember { mutableStateOf<String?>(null) }
    var activeHopTilePath by remember { mutableStateOf<List<Int>>(emptyList()) }
    var activeHopColor by remember { mutableStateOf(Color.Red) }

    LaunchedEffect(state.players.map { it.playerId to it.position }) {
        val movedPlayer = state.players.firstOrNull { p ->
            val oldPos = prevPositions[p.playerId]
            oldPos != null && oldPos != p.position && !p.isBankrupt
        }
        if (movedPlayer != null) {
            val from = prevPositions[movedPlayer.playerId] ?: movedPlayer.position
            val to = movedPlayer.position
            val steps = (to - from).mod(TajerShahrConstants.BOARD_SIZE)
            if (steps in 1..12) {
                val path = (0..steps).map { s -> (from + s) % TajerShahrConstants.BOARD_SIZE }
                activeHopPlayerId = movedPlayer.playerId
                activeHopTilePath = path
                activeHopColor = TajerShahrPalette.pawnColorForIndex(playerIndexById[movedPlayer.playerId] ?: 0)
                delay((steps * 180L) + 260L)
                activeHopPlayerId = null
                activeHopTilePath = emptyList()
            }
        }
        prevPositions = state.players.associate { it.playerId to it.position }
    }

    // Track drawn Chance / Treasury card for 3D flip overlay
    val latestDrawnCardId = state.lastEvent?.drawnCardId
    var displayedCard by remember { mutableStateOf<TajerCard?>(null) }
    var isCardFaceUp by remember { mutableStateOf(false) }
    var lastShownEventTurn by remember { mutableIntStateOf(-1) }

    LaunchedEffect(latestDrawnCardId, state.turnNumber) {
        if (latestDrawnCardId != null && state.turnNumber != lastShownEventTurn) {
            val card = TajerShahrBoardAndDecks.cardById(latestDrawnCardId)
            if (card != null) {
                lastShownEventTurn = state.turnNumber
                displayedCard = card
                isCardFaceUp = false
                GameSfxSynthesizer.play(GameSfxCue.CARD_FLIP, enabled = soundEnabled)
                delay(120L)
                isCardFaceUp = true
                delay(2400L)
                isCardFaceUp = false
                delay(320L)
                displayedCard = null
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("tajer_board_grid"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0F2942),
        border = BorderStroke(2.5.dp, Brush.linearGradient(listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFFFDE68A)))),
        shadowElevation = 8.dp
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
            ) {
                val boardPx = with(LocalDensity.current) { maxWidth.toPx() }
                val cellPx = boardPx / 7f

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    // Top row: 0..6
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        for (idx in 0..6) {
                            val orient = if (idx == 0 || idx == 6) TileEdgeOrientation.CORNER else TileEdgeOrientation.TOP_ROW
                            TajerBoardTileCell(
                                tile = TajerShahrBoardAndDecks.tileAt(idx),
                                orientation = orient,
                                state = state,
                                occupants = state.players.filter {
                                    !it.isBankrupt && it.position == idx && it.playerId != activeHopPlayerId
                                },
                                playerIndexById = playerIndexById,
                                onClick = { onTileClick(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }

                    // Middle 5 rows: Left col (23 downTo 19) + 5x5 Lawn Center + Right col (7..11)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(5f),
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        // Left column: 23 downTo 19
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(1.5.dp)
                        ) {
                            for (idx in 23 downTo 19) {
                                TajerBoardTileCell(
                                    tile = TajerShahrBoardAndDecks.tileAt(idx),
                                    orientation = TileEdgeOrientation.LEFT_COL,
                                    state = state,
                                    occupants = state.players.filter {
                                        !it.isBankrupt && it.position == idx && it.playerId != activeHopPlayerId
                                    },
                                    playerIndexById = playerIndexById,
                                    onClick = { onTileClick(idx) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                            }
                        }

                        // Lush 3D Checkered Center Lawn
                        MonopolyBoardCenterLawn(
                            drawnCard = displayedCard,
                            isCardFaceUp = isCardFaceUp,
                            onDismissCard = {
                                isCardFaceUp = false
                                displayedCard = null
                            },
                            modifier = Modifier
                                .weight(5f)
                                .fillMaxHeight()
                        )

                        // Right column: 7..11
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(1.5.dp)
                        ) {
                            for (idx in 7..11) {
                                TajerBoardTileCell(
                                    tile = TajerShahrBoardAndDecks.tileAt(idx),
                                    orientation = TileEdgeOrientation.RIGHT_COL,
                                    state = state,
                                    occupants = state.players.filter {
                                        !it.isBankrupt && it.position == idx && it.playerId != activeHopPlayerId
                                    },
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
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        for (idx in 18 downTo 12) {
                            val orient = if (idx == 18 || idx == 12) TileEdgeOrientation.CORNER else TileEdgeOrientation.BOTTOM_ROW
                            TajerBoardTileCell(
                                tile = TajerShahrBoardAndDecks.tileAt(idx),
                                orientation = orient,
                                state = state,
                                occupants = state.players.filter {
                                    !it.isBankrupt && it.position == idx && it.playerId != activeHopPlayerId
                                },
                                playerIndexById = playerIndexById,
                                onClick = { onTileClick(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }

                // Step-by-step hopping 3D pawn overlay along the perimeter
                if (activeHopPlayerId != null && activeHopTilePath.size > 1) {
                    val pawnPx = cellPx * 0.48f
                    val points = remember(activeHopTilePath, cellPx) {
                        activeHopTilePath.map { idx ->
                            val (col, row) = tileGridCoords(idx)
                            Offset(
                                x = col * cellPx + (cellPx - pawnPx) / 2f,
                                y = row * cellPx + (cellPx - pawnPx) / 2f
                            )
                        }
                    }
                    AnimatedHoppingPawn(
                        pathPointsPx = points,
                        color = activeHopColor,
                        pawnSize = with(LocalDensity.current) { pawnPx.toDp() },
                        jumpHeightPx = cellPx * 0.55f,
                        stepDurationMs = 155,
                        highlightBorder = true,
                        onStepLanded = {
                            GameSfxSynthesizer.play(GameSfxCue.PAWN_HOP, enabled = soundEnabled)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/**
 * Coordinates (col, row) in a 7x7 board perimeter for tile indices 0..23 clockwise.
 */
private fun tileGridCoords(index: Int): Pair<Int, Int> = when (index) {
    in 0..6 -> index to 0
    in 7..11 -> 6 to (index - 6)
    in 12..18 -> (18 - index) to 6
    in 19..23 -> 0 to (24 - index)
    else -> 0 to 0
}

@Composable
private fun MonopolyBoardCenterLawn(
    drawnCard: TajerCard?,
    isCardFaceUp: Boolean,
    onDismissCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(6.dp))
    ) {
        // Two-tone checkered grass canvas + recessed vignette shadow + 3D trees
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 10
            val rows = 10
            val cw = size.width / cols
            val ch = size.height / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val isLight = (r + c) % 2 == 0
                    drawRect(
                        color = if (isLight) TajerShahrPalette.LawnLight else TajerShahrPalette.LawnDark,
                        topLeft = Offset(c * cw, r * ch),
                        size = Size(cw + 0.5f, ch + 0.5f)
                    )
                }
            }

            // Inner recessed border shadow vignette
            val shadowDepth = size.minDimension * 0.08f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(TajerShahrPalette.LawnShadow.copy(alpha = 0.45f), Color.Transparent),
                    startY = 0f,
                    endY = shadowDepth
                ),
                size = Size(size.width, shadowDepth)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, TajerShahrPalette.LawnShadow.copy(alpha = 0.45f)),
                    startY = size.height - shadowDepth,
                    endY = size.height
                ),
                topLeft = Offset(0f, size.height - shadowDepth),
                size = Size(size.width, shadowDepth)
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(TajerShahrPalette.LawnShadow.copy(alpha = 0.40f), Color.Transparent),
                    startX = 0f,
                    endX = shadowDepth
                ),
                size = Size(shadowDepth, size.height)
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, TajerShahrPalette.LawnShadow.copy(alpha = 0.40f)),
                    startX = size.width - shadowDepth,
                    endX = size.width
                ),
                topLeft = Offset(size.width - shadowDepth, 0f),
                size = Size(shadowDepth, size.height)
            )

            // 4 Cute 3D top-down tree clusters around the lawn
            drawTreeCluster(Offset(size.width * 0.48f, size.height * 0.25f), size.minDimension * 0.055f)
            drawTreeCluster(Offset(size.width * 0.78f, size.height * 0.24f), size.minDimension * 0.060f)
            drawTreeCluster(Offset(size.width * 0.24f, size.height * 0.72f), size.minDimension * 0.058f)
            drawTreeCluster(Offset(size.width * 0.47f, size.height * 0.70f), size.minDimension * 0.052f)
        }

        // Embossed diagonal watermark «مونوپولی»
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(-34f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "مونوپولی",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = Color(0xFF1F4D0A).copy(alpha = 0.28f)
                )
            }
        }

        // Top-left angled 3D «خزانه» (Community Chest) card stack
        AngledDeckStack(
            labelFa = "خزانه",
            primaryColor = TajerShahrPalette.DeckBlue,
            darkColor = TajerShahrPalette.DeckBlueDark,
            icon = Icons.Filled.Inventory2,
            rotationDeg = -34f,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 12.dp, y = 18.dp)
                .testTag("monopoly_treasury_deck")
        )

        // Bottom-right angled 3D «شانس» (Chance) card stack
        AngledDeckStack(
            labelFa = "شانس",
            primaryColor = TajerShahrPalette.DeckRed,
            darkColor = TajerShahrPalette.DeckRedDark,
            icon = Icons.Filled.Campaign,
            rotationDeg = -34f,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-12).dp, y = (-18).dp)
                .testTag("monopoly_chance_deck")
        )

        // 3D Flip Card overlay when a Chance or Treasury card is drawn
        AnimatedVisibility(
            visible = drawnCard != null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.65f),
            exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.7f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(14.dp)
        ) {
            drawnCard?.let { card ->
                val isChance = card.deck == TajerCardDeckType.CHANCE
                val deckColor = if (isChance) TajerShahrPalette.DeckRed else TajerShahrPalette.DeckBlue
                val deckDark = if (isChance) TajerShahrPalette.DeckRedDark else TajerShahrPalette.DeckBlueDark

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Card3DFlip(
                        isFaceUp = isCardFaceUp,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .clickable { onDismissCard() }
                            .testTag("monopoly_drawn_card_flip"),
                        backContent = {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = deckColor,
                                border = BorderStroke(3.dp, Color.White),
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.verticalGradient(listOf(deckColor, deckDark))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = if (isChance) Icons.Filled.Campaign else Icons.Filled.CardGiftcard,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (isChance) "کارت شانس" else "کارت خزانه",
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 15.sp
                                        )
                                    }
                                }
                            }
                        },
                        frontContent = {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFFFBEB),
                                border = BorderStroke(2.5.dp, deckColor),
                                shadowElevation = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = deckColor
                                    ) {
                                        Text(
                                            text = card.deck.labelFa,
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = card.titleFa,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = TajerShahrPalette.InkDark,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = card.descriptionFa,
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        color = TajerShahrPalette.InkMuted,
                                        textAlign = TextAlign.Center,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTreeCluster(
    center: Offset,
    baseRadius: Float
) {
    val puffs = listOf(
        Triple(Offset(0f, 0f), baseRadius * 1.0f, Color(0xFF3F8A12)),
        Triple(Offset(-baseRadius * 0.72f, baseRadius * 0.35f), baseRadius * 0.78f, Color(0xFF4C9F1A)),
        Triple(Offset(baseRadius * 0.75f, baseRadius * 0.28f), baseRadius * 0.82f, Color(0xFF35790E))
    )
    // Drop shadow
    puffs.forEach { (off, r, _) ->
        drawCircle(
            color = Color(0xFF173D04).copy(alpha = 0.42f),
            radius = r,
            center = Offset(center.x + off.x + baseRadius * 0.28f, center.y + off.y + baseRadius * 0.34f)
        )
    }
    // Foliage base & specular crown
    puffs.forEach { (off, r, col) ->
        val c = Offset(center.x + off.x, center.y + off.y)
        drawCircle(color = col, radius = r, center = c)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFBEF264).copy(alpha = 0.85f), Color.Transparent),
                center = Offset(c.x - r * 0.28f, c.y - r * 0.3f),
                radius = r * 0.9f
            ),
            radius = r * 0.65f,
            center = Offset(c.x - r * 0.22f, c.y - r * 0.24f)
        )
    }
}

@Composable
private fun AngledDeckStack(
    labelFa: String,
    primaryColor: Color,
    darkColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    rotationDeg: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .rotate(rotationDeg)
            .size(width = 76.dp, height = 50.dp)
    ) {
        // 3D stack thickness card underneath
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color(0xFFD1D5DB),
            modifier = Modifier
                .fillMaxSize()
                .offset(x = 3.dp, y = 4.dp)
        ) {}
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color.White,
            shadowElevation = 6.dp,
            border = BorderStroke(1.5.dp, Color.White),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.linearGradient(listOf(primaryColor, darkColor))),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = labelFa,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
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
    orientation: TileEdgeOrientation,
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
    val groupColor = TajerShahrPalette.colorForGroup(tile.colorGroup)

    val bgColor = when {
        ownership?.isMortgaged == true -> Color(0xFFCBD5E1)
        tile.type == TajerTileType.START -> TajerShahrPalette.StartBg
        tile.type == TajerTileType.JAIL -> TajerShahrPalette.JailBg
        tile.type == TajerTileType.FREE_PARKING -> TajerShahrPalette.ParkingBg
        tile.type == TajerTileType.GO_TO_JAIL -> TajerShahrPalette.GoToJailBg
        tile.type == TajerTileType.CHANCE -> Color(0xFFFFF1F2)
        tile.type == TajerTileType.TREASURY -> Color(0xFFEFF6FF)
        tile.type == TajerTileType.TAX -> Color(0xFFFEF9C3)
        else -> TajerShahrPalette.Parchment
    }

    val borderColor = when {
        isPendingBuy -> TajerShahrPalette.AntiqueGold
        ownerColor != null -> ownerColor
        else -> TajerShahrPalette.ParchmentBorder
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(
                width = if (isPendingBuy || ownerColor != null) 1.8.dp else 0.7.dp,
                color = borderColor,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick)
            .testTag("tajer_tile_${tile.index}")
    ) {
        if (tile.type == TajerTileType.PROPERTY) {
            // Draw inward-facing neighborhood color strip + 3D houses/hotel
            val stripThickness = 9.dp
            val isHorizontalStrip = orientation == TileEdgeOrientation.TOP_ROW || orientation == TileEdgeOrientation.BOTTOM_ROW
            val stripAlign = when (orientation) {
                TileEdgeOrientation.TOP_ROW -> Alignment.BottomCenter
                TileEdgeOrientation.BOTTOM_ROW -> Alignment.TopCenter
                TileEdgeOrientation.RIGHT_COL -> Alignment.CenterStart
                TileEdgeOrientation.LEFT_COL -> Alignment.CenterEnd
                TileEdgeOrientation.CORNER -> Alignment.TopCenter
            }

            Box(
                modifier = Modifier
                    .align(stripAlign)
                    .then(
                        if (isHorizontalStrip) {
                            Modifier
                                .fillMaxWidth()
                                .height(stripThickness)
                        } else {
                            Modifier
                                .fillMaxHeight()
                                .width(stripThickness)
                        }
                    )
                    .background(groupColor),
                contentAlignment = Alignment.Center
            ) {
                if (ownership != null && ownership.level > 0) {
                    BuildingBadges(level = ownership.level, horizontal = isHorizontalStrip)
                } else if (ownerColor != null) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(1.dp)
                            .clip(CircleShape)
                            .background(ownerColor)
                    )
                }
            }

            // City name & readable price centered in the remaining space
            val contentPadding = when (orientation) {
                TileEdgeOrientation.TOP_ROW -> Modifier.padding(bottom = stripThickness)
                TileEdgeOrientation.BOTTOM_ROW -> Modifier.padding(top = stripThickness)
                TileEdgeOrientation.RIGHT_COL -> Modifier.padding(start = stripThickness)
                TileEdgeOrientation.LEFT_COL -> Modifier.padding(end = stripThickness)
                TileEdgeOrientation.CORNER -> Modifier
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(contentPadding)
                        .padding(horizontal = 1.dp, vertical = 1.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = tile.nameFa,
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (ownership?.isMortgaged == true) TajerShahrPalette.MortgageTint else TajerShahrPalette.InkDark,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    if (ownership?.isMortgaged == true) {
                        Text(
                            text = "رهن",
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Black,
                            color = TajerShahrPalette.DangerRed,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = PersianDigits.format(tile.price),
                            fontSize = 8.5.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF047857),
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            // Corner & Special tiles with bold crisp icons + concise label
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SpecialOrCornerTileContent(tile = tile)
            }
        }

        // Static 3D pawns for occupants on this tile
        if (occupants.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(1.dp),
                horizontalArrangement = Arrangement.spacedBy((-4).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                occupants.take(4).forEach { occ ->
                    val pIdx = playerIndexById[occ.playerId] ?: 0
                    Pawn3D(
                        color = TajerShahrPalette.pawnColorForIndex(pIdx),
                        size = if (occupants.size > 2) 17.dp else 21.dp,
                        highlightBorder = pIdx == state.activePlayerIndex
                    )
                }
            }
        }
    }
}

@Composable
private fun BuildingBadges(level: Int, horizontal: Boolean) {
    val isHotel = level >= TajerShahrConstants.MAX_BUILDING_LEVEL
    if (isHotel) {
        // Red 3D mini hotel
        Box(
            modifier = Modifier
                .size(if (horizontal) 10.dp else 7.dp, 6.5.dp)
                .shadow(1.dp, RoundedCornerShape(1.5.dp))
                .background(Color(0xFFDC2626), RoundedCornerShape(1.5.dp))
                .border(0.6.dp, Color(0xFFFDE68A), RoundedCornerShape(1.5.dp))
        )
    } else if (horizontal) {
        Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(level.coerceAtMost(4)) {
                Box(
                    modifier = Modifier
                        .size(5.5.dp)
                        .background(Color(0xFF22C55E), RoundedCornerShape(1.dp))
                        .border(0.5.dp, Color.White, RoundedCornerShape(1.dp))
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(1.5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            repeat(level.coerceAtMost(4)) {
                Box(
                    modifier = Modifier
                        .size(5.5.dp)
                        .background(Color(0xFF22C55E), RoundedCornerShape(1.dp))
                        .border(0.5.dp, Color.White, RoundedCornerShape(1.dp))
                )
            }
        }
    }
}

@Composable
private fun SpecialOrCornerTileContent(tile: TajerBoardTile) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (tile.type) {
            TajerTileType.START -> {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(TajerShahrPalette.StartGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "شروع",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    color = TajerShahrPalette.StartGreen,
                    maxLines = 1
                )
                Text(
                    text = "+۲۰۰",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF047857),
                    maxLines = 1
                )
            }
            TajerTileType.JAIL -> {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(TajerShahrPalette.JailOrange),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "زندان",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    color = TajerShahrPalette.JailOrange,
                    maxLines = 1
                )
            }
            TajerTileType.FREE_PARKING -> {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(TajerShahrPalette.ParkingBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsCar,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "پارکینگ",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    color = TajerShahrPalette.ParkingBlue,
                    maxLines = 1
                )
            }
            TajerTileType.GO_TO_JAIL -> {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(TajerShahrPalette.GoToJailPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Gavel,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "زندان!",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    color = TajerShahrPalette.GoToJailPurple,
                    maxLines = 1
                )
            }
            TajerTileType.CHANCE -> {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = TajerShahrPalette.DeckRed,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "شانس",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    color = TajerShahrPalette.DeckRed,
                    maxLines = 1
                )
            }
            TajerTileType.TREASURY -> {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    tint = TajerShahrPalette.DeckBlue,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "خزانه",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    color = TajerShahrPalette.DeckBlue,
                    maxLines = 1
                )
            }
            TajerTileType.TAX -> {
                Icon(
                    imageVector = Icons.Filled.Paid,
                    contentDescription = null,
                    tint = Color(0xFFB45309),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "مالیات",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF92400E),
                    maxLines = 1
                )
                Text(
                    text = PersianDigits.format(tile.taxAmount),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFB45309),
                    maxLines = 1
                )
            }
            TajerTileType.PROPERTY -> Unit
        }
    }
}
