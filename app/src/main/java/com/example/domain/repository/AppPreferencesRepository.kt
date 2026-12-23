package com.example.domain.repository

import com.example.domain.model.AppPreferences
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.PlayerMatchRecord
import com.example.domain.model.SavedPartyRoster
import com.example.domain.model.TableThemeOverride
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow

interface AppPreferencesRepository {
    val preferences: Flow<AppPreferences>
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setSoundEffectsEnabled(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setTabletopAnimationsEnabled(enabled: Boolean) {}
    suspend fun setAnimationSpeed(speed: GameAnimationSpeed) {}
    suspend fun setCardBackStyle(style: CardBackStyle) {}
    suspend fun setChaharBargTableStyle(style: ChaharBargTableStyle) {}
    suspend fun setBotDifficulty(difficulty: BotDifficulty) {}
    suspend fun setTableThemeOverride(override: TableThemeOverride) {}
    suspend fun setCardBackTheme(theme: GlobalCardBackTheme) {}
    suspend fun setLargeCardMode(enabled: Boolean) {}
    suspend fun recordPlayerMatch(record: PlayerMatchRecord): Boolean = false
    suspend fun clearPlayerStatsArchive() {}
    suspend fun setLocalPlayerIdentity(displayNameFa: String, avatarToken: String) {}
    suspend fun savePartyRoster(roster: SavedPartyRoster) {}
    suspend fun deletePartyRoster(rosterId: String) {}
}
