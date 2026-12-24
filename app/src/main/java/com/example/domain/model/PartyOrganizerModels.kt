package com.example.domain.model

import java.security.SecureRandom
import kotlin.random.Random

/**
 * یک بذر تصادفی واقعی برای قرعه‌کشی تولید می‌کند؛ اگر [initialSeed] در تست‌ها
 * تزریق شده باشد همان مقدار قطعی برگردانده می‌شود.
 */
fun resolvePartyRandomSeed(initialSeed: Long? = null): Long =
    initialSeed ?: SecureRandom().nextLong()

/**
 * یک جمع ذخیره‌شده برای شروع سریع بازی تک‌گوشی و قرعه‌کشی/تیم‌بندی دورهمی.
 * کاملاً Kotlin خالص و بدون هیچ وابستگی به Android یا Room است.
 */
data class SavedPartyRoster(
    val id: String,
    val name: String,
    val playerNames: List<String>,
    val updatedAtEpochMs: Long
)

/**
 * کدک JSON سبک و بدون وابستگی خارجی برای ذخیره‌سازی امن جمع‌های ذخیره‌شده در DataStore.
 * از کاراکترهای UTF-8 فارسی، escape استاندارد و بازیابی بدون کرش در برابر JSON خراب پشتیبانی می‌کند.
 */
object SavedPartyRostersJsonCodec {
    const val MAX_ROSTERS: Int = 12
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 12
    const val MAX_NAME_LENGTH: Int = 28
    const val MAX_PLAYER_NAME_LENGTH: Int = 24

    fun normalize(roster: SavedPartyRoster): SavedPartyRoster? {
        val cleanId = roster.id.trim().take(64)
        if (cleanId.isEmpty()) return null
        val cleanNames = roster.playerNames
            .map { it.trim().take(MAX_PLAYER_NAME_LENGTH) }
            .filter { it.isNotEmpty() }
            .take(MAX_PLAYERS)
        if (cleanNames.size < MIN_PLAYERS) return null
        val cleanRosterName = roster.name.trim().take(MAX_NAME_LENGTH).ifEmpty {
            "دورهمی ${cleanNames.size} نفره"
        }
        return SavedPartyRoster(
            id = cleanId,
            name = cleanRosterName,
            playerNames = cleanNames,
            updatedAtEpochMs = roster.updatedAtEpochMs.coerceAtLeast(0L)
        )
    }

    fun upsert(
        existing: List<SavedPartyRoster>,
        incoming: SavedPartyRoster
    ): List<SavedPartyRoster> {
        val normalized = normalize(incoming) ?: return existing
        return (listOf(normalized) + existing.filterNot { it.id == normalized.id })
            .mapNotNull(::normalize)
            .sortedWith(
                compareByDescending<SavedPartyRoster> { it.updatedAtEpochMs }
                    .thenBy { it.id }
            )
            .take(MAX_ROSTERS)
    }

    fun delete(
        existing: List<SavedPartyRoster>,
        rosterId: String
    ): List<SavedPartyRoster> {
        val cleanId = rosterId.trim()
        if (cleanId.isEmpty()) return existing
        return existing.filterNot { it.id == cleanId }
    }

    fun encode(rosters: List<SavedPartyRoster>): String {
        val normalized = rosters
            .mapNotNull(::normalize)
            .sortedWith(
                compareByDescending<SavedPartyRoster> { it.updatedAtEpochMs }
                    .thenBy { it.id }
            )
            .take(MAX_ROSTERS)

        return buildString {
            append('[')
            normalized.forEachIndexed { index, roster ->
                if (index > 0) append(',')
                append('{')
                append("\"id\":")
                appendQuoted(roster.id)
                append(",\"name\":")
                appendQuoted(roster.name)
                append(",\"updatedAt\":")
                append(roster.updatedAtEpochMs)
                append(",\"players\":[")
                roster.playerNames.forEachIndexed { pIndex, player ->
                    if (pIndex > 0) append(',')
                    appendQuoted(player)
                }
                append("]}")
            }
            append(']')
        }
    }

