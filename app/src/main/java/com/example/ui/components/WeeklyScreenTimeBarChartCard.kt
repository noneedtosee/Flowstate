package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.DistractingAppDailyUsage
import com.example.model.computeWeeklyScreenTimeChartData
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
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalPrismVerticalBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono
import java.util.Locale
import kotlin.math.ceil

@Composable
fun WeeklyScreenTimeBarChartCard(
    dailyScreenTime: List<DailyDeviceScreenTimeEntry>,
    distractingUsage: List<DistractingAppDailyUsage>,
    todayTotalScreenTimeMinutes: Int,
    onSelectDateKey: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var weekOffset by remember { mutableIntStateOf(0) }
    val chartData = remember(dailyScreenTime, distractingUsage, todayTotalScreenTimeMinutes, weekOffset) {
        computeWeeklyScreenTimeChartData(
            dailyScreenTimeEntries = dailyScreenTime,
            distractingUsage = distractingUsage,
            todayTotalScreenTimeMinutes = todayTotalScreenTimeMinutes,
            weekOffset = weekOffset
        )
    }

    var selectedIndex by remember(weekOffset, dailyScreenTime.size, todayTotalScreenTimeMinutes) {
        val defaultIdx = chartData.days.indexOfLast { it.totalSeconds > 0 }
            .takeIf { it >= 0 } ?: (chartData.days.lastIndex.coerceAtLeast(0))
        mutableIntStateOf(defaultIdx)
    }
    var isScrubbing by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val currentOnSelectDateKey by rememberUpdatedState(onSelectDateKey)

    val safeSelectedIndex = selectedIndex.coerceIn(0, (chartData.days.size - 1).coerceAtLeast(0))
    val selectedDay = chartData.days.getOrNull(safeSelectedIndex)

    val yAxisMaxMinutes = remember(chartData.maxDaySeconds) {
        val rawMaxMins = maxOf(chartData.maxDaySeconds / 60f, 60f)
        when {
            rawMaxMins <= 60f -> 60
            rawMaxMins <= 120f -> 120
            rawMaxMins <= 240f -> 240
            rawMaxMins <= 360f -> 360
            else -> (ceil(rawMaxMins / 60f).toInt() * 60).coerceAtLeast(120)
        }
    }
    val yAxisMidMinutes = yAxisMaxMinutes / 2

    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_screen_time_chart_card")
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
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = "Weekly Total Screen Time",
                            tint = AccentTeal,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Screen Time • Drag bars to inspect",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = if (weekOffset == 0) {
                                "This Week • ${chartData.weekRangeLabel}"
                            } else {
                                chartData.weekRangeLabel
                            },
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
                            .testTag("screen_time_prev_week")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous week screen time",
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
                            .testTag("screen_time_next_week")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next week screen time",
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
                ScreenTimeChartMetricPill(
                    label = "TODAY TOTAL",
                    value = formatSummaryMinutes(chartData.todaySeconds),
                    highlighted = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("weekly_screen_time_today_pill")
                )
                ScreenTimeChartMetricPill(
                    label = if (weekOffset == 0) "THIS WEEK" else "WEEK TOTAL",
                    value = formatSummaryMinutes(chartData.totalWeekSeconds),
                    highlighted = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("weekly_screen_time_week_pill")
                )
                ScreenTimeChartMetricPill(
                    label = "DAILY AVG",
                    value = formatSummaryMinutes(chartData.dailyAvgSeconds),
                    highlighted = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("weekly_screen_time_avg_pill")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedDay != null) {
                OpalGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    elevated = true,
                    highlighted = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("screen_time_selected_tooltip")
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
                                text = "Distracting apps: ${formatSummaryMinutes(selectedDay.distractingSeconds)}",
                                color = MonoSilver,
                                fontSize = 11.sp,
                                fontFamily = EditorialSans
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatSummaryMinutes(selectedDay.totalSeconds),
                                color = AccentTeal,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = if (selectedDay.isToday) "DAY TOTAL" else "RECORDED DAY",
                                color = MonoMuted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PrecisionMono
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val animatedRatios = chartData.days.mapIndexed { idx, day ->
                val rawRatio = (day.totalMinutes / yAxisMaxMinutes.toFloat()).coerceIn(0f, 1f)
                val animated by animateFloatAsState(
                    targetValue = rawRatio,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                    label = "screen_time_bar_$idx"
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
                        text = formatAxisMinutesShort(yAxisMaxMinutes),
                        color = MonoMuted,
                        fontSize = 9.sp,
                        fontFamily = PrecisionMono
                    )
                    Text(
                        text = formatAxisMinutesShort(yAxisMidMinutes),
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
                        .testTag("weekly_screen_time_bars_area")
                ) {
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

                            if (isSelected && day.totalSeconds > 0) {
                                drawRoundRect(
                                    color = AccentTeal.copy(alpha = if (isScrubbing) 0.34f else 0.22f),
                                    topLeft = Offset(barLeft - 3.dp.toPx(), barTop - 3.dp.toPx()),
                                    size = Size(barWidth + 6.dp.toPx(), barHeight + 3.dp.toPx()),
                                    cornerRadius = cornerRadius
                                )
                            }

                            if (day.totalSeconds > 0 && (isSelected || day.isToday)) {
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
                                    .testTag("screen_time_bar_${day.dateKey}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                if (day.roundedMinutes > 0) {
                                    Text(
                                        text = formatBarTopMinutes(day.roundedMinutes),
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

private fun formatAxisMinutesShort(minutes: Int): String {
    return if (minutes >= 60 && minutes % 60 == 0) {
        "${minutes / 60}h"
    } else if (minutes >= 60) {
        String.format(Locale.getDefault(), "%dh%02d", minutes / 60, minutes % 60)
    } else {
        "${minutes}m"
    }
}

private fun formatBarTopMinutes(minutes: Int): String {
    return if (minutes >= 60) {
        val h = minutes / 60
        val m = minutes % 60
        if (m == 0) "${h}h" else "${h}h${m}"
    } else {
        "${minutes}m"
    }
}

@Composable
private fun ScreenTimeChartMetricPill(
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
