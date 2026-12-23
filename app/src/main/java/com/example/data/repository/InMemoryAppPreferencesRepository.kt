package com.example.data.repository

import com.example.domain.model.AppPreferences
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardBackStyle
import com.example.domain.model.ChaharBargTableStyle
import com.example.domain.model.GameAnimationSpeed
import com.example.domain.model.GlobalCardBackTheme
import com.example.domain.model.PlayerMatchRecord
import com.example.domain.model.PlayerStatsArchiveJsonCodec
import com.example.domain.model.SavedPartyRoster
import com.example.domain.model.SavedPartyRostersJsonCodec
import com.example.domain.model.TableThemeOverride
import com.example.domain.repository.AppPreferencesRepository
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * پیاده‌سازی سبک در حافظه برای پیش‌نمایش‌ها و آزمون‌هایی که بدون دیسک اجرا می‌شوند.
 */
class InMemoryAppPreferencesRepository(
    initial: AppPreferences = AppPreferences()
) : AppPreferencesRepository {

    private val state = MutableStateFlow(initial)
    override val preferences: Flow<AppPreferences> = state.asStateFlow()

    override suspend fun setThemeMode(mode: AppThemeMode) {
        state.update { it.copy(themeMode = mode) }
    }

    override suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        state.update { it.copy(soundEffectsEnabled = enabled) }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        state.update { it.copy(hapticsEnabled = enabled) }
    }

    override suspend fun setTabletopAnimationsEnabled(enabled: Boolean) {
        state.update { it.copy(tabletopAnimationsEnabled = enabled) }
    }

    override suspend fun setAnimationSpeed(speed: GameAnimationSpeed) {
        state.update { it.copy(animationSpeed = speed) }
    }

    override suspend fun setCardBackStyle(style: CardBackStyle) {
        state.update { it.copy(cardBackStyle = style) }
    }

    override suspend fun setChaharBargTableStyle(style: ChaharBargTableStyle) {
        state.update { it.copy(chaharBargTableStyle = style) }
    }

    override suspend fun setBotDifficulty(difficulty: BotDifficulty) {
        state.update { it.copy(botDifficulty = difficulty) }
    }

    override suspend fun setTableThemeOverride(override: TableThemeOverride) {
        state.update { it.copy(tableThemeOverride = override) }
    }

    override suspend fun setCardBackTheme(theme: GlobalCardBackTheme) {
        state.update { it.copy(cardBackTheme = theme) }
    }

    override suspend fun setLargeCardMode(enabled: Boolean) {
        state.update { it.copy(largeCardMode = enabled) }
    }

    override suspend fun recordPlayerMatch(record: PlayerMatchRecord): Boolean {
        var inserted = false
        state.update { current ->
            val currentArchive = PlayerStatsArchiveJsonCodec.decode(current.playerStatsArchiveJson)
            val (updatedArchive, didInsert) = currentArchive.record(record)
            if (didInsert) {
                inserted = true
                current.copy(
                    playerStatsArchiveJson = PlayerStatsArchiveJsonCodec.encode(updatedArchive)
                )
            } else {
                current
            }
        }
        return inserted
    }

    override suspend fun clearPlayerStatsArchive() {
        state.update { it.copy(playerStatsArchiveJson = "") }
    }

    override suspend fun setLocalPlayerIdentity(displayNameFa: String, avatarToken: String) {
        state.update {
            it.copy(
                playerDisplayName = displayNameFa.trim().take(28),
                playerAvatarToken = avatarToken.trim()
            )
        }
    }

    override suspend fun savePartyRoster(roster: SavedPartyRoster) {
        state.update { current ->
            val existing = SavedPartyRostersJsonCodec.decode(current.savedPartyRostersJson)
            val updated = SavedPartyRostersJsonCodec.upsert(existing, roster)
            current.copy(savedPartyRostersJson = SavedPartyRostersJsonCodec.encode(updated))
        }
    }

    override suspend fun deletePartyRoster(rosterId: String) {
        state.update { current ->
            val existing = SavedPartyRostersJsonCodec.decode(current.savedPartyRostersJson)
            val updated = SavedPartyRostersJsonCodec.delete(existing, rosterId)
            current.copy(savedPartyRostersJson = SavedPartyRostersJsonCodec.encode(updated))
        }
    }
}
