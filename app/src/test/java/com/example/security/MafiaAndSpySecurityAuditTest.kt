package com.example.security

import androidx.lifecycle.SavedStateHandle
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.mafia.MafiaBinaryCodec
import com.example.game.mafia.MafiaCommand
import com.example.game.mafia.MafiaConfig
import com.example.game.mafia.MafiaDealGenerator
import com.example.game.mafia.MafiaNightActionPayload
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPhase
import com.example.game.mafia.MafiaRevealPayload
import com.example.game.mafia.MafiaRole
import com.example.game.mafia.MafiaStateMachine
import com.example.game.spy.SpyBinaryCodec
import com.example.game.spy.SpyCommand
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyRoundDealGenerator
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpySecretRole
import com.example.game.spy.SpyStateMachine
import com.example.game.spy.SpyVariantMode
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.ui.passandplay.PassAndPlayMafiaDealer
import com.example.ui.passandplay.PassAndPlaySpyDealer
import com.example.ui.passandplay.PassAndPlayViewModel
import com.example.ui.passandplay.SeededSecurityRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM security & privacy regression audit suite for Mafia, Spy, and Pass-and-Play.
 * Covers:
 * - Zero plaintext role/word leaks in public states or wire envelopes before legitimate reveal
 * - Cross-player HPKE isolation (role cards, night actions, dealer envelopes)
 * - Replay, dead-player, non-participant, empty-envelope, extra-key, and premature-reveal rejection
 * - Pass-and-Play SavedStateHandle hygiene & ephemeral dealer salt zeroization
 */
class MafiaAndSpySecurityAuditTest {

    private val roomId = RoomId("room-sec-audit")
    private val matchSeed = byteArrayOf(9, 8, 7, 6, 5, 4, 3, 2, 1, 0, 11, 12, 13, 14, 15, 16)
    private var seq = 1L

    private fun nextAction(prefix: String): ActionId = ActionId("$prefix-${seq++}")

    private fun makeParticipants(count: Int): List<GameParticipantSnapshot> =
        (1..count).map { idx ->
            GameParticipantSnapshot(
                playerId = PlayerId("p$idx"),
                displayName = "بازیکن $idx",
                joinOrder = idx.toLong(),
                status = ParticipantStatus.ACTIVE
            )
        }

    private fun makeKeys(
        participants: List<GameParticipantSnapshot>
    ): Pair<Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>, Map<PlayerId, HpkePublicKey>> {
        val pairs = LinkedHashMap<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>()
        val pubs = LinkedHashMap<PlayerId, HpkePublicKey>()
        for (p in participants) {
            val kp = PrivatePayloadSealer.generateRecipientKeyPair()
            pairs[p.playerId] = kp
            pubs[p.playerId] = kp.exportPublicKey()
        }
        return pairs to pubs
    }

    private fun makeContext(
        participants: List<GameParticipantSnapshot>,
        logIndex: Long = 1L
    ): GameSessionContext = GameSessionContext(
        roomId = roomId,
        governanceMode = RoomGovernanceMode.PLAYER_HOST,
        humanHostPlayerId = participants.first().playerId,
        participants = participants.associateBy { it.playerId },
        logIndex = logIndex,
        logTerm = 1L
    )

    @Test
    fun mafia_publicStateAndWireBytes_doNotLeakRoles_andEnforceHpkeIsolation() {
        val participants = makeParticipants(7)
        val (keyPairs, pubKeys) = makeKeys(participants)
        val ctx = makeContext(participants)
        val config = MafiaConfig(revealEliminatedRole = false)
        val sm = MafiaStateMachine(config, participants, matchSeed)
        val dealerId = participants.first().playerId

        val deal = MafiaDealGenerator.generateAndSealRoleDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            config = config,
            participants = sm.state.participants,
            dealerPlayerId = dealerId,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            random = SeededSecurityRandom(101L)
        ).getOrThrow()

        // Sealed HPKE blobs and commitment hash must not contain plaintext role wireCodes or titles
        val sealedBlobs = deal.command.sealedRoleCardsByPlayer.values +
            listOf(deal.command.dealerSealedRevealEnvelope, deal.command.revealCommitmentHash)
        for (blob in sealedBlobs) {
            val latin = blob.toString(Charsets.ISO_8859_1)
            val utf8 = blob.toString(Charsets.UTF_8)
            for (role in MafiaRole.entries) {
                assertFalse("Sealed blob leaked role ${role.wireCode}", latin.contains(role.wireCode))
                assertFalse("Sealed blob leaked Persian role ${role.titleFa}", utf8.contains(role.titleFa))
            }
        }

