package com.example.ui.tournament

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import com.example.domain.model.PASS_AND_PLAY_GAME_SPECS
import com.example.domain.model.TournamentGameCategory
import com.example.ui.home.PASS_AND_PLAY_GAME_OPTIONS
import com.example.ui.theme.CardSelectionEmerald
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * زمینه اجرای یک مرحله از «جام دورهمی» در حالت Pass-and-Play.
 */
data class ActiveTournamentLegContext(
    val tournamentId: String,
    val legIndex: Int,
    val gameId: String
)

/**
 * نتیجه استخراج‌شده پس از بازگشت از یک مرحله پایان‌یافته Pass-and-Play به هاب جام.
 */
data class PendingTournamentLegReturn(
    val tournamentId: String,
    val legIndex: Int,
    val gameId: String,
    val extractedWinnerIds: List<String>,
    val summaryNoteFa: String
)

/**
 * پالت اختصاصی ابسیدین + طلایی گرم + زمردی برای بخش‌های شاخص «جام دورهمی».
 */
internal object TournamentPalette {
    val ObsidianDeep = Color(0xFF0B101B)
    val ObsidianElevated = Color(0xFF141C2E)
    val ObsidianBorder = Color(0xFF283552)
    val GoldAccent = SaffronGoldLight
    val GoldRich = SaffronGold
    val EmeraldAccent = CardSelectionEmerald
    val EmeraldSoft = Color(0xFF12382D)
    val SilverAccent = Color(0xFFD0D7E2)
    val BronzeAccent = Color(0xFFD4925A)
    val OnObsidianPrimary = Color(0xFFF6F7FB)
    val OnObsidianSecondary = Color(0xFFB5C0D6)
}

internal fun tournamentGameTitleFa(gameId: String): String =
    PASS_AND_PLAY_GAME_SPECS.firstOrNull { it.gameId == gameId }?.titleFa
        ?: PASS_AND_PLAY_GAME_OPTIONS.firstOrNull { it.gameId == gameId }?.titleFa
        ?: gameId

internal fun tournamentGameIcon(gameId: String): ImageVector =
    PASS_AND_PLAY_GAME_OPTIONS.firstOrNull { it.gameId == gameId }?.icon
        ?: Icons.Filled.EmojiEvents

internal fun tournamentGameCategoryLabelFa(gameId: String): String {
    val category = PASS_AND_PLAY_GAME_SPECS.firstOrNull { it.gameId == gameId }?.category
        ?: return "بازی دورهمی"
    return when (category) {
        TournamentGameCategory.BOARD_STRATEGY -> "فکری و صفحه‌ای"
        TournamentGameCategory.CARD -> "کارتی"
        TournamentGameCategory.SOCIAL_DEDUCTION -> "استنتاج و نقش"
        TournamentGameCategory.WORD_TEAM -> "کلمه و تیمی"
        TournamentGameCategory.PARTY_ACTION -> "هیجانی دورهمی"
    }
}

/**
 * تشخیص بازی‌های تیمی یا چندبرنده‌ای برای تنظیم راهنمای دیالوگ ثبت نتیجه.
 * محاسبه نهایی امتیاز همچنان منحصراً توسط `PartyTournamentEngine.recordLegResult` انجام می‌شود.
 */
internal fun isTeamScoringLeg(gameId: String, totalPlayers: Int): Boolean =
    gameId == "codenames" ||
        gameId == "mafia" ||
        gameId == "spy" ||
        (gameId == "chahar_barg" && totalPlayers == 4)

internal fun formatTournamentShortDateFa(epochMs: Long): String {
    if (epochMs <= 0L) return "—"
    return runCatching {
        val formatter = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("fa-IR"))
        formatter.format(Date(epochMs))
    }.getOrElse { "—" }
}
