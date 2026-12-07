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

import java.util.TimeZone

internal data class UsageEventRecord(
    val packageName: String,
    val eventType: Int,
    val timeStamp: Long
)

internal data class UsageStatBucketRecord(
    val packageName: String,
    val firstTimeStamp: Long,
    val lastTimeStamp: Long,
    val lastTimeUsed: Long,
    val totalTimeInForeground: Long
)

internal data class AggregatedWindowUsage(
    val durationMsByPackage: Map<String, Long>,
    val openCountByPackage: Map<String, Int>,
    val hasAnyEvents: Boolean
)

class UsageStatsHelper(private val context: Context) {

    fun getUsageStatsForToday(nowMillis: Long = System.currentTimeMillis()): Map<String, Long> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1) {
            return emptyMap()
        }

        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return emptyMap()

            val (dayStart, dayEnd) = localDayBounds(nowMillis)
            if (dayEnd <= dayStart) return emptyMap()

            val eventRecords = readUsageEvents(usageStatsManager, dayStart, dayEnd)
            val aggregated = aggregateWindowUsageFromEvents(
                events = eventRecords,
                windowStart = dayStart,
                windowEnd = dayEnd
            )
            if (aggregated.hasAnyEvents || aggregated.durationMsByPackage.isNotEmpty()) {
                return aggregated.durationMsByPackage
            }

            val stats: List<UsageStats>? = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                dayStart,
                dayEnd
            )
            if (stats.isNullOrEmpty()) {
                return emptyMap()
            }
            filterDailyStatsFallback(
                stats = stats.map { it.toBucketRecord() },
                windowStart = dayStart,
                windowEnd = dayEnd
            )
        } catch (e: Exception) {
            Log.e("UsageStatsHelper", "Failed to query system usage stats", e)
            emptyMap()
        }
    }

    fun getMultiDayDistractingUsage(
        distractingAppsByPackage: Map<String, AppItem>,
        days: Int = 7,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DistractingAppDailyUsage> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1 || distractingAppsByPackage.isEmpty()) {
            return emptyList()
        }

        return try {
            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return emptyList()

            val dateKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val results = mutableListOf<DistractingAppDailyUsage>()
            val filterPkgs = distractingAppsByPackage.keys

            for (dayOffset in 0 until days) {
                val (dayStart, dayEnd) = localDayBoundsForOffset(nowMillis, dayOffset)
                val dateKey = dateKeyFmt.format(Date(dayStart))

                val eventRecords = readUsageEvents(usageStatsManager, dayStart, dayEnd)
                val aggregated = aggregateWindowUsageFromEvents(
                    events = eventRecords,
                    windowStart = dayStart,
                    windowEnd = dayEnd,
                    packageFilter = filterPkgs
                )
                val durationByPkg = if (aggregated.hasAnyEvents) {
                    aggregated.durationMsByPackage
                } else {
                    val dailyStats = usageStatsManager.queryUsageStats(
                        UsageStatsManager.INTERVAL_DAILY,
                        dayStart,
                        dayEnd
                    ).orEmpty()
                    filterDailyStatsFallback(
                        stats = dailyStats.map { it.toBucketRecord() },
                        windowStart = dayStart,
                        windowEnd = dayEnd,
                        packageFilter = filterPkgs
                    )
                }

                val packagesForDay = (aggregated.openCountByPackage.keys + durationByPkg.keys).toSet()
                for (pkg in packagesForDay) {
                    val app = distractingAppsByPackage[pkg] ?: continue
                    val opens = aggregated.openCountByPackage[pkg] ?: 0
                    val durationMs = durationByPkg[pkg] ?: 0L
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
            val filterPkgs = trackedPackages.takeIf { it.isNotEmpty() }

            for (dayOffset in 0 until days) {
                val (dayStart, dayEnd) = localDayBoundsForOffset(nowMillis, dayOffset)
                val dateKey = dateKeyFmt.format(Date(dayStart))

                val eventRecords = readUsageEvents(usageStatsManager, dayStart, dayEnd)
                val aggregated = aggregateWindowUsageFromEvents(
                    events = eventRecords,
                    windowStart = dayStart,
                    windowEnd = dayEnd,
                    packageFilter = filterPkgs
                )
                val totalMs = if (aggregated.hasAnyEvents) {
                    aggregated.durationMsByPackage.values.sum()
                } else {
                    val dailyStats = usageStatsManager.queryUsageStats(
                        UsageStatsManager.INTERVAL_DAILY,
                        dayStart,
                        dayEnd
                    ).orEmpty()
                    filterDailyStatsFallback(
                        stats = dailyStats.map { it.toBucketRecord() },
                        windowStart = dayStart,
                        windowEnd = dayEnd,
                        packageFilter = filterPkgs
                    ).values.sum()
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
            val filterPkgs = appsByPackage.keys

            for (dayOffset in 0 until days) {
                val (dayStart, dayEnd) = localDayBoundsForOffset(nowMillis, dayOffset)
                val dateKey = dateKeyFmt.format(Date(dayStart))

                val eventRecords = readUsageEvents(usageStatsManager, dayStart, dayEnd)
                val aggregated = aggregateWindowUsageFromEvents(
                    events = eventRecords,
                    windowStart = dayStart,
                    windowEnd = dayEnd,
                    packageFilter = filterPkgs
                )
                val durationByPkg = if (aggregated.hasAnyEvents) {
                    aggregated.durationMsByPackage
                } else {
                    val dailyStats = usageStatsManager.queryUsageStats(
                        UsageStatsManager.INTERVAL_DAILY,
                        dayStart,
                        dayEnd
                    ).orEmpty()
                    filterDailyStatsFallback(
                        stats = dailyStats.map { it.toBucketRecord() },
                        windowStart = dayStart,
                        windowEnd = dayEnd,
                        packageFilter = filterPkgs
                    )
                }

                val packagesForDay = (aggregated.openCountByPackage.keys + durationByPkg.keys).toSet()
                for (pkg in packagesForDay) {
                    val app = appsByPackage[pkg] ?: continue
                    val opens = aggregated.openCountByPackage[pkg] ?: 0
                    val durationMs = durationByPkg[pkg] ?: 0L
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

    private fun readUsageEvents(
        usageStatsManager: UsageStatsManager,
        windowStart: Long,
        windowEnd: Long
    ): List<UsageEventRecord> {
        val events = usageStatsManager.queryEvents(windowStart, windowEnd) ?: return emptyList()
        val list = mutableListOf<UsageEventRecord>()
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            list.add(
                UsageEventRecord(
                    packageName = pkg,
                    eventType = event.eventType,
                    timeStamp = event.timeStamp
                )
            )
        }
        return list
    }

    private fun UsageStats.toBucketRecord(): UsageStatBucketRecord {
        return UsageStatBucketRecord(
            packageName = packageName.orEmpty(),
            firstTimeStamp = firstTimeStamp,
            lastTimeStamp = lastTimeStamp,
            lastTimeUsed = lastTimeUsed,
            totalTimeInForeground = totalTimeInForeground
        )
    }

    companion object {
        private const val EVENT_SCREEN_NON_INTERACTIVE = 16
        private const val EVENT_DEVICE_SHUTDOWN = 26
        private const val BUCKET_START_JITTER_MS = 60_000L

        internal fun localDayBounds(
            nowMillis: Long,
            timeZone: TimeZone = TimeZone.getDefault()
        ): Pair<Long, Long> {
            val calendar = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return calendar.timeInMillis to nowMillis
        }

        internal fun localDayBoundsForOffset(
            nowMillis: Long,
            dayOffset: Int,
            timeZone: TimeZone = TimeZone.getDefault()
        ): Pair<Long, Long> {
            val dayCal = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -dayOffset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dayStart = dayCal.timeInMillis
            val dayEnd = if (dayOffset == 0) {
                nowMillis
            } else {
                val nextDayCal = Calendar.getInstance(timeZone).apply {
                    timeInMillis = dayStart
                    add(Calendar.DAY_OF_YEAR, 1)
                }
                nextDayCal.timeInMillis - 1L
            }
            return dayStart to dayEnd
        }

        internal fun aggregateWindowUsageFromEvents(
            events: Iterable<UsageEventRecord>,
            windowStart: Long,
            windowEnd: Long,
            packageFilter: Set<String>? = null
        ): AggregatedWindowUsage {
            if (windowEnd <= windowStart) {
                return AggregatedWindowUsage(emptyMap(), emptyMap(), hasAnyEvents = false)
            }

            val openCounts = mutableMapOf<String, Int>()
            val activeDepth = mutableMapOf<String, Int>()
            val activeStart = mutableMapOf<String, Long>()
            val durations = mutableMapOf<String, Long>()
            var hasAnyEvents = false

            for (event in events) {
                val ts = event.timeStamp
                if (ts < windowStart || ts > windowEnd) continue
                hasAnyEvents = true

                if (event.eventType == EVENT_SCREEN_NON_INTERACTIVE ||
                    event.eventType == EVENT_DEVICE_SHUTDOWN
                ) {
                    for ((openPkg, startedAt) in activeStart) {
                        if (ts > startedAt) {
                            durations[openPkg] = (durations[openPkg] ?: 0L) + (ts - startedAt)
                        }
                    }
                    activeStart.clear()
                    activeDepth.clear()
                    continue
                }

                val pkg = event.packageName
                if (pkg.isBlank()) continue
                if (packageFilter != null && pkg !in packageFilter) continue

                val isForegroundEvent = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    @Suppress("DEPRECATION")
                    (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
                val isBackgroundEvent = event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                    @Suppress("DEPRECATION")
                    (event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND)

                if (isForegroundEvent) {
                    openCounts[pkg] = (openCounts[pkg] ?: 0) + 1
                    val prevDepth = activeDepth[pkg] ?: 0
                    activeDepth[pkg] = prevDepth + 1
                    if (prevDepth == 0) {
                        activeStart[pkg] = ts
                    }
                } else if (isBackgroundEvent) {
                    val depth = activeDepth[pkg] ?: 0
                    if (depth > 1) {
                        activeDepth[pkg] = depth - 1
                    } else {
                        activeDepth.remove(pkg)
                        val startedAt = activeStart.remove(pkg)
                        if (startedAt != null && ts > startedAt) {
                            durations[pkg] = (durations[pkg] ?: 0L) + (ts - startedAt)
                        }
                    }
                }
            }

            for ((pkg, startedAt) in activeStart) {
                if (windowEnd > startedAt) {
                    durations[pkg] = (durations[pkg] ?: 0L) + (windowEnd - startedAt)
                }
            }

            return AggregatedWindowUsage(
                durationMsByPackage = durations,
                openCountByPackage = openCounts,
                hasAnyEvents = hasAnyEvents
            )
        }

        internal fun filterDailyStatsFallback(
            stats: Iterable<UsageStatBucketRecord>,
            windowStart: Long,
            windowEnd: Long,
            packageFilter: Set<String>? = null
        ): Map<String, Long> {
            val maxPossibleMs = (windowEnd - windowStart).coerceAtLeast(0L)
            if (maxPossibleMs == 0L) return emptyMap()

            val minFirstTimestamp = windowStart - BUCKET_START_JITTER_MS
            val usageMap = mutableMapOf<String, Long>()
            for (stat in stats) {
                val pkg = stat.packageName
                if (pkg.isBlank()) continue
                if (packageFilter != null && pkg !in packageFilter) continue
                if (stat.totalTimeInForeground <= 0L) continue

                val validStart = stat.firstTimeStamp >= minFirstTimestamp && stat.firstTimeStamp <= windowEnd
                val effectiveLastUsed = if (stat.lastTimeUsed > 0L) stat.lastTimeUsed else stat.lastTimeStamp
                val validEnd = stat.lastTimeStamp >= windowStart && effectiveLastUsed >= windowStart
                if (!validStart || !validEnd) continue

                val nextTotal = ((usageMap[pkg] ?: 0L) + stat.totalTimeInForeground)
                    .coerceAtMost(maxPossibleMs)
                usageMap[pkg] = nextTotal
            }
            return usageMap
        }
    }
}
