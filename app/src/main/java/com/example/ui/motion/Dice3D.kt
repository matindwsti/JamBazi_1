package com.example.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.LocalGameAnimationSpeed
import com.example.ui.components.LocalTabletopAnimationsEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * تاس سه‌بعدی پرسپکتیو واقعی روی Canvas (الهام‌گرفته از Ludo King و Monopoly GO):
 * - مکعب پرسپکتیو با نمایش هم‌زمان رویه عاجی براق و دیواره‌های جانبی سایه‌خورده بر اساس زوایای چرخش
 * - نقاط گود و براق پرسپکتیو‌شده (قرمز یاقوتی برای ۱ و ۴ به‌صورت پیش‌فرض، ذغالی عمیق برای سایرین)
 * - سایه زمینی پویا و مستقل روی میز که با بالا رفتن تاس کوچک‌تر، نرم‌تر و جابه‌جا می‌شود
 * - فیزیک پرتاب واقعی شامل ۳ پرش میراشونده (بلند -> متوسط -> لرزش ظریف نشیمن) و کاهش تدریجی سرعت چرخش
 */
@Composable
fun Dice3D(
    value: Int,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    rollTrigger: Any? = value,
    animateOnMount: Boolean = false,
    bodyColor: Color = Color(0xFFFFFAF0),
    edgeColor: Color = Color(0xFFD6C5A7),
    crimsonPipColor: Color = Color(0xFFC62828),
    darkPipColor: Color = Color(0xFF1E293B),
    crimsonFaces: Set<Int> = setOf(1, 4),
    hapticsEnabled: Boolean = true,
    spinSeed: Int = 0,
    onRollFinished: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val safeValue = value.coerceIn(1, 6)
    val density = LocalDensity.current.density
    val haptics = LocalHapticFeedback.current
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val animationSpeed = LocalGameAnimationSpeed.current

    val rollProgress = remember { Animatable(1f) }
    var isFirstComposition by remember { mutableIntStateOf(1) }

    val spinDirX = remember(spinSeed) { if (spinSeed % 2 == 0) 1f else -1f }
    val spinDirY = remember(spinSeed) { if (spinSeed % 3 == 0) -1f else 1f }
    val spinDirZ = remember(spinSeed) { if (spinSeed % 2 == 0) -1f else 1f }

    LaunchedEffect(rollTrigger, safeValue) {
        if (isFirstComposition == 1 && !animateOnMount) {
            isFirstComposition = 0
            rollProgress.snapTo(1f)
            return@LaunchedEffect
        }
        isFirstComposition = 0

        if (!animationsEnabled || GamePacingConfig.instantForTests || rollTrigger == null) {
            rollProgress.snapTo(1f)
            onRollFinished?.invoke()
            return@LaunchedEffect
        }

        if (hapticsEnabled) {
            runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }

        val durationMs = GamePacingConfig.diceRollDurationMs(animationSpeed)
        rollProgress.snapTo(0f)
        var bounceOneTicked = false
        var bounceTwoTicked = false
        rollProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
        ) {
            if (hapticsEnabled) {
                if (!bounceOneTicked && this.value >= 0.52f) {
                    bounceOneTicked = true
                    runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                }
                if (!bounceTwoTicked && this.value >= 0.80f) {
                    bounceTwoTicked = true
                    runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                }
            }
        }

        if (hapticsEnabled) {
            runCatching { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
        }
        onRollFinished?.invoke()
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(clickableModifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val t = rollProgress.value.coerceIn(0f, 1f)
            val isResting = t >= 0.999f

            // ۳ پرش میراشونده فیزیکی (بلند -> متوسط -> نشیمن ریز)
            val airHeight = if (isResting) 0f else computeDampedBounceHeight(t)
            val driftX = if (isResting) 0f else {
                val damp = (1f - t).pow(1.6f)
                sin(t * 2.5f * PI).toFloat() * this.size.width * 0.14f * damp * spinDirY
            }

            // کاهش تدریجی سرعت چرخش حول سه محور + تکان ظریف در پرش سوم
            val rotEase = 1f - (1f - t).pow(3.2f)
            val wobbleEnv = if (isResting) 0f else if (t > 0.72f) {
                val u = (t - 0.72f) / 0.28f
                sin(u * 3f * PI).toFloat() * (1f - u) * 0.18f
            } else {
                0f
            }

            // زاویه ملایم سه‌بعدی در حالت سکون تا لبه‌ها و عمق مکعب دیده شوند
            val restPitch = -0.22f
            val restYaw = 0.18f
            val restRoll = 0.03f

            val pitch = restPitch + spinDirX * (4f * PI.toFloat()) * (1f - rotEase) + wobbleEnv * 0.8f
            val yaw = restYaw + spinDirY * (4f * PI.toFloat()) * (1f - rotEase) - wobbleEnv * 0.5f
            val roll = restRoll + spinDirZ * (2f * PI.toFloat()) * (1f - rotEase) + wobbleEnv * 0.35f

            val maxLiftPx = this.size.height * 0.52f
            val dieLiftPx = airHeight * maxLiftPx
            val dieScale = 1f + airHeight * 0.18f

            // ۱. سایه زمینی مستقل روی سطح میز (با اوج گرفتن تاس کوچک‌تر، محوتر و کمی به راست-پایین می‌رود)
            drawDynamicDieGroundShadow(
                dieSize = this.size.minDimension,
                airHeight = airHeight,
                driftX = driftX,
                density = density
            )

            // ۲. مکعب سه‌بعدی پرسپکتیو معلق در هوا
            val cubeCenter = Offset(
                x = this.size.width / 2f + driftX,
                y = this.size.height / 2f - dieLiftPx
            )
            drawPerspectiveDieCube(
                center = cubeCenter,
                halfExtent = this.size.minDimension * 0.31f * dieScale,
                frontFaceValue = safeValue,
                pitchRad = pitch,
                yawRad = yaw,
                rollRad = roll,
                bodyColor = bodyColor,
                edgeColor = edgeColor,
                crimsonPipColor = crimsonPipColor,
                darkPipColor = darkPipColor,
                crimsonFaces = crimsonFaces
            )
        }
    }
}

