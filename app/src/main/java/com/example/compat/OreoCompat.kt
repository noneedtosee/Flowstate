package com.example.compat

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

data class SystemPermissionsStatus(
    val hasUsageStatsPermission: Boolean,
    val hasOverlayPermission: Boolean,
    val isAccessibilityEnabled: Boolean,
    val hasNotificationPermission: Boolean,
    val hasPhoneStatePermission: Boolean = false,
    val hasNotificationListenerPermission: Boolean = false,
    val hasCameraPermission: Boolean = false
) {
    val isFullyConfigured: Boolean
        get() = hasUsageStatsPermission && hasOverlayPermission && isAccessibilityEnabled
}

object OreoCompat {
    const val CHANNEL_FOCUS_SESSION = "apex_focus_active_stint"
    const val CHANNEL_ALERTS = "apex_focus_pit_alerts"

    fun checkAllPermissions(context: Context): SystemPermissionsStatus {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
        val mode = if (appOps != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps?.checkOpNoThrow(
                "android:get_usage_stats",
                Process.myUid(),
                context.packageName
            ) ?: AppOpsManager.MODE_IGNORED
        }
        val hasUsage = mode == AppOpsManager.MODE_ALLOWED

        val hasOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }

        val hasAccessibility = isOurAccessibilityServiceEnabled(context)

        val hasNotifPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val hasPhoneState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

        val hasCamera = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        val hasNotifListener = isNotificationListenerEnabled(context)

        return SystemPermissionsStatus(
            hasUsageStatsPermission = hasUsage,
            hasOverlayPermission = hasOverlay,
            isAccessibilityEnabled = hasAccessibility,
            hasNotificationPermission = hasNotifPerm,
            hasPhoneStatePermission = hasPhoneState,
            hasNotificationListenerPermission = hasNotifListener,
            hasCameraPermission = hasCamera
        )
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        try {
            if (NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)) {
                return true
            }
        } catch (_: Exception) {
        }
        return try {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            flat.contains(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    private fun isOurAccessibilityServiceEnabled(context: Context): Boolean {
        try {
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            val enabledServices = am?.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK
            )
            if (enabledServices != null && enabledServices.any {
                    it.resolveInfo?.serviceInfo?.packageName == context.packageName
                }
            ) {
                return true
            }
        } catch (_: Exception) {
        }

        return try {
            val setting = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            setting.contains(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    fun getNotificationListenerSettingsIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun getUsageAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun getOverlaySettingsIntent(packageName: String): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun getAccessibilitySettingsIntent(): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return

            val focusChannel = NotificationChannel(
                CHANNEL_FOCUS_SESSION,
                "Active Focus Session",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows active focus countdown and distraction protection"
                setShowBadge(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "Focus & Lock Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for routine start, lockdown unlock, and daily limit alerts"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            notificationManager.createNotificationChannel(focusChannel)
            notificationManager.createNotificationChannel(alertsChannel)
        }
    }

    fun areNotificationChannelsCreated(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return false
            val ch1 = notificationManager.getNotificationChannel(CHANNEL_FOCUS_SESSION)
            val ch2 = notificationManager.getNotificationChannel(CHANNEL_ALERTS)
            return ch1 != null && ch2 != null
        }
        return true
    }

    fun getOverlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    fun startForegroundServiceCompat(context: Context, intent: Intent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            android.util.Log.e("OreoCompat", "Unable to start foreground service", e)
        }
    }
}
