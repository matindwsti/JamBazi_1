package com.example.ui.passandplay

import com.example.game.carddeck.PlayingSuit
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesPhase
import com.example.game.esmfamil.PersianWordNormalizer
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassAndPlayExpandedGamesTest {

    @Test
    fun codenames_spymasterSeesKeycardOnlyWhenUnlocked_andOperativeGetsNullKeycard() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = CodenamesConstants.GAME_ID,
            playerNames = listOf("الف", "ب", "پ", "ت"),
            seed = 101L
        )

        val initial = requireNotNull(controller.uiState.value)
        val cnInitial = requireNotNull(initial.snapshot.activeCodenamesState)
        assertEquals(CodenamesPhase.SPYMASTER_CLUE, cnInitial.phase)
        assertEquals(initial.activePlayerId, initial.pendingPrivacyHandoffForPlayerId)
        assertNull(initial.snapshot.localCodenamesKeycard)

        // Unlock Spymaster curtain -> keycard becomes visible
        controller.confirmPrivacyHandoff()
        val unlocked = requireNotNull(controller.uiState.value)
        assertNull(unlocked.pendingPrivacyHandoffForPlayerId)
        assertNotNull(unlocked.snapshot.localCodenamesKeycard)

        // Pick a valid single-word Persian clue that doesn't collide with any board word
        val boardNorms = cnInitial.cards.map { PersianWordNormalizer.normalize(it.wordFa) }
        val candidates = listOf("کهکشان", "زیردریایی", "اتم", "شطرنج", "مریخ", "آرشیتکت", "سمفونی")
        val safeClue = candidates.first { cand ->
            val norm = PersianWordNormalizer.normalize(cand)
            boardNorms.none { b -> norm == b || norm.contains(b) || b.contains(norm) }
        }

        controller.submitCodenamesClue(safeClue, 2)
        val guessPhase = requireNotNull(controller.uiState.value)
        val cnGuess = requireNotNull(guessPhase.snapshot.activeCodenamesState)
        assertEquals(CodenamesPhase.OPERATIVE_GUESS, cnGuess.phase)
        // Shared board view: NO privacy curtain AND STRICTLY null keycard
        assertNull(guessPhase.pendingPrivacyHandoffForPlayerId)
        assertNull(guessPhase.snapshot.localCodenamesKeycard)

        // Confirming a guess reveals the card cleanly without leaking keycard
        controller.confirmCodenamesGuess(0)
        val afterGuess = requireNotNull(controller.uiState.value)
        assertTrue(requireNotNull(afterGuess.snapshot.activeCodenamesState).cards[0].isRevealedClassic)
        assertNull(afterGuess.snapshot.localCodenamesKeycard)

        controller.clearSession()
        assertNull(controller.uiState.value)
    }

    @Test
    fun codenames_supportsTenPlayersAndRejectsThree() {
        val controller = PassAndPlaySessionController()
        val tenNames = (1..10).map { "بازیکن $it" }
        controller.startMatch(CodenamesConstants.GAME_ID, tenNames, seed = 77L)
        val state = requireNotNull(controller.uiState.value)
        assertEquals(10, state.playerIds.size)
        assertEquals(CodenamesPhase.SPYMASTER_CLUE, requireNotNull(state.snapshot.activeCodenamesState).phase)

        var threw = false
        try {
            controller.startMatch(CodenamesConstants.GAME_ID, listOf("۱", "۲", "۳"), seed = 1L)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Expected 3-player Codenames to throw IllegalArgumentException", threw)
    }

    @Test
    fun uno_hidesHandWhenLocked_unlocksSevenCards_keepsSameSeatUnlocked_andRelocksOnSeatChange() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = UnoConstants.GAME_ID,
            playerNames = listOf("سارا", "علی", "نگار"),
            seed = 202L
        )

        val locked = requireNotNull(controller.uiState.value)
        assertEquals(locked.activePlayerId, locked.pendingPrivacyHandoffForPlayerId)
        assertTrue("Locked Uno hand must be strictly empty", locked.snapshot.localUnoHand.isEmpty())

        controller.confirmPrivacyHandoff()
        val unlocked = requireNotNull(controller.uiState.value)
        assertNull(unlocked.pendingPrivacyHandoffForPlayerId)
        assertEquals(7, unlocked.snapshot.localUnoHand.size)
        val firstSeat = unlocked.activePlayerId

        // Handle rare opening wild color if seeded card happens to be wild
        val unoSt = requireNotNull(unlocked.snapshot.activeUnoState)
        if (unoSt.phase == UnoPhase.OPENING_WILD_COLOR) {
            controller.chooseUnoOpeningWildColor(UnoCardColor.RED)
        }

        // Calling UNO stays on the same seat and does NOT spuriously lock the curtain
        val beforeCall = requireNotNull(controller.uiState.value)
        if (beforeCall.pendingPrivacyHandoffForPlayerId != null) {
            controller.confirmPrivacyHandoff()
        }
        val activeBeforeDraw = requireNotNull(controller.uiState.value).activePlayerId
        controller.callUno()
        val afterCall = requireNotNull(controller.uiState.value)
        assertEquals(activeBeforeDraw, afterCall.activePlayerId)
        assertNull("Same-seat action must remain unlocked", afterCall.pendingPrivacyHandoffForPlayerId)

        // Advance turn by playing a legal card or drawing & passing until seat changes
        val currentState = requireNotNull(afterCall.snapshot.activeUnoState)
        if (currentState.pendingColorRouletteTargetId == activeBeforeDraw) {
            controller.chooseUnoColorRouletteColor(UnoCardColor.BLUE)
        } else if (currentState.pendingWildDrawFourChallenge?.challengerPlayerId == activeBeforeDraw &&
            !currentState.pendingWildDrawFourChallenge.challengeRequested
        ) {
            controller.declineUnoWildDrawFourChallenge()
        } else {
            controller.drawUnoCard()
            val afterDraw = requireNotNull(controller.uiState.value)
            if (afterDraw.activePlayerId == activeBeforeDraw && afterDraw.pendingPrivacyHandoffForPlayerId == null) {
                controller.passUnoAfterDraw()
            }
        }

        val nextTurn = requireNotNull(controller.uiState.value)
        assertNotEquals("Turn should move to next seat", firstSeat, nextTurn.activePlayerId)
        assertEquals(nextTurn.activePlayerId, nextTurn.pendingPrivacyHandoffForPlayerId)
        assertTrue("Hand must clear immediately when relocked", nextTurn.snapshot.localUnoHand.isEmpty())

        controller.clearSession()
        assertNull(controller.uiState.value)
    }

    @Test
    fun uno_supportsEightPlayers() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(UnoConstants.GAME_ID, (1..8).map { "بازیکن $it" }, seed = 88L)
        val st = requireNotNull(controller.uiState.value)
        assertEquals(8, st.playerIds.size)
        assertEquals(st.activePlayerId, st.pendingPrivacyHandoffForPlayerId)
        assertTrue(st.snapshot.localUnoHand.isEmpty())
        controller.confirmPrivacyHandoff()
        assertEquals(7, requireNotNull(controller.uiState.value).snapshot.localUnoHand.size)
    }

    @Test
    fun haftKhabis_locksHand_unlocksCards_andRelocksNextSeat() {
        val controller = PassAndPlaySessionController()
        controller.startMatch(
            gameId = HaftKhabisConstants.GAME_ID,
            playerNames = listOf("مریم", "رضا", "کاوه"),
            seed = 303L
        )

        val locked = requireNotNull(controller.uiState.value)
        assertEquals(locked.activePlayerId, locked.pendingPrivacyHandoffForPlayerId)
        assertTrue(locked.snapshot.localHaftKhabisHand.isEmpty())

        controller.confirmPrivacyHandoff()
        val unlocked = requireNotNull(controller.uiState.value)
        assertNull(unlocked.pendingPrivacyHandoffForPlayerId)
        assertFalse(unlocked.snapshot.localHaftKhabisHand.isEmpty())
        val firstSeat = unlocked.activePlayerId

        val hkSt = requireNotNull(unlocked.snapshot.activeHaftKhabisState)
        if (hkSt.phase == HaftKhabisPhase.OPENING_SUIT_PICK) {
            controller.chooseHaftKhabisOpeningSuit(PlayingSuit.HEARTS)
        }
        val ready = requireNotNull(controller.uiState.value)
        if (ready.pendingPrivacyHandoffForPlayerId != null) {
            controller.confirmPrivacyHandoff()
        }
        controller.drawHaftKhabisCard()
        val afterDraw = requireNotNull(controller.uiState.value)
        if (afterDraw.activePlayerId == firstSeat && afterDraw.pendingPrivacyHandoffForPlayerId == null) {
            controller.passHaftKhabisAfterDraw()
        }

        val next = requireNotNull(controller.uiState.value)
        assertNotEquals(firstSeat, next.activePlayerId)
        assertEquals(next.activePlayerId, next.pendingPrivacyHandoffForPlayerId)
        assertTrue(next.snapshot.localHaftKhabisHand.isEmpty())

        controller.clearSession()
        assertNull(controller.uiState.value)
    }

    @Test
    fun chaharBarg_enforcesTwoOrFourPlayersOnly_andLocksHandsPerSeat() {
        val controller = PassAndPlaySessionController()

        // Must reject 3 players
        var threwForThree = false
        try {
            controller.startMatch(ChaharBargConstants.GAME_ID, listOf("یک", "دو", "سه"), seed = 404L)
        } catch (_: IllegalArgumentException) {
            threwForThree = true
        }
        assertTrue("ChaharBarg Pass-and-Play must reject 3 players", threwForThree)

        // Accepts 2 players
        controller.startMatch(ChaharBargConstants.GAME_ID, listOf("یک", "دو"), seed = 405L)
        val twoP = requireNotNull(controller.uiState.value)
        assertEquals(2, twoP.playerIds.size)
        assertEquals(twoP.activePlayerId, twoP.pendingPrivacyHandoffForPlayerId)
        assertTrue(twoP.snapshot.localChaharBargHand.isEmpty())
        controller.confirmPrivacyHandoff()
        assertEquals(4, requireNotNull(controller.uiState.value).snapshot.localChaharBargHand.size)

        // Accepts 4 players and advances privacy curtain cleanly on first seat action
        controller.startMatch(ChaharBargConstants.GAME_ID, listOf("یک", "دو", "سه", "چهار"), seed = 406L)
        val fourP = requireNotNull(controller.uiState.value)
        assertEquals(4, fourP.playerIds.size)
        val firstSeat = fourP.activePlayerId
        assertEquals(firstSeat, fourP.pendingPrivacyHandoffForPlayerId)
        assertTrue(fourP.snapshot.localChaharBargHand.isEmpty())

        controller.confirmPrivacyHandoff()
        val unlocked = requireNotNull(controller.uiState.value)
        assertEquals(4, unlocked.snapshot.localChaharBargHand.size)
        val firstCard = unlocked.snapshot.localChaharBargHand.first()
        val phase = requireNotNull(unlocked.snapshot.activeChaharBargState).phase
        if (phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE) {
            controller.exposeChaharBargRoubazCard(firstCard.slotRef)
        } else {
            controller.playChaharBargCard(firstCard.slotRef, emptyList())
        }

        val afterFirstAction = requireNotNull(controller.uiState.value)
        assertNotEquals("Expected active seat to rotate to next player", firstSeat, afterFirstAction.activePlayerId)
        assertEquals(afterFirstAction.activePlayerId, afterFirstAction.pendingPrivacyHandoffForPlayerId)
        assertTrue(afterFirstAction.snapshot.localChaharBargHand.isEmpty())

        controller.clearSession()
        assertNull(controller.uiState.value)
    }
}
