package com.example.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Glossy 3D pip die (faces 1..6) with beveled edge thickness, recessed colored pips,
 * specular highlight, drop shadow, multi-axis 3D tumble physics, and haptic landing feedback.
 */
@Composable
fun Dice3D(
    value: Int,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    rollTrigger: Any? = value,
    animateOnMount: Boolean = false,
    bodyColor: Color = Color(0xFFFFFBF2),
    edgeColor: Color = Color(0xFFD9CBB3),
    crimsonPipColor: Color = Color(0xFFC62828),
    darkPipColor: Color = Color(0xFF1F2937),
    crimsonFaces: Set<Int> = setOf(1, 4),
    hapticsEnabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val safeValue = value.coerceIn(1, 6)
    val density = LocalDensity.current.density
    val haptics = LocalHapticFeedback.current

    val rotX = remember { Animatable(0f) }
    val rotY = remember { Animatable(0f) }
    val rotZ = remember { Animatable(0f) }
    val liftY = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    var displayedFace by remember { mutableIntStateOf(safeValue) }
    var isFirstComposition by remember { mutableIntStateOf(1) }

    LaunchedEffect(rollTrigger, safeValue) {
        if (isFirstComposition == 1 && !animateOnMount) {
            isFirstComposition = 0
            displayedFace = safeValue
            return@LaunchedEffect
        }
        isFirstComposition = 0

        if (hapticsEnabled) {
            runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }

        // Cycle intermediate faces mid-air while tumbling
        val faceJob = launch {
            val sequence = listOf(
                ((safeValue + 1) % 6) + 1,
                ((safeValue + 4) % 6) + 1,
                ((safeValue + 2) % 6) + 1,
                ((safeValue + 5) % 6) + 1,
                safeValue
            )
            sequence.forEachIndexed { idx, face ->
                displayedFace = face
                if (idx < sequence.lastIndex) delay(70L)
            }
        }

        // Toss upward & spin across all three axes
        val spinX = launch {
            rotX.snapTo(0f)
            rotX.animateTo(
                targetValue = 720f,
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
            )
            rotX.snapTo(0f)
        }
        val spinY = launch {
            rotY.snapTo(0f)
            rotY.animateTo(
                targetValue = 540f,
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
            )
            rotY.snapTo(0f)
        }
        val spinZ = launch {
            rotZ.snapTo(0f)
            rotZ.animateTo(
                targetValue = 360f,
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
            )
            rotZ.snapTo(0f)
        }
        val bounce = launch {
            liftY.animateTo(-28f, tween(durationMillis = 190, easing = FastOutSlowInEasing))
            liftY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
        val pop = launch {
            scale.animateTo(1.16f, tween(durationMillis = 180))
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        faceJob.join()
        spinX.join()
        spinY.join()
        spinZ.join()
        bounce.join()
        pop.join()
        displayedFace = safeValue

        if (hapticsEnabled) {
            runCatching { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
        }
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
            .then(clickableModifier)
            .graphicsLayer {
                translationY = liftY.value * density
                rotationX = rotX.value
                rotationY = rotY.value
                rotationZ = rotZ.value
                scaleX = scale.value
                scaleY = scale.value
                cameraDistance = 12f * density
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            drawDie3D(
                face = displayedFace,
                bodyColor = bodyColor,
                edgeColor = edgeColor,
                pipColor = if (displayedFace in crimsonFaces) crimsonPipColor else darkPipColor
            )
        }
    }
}

/**
 * Dual dice convenience wrapper for Monopoly / Tajer Shahr and two-dice board games.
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
            onClick = onClick,
            modifier = Modifier.testTag("die_3d_first")
        )
        Dice3D(
            value = dieTwo,
            size = dieSize,
            rollTrigger = rollTrigger,
            animateOnMount = animateOnMount,
            hapticsEnabled = false,
            onClick = onClick,
            modifier = Modifier.testTag("die_3d_second")
        )
    }
}

private fun DrawScope.drawDie3D(
    face: Int,
    bodyColor: Color,
    edgeColor: Color,
    pipColor: Color
) {
    val w = size.width
    val h = size.height
    val corner = w * 0.22f
    val thickness = h * 0.11f

    // Grounded contact drop shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(w * 0.08f, h * 0.14f + thickness * 0.6f),
        size = Size(w * 0.86f, h * 0.82f),
        cornerRadius = CornerRadius(corner, corner)
    )

    // Beveled 3D bottom/side thickness
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(edgeColor, edgeColor.copy(alpha = 0.88f), Color(0xFF9E8E76)),
            startY = thickness,
            endY = h
        ),
        topLeft = Offset(w * 0.04f, thickness * 0.9f),
        size = Size(w * 0.92f, h * 0.88f),
        cornerRadius = CornerRadius(corner, corner)
    )

    // Glossy ivory top face
    val faceTopLeft = Offset(w * 0.04f, h * 0.02f)
    val faceSize = Size(w * 0.92f, h * 0.84f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color.White, bodyColor, edgeColor.copy(alpha = 0.35f)),
            start = faceTopLeft,
            end = Offset(faceTopLeft.x + faceSize.width, faceTopLeft.y + faceSize.height)
        ),
        topLeft = faceTopLeft,
        size = faceSize,
        cornerRadius = CornerRadius(corner, corner)
    )

    // Specular shine highlight along top-left
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.68f), Color.Transparent),
            startY = faceTopLeft.y + h * 0.03f,
            endY = faceTopLeft.y + faceSize.height * 0.42f
        ),
        topLeft = Offset(faceTopLeft.x + w * 0.07f, faceTopLeft.y + h * 0.04f),
        size = Size(faceSize.width * 0.86f, faceSize.height * 0.34f),
        cornerRadius = CornerRadius(corner * 0.7f, corner * 0.7f)
    )

    // Pips grid inside the face
    val pipRadius = w * (if (face == 1) 0.115f else 0.082f)
    val cx = faceTopLeft.x + faceSize.width / 2f
    val cy = faceTopLeft.y + faceSize.height / 2f
    val dx = faceSize.width * 0.255f
    val dy = faceSize.height * 0.255f

    val coords = when (face) {
        1 -> listOf(Offset(cx, cy))
        2 -> listOf(Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy))
        3 -> listOf(Offset(cx - dx, cy - dy), Offset(cx, cy), Offset(cx + dx, cy + dy))
        4 -> listOf(
            Offset(cx - dx, cy - dy),
            Offset(cx + dx, cy - dy),
            Offset(cx - dx, cy + dy),
            Offset(cx + dx, cy + dy)
        )
        5 -> listOf(
            Offset(cx - dx, cy - dy),
            Offset(cx + dx, cy - dy),
            Offset(cx, cy),
            Offset(cx - dx, cy + dy),
            Offset(cx + dx, cy + dy)
        )
        else -> listOf(
            Offset(cx - dx, cy - dy),
            Offset(cx + dx, cy - dy),
            Offset(cx - dx, cy),
            Offset(cx + dx, cy),
            Offset(cx - dx, cy + dy),
            Offset(cx + dx, cy + dy)
        )
    }

    coords.forEach { center ->
        // Recessed shadow rim
        drawCircle(
            color = Color.Black.copy(alpha = 0.28f),
            radius = pipRadius * 1.08f,
            center = Offset(center.x, center.y - pipRadius * 0.08f)
        )
        // Main pip cavity
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pipColor, pipColor.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.45f)),
                center = Offset(center.x - pipRadius * 0.2f, center.y - pipRadius * 0.2f),
                radius = pipRadius * 1.3f
            ),
            radius = pipRadius,
            center = center
        )
        // Tiny bottom-right inner catchlight
        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = pipRadius * 0.22f,
            center = Offset(center.x + pipRadius * 0.28f, center.y + pipRadius * 0.28f)
        )
    }
}
