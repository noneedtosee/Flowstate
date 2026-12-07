package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FocusStreakSummary
import com.example.model.formatSummaryMinutes
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.PrecisionMono

private val DAILY_FOCUS_GOAL_PRESETS = listOf(15, 30, 45, 60, 90)

@Composable
fun FocusStreakCard(
    streakSummary: FocusStreakSummary,
    onSetDailyFocusGoalMinutes: (Int) -> Unit,
    onOpenFocusTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = streakSummary.todayProgress,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "focus_streak_goal_progress"
    )

    val streakCount = streakSummary.currentStreakDays
    val animatedStreak = rememberAnimatedIntCount(streakCount, "focus_streak_count_anim")
    val statusBadgeText = when {
        streakSummary.isGoalMetToday -> "GOAL MET TODAY"
        streakSummary.isStreakAtRiskToday -> "EXTEND TODAY"
        else -> "START STREAK"
    }

    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        elevated = true,
        highlighted = streakSummary.isGoalMetToday || streakCount > 0,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_focus_streak_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (streakCount > 0) AccentTealSoft else MonoSurfaceHighlight)
                            .border(
                                0.8.dp,
                                if (streakCount > 0) AccentTeal.copy(alpha = 0.6f) else MonoBorderStrong,
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "Focus Streak",
                            tint = if (streakCount > 0) OpalMint else MonoMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Focus Streak",
                            color = MonoPureWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "Consecutive daily goal days",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            color = if (streakSummary.isGoalMetToday) AccentTealSoft else MonoSurface
                        )
                        .border(
                            0.8.dp,
                            if (streakSummary.isGoalMetToday) OpalMint.copy(alpha = 0.55f) else MonoBorderHairline,
                            RoundedCornerShape(10.dp)
                        )
                ) {
                    Text(
                        text = statusBadgeText,
                        color = if (streakSummary.isGoalMetToday) OpalMint else MonoOffWhite,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.testTag("focus_streak_count")
                ) {
                    Text(
                        text = "$animatedStreak",
                        color = MonoPureWhite,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        lineHeight = 36.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (streakCount == 1) "DAY" else "DAYS",
                        color = AccentTeal,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "TODAY",
                            color = MonoMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                        Text(
                            text = "${formatSummaryMinutes(streakSummary.todayFocusedSeconds)} / ${streakSummary.dailyGoalMinutes}m",
                            color = MonoPureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.testTag("focus_streak_best")
                    ) {
                        Text(
                            text = "BEST",
                            color = MonoMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                        Text(
                            text = "${streakSummary.bestStreakDays}D",
                            color = MonoOffWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MonoSurfaceHighlight)
                    .testTag("focus_streak_goal_progress")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(OpalPrismLinearBrush)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (streakSummary.isGoalMetToday) {
                        "Daily ${streakSummary.dailyGoalMinutes}m focus goal achieved."
                    } else {
                        "${formatSummaryMinutes(streakSummary.remainingSecondsToday)} left to hit today's ${streakSummary.dailyGoalMinutes}m goal"
                    },
                    color = if (streakSummary.isGoalMetToday) OpalMint else MonoSilver,
                    fontSize = 11.sp,
                    fontFamily = EditorialSans,
                    modifier = Modifier.weight(1f)
                )

                if (!streakSummary.isGoalMetToday) {
                    Text(
                        text = "Focus now ›",
                        color = AccentTeal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans,
                        modifier = Modifier
                            .opalSpringClickable(shape = RoundedCornerShape(8.dp)) {
                                onOpenFocusTimer()
                            }
                            .padding(vertical = 4.dp, horizontal = 6.dp)
                            .testTag("focus_streak_open_timer_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("focus_streak_week_strip"),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                streakSummary.last7Days.forEach { day ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    color = when {
                                        day.isGoalMet -> AccentTealSoft
                                        day.isToday -> MonoSurface
                                        else -> MonoSurfaceHighlight
                                    }
                                )
                                .border(
                                    width = if (day.isGoalMet || day.isToday) 1.1.dp else 0.8.dp,
                                    color = when {
                                        day.isGoalMet -> OpalMint.copy(alpha = 0.72f)
                                        day.isToday -> AccentTeal
                                        else -> MonoBorderHairline
                                    },
                                    shape = CircleShape
                                )
                        ) {
                            if (day.isGoalMet) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Goal met",
                                    tint = OpalMint,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else if (day.focusedSeconds > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(AccentTeal)
                                )
                            }
                        }
                        Text(
                            text = day.dayInitial,
                            color = if (day.isToday || day.isGoalMet) MonoPureWhite else MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = if (day.isToday) FontWeight.Black else FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OpalGlassSurface(
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Duration Goal",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    onSetDailyFocusGoalMinutes((streakSummary.dailyGoalMinutes - 5).coerceAtLeast(5))
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .testTag("focus_streak_goal_minus")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Decrease daily focus goal by 5 minutes",
                                    tint = MonoOffWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Text(
                                text = "${streakSummary.dailyGoalMinutes} MIN",
                                color = MonoPureWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            IconButton(
                                onClick = {
                                    onSetDailyFocusGoalMinutes((streakSummary.dailyGoalMinutes + 5).coerceAtMost(360))
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .testTag("focus_streak_goal_plus")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Increase daily focus goal by 5 minutes",
                                    tint = MonoOffWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DAILY_FOCUS_GOAL_PRESETS.forEach { preset ->
                            val isSelected = streakSummary.dailyGoalMinutes == preset
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                        onSetDailyFocusGoalMinutes(preset)
                                    }
                                    .background(
                                        color = if (isSelected) MonoPureWhite else MonoSurfaceElevated,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .border(
                                        0.8.dp,
                                        if (isSelected) Color.Transparent else MonoBorderHairline,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(vertical = 8.dp)
                                    .testTag("focus_streak_goal_preset_$preset")
                            ) {
                                Text(
                                    text = "${preset}m",
                                    color = if (isSelected) MonoPureBlack else MonoSilver,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PrecisionMono
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
