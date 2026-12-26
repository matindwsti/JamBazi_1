package com.example.ui.esmfamil

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.game.esmfamil.EsmFamilConstants

/**
 * پالت رنگی دفترچه‌ی کلاسیک خط‌دار فارسی و جوهر خودکار با کنتراست بالا در هر دو تم روشن و تاریک.
 */
object EsmFamilNotebookPalette {
    val PaperTop = Color(0xFFFDF8EB)
    val PaperMid = Color(0xFFF8F0DC)
    val PaperBottom = Color(0xFFEFE3C8)
    val PaperEdge = Color(0xFFD6C5A2)
    val RuledLine = Color(0x52658DB8)
    val MarginCrimson = Color(0x99C43D3D)
    val SpiralMetalLight = Color(0xFFDDE1E8)
    val SpiralMetalDark = Color(0xFF6B7280)
    val HoleShadow = Color(0xFF3E3529)
    val InkPrimary = Color(0xFF1F2430)
    val InkSecondary = Color(0xFF515868)
    val InkPlaceholder = Color(0xFF7B7364)
    val SealCrimson = Color(0xFFB3322E)
    val SealCrimsonFill = Color(0x18B3322E)
    val PenGreen = Color(0xFF1B7A4A)
    val PenGreenSoft = Color(0x201B7A4A)
    val PenAmber = Color(0xFFB06810)
    val PenAmberSoft = Color(0x24B06810)
    val PenCrimson = Color(0xFFB62D3B)
    val PenCrimsonSoft = Color(0x1FB62D3B)
}

/**
 * برگه‌ی دفترچه‌ی خط‌دار فارسی رسم‌شده با `Compose Canvas`:
 * - کاغذ کرم گرم با سایه و لبه‌ی پشته‌ای
 * - خطوط افقی آبی‌سربی کمرنگ
 * - حاشیه‌ی قرمز عمودی در سمت راست (شروع RTL)
 * - حلقه‌های فنری بالای برگه در حالت `showSpiralBinding = true`
 */
