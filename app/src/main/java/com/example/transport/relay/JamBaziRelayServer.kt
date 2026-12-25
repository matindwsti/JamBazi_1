package com.example.transport.relay

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * آمار لحظه‌ای سرور رله برای پایش و آزمون‌ها.
 */
data class RelayServerStats(
    val activeRooms: Int,
    val activeClients: Int,
    val boundPort: Int
)

/**
 * سرور رله سبک، خالص JVM و بدون دانش (Zero-Knowledge) برای اتاق‌های آنلاین «جمع‌بازی».
 *
 * ضمانت‌های امنیتی:
 * - فقط بسته‌های باینری مبهم (`ByteArray`) را بر اساس `(roomCode, peerSlotId)` مسیریابی می‌کند.
 * - هرگز محتوای بازی یا پیام‌های رمزنگاری‌شده Raft/HPKE/AEAD را بازرسی یا دستکاری نمی‌کند.
 * - ضد جعل: در مسیر مهمان به میزبان، سرور همیشه `peerSlotId` واقعی اتصال مهمان را جایگزین می‌کند.
 * - مدیریت کامل چرخه حیات: حذف خودکار مهمان قطع‌شده + ارسال `PeerLeft` به میزبان و بستن کامل اتاق هنگام قطع میزبان.
 */
