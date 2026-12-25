package com.example.game.mafia.narrator

/**
 * ثابت‌های حالت «راوی اختیاری مافیا» (God-Mode).
 */
object MafiaNarratorConstants {
    const val MIN_PLAYERS: Int = 5
    const val MAX_PLAYERS: Int = 12
    const val MIN_GODFATHER_PLAYERS: Int = 6
    const val MIN_SNIPER_PLAYERS: Int = 7
    const val RECOMMENDED_SNIPER_PLAYERS: Int = 8

    const val DEFAULT_DAY_DISCUSSION_SEC: Int = 180
    const val MIN_DAY_DISCUSSION_SEC: Int = 60
    const val MAX_DAY_DISCUSSION_SEC: Int = 600

    const val DEFAULT_DEFENSE_SEC: Int = 45
    const val MIN_DEFENSE_SEC: Int = 15
    const val MAX_DEFENSE_SEC: Int = 120

    const val DEFAULT_DOCTOR_SELF_SAVES: Int = 1
    const val MIN_DOCTOR_SELF_SAVES: Int = 0
    const val MAX_DOCTOR_SELF_SAVES: Int = 2

    const val DEFAULT_SNIPER_SHOTS: Int = 1
    const val MIN_SNIPER_SHOTS: Int = 1
    const val MAX_SNIPER_SHOTS: Int = 2

    const val NO_KILL_MORNING_SUMMARY_FA: String = "دیشب کشته‌ای نداشتیم."
    const val NO_DAY_ELIMINATION_FA: String = "بدون خروج امروز"
    const val DETECTIVE_POSITIVE_BADGE_FA: String = "استعلام مثبت (مافیا)"
    const val DETECTIVE_NEGATIVE_BADGE_FA: String = "استعلام منفی (شهروند / پدرخوانده)"
}

/**
 * جناح‌های اصلی بازی مافیا در حالت راوی.
 */
enum class NarratorFaction(val titleFa: String) {
    CITIZEN("شهروندان"),
    MAFIA("مافیا")
}

/**
 * نقش‌های حالت «راوی اختیاری مافیا» (هم‌راستا با نام‌گذاری فارسی `MafiaRole`).
 */
enum class NarratorRole(
    val titleFa: String,
    val faction: NarratorFaction,
    val shortDescriptionFa: String
) {
    GODFATHER(
        titleFa = "پدرخوانده",
        faction = NarratorFaction.MAFIA,
        shortDescriptionFa = "رئیس تیم مافیا؛ در استعلام کارآگاه «منفی / شهروند» نشان داده می‌شود."
    ),
    MAFIA(
        titleFa = "مافیا",
        faction = NarratorFaction.MAFIA,
        shortDescriptionFa = "عضو تیم مافیا؛ در استعلام کارآگاه «مثبت / مافیا» نشان داده می‌شود."
    ),
    DOCTOR(
        titleFa = "دکتر",
        faction = NarratorFaction.CITIZEN,
        shortDescriptionFa = "هر شب یک بازیکن زنده را نجات می‌دهد؛ خودنجاتی دارای سقف مشخص است."
    ),
    DETECTIVE(
        titleFa = "کارآگاه",
        faction = NarratorFaction.CITIZEN,
        shortDescriptionFa = "هر شب استعلام یک بازیکن زنده را می‌گیرد؛ پدرخوانده منفی برمی‌گردد."
    ),
    SNIPER(
        titleFa = "تک‌تیرانداز",
        faction = NarratorFaction.CITIZEN,
        shortDescriptionFa = "تعداد تیر محدود دارد؛ شلیک به مافیا او را حذف می‌کند و شلیک به شهروند باعث حذف خودش می‌شود."
    ),
    CITIZEN(
        titleFa = "شهروند ساده",
        faction = NarratorFaction.CITIZEN,
        shortDescriptionFa = "در گفتگو و رأی‌گیری روز برای شناسایی و حذف مافیا تلاش می‌کند."
    );

    val isMafiaFaction: Boolean
        get() = faction == NarratorFaction.MAFIA

    /**
     * نتیجه استعلام کارآگاه: صرفاً [MAFIA] نتیجه مثبت (`true`) می‌دهد؛
     * [GODFATHER] و تمامی شهروندان نتیجه منفی (`false`) برمی‌گردانند.
     */
    val appearsPositiveToDetective: Boolean
        get() = this == MAFIA
}

/**
 * دلیل حذف یک بازیکن در جریان مسابقه.
 */
