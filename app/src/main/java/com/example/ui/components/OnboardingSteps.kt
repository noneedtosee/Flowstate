package com.example.ui.components

import android.Manifest
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.compat.OreoCompat
import com.example.compat.SystemPermissionsStatus
import com.example.model.AppCategory
import com.example.model.AppItem
import com.example.model.DEFAULT_DAILY_SCROLL_PASSES
import com.example.model.WEEKLY_BUDGET_PRESETS_MINUTES
import com.example.model.YouTubeShortsState
import com.example.model.formatBirthDateDisplay
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.BrandDisplay
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoDim
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoOffWhite
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCard
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono

@Composable
internal fun OnboardingWelcomeStep() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Custom Dark OLED Hero Illustration Banner with Opal Focus Gem
        OpalGlassSurface(
            elevated = true,
            highlighted = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val heroContext = LocalContext.current
            val heroBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = heroContext) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeResource(
                            heroContext.resources,
                            R.drawable.img_onboarding_hero,
                            opts
                        )?.asImageBitmap()
                    }.getOrNull()
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                if (heroBitmap != null) {
                    Image(
                        bitmap = heroBitmap!!,
                        contentDescription = "Flowstate calm focus shield illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        AccentTealSoft,
                                        OpalGlassCardElevated,
                                        MonoPureBlack
                                    )
                                )
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MonoPureBlack.copy(alpha = 0.42f),
                                    MonoPureBlack.copy(alpha = 0.90f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Calm Attention",
                            color = AccentTeal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Reclaim Your Focus",
                            color = MonoPureWhite,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = BrandDisplay
                        )
                    }
                    OpalFocusGemVisual(
                        isSessionActive = true,
                        size = 62.dp,
                        showPedestal = true
                    )
                }
            }
        }

        Text(
            text = "Flowstate blocks distracting apps and YouTube Shorts, runs deep focus sessions with evolving gems, and keeps your screen-time data private on device.",
            color = MonoSilver,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontFamily = EditorialSans
        )

        OnboardingPromiseRow(
            icon = Icons.Default.Shield,
            title = "App & Shorts Shields",
            subtitle = "Pause distracting apps and YouTube Shorts while regular YouTube stays open, with Day & Scroll Passes when you need a break."
        )
        OnboardingPromiseRow(
            icon = Icons.Default.Timer,
            title = "Focus Timer, Lockdown & Gems",
            subtitle = "Earn points to evolve 18 Focus Gems, capture rare asteroids, and claim an annual +1,000 birthday bonus."
        )
        OnboardingPromiseRow(
            icon = Icons.Default.Bolt,
            title = "Private & Battery-Smart",
            subtitle = "Local-first tracking with optional cloud backup, home widgets, Wear OS sync, and zero polling when the screen is off."
        )
    }
}

@Composable
private fun OnboardingPromiseRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    OpalGlassSurface(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(OpalGlassCardElevated)
                    .border(0.65.dp, OpalActiveBorderBrush, RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = AccentTeal,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MonoPureWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = MonoSilver,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontFamily = EditorialSans
                )
            }
        }
    }
}

