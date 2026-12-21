package com.example.game.mafia

import com.example.game.core.GameBinaryReader
import com.example.game.core.GameBinaryWriter
import com.example.game.core.GameCommandCodec
import com.example.game.core.HiddenStateCommitment
import com.example.governance.PlayerId
import com.example.raft.model.PayloadEnvelopeCodecException

object MafiaConfigCodec {
    private const val VERSION: Int = 1

    fun encode(config: MafiaConfig): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(VERSION)
        w.writeInt(config.dayDiscussionSeconds)
        w.writeInt(config.dayVotingSeconds)
        w.writeInt(config.defenseSeconds)
        w.writeInt(config.nightActionsSeconds)
        w.writeBoolean(config.enableDefensePhase)
        w.writeBoolean(config.enableSniper)
        w.writeInt(config.doctorMaxSelfSaves)
        w.writeBoolean(config.revealEliminatedRole)
        w.writeBoolean(config.preventConsecutiveDoctorSave)
        w.writeLong(config.roleRevealGraceMs)
        w.writeLong(config.morningReportDurationMs)
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): MafiaConfig {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported MafiaConfig version: $version")
        }
        val cfg = MafiaConfig(
            dayDiscussionSeconds = r.readInt(),
            dayVotingSeconds = r.readInt(),
            defenseSeconds = r.readInt(),
            nightActionsSeconds = r.readInt(),
            enableDefensePhase = r.readBoolean(),
            enableSniper = r.readBoolean(),
            doctorMaxSelfSaves = r.readInt(),
            revealEliminatedRole = r.readBoolean(),
            preventConsecutiveDoctorSave = r.readBoolean(),
            roleRevealGraceMs = r.readLong(),
            morningReportDurationMs = r.readLong()
        )
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in MafiaConfig")
        }
        return cfg
    }
}

object MafiaPrivateRoleCardCodec {
    private const val VERSION: Int = 1

    fun encode(card: MafiaPrivateRoleCard): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(VERSION)
        w.writeString(card.role.wireCode)
        val sortedTeammates = card.mafiaTeammateIds.sortedBy { it.value }
        w.writeInt(sortedTeammates.size)
        for (pid in sortedTeammates) {
            w.writeString(pid.value)
        }
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): MafiaPrivateRoleCard {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported MafiaPrivateRoleCard version: $version")
        }
        val role = decodeRole(r.readString())
        val count = r.readInt()
        if (count !in 0..MafiaConstants.MAX_PLAYERS) {
            throw PayloadEnvelopeCodecException("Invalid mafiaTeammateIds count: $count")
        }
        val teammates = ArrayList<PlayerId>(count)
        repeat(count) { teammates += PlayerId(r.readString()) }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in MafiaPrivateRoleCard")
        }
        return MafiaPrivateRoleCard(
            role = role,
            mafiaTeammateIds = teammates
        )
    }
}

object MafiaPrivateDetectiveReportCodec {
    private const val VERSION: Int = 1

    fun encode(report: MafiaPrivateDetectiveReport): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(VERSION)
        w.writeInt(report.nightRound)
        w.writeString(report.targetPlayerId.value)
        w.writeBoolean(report.isMafiaResult)
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): MafiaPrivateDetectiveReport {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported MafiaPrivateDetectiveReport version: $version")
        }
        val nightRound = r.readInt()
        val target = PlayerId(r.readString())
        val isMafia = r.readBoolean()
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in MafiaPrivateDetectiveReport")
        }
        return MafiaPrivateDetectiveReport(
            nightRound = nightRound,
            targetPlayerId = target,
            isMafiaResult = isMafia
        )
    }
}

object MafiaNightActionPayloadCodec {
    private const val VERSION: Int = 1

