package com.example.transport.relay

import com.example.transport.PeerEndpointAddress
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * خطای پروتکل قاب‌بندی باینری `JBRL` در لایه رله آنلاین بدون دانش (Zero-Knowledge).
 */
class RelayProtocolException(
    message: String,
    cause: Throwable? = null
) : IOException(message, cause)

/**
 * کدهای خطای استاندارد صادرشده توسط سرور رله `JamBaziRelayServer`.
 */
enum class RelayErrorCode(val wireCode: Byte) {
    ROOM_NOT_FOUND(1),
    ROOM_FULL(2),
    INVALID_ROOM_CODE(3),
    ROOM_ALREADY_EXISTS(4),
    UNAUTHORIZED(5),
    PROTOCOL_ERROR(6),
    SERVER_CAPACITY(7);

    companion object {
        fun fromWireCode(code: Byte): RelayErrorCode? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * ۱۲ پیام پروتکل رله آنلاین `JBRL` نسخه ۱.
 * سرور رله هرگز محتوای [RelayData.payload] را رمزگشایی یا تغییر نمی‌دهد؛
 * تمام امنیت `Ed25519 / X25519 / SAS / AEAD JBS1 / HPKE` در نقاط پایانی باقی می‌ماند.
 */
sealed interface RelayPacket {
    data class CreateRoom(
        val preferredRoomCode: String = "",
        val maxPeers: Int = RelayProtocolCodec.DEFAULT_MAX_PEERS
    ) : RelayPacket

    data class RoomCreated(
        val roomCode: String
    ) : RelayPacket

    data class JoinRoom(
        val roomCode: String
    ) : RelayPacket

    data class JoinAccepted(
        val roomCode: String,
        val peerSlotId: Int
    ) : RelayPacket

    data class PeerJoined(
        val peerSlotId: Int
    ) : RelayPacket

    data class PeerLeft(
        val peerSlotId: Int,
        val reason: String
    ) : RelayPacket

    data class RelayData(
        val peerSlotId: Int,
        val payload: ByteArray
    ) : RelayPacket {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is RelayData) return false
            return peerSlotId == other.peerSlotId && payload.contentEquals(other.payload)
        }

        override fun hashCode(): Int = 31 * peerSlotId + payload.contentHashCode()
    }

    data class KickPeer(
        val peerSlotId: Int,
        val reason: String
    ) : RelayPacket

    data class CloseRoom(
        val reason: String
    ) : RelayPacket

    data class Ping(
        val nonce: Long
    ) : RelayPacket

    data class Pong(
        val nonce: Long
    ) : RelayPacket

    data class RelayError(
        val code: RelayErrorCode,
        val message: String
    ) : RelayPacket
}

/**
 * کدگذار/رمزگشای باینری Big-Endian سخت‌گیرانه برای پروتکل رله `JBRL` نسخه ۱.
 *
 * قالب قاب روی استریم:
 * `[4B MAGIC = 0x4A42524C ("JBRL")][1B VERSION = 1][1B TYPE (1..12)][4B BODY_LEN (0..MAX_FRAME_BYTES)][BODY_LEN bytes]`
 */
object RelayProtocolCodec {

    const val MAGIC: Int = 0x4A42524C // "JBRL"
    const val PROTOCOL_VERSION: Byte = 1
    const val HEADER_BYTES: Int = 10
    const val MAX_FRAME_BYTES: Int = 512 * 1024 // 512 KiB
    const val DEFAULT_MAX_PEERS: Int = 12
    const val MAX_STRING_BYTES: Int = 256

    private const val TYPE_CREATE_ROOM: Byte = 1
    private const val TYPE_ROOM_CREATED: Byte = 2
    private const val TYPE_JOIN_ROOM: Byte = 3
    private const val TYPE_JOIN_ACCEPTED: Byte = 4
    private const val TYPE_PEER_JOINED: Byte = 5
    private const val TYPE_PEER_LEFT: Byte = 6
    private const val TYPE_RELAY_DATA: Byte = 7
    private const val TYPE_KICK_PEER: Byte = 8
    private const val TYPE_CLOSE_ROOM: Byte = 9
    private const val TYPE_PING: Byte = 10
    private const val TYPE_PONG: Byte = 11
    private const val TYPE_RELAY_ERROR: Byte = 12

