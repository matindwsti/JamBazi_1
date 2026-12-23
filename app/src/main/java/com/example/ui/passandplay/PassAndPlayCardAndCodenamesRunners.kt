package com.example.ui.passandplay

import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.chaharbarg.ChaharBargCommand
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargDealGenerator
import com.example.game.chaharbarg.ChaharBargLocalCardEntry
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.chaharbarg.ChaharBargStateMachine
import com.example.game.codenames.CodenamesCommand
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesDealGenerator
import com.example.game.codenames.CodenamesDealerSecretBundle
import com.example.game.codenames.CodenamesFullRevealPayloadCodec
import com.example.game.codenames.CodenamesMatchFinishReason
import com.example.game.codenames.CodenamesMatchState
import com.example.game.codenames.CodenamesMode
import com.example.game.codenames.CodenamesPhase
import com.example.game.codenames.CodenamesPrivateKeycard
import com.example.game.codenames.CodenamesStateMachine
import com.example.game.codenames.CodenamesTeam
import com.example.game.codenames.CodenamesTeamRole
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.core.GameTransitionOutcome
import com.example.game.core.HiddenDealContext
import com.example.game.core.HiddenStateCommitment
import com.example.game.core.HiddenStateSealerHook
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.esmfamil.PersianWordNormalizer
import com.example.game.haftkhabis.HaftKhabisCommand
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisDealGenerator
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.haftkhabis.HaftKhabisStateMachine
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCommand
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoDealGenerator
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.uno.UnoPhase
import com.example.game.uno.UnoStateMachine
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom

/**
 * Generates ephemeral per-seat HPKE keypairs for offline single-device Pass-and-Play.
 * Keys live strictly in memory and are wiped in each runner's [clearSecrets].
 */
internal fun generateEphemeralPassAndPlayKeys(
    ids: List<PlayerId>
): Pair<Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>, Map<PlayerId, HpkePublicKey>> {
    val keyPairs = LinkedHashMap<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>(ids.size)
    val pubKeys = LinkedHashMap<PlayerId, HpkePublicKey>(ids.size)
    for (pid in ids) {
        val kp = PrivatePayloadSealer.generateRecipientKeyPair()
        keyPairs[pid] = kp
        pubKeys[pid] = kp.exportPublicKey()
    }
    return keyPairs to pubKeys
}

/**
 * Routing snapshot returned by the modular card/Codenames Pass-and-Play runners.
 */
internal data class PassAndPlayRunnerRouting(
    val activePlayerId: PlayerId,
    val pendingPrivacyPlayerId: PlayerId? = null,
    val secretContextKey: String? = null,
    val modeLabelFa: String = "نوبت",
    val isMatchFinished: Boolean = false
)

/**
 * Tracks a monotonic handoff epoch so the privacy curtain locks strictly whenever:
 * - the acting human seat changes, or
 * - a new round/hand/wave begins requiring a fresh private view.
 *
 * Actions that keep the same seat active (e.g. calling UNO or deciding whether to play a
 * drawn card) intentionally stay unlocked so the player is not interrupted mid-turn.
 */
private class SeatHandoffTracker {
    private var lastSeat: PlayerId? = null
    private var lastGroupTag: String? = null
    private var epoch: Int = 0

    fun reset() {
        lastSeat = null
        lastGroupTag = null
        epoch = 0
    }

    fun contextKeyFor(prefix: String, groupTag: String, seat: PlayerId): String {
        if (lastSeat != seat || lastGroupTag != groupTag) {
            epoch++
            lastSeat = seat
            lastGroupTag = groupTag
        }
        return "$prefix:$groupTag:e$epoch:${seat.value}"
    }
}

private fun zeroByteArraysInMap(map: MutableMap<DeckSlotRef, SecretCardSlotEntry>) {
    map.values.forEach { it.salt.fill(0) }
    map.clear()
}

// =============================================================================
// 1. Codenames (کدنیمز) — 4 to 10 players (Classic 2-team Spymaster + Operatives)
// =============================================================================

