package com.example.game.sheryadetnare.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.Locale

/**
 * اسکنر موسیقی محلی مبتنی بر Storage Access Framework (سازگار با Android 7 تا 16 / API 24-36)
 * بدون نیاز به مجوزهای حساس حافظه قدیمی و بدون هیچ وابستگی خارجی.
 */
object LocalMusicScanner {

    private const val MAX_FOLDER_TRACKS = 150
    private const val MAX_LRC_BYTES = 256 * 1024
    private const val MAX_ARTWORK_DIM_PX = 180

    private val SUPPORTED_EXTENSIONS = setOf("mp3", "m4a", "aac", "ogg", "wav", "flac", "opus")
    private val TRACK_PREFIX_REGEX = Regex("""^\d{1,3}[\s._-]+""")

    /**
     * فایل‌های صوتی انتخاب‌شده از طریق `OpenMultipleDocuments` را می‌خواند و در صورت وجود
     * فایل `.lrc` هم‌نام، آن را متصل می‌کند.
     */
    fun scanPickedAudioUris(
        context: Context,
        uris: List<Uri>,
        lrcByBaseName: Map<String, Uri> = emptyMap()
    ): List<SongTrackItem> {
        val result = mutableListOf<SongTrackItem>()
        uris.take(MAX_FOLDER_TRACKS).forEach { uri ->
            val displayName = queryDisplayName(context, uri)
            val baseKey = normalizeMatchKey(LrcLyricsParser.baseNameWithoutExtension(displayName))
            val matchingLrcUri = lrcByBaseName[baseKey]
            val parsedLrc = matchingLrcUri?.let { readLrcText(context, it) }?.let { LrcLyricsParser.parse(it) }
            val track = extractTrackMetadata(
                context = context,
                uri = uri,
                fallbackDisplayName = displayName,
                lrcUri = matchingLrcUri,
                parsedLrc = parsedLrc
            )
            if (track != null) result += track
        }
        return result
    }

