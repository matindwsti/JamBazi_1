package com.example.ui.components

import com.example.governance.RoomId
import com.example.transport.CompactJoinCode
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Independent, zero-dependency ISO/IEC 18004 QR matrix reference decoder test suite.
 *
 * Strictly does NOT invoke any internal helper of [RoomInviteQrEncoder]; it consumes only
 * the rendered boolean grid (including quiet zone) and independently validates:
 * - Quiet zone margin, finder patterns, separators, timing patterns, dark module
 * - Both 15-bit format info copies with BCH(15,5), EC Level M (00), and mask ID (0..7)
 * - Both 18-bit version info copies with BCH(18,6) for versions 7..10
 * - Zigzag unmasking, ISO/IEC 18004 Table 9 de-interleaving, and GF(256) RS syndromes == 0
 * - Byte-mode (0100) decoding back to exact UTF-8 payloads (including Persian)
 */
class RoomInviteQrIndependentDecoderTest {

    @Test
    fun decode_allSupportedVersions1To10_atMinAndMaxByteCapacities() {
        // ISO/IEC 18004 Table 7 byte-mode capacities for EC Level M (versions 1..10)
        val versionBounds = listOf(
            Triple(1, 1, 14),
            Triple(2, 15, 26),
            Triple(3, 27, 42),
            Triple(4, 43, 62),
            Triple(5, 63, 84),
            Triple(6, 85, 106),
            Triple(7, 107, 122),
            Triple(8, 123, 152),
            Triple(9, 153, 180),
            Triple(10, 181, 213)
        )
        val alphabet = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz-._~"

        for ((expectedVersion, minBytes, maxBytes) in versionBounds) {
            for (len in listOf(minBytes, maxBytes)) {
                val payload = buildString(len) {
                    repeat(len) { idx -> append(alphabet[(idx * 7 + expectedVersion) % alphabet.length]) }
                }
                val matrix = RoomInviteQrEncoder.encode(payload)
                assertEquals("Encoder version mismatch for len=$len", expectedVersion, matrix.version)

                val decoded = IsoQrReferenceDecoder.decode(renderWithQuietZone(matrix))
                assertEquals("Version mismatch from decoder for len=$len", expectedVersion, decoded.version)
                assertEquals("EC level must be M (00)", 0, decoded.ecLevelBits)
                assertTrue("Mask must be 0..7", decoded.mask in 0..7)
                assertEquals("Payload mismatch for V$expectedVersion len=$len", payload, decoded.text)
            }
        }
    }

    @Test
    fun decode_realCompactJoinCodesAndDirectEndpointUrisRoundTrip() {
        val shortCode = CompactJoinCode.encode(
            ipv4Host = "192.168.43.1",
            port = 45123,
            roomId = RoomId("jambazi-party-01")
        ).getOrThrow()
        val maxCode = CompactJoinCode.encode(
            ipv4Host = "10.0.0.1",
            port = 65535,
            roomId = RoomId("r".repeat(120))
        ).getOrThrow()

        val directWithRoom = RoomInviteQrPayload.DirectEndpoint(
            host = "192.168.1.42",
            port = 45999,
            roomId = "room-lan-2026"
        )
        val directBare = RoomInviteQrPayload.DirectEndpoint(
            host = "172.16.0.5",
            port = 8080,
            roomId = null
        )

        val payloads = listOf(
            RoomInviteQrPayload.CompactCode(shortCode),
            RoomInviteQrPayload.CompactCode(maxCode),
            directWithRoom,
            directBare
        )

        for (item in payloads) {
            val matrix = RoomInviteQrEncoder.encode(item.qrString)
            val decoded = IsoQrReferenceDecoder.decode(renderWithQuietZone(matrix))
            assertEquals(item.qrString, decoded.text)
            assertEquals(item, RoomInviteQrPayload.parse(decoded.text))
        }
    }

    @Test
    fun decode_multiBytePersianUtf8PayloadsAcrossVersions() {
        val samples = listOf(
            "سلام جمع‌بازی!",
            "اتاق دورهمی شبانه جمع‌بازی ۱۴۰۴ — میز بازی مافیا و جاسوس",
            "کد دعوت ویژه دوستان نزدیک: بازی منچ، حکم، اونو، هفت خبیث و چهاربرگ در شبکه محلی بدون نیاز به اینترنت"
        )

        for (text in samples) {
            val matrix = RoomInviteQrEncoder.encode(text)
            val decoded = IsoQrReferenceDecoder.decode(renderWithQuietZone(matrix))
            assertEquals("Persian UTF-8 round-trip failed for len=${text.toByteArray(Charsets.UTF_8).size}B", text, decoded.text)
        }
    }

