package com.example.domain.model

import com.example.data.repository.InMemoryAppPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerStatsAndAchievementsTest {

    @Test
    fun record_deduplicatesByMatchIdAndRejectsBlankIds() {
        var archive = PlayerStatsArchive()
        val (afterBlank, blankInserted) = archive.record(
            PlayerMatchRecord(
                matchId = "   ",
                gameId = "hokm",
                mode = MatchPlayMode.SOLO_AI,
                didLocalPlayerWin = true,
                winnerDisplayName = "علی",
                playerCount = 4,
                botDifficulty = BotDifficulty.MEDIUM,
                completedAtEpochMs = 1_000L
            )
        )
        assertFalse(blankInserted)
        assertEquals(0, afterBlank.records.size)

        val match = PlayerMatchRecord(
            matchId = "room1:hokm:m1",
            gameId = "hokm",
            mode = MatchPlayMode.SOLO_AI,
            didLocalPlayerWin = true,
            winnerDisplayName = "مهدی",
            playerCount = 4,
            botDifficulty = BotDifficulty.EASY,
            completedAtEpochMs = 2_000L
        )
        val (afterFirst, firstInserted) = archive.record(match)
        assertTrue(firstInserted)
        archive = afterFirst

        val (afterDup, dupInserted) = archive.record(
            match.copy(didLocalPlayerWin = false, winnerDisplayName = "ربات")
        )
        assertFalse(dupInserted)
        assertEquals(1, afterDup.records.size)
        assertTrue(afterDup.records.first().didLocalPlayerWin)
        assertEquals("مهدی", afterDup.records.first().winnerDisplayName)
    }

    @Test
    fun computeStats_calculatesWinRateStreaksFavoriteGameAndPerGameStats() {
        var archive = PlayerStatsArchive()
        val timeline = listOf(
            PlayerMatchRecord("m1", "hokm", MatchPlayMode.SOLO_AI, true, "سارا", 4, BotDifficulty.EASY, 100L),
            PlayerMatchRecord("m2", "hokm", MatchPlayMode.SOLO_AI, true, "سارا", 4, BotDifficulty.MEDIUM, 200L),
            PlayerMatchRecord("m3", "uno", MatchPlayMode.SOLO_AI, true, "سارا", 4, BotDifficulty.HARD, 300L),
            PlayerMatchRecord("m4", "hokm", MatchPlayMode.LOCAL_NETWORK, false, "رضا", 4, null, 400L),
            PlayerMatchRecord("m5", "mensch", MatchPlayMode.PASS_AND_PLAY, true, "سارا", 3, null, 500L)
        )
        for (m in timeline) {
            archive = archive.record(m).first
        }

        val stats = archive.computeStats()
        assertEquals(5, stats.totalMatches)
        assertEquals(4, stats.totalWins)
        assertEquals(80, stats.winRatePercent)
        assertEquals(1, stats.currentWinStreak)
        assertEquals(3, stats.bestWinStreak)
        assertEquals("hokm", stats.favoriteGameId)
        assertEquals(3, stats.uniqueGamesPlayedCount)
        assertEquals(1, stats.passAndPlayMatchesCount)
        assertEquals(1, stats.localNetworkMatchesCount)
        assertEquals(1, stats.hardBotWinsCount)

        val hokmStat = stats.perGameStats["hokm"]!!
        assertEquals(3, hokmStat.played)
        assertEquals(2, hokmStat.wins)
        assertEquals(67, hokmStat.winRatePercent)
    }

    @Test
    fun jsonCodec_roundTripsPersianTextSpecialCharsAndHandlesCorruption() {
        var archive = PlayerStatsArchive()
        archive = archive.record(
            PlayerMatchRecord(
                matchId = "pnp:mafia:\"run-1\"\\a",
                gameId = "mafia",
                mode = MatchPlayMode.PASS_AND_PLAY,
                didLocalPlayerWin = false,
                winnerDisplayName = "تیم «مافیا»",
                playerCount = 7,
                botDifficulty = null,
                completedAtEpochMs = 1_700_000_000_000L
            )
        ).first
        archive = archive.record(
            PlayerMatchRecord(
                matchId = "solo:chahar_barg:1",
                gameId = "chahar_barg",
                mode = MatchPlayMode.SOLO_AI,
                didLocalPlayerWin = true,
                winnerDisplayName = "مریم",
                playerCount = 2,
                botDifficulty = BotDifficulty.HARD,
                completedAtEpochMs = 1_700_000_005_000L
            )
        ).first

        val encoded = PlayerStatsArchiveJsonCodec.encode(archive)
        val decoded = PlayerStatsArchiveJsonCodec.decode(encoded)
        assertEquals(archive, decoded)

        assertTrue(PlayerStatsArchiveJsonCodec.decode("").records.isEmpty())
        assertTrue(PlayerStatsArchiveJsonCodec.decode("{not-valid-json").records.isEmpty())
        assertNull(PlayerStatsArchiveJsonCodec.decode("null").computeStats().favoriteGameId)
    }

    @Test
    fun achievements_unlockAllEightAndProgressRankTitlesDeterministically() {
        var archive = PlayerStatsArchive()
        assertEquals("تازه‌وارد جمع", archive.computeRankTitleFa())

        val matches = buildList {
            // 5 card-game wins across hokm, chahar_barg, uno, haft_khabis (includes 1 HARD AI win + 3-win streak)
            add(PlayerMatchRecord("c1", "hokm", MatchPlayMode.SOLO_AI, true, "من", 4, BotDifficulty.HARD, 1L))
            add(PlayerMatchRecord("c2", "chahar_barg", MatchPlayMode.SOLO_AI, true, "من", 2, BotDifficulty.MEDIUM, 2L))
            add(PlayerMatchRecord("c3", "uno", MatchPlayMode.SOLO_AI, true, "من", 4, BotDifficulty.MEDIUM, 3L))
            add(PlayerMatchRecord("c4", "haft_khabis", MatchPlayMode.SOLO_AI, true, "من", 4, BotDifficulty.EASY, 4L))
            add(PlayerMatchRecord("c5", "hokm", MatchPlayMode.LOCAL_NETWORK, true, "من", 4, null, 5L))
            // 3 social detective matches across mafia, spy, codenames (2 Pass-and-Play + 1 Local Network)
            add(PlayerMatchRecord("s1", "mafia", MatchPlayMode.PASS_AND_PLAY, false, "تیم شهروندان", 6, null, 6L))
            add(PlayerMatchRecord("s2", "spy", MatchPlayMode.PASS_AND_PLAY, false, "آرش", 5, null, 7L))
            add(PlayerMatchRecord("s3", "codenames", MatchPlayMode.LOCAL_NETWORK, true, "من", 4, null, 8L))
            // Pad up to 20 total matches
            for (i in 9..20) {
                add(PlayerMatchRecord("v$i", "mensch", MatchPlayMode.PASS_AND_PLAY, false, "ندا", 4, null, i.toLong()))
            }
        }
        for (m in matches) {
            archive = archive.record(m).first
        }

        val stats = archive.computeStats()
        val achievements = archive.computeAchievements(stats).associateBy { it.id }

        assertEquals(8, achievements.size)
        for (id in JamBaziAchievementId.entries) {
            assertTrue("Expected $id to be unlocked", achievements[id]!!.isUnlocked)
            assertEquals(id.target, achievements[id]!!.current)
        }
        assertEquals("افسانه جمع‌بازی", archive.computeRankTitleFa(stats))
    }

    @Test
    fun archiveRetention_capsDetailListAt200WhilePreservingLifetimeCounters() {
        var archive = PlayerStatsArchive()
        for (i in 1..215) {
            archive = archive.record(
                PlayerMatchRecord(
                    matchId = "bulk_$i",
                    gameId = if (i == 1) "yogi" else "hokm",
                    mode = if (i % 2 == 0) MatchPlayMode.PASS_AND_PLAY else MatchPlayMode.SOLO_AI,
                    didLocalPlayerWin = i <= 10 || i == 215,
                    winnerDisplayName = "بازیکن",
                    playerCount = 4,
                    botDifficulty = if (i == 1) BotDifficulty.HARD else BotDifficulty.MEDIUM,
                    completedAtEpochMs = i.toLong()
                )
            ).first
        }

        assertEquals(PlayerStatsArchive.MAX_RETAINED_RECORDS, archive.records.size)
        val roundTripped = PlayerStatsArchiveJsonCodec.decode(PlayerStatsArchiveJsonCodec.encode(archive))
        val stats = roundTripped.computeStats()
        assertEquals(215, stats.totalMatches)
        assertEquals(11, stats.totalWins)
        assertEquals(2, stats.uniqueGamesPlayedCount)
        assertEquals(1, stats.hardBotWinsCount)
        assertEquals(107, stats.passAndPlayMatchesCount)
    }

    @Test
    fun archiveRetention_preservesWinStreakAcross200RecordEvictionBoundary() {
        var archive = PlayerStatsArchive()
        // #3..#10 are 8 consecutive wins: after 205 records, #1..#5 are evicted (trailingWinStreak = 3)
        // and #6..#205 are retained (leading 5 wins merge with evicted tail -> bestWinStreak = 8).
        for (i in 1..205) {
            val isWin = i in 3..10
            archive = archive.record(
                PlayerMatchRecord(
                    matchId = "boundary_$i",
                    gameId = "hokm",
                    mode = MatchPlayMode.SOLO_AI,
                    didLocalPlayerWin = isWin,
                    winnerDisplayName = "بازیکن",
                    playerCount = 4,
                    botDifficulty = BotDifficulty.MEDIUM,
                    completedAtEpochMs = i.toLong()
                )
            ).first
        }
        val midStats = PlayerStatsArchiveJsonCodec.decode(PlayerStatsArchiveJsonCodec.encode(archive)).computeStats()
        assertEquals(200, archive.records.size)
        assertEquals(3, archive.lifetimeCounters.evictedTrailingWinStreak)
        assertEquals(8, midStats.bestWinStreak)
        assertEquals(0, midStats.currentWinStreak)

        // Second check: active win streak starting at #198 and continuing through #400 (203 wins).
        var streakArchive = PlayerStatsArchive()
        for (i in 1..205) {
            streakArchive = streakArchive.record(
                PlayerMatchRecord(
                    matchId = "allwin_$i",
                    gameId = "dots_and_boxes",
                    mode = MatchPlayMode.SOLO_AI,
                    didLocalPlayerWin = i >= 198 || i <= 5,
                    winnerDisplayName = "بازیکن",
                    playerCount = 2,
                    botDifficulty = BotDifficulty.HARD,
                    completedAtEpochMs = i.toLong()
                )
            ).first
        }
        // Evicted: #1..#5 (all wins -> trailingWinStreak = 5, best = 5).
        // Retained: #6..#197 (losses -> resets current streak), #198..#205 (8 wins).
        val afterFirst = streakArchive.computeStats()
        assertEquals(5, streakArchive.lifetimeCounters.evictedTrailingWinStreak)
        assertEquals(8, afterFirst.currentWinStreak)
        assertEquals(8, afterFirst.bestWinStreak)

        // Now record #206..#400 as wins (195 more wins -> #198..#400 is a 203-win streak crossing eviction!).
        for (i in 206..400) {
            streakArchive = streakArchive.record(
                PlayerMatchRecord(
                    matchId = "allwin_$i",
                    gameId = "dots_and_boxes",
                    mode = MatchPlayMode.SOLO_AI,
                    didLocalPlayerWin = true,
                    winnerDisplayName = "بازیکن",
                    playerCount = 2,
                    botDifficulty = BotDifficulty.HARD,
                    completedAtEpochMs = i.toLong()
                )
            ).first
        }
        val decoded = PlayerStatsArchiveJsonCodec.decode(PlayerStatsArchiveJsonCodec.encode(streakArchive))
        assertEquals(3, decoded.lifetimeCounters.evictedTrailingWinStreak) // #198, #199, #200 evicted!
        val finalStats = decoded.computeStats()
        assertEquals(203, finalStats.currentWinStreak)
        assertEquals(203, finalStats.bestWinStreak)

        // Backward-compatibility check: legacy JSON missing "ts" decodes cleanly with trailingWinStreak = 0
        val legacyJson = """{"v":1,"c":{"m":5,"w":5,"bs":5,"pp":0,"ln":0,"hw":0,"cw":0,"sd":0,"gp":{"hokm":5},"gw":{"hokm":5},"ug":["hokm"]},"r":[]}"""
        val legacyDecoded = PlayerStatsArchiveJsonCodec.decode(legacyJson)
        assertEquals(0, legacyDecoded.lifetimeCounters.evictedTrailingWinStreak)
        assertEquals(5, legacyDecoded.computeStats().bestWinStreak)
    }

    @Test
    fun inMemoryPreferencesRepository_recordsDeduplicatesAndClearsArchive() = runBlocking {
        val repo = InMemoryAppPreferencesRepository()
        val rec = PlayerMatchRecord(
            matchId = "pnp:mensch:abc",
            gameId = "mensch",
            mode = MatchPlayMode.PASS_AND_PLAY,
            didLocalPlayerWin = true,
            winnerDisplayName = "کیان",
            playerCount = 4,
            botDifficulty = null,
            completedAtEpochMs = 42_000L
        )
        assertTrue(repo.recordPlayerMatch(rec))
        assertFalse(repo.recordPlayerMatch(rec))
        val decoded = PlayerStatsArchiveJsonCodec.decode(repo.preferences.first().playerStatsArchiveJson)
        assertEquals(1, decoded.records.size)

        repo.clearPlayerStatsArchive()
        val cleared = PlayerStatsArchiveJsonCodec.decode(repo.preferences.first().playerStatsArchiveJson)
        assertTrue(cleared.records.isEmpty())
    }
}
