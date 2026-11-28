package com.example.wear.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme
import com.example.wear.R

val WatchOledBlack = Color(0xFF030406)
val WatchSurface = Color(0xFF0D1016)
val WatchSurfaceElevated = Color(0xFF151922)
val WatchBorder = Color(0xFF232936)
val WatchPureWhite = Color(0xFFF5F7FA)
val WatchSilver = Color(0xFFA7B1C3)
val WatchMuted = Color(0xFF7B8599)

val WatchIceBlue = Color(0xFF7DD3FC)
val WatchIceBlueSoft = Color(0xFF102536)
val WatchAmber = Color(0xFFF5B971)
val WatchCoral = Color(0xFFF27D72)

val WatchBrandDisplay = FontFamily(
    Font(R.font.syne, FontWeight.Medium),
    Font(R.font.syne, FontWeight.SemiBold),
    Font(R.font.syne, FontWeight.Bold),
    Font(R.font.syne, FontWeight.ExtraBold)
)

private val FlowstateWatchColors = Colors(
    primary = WatchIceBlue,
    primaryVariant = WatchIceBlueSoft,
    secondary = WatchPureWhite,
    secondaryVariant = WatchSilver,
    background = WatchOledBlack,
    surface = WatchSurface,
    error = WatchCoral,
    onPrimary = WatchOledBlack,
    onSecondary = WatchOledBlack,
    onBackground = WatchPureWhite,
    onSurface = WatchPureWhite,
    onSurfaceVariant = WatchSilver,
    onError = WatchOledBlack
)

@Composable
fun FlowstateWatchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colors = FlowstateWatchColors,
        content = content
    )
}
