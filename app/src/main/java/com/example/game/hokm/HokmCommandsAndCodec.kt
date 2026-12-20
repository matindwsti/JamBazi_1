package com.example.game.hokm

import com.example.game.carddeck.DeckSlotRef
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.SecretCardSlotEntry
import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException
import com.example.security.ConstantTime

sealed interface HokmCommand {

    data class CommitHandDeal(
        val handIndex: Int,
        val dealerPlayerId: PlayerId,
        val hakemPlayerId: PlayerId,
        val seatOrder: List<PlayerId>,
        val slotCommitments: List<ByteArray>,
        val fullDeckCommitmentHash: ByteArray,
        val dealerSealedDeckEnvelope: ByteArray,
        val sealedInitialHandsByPlayer: Map<PlayerId, ByteArray>,
        val initialHandSlotsByPlayer: Map<PlayerId, List<DeckSlotRef>>,
        val initialDrawCursor: Int,
        val nowLogicalMs: Long
    ) : HokmCommand {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CommitHandDeal) return false
            if (handIndex != other.handIndex ||
                dealerPlayerId != other.dealerPlayerId ||
                hakemPlayerId != other.hakemPlayerId ||
                seatOrder != other.seatOrder ||
                initialHandSlotsByPlayer != other.initialHandSlotsByPlayer ||
                initialDrawCursor != other.initialDrawCursor ||
                nowLogicalMs != other.nowLogicalMs
            ) return false
            if (slotCommitments.size != other.slotCommitments.size) return false
            for (i in slotCommitments.indices) {
                if (!ConstantTime.equals(slotCommitments[i], other.slotCommitments[i])) return false
            }
            if (!ConstantTime.equals(fullDeckCommitmentHash, other.fullDeckCommitmentHash)) return false
            if (!ConstantTime.equals(dealerSealedDeckEnvelope, other.dealerSealedDeckEnvelope)) return false
            if (sealedInitialHandsByPlayer.size != other.sealedInitialHandsByPlayer.size) return false
            for ((k, v) in sealedInitialHandsByPlayer) {
                val ov = other.sealedInitialHandsByPlayer[k] ?: return false
                if (!ConstantTime.equals(v, ov)) return false
            }
            return true
        }

        override fun hashCode(): Int {
            var r = handIndex
            r = 31 * r + dealerPlayerId.hashCode()
            r = 31 * r + hakemPlayerId.hashCode()
            r = 31 * r + seatOrder.hashCode()
            r = 31 * r + slotCommitments.fold(1) { acc, arr -> 31 * acc + arr.contentHashCode() }
            r = 31 * r + fullDeckCommitmentHash.contentHashCode()
            r = 31 * r + dealerSealedDeckEnvelope.contentHashCode()
            r = 31 * r + sealedInitialHandsByPlayer.entries
                .sortedBy { it.key.value }
                .fold(1) { acc, e -> 31 * (31 * acc + e.key.hashCode()) + e.value.contentHashCode() }
            r = 31 * r + initialHandSlotsByPlayer.hashCode()
            r = 31 * r + initialDrawCursor
            r = 31 * r + nowLogicalMs.hashCode()
            return r
        }
    }

    data class SelectTrumpSuit(
        val playerId: PlayerId,
        val trumpSuit: PlayingSuit,
        val nowLogicalMs: Long
    ) : HokmCommand

    data class CommitRemainingDeal(
        val handIndex: Int,
        val deliveries: List<HokmSealedDealDelivery>,
        val nowLogicalMs: Long
    ) : HokmCommand

    data class PlayCard(
        val playerId: PlayerId,
        val entry: SecretCardSlotEntry,
        val nowLogicalMs: Long
    ) : HokmCommand

    data class ExpireTurnTimer(
        val expectedPhase: HokmPhase,
        val expectedTurnCounter: Int,
        val fallbackTrumpSuit: PlayingSuit?,
        val fallbackCardEntry: SecretCardSlotEntry?,
        val nowLogicalMs: Long
    ) : HokmCommand

    data class AdvanceToNextHand(
        val actorPlayerId: PlayerId,
        val completedHandIndex: Int,
        val nowLogicalMs: Long
    ) : HokmCommand

    data class CancelHandDealerUnavailable(
        val handIndex: Int,
        val nowLogicalMs: Long
    ) : HokmCommand
}

