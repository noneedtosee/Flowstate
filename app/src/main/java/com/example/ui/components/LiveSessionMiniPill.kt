package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FocusSession
import com.example.model.FocusTier
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalDockGlass
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.PrecisionMono

@Composable
fun LiveSessionMiniPill(
    visible: Boolean,
    focusSession: FocusSession,
    isPowerSaveMode: Boolean,
    onOpenFocusTab: () -> Unit,
    onTogglePause: () -> Unit,
    gemTier: FocusTier = FocusTier.INITIATE,
    gemGrowthLevel: Int = 5,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow
            ),
            initialOffsetY = { it / 2 }
        ) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 2.dp)
        ) {
            Surface(
                color = OpalDockGlass,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(
                    width = 0.75.dp,
                    brush = if (focusSession.isPaused) {
                        Brush.linearGradient(
                            listOf(AccentAmber.copy(alpha = 0.60f), AccentAmber.copy(alpha = 0.22f))
                        )
                    } else {
                        OpalActiveBorderBrush
                    }
                ),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .opalSpringClickable(shape = RoundedCornerShape(26.dp)) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenFocusTab()
                    }
                    .testTag("live_session_mini_pill")
            ) {
                Column(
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
                            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            OpalFocusGemVisual(
                                isSessionActive = !focusSession.isPaused,
                                isPowerSaveMode = isPowerSaveMode,
                                size = 32.dp,
                                tier = gemTier,
                                growthLevel = gemGrowthLevel
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = focusSession.mode.title,
                                    color = MonoPureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = EditorialSans,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (focusSession.isPaused) {
                                        "Session paused • Tap to resume"
                                    } else {
                                        "Shield active • Tap to open timer"
                                    },
                                    color = if (focusSession.isPaused) AccentAmber else MonoSilver,
                                    fontSize = 11.sp,
                                    fontFamily = EditorialSans,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = if (focusSession.isPaused) AccentAmberSoft else AccentTealSoft,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = focusSession.formattedRemaining,
                                    color = if (focusSession.isPaused) AccentAmber else AccentTeal,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PrecisionMono,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                        .testTag("mini_session_countdown")
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MonoPureWhite)
                                    .opalSpringClickable(shape = CircleShape) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onTogglePause()
                                    }
                                    .testTag("mini_session_toggle_pause")
                            ) {
                                Icon(
                                    imageVector = if (focusSession.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = if (focusSession.isPaused) "Resume focus session" else "Pause focus session",
                                    tint = MonoPureBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Slim session progress hairline at base of mini-pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(MonoSurfaceHighlight.copy(alpha = 0.7f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(focusSession.progress.coerceIn(0.02f, 1f))
                                .height(2.5.dp)
                                .background(
                                    brush = if (focusSession.isPaused) {
                                        Brush.horizontalGradient(listOf(AccentAmber, AccentAmber))
                                    } else {
                                        OpalPrismLinearBrush
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}
