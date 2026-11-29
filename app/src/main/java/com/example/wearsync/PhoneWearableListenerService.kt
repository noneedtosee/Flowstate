package com.example.wearsync

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import java.nio.charset.StandardCharsets

class PhoneWearableListenerService : WearableListenerService() {

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path != WearableSyncContract.PATH_WATCH_COMMAND) return

        val command = String(messageEvent.data, StandardCharsets.UTF_8).trim()
        WearableCommandHandler.executeCommandAsync(applicationContext, command)
    }
}
