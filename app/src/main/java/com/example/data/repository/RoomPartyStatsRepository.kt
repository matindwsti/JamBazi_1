package com.example.data.repository

import com.example.data.local.dao.PartyStatsDao
import com.example.data.local.entity.PartyMatchHistoryEntity
import com.example.data.local.entity.PartyMatchPlayerScoreEntity
import com.example.data.local.entity.PartyMatchWithPlayers
import com.example.domain.model.PartyMatchPlayerRecord
import com.example.domain.model.PartyMatchRecord
import com.example.domain.repository.PartyStatsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomPartyStatsRepository(
    private val dao: PartyStatsDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : PartyStatsRepository {

    override fun observeMatchHistory(limit: Int): Flow<List<PartyMatchRecord>> {
        return dao.observeRecentMatches(limit).map { rows ->
            rows.map { it.toDomain() }
        }
    }

    override suspend fun recordCompletedMatch(match: PartyMatchRecord): Boolean = withContext(ioDispatcher) {
        require(match.matchKey.isNotBlank()) { "matchKey must not be blank" }
        require(match.gameId.isNotBlank()) { "gameId must not be blank" }

        val entity = PartyMatchHistoryEntity(
            matchKey = match.matchKey,
            roomId = match.roomId,
            gameId = match.gameId,
            gameTitleFa = match.gameTitleFa,
            finishedAtEpochMs = match.finishedAtEpochMs
        )
        dao.recordMatchIfNew(entity) { insertedMatchId ->
            match.players.map { p ->
                PartyMatchPlayerScoreEntity(
                    matchId = insertedMatchId,
                    playerId = p.playerId,
                    displayNameFa = p.displayNameFa,
                    avatarToken = p.avatarToken,
                    totalScore = p.totalScore,
                    rank = p.rank,
                    isWinner = p.isWinner
                )
            }
        }
    }

    override suspend fun clearAllStats() = withContext(ioDispatcher) {
        dao.deleteAllMatches()
    }

    private fun PartyMatchWithPlayers.toDomain(): PartyMatchRecord {
        return PartyMatchRecord(
            id = match.matchId,
            matchKey = match.matchKey,
            roomId = match.roomId,
            gameId = match.gameId,
            gameTitleFa = match.gameTitleFa,
            finishedAtEpochMs = match.finishedAtEpochMs,
            players = players
                .sortedWith(compareBy<PartyMatchPlayerScoreEntity> { it.rank }.thenBy { it.displayNameFa })
                .map {
                    PartyMatchPlayerRecord(
                        playerId = it.playerId,
                        displayNameFa = it.displayNameFa,
                        avatarToken = it.avatarToken,
                        totalScore = it.totalScore,
                        rank = it.rank,
                        isWinner = it.isWinner
                    )
                }
        )
    }
}
