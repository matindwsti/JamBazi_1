package com.example.game.dotsandboxes

import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DotsAndBoxesBotAiTest {

    private val p1 = PlayerId("bot-ai-majid")
    private val p2 = PlayerId("bot-ai-mina")
    private val p3 = PlayerId("bot-ai-amirali")
    private val p4 = PlayerId("bot-ai-sara")

    @Test
    fun bot_takesDoubleBoxCompletionBeforeSingleBoxOrSafeMoves() {
        val config = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4)
        // مربع (0,0) سه ضلع دارد (خط خالی V(0,1))؛
        // دو مربع (1,1) و (1,2) هر دو سه ضلع دارند و ضلع مشترک V(1,2) هر دو را با هم می‌بندد.
        val h = MutableList(4) { MutableList<PlayerId?>(3) { null } }
        val v = MutableList(3) { MutableList<PlayerId?>(4) { null } }

        h[0][0] = p1; h[1][0] = p2; v[0][0] = p1 // مربع (0,0) سه‌ضلعی با ضلع خالی V(0,1)
        h[1][1] = p2; h[2][1] = p1; v[1][1] = p2 // مربع (1,1)
        h[1][2] = p1; h[2][2] = p2; v[1][3] = p1 // مربع (1,2) -> ضلع مشترک V(1,2)

        val state = buildState(config = config, h = h, v = v, currentTurn = p1)
        val chosen = DotsAndBoxesBotAi.chooseNextMove(state)
        assertEquals(BoardEdge(EdgeOrientation.VERTICAL, 1, 2), chosen)
    }

    @Test
    fun bot_prefersSafeEdgesOverCreatingThreeSidedBoxes() {
        val config = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4)
        val h = MutableList(4) { MutableList<PlayerId?>(3) { p1 } }
        val v = MutableList(3) { MutableList<PlayerId?>(4) { p2 } }

        // مربع‌های (0,0) و (0,1): هرکدام ۲ ضلع دارند (اضلاع V(0,0), V(0,1), H(0,1) خالی و ناامن‌اند)
        v[0][0] = null
        v[0][1] = null
        h[0][1] = null
        // مربع‌های (1,2) و (2,1): هرکدام ۲ ضلع دارند تا یال‌های H(2,2) و V(2,2) هم ناامن شوند (۰ خانه سه‌ضلعی):
        v[1][3] = null
        h[3][1] = null
        // مربع (2,2): ۰ ضلع کشیده‌شده دارد -> فقط یال‌های مرزی H(3,2) و V(2,3) کاملاً امن‌اند!
        h[2][2] = null
        h[3][2] = null
        v[2][2] = null
        v[2][3] = null

        val state = buildState(config = config, h = h, v = v, currentTurn = p1)
        val chosen = DotsAndBoxesBotAi.chooseNextMove(state)
        assertNotNull(chosen)
        assertTrue(
            "Expected bot to pick a safe edge adjacent to 0-edge box (2,2), got $chosen",
            chosen in setOf(
                BoardEdge(EdgeOrientation.HORIZONTAL, 3, 2),
                BoardEdge(EdgeOrientation.VERTICAL, 2, 3)
            )
        )
    }

    @Test
    fun bot_whenForcedToSacrifice_choosesSmallestChain_2BoxVs4Box() {
        val config = DotsAndBoxesConfig(dotsRows = 4, dotsCols = 4)
        val h = MutableList(4) { MutableList<PlayerId?>(3) { p1 } }
        val v = MutableList(3) { MutableList<PlayerId?>(4) { p2 } }

        // زنجیره A (۲ خانه: (0,0) و (0,1)) -> همه اضلاع باقی‌مانده ۲ خانه قربانی می‌دهند:
        v[0][0] = null
        v[0][1] = null
        h[0][1] = null

        // زنجیره B (۴ خانه: (2,0) -> (2,1) -> (2,2) -> (1,2)) -> همه اضلاع باقی‌مانده ۴ خانه قربانی می‌دهند:
        h[3][0] = null
        v[2][1] = null
        v[2][2] = null
        h[2][2] = null
        v[1][3] = null

        val state = buildState(config = config, h = h, v = v, currentTurn = p1)

        val chainAEdges = setOf(
            BoardEdge(EdgeOrientation.VERTICAL, 0, 0),
            BoardEdge(EdgeOrientation.VERTICAL, 0, 1),
            BoardEdge(EdgeOrientation.HORIZONTAL, 0, 1)
        )
        val chainBEdges = setOf(
            BoardEdge(EdgeOrientation.HORIZONTAL, 3, 0),
            BoardEdge(EdgeOrientation.VERTICAL, 2, 1),
            BoardEdge(EdgeOrientation.VERTICAL, 2, 2),
            BoardEdge(EdgeOrientation.HORIZONTAL, 2, 2),
            BoardEdge(EdgeOrientation.VERTICAL, 1, 3)
        )

        chainAEdges.forEach { edge ->
            assertEquals(2, DotsAndBoxesBotAi.estimateSacrificeChainLoss(state, edge))
        }
        chainBEdges.forEach { edge ->
            assertEquals(4, DotsAndBoxesBotAi.estimateSacrificeChainLoss(state, edge))
        }

        val chosen = DotsAndBoxesBotAi.chooseNextMove(state)
        assertNotNull(chosen)
        assertTrue("Expected bot to sacrifice 2-box chain instead of 4-box chain, got $chosen", chosen in chainAEdges)
    }

    @Test
    fun fullBotVsBotSimulation_5x5_completesAll16BoxesWithZeroIllegalMoves() {
        val participants = listOf(
            GameParticipantSnapshot(p1, "مجید (ربات)", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p2, "مینا (ربات)", 2L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p3, "امیرعلی (ربات)", 3L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p4, "سارا (ربات)", 4L, ParticipantStatus.ACTIVE)
        )
        val config = DotsAndBoxesConfig(dotsRows = 5, dotsCols = 5)
        val sm = DotsAndBoxesStateMachine(
            config = config,
            initialParticipants = participants,
            matchSeed = ByteArray(16) { 7 }
        )
        val ctx = GameSessionContext(
            roomId = RoomId("sim-dab-bot"),
            governanceMode = RoomGovernanceMode.PLAYER_HOST,
            humanHostPlayerId = p1,
            participants = participants.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )

        var step = 0
        while (!sm.isMatchFinished && step < 80) {
            val state = sm.state
            val turnPlayer = state.currentTurnPlayerId
            assertNotNull(turnPlayer)
            val edge = DotsAndBoxesBotAi.chooseNextMove(state)
            assertNotNull(edge)
            val outcome = sm.applyCommand(
                ctx,
                ActionId("bot-step-$step"),
                DotsAndBoxesCommand.ClaimEdge(turnPlayer!!, edge!!, 1_000L + step * 500L)
            )
            assertTrue("Expected Applied outcome at step $step, got $outcome", outcome is GameTransitionOutcome.Applied)
            step++
        }

        assertTrue(sm.isMatchFinished)
        assertEquals(16, sm.state.claimedBoxesCount)
        assertEquals(40, step)
    }

    private fun buildState(
        config: DotsAndBoxesConfig,
        h: List<List<PlayerId?>>,
        v: List<List<PlayerId?>>,
        currentTurn: PlayerId
    ): DotsAndBoxesMatchState {
        val participants = mapOf(
            p1 to GameParticipantSnapshot(p1, "مجید (ربات)", 1L, ParticipantStatus.ACTIVE),
            p2 to GameParticipantSnapshot(p2, "مینا (ربات)", 2L, ParticipantStatus.ACTIVE)
        )
        val boxes = List(config.boxRows) { r ->
            List(config.boxCols) { c ->
                val count = listOf(h[r][c], h[r + 1][c], v[r][c], v[r][c + 1]).count { it != null }
                if (count == 4) p2 else null
            }
        }
        return DotsAndBoxesMatchState(
            config = config,
            phase = DotsAndBoxesPhase.PLAYING,
            participants = participants,
            turnOrder = listOf(p1, p2),
            currentTurnPlayerId = currentTurn,
            horizontalEdges = h.map { it.toList() },
            verticalEdges = v.map { it.toList() },
            boxOwners = boxes,
            scores = mapOf(p1 to 0, p2 to 0)
        )
    }
}
