package com.example.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.gameapi.GameMetadata
import com.example.core.util.PersianDigits
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.codenames.CodenamesConstants
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.hokm.HokmConstants
import com.example.game.khafashi.KhafashiConstants
import com.example.game.mafia.MafiaConstants
import com.example.game.mensch.MenschConstants
import com.example.game.pantomime.PantomimeConstants
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.snakesandladders.SnakesAndLaddersConstants
import com.example.game.spy.SpyConstants
import com.example.game.tajershahr.TajerShahrConstants
import com.example.game.uno.UnoConstants
import com.example.game.yogi.YogiConstants
import com.example.ui.chaharbarg.SoloChaharBargSetupDialog
import com.example.ui.components.SafeGameArtworkImage

private val HOME_POPULARITY_ORDER: List<String> = listOf(
    HokmConstants.GAME_ID,
    MafiaConstants.GAME_ID,
    ChaharBargConstants.GAME_ID,
    MenschConstants.GAME_ID,
    UnoConstants.GAME_ID,
    EsmFamilConstants.GAME_ID,
    SpyConstants.GAME_ID,
    HaftKhabisConstants.GAME_ID,
    CodenamesConstants.GAME_ID,
    DotsAndBoxesConstants.GAME_ID,
    SnakesAndLaddersConstants.GAME_ID,
    TajerShahrConstants.GAME_ID,
    SherYadetNareConstants.GAME_ID,
    PantomimeConstants.GAME_ID,
    KhafashiConstants.GAME_ID,
    YogiConstants.GAME_ID
)

private val HOME_POPULARITY_RANK: Map<String, Int> =
    HOME_POPULARITY_ORDER.withIndex().associate { (index, id) -> id to index }

private val HOME_TOP_POPULAR_IDS: Set<String> = setOf(
    HokmConstants.GAME_ID,
    MafiaConstants.GAME_ID,
    ChaharBargConstants.GAME_ID,
    MenschConstants.GAME_ID
)

private val HOME_SOLO_AI_IDS: Set<String> =
    SOLO_AI_GAME_OPTIONS.mapTo(HashSet()) { it.gameId }

private val HOME_PASS_AND_PLAY_IDS: Set<String> =
    PASS_AND_PLAY_GAME_OPTIONS.mapTo(HashSet()) { it.gameId }

