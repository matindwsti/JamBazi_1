package com.example.session

import com.example.core.gameapi.GameRegistry
import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.game.codenames.CodenamesBinaryCodec
import com.example.game.codenames.CodenamesCommand
import com.example.game.codenames.CodenamesMatchState
import com.example.game.codenames.CodenamesPhase
import com.example.game.codenames.CodenamesTeamRole
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.core.LocalPrivateDraftController
import com.example.game.core.RoomAndGameStateMachine
import com.example.game.core.RoomGameCoordinator
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesBinaryCodec
import com.example.game.dotsandboxes.DotsAndBoxesBotAi
import com.example.game.dotsandboxes.DotsAndBoxesCommand
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.esmfamil.EsmFamilBinaryCodec
import com.example.game.esmfamil.EsmFamilCommand
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.game.spy.SpyBinaryCodec
import com.example.game.spy.SpyCommand
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyRoundPhase
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.chaharbarg.ChaharBargBinaryCodec
import com.example.game.chaharbarg.ChaharBargCommand
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.haftkhabis.HaftKhabisBinaryCodec
import com.example.game.haftkhabis.HaftKhabisCommand
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.hokm.HokmBinaryCodec
import com.example.game.hokm.HokmCommand
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmConstants
import com.example.game.hokm.HokmMatchState
import com.example.game.hokm.HokmPhase
import com.example.game.khafashi.KhafashiBinaryCodec
import com.example.game.khafashi.KhafashiCommand
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.khafashi.KhafashiMistakeReason
import com.example.game.khafashi.KhafashiPhase
import com.example.game.mensch.MenschBinaryCodec
import com.example.game.mensch.MenschBotAi
import com.example.game.mensch.MenschCommand
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschMatchState
import com.example.game.mensch.MenschPhase
import com.example.game.uno.UnoBinaryCodec
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCommand
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoPhase
import com.example.game.yogi.YogiBinaryCodec
import com.example.game.yogi.YogiCommand
import com.example.game.yogi.YogiMatchState
import com.example.game.yogi.YogiPhase
import com.example.governance.LobbySettings
import com.example.governance.PlayerId
import com.example.governance.ReadyLockState
import com.example.governance.RoomGovernanceCodec
import com.example.governance.RoomGovernanceCommand
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.raft.core.IdempotentActionExecutor
import com.example.raft.core.MembershipChangeResult
import com.example.raft.core.ProposalResult
import com.example.raft.core.RaftClock
import com.example.raft.core.RaftNode
import com.example.raft.core.RaftTimingConfig
import com.example.raft.core.SeededRaftRandom
import com.example.raft.model.ActionId
import com.example.raft.model.RaftClusterConfig
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.raft.storage.InMemoryRaftStorage
import com.example.raft.storage.RaftStorage
import com.example.raft.transport.RaftTransport
import com.example.security.CryptoSecureRandom
import com.example.security.DeviceIdentityHandle
import com.example.security.HpkeKeyBindingAuth
import com.example.security.HpkePublicKey
import com.example.security.InMemoryPeerTrustStore
import com.example.security.PeerId
import com.example.security.PeerTrustStore
import com.example.security.PeerVerificationStatus
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import com.example.session.games.SessionBotCoordinator
import com.example.session.games.lifecycle.CardGameBotPacing
import com.example.session.games.lifecycle.ChaharBargLifecycleDriver
import com.example.session.games.lifecycle.DotsAndBoxesLifecycleDriver
import com.example.session.games.lifecycle.CodenamesLifecycleDriver
import com.example.session.games.lifecycle.HaftKhabisLifecycleDriver
import com.example.session.games.lifecycle.HokmLifecycleDriver
import com.example.session.games.lifecycle.MenschLifecycleDriver
import com.example.session.games.lifecycle.SpyLifecycleDriver
import com.example.session.games.lifecycle.UnoLifecycleDriver
import com.example.session.snapshot.SessionSnapshotBuilder
import com.example.session.snapshot.SessionSnapshotInput
import com.example.session.social.SessionSocialManager
import com.example.transport.CompactJoinCode
import com.example.transport.DiscoveredRoom
import com.example.transport.ListeningEndpoint
import com.example.transport.LocalPeerTransport
import com.example.transport.PeerEndpointAddress
import com.example.transport.ReconnectBackoffPolicy
import com.example.transport.RoomAdvertisement
import com.example.transport.TransportConnectionId
import com.example.transport.TransportEvent
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * کنترلر زنده و تک‌نخی نشست آفلاین «جمع‌بازی» (Phase 7A Runtime Actor).
 *
 * تمام دستکاری‌های `RaftNode`، `RoomAndGameStateMachine`، `SessionSecurityManager` و
 * `LocalPrivateDraftController` به‌طور اکید روی یک نخ اختصاصی (Single-Threaded Actor Dispatcher)
 * سریال‌سازی می‌شوند تا هرگونه رقابت داده (Data Race) با نخ‌های خواندن/نوشتن سوکت کاملاً ناممکن باشد.
 */
internal object ChaharBargBotPacing {
    fun delayAfterMoveMs(
        speed: GameAnimationSpeed,
        isWaveOpening: Boolean,
        previousMoveWasCapture: Boolean
    ): Long = CardGameBotPacing.delayAfterMoveMs(
        speed = speed,
        isWaveOpening = isWaveOpening,
        previousMoveWasCapture = previousMoveWasCapture
    )
}

