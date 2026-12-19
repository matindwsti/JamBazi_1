package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "party_match_player_scores",
    primaryKeys = ["match_id", "player_id"],
    foreignKeys = [
        ForeignKey(
            entity = PartyMatchHistoryEntity::class,
            parentColumns = ["match_id"],
            childColumns = ["match_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["match_id"])]
)
data class PartyMatchPlayerScoreEntity(
    @ColumnInfo(name = "match_id")
    val matchId: Long,
    @ColumnInfo(name = "player_id")
    val playerId: String,
    @ColumnInfo(name = "display_name_fa")
    val displayNameFa: String,
    @ColumnInfo(name = "avatar_token")
    val avatarToken: String,
    @ColumnInfo(name = "total_score")
    val totalScore: Int,
    @ColumnInfo(name = "rank")
    val rank: Int,
    @ColumnInfo(name = "is_winner")
    val isWinner: Boolean
)
