package com.example.game.mafia.narrator

import com.example.core.util.PersianDigits
import java.security.SecureRandom

/**
 * موتور خالص و بدون وابستگی اندرویدی برای حالت «راوی اختیاری مافیا» (God-Mode).
 *
 * - در تولید به‌صورت پیش‌فرض از `SecureRandom().nextLong()` برای بذر تصادفی استفاده می‌کند.
 * - با ارسال `seed` مشخص، تمام بُرزدن نقش‌ها و چرخه مسابقه ۱۰۰٪ قطعی و قابل بازتولید است.
 */
object MafiaNarratorEngine {

    /**
     * محاسبه توزیع متوازن نقش‌ها برای ۵ تا ۱۲ بازیکن با تضمین همیشگی `mafiaTotal < citizenTotal`.
     */
    fun recommendedRoleCounts(
        playerCount: Int,
        config: MafiaNarratorConfig = MafiaNarratorConfig()
    ): NarratorRoleCounts {
        require(playerCount in MafiaNarratorConstants.MIN_PLAYERS..MafiaNarratorConstants.MAX_PLAYERS) {
            "تعداد بازیکنان مافیا باید بین ${
                PersianDigits.format(MafiaNarratorConstants.MIN_PLAYERS)
            } تا ${
                PersianDigits.format(MafiaNarratorConstants.MAX_PLAYERS)
            } نفر باشد."
        }

        val mafiaTotal = when (playerCount) {
            5 -> 1
            6, 7 -> 2
            8, 9, 10 -> 3
            else -> 4
        }
        val godfather = if (
            config.includeGodfather &&
            playerCount >= MafiaNarratorConstants.MIN_GODFATHER_PLAYERS
        ) {
            1
        } else {
            0
        }
        val mafia = mafiaTotal - godfather
        val citizenTotal = playerCount - mafiaTotal
        val doctor = 1
        val detective = 1
        val sniper = if (config.includeSniper && citizenTotal >= 3) 1 else 0
        val citizen = citizenTotal - doctor - detective - sniper

        require(mafiaTotal < citizenTotal) {
            "تعداد مافیا باید اکیداً کمتر از شهروندان باشد."
        }

