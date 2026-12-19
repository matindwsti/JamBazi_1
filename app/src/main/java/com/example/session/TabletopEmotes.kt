package com.example.session

import com.example.core.identity.PlayerId

data class TabletopEmoteDefinition(
    val id: String,
    val emoji: String,
    val phraseFa: String
) {
    val badgeTextFa: String
        get() = "$emoji $phraseFa"
}

data class FloatingTabletopEmote(
    val id: String,
    val senderPlayerId: PlayerId,
    val senderDisplayName: String,
    val emoteId: String,
    val emoji: String,
    val phraseFa: String,
    val receivedAtMonotonicMs: Long
) {
    val bubbleTextFa: String
        get() = "$emoji $phraseFa"
}

object TabletopEmotes {
    const val WIRE_PREFIX: String = "[EMOTE]:"
    const val EMOTE_TTL_MS: Long = 2_400L
    const val OUTBOUND_COOLDOWN_MS: Long = 1_500L
    const val INBOUND_PEER_COOLDOWN_MS: Long = 1_200L
    const val BOT_EMOTE_COOLDOWN_MS: Long = 5_500L
    const val MAX_ACTIVE_EMOTES: Int = 6

    val ALL: List<TabletopEmoteDefinition> = listOf(
        TabletopEmoteDefinition(id = "fire", emoji = "🔥", phraseFa = "عجب حرکتی!"),
        TabletopEmoteDefinition(id = "cool", emoji = "😎", phraseFa = "بفرما!"),
        TabletopEmoteDefinition(id = "wow", emoji = "😱", phraseFa = "ای وای!"),
        TabletopEmoteDefinition(id = "clap", emoji = "👏", phraseFa = "آفرین!"),
        TabletopEmoteDefinition(id = "luck", emoji = "😂", phraseFa = "شانس آوردی!"),
        TabletopEmoteDefinition(id = "hurry", emoji = "⏳", phraseFa = "زود باش!"),
        TabletopEmoteDefinition(id = "thanks", emoji = "🤝", phraseFa = "دستت درد نکنه!")
    )

    private val byId: Map<String, TabletopEmoteDefinition> = ALL.associateBy { it.id }

    fun findById(emoteId: String?): TabletopEmoteDefinition? {
        val normalized = emoteId?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        return byId[normalized]
    }

    fun encodeWirePayload(emoteId: String): String? {
        val def = findById(emoteId) ?: return null
        return "$WIRE_PREFIX${def.id}"
    }

    fun isEmotePayload(payloadText: String?): Boolean {
        val trimmed = payloadText?.trimStart() ?: return false
        return trimmed.startsWith(WIRE_PREFIX)
    }

    fun parseWirePayload(payloadText: String?): TabletopEmoteDefinition? {
        val trimmed = payloadText?.trim() ?: return null
        if (!trimmed.startsWith(WIRE_PREFIX)) return null
        val idPart = trimmed.removePrefix(WIRE_PREFIX).trim()
        if (idPart.isEmpty()) return null
        return findById(idPart)
    }
}
