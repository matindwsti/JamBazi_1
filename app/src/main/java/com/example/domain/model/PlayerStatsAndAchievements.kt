package com.example.domain.model

import kotlin.math.roundToInt

/**
 * حالت اجرای یک مسابقه ثبت‌شده در تاریخچه یکپارچه بازیکن.
 */
enum class MatchPlayMode(
    val wireCode: String,
    val titleFa: String
) {
    SOLO_AI("SOLO_AI", "تک‌نفره"),
    LOCAL_NETWORK("LOCAL_NETWORK", "شبکه محلی"),
    PASS_AND_PLAY("PASS_AND_PLAY", "تک‌گوشی");

    companion object {
        fun fromWireCode(raw: String?): MatchPlayMode =
            entries.firstOrNull { it.wireCode == raw } ?: LOCAL_NETWORK
    }
}

/**
 * نحوه انتساب نتیجه مسابقه به آمار شخصی بازیکن روی دستگاه فعلی.
 * مسابقات تک‌گوشی (Pass-and-Play) متعلق به کل جمع هستند و نباید آمار برد/باخت یا نوار پیروزی شخصی را تغییر دهند.
 */
enum class MatchOutcomeAttribution(
    val wireCode: String
) {
    PERSONAL_WIN("PERSONAL_WIN"),
    PERSONAL_LOSS("PERSONAL_LOSS"),
    GROUP_SHARED("GROUP_SHARED");

    companion object {
        fun fromWireCode(raw: String?): MatchOutcomeAttribution? =
            entries.firstOrNull { it.wireCode == raw }
    }
}

/**
 * رکورد سبک و یکتای یک مسابقه تکمیل‌شده برای آمار و دستاوردهای آفلاین بازیکن.
 * این مدل کاملاً Kotlin خالص است و هیچ وابستگی به Android یا Room ندارد.
 */
data class PlayerMatchRecord(
    val matchId: String,
    val gameId: String,
    val mode: MatchPlayMode,
    val didLocalPlayerWin: Boolean,
    val winnerDisplayName: String,
    val playerCount: Int,
    val botDifficulty: BotDifficulty? = null,
    val completedAtEpochMs: Long,
    val attribution: MatchOutcomeAttribution = defaultAttributionFor(mode, didLocalPlayerWin),
    val participantNames: List<String> = emptyList()
) {
    val isSharedGroupMatch: Boolean
        get() = attribution == MatchOutcomeAttribution.GROUP_SHARED

    val countsForPersonalStats: Boolean
        get() = attribution != MatchOutcomeAttribution.GROUP_SHARED

    val isPersonalWin: Boolean
        get() = attribution == MatchOutcomeAttribution.PERSONAL_WIN

    companion object {
        fun defaultAttributionFor(
            mode: MatchPlayMode,
            didLocalPlayerWin: Boolean
        ): MatchOutcomeAttribution = when {
            mode == MatchPlayMode.PASS_AND_PLAY -> MatchOutcomeAttribution.GROUP_SHARED
            didLocalPlayerWin -> MatchOutcomeAttribution.PERSONAL_WIN
            else -> MatchOutcomeAttribution.PERSONAL_LOSS
        }
    }
}

/**
 * آمار تجمیعی به تفکیک هر بازی.
 */
data class PerGameStat(
    val gameId: String,
    val played: Int,
    val wins: Int,
    val winRatePercent: Int,
    val personalPlayed: Int = played,
    val groupPlayed: Int = 0
)

/**
 * شمارنده‌های دائمی برای رکوردهایی که پس از عبور از سقف نگهداری (۲۰۰ رکورد اخیر)
 * از فهرست جزئیات حذف می‌شوند تا هیچ آماری از دست نرود.
 */
data class PlayerLifetimeCounters(
    val evictedMatches: Int = 0,
    val evictedPersonalMatches: Int = 0,
    val evictedWins: Int = 0,
    val evictedBestWinStreak: Int = 0,
    val evictedTrailingWinStreak: Int = 0,
    val evictedPassAndPlayMatches: Int = 0,
    val evictedLocalNetworkMatches: Int = 0,
    val evictedHardBotWins: Int = 0,
    val evictedCardGameWins: Int = 0,
    val evictedSocialDetectiveMatches: Int = 0,
    val evictedPerGamePlayed: Map<String, Int> = emptyMap(),
    val evictedPerGamePersonalPlayed: Map<String, Int> = emptyMap(),
    val evictedPerGameWins: Map<String, Int> = emptyMap(),
    val evictedUniqueGameIds: Set<String> = emptySet()
)

