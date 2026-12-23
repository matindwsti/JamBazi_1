package com.example.game

import com.example.domain.model.BotDifficulty
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.chaharbarg.ChaharBargBotAi
import com.example.game.chaharbarg.ChaharBargCommand
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargDealGenerator
import com.example.game.chaharbarg.ChaharBargLocalCardEntry
import com.example.game.chaharbarg.ChaharBargMode
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargStateMachine
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HiddenStateSealerHook
import com.example.game.core.SealedPrivateGamePayload
import com.example.game.dotsandboxes.DotsAndBoxesBotAi
import com.example.game.dotsandboxes.DotsAndBoxesCommand
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.dotsandboxes.DotsAndBoxesStateMachine
import com.example.game.haftkhabis.HaftKhabisBotAi
import com.example.game.haftkhabis.HaftKhabisCommand
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisDealGenerator
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMode
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.haftkhabis.HaftKhabisStateMachine
import com.example.game.hokm.HokmBotAi
import com.example.game.hokm.HokmCommand
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmDealGenerator
import com.example.game.hokm.HokmLocalCardEntry
import com.example.game.hokm.HokmPhase
import com.example.game.hokm.HokmStateMachine
import com.example.game.mensch.MenschBotAi
import com.example.game.mensch.MenschCommand
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschPhase
import com.example.game.mensch.MenschStateMachine
import com.example.game.uno.UnoBotAction
import com.example.game.uno.UnoBotAi
import com.example.game.uno.UnoCard
import com.example.game.uno.UnoCommand
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoDealGenerator
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMode
import com.example.game.uno.UnoPhase
import com.example.game.uno.UnoStateMachine
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.security.HpkePublicKey
import com.example.security.PeerId
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.util.Locale
import java.util.Random

/**
 * Pure-JVM statistical AI benchmark & stress harness across all 6 bot-enabled games.
 *
 * Drives the REAL state machines, REAL commitment checks, REAL deal generators, and
 * REAL bot engines with deterministic seeds and seat-swapped pairs to eliminate
 * first-player bias. Uses a zero-overhead pass-through sealer so CI runs >2,000 full
 * matches in only a few seconds.
 */
class BotDifficultyStatisticalBenchmarkTest {

    private companion object {
        const val SEEDS_PER_PAIR = 60 // 60 seeds x 2 seat-swapped matches = 120 matches/pair
        const val MAX_TURNS_PER_MATCH = 2_500
    }

    private data class PairStats(
        val gameId: String,
        val strong: BotDifficulty,
        val weak: BotDifficulty,
        val strongWins: Int,
        val weakWins: Int,
        val draws: Int,
        val totalTurns: Long,
        val illegalMoves: Int
    ) {
        val totalMatches: Int get() = strongWins + weakWins + draws
        val decisiveMatches: Int get() = strongWins + weakWins
        val strongWinRatePct: Double
            get() = if (decisiveMatches == 0) 50.0 else (strongWins * 100.0) / decisiveMatches
        val avgTurns: Double
            get() = if (totalMatches == 0) 0.0 else totalTurns.toDouble() / totalMatches
    }

    private data class MatchOutcome(
        val winnerSide: Int, // 0 = side A, 1 = side B, -1 = draw
        val turns: Int,
        val illegalMoves: Int
    )

    private val roomId = RoomId("bench-room")
    private val sealer = FastPassThroughSealerHook

