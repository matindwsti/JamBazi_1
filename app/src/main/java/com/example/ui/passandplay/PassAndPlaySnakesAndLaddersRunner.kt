package com.example.ui.passandplay

import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.snakesandladders.SnakesAndLaddersBot
import com.example.game.snakesandladders.SnakesAndLaddersCommand
import com.example.game.snakesandladders.SnakesAndLaddersPhase
import com.example.game.snakesandladders.SnakesAndLaddersRulesConfig
import com.example.game.snakesandladders.SnakesAndLaddersState
import com.example.game.snakesandladders.SnakesAndLaddersStateMachine
import com.example.governance.PlayerId
import com.example.raft.model.ActionId

/**
 * اجرای آفلاین تک‌گوشی و تک‌نفره با هوش مصنوعی برای بازی «مار و پله».
 * تمام قواعد و تصمیمات ربات را مستقیماً به [SnakesAndLaddersStateMachine] و [SnakesAndLaddersBot]
 * می‌سپارد بدون هیچ منطق تکراری در لایه UI.
 */
internal class PassAndPlaySnakesAndLaddersRunner(
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    private val orderedPlayerIds: List<PlayerId>,
    val rulesConfig: SnakesAndLaddersRulesConfig = SnakesAndLaddersRulesConfig(),
    val botPlayerIds: Set<PlayerId> = emptySet(),
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    private val nextContext: () -> GameSessionContext,
    private val nextActionId: (String) -> ActionId,
    private val onOutcome: (GameTransitionOutcome) -> Unit
) {
    private val sm = SnakesAndLaddersStateMachine(
        config = rulesConfig,
        initialParticipants = participantsList,
        matchSeed = matchSeed
    )

    val state: SnakesAndLaddersState
        get() = sm.state

    fun computeRouting(): PassAndPlayRunnerRouting {
        val st = sm.state
        val fallbackPid = orderedPlayerIds.firstOrNull() ?: PlayerId("pnp_0")
        val actorId = st.activePlayer?.playerId ?: fallbackPid
        return PassAndPlayRunnerRouting(
            activePlayerId = actorId,
            pendingPrivacyPlayerId = null,
            secretContextKey = null,
            modeLabelFa = when (st.phase) {
                SnakesAndLaddersPhase.AWAITING_ROLL -> if (actorId in botPlayerIds) "نوبت ربات" else "نوبت تاس"
                SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE -> "جابه‌جایی تاکتیکی"
                SnakesAndLaddersPhase.MATCH_FINISHED -> "پایان مسابقه"
            },
            isMatchFinished = st.phase == SnakesAndLaddersPhase.MATCH_FINISHED
        )
    }

    fun rollDice() {
        val st = sm.state
        if (st.phase != SnakesAndLaddersPhase.AWAITING_ROLL) return
        val actor = st.activePlayer ?: return
        apply(SnakesAndLaddersCommand.RollDice(actorPlayerId = actor.playerId))
    }

    fun chooseSwapTarget(targetPlayerId: String?) {
        val st = sm.state
        if (st.phase != SnakesAndLaddersPhase.AWAITING_SWAP_CHOICE) return
        val actor = st.activePlayer ?: return
        apply(
            SnakesAndLaddersCommand.ChooseSwapTarget(
                actorPlayerId = actor.playerId,
                targetPlayerId = targetPlayerId
            )
        )
    }

    fun stepBotTurn(): Boolean {
        val st = sm.state
        if (st.phase == SnakesAndLaddersPhase.MATCH_FINISHED) return false
        val actor = st.activePlayer ?: return false
        if (actor.playerId !in botPlayerIds) return false
        val command = SnakesAndLaddersBot.chooseNextCommand(st, botDifficulty) ?: return false
        val outcome = sm.applyCommand(nextContext(), nextActionId("sl-bot"), command)
        onOutcome(outcome)
        return outcome is GameTransitionOutcome.Applied
    }

    private fun apply(command: SnakesAndLaddersCommand) {
        onOutcome(sm.applyCommand(nextContext(), nextActionId("sl"), command))
    }
}
