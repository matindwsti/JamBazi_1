package com.example.ui.passandplay

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.domain.repository.AppPreferencesRepository
import com.example.session.CompletedMatchRecordExtractor
import java.security.SecureRandom
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * ViewModel owning [PassAndPlaySessionController] so single-device Pass-and-Play
 * matches survive configuration changes (rotation, theme changes, font scaling).
 *
 * Security invariant: [SavedStateHandle] stores ONLY non-sensitive recovery flags
 * ([KEY_HAD_ACTIVE_MATCH], [KEY_LAST_GAME_ID]). Secret roles, private cards, and
 * ephemeral HPKE keys are strictly kept in memory and wiped in [onCleared].
 */
class PassAndPlayViewModel(
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val appPreferencesRepository: AppPreferencesRepository? = null,
    private val clockEpochMs: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    val controller: PassAndPlaySessionController = PassAndPlaySessionController()
    val uiState: StateFlow<PassAndPlayUiState?> = controller.uiState

    private val _processDeathNoticeGameId = MutableStateFlow<String?>(null)
    val processDeathNoticeGameId: StateFlow<String?> = _processDeathNoticeGameId.asStateFlow()

    private var activeMatchRunId: String? = null
    private var lastRecordedMatchId: String? = null

    init {
        val hadActiveMatch = savedStateHandle.get<Boolean>(KEY_HAD_ACTIVE_MATCH) == true
        if (hadActiveMatch && controller.uiState.value == null) {
            _processDeathNoticeGameId.value = savedStateHandle.get<String>(KEY_LAST_GAME_ID).orEmpty()
            clearRecoveryFlags()
        }
        if (appPreferencesRepository != null) {
            viewModelScope.launch {
                controller.uiState.collectLatest { state ->
                    if (state != null && state.isMatchFinished) {
                        recordFinishedPassAndPlayMatchIfNeeded(state)
                    }
                }
            }
        }
    }

    fun startMatch(
        gameId: String,
        playerNames: List<String>,
        seed: Long = SecureRandom().nextLong()
    ) {
        _processDeathNoticeGameId.value = null
        activeMatchRunId = UUID.randomUUID().toString()
        controller.startMatch(
            gameId = gameId,
            playerNames = playerNames,
            seed = seed
        )
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
        savedStateHandle[KEY_LAST_GAME_ID] = gameId
    }

    fun rematch() {
        activeMatchRunId = UUID.randomUUID().toString()
        controller.rematch()
        val activeGameId = controller.uiState.value?.gameId
        if (activeGameId != null) {
            _processDeathNoticeGameId.value = null
            savedStateHandle[KEY_HAD_ACTIVE_MATCH] = true
            savedStateHandle[KEY_LAST_GAME_ID] = activeGameId
        }
    }

    fun exitSession() {
        activeMatchRunId = null
        controller.exitSession()
        clearRecoveryFlags()
    }

    fun dismissProcessDeathNotice() {
        _processDeathNoticeGameId.value = null
        clearRecoveryFlags()
    }

    override fun onCleared() {
        activeMatchRunId = null
        controller.clearSession()
        super.onCleared()
    }

    private suspend fun recordFinishedPassAndPlayMatchIfNeeded(state: PassAndPlayUiState) {
        val repo = appPreferencesRepository ?: return
        val runId = activeMatchRunId ?: return
        val matchId = "pnp:${state.gameId}:$runId"
        if (matchId == lastRecordedMatchId) return
        val record = CompletedMatchRecordExtractor.extractPassAndPlayMatchRecord(
            matchId = matchId,
            gameId = state.gameId,
            snapshot = state.snapshot,
            playerNames = state.playerNames,
            orderedPlayerIds = state.playerIds,
            completedAtEpochMs = clockEpochMs()
        ) ?: return
        lastRecordedMatchId = matchId
        runCatching { repo.recordPlayerMatch(record) }
    }

    private fun clearRecoveryFlags() {
        savedStateHandle[KEY_HAD_ACTIVE_MATCH] = false
        savedStateHandle.remove<String>(KEY_LAST_GAME_ID)
    }

    companion object {
        const val KEY_HAD_ACTIVE_MATCH = "pnp_had_active_match"
        const val KEY_LAST_GAME_ID = "pnp_last_game_id"

        val Factory: ViewModelProvider.Factory = factory()

        fun factory(
            appPreferencesRepository: AppPreferencesRepository? = null,
            clockEpochMs: () -> Long = { System.currentTimeMillis() }
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PassAndPlayViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    appPreferencesRepository = appPreferencesRepository,
                    clockEpochMs = clockEpochMs
                )
            }
        }
    }
}
