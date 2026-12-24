package com.example.ui.pantomime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.pantomime.PantomimeTeam

internal object PantomimePalette {
    val VelvetDeep = Color(0xFF210711)
    val VelvetStage = Color(0xFF3A0E1F)
    val VelvetCard = Color(0xE62E0B18)
    val VelvetBorder = Color(0x66EAB85E)
    val StageGold = Color(0xFFF3C86A)
    val StageGoldDeep = Color(0xFFB88325)
    val IvoryText = Color(0xFFFFF7E7)
    val IvoryMuted = Color(0xFFDCC9B0)
    val SuccessEmerald = Color(0xFF22C55E)
    val WarningAmber = Color(0xFFF59E0B)
    val DangerCrimson = Color(0xFFEF4444)

    fun teamColor(token: String): Color = when (token) {
        "crimson" -> Color(0xFFE11D48)
        "teal" -> Color(0xFF14B8A6)
        "amber" -> Color(0xFFF59E0B)
        "indigo" -> Color(0xFF6366F1)
        "emerald" -> Color(0xFF10B981)
        "violet" -> Color(0xFF8B5CF6)
        else -> StageGold
    }

    fun difficultyColor(difficulty: PantomimeDifficulty): Color = when (difficulty) {
        PantomimeDifficulty.EASY -> Color(0xFF22C55E)
        PantomimeDifficulty.MEDIUM -> Color(0xFFF59E0B)
        PantomimeDifficulty.HARD -> Color(0xFFF43F5E)
    }
}

/**
 * قاب صحنه تئاتر با نورپردازی گرم و حاشیه طلایی (بدون انیمیشن بی‌نهایت).
 */
@Composable
internal fun TheaterSpotlightCard(
    modifier: Modifier = Modifier,
    highlightColor: Color = PantomimePalette.StageGold,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = PantomimePalette.VelvetCard,
        border = BorderStroke(1.2.dp, highlightColor.copy(alpha = 0.55f)),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            highlightColor.copy(alpha = 0.16f),
                            PantomimePalette.VelvetStage.copy(alpha = 0.35f),
                            PantomimePalette.VelvetDeep.copy(alpha = 0.72f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            content()
        }
    }
}

/**
 * نوار امتیازدهی افقی و جمع‌وجور تیم‌ها برای نمایش ثابت روی صحنه.
 */
@Composable
internal fun PantomimeScoreboardBar(
    teams: List<PantomimeTeam>,
    activeTeamIndex: Int,
    roundNumber: Int,
    totalRounds: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "دور ${PersianDigits.format(roundNumber.coerceAtMost(totalRounds))} از ${PersianDigits.format(totalRounds)}",
                style = MaterialTheme.typography.labelLarge,
                color = PantomimePalette.StageGold,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "نبرد تیمی پانتومیم",
                style = MaterialTheme.typography.labelMedium,
                color = PantomimePalette.IvoryMuted
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            teams.forEachIndexed { idx, team ->
                val isActive = idx == activeTeamIndex
                val accent = PantomimePalette.teamColor(team.colorToken)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isActive) {
                        accent.copy(alpha = 0.24f)
                    } else {
                        PantomimePalette.VelvetDeep.copy(alpha = 0.7f)
                    },
                    border = BorderStroke(
                        width = if (isActive) 1.6.dp else 1.dp,
                        color = if (isActive) accent else PantomimePalette.IvoryMuted.copy(alpha = 0.22f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(accent, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = team.nameFa,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            color = PantomimePalette.IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.30f)
                        ) {
                            Text(
                                text = PersianDigits.format(team.score),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = PantomimePalette.IvoryText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * نشانگر دایره‌ای شمارش معکوس تایمر اجرا (متکی به زمان منطقی وضعیت ماشین بازی).
 */
@Composable
internal fun PantomimeCountdownRing(
    remainingSec: Int,
    totalSec: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 112.dp
) {
    val safeTotal = totalSec.coerceAtLeast(1)
    val fraction = (remainingSec.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val ringColor = when {
        remainingSec <= 10 -> PantomimePalette.DangerCrimson
        remainingSec <= 25 -> PantomimePalette.WarningAmber
        else -> PantomimePalette.StageGold
    }
    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokePx = 9.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = PersianDigits.format(remainingSec),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = ringColor
            )
            Text(
                text = "ثانیه",
                style = MaterialTheme.typography.labelSmall,
                color = PantomimePalette.IvoryMuted
            )
        }
    }
}

/**
 * نشانگر دانه‌ای خطاهای ثبت‌شده در نوبت جاری.
 */
@Composable
internal fun PantomimeFoulPipsRow(
    foulsCount: Int,
    maxFouls: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "خطا:",
            style = MaterialTheme.typography.labelMedium,
            color = PantomimePalette.IvoryMuted
        )
        repeat(maxFouls.coerceAtLeast(1)) { idx ->
            val filled = idx < foulsCount
            Surface(
                modifier = Modifier.size(16.dp),
                shape = CircleShape,
                color = if (filled) PantomimePalette.DangerCrimson else Color.White.copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    if (filled) Color(0xFFFCA5A5) else Color.White.copy(alpha = 0.30f)
                )
            ) {}
        }
        Text(
            text = "${PersianDigits.format(foulsCount)}/${PersianDigits.format(maxFouls)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (foulsCount > 0) Color(0xFFFCA5A5) else PantomimePalette.IvoryMuted
        )
    }
}

/**
 * نشان کوچک سطح سختی و امتیاز واژه.
 */
@Composable
internal fun PantomimeDifficultyBadge(
    difficulty: PantomimeDifficulty,
    modifier: Modifier = Modifier
) {
    val accent = PantomimePalette.difficultyColor(difficulty)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.20f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
    ) {
        Text(
            text = "${difficulty.labelFa} ${PersianDigits.format(difficulty.points)}+",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = PantomimePalette.IvoryText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