internal class PassAndPlayCodenamesRunner(
    private val roomId: RoomId,
    private val orderedPlayerIds: List<PlayerId>,
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    keyPairsByPlayer: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
    publicKeysByPlayer: Map<PlayerId, HpkePublicKey>,
    private val random: SecurityRandom,
    private val nextContext: () -> GameSessionContext,
    private val nextActionId: (String) -> ActionId,
    private val nextLogicalMs: () -> Long,
    private val onOutcome: (GameTransitionOutcome) -> Unit,
    private val onErrorFa: (String) -> Unit,
    private val sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()
) {
    private val dealerPlayerId: PlayerId = orderedPlayerIds.first()
    private val keyPairs = keyPairsByPlayer.toMutableMap()
    private val publicKeys = publicKeysByPlayer.toMutableMap()
    private var dealerSecretBundle: CodenamesDealerSecretBundle? = null
    private val cachedKeycards = HashMap<PlayerId, CodenamesPrivateKeycard>()
    private val usedWordsNorm = HashSet<String>()
    private val handoffTracker = SeatHandoffTracker()

    val stateMachine: CodenamesStateMachine

    val state: CodenamesMatchState
        get() = stateMachine.state

    init {
        require(orderedPlayerIds.size in 4..10) {
            "کدنیمز تک‌گوشی برای ۴ تا ۱۰ بازیکن مجاز است."
        }
        stateMachine = CodenamesStateMachine(
            rawConfig = CodenamesConfig(
                mode = CodenamesMode.CLASSIC_TEAMS,
                turnTimerSeconds = 0
            ),
            initialParticipants = participantsList,
            matchSeed = matchSeed
        )
        // Auto-balance two teams (1 Spymaster each + evenly distributed operatives) and deal immediately.
        apply(CodenamesCommand.AutoAssignTeams(dealerPlayerId, nextLogicalMs()))
        apply(CodenamesCommand.LockTeamsToStartDeal(dealerPlayerId, nextLogicalMs()))
        runDealerSteps()
    }

    fun assignRole(targetPlayerId: PlayerId, role: CodenamesTeamRole) {
        apply(CodenamesCommand.AssignTeamRole(dealerPlayerId, targetPlayerId, role, nextLogicalMs()))
    }

    fun autoAssignTeams() {
        apply(CodenamesCommand.AutoAssignTeams(dealerPlayerId, nextLogicalMs()))
    }

    fun lockTeamsAndDeal() {
        apply(CodenamesCommand.LockTeamsToStartDeal(dealerPlayerId, nextLogicalMs()))
        runDealerSteps()
    }

    fun submitClue(clueWordFa: String, count: Int, unlockedContextKey: String?): Boolean {
        val cn = state
        val routing = computeRouting(unlockedContextKey)
        val trimmed = clueWordFa.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) {
            onErrorFa("سرنخ باید یک واژه تک‌کلمه‌ای و بدون فاصله باشد.")
            return false
        }
        val normClue = PersianWordNormalizer.normalize(trimmed)
        if (normClue.isEmpty() || ' ' in normClue) {
            onErrorFa("سرنخ باید یک کلمه معتبر بدون فاصله باشد.")
            return false
        }
        if (cn.config.enforceBoardWordClueCheck) {
            val conflict = cn.cards.firstOrNull { card ->
                if (card.isRevealedClassic) false else {
                    val normCard = PersianWordNormalizer.normalize(card.wordFa)
                    normCard.isNotEmpty() &&
                        (normClue == normCard || normClue.contains(normCard) || normCard.contains(normClue))
                }
            }
            if (conflict != null) {
                onErrorFa("سرنخ نمی‌تواند با واژه کشف‌نشده روی صفحه («${conflict.wordFa}») هم‌ریشه یا یکسان باشد.")
                return false
            }
        }
        val outcome = apply(
            CodenamesCommand.SubmitClue(
                spymasterPlayerId = routing.activePlayerId,
                clueWordFa = trimmed,
                count = count,
                nowLogicalMs = nextLogicalMs()
            )
        )
        return outcome is GameTransitionOutcome.Applied
    }

    fun toggleSuggestion(cardIndex: Int) {
        val actor = activeOperativePlayerId()
        apply(CodenamesCommand.ToggleCardSuggestion(actor, cardIndex, nextLogicalMs()))
    }

    fun confirmGuess(cardIndex: Int) {
        val actor = activeOperativePlayerId()
        val outcome = apply(CodenamesCommand.ConfirmCardGuess(actor, cardIndex, nextLogicalMs()))
        if (outcome is GameTransitionOutcome.Applied) {
            runDealerSteps()
        }
    }

    fun endGuessTurn() {
        val actor = activeOperativePlayerId()
        apply(CodenamesCommand.EndGuessTurn(actor, nextLogicalMs()))
    }

    fun computeRouting(unlockedContextKey: String?): PassAndPlayRunnerRouting {
        val st = state
        val fallback = orderedPlayerIds.first()
        return when (st.phase) {
            CodenamesPhase.TEAM_SETUP -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "چیدمان تیم‌ها"
            )
            CodenamesPhase.DEALING_PENDING -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "آماده‌سازی نقشه"
            )
            CodenamesPhase.SPYMASTER_CLUE -> {
                val spyId = activeSpymasterPlayerId()
                val ctxKey = handoffTracker.contextKeyFor(
                    prefix = "cn-clue",
                    groupTag = "${st.matchId}:t${st.turnCounter}:${st.currentTeam?.wireCode ?: "T"}",
                    seat = spyId
                )
                val locked = unlockedContextKey != ctxKey
                val teamFa = st.currentTeam?.titleFa ?: "تیم فعال"
                PassAndPlayRunnerRouting(
                    activePlayerId = spyId,
                    pendingPrivacyPlayerId = if (locked) spyId else null,
                    secretContextKey = ctxKey,
                    modeLabelFa = "سرگروه $teamFa"
                )
            }
            CodenamesPhase.OPERATIVE_GUESS -> {
                val operativeId = activeOperativePlayerId()
                val teamFa = st.currentTeam?.titleFa ?: "تیم فعال"
                PassAndPlayRunnerRouting(
                    activePlayerId = operativeId,
                    pendingPrivacyPlayerId = null,
                    secretContextKey = null,
                    modeLabelFa = "حدس $teamFa"
                )
            }
            CodenamesPhase.MATCH_FINISHED -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "پایان بازی",
                isMatchFinished = true
            )
        }
    }

    /**
     * Strictly returns the Spymaster keycard ONLY while in [CodenamesPhase.SPYMASTER_CLUE]
     * AND after the active Spymaster has dismissed the privacy curtain.
     * Always returns `null` during [CodenamesPhase.OPERATIVE_GUESS] so ZERO keycard colors leak.
     */
    fun openKeycardIfAllowed(routing: PassAndPlayRunnerRouting): CodenamesPrivateKeycard? {
        val st = state
        if (st.phase != CodenamesPhase.SPYMASTER_CLUE) return null
        if (routing.pendingPrivacyPlayerId != null) return null
        val viewerId = routing.activePlayerId
        cachedKeycards[viewerId]?.let { return it }
        if (viewerId !in st.sealedKeycardsByPlayer) return null
        val keyPair = keyPairs[viewerId] ?: return null
        return CodenamesDealGenerator.openLocalKeycard(
            roomId = roomId,
            matchState = st,
            localPlayerId = viewerId,
            localHpkeKeyPair = keyPair,
            sealerHook = sealerHook
        ).getOrNull()?.also { cachedKeycards[viewerId] = it }
    }

    fun runDealerSteps() {
        repeat(4) {
            val st = state
            when {
                st.phase == CodenamesPhase.DEALING_PENDING -> {
                    CodenamesDealGenerator.generateAndSealDeal(
                        roomId = roomId,
                        matchState = st,
                        usedNormalizedWords = usedWordsNorm,
                        dealerPlayerId = dealerPlayerId,
                        verifiedHpkeKeys = publicKeys,
                        nowLogicalMs = nextLogicalMs(),
                        sealerHook = sealerHook,
                        random = random
                    ).onSuccess { generated ->
                        dealerSecretBundle = generated.secretBundle
                        cachedKeycards.clear()
                        apply(generated.command)
                        state.cards.forEach { usedWordsNorm += PersianWordNormalizer.normalize(it.wordFa) }
                    }.onFailure { err ->
                        onErrorFa("خطا در آماده‌سازی نقشه کدنیمز: ${err.message}")
                        return
                    }
                }
                st.phase == CodenamesPhase.OPERATIVE_GUESS && st.pendingRevealCardIndex != null -> {
                    val pendingIdx = st.pendingRevealCardIndex
                    val bundle = loadBundle(st) ?: return
                    val (cardColor, cardSalt) = bundle.cardSecretForReveal(pendingIdx, st.duetClueGiverSide)
                    apply(
                        CodenamesCommand.RevealGuessedCard(
                            cardIndex = pendingIdx,
                            revealedColor = cardColor,
                            salt = cardSalt,
                            nowLogicalMs = nextLogicalMs()
                        )
                    )
                }
                st.phase == CodenamesPhase.MATCH_FINISHED &&
                    !st.fullBoardRevealed &&
                    st.finishReason != CodenamesMatchFinishReason.DEALER_UNAVAILABLE &&
                    st.fullRevealCommitmentHash != null -> {
                    val bundle = loadBundle(st) ?: return
                    apply(
                        CodenamesCommand.CommitFullBoardReveal(
                            revealPayload = bundle.revealPayload,
                            fullRevealSalt = bundle.fullRevealSalt,
                            nowLogicalMs = nextLogicalMs()
                        )
                    )
                    return
                }
                else -> return
            }
        }
    }

    fun clearSecrets() {
        keyPairs.clear()
        publicKeys.clear()
        dealerSecretBundle?.let { bundle ->
            bundle.fullRevealSalt.fill(0)
            bundle.revealPayload.cardSalts.forEach { it.fill(0) }
            bundle.revealPayload.sideBCardSalts.forEach { it.fill(0) }
        }
        dealerSecretBundle = null
        cachedKeycards.clear()
        usedWordsNorm.clear()
        handoffTracker.reset()
    }

    private fun activeSpymasterPlayerId(): PlayerId {
        val st = state
        val role = if (st.currentTeam == CodenamesTeam.BLUE) {
            CodenamesTeamRole.BLUE_SPYMASTER
        } else {
            CodenamesTeamRole.RED_SPYMASTER
        }
        return st.playersWithRole(role).firstOrNull() ?: orderedPlayerIds.first()
    }

    private fun activeOperativePlayerId(): PlayerId {
        val st = state
        val role = if (st.currentTeam == CodenamesTeam.BLUE) {
            CodenamesTeamRole.BLUE_OPERATIVE
        } else {
            CodenamesTeamRole.RED_OPERATIVE
        }
        return st.playersWithRole(role).firstOrNull() ?: orderedPlayerIds.first()
    }

    private fun loadBundle(st: CodenamesMatchState): CodenamesDealerSecretBundle? {
        val expectedHash = st.fullRevealCommitmentHash ?: return null
        val dealContext = HiddenDealContext(
            roomId = roomId,
            matchId = st.matchId,
            roundIndex = 1,
            gameId = CodenamesConstants.GAME_ID
        )
        val cached = dealerSecretBundle?.takeIf { candidate ->
            HiddenStateCommitment.verifyCommitment(
                expectedHash = expectedHash,
                context = dealContext,
                revealPayload = CodenamesFullRevealPayloadCodec.encode(candidate.revealPayload),
                salt = candidate.fullRevealSalt
            )
        }
        if (cached != null) return cached
        val kp = keyPairs[dealerPlayerId] ?: return null
        return CodenamesDealGenerator.openDealerSecretBundle(
            roomId = roomId,
            matchState = st,
            dealerPlayerId = dealerPlayerId,
            dealerHpkeKeyPair = kp,
            sealerHook = sealerHook
        ).getOrNull()?.also { dealerSecretBundle = it }
    }

    private fun apply(cmd: CodenamesCommand): GameTransitionOutcome {
        val outcome = stateMachine.applyCommand(nextContext(), nextActionId("cn"), cmd)
        onOutcome(outcome)
        return outcome
    }
}

