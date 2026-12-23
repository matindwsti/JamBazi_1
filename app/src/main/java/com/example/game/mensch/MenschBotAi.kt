package com.example.game.mensch

import com.example.domain.model.BotDifficulty
import com.example.governance.PlayerId

/**
 * هوش مصنوعی قطعی و تاکتیکی برای بازی «منچ».
 *
 * اولویت تصمیم‌گیری در بین مهره‌های مجاز:
 * ۱. ورود به خانه پایان (+۱۲۰، و +۱۰۰۰ اگر مهره چهارم باشد و مسابقه را ببرد).
 * ۲. زدن مهره حریف (+۱۰۰ به‌اضافه میزان پیشرفت حریف تا مهره‌های نزدیک به پایان در اولویت باشند).
 * ۳. خالی کردن خانه ورود هنگام تاس ۶ یا بیرون آوردن مهره تازه از خانه مبدا (+۷۵).
 * ۴. فرار از تهدید حریفانی که ۱ تا ۶ خانه عقب‌تر روی مسیر اصلی هستند (+۳۵).
 * ۵. پیشروی امن و پرهیز از توقف ۱ تا ۶ خانه جلوتر از یک حریف در صورت وجود گزینه امن‌تر.
 */
object MenschBotAi {

    fun chooseBestMove(
        state: MenschMatchState,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): Int? {
        if (state.phase != MenschPhase.AWAITING_MOVE) return null
        val actorId = state.currentTurnPlayerId ?: return null
        val roll = state.currentRoll ?: return null
        val legal = state.legalPawnIndices
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val actorColor = state.colorByPlayer[actorId] ?: return legal.first()
        val actorPawns = state.pawnsByPlayer[actorId] ?: return legal.first()
        val alreadyFinished = MenschRules.finishedCount(actorPawns)

        val scored = legal.map { pawnIndex ->
            pawnIndex to scoreCandidateMove(
                state = state,
                actorId = actorId,
                actorColor = actorColor,
                actorPawns = actorPawns,
                alreadyFinished = alreadyFinished,
                pawnIndex = pawnIndex,
                roll = roll,
                difficulty = difficulty
            )
        }

        if (difficulty == BotDifficulty.EASY && scored.size >= 2) {
            val seed = state.turnSequenceNumber.toInt() * 73856093 xor
                (roll * 19349663) xor
                (actorId.value.hashCode() * 83492791) xor
                (scored.size * 297121507)
            if (deterministicBucket(seed) < 45) {
                val ordered = scored.sortedBy { it.second }
                return ordered[deterministicHash(seed + 13) % (ordered.size - 1)].first
            }
        } else if (difficulty == BotDifficulty.MEDIUM && state.turnSequenceNumber > 0L && scored.size >= 2) {
            val seed = state.turnSequenceNumber.toInt() * 73856093 xor
                (roll * 19349663) xor
                (actorId.value.hashCode() * 83492791) xor
                (scored.size * 297121507)
            if (deterministicBucket(seed) < 20) {
                val ordered = scored.sortedBy { it.second }
                return ordered[deterministicHash(seed + 29) % (ordered.size - 1)].first
            }
        }

        var bestPawnIndex = legal.first()
        var bestScore = Int.MIN_VALUE
        for ((pawnIndex, score) in scored) {
            if (score > bestScore || (score == bestScore && pawnIndex < bestPawnIndex)) {
                bestScore = score
                bestPawnIndex = pawnIndex
            }
        }
        return bestPawnIndex
    }