@Composable
internal fun OnboardingPermissionsStep(
    permissionsStatus: SystemPermissionsStatus,
    onRequestRuntimePermission: (String) -> Unit
) {
    val context = LocalContext.current

    val coreGrantedCount = listOf(
        permissionsStatus.hasUsageStatsPermission,
        permissionsStatus.hasOverlayPermission,
        permissionsStatus.isAccessibilityEnabled
    ).count { it }
    val allGrantedCount = listOf(
        permissionsStatus.hasUsageStatsPermission,
        permissionsStatus.hasOverlayPermission,
        permissionsStatus.isAccessibilityEnabled,
        permissionsStatus.hasNotificationPermission,
        permissionsStatus.hasPhoneStatePermission,
        permissionsStatus.hasNotificationListenerPermission,
        permissionsStatus.hasCameraPermission
    ).count { it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("onboarding_permissions_step"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Readiness Progress Header Card
        OpalGlassSurface(
            elevated = true,
            highlighted = coreGrantedCount == 3,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ALL PERMISSIONS",
                            color = AccentTeal,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Why Flowstate Needs Each",
                            color = MonoPureWhite,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = BrandDisplay
                        )
                    }
                    Surface(
                        color = if (coreGrantedCount == 3) AccentTealSoft else OpalGlassCardElevated,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(
                            0.65.dp,
                            if (coreGrantedCount == 3) AccentTeal else MonoBorderHairline
                        )
                    ) {
                        Text(
                            text = "$allGrantedCount / 7 ON",
                            color = if (coreGrantedCount == 3) AccentTeal else MonoPureWhite,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Core permissions ($coreGrantedCount of 3 ready) keep shields working. Recommended and optional ones unlock call safety, WhatsApp auto-unlock, and math photo checks.",
                    color = MonoSilver,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontFamily = EditorialSans
                )

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { allGrantedCount.toFloat() / 7f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MonoPureWhite,
                    trackColor = OpalGlassCardElevated
                )
            }
        }

        // Core Required Permissions (3)
        PermissionGroupCard(groupLabel = "REQUIRED • CORE PROTECTION") {
            ChecklistPermissionRow(
                icon = Icons.Default.BarChart,
                title = "Usage Access",
                description = "Reads daily and weekly app time locally to track your screen-time budgets and app limits.",
                granted = permissionsStatus.hasUsageStatsPermission,
                actionLabel = "Settings",
                testTag = "onboarding_grant_usage_button",
                onClick = {
                    try {
                        context.startActivity(OreoCompat.getUsageAccessSettingsIntent())
                    } catch (_: Exception) {
                    }
                }
            )

            ChecklistPermissionRow(
                icon = Icons.Default.Layers,
                title = "Display Over Other Apps",
                description = "Lets the breathing Focus Shield and YouTube Shorts Scroll Gate appear over distracting apps.",
                granted = permissionsStatus.hasOverlayPermission,
                actionLabel = "Overlay",
                testTag = "onboarding_grant_overlay_button",
                onClick = {
                    try {
                        context.startActivity(
                            OreoCompat.getOverlaySettingsIntent(context.packageName)
                        )
                    } catch (_: Exception) {
                    }
                }
            )

            ChecklistPermissionRow(
                icon = Icons.Default.AccessibilityNew,
                title = "Accessibility Service",
                description = "Detects when a blocked app or YouTube Shorts opens so shields trigger immediately while regular YouTube stays open.",
                granted = permissionsStatus.isAccessibilityEnabled,
                actionLabel = "Service",
                testTag = "onboarding_grant_accessibility_button",
                onClick = {
                    try {
                        context.startActivity(OreoCompat.getAccessibilitySettingsIntent())
                    } catch (_: Exception) {
                    }
                }
            )
        }

        // Recommended Permissions (2)
        PermissionGroupCard(groupLabel = "RECOMMENDED • ALERTS & CALL SAFETY") {
            ChecklistPermissionRow(
                icon = Icons.Default.NotificationsActive,
                title = "Notifications",
                description = "Shows focus timer updates, 80% / 100% screen-time alerts, and your annual birthday wish.",
                granted = permissionsStatus.hasNotificationPermission,
                actionLabel = "Allow",
                testTag = "onboarding_request_notifications_button",
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !permissionsStatus.hasNotificationPermission
                    ) {
                        onRequestRuntimePermission(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )

            ChecklistPermissionRow(
                icon = Icons.Default.PhoneInTalk,
                title = "Phone State",
                description = "Detects incoming phone calls so Lockdown Mode unlocks automatically when someone calls you.",
                granted = permissionsStatus.hasPhoneStatePermission,
                actionLabel = "Allow",
                testTag = "onboarding_request_phone_state_button",
                onClick = {
                    if (!permissionsStatus.hasPhoneStatePermission) {
                        onRequestRuntimePermission(Manifest.permission.READ_PHONE_STATE)
                    }
                }
            )
        }

        // Optional Permissions (2)
        PermissionGroupCard(groupLabel = "OPTIONAL • WHATSAPP & MATH CHECK") {
            ChecklistPermissionRow(
                icon = Icons.Default.NotificationsActive,
                title = "Notification Access",
                description = "Unlocks Lockdown Mode automatically when a WhatsApp message arrives (only checked during Lockdown).",
                granted = permissionsStatus.hasNotificationListenerPermission,
                actionLabel = "Access",
                testTag = "onboarding_grant_notif_listener_button",
                onClick = {
                    try {
                        context.startActivity(
                            OreoCompat.getNotificationListenerSettingsIntent()
                        )
                    } catch (_: Exception) {
                    }
                }
            )

            ChecklistPermissionRow(
                icon = Icons.Default.CameraAlt,
                title = "Camera",
                description = "Lets you snap a photo of handwritten math steps for the Study Shield math check when turning shields off. You can also use Gallery instead.",
                granted = permissionsStatus.hasCameraPermission,
                actionLabel = "Allow",
                testTag = "onboarding_request_camera_button",
                onClick = {
                    if (!permissionsStatus.hasCameraPermission) {
                        onRequestRuntimePermission(Manifest.permission.CAMERA)
                    }
                }
            )
        }
    }
}