    /**
     * تبدیل امن ارقام فارسی (`۰-۹`) و عربی (`٠-٩`) به ارقام لاتین، حذف فاصله/خط تیره
     * و اعتبارسنجی دقیق ۶ رقم (`000000..999999`). در صورت نامعتبر بودن `null` برمی‌گرداند.
     */
    fun normalizeRoomCode(input: String): String? {
        if (input.length > 64) return null
        val sb = StringBuilder(6)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(ch)
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                ' ', '\t', '\u00A0', '-', '–', '—' -> Unit
                else -> return null
            }
            if (sb.length > 6) return null
        }
        if (sb.length != 6) return null
        val normalized = sb.toString()
        return if (PeerEndpointAddress.RelayRoomAddress.ROOM_CODE_REGEX.matches(normalized)) {
            normalized
        } else {
            null
        }
    }

    /**
     * قالب‌بندی نمایشی ۶‌رقمی به صورت `"123-456"`.
     */
    fun formatRoomCode(code: String): String {
        val normalized = normalizeRoomCode(code) ?: return code.trim()
        return "${normalized.substring(0, 3)}-${normalized.substring(3, 6)}"
    }

    fun writePacket(out: DataOutputStream, packet: RelayPacket) {
        val (type, body) = encodeBody(packet)
        if (body.size > MAX_FRAME_BYTES) {
            throw RelayProtocolException("Relay frame body exceeds limit: ${body.size} > $MAX_FRAME_BYTES")
        }
        out.writeInt(MAGIC)
        out.writeByte(PROTOCOL_VERSION.toInt())
        out.writeByte(type.toInt())
        out.writeInt(body.size)
        if (body.isNotEmpty()) {
            out.write(body)
        }
        out.flush()
    }

    /**
     * خواندن یک قاب کامل `JBRL` یا بازگشت `null` در صورت پایان تمیز استریم (EOF دقیق در مرز قاب).
     */
    fun readPacketOrNull(input: DataInputStream): RelayPacket? {
        val firstByte = input.read()
        if (firstByte == -1) return null

        val restMagic = ByteArray(3)
        try {
            input.readFully(restMagic)
        } catch (e: EOFException) {
            throw RelayProtocolException("Truncated JBRL magic header", e)
        }
        val magic = ((firstByte and 0xFF) shl 24) or
            ((restMagic[0].toInt() and 0xFF) shl 16) or
            ((restMagic[1].toInt() and 0xFF) shl 8) or
            (restMagic[2].toInt() and 0xFF)
        if (magic != MAGIC) {
            throw RelayProtocolException("Invalid JBRL magic: 0x${magic.toString(16)}")
        }

        val version: Byte
        val type: Byte
        val bodyLen: Int
        try {
            version = input.readByte()
            if (version != PROTOCOL_VERSION) {
                throw RelayProtocolException("Unsupported JBRL version: $version (expected $PROTOCOL_VERSION)")
            }
            type = input.readByte()
            bodyLen = input.readInt()
        } catch (e: EOFException) {
            throw RelayProtocolException("Truncated JBRL frame header", e)
        }
        if (bodyLen < 0 || bodyLen > MAX_FRAME_BYTES) {
            throw RelayProtocolException("Invalid JBRL body length: $bodyLen (max=$MAX_FRAME_BYTES)")
        }

        val body = ByteArray(bodyLen)
        if (bodyLen > 0) {
            try {
                input.readFully(body)
            } catch (e: EOFException) {
                throw RelayProtocolException("Truncated JBRL packet body (expected $bodyLen bytes)", e)
            }
        }
        return decodeBody(type, body)
    }

    fun readPacket(input: DataInputStream): RelayPacket =
        readPacketOrNull(input) ?: throw RelayProtocolException("Unexpected EOF waiting for JBRL packet")

    private fun encodeBody(packet: RelayPacket): Pair<Byte, ByteArray> {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        val type = when (packet) {
            is RelayPacket.CreateRoom -> {
                if (packet.preferredRoomCode.isNotEmpty() && normalizeRoomCode(packet.preferredRoomCode) == null) {
                    throw RelayProtocolException("Invalid preferredRoomCode: '${packet.preferredRoomCode}'")
                }
                if (packet.maxPeers !in 2..64) {
                    throw RelayProtocolException("maxPeers out of bounds: ${packet.maxPeers}")
                }
                writeBoundedUtf8(dos, packet.preferredRoomCode, 32, "preferredRoomCode")
                dos.writeInt(packet.maxPeers)
                TYPE_CREATE_ROOM
            }

            is RelayPacket.RoomCreated -> {
                val code = normalizeRoomCode(packet.roomCode)
                    ?: throw RelayProtocolException("Invalid roomCode: '${packet.roomCode}'")
                writeBoundedUtf8(dos, code, 16, "roomCode")
                TYPE_ROOM_CREATED
            }

            is RelayPacket.JoinRoom -> {
                val code = normalizeRoomCode(packet.roomCode)
                    ?: throw RelayProtocolException("Invalid roomCode: '${packet.roomCode}'")
                writeBoundedUtf8(dos, code, 16, "roomCode")
                TYPE_JOIN_ROOM
            }

            is RelayPacket.JoinAccepted -> {
                val code = normalizeRoomCode(packet.roomCode)
                    ?: throw RelayProtocolException("Invalid roomCode: '${packet.roomCode}'")
                if (packet.peerSlotId <= 0) {
                    throw RelayProtocolException("Guest peerSlotId must be > 0, got ${packet.peerSlotId}")
                }
                writeBoundedUtf8(dos, code, 16, "roomCode")
                dos.writeInt(packet.peerSlotId)
                TYPE_JOIN_ACCEPTED
            }

            is RelayPacket.PeerJoined -> {
                if (packet.peerSlotId <= 0) {
                    throw RelayProtocolException("peerSlotId must be > 0, got ${packet.peerSlotId}")
                }
                dos.writeInt(packet.peerSlotId)
                TYPE_PEER_JOINED
            }

            is RelayPacket.PeerLeft -> {
                if (packet.peerSlotId <= 0) {
                    throw RelayProtocolException("peerSlotId must be > 0, got ${packet.peerSlotId}")
                }
                dos.writeInt(packet.peerSlotId)
                writeBoundedUtf8(dos, packet.reason, MAX_STRING_BYTES, "reason")
                TYPE_PEER_LEFT
            }

            is RelayPacket.RelayData -> {
                if (packet.peerSlotId < 0) {
                    throw RelayProtocolException("peerSlotId must be >= 0, got ${packet.peerSlotId}")
                }
                if (packet.payload.size + 8 > MAX_FRAME_BYTES) {
                    throw RelayProtocolException("RelayData payload exceeds MAX_FRAME_BYTES: ${packet.payload.size}")
                }
                dos.writeInt(packet.peerSlotId)
                dos.writeInt(packet.payload.size)
                dos.write(packet.payload)
                TYPE_RELAY_DATA
            }

            is RelayPacket.KickPeer -> {
                if (packet.peerSlotId <= 0) {
                    throw RelayProtocolException("peerSlotId must be > 0, got ${packet.peerSlotId}")
                }
                dos.writeInt(packet.peerSlotId)
                writeBoundedUtf8(dos, packet.reason, MAX_STRING_BYTES, "reason")
                TYPE_KICK_PEER
            }

            is RelayPacket.CloseRoom -> {
                writeBoundedUtf8(dos, packet.reason, MAX_STRING_BYTES, "reason")
                TYPE_CLOSE_ROOM
            }

            is RelayPacket.Ping -> {
                dos.writeLong(packet.nonce)
                TYPE_PING
            }

            is RelayPacket.Pong -> {
                dos.writeLong(packet.nonce)
                TYPE_PONG
            }

            is RelayPacket.RelayError -> {
                dos.writeByte(packet.code.wireCode.toInt())
                writeBoundedUtf8(dos, packet.message, MAX_STRING_BYTES, "message")
                TYPE_RELAY_ERROR
            }
        }
        dos.flush()
        return type to baos.toByteArray()
    }

    private fun decodeBody(type: Byte, body: ByteArray): RelayPacket {
        val buf = ByteBuffer.wrap(body).order(ByteOrder.BIG_ENDIAN)
        val packet = when (type) {
            TYPE_CREATE_ROOM -> {
                val prefRaw = readBoundedUtf8(buf, 32, "preferredRoomCode")
                if (prefRaw.isNotEmpty() && normalizeRoomCode(prefRaw) == null) {
                    throw RelayProtocolException("Invalid preferredRoomCode in CreateRoom: '$prefRaw'")
                }
                val maxPeers = readIntChecked(buf, "maxPeers")
                if (maxPeers !in 2..64) {
                    throw RelayProtocolException("Invalid maxPeers in CreateRoom: $maxPeers")
                }
                RelayPacket.CreateRoom(
                    preferredRoomCode = if (prefRaw.isEmpty()) "" else normalizeRoomCode(prefRaw)!!,
                    maxPeers = maxPeers
                )
            }

            TYPE_ROOM_CREATED -> {
                val raw = readBoundedUtf8(buf, 16, "roomCode")
                val code = normalizeRoomCode(raw)
                    ?: throw RelayProtocolException("Invalid roomCode in RoomCreated: '$raw'")
                RelayPacket.RoomCreated(code)
            }

            TYPE_JOIN_ROOM -> {
                val raw = readBoundedUtf8(buf, 16, "roomCode")
                val code = normalizeRoomCode(raw)
                    ?: throw RelayProtocolException("Invalid roomCode in JoinRoom: '$raw'")
                RelayPacket.JoinRoom(code)
            }

            TYPE_JOIN_ACCEPTED -> {
                val raw = readBoundedUtf8(buf, 16, "roomCode")
                val code = normalizeRoomCode(raw)
                    ?: throw RelayProtocolException("Invalid roomCode in JoinAccepted: '$raw'")
                val slot = readIntChecked(buf, "peerSlotId")
                if (slot <= 0) {
                    throw RelayProtocolException("Invalid peerSlotId in JoinAccepted: $slot")
                }
                RelayPacket.JoinAccepted(code, slot)
            }

            TYPE_PEER_JOINED -> {
                val slot = readIntChecked(buf, "peerSlotId")
                if (slot <= 0) {
                    throw RelayProtocolException("Invalid peerSlotId in PeerJoined: $slot")
                }
                RelayPacket.PeerJoined(slot)
            }

            TYPE_PEER_LEFT -> {
                val slot = readIntChecked(buf, "peerSlotId")
                if (slot <= 0) {
                    throw RelayProtocolException("Invalid peerSlotId in PeerLeft: $slot")
                }
                val reason = readBoundedUtf8(buf, MAX_STRING_BYTES, "reason")
                RelayPacket.PeerLeft(slot, reason)
            }

            TYPE_RELAY_DATA -> {
                val slot = readIntChecked(buf, "peerSlotId")
                if (slot < 0) {
                    throw RelayProtocolException("Invalid peerSlotId in RelayData: $slot")
                }
                val payloadLen = readIntChecked(buf, "payloadLen")
                if (payloadLen < 0 || payloadLen > buf.remaining()) {
                    throw RelayProtocolException(
                        "Invalid payloadLen $payloadLen (remaining=${buf.remaining()})"
                    )
                }
                val payload = ByteArray(payloadLen)
                buf.get(payload)
                RelayPacket.RelayData(slot, payload)
            }

            TYPE_KICK_PEER -> {
                val slot = readIntChecked(buf, "peerSlotId")
                if (slot <= 0) {
                    throw RelayProtocolException("Invalid peerSlotId in KickPeer: $slot")
                }
                val reason = readBoundedUtf8(buf, MAX_STRING_BYTES, "reason")
                RelayPacket.KickPeer(slot, reason)
            }

            TYPE_CLOSE_ROOM -> {
                val reason = readBoundedUtf8(buf, MAX_STRING_BYTES, "reason")
                RelayPacket.CloseRoom(reason)
            }

            TYPE_PING -> {
                if (buf.remaining() < 8) {
                    throw RelayProtocolException("Truncated Ping nonce")
                }
                RelayPacket.Ping(buf.long)
            }

            TYPE_PONG -> {
                if (buf.remaining() < 8) {
                    throw RelayProtocolException("Truncated Pong nonce")
                }
                RelayPacket.Pong(buf.long)
            }

            TYPE_RELAY_ERROR -> {
                if (buf.remaining() < 1) {
                    throw RelayProtocolException("Truncated RelayError code")
                }
                val codeByte = buf.get()
                val code = RelayErrorCode.fromWireCode(codeByte)
                    ?: throw RelayProtocolException("Unknown RelayErrorCode: $codeByte")
                val msg = readBoundedUtf8(buf, MAX_STRING_BYTES, "message")
                RelayPacket.RelayError(code, msg)
            }

            else -> throw RelayProtocolException("Unknown JBRL packet type: $type")
        }

        if (buf.hasRemaining()) {
            throw RelayProtocolException(
                "Trailing ${buf.remaining()} bytes in JBRL packet type=$type"
            )
        }
        return packet
    }

    private fun readIntChecked(buf: ByteBuffer, fieldName: String): Int {
        if (buf.remaining() < 4) {
            throw RelayProtocolException("Truncated int field '$fieldName'")
        }
        return buf.int
    }

    private fun writeBoundedUtf8(
        dos: DataOutputStream,
        value: String,
        maxBytes: Int,
        fieldName: String
    ) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        if (bytes.size > maxBytes) {
            throw RelayProtocolException("Field '$fieldName' exceeds $maxBytes UTF-8 bytes (${bytes.size})")
        }
        dos.writeInt(bytes.size)
        if (bytes.isNotEmpty()) {
            dos.write(bytes)
        }
    }

    private fun readBoundedUtf8(buf: ByteBuffer, maxBytes: Int, fieldName: String): String {
        val len = readIntChecked(buf, "${fieldName}Len")
        if (len < 0 || len > maxBytes || len > buf.remaining()) {
            throw RelayProtocolException(
                "Invalid UTF-8 length $len for '$fieldName' (max=$maxBytes, remaining=${buf.remaining()})"
            )
        }
        val raw = ByteArray(len)
        if (len > 0) buf.get(raw)
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(raw))
                .toString()
        } catch (e: CharacterCodingException) {
            throw RelayProtocolException("Malformed UTF-8 in field '$fieldName'", e)
        }
    }
}
