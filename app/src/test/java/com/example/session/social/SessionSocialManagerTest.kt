package com.example.session.social

import com.example.governance.PlayerId
import com.example.session.RoomSocialLimits
import com.example.session.TabletopEmoteDefinition
import com.example.session.TabletopEmotes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionSocialManagerTest {

    private fun testEmote(id: String, emoji: String = "🔥", phrase: String = "تست"): TabletopEmoteDefinition =
        TabletopEmoteDefinition(id = id, emoji = emoji, phraseFa = phrase)

    @Test
    fun recordChatMessage_enforcesMaxChatHistoryCapInFifoOrder() {
        val manager = SessionSocialManager()
        val total = RoomSocialLimits.MAX_CHAT_HISTORY + 5

        for (i in 1..total) {
            manager.recordChatMessage(
                id = "c-$i",
                senderPlayerId = PlayerId("p-$i"),
                displayName = "کاربر $i",
                avatarToken = "av-$i",
                text = "پیام $i",
                nowMs = 1_000L + i,
                isLocal = i % 2 == 0
            )
        }

        val messages = manager.chatMessages()
        assertEquals(RoomSocialLimits.MAX_CHAT_HISTORY, messages.size)
        assertEquals("c-6", messages.first().id)
        assertEquals("c-$total", messages.last().id)
    }

    @Test
    fun recordFloatingReaction_enforcesMaxFloatingReactionsCapInFifoOrder() {
        val manager = SessionSocialManager()
        val total = RoomSocialLimits.MAX_FLOATING_REACTIONS + 4

        for (i in 1..total) {
            manager.recordFloatingReaction(
                id = "r-$i",
                senderPlayerId = PlayerId("p-$i"),
                displayName = "کاربر $i",
                emoji = "🔥",
                nowMs = 2_000L + i
            )
        }

        val reactions = manager.activeReactions()
        assertEquals(RoomSocialLimits.MAX_FLOATING_REACTIONS, reactions.size)
        assertEquals("r-5", reactions.first().id)
        assertEquals("r-$total", reactions.last().id)
    }

    @Test
    fun recordTabletopEmote_enforcesCapAndReplacesPreviousFromSameSender() {
        val manager = SessionSocialManager()
        val max = TabletopEmotes.MAX_ACTIVE_EMOTES
        val sender1 = PlayerId("p-1")

        manager.recordTabletopEmote("e-1a", sender1, "بازیکن ۱", testEmote("fire"), nowMs = 1_000L)
        manager.recordTabletopEmote("e-1b", sender1, "بازیکن ۱", testEmote("gg", "👏"), nowMs = 1_050L)

        assertEquals(1, manager.activeEmotes().size)
        assertEquals("e-1b", manager.activeEmotes().single().id)
        assertEquals("gg", manager.activeEmotes().single().emoteId)

        for (i in 2..(max + 2)) {
            manager.recordTabletopEmote(
                id = "e-$i",
                senderPlayerId = PlayerId("p-$i"),
                displayName = "بازیکن $i",
                def = testEmote("em-$i"),
                nowMs = 1_050L + i
            )
        }

        val emotes = manager.activeEmotes()
        assertEquals(max, emotes.size)
        assertEquals("e-${max + 2}", emotes.last().id)
        assertTrue(emotes.none { it.id == "e-1b" })
    }

    @Test
    fun pruneExpired_removesEntriesAtOrPastTtlOnly() {
        val manager = SessionSocialManager()
        val baseMs = 10_000L

        manager.recordFloatingReaction("r-old", PlayerId("p1"), "یک", "🔥", nowMs = baseMs)
        manager.recordFloatingReaction("r-new", PlayerId("p2"), "دو", "😂", nowMs = baseMs + 1_000L)
        manager.recordTabletopEmote("e-old", PlayerId("p1"), "یک", testEmote("fire"), nowMs = baseMs)
        manager.recordTabletopEmote("e-new", PlayerId("p2"), "دو", testEmote("gg"), nowMs = baseMs + 1_000L)

        // Just before emote TTL: both remain
        manager.pruneExpired(baseMs + TabletopEmotes.EMOTE_TTL_MS - 1L)
        assertEquals(2, manager.activeEmotes().size)
        assertEquals(2, manager.activeReactions().size)

        // Exactly at emote TTL: older emote expires, newer stays
        manager.pruneExpired(baseMs + TabletopEmotes.EMOTE_TTL_MS)
        assertEquals(listOf("e-new"), manager.activeEmotes().map { it.id })

        // Exactly at reaction TTL: older reaction expires, newer stays
        manager.pruneExpired(baseMs + RoomSocialLimits.REACTION_TTL_MS)
        assertEquals(listOf("r-new"), manager.activeReactions().map { it.id })
    }

    @Test
    fun recordMethods_pruneExpiredEntriesBeforeInserting() {
        val manager = SessionSocialManager()
        val t0 = 5_000L
        val later = t0 + maxOf(RoomSocialLimits.REACTION_TTL_MS, TabletopEmotes.EMOTE_TTL_MS) + 100L

        manager.recordFloatingReaction("r-old", PlayerId("p1"), "یک", "🔥", nowMs = t0)
        manager.recordTabletopEmote("e-old", PlayerId("p1"), "یک", testEmote("fire"), nowMs = t0)

        manager.recordChatMessage(
            id = "c-1",
            senderPlayerId = PlayerId("p2"),
            displayName = "دو",
            avatarToken = "",
            text = "سلام",
            nowMs = later,
            isLocal = true
        )

        assertTrue(manager.activeReactions().isEmpty())
        assertTrue(manager.activeEmotes().isEmpty())
        assertEquals(listOf("c-1"), manager.chatMessages().map { it.id })
    }

    @Test
    fun getters_returnDefensiveImmutableSnapshots() {
        val manager = SessionSocialManager()
        manager.recordChatMessage("c-1", PlayerId("p1"), "یک", "", "اول", 1_000L, true)
        manager.recordFloatingReaction("r-1", PlayerId("p1"), "یک", "🔥", 1_000L)
        manager.recordTabletopEmote("e-1", PlayerId("p1"), "یک", testEmote("fire"), 1_000L)

        val chatSnap1 = manager.chatMessages()
        val rxSnap1 = manager.activeReactions()
        val emSnap1 = manager.activeEmotes()

        manager.recordChatMessage("c-2", PlayerId("p2"), "دو", "", "دوم", 1_100L, false)
        manager.recordFloatingReaction("r-2", PlayerId("p2"), "دو", "👏", 1_100L)
        manager.recordTabletopEmote("e-2", PlayerId("p2"), "دو", testEmote("gg"), 1_100L)

        val chatSnap2 = manager.chatMessages()
        val rxSnap2 = manager.activeReactions()
        val emSnap2 = manager.activeEmotes()

        assertNotSame(chatSnap1, chatSnap2)
        assertNotSame(rxSnap1, rxSnap2)
        assertNotSame(emSnap1, emSnap2)
        assertEquals(1, chatSnap1.size)
        assertEquals(1, rxSnap1.size)
        assertEquals(1, emSnap1.size)
        assertEquals(2, chatSnap2.size)
        assertEquals(2, rxSnap2.size)
        assertEquals(2, emSnap2.size)
    }

    @Test
    fun clearEmotesAndClear_resetExpectedStateOnly() {
        val manager = SessionSocialManager()
        manager.recordChatMessage("c-1", PlayerId("p1"), "یک", "", "سلام", 1_000L, true)
        manager.recordFloatingReaction("r-1", PlayerId("p1"), "یک", "🔥", 1_000L)
        manager.recordTabletopEmote("e-1", PlayerId("p1"), "یک", testEmote("fire"), 1_000L)

        manager.clearEmotes()
        assertTrue(manager.activeEmotes().isEmpty())
        assertEquals(1, manager.chatMessages().size)
        assertEquals(1, manager.activeReactions().size)

        manager.clear()
        assertTrue(manager.chatMessages().isEmpty())
        assertTrue(manager.activeReactions().isEmpty())
        assertTrue(manager.activeEmotes().isEmpty())
    }
}
