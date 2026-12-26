package com.example.ui.codenames

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.game.codenames.CodenamesCardColor
import kotlin.math.cos
import kotlin.math.sin

internal object CodenamesDossierColors {
    val ParchmentTop = Color(0xFFF3EBD8)
    val ParchmentMid = Color(0xFFE7D9BC)
    val ParchmentBottom = Color(0xFFD6C4A1)
    val ParchmentTab = Color(0xFFDFCEAD)
    val ParchmentBorder = Color(0xFF9E875E)
    val ParchmentInnerLine = Color(0x668C754F)
    val ParchmentInk = Color(0xFF211C16)

    val RedTop = Color(0xFFC93A3E)
    val RedBottom = Color(0xFF8C1D24)
    val BlueTop = Color(0xFF2768B8)
    val BlueBottom = Color(0xFF153D73)
    val GreenTop = Color(0xFF238A5C)
    val GreenBottom = Color(0xFF115538)
    val NeutralTop = Color(0xFFD4C9B3)
    val NeutralBottom = Color(0xFFB5A78D)
    val NeutralInk = Color(0xFF2B261E)
    val AssassinTop = Color(0xFF232530)
    val AssassinBottom = Color(0xFF0E1016)
    val AssassinCrimson = Color(0xFFE5454E)
}

/**
 * زمینه‌ی پوشه‌ی محرمانه (Espionage Dossier Tile) رسم‌شده با `Compose Canvas`.
 * - کارت‌های پنهان: پوشه‌ی کرم با زبانه‌ی بالایی، کادر دوخطی و متن کاملاً خوانا.
 * - نمای سرگروه (`keycardHintColor != null`): تب‌های رنگی گوشه‌ای + کادر رنگی بدون پوشاندن کلمه.
 * - کارت‌های آشکارشده: قرمز/آبی/سبز با خطوط مورب واترمارک و نشان ستاره/سپر، خنثی با مهر دایره‌ای، قاتل با تم ابسیدین و خطر قرمز.
 */
