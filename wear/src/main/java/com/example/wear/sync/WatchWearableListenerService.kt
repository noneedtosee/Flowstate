package com.example.wear.sync

import com.example.wear.data.WatchProgressRepository
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

class WatchWearableListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        try {
            val repo = WatchProgressRepository.getInstance(applicationContext)
            for (event in dataEvents) {
                if (event.type == DataEvent.TYPE_CHANGED &&
                    event.dataItem.uri.path == WatchProgressRepository.PATH_SYNC_STATE
                ) {
                    val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
                    val json = dataMap.getString(WatchProgressRepository.KEY_STATE_JSON)
                    if (!json.isNullOrBlank()) {
                        repo.applyRemoteSnapshotJson(json)
                    }
                }
            }
        } finally {
            dataEvents.release()
        }
    }
}