/**
 * بایگانی محدودشده آمار و تاریخچه یکپارچه بازیکن (حداکثر ۲۰۰ رکورد اخیر + شمارنده‌های دائمی).
 */
data class PlayerStatsArchive(
    val records: List<PlayerMatchRecord> = emptyList(),
    val lifetimeCounters: PlayerLifetimeCounters = PlayerLifetimeCounters()
) {
    /**
     * ثبت ایمن و idempotent یک مسابقه. اگر `matchId` تکراری یا خالی باشد تغییری اعمال نمی‌شود.
     */
    fun record(match: PlayerMatchRecord): Pair<PlayerStatsArchive, Boolean> {
        val cleanId = match.matchId.trim()
        if (cleanId.isEmpty() || match.gameId.isBlank()) return this to false
        if (records.any { it.matchId == cleanId }) return this to false

        val normalizedParticipants = match.participantNames
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val normalizedAttribution = match.attribution
        val normalized = match.copy(
            matchId = cleanId,
            gameId = match.gameId.trim(),
            didLocalPlayerWin = normalizedAttribution == MatchOutcomeAttribution.PERSONAL_WIN,
            winnerDisplayName = match.winnerDisplayName.trim().ifEmpty { "—" },
            playerCount = match.playerCount.coerceAtLeast(1),
            attribution = normalizedAttribution,
            participantNames = normalizedParticipants
        )

        val combined = (records + normalized)
            .sortedWith(
                compareByDescending<PlayerMatchRecord> { it.completedAtEpochMs }
                    .thenByDescending { it.matchId }
            )

        if (combined.size <= MAX_RETAINED_RECORDS) {
            return copy(records = combined) to true
        }

        val retained = combined.take(MAX_RETAINED_RECORDS)
        val evicted = combined.drop(MAX_RETAINED_RECORDS)
        val updatedCounters = foldEvictedRecords(lifetimeCounters, evicted)
        return PlayerStatsArchive(
            records = retained,
            lifetimeCounters = updatedCounters
        ) to true
    }

    fun computeStats(): PlayerProfileStats =
        PlayerStatsEngine.computeStats(archive = this)

    fun computeAchievements(stats: PlayerProfileStats = computeStats()): List<AchievementProgress> =
        PlayerStatsEngine.computeAchievements(stats = stats, records = records)

    fun computeRankTitleFa(stats: PlayerProfileStats = computeStats()): String {
        val unlockedCount = computeAchievements(stats).count { it.isUnlocked }
        return PlayerStatsEngine.rankTitleForUnlockedCount(unlockedCount)
    }

    companion object {
        const val MAX_RETAINED_RECORDS: Int = 200

        private fun foldEvictedRecords(
            base: PlayerLifetimeCounters,
            evicted: List<PlayerMatchRecord>
        ): PlayerLifetimeCounters {
            if (evicted.isEmpty()) return base
            val perGamePlayed = base.evictedPerGamePlayed.toMutableMap()
            val perGamePersonalPlayed = base.evictedPerGamePersonalPlayed.toMutableMap()
            val perGameWins = base.evictedPerGameWins.toMutableMap()
            val uniqueGames = base.evictedUniqueGameIds.toMutableSet()
            var total = base.evictedMatches
            var personalTotal = base.evictedPersonalMatches
            var wins = base.evictedWins
            var passAndPlay = base.evictedPassAndPlayMatches
            var localNetwork = base.evictedLocalNetworkMatches
            var hardBotWins = base.evictedHardBotWins
            var cardWins = base.evictedCardGameWins
            var socialMatches = base.evictedSocialDetectiveMatches
            var runningStreak = base.evictedTrailingWinStreak
            var bestStreak = base.evictedBestWinStreak

            val chronological = evicted.sortedWith(
                compareBy<PlayerMatchRecord> { it.completedAtEpochMs }.thenBy { it.matchId }
            )
            for (r in chronological) {
                total += 1
                uniqueGames.add(r.gameId)
                perGamePlayed[r.gameId] = (perGamePlayed[r.gameId] ?: 0) + 1
                if (r.mode == MatchPlayMode.PASS_AND_PLAY) passAndPlay += 1
                if (r.mode == MatchPlayMode.LOCAL_NETWORK) localNetwork += 1
                if (r.gameId in PlayerStatsEngine.SOCIAL_DETECTIVE_GAME_IDS) socialMatches += 1
                if (r.countsForPersonalStats) {
                    personalTotal += 1
                    perGamePersonalPlayed[r.gameId] = (perGamePersonalPlayed[r.gameId] ?: 0) + 1
                    if (r.isPersonalWin) {
                        wins += 1
                        perGameWins[r.gameId] = (perGameWins[r.gameId] ?: 0) + 1
                        if (r.mode == MatchPlayMode.SOLO_AI && r.botDifficulty == BotDifficulty.HARD) {
                            hardBotWins += 1
                        }
                        if (r.gameId in PlayerStatsEngine.CARD_GAME_IDS) {
                            cardWins += 1
                        }
                        runningStreak += 1
                        if (runningStreak > bestStreak) bestStreak = runningStreak
                    } else {
                        runningStreak = 0
                    }
                }
            }

            return PlayerLifetimeCounters(
                evictedMatches = total,
                evictedPersonalMatches = personalTotal,
                evictedWins = wins,
                evictedBestWinStreak = bestStreak,
                evictedTrailingWinStreak = runningStreak,
                evictedPassAndPlayMatches = passAndPlay,
                evictedLocalNetworkMatches = localNetwork,
                evictedHardBotWins = hardBotWins,
                evictedCardGameWins = cardWins,
                evictedSocialDetectiveMatches = socialMatches,
                evictedPerGamePlayed = perGamePlayed,
                evictedPerGamePersonalPlayed = perGamePersonalPlayed,
                evictedPerGameWins = perGameWins,
                evictedUniqueGameIds = uniqueGames
            )
        }
    }
}