// =============================================================================
// 2. Uno (اونو) — 2 to 8 players
// =============================================================================

internal class PassAndPlayUnoRunner(
    private val roomId: RoomId,
    private val orderedPlayerIds: List<PlayerId>,
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    keyPairsByPlayer: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
    publicKeysByPlayer: Map<PlayerId, HpkePublicKey>,
    private val random: SecurityRandom,
    private val nextContext: () -> GameSessionContext,
    private val nextActionId: (String) -> ActionId,
    private val nextLogicalMs: () -> Long,
    private val onOutcome: (GameTransitionOutcome) -> Unit,
    private val onErrorFa: (String) -> Unit,
    private val sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()
) {
    private val dealerPlayerId: PlayerId = orderedPlayerIds.first()
    private val keyPairs = keyPairsByPlayer.toMutableMap()
    private val publicKeys = publicKeysByPlayer.toMutableMap()
    private val dealerEntriesByRound = LinkedHashMap<String, MutableMap<DeckSlotRef, SecretCardSlotEntry>>()
    private val handoffTracker = SeatHandoffTracker()

    val stateMachine: UnoStateMachine

    val state: UnoMatchState
        get() = stateMachine.state

    init {
        require(orderedPlayerIds.size in 2..8) {
            "اونو تک‌گوشی برای ۲ تا ۸ بازیکن مجاز است."
        }
        stateMachine = UnoStateMachine(
            rawConfig = UnoConfig(turnTimerSeconds = 0),
            initialParticipants = participantsList,
            matchSeed = matchSeed
        )
        runDealerSteps()
    }

    fun chooseOpeningWildColor(chosenColor: UnoCardColor) {
        val actor = actingPlayerId()
        apply(UnoCommand.ChooseOpeningWildColor(actor, chosenColor, nextLogicalMs()))
        runDealerSteps()
    }

    fun chooseColorRouletteColor(chosenColor: UnoCardColor) {
        val actor = actingPlayerId()
        apply(UnoCommand.ChooseColorRouletteColor(actor, chosenColor, nextLogicalMs()))
        runDealerSteps()
    }

    fun playCard(
        slotRef: DeckSlotRef,
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ) {
        val st = state
        val actor = actingPlayerId()
        val entry = openHandFor(st, actor).firstOrNull { it.slotRef == slotRef } ?: run {
            onErrorFa("این کارت در دست بازیکن فعال یافت نشد.")
            return
        }
        apply(
            UnoCommand.PlayCard(
                playerId = actor,
                entry = entry.toSecretEntry(),
                chosenWildColor = chosenWildColor,
                swapTargetPlayerId = swapTargetPlayerId,
                nowLogicalMs = nextLogicalMs()
            )
        )
        runDealerSteps()
    }

    fun playDrawnCard(
        chosenWildColor: UnoCardColor? = null,
        swapTargetPlayerId: PlayerId? = null
    ) {
        val choice = state.drawnPlayableChoice ?: return
        playCard(choice.drawnSlotRef, chosenWildColor, swapTargetPlayerId)
    }

    fun playDiscardAll(slotRef: DeckSlotRef) {
        val st = state
        val actor = actingPlayerId()
        val cards = openHandFor(st, actor)
        val mainEntry = cards.firstOrNull { it.slotRef == slotRef } ?: run {
            onErrorFa("این کارت در دست بازیکن فعال یافت نشد.")
            return
        }
        val extras = cards
            .filter { it.slotRef != slotRef && it.card.color == mainEntry.card.color }
            .map { it.toSecretEntry() }
        apply(
            UnoCommand.PlayDiscardAll(
                playerId = actor,
                discardAllEntry = mainEntry.toSecretEntry(),
                extraMatchingEntries = extras,
                nowLogicalMs = nextLogicalMs()
            )
        )
        runDealerSteps()
    }

    fun drawCard() {
        val actor = actingPlayerId()
        apply(UnoCommand.RequestDrawFromPile(actor, nextLogicalMs()))
        runDealerSteps()
    }

    fun passAfterDraw() {
        val actor = actingPlayerId()
        apply(UnoCommand.PassAfterDraw(actor, nextLogicalMs()))
        runDealerSteps()
    }

    fun acceptPenalty() {
        val actor = actingPlayerId()
        apply(UnoCommand.AcceptPendingPenalty(actor, nextLogicalMs()))
        runDealerSteps()
    }

    fun callUno() {
        val actor = actingPlayerId()
        apply(UnoCommand.CallUno(actor, nextLogicalMs()))
    }

    fun catchForgotUno(targetPlayerId: PlayerId) {
        val actor = actingPlayerId()
        apply(UnoCommand.CatchForgotUno(actor, targetPlayerId, nextLogicalMs()))
        runDealerSteps()
    }

    fun challengeWildDrawFour() {
        val actor = actingPlayerId()
        apply(UnoCommand.ChallengeWildDrawFour(actor, nextLogicalMs()))
        runDealerSteps()
    }

    fun declineWildDrawFourChallenge() {
        val actor = actingPlayerId()
        apply(UnoCommand.DeclineWildDrawFourChallenge(actor, nextLogicalMs()))
        runDealerSteps()
    }

    fun advanceNextRound() {
        val st = state
        apply(UnoCommand.AdvanceToNextRound(dealerPlayerId, st.roundIndex, nextLogicalMs()))
        runDealerSteps()
    }

    fun computeRouting(unlockedContextKey: String?): PassAndPlayRunnerRouting {
        val st = state
        val fallback = orderedPlayerIds.first()
        return when (st.phase) {
            UnoPhase.DEALING_PENDING -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "بُر زدن کارت‌ها"
            )
            UnoPhase.OPENING_WILD_COLOR, UnoPhase.PLAYING -> {
                val seat = actingPlayerId()
                val ctxKey = handoffTracker.contextKeyFor(
                    prefix = "uno",
                    groupTag = "${st.matchId}:r${st.roundIndex}",
                    seat = seat
                )
                val locked = unlockedContextKey != ctxKey
                val label = when {
                    st.phase == UnoPhase.OPENING_WILD_COLOR -> "انتخاب رنگ شروع"
                    st.pendingColorRouletteTargetId == seat -> "رولت رنگ"
                    st.pendingWildDrawFourChallenge?.challengerPlayerId == seat &&
                        !st.pendingWildDrawFourChallenge.challengeRequested -> "چالش +۴"
                    else -> "نوبت"
                }
                PassAndPlayRunnerRouting(
                    activePlayerId = seat,
                    pendingPrivacyPlayerId = if (locked) seat else null,
                    secretContextKey = ctxKey,
                    modeLabelFa = label
                )
            }
            UnoPhase.ROUND_REVEAL_PENDING, UnoPhase.ROUND_RESULTS -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "نتیجه دور"
            )
            UnoPhase.MATCH_FINISHED -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "پایان بازی",
                isMatchFinished = true
            )
        }
    }

    fun openHandIfAllowed(routing: PassAndPlayRunnerRouting): List<UnoLocalCardEntry> {
        val st = state
        if (routing.pendingPrivacyPlayerId != null) return emptyList()
        if (st.phase != UnoPhase.OPENING_WILD_COLOR && st.phase != UnoPhase.PLAYING) return emptyList()
        return openHandFor(st, routing.activePlayerId)
    }

    fun runDealerSteps() {
        repeat(8) {
            val st = state
            when {
                st.phase == UnoPhase.DEALING_PENDING -> {
                    UnoDealGenerator.generateAndSealRoundDeal(
                        roomId = roomId,
                        matchId = st.matchId,
                        roundIndex = st.roundIndex,
                        seatOrder = st.seatOrder,
                        dealerPlayerId = dealerPlayerId,
                        verifiedHpkeKeys = publicKeys,
                        nowLogicalMs = nextLogicalMs(),
                        sealerHook = sealerHook,
                        random = random,
                        mode = st.config.mode
                    ).onSuccess { generated ->
                        dealerEntriesByRound["${st.matchId}:r${st.roundIndex}"] =
                            generated.dealerBundle.entries.associateBy { it.slotRef }.toMutableMap()
                        apply(generated.command)
                    }.onFailure { err ->
                        onErrorFa("خطا در پخش کارت‌های اونو: ${err.message}")
                        return
                    }
                }
                st.pendingHandTransfer != null -> {
                    val entries = loadDealerEntries(st) ?: return
                    UnoDealGenerator.fulfillPendingHandTransfer(
                        roomId = roomId,
                        matchState = st,
                        entriesBySlotRef = entries,
                        verifiedHpkeKeys = publicKeys,
                        nowLogicalMs = nextLogicalMs(),
                        sealerHook = sealerHook
                    ).onSuccess { apply(it) }
                        .onFailure { onErrorFa("خطا در تعویض دست ۷-۰: ${it.message}"); return }
                }
                st.pendingDrawRequest != null -> {
                    val entries = loadDealerEntries(st) ?: return
                    if (UnoDealGenerator.needsReshuffleForPendingDraw(st, entries)) {
                        UnoDealGenerator.prepareDeckReshuffle(
                            roomId = roomId,
                            matchState = st,
                            entriesBySlotRef = entries,
                            dealerPlayerId = dealerPlayerId,
                            verifiedHpkeKeys = publicKeys,
                            nowLogicalMs = nextLogicalMs(),
                            sealerHook = sealerHook,
                            random = random
                        ).onSuccess { reshuffled ->
                            reshuffled.dealerBundle.entries.forEach { entries[it.slotRef] = it }
                            apply(reshuffled.command)
                        }.onFailure { onErrorFa("خطا در بُر زدن مجدد اونو: ${it.message}"); return }
                    } else {
                        UnoDealGenerator.fulfillPendingDraw(
                            roomId = roomId,
                            matchState = st,
                            entriesBySlotRef = entries,
                            verifiedHpkeKeys = publicKeys,
                            nowLogicalMs = nextLogicalMs(),
                            sealerHook = sealerHook
                        ).onSuccess { apply(it) }
                            .onFailure { onErrorFa("خطا در کشیدن کارت اونو: ${it.message}"); return }
                    }
                }
                st.pendingWildDrawFourChallenge?.challengeRequested == true -> {
                    val entries = loadDealerEntries(st) ?: return
                    UnoDealGenerator.resolveWildDrawFourChallenge(
                        matchState = st,
                        entriesBySlotRef = entries,
                        nowLogicalMs = nextLogicalMs()
                    ).onSuccess { apply(it) }
                        .onFailure { onErrorFa("خطا در بررسی چالش +۴: ${it.message}"); return }
                }
                st.phase == UnoPhase.ROUND_REVEAL_PENDING -> {
                    val entries = loadDealerEntries(st) ?: return
                    UnoDealGenerator.buildRoundRevealCommand(
                        matchState = st,
                        entriesBySlotRef = entries,
                        nowLogicalMs = nextLogicalMs()
                    ).onSuccess { apply(it) }
                        .onFailure { onErrorFa("خطا در نمایش نتیجه دور اونو: ${it.message}"); return }
                }
                else -> return
            }
        }
    }

    fun clearSecrets() {
        keyPairs.clear()
        publicKeys.clear()
        dealerEntriesByRound.values.forEach(::zeroByteArraysInMap)
        dealerEntriesByRound.clear()
        handoffTracker.reset()
    }

    private fun actingPlayerId(): PlayerId {
        val st = state
        val challenge = st.pendingWildDrawFourChallenge
        return when {
            st.phase == UnoPhase.OPENING_WILD_COLOR -> st.currentTurnPlayerId
            st.pendingColorRouletteTargetId != null -> st.pendingColorRouletteTargetId
            challenge != null && !challenge.challengeRequested -> challenge.challengerPlayerId
            else -> st.currentTurnPlayerId
        } ?: orderedPlayerIds.first()
    }

    private fun openHandFor(st: UnoMatchState, playerId: PlayerId): List<UnoLocalCardEntry> {
        val kp = keyPairs[playerId] ?: return emptyList()
        return UnoDealGenerator.openLocalHand(
            roomId = roomId,
            matchState = st,
            localPlayerId = playerId,
            localHpkeKeyPair = kp,
            sealerHook = sealerHook
        ).getOrNull()?.cards.orEmpty()
    }

    private fun loadDealerEntries(st: UnoMatchState): MutableMap<DeckSlotRef, SecretCardSlotEntry>? {
        val key = "${st.matchId}:r${st.roundIndex}"
        val currentEpochFirst = st.currentEpoch?.let { DeckSlotRef(it.deckEpoch, 0) }
        val existing = dealerEntriesByRound[key]
        if (existing != null && (currentEpochFirst == null || currentEpochFirst in existing)) {
            return existing
        }
        val kp = keyPairs[dealerPlayerId] ?: return null
        return UnoDealGenerator.openAllDealerSlotEntries(
            roomId = roomId,
            matchState = st,
            dealerPlayerId = dealerPlayerId,
            dealerHpkeKeyPair = kp,
            sealerHook = sealerHook
        ).getOrNull()?.toMutableMap()?.also { dealerEntriesByRound[key] = it }
    }

    private fun apply(cmd: UnoCommand): GameTransitionOutcome {
        val outcome = stateMachine.applyCommand(nextContext(), nextActionId("uno"), cmd)
        onOutcome(outcome)
        return outcome
    }
}

