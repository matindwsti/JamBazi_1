package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameMetadata
import com.example.core.util.PersianDigits
import com.example.domain.model.PartyFilterMode
import com.example.domain.model.PartyGameCandidate
import com.example.domain.model.PartyGamePickerEngine
import com.example.domain.model.PartyShuffleEngine
import com.example.domain.model.SavedPartyRoster
import com.example.domain.model.SavedPartyRostersJsonCodec
import com.example.domain.model.resolvePartyRandomSeed
import com.example.ui.home.PASS_AND_PLAY_GAME_OPTIONS
import com.example.ui.home.SOLO_AI_GAME_OPTIONS

private enum class PartyOrganizerTab(
    val titleFa: String,
    val testTag: String
) {
    PICKER("چه بازی‌ای بکنیم؟", "party_tab_picker"),
    SHUFFLER("قرعه‌کشی و تیم‌بندی", "party_tab_shuffler")
}

fun buildPartyGameCandidates(catalogGames: List<GameMetadata>): List<PartyGameCandidate> {
    val passAndPlayById = PASS_AND_PLAY_GAME_OPTIONS.associateBy { it.gameId }
    val soloAiById = SOLO_AI_GAME_OPTIONS.associateBy { it.gameId }
    return catalogGames.map { game ->
        val pnpOption = passAndPlayById[game.id]
        val soloOption = soloAiById[game.id]
        val pnpAllowed = pnpOption?.let { opt ->
            if (!opt.allowedPlayerCounts.isNullOrEmpty()) {
                opt.allowedPlayerCounts.toSet()
            } else {
                (opt.minPlayers..opt.maxPlayers).toSet()
            }
        }
        val soloAllowed = soloOption?.allowedPlayerCounts
        val localNetworkAllowed = game.playerLimit.allowedCounts
            ?.filter { it in game.playerLimit.minPlayers..game.playerLimit.maxPlayers }
            ?.toSet()
            ?: (game.playerLimit.minPlayers..game.playerLimit.maxPlayers).toSet()

        PartyGameCandidate(
            gameId = game.id,
            titleFa = game.titleFa,
            minPlayers = game.playerLimit.minPlayers,
            maxPlayers = game.playerLimit.maxPlayers,
            supportsPassAndPlay = pnpOption != null,
            supportsSoloAi = soloOption != null,
            supportsLocalNetwork = localNetworkAllowed.isNotEmpty(),
            allowedPassAndPlayCounts = pnpAllowed,
            allowedSoloAiCounts = soloAllowed,
            allowedLocalNetworkCounts = localNetworkAllowed
        )
    }
}

