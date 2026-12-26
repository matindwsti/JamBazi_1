package com.example.ui.sheryadetnare

import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.sheryadetnare.audio.SongStructureAnalysis
import com.example.game.sheryadetnare.audio.SongTrackItem
import com.example.ui.motion.Card3DFlip
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

internal val VinylDark = Color(0xFF0E1726)
internal val VinylTurquoise = Color(0xFF209599)
internal val VinylGold = Color(0xFFD9A441)
internal val VinylGoldLight = Color(0xFFF6D98B)
internal val VinylCrimson = Color(0xFFEF4444)
internal val VinylEmerald = Color(0xFF10B981)

/**
 * صفحه وینیل چرخان سه‌بعدی با کاور آلبوم محلی یا نماد موسیقی در مرکز.
 */
@Composable
internal fun SpinningVinylDiscCard(
    track: SongTrackItem,
    isPlaying: Boolean,
    revealAlbumArt: Boolean,
    modifier: Modifier = Modifier,
    discSize: Dp = 148.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "vinyl_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_rotation"
    )
    val effectiveAngle = if (isPlaying) spinAngle else 0f

    val decodedBitmap = remember(track.id, track.artworkBytes) {
        val bytes = track.artworkBytes
        if (bytes != null && bytes.isNotEmpty()) {
            try {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    Box(
        modifier = modifier.size(discSize),
        contentAlignment = Alignment.Center
    ) {
        // Outer glow ring while playing
        if (isPlaying) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            VinylGold.copy(alpha = 0.28f),
                            VinylTurquoise.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    radius = size.minDimension * 0.5f
                )
            }
        }

        // Rotating vinyl body
        Box(
            modifier = Modifier
                .size(discSize * 0.90f)
                .graphicsLayer {
                    rotationZ = effectiveAngle
                    shadowElevation = if (isPlaying) 14f else 6f
                    shape = CircleShape
                    clip = true
                }
                .background(VinylDark),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f
                // Vinyl grooves
                for (rFraction in listOf(0.92f, 0.84f, 0.76f, 0.68f, 0.60f, 0.52f)) {
                    drawCircle(
                        color = Color.White.copy(alpha = if (rFraction == 0.76f) 0.14f else 0.06f),
                        radius = maxR * rFraction,
                        center = center,
                        style = Stroke(width = 1.4f)
                    )
                }
                // Diagonal specular sheen
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true
                )
            }

            // Center label / album art
            Box(
                modifier = Modifier
                    .size(discSize * 0.39f)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(VinylTurquoise, VinylGold)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (revealAlbumArt && decodedBitmap != null) {
                    Image(
                        bitmap = decodedBitmap,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(discSize * 0.18f)
                    )
                }
                // Spindle hole
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(VinylDark)
                )
            }
        }
    }
}

/**
 * حلقه شمارش معکوس دراماتیک تا لحظه توقف هوشمند (Cutoff).
 */