enum class NarratorEliminationReason(val titleFa: String) {
    MAFIA_SHOT("شلیک مافیا"),
    SNIPER_SHOT("شلیک تک‌تیرانداز"),
    SNIPER_MISFIRE("خطای شلیک تک‌تیرانداز"),
    DAY_VOTE("رأی خروج روز")
}

/**
 * تنظیمات قابل پیکربندی حالت «راوی اختیاری مافیا».
 */
data class MafiaNarratorConfig(
    val includeGodfather: Boolean = true,
    val includeSniper: Boolean = false,
    val maxDoctorSelfSaves: Int = MafiaNarratorConstants.DEFAULT_DOCTOR_SELF_SAVES,
    val maxSniperShots: Int = MafiaNarratorConstants.DEFAULT_SNIPER_SHOTS,
    val revealEliminatedRoleOnExit: Boolean = false,
    val dayDiscussionSec: Int = MafiaNarratorConstants.DEFAULT_DAY_DISCUSSION_SEC,
    val defenseSec: Int = MafiaNarratorConstants.DEFAULT_DEFENSE_SEC
) {
    init {
        require(maxDoctorSelfSaves in MafiaNarratorConstants.MIN_DOCTOR_SELF_SAVES..MafiaNarratorConstants.MAX_DOCTOR_SELF_SAVES) {
            "maxDoctorSelfSaves must be in ${MafiaNarratorConstants.MIN_DOCTOR_SELF_SAVES}..${MafiaNarratorConstants.MAX_DOCTOR_SELF_SAVES}"
        }
        require(maxSniperShots in MafiaNarratorConstants.MIN_SNIPER_SHOTS..MafiaNarratorConstants.MAX_SNIPER_SHOTS) {
            "maxSniperShots must be in ${MafiaNarratorConstants.MIN_SNIPER_SHOTS}..${MafiaNarratorConstants.MAX_SNIPER_SHOTS}"
        }
        require(dayDiscussionSec in MafiaNarratorConstants.MIN_DAY_DISCUSSION_SEC..MafiaNarratorConstants.MAX_DAY_DISCUSSION_SEC) {
            "dayDiscussionSec must be in ${MafiaNarratorConstants.MIN_DAY_DISCUSSION_SEC}..${MafiaNarratorConstants.MAX_DAY_DISCUSSION_SEC}"
        }
        require(defenseSec in MafiaNarratorConstants.MIN_DEFENSE_SEC..MafiaNarratorConstants.MAX_DEFENSE_SEC) {
            "defenseSec must be in ${MafiaNarratorConstants.MIN_DEFENSE_SEC}..${MafiaNarratorConstants.MAX_DEFENSE_SEC}"
        }
    }

    companion object {
        /**
         * پیکربندی پیشنهادی متناسب با تعداد بازیکنان (فعال‌سازی خودکار تک‌تیرانداز از ۸ نفر).
         */
        fun recommendedFor(playerCount: Int): MafiaNarratorConfig = MafiaNarratorConfig(
            includeGodfather = playerCount >= MafiaNarratorConstants.MIN_GODFATHER_PLAYERS,
            includeSniper = playerCount >= MafiaNarratorConstants.RECOMMENDED_SNIPER_PLAYERS
        )
    }
}

/**
 * مراحل چرخه حیات بازی مافیا در حالت راوی.
 */
enum class NarratorPhase(val titleFa: String) {
    ROLE_DISTRIBUTION("پخش مخفی نقش‌ها"),
    NIGHT_MAFIA("شب — بیدارشدن مافیا"),
    NIGHT_DOCTOR("شب — نوبت دکتر"),
    NIGHT_DETECTIVE("شب — نوبت کارآگاه"),
    NIGHT_SNIPER("شب — نوبت تک‌تیرانداز"),
    MORNING_REPORT("گزارش صبح"),
    DAY_DISCUSSION("گفتگوی روز"),
    DAY_VOTING("رأی‌گیری روز"),
    MATCH_FINISHED("پایان مسابقه")
}

/**
 * اطلاعات یک صندلی/بازیکن در حالت راوی.
 */
data class NarratorPlayerSeat(
    val playerId: String,
    val displayName: String,
    val seatIndex: Int,
    val role: NarratorRole,
    val faction: NarratorFaction = role.faction,
    val isAlive: Boolean = true,
    val eliminatedOnRound: Int? = null,
    val eliminationReason: NarratorEliminationReason? = null
)

/**
 * پیش‌نویس اقدامات ثبت‌شده در شب جاری توسط راوی.
 */
