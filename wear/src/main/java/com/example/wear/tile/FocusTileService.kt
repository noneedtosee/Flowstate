package com.example.wear.tile

import android.content.ComponentName
import android.graphics.Color
import android.text.format.DateFormat
import androidx.wear.protolayout.ActionBuilders.launchAction
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.weight
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.material3.ButtonColors
import androidx.wear.protolayout.material3.ColorScheme
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.buttonGroup
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textButton
import androidx.wear.protolayout.material3.textDataCard
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.modifiers.loadAction
import androidx.wear.protolayout.types.argb
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.Material3TileService
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders.Tile
import com.example.wear.WearMainActivity
import com.example.wear.data.WatchProgressRepository
import com.example.wear.model.WatchSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date

internal val FlowstateWatchTileColorScheme = ColorScheme(
    primary = Color.rgb(125, 211, 252).argb,
    primaryDim = Color.rgb(56, 189, 248).argb,
    primaryContainer = Color.rgb(16, 37, 54).argb,
    onPrimary = Color.rgb(3, 4, 6).argb,
    onPrimaryContainer = Color.rgb(245, 247, 250).argb,
    secondary = Color.rgb(245, 247, 250).argb,
    secondaryDim = Color.rgb(167, 177, 195).argb,
    secondaryContainer = Color.rgb(21, 25, 34).argb,
    onSecondary = Color.rgb(3, 4, 6).argb,
    onSecondaryContainer = Color.rgb(245, 247, 250).argb,
    tertiary = Color.rgb(245, 185, 113).argb,
    tertiaryDim = Color.rgb(245, 185, 113).argb,
    tertiaryContainer = Color.rgb(48, 36, 20).argb,
    onTertiary = Color.rgb(3, 4, 6).argb,
    onTertiaryContainer = Color.rgb(245, 185, 113).argb,
    surfaceContainerLow = Color.rgb(13, 16, 22).argb,
    surfaceContainer = Color.rgb(21, 25, 34).argb,
    surfaceContainerHigh = Color.rgb(30, 36, 48).argb,
    onSurface = Color.rgb(245, 247, 250).argb,
    onSurfaceVariant = Color.rgb(167, 177, 195).argb,
    outline = Color.rgb(54, 64, 84).argb,
    outlineVariant = Color.rgb(35, 41, 54).argb,
    background = Color.rgb(3, 4, 6).argb,
    onBackground = Color.rgb(245, 247, 250).argb,
    error = Color.rgb(242, 125, 114).argb,
    onError = Color.rgb(3, 4, 6).argb,
    errorContainer = Color.rgb(50, 26, 24).argb,
    onErrorContainer = Color.rgb(242, 125, 114).argb
)

