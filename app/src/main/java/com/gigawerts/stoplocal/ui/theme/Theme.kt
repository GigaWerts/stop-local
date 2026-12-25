package com.gigawerts.stoplocal.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Cream = Color(0xFFFFF6E8)
val CreamDeep = Color(0xFFF3E6D3)
val Ink = Color(0xFF1E1B3A)
val InkSoft = Color(0xFF625D78)
val Coral = Color(0xFFFF5A5F)
val CoralDark = Color(0xFFD93E45)
val CoralSoft = Color(0xFFFFE3E4)
val Yellow = Color(0xFFFFD166)
val YellowSoft = Color(0xFFFFF1CC)
val Teal = Color(0xFF17A99A)
val TealDark = Color(0xFF0E7D72)
val TealSoft = Color(0xFFDDF5F1)
val Purple = Color(0xFF7C5CFC)
val Blue = Color(0xFF3A86FF)
val Pink = Color(0xFFF15BB5)
val Green = Color(0xFF35A86B)
val Orange = Color(0xFFFF8A3D)
val SurfaceWhite = Color(0xFFFFFFFF)
val CardBorder = Color(0x141E1B3A)

/** Eight distinct avatar colors; the host always gets index 0. */
val PlayerPalette: List<Color> = listOf(Coral, Teal, Purple, Blue, Pink, Green, Orange, Yellow)

fun playerColor(index: Int): Color = PlayerPalette[index.mod(PlayerPalette.size)]

fun onPlayerColor(index: Int): Color = if (index.mod(PlayerPalette.size) == PlayerPalette.lastIndex) Ink else Color.White

private val StopColors = lightColorScheme(
    primary = Coral,
    onPrimary = Color.White,
    primaryContainer = CoralSoft,
    onPrimaryContainer = Ink,
    secondary = Yellow,
    onSecondary = Ink,
    secondaryContainer = YellowSoft,
    onSecondaryContainer = Ink,
    tertiary = Teal,
    onTertiary = Color.White,
    background = Cream,
    onBackground = Ink,
    surface = SurfaceWhite,
    onSurface = Ink,
    surfaceVariant = CreamDeep,
    onSurfaceVariant = InkSoft,
    outline = Ink.copy(alpha = 0.24f),
    outlineVariant = Ink.copy(alpha = 0.10f),
    error = CoralDark,
    onError = Color.White
)

private val StopTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 46.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    )
)

private val StopShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun StopTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StopColors,
        typography = StopTypography,
        shapes = StopShapes,
        content = content
    )
}