    @Test
    fun benchmarkAllSixGames_deterministicZeroIllegalMovesAndTierSeparation() {
        val startNs = System.nanoTime()
        val pairs = listOf(
            BotDifficulty.HARD to BotDifficulty.EASY,
            BotDifficulty.MEDIUM to BotDifficulty.EASY,
            BotDifficulty.HARD to BotDifficulty.MEDIUM
        )

        val games: List<Pair<String, (Long, BotDifficulty, BotDifficulty, Boolean) -> MatchOutcome>> = listOf(
            "dots_and_boxes" to ::runDotsAndBoxesMatch,
            "hokm" to ::runHokmMatch,
            "chahar_barg" to ::runChaharBargMatch,
            "uno" to ::runUnoMatch,
            "haft_khabis" to ::runHaftKhabisMatch,
            "mensch" to ::runMenschMatch
        )

        val allStats = mutableListOf<PairStats>()
        val sb = StringBuilder()
        sb.appendLine()
        sb.appendLine("=== JamBazi Phase 34B Statistical AI Bot Benchmark (${SEEDS_PER_PAIR * 2} seat-swapped matches/pair) ===")
        sb.appendLine(
            String.format(
                Locale.US,
                "%-16s | %-15s | %6s | %11s | %8s | %7s",
                "Game", "Matchup", "Win %", "W / L / D", "AvgTurns", "Illegal"
            )
        )
        sb.appendLine("-----------------+-----------------+--------+-------------+----------+--------")

        for ((gameId, runner) in games) {
            for ((strong, weak) in pairs) {
                var strongWins = 0
                var weakWins = 0
                var draws = 0
                var totalTurns = 0L
                var illegalMoves = 0

                for (seedIdx in 0 until SEEDS_PER_PAIR) {
                    val baseSeed = (seedIdx + 1) * 10_007L + gameId.hashCode().toLong() * 31L
                    // Match 1: strong on seat A, weak on seat B
                    val m1 = runner(baseSeed, strong, weak, false)
                    totalTurns += m1.turns
                    illegalMoves += m1.illegalMoves
                    when (m1.winnerSide) {
                        0 -> strongWins++
                        1 -> weakWins++
                        else -> draws++
                    }

                    // Match 2: same seed, seats swapped (weak on seat A, strong on seat B)
                    val m2 = runner(baseSeed, strong, weak, true)
                    totalTurns += m2.turns
                    illegalMoves += m2.illegalMoves
                    when (m2.winnerSide) {
                        0 -> strongWins++
                        1 -> weakWins++
                        else -> draws++
                    }
                }

                val stats = PairStats(
                    gameId = gameId,
                    strong = strong,
                    weak = weak,
                    strongWins = strongWins,
                    weakWins = weakWins,
                    draws = draws,
                    totalTurns = totalTurns,
                    illegalMoves = illegalMoves
                )
                allStats += stats
                sb.appendLine(
                    String.format(
                        Locale.US,
                        "%-16s | %-15s | %5.1f%% | %3d/%3d/%3d | %8.1f | %7d",
                        stats.gameId,
                        "${strong.name} vs ${weak.name}",
                        stats.strongWinRatePct,
                        stats.strongWins,
                        stats.weakWins,
                        stats.draws,
                        stats.avgTurns,
                        stats.illegalMoves
                    )
                )
            }
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        val totalMatches = allStats.sumOf { it.totalMatches }
        sb.appendLine("-----------------+-----------------+--------+-------------+----------+--------")
        sb.appendLine("Total matches simulated: $totalMatches in ${elapsedMs}ms")
        println(sb.toString())

        // Global invariants across every single match
        for (s in allStats) {
            assertEquals("Illegal moves detected in ${s.gameId} (${s.strong} vs ${s.weak})", 0, s.illegalMoves)
            assertEquals("Match count mismatch in ${s.gameId}", SEEDS_PER_PAIR * 2, s.totalMatches)
        }

        val byKey = allStats.associateBy { Triple(it.gameId, it.strong, it.weak) }

        // Statistical separation assertions:
        // Low-luck skill games require higher margin; higher-variance card/dice games require clear margin.
        val minHardVsEasy = mapOf(
            "dots_and_boxes" to 80.0,
            "hokm" to 65.0,
            "chahar_barg" to 60.0,
            "uno" to 58.0,
            "haft_khabis" to 58.0,
            "mensch" to 58.0
        )
        for ((gameId, threshold) in minHardVsEasy) {
            val hve = byKey.getValue(Triple(gameId, BotDifficulty.HARD, BotDifficulty.EASY))
            assertTrue(
                "$gameId HARD vs EASY win rate (${hve.strongWinRatePct}%) below $threshold%",
                hve.strongWinRatePct >= threshold
            )
            val mve = byKey.getValue(Triple(gameId, BotDifficulty.MEDIUM, BotDifficulty.EASY))
            assertTrue(
                "$gameId MEDIUM vs EASY win rate (${mve.strongWinRatePct}%) must be >= 50%",
                mve.strongWinRatePct >= 50.0
            )
            val hvm = byKey.getValue(Triple(gameId, BotDifficulty.HARD, BotDifficulty.MEDIUM))
            assertTrue(
                "$gameId HARD vs MEDIUM win rate (${hvm.strongWinRatePct}%) must be > 50% (no tier inversion)",
                hvm.strongWinRatePct > 50.0
            )
        }
    }

    // -------------------------------------------------------------------------
    // 1. Dots & Boxes (5x5 dots = 16 boxes, 2-player head-to-head)
    // -------------------------------------------------------------------------

    private fun runDotsAndBoxesMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("db_a")
        val pB = PlayerId("db_b")
        val diffByPlayer = if (!swapSeats) {
            mapOf(pA to strong, pB to weak)
        } else {
            mapOf(pA to weak, pB to strong)
        }
        val strongPlayer = if (!swapSeats) pA else pB
        val participants = listOf(
            participant(pA, "A", 1L),
            participant(pB, "B", 2L)
        )
        val sm = DotsAndBoxesStateMachine(
            config = DotsAndBoxesConfig(dotsRows = 5, dotsCols = 5, turnTimeLimitMs = null),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        val ctx = sessionContext(participants)
        var actionSeq = 1L
        var turns = 0
        var illegal = 0

        while (!sm.isMatchFinished && turns < MAX_TURNS_PER_MATCH) {
            val s = sm.state
            assertEquals(DotsAndBoxesPhase.PLAYING, s.phase)
            val actor = s.currentTurnPlayerId ?: error("DotsAndBoxes missing turn player")
            val edge = DotsAndBoxesBotAi.chooseNextMove(s, diffByPlayer.getValue(actor))
                ?: error("DotsAndBoxesBotAi returned null edge")
            val outcome = sm.applyCommand(
                context = ctx,
                actionId = ActionId("db_${actionSeq++}"),
                command = DotsAndBoxesCommand.ClaimEdge(actor, edge, actionSeq * 10L)
            )
            if (outcome !is GameTransitionOutcome.Applied) illegal++
            turns++
        }
        assertTrue("DotsAndBoxes did not finish within turn limit", sm.isMatchFinished)
        val s = sm.state
        val strongScore = s.scores[strongPlayer] ?: 0
        val weakScore = s.scores.entries.first { it.key != strongPlayer }.value
        val winner = when {
            strongScore > weakScore -> 0
            weakScore > strongScore -> 1
            else -> -1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 2. Hokm (4-player 2v2 teams: Team A [p0,p2] vs Team B [p1,p3])
    // -------------------------------------------------------------------------

    private fun runHokmMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val p0 = PlayerId("hk_0")
        val p1 = PlayerId("hk_1")
        val p2 = PlayerId("hk_2")
        val p3 = PlayerId("hk_3")
        val seats = listOf(p0, p1, p2, p3)
        val diffByPlayer = if (!swapSeats) {
            mapOf(p0 to strong, p2 to strong, p1 to weak, p3 to weak)
        } else {
            mapOf(p0 to weak, p2 to weak, p1 to strong, p3 to strong)
        }
        val strongTeamKey = if (!swapSeats) "TEAM_A" else "TEAM_B"
        val weakTeamKey = if (!swapSeats) "TEAM_B" else "TEAM_A"
        val participants = seats.mapIndexed { idx, pid -> participant(pid, "P$idx", idx.toLong() + 1L) }
        val keys = dummyHpkeKeys(seats)
        val rng = SeededSecurityRandom(seed)
        val sm = HokmStateMachine(
            rawConfig = HokmConfig(targetMatchPoints = 3, turnTimerSeconds = 0),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        val ctx = sessionContext(participants)
        var actionSeq = 1L
        var turns = 0
        var illegal = 0
        var dealerEntries = emptyMap<DeckSlotRef, SecretCardSlotEntry>()

        fun apply(cmd: HokmCommand) {
            val res = sm.applyCommand(ctx, ActionId("hk_${actionSeq++}"), cmd)
            if (res !is GameTransitionOutcome.Applied) illegal++
        }

        while (!sm.isMatchFinished && turns < MAX_TURNS_PER_MATCH) {
            val s = sm.state
            turns++
            when (s.phase) {
                HokmPhase.HAND_DEAL_PENDING -> {
                    val dealerId = s.dealerPlayerId ?: seats.first()
                    val hakemId = s.hakemPlayerId ?: seats.first()
                    val generated = HokmDealGenerator.generateAndSealHandDeal(
                        roomId = roomId,
                        matchId = s.matchId,
                        handIndex = s.handIndex,
                        seatOrder = s.seatOrder,
                        dealerPlayerId = dealerId,
                        hakemPlayerId = hakemId,
                        verifiedHpkeKeys = keys,
                        nowLogicalMs = actionSeq * 10L,
                        sealerHook = sealer,
                        random = rng
                    ).getOrThrow()
                    dealerEntries = generated.dealerBundle.entries.associateBy { it.slotRef }
                    apply(generated.command)
                }
                HokmPhase.TRUMP_SELECTION -> {
                    val hakemId = s.hakemPlayerId ?: error("Hokm missing hakem")
                    val hakemCards = s.handSlotRefsByPlayer[hakemId].orEmpty().mapNotNull { ref ->
                        dealerEntries[ref]?.let { StandardPlayingCard.fromCode(it.cardCode) }
                    }
                    val suit = HokmBotAi.chooseTrumpSuit(hakemCards, diffByPlayer.getValue(hakemId))
                    apply(HokmCommand.SelectTrumpSuit(hakemId, suit, actionSeq * 10L))
                }
                HokmPhase.REMAINING_DEAL_PENDING -> {
                    val cmd = HokmDealGenerator.sealRemainingDeal(
                        roomId = roomId,
                        matchState = s,
                        entriesBySlotRef = dealerEntries,
                        verifiedHpkeKeys = keys,
                        nowLogicalMs = actionSeq * 10L,
                        sealerHook = sealer
                    ).getOrThrow()
                    apply(cmd)
                }
                HokmPhase.PLAYING -> {
                    val actor = s.currentTurnPlayerId ?: error("Hokm missing turn player")
                    val handEntries = s.handSlotRefsByPlayer[actor].orEmpty().map { ref ->
                        val secret = dealerEntries.getValue(ref)
                        HokmLocalCardEntry(ref, StandardPlayingCard.fromCode(secret.cardCode), secret.salt)
                    }
                    val chosen = HokmBotAi.chooseCard(s, actor, handEntries, diffByPlayer.getValue(actor))
                        ?: error("HokmBotAi returned null")
                    apply(HokmCommand.PlayCard(actor, chosen.toSecretEntry(), actionSeq * 10L))
                }
                HokmPhase.HAND_RESULTS -> {
                    apply(HokmCommand.AdvanceToNextHand(seats.first(), s.handIndex, actionSeq * 10L))
                }
                HokmPhase.MATCH_FINISHED -> break
            }
        }
        assertTrue("Hokm did not finish within turn limit", sm.isMatchFinished)
        val scores = sm.state.cumulativeScoresByScorer
        val strongScore = scores[strongTeamKey] ?: 0
        val weakScore = scores[weakTeamKey] ?: 0
        val winner = when {
            strongScore > weakScore -> 0
            weakScore > strongScore -> 1
            else -> -1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 3. ChaharBarg (2-player CLASSIC_62)
    // -------------------------------------------------------------------------

    private fun runChaharBargMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("cb_a")
        val pB = PlayerId("cb_b")
        val seats = listOf(pA, pB)
        val diffByPlayer = if (!swapSeats) {
            mapOf(pA to strong, pB to weak)
        } else {
            mapOf(pA to weak, pB to strong)
        }
        val strongPlayer = if (!swapSeats) pA else pB
        val participants = seats.mapIndexed { idx, pid -> participant(pid, "P$idx", idx.toLong() + 1L) }
        val keys = dummyHpkeKeys(seats)
        val rng = SeededSecurityRandom(seed)
        val sm = ChaharBargStateMachine(
            rawConfig = ChaharBargConfig(
                mode = ChaharBargMode.CLASSIC_62,
                targetWinScore = 62,
                turnTimerSeconds = 0
            ),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        val ctx = sessionContext(participants)
        var actionSeq = 1L
        var turns = 0
        var illegal = 0
        var dealerEntries = emptyMap<DeckSlotRef, SecretCardSlotEntry>()

        fun apply(cmd: ChaharBargCommand) {
            val res = sm.applyCommand(ctx, ActionId("cb_${actionSeq++}"), cmd)
            if (res !is GameTransitionOutcome.Applied) illegal++
        }

        while (!sm.isMatchFinished && turns < MAX_TURNS_PER_MATCH) {
            val s = sm.state
            turns++
            when (s.phase) {
                ChaharBargPhase.HAND_DEAL_PENDING -> {
                    val dealerId = s.dealerPlayerId ?: seats.first()
                    val startId = s.startingPlayerId ?: seats.last()
                    val generated = ChaharBargDealGenerator.generateAndSealHandDeal(
                        roomId = roomId,
                        matchId = s.matchId,
                        handIndex = s.handIndex,
                        seatOrder = s.seatOrder,
                        dealerPlayerId = dealerId,
                        startingPlayerId = startId,
                        verifiedHpkeKeys = keys,
                        nowLogicalMs = actionSeq * 10L,
                        sealerHook = sealer,
                        random = rng
                    ).getOrThrow()
                    dealerEntries = generated.dealerBundle.entries.associateBy { it.slotRef }
                    apply(generated.command)
                }
                ChaharBargPhase.WAVE_DEAL_PENDING -> {
                    val cmd = ChaharBargDealGenerator.sealNextWaveDeal(
                        roomId = roomId,
                        matchState = s,
                        entriesBySlotRef = dealerEntries,
                        verifiedHpkeKeys = keys,
                        nowLogicalMs = actionSeq * 10L,
                        sealerHook = sealer
                    ).getOrThrow()
                    apply(cmd)
                }
                ChaharBargPhase.WAVE_ROUBAZ_EXPOSE -> {
                    val missing = s.seatOrder.first { it !in s.roubazExposedCardsByPlayer.keys }
                    val handEntries = s.handSlotRefsByPlayer[missing].orEmpty().map { ref ->
                        val secret = dealerEntries.getValue(ref)
                        ChaharBargLocalCardEntry(ref, StandardPlayingCard.fromCode(secret.cardCode), secret.salt)
                    }
                    val chosen = ChaharBargBotAi.chooseRoubazSlot(handEntries, diffByPlayer.getValue(missing))
                        ?: error("ChaharBargBotAi.chooseRoubazSlot returned null")
                    apply(
                        ChaharBargCommand.ExposeRoubazCard(
                            playerId = missing,
                            waveIndex = s.currentWaveIndex,
                            entry = chosen.toSecretEntry(),
                            nowLogicalMs = actionSeq * 10L
                        )
                    )
                }
                ChaharBargPhase.PLAYING -> {
                    val actor = s.currentTurnPlayerId ?: error("ChaharBarg missing turn player")
                    val handEntries = s.handSlotRefsByPlayer[actor].orEmpty().map { ref ->
                        val secret = dealerEntries.getValue(ref)
                        ChaharBargLocalCardEntry(ref, StandardPlayingCard.fromCode(secret.cardCode), secret.salt)
                    }
                    val decision = ChaharBargBotAi.choosePlayMove(s, handEntries, diffByPlayer.getValue(actor))
                        ?: error("ChaharBargBotAi.choosePlayMove returned null")
                    apply(
                        ChaharBargCommand.PlayCard(
                            playerId = actor,
                            entry = decision.cardEntry.toSecretEntry(),
                            capturedTableSlotRefs = decision.captureTableSlotRefs,
                            nowLogicalMs = actionSeq * 10L
                        )
                    )
                }
                ChaharBargPhase.HAND_RESULTS -> {
                    apply(ChaharBargCommand.AdvanceToNextHand(seats.first(), s.handIndex, actionSeq * 10L))
                }
                ChaharBargPhase.MATCH_FINISHED -> break
            }
        }
        assertTrue("ChaharBarg did not finish within turn limit", sm.isMatchFinished)
        val strongScore = sm.state.cumulativeScoresByPlayer[strongPlayer] ?: 0
        val weakScore = sm.state.cumulativeScoresByPlayer.entries.first { it.key != strongPlayer }.value
        val winner = when {
            strongScore > weakScore -> 0
            weakScore > strongScore -> 1
            else -> -1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 4. Uno (2-player CLASSIC, targetWinScore = 150)
    // -------------------------------------------------------------------------

    private fun runUnoMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("uno_a")
        val pB = PlayerId("uno_b")
        val seats = listOf(pA, pB)
        val diffByPlayer = if (!swapSeats) {
            mapOf(pA to strong, pB to weak)
        } else {
            mapOf(pA to weak, pB to strong)
        }
        val strongPlayer = if (!swapSeats) pA else pB
        val participants = seats.mapIndexed { idx, pid -> participant(pid, "P$idx", idx.toLong() + 1L) }
        val keys = dummyHpkeKeys(seats)
        val rng = SeededSecurityRandom(seed)
        val sm = UnoStateMachine(
            rawConfig = UnoConfig(
                mode = UnoMode.CLASSIC,
                targetWinScore = 150,
                turnTimerSeconds = 0
            ),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        val ctx = sessionContext(participants)
        var actionSeq = 1L
        var turns = 0
        var illegal = 0
        val dealerEntries = LinkedHashMap<DeckSlotRef, SecretCardSlotEntry>()

        fun apply(cmd: UnoCommand) {
            val res = sm.applyCommand(ctx, ActionId("uno_${actionSeq++}"), cmd)
            if (res !is GameTransitionOutcome.Applied) illegal++
        }

        fun buildLocalHand(state: com.example.game.uno.UnoMatchState, pid: PlayerId): List<UnoLocalCardEntry> =
            state.handSlotRefsByPlayer[pid].orEmpty().map { ref ->
                val secret = dealerEntries.getValue(ref)
                UnoLocalCardEntry(
                    slotRef = ref,
                    card = UnoCard.fromCode(secret.cardCode, state.activeFlipSide),
                    salt = secret.salt,
                    rawSlotCode = secret.cardCode
                )
            }

        while (!sm.isMatchFinished && turns < MAX_TURNS_PER_MATCH) {
            val s = sm.state
            turns++
            when (s.phase) {
                UnoPhase.DEALING_PENDING -> {
                    val dealerId = s.dealerPlayerId ?: seats.first()
                    val generated = UnoDealGenerator.generateAndSealRoundDeal(
                        roomId = roomId,
                        matchId = s.matchId,
                        roundIndex = s.roundIndex,
                        seatOrder = s.seatOrder,
                        dealerPlayerId = dealerId,
                        verifiedHpkeKeys = keys,
                        nowLogicalMs = actionSeq * 10L,
                        sealerHook = sealer,
                        random = rng,
                        mode = s.config.mode
                    ).getOrThrow()
                    dealerEntries.clear()
                    generated.dealerBundle.entries.forEach { dealerEntries[it.slotRef] = it }
                    apply(generated.command)
                }
                UnoPhase.OPENING_WILD_COLOR -> {
                    val actor = s.currentTurnPlayerId ?: error("Uno missing turn player")
                    val action = UnoBotAi.chooseNextMove(s, actor, buildLocalHand(s, actor), diffByPlayer.getValue(actor))
                        as UnoBotAction.ChooseOpeningWildColor
                    apply(UnoCommand.ChooseOpeningWildColor(actor, action.chosenColor, actionSeq * 10L))
                }
                UnoPhase.PLAYING -> {
                    if (s.pendingHandTransfer != null) {
                        val cmd = UnoDealGenerator.fulfillPendingHandTransfer(
                            roomId = roomId,
                            matchState = s,
                            entriesBySlotRef = dealerEntries,
                            verifiedHpkeKeys = keys,
                            nowLogicalMs = actionSeq * 10L,
                            sealerHook = sealer
                        ).getOrThrow()
                        apply(cmd)
                        continue
                    }
                    if (s.pendingDrawRequest != null) {
                        if (UnoDealGenerator.needsReshuffleForPendingDraw(s, dealerEntries)) {
                            val reshuffle = UnoDealGenerator.prepareDeckReshuffle(
                                roomId = roomId,
                                matchState = s,
                                entriesBySlotRef = dealerEntries,
                                dealerPlayerId = s.dealerPlayerId ?: seats.first(),
                                verifiedHpkeKeys = keys,
                                nowLogicalMs = actionSeq * 10L,
                                sealerHook = sealer,
                                random = rng
                            ).getOrThrow()
                            reshuffle.dealerBundle.entries.forEach { dealerEntries[it.slotRef] = it }
                            apply(reshuffle.command)
                            continue
                        }
                        val cmd = UnoDealGenerator.fulfillPendingDraw(
                            roomId = roomId,
                            matchState = s,
                            entriesBySlotRef = dealerEntries,
                            verifiedHpkeKeys = keys,
                            nowLogicalMs = actionSeq * 10L,
                            sealerHook = sealer
                        ).getOrThrow()
                        apply(cmd)
                        continue
                    }
                    val challenge = s.pendingWildDrawFourChallenge
                    if (challenge != null) {
                        if (challenge.challengeRequested) {
                            val cmd = UnoDealGenerator.resolveWildDrawFourChallenge(
                                matchState = s,
                                entriesBySlotRef = dealerEntries,
                                nowLogicalMs = actionSeq * 10L
                            ).getOrThrow()
                            apply(cmd)
                        } else {
                            val actor = challenge.challengerPlayerId
                            val action = UnoBotAi.chooseNextMove(s, actor, buildLocalHand(s, actor), diffByPlayer.getValue(actor))
                                ?: error("UnoBotAi returned null for WD4 challenge")
                            applyUnoBotAction(action, actor, actionSeq * 10L, ::apply)
                        }
                        continue
                    }
                    val actor = s.pendingColorRouletteTargetId
                        ?: s.currentTurnPlayerId
                        ?: error("Uno missing turn player")
                    val action = UnoBotAi.chooseNextMove(s, actor, buildLocalHand(s, actor), diffByPlayer.getValue(actor))
                        ?: error("UnoBotAi returned null")
                    applyUnoBotAction(action, actor, actionSeq * 10L, ::apply)
                }
                UnoPhase.ROUND_REVEAL_PENDING -> {
                    val cmd = UnoDealGenerator.buildRoundRevealCommand(
                        matchState = s,
                        entriesBySlotRef = dealerEntries,
                        nowLogicalMs = actionSeq * 10L
                    ).getOrThrow()
                    apply(cmd)
                }
                UnoPhase.ROUND_RESULTS -> {
                    apply(UnoCommand.AdvanceToNextRound(seats.first(), s.roundIndex, actionSeq * 10L))
                }
                UnoPhase.MATCH_FINISHED -> break
            }
        }
        assertTrue("Uno did not finish within turn limit", sm.isMatchFinished)
        val strongScore = sm.state.cumulativeScores[strongPlayer] ?: 0
        val weakScore = sm.state.cumulativeScores.entries.first { it.key != strongPlayer }.value
        val winner = when {
            strongScore > weakScore -> 0
            weakScore > strongScore -> 1
            else -> -1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    private fun applyUnoBotAction(
        action: UnoBotAction,
        actor: PlayerId,
        nowMs: Long,
        apply: (UnoCommand) -> Unit
    ) {
        when (action) {
            is UnoBotAction.ChooseOpeningWildColor ->
                apply(UnoCommand.ChooseOpeningWildColor(actor, action.chosenColor, nowMs))
            is UnoBotAction.ChooseColorRouletteColor ->
                apply(UnoCommand.ChooseColorRouletteColor(actor, action.chosenColor, nowMs))
            is UnoBotAction.ChallengeWildDrawFour ->
                apply(UnoCommand.ChallengeWildDrawFour(actor, nowMs))
            is UnoBotAction.DeclineWildDrawFourChallenge ->
                apply(UnoCommand.DeclineWildDrawFourChallenge(actor, nowMs))
            is UnoBotAction.CallUno ->
                apply(UnoCommand.CallUno(actor, nowMs))
            is UnoBotAction.CatchForgotUno ->
                apply(UnoCommand.CatchForgotUno(actor, action.targetPlayerId, nowMs))
            is UnoBotAction.PlayCard ->
                apply(UnoCommand.PlayCard(actor, action.entry.toSecretEntry(), action.chosenWildColor, action.targetPlayerId, nowMs))
            is UnoBotAction.PlayDiscardAll ->
                apply(
                    UnoCommand.PlayDiscardAll(
                        actor,
                        action.mainEntry.toSecretEntry(),
                        action.extraMatchingEntries.map { it.toSecretEntry() },
                        nowMs
                    )
                )
            is UnoBotAction.PassAfterDraw ->
                apply(UnoCommand.PassAfterDraw(actor, nowMs))
            is UnoBotAction.AcceptPendingPenalty ->
                apply(UnoCommand.AcceptPendingPenalty(actor, nowMs))
            is UnoBotAction.DrawFromPile ->
                apply(UnoCommand.RequestDrawFromPile(actor, nowMs))
        }
    }

    // -------------------------------------------------------------------------
    // 5. Haft Khabis (2-player STANDARD_IRANIAN, penaltyLimit = 60)
    // -------------------------------------------------------------------------

    private fun runHaftKhabisMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("hk2_a")
        val pB = PlayerId("hk2_b")
        val seats = listOf(pA, pB)
        val diffByPlayer = if (!swapSeats) {
            mapOf(pA to strong, pB to weak)
        } else {
            mapOf(pA to weak, pB to strong)
        }
        val strongPlayer = if (!swapSeats) pA else pB
        val participants = seats.mapIndexed { idx, pid -> participant(pid, "P$idx", idx.toLong() + 1L) }
        val keys = dummyHpkeKeys(seats)
        val rng = SeededSecurityRandom(seed)
        val sm = HaftKhabisStateMachine(
            rawConfig = HaftKhabisConfig(
                mode = HaftKhabisMode.STANDARD_IRANIAN,
                penaltyLimit = 60,
                turnTimerSeconds = 0
            ),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        val ctx = sessionContext(participants)
        var actionSeq = 1L
        var turns = 0
        var illegal = 0
        val dealerEntries = LinkedHashMap<DeckSlotRef, SecretCardSlotEntry>()

        fun apply(cmd: HaftKhabisCommand) {
            val res = sm.applyCommand(ctx, ActionId("hkh_${actionSeq++}"), cmd)
            if (res !is GameTransitionOutcome.Applied) illegal++
        }

        fun buildLocalHand(state: com.example.game.haftkhabis.HaftKhabisMatchState, pid: PlayerId): List<HaftKhabisLocalCardEntry> =
            state.handSlotRefsByPlayer[pid].orEmpty().map { ref ->
                val secret = dealerEntries.getValue(ref)
                HaftKhabisLocalCardEntry(ref, StandardPlayingCard.fromCode(secret.cardCode), secret.salt)
            }

        while (!sm.isMatchFinished && turns < MAX_TURNS_PER_MATCH) {
            val s = sm.state
            turns++
            when (s.phase) {
                HaftKhabisPhase.DEALING_PENDING -> {
                    val dealerId = s.dealerPlayerId ?: seats.first()
                    val generated = HaftKhabisDealGenerator.generateAndSealRoundDeal(
                        roomId = roomId,
                        matchId = s.matchId,
                        roundIndex = s.roundIndex,
                        seatOrder = s.seatOrder,
                        dealerPlayerId = dealerId,
                        verifiedHpkeKeys = keys,
                        nowLogicalMs = actionSeq * 10L,
                        sealerHook = sealer,
                        random = rng
                    ).getOrThrow()
                    dealerEntries.clear()
                    generated.dealerBundle.entries.forEach { dealerEntries[it.slotRef] = it }
                    apply(generated.command)
                }
                HaftKhabisPhase.OPENING_SUIT_PICK -> {
                    val actor = s.currentTurnPlayerId ?: error("HaftKhabis missing turn player")
                    val action = HaftKhabisBotAi.chooseNextMove(s, actor, buildLocalHand(s, actor), diffByPlayer.getValue(actor))
                        as HaftKhabisBotAi.BotDecision.ChooseOpeningSuit
                    apply(HaftKhabisCommand.ChooseOpeningSuit(actor, action.suit, actionSeq * 10L))
                }
                HaftKhabisPhase.PLAYING -> {
                    if (s.pendingDrawRequest != null) {
                        if (HaftKhabisDealGenerator.needsReshuffleForPendingDraw(s)) {
                            val reshuffle = HaftKhabisDealGenerator.prepareDeckReshuffle(
                                roomId = roomId,
                                matchState = s,
                                entriesBySlotRef = dealerEntries,
                                dealerPlayerId = s.dealerPlayerId ?: seats.first(),
                                verifiedHpkeKeys = keys,
                                nowLogicalMs = actionSeq * 10L,
                                sealerHook = sealer,
                                random = rng
                            ).getOrThrow()
                            reshuffle.dealerBundle.entries.forEach { dealerEntries[it.slotRef] = it }
                            apply(reshuffle.command)
                            continue
                        }
                        val cmd = HaftKhabisDealGenerator.fulfillPendingDraw(
                            roomId = roomId,
                            matchState = s,
                            entriesBySlotRef = dealerEntries,
                            verifiedHpkeKeys = keys,
                            nowLogicalMs = actionSeq * 10L,
                            sealerHook = sealer
                        ).getOrThrow()
                        apply(cmd)
                        continue
                    }
                    val actor = s.currentTurnPlayerId ?: error("HaftKhabis missing turn player")
                    val hand = buildLocalHand(s, actor)
                    // In Haft Khabis, bots call single-card before playing down to 1 card when enforced.
                    if (s.config.enforceSingleCardCallout && hand.size == 2 && actor !in s.singleCardCalledPlayers) {
                        val preview = HaftKhabisBotAi.chooseNextMove(s, actor, hand, diffByPlayer.getValue(actor))
                        if (preview is HaftKhabisBotAi.BotDecision.PlayCard) {
                            apply(HaftKhabisCommand.CallSingleCard(actor, actionSeq * 10L))
                            continue
                        }
                    }
                    val action = HaftKhabisBotAi.chooseNextMove(s, actor, hand, diffByPlayer.getValue(actor))
                        ?: error("HaftKhabisBotAi returned null")
                    when (action) {
                        is HaftKhabisBotAi.BotDecision.ChooseOpeningSuit ->
                            apply(HaftKhabisCommand.ChooseOpeningSuit(actor, action.suit, actionSeq * 10L))
                        is HaftKhabisBotAi.BotDecision.PlayCard ->
                            apply(
                                HaftKhabisCommand.PlayCard(
                                    actor,
                                    action.entry.toSecretEntry(),
                                    action.chosenWildSuit,
                                    action.penaltyTargetPlayerId,
                                    actionSeq * 10L
                                )
                            )
                        is HaftKhabisBotAi.BotDecision.DrawFromPile ->
                            apply(HaftKhabisCommand.RequestDrawFromPile(actor, actionSeq * 10L))
                        is HaftKhabisBotAi.BotDecision.PassAfterDraw ->
                            apply(HaftKhabisCommand.PassAfterDraw(actor, actionSeq * 10L))
                        is HaftKhabisBotAi.BotDecision.AcceptPendingPenalty ->
                            apply(HaftKhabisCommand.AcceptPendingPenalty(actor, actionSeq * 10L))
                        is HaftKhabisBotAi.BotDecision.CatchSingleCard ->
                            apply(HaftKhabisCommand.CatchForgotSingleCard(actor, action.targetPlayerId, actionSeq * 10L))
                    }
                }
                HaftKhabisPhase.ROUND_REVEAL_PENDING -> {
                    val cmd = HaftKhabisDealGenerator.buildRoundRevealCommand(
                        matchState = s,
                        entriesBySlotRef = dealerEntries,
                        nowLogicalMs = actionSeq * 10L
                    ).getOrThrow()
                    apply(cmd)
                }
                HaftKhabisPhase.ROUND_RESULTS -> {
                    apply(HaftKhabisCommand.AdvanceToNextRound(seats.first(), s.roundIndex, actionSeq * 10L))
                }
                HaftKhabisPhase.MATCH_FINISHED -> break
            }
        }
        assertTrue("HaftKhabis did not finish within turn limit", sm.isMatchFinished)
        // Lower cumulative penalty score wins in Haft Khabis!
        val strongPenalty = sm.state.cumulativePenaltyScores[strongPlayer] ?: 0
        val weakPenalty = sm.state.cumulativePenaltyScores.entries.first { it.key != strongPlayer }.value
        val winner = when {
            strongPenalty < weakPenalty -> 0
            weakPenalty < strongPenalty -> 1
            else -> -1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // 6. Mensch (2-player head-to-head)
    // -------------------------------------------------------------------------

    private fun runMenschMatch(
        seed: Long,
        strong: BotDifficulty,
        weak: BotDifficulty,
        swapSeats: Boolean
    ): MatchOutcome {
        val pA = PlayerId("mn_a")
        val pB = PlayerId("mn_b")
        val seats = listOf(pA, pB)
        val diffByPlayer = if (!swapSeats) {
            mapOf(pA to strong, pB to weak)
        } else {
            mapOf(pA to weak, pB to strong)
        }
        val strongPlayer = if (!swapSeats) pA else pB
        val participants = seats.mapIndexed { idx, pid -> participant(pid, "P$idx", idx.toLong() + 1L) }
        val sm = MenschStateMachine(
            config = MenschConfig(
                threeRollsWhenEmpty = true,
                tripleSixForfeitsTurn = true,
                safeStartSquares = false,
                turnTimerSeconds = 0
            ),
            initialParticipants = participants,
            matchSeed = seedBytes(seed)
        )
        val ctx = sessionContext(participants)
        var actionSeq = 1L
        var turns = 0
        var illegal = 0

        while (!sm.isMatchFinished && turns < MAX_TURNS_PER_MATCH) {
            val s = sm.state
            turns++
            val actor = s.currentTurnPlayerId ?: error("Mensch missing turn player")
            val outcome = when (s.phase) {
                MenschPhase.AWAITING_ROLL ->
                    sm.applyCommand(ctx, ActionId("mn_${actionSeq++}"), MenschCommand.RollDice(actor, actionSeq * 10L))
                MenschPhase.AWAITING_MOVE -> {
                    val pawn = MenschBotAi.chooseBestMove(s, diffByPlayer.getValue(actor))
                        ?: error("MenschBotAi returned null")
                    sm.applyCommand(ctx, ActionId("mn_${actionSeq++}"), MenschCommand.MovePawn(actor, pawn, actionSeq * 10L))
                }
                MenschPhase.MATCH_OVER -> break
            }
            if (outcome !is GameTransitionOutcome.Applied) illegal++
        }
        assertTrue("Mensch did not finish within turn limit", sm.isMatchFinished)
        val winnerId = sm.state.winnerPlayerId
        val winner = when {
            winnerId == strongPlayer -> 0
            winnerId != null -> 1
            else -> -1
        }
        return MatchOutcome(winner, turns, illegal)
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun participant(id: PlayerId, name: String, joinOrder: Long): GameParticipantSnapshot =
        GameParticipantSnapshot(
            playerId = id,
            displayName = name,
            joinOrder = joinOrder,
            status = ParticipantStatus.ACTIVE
        )

    private fun sessionContext(participants: List<GameParticipantSnapshot>): GameSessionContext =
        GameSessionContext(
            roomId = roomId,
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = participants.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )

    private fun dummyHpkeKeys(seats: List<PlayerId>): Map<PlayerId, HpkePublicKey> =
        seats.associateWith { HpkePublicKey(byteArrayOf(1, 2, 3, 4)) }

    private fun seedBytes(seed: Long): ByteArray =
        ByteBuffer.allocate(32)
            .putLong(seed)
            .putLong(seed xor -0x61c8864680b583ebL)
            .putLong(seed * 31L)
            .putLong(seed.inv())
            .array()

    private class SeededSecurityRandom(seed: Long) : SecurityRandom {
        private val rng = Random(seed)
        override fun nextBytes(size: Int): ByteArray = ByteArray(size).also { rng.nextBytes(it) }
    }

    private object FastPassThroughSealerHook : HiddenStateSealerHook {
        override val isSealingEnabled: Boolean = true

        override fun sealForPlayer(
            roomId: RoomId,
            gameId: String,
            purpose: String,
            recipientPeerId: PeerId,
            recipientPublicKeysetBytes: ByteArray,
            plaintext: ByteArray
        ): Result<SealedPrivateGamePayload> = Result.success(
            SealedPrivateGamePayload(
                gameId = gameId,
                recipientPeerId = recipientPeerId,
                purpose = purpose,
                ciphertext = plaintext.copyOf()
            )
        )

        override fun openForPlayer(
            roomId: RoomId,
            sealedPayload: SealedPrivateGamePayload,
            recipientKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair
        ): Result<ByteArray> = Result.success(sealedPayload.ciphertext.copyOf())
    }
}
