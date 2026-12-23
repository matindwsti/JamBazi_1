package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.transport.CompactJoinCode
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import kotlin.math.abs
import kotlin.math.floor

/**
 * مدل نوع‌دار بار داده کد QR دعوت اتاق جمع‌بازی:
 * - [CompactCode]: فقط زمانی که یک کد فشرده معتبر (`JB1-...`) موجود باشد.
 * - [DirectEndpoint]: نشانی مستقیم شبکه محلی با طرح `jambazi://join?host=...&port=...&room=...`.
 */
sealed class RoomInviteQrPayload {
    abstract val qrString: String

    abstract fun toJoinAddressOrCode(): String

    data class CompactCode(val joinCode: String) : RoomInviteQrPayload() {
        init {
            require(joinCode.isNotBlank() && CompactJoinCode.decode(joinCode).isSuccess) {
                "CompactCode requires a valid JB1-... join code"
            }
        }

        override val qrString: String get() = joinCode

        override fun toJoinAddressOrCode(): String = joinCode
    }

    data class DirectEndpoint(
        val host: String,
        val port: Int,
        val roomId: String? = null
    ) : RoomInviteQrPayload() {
        init {
            require(isValidStrictIpv4(host)) { "DirectEndpoint host must be a valid IPv4 address" }
            require(port in 1..65_535) { "DirectEndpoint port must be in 1..65535" }
            if (roomId != null) {
                require(isValidRoomId(roomId)) { "DirectEndpoint roomId is invalid" }
            }
        }

        val hostPortLabel: String get() = "$host:$port"

        override val qrString: String
            get() = buildString {
                append(URI_SCHEME)
                append("://")
                append(URI_HOST)
                append("?host=")
                append(host)
                append("&port=")
                append(port)
                if (!roomId.isNullOrBlank()) {
                    append("&room=")
                    append(URLEncoder.encode(roomId, Charsets.UTF_8.name()).replace("+", "%20"))
                }
            }

        override fun toJoinAddressOrCode(): String =
            if (!roomId.isNullOrBlank()) "$host:$port/$roomId" else "$host:$port"
    }

    companion object {
        private const val URI_SCHEME = "jambazi"
        private const val URI_HOST = "join"
        private const val COMPACT_PREFIX = "JB1-"
        private const val MAX_ROOM_ID_BYTES = 128
        private const val MAX_QR_INPUT_LENGTH = 512

        fun resolve(
            compactJoinCode: String?,
            host: String?,
            port: Int?,
            roomId: String?
        ): RoomInviteQrPayload? {
            val trimmedCode = compactJoinCode?.trim()
            if (!trimmedCode.isNullOrEmpty() &&
                trimmedCode.startsWith(COMPACT_PREFIX, ignoreCase = true) &&
                CompactJoinCode.decode(trimmedCode).isSuccess
            ) {
                return CompactCode(trimmedCode)
            }
            val cleanHost = host?.trim()
            val cleanRoom = roomId?.trim()?.takeIf { it.isNotEmpty() && isValidRoomId(it) }
            if (cleanHost != null && isValidStrictIpv4(cleanHost) && port != null && port in 1..65_535) {
                return DirectEndpoint(host = cleanHost, port = port, roomId = cleanRoom)
            }
            return null
        }

        fun parse(raw: String): RoomInviteQrPayload? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.length > MAX_QR_INPUT_LENGTH) return null

            if (trimmed.startsWith(COMPACT_PREFIX, ignoreCase = true)) {
                return if (CompactJoinCode.decode(trimmed).isSuccess) {
                    CompactCode(trimmed)
                } else {
                    null
                }
            }

            if (trimmed.startsWith("$URI_SCHEME://", ignoreCase = true)) {
                return parseDirectEndpointUri(trimmed)
            }

