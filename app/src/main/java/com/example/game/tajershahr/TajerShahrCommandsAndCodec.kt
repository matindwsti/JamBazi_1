package com.example.game.tajershahr

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.raft.model.PayloadEnvelopeCodecException

/**
 * ۱۲ فرمان قطعی ماشین وضعیت بازی «تاجرشهر».
 */
sealed interface TajerShahrCommand {
    data object RollDice : TajerShahrCommand
    data object BuyProperty : TajerShahrCommand
    data object SkipBuyProperty : TajerShahrCommand
    data class BuildHouse(val tileIndex: Int) : TajerShahrCommand
    data class SellHouse(val tileIndex: Int) : TajerShahrCommand
    data class MortgageProperty(val tileIndex: Int) : TajerShahrCommand
    data class UnmortgageProperty(val tileIndex: Int) : TajerShahrCommand
    data object PayJailFine : TajerShahrCommand
    data object UseJailFreeCard : TajerShahrCommand
    data object PayDebt : TajerShahrCommand
    data object DeclareBankruptcy : TajerShahrCommand
    data object EndTurn : TajerShahrCommand
}

/**
 * کدگذار باینری Big-Endian سخت‌گیرانه برای فرمان‌های «تاجرشهر» (`JBTS`).
 *
 * قالب: `[4B MAGIC='JBTS'][4B schemaVersion=1][1B tag][optional 4B tileIndex]`
 */
object TajerShahrCommandCodec : GameCommandCodec<TajerShahrCommand> {

    override val gameId: String = TajerShahrConstants.GAME_ID
    const val MAGIC: Int = 0x4A425453 // "JBTS"
    override val schemaVersion: Int = 1

    const val MIN_PAYLOAD_BYTES: Int = 9
    const val MAX_PAYLOAD_BYTES: Int = 13

    private const val TAG_ROLL_DICE: Byte = 1
    private const val TAG_BUY_PROPERTY: Byte = 2
    private const val TAG_SKIP_BUY_PROPERTY: Byte = 3
    private const val TAG_BUILD_HOUSE: Byte = 4
    private const val TAG_SELL_HOUSE: Byte = 5
    private const val TAG_MORTGAGE_PROPERTY: Byte = 6
    private const val TAG_UNMORTGAGE_PROPERTY: Byte = 7
    private const val TAG_PAY_JAIL_FINE: Byte = 8
    private const val TAG_USE_JAIL_FREE_CARD: Byte = 9
    private const val TAG_PAY_DEBT: Byte = 10
    private const val TAG_DECLARE_BANKRUPTCY: Byte = 11
    private const val TAG_END_TURN: Byte = 12

    override fun encodePayload(command: TajerShahrCommand): ByteArray {
        val writer = GameBinaryWriter()
        writer.writeInt(MAGIC)
        writer.writeInt(schemaVersion)

        when (command) {
            TajerShahrCommand.RollDice -> writer.writeByte(TAG_ROLL_DICE)
            TajerShahrCommand.BuyProperty -> writer.writeByte(TAG_BUY_PROPERTY)
            TajerShahrCommand.SkipBuyProperty -> writer.writeByte(TAG_SKIP_BUY_PROPERTY)
            is TajerShahrCommand.BuildHouse -> {
                validateTileIndex(command.tileIndex)
                writer.writeByte(TAG_BUILD_HOUSE)
                writer.writeInt(command.tileIndex)
            }
            is TajerShahrCommand.SellHouse -> {
                validateTileIndex(command.tileIndex)
                writer.writeByte(TAG_SELL_HOUSE)
                writer.writeInt(command.tileIndex)
            }
            is TajerShahrCommand.MortgageProperty -> {
                validateTileIndex(command.tileIndex)
                writer.writeByte(TAG_MORTGAGE_PROPERTY)
                writer.writeInt(command.tileIndex)
            }
            is TajerShahrCommand.UnmortgageProperty -> {
                validateTileIndex(command.tileIndex)
                writer.writeByte(TAG_UNMORTGAGE_PROPERTY)
                writer.writeInt(command.tileIndex)
            }
            TajerShahrCommand.PayJailFine -> writer.writeByte(TAG_PAY_JAIL_FINE)
            TajerShahrCommand.UseJailFreeCard -> writer.writeByte(TAG_USE_JAIL_FREE_CARD)
            TajerShahrCommand.PayDebt -> writer.writeByte(TAG_PAY_DEBT)
            TajerShahrCommand.DeclareBankruptcy -> writer.writeByte(TAG_DECLARE_BANKRUPTCY)
            TajerShahrCommand.EndTurn -> writer.writeByte(TAG_END_TURN)
        }

        return writer.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): TajerShahrCommand {
        if (bytes.size < MIN_PAYLOAD_BYTES || bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException(
                "Invalid TajerShahr payload size: ${bytes.size} (expected $MIN_PAYLOAD_BYTES..$MAX_PAYLOAD_BYTES)"
            )
        }
        val reader = GameBinaryReader(bytes)
        val magic = reader.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid TajerShahr magic: 0x${magic.toString(16)}")
        }
        val version = reader.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException(
                "Unsupported TajerShahr schema version: $version (expected $schemaVersion)"
            )
        }

        val command = when (val tag = reader.readByte()) {
            TAG_ROLL_DICE -> TajerShahrCommand.RollDice
            TAG_BUY_PROPERTY -> TajerShahrCommand.BuyProperty
            TAG_SKIP_BUY_PROPERTY -> TajerShahrCommand.SkipBuyProperty
            TAG_BUILD_HOUSE -> TajerShahrCommand.BuildHouse(readValidatedTileIndex(reader))
            TAG_SELL_HOUSE -> TajerShahrCommand.SellHouse(readValidatedTileIndex(reader))
            TAG_MORTGAGE_PROPERTY -> TajerShahrCommand.MortgageProperty(readValidatedTileIndex(reader))
            TAG_UNMORTGAGE_PROPERTY -> TajerShahrCommand.UnmortgageProperty(readValidatedTileIndex(reader))
            TAG_PAY_JAIL_FINE -> TajerShahrCommand.PayJailFine
            TAG_USE_JAIL_FREE_CARD -> TajerShahrCommand.UseJailFreeCard
            TAG_PAY_DEBT -> TajerShahrCommand.PayDebt
            TAG_DECLARE_BANKRUPTCY -> TajerShahrCommand.DeclareBankruptcy
            TAG_END_TURN -> TajerShahrCommand.EndTurn
            else -> throw PayloadEnvelopeCodecException("Unknown TajerShahr command tag: $tag")
        }

        if (reader.hasRemaining()) {
            throw PayloadEnvelopeCodecException(
                "Trailing ${reader.remaining()} bytes in TajerShahr command payload"
            )
        }
        return command
    }

    private fun readValidatedTileIndex(reader: GameBinaryReader): Int {
        val index = reader.readInt()
        validateTileIndex(index)
        return index
    }

    private fun validateTileIndex(tileIndex: Int) {
        if (tileIndex !in 0 until TajerShahrConstants.BOARD_SIZE) {
            throw PayloadEnvelopeCodecException(
                "TajerShahr tileIndex out of range: $tileIndex (expected 0..${TajerShahrConstants.BOARD_SIZE - 1})"
            )
        }
    }
}