class LiveSessionRuntimeController(
    private val transport: LocalPeerTransport,
    private val gameRegistry: GameRegistry,
    private val localIdentityHandle: DeviceIdentityHandle,
    private val storageFactory: (RoomId) -> RaftStorage = { InMemoryRaftStorage() },
    val trustStore: PeerTrustStore = InMemoryPeerTrustStore(),
    private val clock: RaftClock = MonotonicSessionClock(),
    private val securityRandom: SecurityRandom = CryptoSecureRandom(),
    private val timingConfig: RaftTimingConfig = RaftTimingConfig(
        heartbeatIntervalMs = 55L,
        minElectionTimeoutMs = 180L,
        maxElectionTimeoutMs = 340L,
        leadershipTransferTimeoutMs = 1_200L
    ),
    private val tickIntervalMs: Long = 25L,
    private val reconnectPolicy: ReconnectBackoffPolicy = ReconnectBackoffPolicy(
        initialDelayMs = 120L,
        maxDelayMs = 2_000L,
        maxAttempts = 8
    ),
    private val localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair =
        PrivatePayloadSealer.generateRecipientKeyPair()
) {
    val localPeerId: PeerId = localIdentityHandle.publicIdentity.peerId
    val localNodeId: RaftNodeId = localPeerId.toRaftNodeId()
    val localPlayerId: PlayerId = PlayerId(localPeerId.value)
    private val localHpkePublicKey: HpkePublicKey = localHpkeKeyPair.exportPublicKey()
    private val hpkeSealerHook = HpkeHiddenStateSealerHook()

    private val actorExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "JamBazi-SessionActor-${localPeerId.value.take(20)}").apply {
            isDaemon = true
        }
    }
    private val actorDispatcher = actorExecutor.asCoroutineDispatcher()
    private val actorScope = CoroutineScope(SupervisorJob() + actorDispatcher)

    private val securityManager = SessionSecurityManager(
        localIdentityHandle = localIdentityHandle,
        trustStore = trustStore,
        clock = clock,
        securityRandom = securityRandom
    )

    private val localDraftController = LocalPrivateDraftController(localPlayerId)
    private val actionSeq = AtomicLong(0L)

    private var phase: LiveSessionPhase = LiveSessionPhase.IDLE
    private var activeRoomId: RoomId? = null
    private var localDisplayName: String = ""
    private var localAvatarToken: String = ""
    private var listeningEndpoint: ListeningEndpoint? = null
    private var compactJoinCode: String? = null
    private var lastErrorFa: String? = null
    private var lastErrorIsTransientSecurity: Boolean = false
    private var lastErrorSetAtMs: Long = 0L
    private var lastSecurityAlert: SecurityAlertInfo? = null
    private var successfulReconnections: Long = 0L

    private var raftNode: RaftNode? = null
    private var stateMachine: RoomAndGameStateMachine? = null
    private var coordinator: RoomGameCoordinator? = null

    private data class PendingCreateRoom(
        val actionId: ActionId,
        val roomId: RoomId,
        val mode: RoomGovernanceMode,
        val displayName: String,
        val settings: LobbySettings
    )

    private data class PendingJoinerAdmission(
        val joinActionId: ActionId,
        val playerId: PlayerId,
        val peerId: PeerId,
        val displayName: String,
        var addNonVoterProposed: Boolean = false,
        var promoteProposed: Boolean = false,
        var joinRoomProposed: Boolean = false
    )

    private data class PendingOutboundForward(
        val actionId: ActionId,
        val envelope: VersionedPayloadEnvelope,
        var lastSentAtMs: Long = 0L
    )

    private var pendingCreateRoom: PendingCreateRoom? = null
    private data class PendingSoloSetup(
        val targetBotCount: Int,
        var autoStarted: Boolean = false
    )
    private var pendingSoloSetup: PendingSoloSetup? = null
    private val botCoordinator = SessionBotCoordinator()
    private val dotsAndBoxesDriver = DotsAndBoxesLifecycleDriver(botCoordinator)
    private val menschDriver = MenschLifecycleDriver(botCoordinator)
    private val unoDriver = UnoLifecycleDriver(botCoordinator)
    private val haftKhabisDriver = HaftKhabisLifecycleDriver(botCoordinator)
    private val chaharBargDriver = ChaharBargLifecycleDriver(botCoordinator)
    private val hokmDriver = HokmLifecycleDriver(botCoordinator)
    private val spyDriver = SpyLifecycleDriver()
    private val codenamesDriver = CodenamesLifecycleDriver()
    private val lastBotGovProposedMs = HashMap<String, Long>()
    private var joiningAsGuest: Boolean = false
    private var joinRequestActionId: ActionId? = null
    private var joinTargetHostPeerId: PeerId? = null
    private var joinTargetAddress: PeerEndpointAddress? = null
    private var lastJoinRequestSentAtMs: Long = 0L
    private var lastDirectoryGossipAtMs: Long = 0L

    private val discoveredRoomsMap = LinkedHashMap<RoomId, DiscoveredRoom>()
    private val knownPeerEndpoints = LinkedHashMap<PeerId, PeerEndpointAddress.TcpAddress>()
    private val peerNames = LinkedHashMap<PeerId, String>()
    private val peerAvatarTokens = LinkedHashMap<PlayerId, String>()
    private val socialManager = SessionSocialManager()
    private val seenSocialEventIds = LinkedHashSet<String>()
    private val socialSeq = AtomicLong(0L)
    private var lastOutboundReactionMs: Long = Long.MIN_VALUE
    private var lastOutboundChatMs: Long = Long.MIN_VALUE
    private var lastOutboundEmoteMs: Long = Long.MIN_VALUE
    private val lastInboundReactionMsByPeer = HashMap<PeerId, Long>()
    private val lastInboundChatMsByPeer = HashMap<PeerId, Long>()
    private val lastInboundEmoteMsByPeer = HashMap<PeerId, Long>()
    private val pendingAdmissions = LinkedHashMap<PeerId, PendingJoinerAdmission>()
    private val pendingForwards = LinkedHashMap<ActionId, PendingOutboundForward>()
    private val reconnectJobs = LinkedHashMap<PeerId, Job>()
    private val reconnectAttempts = LinkedHashMap<PeerId, Int>()
    private val connectingPeerIds = HashSet<PeerId>()
    private val flushedRounds = HashSet<Int>()
    private var lastObservedRoundIndex: Int = 0
    private val verifiedHpkePublicKeys = LinkedHashMap<PlayerId, HpkePublicKey>().apply {
        put(localPlayerId, localHpkePublicKey)
    }
    private val helloReceivedFromPeers = HashSet<PeerId>()
    private val anchoredTimerStartClockMs = LinkedHashMap<String, Long>()
    private var extraSecurityRejectionsCount: Long = 0L

    private var eventCollectorJob: Job? = null
    private var tickLoopJob: Job? = null
    private val isShutDown = AtomicBoolean(false)

    private val _uiState = MutableStateFlow(buildUiSnapshot())
    val uiState: StateFlow<LiveSessionUiSnapshot> = _uiState.asStateFlow()

    /**
     * انتقال ایمن پیام‌های خروجی `RaftNode` به کانال رمزنگاری‌شده `JBS1` هر همتا.
     * صرفاً روی نخ تک‌رشته‌ای اکتور فراخوانی می‌شود.
     */
    private val encryptedRaftTransport = object : RaftTransport {
        override fun send(from: RaftNodeId, to: RaftNodeId, message: RaftMessage) {
            val targetPeerId = PeerId(to.value)
            val sealed = securityManager.sealForPeer(
                peerId = targetPeerId,
                message = EncryptedSessionMessage.RaftRpc(message)
            ) ?: return
            val (connId, wireBytes) = sealed
            actorScope.launch {
                transport.sendFrame(connId, wireBytes)
            }
        }
    }

    init {
        eventCollectorJob = actorScope.launch {
            transport.events.collect { event ->
                handleTransportEventOnActor(event)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Public Phase 7B-ready Intents (all serialized onto actorDispatcher)
    // -------------------------------------------------------------------------

    suspend fun createRoom(
        roomId: RoomId,
        displayName: String,
        mode: RoomGovernanceMode,
        settings: LobbySettings,
        avatarToken: String = ""
    ): Result<ListeningEndpoint> = onActor {
        check(!isShutDown.get()) { "LiveSessionRuntimeController is shut down" }
        phase = LiveSessionPhase.STARTING_ROOM
        activeRoomId = roomId
        localDisplayName = displayName.trim().ifEmpty { "بازیکن" }
        localAvatarToken = avatarToken.trim()
        if (localAvatarToken.isNotEmpty()) {
            peerAvatarTokens[localPlayerId] = localAvatarToken
        }
        joiningAsGuest = false
        securityManager.setActiveRoom(roomId)

        val ad = RoomAdvertisement(
            roomId = roomId,
            roomDisplayName = "اتاق $localDisplayName",
            port = 0
        )
        val endpoint = transport.startServer(ad).getOrElse { err ->
            phase = LiveSessionPhase.IDLE
            lastErrorFa = "خطا در راه‌اندازی سرور محلی: ${err.message}"
            publishSnapshot()
            return@onActor Result.failure(err)
        }
        listeningEndpoint = endpoint
        compactJoinCode = CompactJoinCode.encode(endpoint.advertisedHost, endpoint.port, roomId).getOrNull()

        initializeRaftAndStateMachine(
            roomId = roomId,
            initialClusterConfig = RaftClusterConfig.fixedVoters(listOf(localNodeId))
        )
        pendingCreateRoom = PendingCreateRoom(
            actionId = nextActionId("create-room"),
            roomId = roomId,
            mode = mode,
            displayName = localDisplayName,
            settings = settings
        )
        phase = LiveSessionPhase.ACTIVE
        startTickLoopIfNeeded()
        publishSnapshot()
        Result.success(endpoint)
    }

    fun setBotThinkSpeed(speed: GameAnimationSpeed) {
        botCoordinator.setAnimationSpeed(speed)
    }

    suspend fun replaySoloChaharBargMatch(): Result<ActionId> = replaySoloMatch()

    suspend fun replaySoloMatch(): Result<ActionId> = onActor {
        val room = stateMachine?.roomState
            ?: return@onActor Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val botCount = room.activeParticipants.count { BotPlayerCatalog.isBotPlayerId(it.playerId) }
            .coerceAtLeast(1)
        pendingSoloSetup = PendingSoloSetup(targetBotCount = botCount, autoStarted = false)
        chaharBargDriver.reset()
        haftKhabisDriver.reset()
        unoDriver.reset()
        dotsAndBoxesDriver.reset()
        hokmDriver.reset()
        menschDriver.reset()
        socialManager.clearEmotes()
        botCoordinator.clearForRematch()
        val resolvedGameId = stateMachine?.activeGameId
            ?: room.settings?.selectedGameId
            ?: ChaharBargConstants.GAME_ID
        val actionId = nextActionId("replay-solo")
        enqueueCommandOnActor(
            actionId,
            RoomGovernanceCodec.encodeToEnvelope(RoomGovernanceCommand.CompleteMatch(gameId = resolvedGameId))
        )
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun createSoloChaharBargRoom(
        roomId: RoomId,
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 1,
        config: ChaharBargConfig = ChaharBargConfig()
    ): Result<ListeningEndpoint> = createSoloGameRoom(
        roomId = roomId,
        gameId = ChaharBargConstants.GAME_ID,
        customOptions = config.toRawConfigMap(),
        displayName = displayName,
        avatarToken = avatarToken,
        botCount = botCount,
        maxBotsAllowed = ChaharBargConstants.MAX_PLAYERS - 1
    )

    suspend fun createSoloHaftKhabisRoom(
        roomId: RoomId,
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 3,
        config: HaftKhabisConfig = HaftKhabisConfig()
    ): Result<ListeningEndpoint> = createSoloGameRoom(
        roomId = roomId,
        gameId = HaftKhabisConstants.GAME_ID,
        customOptions = config.toRawConfigMap(),
        displayName = displayName,
        avatarToken = avatarToken,
        botCount = botCount,
        maxBotsAllowed = minOf(BotPlayerCatalog.catalog.size, HaftKhabisConstants.MAX_PLAYERS - 1)
    )

    suspend fun createSoloUnoRoom(
        roomId: RoomId,
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 3,
        config: UnoConfig = UnoConfig()
    ): Result<ListeningEndpoint> = createSoloGameRoom(
        roomId = roomId,
        gameId = UnoConstants.GAME_ID,
        customOptions = config.toRawConfigMap(),
        displayName = displayName,
        avatarToken = avatarToken,
        botCount = botCount,
        maxBotsAllowed = minOf(BotPlayerCatalog.catalog.size, UnoConstants.MAX_PLAYERS - 1)
    )

    suspend fun createSoloDotsAndBoxesRoom(
        roomId: RoomId,
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 1,
        config: DotsAndBoxesConfig = DotsAndBoxesConfig()
    ): Result<ListeningEndpoint> = createSoloGameRoom(
        roomId = roomId,
        gameId = DotsAndBoxesConstants.GAME_ID,
        customOptions = config.toRawConfigMap(),
        displayName = displayName,
        avatarToken = avatarToken,
        botCount = botCount,
        maxBotsAllowed = minOf(BotPlayerCatalog.catalog.size, DotsAndBoxesConstants.MAX_PLAYERS - 1)
    )

    suspend fun createSoloHokmRoom(
        roomId: RoomId,
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 3,
        config: HokmConfig = HokmConfig()
    ): Result<ListeningEndpoint> = createSoloGameRoom(
        roomId = roomId,
        gameId = HokmConstants.GAME_ID,
        customOptions = config.toRawConfigMap(),
        displayName = displayName,
        avatarToken = avatarToken,
        botCount = botCount,
        maxBotsAllowed = minOf(BotPlayerCatalog.catalog.size, HokmConstants.MAX_PLAYERS - 1)
    )

    suspend fun createSoloMenschRoom(
        roomId: RoomId,
        displayName: String,
        avatarToken: String = "",
        botCount: Int = 3,
        config: MenschConfig = MenschConfig()
    ): Result<ListeningEndpoint> = createSoloGameRoom(
        roomId = roomId,
        gameId = MenschConstants.GAME_ID,
        customOptions = config.toRawConfigMap(),
        displayName = displayName,
        avatarToken = avatarToken,
        botCount = botCount,
        maxBotsAllowed = minOf(BotPlayerCatalog.catalog.size, MenschConstants.MAX_PLAYERS - 1)
    )

    private suspend fun createSoloGameRoom(
        roomId: RoomId,
        gameId: String,
        customOptions: Map<String, String>,
        displayName: String,
        avatarToken: String,
        botCount: Int,
        maxBotsAllowed: Int
    ): Result<ListeningEndpoint> {
        val clampedBots = botCount.coerceIn(1, maxBotsAllowed.coerceAtLeast(1))
        val totalSeats = 1 + clampedBots
        val resolvedName = displayName.trim().ifEmpty { "شما" }
        onActor {
            pendingSoloSetup = PendingSoloSetup(targetBotCount = clampedBots)
        }
        return createRoom(
            roomId = roomId,
            displayName = resolvedName,
            mode = RoomGovernanceMode.PLAYER_HOST,
            settings = LobbySettings(
                selectedGameId = gameId,
                maxPlayers = totalSeats,
                minPlayersToStart = totalSeats,
                customOptions = customOptions
            ),
            avatarToken = avatarToken
        )
    }

    suspend fun addLobbyBotPlayer(): Result<ActionId> = onActor {
        val room = stateMachine?.roomState
            ?: return@onActor Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        if (room.phase != RoomPhase.LOBBY) {
            return@onActor Result.failure(IllegalStateException("افزودن ربات فقط در لابی امکان‌پذیر است."))
        }
        val settings = room.settings
            ?: return@onActor Result.failure(IllegalStateException("تنظیمات اتاق هنوز آماده نیست."))
        val gameMax = when (settings.selectedGameId) {
            ChaharBargConstants.GAME_ID -> ChaharBargConstants.MAX_PLAYERS
            HaftKhabisConstants.GAME_ID -> HaftKhabisConstants.MAX_PLAYERS
            UnoConstants.GAME_ID -> UnoConstants.MAX_PLAYERS
            DotsAndBoxesConstants.GAME_ID -> DotsAndBoxesConstants.MAX_PLAYERS
            HokmConstants.GAME_ID -> HokmConstants.MAX_PLAYERS
            MenschConstants.GAME_ID -> MenschConstants.MAX_PLAYERS
            else -> return@onActor Result.failure(
                IllegalStateException("ربات هوشمند برای بازی‌های منچ، حکم، چهاربرگ، هفت خبیث، اونو و نقطه و خط فعال است.")
            )
        }
        val occupiedCount = room.seatedParticipants.size
        val maxAllowed = minOf(settings.maxPlayers, gameMax)
        if (occupiedCount >= maxAllowed) {
            return@onActor Result.failure(IllegalStateException("تمام صندلی‌های مجاز اتاق پر شده‌اند."))
        }
        val bot = BotPlayerCatalog.nextAvailableBot(room.participants.keys)
            ?: return@onActor Result.failure(IllegalStateException("حداکثر تعداد ربات‌های مجاز اضافه شده است."))
        peerAvatarTokens[bot.playerId] = bot.avatarToken
        val actionId = nextActionId("add-bot")
        enqueueCommandOnActor(
            actionId,
            RoomGovernanceCodec.encodeToEnvelope(
                RoomGovernanceCommand.JoinRoom(
                    playerId = bot.playerId,
                    nodeId = bot.nodeId,
                    displayName = bot.displayNameFa
                )
            )
        )
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun removeLobbyBotPlayer(botPlayerId: PlayerId): Result<ActionId> = onActor {
        if (!BotPlayerCatalog.isBotPlayerId(botPlayerId)) {
            return@onActor Result.failure(IllegalArgumentException("بازیکن انتخاب‌شده ربات نیست."))
        }
        val room = stateMachine?.roomState
            ?: return@onActor Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val existing = room.participants[botPlayerId]
        if (existing == null || !existing.occupiesSeat) {
            return@onActor Result.failure(IllegalStateException("این ربات در اتاق حضور ندارد."))
        }
        val actionId = nextActionId("remove-bot")
        enqueueCommandOnActor(
            actionId,
            RoomGovernanceCodec.encodeToEnvelope(
                RoomGovernanceCommand.LeaveRoom(playerId = botPlayerId)
            )
        )
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun startDiscovery(): Result<Unit> = onActor {
        check(!isShutDown.get()) { "LiveSessionRuntimeController is shut down" }
        val res = transport.startDiscovery()
        if (res.isSuccess && phase == LiveSessionPhase.IDLE) {
            phase = LiveSessionPhase.DISCOVERING
        }
        publishSnapshot()
        res
    }

    suspend fun stopDiscovery() = onActor {
        transport.stopDiscovery()
        if (phase == LiveSessionPhase.DISCOVERING) {
            phase = LiveSessionPhase.IDLE
        }
        publishSnapshot()
    }

    suspend fun joinDiscoveredRoom(
        room: DiscoveredRoom,
        displayName: String,
        avatarToken: String = ""
    ): Result<TransportConnectionId> = joinEndpointInternal(
        roomId = room.roomId,
        endpointAddress = room.endpointAddress,
        displayName = displayName,
        avatarToken = avatarToken
    )

    suspend fun joinByAddressOrCode(
        rawInput: String,
        displayName: String,
        fallbackRoomId: RoomId? = null,
        avatarToken: String = ""
    ): Result<TransportConnectionId> {
        val parsed = CompactJoinCode.decode(rawInput).getOrElse { return Result.failure(it) }
        val targetRoomId = parsed.roomId ?: fallbackRoomId
            ?: return Result.failure(IllegalArgumentException("RoomId is required when joining via bare IP:Port"))
        return joinEndpointInternal(
            roomId = targetRoomId,
            endpointAddress = PeerEndpointAddress.TcpAddress(parsed.host, parsed.port),
            displayName = displayName,
            avatarToken = avatarToken
        )
    }

    suspend fun confirmPeerSas(peerId: PeerId): Result<Unit> = onActor {
        val outcomes = securityManager.confirmPeerSas(peerId)
        if (outcomes.isEmpty()) {
            return@onActor Result.failure(IllegalStateException("No pending SAS verification for peer ${peerId.value}"))
        }
        processSecurityOutcomesOnActor(outcomes)
        publishSnapshot()
        Result.success(Unit)
    }

    suspend fun rejectPeerSas(peerId: PeerId) = onActor {
        val connId = securityManager.rejectPeerSas(peerId)
        if (connId != null) {
            transport.closeConnection(connId, "SAS_REJECTED")
        }
        publishSnapshot()
    }

    suspend fun setReady(ready: Boolean): Result<ActionId> = submitGovernanceCommand(
        prefix = "ready",
        command = RoomGovernanceCommand.SetPlayerReady(playerId = localPlayerId, ready = ready)
    )

    suspend fun updateLobbySettings(newSettings: LobbySettings): Result<ActionId> = submitGovernanceCommand(
        prefix = "settings",
        command = RoomGovernanceCommand.UpdateLobbySettings(
            actorPlayerId = localPlayerId,
            newSettings = newSettings
        )
    )

    suspend fun kickPlayer(targetPlayerId: PlayerId): Result<ActionId> = submitGovernanceCommand(
        prefix = "kick",
        command = RoomGovernanceCommand.KickPlayer(
            actorPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId
        )
    )

    suspend fun transferHumanHost(targetPlayerId: PlayerId): Result<ActionId> = submitGovernanceCommand(
        prefix = "transfer-host",
        command = RoomGovernanceCommand.TransferHumanHost(
            actorPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId
        )
    )

    suspend fun completeMatchReturnToLobby(
        gameId: String? = null
    ): Result<ActionId> = onActor {
        val resolvedGameId = gameId
            ?: stateMachine?.activeGameId
            ?: stateMachine?.roomState?.settings?.selectedGameId
            ?: com.example.game.esmfamil.EsmFamilConstants.GAME_ID
        val actionId = nextActionId("complete-match")
        enqueueCommandOnActor(
            actionId,
            RoomGovernanceCodec.encodeToEnvelope(RoomGovernanceCommand.CompleteMatch(gameId = resolvedGameId))
        )
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun dismissSecurityAlert() = onActor {
        lastSecurityAlert = null
        publishSnapshot()
    }

    suspend fun clearError() = onActor {
        lastErrorFa = null
        lastErrorIsTransientSecurity = false
        publishSnapshot()
    }

    suspend fun startGame(): Result<ActionId> = onActor {
        val room = stateMachine?.roomState
        val selectedGameId = room?.settings?.selectedGameId
        if (room != null && selectedGameId != null) {
            val plugin = gameRegistry.findById(selectedGameId)
            val activeCount = room.activeParticipants.size
            if (plugin != null) {
                val limit = plugin.metadata.playerLimit
                if (activeCount < limit.minPlayers || activeCount > limit.maxPlayers) {
                    val msg = "بازی «${plugin.metadata.titleFa}» برای ${com.example.core.util.PersianDigits.formatPlayerRange(limit.minPlayers, limit.maxPlayers)} طراحی شده است (بازیکنان فعال فعلی: ${com.example.core.util.PersianDigits.format(activeCount)} نفر)."
                    lastErrorFa = msg
                    publishSnapshot()
                    return@onActor Result.failure(IllegalStateException(msg))
                }
                val configValidation = plugin.validateConfig(room.settings.customOptions, activeCount)
                if (configValidation is com.example.core.gameapi.ConfigValidationResult.Invalid) {
                    val msg = configValidation.errorsFa.firstOrNull()
                        ?: "تنظیمات انتخاب‌شده با تعداد بازیکنان فعلی اتاق همخوانی ندارد."
                    lastErrorFa = msg
                    publishSnapshot()
                    return@onActor Result.failure(IllegalStateException(msg))
                }
            }
        }
        val actionId = nextActionId("start-match")
        enqueueCommandOnActor(
            actionId,
            RoomGovernanceCodec.encodeToEnvelope(RoomGovernanceCommand.StartMatch(actorPlayerId = localPlayerId))
        )
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun claimDotsAndBoxesEdge(edge: BoardEdge): Result<ActionId> = onActor {
        val db = stateMachine?.activeGameStateAs(DotsAndBoxesMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «نقطه و خط» وجود ندارد."))
        if (db.phase != DotsAndBoxesPhase.PLAYING) {
            return@onActor Result.failure(IllegalStateException("مسابقه «نقطه و خط» به پایان رسیده است."))
        }
        val cmd = DotsAndBoxesCommand.ClaimEdge(
            playerId = localPlayerId,
            edge = edge,
            nowLogicalMs = maxOf(db.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val matchNo = stateMachine?.roomState?.completedMatchCount ?: 0
        val actionId = ActionId(
            "db-edge-${activeRoomId?.value}-m$matchNo-${edge.orientation.wireCode}-${edge.row}-${edge.col}-${localPlayerId.value.take(20)}"
        )
        enqueueCommandOnActor(actionId, DotsAndBoxesBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun rollMenschDice(): Result<ActionId> = onActor {
        val mensch = stateMachine?.activeGameStateAs(MenschMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «منچ» وجود ندارد."))
        if (mensch.phase != MenschPhase.AWAITING_ROLL) {
            return@onActor Result.failure(IllegalStateException("در حال حاضر نوبت تاس ریختن نیست."))
        }
        val cmd = MenschCommand.RollDice(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(mensch.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val matchNo = stateMachine?.roomState?.completedMatchCount ?: 0
        val actionId = ActionId(
            "mensch-roll-${activeRoomId?.value}-m$matchNo-t${mensch.turnSequenceNumber}-${localPlayerId.value.take(16)}"
        )
        enqueueCommandOnActor(actionId, MenschBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun moveMenschPawn(pawnIndex: Int): Result<ActionId> = onActor {
        val mensch = stateMachine?.activeGameStateAs(MenschMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «منچ» وجود ندارد."))
        if (mensch.phase != MenschPhase.AWAITING_MOVE) {
            return@onActor Result.failure(IllegalStateException("ابتدا باید تاس بریزید."))
        }
        val cmd = MenschCommand.MovePawn(
            playerId = localPlayerId,
            pawnIndex = pawnIndex,
            nowLogicalMs = maxOf(mensch.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val matchNo = stateMachine?.roomState?.completedMatchCount ?: 0
        val actionId = ActionId(
            "mensch-move-${activeRoomId?.value}-m$matchNo-t${mensch.turnSequenceNumber}-p$pawnIndex-${localPlayerId.value.take(16)}"
        )
        enqueueCommandOnActor(actionId, MenschBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun acknowledgeSpyRoleSeen(): Result<ActionId> = onActor {
        val spy = stateMachine?.activeGameStateAs(SpyMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return@onActor Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.AcknowledgeRoleSeen(
            playerId = localPlayerId,
            roundIndex = round.roundIndex,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("spy-ack-${spy.matchId}-r${round.roundIndex}-${localPlayerId.value.take(20)}")
        enqueueCommandOnActor(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun startSpyAccusationVote(accusedPlayerId: PlayerId): Result<ActionId> = onActor {
        val spy = stateMachine?.activeGameStateAs(SpyMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return@onActor Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.StartAccusationVote(
            accuserPlayerId = localPlayerId,
            accusedPlayerId = accusedPlayerId,
            roundIndex = round.roundIndex,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = nextActionId("spy-accuse")
        enqueueCommandOnActor(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun castSpyVote(suspectPlayerId: PlayerId?): Result<ActionId> = onActor {
        val spy = stateMachine?.activeGameStateAs(SpyMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return@onActor Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val vote = round.activeVote
            ?: return@onActor Result.failure(IllegalStateException("رأی‌گیری فعالی وجود ندارد."))
        val cmd = SpyCommand.CastVote(
            voterPlayerId = localPlayerId,
            roundIndex = round.roundIndex,
            voteSeq = vote.voteSeq,
            suspectPlayerId = suspectPlayerId,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("spy-vote-${spy.matchId}-r${round.roundIndex}-v${vote.voteSeq}-${localPlayerId.value.take(20)}")
        enqueueCommandOnActor(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun submitSpyLocationGuess(locationId: String): Result<ActionId> = onActor {
        val spy = stateMachine?.activeGameStateAs(SpyMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return@onActor Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.SubmitSpyLocationGuess(
            playerId = localPlayerId,
            roundIndex = round.roundIndex,
            guessedLocationId = locationId,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("spy-guess-${spy.matchId}-r${round.roundIndex}-${localPlayerId.value.take(20)}")
        enqueueCommandOnActor(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun advanceSpyAfterRoundReveal(): Result<ActionId> = onActor {
        val spy = stateMachine?.activeGameStateAs(SpyMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return@onActor Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.AdvanceAfterRoundReveal(
            actorPlayerId = localPlayerId,
            roundIndex = round.roundIndex,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("spy-advance-${spy.matchId}-r${round.roundIndex}")
        enqueueCommandOnActor(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun sheriffShootSpy(targetPlayerId: PlayerId): Result<ActionId> = onActor {
        val spy = stateMachine?.activeGameStateAs(SpyMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return@onActor Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.SheriffShoot(
            shooterPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId,
            roundIndex = round.roundIndex,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("spy-sheriff-shoot-${spy.matchId}-r${round.roundIndex}-${localPlayerId.value.take(20)}")
        enqueueCommandOnActor(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun submitMrWhiteWordGuess(guessedWordFa: String): Result<ActionId> = onActor {
        val spy = stateMachine?.activeGameStateAs(SpyMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «جاسوس» وجود ندارد."))
        val round = spy.currentRound
            ?: return@onActor Result.failure(IllegalStateException("راند فعالی برای «جاسوس» وجود ندارد."))
        val cmd = SpyCommand.SubmitMrWhiteWordGuess(
            playerId = localPlayerId,
            roundIndex = round.roundIndex,
            guessedWordFa = guessedWordFa.trim(),
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("spy-mrwhite-guess-${spy.matchId}-r${round.roundIndex}-${localPlayerId.value.take(20)}")
        enqueueCommandOnActor(actionId, SpyBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun assignCodenamesRole(targetPlayerId: PlayerId, role: CodenamesTeamRole): Result<ActionId> = onActor {
        val cn = stateMachine?.activeGameStateAs(CodenamesMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val cmd = CodenamesCommand.AssignTeamRole(
            actorPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId,
            role = role,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = nextActionId("cn-role")
        enqueueCommandOnActor(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun autoAssignCodenamesTeams(): Result<ActionId> = onActor {
        val cn = stateMachine?.activeGameStateAs(CodenamesMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val cmd = CodenamesCommand.AutoAssignTeams(
            actorPlayerId = localPlayerId,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = nextActionId("cn-auto-teams")
        enqueueCommandOnActor(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun lockCodenamesTeamsAndDeal(): Result<ActionId> = onActor {
        val cn = stateMachine?.activeGameStateAs(CodenamesMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        if (!cn.canLockTeamsToStart()) {
            val msg = if (cn.config.mode == com.example.game.codenames.CodenamesMode.CLASSIC_TEAMS) {
                "همه بازیکنان باید انتخاب شوند و هر دو تیم قرمز و آبی حداقل یک سرگروه و یک بازیکن داشته باشند."
            } else {
                "هر دو طرف الف و ب در حالت دوتایی باید حداقل یک بازیکن داشته باشند."
            }
            return@onActor Result.failure(IllegalStateException(msg))
        }
        val cmd = CodenamesCommand.LockTeamsToStartDeal(
            actorPlayerId = localPlayerId,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("cn-lock-${cn.matchId}")
        enqueueCommandOnActor(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun submitCodenamesClue(clueWordFa: String, count: Int): Result<ActionId> = onActor {
        val cn = stateMachine?.activeGameStateAs(CodenamesMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val trimmed = clueWordFa.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) {
            return@onActor Result.failure(IllegalArgumentException("سرنخ باید یک واژه تک‌کلمه‌ای و بدون فاصله باشد."))
        }
        val normClue = com.example.game.esmfamil.PersianWordNormalizer.normalize(trimmed)
        if (normClue.isEmpty() || ' ' in normClue) {
            return@onActor Result.failure(IllegalArgumentException("سرنخ باید یک کلمه معتبر بدون فاصله باشد."))
        }
        if (cn.config.enforceBoardWordClueCheck) {
            val conflict = cn.cards.firstOrNull { card ->
                val activeWord = when (cn.config.mode) {
                    com.example.game.codenames.CodenamesMode.CLASSIC_TEAMS -> !card.isRevealedClassic
                    com.example.game.codenames.CodenamesMode.DUET_COOP -> !card.isDuetGreenSolved
                }
                if (!activeWord) false else {
                    val normCard = com.example.game.esmfamil.PersianWordNormalizer.normalize(card.wordFa)
                    normCard.isNotEmpty() &&
                        (normClue == normCard || normClue.contains(normCard) || normCard.contains(normClue))
                }
            }
            if (conflict != null) {
                return@onActor Result.failure(
                    IllegalArgumentException("سرنخ نمی‌تواند با واژه کشف‌نشده روی صفحه («${conflict.wordFa}») هم‌ریشه یا یکسان باشد.")
                )
            }
        }
        val cmd = CodenamesCommand.SubmitClue(
            spymasterPlayerId = localPlayerId,
            clueWordFa = trimmed,
            count = count,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("cn-clue-${cn.matchId}-t${cn.turnCounter}-${localPlayerId.value.take(20)}")
        enqueueCommandOnActor(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun toggleCodenamesCardSuggestion(cardIndex: Int): Result<ActionId> = onActor {
        val cn = stateMachine?.activeGameStateAs(CodenamesMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val cmd = CodenamesCommand.ToggleCardSuggestion(
            playerId = localPlayerId,
            cardIndex = cardIndex,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = nextActionId("cn-suggest")
        enqueueCommandOnActor(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun confirmCodenamesCardGuess(cardIndex: Int): Result<ActionId> = onActor {
        val cn = stateMachine?.activeGameStateAs(CodenamesMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val cmd = CodenamesCommand.ConfirmCardGuess(
            playerId = localPlayerId,
            cardIndex = cardIndex,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("cn-guess-${cn.matchId}-t${cn.turnCounter}-g${cn.guessesMadeThisTurn}-c$cardIndex")
        enqueueCommandOnActor(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun endCodenamesGuessTurn(): Result<ActionId> = onActor {
        val cn = stateMachine?.activeGameStateAs(CodenamesMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «کدنیمز» وجود ندارد."))
        val cmd = CodenamesCommand.EndGuessTurn(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(cn.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("cn-end-turn-${cn.matchId}-t${cn.turnCounter}")
        enqueueCommandOnActor(actionId, CodenamesBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun chooseOpeningUnoWildColor(chosenColor: UnoCardColor): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.ChooseOpeningWildColor(
            playerId = localPlayerId,
            chosenColor = chosenColor,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("uno-open-color-${uno.matchId}-r${uno.roundIndex}")
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun playUnoCard(
        slotRef: DeckSlotRef,
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val roomId = activeRoomId
            ?: return@onActor Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = unoDriver.resolveOrOpenLocalCard(
            roomId = roomId,
            matchState = uno,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = hpkeSealerHook,
            slotRef = slotRef
        ) ?: return@onActor Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        val cmd = UnoCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            chosenWildColor = chosenWildColor,
            swapTargetPlayerId = swapTargetPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "uno-play-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${slotRef.deckEpoch}_${slotRef.slotIndex}"
        )
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun playUnoDiscardAll(slotRef: DeckSlotRef): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val roomId = activeRoomId
            ?: return@onActor Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val cards = unoDriver.openAndCacheLocalHand(
            roomId = roomId,
            matchState = uno,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = hpkeSealerHook
        ).getOrElse { return@onActor Result.failure(it) }
        val mainEntry = cards.firstOrNull { it.slotRef == slotRef }
            ?: return@onActor Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        val matchingColor = mainEntry.card.color
        val extras = cards
            .filter { it.slotRef != slotRef && it.card.color == matchingColor }
            .map { it.toSecretEntry() }
        val cmd = UnoCommand.PlayDiscardAll(
            playerId = localPlayerId,
            discardAllEntry = mainEntry.toSecretEntry(),
            extraMatchingEntries = extras,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "uno-discard-all-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${slotRef.deckEpoch}_${slotRef.slotIndex}"
        )
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun chooseUnoColorRouletteColor(chosenColor: UnoCardColor): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.ChooseColorRouletteColor(
            playerId = localPlayerId,
            chosenColor = chosenColor,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("uno-roulette-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}")
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun drawUnoCard(): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.RequestDrawFromPile(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("uno-draw-req-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${localPlayerId.value.take(16)}")
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun playDrawnUnoCard(
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val choice = uno.drawnPlayableChoice
            ?: return@onActor Result.failure(IllegalStateException("کارت کشیده‌شده‌ای در انتظار انتخاب نیست."))
        val roomId = activeRoomId
            ?: return@onActor Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = unoDriver.resolveOrOpenLocalCard(
            roomId = roomId,
            matchState = uno,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = hpkeSealerHook,
            slotRef = choice.drawnSlotRef
        ) ?: return@onActor Result.failure(IllegalStateException("کارت کشیده‌شده در دست شما رمزگشایی نشده است."))
        val cmd = UnoCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            chosenWildColor = chosenWildColor,
            swapTargetPlayerId = swapTargetPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "uno-play-drawn-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${choice.drawnSlotRef.deckEpoch}_${choice.drawnSlotRef.slotIndex}"
        )
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun passAfterUnoDraw(): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.PassAfterDraw(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("uno-pass-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${localPlayerId.value.take(16)}")
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun acceptUnoPenalty(): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.AcceptPendingPenalty(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("uno-accept-pen-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-${localPlayerId.value.take(16)}")
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun callUno(): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.CallUno(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = nextActionId("uno-call")
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun catchForgotUno(targetPlayerId: PlayerId): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.CatchForgotUno(
            catcherPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = nextActionId("uno-catch")
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun challengeWildDrawFour(): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val challenge = uno.pendingWildDrawFourChallenge
            ?: return@onActor Result.failure(IllegalStateException("چالش +۴ فعالی وجود ندارد."))
        val cmd = UnoCommand.ChallengeWildDrawFour(
            challengerPlayerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("uno-wd4-chal-${uno.matchId}-r${uno.roundIndex}-c${challenge.challengeSeq}")
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun declineWildDrawFourChallenge(): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val challenge = uno.pendingWildDrawFourChallenge
            ?: return@onActor Result.failure(IllegalStateException("چالش +۴ فعالی وجود ندارد."))
        val cmd = UnoCommand.DeclineWildDrawFourChallenge(
            challengerPlayerId = localPlayerId,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("uno-wd4-decl-${uno.matchId}-r${uno.roundIndex}-c${challenge.challengeSeq}")
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun advanceUnoAfterRoundResults(): Result<ActionId> = onActor {
        val uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «اونو» وجود ندارد."))
        val cmd = UnoCommand.AdvanceToNextRound(
            actorPlayerId = localPlayerId,
            completedRoundIndex = uno.roundIndex,
            nowLogicalMs = maxOf(uno.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("uno-adv-${uno.matchId}-r${uno.roundIndex}")
        enqueueCommandOnActor(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun chooseOpeningHaftKhabisSuit(chosenSuit: PlayingSuit): Result<ActionId> = onActor {
        val hk = stateMachine?.activeGameStateAs(HaftKhabisMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.ChooseOpeningSuit(
            playerId = localPlayerId,
            chosenSuit = chosenSuit,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("hk-open-suit-${hk.matchId}-r${hk.roundIndex}")
        enqueueCommandOnActor(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun playHaftKhabisCard(
        slotRef: DeckSlotRef,
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ): Result<ActionId> = onActor {
        val hk = stateMachine?.activeGameStateAs(HaftKhabisMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val roomId = activeRoomId
            ?: return@onActor Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = haftKhabisDriver.resolveOrOpenLocalCard(
            roomId = roomId,
            matchState = hk,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = hpkeSealerHook,
            slotRef = slotRef
        ) ?: return@onActor Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        val cmd = HaftKhabisCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            chosenWildSuit = chosenWildSuit,
            penaltyTargetPlayerId = penaltyTargetPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "hk-play-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-${slotRef.deckEpoch}_${slotRef.slotIndex}"
        )
        enqueueCommandOnActor(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun drawHaftKhabisCard(): Result<ActionId> = onActor {
        val hk = stateMachine?.activeGameStateAs(HaftKhabisMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.RequestDrawFromPile(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "hk-draw-req-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-${localPlayerId.value.take(16)}"
        )
        enqueueCommandOnActor(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun playDrawnHaftKhabisCard(
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ): Result<ActionId> = onActor {
        val hk = stateMachine?.activeGameStateAs(HaftKhabisMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val choice = hk.drawnPlayableChoice
            ?: return@onActor Result.failure(IllegalStateException("کارت کشیده‌شده‌ای در انتظار انتخاب نیست."))
        val roomId = activeRoomId
            ?: return@onActor Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = haftKhabisDriver.resolveOrOpenLocalCard(
            roomId = roomId,
            matchState = hk,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = hpkeSealerHook,
            slotRef = choice.drawnSlotRef
        ) ?: return@onActor Result.failure(IllegalStateException("کارت کشیده‌شده در دست شما رمزگشایی نشده است."))
        val cmd = HaftKhabisCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            chosenWildSuit = chosenWildSuit,
            penaltyTargetPlayerId = penaltyTargetPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "hk-play-drawn-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-${choice.drawnSlotRef.deckEpoch}_${choice.drawnSlotRef.slotIndex}"
        )
        enqueueCommandOnActor(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun passAfterHaftKhabisDraw(): Result<ActionId> = onActor {
        val hk = stateMachine?.activeGameStateAs(HaftKhabisMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.PassAfterDraw(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "hk-pass-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-${localPlayerId.value.take(16)}"
        )
        enqueueCommandOnActor(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun acceptHaftKhabisPenalty(): Result<ActionId> = onActor {
        val hk = stateMachine?.activeGameStateAs(HaftKhabisMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.AcceptPendingPenalty(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "hk-accept-pen-${hk.matchId}-r${hk.roundIndex}-t${hk.turnCounter}-${localPlayerId.value.take(16)}"
        )
        enqueueCommandOnActor(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun callHaftKhabisSingleCard(): Result<ActionId> = onActor {
        val hk = stateMachine?.activeGameStateAs(HaftKhabisMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.CallSingleCard(
            playerId = localPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = nextActionId("hk-call")
        enqueueCommandOnActor(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun catchForgotHaftKhabisSingleCard(targetPlayerId: PlayerId): Result<ActionId> = onActor {
        val hk = stateMachine?.activeGameStateAs(HaftKhabisMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.CatchForgotSingleCard(
            catcherPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = nextActionId("hk-catch")
        enqueueCommandOnActor(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun advanceHaftKhabisAfterRoundResults(): Result<ActionId> = onActor {
        val hk = stateMachine?.activeGameStateAs(HaftKhabisMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «هفت خبیث» وجود ندارد."))
        val cmd = HaftKhabisCommand.AdvanceToNextRound(
            actorPlayerId = localPlayerId,
            completedRoundIndex = hk.roundIndex,
            nowLogicalMs = maxOf(hk.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("hk-adv-${hk.matchId}-r${hk.roundIndex}")
        enqueueCommandOnActor(actionId, HaftKhabisBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun exposeChaharBargRoubazCard(slotRef: DeckSlotRef): Result<ActionId> = onActor {
        val cb = stateMachine?.activeGameStateAs(ChaharBargMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «چهاربرگ / پاسور» وجود ندارد."))
        val roomId = activeRoomId
            ?: return@onActor Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = chaharBargDriver.resolveOrOpenLocalCard(
            roomId = roomId,
            matchState = cb,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = hpkeSealerHook,
            slotRef = slotRef
        ) ?: return@onActor Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        val cmd = ChaharBargCommand.ExposeRoubazCard(
            playerId = localPlayerId,
            waveIndex = cb.currentWaveIndex,
            entry = resolvedEntry.toSecretEntry(),
            nowLogicalMs = maxOf(cb.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "cb-roubaz-${cb.matchId}-h${cb.handIndex}-w${cb.currentWaveIndex}-${localPlayerId.value.take(16)}"
        )
        enqueueCommandOnActor(actionId, ChaharBargBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun startKhafashiCountingRound(): Result<ActionId> = onActor {
        val kh = stateMachine?.activeGameStateAs(KhafashiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        val cmd = KhafashiCommand.StartCountingRound(
            actorPlayerId = localPlayerId,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("kh-start-${kh.matchId}")
        enqueueCommandOnActor(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun drawYogiCard(): Result<ActionId> = onActor {
        val yg = stateMachine?.activeGameStateAs(YogiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.TURN_DRAW) {
            return@onActor Result.failure(IllegalStateException("در این مرحله امکان کشیدن کارت وجود ندارد."))
        }
        val cmd = YogiCommand.DrawConstraintCard(
            playerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("yg-draw-${yg.matchId}-t${yg.turnSequenceNumber}")
        enqueueCommandOnActor(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun confirmYogiPoseAdopted(): Result<ActionId> = onActor {
        val yg = stateMachine?.activeGameStateAs(YogiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.POSE_ADOPT) {
            return@onActor Result.failure(IllegalStateException("کارت حرکتی فعالی برای ثبت وجود ندارد."))
        }
        val cmd = YogiCommand.ConfirmPoseAdopted(
            playerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("yg-adopt-${yg.matchId}-t${yg.turnSequenceNumber}")
        enqueueCommandOnActor(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun forfeitYogiPose(): Result<ActionId> = onActor {
        val yg = stateMachine?.activeGameStateAs(YogiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.POSE_ADOPT) {
            return@onActor Result.failure(IllegalStateException("کارت حرکتی فعالی برای انصراف وجود ندارد."))
        }
        val cmd = YogiCommand.ForfeitPose(
            playerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("yg-forfeit-${yg.matchId}-t${yg.turnSequenceNumber}")
        enqueueCommandOnActor(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun reportYogiViolation(targetPlayerId: PlayerId): Result<ActionId> = onActor {
        val yg = stateMachine?.activeGameStateAs(YogiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.TURN_DRAW &&
            yg.phase != YogiPhase.POSE_ADOPT &&
            yg.phase != YogiPhase.SUDDEN_DEATH_HOLD
        ) {
            return@onActor Result.failure(IllegalStateException("در این مرحله امکان گزارش خطا وجود ندارد."))
        }
        val cmd = YogiCommand.ReportViolation(
            reporterPlayerId = localPlayerId,
            targetPlayerId = targetPlayerId,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("yg-report-${yg.matchId}-t${yg.turnSequenceNumber}-${targetPlayerId.value.take(12)}")
        enqueueCommandOnActor(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun confirmYogiViolation(): Result<ActionId> = onActor {
        val yg = stateMachine?.activeGameStateAs(YogiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.VIOLATION_REVIEW) {
            return@onActor Result.failure(IllegalStateException("داوری خطای فعالی وجود ندارد."))
        }
        val cmd = YogiCommand.ConfirmViolation(
            actorPlayerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("yg-confirm-${yg.matchId}-t${yg.turnSequenceNumber}")
        enqueueCommandOnActor(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun dismissYogiViolation(): Result<ActionId> = onActor {
        val yg = stateMachine?.activeGameStateAs(YogiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.VIOLATION_REVIEW) {
            return@onActor Result.failure(IllegalStateException("داوری خطای فعالی وجود ندارد."))
        }
        val cmd = YogiCommand.DismissViolation(
            actorPlayerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("yg-dismiss-${yg.matchId}-t${yg.turnSequenceNumber}")
        enqueueCommandOnActor(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun declareYogiSharedVictory(): Result<ActionId> = onActor {
        val yg = stateMachine?.activeGameStateAs(YogiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «یوگی» وجود ندارد."))
        if (yg.phase != YogiPhase.SUDDEN_DEATH_HOLD) {
            return@onActor Result.failure(IllegalStateException("بازی در مرحله پایداری نهایی نیست."))
        }
        val cmd = YogiCommand.DeclareSharedTieVictory(
            actorPlayerId = localPlayerId,
            expectedTurnSeq = yg.turnSequenceNumber,
            nowLogicalMs = maxOf(yg.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("yg-shared-win-${yg.matchId}-t${yg.turnSequenceNumber}")
        enqueueCommandOnActor(actionId, YogiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun completeKhafashiCountStep(expectedStep: Int): Result<ActionId> = onActor {
        val kh = stateMachine?.activeGameStateAs(KhafashiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        if (kh.phase != KhafashiPhase.COUNTING || kh.currentStep != expectedStep) {
            return@onActor Result.failure(IllegalStateException("این شماره دیگر فعال نیست یا قبلاً ثبت شده است."))
        }
        val cmd = KhafashiCommand.CompleteCountStep(
            playerId = localPlayerId,
            expectedStep = expectedStep,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "kh-step-${kh.matchId}-r${kh.completedRunsCount}-a${kh.roundAttemptSeq}-s$expectedStep"
        )
        enqueueCommandOnActor(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun reportKhafashiMistake(accusedPlayerId: PlayerId? = null): Result<ActionId> = onActor {
        val kh = stateMachine?.activeGameStateAs(KhafashiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        if (kh.phase != KhafashiPhase.COUNTING) {
            return@onActor Result.failure(IllegalStateException("گزارش اشتباه فقط هنگام شمارش فعال است."))
        }
        val cmd = KhafashiCommand.ReportMistake(
            reporterPlayerId = localPlayerId,
            accusedPlayerId = accusedPlayerId ?: kh.currentTurnPlayerId,
            stepIndex = kh.currentStep,
            reason = KhafashiMistakeReason.PLAYER_ERROR,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "kh-report-${kh.matchId}-r${kh.completedRunsCount}-a${kh.roundAttemptSeq}-s${kh.currentStep}-t${kh.turnSequenceNumber}"
        )
        enqueueCommandOnActor(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun confirmKhafashiMistake(): Result<ActionId> = onActor {
        val kh = stateMachine?.activeGameStateAs(KhafashiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        if (kh.phase != KhafashiPhase.MISTAKE_REVIEW) {
            return@onActor Result.failure(IllegalStateException("داوری اشتباه فعالی وجود ندارد."))
        }
        val cmd = KhafashiCommand.ConfirmMistake(
            actorPlayerId = localPlayerId,
            expectedTurnSeq = kh.turnSequenceNumber,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("kh-confirm-mistake-${kh.matchId}-t${kh.turnSequenceNumber}")
        enqueueCommandOnActor(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun dismissKhafashiMistake(): Result<ActionId> = onActor {
        val kh = stateMachine?.activeGameStateAs(KhafashiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        if (kh.phase != KhafashiPhase.MISTAKE_REVIEW) {
            return@onActor Result.failure(IllegalStateException("داوری اشتباه فعالی وجود ندارد."))
        }
        val cmd = KhafashiCommand.DismissMistake(
            actorPlayerId = localPlayerId,
            expectedTurnSeq = kh.turnSequenceNumber,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("kh-dismiss-mistake-${kh.matchId}-t${kh.turnSequenceNumber}")
        enqueueCommandOnActor(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun acknowledgeKhafashiNewRule(): Result<ActionId> = onActor {
        val kh = stateMachine?.activeGameStateAs(KhafashiMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «خفاشی» وجود ندارد."))
        if (kh.phase != KhafashiPhase.NEW_RULE_REVEAL) {
            return@onActor Result.failure(IllegalStateException("صفحه قانون جدید فعال نیست."))
        }
        val cmd = KhafashiCommand.AcknowledgeNewRule(
            actorPlayerId = localPlayerId,
            completedRunIndex = kh.completedRunsCount,
            nowLogicalMs = maxOf(kh.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("kh-ack-rule-${kh.matchId}-r${kh.completedRunsCount}")
        enqueueCommandOnActor(actionId, KhafashiBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun playChaharBargCard(
        slotRef: DeckSlotRef,
        capturedTableSlotRefs: List<DeckSlotRef> = emptyList()
    ): Result<ActionId> = onActor {
        val cb = stateMachine?.activeGameStateAs(ChaharBargMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «چهاربرگ / پاسور» وجود ندارد."))
        val roomId = activeRoomId
            ?: return@onActor Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        val resolvedEntry = chaharBargDriver.resolveOrOpenLocalCard(
            roomId = roomId,
            matchState = cb,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = hpkeSealerHook,
            slotRef = slotRef
        ) ?: return@onActor Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        val cmd = ChaharBargCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            capturedTableSlotRefs = capturedTableSlotRefs,
            nowLogicalMs = maxOf(cb.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "cb-play-${cb.matchId}-h${cb.handIndex}-t${cb.turnCounter}-${slotRef.deckEpoch}_${slotRef.slotIndex}"
        )
        enqueueCommandOnActor(actionId, ChaharBargBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun advanceChaharBargAfterHandResults(): Result<ActionId> = onActor {
        val cb = stateMachine?.activeGameStateAs(ChaharBargMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «چهاربرگ / پاسور» وجود ندارد."))
        val cmd = ChaharBargCommand.AdvanceToNextHand(
            actorPlayerId = localPlayerId,
            completedHandIndex = cb.handIndex,
            nowLogicalMs = maxOf(cb.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("cb-adv-${cb.matchId}-h${cb.handIndex}")
        enqueueCommandOnActor(actionId, ChaharBargBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun selectHokmTrump(trumpSuit: PlayingSuit): Result<ActionId> = onActor {
        val hokm = stateMachine?.activeGameStateAs(HokmMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «حکم» وجود ندارد."))
        if (hokm.phase != HokmPhase.TRUMP_SELECTION || hokm.hakemPlayerId != localPlayerId) {
            return@onActor Result.failure(IllegalStateException("تنها حاکم در مرحله انتخاب حکم می‌تواند خال حکم را انتخاب کند."))
        }
        val cmd = HokmCommand.SelectTrumpSuit(
            playerId = localPlayerId,
            trumpSuit = trumpSuit,
            nowLogicalMs = maxOf(hokm.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("hokm-trump-${hokm.matchId}-h${hokm.handIndex}-${trumpSuit.wireCode}")
        enqueueCommandOnActor(actionId, HokmBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun playHokmCard(slotRef: DeckSlotRef): Result<ActionId> = onActor {
        val hokm = stateMachine?.activeGameStateAs(HokmMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «حکم» وجود ندارد."))
        val roomId = activeRoomId
            ?: return@onActor Result.failure(IllegalStateException("اتاق فعالی وجود ندارد."))
        if (hokm.phase != HokmPhase.PLAYING || hokm.currentTurnPlayerId != localPlayerId) {
            return@onActor Result.failure(IllegalStateException("اکنون نوبت بازی شما نیست."))
        }
        val (cardEntry, currentHand) = hokmDriver.resolveOrOpenLocalCardAndHand(
            roomId = roomId,
            matchState = hokm,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = hpkeSealerHook,
            slotRef = slotRef
        )
        val resolvedEntry = cardEntry
            ?: return@onActor Result.failure(IllegalStateException("این کارت در دست رمزنگاری‌شده شما یافت نشد."))
        if (!hokm.isCardLegalToPlay(resolvedEntry.card, currentHand.map { it.card })) {
            val leadSuit = hokm.currentTrick.firstOrNull()?.card?.suit
            val msg = if (leadSuit != null) {
                "باید خال زمینه (${leadSuit.titleFa}) را بازی کنید."
            } else {
                "این کارت در حال حاضر مجاز نیست."
            }
            return@onActor Result.failure(IllegalStateException(msg))
        }
        val cmd = HokmCommand.PlayCard(
            playerId = localPlayerId,
            entry = resolvedEntry.toSecretEntry(),
            nowLogicalMs = maxOf(hokm.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId(
            "hokm-play-${hokm.matchId}-h${hokm.handIndex}-t${hokm.turnCounter}-${slotRef.deckEpoch}_${slotRef.slotIndex}"
        )
        enqueueCommandOnActor(actionId, HokmBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun advanceHokmAfterHandResults(): Result<ActionId> = onActor {
        val hokm = stateMachine?.activeGameStateAs(HokmMatchState::class.java)
            ?: return@onActor Result.failure(IllegalStateException("مسابقه فعال «حکم» وجود ندارد."))
        val cmd = HokmCommand.AdvanceToNextHand(
            actorPlayerId = localPlayerId,
            completedHandIndex = hokm.handIndex,
            nowLogicalMs = maxOf(hokm.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("hokm-adv-${hokm.matchId}-h${hokm.handIndex}")
        enqueueCommandOnActor(actionId, HokmBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun updateLocalDraft(category: String, value: String): Boolean = onActor {
        val updated = localDraftController.updateAnswer(category, value)
        if (updated) publishSnapshot()
        updated
    }

    suspend fun pressStop(): Result<ActionId> = onActor {
        val esm = currentEsmFamilState()
            ?: return@onActor Result.failure(IllegalStateException("No active EsmFamil match"))
        val round = esm.currentRound
            ?: return@onActor Result.failure(IllegalStateException("No active round"))
        val frozen = localDraftController.lockForFlush(round.roundIndex)
            ?: localDraftController.snapshot().entries
        flushedRounds += round.roundIndex
        val cmd = EsmFamilCommand.PressStop(
            playerId = localPlayerId,
            roundIndex = round.roundIndex,
            answersSnapshot = frozen,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("stop-${activeRoomId?.value}-r${round.roundIndex}-${localPlayerId.value}")
        enqueueCommandOnActor(actionId, EsmFamilBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun submitWordScore(
        targetPlayerId: PlayerId,
        category: String,
        score: Int
    ): Result<ActionId> = onActor {
        val round = currentEsmFamilState()?.currentRound
            ?: return@onActor Result.failure(IllegalStateException("No active round"))
        val cmd = EsmFamilCommand.SetWordScore(
            actorPlayerId = localPlayerId,
            roundIndex = round.roundIndex,
            targetPlayerId = targetPlayerId,
            category = category,
            score = score
        )
        val actionId = nextActionId("score")
        enqueueCommandOnActor(actionId, EsmFamilBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun approveScores(): Result<ActionId> = onActor {
        val round = currentEsmFamilState()?.currentRound
            ?: return@onActor Result.failure(IllegalStateException("No active round"))
        val cmd = EsmFamilCommand.ApproveRoundScores(
            playerId = localPlayerId,
            roundIndex = round.roundIndex
        )
        val actionId = ActionId("approve-${activeRoomId?.value}-r${round.roundIndex}-${localPlayerId.value}")
        enqueueCommandOnActor(actionId, EsmFamilBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun advanceAfterRoundResults(): Result<ActionId> = onActor {
        val round = currentEsmFamilState()?.currentRound
            ?: return@onActor Result.failure(IllegalStateException("No active round"))
        val cmd = EsmFamilCommand.AdvanceAfterRoundResults(
            actorPlayerId = localPlayerId,
            roundIndex = round.roundIndex,
            nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, clock.nowMs())
        )
        val actionId = ActionId("advance-${activeRoomId?.value}-r${round.roundIndex}")
        enqueueCommandOnActor(actionId, EsmFamilBinaryCodec.encodeToEnvelope(cmd))
        publishSnapshot()
        Result.success(actionId)
    }

    suspend fun castEarlyTerminationVote(
        voteId: String,
        approve: Boolean,
        proposeIfNone: Boolean = false
    ): Result<ActionId> = onActor {
        val nowMs = clock.nowMs()
        val room = stateMachine?.roomState
        val command = if (proposeIfNone && room?.activeVote == null) {
            RoomGovernanceCommand.ProposeEarlyTermination(
                proposerPlayerId = localPlayerId,
                voteId = voteId,
                nowLogicalMs = nowMs
            )
        } else {
            RoomGovernanceCommand.CastEarlyTerminationVote(
                voterPlayerId = localPlayerId,
                voteId = voteId,
                approve = approve,
                nowLogicalMs = nowMs
            )
        }
        val actionId = nextActionId("early-term")
        enqueueCommandOnActor(actionId, RoomGovernanceCodec.encodeToEnvelope(command))
        publishSnapshot()
        Result.success(actionId)
    }

    /**
     * خروج باوقار از اتاق:
     * اگر گره فعلی رهبر فنی Raft باشد، فرمان `LeaveRoom` و انتقال رهبری (§3.10) را اجرا کرده و تا
     * تحویل رهبری به یکی از رأی‌دهندگان باقی‌مانده منتظر می‌ماند، سپس اتصال‌ها را تمیز می‌بندد.
     */
    suspend fun leaveRoomGracefully(transferWaitTimeoutMs: Long = 2_500L): Result<Unit> {
        if (isShutDown.get()) return Result.success(Unit)
        val waitForTransfer = try {
            onActor {
                if (isShutDown.get()) return@onActor false
                phase = LiveSessionPhase.LEAVING
                cancelAllReconnectJobs()
                val coord = coordinator
                val node = raftNode
                if (coord != null && node != null) {
                    val leaveActionId = ActionId("leave-${activeRoomId?.value}-${localPlayerId.value}")
                    if (node.role == RaftRole.LEADER && node.clusterConfig.voters.size > 1) {
                        coord.governance.initiateGracefulLeave(
                            leaveActionId = leaveActionId,
                            leavingPlayerId = localPlayerId,
                            leavingNodeId = localNodeId
                        )
                        publishSnapshot()
                        return@onActor true
                    } else {
                        enqueueCommandOnActor(
                            leaveActionId,
                            RoomGovernanceCodec.encodeToEnvelope(RoomGovernanceCommand.LeaveRoom(localPlayerId))
                        )
                        publishSnapshot()
                        return@onActor false
                    }
                }
                false
            }
        } catch (ce: CancellationException) {
            if (isShutDown.get() && currentCoroutineContext().isActive) {
                shutdown()
                return Result.success(Unit)
            }
            throw ce
        }

        val deadline = clock.nowMs() + transferWaitTimeoutMs
        if (waitForTransfer) {
            while (clock.nowMs() < deadline && !isShutDown.get()) {
                val transferred = try {
                    onActor {
                        val node = raftNode
                        val leftCommitted = stateMachine?.roomState?.participants?.get(localPlayerId)?.status ==
                            com.example.governance.ParticipantStatus.LEFT
                        node == null || (node.role != RaftRole.LEADER && (leftCommitted || node.leaderId != localNodeId))
                    }
                } catch (ce: CancellationException) {
                    if (isShutDown.get() && currentCoroutineContext().isActive) break
                    throw ce
                }
                if (transferred) break
                delay(30L)
            }
        } else {
            delay(120L)
        }

        shutdown()
        return Result.success(Unit)
    }

    suspend fun shutdown() {
        if (!isShutDown.compareAndSet(false, true)) return
        runCatching {
            onActorForShutdown {
                phase = LiveSessionPhase.SHUTDOWN
                cancelAllReconnectJobs()
                tickLoopJob?.cancel()
                tickLoopJob = null
                eventCollectorJob?.cancel()
                eventCollectorJob = null
                localDraftController.clearDraft()
                socialManager.clear()
                botCoordinator.clearAll()
                dotsAndBoxesDriver.reset()
                menschDriver.reset()
                seenSocialEventIds.clear()
                spyDriver.clearSecrets()
                spyDriver.reset()
                codenamesDriver.clearSecrets()
                codenamesDriver.reset()
                unoDriver.clearSecrets()
                unoDriver.reset()
                haftKhabisDriver.clearSecrets()
                haftKhabisDriver.reset()
                chaharBargDriver.clearSecrets()
                chaharBargDriver.reset()
                hokmDriver.clearSecrets()
                hokmDriver.reset()
                anchoredTimerStartClockMs.clear()
                securityManager.closeAllAndZeroize()
                publishSnapshot()
            }
        }
        runCatching { transport.shutdown() }
        actorScope.cancel()
        actorExecutor.shutdownNow()
    }

    /**
     * صرفاً جهت مشاهده دقیق وضعیت داخلی Raft و امنیت در آزمون‌های یکپارچه loopback.
     */
    suspend fun raftNodeSnapshotForTesting(): Pair<RaftRole?, RaftClusterConfig?> = onActor {
        raftNode?.role to raftNode?.clusterConfig
    }

    suspend fun activeConnectionIdForPeerForTesting(peerId: PeerId): TransportConnectionId? = onActor {
        securityManager.connectionForPeer(peerId)
    }

    suspend fun verifiedHpkePublicKeysForTesting(): Map<PlayerId, HpkePublicKey> = onActor {
        verifiedHpkePublicKeys.toMap()
    }

    suspend fun localHpkeKeyPairForTesting(): PrivatePayloadSealer.HpkeRecipientKeyPair = onActor {
        localHpkeKeyPair
    }

    // -------------------------------------------------------------------------
    // Internal Actor Execution
    // -------------------------------------------------------------------------

    private suspend fun joinEndpointInternal(
        roomId: RoomId,
        endpointAddress: PeerEndpointAddress,
        displayName: String,
        avatarToken: String = ""
    ): Result<TransportConnectionId> = onActor {
        check(!isShutDown.get()) { "LiveSessionRuntimeController is shut down" }
        phase = LiveSessionPhase.CONNECTING
        activeRoomId = roomId
        localDisplayName = displayName.trim().ifEmpty { "بازیکن" }
        localAvatarToken = avatarToken.trim()
        if (localAvatarToken.isNotEmpty()) {
            peerAvatarTokens[localPlayerId] = localAvatarToken
        }
        joiningAsGuest = true
        joinRequestActionId = ActionId("join-${roomId.value}-${localPlayerId.value}")
        joinTargetAddress = endpointAddress
        securityManager.setActiveRoom(roomId)

        // شروع سرور محلی روی پورت پویا تا سایر اعضای اتاق بتوانند مش کامل (Full Mesh) بسازند.
        if (listeningEndpoint == null) {
            transport.startServer(null).onSuccess { ep ->
                listeningEndpoint = ep
            }
        }
        startTickLoopIfNeeded()
        val connResult = transport.connect(endpointAddress)
        if (connResult.isFailure) {
            phase = LiveSessionPhase.IDLE
            lastErrorFa = "اتصال به اتاق ناموفق بود: ${connResult.exceptionOrNull()?.message}"
        }
        publishSnapshot()
        connResult
    }

    private suspend fun submitGovernanceCommand(
        prefix: String,
        command: RoomGovernanceCommand
    ): Result<ActionId> = onActor {
        val actionId = nextActionId(prefix)
        enqueueCommandOnActor(actionId, RoomGovernanceCodec.encodeToEnvelope(command))
        publishSnapshot()
        Result.success(actionId)
    }

    private fun enqueueCommandOnActor(actionId: ActionId, envelope: VersionedPayloadEnvelope) {
        val node = raftNode
        if (node != null && node.role == RaftRole.LEADER) {
            when (node.proposeCommand(actionId, envelope)) {
                is ProposalResult.Accepted,
                is ProposalResult.DuplicateActionId -> return
                is ProposalResult.NotLeader,
                ProposalResult.NotVotingMember,
                is ProposalResult.LeadershipTransferInProgress -> {
                    pendingForwards[actionId] = PendingOutboundForward(actionId, envelope)
                }
            }
        } else {
            pendingForwards[actionId] = PendingOutboundForward(actionId, envelope)
            flushPendingForwardsOnActor()
        }
    }

    private fun initializeRaftAndStateMachine(
        roomId: RoomId,
        initialClusterConfig: RaftClusterConfig
    ) {
        val sm = RoomAndGameStateMachine(gameRegistry = gameRegistry)
        val storage = storageFactory(roomId)
        val executor = IdempotentActionExecutor(
            delegate = sm,
            durableStorage = storage
        )
        val seed = (localPeerId.value.hashCode().toLong() shl 32) xor
            (roomId.value.hashCode().toLong() and 0xFFFF_FFFFL)
        val node = RaftNode(
            nodeId = localNodeId,
            clusterConfig = initialClusterConfig,
            storage = storage,
            transport = encryptedRaftTransport,
            clock = clock,
            random = SeededRaftRandom(seed),
            timingConfig = timingConfig,
            stateMachine = executor
        )
        stateMachine = sm
        raftNode = node
        coordinator = RoomGameCoordinator(raftNode = node, compositeStateMachine = sm)
    }

    private fun startTickLoopIfNeeded() {
        if (tickLoopJob != null) return
        tickLoopJob = actorScope.launch {
            while (isActive && !isShutDown.get()) {
                delay(tickIntervalMs)
                onPeriodicTickActor()
            }
        }
    }

    private fun onPeriodicTickActor() {
        if (isShutDown.get()) return
        val node = raftNode
        if (node != null) {
            node.tick()
            drivePendingCreateRoomOnActor(node)
            drivePendingAdmissionsOnActor(node)
            driveBotLobbyAndGovernanceOnActor(node)
            driveLogicalTimeoutsOnActor(node)
            syncDraftLifecycleWithEsmFamilOnActor()
            driveSpyLifecycleOnActor(node)
            driveCodenamesLifecycleOnActor(node)
            driveUnoLifecycleOnActor(node)
            driveHaftKhabisLifecycleOnActor(node)
            driveDotsAndBoxesLifecycleOnActor(node)
            driveChaharBargLifecycleOnActor(node)
            driveHokmLifecycleOnActor(node)
            driveMenschLifecycleOnActor(node)
            flushPendingForwardsOnActor()
            maybeGossipPeerDirectoryOnActor(node)
        }
        maybeResendJoinClusterRequestOnActor()
        val tickNowMs = clock.nowMs()
        socialManager.pruneExpired(tickNowMs)
        if (lastErrorFa != null && lastErrorIsTransientSecurity && (tickNowMs - lastErrorSetAtMs) >= 4_500L) {
            lastErrorFa = null
            lastErrorIsTransientSecurity = false
        }
        publishSnapshot()
    }

    private suspend fun handleTransportEventOnActor(event: TransportEvent) {
        if (isShutDown.get()) return
        when (event) {
            is TransportEvent.Listening -> {
                listeningEndpoint = event.endpoint
            }
            is TransportEvent.RoomDiscovered -> {
                discoveredRoomsMap[event.room.roomId] = event.room
            }
            is TransportEvent.RoomLost -> {
                discoveredRoomsMap.remove(event.roomId)
            }
            is TransportEvent.ConnectionOpened -> {
                securityManager.registerConnectionAddress(event.connectionId, event.remoteAddress)
                if (!event.isInbound) {
                    val outcomes = securityManager.initiateOutboundHandshake(event.connectionId, event.remoteAddress)
                    processSecurityOutcomesOnActor(outcomes)
                }
            }
            is TransportEvent.FrameReceived -> {
                val outcomes = securityManager.onInboundWireFrame(event.connectionId, event.frameBytes)
                processSecurityOutcomesOnActor(outcomes)
            }
            is TransportEvent.ConnectionClosed -> {
                val closedPeerId = securityManager.onConnectionClosed(event.connectionId)
                if (closedPeerId != null) {
                    connectingPeerIds.remove(closedPeerId)
                    helloReceivedFromPeers.remove(closedPeerId)
                    if (phase == LiveSessionPhase.ACTIVE || phase == LiveSessionPhase.CONNECTING) {
                        scheduleReconnectIfApplicableOnActor(closedPeerId)
                    }
                }
            }
            is TransportEvent.TransportError -> {
                lastErrorFa = event.message
            }
        }
        publishSnapshot()
    }

    private suspend fun processSecurityOutcomesOnActor(outcomes: List<SecurityInboundOutcome>) {
        for (outcome in outcomes) {
            when (outcome) {
                is SecurityInboundOutcome.SendWirePacket -> {
                    transport.sendFrame(outcome.connectionId, outcome.wireBytes)
                }
                is SecurityInboundOutcome.AwaitingSasConfirmation -> {
                    // Published via uiState.pendingSasVerifications
                }
                is SecurityInboundOutcome.PeerChannelVerified -> {
                    onPeerChannelVerifiedOnActor(outcome.peerId, outcome.wasAutoReconnectForPinnedKey)
                }
                is SecurityInboundOutcome.DecryptedSessionMessage -> {
                    onDecryptedSessionMessageOnActor(outcome.senderPeerId, outcome.message)
                }
                is SecurityInboundOutcome.SecurityRejected -> {
                    val isKeyMismatch =
                        outcome.reason == com.example.security.SecurityRejectionReason.PEER_KEY_MISMATCH
                    lastErrorFa = securityRejectionReasonToFa(outcome.reason)
                    lastErrorIsTransientSecurity = !isKeyMismatch &&
                        outcome.reason != com.example.security.SecurityRejectionReason.PEER_REJECTED
                    lastErrorSetAtMs = clock.nowMs()
                    if (isKeyMismatch || outcome.reason == com.example.security.SecurityRejectionReason.PEER_REJECTED) {
                        lastSecurityAlert = SecurityAlertInfo(
                            peerId = securityManager.peerIdForConnection(outcome.connectionId),
                            reason = outcome.reason,
                            isKeyMismatch = isKeyMismatch,
                            titleFa = if (isKeyMismatch) {
                                "هشدار امنیتی: تغییر کلید دستگاه (KEY_MISMATCH)"
                            } else {
                                "اتصال امنیتی رد شد"
                            },
                            messageFa = if (isKeyMismatch) {
                                "کلید رمزنگاری این دستگاه با کلید ثبت‌شده قبلی مطابقت ندارد. برای جلوگیری از حمله شنود یا جعل هویت، اتصال به‌صورت خودکار مسدود شد."
                            } else {
                                "کد امنیتی ۶ رقمی تأیید نشد و اتصال این دستگاه به اتاق مسدود شد."
                            },
                            occurredAtMs = clock.nowMs()
                        )
                    }
                    if (outcome.shouldCloseConnection) {
                        transport.closeConnection(outcome.connectionId, "SECURITY_${outcome.reason.name}")
                    }
                }
                is SecurityInboundOutcome.CloseSupersededConnection -> {
                    transport.closeConnection(outcome.connectionId, outcome.reason)
                }
            }
        }
    }

    private fun sendPeerHelloOnActor(peerId: PeerId) {
        val roomIdForBinding = activeRoomId ?: return
        val ep = listeningEndpoint
        val bindingSig = HpkeKeyBindingAuth.signBinding(
            identityHandle = localIdentityHandle,
            roomId = roomIdForBinding,
            hpkePublicKey = localHpkePublicKey
        )
        sendEncryptedToPeer(
            peerId,
            EncryptedSessionMessage.PeerHelloMetadata(
                peerId = localPeerId,
                displayName = localDisplayName,
                listeningHost = ep?.advertisedHost ?: "127.0.0.1",
                listeningPort = ep?.port ?: 0,
                hpkePublicKeysetBytes = localHpkePublicKey.keysetBytes,
                hpkeKeyBindingSignature = bindingSig,
                avatarToken = localAvatarToken
            )
        )
    }

    private fun securityRejectionReasonToFa(reason: com.example.security.SecurityRejectionReason): String =
        when (reason) {
            com.example.security.SecurityRejectionReason.PEER_KEY_MISMATCH ->
                "هشدار امنیتی: کلید هویتی دستگاه همتا تغییر کرده و اتصال مسدود شد."
            com.example.security.SecurityRejectionReason.PEER_UNVERIFIED ->
                "اتصال همتا هنوز تأیید امنیتی نشده است؛ در حال همگام‌سازی..."
            com.example.security.SecurityRejectionReason.PEER_REJECTED ->
                "تأیید امنیتی توسط همتا رد شد و اتصال بسته شد."
            com.example.security.SecurityRejectionReason.PEER_IDENTITY_MISMATCH ->
                "شناسه هویتی همتا با کلید امنیتی مطابقت ندارد."
            com.example.security.SecurityRejectionReason.ROOM_OR_SESSION_MISMATCH ->
                "بسته دریافتی مربوط به این اتاق یا نشست نیست."
            com.example.security.SecurityRejectionReason.HANDSHAKE_TIMED_OUT ->
                "زمان برقراری اتصال امن به پایان رسید؛ تلاش مجدد..."
            com.example.security.SecurityRejectionReason.HANDSHAKE_INVALID_STATE ->
                "وضعیت دست‌دادن امن نامعتبر بود؛ اتصال مجدد انجام می‌شود."
            com.example.security.SecurityRejectionReason.REPLAY_DETECTED,
            com.example.security.SecurityRejectionReason.STALE_SEQUENCE_OUTSIDE_WINDOW ->
                "بسته تکراری یا قدیمی در کانال امن نادیده گرفته شد."
            com.example.security.SecurityRejectionReason.AUTHENTICATION_TAG_FAILED ->
                "اصالت بسته رمزنگاری‌شده تأیید نشد و رد گردید."
            com.example.security.SecurityRejectionReason.INVALID_SIGNATURE,
            com.example.security.SecurityRejectionReason.INVALID_EPHEMERAL_KEY ->
                "امضای امنیتی پیام معتبر نبود."
            com.example.security.SecurityRejectionReason.MALFORMED_FRAME,
            com.example.security.SecurityRejectionReason.UNSUPPORTED_PROTOCOL_VERSION,
            com.example.security.SecurityRejectionReason.FRAME_TOO_LARGE,
            com.example.security.SecurityRejectionReason.INVALID_DIRECTION ->
                "بسته شبکه نامعتبر بود و نادیده گرفته شد."
            com.example.security.SecurityRejectionReason.NONCE_LIMIT_EXCEEDED ->
                "سقف رمزنگاری نشست تکمیل شد؛ بازکلیدگذاری انجام می‌شود."
            com.example.security.SecurityRejectionReason.SESSION_CLOSED,
            com.example.security.SecurityRejectionReason.NO_ACTIVE_SESSION ->
                "نشست امن هم‌اکنون فعال نیست."
        }

    private fun onPeerChannelVerifiedOnActor(peerId: PeerId, wasAutoReconnect: Boolean) {
        if (lastErrorIsTransientSecurity) {
            lastErrorFa = null
            lastErrorIsTransientSecurity = false
        }
        connectingPeerIds.remove(peerId)
        reconnectJobs.remove(peerId)?.cancel()
        reconnectAttempts.remove(peerId)
        helloReceivedFromPeers.remove(peerId)
        if (wasAutoReconnect) {
            successfulReconnections += 1L
        }

        sendPeerHelloOnActor(peerId)

        if (joiningAsGuest && raftNode == null) {
            val roomId = activeRoomId
            if (roomId != null) {
                joinTargetHostPeerId = peerId
                (joinTargetAddress as? PeerEndpointAddress.TcpAddress)?.let { addr ->
                    knownPeerEndpoints[peerId] = addr
                }
                initializeRaftAndStateMachine(
                    roomId = roomId,
                    initialClusterConfig = RaftClusterConfig.withNonVoters(
                        voters = listOf(peerId.toRaftNodeId()),
                        nonVoters = listOf(localNodeId)
                    )
                )
                phase = LiveSessionPhase.ACTIVE
            }
        }

        if (joiningAsGuest && stateMachine?.roomState?.participants?.containsKey(localPlayerId) != true) {
            sendJoinClusterRequestToPeer(peerId)
        }
        raftNode?.let { node ->
            maybeGossipPeerDirectoryOnActor(node, force = true)
        }
    }

    private fun onDecryptedSessionMessageOnActor(
        senderPeerId: PeerId,
        message: EncryptedSessionMessage
    ) {
        if (lastErrorIsTransientSecurity) {
            lastErrorFa = null
            lastErrorIsTransientSecurity = false
        }
        when (message) {
            is EncryptedSessionMessage.RaftRpc -> {
                // تضمین هویت فرستنده در مرز امنیتی: شناسه فرستنده مستقیماً از کانال AEAD احرازشده می‌آید.
                raftNode?.onMessage(senderPeerId.toRaftNodeId(), message.message)
                syncDraftLifecycleWithEsmFamilOnActor()
                raftNode?.let {
                    driveSpyLifecycleOnActor(it)
                    driveCodenamesLifecycleOnActor(it)
                    driveUnoLifecycleOnActor(it)
                    driveHaftKhabisLifecycleOnActor(it)
                    driveDotsAndBoxesLifecycleOnActor(it)
                    driveChaharBargLifecycleOnActor(it)
                    driveHokmLifecycleOnActor(it)
                    driveMenschLifecycleOnActor(it)
                }
            }
            is EncryptedSessionMessage.PeerHelloMetadata -> {
                if (message.peerId != senderPeerId) return
                val isFirstHelloOnChannel = helloReceivedFromPeers.add(senderPeerId)
                peerNames[senderPeerId] = message.displayName
                if (message.avatarToken.isNotBlank()) {
                    peerAvatarTokens[PlayerId(senderPeerId.value)] = message.avatarToken
                }
                if (message.listeningPort in 1..65_535) {
                    knownPeerEndpoints[senderPeerId] = PeerEndpointAddress.TcpAddress(
                        host = message.listeningHost,
                        port = message.listeningPort
                    )
                }
                verifyAndRegisterPeerHpkeKeyOnActor(
                    senderPeerId = senderPeerId,
                    hpkePublicKeysetBytes = message.hpkePublicKeysetBytes,
                    hpkeKeyBindingSignature = message.hpkeKeyBindingSignature
                )
                if (isFirstHelloOnChannel) {
                    sendPeerHelloOnActor(senderPeerId)
                }
                raftNode?.let { maybeGossipPeerDirectoryOnActor(it, force = true) }
            }
            is EncryptedSessionMessage.JoinClusterRequest -> {
                if (message.peerId != senderPeerId) return
                peerNames[senderPeerId] = message.displayName
                if (message.avatarToken.isNotBlank()) {
                    peerAvatarTokens[message.playerId] = message.avatarToken
                }
                if (message.listeningPort in 1..65_535) {
                    knownPeerEndpoints[senderPeerId] = PeerEndpointAddress.TcpAddress(
                        host = message.listeningHost,
                        port = message.listeningPort
                    )
                }
                verifyAndRegisterPeerHpkeKeyOnActor(
                    senderPeerId = senderPeerId,
                    hpkePublicKeysetBytes = message.hpkePublicKeysetBytes,
                    hpkeKeyBindingSignature = message.hpkeKeyBindingSignature
                )
                if (senderPeerId !in pendingAdmissions) {
                    pendingAdmissions[senderPeerId] = PendingJoinerAdmission(
                        joinActionId = message.actionId,
                        playerId = message.playerId,
                        peerId = senderPeerId,
                        displayName = message.displayName
                    )
                }
                raftNode?.let { drivePendingAdmissionsOnActor(it) }
            }
            is EncryptedSessionMessage.ClientActionForward -> {
                val node = raftNode ?: return
                if (node.role == RaftRole.LEADER) {
                    node.proposeCommand(message.actionId, message.envelope)
                }
            }
            is EncryptedSessionMessage.PeerDirectoryGossip -> {
                for (entry in message.peers) {
                    if (entry.peerId == localPeerId) continue
                    val addr = PeerEndpointAddress.TcpAddress(entry.host, entry.port)
                    knownPeerEndpoints[entry.peerId] = addr
                    maybeInitiateMeshConnectionOnActor(entry.peerId, addr)
                }
            }
            is EncryptedSessionMessage.RoomSocialEvent -> {
                handleInboundSocialEventOnActor(senderPeerId, message)
            }
        }
    }

    private fun maybeInitiateMeshConnectionOnActor(
        targetPeerId: PeerId,
        address: PeerEndpointAddress.TcpAddress
    ) {
        if (isShutDown.get() || phase == LiveSessionPhase.LEAVING) return
        if (securityManager.isPeerVerifiedAndConnected(targetPeerId)) return
        if (targetPeerId in connectingPeerIds) return
        // قانون شکست تساوی قطعی: همتایی که peerId کوچکتر دارد اتصال TCP را آغاز می‌کند تا اتصال تکراری شکل نگیرد.
        if (localPeerId.value >= targetPeerId.value) return
        connectingPeerIds += targetPeerId
        actorScope.launch {
            val res = transport.connect(address)
            if (res.isFailure) {
                connectingPeerIds.remove(targetPeerId)
            }
        }
    }

    private fun scheduleReconnectIfApplicableOnActor(peerId: PeerId) {
        if (isShutDown.get() || phase == LiveSessionPhase.LEAVING) return
        if (peerId in reconnectJobs) return
        val addr = knownPeerEndpoints[peerId] ?: return
        val isPrimaryInitiator = localPeerId.value < peerId.value
        val isFallbackInitiator = peerId == joinTargetHostPeerId
        if (!isPrimaryInitiator && !isFallbackInitiator) return

        val attempt = reconnectAttempts[peerId] ?: 0
        if (attempt >= reconnectPolicy.maxAttempts) return
        // برای جلوگیری از باز شدن هم‌زمان دو سوکت (simultaneous open)، سمت ثانویه فقط با تأخیر پشتیبان اقدام می‌کند.
        val baseDelayMs = reconnectPolicy.delayForAttempt(attempt)
        val delayMs = if (isPrimaryInitiator) baseDelayMs else baseDelayMs + 500L
        reconnectAttempts[peerId] = attempt + 1

        reconnectJobs[peerId] = actorScope.launch {
            delay(delayMs)
            reconnectJobs.remove(peerId)
            if (isShutDown.get() || phase == LiveSessionPhase.LEAVING) return@launch
            if (securityManager.isPeerVerifiedAndConnected(peerId)) return@launch
            val res = transport.connect(addr)
            if (res.isFailure) {
                scheduleReconnectIfApplicableOnActor(peerId)
            }
        }
    }

    private fun cancelAllReconnectJobs() {
        reconnectJobs.values.forEach { it.cancel() }
        reconnectJobs.clear()
    }

    private fun drivePendingCreateRoomOnActor(node: RaftNode) {
        val pending = pendingCreateRoom ?: return
        if (node.role != RaftRole.LEADER || !node.noOpCommittedInCurrentTerm) return
        val coord = coordinator ?: return
        val res = coord.governance.createRoom(
            actionId = pending.actionId,
            roomId = pending.roomId,
            mode = pending.mode,
            creatorPlayerId = localPlayerId,
            creatorNodeId = localNodeId,
            creatorDisplayName = pending.displayName,
            settings = pending.settings
        )
        if (res is ProposalResult.Accepted) {
            pendingCreateRoom = null
        }
    }

    private fun drivePendingAdmissionsOnActor(node: RaftNode) {
        if (node.role != RaftRole.LEADER || !node.noOpCommittedInCurrentTerm) return
        val coord = coordinator ?: return
        val room = stateMachine?.roomState ?: return
        if (room.phase == RoomPhase.UNINITIALIZED) return

        val completed = mutableListOf<PeerId>()
        for ((peerId, admission) in pendingAdmissions) {
            val targetNodeId = peerId.toRaftNodeId()
            // گام ۱ (§4.1): افزودن به‌عنوان Non-Voter (Learner)
            if (!node.clusterConfig.isMember(targetNodeId)) {
                if (!admission.addNonVoterProposed && node.canAcceptMembershipChangeNow()) {
                    val res = coord.governance.admitJoinerAsNonVoter(
                        nodeId = targetNodeId,
                        actionId = ActionId("add-learner-${activeRoomId?.value}-${peerId.value}")
                    )
                    if (res is MembershipChangeResult.Accepted) {
                        admission.addNonVoterProposed = true
                    }
                }
                continue
            }
            // گام ۲ (§4.1): ارتقا به Voter فقط پس از همگام‌سازی کامل Learner
            if (node.clusterConfig.isNonVoter(targetNodeId)) {
                if (!admission.promoteProposed &&
                    node.canAcceptMembershipChangeNow() &&
                    node.isLearnerCaughtUp(targetNodeId)
                ) {
                    val res = coord.governance.promoteCaughtUpJoinerToVoter(
                        nodeId = targetNodeId,
                        actionId = ActionId("promote-voter-${activeRoomId?.value}-${peerId.value}")
                    )
                    if (res is MembershipChangeResult.Accepted) {
                        admission.promoteProposed = true
                    }
                }
                continue
            }
            // گام ۳: ثبت عضویت در حاکمیت اتاق (`JoinRoom`)
            if (admission.playerId !in room.participants) {
                if (!admission.joinRoomProposed) {
                    val res = coord.governance.joinRoom(
                        actionId = admission.joinActionId,
                        playerId = admission.playerId,
                        nodeId = targetNodeId,
                        displayName = admission.displayName
                    )
                    if (res is ProposalResult.Accepted) {
                        admission.joinRoomProposed = true
                    }
                }
            } else {
                completed += peerId
            }
        }
        completed.forEach { pendingAdmissions.remove(it) }
    }

    private fun maybeResendJoinClusterRequestOnActor() {
        if (!joiningAsGuest) return
        val room = stateMachine?.roomState
        if (room != null && localPlayerId in room.participants) return
        val now = clock.nowMs()
        if (now - lastJoinRequestSentAtMs < 150L) return
        val targetPeer = joinTargetHostPeerId ?: securityManager.verifiedPeerConnections().keys.firstOrNull() ?: return
        if (!securityManager.isPeerVerifiedAndConnected(targetPeer)) return
        sendJoinClusterRequestToPeer(targetPeer)
    }

    private fun sendJoinClusterRequestToPeer(targetPeer: PeerId) {
        val actionId = joinRequestActionId ?: return
        val roomId = activeRoomId ?: return
        val ep = listeningEndpoint
        lastJoinRequestSentAtMs = clock.nowMs()
        val bindingSig = HpkeKeyBindingAuth.signBinding(
            identityHandle = localIdentityHandle,
            roomId = roomId,
            hpkePublicKey = localHpkePublicKey
        )
        sendEncryptedToPeer(
            targetPeer,
            EncryptedSessionMessage.JoinClusterRequest(
                actionId = actionId,
                playerId = localPlayerId,
                peerId = localPeerId,
                displayName = localDisplayName,
                listeningHost = ep?.advertisedHost ?: "127.0.0.1",
                listeningPort = ep?.port ?: 0,
                hpkePublicKeysetBytes = localHpkePublicKey.keysetBytes,
                hpkeKeyBindingSignature = bindingSig,
                avatarToken = localAvatarToken
            )
        )
    }

    private fun verifyAndRegisterPeerHpkeKeyOnActor(
        senderPeerId: PeerId,
        hpkePublicKeysetBytes: ByteArray,
        hpkeKeyBindingSignature: ByteArray
    ) {
        if (hpkePublicKeysetBytes.isEmpty()) return
        val roomId = activeRoomId ?: return
        val trustRecord = trustStore.getRecord(senderPeerId)
        if (trustRecord == null || trustRecord.status != PeerVerificationStatus.VERIFIED) {
            extraSecurityRejectionsCount += 1L
            return
        }
        val validatedKey = PrivatePayloadSealer.validatePublicKeysetBytes(hpkePublicKeysetBytes).getOrElse {
            extraSecurityRejectionsCount += 1L
            return
        }
        val sigOk = HpkeKeyBindingAuth.verifyBinding(
            pinnedIdentity = trustRecord.pinnedIdentity,
            roomId = roomId,
            hpkePublicKey = validatedKey,
            signature = hpkeKeyBindingSignature
        )
        if (!sigOk) {
            extraSecurityRejectionsCount += 1L
            return
        }
        verifiedHpkePublicKeys[PlayerId(senderPeerId.value)] = validatedKey
    }

    private fun flushPendingForwardsOnActor() {
        if (pendingForwards.isEmpty()) return
        val node = raftNode ?: return
        val now = clock.nowMs()

        if (node.role == RaftRole.LEADER) {
            val done = mutableListOf<ActionId>()
            for ((actionId, pending) in pendingForwards) {
                if (node.proposeCommand(actionId, pending.envelope) is ProposalResult.Accepted) {
                    done += actionId
                }
            }
            done.forEach { pendingForwards.remove(it) }
            return
        }

        val leaderNodeId = node.leaderId ?: return
        val leaderPeerId = PeerId(leaderNodeId.value)
        if (!securityManager.isPeerVerifiedAndConnected(leaderPeerId)) return

        val done = mutableListOf<ActionId>()
        for ((actionId, pending) in pendingForwards) {
            if (node.stateMachine.isActionApplied(actionId)) {
                done += actionId
                continue
            }
            if (now - pending.lastSentAtMs >= 160L) {
                pending.lastSentAtMs = now
                sendEncryptedToPeer(
                    leaderPeerId,
                    EncryptedSessionMessage.ClientActionForward(actionId, pending.envelope)
                )
            }
        }
        done.forEach { pendingForwards.remove(it) }
    }

    private fun maybeGossipPeerDirectoryOnActor(node: RaftNode, force: Boolean = false) {
        if (node.role != RaftRole.LEADER) return
        val now = clock.nowMs()
        if (!force && now - lastDirectoryGossipAtMs < 600L) return
        lastDirectoryGossipAtMs = now

        val entries = mutableListOf<PeerDirectoryEntry>()
        listeningEndpoint?.let { ep ->
            if (ep.port in 1..65_535) {
                entries += PeerDirectoryEntry(localPeerId, ep.advertisedHost, ep.port)
            }
        }
        for ((pid, addr) in knownPeerEndpoints) {
            entries += PeerDirectoryEntry(pid, addr.host, addr.port)
        }
        if (entries.size < 2) return
        val gossip = EncryptedSessionMessage.PeerDirectoryGossip(entries)
        for (peerId in securityManager.verifiedPeerConnections().keys) {
            sendEncryptedToPeer(peerId, gossip)
        }
    }

    private fun syncDraftLifecycleWithEsmFamilOnActor() {
        val esm = stateMachine?.activeGameStateAs(EsmFamilMatchState::class.java)
        if (esm == null) {
            if (lastObservedRoundIndex != 0) {
                localDraftController.clearDraft()
                lastObservedRoundIndex = 0
                flushedRounds.clear()
            }
            return
        }
        val round = esm.currentRound
        when (esm.phase) {
            EsmFamilRoundPhase.READY_TO_START -> {
                val node = raftNode
                val room = stateMachine?.roomState
                if (node != null && node.role == RaftRole.LEADER && room != null && room.phase == RoomPhase.IN_MATCH) {
                    val startRoundActionId = ActionId(
                        "start-round-${activeRoomId?.value}-m${room.completedMatchCount}-r1"
                    )
                    if (!node.stateMachine.isActionApplied(startRoundActionId) &&
                        startRoundActionId !in pendingForwards
                    ) {
                        val cmd = EsmFamilCommand.StartRound(
                            roundIndex = 1,
                            nowLogicalMs = clock.nowMs()
                        )
                        node.proposeCommand(
                            actionId = startRoundActionId,
                            envelope = EsmFamilBinaryCodec.encodeToEnvelope(cmd)
                        )
                    }
                }
            }
            EsmFamilRoundPhase.WRITING -> {
                if (round != null && round.roundIndex != lastObservedRoundIndex) {
                    lastObservedRoundIndex = round.roundIndex
                    localDraftController.beginRoundDraft(round.roundIndex, esm.config.categories)
                }
            }
            EsmFamilRoundPhase.LOCKED_COLLECTING -> {
                if (round != null && localPlayerId !in round.flushedPlayers && round.roundIndex !in flushedRounds) {
                    flushedRounds += round.roundIndex
                    val frozen = localDraftController.lockForFlush(round.roundIndex)
                        ?: localDraftController.snapshot().entries
                    val flushCmd = EsmFamilCommand.SubmitLockFlushAnswers(
                        playerId = localPlayerId,
                        roundIndex = round.roundIndex,
                        answersSnapshot = frozen,
                        nowLogicalMs = maxOf(round.lastEventLogicalMs + 1L, clock.nowMs())
                    )
                    val actionId = ActionId("flush-${activeRoomId?.value}-r${round.roundIndex}-${localPlayerId.value}")
                    enqueueCommandOnActor(actionId, EsmFamilBinaryCodec.encodeToEnvelope(flushCmd))
                }
            }
            EsmFamilRoundPhase.REVIEW_AND_SCORING -> {
                if (round != null) {
                    localDraftController.markCommittedRevealed(round.roundIndex)
                }
            }
            EsmFamilRoundPhase.ROUND_RESULTS,
            EsmFamilRoundPhase.MATCH_FINISHED -> {
                localDraftController.clearDraft()
            }
            else -> Unit
        }
    }

    private fun localAnchoredRemainingMs(
        instanceKey: String,
        remoteStartedAtMs: Long,
        durationMs: Long,
        nowMs: Long
    ): Long {
        val safeDuration = durationMs.coerceAtLeast(0L)
        val anchorMs = anchoredTimerStartClockMs.getOrPut(instanceKey) {
            if (anchoredTimerStartClockMs.size >= 48) {
                anchoredTimerStartClockMs.keys.firstOrNull()?.let { anchoredTimerStartClockMs.remove(it) }
            }
            if (nowMs >= remoteStartedAtMs && (nowMs - remoteStartedAtMs) <= 250L) {
                remoteStartedAtMs
            } else {
                nowMs
            }
        }
        val elapsed = (nowMs - anchorMs).coerceAtLeast(0L)
        return (safeDuration - elapsed).coerceAtLeast(0L)
    }

    private fun computeSyncedTimersSnapshotOnActor(nowMs: Long): Map<String, Long> {
        val sm = stateMachine ?: return emptyMap()
        val room = sm.roomState
        val result = LinkedHashMap<String, Long>()

        val activeVote = room.activeVote
        if (activeVote != null && activeVote.isOpen) {
            val duration = (activeVote.expiresAtLogicalMs - activeVote.startedAtLogicalMs).coerceAtLeast(0L)
            result[SyncedTimerKeys.EARLY_TERMINATION_VOTE] = localAnchoredRemainingMs(
                instanceKey = "vote:${activeRoomId?.value}:${activeVote.voteId}",
                remoteStartedAtMs = activeVote.startedAtLogicalMs,
                durationMs = duration,
                nowMs = nowMs
            )
        } else {
            val lastVote = room.lastCompletedVote
            if (lastVote != null &&
                (lastVote.resolution == com.example.governance.VoteResolution.FAILED_REJECTED ||
                    lastVote.resolution == com.example.governance.VoteResolution.EXPIRED_TIMEOUT)
            ) {
                val cooldownStart = (room.nextEarlyTerminationAllowedAtMs - 30_000L).coerceAtLeast(0L)
                val rem = localAnchoredRemainingMs(
                    instanceKey = "vote_cd:${activeRoomId?.value}:${lastVote.voteId}:${room.nextEarlyTerminationAllowedAtMs}",
                    remoteStartedAtMs = cooldownStart,
                    durationMs = 30_000L,
                    nowMs = nowMs
                )
                if (rem > 0L) {
                    result[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN] = rem
                }
            }
        }

        val esm = currentEsmFamilState()
        val esmRound = esm?.currentRound
        if (esm != null && esmRound != null) {
            if (esm.phase == EsmFamilRoundPhase.WRITING) {
                val limitMs = esm.config.roundTimeLimitMs
                if (limitMs != null) {
                    result[SyncedTimerKeys.ESMFAMIL_ROUND] = localAnchoredRemainingMs(
                        instanceKey = "ef_write:${activeRoomId?.value}:${room.completedMatchCount}:${esmRound.roundIndex}:${esmRound.startedAtLogicalMs}",
                        remoteStartedAtMs = esmRound.startedAtLogicalMs,
                        durationMs = limitMs,
                        nowMs = nowMs
                    )
                }
            } else if (esm.phase == EsmFamilRoundPhase.LOCKED_COLLECTING) {
                val graceDeadline = esmRound.lockFlushDeadlineLogicalMs
                if (graceDeadline != null) {
                    val graceStart = graceDeadline - esm.config.lockFlushGraceMs
                    result[SyncedTimerKeys.ESMFAMIL_LOCK_GRACE] = localAnchoredRemainingMs(
                        instanceKey = "ef_grace:${activeRoomId?.value}:${room.completedMatchCount}:${esmRound.roundIndex}:$graceDeadline",
                        remoteStartedAtMs = graceStart,
                        durationMs = esm.config.lockFlushGraceMs,
                        nowMs = nowMs
                    )
                }
            }
        }

        val db = currentDotsAndBoxesState()
        if (db != null && db.phase == DotsAndBoxesPhase.PLAYING) {
            val turnLimitMs = db.config.turnTimeLimitMs
            val startedMs = db.turnStartedAtLogicalMs
            if (turnLimitMs != null && startedMs != null) {
                result[SyncedTimerKeys.DOTS_AND_BOXES_TURN] = localAnchoredRemainingMs(
                    instanceKey = "db:${activeRoomId?.value}:${room.completedMatchCount}:${db.turnSequenceNumber}:$startedMs",
                    remoteStartedAtMs = startedMs,
                    durationMs = turnLimitMs,
                    nowMs = nowMs
                )
            }
        }

        val mensch = currentMenschState()
        if (mensch != null && mensch.phase != MenschPhase.MATCH_OVER) {
            val turnLimitMs = mensch.config.turnTimeLimitMs
            val startedMs = mensch.turnStartedAtLogicalMs
            if (turnLimitMs != null && startedMs != null) {
                result[SyncedTimerKeys.MENSCH_TURN] = localAnchoredRemainingMs(
                    instanceKey = "mensch:${activeRoomId?.value}:${room.completedMatchCount}:${mensch.turnSequenceNumber}:$startedMs",
                    remoteStartedAtMs = startedMs,
                    durationMs = turnLimitMs,
                    nowMs = nowMs
                )
            }
        }

        val spy = currentSpyState()
        val spyRound = spy?.currentRound
        if (spy != null && spyRound != null) {
            if (spy.phase == SpyRoundPhase.DISCUSSION && !spyRound.awaitingReveal) {
                val resumed = spyRound.discussionResumedAtLogicalMs
                if (resumed != null) {
                    result[SyncedTimerKeys.SPY_DISCUSSION] = localAnchoredRemainingMs(
                        instanceKey = "spy_disc:${spy.matchId}:${spyRound.roundIndex}:$resumed:${spyRound.discussionRemainingMs}",
                        remoteStartedAtMs = resumed,
                        durationMs = spyRound.discussionRemainingMs,
                        nowMs = nowMs
                    )
                } else {
                    result[SyncedTimerKeys.SPY_DISCUSSION] = spyRound.discussionRemainingMs
                }
            }
            val spyVote = spyRound.activeVote
            if ((spy.phase == SpyRoundPhase.VOTING || spy.phase == SpyRoundPhase.FINAL_VOTING) && spyVote != null) {
                val duration = (spyVote.expiresAtLogicalMs - spyVote.startedAtLogicalMs).coerceAtLeast(0L)
                result[SyncedTimerKeys.SPY_VOTE] = localAnchoredRemainingMs(
                    instanceKey = "spy_vote:${spy.matchId}:${spyRound.roundIndex}:${spyVote.voteSeq}",
                    remoteStartedAtMs = spyVote.startedAtLogicalMs,
                    durationMs = duration,
                    nowMs = nowMs
                )
            }
        }

        val cn = currentCodenamesState()
        val cnTimerMs = cn?.config?.turnTimerMs
        val cnStarted = cn?.turnPhaseStartedAtLogicalMs
        if (cn != null &&
            cnTimerMs != null &&
            cnStarted != null &&
            (cn.phase == CodenamesPhase.SPYMASTER_CLUE || cn.phase == CodenamesPhase.OPERATIVE_GUESS)
        ) {
            result[SyncedTimerKeys.CODENAMES_TURN] = localAnchoredRemainingMs(
                instanceKey = "cn:${cn.matchId}:${cn.turnCounter}:${cn.phase}:$cnStarted",
                remoteStartedAtMs = cnStarted,
                durationMs = cnTimerMs,
                nowMs = nowMs
            )
        }

        val uno = currentUnoState()
        val unoTimerMs = uno?.config?.turnTimerMs
        if (uno != null &&
            unoTimerMs != null &&
            (uno.phase == UnoPhase.OPENING_WILD_COLOR || uno.phase == UnoPhase.PLAYING)
        ) {
            result[SyncedTimerKeys.UNO_TURN] = localAnchoredRemainingMs(
                instanceKey = "uno:${uno.matchId}:${uno.roundIndex}:${uno.turnCounter}:${uno.phase}:${uno.turnStartedAtLogicalMs}",
                remoteStartedAtMs = uno.turnStartedAtLogicalMs,
                durationMs = unoTimerMs,
                nowMs = nowMs
            )
        }

        val hk = currentHaftKhabisState()
        val hkTimerMs = hk?.config?.turnTimerMs
        if (hk != null &&
            hkTimerMs != null &&
            (hk.phase == HaftKhabisPhase.OPENING_SUIT_PICK || hk.phase == HaftKhabisPhase.PLAYING)
        ) {
            result[SyncedTimerKeys.HAFT_KHABIS_TURN] = localAnchoredRemainingMs(
                instanceKey = "hk:${hk.matchId}:${hk.roundIndex}:${hk.turnCounter}:${hk.phase}:${hk.turnStartedAtLogicalMs}",
                remoteStartedAtMs = hk.turnStartedAtLogicalMs,
                durationMs = hkTimerMs,
                nowMs = nowMs
            )
        }

        val cb = currentChaharBargState()
        val cbTimerMs = cb?.config?.turnTimerMs
        if (cb != null &&
            cbTimerMs != null &&
            (cb.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE || cb.phase == ChaharBargPhase.PLAYING)
        ) {
            val started = if (cb.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE) {
                cb.phaseStartedAtLogicalMs
            } else {
                cb.turnStartedAtLogicalMs
            }
            result[SyncedTimerKeys.CHAHAR_BARG_TURN] = localAnchoredRemainingMs(
                instanceKey = "cb:${cb.matchId}:${cb.handIndex}:${cb.currentWaveIndex}:${cb.turnCounter}:${cb.phase}:$started",
                remoteStartedAtMs = started,
                durationMs = cbTimerMs,
                nowMs = nowMs
            )
        }

        val hokm = currentHokmState()
        val hokmTimerMs = hokm?.config?.turnTimerMs
        if (hokm != null &&
            hokmTimerMs != null &&
            (hokm.phase == HokmPhase.TRUMP_SELECTION || hokm.phase == HokmPhase.PLAYING)
        ) {
            val started = if (hokm.phase == HokmPhase.TRUMP_SELECTION) {
                hokm.phaseStartedAtLogicalMs
            } else {
                hokm.turnStartedAtLogicalMs
            }
            result[SyncedTimerKeys.HOKM_TURN] = localAnchoredRemainingMs(
                instanceKey = "hokm:${hokm.matchId}:${hokm.handIndex}:${hokm.turnCounter}:${hokm.phase}:$started",
                remoteStartedAtMs = started,
                durationMs = hokmTimerMs,
                nowMs = nowMs
            )
        }

        val kh = currentKhafashiState()
        val khLimitMs = kh?.config?.turnTimerMs
        val khStarted = kh?.turnStartedAtLogicalMs
        if (kh != null &&
            kh.phase == KhafashiPhase.COUNTING &&
            khLimitMs != null &&
            khStarted != null
        ) {
            result[SyncedTimerKeys.KHAFASHI_TURN] = localAnchoredRemainingMs(
                instanceKey = "kh:${kh.matchId}:${kh.completedRunsCount}:${kh.roundAttemptSeq}:${kh.currentStep}:${kh.turnSequenceNumber}:$khStarted",
                remoteStartedAtMs = khStarted,
                durationMs = khLimitMs,
                nowMs = nowMs
            )
        }

        val yg = currentYogiState()
        val ygLimitMs = yg?.config?.poseAdoptTimerMs
        val ygStarted = yg?.phaseStartedAtLogicalMs
        if (yg != null &&
            yg.phase == YogiPhase.POSE_ADOPT &&
            ygLimitMs != null &&
            ygStarted != null
        ) {
            result[SyncedTimerKeys.YOGI_POSE] = localAnchoredRemainingMs(
                instanceKey = "yg:${yg.matchId}:${yg.turnSequenceNumber}:$ygStarted",
                remoteStartedAtMs = ygStarted,
                durationMs = ygLimitMs,
                nowMs = nowMs
            )
        }

        return result
    }

    private fun driveLogicalTimeoutsOnActor(node: RaftNode) {
        if (node.role != RaftRole.LEADER || !node.noOpCommittedInCurrentTerm) return
        val nowMs = clock.nowMs()
        val room = stateMachine?.roomState
        val activeVote = room?.activeVote
        if (activeVote != null && activeVote.isOpen) {
            val voteDurationMs = (activeVote.expiresAtLogicalMs - activeVote.startedAtLogicalMs).coerceAtLeast(0L)
            val voteRemaining = localAnchoredRemainingMs(
                instanceKey = "vote:${activeRoomId?.value}:${activeVote.voteId}",
                remoteStartedAtMs = activeVote.startedAtLogicalMs,
                durationMs = voteDurationMs,
                nowMs = nowMs
            )
            if (voteRemaining == 0L) {
                val timeoutActionId = ActionId("vote-timeout-${activeRoomId?.value}-${activeVote.voteId}")
                if (!node.stateMachine.isActionApplied(timeoutActionId)) {
                    val effectiveNow = maxOf(nowMs, activeVote.expiresAtLogicalMs)
                    node.proposeCommand(
                        actionId = timeoutActionId,
                        envelope = RoomGovernanceCodec.encodeToEnvelope(
                            RoomGovernanceCommand.ResolveEarlyTerminationTimeout(
                                voteId = activeVote.voteId,
                                nowLogicalMs = effectiveNow
                            )
                        )
                    )
                }
            }
        }

        val esm = stateMachine?.activeGameStateAs(EsmFamilMatchState::class.java)
        val round = esm?.currentRound
        if (esm != null && round != null) {
            if (esm.phase == EsmFamilRoundPhase.WRITING) {
                val limitMs = esm.config.roundTimeLimitMs
                if (limitMs != null &&
                    localAnchoredRemainingMs(
                        instanceKey = "ef_write:${activeRoomId?.value}:${room?.completedMatchCount ?: 0}:${round.roundIndex}:${round.startedAtLogicalMs}",
                        remoteStartedAtMs = round.startedAtLogicalMs,
                        durationMs = limitMs,
                        nowMs = nowMs
                    ) == 0L
                ) {
                    val expireActionId = ActionId("round-timer-${activeRoomId?.value}-m${room?.completedMatchCount ?: 0}-r${round.roundIndex}")
                    if (!node.stateMachine.isActionApplied(expireActionId)) {
                        val effectiveNow = maxOf(nowMs, round.startedAtLogicalMs + limitMs)
                        node.proposeCommand(
                            actionId = expireActionId,
                            envelope = EsmFamilBinaryCodec.encodeToEnvelope(
                                EsmFamilCommand.ExpireRoundTimer(
                                    roundIndex = round.roundIndex,
                                    nowLogicalMs = effectiveNow
                                )
                            )
                        )
                    }
                }
            } else if (esm.phase == EsmFamilRoundPhase.LOCKED_COLLECTING) {
                val graceDeadline = round.lockFlushDeadlineLogicalMs
                if (graceDeadline != null &&
                    localAnchoredRemainingMs(
                        instanceKey = "ef_grace:${activeRoomId?.value}:${room?.completedMatchCount ?: 0}:${round.roundIndex}:$graceDeadline",
                        remoteStartedAtMs = graceDeadline - esm.config.lockFlushGraceMs,
                        durationMs = esm.config.lockFlushGraceMs,
                        nowMs = nowMs
                    ) == 0L
                ) {
                    val graceActionId = ActionId("lock-grace-${activeRoomId?.value}-m${room?.completedMatchCount ?: 0}-r${round.roundIndex}")
                    if (!node.stateMachine.isActionApplied(graceActionId)) {
                        val effectiveNow = maxOf(nowMs, graceDeadline)
                        node.proposeCommand(
                            actionId = graceActionId,
                            envelope = EsmFamilBinaryCodec.encodeToEnvelope(
                                EsmFamilCommand.ExpireLockFlushGrace(
                                    roundIndex = round.roundIndex,
                                    nowLogicalMs = effectiveNow
                                )
                            )
                        )
                    }
                }
            }
        }

        val db = stateMachine?.activeGameStateAs(DotsAndBoxesMatchState::class.java)
        if (db != null && db.phase == DotsAndBoxesPhase.PLAYING) {
            val turnLimitMs = db.config.turnTimeLimitMs
            if (turnLimitMs != null) {
                val startedMs = db.turnStartedAtLogicalMs
                val matchNo = room?.completedMatchCount ?: 0
                if (startedMs == null) {
                    val startClockActionId = ActionId("db-clock-${activeRoomId?.value}-m$matchNo")
                    if (!node.stateMachine.isActionApplied(startClockActionId)) {
                        node.proposeCommand(
                            actionId = startClockActionId,
                            envelope = DotsAndBoxesBinaryCodec.encodeToEnvelope(
                                DotsAndBoxesCommand.StartTurnClock(nowLogicalMs = nowMs)
                            )
                        )
                    }
                } else if (
                    localAnchoredRemainingMs(
                        instanceKey = "db:${activeRoomId?.value}:$matchNo:${db.turnSequenceNumber}:$startedMs",
                        remoteStartedAtMs = startedMs,
                        durationMs = turnLimitMs,
                        nowMs = nowMs
                    ) == 0L
                ) {
                    val expireTurnActionId = ActionId("db-timeout-${activeRoomId?.value}-m$matchNo-t${db.turnSequenceNumber}")
                    if (!node.stateMachine.isActionApplied(expireTurnActionId)) {
                        val effectiveNow = maxOf(nowMs, startedMs + turnLimitMs)
                        node.proposeCommand(
                            actionId = expireTurnActionId,
                            envelope = DotsAndBoxesBinaryCodec.encodeToEnvelope(
                                DotsAndBoxesCommand.ExpireTurnTimer(
                                    expectedTurnSeq = db.turnSequenceNumber,
                                    nowLogicalMs = effectiveNow
                                )
                            )
                        )
                    }
                }
            }
        }

        val mensch = stateMachine?.activeGameStateAs(MenschMatchState::class.java)
        if (mensch != null && mensch.phase != MenschPhase.MATCH_OVER) {
            val turnLimitMs = mensch.config.turnTimeLimitMs
            if (turnLimitMs != null) {
                val startedMs = mensch.turnStartedAtLogicalMs
                val matchNo = room?.completedMatchCount ?: 0
                if (startedMs == null) {
                    val startClockActionId = ActionId("mensch-clock-${activeRoomId?.value}-m$matchNo")
                    if (!node.stateMachine.isActionApplied(startClockActionId)) {
                        node.proposeCommand(
                            actionId = startClockActionId,
                            envelope = MenschBinaryCodec.encodeToEnvelope(
                                MenschCommand.StartTurnClock(nowLogicalMs = nowMs)
                            )
                        )
                    }
                } else if (
                    localAnchoredRemainingMs(
                        instanceKey = "mensch:${activeRoomId?.value}:$matchNo:${mensch.turnSequenceNumber}:$startedMs",
                        remoteStartedAtMs = startedMs,
                        durationMs = turnLimitMs,
                        nowMs = nowMs
                    ) == 0L
                ) {
                    val expireTurnActionId = ActionId("mensch-timeout-${activeRoomId?.value}-m$matchNo-t${mensch.turnSequenceNumber}")
                    if (!node.stateMachine.isActionApplied(expireTurnActionId)) {
                        val effectiveNow = maxOf(nowMs, startedMs + turnLimitMs)
                        node.proposeCommand(
                            actionId = expireTurnActionId,
                            envelope = MenschBinaryCodec.encodeToEnvelope(
                                MenschCommand.ExpireTurnTimer(
                                    expectedTurnSeq = mensch.turnSequenceNumber,
                                    nowLogicalMs = effectiveNow
                                )
                            )
                        )
                    }
                }
            }
        }

        val spy = stateMachine?.activeGameStateAs(SpyMatchState::class.java)
        val spyRound = spy?.currentRound
        if (spy != null && spyRound != null) {
            when (spy.phase) {
                SpyRoundPhase.ROLE_REVEAL -> {
                    val graceDuration = (spyRound.roleRevealGraceDeadlineLogicalMs - spyRound.roleRevealStartedAtLogicalMs).coerceAtLeast(0L)
                    if (
                        localAnchoredRemainingMs(
                            instanceKey = "spy_role:${spy.matchId}:${spyRound.roundIndex}:${spyRound.roleRevealStartedAtLogicalMs}",
                            remoteStartedAtMs = spyRound.roleRevealStartedAtLogicalMs,
                            durationMs = graceDuration,
                            nowMs = nowMs
                        ) == 0L
                    ) {
                        val actionId = ActionId("spy-role-grace-${spy.matchId}-r${spyRound.roundIndex}")
                        if (!node.stateMachine.isActionApplied(actionId)) {
                            val effectiveNow = maxOf(nowMs, spyRound.roleRevealGraceDeadlineLogicalMs)
                            node.proposeCommand(
                                actionId = actionId,
                                envelope = SpyBinaryCodec.encodeToEnvelope(
                                    SpyCommand.ExpireRoleRevealGrace(spyRound.roundIndex, effectiveNow)
                                )
                            )
                        }
                    }
                }
                SpyRoundPhase.DISCUSSION -> {
                    val resumedAt = spyRound.discussionResumedAtLogicalMs
                    val discExpired = if (!spyRound.awaitingReveal) {
                        if (resumedAt == null) {
                            spyRound.discussionRemainingMs <= 0L
                        } else {
                            localAnchoredRemainingMs(
                                instanceKey = "spy_disc:${spy.matchId}:${spyRound.roundIndex}:$resumedAt:${spyRound.discussionRemainingMs}",
                                remoteStartedAtMs = resumedAt,
                                durationMs = spyRound.discussionRemainingMs,
                                nowMs = nowMs
                            ) == 0L
                        }
                    } else {
                        false
                    }
                    if (discExpired) {
                        val actionId = ActionId("spy-disc-timeout-${spy.matchId}-r${spyRound.roundIndex}")
                        if (!node.stateMachine.isActionApplied(actionId)) {
                            val baseResumed = resumedAt ?: spyRound.roleRevealStartedAtLogicalMs
                            val effectiveNow = maxOf(nowMs, baseResumed + spyRound.discussionRemainingMs)
                            node.proposeCommand(
                                actionId = actionId,
                                envelope = SpyBinaryCodec.encodeToEnvelope(
                                    SpyCommand.ExpireDiscussionTimer(spyRound.roundIndex, effectiveNow)
                                )
                            )
                        }
                    }
                }
                SpyRoundPhase.VOTING,
                SpyRoundPhase.FINAL_VOTING -> {
                    val activeSpyVote = spyRound.activeVote
                    if (activeSpyVote != null &&
                        !spyRound.awaitingIndictmentResolution &&
                        !spyRound.awaitingReveal &&
                        localAnchoredRemainingMs(
                            instanceKey = "spy_vote:${spy.matchId}:${spyRound.roundIndex}:${activeSpyVote.voteSeq}",
                            remoteStartedAtMs = activeSpyVote.startedAtLogicalMs,
                            durationMs = (activeSpyVote.expiresAtLogicalMs - activeSpyVote.startedAtLogicalMs).coerceAtLeast(0L),
                            nowMs = nowMs
                        ) == 0L
                    ) {
                        val actionId = ActionId("spy-vote-timeout-${spy.matchId}-r${spyRound.roundIndex}-v${activeSpyVote.voteSeq}")
                        if (!node.stateMachine.isActionApplied(actionId)) {
                            val effectiveNow = maxOf(nowMs, activeSpyVote.expiresAtLogicalMs)
                            node.proposeCommand(
                                actionId = actionId,
                                envelope = SpyBinaryCodec.encodeToEnvelope(
                                    SpyCommand.ExpireVoteTimer(spyRound.roundIndex, activeSpyVote.voteSeq, effectiveNow)
                                )
                            )
                        }
                    }
                }
                SpyRoundPhase.SPY_GUESS -> {
                    val deadline = spyRound.spyGuessDeadlineLogicalMs
                    if (!spyRound.awaitingReveal &&
                        deadline != null &&
                        localAnchoredRemainingMs(
                            instanceKey = "spy_guess:${spy.matchId}:${spyRound.roundIndex}:$deadline",
                            remoteStartedAtMs = deadline - spy.config.spyGuessDurationMs,
                            durationMs = spy.config.spyGuessDurationMs,
                            nowMs = nowMs
                        ) == 0L
                    ) {
                        val actionId = ActionId("spy-guess-timeout-${spy.matchId}-r${spyRound.roundIndex}")
                        if (!node.stateMachine.isActionApplied(actionId)) {
                            val effectiveNow = maxOf(nowMs, deadline)
                            node.proposeCommand(
                                actionId = actionId,
                                envelope = SpyBinaryCodec.encodeToEnvelope(
                                    SpyCommand.ExpireSpyGuessTimer(spyRound.roundIndex, effectiveNow)
                                )
                            )
                        }
                    }
                }
                else -> Unit
            }
        }

        val cn = stateMachine?.activeGameStateAs(CodenamesMatchState::class.java)
        val cnTimerMs = cn?.config?.turnTimerMs
        val cnStarted = cn?.turnPhaseStartedAtLogicalMs
        if (cn != null &&
            cnTimerMs != null &&
            cnStarted != null &&
            (cn.phase == CodenamesPhase.SPYMASTER_CLUE || cn.phase == CodenamesPhase.OPERATIVE_GUESS) &&
            localAnchoredRemainingMs(
                instanceKey = "cn:${cn.matchId}:${cn.turnCounter}:${cn.phase}:$cnStarted",
                remoteStartedAtMs = cnStarted,
                durationMs = cnTimerMs,
                nowMs = nowMs
            ) == 0L
        ) {
            val effectiveNow = maxOf(nowMs, cnStarted + cnTimerMs)
            when (cn.phase) {
                CodenamesPhase.SPYMASTER_CLUE -> {
                    val actionId = ActionId("cn-clue-timeout-${cn.matchId}-t${cn.turnCounter}")
                    if (!node.stateMachine.isActionApplied(actionId)) {
                        node.proposeCommand(
                            actionId = actionId,
                            envelope = CodenamesBinaryCodec.encodeToEnvelope(
                                CodenamesCommand.ExpireClueTimer(cn.turnCounter, effectiveNow)
                            )
                        )
                    }
                }
                CodenamesPhase.OPERATIVE_GUESS -> {
                    if (cn.pendingRevealCardIndex == null) {
                        val actionId = ActionId("cn-guess-timeout-${cn.matchId}-t${cn.turnCounter}")
                        if (!node.stateMachine.isActionApplied(actionId)) {
                            node.proposeCommand(
                                actionId = actionId,
                                envelope = CodenamesBinaryCodec.encodeToEnvelope(
                                    CodenamesCommand.ExpireGuessTimer(cn.turnCounter, effectiveNow)
                                )
                            )
                        }
                    }
                }
            }
        }

        unoDriver.driveTurnTimeout(
            uno = stateMachine?.activeGameStateAs(UnoMatchState::class.java),
            isLeaderWithCommittedNoOp = true,
            nowMs = nowMs,
            localAnchoredRemainingMs = ::localAnchoredRemainingMs,
            isActionApplied = node.stateMachine::isActionApplied,
            proposeCommand = node::proposeCommand
        )

        haftKhabisDriver.driveTurnTimeout(
            hk = stateMachine?.activeGameStateAs(HaftKhabisMatchState::class.java),
            isLeaderWithCommittedNoOp = true,
            nowMs = nowMs,
            localAnchoredRemainingMs = ::localAnchoredRemainingMs,
            isActionApplied = node.stateMachine::isActionApplied,
            proposeCommand = node::proposeCommand
        )

        chaharBargDriver.driveTurnTimeout(
            roomId = activeRoomId,
            cb = stateMachine?.activeGameStateAs(ChaharBargMatchState::class.java),
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = hpkeSealerHook,
            isLeaderWithCommittedNoOp = true,
            nowMs = nowMs,
            localAnchoredRemainingMs = ::localAnchoredRemainingMs,
            isActionPendingOrApplied = { actionId ->
                node.stateMachine.isActionApplied(actionId) || actionId in pendingForwards
            },
            proposeCommand = node::proposeCommand
        )

        hokmDriver.driveTurnTimeout(
            roomId = activeRoomId,
            hokm = stateMachine?.activeGameStateAs(HokmMatchState::class.java),
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = hpkeSealerHook,
            isLeaderWithCommittedNoOp = true,
            nowMs = nowMs,
            localAnchoredRemainingMs = ::localAnchoredRemainingMs,
            isActionPendingOrApplied = { actionId ->
                node.stateMachine.isActionApplied(actionId) || actionId in pendingForwards
            },
            proposeCommand = node::proposeCommand
        )

        val kh = stateMachine?.activeGameStateAs(KhafashiMatchState::class.java)
        val khLimitMs = kh?.config?.turnTimerMs
        val khStarted = kh?.turnStartedAtLogicalMs
        if (kh != null &&
            kh.phase == KhafashiPhase.COUNTING &&
            khLimitMs != null &&
            khStarted != null &&
            localAnchoredRemainingMs(
                instanceKey = "kh:${kh.matchId}:${kh.completedRunsCount}:${kh.roundAttemptSeq}:${kh.currentStep}:${kh.turnSequenceNumber}:$khStarted",
                remoteStartedAtMs = khStarted,
                durationMs = khLimitMs,
                nowMs = nowMs
            ) == 0L
        ) {
            val actionId = ActionId(
                "kh-timeout-${kh.matchId}-r${kh.completedRunsCount}-a${kh.roundAttemptSeq}-s${kh.currentStep}-t${kh.turnSequenceNumber}"
            )
            if (!node.stateMachine.isActionApplied(actionId)) {
                val effectiveNow = maxOf(nowMs, khStarted + khLimitMs)
                node.proposeCommand(
                    actionId = actionId,
                    envelope = KhafashiBinaryCodec.encodeToEnvelope(
                        KhafashiCommand.ExpireStepTimer(
                            expectedStep = kh.currentStep,
                            expectedTurnSeq = kh.turnSequenceNumber,
                            nowLogicalMs = effectiveNow
                        )
                    )
                )
            }
        }

        val yg = stateMachine?.activeGameStateAs(YogiMatchState::class.java)
        val ygLimitMs = yg?.config?.poseAdoptTimerMs
        val ygStarted = yg?.phaseStartedAtLogicalMs
        if (yg != null &&
            yg.phase == YogiPhase.POSE_ADOPT &&
            ygLimitMs != null &&
            ygStarted != null &&
            localAnchoredRemainingMs(
                instanceKey = "yg:${yg.matchId}:${yg.turnSequenceNumber}:$ygStarted",
                remoteStartedAtMs = ygStarted,
                durationMs = ygLimitMs,
                nowMs = nowMs
            ) == 0L
        ) {
            val actionId = ActionId("yg-timeout-${yg.matchId}-t${yg.turnSequenceNumber}")
            if (!node.stateMachine.isActionApplied(actionId)) {
                val effectiveNow = maxOf(nowMs, ygStarted + ygLimitMs)
                node.proposeCommand(
                    actionId = actionId,
                    envelope = YogiBinaryCodec.encodeToEnvelope(
                        YogiCommand.ExpirePoseTimer(
                            expectedTurnSeq = yg.turnSequenceNumber,
                            nowLogicalMs = effectiveNow
                        )
                    )
                )
            }
        }
    }

    private fun driveSpyLifecycleOnActor(node: RaftNode) {
        val roomId = activeRoomId ?: return
        val room = stateMachine?.roomState ?: return
        spyDriver.drive(
            roomId = roomId,
            roomPhase = room.phase,
            state = stateMachine?.activeGameStateAs(SpyMatchState::class.java),
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            verifiedHpkePublicKeys = verifiedHpkePublicKeys,
            sealerHook = hpkeSealerHook,
            securityRandom = securityRandom,
            isLeader = node.role == RaftRole.LEADER,
            isLeaderWithCommittedNoOp = node.role == RaftRole.LEADER && node.noOpCommittedInCurrentTerm,
            nowMs = clock.nowMs(),
            isActionPendingOrApplied = { actionId ->
                node.stateMachine.isActionApplied(actionId) || actionId in pendingForwards
            },
            proposeCommand = { actionId, envelope ->
                node.proposeCommand(actionId = actionId, envelope = envelope)
            },
            enqueueCommand = { actionId, envelope -> enqueueCommandOnActor(actionId, envelope) },
            onErrorFa = { lastErrorFa = it }
        )
    }

    private fun driveCodenamesLifecycleOnActor(node: RaftNode) {
        val roomId = activeRoomId ?: return
        val room = stateMachine?.roomState ?: return
        codenamesDriver.drive(
            roomId = roomId,
            roomPhase = room.phase,
            state = stateMachine?.activeGameStateAs(CodenamesMatchState::class.java),
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            verifiedHpkePublicKeys = verifiedHpkePublicKeys,
            sealerHook = hpkeSealerHook,
            securityRandom = securityRandom,
            isLeader = node.role == RaftRole.LEADER,
            isLeaderWithCommittedNoOp = node.role == RaftRole.LEADER && node.noOpCommittedInCurrentTerm,
            nowMs = clock.nowMs(),
            isActionPendingOrApplied = { actionId ->
                node.stateMachine.isActionApplied(actionId) || actionId in pendingForwards
            },
            proposeCommand = { actionId, envelope ->
                node.proposeCommand(actionId = actionId, envelope = envelope)
            },
            enqueueCommand = { actionId, envelope -> enqueueCommandOnActor(actionId, envelope) },
            onErrorFa = { lastErrorFa = it }
        )
    }

    private fun driveUnoLifecycleOnActor(node: RaftNode) {
        val roomId = activeRoomId ?: return
        val room = stateMachine?.roomState ?: return
        unoDriver.drive(
            roomId = roomId,
            roomPhase = room.phase,
            state = stateMachine?.activeGameStateAs(UnoMatchState::class.java),
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            verifiedHpkePublicKeys = verifiedHpkePublicKeys,
            sealerHook = hpkeSealerHook,
            securityRandom = securityRandom,
            isLeader = node.role == RaftRole.LEADER,
            isLeaderWithCommittedNoOp = node.role == RaftRole.LEADER && node.noOpCommittedInCurrentTerm,
            nowMs = clock.nowMs(),
            isActionPendingOrApplied = { actionId ->
                node.stateMachine.isActionApplied(actionId) || actionId in pendingForwards
            },
            proposeCommand = node::proposeCommand,
            enqueueCommand = ::enqueueCommandOnActor,
            onErrorFa = { lastErrorFa = it },
            onBotEmoteEvent = ::maybeTriggerBotEmoteOnActor
        )
    }

    private fun driveHaftKhabisLifecycleOnActor(node: RaftNode) {
        val roomId = activeRoomId ?: return
        val room = stateMachine?.roomState ?: return
        haftKhabisDriver.drive(
            roomId = roomId,
            roomPhase = room.phase,
            state = stateMachine?.activeGameStateAs(HaftKhabisMatchState::class.java),
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            verifiedHpkePublicKeys = verifiedHpkePublicKeys,
            sealerHook = hpkeSealerHook,
            securityRandom = securityRandom,
            isLeader = node.role == RaftRole.LEADER,
            isLeaderWithCommittedNoOp = node.role == RaftRole.LEADER && node.noOpCommittedInCurrentTerm,
            nowMs = clock.nowMs(),
            isActionPendingOrApplied = { actionId ->
                node.stateMachine.isActionApplied(actionId) || actionId in pendingForwards
            },
            proposeCommand = node::proposeCommand,
            enqueueCommand = ::enqueueCommandOnActor,
            onErrorFa = { lastErrorFa = it },
            onBotEmoteEvent = ::maybeTriggerBotEmoteOnActor
        )
    }

    suspend fun sendReaction(emoji: String): Result<Unit> = onActor {
        if (isShutDown.get() || phase != LiveSessionPhase.ACTIVE) {
            return@onActor Result.failure(IllegalStateException("نشست فعال نیست."))
        }
        val clean = emoji.trim()
        if (clean !in RoomSocialLimits.QUICK_REACTIONS) {
            return@onActor Result.failure(IllegalArgumentException("واکنش انتخاب‌شده معتبر نیست."))
        }
        val nowMs = clock.nowMs()
        if (lastOutboundReactionMs != Long.MIN_VALUE &&
            nowMs - lastOutboundReactionMs < RoomSocialLimits.MIN_OUTBOUND_REACTION_INTERVAL_MS
        ) {
            return@onActor Result.failure(IllegalStateException("لطفاً کمی صبر کنید."))
        }
        lastOutboundReactionMs = nowMs
        val msgId = "rx-${localPeerId.value.take(12)}-${socialSeq.incrementAndGet()}"
        val event = EncryptedSessionMessage.RoomSocialEvent(
            messageId = msgId,
            senderPlayerId = localPlayerId,
            kind = RoomSocialKind.REACTION,
            payloadText = clean
        )
        broadcastSocialEventOnActor(event)
        socialManager.recordFloatingReaction(
            id = msgId,
            senderPlayerId = localPlayerId,
            displayName = localDisplayName.ifBlank { "شما" },
            emoji = clean,
            nowMs = nowMs
        )
        publishSnapshot()
        Result.success(Unit)
    }

    suspend fun sendTabletopEmote(emoteId: String): Result<Unit> = onActor {
        if (isShutDown.get() || phase != LiveSessionPhase.ACTIVE) {
            return@onActor Result.failure(IllegalStateException("نشست فعال نیست."))
        }
        val def = TabletopEmotes.findById(emoteId)
            ?: return@onActor Result.failure(IllegalArgumentException("کل‌کل انتخاب‌شده معتبر نیست."))
        val wirePayload = TabletopEmotes.encodeWirePayload(def.id)
            ?: return@onActor Result.failure(IllegalArgumentException("کل‌کل انتخاب‌شده معتبر نیست."))
        val nowMs = clock.nowMs()
        if (lastOutboundEmoteMs != Long.MIN_VALUE &&
            nowMs - lastOutboundEmoteMs < TabletopEmotes.OUTBOUND_COOLDOWN_MS
        ) {
            return@onActor Result.failure(IllegalStateException("ارسال کل‌کل خیلی سریع است؛ لحظه‌ای صبر کنید."))
        }
        lastOutboundEmoteMs = nowMs
        val msgId = "em-${localPeerId.value.take(12)}-${socialSeq.incrementAndGet()}"
        val event = EncryptedSessionMessage.RoomSocialEvent(
            messageId = msgId,
            senderPlayerId = localPlayerId,
            kind = RoomSocialKind.CHAT,
            payloadText = wirePayload
        )
        broadcastSocialEventOnActor(event)
        socialManager.recordTabletopEmote(
            id = msgId,
            senderPlayerId = localPlayerId,
            displayName = localDisplayName.ifBlank { "شما" },
            def = def,
            nowMs = nowMs
        )
        publishSnapshot()
        Result.success(Unit)
    }

    suspend fun sendChatMessage(rawText: String): Result<Unit> = onActor {
        if (isShutDown.get() || phase != LiveSessionPhase.ACTIVE) {
            return@onActor Result.failure(IllegalStateException("نشست فعال نیست."))
        }
        val clean = rawText.trim().take(RoomSocialLimits.MAX_CHAT_TEXT_CHARS)
        if (clean.isEmpty()) {
            return@onActor Result.failure(IllegalArgumentException("متن پیام خالی است."))
        }
        val nowMs = clock.nowMs()
        if (lastOutboundChatMs != Long.MIN_VALUE &&
            nowMs - lastOutboundChatMs < RoomSocialLimits.MIN_OUTBOUND_CHAT_INTERVAL_MS
        ) {
            return@onActor Result.failure(IllegalStateException("ارسال پیام خیلی سریع است؛ لحظه‌ای صبر کنید."))
        }
        lastOutboundChatMs = nowMs
        val msgId = "ch-${localPeerId.value.take(12)}-${socialSeq.incrementAndGet()}"
        val event = EncryptedSessionMessage.RoomSocialEvent(
            messageId = msgId,
            senderPlayerId = localPlayerId,
            kind = RoomSocialKind.CHAT,
            payloadText = clean
        )
        broadcastSocialEventOnActor(event)
        socialManager.recordChatMessage(
            id = msgId,
            senderPlayerId = localPlayerId,
            displayName = localDisplayName.ifBlank { "شما" },
            avatarToken = localAvatarToken,
            text = clean,
            nowMs = nowMs,
            isLocal = true
        )
        publishSnapshot()
        Result.success(Unit)
    }

    private fun recordSeenSocialEventId(messageId: String): Boolean {
        if (!seenSocialEventIds.add(messageId)) return false
        while (seenSocialEventIds.size > MAX_SEEN_SOCIAL_EVENT_IDS) {
            val iterator = seenSocialEventIds.iterator()
            if (!iterator.hasNext()) break
            iterator.next()
            iterator.remove()
        }
        return true
    }

    private fun broadcastSocialEventOnActor(event: EncryptedSessionMessage.RoomSocialEvent) {
        recordSeenSocialEventId(event.messageId)
        for (peerId in securityManager.verifiedPeerConnections().keys) {
            sendEncryptedToPeer(peerId, event)
        }
    }

    private fun handleInboundSocialEventOnActor(
        senderPeerId: PeerId,
        event: EncryptedSessionMessage.RoomSocialEvent
    ) {
        if (event.senderPlayerId.value != senderPeerId.value) return
        if (!recordSeenSocialEventId(event.messageId)) return
        val nowMs = clock.nowMs()
        val displayName = stateMachine?.roomState?.participants?.get(event.senderPlayerId)?.displayName
            ?: peerNames[senderPeerId]
            ?: "بازیکن"
        when (event.kind) {
            RoomSocialKind.REACTION -> {
                val emoji = event.payloadText.trim()
                if (emoji !in RoomSocialLimits.QUICK_REACTIONS) return
                val prev = lastInboundReactionMsByPeer[senderPeerId]
                if (prev != null && nowMs - prev < RoomSocialLimits.MIN_INBOUND_REACTION_INTERVAL_MS) return
                lastInboundReactionMsByPeer[senderPeerId] = nowMs
                socialManager.recordFloatingReaction(
                    id = event.messageId,
                    senderPlayerId = event.senderPlayerId,
                    displayName = displayName,
                    emoji = emoji,
                    nowMs = nowMs
                )
            }
            RoomSocialKind.CHAT -> {
                val emoteDef = TabletopEmotes.parseWirePayload(event.payloadText)
                if (emoteDef != null) {
                    val prevEmote = lastInboundEmoteMsByPeer[senderPeerId]
                    if (prevEmote != null && nowMs - prevEmote < TabletopEmotes.INBOUND_PEER_COOLDOWN_MS) return
                    lastInboundEmoteMsByPeer[senderPeerId] = nowMs
                    socialManager.recordTabletopEmote(
                        id = event.messageId,
                        senderPlayerId = event.senderPlayerId,
                        displayName = displayName,
                        def = emoteDef,
                        nowMs = nowMs
                    )
                    return
                }
                if (TabletopEmotes.isEmotePayload(event.payloadText)) return
                val text = event.payloadText.trim().take(RoomSocialLimits.MAX_CHAT_TEXT_CHARS)
                if (text.isEmpty()) return
                val prev = lastInboundChatMsByPeer[senderPeerId]
                if (prev != null && nowMs - prev < RoomSocialLimits.MIN_INBOUND_CHAT_INTERVAL_MS) return
                lastInboundChatMsByPeer[senderPeerId] = nowMs
                socialManager.recordChatMessage(
                    id = event.messageId,
                    senderPlayerId = event.senderPlayerId,
                    displayName = displayName,
                    avatarToken = peerAvatarTokens[event.senderPlayerId].orEmpty(),
                    text = text,
                    nowMs = nowMs,
                    isLocal = false
                )
            }
        }
    }

    private fun maybeTriggerBotEmoteOnActor(
        eventKey: String,
        botPlayerId: PlayerId,
        candidateEmoteIds: List<String>,
        nowMs: Long
    ) {
        val def = botCoordinator.selectBotEmoteIfAllowed(
            eventKey = eventKey,
            botPlayerId = botPlayerId,
            candidateEmoteIds = candidateEmoteIds,
            nowMs = nowMs
        ) ?: return
        val botName = botCoordinator.resolveBotDisplayName(
            roomDisplayName = stateMachine?.roomState?.participants?.get(botPlayerId)?.displayName,
            botPlayerId = botPlayerId
        )
        socialManager.recordTabletopEmote(
            id = "bot-em-${botPlayerId.value}-${socialSeq.incrementAndGet()}",
            senderPlayerId = botPlayerId,
            displayName = botName,
            def = def,
            nowMs = nowMs
        )
    }

    private fun sendEncryptedToPeer(peerId: PeerId, message: EncryptedSessionMessage) {
        val sealed = securityManager.sealForPeer(peerId, message) ?: return
        val (connId, wireBytes) = sealed
        actorScope.launch {
            transport.sendFrame(connId, wireBytes)
        }
    }

    private fun currentEsmFamilState(): EsmFamilMatchState? {
        val sm = stateMachine ?: return null
        return if (sm.activeGameId != null) {
            sm.activeGameStateAs(EsmFamilMatchState::class.java)
        } else {
            sm.lastCompletedGameStateAs(EsmFamilMatchState::class.java)
        }
    }

    private fun currentDotsAndBoxesState(): DotsAndBoxesMatchState? {
        val sm = stateMachine ?: return null
        return if (sm.activeGameId != null) {
            sm.activeGameStateAs(DotsAndBoxesMatchState::class.java)
        } else {
            sm.lastCompletedGameStateAs(DotsAndBoxesMatchState::class.java)
        }
    }

    private fun currentSpyState(): SpyMatchState? {
        val sm = stateMachine ?: return null
        return if (sm.activeGameId != null) {
            sm.activeGameStateAs(SpyMatchState::class.java)
        } else {
            sm.lastCompletedGameStateAs(SpyMatchState::class.java)
        }
    }

    private fun currentCodenamesState(): CodenamesMatchState? {
        val sm = stateMachine ?: return null
        return if (sm.activeGameId != null) {
            sm.activeGameStateAs(CodenamesMatchState::class.java)
        } else {
            sm.lastCompletedGameStateAs(CodenamesMatchState::class.java)
        }
    }

    private fun currentUnoState(): UnoMatchState? {
        val sm = stateMachine ?: return null
        return if (sm.activeGameId != null) {
            sm.activeGameStateAs(UnoMatchState::class.java)
        } else {
            sm.lastCompletedGameStateAs(UnoMatchState::class.java)
        }
    }

    private fun driveDotsAndBoxesLifecycleOnActor(node: RaftNode) {
        val roomId = activeRoomId ?: return
        val room = stateMachine?.roomState ?: return
        dotsAndBoxesDriver.drive(
            roomId = roomId,
            roomPhase = room.phase,
            completedMatchCount = room.completedMatchCount,
            state = stateMachine?.activeGameStateAs(DotsAndBoxesMatchState::class.java),
            isLeaderWithCommittedNoOp = node.role == RaftRole.LEADER && node.noOpCommittedInCurrentTerm,
            nowMs = clock.nowMs(),
            isActionPendingOrApplied = { actionId ->
                node.stateMachine.isActionApplied(actionId) || actionId in pendingForwards
            },
            enqueueCommand = ::enqueueCommandOnActor,
            onBotEmoteEvent = ::maybeTriggerBotEmoteOnActor
        )
    }

    private fun driveChaharBargLifecycleOnActor(node: RaftNode) {
        val roomId = activeRoomId ?: return
        val room = stateMachine?.roomState ?: return
        chaharBargDriver.drive(
            roomId = roomId,
            roomPhase = room.phase,
            state = stateMachine?.activeGameStateAs(ChaharBargMatchState::class.java),
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            verifiedHpkePublicKeys = verifiedHpkePublicKeys,
            sealerHook = hpkeSealerHook,
            securityRandom = securityRandom,
            isLeader = node.role == RaftRole.LEADER,
            isLeaderWithCommittedNoOp = node.role == RaftRole.LEADER && node.noOpCommittedInCurrentTerm,
            nowMs = clock.nowMs(),
            isActionPendingOrApplied = { actionId ->
                node.stateMachine.isActionApplied(actionId) || actionId in pendingForwards
            },
            proposeCommand = node::proposeCommand,
            enqueueCommand = ::enqueueCommandOnActor,
            onErrorFa = { lastErrorFa = it },
            onBotEmoteEvent = ::maybeTriggerBotEmoteOnActor
        )
    }

    private fun driveHokmLifecycleOnActor(node: RaftNode) {
        val roomId = activeRoomId ?: return
        val room = stateMachine?.roomState ?: return
        hokmDriver.drive(
            roomId = roomId,
            roomPhase = room.phase,
            state = stateMachine?.activeGameStateAs(HokmMatchState::class.java),
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            verifiedHpkePublicKeys = verifiedHpkePublicKeys,
            sealerHook = hpkeSealerHook,
            securityRandom = securityRandom,
            isLeader = node.role == RaftRole.LEADER,
            isLeaderWithCommittedNoOp = node.role == RaftRole.LEADER && node.noOpCommittedInCurrentTerm,
            nowMs = clock.nowMs(),
            isActionPendingOrApplied = { actionId ->
                node.stateMachine.isActionApplied(actionId) || actionId in pendingForwards
            },
            proposeCommand = node::proposeCommand,
            enqueueCommand = ::enqueueCommandOnActor,
            onErrorFa = { lastErrorFa = it },
            onBotEmoteEvent = ::maybeTriggerBotEmoteOnActor
        )
    }

    private fun driveBotLobbyAndGovernanceOnActor(node: RaftNode) {
        val roomId = activeRoomId ?: return
        val room = stateMachine?.roomState ?: return
        if (room.phase == RoomPhase.UNINITIALIZED || room.phase == RoomPhase.CLOSED) return

        val nowMs = clock.nowMs()
        // همگام‌سازی آواتار و کلید HPKE ربات‌های حاضر در اتاق
        val botsInRoom = room.activeParticipants.filter { BotPlayerCatalog.isBotPlayerId(it.playerId) }
        for (botParticipant in botsInRoom) {
            BotPlayerCatalog.avatarTokenFor(botParticipant.playerId)?.let { token ->
                peerAvatarTokens.putIfAbsent(botParticipant.playerId, token)
            }
            if (node.role == RaftRole.LEADER) {
                verifiedHpkePublicKeys[botParticipant.playerId] = localHpkePublicKey
            }
        }

        if (node.role != RaftRole.LEADER || !node.noOpCommittedInCurrentTerm) return

        // افزودن خودکار ربات‌ها در حالت بازی تک‌نفره
        val solo = pendingSoloSetup
        if (solo != null && !solo.autoStarted && room.phase == RoomPhase.LOBBY) {
            if (botsInRoom.size < solo.targetBotCount) {
                val nextBot = BotPlayerCatalog.nextAvailableBot(room.participants.keys)
                if (nextBot != null) {
                    val key = "solo-join:${nextBot.playerId.value}"
                    if (nowMs - (lastBotGovProposedMs[key] ?: 0L) >= 500L) {
                        peerAvatarTokens[nextBot.playerId] = nextBot.avatarToken
                        verifiedHpkePublicKeys[nextBot.playerId] = localHpkePublicKey
                        val joinId = nextActionId("solo-bot-join")
                        lastBotGovProposedMs[key] = nowMs
                        enqueueCommandOnActor(
                            joinId,
                            RoomGovernanceCodec.encodeToEnvelope(
                                RoomGovernanceCommand.JoinRoom(
                                    playerId = nextBot.playerId,
                                    nodeId = nextBot.nodeId,
                                    displayName = nextBot.displayNameFa
                                )
                            )
                        )
                        return
                    }
                }
            }
        }

        // آماده نگه‌داشتن خودکار ربات‌ها در لابی
        if (room.phase == RoomPhase.LOBBY) {
            for (botParticipant in botsInRoom) {
                if (!botParticipant.isReady) {
                    val key = "ready:${botParticipant.playerId.value}"
                    if (nowMs - (lastBotGovProposedMs[key] ?: 0L) >= 500L) {
                        val readyId = nextActionId("bot-ready")
                        lastBotGovProposedMs[key] = nowMs
                        enqueueCommandOnActor(
                            readyId,
                            RoomGovernanceCodec.encodeToEnvelope(
                                RoomGovernanceCommand.SetPlayerReady(
                                    playerId = botParticipant.playerId,
                                    ready = true
                                )
                            )
                        )
                        return
                    }
                }
            }

            if (solo != null && !solo.autoStarted && room.activeParticipants.size >= 1 + solo.targetBotCount) {
                val localParticipant = room.participants[localPlayerId]
                if (localParticipant != null && localParticipant.isActive && !localParticipant.isReady) {
                    val key = "solo-self-ready:${room.completedMatchCount}"
                    if (nowMs - (lastBotGovProposedMs[key] ?: 0L) >= 500L) {
                        lastBotGovProposedMs[key] = nowMs
                        enqueueCommandOnActor(
                            nextActionId("solo-self-ready"),
                            RoomGovernanceCodec.encodeToEnvelope(
                                RoomGovernanceCommand.SetPlayerReady(
                                    playerId = localPlayerId,
                                    ready = true
                                )
                            )
                        )
                        return
                    }
                }
                if (room.readyLockState == ReadyLockState.LOCKED && room.activeParticipants.all { it.isReady }) {
                    val key = "solo-start:${room.completedMatchCount}"
                    if (nowMs - (lastBotGovProposedMs[key] ?: 0L) >= 500L) {
                        lastBotGovProposedMs[key] = nowMs
                        enqueueCommandOnActor(
                            nextActionId("solo-start"),
                            RoomGovernanceCodec.encodeToEnvelope(
                                RoomGovernanceCommand.StartMatch(actorPlayerId = localPlayerId)
                            )
                        )
                        solo.autoStarted = true
                    }
                }
            }
        }

        // همراهی ربات‌ها در رأی‌گیری پایان زودهنگام (در صورت باز شدن رأی‌گیری)
        val openVote = room.activeVote?.takeIf { it.isOpen }
        if (room.phase == RoomPhase.IN_MATCH && openVote != null) {
            for (botParticipant in botsInRoom) {
                if (botParticipant.playerId in openVote.eligibleVoters &&
                    botParticipant.playerId !in openVote.votes
                ) {
                    val voteActionId = ActionId("bot-vote-${openVote.voteId}-${botParticipant.playerId.value}")
                    if (!node.stateMachine.isActionApplied(voteActionId) && voteActionId !in pendingForwards) {
                        enqueueCommandOnActor(
                            voteActionId,
                            RoomGovernanceCodec.encodeToEnvelope(
                                RoomGovernanceCommand.CastEarlyTerminationVote(
                                    voteId = openVote.voteId,
                                    voterPlayerId = botParticipant.playerId,
                                    approve = true,
                                    nowLogicalMs = nowMs
                                )
                            )
                        )
                    }
                }
            }
        }
    }

    private fun currentHaftKhabisState(): HaftKhabisMatchState? {
        val sm = stateMachine ?: return null
        return if (sm.activeGameId != null) {
            sm.activeGameStateAs(HaftKhabisMatchState::class.java)
        } else {
            sm.lastCompletedGameStateAs(HaftKhabisMatchState::class.java)
        }
    }

    private fun currentChaharBargState(): ChaharBargMatchState? {
        val sm = stateMachine ?: return null
        return if (sm.activeGameId != null) {
            sm.activeGameStateAs(ChaharBargMatchState::class.java)
        } else {
            sm.lastCompletedGameStateAs(ChaharBargMatchState::class.java)
        }
    }

    private fun driveMenschLifecycleOnActor(node: RaftNode) {
        val roomId = activeRoomId ?: return
        val room = stateMachine?.roomState ?: return
        menschDriver.drive(
            roomId = roomId,
            roomPhase = room.phase,
            completedMatchCount = room.completedMatchCount,
            state = stateMachine?.activeGameStateAs(MenschMatchState::class.java),
            isLeaderWithCommittedNoOp = node.role == RaftRole.LEADER && node.noOpCommittedInCurrentTerm,
            nowMs = clock.nowMs(),
            isActionPendingOrApplied = { actionId ->
                node.stateMachine.isActionApplied(actionId) || actionId in pendingForwards
            },
            enqueueCommand = ::enqueueCommandOnActor,
            onBotEmoteEvent = ::maybeTriggerBotEmoteOnActor
        )
    }

    private fun currentHokmState(): HokmMatchState? {
        val sm = stateMachine ?: return null
        return if (sm.activeGameId != null) {
            sm.activeGameStateAs(HokmMatchState::class.java)
        } else {
            sm.lastCompletedGameStateAs(HokmMatchState::class.java)
        }
    }

    private fun currentKhafashiState(): KhafashiMatchState? {
        val sm = stateMachine ?: return null
        return if (sm.activeGameId != null) {
            sm.activeGameStateAs(KhafashiMatchState::class.java)
        } else {
            sm.lastCompletedGameStateAs(KhafashiMatchState::class.java)
        }
    }

    private fun currentYogiState(): YogiMatchState? {
        val sm = stateMachine ?: return null
        return if (sm.activeGameId != null) {
            sm.activeGameStateAs(YogiMatchState::class.java)
        } else {
            sm.lastCompletedGameStateAs(YogiMatchState::class.java)
        }
    }

    private fun currentMenschState(): MenschMatchState? {
        val sm = stateMachine ?: return null
        return if (sm.activeGameId != null) {
            sm.activeGameStateAs(MenschMatchState::class.java)
        } else {
            sm.lastCompletedGameStateAs(MenschMatchState::class.java)
        }
    }

    private fun nextActionId(prefix: String): ActionId =
        ActionId("$prefix-${localPeerId.value.take(20)}-${actionSeq.incrementAndGet()}")

    private fun publishSnapshot() {
        _uiState.value = buildUiSnapshot()
    }

    private fun buildUiSnapshot(): LiveSessionUiSnapshot {
        val nowMs = clock.nowMs()
        return SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                phase = phase,
                transportKind = transport.kind,
                roomId = activeRoomId,
                localPeerId = localPeerId,
                localPlayerId = localPlayerId,
                localDisplayName = localDisplayName,
                localAvatarToken = localAvatarToken,
                participantAvatars = peerAvatarTokens.toMap(),
                chatMessages = socialManager.chatMessages(),
                activeReactions = socialManager.activeReactions(),
                activeEmotes = socialManager.activeEmotes(),
                listeningEndpoint = listeningEndpoint,
                compactJoinCode = compactJoinCode,
                discoveredRooms = discoveredRoomsMap.values.toList(),
                rawPendingSasVerifications = securityManager.pendingSasVerifications(),
                peerNames = peerNames.toMap(),
                verifiedPeerConnections = securityManager.verifiedPeerConnections(),
                knownPeerEndpoints = knownPeerEndpoints.toMap(),
                roomState = stateMachine?.roomState ?: RoomState(),
                activeGameId = stateMachine?.activeGameId,
                activeEsmFamilState = currentEsmFamilState(),
                activeDotsAndBoxesState = currentDotsAndBoxesState(),
                activeSpyState = currentSpyState(),
                localSpyRoleCard = spyDriver.localRoleCard(),
                activeCodenamesState = currentCodenamesState(),
                localCodenamesKeycard = codenamesDriver.localKeycard(),
                activeUnoState = currentUnoState(),
                localUnoHand = unoDriver.localHand(),
                activeHaftKhabisState = currentHaftKhabisState(),
                localHaftKhabisHand = haftKhabisDriver.localHand(),
                activeChaharBargState = currentChaharBargState(),
                localChaharBargHand = chaharBargDriver.localHand(),
                activeHokmState = currentHokmState(),
                localHokmHand = hokmDriver.localHand(),
                activeKhafashiState = currentKhafashiState(),
                activeYogiState = currentYogiState(),
                activeMenschState = currentMenschState(),
                verifiedHpkeKeyCount = verifiedHpkePublicKeys.size,
                localDraftSnapshot = localDraftController.snapshot(),
                technicalRaftLeaderId = raftNode?.leaderId,
                localRaftRole = raftNode?.role,
                lastErrorFa = lastErrorFa,
                lastSecurityAlert = lastSecurityAlert,
                currentMonotonicMs = nowMs,
                syncedTimerRemainingMsByKey = computeSyncedTimersSnapshotOnActor(nowMs),
                securityManagerRejectionsCount = securityManager.securityRejectionsCount,
                extraSecurityRejectionsCount = extraSecurityRejectionsCount,
                successfulReconnectionsCount = successfulReconnections
            )
        )
    }

    private suspend fun <T> onActor(block: suspend () -> T): T =
        onActorInternal(allowDuringShutdown = false, block = block)

    private suspend fun <T> onActorForShutdown(block: suspend () -> T): T =
        onActorInternal(allowDuringShutdown = true, block = block)

    private suspend fun <T> onActorInternal(
        allowDuringShutdown: Boolean,
        block: suspend () -> T
    ): T {
        if ((!allowDuringShutdown && isShutDown.get()) || !actorScope.isActive) {
            throw CancellationException("LiveSessionRuntimeController actor is shut down")
        }
        val deferred = CompletableDeferred<T>()
        val job = actorScope.launch {
            if (!allowDuringShutdown && isShutDown.get()) {
                deferred.completeExceptionally(
                    CancellationException("LiveSessionRuntimeController actor is shut down")
                )
                return@launch
            }
            try {
                deferred.complete(block())
            } catch (t: Throwable) {
                deferred.completeExceptionally(t)
            }
        }
        job.invokeOnCompletion { cause ->
            if (!deferred.isCompleted) {
                deferred.completeExceptionally(
                    cause ?: CancellationException("LiveSessionRuntimeController actor cancelled")
                )
            }
        }
        return deferred.await()
    }

    private companion object {
        const val MAX_SEEN_SOCIAL_EVENT_IDS = 256
    }
}
