package com.example.session.games.lifecycle

import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.core.HiddenStateSealerHook
import com.example.game.uno.UnoBinaryCodec
import com.example.game.uno.UnoBotAction
import com.example.game.uno.UnoBotAi
import com.example.game.uno.UnoCard
import com.example.game.uno.UnoCommand
import com.example.game.uno.UnoDealGenerator
import com.example.game.uno.UnoFlipSide
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoPhase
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
 * Actor-confined lifecycle driver for Uno HPKE dealing, local-hand opening/caching,
 * dealer fulfillment (draws, reshuffles, 7-0 hand transfers, WD4 challenges, round reveal),
 * turn timeouts, bot turns, and bot emote triggers.
 *
 * Introduces no threads, dispatchers, or coroutine scopes. Must be invoked strictly
 * from the owning actor thread of `LiveSessionRuntimeController`.
 */
internal class UnoLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedRoundKey: String? = null
    private var lastObservedTurnCounter: Int = -1
    private var lastObservedDrawDeliveriesCount: Int = 0
    private var lastMoveWasHeavy: Boolean = false

    private val proposedDealActionIds = HashSet<ActionId>()
    private val dealerSecretEntries =
        LinkedHashMap<String, MutableMap<DeckSlotRef, SecretCardSlotEntry>>()
    private var cachedLocalHandKey: String? = null
    private var cachedLocalHand: List<UnoLocalCardEntry> = emptyList()

    fun localHand(): List<UnoLocalCardEntry> = cachedLocalHand

    fun hasDealerSecrets(): Boolean = dealerSecretEntries.isNotEmpty()

    fun openAndCacheLocalHand(
        roomId: RoomId,
        matchState: UnoMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<List<UnoLocalCardEntry>> = UnoDealGenerator.openLocalHand(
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
        matchState: UnoMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook,
        slotRef: DeckSlotRef
    ): UnoLocalCardEntry? {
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
        uno: UnoMatchState?,
        isLeaderWithCommittedNoOp: Boolean,
        nowMs: Long,
        localAnchoredRemainingMs: (
            instanceKey: String,
            remoteStartedAtMs: Long,
            durationMs: Long,
            nowMs: Long
        ) -> Long,
        isActionApplied: (ActionId) -> Boolean,
        proposeCommand: (ActionId, VersionedPayloadEnvelope) -> ProposalResult
    ) {
        if (!isLeaderWithCommittedNoOp) return
        val timerMs = uno?.config?.turnTimerMs ?: return
        if ((uno.phase == UnoPhase.OPENING_WILD_COLOR || uno.phase == UnoPhase.PLAYING) &&
            uno.pendingDrawRequest == null &&
            uno.pendingHandTransfer == null &&
            uno.pendingWildDrawFourChallenge?.challengeRequested != true &&
            localAnchoredRemainingMs(
                "uno:${uno.matchId}:${uno.roundIndex}:${uno.turnCounter}:${uno.phase}:${uno.turnStartedAtLogicalMs}",
                uno.turnStartedAtLogicalMs,
                timerMs,
                nowMs
            ) == 0L
        ) {
            val actionId = ActionId("uno-timeout-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}")
            if (!isActionApplied(actionId)) {
                val effectiveNow = maxOf(nowMs, uno.turnStartedAtLogicalMs + timerMs)
                proposeCommand(
                    actionId,
                    UnoBinaryCodec.encodeToEnvelope(
                        UnoCommand.ExpireTurnTimer(
                            expectedTurnCounter = uno.turnCounter,
                            nowLogicalMs = effectiveNow
                        )
                    )
                )
            }
        }
    }

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        state: UnoMatchState?,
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

        // ۱. توزیع اولیه دسته‌کارت مهروموم‌شده HPKE در آغاز هر راند توسط رهبر فنی
        if (state.phase == UnoPhase.DEALING_PENDING && isLeaderWithCommittedNoOp) {
            val activeIds = state.activePlayerIds
            val allKeysVerified = activeIds.isNotEmpty() && activeIds.all { it in verifiedHpkePublicKeys }
            val dealActionId = ActionId("uno-deal-${state.matchId}-r${state.roundIndex}")
            if (allKeysVerified &&
                dealActionId !in proposedDealActionIds &&
                !isActionPendingOrApplied(dealActionId)
            ) {
                UnoDealGenerator.generateAndSealRoundDeal(
                    roomId = roomId,
                    matchId = state.matchId,
                    roundIndex = state.roundIndex,
                    seatOrder = state.seatOrder,
                    dealerPlayerId = localPlayerId,
                    verifiedHpkeKeys = verifiedHpkePublicKeys,
                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs),
                    sealerHook = sealerHook,
                    random = securityRandom,
                    mode = state.config.mode
                ).onSuccess { generated ->
                    val res = proposeCommand(
                        dealActionId,
                        UnoBinaryCodec.encodeToEnvelope(generated.command)
                    )
                    if (res is ProposalResult.Accepted || res is ProposalResult.DuplicateActionId) {
                        proposedDealActionIds += dealActionId
                        dealerSecretEntries["${state.matchId}:r${state.roundIndex}"] =
                            generated.dealerBundle.entries.associateBy { it.slotRef }.toMutableMap()
                    }
                }.onFailure { err ->
                    onErrorFa("خطا در آماده‌سازی رمزنگاری «اونو»: ${err.message}")
                }
            }
        }

        // ۲. گشودن محلی کارت‌های دست بازیکن فقط در RAM با کلید خصوصی HPKE دستگاه خودی (همه همتایان، نه فقط رهبر)
        if (state.phase in setOf(UnoPhase.OPENING_WILD_COLOR, UnoPhase.PLAYING) &&
            localPlayerId in state.activePlayerIds
        ) {
            val mySlotRefs = state.handSlotRefsByPlayer[localPlayerId].orEmpty()
            val handKey = buildString {
                append(state.matchId).append(":r").append(state.roundIndex)
                append(":side").append(state.activeFlipSide.wireCode)
                append(":i").append(localPlayerId in state.sealedInitialHandsByPlayer)
                append(":d").append(state.drawDeliveries.size)
                append(":t").append(state.transferDeliveries.size)
                append(":s")
                mySlotRefs.forEach { ref ->
                    append(ref.deckEpoch).append('.').append(ref.slotIndex).append(',')
                }
            }
            if (cachedLocalHandKey != handKey) {
                UnoDealGenerator.openLocalHand(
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
            if (state.phase == UnoPhase.MATCH_FINISHED) {
                dealerSecretEntries.clear()
            }
        }

        // ۳. لغو ایمن در صورت خروج پیش از موعد پخش‌کننده
        if (state.dealerUnavailable &&
            state.phase != UnoPhase.MATCH_FINISHED &&
            isLeader
        ) {
            val cancelId = ActionId("uno-cancel-dealer-${state.matchId}-r${state.roundIndex}")
            if (!isActionPendingOrApplied(cancelId)) {
                proposeCommand(
                    cancelId,
                    UnoBinaryCodec.encodeToEnvelope(
                        UnoCommand.CancelRoundDealerUnavailable(
                            roundIndex = state.roundIndex,
                            nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                        )
                    )
                )
            }
            return
        }

        // ۴. عملیات رمزنگاری پخش‌کننده (کشیدن، بازبُر زدن، تبادل ۷-۰، چالش +۴، و افشای پایان راند)
        if (state.dealerPlayerId == localPlayerId) {
            driveDealerFulfillment(
                roomId = roomId,
                uno = state,
                localPlayerId = localPlayerId,
                localHpkeKeyPair = localHpkeKeyPair,
                verifiedHpkePublicKeys = verifiedHpkePublicKeys,
                sealerHook = sealerHook,
                securityRandom = securityRandom,
                nowMs = nowMs,
                isActionPendingOrApplied = isActionPendingOrApplied,
                enqueueCommand = enqueueCommand,
                onErrorFa = onErrorFa
            )
        }

        // ۵. اجرای خودکار نوبت ربات‌های اونو با هماهنگی کامل سرعت انیمیشن‌ها
        driveBots(
            roomId = roomId,
            uno = state,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = sealerHook,
            isLeaderWithCommittedNoOp = isLeaderWithCommittedNoOp,
            nowMs = nowMs,
            isActionPendingOrApplied = isActionPendingOrApplied,
            enqueueCommand = enqueueCommand,
            onBotEmoteEvent = onBotEmoteEvent
        )
    }

    private fun driveDealerFulfillment(
        roomId: RoomId,
        uno: UnoMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        verifiedHpkePublicKeys: Map<PlayerId, HpkePublicKey>,
        sealerHook: HiddenStateSealerHook,
        securityRandom: SecurityRandom,
        nowMs: Long,
        isActionPendingOrApplied: (ActionId) -> Boolean,
        enqueueCommand: (ActionId, VersionedPayloadEnvelope) -> Unit,
        onErrorFa: (String) -> Unit
    ) {
        val needsTransfer = uno.pendingHandTransfer != null
        val needsDraw = uno.pendingDrawRequest != null
        val needsWd4 = uno.pendingWildDrawFourChallenge?.challengeRequested == true &&
            uno.pendingDrawRequest == null &&
            uno.pendingHandTransfer == null
        val needsReveal = uno.phase == UnoPhase.ROUND_REVEAL_PENDING

        if (!needsTransfer && !needsDraw && !needsWd4 && !needsReveal) return

        val entriesBySlotRef = loadOrOpenDealerEntries(
            roomId = roomId,
            uno = uno,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = sealerHook
        ) ?: return

        val eventTime = maxOf(uno.lastEventLogicalMs + 1L, nowMs)
        val pendingTransfer = uno.pendingHandTransfer
        val pendingDraw = uno.pendingDrawRequest
        val challenge = uno.pendingWildDrawFourChallenge
        if (pendingTransfer != null) {
            val transferActionId = ActionId(
                "uno-transfer-${uno.matchId}-r${uno.roundIndex}-t${pendingTransfer.transferSeq}"
            )
            if (!isActionPendingOrApplied(transferActionId)) {
                UnoDealGenerator.fulfillPendingHandTransfer(
                    roomId = roomId,
                    matchState = uno,
                    entriesBySlotRef = entriesBySlotRef,
                    verifiedHpkeKeys = verifiedHpkePublicKeys,
                    nowLogicalMs = eventTime,
                    sealerHook = sealerHook
                ).onSuccess { cmd ->
                    enqueueCommand(transferActionId, UnoBinaryCodec.encodeToEnvelope(cmd))
                }.onFailure { err ->
                    onErrorFa("خطا در ارسال دست تعویض‌شده ۷-۰: ${err.message}")
                }
            }
        } else if (pendingDraw != null) {
            val epoch = uno.currentEpoch ?: return
            if (UnoDealGenerator.needsReshuffleForPendingDraw(uno, entriesBySlotRef)) {
                val reshuffleActionId = ActionId(
                    "uno-reshuffle-${uno.matchId}-r${uno.roundIndex}-e${epoch.deckEpoch + 1}"
                )
                if (!isActionPendingOrApplied(reshuffleActionId)) {
                    UnoDealGenerator.prepareDeckReshuffle(
                        roomId = roomId,
                        matchState = uno,
                        entriesBySlotRef = entriesBySlotRef,
                        dealerPlayerId = localPlayerId,
                        verifiedHpkeKeys = verifiedHpkePublicKeys,
                        nowLogicalMs = eventTime,
                        sealerHook = sealerHook,
                        random = securityRandom
                    ).onSuccess { reshuffled ->
                        reshuffled.dealerBundle.entries.forEach { entry ->
                            entriesBySlotRef[entry.slotRef] = entry
                        }
                        enqueueCommand(
                            reshuffleActionId,
                            UnoBinaryCodec.encodeToEnvelope(reshuffled.command)
                        )
                    }.onFailure { err ->
                        onErrorFa("خطا در بُر زدن مجدد دسته اونو: ${err.message}")
                    }
                }
            } else {
                val drawActionId = ActionId(
                    "uno-draw-fulfill-${uno.matchId}-r${uno.roundIndex}-d${pendingDraw.drawSeq}"
                )
                if (!isActionPendingOrApplied(drawActionId)) {
                    UnoDealGenerator.fulfillPendingDraw(
                        roomId = roomId,
                        matchState = uno,
                        entriesBySlotRef = entriesBySlotRef,
                        verifiedHpkeKeys = verifiedHpkePublicKeys,
                        nowLogicalMs = eventTime,
                        sealerHook = sealerHook
                    ).onSuccess { cmd ->
                        enqueueCommand(drawActionId, UnoBinaryCodec.encodeToEnvelope(cmd))
                    }.onFailure { err ->
                        onErrorFa("خطا در ارسال رمزنگاری‌شده کارت: ${err.message}")
                    }
                }
            }
        } else if (challenge != null && challenge.challengeRequested) {
            val wd4ActionId = ActionId(
                "uno-wd4-resolve-${uno.matchId}-r${uno.roundIndex}-c${challenge.challengeSeq}"
            )
            if (!isActionPendingOrApplied(wd4ActionId)) {
                UnoDealGenerator.resolveWildDrawFourChallenge(
                    matchState = uno,
                    entriesBySlotRef = entriesBySlotRef,
                    nowLogicalMs = eventTime
                ).onSuccess { cmd ->
                    enqueueCommand(wd4ActionId, UnoBinaryCodec.encodeToEnvelope(cmd))
                }.onFailure { err ->
                    onErrorFa("خطا در راستی‌آزمایی چالش +۴: ${err.message}")
                }
            }
        } else if (uno.phase == UnoPhase.ROUND_REVEAL_PENDING) {
            val revealActionId = ActionId("uno-reveal-${uno.matchId}-r${uno.roundIndex}")
            if (!isActionPendingOrApplied(revealActionId)) {
                UnoDealGenerator.buildRoundRevealCommand(
                    matchState = uno,
                    entriesBySlotRef = entriesBySlotRef,
                    nowLogicalMs = eventTime
                ).onSuccess { cmd ->
                    enqueueCommand(revealActionId, UnoBinaryCodec.encodeToEnvelope(cmd))
                }.onFailure { err ->
                    onErrorFa("خطا در افشای پایان راند اونو: ${err.message}")
                }
            }
        }
    }

    private fun driveBots(
        roomId: RoomId,
        uno: UnoMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook,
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
        val roundKey = "${uno.matchId}:r${uno.roundIndex}"
        val isRoundOpening = lastObservedRoundKey != roundKey
        if (isRoundOpening) {
            lastObservedTurnCounter = uno.turnCounter
            lastObservedDrawDeliveriesCount = uno.drawDeliveries.size
            lastMoveWasHeavy = false
            botCoordinator.clearScheduledTurn()
        } else if (uno.turnCounter != lastObservedTurnCounter ||
            uno.drawDeliveries.size != lastObservedDrawDeliveriesCount
        ) {
            lastMoveWasHeavy = uno.pendingDrawCount > 0 ||
                uno.drawDeliveries.size > lastObservedDrawDeliveriesCount ||
                uno.pendingWildDrawFourChallenge != null
            lastObservedTurnCounter = uno.turnCounter
            lastObservedDrawDeliveriesCount = uno.drawDeliveries.size
            if (uno.pendingDrawCount >= 2 || uno.unoCalledPlayers.isNotEmpty()) {
                val reactionKey = "uno-emote:$roundKey:t${uno.turnCounter}:d${uno.pendingDrawCount}:u${uno.unoCalledPlayers.size}"
                val candidateBots = uno.seatOrder.filter { BotPlayerCatalog.isBotPlayerId(it) }
                val chosenBot = uno.unoCalledPlayers.firstOrNull { BotPlayerCatalog.isBotPlayerId(it) }
                    ?: candidateBots.firstOrNull { it == uno.currentTurnPlayerId }
                    ?: candidateBots.firstOrNull()
                if (chosenBot != null) {
                    val emoteIds = if (chosenBot in uno.unoCalledPlayers) listOf("fire", "cool") else listOf("wow", "luck")
                    onBotEmoteEvent(reactionKey, chosenBot, emoteIds, nowMs)
                }
            }
        }

        if (!isLeaderWithCommittedNoOp ||
            uno.dealerPlayerId != localPlayerId ||
            uno.dealerUnavailable ||
            uno.pendingDrawRequest != null ||
            uno.pendingHandTransfer != null ||
            uno.phase !in setOf(UnoPhase.OPENING_WILD_COLOR, UnoPhase.PLAYING)
        ) {
            if (uno.phase != UnoPhase.PLAYING && uno.phase != UnoPhase.OPENING_WILD_COLOR) {
                botCoordinator.clearScheduledTurn()
            }
            return
        }

        val challengeState = uno.pendingWildDrawFourChallenge
        val actingBotId = when {
            uno.phase == UnoPhase.OPENING_WILD_COLOR -> uno.currentTurnPlayerId
            uno.pendingColorRouletteTargetId != null -> uno.pendingColorRouletteTargetId
            challengeState != null && !challengeState.challengeRequested -> challengeState.challengerPlayerId
            else -> uno.currentTurnPlayerId
        }?.takeIf { BotPlayerCatalog.isBotPlayerId(it) }

        if (actingBotId == null) {
            lastObservedRoundKey = roundKey
            lastMoveWasHeavy = false
            botCoordinator.clearScheduledTurn()
            return
        }

        val unoCalled = actingBotId in uno.unoCalledPlayers
        val turnKey = "uno:${roundKey}:t${uno.turnCounter}:p${uno.phase.name}" +
            ":d${uno.drawDeliveries.size}:u$unoCalled" +
            ":v${uno.unoVulnerablePlayerId?.value.orEmpty()}:c${challengeState?.challengeSeq ?: -1}" +
            ":dc${uno.drawnPlayableChoice?.drawnSlotRef?.slotIndex ?: -1}:b${actingBotId.value}"

        if (!botCoordinator.isTurnReady(turnKey, nowMs) {
                val delayMs = CardGameBotPacing.delayAfterMoveMs(
                    speed = botCoordinator.currentAnimationSpeed(),
                    isWaveOpening = isRoundOpening,
                    previousMoveWasCapture = lastMoveWasHeavy
                )
                lastObservedRoundKey = roundKey
                lastMoveWasHeavy = false
                delayMs
            }
        ) return

        val entriesBySlotRef = dealerSecretEntries[roundKey]
            ?: UnoDealGenerator.openAllDealerSlotEntries(
                roomId = roomId,
                matchState = uno,
                dealerPlayerId = localPlayerId,
                dealerHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrNull()?.toMutableMap()?.also {
                dealerSecretEntries[roundKey] = it
            }
            ?: return

        val botEntries = uno.handSlotRefsByPlayer[actingBotId].orEmpty().mapNotNull { slotRef ->
            entriesBySlotRef[slotRef]?.let { secret ->
                runCatching {
                    val front = UnoCard.fromCode(secret.cardCode, uno.activeFlipSide)
                    val opp = UnoCard.parseFlipPair(secret.cardCode)?.let { (l, d) ->
                        if (uno.activeFlipSide == UnoFlipSide.DARK) l else d
                    }
                    UnoLocalCardEntry(
                        slotRef = secret.slotRef,
                        card = front,
                        salt = secret.salt,
                        oppositeSideCard = opp,
                        rawSlotCode = secret.cardCode
                    )
                }.getOrNull()
            }
        }

        val decision = UnoBotAi.chooseNextMove(
            state = uno,
            botId = actingBotId,
            botHand = botEntries,
            difficulty = botCoordinator.currentBotDifficulty()
        ) ?: return
        val eventTime = maxOf(uno.lastEventLogicalMs + 1L, nowMs)
        val cmd: UnoCommand = when (decision) {
            is UnoBotAction.ChooseOpeningWildColor ->
                UnoCommand.ChooseOpeningWildColor(actingBotId, decision.chosenColor, eventTime)
            is UnoBotAction.ChooseColorRouletteColor ->
                UnoCommand.ChooseColorRouletteColor(actingBotId, decision.chosenColor, eventTime)
            is UnoBotAction.ChallengeWildDrawFour ->
                UnoCommand.ChallengeWildDrawFour(actingBotId, eventTime)
            is UnoBotAction.DeclineWildDrawFourChallenge ->
                UnoCommand.DeclineWildDrawFourChallenge(actingBotId, eventTime)
            is UnoBotAction.CallUno ->
                UnoCommand.CallUno(actingBotId, eventTime)
            is UnoBotAction.CatchForgotUno ->
                UnoCommand.CatchForgotUno(actingBotId, decision.targetPlayerId, eventTime)
            is UnoBotAction.PlayCard -> UnoCommand.PlayCard(
                playerId = actingBotId,
                entry = decision.entry.toSecretEntry(),
                chosenWildColor = decision.chosenWildColor,
                swapTargetPlayerId = decision.targetPlayerId,
                nowLogicalMs = eventTime
            )
            is UnoBotAction.PlayDiscardAll -> UnoCommand.PlayDiscardAll(
                playerId = actingBotId,
                discardAllEntry = decision.mainEntry.toSecretEntry(),
                extraMatchingEntries = decision.extraMatchingEntries.map { it.toSecretEntry() },
                nowLogicalMs = eventTime
            )
            is UnoBotAction.PassAfterDraw ->
                UnoCommand.PassAfterDraw(actingBotId, eventTime)
            is UnoBotAction.AcceptPendingPenalty ->
                UnoCommand.AcceptPendingPenalty(actingBotId, eventTime)
            is UnoBotAction.DrawFromPile ->
                UnoCommand.RequestDrawFromPile(actingBotId, eventTime)
        }
        val actionId = ActionId(
            "uno-bot-${uno.matchId}-r${uno.roundIndex}-t${uno.turnCounter}-" +
                "d${uno.drawDeliveries.size}-u$unoCalled-" +
                "${decision::class.simpleName}-${actingBotId.value}"
        )
        if (!isActionPendingOrApplied(actionId)) {
            enqueueCommand(actionId, UnoBinaryCodec.encodeToEnvelope(cmd))
        }
    }

    private fun loadOrOpenDealerEntries(
        roomId: RoomId,
        uno: UnoMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): MutableMap<DeckSlotRef, SecretCardSlotEntry>? {
        val bundleKey = "${uno.matchId}:r${uno.roundIndex}"
        val currentEpochFirstRef = uno.currentEpoch?.let { DeckSlotRef(it.deckEpoch, 0) }
        val existingMap = dealerSecretEntries[bundleKey]
        return if (existingMap != null &&
            (currentEpochFirstRef == null || currentEpochFirstRef in existingMap)
        ) {
            existingMap
        } else {
            UnoDealGenerator.openAllDealerSlotEntries(
                roomId = roomId,
                matchState = uno,
                dealerPlayerId = localPlayerId,
                dealerHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrNull()?.toMutableMap()?.also {
                dealerSecretEntries[bundleKey] = it
            }
        }
    }

    fun clearSecrets() {
        cachedLocalHand = emptyList()
        cachedLocalHandKey = null
        dealerSecretEntries.clear()
    }

    fun reset() {
        lastObservedRoundKey = null
        lastObservedTurnCounter = -1
        lastObservedDrawDeliveriesCount = 0
        lastMoveWasHeavy = false
        cachedLocalHand = emptyList()
        cachedLocalHandKey = null
    }
}
