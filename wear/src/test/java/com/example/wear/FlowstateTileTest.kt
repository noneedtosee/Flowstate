package com.example.wear

import androidx.wear.protolayout.DeviceParametersBuilders
import androidx.wear.protolayout.StateBuilders
import androidx.wear.tiles.RequestBuilders
import com.example.wear.data.WatchProgressRepository
import com.example.wear.tile.FocusTileService
import com.example.wear.tile.StatsTileService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class FlowstateTileTest {

    @Before
    fun setUp() {
        WatchProgressRepository.resetForTests()
    }

    private fun buildTileRequest(): RequestBuilders.TileRequest {
        return RequestBuilders.TileRequest.Builder()
            .setDeviceConfiguration(
                DeviceParametersBuilders.DeviceParameters.Builder()
                    .setScreenWidthDp(227)
                    .setScreenHeightDp(227)
                    .setScreenShape(DeviceParametersBuilders.SCREEN_SHAPE_ROUND)
                    .build()
            )
            .setCurrentState(StateBuilders.State.Builder().build())
            .build()
    }

    @Test
    fun testFocusTileRendersAndHandlesStartPauseResumeStopActions() {
        val app = RuntimeEnvironment.getApplication()
        val repo = WatchProgressRepository.getInstance(app)
        val service = Robolectric.buildService(FocusTileService::class.java).create().get()

        // 1. Initial idle tile render
        val idleTile = service.requestTileForTest(buildTileRequest()).get(5, TimeUnit.SECONDS)
        assertNotNull(idleTile)
        assertNotNull(idleTile.tileTimeline)
        assertFalse(repo.uiState.value.snapshot.isRunning)

        // 2. Tap 25m quick-start on tile & render running layout
        service.handleActionIfPresent(repo, FocusTileService.ACTION_START_25)
        val runningTile = service.requestTileForTest(buildTileRequest()).get(5, TimeUnit.SECONDS)
        assertNotNull(runningTile)
        assertNotNull(runningTile.tileTimeline)
        assertTrue(repo.uiState.value.snapshot.isRunning)
        assertEquals(25, repo.uiState.value.snapshot.durationMinutes)
        assertFalse(repo.uiState.value.snapshot.isPaused)

        // 3. Tap Pause on tile & render paused layout
        service.handleActionIfPresent(repo, FocusTileService.ACTION_PAUSE)
        val pausedTile = service.requestTileForTest(buildTileRequest()).get(5, TimeUnit.SECONDS)
        assertNotNull(pausedTile)
        assertTrue(repo.uiState.value.snapshot.isPaused)

        // 4. Tap Resume on tile
        service.handleActionIfPresent(repo, FocusTileService.ACTION_RESUME)
        assertFalse(repo.uiState.value.snapshot.isPaused)

        // 5. Tap Stop on tile
        service.handleActionIfPresent(repo, FocusTileService.ACTION_STOP)
        assertFalse(repo.uiState.value.snapshot.isRunning)
    }

    @Test
    fun testStatsTileRendersAndClaimsDailyCheckIn() {
        val app = RuntimeEnvironment.getApplication()
        val repo = WatchProgressRepository.getInstance(app)
        val service = Robolectric.buildService(StatsTileService::class.java).create().get()

        val initialTile = service.requestTileForTest(buildTileRequest()).get(5, TimeUnit.SECONDS)
        assertNotNull(initialTile)
        assertNotNull(initialTile.tileTimeline)
        assertFalse(repo.uiState.value.snapshot.hasClaimedDailyCheckInToday)

        service.handleActionIfPresent(repo, StatsTileService.ACTION_CLAIM_CHECKIN)
        val claimedTile = service.requestTileForTest(buildTileRequest()).get(5, TimeUnit.SECONDS)
        assertNotNull(claimedTile)
        assertNotNull(claimedTile.tileTimeline)
        assertTrue(repo.uiState.value.snapshot.hasClaimedDailyCheckInToday)
        assertEquals(30, repo.uiState.value.snapshot.careerPoints)
    }
}
