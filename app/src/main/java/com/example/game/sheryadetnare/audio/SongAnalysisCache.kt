package com.example.game.sheryadetnare.audio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * یک ورودی ذخیره‌شده در کش ماندگار تحلیل ساختار صوتی.
 */
data class CachedSongAnalysisEntry(
    val key: String,
    val introEndMs: Long,
    val chorusStartMs: Long,
    val preChorusClipStartMs: Long,
    val waveformPeaks: List<Float>,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val usedLrcTiming: Boolean = false,
    val confidence: Float = 0.7f
) {
    fun toAnalysis(): SongStructureAnalysis = SongStructureAnalysis(
        introEndMs = introEndMs,
        chorusStartMs = chorusStartMs,
        preChorusClipStartMs = preChorusClipStartMs,
        durationMs = durationMs.coerceAtLeast(1_000L),
        waveformPeaks = if (waveformPeaks.size == SongStructureAnalysis.WAVEFORM_BAR_COUNT) {
            waveformPeaks
        } else {
            SongStructureAnalysis.fallback(durationMs.coerceAtLeast(15_000L)).waveformPeaks
        },
        usedLrcTiming = usedLrcTiming,
        confidence = confidence
    )
}

/**
 * کش ماندگار سبک JSON برای نگهداری نتایج تحلیل ساختار صوتی و فراداده‌های ID3
 * در `context.filesDir/song_analysis_cache.json` با کلید `uri + sizeBytes + lastModified`.
 */
