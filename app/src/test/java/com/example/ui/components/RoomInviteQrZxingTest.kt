package com.example.ui.components

import com.example.governance.RoomId
import com.example.transport.CompactJoinCode
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Independent third-party decoder verification using ZXing (test-only dependency).
 * Production QR generation in [RoomInviteQrEncoder] remains zero-dependency.
 */
class RoomInviteQrZxingTest {

    @Test
    fun zxingDecodesCompactJoinCodesExactEquality() {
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

        listOf(shortCode, maxCode).forEach { expected ->
            val decoded = decodeWithZxing(RoomInviteQrEncoder.encode(expected))
            assertEquals(expected, decoded)
            assertArrayEquals(
                expected.toByteArray(Charsets.UTF_8),
                decoded.toByteArray(Charsets.UTF_8)
            )
        }
    }

    @Test
    fun zxingDecodesPersianUtf8PayloadsExactEquality() {
        val samples = listOf(
            "سلام جمع‌بازی!",
            "اتاق دورهمی شبانه جمع‌بازی ۱۴۰۴ — میز بازی مافیا و جاسوس",
            "کد دعوت ویژه دوستان نزدیک: بازی منچ، حکم، اونو، هفت خبیث و چهاربرگ در شبکه محلی بدون نیاز به اینترنت"
        )

        samples.forEach { expected ->
            val decoded = decodeWithZxing(RoomInviteQrEncoder.encode(expected))
            assertEquals(expected, decoded)
            assertArrayEquals(
                expected.toByteArray(Charsets.UTF_8),
                decoded.toByteArray(Charsets.UTF_8)
            )
        }
    }

    @Test
    fun zxingDecodesDirectLanEndpointsExactEquality() {
        val endpoints = listOf(
            RoomInviteQrPayload.DirectEndpoint(
                host = "192.168.1.42",
                port = 45999,
                roomId = "room-lan-2026"
            ),
            RoomInviteQrPayload.DirectEndpoint(
                host = "172.16.0.5",
                port = 8080,
                roomId = null
            )
        )

        endpoints.forEach { endpoint ->
            val expected = endpoint.qrString
            val decoded = decodeWithZxing(RoomInviteQrEncoder.encode(expected))
            assertEquals(expected, decoded)
            assertArrayEquals(
                expected.toByteArray(Charsets.UTF_8),
                decoded.toByteArray(Charsets.UTF_8)
            )
            assertEquals(endpoint, RoomInviteQrPayload.parse(decoded))
        }
    }

    private fun decodeWithZxing(matrix: QrCodeMatrix): String {
        val scale = 4
        val totalModules = matrix.totalSizeWithQuietZone
        val width = totalModules * scale
        val height = totalModules * scale
        val pixels = IntArray(width * height) { 0xFFFFFFFF.toInt() }
        val qz = matrix.quietZone

        for (r in 0 until matrix.size) {
            for (c in 0 until matrix.size) {
                if (matrix.isDark(r, c)) {
                    val startY = (qz + r) * scale
                    val startX = (qz + c) * scale
                    for (dy in 0 until scale) {
                        val rowOffset = (startY + dy) * width
                        for (dx in 0 until scale) {
                            pixels[rowOffset + startX + dx] = 0xFF000000.toInt()
                        }
                    }
                }
            }
        }

        val source: LuminanceSource = RGBLuminanceSource(width, height, pixels)
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.CHARACTER_SET to "UTF-8",
            DecodeHintType.PURE_BARCODE to true
        )
        return QRCodeReader().decode(bitmap, hints).text
    }
}
