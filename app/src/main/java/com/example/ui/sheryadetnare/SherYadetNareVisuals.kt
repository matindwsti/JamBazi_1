package com.example.ui.sheryadetnare

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.sheryadetnare.PoetryCoupletEntry
import com.example.game.sheryadetnare.PoetryDifficulty
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNarePlayerState
import com.example.governance.PlayerId

private val LapisDark = Color(0xFF0E2238)
private val TurquoiseAccent = Color(0xFF209599)
private val AntiqueGold = Color(0xFFD9A441)
private val AntiqueGoldLight = Color(0xFFF6D98B)
private val ParchmentLight = Color(0xFFFFF8E8)
private val ParchmentDark = Color(0xFF192434)
private val InkOnParchmentLight = Color(0xFF241B12)
private val InkOnParchmentDark = Color(0xFFF8F1E1)

@Composable
internal fun SherYadetNareScoreboardStrip(
    turnOrder: List<PlayerId>,
    players: Map<PlayerId, SherYadetNarePlayerState>,
    activePlayerId: PlayerId?,
    botPlayerIds: Set<PlayerId>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        turnOrder.forEach { pid ->
            val ps = players[pid] ?: return@forEach
            val isActive = pid == activePlayerId
            val isBot = pid in botPlayerIds
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isActive) {
                    LapisDark
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                },
                border = BorderStroke(
                    width = if (isActive) 1.8.dp else 1.dp,
                    color = if (isActive) AntiqueGold else MaterialTheme.colorScheme.outlineVariant
                ),
                tonalElevation = if (isActive) 4.dp else 1.dp,
                modifier = Modifier.semantics(mergeDescendants = true) {}
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(AntiqueGoldLight)
                            )
                        }
                        Text(
                            text = if (isBot) "${ps.displayName} (ربات)" else ps.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${PersianDigits.format(ps.score)} امتیاز",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) AntiqueGoldLight else MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TipsAndUpdates,
                                contentDescription = null,
                                tint = if (isActive) Color(0xFF7DD3D6) else TurquoiseAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "راهنمایی: ${PersianDigits.format(ps.hintsRemaining)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) Color.White.copy(alpha = 0.86f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (ps.currentStreak >= 2) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x33F97316)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFFB923C),
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "نوار ${PersianDigits.format(ps.currentStreak)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) Color(0xFFFED7AA) else Color(0xFF9A3412)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SherYadetNareTimerBar(
    remainingSeconds: Int,
    totalSeconds: Int,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalSeconds.coerceAtLeast(1)
    val fraction = (remainingSeconds.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val barColor = when {
        remainingSeconds <= 5 -> Color(0xFFDC2626)
        remainingSeconds <= 10 -> Color(0xFFD97706)
        else -> TurquoiseAccent
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = barColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "زمان باقی‌مانده",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${PersianDigits.format(remainingSeconds)} ثانیه",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = barColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(barColor, AntiqueGold)
                        )
                    )
            )
        }
    }
}

