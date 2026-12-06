package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

object BloxColors {
    val BgDark = Color(0xFF0D0D14)
    val BgTop = Color(0xFF171726)
    val Panel = Color(0xFF1C1C2E)
    val BoardBg = Color(0xFF14141F)
    val EmptyCell = Color(0xFF23233A)
    val TextPrimary = Color(0xFFF2F1FA)
    val TextDim = Color(0xFF9A97B3)
    val Gold = Color(0xFFF5C542)
    val Accent = Color(0xFF7C5CFF)
    val AccentDark = Color(0xFF6A3DF0)
    val AccentLight = Color(0xFF8B6CFF)
    val GreenLight = Color(0xFF34D399)
    val GreenDark = Color(0xFF059669)
    val Lime = Color(0xFFA3E635)
    val DoneCardTop = Color(0xFF243B2E)
    val DoneCardBottom = Color(0xFF1C2E24)
    val ModalTop = Color(0xFF22223A)
    val ModalBottom = Color(0xFF16162A)
    val StarInactive = Color(0xFF3A3A55)
    val ToastBg = Color(0xFF262640)

    val GlowTop = Color(0xFF2A2350)
    val GlowBottom = Color(0xFF123A4D)

    val BlockGradients: List<Pair<Color, Color>> = listOf(
        Color(0xFFF87171) to Color(0xFFDC2626), // c0 Red
        Color(0xFFFB923C) to Color(0xFFEA580C), // c1 Orange
        Color(0xFFFACC15) to Color(0xFFCA8A04), // c2 Yellow
        Color(0xFF4ADE80) to Color(0xFF16A34A), // c3 Green
        Color(0xFF22D3EE) to Color(0xFF0891B2), // c4 Cyan
        Color(0xFF60A5FA) to Color(0xFF2563EB), // c5 Blue
        Color(0xFFC084FC) to Color(0xFF9333EA), // c6 Purple
        Color(0xFFF472B6) to Color(0xFFDB2777)  // c7 Pink
    )

    val LogoRainbow = listOf(
        Color(0xFFF87171),
        Color(0xFFFB923C),
        Color(0xFFFACC15),
        Color(0xFF4ADE80),
        Color(0xFF22D3EE),
        Color(0xFFC084FC)
    )
}

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
    Font(R.font.outfit, FontWeight.ExtraBold),
    Font(R.font.outfit, FontWeight.Black)
)

private val BloxDarkScheme = darkColorScheme(
    primary = BloxColors.Accent,
    onPrimary = Color.White,
    secondary = BloxColors.GreenLight,
    onSecondary = Color.White,
    background = BloxColors.BgDark,
    onBackground = BloxColors.TextPrimary,
    surface = BloxColors.Panel,
    onSurface = BloxColors.TextPrimary,
    surfaceVariant = BloxColors.EmptyCell,
    onSurfaceVariant = BloxColors.TextDim
)

private val BloxTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 52.sp,
        lineHeight = 56.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        lineHeight = 22.sp
    )
)

@Composable
fun BloxGridTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BloxDarkScheme,
        typography = BloxTypography,
        content = content
    )
}

@Composable
fun BloxBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BloxColors.BgTop, BloxColors.BgDark)
                )
            )
            .drawBehind {
                // Top-center purple radial glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BloxColors.GlowTop.copy(alpha = 0.85f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, -size.height * 0.06f),
                        radius = maxOf(size.width, size.height) * 0.65f
                    ),
                    center = Offset(size.width * 0.5f, -size.height * 0.06f),
                    radius = maxOf(size.width, size.height) * 0.65f
                )
                // Bottom-right teal radial glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BloxColors.GlowBottom.copy(alpha = 0.8f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.9f, size.height * 1.05f),
                        radius = maxOf(size.width, size.height) * 0.55f
                    ),
                    center = Offset(size.width * 0.9f, size.height * 1.05f),
                    radius = maxOf(size.width, size.height) * 0.55f
                )
            },
        content = content
    )
}