/**
 * قاب مخملی-چوبی لمسی (Felt Dice Tray) برای نگه‌داری تاس‌های بازی‌های رومیزی.
 */
@Composable
fun FeltDiceTray(
    modifier: Modifier = Modifier,
    feltCenterColor: Color = Color(0xFF14532D),
    feltEdgeColor: Color = Color(0xFF0A2E1A),
    woodLightColor: Color = Color(0xFF7A4824),
    woodDarkColor: Color = Color(0xFF3E200C),
    accentGoldColor: Color = Color(0xFFD9A441),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = woodDarkColor,
        border = BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(
                listOf(accentGoldColor.copy(alpha = 0.85f), woodLightColor, accentGoldColor.copy(alpha = 0.65f))
            )
        ),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(woodLightColor, Color(0xFF5A3116), woodDarkColor)
                    )
                )
                .padding(5.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(feltCenterColor, feltEdgeColor)
                    )
                )
                .border(
                    width = 1.dp,
                    color = accentGoldColor.copy(alpha = 0.38f),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * مجموعه دوتایی تاس سه‌بعدی برای مونوپولی و بازی‌های دو تاسی با جهت چرخش مستقل برای هر تاس.
 */
@Composable
fun DualDice3D(
    dieOne: Int,
    dieTwo: Int,
    modifier: Modifier = Modifier,
    dieSize: Dp = 58.dp,
    spacing: Dp = 12.dp,
    rollTrigger: Any? = Pair(dieOne, dieTwo),
    animateOnMount: Boolean = false,
    hapticsEnabled: Boolean = true,
    onRollFinished: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.testTag("dual_dice_3d"),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Dice3D(
            value = dieOne,
            size = dieSize,
            rollTrigger = rollTrigger,
            animateOnMount = animateOnMount,
            hapticsEnabled = hapticsEnabled,
            spinSeed = 0,
            onRollFinished = onRollFinished,
            onClick = onClick,
            modifier = Modifier.testTag("die_3d_first")
        )
        Dice3D(
            value = dieTwo,
            size = dieSize,
            rollTrigger = rollTrigger,
            animateOnMount = animateOnMount,
            hapticsEnabled = false,
            spinSeed = 1,
            onClick = onClick,
            modifier = Modifier.testTag("die_3d_second")
        )
    }
}

/**
 * منحنی فیزیکی ۳ پرش میراشونده:
 * - پرش ۱ (بلند): 0.00..0.52 با اوج 1.00
 * - پرش ۲ (متوسط): 0.52..0.80 با اوج 0.42
 * - پرش ۳ (نشیمن ظریف): 0.80..1.00 با اوج 0.13
 */
