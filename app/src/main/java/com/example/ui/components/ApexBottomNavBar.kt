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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
    DASHBOARD("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    FOCUS_TIMER("Blocks", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_focus_timer"),
    STATS("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_stats"),
    ROUTINES("Blocks", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_routines"),
    SHIELD("Blocks", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_app_shield")
}

enum class OpalPrimaryTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val defaultDestination: ApexNavDestination
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home", ApexNavDestination.DASHBOARD),
    BLOCKS("Blocks", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_blocks", ApexNavDestination.SHIELD),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile", ApexNavDestination.STATS);

    companion object {
        fun fromDestination(destination: ApexNavDestination): OpalPrimaryTab = when (destination) {
            ApexNavDestination.DASHBOARD -> HOME
            ApexNavDestination.SHIELD,
            ApexNavDestination.ROUTINES,
            ApexNavDestination.FOCUS_TIMER -> BLOCKS
            ApexNavDestination.STATS -> PROFILE
        }
    }
}

@Composable
fun ApexBottomNavBar(
    currentDestination: ApexNavDestination,
    onNavigate: (ApexNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    lastBlocksDestination: ApexNavDestination = ApexNavDestination.SHIELD
) {
    val haptics = LocalHapticFeedback.current
    val activePrimary = OpalPrimaryTab.fromDestination(currentDestination)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("apex_bottom_nav_bar")
    ) {
        Surface(
            color = OpalDockGlass,
            shape = RoundedCornerShape(32.dp),
            border = BorderStroke(0.85.dp, OpalSpecularBorderBrush),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Box(
                modifier = Modifier.background(
                    Brush.verticalGradient(
                        listOf(
                            MonoPureWhite.copy(alpha = 0.055f),
                            Color.Transparent
                        )
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OpalPrimaryTab.values().forEach { tab ->
                        val isSelected = tab == activePrimary
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        val dotWidthState = animateDpAsState(
                            targetValue = if (isSelected) 18.dp else 0.dp,
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "nav_dot_width_${tab.name}"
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
                            label = "nav_icon_scale_${tab.name}"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) MonoPureWhite else MonoMuted,
                            label = "nav_icon_tint_${tab.name}"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(color = AccentTeal),
                                    onClick = {
                                        if (!isSelected) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        val target = if (tab == OpalPrimaryTab.BLOCKS) {
                                            lastBlocksDestination
                                        } else {
                                            tab.defaultDestination
                                        }
                                        onNavigate(target)
                                    }
                                )
                                .padding(horizontal = 4.dp, vertical = 5.dp)
                                .testTag(tab.testTag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp, 28.dp)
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
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.title,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .graphicsLayer {
                                            val s = iconScaleState.value
                                            scaleX = s
                                            scaleY = s
                                        }
                                )
                            }

                            Spacer(modifier = Modifier.height(1.dp))

                            Text(
                                text = tab.title,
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
    modifier: Modifier = Modifier,
    lastBlocksDestination: ApexNavDestination = ApexNavDestination.SHIELD
) {
    val haptics = LocalHapticFeedback.current
    val activePrimary = OpalPrimaryTab.fromDestination(currentDestination)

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
                .padding(vertical = 20.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OpalPrimaryTab.values().forEach { tab ->
                val isSelected = tab == activePrimary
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
                        .clickable {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            val target = if (tab == OpalPrimaryTab.BLOCKS) {
                                lastBlocksDestination
                            } else {
                                tab.defaultDestination
                            }
                            onNavigate(target)
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.title,
                        tint = if (isSelected) MonoPureWhite else MonoSilver.copy(alpha = 0.68f),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tab.title,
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
