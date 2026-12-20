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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import com.example.model.WEEKLY_BUDGET_PRESETS_MINUTES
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
            text = "Flowstate gently blocks distracting apps, tracks accurate screen time locally, and builds lasting focus habits without clutter.",
            color = MonoSilver,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontFamily = EditorialSans
        )

        OnboardingPromiseRow(
            icon = Icons.Default.Shield,
            title = "Intentional App Shield",
            subtitle = "Pause distracting launches with breathing shields, timed breaks, and deep focus lockdowns."
        )
        OnboardingPromiseRow(
            icon = Icons.Default.BarChart,
            title = "Local-First Screen Time",
            subtitle = "Your app usage, routines, and daily logs stay private on your device by default."
        )
        OnboardingPromiseRow(
            icon = Icons.Default.Bolt,
            title = "Battery-Smart Engine",
            subtitle = "Zero background polling when your screen turns off—built to run quietly all day."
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
    onRequestNotifications: (String) -> Unit
) {
    val context = LocalContext.current
    var showOptionalWhatsApp by remember { mutableStateOf(false) }

    val essentialGrantedCount = listOf(
        permissionsStatus.hasUsageStatsPermission,
        permissionsStatus.hasOverlayPermission,
        permissionsStatus.isAccessibilityEnabled,
        permissionsStatus.hasNotificationPermission
    ).count { it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Readiness Progress Header Card
        OpalGlassSurface(
            elevated = true,
            highlighted = essentialGrantedCount == 4,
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
                            text = "ESSENTIAL PERMISSIONS",
                            color = AccentTeal,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "One-Tap Device Setup",
                            color = MonoPureWhite,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = BrandDisplay
                        )
                    }
                    Surface(
                        color = if (essentialGrantedCount == 4) AccentTealSoft else OpalGlassCardElevated,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(
                            0.65.dp,
                            if (essentialGrantedCount == 4) AccentTeal else MonoBorderHairline
                        )
                    ) {
                        Text(
                            text = "$essentialGrantedCount OF 4 READY",
                            color = if (essentialGrantedCount == 4) AccentTeal else MonoPureWhite,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PrecisionMono,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Tap any item below to grant access in Android Settings. Status updates automatically when you return.",
                    color = MonoSilver,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontFamily = EditorialSans
                )

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { essentialGrantedCount.toFloat() / 4f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MonoPureWhite,
                    trackColor = OpalGlassCardElevated
                )
            }
        }

        // Combined Permissions Checklist Card
        OpalGlassSurface(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChecklistPermissionRow(
                    icon = Icons.Default.BarChart,
                    title = "Usage Access Telemetry",
                    description = "Tracks daily app screen time & opens locally.",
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
                    description = "Shows breathing shield & break timer over blocked apps.",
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
                    title = "Accessibility Shield",
                    description = "Detects distracting app launches instantly with zero lag.",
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

                ChecklistPermissionRow(
                    icon = Icons.Default.NotificationsActive,
                    title = "Goal & Focus Alerts",
                    description = "Sends 80% / 100% weekly budget alerts & session controls.",
                    granted = permissionsStatus.hasNotificationPermission,
                    actionLabel = "Allow",
                    testTag = "onboarding_request_notifications_button",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !permissionsStatus.hasNotificationPermission
                        ) {
                            onRequestNotifications(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
        }

        // Collapsible Optional WhatsApp Lockdown Listener
        OpalGlassSurface(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showOptionalWhatsApp = !showOptionalWhatsApp },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OPTIONAL • WHATSAPP AUTO-UNLOCK",
                            color = MonoMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (permissionsStatus.hasNotificationListenerPermission) {
                                "Notification Listener Enabled"
                            } else {
                                "Pause lockdown on incoming WhatsApp"
                            },
                            color = MonoPureWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                    }
                    Icon(
                        imageVector = if (showOptionalWhatsApp) {
                            Icons.Default.KeyboardArrowUp
                        } else {
                            Icons.Default.KeyboardArrowDown
                        },
                        contentDescription = "Toggle optional WhatsApp permission",
                        tint = MonoSilver,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(
                    visible = showOptionalWhatsApp,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        ChecklistPermissionRow(
                            icon = Icons.Default.NotificationsActive,
                            title = "Notification Access",
                            description = "Only inspects incoming WhatsApp alerts during active Lockdown.",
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
                    }
                }
            }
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
    onToggleAppBlocked: (String) -> Unit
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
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
                    text = "$blockedCount APPS",
                    color = AccentTeal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PrecisionMono
                )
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
                    val isConnectedMsg = authStatusMessage.startsWith("Connected ", ignoreCase = true)
                    val bannerColor = if (isConnectedMsg) AccentTealSoft else AccentAmberSoft.copy(alpha = 0.7f)
                    val borderTint = if (isConnectedMsg) AccentTeal.copy(alpha = 0.45f) else AccentAmber.copy(alpha = 0.45f)
                    val textTint = if (isConnectedMsg) AccentTeal else MonoOffWhite
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(bannerColor)
                            .border(0.7.dp, borderTint, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = authStatusMessage,
                            color = textTint,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }
            }
        }
    }
}
