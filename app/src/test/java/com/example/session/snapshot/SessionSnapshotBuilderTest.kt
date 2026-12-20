package com.example.session.snapshot

import com.example.core.gameapi.DefaultGameRegistry
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.raft.core.RaftClock
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.security.PeerId
import com.example.security.SasCode
import com.example.session.FloatingRoomReaction
import com.example.session.FloatingTabletopEmote
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionRuntimeController
import com.example.session.PendingSasVerification
import com.example.session.RoomChatMessage
import com.example.session.RoomSocialLimits
import com.example.session.TabletopEmotes
import com.example.transport.DiscoveredRoom
import com.example.transport.ListeningEndpoint
import com.example.transport.PeerEndpointAddress
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionSnapshotBuilderTest {

    @Test
    fun build_isPureAndDoesNotPruneExpiredReactionsOrEmotes() {
        val localPeer = PeerId("peer-local")
        val localPlayer = PlayerId("peer-local")
        val reactions = mutableListOf(
            FloatingRoomReaction(
                id = "rx-expired",
                senderPlayerId = localPlayer,
                senderDisplayName = "متین",
                emoji = "🔥",
                receivedAtMonotonicMs = 1_000L
            ),
            FloatingRoomReaction(
                id = "rx-fresh",
                senderPlayerId = localPlayer,
                senderDisplayName = "متین",
                emoji = "👏",
                receivedAtMonotonicMs = 9_500L
            )
        )
        val emotes = mutableListOf(
            FloatingTabletopEmote(
                id = "em-expired",
                senderPlayerId = localPlayer,
                senderDisplayName = "متین",
                emoteId = "fire",
                emoji = "🔥",
                phraseFa = "عجب حرکتی!",
                receivedAtMonotonicMs = 1_000L
            )
        )
        val nowMs = 1_000L + RoomSocialLimits.REACTION_TTL_MS + TabletopEmotes.EMOTE_TTL_MS

        val input = SessionSnapshotInput(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = localPeer,
            localPlayerId = localPlayer,
            activeReactions = reactions,
            activeEmotes = emotes,
            currentMonotonicMs = nowMs
        )

        val snap1 = SessionSnapshotBuilder.build(input)
        val snap2 = SessionSnapshotBuilder.build(input)

        // Builder must never mutate or prune input collections
        assertEquals(2, reactions.size)
        assertEquals(1, emotes.size)
        assertEquals(reactions, snap1.activeReactions)
        assertEquals(emotes, snap1.activeEmotes)
        assertEquals(snap1, snap2)
    }

    @Test
    fun build_defensivelyCopiesMutableCollectionsSoLaterMutationsDoNotLeak() {
        val localPeer = PeerId("peer-local")
        val localPlayer = PlayerId("peer-local")
        val avatars = linkedMapOf(localPlayer to "fox|gold")
        val chat = mutableListOf(
            RoomChatMessage(
                id = "ch-1",
                senderPlayerId = localPlayer,
                senderDisplayName = "آرش",
                senderAvatarToken = "fox|gold",
                text = "سلام",
                sentAtMonotonicMs = 100L,
                isLocal = true
            )
        )
        val reactions = mutableListOf(
            FloatingRoomReaction("rx-1", localPlayer, "آرش", "😂", 100L)
        )
        val emotes = mutableListOf(
            FloatingTabletopEmote("em-1", localPlayer, "آرش", "cool", "😎", "بفرما!", 100L)
        )
        val discovered = mutableListOf(
            DiscoveredRoom(
                roomId = RoomId("JB-1"),
                roomDisplayName = "اتاق ۱",
                endpointAddress = PeerEndpointAddress.TcpAddress("192.168.1.10", 40001),
                protocolVersion = 1,
                discoveredAtMs = 50L
            )
        )
        val timers = linkedMapOf("uno_turn" to 5_000L)

        val snapshot = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                localPeerId = localPeer,
                localPlayerId = localPlayer,
                participantAvatars = avatars,
                chatMessages = chat,
                activeReactions = reactions,
                activeEmotes = emotes,
                discoveredRooms = discovered,
                syncedTimerRemainingMsByKey = timers
            )
        )

        avatars[PlayerId("other")] = "owl|blue"
        chat.clear()
        reactions.clear()
        emotes.clear()
        discovered.clear()
        timers["uno_turn"] = 0L

        assertEquals(mapOf(localPlayer to "fox|gold"), snapshot.participantAvatars)
        assertEquals(1, snapshot.chatMessages.size)
        assertEquals(1, snapshot.activeReactions.size)
        assertEquals(1, snapshot.activeEmotes.size)
        assertEquals(1, snapshot.discoveredRooms.size)
        assertEquals(5_000L, snapshot.syncedTimerRemainingMsByKey["uno_turn"])
    }

    @Test
    fun build_mapsVerifiedPeersPendingSasEnrichmentAndMetadataFaithfully() {
        val localPeer = PeerId("peer-local")
        val localPlayer = PlayerId("peer-local")
        val peerA = PeerId("peer-a")
        val peerB = PeerId("peer-b")
        val peerC = PeerId("peer-c")
        val roomId = RoomId("JB-SNAP")

        val roomState = RoomState(
            roomId = roomId,
            phase = RoomPhase.LOBBY,
            participants = mapOf(
                PlayerId(peerB.value) to RoomParticipant(
                    playerId = PlayerId(peerB.value),
                    nodeId = RaftNodeId(peerB.value),
                    displayName = "سارا از اتاق",
                    joinOrder = 2L,
                    status = ParticipantStatus.ACTIVE
                )
            )
        )

        val verifiedConnections = linkedMapOf(
            peerA to (TransportConnectionId("c-a") to PeerEndpointAddress.TcpAddress("10.0.0.2", 5001)),
            peerB to (TransportConnectionId("c-b") to PeerEndpointAddress.TcpAddress("10.0.0.3", 5002))
        )
        val knownTcp = mapOf(
            peerA to PeerEndpointAddress.TcpAddress("192.168.43.2", 6100)
        )
        val pendingSas = listOf(
            PendingSasVerification(
                connectionId = TransportConnectionId("c-1"),
                peerId = peerA,
                sasCode = SasCode("123456", "abcdef01"),
                remoteAddress = PeerEndpointAddress.TcpAddress("10.0.0.2", 5001)
            ),
            PendingSasVerification(
                connectionId = TransportConnectionId("c-2"),
                peerId = peerB,
                sasCode = SasCode("654321", "10fedcba"),
                remoteAddress = PeerEndpointAddress.TcpAddress("10.0.0.3", 5002)
            ),
            PendingSasVerification(
                connectionId = TransportConnectionId("c-3"),
                peerId = peerC,
                sasCode = SasCode("112233", "00112233"),
                remoteAddress = PeerEndpointAddress.TcpAddress("10.0.0.4", 5003)
            )
        )

        val snap = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                phase = LiveSessionPhase.ACTIVE,
                transportKind = TransportKind.TCP_LAN,
                roomId = roomId,
                localPeerId = localPeer,
                localPlayerId = localPlayer,
                localDisplayName = "متین",
                localAvatarToken = "wolf|emerald",
                listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 7000, "192.168.43.1"),
                compactJoinCode = "CODE-123",
                rawPendingSasVerifications = pendingSas,
                peerNames = mapOf(peerA to "نام از Hello"),
                verifiedPeerConnections = verifiedConnections,
                knownPeerEndpoints = knownTcp,
                roomState = roomState,
                activeGameId = "chahar_barg",
                verifiedHpkeKeyCount = 3,
                technicalRaftLeaderId = RaftNodeId(localPeer.value),
                localRaftRole = RaftRole.LEADER,
                lastErrorFa = null,
                currentMonotonicMs = 42_000L,
                securityManagerRejectionsCount = 4L,
                extraSecurityRejectionsCount = 2L,
                successfulReconnectionsCount = 5L
            )
        )

        assertEquals(2, snap.verifiedPeers.size)
        assertEquals(peerA, snap.verifiedPeers[0].peerId)
        assertEquals("192.168.43.2", snap.verifiedPeers[0].listeningHost)
        assertEquals(6100, snap.verifiedPeers[0].listeningPort)
        assertEquals(peerB, snap.verifiedPeers[1].peerId)
        assertNull(snap.verifiedPeers[1].listeningHost)
        assertNull(snap.verifiedPeers[1].listeningPort)

        assertEquals(3, snap.pendingSasVerifications.size)
        assertEquals("نام از Hello", snap.pendingSasVerifications[0].peerDisplayName)
        assertEquals("سارا از اتاق", snap.pendingSasVerifications[1].peerDisplayName)
        assertNull(snap.pendingSasVerifications[2].peerDisplayName)

        assertEquals("LEADER", snap.localRaftRoleName)
        assertEquals(6L, snap.securityRejectionsCount)
        assertEquals(5L, snap.successfulReconnectionsCount)
        assertEquals(3, snap.verifiedHpkeKeyCount)
        assertEquals("CODE-123", snap.compactJoinCode)
        assertEquals(42_000L, snap.currentMonotonicMs)

        val defaultRoleSnap = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                localPeerId = localPeer,
                localPlayerId = localPlayer,
                localRaftRole = null
            )
        )
        assertEquals("NONE", defaultRoleSnap.localRaftRoleName)
    }

    @Test
    fun controller_expiresReactionsAndEmotesOnPeriodicTickWithoutSnapshotPruning() = runBlocking {
        var fakeClockMs = 10_000L
        val clock = object : RaftClock {
            override fun nowMs(): Long = fakeClockMs
        }
        val identity = InMemoryIdentityStore().getOrCreateIdentity("snap-tick-test", IdentityKeyAlgorithm.ED25519)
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
            tickIntervalMs = 20L
        )
        try {
            val created = controller.createRoom(
                roomId = RoomId("JB-TICK-EXP"),
                displayName = "آرش",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(selectedGameId = "chahar_barg", maxPlayers = 4)
            )
            assertTrue(created.isSuccess)

            assertTrue(controller.sendReaction("🔥").isSuccess)
            assertTrue(controller.sendTabletopEmote("fire").isSuccess)
            assertEquals(1, controller.uiState.value.activeReactions.size)
            assertEquals(1, controller.uiState.value.activeEmotes.size)

            // Advance past EMOTE_TTL_MS only -> periodic tick prunes emote while keeping reaction
            fakeClockMs += TabletopEmotes.EMOTE_TTL_MS + 10L
            delay(80L)
            assertTrue(controller.uiState.value.activeEmotes.isEmpty())
            assertEquals(1, controller.uiState.value.activeReactions.size)

            // Advance past REACTION_TTL_MS -> periodic tick prunes reaction too
            fakeClockMs += RoomSocialLimits.REACTION_TTL_MS + 10L
            delay(80L)
            assertTrue(controller.uiState.value.activeReactions.isEmpty())
        } finally {
            controller.shutdown()
            transport.shutdown()
        }
    }
}
