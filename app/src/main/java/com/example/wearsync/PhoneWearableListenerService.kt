package com.example.wearsync

import android.os.Handler
import android.os.Looper
import com.example.data.OpalRepository
import com.example.model.SessionMode
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import java.nio.charset.StandardCharsets

class PhoneWearableListenerService : WearableListenerService() {

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path != WearableSyncContract.PATH_WATCH_COMMAND) return

        val command = String(messageEvent.data, StandardCharsets.UTF_8).trim()
        val appContext = applicationContext

        mainHandler.post {
            val repo = OpalRepository.getInstance(appContext)
            when {
                command.startsWith(WearableSyncContract.CMD_START_PREFIX) -> {
                    val mins = command.removePrefix(WearableSyncContract.CMD_START_PREFIX)
                        .toIntOrNull()
                        ?.coerceIn(5, 180) ?: 25
                    val mode = when (mins) {
                        15 -> SessionMode.QUICK_RESET
                        25 -> SessionMode.POMODORO
                        else -> SessionMode.DEEP_WORK
                    }
                    repo.startFocusSession(
                        durationMinutes = mins,
                        mode = mode,
                        isDeepFocus = true,
                        isLockdownMode = true
                    )
                }
                command == WearableSyncContract.CMD_PAUSE -> repo.pauseFocusSession()
                command == WearableSyncContract.CMD_RESUME -> repo.resumeFocusSession()
                command == WearableSyncContract.CMD_STOP -> repo.stopFocusSession()
                command == WearableSyncContract.CMD_CLAIM_CHECKIN -> repo.claimDailyCheckIn()
                command == WearableSyncContract.CMD_REQUEST_SYNC -> {
                    repo.refreshUsageStatsAsync(force = false)
                }
            }
            WearablePhoneSyncManager.scheduleSync(appContext, debounceMs = 0L)
        }
    }
}
