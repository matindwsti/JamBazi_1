package com.example.game.snakesandladders

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * فرمان‌های بازی «مار و پله».
 */
sealed interface SnakesAndLaddersCommand {

    val actorPlayerId: PlayerId

    data class RollDice(
        override val actorPlayerId: PlayerId
    ) : SnakesAndLaddersCommand

    /**
     * انتخاب حریف برای جابه‌جایی در خانه ویژه `SWAP_CHOICE`.
     * مقدار `targetPlayerId = null` یعنی انصراف از جابه‌جایی.
     */
    data class ChooseSwapTarget(
        override val actorPlayerId: PlayerId,
        val targetPlayerId: String?
    ) : SnakesAndLaddersCommand
}

/**
 * کدگذار/رمزگشای باینری قطعی Big-Endian برای بازی «مار و پله» با جادوی یکتای `JBSL` (`0x4A42534C`).
 * دارای بررسی سخت‌گیرانه طول بافر و رشته پیش از تخصیص حافظه و اعتبارسنجی دقیق UTF-8.
 */
object SnakesAndLaddersBinaryCodec : GameCommandCodec<SnakesAndLaddersCommand> {
    override val gameId: String = SnakesAndLaddersConstants.GAME_ID
    override val schemaVersion: Int = 1

    const val MAGIC: Int = 0x4A42534C // "JBSL"
    const val MAX_PAYLOAD_BYTES: Int = 2 * 1024
    const val MAX_PLAYER_ID_BYTES: Int = 128

    private const val OP_ROLL_DICE: Byte = 1
    private const val OP_CHOOSE_SWAP_TARGET: Byte = 2

    override fun encodePayload(command: SnakesAndLaddersCommand): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(schemaVersion)
        when (command) {
            is SnakesAndLaddersCommand.RollDice -> {
                w.writeByte(OP_ROLL_DICE)
                w.writeString(command.actorPlayerId.value)
            }
            is SnakesAndLaddersCommand.ChooseSwapTarget -> {
                w.writeByte(OP_CHOOSE_SWAP_TARGET)
                w.writeString(command.actorPlayerId.value)
                val target = command.targetPlayerId
                w.writeBoolean(target != null)
                if (target != null) {
                    w.writeString(target)
                }
            }
        }
        val bytes = w.toByteArray()
        if (bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException("JBSL command exceeds max size: ${bytes.size}")
        }
        return bytes
    }

    override fun decodePayload(bytes: ByteArray): SnakesAndLaddersCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated JBSL command (${bytes.size} bytes)")
        }
        if (bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException("Oversized JBSL command (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBSL magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported JBSL schemaVersion: $version")
        }
        val op = r.readByte()
        val command: SnakesAndLaddersCommand = when (op) {
            OP_ROLL_DICE -> {
                SnakesAndLaddersCommand.RollDice(
                    actorPlayerId = readPlayerId(r)
                )
            }
            OP_CHOOSE_SWAP_TARGET -> {
                val actor = readPlayerId(r)
                if (!r.hasRemaining()) {
                    throw PayloadEnvelopeCodecException("Truncated JBSL hasTarget flag")
                }
                val hasTarget = r.readBoolean()
                val targetId = if (hasTarget) {
                    val value = readStrictString(r, MAX_PLAYER_ID_BYTES)
                    if (value.isBlank()) {
                        throw PayloadEnvelopeCodecException("Blank JBSL swap targetPlayerId")
                    }
                    value
                } else {
                    null
                }
                SnakesAndLaddersCommand.ChooseSwapTarget(
                    actorPlayerId = actor,
                    targetPlayerId = targetId
                )
            }
            else -> throw PayloadEnvelopeCodecException("Unknown JBSL opCode: $op")
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBSL command (${r.remaining()})")
        }
        return command
    }

    private fun readPlayerId(reader: GameBinaryReader): PlayerId {
        val raw = readStrictString(reader, MAX_PLAYER_ID_BYTES)
        if (raw.isBlank()) {
            throw PayloadEnvelopeCodecException("Blank JBSL playerId")
        }
        return PlayerId(raw)
    }

    private fun readStrictString(reader: GameBinaryReader, maxBytes: Int): String {
        if (reader.remaining() < Int.SIZE_BYTES) {
            throw PayloadEnvelopeCodecException("Truncated JBSL string length")
        }
        val len = reader.readInt()
        if (len < 0 || len > maxBytes || len > reader.remaining()) {
            throw PayloadEnvelopeCodecException("Invalid JBSL UTF-8 string length: $len")
        }
        if (len == 0) return ""
        val rawBytes = ByteArray(len)
        for (i in 0 until len) {
            rawBytes[i] = reader.readByte()
        }
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(rawBytes)).toString()
        } catch (e: CharacterCodingException) {
            throw PayloadEnvelopeCodecException("Malformed UTF-8 bytes in JBSL command", e)
        }
    }
}
