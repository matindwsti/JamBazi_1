package com.example.ui.home

import com.example.core.gameapi.GameMetadata
import com.example.ui.navigation.AppDestination
import com.example.ui.theme.AppThemeMode

/**
 * وضعیت یکپارچه صفحه اصلی برنامه.
 */
data class HomeUiState(
    val catalogGames: List<GameMetadata> = emptyList(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val destination: AppDestination = AppDestination.Home
)
