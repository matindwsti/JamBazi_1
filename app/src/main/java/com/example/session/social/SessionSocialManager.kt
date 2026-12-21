package com.example.session.social

import com.example.governance.PlayerId
import com.example.session.FloatingRoomReaction
import com.example.session.FloatingTabletopEmote
import com.example.session.RoomChatMessage
import com.example.session.RoomSocialLimits
import com.example.session.TabletopEmoteDefinition
import com.example.session.TabletopEmotes

/**
 * Actor-confined manager for transient room social state (chat history, floating reactions,
 * and floating tabletop emotes).
 *
 * This class introduces no threads, dispatchers, or coroutine scopes. All mutations must be
 * invoked on the owning actor thread of `LiveSessionRuntimeController`. Read getters return
 * defensive immutable snapshots so `SessionSnapshotBuilder` stays pure and side-effect-free.
 */
internal class SessionSocialManager(
    private val maxChatHistory: Int = RoomSocialLimits.MAX_CHAT_HISTORY,
    private val maxFloatingReactions: Int = RoomSocialLimits.MAX_FLOATING_REACTIONS,
    private val reactionTtlMs: Long = RoomSocialLimits.REACTION_TTL_MS,
    private val maxActiveEmotes: Int = TabletopEmotes.MAX_ACTIVE_EMOTES,
    private val emoteTtlMs: Long = TabletopEmotes.EMOTE_TTL_MS
) {
    init {
        require(maxChatHistory > 0) { "maxChatHistory must be positive" }
        require(maxFloatingReactions > 0) { "maxFloatingReactions must be positive" }
        require(reactionTtlMs > 0L) { "reactionTtlMs must be positive" }
        require(maxActiveEmotes > 0) { "maxActiveEmotes must be positive" }
        require(emoteTtlMs > 0L) { "emoteTtlMs must be positive" }
    }

    private val socialChatHistory = ArrayDeque<RoomChatMessage>()
    private val activeSocialReactions = ArrayDeque<FloatingRoomReaction>()
    private val activeTabletopEmotes = ArrayDeque<FloatingTabletopEmote>()

    fun chatMessages(): List<RoomChatMessage> = socialChatHistory.toList()

    fun activeReactions(): List<FloatingRoomReaction> = activeSocialReactions.toList()

    fun activeEmotes(): List<FloatingTabletopEmote> = activeTabletopEmotes.toList()

    fun recordChatMessage(
        id: String,
        senderPlayerId: PlayerId,
        displayName: String,
        avatarToken: String,
        text: String,
        nowMs: Long,
        isLocal: Boolean
    ) {
        pruneExpired(nowMs)
        while (socialChatHistory.size >= maxChatHistory) {
            socialChatHistory.removeFirst()
        }
        socialChatHistory.addLast(
            RoomChatMessage(
                id = id,
                senderPlayerId = senderPlayerId,
                senderDisplayName = displayName,
                senderAvatarToken = avatarToken,
                text = text,
                sentAtMonotonicMs = nowMs,
                isLocal = isLocal
            )
        )
    }

    fun recordFloatingReaction(
        id: String,
        senderPlayerId: PlayerId,
        displayName: String,
        emoji: String,
        nowMs: Long
    ) {
        pruneExpired(nowMs)
        while (activeSocialReactions.size >= maxFloatingReactions) {
            activeSocialReactions.removeFirst()
        }
        activeSocialReactions.addLast(
            FloatingRoomReaction(
                id = id,
                senderPlayerId = senderPlayerId,
                senderDisplayName = displayName,
                emoji = emoji,
                receivedAtMonotonicMs = nowMs
            )
        )
    }

    fun recordTabletopEmote(
        id: String,
        senderPlayerId: PlayerId,
        displayName: String,
        def: TabletopEmoteDefinition,
        nowMs: Long
    ) {
        pruneExpired(nowMs)
        activeTabletopEmotes.removeAll { it.senderPlayerId == senderPlayerId }
        while (activeTabletopEmotes.size >= maxActiveEmotes) {
            activeTabletopEmotes.removeFirst()
        }
        activeTabletopEmotes.addLast(
            FloatingTabletopEmote(
                id = id,
                senderPlayerId = senderPlayerId,
                senderDisplayName = displayName,
                emoteId = def.id,
                emoji = def.emoji,
                phraseFa = def.phraseFa,
                receivedAtMonotonicMs = nowMs
            )
        )
    }

    fun pruneExpired(nowMs: Long) {
        while (activeSocialReactions.isNotEmpty() &&
            nowMs - activeSocialReactions.first().receivedAtMonotonicMs >= reactionTtlMs
        ) {
            activeSocialReactions.removeFirst()
        }
        while (activeTabletopEmotes.isNotEmpty() &&
            nowMs - activeTabletopEmotes.first().receivedAtMonotonicMs >= emoteTtlMs
        ) {
            activeTabletopEmotes.removeFirst()
        }
    }

    fun clearEmotes() {
        activeTabletopEmotes.clear()
    }

    fun clear() {
        socialChatHistory.clear()
        activeSocialReactions.clear()
        activeTabletopEmotes.clear()
    }
}
