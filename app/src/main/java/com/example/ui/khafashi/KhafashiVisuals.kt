package com.example.ui.khafashi

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * پالت شبانه‌ی «خفاشی»: نیلی-تیره با حاشیه‌های مهتابی طلایی و فیروزه‌ای.
 */
object KhafashiNocturnalPalette {
    val SlateTop = Color(0xFF1A2038)
    val SlateMid = Color(0xFF13182B)
    val SlateBottom = Color(0xFF0B0E1A)
    val MoonGold = Color(0xFFE7B95D)
    val MoonCyan = Color(0xFF6EC8E3)
    val DangerCrimson = Color(0xFFE24A58)
    val TextPrimary = Color(0xFFF6F1E6)
    val TextMuted = Color(0xFFC5CCE0)
}

/**
 * قاب کارت شبانه‌ی بازی «خفاشی» رسم‌شده با `Compose Canvas`:
 * - بدنه‌ی نیلی-ذغالی با گرادیان مهتابی
 * - حاشیه‌ی دوخطی طلایی یا فیروزه‌ای (قابل تأکید در نوبت فعال)
 * - نشان کوچک هلال ماه و بال خفاش هندسی در گوشه‌های بالا
 */
@Composable
fun KhafashiCardFrame(
    modifier: Modifier = Modifier,
    accentColor: Color = KhafashiNocturnalPalette.MoonGold,
    secondaryColor: Color = KhafashiNocturnalPalette.MoonCyan,
    highlighted: Boolean = false,
    cornerRadius: Dp = 22.dp,
    contentPadding: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = if (highlighted) 8.dp else 4.dp, shape = shape)
            .clip(shape)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cr = cornerRadius.toPx()
            val clipRounded = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = 0f,
                        top = 0f,
                        right = w,
                        bottom = h,
                        cornerRadius = CornerRadius(cr, cr)
                    )
                )
            }
            clipPath(clipRounded) {
                // بدنه‌ی شبانه
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            KhafashiNocturnalPalette.SlateTop,
                            KhafashiNocturnalPalette.SlateMid,
                            KhafashiNocturnalPalette.SlateBottom
                        )
                    )
                )
                // هاله‌ی مهتابی ملایم در بالا-راست
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (highlighted) accentColor else secondaryColor).copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.85f, h * 0.14f),
                        radius = maxOf(w, h) * 0.55f
                    ),
                    radius = maxOf(w, h) * 0.55f,
                    center = Offset(w * 0.85f, h * 0.14f)
                )
                // بال خفاش هندسی کم‌رنگ در گوشه‌ی بالا-چپ
                drawWingAccent(
                    origin = Offset(12.dp.toPx(), 11.dp.toPx()),
                    scale = 0.85f,
                    color = accentColor.copy(alpha = 0.36f)
                )
                // هلال ماه هندسی کوچک در گوشه‌ی بالا-راست
                val moonCenter = Offset(w - 16.dp.toPx(), 12.dp.toPx())
                drawCircle(
                    color = secondaryColor.copy(alpha = 0.42f),
                    radius = 4.6.dp.toPx(),
                    center = moonCenter
                )
                drawCircle(
                    color = KhafashiNocturnalPalette.SlateTop,
                    radius = 3.9.dp.toPx(),
                    center = Offset(moonCenter.x - 1.9.dp.toPx(), moonCenter.y - 0.8.dp.toPx())
                )
            }

            // کادر داخلی نازک
            val inset = 4.dp.toPx()
            drawRoundRect(
                color = (if (highlighted) accentColor else secondaryColor).copy(alpha = if (highlighted) 0.42f else 0.22f),
                topLeft = Offset(inset, inset),
                size = Size(w - inset * 2f, h - inset * 2f),
                cornerRadius = CornerRadius((cornerRadius - 4.dp).coerceAtLeast(6.dp).toPx()),
                style = Stroke(width = 0.9.dp.toPx())
            )
            // کادر بیرونی
            drawRoundRect(
                color = accentColor.copy(alpha = if (highlighted) 0.92f else 0.48f),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = if (highlighted) 2.dp.toPx() else 1.2.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = contentPadding,
                    end = contentPadding,
                    top = maxOf(contentPadding + 10.dp, 26.dp),
                    bottom = contentPadding
                ),
            content = content
        )
    }
}