data class NarratorNightDraft(
    val mafiaTargetId: String? = null,
    val doctorSaveTargetId: String? = null,
    val detectiveQueryTargetId: String? = null,
    val detectiveQueryPositive: Boolean? = null,
    val sniperTargetId: String? = null,
    val sniperSkipped: Boolean = false
) {
    val detectiveBadgeFa: String?
        get() = detectiveQueryPositive?.let { positive ->
            if (positive) {
                MafiaNarratorConstants.DETECTIVE_POSITIVE_BADGE_FA
            } else {
                MafiaNarratorConstants.DETECTIVE_NEGATIVE_BADGE_FA
            }
        }
}

/**
 * گزارش صبح با تفکیک دقیق بخش عمومی (قابل خواندن برای جمع) از یادداشت‌های محرمانه راوی.
 */
data class NarratorMorningReport(
    val roundNumber: Int,
    val eliminatedPlayerIds: List<String>,
    val publicMorningSummaryFa: String,
    val narratorPrivateNotesFa: List<String>
)

/**
 * بایگانی تغییرناپذیر هر دور برای نمایش تاریخچه کامل در پایان بازی.
 */
data class NarratorRoundLog(
    val roundNumber: Int,
    val publicMorningSummaryFa: String,
    val narratorPrivateNotesFa: List<String>,
    val nightEliminatedPlayerIds: List<String>,
    val dayVoteCounts: Map<String, Int>,
    val dayEliminatedPlayerId: String?,
    val dayEliminationSummaryFa: String
)

/**
 * توزیع متوازن تعداد نقش‌ها برای یک مسابقه مافیا.
 */
data class NarratorRoleCounts(
    val godfather: Int,
    val mafia: Int,
    val doctor: Int,
    val detective: Int,
    val sniper: Int,
    val citizen: Int
) {
    val mafiaTotal: Int get() = godfather + mafia
    val citizenTotal: Int get() = doctor + detective + sniper + citizen
    val total: Int get() = mafiaTotal + citizenTotal

    fun toRoleList(): List<NarratorRole> = buildList(total) {
        repeat(godfather) { add(NarratorRole.GODFATHER) }
        repeat(mafia) { add(NarratorRole.MAFIA) }
        repeat(doctor) { add(NarratorRole.DOCTOR) }
        repeat(detective) { add(NarratorRole.DETECTIVE) }
        repeat(sniper) { add(NarratorRole.SNIPER) }
        repeat(citizen) { add(NarratorRole.CITIZEN) }
    }
}

/**
 * وضعیت کامل و تغییرناپذیر یک مسابقه «راوی اختیاری مافیا».
 */
data class MafiaNarratorState(
    val players: List<NarratorPlayerSeat>,
    val narratorName: String = "راوی",
    val config: MafiaNarratorConfig = MafiaNarratorConfig(),
    val roundNumber: Int = 1,
    val phase: NarratorPhase = NarratorPhase.ROLE_DISTRIBUTION,
    val distributionCursorIndex: Int = 0,
    val doctorSelfSavesUsed: Int = 0,
    val sniperShotsRemaining: Int = 0,
    val nightDraft: NarratorNightDraft = NarratorNightDraft(),
    val lastMorningReport: NarratorMorningReport? = null,
    val dayVoteCounts: Map<String, Int> = emptyMap(),
    val roundLogs: List<NarratorRoundLog> = emptyList(),
    val winnerFaction: NarratorFaction? = null,
    val winReasonFa: String? = null,
    val rngSeed: Long = 0L
) {
    val currentDistributionPlayer: NarratorPlayerSeat?
        get() = if (phase == NarratorPhase.ROLE_DISTRIBUTION) {
            players.getOrNull(distributionCursorIndex)
        } else {
            null
        }

    val alivePlayers: List<NarratorPlayerSeat>
        get() = players.filter { it.isAlive }

    val aliveMafiaCount: Int
        get() = players.count { it.isAlive && it.faction == NarratorFaction.MAFIA }

    val aliveCitizenCount: Int
        get() = players.count { it.isAlive && it.faction == NarratorFaction.CITIZEN }

    fun playerById(playerId: String): NarratorPlayerSeat? =
        players.firstOrNull { it.playerId == playerId }

    fun alivePlayerWithRole(role: NarratorRole): NarratorPlayerSeat? =
        players.firstOrNull { it.isAlive && it.role == role }

    val canDoctorSelfSaveNow: Boolean
        get() = doctorSelfSavesUsed < config.maxDoctorSelfSaves
}
