package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.R

class FlowstateFocusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FlowstateFocusWidget()
}

class FlowstateFocusWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = FlowstateWidgetStateStore.readSnapshot(context)
        provideContent {
            val size = LocalSize.current
            FocusWidgetContent(
                context = context,
                snapshot = snapshot,
                isCompact = size.width < 220.dp || size.height < 110.dp,
                isTall = size.height >= 165.dp
            )
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "Flowstate Focus — Tap app to sync")
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    companion object {
        private val RESPONSIVE_SIZES = setOf(
            DpSize(140.dp, 80.dp),
            DpSize(250.dp, 110.dp),
            DpSize(310.dp, 180.dp)
        )
    }
}

private val WidgetPureBlack = Color(0xFF04060B)
private val WidgetPureWhite = Color(0xFFF6F9FF)
private val WidgetSilver = Color(0xFF9EAAC0)
private val WidgetIceBlue = Color(0xFF7DD3FC)
private val WidgetAmber = Color(0xFFF5B971)
private val WidgetCoral = Color(0xFFF27D72)

@Composable
private fun FocusWidgetContent(
    context: Context,
    snapshot: FlowstateWidgetSnapshot,
    isCompact: Boolean,
    isTall: Boolean
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_dark))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Header Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(
                    FlowstateWidgetNavigation.openAppAction(
                        context,
                        if (snapshot.isRunning) FlowstateWidgetNavigation.TAB_TIMER else FlowstateWidgetNavigation.TAB_DASHBOARD
                    )
                )
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_shield),
                contentDescription = "Flowstate",
                modifier = GlanceModifier.size(18.dp)
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = "FLOWSTATE",
                style = TextStyle(
                    color = ColorProvider(WidgetPureWhite),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            val badgeText = when {
                snapshot.isRunning && snapshot.isPaused -> "PAUSED"
                snapshot.isRunning -> "ACTIVE"
                else -> "${snapshot.streakDays}d • ${snapshot.careerPoints}p"
            }
            val badgeColor = when {
                snapshot.isRunning && snapshot.isPaused -> WidgetAmber
                snapshot.isRunning -> WidgetIceBlue
                else -> WidgetIceBlue
            }
            Text(
                text = badgeText,
                style = TextStyle(
                    color = ColorProvider(badgeColor),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        if (isCompact) {
            val compactHeadline = if (snapshot.isRunning) {
                "${snapshot.liveRemainingMinutes()}m left"
            } else {
                "${snapshot.todayFocusedMinutes}/${snapshot.dailyFocusGoalMinutes}m today"
            }
            Text(
                text = compactHeadline,
                style = TextStyle(
                    color = ColorProvider(WidgetPureWhite),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            if (snapshot.isRunning) {
                WidgetPillButton(
                    label = if (snapshot.isPaused) "Resume" else "Pause",
                    backgroundRes = if (snapshot.isPaused) R.drawable.widget_pill_teal else R.drawable.widget_pill_amber,
                    textColor = if (snapshot.isPaused) WidgetPureBlack else WidgetAmber,
                    onClick = actionRunCallback<TogglePauseResumeAction>(),
                    modifier = GlanceModifier.fillMaxWidth().height(38.dp)
                )
            } else {
                WidgetPillButton(
                    label = "Focus 25m",
                    backgroundRes = R.drawable.widget_pill_teal,
                    textColor = WidgetPureBlack,
                    onClick = actionRunCallback<StartFocus25Action>(),
                    modifier = GlanceModifier.fillMaxWidth().height(38.dp)
                )
            }
            return@Column
        }

        // Metric Summary Card
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(R.drawable.widget_card_surface))
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .clickable(actionRunCallback<RefreshWidgetAction>())
        ) {
            if (snapshot.isRunning) {
                val minsLeft = snapshot.liveRemainingMinutes()
                val endClock = snapshot.formatEndTime(context)
                val primaryLine = if (snapshot.isPaused) {
                    "${snapshot.modeTitle} paused • ${minsLeft}m left"
                } else {
                    "${minsLeft}m remaining • ${snapshot.modeTitle}"
                }
                val secondaryLine = buildString {
                    if (!snapshot.isPaused && endClock.isNotBlank()) {
                        append("Ends $endClock")
                        append(" • ")
                    }
                    append("Score ${snapshot.focusScore}%")
                    append(" • ")
                    append("${snapshot.todayFocusedMinutes}m focused")
                }
                Text(
                    text = primaryLine,
                    style = TextStyle(
                        color = ColorProvider(WidgetPureWhite),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = secondaryLine,
                    style = TextStyle(
                        color = ColorProvider(WidgetSilver),
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            } else {
                val goalText = if (snapshot.isDailyGoalMet) {
                    "Daily Goal Met • ${snapshot.todayFocusedMinutes}m"
                } else {
                    "Today Focus ${snapshot.todayFocusedMinutes}/${snapshot.dailyFocusGoalMinutes}m"
                }
                val subText = "Score ${snapshot.focusScore}% • Screen ${formatWidgetMinutes(snapshot.todayScreenTimeMinutes)} • +${formatWidgetMinutes(snapshot.savedTimeMinutes)} saved"
                Text(
                    text = goalText,
                    style = TextStyle(
                        color = ColorProvider(WidgetPureWhite),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = subText,
                    style = TextStyle(
                        color = ColorProvider(WidgetSilver),
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
        }

        if (isTall) {
            Spacer(modifier = GlanceModifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier.fillMaxWidth()
            ) {
                Text(
                    text = "+${snapshot.pointsEarnedToday} PTS today",
                    style = TextStyle(
                        color = ColorProvider(WidgetIceBlue),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = if (snapshot.hasClaimedDailyCheckInToday) "Check-In Claimed ✓" else "Daily Check-In Ready",
                    style = TextStyle(
                        color = ColorProvider(WidgetSilver),
                        fontSize = 11.sp
                    )
                )
            }
            Spacer(modifier = GlanceModifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(
                        FlowstateWidgetNavigation.openAppAction(
                            context,
                            FlowstateWidgetNavigation.TAB_SHIELD
                        )
                    )
            ) {
                val shieldLabel = if (snapshot.activeBreakCount > 0) {
                    "Shield: ${snapshot.shieldedAppsCount} apps • ${snapshot.activeBreakCount} break active"
                } else {
                    "Shield: ${snapshot.shieldedAppsCount} apps • ${snapshot.temptationsResistedToday} resisted"
                }
                Text(
                    text = shieldLabel,
                    style = TextStyle(
                        color = ColorProvider(if (snapshot.activeBreakCount > 0) WidgetAmber else WidgetSilver),
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        // Action Row
        if (snapshot.isRunning) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier.fillMaxWidth()
            ) {
                WidgetPillButton(
                    label = if (snapshot.isPaused) "Resume" else "Pause",
                    backgroundRes = if (snapshot.isPaused) R.drawable.widget_pill_teal else R.drawable.widget_pill_amber,
                    textColor = if (snapshot.isPaused) WidgetPureBlack else WidgetAmber,
                    onClick = actionRunCallback<TogglePauseResumeAction>(),
                    modifier = GlanceModifier.defaultWeight().height(40.dp)
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                WidgetPillButton(
                    label = "Stop",
                    backgroundRes = R.drawable.widget_pill_coral,
                    textColor = WidgetCoral,
                    onClick = actionRunCallback<StopFocusAction>(),
                    modifier = GlanceModifier.defaultWeight().height(40.dp)
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                WidgetPillButton(
                    label = "Open",
                    backgroundRes = R.drawable.widget_pill_elevated,
                    textColor = WidgetPureWhite,
                    onClick = FlowstateWidgetNavigation.openAppAction(context, FlowstateWidgetNavigation.TAB_TIMER),
                    modifier = GlanceModifier.defaultWeight().height(40.dp)
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier.fillMaxWidth()
            ) {
                WidgetPillButton(
                    label = "Focus 25m",
                    backgroundRes = R.drawable.widget_pill_teal,
                    textColor = WidgetPureBlack,
                    onClick = actionRunCallback<StartFocus25Action>(),
                    modifier = GlanceModifier.defaultWeight().height(40.dp)
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                if (!snapshot.hasClaimedDailyCheckInToday) {
                    WidgetPillButton(
                        label = "+30 PTS",
                        backgroundRes = R.drawable.widget_pill_elevated,
                        textColor = WidgetIceBlue,
                        onClick = actionRunCallback<ClaimCheckInAction>(),
                        modifier = GlanceModifier.defaultWeight().height(40.dp)
                    )
                } else {
                    WidgetPillButton(
                        label = "Reset 15m",
                        backgroundRes = R.drawable.widget_pill_elevated,
                        textColor = WidgetPureWhite,
                        onClick = actionRunCallback<StartFocus15Action>(),
                        modifier = GlanceModifier.defaultWeight().height(40.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun WidgetPillButton(
    label: String,
    backgroundRes: Int,
    textColor: Color,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(ImageProvider(backgroundRes))
            .clickable(onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = ColorProvider(textColor),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}
