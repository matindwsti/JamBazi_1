package com.example.game.sheryadetnare.audio

import kotlin.math.max

/**
 * پارسر خالص کاتلین برای فایل‌های متن همگام `.lrc`.
 * Extracts exact vocal onset (`firstLyricTimeMs` / `firstLyricText`) and automatically
 * identifies the most-repeated stanza / hook as the famous chorus (`chorusStartTimeMs` / `chorusLyricText`).
 */
object LrcLyricsParser {

    private val TIMESTAMP_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val OFFSET_REGEX = Regex("""\[offset:\s*(-?\d+)\s*]""", RegexOption.IGNORE_CASE)
    private val METADATA_TAG_REGEX = Regex("""^\[[a-zA-Z]{2,12}:.*]$""")
    private val NORMALIZE_PUNCT_REGEX = Regex("""[\p{P}\p{S}\s]+""")

    private val INSTRUMENTAL_MARKERS = setOf(
        "instrumental", "music", "intro", "outro", "solo", "interlude",
        "موسیقی", "بی‌کلام", "بی کلام", "مقدمه", "پایان"
    )

    fun parse(rawLrc: String): ParsedLrcLyrics? {
        if (rawLrc.isBlank()) return null

        val offsetMs = OFFSET_REGEX.find(rawLrc)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
        val parsedLines = mutableListOf<LrcLyricLine>()

        rawLrc.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim().removePrefix("\uFEFF")
            if (trimmed.isEmpty()) return@forEach

            val matches = TIMESTAMP_REGEX.findAll(trimmed).toList()
            if (matches.isEmpty()) {
                // Skip metadata lines like [ar:Artist], [ti:Title]
                if (METADATA_TAG_REGEX.matches(trimmed)) return@forEach
                return@forEach
            }

            val lyricText = trimmed.replace(TIMESTAMP_REGEX, "").trim()
            if (!isMeaningfulLyricLine(lyricText)) return@forEach

            matches.forEach { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: return@forEach
                val seconds = match.groupValues[2].toLongOrNull() ?: return@forEach
                val fracRaw = match.groupValues.getOrNull(3).orEmpty()
                val millis = when (fracRaw.length) {
                    0 -> 0L
                    1 -> fracRaw.toLong() * 100L
                    2 -> fracRaw.toLong() * 10L
                    else -> fracRaw.take(3).toLong()
                }
                val rawTimeMs = minutes * 60_000L + seconds * 1_000L + millis
                val adjustedMs = max(0L, rawTimeMs + offsetMs)
                parsedLines += LrcLyricLine(timeMs = adjustedMs, text = lyricText)
            }
        }

        if (parsedLines.isEmpty()) return null

        val sortedLines = parsedLines.sortedBy { it.timeMs }
        val firstLine = sortedLines.first()
        val chorusCandidate = detectMostRepeatedChorus(sortedLines)

        return ParsedLrcLyrics(
            lines = sortedLines,
            firstLyricTimeMs = firstLine.timeMs,
            firstLyricText = firstLine.text,
            chorusStartTimeMs = chorusCandidate?.first,
            chorusLyricText = chorusCandidate?.second
        )
    }

    /**
     * نام فایل `.lrc` هم‌نام با فایل صوتی را برمی‌گرداند.
     */
    fun baseNameWithoutExtension(fileName: String): String {
        val clean = fileName.trim()
        val lastDot = clean.lastIndexOf('.')
        return if (lastDot > 0) clean.substring(0, lastDot).trim() else clean
    }

    fun matchLrcFilename(audioFileName: String): String =
        "${baseNameWithoutExtension(audioFileName)}.lrc"

    private fun isMeaningfulLyricLine(text: String): Boolean {
        if (text.isBlank()) return false
        val stripped = text.replace(NORMALIZE_PUNCT_REGEX, "").trim()
        if (stripped.length < 2) return false
        val lower = stripped.lowercase()
        return lower !in INSTRUMENTAL_MARKERS
    }

    private fun normalizeForComparison(text: String): String =
        text.lowercase()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace(NORMALIZE_PUNCT_REGEX, " ")
            .trim()

    /**
     * ابتدا تکرار جفت‌خط‌ها (بند ترجیع / stanza) را بررسی می‌کند تا شروع دقیق ترجیع‌بند
     * شناسایی شود؛ در غیر این صورت پرتکرارترین مصرع/خط را برمی‌گرداند.
     */
    private fun detectMostRepeatedChorus(lines: List<LrcLyricLine>): Pair<Long, String>? {
        if (lines.size < 2) return null

        val normalized = lines.map { normalizeForComparison(it.text) }

        // 1) Prefer repeated 2-line stanza (strongest chorus signature)
        if (lines.size >= 4) {
            val stanzaIndices = mutableMapOf<String, MutableList<Int>>()
            for (i in 0 until lines.size - 1) {
                val key = "${normalized[i]}|${normalized[i + 1]}"
                if (key.length < 8) continue
                stanzaIndices.getOrPut(key) { mutableListOf() }.add(i)
            }
            val bestStanza = stanzaIndices.entries
                .filter { it.value.size >= 2 }
                .maxWithOrNull(
                    compareBy<Map.Entry<String, MutableList<Int>>>(
                        { it.value.size },
                        { it.key.length }
                    )
                )
            if (bestStanza != null) {
                val firstIdx = bestStanza.value.first()
                val chorusTimeMs = lines[firstIdx].timeMs
                val chorusText = "${lines[firstIdx].text}\n${lines[firstIdx + 1].text}"
                return chorusTimeMs to chorusText
            }
        }

        // 2) Fallback: most repeated single lyric line
        val singleIndices = mutableMapOf<String, MutableList<Int>>()
        normalized.forEachIndexed { idx, key ->
            if (key.length >= 4) {
                singleIndices.getOrPut(key) { mutableListOf() }.add(idx)
            }
        }
        val bestSingle = singleIndices.entries
            .filter { it.value.size >= 2 }
            .maxWithOrNull(
                compareBy<Map.Entry<String, MutableList<Int>>>(
                    { it.value.size },
                    { -it.value.first() }
                )
            )
        if (bestSingle != null) {
            val idx = bestSingle.value.first()
            return lines[idx].timeMs to lines[idx].text
        }

        return null
    }
}
