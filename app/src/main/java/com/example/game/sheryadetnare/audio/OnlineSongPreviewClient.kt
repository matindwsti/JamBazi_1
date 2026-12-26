package com.example.game.sheryadetnare.audio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * کلاینت سبک و بدون وابستگی برای جستجوی پیش‌نمایش ۳۰ ثانیه‌ای آهنگ‌ها.
 * Primary: iTunes Search API (keyless)
 * Fallback: Deezer Public Search API (keyless)
 * Uses standard `HttpURLConnection` with 10s timeout on `Dispatchers.IO`.
 */
object OnlineSongPreviewClient {

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val RESULT_LIMIT = 20

    suspend fun search(query: String): OnlineSearchResult = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return@withContext OnlineSearchResult.OfflineOrError(
                messageFa = "لطفاً نام خواننده یا آهنگ را وارد کنید.",
                messageEn = "Please enter an artist or song name."
            )
        }

        val encoded = try {
            URLEncoder.encode(cleanQuery, "UTF-8")
        } catch (_: Throwable) {
            return@withContext OnlineSearchResult.OfflineOrError(
                messageFa = "عبارت جستجو معتبر نیست.",
                messageEn = "Invalid search query."
            )
        }

        // 1) Primary: iTunes Search API
        val itunesUrl = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=$RESULT_LIMIT"
        val itunesJson = fetchJson(itunesUrl)
        if (itunesJson != null) {
            val tracks = parseItunesResponse(itunesJson)
            if (tracks.isNotEmpty()) {
                return@withContext OnlineSearchResult.Success(
                    tracks = tracks,
                    providerName = "iTunes Preview"
                )
            }
        }

        // 2) Fallback: Deezer Public Search API
        val deezerUrl = "https://api.deezer.com/search?q=$encoded&limit=$RESULT_LIMIT"
        val deezerJson = fetchJson(deezerUrl)
        if (deezerJson != null) {
            val tracks = parseDeezerResponse(deezerJson)
            if (tracks.isNotEmpty()) {
                return@withContext OnlineSearchResult.Success(
                    tracks = tracks,
                    providerName = "Deezer Preview"
                )
            }
            return@withContext OnlineSearchResult.OfflineOrError(
                messageFa = "آهنگی با این عنوان پیدا نشد. عبارت دیگری را امتحان کنید.",
                messageEn = "No matching songs found. Try another search."
            )
        }

        OnlineSearchResult.OfflineOrError(
            messageFa = "اتصال به اینترنت برقرار نشد. می‌توانید از حالت آفلاین «حافظه گوشی» استفاده کنید.",
            messageEn = "No internet connection. You can play offline with Device Storage mode."
        )
    }

    internal fun parseItunesResponse(rawJson: String): List<SongTrackItem> {
        return try {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("results") ?: return emptyList()
            val out = mutableListOf<SongTrackItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val previewUrl = obj.optString("previewUrl").trim()
                val title = obj.optString("trackName").trim()
                val artist = obj.optString("artistName").trim()
                if (previewUrl.isEmpty() || title.isEmpty() || artist.isEmpty()) continue
                val trackId = obj.optLong("trackId", i.toLong())
                val artwork = obj.optString("artworkUrl100").trim()
                    .replace("100x100bb", "300x300bb")
                    .ifEmpty { null }
                val durationMs = 30_000L
                out += SongTrackItem(
                    id = "itunes_$trackId",
                    title = title,
                    artist = artist,
                    durationMs = durationMs,
                    sourceType = SongSourceType.ONLINE_PREVIEW,
                    audioUriOrUrl = previewUrl,
                    albumArtUriOrUrl = artwork,
                    analysis = SongStructureAnalysis.fallback(durationMs)
                )
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    internal fun parseDeezerResponse(rawJson: String): List<SongTrackItem> {
        return try {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("data") ?: return emptyList()
            val out = mutableListOf<SongTrackItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val previewUrl = obj.optString("preview").trim()
                val title = obj.optString("title").trim()
                val artistObj = obj.optJSONObject("artist")
                val artist = artistObj?.optString("name")?.trim().orEmpty()
                if (previewUrl.isEmpty() || title.isEmpty() || artist.isEmpty()) continue
                val trackId = obj.optLong("id", i.toLong())
                val albumObj = obj.optJSONObject("album")
                val artwork = albumObj?.optString("cover_medium")?.trim()?.ifEmpty { null }
                val durationMs = 30_000L
                out += SongTrackItem(
                    id = "deezer_$trackId",
                    title = title,
                    artist = artist,
                    durationMs = durationMs,
                    sourceType = SongSourceType.ONLINE_PREVIEW,
                    audioUriOrUrl = previewUrl,
                    albumArtUriOrUrl = artwork,
                    analysis = SongStructureAnalysis.fallback(durationMs)
                )
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun fetchJson(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "JamBazi/1.3 (Android)")
            }
            val code = connection.responseCode
            if (code !in 200..299) return null
            BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                reader.readText()
            }
        } catch (_: Throwable) {
            null
        } finally {
            try {
                connection?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }
}