internal fun sortGamesByHomePopularity(games: List<GameMetadata>): List<GameMetadata> {
    return games.withIndex()
        .sortedWith(
            compareBy<IndexedValue<GameMetadata>>(
                { HOME_POPULARITY_RANK[it.value.id] ?: Int.MAX_VALUE },
                { it.index }
            )
        )
        .map { it.value }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onCreateRoomClick: () -> Unit,
    onJoinRoomClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onGameClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenPartyStats: () -> Unit = {},
    onOpenPlayerProfile: () -> Unit = {},
    onOpenPartyOrganizer: (() -> Unit)? = null,
    onStartSoloChaharBarg: ((botCount: Int, config: ChaharBargConfig) -> Unit)? = null,
    onOpenSoloAiPicker: (() -> Unit)? = null,
    onOpenPassAndPlayPicker: (() -> Unit)? = null,
    onOpenTournament: (() -> Unit)? = null,
    hasActiveTournament: Boolean = false,
    activeTournamentSubtitleFa: String? = null
) {
    var showSoloDialog by remember { mutableStateOf(false) }
    val sortedGames = remember(uiState.catalogGames) {
        sortGamesByHomePopularity(uiState.catalogGames)
    }
    val gameRows = remember(sortedGames) {
        sortedGames.chunked(2)
    }
    val resolvedSoloClick: (() -> Unit)? = onOpenSoloAiPicker ?: if (onStartSoloChaharBarg != null) {
        { showSoloDialog = true }
    } else null

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("home_title")
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenPartyStats,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_party_stats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "جام دورهمی و آمار",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.home_settings_cd),
                            tint = MaterialTheme.colorScheme.onBackground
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
                    .testTag("home_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "hero_banner") {
                    HeroBannerCard(
                        onOpenPlayerProfile = onOpenPlayerProfile,
                        onOpenPartyOrganizer = onOpenPartyOrganizer
                    )
                }

                item(key = "room_actions") {
                    RoomActionsGrid(
                        onCreateRoomClick = onCreateRoomClick,
                        onJoinRoomClick = onJoinRoomClick,
                        onSoloClick = resolvedSoloClick,
                        onPassAndPlayClick = onOpenPassAndPlayPicker
                    )
                }

                if (onOpenTournament != null) {
                    item(key = "tournament_entry") {
                        TournamentEntryBannerTile(
                            hasActiveTournament = hasActiveTournament,
                            activeSubtitleFa = activeTournamentSubtitleFa,
                            onClick = onOpenTournament
                        )
                    }
                }

                item(key = "catalog_header") {
                    CatalogSectionHeader(gameCount = sortedGames.size)
                }

                if (sortedGames.isEmpty()) {
                    item(key = "catalog_empty") {
                        EmptyCatalogCard()
                    }
                } else {
                    items(
                        items = gameRows,
                        key = { row -> "row_" + row.joinToString("_") { it.id } }
                    ) { rowGames ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowGames.forEach { game ->
                                GameCatalogGridCard(
                                    game = game,
                                    isPopular = game.id in HOME_TOP_POPULAR_IDS,
                                    supportsSoloAi = game.id in HOME_SOLO_AI_IDS,
                                    supportsPassAndPlay = game.id in HOME_PASS_AND_PLAY_IDS,
                                    onClick = { onGameClick(game.id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            if (rowGames.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }

    if (showSoloDialog && onOpenSoloAiPicker == null && onStartSoloChaharBarg != null) {
        SoloChaharBargSetupDialog(
            onStartSoloMatch = { botCount, config ->
                showSoloDialog = false
                onStartSoloChaharBarg(botCount, config)
            },
            onDismiss = { showSoloDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroBannerCard(
    onOpenPlayerProfile: () -> Unit = {},
    onOpenPartyOrganizer: (() -> Unit)? = null
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_hero_card"),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 176.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hub_hero),
                contentDescription = stringResource(R.string.home_hero_image_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.scrim.copy(alpha = 0.22f),
                                MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.scrim.copy(alpha = 0.86f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                Color.Transparent,
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 176.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WifiOff,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.app_offline_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenPlayerProfile,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_profile_stats_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "پروفایل و آمار",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (onOpenPartyOrganizer != null) {
                            Surface(
                                onClick = onOpenPartyOrganizer,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_party_organizer_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Casino,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "ابزار دورهمی",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_hero_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.home_hero_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * شبکه ۲×۲ اقدامات اصلی در صفحه خانه (RTL):
 * ردیف اول: راست = ساخت اتاق، چپ = پیوستن به اتاق
 * ردیف دوم: راست = بازی تک‌نفره، چپ = بازی روی یک گوشی
 */
@Composable
private fun RoomActionsGrid(
    onCreateRoomClick: () -> Unit,
    onJoinRoomClick: () -> Unit,
    onSoloClick: (() -> Unit)? = null,
    onPassAndPlayClick: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // ردیف ۱: ساخت اتاق (شروع/راست) | پیوستن به اتاق (پایان/چپ)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeActionTile(
                title = "ساخت اتاق",
                subtitle = "شبکه محلی (آنلاین به‌زودی)",
                icon = Icons.Filled.AddCircle,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                iconBadgeColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                border = null,
                testTag = "create_room_button",
                onClick = onCreateRoomClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            HomeActionTile(
                title = "پیوستن به اتاق",
                subtitle = "وای‌فای یا کد محلی",
                icon = Icons.AutoMirrored.Filled.Login,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                iconBadgeColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                testTag = "join_room_button",
                onClick = onJoinRoomClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // ردیف ۲: بازی تک‌نفره (زیر ساخت اتاق) | بازی روی یک گوشی (زیر پیوستن به اتاق)
        if (onSoloClick != null || onPassAndPlayClick != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onSoloClick != null) {
                    HomeActionTile(
                        title = "بازی تک‌نفره",
                        subtitle = "رقابت با هوش مصنوعی",
                        icon = Icons.Filled.SmartToy,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        iconBadgeColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                        testTag = "solo_chahar_barg_button",
                        onClick = onSoloClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                if (onPassAndPlayClick != null) {
                    HomeActionTile(
                        title = "بازی روی یک گوشی",
                        subtitle = "دورهمی بدون نیاز به اتصال",
                        icon = Icons.Filled.PhoneAndroid,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        iconBadgeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        iconTint = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        testTag = "home_pass_and_play_button",
                        onClick = onPassAndPlayClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HomeActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    iconBadgeColor: Color,
    border: BorderStroke?,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = contentColor
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 108.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = border,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconBadgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TournamentEntryBannerTile(
    hasActiveTournament: Boolean,
    activeSubtitleFa: String?,
    onClick: () -> Unit
) {
    val obsidianDark = com.example.ui.theme.NightBackground
    val obsidianDeep = com.example.ui.theme.NightSurface
    val goldAccent = com.example.ui.theme.SaffronGoldLight
    val emeraldTint = com.example.ui.theme.CardSelectionEmerald

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (hasActiveTournament) 1.5.dp else 1.dp,
            color = if (hasActiveTournament) goldAccent.copy(alpha = 0.8f) else goldAccent.copy(alpha = 0.35f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .testTag("home_tournament_tile")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            obsidianDark,
                            obsidianDeep,
                            emeraldTint.copy(alpha = 0.28f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(goldAccent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = goldAccent,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "جام دورهمی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = activeSubtitleFa?.takeIf { it.isNotBlank() }
                        ?: "تورنمنت چندبازی با جدول امتیاز و سکوی قهرمانی",
                    style = MaterialTheme.typography.labelSmall,
                    color = com.example.ui.theme.NightOnSurfaceSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hasActiveTournament) {
                Surface(
                    shape = CircleShape,
                    color = goldAccent.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {}
                        .testTag("home_tournament_active_badge")
                ) {
                    Text(
                        text = "ادامه جام فعال",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = goldAccent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogSectionHeader(gameCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(R.string.home_catalog_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "مرتب‌شده بر اساس محبوبیت دورهمی",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Text(
                text = stringResource(
                    R.string.home_catalog_count_format,
                    PersianDigits.format(gameCount)
                ),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("catalog_count_badge")
            )
        }
    }
}

@Composable
private fun EmptyCatalogCard() {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_catalog_state"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Extension,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.home_catalog_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.home_catalog_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AssistChip(
                onClick = {},
                enabled = false,
                label = {
                    Text(
                        text = stringResource(R.string.home_catalog_upcoming_chip),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    disabledLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameCatalogGridCard(
    game: GameMetadata,
    isPopular: Boolean,
    supportsSoloAi: Boolean,
    supportsPassAndPlay: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "game_card_press_scale"
    )
    ElevatedCard(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag("game_card_${game.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
            ) {
                SafeGameArtworkImage(
                    cardImageRes = game.cardImageRes,
                    contentDescription = game.titleFa,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.14f),
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.74f)
                                )
                            )
                        )
                )

                if (isPopular) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "محبوب",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = game.playerLimit.badgeTextFa,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = game.titleFa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (supportsSoloAi) {
                        GameCapabilityChip(
                            label = "هوش مصنوعی",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f),
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    if (supportsPassAndPlay) {
                        GameCapabilityChip(
                            label = "تک‌گوشی",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (!supportsSoloAi && !supportsPassAndPlay) {
                        GameCapabilityChip(
                            label = game.category.titleFa,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameCapabilityChip(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}
