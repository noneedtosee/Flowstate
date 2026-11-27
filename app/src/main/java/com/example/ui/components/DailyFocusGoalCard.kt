package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FocusProgressState
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.PrecisionMono

@Composable
fun DailyFocusGoalCard(
    focusProgress: FocusProgressState,
    modifier: Modifier = Modifier
) {
    val progress = focusProgress.dailyGoalProgress
    val isGoalReached = focusProgress.isDailyGoalReached

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "daily_goal_progress"
    )

    Surface(
        color = MonoSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (isGoalReached) AccentTeal.copy(alpha = 0.55f) else MonoBorderHairline
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_focus_goal_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isGoalReached) AccentTeal else MonoSilver)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Daily Focus Goal",
                        color = MonoPureWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                }

                Surface(
                    color = if (isGoalReached) AccentTeal else MonoSurfaceElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        0.8.dp,
                        if (isGoalReached) AccentTeal else MonoBorderHairline
                    )
                ) {
                    Text(
                        text = if (isGoalReached) "TARGET ACHIEVED" else "${(progress * 100).toInt()}% COMPLETE",
                        color = if (isGoalReached) MonoPureBlack else MonoOffWhite,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${focusProgress.pointsEarnedToday}",
                        color = MonoPureWhite,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                    Text(
                        text = " / ${focusProgress.dailyGoalPoints} PTS",
                        color = MonoSilver,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PrecisionMono,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                Text(
                    text = if (isGoalReached) "Daily target reached"
                    else "${(focusProgress.dailyGoalPoints - focusProgress.pointsEarnedToday).coerceAtLeast(0)} pts remaining",
                    color = if (isGoalReached) AccentTeal else MonoMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = EditorialSans
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MonoSurfaceHighlight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(AccentTeal.copy(alpha = 0.65f), AccentTeal)
                            )
                        )
                )
            }

            AnimatedVisibility(
                visible = isGoalReached,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Surface(
                        color = AccentTealSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, AccentTeal.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Goal Achieved",
                                tint = AccentTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Daily Clarity Complete",
                                    color = MonoPureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = EditorialSans
                                )
                                Text(
                                    text = "Daily focus target met. Keep building your consistency streak.",
                                    color = MonoSilver,
                                    fontSize = 11.sp,
                                    fontFamily = EditorialSans
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
