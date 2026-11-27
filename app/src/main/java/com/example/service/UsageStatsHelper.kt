package com.example.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.util.Log
import com.example.model.AppItem
import com.example.model.AppScreenTimeDailyEntry
import com.example.model.DailyDeviceScreenTimeEntry
import com.example.model.DistractingAppDailyUsage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class UsageStatsHelper(private val context: Context) {

    fun getUsageStatsForToday(): Map<String, Long> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1) {
            return emptyMap()
        }

        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return emptyMap()

            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startTime = calendar.timeInMillis
            val endTime = System.currentTimeMillis()

            val stats: List<UsageStats>? = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startTime,
                endTime
            )

            if (stats.isNullOrEmpty()) {
                return emptyMap()
            }

            val usageMap = mutableMapOf<String, Long>()
            for (usage in stats) {
                val totalTimeInForeground = usage.totalTimeInForeground
                if (totalTimeInForeground > 0) {
                    val current = usageMap[usage.packageName] ?: 0L
                    usageMap[usage.packageName] = current + totalTimeInForeground
                }
            }
            usageMap
        } catch (e: Exception) {
            Log.e("UsageStatsHelper", "Failed to query system usage stats", e)
            emptyMap()
        }
    }

    fun getMultiDayDistractingUsage(
        distractingAppsByPackage: Map<String, AppItem>,
        days: Int = 7
    ): List<DistractingAppDailyUsage> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1 || distractingAppsByPackage.isEmpty()) {
            return emptyList()
        }

        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return emptyList()

            val now = System.currentTimeMillis()
            val dateKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val results = mutableListOf<DistractingAppDailyUsage>()

            for (dayOffset in 0 until days) {
                val dayCal = Calendar.getInstance().apply {
                    timeInMillis = now
                    add(Calendar.DAY_OF_YEAR, -dayOffset)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val dayStart = dayCal.timeInMillis
                val dayEnd = if (dayOffset == 0) now else (dayStart + 24L * 60L * 60L * 1000L - 1L)
                val dateKey = dateKeyFmt.format(Date(dayStart))

                val openCounts = mutableMapOf<String, Int>()
                val activeForegroundStart = mutableMapOf<String, Long>()
                val eventDurationMs = mutableMapOf<String, Long>()

                val events = usageStatsManager.queryEvents(dayStart, dayEnd)
                if (events != null) {
                    val event = UsageEvents.Event()
                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        val pkg = event.packageName ?: continue
                        if (!distractingAppsByPackage.containsKey(pkg)) continue

                        val isForegroundEvent = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                            @Suppress("DEPRECATION")
                            (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
                        val isBackgroundEvent = event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                            @Suppress("DEPRECATION")
                            (event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND)

                        if (isForegroundEvent) {
                            openCounts[pkg] = (openCounts[pkg] ?: 0) + 1
                            activeForegroundStart[pkg] = event.timeStamp
                        } else if (isBackgroundEvent) {
                            val startedAt = activeForegroundStart.remove(pkg)
                            if (startedAt != null && event.timeStamp > startedAt) {
                                eventDurationMs[pkg] = (eventDurationMs[pkg] ?: 0L) + (event.timeStamp - startedAt)
                            }
                        }
                    }
                    // Close any session still open at dayEnd
                    for ((pkg, startedAt) in activeForegroundStart) {
                        if (dayEnd > startedAt) {
                            eventDurationMs[pkg] = (eventDurationMs[pkg] ?: 0L) + (dayEnd - startedAt)
                        }
                    }
                }

                // Fallback to daily summary foreground time for packages with opens or stats
                val dailyStats = usageStatsManager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    dayStart,
                    dayEnd
                ).orEmpty()
                val dailyTotalMs = mutableMapOf<String, Long>()
                for (stat in dailyStats) {
                    if (distractingAppsByPackage.containsKey(stat.packageName) && stat.totalTimeInForeground > 0L) {
                        dailyTotalMs[stat.packageName] =
                            (dailyTotalMs[stat.packageName] ?: 0L) + stat.totalTimeInForeground
                    }
                }

                val packagesForDay = (openCounts.keys + dailyTotalMs.keys).toSet()
                for (pkg in packagesForDay) {
                    val app = distractingAppsByPackage[pkg] ?: continue
                    val opens = openCounts[pkg] ?: 0
                    val durationMs = maxOf(eventDurationMs[pkg] ?: 0L, dailyTotalMs[pkg] ?: 0L)
                    val durationSeconds = (durationMs / 1000L).toInt().coerceAtLeast(0)
                    if (opens > 0 || durationSeconds > 0) {
                        results.add(
                            DistractingAppDailyUsage(
                                id = "SYS_${dateKey}_$pkg",
                                dateKey = dateKey,
                                timestampMillis = dayStart,
                                packageName = pkg,
                                appName = app.appName,
                                categoryLabel = app.category.displayName,
                                openCount = if (opens > 0) opens else 1,
                                usageSeconds = durationSeconds
                            )
                        )
                    }
                }
            }
            results
        } catch (e: Exception) {
            Log.e("UsageStatsHelper", "Failed to query multi-day distracting usage", e)
            emptyList()
        }
    }

    fun getMultiDayTotalScreenTime(
        trackedPackages: Set<String>,
        days: Int = 14,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DailyDeviceScreenTimeEntry> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1) {
            return emptyList()
        }

        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return emptyList()

            val dateKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val results = mutableListOf<DailyDeviceScreenTimeEntry>()

            for (dayOffset in 0 until days) {
                val dayCal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    add(Calendar.DAY_OF_YEAR, -dayOffset)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val dayStart = dayCal.timeInMillis
                val dayEnd = if (dayOffset == 0) nowMillis else (dayStart + 24L * 60L * 60L * 1000L - 1L)
                val dateKey = dateKeyFmt.format(Date(dayStart))

                val dailyStats = usageStatsManager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    dayStart,
                    dayEnd
                ).orEmpty()

                val totalMs = if (trackedPackages.isNotEmpty()) {
                    dailyStats
                        .filter { stat ->
                            stat.totalTimeInForeground > 0L &&
                                trackedPackages.contains(stat.packageName) &&
                                stat.lastTimeStamp >= dayStart &&
                                stat.firstTimeStamp <= dayEnd
                        }
                        .sumOf { it.totalTimeInForeground }
                } else {
                    dailyStats
                        .filter { stat ->
                            stat.totalTimeInForeground > 0L &&
                                stat.lastTimeStamp >= dayStart &&
                                stat.firstTimeStamp <= dayEnd
                        }
                        .sumOf { it.totalTimeInForeground }
                }

                val totalSecs = (totalMs / 1000L).toInt().coerceAtLeast(0)
                if (totalSecs > 0) {
                    results.add(
                        DailyDeviceScreenTimeEntry(
                            dateKey = dateKey,
                            timestampMillis = dayStart,
                            totalScreenTimeSeconds = totalSecs
                        )
                    )
                }
            }
            results
        } catch (e: Exception) {
            Log.e("UsageStatsHelper", "Failed to query multi-day total screen time", e)
            emptyList()
        }
    }

    fun getMultiDayAllAppUsage(
        appsByPackage: Map<String, AppItem>,
        days: Int = 14,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AppScreenTimeDailyEntry> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1 || appsByPackage.isEmpty()) {
            return emptyList()
        }

        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return emptyList()

            val dateKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val results = mutableListOf<AppScreenTimeDailyEntry>()

            for (dayOffset in 0 until days) {
                val dayCal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    add(Calendar.DAY_OF_YEAR, -dayOffset)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val dayStart = dayCal.timeInMillis
                val dayEnd = if (dayOffset == 0) nowMillis else (dayStart + 24L * 60L * 60L * 1000L - 1L)
                val dateKey = dateKeyFmt.format(Date(dayStart))

                val openCounts = mutableMapOf<String, Int>()
                val activeForegroundStart = mutableMapOf<String, Long>()
                val eventDurationMs = mutableMapOf<String, Long>()

                val events = usageStatsManager.queryEvents(dayStart, dayEnd)
                if (events != null) {
                    val event = UsageEvents.Event()
                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        val pkg = event.packageName ?: continue
                        if (!appsByPackage.containsKey(pkg)) continue

                        val isForegroundEvent = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                            @Suppress("DEPRECATION")
                            (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
                        val isBackgroundEvent = event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                            @Suppress("DEPRECATION")
                            (event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND)

                        if (isForegroundEvent) {
                            openCounts[pkg] = (openCounts[pkg] ?: 0) + 1
                            activeForegroundStart[pkg] = event.timeStamp
                        } else if (isBackgroundEvent) {
                            val startedAt = activeForegroundStart.remove(pkg)
                            if (startedAt != null && event.timeStamp > startedAt) {
                                eventDurationMs[pkg] = (eventDurationMs[pkg] ?: 0L) + (event.timeStamp - startedAt)
                            }
                        }
                    }
                    for ((pkg, startedAt) in activeForegroundStart) {
                        if (dayEnd > startedAt) {
                            eventDurationMs[pkg] = (eventDurationMs[pkg] ?: 0L) + (dayEnd - startedAt)
                        }
                    }
                }

                val dailyStats = usageStatsManager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    dayStart,
                    dayEnd
                ).orEmpty()
                val dailyTotalMs = mutableMapOf<String, Long>()
                for (stat in dailyStats) {
                    if (appsByPackage.containsKey(stat.packageName) &&
                        stat.totalTimeInForeground > 0L &&
                        stat.lastTimeStamp >= dayStart &&
                        stat.firstTimeStamp <= dayEnd
                    ) {
                        dailyTotalMs[stat.packageName] =
                            (dailyTotalMs[stat.packageName] ?: 0L) + stat.totalTimeInForeground
                    }
                }

                val packagesForDay = (openCounts.keys + dailyTotalMs.keys).toSet()
                for (pkg in packagesForDay) {
                    val app = appsByPackage[pkg] ?: continue
                    val opens = openCounts[pkg] ?: 0
                    val durationMs = maxOf(eventDurationMs[pkg] ?: 0L, dailyTotalMs[pkg] ?: 0L)
                    val durationSeconds = (durationMs / 1000L).toInt().coerceAtLeast(0)
                    if (opens > 0 || durationSeconds > 0) {
                        results.add(
                            AppScreenTimeDailyEntry(
                                dateKey = dateKey,
                                timestampMillis = dayStart,
                                packageName = pkg,
                                appName = app.appName,
                                category = app.category,
                                usageSeconds = durationSeconds,
                                openCount = if (opens > 0) opens else 1
                            )
                        )
                    }
                }
            }
            results
        } catch (e: Exception) {
            Log.e("UsageStatsHelper", "Failed to query multi-day all-app usage", e)
            emptyList()
        }
    }

    fun getCurrentForegroundPackage(lookbackMs: Long = 10 * 60_000L): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1) return null
        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return null
            val end = System.currentTimeMillis()
            val start = (end - lookbackMs).coerceAtLeast(0L)
            val events = usageStatsManager.queryEvents(start, end) ?: return null
            val event = UsageEvents.Event()
            var latestForegroundPkg: String? = null
            var latestForegroundTime = 0L
            val pausedTimes = mutableMapOf<String, Long>()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                val isForeground = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    @Suppress("DEPRECATION")
                    (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
                val isBackground = event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                    @Suppress("DEPRECATION")
                    (event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND)
                if (isForeground && event.timeStamp >= latestForegroundTime) {
                    latestForegroundTime = event.timeStamp
                    latestForegroundPkg = pkg
                } else if (isBackground) {
                    val prev = pausedTimes[pkg] ?: 0L
                    if (event.timeStamp > prev) pausedTimes[pkg] = event.timeStamp
                }
            }
            if (latestForegroundPkg != null) {
                val lastPaused = pausedTimes[latestForegroundPkg] ?: 0L
                if (lastPaused <= latestForegroundTime) latestForegroundPkg else null
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