    @Test
    fun decode_singleFlippedDataModule_triggersNonZeroReedSolomonSyndrome() {
        val payload = "JB1-corruption-check-room-42"
        val matrix = RoomInviteQrEncoder.encode(payload)
        val bitmap = renderWithQuietZone(matrix)
        val qz = matrix.quietZone
        val size = matrix.size

        // Flip a module in the bottom-right data region (guaranteed non-function module).
        val targetRow = qz + size - 1
        val targetCol = qz + size - 1
        bitmap[targetRow][targetCol] = !bitmap[targetRow][targetCol]

        try {
            IsoQrReferenceDecoder.decode(bitmap)
            fail("Expected decoder to reject corrupted data module via Reed-Solomon syndrome check")
        } catch (ex: AssertionError) {
            val msg = ex.message.orEmpty()
            assertTrue(
                "Expected non-zero RS syndrome failure, got: $msg",
                msg.contains("syndrome", ignoreCase = true)
            )
        }
    }

    @Test
    fun decode_flippedFormatBit_failsIntegrityCheck() {
        val payload = "jambazi://join?host=192.168.43.1&port=45123&room=fmt-check"
        val matrix = RoomInviteQrEncoder.encode(payload)
        val bitmap = renderWithQuietZone(matrix)
        val qz = matrix.quietZone

        // Flip one bit in top-left format strip copy only (row 8, col 0).
        bitmap[qz + 8][qz + 0] = !bitmap[qz + 8][qz + 0]

        try {
            IsoQrReferenceDecoder.decode(bitmap)
            fail("Expected decoder to reject corrupted format information strip")
        } catch (ex: AssertionError) {
            assertTrue(
                "Expected format info error, got: ${ex.message}",
                ex.message.orEmpty().contains("format", ignoreCase = true)
            )
        }
    }

    @Test
    fun payloadParser_separatesCompactCodeAndDirectEndpointAndRejectsInvalidInputs() {
        val validCode = CompactJoinCode.encode("192.168.43.1", 45123, RoomId("alpha-room")).getOrThrow()
        assertEquals(RoomInviteQrPayload.CompactCode(validCode), RoomInviteQrPayload.parse("  $validCode  "))

        val directUri = "jambazi://join?host=192.168.43.1&port=45123&room=alpha%20room"
        val parsedUri = RoomInviteQrPayload.parse(directUri)
        assertEquals(
            RoomInviteQrPayload.DirectEndpoint("192.168.43.1", 45123, "alpha room"),
            parsedUri
        )
        assertEquals("192.168.43.1:45123/alpha room", parsedUri?.toJoinAddressOrCode())

        val bareHostPort = RoomInviteQrPayload.parse("192.168.43.1:45123")
        assertEquals(
            RoomInviteQrPayload.DirectEndpoint("192.168.43.1", 45123, null),
            bareHostPort
        )
        assertEquals("192.168.43.1:45123", bareHostPort?.toJoinAddressOrCode())

        // Resolve prefers valid CompactCode over DirectEndpoint, falls back cleanly, and returns null when neither is valid.
        assertEquals(
            RoomInviteQrPayload.CompactCode(validCode),
            RoomInviteQrPayload.resolve(validCode, "192.168.43.1", 45123, "alpha-room")
        )
        assertEquals(
            RoomInviteQrPayload.DirectEndpoint("192.168.43.1", 45123, "alpha-room"),
            RoomInviteQrPayload.resolve(null, "192.168.43.1", 45123, "alpha-room")
        )
        assertNull(RoomInviteQrPayload.resolve("   ", "not-an-ip", 0, "alpha-room"))
        assertNull(RoomInviteQrPayload.resolve(null, null, null, "alpha-room"))

        // Reject malformed inputs
        listOf(
            "",
            "   ",
            "JB1-!!!invalid!!!",
            "jambazi://join?host=999.1.1.1&port=45123",
            "jambazi://join?host=192.168.1.1&port=0",
            "jambazi://join?host=192.168.1.1&port=70000",
            "jambazi://join?host=192.168.1.1&port=45123#frag",
            "jambazi://join?host=192.168.1.1&host=10.0.0.1&port=45123",
            "jambazi://other?host=192.168.1.1&port=45123",
            "http://192.168.1.1:45123"
        ).forEach { bad ->
            assertNull("Expected parse to reject '$bad'", RoomInviteQrPayload.parse(bad))
        }
        assertNotNull(RoomInviteQrPayload.parse("192.168.43.1:45123/room-1"))
    }

