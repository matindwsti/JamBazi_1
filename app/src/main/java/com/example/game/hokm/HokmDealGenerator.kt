package com.example.game.hokm

import com.example.game.carddeck.CardDeckContext
import com.example.game.carddeck.CardDeckHpkeEngine
import com.example.game.carddeck.DealerSecretDeckBundle
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.HiddenStateSealerHook
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom

data class HokmGeneratedHandDeal(
    val command: HokmCommand.CommitHandDeal,
    val dealerBundle: DealerSecretDeckBundle
)

/**
 * لایه تولید، مهروموم و گشودن دسته‌کارت «حکم» روی HPKE (RFC 9180).
 *
 * امنیت کامل مرحله انتخاب حکم:
 * در آغاز هر دست، فقط ۵ کارت نخست برای حاکم مهروموم و ارسال می‌شود تا پیش از اعلام خال حکم،
 * نه حاکم به بقیه کارت‌های خود دسترسی داشته باشد و نه هیچ بازیکن دیگری کارتی ببیند.
 * پس از انتخاب خال حکم، باقی کارت‌ها (۸ یا ۱۲ کارت برای حاکم و ۱۳ یا ۱۷ کارت برای بقیه) ارسال می‌شوند.
 */
object HokmDealGenerator {

    fun deckContext(roomId: RoomId, matchId: String, handIndex: Int): CardDeckContext =
        CardDeckContext(
            roomId = roomId,
            gameId = HokmConstants.GAME_ID,
            matchId = matchId,
            roundIndex = handIndex
        )

    fun generateAndSealHandDeal(
        roomId: RoomId,
        matchId: String,
        handIndex: Int,
        seatOrder: List<PlayerId>,
        dealerPlayerId: PlayerId,
        hakemPlayerId: PlayerId,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook,
        random: SecurityRandom
    ): Result<HokmGeneratedHandDeal> {
        if (seatOrder.size !in HokmConstants.MIN_PLAYERS..HokmConstants.MAX_PLAYERS) {
            return Result.failure(IllegalArgumentException("Invalid Hokm player count: ${seatOrder.size}"))
        }
        if (hakemPlayerId !in seatOrder) {
            return Result.failure(IllegalArgumentException("Hakem ${hakemPlayerId.value} is not in seatOrder"))
        }
        val context = deckContext(roomId, matchId, handIndex)
        val rawDeckCodes = HokmConstants.deckCodesForPlayerCount(seatOrder.size)
        val handAllocation = seatOrder.associateWith { pid ->
            if (pid == hakemPlayerId) HokmConstants.HAKEM_INITIAL_CARDS else 0
        }

        val sealedPkg = CardDeckHpkeEngine.shuffleAndSealDeckEpoch(
            context = context,
            deckEpoch = 1,
            rawCardCodes = rawDeckCodes,
            initialHandsAllocation = handAllocation,
            dealerPlayerId = dealerPlayerId,
            verifiedHpkeKeys = verifiedHpkeKeys,
            sealerHook = sealerHook,
            random = random
        ).getOrElse { return Result.failure(it) }

        val initialHandSlots = LinkedHashMap<PlayerId, List<DeckSlotRef>>(seatOrder.size)
        var cursor = 0
        for (pid in seatOrder.sortedBy { it.value }) {
            val count = handAllocation[pid] ?: 0
            val refs = (cursor until cursor + count).map { slotIdx ->
                DeckSlotRef(deckEpoch = 1, slotIndex = slotIdx)
            }
            initialHandSlots[pid] = refs
            cursor += count
        }

        return Result.success(
            HokmGeneratedHandDeal(
                command = HokmCommand.CommitHandDeal(
                    handIndex = handIndex,
                    dealerPlayerId = dealerPlayerId,
                    hakemPlayerId = hakemPlayerId,
                    seatOrder = seatOrder,
                    slotCommitments = sealedPkg.slotCommitments,
                    fullDeckCommitmentHash = sealedPkg.fullDeckCommitmentHash,
                    dealerSealedDeckEnvelope = sealedPkg.dealerSealedDeckEnvelope,
                    sealedInitialHandsByPlayer = sealedPkg.sealedInitialHandsByPlayer,
                    initialHandSlotsByPlayer = initialHandSlots,
                    initialDrawCursor = cursor,
                    nowLogicalMs = nowLogicalMs
                ),
                dealerBundle = sealedPkg.dealerSecretBundle
            )
        )
    }