/**
 * کدگذار/رمزگشای باینری قطعی بازی «حکم» با جادوی یکتای `JBHK`.
 */
object HokmBinaryCodec : GameCommandCodec<HokmCommand> {
    override val gameId: String = HokmConstants.GAME_ID
    override val schemaVersion: Int = 1

    const val MAGIC: Int = 0x4A42484B // "JBHK"

    private const val TYPE_COMMIT_HAND_DEAL: Byte = 1
    private const val TYPE_SELECT_TRUMP_SUIT: Byte = 2
    private const val TYPE_COMMIT_REMAINING_DEAL: Byte = 3
    private const val TYPE_PLAY_CARD: Byte = 4
    private const val TYPE_EXPIRE_TURN_TIMER: Byte = 5
    private const val TYPE_ADVANCE_NEXT_HAND: Byte = 6
    private const val TYPE_CANCEL_DEALER_UNAVAILABLE: Byte = 7

    private const val MAX_LIST_SIZE: Int = 128

    override fun encodePayload(command: HokmCommand): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(schemaVersion)
        when (command) {
            is HokmCommand.CommitHandDeal -> {
                w.writeByte(TYPE_COMMIT_HAND_DEAL)
                w.writeInt(command.handIndex)
                w.writeString(command.dealerPlayerId.value)
                w.writeString(command.hakemPlayerId.value)
                w.writeInt(command.seatOrder.size)
                command.seatOrder.forEach { w.writeString(it.value) }
                writeCommitments(w, command.slotCommitments)
                w.writeBytes(command.fullDeckCommitmentHash)
                w.writeBytes(command.dealerSealedDeckEnvelope)
                w.writeInt(command.sealedInitialHandsByPlayer.size)
                command.sealedInitialHandsByPlayer.entries.sortedBy { it.key.value }.forEach { (pid, ct) ->
                    w.writeString(pid.value)
                    w.writeBytes(ct)
                }
                w.writeInt(command.initialHandSlotsByPlayer.size)
                command.initialHandSlotsByPlayer.entries.sortedBy { it.key.value }.forEach { (pid, refs) ->
                    w.writeString(pid.value)
                    writeSlotRefs(w, refs)
                }
                w.writeInt(command.initialDrawCursor)
                w.writeLong(command.nowLogicalMs)
            }
            is HokmCommand.SelectTrumpSuit -> {
                w.writeByte(TYPE_SELECT_TRUMP_SUIT)
                w.writeString(command.playerId.value)
                w.writeString(command.trumpSuit.wireCode)
                w.writeLong(command.nowLogicalMs)
            }
            is HokmCommand.CommitRemainingDeal -> {
                w.writeByte(TYPE_COMMIT_REMAINING_DEAL)
                w.writeInt(command.handIndex)
                w.writeInt(command.deliveries.size)
                command.deliveries.forEach { d ->
                    w.writeInt(d.drawSeq)
                    w.writeString(d.targetPlayerId.value)
                    writeSlotRefs(w, d.slotRefs)
                    w.writeBytes(d.sealedHandCiphertext)
                }
                w.writeLong(command.nowLogicalMs)
            }
            is HokmCommand.PlayCard -> {
                w.writeByte(TYPE_PLAY_CARD)
                w.writeString(command.playerId.value)
                writeSecretEntry(w, command.entry)
                w.writeLong(command.nowLogicalMs)
            }
            is HokmCommand.ExpireTurnTimer -> {
                w.writeByte(TYPE_EXPIRE_TURN_TIMER)
                w.writeString(command.expectedPhase.name)
                w.writeInt(command.expectedTurnCounter)
                w.writeBoolean(command.fallbackTrumpSuit != null)
                if (command.fallbackTrumpSuit != null) {
                    w.writeString(command.fallbackTrumpSuit.wireCode)
                }
                w.writeBoolean(command.fallbackCardEntry != null)
                if (command.fallbackCardEntry != null) {
                    writeSecretEntry(w, command.fallbackCardEntry)
                }
                w.writeLong(command.nowLogicalMs)
            }
            is HokmCommand.AdvanceToNextHand -> {
                w.writeByte(TYPE_ADVANCE_NEXT_HAND)
                w.writeString(command.actorPlayerId.value)
                w.writeInt(command.completedHandIndex)
                w.writeLong(command.nowLogicalMs)
            }
            is HokmCommand.CancelHandDealerUnavailable -> {
                w.writeByte(TYPE_CANCEL_DEALER_UNAVAILABLE)
                w.writeInt(command.handIndex)
                w.writeLong(command.nowLogicalMs)
            }
        }
        return w.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): HokmCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated JBHK command (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBHK magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported JBHK schemaVersion: $version")
        }
        val type = r.readByte()
        val cmd: HokmCommand = when (type) {
            TYPE_COMMIT_HAND_DEAL -> {
                val handIndex = r.readInt()
                val dealerId = PlayerId(r.readString())
                val hakemId = PlayerId(r.readString())
                val seatCount = r.readInt()
                if (seatCount !in HokmConstants.MIN_PLAYERS..HokmConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBHK seatCount: $seatCount")
                }
                val seats = List(seatCount) { PlayerId(r.readString()) }
                val commitments = readCommitments(r)
                val fullHash = r.readBytes()
                val dealerEnv = r.readBytes()
                val sealedCount = r.readInt()
                if (sealedCount !in 0..HokmConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBHK sealedCount: $sealedCount")
                }
                val sealedHands = LinkedHashMap<PlayerId, ByteArray>(sealedCount)
                repeat(sealedCount) {
                    val pid = PlayerId(r.readString())
                    val ct = r.readBytes()
                    sealedHands[pid] = ct
                }
                val slotMapCount = r.readInt()
                if (slotMapCount !in 0..HokmConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBHK slotMapCount: $slotMapCount")
                }
                val handSlots = LinkedHashMap<PlayerId, List<DeckSlotRef>>(slotMapCount)
                repeat(slotMapCount) {
                    val pid = PlayerId(r.readString())
                    val refs = readSlotRefs(r)
                    handSlots[pid] = refs
                }
                val initialDrawCursor = r.readInt()
                val nowMs = r.readLong()
                HokmCommand.CommitHandDeal(
                    handIndex = handIndex,
                    dealerPlayerId = dealerId,
                    hakemPlayerId = hakemId,
                    seatOrder = seats,
                    slotCommitments = commitments,
                    fullDeckCommitmentHash = fullHash,
                    dealerSealedDeckEnvelope = dealerEnv,
                    sealedInitialHandsByPlayer = sealedHands,
                    initialHandSlotsByPlayer = handSlots,
                    initialDrawCursor = initialDrawCursor,
                    nowLogicalMs = nowMs
                )
            }
            TYPE_SELECT_TRUMP_SUIT -> {
                HokmCommand.SelectTrumpSuit(
                    playerId = PlayerId(r.readString()),
                    trumpSuit = PlayingSuit.fromWireCode(r.readString()),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_COMMIT_REMAINING_DEAL -> {
                val handIndex = r.readInt()
                val count = r.readInt()
                if (count !in 1..HokmConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBHK delivery count: $count")
                }
                val deliveries = List(count) {
                    HokmSealedDealDelivery(
                        drawSeq = r.readInt(),
                        targetPlayerId = PlayerId(r.readString()),
                        slotRefs = readSlotRefs(r),
                        sealedHandCiphertext = r.readBytes()
                    )
                }
                val nowMs = r.readLong()
                HokmCommand.CommitRemainingDeal(
                    handIndex = handIndex,
                    deliveries = deliveries,
                    nowLogicalMs = nowMs
                )
            }
            TYPE_PLAY_CARD -> {
                HokmCommand.PlayCard(
                    playerId = PlayerId(r.readString()),
                    entry = readSecretEntry(r),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_EXPIRE_TURN_TIMER -> {
                val phaseName = r.readString()
                val expectedPhase = HokmPhase.entries.firstOrNull { it.name == phaseName }
                    ?: throw PayloadEnvelopeCodecException("Invalid JBHK phase: $phaseName")
                val expectedCounter = r.readInt()
                val fallbackTrump = if (r.readBoolean()) PlayingSuit.fromWireCode(r.readString()) else null
                val fallbackCard = if (r.readBoolean()) readSecretEntry(r) else null
                val nowMs = r.readLong()
                HokmCommand.ExpireTurnTimer(
                    expectedPhase = expectedPhase,
                    expectedTurnCounter = expectedCounter,
                    fallbackTrumpSuit = fallbackTrump,
                    fallbackCardEntry = fallbackCard,
                    nowLogicalMs = nowMs
                )
            }
            TYPE_ADVANCE_NEXT_HAND -> {
                HokmCommand.AdvanceToNextHand(
                    actorPlayerId = PlayerId(r.readString()),
                    completedHandIndex = r.readInt(),
                    nowLogicalMs = r.readLong()
                )
            }
            TYPE_CANCEL_DEALER_UNAVAILABLE -> {
                HokmCommand.CancelHandDealerUnavailable(
                    handIndex = r.readInt(),
                    nowLogicalMs = r.readLong()
                )
            }
            else -> throw PayloadEnvelopeCodecException("Unknown JBHK command type: $type")
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBHK command (${r.remaining()})")
        }
        return cmd
    }

    private fun writeCommitments(w: GameBinaryWriter, list: List<ByteArray>) {
        require(list.size <= MAX_LIST_SIZE) { "Too many slot commitments: ${list.size}" }
        w.writeInt(list.size)
        list.forEach { w.writeBytes(it) }
    }

    private fun readCommitments(r: GameBinaryReader): List<ByteArray> {
        val count = r.readInt()
        if (count !in 0..MAX_LIST_SIZE) {
            throw PayloadEnvelopeCodecException("Invalid JBHK commitment count: $count")
        }
        return List(count) { r.readBytes() }
    }

    private fun writeSlotRefs(w: GameBinaryWriter, refs: List<DeckSlotRef>) {
        require(refs.size <= MAX_LIST_SIZE) { "Too many slot refs: ${refs.size}" }
        w.writeInt(refs.size)
        refs.forEach { ref ->
            w.writeInt(ref.deckEpoch)
            w.writeInt(ref.slotIndex)
        }
    }

    private fun readSlotRefs(r: GameBinaryReader): List<DeckSlotRef> {
        val count = r.readInt()
        if (count !in 0..MAX_LIST_SIZE) {
            throw PayloadEnvelopeCodecException("Invalid JBHK slotRef count: $count")
        }
        return List(count) {
            DeckSlotRef(deckEpoch = r.readInt(), slotIndex = r.readInt())
        }
    }

    private fun writeSecretEntry(w: GameBinaryWriter, entry: SecretCardSlotEntry) {
        w.writeInt(entry.deckEpoch)
        w.writeInt(entry.slotIndex)
        w.writeString(entry.cardCode)
        w.writeBytes(entry.salt)
    }

    private fun readSecretEntry(r: GameBinaryReader): SecretCardSlotEntry {
        return SecretCardSlotEntry(
            deckEpoch = r.readInt(),
            slotIndex = r.readInt(),
            cardCode = r.readString(),
            salt = r.readBytes()
        )
    }
}
