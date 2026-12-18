package com.example.ui.yogi

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.yogi.YogiPoseGraphic
import com.example.ui.theme.YogiPhysicalBadgeGold
import com.example.ui.theme.YogiPhysicalBadgeIndigo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * موتور رسم برداری ۵۴ ژست اختصاصی بازی «یوگی» در سبک فیگور خطی تمیز با عضو برجسته، نقطه تماس و فلش راهنما.
 * قرارداد جهت در نمای روبه‌رو: سمت چپ تصویر (`x < 0.5`) = دست/پای راستِ فرد، سمت راست تصویر (`x > 0.5`) = دست/پای چپِ فرد.
 */
internal fun DrawScope.drawYogiPoseGraphic(
    poseIconType: YogiPoseGraphic,
    accent: Color,
    secondary: Color,
    ink: Color,
    onCardContrast: Color
) {
    val w = size.width
    val h = size.height
    val strokeThin = (w * 0.052f).coerceAtLeast(2f)
    val strokeBold = (w * 0.082f).coerceAtLeast(3f)
    val contactGold = YogiPhysicalBadgeGold

    val scope = YogiDrawHelper(
        drawScope = this,
        w = w,
        h = h,
        strokeThin = strokeThin,
        strokeBold = strokeBold,
        accent = accent,
        secondary = secondary,
        ink = ink,
        contactGold = contactGold,
        onCardContrast = onCardContrast
    )

    when (poseIconType) {
        // ─── کارت‌های سبز (وضعیت ثابت) ───────────────────────────────────────────
        YogiPoseGraphic.HAND_ON_HEAD -> scope.run {
            // دست چپ (سمت راست تصویر) روی بالای سر
            drawUpperBodyBase(headY = 0.52f, headR = 0.17f, showLeftArmNeutral = false)
            drawArmPath(Offset(0.65f, 0.72f), Offset(0.82f, 0.50f), Offset(0.54f, 0.31f))
            drawHandPad(0.52f, 0.31f, 0.12f, 0.055f)
            drawContactDot(0.52f, 0.34f)
        }

        YogiPoseGraphic.FINGER_ON_NOSE -> scope.run {
            // انگشت اشاره راست (سمت چپ تصویر) روی بینی
            drawHead(0.52f, 0.44f, 0.23f)
            drawNose(0.52f, 0.48f)
            drawArmPath(Offset(0.24f, 0.84f), Offset(0.32f, 0.66f), Offset(0.50f, 0.50f))
            drawContactDot(0.52f, 0.49f)
        }

        YogiPoseGraphic.CHIN_ON_FIST -> scope.run {
            // چانه روی مشت چپ (سمت راست تصویر)
            drawHead(0.50f, 0.36f, 0.21f)
            drawFist(0.52f, 0.66f, 0.12f)
            drawArmPath(Offset(0.76f, 0.88f), Offset(0.66f, 0.76f), Offset(0.55f, 0.68f))
            drawContactDot(0.50f, 0.57f)
        }

        YogiPoseGraphic.ELBOW_TUCKED -> scope.run {
            // آرنج راست (سمت چپ تصویر) چسبیده به پهلو
            drawUpperBodyBase(headY = 0.22f, headR = 0.13f, showRightArmNeutral = false)
            drawArmPath(Offset(0.34f, 0.40f), Offset(0.32f, 0.62f), Offset(0.18f, 0.54f))
            drawContactDot(0.33f, 0.62f)
            drawStraightArrow(Offset(0.14f, 0.62f), Offset(0.27f, 0.62f))
        }

        YogiPoseGraphic.FINGER_UNDER_CHIN -> scope.run {
            // یک انگشت اشاره زیر چانه
            drawHead(0.50f, 0.36f, 0.21f)
            drawArmPath(Offset(0.74f, 0.86f), Offset(0.62f, 0.74f), Offset(0.50f, 0.60f))
            drawLine(
                color = accent,
                start = Offset(w * 0.50f, h * 0.66f),
                end = Offset(w * 0.50f, h * 0.57f),
                strokeWidth = strokeBold * 0.9f,
                cap = StrokeCap.Round
            )
            drawContactDot(0.50f, 0.57f)
        }

        YogiPoseGraphic.HAND_ABOVE_HEAD -> scope.run {
            // دست راست بالای سر (فاصله واضح از سر)
            drawUpperBodyBase(headY = 0.60f, headR = 0.14f, showRightArmNeutral = false)
            drawArmPath(Offset(0.34f, 0.74f), Offset(0.36f, 0.42f), Offset(0.45f, 0.18f))
            drawHandPad(0.46f, 0.16f, 0.09f, 0.06f)
            drawStraightArrow(Offset(0.22f, 0.34f), Offset(0.22f, 0.16f))
        }

        YogiPoseGraphic.FIST_CLOSED -> scope.run {
            // مشت بسته
            drawFist(0.50f, 0.48f, 0.20f, drawKnuckles = true)
            drawRoundRect(
                color = secondary,
                topLeft = Offset(w * 0.39f, h * 0.68f),
                size = Size(w * 0.22f, h * 0.16f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
        }

        YogiPoseGraphic.RIGHT_HAND_ON_LEFT_SHOULDER, YogiPoseGraphic.HAND_ON_SHOULDER -> scope.run {
            // کف دست راست (سمت چپ تصویر) روی شانه چپ (سمت راست تصویر)
            drawUpperBodyBase(headY = 0.24f, headR = 0.14f, showRightArmNeutral = false)
            drawArmPath(Offset(0.32f, 0.42f), Offset(0.46f, 0.64f), Offset(0.66f, 0.41f))
            drawHandPad(0.66f, 0.40f, 0.10f, 0.06f)
            drawContactDot(0.66f, 0.41f)
        }

        YogiPoseGraphic.LEFT_HAND_ON_RIGHT_SHOULDER -> scope.run {
            // کف دست چپ (سمت راست تصویر) روی شانه راست (سمت چپ تصویر)
            drawUpperBodyBase(headY = 0.24f, headR = 0.14f, showLeftArmNeutral = false)
            drawArmPath(Offset(0.68f, 0.42f), Offset(0.54f, 0.64f), Offset(0.34f, 0.41f))
            drawHandPad(0.34f, 0.40f, 0.10f, 0.06f)
            drawContactDot(0.34f, 0.41f)
        }

        YogiPoseGraphic.THUMB_PINKY_PINCH -> scope.run {
            // شست و انگشت کوچک چسبیده به هم (سه انگشت میانی رها)
            drawHandPad(0.50f, 0.62f, 0.16f, 0.14f, fill = accent.copy(alpha = 0.25f))
            // انگشتان میانی نیمه‌باز بالا
            listOf(0.43f, 0.50f, 0.57f).forEach { fx ->
                drawLine(
                    color = ink.copy(alpha = 0.65f),
                    start = Offset(w * fx, h * 0.50f),
                    end = Offset(w * fx, h * 0.34f),
                    strokeWidth = strokeThin * 0.85f,
                    cap = StrokeCap.Round
                )
            }
            // شست و انگشت کوچک خمیده به سمت هم
            val pinchPath = Path().apply {
                moveTo(w * 0.34f, h * 0.58f)
                quadraticTo(w * 0.32f, h * 0.32f, w * 0.50f, h * 0.26f)
                quadraticTo(w * 0.68f, h * 0.32f, w * 0.66f, h * 0.58f)
            }
            drawPath(pinchPath, color = accent, style = Stroke(width = strokeBold, cap = StrokeCap.Round))
            drawContactDot(0.50f, 0.26f)
        }

        YogiPoseGraphic.HEAD_TILT, YogiPoseGraphic.HEAD_TILT_RIGHT -> scope.run {
            // سر کج به راست (سمت چپ تصویر) + فلش خمیدگی
            drawShouldersAndNeck(neckX = 0.50f, headOffsetX = -0.09f)
            drawHead(0.41f, 0.40f, 0.20f, tiltDeg = -22f)
            drawCurvedArrow(Offset(0.68f, 0.22f), Offset(0.32f, 0.20f), upBow = true, arrowAtEnd = true)
        }

        YogiPoseGraphic.HEAD_TILT_LEFT -> scope.run {
            // سر کج به چپ (سمت راست تصویر) + فلش خمیدگی
            drawShouldersAndNeck(neckX = 0.50f, headOffsetX = 0.09f)
            drawHead(0.59f, 0.40f, 0.20f, tiltDeg = 22f)
            drawCurvedArrow(Offset(0.32f, 0.22f), Offset(0.68f, 0.20f), upBow = true, arrowAtEnd = true)
        }

        YogiPoseGraphic.HAND_ON_KNEE -> scope.run {
            // دست چپ روی زانوی چپ (پروفیل نشسته)
            drawSeatedLegProfile(kneeX = 0.58f, kneeY = 0.54f)
            drawArmPath(Offset(0.24f, 0.26f), Offset(0.38f, 0.42f), Offset(0.56f, 0.50f))
            drawHandPad(0.57f, 0.49f, 0.11f, 0.055f)
            drawContactDot(0.57f, 0.52f)
        }

        YogiPoseGraphic.ELBOW_ON_KNEE -> scope.run {
            // آرنج چپ تکیه‌داده روی زانو
            drawSeatedLegProfile(kneeX = 0.58f, kneeY = 0.58f)
            drawLine(
                color = accent,
                start = Offset(w * 0.28f, h * 0.30f),
                end = Offset(w * 0.54f, h * 0.53f),
                strokeWidth = strokeBold,
                cap = StrokeCap.Round
            )
            drawLine(
                color = accent,
                start = Offset(w * 0.54f, h * 0.53f),
                end = Offset(w * 0.68f, h * 0.30f),
                strokeWidth = strokeBold,
                cap = StrokeCap.Round
            )
            drawContactDot(0.55f, 0.55f)
        }

        YogiPoseGraphic.THUMB_UP -> scope.run {
            drawFist(0.50f, 0.60f, 0.16f, drawKnuckles = true)
            drawLine(
                color = accent,
                start = Offset(w * 0.44f, h * 0.48f),
                end = Offset(w * 0.44f, h * 0.20f),
                strokeWidth = strokeBold * 1.25f,
                cap = StrokeCap.Round
            )
            drawCircle(color = secondary, radius = w * 0.045f, center = Offset(w * 0.44f, h * 0.20f))
        }

        YogiPoseGraphic.PINKY_UP -> scope.run {
            // مشت بسته، فقط انگشت کوچک راست (سمت راست مشت در نمای رو) بالا
            drawFist(0.47f, 0.60f, 0.16f, drawKnuckles = true)
            drawLine(
                color = accent,
                start = Offset(w * 0.62f, h * 0.50f),
                end = Offset(w * 0.64f, h * 0.22f),
                strokeWidth = strokeBold * 0.85f,
                cap = StrokeCap.Round
            )
            drawContactDot(0.64f, 0.22f, small = true)
        }

        YogiPoseGraphic.VICTORY_FINGERS -> scope.run {
            drawFist(0.50f, 0.64f, 0.15f)
            drawLine(
                color = accent,
                start = Offset(w * 0.46f, h * 0.52f),
                end = Offset(w * 0.34f, h * 0.20f),
                strokeWidth = strokeBold,
                cap = StrokeCap.Round
            )
            drawLine(
                color = accent,
                start = Offset(w * 0.54f, h * 0.52f),
                end = Offset(w * 0.66f, h * 0.20f),
                strokeWidth = strokeBold,
                cap = StrokeCap.Round
            )
        }

        YogiPoseGraphic.RIGHT_HAND_HOLD_LEFT_EAR -> scope.run {
            // گرفتن گوش چپ (سمت راست سر) با دست راست (عبور بازو از زیر چانه/سینه)
            drawHead(0.52f, 0.40f, 0.19f)
            drawEar(0.72f, 0.41f, active = true)
            drawArmPath(Offset(0.24f, 0.78f), Offset(0.50f, 0.76f), Offset(0.74f, 0.45f))
            drawHandPad(0.74f, 0.43f, 0.08f, 0.07f)
            drawContactDot(0.72f, 0.42f)
        }

        YogiPoseGraphic.FINGER_ON_EAR, YogiPoseGraphic.EAR_HOLD -> scope.run {
            // انگشت اشاره چپ روی گوش چپ (سمت راست سر)
            drawHead(0.46f, 0.42f, 0.20f)
            drawEar(0.67f, 0.42f, active = true)
            drawArmPath(Offset(0.84f, 0.80f), Offset(0.80f, 0.58f), Offset(0.70f, 0.44f))
            drawContactDot(0.68f, 0.43f)
        }

        YogiPoseGraphic.HAND_ON_FOREHEAD -> scope.run {
            // کف دست راست روی پیشانی (قسمت بالایی صورت، بالاتر از چشم‌ها)
            drawHead(0.50f, 0.50f, 0.22f)
            drawArmPath(Offset(0.20f, 0.78f), Offset(0.24f, 0.42f), Offset(0.48f, 0.36f))
            drawHandPad(0.50f, 0.35f, 0.15f, 0.06f)
            drawContactDot(0.50f, 0.36f)
        }

        YogiPoseGraphic.FINGERS_PINCH -> scope.run {
            // حلقه شست و اشاره (علامت OK) + سه انگشت صاف بالا
            drawHandPad(0.50f, 0.66f, 0.14f, 0.12f, fill = accent.copy(alpha = 0.25f))
            listOf(0.52f, 0.61f, 0.70f).forEach { fx ->
                drawLine(
                    color = ink.copy(alpha = 0.65f),
                    start = Offset(w * fx, h * 0.56f),
                    end = Offset(w * (fx + 0.04f), h * 0.28f),
                    strokeWidth = strokeThin * 0.85f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                color = accent,
                radius = w * 0.12f,
                center = Offset(w * 0.38f, h * 0.44f),
                style = Stroke(width = strokeBold)
            )
            drawContactDot(0.32f, 0.35f)
        }

        YogiPoseGraphic.ANKLE_ON_KNEE -> scope.run {
            // قوزک راست انداخته‌شده روی زانوی چپ (حالت عدد ۴ در نمای رو)
            drawUpperBodyBase(headY = 0.17f, headR = 0.10f, torsoTop = 0.28f, torsoBottom = 0.54f)
            // پای چپ تکیه‌گاه
            drawLine(color = ink, start = Offset(w * 0.58f, h * 0.54f), end = Offset(w * 0.62f, h * 0.86f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            // پای راست روی زانوی چپ
            val crossedLeg = Path().apply {
                moveTo(w * 0.42f, h * 0.54f)
                lineTo(w * 0.32f, h * 0.68f)
                lineTo(w * 0.60f, h * 0.70f)
            }
            drawPath(crossedLeg, color = accent, style = Stroke(width = strokeBold, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawContactDot(0.60f, 0.70f)
        }

        YogiPoseGraphic.BACK_HAND_ON_CHEEK -> scope.run {
            // پشت دست راست (سمت چپ صورت) روی گونه راست
            drawHead(0.54f, 0.44f, 0.22f)
            drawArmPath(Offset(0.18f, 0.82f), Offset(0.24f, 0.62f), Offset(0.36f, 0.52f))
            drawHandPad(0.37f, 0.51f, 0.085f, 0.11f)
            drawContactDot(0.40f, 0.51f)
        }

        YogiPoseGraphic.HAND_BEHIND_NECK -> scope.run {
            // دست راست پشت گردن (آرنج به کنار بالا رفته و کف دست پشت گردن)
            drawHead(0.50f, 0.32f, 0.15f)
            drawLine(
                color = ink,
                start = Offset(w * 0.50f, h * 0.47f),
                end = Offset(w * 0.50f, h * 0.60f),
                strokeWidth = strokeBold,
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = ink.copy(alpha = 0.12f),
                topLeft = Offset(w * 0.34f, h * 0.56f),
                size = Size(w * 0.32f, h * 0.28f),
                cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
            )
            drawArmPath(Offset(0.34f, 0.60f), Offset(0.18f, 0.36f), Offset(0.46f, 0.50f))
            drawHandPad(0.49f, 0.51f, 0.10f, 0.055f, fill = accent.copy(alpha = 0.85f))
            drawContactDot(0.50f, 0.51f)
        }

        YogiPoseGraphic.OPEN_PALM_FORWARD -> scope.run {
            // کف دست چپ کاملاً باز رو به جلو (۵ انگشت گشوده)
            drawHandPad(0.50f, 0.62f, 0.16f, 0.14f)
            val fingerTips = listOf(
                Offset(0.24f, 0.54f),
                Offset(0.34f, 0.24f),
                Offset(0.48f, 0.17f),
                Offset(0.61f, 0.22f),
                Offset(0.72f, 0.34f)
            )
            val fingerBases = listOf(
                Offset(0.36f, 0.60f),
                Offset(0.40f, 0.50f),
                Offset(0.49f, 0.49f),
                Offset(0.57f, 0.50f),
                Offset(0.63f, 0.54f)
            )
            fingerTips.indices.forEach { i ->
                drawLine(
                    color = accent,
                    start = Offset(w * fingerBases[i].x, h * fingerBases[i].y),
                    end = Offset(w * fingerTips[i].x, h * fingerTips[i].y),
                    strokeWidth = strokeBold * 0.72f,
                    cap = StrokeCap.Round
                )
            }
        }

        YogiPoseGraphic.LEFT_ELBOW_TUCKED -> scope.run {
            // آرنج چپ (سمت راست تصویر) چسبیده به پهلو
            drawUpperBodyBase(headY = 0.22f, headR = 0.13f, showLeftArmNeutral = false)
            drawArmPath(Offset(0.66f, 0.40f), Offset(0.68f, 0.62f), Offset(0.82f, 0.54f))
            drawContactDot(0.67f, 0.62f)
            drawStraightArrow(Offset(0.86f, 0.62f), Offset(0.73f, 0.62f))
        }

        YogiPoseGraphic.HEEL_RAISED -> scope.run {
            // پاشنه پای راست کمی بالا (نمای جانبی کف پا روی خط زمین)
            drawLine(
                color = ink.copy(alpha = 0.45f),
                start = Offset(w * 0.14f, h * 0.78f),
                end = Offset(w * 0.86f, h * 0.78f),
                strokeWidth = strokeThin,
                cap = StrokeCap.Round
            )
            // ساق پا و مچ مایل
            drawLine(color = ink, start = Offset(w * 0.44f, h * 0.22f), end = Offset(w * 0.40f, h * 0.58f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            val footPath = Path().apply {
                moveTo(w * 0.34f, h * 0.62f)
                lineTo(w * 0.62f, h * 0.75f)
                lineTo(w * 0.76f, h * 0.75f)
            }
            drawPath(footPath, color = accent, style = Stroke(width = strokeBold * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawContactDot(0.36f, 0.62f)
            drawStraightArrow(Offset(0.28f, 0.76f), Offset(0.28f, 0.60f))
        }

        YogiPoseGraphic.HAND_ON_STOMACH -> scope.run {
            // دستی روی شکم
            drawUpperBodyBase(headY = 0.22f, headR = 0.13f, showLeftArmNeutral = false)
            drawArmPath(Offset(0.67f, 0.41f), Offset(0.76f, 0.64f), Offset(0.51f, 0.67f))
            drawHandPad(0.50f, 0.67f, 0.12f, 0.065f)
            drawContactDot(0.50f, 0.67f)
        }

        // ─── کارت‌های نارنجی بدنی (تماس دو عضو) ─────────────────────────────────
        YogiPoseGraphic.TWO_HANDS_TOUCH -> scope.run {
            drawHandPad(0.36f, 0.50f, 0.13f, 0.22f)
            drawHandPad(0.64f, 0.50f, 0.13f, 0.22f, fill = secondary)
            drawContactDot(0.50f, 0.50f)
        }

        YogiPoseGraphic.TWO_INDEX_FINGERS_TOUCH -> scope.run {
            drawFist(0.22f, 0.54f, 0.11f)
            drawFist(0.78f, 0.54f, 0.11f, fill = secondary)
            drawLine(color = accent, start = Offset(w * 0.30f, h * 0.49f), end = Offset(w * 0.49f, h * 0.49f), strokeWidth = strokeBold * 0.9f, cap = StrokeCap.Round)
            drawLine(color = secondary, start = Offset(w * 0.70f, h * 0.49f), end = Offset(w * 0.51f, h * 0.49f), strokeWidth = strokeBold * 0.9f, cap = StrokeCap.Round)
            drawContactDot(0.50f, 0.49f)
        }

        YogiPoseGraphic.PALMS_TOGETHER -> scope.run {
            // کف دو دست به هم چسبیده (ژست سلام)
            drawHandPad(0.43f, 0.46f, 0.075f, 0.24f)
            drawHandPad(0.57f, 0.46f, 0.075f, 0.24f, fill = secondary)
            drawLine(color = ink, start = Offset(w * 0.36f, h * 0.78f), end = Offset(w * 0.43f, h * 0.68f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawLine(color = ink, start = Offset(w * 0.64f, h * 0.78f), end = Offset(w * 0.57f, h * 0.68f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawContactDot(0.50f, 0.46f)
        }

        YogiPoseGraphic.BOTH_ELBOWS_TUCKED -> scope.run {
            // هر دو آرنج چسبیده به پهلو
            drawUpperBodyBase(headY = 0.22f, headR = 0.13f, showRightArmNeutral = false, showLeftArmNeutral = false)
            drawArmPath(Offset(0.34f, 0.40f), Offset(0.32f, 0.62f), Offset(0.18f, 0.54f))
            drawArmPath(Offset(0.66f, 0.40f), Offset(0.68f, 0.62f), Offset(0.82f, 0.54f))
            drawContactDot(0.33f, 0.62f)
            drawContactDot(0.67f, 0.62f)
            drawStraightArrow(Offset(0.13f, 0.64f), Offset(0.26f, 0.64f))
            drawStraightArrow(Offset(0.87f, 0.64f), Offset(0.74f, 0.64f))
        }

        YogiPoseGraphic.WRISTS_TOUCH -> scope.run {
            // مچ دو دست به هم چسبیده و کف دست‌ها رو به بیرون
            drawLine(color = ink, start = Offset(w * 0.32f, h * 0.84f), end = Offset(w * 0.46f, h * 0.58f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawLine(color = ink, start = Offset(w * 0.68f, h * 0.84f), end = Offset(w * 0.54f, h * 0.58f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawHandPad(0.35f, 0.36f, 0.11f, 0.16f, rotationDeg = -28f)
            drawHandPad(0.65f, 0.36f, 0.11f, 0.16f, fill = secondary, rotationDeg = 28f)
            drawContactDot(0.50f, 0.57f)
        }

        YogiPoseGraphic.BACKS_OF_HANDS_TOUCH -> scope.run {
            // پشت دو دست به هم چسبیده (انگشت‌های شست به طرف بیرون)
            drawHandPad(0.41f, 0.46f, 0.085f, 0.22f)
            drawHandPad(0.59f, 0.46f, 0.085f, 0.22f, fill = secondary)
            drawLine(color = accent, start = Offset(w * 0.35f, h * 0.56f), end = Offset(w * 0.24f, h * 0.44f), strokeWidth = strokeBold * 0.85f, cap = StrokeCap.Round)
            drawLine(color = secondary, start = Offset(w * 0.65f, h * 0.56f), end = Offset(w * 0.76f, h * 0.44f), strokeWidth = strokeBold * 0.85f, cap = StrokeCap.Round)
            drawContactDot(0.50f, 0.46f)
        }

        YogiPoseGraphic.TWO_THUMBS_TOUCH -> scope.run {
            // نوک دو انگشت شست به هم چسبیده
            drawFist(0.24f, 0.58f, 0.12f)
            drawFist(0.76f, 0.58f, 0.12f, fill = secondary)
            drawLine(color = accent, start = Offset(w * 0.32f, h * 0.50f), end = Offset(w * 0.48f, h * 0.38f), strokeWidth = strokeBold * 1.1f, cap = StrokeCap.Round)
            drawLine(color = secondary, start = Offset(w * 0.68f, h * 0.50f), end = Offset(w * 0.52f, h * 0.38f), strokeWidth = strokeBold * 1.1f, cap = StrokeCap.Round)
            drawContactDot(0.50f, 0.38f)
        }

        YogiPoseGraphic.KNEES_TOGETHER -> scope.run {
            // دو زانو کاملاً چسبیده به هم
            drawLine(color = ink, start = Offset(w * 0.32f, h * 0.20f), end = Offset(w * 0.47f, h * 0.52f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawLine(color = ink, start = Offset(w * 0.68f, h * 0.20f), end = Offset(w * 0.53f, h * 0.52f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawLine(color = accent, start = Offset(w * 0.47f, h * 0.52f), end = Offset(w * 0.36f, h * 0.84f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawLine(color = accent, start = Offset(w * 0.53f, h * 0.52f), end = Offset(w * 0.64f, h * 0.84f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawContactDot(0.50f, 0.52f)
            drawStraightArrow(Offset(0.24f, 0.52f), Offset(0.41f, 0.52f))
            drawStraightArrow(Offset(0.76f, 0.52f), Offset(0.59f, 0.52f))
        }

        YogiPoseGraphic.FOREHEAD_AND_STOMACH -> scope.run {
            // هم‌زمان: دست چپ روی پیشانی + دست راست روی شکم
            drawUpperBodyBase(headY = 0.24f, headR = 0.14f, showRightArmNeutral = false, showLeftArmNeutral = false)
            drawArmPath(Offset(0.66f, 0.41f), Offset(0.78f, 0.26f), Offset(0.51f, 0.19f))
            drawHandPad(0.51f, 0.19f, 0.10f, 0.045f)
            drawArmPath(Offset(0.34f, 0.41f), Offset(0.24f, 0.62f), Offset(0.49f, 0.66f), armColor = secondary)
            drawHandPad(0.49f, 0.66f, 0.10f, 0.055f, fill = secondary)
            drawContactDot(0.51f, 0.20f)
            drawContactDot(0.49f, 0.66f)
        }

        YogiPoseGraphic.TWO_FISTS_TOUCH -> scope.run {
            drawFist(0.34f, 0.50f, 0.15f, drawKnuckles = true)
            drawFist(0.66f, 0.50f, 0.15f, fill = secondary, drawKnuckles = true)
            drawContactDot(0.50f, 0.50f)
        }

        YogiPoseGraphic.ARMS_CROSSED_ON_SHOULDERS -> scope.run {
            // دست‌ها ضربدری روی شانه‌های مخالف
            drawUpperBodyBase(headY = 0.23f, headR = 0.14f, showRightArmNeutral = false, showLeftArmNeutral = false)
            drawArmPath(Offset(0.32f, 0.42f), Offset(0.46f, 0.66f), Offset(0.66f, 0.41f))
            drawArmPath(Offset(0.68f, 0.42f), Offset(0.54f, 0.66f), Offset(0.34f, 0.41f), armColor = secondary)
            drawHandPad(0.66f, 0.40f, 0.09f, 0.055f)
            drawHandPad(0.34f, 0.40f, 0.09f, 0.055f, fill = secondary)
            drawContactDot(0.66f, 0.41f)
            drawContactDot(0.34f, 0.41f)
        }

        YogiPoseGraphic.PINKIES_HOOKED -> scope.run {
            // دو انگشت کوچک قلاب‌شده در هم
            drawFist(0.22f, 0.58f, 0.11f)
            drawFist(0.78f, 0.58f, 0.11f, fill = secondary)
            val leftHook = Path().apply {
                moveTo(w * 0.30f, h * 0.52f)
                quadraticTo(w * 0.46f, h * 0.36f, w * 0.52f, h * 0.48f)
            }
            val rightHook = Path().apply {
                moveTo(w * 0.70f, h * 0.52f)
                quadraticTo(w * 0.54f, h * 0.64f, w * 0.48f, h * 0.48f)
            }
            drawPath(leftHook, color = accent, style = Stroke(width = strokeBold, cap = StrokeCap.Round))
            drawPath(rightHook, color = secondary, style = Stroke(width = strokeBold, cap = StrokeCap.Round))
            drawContactDot(0.50f, 0.48f)
        }

        YogiPoseGraphic.ANKLES_TOGETHER -> scope.run {
            // دو مچ پا کنار هم چسبیده
            drawLine(color = ink, start = Offset(w * 0.34f, h * 0.18f), end = Offset(w * 0.45f, h * 0.70f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawLine(color = ink, start = Offset(w * 0.66f, h * 0.18f), end = Offset(w * 0.55f, h * 0.70f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawHandPad(0.37f, 0.78f, 0.10f, 0.06f)
            drawHandPad(0.63f, 0.78f, 0.10f, 0.06f, fill = secondary)
            drawContactDot(0.50f, 0.70f)
        }

        YogiPoseGraphic.TWO_HANDS_ON_EARS -> scope.run {
            // هر دو دست روی دو گوش
            drawHead(0.50f, 0.42f, 0.21f)
            drawEar(0.28f, 0.42f, active = true)
            drawEar(0.72f, 0.42f, active = true)
            drawArmPath(Offset(0.18f, 0.80f), Offset(0.18f, 0.56f), Offset(0.26f, 0.42f))
            drawArmPath(Offset(0.82f, 0.80f), Offset(0.82f, 0.56f), Offset(0.74f, 0.42f), armColor = secondary)
            drawContactDot(0.28f, 0.42f)
            drawContactDot(0.72f, 0.42f)
        }

        YogiPoseGraphic.ELBOW_TO_OPPOSITE_KNEE -> scope.run {
            // آرنج راست در تماس با زانوی چپ (حرکت مورب)
            drawHead(0.50f, 0.18f, 0.11f)
            drawLine(color = ink, start = Offset(w * 0.50f, h * 0.29f), end = Offset(w * 0.50f, h * 0.56f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            // آرنج راست پایین‌آمده به مرکز
            drawArmPath(Offset(0.36f, 0.34f), Offset(0.50f, 0.54f), Offset(0.62f, 0.42f))
            // زانوی چپ بالارفته به مرکز
            val legUp = Path().apply {
                moveTo(w * 0.54f, h * 0.56f)
                lineTo(w * 0.50f, h * 0.56f)
                lineTo(w * 0.66f, h * 0.84f)
            }
            drawPath(legUp, color = secondary, style = Stroke(width = strokeBold, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(color = ink.copy(alpha = 0.6f), start = Offset(w * 0.46f, h * 0.56f), end = Offset(w * 0.38f, h * 0.86f), strokeWidth = strokeThin, cap = StrokeCap.Round)
            drawContactDot(0.50f, 0.55f)
        }

        YogiPoseGraphic.FINGERTIPS_TENT -> scope.run {
            // خیمه نوک انگشتان دو دست
            drawHandPad(0.30f, 0.68f, 0.11f, 0.12f, rotationDeg = -22f)
            drawHandPad(0.70f, 0.68f, 0.11f, 0.12f, fill = secondary, rotationDeg = 22f)
            val peaks = listOf(0.46f to 0.28f, 0.50f to 0.24f, 0.54f to 0.32f)
            peaks.forEach { (px, py) ->
                drawLine(color = accent, start = Offset(w * 0.34f, h * 0.56f), end = Offset(w * px, h * py), strokeWidth = strokeThin, cap = StrokeCap.Round)
                drawLine(color = secondary, start = Offset(w * 0.66f, h * 0.56f), end = Offset(w * px, h * py), strokeWidth = strokeThin, cap = StrokeCap.Round)
                drawContactDot(px, py, small = true)
            }
        }

        // ─── کارت‌های نارنجی فیزیکی (تعادل کارت واقعی) ───────────────────────────────
        YogiPoseGraphic.PHYSICAL_CARD_BALANCE, YogiPoseGraphic.CARD_ON_FOREARM -> scope.run {
            // کارت روی ساعد افقی چپ
            drawArmPath(Offset(0.18f, 0.42f), Offset(0.24f, 0.68f), Offset(0.80f, 0.68f))
            drawHandPad(0.82f, 0.68f, 0.08f, 0.05f)
            drawPhysicalCard(0.52f, 0.50f, 0.32f, 0.22f)
            drawContactDot(0.52f, 0.65f)
        }

        YogiPoseGraphic.CARD_ON_BACK_OF_HAND -> scope.run {
            // کارت روی پشت دست راست افقی
            drawLine(color = ink, start = Offset(w * 0.16f, h * 0.68f), end = Offset(w * 0.42f, h * 0.68f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawHandPad(0.58f, 0.68f, 0.18f, 0.065f)
            drawPhysicalCard(0.58f, 0.46f, 0.28f, 0.26f)
            drawContactDot(0.58f, 0.61f)
        }

        YogiPoseGraphic.CARD_BETWEEN_FINGERS -> scope.run {
            // کارت بین انگشت اشاره و میانی
            drawHandPad(0.50f, 0.72f, 0.14f, 0.12f)
            drawLine(color = accent, start = Offset(w * 0.44f, h * 0.62f), end = Offset(w * 0.36f, h * 0.26f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawLine(color = accent, start = Offset(w * 0.56f, h * 0.62f), end = Offset(w * 0.64f, h * 0.26f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawPhysicalCard(0.50f, 0.38f, 0.20f, 0.28f)
            drawContactDot(0.40f, 0.44f, small = true)
            drawContactDot(0.60f, 0.44f, small = true)
        }

        YogiPoseGraphic.CARD_ON_HEAD -> scope.run {
            // کارت متعادل روی بالای سر
            drawHead(0.50f, 0.62f, 0.21f)
            drawPhysicalCard(0.50f, 0.32f, 0.38f, 0.14f)
            drawContactDot(0.50f, 0.40f)
        }

        YogiPoseGraphic.CARD_CHIN_SHOULDER -> scope.run {
            // کارت فشرده‌شده بین چانه و شانه راست
            drawShouldersAndNeck(neckX = 0.54f, headOffsetX = -0.06f)
            drawHead(0.48f, 0.38f, 0.18f, tiltDeg = -18f)
            drawPhysicalCard(0.32f, 0.54f, 0.22f, 0.16f, angleDeg = 18f)
            drawContactDot(0.36f, 0.48f, small = true)
            drawContactDot(0.30f, 0.61f, small = true)
        }

        YogiPoseGraphic.CARD_ON_ELBOW -> scope.run {
            // کارت متعادل روی آرنج خم‌شده
            drawArmPath(Offset(0.28f, 0.78f), Offset(0.54f, 0.52f), Offset(0.76f, 0.72f))
            drawPhysicalCard(0.54f, 0.36f, 0.30f, 0.18f)
            drawContactDot(0.54f, 0.48f)
        }

        YogiPoseGraphic.CARD_BETWEEN_PALMS -> scope.run {
            // کارت بین دو کف دست عمودی
            drawHandPad(0.34f, 0.52f, 0.08f, 0.22f)
            drawHandPad(0.66f, 0.52f, 0.08f, 0.22f, fill = secondary)
            drawPhysicalCard(0.50f, 0.46f, 0.18f, 0.30f)
            drawContactDot(0.41f, 0.48f, small = true)
            drawContactDot(0.59f, 0.48f, small = true)
        }

        YogiPoseGraphic.CARD_ON_FOREHEAD -> scope.run {
            // کارت روی پیشانی سر کج‌شده رو به بالا + فلش بالا
            drawHead(0.50f, 0.56f, 0.21f, tiltDeg = -10f)
            drawPhysicalCard(0.50f, 0.36f, 0.32f, 0.14f, angleDeg = -8f)
            drawContactDot(0.50f, 0.42f)
            drawStraightArrow(Offset(0.80f, 0.52f), Offset(0.80f, 0.28f))
        }

        YogiPoseGraphic.CARD_ON_KNEE -> scope.run {
            // کارت روی زانوی راست
            drawSeatedLegProfile(kneeX = 0.58f, kneeY = 0.60f)
            drawPhysicalCard(0.58f, 0.44f, 0.28f, 0.16f)
            drawContactDot(0.58f, 0.55f)
        }

        YogiPoseGraphic.CARD_BETWEEN_THUMBS -> scope.run {
            // کارت بین دو انگشت شست
            drawFist(0.20f, 0.66f, 0.11f)
            drawFist(0.80f, 0.66f, 0.11f, fill = secondary)
            drawLine(color = accent, start = Offset(w * 0.26f, h * 0.56f), end = Offset(w * 0.40f, h * 0.46f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawLine(color = secondary, start = Offset(w * 0.74f, h * 0.56f), end = Offset(w * 0.60f, h * 0.46f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawPhysicalCard(0.50f, 0.44f, 0.20f, 0.28f)
            drawContactDot(0.40f, 0.46f, small = true)
            drawContactDot(0.60f, 0.46f, small = true)
        }

        YogiPoseGraphic.CARD_ON_SHOULDER -> scope.run {
            // کارت روی شانه چپ (سمت راست تصویر)
            drawUpperBodyBase(headY = 0.30f, headR = 0.14f)
            drawPhysicalCard(0.70f, 0.32f, 0.26f, 0.15f)
            drawContactDot(0.68f, 0.42f)
        }

        YogiPoseGraphic.POSTURE_STANCE -> scope.run {
            drawHead(0.50f, 0.20f, 0.12f)
            drawLine(color = ink, start = Offset(w * 0.50f, h * 0.32f), end = Offset(w * 0.50f, h * 0.58f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawLine(color = accent, start = Offset(w * 0.50f, h * 0.58f), end = Offset(w * 0.36f, h * 0.86f), strokeWidth = strokeBold, cap = StrokeCap.Round)
            drawLine(color = accent, start = Offset(w * 0.50f, h * 0.58f), end = Offset(w * 0.66f, h * 0.80f), strokeWidth = strokeBold, cap = StrokeCap.Round)
        }
    }
}

private class YogiDrawHelper(
    private val drawScope: DrawScope,
    val w: Float,
    val h: Float,
    val strokeThin: Float,
    val strokeBold: Float,
    val accent: Color,
    val secondary: Color,
    val ink: Color,
    val contactGold: Color,
    val onCardContrast: Color
) {
    fun DrawScope.drawHead(cxN: Float, cyN: Float, rN: Float, tiltDeg: Float = 0f) {
        val center = Offset(w * cxN, h * cyN)
        val r = w * rN
        rotate(degrees = tiltDeg, pivot = center) {
            drawCircle(color = accent.copy(alpha = 0.14f), radius = r, center = center)
            drawCircle(color = ink, radius = r, center = center, style = Stroke(width = strokeThin))
            val eyeDx = r * 0.34f
            val eyeY = center.y - r * 0.12f
            drawCircle(color = ink, radius = r * 0.10f, center = Offset(center.x - eyeDx, eyeY))
            drawCircle(color = ink, radius = r * 0.10f, center = Offset(center.x + eyeDx, eyeY))
            // لبخند ملایم برای جهت واضح صورت
            drawArc(
                color = ink.copy(alpha = 0.72f),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.28f, center.y + r * 0.08f),
                size = Size(r * 0.56f, r * 0.32f),
                style = Stroke(width = strokeThin * 0.75f, cap = StrokeCap.Round)
            )
        }
    }

    fun DrawScope.drawNose(cxN: Float, cyN: Float) {
        drawCircle(color = ink, radius = w * 0.032f, center = Offset(w * cxN, h * cyN))
    }

    fun DrawScope.drawEar(cxN: Float, cyN: Float, active: Boolean) {
        drawOval(
            color = if (active) accent else ink.copy(alpha = 0.25f),
            topLeft = Offset(w * cxN - w * 0.045f, h * cyN - h * 0.065f),
            size = Size(w * 0.09f, h * 0.13f)
        )
        drawOval(
            color = if (active) secondary else ink,
            topLeft = Offset(w * cxN - w * 0.045f, h * cyN - h * 0.065f),
            size = Size(w * 0.09f, h * 0.13f),
            style = Stroke(width = strokeThin * 0.8f)
        )
    }

    fun DrawScope.drawShouldersAndNeck(neckX: Float, headOffsetX: Float = 0f) {
        drawLine(
            color = ink,
            start = Offset(w * neckX, h * 0.58f),
            end = Offset(w * (neckX + headOffsetX * 0.35f), h * 0.66f),
            strokeWidth = strokeBold,
            cap = StrokeCap.Round
        )
        drawLine(
            color = ink,
            start = Offset(w * 0.24f, h * 0.68f),
            end = Offset(w * 0.76f, h * 0.68f),
            strokeWidth = strokeBold,
            cap = StrokeCap.Round
        )
    }

    fun DrawScope.drawUpperBodyBase(
        headY: Float,
        headR: Float,
        torsoTop: Float = headY + headR + 0.05f,
        torsoBottom: Float = 0.86f,
        showRightArmNeutral: Boolean = true,
        showLeftArmNeutral: Boolean = true
    ) {
        drawHead(0.50f, headY, headR)
        drawRoundRect(
            color = ink.copy(alpha = 0.11f),
            topLeft = Offset(w * 0.34f, h * torsoTop),
            size = Size(w * 0.32f, h * (torsoBottom - torsoTop)),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
        drawRoundRect(
            color = ink.copy(alpha = 0.65f),
            topLeft = Offset(w * 0.34f, h * torsoTop),
            size = Size(w * 0.32f, h * (torsoBottom - torsoTop)),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
            style = Stroke(width = strokeThin * 0.8f)
        )
        if (showRightArmNeutral) {
            drawLine(
                color = ink.copy(alpha = 0.45f),
                start = Offset(w * 0.34f, h * (torsoTop + 0.04f)),
                end = Offset(w * 0.26f, h * (torsoBottom - 0.06f)),
                strokeWidth = strokeThin,
                cap = StrokeCap.Round
            )
        }
        if (showLeftArmNeutral) {
            drawLine(
                color = ink.copy(alpha = 0.45f),
                start = Offset(w * 0.66f, h * (torsoTop + 0.04f)),
                end = Offset(w * 0.74f, h * (torsoBottom - 0.06f)),
                strokeWidth = strokeThin,
                cap = StrokeCap.Round
            )
        }
    }

    fun DrawScope.drawSeatedLegProfile(kneeX: Float, kneeY: Float) {
        val path = Path().apply {
            moveTo(w * 0.22f, h * kneeY)
            lineTo(w * kneeX, h * kneeY)
            lineTo(w * kneeX, h * 0.86f)
        }
        drawPath(
            path = path,
            color = ink,
            style = Stroke(width = strokeBold * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    fun DrawScope.drawArmPath(startN: Offset, elbowN: Offset, endN: Offset, armColor: Color = accent) {
        val path = Path().apply {
            moveTo(w * startN.x, h * startN.y)
            lineTo(w * elbowN.x, h * elbowN.y)
            lineTo(w * endN.x, h * endN.y)
        }
        drawPath(
            path = path,
            color = armColor,
            style = Stroke(width = strokeBold, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    fun DrawScope.drawHandPad(
        cxN: Float,
        cyN: Float,
        rxN: Float,
        ryN: Float,
        fill: Color = accent,
        rotationDeg: Float = 0f
    ) {
        val center = Offset(w * cxN, h * cyN)
        val topLeft = Offset(center.x - w * rxN, center.y - h * ryN)
        val rectSize = Size(w * rxN * 2f, h * ryN * 2f)
        rotate(degrees = rotationDeg, pivot = center) {
            drawOval(color = fill, topLeft = topLeft, size = rectSize)
            drawOval(
                color = secondary,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = strokeThin * 0.7f)
            )
        }
    }

    fun DrawScope.drawFist(
        cxN: Float,
        cyN: Float,
        rN: Float,
        fill: Color = accent,
        drawKnuckles: Boolean = false
    ) {
        val tl = Offset(w * (cxN - rN), h * (cyN - rN * 0.85f))
        val sz = Size(w * rN * 2f, h * rN * 1.7f)
        drawRoundRect(
            color = fill,
            topLeft = tl,
            size = sz,
            cornerRadius = CornerRadius(w * rN * 0.55f, w * rN * 0.55f)
        )
        drawRoundRect(
            color = secondary,
            topLeft = tl,
            size = sz,
            cornerRadius = CornerRadius(w * rN * 0.55f, w * rN * 0.55f),
            style = Stroke(width = strokeThin * 0.7f)
        )
        if (drawKnuckles) {
            drawLine(
                color = onCardContrast.copy(alpha = 0.75f),
                start = Offset(tl.x + sz.width * 0.2f, tl.y + sz.height * 0.52f),
                end = Offset(tl.x + sz.width * 0.8f, tl.y + sz.height * 0.52f),
                strokeWidth = strokeThin * 0.7f,
                cap = StrokeCap.Round
            )
        }
    }

    fun DrawScope.drawContactDot(cxN: Float, cyN: Float, small: Boolean = false) {
        val c = Offset(w * cxN, h * cyN)
        val outerR = if (small) w * 0.055f else w * 0.075f
        drawCircle(color = contactGold, radius = outerR, center = c)
        drawCircle(color = secondary, radius = outerR * 0.52f, center = c)
    }

    fun DrawScope.drawPhysicalCard(
        cxN: Float,
        cyN: Float,
        widthN: Float,
        heightN: Float,
        angleDeg: Float = 0f
    ) {
        val center = Offset(w * cxN, h * cyN)
        val cw = w * widthN
        val ch = h * heightN
        val tl = Offset(center.x - cw / 2f, center.y - ch / 2f)
        rotate(degrees = angleDeg, pivot = center) {
            drawRoundRect(
                color = YogiPhysicalBadgeIndigo,
                topLeft = tl,
                size = Size(cw, ch),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                color = contactGold,
                topLeft = tl,
                size = Size(cw, ch),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                style = Stroke(width = strokeThin * 0.75f)
            )
            drawCircle(
                color = contactGold,
                radius = minOf(cw, ch) * 0.22f,
                center = center
            )
        }
    }

    fun DrawScope.drawStraightArrow(startN: Offset, endN: Offset) {
        val s = Offset(w * startN.x, h * startN.y)
        val e = Offset(w * endN.x, h * endN.y)
        drawLine(color = accent, start = s, end = e, strokeWidth = strokeThin * 0.85f, cap = StrokeCap.Round)
        val angle = kotlin.math.atan2((e.y - s.y).toDouble(), (e.x - s.x).toDouble())
        val headLen = w * 0.075f
        val wing1 = Offset(
            e.x - (headLen * cos(angle - PI / 6)).toFloat(),
            e.y - (headLen * sin(angle - PI / 6)).toFloat()
        )
        val wing2 = Offset(
            e.x - (headLen * cos(angle + PI / 6)).toFloat(),
            e.y - (headLen * sin(angle + PI / 6)).toFloat()
        )
        drawLine(color = accent, start = e, end = wing1, strokeWidth = strokeThin * 0.85f, cap = StrokeCap.Round)
        drawLine(color = accent, start = e, end = wing2, strokeWidth = strokeThin * 0.85f, cap = StrokeCap.Round)
    }

    fun DrawScope.drawCurvedArrow(startN: Offset, endN: Offset, upBow: Boolean, arrowAtEnd: Boolean) {
        val s = Offset(w * startN.x, h * startN.y)
        val e = Offset(w * endN.x, h * endN.y)
        val midX = (s.x + e.x) / 2f
        val midY = ((s.y + e.y) / 2f) + (if (upBow) -h * 0.14f else h * 0.14f)
        val path = Path().apply {
            moveTo(s.x, s.y)
            quadraticTo(midX, midY, e.x, e.y)
        }
        drawPath(path, color = accent, style = Stroke(width = strokeThin * 0.85f, cap = StrokeCap.Round))
        if (arrowAtEnd) {
            val angle = kotlin.math.atan2((e.y - midY).toDouble(), (e.x - midX).toDouble())
            val headLen = w * 0.075f
            val wing1 = Offset(
                e.x - (headLen * cos(angle - PI / 6)).toFloat(),
                e.y - (headLen * sin(angle - PI / 6)).toFloat()
            )
            val wing2 = Offset(
                e.x - (headLen * cos(angle + PI / 6)).toFloat(),
                e.y - (headLen * sin(angle + PI / 6)).toFloat()
            )
            drawLine(color = accent, start = e, end = wing1, strokeWidth = strokeThin * 0.85f, cap = StrokeCap.Round)
            drawLine(color = accent, start = e, end = wing2, strokeWidth = strokeThin * 0.85f, cap = StrokeCap.Round)
        }
    }
}