            // Plain IPv4:Port or IPv4:Port/roomId fallback
            val decoded = CompactJoinCode.decode(trimmed).getOrNull() ?: return null
            val room = decoded.roomId?.value?.trim()?.takeIf { it.isNotEmpty() }
            if (room != null && !isValidRoomId(room)) return null
            return DirectEndpoint(
                host = decoded.host,
                port = decoded.port,
                roomId = room
            )
        }

        private fun parseDirectEndpointUri(rawUri: String): DirectEndpoint? {
            val uri = runCatching { URI(rawUri) }.getOrNull() ?: return null
            if (!uri.scheme.equals(URI_SCHEME, ignoreCase = true)) return null
            if (!uri.host.equals(URI_HOST, ignoreCase = true)) return null
            if (uri.port != -1 || uri.rawUserInfo != null || uri.rawFragment != null) return null
            if (!uri.rawPath.isNullOrEmpty() && uri.rawPath != "/") return null
            val query = uri.rawQuery ?: return null
            if (query.isEmpty()) return null

            val params = LinkedHashMap<String, String>()
            for (pair in query.split('&')) {
                val eq = pair.indexOf('=')
                if (eq <= 0) return null
                val key = runCatching {
                    URLDecoder.decode(pair.substring(0, eq), Charsets.UTF_8.name())
                }.getOrNull() ?: return null
                val value = runCatching {
                    URLDecoder.decode(pair.substring(eq + 1), Charsets.UTF_8.name())
                }.getOrNull() ?: return null
                if (key in params) return null
                params[key] = value
            }

            val host = params["host"]?.trim() ?: return null
            if (!isValidStrictIpv4(host)) return null
            val portStr = params["port"]?.trim() ?: return null
            if (!portStr.all { it in '0'..'9' }) return null
            val port = portStr.toIntOrNull()?.takeIf { it in 1..65_535 } ?: return null
            val room = params["room"]?.trim()?.takeIf { it.isNotEmpty() }
            if (room != null && !isValidRoomId(room)) return null

            return DirectEndpoint(host = host, port = port, roomId = room)
        }

        internal fun isValidStrictIpv4(host: String): Boolean {
            val parts = host.split('.')
            if (parts.size != 4) return false
            for (part in parts) {
                if (part.isEmpty() || part.length > 3 || !part.all { it in '0'..'9' }) return false
                val num = part.toIntOrNull() ?: return false
                if (num !in 0..255) return false
            }
            return true
        }

        internal fun isValidRoomId(roomId: String): Boolean {
            if (roomId.isBlank()) return false
            if (roomId.any { it == '/' || it == '\r' || it == '\n' || it == '\u0000' }) return false
            return roomId.toByteArray(Charsets.UTF_8).size in 1..MAX_ROOM_ID_BYTES
        }
    }
}

/**
 * ماتریس تولید‌شده کد QR (ISO/IEC 18004، حالت بایت و تصحیح خطای سطح M) بدون هیچ وابستگی خارجی.
 */
data class QrCodeMatrix(
    val version: Int,
    val size: Int,
    val modules: Array<BooleanArray>,
    val quietZone: Int = 4
) {
    val totalSizeWithQuietZone: Int get() = size + quietZone * 2

    fun isDark(row: Int, col: Int): Boolean =
        row in 0 until size && col in 0 until size && modules[row][col]

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is QrCodeMatrix) return false
        if (version != other.version || size != other.size || quietZone != other.quietZone) return false
        return modules.contentDeepEquals(other.modules)
    }

    override fun hashCode(): Int {
        var result = version
        result = 31 * result + size
        result = 31 * result + quietZone
        result = 31 * result + modules.contentDeepHashCode()
        return result
    }
}

/**
 * رمزگذار خالص کاتلین برای کدهای QR نسخه ۱ تا ۱۰ در حالت Byte با سطح تصحیح خطای M.
 */
object RoomInviteQrEncoder {
    private data class VersionSpec(
        val version: Int,
        val dataCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val group1Blocks: Int,
        val group1DataCodewords: Int,
        val group2Blocks: Int,
        val group2DataCodewords: Int,
        val alignmentCenters: IntArray,
        val remainderBits: Int
    ) {
        val size: Int get() = 17 + 4 * version
        val charCountBits: Int get() = if (version <= 9) 8 else 16
        val maxByteCapacity: Int get() = dataCodewords - (4 + charCountBits + 7) / 8
    }

