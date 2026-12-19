package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SentimentSatisfiedAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.identity.PlayerId
import com.example.session.FloatingTabletopEmote
import com.example.session.TabletopEmoteDefinition
import com.example.session.TabletopEmotes
import com.example.ui.carddeck.partitionPeripheralOpponents
import com.example.ui.carddeck.rotateOpponentsFromLocal
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.theme.SaffronGold
import kotlin.math.roundToInt

@Stable
data class TabletopEmotesHostState(
    val activeEmotes: List<FloatingTabletopEmote> = emptyList(),
    val onSendEmote: (String) -> Unit = {}
)

val LocalTabletopEmotes = compositionLocalOf<TabletopEmotesHostState?> { null }

/**
 * Compact circular trigger button tucked cleanly alongside the bottom live status pill.
 */
@Composable
fun TabletopEmoteTriggerButton(
    isOpen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val hostState = LocalTabletopEmotes.current ?: return
    val haptics = rememberTabletopHaptics()
    val sizeDp = if (compact) 30.dp else 34.dp
    val iconDp = if (compact) 16.dp else 18.dp
    // Reference hostState cleanly so Compose tracks composition state changes without lint warnings.
    val hasActive = hostState.activeEmotes.isNotEmpty()
    Surface(
        shape = CircleShape,
        color = if (isOpen) SaffronGold else Color(0xCC0A0F1A),
        border = BorderStroke(
            width = if (isOpen || hasActive) 1.1.dp else 0.8.dp,
            color = if (isOpen) SaffronGold else Color(0x55E7C56E)
        ),
        shadowElevation = 3.dp,
        modifier = modifier.size(sizeDp)
    ) {
        IconButton(
            onClick = {
                haptics.lightTap()
                onToggle()
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("tabletop_emote_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.SentimentSatisfiedAlt,
                contentDescription = "کل‌کل سریع روی میز",
                tint = if (isOpen) Color(0xFF1A1404) else Color(0xFFFBE6A2),
                modifier = Modifier.size(iconDp)
            )
        }
    }
}

/**
 * Floating pill strip and seat-anchored animated speech bubbles for quick tabletop emotes.
 * Uses only bounded finite Animatable transitions (never rememberInfiniteTransition).
 */
@Composable
fun BoxScope.TabletopEmoteOverlayLayer(
    localPlayerId: PlayerId,
    seatOrder: List<PlayerId>,
    isStripOpen: Boolean,
    onDismissStrip: () -> Unit,
    peripheralSeatLayout: Boolean = true,
    topClearance: Dp = 54.dp,
    bottomStripClearance: Dp = 112.dp,
    bottomBubbleClearance: Dp = 122.dp,
    compactViewport: Boolean = false
) {
    val hostState = LocalTabletopEmotes.current ?: return
    val haptics = rememberTabletopHaptics()

    val opponents = remember(seatOrder, localPlayerId) {
        rotateOpponentsFromLocal(seatOrder, localPlayerId)
    }
    val partition = remember(opponents) {
        partitionPeripheralOpponents(opponents)
    }

    // Floating bubbles anchored to each player's seat
    hostState.activeEmotes.forEach { emote ->
        key(emote.id) {
            val scaleAnim = remember(emote.id) { Animatable(0.72f) }
            val alphaAnim = remember(emote.id) { Animatable(0f) }
            LaunchedEffect(emote.id) {
                scaleAnim.snapTo(0.72f)
                alphaAnim.snapTo(0f)
                alphaAnim.animateTo(1f, animationSpec = tween(150, easing = FastOutSlowInEasing))
                scaleAnim.animateTo(
                    1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }

            val anchorInfo = remember(
                emote.senderPlayerId,
                localPlayerId,
                peripheralSeatLayout,
                partition,
                seatOrder
            ) {
                resolveEmoteBubblePlacement(
                    senderId = emote.senderPlayerId,
                    localId = localPlayerId,
                    peripheralSeatLayout = peripheralSeatLayout,
                    rightSeat = partition.rightSeat,
                    leftSeat = partition.leftSeat,
                    topArcSeats = partition.topArcSeats,
                    seatOrder = seatOrder
                )
            }

            val cleanName = emote.senderDisplayName
                .replace("(ربات)", "")
                .trim()
                .take(10)

            val horizontalPadding = PaddingValues(
                start = if (anchorInfo.alignment == Alignment.CenterStart) (if (compactViewport) 44.dp else 54.dp) else 10.dp,
                end = if (anchorInfo.alignment == Alignment.CenterEnd) (if (compactViewport) 44.dp else 54.dp) else 10.dp,
                top = if (anchorInfo.alignment == Alignment.TopCenter) topClearance else 0.dp,
                bottom = if (anchorInfo.alignment == Alignment.BottomCenter) bottomBubbleClearance else 0.dp
            )

            Box(
                modifier = Modifier
                    .align(anchorInfo.alignment)
                    .padding(horizontalPadding)
                    .offset {
                        IntOffset(
                            x = (anchorInfo.horizontalNudgeDp.dp.toPx()).roundToInt(),
                            y = 0
                        )
                    }
                    .zIndex(42f)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        alpha = alphaAnim.value
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xEC0C1322),
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.85f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .widthIn(max = if (compactViewport) 172.dp else 210.dp)
                        .testTag("tabletop_emote_bubble_${emote.senderPlayerId.value}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = emote.emoji,
                            fontSize = if (compactViewport) 14.sp else 16.sp
                        )
                        val showNamePrefix = anchorInfo.showSenderPrefix && cleanName.isNotEmpty()
                        Text(
                            text = if (showNamePrefix) "$cleanName: ${emote.phraseFa}" else emote.phraseFa,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compactViewport) 10.sp else 11.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFF8E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // Horizontal quick banter picker strip floating neatly above bottom hand / controls
    AnimatedVisibility(
        visible = isStripOpen,
        enter = fadeIn(tween(140)) + scaleIn(tween(150), initialScale = 0.92f),
        exit = fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.95f),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(
                start = 10.dp,
                end = 10.dp,
                bottom = bottomStripClearance
            )
            .zIndex(48f)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xF00B111E),
            border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.72f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("tabletop_emote_strip")
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabletopEmotes.ALL.forEach { item: TabletopEmoteDefinition ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1A2538),
                        border = BorderStroke(0.8.dp, Color(0x45FFFFFF)),
                        modifier = Modifier
                            .clickable {
                                haptics.lightTap()
                                hostState.onSendEmote(item.id)
                                onDismissStrip()
                            }
                            .testTag("emote_option_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = item.emoji, fontSize = 15.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = item.phraseFa,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (compactViewport) 10.5.sp else 11.5.sp
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFF3F6FC),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class EmoteBubblePlacement(
    val alignment: Alignment,
    val horizontalNudgeDp: Float = 0f,
    val showSenderPrefix: Boolean = false
)

private fun resolveEmoteBubblePlacement(
    senderId: PlayerId,
    localId: PlayerId,
    peripheralSeatLayout: Boolean,
    rightSeat: PlayerId?,
    leftSeat: PlayerId?,
    topArcSeats: List<PlayerId>,
    seatOrder: List<PlayerId>
): EmoteBubblePlacement {
    if (senderId == localId) {
        return EmoteBubblePlacement(alignment = Alignment.BottomCenter, showSenderPrefix = false)
    }
    if (!peripheralSeatLayout) {
        val others = seatOrder.filter { it != localId }
        val idx = others.indexOf(senderId).coerceAtLeast(0)
        val count = others.size.coerceAtLeast(1)
        val nudge = if (count == 1) 0f else ((idx - (count - 1) / 2f) * 68f)
        return EmoteBubblePlacement(
            alignment = Alignment.TopCenter,
            horizontalNudgeDp = nudge,
            showSenderPrefix = true
        )
    }
    return when {
        rightSeat == senderId -> EmoteBubblePlacement(
            alignment = Alignment.CenterEnd,
            showSenderPrefix = false
        )
        leftSeat == senderId -> EmoteBubblePlacement(
            alignment = Alignment.CenterStart,
            showSenderPrefix = false
        )
        else -> {
            val idx = topArcSeats.indexOf(senderId).coerceAtLeast(0)
            val count = topArcSeats.size.coerceAtLeast(1)
            val nudge = if (count <= 1) 0f else ((idx - (count - 1) / 2f) * 64f)
            EmoteBubblePlacement(
                alignment = Alignment.TopCenter,
                horizontalNudgeDp = nudge,
                showSenderPrefix = count > 1
            )
        }
    }
}
