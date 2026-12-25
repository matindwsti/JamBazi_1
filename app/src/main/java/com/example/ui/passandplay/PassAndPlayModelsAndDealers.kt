package com.example.ui.passandplay

import com.example.core.util.PersianDigits
import com.example.domain.model.BotDifficulty
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.HiddenDealContext
import com.example.game.core.HiddenStateCommitment
import com.example.game.core.HiddenStateSealerHook
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.esmfamil.PersianWordNormalizer
import com.example.game.mafia.MafiaCommand
import com.example.game.mafia.MafiaConfig
import com.example.game.mafia.MafiaConstants
import com.example.game.mafia.MafiaDealGenerator
import com.example.game.mafia.MafiaDealerSecretBundle
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaNightActionPayload
import com.example.game.mafia.MafiaPhase
import com.example.game.mafia.MafiaPrivateDetectiveReport
import com.example.game.mafia.MafiaPrivateRoleCard
import com.example.game.mafia.MafiaRevealPayloadCodec
import com.example.game.mafia.MafiaRole
import com.example.game.mafia.narrator.MafiaNarratorState
import com.example.game.spy.SpyCommand
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyPrivateRoleCard
import com.example.game.spy.SpyRevealPayloadCodec
import com.example.game.spy.SpyRoundDealGenerator
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpySecretRole
import com.example.game.spy.SpyVariantMode
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import com.example.security.SecurityRandom
import com.example.session.LiveSessionUiSnapshot
import java.nio.ByteBuffer
import java.security.MessageDigest

/**
 * Immutable UI snapshot for an offline single-device Pass-and-Play session.
 *
 * When [pendingPrivacyHandoffForPlayerId] is non-null, [snapshot] is guaranteed
 * to contain no secret role card or detective report so private information
 * cannot leak into composition before the recipient taps to confirm handoff.
 */
data class PassAndPlayUiState(
    val gameId: String,
    val playerIds: List<PlayerId>,
    val playerNames: Map<PlayerId, String>,
    val activePlayerId: PlayerId,
    val pendingPrivacyHandoffForPlayerId: PlayerId? = null,
    val modeLabelFa: String = "نوبت",
    val showsQuickPlayerSwitcher: Boolean = false,
    val switchablePlayerIds: List<PlayerId> = emptyList(),
    val snapshot: LiveSessionUiSnapshot,
    val errorFa: String? = null,
    val isMatchFinished: Boolean = false,
    val isSoloAiMode: Boolean = false,
    val botPlayerIds: Set<PlayerId> = emptySet(),
    val botDifficulty: BotDifficulty? = null,
    val activeMafiaNarratorState: MafiaNarratorState? = null,
    val narratorTimerRemainingSec: Int? = null,
    val narratorTimerRunning: Boolean = false
) {
    val activePlayerName: String
        get() = if (activePlayerId == PassAndPlayMafiaNarratorRunner.NARRATOR_PLAYER_ID) {
            activeMafiaNarratorState?.narratorName ?: "راوی"
        } else {
            playerNames[activePlayerId] ?: activePlayerId.value
        }

    val pendingPrivacyPlayerName: String?
        get() = pendingPrivacyHandoffForPlayerId?.let { id ->
            if (id == PassAndPlayMafiaNarratorRunner.NARRATOR_PLAYER_ID) {
                activeMafiaNarratorState?.narratorName ?: "راوی"
            } else {
                playerNames[id] ?: id.value
            }
        }
}

/**
 * Deterministic SHA-256 CTR [SecurityRandom] seeded from a 64-bit match seed.
 * Allows unit tests to reproduce deals identically while production passes a fresh random seed.
 */
internal class SeededSecurityRandom(seed: Long) : SecurityRandom {
    private val seedBytes = ByteBuffer.allocate(8).putLong(seed).array()
    private var counter = 0L

    override fun nextBytes(size: Int): ByteArray {
        require(size >= 0) { "size must be >= 0" }
        val out = ByteArray(size)
        var offset = 0
        while (offset < size) {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(seedBytes)
            md.update(ByteBuffer.allocate(8).putLong(counter++).array())
            val block = md.digest()
            val copy = minOf(block.size, size - offset)
            System.arraycopy(block, 0, out, offset, copy)
            offset += copy
        }
        return out
    }
}

