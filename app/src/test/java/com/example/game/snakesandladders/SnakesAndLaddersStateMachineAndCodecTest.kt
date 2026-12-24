package com.example.game.snakesandladders

import com.example.core.gameapi.ConfigValidationResult
import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodecException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

class SnakesAndLaddersStateMachineAndCodecTest {

    private fun makeParticipants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun makeContext(seq: Long = 1L): GameSessionContext =
        GameSessionContext(
            roomId = com.example.governance.RoomId("sl-room-test"),
            governanceMode = com.example.governance.RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = emptyMap(),
            logIndex = seq,
            logTerm = 1L
        )

    private fun roll(
        sm: SnakesAndLaddersStateMachine,
        playerId: PlayerId,
        seq: Long
    ): GameTransitionOutcome =
        sm.applyCommand(
            context = makeContext(seq),
            actionId = ActionId("sl-roll-$seq"),
            command = SnakesAndLaddersCommand.RollDice(actorPlayerId = playerId)
        )

    private fun swap(
        sm: SnakesAndLaddersStateMachine,
        actorId: PlayerId,
        targetId: String?,
        seq: Long
    ): GameTransitionOutcome =
        sm.applyCommand(
            context = makeContext(seq),
            actionId = ActionId("sl-swap-$seq"),
            command = SnakesAndLaddersCommand.ChooseSwapTarget(
                actorPlayerId = actorId,
                targetPlayerId = targetId
            )
        )

    @Test
    fun boardGeometryAndIntegrity_serpentineCoordsExactAndZeroCollisionsOrCycles() {
        assertEquals(GridCoord(9, 0), SnakesAndLaddersBoard.tileToGridCoord(1))
        assertEquals(GridCoord(9, 9), SnakesAndLaddersBoard.tileToGridCoord(10))
        assertEquals(GridCoord(8, 9), SnakesAndLaddersBoard.tileToGridCoord(11))
        assertEquals(GridCoord(8, 0), SnakesAndLaddersBoard.tileToGridCoord(20))
        assertEquals(GridCoord(0, 0), SnakesAndLaddersBoard.tileToGridCoord(100))

        // Round-trip every tile 1..100
        for (tile in 1..100) {
            val coord = SnakesAndLaddersBoard.tileToGridCoord(tile)
            assertEquals(tile, SnakesAndLaddersBoard.gridCoordToTile(coord.rowFromTop, coord.colFromLeft))
            val norm = SnakesAndLaddersBoard.tileCenterNormalized(tile)
            assertTrue(norm.xNorm in 0f..1f)
            assertTrue(norm.yNorm in 0f..1f)
        }

        // Layout counts & zero collisions/cycles
        assertEquals(8, SnakesAndLaddersBoard.LADDERS.size)
        assertEquals(8, SnakesAndLaddersBoard.SNAKES.size)
        assertEquals(8, SnakesAndLaddersBoard.SPECIAL_TILES.size)
        assertTrue(SnakesAndLaddersBoard.validateBoardIntegrity().isEmpty())
    }

    @Test
    fun classicRules_ladderClimbSnakeBiteAndUnauthorizedActorRejection() {
        val participants = makeParticipants(2)
        val sm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(
                mode = SnakesAndLaddersMode.CLASSIC,
                finishRule = SnakesAndLaddersFinishRule.BOUNCE_BACK,
                extraTurnOnSix = true,
                tripleSixForfeitsTurn = true
            ),
            initialParticipants = participants,
            matchSeed = byteArrayOf(1, 2, 3, 4),
            // p1 rolls 4 -> ladder 4->14; p2 tries out-of-turn (rejected), rolls 5; p1 rolls 2 -> 16 -> snake 16->6
            fixedDiceSequence = listOf(4, 5, 2)
        )

        val wrongActor = roll(sm, PlayerId("p2"), seq = 1L)
        assertTrue(wrongActor is GameTransitionOutcome.Rejected)

        assertTrue(roll(sm, PlayerId("p1"), seq = 2L) is GameTransitionOutcome.Applied)
        assertEquals(14, sm.state.playerById(PlayerId("p1"))!!.position)
        assertEquals(1, sm.state.playerById(PlayerId("p1"))!!.laddersClimbed)
        assertEquals(4 to 14, sm.state.lastEvent!!.climbedLadder)
        assertEquals(PlayerId("p2"), sm.state.activePlayer!!.playerId)