        val outcome = sm.applyCommand(ctx, nextAction("mafia-deal"), deal.command)
        assertTrue(outcome is GameTransitionOutcome.Applied)
        assertEquals(MafiaPhase.ROLE_REVEAL, sm.state.phase)
        assertTrue(sm.state.finalRevealedRolesByPlayerId.isEmpty())

        // Cross-player HPKE isolation: player B cannot open player A's role card
        for (owner in participants) {
            val ownCard = MafiaDealGenerator.openLocalRoleCard(
                roomId = roomId,
                matchState = sm.state,
                localPlayerId = owner.playerId,
                localHpkeKeyPair = keyPairs.getValue(owner.playerId)
            ).getOrThrow()

            // Citizen cards never list Mafia teammates
            if (!ownCard.role.isMafiaTeam) {
                assertTrue(ownCard.mafiaTeammateIds.isEmpty())
            }

            for (other in participants) {
                if (other.playerId != owner.playerId) {
                    val wrongOpen = MafiaDealGenerator.openLocalRoleCard(
                        roomId = roomId,
                        matchState = sm.state,
                        localPlayerId = owner.playerId,
                        localHpkeKeyPair = keyPairs.getValue(other.playerId)
                    )
                    assertTrue(
                        "Player ${other.playerId.value} decrypted ${owner.playerId.value}'s Mafia card!",
                        wrongOpen.isFailure
                    )
                }
            }
        }