/**
 * آمار تجمیعی پروفایل بازیکن.
 */
data class PlayerProfileStats(
    val totalMatches: Int = 0,
    val totalWins: Int = 0,
    val winRatePercent: Int = 0,
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val favoriteGameId: String? = null,
    val uniqueGamesPlayedCount: Int = 0,
    val passAndPlayMatchesCount: Int = 0,
    val localNetworkMatchesCount: Int = 0,
    val hardBotWinsCount: Int = 0,
    val cardGameWinsCount: Int = 0,
    val socialDetectiveMatchesCount: Int = 0,
    val perGameStats: Map<String, PerGameStat> = emptyMap(),
    val personalMatchesCount: Int = totalMatches,
    val groupMatchesCount: Int = 0
)

/**
 * ۸ دستاورد آفلاین و انگیزشی «جمع‌بازی».
 */
enum class JamBaziAchievementId(
    val titleFa: String,
    val descriptionFa: String,
    val target: Int
) {
    FIRST_VICTORY(
        titleFa = "اولین پیروزی",
        descriptionFa = "ثبت اولین پیروزی",
        target = 1
    ),
    WIN_STREAK_3(
        titleFa = "آتشِ برد",
        descriptionFa = "۳ برد پیاپی",
        target = 3
    ),
    ALL_ROUNDER(
        titleFa = "همه‌فن‌حریف",
        descriptionFa = "انجام ۵ بازی مختلف از کاتالوگ",
        target = 5
    ),
    PARTY_HOST(
        titleFa = "میزبان دورهمی",
        descriptionFa = "انجام ۳ دست روی یک گوشی یا شبکه محلی",
        target = 3
    ),
    HARD_AI_SLAYER(
        titleFa = "شکست‌دهنده استاد",
        descriptionFa = "برد در برابر هوش مصنوعی «حرفه‌ای»",
        target = 1
    ),
    CARD_MASTER(
        titleFa = "استاد ورق",
        descriptionFa = "۵ برد در حکم، چهاربرگ، اونو یا هفت خبیث",
        target = 5
    ),
    SOCIAL_DETECTIVE(
        titleFa = "ذهنِ تیزبین",
        descriptionFa = "۳ دست در مافیا، جاسوس یا کدنیمز",
        target = 3
    ),
    VETERAN_PLAYER(
        titleFa = "پایِ ثابت جمع",
        descriptionFa = "انجام ۲۰ دست کامل",
        target = 20
    )
}

/**
 * پیشرفت محاسبه‌شده برای هر دستاورد.
 */
