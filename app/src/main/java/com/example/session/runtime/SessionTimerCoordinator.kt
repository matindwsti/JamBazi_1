package com.example.session.runtime

import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.codenames.CodenamesBinaryCodec
import com.example.game.codenames.CodenamesCommand
import com.example.game.codenames.CodenamesMatchState
import com.example.game.codenames.CodenamesPhase
import com.example.game.dotsandboxes.DotsAndBoxesBinaryCodec
import com.example.game.dotsandboxes.DotsAndBoxesCommand
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.esmfamil.EsmFamilBinaryCodec
import com.example.game.esmfamil.EsmFamilCommand
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.hokm.HokmMatchState
import com.example.game.hokm.HokmPhase
import com.example.game.khafashi.KhafashiBinaryCodec
import com.example.game.khafashi.KhafashiCommand
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.khafashi.KhafashiPhase
import com.example.game.mafia.MafiaBinaryCodec
import com.example.game.mafia.MafiaCommand
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaPhase
import com.example.game.mensch.MenschBinaryCodec
import com.example.game.mensch.MenschCommand
import com.example.game.mensch.MenschMatchState
import com.example.game.mensch.MenschPhase
import com.example.game.pantomime.PantomimeBinaryCodec
import com.example.game.pantomime.PantomimeCommand
import com.example.game.pantomime.PantomimePhase
import com.example.game.pantomime.PantomimeState
import com.example.game.sheryadetnare.SherYadetNareBinaryCodec
import com.example.game.sheryadetnare.SherYadetNareCommand
import com.example.game.sheryadetnare.SherYadetNarePhase
import com.example.game.sheryadetnare.SherYadetNareState
import com.example.game.spy.SpyBinaryCodec
import com.example.game.spy.SpyCommand
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyRoundPhase
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoPhase
import com.example.game.yogi.YogiBinaryCodec
import com.example.game.yogi.YogiCommand
import com.example.game.yogi.YogiMatchState
import com.example.game.yogi.YogiPhase
import com.example.governance.RoomGovernanceCodec
import com.example.governance.RoomGovernanceCommand
import com.example.governance.RoomId
import com.example.governance.RoomState
import com.example.governance.VoteResolution
import com.example.raft.core.ProposalResult
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.session.SyncedTimerKeys

internal typealias AnchoredRemainingMsFn = (
    instanceKey: String,
    remoteStartedAtMs: Long,
    durationMs: Long,
    nowMs: Long
) -> Long

/**
 * Immutable read-only slice of room and active game states inspected by [SessionTimerCoordinator].
 */
internal data class SessionTimerInput(
    val activeRoomId: RoomId?,
    val roomState: RoomState?,
    val esmFamil: EsmFamilMatchState? = null,
    val dotsAndBoxes: DotsAndBoxesMatchState? = null,
    val mensch: MenschMatchState? = null,
    val spy: SpyMatchState? = null,
    val codenames: CodenamesMatchState? = null,
    val uno: UnoMatchState? = null,
    val haftKhabis: HaftKhabisMatchState? = null,
    val chaharBarg: ChaharBargMatchState? = null,
    val hokm: HokmMatchState? = null,
    val khafashi: KhafashiMatchState? = null,
    val yogi: YogiMatchState? = null,
    val mafia: MafiaMatchState? = null,
    val pantomime: PantomimeState? = null,
    val sherYadetNare: SherYadetNareState? = null
)

/**
 * Actor-confined coordinator owning monotonic local timer anchoring (`anchoredTimerStartClockMs`),
 * synced timer snapshot computation ([SyncedTimerKeys]), and leader-only logical timeout driving
 * across governance and all timed games.
 *
 * Introduces no threads, dispatchers, or coroutine scopes. Must be invoked strictly
 * from the owning actor thread of `LiveSessionRuntimeController`.
 */
internal class SessionTimerCoordinator {
    private val anchoredTimerStartClockMs = LinkedHashMap<String, Long>()

    fun localAnchoredRemainingMs(
        instanceKey: String,
        remoteStartedAtMs: Long,
        durationMs: Long,
        nowMs: Long
    ): Long {
        val safeDuration = durationMs.coerceAtLeast(0L)
        val anchorMs = anchoredTimerStartClockMs.getOrPut(instanceKey) {
            if (anchoredTimerStartClockMs.size >= MAX_ANCHORED_ENTRIES) {
                anchoredTimerStartClockMs.keys.firstOrNull()?.let { anchoredTimerStartClockMs.remove(it) }
            }
            if (nowMs >= remoteStartedAtMs && (nowMs - remoteStartedAtMs) <= SKEW_TOLERANCE_MS) {
                remoteStartedAtMs
            } else {
                nowMs
            }
        }
        val elapsed = (nowMs - anchorMs).coerceAtLeast(0L)
        return (safeDuration - elapsed).coerceAtLeast(0L)
    }