    fun encode(payload: MafiaNightActionPayload): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(VERSION)
        w.writeInt(payload.nightRound)
        w.writeString(payload.actorPlayerId.value)
        w.writeString(payload.actionType.wireCode)
        writeNullablePlayerId(w, payload.targetPlayerId)
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): MafiaNightActionPayload {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported MafiaNightActionPayload version: $version")
        }
        val nightRound = r.readInt()
        val actor = PlayerId(r.readString())
        val typeCode = r.readString()
        val actionType = MafiaNightActionType.entries.firstOrNull { it.wireCode == typeCode }
            ?: throw PayloadEnvelopeCodecException("Unknown MafiaNightActionType wireCode: $typeCode")
        val target = readNullablePlayerId(r)
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in MafiaNightActionPayload")
        }
        return MafiaNightActionPayload(
            nightRound = nightRound,
            actorPlayerId = actor,
            actionType = actionType,
            targetPlayerId = target
        )
    }
}

object MafiaRevealPayloadCodec {
    private const val VERSION: Int = 1

    fun encode(payload: MafiaRevealPayload): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(VERSION)
        val sorted = payload.roleByPlayerId.entries.sortedBy { it.key.value }
        w.writeInt(sorted.size)
        for ((pid, role) in sorted) {
            w.writeString(pid.value)
            w.writeString(role.wireCode)
        }
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): MafiaRevealPayload {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported MafiaRevealPayload version: $version")
        }
        val count = r.readInt()
        if (count !in MafiaConstants.MIN_PLAYERS..MafiaConstants.MAX_PLAYERS) {
            throw PayloadEnvelopeCodecException("Invalid MafiaRevealPayload role count: $count")
        }
        val map = LinkedHashMap<PlayerId, MafiaRole>(count)
        repeat(count) {
            val pid = PlayerId(r.readString())
            val role = decodeRole(r.readString())
            map[pid] = role
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in MafiaRevealPayload")
        }
        return MafiaRevealPayload(roleByPlayerId = map)
    }
}

object MafiaDealerSecretBundleCodec {
    private const val VERSION: Int = 1

    fun encode(bundle: MafiaDealerSecretBundle): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(VERSION)
        w.writeBytes(MafiaRevealPayloadCodec.encode(bundle.revealPayload))
        w.writeBytes(bundle.salt)
        w.writeInt(bundle.doctorSelfSavesUsed)
        writeNullablePlayerId(w, bundle.lastDoctorSaveTargetId)
        w.writeBoolean(bundle.sniperShotUsed)
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): MafiaDealerSecretBundle {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported MafiaDealerSecretBundle version: $version")
        }
        val revealBytes = r.readBytes()
        val salt = r.readBytes()
        val selfSaves = r.readInt()
        val lastSave = readNullablePlayerId(r)
        val sniperUsed = r.readBoolean()
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in MafiaDealerSecretBundle")
        }
        return MafiaDealerSecretBundle(
            revealPayload = MafiaRevealPayloadCodec.decode(revealBytes),
            salt = salt,
            doctorSelfSavesUsed = selfSaves,
            lastDoctorSaveTargetId = lastSave,
            sniperShotUsed = sniperUsed
        )
    }
}

object MafiaMorningReportCodec {
    private const val VERSION: Int = 1