        assertTrue(roll(sm, PlayerId("p2"), seq = 3L) is GameTransitionOutcome.Applied)
        assertEquals(5, sm.state.playerById(PlayerId("p2"))!!.position)

        assertTrue(roll(sm, PlayerId("p1"), seq = 4L) is GameTransitionOutcome.Applied)
        assertEquals(6, sm.state.playerById(PlayerId("p1"))!!.position)
        assertEquals(1, sm.state.playerById(PlayerId("p1"))!!.snakesBitten)
        assertEquals(16 to 6, sm.state.lastEvent!!.bittenBySnake)
    }

    @Test
    fun finishRules_bounceBackVsExactStayAt98Plus5() {
        val bounce = SnakesAndLaddersStateMachine.computeTargetPosition(
            fromPosition = 98,
            diceValue = 5,
            finishRule = SnakesAndLaddersFinishRule.BOUNCE_BACK
        )
        assertEquals(97 to true, bounce)

        val exactStay = SnakesAndLaddersStateMachine.computeTargetPosition(
            fromPosition = 98,
            diceValue = 5,
            finishRule = SnakesAndLaddersFinishRule.EXACT_STAY
        )
        assertEquals(98 to false, exactStay)

        val exactWin = SnakesAndLaddersStateMachine.computeTargetPosition(
            fromPosition = 98,
            diceValue = 2,
            finishRule = SnakesAndLaddersFinishRule.EXACT_STAY
        )
        assertEquals(100 to false, exactWin)
    }

    @Test
    fun bonusRollOnSix_andTripleSixForfeitsTurnWithoutMovingThirdRoll() {
        val sm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(
                mode = SnakesAndLaddersMode.CLASSIC,
                extraTurnOnSix = true,
                tripleSixForfeitsTurn = true
            ),
            initialParticipants = makeParticipants(2),
            matchSeed = byteArrayOf(7, 8, 9),
            // p1 rolls 6 (0->6), 6 (6->12), 6 (forfeits! stays on 12, turn passes to p2)
            fixedDiceSequence = listOf(6, 6, 6)
        )

        roll(sm, PlayerId("p1"), seq = 1L)
        assertEquals(6, sm.state.playerById(PlayerId("p1"))!!.position)
        assertEquals(PlayerId("p1"), sm.state.activePlayer!!.playerId)
        assertTrue(sm.state.lastEvent!!.extraTurnGranted)

        roll(sm, PlayerId("p1"), seq = 2L)
        assertEquals(12, sm.state.playerById(PlayerId("p1"))!!.position)
        assertEquals(PlayerId("p1"), sm.state.activePlayer!!.playerId)
        assertEquals(2, sm.state.consecutiveSixes)

        roll(sm, PlayerId("p1"), seq = 3L)
        assertEquals(12, sm.state.playerById(PlayerId("p1"))!!.position)
        assertTrue(sm.state.lastEvent!!.tripleSixForfeited)
        assertFalse(sm.state.lastEvent!!.extraTurnGranted)
        assertEquals(0, sm.state.consecutiveSixes)
        assertEquals(PlayerId("p2"), sm.state.activePlayer!!.playerId)
    }

    @Test
    fun partyChallenge_shieldBlocksSnakeAndConsumesCharge_andBonusRollTileGrantsExtraTurn() {
        // p1: 0+6=6 (bonus 6), 6+6=12 (SHIELD + bonus 6), 12+4=16 (snake 16->6 BLOCKED by shield -> stays 16, shield consumed)
        val sm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(
                mode = SnakesAndLaddersMode.PARTY_CHALLENGE,
                extraTurnOnSix = true,
                tripleSixForfeitsTurn = false
            ),
            initialParticipants = makeParticipants(2),
            matchSeed = byteArrayOf(11, 22, 33),
            fixedDiceSequence = listOf(6, 6, 4)
        )

        roll(sm, PlayerId("p1"), seq = 1L)
        roll(sm, PlayerId("p1"), seq = 2L)
        assertEquals(12, sm.state.playerById(PlayerId("p1"))!!.position)
        assertEquals(1, sm.state.playerById(PlayerId("p1"))!!.shields)
        assertEquals(SnakesAndLaddersSpecialTile.SHIELD, sm.state.lastEvent!!.triggeredSpecial)

        roll(sm, PlayerId("p1"), seq = 3L)
        val p1 = sm.state.playerById(PlayerId("p1"))!!
        assertEquals(16, p1.position)
        assertEquals(0, p1.shields)
        assertEquals(1, p1.shieldsUsed)
        assertEquals(0, p1.snakesBitten)
        assertTrue(sm.state.lastEvent!!.blockedByShield)

        // Bonus roll tile check at 22 (with extraTurnOnSix = false to prove tile itself grants roll)
        val bonusSm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(
                mode = SnakesAndLaddersMode.PARTY_CHALLENGE,
                extraTurnOnSix = false,
                tripleSixForfeitsTurn = false
            ),
            initialParticipants = makeParticipants(2),
            matchSeed = byteArrayOf(4, 5, 6),
            // p1: 0+4->14 (ladder), p2: 0+3=3, p1: 14+3=17, p2: 3+1=4->14, p1: 17+5=22 (BONUS_ROLL -> extra turn!)
            fixedDiceSequence = listOf(4, 3, 3, 1, 5)
        )
        roll(bonusSm, PlayerId("p1"), seq = 1L) // 14
        roll(bonusSm, PlayerId("p2"), seq = 2L) // 3
        roll(bonusSm, PlayerId("p1"), seq = 3L) // 17
        roll(bonusSm, PlayerId("p2"), seq = 4L) // 14
        roll(bonusSm, PlayerId("p1"), seq = 5L) // 22 BONUS_ROLL
        assertEquals(22, bonusSm.state.playerById(PlayerId("p1"))!!.position)
        assertEquals(SnakesAndLaddersSpecialTile.BONUS_ROLL, bonusSm.state.lastEvent!!.triggeredSpecial)
        assertTrue(bonusSm.state.lastEvent!!.extraTurnGranted)
        assertEquals(PlayerId("p1"), bonusSm.state.activePlayer!!.playerId)
    }

    @Test
    fun partyChallenge_swapChoiceAndSkip_andBotDecisions() {
        // Bring p1 to tile 33 (SWAP_CHOICE) while p2 is behind on 5 (then test HARD bot leading vs trailing)
        val sm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(
                mode = SnakesAndLaddersMode.PARTY_CHALLENGE,
                extraTurnOnSix = false,
                tripleSixForfeitsTurn = false
            ),
            initialParticipants = makeParticipants(2),
            matchSeed = byteArrayOf(9, 9, 9),
            // p1: 0+9->31 (via 6,3), p2: 0+5=5, p1: 31+2=33 (SWAP_CHOICE!)
            // Actually extraTurnOnSix=false, so alternating: p1:4->14, p2:5, p1:9->31? No, dice is 1..6.
            // Use ladder 9->31:
            // p1: 5 (pos 5), p2: 5 (pos 5), p1: 4 (pos 9->31), p2: 1 (pos 6), p1: 2 (pos 33 SWAP_CHOICE!)
            fixedDiceSequence = listOf(5, 5, 4, 1, 2)
        )
        roll(sm, PlayerId("p1"), seq = 1L) // 5
        roll(sm, PlayerId("p2"), seq = 2L) // 5
        roll(sm, PlayerId("p1"), seq = 3L) // 9->31
        roll(sm, PlayerId("p2"), seq = 4L) // 6
        roll(sm, PlayerId("p1"), seq = 5L) // 33 SWAP_CHOICE

        assertEquals(SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE, sm.state.phase)
        assertEquals(PlayerId("p1"), sm.state.activePlayer!!.playerId)
        // HARD bot is leading (33 > 6), so it skips swap!
        assertNull(SnakesAndLaddersBot.chooseSwapTargetId(sm.state, BotDifficulty.HARD))

        // Invalid self-swap rejected
        assertTrue(swap(sm, PlayerId("p1"), "p1", seq = 6L) is GameTransitionOutcome.Rejected)

        // Swapping with p2 swaps positions (p1 -> 6, p2 -> 33)
        assertTrue(swap(sm, PlayerId("p1"), "p2", seq = 7L) is GameTransitionOutcome.Applied)
        assertEquals(6, sm.state.playerById(PlayerId("p1"))!!.position)
        assertEquals(33, sm.state.playerById(PlayerId("p2"))!!.position)
        assertEquals(1, sm.state.playerById(PlayerId("p1"))!!.swapsMade)
        assertEquals(SnakesAndLaddersPhase.AWAITING_ROLL, sm.state.phase)

        // Verify HARD bot chooses leader ahead when trailing
        val trailingState = sm.state.copy(
            phase = SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE,
            activeSeatIndex = 0
        )
        assertEquals("p2", SnakesAndLaddersBot.chooseSwapTargetId(trailingState, BotDifficulty.HARD))
        assertEquals("p2", SnakesAndLaddersBot.chooseSwapTargetId(trailingState, BotDifficulty.MEDIUM))

        // Verify skip swap works cleanly
        val smSkip = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(
                mode = SnakesAndLaddersMode.PARTY_CHALLENGE,
                extraTurnOnSix = false
            ),
            initialParticipants = makeParticipants(2),
            matchSeed = byteArrayOf(9, 9, 9),
            fixedDiceSequence = listOf(5, 5, 4, 1, 2)
        )
        roll(smSkip, PlayerId("p1"), seq = 1L)
        roll(smSkip, PlayerId("p2"), seq = 2L)
        roll(smSkip, PlayerId("p1"), seq = 3L)
        roll(smSkip, PlayerId("p2"), seq = 4L)
        roll(smSkip, PlayerId("p1"), seq = 5L)
        assertTrue(swap(smSkip, PlayerId("p1"), null, seq = 6L) is GameTransitionOutcome.Applied)
        assertEquals(33, smSkip.state.playerById(PlayerId("p1"))!!.position)
        assertEquals(6, smSkip.state.playerById(PlayerId("p2"))!!.position)
        assertEquals(PlayerId("p2"), smSkip.state.activePlayer!!.playerId)
    }

    @Test
    fun partyChallenge_freezeTurnSkipsNextTurnCleanlyWithoutDeadlock() {
        // Bring p1 to tile 45 (FREEZE_TURN):
        // p1: 4->14, p2: 1, p1: 5->19, p2: 1->2, p1: 2->21->42, p2: 1->3, p1: 3->45 (FREEZE_TURN)
        val sm = SnakesAndLaddersStateMachine(
            config = SnakesAndLaddersRulesConfig(
                mode = SnakesAndLaddersMode.PARTY_CHALLENGE,
                extraTurnOnSix = false
            ),
            initialParticipants = makeParticipants(2),
            matchSeed = byteArrayOf(3, 1, 4),
            fixedDiceSequence = listOf(4, 1, 5, 1, 2, 1, 3, 2)
        )
        roll(sm, PlayerId("p1"), seq = 1L) // 14
        roll(sm, PlayerId("p2"), seq = 2L) // 1
        roll(sm, PlayerId("p1"), seq = 3L) // 19
        roll(sm, PlayerId("p2"), seq = 4L) // 2
        roll(sm, PlayerId("p1"), seq = 5L) // 21->42
        roll(sm, PlayerId("p2"), seq = 6L) // 3
        roll(sm, PlayerId("p1"), seq = 7L) // 45 FREEZE_TURN

        assertEquals(45, sm.state.playerById(PlayerId("p1"))!!.position)
        assertEquals(1, sm.state.playerById(PlayerId("p1"))!!.frozenTurns)
        assertEquals(SnakesAndLaddersSpecialTile.FREEZE_TURN, sm.state.lastEvent!!.triggeredSpecial)
        assertEquals(PlayerId("p2"), sm.state.activePlayer!!.playerId)

        // When p2 rolls, p1's frozen turn is auto-skipped & decremented, returning turn to p2!
        roll(sm, PlayerId("p2"), seq = 8L) // p2 moves to 5
        assertEquals(0, sm.state.playerById(PlayerId("p1"))!!.frozenTurns)
        assertEquals(PlayerId("p2"), sm.state.activePlayer!!.playerId)
        assertTrue(sm.state.eventHistory.any { it.skippedFrozenTurn && it.actorId == PlayerId("p1") })
    }

    @Test
    fun fourPlayerSimulatedMatch_reachesFinishedDeterministicallyWithSameSeed() {
        fun playFullMatch(seed: ByteArray): SnakesAndLaddersState {
            val sm = SnakesAndLaddersStateMachine(
                config = SnakesAndLaddersRulesConfig(mode = SnakesAndLaddersMode.PARTY_CHALLENGE),
                initialParticipants = makeParticipants(4),
                matchSeed = seed
            )
            var seq = 1L
            while (!sm.isMatchFinished && seq <= 1_000L) {
                val cmd = SnakesAndLaddersBot.chooseNextCommand(sm.state, BotDifficulty.HARD)
                assertNotNull(cmd)
                val outcome = sm.applyCommand(makeContext(seq), ActionId("sim-$seq"), cmd!!)
                assertTrue("Command failed at seq=$seq: $outcome", outcome is GameTransitionOutcome.Applied)
                seq++
            }
            assertTrue("Match should finish within 1000 actions", sm.isMatchFinished)
            return sm.state
        }

        val run1 = playFullMatch(byteArrayOf(42, 43, 44, 45))
        val run2 = playFullMatch(byteArrayOf(42, 43, 44, 45))
        assertEquals(run1.winnerPlayerId, run2.winnerPlayerId)
        assertEquals(run1.rankedPlayerIds, run2.rankedPlayerIds)
        assertEquals(run1.turnNumber, run2.turnNumber)
        assertEquals(100, run1.playerById(run1.winnerPlayerId!!)!!.position)
        assertEquals(4, run1.standings.size)
        assertEquals(1, run1.standings.first().rank)
    }

    @Test
    fun binaryCodec_roundTripsCommandsAndRejectsMalformedOrOversizedPayloads() {
        val rollCmd = SnakesAndLaddersCommand.RollDice(PlayerId("player-fa-۱"))
        val decodedRoll = SnakesAndLaddersBinaryCodec.decodePayload(
            SnakesAndLaddersBinaryCodec.encodePayload(rollCmd)
        )
        assertEquals(rollCmd, decodedRoll)

        val swapTarget = SnakesAndLaddersCommand.ChooseSwapTarget(PlayerId("p1"), "p3")
        assertEquals(
            swapTarget,
            SnakesAndLaddersBinaryCodec.decodePayload(SnakesAndLaddersBinaryCodec.encodePayload(swapTarget))
        )

        val swapSkip = SnakesAndLaddersCommand.ChooseSwapTarget(PlayerId("p1"), null)
        assertEquals(
            swapSkip,
            SnakesAndLaddersBinaryCodec.decodePayload(SnakesAndLaddersBinaryCodec.encodePayload(swapSkip))
        )

        // Wrong magic
        val badMagic = SnakesAndLaddersBinaryCodec.encodePayload(rollCmd).copyOf()
        badMagic[0] = 0
        assertThrowsCodec { SnakesAndLaddersBinaryCodec.decodePayload(badMagic) }

        // Trailing bytes
        val withTrailing = SnakesAndLaddersBinaryCodec.encodePayload(rollCmd) + byteArrayOf(0x01)
        assertThrowsCodec { SnakesAndLaddersBinaryCodec.decodePayload(withTrailing) }

        // Truncated
        assertThrowsCodec { SnakesAndLaddersBinaryCodec.decodePayload(byteArrayOf(1, 2, 3)) }

        // Oversized
        assertThrowsCodec {
            SnakesAndLaddersBinaryCodec.decodePayload(ByteArray(SnakesAndLaddersBinaryCodec.MAX_PAYLOAD_BYTES + 1))
        }

        // Invalid UTF-8 bytes inside playerId
        val badUtf8 = ByteBuffer.allocate(4 + 4 + 1 + 4 + 2)
            .putInt(SnakesAndLaddersBinaryCodec.MAGIC)
            .putInt(SnakesAndLaddersBinaryCodec.schemaVersion)
            .put(1.toByte())
            .putInt(2)
            .put(0xC3.toByte())
            .put(0x28.toByte())
            .array()
        assertThrowsCodec { SnakesAndLaddersBinaryCodec.decodePayload(badUtf8) }

        // Plugin validation sanity
        val plugin = SnakesAndLaddersGamePlugin()
        assertEquals(ConfigValidationResult.Valid, plugin.validateConfig(plugin.defaultConfig(), 4))
        assertTrue(plugin.validateConfig(plugin.defaultConfig(), 1) is ConfigValidationResult.Invalid)
        assertTrue(plugin.validateConfig(plugin.defaultConfig(), 5) is ConfigValidationResult.Invalid)
    }

    private fun assertThrowsCodec(block: () -> Unit) {
        var threw = false
        try {
            block()
        } catch (_: PayloadEnvelopeCodecException) {
            threw = true
        }
        assertTrue("Expected PayloadEnvelopeCodecException", threw)
    }
}
