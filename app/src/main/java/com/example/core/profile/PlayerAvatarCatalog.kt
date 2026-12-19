package com.example.core.profile

import kotlin.math.abs

/**
 * پیش‌تنظیم آواتار برداری سبک بازیکن (بدون فایل تصویری سنگین).
 */
data class PlayerAvatarPreset(
    val id: String,
    val titleFa: String,
    val accentColorHex: Long
)

/**
 * پیش‌تنظیم قاب رنگی دور آواتار بازیکن.
 */
data class PlayerFramePreset(
    val id: String,
    val titleFa: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long
)

/**
 * مشخصه یکپارچه آواتار و قاب بازیکن که درون `LocalPlayerProfile.avatarToken`
 * و متادیتای اختیاری پیوستن/احوال‌پرسی به شکل `avatarId|frameId` نگهداری می‌شود.
 */
data class PlayerAvatarSpec(
    val avatarId: String = PlayerAvatarCatalog.DEFAULT_AVATAR_ID,
    val frameId: String = PlayerAvatarCatalog.DEFAULT_FRAME_ID
) {
    fun toAvatarToken(): String = "$avatarId|$frameId"

    companion object {
        fun fromAvatarToken(raw: String?, fallbackSeed: String = ""): PlayerAvatarSpec {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.contains('|')) {
                val parts = trimmed.split('|', limit = 2)
                val av = PlayerAvatarCatalog.findAvatarOrNull(parts[0])?.id
                val fr = PlayerAvatarCatalog.findFrameOrNull(parts.getOrNull(1))?.id
                if (av != null && fr != null) {
                    return PlayerAvatarSpec(av, fr)
                }
            }
            if (trimmed.isNotEmpty()) {
                PlayerAvatarCatalog.findAvatarOrNull(trimmed)?.let { av ->
                    return PlayerAvatarSpec(av.id, PlayerAvatarCatalog.DEFAULT_FRAME_ID)
                }
            }
            if (fallbackSeed.isNotEmpty()) {
                val hash = abs(fallbackSeed.hashCode())
                val av = PlayerAvatarCatalog.avatars[hash % PlayerAvatarCatalog.avatars.size]
                return PlayerAvatarSpec(av.id, PlayerAvatarCatalog.DEFAULT_FRAME_ID)
            }
            return PlayerAvatarSpec()
        }
    }
}

object PlayerAvatarCatalog {
    const val DEFAULT_AVATAR_ID: String = "star"
    const val DEFAULT_FRAME_ID: String = "turquoise"

    val avatars: List<PlayerAvatarPreset> = listOf(
        PlayerAvatarPreset(id = "star", titleFa = "ستاره", accentColorHex = 0xFF284B8C),
        PlayerAvatarPreset(id = "fox", titleFa = "روباه", accentColorHex = 0xFFE65100),
        PlayerAvatarPreset(id = "owl", titleFa = "جغد", accentColorHex = 0xFF6A1B9A),
        PlayerAvatarPreset(id = "rocket", titleFa = "موشک", accentColorHex = 0xFF00838F),
        PlayerAvatarPreset(id = "crown", titleFa = "تاج", accentColorHex = 0xFFC68A12),
        PlayerAvatarPreset(id = "gamepad", titleFa = "گیمر", accentColorHex = 0xFF2E7D32),
        PlayerAvatarPreset(id = "palette", titleFa = "هنرمند", accentColorHex = 0xFFC2185B),
        PlayerAvatarPreset(id = "bolt", titleFa = "رعد", accentColorHex = 0xFFEF6C00),
        PlayerAvatarPreset(id = "music", titleFa = "موزیک", accentColorHex = 0xFF3949AB),
        PlayerAvatarPreset(id = "smile", titleFa = "لبخند", accentColorHex = 0xFF00796B)
    )

    val frames: List<PlayerFramePreset> = listOf(
        PlayerFramePreset(
            id = "classic",
            titleFa = "ساده",
            primaryColorHex = 0xFF90A4AE,
            secondaryColorHex = 0xFFCFD8DC
        ),
        PlayerFramePreset(
            id = "turquoise",
            titleFa = "فیروزه‌ای",
            primaryColorHex = 0xFF0F8B8D,
            secondaryColorHex = 0xFF64D8CB
        ),
        PlayerFramePreset(
            id = "gold",
            titleFa = "طلایی",
            primaryColorHex = 0xFFD99B26,
            secondaryColorHex = 0xFFFFE082
        ),
        PlayerFramePreset(
            id = "emerald",
            titleFa = "زمردی",
            primaryColorHex = 0xFF1F9D55,
            secondaryColorHex = 0xFF81E6B2
        ),
        PlayerFramePreset(
            id = "coral",
            titleFa = "مرجانی",
            primaryColorHex = 0xFFD94F3D,
            secondaryColorHex = 0xFFFFAB91
        ),
        PlayerFramePreset(
            id = "royal",
            titleFa = "سلطنتی",
            primaryColorHex = 0xFF5E35B1,
            secondaryColorHex = 0xFFB39DDB
        )
    )

    fun findAvatarOrNull(id: String?): PlayerAvatarPreset? =
        avatars.firstOrNull { it.id == id?.trim() }

    fun findFrameOrNull(id: String?): PlayerFramePreset? =
        frames.firstOrNull { it.id == id?.trim() }

    fun avatarFor(id: String): PlayerAvatarPreset =
        findAvatarOrNull(id) ?: avatars.first()

    fun frameFor(id: String): PlayerFramePreset =
        findFrameOrNull(id) ?: frames.first()
}