    fun encode(report: MafiaMorningReport): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(VERSION)
        w.writeInt(report.roundNumber)
        val sortedElims = report.eliminatedPlayerIds.sortedBy { it.value }
        w.writeInt(sortedElims.size)
        for (pid in sortedElims) {
            w.writeString(pid.value)
        }
        w.writeBoolean(report.wasQuietNight)
        val sortedRoles = report.revealedRolesByPlayerId.entries.sortedBy { it.key.value }
        w.writeInt(sortedRoles.size)
        for ((pid, role) in sortedRoles) {
            w.writeString(pid.value)
            w.writeString(role.wireCode)
        }
        w.writeString(report.summaryFa)
        return w.toByteArray()
    }

    fun decode(bytes: ByteArray): MafiaMorningReport {
        val r = GameBinaryReader(bytes)
        val version = r.readInt()
        if (version != VERSION) {
            throw PayloadEnvelopeCodecException("Unsupported MafiaMorningReport version: $version")
        }
        val roundNumber = r.readInt()
        val elimCount = r.readInt()
        if (elimCount !in 0..MafiaConstants.MAX_PLAYERS) {
            throw PayloadEnvelopeCodecException("Invalid eliminated count in MafiaMorningReport: $elimCount")
        }
        val elims = ArrayList<PlayerId>(elimCount)
        repeat(elimCount) { elims += PlayerId(r.readString()) }
        val quiet = r.readBoolean()
        val roleCount = r.readInt()
        if (roleCount !in 0..MafiaConstants.MAX_PLAYERS) {
            throw PayloadEnvelopeCodecException("Invalid revealed role count in MafiaMorningReport: $roleCount")
        }
        val roles = LinkedHashMap<PlayerId, MafiaRole>(roleCount)
        repeat(roleCount) {
            val pid = PlayerId(r.readString())
            roles[pid] = decodeRole(r.readString())
        }
        val summary = r.readString()
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in MafiaMorningReport")
        }
        return MafiaMorningReport(
            roundNumber = roundNumber,
            eliminatedPlayerIds = elims,
            wasQuietNight = quiet,
            revealedRolesByPlayerId = roles,
            summaryFa = summary
        )
    }
}

/**
 * کدگذار باینری قطعی Big-Endian برای فرمان‌های بازی «مافیا» با جادوی یکتای `JBMF` (`0x4A424D46`).
 */
object MafiaBinaryCodec : GameCommandCodec<MafiaCommand> {
    const val MAGIC: Int = 0x4A424D46 // "JBMF"
    override val gameId: String = MafiaConstants.GAME_ID
    override val schemaVersion: Int = 1

    private const val OP_COMMIT_SEALED_DEAL: Byte = 1
    private const val OP_ACK_ROLE_SEEN: Byte = 2
    private const val OP_EXPIRE_ROLE_GRACE: Byte = 3
    private const val OP_ADVANCE_DISCUSSION: Byte = 4
    private const val OP_EXPIRE_DISCUSSION: Byte = 5
    private const val OP_CAST_DAY_VOTE: Byte = 6
    private const val OP_FINALIZE_DAY_VOTING: Byte = 7
    private const val OP_FINISH_DEFENSE: Byte = 8
    private const val OP_CAST_ELIMINATION_VOTE: Byte = 9
    private const val OP_FINALIZE_ELIMINATION_VOTE: Byte = 10
    private const val OP_COMMIT_DAY_ELIMINATION: Byte = 11
    private const val OP_SUBMIT_NIGHT_ACTION: Byte = 12
    private const val OP_EXPIRE_NIGHT_ACTIONS: Byte = 13
    private const val OP_COMMIT_NIGHT_RESOLUTION: Byte = 14
    private const val OP_ADVANCE_MORNING_REPORT: Byte = 15
    private const val OP_EXPIRE_MORNING_REPORT: Byte = 16
    private const val OP_CANCEL_DEALER_UNAVAILABLE: Byte = 17

