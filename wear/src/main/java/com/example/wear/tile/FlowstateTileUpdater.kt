package com.example.wear.tile

import android.content.Context
import android.util.Log
import androidx.wear.tiles.TileService

object FlowstateTileUpdater {

    fun requestUpdate(context: Context) {
        val appContext = context.applicationContext
        try {
            val updater = TileService.getUpdater(appContext)
            updater.requestUpdate(FocusTileService::class.java)
            updater.requestUpdate(StatsTileService::class.java)
        } catch (t: Throwable) {
            Log.d("FlowstateTileUpdater", "Tile update skipped: ${t.message}")
        }
    }
}
