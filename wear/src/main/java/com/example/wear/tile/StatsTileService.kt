package com.example.wear.tile

import android.content.ComponentName
import androidx.wear.protolayout.ActionBuilders.launchAction
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.material3.ButtonColors
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textDataCard
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.modifiers.loadAction
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.Material3TileService
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders.Tile
import com.example.wear.WearMainActivity
import com.example.wear.data.WatchProgressRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StatsTileService : Material3TileService(
    allowDynamicTheme = false,
    defaultColorScheme = FlowstateWatchTileColorScheme
) {

    override suspend fun MaterialScope.tileResponse(
        requestParams: RequestBuilders.TileRequest
    ): Tile {
        val snapshot = withContext(Dispatchers.Main.immediate) {
            val repo = WatchProgressRepository.getInstance(applicationContext)
            handleActionIfPresent(repo, requestParams.currentState.lastClickableId)
            repo.ensureDailyRollover()
            repo.uiState.value.snapshot
        }

        val openAppClickable = clickable(
            id = "open_stats_app",
            action = launchAction(
                ComponentName(packageName, WearMainActivity::class.java.name)
            )
        )

        return Tile.Builder()
            .setResourcesVersion("1")
            .setFreshnessIntervalMillis(900_000L)
            .setTileTimeline(
                Timeline.fromLayoutElement(
                    primaryLayout(
                        titleSlot = {
                            text(
                                "DAILY CLARITY".layoutString,
                                typography = Typography.LABEL_LARGE,
                                color = colorScheme.primary,
                                maxLines = 1
                            )
                        },
                        mainSlot = {
                            LayoutElementBuilders.Column.Builder()
                                .setWidth(expand())
                                .setHeight(wrap())
                                .addContent(
                                    textDataCard(
                                        onClick = openAppClickable,
                                        title = {
                                            text(
                                                "Score ${snapshot.focusScore}% • ${snapshot.streakDays}d".layoutString,
                                                typography = Typography.TITLE_MEDIUM,
                                                color = colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        },
                                        content = {
                                            text(
                                                "${snapshot.careerPoints} PTS • ${snapshot.temptationsResistedToday} resisted".layoutString,
                                                typography = Typography.BODY_SMALL,
                                                color = colorScheme.primary,
                                                maxLines = 1
                                            )
                                        }
                                    )
                                )
                                .addContent(
                                    textDataCard(
                                        onClick = clickable(id = ACTION_SYNC_STATS, action = loadAction()),
                                        title = {
                                            text(
                                                "Screen ${snapshot.formattedTodayScreenTime}".layoutString,
                                                typography = Typography.TITLE_SMALL,
                                                color = colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        },
                                        content = {
                                            text(
                                                "${snapshot.shieldedAppsCount} shielded • Saved ${snapshot.formattedSavedTime}".layoutString,
                                                typography = Typography.BODY_SMALL,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    )
                                )
                                .build()
                        },
                        bottomSlot = {
                            if (!snapshot.hasClaimedDailyCheckInToday) {
                                textEdgeButton(
                                    onClick = clickable(id = ACTION_CLAIM_CHECKIN, action = loadAction()),
                                    colors = ButtonColors(
                                        containerColor = colorScheme.primary,
                                        labelColor = colorScheme.onPrimary
                                    ),
                                    labelContent = {
                                        text("Claim +30 PTS".layoutString, typography = Typography.LABEL_MEDIUM, maxLines = 1)
                                    }
                                )
                            } else {
                                textEdgeButton(
                                    onClick = openAppClickable,
                                    colors = ButtonColors(
                                        containerColor = colorScheme.surfaceContainer,
                                        labelColor = colorScheme.onSurface
                                    ),
                                    labelContent = {
                                        text("Checked In ✓".layoutString, typography = Typography.LABEL_MEDIUM, maxLines = 1)
                                    }
                                )
                            }
                        }
                    )
                )
            )
            .build()
    }

    @androidx.annotation.VisibleForTesting
    internal fun requestTileForTest(requestParams: RequestBuilders.TileRequest) =
        onTileRequest(requestParams)

    @androidx.annotation.VisibleForTesting
    internal fun handleActionIfPresent(repo: WatchProgressRepository, clickableId: String?) {
        when (clickableId) {
            ACTION_CLAIM_CHECKIN -> repo.claimDailyCheckIn()
            ACTION_SYNC_STATS -> repo.requestSyncFromPhone()
        }
    }

    companion object {
        const val ACTION_CLAIM_CHECKIN = "claim_checkin"
        const val ACTION_SYNC_STATS = "sync_stats"
    }
}
