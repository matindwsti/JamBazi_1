package com.example.game.mensch

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.governance.PlayerId

/**
 * فرمان‌های قطعی بازی «منچ» که درون پاکت نسخه `JGM1` از طریق لاگ Raft تعهد می‌شوند.
 */
sealed interface MenschCommand {
    data class StartTurnClock(
        val nowLogicalMs: Long
    ) : MenschCommand

    data class RollDice(
        val playerId: PlayerId,
        val nowLogicalMs: Long
    ) : MenschCommand

    data class MovePawn(
        val playerId: PlayerId,
        val pawnIndex: Int,
        val nowLogicalMs: Long
    ) : MenschCommand

    data class ExpireTurnTimer(
        val expectedTurnSeq: Long,
        val nowLogicalMs: Long
    ) : MenschCommand
}

/**
 * کدگذار/رمزگشای باینری قطعی و Big-Endian برای فرمان‌های «منچ» (`JBMN`, نسخه ۱).
 */
object MenschBinaryCodec : GameCommandCodec<MenschCommand> {
    override val gameId: String = MenschConstants.GAME_ID
    override val schemaVersion: Int = 1

    private const val MAGIC: Int = 0x4A424D4E // "JBMN"

    private const val OP_START_TURN_CLOCK: Byte = 1
    private const val OP_ROLL_DICE: Byte = 2
    private const val OP_MOVE_PAWN: Byte = 3
    private const val OP_EXPIRE_TURN_TIMER: Byte = 4

    override fun encodePayload(command: MenschCommand): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(schemaVersion)
        when (command) {
            is MenschCommand.StartTurnClock -> {
                w.writeByte(OP_START_TURN_CLOCK)
                w.writeLong(command.nowLogicalMs)
            }
            is MenschCommand.RollDice -> {
                w.writeByte(OP_ROLL_DICE)
                w.writeString(command.playerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is MenschCommand.MovePawn -> {
                w.writeByte(OP_MOVE_PAWN)
                w.writeString(command.playerId.value)
                w.writeInt(command.pawnIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is MenschCommand.ExpireTurnTimer -> {
                w.writeByte(OP_EXPIRE_TURN_TIMER)
                w.writeLong(command.expectedTurnSeq)
                w.writeLong(command.nowLogicalMs)
            }
        }
        return w.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): MenschCommand {
        require(bytes.size >= 9) { "Truncated JBMN payload (${bytes.size} bytes)" }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        require(magic == MAGIC) { "Invalid JBMN magic: 0x${magic.toString(16)}" }
        val version = r.readInt()
        require(version == schemaVersion) { "Unsupported JBMN schemaVersion: $version" }

        val op = r.readByte()
        val command: MenschCommand = when (op) {
            OP_START_TURN_CLOCK -> {
                val nowMs = r.readLong()
                require(nowMs >= 0L) { "Negative nowLogicalMs in JBMN StartTurnClock: $nowMs" }
                MenschCommand.StartTurnClock(nowLogicalMs = nowMs)
            }
            OP_ROLL_DICE -> {
                val rawPlayerId = r.readString()
                require(rawPlayerId.isNotEmpty() && rawPlayerId.length <= 128) {
                    "Invalid playerId length in JBMN RollDice: ${rawPlayerId.length}"
                }
                val nowMs = r.readLong()
                require(nowMs >= 0L) { "Negative nowLogicalMs in JBMN RollDice: $nowMs" }
                MenschCommand.RollDice(
                    playerId = PlayerId(rawPlayerId),
                    nowLogicalMs = nowMs
                )
            }
            OP_MOVE_PAWN -> {
                val rawPlayerId = r.readString()
                require(rawPlayerId.isNotEmpty() && rawPlayerId.length <= 128) {
                    "Invalid playerId length in JBMN MovePawn: ${rawPlayerId.length}"
                }
                val pawnIndex = r.readInt()
                require(pawnIndex in 0 until MenschConstants.PAWNS_PER_PLAYER) {
                    "JBMN pawnIndex out of bounds: $pawnIndex"
                }
                val nowMs = r.readLong()
                require(nowMs >= 0L) { "Negative nowLogicalMs in JBMN MovePawn: $nowMs" }
                MenschCommand.MovePawn(
                    playerId = PlayerId(rawPlayerId),
                    pawnIndex = pawnIndex,
                    nowLogicalMs = nowMs
                )
            }
            OP_EXPIRE_TURN_TIMER -> {
                val expectedSeq = r.readLong()
                require(expectedSeq >= 0L) { "Negative expectedTurnSeq in JBMN ExpireTurnTimer: $expectedSeq" }
                val nowMs = r.readLong()
                require(nowMs >= 0L) { "Negative nowLogicalMs in JBMN ExpireTurnTimer: $nowMs" }
                MenschCommand.ExpireTurnTimer(
                    expectedTurnSeq = expectedSeq,
                    nowLogicalMs = nowMs
                )
            }
            else -> throw IllegalArgumentException("Unknown JBMN command opCode: $op")
        }
        require(!r.hasRemaining()) { "Trailing bytes in JBMN payload (${r.remaining()} bytes)" }
        return command
    }
}