// =============================================================================
// 3. Haft Khabis (هفت خبیث) — 2 to 6 players
// =============================================================================

internal class PassAndPlayHaftKhabisRunner(
    private val roomId: RoomId,
    private val orderedPlayerIds: List<PlayerId>,
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    keyPairsByPlayer: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
    publicKeysByPlayer: Map<PlayerId, HpkePublicKey>,
    private val random: SecurityRandom,
    private val nextContext: () -> GameSessionContext,
    private val nextActionId: (String) -> ActionId,
    private val nextLogicalMs: () -> Long,
    private val onOutcome: (GameTransitionOutcome) -> Unit,
    private val onErrorFa: (String) -> Unit,
    private val sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()
) {
    private val dealerPlayerId: PlayerId = orderedPlayerIds.first()
    private val keyPairs = keyPairsByPlayer.toMutableMap()
    private val publicKeys = publicKeysByPlayer.toMutableMap()
    private val dealerEntriesByRound = LinkedHashMap<String, MutableMap<DeckSlotRef, SecretCardSlotEntry>>()
    private val handoffTracker = SeatHandoffTracker()

    val stateMachine: HaftKhabisStateMachine

    val state: HaftKhabisMatchState
        get() = stateMachine.state

    init {
        require(orderedPlayerIds.size in 2..6) {
            "هفت خبیث تک‌گوشی برای ۲ تا ۶ بازیکن مجاز است."
        }
        stateMachine = HaftKhabisStateMachine(
            rawConfig = HaftKhabisConfig(turnTimerSeconds = 0),
            initialParticipants = participantsList,
            matchSeed = matchSeed
        )
        runDealerSteps()
    }

    fun chooseOpeningSuit(suit: PlayingSuit) {
        val actor = actingPlayerId()
        apply(HaftKhabisCommand.ChooseOpeningSuit(actor, suit, nextLogicalMs()))
        runDealerSteps()
    }

    fun playCard(
        slotRef: DeckSlotRef,
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ) {
        val st = state
        val actor = actingPlayerId()
        val entry = openHandFor(st, actor).firstOrNull { it.slotRef == slotRef } ?: run {
            onErrorFa("این کارت در دست بازیکن فعال یافت نشد.")
            return
        }
        apply(
            HaftKhabisCommand.PlayCard(
                playerId = actor,
                entry = entry.toSecretEntry(),
                chosenWildSuit = chosenWildSuit,
                penaltyTargetPlayerId = penaltyTargetPlayerId,
                nowLogicalMs = nextLogicalMs()
            )
        )
        runDealerSteps()
    }

    fun playDrawnCard(
        chosenWildSuit: PlayingSuit? = null,
        penaltyTargetPlayerId: PlayerId? = null
    ) {
        val choice = state.drawnPlayableChoice ?: return
        playCard(choice.drawnSlotRef, chosenWildSuit, penaltyTargetPlayerId)
    }

    fun drawCard() {
        val actor = actingPlayerId()
        apply(HaftKhabisCommand.RequestDrawFromPile(actor, nextLogicalMs()))
        runDealerSteps()
    }

    fun passAfterDraw() {
        val actor = actingPlayerId()
        apply(HaftKhabisCommand.PassAfterDraw(actor, nextLogicalMs()))
        runDealerSteps()
    }

    fun acceptPenalty() {
        val actor = actingPlayerId()
        apply(HaftKhabisCommand.AcceptPendingPenalty(actor, nextLogicalMs()))
        runDealerSteps()
    }

    fun callSingleCard() {
        val actor = actingPlayerId()
        apply(HaftKhabisCommand.CallSingleCard(actor, nextLogicalMs()))
    }

    fun catchForgotSingleCard(targetPlayerId: PlayerId) {
        val actor = actingPlayerId()
        apply(HaftKhabisCommand.CatchForgotSingleCard(actor, targetPlayerId, nextLogicalMs()))
        runDealerSteps()
    }

    fun advanceNextRound() {
        val st = state
        apply(HaftKhabisCommand.AdvanceToNextRound(dealerPlayerId, st.roundIndex, nextLogicalMs()))
        runDealerSteps()
    }

    fun computeRouting(unlockedContextKey: String?): PassAndPlayRunnerRouting {
        val st = state
        val fallback = orderedPlayerIds.first()
        return when (st.phase) {
            HaftKhabisPhase.DEALING_PENDING -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "بُر زدن کارت‌ها"
            )
            HaftKhabisPhase.OPENING_SUIT_PICK, HaftKhabisPhase.PLAYING -> {
                val seat = actingPlayerId()
                val ctxKey = handoffTracker.contextKeyFor(
                    prefix = "hk",
                    groupTag = "${st.matchId}:r${st.roundIndex}",
                    seat = seat
                )
                val locked = unlockedContextKey != ctxKey
                val label = if (st.phase == HaftKhabisPhase.OPENING_SUIT_PICK) "انتخاب خال شروع" else "نوبت"
                PassAndPlayRunnerRouting(
                    activePlayerId = seat,
                    pendingPrivacyPlayerId = if (locked) seat else null,
                    secretContextKey = ctxKey,
                    modeLabelFa = label
                )
            }
            HaftKhabisPhase.ROUND_REVEAL_PENDING, HaftKhabisPhase.ROUND_RESULTS -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "نتیجه دور"
            )
            HaftKhabisPhase.MATCH_FINISHED -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "پایان بازی",
                isMatchFinished = true
            )
        }
    }

    fun openHandIfAllowed(routing: PassAndPlayRunnerRouting): List<HaftKhabisLocalCardEntry> {
        val st = state
        if (routing.pendingPrivacyPlayerId != null) return emptyList()
        if (st.phase != HaftKhabisPhase.OPENING_SUIT_PICK && st.phase != HaftKhabisPhase.PLAYING) return emptyList()
        return openHandFor(st, routing.activePlayerId)
    }

    fun runDealerSteps() {
        repeat(8) {
            val st = state
            when {
                st.phase == HaftKhabisPhase.DEALING_PENDING -> {
                    HaftKhabisDealGenerator.generateAndSealRoundDeal(
                        roomId = roomId,
                        matchId = st.matchId,
                        roundIndex = st.roundIndex,
                        seatOrder = st.seatOrder,
                        dealerPlayerId = dealerPlayerId,
                        verifiedHpkeKeys = publicKeys,
                        nowLogicalMs = nextLogicalMs(),
                        sealerHook = sealerHook,
                        random = random
                    ).onSuccess { generated ->
                        dealerEntriesByRound["${st.matchId}:r${st.roundIndex}"] =
                            generated.dealerBundle.entries.associateBy { it.slotRef }.toMutableMap()
                        apply(generated.command)
                    }.onFailure { err ->
                        onErrorFa("خطا در پخش کارت‌های هفت خبیث: ${err.message}")
                        return
                    }
                }
                st.pendingDrawRequest != null -> {
                    val entries = loadDealerEntries(st) ?: return
                    if (HaftKhabisDealGenerator.needsReshuffleForPendingDraw(st)) {
                        HaftKhabisDealGenerator.prepareDeckReshuffle(
                            roomId = roomId,
                            matchState = st,
                            entriesBySlotRef = entries,
                            dealerPlayerId = dealerPlayerId,
                            verifiedHpkeKeys = publicKeys,
                            nowLogicalMs = nextLogicalMs(),
                            sealerHook = sealerHook,
                            random = random
                        ).onSuccess { reshuffled ->
                            reshuffled.dealerBundle.entries.forEach { entries[it.slotRef] = it }
                            apply(reshuffled.command)
                        }.onFailure { onErrorFa("خطا در بُر زدن مجدد هفت خبیث: ${it.message}"); return }
                    } else {
                        HaftKhabisDealGenerator.fulfillPendingDraw(
                            roomId = roomId,
                            matchState = st,
                            entriesBySlotRef = entries,
                            verifiedHpkeKeys = publicKeys,
                            nowLogicalMs = nextLogicalMs(),
                            sealerHook = sealerHook
                        ).onSuccess { apply(it) }
                            .onFailure { onErrorFa("خطا در کشیدن کارت هفت خبیث: ${it.message}"); return }
                    }
                }
                st.phase == HaftKhabisPhase.ROUND_REVEAL_PENDING -> {
                    val entries = loadDealerEntries(st) ?: return
                    HaftKhabisDealGenerator.buildRoundRevealCommand(
                        matchState = st,
                        entriesBySlotRef = entries,
                        nowLogicalMs = nextLogicalMs()
                    ).onSuccess { apply(it) }
                        .onFailure { onErrorFa("خطا در نمایش نتیجه دور هفت خبیث: ${it.message}"); return }
                }
                else -> return
            }
        }
    }

    fun clearSecrets() {
        keyPairs.clear()
        publicKeys.clear()
        dealerEntriesByRound.values.forEach(::zeroByteArraysInMap)
        dealerEntriesByRound.clear()
        handoffTracker.reset()
    }

    private fun actingPlayerId(): PlayerId =
        state.currentTurnPlayerId ?: orderedPlayerIds.first()

    private fun openHandFor(st: HaftKhabisMatchState, playerId: PlayerId): List<HaftKhabisLocalCardEntry> {
        val kp = keyPairs[playerId] ?: return emptyList()
        return HaftKhabisDealGenerator.openLocalHand(
            roomId = roomId,
            matchState = st,
            localPlayerId = playerId,
            localHpkeKeyPair = kp,
            sealerHook = sealerHook
        ).getOrNull()?.cards.orEmpty()
    }

    private fun loadDealerEntries(st: HaftKhabisMatchState): MutableMap<DeckSlotRef, SecretCardSlotEntry>? {
        val key = "${st.matchId}:r${st.roundIndex}"
        val currentEpochFirst = st.currentEpoch?.let { DeckSlotRef(it.deckEpoch, 0) }
        val existing = dealerEntriesByRound[key]
        if (existing != null && (currentEpochFirst == null || currentEpochFirst in existing)) {
            return existing
        }
        val kp = keyPairs[dealerPlayerId] ?: return null
        return HaftKhabisDealGenerator.openAllDealerSlotEntries(
            roomId = roomId,
            matchState = st,
            dealerPlayerId = dealerPlayerId,
            dealerHpkeKeyPair = kp,
            sealerHook = sealerHook
        ).getOrNull()?.toMutableMap()?.also { dealerEntriesByRound[key] = it }
    }

    private fun apply(cmd: HaftKhabisCommand): GameTransitionOutcome {
        val outcome = stateMachine.applyCommand(nextContext(), nextActionId("hk"), cmd)
        onOutcome(outcome)
        return outcome
    }
}

