package com.example.session

import com.example.core.gameapi.DefaultGameRegistry
import com.example.governance.LobbySettings
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.core.RaftClock
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.security.PeerId
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import com.example.ui.feedback.JamBaziSoundEffect
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase22EmotesAndFeedbackUnitTest {

    @Test
    fun tabletopEmotes_encodeDecodeValidationAndPrefixDetection() {
        assertEquals(7, TabletopEmotes.ALL.size)
        assertEquals(7, TabletopEmotes.ALL.map { it.id }.toSet().size)

        for (def in TabletopEmotes.ALL) {
            val encoded = TabletopEmotes.encodeWirePayload(def.id)
            assertEquals("[EMOTE]:${def.id}", encoded)
            assertTrue(TabletopEmotes.isEmotePayload(encoded))
            assertEquals(def, TabletopEmotes.parseWirePayload(encoded))
        }

        assertNull(TabletopEmotes.encodeWirePayload("unknown_emote"))
        assertNull(TabletopEmotes.parseWirePayload("سلام بچه‌ها"))
        assertNull(TabletopEmotes.parseWirePayload("[EMOTE]:"))
        assertNull(TabletopEmotes.parseWirePayload("[EMOTE]:does_not_exist"))
        assertTrue(TabletopEmotes.isEmotePayload("  [EMOTE]:future_emote"))
        assertFalse(TabletopEmotes.isEmotePayload("این یک پیام معمولی است"))
    }

    @Test
    fun encryptedSessionMessageCodec_roundTripsEmotePayloadViaChatKind() {
        val wirePayload = requireNotNull(TabletopEmotes.encodeWirePayload("fire"))
        val msg = EncryptedSessionMessage.RoomSocialEvent(
            messageId = "em-42",
            senderPlayerId = com.example.governance.PlayerId("peer-alpha"),
            kind = RoomSocialKind.CHAT,
            payloadText = wirePayload
        )
        val encoded = EncryptedSessionMessageCodec.encode(msg)
        val decoded = EncryptedSessionMessageCodec.decode(encoded).getOrThrow()
            as EncryptedSessionMessage.RoomSocialEvent

        assertEquals(RoomSocialKind.CHAT, decoded.kind)
        assertEquals("[EMOTE]:fire", decoded.payloadText)
        assertEquals("fire", TabletopEmotes.parseWirePayload(decoded.payloadText)?.id)
    }

    @Test
    fun liveController_sendTabletopEmote_isolatesFromChat_enforcesCooldownAndTtl() = runBlocking {
        var fakeClockMs = 20_000L
        val clock = object : RaftClock {
            override fun nowMs(): Long = fakeClockMs
        }
        val keyStore = InMemoryIdentityStore()
        val identity = keyStore.getOrCreateIdentity("emote-rate-test", IdentityKeyAlgorithm.ED25519)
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
                roomId = RoomId("JB-EMOTE"),
                displayName = "متین",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(selectedGameId = "chahar_barg", maxPlayers = 4)
            )
            assertTrue(createRes.isSuccess)

            assertTrue(controller.sendTabletopEmote("invalid_id").isFailure)

            assertTrue(controller.sendTabletopEmote("fire").isSuccess)
            val snap1 = controller.uiState.value
            assertEquals(1, snap1.activeEmotes.size)
            assertEquals("fire", snap1.activeEmotes.first().emoteId)
            assertEquals("🔥", snap1.activeEmotes.first().emoji)
            assertEquals("عجب حرکتی!", snap1.activeEmotes.first().phraseFa)
            assertTrue(snap1.chatMessages.isEmpty())

            // Immediate second emote is rate-limited
            assertTrue(controller.sendTabletopEmote("cool").isFailure)

            // Advance past outbound cooldown -> replaces active emote for same sender cleanly
            fakeClockMs += TabletopEmotes.OUTBOUND_COOLDOWN_MS + 10L
            assertTrue(controller.sendTabletopEmote("cool").isSuccess)
            val snap2 = controller.uiState.value
            assertEquals(1, snap2.activeEmotes.size)
            assertEquals("cool", snap2.activeEmotes.first().emoteId)
            assertTrue(snap2.chatMessages.isEmpty())

            // Advance past TTL -> expires automatically on next snapshot update
            fakeClockMs += TabletopEmotes.EMOTE_TTL_MS + 100L
            assertTrue(controller.sendChatMessage("پیام واقعی متنی").isSuccess)
            val snap3 = controller.uiState.value
            assertTrue(snap3.activeEmotes.isEmpty())
            assertEquals(1, snap3.chatMessages.size)
            assertEquals("پیام واقعی متنی", snap3.chatMessages.first().text)
        } finally {
            controller.shutdown()
            transport.shutdown()
        }
    }

    @Test
    fun jamBaziSoundEffect_exposesAllNineTabletopCuesAndLegacyAliases() {
        assertEquals(JamBaziSoundEffect.CARD_DEAL_FLICK, JamBaziSoundEffect.CARD_FLICK)
        assertEquals(JamBaziSoundEffect.CARD_PLAY_DROP, JamBaziSoundEffect.CARD_PLAY)
        assertEquals(JamBaziSoundEffect.TURN_CHIME, JamBaziSoundEffect.TURN_ALERT)
        assertEquals(JamBaziSoundEffect.MATCH_VICTORY, JamBaziSoundEffect.WIN)
        assertEquals(
            setOf(
                JamBaziSoundEffect.CARD_DEAL_FLICK,
                JamBaziSoundEffect.CARD_PLAY_DROP,
                JamBaziSoundEffect.CARD_CAPTURE_SWEEP,
                JamBaziSoundEffect.SUR_CELEBRATION,
                JamBaziSoundEffect.UNO_SHOUT,
                JamBaziSoundEffect.LINE_DRAW_TICK,
                JamBaziSoundEffect.BOX_CLAIM_POP,
                JamBaziSoundEffect.DICE_ROLL,
                JamBaziSoundEffect.TURN_CHIME,
                JamBaziSoundEffect.MATCH_VICTORY,
                JamBaziSoundEffect.PENALTY
            ),
            JamBaziSoundEffect.entries.toSet()
        )
    }
}
