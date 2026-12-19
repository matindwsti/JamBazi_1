package com.example.game.bot

import com.example.governance.PlayerId
import com.example.raft.model.RaftNodeId

/**
 * پروفایل قطعی یک بازیکن ربات (هوش مصنوعی) آفلاین در نشست‌های جمع‌بازی.
 */
data class BotPlayerProfile(
    val playerId: PlayerId,
    val nodeId: RaftNodeId,
    val displayNameFa: String,
    val avatarToken: String
)

/**
 * فهرست پایدار ربات‌های هوشمند برای بازی تک‌نفره و پرکردن صندلی‌های خالی در لابی.
 * شناسه‌های ربات همیشه با پیشوند `bot-ai-` آغاز می‌شوند تا در همه دستگاه‌ها بدون تغییر پروتکل شبکه قابل تشخیص باشند.
 */
object BotPlayerCatalog {
    const val BOT_PLAYER_PREFIX: String = "bot-ai-"

    val catalog: List<BotPlayerProfile> = listOf(
        BotPlayerProfile(
            playerId = PlayerId("bot-ai-majid"),
            nodeId = RaftNodeId("bot-ai-majid"),
            displayNameFa = "مجید (ربات)",
            avatarToken = "owl|gold"
        ),
        BotPlayerProfile(
            playerId = PlayerId("bot-ai-mina"),
            nodeId = RaftNodeId("bot-ai-mina"),
            displayNameFa = "مینا (ربات)",
            avatarToken = "star|turquoise"
        ),
        BotPlayerProfile(
            playerId = PlayerId("bot-ai-amirali"),
            nodeId = RaftNodeId("bot-ai-amirali"),
            displayNameFa = "امیرعلی (ربات)",
            avatarToken = "crown|emerald"
        ),
        BotPlayerProfile(
            playerId = PlayerId("bot-ai-sara"),
            nodeId = RaftNodeId("bot-ai-sara"),
            displayNameFa = "سارا (ربات)",
            avatarToken = "palette|emerald"
        ),
        BotPlayerProfile(
            playerId = PlayerId("bot-ai-kian"),
            nodeId = RaftNodeId("bot-ai-kian"),
            displayNameFa = "کیان (ربات)",
            avatarToken = "bolt|turquoise"
        ),
        BotPlayerProfile(
            playerId = PlayerId("bot-ai-niloofar"),
            nodeId = RaftNodeId("bot-ai-niloofar"),
            displayNameFa = "نیلوفر (ربات)",
            avatarToken = "music|gold"
        ),
        BotPlayerProfile(
            playerId = PlayerId("bot-ai-parsa"),
            nodeId = RaftNodeId("bot-ai-parsa"),
            displayNameFa = "پارسا (ربات)",
            avatarToken = "fox|classic"
        )
    )

    fun isBotPlayerId(playerId: PlayerId): Boolean =
        playerId.value.startsWith(BOT_PLAYER_PREFIX)

    fun findProfile(playerId: PlayerId): BotPlayerProfile? =
        catalog.firstOrNull { it.playerId == playerId }

    fun avatarTokenFor(playerId: PlayerId): String? =
        findProfile(playerId)?.avatarToken ?: if (isBotPlayerId(playerId)) "rocket|royal" else null

    fun nextAvailableBot(existingPlayerIds: Collection<PlayerId>): BotPlayerProfile? =
        catalog.firstOrNull { it.playerId !in existingPlayerIds }
}