/**
 * ابزار هوشمند دورهمی (کاملاً آفلاین و RTL):
 * ۱. «چه بازی‌ای بکنیم؟» با فیلتر تعداد بازیکن و حالت اجرا + آموزش سریع و شروع مستقیم
 * ۲. «قرعه‌کشی و تیم‌بندی» با جمع‌های ذخیره‌شده، انتخاب شروع‌کننده، بُر زدن ترتیب و تیم‌بندی متوازن
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PartyOrganizerSheet(
    catalogGames: List<GameMetadata> = remember { DefaultGameRegistry.create().catalogGames() },
    savedRosters: List<SavedPartyRoster> = emptyList(),
    onSaveRoster: ((name: String, playerNames: List<String>) -> Unit)? = null,
    onDeleteRoster: ((rosterId: String) -> Unit)? = null,
    onLaunchPassAndPlay: ((gameId: String) -> Unit)? = null,
    onLaunchSoloAi: ((gameId: String) -> Unit)? = null,
    onOpenGameDetail: ((gameId: String) -> Unit)? = null,
    onDismiss: () -> Unit,
    initialSeed: Long? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val candidates = remember(catalogGames) { buildPartyGameCandidates(catalogGames) }
    var activeTab by remember { mutableStateOf(PartyOrganizerTab.PICKER) }
    var rollCounter by remember(initialSeed) { mutableLongStateOf(resolvePartyRandomSeed(initialSeed)) }
    var quickGuideGameId by remember { mutableStateOf<String?>(null) }

    // Picker state
    var playerCount by remember { mutableIntStateOf(4) }
    var filterMode by remember { mutableStateOf(PartyFilterMode.ALL) }
    val eligibleGames = remember(candidates, playerCount, filterMode) {
        PartyGamePickerEngine.eligibleGames(candidates, playerCount, filterMode)
    }
    var pickedGame by remember { mutableStateOf<PartyGameCandidate?>(null) }

    // Shuffler state
    val rosterDraft = remember {
        val seedList = savedRosters.firstOrNull()?.playerNames
            ?: listOf("سارا", "علی", "نگار", "رضا")
        mutableStateListOf<String>().apply { addAll(seedList) }
    }
    var newPlayerInput by remember { mutableStateOf("") }
    var selectedTeamCount by remember { mutableIntStateOf(2) }
    var starterName by remember { mutableStateOf<String?>(null) }
    var shuffledOrder by remember { mutableStateOf<List<String>>(emptyList()) }
    var balancedTeams by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var showSaveRosterDialog by remember { mutableStateOf(false) }

    fun nextSeed(): Long {
        rollCounter += 7919L
        return rollCounter
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("party_organizer_sheet")
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Casino,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "ابزار دورهمی",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "پیشنهاد هوشمند بازی، قرعه‌کشی و تیم‌بندی",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("party_organizer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن ابزار دورهمی"
                        )
                    }
                }

                // Segmented tab row
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PartyOrganizerTab.entries.forEach { tab ->
                            val isSelected = activeTab == tab
                            val bgColor by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                animationSpec = tween(180),
                                label = "party_tab_bg"
                            )
                            val fgColor by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                animationSpec = tween(180),
                                label = "party_tab_fg"
                            )
                            Surface(
                                onClick = { activeTab = tab },
                                shape = CircleShape,
                                color = bgColor,
                                contentColor = fgColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag(tab.testTag)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = tab.titleFa,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "party_tab_content"
                ) { tab ->
                    when (tab) {
                        PartyOrganizerTab.PICKER -> {
                            PartyGamePickerTabContent(
                                playerCount = playerCount,
                                onPlayerCountChange = { updated ->
                                    playerCount = updated.coerceIn(
                                        SavedPartyRostersJsonCodec.MIN_PLAYERS,
                                        SavedPartyRostersJsonCodec.MAX_PLAYERS
                                    )
                                    val stillValid = pickedGame?.let { current ->
                                        PartyGamePickerEngine.eligibleGames(candidates, playerCount, filterMode)
                                            .any { it.gameId == current.gameId }
                                    } ?: false
                                    if (!stillValid) pickedGame = null
                                },
                                filterMode = filterMode,
                                onFilterModeChange = { updated ->
                                    filterMode = updated
                                    val stillValid = pickedGame?.let { current ->
                                        PartyGamePickerEngine.eligibleGames(candidates, playerCount, updated)
                                            .any { it.gameId == current.gameId }
                                    } ?: false
                                    if (!stillValid) pickedGame = null
                                },
                                eligibleGames = eligibleGames,
                                pickedGame = pickedGame,
                                onRollGame = {
                                    pickedGame = PartyGamePickerEngine.pickRandomGame(
                                        eligible = eligibleGames,
                                        seed = nextSeed(),
                                        excludeGameId = pickedGame?.gameId
                                    )
                                },
                                onOpenQuickGuide = { gameId -> quickGuideGameId = gameId },
                                onLaunchPassAndPlay = onLaunchPassAndPlay,
                                onLaunchSoloAi = onLaunchSoloAi,
                                onOpenGameDetail = onOpenGameDetail
                            )
                        }

                        PartyOrganizerTab.SHUFFLER -> {
                            PartyShufflerTabContent(
                                savedRosters = savedRosters,
                                onLoadRoster = { roster ->
                                    rosterDraft.clear()
                                    rosterDraft.addAll(roster.playerNames)
                                    starterName = null
                                    shuffledOrder = emptyList()
                                    balancedTeams = emptyList()
                                },
                                onOpenSaveRosterDialog = if (onSaveRoster != null) {
                                    { showSaveRosterDialog = true }
                                } else null,
                                showSaveRosterDialog = showSaveRosterDialog && onSaveRoster != null,
                                onSaveRosterConfirmed = { name ->
                                    onSaveRoster?.invoke(name, rosterDraft.toList())
                                    showSaveRosterDialog = false
                                },
                                onDismissSaveRosterDialog = { showSaveRosterDialog = false },
                                onDeleteRoster = onDeleteRoster,
                                rosterDraft = rosterDraft,
                                newPlayerInput = newPlayerInput,
                                onNewPlayerInputChange = {
                                    if (it.length <= SavedPartyRostersJsonCodec.MAX_PLAYER_NAME_LENGTH) {
                                        newPlayerInput = it
                                    }
                                },
                                onAddPlayer = {
                                    val clean = newPlayerInput.trim()
                                    if (clean.isNotEmpty() && rosterDraft.size < SavedPartyRostersJsonCodec.MAX_PLAYERS) {
                                        rosterDraft.add(clean)
                                        newPlayerInput = ""
                                    }
                                },
                                onRemovePlayer = { index ->
                                    if (index in rosterDraft.indices) {
                                        rosterDraft.removeAt(index)
                                    }
                                },
                                selectedTeamCount = selectedTeamCount,
                                onTeamCountSelected = { selectedTeamCount = it },
                                starterName = starterName,
                                shuffledOrder = shuffledOrder,
                                balancedTeams = balancedTeams,
                                onPickStarter = {
                                    val picked = PartyShuffleEngine.pickStarter(rosterDraft.toList(), nextSeed())
                                    starterName = picked
                                },
                                onShuffleOrder = {
                                    shuffledOrder = PartyShuffleEngine.shuffleOrder(rosterDraft.toList(), nextSeed())
                                },
                                onSplitTeams = {
                                    balancedTeams = PartyShuffleEngine.splitIntoBalancedTeams(
                                        names = rosterDraft.toList(),
                                        teamCount = selectedTeamCount,
                                        seed = nextSeed()
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.padding(bottom = 10.dp))
            }
        }
    }

    quickGuideGameId?.let { gameId ->
        GameQuickGuideSheet(
            gameId = gameId,
            onDismiss = { quickGuideGameId = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartyGamePickerTabContent(
    playerCount: Int,
    onPlayerCountChange: (Int) -> Unit,
    filterMode: PartyFilterMode,
    onFilterModeChange: (PartyFilterMode) -> Unit,
    eligibleGames: List<PartyGameCandidate>,
    pickedGame: PartyGameCandidate?,
    onRollGame: () -> Unit,
    onOpenQuickGuide: (String) -> Unit,
    onLaunchPassAndPlay: ((String) -> Unit)?,
    onLaunchSoloAi: ((String) -> Unit)?,
    onOpenGameDetail: ((String) -> Unit)?
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Player count stepper
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "چند نفرید؟",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${PersianDigits.format(eligibleGames.size)} بازی مناسب پیدا شد",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("party_eligible_count_label")
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onPlayerCountChange(playerCount - 1) },
                        enabled = playerCount > SavedPartyRostersJsonCodec.MIN_PLAYERS,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("party_picker_count_minus")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "کاهش تعداد بازیکنان"
                        )
                    }
                    Text(
                        text = PersianDigits.format(playerCount),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("party_picker_count_value")
                    )
                    IconButton(
                        onClick = { onPlayerCountChange(playerCount + 1) },
                        enabled = playerCount < SavedPartyRostersJsonCodec.MAX_PLAYERS,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("party_picker_count_plus")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "افزایش تعداد بازیکنان"
                        )
                    }
                }
            }
        }

        // Mode filter chips
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "حالت بازی",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PartyFilterMode.entries.forEach { mode ->
                    val selected = filterMode == mode
                    Surface(
                        onClick = { onFilterModeChange(mode) },
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (selected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("party_filter_${mode.wireCode}")
                    ) {
                        Text(
                            text = mode.titleFa,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Roll CTA
        Button(
            onClick = onRollGame,
            enabled = eligibleGames.isNotEmpty(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("party_roll_game_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Casino,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (pickedGame == null) "قرعه‌کشی بازی!" else "یک پیشنهاد دیگر!",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (eligibleGames.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "برای این تعداد بازیکن و حالت، بازی‌ای پیدا نشد. حالت «همه» را انتخاب کنید یا تعداد نفرات را تغییر دهید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        AnimatedContent(
            targetState = pickedGame,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
            label = "party_picked_card"
        ) { candidate ->
            if (candidate != null) {
                PickedGameResultCard(
                    candidate = candidate,
                    playerCount = playerCount,
                    preferredFilter = filterMode,
                    onOpenQuickGuide = { onOpenQuickGuide(candidate.gameId) },
                    onLaunchPassAndPlay = onLaunchPassAndPlay,
                    onLaunchSoloAi = onLaunchSoloAi,
                    onOpenGameDetail = onOpenGameDetail
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickedGameResultCard(
    candidate: PartyGameCandidate,
    playerCount: Int,
    preferredFilter: PartyFilterMode,
    onOpenQuickGuide: () -> Unit,
    onLaunchPassAndPlay: ((String) -> Unit)?,
    onLaunchSoloAi: ((String) -> Unit)?,
    onOpenGameDetail: ((String) -> Unit)?
) {
    val canPassAndPlayHere = candidate.supportsPlayerCount(playerCount, PartyFilterMode.PASS_AND_PLAY)
    val canSoloAiHere = candidate.supportsPlayerCount(playerCount, PartyFilterMode.SOLO_AI)
    val canLocalNetworkHere = candidate.supportsPlayerCount(playerCount, PartyFilterMode.LOCAL_NETWORK)

    val launchLabel: String
    val launchAction: (() -> Unit)?
    when {
        preferredFilter == PartyFilterMode.SOLO_AI && canSoloAiHere && onLaunchSoloAi != null -> {
            launchLabel = "شروع با ربات"
            launchAction = { onLaunchSoloAi(candidate.gameId) }
        }
        preferredFilter == PartyFilterMode.PASS_AND_PLAY && canPassAndPlayHere && onLaunchPassAndPlay != null -> {
            launchLabel = "شروع تک‌گوشی"
            launchAction = { onLaunchPassAndPlay(candidate.gameId) }
        }
        preferredFilter == PartyFilterMode.LOCAL_NETWORK && onOpenGameDetail != null -> {
            launchLabel = "صفحه بازی"
            launchAction = { onOpenGameDetail(candidate.gameId) }
        }
        canPassAndPlayHere && onLaunchPassAndPlay != null -> {
            launchLabel = "شروع تک‌گوشی"
            launchAction = { onLaunchPassAndPlay(candidate.gameId) }
        }
        canSoloAiHere && onLaunchSoloAi != null -> {
            launchLabel = "شروع با ربات"
            launchAction = { onLaunchSoloAi(candidate.gameId) }
        }
        onOpenGameDetail != null -> {
            launchLabel = "صفحه بازی"
            launchAction = { onOpenGameDetail(candidate.gameId) }
        }
        else -> {
            launchLabel = "صفحه بازی"
            launchAction = null
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("party_picked_game_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "پیشنهاد دورهمی:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = candidate.titleFa,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("party_picked_game_title")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val displayCounts = candidate.allowedCountsFor(preferredFilter).sorted()
                val countLabel = if (displayCounts.size > 1 && displayCounts.last() - displayCounts.first() + 1 == displayCounts.size) {
                    "${PersianDigits.format(displayCounts.first())} تا ${PersianDigits.format(displayCounts.last())} نفر"
                } else if (displayCounts.isNotEmpty()) {
                    displayCounts.joinToString("، ") { PersianDigits.format(it) } + " نفر"
                } else {
                    "${PersianDigits.format(candidate.minPlayers)} تا ${PersianDigits.format(candidate.maxPlayers)} نفر"
                }
                MiniModePill(countLabel)
                if (canPassAndPlayHere) MiniModePill("تک‌گوشی")
                if (canSoloAiHere) MiniModePill("با ربات")
                if (canLocalNetworkHere) MiniModePill("شبکه محلی")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenQuickGuide,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("party_picked_quick_guide_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("آموزش سریع", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (launchAction != null) {
                    Button(
                        onClick = launchAction,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("party_picked_launch_button")
                    ) {
                        Icon(
                            imageVector = if (launchLabel.contains("ربات")) Icons.Filled.SmartToy else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(launchLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniModePill(label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartyShufflerTabContent(
    savedRosters: List<SavedPartyRoster>,
    onLoadRoster: (SavedPartyRoster) -> Unit,
    onOpenSaveRosterDialog: (() -> Unit)?,
    showSaveRosterDialog: Boolean,
    onSaveRosterConfirmed: (String) -> Unit,
    onDismissSaveRosterDialog: () -> Unit,
    onDeleteRoster: ((String) -> Unit)?,
    rosterDraft: List<String>,
    newPlayerInput: String,
    onNewPlayerInputChange: (String) -> Unit,
    onAddPlayer: () -> Unit,
    onRemovePlayer: (Int) -> Unit,
    selectedTeamCount: Int,
    onTeamCountSelected: (Int) -> Unit,
    starterName: String?,
    shuffledOrder: List<String>,
    balancedTeams: List<List<String>>,
    onPickStarter: () -> Unit,
    onShuffleOrder: () -> Unit,
    onSplitTeams: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Saved rosters quick load
        if (savedRosters.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "جمع‌های ذخیره‌شده",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("party_saved_rosters_row")
                ) {
                    savedRosters.forEach { roster ->
                        Surface(
                            onClick = { onLoadRoster(roster) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("party_saved_roster_chip_${roster.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = if (onDeleteRoster != null) 4.dp else 10.dp, top = 4.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${roster.name} (${PersianDigits.format(roster.playerNames.size)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (onDeleteRoster != null) {
                                    IconButton(
                                        onClick = { onDeleteRoster(roster.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "حذف ${roster.name}",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick add player
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newPlayerInput,
                onValueChange = onNewPlayerInputChange,
                singleLine = true,
                label = { Text("نام بازیکن جدید") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("party_shuffler_name_input")
            )
            Button(
                onClick = onAddPlayer,
                enabled = newPlayerInput.trim().isNotEmpty() && rosterDraft.size < SavedPartyRostersJsonCodec.MAX_PLAYERS,
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .testTag("party_shuffler_add_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "افزودن بازیکن",
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Active player chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            rosterDraft.forEachIndexed { index, name ->
                Surface(
                    onClick = { onRemovePlayer(index) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("party_shuffler_player_chip_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "حذف $name",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (onOpenSaveRosterDialog != null && rosterDraft.size >= SavedPartyRostersJsonCodec.MIN_PLAYERS) {
            if (showSaveRosterDialog) {
                SavePartyRosterDialog(
                    playerCount = rosterDraft.size,
                    onSave = onSaveRosterConfirmed,
                    onDismiss = onDismissSaveRosterDialog
                )
            } else {
                OutlinedButton(
                    onClick = onOpenSaveRosterDialog,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("party_save_current_roster_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ذخیره این جمع برای دفعات بعد")
                }
            }
        }

        // Starter + Shuffle actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPickStarter,
                enabled = rosterDraft.isNotEmpty(),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("party_pick_starter_button")
            ) {
                Text(
                    text = "انتخاب تصادفی شروع‌کننده",
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            OutlinedButton(
                onClick = onShuffleOrder,
                enabled = rosterDraft.size >= 2,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("party_shuffle_order_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("بُر زدن ترتیب", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Team splitter controls
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "تیم‌بندی متوازن",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(2, 3, 4).forEach { count ->
                        val selected = selectedTeamCount == count
                        Surface(
                            onClick = { onTeamCountSelected(count) },
                            shape = CircleShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("party_team_count_$count")
                        ) {
                            Text(
                                text = "${PersianDigits.format(count)} تیم",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Button(
                        onClick = onSplitTeams,
                        enabled = rosterDraft.size >= 2,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("party_split_teams_button")
                    ) {
                        Text(
                            text = "تقسیم به ${PersianDigits.format(selectedTeamCount)} تیم",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Starter result card
        starterName?.let { starter ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("party_starter_result_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "شروع‌کننده بازی",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = starter,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Shuffled order card
        if (shuffledOrder.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("party_order_result_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ترتیب جدید بازیکنان",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        shuffledOrder.forEachIndexed { idx, name ->
                            MiniModePill("${PersianDigits.format(idx + 1)}. $name")
                        }
                    }
                }
            }
        }

        // Balanced teams result cards
        if (balancedTeams.isNotEmpty()) {
            val teamColors = listOf(
                MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer,
                MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer,
                MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer,
                MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("party_teams_result_card")
            ) {
                balancedTeams.forEachIndexed { index, members ->
                    val (bg, fg) = teamColors[index % teamColors.size]
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = bg, contentColor = fg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "تیم ${PersianDigits.format(index + 1)} (${PersianDigits.format(members.size)} نفر)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = members.joinToString(" • "),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SavePartyRosterDialog(
    playerCount: Int,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var rosterName by remember { mutableStateOf("") }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("save_party_roster_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ذخیره جمع دورهمی",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "نامی برای این گروه ${PersianDigits.format(playerCount)} نفره انتخاب کنید تا دفعه بعد با یک لمس بارگذاری شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = rosterName,
                onValueChange = {
                    if (it.length <= SavedPartyRostersJsonCodec.MAX_NAME_LENGTH) {
                        rosterName = it
                    }
                },
                singleLine = true,
                label = { Text("مثلاً: جمع پنج‌شنبه‌ها") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_party_roster_name_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("انصراف")
                }
                Button(
                    onClick = { onSave(rosterName.trim()) },
                    enabled = rosterName.trim().isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_party_roster_confirm_button")
                ) {
                    Text("ذخیره")
                }
            }
        }
    }
}