    // ISO/IEC 18004 Tables 1, 7, 9, and Annex E for EC Level M (versions 1..10)
    private val VERSION_SPECS: List<VersionSpec> = listOf(
        VersionSpec(1, 16, 10, 1, 16, 0, 0, intArrayOf(), 0),
        VersionSpec(2, 28, 16, 1, 28, 0, 0, intArrayOf(6, 18), 7),
        VersionSpec(3, 44, 26, 1, 44, 0, 0, intArrayOf(6, 22), 7),
        VersionSpec(4, 64, 18, 2, 32, 0, 0, intArrayOf(6, 26), 7),
        VersionSpec(5, 86, 24, 2, 43, 0, 0, intArrayOf(6, 30), 7),
        VersionSpec(6, 108, 16, 4, 27, 0, 0, intArrayOf(6, 34), 7),
        VersionSpec(7, 124, 18, 4, 31, 0, 0, intArrayOf(6, 22, 38), 0),
        VersionSpec(8, 154, 22, 2, 38, 2, 39, intArrayOf(6, 24, 42), 0),
        VersionSpec(9, 182, 22, 3, 36, 2, 37, intArrayOf(6, 26, 46), 0),
        VersionSpec(10, 216, 26, 4, 43, 1, 44, intArrayOf(6, 28, 50), 0)
    )

    private const val QUIET_ZONE_MODULES = 4

    // GF(256) with primitive polynomial 0x11D
    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var value = 1
        for (i in 0 until 255) {
            GF_EXP[i] = value
            GF_LOG[value] = i
            value = value shl 1
            if ((value and 0x100) != 0) {
                value = value xor 0x11D
            }
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    fun encode(payload: String): QrCodeMatrix {
        val bytes = payload.toByteArray(Charsets.UTF_8)
        require(bytes.isNotEmpty()) { "QR payload must not be empty" }
        val spec = VERSION_SPECS.firstOrNull { bytes.size <= it.maxByteCapacity }
            ?: throw IllegalArgumentException(
                "QR payload exceeds version 10-M capacity (${bytes.size} bytes > ${VERSION_SPECS.last().maxByteCapacity})"
            )

        val dataCodewords = buildDataCodewords(bytes, spec)
        val finalCodewords = interleaveWithEcc(dataCodewords, spec)
        val size = spec.size

        val baseModules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }
        drawFunctionPatterns(spec, baseModules, isFunction)
        drawCodewords(finalCodewords, spec, baseModules, isFunction)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestModules = baseModules
        for (mask in 0..7) {
            val candidate = Array(size) { r -> baseModules[r].clone() }
            applyMask(mask, candidate, isFunction)
            drawFormatBits(mask, candidate)
            val penalty = computePenaltyScore(candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestModules = candidate
            }
        }
        // Keep bestMask deterministic; bestModules already has bestMask + format bits applied.
        check(bestMask in 0..7)

        return QrCodeMatrix(
            version = spec.version,
            size = size,
            modules = bestModules,
            quietZone = QUIET_ZONE_MODULES
        )
    }

    private fun buildDataCodewords(bytes: ByteArray, spec: VersionSpec): ByteArray {
        val totalBits = spec.dataCodewords * 8
        val bits = BitBuffer(totalBits)
        // Byte mode indicator: 0100
        bits.append(0b0100, 4)
        // Character count indicator
        bits.append(bytes.size, spec.charCountBits)
        // Raw payload bytes
        for (b in bytes) {
            bits.append(b.toInt() and 0xFF, 8)
        }
        // Terminator (up to 4 zero bits)
        val terminatorLen = minOf(4, totalBits - bits.length)
        bits.append(0, terminatorLen)
        // Pad to byte boundary
        val rem = bits.length % 8
        if (rem != 0) {
            bits.append(0, 8 - rem)
        }
        // Pad codewords 0xEC, 0x11 alternating
        var padIndex = 0
        while (bits.length < totalBits) {
            bits.append(if (padIndex % 2 == 0) 0xEC else 0x11, 8)
            padIndex++
        }
        return bits.toByteArray()
    }