internal fun computeDampedBounceHeight(t: Float): Float {
    val clamped = t.coerceIn(0f, 1f)
    return when {
        clamped < 0.52f -> {
            val u = clamped / 0.52f
            4f * u * (1f - u)
        }
        clamped < 0.80f -> {
            val u = (clamped - 0.52f) / 0.28f
            4f * u * (1f - u) * 0.42f
        }
        else -> {
            val u = (clamped - 0.80f) / 0.20f
            4f * u * (1f - u) * 0.13f
        }
    }
}

private data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Vec3(x * scalar, y * scalar, z * scalar)
    fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z
    fun normalized(): Vec3 {
        val len = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-5f)
        return Vec3(x / len, y / len, z / len)
    }
}

private fun rotateVec3(v: Vec3, pitch: Float, yaw: Float, roll: Float): Vec3 {
    // Rotate around X (pitch)
    val cp = cos(pitch)
    val sp = sin(pitch)
    val x1 = v.x
    val y1 = v.y * cp - v.z * sp
    val z1 = v.y * sp + v.z * cp

    // Rotate around Y (yaw)
    val cy = cos(yaw)
    val sy = sin(yaw)
    val x2 = x1 * cy + z1 * sy
    val y2 = y1
    val z2 = -x1 * sy + z1 * cy

    // Rotate around Z (roll)
    val cr = cos(roll)
    val sr = sin(roll)
    val x3 = x2 * cr - y2 * sr
    val y3 = x2 * sr + y2 * cr
    val z3 = z2

    return Vec3(x3, y3, z3)
}

private fun projectVec3(v: Vec3, center: Offset, scale: Float, focal: Float = 4.6f): Offset {
    val persp = focal / (focal - v.z).coerceAtLeast(1.2f)
    return Offset(
        x = center.x + v.x * scale * persp,
        y = center.y + v.y * scale * persp
    )
}

private data class CubeFaceDef(
    val value: Int,
    val normal: Vec3,
    val uAxis: Vec3,
    val vAxis: Vec3
)

/**
 * چیدمان استاندارد مکعب تاس طوری که وجوه روبه‌رو همیشه جمعشان ۷ باشد
 * و وجه روبه‌روی دوربین در پایان پرتاب دقیقاً [frontValue] باشد.
 */
private fun buildStandardDieFaces(frontValue: Int): List<CubeFaceDef> {
    val front = frontValue.coerceIn(1, 6)
    val (right, top) = when (front) {
        1 -> 2 to 3
        2 -> 3 to 1
        3 -> 1 to 2
        4 -> 6 to 2
        5 -> 6 to 3
        else -> 5 to 4
    }
    val back = 7 - front
    val left = 7 - right
    val bottom = 7 - top
    return listOf(
        CubeFaceDef(front, Vec3(0f, 0f, 1f), Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f)),
        CubeFaceDef(back, Vec3(0f, 0f, -1f), Vec3(-1f, 0f, 0f), Vec3(0f, 1f, 0f)),
        CubeFaceDef(right, Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f)),
        CubeFaceDef(left, Vec3(-1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, 1f, 0f)),
        CubeFaceDef(top, Vec3(0f, -1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f)),
        CubeFaceDef(bottom, Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f))
    )
}

private fun DrawScope.drawDynamicDieGroundShadow(
    dieSize: Float,
    airHeight: Float,
    driftX: Float,
    density: Float
) {
    val baseW = dieSize * 0.78f
    val baseH = dieSize * 0.30f
    val scale = 1f - 0.34f * airHeight
    val w = baseW * scale
    val h = baseH * scale
    val alpha = (0.44f - 0.24f * airHeight).coerceIn(0.10f, 0.48f)
    val shadowCenter = Offset(
        x = size.width / 2f + driftX * 0.55f + airHeight * dieSize * 0.22f + 1.5f * density,
        y = size.height * 0.80f + airHeight * dieSize * 0.10f
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = alpha), Color.Black.copy(alpha = alpha * 0.42f), Color.Transparent),
            center = shadowCenter,
            radius = (w * 0.58f).coerceAtLeast(1f)
        ),
        topLeft = Offset(shadowCenter.x - w / 2f, shadowCenter.y - h / 2f),
        size = Size(w, h)
    )
}