@Composable
internal fun IlluminatedCoupletCard(
    couplet: PoetryCoupletEntry,
    firstHemistich: String,
    secondHemistich: String,
    isRevealed: Boolean,
    roundNumber: Int,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val paperBg = if (isDark) ParchmentDark else ParchmentLight
    val inkColor = if (isDark) InkOnParchmentDark else InkOnParchmentLight
    val highlightColor = if (isRevealed) {
        if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    } else {
        if (isDark) AntiqueGoldLight else Color(0xFFB45309)
    }
    val highlightBg = if (isRevealed) {
        Color(0x2822C55E)
    } else {
        Color(0x33D9A441)
    }
    val difficultyColor = when (couplet.difficulty) {
        PoetryDifficulty.EASY -> Color(0xFF15803D)
        PoetryDifficulty.MEDIUM -> Color(0xFF0E7490)
        PoetryDifficulty.HARD -> Color(0xFFB45309)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = paperBg,
        border = BorderStroke(2.dp, AntiqueGold.copy(alpha = 0.85f)),
        shadowElevation = 6.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle Persian corner filigree drawn via Canvas
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 8.dp.toPx()
                val cornerLen = 18.dp.toPx()
                val stroke = Stroke(width = 1.4.dp.toPx())
                val filigreeColor = AntiqueGold.copy(alpha = 0.55f)
                val corners = listOf(
                    Path().apply {
                        moveTo(inset, inset + cornerLen)
                        lineTo(inset, inset)
                        lineTo(inset + cornerLen, inset)
                    },
                    Path().apply {
                        moveTo(size.width - inset - cornerLen, inset)
                        lineTo(size.width - inset, inset)
                        lineTo(size.width - inset, inset + cornerLen)
                    },
                    Path().apply {
                        moveTo(inset, size.height - inset - cornerLen)
                        lineTo(inset, size.height - inset)
                        lineTo(inset + cornerLen, size.height - inset)
                    },
                    Path().apply {
                        moveTo(size.width - inset - cornerLen, size.height - inset)
                        lineTo(size.width - inset, size.height - inset)
                        lineTo(size.width - inset, size.height - inset - cornerLen)
                    }
                )
                corners.forEach { drawPath(it, color = filigreeColor, style = stroke) }
                drawCircle(
                    color = TurquoiseAccent.copy(alpha = 0.35f),
                    radius = 2.5.dp.toPx(),
                    center = Offset(size.width / 2f, inset)
                )
                drawCircle(
                    color = TurquoiseAccent.copy(alpha = 0.35f),
                    radius = 2.5.dp.toPx(),
                    center = Offset(size.width / 2f, size.height - inset)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header pills: poet + collection & difficulty score badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TurquoiseAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, TurquoiseAccent.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = TurquoiseAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${couplet.poetNameFa} • ${couplet.collection.labelFa}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFF8BE4E7) else Color(0xFF0E5358),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = difficultyColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, difficultyColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${PersianDigits.format(couplet.difficulty.basePoints)}+",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) AntiqueGoldLight else difficultyColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                // Round label
                Text(
                    text = "دور ${PersianDigits.format(roundNumber)} • ${couplet.difficulty.labelFa}",
                    style = MaterialTheme.typography.labelSmall,
                    color = inkColor.copy(alpha = 0.68f)
                )

                // Thin gold divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(1.dp)
                        .background(AntiqueGold.copy(alpha = 0.45f))
                )

                // Classical two-line couplet with highlighted blank or revealed phrase
                val targetToken = if (isRevealed) {
                    couplet.missingPhraseFa
                } else {
                    SherYadetNareConstants.BLANK_MARKER_FA
                }
                Text(
                    text = buildHighlightedHemistich(
                        text = firstHemistich,
                        token = targetToken,
                        inkColor = inkColor,
                        highlightColor = highlightColor,
                        highlightBg = highlightBg
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = inkColor,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = buildHighlightedHemistich(
                        text = secondHemistich,
                        token = targetToken,
                        inkColor = inkColor,
                        highlightColor = highlightColor,
                        highlightBg = highlightBg
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = inkColor,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(1.dp)
                        .background(AntiqueGold.copy(alpha = 0.45f))
                )
            }
        }
    }
}

private fun buildHighlightedHemistich(
    text: String,
    token: String,
    inkColor: Color,
    highlightColor: Color,
    highlightBg: Color
) = buildAnnotatedString {
    val idx = text.indexOf(token)
    if (idx < 0 || token.isEmpty()) {
        withStyle(SpanStyle(color = inkColor)) {
            append(text)
        }
    } else {
        withStyle(SpanStyle(color = inkColor)) {
            append(text.substring(0, idx))
        }
        withStyle(
            SpanStyle(
                color = highlightColor,
                background = highlightBg,
                fontWeight = FontWeight.ExtraBold
            )
        ) {
            append(" $token ")
        }
        withStyle(SpanStyle(color = inkColor)) {
            append(text.substring(idx + token.length))
        }
    }
}
