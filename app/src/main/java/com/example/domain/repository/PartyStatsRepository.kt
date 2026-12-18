package com.example.domain.repository

import com.example.domain.model.PartyLeaderboardEntry
import com.example.domain.model.PartyMatchRecord
import com.example.domain.model.PerGameWinSummary
import kotlinx.coroutines.flow.Flow

interface PartyStatsRepository {
    fun observeMatchHistory(limit: Int = 50): Flow<List<PartyMatchRecord>>
    suspend fun recordCompletedMatch(match: PartyMatchRecord): Boolean
    suspend fun clearAllStats()
}

/**
 * تجمیع قطعی آمار محلی دورهمی برای جدول «برترین‌های امشب» و خلاصه به تفکیک بازی.
 */
object PartyStatsAggregator {
    const val DEFAULT_TONIGHT_WINDOW_MS: Long = 12L * 60L * 60L * 1000L

    fun buildTonightLeaderboard(
        matches: List<PartyMatchRecord>,
        nowEpochMs: Long,
        windowMs: Long = DEFAULT_TONIGHT_WINDOW_MS
    ): List<PartyLeaderboardEntry> {
        val cutoff = nowEpochMs - windowMs
        val tonightMatches = matches.filter { it.finishedAtEpochMs >= cutoff }
        return aggregatePlayers(tonightMatches)
    }

    fun buildAllTimeLeaderboard(matches: List<PartyMatchRecord>): List<PartyLeaderboardEntry> {
        return aggregatePlayers(matches)
    }

    fun buildPerGameSummary(matches: List<PartyMatchRecord>): List<PerGameWinSummary> {
        if (matches.isEmpty()) return emptyList()
        return matches.groupBy { it.gameId }
            .values
            .map { group ->
                val sample = group.first()
                val winnerCounts = LinkedHashMap<String, Pair<String, Int>>()
                for (match in group) {
                    for (player in match.players) {
                        if (player.isWinner) {
                            val existing = winnerCounts[player.playerId]
                            winnerCounts[player.playerId] = player.displayNameFa to ((existing?.second ?: 0) + 1)
                        }
                    }
                }
                val top = winnerCounts.values.maxByOrNull { it.second }
                PerGameWinSummary(
                    gameId = sample.gameId,
                    gameTitleFa = sample.gameTitleFa,
                    matchesPlayed = group.size,
                    topWinnerNameFa = top?.first ?: "—",
                    topWinnerWins = top?.second ?: 0
                )
            }
            .sortedByDescending { it.matchesPlayed }
    }

    private fun aggregatePlayers(matches: List<PartyMatchRecord>): List<PartyLeaderboardEntry> {
        if (matches.isEmpty()) return emptyList()
        val acc = LinkedHashMap<String, MutableEntry>()
        for (match in matches.sortedBy { it.finishedAtEpochMs }) {
            for (player in match.players) {
                val entry = acc.getOrPut(player.playerId) {
                    MutableEntry(
                        playerId = player.playerId,
                        displayNameFa = player.displayNameFa,
                        avatarToken = player.avatarToken
                    )
                }
                if (player.displayNameFa.isNotBlank()) {
                    entry.displayNameFa = player.displayNameFa
                }
                if (player.avatarToken.isNotBlank()) {
                    entry.avatarToken = player.avatarToken
                }
                entry.matchesPlayed += 1
                if (player.isWinner) {
                    entry.wins += 1
                }
                entry.totalScore += player.totalScore
            }
        }
        return acc.values
            .map {
                PartyLeaderboardEntry(
                    playerId = it.playerId,
                    displayNameFa = it.displayNameFa,
                    avatarToken = it.avatarToken,
                    wins = it.wins,
                    matchesPlayed = it.matchesPlayed,
                    totalScore = it.totalScore
                )
            }
            .sortedWith(
                compareByDescending<PartyLeaderboardEntry> { it.wins }
                    .thenByDescending { it.totalScore }
                    .thenBy { it.displayNameFa }
            )
    }

    private class MutableEntry(
        val playerId: String,
        var displayNameFa: String,
        var avatarToken: String,
        var wins: Int = 0,
        var matchesPlayed: Int = 0,
        var totalScore: Int = 0
    )
}