private fun DrawScope.drawPerspectiveDieCube(
    center: Offset,
    halfExtent: Float,
    frontFaceValue: Int,
    pitchRad: Float,
    yawRad: Float,
    rollRad: Float,
    bodyColor: Color,
    edgeColor: Color,
    crimsonPipColor: Color,
    darkPipColor: Color,
    crimsonFaces: Set<Int>
) {
    val lightDir = Vec3(-0.44f, -0.58f, 0.68f).normalized()
    val faces = buildStandardDieFaces(frontFaceValue)

    data class VisibleFace(
        val def: CubeFaceDef,
        val rotNormal: Vec3,
        val rotCenter: Vec3,
        val rotU: Vec3,
        val rotV: Vec3
    )

    val visible = faces.mapNotNull { def ->
        val rn = rotateVec3(def.normal, pitchRad, yawRad, rollRad)
        if (rn.z <= 0.01f) return@mapNotNull null
        VisibleFace(
            def = def,
            rotNormal = rn,
            rotCenter = rotateVec3(def.normal, pitchRad, yawRad, rollRad),
            rotU = rotateVec3(def.uAxis, pitchRad, yawRad, rollRad),
            rotV = rotateVec3(def.vAxis, pitchRad, yawRad, rollRad)
        )
    }.sortedBy { it.rotCenter.z }

    val bevelStrokePx = (halfExtent * 0.24f).coerceAtLeast(2.2f)
    val rimColor = lerp(edgeColor, Color(0xFF7B6548), 0.55f)

    visible.forEach { vf ->
        val diffuse = vf.rotNormal.dot(lightDir).coerceIn(0f, 1f)
        val aoShade = (0.35f + 0.65f * diffuse)
        val topLit = lerp(edgeColor, Color.White, 0.52f + 0.36f * aoShade)
        val baseFace = lerp(lerp(edgeColor, Color(0xFF9C8664), 0.40f), bodyColor, aoShade)
        val shadowCorner = lerp(lerp(edgeColor, Color(0xFF7E684A), 0.55f), edgeColor, aoShade * 0.85f)

        // ۴ گوشه بیرونی وجه برای بدنه گرد لبه‌تراش‌شده
        val outerCorners = listOf(
            projectVec3(vf.rotCenter - vf.rotU - vf.rotV, center, halfExtent),
            projectVec3(vf.rotCenter + vf.rotU - vf.rotV, center, halfExtent),
            projectVec3(vf.rotCenter + vf.rotU + vf.rotV, center, halfExtent),
            projectVec3(vf.rotCenter - vf.rotU + vf.rotV, center, halfExtent)
        )
        val outerPath = Path().apply {
            moveTo(outerCorners[0].x, outerCorners[0].y)
            lineTo(outerCorners[1].x, outerCorners[1].y)
            lineTo(outerCorners[2].x, outerCorners[2].y)
            lineTo(outerCorners[3].x, outerCorners[3].y)
            close()
        }

        // دیواره لبه‌تراش (بِوِل) عاجی-گرم برای عمق سه‌بعدی واقعی
        val bevelColor = lerp(rimColor, edgeColor, aoShade * 0.72f)
        drawPath(
            path = outerPath,
            color = bevelColor,
            style = Stroke(width = bevelStrokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
        drawPath(path = outerPath, color = bevelColor)

        // سطح براق داخلی وجه
        val inset = 0.90f
        val innerCorners = listOf(
            projectVec3(vf.rotCenter - vf.rotU * inset - vf.rotV * inset, center, halfExtent),
            projectVec3(vf.rotCenter + vf.rotU * inset - vf.rotV * inset, center, halfExtent),
            projectVec3(vf.rotCenter + vf.rotU * inset + vf.rotV * inset, center, halfExtent),
            projectVec3(vf.rotCenter - vf.rotU * inset + vf.rotV * inset, center, halfExtent)
        )
        val innerPath = Path().apply {
            moveTo(innerCorners[0].x, innerCorners[0].y)
            lineTo(innerCorners[1].x, innerCorners[1].y)
            lineTo(innerCorners[2].x, innerCorners[2].y)
            lineTo(innerCorners[3].x, innerCorners[3].y)
            close()
        }

        drawPath(
            path = innerPath,
            brush = Brush.linearGradient(
                colors = listOf(topLit, baseFace, shadowCorner),
                start = innerCorners[0],
                end = innerCorners[2]
            )
        )

        // نوار ظریف انعکاس نور بالا-چپ روی وجه روبه‌رو
        if (vf.rotNormal.z > 0.3f) {
            drawPath(
                path = innerPath,
                color = Color.White.copy(alpha = (0.38f * diffuse).coerceIn(0.08f, 0.42f)),
                style = Stroke(width = (halfExtent * 0.08f).coerceAtLeast(1.0f), join = StrokeJoin.Round)
            )
        }

        // نقاط گود پرسپکتیو‌شده (فقط روی وجوهی که به اندازه کافی رو به دوربین هستند)
        if (vf.rotNormal.z > 0.14f) {
            val pipColor = if (vf.def.value in crimsonFaces) crimsonPipColor else darkPipColor
            val pipRadiusFactor = if (vf.def.value == 1) 0.255f else 0.18f
            val pipOffsets = dieFacePipUvOffsets(vf.def.value)

            pipOffsets.forEach { (pu, pv) ->
                val pipCenter3 = vf.rotCenter + vf.rotU * pu + vf.rotV * pv
                val pipCenterPx = projectVec3(pipCenter3, center, halfExtent)

                // حلقه سایه گودی (کمی رو به بالا-چپ)
                val cavityPath = buildProjectedDiscPath(
                    center3 = pipCenter3,
                    uAxis = vf.rotU,
                    vAxis = vf.rotV,
                    radius = pipRadiusFactor * 1.12f,
                    screenCenter = center,
                    scale = halfExtent
                )
                drawPath(
                    path = cavityPath,
                    color = Color.Black.copy(alpha = 0.24f * vf.rotNormal.z.coerceIn(0.3f, 1f))
                )

                // بدنه اصلی نقطه با گرادیان براق یاقوتی/ذغالی
                val pipPath = buildProjectedDiscPath(
                    center3 = pipCenter3,
                    uAxis = vf.rotU,
                    vAxis = vf.rotV,
                    radius = pipRadiusFactor,
                    screenCenter = center,
                    scale = halfExtent
                )
                val rimR = (halfExtent * pipRadiusFactor * 1.35f).coerceAtLeast(1.5f)
                drawPath(
                    path = pipPath,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            lerp(pipColor, Color.Black, 0.36f),
                            pipColor,
                            lerp(pipColor, Color.White, 0.12f)
                        ),
                        center = Offset(pipCenterPx.x - rimR * 0.16f, pipCenterPx.y - rimR * 0.16f),
                        radius = rimR
                    )
                )

                // نقطه برق ظریف داخل حفره پایین-راست
                if (vf.rotNormal.z > 0.42f) {
                    val catch3 = pipCenter3 + vf.rotU * (pipRadiusFactor * 0.30f) + vf.rotV * (pipRadiusFactor * 0.30f)
                    val catchPx = projectVec3(catch3, center, halfExtent)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.34f * vf.rotNormal.z),
                        radius = (halfExtent * pipRadiusFactor * 0.22f).coerceAtLeast(0.8f),
                        center = catchPx
                    )
                }
            }
        }
    }
}

private fun buildProjectedDiscPath(
    center3: Vec3,
    uAxis: Vec3,
    vAxis: Vec3,
    radius: Float,
    screenCenter: Offset,
    scale: Float,
    segments: Int = 12
): Path {
    val path = Path()
    for (i in 0 until segments) {
        val a = (2.0 * PI * i / segments).toFloat()
        val p3 = center3 + uAxis * (cos(a) * radius) + vAxis * (sin(a) * radius)
        val pt = projectVec3(p3, screenCenter, scale)
        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    path.close()
    return path
}

private fun dieFacePipUvOffsets(value: Int): List<Pair<Float, Float>> {
    val d = 0.49f
    return when (value.coerceIn(1, 6)) {
        1 -> listOf(0f to 0f)
        2 -> listOf(-d to -d, d to d)
        3 -> listOf(-d to -d, 0f to 0f, d to d)
        4 -> listOf(-d to -d, d to -d, -d to d, d to d)
        5 -> listOf(-d to -d, d to -d, 0f to 0f, -d to d, d to d)
        else -> listOf(
            -d to -d * 1.05f, d to -d * 1.05f,
            -d to 0f, d to 0f,
            -d to d * 1.05f, d to d * 1.05f
        )
    }
}
