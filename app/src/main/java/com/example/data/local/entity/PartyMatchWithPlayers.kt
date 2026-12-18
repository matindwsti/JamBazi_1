package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class PartyMatchWithPlayers(
    @Embedded
    val match: PartyMatchHistoryEntity,
    @Relation(
        parentColumn = "match_id",
        entityColumn = "match_id"
    )
    val players: List<PartyMatchPlayerScoreEntity>
)