@Composable
fun EsmFamilNotebookSheetSurface(
    modifier: Modifier = Modifier,
    showSpiralBinding: Boolean = true,
    showMarginLine: Boolean = true,
    lineSpacingDp: Dp = 28.dp,
    cornerRadius: Dp = 18.dp,
    contentPaddingTop: Dp = if (showSpiralBinding) 22.dp else 12.dp,
    contentPaddingBottom: Dp = 12.dp,
    contentPaddingStart: Dp = 22.dp,
    contentPaddingEnd: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 4.dp, shape = shape, clip = false)
            .clip(shape)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cr = cornerRadius.toPx()
            val edgeH = 3.dp.toPx()

            // بدنه‌ی کاغذ کرم با گرادیان لطیف
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        EsmFamilNotebookPalette.PaperTop,
                        EsmFamilNotebookPalette.PaperMid,
                        EsmFamilNotebookPalette.PaperBottom
                    )
                ),
                cornerRadius = CornerRadius(cr, cr)
            )

            // خطوط افقی دفترچه
            val spacing = lineSpacingDp.toPx().coerceAtLeast(18f)
            val startY = if (showSpiralBinding) 26.dp.toPx() else 22.dp.toPx()
            val lineStroke = 0.85.dp.toPx()
            var y = startY
            while (y < size.height - 8.dp.toPx()) {
                drawLine(
                    color = EsmFamilNotebookPalette.RuledLine,
                    start = Offset(10.dp.toPx(), y),
                    end = Offset(size.width - 10.dp.toPx(), y),
                    strokeWidth = lineStroke
                )
                y += spacing
            }

            // خط حاشیه‌ی قرمز عمودی در لبه‌ی راست (سمت شروع نوشتار فارسی / RTL)
            if (showMarginLine) {
                val marginX = size.width - 16.dp.toPx()
                drawLine(
                    color = EsmFamilNotebookPalette.MarginCrimson,
                    start = Offset(marginX, 0f),
                    end = Offset(marginX, size.height),
                    strokeWidth = 1.15.dp.toPx()
                )
                drawLine(
                    color = EsmFamilNotebookPalette.MarginCrimson.copy(alpha = 0.38f),
                    start = Offset(marginX - 3.dp.toPx(), 0f),
                    end = Offset(marginX - 3.dp.toPx(), size.height),
                    strokeWidth = 0.7.dp.toPx()
                )
            }

            // حلقه‌های فنری بالای دفترچه
            if (showSpiralBinding) {
                val ringSpacing = 28.dp.toPx()
                val ringCount = ((size.width - 40.dp.toPx()) / ringSpacing).toInt().coerceIn(5, 18)
                val usedSpan = (ringCount - 1) * ringSpacing
                val firstX = (size.width - usedSpan) / 2f
                val holeY = 12.dp.toPx()
                val holeR = 3.2.dp.toPx()
                for (i in 0 until ringCount) {
                    val cx = firstX + i * ringSpacing
                    // سوراخ پانچ‌شده
                    drawCircle(
                        color = EsmFamilNotebookPalette.HoleShadow.copy(alpha = 0.42f),
                        radius = holeR,
                        center = Offset(cx, holeY)
                    )
                    // کمان فلزی فنر
                    drawLine(
                        color = EsmFamilNotebookPalette.SpiralMetalDark.copy(alpha = 0.65f),
                        start = Offset(cx - 1.2.dp.toPx(), 0f),
                        end = Offset(cx - 1.2.dp.toPx(), holeY + 1.dp.toPx()),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = EsmFamilNotebookPalette.SpiralMetalLight,
                        start = Offset(cx + 0.6.dp.toPx(), 0f),
                        end = Offset(cx + 0.6.dp.toPx(), holeY + 0.5.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // حاشیه‌ی ضخیم پایین برگه (احساس پشته‌ی صفحات دفتر)
            drawRect(
                color = EsmFamilNotebookPalette.PaperEdge.copy(alpha = 0.55f),
                topLeft = Offset(0f, size.height - edgeH),
                size = Size(size.width, edgeH)
            )
            drawRoundRect(
                color = EsmFamilNotebookPalette.PaperEdge,
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // با توجه به RTL بودن محیط، paddingStart سمت راست (کنار خط قرمز حاشیه) است
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = contentPaddingTop,
                    bottom = contentPaddingBottom,
                    start = contentPaddingStart,
                    end = contentPaddingEnd
                ),
            content = content
        )
    }
}

/**
 * مهر قرمز گرد (حالت استامپ/لاک‌ومهر) برای حرف هدف راند در بالای دفترچه.
 * زاویه‌ی استراحت `-4f` درجه، بدون استفاده از انیمیشن بی‌نهایت.
 */
@Composable
fun EsmFamilStampedLetterSeal(
    letter: String,
    scale: Float = 1f,
    rotationDegrees: Float = -4f,
    wheelSpinning: Boolean = false,
    modifier: Modifier = Modifier
) {
    val sealColor = EsmFamilNotebookPalette.SealCrimson
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 5f), 0f)
    Box(
        modifier = modifier
            .size(84.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotationDegrees
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // پس‌زمینه‌ی لطیف جوهر مهر
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (wheelSpinning) EsmFamilNotebookPalette.PenAmberSoft else EsmFamilNotebookPalette.SealCrimsonFill,
                        sealColor.copy(alpha = 0.08f)
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius - 2.dp.toPx(),
                center = center
            )

            // حلقه‌ی بیرونی ضخیم مهر
            drawCircle(
                color = if (wheelSpinning) EsmFamilNotebookPalette.PenAmber else sealColor.copy(alpha = 0.92f),
                radius = radius - 2.5.dp.toPx(),
                center = center,
                style = Stroke(width = 2.8.dp.toPx())
            )

            // دندانه/نشانک‌های چرخ حروف در اطراف مهر
            val tickCount = 16
            for (i in 0 until tickCount) {
                val angle = (2.0 * Math.PI * i) / tickCount
                val innerR = radius - 6.8.dp.toPx()
                val outerR = radius - 3.6.dp.toPx()
                val start = Offset(
                    center.x + (kotlin.math.cos(angle) * innerR).toFloat(),
                    center.y + (kotlin.math.sin(angle) * innerR).toFloat()
                )
                val end = Offset(
                    center.x + (kotlin.math.cos(angle) * outerR).toFloat(),
                    center.y + (kotlin.math.sin(angle) * outerR).toFloat()
                )
                drawLine(
                    color = (if (wheelSpinning) EsmFamilNotebookPalette.PenAmber else sealColor).copy(alpha = if (i % 2 == 0) 0.72f else 0.34f),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 4 == 0) 1.6.dp.toPx() else 0.9.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // حلقه‌ی نقطه‌چین جوهر-خورده در میان
            drawCircle(
                color = if (wheelSpinning) EsmFamilNotebookPalette.PenAmber else sealColor.copy(alpha = 0.58f),
                radius = radius - 9.dp.toPx(),
                center = center,
                style = Stroke(width = 1.4.dp.toPx(), pathEffect = dashEffect)
            )

            // حلقه‌ی داخلی نازک
            drawCircle(
                color = sealColor.copy(alpha = 0.45f),
                radius = radius - 13.dp.toPx(),
                center = center,
                style = Stroke(width = 0.9.dp.toPx())
            )
        }

        Text(
            text = letter,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 38.sp,
                fontWeight = FontWeight.Black
            ),
            color = if (wheelSpinning) EsmFamilNotebookPalette.PenAmber else sealColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("target_letter_badge")
        )
    }
}

/**
 * رنگ جوهر خودکار برای امتیازهای {0, 5, 10, 20} روی برگه‌ی داوری.
 */
fun esmFamilScoreInkColor(score: Int): Color = when (score) {
    EsmFamilConstants.SCORE_SOLO_UNIQUE,
    EsmFamilConstants.SCORE_UNIQUE -> EsmFamilNotebookPalette.PenGreen
    EsmFamilConstants.SCORE_DUPLICATE -> EsmFamilNotebookPalette.PenAmber
    else -> EsmFamilNotebookPalette.PenCrimson
}

fun esmFamilScoreInkSoftBg(score: Int): Color = when (score) {
    EsmFamilConstants.SCORE_SOLO_UNIQUE,
    EsmFamilConstants.SCORE_UNIQUE -> EsmFamilNotebookPalette.PenGreenSoft
    EsmFamilConstants.SCORE_DUPLICATE -> EsmFamilNotebookPalette.PenAmberSoft
    else -> EsmFamilNotebookPalette.PenCrimsonSoft
}

/**
 * نشانگر حلقه‌شده‌ی امتیاز شبیه نمره‌ی خودکار معلم روی برگه‌ی دفتر.
 */
@Composable
fun EsmFamilScoreInkBadge(
    score: Int,
    labelPrefix: String? = null,
    modifier: Modifier = Modifier
) {
    val ink = esmFamilScoreInkColor(score)
    val bg = esmFamilScoreInkSoftBg(score)
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.2.dp, ink.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (labelPrefix != null) "$labelPrefix ${PersianDigits.format(score)}" else PersianDigits.format(score),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = ink
            )
        }
    }
}
