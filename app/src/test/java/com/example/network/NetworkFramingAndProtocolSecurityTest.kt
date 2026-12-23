package com.example.network

import com.example.game.core.GameBinaryReader
import com.example.governance.RoomId
import com.example.raft.model.PayloadEnvelopeCodec
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.raft.model.RaftMessage
import com.example.raft.model.RaftNodeId
import com.example.raft.model.VersionedPayloadEnvelope
import com.example.security.FrameParseResult
import com.example.security.RaftRpcBinaryCodec
import com.example.security.SecureFrameCodec
import com.example.session.EncryptedSessionMessage
import com.example.session.EncryptedSessionMessageCodec
import com.example.session.PeerDirectoryEntry
import com.example.security.PeerId
import com.example.transport.CompactJoinCode
import com.example.transport.FrameStreamException
import com.example.transport.LanDiscoveryPacketCodec
import com.example.transport.LengthPrefixedFrameStream
import com.example.transport.RoomAdvertisement
import com.example.transport.TransportWirePacket
import com.example.transport.TransportWirePacketCodec
import com.example.ui.components.RoomInviteQrPayload
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Pure-JVM regression suite for transport framing, wire codecs, payload bounds,
 * malformed UTF-8 rejection, and OOM/IOOBE resilience across malformed/hostile inputs.
 */
class NetworkFramingAndProtocolSecurityTest {

    @Test
    fun lengthPrefixedFrameStream_rejectsInvalidMagic_negative_zero_oversized_andTruncated() {
        // Invalid magic
        expectFrameError(FrameStreamException.Kind.INVALID_MAGIC) {
            LengthPrefixedFrameStream.readFrameOrNull(
                ByteArrayInputStream(byteArrayOf(0, 1, 2, 3, 0, 0, 0, 4, 1, 2, 3, 4))
            )
        }

        // Zero length
        expectFrameError(FrameStreamException.Kind.NON_POSITIVE_LENGTH) {
            LengthPrefixedFrameStream.readFrameOrNull(
                ByteArrayInputStream(headerBytes(0x4A424657, 0))
            )
        }

        // Negative / Int.MIN_VALUE length (must fail before allocation)
        expectFrameError(FrameStreamException.Kind.NON_POSITIVE_LENGTH) {
            LengthPrefixedFrameStream.readFrameOrNull(
                ByteArrayInputStream(headerBytes(0x4A424657, Int.MIN_VALUE))
            )
        }

        // Int.MAX_VALUE / oversized length (must fail before allocation — no OOM!)
        expectFrameError(FrameStreamException.Kind.OVERSIZED_FRAME) {
            LengthPrefixedFrameStream.readFrameOrNull(
                ByteArrayInputStream(headerBytes(0x4A424657, Int.MAX_VALUE))
            )
        }

        // Truncated header
        expectFrameError(FrameStreamException.Kind.TRUNCATED_STREAM) {
            LengthPrefixedFrameStream.readFrameOrNull(
                ByteArrayInputStream(byteArrayOf(0x4A, 0x42, 0x46))
            )
        }

        // Truncated payload
        expectFrameError(FrameStreamException.Kind.TRUNCATED_STREAM) {
            LengthPrefixedFrameStream.readFrameOrNull(
                ByteArrayInputStream(headerBytes(0x4A424657, 32) + byteArrayOf(1, 2, 3))
            )
        }

        // Valid round-trip stays 100% compatible
        val out = ByteArrayOutputStream()
        val payload = byteArrayOf(10, 20, 30, 40)
        LengthPrefixedFrameStream.writeFrame(out, payload)
        val decoded = LengthPrefixedFrameStream.readFrameOrNull(ByteArrayInputStream(out.toByteArray()))
        assertNotNull(decoded)
        assertTrue(payload.contentEquals(decoded))
        assertNull(LengthPrefixedFrameStream.readFrameOrNull(ByteArrayInputStream(ByteArray(0))))
    }

