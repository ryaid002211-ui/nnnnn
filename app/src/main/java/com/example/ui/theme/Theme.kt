package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private fun buildLightColorScheme(primaryColor: Color) = lightColorScheme(
    primary = primaryColor,
    onPrimary = Color.White,
    primaryContainer = SoftBlueTint,
    onPrimaryContainer = SoftBlueText,
    secondary = NavBlueDark,
    onSecondary = Color.White,
    secondaryContainer = SoftBlueTint,
    onSecondaryContainer = InkText,
    tertiary = GoldAccent,
    onTertiary = InkText,
    background = PageBg,
    onBackground = InkText,
    surface = CardWhite,
    onSurface = InkText,
    surfaceVariant = Color(0xFFF4F7FB),
    onSurfaceVariant = MutedText,
    outline = BorderLine,
    error = LossRed,
    onError = Color.White
)

private fun buildDarkColorScheme(primaryColor: Color) = darkColorScheme(
    primary = primaryColor,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1D3B68),
    onPrimaryContainer = DarkText,
    secondary = GoldAccent,
    onSecondary = InkText,
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkCard,
    onSurface = DarkText,
    surfaceVariant = DarkInput,
    onSurfaceVariant = Color(0xFF9FB0C7),
    outline = DarkBorder,
    error = Color(0xFFFF6B73),
    onError = Color.White
)

@Composable
fun YafaceRetailProTheme(
    darkTheme: Boolean = false,
    accentColorHex: String = "#07549B",
    content: @Composable () -> Unit
) {
    val parsedPrimary = try {
        Color(android.graphics.Color.parseColor(accentColorHex))
    } catch (_: Exception) {
        NavBlue
    }
    val colorScheme = if (darkTheme) buildDarkColorScheme(parsedPrimary) else buildLightColorScheme(parsedPrimary)
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
