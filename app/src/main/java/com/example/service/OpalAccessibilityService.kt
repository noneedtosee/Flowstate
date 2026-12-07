package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.data.OpalRepository
import com.example.ui.blocker.AppBlockerActivity
import com.example.ui.lockdown.LockdownActivity

class OpalAccessibilityService : AccessibilityService() {

    private var lastHandledPkg: String? = null
    private var lastHandledAtMs: Long = 0L
    private var lastLockdownRedirectMs: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED
        ) {
            return
        }

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return // Ignore self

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

        if (pkg == "com.android.systemui") return

        val now = android.os.SystemClock.elapsedRealtime()

        // Enforce Lockdown Mode when attempting to open external apps during an active stint
        if (session.isRunning && !session.isPaused && session.isLockdownMode) {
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

        // Skip duplicate rapid window-state events for the exact same foreground package
        if (pkg == lastHandledPkg && (now - lastHandledAtMs) < 350L) {
            return
        }
        lastHandledPkg = pkg
        lastHandledAtMs = now

        repository.onForegroundAppChanged(pkg)
        val app = repository.getAppByPackage(pkg)
        if (app != null) {
            val decision = repository.evaluateExternalAppLaunch(app)
            if (decision.shouldBlock) {
                try {
                    val blockerIntent = Intent(this, AppBlockerActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                    }
                    startActivity(blockerIntent)
                } catch (e: Exception) {
                    Log.w("OpalAccessibility", "Unable to launch AppBlockerActivity", e)
                }
            }
        }
        repository.refreshUsageStatsAsync(force = false)
    }

    override fun onInterrupt() {}
}
