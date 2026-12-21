package com.example.session.runtime

import com.example.core.gameapi.DefaultGameRegistry
import com.example.governance.LobbySettings
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.core.RaftClock
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionRuntimeController
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionShutdownRaceTest {

    private fun newController(alias: String): Pair<LiveSessionRuntimeController, TcpLocalPeerTransport> {
        val nowMs = AtomicLong(10_000L)
        val clock = object : RaftClock {
            override fun nowMs(): Long = nowMs.get()
        }
        val identity = InMemoryIdentityStore().getOrCreateIdentity(alias, IdentityKeyAlgorithm.ED25519)
        val transport = TcpLocalPeerTransport(
            TcpTransportConfig(
                bindHost = "127.0.0.1",
                preferredPort = 0,
                advertisedHostOverride = "127.0.0.1"
            )
        )
        val controller = LiveSessionRuntimeController(
            transport = transport,
            gameRegistry = DefaultGameRegistry.create(),
            localIdentityHandle = identity,
            clock = clock,
            tickIntervalMs = 25L
        )
        return controller to transport
    }

    @Test
    fun commandsAfterShutdown_throwCancellationExceptionAndClearSocialState() = runBlocking {
        val (controller, transport) = newController("shutdown-after-cmd")
        try {
            val created = controller.createRoom(
                roomId = RoomId("JB-SHUT-1"),
                displayName = "آرش",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(selectedGameId = "chahar_barg", maxPlayers = 4)
            )
            assertTrue(created.isSuccess)
            assertTrue(controller.sendChatMessage("سلام").isSuccess)
            assertTrue(controller.sendReaction("🔥").isSuccess)
            assertTrue(controller.sendTabletopEmote("fire").isSuccess)
            assertEquals(1, controller.uiState.value.chatMessages.size)
            assertEquals(1, controller.uiState.value.activeReactions.size)
            assertEquals(1, controller.uiState.value.activeEmotes.size)

            withTimeout(5_000L) {
                controller.shutdown()
            }

            assertEquals(LiveSessionPhase.SHUTDOWN, controller.uiState.value.phase)
            assertTrue(controller.uiState.value.chatMessages.isEmpty())
            assertTrue(controller.uiState.value.activeReactions.isEmpty())
            assertTrue(controller.uiState.value.activeEmotes.isEmpty())

            val chatAfter = runCatching { withTimeout(2_000L) { controller.sendChatMessage("بعد از بستن") } }
            val rxAfter = runCatching { withTimeout(2_000L) { controller.sendReaction("🔥") } }
            val emAfter = runCatching { withTimeout(2_000L) { controller.sendTabletopEmote("fire") } }
            val snapAfter = runCatching { withTimeout(2_000L) { controller.raftNodeSnapshotForTesting() } }

            assertTrue(chatAfter.exceptionOrNull() is CancellationException)
            assertTrue(rxAfter.exceptionOrNull() is CancellationException)
            assertTrue(emAfter.exceptionOrNull() is CancellationException)
            assertTrue(snapAfter.exceptionOrNull() is CancellationException)
            assertTrue(controller.uiState.value.chatMessages.isEmpty())
            assertTrue(controller.uiState.value.activeReactions.isEmpty())
            assertTrue(controller.uiState.value.activeEmotes.isEmpty())
        } finally {
            controller.shutdown()
            transport.shutdown()
        }
    }

    @Test
    fun doubleShutdown_sequentialAndConcurrent_isIdempotentAndDoesNotHang() = runBlocking {
        val (controller, transport) = newController("shutdown-double")
        try {
            val created = controller.createRoom(
                roomId = RoomId("JB-SHUT-2"),
                displayName = "سارا",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(selectedGameId = "chahar_barg", maxPlayers = 4)
            )
            assertTrue(created.isSuccess)

            withTimeout(5_000L) {
                val shutdownJobs = List(4) {
                    async(Dispatchers.Default) { controller.shutdown() }
                }
                val commandJobs = List(12) { idx ->
                    async(Dispatchers.Default) {
                        runCatching {
                            when (idx % 3) {
                                0 -> controller.sendChatMessage("پیام $idx")
                                1 -> controller.sendReaction("🔥")
                                else -> controller.sendTabletopEmote("fire")
                            }
                        }
                    }
                }
                shutdownJobs.awaitAll()
                val commandResults = commandJobs.awaitAll()
                commandResults.forEach { result ->
                    val ex = result.exceptionOrNull()
                    if (ex != null) {
                        assertTrue("Unexpected exception: $ex", ex is CancellationException)
                    }
                }
                // Sequential repeat after concurrent shutdown must also be a safe no-op
                controller.shutdown()
            }

            assertEquals(LiveSessionPhase.SHUTDOWN, controller.uiState.value.phase)
            assertTrue(controller.uiState.value.chatMessages.isEmpty())
            assertTrue(controller.uiState.value.activeReactions.isEmpty())
            assertTrue(controller.uiState.value.activeEmotes.isEmpty())
        } finally {
            controller.shutdown()
            transport.shutdown()
        }
    }

    @Test
    fun leaveRoomGracefully_racingWithShutdown_terminatesCleanlyWithoutHang() = runBlocking {
        val (controller, transport) = newController("leave-race-shutdown")
        try {
            val created = controller.createRoom(
                roomId = RoomId("JB-LEAVE-RACE"),
                displayName = "مینا",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(selectedGameId = "chahar_barg", maxPlayers = 4)
            )
            assertTrue(created.isSuccess)

            withTimeout(5_000L) {
                val leaveJob = async(Dispatchers.Default) {
                    controller.leaveRoomGracefully(transferWaitTimeoutMs = 2_000L)
                }
                val shutdownJob = async(Dispatchers.Default) {
                    controller.shutdown()
                }
                val leaveResult = leaveJob.await()
                shutdownJob.await()
                assertTrue(leaveResult.isSuccess)
            }

            assertEquals(LiveSessionPhase.SHUTDOWN, controller.uiState.value.phase)
            assertTrue(controller.uiState.value.chatMessages.isEmpty())
            assertTrue(controller.uiState.value.activeReactions.isEmpty())
            assertTrue(controller.uiState.value.activeEmotes.isEmpty())
        } finally {
            controller.shutdown()
            transport.shutdown()
        }
    }
}