    fun computeSyncedTimersSnapshot(
        input: SessionTimerInput,
        nowMs: Long
    ): Map<String, Long> {
        val room = input.roomState ?: return emptyMap()
        val roomIdValue = input.activeRoomId?.value
        val result = LinkedHashMap<String, Long>()

        val activeVote = room.activeVote
        if (activeVote != null && activeVote.isOpen) {
            val duration = (activeVote.expiresAtLogicalMs - activeVote.startedAtLogicalMs).coerceAtLeast(0L)
            result[SyncedTimerKeys.EARLY_TERMINATION_VOTE] = localAnchoredRemainingMs(
                instanceKey = "vote:$roomIdValue:${activeVote.voteId}",
                remoteStartedAtMs = activeVote.startedAtLogicalMs,
                durationMs = duration,
                nowMs = nowMs
            )
        } else {
            val lastVote = room.lastCompletedVote
            if (lastVote != null &&
                (lastVote.resolution == VoteResolution.FAILED_REJECTED ||
                    lastVote.resolution == VoteResolution.EXPIRED_TIMEOUT)
            ) {
                val cooldownStart = (room.nextEarlyTerminationAllowedAtMs - EARLY_TERMINATION_COOLDOWN_MS)
                    .coerceAtLeast(0L)
                val rem = localAnchoredRemainingMs(
                    instanceKey = "vote_cd:$roomIdValue:${lastVote.voteId}:${room.nextEarlyTerminationAllowedAtMs}",
                    remoteStartedAtMs = cooldownStart,
                    durationMs = EARLY_TERMINATION_COOLDOWN_MS,
                    nowMs = nowMs
                )
                if (rem > 0L) {
                    result[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN] = rem
                }
            }
        }

        val esm = input.esmFamil
        val esmRound = esm?.currentRound
        if (esm != null && esmRound != null) {
            if (esm.phase == EsmFamilRoundPhase.WRITING) {
                val limitMs = esm.config.roundTimeLimitMs
                if (limitMs != null) {
                    result[SyncedTimerKeys.ESMFAMIL_ROUND] = localAnchoredRemainingMs(
                        instanceKey = "ef_write:$roomIdValue:${room.completedMatchCount}:${esmRound.roundIndex}:${esmRound.startedAtLogicalMs}",
                        remoteStartedAtMs = esmRound.startedAtLogicalMs,
                        durationMs = limitMs,
                        nowMs = nowMs
                    )
                }
            } else if (esm.phase == EsmFamilRoundPhase.LOCKED_COLLECTING) {
                val graceDeadline = esmRound.lockFlushDeadlineLogicalMs
                if (graceDeadline != null) {
                    val graceStart = graceDeadline - esm.config.lockFlushGraceMs
                    result[SyncedTimerKeys.ESMFAMIL_LOCK_GRACE] = localAnchoredRemainingMs(
                        instanceKey = "ef_grace:$roomIdValue:${room.completedMatchCount}:${esmRound.roundIndex}:$graceDeadline",
                        remoteStartedAtMs = graceStart,
                        durationMs = esm.config.lockFlushGraceMs,
                        nowMs = nowMs
                    )
                }
            }
        }

        val db = input.dotsAndBoxes
        if (db != null && db.phase == DotsAndBoxesPhase.PLAYING) {
            val turnLimitMs = db.config.turnTimeLimitMs
            val startedMs = db.turnStartedAtLogicalMs
            if (turnLimitMs != null && startedMs != null) {
                result[SyncedTimerKeys.DOTS_AND_BOXES_TURN] = localAnchoredRemainingMs(
                    instanceKey = "db:$roomIdValue:${room.completedMatchCount}:${db.turnSequenceNumber}:$startedMs",
                    remoteStartedAtMs = startedMs,
                    durationMs = turnLimitMs,
                    nowMs = nowMs
                )
            }
        }

        val mensch = input.mensch
        if (mensch != null && mensch.phase != MenschPhase.MATCH_OVER) {
            val turnLimitMs = mensch.config.turnTimeLimitMs
            val startedMs = mensch.turnStartedAtLogicalMs
            if (turnLimitMs != null && startedMs != null) {
                result[SyncedTimerKeys.MENSCH_TURN] = localAnchoredRemainingMs(
                    instanceKey = "mensch:$roomIdValue:${room.completedMatchCount}:${mensch.turnSequenceNumber}:$startedMs",
                    remoteStartedAtMs = startedMs,
                    durationMs = turnLimitMs,
                    nowMs = nowMs
                )
            }
        }

        val spy = input.spy
        val spyRound = spy?.currentRound
        if (spy != null && spyRound != null) {
            if (spy.phase == SpyRoundPhase.DISCUSSION && !spyRound.awaitingReveal) {
                val resumed = spyRound.discussionResumedAtLogicalMs
                if (resumed != null) {
                    result[SyncedTimerKeys.SPY_DISCUSSION] = localAnchoredRemainingMs(
                        instanceKey = "spy_disc:${spy.matchId}:${spyRound.roundIndex}:$resumed:${spyRound.discussionRemainingMs}",
                        remoteStartedAtMs = resumed,
                        durationMs = spyRound.discussionRemainingMs,
                        nowMs = nowMs
                    )
                } else {
                    result[SyncedTimerKeys.SPY_DISCUSSION] = spyRound.discussionRemainingMs
                }
            }
            val spyVote = spyRound.activeVote
            if ((spy.phase == SpyRoundPhase.VOTING || spy.phase == SpyRoundPhase.FINAL_VOTING) && spyVote != null) {
                val duration = (spyVote.expiresAtLogicalMs - spyVote.startedAtLogicalMs).coerceAtLeast(0L)
                result[SyncedTimerKeys.SPY_VOTE] = localAnchoredRemainingMs(
                    instanceKey = "spy_vote:${spy.matchId}:${spyRound.roundIndex}:${spyVote.voteSeq}",
                    remoteStartedAtMs = spyVote.startedAtLogicalMs,
                    durationMs = duration,
                    nowMs = nowMs
                )
            }
        }

        val cn = input.codenames
        val cnTimerMs = cn?.config?.turnTimerMs
        val cnStarted = cn?.turnPhaseStartedAtLogicalMs
        if (cn != null &&
            cnTimerMs != null &&
            cnStarted != null &&
            (cn.phase == CodenamesPhase.SPYMASTER_CLUE || cn.phase == CodenamesPhase.OPERATIVE_GUESS)
        ) {
            result[SyncedTimerKeys.CODENAMES_TURN] = localAnchoredRemainingMs(
                instanceKey = "cn:${cn.matchId}:${cn.turnCounter}:${cn.phase}:$cnStarted",
                remoteStartedAtMs = cnStarted,
                durationMs = cnTimerMs,
                nowMs = nowMs
            )
        }

        val uno = input.uno
        val unoTimerMs = uno?.config?.turnTimerMs
        if (uno != null &&
            unoTimerMs != null &&
            (uno.phase == UnoPhase.OPENING_WILD_COLOR || uno.phase == UnoPhase.PLAYING)
        ) {
            result[SyncedTimerKeys.UNO_TURN] = localAnchoredRemainingMs(
                instanceKey = "uno:${uno.matchId}:${uno.roundIndex}:${uno.turnCounter}:${uno.phase}:${uno.turnStartedAtLogicalMs}",
                remoteStartedAtMs = uno.turnStartedAtLogicalMs,
                durationMs = unoTimerMs,
                nowMs = nowMs
            )
        }

        val hk = input.haftKhabis
        val hkTimerMs = hk?.config?.turnTimerMs
        if (hk != null &&
            hkTimerMs != null &&
            (hk.phase == HaftKhabisPhase.OPENING_SUIT_PICK || hk.phase == HaftKhabisPhase.PLAYING)
        ) {
            result[SyncedTimerKeys.HAFT_KHABIS_TURN] = localAnchoredRemainingMs(
                instanceKey = "hk:${hk.matchId}:${hk.roundIndex}:${hk.turnCounter}:${hk.phase}:${hk.turnStartedAtLogicalMs}",
                remoteStartedAtMs = hk.turnStartedAtLogicalMs,
                durationMs = hkTimerMs,
                nowMs = nowMs
            )
        }

        val cb = input.chaharBarg
        val cbTimerMs = cb?.config?.turnTimerMs
        if (cb != null &&
            cbTimerMs != null &&
            (cb.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE || cb.phase == ChaharBargPhase.PLAYING)
        ) {
            val started = if (cb.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE) {
                cb.phaseStartedAtLogicalMs
            } else {
                cb.turnStartedAtLogicalMs
            }
            result[SyncedTimerKeys.CHAHAR_BARG_TURN] = localAnchoredRemainingMs(
                instanceKey = "cb:${cb.matchId}:${cb.handIndex}:${cb.currentWaveIndex}:${cb.turnCounter}:${cb.phase}:$started",
                remoteStartedAtMs = started,
                durationMs = cbTimerMs,
                nowMs = nowMs
            )
        }

        val hokm = input.hokm
        val hokmTimerMs = hokm?.config?.turnTimerMs
        if (hokm != null &&
            hokmTimerMs != null &&
            (hokm.phase == HokmPhase.TRUMP_SELECTION || hokm.phase == HokmPhase.PLAYING)
        ) {
            val started = if (hokm.phase == HokmPhase.TRUMP_SELECTION) {
                hokm.phaseStartedAtLogicalMs
            } else {
                hokm.turnStartedAtLogicalMs
            }
            result[SyncedTimerKeys.HOKM_TURN] = localAnchoredRemainingMs(
                instanceKey = "hokm:${hokm.matchId}:${hokm.handIndex}:${hokm.turnCounter}:${hokm.phase}:$started",
                remoteStartedAtMs = started,
                durationMs = hokmTimerMs,
                nowMs = nowMs
            )
        }

        val kh = input.khafashi
        val khLimitMs = kh?.config?.turnTimerMs
        val khStarted = kh?.turnStartedAtLogicalMs
        if (kh != null &&
            kh.phase == KhafashiPhase.COUNTING &&
            khLimitMs != null &&
            khStarted != null
        ) {
            result[SyncedTimerKeys.KHAFASHI_TURN] = localAnchoredRemainingMs(
                instanceKey = "kh:${kh.matchId}:${kh.completedRunsCount}:${kh.roundAttemptSeq}:${kh.currentStep}:${kh.turnSequenceNumber}:$khStarted",
                remoteStartedAtMs = khStarted,
                durationMs = khLimitMs,
                nowMs = nowMs
            )
        }

        val yg = input.yogi
        val ygLimitMs = yg?.config?.poseAdoptTimerMs
        val ygStarted = yg?.phaseStartedAtLogicalMs
        if (yg != null &&
            yg.phase == YogiPhase.POSE_ADOPT &&
            ygLimitMs != null &&
            ygStarted != null
        ) {
            result[SyncedTimerKeys.YOGI_POSE] = localAnchoredRemainingMs(
                instanceKey = "yg:${yg.matchId}:${yg.turnSequenceNumber}:$ygStarted",
                remoteStartedAtMs = ygStarted,
                durationMs = ygLimitMs,
                nowMs = nowMs
            )
        }

        val pm = input.pantomime
        val pmStarted = pm?.turnStartedAtLogicalMs
        val pmDeadline = pm?.turnDeadlineLogicalMs
        if (pm != null &&
            pm.phase == PantomimePhase.ACTING_LIVE &&
            pmStarted != null &&
            pmDeadline != null
        ) {
            val pmDurationMs = (pmDeadline - pmStarted).coerceAtLeast(0L)
            result[SyncedTimerKeys.PANTOMIME_TURN] = localAnchoredRemainingMs(
                instanceKey = "pm:${pm.matchId}:t${pm.turnNumber}:$pmStarted",
                remoteStartedAtMs = pmStarted,
                durationMs = pmDurationMs,
                nowMs = nowMs
            )
        }

        val syn = input.sherYadetNare
        val synStarted = syn?.turnStartedAtLogicalMs
        val synDeadline = syn?.turnDeadlineLogicalMs
        if (syn != null &&
            syn.phase == SherYadetNarePhase.AWAITING_ANSWER &&
            synStarted != null &&
            synDeadline != null
        ) {
            val synDurationMs = (synDeadline - synStarted).coerceAtLeast(0L)
            result[SyncedTimerKeys.SHER_YADET_NARE_TURN] = localAnchoredRemainingMs(
                instanceKey = "syn:${syn.matchId}:t${syn.turnNumber}:$synStarted",
                remoteStartedAtMs = synStarted,
                durationMs = synDurationMs,
                nowMs = nowMs
            )
        }

        val mafia = input.mafia
        if (mafia != null) {
            val mafiaTiming = mafiaPhaseTiming(mafia)
            if (mafiaTiming != null) {
                result[SyncedTimerKeys.MAFIA_PHASE] = localAnchoredRemainingMs(
                    instanceKey = mafiaTiming.instanceKey,
                    remoteStartedAtMs = mafiaTiming.startedAtMs,
                    durationMs = mafiaTiming.durationMs,
                    nowMs = nowMs
                )
            }
        }

        return result
    }

