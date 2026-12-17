package com.example.game.yogi

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException

sealed interface YogiCommand {

    data class DrawConstraintCard(
        val playerId: PlayerId,
        val expectedTurnSeq: Long,
        val nowLogicalMs: Long
    ) : YogiCommand

    data class ConfirmPoseAdopted(
        val playerId: PlayerId,
        val expectedTurnSeq: Long,
        val nowLogicalMs: Long
    ) : YogiCommand

    data class ForfeitPose(
        val playerId: PlayerId,
        val expectedTurnSeq: Long,
        val nowLogicalMs: Long
    ) : YogiCommand

    data class ExpirePoseTimer(
        val expectedTurnSeq: Long,
        val nowLogicalMs: Long
    ) : YogiCommand

    data class ReportViolation(
        val reporterPlayerId: PlayerId,
        val targetPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : YogiCommand

    data class ConfirmViolation(
        val actorPlayerId: PlayerId,
        val expectedTurnSeq: Long,
        val nowLogicalMs: Long
    ) : YogiCommand

    data class DismissViolation(
        val actorPlayerId: PlayerId,
        val expectedTurnSeq: Long,
        val nowLogicalMs: Long
    ) : YogiCommand

    data class DeclareSharedTieVictory(
        val actorPlayerId: PlayerId,
        val expectedTurnSeq: Long,
        val nowLogicalMs: Long
    ) : YogiCommand
}

/**
 * کدگذار/رمزگشای باینری قطعی Big-Endian برای بازی «یوگی» با جادوی یکتای `JBYG`.
 */
object YogiBinaryCodec : GameCommandCodec<YogiCommand> {
    override val gameId: String = YogiConstants.GAME_ID
    override val schemaVersion: Int = 1

    const val MAGIC: Int = 0x4A425947 // "JBYG"

    private const val TYPE_DRAW_CONSTRAINT_CARD: Byte = 1
    private const val TYPE_CONFIRM_POSE_ADOPTED: Byte = 2
    private const val TYPE_FORFEIT_POSE: Byte = 3
    private const val TYPE_EXPIRE_POSE_TIMER: Byte = 4
    private const val TYPE_REPORT_VIOLATION: Byte = 5
    private const val TYPE_CONFIRM_VIOLATION: Byte = 6
    private const val TYPE_DISMISS_VIOLATION: Byte = 7
    private const val TYPE_DECLARE_SHARED_TIE_VICTORY: Byte = 8

    override fun encodePayload(command: YogiCommand): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(schemaVersion)
        when (command) {
            is YogiCommand.DrawConstraintCard -> {
                w.writeByte(TYPE_DRAW_CONSTRAINT_CARD)
                w.writeString(command.playerId.value)
                w.writeLong(command.expectedTurnSeq)
                w.writeLong(command.nowLogicalMs)
            }
            is YogiCommand.ConfirmPoseAdopted -> {
                w.writeByte(TYPE_CONFIRM_POSE_ADOPTED)
                w.writeString(command.playerId.value)
                w.writeLong(command.expectedTurnSeq)
                w.writeLong(command.nowLogicalMs)
            }
            is YogiCommand.ForfeitPose -> {
                w.writeByte(TYPE_FORFEIT_POSE)
                w.writeString(command.playerId.value)
                w.writeLong(command.expectedTurnSeq)
                w.writeLong(command.nowLogicalMs)
            }
            is YogiCommand.ExpirePoseTimer -> {
                w.writeByte(TYPE_EXPIRE_POSE_TIMER)
                w.writeLong(command.expectedTurnSeq)
                w.writeLong(command.nowLogicalMs)
            }
            is YogiCommand.ReportViolation -> {
                w.writeByte(TYPE_REPORT_VIOLATION)
                w.writeString(command.reporterPlayerId.value)
                w.writeString(command.targetPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is YogiCommand.ConfirmViolation -> {
                w.writeByte(TYPE_CONFIRM_VIOLATION)
                w.writeString(command.actorPlayerId.value)
                w.writeLong(command.expectedTurnSeq)
                w.writeLong(command.nowLogicalMs)
            }
            is YogiCommand.DismissViolation -> {
                w.writeByte(TYPE_DISMISS_VIOLATION)
                w.writeString(command.actorPlayerId.value)
                w.writeLong(command.expectedTurnSeq)
                w.writeLong(command.nowLogicalMs)
            }
            is YogiCommand.DeclareSharedTieVictory -> {
                w.writeByte(TYPE_DECLARE_SHARED_TIE_VICTORY)
                w.writeString(command.actorPlayerId.value)
                w.writeLong(command.expectedTurnSeq)
                w.writeLong(command.nowLogicalMs)
            }
        }
        return w.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): YogiCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated JBYG command (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBYG magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported JBYG schemaVersion: $version")
        }
        val type = r.readByte()
        val cmd: YogiCommand = when (type) {
            TYPE_DRAW_CONSTRAINT_CARD -> YogiCommand.DrawConstraintCard(
                playerId = readNonBlankPlayerId(r, "playerId"),
                expectedTurnSeq = r.readLong(),
                nowLogicalMs = r.readLong()
            )
            TYPE_CONFIRM_POSE_ADOPTED -> YogiCommand.ConfirmPoseAdopted(
                playerId = readNonBlankPlayerId(r, "playerId"),
                expectedTurnSeq = r.readLong(),
                nowLogicalMs = r.readLong()
            )
            TYPE_FORFEIT_POSE -> YogiCommand.ForfeitPose(
                playerId = readNonBlankPlayerId(r, "playerId"),
                expectedTurnSeq = r.readLong(),
                nowLogicalMs = r.readLong()
            )
            TYPE_EXPIRE_POSE_TIMER -> YogiCommand.ExpirePoseTimer(
                expectedTurnSeq = r.readLong(),
                nowLogicalMs = r.readLong()
            )
            TYPE_REPORT_VIOLATION -> YogiCommand.ReportViolation(
                reporterPlayerId = readNonBlankPlayerId(r, "reporterPlayerId"),
                targetPlayerId = readNonBlankPlayerId(r, "targetPlayerId"),
                nowLogicalMs = r.readLong()
            )
            TYPE_CONFIRM_VIOLATION -> YogiCommand.ConfirmViolation(
                actorPlayerId = readNonBlankPlayerId(r, "actorPlayerId"),
                expectedTurnSeq = r.readLong(),
                nowLogicalMs = r.readLong()
            )
            TYPE_DISMISS_VIOLATION -> YogiCommand.DismissViolation(
                actorPlayerId = readNonBlankPlayerId(r, "actorPlayerId"),
                expectedTurnSeq = r.readLong(),
                nowLogicalMs = r.readLong()
            )
            TYPE_DECLARE_SHARED_TIE_VICTORY -> YogiCommand.DeclareSharedTieVictory(
                actorPlayerId = readNonBlankPlayerId(r, "actorPlayerId"),
                expectedTurnSeq = r.readLong(),
                nowLogicalMs = r.readLong()
            )
            else -> throw PayloadEnvelopeCodecException("Unknown JBYG command type: $type")
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBYG command (${r.remaining()})")
        }
        return cmd
    }

    private fun readNonBlankPlayerId(reader: GameBinaryReader, field: String): PlayerId {
        val raw = reader.readString()
        if (raw.isBlank()) {
            throw PayloadEnvelopeCodecException("Blank $field in JBYG command")
        }
        return PlayerId(raw)
    }
}
