package com.example.wear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.HorizontalPageIndicator
import androidx.wear.compose.material.PageIndicatorState
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import com.example.wear.ui.pages.FocusDialWatchPage
import com.example.wear.ui.pages.ProgressWatchPage
import com.example.wear.ui.pages.ScreenTimeWatchPage
import com.example.wear.ui.pages.SyncWatchPage
import com.example.wear.ui.pages.WatchDirectPairScreen
import com.example.wear.ui.theme.WatchBorder
import com.example.wear.ui.theme.WatchIceBlue
import com.example.wear.ui.theme.WatchOledBlack
import kotlinx.coroutines.delay

@Composable
fun WearFlowstateApp(
    viewModel: WearViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { 4 })
    var showDirectPair by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            delay(2500L)
            viewModel.clearStatusMessage()
        }
    }

    val pageIndicatorState = remember(pagerState) {
        object : PageIndicatorState {
            override val pageOffset: Float
                get() = pagerState.currentPageOffsetFraction
            override val selectedPage: Int
                get() = pagerState.currentPage
            override val pageCount: Int
                get() = 4
        }
    }

    val progressListState = rememberScalingLazyListState()
    val screenTimeListState = rememberScalingLazyListState()
    val syncListState = rememberScalingLazyListState()

    val activePositionIndicator: (@Composable () -> Unit)? = when (pagerState.currentPage) {
        1 -> { { PositionIndicator(scalingLazyListState = progressListState) } }
        2 -> { { PositionIndicator(scalingLazyListState = screenTimeListState) } }
        3 -> { { PositionIndicator(scalingLazyListState = syncListState) } }
        else -> null
    }

    Scaffold(
        timeText = {
            if (!uiState.snapshot.isRunning) {
                TimeText()
            }
        },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = activePositionIndicator ?: {},
        pageIndicator = {
            HorizontalPageIndicator(
                pageIndicatorState = pageIndicatorState,
                selectedColor = WatchIceBlue,
                unselectedColor = WatchBorder,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .background(WatchOledBlack)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                0 -> FocusDialWatchPage(
                    uiState = uiState,
                    onStartFocus = viewModel::startFocus,
                    onPauseFocus = viewModel::pauseFocus,
                    onResumeFocus = viewModel::resumeFocus,
                    onStopFocus = viewModel::stopFocus
                )
                1 -> ProgressWatchPage(
                    isCurrentPage = pagerState.currentPage == 1,
                    listState = progressListState,
                    snapshot = uiState.snapshot,
                    onClaimCheckIn = viewModel::claimDailyCheckIn
                )
                2 -> ScreenTimeWatchPage(
                    isCurrentPage = pagerState.currentPage == 2,
                    listState = screenTimeListState,
                    snapshot = uiState.snapshot
                )
                3 -> SyncWatchPage(
                    isCurrentPage = pagerState.currentPage == 3 && !showDirectPair,
                    listState = syncListState,
                    uiState = uiState,
                    onSyncNow = viewModel::requestSyncFromPhone,
                    onSignInGoogleCloud = viewModel::signInGoogleCloud,
                    onSyncGoogleCloudNow = viewModel::syncGoogleCloudNow,
                    onSignOutGoogleCloud = viewModel::signOutGoogleCloud,
                    onOpenDirectPair = {
                        viewModel.clearPairingError()
                        showDirectPair = true
                    },
                    onUnlinkDirectPhone = viewModel::unlinkDirectPhone
                )
            }
        }
    }

    if (showDirectPair) {
        WatchDirectPairScreen(
            uiState = uiState,
            onDiscoverPhones = viewModel::discoverDirectPhones,
            onPairPhone = { host, port, pin, name ->
                viewModel.pairDirectPhone(host, port, pin, name) {
                    showDirectPair = false
                }
            },
            onClearError = viewModel::clearPairingError,
            onClose = {
                viewModel.clearPairingError()
                showDirectPair = false
            }
        )
    }
}