    /**
     * یک پوشه موسیقی انتخاب‌شده با `OpenDocumentTree` را با استفاده مستقیم از `DocumentsContract`
     * اسکن می‌کند و فایل‌های صوتی و `.lrc` هم‌نام را به‌صورت خودکار جفت می‌کند.
     */
    fun scanFolderTree(context: Context, treeUri: Uri): List<SongTrackItem> {
        val resolver = context.contentResolver
        val rootDocId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (_: Throwable) {
            return emptyList()
        }

        val audioEntries = mutableListOf<Pair<Uri, String>>()
        val lrcEntries = mutableMapOf<String, Uri>()
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(rootDocId to 0)

        while (queue.isNotEmpty() && audioEntries.size < MAX_FOLDER_TRACKS) {
            val (parentDocId, depth) = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            try {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    while (cursor.moveToNext() && audioEntries.size < MAX_FOLDER_TRACKS) {
                        val docId = if (idCol >= 0) cursor.getString(idCol).orEmpty() else ""
                        val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                        if (docId.isEmpty() || name.isEmpty()) continue

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < 2) {
                                queue.add(docId to (depth + 1))
                            }
                            continue
                        }

                        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        when {
                            ext == "lrc" -> {
                                val key = normalizeMatchKey(LrcLyricsParser.baseNameWithoutExtension(name))
                                if (key.isNotEmpty()) {
                                    lrcEntries[key] = docUri
                                }
                            }
                            mime.startsWith("audio/") || ext in SUPPORTED_EXTENSIONS -> {
                                audioEntries += docUri to name
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                // Skip unreadable folders gracefully
            }
        }

        return audioEntries.mapNotNull { (uri, name) ->
            val key = normalizeMatchKey(LrcLyricsParser.baseNameWithoutExtension(name))
            val lrcUri = lrcEntries[key]
            val parsedLrc = lrcUri?.let { readLrcText(context, it) }?.let { LrcLyricsParser.parse(it) }
            extractTrackMetadata(
                context = context,
                uri = uri,
                fallbackDisplayName = name,
                lrcUri = lrcUri,
                parsedLrc = parsedLrc
            )
        }
    }

    /**
     * محتوای متنی فایل `.lrc` را با پشتیبانی از UTF-8 / UTF-16 و سقف حجم ایمن می‌خواند.
     */
    fun readLrcText(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(4096)
                var total = 0
                while (total < MAX_LRC_BYTES) {
                    val read = stream.read(chunk, 0, minOf(chunk.size, MAX_LRC_BYTES - total))
                    if (read <= 0) break
                    buffer.write(chunk, 0, read)
                    total += read
                }
                val bytes = buffer.toByteArray()
                when {
                    bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                        String(bytes, Charset.forName("UTF-16LE"))
                    bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                        String(bytes, Charset.forName("UTF-16BE"))
                    else -> String(bytes, Charsets.UTF_8)
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * استخراج نام خواننده و عنوان آهنگ از نام فایل به‌عنوان fallback (مثلاً `Artist - SongTitle.mp3`).
     */
    fun parseArtistAndTitleFromFilename(fileName: String): Pair<String, String> {
        val base = LrcLyricsParser.baseNameWithoutExtension(fileName)
            .replace('_', ' ')
            .replace(TRACK_PREFIX_REGEX, "")
            .trim()
        val separators = listOf(" - ", " – ", " — ")
        for (sep in separators) {
            val idx = base.indexOf(sep)
            if (idx > 0 && idx + sep.length < base.length) {
                val artist = base.substring(0, idx).trim()
                val title = base.substring(idx + sep.length).trim()
                if (artist.isNotEmpty() && title.isNotEmpty()) {
                    return artist to title
                }
            }
        }
        return "خواننده ناشناس" to base.ifEmpty { "آهنگ بدون نام" }
    }

    private fun extractTrackMetadata(
        context: Context,
        uri: Uri,
        fallbackDisplayName: String,
        lrcUri: Uri?,
        parsedLrc: ParsedLrcLyrics?
    ): SongTrackItem? {
        val (fallbackArtist, fallbackTitle) = parseArtistAndTitleFromFilename(fallbackDisplayName)
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: fallbackTitle
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: fallbackArtist
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(1_000L)
                ?: 180_000L
            val artBytes = try {
                retriever.embeddedPicture?.let { downscaleArtwork(it) }
            } catch (_: Throwable) {
                null
            }
            SongTrackItem(
                id = "local_${uri.toString().hashCode().toUInt()}",
                title = title,
                artist = artist,
                durationMs = durationMs,
                sourceType = SongSourceType.LOCAL_DEVICE,
                audioUriOrUrl = uri.toString(),
                artworkBytes = artBytes,
                lrcUriString = lrcUri?.toString(),
                parsedLrc = parsedLrc
            )
        } catch (_: Throwable) {
            SongTrackItem(
                id = "local_${uri.toString().hashCode().toUInt()}",
                title = fallbackTitle,
                artist = fallbackArtist,
                durationMs = 180_000L,
                sourceType = SongSourceType.LOCAL_DEVICE,
                audioUriOrUrl = uri.toString(),
                lrcUriString = lrcUri?.toString(),
                parsedLrc = parsedLrc
            )
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun downscaleArtwork(rawBytes: ByteArray): ByteArray? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null
        var sampleSize = 1
        while (
            boundsOpts.outWidth / sampleSize > MAX_ARTWORK_DIM_PX * 2 ||
            boundsOpts.outHeight / sampleSize > MAX_ARTWORK_DIM_PX * 2
        ) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return null
        return try {
            val scale = minOf(
                1f,
                MAX_ARTWORK_DIM_PX.toFloat() / maxOf(bmp.width, bmp.height).coerceAtLeast(1)
            )
            val scaled = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).toInt().coerceAtLeast(1),
                    (bmp.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bmp
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            if (scaled !== bmp) scaled.recycle()
            bmp.recycle()
            out.toByteArray()
        } catch (_: Throwable) {
            try {
                bmp.recycle()
            } catch (_: Throwable) {
            }
            null
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (col >= 0) cursor.getString(col).orEmpty() else ""
                } else ""
            }.orEmpty().ifEmpty { uri.lastPathSegment.orEmpty() }
        } catch (_: Throwable) {
            uri.lastPathSegment.orEmpty()
        }
    }

    private fun normalizeMatchKey(name: String): String =
        name.trim()
            .lowercase(Locale.ROOT)
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace(Regex("""\s+"""), " ")
}
