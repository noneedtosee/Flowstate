package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import com.example.MainActivity
import com.example.data.OpalRepository
import com.example.wearsync.WearableCommandHandler
import com.example.wearsync.WearableSyncContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object FlowstateWidgetNavigation {
    const val EXTRA_WIDGET_TAB = "extra_widget_tab"
    const val TAB_TIMER = "focus_timer"
    const val TAB_DASHBOARD = "dashboard"
    const val TAB_STATS = "stats"
    const val TAB_SHIELD = "shield"

    fun openAppAction(context: Context, targetTab: String = TAB_DASHBOARD): Action {
        val intent = Intent(context.applicationContext, MainActivity::class.java).apply {
            putExtra(EXTRA_WIDGET_TAB, targetTab)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return actionStartActivity(intent)
    }
}

class StartFocus25Action : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.Main.immediate) {
            WearableCommandHandler.executeCommandBlocking(
                context,
                "${WearableSyncContract.CMD_START_PREFIX}25"
            )
            persistRepoToWidgetCache(context)
        }
        FlowstateWidgetStateStore.updateWidgetsNow(context)
    }
}

class StartFocus15Action : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.Main.immediate) {
            WearableCommandHandler.executeCommandBlocking(
                context,
                "${WearableSyncContract.CMD_START_PREFIX}15"
            )
            persistRepoToWidgetCache(context)
        }
        FlowstateWidgetStateStore.updateWidgetsNow(context)
    }
}

class TogglePauseResumeAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.Main.immediate) {
            val repo = OpalRepository.getInstance(context.applicationContext)
            val session = repo.focusSession.value
            val cmd = if (session.isPaused) {
                WearableSyncContract.CMD_RESUME
            } else {
                WearableSyncContract.CMD_PAUSE
            }
            WearableCommandHandler.executeCommandBlocking(context, cmd)
            persistRepoToWidgetCache(context)
        }
        FlowstateWidgetStateStore.updateWidgetsNow(context)
    }
}

class StopFocusAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.Main.immediate) {
            WearableCommandHandler.executeCommandBlocking(context, WearableSyncContract.CMD_STOP)
            persistRepoToWidgetCache(context)
        }
        FlowstateWidgetStateStore.updateWidgetsNow(context)
    }
}

class ClaimCheckInAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.Main.immediate) {
            WearableCommandHandler.executeCommandBlocking(context, WearableSyncContract.CMD_CLAIM_CHECKIN)
            persistRepoToWidgetCache(context)
        }
        FlowstateWidgetStateStore.updateWidgetsNow(context)
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.Main.immediate) {
            val repo = OpalRepository.getInstance(context.applicationContext)
            repo.syncTimerTick()
            repo.refreshUsageStatsAsync(force = false)
            persistRepoToWidgetCache(context)
        }
        FlowstateWidgetStateStore.updateWidgetsNow(context)
    }
}

private fun persistRepoToWidgetCache(context: Context) {
    val repo = OpalRepository.getInstance(context.applicationContext)
    FlowstateWidgetStateStore.saveFromRepository(
        context = context,
        session = repo.focusSession.value,
        progress = repo.focusProgress.value,
        stats = repo.stats.value,
        focusHistory = repo.focusHistory.value,
        apps = repo.apps.value,
        snoozedApps = repo.snoozedApps.value
    )
}