    override fun encodePayload(command: MafiaCommand): ByteArray {
        val w = GameBinaryWriter()
        w.writeInt(MAGIC)
        w.writeInt(schemaVersion)
        when (command) {
            is MafiaCommand.CommitSealedRoleDeal -> {
                w.writeByte(OP_COMMIT_SEALED_DEAL)
                w.writeString(command.dealerPlayerId.value)
                val sorted = command.sealedRoleCardsByPlayer.entries.sortedBy { it.key.value }
                w.writeInt(sorted.size)
                for ((pid, ct) in sorted) {
                    w.writeString(pid.value)
                    w.writeBytes(ct)
                }
                w.writeBytes(command.dealerSealedRevealEnvelope)
                w.writeBytes(command.revealCommitmentHash)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.AcknowledgeRoleSeen -> {
                w.writeByte(OP_ACK_ROLE_SEEN)
                w.writeString(command.playerId.value)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.ExpireRoleRevealGrace -> {
                w.writeByte(OP_EXPIRE_ROLE_GRACE)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.AdvanceDiscussion -> {
                w.writeByte(OP_ADVANCE_DISCUSSION)
                w.writeString(command.actorPlayerId.value)
                w.writeInt(command.dayRound)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.ExpireDiscussionTimer -> {
                w.writeByte(OP_EXPIRE_DISCUSSION)
                w.writeInt(command.dayRound)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.CastDayVote -> {
                w.writeByte(OP_CAST_DAY_VOTE)
                w.writeString(command.voterPlayerId.value)
                w.writeInt(command.dayRound)
                writeNullablePlayerId(w, command.targetPlayerId)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.FinalizeDayVoting -> {
                w.writeByte(OP_FINALIZE_DAY_VOTING)
                w.writeInt(command.dayRound)
                w.writeBoolean(command.forceOnTimeout)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.FinishDefense -> {
                w.writeByte(OP_FINISH_DEFENSE)
                w.writeString(command.actorPlayerId.value)
                w.writeInt(command.dayRound)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.CastEliminationVote -> {
                w.writeByte(OP_CAST_ELIMINATION_VOTE)
                w.writeString(command.voterPlayerId.value)
                w.writeInt(command.dayRound)
                w.writeBoolean(command.approveElimination)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.FinalizeEliminationVote -> {
                w.writeByte(OP_FINALIZE_ELIMINATION_VOTE)
                w.writeInt(command.dayRound)
                w.writeBoolean(command.forceOnTimeout)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.CommitDayEliminationResult -> {
                w.writeByte(OP_COMMIT_DAY_ELIMINATION)
                w.writeInt(command.dayRound)
                w.writeString(command.eliminatedPlayerId.value)
                w.writeBoolean(command.revealedRole != null)
                if (command.revealedRole != null) w.writeString(command.revealedRole.wireCode)
                writeNullableBytes(w, command.finalRevealPayload?.let(MafiaRevealPayloadCodec::encode))
                writeNullableBytes(w, command.salt)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.SubmitSealedNightAction -> {
                w.writeByte(OP_SUBMIT_NIGHT_ACTION)
                w.writeString(command.actorPlayerId.value)
                w.writeInt(command.nightRound)
                w.writeBytes(command.sealedActionPayload)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.ExpireNightActionsTimer -> {
                w.writeByte(OP_EXPIRE_NIGHT_ACTIONS)
                w.writeInt(command.nightRound)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.CommitNightResolution -> {
                w.writeByte(OP_COMMIT_NIGHT_RESOLUTION)
                w.writeInt(command.nightRound)
                w.writeBytes(MafiaMorningReportCodec.encode(command.morningReport))
                writeNullableBytes(w, command.sealedDetectiveReport)
                writeNullableBytes(w, command.updatedDealerSealedEnvelope)
                writeNullableBytes(w, command.finalRevealPayload?.let(MafiaRevealPayloadCodec::encode))
                writeNullableBytes(w, command.salt)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.AdvanceAfterMorningReport -> {
                w.writeByte(OP_ADVANCE_MORNING_REPORT)
                w.writeString(command.actorPlayerId.value)
                w.writeInt(command.roundNumber)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.ExpireMorningReportTimer -> {
                w.writeByte(OP_EXPIRE_MORNING_REPORT)
                w.writeInt(command.roundNumber)
                w.writeLong(command.nowLogicalMs)
            }
            is MafiaCommand.CancelDealerUnavailable -> {
                w.writeByte(OP_CANCEL_DEALER_UNAVAILABLE)
                w.writeLong(command.nowLogicalMs)
            }
        }
        return w.toByteArray()
    }

    override fun decodePayload(bytes: ByteArray): MafiaCommand {
        if (bytes.size < 9) {
            throw PayloadEnvelopeCodecException("Truncated JBMF payload (${bytes.size} bytes)")
        }
        val r = GameBinaryReader(bytes)
        val magic = r.readInt()
        if (magic != MAGIC) {
            throw PayloadEnvelopeCodecException("Invalid JBMF magic: 0x${magic.toString(16)}")
        }
        val version = r.readInt()
        if (version != schemaVersion) {
            throw PayloadEnvelopeCodecException("Unsupported JBMF schema version: $version")
        }
        val op = r.readByte()
        val cmd: MafiaCommand = when (op) {
            OP_COMMIT_SEALED_DEAL -> {
                val dealer = PlayerId(r.readString())
                val count = r.readInt()
                if (count !in MafiaConstants.MIN_PLAYERS..MafiaConstants.MAX_PLAYERS) {
                    throw PayloadEnvelopeCodecException("Invalid JBMF sealed cards count: $count")
                }
                val sealedMap = LinkedHashMap<PlayerId, ByteArray>(count)
                repeat(count) {
                    val pid = PlayerId(r.readString())
                    val ct = r.readBytes()
                    if (ct.isEmpty()) {
                        throw PayloadEnvelopeCodecException("Empty HPKE ciphertext in JBMF for ${pid.value}")
                    }
                    sealedMap[pid] = ct
                }
                val dealerEnv = r.readBytes()
                val commitHash = r.readBytes()
                if (commitHash.size != HiddenStateCommitment.HASH_SIZE_BYTES) {
                    throw PayloadEnvelopeCodecException("Invalid JBMF revealCommitmentHash size: ${commitHash.size}")
                }
                val nowMs = r.readLong()
                MafiaCommand.CommitSealedRoleDeal(
                    dealerPlayerId = dealer,
                    sealedRoleCardsByPlayer = sealedMap,
                    dealerSealedRevealEnvelope = dealerEnv,
                    revealCommitmentHash = commitHash,
                    nowLogicalMs = nowMs
                )
            }
            OP_ACK_ROLE_SEEN -> MafiaCommand.AcknowledgeRoleSeen(
                playerId = PlayerId(r.readString()),
                nowLogicalMs = r.readLong()
            )
            OP_EXPIRE_ROLE_GRACE -> MafiaCommand.ExpireRoleRevealGrace(
                nowLogicalMs = r.readLong()
            )
            OP_ADVANCE_DISCUSSION -> MafiaCommand.AdvanceDiscussion(
                actorPlayerId = PlayerId(r.readString()),
                dayRound = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_EXPIRE_DISCUSSION -> MafiaCommand.ExpireDiscussionTimer(
                dayRound = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_CAST_DAY_VOTE -> MafiaCommand.CastDayVote(
                voterPlayerId = PlayerId(r.readString()),
                dayRound = r.readInt(),
                targetPlayerId = readNullablePlayerId(r),
                nowLogicalMs = r.readLong()
            )
            OP_FINALIZE_DAY_VOTING -> MafiaCommand.FinalizeDayVoting(
                dayRound = r.readInt(),
                forceOnTimeout = r.readBoolean(),
                nowLogicalMs = r.readLong()
            )
            OP_FINISH_DEFENSE -> MafiaCommand.FinishDefense(
                actorPlayerId = PlayerId(r.readString()),
                dayRound = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_CAST_ELIMINATION_VOTE -> MafiaCommand.CastEliminationVote(
                voterPlayerId = PlayerId(r.readString()),
                dayRound = r.readInt(),
                approveElimination = r.readBoolean(),
                nowLogicalMs = r.readLong()
            )
            OP_FINALIZE_ELIMINATION_VOTE -> MafiaCommand.FinalizeEliminationVote(
                dayRound = r.readInt(),
                forceOnTimeout = r.readBoolean(),
                nowLogicalMs = r.readLong()
            )
            OP_COMMIT_DAY_ELIMINATION -> {
                val dayRound = r.readInt()
                val eliminated = PlayerId(r.readString())
                val hasRole = r.readBoolean()
                val role = if (hasRole) decodeRole(r.readString()) else null
                val finalReveal = readNullableBytes(r)?.let(MafiaRevealPayloadCodec::decode)
                val salt = readNullableBytes(r)
                val nowMs = r.readLong()
                MafiaCommand.CommitDayEliminationResult(
                    dayRound = dayRound,
                    eliminatedPlayerId = eliminated,
                    revealedRole = role,
                    finalRevealPayload = finalReveal,
                    salt = salt,
                    nowLogicalMs = nowMs
                )
            }
            OP_SUBMIT_NIGHT_ACTION -> {
                val actor = PlayerId(r.readString())
                val nightRound = r.readInt()
                val payload = r.readBytes()
                if (payload.isEmpty()) {
                    throw PayloadEnvelopeCodecException("Empty sealed night action in JBMF for ${actor.value}")
                }
                val nowMs = r.readLong()
                MafiaCommand.SubmitSealedNightAction(
                    actorPlayerId = actor,
                    nightRound = nightRound,
                    sealedActionPayload = payload,
                    nowLogicalMs = nowMs
                )
            }
            OP_EXPIRE_NIGHT_ACTIONS -> MafiaCommand.ExpireNightActionsTimer(
                nightRound = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_COMMIT_NIGHT_RESOLUTION -> {
                val nightRound = r.readInt()
                val report = MafiaMorningReportCodec.decode(r.readBytes())
                val detReport = readNullableBytes(r)
                val updatedDealerEnv = readNullableBytes(r)
                val finalReveal = readNullableBytes(r)?.let(MafiaRevealPayloadCodec::decode)
                val salt = readNullableBytes(r)
                val nowMs = r.readLong()
                MafiaCommand.CommitNightResolution(
                    nightRound = nightRound,
                    morningReport = report,
                    sealedDetectiveReport = detReport,
                    updatedDealerSealedEnvelope = updatedDealerEnv,
                    finalRevealPayload = finalReveal,
                    salt = salt,
                    nowLogicalMs = nowMs
                )
            }
            OP_ADVANCE_MORNING_REPORT -> MafiaCommand.AdvanceAfterMorningReport(
                actorPlayerId = PlayerId(r.readString()),
                roundNumber = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_EXPIRE_MORNING_REPORT -> MafiaCommand.ExpireMorningReportTimer(
                roundNumber = r.readInt(),
                nowLogicalMs = r.readLong()
            )
            OP_CANCEL_DEALER_UNAVAILABLE -> MafiaCommand.CancelDealerUnavailable(
                nowLogicalMs = r.readLong()
            )
            else -> throw PayloadEnvelopeCodecException("Unknown JBMF opCode: $op")
        }
        if (r.hasRemaining()) {
            throw PayloadEnvelopeCodecException("Unexpected trailing bytes in JBMF payload (${r.remaining()})")
        }
        return cmd
    }
}

private fun decodeRole(wireCode: String): MafiaRole =
    MafiaRole.entries.firstOrNull { it.wireCode == wireCode }
        ?: throw PayloadEnvelopeCodecException("Unknown MafiaRole wireCode: $wireCode")

private fun writeNullablePlayerId(w: GameBinaryWriter, pid: PlayerId?) {
    w.writeBoolean(pid != null)
    if (pid != null) w.writeString(pid.value)
}

private fun readNullablePlayerId(r: GameBinaryReader): PlayerId? =
    if (r.readBoolean()) PlayerId(r.readString()) else null

private fun writeNullableBytes(w: GameBinaryWriter, bytes: ByteArray?) {
    w.writeBoolean(bytes != null)
    if (bytes != null) w.writeBytes(bytes)
}

private fun readNullableBytes(r: GameBinaryReader): ByteArray? =
    if (r.readBoolean()) r.readBytes() else null
