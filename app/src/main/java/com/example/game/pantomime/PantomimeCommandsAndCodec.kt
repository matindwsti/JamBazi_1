package com.example.game.pantomime

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

sealed interface PantomimeCommand {

    data class AssignTeams(
        val actorPlayerId: PlayerId,
        val teamAssignments: Map<String, List<PlayerId>>,
        val teamNamesFa: Map<String, String> = emptyMap(),
        val nowLogicalMs: Long
    ) : PantomimeCommand

    data class StartMatch(
        val actorPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : PantomimeCommand

    data class SelectCategoryAndDifficulty(
        val actorPlayerId: PlayerId,
        val category: PantomimeCategory,
        val difficulty: PantomimeDifficulty,
        val nowLogicalMs: Long
    ) : PantomimeCommand

    data class SwapWord(
        val actorPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : PantomimeCommand

    data class StartActingTimer(
        val actorPlayerId: PlayerId,
        val logicalNowMs: Long
    ) : PantomimeCommand

    data class RecordFoul(
        val judgePlayerId: PlayerId,
        val reasonFa: String = "",
        val nowLogicalMs: Long
    ) : PantomimeCommand

    data class MarkWordGuessed(
        val judgePlayerId: PlayerId,
        val logicalNowMs: Long
    ) : PantomimeCommand

    data class SkipTurn(
        val actorPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : PantomimeCommand

    data class ExpireTurnTimer(
        val expectedTurnNumber: Int,
        val logicalNowMs: Long
    ) : PantomimeCommand

    data class AdvanceNextTurn(
        val actorPlayerId: PlayerId,
        val nowLogicalMs: Long
    ) : PantomimeCommand
}

/**
 * کدگذار/رمزگشای باینری قطعی Big-Endian برای بازی «پانتومیم» با جادوی یکتای `JBPM` (`0x4A42504D`).
 * مطابق قواعد سخت‌گیرانه امنیتی فاز ۳۶A (سقف طول بافر/رشته پیش از تخصیص و اعتبارسنجی دقیق UTF-8).
 */
object PantomimeBinaryCodec : GameCommandCodec<PantomimeCommand> {
    override val gameId: String = PantomimeConstants.GAME_ID
    override val schemaVersion: Int = 1

    const val MAGIC: Int = 0x4A42504D // "JBPM"
    const val MAX_PAYLOAD_BYTES: Int = 16 * 1024
    const val MAX_STRING_BYTES: Int = 256
    const val MAX_PLAYER_ID_BYTES: Int = 128

    private const val OP_ASSIGN_TEAMS: Byte = 1
    private const val OP_START_MATCH: Byte = 2
    private const val OP_SELECT_CATEGORY_DIFFICULTY: Byte = 3
    private const val OP_SWAP_WORD: Byte = 4
    private const val OP_START_ACTING_TIMER: Byte = 5
    private const val OP_RECORD_FOUL: Byte = 6
    private const val OP_MARK_WORD_GUESSED: Byte = 7
    private const val OP_SKIP_TURN: Byte = 8
    private const val OP_EXPIRE_TURN_TIMER: Byte = 9
    private const val OP_ADVANCE_NEXT_TURN: Byte = 10

    override fun encodePayload(command: PantomimeCommand): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(schemaVersion)
        when (command) {
            is PantomimeCommand.AssignTeams -> {
                w.writeByte(OP_ASSIGN_TEAMS)
                w.writeString(command.actorPlayerId.value)
                val sortedTeams = command.teamAssignments.entries.sortedBy { it.key }
                w.writeInt(sortedTeams.size)
                for ((teamId, members) in sortedTeams) {
                    w.writeString(teamId)
                    w.writeInt(members.size)
                    for (member in members) {
                        w.writeString(member.value)
                    }
                }
                val sortedNames = command.teamNamesFa.entries.sortedBy { it.key }
                w.writeInt(sortedNames.size)
                for ((teamId, nameFa) in sortedNames) {
                    w.writeString(teamId)
                    w.writeString(nameFa)
                }
                w.writeLong(command.nowLogicalMs)
            }
            is PantomimeCommand.StartMatch -> {
                w.writeByte(OP_START_MATCH)
                w.writeString(command.actorPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is PantomimeCommand.SelectCategoryAndDifficulty -> {
                w.writeByte(OP_SELECT_CATEGORY_DIFFICULTY)
                w.writeString(command.actorPlayerId.value)
                w.writeString(command.category.wireCode)
                w.writeString(command.difficulty.wireCode)
                w.writeLong(command.nowLogicalMs)
            }
            is PantomimeCommand.SwapWord -> {
                w.writeByte(OP_SWAP_WORD)
                w.writeString(command.actorPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is PantomimeCommand.StartActingTimer -> {
                w.writeByte(OP_START_ACTING_TIMER)
                w.writeString(command.actorPlayerId.value)
                w.writeLong(command.logicalNowMs)
            }
            is PantomimeCommand.RecordFoul -> {
                w.writeByte(OP_RECORD_FOUL)
                w.writeString(command.judgePlayerId.value)
                w.writeString(command.reasonFa)
                w.writeLong(command.nowLogicalMs)
            }
            is PantomimeCommand.MarkWordGuessed -> {
                w.writeByte(OP_MARK_WORD_GUESSED)
                w.writeString(command.judgePlayerId.value)
                w.writeLong(command.logicalNowMs)
            }
            is PantomimeCommand.SkipTurn -> {
                w.writeByte(OP_SKIP_TURN)
                w.writeString(command.actorPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is PantomimeCommand.ExpireTurnTimer -> {
                w.writeByte(OP_EXPIRE_TURN_TIMER)
                w.writeInt(command.expectedTurnNumber)
                w.writeLong(command.logicalNowMs)
            }
            is PantomimeCommand.AdvanceNextTurn -> {
                w.writeByte(OP_ADVANCE_NEXT_TURN)
                w.writeString(command.actorPlayerId.value)
                w.writeLong(command.nowLogicalMs)
            }
        }
        val bytes = w.toByteArray()
        if (bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException("JBPM command exceeds max size: ${bytes.size}")
        }
        return bytes
    }

    override fun decodePayload(bytes: ByteArray): PantomimeCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated JBPM command (${bytes.size} bytes)")
        }
        if (bytes.size > MAX_PAYLOAD_BYTES) {
            throw PayloadEnvelopeCodecException("Oversized JBPM command (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBPM magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported JBPM schemaVersion: $version")
        }
        val op = r.readByte()
        val command: PantomimeCommand = when (op) {
            OP_ASSIGN_TEAMS -> {
                val actor = readPlayerId(r)
                val teamCount = r.readInt()
                if (teamCount !in PantomimeConstants.MIN_TEAMS..PantomimeConstants.MAX_TEAMS) {
                    throw PayloadEnvelopeCodecException("Invalid JBPM teamCount: $teamCount")
                }
                val assignments = LinkedHashMap<String, List<PlayerId>>(teamCount)
                repeat(teamCount) {
                    val teamId = readStrictString(r, MAX_PLAYER_ID_BYTES)
                    if (teamId.isBlank()) {
                        throw PayloadEnvelopeCodecException("Blank JBPM teamId")
                    }
                    if (teamId in assignments) {
                        throw PayloadEnvelopeCodecException("Duplicate JBPM teamId: $teamId")
                    }
                    val memberCount = r.readInt()
                    if (memberCount !in 1..PantomimeConstants.MAX_PLAYERS) {
                        throw PayloadEnvelopeCodecException("Invalid JBPM memberCount: $memberCount")
                    }
                    val members = ArrayList<PlayerId>(memberCount)
                    repeat(memberCount) {
                        members += readPlayerId(r)
                    }
                    assignments[teamId] = members
                }
                val namesCount = r.readInt()
                if (namesCount !in 0..PantomimeConstants.MAX_TEAMS) {
                    throw PayloadEnvelopeCodecException("Invalid JBPM teamNamesCount: $namesCount")
                }
                val names = LinkedHashMap<String, String>(namesCount)
                repeat(namesCount) {
                    val teamId = readStrictString(r, MAX_PLAYER_ID_BYTES)
                    if (teamId.isBlank()) {
                        throw PayloadEnvelopeCodecException("Blank JBPM team name key")
                    }
                    val nameFa = readStrictString(r, MAX_STRING_BYTES)
                    names[teamId] = nameFa
                }
                PantomimeCommand.AssignTeams(
                    actorPlayerId = actor,
                    teamAssignments = assignments,
                    teamNamesFa = names,
                    nowLogicalMs = r.readLong()
                )
            }
            OP_START_MATCH -> PantomimeCommand.StartMatch(
                actorPlayerId = readPlayerId(r),
                nowLogicalMs = r.readLong()
            )
            OP_SELECT_CATEGORY_DIFFICULTY -> {
                val actor = readPlayerId(r)
                val catCode = readStrictString(r, 64)
                val category = PantomimeCategory.fromWireCode(catCode)
                    ?: throw PayloadEnvelopeCodecException("Invalid JBPM category: $catCode")
                val diffCode = readStrictString(r, 32)
                val difficulty = PantomimeDifficulty.fromWireCode(diffCode)
                    ?: throw PayloadEnvelopeCodecException("Invalid JBPM difficulty: $diffCode")
                PantomimeCommand.SelectCategoryAndDifficulty(
                    actorPlayerId = actor,
                    category = category,
                    difficulty = difficulty,
                    nowLogicalMs = r.readLong()
                )
            }
            OP_SWAP_WORD -> PantomimeCommand.SwapWord(
                actorPlayerId = readPlayerId(r),
                nowLogicalMs = r.readLong()
            )
            OP_START_ACTING_TIMER -> PantomimeCommand.StartActingTimer(
                actorPlayerId = readPlayerId(r),
                logicalNowMs = r.readLong()
            )
            OP_RECORD_FOUL -> PantomimeCommand.RecordFoul(
                judgePlayerId = readPlayerId(r),
                reasonFa = readStrictString(r, MAX_STRING_BYTES),
                nowLogicalMs = r.readLong()
            )
            OP_MARK_WORD_GUESSED -> PantomimeCommand.MarkWordGuessed(
                judgePlayerId = readPlayerId(r),
                logicalNowMs = r.readLong()
            )
            OP_SKIP_TURN -> PantomimeCommand.SkipTurn(
                actorPlayerId = readPlayerId(r),
                nowLogicalMs = r.readLong()
            )
            OP_EXPIRE_TURN_TIMER -> {
                val expectedTurn = r.readInt()
                if (expectedTurn < 1) {
                    throw PayloadEnvelopeCodecException("Invalid JBPM expectedTurnNumber: $expectedTurn")
                }
                PantomimeCommand.ExpireTurnTimer(
                    expectedTurnNumber = expectedTurn,
                    logicalNowMs = r.readLong()
                )
            }
            OP_ADVANCE_NEXT_TURN -> PantomimeCommand.AdvanceNextTurn(
                actorPlayerId = readPlayerId(r),
                nowLogicalMs = r.readLong()
            )
            else -> throw PayloadEnvelopeCodecException("Unknown JBPM opCode: $op")
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBPM command (${r.remaining()})")
        }
        return command
    }

    private fun readPlayerId(reader: GameBinaryReader): PlayerId {
        val raw = readStrictString(reader, MAX_PLAYER_ID_BYTES)
        if (raw.isBlank()) {
            throw PayloadEnvelopeCodecException("Blank JBPM playerId")
        }
        return PlayerId(raw)
    }

    private fun readStrictString(reader: GameBinaryReader, maxBytes: Int): String {
        val len = reader.readInt()
        if (len < 0 || len > maxBytes || len > reader.remaining()) {
            throw PayloadEnvelopeCodecException("Invalid JBPM UTF-8 string length: $len")
        }
        if (len == 0) return ""
        val rawBytes = ByteArray(len)
        // Consume via length-prefixed slice helper isn't public on GameBinaryReader,
        // so read bytes one-by-one into rawBytes safely within the validated bound.
        for (i in 0 until len) {
            rawBytes[i] = reader.readByte()
        }
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(rawBytes)).toString()
        } catch (e: CharacterCodingException) {
            throw PayloadEnvelopeCodecException("Malformed UTF-8 bytes in JBPM command", e)
        }
    }
}