class FocusTileService : Material3TileService(
    allowDynamicTheme = false,
    defaultColorScheme = FlowstateWatchTileColorScheme
) {

    override suspend fun MaterialScope.tileResponse(
        requestParams: RequestBuilders.TileRequest
    ): Tile {
        val snapshot = withContext(Dispatchers.Main.immediate) {
            val repo = WatchProgressRepository.getInstance(applicationContext)
            handleActionIfPresent(repo, requestParams.currentState.lastClickableId)
            repo.syncWatchTick()
            repo.uiState.value.snapshot
        }

        val openAppClickable = clickable(
            id = "open_app",
            action = launchAction(
                ComponentName(packageName, WearMainActivity::class.java.name)
            )
        )

        val endClockText = if (snapshot.isRunning && !snapshot.isPaused && snapshot.stintEndTimeMillis > 0L) {
            try {
                DateFormat.getTimeFormat(applicationContext).format(Date(snapshot.stintEndTimeMillis))
            } catch (_: Exception) {
                ""
            }
        } else {
            ""
        }

        val freshnessMs = if (snapshot.isRunning && !snapshot.isPaused) 60_000L else 900_000L

        return Tile.Builder()
            .setResourcesVersion("1")
            .setFreshnessIntervalMillis(freshnessMs)
            .setTileTimeline(
                Timeline.fromLayoutElement(
                    buildFocusTileLayout(
                        snapshot = snapshot,
                        endClockText = endClockText,
                        openAppClickable = openAppClickable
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
            ACTION_START_15 -> repo.startFocusSession(15)
            ACTION_START_25 -> repo.startFocusSession(25)
            ACTION_START_45 -> repo.startFocusSession(45)
            ACTION_PAUSE -> repo.pauseFocusSession()
            ACTION_RESUME -> repo.resumeFocusSession()
            ACTION_STOP -> repo.stopFocusSession()
            ACTION_SYNC -> repo.requestSyncFromPhone()
        }
    }

    private fun MaterialScope.buildFocusTileLayout(
        snapshot: WatchSnapshot,
        endClockText: String,
        openAppClickable: Clickable
    ): LayoutElementBuilders.LayoutElement {
        return if (snapshot.isRunning) {
            val minsLeft = ((snapshot.remainingSeconds + 59) / 60).coerceAtLeast(1)
            val statusTitle = if (snapshot.isPaused) "PAUSED" else snapshot.modeTitle.uppercase()
            val subtitle = if (!snapshot.isPaused && endClockText.isNotBlank()) {
                "Ends $endClockText"
            } else {
                "${snapshot.todayFocusedMinutes}m today"
            }

            primaryLayout(
                titleSlot = {
                    text(
                        statusTitle.layoutString,
                        typography = Typography.LABEL_LARGE,
                        color = if (snapshot.isPaused) colorScheme.tertiary else colorScheme.primary,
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
                                        "${minsLeft}m left".layoutString,
                                        typography = Typography.DISPLAY_SMALL,
                                        color = colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                },
                                content = {
                                    text(
                                        subtitle.layoutString,
                                        typography = Typography.BODY_SMALL,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            )
                        )
                        .addContent(
                            buttonGroup(width = expand()) {
                                buttonGroupItem {
                                    textButton(
                                        onClick = clickable(
                                            id = if (snapshot.isPaused) ACTION_RESUME else ACTION_PAUSE,
                                            action = loadAction()
                                        ),
                                        colors = if (snapshot.isPaused) {
                                            ButtonColors(
                                                containerColor = colorScheme.primary,
                                                labelColor = colorScheme.onPrimary
                                            )
                                        } else {
                                            ButtonColors(
                                                containerColor = colorScheme.tertiaryContainer,
                                                labelColor = colorScheme.onTertiaryContainer
                                            )
                                        },
                                        width = weight(1f),
                                        labelContent = {
                                            text(
                                                (if (snapshot.isPaused) "Resume" else "Pause").layoutString,
                                                typography = Typography.LABEL_MEDIUM,
                                                maxLines = 1
                                            )
                                        }
                                    )
                                }
                                buttonGroupItem {
                                    textButton(
                                        onClick = clickable(
                                            id = ACTION_STOP,
                                            action = loadAction()
                                        ),
                                        colors = ButtonColors(
                                            containerColor = colorScheme.errorContainer,
                                            labelColor = colorScheme.onErrorContainer
                                        ),
                                        width = weight(1f),
                                        labelContent = {
                                            text(
                                                "Stop".layoutString,
                                                typography = Typography.LABEL_MEDIUM,
                                                maxLines = 1
                                            )
                                        }
                                    )
                                }
                            }
                        )
                        .build()
                },
                bottomSlot = {
                    textEdgeButton(
                        onClick = openAppClickable,
                        colors = ButtonColors(
                            containerColor = colorScheme.surfaceContainer,
                            labelColor = colorScheme.onSurface
                        ),
                        labelContent = {
                            text("Open Dial".layoutString, typography = Typography.LABEL_MEDIUM, maxLines = 1)
                        }
                    )
                }
            )
        } else {
            val summaryText = if (snapshot.isDailyGoalMet) {
                "Goal Met • ${snapshot.todayFocusedMinutes}m"
            } else {
                "Today ${snapshot.todayFocusedMinutes}/${snapshot.dailyFocusGoalMinutes}m"
            }
            val streakPtsText = "${snapshot.streakDays}d streak • ${snapshot.careerPoints} PTS"

            primaryLayout(
                titleSlot = {
                    text(
                        "FLOWSTATE".layoutString,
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
                                        summaryText.layoutString,
                                        typography = Typography.TITLE_MEDIUM,
                                        color = colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                },
                                content = {
                                    text(
                                        streakPtsText.layoutString,
                                        typography = Typography.BODY_SMALL,
                                        color = colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            )
                        )
                        .addContent(
                            buttonGroup(width = expand()) {
                                buttonGroupItem {
                                    textButton(
                                        onClick = clickable(id = ACTION_START_15, action = loadAction()),
                                        colors = ButtonColors(
                                            containerColor = colorScheme.surfaceContainer,
                                            labelColor = colorScheme.onSurface
                                        ),
                                        width = weight(1f),
                                        labelContent = {
                                            text("15m".layoutString, typography = Typography.LABEL_LARGE, maxLines = 1)
                                        }
                                    )
                                }
                                buttonGroupItem {
                                    textButton(
                                        onClick = clickable(id = ACTION_START_25, action = loadAction()),
                                        colors = ButtonColors(
                                            containerColor = colorScheme.primary,
                                            labelColor = colorScheme.onPrimary
                                        ),
                                        width = weight(1f),
                                        labelContent = {
                                            text("25m".layoutString, typography = Typography.LABEL_LARGE, maxLines = 1)
                                        }
                                    )
                                }
                                buttonGroupItem {
                                    textButton(
                                        onClick = clickable(id = ACTION_START_45, action = loadAction()),
                                        colors = ButtonColors(
                                            containerColor = colorScheme.surfaceContainer,
                                            labelColor = colorScheme.onSurface
                                        ),
                                        width = weight(1f),
                                        labelContent = {
                                            text("45m".layoutString, typography = Typography.LABEL_LARGE, maxLines = 1)
                                        }
                                    )
                                }
                            }
                        )
                        .build()
                },
                bottomSlot = {
                    textEdgeButton(
                        onClick = openAppClickable,
                        colors = ButtonColors(
                            containerColor = colorScheme.surfaceContainer,
                            labelColor = colorScheme.onSurface
                        ),
                        labelContent = {
                            text("Open App".layoutString, typography = Typography.LABEL_MEDIUM, maxLines = 1)
                        }
                    )
                }
            )
        }
    }

    companion object {
        const val ACTION_START_15 = "start_15"
        const val ACTION_START_25 = "start_25"
        const val ACTION_START_45 = "start_45"
        const val ACTION_PAUSE = "pause_focus"
        const val ACTION_RESUME = "resume_focus"
        const val ACTION_STOP = "stop_focus"
        const val ACTION_SYNC = "sync_focus"
    }
}