/**
 * مدالیون دایره‌ای شماره‌ی فعلی بازی خفاشی (۱ تا ۲۰) با حلقه‌های مهتابی.
 */
@Composable
fun KhafashiStepMedallion(
    isMyTurn: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val ringColor = if (isMyTurn) KhafashiNocturnalPalette.MoonGold else KhafashiNocturnalPalette.MoonCyan
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cr = 22.dp.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ringColor.copy(alpha = if (isMyTurn) 0.26f else 0.14f),
                        KhafashiNocturnalPalette.SlateBottom.copy(alpha = 0.85f)
                    )
                ),
                cornerRadius = CornerRadius(cr, cr)
            )
            drawRoundRect(
                color = ringColor.copy(alpha = 0.35f),
                topLeft = Offset(5.dp.toPx(), 5.dp.toPx()),
                size = Size(size.width - 10.dp.toPx(), size.height - 10.dp.toPx()),
                cornerRadius = CornerRadius(17.dp.toPx(), 17.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
            drawRoundRect(
                color = ringColor.copy(alpha = if (isMyTurn) 0.95f else 0.65f),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = if (isMyTurn) 2.2.dp.toPx() else 1.5.dp.toPx())
            )
        }
        Box(contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * پشته‌ی کوچک کارت‌های رو به پایین برای نمایش تعداد قوانین پنهان در حافظه.
 */
@Composable
fun KhafashiFaceDownCardStack(
    faceDownCount: Int,
    modifier: Modifier = Modifier
) {
    val visibleLayers = faceDownCount.coerceIn(1, 3)
    Box(
        modifier = modifier
            .width(34.dp)
            .height(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cardW = 20.dp.toPx()
            val cardH = 22.dp.toPx()
            for (i in 0 until visibleLayers) {
                val dx = i * 4.dp.toPx()
                val dy = (visibleLayers - 1 - i) * 2.dp.toPx()
                drawRoundRect(
                    color = KhafashiNocturnalPalette.SlateTop,
                    topLeft = Offset(dx, dy),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = if (i == visibleLayers - 1) {
                        KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.85f)
                    } else {
                        KhafashiNocturnalPalette.MoonCyan.copy(alpha = 0.45f)
                    },
                    topLeft = Offset(dx, dy),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                if (i == visibleLayers - 1) {
                    drawLine(
                        color = KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.45f),
                        start = Offset(dx + 4.dp.toPx(), dy + 6.dp.toPx()),
                        end = Offset(dx + cardW - 4.dp.toPx(), dy + cardH - 6.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = KhafashiNocturnalPalette.MoonGold.copy(alpha = 0.45f),
                        start = Offset(dx + cardW - 4.dp.toPx(), dy + 6.dp.toPx()),
                        end = Offset(dx + 4.dp.toPx(), dy + cardH - 6.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWingAccent(
    origin: Offset,
    scale: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(origin.x, origin.y)
        lineTo(origin.x + 8.dp.toPx() * scale, origin.y - 5.dp.toPx() * scale)
        lineTo(origin.x + 12.dp.toPx() * scale, origin.y - 1.dp.toPx() * scale)
        lineTo(origin.x + 16.dp.toPx() * scale, origin.y - 5.dp.toPx() * scale)
        lineTo(origin.x + 24.dp.toPx() * scale, origin.y)
        lineTo(origin.x + 16.dp.toPx() * scale, origin.y + 1.5.dp.toPx() * scale)
        lineTo(origin.x + 12.dp.toPx() * scale, origin.y + 4.dp.toPx() * scale)
        lineTo(origin.x + 8.dp.toPx() * scale, origin.y + 1.5.dp.toPx() * scale)
        close()
    }
    drawPath(path = path, color = color)
}
