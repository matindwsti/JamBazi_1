package com.example.domain.model

import kotlin.random.Random

/**
 * موتور خالص و بدون وابستگی برای مدیریت چرخه حیات، پیشنهاد بازی، امتیازدهی و رتبه‌بندی «جام دورهمی».
 *
 * تمام قوانین ظرفیت بازیکنان مستقیماً از [PASS_AND_PLAY_GAME_SPECS] خوانده می‌شوند و
 * تولید بذر تصادفی پیش‌فرض از `SecureRandom` (از طریق [resolvePartyRandomSeed]) انجام می‌گیرد.
 */
object PartyTournamentEngine {
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 10
    const val MIN_LEGS: Int = 2
    const val MAX_LEGS: Int = 6
    const val MAX_TITLE_LENGTH: Int = 36
    const val MAX_PLAYER_NAME_LENGTH: Int = 24

    private const val CLASSIC_WINNER_POINTS = 3
    private const val CLASSIC_RUNNER_UP_POINTS = 2
    private const val CLASSIC_PARTICIPANT_POINTS = 1
    private const val WTA_WINNER_POINTS = 3

    private val SPECS_BY_ID: Map<String, PassAndPlayGameSpec> =
        PASS_AND_PLAY_GAME_SPECS.associateBy { it.gameId }

    private val TEAM_OR_CO_WINNER_GAME_IDS: Set<String> = setOf("codenames", "mafia", "spy", "pantomime")

    /**
     * فهرست دقیق بازی‌های Pass-and-Play سازگار با [playerCount].
     * به‌عنوان مثال برای ۳ نفر، `chahar_barg` (فقط ۲ یا ۴ نفره) و `codenames` (۴ تا ۱۰ نفره) حذف می‌شوند.
     */
    fun eligiblePassAndPlayGameIds(playerCount: Int): List<String> =
        PASS_AND_PLAY_GAME_SPECS
            .filter { it.supportsPlayerCount(playerCount) }
            .map { it.gameId }

    /**
     * پیشنهاد هوشمند و متنوع مراحل جام بدون تکرار متوالی (تا حد امکان).
     * اگر [seed] تهی باشد، از [resolvePartyRandomSeed] مبتنی بر `SecureRandom` استفاده می‌شود.
     */
    fun generateRecommendedLineup(
        playerCount: Int,
        legCount: Int,
        seed: Long? = null,
        preferredGameIds: List<String> = emptyList()
    ): List<String> {
        require(playerCount in MIN_PLAYERS..MAX_PLAYERS) {
            "Tournament playerCount must be in $MIN_PLAYERS..$MAX_PLAYERS, got $playerCount"
        }
        val targetCount = legCount.coerceIn(MIN_LEGS, MAX_LEGS)
        val eligible = eligiblePassAndPlayGameIds(playerCount)
        require(eligible.isNotEmpty()) {
            "No eligible Pass-and-Play games found for $playerCount players"
        }

        val rng = Random(resolvePartyRandomSeed(seed))
        val eligibleSet = eligible.toSet()

        // اولویت با بازی‌های پیشنهادی معتبر کاربر (بُر‌زده) و سپس سایر بازی‌های مجاز
        val preferredPool = preferredGameIds
            .map { it.trim() }
            .filter { it in eligibleSet }
            .distinct()
            .shuffled(rng)
        val remainingPool = eligible
            .filterNot { it in preferredPool }
            .shuffled(rng)

        val orderedUnique = preferredPool + remainingPool
        val selected = mutableListOf<String>()
        val usedCounts = mutableMapOf<String, Int>()
        val usedCategories = mutableMapOf<TournamentGameCategory, Int>()

        while (selected.size < targetCount) {
            val lastGameId = selected.lastOrNull()
            val lastCategory = lastGameId?.let { SPECS_BY_ID[it]?.category }

            val candidates = orderedUnique.filterNot { it == lastGameId }.ifEmpty { orderedUnique }
            val next = if (selected.size < orderedUnique.size) {
                // تا پیش از پایان بازی‌های یکتا، تنوع دسته‌بندی را ترجیح بده
                val unused = orderedUnique.filter { (usedCounts[it] ?: 0) == 0 }
                val diffCategory = unused.filter { SPECS_BY_ID[it]?.category != lastCategory }
                val pool = diffCategory.ifEmpty { unused }
                pool.minByOrNull { usedCategories[SPECS_BY_ID[it]?.category] ?: 0 } ?: pool.first()
            } else {
                // اگر تعداد مراحل از بازی‌های یکتا بیشتر بود، چرخه متوازن بدون تکرار متوالی
                val minUse = candidates.minOf { usedCounts[it] ?: 0 }
                val leastUsed = candidates.filter { (usedCounts[it] ?: 0) == minUse }
                val diffCategory = leastUsed.filter { SPECS_BY_ID[it]?.category != lastCategory }
                (diffCategory.ifEmpty { leastUsed })[rng.nextInt((diffCategory.ifEmpty { leastUsed }).size)]
            }

            selected += next
            usedCounts[next] = (usedCounts[next] ?: 0) + 1
            SPECS_BY_ID[next]?.category?.let { cat ->
                usedCategories[cat] = (usedCategories[cat] ?: 0) + 1
            }
        }
        return selected
    }