@Composable
private fun PermissionGroupCard(
    groupLabel: String,
    content: @Composable () -> Unit
) {
    OpalGlassSurface(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = groupLabel,
                color = MonoMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PrecisionMono,
                letterSpacing = 0.85.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
            content()
        }
    }
}

@Composable
private fun ChecklistPermissionRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(15.dp))
            .background(OpalGlassCardElevated)
            .border(
                width = if (granted) 0.85.dp else 0.65.dp,
                brush = if (granted) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                shape = RoundedCornerShape(15.dp)
            )
            .clickable(enabled = !granted) { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (granted) AccentTealSoft else OpalGlassCard)
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else icon,
                contentDescription = title,
                tint = if (granted) AccentTeal else MonoPureWhite,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MonoPureWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = EditorialSans
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                color = MonoSilver,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                fontFamily = EditorialSans
            )
        }

        if (granted) {
            Surface(
                color = AccentTealSoft,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(0.75.dp, AccentTeal)
            ) {
                Text(
                    text = "GRANTED",
                    color = AccentTeal,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        } else {
            Surface(
                color = MonoPureWhite,
                shape = RoundedCornerShape(9.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = actionLabel.uppercase(),
                        color = MonoPureBlack,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open $actionLabel",
                        tint = MonoPureBlack,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

private enum class OnboardingAppFilter(val label: String) {
    SUGGESTED("SUGGESTED"),
    SOCIAL("SOCIAL"),
    ENTERTAINMENT("MEDIA"),
    ALL("ALL")
}

@Composable
internal fun OnboardingAppPickerStep(
    apps: List<AppItem>,
    youtubeShortsState: YouTubeShortsState,
    onToggleYouTubeShortsShield: (Boolean) -> Unit,
    onToggleAppBlocked: (String) -> Unit,
    isInitialSetup: Boolean = true
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(OnboardingAppFilter.SUGGESTED) }

    val blockedCount = remember(apps) { apps.count { it.isBlocked } }

    val suggestedUnblocked = remember(apps) {
        apps.filter { it.isDistracting && !it.isSystemApp && !it.isBlocked }
            .sortedByDescending { it.usageMinutesToday }
            .take(5)
    }

    val filteredApps = remember(apps, searchQuery, selectedFilter) {
        val base = when (selectedFilter) {
            OnboardingAppFilter.SUGGESTED -> apps.filter { it.isDistracting || it.isBlocked }
                .ifEmpty { apps.filter { !it.isSystemApp } }
            OnboardingAppFilter.SOCIAL -> apps.filter { it.category == AppCategory.SOCIAL }
            OnboardingAppFilter.ENTERTAINMENT -> apps.filter {
                it.category == AppCategory.ENTERTAINMENT || it.category == AppCategory.GAMES
            }
            OnboardingAppFilter.ALL -> apps
        }
        val query = searchQuery.trim().lowercase()
        val searched = if (query.isEmpty()) {
            base
        } else {
            base.filter {
                it.appName.lowercase().contains(query) ||
                    it.category.displayName.lowercase().contains(query)
            }
        }
        searched.sortedWith(
            compareByDescending<AppItem> { it.isBlocked }
                .thenByDescending { it.isDistracting }
                .thenByDescending { it.usageMinutesToday }
                .thenBy { it.appName.lowercase() }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Shielded Counter + Quick Pick
        OpalGlassSurface(
            elevated = true,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "APP SHIELD SELECTION",
                            color = AccentTeal,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Pick Distracting Apps",
                            color = MonoPureWhite,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = BrandDisplay
                        )
                    }
                    Surface(
                        color = AccentTealSoft,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.65.dp, AccentTeal.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "$blockedCount SHIELDED",
                            color = AccentTeal,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            modifier = Modifier
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                .testTag("onboarding_shielded_count_badge")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Tap any app to include it in your shield list. You can adjust this anytime in the Shield tab.",
                    color = MonoSilver,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontFamily = EditorialSans
                )

                if (suggestedUnblocked.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentTealSoft)
                            .border(0.85.dp, OpalActiveBorderBrush, RoundedCornerShape(12.dp))
                            .clickable {
                                suggestedUnblocked.forEach { onToggleAppBlocked(it.packageName) }
                            }
                            .testTag("onboarding_shield_top_suggested")
                    ) {
                        Text(
                            text = "SHIELD TOP ${suggestedUnblocked.size} DISTRACTING APPS",
                            color = MonoPureWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                    }
                }
            }
        }

        // Compact YouTube Shorts Scroll Gate Toggle (user chooses ON/OFF during setup)
        OpalGlassSurface(
            shape = RoundedCornerShape(18.dp),
            highlighted = youtubeShortsState.isEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_youtube_shorts_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onToggleYouTubeShortsShield(!youtubeShortsState.isEnabled) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (youtubeShortsState.isEnabled) AccentAmberSoft else OpalGlassCardElevated)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircleOutline,
                        contentDescription = "YouTube Shorts Scroll Gate",
                        tint = if (youtubeShortsState.isEnabled) AccentAmber else MonoMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YouTube Shorts Scroll Gate",
                        color = MonoPureWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                    Text(
                        text = when {
                            youtubeShortsState.isEnabled && isInitialSetup ->
                                "ON • Blocks Shorts only ($DEFAULT_DAILY_SCROLL_PASSES passes/day); regular YouTube stays open. Your choice."
                            youtubeShortsState.isEnabled ->
                                "ON • Setup already completed. Turning off opens the Study Shield math check."
                            else ->
                                "OFF • Shorts won't be blocked. You can turn this on now or anytime in Shield."
                        },
                        color = MonoSilver,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontFamily = EditorialSans
                    )
                }
                Switch(
                    checked = youtubeShortsState.isEnabled,
                    onCheckedChange = onToggleYouTubeShortsShield,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MonoPureBlack,
                        checkedTrackColor = AccentAmber,
                        uncheckedThumbColor = MonoSilver,
                        uncheckedTrackColor = OpalGlassCardElevated
                    ),
                    modifier = Modifier.testTag("onboarding_youtube_shorts_switch")
                )
            }
        }

        // Search Input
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
                focusedContainerColor = OpalGlassCard,
                unfocusedContainerColor = OpalGlassCard
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_app_search_input")
        )

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OnboardingAppFilter.values().forEach { filter ->
                val isSelected = selectedFilter == filter
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSelected) MonoPureWhite else OpalGlassCardElevated)
                        .border(
                            0.65.dp,
                            if (isSelected) MonoPureWhite else MonoBorderHairline,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable { selectedFilter = filter }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("onboarding_app_filter_${filter.name.lowercase()}")
                ) {
                    Text(
                        text = filter.label,
                        color = if (isSelected) MonoPureBlack else MonoSilver,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }
            }
        }

        // Scrollable App Picker List
        if (filteredApps.isEmpty()) {
            OpalGlassSurface(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "No apps found",
                        tint = MonoMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "NO MATCHING APPS",
                        color = MonoSilver,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Try switching to ALL or clearing your search filter.",
                        color = MonoMuted,
                        fontSize = 12.sp,
                        fontFamily = EditorialSans,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 4.dp)
            ) {
                items(
                    items = filteredApps,
                    key = { it.packageName }
                ) { app ->
                    OnboardingAppPickerRow(
                        app = app,
                        onToggle = { onToggleAppBlocked(app.packageName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingAppPickerRow(
    app: AppItem,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(15.dp))
            .background(OpalGlassCard)
            .border(
                width = if (app.isBlocked) 0.85.dp else 0.65.dp,
                brush = if (app.isBlocked) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                shape = RoundedCornerShape(15.dp)
            )
            .clickable { onToggle() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("onboarding_app_row_${app.packageName}"),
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
                size = 36.dp,
                cornerRadius = 10.dp,
                badgeColor = when {
                    app.isBlocked -> AccentTeal
                    app.isDistracting -> AccentAmber
                    else -> MonoSilver
                },
                showStatusDot = app.isBlocked
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    color = MonoPureWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val usageSuffix = if (app.usageMinutesToday > 0) " • ${app.usageMinutesToday}m today" else ""
                Text(
                    text = "${app.category.displayName}$usageSuffix",
                    color = MonoMuted,
                    fontSize = 11.sp,
                    fontFamily = EditorialSans
                )
            }
        }

        Surface(
            color = if (app.isBlocked) MonoPureWhite else OpalGlassCardElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
                0.8.dp,
                if (app.isBlocked) MonoPureWhite else MonoBorderStrong
            )
        ) {
            Text(
                text = if (app.isBlocked) "SHIELDED" else "ALLOW",
                color = if (app.isBlocked) MonoPureBlack else MonoSilver,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PrecisionMono,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
internal fun OnboardingGoalBackupStep(
    selectedWeeklyMinutes: Int,
    onSelectWeeklyMinutes: (Int) -> Unit,
    blockedCount: Int,
    isYouTubeShortsEnabled: Boolean,
    birthDateIso: String,
    isBirthDateLocked: Boolean,
    onOpenBirthdayPicker: () -> Unit,
    authStatusMessage: String?,
    onAuthStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var signedInUser by remember { mutableStateOf(currentFirebaseUserOrNull(context)) }
    DisposableEffect(context) {
        val auth = try {
            if (FirebaseApp.getApps(context).isNotEmpty()) FirebaseAuth.getInstance() else null
        } catch (_: Exception) {
            null
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            signedInUser = firebaseAuth.currentUser
        }
        auth?.addAuthStateListener(listener)
        onDispose {
            auth?.removeAuthStateListener(listener)
        }
    }
    val dailyAvgMinutes = selectedWeeklyMinutes / 7
    val dailyHours = dailyAvgMinutes / 60
    val dailyRemMins = dailyAvgMinutes % 60
    val dailyAvgFormatted = if (dailyRemMins == 0) "${dailyHours}h / day" else "${dailyHours}h ${dailyRemMins}m / day"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Weekly Budget Card
        OpalGlassSurface(
            elevated = true,
            highlighted = true,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentTealSoft)
                            .border(0.8.dp, AccentTeal.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = "Weekly Screen Time Goal",
                            tint = AccentTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "FINAL STEP • WEEKLY BUDGET",
                            color = AccentTeal,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 0.9.sp
                        )
                        Text(
                            text = "Set Screen Time Target",
                            color = MonoPureWhite,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = BrandDisplay
                        )
                    }
                }

                // Live Budget Readout Pill
                OpalGlassSurface(
                    elevated = true,
                    highlighted = true,
                    shape = RoundedCornerShape(15.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedWeeklyMinutes / 60}h / week",
                                color = MonoPureWhite,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono
                            )
                            Text(
                                text = "≈ $dailyAvgFormatted average",
                                color = AccentTeal,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = EditorialSans
                            )
                        }
                        Surface(
                            color = AccentAmberSoft,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "80% & 100% ALERTS",
                                color = AccentAmber,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WEEKLY_BUDGET_PRESETS_MINUTES.forEach { preset ->
                        val selected = selectedWeeklyMinutes == preset
                        val perDayHours = preset / 60 / 7
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (selected) MonoPureWhite else OpalGlassCardElevated)
                                .border(
                                    0.65.dp,
                                    if (selected) MonoPureWhite else MonoBorderHairline,
                                    RoundedCornerShape(13.dp)
                                )
                                .clickable { onSelectWeeklyMinutes(preset) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("onboarding_goal_preset_${preset / 60}h")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${preset / 60}h / wk",
                                    color = if (selected) MonoPureBlack else MonoPureWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono
                                )
                                Text(
                                    text = "${perDayHours}h/day",
                                    color = if (selected) MonoPureBlack.copy(alpha = 0.78f) else MonoMuted,
                                    fontSize = 10.sp,
                                    fontFamily = EditorialSans
                                )
                            }
                        }
                    }
                }
            }
        }

        // Shield Summary Pill
        OpalGlassSurface(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Apps Protected by Shield",
                    color = MonoPureWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans
                )
                Text(
                    text = if (isYouTubeShortsEnabled) {
                        "$blockedCount APPS • SHORTS ON"
                    } else {
                        "$blockedCount APPS • SHORTS OFF"
                    },
                    color = if (isYouTubeShortsEnabled) AccentTeal else MonoSilver,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono
                )
            }
        }

        // Optional Birthday Setup Card (reuses BirthdayDateSheetDialog)
        OpalGlassSurface(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_birthday_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AccentAmberSoft)
                ) {
                    Icon(
                        imageVector = Icons.Default.Cake,
                        contentDescription = "Birthday Bonus",
                        tint = AccentAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Optional Birthday (+1,000 pts/yr)",
                        color = MonoPureWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                    Text(
                        text = if (birthDateIso.isNotBlank()) {
                            "Saved: ${formatBirthDateDisplay(birthDateIso)} • Bonus stays separate from Focus Gems."
                        } else {
                            "Get a birthday wish and +1,000 bonus points each year, separate from Focus Gems."
                        },
                        color = MonoSilver,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontFamily = EditorialSans
                    )
                }

                if (isBirthDateLocked && birthDateIso.isNotBlank()) {
                    Surface(
                        color = AccentTealSoft,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.65.dp, AccentTeal)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Birthday locked",
                                tint = AccentTeal,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "SAVED",
                                color = AccentTeal,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PrecisionMono
                            )
                        }
                    }
                } else {
                    Surface(
                        color = MonoPureWhite,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onOpenBirthdayPicker() }
                            .testTag("onboarding_set_birthday_button")
                    ) {
                        Text(
                            text = "SET DATE",
                            color = MonoPureBlack,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Optional Cloud Backup Card
        OpalGlassSurface(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "OPTIONAL CLOUD BACKUP",
                    color = MonoMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PrecisionMono,
                    letterSpacing = 0.9.sp
                )
                Text(
                    text = "Connect Google to back up focus history, routines, and goals—or skip to stay 100% local on device.",
                    color = MonoSilver,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontFamily = EditorialSans
                )

                val activeSignedInUser = signedInUser
                if (activeSignedInUser != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(OpalGlassCardElevated)
                            .border(0.85.dp, OpalActiveBorderBrush, RoundedCornerShape(13.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeSignedInUser.email ?: "Google account connected",
                            color = MonoPureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "CONNECTED",
                            color = AccentTeal,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono
                        )
                    }
                } else {
                    GoogleSignInButton(
                        label = "Connect Google Backup",
                        onSignedIn = { user ->
                            signedInUser = user
                            onAuthStatusMessage("Connected ${user.email ?: "Google account"} for cloud backup.")
                        },
                        onError = { msg ->
                            onAuthStatusMessage(msg)
                        }
                    )
                }

                if (!authStatusMessage.isNullOrBlank()) {
                    SignInDiagnosticBanner(
                        message = authStatusMessage,
                        messageTestTag = "onboarding_auth_status_message"
                    )
                }
            }
        }
    }
}
