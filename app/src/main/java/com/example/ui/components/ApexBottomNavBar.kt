package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.OpalDockGlass
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet

enum class ApexNavDestination(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_home"),
    FOCUS_TIMER("Focus", Icons.Filled.Timer, Icons.Outlined.Timer, "nav_focus_timer"),
    STATS("Stats", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    ROUTINES("Routines", Icons.Filled.DateRange, Icons.Outlined.DateRange, "nav_routines"),
    SHIELD("Shield", Icons.Filled.Security, Icons.Outlined.Security, "nav_app_shield")
}

@Composable
fun ApexBottomNavBar(
    currentDestination: ApexNavDestination,
    onNavigate: (ApexNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("apex_bottom_nav_bar")
    ) {
        Surface(
            color = OpalDockGlass,
            shape = RoundedCornerShape(30.dp),
            border = BorderStroke(0.8.dp, OpalSpecularBorderBrush),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
        ) {
            Box(
                modifier = Modifier.background(
                    Brush.verticalGradient(
                        listOf(
                            MonoPureWhite.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ApexNavDestination.values().forEach { destination ->
                        val isSelected = destination == currentDestination
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        val dotWidthState = animateDpAsState(
                            targetValue = if (isSelected) 16.dp else 0.dp,
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "nav_dot_width_${destination.name}"
                        )
                        val iconScaleState = animateFloatAsState(
                            targetValue = when {
                                isPressed -> 0.88f
                                isSelected -> 1.12f
                                else -> 1.0f
                            },
                            animationSpec = spring(
                                dampingRatio = 0.62f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "nav_icon_scale_${destination.name}"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) MonoPureWhite else MonoMuted,
                            label = "nav_icon_tint_${destination.name}"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(color = AccentTeal),
                                    onClick = { onNavigate(destination) }
                                )
                                .padding(horizontal = 2.dp, vertical = 4.dp)
                                .testTag(destination.testTag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp, 28.dp)
                                    .drawBehind {
                                        if (isSelected) {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        AccentTeal.copy(alpha = 0.28f),
                                                        OpalViolet.copy(alpha = 0.14f),
                                                        Color.Transparent
                                                    ),
                                                    center = center,
                                                    radius = size.maxDimension * 0.68f
                                                ),
                                                radius = size.maxDimension * 0.68f,
                                                center = center
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = destination.title,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            val s = iconScaleState.value
                                            scaleX = s
                                            scaleY = s
                                        }
                                )
                            }

                            Spacer(modifier = Modifier.height(1.dp))

                            Text(
                                text = destination.title,
                                color = if (isSelected) MonoPureWhite else MonoMuted,
                                fontSize = 10.sp,
                                maxLines = 1,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontFamily = EditorialSans
                            )

                            Spacer(modifier = Modifier.height(3.dp))

                            Box(
                                modifier = Modifier
                                    .width(dotWidthState.value)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) AccentTeal else Color.Transparent
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ApexSideNavRail(
    currentDestination: ApexNavDestination,
    onNavigate: (ApexNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OpalDockGlass,
        border = BorderStroke(0.8.dp, OpalSpecularBorderBrush),
        modifier = modifier
            .fillMaxHeight()
            .width(88.dp)
            .testTag("apex_side_nav_rail")
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ApexNavDestination.values().forEach { destination ->
                val isSelected = destination == currentDestination
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .drawBehind {
                            if (isSelected) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            AccentTeal.copy(alpha = 0.22f),
                                            OpalViolet.copy(alpha = 0.12f),
                                            Color.Transparent
                                        ),
                                        center = center,
                                        radius = size.maxDimension * 0.65f
                                    ),
                                    radius = size.maxDimension * 0.65f,
                                    center = center
                                )
                            }
                        }
                        .clickable { onNavigate(destination) }
                        .padding(vertical = 10.dp, horizontal = 4.dp)
                        .testTag(destination.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = destination.title,
                        tint = if (isSelected) MonoPureWhite else MonoSilver.copy(alpha = 0.68f),
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = destination.title,
                        color = if (isSelected) MonoPureWhite else MonoMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        fontFamily = EditorialSans
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(if (isSelected) 16.dp else 0.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) AccentTeal else Color.Transparent)
                    )
                }
            }
        }
    }
}
