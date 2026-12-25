package com.example.game.sheryadetnare

import com.example.core.gameapi.ConfigValidationResult
import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.raft.model.PayloadEnvelopeCodecException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class SherYadetNareEngineAndBankTest {

    private val p1 = PlayerId("player-1")
    private val p2 = PlayerId("player-2")
    private val p3 = PlayerId("player-3")

    private fun participants(ids: List<PlayerId>): List<GameParticipantSnapshot> =
        ids.mapIndexed { idx, id ->
            GameParticipantSnapshot(
                playerId = id,
                displayName = "بازیکن ${idx + 1}",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun ctx(parts: List<GameParticipantSnapshot>): GameSessionContext =
        GameSessionContext(
            roomId = RoomId("room-syn"),
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = parts.associateBy { it.playerId },
            logIndex = actionSeq,
            logTerm = 1L
        )

    private var actionSeq = 1L
    private fun nextActionId(): ActionId = ActionId("act-${actionSeq++}")

    @Test
    fun poetryBank_hasExact150AuthenticUniqueBalancedEntries() {
        val all = PersianPoetryBank.allCouplets
        assertEquals(150, all.size)

        val uniqueIds = all.map { it.id }.toSet()
        assertEquals("Duplicate couplet IDs detected", 150, uniqueIds.size)

        val uniqueCouplets = all.map {
            "${it.firstHemistichFa.trim()}|${it.secondHemistichFa.trim()}"
        }.toSet()
        assertEquals("Duplicate couplet text detected", 150, uniqueCouplets.size)

        for (collection in PoetryCollection.entries) {
            val inCollection = all.filter { it.collection == collection }
            assertEquals("Expected 30 couplets in $collection", 30, inCollection.size)
            for (difficulty in PoetryDifficulty.entries) {
                val count = inCollection.count { it.difficulty == difficulty }
                assertEquals("Expected 10 $difficulty couplets in $collection", 10, count)
            }
        }

        for (entry in all) {
            assertTrue("Blank poet for ${entry.id}", entry.poetNameFa.isNotBlank())
            assertTrue("Blank hint for ${entry.id}", entry.hintTextFa.isNotBlank())
            assertTrue("Blank missing phrase for ${entry.id}", entry.missingPhraseFa.isNotBlank())

            val inFirst = entry.firstHemistichFa.contains(entry.missingPhraseFa)
            val inSecond = entry.secondHemistichFa.contains(entry.missingPhraseFa)
            assertTrue(
                "missingPhraseFa '${entry.missingPhraseFa}' not verbatim in couplet ${entry.id}",
                inFirst || inSecond
            )

            val maskedCombined = "${entry.maskedFirstHemistichFa} / ${entry.maskedSecondHemistichFa}"
            assertTrue(
                "Masked prompt missing blank marker for ${entry.id}",
                maskedCombined.contains(SherYadetNareConstants.BLANK_MARKER_FA)
            )

            assertEquals("Expected 3 distractors for ${entry.id}", 3, entry.distractorsFa.size)
            assertEquals(
                "Distractors must be distinct for ${entry.id}",
                3,
                entry.distractorsFa.map { it.trim() }.toSet().size
            )
            assertTrue(
                "Distractor blank or equals answer for ${entry.id}",
                entry.distractorsFa.none { it.isBlank() || it.trim() == entry.missingPhraseFa.trim() }
            )
        }
    }

    @Test
    fun missingWordChoice_fullMatchProgressionHintScoringAndStreak() {
        val seed = byteArrayOf(11, 22, 33, 44, 55, 66)
        val parts = participants(listOf(p1, p2))
        val sm = SherYadetNareStateMachine(
            config = SherYadetNareRulesConfig(
                mode = SherYadetNareMode.MISSING_WORD_CHOICE,
                roundsPerPlayer = 3,
                turnDurationSec = 30,
                hintsPerPlayer = 2
            ),
            initialParticipants = parts,
            matchSeed = seed
        )

        var clock = 1_000L

        // Round 1 - P1 uses 50/50 hint, rejects eliminated option & double hint, answers correctly (EASY: 70% of 10 = 7)
        assertEquals(SherYadetNarePhase.AWAITING_ANSWER, sm.state.phase)
        assertEquals(p1, sm.state.activePlayerId)
        assertEquals(PoetryDifficulty.EASY, sm.state.currentPrompt!!.couplet.difficulty)

        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.UseHint(p2, clock)
            ) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.UseHint(p1, clock)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(2, sm.state.eliminatedOptionIndices.size)
        val correctIdx1 = sm.state.currentPrompt!!.correctOptionIndex
        assertFalse(correctIdx1 in sm.state.eliminatedOptionIndices)

        // Reject double hint
        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.UseHint(p1, clock + 100)
            ) is GameTransitionOutcome.Rejected
        )
        // Reject eliminated option
        val eliminatedIdx = sm.state.eliminatedOptionIndices.first()
        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.SubmitChoice(p1, eliminatedIdx, clock + 200)
            ) is GameTransitionOutcome.Rejected
        )

        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.SubmitChoice(p1, correctIdx1, clock + 500)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(SherYadetNareOutcome.CORRECT_WITH_HINT, sm.state.lastTurnRecord!!.outcome)
        assertEquals(7, sm.state.lastTurnRecord!!.pointsAwarded)
        assertEquals(0, sm.state.lastTurnRecord!!.streakBonusAwarded)
        assertEquals(7, sm.state.players[p1]!!.score)
        assertEquals(1, sm.state.players[p1]!!.hintsRemaining)

        clock += 2_000L
        sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.AdvanceNextTurn(p1, clock))

        // Round 1 - P2 answers wrongly (0 pts, streak reset)
        assertEquals(p2, sm.state.activePlayerId)
        val p2WrongIdx = (0..3).first { it != sm.state.currentPrompt!!.correctOptionIndex }
        sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.SubmitChoice(p2, p2WrongIdx, clock + 500))
        assertEquals(SherYadetNareOutcome.WRONG_ANSWER, sm.state.lastTurnRecord!!.outcome)
        assertEquals(0, sm.state.players[p2]!!.score)
        assertEquals(0, sm.state.players[p2]!!.currentStreak)

        clock += 2_000L
        sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.AdvanceNextTurn(p2, clock))

        // Round 2 - P1 answers MEDIUM correctly without hint (20 + 5 streak bonus = 25, total = 32)
        assertEquals(p1, sm.state.activePlayerId)
        assertEquals(PoetryDifficulty.MEDIUM, sm.state.currentPrompt!!.couplet.difficulty)
        sm.applyCommand(
            ctx(parts),
            nextActionId(),
            SherYadetNareCommand.SubmitChoice(p1, sm.state.currentPrompt!!.correctOptionIndex, clock + 500)
        )
        assertEquals(20, sm.state.lastTurnRecord!!.pointsAwarded)
        assertEquals(5, sm.state.lastTurnRecord!!.streakBonusAwarded)
        assertEquals(32, sm.state.players[p1]!!.score)

        clock += 2_000L
        sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.AdvanceNextTurn(p1, clock))

        // Round 2 - P2 answers MEDIUM correctly (20 pts, streak 1)
        assertEquals(p2, sm.state.activePlayerId)
        sm.applyCommand(
            ctx(parts),
            nextActionId(),
            SherYadetNareCommand.SubmitChoice(p2, sm.state.currentPrompt!!.correctOptionIndex, clock + 500)
        )
        assertEquals(20, sm.state.players[p2]!!.score)

        clock += 2_000L
        sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.AdvanceNextTurn(p2, clock))

        // Round 3 - P1 answers HARD correctly (30 + 5 streak bonus = 35, total = 67)
        assertEquals(p1, sm.state.activePlayerId)
        assertEquals(PoetryDifficulty.HARD, sm.state.currentPrompt!!.couplet.difficulty)
        sm.applyCommand(
            ctx(parts),
            nextActionId(),
            SherYadetNareCommand.SubmitChoice(p1, sm.state.currentPrompt!!.correctOptionIndex, clock + 500)
        )
        assertEquals(30, sm.state.lastTurnRecord!!.pointsAwarded)
        assertEquals(5, sm.state.lastTurnRecord!!.streakBonusAwarded)
        assertEquals(67, sm.state.players[p1]!!.score)

        clock += 2_000L
        sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.AdvanceNextTurn(p1, clock))

        // Round 3 - P2 answers HARD wrongly -> resets streak
        assertEquals(p2, sm.state.activePlayerId)
        val p2WrongFinal = (0..3).first { it != sm.state.currentPrompt!!.correctOptionIndex }
        sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.SubmitChoice(p2, p2WrongFinal, clock + 500))
        assertEquals(0, sm.state.players[p2]!!.currentStreak)

        clock += 2_000L
        sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.AdvanceNextTurn(p2, clock))

        assertTrue(sm.isMatchFinished)
        assertEquals(SherYadetNarePhase.MATCH_FINISHED, sm.state.phase)
        assertEquals(setOf(p1), sm.state.winningPlayerIds)
        assertFalse(sm.state.isTie)
        assertEquals(1, sm.finalStandings.first().rank)
        assertEquals(p1, sm.finalStandings.first().playerId)
        assertEquals(67, sm.finalStandings.first().totalScore)
        assertEquals(2, sm.finalStandings[1].rank)
        assertEquals(6, sm.state.turnHistory.size)
        assertEquals(6, sm.state.usedCoupletIds.size)
    }

    @Test
    fun partyRecite_hintRevealJudgeAndTimerExpiry() {
        val seed = byteArrayOf(7, 8, 9, 10)
        val parts = participants(listOf(p1, p2))
        val sm = SherYadetNareStateMachine(
            config = SherYadetNareRulesConfig(
                mode = SherYadetNareMode.PARTY_RECITE,
                roundsPerPlayer = 2,
                turnDurationSec = 45,
                hintsPerPlayer = 1
            ),
            initialParticipants = parts,
            matchSeed = seed
        )

        val prompt1 = sm.state.currentPrompt!!
        // Hint reveals hint text + first letter
        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.UseHint(p1, 1_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(prompt1.couplet.hintTextFa, sm.state.revealedHintTextFa)
        assertEquals(prompt1.couplet.firstLetterHintFa, sm.state.revealedFirstLetterFa)

        // Wrong mode command rejected
        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.SubmitChoice(p1, 0, 2_000L)
            ) is GameTransitionOutcome.Rejected
        )

        // Judge correct with hint
        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.JudgeReciteOutcome(p2, ReciteJudgeOutcome.CORRECT, 3_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(SherYadetNareOutcome.CORRECT_WITH_HINT, sm.state.lastTurnRecord!!.outcome)
        assertEquals(7, sm.state.players[p1]!!.score)

        sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.AdvanceNextTurn(p1, 4_000L))
        assertEquals(2, sm.state.turnNumber)
        val deadline = sm.state.turnDeadlineLogicalMs!!

        // Early timer expiry & stale turn rejected
        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.ExpireTurnTimer(expectedTurnNumber = 1, logicalNowMs = deadline)
            ) is GameTransitionOutcome.Rejected
        )
        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.ExpireTurnTimer(expectedTurnNumber = 2, logicalNowMs = deadline - 1L)
            ) is GameTransitionOutcome.Rejected
        )
        // Exact deadline succeeds
        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.ExpireTurnTimer(expectedTurnNumber = 2, logicalNowMs = deadline)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(SherYadetNareOutcome.TIME_EXPIRED, sm.state.lastTurnRecord!!.outcome)

        sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.AdvanceNextTurn(p2, deadline + 1_000L))

        // Judge FORGOT -> SKIPPED
        assertTrue(
            sm.applyCommand(
                ctx(parts),
                nextActionId(),
                SherYadetNareCommand.JudgeReciteOutcome(p2, ReciteJudgeOutcome.FORGOT, deadline + 2_000L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(SherYadetNareOutcome.SKIPPED, sm.state.lastTurnRecord!!.outcome)
    }

    @Test
    fun competitionRanking_sharedFirstRankAndDeterministicReplay() {
        val seed = byteArrayOf(42, 43, 44, 45, 46, 47)
        val config = SherYadetNareRulesConfig(roundsPerPlayer = 2)

        fun playTieScenario(): SherYadetNareState {
            val parts = participants(listOf(p1, p2, p3))
            val sm = SherYadetNareStateMachine(config, parts, seed)
            var t = 1_000L
            while (!sm.isMatchFinished) {
                val active = sm.state.activePlayerId!!
                val prompt = sm.state.currentPrompt!!
                val idx = if (active == p3) {
                    (0..3).first { it != prompt.correctOptionIndex }
                } else {
                    prompt.correctOptionIndex
                }
                sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.SubmitChoice(active, idx, t))
                t += 1_000L
                sm.applyCommand(ctx(parts), nextActionId(), SherYadetNareCommand.AdvanceNextTurn(active, t))
                t += 1_000L
            }
            return sm.state
        }

        val run1 = playTieScenario()
        val run2 = playTieScenario()

        assertEquals(run1.matchId, run2.matchId)
        assertEquals(run1.standings, run2.standings)
        assertEquals(run1.turnHistory.map { it.couplet.id }, run2.turnHistory.map { it.couplet.id })

        assertTrue(run1.isTie)
        assertEquals(setOf(p1, p2), run1.winningPlayerIds)
        assertEquals(1, run1.standings[0].rank)
        assertEquals(1, run1.standings[1].rank)
        assertEquals(3, run1.standings[2].rank)
    }

    @Test
    fun bot_producesValidCommandsAcrossAllDifficultiesAndNeverPicksEliminatedOption() {
        for (diff in BotDifficulty.entries) {
            val seed = byteArrayOf(99, diff.ordinal.toByte(), 5, 6)
            val parts = participants(listOf(p1, p2))
            val sm = SherYadetNareStateMachine(
                config = SherYadetNareRulesConfig(roundsPerPlayer = 3, hintsPerPlayer = 2),
                initialParticipants = parts,
                matchSeed = seed
            )
            var steps = 0
            var clock = 500L
            while (!sm.isMatchFinished && steps < 60) {
                val actor = sm.state.activePlayerId ?: p1
                val cmd = SherYadetNareBot.chooseNextCommand(sm.state, actor, diff, clock)
                assertNotNull("Bot returned null before match end for $diff", cmd)
                if (cmd is SherYadetNareCommand.SubmitChoice) {
                    assertFalse(
                        "Bot picked eliminated option!",
                        cmd.optionIndex in sm.state.eliminatedOptionIndices
                    )
                }
                val outcome = sm.applyCommand(ctx(parts), nextActionId(), cmd!!)
                assertTrue("Bot command rejected ($diff): $outcome", outcome is GameTransitionOutcome.Applied)
                clock += 1_000L
                steps++
            }
            assertTrue("Match did not finish for bot difficulty $diff", sm.isMatchFinished)
            assertNull(SherYadetNareBot.chooseNextCommand(sm.state, p1, diff, clock))
        }
    }

    @Test
    fun binaryCodec_roundTripsAllCommandsAndRejectsMalformedPayloads() {
        val commands = listOf(
            SherYadetNareCommand.UseHint(p1, 123_456L),
            SherYadetNareCommand.SubmitChoice(p2, 2, 234_567L),
            SherYadetNareCommand.JudgeReciteOutcome(p1, ReciteJudgeOutcome.CORRECT, 345_678L),
            SherYadetNareCommand.JudgeReciteOutcome(p2, ReciteJudgeOutcome.FORGOT, 456_789L),
            SherYadetNareCommand.ExpireTurnTimer(4, 567_890L),
            SherYadetNareCommand.AdvanceNextTurn(p3, 678_901L)
        )

        for (cmd in commands) {
            val encoded = SherYadetNareBinaryCodec.encodePayload(cmd)
            val decoded = SherYadetNareBinaryCodec.decodePayload(encoded)
            assertEquals(cmd, decoded)
        }

        // Empty
        assertThrowsCodec { SherYadetNareBinaryCodec.decodePayload(ByteArray(0)) }

        // Oversized
        assertThrowsCodec {
            SherYadetNareBinaryCodec.decodePayload(ByteArray(SherYadetNareBinaryCodec.MAX_PAYLOAD_BYTES + 1))
        }

        // Bad magic
        val valid = SherYadetNareBinaryCodec.encodePayload(SherYadetNareCommand.UseHint(p1, 10L))
        val badMagic = valid.copyOf().also { it[0] = (it[0].toInt() xor 0xFF).toByte() }
        assertThrowsCodec { SherYadetNareBinaryCodec.decodePayload(badMagic) }

        // Bad version
        val badVersion = valid.copyOf()
        ByteBuffer.wrap(badVersion).order(ByteOrder.BIG_ENDIAN).putInt(4, 99)
        assertThrowsCodec { SherYadetNareBinaryCodec.decodePayload(badVersion) }

        // Truncated
        assertThrowsCodec { SherYadetNareBinaryCodec.decodePayload(valid.copyOf(valid.size - 1)) }

        // Trailing byte
        assertThrowsCodec { SherYadetNareBinaryCodec.decodePayload(valid + byteArrayOf(0x01)) }

        // Invalid UTF-8 bytes in playerId
        val badUtf8 = ByteBuffer.allocate(26).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(SherYadetNareBinaryCodec.MAGIC)
            putInt(SherYadetNareBinaryCodec.schemaVersion)
            put(1.toByte()) // TAG_USE_HINT
            putInt(2)
            put(0xC3.toByte())
            put(0x28.toByte()) // invalid continuation
            putLong(0L)
        }.array().copyOf(23)
        assertThrowsCodec { SherYadetNareBinaryCodec.decodePayload(badUtf8) }
    }

    @Test
    fun pluginAndConfigValidation_acceptValidAndRejectInvalid() {
        val plugin = SherYadetNareGamePlugin()
        assertEquals(SherYadetNareConstants.GAME_ID, plugin.metadata.id)
        assertEquals(ConfigValidationResult.Valid, plugin.validateConfig(plugin.defaultConfig(), 4))
        assertTrue(plugin.validateConfig(plugin.defaultConfig(), 1) is ConfigValidationResult.Invalid)
        assertTrue(plugin.validateConfig(plugin.defaultConfig(), 11) is ConfigValidationResult.Invalid)
        assertTrue(
            plugin.validateConfig(
                mapOf(SherYadetNareConstants.KEY_MODE to "invalid_mode"),
                4
            ) is ConfigValidationResult.Invalid
        )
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
