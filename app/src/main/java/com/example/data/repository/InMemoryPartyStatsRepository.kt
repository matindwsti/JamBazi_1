package com.example.data.repository

import com.example.domain.model.PartyMatchRecord
import com.example.domain.repository.PartyStatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class InMemoryPartyStatsRepository(
    initialMatches: List<PartyMatchRecord> = emptyList()
) : PartyStatsRepository {

    private val matchesFlow = MutableStateFlow(initialMatches)
    private var nextId = (initialMatches.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeMatchHistory(limit: Int): Flow<List<PartyMatchRecord>> {
        return matchesFlow.map { list ->
            list.sortedByDescending { it.finishedAtEpochMs }.take(limit)
        }
    }

    override suspend fun recordCompletedMatch(match: PartyMatchRecord): Boolean {
        var inserted = false
        matchesFlow.update { current ->
            if (current.any { it.matchKey == match.matchKey }) {
                current
            } else {
                inserted = true
                val assigned = match.copy(id = nextId++)
                listOf(assigned) + current
            }
        }
        return inserted
    }

    override suspend fun clearAllStats() {
        matchesFlow.value = emptyList()
    }
}