// =============================================================================
// 4. ChaharBarg (چهاربرگ / پاسور) — 2 or 4 players ONLY
// =============================================================================

internal class PassAndPlayChaharBargRunner(
    private val roomId: RoomId,
    private val orderedPlayerIds: List<PlayerId>,
    participantsList: List<GameParticipantSnapshot>,
    matchSeed: ByteArray,
    keyPairsByPlayer: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
    publicKeysByPlayer: Map<PlayerId, HpkePublicKey>,
    private val random: SecurityRandom,
    private val nextContext: () -> GameSessionContext,
    private val nextActionId: (String) -> ActionId,
    private val nextLogicalMs: () -> Long,
    private val onOutcome: (GameTransitionOutcome) -> Unit,
    private val onErrorFa: (String) -> Unit,
    private val sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()
) {
    private val dealerPlayerId: PlayerId = orderedPlayerIds.first()
    private val keyPairs = keyPairsByPlayer.toMutableMap()
    private val publicKeys = publicKeysByPlayer.toMutableMap()
    private val dealerEntriesByHand = LinkedHashMap<String, MutableMap<DeckSlotRef, SecretCardSlotEntry>>()
    private val handoffTracker = SeatHandoffTracker()

    val stateMachine: ChaharBargStateMachine

    val state: ChaharBargMatchState
        get() = stateMachine.state

    init {
        require(orderedPlayerIds.size == 2 || orderedPlayerIds.size == 4) {
            "چهاربرگ تک‌گوشی فقط برای ۲ یا ۴ بازیکن مجاز است."
        }
        stateMachine = ChaharBargStateMachine(
            rawConfig = ChaharBargConfig(turnTimerSeconds = 0),
            initialParticipants = participantsList,
            matchSeed = matchSeed
        )
        runDealerSteps()
    }

    fun exposeRoubazCard(slotRef: DeckSlotRef) {
        val st = state
        val actor = actingPlayerId()
        val entry = openHandFor(st, actor).firstOrNull { it.slotRef == slotRef } ?: run {
            onErrorFa("این کارت در دست بازیکن فعال یافت نشد.")
            return
        }
        apply(
            ChaharBargCommand.ExposeRoubazCard(
                playerId = actor,
                waveIndex = st.currentWaveIndex,
                entry = entry.toSecretEntry(),
                nowLogicalMs = nextLogicalMs()
            )
        )
        runDealerSteps()
    }

    fun playCard(slotRef: DeckSlotRef, capturedTableSlotRefs: List<DeckSlotRef>) {
        val st = state
        val actor = actingPlayerId()
        val entry = openHandFor(st, actor).firstOrNull { it.slotRef == slotRef } ?: run {
            onErrorFa("این کارت در دست بازیکن فعال یافت نشد.")
            return
        }
        apply(
            ChaharBargCommand.PlayCard(
                playerId = actor,
                entry = entry.toSecretEntry(),
                capturedTableSlotRefs = capturedTableSlotRefs,
                nowLogicalMs = nextLogicalMs()
            )
        )
        runDealerSteps()
    }

    fun advanceNextHand() {
        val st = state
        apply(ChaharBargCommand.AdvanceToNextHand(dealerPlayerId, st.handIndex, nextLogicalMs()))
        runDealerSteps()
    }

    fun computeRouting(unlockedContextKey: String?): PassAndPlayRunnerRouting {
        val st = state
        val fallback = orderedPlayerIds.first()
        return when (st.phase) {
            ChaharBargPhase.HAND_DEAL_PENDING, ChaharBargPhase.WAVE_DEAL_PENDING -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "پخش ورق‌ها"
            )
            ChaharBargPhase.WAVE_ROUBAZ_EXPOSE, ChaharBargPhase.PLAYING -> {
                val seat = actingPlayerId()
                val ctxKey = handoffTracker.contextKeyFor(
                    prefix = "cb",
                    groupTag = "${st.matchId}:h${st.handIndex}:w${st.currentWaveIndex}",
                    seat = seat
                )
                val locked = unlockedContextKey != ctxKey
                val label = if (st.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE) "کارت روباز" else "نوبت"
                PassAndPlayRunnerRouting(
                    activePlayerId = seat,
                    pendingPrivacyPlayerId = if (locked) seat else null,
                    secretContextKey = ctxKey,
                    modeLabelFa = label
                )
            }
            ChaharBargPhase.HAND_RESULTS -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "نتیجه دست"
            )
            ChaharBargPhase.MATCH_FINISHED -> PassAndPlayRunnerRouting(
                activePlayerId = fallback,
                modeLabelFa = "پایان بازی",
                isMatchFinished = true
            )
        }
    }

    fun openHandIfAllowed(routing: PassAndPlayRunnerRouting): List<ChaharBargLocalCardEntry> {
        val st = state
        if (routing.pendingPrivacyPlayerId != null) return emptyList()
        if (st.phase != ChaharBargPhase.WAVE_ROUBAZ_EXPOSE && st.phase != ChaharBargPhase.PLAYING) {
            return emptyList()
        }
        return openHandFor(st, routing.activePlayerId)
    }

    fun runDealerSteps() {
        repeat(6) {
            val st = state
            when (st.phase) {
                ChaharBargPhase.HAND_DEAL_PENDING -> {
                    val starter = st.startingPlayerId ?: st.seatOrder.firstOrNull() ?: dealerPlayerId
                    ChaharBargDealGenerator.generateAndSealHandDeal(
                        roomId = roomId,
                        matchId = st.matchId,
                        handIndex = st.handIndex,
                        seatOrder = st.seatOrder,
                        dealerPlayerId = dealerPlayerId,
                        startingPlayerId = starter,
                        verifiedHpkeKeys = publicKeys,
                        nowLogicalMs = nextLogicalMs(),
                        sealerHook = sealerHook,
                        random = random
                    ).onSuccess { generated ->
                        dealerEntriesByHand["${st.matchId}:h${st.handIndex}"] =
                            generated.dealerBundle.entries.associateBy { it.slotRef }.toMutableMap()
                        apply(generated.command)
                    }.onFailure { err ->
                        onErrorFa("خطا در پخش دست چهاربرگ: ${err.message}")
                        return
                    }
                }
                ChaharBargPhase.WAVE_DEAL_PENDING -> {
                    val entries = loadDealerEntries(st) ?: return
                    ChaharBargDealGenerator.sealNextWaveDeal(
                        roomId = roomId,
                        matchState = st,
                        entriesBySlotRef = entries,
                        verifiedHpkeKeys = publicKeys,
                        nowLogicalMs = nextLogicalMs(),
                        sealerHook = sealerHook
                    ).onSuccess { apply(it) }
                        .onFailure { onErrorFa("خطا در پخش دور جدید چهاربرگ: ${it.message}"); return }
                }
                else -> return
            }
        }
    }

    fun clearSecrets() {
        keyPairs.clear()
        publicKeys.clear()
        dealerEntriesByHand.values.forEach(::zeroByteArraysInMap)
        dealerEntriesByHand.clear()
        handoffTracker.reset()
    }

    private fun actingPlayerId(): PlayerId {
        val st = state
        return if (st.phase == ChaharBargPhase.WAVE_ROUBAZ_EXPOSE) {
            st.seatOrder.firstOrNull { it !in st.roubazExposedCardsByPlayer.keys }
                ?: orderedPlayerIds.first()
        } else {
            st.currentTurnPlayerId ?: orderedPlayerIds.first()
        }
    }

    private fun openHandFor(st: ChaharBargMatchState, playerId: PlayerId): List<ChaharBargLocalCardEntry> {
        val kp = keyPairs[playerId] ?: return emptyList()
        return ChaharBargDealGenerator.openLocalHand(
            roomId = roomId,
            matchState = st,
            localPlayerId = playerId,
            localHpkeKeyPair = kp,
            sealerHook = sealerHook
        ).getOrNull()?.cards.orEmpty()
    }

    private fun loadDealerEntries(st: ChaharBargMatchState): MutableMap<DeckSlotRef, SecretCardSlotEntry>? {
        val key = "${st.matchId}:h${st.handIndex}"
        dealerEntriesByHand[key]?.let { return it }
        val kp = keyPairs[dealerPlayerId] ?: return null
        return ChaharBargDealGenerator.openDealerSlotEntries(
            roomId = roomId,
            matchState = st,
            dealerPlayerId = dealerPlayerId,
            dealerHpkeKeyPair = kp,
            sealerHook = sealerHook
        ).getOrNull()?.toMutableMap()?.also { dealerEntriesByHand[key] = it }
    }

    private fun apply(cmd: ChaharBargCommand): GameTransitionOutcome {
        val outcome = stateMachine.applyCommand(nextContext(), nextActionId("cb"), cmd)
        onOutcome(outcome)
        return outcome
    }
}