    fun driveLogicalTimeouts(
        input: SessionTimerInput,
        isLeaderWithCommittedNoOp: Boolean,
        nowMs: Long,
        isActionApplied: (ActionId) -> Boolean,
        proposeCommand: (ActionId, VersionedPayloadEnvelope) -> ProposalResult,
        onDriveUnoTimeout: (AnchoredRemainingMsFn) -> Unit = {},
        onDriveHaftKhabisTimeout: (AnchoredRemainingMsFn) -> Unit = {},
        onDriveChaharBargTimeout: (AnchoredRemainingMsFn) -> Unit = {},
        onDriveHokmTimeout: (AnchoredRemainingMsFn) -> Unit = {},
        isActionPendingOrApplied: (ActionId) -> Boolean = isActionApplied
    ) {
        if (!isLeaderWithCommittedNoOp) return
        val roomIdValue = input.activeRoomId?.value
        val room = input.roomState
        val activeVote = room?.activeVote
        if (activeVote != null && activeVote.isOpen) {
            val voteDurationMs = (activeVote.expiresAtLogicalMs - activeVote.startedAtLogicalMs).coerceAtLeast(0L)
            val voteRemaining = localAnchoredRemainingMs(
                instanceKey = "vote:$roomIdValue:${activeVote.voteId}",
                remoteStartedAtMs = activeVote.startedAtLogicalMs,
                durationMs = voteDurationMs,
                nowMs = nowMs
            )
            if (voteRemaining == 0L) {
                val timeoutActionId = ActionId("vote-timeout-$roomIdValue-${activeVote.voteId}")
                if (!isActionApplied(timeoutActionId)) {
                    val effectiveNow = maxOf(nowMs, activeVote.expiresAtLogicalMs)
                    proposeCommand(
                        timeoutActionId,
                        RoomGovernanceCodec.encodeToEnvelope(
                            RoomGovernanceCommand.ResolveEarlyTerminationTimeout(
                                voteId = activeVote.voteId,
                                nowLogicalMs = effectiveNow
                            )
                        )
                    )
                }
            }
        }

        val esm = input.esmFamil
        val round = esm?.currentRound
        if (esm != null && round != null) {
            if (esm.phase == EsmFamilRoundPhase.WRITING) {
                val limitMs = esm.config.roundTimeLimitMs
                if (limitMs != null &&
                    localAnchoredRemainingMs(
                        instanceKey = "ef_write:$roomIdValue:${room?.completedMatchCount ?: 0}:${round.roundIndex}:${round.startedAtLogicalMs}",
                        remoteStartedAtMs = round.startedAtLogicalMs,
                        durationMs = limitMs,
                        nowMs = nowMs
                    ) == 0L
                ) {
                    val expireActionId = ActionId("round-timer-$roomIdValue-m${room?.completedMatchCount ?: 0}-r${round.roundIndex}")
                    if (!isActionApplied(expireActionId)) {
                        val effectiveNow = maxOf(nowMs, round.startedAtLogicalMs + limitMs)
                        proposeCommand(
                            expireActionId,
                            EsmFamilBinaryCodec.encodeToEnvelope(
                                EsmFamilCommand.ExpireRoundTimer(
                                    roundIndex = round.roundIndex,
                                    nowLogicalMs = effectiveNow
                                )
                            )
                        )
                    }
                }
            } else if (esm.phase == EsmFamilRoundPhase.LOCKED_COLLECTING) {
                val graceDeadline = round.lockFlushDeadlineLogicalMs
                if (graceDeadline != null &&
                    localAnchoredRemainingMs(
                        instanceKey = "ef_grace:$roomIdValue:${room?.completedMatchCount ?: 0}:${round.roundIndex}:$graceDeadline",
                        remoteStartedAtMs = graceDeadline - esm.config.lockFlushGraceMs,
                        durationMs = esm.config.lockFlushGraceMs,
                        nowMs = nowMs
                    ) == 0L
                ) {
                    val graceActionId = ActionId("lock-grace-$roomIdValue-m${room?.completedMatchCount ?: 0}-r${round.roundIndex}")
                    if (!isActionApplied(graceActionId)) {
                        val effectiveNow = maxOf(nowMs, graceDeadline)
                        proposeCommand(
                            graceActionId,
                            EsmFamilBinaryCodec.encodeToEnvelope(
                                EsmFamilCommand.ExpireLockFlushGrace(
                                    roundIndex = round.roundIndex,
                                    nowLogicalMs = effectiveNow
                                )
                            )
                        )
                    }
                }
            }
        }

        val db = input.dotsAndBoxes
        if (db != null && db.phase == DotsAndBoxesPhase.PLAYING) {
            val turnLimitMs = db.config.turnTimeLimitMs
            if (turnLimitMs != null) {
                val startedMs = db.turnStartedAtLogicalMs
                val matchNo = room?.completedMatchCount ?: 0
                if (startedMs == null) {
                    val startClockActionId = ActionId("db-clock-$roomIdValue-m$matchNo")
                    if (!isActionApplied(startClockActionId)) {
                        proposeCommand(
                            startClockActionId,
                            DotsAndBoxesBinaryCodec.encodeToEnvelope(
                                DotsAndBoxesCommand.StartTurnClock(nowLogicalMs = nowMs)
                            )
                        )
                    }
                } else if (
                    localAnchoredRemainingMs(
                        instanceKey = "db:$roomIdValue:$matchNo:${db.turnSequenceNumber}:$startedMs",
                        remoteStartedAtMs = startedMs,
                        durationMs = turnLimitMs,
                        nowMs = nowMs
                    ) == 0L
                ) {
                    val expireTurnActionId = ActionId("db-timeout-$roomIdValue-m$matchNo-t${db.turnSequenceNumber}")
                    if (!isActionApplied(expireTurnActionId)) {
                        val effectiveNow = maxOf(nowMs, startedMs + turnLimitMs)
                        proposeCommand(
                            expireTurnActionId,
                            DotsAndBoxesBinaryCodec.encodeToEnvelope(
                                DotsAndBoxesCommand.ExpireTurnTimer(
                                    expectedTurnSeq = db.turnSequenceNumber,
                                    nowLogicalMs = effectiveNow
                                )
                            )
                        )
                    }
                }
            }
        }

        val mensch = input.mensch
        if (mensch != null && mensch.phase != MenschPhase.MATCH_OVER) {
            val turnLimitMs = mensch.config.turnTimeLimitMs
            if (turnLimitMs != null) {
                val startedMs = mensch.turnStartedAtLogicalMs
                val matchNo = room?.completedMatchCount ?: 0
                if (startedMs == null) {
                    val startClockActionId = ActionId("mensch-clock-$roomIdValue-m$matchNo")
                    if (!isActionApplied(startClockActionId)) {
                        proposeCommand(
                            startClockActionId,
                            MenschBinaryCodec.encodeToEnvelope(
                                MenschCommand.StartTurnClock(nowLogicalMs = nowMs)
                            )
                        )
                    }
                } else if (
                    localAnchoredRemainingMs(
                        instanceKey = "mensch:$roomIdValue:$matchNo:${mensch.turnSequenceNumber}:$startedMs",
                        remoteStartedAtMs = startedMs,
                        durationMs = turnLimitMs,
                        nowMs = nowMs
                    ) == 0L
                ) {
                    val expireTurnActionId = ActionId("mensch-timeout-$roomIdValue-m$matchNo-t${mensch.turnSequenceNumber}")
                    if (!isActionApplied(expireTurnActionId)) {
                        val effectiveNow = maxOf(nowMs, startedMs + turnLimitMs)
                        proposeCommand(
                            expireTurnActionId,
                            MenschBinaryCodec.encodeToEnvelope(
                                MenschCommand.ExpireTurnTimer(
                                    expectedTurnSeq = mensch.turnSequenceNumber,
                                    nowLogicalMs = effectiveNow
                                )
                            )
                        )
                    }
                }
            }
        }

        val spy = input.spy
        val spyRound = spy?.currentRound
        if (spy != null && spyRound != null) {
            when (spy.phase) {
                SpyRoundPhase.ROLE_REVEAL -> {
                    val graceDuration =
                        (spyRound.roleRevealGraceDeadlineLogicalMs - spyRound.roleRevealStartedAtLogicalMs)
                            .coerceAtLeast(0L)
                    if (
                        localAnchoredRemainingMs(
                            instanceKey = "spy_role:${spy.matchId}:${spyRound.roundIndex}:${spyRound.roleRevealStartedAtLogicalMs}",
                            remoteStartedAtMs = spyRound.roleRevealStartedAtLogicalMs,
                            durationMs = graceDuration,
                            nowMs = nowMs
                        ) == 0L
                    ) {
                        val actionId = ActionId("spy-role-grace-${spy.matchId}-r${spyRound.roundIndex}")
                        if (!isActionApplied(actionId)) {
                            val effectiveNow = maxOf(nowMs, spyRound.roleRevealGraceDeadlineLogicalMs)
                            proposeCommand(
                                actionId,
                                SpyBinaryCodec.encodeToEnvelope(
                                    SpyCommand.ExpireRoleRevealGrace(spyRound.roundIndex, effectiveNow)
                                )
                            )
                        }
                    }
                }
                SpyRoundPhase.DISCUSSION -> {
                    val resumedAt = spyRound.discussionResumedAtLogicalMs
                    val discExpired = if (!spyRound.awaitingReveal) {
                        if (resumedAt == null) {
                            spyRound.discussionRemainingMs <= 0L
                        } else {
                            localAnchoredRemainingMs(
                                instanceKey = "spy_disc:${spy.matchId}:${spyRound.roundIndex}:$resumedAt:${spyRound.discussionRemainingMs}",
                                remoteStartedAtMs = resumedAt,
                                durationMs = spyRound.discussionRemainingMs,
                                nowMs = nowMs
                            ) == 0L
                        }
                    } else {
                        false
                    }
                    if (discExpired) {
                        val actionId = ActionId("spy-disc-timeout-${spy.matchId}-r${spyRound.roundIndex}")
                        if (!isActionApplied(actionId)) {
                            val baseResumed = resumedAt ?: spyRound.roleRevealStartedAtLogicalMs
                            val effectiveNow = maxOf(nowMs, baseResumed + spyRound.discussionRemainingMs)
                            proposeCommand(
                                actionId,
                                SpyBinaryCodec.encodeToEnvelope(
                                    SpyCommand.ExpireDiscussionTimer(spyRound.roundIndex, effectiveNow)
                                )
                            )
                        }
                    }
                }
                SpyRoundPhase.VOTING,
                SpyRoundPhase.FINAL_VOTING -> {
                    val activeSpyVote = spyRound.activeVote
                    if (activeSpyVote != null &&
                        !spyRound.awaitingIndictmentResolution &&
                        !spyRound.awaitingReveal &&
                        localAnchoredRemainingMs(
                            instanceKey = "spy_vote:${spy.matchId}:${spyRound.roundIndex}:${activeSpyVote.voteSeq}",
                            remoteStartedAtMs = activeSpyVote.startedAtLogicalMs,
                            durationMs = (activeSpyVote.expiresAtLogicalMs - activeSpyVote.startedAtLogicalMs)
                                .coerceAtLeast(0L),
                            nowMs = nowMs
                        ) == 0L
                    ) {
                        val actionId =
                            ActionId("spy-vote-timeout-${spy.matchId}-r${spyRound.roundIndex}-v${activeSpyVote.voteSeq}")
                        if (!isActionApplied(actionId)) {
                            val effectiveNow = maxOf(nowMs, activeSpyVote.expiresAtLogicalMs)
                            proposeCommand(
                                actionId,
                                SpyBinaryCodec.encodeToEnvelope(
                                    SpyCommand.ExpireVoteTimer(
                                        spyRound.roundIndex,
                                        activeSpyVote.voteSeq,
                                        effectiveNow
                                    )
                                )
                            )
                        }
                    }
                }
                SpyRoundPhase.SPY_GUESS -> {
                    val deadline = spyRound.spyGuessDeadlineLogicalMs
                    if (!spyRound.awaitingReveal &&
                        deadline != null &&
                        localAnchoredRemainingMs(
                            instanceKey = "spy_guess:${spy.matchId}:${spyRound.roundIndex}:$deadline",
                            remoteStartedAtMs = deadline - spy.config.spyGuessDurationMs,
                            durationMs = spy.config.spyGuessDurationMs,
                            nowMs = nowMs
                        ) == 0L
                    ) {
                        val actionId = ActionId("spy-guess-timeout-${spy.matchId}-r${spyRound.roundIndex}")
                        if (!isActionApplied(actionId)) {
                            val effectiveNow = maxOf(nowMs, deadline)
                            proposeCommand(
                                actionId,
                                SpyBinaryCodec.encodeToEnvelope(
                                    SpyCommand.ExpireSpyGuessTimer(spyRound.roundIndex, effectiveNow)
                                )
                            )
                        }
                    }
                }
                else -> Unit
            }
        }

        val cn = input.codenames
        val cnTimerMs = cn?.config?.turnTimerMs
        val cnStarted = cn?.turnPhaseStartedAtLogicalMs
        if (cn != null &&
            cnTimerMs != null &&
            cnStarted != null &&
            (cn.phase == CodenamesPhase.SPYMASTER_CLUE || cn.phase == CodenamesPhase.OPERATIVE_GUESS) &&
            localAnchoredRemainingMs(
                instanceKey = "cn:${cn.matchId}:${cn.turnCounter}:${cn.phase}:$cnStarted",
                remoteStartedAtMs = cnStarted,
                durationMs = cnTimerMs,
                nowMs = nowMs
            ) == 0L
        ) {
            val effectiveNow = maxOf(nowMs, cnStarted + cnTimerMs)
            when (cn.phase) {
                CodenamesPhase.SPYMASTER_CLUE -> {
                    val actionId = ActionId("cn-clue-timeout-${cn.matchId}-t${cn.turnCounter}")
                    if (!isActionApplied(actionId)) {
                        proposeCommand(
                            actionId,
                            CodenamesBinaryCodec.encodeToEnvelope(
                                CodenamesCommand.ExpireClueTimer(cn.turnCounter, effectiveNow)
                            )
                        )
                    }
                }
                CodenamesPhase.OPERATIVE_GUESS -> {
                    if (cn.pendingRevealCardIndex == null) {
                        val actionId = ActionId("cn-guess-timeout-${cn.matchId}-t${cn.turnCounter}")
                        if (!isActionApplied(actionId)) {
                            proposeCommand(
                                actionId,
                                CodenamesBinaryCodec.encodeToEnvelope(
                                    CodenamesCommand.ExpireGuessTimer(cn.turnCounter, effectiveNow)
                                )
                            )
                        }
                    }
                }
            }
        }

        onDriveUnoTimeout(::localAnchoredRemainingMs)
        onDriveHaftKhabisTimeout(::localAnchoredRemainingMs)
        onDriveChaharBargTimeout(::localAnchoredRemainingMs)
        onDriveHokmTimeout(::localAnchoredRemainingMs)

        val kh = input.khafashi
        val khLimitMs = kh?.config?.turnTimerMs
        val khStarted = kh?.turnStartedAtLogicalMs
        if (kh != null &&
            kh.phase == KhafashiPhase.COUNTING &&
            khLimitMs != null &&
            khStarted != null &&
            localAnchoredRemainingMs(
                instanceKey = "kh:${kh.matchId}:${kh.completedRunsCount}:${kh.roundAttemptSeq}:${kh.currentStep}:${kh.turnSequenceNumber}:$khStarted",
                remoteStartedAtMs = khStarted,
                durationMs = khLimitMs,
                nowMs = nowMs
            ) == 0L
        ) {
            val actionId = ActionId(
                "kh-timeout-${kh.matchId}-r${kh.completedRunsCount}-a${kh.roundAttemptSeq}-s${kh.currentStep}-t${kh.turnSequenceNumber}"
            )
            if (!isActionApplied(actionId)) {
                val effectiveNow = maxOf(nowMs, khStarted + khLimitMs)
                proposeCommand(
                    actionId,
                    KhafashiBinaryCodec.encodeToEnvelope(
                        KhafashiCommand.ExpireStepTimer(
                            expectedStep = kh.currentStep,
                            expectedTurnSeq = kh.turnSequenceNumber,
                            nowLogicalMs = effectiveNow
                        )
                    )
                )
            }
        }

        val yg = input.yogi
        val ygLimitMs = yg?.config?.poseAdoptTimerMs
        val ygStarted = yg?.phaseStartedAtLogicalMs
        if (yg != null &&
            yg.phase == YogiPhase.POSE_ADOPT &&
            ygLimitMs != null &&
            ygStarted != null &&
            localAnchoredRemainingMs(
                instanceKey = "yg:${yg.matchId}:${yg.turnSequenceNumber}:$ygStarted",
                remoteStartedAtMs = ygStarted,
                durationMs = ygLimitMs,
                nowMs = nowMs
            ) == 0L
        ) {
            val actionId = ActionId("yg-timeout-${yg.matchId}-t${yg.turnSequenceNumber}")
            if (!isActionApplied(actionId)) {
                val effectiveNow = maxOf(nowMs, ygStarted + ygLimitMs)
                proposeCommand(
                    actionId,
                    YogiBinaryCodec.encodeToEnvelope(
                        YogiCommand.ExpirePoseTimer(
                            expectedTurnSeq = yg.turnSequenceNumber,
                            nowLogicalMs = effectiveNow
                        )
                    )
                )
            }
        }

        val pm = input.pantomime
        val pmStarted = pm?.turnStartedAtLogicalMs
        val pmDeadline = pm?.turnDeadlineLogicalMs
        if (pm != null &&
            pm.phase == PantomimePhase.ACTING_LIVE &&
            pmStarted != null &&
            pmDeadline != null
        ) {
            val pmDurationMs = (pmDeadline - pmStarted).coerceAtLeast(0L)
            if (localAnchoredRemainingMs(
                    instanceKey = "pm:${pm.matchId}:t${pm.turnNumber}:$pmStarted",
                    remoteStartedAtMs = pmStarted,
                    durationMs = pmDurationMs,
                    nowMs = nowMs
                ) == 0L
            ) {
                val actionId = ActionId("pm-timeout-${pm.matchId}-t${pm.turnNumber}")
                if (!isActionApplied(actionId)) {
                    val effectiveNow = maxOf(nowMs, pmDeadline)
                    proposeCommand(
                        actionId,
                        PantomimeBinaryCodec.encodeToEnvelope(
                            PantomimeCommand.ExpireTurnTimer(
                                expectedTurnNumber = pm.turnNumber,
                                logicalNowMs = effectiveNow
                            )
                        )
                    )
                }
            }
        }

        val syn = input.sherYadetNare
        val synStarted = syn?.turnStartedAtLogicalMs
        val synDeadline = syn?.turnDeadlineLogicalMs
        if (syn != null &&
            syn.phase == SherYadetNarePhase.AWAITING_ANSWER &&
            synStarted != null &&
            synDeadline != null
        ) {
            val synDurationMs = (synDeadline - synStarted).coerceAtLeast(0L)
            if (localAnchoredRemainingMs(
                    instanceKey = "syn:${syn.matchId}:t${syn.turnNumber}:$synStarted",
                    remoteStartedAtMs = synStarted,
                    durationMs = synDurationMs,
                    nowMs = nowMs
                ) == 0L
            ) {
                val actionId = ActionId("syn-timeout-${syn.matchId}-t${syn.turnNumber}")
                if (!isActionApplied(actionId)) {
                    val effectiveNow = maxOf(nowMs, synDeadline)
                    proposeCommand(
                        actionId,
                        SherYadetNareBinaryCodec.encodeToEnvelope(
                            SherYadetNareCommand.ExpireTurnTimer(
                                expectedTurnNumber = syn.turnNumber,
                                logicalNowMs = effectiveNow
                            )
                        )
                    )
                }
            }
        }

        val m = input.mafia
        if (m != null) {
            val mafiaTiming = mafiaPhaseTiming(m)
            if (mafiaTiming != null &&
                localAnchoredRemainingMs(
                    instanceKey = mafiaTiming.instanceKey,
                    remoteStartedAtMs = mafiaTiming.startedAtMs,
                    durationMs = mafiaTiming.durationMs,
                    nowMs = nowMs
                ) == 0L
            ) {
                val effectiveNow = maxOf(nowMs, mafiaTiming.deadlineMs)
                val (actionId, cmd) = when (m.phase) {
                    MafiaPhase.ROLE_REVEAL ->
                        ActionId("mafia-timeout-reveal-${m.matchId}") to
                            MafiaCommand.ExpireRoleRevealGrace(effectiveNow)
                    MafiaPhase.DAY_DISCUSSION ->
                        ActionId("mafia-timeout-disc-${m.matchId}-d${m.dayRound}") to
                            MafiaCommand.ExpireDiscussionTimer(m.dayRound, effectiveNow)
                    MafiaPhase.DAY_VOTING ->
                        ActionId("mafia-timeout-vote-${m.matchId}-d${m.dayRound}") to
                            MafiaCommand.FinalizeDayVoting(
                                dayRound = m.dayRound,
                                forceOnTimeout = true,
                                nowLogicalMs = effectiveNow
                            )
                    MafiaPhase.DEFENSE -> {
                        val eligible = m.eligibleAliveActivePlayerIds()
                        val actor = m.defenseSpeakerPlayerId?.takeIf { it in eligible } ?: eligible.firstOrNull()
                        if (actor != null) {
                            ActionId("mafia-timeout-defense-${m.matchId}-d${m.dayRound}") to
                                MafiaCommand.FinishDefense(
                                    actorPlayerId = actor,
                                    dayRound = m.dayRound,
                                    nowLogicalMs = effectiveNow
                                )
                        } else {
                            null
                        }
                    }
                    MafiaPhase.ELIMINATION_VOTE ->
                        ActionId("mafia-timeout-elimvote-${m.matchId}-d${m.dayRound}") to
                            MafiaCommand.FinalizeEliminationVote(
                                dayRound = m.dayRound,
                                forceOnTimeout = true,
                                nowLogicalMs = effectiveNow
                            )
                    MafiaPhase.NIGHT_ACTIONS ->
                        ActionId("mafia-timeout-night-${m.matchId}-n${m.dayRound}") to
                            MafiaCommand.ExpireNightActionsTimer(m.dayRound, effectiveNow)
                    MafiaPhase.MORNING_REPORT ->
                        ActionId("mafia-timeout-morning-${m.matchId}-r${m.dayRound}") to
                            MafiaCommand.ExpireMorningReportTimer(m.dayRound, effectiveNow)
                    else -> null
                } ?: Pair(null, null)
                if (actionId != null && cmd != null && !isActionPendingOrApplied(actionId)) {
                    proposeCommand(actionId, MafiaBinaryCodec.encodeToEnvelope(cmd))
                }
            }
        }
    }