    fun decode(raw: String?): List<SavedPartyRoster> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val parser = SimpleJsonReader(raw)
            val parsed = parser.readRosterArray()
            parser.skipWhitespace()
            if (!parser.isAtEnd()) return emptyList()
            parsed
                .mapNotNull(::normalize)
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<SavedPartyRoster> { it.updatedAtEpochMs }
                        .thenBy { it.id }
                )
                .take(MAX_ROSTERS)
        }.getOrElse { emptyList() }
    }

    private fun StringBuilder.appendQuoted(value: String) {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        append("\\u")
                        append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        append(ch)
                    }
                }
            }
        }
        append('"')
    }

    private class SimpleJsonReader(private val input: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }

        fun readRosterArray(): List<SavedPartyRoster> {
            skipWhitespace()
            expect('[')
            val results = mutableListOf<SavedPartyRoster>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return results
            }
            while (true) {
                skipWhitespace()
                results += readRosterObject()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return results
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun readRosterObject(): SavedPartyRoster {
            skipWhitespace()
            expect('{')
            var id = ""
            var name = ""
            var updatedAt = 0L
            var players = emptyList<String>()

            skipWhitespace()
            if (peek() == '}') {
                pos++
                return SavedPartyRoster(id = id, name = name, playerNames = players, updatedAtEpochMs = updatedAt)
            }

            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                expect(':')
                skipWhitespace()
                when (key) {
                    "id" -> id = readString()
                    "name" -> name = readString()
                    "updatedAt" -> updatedAt = readLong()
                    "players" -> players = readStringArray()
                    else -> skipValue()
                }
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return SavedPartyRoster(
                            id = id,
                            name = name,
                            playerNames = players,
                            updatedAtEpochMs = updatedAt
                        )
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun readStringArray(): List<String> {
            skipWhitespace()
            expect('[')
            val items = mutableListOf<String>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return items
            }
            while (true) {
                skipWhitespace()
                items += readString()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return items
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun readString(): String {
            skipWhitespace()
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
                        val esc = input[pos++]
                        when (esc) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) throw IllegalArgumentException("Invalid unicode escape")
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Unknown escape: \\$esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun readLong(): Long {
            skipWhitespace()
            val start = pos
            if (pos < input.length && input[pos] == '-') pos++
            while (pos < input.length && input[pos].isDigit()) pos++
            if (pos == start || (pos == start + 1 && input[start] == '-')) {
                throw IllegalArgumentException("Invalid integer at $start")
            }
            return input.substring(start, pos).toLong()
        }

        private fun skipValue() {
            skipWhitespace()
            when (peek()) {
                '"' -> readString()
                '[' -> {
                    pos++
                    skipWhitespace()
                    if (peek() == ']') {
                        pos++
                        return
                    }
                    while (true) {
                        skipValue()
                        skipWhitespace()
                        when (peek()) {
                            ',' -> pos++
                            ']' -> {
                                pos++
                                return
                            }
                            else -> throw IllegalArgumentException("Invalid array at $pos")
                        }
                    }
                }
                '{' -> {
                    pos++
                    skipWhitespace()
                    if (peek() == '}') {
                        pos++
                        return
                    }
                    while (true) {
                        readString()
                        skipWhitespace()
                        expect(':')
                        skipValue()
                        skipWhitespace()
                        when (peek()) {
                            ',' -> pos++
                            '}' -> {
                                pos++
                                return
                            }
                            else -> throw IllegalArgumentException("Invalid object at $pos")
                        }
                    }
                }
                't' -> expectLiteral("true")
                'f' -> expectLiteral("false")
                'n' -> expectLiteral("null")
                else -> {
                    val start = pos
                    while (pos < input.length && input[pos] !in charArrayOf(',', '}', ']', ' ', '\n', '\r', '\t')) {
                        pos++
                    }
                    if (pos == start) throw IllegalArgumentException("Unexpected token at $pos")
                }
            }
        }

        private fun expectLiteral(literal: String) {
            if (!input.startsWith(literal, pos)) {
                throw IllegalArgumentException("Expected '$literal' at $pos")
            }
            pos += literal.length
        }

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at $pos")
            }
            pos++
        }

        private fun peek(): Char = if (pos < input.length) input[pos] else '\u0000'
    }
}

/**
 * فیلتر حالت اجرا برای ابزار «چه بازی‌ای بکنیم؟».
 */
enum class PartyFilterMode(
    val wireCode: String,
    val titleFa: String
) {
    ALL("ALL", "همه"),
    PASS_AND_PLAY("PASS_AND_PLAY", "تک‌گوشی"),
    SOLO_AI("SOLO_AI", "با هوش مصنوعی"),
    LOCAL_NETWORK("LOCAL_NETWORK", "شبکه محلی")
}

/**
 * توصیف سبک هر بازی در موتور انتخاب تصادفی دورهمی.
 */