    /**
     * ایجاد یک «جام دورهمی» جدید با اعتبارسنجی دقیق تعداد بازیکنان، یکتایی نام‌ها و سازگاری هر بازی.
     */
    fun createTournament(
        titleFa: String = PartyTournamentState.DEFAULT_TITLE_FA,
        playerNames: List<String>,
        gameIds: List<String>,
        scoringPreset: TournamentScoringPreset = TournamentScoringPreset.CLASSIC_PODIUM,
        nowEpochMs: Long = System.currentTimeMillis(),
        tournamentId: String
    ): PartyTournamentState {
        val cleanTournamentId = tournamentId.trim()
        require(cleanTournamentId.isNotEmpty()) { "tournamentId must not be blank" }

        val cleanNames = sanitizeAndDeduplicatePlayerNames(playerNames)
        require(cleanNames.size in MIN_PLAYERS..MAX_PLAYERS) {
            "Tournament requires $MIN_PLAYERS..$MAX_PLAYERS non-blank players, got ${cleanNames.size}"
        }

        val cleanGameIds = gameIds.map { it.trim() }.filter { it.isNotEmpty() }
        require(cleanGameIds.size in MIN_LEGS..MAX_LEGS) {
            "Tournament requires $MIN_LEGS..$MAX_LEGS games, got ${cleanGameIds.size}"
        }

        val eligibleSet = eligiblePassAndPlayGameIds(cleanNames.size).toSet()
        cleanGameIds.forEach { gameId ->
            require(gameId in eligibleSet) {
                "Game '$gameId' is not eligible for ${cleanNames.size} players in Pass-and-Play tournament"
            }
        }

        val players = cleanNames.mapIndexed { index, name ->
            TournamentPlayer(id = "tp_${index + 1}", name = name)
        }
        val legs = cleanGameIds.mapIndexed { index, gameId ->
            TournamentLeg(
                legIndex = index,
                gameId = gameId,
                status = TournamentLegStatus.PENDING
            )
        }
        val cleanTitle = titleFa.trim().take(MAX_TITLE_LENGTH)
            .ifEmpty { PartyTournamentState.DEFAULT_TITLE_FA }

        return PartyTournamentState(
            tournamentId = cleanTournamentId,
            titleFa = cleanTitle,
            createdAtEpochMs = nowEpochMs,
            scoringPreset = scoringPreset,
            players = players,
            legs = legs,
            currentLegIndex = 0,
            isFinished = false,
            finishedAtEpochMs = null
        )
    }

    /**
     * ثبت نتیجه یک مرحله از جام با پشتیبانی از برندگان تکی و تیمی (چندبرنده‌ای) و رفتار idempotent.
     */
    fun recordLegResult(
        state: PartyTournamentState,
        legIndex: Int,
        winnerPlayerIds: List<String>,
        runnerUpPlayerIds: List<String> = emptyList(),
        summaryNoteFa: String = "",
        nowEpochMs: Long = System.currentTimeMillis()
    ): PartyTournamentState {
        require(legIndex in state.legs.indices) {
            "legIndex $legIndex out of bounds for ${state.legs.size} legs"
        }
        val targetLeg = state.legs[legIndex]
        val validPlayerIds = state.players.map { it.id }.toSet()
        val normalizedWinners = winnerPlayerIds
            .map { it.trim() }
            .filter { it in validPlayerIds }
            .distinct()
        require(normalizedWinners.isNotEmpty()) {
            "At least one valid winnerPlayerId is required"
        }
        val winnerSet = normalizedWinners.toSet()
        val normalizedRunnersUp = runnerUpPlayerIds
            .map { it.trim() }
            .filter { it in validPlayerIds && it !in winnerSet }
            .distinct()

        // رفتار idempotent: اگر همان مرحله قبلاً با همان نتیجه ثبت شده باشد تغییری نمی‌دهد
        if (targetLeg.status == TournamentLegStatus.COMPLETED &&
            targetLeg.winnerPlayerIds.toSet() == winnerSet &&
            targetLeg.runnerUpPlayerIds.toSet() == normalizedRunnersUp.toSet()
        ) {
            return state
        }
        require(!state.isFinished) {
            "Cannot modify leg $legIndex because tournament '${state.tournamentId}' is already finished"
        }
        require(targetLeg.status == TournamentLegStatus.PENDING) {
            "Leg $legIndex is already resolved with status ${targetLeg.status}"
        }

        val runnerUpSet = if (isTeamOrMultiWinnerLeg(targetLeg.gameId, normalizedWinners.size, state.players.size)) {
            emptySet()
        } else {
            normalizedRunnersUp.toSet()
        }

        val pointsByPlayer = buildMap {
            for (player in state.players) {
                val points = when (state.scoringPreset) {
                    TournamentScoringPreset.CLASSIC_PODIUM -> when {
                        player.id in winnerSet -> CLASSIC_WINNER_POINTS
                        player.id in runnerUpSet -> CLASSIC_RUNNER_UP_POINTS
                        else -> CLASSIC_PARTICIPANT_POINTS
                    }
                    TournamentScoringPreset.WINNER_TAKES_ALL ->
                        if (player.id in winnerSet) WTA_WINNER_POINTS else 0
                }
                put(player.id, points)
            }
        }

        val updatedLeg = targetLeg.copy(
            status = TournamentLegStatus.COMPLETED,
            winnerPlayerIds = normalizedWinners,
            runnerUpPlayerIds = runnerUpSet.toList(),
            pointsAwardedByPlayerId = pointsByPlayer,
            summaryNoteFa = summaryNoteFa.trim(),
            completedAtEpochMs = nowEpochMs
        )

        return advanceAfterLegResolution(state, updatedLeg, nowEpochMs)
    }