    @Test
    fun transportWirePacketCodec_rejectsMalformed_trailingGarbage_oversizedLengths_andInvalidUtf8() {
        val validKeepAlive = TransportWirePacketCodec.encode(TransportWirePacket.KeepAlive)
        assertEquals(TransportWirePacket.KeepAlive, TransportWirePacketCodec.decode(validKeepAlive).getOrThrow())

        // Trailing garbage byte
        assertTrue(TransportWirePacketCodec.decode(validKeepAlive + byteArrayOf(0x7F)).isFailure)

        // Unknown packet type
        val badType = validKeepAlive.copyOf().also { it[6] = 0x55 }
        assertTrue(TransportWirePacketCodec.decode(badType).isFailure)

        // Huge UTF-8 length inside ClientHello (must fail cleanly without OOM/large alloc)
        val hostileHello = buildBytes {
            writeInt(0x4A425457) // JBTW
            writeShort(1)
            writeByte(1) // CLIENT_HELLO
            writeShort(1)
            writeInt(Int.MAX_VALUE)
        }
        assertTrue(TransportWirePacketCodec.decode(hostileHello).isFailure)

        // Invalid UTF-8 bytes in roomId field
        val badUtf8Hello = buildBytes {
            writeInt(0x4A425457)
            writeShort(1)
            writeByte(1)
            writeShort(1)
            writeInt(2)
            write(byteArrayOf(0xFF.toByte(), 0xFE.toByte()))
        }
        assertTrue(TransportWirePacketCodec.decode(badUtf8Hello).isFailure)
    }

    @Test
    fun raftRpcBinaryCodec_rejectsAmplifiedLengths_hugeEntryCounts_trailingBytes_andBadUtf8() {
        // Valid round-trip check
        val validMsg = RaftMessage.PreVoteRequest(
            term = 3L,
            candidateId = RaftNodeId("node-1"),
            lastLogIndex = 10L,
            lastLogTerm = 2L
        )
        val validBytes = RaftRpcBinaryCodec.encode(validMsg)
        assertEquals(validMsg, RaftRpcBinaryCodec.decode(validBytes))

        // Trailing garbage
        expectCodecError { RaftRpcBinaryCodec.decode(validBytes + byteArrayOf(0x01)) }

        // Hostile 1 MiB string length in a tiny 19-byte packet (no amplification before rejection)
        val hostileString = buildBytes {
            write("JBR1".toByteArray(Charsets.US_ASCII))
            writeShort(1)
            writeByte(1) // OP_PRE_VOTE_REQ
            writeLong(1L)
            writeInt(1_048_576) // claimed 1 MiB UTF-8
        }
        expectCodecError { RaftRpcBinaryCodec.decode(hostileString) }

        // Huge AppendEntries entry count on a tiny packet
        val hostileAppend = buildBytes {
            write("JBR1".toByteArray(Charsets.US_ASCII))
            writeShort(1)
            writeByte(5) // OP_APPEND_REQ
            writeLong(1L)
            writeInt(2); write("n1".toByteArray())
            writeLong(0L); writeLong(0L); writeLong(0L)
            writeInt(9_999)
        }
        expectCodecError { RaftRpcBinaryCodec.decode(hostileAppend) }

        // Malformed UTF-8 in candidateId
        val invalidUtf8 = buildBytes {
            write("JBR1".toByteArray(Charsets.US_ASCII))
            writeShort(1)
            writeByte(1)
            writeLong(1L)
            writeInt(2); write(byteArrayOf(0xC0.toByte(), 0xAF.toByte()))
            writeLong(0L); writeLong(0L)
        }
        expectCodecError { RaftRpcBinaryCodec.decode(invalidUtf8) }
    }

    @Test
    fun secureFrameCodec_and_payloadEnvelopeCodec_and_sessionWireCodec_failClosed() {
        // SecureFrameCodec: truncated & hostile UTF-8 & invalid length
        assertTrue(SecureFrameCodec.parseFrame(ByteArray(4)) is FrameParseResult.Invalid)
        val badJbs1 = buildBytes {
            write("JBS1".toByteArray(Charsets.US_ASCII))
            writeShort(1)
            writeByte(1)
            writeInt(2)
            write(byteArrayOf(0xFF.toByte(), 0xFF.toByte()))
            write(ByteArray(16))
        }
        assertTrue(SecureFrameCodec.parseFrame(badJbs1) is FrameParseResult.Invalid)

        // PayloadEnvelopeCodec: valid round-trip + trailing garbage + negative length
        val env = VersionedPayloadEnvelope.utf8Command("hello-raft")
        val envBytes = PayloadEnvelopeCodec.encode(env)
        assertEquals(env, PayloadEnvelopeCodec.decode(envBytes))
        assertTrue(PayloadEnvelopeCodec.decodeResult(envBytes + byteArrayOf(0)).isFailure)
        val badEnv = buildBytes {
            writeInt(0x4A424531) // JBE1
            writeInt(1)
            writeInt(-5)
            writeInt(0)
        }
        assertTrue(PayloadEnvelopeCodec.decodeResult(badEnv).isFailure)

        // EncryptedSessionMessageCodec: valid round-trip + hostile directory count + bad UTF-8
        val dirMsg = EncryptedSessionMessage.PeerDirectoryGossip(
            listOf(PeerDirectoryEntry(PeerId("peer-a"), "127.0.0.1", 45001))
        )
        val dirBytes = EncryptedSessionMessageCodec.encode(dirMsg)
        assertEquals(dirMsg, EncryptedSessionMessageCodec.decode(dirBytes).getOrThrow())
        assertTrue(EncryptedSessionMessageCodec.decode(dirBytes + byteArrayOf(9)).isFailure)

        val hostileDir = buildBytes {
            writeInt(0x4A42534D) // JBSM
            writeShort(1)
            writeByte(5) // TYPE_PEER_DIRECTORY
            writeInt(32) // max count, zero remaining bytes
        }
        assertTrue(EncryptedSessionMessageCodec.decode(hostileDir).isFailure)

        val badUtf8Jbsm = buildBytes {
            writeInt(0x4A42534D)
            writeShort(1)
            writeByte(4) // TYPE_CLIENT_ACTION
            writeInt(2)
            write(byteArrayOf(0xFF.toByte(), 0xFE.toByte()))
        }
        assertTrue(EncryptedSessionMessageCodec.decode(badUtf8Jbsm).isFailure)
    }

