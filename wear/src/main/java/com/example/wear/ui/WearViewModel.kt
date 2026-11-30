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

    fun discoverDirectPhones() {
        repository.discoverDirectPhones()
    }

    fun pairDirectPhone(
        host: String,
        port: Int,
        pin: String,
        phoneName: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        repository.pairDirectPhone(host, port, pin, phoneName, onSuccess)
    }

    fun unlinkDirectPhone() {
        repository.unlinkDirectPhone()
    }

    fun clearPairingError() {
        repository.clearPairingError()
    }

    fun signInGoogleCloud(activityContext: android.content.Context) {
        repository.signInWithGoogleCloud(activityContext)
    }

    fun syncGoogleCloudNow() {
        repository.syncWithGoogleCloud()
    }

    fun signOutGoogleCloud() {
        repository.signOutGoogleCloud()
    }

    fun clearStatusMessage() {
        repository.clearStatusMessage()
    }
}
