package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "party_match_history",
    indices = [
        Index(value = ["match_key"], unique = true),
        Index(value = ["finished_at_epoch_ms"])
    ]
)
data class PartyMatchHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "match_id")
    val matchId: Long = 0L,
    @ColumnInfo(name = "match_key")
    val matchKey: String,
    @ColumnInfo(name = "room_id")
    val roomId: String,
    @ColumnInfo(name = "game_id")
    val gameId: String,
    @ColumnInfo(name = "game_title_fa")
    val gameTitleFa: String,
    @ColumnInfo(name = "finished_at_epoch_ms")
    val finishedAtEpochMs: Long
)
