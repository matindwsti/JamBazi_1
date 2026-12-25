package com.example.transport.relay

import com.example.transport.ListeningEndpoint
import com.example.transport.LocalPeerTransport
import com.example.transport.PeerEndpointAddress
import com.example.transport.RoomAdvertisement
import com.example.transport.TransportConnectionId
import com.example.transport.TransportEvent
import com.example.transport.TransportKind
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.net.SocketFactory
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * لایه انتقال آنلاین بدون دانش (`ONLINE_RELAY`) منطبق با قرارداد [LocalPeerTransport].
 *
 * پیام‌های رمزنگاری‌شده `Ed25519 / X25519 / SAS / AEAD JBS1 / HPKE / Raft` را
 * به‌صورت قاب‌های باینری مبهم (`ByteArray`) از طریق [JamBaziRelayServer] جابه‌جا می‌کند
 * و به لایه امنیتی و بازی‌ها این امکان را می‌دهد که بدون هیچ تغییری روی اینترنت نیز کار کنند.
 */
class OnlineRelayPeerTransport(
    private val config: RelayEndpointConfig,
    private val preferredRoomCode: String = "",
    private val maxPeersPerRoom: Int = RelayProtocolCodec.DEFAULT_MAX_PEERS,
    private val socketFactoryOverride: SocketFactory? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : LocalPeerTransport {

    override val kind: TransportKind = TransportKind.ONLINE_RELAY

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val eventBus = MutableSharedFlow<TransportEvent>(
        replay = 0,
        extraBufferCapacity = 512
    )
    override val events: Flow<TransportEvent> = eventBus.asSharedFlow()

    private val lifecycleMutex = Mutex()
    private val writeMutex = Mutex()
    private val isShutdown = AtomicBoolean(false)
    private val pingNonce = AtomicLong(1L)

    @Volatile
    private var relaySocket: Socket? = null

    @Volatile
    private var relayOutput: DataOutputStream? = null

    @Volatile
    private var readerJob: Job? = null

    @Volatile
    private var heartbeatJob: Job? = null

    @Volatile
    private var isHostMode: Boolean = false

    @Volatile
    private var activeRoomCode: String? = null

    @Volatile
    private var hostGuestConnId: TransportConnectionId? = null

    private val slotToConnId = ConcurrentHashMap<Int, TransportConnectionId>()
    private val connIdToSlot = ConcurrentHashMap<TransportConnectionId, Int>()

    fun currentRoomCode(): String? = activeRoomCode

    override suspend fun startServer(roomAdvertisement: RoomAdvertisement?): Result<ListeningEndpoint> =
        lifecycleMutex.withLock {
            if (isShutdown.get()) {
                return@withLock Result.failure(IllegalStateException("OnlineRelayPeerTransport is shut down"))
            }
            activeRoomCode?.let { existing ->
                return@withLock Result.success(
                    ListeningEndpoint(
                        transportKind = TransportKind.ONLINE_RELAY,
                        bindHost = config.host,
                        port = config.port,
                        advertisedHost = config.host,
                        roomCode = existing
                    )
                )
            }

            withContext(ioDispatcher) {
                runCatching {
                    val socket = openSocket(config.host, config.port, config.useTls)
                    val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
                    val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))

                    val createPacket = RelayPacket.CreateRoom(
                        preferredRoomCode = preferredRoomCode,
                        maxPeers = maxPeersPerRoom
                    )
                    RelayProtocolCodec.writePacket(output, createPacket)
                    val response = RelayProtocolCodec.readPacket(input)
                    if (response is RelayPacket.RelayError) {
                        runCatching { socket.close() }
                        throw RelayProtocolException("Relay rejected CreateRoom (${response.code}): ${response.message}")
                    }
                    if (response !is RelayPacket.RoomCreated) {
                        runCatching { socket.close() }
                        throw RelayProtocolException("Unexpected relay response to CreateRoom: ${response.javaClass.simpleName}")
                    }

                    relaySocket = socket
                    relayOutput = output
                    isHostMode = true
                    activeRoomCode = response.roomCode

                    val endpoint = ListeningEndpoint(
                        transportKind = TransportKind.ONLINE_RELAY,
                        bindHost = config.host,
                        port = config.port,
                        advertisedHost = config.host,
                        roomCode = response.roomCode
                    )
                    eventBus.emit(TransportEvent.Listening(endpoint))
                    startBackgroundLoops(input)
                    endpoint
                }
            }
        }

    override suspend fun stopServer() {
        lifecycleMutex.withLock {
            if (!isHostMode && relaySocket == null) return@withLock
            runCatching { writePacketSafe(RelayPacket.CloseRoom("HOST_CLOSED")) }
            tearDownSocketAndNotify("SERVER_STOPPED", isError = false)
        }
    }

    override suspend fun startDiscovery(): Result<Unit> = Result.success(Unit)

    override suspend fun stopDiscovery() = Unit

    override suspend fun connect(address: PeerEndpointAddress): Result<TransportConnectionId> =
        lifecycleMutex.withLock {
            if (isShutdown.get()) {
                return@withLock Result.failure(IllegalStateException("OnlineRelayPeerTransport is shut down"))
            }
            val relayAddr = address as? PeerEndpointAddress.RelayRoomAddress
                ?: return@withLock Result.failure(
                    IllegalArgumentException("OnlineRelayPeerTransport requires RelayRoomAddress, got ${address.kind}")
                )
            val normalizedCode = RelayProtocolCodec.normalizeRoomCode(relayAddr.roomCode)
                ?: return@withLock Result.failure(
                    IllegalArgumentException("Invalid 6-digit relay room code: '${relayAddr.roomCode}'")
                )

            withContext(ioDispatcher) {
                runCatching {
                    val socket = openSocket(relayAddr.relayHost, relayAddr.relayPort, relayAddr.useTls)
                    val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
                    val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))

                    RelayProtocolCodec.writePacket(output, RelayPacket.JoinRoom(normalizedCode))
                    val response = RelayProtocolCodec.readPacket(input)
                    if (response is RelayPacket.RelayError) {
                        runCatching { socket.close() }
                        throw RelayProtocolException("Relay rejected JoinRoom (${response.code}): ${response.message}")
                    }
                    if (response !is RelayPacket.JoinAccepted) {
                        runCatching { socket.close() }
                        throw RelayProtocolException("Unexpected relay response to JoinRoom: ${response.javaClass.simpleName}")
                    }

                    relaySocket = socket
                    relayOutput = output
                    isHostMode = false
                    activeRoomCode = response.roomCode
                    val connId = TransportConnectionId("relay-host-${response.roomCode}")
                    hostGuestConnId = connId

                    // Emit ConnectionOpened strictly BEFORE launching reader loop so FrameReceived never races ahead
                    eventBus.emit(
                        TransportEvent.ConnectionOpened(
                            connectionId = connId,
                            remoteAddress = relayAddr.copy(roomCode = response.roomCode),
                            isInbound = false
                        )
                    )
                    startBackgroundLoops(input)
                    connId
                }
            }
        }

    override suspend fun sendFrame(connectionId: TransportConnectionId, frameBytes: ByteArray): Result<Unit> {
        if (isShutdown.get() || relaySocket == null) {
            return Result.failure(IOException("Relay connection is not active"))
        }
        val targetSlot = if (isHostMode) {
            connIdToSlot[connectionId]
                ?: return Result.failure(IOException("Unknown relay peer connection: ${connectionId.value}"))
        } else {
            if (hostGuestConnId != connectionId) {
                return Result.failure(IOException("Unknown relay host connection: ${connectionId.value}"))
            }
            0
        }
        return runCatching {
            writePacketSafe(RelayPacket.RelayData(targetSlot, frameBytes))
        }
    }

    override suspend fun closeConnection(connectionId: TransportConnectionId, reason: String) {
        if (isHostMode) {
            val slot = connIdToSlot.remove(connectionId) ?: return
            slotToConnId.remove(slot)
            runCatching { writePacketSafe(RelayPacket.KickPeer(slot, reason)) }
            eventBus.emit(TransportEvent.ConnectionClosed(connectionId, reason, isError = false))
        } else if (hostGuestConnId == connectionId) {
            lifecycleMutex.withLock {
                tearDownSocketAndNotify(reason, isError = false)
            }
        }
    }

    override suspend fun shutdown() {
        if (!isShutdown.compareAndSet(false, true)) return
        lifecycleMutex.withLock {
            if (isHostMode) {
                runCatching { writePacketSafe(RelayPacket.CloseRoom("TRANSPORT_SHUTDOWN")) }
            }
            tearDownSocketAndNotify("TRANSPORT_SHUTDOWN", isError = false)
        }
        scope.cancel()
    }

    private fun startBackgroundLoops(input: DataInputStream) {
        readerJob?.cancel()
        heartbeatJob?.cancel()
        readerJob = scope.launch {
            readLoop(input)
        }
        heartbeatJob = scope.launch {
            while (isActive && !isShutdown.get() && relaySocket?.isClosed == false) {
                delay(config.heartbeatIntervalMs)
                val res = runCatching { writePacketSafe(RelayPacket.Ping(pingNonce.getAndIncrement())) }
                if (res.isFailure) break
            }
        }
    }

    private suspend fun readLoop(input: DataInputStream) {
        try {
            while (scope.isActive && !isShutdown.get()) {
                val packet = RelayProtocolCodec.readPacketOrNull(input) ?: break
                when (packet) {
                    is RelayPacket.PeerJoined -> {
                        if (isHostMode) {
                            val connId = TransportConnectionId("relay-slot-${packet.peerSlotId}")
                            slotToConnId[packet.peerSlotId] = connId
                            connIdToSlot[connId] = packet.peerSlotId
                            val roomCode = activeRoomCode ?: "000000"
                            eventBus.emit(
                                TransportEvent.ConnectionOpened(
                                    connectionId = connId,
                                    remoteAddress = PeerEndpointAddress.RelayRoomAddress(
                                        relayHost = config.host,
                                        relayPort = config.port,
                                        roomCode = roomCode,
                                        useTls = config.useTls
                                    ),
                                    isInbound = true
                                )
                            )
                        }
                    }

                    is RelayPacket.PeerLeft -> {
                        if (isHostMode) {
                            val connId = slotToConnId.remove(packet.peerSlotId)
                            if (connId != null) {
                                connIdToSlot.remove(connId)
                                eventBus.emit(
                                    TransportEvent.ConnectionClosed(connId, packet.reason, isError = false)
                                )
                            }
                        } else {
                            tearDownSocketAndNotify(packet.reason, isError = false)
                            return
                        }
                    }

                    is RelayPacket.RelayData -> {
                        val connId = if (isHostMode) slotToConnId[packet.peerSlotId] else hostGuestConnId
                        if (connId != null) {
                            eventBus.emit(TransportEvent.FrameReceived(connId, packet.payload))
                        }
                    }

                    is RelayPacket.CloseRoom -> {
                        tearDownSocketAndNotify(packet.reason, isError = false)
                        return
                    }

                    is RelayPacket.Ping -> {
                        runCatching { writePacketSafe(RelayPacket.Pong(packet.nonce)) }
                    }

                    is RelayPacket.Pong -> Unit

                    is RelayPacket.RelayError -> {
                        eventBus.emit(
                            TransportEvent.TransportError(
                                kind = kind,
                                message = "Relay error (${packet.code}): ${packet.message}"
                            )
                        )
                    }

                    else -> Unit
                }
            }
            if (!isShutdown.get()) {
                tearDownSocketAndNotify("REMOTE_EOF", isError = false)
            }
        } catch (e: IOException) {
            if (!isShutdown.get()) {
                tearDownSocketAndNotify("IO_ERROR:${e.javaClass.simpleName}", isError = true)
            }
        }
    }

    private suspend fun writePacketSafe(packet: RelayPacket) {
        val out = relayOutput ?: throw IOException("Relay output stream unavailable")
        withContext(ioDispatcher) {
            writeMutex.withLock {
                RelayProtocolCodec.writePacket(out, packet)
            }
        }
    }

    private suspend fun tearDownSocketAndNotify(reason: String, isError: Boolean) {
        heartbeatJob?.cancel()
        heartbeatJob = null
        val curReader = readerJob
        readerJob = null
        if (curReader != null && curReader.isActive) {
            curReader.cancel()
        }
        val sock = relaySocket
        relaySocket = null
        relayOutput = null
        activeRoomCode = null

        val hostConn = hostGuestConnId
        hostGuestConnId = null
        val guestConns = slotToConnId.values.toList()
        slotToConnId.clear()
        connIdToSlot.clear()

        withContext(ioDispatcher + NonCancellable) {
            runCatching { sock?.close() }
        }
        withContext(NonCancellable) {
            if (hostConn != null) {
                eventBus.emit(TransportEvent.ConnectionClosed(hostConn, reason, isError))
            }
            guestConns.forEach { connId ->
                eventBus.emit(TransportEvent.ConnectionClosed(connId, reason, isError))
            }
        }
    }

    private fun openSocket(host: String, port: Int, useTls: Boolean): Socket {
        val baseSocket = socketFactoryOverride?.createSocket() ?: Socket()
        baseSocket.tcpNoDelay = true
        baseSocket.keepAlive = true
        baseSocket.soTimeout = config.readTimeoutMs
        baseSocket.connect(InetSocketAddress(host, port), config.connectTimeoutMs)

        if (!useTls || socketFactoryOverride != null) {
            return baseSocket
        }

        val sslFactory = SSLSocketFactory.getDefault() as SSLSocketFactory
        val sslSocket = sslFactory.createSocket(baseSocket, host, port, true) as SSLSocket
        val params = sslSocket.sslParameters
        params.endpointIdentificationAlgorithm = "HTTPS"
        if (!host.matches(IPV4_REGEX)) {
            params.serverNames = listOf(SNIHostName(host))
        }
        sslSocket.sslParameters = params
        sslSocket.startHandshake()
        return sslSocket
    }

    private companion object {
        val IPV4_REGEX = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
    }
}
