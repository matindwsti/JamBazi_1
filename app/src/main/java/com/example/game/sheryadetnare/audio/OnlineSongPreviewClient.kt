package com.example.game.sheryadetnare.audio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.random.Random

/**
 * کلاینت چندمنبعی مقاوم برای دریافت آهنگ‌های کامل فارسی (بدون فیلتر در ایران) با fallback خودکار:
 * 1. منابع داخلی فارسی مبتنی بر WordPress REST API (`music-fa.com`, `upmusics.com`, `nex1music.ir`)
 *    که لینک مستقیم MP3 کامل را ارائه می‌دهند (سازگار با تحلیل ساختار صوتی مقدمه و اوج!).
 * 2. Fallback خودکار به iTunes Search API (و در صورت نیاز Deezer) برای کاربران خارج از ایران.
 * همه درخواست‌ها با `HttpURLConnection` و timeout ۸ ثانیه روی `Dispatchers.IO` اجرا می‌شوند.
 */
object OnlineSongPreviewClient {

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val RESULT_LIMIT = 20
    private const val MIN_DOMESTIC_TRACKS_BEFORE_FALLBACK = 4
    private const val ESTIMATED_FULL_SONG_MS = 210_000L
    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private data class DomesticProvider(
        val id: String,
        val displayName: String,
        val basePostsUrl: String
    )

    private val DOMESTIC_PROVIDERS = listOf(
        DomesticProvider(
            id = "musicfa",
            displayName = "music-fa",
            basePostsUrl = "https://music-fa.com/wp-json/wp/v2/posts"
        ),
        DomesticProvider(
            id = "upmusics",
            displayName = "upmusics",
            basePostsUrl = "https://upmusics.com/wp-json/wp/v2/posts"
        ),
        DomesticProvider(
            id = "nex1music",
            displayName = "nex1music",
            basePostsUrl = "https://nex1music.ir/wp-json/wp/v2/posts"
        )
    )

