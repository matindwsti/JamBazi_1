package com.example.session.games.lifecycle

import com.example.domain.model.GameAnimationSpeed
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.HiddenStateSealerHook
import com.example.game.hokm.HokmBinaryCodec
import com.example.game.hokm.HokmBotAi
import com.example.game.hokm.HokmCommand
import com.example.game.hokm.HokmDealGenerator
import com.example.game.hokm.HokmLocalCardEntry
import com.example.game.hokm.HokmMatchState
import com.example.game.hokm.HokmPhase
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

internal object HokmBotPacing {
    fun delayAfterEventMs(
        speed: GameAnimationSpeed,
        isTrumpSelection: Boolean,
        previousMoveCompletedTrick: Boolean
    ): Long = when {
        previousMoveCompletedTrick -> when (speed) {
            GameAnimationSpeed.SLOW -> 3200L
            GameAnimationSpeed.NORMAL -> 2400L
            GameAnimationSpeed.FAST -> 1500L
        }
        isTrumpSelection -> when (speed) {
            GameAnimationSpeed.SLOW -> 2500L
            GameAnimationSpeed.NORMAL -> 1900L
            GameAnimationSpeed.FAST -> 1250L
        }
        else -> when (speed) {
            GameAnimationSpeed.SLOW -> 2200L
            GameAnimationSpeed.NORMAL -> 1550L
            GameAnimationSpeed.FAST -> 950L
        }
    }
}

/**
 * Actor-confined lifecycle driver for Hokm HPKE dealing, remaining-card deal sealing,
 * non-leader local-hand opening/caching, dealer-backed turn timeouts, bot turns
 * (with trump-selection and trick-completion pacing), and bot emotes.
 *
 * Introduces no threads, dispatchers, or coroutine scopes. Must be invoked strictly
 * from the owning actor thread of `LiveSessionRuntimeController`.
 */
