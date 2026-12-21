package com.example.session.games

import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.chaharbarg.ChaharBargBinaryCodec
import com.example.game.chaharbarg.ChaharBargCommand
import com.example.game.chaharbarg.ChaharBargConfig
import com.example.game.chaharbarg.ChaharBargLocalCardEntry
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.codenames.CodenamesBinaryCodec
import com.example.game.codenames.CodenamesCardState
import com.example.game.codenames.CodenamesCommand
import com.example.game.codenames.CodenamesConfig
import com.example.game.codenames.CodenamesMatchState
import com.example.game.codenames.CodenamesPhase
import com.example.game.core.GameParticipantSnapshot
import com.example.game.dotsandboxes.BoardEdge
import com.example.game.dotsandboxes.DotsAndBoxesBinaryCodec
import com.example.game.dotsandboxes.DotsAndBoxesCommand
import com.example.game.dotsandboxes.DotsAndBoxesConfig
import com.example.game.dotsandboxes.DotsAndBoxesMatchState
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.dotsandboxes.EdgeOrientation
import com.example.game.esmfamil.EsmFamilBinaryCodec
import com.example.game.esmfamil.EsmFamilCommand
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilMatchState
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.game.esmfamil.EsmFamilRoundState
import com.example.game.haftkhabis.HaftKhabisConfig
import com.example.game.haftkhabis.HaftKhabisLocalCardEntry
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.hokm.HokmBinaryCodec
import com.example.game.hokm.HokmCommand
import com.example.game.hokm.HokmConfig
import com.example.game.hokm.HokmLocalCardEntry
import com.example.game.hokm.HokmMatchState
import com.example.game.hokm.HokmPhase
import com.example.game.hokm.HokmPlayedCard
import com.example.game.khafashi.KhafashiBinaryCodec
import com.example.game.khafashi.KhafashiCommand
import com.example.game.khafashi.KhafashiConfig
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.khafashi.KhafashiMistakeReason
import com.example.game.khafashi.KhafashiPhase
import com.example.game.mafia.MafiaBinaryCodec
import com.example.game.mafia.MafiaCommand
import com.example.game.mafia.MafiaConfig
import com.example.game.mafia.MafiaDealGenerator
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPhase
import com.example.game.mensch.MenschBinaryCodec
import com.example.game.mensch.MenschColor
import com.example.game.mensch.MenschCommand
import com.example.game.mensch.MenschConfig
import com.example.game.mensch.MenschMatchState
import com.example.game.mensch.MenschPhase
import com.example.game.spy.SpyBinaryCodec
import com.example.game.spy.SpyCommand
import com.example.game.spy.SpyConfig
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyRoundPhase
import com.example.game.spy.SpyRoundState
import com.example.game.uno.UnoBinaryCodec
import com.example.game.uno.UnoCard
import com.example.game.uno.UnoCardColor
import com.example.game.uno.UnoCardValue
import com.example.game.uno.UnoCommand
import com.example.game.uno.UnoConfig
import com.example.game.uno.UnoLocalCardEntry
import com.example.game.uno.UnoMatchState
import com.example.game.yogi.YogiBinaryCodec
import com.example.game.yogi.YogiCommand
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiMatchState
import com.example.game.yogi.YogiPhase
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomId
import com.example.raft.model.ActionId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.security.HpkePublicKey
import com.example.security.PrivatePayloadSealer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionGameCommandHandlerTest {

    private val localPlayer = PlayerId("player-local-1234567890")
    private val otherPlayer = PlayerId("player-other-9876543210")
    private val roomId = RoomId("room-cmd-test")
    private val participants = linkedMapOf(
        localPlayer to GameParticipantSnapshot(localPlayer, "آرش", 1L, ParticipantStatus.ACTIVE),
        otherPlayer to GameParticipantSnapshot(otherPlayer, "سارا", 2L, ParticipantStatus.ACTIVE)
    )

    private class Harness(
        val localPlayer: PlayerId,
        var roomId: RoomId? = RoomId("room-cmd-test"),
        var completedMatchCount: Int = 2,
        var nowMs: Long = 5_000L,
        var db: DotsAndBoxesMatchState? = null,
        var mensch: MenschMatchState? = null,
        var spy: SpyMatchState? = null,
        var codenames: CodenamesMatchState? = null,
        var uno: UnoMatchState? = null,
        var hk: HaftKhabisMatchState? = null,
        var cb: ChaharBargMatchState? = null,
        var kh: KhafashiMatchState? = null,
        var yg: YogiMatchState? = null,
        var hokm: HokmMatchState? = null,
        var esm: EsmFamilMatchState? = null,
        var resolveUnoCard: (RoomId, UnoMatchState, DeckSlotRef) -> UnoLocalCardEntry? = { _, _, _ -> null },
        var openUnoHand: (RoomId, UnoMatchState) -> Result<List<UnoLocalCardEntry>> = { _, _ -> Result.success(emptyList()) },
        var resolveHkCard: (RoomId, HaftKhabisMatchState, DeckSlotRef) -> HaftKhabisLocalCardEntry? = { _, _, _ -> null },
        var resolveCbCard: (RoomId, ChaharBargMatchState, DeckSlotRef) -> ChaharBargLocalCardEntry? = { _, _, _ -> null },
        var resolveHokmCardAndHand: (RoomId, HokmMatchState, DeckSlotRef) -> Pair<HokmLocalCardEntry?, List<HokmLocalCardEntry>> = { _, _, _ -> null to emptyList() },
        var draftChanged: Boolean = false,
        var lockedDraft: Map<String, String>? = null,
        var draftSnapshot: Map<String, String> = emptyMap(),
        var mafia: MafiaMatchState? = null,
        var dealerKeys: Map<PlayerId, HpkePublicKey> = emptyMap()
    ) {
        private var seq = 0
        val enqueued = mutableListOf<Pair<ActionId, VersionedPayloadEnvelope>>()
        val flushedRounds = mutableListOf<Int>()
        var publishCount = 0

        val handler = SessionGameCommandHandler(
            localPlayerId = localPlayer,
            activeRoomId = { roomId },
            completedMatchCount = { completedMatchCount },
            nowMs = { nowMs },
            nextActionId = { prefix -> ActionId("$prefix-${++seq}") },
            enqueueCommand = { id, env -> enqueued += id to env },
            publishSnapshot = { publishCount++ },
            dotsAndBoxesState = { db },
            menschState = { mensch },
            spyState = { spy },
            codenamesState = { codenames },
            unoState = { uno },
            haftKhabisState = { hk },
            chaharBargState = { cb },
            khafashiState = { kh },
            yogiState = { yg },
            hokmState = { hokm },
            currentEsmFamilState = { esm },
            resolveUnoCard = { r, s, ref -> resolveUnoCard(r, s, ref) },
            openUnoHand = { r, s -> openUnoHand(r, s) },
            resolveHaftKhabisCard = { r, s, ref -> resolveHkCard(r, s, ref) },
            resolveChaharBargCard = { r, s, ref -> resolveCbCard(r, s, ref) },
            resolveHokmCardAndHand = { r, s, ref -> resolveHokmCardAndHand(r, s, ref) },
            updateLocalDraftEntry = { _, _ -> draftChanged },
            lockDraftForFlush = { lockedDraft },
            snapshotDraftEntries = { draftSnapshot },
            onRoundFlushed = { flushedRounds += it },
            mafiaState = { mafia },
            dealerHpkePublicKey = { dealerKeys[it] }
        )
    }

    @Test
    fun inactiveGames_returnExactFailureMessages_andEnqueueNothing() {
        val h = Harness(localPlayer)

        assertEquals(
            "مسابقه فعال «نقطه و خط» وجود ندارد.",
            h.handler.claimDotsAndBoxesEdge(BoardEdge(EdgeOrientation.HORIZONTAL, 0, 0)).exceptionOrNull()?.message
        )
        assertEquals(
            "مسابقه فعال «منچ» وجود ندارد.",
            h.handler.rollMenschDice().exceptionOrNull()?.message
        )
        assertEquals(
            "مسابقه فعال «جاسوس» وجود ندارد.",
            h.handler.acknowledgeSpyRoleSeen().exceptionOrNull()?.message
        )
        assertEquals(
            "مسابقه فعال «کدنیمز» وجود ندارد.",
            h.handler.submitCodenamesClue("دریا", 2).exceptionOrNull()?.message
        )
        assertEquals(
            "مسابقه فعال «اونو» وجود ندارد.",
            h.handler.drawUnoCard().exceptionOrNull()?.message
        )
        assertEquals(
            "مسابقه فعال «هفت خبیث» وجود ندارد.",
            h.handler.drawHaftKhabisCard().exceptionOrNull()?.message
        )
        assertEquals(
            "مسابقه فعال «چهاربرگ / پاسور» وجود ندارد.",
            h.handler.advanceChaharBargAfterHandResults().exceptionOrNull()?.message
        )
        assertEquals(
            "مسابقه فعال «خفاشی» وجود ندارد.",
            h.handler.startKhafashiCountingRound().exceptionOrNull()?.message
        )
        assertEquals(
            "مسابقه فعال «یوگی» وجود ندارد.",
            h.handler.drawYogiCard().exceptionOrNull()?.message
        )
        assertEquals(
            "مسابقه فعال «حکم» وجود ندارد.",
            h.handler.selectHokmTrump(PlayingSuit.HEARTS).exceptionOrNull()?.message
        )
        assertEquals(
            "No active EsmFamil match",
            h.handler.pressStop().exceptionOrNull()?.message
        )
        assertEquals(
            "No active round",
            h.handler.approveScores().exceptionOrNull()?.message
        )

        assertTrue(h.enqueued.isEmpty())
        assertEquals(0, h.publishCount)
    }

    @Test
    fun dotsAndBoxes_andMensch_validatePhaseAndEncodeExpectedCommands() {
        val h = Harness(
            localPlayer = localPlayer,
            db = DotsAndBoxesMatchState(
                config = DotsAndBoxesConfig(),
                phase = DotsAndBoxesPhase.PLAYING,
                participants = participants,
                turnOrder = listOf(localPlayer, otherPlayer),
                currentTurnPlayerId = localPlayer,
                horizontalEdges = emptyList(),
                verticalEdges = emptyList(),
                boxOwners = emptyList(),
                scores = mapOf(localPlayer to 0, otherPlayer to 0),
                lastEventLogicalMs = 6_000L
            ),
            mensch = MenschMatchState(
                config = MenschConfig(),
                phase = MenschPhase.AWAITING_ROLL,
                participants = participants,
                turnOrder = listOf(localPlayer, otherPlayer),
                colorByPlayer = mapOf(localPlayer to MenschColor.RED, otherPlayer to MenschColor.BLUE),
                pawnsByPlayer = emptyMap(),
                currentTurnPlayerId = localPlayer,
                turnSequenceNumber = 4L,
                lastEventLogicalMs = 2_000L
            )
        )

        val edge = BoardEdge(EdgeOrientation.HORIZONTAL, 1, 2)
        val dbId = h.handler.claimDotsAndBoxesEdge(edge).getOrThrow()
        assertEquals("db-edge-room-cmd-test-m2-0-1-2-${localPlayer.value.take(20)}", dbId.value)
        val dbCmd = DotsAndBoxesBinaryCodec.decodeFromEnvelope(h.enqueued[0].second) as DotsAndBoxesCommand.ClaimEdge
        assertEquals(6_001L, dbCmd.nowLogicalMs)
        assertEquals(edge, dbCmd.edge)

        val rollId = h.handler.rollMenschDice().getOrThrow()
        assertEquals("mensch-roll-room-cmd-test-m2-t4-${localPlayer.value.take(16)}", rollId.value)
        val rollCmd = MenschBinaryCodec.decodeFromEnvelope(h.enqueued[1].second) as MenschCommand.RollDice
        assertEquals(5_000L, rollCmd.nowLogicalMs)

        assertEquals(
            "ابتدا باید تاس بریزید.",
            h.handler.moveMenschPawn(0).exceptionOrNull()?.message
        )

        h.mensch = h.mensch!!.copy(phase = MenschPhase.AWAITING_MOVE)
        val moveId = h.handler.moveMenschPawn(2).getOrThrow()
        assertEquals("mensch-move-room-cmd-test-m2-t4-p2-${localPlayer.value.take(16)}", moveId.value)
        val moveCmd = MenschBinaryCodec.decodeFromEnvelope(h.enqueued[2].second) as MenschCommand.MovePawn
        assertEquals(2, moveCmd.pawnIndex)
        assertEquals(3, h.publishCount)
    }

    @Test
    fun spy_andCodenames_validateInputsAndTrimValues() {
        val round = SpyRoundState(
            roundIndex = 3,
            dealerPlayerId = localPlayer,
            startingAskerPlayerId = localPlayer,
            sealedRoleCardsByPlayer = emptyMap(),
            dealerSealedRevealEnvelope = ByteArray(0),
            revealCommitmentHash = ByteArray(0),
            roleRevealStartedAtLogicalMs = 1_000L,
            roleRevealGraceDeadlineLogicalMs = 5_000L,
            discussionRemainingMs = 60_000L,
            lastEventLogicalMs = 1_000L
        )
        val h = Harness(
            localPlayer = localPlayer,
            spy = SpyMatchState(
                matchId = "spy-m1",
                config = SpyConfig(),
                phase = SpyRoundPhase.DISCUSSION,
                currentRoundIndex = 3,
                participants = participants,
                enabledLocations = emptyList(),
                currentRound = round
            ),
            codenames = CodenamesMatchState(
                matchId = "cn-m1",
                config = CodenamesConfig(enforceBoardWordClueCheck = true),
                phase = CodenamesPhase.SPYMASTER_CLUE,
                participants = participants,
                cards = listOf(CodenamesCardState(index = 0, wordFa = "سیب")),
                turnCounter = 5,
                lastEventLogicalMs = 1_000L
            )
        )

        assertEquals(
            "رأی‌گیری فعالی وجود ندارد.",
            h.handler.castSpyVote(otherPlayer).exceptionOrNull()?.message
        )
        val guessId = h.handler.submitMrWhiteWordGuess("  دریا  ").getOrThrow()
        assertEquals("spy-mrwhite-guess-spy-m1-r3-${localPlayer.value.take(20)}", guessId.value)
        val guessCmd = SpyBinaryCodec.decodeFromEnvelope(h.enqueued[0].second) as SpyCommand.SubmitMrWhiteWordGuess
        assertEquals("دریا", guessCmd.guessedWordFa)

        val badWhitespace = h.handler.submitCodenamesClue("دو کلمه", 2)
        assertTrue(badWhitespace.exceptionOrNull() is IllegalArgumentException)

        val conflict = h.handler.submitCodenamesClue("سیب", 1)
        assertTrue(conflict.exceptionOrNull() is IllegalArgumentException)
        assertTrue(conflict.exceptionOrNull()!!.message!!.contains("سیب"))

        val clueId = h.handler.submitCodenamesClue(" کوه ", 2).getOrThrow()
        assertEquals("cn-clue-cn-m1-t5-${localPlayer.value.take(20)}", clueId.value)
        val clueCmd = CodenamesBinaryCodec.decodeFromEnvelope(h.enqueued[1].second) as CodenamesCommand.SubmitClue
        assertEquals("کوه", clueCmd.clueWordFa)
        assertEquals(2, clueCmd.count)
    }

    @Test
    fun uno_andChaharBarg_handleMissingCardsAndDiscardAllExtras() {
        val mainSlot = DeckSlotRef(deckEpoch = 1, slotIndex = 0)
        val matchSlot = DeckSlotRef(deckEpoch = 1, slotIndex = 1)
        val otherSlot = DeckSlotRef(deckEpoch = 1, slotIndex = 2)
        val mainEntry = UnoLocalCardEntry(mainSlot, UnoCard(UnoCardColor.RED, UnoCardValue.FIVE), ByteArray(16) { 1 })
        val matchEntry = UnoLocalCardEntry(matchSlot, UnoCard(UnoCardColor.RED, UnoCardValue.NINE), ByteArray(16) { 2 })
        val otherEntry = UnoLocalCardEntry(otherSlot, UnoCard(UnoCardColor.BLUE, UnoCardValue.TWO), ByteArray(16) { 3 })
        val cbEntry = ChaharBargLocalCardEntry(
            mainSlot,
            StandardPlayingCard(PlayingSuit.CLUBS, PlayingRank.JACK),
            ByteArray(16) { 7 }
        )

        val h = Harness(
            localPlayer = localPlayer,
            uno = UnoMatchState(matchId = "uno-1", config = UnoConfig(), roundIndex = 2, turnCounter = 6),
            cb = ChaharBargMatchState(matchId = "cb-1", config = ChaharBargConfig(), handIndex = 1, turnCounter = 3)
        )

        assertEquals(
            "این کارت در دست رمزنگاری‌شده شما یافت نشد.",
            h.handler.playUnoCard(mainSlot).exceptionOrNull()?.message
        )
        assertEquals(
            "این کارت در دست رمزنگاری‌شده شما یافت نشد.",
            h.handler.playChaharBargCard(mainSlot).exceptionOrNull()?.message
        )
        assertTrue(h.enqueued.isEmpty())

        h.openUnoHand = { _, _ -> Result.failure(IllegalStateException("decrypt failed")) }
        assertEquals("decrypt failed", h.handler.playUnoDiscardAll(mainSlot).exceptionOrNull()?.message)
        assertTrue(h.enqueued.isEmpty())

        h.openUnoHand = { _, _ -> Result.success(listOf(mainEntry, matchEntry, otherEntry)) }
        val discardId = h.handler.playUnoDiscardAll(mainSlot).getOrThrow()
        assertEquals("uno-discard-all-uno-1-r2-t6-1_0", discardId.value)
        val discardCmd = UnoBinaryCodec.decodeFromEnvelope(h.enqueued[0].second) as UnoCommand.PlayDiscardAll
        assertEquals(1, discardCmd.extraMatchingEntries.size)
        assertEquals(matchSlot.slotIndex, discardCmd.extraMatchingEntries[0].slotIndex)

        h.resolveCbCard = { _, _, _ -> cbEntry }
        val cbId = h.handler.playChaharBargCard(mainSlot, listOf(matchSlot)).getOrThrow()
        assertEquals("cb-play-cb-1-h1-t3-1_0", cbId.value)
        val cbCmd = ChaharBargBinaryCodec.decodeFromEnvelope(h.enqueued[1].second) as ChaharBargCommand.PlayCard
        assertEquals(listOf(matchSlot), cbCmd.capturedTableSlotRefs)
    }

    @Test
    fun hokm_enforcesFollowSuit_andAllowsLegalCard() {
        val heartsSlot = DeckSlotRef(deckEpoch = 1, slotIndex = 0)
        val spadesSlot = DeckSlotRef(deckEpoch = 1, slotIndex = 1)
        val heartsEntry = HokmLocalCardEntry(
            heartsSlot,
            StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.TEN),
            ByteArray(16) { 4 }
        )
        val spadesEntry = HokmLocalCardEntry(
            spadesSlot,
            StandardPlayingCard(PlayingSuit.SPADES, PlayingRank.ACE),
            ByteArray(16) { 5 }
        )
        val hand = listOf(heartsEntry, spadesEntry)

        val h = Harness(
            localPlayer = localPlayer,
            hokm = HokmMatchState(
                matchId = "hokm-1",
                config = HokmConfig(),
                handIndex = 2,
                phase = HokmPhase.PLAYING,
                trumpSuit = PlayingSuit.SPADES,
                currentTurnPlayerId = localPlayer,
                currentTrick = listOf(
                    HokmPlayedCard(
                        playerId = otherPlayer,
                        slotRef = DeckSlotRef(1, 9),
                        card = StandardPlayingCard(PlayingSuit.HEARTS, PlayingRank.ACE)
                    )
                ),
                turnCounter = 4
            ),
            resolveHokmCardAndHand = { _, _, ref -> hand.firstOrNull { it.slotRef == ref } to hand }
        )

        assertEquals(
            "باید خال زمینه (دل) را بازی کنید.",
            h.handler.playHokmCard(spadesSlot).exceptionOrNull()?.message
        )
        assertTrue(h.enqueued.isEmpty())

        val playId = h.handler.playHokmCard(heartsSlot).getOrThrow()
        assertEquals("hokm-play-hokm-1-h2-t4-1_0", playId.value)
        val playCmd = HokmBinaryCodec.decodeFromEnvelope(h.enqueued[0].second) as HokmCommand.PlayCard
        assertEquals(heartsSlot.slotIndex, playCmd.entry.slotIndex)
    }

    @Test
    fun khafashi_yogi_andEsmFamil_behaveIdentically() {
        val h = Harness(
            localPlayer = localPlayer,
            kh = KhafashiMatchState(
                matchId = "kh-1",
                config = KhafashiConfig(),
                phase = KhafashiPhase.COUNTING,
                participants = participants,
                turnOrder = listOf(localPlayer, otherPlayer),
                currentTurnPlayerId = otherPlayer,
                currentStep = 3,
                swapNumberA = 2,
                swapNumberB = 5,
                activeRules = emptyList(),
                remainingNumberPool = emptyList(),
                remainingMissionPool = emptyList(),
                mistakesByPlayer = mapOf(localPlayer to 0, otherPlayer to 0),
                completedRunsCount = 1,
                roundAttemptSeq = 2,
                turnSequenceNumber = 7L
            ),
            yg = YogiMatchState(
                matchId = "yg-1",
                config = YogiConfig(),
                phase = YogiPhase.TURN_DRAW,
                participants = participants,
                turnOrder = listOf(localPlayer, otherPlayer),
                currentTurnPlayerId = localPlayer,
                deckRemaining = emptyList(),
                activeConstraintsByPlayer = emptyMap(),
                livesRemainingByPlayer = mapOf(localPlayer to 2, otherPlayer to 2),
                maxConstraintsHeldByPlayer = mapOf(localPlayer to 0, otherPlayer to 0),
                turnsSurvivedByPlayer = mapOf(localPlayer to 0, otherPlayer to 0),
                turnSequenceNumber = 9L
            ),
            esm = EsmFamilMatchState(
                config = EsmFamilConfig(),
                phase = EsmFamilRoundPhase.WRITING,
                participants = participants,
                currentRound = EsmFamilRoundState(
                    roundIndex = 2,
                    letter = "ب",
                    startedAtLogicalMs = 1_000L,
                    lastEventLogicalMs = 1_500L,
                    effectiveStopThreshold = 1
                )
            ),
            lockedDraft = mapOf("اسم" to "بهرام")
        )

        val stepId = h.handler.completeKhafashiCountStep(3).getOrThrow()
        assertEquals("kh-step-kh-1-r1-a2-s3", stepId.value)
        assertTrue(KhafashiBinaryCodec.decodeFromEnvelope(h.enqueued[0].second) is KhafashiCommand.CompleteCountStep)

        val reportId = h.handler.reportKhafashiMistake().getOrThrow()
        assertEquals("kh-report-kh-1-r1-a2-s3-t7", reportId.value)
        val reportCmd = KhafashiBinaryCodec.decodeFromEnvelope(h.enqueued[1].second) as KhafashiCommand.ReportMistake
        assertEquals(otherPlayer, reportCmd.accusedPlayerId)
        assertEquals(KhafashiMistakeReason.PLAYER_ERROR, reportCmd.reason)

        val drawId = h.handler.drawYogiCard().getOrThrow()
        assertEquals("yg-draw-yg-1-t9", drawId.value)
        assertTrue(YogiBinaryCodec.decodeFromEnvelope(h.enqueued[2].second) is YogiCommand.DrawConstraintCard)

        val beforeDraftPublish = h.publishCount
        h.draftChanged = false
        assertFalse(h.handler.updateLocalDraft("اسم", "بهرام"))
        assertEquals(beforeDraftPublish, h.publishCount)
        h.draftChanged = true
        assertTrue(h.handler.updateLocalDraft("اسم", "بابک"))
        assertEquals(beforeDraftPublish + 1, h.publishCount)

        val stopId = h.handler.pressStop().getOrThrow()
        assertEquals("stop-room-cmd-test-r2-${localPlayer.value}", stopId.value)
        assertEquals(listOf(2), h.flushedRounds)
        val stopCmd = EsmFamilBinaryCodec.decodeFromEnvelope(h.enqueued[3].second) as EsmFamilCommand.PressStop
        assertEquals(mapOf("اسم" to "بهرام"), stopCmd.answersSnapshot)
    }

    @Test
    fun mafiaCommands_dispatchAndSealNightActionWithDealerHpkeKey() {
        val dealerKeyPair = PrivatePayloadSealer.generateRecipientKeyPair()
        val dealerPub = dealerKeyPair.exportPublicKey()
        val h = Harness(localPlayer = localPlayer)

        // Inactive match returns exact Persian error
        assertEquals(
            "مسابقه فعال «مافیا» وجود ندارد.",
            h.handler.acknowledgeMafiaRoleSeen().exceptionOrNull()?.message
        )
        assertTrue(h.enqueued.isEmpty())

        val nightState = MafiaMatchState(
            matchId = "mafia-cmd-1",
            config = MafiaConfig(),
            phase = MafiaPhase.NIGHT_ACTIONS,
            dayRound = 1,
            participants = participants,
            dealerPlayerId = otherPlayer,
            alivePlayerIds = setOf(localPlayer, otherPlayer),
            lastEventLogicalMs = 2_000L
        )
        h.mafia = nightState

        // Missing dealer HPKE key must fail with Persian error and enqueue nothing
        assertEquals(
            "کلید عمومی رمزنگاری پخش‌کننده هنوز تأیید نشده است.",
            h.handler.submitMafiaNightAction(MafiaNightActionType.DETECTIVE_INSPECT, otherPlayer)
                .exceptionOrNull()?.message
        )
        assertTrue(h.enqueued.isEmpty())

        // With verified dealer key, night action is HPKE-sealed and decryptable only by dealer
        h.dealerKeys = mapOf(otherPlayer to dealerPub)
        val nightId = h.handler.submitMafiaNightAction(
            MafiaNightActionType.DETECTIVE_INSPECT,
            otherPlayer
        ).getOrThrow()
        assertEquals("mafia-night-mafia-cmd-1-n1-${localPlayer.value.take(20)}", nightId.value)
        val nightCmd = MafiaBinaryCodec.decodeFromEnvelope(h.enqueued.last().second) as MafiaCommand.SubmitSealedNightAction
        val opened = MafiaDealGenerator.openNightActionByDealer(
            roomId = roomId,
            matchId = "mafia-cmd-1",
            nightRound = 1,
            dealerPlayerId = otherPlayer,
            dealerHpkeKeyPair = dealerKeyPair,
            ciphertext = nightCmd.sealedActionPayload
        ).getOrThrow()
        assertEquals(localPlayer, opened.actorPlayerId)
        assertEquals(MafiaNightActionType.DETECTIVE_INSPECT, opened.actionType)
        assertEquals(otherPlayer, opened.targetPlayerId)

        // Wrong peer cannot decrypt sealed night action
        val eavesdropper = PrivatePayloadSealer.generateRecipientKeyPair()
        assertTrue(
            MafiaDealGenerator.openNightActionByDealer(
                roomId = roomId,
                matchId = "mafia-cmd-1",
                nightRound = 1,
                dealerPlayerId = otherPlayer,
                dealerHpkeKeyPair = eavesdropper,
                ciphertext = nightCmd.sealedActionPayload
            ).isFailure
        )

        // Remaining 6 commands dispatch expected envelopes
        h.handler.acknowledgeMafiaRoleSeen().getOrThrow()
        assertTrue(MafiaBinaryCodec.decodeFromEnvelope(h.enqueued.last().second) is MafiaCommand.AcknowledgeRoleSeen)

        h.handler.advanceMafiaDiscussion().getOrThrow()
        assertTrue(MafiaBinaryCodec.decodeFromEnvelope(h.enqueued.last().second) is MafiaCommand.AdvanceDiscussion)

        h.handler.castMafiaDayVote(otherPlayer).getOrThrow()
        val dayVote = MafiaBinaryCodec.decodeFromEnvelope(h.enqueued.last().second) as MafiaCommand.CastDayVote
        assertEquals(otherPlayer, dayVote.targetPlayerId)

        h.handler.finishMafiaDefense().getOrThrow()
        assertTrue(MafiaBinaryCodec.decodeFromEnvelope(h.enqueued.last().second) is MafiaCommand.FinishDefense)

        h.handler.castMafiaEliminationVote(true).getOrThrow()
        val elimVote = MafiaBinaryCodec.decodeFromEnvelope(h.enqueued.last().second) as MafiaCommand.CastEliminationVote
        assertTrue(elimVote.approveElimination)

        h.handler.advanceMafiaMorningReport().getOrThrow()
        assertTrue(MafiaBinaryCodec.decodeFromEnvelope(h.enqueued.last().second) is MafiaCommand.AdvanceAfterMorningReport)
    }
}
