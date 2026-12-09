package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FocusTimerHistoryEntry
import com.example.model.computeWeeklyFocusChartData
import com.example.model.formatSummaryMinutes
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoDim
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalPrismVerticalBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono
import kotlin.math.ceil

@Composable
fun WeeklyFocusBarChartCard(
    focusHistory: List<FocusTimerHistoryEntry>,
    dailyGoalMinutes: Int,
    onSelectDateKey: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var weekOffset by remember { mutableIntStateOf(0) }
    val chartData = remember(focusHistory, weekOffset) {
        computeWeeklyFocusChartData(entries = focusHistory, weekOffset = weekOffset)
    }

    var selectedIndex by remember(weekOffset, focusHistory.size) {
        val defaultIdx = chartData.days.indexOfLast { it.totalSeconds > 0 }
            .takeIf { it >= 0 } ?: (chartData.days.lastIndex.coerceAtLeast(0))
        mutableIntStateOf(defaultIdx)
    }
    var isScrubbing by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val currentOnSelectDateKey by rememberUpdatedState(onSelectDateKey)

    val safeSelectedIndex = selectedIndex.coerceIn(0, (chartData.days.size - 1).coerceAtLeast(0))
    val selectedDay = chartData.days.getOrNull(safeSelectedIndex)

    val yAxisMaxMinutes = remember(chartData.maxDaySeconds, dailyGoalMinutes) {
        val rawMaxMins = maxOf(
            chartData.maxDaySeconds / 60f,
            dailyGoalMinutes.toFloat(),
            15f
        )
        when {
            rawMaxMins <= 30f -> 30
            rawMaxMins <= 60f -> 60
            rawMaxMins <= 90f -> 90
            rawMaxMins <= 120f -> 120
            else -> (ceil(rawMaxMins / 30f).toInt() * 30).coerceAtLeast(60)
        }
    }
    val yAxisMidMinutes = yAxisMaxMinutes / 2

    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_focus_bar_chart_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(AccentTealSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "Weekly Focus Chart",
                            tint = AccentTeal,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Weekly Focus • Drag bars to scrub",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = chartData.weekRangeLabel,
                            color = MonoPureWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { weekOffset -= 1 },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .testTag("weekly_chart_prev_week")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous week",
                            tint = MonoPureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = { if (weekOffset < 0) weekOffset += 1 },
                        enabled = weekOffset < 0,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .testTag("weekly_chart_next_week")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next week",
                            tint = if (weekOffset < 0) MonoPureWhite else MonoDim,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeeklyChartMetricPill(
                    label = "WEEK TOTAL",
                    value = formatSummaryMinutes(chartData.totalWeekSeconds),
                    highlighted = true,
                    modifier = Modifier.weight(1f)
                )
                WeeklyChartMetricPill(
                    label = "DAILY AVG",
                    value = formatSummaryMinutes(chartData.dailyAvgSeconds),
                    highlighted = false,
                    modifier = Modifier.weight(1f)
                )
                WeeklyChartMetricPill(
                    label = "DAILY GOAL",
                    value = "${dailyGoalMinutes}m",
                    highlighted = false,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedDay != null) {
                val goalMet = selectedDay.totalSeconds >= dailyGoalMinutes * 60
                OpalGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    elevated = true,
                    highlighted = goalMet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weekly_chart_selected_tooltip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedDay.fullDateLabel,
                                color = MonoPureWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                            Text(
                                text = "${selectedDay.sessionCount} ${if (selectedDay.sessionCount == 1) "session" else "sessions"} logged",
                                color = MonoSilver,
                                fontSize = 11.sp,
                                fontFamily = EditorialSans
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatSummaryMinutes(selectedDay.totalSeconds),
                                color = if (goalMet) OpalMint else MonoPureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Surface(
                                color = if (goalMet) AccentTealSoft else MonoSurfaceHighlight,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (goalMet) "GOAL MET" else "BELOW GOAL",
                                    color = if (goalMet) AccentTeal else MonoSilver,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val animatedRatios = chartData.days.mapIndexed { idx, day ->
                val rawRatio = (day.totalMinutes / yAxisMaxMinutes.toFloat()).coerceIn(0f, 1f)
                val animated by animateFloatAsState(
                    targetValue = rawRatio,
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                    label = "weekly_bar_$idx"
                )
                animated
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier
                        .width(36.dp)
                        .fillMaxHeight()
                        .padding(bottom = 26.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "${yAxisMaxMinutes}m",
                        color = MonoMuted,
                        fontSize = 9.sp,
                        fontFamily = PrecisionMono
                    )
                    Text(
                        text = "${yAxisMidMinutes}m",
                        color = MonoMuted,
                        fontSize = 9.sp,
                        fontFamily = PrecisionMono
                    )
                    Text(
                        text = "0m",
                        color = MonoMuted,
                        fontSize = 9.sp,
                        fontFamily = PrecisionMono
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(chartData.days) {
                            val count = chartData.days.size.coerceAtLeast(1)
                            fun selectAtX(x: Float) {
                                val width = this.size.width.toFloat().coerceAtLeast(1f)
                                val idx = ((x / width) * count).toInt().coerceIn(0, count - 1)
                                if (idx != selectedIndex) {
                                    selectedIndex = idx
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    chartData.days.getOrNull(idx)?.let { day ->
                                        currentOnSelectDateKey?.invoke(day.dateKey)
                                    }
                                }
                            }
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isScrubbing = true
                                    selectAtX(offset.x)
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    selectAtX(change.position.x)
                                },
                                onDragEnd = { isScrubbing = false },
                                onDragCancel = { isScrubbing = false }
                            )
                        }
                        .testTag("weekly_focus_bars_area")
                ) {
                    val goalFraction = (dailyGoalMinutes.toFloat() / yAxisMaxMinutes.toFloat()).coerceIn(0f, 1f)
                    val goalSeconds = dailyGoalMinutes * 60

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 26.dp)
                    ) {
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        val gridColor = MonoBorderHairline

                        listOf(0f, 0.5f, 1f).forEach { fraction ->
                            val y = size.height * (1f - fraction)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = if (fraction == 0f) null else dashEffect
                            )
                        }

                        if (goalFraction in 0.05f..0.98f) {
                            val goalY = size.height * (1f - goalFraction)
                            drawLine(
                                color = AccentTeal.copy(alpha = 0.55f),
                                start = Offset(0f, goalY),
                                end = Offset(size.width, goalY),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                            )
                        }

                        val count = chartData.days.size.coerceAtLeast(1)
                        val slotWidth = size.width / count
                        val barWidth = (slotWidth * 0.54f).coerceAtLeast(10.dp.toPx())
                        val cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                        val selectedCenterX = safeSelectedIndex * slotWidth + slotWidth / 2f
                        drawLine(
                            color = AccentTeal.copy(alpha = if (isScrubbing) 0.72f else 0.22f),
                            start = Offset(selectedCenterX, 0f),
                            end = Offset(selectedCenterX, size.height),
                            strokeWidth = (if (isScrubbing) 1.5 else 0.9).dp.toPx(),
                            pathEffect = if (isScrubbing) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )

                        chartData.days.forEachIndexed { idx, day ->
                            val ratio = animatedRatios.getOrElse(idx) { 0f }
                            val barLeft = idx * slotWidth + (slotWidth - barWidth) / 2f
                            val minStubHeight = 3.dp.toPx()
                            val barHeight = if (day.totalSeconds > 0) {
                                (size.height * ratio).coerceAtLeast(6.dp.toPx())
                            } else {
                                minStubHeight
                            }
                            val barTop = size.height - barHeight
                            val isSelected = idx == safeSelectedIndex
                            val isGoalMet = day.totalSeconds >= goalSeconds

                            if (isSelected && day.totalSeconds > 0) {
                                drawRoundRect(
                                    color = AccentTeal.copy(alpha = if (isScrubbing) 0.34f else 0.22f),
                                    topLeft = Offset(barLeft - 3.dp.toPx(), barTop - 3.dp.toPx()),
                                    size = Size(barWidth + 6.dp.toPx(), barHeight + 3.dp.toPx()),
                                    cornerRadius = cornerRadius
                                )
                            }

                            if (day.totalSeconds > 0 && (isSelected || isGoalMet)) {
                                drawRoundRect(
                                    brush = OpalPrismVerticalBrush,
                                    topLeft = Offset(barLeft, barTop),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = cornerRadius
                                )
                            } else {
                                val barColor = if (day.totalSeconds <= 0) {
                                    if (isSelected) MonoDim else MonoSurfaceHighlight
                                } else {
                                    MonoSilver.copy(alpha = 0.72f)
                                }
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(barLeft, barTop),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = cornerRadius
                                )
                            }

                            if (isSelected) {
                                drawRoundRect(
                                    color = MonoPureWhite,
                                    topLeft = Offset(barLeft - 1.5.dp.toPx(), barTop - 1.5.dp.toPx()),
                                    size = Size(barWidth + 3.dp.toPx(), barHeight + 3.dp.toPx()),
                                    cornerRadius = cornerRadius,
                                    style = Stroke(width = 1.2.dp.toPx())
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        chartData.days.forEachIndexed { idx, day ->
                            val isSelected = idx == safeSelectedIndex
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .opalSpringClickable(shape = RoundedCornerShape(8.dp)) {
                                        if (selectedIndex != idx) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        selectedIndex = idx
                                        onSelectDateKey?.invoke(day.dateKey)
                                    }
                                    .testTag("weekly_chart_bar_${day.dateKey}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                if (day.roundedMinutes > 0) {
                                    Text(
                                        text = "${day.roundedMinutes}m",
                                        color = if (isSelected) AccentTeal else MonoSilver,
                                        fontSize = 8.sp,
                                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                                        fontFamily = PrecisionMono,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(22.dp)
                                        .padding(horizontal = 2.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            color = if (isSelected) MonoPureWhite else Color.Transparent
                                        )
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = day.dayShortLabel,
                                        color = when {
                                            isSelected -> MonoPureBlack
                                            day.isToday -> AccentTeal
                                            else -> MonoMuted
                                        },
                                        fontSize = 9.sp,
                                        fontWeight = if (isSelected || day.isToday) FontWeight.Black else FontWeight.Bold,
                                        fontFamily = PrecisionMono,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyChartMetricPill(
    label: String,
    value: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) AccentTealSoft else MonoSurfaceElevated)
            .border(
                0.7.dp,
                if (highlighted) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (highlighted) AccentTeal else MonoMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PrecisionMono,
            letterSpacing = 0.6.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = MonoPureWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PrecisionMono
        )
    }
}