data class AchievementProgress(
    val id: JamBaziAchievementId,
    val current: Int,
    val target: Int,
    val isUnlocked: Boolean
) {
    val progressFraction: Float
        get() = if (target <= 0) 1f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

/**
 * موتور محاسبه قطعی آمار، نوار برد، بازی محبوب، دستاوردها و عنوان رتبه بازیکن.
 */
object PlayerStatsEngine {

    val CARD_GAME_IDS: Set<String> = setOf("hokm", "chahar_barg", "uno", "haft_khabis")
    val SOCIAL_DETECTIVE_GAME_IDS: Set<String> = setOf("mafia", "spy", "codenames")

    fun computeStats(
        records: List<PlayerMatchRecord>,
        lifetimeCounters: PlayerLifetimeCounters = PlayerLifetimeCounters()
    ): PlayerProfileStats = computeStats(PlayerStatsArchive(records, lifetimeCounters))

    fun computeStats(archive: PlayerStatsArchive): PlayerProfileStats {
        val counters = archive.lifetimeCounters
        val perGamePlayed = counters.evictedPerGamePlayed.toMutableMap()
        val perGamePersonalPlayed = counters.evictedPerGamePersonalPlayed.toMutableMap()
        val perGameWins = counters.evictedPerGameWins.toMutableMap()
        val uniqueGames = counters.evictedUniqueGameIds.toMutableSet()

        var totalMatches = counters.evictedMatches
        var personalMatches = counters.evictedPersonalMatches
        var totalWins = counters.evictedWins
        var passAndPlayMatches = counters.evictedPassAndPlayMatches
        var localNetworkMatches = counters.evictedLocalNetworkMatches
        var hardBotWins = counters.evictedHardBotWins
        var cardWins = counters.evictedCardGameWins
        var socialMatches = counters.evictedSocialDetectiveMatches
        var bestStreak = counters.evictedBestWinStreak
        var runningStreak = counters.evictedTrailingWinStreak

        val chronological = archive.records.sortedWith(
            compareBy<PlayerMatchRecord> { it.completedAtEpochMs }.thenBy { it.matchId }
        )

        for (match in chronological) {
            totalMatches += 1
            uniqueGames.add(match.gameId)
            perGamePlayed[match.gameId] = (perGamePlayed[match.gameId] ?: 0) + 1
            if (match.mode == MatchPlayMode.PASS_AND_PLAY) passAndPlayMatches += 1
            if (match.mode == MatchPlayMode.LOCAL_NETWORK) localNetworkMatches += 1
            if (match.gameId in SOCIAL_DETECTIVE_GAME_IDS) socialMatches += 1

            if (match.countsForPersonalStats) {
                personalMatches += 1
                perGamePersonalPlayed[match.gameId] = (perGamePersonalPlayed[match.gameId] ?: 0) + 1
                if (match.isPersonalWin) {
                    totalWins += 1
                    perGameWins[match.gameId] = (perGameWins[match.gameId] ?: 0) + 1
                    if (match.mode == MatchPlayMode.SOLO_AI && match.botDifficulty == BotDifficulty.HARD) {
                        hardBotWins += 1
                    }
                    if (match.gameId in CARD_GAME_IDS) {
                        cardWins += 1
                    }
                    runningStreak += 1
                    if (runningStreak > bestStreak) {
                        bestStreak = runningStreak
                    }
                } else {
                    runningStreak = 0
                }
            }
        }

        val perGameStats = perGamePlayed.entries.associate { (gameId, played) ->
            val wins = perGameWins[gameId] ?: 0
            val personalPlayed = (perGamePersonalPlayed[gameId] ?: 0).coerceIn(0, played)
            val groupPlayed = (played - personalPlayed).coerceAtLeast(0)
            gameId to PerGameStat(
                gameId = gameId,
                played = played,
                wins = wins,
                winRatePercent = percentage(wins, personalPlayed),
                personalPlayed = personalPlayed,
                groupPlayed = groupPlayed
            )
        }

        val favoriteGameId = perGameStats.values
            .sortedWith(
                compareByDescending<PerGameStat> { it.played }
                    .thenByDescending { it.wins }
                    .thenBy { it.gameId }
            )
            .firstOrNull()
            ?.gameId

        val groupMatchesCount = (totalMatches - personalMatches).coerceAtLeast(0)

        return PlayerProfileStats(
            totalMatches = totalMatches,
            totalWins = totalWins,
            winRatePercent = percentage(totalWins, personalMatches),
            currentWinStreak = runningStreak,
            bestWinStreak = bestStreak,
            favoriteGameId = favoriteGameId,
            uniqueGamesPlayedCount = uniqueGames.size,
            passAndPlayMatchesCount = passAndPlayMatches,
            localNetworkMatchesCount = localNetworkMatches,
            hardBotWinsCount = hardBotWins,
            cardGameWinsCount = cardWins,
            socialDetectiveMatchesCount = socialMatches,
            perGameStats = perGameStats,
            personalMatchesCount = personalMatches,
            groupMatchesCount = groupMatchesCount
        )
    }

    fun computeAchievements(
        stats: PlayerProfileStats,
        records: List<PlayerMatchRecord> = emptyList()
    ): List<AchievementProgress> {
        val partyHostCount = stats.passAndPlayMatchesCount + stats.localNetworkMatchesCount
        val resolvedCardWins = maxOf(
            stats.cardGameWinsCount,
            records.count { it.isPersonalWin && it.gameId in CARD_GAME_IDS }
        )
        val resolvedSocialMatches = maxOf(
            stats.socialDetectiveMatchesCount,
            records.count { it.gameId in SOCIAL_DETECTIVE_GAME_IDS }
        )
        val resolvedHardWins = maxOf(
            stats.hardBotWinsCount,
            records.count {
                it.isPersonalWin &&
                    it.mode == MatchPlayMode.SOLO_AI &&
                    it.botDifficulty == BotDifficulty.HARD
            }
        )

        return JamBaziAchievementId.entries.map { id ->
            val rawCurrent = when (id) {
                JamBaziAchievementId.FIRST_VICTORY -> stats.totalWins
                JamBaziAchievementId.WIN_STREAK_3 -> stats.bestWinStreak
                JamBaziAchievementId.ALL_ROUNDER -> stats.uniqueGamesPlayedCount
                JamBaziAchievementId.PARTY_HOST -> partyHostCount
                JamBaziAchievementId.HARD_AI_SLAYER -> resolvedHardWins
                JamBaziAchievementId.CARD_MASTER -> resolvedCardWins
                JamBaziAchievementId.SOCIAL_DETECTIVE -> resolvedSocialMatches
                JamBaziAchievementId.VETERAN_PLAYER -> stats.totalMatches
            }
            AchievementProgress(
                id = id,
                current = rawCurrent.coerceAtLeast(0).coerceAtMost(id.target),
                target = id.target,
                isUnlocked = rawCurrent >= id.target
            )
        }
    }

    fun rankTitleForUnlockedCount(unlockedCount: Int): String = when {
        unlockedCount >= 7 -> "افسانه جمع‌بازی"
        unlockedCount >= 4 -> "ستاره دورهمی"
        unlockedCount >= 2 -> "بازیکن فعال"
        else -> "تازه‌وارد جمع"
    }

    fun gameTitleFa(gameId: String): String = when (gameId) {
        "hokm" -> "حکم"
        "mafia" -> "مافیا"
        "chahar_barg" -> "چهاربرگ"
        "mensch" -> "منچ"
        "uno" -> "اونو"
        "esm_famil" -> "اسم فامیل"
        "spy" -> "جاسوس"
        "haft_khabis" -> "هفت خبیث"
        "codenames" -> "کدنیمز"
        "dots_and_boxes" -> "نقطه و خط"
        "khafashi" -> "خفاشی"
        "yogi" -> "یوگی"
        else -> gameId
    }

    private fun percentage(part: Int, total: Int): Int {
        if (total <= 0) return 0
        return ((part.toFloat() / total.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }
}

/**
 * کدگذار/رمزگشای JSON خالص و بدون وابستگی خارجی برای ذخیره پایدار بایگانی آمار در DataStore.
 * در مواجهه با رشته خراب یا ناسازگار بدون کرش بایگانی خالی برمی‌گرداند.
 */
object PlayerStatsArchiveJsonCodec {

    private const val SCHEMA_VERSION = 1

    fun encode(archive: PlayerStatsArchive): String = buildString(256) {
        val c = archive.lifetimeCounters
        append("{\"v\":").append(SCHEMA_VERSION)
        append(",\"c\":{")
        append("\"m\":").append(c.evictedMatches)
        append(",\"pm\":").append(c.evictedPersonalMatches)
        append(",\"w\":").append(c.evictedWins)
        append(",\"bs\":").append(c.evictedBestWinStreak)
        append(",\"ts\":").append(c.evictedTrailingWinStreak)
        append(",\"pp\":").append(c.evictedPassAndPlayMatches)
        append(",\"ln\":").append(c.evictedLocalNetworkMatches)
        append(",\"hw\":").append(c.evictedHardBotWins)
        append(",\"cw\":").append(c.evictedCardGameWins)
        append(",\"sd\":").append(c.evictedSocialDetectiveMatches)
        append(",\"gp\":").appendIntMap(c.evictedPerGamePlayed)
        append(",\"gpp\":").appendIntMap(c.evictedPerGamePersonalPlayed)
        append(",\"gw\":").appendIntMap(c.evictedPerGameWins)
        append(",\"ug\":").appendStringArray(c.evictedUniqueGameIds.sorted())
        append("},\"r\":[")
        archive.records.forEachIndexed { index, record ->
            if (index > 0) append(',')
            append("{\"id\":\"").appendEscaped(record.matchId).append('"')
            append(",\"g\":\"").appendEscaped(record.gameId).append('"')
            append(",\"md\":\"").appendEscaped(record.mode.wireCode).append('"')
            append(",\"win\":").append(record.didLocalPlayerWin)
            append(",\"at\":\"").appendEscaped(record.attribution.wireCode).append('"')
            append(",\"wn\":\"").appendEscaped(record.winnerDisplayName).append('"')
            append(",\"pc\":").append(record.playerCount)
            if (record.participantNames.isNotEmpty()) {
                append(",\"pn\":").appendStringArray(record.participantNames)
            }
            append(",\"bd\":")
            if (record.botDifficulty != null) {
                append('"').appendEscaped(record.botDifficulty.wireCode).append('"')
            } else {
                append("null")
            }
            append(",\"ts\":").append(record.completedAtEpochMs)
            append('}')
        }
        append("]}")
    }

    fun decode(raw: String?): PlayerStatsArchive {
        if (raw.isNullOrBlank()) return PlayerStatsArchive()
        return runCatching {
            val root = MiniJsonParser(raw).parseValue() as? Map<*, *> ?: return PlayerStatsArchive()
            val countersMap = root["c"] as? Map<*, *>
            val counters = if (countersMap != null) {
                val evictedMatches = countersMap.intOrZero("m")
                val evictedPassAndPlay = countersMap.intOrZero("pp")
                val evictedPerGamePlayed = countersMap.intMap("gp")
                val evictedPersonalMatches = if (countersMap.containsKey("pm")) {
                    countersMap.intOrZero("pm").coerceIn(0, evictedMatches)
                } else {
                    (evictedMatches - evictedPassAndPlay).coerceAtLeast(0)
                }
                val evictedPerGamePersonalPlayed = if (countersMap.containsKey("gpp")) {
                    countersMap.intMap("gpp")
                } else if (evictedPassAndPlay == 0) {
                    evictedPerGamePlayed
                } else {
                    emptyMap()
                }
                PlayerLifetimeCounters(
                    evictedMatches = evictedMatches,
                    evictedPersonalMatches = evictedPersonalMatches,
                    evictedWins = countersMap.intOrZero("w"),
                    evictedBestWinStreak = countersMap.intOrZero("bs"),
                    evictedTrailingWinStreak = countersMap.intOrZero("ts"),
                    evictedPassAndPlayMatches = evictedPassAndPlay,
                    evictedLocalNetworkMatches = countersMap.intOrZero("ln"),
                    evictedHardBotWins = countersMap.intOrZero("hw"),
                    evictedCardGameWins = countersMap.intOrZero("cw"),
                    evictedSocialDetectiveMatches = countersMap.intOrZero("sd"),
                    evictedPerGamePlayed = evictedPerGamePlayed,
                    evictedPerGamePersonalPlayed = evictedPerGamePersonalPlayed,
                    evictedPerGameWins = countersMap.intMap("gw"),
                    evictedUniqueGameIds = countersMap.stringSet("ug")
                )
            } else {
                PlayerLifetimeCounters()
            }
            val rawRecords = root["r"] as? List<*> ?: emptyList<Any?>()
            val seenIds = HashSet<String>()
            val records = buildList {
                for (item in rawRecords) {
                    val obj = item as? Map<*, *> ?: continue
                    val id = (obj["id"] as? String)?.trim().orEmpty()
                    val gameId = (obj["g"] as? String)?.trim().orEmpty()
                    if (id.isEmpty() || gameId.isEmpty() || !seenIds.add(id)) continue
                    val mode = MatchPlayMode.fromWireCode(obj["md"] as? String)
                    val didWin = obj["win"] as? Boolean ?: false
                    val attribution = MatchOutcomeAttribution.fromWireCode(obj["at"] as? String)
                        ?: PlayerMatchRecord.defaultAttributionFor(mode, didWin)
                    val winnerName = (obj["wn"] as? String)?.ifBlank { "—" } ?: "—"
                    val playerCount = obj.intOrZero("pc").coerceAtLeast(1)
                    val participantNames = obj.stringList("pn")
                    val rawDiff = obj["bd"] as? String
                    val difficulty = rawDiff?.takeIf { it.isNotBlank() }?.let { BotDifficulty.fromWireCode(it) }
                    val completedAt = obj.longOrZero("ts")
                    add(
                        PlayerMatchRecord(
                            matchId = id,
                            gameId = gameId,
                            mode = mode,
                            didLocalPlayerWin = attribution == MatchOutcomeAttribution.PERSONAL_WIN,
                            winnerDisplayName = winnerName,
                            playerCount = playerCount,
                            botDifficulty = difficulty,
                            completedAtEpochMs = completedAt,
                            attribution = attribution,
                            participantNames = participantNames
                        )
                    )
                }
            }.sortedWith(
                compareByDescending<PlayerMatchRecord> { it.completedAtEpochMs }
                    .thenByDescending { it.matchId }
            )
            PlayerStatsArchive(
                records = records.take(PlayerStatsArchive.MAX_RETAINED_RECORDS),
                lifetimeCounters = counters
            )
        }.getOrDefault(PlayerStatsArchive())
    }

    private fun StringBuilder.appendEscaped(value: String): StringBuilder {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch < ' ') {
                    append("\\u")
                    append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
        return this
    }

    private fun StringBuilder.appendIntMap(map: Map<String, Int>): StringBuilder {
        append('{')
        map.entries.sortedBy { it.key }.forEachIndexed { idx, (k, v) ->
            if (idx > 0) append(',')
            append('"').appendEscaped(k).append("\":").append(v)
        }
        return append('}')
    }

    private fun StringBuilder.appendStringArray(values: Collection<String>): StringBuilder {
        append('[')
        values.forEachIndexed { idx, v ->
            if (idx > 0) append(',')
            append('"').appendEscaped(v).append('"')
        }
        return append(']')
    }

    private fun Map<*, *>.intOrZero(key: String): Int =
        (this[key] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0

    private fun Map<*, *>.longOrZero(key: String): Long =
        (this[key] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L

    private fun Map<*, *>.intMap(key: String): Map<String, Int> {
        val raw = this[key] as? Map<*, *> ?: return emptyMap()
        val out = LinkedHashMap<String, Int>(raw.size)
        for ((k, v) in raw) {
            val ks = k as? String ?: continue
            val vi = (v as? Number)?.toInt()?.coerceAtLeast(0) ?: continue
            out[ks] = vi
        }
        return out
    }

    private fun Map<*, *>.stringSet(key: String): Set<String> {
        val raw = this[key] as? List<*> ?: return emptySet()
        return raw.mapNotNull { (it as? String)?.takeIf { s -> s.isNotBlank() } }.toSet()
    }

    private fun Map<*, *>.stringList(key: String): List<String> {
        val raw = this[key] as? List<*> ?: return emptyList()
        return raw.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) error("Unexpected EOF")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char at $pos: ${src[pos]}")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos >= src.length) error("Unterminated object")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> error("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                if (pos >= src.length) error("Unterminated array")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> error("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') return sb.toString()
                if (ch == '\\') {
                    if (pos >= src.length) error("Unterminated escape")
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > src.length) error("Invalid unicode escape")
                            val hex = src.substring(pos, pos + 4)
                            pos += 4
                            sb.append(hex.toInt(16).toChar())
                        }
                        else -> error("Invalid escape \\$esc")
                    }
                } else {
                    sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun parseLiteral(expected: String, value: Any?): Any? {
            if (!src.startsWith(expected, startIndex = pos)) error("Expected $expected at $pos")
            pos += expected.length
            return value
        }

        private fun expect(ch: Char) {
            if (pos >= src.length || src[pos] != ch) error("Expected '$ch' at $pos")
            pos++
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
