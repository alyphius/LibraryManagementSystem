package com.workineh.librarymanagement.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val RoyalPurple = Color(0xFF6C4CE3)
val VibrantBlue = Color(0xFF3985F7)
val AccentPink = Color(0xFFED5AA7)
val Emerald = Color(0xFF20B486)
val Amber = Color(0xFFF5A623)
val Coral = Color(0xFFEF5350)
val Lavender = Color(0xFFF5F3FC)
val DarkNavy = Color(0xFF20243A)

val BrandGradient = Brush.linearGradient(listOf(RoyalPurple, VibrantBlue, AccentPink))
val PurpleBlueGradient = Brush.linearGradient(listOf(RoyalPurple, VibrantBlue))
val BluePinkGradient = Brush.linearGradient(listOf(VibrantBlue, AccentPink))
val GreenGradient = Brush.linearGradient(listOf(Emerald, VibrantBlue))
val AmberGradient = Brush.linearGradient(listOf(Amber, AccentPink))
val CoralGradient = Brush.linearGradient(listOf(Coral, AccentPink))

private val LightColors = lightColorScheme(
    primary = RoyalPurple, onPrimary = Color.White, secondary = VibrantBlue, onSecondary = Color.White,
    tertiary = AccentPink, onTertiary = Color.White, error = Coral,
    background = Lavender, onBackground = DarkNavy, surface = Color.White, onSurface = DarkNavy,
    surfaceVariant = Color(0xFFEAE6FA), onSurfaceVariant = Color(0xFF5B607A), outline = Color(0xFFC9C3E6),
    primaryContainer = Color(0xFFE6E0FF), onPrimaryContainer = Color(0xFF2B1A80),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9B85FF), onPrimary = Color(0xFF1B1140), secondary = Color(0xFF7DB2FF), tertiary = Color(0xFFFF8CC6), error = Color(0xFFFF8A80),
    background = Color(0xFF14121F), onBackground = Color(0xFFEDEAFB), surface = Color(0xFF1F1C30), onSurface = Color(0xFFEDEAFB),
    surfaceVariant = Color(0xFF2B2745), onSurfaceVariant = Color(0xFFB7B3D1), outline = Color(0xFF4A4570),
    primaryContainer = Color(0xFF3A2D80), onPrimaryContainer = Color(0xFFE6E0FF),
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
)

private val AppShapes = Shapes(
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
)

@Composable
fun LibraryTheme(mode: String = "system", content: @Composable () -> Unit) {
    val dark = when (mode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, typography = AppTypography, shapes = AppShapes, content = content)
}
