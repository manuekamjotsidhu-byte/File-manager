package com.corefiles.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object CoreColors {
    val Bg = Color(0xFF111110)
    val Surface = Color(0xFF181816)
    val SurfaceElevated = Color(0xFF201F1C)
    val SurfaceHighlight = Color(0xFF272622)
    val Border = Color(0xFF2E2D29)
    val BorderStrong = Color(0xFF3E3C37)

    val TextPrimary = Color(0xFFFAF9F5)
    val TextSecondary = Color(0xFFA09D94)
    val TextMuted = Color(0xFF6F6D66)

    val Terracotta = Color(0xFFD97757)
    val TerracottaSoft = Color(0x26D97757)
    val Sage = Color(0xFF6CA57B)
    val SageSoft = Color(0x1F6CA57B)
    val Steel = Color(0xFF7FA3C4)
    val SteelSoft = Color(0x1F7FA3C4)
    val Ochre = Color(0xFFD4A857)
    val OchreSoft = Color(0x1FD4A857)
    val Plum = Color(0xFFA88EBA)
    val PlumSoft = Color(0x1FA88EBA)
    val Danger = Color(0xFFD97268)
    val DangerSoft = Color(0x1FD97268)
}

private val CoreDarkScheme = darkColorScheme(
    primary = CoreColors.Terracotta,
    onPrimary = Color(0xFF141210),
    primaryContainer = CoreColors.TerracottaSoft,
    onPrimaryContainer = CoreColors.TextPrimary,
    secondary = CoreColors.Sage,
    background = CoreColors.Bg,
    onBackground = CoreColors.TextPrimary,
    surface = CoreColors.Surface,
    onSurface = CoreColors.TextPrimary,
    surfaceVariant = CoreColors.SurfaceElevated,
    onSurfaceVariant = CoreColors.TextSecondary,
    outline = CoreColors.Border,
    error = CoreColors.Danger
)

private val CoreTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        letterSpacing = (-0.3).sp,
        color = CoreColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        letterSpacing = (-0.1).sp,
        color = CoreColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = CoreColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = CoreColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        color = CoreColors.TextMuted
    )
)

@Composable
fun CoreFilesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CoreDarkScheme,
        typography = CoreTypography,
        content = content
    )
}
