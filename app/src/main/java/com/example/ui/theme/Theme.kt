package com.example.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

private val RefinedOledColorScheme = darkColorScheme(
    primary = AccentTeal,
    onPrimary = MonoPureBlack,
    primaryContainer = AccentTealSoft,
    onPrimaryContainer = AccentTeal,
    secondary = MonoPureWhite,
    onSecondary = MonoPureBlack,
    secondaryContainer = MonoSurfaceHighlight,
    onSecondaryContainer = MonoOffWhite,
    tertiary = AccentAmber,
    onTertiary = MonoPureBlack,
    error = AccentCoral,
    onError = MonoPureBlack,
    background = MonoPureBlack,
    onBackground = MonoPureWhite,
    surface = MonoSurface,
    onSurface = MonoPureWhite,
    surfaceVariant = MonoSurfaceElevated,
    onSurfaceVariant = MonoSilver,
    outline = MonoBorderHairline,
    outlineVariant = MonoBorderStrong
)

@Composable
fun ApexFocusTheme(
    content: @Composable () -> Unit
) {
    BoxWithConstraints {
        val baseDensity = LocalDensity.current
        val width = maxWidth
        val adaptiveFontScale = when {
            width < 360.dp -> (baseDensity.fontScale * 0.88f).coerceIn(0.84f, 1.02f)
            width < 395.dp -> (baseDensity.fontScale * 0.93f).coerceIn(0.86f, 1.06f)
            width < 420.dp -> baseDensity.fontScale.coerceIn(0.90f, 1.12f)
            else -> baseDensity.fontScale.coerceIn(0.92f, 1.22f)
        }
        val adaptiveDensity = remember(baseDensity.density, adaptiveFontScale) {
            Density(density = baseDensity.density, fontScale = adaptiveFontScale)
        }
        CompositionLocalProvider(LocalDensity provides adaptiveDensity) {
            MaterialTheme(
                colorScheme = RefinedOledColorScheme,
                typography = Typography,
                content = content
            )
        }
    }
}