    fun sealRemainingDeal(
        roomId: RoomId,
        matchState: HokmMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        verifiedHpkeKeys: Map<PlayerId, HpkePublicKey>,
        nowLogicalMs: Long,
        sealerHook: HiddenStateSealerHook
    ): Result<HokmCommand.CommitRemainingDeal> {
        val epoch = matchState.currentEpoch
            ?: return Result.failure(IllegalStateException("Missing current Hokm deck epoch"))
        val hakemId = matchState.hakemPlayerId
            ?: return Result.failure(IllegalStateException("Missing hakemPlayerId"))
        val activeOrdered = matchState.seatOrder.filter { it in matchState.activePlayerIds }
            .sortedBy { it.value }
        val totalCardsPerPlayer = HokmConstants.cardsPerPlayer(activeOrdered.size)

        var cursor = epoch.nextDrawCursor
        var seq = matchState.nextDrawSeq
        val deliveries = ArrayList<HokmSealedDealDelivery>(activeOrdered.size)

        for (pid in activeOrdered) {
            val recipientKey = verifiedHpkeKeys[pid]
                ?: return Result.failure(IllegalStateException("Missing HPKE key for ${pid.value}"))
            val neededCount = if (pid == hakemId) {
                totalCardsPerPlayer - HokmConstants.HAKEM_INITIAL_CARDS
            } else {
                totalCardsPerPlayer
            }
            if (cursor + neededCount > epoch.totalSlots) {
                return Result.failure(
                    IllegalStateException("Insufficient slots (${epoch.remainingDrawSlots} < $neededCount) for remaining deal")
                )
            }
            val refs = (cursor until cursor + neededCount).map { slotIdx ->
                DeckSlotRef(epoch.deckEpoch, slotIdx)
            }
            val secretEntries = refs.map { ref ->
                entriesBySlotRef[ref]
                    ?: return Result.failure(IllegalStateException("Missing dealer entry for $ref"))
            }
            val ciphertext = CardDeckHpkeEngine.sealDrawEntriesForPlayer(
                context = deckContext(roomId, matchState.matchId, matchState.handIndex),
                drawSeq = seq,
                targetPlayerId = pid,
                entries = secretEntries,
                recipientHpkeKey = recipientKey,
                sealerHook = sealerHook
            ).getOrElse { return Result.failure(it) }

            deliveries += HokmSealedDealDelivery(
                drawSeq = seq,
                targetPlayerId = pid,
                slotRefs = refs,
                sealedHandCiphertext = ciphertext
            )
            cursor += neededCount
            seq += 1
        }

        return Result.success(
            HokmCommand.CommitRemainingDeal(
                handIndex = matchState.handIndex,
                deliveries = deliveries,
                nowLogicalMs = nowLogicalMs
            )
        )
    }

