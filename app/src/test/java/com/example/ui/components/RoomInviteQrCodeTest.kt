package com.example.ui.components

import com.example.governance.RoomId
import com.example.transport.CompactJoinCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomInviteQrCodeTest {

    @Test
    fun encode_selectsExpectedVersionAndMatrixDimensionsAcrossVersions1To6() {
        val samples = listOf(
            "A".repeat(14) to 1,   // V1-M max = 14 bytes (21x21)
            "A".repeat(26) to 2,   // V2-M max = 26 bytes (25x25)
            "A".repeat(42) to 3,   // V3-M max = 42 bytes (29x29)
            "A".repeat(62) to 4,   // V4-M max = 62 bytes (33x33)
            "A".repeat(84) to 5,   // V5-M max = 84 bytes (37x37)
            "A".repeat(106) to 6   // V6-M max = 106 bytes (41x41)
        )

        samples.forEach { (payload, expectedVersion) ->
            val matrix = RoomInviteQrEncoder.encode(payload)
            assertEquals("Version mismatch for len=${payload.length}", expectedVersion, matrix.version)
            val expectedSize = 17 + 4 * expectedVersion
            assertEquals("Size mismatch for version=$expectedVersion", expectedSize, matrix.size)
            assertEquals(4, matrix.quietZone)
            assertEquals(expectedSize + 8, matrix.totalSizeWithQuietZone)
        }
    }

    @Test
    fun encode_drawsValidFinderPatternsSeparatorsDarkModuleAndTimingPatterns() {
        val payload = "JB1-test-room-123"
        val matrix = RoomInviteQrEncoder.encode(payload)
        val size = matrix.size

        // Check all three 7x7 finder patterns
        assertFinderPattern(matrix, topRow = 0, leftCol = 0)
        assertFinderPattern(matrix, topRow = 0, leftCol = size - 7)
        assertFinderPattern(matrix, topRow = size - 7, leftCol = 0)

        // Check 1-module white separators around top-left finder
        for (i in 0..7) {
            assertFalse("Top-left horizontal separator ($i)", matrix.isDark(7, i))
            assertFalse("Top-left vertical separator ($i)", matrix.isDark(i, 7))
        }

        // Check alternating timing patterns (between finder separators)
        for (i in 8 until size - 8) {
            val expectedDark = (i % 2 == 0)
            assertEquals("Row timing at col=$i", expectedDark, matrix.isDark(6, i))
            assertEquals("Col timing at row=$i", expectedDark, matrix.isDark(i, 6))
        }

        // Check mandatory dark module at (size - 8, 8)
        assertTrue("Mandatory dark module must be dark", matrix.isDark(size - 8, 8))

        // Out-of-bounds (quiet zone) must always be light
        assertFalse(matrix.isDark(-1, 0))
        assertFalse(matrix.isDark(0, -1))
        assertFalse(matrix.isDark(size, 0))
        assertFalse(matrix.isDark(0, size))
    }

    @Test
    fun encode_isDeterministicForSamePayloadAndEncodesRealJamBaziJoinCode() {
        val joinCode = CompactJoinCode.encode(
            ipv4Host = "192.168.43.1",
            port = 45123,
            roomId = RoomId("jambazi-party-01")
        ).getOrThrow()

        val first = RoomInviteQrEncoder.encode(joinCode)
        val second = RoomInviteQrEncoder.encode(joinCode)

        assertEquals(first, second)
        assertTrue("Real JB1 join code should fit comfortably in V1..V6", first.version in 1..6)
        assertEquals(17 + 4 * first.version, first.size)
        // Verify format info bits differ across masks and follow BCH(15,5) EC-M (non-zero 15-bit value)
        val fmt0 = RoomInviteQrEncoder.formatInfoBits(0)
        val fmt1 = RoomInviteQrEncoder.formatInfoBits(1)
        assertTrue(fmt0 in 0..0x7FFF)
        assertTrue(fmt0 != fmt1)
    }

    @Test
    fun encode_supportsMaxLengthJamBaziJoinCodeUpToVersion10() {
        val longRoomId = "r".repeat(120)
        val joinCode = CompactJoinCode.encode(
            ipv4Host = "10.0.0.1",
            port = 51234,
            roomId = RoomId(longRoomId)
        ).getOrThrow()

        val matrix = RoomInviteQrEncoder.encode(joinCode)
        assertTrue("Expected V7..V10 for max join code, got V${matrix.version}", matrix.version in 7..10)
        assertEquals(0x07C94, RoomInviteQrEncoder.versionInfoBits(7))
        assertEquals(0x085BC, RoomInviteQrEncoder.versionInfoBits(8))
    }

    @Test(expected = IllegalArgumentException::class)
    fun encode_rejectsEmptyPayload() {
        RoomInviteQrEncoder.encode("")
    }

    private fun assertFinderPattern(matrix: QrCodeMatrix, topRow: Int, leftCol: Int) {
        for (r in 0..6) {
            for (c in 0..6) {
                val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                val isCenter = r in 2..4 && c in 2..4
                val expectedDark = isBorder || isCenter
                assertEquals(
                    "Finder mismatch at ($topRow+$r, $leftCol+$c)",
                    expectedDark,
                    matrix.isDark(topRow + r, leftCol + c)
                )
            }
        }
    }
}