internal fun sanitizePassAndPlayPlayerNames(rawNames: List<String>): List<String> {
    val used = HashSet<String>()
    return rawNames.mapIndexed { index, raw ->
        val base = raw.replace('\r', ' ').replace('\n', ' ').trim()
            .ifEmpty { "بازیکن ${PersianDigits.format(index + 1)}" }
            .take(24)
        var candidate = base
        var suffix = 2
        while (!used.add(candidate)) {
            candidate = "$base ${PersianDigits.format(suffix++)}"
        }
        candidate
    }
}

/**
 * Pure in-memory HPKE dealer helper for Mafia Pass-and-Play.
 * Reuses the real [MafiaDealGenerator] and [PrivatePayloadSealer] without touching
 * Raft, SQLite, or networked session code.
 */
internal class PassAndPlayMafiaDealer(
    private val roomId: RoomId,
    private val dealerPlayerId: PlayerId,
    keyPairsByPlayer: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
    publicKeysByPlayer: Map<PlayerId, HpkePublicKey>,
    private val random: SecurityRandom,
    private val sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()
) {
    private val keyPairsByPlayer: MutableMap<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair> =
        keyPairsByPlayer.toMutableMap()
    private val publicKeysByPlayer: MutableMap<PlayerId, HpkePublicKey> =
        publicKeysByPlayer.toMutableMap()
    private var secretBundle: MafiaDealerSecretBundle? = null
    private var secretBundleMatchId: String? = null
    private val cachedRoleCards = HashMap<PlayerId, MafiaPrivateRoleCard>()
    private var cachedRoleCardMatchId: String? = null

    fun clearSecrets() {
        keyPairsByPlayer.clear()
        publicKeysByPlayer.clear()
        secretBundle?.salt?.fill(0)
        secretBundle = null
        secretBundleMatchId = null
        cachedRoleCards.clear()
        cachedRoleCardMatchId = null
    }

    fun createInitialDealCommand(
        state: MafiaMatchState,
        nowLogicalMs: Long
    ): Result<MafiaCommand.CommitSealedRoleDeal> {
        return MafiaDealGenerator.generateAndSealRoleDeal(
            roomId = roomId,
            matchId = state.matchId,
            config = state.config,
            participants = state.participants,
            dealerPlayerId = dealerPlayerId,
            verifiedHpkeKeys = publicKeysByPlayer,
            nowLogicalMs = nowLogicalMs,
            sealerHook = sealerHook,
            random = random
        ).map { generated ->
            secretBundleMatchId = state.matchId
            secretBundle = generated.secretBundle
            generated.command
        }
    }

    fun openRoleCardFor(
        state: MafiaMatchState,
        playerId: PlayerId
    ): MafiaPrivateRoleCard? {
        if (cachedRoleCardMatchId != state.matchId) {
            cachedRoleCards.clear()
            cachedRoleCardMatchId = state.matchId
        }
        cachedRoleCards[playerId]?.let { return it }
        val keyPair = keyPairsByPlayer[playerId] ?: return null
        if (playerId !in state.sealedRoleCardsByPlayer) return null
        return MafiaDealGenerator.openLocalRoleCard(
            roomId = roomId,
            matchState = state,
            localPlayerId = playerId,
            localHpkeKeyPair = keyPair,
            sealerHook = sealerHook
        ).getOrNull()?.also { cachedRoleCards[playerId] = it }
    }

    fun openDetectiveReportsFor(
        state: MafiaMatchState,
        playerId: PlayerId
    ): List<MafiaPrivateDetectiveReport> {
        val role = openRoleCardFor(state, playerId)?.role ?: return emptyList()
        if (role != MafiaRole.DETECTIVE) return emptyList()
        val keyPair = keyPairsByPlayer[playerId] ?: return emptyList()
        return state.sealedDetectiveReportsByNight.entries
            .sortedBy { it.key }
            .mapNotNull { (nightRound, ciphertext) ->
                if (ciphertext.isEmpty()) return@mapNotNull null
                MafiaDealGenerator.openLocalDetectiveReport(
                    roomId = roomId,
                    matchId = state.matchId,
                    nightRound = nightRound,
                    localPlayerId = playerId,
                    localHpkeKeyPair = keyPair,
                    ciphertext = ciphertext
                ).getOrNull()
            }
    }

    fun sealNightAction(
        state: MafiaMatchState,
        actorPlayerId: PlayerId,
        payload: MafiaNightActionPayload
    ): Result<ByteArray> {
        val dealerPub = publicKeysByPlayer[dealerPlayerId]
            ?: return Result.failure(IllegalStateException("Missing dealer HPKE public key"))
        return MafiaDealGenerator.sealNightActionForDealer(
            roomId = roomId,
            matchId = state.matchId,
            dealerPlayerId = dealerPlayerId,
            dealerHpkePublicKey = dealerPub,
            payload = payload
        )
    }

    fun buildDayEliminationCommand(
        state: MafiaMatchState,
        nowLogicalMs: Long
    ): MafiaCommand.CommitDayEliminationResult? {
        val eliminatedId = state.pendingDayEliminationPlayerId ?: return null
        val bundle = loadBundle(state) ?: return null
        val trueRole = bundle.revealPayload.roleByPlayerId[eliminatedId] ?: return null
        val revealedRole = if (state.config.revealEliminatedRole) trueRole else null
        val remainingAlive = state.alivePlayerIds - eliminatedId
        val aliveMafia = remainingAlive.count { bundle.revealPayload.roleByPlayerId[it]?.isMafiaTeam == true }
        val aliveCitizens = remainingAlive.count { bundle.revealPayload.roleByPlayerId[it]?.isMafiaTeam == false }
        val isGameOver = aliveMafia == 0 || aliveMafia >= aliveCitizens
        return MafiaCommand.CommitDayEliminationResult(
            dayRound = state.dayRound,
            eliminatedPlayerId = eliminatedId,
            revealedRole = revealedRole,
            finalRevealPayload = if (isGameOver) bundle.revealPayload else null,
            salt = if (isGameOver) bundle.salt else null,
            nowLogicalMs = nowLogicalMs
        )
    }

    fun buildNightResolutionCommand(
        state: MafiaMatchState,
        nowLogicalMs: Long
    ): MafiaCommand.CommitNightResolution? {
        if (state.phase != MafiaPhase.NIGHT_RESOLVE_PENDING) return null
        val bundle = loadBundle(state) ?: return null
        val dealerKeyPair = keyPairsByPlayer[dealerPlayerId] ?: return null
        val decodedActions = LinkedHashMap<PlayerId, MafiaNightActionPayload>()
        for ((actorId, ciphertext) in state.sealedNightActionsByPlayer) {
            MafiaDealGenerator.openNightActionByDealer(
                roomId = roomId,
                matchId = state.matchId,
                nightRound = state.dayRound,
                dealerPlayerId = dealerPlayerId,
                dealerHpkeKeyPair = dealerKeyPair,
                ciphertext = ciphertext
            ).onSuccess { payload ->
                if (payload.actorPlayerId == actorId && payload.nightRound == state.dayRound) {
                    decodedActions[actorId] = payload
                }
            }
        }
        val outcome = MafiaDealGenerator.resolveNightActions(
            nightRound = state.dayRound,
            config = state.config,
            roleByPlayerId = bundle.revealPayload.roleByPlayerId,
            alivePlayerIds = state.alivePlayerIds,
            actionsByPlayerId = decodedActions,
            doctorSelfSavesUsed = bundle.doctorSelfSavesUsed,
            lastDoctorSaveTargetId = bundle.lastDoctorSaveTargetId,
            sniperShotUsed = bundle.sniperShotUsed,
            participants = state.participants
        )
        val sealedDetectiveReport = if (outcome.detectiveReport != null && outcome.detectivePlayerId != null) {
            val detKey = publicKeysByPlayer[outcome.detectivePlayerId]
            if (detKey != null) {
                MafiaDealGenerator.sealDetectiveReportForPlayer(
                    roomId = roomId,
                    matchId = state.matchId,
                    detectivePlayerId = outcome.detectivePlayerId,
                    detectiveHpkePublicKey = detKey,
                    report = outcome.detectiveReport
                ).getOrNull()
            } else {
                null
            }
        } else {
            null
        }
        val updatedBundle = bundle.copy(
            doctorSelfSavesUsed = outcome.updatedDoctorSelfSavesUsed,
            lastDoctorSaveTargetId = outcome.updatedLastDoctorSaveTargetId,
            sniperShotUsed = outcome.updatedSniperShotUsed
        )
        val isGameOver = outcome.winnerTeam != null
        val updatedDealerEnvelope = if (!isGameOver) {
            val dealerPub = publicKeysByPlayer[dealerPlayerId] ?: dealerKeyPair.exportPublicKey()
            MafiaDealGenerator.sealUpdatedDealerSecretBundle(
                roomId = roomId,
                matchId = state.matchId,
                dealerPlayerId = dealerPlayerId,
                dealerHpkePublicKey = dealerPub,
                bundle = updatedBundle,
                sealerHook = sealerHook
            ).getOrNull()
        } else {
            null
        }
        secretBundleMatchId = state.matchId
        secretBundle = updatedBundle
        return MafiaCommand.CommitNightResolution(
            nightRound = state.dayRound,
            morningReport = outcome.morningReport,
            sealedDetectiveReport = sealedDetectiveReport,
            updatedDealerSealedEnvelope = updatedDealerEnvelope,
            finalRevealPayload = if (isGameOver) bundle.revealPayload else null,
            salt = if (isGameOver) bundle.salt else null,
            nowLogicalMs = nowLogicalMs
        )
    }

    private fun loadBundle(state: MafiaMatchState): MafiaDealerSecretBundle? {
        val context = HiddenDealContext(
            roomId = roomId,
            matchId = state.matchId,
            roundIndex = 1,
            gameId = MafiaConstants.GAME_ID
        )
        val cached = secretBundle
            ?.takeIf { secretBundleMatchId == state.matchId }
            ?.takeIf { candidate ->
                HiddenStateCommitment.verifyCommitment(
                    expectedHash = state.revealCommitmentHash,
                    context = context,
                    revealPayload = MafiaRevealPayloadCodec.encode(candidate.revealPayload),
                    salt = candidate.salt
                )
            }
        if (cached != null) return cached
        val dealerKeyPair = keyPairsByPlayer[dealerPlayerId] ?: return null
        return MafiaDealGenerator.openDealerSecretBundle(
            roomId = roomId,
            matchState = state,
            dealerPlayerId = dealerPlayerId,
            dealerHpkeKeyPair = dealerKeyPair,
            sealerHook = sealerHook
        ).getOrNull()?.also {
            secretBundleMatchId = state.matchId
            secretBundle = it
        }
    }
}

