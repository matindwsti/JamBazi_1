package com.example.ui.passandplay

import com.example.game.mafia.narrator.MafiaNarratorConfig
import com.example.game.mafia.narrator.MafiaNarratorEngine
import com.example.game.mafia.narrator.MafiaNarratorState
import com.example.game.mafia.narrator.NarratorPhase
import com.example.governance.PlayerId

/**
 * اجرای آفلاین و تک‌گوشی حالت «راوی اختیاری مافیا» (God-Mode) روی [MafiaNarratorEngine].
 *
 * قرارداد حریم خصوصی:
 * - در فاز [NarratorPhase.ROLE_DISTRIBUTION] برای هر بازیکن یک پرده حریم خصوصی مجزا باز می‌شود.
 * - بلافاصله پس از آخرین بازیکن و ورود به [NarratorPhase.NIGHT_MAFIA] دور ۱، دقیقاً **یک بار**
 *   پرده تحویل به راوی («گوشی را به [نام راوی] بدهید») نمایش داده می‌شود.
 * - پس از تأیید راوی، تمام فازهای شب و روز بعدی بدون وقفه روی داشبورد راوی ادامه می‌یابند.
 */
internal class PassAndPlayMafiaNarratorRunner(
    private val orderedPlayerIds: List<PlayerId>,
    playerNames: List<String>,
    narratorName: String,
    config: MafiaNarratorConfig,
    seed: Long,
    private val onErrorFa: (String?) -> Unit
) {
    var state: MafiaNarratorState = MafiaNarratorEngine.startMatch(
        playerNames = playerNames,
        narratorName = narratorName,
        config = config,
        seed = seed
    )
        private set

    private var timerRemainingMs: Long = config.dayDiscussionSec * 1_000L
    private var timerDurationMs: Long = config.dayDiscussionSec * 1_000L
    var isTimerRunning: Boolean = false
        private set

    val timerRemainingSec: Int?
        get() = if (state.phase == NarratorPhase.DAY_DISCUSSION) {
            ((timerRemainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
        } else {
            null
        }

    fun computeRouting(unlockedSecretContextKey: String?): PassAndPlayRunnerRouting {
        val defaultPid = orderedPlayerIds.firstOrNull() ?: NARRATOR_PLAYER_ID
        val s = state
        return when (s.phase) {
            NarratorPhase.ROLE_DISTRIBUTION -> {
                val seatIndex = s.distributionCursorIndex.coerceIn(0, (orderedPlayerIds.size - 1).coerceAtLeast(0))
                val targetPid = orderedPlayerIds.getOrNull(seatIndex) ?: defaultPid
                val ctxKey = "mafia_narrator:dist:${s.rngSeed}:i${s.distributionCursorIndex}"
                val locked = unlockedSecretContextKey != ctxKey
                PassAndPlayRunnerRouting(
                    activePlayerId = targetPid,
                    pendingPrivacyPlayerId = if (locked) targetPid else null,
                    secretContextKey = ctxKey,
                    modeLabelFa = "مشاهده مخفی نقش"
                )
            }
            NarratorPhase.NIGHT_MAFIA -> {
                val ctxKey = "mafia_narrator:god_handoff:${s.rngSeed}"
                val locked = s.roundNumber == 1 && unlockedSecretContextKey != ctxKey
                PassAndPlayRunnerRouting(
                    activePlayerId = NARRATOR_PLAYER_ID,
                    pendingPrivacyPlayerId = if (locked) NARRATOR_PLAYER_ID else null,
                    secretContextKey = if (s.roundNumber == 1) ctxKey else null,
                    modeLabelFa = "تحویل به راوی"
                )
            }
            NarratorPhase.MATCH_FINISHED -> PassAndPlayRunnerRouting(
                activePlayerId = NARRATOR_PLAYER_ID,
                modeLabelFa = "پایان بازی",
                isMatchFinished = true
            )
            else -> PassAndPlayRunnerRouting(
                activePlayerId = NARRATOR_PLAYER_ID,
                modeLabelFa = "داشبورد راوی"
            )
        }
    }

    fun confirmCurrentPlayerSawRole() {
        applySafely { MafiaNarratorEngine.confirmCurrentPlayerSawRole(state) }
    }

    fun recordMafiaTarget(targetPlayerId: String?) {
        applySafely { MafiaNarratorEngine.recordMafiaTarget(state, targetPlayerId) }
    }

    fun recordDoctorSave(targetPlayerId: String?) {
        applySafely { MafiaNarratorEngine.recordDoctorSave(state, targetPlayerId) }
    }

    fun recordDetectiveQuery(targetPlayerId: String?) {
        val updated = applySafely { MafiaNarratorEngine.recordDetectiveQuery(state, targetPlayerId) }
        if (targetPlayerId == null && updated?.phase == NarratorPhase.NIGHT_DETECTIVE) {
            applySafely { MafiaNarratorEngine.advanceAfterDetective(state) }
        }
    }

    fun advanceAfterDetective() {
        applySafely { MafiaNarratorEngine.advanceAfterDetective(state) }
    }

    fun recordSniperAction(targetPlayerId: String?) {
        applySafely { MafiaNarratorEngine.recordSniperAction(state, targetPlayerId) }
    }

    fun proceedFromMorningToDay() {
        val updated = applySafely { MafiaNarratorEngine.proceedFromMorningToDay(state) }
        if (updated?.phase == NarratorPhase.DAY_DISCUSSION) {
            timerDurationMs = updated.config.dayDiscussionSec * 1_000L
            timerRemainingMs = timerDurationMs
            isTimerRunning = false
        }
    }

    fun startDayVoting() {
        isTimerRunning = false
        applySafely { MafiaNarratorEngine.startDayVoting(state) }
    }

    fun adjustDayVote(targetPlayerId: String, delta: Int) {
        applySafely { MafiaNarratorEngine.adjustDayVote(state, targetPlayerId, delta) }
    }

    fun resolveDayElimination(eliminatedPlayerId: String?) {
        isTimerRunning = false
        applySafely { MafiaNarratorEngine.resolveDayElimination(state, eliminatedPlayerId) }
    }

    fun toggleDiscussionTimer() {
        if (state.phase != NarratorPhase.DAY_DISCUSSION) return
        if (timerRemainingMs <= 0L) {
            timerRemainingMs = timerDurationMs
        }
        isTimerRunning = !isTimerRunning
        onErrorFa(null)
    }

    fun startDefenseTimerPreset() {
        if (state.phase != NarratorPhase.DAY_DISCUSSION) return
        timerDurationMs = state.config.defenseSec * 1_000L
        timerRemainingMs = timerDurationMs
        isTimerRunning = true
        onErrorFa(null)
    }

    fun resetDiscussionTimer() {
        if (state.phase != NarratorPhase.DAY_DISCUSSION) return
        timerDurationMs = state.config.dayDiscussionSec * 1_000L
        timerRemainingMs = timerDurationMs
        isTimerRunning = false
        onErrorFa(null)
    }

    fun tickTimer(deltaMs: Long): Boolean {
        if (!isTimerRunning || state.phase != NarratorPhase.DAY_DISCUSSION || deltaMs <= 0L) {
            return false
        }
        val before = timerRemainingMs
        timerRemainingMs = (timerRemainingMs - deltaMs).coerceAtLeast(0L)
        if (timerRemainingMs == 0L) {
            isTimerRunning = false
        }
        return timerRemainingMs != before
    }

    private fun applySafely(block: () -> MafiaNarratorState): MafiaNarratorState? {
        return runCatching(block)
            .onSuccess { updated ->
                state = updated
                onErrorFa(null)
            }
            .onFailure { error ->
                onErrorFa(error.message ?: "عملیات راوی انجام نشد.")
            }
            .getOrNull()
    }

    companion object {
        val NARRATOR_PLAYER_ID: PlayerId = PlayerId("pnp_narrator")
    }
}
