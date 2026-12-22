package com.example.session.games.lifecycle

import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.game.mensch.MenschBinaryCodec
import com.example.game.mensch.MenschBotAi
import com.example.game.mensch.MenschCommand
import com.example.game.mensch.MenschMatchState
import com.example.game.mensch.MenschPhase
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator

internal object MenschBotPacing {
    fun delayBeforeRollMs(speed: GameAnimationSpeed): Long =
        (750f * speed.durationMultiplier).toLong().coerceAtLeast(180L)

    fun delayBeforeMoveMs(speed: GameAnimationSpeed): Long =
        (850f * speed.durationMultiplier).toLong().coerceAtLeast(210L)
}

/**
 * Actor-confined lifecycle driver for Mensch bot dice rolls, pawn moves, and bot emote triggers.
 *
 * Introduces no threads, dispatchers, or coroutine scopes. Must be invoked strictly
 * from the owning actor thread of `LiveSessionRuntimeController`.
 */
internal class MenschLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchKey: String? = null
    private var lastObservedEventSeq: Long = -1L

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        completedMatchCount: Int,
        state: MenschMatchState?,
        isLeaderWithCommittedNoOp: Boolean,
        nowMs: Long,
        isActionPendingOrApplied: (ActionId) -> Boolean,
        enqueueCommand: (ActionId, VersionedPayloadEnvelope) -> Unit,
        onBotEmoteEvent: (
            eventKey: String,
            botPlayerId: PlayerId,
            candidateEmoteIds: List<String>,
            nowMs: Long
        ) -> Unit
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH || state.phase == MenschPhase.MATCH_OVER) {
            return
        }
        if (!isLeaderWithCommittedNoOp) {
            return
        }

        val matchKey = "${roomId.value}:$completedMatchCount"
        if (lastObservedMatchKey != matchKey) {
            lastObservedMatchKey = matchKey
            lastObservedEventSeq = -1L
        }

        val lastEvt = state.lastMoveEvent
        if (lastEvt != null && lastEvt.eventSeq != lastObservedEventSeq) {
            lastObservedEventSeq = lastEvt.eventSeq
            val capturedId = lastEvt.capturedPlayerId
            when {
                capturedId != null && BotPlayerCatalog.isBotPlayerId(capturedId) -> {
                    onBotEmoteEvent(
                        "mensch-emote:$matchKey:e${lastEvt.eventSeq}:victim",
                        capturedId,
                        listOf("wow", "luck"),
                        nowMs
                    )
                }
                capturedId != null && BotPlayerCatalog.isBotPlayerId(lastEvt.actorPlayerId) -> {
                    onBotEmoteEvent(
                        "mensch-emote:$matchKey:e${lastEvt.eventSeq}:cap",
                        lastEvt.actorPlayerId,
                        listOf("fire", "cool"),
                        nowMs
                    )
                }
                lastEvt.enteredFinishLane && BotPlayerCatalog.isBotPlayerId(lastEvt.actorPlayerId) -> {
                    onBotEmoteEvent(
                        "mensch-emote:$matchKey:e${lastEvt.eventSeq}:fin",
                        lastEvt.actorPlayerId,
                        listOf("clap", "fire"),
                        nowMs
                    )
                }
                lastEvt.rolledValue == 6 && !lastEvt.noLegalMoves &&
                    BotPlayerCatalog.isBotPlayerId(lastEvt.actorPlayerId) &&
                    lastEvt.eventSeq % 2L == 0L -> {
                    onBotEmoteEvent(
                        "mensch-emote:$matchKey:e${lastEvt.eventSeq}:six",
                        lastEvt.actorPlayerId,
                        listOf("luck", "cool"),
                        nowMs
                    )
                }
            }
        }

        val actingBotId = state.currentTurnPlayerId?.takeIf { BotPlayerCatalog.isBotPlayerId(it) }
            ?: return

        when (state.phase) {
            MenschPhase.AWAITING_ROLL -> {
                val turnKey = "mensch-roll:$matchKey:t${state.turnSequenceNumber}:b${actingBotId.value}"
                if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                        MenschBotPacing.delayBeforeRollMs(botCoordinator.currentAnimationSpeed())
                    }
                ) return
                val eventTime = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                val cmd = MenschCommand.RollDice(
                    playerId = actingBotId,
                    nowLogicalMs = eventTime
                )
                val actionId = ActionId(
                    "mensch-bot-roll-${roomId.value}-m$completedMatchCount-t${state.turnSequenceNumber}-${actingBotId.value}"
                )
                if (!isActionPendingOrApplied(actionId)) {
                    enqueueCommand(actionId, MenschBinaryCodec.encodeToEnvelope(cmd))
                }
            }
            MenschPhase.AWAITING_MOVE -> {
                val turnKey = "mensch-move:$matchKey:t${state.turnSequenceNumber}:b${actingBotId.value}"
                if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                        MenschBotPacing.delayBeforeMoveMs(botCoordinator.currentAnimationSpeed())
                    }
                ) return
                val pawnIndex = MenschBotAi.chooseBestMove(
                    state = state,
                    difficulty = botCoordinator.currentBotDifficulty()
                ) ?: return
                val eventTime = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                val cmd = MenschCommand.MovePawn(
                    playerId = actingBotId,
                    pawnIndex = pawnIndex,
                    nowLogicalMs = eventTime
                )
                val actionId = ActionId(
                    "mensch-bot-move-${roomId.value}-m$completedMatchCount-t${state.turnSequenceNumber}-p$pawnIndex-${actingBotId.value}"
                )
                if (!isActionPendingOrApplied(actionId)) {
                    enqueueCommand(actionId, MenschBinaryCodec.encodeToEnvelope(cmd))
                }
            }
            MenschPhase.MATCH_OVER -> Unit
        }
    }

    fun reset() {
        lastObservedMatchKey = null
        lastObservedEventSeq = -1L
    }
}