class SongAnalysisCache(
    private val cacheFile: File,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES
) {
    private val lock = Any()
    private val entries = LinkedHashMap<String, CachedSongAnalysisEntry>(64, 0.75f, true)
    private var loaded = false
    private var dirty = false

    fun load() {
        synchronized(lock) {
            if (loaded) return
            loaded = true
            entries.clear()
            if (!cacheFile.isFile) return
            try {
                val raw = cacheFile.readText(Charsets.UTF_8)
                if (raw.isBlank()) return
                val root = JSONObject(raw)
                val items = root.optJSONArray(KEY_ENTRIES) ?: return
                for (i in 0 until items.length()) {
                    val obj = items.optJSONObject(i) ?: continue
                    val entry = parseEntry(obj) ?: continue
                    entries[entry.key] = entry
                }
                trimLocked()
            } catch (_: Throwable) {
                // Corrupt cache file never breaks playback or scanning
                entries.clear()
            }
        }
    }

    fun get(key: String): CachedSongAnalysisEntry? {
        synchronized(lock) {
            ensureLoadedLocked()
            return entries[key]
        }
    }

    fun getForTrack(track: SongTrackItem): CachedSongAnalysisEntry? {
        return get(buildKey(track.audioUriOrUrl, track.sizeBytes, track.lastModifiedMs))
    }

    fun put(entry: CachedSongAnalysisEntry) {
        synchronized(lock) {
            ensureLoadedLocked()
            entries[entry.key] = entry
            trimLocked()
            dirty = true
        }
    }

    fun putForTrack(track: SongTrackItem, analysis: SongStructureAnalysis) {
        val key = buildKey(track.audioUriOrUrl, track.sizeBytes, track.lastModifiedMs)
        put(
            CachedSongAnalysisEntry(
                key = key,
                introEndMs = analysis.introEndMs,
                chorusStartMs = analysis.chorusStartMs,
                preChorusClipStartMs = analysis.preChorusClipStartMs,
                waveformPeaks = analysis.waveformPeaks,
                title = track.title,
                artist = track.artist,
                durationMs = analysis.durationMs.coerceAtLeast(track.durationMs),
                usedLrcTiming = analysis.usedLrcTiming,
                confidence = analysis.confidence
            )
        )
    }

    /**
     * اعمال فوری (۰ میلی‌ثانیه‌ای) نتایج تحلیل‌شده قبلی روی لیست آهنگ‌های اسکن‌شده.
     */
    fun applyCachedToTracks(tracks: List<SongTrackItem>): List<SongTrackItem> {
        synchronized(lock) {
            ensureLoadedLocked()
            if (entries.isEmpty()) return tracks
            return tracks.map { track ->
                val hit = entries[buildKey(track.audioUriOrUrl, track.sizeBytes, track.lastModifiedMs)]
                if (hit != null) {
                    track.copy(
                        title = hit.title.ifBlank { track.title },
                        artist = hit.artist.ifBlank { track.artist },
                        durationMs = hit.durationMs.coerceAtLeast(track.durationMs),
                        analysis = hit.toAnalysis()
                    )
                } else {
                    track
                }
            }
        }
    }

    fun flush(): Boolean {
        val serialized: String
        synchronized(lock) {
            ensureLoadedLocked()
            if (!dirty) return true
            serialized = serializeLocked()
            dirty = false
        }
        return writeAtomically(serialized)
    }

    fun clear() {
        synchronized(lock) {
            entries.clear()
            loaded = true
            dirty = false
        }
        try {
            if (cacheFile.exists()) cacheFile.delete()
        } catch (_: Throwable) {
        }
    }

    fun size(): Int {
        synchronized(lock) {
            ensureLoadedLocked()
            return entries.size
        }
    }

    private fun ensureLoadedLocked() {
        if (!loaded) {
            load()
        }
    }

    private fun trimLocked() {
        while (entries.size > maxEntries) {
            val oldestKey = entries.entries.firstOrNull()?.key ?: break
            entries.remove(oldestKey)
        }
    }

    private fun serializeLocked(): String {
        val arr = JSONArray()
        entries.values.forEach { entry ->
            val peaksArr = JSONArray()
            entry.waveformPeaks.forEach { peak ->
                // Round to 3 decimal places to keep JSON tiny and fast
                peaksArr.put((peak * 1_000f).toInt() / 1_000.0)
            }
            val obj = JSONObject().apply {
                put("key", entry.key)
                put("introEndMs", entry.introEndMs)
                put("chorusStartMs", entry.chorusStartMs)
                put("preChorusClipStartMs", entry.preChorusClipStartMs)
                put("waveformPeaks", peaksArr)
                put("title", entry.title)
                put("artist", entry.artist)
                put("durationMs", entry.durationMs)
                put("usedLrcTiming", entry.usedLrcTiming)
                put("confidence", entry.confidence.toDouble())
            }
            arr.put(obj)
        }
        return JSONObject().apply {
            put(KEY_VERSION, CACHE_SCHEMA_VERSION)
            put(KEY_ENTRIES, arr)
        }.toString()
    }

    private fun parseEntry(obj: JSONObject): CachedSongAnalysisEntry? {
        val key = obj.optString("key").trim()
        if (key.isEmpty()) return null
        val durationMs = obj.optLong("durationMs", 0L).coerceAtLeast(1_000L)
        val peaksJson = obj.optJSONArray("waveformPeaks")
        val peaks = if (peaksJson != null) {
            List(peaksJson.length()) { idx ->
                peaksJson.optDouble(idx, 0.25).toFloat().coerceIn(0.05f, 1f)
            }
        } else {
            emptyList()
        }
        return CachedSongAnalysisEntry(
            key = key,
            introEndMs = obj.optLong("introEndMs", 10_000L).coerceAtLeast(0L),
            chorusStartMs = obj.optLong("chorusStartMs", 30_000L).coerceAtLeast(0L),
            preChorusClipStartMs = obj.optLong("preChorusClipStartMs", 20_000L).coerceAtLeast(0L),
            waveformPeaks = peaks,
            title = obj.optString("title", ""),
            artist = obj.optString("artist", ""),
            durationMs = durationMs,
            usedLrcTiming = obj.optBoolean("usedLrcTiming", false),
            confidence = obj.optDouble("confidence", 0.7).toFloat()
        )
    }

    private fun writeAtomically(payload: String): Boolean {
        return try {
            cacheFile.parentFile?.mkdirs()
            val tmpFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            FileOutputStream(tmpFile).use { fos ->
                fos.write(payload.toByteArray(Charsets.UTF_8))
                fos.flush()
            }
            if (cacheFile.exists() && !cacheFile.delete()) {
                // On Windows/older FS, overwrite directly if delete fails
                cacheFile.writeText(payload, Charsets.UTF_8)
                tmpFile.delete()
                return true
            }
            if (!tmpFile.renameTo(cacheFile)) {
                cacheFile.writeText(payload, Charsets.UTF_8)
                tmpFile.delete()
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    companion object {
        const val CACHE_FILE_NAME = "song_analysis_cache.json"
        private const val DEFAULT_MAX_ENTRIES = 2_000
        private const val CACHE_SCHEMA_VERSION = 1
        private const val KEY_VERSION = "version"
        private const val KEY_ENTRIES = "entries"

        @Volatile
        private var sharedInstance: SongAnalysisCache? = null

        fun buildKey(
            uriOrUrl: String,
            sizeBytes: Long,
            lastModifiedMs: Long
        ): String = "$uriOrUrl|$sizeBytes|$lastModifiedMs"

        fun getInstance(context: Context): SongAnalysisCache {
            val existing = sharedInstance
            if (existing != null) return existing
            return synchronized(this) {
                sharedInstance ?: SongAnalysisCache(
                    File(context.applicationContext.filesDir, CACHE_FILE_NAME)
                ).also {
                    it.load()
                    sharedInstance = it
                }
            }
        }
    }
}
