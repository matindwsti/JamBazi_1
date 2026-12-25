package com.example.game.mafia.narrator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MafiaNarratorEngineTest {

    private fun names(count: Int): List<String> = (1..count).map { "بازیکن $it" }

    private fun completeDistribution(initial: MafiaNarratorState): MafiaNarratorState {
        var s = initial
        repeat(s.players.size) { idx ->
            assertEquals(NarratorPhase.ROLE_DISTRIBUTION, s.phase)
            assertEquals(idx, s.distributionCursorIndex)
            assertEquals(s.players[idx].playerId, s.currentDistributionPlayer?.playerId)
            s = MafiaNarratorEngine.confirmCurrentPlayerSawRole(s)
        }
        assertEquals(NarratorPhase.NIGHT_MAFIA, s.phase)
        assertNull(s.currentDistributionPlayer)
        return s
    }

    @Test
    fun recommendedRoleCounts_balancedAcrossFiveToTwelvePlayers() {
        for (count in MafiaNarratorConstants.MIN_PLAYERS..MafiaNarratorConstants.MAX_PLAYERS) {
            for (includeGodfather in listOf(false, true)) {
                for (includeSniper in listOf(false, true)) {
                    val config = MafiaNarratorConfig(
                        includeGodfather = includeGodfather,
                        includeSniper = includeSniper
                    )
                    val counts = MafiaNarratorEngine.recommendedRoleCounts(count, config)
                    assertEquals("Total roles must equal $count", count, counts.total)
                    assertEquals(count, counts.toRoleList().size)
                    assertTrue(
                        "Mafia (${counts.mafiaTotal}) must be strictly less than citizens (${counts.citizenTotal}) for $count players",
                        counts.mafiaTotal < counts.citizenTotal
                    )
                    assertTrue(counts.mafiaTotal >= 1)
                    assertEquals(1, counts.doctor)
                    assertEquals(1, counts.detective)
                    if (includeGodfather && count >= MafiaNarratorConstants.MIN_GODFATHER_PLAYERS) {
                        assertEquals(1, counts.godfather)
                    } else {
                        assertEquals(0, counts.godfather)
                    }
                    assertEquals(if (includeSniper) 1 else 0, counts.sniper)
                    assertTrue(counts.citizen >= 0)
                }
            }
        }
    }

    @Test
    fun startMatch_deterministicWithSeedAndVariedWithSecureRandom() {
        val baseNames = names(8)
        val cfg = MafiaNarratorConfig(includeGodfather = true, includeSniper = true)
        val a = MafiaNarratorEngine.startMatch(baseNames, config = cfg, seed = 42L)
        val b = MafiaNarratorEngine.startMatch(baseNames, config = cfg, seed = 42L)
        assertEquals(a.players.map { it.role }, b.players.map { it.role })
        assertEquals(42L, a.rngSeed)

        // With seed = null (SecureRandom), repeated shuffles should not all be identical
        val roleVectors = (1..8).map {
            MafiaNarratorEngine.startMatch(baseNames, config = cfg, seed = null).players.map { p -> p.role }
        }.toSet()
        assertTrue("Expected multiple distinct SecureRandom shuffles", roleVectors.size > 1)
    }

    @Test
    fun startMatch_deduplicatesNamesAndValidatesBounds() {
        val state = MafiaNarratorEngine.startMatch(
            playerNames = listOf("علی", "علی", "سارا", "رضا", "مریم"),
            seed = 7L
        )
        assertEquals(5, state.players.size)
        assertEquals(5, state.players.map { it.displayName }.toSet().size)
        assertEquals("علی", state.players[0].displayName)
        assertEquals("علی (۲)", state.players[1].displayName)

        assertThrowsIllegalArgument {
            MafiaNarratorEngine.startMatch(names(4), seed = 1L)
        }
        assertThrowsIllegalArgument {
            MafiaNarratorEngine.startMatch(names(13), seed = 1L)
        }
        assertThrowsIllegalArgument {
            MafiaNarratorEngine.startMatch(listOf("علی", " ", "سارا", "رضا", "مریم"), seed = 1L)
        }
    }

    @Test
    fun roleDistribution_stepsThroughEveryPlayerThenEntersNightOne() {
        val start = MafiaNarratorEngine.startMatch(names(6), narratorName = "مهدی", seed = 100L)
        assertEquals("مهدی", start.narratorName)
        val night1 = completeDistribution(start)
        assertEquals(1, night1.roundNumber)
        assertEquals(NarratorPhase.NIGHT_MAFIA, night1.phase)
    }

    @Test
    fun nightResolution_doctorSaveHidesIdentityInPublicReportAndLogsPrivateNote() {
        var s = completeDistribution(
            MafiaNarratorEngine.startMatch(
                playerNames = names(6),
                config = MafiaNarratorConfig(includeGodfather = true, includeSniper = false),
                seed = 123L
            )
        )
        val citizen = s.alivePlayers.first { it.role == NarratorRole.CITIZEN }

        s = MafiaNarratorEngine.recordMafiaTarget(s, citizen.playerId)
        assertEquals(NarratorPhase.NIGHT_DOCTOR, s.phase)
        s = MafiaNarratorEngine.recordDoctorSave(s, citizen.playerId)
        assertEquals(NarratorPhase.NIGHT_DETECTIVE, s.phase)
        s = MafiaNarratorEngine.recordDetectiveQuery(s, null)
        s = MafiaNarratorEngine.advanceAfterDetective(s)

        assertEquals(NarratorPhase.MORNING_REPORT, s.phase)
        val report = s.lastMorningReport
        assertNotNull(report)
        assertTrue(report!!.eliminatedPlayerIds.isEmpty())
        assertEquals(MafiaNarratorConstants.NO_KILL_MORNING_SUMMARY_FA, report.publicMorningSummaryFa)
        assertFalse(report.publicMorningSummaryFa.contains("دکتر"))
        assertTrue(report.narratorPrivateNotesFa.any { it.contains("دکتر") && it.contains(citizen.displayName) })
        assertTrue(s.playerById(citizen.playerId)!!.isAlive)
    }

    @Test
    fun doctorSelfSaveLimit_enforcedOnSecondAttempt() {
        var s = completeDistribution(
            MafiaNarratorEngine.startMatch(
                playerNames = names(6),
                config = MafiaNarratorConfig(maxDoctorSelfSaves = 1, includeSniper = false),
                seed = 55L
            )
        )
        val doctor = s.alivePlayerWithRole(NarratorRole.DOCTOR)!!

        // Night 1: first self-save succeeds
        s = MafiaNarratorEngine.recordMafiaTarget(s, null)
        s = MafiaNarratorEngine.recordDoctorSave(s, doctor.playerId)
        assertEquals(1, s.doctorSelfSavesUsed)
        assertFalse(s.canDoctorSelfSaveNow)
        s = MafiaNarratorEngine.advanceAfterDetective(s)
        s = MafiaNarratorEngine.proceedFromMorningToDay(s)
        s = MafiaNarratorEngine.startDayVoting(s)
        s = MafiaNarratorEngine.resolveDayElimination(s, null)

        // Night 2: second self-save must be rejected
        s = MafiaNarratorEngine.recordMafiaTarget(s, null)
        assertEquals(NarratorPhase.NIGHT_DOCTOR, s.phase)
        assertThrowsIllegalArgument {
            MafiaNarratorEngine.recordDoctorSave(s, doctor.playerId)
        }

        // Saving another player succeeds
        val other = s.alivePlayers.first { it.playerId != doctor.playerId }
        s = MafiaNarratorEngine.recordDoctorSave(s, other.playerId)
        assertEquals(1, s.doctorSelfSavesUsed)
    }

    @Test
    fun detectiveQuery_mafiaPositiveAndGodfatherNegative() {
        var s = completeDistribution(
            MafiaNarratorEngine.startMatch(
                playerNames = names(7),
                config = MafiaNarratorConfig(includeGodfather = true, includeSniper = false),
                seed = 77L
            )
        )
        val simpleMafia = s.alivePlayerWithRole(NarratorRole.MAFIA)!!
        val godfather = s.alivePlayerWithRole(NarratorRole.GODFATHER)!!
        val detective = s.alivePlayerWithRole(NarratorRole.DETECTIVE)!!

        // Night 1: query simple Mafia -> positive
        s = MafiaNarratorEngine.recordMafiaTarget(s, null)
        s = MafiaNarratorEngine.recordDoctorSave(s, null)
        s = MafiaNarratorEngine.recordDetectiveQuery(s, simpleMafia.playerId)
        assertEquals(true, s.nightDraft.detectiveQueryPositive)
        assertEquals(MafiaNarratorConstants.DETECTIVE_POSITIVE_BADGE_FA, s.nightDraft.detectiveBadgeFa)
        assertThrowsIllegalArgument {
            MafiaNarratorEngine.recordDetectiveQuery(s, detective.playerId)
        }
        s = MafiaNarratorEngine.advanceAfterDetective(s)
        assertTrue(
            s.lastMorningReport!!.narratorPrivateNotesFa.any {
                it.contains(MafiaNarratorConstants.DETECTIVE_POSITIVE_BADGE_FA)
            }
        )
        s = MafiaNarratorEngine.proceedFromMorningToDay(s)
        s = MafiaNarratorEngine.startDayVoting(s)
        s = MafiaNarratorEngine.resolveDayElimination(s, null)

        // Night 2: query Godfather -> negative!
        s = MafiaNarratorEngine.recordMafiaTarget(s, null)
        s = MafiaNarratorEngine.recordDoctorSave(s, null)
        s = MafiaNarratorEngine.recordDetectiveQuery(s, godfather.playerId)
        assertEquals(false, s.nightDraft.detectiveQueryPositive)
        assertEquals(MafiaNarratorConstants.DETECTIVE_NEGATIVE_BADGE_FA, s.nightDraft.detectiveBadgeFa)
    }

    @Test
    fun sniperShot_hitsMafiaEliminatesMafiaAndMisfireOnCitizenEliminatesSniper() {
        // Case A: Sniper shoots Mafia (not saved) -> Mafia eliminated, bullet spent
        var hitState = completeDistribution(
            MafiaNarratorEngine.startMatch(
                playerNames = names(8),
                config = MafiaNarratorConfig(includeGodfather = true, includeSniper = true, maxSniperShots = 1),
                seed = 88L
            )
        )
        val mafia = hitState.alivePlayerWithRole(NarratorRole.MAFIA)!!
        val sniperA = hitState.alivePlayerWithRole(NarratorRole.SNIPER)!!
        hitState = MafiaNarratorEngine.recordMafiaTarget(hitState, null)
        hitState = MafiaNarratorEngine.recordDoctorSave(hitState, null)
        hitState = MafiaNarratorEngine.advanceAfterDetective(hitState)
        assertEquals(NarratorPhase.NIGHT_SNIPER, hitState.phase)
        hitState = MafiaNarratorEngine.recordSniperAction(hitState, mafia.playerId)
        assertEquals(0, hitState.sniperShotsRemaining)
        assertEquals(NarratorPhase.MORNING_REPORT, hitState.phase)
        assertFalse(hitState.playerById(mafia.playerId)!!.isAlive)
        assertEquals(NarratorEliminationReason.SNIPER_SHOT, hitState.playerById(mafia.playerId)!!.eliminationReason)
        assertTrue(hitState.playerById(sniperA.playerId)!!.isAlive)

        // Case B: Sniper shoots Mafia saved by Doctor -> Mafia survives, bullet still spent
        var savedState = completeDistribution(
            MafiaNarratorEngine.startMatch(
                playerNames = names(8),
                config = MafiaNarratorConfig(includeGodfather = true, includeSniper = true, maxSniperShots = 1),
                seed = 88L
            )
        )
        val mafiaB = savedState.alivePlayerWithRole(NarratorRole.MAFIA)!!
        savedState = MafiaNarratorEngine.recordMafiaTarget(savedState, null)
        savedState = MafiaNarratorEngine.recordDoctorSave(savedState, mafiaB.playerId)
        savedState = MafiaNarratorEngine.advanceAfterDetective(savedState)
        savedState = MafiaNarratorEngine.recordSniperAction(savedState, mafiaB.playerId)
        assertEquals(0, savedState.sniperShotsRemaining)
        assertTrue(savedState.playerById(mafiaB.playerId)!!.isAlive)
        assertEquals(MafiaNarratorConstants.NO_KILL_MORNING_SUMMARY_FA, savedState.lastMorningReport!!.publicMorningSummaryFa)

        // Case C: Sniper shoots Citizen -> Citizen lives, Sniper eliminated (SNIPER_MISFIRE)
        var misfireState = completeDistribution(
            MafiaNarratorEngine.startMatch(
                playerNames = names(8),
                config = MafiaNarratorConfig(includeGodfather = true, includeSniper = true, maxSniperShots = 1),
                seed = 88L
            )
        )
        val citizen = misfireState.alivePlayerWithRole(NarratorRole.CITIZEN)!!
        val sniperC = misfireState.alivePlayerWithRole(NarratorRole.SNIPER)!!
        misfireState = MafiaNarratorEngine.recordMafiaTarget(misfireState, null)
        misfireState = MafiaNarratorEngine.recordDoctorSave(misfireState, null)
        misfireState = MafiaNarratorEngine.advanceAfterDetective(misfireState)
        misfireState = MafiaNarratorEngine.recordSniperAction(misfireState, citizen.playerId)
        assertTrue(misfireState.playerById(citizen.playerId)!!.isAlive)
        assertFalse(misfireState.playerById(sniperC.playerId)!!.isAlive)
        assertEquals(NarratorEliminationReason.SNIPER_MISFIRE, misfireState.playerById(sniperC.playerId)!!.eliminationReason)
        assertTrue(misfireState.lastMorningReport!!.publicMorningSummaryFa.contains(sniperC.displayName))
        assertFalse(misfireState.lastMorningReport.publicMorningSummaryFa.contains(citizen.displayName))
    }

    @Test
    fun deadSpecialRoles_areAutomaticallySkippedInNightSequence() {
        var s = completeDistribution(
            MafiaNarratorEngine.startMatch(
                playerNames = names(10),
                config = MafiaNarratorConfig(includeGodfather = true, includeSniper = true, maxSniperShots = 1),
                seed = 99L
            )
        )
        val doctor = s.alivePlayerWithRole(NarratorRole.DOCTOR)!!
        val detective = s.alivePlayerWithRole(NarratorRole.DETECTIVE)!!
        val sniper = s.alivePlayerWithRole(NarratorRole.SNIPER)!!

        // Eliminate Doctor, Detective, and Sniper across 3 rounds
        // Round 1: kill Doctor at night, vote Detective during day
        s = MafiaNarratorEngine.recordMafiaTarget(s, doctor.playerId)
        s = MafiaNarratorEngine.recordDoctorSave(s, null)
        s = MafiaNarratorEngine.advanceAfterDetective(s)
        s = MafiaNarratorEngine.recordSniperAction(s, null) // skip without spending bullet
        assertEquals(1, s.sniperShotsRemaining)
        s = MafiaNarratorEngine.proceedFromMorningToDay(s)
        s = MafiaNarratorEngine.startDayVoting(s)
        s = MafiaNarratorEngine.resolveDayElimination(s, detective.playerId)

        // Round 2: both Doctor and Detective dead -> NIGHT_MAFIA jumps directly to NIGHT_SNIPER
        assertEquals(NarratorPhase.NIGHT_MAFIA, s.phase)
        s = MafiaNarratorEngine.recordMafiaTarget(s, sniper.playerId)
        assertEquals(NarratorPhase.NIGHT_SNIPER, s.phase)
        s = MafiaNarratorEngine.recordSniperAction(s, null)
        assertEquals(NarratorPhase.MORNING_REPORT, s.phase)
        assertFalse(s.playerById(sniper.playerId)!!.isAlive)
        s = MafiaNarratorEngine.proceedFromMorningToDay(s)
        s = MafiaNarratorEngine.startDayVoting(s)
        s = MafiaNarratorEngine.resolveDayElimination(s, null)

        // Round 3: Doctor, Detective, and Sniper all dead -> NIGHT_MAFIA jumps directly to MORNING_REPORT
        assertEquals(NarratorPhase.NIGHT_MAFIA, s.phase)
        s = MafiaNarratorEngine.recordMafiaTarget(s, null)
        assertEquals(NarratorPhase.MORNING_REPORT, s.phase)
    }

    @Test
    fun fullMultiRoundMatch_citizenVictoryAndMafiaVictoryVerifyLogs() {
        // Citizen Victory (6 players: 2 Mafia, 4 Citizens)
        var cState = completeDistribution(
            MafiaNarratorEngine.startMatch(
                playerNames = names(6),
                config = MafiaNarratorConfig(includeGodfather = true, includeSniper = false),
                seed = 2026L
            )
        )
        val mafias = cState.players.filter { it.faction == NarratorFaction.MAFIA }
        assertEquals(2, mafias.size)

        // Round 1: no night kill, day votes eliminate first Mafia
        cState = MafiaNarratorEngine.recordMafiaTarget(cState, null)
        cState = MafiaNarratorEngine.recordDoctorSave(cState, null)
        cState = MafiaNarratorEngine.advanceAfterDetective(cState)
        cState = MafiaNarratorEngine.proceedFromMorningToDay(cState)
        cState = MafiaNarratorEngine.startDayVoting(cState)
        cState = MafiaNarratorEngine.adjustDayVote(cState, mafias[0].playerId, 10)
        assertEquals(cState.alivePlayers.size, cState.dayVoteCounts[mafias[0].playerId])
        cState = MafiaNarratorEngine.resolveDayElimination(cState, mafias[0].playerId)
        assertEquals(NarratorPhase.NIGHT_MAFIA, cState.phase)
        assertEquals(2, cState.roundNumber)

        // Round 2: day votes eliminate second Mafia -> CITIZEN wins!
        cState = MafiaNarratorEngine.recordMafiaTarget(cState, null)
        cState = MafiaNarratorEngine.recordDoctorSave(cState, null)
        cState = MafiaNarratorEngine.advanceAfterDetective(cState)
        cState = MafiaNarratorEngine.proceedFromMorningToDay(cState)
        cState = MafiaNarratorEngine.startDayVoting(cState)
        cState = MafiaNarratorEngine.resolveDayElimination(cState, mafias[1].playerId)
        assertEquals(NarratorPhase.MATCH_FINISHED, cState.phase)
        assertEquals(NarratorFaction.CITIZEN, cState.winnerFaction)
        assertNotNull(cState.winReasonFa)
        assertEquals(2, cState.roundLogs.size)

        // Mafia Victory via night kill reaching parity (6 players: 2 Mafia, 4 Citizens)
        var mState = completeDistribution(
            MafiaNarratorEngine.startMatch(
                playerNames = names(6),
                config = MafiaNarratorConfig(includeGodfather = true, includeSniper = false),
                seed = 2026L
            )
        )
        val citizens = mState.players.filter { it.faction == NarratorFaction.CITIZEN }
        // Round 1: eliminate 1 citizen at night and 1 citizen by day -> 2 Mafia vs 2 Citizens = parity on morning?
        // Actually after Round 1 night (3C vs 2M) -> Round 1 day eliminates 2nd citizen (2C vs 2M) -> MAFIA wins immediately!
        mState = MafiaNarratorEngine.recordMafiaTarget(mState, citizens.first { it.role == NarratorRole.CITIZEN }.playerId)
        mState = MafiaNarratorEngine.recordDoctorSave(mState, null)
        mState = MafiaNarratorEngine.advanceAfterDetective(mState)
        mState = MafiaNarratorEngine.proceedFromMorningToDay(mState)
        assertEquals(NarratorPhase.DAY_DISCUSSION, mState.phase)
        mState = MafiaNarratorEngine.startDayVoting(mState)
        val nextCitizen = mState.alivePlayers.first { it.faction == NarratorFaction.CITIZEN }
        mState = MafiaNarratorEngine.resolveDayElimination(mState, nextCitizen.playerId)
        assertEquals(NarratorPhase.MATCH_FINISHED, mState.phase)
        assertEquals(NarratorFaction.MAFIA, mState.winnerFaction)
        assertEquals(1, mState.roundLogs.size)

        // Mafia Victory checked cleanly at MORNING_REPORT when night shot achieves parity
        var mNightState = completeDistribution(
            MafiaNarratorEngine.startMatch(
                playerNames = names(6),
                config = MafiaNarratorConfig(includeGodfather = true, includeSniper = false),
                seed = 2026L
            )
        )
        val cids = mNightState.players.filter { it.faction == NarratorFaction.CITIZEN }.map { it.playerId }
        // Round 1: vote out 1 citizen by day (no night kill) -> 2M vs 3C
        mNightState = MafiaNarratorEngine.recordMafiaTarget(mNightState, null)
        mNightState = MafiaNarratorEngine.recordDoctorSave(mNightState, null)
        mNightState = MafiaNarratorEngine.advanceAfterDetective(mNightState)
        mNightState = MafiaNarratorEngine.proceedFromMorningToDay(mNightState)
        mNightState = MafiaNarratorEngine.startDayVoting(mNightState)
        mNightState = MafiaNarratorEngine.resolveDayElimination(mNightState, cids[0])
        // Round 2: kill 1 citizen at night -> 2M vs 2C; morning report still shows first, then transitions to MATCH_FINISHED
        mNightState = MafiaNarratorEngine.recordMafiaTarget(mNightState, cids[1])
        if (mNightState.phase == NarratorPhase.NIGHT_DOCTOR) {
            mNightState = MafiaNarratorEngine.recordDoctorSave(mNightState, null)
        }
        if (mNightState.phase == NarratorPhase.NIGHT_DETECTIVE) {
            mNightState = MafiaNarratorEngine.advanceAfterDetective(mNightState)
        }
        assertEquals(NarratorPhase.MORNING_REPORT, mNightState.phase)
        assertTrue(mNightState.lastMorningReport!!.eliminatedPlayerIds.contains(cids[1]))
        mNightState = MafiaNarratorEngine.proceedFromMorningToDay(mNightState)
        assertEquals(NarratorPhase.MATCH_FINISHED, mNightState.phase)
        assertEquals(NarratorFaction.MAFIA, mNightState.winnerFaction)
        assertEquals(2, mNightState.roundLogs.size)
    }

    private fun assertThrowsIllegalArgument(block: () -> Unit) {
        var thrown = false
        try {
            block()
        } catch (_: IllegalArgumentException) {
            thrown = true
        }
        assertTrue("Expected IllegalArgumentException to be thrown", thrown)
    }
}
