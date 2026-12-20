package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EMERGENCY_OVERRIDE_PRESET_REASONS
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralSoft
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoDim
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurface
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalGlassCardElevated
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalPrismLinearBrush
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.PrecisionMono

@Composable
fun DualAllowanceMetersStrip(
    dayPassesRemaining: Int,
    totalDailyPasses: Int,
    emergencyOverridesRemaining: Int,
    maxDailyEmergencyOverrides: Int,
    passesSubtitle: String = "Timed breaks",
    overridesSubtitle: String = "Urgent • No limit",
    passesTestTag: String? = null,
    overridesTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    val safePassesTotal = totalDailyPasses.coerceAtLeast(1)
    val safeOverridesTotal = maxDailyEmergencyOverrides.coerceAtLeast(1)
    val hasPasses = dayPassesRemaining > 0
    val hasOverrides = emergencyOverridesRemaining > 0

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AllowanceMeterTile(
            title = "Day Passes",
            subtitle = passesSubtitle,
            remaining = dayPassesRemaining.coerceIn(0, safePassesTotal),
            total = safePassesTotal,
            icon = Icons.Default.HourglassBottom,
            iconContentDescription = "Daily Break Passes",
            accentColor = if (hasPasses) AccentTeal else AccentCoral,
            softBgColor = if (hasPasses) AccentTealSoft else AccentCoralSoft,
            activeFillBrush = OpalPrismLinearBrush,
            valueTestTag = passesTestTag,
            modifier = Modifier.weight(1f)
        )

        AllowanceMeterTile(
            title = "Overrides",
            subtitle = overridesSubtitle,
            remaining = emergencyOverridesRemaining.coerceIn(0, safeOverridesTotal),
            total = safeOverridesTotal,
            icon = Icons.Default.Warning,
            iconContentDescription = "Daily Emergency Overrides",
            accentColor = if (hasOverrides) AccentAmber else AccentCoral,
            softBgColor = AccentCoralSoft,
            activeFillBrush = Brush.horizontalGradient(listOf(AccentCoral, AccentAmber)),
            valueTestTag = overridesTestTag,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AllowanceMeterTile(
    title: String,
    subtitle: String,
    remaining: Int,
    total: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconContentDescription: String,
    accentColor: Color,
    softBgColor: Color,
    activeFillBrush: Brush,
    valueTestTag: String?,
    modifier: Modifier = Modifier
) {
    val isExhausted = remaining <= 0
    val tileBorder = if (isExhausted) {
        Brush.linearGradient(listOf(AccentCoral.copy(alpha = 0.65f), AccentCoral.copy(alpha = 0.25f)))
    } else {
        OpalSpecularBorderBrush
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(MonoSurface)
            .border(0.75.dp, tileBorder, RoundedCornerShape(15.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(softBgColor)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = iconContentDescription,
                        tint = accentColor,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    color = MonoPureWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = EditorialSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "$remaining/$total",
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PrecisionMono,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = if (valueTestTag != null) Modifier.testTag(valueTestTag) else Modifier
            )
        }

        // Proportional Pip Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(total) { idx ->
                val isActive = idx < remaining
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            brush = if (isActive) {
                                activeFillBrush
                            } else {
                                Brush.horizontalGradient(listOf(MonoSurfaceHighlight, MonoSurfaceHighlight))
                            }
                        )
                )
            }
        }

        Text(
            text = if (isExhausted) "Resets at midnight" else subtitle,
            color = if (isExhausted) AccentCoral else MonoMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = EditorialSans,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmergencyOverrideTogglePill(
    remainingToday: Int,
    maxDaily: Int,
    expanded: Boolean,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasRemaining = remainingToday > 0
    val badgeColor = if (hasRemaining) AccentAmber else AccentCoral

    OpalSecondaryPillButton(
        onClick = onClick,
        enabled = enabled,
        highlighted = expanded,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(AccentCoralSoft)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Emergency Override",
                tint = AccentCoral,
                modifier = Modifier.size(13.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Manual Emergency Override",
            color = if (hasRemaining) MonoPureWhite else AccentCoral,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = EditorialSans,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Surface(
            color = AccentCoralSoft,
            shape = RoundedCornerShape(7.dp),
            border = BorderStroke(0.65.dp, badgeColor.copy(alpha = 0.55f))
        ) {
            Text(
                text = "$remainingToday/$maxDaily",
                color = badgeColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PrecisionMono,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = "Toggle Emergency Override",
            tint = MonoSilver,
            modifier = Modifier.size(17.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmergencyOverrideDrawerContent(
    appDisplayName: String,
    remainingToday: Int,
    maxDaily: Int,
    selectedChip: String?,
    reasonText: String,
    errorText: String?,
    isHolding: Boolean,
    holdProgress: Float,
    canInteract: Boolean,
    exhaustedMessage: String,
    testTagPrefix: String,
    onChipSelected: (String) -> Unit,
    onReasonChanged: (String) -> Unit,
    onHoldingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val trimmedLength = reasonText.trim().length
    val hasValidReason = trimmedLength >= 4
    val canHold = remainingToday > 0 && hasValidReason && canInteract
    val emergencyOptions = remember { EMERGENCY_OVERRIDE_PRESET_REASONS + "Other" }

    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        elevated = true,
        borderColor = AccentCoral,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Drawer Header + Allowance Badge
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
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(AccentCoralSoft)
                            .border(0.65.dp, AccentCoral.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Urgent Override",
                            tint = AccentCoral,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Urgent Access",
                            color = MonoPureWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "No Day Pass • No daily limit",
                            color = MonoMuted,
                            fontSize = 10.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Surface(
                    color = AccentCoralSoft,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        0.7.dp,
                        (if (remainingToday > 0) AccentAmber else AccentCoral).copy(alpha = 0.6f)
                    )
                ) {
                    Text(
                        text = "$remainingToday / $maxDaily LEFT",
                        color = if (remainingToday > 0) AccentAmber else AccentCoral,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PrecisionMono,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (remainingToday > 0) {
                Text(
                    text = "Reserve for genuine emergencies. Pick a reason below (min 4 chars) and hold 3 seconds to unlock $appDisplayName until you re-shield it.",
                    color = MonoSilver,
                    fontSize = 12.sp,
                    fontFamily = EditorialSans,
                    lineHeight = 17.sp
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    emergencyOptions.forEachIndexed { idx, option ->
                        val isSelected = selectedChip == option
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 40.dp)
                                .opalSpringClickable(
                                    enabled = canInteract,
                                    shape = RoundedCornerShape(11.dp)
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onChipSelected(option)
                                }
                                .background(
                                    color = if (isSelected) AccentCoralSoft else OpalGlassCardElevated,
                                    shape = RoundedCornerShape(11.dp)
                                )
                                .border(
                                    width = if (isSelected) 0.9.dp else 0.65.dp,
                                    brush = if (isSelected) {
                                        Brush.linearGradient(listOf(AccentCoral, AccentAmber))
                                    } else {
                                        OpalSpecularBorderBrush
                                    },
                                    shape = RoundedCornerShape(11.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("${testTagPrefix}_emergency_reason_chip_$idx")
                        ) {
                            Text(
                                text = option,
                                color = if (isSelected) MonoPureWhite else MonoSilver,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = EditorialSans
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Short emergency reason",
                            color = MonoSilver,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = if (hasValidReason) "$trimmedLength chars • Ready" else "$trimmedLength/4 min",
                            color = if (hasValidReason) OpalMint else MonoMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PrecisionMono,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }

                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = onReasonChanged,
                        singleLine = true,
                        enabled = canInteract,
                        placeholder = {
                            Text(
                                text = "e.g., Family call, OTP login, exam notice...",
                                color = MonoDim,
                                fontSize = 12.sp,
                                fontFamily = EditorialSans
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (hasValidReason) OpalMint else AccentCoral,
                            unfocusedBorderColor = if (hasValidReason) OpalMint.copy(alpha = 0.55f) else MonoBorderHairline,
                            focusedTextColor = MonoPureWhite,
                            unfocusedTextColor = MonoPureWhite,
                            cursorColor = AccentCoral
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagPrefix}_emergency_reason_input")
                    )
                }

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText,
                        color = AccentCoral,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = EditorialSans
                    )
                }

                val holdSecondsLeft = (((1f - holdProgress) * 3f) + 0.99f)
                    .toInt()
                    .coerceIn(1, 3)

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(CircleShape)
                        .background(
                            if (canHold) AccentCoralSoft else MonoSurfaceHighlight
                        )
                        .border(
                            width = 0.95.dp,
                            brush = if (canHold) {
                                Brush.horizontalGradient(listOf(AccentCoral, AccentAmber))
                            } else {
                                Brush.horizontalGradient(listOf(MonoBorderHairline, MonoBorderHairline))
                            },
                            shape = CircleShape
                        )
                        .semantics {
                            contentDescription = "Hold 3 seconds to confirm emergency override"
                        }
                        .pointerInput(canHold) {
                            if (!canHold) return@pointerInput
                            detectTapGestures(
                                onPress = {
                                    onHoldingChanged(true)
                                    try {
                                        tryAwaitRelease()
                                    } finally {
                                        onHoldingChanged(false)
                                    }
                                }
                            )
                        }
                        .testTag("${testTagPrefix}_emergency_hold_button")
                ) {
                    if (holdProgress > 0f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight()
                                .fillMaxWidth(holdProgress.coerceIn(0f, 1f))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(AccentCoral, AccentAmber)
                                    )
                                )
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockOpen,
                            contentDescription = null,
                            tint = if (canHold) MonoPureWhite else MonoMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                !hasValidReason -> "Enter reason (4+ chars) to unlock"
                                isHolding -> "Keep Holding (${holdSecondsLeft}s)..."
                                else -> "Hold 3s to Emergency Unlock"
                            },
                            color = if (canHold) MonoPureWhite else MonoMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AccentCoralSoft)
                        .border(0.7.dp, AccentCoral.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = exhaustedMessage,
                        color = AccentCoral,
                        fontSize = 12.sp,
                        fontFamily = EditorialSans,
                        lineHeight = 18.sp,
                        modifier = Modifier.testTag("${testTagPrefix}_emergency_limit_reached_text")
                    )
                }
            }
        }
    }
}