    private fun renderWithQuietZone(matrix: QrCodeMatrix): Array<BooleanArray> {
        val total = matrix.totalSizeWithQuietZone
        val qz = matrix.quietZone
        val out = Array(total) { BooleanArray(total) }
        for (r in 0 until matrix.size) {
            for (c in 0 until matrix.size) {
                out[qz + r][qz + c] = matrix.modules[r][c]
            }
        }
        return out
    }
}

/**
 * Independent reference decoder for ISO/IEC 18004 QR symbols (Byte mode, EC Level M, V1..V10).
 */
private object IsoQrReferenceDecoder {

    data class DecodedQr(
        val version: Int,
        val ecLevelBits: Int,
        val mask: Int,
        val text: String
    )

    private data class BlockSpec(
        val version: Int,
        val ecPerBlock: Int,
        val g1Blocks: Int,
        val g1DataBytes: Int,
        val g2Blocks: Int,
        val g2DataBytes: Int,
        val alignmentCenters: IntArray
    )

    // Independent ISO/IEC 18004 Table 9 & Table E.1 reference table for EC Level M (V1..V10)
    private val TABLE_M = mapOf(
        1 to BlockSpec(1, 10, 1, 16, 0, 0, intArrayOf()),
        2 to BlockSpec(2, 16, 1, 28, 0, 0, intArrayOf(6, 18)),
        3 to BlockSpec(3, 26, 1, 44, 0, 0, intArrayOf(6, 22)),
        4 to BlockSpec(4, 18, 2, 32, 0, 0, intArrayOf(6, 26)),
        5 to BlockSpec(5, 24, 2, 43, 0, 0, intArrayOf(6, 30)),
        6 to BlockSpec(6, 16, 4, 27, 0, 0, intArrayOf(6, 34)),
        7 to BlockSpec(7, 18, 4, 31, 0, 0, intArrayOf(6, 22, 38)),
        8 to BlockSpec(8, 22, 2, 38, 2, 39, intArrayOf(6, 24, 42)),
        9 to BlockSpec(9, 22, 3, 36, 2, 37, intArrayOf(6, 26, 46)),
        10 to BlockSpec(10, 26, 4, 43, 1, 44, intArrayOf(6, 28, 50))
    )

