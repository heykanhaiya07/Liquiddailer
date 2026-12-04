package com.kanhaiya.liquidglassdialer

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Har style ka apna rang, key shape aur call button rang. */
data class StyleTheme(
    val accent: Color,
    val callGreen: Color,
    val keyShape: Shape,
    val wallpaper: Brush,
    val glassAlpha: Float
)

fun styleTheme(style: DialerStyle, dark: Boolean): StyleTheme = when (style) {
    DialerStyle.COLOROS17 -> StyleTheme(
        accent = Color(0xFF2E7CF6),
        callGreen = Color(0xFF22C55E),
        keyShape = CircleShape, // bade gol keys
        wallpaper = if (dark) Brush.verticalGradient(
            listOf(Color(0xFF0B1026), Color(0xFF14324A), Color(0xFF3A1C50))
        ) else Brush.verticalGradient(
            listOf(Color(0xFFBFE3FF), Color(0xFFDFF6E9), Color(0xFFFFD9EC))
        ), // aurora wallpaper
        glassAlpha = if (dark) 0.22f else 0.45f
    )
    DialerStyle.ORIGINOS7 -> StyleTheme(
        accent = Color(0xFF2563EB),
        callGreen = Color(0xFF16A34A),
        keyShape = RoundedCornerShape(28.dp), // squircle keys
        wallpaper = if (dark) Brush.verticalGradient(
            listOf(Color(0xFF050B1E), Color(0xFF0B2A5B))
        ) else Brush.verticalGradient(
            listOf(Color(0xFFDBEAFE), Color(0xFFFFFFFF))
        ),
        glassAlpha = if (dark) 0.20f else 0.55f
    )
    DialerStyle.ORIGINOS6 -> StyleTheme(
        accent = Color(0xFF7C3AED),
        callGreen = Color(0xFF22C55E),
        keyShape = RoundedCornerShape(20.dp), // classic look
        wallpaper = if (dark) Brush.verticalGradient(
            listOf(Color(0xFF150A2E), Color(0xFF2E1065))
        ) else Brush.verticalGradient(
            listOf(Color(0xFFEDE9FE), Color(0xFFF5F3FF))
        ), // jamuni / purple theme
        glassAlpha = if (dark) 0.20f else 0.50f
    )
}