    /**
     * ردکردن یک مرحله با ۰ امتیاز برای تمام بازیکنان و رفتن به مرحله بعدی (یا پایان جام).
     */
    fun skipLeg(
        state: PartyTournamentState,
        legIndex: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PartyTournamentState {
        require(legIndex in state.legs.indices) {
            "legIndex $legIndex out of bounds for ${state.legs.size} legs"
        }
        val targetLeg = state.legs[legIndex]
        if (targetLeg.status == TournamentLegStatus.SKIPPED) {
            return state
        }
        require(!state.isFinished) {
            "Cannot skip leg $legIndex because tournament '${state.tournamentId}' is already finished"
        }
        require(targetLeg.status == TournamentLegStatus.PENDING) {
            "Cannot skip leg $legIndex with status ${targetLeg.status}"
        }
        val skippedLeg = targetLeg.copy(
            status = TournamentLegStatus.SKIPPED,
            winnerPlayerIds = emptyList(),
            runnerUpPlayerIds = emptyList(),
            pointsAwardedByPlayerId = state.players.associate { it.id to 0 },
            summaryNoteFa = "ردشده",
            completedAtEpochMs = nowEpochMs
        )
        return advanceAfterLegResolution(state, skippedLeg, nowEpochMs)
    }

    /**
     * محاسبه جدول رده‌بندی: مرتب‌سازی بر اساس مجموع امتیاز نزولی، سپس تعداد برد نزولی
     * و سپس ترتیب پایدار بازیکنان. در تساوی کامل (امتیاز و تعداد برد برابر)، رتبه مشترک
     * تخصیص داده می‌شود (مثلاً ۱، ۱، ۳).
     */
    fun computeStandings(state: PartyTournamentState): List<TournamentStandingRow> {
        data class Accum(
            val rosterOrder: Int,
            val player: TournamentPlayer,
            val totalPoints: Int,
            val legsWon: Int,
            val legsPlayed: Int,
            val pointsByLeg: Map<Int, Int>
        )

        val accumulated = state.players.mapIndexed { idx, player ->
            var total = 0
            var won = 0
            var played = 0
            val perLeg = linkedMapOf<Int, Int>()
            for (leg in state.legs) {
                if (leg.status == TournamentLegStatus.COMPLETED) {
                    val pts = leg.pointsAwardedByPlayerId[player.id] ?: 0
                    total += pts
                    played += 1
                    if (player.id in leg.winnerPlayerIds) won += 1
                    perLeg[leg.legIndex] = pts
                }
            }
            Accum(
                rosterOrder = idx,
                player = player,
                totalPoints = total,
                legsWon = won,
                legsPlayed = played,
                pointsByLeg = perLeg
            )
        }.sortedWith(
            compareByDescending<Accum> { it.totalPoints }
                .thenByDescending { it.legsWon }
                .thenBy { it.rosterOrder }
        )

        val rows = mutableListOf<TournamentStandingRow>()
        var currentRank = 1
        accumulated.forEachIndexed { idx, entry ->
            if (idx > 0) {
                val prev = accumulated[idx - 1]
                if (entry.totalPoints != prev.totalPoints || entry.legsWon != prev.legsWon) {
                    currentRank = idx + 1
                }
            }
            rows += TournamentStandingRow(
                rank = currentRank,
                playerId = entry.player.id,
                playerName = entry.player.name,
                totalPoints = entry.totalPoints,
                legsWon = entry.legsWon,
                legsPlayed = entry.legsPlayed,
                pointsByLegIndex = entry.pointsByLeg
            )
        }
        return rows
    }

    /**
     * تبدیل یک جام پایان‌یافته به خلاصه فشرده قابل نگهداری در تاریخچه.
     */
    fun toCompletedSummary(
        state: PartyTournamentState,
        finishedAtEpochMs: Long = state.finishedAtEpochMs ?: System.currentTimeMillis()
    ): CompletedTournamentSummary {
        val standings = computeStandings(state)
        val topScore = standings.firstOrNull()?.totalPoints ?: 0
        val champions = standings
            .filter { it.rank == 1 }
            .map { it.playerName }
        return CompletedTournamentSummary(
            tournamentId = state.tournamentId,
            titleFa = state.titleFa,
            finishedAtEpochMs = finishedAtEpochMs,
            playerCount = state.players.size,
            legCount = state.legs.size,
            championNames = champions,
            topScore = topScore,
            gameIds = state.legs.map { it.gameId }
        )
    }

    /**
     * نگاشت ایمن نتیجه [PlayerMatchRecord] خروجی [com.example.session.CompletedMatchRecordExtractor]
     * به شناسه‌های بازیکنان جام برای اتصال آماده فاز ۳۹B.
     */
    fun extractWinnersFromPassAndPlayMatch(
        matchRecord: PlayerMatchRecord,
        tournamentPlayers: List<TournamentPlayer>
    ): Pair<List<String>, String> {
        val rawWinner = matchRecord.winnerDisplayName.trim()
        if (rawWinner.isEmpty() || rawWinner == "—") {
            return emptyList<String>() to "برنده‌ای شناسایی نشد — لطفاً دستی انتخاب کنید"
        }

        val playersByNormName = tournamentPlayers.associateBy { normalizeNameKey(it.name) }
        val tokens = rawWinner
            .split(" و ", "،", ",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val matchedIds = tokens.mapNotNull { token ->
            playersByNormName[normalizeNameKey(token)]?.id
        }.distinct()

        return if (matchedIds.isNotEmpty()) {
            val matchedNames = matchedIds.mapNotNull { id ->
                tournamentPlayers.firstOrNull { it.id == id }?.name
            }
            matchedIds to "برنده: ${matchedNames.joinToString(" و ")}"
        } else {
            emptyList<String>() to "برنده اعلام‌شده: $rawWinner — لطفاً اعضای برنده را تأیید کنید"
        }
    }

    private fun advanceAfterLegResolution(
        state: PartyTournamentState,
        resolvedLeg: TournamentLeg,
        nowEpochMs: Long
    ): PartyTournamentState {
        val updatedLegs = state.legs.map { leg ->
            if (leg.legIndex == resolvedLeg.legIndex) resolvedLeg else leg
        }
        val nextPendingIdx = updatedLegs.indexOfFirst { it.status == TournamentLegStatus.PENDING }
        val isNowFinished = nextPendingIdx == -1
        return state.copy(
            legs = updatedLegs,
            currentLegIndex = if (isNowFinished) resolvedLeg.legIndex else nextPendingIdx,
            isFinished = isNowFinished,
            finishedAtEpochMs = if (isNowFinished) nowEpochMs else null
        )
    }

    private fun isTeamOrMultiWinnerLeg(
        gameId: String,
        winnerCount: Int,
        totalPlayers: Int
    ): Boolean =
        winnerCount > 1 ||
            gameId in TEAM_OR_CO_WINNER_GAME_IDS ||
            (gameId == "chahar_barg" && totalPlayers == 4)

    private fun sanitizeAndDeduplicatePlayerNames(rawNames: List<String>): List<String> {
        val seen = HashSet<String>()
        val result = mutableListOf<String>()
        for (raw in rawNames) {
            val base = raw.trim().take(MAX_PLAYER_NAME_LENGTH)
            if (base.isEmpty()) continue
            var candidate = base
            var suffix = 2
            while (!seen.add(normalizeNameKey(candidate))) {
                val suffixTag = " ($suffix)"
                candidate = base.take((MAX_PLAYER_NAME_LENGTH - suffixTag.length).coerceAtLeast(1)) + suffixTag
                suffix++
            }
            result += candidate
        }
        return result
    }

    private fun normalizeNameKey(name: String): String = name.trim().lowercase()
}
