package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AmbientSoundscapeState
import com.example.model.SoundscapeTrack
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealSoft
import com.example.ui.theme.EditorialSans
import com.example.ui.theme.MonoBorderHairline
import com.example.ui.theme.MonoBorderStrong
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoPureBlack
import com.example.ui.theme.MonoPureWhite
import com.example.ui.theme.MonoSilver
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoSurfaceHighlight
import com.example.ui.theme.OpalActiveBorderBrush
import com.example.ui.theme.OpalMint
import com.example.ui.theme.OpalSpecularBorderBrush
import com.example.ui.theme.OpalViolet
import com.example.ui.theme.PrecisionMono
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AmbientSoundscapeDeck(
    soundscapeState: AmbientSoundscapeState,
    onSelectTrack: (SoundscapeTrack) -> Unit,
    onTogglePlay: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleSyncWithSession: (Boolean) -> Unit,
    isPowerSaveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val tracks = SoundscapeTrack.values()
    val trackRows = tracks.toList().chunked(2)

    OpalGlassSurface(
        shape = RoundedCornerShape(20.dp),
        highlighted = soundscapeState.isPlaying,
        modifier = modifier
            .fillMaxWidth()
            .testTag("ambient_soundscape_deck")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (soundscapeState.isPlaying) AccentTealSoft else MonoSurfaceElevated)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Ambient Soundscapes",
                            tint = if (soundscapeState.isPlaying) AccentTeal else MonoSilver,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Ambient Soundscapes",
                            color = MonoPureWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = EditorialSans
                        )
                        Text(
                            text = "${soundscapeState.selectedTrack.title} • ${soundscapeState.selectedTrack.subtitle}",
                            color = if (soundscapeState.isPlaying) AccentTeal else MonoMuted,
                            fontSize = 11.sp,
                            fontFamily = EditorialSans
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .opalSpringClickable(shape = CircleShape) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTogglePlay()
                        }
                        .background(
                            color = if (soundscapeState.isPlaying) AccentTeal else MonoPureWhite,
                            shape = CircleShape
                        )
                        .testTag("soundscape_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (soundscapeState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (soundscapeState.isPlaying) "Pause soundscape" else "Play soundscape",
                        tint = MonoPureBlack,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            SoundscapeSpectrumBars(
                isPlaying = soundscapeState.isPlaying,
                volume = soundscapeState.volume,
                isPowerSaveMode = isPowerSaveMode
            )

            // 2x2 Track Selection Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                trackRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { track ->
                            val isSelected = soundscapeState.selectedTrack == track
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .opalSpringClickable(shape = RoundedCornerShape(12.dp)) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTrack(track)
                                    }
                                    .background(
                                        color = if (isSelected) AccentTealSoft else MonoSurfaceElevated,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .border(
                                        width = if (isSelected) 1.dp else 0.7.dp,
                                        brush = if (isSelected) OpalActiveBorderBrush else OpalSpecularBorderBrush,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = track.title,
                                        color = if (isSelected) AccentTeal else MonoPureWhite,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        fontFamily = EditorialSans
                                    )
                                    Text(
                                        text = track.badge,
                                        color = if (isSelected) AccentTeal else MonoMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PrecisionMono
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Volume Control
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Soundscape Volume",
                    tint = MonoSilver,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = soundscapeState.volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = MonoPureWhite,
                        activeTrackColor = AccentTeal,
                        inactiveTrackColor = MonoSurfaceHighlight
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("soundscape_volume_slider")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${(soundscapeState.volume * 100).toInt()}%",
                    color = MonoPureWhite,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PrecisionMono,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            HorizontalDivider(color = MonoBorderHairline, thickness = 0.6.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-sync with Focus Sessions",
                        color = MonoPureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = EditorialSans
                    )
                    Text(
                        text = "Starts audio on focus start; pauses when you pause",
                        color = MonoMuted,
                        fontSize = 10.sp,
                        fontFamily = EditorialSans
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = soundscapeState.syncWithFocusSession,
                    onCheckedChange = onToggleSyncWithSession,
                    modifier = Modifier.testTag("soundscape_sync_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MonoPureBlack,
                        checkedTrackColor = AccentTeal,
                        uncheckedThumbColor = MonoSilver,
                        uncheckedTrackColor = MonoSurfaceHighlight,
                        uncheckedBorderColor = MonoBorderStrong
                    )
                )
            }
        }
    }
}

@Composable
fun CompactSoundscapeBar(
    soundscapeState: AmbientSoundscapeState,
    onCycleTrack: () -> Unit,
    onTogglePlay: () -> Unit,
    isPowerSaveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    OpalGlassSurface(
        shape = RoundedCornerShape(16.dp),
        elevated = true,
        highlighted = soundscapeState.isPlaying,
        modifier = modifier
            .fillMaxWidth()
            .testTag("compact_soundscape_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .opalSpringClickable(shape = RoundedCornerShape(10.dp)) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleTrack()
                    }
                    .padding(vertical = 2.dp)
                    .testTag("compact_soundscape_track_button")
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = "Cycle ambient soundscape",
                    tint = if (soundscapeState.isPlaying) AccentTeal else MonoSilver,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = soundscapeState.selectedTrack.title,
                        color = MonoPureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = EditorialSans
                    )
                    Text(
                        text = if (soundscapeState.isPlaying) "Playing • Tap to switch" else "Tap to switch soundscape",
                        color = if (soundscapeState.isPlaying) AccentTeal else MonoMuted,
                        fontSize = 10.sp,
                        fontFamily = EditorialSans
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            SoundscapeSpectrumBars(
                isPlaying = soundscapeState.isPlaying,
                volume = soundscapeState.volume,
                barCount = 6,
                isPowerSaveMode = isPowerSaveMode,
                modifier = Modifier.width(46.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                color = if (soundscapeState.isPlaying) AccentTeal else MonoPureWhite,
                shape = CircleShape,
                modifier = Modifier
                    .size(38.dp)
                    .minimumInteractiveComponentSize()
                    .opalSpringClickable(shape = CircleShape) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTogglePlay()
                    }
                    .testTag("compact_soundscape_toggle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (soundscapeState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (soundscapeState.isPlaying) "Pause audio" else "Play audio",
                        tint = MonoPureBlack,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundscapeSpectrumBars(
    isPlaying: Boolean,
    volume: Float,
    barCount: Int = 14,
    isPowerSaveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val phase = if (isPlaying && !isPowerSaveMode) {
        val transition = rememberInfiniteTransition(label = "soundscape_spectrum")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spectrum_phase"
        )
        value
    } else {
        0.5f
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val baseRatio = if (isPlaying) {
                val wave = 0.5f + 0.5f * sin(phase + i * 0.72f)
                (0.24f + wave * 0.76f * (0.45f + 0.55f * volume)).coerceIn(0.18f, 1f)
            } else {
                0.2f
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height((22f * baseRatio).dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        brush = if (isPlaying) {
                            Brush.verticalGradient(listOf(OpalMint, AccentTeal, OpalViolet))
                        } else {
                            Brush.verticalGradient(listOf(MonoBorderStrong, MonoSurfaceHighlight))
                        }
                    )
            )
        }
    }
}
