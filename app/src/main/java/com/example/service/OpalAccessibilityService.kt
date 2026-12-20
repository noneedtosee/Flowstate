package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.data.OpalRepository
import com.example.engine.AppBlockerEngine
import com.example.ui.blocker.AppBlockerActivity
import com.example.ui.lockdown.LockdownActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class OpalAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var reblockCollectorJob: Job? = null

    private var lastHandledPkg: String? = null
    private var lastHandledAtMs: Long = 0L
    private var lastLockdownRedirectMs: Long = 0L
    private var lastContentRecheckMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        ensureReblockCollector()
    }

    private fun ensureReblockCollector() {
        if (reblockCollectorJob?.isActive == true) return
        val repository = OpalRepository.getInstance(applicationContext)
        reblockCollectorJob = serviceScope.launch {
            repository.launchExternalBlockerEvent.collect { app ->
                launchBlockerActivity(app.packageName)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            eventType != AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED
        ) {
            return
        }

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return // Ignore self

        ensureReblockCollector()
        val repository = OpalRepository.getInstance(applicationContext)
        val session = repository.focusSession.value

        // Unlock Lockdown immediately if WhatsApp posts a message notification
        if (eventType == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) {
            if (OpalRepository.isWhatsAppNotificationPackage(pkg) &&
                session.isRunning &&
                session.isLockdownMode &&
                session.releaseLockdownOnWhatsApp
            ) {
                repository.releaseLockdownForWhatsAppNotification()
            }
            return
        }

        // Ignore keyboards, permission prompts, SystemUI & transient overlays so foreground state isn't lost
        if (repository.isTransientOverlayOrImePackage(pkg)) return

        val now = android.os.SystemClock.elapsedRealtime()

        // Enforce Lockdown Mode when attempting to open external apps during an active stint
        if (session.isRunning && !session.isPaused && session.isLockdownMode) {
            val isWindowStateChange = eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            if (repository.shouldAllowPackageInLockdown(pkg, isWindowStateChange, now)) {
                return
            }
            if (now - lastLockdownRedirectMs < 350L) return
            lastLockdownRedirectMs = now
            try {
                val intent = Intent(this, LockdownActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                }
                startActivity(intent)
            } catch (e: Exception) {
                Log.w("OpalAccessibility", "Unable to redirect back to LockdownActivity", e)
            }
            return
        }

        if (eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            if ((now - lastContentRecheckMs) < CONTENT_RECHECK_INTERVAL_MS) return
            val hasActiveBreaks = repository.snoozedApps.value.isNotEmpty()
            val trackedApp = repository.getAppByPackage(pkg)
            val isTracked = trackedApp != null && (trackedApp.isBlocked || trackedApp.dailyLimitMinutes > 0)
            if (!hasActiveBreaks && !isTracked) return

            lastContentRecheckMs = now
            repository.onForegroundAppChanged(pkg)
            repository.checkExpiredBreaks()
            repository.refreshUsageStatsAsync(force = false, minCooldownMs = 15_000L)

            val freshApp = repository.getAppByPackage(pkg)
            if (freshApp != null) {
                val isSnoozed = repository.isAppSnoozed(pkg)
                val decision = AppBlockerEngine.evaluate(
                    app = freshApp,
                    session = session,
                    routines = repository.routines.value,
                    isSnoozed = isSnoozed,
                    isUnlockBypassed = repository.isAppUnlockBypassed(pkg)
                )
                if (decision.shouldBlock) {
                    val alreadyBlocking = repository.activeBlockDecision.value?.shouldBlock == true &&
                        repository.simulatedForegroundApp.value?.packageName == pkg
                    if (!alreadyBlocking) {
                        repository.evaluateExternalAppLaunch(freshApp)
                    }
                    launchBlockerActivity(pkg)
                }
            }
            return
        }

        // TYPE_WINDOW_STATE_CHANGED
        if (pkg == lastHandledPkg && (now - lastHandledAtMs) < 350L) {
            return
        }
        lastHandledPkg = pkg
        lastHandledAtMs = now

        repository.onForegroundAppChanged(pkg)
        repository.checkExpiredBreaks()
        val app = repository.getAppByPackage(pkg)
        if (app != null) {
            val decision = repository.evaluateExternalAppLaunch(app)
            if (decision.shouldBlock) {
                launchBlockerActivity(pkg)
            }
        }
        repository.refreshUsageStatsAsync(force = false)
    }

    private fun launchBlockerActivity(blockedPkg: String?) {
        try {
            val blockerIntent = Intent(this, AppBlockerActivity::class.java).apply {
                if (!blockedPkg.isNullOrBlank()) {
                    putExtra(AppBlockerActivity.EXTRA_BLOCKED_PACKAGE, blockedPkg)
                }
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            startActivity(blockerIntent)
        } catch (e: Exception) {
            Log.w("OpalAccessibility", "Unable to launch AppBlockerActivity", e)
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        reblockCollectorJob?.cancel()
        serviceScope.cancel()
    }

    companion object {
        private const val CONTENT_RECHECK_INTERVAL_MS = 1_500L
    }
}
