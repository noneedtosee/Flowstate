package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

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
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = RefinedOledColorScheme,
        typography = Typography,
        content = content
    )
}
