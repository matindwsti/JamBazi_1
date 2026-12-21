package com.example.session.games

import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.governance.PlayerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionBotCoordinatorTest {

    private fun firstBotId(): PlayerId = BotPlayerCatalog.catalog.first().playerId

    private fun triggeringEventKey(prefix: String, startIndex: Int = 0): String {
        var idx = startIndex
        while (true) {
            val candidate = "$prefix-$idx"
            if ((candidate.hashCode() and 0x7fffffff) % 100 < 42) {
                return candidate
            }
            idx++
        }
    }

    @Test
    fun triggeredBotEmoteKeys_evictsOldestFifoWhenExceedingCapOf128() {
        val coordinator = SessionBotCoordinator()
        val botId = firstBotId()
        val cap = SessionBotCoordinator.DEFAULT_MAX_TRIGGERED_EMOTE_KEYS
        assertEquals(128, cap)

        for (i in 1..(cap + 5)) {
            coordinator.selectBotEmoteIfAllowed(
                eventKey = "ev-$i",
                botPlayerId = botId,
                candidateEmoteIds = listOf("fire"),
                nowMs = 1_000L + i
            )
        }

        assertEquals(cap, coordinator.trackedEmoteKeyCount())
        // Oldest 5 evicted
        for (i in 1..5) {
            assertFalse("Expected ev-$i to be evicted", coordinator.isEmoteKeyTracked("ev-$i"))
        }
        // Newest 128 retained
        for (i in 6..(cap + 5)) {
            assertTrue("Expected ev-$i to remain tracked", coordinator.isEmoteKeyTracked("ev-$i"))
        }
    }

    @Test
    fun selectBotEmoteIfAllowed_enforcesPerBotCooldownAndRejectsDuplicateOrHuman() {
        val cooldownMs = 5_000L
        val coordinator = SessionBotCoordinator(botEmoteCooldownMs = cooldownMs)
        val bot1 = BotPlayerCatalog.catalog[0].playerId
        val bot2 = BotPlayerCatalog.catalog[1].playerId
        val human = PlayerId("human-1")

        val key1 = triggeringEventKey("bot-em-a")
        val key2 = triggeringEventKey("bot-em-b")
        val key3 = triggeringEventKey("bot-em-c")
        val key4 = triggeringEventKey("bot-em-d")

        // Human players never trigger bot emotes
        assertNull(coordinator.selectBotEmoteIfAllowed(key1, human, listOf("fire"), 10_000L))
        assertFalse(coordinator.isEmoteKeyTracked(key1))

        // First triggering event for bot1 succeeds
        val first = coordinator.selectBotEmoteIfAllowed(key1, bot1, listOf("fire"), 10_000L)
        assertNotNull(first)
        assertEquals("fire", first!!.id)

        // Duplicate key is rejected even after cooldown
        assertNull(coordinator.selectBotEmoteIfAllowed(key1, bot1, listOf("fire"), 10_000L + cooldownMs + 1_000L))

        // Same bot within cooldown is blocked
        assertNull(coordinator.selectBotEmoteIfAllowed(key2, bot1, listOf("fire"), 10_000L + cooldownMs - 1L))

        // Different bot is unaffected by bot1 cooldown
        assertNotNull(coordinator.selectBotEmoteIfAllowed(key3, bot2, listOf("fire"), 10_500L))

        // Same bot after cooldown succeeds
        assertNotNull(coordinator.selectBotEmoteIfAllowed(key4, bot1, listOf("fire"), 10_000L + cooldownMs))
    }

    @Test
    fun turnScheduling_computesDelayOncePerTurnAndResetsOnClear() {
        val coordinator = SessionBotCoordinator()
        var delayCalls = 0

        // First check schedules turn-1 with 300ms delay -> not ready yet
        assertFalse(
            coordinator.isTurnReady("turn-1", nowMs = 1_000L) {
                delayCalls++
                300L
            }
        )
        assertEquals(1, delayCalls)
        assertEquals("turn-1", coordinator.scheduledTurnKey())
        assertEquals(1_300L, coordinator.scheduledTurnReadyAtMs())

        // Same turn before deadline -> does not recompute delay
        assertFalse(
            coordinator.isTurnReady("turn-1", nowMs = 1_299L) {
                delayCalls++
                999L
            }
        )
        assertEquals(1, delayCalls)

        // Same turn at deadline -> ready without recomputing delay
        assertTrue(
            coordinator.isTurnReady("turn-1", nowMs = 1_300L) {
                delayCalls++
                999L
            }
        )
        assertEquals(1, delayCalls)

        // New turn schedules cleanly and recomputes delay
        assertFalse(
            coordinator.isTurnReady("turn-2", nowMs = 2_000L) {
                delayCalls++
                200L
            }
        )
        assertEquals(2, delayCalls)
        assertEquals("turn-2", coordinator.scheduledTurnKey())
        assertEquals(2_200L, coordinator.scheduledTurnReadyAtMs())

        // Clear resets schedule so even the same key schedules again
        coordinator.clearScheduledTurn()
        assertNull(coordinator.scheduledTurnKey())
        assertEquals(0L, coordinator.scheduledTurnReadyAtMs())
        assertFalse(
            coordinator.isTurnReady("turn-2", nowMs = 2_500L) {
                delayCalls++
                100L
            }
        )
        assertEquals(3, delayCalls)
    }

    @Test
    fun clearForRematchAndClearAll_resetStateWhilePreservingSpeedPreference() {
        val coordinator = SessionBotCoordinator(botEmoteCooldownMs = 60_000L)
        val bot = firstBotId()
        val key = triggeringEventKey("rematch-em")

        coordinator.setAnimationSpeed(GameAnimationSpeed.FAST)
        assertFalse(coordinator.isTurnReady("t-1", nowMs = 1_000L) { 500L })
        assertNotNull(coordinator.selectBotEmoteIfAllowed(key, bot, listOf("fire"), 1_000L))
        assertEquals(1, coordinator.trackedEmoteKeyCount())

        coordinator.clearForRematch()
        assertNull(coordinator.scheduledTurnKey())
        assertEquals(0, coordinator.trackedEmoteKeyCount())
        assertEquals(GameAnimationSpeed.FAST, coordinator.currentAnimationSpeed())
        // Cooldown cleared so same event key can trigger again right away
        assertNotNull(coordinator.selectBotEmoteIfAllowed(key, bot, listOf("fire"), 1_050L))

        coordinator.clearAll()
        assertNull(coordinator.scheduledTurnKey())
        assertEquals(0, coordinator.trackedEmoteKeyCount())
        assertEquals(GameAnimationSpeed.FAST, coordinator.currentAnimationSpeed())
    }
}
