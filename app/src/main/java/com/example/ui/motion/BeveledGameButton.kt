package com.example.ui.motion

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Glossy 3D beveled arcade/board-game button with vibrant top highlight gradient,
 * darker 3D bottom lip that compresses on press via [MutableInteractionSource],
 * crisp bold label + optional leading icon, and clean disabled styling.
 */
@Composable
fun BeveledGameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    topColor: Color = Color(0xFF10B981),
    bottomLipColor: Color = Color(0xFF047857),
    contentColor: Color = Color.White,
    cornerRadius: Dp = 16.dp,
    lipDepth: Dp = 5.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val effectiveTop = if (enabled) topColor else Color(0xFF9CA3AF)
    val effectiveHighlight = remember(effectiveTop) {
        Color(
            red = (effectiveTop.red + (1f - effectiveTop.red) * 0.28f).coerceIn(0f, 1f),
            green = (effectiveTop.green + (1f - effectiveTop.green) * 0.28f).coerceIn(0f, 1f),
            blue = (effectiveTop.blue + (1f - effectiveTop.blue) * 0.28f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val effectiveLip = if (enabled) bottomLipColor else Color(0xFF6B7280)
    val effectiveContent = if (enabled) contentColor else Color.White.copy(alpha = 0.78f)
    val shape = RoundedCornerShape(cornerRadius)

    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) lipDepth - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 60),
        label = "beveled_button_press"
    )

    Box(
        modifier = modifier
            .height(50.dp + lipDepth)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        // 3D Bottom Lip Base
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .align(Alignment.BottomCenter)
                .background(color = effectiveLip, shape = shape)
        )

        // Elevated Glossy Top Face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .offset(y = pressOffset)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(effectiveHighlight, effectiveTop)
                    ),
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            // Subtle top gloss rim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (enabled) 0.34f else 0.14f),
                                Color.Transparent
                            )
                        ),
                        shape = RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
                    )
            )

            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = effectiveContent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = effectiveContent,
                    maxLines = 1
                )
            }
        }
    }
}
