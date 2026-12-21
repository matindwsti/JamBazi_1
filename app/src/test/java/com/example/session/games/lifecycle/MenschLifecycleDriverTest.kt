package com.example.session.games.lifecycle

import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.game.core.GameParticipantSnapshot
import com.example.game.mensch.MenschBinaryCodec
import com.example.game.mensch.MenschColor
import com.example.game.mensch.MenschCommand
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschMatchState
import com.example.game.mensch.MenschMoveEvent
import com.example.game.mensch.MenschPhase
import com.example.game.mensch.PawnPosition
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.games.SessionBotCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MenschLifecycleDriverTest {

    private val roomId = RoomId("room-mensch-driver")
    private val botId = BotPlayerCatalog.catalog[0].playerId
    private val humanId = PlayerId("human-1")

    private fun baseState(
        phase: MenschPhase = MenschPhase.AWAITING_ROLL,
        currentTurn: PlayerId = botId,
        turnSeq: Long = 1L,
        currentRoll: Int? = null,
        legalPawnIndices: List<Int> = emptyList(),
        botPawns: List<PawnPosition> = listOf(
            PawnPosition.Track(4),
            PawnPosition.HomeBase,
            PawnPosition.HomeBase,
            PawnPosition.HomeBase
        ),
        lastMoveEvent: MenschMoveEvent? = null
    ): MenschMatchState = MenschMatchState(
        config = MenschConfig(),
        phase = phase,
        participants = mapOf(
            botId to GameParticipantSnapshot(botId, "ربات", 1L, ParticipantStatus.ACTIVE),
            humanId to GameParticipantSnapshot(humanId, "آرش", 2L, ParticipantStatus.ACTIVE)
        ),
        turnOrder = listOf(botId, humanId),
        colorByPlayer = mapOf(botId to MenschColor.RED, humanId to MenschColor.GREEN),
        pawnsByPlayer = mapOf(
            botId to botPawns,
            humanId to listOf(
                PawnPosition.Track(10),
                PawnPosition.HomeBase,
                PawnPosition.HomeBase,
                PawnPosition.HomeBase
            )
        ),
        currentTurnPlayerId = currentTurn,
        currentRoll = currentRoll,
        legalPawnIndices = legalPawnIndices,
        turnSequenceNumber = turnSeq,
        lastEventLogicalMs = 1_000L,
        lastMoveEvent = lastMoveEvent
    )

    @Test
    fun nonLeader_doesNotScheduleOrDispatchOrEmitEmotes() {
        val botCoordinator = SessionBotCoordinator()
        val driver = MenschLifecycleDriver(botCoordinator)
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val emotes = mutableListOf<String>()

        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = baseState(
                lastMoveEvent = MenschMoveEvent(
                    eventSeq = 2L,
                    actorPlayerId = botId,
                    rolledValue = 6,
                    noLegalMoves = false
                )
            ),
            isLeaderWithCommittedNoOp = false,
            nowMs = 2_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { id, env -> enqueued += id to env },
            onBotEmoteEvent = { key, _, _, _ -> emotes += key }
        )

        assertTrue(enqueued.isEmpty())
        assertTrue(emotes.isEmpty())
        assertNull(botCoordinator.scheduledTurnKey())
    }

    @Test
    fun leader_dispatchesRollDiceAndMovePawnAfterCoordinatorDelay() {
        val botCoordinator = SessionBotCoordinator()
        botCoordinator.setAnimationSpeed(GameAnimationSpeed.NORMAL)
        val driver = MenschLifecycleDriver(botCoordinator)
        val rollDelay = MenschBotPacing.delayBeforeRollMs(GameAnimationSpeed.NORMAL)
        val moveDelay = MenschBotPacing.delayBeforeMoveMs(GameAnimationSpeed.NORMAL)
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()

        // 1. AWAITING_ROLL
        val rollState = baseState(phase = MenschPhase.AWAITING_ROLL, turnSeq = 3L)
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = rollState,
            isLeaderWithCommittedNoOp = true,
            nowMs = 5_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { id, env -> enqueued += id to env },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertTrue(enqueued.isEmpty())
        assertEquals(5_000L + rollDelay, botCoordinator.scheduledTurnReadyAtMs())

        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = rollState,
            isLeaderWithCommittedNoOp = true,
            nowMs = 5_000L + rollDelay,
            isActionPendingOrApplied = { false },
            enqueueCommand = { id, env -> enqueued += id to env },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertEquals(1, enqueued.size)
        val rollCmd = MenschBinaryCodec.decodeFromEnvelope(enqueued.last().second)
        assertTrue(rollCmd is MenschCommand.RollDice)
        assertEquals(botId, (rollCmd as MenschCommand.RollDice).playerId)

        // 2. AWAITING_MOVE
        val moveState = baseState(
            phase = MenschPhase.AWAITING_MOVE,
            turnSeq = 4L,
            currentRoll = 3,
            legalPawnIndices = listOf(0)
        )
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = moveState,
            isLeaderWithCommittedNoOp = true,
            nowMs = 6_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { id, env -> enqueued += id to env },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertEquals(1, enqueued.size)
        assertEquals(6_000L + moveDelay, botCoordinator.scheduledTurnReadyAtMs())

        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = moveState,
            isLeaderWithCommittedNoOp = true,
            nowMs = 6_000L + moveDelay,
            isActionPendingOrApplied = { false },
            enqueueCommand = { id, env -> enqueued += id to env },
            onBotEmoteEvent = { _, _, _, _ -> }
        )
        assertEquals(2, enqueued.size)
        val moveCmd = MenschBinaryCodec.decodeFromEnvelope(enqueued.last().second)
        assertTrue(moveCmd is MenschCommand.MovePawn)
        assertEquals(0, (moveCmd as MenschCommand.MovePawn).pawnIndex)
    }

    @Test
    fun botEmotes_fireOncePerEventSeqAndReFireAfterReset() {
        val botCoordinator = SessionBotCoordinator()
        val driver = MenschLifecycleDriver(botCoordinator)
        val emitted = mutableListOf<Triple<String, PlayerId, List<String>>>()

        val captureEvent = MenschMoveEvent(
            eventSeq = 4L,
            actorPlayerId = botId,
            rolledValue = 5,
            capturedPlayerId = humanId,
            capturedPawnIndex = 0
        )
        val captureState = baseState(currentTurn = humanId, lastMoveEvent = captureEvent)

        // First observation emits capture emote
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = captureState,
            isLeaderWithCommittedNoOp = true,
            nowMs = 1_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { _, _ -> },
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(1, emitted.size)
        assertEquals("mensch-emote:room-mensch-driver:0:e4:cap", emitted.last().first)
        assertEquals(listOf("fire", "cool"), emitted.last().third)

        // Unchanged eventSeq does NOT duplicate
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = captureState,
            isLeaderWithCommittedNoOp = true,
            nowMs = 2_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { _, _ -> },
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(1, emitted.size)

        // Even-seq roll of 6 triggers "six" emote
        val sixEvent = MenschMoveEvent(
            eventSeq = 6L,
            actorPlayerId = botId,
            rolledValue = 6,
            noLegalMoves = false
        )
        val sixState = baseState(currentTurn = humanId, lastMoveEvent = sixEvent)
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = sixState,
            isLeaderWithCommittedNoOp = true,
            nowMs = 3_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { _, _ -> },
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(2, emitted.size)
        assertEquals("mensch-emote:room-mensch-driver:0:e6:six", emitted.last().first)
        assertEquals(listOf("luck", "cool"), emitted.last().third)

        // reset() clears lastObservedEventSeq so rematch starts fresh
        driver.reset()
        driver.drive(
            roomId = roomId,
            roomPhase = RoomPhase.IN_MATCH,
            completedMatchCount = 0,
            state = sixState,
            isLeaderWithCommittedNoOp = true,
            nowMs = 4_000L,
            isActionPendingOrApplied = { false },
            enqueueCommand = { _, _ -> },
            onBotEmoteEvent = { key, pid, ids, _ -> emitted += Triple(key, pid, ids) }
        )
        assertEquals(3, emitted.size)
    }
}