    private data class MafiaPhaseTiming(
        val instanceKey: String,
        val startedAtMs: Long,
        val deadlineMs: Long
    ) {
        val durationMs: Long get() = (deadlineMs - startedAtMs).coerceAtLeast(0L)
    }

    private fun mafiaPhaseTiming(m: MafiaMatchState): MafiaPhaseTiming? = when (m.phase) {
        MafiaPhase.ROLE_REVEAL -> if (m.roleRevealGraceDeadlineLogicalMs > 0L) {
            MafiaPhaseTiming(
                instanceKey = "mafia_reveal:${m.matchId}:${m.roleRevealStartedAtLogicalMs}",
                startedAtMs = m.roleRevealStartedAtLogicalMs,
                deadlineMs = m.roleRevealGraceDeadlineLogicalMs
            )
        } else null
        MafiaPhase.DAY_DISCUSSION -> if (m.phaseDeadlineLogicalMs > 0L) {
            MafiaPhaseTiming(
                instanceKey = "mafia_disc:${m.matchId}:d${m.dayRound}:${m.phaseStartedAtLogicalMs}",
                startedAtMs = m.phaseStartedAtLogicalMs,
                deadlineMs = m.phaseDeadlineLogicalMs
            )
        } else null
        MafiaPhase.DAY_VOTING -> if (m.pendingDayEliminationPlayerId == null && m.phaseDeadlineLogicalMs > 0L) {
            MafiaPhaseTiming(
                instanceKey = "mafia_vote:${m.matchId}:d${m.dayRound}:${m.phaseStartedAtLogicalMs}",
                startedAtMs = m.phaseStartedAtLogicalMs,
                deadlineMs = m.phaseDeadlineLogicalMs
            )
        } else null
        MafiaPhase.DEFENSE -> if (m.phaseDeadlineLogicalMs > 0L) {
            MafiaPhaseTiming(
                instanceKey = "mafia_def:${m.matchId}:d${m.dayRound}:${m.phaseStartedAtLogicalMs}",
                startedAtMs = m.phaseStartedAtLogicalMs,
                deadlineMs = m.phaseDeadlineLogicalMs
            )
        } else null
        MafiaPhase.ELIMINATION_VOTE -> if (m.pendingDayEliminationPlayerId == null && m.phaseDeadlineLogicalMs > 0L) {
            MafiaPhaseTiming(
                instanceKey = "mafia_elimvote:${m.matchId}:d${m.dayRound}:${m.phaseStartedAtLogicalMs}",
                startedAtMs = m.phaseStartedAtLogicalMs,
                deadlineMs = m.phaseDeadlineLogicalMs
            )
        } else null
        MafiaPhase.NIGHT_ACTIONS -> if (m.phaseDeadlineLogicalMs > 0L) {
            MafiaPhaseTiming(
                instanceKey = "mafia_night:${m.matchId}:n${m.dayRound}:${m.phaseStartedAtLogicalMs}",
                startedAtMs = m.phaseStartedAtLogicalMs,
                deadlineMs = m.phaseDeadlineLogicalMs
            )
        } else null
        MafiaPhase.MORNING_REPORT -> if (m.phaseDeadlineLogicalMs > 0L) {
            MafiaPhaseTiming(
                instanceKey = "mafia_morning:${m.matchId}:r${m.dayRound}:${m.phaseStartedAtLogicalMs}",
                startedAtMs = m.phaseStartedAtLogicalMs,
                deadlineMs = m.phaseDeadlineLogicalMs
            )
        } else null
        else -> null
    }

    fun reset() {
        anchoredTimerStartClockMs.clear()
    }

    private companion object {
        const val MAX_ANCHORED_ENTRIES = 48
        const val SKEW_TOLERANCE_MS = 250L
        const val EARLY_TERMINATION_COOLDOWN_MS = 30_000L
    }
}