internal class HokmLifecycleDriver(
    private val botCoordinator: SessionBotCoordinator
) {
    private var lastObservedMatchHandKey: String? = null
    private var lastObservedTurnCounter: Int = -1
    private var lastObservedCompletedTricks: Int = 0
    private var lastMoveCompletedTrick: Boolean = false

    private val proposedDealActionIds = HashSet<ActionId>()
    private val dealerSecretEntries =
        LinkedHashMap<String, MutableMap<DeckSlotRef, SecretCardSlotEntry>>()
    private var cachedLocalHandKey: String? = null
    private var cachedLocalHand: List<HokmLocalCardEntry> = emptyList()

    fun localHand(): List<HokmLocalCardEntry> = cachedLocalHand

    fun hasDealerSecrets(): Boolean = dealerSecretEntries.isNotEmpty()

    fun openAndCacheLocalHand(
        roomId: RoomId,
        matchState: HokmMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<List<HokmLocalCardEntry>> = HokmDealGenerator.openLocalHand(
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
        matchState: HokmMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook,
        slotRef: DeckSlotRef
    ): HokmLocalCardEntry? = resolveOrOpenLocalCardAndHand(
        roomId = roomId,
        matchState = matchState,
        localPlayerId = localPlayerId,
        localHpkeKeyPair = localHpkeKeyPair,
        sealerHook = sealerHook,
        slotRef = slotRef
    ).first

    fun resolveOrOpenLocalCardAndHand(
        roomId: RoomId,
        matchState: HokmMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook,
        slotRef: DeckSlotRef
    ): Pair<HokmLocalCardEntry?, List<HokmLocalCardEntry>> {
        var currentHand = cachedLocalHand
        var cardEntry = currentHand.firstOrNull { it.slotRef == slotRef }
        val expectedSize = matchState.handSlotRefsByPlayer[localPlayerId]?.size ?: 0
        if (cardEntry == null || currentHand.size != expectedSize) {
            val opened = openAndCacheLocalHand(
                roomId = roomId,
                matchState = matchState,
                localPlayerId = localPlayerId,
                localHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrNull()
            if (opened != null) {
                currentHand = opened
                cardEntry = opened.firstOrNull { it.slotRef == slotRef }
            }
        }
        return cardEntry to currentHand
    }

    fun driveTurnTimeout(
        roomId: RoomId?,
        hokm: HokmMatchState?,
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
        val hokmTimerMs = hokm?.config?.turnTimerMs ?: return
        if (roomId == null ||
            hokm.dealerPlayerId != localPlayerId ||
            (hokm.phase != HokmPhase.TRUMP_SELECTION && hokm.phase != HokmPhase.PLAYING)
        ) {
            return
        }

        val startedAt = if (hokm.phase == HokmPhase.TRUMP_SELECTION) {
            hokm.phaseStartedAtLogicalMs
        } else {
            hokm.turnStartedAtLogicalMs
        }
        if (localAnchoredRemainingMs(
                "hokm:${hokm.matchId}:${hokm.handIndex}:${hokm.turnCounter}:${hokm.phase}:$startedAt",
                startedAt,
                hokmTimerMs,
                nowMs
            ) != 0L
        ) {
            return
        }

        val actionId = ActionId(
            "hokm-timeout-${hokm.matchId}-h${hokm.handIndex}-t${hokm.turnCounter}"
        )
        if (isActionPendingOrApplied(actionId)) return

        val entries = loadOrOpenDealerEntries(
            roomId = roomId,
            hokm = hokm,
            localPlayerId = localPlayerId,
            localHpkeKeyPair = localHpkeKeyPair,
            sealerHook = sealerHook
        ) ?: return

        val effectiveNow = maxOf(nowMs, startedAt + hokmTimerMs)
        HokmDealGenerator.buildAutoTimeoutCommand(
            matchState = hokm,
            entriesBySlotRef = entries,
            nowLogicalMs = effectiveNow
        ).onSuccess { timeoutCmd ->
            proposeCommand(actionId, HokmBinaryCodec.encodeToEnvelope(timeoutCmd))
        }
    }

    fun drive(
        roomId: RoomId,
        roomPhase: RoomPhase,
        state: HokmMatchState?,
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

        // ۱. پخش اولیه ۵ کارت برای حاکم با مهروموم HPKE توسط رهبر فنی
        if (state.phase == HokmPhase.HAND_DEAL_PENDING && isLeaderWithCommittedNoOp) {
            val activeIds = state.activePlayerIds
            val allKeysVerified = activeIds.isNotEmpty() && activeIds.all { it in verifiedHpkePublicKeys }
            val dealActionId = ActionId("hokm-deal-${state.matchId}-h${state.handIndex}")
            if (allKeysVerified &&
                dealActionId !in proposedDealActionIds &&
                !isActionPendingOrApplied(dealActionId)
            ) {
                val hakemId = state.hakemPlayerId ?: state.seatOrder.firstOrNull() ?: localPlayerId
                HokmDealGenerator.generateAndSealHandDeal(
                    roomId = roomId,
                    matchId = state.matchId,
                    handIndex = state.handIndex,
                    seatOrder = state.seatOrder,
                    dealerPlayerId = localPlayerId,
                    hakemPlayerId = hakemId,
                    verifiedHpkeKeys = verifiedHpkePublicKeys,
                    nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs),
                    sealerHook = sealerHook,
                    random = securityRandom
                ).onSuccess { generated ->
                    val res = proposeCommand(
                        dealActionId,
                        HokmBinaryCodec.encodeToEnvelope(generated.command)
                    )
                    if (res is ProposalResult.Accepted || res is ProposalResult.DuplicateActionId) {
                        proposedDealActionIds += dealActionId
                        dealerSecretEntries["${state.matchId}:h${state.handIndex}"] =
                            generated.dealerBundle.entries.associateBy { it.slotRef }.toMutableMap()
                    }
                }.onFailure { err ->
                    onErrorFa("خطا در آماده‌سازی رمزنگاری «حکم»: ${err.message}")
                }
            }
        }

        // ۲. ارسال فوری باقی کارت‌ها پس از انتخاب خال حکم توسط حاکم
        if (state.phase == HokmPhase.REMAINING_DEAL_PENDING &&
            isLeaderWithCommittedNoOp &&
            state.dealerPlayerId == localPlayerId
        ) {
            val entriesBySlotRef = loadOrOpenDealerEntries(
                roomId = roomId,
                hokm = state,
                localPlayerId = localPlayerId,
                localHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            )
            if (entriesBySlotRef != null) {
                val remActionId = ActionId("hokm-rem-${state.matchId}-h${state.handIndex}")
                if (!isActionPendingOrApplied(remActionId)) {
                    HokmDealGenerator.sealRemainingDeal(
                        roomId = roomId,
                        matchState = state,
                        entriesBySlotRef = entriesBySlotRef,
                        verifiedHpkeKeys = verifiedHpkePublicKeys,
                        nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs),
                        sealerHook = sealerHook
                    ).onSuccess { cmd ->
                        enqueueCommand(remActionId, HokmBinaryCodec.encodeToEnvelope(cmd))
                    }.onFailure { err ->
                        onErrorFa("خطا در پخش باقی کارت‌های حکم: ${err.message}")
                    }
                }
            }
        }

        // ۳. گشودن محلی کارت‌های دست بازیکن فقط در RAM با کلید خصوصی HPKE (همه همتایان، نه فقط رهبر)
        if (state.phase in setOf(HokmPhase.TRUMP_SELECTION, HokmPhase.REMAINING_DEAL_PENDING, HokmPhase.PLAYING) &&
            localPlayerId in state.activePlayerIds
        ) {
            val mySlotRefs = state.handSlotRefsByPlayer[localPlayerId].orEmpty()
            val handKey = buildString {
                append(state.matchId).append(":h").append(state.handIndex)
                append(":i").append(localPlayerId in state.sealedInitialHandsByPlayer)
                append(":rd").append(state.remainingDealDeliveries.size)
                append(":s")
                mySlotRefs.forEach { ref ->
                    append(ref.deckEpoch).append('.').append(ref.slotIndex).append(',')
                }
            }
            if (cachedLocalHandKey != handKey) {
                HokmDealGenerator.openLocalHand(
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
            if (state.phase == HokmPhase.MATCH_FINISHED) {
                dealerSecretEntries.clear()
            }
        }

        // ۴. لغو ایمن در صورت خروج پیش از موعد پخش‌کننده
        if (state.dealerUnavailable &&
            state.phase != HokmPhase.MATCH_FINISHED &&
            isLeader
        ) {
            val cancelId = ActionId("hokm-cancel-dealer-${state.matchId}-h${state.handIndex}")
            if (!isActionPendingOrApplied(cancelId)) {
                proposeCommand(
                    cancelId,
                    HokmBinaryCodec.encodeToEnvelope(
                        HokmCommand.CancelHandDealerUnavailable(
                            handIndex = state.handIndex,
                            nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                        )
                    )
                )
            }
            return
        }

        // ۵. رصد رویدادهای دور و ایموت‌های هوشمند ربات‌ها
        val matchHandKey = "${state.matchId}:h${state.handIndex}"
        if (lastObservedMatchHandKey != matchHandKey) {
            lastObservedMatchHandKey = matchHandKey
            lastObservedTurnCounter = state.turnCounter
            lastObservedCompletedTricks = state.completedTricksCount
            lastMoveCompletedTrick = false
            botCoordinator.clearScheduledTurn()
        } else if (state.turnCounter != lastObservedTurnCounter) {
            val completedNow = state.completedTricksCount > lastObservedCompletedTricks
            lastMoveCompletedTrick = completedNow
            lastObservedCompletedTricks = state.completedTricksCount
            lastObservedTurnCounter = state.turnCounter

            if (completedNow) {
                val trick = state.lastCompletedTrick
                val trumpSuit = state.trumpSuit
                if (trick != null && trumpSuit != null) {
                    val winnerIsBot = BotPlayerCatalog.isBotPlayerId(trick.winnerPlayerId)
                    val trumpedOpponentAce = trick.leadSuit != trumpSuit &&
                        trick.winningCard.suit == trumpSuit &&
                        trick.cards.any {
                            it.card.suit == trick.leadSuit &&
                                it.card.rank == PlayingRank.ACE &&
                                state.scorerKeyFor(it.playerId) != state.scorerKeyFor(trick.winnerPlayerId)
                        }
                    if (winnerIsBot && trumpedOpponentAce) {
                        onBotEmoteEvent(
                            "hokm-trump-ace:$matchHandKey:k${trick.trickNumber}",
                            trick.winnerPlayerId,
                            listOf("cool", "wow", "fire"),
                            nowMs
                        )
                    }
                }
            }
            val latestHand = state.completedHands.lastOrNull()
            if (latestHand != null &&
                latestHand.handIndex == state.handIndex &&
                (latestHand.isKot || latestHand.isHakemKot)
            ) {
                val botWinner = latestHand.winningPlayerIds.firstOrNull { BotPlayerCatalog.isBotPlayerId(it) }
                    ?: state.seatOrder.firstOrNull { BotPlayerCatalog.isBotPlayerId(it) }
                if (botWinner != null) {
                    onBotEmoteEvent(
                        "hokm-kot:$matchHandKey",
                        botWinner,
                        if (botWinner in latestHand.winningPlayerIds) listOf("fire", "cool") else listOf("wow", "oops"),
                        nowMs
                    )
                }
            }
        }

        // ۶. اجرای خودکار نوبت ربات‌های حکم روی رهبر با زمان‌بندی هماهنگ‌شده با انیمیشن میز
        if (isLeaderWithCommittedNoOp &&
            state.dealerPlayerId == localPlayerId &&
            (state.phase == HokmPhase.TRUMP_SELECTION || state.phase == HokmPhase.PLAYING)
        ) {
            val entriesBySlotRef = loadOrOpenDealerEntries(
                roomId = roomId,
                hokm = state,
                localPlayerId = localPlayerId,
                localHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ) ?: return

            when (state.phase) {
                HokmPhase.TRUMP_SELECTION -> {
                    val hakemBotId = state.hakemPlayerId?.takeIf { BotPlayerCatalog.isBotPlayerId(it) }
                    if (hakemBotId != null) {
                        val turnKey = "hokm-trump:$matchHandKey:${hakemBotId.value}"
                        if (botCoordinator.isTurnReady(turnKey, nowMs) {
                                HokmBotPacing.delayAfterEventMs(
                                    speed = botCoordinator.currentAnimationSpeed(),
                                    isTrumpSelection = true,
                                    previousMoveCompletedTrick = false
                                )
                            }
                        ) {
                            val hakemCards = state.handSlotRefsByPlayer[hakemBotId].orEmpty().mapNotNull { ref ->
                                entriesBySlotRef[ref]?.let { StandardPlayingCard.fromCode(it.cardCode) }
                            }
                            val chosenSuit = HokmBotAi.chooseTrumpSuit(
                                initialHand = hakemCards,
                                difficulty = botCoordinator.currentBotDifficulty()
                            )
                            val actionId = ActionId(
                                "hokm-bot-trump-${state.matchId}-h${state.handIndex}-${hakemBotId.value}"
                            )
                            if (!isActionPendingOrApplied(actionId)) {
                                enqueueCommand(
                                    actionId,
                                    HokmBinaryCodec.encodeToEnvelope(
                                        HokmCommand.SelectTrumpSuit(
                                            playerId = hakemBotId,
                                            trumpSuit = chosenSuit,
                                            nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                                        )
                                    )
                                )
                            }
                        }
                    } else {
                        botCoordinator.clearScheduledTurn()
                    }
                }
                HokmPhase.PLAYING -> {
                    val turnBotId = state.currentTurnPlayerId?.takeIf { BotPlayerCatalog.isBotPlayerId(it) }
                    if (turnBotId != null) {
                        val turnKey = "hokm-play:$matchHandKey:t${state.turnCounter}:${turnBotId.value}"
                        if (botCoordinator.isTurnReady(turnKey, nowMs) {
                                val playDelay = HokmBotPacing.delayAfterEventMs(
                                    speed = botCoordinator.currentAnimationSpeed(),
                                    isTrumpSelection = false,
                                    previousMoveCompletedTrick = lastMoveCompletedTrick
                                )
                                lastMoveCompletedTrick = false
                                playDelay
                            }
                        ) {
                            val botEntries = state.handSlotRefsByPlayer[turnBotId].orEmpty().mapNotNull { ref ->
                                entriesBySlotRef[ref]?.toHokmLocalCardEntry()
                            }
                            val chosen = HokmBotAi.chooseCard(
                                matchState = state,
                                botPlayerId = turnBotId,
                                handEntries = botEntries,
                                difficulty = botCoordinator.currentBotDifficulty()
                            )
                            if (chosen != null) {
                                val actionId = ActionId(
                                    "hokm-bot-play-${state.matchId}-h${state.handIndex}-t${state.turnCounter}-${turnBotId.value}"
                                )
                                if (!isActionPendingOrApplied(actionId)) {
                                    enqueueCommand(
                                        actionId,
                                        HokmBinaryCodec.encodeToEnvelope(
                                            HokmCommand.PlayCard(
                                                playerId = turnBotId,
                                                entry = chosen.toSecretEntry(),
                                                nowLogicalMs = maxOf(state.lastEventLogicalMs + 1L, nowMs)
                                            )
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        lastMoveCompletedTrick = false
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
        hokm: HokmMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): MutableMap<DeckSlotRef, SecretCardSlotEntry>? {
        val bundleKey = "${hokm.matchId}:h${hokm.handIndex}"
        return dealerSecretEntries[bundleKey]
            ?: HokmDealGenerator.openDealerSlotEntries(
                roomId = roomId,
                matchState = hokm,
                dealerPlayerId = localPlayerId,
                dealerHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrNull()?.toMutableMap()?.also {
                dealerSecretEntries[bundleKey] = it
            }
    }

    private fun SecretCardSlotEntry.toHokmLocalCardEntry(): HokmLocalCardEntry =
        HokmLocalCardEntry(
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
        lastObservedTurnCounter = -1
        lastObservedCompletedTricks = 0
        lastMoveCompletedTrick = false
        cachedLocalHand = emptyList()
        cachedLocalHandKey = null
    }
}
