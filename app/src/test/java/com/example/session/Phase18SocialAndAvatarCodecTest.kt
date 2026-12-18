package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.profile.PlayerAvatarCatalog
import com.example.core.profile.PlayerAvatarSpec
import com.example.governance.LobbySettings
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.core.RaftClock
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.security.PeerId
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase18SocialAndAvatarCodecTest {

    @Test
    fun playerAvatarSpec_parsesValidLegacyAndFallbackTokensDeterministically() {
        val valid = PlayerAvatarSpec.fromAvatarToken("fox|gold")
        assertEquals("fox", valid.avatarId)
        assertEquals("gold", valid.frameId)
        assertEquals("fox|gold", valid.toAvatarToken())

        val avatarOnly = PlayerAvatarSpec.fromAvatarToken("owl")
        assertEquals("owl", avatarOnly.avatarId)
        assertEquals(PlayerAvatarCatalog.DEFAULT_FRAME_ID, avatarOnly.frameId)

        val fallbackA = PlayerAvatarSpec.fromAvatarToken("avatar_legacy_unknown", fallbackSeed = "peer-123")
        val fallbackB = PlayerAvatarSpec.fromAvatarToken("", fallbackSeed = "peer-123")
        assertEquals(fallbackA, fallbackB)
        assertNotNull(PlayerAvatarCatalog.findAvatarOrNull(fallbackA.avatarId))
        assertNotNull(PlayerAvatarCatalog.findFrameOrNull(fallbackA.frameId))
    }

    @Test
    fun peerHelloAndJoinCluster_preserveBackwardCompatibilityWithAndWithoutAvatarToken() {
        val peerId = PeerId("peer-alpha-01")
        val playerId = PlayerId("peer-alpha-01")
        val hpkePub = byteArrayOf(1, 2, 3, 4)
        val hpkeSig = byteArrayOf(5, 6, 7, 8)

        val legacyHello = EncryptedSessionMessage.PeerHelloMetadata(
            peerId = peerId,
            displayName = "سارا",
            listeningHost = "192.168.1.10",
            listeningPort = 41_000,
            hpkePublicKeysetBytes = hpkePub,
            hpkeKeyBindingSignature = hpkeSig
        )
        val encodedLegacy = EncryptedSessionMessageCodec.encode(legacyHello)
        val decodedLegacy = EncryptedSessionMessageCodec.decode(encodedLegacy).getOrThrow()
            as EncryptedSessionMessage.PeerHelloMetadata
        assertEquals(legacyHello, decodedLegacy)
        assertEquals("", decodedLegacy.avatarToken)

        val avatarHello = legacyHello.copy(avatarToken = "crown|royal")
        val encodedWithAvatar = EncryptedSessionMessageCodec.encode(avatarHello)
        assertTrue(encodedWithAvatar.size > encodedLegacy.size)
        val decodedWithAvatar = EncryptedSessionMessageCodec.decode(encodedWithAvatar).getOrThrow()
            as EncryptedSessionMessage.PeerHelloMetadata
        assertEquals(avatarHello, decodedWithAvatar)
        assertEquals("crown|royal", decodedWithAvatar.avatarToken)
        assertArrayEquals(hpkePub, decodedWithAvatar.hpkePublicKeysetBytes)

        val joinWithAvatar = EncryptedSessionMessage.JoinClusterRequest(
            actionId = com.example.raft.model.ActionId("join-1"),
            playerId = playerId,
            peerId = peerId,
            displayName = "علی",
            listeningHost = "127.0.0.1",
            listeningPort = 42_000,
            hpkePublicKeysetBytes = hpkePub,
            hpkeKeyBindingSignature = hpkeSig,
            avatarToken = "rocket|emerald"
        )
        val decodedJoin = EncryptedSessionMessageCodec.decode(
            EncryptedSessionMessageCodec.encode(joinWithAvatar)
        ).getOrThrow() as EncryptedSessionMessage.JoinClusterRequest
        assertEquals(joinWithAvatar, decodedJoin)
    }

    @Test
    fun roomSocialEvent_roundTripsAndEnforcesSafeBounds() {
        val reaction = EncryptedSessionMessage.RoomSocialEvent(
            messageId = "rx-1",
            senderPlayerId = PlayerId("peer-1"),
            kind = RoomSocialKind.REACTION,
            payloadText = "🔥"
        )
        val decodedReaction = EncryptedSessionMessageCodec.decode(
            EncryptedSessionMessageCodec.encode(reaction)
        ).getOrThrow() as EncryptedSessionMessage.RoomSocialEvent
        assertEquals(reaction, decodedReaction)

        val chat = EncryptedSessionMessage.RoomSocialEvent(
            messageId = "ch-1",
            senderPlayerId = PlayerId("peer-1"),
            kind = RoomSocialKind.CHAT,
            payloadText = "سلام بچه‌ها! بریم دست بعدی"
        )
        val decodedChat = EncryptedSessionMessageCodec.decode(
            EncryptedSessionMessageCodec.encode(chat)
        ).getOrThrow() as EncryptedSessionMessage.RoomSocialEvent
        assertEquals(chat, decodedChat)

        val oversizedReaction = reaction.copy(payloadText = "a".repeat(24))
        val reactionEncodeResult = runCatching { EncryptedSessionMessageCodec.encode(oversizedReaction) }
        assertTrue(reactionEncodeResult.isFailure)

        val blankChat = chat.copy(payloadText = "   ")
        val blankEncodeResult = runCatching { EncryptedSessionMessageCodec.encode(blankChat) }
        assertTrue(blankEncodeResult.isFailure)
    }

    @Test
    fun liveController_enforcesSocialRateLimitsAndBoundsWithoutTouchingRaft() = runBlocking {
        var fakeClockMs = 10_000L
        val clock = object : RaftClock {
            override fun nowMs(): Long = fakeClockMs
        }
        val keyStore = InMemoryIdentityStore()
        val identity = keyStore.getOrCreateIdentity("social-rate-test", IdentityKeyAlgorithm.ED25519)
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
            clock = clock
        )
        try {
            val createRes = controller.createRoom(
                roomId = RoomId("JB-SOCIAL"),
                displayName = "ماهان",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(selectedGameId = "esm_famil", maxPlayers = 6),
                avatarToken = "fox|gold"
            )
            assertTrue(createRes.isSuccess)
            assertEquals("fox|gold", controller.uiState.value.localAvatarToken)

            // Invalid reaction rejected
            assertTrue(controller.sendReaction("invalid_emoji").isFailure)

            // First valid reaction succeeds; immediate second is rate-limited
            assertTrue(controller.sendReaction("😂").isSuccess)
            assertTrue(controller.sendReaction("👏").isFailure)

            // Advance clock beyond cooldown -> next reaction succeeds
            fakeClockMs += RoomSocialLimits.MIN_OUTBOUND_REACTION_INTERVAL_MS + 10L
            assertTrue(controller.sendReaction("🔥").isSuccess)
            assertEquals(2, controller.uiState.value.activeReactions.size)

            // Advance clock past TTL -> reactions expire cleanly
            fakeClockMs += RoomSocialLimits.REACTION_TTL_MS + 50L
            assertTrue(controller.sendChatMessage("سلام همگی!").isSuccess)
            assertEquals(0, controller.uiState.value.activeReactions.size)
            assertEquals(1, controller.uiState.value.chatMessages.size)

            // Immediate second chat message is rate-limited
            assertFalse(controller.sendChatMessage("پیام سریع دوم").isSuccess)

            // After cooldown, long chat message is trimmed cleanly to MAX_CHAT_TEXT_CHARS
            fakeClockMs += RoomSocialLimits.MIN_OUTBOUND_CHAT_INTERVAL_MS + 10L
            val longText = "ش".repeat(RoomSocialLimits.MAX_CHAT_TEXT_CHARS + 40)
            assertTrue(controller.sendChatMessage(longText).isSuccess)
            val messages = controller.uiState.value.chatMessages
            assertEquals(2, messages.size)
            assertEquals(RoomSocialLimits.MAX_CHAT_TEXT_CHARS, messages.last().text.length)
        } finally {
            controller.shutdown()
            transport.shutdown()
        }
    }
}
