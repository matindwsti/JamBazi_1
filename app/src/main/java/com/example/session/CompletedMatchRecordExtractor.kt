package com.example.session

import com.example.core.gameapi.GameRegistry
import com.example.domain.model.PartyMatchPlayerRecord
import com.example.domain.model.PartyMatchRecord
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.game.codenames.CodenamesConstants
import com.example.game.codenames.CodenamesPhase
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.dotsandboxes.DotsAndBoxesPhase
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.esmfamil.EsmFamilRoundPhase
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.game.hokm.HokmConstants
import com.example.game.hokm.HokmPhase
import com.example.game.khafashi.KhafashiConstants
import com.example.game.khafashi.KhafashiPhase
import com.example.game.mensch.MenschConstants
import com.example.game.mensch.MenschPhase
import com.example.game.spy.SpyConstants
import com.example.game.spy.SpyRoundPhase
import com.example.game.uno.UnoConstants
import com.example.game.uno.UnoPhase
import com.example.game.yogi.YogiConstants
import com.example.game.yogi.YogiPhase
import com.example.governance.PlayerId

/**
 * استخراج‌کننده یکنواخت رکورد مسابقه پایان‌یافته برای ذخیره در «جام دورهمی و آمار» (تمامی ۹ بازی).
 */
object CompletedMatchRecordExtractor {

    fun extractIfFinished(
        snapshot: LiveSessionUiSnapshot,
        gameRegistry: GameRegistry,
        finishedAtEpochMs: Long = System.currentTimeMillis()
    ): PartyMatchRecord? {
        val room = snapshot.roomState
        val roomId = (snapshot.roomId ?: room.roomId)?.value ?: return null

        val extracted: Triple<String, List<PlayerMatchStanding>, Map<PlayerId, GameParticipantSnapshot>>? = when {
            snapshot.activeEsmFamilState?.phase == EsmFamilRoundPhase.MATCH_FINISHED ->
                Triple(EsmFamilConstants.GAME_ID, snapshot.activeEsmFamilState.standings, snapshot.activeEsmFamilState.participants)
            snapshot.activeDotsAndBoxesState?.phase == DotsAndBoxesPhase.MATCH_FINISHED ->
                Triple(DotsAndBoxesConstants.GAME_ID, snapshot.activeDotsAndBoxesState.standings, snapshot.activeDotsAndBoxesState.participants)
            snapshot.activeSpyState?.phase == SpyRoundPhase.MATCH_FINISHED ->
                Triple(SpyConstants.GAME_ID, snapshot.activeSpyState.standings, snapshot.activeSpyState.participants)
            snapshot.activeCodenamesState?.phase == CodenamesPhase.MATCH_FINISHED ->
                Triple(CodenamesConstants.GAME_ID, snapshot.activeCodenamesState.standings, snapshot.activeCodenamesState.participants)
            snapshot.activeUnoState?.phase == UnoPhase.MATCH_FINISHED ->
                Triple(UnoConstants.GAME_ID, snapshot.activeUnoState.standings, emptyMap())
            snapshot.activeHaftKhabisState?.phase == HaftKhabisPhase.MATCH_FINISHED ->
                Triple(HaftKhabisConstants.GAME_ID, snapshot.activeHaftKhabisState.standings, emptyMap())
            snapshot.activeChaharBargState?.phase == ChaharBargPhase.MATCH_FINISHED ->
                Triple(ChaharBargConstants.GAME_ID, snapshot.activeChaharBargState.standings, emptyMap())
            snapshot.activeHokmState?.phase == HokmPhase.MATCH_FINISHED ->
                Triple(HokmConstants.GAME_ID, snapshot.activeHokmState.standings, emptyMap())
            snapshot.activeKhafashiState?.phase == KhafashiPhase.MATCH_FINISHED ->
                Triple(KhafashiConstants.GAME_ID, snapshot.activeKhafashiState.standings, snapshot.activeKhafashiState.participants)
            snapshot.activeYogiState?.phase == YogiPhase.MATCH_FINISHED ->
                Triple(YogiConstants.GAME_ID, snapshot.activeYogiState.standings, snapshot.activeYogiState.participants)
            snapshot.activeMenschState?.phase == MenschPhase.MATCH_OVER ->
                Triple(MenschConstants.GAME_ID, snapshot.activeMenschState.standings, snapshot.activeMenschState.participants)
            else -> null
        }

        val (gameId, standings, participants) = extracted ?: return null
        if (standings.isEmpty()) return null

        val titleFa = gameRegistry.findById(gameId)?.metadata?.titleFa ?: gameId
        val matchKey = "$roomId:$gameId:m${room.completedMatchCount}"
        val players = standings.map { st ->
            val name = participants[st.playerId]?.displayName
                ?: room.participants[st.playerId]?.displayName
                ?: st.playerId.value
            val avatarToken = snapshot.participantAvatars[st.playerId]
                ?: if (st.playerId == snapshot.localPlayerId) snapshot.localAvatarToken else ""
            PartyMatchPlayerRecord(
                playerId = st.playerId.value,
                displayNameFa = name,
                avatarToken = avatarToken,
                totalScore = st.totalScore,
                rank = st.rank,
                isWinner = st.rank == 1
            )
        }
        return PartyMatchRecord(
            matchKey = matchKey,
            roomId = roomId,
            gameId = gameId,
            gameTitleFa = titleFa,
            finishedAtEpochMs = finishedAtEpochMs,
            players = players
        )
    }
}
