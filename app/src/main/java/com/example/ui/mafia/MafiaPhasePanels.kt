package com.example.ui.mafia

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPrivateDetectiveReport
import com.example.game.mafia.MafiaPrivateRoleCard
import com.example.game.mafia.MafiaRole
import com.example.game.mafia.MafiaWinnerTeam
import com.example.governance.PlayerId
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.GamePhaseTimerPill
import com.example.ui.components.HoldToRevealSecretCard
import com.example.ui.components.MatchVictoryHeader

internal data class MafiaRoleVisual(
    val icon: ImageVector,
    val accent: Color,
    val teamBg: Color,
)

internal fun mafiaRoleVisual(role: MafiaRole?): MafiaRoleVisual = when (role) {
    MafiaRole.GODFATHER -> MafiaRoleVisual(
        icon = Icons.Rounded.GppMaybe,
        accent = Color(0xFFE05263),
        teamBg = Color(0x3D9E1C31),
    )
    MafiaRole.MAFIA -> MafiaRoleVisual(
        icon = Icons.Rounded.Dangerous,
        accent = Color(0xFFEA6E6E),
        teamBg = Color(0x368F2525),
    )
    MafiaRole.DOCTOR -> MafiaRoleVisual(
        icon = Icons.Rounded.MedicalServices,
        accent = Color(0xFF4CC99B),
        teamBg = Color(0x331D7A58),
    )
    MafiaRole.DETECTIVE -> MafiaRoleVisual(
        icon = Icons.Rounded.Search,
        accent = Color(0xFF6BA6FF),
        teamBg = Color(0x332054A8),
    )
    MafiaRole.SNIPER -> MafiaRoleVisual(
        icon = Icons.Rounded.TrackChanges,
        accent = Color(0xFFF2B652),
        teamBg = Color(0x33996A1E),
    )
    MafiaRole.CITIZEN -> MafiaRoleVisual(
        icon = Icons.Rounded.Shield,
        accent = Color(0xFF8CC4D6),
        teamBg = Color(0x332B5D70),
    )
    null -> MafiaRoleVisual(
        icon = Icons.Rounded.Person,
        accent = Color(0xFFD4A657),
        teamBg = Color(0x28D4A657),
    )
}

internal fun mafiaDisplayName(state: MafiaMatchState, playerId: PlayerId): String =
    state.participants[playerId]?.displayName?.takeIf { it.isNotBlank() } ?: "بازیکن"

