package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.local.entity.PartyMatchHistoryEntity
import com.example.data.local.entity.PartyMatchPlayerScoreEntity
import com.example.data.local.entity.PartyMatchWithPlayers
import kotlinx.coroutines.flow.Flow

@Dao
interface PartyStatsDao {

    @Transaction
    @Query(
        """
        SELECT * FROM party_match_history
        ORDER BY finished_at_epoch_ms DESC, match_id DESC
        LIMIT :limit
        """
    )
    fun observeRecentMatches(limit: Int): Flow<List<PartyMatchWithPlayers>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMatch(entity: PartyMatchHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayerScores(scores: List<PartyMatchPlayerScoreEntity>)

    @Transaction
    suspend fun recordMatchIfNew(
        entity: PartyMatchHistoryEntity,
        scoresBuilder: (Long) -> List<PartyMatchPlayerScoreEntity>
    ): Boolean {
        val insertedId = insertMatch(entity)
        if (insertedId <= 0L) return false
        val scores = scoresBuilder(insertedId)
        if (scores.isNotEmpty()) {
            insertPlayerScores(scores)
        }
        return true
    }

    @Query("DELETE FROM party_match_history")
    suspend fun deleteAllMatches()
}