class JamBaziRelayServer(
    private val bindHost: String = "0.0.0.0",
    private val port: Int = 0,
    private val maxRooms: Int = 500,
    private val maxPeersPerRoom: Int = 12,
    private val readTimeoutMs: Int = 45_000,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    init {
        require(port in 0..65_535) { "port must be in 0..65535" }
        require(maxRooms in 1..10_000) { "maxRooms must be in 1..10000" }
        require(maxPeersPerRoom in 2..64) { "maxPeersPerRoom must be in 2..64" }
        require(readTimeoutMs >= 500) { "readTimeoutMs must be >= 500" }
    }

    private val random = SecureRandom()
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val running = AtomicBoolean(false)

    private val rooms = ConcurrentHashMap<String, RelayRoom>()
    private val allClients = ConcurrentHashMap.newKeySet<ClientConnection>()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var acceptJob: Job? = null

    @Volatile
    private var actualPort: Int = 0

    fun stats(): RelayServerStats = RelayServerStats(
        activeRooms = rooms.size,
        activeClients = allClients.size,
        boundPort = actualPort
    )

    suspend fun start(): Int {
        if (!running.compareAndSet(false, true)) {
            return actualPort
        }
        return withContext(ioDispatcher) {
            val srv = ServerSocket()
            srv.reuseAddress = true
            srv.bind(InetSocketAddress(InetAddress.getByName(bindHost), port), 64)
            serverSocket = srv
            actualPort = srv.localPort
            acceptJob = scope.launch {
                acceptLoop(srv)
            }
            actualPort
        }
    }

    suspend fun stop() {
        if (!running.compareAndSet(true, false)) return
        val srv = serverSocket
        serverSocket = null
        actualPort = 0
        acceptJob?.cancel()
        acceptJob = null

        val roomSnapshot = rooms.values.toList()
        rooms.clear()
        roomSnapshot.forEach { it.guests.clear() }

        val clientsSnapshot = allClients.toList()
        allClients.clear()

        withContext(ioDispatcher) {
            runCatching { srv?.close() }
            clientsSnapshot.forEach { it.closeQuietly() }
        }
        scope.cancel()
    }

    private fun acceptLoop(srv: ServerSocket) {
        while (running.get() && !srv.isClosed) {
            val socket = try {
                srv.accept()
            } catch (_: IOException) {
                if (!running.get() || srv.isClosed) break
                continue
            }
            try {
                socket.tcpNoDelay = true
                socket.keepAlive = true
                socket.soTimeout = readTimeoutMs
            } catch (_: IOException) {
                runCatching { socket.close() }
                continue
            }
            val conn = ClientConnection(socket)
            allClients += conn
            scope.launch {
                handleClient(conn)
            }
        }
    }

    private fun handleClient(conn: ClientConnection) {
        var ownedRoom: RelayRoom? = null
        var joinedRoom: RelayRoom? = null
        var guestSlot = 0

        try {
            val input = DataInputStream(BufferedInputStream(conn.socket.getInputStream()))
            while (running.get() && !conn.isClosed) {
                val packet = RelayProtocolCodec.readPacketOrNull(input) ?: break
                when (packet) {
                    is RelayPacket.Ping -> {
                        conn.sendBestEffort(RelayPacket.Pong(packet.nonce))
                    }

                    is RelayPacket.Pong -> Unit

                    is RelayPacket.CreateRoom -> {
                        if (ownedRoom != null || joinedRoom != null) {
                            conn.sendBestEffort(
                                RelayPacket.RelayError(RelayErrorCode.UNAUTHORIZED, "Already bound to a room")
                            )
                            continue
                        }
                        if (rooms.size >= maxRooms) {
                            conn.sendBestEffort(
                                RelayPacket.RelayError(RelayErrorCode.SERVER_CAPACITY, "Relay server room capacity reached")
                            )
                            break
                        }
                        val roomMaxPeers = packet.maxPeers.coerceIn(2, maxPeersPerRoom)
                        val roomCode = if (packet.preferredRoomCode.isNotEmpty()) {
                            val normalized = RelayProtocolCodec.normalizeRoomCode(packet.preferredRoomCode)
                            if (normalized == null) {
                                conn.sendBestEffort(
                                    RelayPacket.RelayError(RelayErrorCode.INVALID_ROOM_CODE, "Invalid 6-digit room code")
                                )
                                break
                            }
                            val candidate = RelayRoom(normalized, conn, roomMaxPeers)
                            if (rooms.putIfAbsent(normalized, candidate) != null) {
                                conn.sendBestEffort(
                                    RelayPacket.RelayError(RelayErrorCode.ROOM_ALREADY_EXISTS, "Room code already in use")
                                )
                                break
                            }
                            ownedRoom = candidate
                            normalized
                        } else {
                            val allocated = allocateUniqueRoom(conn, roomMaxPeers)
                            if (allocated == null) {
                                conn.sendBestEffort(
                                    RelayPacket.RelayError(RelayErrorCode.SERVER_CAPACITY, "Could not allocate unique room code")
                                )
                                break
                            }
                            ownedRoom = allocated
                            allocated.roomCode
                        }
                        conn.sendBestEffort(RelayPacket.RoomCreated(roomCode))
                    }

                    is RelayPacket.JoinRoom -> {
                        if (ownedRoom != null || joinedRoom != null) {
                            conn.sendBestEffort(
                                RelayPacket.RelayError(RelayErrorCode.UNAUTHORIZED, "Already bound to a room")
                            )
                            continue
                        }
                        val normalized = RelayProtocolCodec.normalizeRoomCode(packet.roomCode)
                        if (normalized == null) {
                            conn.sendBestEffort(
                                RelayPacket.RelayError(RelayErrorCode.INVALID_ROOM_CODE, "Invalid 6-digit room code")
                            )
                            break
                        }
                        val room = rooms[normalized]
                        if (room == null) {
                            conn.sendBestEffort(
                                RelayPacket.RelayError(RelayErrorCode.ROOM_NOT_FOUND, "Room not found")
                            )
                            break
                        }
                        val assignedSlot = room.tryAddGuest(conn)
                        if (assignedSlot == null) {
                            conn.sendBestEffort(
                                RelayPacket.RelayError(RelayErrorCode.ROOM_FULL, "Room is full")
                            )
                            break
                        }
                        joinedRoom = room
                        guestSlot = assignedSlot
                        conn.sendBestEffort(RelayPacket.JoinAccepted(room.roomCode, assignedSlot))
                        room.host.sendBestEffort(RelayPacket.PeerJoined(assignedSlot))
                    }

                    is RelayPacket.RelayData -> {
                        val hostRoom = ownedRoom
                        val guestRoom = joinedRoom
                        when {
                            hostRoom != null -> {
                                val target = hostRoom.guests[packet.peerSlotId]
                                if (target != null) {
                                    // From host -> guest: peerSlotId is always 0 (host)
                                    target.sendBestEffort(RelayPacket.RelayData(0, packet.payload))
                                }
                            }
                            guestRoom != null -> {
                                // ANTI-SPOOFING: always stamp the sender's true authenticated slotId
                                guestRoom.host.sendBestEffort(RelayPacket.RelayData(guestSlot, packet.payload))
                            }
                            else -> {
                                conn.sendBestEffort(
                                    RelayPacket.RelayError(RelayErrorCode.UNAUTHORIZED, "Must create or join a room first")
                                )
                            }
                        }
                    }

                    is RelayPacket.KickPeer -> {
                        val hostRoom = ownedRoom
                        if (hostRoom == null) {
                            conn.sendBestEffort(
                                RelayPacket.RelayError(RelayErrorCode.UNAUTHORIZED, "Only host can kick peers")
                            )
                            continue
                        }
                        val target = hostRoom.guests.remove(packet.peerSlotId)
                        if (target != null) {
                            target.sendBestEffort(RelayPacket.PeerLeft(packet.peerSlotId, packet.reason))
                            target.closeQuietly()
                            hostRoom.host.sendBestEffort(RelayPacket.PeerLeft(packet.peerSlotId, packet.reason))
                        }
                    }

                    is RelayPacket.CloseRoom -> {
                        val hostRoom = ownedRoom
                        if (hostRoom == null) {
                            conn.sendBestEffort(
                                RelayPacket.RelayError(RelayErrorCode.UNAUTHORIZED, "Only host can close room")
                            )
                            continue
                        }
                        closeRoomAndGuests(hostRoom, packet.reason)
                        ownedRoom = null
                        break
                    }

                    else -> {
                        conn.sendBestEffort(
                            RelayPacket.RelayError(RelayErrorCode.PROTOCOL_ERROR, "Unexpected client packet: ${packet.javaClass.simpleName}")
                        )
                    }
                }
            }
        } catch (_: IOException) {
            // Client disconnected or sent malformed frame; handled in finally cleanup
        } finally {
            allClients.remove(conn)
            conn.closeQuietly()
            ownedRoom?.let { room ->
                closeRoomAndGuests(room, "HOST_DISCONNECTED")
            }
            joinedRoom?.let { room ->
                val removed = room.guests.remove(guestSlot, conn)
                if (removed) {
                    room.host.sendBestEffort(RelayPacket.PeerLeft(guestSlot, "DISCONNECTED"))
                }
            }
        }
    }

    private fun allocateUniqueRoom(host: ClientConnection, maxPeers: Int): RelayRoom? {
        repeat(64) {
            val code = (100_000 + random.nextInt(900_000)).toString()
            val candidate = RelayRoom(code, host, maxPeers)
            if (rooms.putIfAbsent(code, candidate) == null) {
                return candidate
            }
        }
        return null
    }

    private fun closeRoomAndGuests(room: RelayRoom, reason: String) {
        if (!rooms.remove(room.roomCode, room)) return
        val guests = room.guests.values.toList()
        room.guests.clear()
        guests.forEach { guest ->
            guest.sendBestEffort(RelayPacket.CloseRoom(reason))
            guest.closeQuietly()
        }
    }

    private class RelayRoom(
        val roomCode: String,
        val host: ClientConnection,
        val maxTotalPeers: Int
    ) {
        val nextSlot = AtomicInteger(1)
        val guests = ConcurrentHashMap<Int, ClientConnection>()
        private val slotLock = Any()

        fun tryAddGuest(conn: ClientConnection): Int? = synchronized(slotLock) {
            val maxGuests = (maxTotalPeers - 1).coerceAtLeast(1)
            if (guests.size >= maxGuests) return null
            val slot = nextSlot.getAndIncrement()
            guests[slot] = conn
            slot
        }
    }

    private class ClientConnection(val socket: Socket) {
        private val closed = AtomicBoolean(false)
        private val writeLock = Any()
        private val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))

        val isClosed: Boolean
            get() = closed.get() || socket.isClosed

        fun sendBestEffort(packet: RelayPacket): Boolean {
            if (isClosed) return false
            return try {
                synchronized(writeLock) {
                    RelayProtocolCodec.writePacket(output, packet)
                }
                true
            } catch (_: IOException) {
                closeQuietly()
                false
            }
        }

        fun closeQuietly() {
            if (!closed.compareAndSet(false, true)) return
            runCatching { socket.close() }
        }
    }
}