    internal fun scoreCandidateMove(
        state: MenschMatchState,
        actorId: PlayerId,
        actorColor: MenschColor,
        actorPawns: List<PawnPosition>,
        alreadyFinished: Int,
        pawnIndex: Int,
        roll: Int,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): Int {
        val isHard = difficulty == BotDifficulty.HARD
        val fromPos = actorPawns[pawnIndex]
        val toPos = MenschRules.targetPositionForMove(fromPos, roll) ?: return Int.MIN_VALUE
        var score = 0

        // ۱. ورود به خانه پایان
        if (fromPos !is PawnPosition.FinishLane && toPos is PawnPosition.FinishLane) {
            score += if (isHard) 160 else 120
            if (alreadyFinished + 1 >= MenschConstants.PAWNS_PER_PLAYER) {
                score += if (isHard) 1_400 else 1_000
            }
        } else if (fromPos is PawnPosition.FinishLane && toPos is PawnPosition.FinishLane) {
            // آزاد کردن جایگاه‌های ابتدایی خط پایان برای مهره‌های بعدی
            score += (if (isHard) 35 else 25) + toPos.slot * if (isHard) 6 else 4
        }

        // ۲. زدن مهره حریف
        if (toPos is PawnPosition.Track) {
            val targetGlobal = MenschRules.globalTrackIndex(actorColor.entryTrackIndex, toPos.stepsFromEntry)
            var bestVictimSteps = -1
            for (oppId in state.turnOrder) {
                if (oppId == actorId) continue
                val oppColor = state.colorByPlayer[oppId] ?: continue
                val oppPawns = state.pawnsByPlayer[oppId].orEmpty()
                for (oppPos in oppPawns) {
                    if (oppPos is PawnPosition.Track) {
                        val oppGlobal = MenschRules.globalTrackIndex(oppColor.entryTrackIndex, oppPos.stepsFromEntry)
                        if (oppGlobal == targetGlobal &&
                            !MenschRules.isTrackCellSafeForDefender(oppPos, state.config)
                        ) {
                            bestVictimSteps = maxOf(bestVictimSteps, oppPos.stepsFromEntry)
                        }
                    }
                }
            }
            if (bestVictimSteps >= 0) {
                score += if (isHard) 160 + bestVictimSteps * 3 else 100 + bestVictimSteps
            }
        }

        // ۳. بیرون آوردن مهره تازه از خانه مبدا یا خالی کردن خانه شروع هنگام تاس ۶
        if (fromPos is PawnPosition.HomeBase && toPos is PawnPosition.Track) {
            score += if (isHard) 105 else 75
        } else if (roll == 6 && fromPos is PawnPosition.Track && fromPos.stepsFromEntry == 0) {
            val hasWaitingPawn = actorPawns.any { it is PawnPosition.HomeBase }
            score += if (hasWaitingPawn) {
                if (isHard) 105 else 75
            } else {
                30
            }
        }

        // ۴. فرار از خطر و ارزیابی تهدید پس از حرکت
        if (fromPos is PawnPosition.Track) {
            val currentGlobal = MenschRules.globalTrackIndex(actorColor.entryTrackIndex, fromPos.stepsFromEntry)
            val currentlyThreatened = countOpponentsWithinBehind(
                state = state,
                actorId = actorId,
                targetGlobalIndex = currentGlobal
            )
            if (currentlyThreatened > 0 && !MenschRules.isTrackCellSafeForDefender(fromPos, state.config)) {
                score += (if (isHard) 65 else 35) + if (isHard) fromPos.stepsFromEntry else fromPos.stepsFromEntry / 2
            }
        }

        if (toPos is PawnPosition.Track) {
            val destGlobal = MenschRules.globalTrackIndex(actorColor.entryTrackIndex, toPos.stepsFromEntry)
            val threatensAfterMove = countOpponentsWithinBehind(
                state = state,
                actorId = actorId,
                targetGlobalIndex = destGlobal
            )
            if (!MenschRules.isTrackCellSafeForDefender(toPos, state.config)) {
                val dangerPerThreat = if (isHard) 40 + toPos.stepsFromEntry else 28
                score -= threatensAfterMove * dangerPerThreat
            }
            if (isHard) {
                // در حالت حرفه‌ای: تهدید مهره حریف در برد تاس (۱ تا ۶ خانه جلوتر) امتیاز تاکتیکی دارد
                score += countAttackableOpponentsAhead(
                    state = state,
                    actorId = actorId,
                    actorGlobalIndex = destGlobal,
                    actorStepsFromEntry = toPos.stepsFromEntry
                ) * 20
            }
            // تشویق ملایم به پیشروی مهره جلویی
            score += if (isHard) toPos.stepsFromEntry / 2 else toPos.stepsFromEntry / 3
        }

        // ۵. پاداش برای رسیدن به خانه امن در صورت فعال بودن گزینه
        if (toPos is PawnPosition.Track && MenschRules.isTrackCellSafeForDefender(toPos, state.config)) {
            score += if (isHard) 35 else 15
        }

        return score
    }

    private fun countAttackableOpponentsAhead(
        state: MenschMatchState,
        actorId: PlayerId,
        actorGlobalIndex: Int,
        actorStepsFromEntry: Int
    ): Int {
        var targets = 0
        for (oppId in state.turnOrder) {
            if (oppId == actorId) continue
            val oppColor = state.colorByPlayer[oppId] ?: continue
            for (oppPos in state.pawnsByPlayer[oppId].orEmpty()) {
                if (oppPos is PawnPosition.Track && !MenschRules.isTrackCellSafeForDefender(oppPos, state.config)) {
                    val oppGlobal = MenschRules.globalTrackIndex(oppColor.entryTrackIndex, oppPos.stepsFromEntry)
                    val forwardSteps = (oppGlobal - actorGlobalIndex + MenschConstants.TRACK_SIZE) %
                        MenschConstants.TRACK_SIZE
                    if (forwardSteps in 1..6 && actorStepsFromEntry + forwardSteps < MenschConstants.TRACK_SIZE) {
                        targets++
                    }
                }
            }
        }
        return targets
    }

    private fun countOpponentsWithinBehind(
        state: MenschMatchState,
        actorId: PlayerId,
        targetGlobalIndex: Int
    ): Int {
        var threats = 0
        for (oppId in state.turnOrder) {
            if (oppId == actorId) continue
            val oppColor = state.colorByPlayer[oppId] ?: continue
            val oppPawns = state.pawnsByPlayer[oppId].orEmpty()
            for (oppPos in oppPawns) {
                if (oppPos is PawnPosition.Track) {
                    val oppGlobal = MenschRules.globalTrackIndex(oppColor.entryTrackIndex, oppPos.stepsFromEntry)
                    val forwardSteps = (targetGlobalIndex - oppGlobal + MenschConstants.TRACK_SIZE) %
                        MenschConstants.TRACK_SIZE
                    if (forwardSteps in 1..6 && oppPos.stepsFromEntry + forwardSteps < MenschConstants.TRACK_SIZE) {
                        threats++
                    }
                }
            }
        }
        return threats
    }

    private fun deterministicBucket(seed: Int): Int = deterministicHash(seed) % 100

    private fun deterministicHash(seed: Int): Int {
        var h = seed * -1640531527
        h = h xor (h ushr 16)
        h *= 0x7feb352d
        h = h xor (h ushr 15)
        return h and 0x7FFFFFFF
    }
}
