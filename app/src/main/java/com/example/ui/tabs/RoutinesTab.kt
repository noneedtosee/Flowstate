package com.example.ui.tabs

import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppItem
import com.example.model.Routine
import com.example.model.RoutineCategory
import com.example.model.RoutineDifficulty
import com.example.ui.components.AppPackageIcon
import com.example.ui.components.OpalBorderlessHeroHeader
import com.example.ui.components.OpalGlassSurface
import com.example.ui.components.OpalPrimaryPillButton
import com.example.ui.components.OpalStaggeredReveal
import com.example.ui.components.opalSpringClickable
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
import com.example.ui.theme.MonoVoid
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalGlassCard
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono
import java.util.Locale

private val ROUTINE_DAY_CHIPS = listOf(
    1 to "M",
    2 to "T",
    3 to "W",
    4 to "T",
    5 to "F",
    6 to "S",
    7 to "S"
)

@Composable
fun RoutinesTab(
    routines: List<Routine>,
    apps: List<AppItem>,
    onToggleRoutine: (String, Boolean) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onAddRoutine: (Routine) -> Unit,
    onRefreshApps: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedCategoryFilter by remember { mutableStateOf<RoutineCategory?>(null) }
    var editorTargetRoutine by remember { mutableStateOf<Routine?>(null) }
    var isCreatingNewRoutine by remember { mutableStateOf(false) }

    val appsByPackage = remember(apps) { apps.associateBy { it.packageName } }

    val filteredRoutines = remember(routines, selectedCategoryFilter) {
        if (selectedCategoryFilter == null) routines
        else routines.filter { it.category == selectedCategoryFilter }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("routines_tab"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OpalBorderlessHeroHeader(
            eyebrow = "SCHEDULES",
            title = "Routine Curfews",
            trailing = {
                OpalPrimaryPillButton(
                    onClick = {
                        val defaultBlocked = apps
                            .filter { it.isDistracting || it.isBlocked }
                            .map { it.packageName }
                            .toSet()
                        isCreatingNewRoutine = true
                        editorTargetRoutine = Routine(
                            id = "R_${System.currentTimeMillis()}",
                            name = "Focus Block ${routines.size + 1}",
                            category = RoutineCategory.DEEP_WORK,
                            difficulty = RoutineDifficulty.BALANCED,
                            isEnabled = true,
                            startHour = 14,
                            startMinute = 0,
                            endHour = 16,
                            endMinute = 0,
                            daysOfWeek = setOf(1, 2, 3, 4, 5, 6, 7),
                            blockedAppPackageNames = defaultBlocked
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("routines_new_block_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Routine",
                        tint = MonoPureBlack,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "New Routine",
                        color = MonoPureBlack,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                }
            }
        )

        // Scrollable Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val allSelected = selectedCategoryFilter == null
            Box(
                modifier = Modifier
                    .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                        selectedCategoryFilter = null
                    }
                    .background(
                        color = if (allSelected) MonoPureWhite else OpalGlassCard,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .border(
                        width = 0.65.dp,
                        color = if (allSelected) MonoPureWhite else MonoBorderHairline,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 13.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "All",
                    color = if (allSelected) MonoPureBlack else MonoSilver,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = EditorialSans
                )
            }

            RoutineCategory.values().forEach { cat ->
                val isSelected = selectedCategoryFilter == cat
                Box(
                    modifier = Modifier
                        .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                            selectedCategoryFilter = cat
                        }
                        .background(
                            color = if (isSelected) MonoPureWhite else OpalGlassCard,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = 0.65.dp,
                            color = if (isSelected) MonoPureWhite else MonoBorderHairline,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 13.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = cat.displayName,
                        color = if (isSelected) MonoPureBlack else MonoSilver,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                }
            }
        }

        if (filteredRoutines.isEmpty()) {
            OpalGlassSurface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(OpalGlassCardElevated)
                            .border(0.75.dp, OpalSpecularBorderBrush, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "No routines",
                            tint = AccentTeal,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = "No routines in this category",
                        color = MonoPureWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                    Text(
                        text = "Tap New Routine to set a schedule and pick apps to block.",
                        color = MonoMuted,
                        fontSize = 12.sp,
                        fontFamily = EditorialSans
                    )
                }
            }
        }

        filteredRoutines.forEachIndexed { index, routine ->
            val selectedAppEntries = remember(routine.blockedAppPackageNames, appsByPackage) {
                routine.blockedAppPackageNames.map { pkg ->
                    pkg to (appsByPackage[pkg]?.appName ?: pkg.substringAfterLast('.').replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                    })
                }.sortedBy { it.second }
            }

            OpalStaggeredReveal(index = index) {
                OpalGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    elevated = routine.isEnabled,
                    highlighted = routine.isEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .opalSpringClickable(shape = RoundedCornerShape(22.dp)) {
                            isCreatingNewRoutine = false
                            editorTargetRoutine = routine
                        }
                        .testTag("routine_card_${routine.id}")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (routine.isEnabled) AccentTeal else MonoDim)
                                )
                                Text(
                                    text = routine.category.displayName,
                                    color = MonoMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = EditorialSans
                                )
                                Surface(
                                    color = if (routine.isEnabled) AccentTealSoft else OpalGlassCardElevated,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        0.7.dp,
                                        if (routine.isEnabled) AccentTeal.copy(alpha = 0.45f) else MonoBorderHairline
                                    )
                                ) {
                                    Text(
                                        text = routine.difficulty.displayName,
                                        color = if (routine.isEnabled) AccentTeal else MonoSilver,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = EditorialSans,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Switch(
                                checked = routine.isEnabled,
                                onCheckedChange = { onToggleRoutine(routine.id, it) },
                                modifier = Modifier.testTag("routine_switch_${routine.id}"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MonoPureBlack,
                                    checkedTrackColor = AccentTeal,
                                    uncheckedThumbColor = MonoSilver,
                                    uncheckedTrackColor = OpalGlassCardElevated,
                                    uncheckedBorderColor = MonoBorderStrong
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = routine.name,
                            color = MonoPureWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = BrandDisplay
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = "Time",
                                    tint = if (routine.isEnabled) AccentTeal else MonoMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = routine.formattedTimeRange,
                                    color = MonoPureWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono
                                )
                            }

                            // Visual 7-day active dot strip
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ROUTINE_DAY_CHIPS.forEach { (dayInt, letter) ->
                                    val active = routine.daysOfWeek.contains(dayInt)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    active && routine.isEnabled -> AccentTealSoft
                                                    active -> OpalGlassCardElevated
                                                    else -> MonoVoid
                                                }
                                            )
                                            .border(
                                                0.65.dp,
                                                when {
                                                    active && routine.isEnabled -> AccentTeal.copy(alpha = 0.6f)
                                                    active -> MonoBorderStrong
                                                    else -> MonoBorderHairline
                                                },
                                                CircleShape
                                            )
                                    ) {
                                        Text(
                                            text = letter,
                                            color = when {
                                                active && routine.isEnabled -> AccentTeal
                                                active -> MonoPureWhite
                                                else -> MonoDim
                                            },
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = PrecisionMono
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Selected Apps Summary Strip
                        OpalGlassSurface(
                            elevated = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = "Blocked apps",
                                            tint = if (selectedAppEntries.isNotEmpty() && routine.isEnabled) AccentTeal else MonoPureWhite,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (selectedAppEntries.isEmpty()) {
                                                "No apps selected"
                                            } else {
                                                "${selectedAppEntries.size} blocked"
                                            },
                                            color = if (selectedAppEntries.isEmpty()) MonoMuted else MonoPureWhite,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = EditorialSans
                                        )
                                    }

                                    Text(
                                        text = "Edit apps",
                                        color = MonoMuted,
                                        fontSize = 10.sp,
                                        fontFamily = EditorialSans
                                    )
                                }

                                if (selectedAppEntries.isNotEmpty()) {
                                    val preview = selectedAppEntries.take(3)
                                    val extraCount = (selectedAppEntries.size - preview.size).coerceAtLeast(0)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        preview.forEach { (pkg, appName) ->
                                            Surface(
                                                color = MonoVoid,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(0.6.dp, MonoBorderHairline)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                                ) {
                                                    AppPackageIcon(
                                                        packageName = pkg,
                                                        appName = appName,
                                                        size = 16.dp,
                                                        cornerRadius = 5.dp
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text(
                                                        text = appName,
                                                        color = MonoSilver,
                                                        fontSize = 11.sp,
                                                        fontFamily = EditorialSans,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        if (extraCount > 0) {
                                            Text(
                                                text = "+$extraCount",
                                                color = AccentTeal,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = PrecisionMono
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tap card to customize",
                                color = MonoMuted,
                                fontSize = 11.sp,
                                fontFamily = EditorialSans
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        isCreatingNewRoutine = false
                                        editorTargetRoutine = routine
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("routine_edit_button_${routine.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Routine",
                                        tint = AccentTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteRoutine(routine.id) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("routine_delete_button_${routine.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Routine",
                                        tint = MonoMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val editingRoutine = editorTargetRoutine
    if (editingRoutine != null) {
        RoutineEditorModal(
            initialRoutine = editingRoutine,
            isNew = isCreatingNewRoutine,
            installedApps = apps,
            onRefreshApps = onRefreshApps,
            onDismiss = { editorTargetRoutine = null },
            onDelete = if (!isCreatingNewRoutine) {
                {
                    onDeleteRoutine(editingRoutine.id)
                    editorTargetRoutine = null
                }
            } else null,
            onSave = { updated ->
                onAddRoutine(updated)
                editorTargetRoutine = null
            }
        )
    }
}

@Composable
private fun RoutineEditorModal(
    initialRoutine: Routine,
    isNew: Boolean,
    installedApps: List<AppItem>,
    onRefreshApps: () -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (Routine) -> Unit
) {
    val context = LocalContext.current
    var name by remember(initialRoutine.id) { mutableStateOf(initialRoutine.name) }
    var category by remember(initialRoutine.id) { mutableStateOf(initialRoutine.category) }
    var difficulty by remember(initialRoutine.id) { mutableStateOf(initialRoutine.difficulty) }
    var startHour by remember(initialRoutine.id) { mutableIntStateOf(initialRoutine.startHour) }
    var startMinute by remember(initialRoutine.id) { mutableIntStateOf(initialRoutine.startMinute) }
    var endHour by remember(initialRoutine.id) { mutableIntStateOf(initialRoutine.endHour) }
    var endMinute by remember(initialRoutine.id) { mutableIntStateOf(initialRoutine.endMinute) }
    var selectedDays by remember(initialRoutine.id) {
        mutableStateOf(initialRoutine.daysOfWeek.ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) })
    }
    var selectedPackages by remember(initialRoutine.id) {
        mutableStateOf(initialRoutine.blockedAppPackageNames)
    }
    var appSearchQuery by remember(initialRoutine.id) { mutableStateOf("") }

    val sortedAndFilteredApps = remember(installedApps, appSearchQuery, selectedPackages) {
        installedApps
            .filter { app ->
                appSearchQuery.isBlank() ||
                    app.appName.contains(appSearchQuery.trim(), ignoreCase = true) ||
                    app.packageName.contains(appSearchQuery.trim(), ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<AppItem> { selectedPackages.contains(it.packageName) }
                    .thenByDescending { it.isDistracting }
                    .thenBy { it.appName.lowercase(Locale.getDefault()) }
            )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        OpalGlassSurface(
            elevated = true,
            highlighted = true,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .padding(vertical = 16.dp)
                .testTag("routine_editor_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // Modal Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isNew) "CREATE ROUTINE" else "EDIT ROUTINE",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            letterSpacing = 1.1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isNew) "New Scheduled Block" else "Schedule & Blocked Apps",
                            color = MonoPureWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("routine_editor_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Editor",
                            tint = MonoSilver
                        )
                    }
                }

                HorizontalDivider(color = MonoBorderHairline, modifier = Modifier.padding(vertical = 10.dp))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Name Field
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ROUTINE NAME",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            placeholder = {
                                Text("e.g., Study Lock", color = MonoDim, fontFamily = EditorialSans)
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentTeal,
                                unfocusedBorderColor = MonoBorderHairline,
                                focusedTextColor = MonoPureWhite,
                                unfocusedTextColor = MonoPureWhite,
                                cursorColor = AccentTeal
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("routine_editor_name_input")
                        )
                    }

                    // Category Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "CATEGORY",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RoutineCategory.values().forEach { cat ->
                                val selected = category == cat
                                Box(
                                    modifier = Modifier
                                        .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                                            category = cat
                                        }
                                        .background(
                                            color = if (selected) AccentTealSoft else OpalGlassCard,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .border(
                                            width = 0.85.dp,
                                            brush = if (selected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .padding(horizontal = 11.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = cat.displayName.uppercase(),
                                        color = if (selected) MonoPureWhite else MonoSilver,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PrecisionMono
                                    )
                                }
                            }
                        }
                    }

                    // Difficulty / Lock Strength
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "BLOCKING STRICTNESS",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoutineDifficulty.values().forEach { diff ->
                                val selected = difficulty == diff
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                                            difficulty = diff
                                        }
                                        .background(
                                            color = if (selected) AccentTealSoft else OpalGlassCard,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .border(
                                            width = 0.9.dp,
                                            brush = if (selected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .testTag("routine_difficulty_${diff.name}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = diff.displayName.uppercase(),
                                        color = if (selected) AccentTeal else MonoSilver,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = PrecisionMono,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Schedule Start / End Time
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "SCHEDULE WINDOW (TAP TIME TO PICK)",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TimeSlotEditorCard(
                                label = "START TIME",
                                hour = startHour,
                                minute = startMinute,
                                testTag = "routine_start_time_button",
                                onOpenPicker = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            startHour = h
                                            startMinute = m
                                        },
                                        startHour,
                                        startMinute,
                                        true
                                    ).show()
                                },
                                onStepMinutes = { delta ->
                                    val (nh, nm) = shiftMinutes(startHour, startMinute, delta)
                                    startHour = nh
                                    startMinute = nm
                                },
                                modifier = Modifier.weight(1f)
                            )

                            TimeSlotEditorCard(
                                label = "END TIME",
                                hour = endHour,
                                minute = endMinute,
                                testTag = "routine_end_time_button",
                                onOpenPicker = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            endHour = h
                                            endMinute = m
                                        },
                                        endHour,
                                        endMinute,
                                        true
                                    ).show()
                                },
                                onStepMinutes = { delta ->
                                    val (nh, nm) = shiftMinutes(endHour, endMinute, delta)
                                    endHour = nh
                                    endMinute = nm
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Active Days Selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ACTIVE DAYS",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ROUTINE_DAY_CHIPS.forEach { (dayInt, letter) ->
                                val isSelected = selectedDays.contains(dayInt)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .opalSpringClickable(shape = CircleShape) {
                                            selectedDays = if (isSelected && selectedDays.size > 1) {
                                                selectedDays - dayInt
                                            } else {
                                                selectedDays + dayInt
                                            }
                                        }
                                        .background(if (isSelected) MonoPureWhite else OpalGlassCard, CircleShape)
                                        .border(
                                            0.8.dp,
                                            if (isSelected) MonoPureWhite else MonoBorderHairline,
                                            CircleShape
                                        )
                                        .testTag("routine_day_$dayInt")
                                ) {
                                    Text(
                                        text = letter,
                                        color = if (isSelected) MonoPureBlack else MonoMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = PrecisionMono
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MonoBorderHairline)

                    // Select Apps to Block Section
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Apps,
                                    contentDescription = "Installed Apps",
                                    tint = AccentTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "APPS TO BLOCK (${selectedPackages.size})",
                                    color = MonoPureWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PrecisionMono
                                )
                            }

                            Surface(
                                color = OpalGlassCardElevated,
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(0.6.dp, MonoBorderHairline),
                                modifier = Modifier
                                    .clickable { onRefreshApps() }
                                    .testTag("routine_editor_refresh_apps")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh device apps",
                                        tint = AccentTeal,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "SYNC",
                                        color = MonoPureWhite,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PrecisionMono
                                    )
                                }
                            }
                        }

                        // Quick Selection Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuickSelectPill(
                                label = "DISTRACTING",
                                testTag = "routine_select_distracting_apps",
                                onClick = {
                                    selectedPackages = installedApps
                                        .filter { it.isDistracting }
                                        .map { it.packageName }
                                        .toSet()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            QuickSelectPill(
                                label = "SELECT ALL",
                                testTag = "routine_select_all_apps",
                                onClick = {
                                    selectedPackages = installedApps.map { it.packageName }.toSet()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            QuickSelectPill(
                                label = "CLEAR",
                                testTag = "routine_clear_apps",
                                onClick = { selectedPackages = emptySet() },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = appSearchQuery,
                            onValueChange = { appSearchQuery = it },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search apps",
                                    tint = MonoMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            placeholder = {
                                Text(
                                    "Search installed apps on phone...",
                                    color = MonoDim,
                                    fontSize = 13.sp,
                                    fontFamily = EditorialSans
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentTeal,
                                unfocusedBorderColor = MonoBorderHairline,
                                focusedTextColor = MonoPureWhite,
                                unfocusedTextColor = MonoPureWhite,
                                cursorColor = AccentTeal
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("routine_editor_app_search")
                        )

                        if (sortedAndFilteredApps.isEmpty()) {
                            Surface(
                                color = OpalGlassCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.6.dp, MonoBorderHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (installedApps.isEmpty()) {
                                        "No installed apps detected yet. Tap SYNC above to scan device apps."
                                    } else {
                                        "No installed apps match \"$appSearchQuery\"."
                                    },
                                    color = MonoMuted,
                                    fontSize = 12.sp,
                                    fontFamily = EditorialSans,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                sortedAndFilteredApps.forEach { app ->
                                    val isChecked = selectedPackages.contains(app.packageName)
                                    Surface(
                                        color = if (isChecked) AccentTealSoft.copy(alpha = 0.72f) else OpalGlassCard,
                                        shape = RoundedCornerShape(13.dp),
                                        border = BorderStroke(
                                            0.85.dp,
                                            if (isChecked) OpalActiveBorderBrush else OpalSpecularBorderBrush
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                selectedPackages = if (isChecked) {
                                                    selectedPackages - app.packageName
                                                } else {
                                                    selectedPackages + app.packageName
                                                }
                                            }
                                            .testTag("routine_app_row_${app.packageName}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                AppPackageIcon(
                                                    packageName = app.packageName,
                                                    appName = app.appName,
                                                    size = 34.dp,
                                                    cornerRadius = 10.dp,
                                                    showStatusDot = isChecked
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
                                                        Surface(
                                                            color = MonoVoid,
                                                            shape = RoundedCornerShape(5.dp),
                                                            border = BorderStroke(0.5.dp, MonoBorderHairline)
                                                        ) {
                                                            Text(
                                                                text = app.category.displayName.uppercase(),
                                                                color = MonoMuted,
                                                                fontSize = 8.sp,
                                                                fontFamily = PrecisionMono,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = app.packageName,
                                                        color = MonoDim,
                                                        fontSize = 10.sp,
                                                        fontFamily = PrecisionMono,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { checked ->
                                                    selectedPackages = if (checked) {
                                                        selectedPackages + app.packageName
                                                    } else {
                                                        selectedPackages - app.packageName
                                                    }
                                                },
                                                modifier = Modifier.testTag("routine_app_checkbox_${app.packageName}"),
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = AccentTeal,
                                                    uncheckedColor = MonoMuted,
                                                    checkmarkColor = MonoPureBlack
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MonoBorderHairline, modifier = Modifier.padding(vertical = 12.dp))

                // Modal Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(48.dp)
                                .border(0.8.dp, MonoBorderHairline, RoundedCornerShape(10.dp))
                                .testTag("routine_editor_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Routine",
                                tint = MonoSilver,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, MonoBorderHairline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = OpalGlassCardElevated,
                            contentColor = MonoSilver
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("routine_editor_cancel_button")
                    ) {
                        Text(
                            text = "CANCEL",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono
                        )
                    }

                    Button(
                        onClick = {
                            val trimmedName = name.trim().ifEmpty { "Focus Block" }
                            onSave(
                                initialRoutine.copy(
                                    name = trimmedName,
                                    category = category,
                                    difficulty = difficulty,
                                    startHour = startHour,
                                    startMinute = startMinute,
                                    endHour = endHour,
                                    endMinute = endMinute,
                                    daysOfWeek = selectedDays,
                                    blockedAppPackageNames = selectedPackages
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MonoPureWhite,
                            contentColor = MonoPureBlack
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("routine_editor_save_button")
                    ) {
                        Text(
                            text = if (isNew) "CREATE BLOCK" else "SAVE CHANGES",
                            fontSize = 11.sp,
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
private fun TimeSlotEditorCard(
    label: String,
    hour: Int,
    minute: Int,
    testTag: String,
    onOpenPicker: () -> Unit,
    onStepMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    OpalGlassSurface(
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                color = MonoMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PrecisionMono
            )
            Surface(
                color = OpalGlassCardElevated,
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(0.8.dp, OpalSpecularBorderBrush),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onOpenPicker() }
                    .testTag(testTag)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = String.format(Locale.getDefault(), "%02d:%02d", hour, minute),
                        color = MonoPureWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = MonoVoid,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.6.dp, MonoBorderHairline),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onStepMinutes(-15) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                        Text("-15M", color = MonoSilver, fontSize = 9.sp, fontFamily = PrecisionMono)
                    }
                }
                Surface(
                    color = MonoVoid,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.6.dp, MonoBorderHairline),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onStepMinutes(15) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                        Text("+15M", color = MonoSilver, fontSize = 9.sp, fontFamily = PrecisionMono)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSelectPill(
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OpalGlassCard,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(0.7.dp, MonoBorderHairline),
        modifier = modifier
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                color = MonoSilver,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PrecisionMono,
                maxLines = 1
            )
        }
    }
}

private fun shiftMinutes(hour: Int, minute: Int, deltaMinutes: Int): Pair<Int, Int> {
    val total = ((hour * 60 + minute + deltaMinutes) % 1440 + 1440) % 1440
    return (total / 60) to (total % 60)
}