        return NarratorRoleCounts(
            godfather = godfather,
            mafia = mafia,
            doctor = doctor,
            detective = detective,
            sniper = sniper,
            citizen = citizen
        )
    }

    /**
     * شروع یک مسابقه جدید با توزیع تصادفی متوازن نقش‌ها و ورود به فاز [NarratorPhase.ROLE_DISTRIBUTION].
     */
    fun startMatch(
        playerNames: List<String>,
        narratorName: String = "راوی",
        config: MafiaNarratorConfig = MafiaNarratorConfig(),
        seed: Long? = null
    ): MafiaNarratorState {
        require(playerNames.size in MafiaNarratorConstants.MIN_PLAYERS..MafiaNarratorConstants.MAX_PLAYERS) {
            "تعداد بازیکنان مافیا باید بین ${
                PersianDigits.format(MafiaNarratorConstants.MIN_PLAYERS)
            } تا ${
                PersianDigits.format(MafiaNarratorConstants.MAX_PLAYERS)
            } نفر باشد."
        }
        val trimmedNames = playerNames.map { it.trim() }
        require(trimmedNames.all { it.isNotEmpty() }) {
            "نام تمام بازیکنان باید غیرخالی باشد."
        }

        val uniqueNames = deduplicateNames(trimmedNames)
        val effectiveSeed = seed ?: SecureRandom().nextLong()
        val roleCounts = recommendedRoleCounts(uniqueNames.size, config)
        val shuffledRoles = deterministicShuffle(roleCounts.toRoleList(), effectiveSeed)

        val players = uniqueNames.mapIndexed { index, displayName ->
            val role = shuffledRoles[index]
            NarratorPlayerSeat(
                playerId = "p_$index",
                displayName = displayName,
                seatIndex = index,
                role = role,
                faction = role.faction,
                isAlive = true
            )
        }

        val cleanNarrator = narratorName.trim().ifEmpty { "راوی" }
        val initialSniperShots = if (roleCounts.sniper > 0) config.maxSniperShots else 0

        return MafiaNarratorState(
            players = players,
            narratorName = cleanNarrator,
            config = config,
            roundNumber = 1,
            phase = NarratorPhase.ROLE_DISTRIBUTION,
            distributionCursorIndex = 0,
            doctorSelfSavesUsed = 0,
            sniperShotsRemaining = initialSniperShots,
            nightDraft = NarratorNightDraft(),
            lastMorningReport = null,
            dayVoteCounts = emptyMap(),
            roundLogs = emptyList(),
            winnerFaction = null,
            winReasonFa = null,
            rngSeed = effectiveSeed
        )
    }

    /**
     * تأیید مشاهده مخفی نقش توسط بازیکن فعلی و حرکت به بازیکن بعدی (یا شروع شب ۱).
     */
    fun confirmCurrentPlayerSawRole(state: MafiaNarratorState): MafiaNarratorState {
        require(state.phase == NarratorPhase.ROLE_DISTRIBUTION) {
            "این عملیات فقط در فاز پخش نقش‌ها مجاز است."
        }
        val nextIndex = state.distributionCursorIndex + 1
        return if (nextIndex < state.players.size) {
            state.copy(distributionCursorIndex = nextIndex)
        } else {
            state.copy(
                phase = NarratorPhase.NIGHT_MAFIA,
                distributionCursorIndex = state.players.lastIndex,
                nightDraft = NarratorNightDraft()
            )
        }
    }

    /**
     * ثبت هدف شلیک شبانه تیم مافیا (`null` = بدون شلیک) و انتقال خودکار به گام معتبر بعدی شب.
     */
    fun recordMafiaTarget(
        state: MafiaNarratorState,
        targetPlayerId: String?
    ): MafiaNarratorState {
        require(state.phase == NarratorPhase.NIGHT_MAFIA) {
            "این عملیات فقط در فاز شب مافیا مجاز است."
        }
        if (targetPlayerId != null) {
            val target = requireAlivePlayer(state, targetPlayerId)
            require(!target.role.isMafiaFaction) {
                "مافیا نمی‌تواند هم‌تیمی خودش را هدف بگیرد."
            }
        }
        val updated = state.copy(
            nightDraft = state.nightDraft.copy(mafiaTargetId = targetPlayerId)
        )
        return advanceFromNightStep(updated, completedPhase = NarratorPhase.NIGHT_MAFIA)
    }

    /**
     * ثبت نجات شبانه دکتر (`null` = بدون نجات) با اعمال سقف خودنجاتی و انتقال به گام بعدی.
     */
    fun recordDoctorSave(
        state: MafiaNarratorState,
        targetPlayerId: String?
    ): MafiaNarratorState {
        require(state.phase == NarratorPhase.NIGHT_DOCTOR) {
            "این عملیات فقط در فاز شب دکتر مجاز است."
        }
        val doctor = state.alivePlayerWithRole(NarratorRole.DOCTOR)
            ?: return advanceFromNightStep(state, completedPhase = NarratorPhase.NIGHT_DOCTOR)

        var newSelfSavesUsed = state.doctorSelfSavesUsed
        if (targetPlayerId != null) {
            requireAlivePlayer(state, targetPlayerId)
            if (targetPlayerId == doctor.playerId) {
                require(state.doctorSelfSavesUsed < state.config.maxDoctorSelfSaves) {
                    "سقف خودنجاتی دکتر تکمیل شده است."
                }
                newSelfSavesUsed += 1
            }
        }

        val updated = state.copy(
            doctorSelfSavesUsed = newSelfSavesUsed,
            nightDraft = state.nightDraft.copy(doctorSaveTargetId = targetPlayerId)
        )
        return advanceFromNightStep(updated, completedPhase = NarratorPhase.NIGHT_DOCTOR)
    }

    /**
     * ثبت استعلام شبانه کارآگاه (`null` = رد کردن استعلام) و محاسبه فوری نتیجه برای نمایش به راوی.
     * برای حرکت به گام بعدی باید [advanceAfterDetective] صدا زده شود تا راوی فرصت اعلام نتیجه را داشته باشد.
     */
    fun recordDetectiveQuery(
        state: MafiaNarratorState,
        targetPlayerId: String?
    ): MafiaNarratorState {
        require(state.phase == NarratorPhase.NIGHT_DETECTIVE) {
            "این عملیات فقط در فاز شب کارآگاه مجاز است."
        }
        val detective = state.alivePlayerWithRole(NarratorRole.DETECTIVE)
            ?: return advanceFromNightStep(state, completedPhase = NarratorPhase.NIGHT_DETECTIVE)

        if (targetPlayerId == null) {
            return state.copy(
                nightDraft = state.nightDraft.copy(
                    detectiveQueryTargetId = null,
                    detectiveQueryPositive = null
                )
            )
        }

        val target = requireAlivePlayer(state, targetPlayerId)
        require(target.playerId != detective.playerId) {
            "کارآگاه نمی‌تواند از خودش استعلام بگیرد."
        }

        val isPositive = target.role.appearsPositiveToDetective
        return state.copy(
            nightDraft = state.nightDraft.copy(
                detectiveQueryTargetId = target.playerId,
                detectiveQueryPositive = isPositive
            )
        )
    }

    /**
     * عبور از فاز کارآگاه به گام معتبر بعدی شب (تک‌تیرانداز یا گزارش صبح).
     */
    fun advanceAfterDetective(state: MafiaNarratorState): MafiaNarratorState {
        require(state.phase == NarratorPhase.NIGHT_DETECTIVE) {
            "این عملیات فقط در فاز شب کارآگاه مجاز است."
        }
        return advanceFromNightStep(state, completedPhase = NarratorPhase.NIGHT_DETECTIVE)
    }

    /**
     * ثبت شلیک یا انصراف تک‌تیرانداز (`null` = بدون شلیک و بدون مصرف تیر) و محاسبه گزارش صبح.
     */
    fun recordSniperAction(
        state: MafiaNarratorState,
        targetPlayerId: String?
    ): MafiaNarratorState {
        require(state.phase == NarratorPhase.NIGHT_SNIPER) {
            "این عملیات فقط در فاز شب تک‌تیرانداز مجاز است."
        }
        val sniper = state.alivePlayerWithRole(NarratorRole.SNIPER)
            ?: return resolveNight(state)

        if (targetPlayerId == null) {
            return resolveNight(
                state.copy(
                    nightDraft = state.nightDraft.copy(
                        sniperTargetId = null,
                        sniperSkipped = true
                    )
                )
            )
        }

        require(state.sniperShotsRemaining > 0) {
            "تک‌تیرانداز دیگر تیری در اختیار ندارد."
        }
        val target = requireAlivePlayer(state, targetPlayerId)
        require(target.playerId != sniper.playerId) {
            "تک‌تیرانداز نمی‌تواند به خودش شلیک کند."
        }

        val updated = state.copy(
            sniperShotsRemaining = state.sniperShotsRemaining - 1,
            nightDraft = state.nightDraft.copy(
                sniperTargetId = target.playerId,
                sniperSkipped = false
            )
        )
        return resolveNight(updated)
    }

    /**
     * انتقال از گزارش صبح به گفتگوی روز (یا پایان مسابقه در صورت احراز شرط برد پس از کشته‌های شب).
     */
    fun proceedFromMorningToDay(state: MafiaNarratorState): MafiaNarratorState {
        require(state.phase == NarratorPhase.MORNING_REPORT) {
            "این عملیات فقط در فاز گزارش صبح مجاز است."
        }
        val winner = checkWinner(state.players)
        if (winner != null) {
            val report = state.lastMorningReport
            val finalLog = report?.let {
                NarratorRoundLog(
                    roundNumber = it.roundNumber,
                    publicMorningSummaryFa = it.publicMorningSummaryFa,
                    narratorPrivateNotesFa = it.narratorPrivateNotesFa,
                    nightEliminatedPlayerIds = it.eliminatedPlayerIds,
                    dayVoteCounts = emptyMap(),
                    dayEliminatedPlayerId = null,
                    dayEliminationSummaryFa = "مسابقه پیش از رأی‌گیری روز به پایان رسید."
                )
            }
            return state.copy(
                phase = NarratorPhase.MATCH_FINISHED,
                roundLogs = if (finalLog != null) state.roundLogs + finalLog else state.roundLogs,
                winnerFaction = winner,
                winReasonFa = buildWinReasonFa(winner)
            )
        }
        return state.copy(
            phase = NarratorPhase.DAY_DISCUSSION,
            dayVoteCounts = emptyMap()
        )
    }

    /**
     * ورود از گفتگوی روز به رأی‌گیری روز با صفرکردن آرای قبلی.
     */
    fun startDayVoting(state: MafiaNarratorState): MafiaNarratorState {
        require(state.phase == NarratorPhase.DAY_DISCUSSION) {
            "رأی‌گیری روز فقط پس از گفتگوی روز قابل شروع است."
        }
        return state.copy(
            phase = NarratorPhase.DAY_VOTING,
            dayVoteCounts = emptyMap()
        )
    }

    /**
     * افزایش یا کاهش تعداد رأی یک بازیکن زنده در فاز رأی‌گیری روز (محدودشده به `0..alivePlayers.size`).
     */
    fun adjustDayVote(
        state: MafiaNarratorState,
        targetPlayerId: String,
        delta: Int
    ): MafiaNarratorState {
        require(state.phase == NarratorPhase.DAY_VOTING) {
            "تغییر رأی فقط در فاز رأی‌گیری روز مجاز است."
        }
        requireAlivePlayer(state, targetPlayerId)
        val currentCount = state.dayVoteCounts[targetPlayerId] ?: 0
        val maxVotes = state.alivePlayers.size
        val nextCount = (currentCount + delta).coerceIn(0, maxVotes)
        val updatedVotes = LinkedHashMap(state.dayVoteCounts)
        if (nextCount == 0) {
            updatedVotes.remove(targetPlayerId)
        } else {
            updatedVotes[targetPlayerId] = nextCount
        }
        return state.copy(dayVoteCounts = updatedVotes)
    }

    /**
     * نهایی‌کردن نتیجه روز (`null` = بدون خروج امروز)، ثبت گزارش دور در تاریخچه و بررسی شرط برد.
     */
    fun resolveDayElimination(
        state: MafiaNarratorState,
        eliminatedPlayerId: String?
    ): MafiaNarratorState {
        require(state.phase == NarratorPhase.DAY_VOTING) {
            "اعلام نتیجه خروج روز فقط در فاز رأی‌گیری روز مجاز است."
        }

        var updatedPlayers = state.players
        val daySummaryFa: String
        if (eliminatedPlayerId != null) {
            val target = requireAlivePlayer(state, eliminatedPlayerId)
            updatedPlayers = updatedPlayers.map { seat ->
                if (seat.playerId == eliminatedPlayerId) {
                    seat.copy(
                        isAlive = false,
                        eliminatedOnRound = state.roundNumber,
                        eliminationReason = NarratorEliminationReason.DAY_VOTE
                    )
                } else {
                    seat
                }
            }
            daySummaryFa = if (state.config.revealEliminatedRoleOnExit) {
                "${target.displayName} (${target.role.titleFa}) با رأی روز از بازی خارج شد."
            } else {
                "${target.displayName} با رأی روز از بازی خارج شد."
            }
        } else {
            daySummaryFa = MafiaNarratorConstants.NO_DAY_ELIMINATION_FA
        }

        val morning = state.lastMorningReport
        val roundLog = NarratorRoundLog(
            roundNumber = state.roundNumber,
            publicMorningSummaryFa = morning?.publicMorningSummaryFa
                ?: MafiaNarratorConstants.NO_KILL_MORNING_SUMMARY_FA,
            narratorPrivateNotesFa = morning?.narratorPrivateNotesFa.orEmpty(),
            nightEliminatedPlayerIds = morning?.eliminatedPlayerIds.orEmpty(),
            dayVoteCounts = state.dayVoteCounts.toMap(),
            dayEliminatedPlayerId = eliminatedPlayerId,
            dayEliminationSummaryFa = daySummaryFa
        )

        val winner = checkWinner(updatedPlayers)
        return if (winner != null) {
            state.copy(
                players = updatedPlayers,
                phase = NarratorPhase.MATCH_FINISHED,
                dayVoteCounts = state.dayVoteCounts.toMap(),
                roundLogs = state.roundLogs + roundLog,
                winnerFaction = winner,
                winReasonFa = buildWinReasonFa(winner)
            )
        } else {
            state.copy(
                players = updatedPlayers,
                roundNumber = state.roundNumber + 1,
                phase = NarratorPhase.NIGHT_MAFIA,
                nightDraft = NarratorNightDraft(),
                lastMorningReport = null,
                dayVoteCounts = emptyMap(),
                roundLogs = state.roundLogs + roundLog
            )
        }
    }

    /**
     * بررسی شرط پیروزی:
     * - اگر هیچ مافیای زنده‌ای باقی نمانده باشد: [NarratorFaction.CITIZEN]
     * - اگر تعداد مافیای زنده برابر یا بیشتر از شهروندان زنده باشد: [NarratorFaction.MAFIA]
     * - در غیر این صورت: `null`
     */
    fun checkWinner(players: List<NarratorPlayerSeat>): NarratorFaction? {
        val aliveMafia = players.count { it.isAlive && it.faction == NarratorFaction.MAFIA }
        val aliveCitizens = players.count { it.isAlive && it.faction == NarratorFaction.CITIZEN }
        return when {
            aliveMafia == 0 -> NarratorFaction.CITIZEN
            aliveMafia >= aliveCitizens -> NarratorFaction.MAFIA
            else -> null
        }
    }

    private fun advanceFromNightStep(
        state: MafiaNarratorState,
        completedPhase: NarratorPhase
    ): MafiaNarratorState {
        val orderedNightPhases = listOf(
            NarratorPhase.NIGHT_MAFIA,
            NarratorPhase.NIGHT_DOCTOR,
            NarratorPhase.NIGHT_DETECTIVE,
            NarratorPhase.NIGHT_SNIPER
        )
        val startIndex = orderedNightPhases.indexOf(completedPhase) + 1
        for (i in startIndex until orderedNightPhases.size) {
            val candidate = orderedNightPhases[i]
            val isApplicable = when (candidate) {
                NarratorPhase.NIGHT_DOCTOR -> state.alivePlayerWithRole(NarratorRole.DOCTOR) != null
                NarratorPhase.NIGHT_DETECTIVE -> state.alivePlayerWithRole(NarratorRole.DETECTIVE) != null
                NarratorPhase.NIGHT_SNIPER ->
                    state.alivePlayerWithRole(NarratorRole.SNIPER) != null && state.sniperShotsRemaining > 0
                NarratorPhase.NIGHT_MAFIA -> true
                else -> false
            }
            if (isApplicable) {
                return state.copy(phase = candidate)
            }
        }
        return resolveNight(state)
    }

    private fun resolveNight(state: MafiaNarratorState): MafiaNarratorState {
        val draft = state.nightDraft
        val privateNotes = mutableListOf<String>()
        val eliminations = LinkedHashMap<String, NarratorEliminationReason>()

        val mafiaTarget = draft.mafiaTargetId?.let { state.playerById(it) }
        val doctorSaveTarget = draft.doctorSaveTargetId?.let { state.playerById(it) }
        val detectiveTarget = draft.detectiveQueryTargetId?.let { state.playerById(it) }
        val sniperTarget = draft.sniperTargetId?.let { state.playerById(it) }
        val aliveSniper = state.alivePlayerWithRole(NarratorRole.SNIPER)

        // ۱. ثبت یادداشت مافیا و بررسی نجات دکتر
        if (mafiaTarget != null) {
            if (doctorSaveTarget != null && doctorSaveTarget.playerId == mafiaTarget.playerId) {
                privateNotes += "مافیا به «${mafiaTarget.displayName}» شلیک کرد اما دکتر او را نجات داد."
            } else {
                eliminations[mafiaTarget.playerId] = NarratorEliminationReason.MAFIA_SHOT
                privateNotes += "شلیک مافیا به «${mafiaTarget.displayName}» اصابت کرد."
            }
        } else {
            privateNotes += "مافیا امشب شلیکی ثبت نکرد."
        }

        // ۲. ثبت یادداشت دکتر (در صورتی که روی هدف دیگری جز هدف مافیا بود)
        if (state.alivePlayerWithRole(NarratorRole.DOCTOR) != null) {
            if (doctorSaveTarget == null) {
                privateNotes += "دکتر امشب کسی را نجات نداد."
            } else if (mafiaTarget?.playerId != doctorSaveTarget.playerId) {
                privateNotes += "دکتر از «${doctorSaveTarget.displayName}» محافظت کرد."
            }
        }

        // ۳. ثبت یادداشت کارآگاه
        if (state.alivePlayerWithRole(NarratorRole.DETECTIVE) != null) {
            if (detectiveTarget == null || draft.detectiveQueryPositive == null) {
                privateNotes += "کارآگاه امشب استعلامی نگرفت."
            } else {
                val badge = if (draft.detectiveQueryPositive) {
                    MafiaNarratorConstants.DETECTIVE_POSITIVE_BADGE_FA
                } else {
                    MafiaNarratorConstants.DETECTIVE_NEGATIVE_BADGE_FA
                }
                privateNotes += "استعلام کارآگاه درباره «${detectiveTarget.displayName}»: $badge."
            }
        }

        // ۴. بررسی شلیک تک‌تیرانداز
        if (sniperTarget != null && aliveSniper != null) {
            if (sniperTarget.role.isMafiaFaction) {
                if (doctorSaveTarget != null && doctorSaveTarget.playerId == sniperTarget.playerId) {
                    privateNotes += "تک‌تیرانداز به «${sniperTarget.displayName}» (مافیا) شلیک کرد اما دکتر او را نجات داد."
                } else {
                    eliminations[sniperTarget.playerId] = NarratorEliminationReason.SNIPER_SHOT
                    privateNotes += "تک‌تیرانداز با دقت به «${sniperTarget.displayName}» (${sniperTarget.role.titleFa}) شلیک کرد."
                }
            } else {
                eliminations[aliveSniper.playerId] = NarratorEliminationReason.SNIPER_MISFIRE
                privateNotes += "تک‌تیرانداز به شهروند «${sniperTarget.displayName}» شلیک کرد؛ شهروند زنده ماند و «${aliveSniper.displayName}» حذف شد."
            }
        } else if (draft.sniperSkipped) {
            privateNotes += "تک‌تیرانداز امشب از شلیک صرف‌نظر کرد."
        }

        val updatedPlayers = state.players.map { seat ->
            val reason = eliminations[seat.playerId]
            if (reason != null && seat.isAlive) {
                seat.copy(
                    isAlive = false,
                    eliminatedOnRound = state.roundNumber,
                    eliminationReason = reason
                )
            } else {
                seat
            }
        }

        val eliminatedIds = eliminations.keys.toList()
        val publicSummaryFa = if (eliminatedIds.isEmpty()) {
            MafiaNarratorConstants.NO_KILL_MORNING_SUMMARY_FA
        } else {
            val formatted = eliminatedIds.mapNotNull { id ->
                val seat = updatedPlayers.firstOrNull { it.playerId == id } ?: return@mapNotNull null
                if (state.config.revealEliminatedRoleOnExit) {
                    "«${seat.displayName}» (${seat.role.titleFa})"
                } else {
                    "«${seat.displayName}»"
                }
            }
            "دیشب ${formatted.joinToString(" و ")} از بازی خارج شدند."
        }

        val report = NarratorMorningReport(
            roundNumber = state.roundNumber,
            eliminatedPlayerIds = eliminatedIds,
            publicMorningSummaryFa = publicSummaryFa,
            narratorPrivateNotesFa = privateNotes
        )

        return state.copy(
            players = updatedPlayers,
            phase = NarratorPhase.MORNING_REPORT,
            lastMorningReport = report
        )
    }

    private fun requireAlivePlayer(
        state: MafiaNarratorState,
        playerId: String
    ): NarratorPlayerSeat {
        val seat = state.playerById(playerId)
            ?: throw IllegalArgumentException("بازیکن با شناسه $playerId یافت نشد.")
        require(seat.isAlive) {
            "بازیکن «${seat.displayName}» از بازی خارج شده است."
        }
        return seat
    }

    private fun buildWinReasonFa(winner: NarratorFaction): String = when (winner) {
        NarratorFaction.CITIZEN -> "تمامی اعضای مافیا از بازی خارج شدند؛ شهروندان پیروز شدند."
        NarratorFaction.MAFIA -> "تعداد مافیا به تعداد شهروندان رسید؛ تیم مافیا پیروز شد."
    }

    private fun deduplicateNames(names: List<String>): List<String> {
        val seen = HashMap<String, Int>()
        return names.map { name ->
            val count = (seen[name] ?: 0) + 1
            seen[name] = count
            if (count == 1) name else "$name (${PersianDigits.format(count)})"
        }
    }

    /**
     * بُرزدن ۱۰۰٪ قطعی Fisher-Yates با مولد سبک SplitMix64.
     */
    private fun <T> deterministicShuffle(items: List<T>, seed: Long): List<T> {
        val result = items.toMutableList()
        var state = seed
        fun nextLong(): Long {
            state += -0x61c8864680b583ebL
            var z = state
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }
        for (i in result.lastIndex downTo 1) {
            val raw = nextLong() and Long.MAX_VALUE
            val j = (raw % (i + 1).toLong()).toInt()
            val tmp = result[i]
            result[i] = result[j]
            result[j] = tmp
        }
        return result
    }
}