    // GF(256) with primitive polynomial x^8 + x^4 + x^3 + x^2 + 1 (0x11D)
    private val expTable = IntArray(512)
    private val logTable = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            expTable[i] = x
            logTable[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) expTable[i] = expTable[i - 255]
    }

    fun decode(bitmap: Array<BooleanArray>): DecodedQr {
        val core = stripAndVerifyQuietZone(bitmap)
        val size = core.size
        assertTrue("QR core size must be 17 + 4*v for v in 1..10, got $size", (size - 17) % 4 == 0)
        val version = (size - 17) / 4
        assertTrue("Unsupported QR version: $version", version in 1..10)
        val spec = TABLE_M.getValue(version)

        verifyStructuralPatterns(core, spec)

        val (ecLevelBits, mask) = readAndVerifyFormatInfo(core)
        assertEquals("Decoded EC level must be M (0b00)", 0, ecLevelBits)
        assertTrue("Mask must be 0..7, got $mask", mask in 0..7)

        if (version >= 7) {
            verifyVersionInfo(core, version)
        }

        val functionMask = buildFunctionModuleMask(size, spec)
        val rawCodewords = readAndUnmaskCodewords(core, functionMask, mask)
        val dataBytes = deinterleaveAndVerifySyndromes(rawCodewords, spec)
        val text = decodeByteModeUtf8(dataBytes, version)

        return DecodedQr(
            version = version,
            ecLevelBits = ecLevelBits,
            mask = mask,
            text = text
        )
    }

    private fun stripAndVerifyQuietZone(bitmap: Array<BooleanArray>): Array<BooleanArray> {
        val h = bitmap.size
        assertTrue("Empty bitmap", h > 0)
        val w = bitmap[0].size
        assertEquals("QR bitmap must be square", h, w)
        var minR = h
        var maxR = -1
        var minC = w
        var maxC = -1
        for (r in 0 until h) {
            assertEquals("Ragged row $r", w, bitmap[r].size)
            for (c in 0 until w) {
                if (bitmap[r][c]) {
                    if (r < minR) minR = r
                    if (r > maxR) maxR = r
                    if (c < minC) minC = c
                    if (c > maxC) maxC = c
                }
            }
        }
        assertTrue("Bitmap contains no dark modules", maxR >= minR && maxC >= minC)
        val rightMargin = w - 1 - maxC
        val bottomMargin = h - 1 - maxR
        assertTrue("Top quiet zone must be >= 4, got $minR", minR >= 4)
        assertTrue("Left quiet zone must be >= 4, got $minC", minC >= 4)
        assertTrue("Right quiet zone must be >= 4, got $rightMargin", rightMargin >= 4)
        assertTrue("Bottom quiet zone must be >= 4, got $bottomMargin", bottomMargin >= 4)
        val coreH = maxR - minR + 1
        val coreW = maxC - minC + 1
        assertEquals("QR core region must be square ($coreH x $coreW)", coreH, coreW)
        return Array(coreH) { r -> BooleanArray(coreW) { c -> bitmap[minR + r][minC + c] } }
    }

    private fun verifyStructuralPatterns(core: Array<BooleanArray>, spec: BlockSpec) {
        val size = core.size
        checkFinder(core, 0, 0)
        checkFinder(core, 0, size - 7)
        checkFinder(core, size - 7, 0)

        // 1-module white separators around all 3 finders
        for (i in 0..7) {
            assertEquals("TL horiz sep ($i)", false, core[7][i])
            assertEquals("TL vert sep ($i)", false, core[i][7])
            assertEquals("TR horiz sep ($i)", false, core[7][size - 8 + i])
            assertEquals("TR vert sep ($i)", false, core[i][size - 8])
            assertEquals("BL horiz sep ($i)", false, core[size - 8][i])
            assertEquals("BL vert sep ($i)", false, core[size - 8 + i][7])
        }

        // Timing patterns along row 6 and col 6
        for (i in 8 until size - 8) {
            val expectedDark = i % 2 == 0
            assertEquals("Row timing mismatch at col=$i", expectedDark, core[6][i])
            assertEquals("Col timing mismatch at row=$i", expectedDark, core[i][6])
        }

        // Alignment patterns (5x5)
        val centers = spec.alignmentCenters
        for (i in centers.indices) {
            for (j in centers.indices) {
                if ((i == 0 && j == 0) ||
                    (i == 0 && j == centers.lastIndex) ||
                    (i == centers.lastIndex && j == 0)
                ) continue
                val cr = centers[i]
                val cc = centers[j]
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val expectedDark = maxOf(abs(dr), abs(dc)) != 1
                        assertEquals(
                            "Alignment pattern mismatch at ($cr+$dr, $cc+$dc)",
                            expectedDark,
                            core[cr + dr][cc + dc]
                        )
                    }
                }
            }
        }

        // Mandatory dark module at (size - 8, 8)
        assertTrue("Mandatory dark module at (${size - 8}, 8) must be dark", core[size - 8][8])
    }

    private fun checkFinder(core: Array<BooleanArray>, top: Int, left: Int) {
        for (r in 0..6) {
            for (c in 0..6) {
                val border = r == 0 || r == 6 || c == 0 || c == 6
                val inner = r in 2..4 && c in 2..4
                assertEquals(
                    "Finder mismatch at ($top+$r, $left+$c)",
                    border || inner,
                    core[top + r][left + c]
                )
            }
        }
    }

    private fun readAndVerifyFormatInfo(core: Array<BooleanArray>): Pair<Int, Int> {
        val size = core.size
        var copy1 = 0
        for (i in 0..5) copy1 = (copy1 shl 1) or if (core[8][i]) 1 else 0
        copy1 = (copy1 shl 1) or if (core[8][7]) 1 else 0
        copy1 = (copy1 shl 1) or if (core[8][8]) 1 else 0
        copy1 = (copy1 shl 1) or if (core[7][8]) 1 else 0
        for (i in 5 downTo 0) copy1 = (copy1 shl 1) or if (core[i][8]) 1 else 0

        var copy2 = 0
        for (i in 0..6) copy2 = (copy2 shl 1) or if (core[size - 1 - i][8]) 1 else 0
        for (i in 0..7) copy2 = (copy2 shl 1) or if (core[8][size - 8 + i]) 1 else 0

        assertEquals("Format info copies do not match (copy1=$copy1, copy2=$copy2)", copy1, copy2)
        val unmasked = copy1 xor 0x5412
        val bchRem = bchRemainder(unmasked, generator = 0x537, degree = 10)
        assertEquals("Format info BCH(15,5) remainder must be 0", 0, bchRem)

        val ecBits = (unmasked ushr 13) and 0x3
        val mask = (unmasked ushr 10) and 0x7
        return ecBits to mask
    }

    private fun verifyVersionInfo(core: Array<BooleanArray>, expectedVersion: Int) {
        val size = core.size
        var bottomLeft = 0
        var topRight = 0
        for (i in 0 until 18) {
            val a = size - 11 + (i % 3)
            val b = i / 3
            if (core[a][b]) bottomLeft = bottomLeft or (1 shl i)
            if (core[b][a]) topRight = topRight or (1 shl i)
        }
        assertEquals("Version info blocks do not match", bottomLeft, topRight)
        val rem = bchRemainder(bottomLeft, generator = 0x1F25, degree = 12)
        assertEquals("Version info BCH(18,6) remainder must be 0", 0, rem)
        assertEquals("Decoded version mismatch", expectedVersion, bottomLeft ushr 12)
    }

    private fun bchRemainder(value: Int, generator: Int, degree: Int): Int {
        var poly = value
        val topBit = 1 shl (degree + 5) // Safe upper bound covering both 15-bit and 18-bit BCH
        var bit = Integer.highestOneBit(poly)
        val genTop = Integer.highestOneBit(generator)
        while (bit >= genTop && bit > 0 && bit <= topBit) {
            val shift = Integer.numberOfTrailingZeros(bit) - Integer.numberOfTrailingZeros(genTop)
            poly = poly xor (generator shl shift)
            bit = Integer.highestOneBit(poly)
        }
        return poly
    }

    private fun buildFunctionModuleMask(size: Int, spec: BlockSpec): Array<BooleanArray> {
        val mask = Array(size) { BooleanArray(size) }

        // Finders + separators + format strips
        for (r in 0..8) {
            for (c in 0..8) mask[r][c] = true
            for (c in size - 8 until size) mask[r][c] = true
        }
        for (r in size - 8 until size) {
            for (c in 0..8) mask[r][c] = true
        }

        // Timing patterns
        for (i in 0 until size) {
            mask[6][i] = true
            mask[i][6] = true
        }

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (i in centers.indices) {
            for (j in centers.indices) {
                if ((i == 0 && j == 0) ||
                    (i == 0 && j == centers.lastIndex) ||
                    (i == centers.lastIndex && j == 0)
                ) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        mask[centers[i] + dr][centers[j] + dc] = true
                    }
                }
            }
        }

        // Version info blocks for v >= 7
        if (spec.version >= 7) {
            for (i in 0 until 6) {
                for (j in 0 until 3) {
                    mask[i][size - 11 + j] = true
                    mask[size - 11 + j][i] = true
                }
            }
        }

        return mask
    }

    private fun readAndUnmaskCodewords(
        core: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        maskId: Int
    ): ByteArray {
        val size = core.size
        val bits = ArrayList<Int>(size * size)
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            val upward = ((right + 1) and 2) == 0
            for (step in 0 until size) {
                val r = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val c = right - dx
                    if (!isFunction[r][c]) {
                        val rawBit = if (core[r][c]) 1 else 0
                        val unmasked = if (maskCondition(maskId, r, c)) rawBit xor 1 else rawBit
                        bits.add(unmasked)
                    }
                }
            }
            right -= 2
        }
        val numCodewords = bits.size / 8
        val out = ByteArray(numCodewords)
        for (i in 0 until numCodewords) {
            var byteVal = 0
            for (b in 0..7) {
                byteVal = (byteVal shl 1) or bits[i * 8 + b]
            }
            out[i] = byteVal.toByte()
        }
        return out
    }

    private fun maskCondition(maskId: Int, r: Int, c: Int): Boolean = when (maskId) {
        0 -> (r + c) % 2 == 0
        1 -> r % 2 == 0
        2 -> c % 3 == 0
        3 -> (r + c) % 3 == 0
        4 -> ((r / 2) + (c / 3)) % 2 == 0
        5 -> ((r * c) % 2) + ((r * c) % 3) == 0
        6 -> (((r * c) % 2) + ((r * c) % 3)) % 2 == 0
        7 -> (((r + c) % 2) + ((r * c) % 3)) % 2 == 0
        else -> throw AssertionError("Invalid mask id: $maskId")
    }

    private fun deinterleaveAndVerifySyndromes(raw: ByteArray, spec: BlockSpec): ByteArray {
        val totalBlocks = spec.g1Blocks + spec.g2Blocks
        val totalData = spec.g1Blocks * spec.g1DataBytes + spec.g2Blocks * spec.g2DataBytes
        val totalExpected = totalData + totalBlocks * spec.ecPerBlock
        assertEquals("Total codeword count mismatch for V${spec.version}-M", totalExpected, raw.size)

        val dataBlocks = Array(totalBlocks) { idx ->
            val len = if (idx < spec.g1Blocks) spec.g1DataBytes else spec.g2DataBytes
            ByteArray(len)
        }
        val ecBlocks = Array(totalBlocks) { ByteArray(spec.ecPerBlock) }

        var cursor = 0
        val maxDataLen = maxOf(spec.g1DataBytes, spec.g2DataBytes)
        for (bytePos in 0 until maxDataLen) {
            for (b in 0 until totalBlocks) {
                if (bytePos < dataBlocks[b].size) {
                    dataBlocks[b][bytePos] = raw[cursor++]
                }
            }
        }
        for (ecPos in 0 until spec.ecPerBlock) {
            for (b in 0 until totalBlocks) {
                ecBlocks[b][ecPos] = raw[cursor++]
            }
        }

        // Evaluate Reed-Solomon syndromes S_i = eval(block, alpha^i) == 0 for every block
        for (b in 0 until totalBlocks) {
            val fullBlock = ByteArray(dataBlocks[b].size + ecBlocks[b].size)
            System.arraycopy(dataBlocks[b], 0, fullBlock, 0, dataBlocks[b].size)
            System.arraycopy(ecBlocks[b], 0, fullBlock, dataBlocks[b].size, ecBlocks[b].size)
            for (i in 0 until spec.ecPerBlock) {
                val syndrome = evalPolynomial(fullBlock, expTable[i])
                assertEquals(
                    "Non-zero Reed-Solomon syndrome S_$i in V${spec.version}-M block $b: $syndrome",
                    0,
                    syndrome
                )
            }
        }

        val combinedData = ByteArray(totalData)
        var outOffset = 0
        for (block in dataBlocks) {
            System.arraycopy(block, 0, combinedData, outOffset, block.size)
            outOffset += block.size
        }
        return combinedData
    }

    private fun evalPolynomial(coeffs: ByteArray, x: Int): Int {
        var acc = 0
        for (b in coeffs) {
            acc = gfMul(acc, x) xor (b.toInt() and 0xFF)
        }
        return acc
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return expTable[logTable[a] + logTable[b]]
    }

    private fun decodeByteModeUtf8(data: ByteArray, version: Int): String {
        val reader = BitReader(data)
        val mode = reader.readBits(4)
        assertEquals("Expected Byte mode indicator (0b0100)", 0b0100, mode)
        val countBits = if (version <= 9) 8 else 16
        val byteCount = reader.readBits(countBits)
        val payload = ByteArray(byteCount) { reader.readBits(8).toByte() }
        return String(payload, Charsets.UTF_8)
    }

    private class BitReader(private val bytes: ByteArray) {
        private var bitOffset = 0

        fun readBits(count: Int): Int {
            var out = 0
            repeat(count) {
                val byteIdx = bitOffset ushr 3
                val shift = 7 - (bitOffset and 7)
                val bit = (bytes[byteIdx].toInt() ushr shift) and 1
                out = (out shl 1) or bit
                bitOffset++
            }
            return out
        }
    }
}
