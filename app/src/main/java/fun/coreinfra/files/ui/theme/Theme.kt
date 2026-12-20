package `fun`.coreinfra.files.ui.theme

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
    val Bg = Color(0xFF090A0D)
    val Surface = Color(0xFF111318)
    val SurfaceElevated = Color(0xFF181B22)
    val SurfaceHighlight = Color(0xFF20242E)
    val Border = Color(0x1FFFFFFF)
    val BorderStrong = Color(0x33FFFFFF)

    val TextPrimary = Color(0xFFFAF9F5)
    val TextSecondary = Color(0xFF9C9A92)
    val TextMuted = Color(0xFF6B6A64)

    val Terracotta = Color(0xFFD97757)
    val TerracottaSoft = Color(0x28D97757)
    val Sage = Color(0xFF4EBE86)
    val SageSoft = Color(0x224EBE86)
    val Steel = Color(0xFF6CA0D4)
    val SteelSoft = Color(0x226CA0D4)
    val Ochre = Color(0xFFE0AE56)
    val OchreSoft = Color(0x22E0AE56)
    val Plum = Color(0xFFA98AD4)
    val PlumSoft = Color(0x22A98AD4)
    val Danger = Color(0xFFE06C61)
    val DangerSoft = Color(0x24E06C61)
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
        fontSize = 22.sp,
        letterSpacing = (-0.4).sp,
        color = CoreColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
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
        letterSpacing = 0.2.sp,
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