@Composable
internal fun CutoffCountdownRing(
    remainingToCutoffMs: Long,
    clipDurationMs: Long,
    isPlaying: Boolean,
    isPausedAtCutoff: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val safeTotal = clipDurationMs.coerceAtLeast(1_000L)
    val fraction = (remainingToCutoffMs.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val remainingSec = ((remainingToCutoffMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
    val ringColor = when {
        isPausedAtCutoff -> VinylGold
        remainingSec <= 3 && isPlaying -> VinylCrimson
        else -> VinylTurquoise
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 6.dp.toPx()
            drawArc(
                color = ringColor.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = if (isPausedAtCutoff) 360f else 360f * fraction,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isPausedAtCutoff) "توقف" else PersianDigits.format(remainingSec),
                style = if (isPausedAtCutoff) {
                    MaterialTheme.typography.labelSmall
                } else {
                    MaterialTheme.typography.titleMedium
                },
                fontWeight = FontWeight.ExtraBold,
                color = ringColor
            )
            if (!isPausedAtCutoff) {
                Text(
                    text = "ثانیه",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * نمودار موج ۴۸ میله‌ای تعاملی با نشانگر نقطه توقف هوشمند، کنترل دی‌جی (`-۲ ثانیه` / `+۲ ثانیه`)
 * و امکان لمس/کشیدن روی نمودار برای تنظیم دقیق لحظه توقف.
 */
@Composable
internal fun InteractiveWaveformTrimBar(
    analysis: SongStructureAnalysis,
    currentPositionMs: Long,
    clipStartMs: Long,
    cutoffMs: Long,
    isPlaying: Boolean,
    onNudgeCutoffMs: (Long) -> Unit,
    onSetCutoffFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = max(1_000L, analysis.durationMs)
    val startFraction = (clipStartMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    val cutoffFraction = (cutoffMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    val progressFraction = (currentPositionMs.toFloat() / safeDuration).coerceIn(0f, 1f)

    val waveTransition = rememberInfiniteTransition(label = "eq_pulse")
    val eqPhase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )

    val peaks = remember(analysis.waveformPeaks) {
        if (analysis.waveformPeaks.size == SongStructureAnalysis.WAVEFORM_BAR_COUNT) {
            analysis.waveformPeaks
        } else {
            SongStructureAnalysis.fallback(safeDuration).waveformPeaks
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, VinylGold.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (analysis.usedLrcTiming) Icons.Filled.Lyrics else Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (analysis.usedLrcTiming) VinylEmerald else VinylGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (analysis.usedLrcTiming) {
                            "نقطه توقف هوشمند (LRC)"
                        } else {
                            "نقطه توقف هوشمند (تحلیل صوتی)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${formatTimeMsFa(clipStartMs)} تا ${formatTimeMsFa(cutoffMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = VinylTurquoise
                )
            }

            // 48-bar draggable waveform canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VinylDark.copy(alpha = 0.92f))
                    .pointerInput(safeDuration) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.96f)
                            onSetCutoffFraction(frac)
                        }
                    }
                    .pointerInput(safeDuration) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.96f)
                            onSetCutoffFraction(frac)
                        }
                    }
                    .testTag("song_waveform_trim_bar")
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    val count = peaks.size
                    val barStep = size.width / count
                    val barWidth = (barStep * 0.62f).coerceAtLeast(2f)
                    val centerY = size.height / 2f

                    // Shaded active clip range
                    drawRect(
                        color = VinylTurquoise.copy(alpha = 0.18f),
                        topLeft = Offset(startFraction * size.width, 0f),
                        size = Size(
                            width = ((cutoffFraction - startFraction).coerceAtLeast(0.01f)) * size.width,
                            height = size.height
                        )
                    )

                    for (i in 0 until count) {
                        val barFrac = i.toFloat() / (count - 1).coerceAtLeast(1)
                        val basePeak = peaks[i]
                        val animatedBoost = if (isPlaying && barFrac in startFraction..cutoffFraction) {
                            0.78f + 0.30f * abs(sin(eqPhase + i * 0.55f))
                        } else {
                            1f
                        }
                        val barH = (basePeak * animatedBoost * size.height * 0.88f)
                            .coerceIn(6f, size.height)
                        val x = i * barStep + (barStep - barWidth) / 2f
                        val color = when {
                            barFrac <= progressFraction && barFrac >= startFraction -> VinylGoldLight
                            barFrac in startFraction..cutoffFraction -> VinylTurquoise
                            else -> Color.White.copy(alpha = 0.25f)
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, centerY - barH / 2f),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }

                    // Smart cutoff marker line
                    val cutoffX = cutoffFraction * size.width
                    drawLine(
                        color = VinylCrimson,
                        start = Offset(cutoffX, 0f),
                        end = Offset(cutoffX, size.height),
                        strokeWidth = 3.dp.toPx()
                    )
                    drawCircle(
                        color = VinylCrimson,
                        radius = 5.dp.toPx(),
                        center = Offset(cutoffX, 5.dp.toPx())
                    )
                }
            }

            // Host DJ nudge controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onNudgeCutoffMs(-2_000L) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .testTag("song_cutoff_nudge_minus"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "-۲ ثانیه",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "تنظیم میزبان",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(
                    onClick = { onNudgeCutoffMs(2_000L) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .testTag("song_cutoff_nudge_plus"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "+۲ ثانیه",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * کارت پاسخ با انیمیشن چرخش سه‌بعدی `Card3DFlip` برای نمایش نام خواننده، عنوان آهنگ و خط شعر `.lrc`.
 */
@Composable
internal fun SongAnswerRevealFlipCard(
    isRevealed: Boolean,
    track: SongTrackItem,
    promptLineFa: String,
    revealLyricLine: String?,
    modifier: Modifier = Modifier
) {
    Card3DFlip(
        isFaceUp = isRevealed,
        modifier = modifier.fillMaxWidth(),
        backContent = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = VinylDark,
                border = BorderStroke(1.5.dp, VinylGold.copy(alpha = 0.7f)),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = VinylGoldLight,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = promptLineFa,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "پاسخ پس از بررسی یا انتخاب گزینه نمایش داده می‌شود",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        frontContent = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(2.dp, VinylGold),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "خواننده: ${track.artist}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                    if (!revealLyricLine.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VinylDark.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, VinylTurquoise.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "«$revealLyricLine»",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
internal fun PlaybackControlChipRow(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onReplayClip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onPlayPause,
            shape = CircleShape,
            color = VinylTurquoise,
            contentColor = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(54.dp)
                .testTag("song_play_pause_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "توقف" else "پخش",
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        OutlinedButton(
            onClick = onReplayClip,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("song_replay_clip_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Replay,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("پخش مجدد کلیپ")
        }
    }
}

internal fun formatTimeMsFa(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1_000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    val mm = min.toString().padStart(2, '0')
    val ss = sec.toString().padStart(2, '0')
    return PersianDigits.toPersianDigits("$mm:$ss")
}
