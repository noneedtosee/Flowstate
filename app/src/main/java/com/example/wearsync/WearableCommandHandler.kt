package com.example.wearsync

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.example.compat.OreoCompat
import com.example.data.OpalRepository
import com.example.model.SessionMode
import com.example.service.OpalBlockerService
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

object WearableCommandHandler {

    private val mainHandler = Handler(Looper.getMainLooper())

    fun executeCommandAsync(context: Context, rawCommand: String) {
        val appContext = context.applicationContext
        val command = rawCommand.trim()
        if (command.isEmpty()) return

        mainHandler.post {
            applyCommandOnMainThread(appContext, command)
            WearablePhoneSyncManager.scheduleSync(appContext, debounceMs = 0L)
        }
    }

    fun executeCommandBlocking(context: Context, rawCommand: String, timeoutMs: Long = 1500L) {
        val appContext = context.applicationContext
        val command = rawCommand.trim()
        if (command.isEmpty()) return

        if (Looper.myLooper() == Looper.getMainLooper()) {
            applyCommandOnMainThread(appContext, command)
            WearablePhoneSyncManager.scheduleSync(appContext, debounceMs = 0L)
            return
        }

        val latch = CountDownLatch(1)
        mainHandler.post {
            try {
                applyCommandOnMainThread(appContext, command)
                WearablePhoneSyncManager.scheduleSync(appContext, debounceMs = 0L)
            } finally {
                latch.countDown()
            }
        }
        try {
            latch.await(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (_: InterruptedException) {
        }
    }

    fun ingestWatchUploadAsync(context: Context, payloadJson: String) {
        val appContext = context.applicationContext
        if (payloadJson.isBlank()) return
        mainHandler.post {
            OpalRepository.getInstance(appContext).ingestWatchSyncPayload(payloadJson)
        }
    }

    fun ingestWatchUploadBlocking(context: Context, payloadJson: String, timeoutMs: Long = 2000L): List<String> {
        val appContext = context.applicationContext
        if (payloadJson.isBlank()) return emptyList()
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return OpalRepository.getInstance(appContext).ingestWatchSyncPayload(payloadJson)
        }
        var syncedIds: List<String> = emptyList()
        val latch = CountDownLatch(1)
        mainHandler.post {
            try {
                syncedIds = OpalRepository.getInstance(appContext).ingestWatchSyncPayload(payloadJson)
            } finally {
                latch.countDown()
            }
        }
        try {
            latch.await(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (_: InterruptedException) {
        }
        return syncedIds
    }

    private fun applyCommandOnMainThread(appContext: Context, command: String) {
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
                OreoCompat.startForegroundServiceCompat(
                    appContext,
                    Intent(appContext, OpalBlockerService::class.java)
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
    }
}