@Composable
internal fun MafiaRoleSecretBody(
    mafiaState: MafiaMatchState,
    roleCard: MafiaPrivateRoleCard?,
    detectiveReports: List<MafiaPrivateDetectiveReport>,
) {
    val role = roleCard?.role
    val visual = mafiaRoleVisual(role)

    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(CircleShape)
            .background(visual.teamBg)
            .border(1.4.dp, visual.accent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = visual.icon,
            contentDescription = role?.titleFa ?: "نقش نامشخص",
            tint = visual.accent,
            modifier = Modifier.size(32.dp),
        )
    }
    Text(
        text = role?.titleFa ?: "در حال دریافت نقش...",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.ExtraBold,
        color = Color(0xFFFFF6E8),
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("mafia_revealed_role_title"),
    )
    if (role != null) {
        Surface(
            shape = CircleShape,
            color = visual.teamBg,
            border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.65f)),
        ) {
            Text(
                text = "تیم ${role.team.titleFa}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = visual.accent,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            )
        }
        Text(
            text = role.shortSummaryFa,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE5DAC7),
            textAlign = TextAlign.Center,
        )
    }
    if (roleCard != null && roleCard.mafiaTeammateIds.isNotEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        MafiaTeammatesSection(
            mafiaState = mafiaState,
            teammateIds = roleCard.mafiaTeammateIds,
        )
    }
    if (role == MafiaRole.DETECTIVE && detectiveReports.isNotEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        MafiaDetectiveReportsCard(
            mafiaState = mafiaState,
            reports = detectiveReports,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MafiaTeammatesSection(
    mafiaState: MafiaMatchState,
    teammateIds: List<PlayerId>,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mafia_teammates_box"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0x339E1C31),
        border = BorderStroke(1.dp, Color(0x88E05263)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "هم‌تیمی‌های مافیای شما",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFB2BC),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                teammateIds.forEach { teammateId ->
                    Surface(
                        shape = CircleShape,
                        color = Color(0x55E05263),
                        border = BorderStroke(1.dp, Color(0xAAE05263)),
                        modifier = Modifier.testTag("mafia_teammate_chip_$teammateId"),
                    ) {
                        Text(
                            text = mafiaDisplayName(mafiaState, teammateId),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFEEF0),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MafiaDealingPendingPanel() {
    MafiaGlassCard(modifier = Modifier.testTag("mafia_dealing_pending_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CircularProgressIndicator(
                color = Color(0xFFF0CB7E),
                strokeWidth = 3.dp,
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = "در حال توزیع محرمانه نقش‌ها با رمزنگاری...",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF9F3E9),
                textAlign = TextAlign.Center,
            )
            Text(
                text = "هر بازیکن تنها نقش خودش را پس از رمزگشایی امن روی دستگاه خودش می‌بیند.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFC9C0B1),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun MafiaRoleRevealPanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    roleCard: MafiaPrivateRoleCard?,
    detectiveReports: List<MafiaPrivateDetectiveReport>,
    onAcknowledgeRoleSeen: () -> Unit,
) {
    val visual = mafiaRoleVisual(roleCard?.role)
    val alreadyAcked = localPlayerId in mafiaState.acknowledgedPlayers
    val activeCount = mafiaState.activePlayerIds.size.coerceAtLeast(1)
    val ackedCount = mafiaState.acknowledgedPlayers.intersect(mafiaState.activePlayerIds).size

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GameMomentBanner(
            titleFa = "نقش محرمانه شما آماده است",
            subtitleFa = "مراقب صفحه نمایش باشید؛ پس از مشاهده نقش، دکمه تأیید را بزنید.",
            icon = Icons.Rounded.Lock,
            accentColor = Color(0xFFF0CB7E),
        )

        HoldToRevealSecretCard(
            hiddenTitleFa = "کارت نقش محرمانه",
            hiddenHintFa = "برای دیدن نقش، لمس کنید و نگه دارید",
            accentColor = visual.accent,
            toggleButtonTag = "mafia_role_reveal_toggle",
            cardTag = "mafia_role_secret_card",
            useWaxSealBack = true,
            flipDurationMs = 650,
        ) {
            MafiaRoleSecretBody(
                mafiaState = mafiaState,
                roleCard = roleCard,
                detectiveReports = detectiveReports,
            )
        }

        MafiaGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = Color(0xFFF0CB7E),
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "آمادگی بازیکنان",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFFF4EDE2),
                    )
                }
                Text(
                    text = "${PersianDigits.format(ackedCount)} از ${PersianDigits.format(activeCount)} نفر نقش را دیدند",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF0CB7E),
                    modifier = Modifier.testTag("mafia_ack_progress_text"),
                )
            }
        }

        Button(
            onClick = onAcknowledgeRoleSeen,
            enabled = !alreadyAcked && roleCard != null,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFD4A657),
                contentColor = Color(0xFF1A1308),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("mafia_ack_role_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (alreadyAcked) "منتظر سایر بازیکنان..." else "نقش خود را دیدم",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun MafiaDayDiscussionPanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    remainingMs: Long?,
    onAdvanceDiscussion: () -> Unit,
) {
    val isLocalAlive = localPlayerId in mafiaState.alivePlayerIds
    val hasSkipped = localPlayerId in mafiaState.discussionSkipVotes
    val aliveList = mafiaState.participants.keys.filter { it in mafiaState.alivePlayerIds }
    val deadList = mafiaState.participants.keys.filter { it !in mafiaState.alivePlayerIds }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MafiaRoundBadge(
            text = "روز ${PersianDigits.format(mafiaState.dayRound)} • گفت‌وگو",
            icon = Icons.Rounded.WbSunny,
            accent = Color(0xFFF2B652),
        )

        GamePhaseTimerPill(
            remainingMs = remainingMs,
            totalDurationSec = mafiaState.config.dayDiscussionSeconds,
            labelFa = "زمان گفت‌وگو",
        )

        mafiaState.lastMorningReport?.takeIf { it.summaryFa.isNotBlank() }?.let { report ->
            GameMomentBanner(
                titleFa = if (report.wasQuietNight) "خلاصه صبح: شب آرامی بود" else "خلاصه صبح اخیر",
                subtitleFa = report.summaryFa,
                icon = if (report.wasQuietNight) Icons.Rounded.WbSunny else Icons.Rounded.PersonOff,
                accentColor = if (report.wasQuietNight) Color(0xFF56C29B) else Color(0xFFE05263),
            )
        }

        if (!isLocalAlive) {
            MafiaSpectatorBanner()
        }

        MafiaRosterSection(
            title = "بازیکنان زنده (${PersianDigits.format(aliveList.size)})",
            mafiaState = mafiaState,
            playerIds = aliveList,
            isAlive = true,
        )

        if (deadList.isNotEmpty()) {
            MafiaRosterSection(
                title = "حذف‌شده‌ها (${PersianDigits.format(deadList.size)})",
                mafiaState = mafiaState,
                playerIds = deadList,
                isAlive = false,
            )
        }

        Button(
            onClick = onAdvanceDiscussion,
            enabled = isLocalAlive && !hasSkipped,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE6A853),
                contentColor = Color(0xFF1F1406),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("mafia_advance_discussion_button"),
        ) {
            Icon(imageVector = Icons.Rounded.HowToVote, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (hasSkipped) "درخواست رأی‌گیری ثبت شد" else "رفتن به رأی‌گیری",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun MafiaDayVotingPanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    remainingMs: Long?,
    onCastDayVote: (PlayerId?) -> Unit,
) {
    val isLocalAlive = localPlayerId in mafiaState.alivePlayerIds
    val myCurrentVote = mafiaState.dayVotesByVoter[localPlayerId]
    val hasVoted = localPlayerId in mafiaState.dayVotesByVoter
    var selectedTarget by remember(mafiaState.dayRound, myCurrentVote) {
        mutableStateOf(myCurrentVote)
    }
    val selectableTargets = mafiaState.participants.keys.filter {
        it in mafiaState.alivePlayerIds && it != localPlayerId
    }
    val voteCounts = remember(mafiaState.dayVotesByVoter) {
        mafiaState.dayVotesByVoter.values.filterNotNull().groupingBy { it }.eachCount()
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MafiaRoundBadge(
            text = "روز ${PersianDigits.format(mafiaState.dayRound)} • رأی‌گیری",
            icon = Icons.Rounded.HowToVote,
            accent = Color(0xFFF2B652),
        )

        GamePhaseTimerPill(
            remainingMs = remainingMs,
            totalDurationSec = mafiaState.config.dayVotingSeconds,
            labelFa = "مهلت رأی‌گیری روز",
        )

        if (!isLocalAlive) {
            MafiaSpectatorBanner()
        }

        MafiaGlassCard {
            Text(
                text = "چه کسی مشکوک به مافیا است؟",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFBF5EA),
            )
            Text(
                text = "آراء ثبت‌شده: ${PersianDigits.format(mafiaState.dayVotesByVoter.size)} از ${PersianDigits.format(mafiaState.alivePlayerIds.size)}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFD1C6B4),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                selectableTargets.forEach { targetId ->
                    val isSelected = selectedTarget == targetId
                    val count = voteCounts[targetId] ?: 0
                    MafiaSelectableTargetRow(
                        name = mafiaDisplayName(mafiaState, targetId),
                        badgeText = if (count > 0) "${PersianDigits.format(count)} رأی" else null,
                        selected = isSelected,
                        enabled = isLocalAlive,
                        accent = Color(0xFFF2B652),
                        testTag = "mafia_vote_target_$targetId",
                        onClick = { selectedTarget = targetId },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = { onCastDayVote(null) },
                enabled = isLocalAlive,
                border = BorderStroke(1.2.dp, Color(0x88E6D7BE)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("mafia_abstain_vote_button"),
            ) {
                Text(
                    text = if (hasVoted && myCurrentVote == null) "رأی سفید ثبت شد" else "رأی سفید",
                    color = Color(0xFFF3E9D8),
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Button(
                onClick = { selectedTarget?.let { onCastDayVote(it) } },
                enabled = isLocalAlive && selectedTarget != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE6A853),
                    contentColor = Color(0xFF1F1406),
                ),
                modifier = Modifier
                    .weight(1.3f)
                    .heightIn(min = 52.dp)
                    .testTag("mafia_cast_vote_button"),
            ) {
                Text(
                    text = "ثبت رأی",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
internal fun MafiaDefensePanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    remainingMs: Long?,
    onFinishDefense: () -> Unit,
) {
    val nomineeId = mafiaState.defenseSpeakerPlayerId ?: mafiaState.nominatedPlayerId
    val nomineeName = nomineeId?.let { mafiaDisplayName(mafiaState, it) } ?: "متهم"
    val isLocalNominee = nomineeId == localPlayerId

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MafiaRoundBadge(
            text = "دفاعیه روز ${PersianDigits.format(mafiaState.dayRound)}",
            icon = Icons.Rounded.RecordVoiceOver,
            accent = Color(0xFFF0A83C),
        )

        GamePhaseTimerPill(
            remainingMs = remainingMs,
            totalDurationSec = mafiaState.config.defenseSeconds,
            labelFa = "زمان دفاعیه",
        )

        GameMomentBanner(
            titleFa = "نوبت دفاعیه: $nomineeName",
            subtitleFa = if (isLocalNominee) {
                "شما بیشترین رأی روز را آورده‌اید؛ دفاع خود را مطرح کنید و سپس دکمه پایان دفاعیه را بزنید."
            } else {
                "به صحبت‌های $nomineeName گوش دهید تا برای رأی‌گیری نهایی حذف تصمیم بگیرید."
            },
            icon = Icons.Rounded.Gavel,
            accentColor = Color(0xFFF0A83C),
        )

        if (isLocalNominee) {
            Button(
                onClick = onFinishDefense,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF0A83C),
                    contentColor = Color(0xFF1F1406),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("mafia_finish_defense_button"),
            ) {
                Text(
                    text = "پایان دفاعیه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
internal fun MafiaEliminationVotePanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    remainingMs: Long?,
    onCastEliminationVote: (Boolean) -> Unit,
) {
    val nomineeId = mafiaState.nominatedPlayerId
    val nomineeName = nomineeId?.let { mafiaDisplayName(mafiaState, it) } ?: "نامزد"
    val canVote = localPlayerId in mafiaState.alivePlayerIds && localPlayerId != nomineeId
    val myVote = mafiaState.eliminationVotesByVoter[localPlayerId]
    val yesCount = mafiaState.eliminationVotesByVoter.values.count { it }
    val noCount = mafiaState.eliminationVotesByVoter.values.count { !it }
    val eligibleCount = (mafiaState.alivePlayerIds - setOfNotNull(nomineeId)).size

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MafiaRoundBadge(
            text = "رأی‌گیری نهایی حذف • روز ${PersianDigits.format(mafiaState.dayRound)}",
            icon = Icons.Rounded.Gavel,
            accent = Color(0xFFE05263),
        )

        GamePhaseTimerPill(
            remainingMs = remainingMs,
            totalDurationSec = mafiaState.config.dayVotingSeconds,
            labelFa = "مهلت رأی حذف",
        )

        GameMomentBanner(
            titleFa = "تصمیم درباره $nomineeName",
            subtitleFa = "آیا با حذف این بازیکن موافق هستید؟ (${PersianDigits.format(mafiaState.eliminationVotesByVoter.size)} از ${PersianDigits.format(eligibleCount)} رأی)",
            icon = Icons.Rounded.Gavel,
            accentColor = Color(0xFFE05263),
        )

        if (!canVote) {
            MafiaGlassCard {
                Text(
                    text = if (localPlayerId == nomineeId) {
                        "شما نامزد حذف هستید و در این رأی‌گیری شرکت نمی‌کنید."
                    } else {
                        "شما در حال تماشای رأی‌گیری هستید."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD9CDBD),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MafiaDecisionVoteCard(
                title = "حذف شود",
                count = yesCount,
                icon = Icons.Rounded.ThumbDown,
                accent = Color(0xFFE05263),
                selected = myVote == true,
                enabled = canVote,
                testTag = "mafia_elim_vote_yes",
                modifier = Modifier.weight(1f),
                onClick = { onCastEliminationVote(true) },
            )
            MafiaDecisionVoteCard(
                title = "بماند",
                count = noCount,
                icon = Icons.Rounded.ThumbUp,
                accent = Color(0xFF4CC99B),
                selected = myVote == false,
                enabled = canVote,
                testTag = "mafia_elim_vote_no",
                modifier = Modifier.weight(1f),
                onClick = { onCastEliminationVote(false) },
            )
        }
    }
}

@Composable
internal fun MafiaNightActionsPanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    roleCard: MafiaPrivateRoleCard?,
    detectiveReports: List<MafiaPrivateDetectiveReport>,
    remainingMs: Long?,
    onSubmitNightAction: (MafiaNightActionType, PlayerId?) -> Unit,
) {
    val isLocalAlive = localPlayerId in mafiaState.alivePlayerIds
    val hasSubmitted = localPlayerId in mafiaState.sealedNightActionsByPlayer
    val role = roleCard?.role
    val visual = mafiaRoleVisual(role)
    val teammates = roleCard?.mafiaTeammateIds.orEmpty().toSet()

    val validTargets = remember(mafiaState.alivePlayerIds, role, teammates, localPlayerId) {
        mafiaState.participants.keys.filter { candidate ->
            if (candidate !in mafiaState.alivePlayerIds) return@filter false
            when (role) {
                MafiaRole.GODFATHER, MafiaRole.MAFIA ->
                    candidate != localPlayerId && candidate !in teammates
                MafiaRole.DOCTOR -> true
                MafiaRole.DETECTIVE -> candidate != localPlayerId
                MafiaRole.SNIPER -> candidate != localPlayerId
                MafiaRole.CITIZEN, null -> false
            }
        }
    }
    var selectedTarget by remember(mafiaState.dayRound, role) { mutableStateOf<PlayerId?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MafiaRoundBadge(
            text = "شب ${PersianDigits.format(mafiaState.dayRound)} • عملیات مخفی",
            icon = Icons.Rounded.NightsStay,
            accent = Color(0xFF8FB4FF),
        )

        GamePhaseTimerPill(
            remainingMs = remainingMs,
            totalDurationSec = mafiaState.config.nightActionsSeconds,
            labelFa = "مهلت فاز شب",
        )

        when {
            !isLocalAlive -> MafiaSpectatorBanner()
            hasSubmitted -> {
                MafiaGlassCard(modifier = Modifier.testTag("mafia_night_submitted_card")) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF4CC99B),
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "اکشن شب شما به‌صورت رمزنگاری‌شده ثبت شد — منتظر سایر بازیکنان...",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF6EFE3),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "${PersianDigits.format(mafiaState.sealedNightActionsByPlayer.size)} از ${PersianDigits.format(mafiaState.alivePlayerIds.size)} بسته شب دریافت شده",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC9C0B1),
                        )
                    }
                }
            }
            role == MafiaRole.CITIZEN || role == null -> {
                MafiaGlassCard(modifier = Modifier.testTag("mafia_citizen_sleep_card")) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = Color(0xFF9EB9F5),
                            modifier = Modifier.size(42.dp),
                        )
                        Text(
                            text = "شهروند در شب بیدار نیست — برای حفظ محرمانگی شبکه، بسته خواب را ثبت کنید",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF4EDE2),
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = { onSubmitNightAction(MafiaNightActionType.CITIZEN_SLEEP, null) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF567AD1),
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("mafia_submit_citizen_sleep_button"),
                        ) {
                            Text(
                                text = "ثبت بسته خواب شب",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            else -> {
                val (promptTitle, hintText, actionType) = when (role) {
                    MafiaRole.GODFATHER, MafiaRole.MAFIA -> Triple(
                        "انتخاب هدف شلیک مافیا",
                        if (role == MafiaRole.GODFATHER) {
                            "رأی شما در صورت تساوی تیم مافیا تعیین‌کننده نهایی است."
                        } else {
                            "یک شهروند زنده را برای رأی تیم مافیا انتخاب کنید."
                        },
                        MafiaNightActionType.MAFIA_VOTE_KILL,
                    )
                    MafiaRole.DOCTOR -> Triple(
                        "انتخاب بازیکن برای نجات",
                        buildString {
                            append("حداکثر خودنجاتی: ${PersianDigits.format(mafiaState.config.doctorMaxSelfSaves)} بار.")
                            if (mafiaState.config.preventConsecutiveDoctorSave) {
                                append(" نجات دو شب پیاپی یک بازیکن مجاز نیست.")
                            }
                        },
                        MafiaNightActionType.DOCTOR_SAVE,
                    )
                    MafiaRole.DETECTIVE -> Triple(
                        "استعلام محرمانه یک بازیکن",
                        "پاسخ کارآگاه به‌صورت رمزنگاری‌شده فقط روی دستگاه شما نمایش داده می‌شود.",
                        MafiaNightActionType.DETECTIVE_INSPECT,
                    )
                    MafiaRole.SNIPER -> Triple(
                        "تصمیم تک‌تیرانداز (تک‌تیر)",
                        "در کل بازی تنها یک تیر دارید. شلیک اشتباه به شهروند باعث حذف خودتان می‌شود.",
                        MafiaNightActionType.SNIPER_SHOOT,
                    )
                    MafiaRole.CITIZEN -> Triple("", "", MafiaNightActionType.CITIZEN_SLEEP)
                }

                if (role == MafiaRole.DETECTIVE && detectiveReports.isNotEmpty()) {
                    MafiaDetectiveReportsCard(
                        mafiaState = mafiaState,
                        reports = detectiveReports,
                    )
                }

                MafiaGlassCard {
                    Text(
                        text = promptTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = visual.accent,
                    )
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD6CCBC),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        validTargets.forEach { targetId ->
                            val isSelf = targetId == localPlayerId
                            MafiaSelectableTargetRow(
                                name = if (isSelf) {
                                    "${mafiaDisplayName(mafiaState, targetId)} (خودتان)"
                                } else {
                                    mafiaDisplayName(mafiaState, targetId)
                                },
                                badgeText = null,
                                selected = selectedTarget == targetId,
                                enabled = true,
                                accent = visual.accent,
                                testTag = "mafia_night_target_$targetId",
                                onClick = { selectedTarget = targetId },
                            )
                        }
                    }
                }

                Button(
                    onClick = { selectedTarget?.let { onSubmitNightAction(actionType, it) } },
                    enabled = selectedTarget != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = visual.accent,
                        contentColor = Color(0xFF10131C),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("mafia_submit_night_action_button"),
                ) {
                    Text(
                        text = "ثبت رمزنگاری‌شده اقدام شب",
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (role == MafiaRole.SNIPER) {
                    OutlinedButton(
                        onClick = { onSubmitNightAction(MafiaNightActionType.CITIZEN_SLEEP, null) },
                        border = BorderStroke(1.2.dp, Color(0x88F2B652)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("mafia_sniper_hold_button"),
                    ) {
                        Text(
                            text = "شلیک نمی‌کنم (نگه داشتن تیر)",
                            color = Color(0xFFF6D99C),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MafiaDetectiveReportsCard(
    mafiaState: MafiaMatchState,
    reports: List<MafiaPrivateDetectiveReport>,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mafia_detective_reports_card"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0x332054A8),
        border = BorderStroke(1.dp, Color(0x886BA6FF)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Color(0xFF8FB4FF),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "سابقه استعلام‌های محرمانه کارآگاه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDCE8FF),
                )
            }
            reports.sortedBy { it.nightRound }.forEach { report ->
                val targetName = mafiaDisplayName(mafiaState, report.targetPlayerId)
                val resultColor = if (report.isMafiaResult) Color(0xFFFF7A8A) else Color(0xFF6FE0B4)
                val resultLabel = if (report.isMafiaResult) "مافیا" else "شهروند / غیرمافیا"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "شب ${PersianDigits.format(report.nightRound)}: $targetName",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFF0F4FF),
                    )
                    Surface(
                        shape = CircleShape,
                        color = resultColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, resultColor.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = resultLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = resultColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MafiaPendingResolvePanel() {
    MafiaGlassCard(modifier = Modifier.testTag("mafia_pending_resolve_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CircularProgressIndicator(
                color = Color(0xFFF0CB7E),
                strokeWidth = 3.dp,
                modifier = Modifier.size(42.dp),
            )
            Text(
                text = "در حال پردازش نتیجه...",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFF5E6),
            )
            Text(
                text = "تأیید و بازگشایی امن نتیجه توسط اجماع شبکه در حال انجام است.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFC9C0B1),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun MafiaMorningReportPanel(
    mafiaState: MafiaMatchState,
    remainingMs: Long?,
    onAdvanceMorningReport: () -> Unit,
) {
    val report = mafiaState.lastMorningReport
    val isQuiet = report == null || report.wasQuietNight || report.eliminatedPlayerIds.isEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MafiaRoundBadge(
            text = "گزارش صبح روز ${PersianDigits.format(mafiaState.dayRound)}",
            icon = Icons.Rounded.WbSunny,
            accent = if (isQuiet) Color(0xFF4CC99B) else Color(0xFFE05263),
        )

        GamePhaseTimerPill(
            remainingMs = remainingMs,
            totalDurationSec = (mafiaState.config.morningReportDurationMs / 1000L).toInt().coerceAtLeast(1),
            labelFa = "نمایش گزارش صبح",
        )

        GameMomentBanner(
            titleFa = if (isQuiet) "شب آرامی بود — کسی حذف نشد" else "خسارت شب گذشته",
            subtitleFa = report?.summaryFa?.takeIf { it.isNotBlank() }
                ?: if (isQuiet) "شهر در آرامش بیدار شد." else "بازیکنان زیر از بازی خارج شدند.",
            icon = if (isQuiet) Icons.Rounded.WbSunny else Icons.Rounded.PersonOff,
            accentColor = if (isQuiet) Color(0xFF4CC99B) else Color(0xFFE05263),
            modifier = Modifier.testTag("mafia_morning_banner"),
        )

        if (!isQuiet) {
            MafiaGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    report.eliminatedPlayerIds.forEach { eliminatedId ->
                        val revealed = report.revealedRolesByPlayerId[eliminatedId]
                        val visual = mafiaRoleVisual(revealed)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x33E05263))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonOff,
                                    contentDescription = null,
                                    tint = Color(0xFFFF8896),
                                )
                                Text(
                                    text = mafiaDisplayName(mafiaState, eliminatedId),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF0F2),
                                )
                            }
                            if (revealed != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = visual.teamBg,
                                    border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.7f)),
                                ) {
                                    Text(
                                        text = revealed.titleFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = visual.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = onAdvanceMorningReport,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE6A853),
                contentColor = Color(0xFF1F1406),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("mafia_advance_morning_button"),
        ) {
            Text(
                text = "شروع روز جدید",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun MafiaFinishedResultsPanel(
    mafiaState: MafiaMatchState,
    onReturnToLobby: () -> Unit,
) {
    val winner = mafiaState.winnerTeam
    val headerTitle = when (winner) {
        MafiaWinnerTeam.CITIZENS -> "شهروندان پیروز شدند!"
        MafiaWinnerTeam.MAFIA -> "مافیا پیروز شد!"
        null -> "پایان مسابقه مافیا"
    }
    val headerAccent = when (winner) {
        MafiaWinnerTeam.CITIZENS -> Color(0xFF4CC99B)
        MafiaWinnerTeam.MAFIA -> Color(0xFFE05263)
        null -> Color(0xFFF0CB7E)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MatchVictoryHeader(
            titleFa = headerTitle,
            subtitleFa = "پایان در روز ${PersianDigits.format(mafiaState.dayRound)} • افشای کامل نقش‌ها",
            accentColor = headerAccent,
            icon = Icons.Rounded.EmojiEvents,
            modifier = Modifier.testTag("mafia_victory_header"),
        )

        MafiaGlassCard(modifier = Modifier.testTag("mafia_final_roster_card")) {
            Text(
                text = "فهرست نهایی نقش‌ها",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFF5E6),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mafiaState.participants.keys.forEach { playerId ->
                    val role = mafiaState.finalRevealedRolesByPlayerId[playerId]
                    val visual = mafiaRoleVisual(role)
                    val isAlive = playerId in mafiaState.alivePlayerIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mafia_final_player_$playerId"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAlive) Color(0xCC192131) else Color(0x99121620),
                        border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = visual.icon,
                                    contentDescription = null,
                                    tint = visual.accent,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column {
                                    Text(
                                        text = mafiaDisplayName(mafiaState, playerId),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF9F3E9),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isAlive) "زنده" else "حذف‌شده",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isAlive) Color(0xFF6FE0B4) else Color(0xFFFF8C9A),
                                    )
                                }
                            }
                            if (role != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = visual.teamBg,
                                    border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.65f)),
                                ) {
                                    Text(
                                        text = role.titleFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = visual.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (mafiaState.morningReportsHistory.isNotEmpty()) {
            MafiaGlassCard {
                Text(
                    text = "مرور شب‌های گذشته",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF0CB7E),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    mafiaState.morningReportsHistory.forEach { entry ->
                        val text = entry.summaryFa.ifBlank {
                            if (entry.wasQuietNight) "شب آرامی بود" else "حذف ثبت شد"
                        }
                        Text(
                            text = "شب ${PersianDigits.format(entry.roundNumber)}: $text",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDCD2C2),
                        )
                    }
                }
            }
        }

        Button(
            onClick = onReturnToLobby,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFD4A657),
                contentColor = Color(0xFF1A1308),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("mafia_return_to_lobby_button"),
        ) {
            Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "بازگشت به لابی / بازی مجدد",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun MafiaGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xD6121724),
        border = BorderStroke(1.dp, Color(0x38F0CB7E)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
private fun MafiaRoundBadge(
    text: String,
    icon: ImageVector,
    accent: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = accent.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFF5E6),
                )
            }
        }
    }
}

@Composable
private fun MafiaSpectatorBanner() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mafia_spectator_banner"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0x403D1822),
        border = BorderStroke(1.dp, Color(0x88E05263)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.PersonOff,
                contentDescription = null,
                tint = Color(0xFFFF96A3),
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "شما حذف شده‌اید و در حال تماشای ادامه بازی هستید.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFFFE5E8),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MafiaRosterSection(
    title: String,
    mafiaState: MafiaMatchState,
    playerIds: List<PlayerId>,
    isAlive: Boolean,
) {
    MafiaGlassCard {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (isAlive) Color(0xFF6FE0B4) else Color(0xFFFF96A3),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            playerIds.forEach { playerId ->
                val revealed = mafiaState.eliminatedHistory.firstOrNull { it.playerId == playerId }?.revealedRole
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isAlive) Color(0xCC1C2636) else Color(0x8018161C),
                    border = BorderStroke(
                        1.dp,
                        if (isAlive) Color(0x5556C29B) else Color(0x44E05263),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (isAlive) Icons.Rounded.Person else Icons.Rounded.PersonOff,
                            contentDescription = null,
                            tint = if (isAlive) Color(0xFF7CE6BD) else Color(0xFFE88692),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (revealed != null) {
                                "${mafiaDisplayName(mafiaState, playerId)} (${revealed.titleFa})"
                            } else {
                                mafiaDisplayName(mafiaState, playerId)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isAlive) Color(0xFFF6F1E8) else Color(0xFFD1BFC3),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MafiaSelectableTargetRow(
    name: String,
    badgeText: String?,
    selected: Boolean,
    enabled: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.24f) else Color(0xB3192030),
        animationSpec = tween(durationMillis = 180),
        label = "target_row_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else Color(0x33FFFFFF),
        animationSpec = tween(durationMillis = 180),
        label = "target_row_border",
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.Person,
                    contentDescription = null,
                    tint = if (selected) accent else Color(0xFFC9C0B1),
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = Color(0xFFF9F3E9),
                )
            }
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.28f),
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.92f)),
                    shadowElevation = 6.dp,
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFF8E8),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MafiaDecisionVoteCard(
    title: String,
    count: Int,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 108.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) accent.copy(alpha = 0.28f) else Color(0xCC161B29),
        border = BorderStroke(if (selected) 2.dp else 1.2.dp, accent.copy(alpha = if (selected) 1f else 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFFF5E6),
            )
            Text(
                text = "${PersianDigits.format(count)} رأی",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
    }
}
