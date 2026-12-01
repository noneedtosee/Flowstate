package com.example.wearsync

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import java.nio.charset.StandardCharsets

class PhoneWearableListenerService : WearableListenerService() {

    override fun onMessageReceived(messageEvent: MessageEvent) {
        when (messageEvent.path) {
            WearableSyncContract.PATH_WATCH_COMMAND -> {
                val command = String(messageEvent.data, StandardCharsets.UTF_8).trim()
                WearableCommandHandler.executeCommandAsync(applicationContext, command)
            }
            WearableSyncContract.PATH_WATCH_SYNC_UPLOAD -> {
                val payload = String(messageEvent.data, StandardCharsets.UTF_8).trim()
                WearableCommandHandler.ingestWatchUploadAsync(applicationContext, payload)
            }
        }
    }
}
