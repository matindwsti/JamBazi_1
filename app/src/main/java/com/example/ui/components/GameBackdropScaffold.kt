package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R

/**
 * نگاشت قطعی شناسه بازی به نام منبع پس‌زمینه تمام‌صفحه در `drawable-nodpi`.
 */
fun gameBackdropResName(gameId: String): String? = when (gameId) {
    "haft_khabis" -> "bg_game_haft_khabis"
    "uno" -> "bg_game_uno"
    "chahar_barg" -> "bg_game_chahar_barg"
    "yogi" -> "bg_game_yogi"
    "khafashi" -> "bg_game_khafashi"
    "dots_and_boxes" -> "bg_game_dots_and_boxes"
    "esm_famil" -> "bg_game_esm_famil"
    "codenames" -> "bg_game_codenames"
    "spy" -> "bg_game_spy"
    else -> null
}

/**
 * نگاشت شناسه بازی به شناسه Drawable پس‌زمینه تمام‌صفحه.
 */
@DrawableRes
fun gameBackdropDrawableRes(gameId: String): Int? = when (gameId) {
    "haft_khabis" -> R.drawable.bg_game_haft_khabis
    "uno" -> R.drawable.bg_game_uno
    "chahar_barg" -> R.drawable.bg_game_chahar_barg
    "yogi" -> R.drawable.bg_game_yogi
    "khafashi" -> R.drawable.bg_game_khafashi
    "dots_and_boxes" -> R.drawable.bg_game_dots_and_boxes
    "esm_famil" -> R.drawable.bg_game_esm_famil
    "codenames" -> R.drawable.bg_game_codenames
    "spy" -> R.drawable.bg_game_spy
    else -> null
}

/**
 * پوسته پس‌زمینه تمام‌صفحه برای هر ۹ بازی با حجاب خوانایی متناسب با تم روشن/تاریک.
 * در محیط‌های آزمون یا نبود منبع، بدون خطا به پس‌زمینه عادی تم بازمی‌گردد.
 */
@Composable
fun GameBackdropScaffold(
    gameId: String,
    modifier: Modifier = Modifier,
    ambientTintColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val drawableRes = remember(gameId) { gameBackdropDrawableRes(gameId) }
    val hasValidResource = remember(context, drawableRes) {
        drawableRes != null && runCatching {
            context.resources.getResourceName(drawableRes)
        }.isSuccess
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("game_backdrop_$gameId")
    ) {
        if (hasValidResource && drawableRes != null) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            val scrimColors = if (isDark) {
                listOf(
                    Color(0xB8080D18),
                    Color(0x780B1222),
                    Color(0xB0070C17)
                )
            } else {
                listOf(
                    Color(0xD4F8F5EE),
                    Color(0xA6F7F3EA),
                    Color(0xCCF6F2E7)
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Brush.verticalGradient(scrimColors))
            )
        } else {
            val fallbackBg = if (isDark) Color(0xFF0E1526) else Color(0xFFF9F7F2)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(fallbackBg)
            )
        }

        if (ambientTintColor != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ambientTintColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        content()
    }
}
