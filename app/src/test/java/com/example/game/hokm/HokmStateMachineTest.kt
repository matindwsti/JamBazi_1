package com.example.game.hokm

import com.example.core.gameapi.ConfigValidationResult
import com.example.game.carddeck.CardDeckBinaryCodec
import com.example.game.carddeck.CardDeckCommitment
import com.example.game.carddeck.CardDeckHpkeEngine
import com.example.game.carddeck.DealerSecretDeckBundle
import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.SealedCardHandPayload
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.security.HpkePublicKey
import com.example.security.PeerId
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HokmStateMachineTest {

    private class DeterministicRandom(private var seed: Long) : SecurityRandom {
        override fun nextBytes(size: Int): ByteArray {
            val out = ByteArray(size)
            for (i in 0 until size) {
                seed = seed * 6364136223846793005L + 1442695040888963407L
                out[i] = ((seed ushr 24) and 0xFFL).toByte()
            }
            return out
        }
    }

    private val roomId = RoomId("room-hokm-unit")
    private val matchSeed = ByteArray(16) { (it + 11).toByte() }
    private val sealer = HpkeHiddenStateSealerHook()

    private fun makeParticipants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun sessionCtx(participants: List<GameParticipantSnapshot>): GameSessionContext =
        GameSessionContext(
            roomId = roomId,
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = null,
            participants = participants.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )

    private fun syntheticDeal(
        matchId: String,
        handIndex: Int,
        seatOrder: List<PlayerId>,
        dealerPlayerId: PlayerId,
        hakemPlayerId: PlayerId,
        hakemInitial5: List<String>,
        remainingByPlayer: Map<PlayerId, List<String>>,
        verifiedKeys: Map<PlayerId, HpkePublicKey>
    ): Pair<HokmCommand.CommitHandDeal, Map<DeckSlotRef, SecretCardSlotEntry>> {
        val playerCount = seatOrder.size
        val expectedDeckCodes = HokmConstants.deckCodesForPlayerCount(playerCount)
        val used = ArrayList<String>(expectedDeckCodes.size)
        require(hakemInitial5.size == HokmConstants.HAKEM_INITIAL_CARDS)
        used += hakemInitial5

        val sortedPids = seatOrder.sortedBy { it.value }
        for (pid in sortedPids) {
            val rem = remainingByPlayer.getValue(pid)
            val expectedRem = if (pid == hakemPlayerId) {
                HokmConstants.cardsPerPlayer(playerCount) - HokmConstants.HAKEM_INITIAL_CARDS
            } else {
                HokmConstants.cardsPerPlayer(playerCount)
            }
            require(rem.size == expectedRem) { "Unexpected remaining size for ${pid.value}: ${rem.size}" }
            used += rem
        }

        val leftovers = expectedDeckCodes.filterNot { it in used }
        val allCodes = used + leftovers
        require(allCodes.size == expectedDeckCodes.size && allCodes.toSet() == expectedDeckCodes.toSet()) {
            "Synthetic deck must be an exact permutation of ${expectedDeckCodes.size} Hokm cards"
        }

        val deckCtx = HokmDealGenerator.deckContext(roomId, matchId, handIndex)
        val entries = allCodes.mapIndexed { idx, code ->
            val salt = ByteArray(16) { ((idx * 7 + it + handIndex) and 0x7F).toByte() }
            SecretCardSlotEntry(deckEpoch = 1, slotIndex = idx, cardCode = code, salt = salt)
        }
        val commitments = entries.map { CardDeckCommitment.computeSlotCommitment(deckCtx, it) }
        val deckSalt = ByteArray(16) { (99 + it).toByte() }
        val fullHash = CardDeckCommitment.computeFullDeckCommitment(deckCtx, 1, commitments, deckSalt)

        val sealedInitial = LinkedHashMap<PlayerId, ByteArray>()
        val initialSlots = LinkedHashMap<PlayerId, List<DeckSlotRef>>()
        var cursor = 0
        for (pid in sortedPids) {
            val count = if (pid == hakemPlayerId) HokmConstants.HAKEM_INITIAL_CARDS else 0
            val slice = entries.subList(cursor, cursor + count)
            initialSlots[pid] = slice.map { it.slotRef }
            val ct = sealer.sealForPlayer(
                roomId = roomId,
                gameId = HokmConstants.GAME_ID,
                purpose = deckCtx.initialHandPurpose(1),
                recipientPeerId = PeerId(pid.value),
                recipientPublicKeysetBytes = verifiedKeys.getValue(pid).keysetBytes,
                plaintext = CardDeckBinaryCodec.encodeHandPayload(SealedCardHandPayload(slice))
            ).getOrThrow().ciphertext
            sealedInitial[pid] = ct
            cursor += count
        }

        val bundle = DealerSecretDeckBundle(deckEpoch = 1, entries = entries, deckSalt = deckSalt)
        val dealerEnv = sealer.sealForPlayer(
            roomId = roomId,
            gameId = HokmConstants.GAME_ID,
            purpose = deckCtx.dealerBundlePurpose(1),
            recipientPeerId = PeerId(dealerPlayerId.value),
            recipientPublicKeysetBytes = verifiedKeys.getValue(dealerPlayerId).keysetBytes,
            plaintext = CardDeckBinaryCodec.encodeDealerDeckBundle(bundle)
        ).getOrThrow().ciphertext

        val cmd = HokmCommand.CommitHandDeal(
            handIndex = handIndex,
            dealerPlayerId = dealerPlayerId,
            hakemPlayerId = hakemPlayerId,
            seatOrder = seatOrder,
            slotCommitments = commitments,
            fullDeckCommitmentHash = fullHash,
            dealerSealedDeckEnvelope = dealerEnv,
            sealedInitialHandsByPlayer = sealedInitial,
            initialHandSlotsByPlayer = initialSlots,
            initialDrawCursor = cursor,
            nowLogicalMs = 1_000L
        )
        return cmd to entries.associateBy { it.slotRef }
    }

    private fun openEntriesMap(
        sm: HokmStateMachine,
        keys: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>
    ): Map<PlayerId, List<HokmLocalCardEntry>> =
        sm.state.seatOrder.associateWith { pid ->
            HokmDealGenerator.openLocalHand(
                roomId = roomId,
                matchState = sm.state,
                localPlayerId = pid,
                localHpkeKeyPair = keys.getValue(pid),
                sealerHook = sealer
            ).getOrThrow().cards
        }

    @Test
    fun configValidation_andDeckSizes_cover2P3PAnd4P() {
        val cfg = HokmConfig()
        assertTrue(cfg.validate(1) is ConfigValidationResult.Invalid)
        assertTrue(cfg.validate(2) is ConfigValidationResult.Valid)
        assertTrue(cfg.validate(3) is ConfigValidationResult.Valid)
        assertTrue(cfg.validate(4) is ConfigValidationResult.Valid)
        assertTrue(cfg.validate(5) is ConfigValidationResult.Invalid)

        assertTrue(HokmConfig(targetMatchPoints = 4).validate(4) is ConfigValidationResult.Invalid)
        assertTrue(HokmConfig(kotPoints = 3, hakemKotPoints = 2).validate(4) is ConfigValidationResult.Invalid)

        assertEquals(52, HokmConstants.totalDeckSize(2))
        assertEquals(52, HokmConstants.totalDeckSize(4))
        assertEquals(51, HokmConstants.totalDeckSize(3))
        assertEquals(13, HokmConstants.cardsPerPlayer(2))
        assertEquals(17, HokmConstants.cardsPerPlayer(3))
        assertEquals(13, HokmConstants.cardsPerPlayer(4))

        val deck3p = HokmConstants.deckCardsForPlayerCount(3)
        assertEquals(51, deck3p.size)
        assertFalse(deck3p.any { it.rank == PlayingRank.TWO && it.suit == PlayingSuit.CLUBS })
    }

    @Test
    fun binaryCodec_roundTripsAllCommandVariants() {
        val dummySlot = DeckSlotRef(1, 7)
        val secretEntry = SecretCardSlotEntry(1, 7, "S_A", ByteArray(16) { it.toByte() })
        val commands = listOf(
            HokmCommand.CommitHandDeal(
                handIndex = 1,
                dealerPlayerId = PlayerId("p1"),
                hakemPlayerId = PlayerId("p2"),
                seatOrder = listOf(PlayerId("p1"), PlayerId("p2")),
                slotCommitments = List(4) { ByteArray(32) { it.toByte() } },
                fullDeckCommitmentHash = ByteArray(32) { 9 },
                dealerSealedDeckEnvelope = byteArrayOf(1, 2, 3),
                sealedInitialHandsByPlayer = mapOf(PlayerId("p1") to byteArrayOf(4), PlayerId("p2") to byteArrayOf(5)),
                initialHandSlotsByPlayer = mapOf(PlayerId("p1") to emptyList(), PlayerId("p2") to listOf(dummySlot)),
                initialDrawCursor = 5,
                nowLogicalMs = 1234L
            ),
            HokmCommand.SelectTrumpSuit(PlayerId("p2"), PlayingSuit.HEARTS, 2222L),
            HokmCommand.CommitRemainingDeal(
                handIndex = 1,
                deliveries = listOf(
                    HokmSealedDealDelivery(
                        drawSeq = 1,
                        targetPlayerId = PlayerId("p1"),
                        slotRefs = listOf(DeckSlotRef(1, 5), DeckSlotRef(1, 6)),
                        sealedHandCiphertext = byteArrayOf(7, 8, 9)
                    )
                ),
                nowLogicalMs = 3333L
            ),
            HokmCommand.PlayCard(PlayerId("p1"), secretEntry, 4444L),
            HokmCommand.ExpireTurnTimer(HokmPhase.PLAYING, 12, null, secretEntry, 5555L),
            HokmCommand.AdvanceToNextHand(PlayerId("p1"), 1, 6666L),
            HokmCommand.CancelHandDealerUnavailable(2, 7777L)
        )

        for (cmd in commands) {
            val encoded = HokmBinaryCodec.encodePayload(cmd)
            val decoded = HokmBinaryCodec.decodePayload(encoded)
            assertEquals(cmd, decoded)
        }
    }

    @Test
    fun fourPlayerDeal_enforcesHpkeIsolation_nonHakemRejection_followSuit_andTrumpPriority() {
        val players = makeParticipants(4)
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val sm = HokmStateMachine(HokmConfig(), players, matchSeed)
        // Team assignments: seats 0 & 2 -> TEAM_A, seats 1 & 3 -> TEAM_B
        assertEquals(HokmTeamId.TEAM_A, sm.state.teamAssignmentsByPlayer[PlayerId("p1")])
        assertEquals(HokmTeamId.TEAM_B, sm.state.teamAssignmentsByPlayer[PlayerId("p2")])
        assertEquals(HokmTeamId.TEAM_A, sm.state.teamAssignmentsByPlayer[PlayerId("p3")])
        assertEquals(HokmTeamId.TEAM_B, sm.state.teamAssignmentsByPlayer[PlayerId("p4")])

        val hakemId = sm.state.hakemPlayerId!!
        assertTrue(sm.state.hakemDrawSteps.isNotEmpty())
        assertEquals(PlayingRank.ACE, sm.state.hakemDrawSteps.last().card.rank)
        assertEquals(hakemId, sm.state.hakemDrawSteps.last().playerId)

        val deal = HokmDealGenerator.generateAndSealHandDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            handIndex = 1,
            seatOrder = players.map { it.playerId },
            dealerPlayerId = PlayerId("p1"),
            hakemPlayerId = hakemId,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            sealerHook = sealer,
            random = DeterministicRandom(101L)
        ).getOrThrow()

        assertTrue(sm.applyCommand(ctx, ActionId("d1"), deal.command) is GameTransitionOutcome.Applied)
        assertEquals(HokmPhase.TRUMP_SELECTION, sm.state.phase)

        // HPKE isolation: Hakem has 5 cards; non-Hakem sees 0; other key cannot decrypt Hakem initial 5
        val hakemInitial = HokmDealGenerator.openLocalHand(roomId, sm.state, hakemId, keys.getValue(hakemId), sealer).getOrThrow()
        assertEquals(5, hakemInitial.cards.size)

        val nonHakemId = players.first { it.playerId != hakemId }.playerId
        val nonHakemInitial = HokmDealGenerator.openLocalHand(roomId, sm.state, nonHakemId, keys.getValue(nonHakemId), sealer).getOrThrow()
        assertEquals(0, nonHakemInitial.cards.size)

        val crossDecrypt = CardDeckHpkeEngine.openSealedInitialHand(
            context = HokmDealGenerator.deckContext(roomId, sm.state.matchId, 1),
            deckEpoch = 1,
            localPlayerId = hakemId,
            ciphertext = sm.state.sealedInitialHandsByPlayer.getValue(hakemId),
            localHpkeKeyPair = keys.getValue(nonHakemId),
            sealerHook = sealer
        )
        assertTrue(crossDecrypt.isFailure)

        // Non-Hakem trying to select trump must be rejected
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("bad-trump"),
                HokmCommand.SelectTrumpSuit(nonHakemId, PlayingSuit.SPADES, 1_100L)
            ) is GameTransitionOutcome.Rejected
        )

        // Hakem picks trump
        assertTrue(
            sm.applyCommand(
                ctx,
                ActionId("trump"),
                HokmCommand.SelectTrumpSuit(hakemId, PlayingSuit.SPADES, 1_200L)
            ) is GameTransitionOutcome.Applied
        )
        assertEquals(HokmPhase.REMAINING_DEAL_PENDING, sm.state.phase)
        assertEquals(PlayingSuit.SPADES, sm.state.trumpSuit)

        val entriesByRef = HokmDealGenerator.openDealerSlotEntries(
            roomId = roomId,
            matchState = sm.state,
            dealerPlayerId = PlayerId("p1"),
            dealerHpkeKeyPair = keys.getValue(PlayerId("p1")),
            sealerHook = sealer
        ).getOrThrow()
        val remCmd = HokmDealGenerator.sealRemainingDeal(
            roomId = roomId,
            matchState = sm.state,
            entriesBySlotRef = entriesByRef,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_300L,
            sealerHook = sealer
        ).getOrThrow()

        assertTrue(sm.applyCommand(ctx, ActionId("rem"), remCmd) is GameTransitionOutcome.Applied)
        assertEquals(HokmPhase.PLAYING, sm.state.phase)
        assertEquals(hakemId, sm.state.currentTurnPlayerId)
        for (p in players) {
            val hand = HokmDealGenerator.openLocalHand(roomId, sm.state, p.playerId, keys.getValue(p.playerId), sealer).getOrThrow()
            assertEquals(13, hand.cards.size)
        }

        // Verify rank strength ordering (Ace > King > 2) and trump beating Ace of lead suit
        assertTrue(HokmRules.rankStrength(PlayingRank.ACE) > HokmRules.rankStrength(PlayingRank.KING))
        assertTrue(
            HokmRules.cardBeats(
                candidate = StandardPlayingCard.fromCode("S_2"),
                currentBest = StandardPlayingCard.fromCode("H_A"),
                leadSuit = PlayingSuit.HEARTS,
                trumpSuit = PlayingSuit.SPADES
            )
        )
    }

    @Test
    fun followSuitViolation_andWrongTurn_andForgedProof_areRejected() {
        val players = makeParticipants(4)
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val sm = HokmStateMachine(HokmConfig(), players, matchSeed)
        val hakem = sm.state.hakemPlayerId!!
        val seatOrder = sm.state.seatOrder
        val hIdx = seatOrder.indexOf(hakem)
        val nextSeat = seatOrder[(hIdx + 1) % 4]
        val seat2 = seatOrder[(hIdx + 2) % 4]
        val seat3 = seatOrder[(hIdx + 3) % 4]

        val deckWithoutSpecials = HokmConstants.deckCodesForPlayerCount(4).toMutableList()
        val hakem5 = listOf("H_A", "H_2", "S_A", "S_K", "S_Q")
        val hakemRem = listOf("C_A", "C_K", "C_Q", "C_J", "C_10", "C_9", "D_A", "D_K")
        // nextSeat gets NO Hearts on Trick 1? Instead give nextSeat Hearts AND Clubs; have nextSeat fail to follow Diamonds later?
        // Actually simpler: On trick 1 Hakem leads HEARTS ("H_A"); nextSeat plays CLUBS ("C_2") -> void in HEARTS recorded!
        // On trick 2 Hakem leads HEARTS ("H_2"); nextSeat tries to play "H_K" -> MUST BE REJECTED with follow-suit violation!
        val next13 = listOf("H_K", "C_2", "C_3", "C_4", "C_5", "C_6", "C_7", "D_2", "D_3", "D_4", "D_5", "D_6", "D_7")
        val used = (hakem5 + hakemRem + next13).toSet()
        val rest = deckWithoutSpecials.filterNot { it in used }
        val remMap = mapOf(
            hakem to hakemRem,
            nextSeat to next13,
            seat2 to rest.subList(0, 13),
            seat3 to rest.subList(13, 26)
        )
        val (dealCmd, entriesByRef) = syntheticDeal(sm.state.matchId, 1, seatOrder, PlayerId("p1"), hakem, hakem5, remMap, pubKeys)
        assertTrue(sm.applyCommand(ctx, ActionId("d"), dealCmd) is GameTransitionOutcome.Applied)
        assertTrue(sm.applyCommand(ctx, ActionId("t"), HokmCommand.SelectTrumpSuit(hakem, PlayingSuit.SPADES, 1_100L)) is GameTransitionOutcome.Applied)
        val remCmd = HokmDealGenerator.sealRemainingDeal(roomId, sm.state, entriesByRef, pubKeys, 1_200L, sealer).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("r"), remCmd) is GameTransitionOutcome.Applied)

        val hands = openEntriesMap(sm, keys)
        // Wrong turn rejected
        val nextCard = hands.getValue(nextSeat).first()
        assertEquals(
            GameTransitionOutcome.Rejected("HOKM_NOT_PLAYERS_TURN"),
            sm.applyCommand(ctx, ActionId("wt"), HokmCommand.PlayCard(nextSeat, nextCard.toSecretEntry(), 1_300L))
        )

        // Forged proof rejected
        val forgedEntry = hands.getValue(hakem).first().toSecretEntry().copy(cardCode = "D_2")
        assertEquals(
            GameTransitionOutcome.Rejected("HOKM_FORGED_CARD_PROOF"),
            sm.applyCommand(ctx, ActionId("fp"), HokmCommand.PlayCard(hakem, forgedEntry, 1_350L))
        )

        // Trick 1: hakem leads H_A
        val hAce = hands.getValue(hakem).first { it.card == StandardPlayingCard.fromCode("H_A") }
        assertTrue(sm.applyCommand(ctx, ActionId("p1"), HokmCommand.PlayCard(hakem, hAce.toSecretEntry(), 1_400L)) is GameTransitionOutcome.Applied)

        // nextSeat illegally claims void in HEARTS by playing C_2 while actually holding H_K
        val cTwo = hands.getValue(nextSeat).first { it.card == StandardPlayingCard.fromCode("C_2") }
        assertTrue(sm.applyCommand(ctx, ActionId("p2"), HokmCommand.PlayCard(nextSeat, cTwo.toSecretEntry(), 1_500L)) is GameTransitionOutcome.Applied)

        // Complete trick 1 legally with seat2 and seat3
        val s2Card = hands.getValue(seat2).first()
        assertTrue(sm.applyCommand(ctx, ActionId("p3"), HokmCommand.PlayCard(seat2, s2Card.toSecretEntry(), 1_600L)) is GameTransitionOutcome.Applied)
        val s3Card = hands.getValue(seat3).first()
        assertTrue(sm.applyCommand(ctx, ActionId("p4"), HokmCommand.PlayCard(seat3, s3Card.toSecretEntry(), 1_700L)) is GameTransitionOutcome.Applied)

        // If hakem won trick 1 (verify H_A wins unless seat2/3 trumped), wait: make sure seat2/3 don't win by picking non-spade non-heart if needed,
        // or let winner lead trick 2; if hakem won (if neither played spade) hakem leads H_2, or simply verify voidSuits recorded HEARTS!
        assertTrue(PlayingSuit.HEARTS in sm.state.voidSuitsByPlayer.getValue(nextSeat))

        // Wait until nextSeat's turn (even if seat2/3 trumped trick 1, play lowest legal until nextSeat tries H_K)
        var step = 10
        while (sm.state.currentTurnPlayerId != nextSeat) {
            val turnPid = sm.state.currentTurnPlayerId!!
            val currentHand = openEntriesMap(sm, keys).getValue(turnPid)
            val pick = currentHand.first { it.card.suit != PlayingSuit.HEARTS && it.card.suit !in sm.state.voidSuitsByPlayer[turnPid].orEmpty() }
            assertTrue(sm.applyCommand(ctx, ActionId("fill-$step"), HokmCommand.PlayCard(turnPid, pick.toSecretEntry(), 1_800L + step)) is GameTransitionOutcome.Applied)
            step++
        }
        val hKing = openEntriesMap(sm, keys).getValue(nextSeat).first { it.card == StandardPlayingCard.fromCode("H_K") }
        assertEquals(
            GameTransitionOutcome.Rejected("HOKM_FOLLOW_SUIT_VIOLATION"),
            sm.applyCommand(ctx, ActionId("renig-caught"), HokmCommand.PlayCard(nextSeat, hKing.toSecretEntry(), 2_000L))
        )
    }

    @Test
    fun fourPlayerScoring_awardsKot2_HakemKot3_andRotatesHakemCorrectly() {
        val players = makeParticipants(4)
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        // Start a fresh match with targetMatchPoints = 5
        val sm = HokmStateMachine(HokmConfig(targetMatchPoints = 5, kotPoints = 2, hakemKotPoints = 3), players, matchSeed)
        val hakem1 = sm.state.hakemPlayerId!!
        val seatOrder = sm.state.seatOrder
        val hIdx = seatOrder.indexOf(hakem1)
        val partner1 = seatOrder[(hIdx + 2) % 4]
        val oppA = seatOrder[(hIdx + 1) % 4]
        val oppB = seatOrder[(hIdx + 3) % 4]

        // Hand 1: Hakem picks SPADES and sweeps 7-0 (Kot -> +2, Hakem stays)
        // Give Hakem top 7 Spades (A, K, Q, J, 10, 9, 8) + 6 other cards
        val h5 = listOf("S_A", "S_K", "S_Q", "S_J", "S_10")
        val hRem = listOf("S_9", "S_8", "D_2", "D_3", "D_4", "D_5", "C_2", "C_3")
        val usedByHakem = (h5 + hRem).toSet()
        val nonTrumpDeck = HokmConstants.deckCodesForPlayerCount(4)
            .filterNot { it in usedByHakem }
            .sortedBy { StandardPlayingCard.fromCode(it).suit == PlayingSuit.SPADES } // Put non-trumps first so opponents don't trump Hakem's spades!
        val remMap = mapOf(
            hakem1 to hRem,
            oppA to nonTrumpDeck.subList(0, 13),
            partner1 to nonTrumpDeck.subList(13, 26),
            oppB to nonTrumpDeck.subList(26, 39)
        )
        val (d1, entries1) = syntheticDeal(sm.state.matchId, 1, seatOrder, PlayerId("p1"), hakem1, h5, remMap, pubKeys)
        assertTrue(sm.applyCommand(ctx, ActionId("h1-d"), d1) is GameTransitionOutcome.Applied)
        assertTrue(sm.applyCommand(ctx, ActionId("h1-t"), HokmCommand.SelectTrumpSuit(hakem1, PlayingSuit.SPADES, 100L)) is GameTransitionOutcome.Applied)
        val r1 = HokmDealGenerator.sealRemainingDeal(roomId, sm.state, entries1, pubKeys, 200L, sealer).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("h1-r"), r1) is GameTransitionOutcome.Applied)

        var actionCounter = 0
        var timeMs = 300L
        while (sm.state.phase == HokmPhase.PLAYING) {
            val turnPid = sm.state.currentTurnPlayerId!!
            val hand = openEntriesMap(sm, keys).getValue(turnPid)
            val chosen = if (turnPid == hakem1) {
                HokmRules.legalEntries(hand, sm.state.currentTrick).first { it.card.suit == PlayingSuit.SPADES }
            } else {
                HokmRules.legalEntries(hand, sm.state.currentTrick).minBy { HokmRules.rankStrength(it.card.rank) }
            }
            assertTrue(
                sm.applyCommand(ctx, ActionId("h1-p-${actionCounter++}"), HokmCommand.PlayCard(turnPid, chosen.toSecretEntry(), timeMs))
                    is GameTransitionOutcome.Applied
            )
            timeMs += 50L
        }

        assertEquals(HokmPhase.HAND_RESULTS, sm.state.phase)
        val breakdown1 = sm.state.completedHands.last()
        assertTrue(breakdown1.isKot)
        assertFalse(breakdown1.isHakemKot)
        assertEquals(2, breakdown1.pointsAwarded)
        assertEquals(2, sm.state.cumulativeScoresByPlayer[hakem1])
        assertEquals(2, sm.state.cumulativeScoresByPlayer[partner1])
        assertEquals(0, sm.state.cumulativeScoresByPlayer[oppA])
        // Hakem remains when Hakem's team wins
        assertEquals(hakem1, sm.state.hakemPlayerId)

        // Advance to Hand 2 -> challengers sweep 7-0 against Hakem (Hakem Kot -> +3, Hakem rotates to oppA)
        assertTrue(
            sm.applyCommand(ctx, ActionId("adv-2"), HokmCommand.AdvanceToNextHand(hakem1, 1, timeMs))
                is GameTransitionOutcome.Applied
        )
        assertEquals(HokmPhase.HAND_DEAL_PENDING, sm.state.phase)
        assertEquals(2, sm.state.handIndex)

        // On Hand 2, give oppA the top 7 Diamonds & pick Hearts? No, Hakem picks SPADES while Hakem has NO Spades and NO Aces,
        // and oppA has 7 Hearts (A,K,Q,J,10,9,8) or Spades! Even easier: give Hakem only low Clubs & low Diamonds (2..6),
        // and give oppA A,K,Q,J,10,9,8 of Clubs, Hearts, Spades!
        // Trick 1: Hakem leads low Diamond (2..6) -> oppA wins with Ace/King/Trump and then leads Spades A,K,Q,J,10,9!
        val h2Initial = listOf("C_2", "C_3", "C_4", "C_5", "C_6")
        val h2Rem = listOf("D_2", "D_3", "D_4", "D_5", "D_6", "H_2", "H_3", "H_4")
        val oppA2Cards = listOf("S_A", "S_K", "S_Q", "S_J", "S_10", "S_9", "S_8", "D_A", "C_A", "C_K", "C_Q", "C_J", "C_10")
        val used2 = (h2Initial + h2Rem + oppA2Cards).toSet()
        val pool2 = HokmConstants.deckCodesForPlayerCount(4).filterNot { it in used2 }
        // Ensure partner1 has only very low cards and no spades if possible (spades 2..7 left go to oppB!)
        val spadesLeft = pool2.filter { StandardPlayingCard.fromCode(it).suit == PlayingSuit.SPADES }
        val nonSpadesLeft = pool2.filterNot { it in spadesLeft }
        val partner2Cards = nonSpadesLeft.subList(0, 13)
        val oppB2Cards = (nonSpadesLeft.drop(13) + spadesLeft).take(13)

        val (d2, entries2) = syntheticDeal(
            sm.state.matchId,
            2,
            seatOrder,
            PlayerId("p1"),
            hakem1,
            h2Initial,
            mapOf(
                hakem1 to h2Rem,
                oppA to oppA2Cards,
                partner1 to partner2Cards,
                oppB to oppB2Cards
            ),
            pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("h2-d"), d2) is GameTransitionOutcome.Applied)
        assertTrue(sm.applyCommand(ctx, ActionId("h2-t"), HokmCommand.SelectTrumpSuit(hakem1, PlayingSuit.SPADES, 3_100L)) is GameTransitionOutcome.Applied)
        val r2 = HokmDealGenerator.sealRemainingDeal(roomId, sm.state, entries2, pubKeys, 3_200L, sealer).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("h2-r"), r2) is GameTransitionOutcome.Applied)

        var time2 = 3_300L
        while (sm.state.phase == HokmPhase.PLAYING) {
            val turnPid = sm.state.currentTurnPlayerId!!
            val hand = openEntriesMap(sm, keys).getValue(turnPid)
            val legal = HokmRules.legalEntries(hand, sm.state.currentTrick)
            val chosen = if (turnPid == oppA) {
                legal.maxBy {
                    (if (it.card.suit == PlayingSuit.SPADES) 100 else 0) + HokmRules.rankStrength(it.card.rank)
                }
            } else {
                legal.minBy { HokmRules.rankStrength(it.card.rank) }
            }
            assertTrue(
                sm.applyCommand(ctx, ActionId("h2-p-${actionCounter++}"), HokmCommand.PlayCard(turnPid, chosen.toSecretEntry(), time2))
                    is GameTransitionOutcome.Applied
            )
            time2 += 50L
        }

        assertEquals(HokmPhase.HAND_RESULTS, sm.state.phase)
        val breakdown2 = sm.state.completedHands.last()
        assertTrue(breakdown2.isHakemKot)
        assertFalse(breakdown2.isKot)
        assertEquals(3, breakdown2.pointsAwarded)
        assertEquals(3, sm.state.cumulativeScoresByPlayer[oppA])
        assertEquals(3, sm.state.cumulativeScoresByPlayer[oppB])
        // Challengers won -> Hakem rotates to next player after hakem1 (oppA)
        assertEquals(oppA, sm.state.hakemPlayerId)
    }

    @Test
    fun twoPlayerMatch_uses13CardsEach_andFinishesAtTargetPoints() {
        val players = makeParticipants(2)
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        val sm = HokmStateMachine(HokmConfig(targetMatchPoints = 3, kotPoints = 2, hakemKotPoints = 3), players, matchSeed)
        var step = 0
        var handNum = 1
        while (sm.state.phase != HokmPhase.MATCH_FINISHED) {
            val deal = HokmDealGenerator.generateAndSealHandDeal(
                roomId = roomId,
                matchId = sm.state.matchId,
                handIndex = handNum,
                seatOrder = sm.state.seatOrder,
                dealerPlayerId = sm.state.seatOrder.first(),
                hakemPlayerId = sm.state.hakemPlayerId!!,
                verifiedHpkeKeys = pubKeys,
                nowLogicalMs = 1_000L + step++,
                sealerHook = sealer,
                random = DeterministicRandom(200L + handNum)
            ).getOrThrow()
            assertEquals(52, deal.command.slotCommitments.size)
            assertTrue(sm.applyCommand(ctx, ActionId("2p-d-${step++}"), deal.command) is GameTransitionOutcome.Applied)

            val hakem = sm.state.hakemPlayerId!!
            val hakem5 = openEntriesMap(sm, keys).getValue(hakem)
            assertEquals(5, hakem5.size)
            val suit = HokmBotAi.chooseTrumpSuit(hakem5.map { it.card })
            assertTrue(sm.applyCommand(ctx, ActionId("2p-t-${step++}"), HokmCommand.SelectTrumpSuit(hakem, suit, 2_000L + step)) is GameTransitionOutcome.Applied)

            val entries = HokmDealGenerator.openDealerSlotEntries(roomId, sm.state, sm.state.seatOrder.first(), keys.getValue(sm.state.seatOrder.first()), sealer).getOrThrow()
            val rem = HokmDealGenerator.sealRemainingDeal(roomId, sm.state, entries, pubKeys, 3_000L + step++, sealer).getOrThrow()
            assertTrue(sm.applyCommand(ctx, ActionId("2p-r-${step++}"), rem) is GameTransitionOutcome.Applied)
            assertEquals(13, sm.state.handCountsByPlayer[PlayerId("p1")])
            assertEquals(13, sm.state.handCountsByPlayer[PlayerId("p2")])

            while (sm.state.phase == HokmPhase.PLAYING) {
                val turn = sm.state.currentTurnPlayerId!!
                val hand = openEntriesMap(sm, keys).getValue(turn)
                val pick = HokmBotAi.chooseCard(sm.state, turn, hand)!!
                assertTrue(sm.applyCommand(ctx, ActionId("2p-p-${step++}"), HokmCommand.PlayCard(turn, pick.toSecretEntry(), 4_000L + step)) is GameTransitionOutcome.Applied)
            }

            if (sm.state.phase == HokmPhase.HAND_RESULTS) {
                assertTrue(sm.applyCommand(ctx, ActionId("2p-a-${step++}"), HokmCommand.AdvanceToNextHand(PlayerId("p1"), handNum, 5_000L + step)) is GameTransitionOutcome.Applied)
                handNum++
            }
        }
        assertEquals(HokmPhase.MATCH_FINISHED, sm.state.phase)
        assertTrue(sm.isMatchFinished)
        assertEquals(2, sm.finalStandings.size)
        assertTrue(sm.finalStandings.first().totalScore >= 3)
    }

    @Test
    fun threePlayerMatch_endsEarlyWhenGuaranteed_andDrawsOnTopTieAfter17Tricks() {
        val players = makeParticipants(3)
        val keys = players.associate { it.playerId to PrivatePayloadSealer.generateRecipientKeyPair() }
        val pubKeys = keys.mapValues { it.value.exportPublicKey() }
        val ctx = sessionCtx(players)

        // Part A: Tie 6-6-5 after all 17 tricks -> draw (0 points) + Hakem rotates
        val sm = HokmStateMachine(HokmConfig(targetMatchPoints = 3), players, matchSeed)
        val seats = sm.state.seatOrder
        val hakem = sm.state.hakemPlayerId!!
        val s1 = seats[(seats.indexOf(hakem) + 1) % 3]
        val s2 = seats[(seats.indexOf(hakem) + 2) % 3]

        // Distribute tricks deterministically in 51-card deck (no C_2):
        // Give hakem all SPADES high cards to win tricks 1..6,
        // Give s1 6 Clubs wins (on tricks 7..12),
        // Give s2 5 Diamonds wins (on tricks 13..17).
        // Construct exact 17-card hands by trick order:
        // Actually simpler: make hakem have A..9 of Hearts (tricks 1..6, H=trump? No, Hearts trump gives 6 trumps -> let trump=HEARTS):
        // Trick 1..6: hakem holds H_A,H_K,H_Q,H_J,H_10,H_9 (6 cards),
        //             s1 holds D_A,D_K,D_Q,D_J,D_10,D_9 (6 winning Clubs/Diamonds if led? Wait: trick winner leads next trick!).
        // Think: Trick 1..5 won by hakem (6 tricks): on Trick 6 hakem plays LAST Heart winning card, wait then hakem leads Trick 7 ->
        // if hakem leads S_2 on Trick 7 and s1 has S_A, s1 wins Trick 7 and takes the lead!
        val hakemCards = listOf(
            "H_A", "H_K", "H_Q", "H_J", "H_10", "H_9", // 6 guaranteed Heart trumps (tricks 1..6)
            "S_2", "S_3", "S_4", "S_5", "S_6", "S_7",   // 6 low Spades (tricks 7..12 won by s1)
            "C_3", "C_4", "C_5", "C_6", "C_7"           // 5 low Clubs (tricks 13..17 won by s2)
        )
        val s1Cards = listOf(
            "D_2", "D_3", "D_4", "D_5", "D_6", "D_7",   // 6 low Diamonds (discarded on hakem's Hearts/whatever)
            "S_A", "S_K", "S_Q", "S_J", "S_10", "S_9",  // 6 high Spades (win tricks 7..12)
            "C_8", "C_9", "C_10", "C_J", "D_8"          // lower than s2's C_A,C_K,C_Q,H_8,H_7? Wait: s2 gets C_A,C_K,C_Q,C_J... let's avoid overlap!
        )
        val usedCheck = (hakemCards + s1Cards)
        // Wait make sure C_J isn't duplicated and avoid needing D_8 vs H! Check remaining cards carefully:
        val all51 = HokmConstants.deckCodesForPlayerCount(3)
        // Let's cleanly partition all 51 cards:
        // Hearts (13): hakem(A,K,Q,J,10,9), s2(8,7,6,5,4), s1(3,2)
        // Spades (13): s1(A,K,Q,J,10,9), s2(8,7), hakem(6,5,4,3,2)
        // Clubs (12, no C_2): s2(A,K,Q,J,10,9,8), s1(7,6,5), hakem(4,3) -> wait check counts!
        // Diamonds (13): remainder!
        val hAll = listOf("H_A", "H_K", "H_Q", "H_J", "H_10", "H_9", "H_8", "H_7", "H_6", "H_5", "H_4", "H_3", "H_2")
        val sAll = listOf("S_A", "S_K", "S_Q", "S_J", "S_10", "S_9", "S_8", "S_7", "S_6", "S_5", "S_4", "S_3", "S_2")
        val cAll = listOf("C_A", "C_K", "C_Q", "C_J", "C_10", "C_9", "C_8", "C_7", "C_6", "C_5", "C_4", "C_3")
        val dAll = listOf("D_A", "D_K", "D_Q", "D_J", "D_10", "D_9", "D_8", "D_7", "D_6", "D_5", "D_4", "D_3", "D_2")

        // Give s2 NO Hearts & NO Spades? Better: hakem wins tricks 1..6 using H_A..H_9 (lead Hearts).
        // s1 has H_3,H_2 ->Wait if s1/s2 run out of Hearts on tricks 3..6 they still lose to hakem's Hearts as long as trump is HEARTS!
        // For tricks 7..12, hakem leads S_6..S_2 (5 cards) -> s1 wins with S_A..S_9! And 6th win for s1: S_J,S_10,S_9,S_8,S_7?
        // Actually give hakem: 6 Hearts (A..9), 6 Spades (7..2), 5 Clubs (7..3) = 17 cards.
        val hHand = listOf("H_A", "H_K", "H_Q", "H_J", "H_10", "H_9") +
            listOf("S_7", "S_6", "S_5", "S_4", "S_3", "S_2") +
            listOf("C_7", "C_6", "C_5", "C_4", "C_3")
        // Give s1: 2 Hearts (3,2), 6 Spades (A..9), 9 low Diamonds (10..2) = 17 cards.
        val s1Hand = listOf("H_3", "H_2") +
            listOf("S_A", "S_K", "S_Q", "S_J", "S_10", "S_9") +
            listOf("D_10", "D_9", "D_8", "D_7", "D_6", "D_5", "D_4", "D_3", "D_2")
        // s2 gets remaining 17 cards: Hearts(8..4 [5]), Spades(8 [1]), Clubs(A..8 [7]), Diamonds(A..J [4]) = 17 cards!
        val s2Hand = all51.filterNot { it in hHand || it in s1Hand }
        assertEquals(17, hHand.size)
        assertEquals(17, s1Hand.size)
        assertEquals(17, s2Hand.size)

        val (d1, entries1) = syntheticDeal(
            sm.state.matchId,
            1,
            seats,
            PlayerId("p1"),
            hakem,
            hHand.take(5),
            mapOf(hakem to hHand.drop(5), s1 to s1Hand, s2 to s2Hand),
            pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("3p-d1"), d1) is GameTransitionOutcome.Applied)
        assertTrue(sm.applyCommand(ctx, ActionId("3p-t1"), HokmCommand.SelectTrumpSuit(hakem, PlayingSuit.HEARTS, 100L)) is GameTransitionOutcome.Applied)
        val r1 = HokmDealGenerator.sealRemainingDeal(roomId, sm.state, entries1, pubKeys, 200L, sealer).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("3p-r1"), r1) is GameTransitionOutcome.Applied)

        // Note: On trick 13, s1 leads D_10..D_2 (s1 has D_10..D_2 and no Clubs! Wait: if s1 leads D_2 and hakem discards Clubs while s2 wins with D_A..D_J -> 4 tricks, and s2 still has H_8..H_4 to trump! s2 wins tricks 13..17 = 5 tricks!)
        // Even better: hakem plays highest when leading tricks 1..6 (H_A..H_9), on trick 7+ hakem plays S_7..S_2 while s1 plays S_A..S_9 (wait on trick 7..12, s2 has 1 Spade S_8 and 5 Hearts H_8..H_4 — make sure s2 doesn't trump s1's Spades until trick 13! s2 dumps non-trump Clubs C_8..C_Q first when void, reserving Hearts for trick 13..17!).
        var step = 0
        while (sm.state.phase == HokmPhase.PLAYING) {
            val turn = sm.state.currentTurnPlayerId!!
            val hand = openEntriesMap(sm, keys).getValue(turn)
            val legal = HokmRules.legalEntries(hand, sm.state.currentTrick)
            val trickNum = sm.state.completedTricksCount + 1
            val pick = when (turn) {
                hakem -> {
                    when {
                        trickNum <= 6 -> legal.first { it.card.suit == PlayingSuit.HEARTS }
                        else -> legal.minBy { (if (it.card.suit == PlayingSuit.SPADES) 0 else 20) + HokmRules.rankStrength(it.card.rank) }
                    }
                }
                s1 -> {
                    when {
                        trickNum in 7..12 -> legal.firstOrNull { it.card.suit == PlayingSuit.SPADES } ?: legal.minBy { HokmRules.rankStrength(it.card.rank) }
                        else -> legal.minBy { HokmRules.rankStrength(it.card.rank) }
                    }
                }
                else -> {
                    // s2: for tricks 1..12 play lowest non-Heart legal card; for tricks 13..17 play highest (Heart/Diamond)
                    if (trickNum <= 12) {
                        legal.minBy { (if (it.card.suit == PlayingSuit.HEARTS) 100 else 0) + HokmRules.rankStrength(it.card.rank) }
                    } else {
                        legal.maxBy { (if (it.card.suit == PlayingSuit.HEARTS) 100 else 0) + HokmRules.rankStrength(it.card.rank) }
                    }
                }
            }
            assertTrue(sm.applyCommand(ctx, ActionId("3p-p-${step++}"), HokmCommand.PlayCard(turn, pick.toSecretEntry(), 300L + step)) is GameTransitionOutcome.Applied)
        }

        assertEquals(HokmPhase.HAND_RESULTS, sm.state.phase)
        val tieBreakdown = sm.state.completedHands.last()
        assertEquals(17, sm.state.completedTricksCount)
        assertTrue(tieBreakdown.isDraw)
        assertEquals(0, tieBreakdown.pointsAwarded)
        assertEquals(6, sm.state.tricksWonByPlayer[hakem])
        assertEquals(6, sm.state.tricksWonByPlayer[s1])
        assertEquals(5, sm.state.tricksWonByPlayer[s2])
        // Hakem rotates on draw
        assertEquals(s1, sm.state.hakemPlayerId)

        // Part B: 3P early guaranteed win + Kot when new Hakem (s1) gets 9 tricks while another player has 0
        assertTrue(sm.applyCommand(ctx, ActionId("3p-adv"), HokmCommand.AdvanceToNextHand(hakem, 1, 9_000L)) is GameTransitionOutcome.Applied)
        val newHakem = sm.state.hakemPlayerId!!
        val o1 = seats[(seats.indexOf(newHakem) + 1) % 3]
        val o2 = seats[(seats.indexOf(newHakem) + 2) % 3]

        // Give newHakem ALL 13 Hearts + S_A, S_K, S_Q, S_J (17 cards), and choose HEARTS as trump -> newHakem wins every trick 1..9!
        // At trick 9: newHakem has 9 tricks, others have 0, remainingTricks = 8 -> 9 > 0 + 8 -> guaranteed winner early!
        val nhHand = hAll + listOf("S_A", "S_K", "S_Q", "S_J")
        val remaining3p = all51.filterNot { it in nhHand }
        val o1Hand = remaining3p.subList(0, 17)
        val o2Hand = remaining3p.subList(17, 34)

        val (d2, entries2) = syntheticDeal(
            sm.state.matchId,
            2,
            seats,
            PlayerId("p1"),
            newHakem,
            nhHand.take(5),
            mapOf(newHakem to nhHand.drop(5), o1 to o1Hand, o2 to o2Hand),
            pubKeys
        )
        assertTrue(sm.applyCommand(ctx, ActionId("3p-d2"), d2) is GameTransitionOutcome.Applied)
        assertTrue(sm.applyCommand(ctx, ActionId("3p-t2"), HokmCommand.SelectTrumpSuit(newHakem, PlayingSuit.HEARTS, 9_100L)) is GameTransitionOutcome.Applied)
        val r2 = HokmDealGenerator.sealRemainingDeal(roomId, sm.state, entries2, pubKeys, 9_200L, sealer).getOrThrow()
        assertTrue(sm.applyCommand(ctx, ActionId("3p-r2"), r2) is GameTransitionOutcome.Applied)

        while (sm.state.phase == HokmPhase.PLAYING) {
            val turn = sm.state.currentTurnPlayerId!!
            val hand = openEntriesMap(sm, keys).getValue(turn)
            val pick = HokmRules.legalEntries(hand, sm.state.currentTrick).maxBy { HokmRules.rankStrength(it.card.rank) }
            assertTrue(sm.applyCommand(ctx, ActionId("3p-b-${step++}"), HokmCommand.PlayCard(turn, pick.toSecretEntry(), 9_300L + step)) is GameTransitionOutcome.Applied)
        }

        assertEquals(HokmPhase.HAND_RESULTS, sm.state.phase)
        assertEquals(9, sm.state.completedTricksCount) // Stopped early before trick 17!
        val kot3p = sm.state.completedHands.last()
        assertFalse(kot3p.isDraw)
        assertTrue(kot3p.isKot)
        assertEquals(2, kot3p.pointsAwarded)
        assertEquals(newHakem, kot3p.winningPlayerIds.single())
    }
}