/**
 * Pure in-memory HPKE dealer helper for Spy Pass-and-Play.
 * Mirrors [com.example.session.games.lifecycle.SpyLifecycleDriver] without Raft/SQLite.
 */
internal class PassAndPlaySpyDealer(
    private val roomId: RoomId,
    private val dealerPlayerId: PlayerId,
    keyPairsByPlayer: Map<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair>,
    publicKeysByPlayer: Map<PlayerId, HpkePublicKey>,
    private val random: SecurityRandom,
    private val sealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()
) {
    private val keyPairsByPlayer: MutableMap<PlayerId, PrivatePayloadSealer.HpkeRecipientKeyPair> =
        keyPairsByPlayer.toMutableMap()
    private val publicKeysByPlayer: MutableMap<PlayerId, HpkePublicKey> =
        publicKeysByPlayer.toMutableMap()
    private val dealerBundles = HashMap<String, com.example.game.spy.SpyDealerSecretBundle>()
    private val cachedRoleCards = HashMap<String, SpyPrivateRoleCard>()

    fun clearSecrets() {
        keyPairsByPlayer.clear()
        publicKeysByPlayer.clear()
        dealerBundles.values.forEach { it.salt.fill(0) }
        dealerBundles.clear()
        cachedRoleCards.clear()
    }

    fun createRoundDealCommand(
        state: SpyMatchState,
        nowLogicalMs: Long
    ): Result<SpyCommand.CommitSealedRoundDeal> {
        return SpyRoundDealGenerator.generateAndSealRoundDeal(
            roomId = roomId,
            matchId = state.matchId,
            roundIndex = state.currentRoundIndex,
            config = state.config,
            participants = state.participants,
            usedLocationIds = state.usedLocationIds,
            dealerPlayerId = dealerPlayerId,
            verifiedHpkeKeys = publicKeysByPlayer,
            nowLogicalMs = nowLogicalMs,
            sealerHook = sealerHook,
            random = random
        ).map { generated ->
            val bundleKey = "${state.matchId}:r${state.currentRoundIndex}"
            dealerBundles[bundleKey] = generated.secretBundle
            generated.command
        }
    }

    fun openRoleCardFor(
        state: SpyMatchState,
        playerId: PlayerId
    ): SpyPrivateRoleCard? {
        val round = state.currentRound ?: return null
        if (playerId !in round.sealedRoleCardsByPlayer) return null
        val key = "${state.matchId}:r${round.roundIndex}:${playerId.value}"
        cachedRoleCards[key]?.let { return it }
        val keyPair = keyPairsByPlayer[playerId] ?: return null
        return SpyRoundDealGenerator.openLocalRoleCard(
            roomId = roomId,
            matchState = state,
            localPlayerId = playerId,
            localHpkeKeyPair = keyPair,
            sealerHook = sealerHook
        ).getOrNull()?.also { cachedRoleCards[key] = it }
    }

    fun nextDealerCommand(
        state: SpyMatchState,
        nowLogicalMs: Long
    ): SpyCommand? {
        if (state.phase == SpyRoundPhase.DEALING_PENDING) {
            return createRoundDealCommand(state, nowLogicalMs).getOrNull()
        }
        val round = state.currentRound ?: return null
        if (!round.awaitingIndictmentResolution && !round.awaitingReveal && round.pendingSheriffShot == null) {
            return null
        }
        val bundle = loadBundle(state) ?: return null
        val mode = state.config.resolvedVariantMode
        val revealPayload = bundle.revealPayload
        val spySet = revealPayload.spyPlayerIds.toSet()

        fun revealCmd(): SpyCommand.CommitRoundReveal = SpyCommand.CommitRoundReveal(
            roundIndex = round.roundIndex,
            revealPayload = revealPayload,
            salt = bundle.salt,
            nowLogicalMs = nowLogicalMs
        )

        val pendingShot = round.pendingSheriffShot
        if (pendingShot != null) {
            val isSheriff = pendingShot.shooterPlayerId == revealPayload.sheriffPlayerId
            val isTargetTrueSpy = pendingShot.targetPlayerId in spySet &&
                pendingShot.targetPlayerId != revealPayload.jokerPlayerId
            val remainingAfterShot =
                round.remainingActivePlayerIds(state.activePlayerIds) - pendingShot.targetPlayerId
            val remainingSpies =
                spySet.count { it in remainingAfterShot && it != revealPayload.jokerPlayerId }
            return if (isSheriff && isTargetTrueSpy && remainingSpies > 0) {
                SpyCommand.ResolveSheriffShotElimination(
                    roundIndex = round.roundIndex,
                    shooterPlayerId = pendingShot.shooterPlayerId,
                    eliminatedSpyPlayerId = pendingShot.targetPlayerId,
                    nowLogicalMs = nowLogicalMs
                )
            } else {
                revealCmd()
            }
        }

        if (round.pendingMrWhiteGuessMode && (round.pendingMrWhiteGuess != null || round.spyGuessTimedOut)) {
            val mrGuess = round.pendingMrWhiteGuess
            val mrWhiteWon = mrGuess != null &&
                mrGuess.guesserPlayerId == revealPayload.mrWhitePlayerId &&
                PersianWordNormalizer.normalize(mrGuess.guessedWordFa) ==
                PersianWordNormalizer.normalize(revealPayload.citizenWordFa ?: revealPayload.locationNameFa)
            val caught = round.caughtSpyPlayerId
            if (mrWhiteWon || caught == null) return revealCmd()
            val remainingAfter = round.remainingActivePlayerIds(state.activePlayerIds) - caught
            val remNonCitizens = spySet.count { it in remainingAfter }
            val remCitizens = remainingAfter.count { it !in spySet }
            return if (remNonCitizens > 0 && remNonCitizens < remCitizens) {
                SpyCommand.ResolveMultiEliminationStep(
                    roundIndex = round.roundIndex,
                    eliminatedPlayerId = caught,
                    eliminatedRole = SpySecretRole.MR_WHITE,
                    nowLogicalMs = nowLogicalMs
                )
            } else {
                revealCmd()
            }
        }

        val indicted = round.indictedPlayerId
        if (round.awaitingIndictmentResolution && indicted != null) {
            val remainingAfter = round.remainingActivePlayerIds(state.activePlayerIds) - indicted
            return when (mode) {
                SpyVariantMode.MR_WHITE -> {
                    if (indicted == revealPayload.mrWhitePlayerId && round.pendingMrWhiteGuess == null) {
                        SpyCommand.OpenMrWhiteGuess(round.roundIndex, indicted, nowLogicalMs)
                    } else {
                        val remNonCitizens = spySet.count { it in remainingAfter }
                        val remCitizens = remainingAfter.count { it !in spySet }
                        if (remNonCitizens == 0 || remNonCitizens >= remCitizens) {
                            revealCmd()
                        } else {
                            val role = revealPayload.trueRoleByPlayerId[indicted]
                                ?: if (indicted in spySet) SpySecretRole.BLIND_SPY else SpySecretRole.CITIZEN
                            SpyCommand.ResolveMultiEliminationStep(round.roundIndex, indicted, role, nowLogicalMs)
                        }
                    }
                }
                SpyVariantMode.BLACK_SPY -> {
                    when {
                        indicted == revealPayload.jokerPlayerId -> revealCmd()
                        indicted in spySet -> {
                            val remSpies = spySet.count { it in remainingAfter }
                            when {
                                remSpies > 0 -> SpyCommand.ResolveMultiEliminationStep(
                                    round.roundIndex, indicted, SpySecretRole.SPY, nowLogicalMs
                                )
                                state.config.allowSpyLastChanceGuess && round.pendingSpyGuess == null ->
                                    SpyCommand.OpenSpyLastChanceGuess(round.roundIndex, indicted, nowLogicalMs)
                                else -> revealCmd()
                            }
                        }
                        else -> revealCmd()
                    }
                }
                SpyVariantMode.BLIND_SPY -> {
                    if (indicted in spySet && spySet.count { it in remainingAfter } > 0) {
                        SpyCommand.ResolveMultiEliminationStep(
                            round.roundIndex, indicted, SpySecretRole.BLIND_SPY, nowLogicalMs
                        )
                    } else {
                        revealCmd()
                    }
                }
                else -> {
                    if (indicted in spySet && state.config.allowSpyLastChanceGuess && round.pendingSpyGuess == null) {
                        SpyCommand.OpenSpyLastChanceGuess(round.roundIndex, indicted, nowLogicalMs)
                    } else {
                        revealCmd()
                    }
                }
            }
        }
        return revealCmd()
    }

    private fun loadBundle(state: SpyMatchState): com.example.game.spy.SpyDealerSecretBundle? {
        val round = state.currentRound ?: return null
        val bundleKey = "${state.matchId}:r${round.roundIndex}"
        val dealContext = HiddenDealContext(
            roomId = roomId,
            matchId = state.matchId,
            roundIndex = round.roundIndex,
            gameId = SpyConstants.GAME_ID
        )
        val cached = dealerBundles[bundleKey]?.takeIf { candidate ->
            HiddenStateCommitment.verifyCommitment(
                expectedHash = round.revealCommitmentHash,
                context = dealContext,
                revealPayload = SpyRevealPayloadCodec.encode(candidate.revealPayload),
                salt = candidate.salt
            )
        }
        if (cached != null) return cached
        val dealerKeyPair = keyPairsByPlayer[dealerPlayerId] ?: return null
        return SpyRoundDealGenerator.openDealerSecretBundle(
            roomId = roomId,
            matchState = state,
            dealerPlayerId = dealerPlayerId,
            dealerHpkeKeyPair = dealerKeyPair,
            sealerHook = sealerHook
        ).getOrNull()?.also { dealerBundles[bundleKey] = it }
    }
}

internal fun defaultMafiaPassAndPlayConfig(): MafiaConfig = MafiaConfig(
    dayDiscussionSeconds = 180,
    dayVotingSeconds = 90,
    defenseSeconds = 60,
    nightActionsSeconds = 90,
    roleRevealGraceMs = 600_000L,
    morningReportDurationMs = 120_000L
)

internal fun defaultSpyPassAndPlayConfig(): SpyConfig = SpyConfig(
    roundDurationSeconds = 300
)
