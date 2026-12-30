package com.example.ui.tabs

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.compat.OreoCompat
import com.example.compat.SystemPermissionsStatus
import com.example.model.AppCategory
import com.example.model.AppItem
import com.example.model.DEFAULT_DAILY_BREAK_PASSES
import com.example.model.DEFAULT_DAILY_EMERGENCY_OVERRIDES
import com.example.model.DEFAULT_DAILY_SCROLL_PASSES
import com.example.model.FocusProgressState
import com.example.model.ShieldPolicyRules
import com.example.model.ShieldPreset
import com.example.model.YouTubeShortsState
import com.example.ui.components.AppDailyLimitEditorSheet
import com.example.ui.components.AppPackageIcon
import com.example.ui.components.DualAllowanceMetersStrip
import com.example.ui.components.OpalBorderlessHeroHeader
import com.example.ui.components.OpalGlassSurface
import com.example.ui.components.OpalStaggeredReveal
import com.example.ui.components.opalSpringClickable
import com.example.ui.components.rememberAnimatedIntCount
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoDim
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono
import kotlinx.coroutines.delay

private enum class ShieldAppFilter(val label: String) {
    ALL("All"),
    DISTRACTING("Distracting"),
    BLOCKED("Shielded")
}

@Composable
fun ShieldTab(
    apps: List<AppItem>,
    focusProgress: FocusProgressState,
    permissionsStatus: SystemPermissionsStatus,
    onToggleAppBlocked: (String) -> Unit,
    onRefreshUsage: () -> Unit,
    activeShieldPreset: ShieldPreset = ShieldPreset.CUSTOM,
    snoozedApps: Map<String, Long> = emptyMap(),
    snoozedDurations: Map<String, Long> = emptyMap(),
    appUnlockCooldowns: Map<String, Long> = emptyMap(),
    appDailyUnlockCounts: Map<String, Int> = emptyMap(),
    onApplyShieldPreset: (ShieldPreset) -> Unit = {},
    onSetAppDailyLimit: (String, Int) -> Unit = { _, _ -> },
    onRelockAppNow: (String) -> Unit = {},
    youtubeShortsState: YouTubeShortsState = YouTubeShortsState(),
    onToggleYouTubeShortsShield: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(ShieldAppFilter.ALL) }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    var editingLimitApp by remember { mutableStateOf<AppItem?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val animatedResistedToday = rememberAnimatedIntCount(
        target = focusProgress.temptationsResistedToday,
        label = "shield_resisted_today"
    )
    val animatedResistedLifetime = rememberAnimatedIntCount(
        target = focusProgress.lifetimeTemptationsResisted,
        label = "shield_resisted_lifetime"
    )
    val animatedShieldsTriggered = rememberAnimatedIntCount(
        target = focusProgress.shieldsTriggeredToday,
        label = "shield_triggers_today"
    )

    LaunchedEffect(snoozedApps, appUnlockCooldowns, youtubeShortsState.unlockExpiryMillis) {
        nowMillis = System.currentTimeMillis()
        while (snoozedApps.isNotEmpty() ||
            appUnlockCooldowns.isNotEmpty() ||
            youtubeShortsState.isUnlockedAt(nowMillis)
        ) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val activeUnlocks = remember(snoozedApps, nowMillis, apps) {
        snoozedApps.entries
            .mapNotNull { (pkg, expiresAt) ->
                val rem = (expiresAt - nowMillis).coerceAtLeast(0L)
                if (rem <= 0L) null else Triple(pkg, apps.firstOrNull { it.packageName == pkg }?.appName ?: pkg, rem)
            }
            .sortedBy { it.third }
    }

    val activeCooldowns = remember(appUnlockCooldowns, snoozedApps, nowMillis, apps) {
        appUnlockCooldowns.entries
            .mapNotNull { (pkg, untilMs) ->
                if (pkg in snoozedApps && (snoozedApps[pkg] ?: 0L) > nowMillis) return@mapNotNull null
                val rem = (untilMs - nowMillis).coerceAtLeast(0L)
                if (rem <= 0L) null else Triple(pkg, apps.firstOrNull { it.packageName == pkg }?.appName ?: pkg, rem)
            }
            .sortedBy { it.third }
    }

    val categoryCounts = remember(apps) {
        AppCategory.values().mapNotNull { category ->
            val count = apps.count { it.category == category }
            if (count > 0) category to count else null
        }
    }

    val filteredApps = remember(apps, searchQuery, selectedFilter, selectedCategory) {
        apps.filter { app ->
            val matchesFilter = when (selectedFilter) {
                ShieldAppFilter.ALL -> true
                ShieldAppFilter.DISTRACTING -> app.isDistracting
                ShieldAppFilter.BLOCKED -> app.isBlocked
            }
            val matchesCategory = selectedCategory == null || app.category == selectedCategory
            val matchesQuery = searchQuery.isBlank() ||
                app.appName.contains(searchQuery.trim(), ignoreCase = true) ||
                app.packageName.contains(searchQuery.trim(), ignoreCase = true)
            matchesFilter && matchesCategory && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("shield_tab"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OpalStaggeredReveal(index = 0) {
            OpalBorderlessHeroHeader(
                eyebrow = "APP SHIELD",
                title = "Protected Apps & Limits",
                trailing = {
                    OpalGlassSurface(
                        shape = RoundedCornerShape(12.dp),
                        elevated = true,
                        modifier = Modifier
                            .height(48.dp)
                            .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                                onRefreshUsage()
                            }
                            .testTag("shield_sync_usage_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sync Installed Apps & Usage",
                                tint = AccentTeal,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Sync",
                                color = MonoPureWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = EditorialSans
                            )
                        }
                    }
                }
            )
        }

        // System Permissions Setup Card for Real Usage, Live Shield & WhatsApp Auto-Unlock
        if (!permissionsStatus.isFullyConfigured || !permissionsStatus.hasNotificationListenerPermission) {
            OpalStaggeredReveal(index = 1) {
                OpalGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    elevated = true,
                    borderColor = AccentAmber,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shield_permissions_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AccentAmberSoft)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = "Permissions Needed",
                                    tint = AccentAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Permissions Needed",
                                color = AccentAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = EditorialSans
                            )
                        }

                        Text(
                            text = "Installed apps are read directly from your phone. Grant these permissions to enforce real-time blocking and WhatsApp Lockdown auto-unlock:",
                            color = MonoSilver,
                            fontSize = 12.sp,
                            fontFamily = EditorialSans,
                            lineHeight = 17.sp
                        )

                        PermissionActionRow(
                            title = "Usage Access",
                            subtitle = "Reads actual daily minutes and app open counts",
                            isGranted = permissionsStatus.hasUsageStatsPermission,
                            testTag = "shield_grant_usage_button",
                            onClick = {
                                try {
                                    context.startActivity(OreoCompat.getUsageAccessSettingsIntent())
                                } catch (_: Exception) {
                                }
                            }
                        )

                        PermissionActionRow(
                            title = "Display Over Apps",
                            subtitle = "Allows focus shield & lockdown screen above other apps",
                            isGranted = permissionsStatus.hasOverlayPermission,
                            testTag = "shield_grant_overlay_button",
                            onClick = {
                                try {
                                    context.startActivity(OreoCompat.getOverlaySettingsIntent(context.packageName))
                                } catch (_: Exception) {
                                }
                            }
                        )

                        PermissionActionRow(
                            title = "App Launch Detection",
                            subtitle = "Accessibility service to detect blocked apps & alerts immediately",
                            isGranted = permissionsStatus.isAccessibilityEnabled,
                            testTag = "shield_grant_accessibility_button",
                            onClick = {
                                try {
                                    context.startActivity(OreoCompat.getAccessibilitySettingsIntent())
                                } catch (_: Exception) {
                                }
                            }
                        )

                        PermissionActionRow(
                            title = "WhatsApp Lockdown Auto-Unlock",
                            subtitle = "Notification Access so incoming WhatsApp messages stop Lockdown Mode",
                            isGranted = permissionsStatus.hasNotificationListenerPermission,
                            testTag = "shield_grant_notification_listener_button",
                            onClick = {
                                try {
                                    context.startActivity(OreoCompat.getNotificationListenerSettingsIntent())
                                } catch (_: Exception) {
                                }
                            }
                        )
                    }
                }
            }
        }

        // Consolidated 2-Tier Bento Summary: Today's Protection KPIs + Daily Break Passes
        val hasPasses = focusProgress.emergencySnoozePasses > 0
        OpalStaggeredReveal(index = 2) {
            OpalGlassSurface(
                shape = RoundedCornerShape(22.dp),
                elevated = true,
                highlighted = hasPasses,
                borderColor = if (hasPasses) null else AccentCoral,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shield_resistance_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Temptations Resisted",
                                tint = OpalMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Today's Protection",
                                color = MonoPureWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = BrandDisplay
                            )
                        }

                        Surface(
                            color = if (hasPasses) AccentTealSoft else AccentCoralSoft,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(
                                0.65.dp,
                                (if (hasPasses) AccentTeal else AccentCoral).copy(alpha = 0.55f)
                            )
                        ) {
                            Text(
                                text = "${focusProgress.emergencySnoozePasses} / $DEFAULT_DAILY_BREAK_PASSES PASSES",
                                color = if (hasPasses) AccentTeal else AccentCoral,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                modifier = Modifier
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                    .testTag("shield_passes_badge")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShieldStatCell(
                            label = "Resisted today",
                            value = "$animatedResistedToday",
                            accent = AccentTeal,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shield_resisted_today_text")
                        )
                        ShieldStatCell(
                            label = "All-time",
                            value = "$animatedResistedLifetime",
                            accent = MonoPureWhite,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shield_resisted_lifetime_text")
                        )
                        ShieldStatCell(
                            label = "Blocks today",
                            value = "$animatedShieldsTriggered",
                            accent = AccentAmber,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shield_triggers_today_text")
                        )
                    }

                    // Dual-Meter Allowance Footer: Day Passes (timed) & Emergency Overrides (urgent, 5/day)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shield_break_passes_card")
                    ) {
                        DualAllowanceMetersStrip(
                            dayPassesRemaining = focusProgress.emergencySnoozePasses,
                            totalDailyPasses = DEFAULT_DAILY_BREAK_PASSES,
                            emergencyOverridesRemaining = focusProgress.remainingEmergencyOverridesToday,
                            maxDailyEmergencyOverrides = DEFAULT_DAILY_EMERGENCY_OVERRIDES,
                            passesSubtitle = "${ShieldPolicyRules.BASE_BREATHING_SECONDS}s+ timed break",
                            overridesSubtitle = "Urgent • No limit"
                        )
                    }
                }
            }
        }

        // Dedicated YouTube Shorts Shield Card (separate 6/day Scroll Passes, no override warning banner)
        val hasScrollPasses = youtubeShortsState.scrollPassesRemaining > 0
        val shortsRemainingMs = youtubeShortsState.remainingUnlockMillis(nowMillis)
        val isShortsTemporarilyUnlocked = shortsRemainingMs > 0L
        OpalStaggeredReveal(index = 3) {
            OpalGlassSurface(
                shape = RoundedCornerShape(20.dp),
                highlighted = youtubeShortsState.isEnabled && !isShortsTemporarilyUnlocked,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("youtube_shorts_shield_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (youtubeShortsState.isEnabled) AccentCoralSoft else MonoSurfaceElevated
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircleOutline,
                                contentDescription = "YouTube Shorts Shield",
                                tint = if (youtubeShortsState.isEnabled) AccentCoral else MonoMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "YouTube Shorts Shield",
                                color = MonoPureWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = BrandDisplay,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isShortsTemporarilyUnlocked) {
                                    "Scroll Pass active • ${ShieldPolicyRules.formatRemainingClock(shortsRemainingMs)}"
                                } else {
                                    "Regular videos stay open • 1–20m Scroll Gate"
                                },
                                color = if (isShortsTemporarilyUnlocked) AccentAmber else MonoMuted,
                                fontSize = 11.sp,
                                fontFamily = EditorialSans,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Switch(
                            checked = youtubeShortsState.isEnabled,
                            onCheckedChange = { checked ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleYouTubeShortsShield(checked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MonoPureBlack,
                                checkedTrackColor = OpalMint,
                                uncheckedThumbColor = MonoSilver,
                                uncheckedTrackColor = MonoSurfaceElevated
                            ),
                            modifier = Modifier.testTag("youtube_shorts_shield_toggle")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (hasScrollPasses) AccentTealSoft else AccentCoralSoft,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(
                                0.65.dp,
                                (if (hasScrollPasses) AccentTeal else AccentCoral).copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                text = "${youtubeShortsState.scrollPassesRemaining} / $DEFAULT_DAILY_SCROLL_PASSES SCROLL PASSES",
                                color = if (hasScrollPasses) AccentTeal else AccentCoral,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                    .testTag("youtube_shorts_passes_badge")
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (permissionsStatus.isAccessibilityEnabled) {
                            Text(
                                text = "Detector active",
                                color = OpalMint,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = PrecisionMono,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("youtube_shorts_accessibility_active")
                            )
                        } else {
                            Surface(
                                color = AccentAmberSoft,
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(0.65.dp, AccentAmber.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        try {
                                            context.startActivity(
                                                android.content.Intent(
                                                    android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS
                                                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        } catch (_: Exception) {
                                        }
                                    }
                                    .testTag("youtube_shorts_enable_accessibility_button")
                            ) {
                                Text(
                                    text = "Enable Accessibility",
                                    color = AccentAmber,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PrecisionMono,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // One-Tap Shield Presets Card
        OpalStaggeredReveal(index = 4) {
            OpalGlassSurface(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shield_presets_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quick Presets",
                            color = MonoMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = activeShieldPreset.title,
                            color = AccentTeal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans,
                            modifier = Modifier.testTag("shield_active_preset_label")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShieldPreset.values().forEach { preset ->
                            val isSelected = activeShieldPreset == preset
                            Box(
                                modifier = Modifier
                                    .width(156.dp)
                                    .heightIn(min = 58.dp)
                                    .opalSpringClickable(shape = RoundedCornerShape(13.dp)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onApplyShieldPreset(preset)
                                    }
                                    .background(
                                        color = if (isSelected) AccentTealSoft else OpalGlassCardElevated,
                                        shape = RoundedCornerShape(13.dp)
                                    )
                                    .border(
                                        width = if (isSelected) 0.85.dp else 0.65.dp,
                                        brush = if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                        shape = RoundedCornerShape(13.dp)
                                    )
                                    .testTag("shield_preset_${preset.id.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = preset.title,
                                        color = if (isSelected) AccentTeal else MonoPureWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = EditorialSans,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        color = MonoSilver,
                                        fontSize = 10.sp,
                                        fontFamily = EditorialSans,
                                        maxLines = 2,
                                        lineHeight = 13.sp,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Break Chips & Post-Break Cooldowns Card
        if (activeUnlocks.isNotEmpty() || activeCooldowns.isNotEmpty()) {
            OpalStaggeredReveal(index = 5) {
                OpalGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    elevated = true,
                    borderColor = if (activeUnlocks.isNotEmpty()) AccentTeal else AccentAmber,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shield_active_breaks_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = "Active Breaks & Cooldowns",
                                    tint = if (activeUnlocks.isNotEmpty()) AccentTeal else AccentAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Live Breaks & Cooldowns",
                                    color = MonoPureWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = EditorialSans
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (activeUnlocks.isNotEmpty()) {
                                    Surface(
                                        color = AccentTealSoft,
                                        shape = RoundedCornerShape(7.dp),
                                        border = BorderStroke(0.6.dp, AccentTeal.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "${activeUnlocks.size} LIVE",
                                            color = AccentTeal,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = PrecisionMono,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (activeCooldowns.isNotEmpty()) {
                                    Surface(
                                        color = AccentAmberSoft,
                                        shape = RoundedCornerShape(7.dp),
                                        border = BorderStroke(0.6.dp, AccentAmber.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "${activeCooldowns.size} COOL",
                                            color = AccentAmber,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = PrecisionMono,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        activeUnlocks.forEach { (pkg, name, remMs) ->
                            val totalBreakMs = (snoozedDurations[pkg] ?: remMs).coerceAtLeast(remMs).coerceAtLeast(1L)
                            val breakFraction = (remMs.toFloat() / totalBreakMs.toFloat()).coerceIn(0.04f, 1f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(MonoSurface)
                                    .border(0.7.dp, AccentTeal.copy(alpha = 0.4f), RoundedCornerShape(13.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                            packageName = pkg,
                                            appName = name,
                                            size = 34.dp,
                                            cornerRadius = 10.dp,
                                            badgeColor = AccentTeal,
                                            showStatusDot = true
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = name,
                                                    color = MonoPureWhite,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = EditorialSans,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Surface(
                                                    color = AccentTealSoft,
                                                    shape = RoundedCornerShape(5.dp)
                                                ) {
                                                    Text(
                                                        text = ShieldPolicyRules.formatRemainingClock(remMs),
                                                        color = AccentTeal,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        fontFamily = PrecisionMono,
                                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "On break • Auto-shields at zero",
                                                color = MonoSilver,
                                                fontSize = 10.sp,
                                                fontFamily = EditorialSans
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = AccentCoralSoft,
                                        shape = RoundedCornerShape(9.dp),
                                        border = BorderStroke(0.75.dp, AccentCoral.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .opalSpringClickable(shape = RoundedCornerShape(9.dp)) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRelockAppNow(pkg)
                                            }
                                            .testTag("relock_now_$pkg")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "Re-lock $name now",
                                                tint = AccentCoral,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "RE-LOCK",
                                                color = AccentCoral,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                fontFamily = PrecisionMono
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(MonoSurfaceHighlight)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(breakFraction)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(OpalPrismLinearBrush)
                                    )
                                }
                            }
                        }

                        activeCooldowns.forEach { (pkg, name, remMs) ->
                            val cooldownFraction = (
                                remMs.toFloat() / ShieldPolicyRules.POST_BREAK_COOLDOWN_MS.toFloat()
                                ).coerceIn(0.04f, 1f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(MonoSurface)
                                    .border(0.65.dp, AccentAmber.copy(alpha = 0.4f), RoundedCornerShape(13.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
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
                                            packageName = pkg,
                                            appName = name,
                                            size = 34.dp,
                                            cornerRadius = 10.dp,
                                            badgeColor = AccentAmber
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = name,
                                                color = MonoPureWhite,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = EditorialSans,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Post-break cooldown • Pass locked",
                                                color = MonoMuted,
                                                fontSize = 10.sp,
                                                fontFamily = EditorialSans
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = AccentAmberSoft,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(0.6.dp, AccentAmber.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = ShieldPolicyRules.formatRemainingClock(remMs),
                                            color = AccentAmber,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = PrecisionMono,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(MonoSurfaceHighlight)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(cooldownFraction)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(AccentAmber)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Real Installed Apps List
        OpalStaggeredReveal(index = 5) {
            OpalGlassSurface(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Installed Apps (${apps.size})",
                            color = MonoPureWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "${apps.count { it.isBlocked }} shielded",
                            color = AccentTeal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Search installed apps...",
                                color = MonoMuted,
                                fontSize = 13.sp,
                                fontFamily = EditorialSans
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search installed apps",
                                tint = MonoSilver,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentTeal,
                            unfocusedBorderColor = MonoBorderHairline,
                            focusedTextColor = MonoPureWhite,
                            unfocusedTextColor = MonoPureWhite,
                            cursorColor = AccentTeal,
                            focusedContainerColor = MonoSurfaceElevated,
                            unfocusedContainerColor = MonoSurfaceElevated
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shield_app_search")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShieldAppFilter.values().forEach { filter ->
                            val isSelected = selectedFilter == filter
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedFilter = filter
                                    }
                                    .background(
                                        color = if (isSelected) OpalGlassCardElevated else MonoSurface,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .border(
                                        width = if (isSelected) 0.9.dp else 0.75.dp,
                                        brush = if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .testTag("shield_filter_${filter.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.label,
                                    color = if (isSelected) MonoPureWhite else MonoMuted,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = EditorialSans
                                )
                            }
                        }
                    }

                    if (categoryCounts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val allCatSelected = selectedCategory == null
                            Surface(
                                color = if (allCatSelected) AccentTealSoft else MonoSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (allCatSelected) 0.9.dp else 0.65.dp,
                                    brush = if (allCatSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedCategory = null
                                    }
                                    .testTag("shield_category_all")
                            ) {
                                Text(
                                    text = "All Categories",
                                    color = if (allCatSelected) AccentTeal else MonoSilver,
                                    fontSize = 11.sp,
                                    fontWeight = if (allCatSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = EditorialSans,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }

                            categoryCounts.forEach { (category, count) ->
                                val isCatSelected = selectedCategory == category
                                Surface(
                                    color = if (isCatSelected) AccentTealSoft else MonoSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = if (isCatSelected) 0.9.dp else 0.65.dp,
                                        brush = if (isCatSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedCategory = if (isCatSelected) null else category
                                        }
                                        .testTag("shield_category_${category.name.lowercase()}")
                                ) {
                                    Text(
                                        text = "${category.displayName} ($count)",
                                        color = if (isCatSelected) AccentTeal else MonoSilver,
                                        fontSize = 11.sp,
                                        fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontFamily = EditorialSans,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (filteredApps.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (apps.isEmpty()) {
                                    "No launchable apps detected on this device."
                                } else {
                                    "No installed apps match your current filters."
                                },
                                color = MonoMuted,
                                fontSize = 12.sp,
                                fontFamily = EditorialSans
                            )
                            if (apps.isNotEmpty() && (selectedCategory != null || searchQuery.isNotBlank() || selectedFilter != ShieldAppFilter.ALL)) {
                                Surface(
                                    color = OpalGlassCardElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(0.75.dp, OpalActiveBorderBrush),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            searchQuery = ""
                                            selectedFilter = ShieldAppFilter.ALL
                                            selectedCategory = null
                                        }
                                        .testTag("shield_reset_filters_button")
                                ) {
                                    Text(
                                        text = "Reset filters",
                                        color = AccentTeal,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = EditorialSans,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredApps.forEach { app ->
                                val activeBreakRemMs = snoozedApps[app.packageName]
                                    ?.let { (it - nowMillis).coerceAtLeast(0L) }
                                    ?.takeIf { it > 0L }
                                val activeCooldownRemMs = if (activeBreakRemMs == null) {
                                    appUnlockCooldowns[app.packageName]
                                        ?.let { (it - nowMillis).coerceAtLeast(0L) }
                                        ?.takeIf { it > 0L }
                                } else {
                                    null
                                }
                                val rowAccent = when {
                                    activeBreakRemMs != null -> AccentTeal
                                    app.isLimitExceeded -> AccentCoral
                                    app.isApproachingLimit -> AccentAmber
                                    app.isBlocked -> AccentTeal
                                    else -> MonoSilver
                                }
                                val limitPillBg = when {
                                    app.isLimitExceeded -> AccentCoralSoft
                                    app.isApproachingLimit -> AccentAmberSoft
                                    app.isBlocked -> AccentTealSoft
                                    else -> MonoSurface
                                }
                                val limitPillBorder = when {
                                    app.isLimitExceeded -> AccentCoral.copy(alpha = 0.6f)
                                    app.isApproachingLimit -> AccentAmber.copy(alpha = 0.6f)
                                    app.isBlocked -> AccentTeal.copy(alpha = 0.5f)
                                    else -> MonoBorderStrong
                                }
                                val limitPillText = when {
                                    app.isLimitExceeded -> AccentCoral
                                    app.isApproachingLimit -> AccentAmber
                                    app.isBlocked -> AccentTeal
                                    else -> MonoSilver
                                }
                                val unlocksToday = appDailyUnlockCounts[app.packageName] ?: 0
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(OpalGlassCardElevated)
                                        .border(
                                            width = if (app.isBlocked || activeBreakRemMs != null) 0.85.dp else 0.6.dp,
                                            brush = if (app.isBlocked || activeBreakRemMs != null) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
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
                                                packageName = app.packageName,
                                                appName = app.appName,
                                                size = 38.dp,
                                                cornerRadius = 11.dp,
                                                badgeColor = rowAccent,
                                                showStatusDot = app.isBlocked || activeBreakRemMs != null
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = app.appName,
                                                        color = MonoPureWhite,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = EditorialSans,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    when {
                                                        activeBreakRemMs != null -> {
                                                            Surface(
                                                                color = AccentTealSoft,
                                                                shape = RoundedCornerShape(5.dp)
                                                            ) {
                                                                Text(
                                                                    text = "BREAK ${ShieldPolicyRules.formatRemainingClock(activeBreakRemMs)}",
                                                                    color = AccentTeal,
                                                                    fontSize = 8.sp,
                                                                    fontWeight = FontWeight.Black,
                                                                    fontFamily = PrecisionMono,
                                                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                        activeCooldownRemMs != null -> {
                                                            Surface(
                                                                color = AccentAmberSoft,
                                                                shape = RoundedCornerShape(5.dp)
                                                            ) {
                                                                Text(
                                                                    text = "COOL ${ShieldPolicyRules.formatRemainingClock(activeCooldownRemMs)}",
                                                                    color = AccentAmber,
                                                                    fontSize = 8.sp,
                                                                    fontWeight = FontWeight.Black,
                                                                    fontFamily = PrecisionMono,
                                                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                        app.isLimitExceeded -> {
                                                            Surface(
                                                                color = AccentCoralSoft,
                                                                shape = RoundedCornerShape(5.dp)
                                                            ) {
                                                                Text(
                                                                    text = "LOCKED",
                                                                    color = AccentCoral,
                                                                    fontSize = 8.sp,
                                                                    fontWeight = FontWeight.Black,
                                                                    fontFamily = PrecisionMono,
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                        app.isApproachingLimit -> {
                                                            Surface(
                                                                color = AccentAmberSoft,
                                                                shape = RoundedCornerShape(5.dp)
                                                            ) {
                                                                Text(
                                                                    text = "80%+",
                                                                    color = AccentAmber,
                                                                    fontSize = 8.sp,
                                                                    fontWeight = FontWeight.Black,
                                                                    fontFamily = PrecisionMono,
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                val unlockSuffix = if (unlocksToday > 0) " • ${unlocksToday}x break" else ""
                                                Text(
                                                    text = "${app.category.displayName}$unlockSuffix",
                                                    color = MonoMuted,
                                                    fontSize = 11.sp,
                                                    fontFamily = EditorialSans,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        if (activeBreakRemMs != null) {
                                            Surface(
                                                color = AccentCoralSoft,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(0.7.dp, AccentCoral.copy(alpha = 0.65f)),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .opalSpringClickable(shape = RoundedCornerShape(8.dp)) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onRelockAppNow(app.packageName)
                                                    }
                                                    .testTag("app_row_relock_${app.packageName}")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Lock,
                                                        contentDescription = "Re-lock ${app.appName}",
                                                        tint = AccentCoral,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = "RE-LOCK",
                                                        color = AccentCoral,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        fontFamily = PrecisionMono
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }

                                        Surface(
                                            color = limitPillBg,
                                            shape = RoundedCornerShape(9.dp),
                                            border = BorderStroke(0.7.dp, limitPillBorder),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .opalSpringClickable(shape = RoundedCornerShape(9.dp)) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    editingLimitApp = app
                                                }
                                                .testTag("edit_limit_${app.packageName}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Edit daily limit for ${app.appName}",
                                                    tint = limitPillText,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (app.dailyLimitMinutes <= 0) {
                                                        "${app.usageMinutesToday}m / ∞"
                                                    } else {
                                                        "${app.usageMinutesToday}/${app.dailyLimitMinutes}m"
                                                    },
                                                    color = limitPillText,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = PrecisionMono,
                                                    style = TextStyle(fontFeatureSettings = "tnum")
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        Switch(
                                            checked = app.isBlocked,
                                            onCheckedChange = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleAppBlocked(app.packageName)
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = MonoPureBlack,
                                                checkedTrackColor = AccentTeal,
                                                uncheckedThumbColor = MonoSilver,
                                                uncheckedTrackColor = MonoSurfaceHighlight,
                                                uncheckedBorderColor = MonoBorderStrong
                                            ),
                                            modifier = Modifier.testTag("toggle_block_${app.packageName}")
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(MonoSurfaceHighlight)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(app.limitProgress)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(
                                                    if (app.isLimitExceeded || app.isApproachingLimit) {
                                                        Brush.horizontalGradient(listOf(rowAccent, rowAccent))
                                                    } else {
                                                        OpalPrismLinearBrush
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val targetEditApp = editingLimitApp
    if (targetEditApp != null) {
        AppDailyLimitEditorSheet(
            app = targetEditApp,
            onSaveLimit = { newMinutes ->
                onSetAppDailyLimit(targetEditApp.packageName, newMinutes)
                editingLimitApp = null
            },
            onDismiss = { editingLimitApp = null }
        )
    }
}

@Composable
private fun ShieldStatCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MonoSurface)
            .border(0.65.dp, OpalSpecularBorderBrush, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = MonoMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = EditorialSans,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = accent,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PrecisionMono
        )
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MonoSurface)
            .border(
                0.7.dp,
                if (isGranted) AccentTeal.copy(alpha = 0.45f) else MonoBorderStrong,
                RoundedCornerShape(12.dp)
            )
            .clickable(enabled = !isGranted) { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MonoPureWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = EditorialSans
            )
            Text(
                text = subtitle,
                color = MonoMuted,
                fontSize = 11.sp,
                fontFamily = EditorialSans,
                lineHeight = 15.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            color = if (isGranted) AccentTealSoft else MonoPureWhite,
            shape = RoundedCornerShape(7.dp),
            border = if (isGranted) BorderStroke(0.6.dp, AccentTeal.copy(alpha = 0.5f)) else null
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (isGranted) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = if (isGranted) "$title Granted" else "Grant $title",
                    tint = if (isGranted) AccentTeal else MonoPureBlack,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isGranted) "GRANTED" else "GRANT",
                    color = if (isGranted) AccentTeal else MonoPureBlack,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono
                )
            }
        }
    }
}
