package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.R

class FlowstateQuickBarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FlowstateQuickBarWidget()
}

class FlowstateQuickBarWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = FlowstateWidgetStateStore.readSnapshot(context)
        provideContent {
            QuickBarContent(context = context, snapshot = snapshot)
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "Flowstate Quick Strip")
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }
}

private val StripPureBlack = Color(0xFF04060B)
private val StripPureWhite = Color(0xFFF6F9FF)
private val StripSilver = Color(0xFF9EAAC0)
private val StripIceBlue = Color(0xFF7DD3FC)
private val StripAmber = Color(0xFFF5B971)
private val StripCoral = Color(0xFFF27D72)

@Composable
private fun QuickBarContent(
    context: Context,
    snapshot: FlowstateWidgetSnapshot
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_dark))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier
                .defaultWeight()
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
                modifier = GlanceModifier.size(20.dp)
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Column {
                Text(
                    text = if (snapshot.isRunning) {
                        if (snapshot.isPaused) "Paused • ${snapshot.liveRemainingMinutes()}m"
                        else "Focus • ${snapshot.liveRemainingMinutes()}m left"
                    } else {
                        "Flowstate"
                    },
                    style = TextStyle(
                        color = ColorProvider(StripPureWhite),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = if (snapshot.isRunning) {
                        val endClock = snapshot.formatEndTime(context)
                        if (endClock.isNotBlank() && !snapshot.isPaused) "Ends $endClock" else snapshot.modeTitle
                    } else if (snapshot.activeBreakCount > 0) {
                        "${snapshot.activeBreakCount} break • ${snapshot.shieldedAppsCount} shielded"
                    } else {
                        "${snapshot.shieldedAppsCount} shielded • ${snapshot.temptationsResistedToday} resisted"
                    },
                    style = TextStyle(
                        color = ColorProvider(if (snapshot.isRunning) StripIceBlue else if (snapshot.activeBreakCount > 0) StripAmber else StripSilver),
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.width(8.dp))

        if (snapshot.isRunning) {
            WidgetPillButton(
                label = if (snapshot.isPaused) "Resume" else "Pause",
                backgroundRes = if (snapshot.isPaused) R.drawable.widget_pill_teal else R.drawable.widget_pill_amber,
                textColor = if (snapshot.isPaused) StripPureBlack else StripAmber,
                onClick = actionRunCallback<TogglePauseResumeAction>(),
                modifier = GlanceModifier.height(36.dp)
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetPillButton(
                label = "Stop",
                backgroundRes = R.drawable.widget_pill_coral,
                textColor = StripCoral,
                onClick = actionRunCallback<StopFocusAction>(),
                modifier = GlanceModifier.height(36.dp)
            )
        } else {
            WidgetPillButton(
                label = "15m",
                backgroundRes = R.drawable.widget_pill_elevated,
                textColor = StripPureWhite,
                onClick = actionRunCallback<StartFocus15Action>(),
                modifier = GlanceModifier.height(36.dp)
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetPillButton(
                label = "25m",
                backgroundRes = R.drawable.widget_pill_teal,
                textColor = StripPureBlack,
                onClick = actionRunCallback<StartFocus25Action>(),
                modifier = GlanceModifier.height(36.dp)
            )
        }
    }
}