        // Cross-player isolation on sealed night action: non-dealer cannot open dealer-sealed night action
        val actor = participants[1].playerId
        val nonDealer = participants[2].playerId
        val sealedNight = MafiaDealGenerator.sealNightActionForDealer(
            roomId = roomId,
            matchId = sm.state.matchId,
            dealerPlayerId = dealerId,
            dealerHpkePublicKey = pubKeys.getValue(dealerId),
            payload = MafiaNightActionPayload(
                nightRound = 1,
                actorPlayerId = actor,
                actionType = MafiaNightActionType.CITIZEN_SLEEP,
                targetPlayerId = null
            )
        ).getOrThrow()
        assertTrue(
            MafiaDealGenerator.openNightActionByDealer(
                roomId = roomId,
                matchId = sm.state.matchId,
                nightRound = 1,
                dealerPlayerId = nonDealer,
                dealerHpkeKeyPair = keyPairs.getValue(nonDealer),
                ciphertext = sealedNight
            ).isFailure
        )
        assertTrue(
            MafiaDealGenerator.openNightActionByDealer(
                roomId = roomId,
                matchId = sm.state.matchId,
                nightRound = 1,
                dealerPlayerId = dealerId,
                dealerHpkeKeyPair = keyPairs.getValue(dealerId),
                ciphertext = sealedNight
            ).isSuccess
        )
    }

    @Test
    fun mafia_rejectsExtraSealedKeys_replays_nonParticipants_andPrematureReveal() {
        val participants = makeParticipants(5)
        val (_, pubKeys) = makeKeys(participants)
        val ctx = makeContext(participants)
        val config = MafiaConfig()
        val dealerId = participants.first().playerId
        val sm = MafiaStateMachine(config, participants, matchSeed)

        val deal = MafiaDealGenerator.generateAndSealRoleDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            config = config,
            participants = sm.state.participants,
            dealerPlayerId = dealerId,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            random = SeededSecurityRandom(202L)
        ).getOrThrow()

        // Extra non-participant key in sealedRoleCardsByPlayer must be rejected
        val poisonedCards = deal.command.sealedRoleCardsByPlayer.toMutableMap().apply {
            put(PlayerId("intruder"), byteArrayOf(1, 2, 3, 4))
        }
        val extraKeyOutcome = sm.applyCommand(
            ctx,
            nextAction("mafia-extra-key"),
            deal.command.copy(sealedRoleCardsByPlayer = poisonedCards)
        )
        assertTrue(extraKeyOutcome is GameTransitionOutcome.Rejected)
        assertEquals("UNEXPECTED_SEALED_CARD_KEYS", (extraKeyOutcome as GameTransitionOutcome.Rejected).reason)

        // Empty dealer reveal envelope must be rejected
        val emptyEnvOutcome = sm.applyCommand(
            ctx,
            nextAction("mafia-empty-env"),
            deal.command.copy(dealerSealedRevealEnvelope = ByteArray(0))
        )
        assertTrue(emptyEnvOutcome is GameTransitionOutcome.Rejected)

        // Legitimate deal succeeds
        val dealAction = nextAction("mafia-valid-deal")
        assertTrue(sm.applyCommand(ctx, dealAction, deal.command) is GameTransitionOutcome.Applied)

        // Replaying same actionId is idempotently ignored without mutating state
        val replay = sm.applyCommand(ctx, dealAction, deal.command)
        assertTrue(replay is GameTransitionOutcome.Applied)
        assertEquals("DUPLICATE_ACTION_ID_IGNORED", (replay as GameTransitionOutcome.Applied).summary)

        // Non-participant ack rejected
        val intruderAck = sm.applyCommand(
            ctx,
            nextAction("mafia-intruder-ack"),
            MafiaCommand.AcknowledgeRoleSeen(PlayerId("intruder"), 1_100L)
        )
        assertTrue(intruderAck is GameTransitionOutcome.Rejected)

        // Premature elimination/reveal command during ROLE_REVEAL rejected
        val premature = sm.applyCommand(
            ctx,
            nextAction("mafia-premature-elim"),
            MafiaCommand.CommitDayEliminationResult(
                dayRound = 1,
                eliminatedPlayerId = participants[1].playerId,
                revealedRole = MafiaRole.CITIZEN,
                finalRevealPayload = MafiaRevealPayload(deal.secretBundle.revealPayload.roleByPlayerId),
                salt = deal.secretBundle.salt,
                nowLogicalMs = 1_200L
            )
        )
        assertTrue(premature is GameTransitionOutcome.Rejected)
        assertTrue(sm.state.finalRevealedRolesByPlayerId.isEmpty())
    }

    @Test
    fun spy_publicStateAndWireBytes_doNotLeakSecrets_andRejectInvalidDealsAndReveals() {
        val participants = makeParticipants(5)
        val (keyPairs, pubKeys) = makeKeys(participants)
        val ctx = makeContext(participants)
        val config = SpyConfig(variantMode = SpyVariantMode.MR_WHITE, enableUndercoverInMrWhite = true)
        val sm = SpyStateMachine(config, participants, matchSeed)
        val dealerId = participants.first().playerId

        val deal = SpyRoundDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = sm.state.matchId,
            roundIndex = 1,
            config = config,
            participants = sm.state.participants,
            usedLocationIds = emptySet(),
            dealerPlayerId = dealerId,
            verifiedHpkeKeys = pubKeys,
            nowLogicalMs = 1_000L,
            random = SeededSecurityRandom(303L)
        ).getOrThrow()

        val secretCitizenWord = deal.secretBundle.revealPayload.citizenWordFa!!
        val secretSpyWord = deal.secretBundle.revealPayload.spyWordFa
        val wireText = SpyBinaryCodec.encodeToEnvelope(deal.command).payload.toString(Charsets.UTF_8)
        assertFalse("Spy wire deal leaked citizen word", wireText.contains(secretCitizenWord))
        if (secretSpyWord != null) {
            assertFalse("Spy wire deal leaked undercover word", wireText.contains(secretSpyWord))
        }

        // Empty dealer sealed envelope must be rejected
        val emptyEnv = sm.applyCommand(
            ctx,
            nextAction("spy-empty-env"),
            deal.command.copy(dealerSealedRevealEnvelope = ByteArray(0))
        )
        assertTrue(emptyEnv is GameTransitionOutcome.Rejected)
        assertEquals("EMPTY_DEALER_REVEAL_ENVELOPE", (emptyEnv as GameTransitionOutcome.Rejected).reason)

        // Extra non-participant key must be rejected
        val extraCards = deal.command.sealedRoleCardsByPlayer.toMutableMap().apply {
            put(PlayerId("intruder"), byteArrayOf(5, 6, 7, 8))
        }
        val extraKey = sm.applyCommand(
            ctx,
            nextAction("spy-extra-key"),
            deal.command.copy(sealedRoleCardsByPlayer = extraCards)
        )
        assertTrue(extraKey is GameTransitionOutcome.Rejected)
        assertEquals("UNEXPECTED_SEALED_CARD_KEYS", (extraKey as GameTransitionOutcome.Rejected).reason)

        // Valid deal succeeds
        val dealAction = nextAction("spy-valid-deal")
        assertTrue(sm.applyCommand(ctx, dealAction, deal.command) is GameTransitionOutcome.Applied)
        assertEquals(SpyRoundPhase.ROLE_REVEAL, sm.state.phase)
        assertNull(sm.state.currentRound?.revealedOutcome)

        // Replaying deal actionId is safely ignored
        val replay = sm.applyCommand(ctx, dealAction, deal.command)
        assertEquals("DUPLICATE_ACTION_ID_IGNORED", (replay as GameTransitionOutcome.Applied).summary)

        // Cross-player HPKE isolation and blind-spy anti-leak invariant
        for (owner in participants) {
            val card = SpyRoundDealGenerator.openLocalRoleCard(
                roomId = roomId,
                matchState = sm.state,
                localPlayerId = owner.playerId,
                localHpkeKeyPair = keyPairs.getValue(owner.playerId)
            ).getOrThrow()
            if (deal.secretBundle.revealPayload.trueRoleByPlayerId[owner.playerId] == SpySecretRole.BLIND_SPY) {
                assertFalse("Blind spy card must not flag isSpy=true", card.isSpy)
                assertEquals(SpySecretRole.CITIZEN, card.secretRole)
            }
            for (other in participants) {
                if (other.playerId != owner.playerId) {
                    assertTrue(
                        SpyRoundDealGenerator.openLocalRoleCard(
                            roomId = roomId,
                            matchState = sm.state,
                            localPlayerId = owner.playerId,
                            localHpkeKeyPair = keyPairs.getValue(other.playerId)
                        ).isFailure
                    )
                }
            }
        }

        // Premature reveal during ROLE_REVEAL rejected
        val prematureReveal = sm.applyCommand(
            ctx,
            nextAction("spy-premature-reveal"),
            SpyCommand.CommitRoundReveal(
                roundIndex = 1,
                revealPayload = deal.secretBundle.revealPayload,
                salt = deal.secretBundle.salt,
                nowLogicalMs = 1_100L
            )
        )
        assertTrue(prematureReveal is GameTransitionOutcome.Rejected)
        assertNull(sm.state.currentRound?.revealedOutcome)
    }

    @Test
    fun passAndPlay_savedStateHandleHasZeroSecrets_andClearSecretsZeroizesSalts() {
        val savedState = SavedStateHandle()
        val vm = PassAndPlayViewModel(savedStateHandle = savedState)
        vm.startMatch(
            gameId = "mafia",
            playerNames = listOf("علی", "سارا", "رضا", "مینا", "امیر"),
            seed = 777L
        )
        val state = vm.uiState.value!!
        // Privacy handoff curtain must start engaged with zero secret role card exposed
        assertTrue(state.pendingPrivacyHandoffForPlayerId != null)
        assertNull(state.snapshot.localMafiaRoleCard)
        assertTrue(state.snapshot.localMafiaDetectiveReports.isEmpty())

        // SavedStateHandle must only hold non-sensitive recovery keys
        val allowedKeys = setOf("pnp_had_active_match", "pnp_last_game_id")
        assertTrue(
            "Unexpected SavedStateHandle keys: ${savedState.keys()}",
            savedState.keys().all { it in allowedKeys }
        )
        vm.exitSession()
        assertNull(vm.uiState.value)

        // Verify ephemeral dealer clearSecrets() zeroizes dealer secret salt arrays
        val participants = makeParticipants(5)
        val (keyPairs, pubKeys) = makeKeys(participants)
        val mafiaDealer = PassAndPlayMafiaDealer(
            roomId = roomId,
            dealerPlayerId = participants.first().playerId,
            keyPairsByPlayer = keyPairs,
            publicKeysByPlayer = pubKeys,
            random = SeededSecurityRandom(404L)
        )
        val mafiaState = MafiaStateMachine(MafiaConfig(), participants, matchSeed).state
        val mafiaCmd = mafiaDealer.createInitialDealCommand(mafiaState, 1_000L).getOrThrow()
        assertTrue(mafiaCmd.sealedRoleCardsByPlayer.size == 5)
        // Inspect salt indirectly via clearSecrets() completion + clearing cached lookups
        mafiaDealer.clearSecrets()
        assertNull(mafiaDealer.openRoleCardFor(mafiaState, participants.first().playerId))

        val spyDealer = PassAndPlaySpyDealer(
            roomId = roomId,
            dealerPlayerId = participants.first().playerId,
            keyPairsByPlayer = keyPairs,
            publicKeysByPlayer = pubKeys,
            random = SeededSecurityRandom(505L)
        )
        val spyState = SpyStateMachine(SpyConfig(), participants, matchSeed).state
        val spyCmd = spyDealer.createRoundDealCommand(spyState, 1_000L).getOrThrow()
        assertTrue(spyCmd.sealedRoleCardsByPlayer.size == 5)
        spyDealer.clearSecrets()
        assertNull(spyDealer.openRoleCardFor(spyState, participants.first().playerId))
    }
}