@Composable
internal fun CodenamesDossierTileSurface(
    cardIndex: Int,
    revealedEffective: CodenamesCardColor?,
    keycardHintColor: CodenamesCardColor?,
    isSelected: Boolean,
    canTap: Boolean,
    palette: CodenamesCardPalette,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val selectedBorder = MaterialTheme.colorScheme.primary

    val hintColor: Color? = when (keycardHintColor) {
        CodenamesCardColor.RED -> palette.redFill
        CodenamesCardColor.BLUE -> palette.blueFill
        CodenamesCardColor.GREEN_AGENT -> palette.greenFill
        CodenamesCardColor.NEUTRAL -> CodenamesDossierColors.ParchmentBorder
        CodenamesCardColor.ASSASSIN -> CodenamesDossierColors.AssassinCrimson
        null -> null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .shadow(
                elevation = when {
                    isSelected -> 5.dp
                    revealedEffective != null -> 1.dp
                    else -> 2.dp
                },
                shape = shape,
                clip = false
            )
            .clip(shape)
            .clickable(enabled = canTap, role = Role.Button, onClick = onTap)
            .testTag("cn_card_$cardIndex")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cr = 10.dp.toPx()
            val w = size.width
            val h = size.height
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

            when (revealedEffective) {
                CodenamesCardColor.RED,
                CodenamesCardColor.BLUE,
                CodenamesCardColor.GREEN_AGENT -> {
                    val (topCol, botCol) = when (revealedEffective) {
                        CodenamesCardColor.RED -> CodenamesDossierColors.RedTop to CodenamesDossierColors.RedBottom
                        CodenamesCardColor.BLUE -> CodenamesDossierColors.BlueTop to CodenamesDossierColors.BlueBottom
                        else -> CodenamesDossierColors.GreenTop to CodenamesDossierColors.GreenBottom
                    }
                    clipPath(clipRounded) {
                        drawRect(
                            brush = Brush.verticalGradient(colors = listOf(topCol, botCol))
                        )
                        // خطوط مورب واترمارک ظریف روی کارت مأمور
                        val stripeStep = 10.dp.toPx()
                        var x = -h
                        while (x < w + h) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.08f),
                                start = Offset(x, h),
                                end = Offset(x + h * 0.72f, 0f),
                                strokeWidth = 2.dp.toPx()
                            )
                            x += stripeStep
                        }
                        // نشان کوچک ستاره/سپر در گوشه پایین-چپ
                        drawTinyStarEmblem(
                            center = Offset(10.dp.toPx(), h - 10.dp.toPx()),
                            outerR = 4.5.dp.toPx(),
                            color = Color.White.copy(alpha = 0.55f)
                        )
                    }
                    // کادر دوخطی سفید
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.65f),
                        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                        size = Size(w - 6.dp.toPx(), h - 6.dp.toPx()),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                    drawRoundRect(
                        color = botCol,
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }

                CodenamesCardColor.NEUTRAL -> {
                    clipPath(clipRounded) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    CodenamesDossierColors.NeutralTop,
                                    CodenamesDossierColors.NeutralBottom
                                )
                            )
                        )
                        // مهر دایره‌ای شهروند بی‌طرف در گوشه
                        val sealCenter = Offset(w - 9.dp.toPx(), h - 8.dp.toPx())
                        drawCircle(
                            color = CodenamesDossierColors.NeutralInk.copy(alpha = 0.14f),
                            radius = 12.dp.toPx(),
                            center = sealCenter,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        drawCircle(
                            color = CodenamesDossierColors.NeutralInk.copy(alpha = 0.10f),
                            radius = 8.dp.toPx(),
                            center = sealCenter,
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                    }
                    drawRoundRect(
                        color = CodenamesDossierColors.NeutralInk.copy(alpha = 0.28f),
                        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                        size = Size(w - 6.dp.toPx(), h - 6.dp.toPx()),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                    drawRoundRect(
                        color = CodenamesDossierColors.NeutralInk.copy(alpha = 0.35f),
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }

                CodenamesCardColor.ASSASSIN -> {
                    clipPath(clipRounded) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    CodenamesDossierColors.AssassinTop,
                                    CodenamesDossierColors.AssassinBottom
                                )
                            )
                        )
                        // نوارهای خطر قرمز در دو گوشه
                        drawLine(
                            color = CodenamesDossierColors.AssassinCrimson.copy(alpha = 0.35f),
                            start = Offset(0f, 12.dp.toPx()),
                            end = Offset(12.dp.toPx(), 0f),
                            strokeWidth = 3.dp.toPx()
                        )
                        drawLine(
                            color = CodenamesDossierColors.AssassinCrimson.copy(alpha = 0.35f),
                            start = Offset(w - 12.dp.toPx(), h),
                            end = Offset(w, h - 12.dp.toPx()),
                            strokeWidth = 3.dp.toPx()
                        )
                        // نشان جمجمه محو برای کارت قاتل
                        val skCx = w - 12.dp.toPx()
                        val skCy = h - 13.dp.toPx()
                        val skR = 5.5.dp.toPx()
                        drawCircle(
                            color = CodenamesDossierColors.AssassinCrimson.copy(alpha = 0.24f),
                            radius = skR,
                            center = Offset(skCx, skCy - 1.dp.toPx())
                        )
                        drawRoundRect(
                            color = CodenamesDossierColors.AssassinCrimson.copy(alpha = 0.24f),
                            topLeft = Offset(skCx - skR * 0.58f, skCy + skR * 0.2f),
                            size = Size(skR * 1.16f, skR * 0.65f),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                        )
                        drawCircle(
                            color = CodenamesDossierColors.AssassinBottom,
                            radius = 1.3.dp.toPx(),
                            center = Offset(skCx - 2.dp.toPx(), skCy - 1.2.dp.toPx())
                        )
                        drawCircle(
                            color = CodenamesDossierColors.AssassinBottom,
                            radius = 1.3.dp.toPx(),
                            center = Offset(skCx + 2.dp.toPx(), skCy - 1.2.dp.toPx())
                        )
                        // علامت ضربدر کوچک قرمز
                        val cx = 9.5.dp.toPx()
                        val cy = 9.5.dp.toPx()
                        val r = 3.dp.toPx()
                        drawLine(
                            color = CodenamesDossierColors.AssassinCrimson.copy(alpha = 0.85f),
                            start = Offset(cx - r, cy - r),
                            end = Offset(cx + r, cy + r),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = CodenamesDossierColors.AssassinCrimson.copy(alpha = 0.85f),
                            start = Offset(cx + r, cy - r),
                            end = Offset(cx - r, cy + r),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawRoundRect(
                        color = CodenamesDossierColors.AssassinCrimson.copy(alpha = 0.65f),
                        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                        size = Size(w - 6.dp.toPx(), h - 6.dp.toPx()),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                    drawRoundRect(
                        color = CodenamesDossierColors.AssassinCrimson,
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }

                null -> {
                    clipPath(clipRounded) {
                        // پوشه‌ی کرم اسنادی
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    CodenamesDossierColors.ParchmentTop,
                                    CodenamesDossierColors.ParchmentMid,
                                    CodenamesDossierColors.ParchmentBottom
                                )
                            )
                        )
                        // زبانه‌ی بالای پوشه (top dossier tab silhouette)
                        val tabH = 7.dp.toPx()
                        val tabW = w * 0.44f
                        val tabPath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w - tabW - 6.dp.toPx(), 0f)
                            lineTo(w - tabW, tabH)
                            lineTo(w, tabH)
                            lineTo(w, 0f)
                            close()
                        }
                        drawPath(
                            path = tabPath,
                            color = hintColor?.copy(alpha = 0.28f)
                                ?: CodenamesDossierColors.ParchmentTab.copy(alpha = 0.9f)
                        )
                        // خط‌چین ظریف زیر زبانه
                        drawLine(
                            color = hintColor?.copy(alpha = 0.55f)
                                ?: CodenamesDossierColors.ParchmentInnerLine,
                            start = Offset(4.dp.toPx(), tabH),
                            end = Offset(w - 4.dp.toPx(), tabH),
                            strokeWidth = 0.75.dp.toPx()
                        )

                        // تب‌های رنگی گوشه برای نمای سرگروه (بدون پوشاندن کلمه‌ی وسط)
                        if (hintColor != null) {
                            val cornerSize = 13.dp.toPx()
                            val topRightTab = Path().apply {
                                moveTo(w - cornerSize, 0f)
                                lineTo(w, 0f)
                                lineTo(w, cornerSize)
                                close()
                            }
                            drawPath(topRightTab, color = hintColor)

                            val bottomLeftTab = Path().apply {
                                moveTo(0f, h - cornerSize)
                                lineTo(0f, h)
                                lineTo(cornerSize, h)
                                close()
                            }
                            drawPath(bottomLeftTab, color = hintColor.copy(alpha = 0.88f))

                            // شست‌واره‌ی بسیار ملایم کل کارت برای تمایز فوری
                            drawRect(color = hintColor.copy(alpha = 0.14f))
                        } else {
                            // نقطه‌ی میخ/منگنه در گوشه‌ی پوشه
                            drawCircle(
                                color = CodenamesDossierColors.ParchmentBorder.copy(alpha = 0.5f),
                                radius = 1.6.dp.toPx(),
                                center = Offset(7.dp.toPx(), 7.dp.toPx())
                            )
                        }
                    }

                    // کادر داخلی دوخطی
                    drawRoundRect(
                        color = hintColor?.copy(alpha = 0.45f)
                            ?: CodenamesDossierColors.ParchmentInnerLine,
                        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                        size = Size(w - 6.dp.toPx(), h - 6.dp.toPx()),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                        style = Stroke(width = 0.8.dp.toPx())
                    )

                    // کادر بیرونی
                    val outerColor = when {
                        isSelected -> selectedBorder
                        hintColor != null -> hintColor
                        else -> CodenamesDossierColors.ParchmentBorder
                    }
                    val outerStroke = when {
                        isSelected -> 2.5.dp.toPx()
                        hintColor != null -> 2.dp.toPx()
                        else -> 1.1.dp.toPx()
                    }
                    drawRoundRect(
                        color = outerColor,
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = outerStroke)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp),
            content = content
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTinyStarEmblem(
    center: Offset,
    outerR: Float,
    color: Color
) {
    val innerR = outerR * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val angle = (-90.0 + i * 36.0) * (Math.PI / 180.0)
        val r = if (i % 2 == 0) outerR else innerR
        val px = center.x + (r * cos(angle)).toFloat()
        val py = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path = path, color = color)
}