    @Test
    fun discovery_joinCode_qrPayload_and_gameBinaryReader_rejectHostileInputs() {
        // LanDiscoveryPacketCodec: valid round-trip + trailing + malformed UTF-8
        val ad = RoomAdvertisement(RoomId("room-1"), "اتاق تست", 45123, 1)
        val adBytes = LanDiscoveryPacketCodec.encode(ad)
        assertEquals(ad, LanDiscoveryPacketCodec.decode(adBytes).getOrThrow())
        assertTrue(LanDiscoveryPacketCodec.decode(adBytes + byteArrayOf(0x00)).isFailure)
        val badUtf8Beacon = buildBytes {
            writeInt(0x4A424431) // JBD1
            writeShort(1)
            writeShort(45123)
            writeInt(2); write(byteArrayOf(0xFF.toByte(), 0xFE.toByte()))
            writeInt(2); write(byteArrayOf(0x41, 0x42))
        }
        assertTrue(LanDiscoveryPacketCodec.decode(badUtf8Beacon).isFailure)

        // CompactJoinCode: valid round-trip + oversized input rejected before decoding
        val code = CompactJoinCode.encode("192.168.43.1", 45123, RoomId("room-test")).getOrThrow()
        assertEquals("192.168.43.1", CompactJoinCode.decode(code).getOrThrow().host)
        val oversizedCode = "JB1-" + "A".repeat(10_000)
        assertTrue(CompactJoinCode.decode(oversizedCode).isFailure)
        assertTrue(CompactJoinCode.decode("192.168.43.1:99999").isFailure)
        assertTrue(CompactJoinCode.decode("not-an-address").isFailure)

        // RoomInviteQrPayload: oversized & malformed URIs return null cleanly
        assertNull(RoomInviteQrPayload.parse("jambazi://join?host=192.168.1.1&port=45123&room=" + "a".repeat(600)))
        assertNull(RoomInviteQrPayload.parse("jambazi://join?host=192.168.1.1&port=45123&room=%ZZ"))
        assertNull(RoomInviteQrPayload.parse("http://evil.example/join?host=1.1.1.1&port=80"))
        assertNotNull(RoomInviteQrPayload.parse("jambazi://join?host=192.168.1.10&port=45123&room=r1"))

        // GameBinaryReader: oversized map count fails cleanly before allocating huge map
        val badMap = buildBytes { writeInt(64) }
        expectCodecError { GameBinaryReader(badMap).readStringMap(maxEntries = 64) }
        val negLen = buildBytes { writeInt(-1) }
        expectCodecError { GameBinaryReader(negLen).readBytes() }
        expectCodecError { GameBinaryReader(negLen).readString() }
    }

    private fun headerBytes(magic: Int, length: Int): ByteArray = buildBytes {
        writeInt(magic)
        writeInt(length)
    }

    private fun buildBytes(block: DataOutputStream.() -> Unit): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { it.block() }
        return baos.toByteArray()
    }

    private fun expectFrameError(expectedKind: FrameStreamException.Kind, block: () -> Unit) {
        try {
            block()
            fail("Expected FrameStreamException($expectedKind)")
        } catch (e: FrameStreamException) {
            assertEquals(expectedKind, e.kind)
        }
    }

    private fun expectCodecError(block: () -> Unit) {
        try {
            block()
            fail("Expected PayloadEnvelopeCodecException")
        } catch (_: PayloadEnvelopeCodecException) {
            // Expected
        }
    }
}