    fun openLocalHand(
        roomId: RoomId,
        matchState: HokmMatchState,
        localPlayerId: PlayerId,
        localHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<HokmLocalHandView> {
        val context = deckContext(roomId, matchState.matchId, matchState.handIndex)
        val knownEntries = LinkedHashMap<DeckSlotRef, SecretCardSlotEntry>()

        val initialCt = matchState.sealedInitialHandsByPlayer[localPlayerId]
        if (initialCt != null && initialCt.isNotEmpty()) {
            val payload = CardDeckHpkeEngine.openSealedInitialHand(
                context = context,
                deckEpoch = 1,
                localPlayerId = localPlayerId,
                ciphertext = initialCt,
                localHpkeKeyPair = localHpkeKeyPair,
                sealerHook = sealerHook
            ).getOrElse { return Result.failure(it) }
            payload.entries.forEach { knownEntries[it.slotRef] = it }
        }

        for (delivery in matchState.remainingDealDeliveries) {
            if (delivery.targetPlayerId == localPlayerId) {
                val payload = CardDeckHpkeEngine.openSealedDrawPayload(
                    context = context,
                    drawSeq = delivery.drawSeq,
                    localPlayerId = localPlayerId,
                    ciphertext = delivery.sealedHandCiphertext,
                    localHpkeKeyPair = localHpkeKeyPair,
                    sealerHook = sealerHook
                ).getOrElse { return Result.failure(it) }
                payload.entries.forEach { knownEntries[it.slotRef] = it }
            }
        }

        val activeRefs = matchState.handSlotRefsByPlayer[localPlayerId].orEmpty()
        val resolvedCards = activeRefs.mapNotNull { ref ->
            val secret = knownEntries[ref] ?: return@mapNotNull null
            HokmLocalCardEntry(
                slotRef = ref,
                card = StandardPlayingCard.fromCode(secret.cardCode),
                salt = secret.salt
            )
        }
        return Result.success(
            HokmLocalHandView(handIndex = matchState.handIndex, cards = resolvedCards)
        )
    }

    fun openDealerSlotEntries(
        roomId: RoomId,
        matchState: HokmMatchState,
        dealerPlayerId: PlayerId,
        dealerHpkeKeyPair: PrivatePayloadSealer.HpkeRecipientKeyPair,
        sealerHook: HiddenStateSealerHook
    ): Result<Map<DeckSlotRef, SecretCardSlotEntry>> {
        val epoch = matchState.currentEpoch
            ?: return Result.failure(IllegalStateException("No current Hokm deck epoch"))
        val context = deckContext(roomId, matchState.matchId, matchState.handIndex)
        val bundle = CardDeckHpkeEngine.openDealerDeckBundle(
            context = context,
            deckEpoch = epoch.deckEpoch,
            dealerPlayerId = dealerPlayerId,
            dealerCiphertext = epoch.dealerSealedDeckEnvelope,
            dealerHpkeKeyPair = dealerHpkeKeyPair,
            sealerHook = sealerHook
        ).getOrElse { return Result.failure(it) }
        return Result.success(bundle.entries.associateBy { it.slotRef })
    }

    fun buildAutoTimeoutCommand(
        matchState: HokmMatchState,
        entriesBySlotRef: Map<DeckSlotRef, SecretCardSlotEntry>,
        nowLogicalMs: Long
    ): Result<HokmCommand.ExpireTurnTimer> {
        return when (matchState.phase) {
            HokmPhase.TRUMP_SELECTION -> {
                val hakemId = matchState.hakemPlayerId
                    ?: return Result.failure(IllegalStateException("Missing hakemPlayerId"))
                val hakemCards = matchState.handSlotRefsByPlayer[hakemId].orEmpty().mapNotNull { ref ->
                    entriesBySlotRef[ref]?.let { StandardPlayingCard.fromCode(it.cardCode) }
                }
                val chosenSuit = HokmBotAi.chooseTrumpSuit(hakemCards)
                Result.success(
                    HokmCommand.ExpireTurnTimer(
                        expectedPhase = HokmPhase.TRUMP_SELECTION,
                        expectedTurnCounter = matchState.turnCounter,
                        fallbackTrumpSuit = chosenSuit,
                        fallbackCardEntry = null,
                        nowLogicalMs = nowLogicalMs
                    )
                )
            }
            HokmPhase.PLAYING -> {
                val turnPlayer = matchState.currentTurnPlayerId
                    ?: return Result.failure(IllegalStateException("Missing currentTurnPlayerId"))
                val handEntries = matchState.handSlotRefsByPlayer[turnPlayer].orEmpty().map { ref ->
                    val secret = entriesBySlotRef[ref]
                        ?: return Result.failure(IllegalStateException("Missing dealer entry for $ref"))
                    HokmLocalCardEntry(
                        slotRef = ref,
                        card = StandardPlayingCard.fromCode(secret.cardCode),
                        salt = secret.salt
                    )
                }
                val legal = HokmRules.legalEntries(handEntries, matchState.currentTrick)
                val chosen = legal.minByOrNull { HokmRules.rankStrength(it.card.rank) }
                    ?: return Result.failure(IllegalStateException("Turn player has empty hand"))
                Result.success(
                    HokmCommand.ExpireTurnTimer(
                        expectedPhase = HokmPhase.PLAYING,
                        expectedTurnCounter = matchState.turnCounter,
                        fallbackTrumpSuit = null,
                        fallbackCardEntry = chosen.toSecretEntry(),
                        nowLogicalMs = nowLogicalMs
                    )
                )
            }
            else -> Result.failure(IllegalStateException("Timer not applicable in phase ${matchState.phase}"))
        }
    }
}