    private fun interleaveWithEcc(data: ByteArray, spec: VersionSpec): ByteArray {
        val numBlocks = spec.group1Blocks + spec.group2Blocks
        val dataBlocks = ArrayList<ByteArray>(numBlocks)
        val eccBlocks = ArrayList<ByteArray>(numBlocks)
        val divisor = rsComputeDivisor(spec.ecCodewordsPerBlock)

        var offset = 0
        repeat(spec.group1Blocks) {
            val block = data.copyOfRange(offset, offset + spec.group1DataCodewords)
            offset += spec.group1DataCodewords
            dataBlocks.add(block)
            eccBlocks.add(rsComputeRemainder(block, divisor))
        }
        repeat(spec.group2Blocks) {
            val block = data.copyOfRange(offset, offset + spec.group2DataCodewords)
            offset += spec.group2DataCodewords
            dataBlocks.add(block)
            eccBlocks.add(rsComputeRemainder(block, divisor))
        }

        val maxDataLen = maxOf(spec.group1DataCodewords, spec.group2DataCodewords)
        val out = ByteArray(spec.dataCodewords + numBlocks * spec.ecCodewordsPerBlock)
        var outIndex = 0
        for (i in 0 until maxDataLen) {
            for (block in dataBlocks) {
                if (i < block.size) out[outIndex++] = block[i]
            }
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (ecc in eccBlocks) {
                out[outIndex++] = ecc[i]
            }
        }
        return out
    }

