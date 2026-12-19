package com.example.domain.model

/**
 * رکورد امتیاز و جایگاه یک بازیکن در یک مسابقه پایان‌یافته.
 */
data class PartyMatchPlayerRecord(
    val playerId: String,
    val displayNameFa: String,
    val avatarToken: String,
    val totalScore: Int,
    val rank: Int,
    val isWinner: Boolean
)

/**
 * رکورد پایدار محلی یک مسابقه تکمیل‌شده برای «جام دورهمی و آمار».
 */
data class PartyMatchRecord(
    val id: Long = 0L,
    val matchKey: String,
    val roomId: String,
    val gameId: String,
    val gameTitleFa: String,
    val finishedAtEpochMs: Long,
    val players: List<PartyMatchPlayerRecord>
)

/**
 * ردیف جدول رتبه‌بندی برترین‌های دورهمی.
 */
data class PartyLeaderboardEntry(
    val playerId: String,
    val displayNameFa: String,
    val avatarToken: String,
    val wins: Int,
    val matchesPlayed: Int,
    val totalScore: Int
)

/**
 * خلاصه بردها و تعداد بازی‌های انجام‌شده به تفکیک هر بازی.
 */
data class PerGameWinSummary(
    val gameId: String,
    val gameTitleFa: String,
    val matchesPlayed: Int,
    val topWinnerNameFa: String,
    val topWinnerWins: Int
)
