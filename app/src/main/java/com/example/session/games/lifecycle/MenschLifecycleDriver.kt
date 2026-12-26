package com.example.session.games.lifecycle

import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.game.mensch.MenschBinaryCodec
import com.example.game.mensch.MenschBotAi
import com.example.game.mensch.MenschCommand
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschMatchState
import com.example.game.mensch.MenschMoveEvent
import com.example.game.mensch.MenschPhase
import com.example.game.mensch.PawnPosition
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import com.example.ui.motion.GamePacingConfig

internal object MenschBotPacing {
    fun delayBeforeRollMs(speed: GameAnimationSpeed): Long =
        GamePacingConfig.menschDelayBeforeRollMs(speed)

    fun delayBeforeRollAfterEventMs(
        speed: GameAnimationSpeed,
        lastMoveEvent: MenschMoveEvent?
    ): Long {
        val base = GamePacingConfig.menschDelayBeforeRollMs(speed)
        if (lastMoveEvent == null || lastMoveEvent.pawnIndex == null) return base
        val fromPos = lastMoveEvent.fromPos ?: return base
        val toPos = lastMoveEvent.toPos ?: return base
        val steps = when (fromPos) {
            PawnPosition.HomeBase -> 1
            is PawnPosition.Track -> when (toPos) {
                is PawnPosition.Track -> (toPos.stepsFromEntry - fromPos.stepsFromEntry).coerceAtLeast(1)
                is PawnPosition.FinishLane -> (MenschConstants.TRACK_SIZE + toPos.slot - fromPos.stepsFromEntry).coerceAtLeast(1)
                PawnPosition.HomeBase -> 1
            }
            is PawnPosition.FinishLane -> when (toPos) {
                is PawnPosition.FinishLane -> (toPos.slot - fromPos.slot).coerceAtLeast(1)
                else -> 1
            }
        }
        val hopMs = steps.toLong() * GamePacingConfig.pawnHopPerTileMs(speed).toLong()
        val captureMs = if (lastMoveEvent.capturedPlayerId != null) GamePacingConfig.captureArcMs(speed).toLong() else 0L
        return hopMs + captureMs + GamePacingConfig.botPostActionPauseMs(speed)
    }

    fun delayBeforeMoveMs(speed: GameAnimationSpeed): Long =
        GamePacingConfig.menschDelayBeforeMoveMs(speed)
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
                        MenschBotPacing.delayBeforeRollAfterEventMs(
                            speed = botCoordinator.currentAnimationSpeed(),
                            lastMoveEvent = lastEvt
                        )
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
