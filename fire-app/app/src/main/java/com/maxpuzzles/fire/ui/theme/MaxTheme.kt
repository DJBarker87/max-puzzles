package com.maxpuzzles.fire.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Typography
import androidx.compose.ui.unit.sp

object MaxColors {
    val SpaceDark = Color(0xFF0F0F23)
    val SpaceMid = Color(0xFF1A1A3E)
    val SpaceRaised = Color(0xFF25254E)
    val Primary = Color(0xFF22C55E)
    val Pink = Color(0xFFFB7185)
    val Gold = Color(0xFFFBBF24)
    val Cyan = Color(0xFF67E8F9)
    val Purple = Color(0xFFA78BFA)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFC7C7D1)
    val Error = Color(0xFFF87171)
    val Teal = Color(0xFF5EEAD4)
}

private val MaxColorScheme = darkColorScheme(
    primary = MaxColors.Primary,
    onPrimary = Color(0xFF06190C),
    secondary = MaxColors.Cyan,
    onSecondary = MaxColors.SpaceDark,
    tertiary = MaxColors.Gold,
    background = MaxColors.SpaceDark,
    onBackground = MaxColors.TextPrimary,
    surface = MaxColors.SpaceMid,
    onSurface = MaxColors.TextPrimary,
    surfaceVariant = MaxColors.SpaceRaised,
    onSurfaceVariant = MaxColors.TextSecondary,
    error = MaxColors.Error,
)

private val MaxTypography = Typography(
    displaySmall = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
    ),
    headlineMedium = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 17.sp,
        lineHeight = 25.sp,
    ),
    bodyMedium = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    labelLarge = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    ),
)

@Composable
fun MaxPuzzlesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaxColorScheme,
        typography = MaxTypography,
        content = content,
    )
}
