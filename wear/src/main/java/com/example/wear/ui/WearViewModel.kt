package com.example.wear.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.wear.data.WatchProgressRepository
import com.example.wear.model.WatchUiState
import kotlinx.coroutines.flow.StateFlow

class WearViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WatchProgressRepository.getInstance(application)

    val uiState: StateFlow<WatchUiState> = repository.uiState

    fun refreshSync() {
        repository.refreshWearableState()
    }

    fun startFocus(minutes: Int) {
        repository.startFocusSession(minutes)
    }

    fun pauseFocus() {
        repository.pauseFocusSession()
    }

    fun resumeFocus() {
        repository.resumeFocusSession()
    }

    fun stopFocus() {
        repository.stopFocusSession()
    }

    fun claimDailyCheckIn() {
        repository.claimDailyCheckIn()
    }

    fun requestSyncFromPhone() {
        repository.requestSyncFromPhone()
    }

    fun clearStatusMessage() {
        repository.clearStatusMessage()
    }
}
