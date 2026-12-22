package com.example.session.games.lifecycle

import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.chaharbarg.ChaharBargBinaryCodec
import com.example.game.chaharbarg.ChaharBargBotAi
import com.example.game.chaharbarg.ChaharBargCommand
import com.example.game.chaharbarg.ChaharBargDealGenerator
import com.example.game.chaharbarg.ChaharBargLocalCardEntry
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.core.HiddenStateSealerHook
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.governance.RoomPhase
import com.example.raft.core.ProposalResult
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import com.example.session.games.SessionBotCoordinator

/**
 * Actor-confined lifecycle driver for ChaharBarg (Pasoor) HPKE dealing, delayed wave deals,
 * non-leader local-hand opening/caching, dealer-backed turn timeouts, bot turns, and bot emotes.
 *
 * Introduces no threads, dispatchers, or coroutine scopes. Must be invoked strictly
 * from the owning actor thread of `LiveSessionRuntimeController`.
 */
internal class ChaharBargLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchHandKey: String? = null
    private var lastObservedWaveKey: String? = null
    private var lastObservedTurnCounter: Int = -1
    private var lastObservedCapturedTotal: Int = 0
    private var lastMoveWasCapture: Boolean = false
    private var pendingWaveDealKey: String? = null
    private var pendingWaveDealReadyAtMs: Long = 0L

    private val proposedDealActionIds = HashSet<ActionId>()
    private val dealerSecretEntries =
        LinkedHashMap<String, MutableMap<DeckSlotRef, SecretCardSlotEntry>>()
    private var cachedLocalHandKey: String? = null
    private var cachedLocalHand: List<ChaharBargLocalCardEntry> = emptyList()

    fun localHand(): List<ChaharBargLocalCardEntry> = cachedLocalHand

    fun hasDealerSecrets(): Boolean = dealerSecretEntries.isNotEmpty()

    fun pendingWaveDealReadyAtMs(): Long = pendingWaveDealReadyAtMs

    fun openAndCacheLocalHand(
        roomId: RoomId,
        matchState: ChaharBargMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<List<ChaharBargLocalCardEntry>> = ChaharBargDealGenerator.openLocalHand(
        roomId = roomId,
        matchState = matchState,
        localPlayerId = localPlayerId,
        localHpkeKeyPair = localHpkeKeyPair,
        sealerHook = sealerHook
    ).map { opened ->
        cachedLocalHand = opened.cards
        opened.cards
    }

    fun resolveOrOpenLocalCard(
        roomId: RoomId,
        matchState: ChaharBargMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook,
        slotRef: DeckSlotRef
    ): ChaharBargLocalCardEntry? {
        cachedLocalHand.firstOrNull { it.slotRef == slotRef }?.let { return it }
        val opened = openAndCacheLocalHand(
            roomId = roomId,
            matchState = matchState,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = sealerHook
        ).getOrNull() ?: return null
        return opened.firstOrNull { it.slotRef == slotRef }
    }

    fun driveTurnTimeout(
        roomId: RoomId?,
        cb: ChaharBargMatchState?,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook,
        isLeaderWithCommittedNoOp: Boolean,
        nowMs: Long,
        localAnchoredRemainingMs: (
            instanceKey: String,
            remoteStartedAtMs: Long,
            durationMs: Long,
            nowMs: Long
        ) -> Long,
        isActionPendingOrApplied: (ActionId) -> Boolean,
        proposeCommand: (ActionId, VersionedPayloadEnvelope) -> ProposalResult
    ) {
        if (!isLeaderWithCommittedNoOp) return
        val cbTimerMs = cb?.config?.turnTimerMs ?: return
        if (roomId == null ||
            cb.dealerPlayerId != localPlayerId ||
            (cb.phase != ChaharBargPhase.WAVE_ROUBAZ_EXPOSE && cb.phase != ChaharBargPhase.PLAYING)
        ) {
            return
        }

        val startedAt = if (cb.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE) {
            cb.phaseStartedAtLogicalMs
        } else {
            cb.turnStartedAtLogicalMs
        }
        if (localAnchoredRemainingMs(
                "cb:${cb.matchId}:${cb.handIndex}:${cb.currentWaveIndex}:${cb.turnCounter}:${cb.phase}:$startedAt",
                startedAt,
                cbTimerMs,
                nowMs
            ) != 0L
        ) {
            return
        }

        val actionId = ActionId(
            "cb-timeout-${cb.matchId}-h${cb.handIndex}-w${cb.currentWaveIndex}-t${cb.turnCounter}"
        )
        if (isActionPendingOrApplied(actionId)) return

        val entries = loadOrOpenDealerEntries(
            roomId = roomId,
            cb = cb,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = sealerHook
        ) ?: return

        val effectiveNow = maxOf(nowMs, startedAt + cbTimerMs)
        ChaharBargDealGenerator.buildAutoTimeoutCommand(
            matchState = cb,
            entriesBySlotRef = entries,
            nowLogicalMs = effectiveNow
        ).onSuccess { timeoutCmd ->
            proposeCommand(actionId, ChaharBargBinaryCodec.encodeToEnvelope(timeoutCmd))
        }
    }

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        state: ChaharBargMatchState?,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        verifiedHpkePublicKeys: Map<PlayerId, HpkePublicKey>,
        sealerHook: HiddenStateSealerHook,
        securityRandom: SecurityRandom,
        isLeader: Boolean,
        isLeaderWithCommittedNoOp: Boolean,
        nowMs: Long,
        isActionPendingOrApplied: (ActionId) -> Boolean,
        proposeCommand: (ActionId, VersionedPayloadEnvelope) -> ProposalResult,
        enqueueCommand: (ActionId, VersionedPayloadEnvelope) -> Unit,
        onErrorFa: (String) -> Unit,
        onBotEmoteEvent: (
            eventKey: String,
            botPlayerId: PlayerId,
            candidateEmoteIds: List<String>,
            nowMs: Long
        ) -> Unit
    ) {
        if (state == null || roomPhase != RoomPhase.IN_MATCH) {
            clearSecrets()
            return
        }

        // ۱. توزیع اولیه دست ۵۲ برگی مهروموم‌شده HPKE در آغاز هر دست توسط رهبر فنی
        if (state.phase == ChaharBargPhase.HAND_DEAL_PENDING && isLeaderWithCommittedNoOp) {
            val activeIds = state.activePlayerIds
            val allKeysVerified = activeIds.isNotEmpty() && activeIds.all { it in verifiedHpkePublicKeys }
            val dealActionId = ActionId("cb-deal-${state.matchId}-h${state.handIndex}")
            if (allKeysVerified &&
                dealActionId !in proposedDealActionIds &&
                !isActionPendingOrApplied(dealActionId)
            ) {
                val starter = state.startingPlayerId ?: state.seatOrder.firstOrNull() ?: localPlayerId
                ChaharBargDealGenerator.generateAndSealHandDeal(
                    roomId = roomId,
                    matchId = state.matchId,
                    handIndex = state.handIndex,
                    seatOrder = state.seatOrder,
                    dealerPlayerId = localPlayerId,
                    startingPlayerId = starter,
                    verifiedHpkeKeys = verifiedHpkePublicKeys,
                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs),
                    sealerHook = sealerHook,
                    random = securityRandom
                ).onSuccess { generated ->
                    val res = proposeCommand(
                        dealActionId,
                        ChaharBargBinaryCodec.encodeToEnvelope(generated.command)
                    )
                    if (res is ProposalResult.Accepted || res is ProposalResult.DuplicateActionId) {
                        proposedDealActionIds += dealActionId
                        dealerSecretEntries["${state.matchId}:h${state.handIndex}"] =
                            generated.dealerBundle.entries.associateBy { it.slotRef }.toMutableMap()
                    }
                }.onFailure { err ->
                    onErrorFa("خطا در آماده‌سازی رمزنگاری «چهاربرگ»: ${err.message}")
                }
            }
        }

        // ۲. گشودن محلی کارت‌های دست بازیکن فقط در RAM با کلید خصوصی HPKE دستگاه خودی (همه همتایان، نه فقط رهبر)
        if (state.phase in setOf(ChaharBargPhase.WAVE_ROUBAZ_EXPOSE, ChaharBargPhase.PLAYING) &&
            localPlayerId in state.activePlayerIds
        ) {
            val mySlotRefs = state.handSlotRefsByPlayer[localPlayerId].orEmpty()
            val handKey = buildString {
                append(state.matchId).append(":h").append(state.handIndex)
                append(":w").append(state.currentWaveIndex)
                append(":i").append(localPlayerId in state.sealedInitialHandsByPlayer)
                append(":wd").append(state.waveDeliveries.size)
                append(":s")
                mySlotRefs.forEach { ref ->
                    append(ref.deckEpoch).append('.').append(ref.slotIndex).append(',')
                }
            }
            if (cachedLocalHandKey != handKey) {
                ChaharBargDealGenerator.openLocalHand(
                    roomId = roomId,
                    matchState = state,
                    localPlayerId = localPlayerId,
                    localHpkeKeyPair = localHpkeKeyPair,
                    sealerHook = sealerHook
                ).onSuccess { view ->
                    cachedLocalHandKey = handKey
                    cachedLocalHand = view.cards
                }
            }
        } else {
            cachedLocalHand = emptyList()
            cachedLocalHandKey = null
            if (state.phase == ChaharBargPhase.MATCH_FINISHED) {
                dealerSecretEntries.clear()
            }
        }

        // ۳. لغو ایمن در صورت خروج پیش از موعد پخش‌کننده
        if (state.dealerUnavailable &&
            state.phase != ChaharBargPhase.MATCH_FINISHED &&
            isLeader
        ) {
            val cancelId = ActionId("cb-cancel-dealer-${state.matchId}-h${state.handIndex}")
            if (!isActionPendingOrApplied(cancelId)) {
                proposeCommand(
                    cancelId,
                    ChaharBargBinaryCodec.encodeToEnvelope(
                        ChaharBargCommand.CancelHandDealerUnavailable(
                            handIndex = state.handIndex,
                            nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                        )
                    )
                )
            }
            return
        }

        // ۴. پخش مهروموم‌شده موج بعدی پس از اتمام انیمیشن حرکت/جمع نوبت قبلی
        val matchHandKey = "${state.matchId}:h${state.handIndex}"
        val waveKey = "${state.matchId}:h${state.handIndex}:w${state.currentWaveIndex}"
        val capturedTotal = state.capturedCardsByScorer.values.sumOf { it.size }
        if (lastObservedMatchHandKey != matchHandKey) {
            lastObservedMatchHandKey = matchHandKey
            lastObservedWaveKey = null
            lastObservedTurnCounter = state.turnCounter
            lastObservedCapturedTotal = capturedTotal
            lastMoveWasCapture = false
            botCoordinator.clearScheduledTurn()
            pendingWaveDealKey = null
        } else if (state.turnCounter != lastObservedTurnCounter) {
            lastMoveWasCapture = capturedTotal > lastObservedCapturedTotal
            lastObservedCapturedTotal = capturedTotal
            lastObservedTurnCounter = state.turnCounter
            val sur = state.lastSurEvent
            if (sur != null && sur.turnCounter == state.turnCounter) {
                val bots = state.seatOrder.filter { BotPlayerCatalog.isBotPlayerId(it) }
                val chosenBot = sur.playerId.takeIf { BotPlayerCatalog.isBotPlayerId(it) } ?: bots.firstOrNull()
                if (chosenBot != null) {
                    val emotes = if (chosenBot == sur.playerId) listOf("cool", "fire") else listOf("wow", "clap")
                    onBotEmoteEvent(
                        "cb-sur:${state.matchId}:h${state.handIndex}:w${sur.waveIndex}:t${sur.turnCounter}",
                        chosenBot,
                        emotes,
                        nowMs
                    )
                }
            }
        }

        if (state.phase == ChaharBargPhase.WAVE_DEAL_PENDING && state.dealerPlayerId == localPlayerId) {
            val wavePendingKey = "deal-wait:$matchHandKey:w${state.currentWaveIndex + 1}"
            if (pendingWaveDealKey != wavePendingKey) {
                pendingWaveDealKey = wavePendingKey
                val postPlayGap = CardGameBotPacing.delayAfterMoveMs(
                    speed = botCoordinator.currentAnimationSpeed(),
                    isWaveOpening = false,
                    previousMoveWasCapture = lastMoveWasCapture
                )
                pendingWaveDealReadyAtMs = nowMs + postPlayGap
                lastMoveWasCapture = false
            }
            if (nowMs >= pendingWaveDealReadyAtMs) {
                val entriesBySlotRef = loadOrOpenDealerEntries(
                    roomId = roomId,
                    cb = state,
                    localPlayerId = localPlayerId,
                    localHpkeKeyPair = localHpkeKeyPair,
                    sealerHook = sealerHook
                ) ?: return

                val nextWave = state.currentWaveIndex + 1
                val waveActionId = ActionId("cb-wave-${state.matchId}-h${state.handIndex}-w$nextWave")
                if (!isActionPendingOrApplied(waveActionId)) {
                    ChaharBargDealGenerator.sealNextWaveDeal(
                        roomId = roomId,
                        matchState = state,
                        entriesBySlotRef = entriesBySlotRef,
                        verifiedHpkeKeys = verifiedHpkePublicKeys,
                        nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs),
                        sealerHook = sealerHook
                    ).onSuccess { cmd ->
                        enqueueCommand(waveActionId, ChaharBargBinaryCodec.encodeToEnvelope(cmd))
                    }.onFailure { err ->
                        onErrorFa("خطا در پخش موج $nextWave چهاربرگ: ${err.message}")
                    }
                }
            }
        } else {
            pendingWaveDealKey = null
        }

        // ۵. اجرای خودکار نوبت ربات‌های هوشمند با همگام‌سازی کامل پس از پخش و جمع کارت‌ها
        if (isLeaderWithCommittedNoOp &&
            state.dealerPlayerId == localPlayerId &&
            (state.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE || state.phase == ChaharBargPhase.PLAYING)
        ) {
            val entriesBySlotRef = loadOrOpenDealerEntries(
                roomId = roomId,
                cb = state,
                localPlayerId = localPlayerId,
                localHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ) ?: return

            val isWaveOpening = lastObservedWaveKey != waveKey

            when (state.phase) {
                ChaharBargPhase.WAVE_ROUBAZ_EXPOSE -> {
                    val pendingBotId = state.activePlayerIds
                        .filter { BotPlayerCatalog.isBotPlayerId(it) && it !in state.roubazExposedCardsByPlayer.keys }
                        .minByOrNull { it.value }
                    if (pendingBotId != null) {
                        val turnKey = "roubaz:${state.matchId}:h${state.handIndex}:w${state.currentWaveIndex}:${pendingBotId.value}"
                        if (botCoordinator.isTurnReady(turnKey, nowMs) {
                                val roubazDelay = CardGameBotPacing.delayAfterMoveMs(
                                    speed = botCoordinator.currentAnimationSpeed(),
                                    isWaveOpening = isWaveOpening,
                                    previousMoveWasCapture = false
                                )
                                lastObservedWaveKey = waveKey
                                roubazDelay
                            }
                        ) {
                            val botEntries = state.handSlotRefsByPlayer[pendingBotId].orEmpty().mapNotNull { slotRef ->
                                entriesBySlotRef[slotRef]?.toChaharBargLocalCardEntry()
                            }
                            val chosen = ChaharBargBotAi.chooseRoubazSlot(
                                handEntries = botEntries,
                                difficulty = botCoordinator.currentBotDifficulty()
                            )
                            if (chosen != null) {
                                val actionId = ActionId(
                                    "cb-bot-roubaz-${state.matchId}-h${state.handIndex}-w${state.currentWaveIndex}-${pendingBotId.value}"
                                )
                                if (!isActionPendingOrApplied(actionId)) {
                                    val cmd = ChaharBargCommand.ExposeRoubazCard(
                                        playerId = pendingBotId,
                                        waveIndex = state.currentWaveIndex,
                                        entry = chosen.toSecretEntry(),
                                        nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                                    )
                                    enqueueCommand(actionId, ChaharBargBinaryCodec.encodeToEnvelope(cmd))
                                }
                            }
                        }
                    } else {
                        lastObservedWaveKey = waveKey
                        botCoordinator.clearScheduledTurn()
                    }
                }
                ChaharBargPhase.PLAYING -> {
                    val turnBotId = state.currentTurnPlayerId?.takeIf { BotPlayerCatalog.isBotPlayerId(it) }
                    if (turnBotId != null) {
                        val turnKey = "play:${state.matchId}:h${state.handIndex}:w${state.currentWaveIndex}:t${state.turnCounter}:${turnBotId.value}"
                        if (botCoordinator.isTurnReady(turnKey, nowMs) {
                                val playDelay = CardGameBotPacing.delayAfterMoveMs(
                                    speed = botCoordinator.currentAnimationSpeed(),
                                    isWaveOpening = isWaveOpening,
                                    previousMoveWasCapture = lastMoveWasCapture
                                )
                                lastObservedWaveKey = waveKey
                                lastMoveWasCapture = false
                                playDelay
                            }
                        ) {
                            val botEntries = state.handSlotRefsByPlayer[turnBotId].orEmpty().mapNotNull { slotRef ->
                                entriesBySlotRef[slotRef]?.toChaharBargLocalCardEntry()
                            }
                            val decision = ChaharBargBotAi.choosePlayMove(
                                matchState = state,
                                handEntries = botEntries,
                                difficulty = botCoordinator.currentBotDifficulty()
                            )
                            if (decision != null) {
                                val actionId = ActionId(
                                    "cb-bot-play-${state.matchId}-h${state.handIndex}-w${state.currentWaveIndex}-t${state.turnCounter}-${turnBotId.value}"
                                )
                                if (!isActionPendingOrApplied(actionId)) {
                                    val cmd = ChaharBargCommand.PlayCard(
                                        playerId = turnBotId,
                                        entry = decision.cardEntry.toSecretEntry(),
                                        capturedTableSlotRefs = decision.captureTableSlotRefs,
                                        nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                                    )
                                    enqueueCommand(actionId, ChaharBargBinaryCodec.encodeToEnvelope(cmd))
                                }
                            }
                        }
                    } else {
                        lastObservedWaveKey = waveKey
                        lastMoveWasCapture = false
                        botCoordinator.clearScheduledTurn()
                    }
                }
            }
        } else {
            botCoordinator.clearScheduledTurn()
        }
    }

    private fun loadOrOpenDealerEntries(
        roomId: RoomId,
        cb: ChaharBargMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): MutableMap<DeckSlotRef, SecretCardSlotEntry>? {
        val bundleKey = "${cb.matchId}:h${cb.handIndex}"
        return dealerSecretEntries[bundleKey]
            ?: ChaharBargDealGenerator.openDealerSlotEntries(
                roomId = roomId,
                matchState = cb,
                dealerPlayerId = localPlayerId,
                dealerHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrNull()?.toMutableMap()?.also {
                dealerSecretEntries[bundleKey] = it
            }
    }

    private fun SecretCardSlotEntry.toChaharBargLocalCardEntry(): ChaharBargLocalCardEntry =
        ChaharBargLocalCardEntry(
            slotRef = slotRef,
            card = StandardPlayingCard.fromCode(cardCode),
            salt = salt
        )

    fun clearSecrets() {
        cachedLocalHand = emptyList()
        cachedLocalHandKey = null
        dealerSecretEntries.clear()
    }

    fun reset() {
        lastObservedMatchHandKey = null
        lastObservedWaveKey = null
        lastObservedTurnCounter = -1
        lastObservedCapturedTotal = 0
        lastMoveWasCapture = false
        pendingWaveDealKey = null
        pendingWaveDealReadyAtMs = 0L
        cachedLocalHand = emptyList()
        cachedLocalHandKey = null
    }
}
