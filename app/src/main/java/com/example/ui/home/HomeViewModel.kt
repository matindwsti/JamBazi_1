package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.gameapi.GameMetadata
import com.example.core.gameapi.GameRegistry
import com.example.data.repository.InMemoryAppPreferencesRepository
import com.example.data.repository.InMemoryPartyStatsRepository
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.TableThemeOverride
import com.example.domain.repository.AppPreferencesRepository
import com.example.domain.repository.PartyStatsRepository
import com.example.ui.navigation.AppDestination
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel صفحه اصلی و ناوبری پوسته پایه.
 * فهرست بازی‌ها را به‌صورت پویا از [GameRegistry] می‌خواند و حالت پوسته را
 * از طریق [AppPreferencesRepository] (مبتنی بر DataStore در اجرا) به‌صورت پایدار نگهداری می‌کند.
 */
class HomeViewModel(
    private val gameRegistry: GameRegistry = DefaultGameRegistry.create(),
    private val appPreferencesRepository: AppPreferencesRepository = InMemoryAppPreferencesRepository(),
    private val partyStatsRepository: PartyStatsRepository = InMemoryPartyStatsRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(catalogGames = gameRegistry.catalogGames())
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            appPreferencesRepository.preferences.collectLatest { prefs ->
                _uiState.update {
                    it.copy(
                        themeMode = prefs.themeMode,
                        soundEffectsEnabled = prefs.soundEffectsEnabled,
                        hapticsEnabled = prefs.hapticsEnabled,
                        tabletopAnimationsEnabled = prefs.tabletopAnimationsEnabled,
                        animationSpeed = prefs.animationSpeed,
                        cardBackStyle = prefs.cardBackStyle,
                        chaharBargTableStyle = prefs.chaharBargTableStyle,
                        botDifficulty = prefs.botDifficulty,
                        tableThemeOverride = prefs.tableThemeOverride,
                        cardBackTheme = prefs.cardBackTheme,
                        largeCardMode = prefs.largeCardMode
                    )
                }
            }
        }
        viewModelScope.launch {
            partyStatsRepository.observeMatchHistory().collectLatest { matches ->
                _uiState.update { it.copy(partyMatches = matches) }
            }
        }
    }

    fun onCreateRoomClicked() {
        _uiState.update {
            it.copy(destination = AppDestination.CreateRoom())
        }
    }

    fun onCreateRoomForGame(gameId: String) {
        _uiState.update {
            it.copy(destination = AppDestination.CreateRoom(preselectedGameId = gameId))
        }
    }

    fun onJoinRoomClicked() {
        _uiState.update {
            it.copy(destination = AppDestination.JoinRoom)
        }
    }

    fun onOpenLiveSession() {
        _uiState.update {
            it.copy(destination = AppDestination.LiveSession)
        }
    }

    fun onOpenSettings() {
        _uiState.update { it.copy(destination = AppDestination.Settings) }
    }

    fun onOpenPartyStats() {
        _uiState.update { it.copy(destination = AppDestination.PartyStats) }
    }

    fun onClearPartyStats() {
        viewModelScope.launch {
            partyStatsRepository.clearAllStats()
        }
    }

    fun onOpenGameDetail(gameId: String) {
        if (gameRegistry.findById(gameId) != null) {
            _uiState.update { it.copy(destination = AppDestination.GameDetail(gameId)) }
        }
    }

    fun onNavigateHome() {
        _uiState.update { it.copy(destination = AppDestination.Home) }
    }

    fun onThemeModeSelected(mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            appPreferencesRepository.setThemeMode(mode)
        }
    }

    fun onSoundEffectsToggled(enabled: Boolean) {
        _uiState.update { it.copy(soundEffectsEnabled = enabled) }
        viewModelScope.launch {
            appPreferencesRepository.setSoundEffectsEnabled(enabled)
        }
    }

    fun onHapticsToggled(enabled: Boolean) {
        _uiState.update { it.copy(hapticsEnabled = enabled) }
        viewModelScope.launch {
            appPreferencesRepository.setHapticsEnabled(enabled)
        }
    }

    fun onTabletopAnimationsToggled(enabled: Boolean) {
        _uiState.update { it.copy(tabletopAnimationsEnabled = enabled) }
        viewModelScope.launch {
            appPreferencesRepository.setTabletopAnimationsEnabled(enabled)
        }
    }

    fun onAnimationSpeedSelected(speed: GameAnimationSpeed) {
        _uiState.update { it.copy(animationSpeed = speed) }
        viewModelScope.launch {
            appPreferencesRepository.setAnimationSpeed(speed)
        }
    }

    fun onCardBackStyleSelected(style: CardBackStyle) {
        _uiState.update { it.copy(cardBackStyle = style) }
        viewModelScope.launch {
            appPreferencesRepository.setCardBackStyle(style)
        }
    }

    fun onChaharBargTableStyleSelected(style: ChaharBargTableStyle) {
        _uiState.update { it.copy(chaharBargTableStyle = style) }
        viewModelScope.launch {
            appPreferencesRepository.setChaharBargTableStyle(style)
        }
    }

    fun onBotDifficultySelected(difficulty: BotDifficulty) {
        _uiState.update { it.copy(botDifficulty = difficulty) }
        viewModelScope.launch {
            appPreferencesRepository.setBotDifficulty(difficulty)
        }
    }

    fun onTableThemeOverrideSelected(override: TableThemeOverride) {
        _uiState.update { it.copy(tableThemeOverride = override) }
        viewModelScope.launch {
            appPreferencesRepository.setTableThemeOverride(override)
        }
    }

    fun onCardBackThemeSelected(theme: GlobalCardBackTheme) {
        _uiState.update { it.copy(cardBackTheme = theme) }
        viewModelScope.launch {
            appPreferencesRepository.setCardBackTheme(theme)
        }
    }

    fun onLargeCardModeToggled(enabled: Boolean) {
        _uiState.update { it.copy(largeCardMode = enabled) }
        viewModelScope.launch {
            appPreferencesRepository.setLargeCardMode(enabled)
        }
    }

    fun findGameMetadata(gameId: String): GameMetadata? {
        return gameRegistry.findById(gameId)?.metadata
    }

    companion object {
        fun factory(
            gameRegistry: GameRegistry,
            appPreferencesRepository: AppPreferencesRepository = InMemoryAppPreferencesRepository(),
            partyStatsRepository: PartyStatsRepository = InMemoryPartyStatsRepository()
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(
                        gameRegistry = gameRegistry,
                        appPreferencesRepository = appPreferencesRepository,
                        partyStatsRepository = partyStatsRepository
                    ) as T
                }
            }
        }
    }
}