    private val MP3_URL_REGEX = Regex(
        """https?://[^\s"'<>\\]+\.mp3(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE
    )
    private val COVER_IMG_REGEX = Regex(
        """<img[^>]+src=["'](https?://[^"']+\.(?:jpg|jpeg|webp|png))["']""",
        RegexOption.IGNORE_CASE
    )
    private val HTML_TAG_REGEX = Regex("""<[^>]*>""")
    private val NUMERIC_ENTITY_REGEX = Regex("""&#(\d{1,6});""")
    private val HEX_ENTITY_REGEX = Regex("""&#[xX]([0-9a-fA-F]{1,6});""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    private val TITLE_PREFIX_PATTERNS = listOf(
        Regex("""^\s*دانلود\s+آهنگ\s+جدید\s*"""),
        Regex("""^\s*دانلود\s+موزیک\s+جدید\s*"""),
        Regex("""^\s*دانلود\s+آهنگ\s*"""),
        Regex("""^\s*دانلود\s+موزیک\s*"""),
        Regex("""^\s*دانلود\s+ترانه\s*"""),
        Regex("""^\s*دانلود\s*""")
    )

    private val TITLE_SUFFIX_PATTERNS = listOf(
        Regex("""\s*(?:\+?\s*متن\s+آهنگ|با\s+متن(?:\s+و\s+ترجمه)?|متن\s+و\s+ترجمه|با\s+کیفیت\s+(?:عالی|اصلی|\d+).*|کیفیت\s+\d+.*|mp3.*)\s*$""", RegexOption.IGNORE_CASE),
        Regex("""\s*\([^)]*(?:متن|کیفیت|ریمیکس\s+نیست|128|320|mp3|download)[^)]*\)\s*$""", RegexOption.IGNORE_CASE),
        Regex("""\s*\[\s*[^\]]*(?:متن|کیفیت|128|320|mp3)[^\]]*]\s*$""", RegexOption.IGNORE_CASE)
    )

    private val KNOWN_PERSIAN_ARTISTS = listOf(
        "مسیح و آرش", "شادمهر عقیلی", "محسن چاوشی", "همایون شجریان",
        "محمدرضا شجریان", "سیاوش قمیشی", "رضا بهرام", "بهنام بانی",
        "سیروان خسروی", "زانیار خسروی", "علیرضا طلیسچی", "علیرضا قربانی",
        "علیرضا افتخاری", "سالار عقیلی", "محمد معتمدی", "شهرام ناظری",
        "مهراد جم", "فرزاد فرزین", "فرهاد مهراد", "محسن یگانه",
        "رضا صادقی", "مرتضی پاشایی", "احسان خواجه امیری", "ماکان بند",
        "پازل بند", "ایوان بند", "حامیم", "شایع", "یاس", "معین",
        "ابی", "داریوش", "گوگوش", "هایده", "ستار", "شادمهر"
    ).distinct().sortedByDescending { it.length }

    suspend fun search(query: String): OnlineSearchResult = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return@withContext OnlineSearchResult.OfflineOrError(
                messageFa = "لطفاً نام خواننده یا آهنگ را وارد کنید.",
                messageEn = "Please enter an artist or song name."
            )
        }

        // 1) Primary: Domestic Iran-accessible WordPress Persian archives (full MP3s)
        val (domesticTracks, respondedProviders) = searchDomesticProviders(cleanQuery)
        if (domesticTracks.size >= MIN_DOMESTIC_TRACKS_BEFORE_FALLBACK) {
            return@withContext OnlineSearchResult.Success(
                tracks = domesticTracks,
                providerName = "آرشیو موسیقی ایرانی (${respondedProviders.joinToString("، ")})"
            )
        }

        // 2) Fallback: iTunes Search API (and Deezer) if domestic returned < 4 tracks
        val fallbackResult = searchFallbackProviders(cleanQuery)
        if (fallbackResult != null) {
            if (domesticTracks.isNotEmpty()) {
                val merged = deduplicateTracks(domesticTracks + fallbackResult.tracks)
                val providers = (respondedProviders + fallbackResult.providerName).distinct()
                return@withContext OnlineSearchResult.Success(
                    tracks = merged,
                    providerName = providers.joinToString(" + ")
                )
            }
            return@withContext fallbackResult
        }

        if (domesticTracks.isNotEmpty()) {
            return@withContext OnlineSearchResult.Success(
                tracks = domesticTracks,
                providerName = "آرشیو موسیقی ایرانی (${respondedProviders.joinToString("، ")})"
            )
        }

        OnlineSearchResult.OfflineOrError(
            messageFa = "آهنگی دریافت نشد. اتصال اینترنت را بررسی کنید یا از حالت آفلاین «حافظه گوشی» استفاده نمایید.",
            messageEn = "No songs could be fetched. Check your connection or switch to offline Device Storage mode."
        )
    }

    /**
     * جستجوی تصادفی دسته‌بندی آماده با انتخاب چند خواننده محبوب فارسی برای جمع‌آوری ۲۰ تا ۴۰+ آهنگ واقعی.
     */
    suspend fun searchPreset(
        category: SongPresetCategory,
        random: Random = Random.Default
    ): OnlineSearchResult = withContext(Dispatchers.IO) {
        val selectedArtists = category.artistPool.shuffled(random).take(4)
        val domesticResults = coroutineScope {
            selectedArtists.map { artist ->
                async(Dispatchers.IO) {
                    searchDomesticProviders(artist, perPage = 14)
                }
            }.awaitAll()
        }

        val combinedTracks = mutableListOf<SongTrackItem>()
        val activeProviders = linkedSetOf<String>()
        domesticResults.forEach { (tracks, providers) ->
            combinedTracks += tracks
            activeProviders += providers
        }
        val uniqueDomestic = deduplicateTracks(combinedTracks).shuffled(random)
        if (uniqueDomestic.size >= MIN_DOMESTIC_TRACKS_BEFORE_FALLBACK) {
            return@withContext OnlineSearchResult.Success(
                tracks = uniqueDomestic.take(40),
                providerName = "آرشیو موسیقی ایرانی (${activeProviders.joinToString("، ")})"
            )
        }

        // Automatic fallback for users outside Iran
        val fallbackResult = searchFallbackProviders(category.query)
        if (fallbackResult != null) {
            val merged = deduplicateTracks(uniqueDomestic + fallbackResult.tracks).shuffled(random)
            return@withContext OnlineSearchResult.Success(
                tracks = merged,
                providerName = if (activeProviders.isNotEmpty()) {
                    (activeProviders + fallbackResult.providerName).joinToString(" + ")
                } else {
                    fallbackResult.providerName
                }
            )
        }

        if (uniqueDomestic.isNotEmpty()) {
            return@withContext OnlineSearchResult.Success(
                tracks = uniqueDomestic,
                providerName = "آرشیو موسیقی ایرانی (${activeProviders.joinToString("، ")})"
            )
        }

        OnlineSearchResult.OfflineOrError(
            messageFa = "اتصال به سرورهای موسیقی برقرار نشد. می‌توانید نام خواننده را جستجو کنید یا از «حافظه گوشی» استفاده نمایید.",
            messageEn = "Could not reach music providers. Try a custom search or offline Device Storage mode."
        )
    }

    private suspend fun searchDomesticProviders(
        query: String,
        perPage: Int = RESULT_LIMIT
    ): Pair<List<SongTrackItem>, List<String>> = coroutineScope {
        val encoded = try {
            URLEncoder.encode(query, "UTF-8")
        } catch (_: Throwable) {
            return@coroutineScope emptyList<SongTrackItem>() to emptyList()
        }

        val responses = DOMESTIC_PROVIDERS.map { provider ->
            async(Dispatchers.IO) {
                val url = "${provider.basePostsUrl}?search=$encoded&per_page=$perPage"
                val raw = fetchJson(url) ?: return@async provider.displayName to emptyList()
                val tracks = parseWordPressPostsResponse(
                    rawJson = raw,
                    providerTag = provider.id,
                    fallbackArtist = query.takeIf { it.isNotBlank() && !it.contains("pop", true) }
                )
                provider.displayName to tracks
            }
        }.awaitAll()

        val tracks = mutableListOf<SongTrackItem>()
        val activeProviders = mutableListOf<String>()
        responses.forEach { (name, items) ->
            if (items.isNotEmpty()) {
                activeProviders += name
                tracks += items
            }
        }
        deduplicateTracks(tracks) to activeProviders
    }

    private fun searchFallbackProviders(query: String): OnlineSearchResult.Success? {
        val encoded = try {
            URLEncoder.encode(query, "UTF-8")
        } catch (_: Throwable) {
            return null
        }

        // Fallback 1: iTunes Search API
        val itunesUrl = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=25"
        val itunesJson = fetchJson(itunesUrl)
        if (itunesJson != null) {
            val tracks = parseItunesResponse(itunesJson)
            if (tracks.isNotEmpty()) {
                return OnlineSearchResult.Success(
                    tracks = tracks,
                    providerName = "iTunes Preview"
                )
            }
        }

        // Fallback 2: Deezer Public Search API
        val deezerUrl = "https://api.deezer.com/search?q=$encoded&limit=$RESULT_LIMIT"
        val deezerJson = fetchJson(deezerUrl)
        if (deezerJson != null) {
            val tracks = parseDeezerResponse(deezerJson)
            if (tracks.isNotEmpty()) {
                return OnlineSearchResult.Success(
                    tracks = tracks,
                    providerName = "Deezer Preview"
                )
            }
        }
        return null
    }

    /**
     * پارسر پاسخ استاندارد WordPress REST API (`/wp-json/wp/v2/posts`).
     * عنوان فارسی (`title.rendered`) و لینک مستقیم MP3 (`content.rendered`) را استخراج می‌کند.
     */
    internal fun parseWordPressPostsResponse(
        rawJson: String,
        providerTag: String,
        fallbackArtist: String? = null
    ): List<SongTrackItem> {
        return try {
            val clean = rawJson.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
            val arrStart = clean.indexOf('[')
            if (arrStart < 0) return emptyList()
            val arr = JSONArray(clean.substring(arrStart))
            val out = mutableListOf<SongTrackItem>()
            for (i in 0 until arr.length()) {
                val post = arr.optJSONObject(i) ?: continue
                val postId = post.optLong("id", i.toLong())
                val rawTitle = post.optJSONObject("title")?.optString("rendered").orEmpty()
                val rawContent = post.optJSONObject("content")?.optString("rendered").orEmpty()
                if (rawTitle.isBlank() || rawContent.isBlank()) continue

                val mp3Urls = extractMp3Urls(rawContent)
                val preferredMp3 = selectPreferredMp3Url(mp3Urls) ?: continue

                val (artist, title) = parsePersianPostTitle(rawTitle, fallbackArtist)
                if (title.isBlank()) continue

                val coverUrl = COVER_IMG_REGEX.find(rawContent)?.groupValues?.getOrNull(1)
                    ?.let { decodeHtmlEntities(it).trim() }
                    ?.ifEmpty { null }

                out += SongTrackItem(
                    id = "${providerTag}_$postId",
                    title = title,
                    artist = artist.ifBlank { fallbackArtist ?: "خواننده ایرانی" },
                    durationMs = ESTIMATED_FULL_SONG_MS,
                    sourceType = SongSourceType.ONLINE_PREVIEW,
                    audioUriOrUrl = preferredMp3,
                    albumArtUriOrUrl = coverUrl,
                    // Leave analysis null so real DSP analyzes the downloaded full-length MP3 lazily!
                    analysis = null
                )
            }
            deduplicateTracks(out)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    internal fun extractMp3Urls(rawHtml: String): List<String> {
        val unescaped = decodeHtmlEntities(rawHtml).replace("\\/", "/")
        return MP3_URL_REGEX.findAll(unescaped)
            .map { it.value.trim().trimEnd('.', ',', ';', ')') }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()
    }

    internal fun selectPreferredMp3Url(urls: List<String>): String? {
        if (urls.isEmpty()) return null
        val nonPromo = urls.filterNot { url ->
            val lower = url.lowercase(Locale.US)
            lower.contains("teaser") || lower.contains("preview-ad") || lower.contains("ringtone")
        }.ifEmpty { urls }

        // Prefer HTTPS and 128kbps (downloads ~2.5x faster than 320kbps while keeping full song!)
        return nonPromo.sortedByDescending { url ->
            val lower = url.lowercase(Locale.US)
            var score = 0
            if (lower.startsWith("https://")) score += 40
            if (lower.contains("128")) score += 20
            if (lower.contains("320")) score += 5
            score
        }.firstOrNull()
    }

    internal fun parsePersianPostTitle(
        rawTitle: String,
        fallbackArtist: String? = null
    ): Pair<String, String> {
        var cleaned = decodeHtmlEntities(rawTitle)
            .replace(HTML_TAG_REGEX, " ")
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace('\u200C', ' ')
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()

        for (prefix in TITLE_PREFIX_PATTERNS) {
            cleaned = cleaned.replace(prefix, "")
        }
        repeat(2) {
            for (suffix in TITLE_SUFFIX_PATTERNS) {
                cleaned = cleaned.replace(suffix, "")
            }
        }
        cleaned = cleaned.replace(MULTI_SPACE_REGEX, " ").trim()

        // Pattern 1: "<Artist> به نام <Title>"
        val beNamRegex = Regex("""^(.+?)\s+(?:به\s*نام|بنام)\s+(.+)$""")
        beNamRegex.find(cleaned)?.let { match ->
            val artist = match.groupValues[1].trim(' ', '-', '–', '—', '|', ':')
            val title = match.groupValues[2].trim(' ', '-', '–', '—', '|', ':')
            if (artist.isNotEmpty() && title.isNotEmpty()) return artist to title
        }

        // Pattern 2: "<Artist> - <Title>" / "–" / "—" / "|"
        val dashSeparators = listOf(" – ", " — ", " - ", " | ", " : ")
        for (sep in dashSeparators) {
            val idx = cleaned.indexOf(sep)
            if (idx > 0 && idx + sep.length < cleaned.length) {
                val left = cleaned.substring(0, idx).trim()
                val right = cleaned.substring(idx + sep.length).trim()
                if (left.isNotEmpty() && right.isNotEmpty()) {
                    return left to right
                }
            }
        }

        // Pattern 3: Known Persian artist prefix ("شادمهر عقیلی تقدیر")
        for (knownArtist in KNOWN_PERSIAN_ARTISTS) {
            val normalizedArtist = knownArtist.replace('ي', 'ی').replace('ك', 'ک')
            if (cleaned.startsWith("$normalizedArtist ")) {
                val songTitle = cleaned.removePrefix(normalizedArtist).trim(' ', '-', '–', '—')
                if (songTitle.isNotEmpty()) {
                    return normalizedArtist to songTitle
                }
            }
        }

        // Pattern 4: Fallback artist prefix match
        if (!fallbackArtist.isNullOrBlank()) {
            val normFallback = fallbackArtist.replace('ي', 'ی').replace('ك', 'ک').trim()
            if (cleaned.startsWith("$normFallback ")) {
                val songTitle = cleaned.removePrefix(normFallback).trim(' ', '-', '–', '—')
                if (songTitle.isNotEmpty()) return normFallback to songTitle
            }
            return normFallback to cleaned.ifEmpty { "آهنگ بی‌نام" }
        }

        return "خواننده ایرانی" to cleaned.ifEmpty { "آهنگ بی‌نام" }
    }

    internal fun decodeHtmlEntities(raw: String): String {
        var out = raw
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#039;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&ndash;", "–")
            .replace("&mdash;", "—")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&hellip;", "…")
            .replace("&zwnj;", "\u200C")
            .replace("&rlm;", "")
            .replace("&lrm;", "")
        out = NUMERIC_ENTITY_REGEX.replace(out) { match ->
            val code = match.groupValues[1].toIntOrNull()
            if (code != null && code in 1..0x10FFFF) {
                String(Character.toChars(code))
            } else {
                match.value
            }
        }
        out = HEX_ENTITY_REGEX.replace(out) { match ->
            val code = match.groupValues[1].toIntOrNull(16)
            if (code != null && code in 1..0x10FFFF) {
                String(Character.toChars(code))
            } else {
                match.value
            }
        }
        return out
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

    private fun deduplicateTracks(tracks: List<SongTrackItem>): List<SongTrackItem> {
        val seenUrls = HashSet<String>()
        val seenTitles = HashSet<String>()
        val out = ArrayList<SongTrackItem>(tracks.size)
        for (t in tracks) {
            val normUrl = t.audioUriOrUrl.lowercase(Locale.US).substringBefore('?')
            val normTitle = "${LocalMusicScanner.normalizeMatchKey(t.artist)}|${LocalMusicScanner.normalizeMatchKey(t.title)}"
            if (seenUrls.add(normUrl) && seenTitles.add(normTitle)) {
                out += t
            }
        }
        return out
    }

    private fun fetchJson(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json, text/plain, */*")
                setRequestProperty("Accept-Language", "fa-IR,fa;q=0.9,en;q=0.8")
                setRequestProperty("User-Agent", BROWSER_USER_AGENT)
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
