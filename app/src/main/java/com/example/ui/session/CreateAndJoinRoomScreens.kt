package com.example.ui.session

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.util.PersianDigits
import com.example.governance.RoomGovernanceConstants
import com.example.governance.RoomGovernanceMode
import com.example.transport.DiscoveredRoom
import com.example.transport.PeerEndpointAddress
import com.example.transport.TransportMode
import com.example.transport.relay.RelayEndpointConfig
import com.example.transport.relay.RelayProtocolCodec
import com.example.ui.components.PlayerAvatarPickerCard
import com.example.ui.components.RoomInviteQrPayload

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRoomScreen(
    uiState: SessionScreenUiState,
    onDisplayNameChange: (String) -> Unit,
    onGovernanceModeSelected: (RoomGovernanceMode) -> Unit,
    onMaxPlayersChange: (Int) -> Unit,
    onTransportModeSelected: (TransportMode) -> Unit,
    onPermissionsResult: (Map<String, Boolean>) -> Unit,
    onRefreshNetwork: () -> Unit,
    onCreateRoomClick: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onAvatarSelected: (String) -> Unit = {},
    onFrameSelected: (String) -> Unit = {},
    onCreateOnlineRoomClick: ((relayEndpointRaw: String) -> Unit)? = null,
    onRelayEndpointChange: (String) -> Unit = {}
) {
    BackHandler(onBack = onNavigateBack)

    var isOnlineMode by remember { mutableStateOf(false) }
    var relayEndpointInput by remember { mutableStateOf(uiState.onlineRelayEndpoint) }
    var relayEndpointEdited by remember { mutableStateOf(false) }
    var onlineValidationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.onlineRelayEndpoint) {
        if (!relayEndpointEdited && uiState.onlineRelayEndpoint.isNotBlank()) {
            relayEndpointInput = uiState.onlineRelayEndpoint
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("create_room_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = if (isOnlineMode) "ساخت اتاق آنلاین" else "ساخت اتاق آفلاین",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.testTag("create_room_title")
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("create_room_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت"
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
                    .testTag("create_room_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "connection_mode_selector") {
                    ConnectionModeSelectorCard(
                        isOnlineMode = isOnlineMode,
                        lanTestTag = "create_mode_lan_chip",
                        onlineTestTag = "create_mode_online_chip",
                        onSelectOnline = { online ->
                            isOnlineMode = online
                            onlineValidationError = null
                        }
                    )
                }

                item(key = "selected_game_banner") {
                    val gameTitle = DefaultGameRegistry.create()
                        .findById(uiState.selectedGameId)
                        ?.metadata
                        ?.titleFa
                        ?: uiState.selectedGameId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_room_selected_game_banner"),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "بازی اولیه اتاق: $gameTitle",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "قابل تغییر در لابی",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "player_name") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "نام نمایشی شما در اتاق",
                                style = MaterialTheme.typography.titleMedium
                            )
                            var nameFieldValue by remember {
                                mutableStateOf(
                                    TextFieldValue(
                                        text = uiState.displayNameInput,
                                        selection = TextRange(uiState.displayNameInput.length)
                                    )
                                )
                            }
                            LaunchedEffect(uiState.displayNameInput) {
                                if (uiState.displayNameInput != nameFieldValue.text) {
                                    nameFieldValue = TextFieldValue(
                                        text = uiState.displayNameInput,
                                        selection = TextRange(uiState.displayNameInput.length)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = nameFieldValue,
                                onValueChange = { next ->
                                    val clippedText = next.text.take(28)
                                    nameFieldValue = if (clippedText == next.text) {
                                        next
                                    } else {
                                        next.copy(
                                            text = clippedText,
                                            selection = TextRange(
                                                next.selection.start.coerceAtMost(clippedText.length),
                                                next.selection.end.coerceAtMost(clippedText.length)
                                            )
                                        )
                                    }
                                    onDisplayNameChange(clippedText)
                                },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                label = { Text("نام بازیکن (مثلاً سارا یا علی)") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Filled.Person, contentDescription = null)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_display_name_input")
                            )
                        }
                    }
                }

                item(key = "avatar_picker") {
                    PlayerAvatarPickerCard(
                        selectedAvatarId = uiState.selectedAvatarId,
                        selectedFrameId = uiState.selectedFrameId,
                        displayName = uiState.displayNameInput,
                        onSelectAvatar = onAvatarSelected,
                        onSelectFrame = onFrameSelected
                    )
                }

                item(key = "governance_mode") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "نحوه اداره اتاق",
                                style = MaterialTheme.typography.titleMedium
                            )
                            GovernanceModeOptionCard(
                                title = "حالت الف: بدون میزبان انسانی (قفل آمادگی همگانی)",
                                subtitle = "همه بازیکنان برابرند؛ هر تغییر تنظیمات وضعیت آمادگی را بازنشانی می‌کند و بازی پس از آماده شدن همه آغاز می‌شود.",
                                selected = uiState.selectedGovernanceMode == RoomGovernanceMode.HOSTLESS_READY_LOCK,
                                testTag = "mode_hostless_card",
                                onClick = { onGovernanceModeSelected(RoomGovernanceMode.HOSTLESS_READY_LOCK) }
                            )
                            GovernanceModeOptionCard(
                                title = "حالت ب: با میزبان بازیکنی",
                                subtitle = "سازنده اتاق میزبان انسانی است (تنظیم بازی، مدیریت اتاق و امتیازدهی) و در صورت خروج، میزبانی به بازیکن بعدی منتقل می‌شود.",
                                selected = uiState.selectedGovernanceMode == RoomGovernanceMode.PLAYER_HOST,
                                testTag = "mode_player_host_card",
                                onClick = { onGovernanceModeSelected(RoomGovernanceMode.PLAYER_HOST) }
                            )
                        }
                    }
                }

                item(key = "max_players") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "حداکثر ظرفیت بازیکنان",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "از ۲ تا ۱۲ نفر",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { onMaxPlayersChange(uiState.selectedMaxPlayers - 1) },
                                    enabled = uiState.selectedMaxPlayers > RoomGovernanceConstants.MIN_ROOM_PLAYERS,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("max_players_minus")
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "کاهش ظرفیت")
                                }
                                Text(
                                    text = "${PersianDigits.format(uiState.selectedMaxPlayers)} نفر",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.testTag("max_players_value")
                                )
                                FilledTonalIconButton(
                                    onClick = { onMaxPlayersChange(uiState.selectedMaxPlayers + 1) },
                                    enabled = uiState.selectedMaxPlayers < RoomGovernanceConstants.MAX_ROOM_PLAYERS,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("max_players_plus")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "افزایش ظرفیت")
                                }
                            }
                        }
                    }
                }

                if (isOnlineMode) {
                    item(key = "online_relay_settings") {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "تنظیمات اتاق آنلاین (کد ۶رقمی)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                OutlinedTextField(
                                    value = relayEndpointInput,
                                    onValueChange = { next ->
                                        relayEndpointEdited = true
                                        relayEndpointInput = next.take(256)
                                        onlineValidationError = null
                                        onRelayEndpointChange(relayEndpointInput)
                                    },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                    label = { Text("آدرس سرور رله") },
                                    placeholder = { Text("tls://relay.example.com:7443 یا tcp://192.168.1.10:7443") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("online_relay_endpoint_input")
                                )
                                OnlineHpkeSecurityPill()
                                val validationMsg = onlineValidationError
                                if (!validationMsg.isNullOrBlank()) {
                                    ErrorMessageCard(
                                        message = validationMsg,
                                        testTag = "create_online_validation_error",
                                        onDismiss = { onlineValidationError = null }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item(key = "transport_mode") {
                        TransportModeSelectorCard(
                            selectedMode = uiState.selectedTransportMode,
                            selectionResult = uiState.transportSelection,
                            onSelectMode = onTransportModeSelected
                        )
                    }

                    item(key = "network_status") {
                        LocalNetworkStatusBanner(
                            networkStatus = uiState.localNetworkStatus,
                            onRefresh = onRefreshNetwork
                        )
                    }

                    if (uiState.missingPermissions.isNotEmpty()) {
                        item(key = "permissions") {
                            RuntimePermissionsBanner(
                                selectedMode = uiState.selectedTransportMode,
                                missingPermissions = uiState.missingPermissions,
                                permissionDeniedOnce = uiState.permissionDeniedOnce,
                                onPermissionsResult = onPermissionsResult,
                                onFallbackModeSelected = onTransportModeSelected
                            )
                        }
                    }
                }

                val err = uiState.effectiveErrorFa
                if (!err.isNullOrBlank()) {
                    item(key = "error") {
                        ErrorMessageCard(message = err, testTag = "create_room_error")
                    }
                }

                item(key = "submit") {
                    if (isOnlineMode) {
                        Button(
                            onClick = {
                                val trimmed = relayEndpointInput.trim()
                                val parsed = RelayEndpointConfig.parse(trimmed)
                                if (parsed.isFailure) {
                                    onlineValidationError = parsed.exceptionOrNull()?.message
                                        ?: "آدرس سرور رله نامعتبر است."
                                } else {
                                    onlineValidationError = null
                                    onRelayEndpointChange(trimmed)
                                    onCreateOnlineRoomClick?.invoke(trimmed)
                                }
                            },
                            enabled = !uiState.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("create_online_submit_button")
                        ) {
                            if (uiState.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Text(
                                text = "ساخت اتاق آنلاین",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    } else {
                        Button(
                            onClick = onCreateRoomClick,
                            enabled = !uiState.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("confirm_create_room_button")
                        ) {
                            if (uiState.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Text(
                                text = "ساخت و شروع اتاق آفلاین",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun GovernanceModeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (selected) Icons.Filled.VerifiedUser else Icons.Filled.Groups,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinRoomScreen(
    uiState: SessionScreenUiState,
    onDisplayNameChange: (String) -> Unit,
    onTransportModeSelected: (TransportMode) -> Unit,
    onPermissionsResult: (Map<String, Boolean>) -> Unit,
    onRefreshNetwork: () -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onJoinDiscoveredRoom: (DiscoveredRoom) -> Unit,
    onManualInputChange: (String) -> Unit,
    onJoinManualClick: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onAvatarSelected: (String) -> Unit = {},
    onFrameSelected: (String) -> Unit = {},
    onJoinOnlineRoomClick: ((roomCodeRaw: String, relayEndpointRaw: String) -> Unit)? = null,
    onRelayEndpointChange: (String) -> Unit = {}
) {
    BackHandler(onBack = onNavigateBack)

    var isOnlineMode by remember { mutableStateOf(false) }
    var onlineRoomCodeInput by remember { mutableStateOf("") }
    var relayEndpointInput by remember { mutableStateOf(uiState.onlineRelayEndpoint) }
    var relayEndpointEdited by remember { mutableStateOf(false) }
    var onlineValidationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.onlineRelayEndpoint) {
        if (!relayEndpointEdited && uiState.onlineRelayEndpoint.isNotBlank()) {
            relayEndpointInput = uiState.onlineRelayEndpoint
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopDiscovery()
        }
    }

    val discoveredRooms = uiState.liveSnapshot?.discoveredRooms.orEmpty()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("join_room_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = if (isOnlineMode) "پیوستن به اتاق آنلاین" else "پیوستن به اتاق آفلاین",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.testTag("join_room_title")
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("join_room_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت"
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
                    .testTag("join_room_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "connection_mode_selector") {
                    ConnectionModeSelectorCard(
                        isOnlineMode = isOnlineMode,
                        lanTestTag = "join_mode_lan_chip",
                        onlineTestTag = "join_mode_online_chip",
                        onSelectOnline = { online ->
                            isOnlineMode = online
                            onlineValidationError = null
                            if (online && uiState.isDiscovering) {
                                onStopDiscovery()
                            }
                        }
                    )
                }

                item(key = "player_name") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "نام نمایشی شما",
                                style = MaterialTheme.typography.titleMedium
                            )
                            var joinNameFieldValue by remember {
                                mutableStateOf(
                                    TextFieldValue(
                                        text = uiState.displayNameInput,
                                        selection = TextRange(uiState.displayNameInput.length)
                                    )
                                )
                            }
                            LaunchedEffect(uiState.displayNameInput) {
                                if (uiState.displayNameInput != joinNameFieldValue.text) {
                                    joinNameFieldValue = TextFieldValue(
                                        text = uiState.displayNameInput,
                                        selection = TextRange(uiState.displayNameInput.length)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = joinNameFieldValue,
                                onValueChange = { next ->
                                    val clippedText = next.text.take(28)
                                    joinNameFieldValue = if (clippedText == next.text) {
                                        next
                                    } else {
                                        next.copy(
                                            text = clippedText,
                                            selection = TextRange(
                                                next.selection.start.coerceAtMost(clippedText.length),
                                                next.selection.end.coerceAtMost(clippedText.length)
                                            )
                                        )
                                    }
                                    onDisplayNameChange(clippedText)
                                },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                                label = { Text("نام بازیکن") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Filled.Person, contentDescription = null)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("join_display_name_input")
                            )
                        }
                    }
                }

                if (isOnlineMode) {
                    item(key = "online_join_card") {
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("online_join_card"),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "ورود با کد ۶رقمی اتاق آنلاین",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                OutlinedTextField(
                                    value = onlineRoomCodeInput,
                                    onValueChange = { next ->
                                        onlineRoomCodeInput = next.take(16)
                                        onlineValidationError = null
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                    label = { Text("کد ۶رقمی اتاق (مثلاً 482-915)") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("online_room_code_input")
                                )
                                val normalizedPreview = remember(onlineRoomCodeInput) {
                                    RelayProtocolCodec.normalizeRoomCode(onlineRoomCodeInput)
                                }
                                if (normalizedPreview != null) {
                                    Text(
                                        text = "کد معتبر شناسایی شد: ${RelayProtocolCodec.formatRoomCode(normalizedPreview)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("online_room_code_hint")
                                    )
                                }
                                OutlinedTextField(
                                    value = relayEndpointInput,
                                    onValueChange = { next ->
                                        relayEndpointEdited = true
                                        relayEndpointInput = next.take(256)
                                        onlineValidationError = null
                                        onRelayEndpointChange(relayEndpointInput)
                                    },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                    label = { Text("آدرس سرور رله") },
                                    placeholder = { Text("tls://relay.example.com:7443 یا tcp://192.168.1.10:7443") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("online_relay_endpoint_input")
                                )
                                OnlineHpkeSecurityPill()
                                val validationMsg = onlineValidationError
                                if (!validationMsg.isNullOrBlank()) {
                                    ErrorMessageCard(
                                        message = validationMsg,
                                        testTag = "join_online_validation_error",
                                        onDismiss = { onlineValidationError = null }
                                    )
                                }
                                Button(
                                    onClick = {
                                        val normalizedCode = RelayProtocolCodec.normalizeRoomCode(onlineRoomCodeInput)
                                        if (normalizedCode == null) {
                                            onlineValidationError = "کد اتاق آنلاین باید دقیقاً ۶ رقم عددی باشد."
                                            return@Button
                                        }
                                        val trimmedEndpoint = relayEndpointInput.trim()
                                        val parsedEndpoint = RelayEndpointConfig.parse(trimmedEndpoint)
                                        if (parsedEndpoint.isFailure) {
                                            onlineValidationError = parsedEndpoint.exceptionOrNull()?.message
                                                ?: "آدرس سرور رله نامعتبر است."
                                            return@Button
                                        }
                                        onlineValidationError = null
                                        onRelayEndpointChange(trimmedEndpoint)
                                        onJoinOnlineRoomClick?.invoke(normalizedCode, trimmedEndpoint)
                                    },
                                    enabled = !uiState.isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("join_online_submit_button")
                                ) {
                                    if (uiState.isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Login,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(text = "ورود به اتاق آنلاین")
                                }
                            }
                        }
                    }
                } else {
                    item(key = "transport_mode") {
                        TransportModeSelectorCard(
                            selectedMode = uiState.selectedTransportMode,
                            selectionResult = uiState.transportSelection,
                            onSelectMode = onTransportModeSelected
                        )
                    }

                    item(key = "network_status") {
                        LocalNetworkStatusBanner(
                            networkStatus = uiState.localNetworkStatus,
                            onRefresh = onRefreshNetwork
                        )
                    }

                    if (uiState.missingPermissions.isNotEmpty()) {
                        item(key = "permissions") {
                            RuntimePermissionsBanner(
                                selectedMode = uiState.selectedTransportMode,
                                missingPermissions = uiState.missingPermissions,
                                permissionDeniedOnce = uiState.permissionDeniedOnce,
                                onPermissionsResult = onPermissionsResult,
                                onFallbackModeSelected = onTransportModeSelected
                            )
                        }
                    }

                    // بخش کشف خودکار اتاق‌های نزدیک
                    item(key = "discovered_header") {
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("discovered_rooms_section"),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        Icon(
                                            imageVector = Icons.Filled.Radar,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = "اتاق‌های نزدیک (کشف خودکار)",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            if (uiState.isDiscovering) onStopDiscovery() else onStartDiscovery()
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("toggle_discovery_button")
                                    ) {
                                        Text(text = if (uiState.isDiscovering) "توقف جستجو" else "جستجو")
                                    }
                                }

                                if (discoveredRooms.isEmpty()) {
                                    Text(
                                        text = if (uiState.isDiscovering) {
                                            "در حال جستجوی اتاق‌های نزدیک روی وای‌فای/هات‌اسپات... اگر هات‌اسپات پخش محلی را مسدود کرده، کد پیوستن را در پایین وارد کنید."
                                        } else {
                                            "برای یافتن خودکار اتاق‌های روی شبکه محلی، دکمه «جستجو» را بزنید یا از ورود دستی کد پیوستن استفاده کنید."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(
                        items = discoveredRooms,
                        key = { it.roomId.value }
                    ) { room ->
                        DiscoveredRoomCard(
                            room = room,
                            enabled = !uiState.isBusy,
                            onJoinClick = { onJoinDiscoveredRoom(room) }
                        )
                    }

                    // بخش ورود دستی با CompactJoinCode یا IP:Port
                    item(key = "manual_join") {
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_join_card"),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCode2,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "پیوستن دستی با کد اتاق یا نشانی IP:Port",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = "مناسب برای هات‌اسپات موبایل: کد فشرده (JB1-...)، نشانی مستقیم (jambazi://join?...) یا IP:Port را از QR اسکن یا اینجا وارد کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = uiState.manualJoinInput,
                                    onValueChange = onManualInputChange,
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                    label = { Text("کد JB1-...، نشانی jambazi://join یا 192.168.43.1:45123") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("manual_join_input")
                                )
                                val parsedInvite = remember(uiState.manualJoinInput) {
                                    RoomInviteQrPayload.parse(uiState.manualJoinInput)
                                }
                                if (parsedInvite != null) {
                                    val parsedHint = when (parsedInvite) {
                                        is RoomInviteQrPayload.CompactCode ->
                                            "کد پیوستن معتبر شناسایی شد."
                                        is RoomInviteQrPayload.DirectEndpoint ->
                                            if (!parsedInvite.roomId.isNullOrBlank()) {
                                                "نشانی مستقیم اتاق شناسایی شد: ${parsedInvite.hostPortLabel}"
                                            } else {
                                                "نشانی مستقیم شبکه محلی شناسایی شد: ${parsedInvite.hostPortLabel}"
                                            }
                                    }
                                    Text(
                                        text = parsedHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("manual_join_parsed_hint")
                                    )
                                }
                                Button(
                                    onClick = onJoinManualClick,
                                    enabled = !uiState.isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("manual_join_button")
                                ) {
                                    if (uiState.isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Login,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(text = "اتصال مستقیم به اتاق")
                                }
                            }
                        }
                    }
                }

                val err = uiState.effectiveErrorFa
                if (!err.isNullOrBlank()) {
                    item(key = "error") {
                        ErrorMessageCard(message = err, testTag = "join_error_banner")
                    }
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ConnectionModeSelectorCard(
    isOnlineMode: Boolean,
    lanTestTag: String,
    onlineTestTag: String,
    onSelectOnline: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ConnectionModeOptionChip(
            label = "شبکه محلی (وای‌فای)",
            icon = Icons.Filled.Wifi,
            selected = !isOnlineMode,
            testTag = lanTestTag,
            onClick = { onSelectOnline(false) },
            modifier = Modifier.weight(1f)
        )
        ConnectionModeOptionChip(
            label = "اتاق آنلاین (کد ۶رقمی)",
            icon = Icons.Filled.Public,
            selected = isOnlineMode,
            testTag = onlineTestTag,
            onClick = { onSelectOnline(true) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ConnectionModeOptionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 52.dp)
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun OnlineHpkeSecurityPill() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("online_hpke_security_pill"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "رمزنگاری سرتاسری HPKE — سرور محتوای بازی را نمی‌بیند",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun DiscoveredRoomCard(
    room: DiscoveredRoom,
    enabled: Boolean,
    onJoinClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("discovered_room_card_${room.roomId.value}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Group,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(28.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = room.roomDisplayName,
                    style = MaterialTheme.typography.titleMedium
                )
                val endpointLabel = when (val ep = room.endpointAddress) {
                    is PeerEndpointAddress.TcpAddress -> "${ep.host}:${ep.port}"
                    is PeerEndpointAddress.BluetoothAddress -> ep.deviceName.ifBlank { ep.macAddress }
                    is PeerEndpointAddress.WifiDirectAddress -> "${ep.groupOwnerHost}:${ep.port}"
                    is PeerEndpointAddress.RelayRoomAddress -> ep.displayLabel()
                }
                Text(
                    text = "${room.roomId.value} • $endpointLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onJoinClick,
                enabled = enabled,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("join_discovered_${room.roomId.value}")
            ) {
                Text("پیوستن")
            }
        }
    }
}

val LocalSessionErrorDismissAction = compositionLocalOf<(() -> Unit)?> { null }

@Composable
fun ErrorMessageCard(
    message: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null
) {
    val effectiveDismiss = onDismiss ?: LocalSessionErrorDismissAction.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = if (effectiveDismiss != null) 4.dp else 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
            if (effectiveDismiss != null) {
                IconButton(
                    onClick = effectiveDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("${testTag}_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "بستن پیام",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