    private fun rsComputeDivisor(degree: Int): ByteArray {
        val result = ByteArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                result[j] = gfMultiply(result[j].toInt() and 0xFF, root).toByte()
                if (j + 1 < degree) {
                    result[j] = (result[j].toInt() xor result[j + 1].toInt()).toByte()
                }
            }
            root = gfMultiply(root, 0x02)
        }
        return result
    }

    private fun rsComputeRemainder(data: ByteArray, divisor: ByteArray): ByteArray {
        val result = ByteArray(divisor.size)
        for (b in data) {
            val factor = (b.toInt() xor result[0].toInt()) and 0xFF
            System.arraycopy(result, 1, result, 0, result.size - 1)
            result[result.size - 1] = 0
            for (i in divisor.indices) {
                result[i] = (
                    result[i].toInt() xor gfMultiply(divisor[i].toInt() and 0xFF, factor)
                    ).toByte()
            }
        }
        return result
    }

    private fun gfMultiply(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun drawFunctionPatterns(
        spec: VersionSpec,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        val size = spec.size

        // Timing patterns
        for (i in 0 until size) {
            val dark = (i % 2 == 0)
            setFunctionModule(modules, isFunction, 6, i, dark)
            setFunctionModule(modules, isFunction, i, 6, dark)
        }

        // Three finder patterns + 1-module white separators
        drawFinderPattern(modules, isFunction, 3, 3)
        drawFinderPattern(modules, isFunction, 3, size - 4)
        drawFinderPattern(modules, isFunction, size - 4, 3)

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (i in centers.indices) {
            for (j in centers.indices) {
                // Skip alignment centers overlapping the 3 finder patterns
                if ((i == 0 && j == 0) ||
                    (i == 0 && j == centers.lastIndex) ||
                    (i == centers.lastIndex && j == 0)
                ) {
                    continue
                }
                drawAlignmentPattern(modules, isFunction, centers[i], centers[j])
            }
        }

        // Reserve format info modules (actual bits written per mask)
        for (i in 0..5) {
            setFunctionModule(modules, isFunction, 8, i, false)
            setFunctionModule(modules, isFunction, i, 8, false)
        }
        setFunctionModule(modules, isFunction, 8, 7, false)
        setFunctionModule(modules, isFunction, 8, 8, false)
        setFunctionModule(modules, isFunction, 7, 8, false)
        for (i in 0..7) {
            setFunctionModule(modules, isFunction, 8, size - 8 + i, false)
            if (i < 7) {
                setFunctionModule(modules, isFunction, size - 1 - i, 8, false)
            }
        }
        // Mandatory dark module at (4*version + 9, 8) == (size - 8, 8)
        setFunctionModule(modules, isFunction, size - 8, 8, true)

        // Version info blocks for versions 7..10
        if (spec.version >= 7) {
            val bits = versionInfoBits(spec.version)
            for (i in 0 until 18) {
                val dark = ((bits ushr i) and 1) != 0
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFunctionModule(modules, isFunction, a, b, dark)
                setFunctionModule(modules, isFunction, b, a, dark)
            }
        }
    }

    private fun drawFinderPattern(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        centerRow: Int,
        centerCol: Int
    ) {
        val size = modules.size
        for (dy in -4..4) {
            for (dx in -4..4) {
                val r = centerRow + dy
                val c = centerCol + dx
                if (r in 0 until size && c in 0 until size) {
                    val dist = maxOf(abs(dx), abs(dy))
                    val dark = dist != 2 && dist != 4
                    setFunctionModule(modules, isFunction, r, c, dark)
                }
            }
        }
    }

    private fun drawAlignmentPattern(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        centerRow: Int,
        centerCol: Int
    ) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dark = maxOf(abs(dx), abs(dy)) != 1
                setFunctionModule(modules, isFunction, centerRow + dy, centerCol + dx, dark)
            }
        }
    }

    private fun setFunctionModule(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        row: Int,
        col: Int,
        dark: Boolean
    ) {
        modules[row][col] = dark
        isFunction[row][col] = true
    }

    private fun drawCodewords(
        codewords: ByteArray,
        spec: VersionSpec,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        val size = spec.size
        val totalBits = codewords.size * 8 + spec.remainderBits
        var bitIndex = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                for (j in 0..1) {
                    val col = right - j
                    val upward = ((right + 1) and 2) == 0
                    val row = if (upward) size - 1 - vert else vert
                    if (!isFunction[row][col] && bitIndex < totalBits) {
                        val isDark = if (bitIndex < codewords.size * 8) {
                            ((codewords[bitIndex ushr 3].toInt() ushr (7 - (bitIndex and 7))) and 1) != 0
                        } else {
                            false
                        }
                        modules[row][col] = isDark
                        bitIndex++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(
        mask: Int,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        val size = modules.size
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (isFunction[r][c]) continue
                val invert = when (mask) {
                    0 -> (r + c) % 2 == 0
                    1 -> r % 2 == 0
                    2 -> c % 3 == 0
                    3 -> (r + c) % 3 == 0
                    4 -> (floor(r / 2.0).toInt() + floor(c / 3.0).toInt()) % 2 == 0
                    5 -> ((r * c) % 2) + ((r * c) % 3) == 0
                    6 -> (((r * c) % 2) + ((r * c) % 3)) % 2 == 0
                    7 -> (((r + c) % 2) + ((r * c) % 3)) % 2 == 0
                    else -> false
                }
                if (invert) {
                    modules[r][c] = !modules[r][c]
                }
            }
        }
    }

    private fun drawFormatBits(mask: Int, modules: Array<BooleanArray>) {
        val size = modules.size
        val bits = formatInfoBits(mask)
        // Top-left horizontal strip: (8, 0..5), (8, 7), (8, 8) get bits 14..7
        for (i in 0..5) {
            modules[8][i] = ((bits ushr (14 - i)) and 1) != 0
        }
        modules[8][7] = ((bits ushr 8) and 1) != 0
        modules[8][8] = ((bits ushr 7) and 1) != 0
        // Top-left vertical strip: (7, 8) gets bit 6; (5..0, 8) get bits 5..0
        modules[7][8] = ((bits ushr 6) and 1) != 0
        for (i in 0..5) {
            modules[5 - i][8] = ((bits ushr (5 - i)) and 1) != 0
        }
        // Bottom-left vertical strip: (size-1..size-7, 8) get bits 14..8
        for (i in 0..6) {
            modules[size - 1 - i][8] = ((bits ushr (14 - i)) and 1) != 0
        }
        // Dark module
        modules[size - 8][8] = true
        // Top-right horizontal strip: (8, size-8..size-1) get bits 7..0
        for (i in 0..7) {
            modules[8][size - 8 + i] = ((bits ushr (7 - i)) and 1) != 0
        }
    }

    internal fun formatInfoBits(mask: Int): Int {
        // Error correction level M = 0b00, generator polynomial 0x537, XOR mask 0x5412
        val data = (0b00 shl 3) or (mask and 0x7)
        var rem = data
        for (i in 0 until 10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        return ((data shl 10) or rem) xor 0x5412
    }

    internal fun versionInfoBits(version: Int): Int {
        var rem = version
        for (i in 0 until 12) {
            rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
        }
        return (version shl 12) or rem
    }

    private fun computePenaltyScore(modules: Array<BooleanArray>): Int {
        val size = modules.size
        var penalty = 0

        // Rule 1: runs of 5+ same-colored modules
        for (r in 0 until size) {
            var runColor = false
            var runLen = 0
            for (c in 0 until size) {
                if (modules[r][c] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[r][c]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (c in 0 until size) {
            var runColor = false
            var runLen = 0
            for (r in 0 until size) {
                if (modules[r][c] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[r][c]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }

        // Rule 2: 2x2 blocks of same color
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val color = modules[r][c]
                if (color == modules[r][c + 1] &&
                    color == modules[r + 1][c] &&
                    color == modules[r + 1][c + 1]
                ) {
                    penalty += 3
                }
            }
        }

        // Rule 3: finder-like 1:1:3:1:1 patterns with 4 light modules on either side
        val p1 = booleanArrayOf(true, false, true, true, true, false, true, false, false, false, false)
        val p2 = booleanArrayOf(false, false, false, false, true, false, true, true, true, false, true)
        for (r in 0 until size) {
            for (c in 0..size - 11) {
                if (matchesRowPattern(modules, r, c, p1) || matchesRowPattern(modules, r, c, p2)) {
                    penalty += 40
                }
            }
        }
        for (c in 0 until size) {
            for (r in 0..size - 11) {
                if (matchesColPattern(modules, r, c, p1) || matchesColPattern(modules, r, c, p2)) {
                    penalty += 40
                }
            }
        }

        // Rule 4: balance of dark modules
        var darkCount = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (modules[r][c]) darkCount++
            }
        }
        val total = size * size
        val percent = (darkCount * 100) / total
        val prevMultiple = (percent / 5) * 5
        val nextMultiple = prevMultiple + 5
        penalty += minOf(abs(prevMultiple - 50) / 5, abs(nextMultiple - 50) / 5) * 10

        return penalty
    }

    private fun matchesRowPattern(
        modules: Array<BooleanArray>,
        row: Int,
        startCol: Int,
        pattern: BooleanArray
    ): Boolean {
        for (i in pattern.indices) {
            if (modules[row][startCol + i] != pattern[i]) return false
        }
        return true
    }

    private fun matchesColPattern(
        modules: Array<BooleanArray>,
        startRow: Int,
        col: Int,
        pattern: BooleanArray
    ): Boolean {
        for (i in pattern.indices) {
            if (modules[startRow + i][col] != pattern[i]) return false
        }
        return true
    }

    private class BitBuffer(capacityBits: Int) {
        private val data = ByteArray((capacityBits + 7) / 8)
        var length: Int = 0
            private set

        fun append(value: Int, bitCount: Int) {
            for (i in bitCount - 1 downTo 0) {
                val bit = (value ushr i) and 1
                if (bit == 1) {
                    data[length ushr 3] = (
                        data[length ushr 3].toInt() or (1 shl (7 - (length and 7)))
                        ).toByte()
                }
                length++
            }
        }

        fun toByteArray(): ByteArray = data
    }
}

/**
 * نمایش کد QR اسکن‌پذیر با پس‌زمینه سفید و حاشیه آرام ۴ ماژولی برای حداکثر کنتراست.
 */
@Composable
fun RoomInviteQrCodeCanvas(
    payload: String,
    modifier: Modifier = Modifier
) {
    val matrix = remember(payload) {
        runCatching { RoomInviteQrEncoder.encode(payload) }.getOrNull()
    }
    Surface(
        modifier = modifier.testTag("lobby_qr_canvas"),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
        shadowElevation = 2.dp
    ) {
        if (matrix == null) {
            Box(
                modifier = Modifier
                    .padding(24.dp)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "امکان ساخت کد QR برای این مقدار وجود ندارد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Black,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(6.dp)
            ) {
                val side = minOf(size.width, size.height)
                val originX = (size.width - side) / 2f
                val originY = (size.height - side) / 2f
                drawRect(
                    color = Color.White,
                    topLeft = Offset(originX, originY),
                    size = Size(side, side)
                )
                val count = matrix.totalSizeWithQuietZone
                val modulePx = side / count.toFloat()
                // Snap module edges cleanly to avoid anti-aliased hairline seams between adjacent dark modules
                for (r in 0 until matrix.size) {
                    val y0 = originY + (r + matrix.quietZone) * modulePx
                    val y1 = originY + (r + matrix.quietZone + 1) * modulePx
                    val drawY = floor(y0)
                    val drawH = (floor(y1) - drawY + 0.5f).coerceAtLeast(1f)
                    for (c in 0 until matrix.size) {
                        if (matrix.isDark(r, c)) {
                            val x0 = originX + (c + matrix.quietZone) * modulePx
                            val x1 = originX + (c + matrix.quietZone + 1) * modulePx
                            val drawX = floor(x0)
                            val drawW = (floor(x1) - drawX + 0.5f).coerceAtLeast(1f)
                            drawRect(
                                color = Color.Black,
                                topLeft = Offset(drawX, drawY),
                                size = Size(drawW, drawH)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * پنجره نمایش کد QR دعوت به اتاق با تفکیک دقیق بین کد فشرده (`JB1-...`) و نشانی مستقیم محلی.
 */
@Composable
fun RoomInviteQrDialog(
    payload: RoomInviteQrPayload,
    endpointLabel: String?,
    onCopyPayload: () -> Unit,
    onDismiss: () -> Unit
) {
    val isCompactCode = payload is RoomInviteQrPayload.CompactCode
    val guidanceText = if (isCompactCode) {
        "دوستانتان می‌توانند با اسکن این کد، کد پیوستن را کپی و در صفحه «پیوستن به اتاق» وارد کنند."
    } else {
        "کد فشرده هنوز آماده نیست؛ با اسکن این نشانی مستقیم روی همان وای‌فای یا هات‌اسپات، می‌توان به اتاق پیوست."
    }
    val payloadLabel = if (isCompactCode) {
        "کد پیوستن اتاق"
    } else {
        "نشانی مستقیم اتاق (شبکه محلی)"
    }
    val copyButtonLabel = if (isCompactCode) {
        "کپی کد پیوستن"
    } else {
        "کپی نشانی مستقیم اتاق"
    }
    val secondaryEndpoint = when (payload) {
        is RoomInviteQrPayload.CompactCode -> endpointLabel
        is RoomInviteQrPayload.DirectEndpoint -> payload.hostPortLabel
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("lobby_qr_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.QrCode2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "QR دعوت به اتاق",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = guidanceText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .widthIn(max = 220.dp)
                        .background(Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    RoomInviteQrCodeCanvas(
                        payload = payload.qrString,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = payloadLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("lobby_qr_payload_label")
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            SelectionContainer {
                                Text(
                                    text = payload.qrString,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("lobby_qr_code_text")
                                )
                            }
                            if (!secondaryEndpoint.isNullOrBlank()) {
                                Text(
                                    text = secondaryEndpoint,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = onCopyPayload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("lobby_qr_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(copyButtonLabel)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lobby_qr_dismiss_button")
            ) {
                Text("بستن")
            }
        }
    )
}
