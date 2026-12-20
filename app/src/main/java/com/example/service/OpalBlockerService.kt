package com.example.service

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.compat.OreoCompat
import com.example.data.OpalRepository
import com.example.model.FocusSession
import com.example.ui.blocker.AppBlockerActivity
import com.example.ui.lockdown.LockdownActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal data class SessionNotificationSignature(
    val isRunning: Boolean,
    val isPaused: Boolean,
    val isLockdownMode: Boolean,
    val isLockdownCompleted: Boolean,
    val lockdownReleasedForCall: Boolean,
    val lockdownReleasedForWhatsApp: Boolean,
    val lockdownStudyPackage: String?,
    val modeTitle: String,
    val sessionName: String,
    val lastEarnedPoints: Int,
    val stintEndSecond: Long,
    val pausedRemainingSeconds: Int
)

class OpalBlockerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var sessionObserverJob: Job? = null
    private var reblockObserverJob: Job? = null
    private var breakObserverJob: Job? = null
    private var breakLoopJob: Job? = null
    private var wasLockdownCompleted = false
    private var wasReleasedForCall = false
    private var wasReleasedForWhatsApp = false
    private var lastNotificationSignature: SessionNotificationSignature? = null

    private var telephonyCallback: Any? = null
    @Suppress("DEPRECATION")
    private var legacyPhoneStateListener: PhoneStateListener? = null
    private var isCallListenerRegistered = false

    private val screenAndPhoneReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val repository = OpalRepository.getInstance(applicationContext)

            when (action) {
                Intent.ACTION_SCREEN_OFF -> {
                    repository.setScreenInteractive(false)
                    val s = repository.focusSession.value
                    if (s.isRunning && !s.isPaused) {
                        scheduleStintWakeAlarm(s.stintEndTimeMillis)
                    } else {
                        cancelStintWakeAlarm()
                    }
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    cancelStintWakeAlarm()
                    repository.setScreenInteractive(true)
                    val s = repository.focusSession.value
                    if ((s.isRunning && !s.isPaused && s.isLockdownMode && s.lockdownStudyPackage == null) ||
                        s.isLockdownCompleted
                    ) {
                        launchLockdownActivity()
                    }
                }
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    repository.refreshPowerStates()
                }
                TelephonyManager.ACTION_PHONE_STATE_CHANGED -> {
                    val stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
                    if (stateStr == TelephonyManager.EXTRA_STATE_RINGING ||
                        stateStr == TelephonyManager.EXTRA_STATE_OFFHOOK
                    ) {
                        repository.releaseLockdownForIncomingCall()
                    }
                }
                Intent.ACTION_DATE_CHANGED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED -> {
                    repository.onSystemDateOrTimeChanged()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        OreoCompat.createNotificationChannels(this)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        try {
            ContextCompat.registerReceiver(
                this,
                screenAndPhoneReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
        } catch (e: Exception) {
            Log.e("OpalBlockerService", "Failed to register screen/phone receiver", e)
        }

        registerCallStateListenerIfPermitted()
        startObservingSession()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repository = OpalRepository.getInstance(applicationContext)
        when (intent?.action) {
            ACTION_STINT_COMPLETE_WAKE -> {
                repository.syncTimerTick()
            }
            ACTION_BREAK_EXPIRED_WAKE -> {
                repository.checkExpiredBreaks()
            }
            else -> {
                val currentSession = repository.focusSession.value
                if (currentSession.isLockdownMode && currentSession.releaseLockdownOnWhatsApp) {
                    WhatsAppNotificationListenerService.requestRebindCompat(applicationContext)
                }
                registerCallStateListenerIfPermitted()
                repository.ensureDailyRollover()
                repository.checkExpiredBreaks()
                repository.refreshPowerStates()
            }
        }

        val session = repository.focusSession.value
        val signature = computeNotificationSignature(session)
        val notification = buildSessionNotification(session)
        lastNotificationSignature = signature

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    1001,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    1001,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(1001, notification)
            }
        } catch (e: Exception) {
            Log.e("OpalBlockerService", "Failed to start foreground service", e)
        }

        return START_STICKY
    }

    private fun scheduleStintWakeAlarm(triggerAtMillis: Long) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        try {
            val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pi = createStintWakePendingIntent()
            am.cancel(pi)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (e: Exception) {
            Log.w("OpalBlockerService", "Unable to schedule low-power completion wake alarm", e)
        }
    }

    private fun cancelStintWakeAlarm() {
        try {
            val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            am.cancel(createStintWakePendingIntent())
        } catch (_: Exception) {
        }
    }

    private fun createStintWakePendingIntent(): PendingIntent {
        val intent = Intent(this, OpalBlockerService::class.java).apply {
            action = ACTION_STINT_COMPLETE_WAKE
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(
                this,
                REQ_STINT_WAKE_ALARM,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            PendingIntent.getService(
                this,
                REQ_STINT_WAKE_ALARM,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    private fun scheduleBreakWakeAlarm(triggerAtMillis: Long) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        try {
            val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pi = createBreakWakePendingIntent()
            am.cancel(pi)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (e: Exception) {
            Log.w("OpalBlockerService", "Unable to schedule break expiry wake alarm", e)
        }
    }

    private fun cancelBreakWakeAlarm() {
        try {
            val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            am.cancel(createBreakWakePendingIntent())
        } catch (_: Exception) {
        }
    }

    private fun createBreakWakePendingIntent(): PendingIntent {
        val intent = Intent(this, OpalBlockerService::class.java).apply {
            action = ACTION_BREAK_EXPIRED_WAKE
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(
                this,
                REQ_BREAK_WAKE_ALARM,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            PendingIntent.getService(
                this,
                REQ_BREAK_WAKE_ALARM,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    private fun registerCallStateListenerIfPermitted() {
        if (isCallListenerRegistered) return
        val hasPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return

        try {
            val tm = getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                registerApi31CallCallback(tm)
            } else {
                registerLegacyPhoneListener(tm)
            }
            isCallListenerRegistered = true
        } catch (e: Exception) {
            Log.w("OpalBlockerService", "Unable to register call state listener", e)
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun registerApi31CallCallback(tm: TelephonyManager) {
        val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
            override fun onCallStateChanged(state: Int) {
                if (state == TelephonyManager.CALL_STATE_RINGING ||
                    state == TelephonyManager.CALL_STATE_OFFHOOK
                ) {
                    OpalRepository.getInstance(applicationContext).releaseLockdownForIncomingCall()
                }
            }
        }
        telephonyCallback = callback
        tm.registerTelephonyCallback(mainExecutor, callback)
    }

    @Suppress("DEPRECATION")
    private fun registerLegacyPhoneListener(tm: TelephonyManager) {
        val listener = object : PhoneStateListener() {
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                if (state == TelephonyManager.CALL_STATE_RINGING ||
                    state == TelephonyManager.CALL_STATE_OFFHOOK
                ) {
                    OpalRepository.getInstance(applicationContext).releaseLockdownForIncomingCall()
                }
            }
        }
        legacyPhoneStateListener = listener
        tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun unregisterApi31CallCallback(tm: TelephonyManager) {
        (telephonyCallback as? TelephonyCallback)?.let {
            tm.unregisterTelephonyCallback(it)
        }
        telephonyCallback = null
    }

    private fun unregisterCallStateListenerSafely() {
        if (!isCallListenerRegistered) return
        try {
            val tm = getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                unregisterApi31CallCallback(tm)
            } else {
                @Suppress("DEPRECATION")
                legacyPhoneStateListener?.let { tm.listen(it, PhoneStateListener.LISTEN_NONE) }
            }
        } catch (_: Exception) {
        } finally {
            isCallListenerRegistered = false
        }
    }

    private fun startObservingSession() {
        sessionObserverJob?.cancel()
        val repository = OpalRepository.getInstance(applicationContext)
        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

        sessionObserverJob = serviceScope.launch {
            repository.focusSession.collectLatest { session ->
                // Deduplicate notification IPCs so SystemUI renders native chronometer without 1Hz Binder churn
                val signature = computeNotificationSignature(session)
                if (signature != lastNotificationSignature) {
                    lastNotificationSignature = signature
                    try {
                        notificationManager?.notify(1001, buildSessionNotification(session))
                    } catch (e: Exception) {
                        Log.w("OpalBlockerService", "Unable to update live notification", e)
                    }
                }

                if (!session.isRunning || session.isPaused) {
                    cancelStintWakeAlarm()
                } else if (!repository.isScreenInteractive.value) {
                    scheduleStintWakeAlarm(session.stintEndTimeMillis)
                }

                if (session.lockdownReleasedForCall && !wasReleasedForCall) {
                    wasReleasedForCall = true
                    postCallUnlockNotification(notificationManager, session)
                } else if (!session.lockdownReleasedForCall) {
                    wasReleasedForCall = false
                }

                if (session.lockdownReleasedForWhatsApp && !wasReleasedForWhatsApp) {
                    wasReleasedForWhatsApp = true
                    postWhatsAppUnlockNotification(notificationManager, session)
                } else if (!session.lockdownReleasedForWhatsApp) {
                    wasReleasedForWhatsApp = false
                }

                if (session.isLockdownCompleted && !wasLockdownCompleted) {
                    wasLockdownCompleted = true
                    cancelStintWakeAlarm()
                    launchLockdownActivity()
                    postStintCompletedNotification(notificationManager, session)
                } else if (!session.isLockdownCompleted) {
                    wasLockdownCompleted = false
                }
            }
        }

        reblockObserverJob?.cancel()
        reblockObserverJob = serviceScope.launch {
            repository.launchExternalBlockerEvent.collect { app ->
                launchExternalBlockerActivity(app.packageName)
            }
        }

        breakObserverJob?.cancel()
        breakObserverJob = serviceScope.launch {
            repository.snoozedApps.collectLatest { snoozed ->
                breakLoopJob?.cancel()
                breakLoopJob = null
                if (snoozed.isEmpty()) {
                    cancelBreakWakeAlarm()
                } else {
                    val nextExpiry = snoozed.values.minOrNull()
                    if (nextExpiry != null) {
                        scheduleBreakWakeAlarm(nextExpiry)
                    }
                    breakLoopJob = serviceScope.launch {
                        while (isActive) {
                            val current = repository.snoozedApps.value
                            if (current.isEmpty()) break
                            val now = System.currentTimeMillis()
                            val earliest = current.values.minOrNull() ?: break
                            val rem = earliest - now
                            if (rem <= 0L) {
                                repository.checkExpiredBreaks(now)
                            } else {
                                delay(minOf(rem, 2_000L).coerceAtLeast(50L))
                                repository.checkExpiredBreaks(System.currentTimeMillis())
                            }
                        }
                    }
                }
            }
        }
    }

    internal fun buildSessionNotification(session: FocusSession): Notification {
        val targetIntent = if (session.isLockdownMode && (session.isRunning || session.isLockdownCompleted)) {
            Intent(this, LockdownActivity::class.java)
        } else {
            Intent(this, MainActivity::class.java)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            1001,
            targetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isActivelyTicking = session.isRunning && !session.isPaused && session.stintEndTimeMillis > 0L

        val title = when {
            session.isLockdownCompleted -> "SESSION COMPLETE // PHONE UNLOCKED"
            session.isRunning && session.isPaused -> "PAUSED • ${session.formattedRemaining} REMAINING"
            session.lockdownReleasedForCall -> "CALL DETECTED • LOCKDOWN OFF"
            session.lockdownReleasedForWhatsApp -> "WHATSAPP MSG • LOCKDOWN OFF"
            session.isRunning && session.isLockdownMode && !session.lockdownStudyPackage.isNullOrBlank() ->
                "CHATGPT STUDY PASS • LOCKDOWN ARMED"
            session.isRunning && session.isLockdownMode -> "LOCKDOWN ACTIVE • ${session.mode.title.uppercase()}"
            session.isRunning -> "FOCUS SESSION • ${session.mode.title.uppercase()}"
            else -> "Flowstate Protection Active"
        }

        val body = when {
            session.isLockdownCompleted -> "Tap to unlock your phone and view +${session.lastEarnedPoints} focus points."
            session.isRunning && session.isPaused -> "${session.sessionName} paused to preserve focus & battery."
            session.lockdownReleasedForCall -> "Lockdown disabled for your incoming call so you can check other apps."
            session.lockdownReleasedForWhatsApp -> "Lockdown disabled for your WhatsApp notification so you can check it."
            session.isRunning && session.isLockdownMode && !session.lockdownStudyPackage.isNullOrBlank() ->
                "Studying in ChatGPT. Other apps stay blocked — tap to return to Lockdown."
            session.isRunning && session.isLockdownMode -> "${session.sessionName} locked until countdown finishes."
            session.isRunning -> "${session.sessionName} active • Eco timer mode."
            else -> "App Shield is monitoring distracting app launches and scheduled blocks."
        }

        val builder = NotificationCompat.Builder(this, OreoCompat.CHANNEL_FOCUS_SESSION)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(session.isRunning)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (isActivelyTicking) {
            builder
                .setWhen(session.stintEndTimeMillis)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        } else {
            builder
                .setUsesChronometer(false)
                .setShowWhen(false)
        }

        return builder.build()
    }

    private fun postCallUnlockNotification(
        notificationManager: NotificationManager?,
        session: FocusSession
    ) {
        if (notificationManager == null) return
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            1003,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, OreoCompat.CHANNEL_ALERTS)
            .setContentTitle("INCOMING CALL // LOCKDOWN TURNED OFF")
            .setContentText("Lockdown Mode turned off for your call so you can check apps. ${session.formattedRemaining} left in session.")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            notificationManager.notify(1003, notification)
        } catch (e: Exception) {
            Log.w("OpalBlockerService", "Unable to post call unlock alert", e)
        }
    }

    private fun postWhatsAppUnlockNotification(
        notificationManager: NotificationManager?,
        session: FocusSession
    ) {
        if (notificationManager == null) return
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            1004,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, OreoCompat.CHANNEL_ALERTS)
            .setContentTitle("WHATSAPP // LOCKDOWN TURNED OFF")
            .setContentText("Lockdown Mode turned off for an incoming WhatsApp notification. ${session.formattedRemaining} left in session.")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            notificationManager.notify(1004, notification)
        } catch (e: Exception) {
            Log.w("OpalBlockerService", "Unable to post WhatsApp unlock alert", e)
        }
    }

    private fun postStintCompletedNotification(
        notificationManager: NotificationManager?,
        session: FocusSession
    ) {
        if (notificationManager == null) return
        val unlockIntent = Intent(this, LockdownActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            1002,
            unlockIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, OreoCompat.CHANNEL_ALERTS)
            .setContentTitle("SESSION COMPLETE // PHONE UNLOCKED")
            .setContentText("Focus session finished! +${session.lastEarnedPoints} focus points earned. Phone unlocked.")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            notificationManager.notify(1002, notification)
        } catch (e: Exception) {
            Log.w("OpalBlockerService", "Unable to post completion alert", e)
        }
    }

    private fun launchLockdownActivity() {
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
            Log.w("OpalBlockerService", "Unable to bring LockdownActivity to front", e)
        }
    }

    private fun launchExternalBlockerActivity(blockedPkg: String? = null) {
        try {
            val intent = Intent(this, AppBlockerActivity::class.java).apply {
                if (!blockedPkg.isNullOrBlank()) {
                    putExtra(AppBlockerActivity.EXTRA_BLOCKED_PACKAGE, blockedPkg)
                }
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.w("OpalBlockerService", "Unable to launch AppBlockerActivity after unlock expiry", e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelStintWakeAlarm()
        cancelBreakWakeAlarm()
        breakLoopJob?.cancel()
        try {
            unregisterReceiver(screenAndPhoneReceiver)
        } catch (_: Exception) {
        }
        unregisterCallStateListenerSafely()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STINT_COMPLETE_WAKE = "com.example.action.STINT_COMPLETE_WAKE"
        const val ACTION_BREAK_EXPIRED_WAKE = "com.example.action.BREAK_EXPIRED_WAKE"
        private const val REQ_STINT_WAKE_ALARM = 4001
        private const val REQ_BREAK_WAKE_ALARM = 4002

        internal fun computeNotificationSignature(session: FocusSession): SessionNotificationSignature {
            return SessionNotificationSignature(
                isRunning = session.isRunning,
                isPaused = session.isPaused,
                isLockdownMode = session.isLockdownMode,
                isLockdownCompleted = session.isLockdownCompleted,
                lockdownReleasedForCall = session.lockdownReleasedForCall,
                lockdownReleasedForWhatsApp = session.lockdownReleasedForWhatsApp,
                lockdownStudyPackage = session.lockdownStudyPackage,
                modeTitle = session.mode.title,
                sessionName = session.sessionName,
                lastEarnedPoints = session.lastEarnedPoints,
                stintEndSecond = if (session.isRunning && !session.isPaused) {
                    session.stintEndTimeMillis / 1000L
                } else {
                    0L
                },
                pausedRemainingSeconds = if (session.isRunning && session.isPaused) {
                    session.remainingSeconds
                } else {
                    -1
                }
            )
        }
    }
}
