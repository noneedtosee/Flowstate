package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.compat.OreoCompat
import com.example.data.OpalRepository
import java.lang.ref.WeakReference

class WhatsAppNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = WeakReference(this)
        isConnected = true
        val repository = OpalRepository.getInstance(applicationContext)
        val session = repository.focusSession.value
        if (session.isRunning &&
            session.isLockdownMode &&
            session.releaseLockdownOnWhatsApp &&
            hasActiveWhatsAppNotificationSince(session.startedAtMillis)
        ) {
            repository.releaseLockdownForWhatsAppNotification()
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isConnected = false
        requestRebindCompat(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (!OpalRepository.isWhatsAppNotificationPackage(pkg)) return
        if (!isRealIncomingWhatsAppAlert(sbn)) return

        val repository = OpalRepository.getInstance(applicationContext)
        repository.releaseLockdownForWhatsAppNotification()
    }

    private fun hasActiveWhatsAppNotificationSince(sinceMillis: Long): Boolean {
        return try {
            val active = activeNotifications ?: return false
            active.any { sbn ->
                OpalRepository.isWhatsAppNotificationPackage(sbn.packageName) &&
                    isRealIncomingWhatsAppAlert(sbn) &&
                    sbn.postTime >= sinceMillis
            }
        } catch (e: Exception) {
            Log.w("WhatsAppListener", "Unable to inspect active notifications", e)
            false
        }
    }

    companion object {
        @Volatile
        private var activeInstance: WeakReference<WhatsAppNotificationListenerService>? = null

        @Volatile
        var isConnected: Boolean = false
            private set

        internal fun isRealIncomingWhatsAppAlert(sbn: StatusBarNotification): Boolean {
            val notif = sbn.notification ?: return true
            val isOngoing = (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0
            val isMessageOrCall = notif.category == Notification.CATEGORY_MESSAGE ||
                notif.category == Notification.CATEGORY_CALL
            // Ignore persistent service banners like "WhatsApp Web is currently active" or backup progress,
            // while always honoring messages, calls, and standard alerts.
            return !isOngoing || isMessageOrCall
        }

        fun requestRebindCompat(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                try {
                    if (OreoCompat.isNotificationListenerEnabled(context)) {
                        requestRebind(
                            ComponentName(context, WhatsAppNotificationListenerService::class.java)
                        )
                    }
                } catch (e: Exception) {
                    Log.w("WhatsAppListener", "requestRebind failed cleanly", e)
                }
            }
        }

        fun hasRecentWhatsAppNotificationSince(sinceMillis: Long): Boolean {
            val listener = activeInstance?.get() ?: return false
            if (!isConnected) return false
            return listener.hasActiveWhatsAppNotificationSince(sinceMillis)
        }
    }
}
