package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class HubPalette(
    val bg: Color,
    val bgElev: Color,
    val card: Color,
    val cardHover: Color,
    val border: Color,
    val text: Color,
    val textMuted: Color,
    val accent: Color,
    val accentStrong: Color,
    val accentSoft: Color,
    val teal: Color,
    val amber: Color,
    val rose: Color,
    val emerald: Color,
    val isDark: Boolean
)

val DarkHubPalette = HubPalette(
    bg = Color(0xFF0B0B0F),
    bgElev = Color(0xFF15151B),
    card = Color(0xFF1C1C24),
    cardHover = Color(0xFF24242F),
    border = Color(0xFF2A2A36),
    text = Color(0xFFF3F2F7),
    textMuted = Color(0xFF9A98AB),
    accent = Color(0xFFA78BFA),
    accentStrong = Color(0xFF8B5CF6),
    accentSoft = Color(0x24A78BFA),
    teal = Color(0xFF2DD4BF),
    amber = Color(0xFFFBBF24),
    rose = Color(0xFFFB7185),
    emerald = Color(0xFF34D399),
    isDark = true
)

val LightHubPalette = HubPalette(
    bg = Color(0xFFF4F3F8),
    bgElev = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    cardHover = Color(0xFFEFEDF6),
    border = Color(0xFFDFDCEB),
    text = Color(0xFF181624),
    textMuted = Color(0xFF625E78),
    accent = Color(0xFF7C3AED),
    accentStrong = Color(0xFF6D28D9),
    accentSoft = Color(0x1A7C3AED),
    teal = Color(0xFF0D9488),
    amber = Color(0xFFD97706),
    rose = Color(0xFFE11D48),
    emerald = Color(0xFF059669),
    isDark = false
)

val LocalHubPalette = staticCompositionLocalOf { DarkHubPalette }

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA78BFA),
    onPrimary = Color(0xFF0B0B0F),
    primaryContainer = Color(0xFF8B5CF6),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF0B0B0F),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF0B0B0F),
    background = Color(0xFF0B0B0F),
    onBackground = Color(0xFFF3F2F7),
    surface = Color(0xFF15151B),
    onSurface = Color(0xFFF3F2F7),
    surfaceVariant = Color(0xFF1C1C24),
    onSurfaceVariant = Color(0xFF9A98AB),
    outline = Color(0xFF2A2A36),
    error = Color(0xFFFB7185),
    onError = Color(0xFFFFFFFF)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF7C3AED),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF6D28D9),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF0D9488),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F3F8),
    onBackground = Color(0xFF181624),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181624),
    surfaceVariant = Color(0xFFEFEDF6),
    onSurfaceVariant = Color(0xFF625E78),
    outline = Color(0xFFDFDCEB),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

private val HubTypography = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, lineHeight = 25.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 23.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.5.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, lineHeight = 15.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 10.5.sp, lineHeight = 14.sp)
)

private val HubShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun MumbaMedHubTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkHubPalette else LightHubPalette
    val colorScheme = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(LocalHubPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HubTypography,
            shapes = HubShapes,
            content = content
        )
    }
}

object HubTheme {
    val palette: HubPalette
        @Composable get() = LocalHubPalette.current
}
