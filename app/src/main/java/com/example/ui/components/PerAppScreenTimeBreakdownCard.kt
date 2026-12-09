package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppCategory
import com.example.model.AppItem
import com.example.model.AppScreenTimeDailyEntry
import com.example.model.AppUnlockReasonLog
import com.example.model.DistractingAppDailyUsage
import com.example.model.PerAppBreakdownPeriod
import com.example.model.PerAppScreenTimeBreakdownItem
import com.example.model.computePerAppScreenTimeBreakdown
import com.example.model.formatSummaryMinutes
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoDim
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.PrecisionMono

@Composable
fun PerAppScreenTimeBreakdownCard(
    allAppDailyUsage: List<AppScreenTimeDailyEntry>,
    apps: List<AppItem>,
    selectedDateKey: String,
    onToggleAppBlocked: (String) -> Unit,
    distractingAppsForSelectedDate: List<DistractingAppDailyUsage> = emptyList(),
    unlockReasonsByPkg: Map<String, List<AppUnlockReasonLog>> = emptyMap(),
    totalOpensForSelectedDate: Int = 0,
    modifier: Modifier = Modifier
) {
    var period by remember { mutableStateOf(PerAppBreakdownPeriod.DAY) }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedPkg by remember { mutableStateOf<String?>(null) }
    var showAllApps by remember { mutableStateOf(false) }

    val distractingByPkg = remember(distractingAppsForSelectedDate) {
        distractingAppsForSelectedDate.associateBy { it.packageName }
    }

    val breakdown = remember(
        allAppDailyUsage,
        apps,
        selectedDateKey,
        period,
        selectedCategory,
        searchQuery
    ) {
        computePerAppScreenTimeBreakdown(
            allAppDailyEntries = allAppDailyUsage,
            apps = apps,
            selectedDateKey = selectedDateKey,
            period = period,
            categoryFilter = selectedCategory,
            searchQuery = searchQuery
        )
    }

    val visibleItems = remember(breakdown.items, showAllApps) {
        if (showAllApps) breakdown.items else breakdown.items.take(5)
    }

    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("per_app_breakdown_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(AccentTealSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = "Per-App Screen Time Breakdown",
                            tint = AccentTeal,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "App Breakdown",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = breakdown.rangeLabel,
                            color = MonoPureWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = AccentTealSoft,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, AccentTeal.copy(alpha = 0.45f))
                ) {
                    val opensSuffix = if (totalOpensForSelectedDate > 0) {
                        " • $totalOpensForSelectedDate ${if (totalOpensForSelectedDate == 1) "OPEN" else "OPENS"}"
                    } else {
                        ""
                    }
                    Text(
                        text = "${breakdown.items.size} APPS • ${formatSummaryMinutes(breakdown.totalUsageSeconds)}$opensSuffix",
                        color = AccentTeal,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("per_app_breakdown_total_badge")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Period Switcher: Selected Day vs 7-Day Week
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MonoSurfaceElevated)
                    .border(0.6.dp, MonoBorderHairline, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PerAppBreakdownPeriod.values().forEach { candidate ->
                    val isSelected = period == candidate
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                period = candidate
                            }
                            .background(
                                color = if (isSelected) com.example.ui.theme.OpalGlassCardElevated else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        0.85.dp,
                                        com.example.ui.theme.OpalActiveBorderBrush,
                                        RoundedCornerShape(10.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .testTag("per_app_period_${candidate.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = candidate.label,
                            color = if (isSelected) MonoPureWhite else MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search Installed App Usage
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Filter apps by name...",
                        color = MonoMuted,
                        fontSize = 13.sp,
                        fontFamily = EditorialSans
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search apps",
                        tint = MonoSilver,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = MonoSilver,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MonoPureWhite,
                    unfocusedTextColor = MonoPureWhite,
                    focusedBorderColor = AccentTeal,
                    unfocusedBorderColor = MonoBorderHairline,
                    focusedContainerColor = MonoSurfaceElevated,
                    unfocusedContainerColor = MonoSurfaceElevated
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("per_app_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CategoryChip(
                    label = "ALL",
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    testTag = "per_app_cat_all"
                )
                AppCategory.values().forEach { category ->
                    CategoryChip(
                        label = category.displayName.uppercase(),
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = if (selectedCategory == category) null else category
                        },
                        testTag = "per_app_cat_${category.name.lowercase()}"
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (breakdown.items.isEmpty()) {
                Surface(
                    color = MonoSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.6.dp, MonoBorderHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_app_breakdown_empty")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = "No app screen time recorded",
                            tint = MonoMuted,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "NO APP USAGE IN THIS WINDOW",
                            color = MonoSilver,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Grant Usage Access or switch between Selected Day and 7-Day Week to inspect installed app usage.",
                            color = MonoMuted,
                            fontSize = 12.sp,
                            fontFamily = EditorialSans,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleItems.forEach { item ->
                        PerAppBreakdownRow(
                            item = item,
                            distractingEntry = distractingByPkg[item.packageName],
                            unlockReasons = unlockReasonsByPkg[item.packageName].orEmpty(),
                            isExpanded = expandedPkg == item.packageName,
                            onToggleExpand = {
                                expandedPkg = if (expandedPkg == item.packageName) null else item.packageName
                            },
                            onToggleShield = { onToggleAppBlocked(item.packageName) }
                        )
                    }
                }

                if (breakdown.items.size > 5) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MonoSurfaceElevated)
                            .border(0.8.dp, MonoBorderHairline, RoundedCornerShape(10.dp))
                            .clickable { showAllApps = !showAllApps }
                            .testTag("per_app_show_all_toggle")
                    ) {
                        Text(
                            text = if (showAllApps) {
                                "SHOW TOP 5"
                            } else {
                                "SHOW ALL ${breakdown.items.size} APPS"
                            },
                            color = MonoPureWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MonoPureWhite else MonoSurfaceElevated)
            .border(
                0.8.dp,
                if (selected) MonoPureWhite else MonoBorderHairline,
                RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            color = if (selected) MonoPureBlack else MonoSilver,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PrecisionMono
        )
    }
}

@Composable
private fun PerAppBreakdownRow(
    item: PerAppScreenTimeBreakdownItem,
    distractingEntry: DistractingAppDailyUsage?,
    unlockReasons: List<AppUnlockReasonLog>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleShield: () -> Unit
) {
    val effectiveOpens = maxOf(item.totalOpens, distractingEntry?.openCount ?: 0)
    val haptics = LocalHapticFeedback.current
    val badgeTint = when {
        item.isBlocked -> AccentTeal
        distractingEntry != null || item.isDistracting -> AccentAmber
        else -> MonoSilver
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MonoSurfaceElevated)
            .border(
                0.8.dp,
                if (isExpanded) AccentTeal.copy(alpha = 0.7f) else MonoBorderHairline,
                RoundedCornerShape(14.dp)
            )
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleExpand()
            }
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag("per_app_row_${item.packageName}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                AppPackageIcon(
                    packageName = item.packageName,
                    appName = item.appName,
                    size = 36.dp,
                    cornerRadius = 11.dp,
                    badgeColor = badgeTint,
                    showStatusDot = item.isBlocked
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.appName,
                        color = MonoPureWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val distractingTag = if (distractingEntry != null && !item.isBlocked) " • Distracting" else ""
                    Text(
                        text = "${item.category.displayName} • $effectiveOpens ${if (effectiveOpens == 1) "open" else "opens"}${if (item.isBlocked) " • Shielded" else distractingTag}",
                        color = if (item.isBlocked) AccentTeal else MonoMuted,
                        fontSize = 11.sp,
                        fontFamily = EditorialSans
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = item.formattedUsageTime,
                    color = MonoPureWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Text(
                    text = "${item.sharePercent}%",
                    color = MonoSilver,
                    fontSize = 9.sp,
                    fontFamily = PrecisionMono,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        if (unlockReasons.isNotEmpty()) {
            Spacer(modifier = Modifier.height(5.dp))
            val reasonSummary = unlockReasons
                .take(2)
                .joinToString(" • ") { "${it.reason} (${it.durationMinutes}m)" }
            Text(
                text = "Unlock: $reasonSummary",
                color = AccentAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = EditorialSans,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MonoSurfaceHighlight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(item.shareFraction.coerceIn(0.04f, 1f))
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (item.isBlocked) {
                            com.example.ui.theme.OpalPrismLinearBrush
                        } else {
                            androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(MonoOffWhite, MonoSilver))
                        }
                    )
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                val maxSeriesSecs = (item.dailySeries.maxOfOrNull { it.usageSeconds } ?: 0).coerceAtLeast(1)

                Text(
                    text = "7-DAY APP TREND",
                    color = MonoMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PrecisionMono,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    item.dailySeries.forEach { dayBar ->
                        val frac = if (dayBar.usageSeconds > 0) {
                            (dayBar.usageSeconds.toFloat() / maxSeriesSecs.toFloat()).coerceIn(0.15f, 1f)
                        } else {
                            0.08f
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height((36f * frac).dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (dayBar.usageSeconds > 0) AccentTeal else MonoSurfaceHighlight)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = dayBar.dayShortLabel,
                                color = MonoMuted,
                                fontSize = 8.sp,
                                fontFamily = PrecisionMono
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (item.isBlocked) AccentTealSoft else MonoPureWhite)
                        .border(
                            0.85.dp,
                            if (item.isBlocked) AccentTeal else MonoBorderStrong,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onToggleShield() }
                        .testTag("per_app_shield_toggle_${item.packageName}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Toggle Shield for ${item.appName}",
                            tint = if (item.isBlocked) AccentTeal else MonoPureBlack,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (item.isBlocked) "SHIELDED • TAP TO ALLOW" else "BLOCK WITH APP SHIELD",
                            color = if (item.isBlocked) AccentTeal else MonoPureBlack,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                    }
                }
            }
        }
    }
}
