package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.OpalRepository
import com.example.engine.AppBlockerEngine
import com.example.model.ShortsResumeAction
import com.example.model.YOUTUBE_PACKAGE_NAME
import com.example.model.isYouTubeShortsPlayerSignals
import com.example.ui.blocker.AppBlockerActivity
import com.example.ui.lockdown.LockdownActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class OpalAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var reblockCollectorJob: Job? = null
    private var shortsGateCollectorJob: Job? = null
    private var shortsExitBackJob: Job? = null

    private var lastHandledPkg: String? = null
    private var lastHandledAtMs: Long = 0L
    private var lastLockdownRedirectMs: Long = 0L
    private var lastContentRecheckMs: Long = 0L
    private var lastShortsScanMs: Long = 0L
    private var lastShortsActionMs: Long = 0L
    private var suppressShortsGateUntilMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        ensureReblockCollector()
    }

    private fun ensureReblockCollector() {
        val repository = OpalRepository.getInstance(applicationContext)
        if (reblockCollectorJob?.isActive != true) {
            reblockCollectorJob = serviceScope.launch {
                repository.launchExternalBlockerEvent.collect { app ->
                    launchBlockerActivity(app.packageName)
                }
            }
        }
        if (shortsGateCollectorJob?.isActive != true) {
            shortsGateCollectorJob = serviceScope.launch {
                repository.launchShortsGateEvent.collect {
                    launchShortsGateActivity()
                }
            }
        }
        if (shortsExitBackJob?.isActive != true) {
            shortsExitBackJob = serviceScope.launch {
                repository.exitShortsBackEvent.collect {
                    suppressShortsGateUntilMs = android.os.SystemClock.elapsedRealtime() + 1_300L
                    delay(140L)
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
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
            if (pkg == YOUTUBE_PACKAGE_NAME) {
                inspectYouTubeShortsIfNeeded(repository, now)
            }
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
        val switchedAwayFromYouTube = lastHandledPkg == YOUTUBE_PACKAGE_NAME && pkg != YOUTUBE_PACKAGE_NAME
        lastHandledPkg = pkg
        lastHandledAtMs = now
        if (switchedAwayFromYouTube) {
            repository.clearYouTubeShortsSessionTracking()
        }

        repository.onForegroundAppChanged(pkg)
        repository.checkExpiredBreaks()
        val app = repository.getAppByPackage(pkg)
        var fullAppBlocked = false
        if (app != null) {
            val decision = repository.evaluateExternalAppLaunch(app)
            if (decision.shouldBlock) {
                fullAppBlocked = true
                launchBlockerActivity(pkg)
            }
        }
        if (pkg == YOUTUBE_PACKAGE_NAME && !fullAppBlocked) {
            inspectYouTubeShortsIfNeeded(repository, now, force = true)
        }
        repository.refreshUsageStatsAsync(force = false)
    }

    private fun inspectYouTubeShortsIfNeeded(
        repository: OpalRepository,
        elapsedNowMs: Long,
        force: Boolean = false
    ) {
        if (elapsedNowMs < suppressShortsGateUntilMs) return
        if (!force && (elapsedNowMs - lastShortsScanMs) < SHORTS_SCAN_INTERVAL_MS) return
        lastShortsScanMs = elapsedNowMs

        val wallNow = System.currentTimeMillis()
        if (!repository.youtubeShortsState.value.isEnabled ||
            repository.isYouTubeShortsPausedByOverride()
        ) {
            repository.onYouTubeShortsLeft()
            return
        }
        val root = rootInActiveWindow ?: return
        val rootPkg = root.packageName?.toString()
        if (rootPkg != YOUTUBE_PACKAGE_NAME) return

        val collectedIds = ArrayList<String>(24)
        var isShortsTabSelected = false
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        var visited = 0
        try {
            while (stack.isNotEmpty() && visited < MAX_SHORTS_SCAN_NODES) {
                val node = stack.removeLast()
                visited++
                node.viewIdResourceName?.let { id ->
                    if (id.isNotBlank()) collectedIds.add(id)
                }
                if (!isShortsTabSelected && node.isSelected) {
                    val desc = node.contentDescription?.toString()?.trim()
                    val text = node.text?.toString()?.trim()
                    if (desc.equals("Shorts", ignoreCase = true) ||
                        text.equals("Shorts", ignoreCase = true)
                    ) {
                        isShortsTabSelected = true
                    }
                }
                val childCount = node.childCount
                for (i in 0 until childCount) {
                    node.getChild(i)?.let { stack.add(it) }
                }
            }
        } catch (_: Exception) {
            return
        }

        val onShortsPlayer = isYouTubeShortsPlayerSignals(
            viewIdResourceNames = collectedIds,
            isShortsTabSelected = isShortsTabSelected
        )
        if (!onShortsPlayer) {
            repository.onYouTubeShortsLeft()
            return
        }
        if ((elapsedNowMs - lastShortsActionMs) < SHORTS_ACTION_COOLDOWN_MS) return
        val action = repository.onYouTubeShortsDetected(wallNow) ?: return
        lastShortsActionMs = elapsedNowMs
        when (action) {
            ShortsResumeAction.AUTO_BACK -> {
                val backed = performGlobalAction(GLOBAL_ACTION_BACK)
                if (!backed) {
                    launchShortsGateActivity()
                }
            }
            ShortsResumeAction.SHOW_SCROLL_GATE -> {
                launchShortsGateActivity()
            }
        }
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

    private fun launchShortsGateActivity() {
        try {
            val gateIntent = Intent(this, AppBlockerActivity::class.java).apply {
                putExtra(AppBlockerActivity.EXTRA_MODE, AppBlockerActivity.MODE_YOUTUBE_SHORTS)
                putExtra(AppBlockerActivity.EXTRA_BLOCKED_PACKAGE, YOUTUBE_PACKAGE_NAME)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            startActivity(gateIntent)
        } catch (e: Exception) {
            Log.w("OpalAccessibility", "Unable to launch Scroll Gate", e)
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        reblockCollectorJob?.cancel()
        shortsGateCollectorJob?.cancel()
        shortsExitBackJob?.cancel()
        serviceScope.cancel()
    }

    companion object {
        private const val CONTENT_RECHECK_INTERVAL_MS = 1_500L
        private const val SHORTS_SCAN_INTERVAL_MS = 650L
        private const val SHORTS_ACTION_COOLDOWN_MS = 750L
        private const val MAX_SHORTS_SCAN_NODES = 120
    }
}