data class PartyGameCandidate(
    val gameId: String,
    val titleFa: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val supportsPassAndPlay: Boolean,
    val supportsSoloAi: Boolean,
    val supportsLocalNetwork: Boolean = true,
    val allowedPassAndPlayCounts: Set<Int>? = null,
    val allowedSoloAiCounts: Set<Int>? = null,
    val allowedLocalNetworkCounts: Set<Int>? = null
) {
    fun allowedCountsFor(mode: PartyFilterMode): Set<Int> {
        val baseRange = if (minPlayers <= maxPlayers) (minPlayers..maxPlayers).toSet() else emptySet()
        return when (mode) {
            PartyFilterMode.PASS_AND_PLAY ->
                if (!supportsPassAndPlay) emptySet()
                else allowedPassAndPlayCounts ?: baseRange
            PartyFilterMode.SOLO_AI ->
                if (!supportsSoloAi) emptySet()
                else allowedSoloAiCounts ?: baseRange
            PartyFilterMode.LOCAL_NETWORK ->
                if (!supportsLocalNetwork) emptySet()
                else allowedLocalNetworkCounts ?: baseRange
            PartyFilterMode.ALL ->
                allowedCountsFor(PartyFilterMode.PASS_AND_PLAY) +
                    allowedCountsFor(PartyFilterMode.SOLO_AI) +
                    allowedCountsFor(PartyFilterMode.LOCAL_NETWORK)
        }
    }

    fun supportsPlayerCount(playerCount: Int, mode: PartyFilterMode): Boolean =
        playerCount in allowedCountsFor(mode)
}

/**
 * موتور انتخاب تصادفی و فیلتر بازی مناسب بر اساس تعداد بازیکنان و حالت اجرا.
 */
object PartyGamePickerEngine {
    fun eligibleGames(
        candidates: List<PartyGameCandidate>,
        playerCount: Int,
        mode: PartyFilterMode
    ): List<PartyGameCandidate> {
        val count = playerCount.coerceIn(1, 20)
        return candidates.filter { candidate ->
            candidate.supportsPlayerCount(count, mode)
        }
    }

    /**
     * یک بازی را به‌صورت قطعی بر اساس [seed] انتخاب می‌کند و تا وقتی گزینه دیگری وجود دارد،
     * [excludeGameId] را بلافاصله تکرار نمی‌کند.
     */
    fun pickRandomGame(
        eligible: List<PartyGameCandidate>,
        seed: Long,
        excludeGameId: String? = null
    ): PartyGameCandidate? {
        if (eligible.isEmpty()) return null
        if (eligible.size == 1) return eligible.first()
        val pool = if (excludeGameId != null) {
            eligible.filterNot { it.gameId == excludeGameId }.ifEmpty { eligible }
        } else {
            eligible
        }
        val index = Random(seed).nextInt(pool.size)
        return pool[index]
    }
}

/**
 * موتور قرعه‌کشی قطعی برای بُر زدن ترتیب بازیکنان، انتخاب شروع‌کننده و تقسیم متوازن به تیم‌ها.
 */
object PartyShuffleEngine {
    fun sanitizeNames(names: List<String>): List<String> =
        names.map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(SavedPartyRostersJsonCodec.MAX_PLAYERS)

    fun shuffleOrder(names: List<String>, seed: Long): List<String> {
        val mutable = sanitizeNames(names).toMutableList()
        if (mutable.size <= 1) return mutable
        val rng = Random(seed)
        for (i in mutable.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = mutable[i]
            mutable[i] = mutable[j]
            mutable[j] = tmp
        }
        return mutable
    }

    fun pickStarter(names: List<String>, seed: Long): String? =
        shuffleOrder(names, seed).firstOrNull()

    /**
     * بازیکنان را با اختلاف سایز حداکثر ۱ نفر بین [teamCount] تیم (محدودشده به ۲..۴ و تعداد بازیکنان)
     * تقسیم می‌کند.
     */
    fun splitIntoBalancedTeams(
        names: List<String>,
        teamCount: Int,
        seed: Long
    ): List<List<String>> {
        val shuffled = shuffleOrder(names, seed)
        if (shuffled.isEmpty()) return emptyList()
        val safeTeamCount = teamCount.coerceIn(2, 4).coerceAtMost(shuffled.size).coerceAtLeast(1)
        val buckets = List(safeTeamCount) { mutableListOf<String>() }
        shuffled.forEachIndexed { index, playerName ->
            buckets[index % safeTeamCount].add(playerName)
        }
        return buckets
    }
}
