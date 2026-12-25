package com.example.game.sheryadetnare

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * فرمان‌های قطعی ماشین وضعیت بازی «شعر یادت نره».
 */
sealed interface SherYadetNareCommand {
    /**
     * استفاده از راهنما در نوبت فعال:
     * - در حالت ۴گزینه‌ای: حذف قطعی ۲ گزینه نادرست (۵۰/۵۰).
     * - در حالت شفاهی: نمایش سرنخ ادبی و حرف نخست عبارت جاافتاده.
     */
    data class UseHint(
        val actorPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : SherYadetNareCommand

    /**
     * ثبت گزینه انتخاب‌شده (۰ تا ۳) در حالت ۴گزینه‌ای رقابتی.
     */
    data class SubmitChoice(
        val actorPlayerId: PlayerId,
        val optionIndex: Int,
        val nowLogicalMs: Long
    ) : SherYadetNareCommand

    /**
     * داوری شفاهی گروه در حالت دورهمی و خواندن شفاهی.
     */
    data class JudgeReciteOutcome(
        val judgePlayerId: PlayerId,
        val outcome: ReciteJudgeOutcome,
        val nowLogicalMs: Long
    ) : SherYadetNareCommand

    /**
     * پایان قطعی نوبت در صورت رسیدن ساعت منطقی به مهلت نوبت.
     */
    data class ExpireTurnTimer(
        val expectedTurnNumber: Int,
        val logicalNowMs: Long
    ) : SherYadetNareCommand

    /**
     * رفتن از صفحه نمایش بیت کامل به نوبت بعدی (یا پایان مسابقه).
     */
    data class AdvanceNextTurn(
        val actorPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : SherYadetNareCommand
}

/**
 * کدگذار و رمزگشای باینری Big-Endian سخت‌گیرانه برای فرمان‌های «شعر یادت نره» (`JBSY`).
 *
 * ضمانت‌های امنیتی:
 * - بررسی Magic Number (`0x4A425359` = `"JBSY"`) و نسخه اسکیما (`1`).
 * - سقف بایت کل (`MAX_PAYLOAD_BYTES`) و بررسی طول رشته پیش از تخصیص حافظه.
 * - رمزگشایی سخت‌گیرانه UTF-8 و رد کردن بایت‌های اضافی انتهای پیام.
 */
object SherYadetNareBinaryCodec : GameCommandCodec<SherYadetNareCommand> {

    override val gameId: String = SherYadetNareConstants.GAME_ID
    const val MAGIC: Int = 0x4A425359 // "JBSY"
    override val schemaVersion: Int = 1

    const val MAX_PAYLOAD_BYTES: Int = 256
    const val MAX_PLAYER_ID_BYTES: Int = 128

    private const val TAG_USE_HINT: Byte = 1
    private const val TAG_SUBMIT_CHOICE: Byte = 2
    private const val TAG_JUDGE_RECITE_OUTCOME: Byte = 3
    private const val TAG_EXPIRE_TURN_TIMER: Byte = 4
    private const val TAG_ADVANCE_NEXT_TURN: Byte = 5

    override fun encodePayload(command: SherYadetNareCommand): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(schemaVersion)

        when (command) {
            is SherYadetNareCommand.UseHint -> {
                w.writeByte(TAG_USE_HINT)
                writeBoundedString(w, command.actorPlayerId.value, MAX_PLAYER_ID_BYTES, "actorPlayerId")
                w.writeLong(command.nowLogicalMs)
            }

            is SherYadetNareCommand.SubmitChoice -> {
                w.writeByte(TAG_SUBMIT_CHOICE)
                writeBoundedString(w, command.actorPlayerId.value, MAX_PLAYER_ID_BYTES, "actorPlayerId")
                w.writeInt(command.optionIndex)
                w.writeLong(command.nowLogicalMs)
            }

            is SherYadetNareCommand.JudgeReciteOutcome -> {
                w.writeByte(TAG_JUDGE_RECITE_OUTCOME)
                writeBoundedString(w, command.judgePlayerId.value, MAX_PLAYER_ID_BYTES, "judgePlayerId")
                writeBoundedString(w, command.outcome.wireCode, 32, "outcome")
                w.writeLong(command.nowLogicalMs)
            }

            is SherYadetNareCommand.ExpireTurnTimer -> {
                w.writeByte(TAG_EXPIRE_TURN_TIMER)
                w.writeInt(command.expectedTurnNumber)
                w.writeLong(command.logicalNowMs)
            }

            is SherYadetNareCommand.AdvanceNextTurn -> {
                w.writeByte(TAG_ADVANCE_NEXT_TURN)
                writeBoundedString(w, command.actorPlayerId.value, MAX_PLAYER_ID_BYTES, "actorPlayerId")
                w.writeLong(command.nowLogicalMs)
            }
        }

        val bytes = w.toByteArray()
        if (bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException(
                "Encoded SherYadetNare command exceeds max payload bytes (${bytes.size} > $MAX_PAYLOAD_BYTES)"
            )
        }
        return bytes
    }

    override fun decodePayload(bytes: ByteArray): SherYadetNareCommand {
        if (bytes.isEmpty() || bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException(
                "Invalid SherYadetNare payload size: ${bytes.size} (allowed 1..$MAX_PAYLOAD_BYTES)"
            )
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException(
                "Invalid SherYadetNare magic: 0x${magic.toString(16)}"
            )
        }
        val version = r.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException(
                "Unsupported SherYadetNare schema version: $version (expected $schemaVersion)"
            )
        }

        val command = when (val tag = r.readByte()) {
            TAG_USE_HINT -> {
                val actorId = readStrictPlayerId(r, "actorPlayerId")
                val now = r.readLong()
                SherYadetNareCommand.UseHint(actorId, now)
            }

            TAG_SUBMIT_CHOICE -> {
                val actorId = readStrictPlayerId(r, "actorPlayerId")
                val optionIndex = r.readInt()
                val now = r.readLong()
                SherYadetNareCommand.SubmitChoice(actorId, optionIndex, now)
            }

            TAG_JUDGE_RECITE_OUTCOME -> {
                val judgeId = readStrictPlayerId(r, "judgePlayerId")
                val code = readStrictString(r, 32, "outcome")
                val outcome = ReciteJudgeOutcome.fromWireCode(code)
                    ?: throw PayloadEnvelopeCodecException("Unknown ReciteJudgeOutcome code: $code")
                val now = r.readLong()
                SherYadetNareCommand.JudgeReciteOutcome(judgeId, outcome, now)
            }

            TAG_EXPIRE_TURN_TIMER -> {
                val expectedTurn = r.readInt()
                val now = r.readLong()
                SherYadetNareCommand.ExpireTurnTimer(expectedTurn, now)
            }

            TAG_ADVANCE_NEXT_TURN -> {
                val actorId = readStrictPlayerId(r, "actorPlayerId")
                val now = r.readLong()
                SherYadetNareCommand.AdvanceNextTurn(actorId, now)
            }

            else -> throw PayloadEnvelopeCodecException("Unknown SherYadetNare command tag: $tag")
        }

        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException(
                "Trailing ${r.remaining()} bytes in SherYadetNare command payload"
            )
        }
        return command
    }

    private fun writeBoundedString(
        writer: GameBinaryWriter,
        value: String,
        maxBytes: Int,
        fieldName: String
    ) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        if (bytes.size > maxBytes) {
            throw PayloadEnvelopeCodecException(
                "Field '$fieldName' exceeds max UTF-8 bytes (${bytes.size} > $maxBytes)"
            )
        }
        writer.writeString(value)
    }

    private fun readStrictPlayerId(reader: GameBinaryReader, fieldName: String): PlayerId {
        val raw = readStrictString(reader, MAX_PLAYER_ID_BYTES, fieldName)
        if (raw.isBlank()) {
            throw PayloadEnvelopeCodecException("Field '$fieldName' must not be blank")
        }
        return PlayerId(raw)
    }

    private fun readStrictString(
        reader: GameBinaryReader,
        maxBytes: Int,
        fieldName: String
    ): String {
        val len = reader.readInt()
        if (len < 0 || len > maxBytes || len > reader.remaining()) {
            throw PayloadEnvelopeCodecException(
                "Invalid length $len for field '$fieldName' (max=$maxBytes, remaining=${reader.remaining()})"
            )
        }
        val rawBytes = ByteArray(len)
        for (i in 0 until len) {
            rawBytes[i] = reader.readByte()
        }
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(rawBytes))
                .toString()
        } catch (e: CharacterCodingException) {
            throw PayloadEnvelopeCodecException("Invalid UTF-8 bytes in field '$fieldName'", e)
        }
    }
}
