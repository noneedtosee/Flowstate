package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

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
    MaterialTheme(
        colorScheme = RefinedOledColorScheme,
        typography = Typography,
        content = content
    )
}
