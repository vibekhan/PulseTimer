package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.entity.QuickTimerPresetEntity
import com.example.model.ActiveSessionType
import com.example.model.SoundPreset
import com.example.model.TimerPhase
import com.example.model.formatDurationMillis
import com.example.model.formatSecondsCompact
import com.example.model.formatSoundDisplay
import com.example.service.ActiveTimerUiState
import com.example.ui.components.NumberStepperRow
import com.example.ui.components.SoundPickerDialog
import com.example.ui.components.SoundSelectorRow
import com.example.ui.components.TimerArcGauge

@Composable
fun QuickTimerScreen(
    quickPresets: List<QuickTimerPresetEntity>,
    activeTimer: ActiveTimerUiState,
    defaultSound: SoundPreset,
    defaultCustomUri: String?,
    defaultCustomTitle: String?,
    onStartQuickTimer: (
        label: String,
        durationSeconds: Int,
        repeatCount: Int,
        repeatGapMinutes: Int,
        soundPresetId: String,
        customSoundUri: String?,
        customSoundTitle: String?,
        saveToHistory: Boolean
    ) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onStop: () -> Unit,
    onDeletePreset: (QuickTimerPresetEntity) -> Unit,
    onPreviewSound: (presetId: String, customUri: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val isQuickActive = activeTimer.sessionType == ActiveSessionType.QUICK_TIMER

    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(1) }
    var seconds by remember { mutableIntStateOf(30) }
    var label by remember { mutableStateOf("") }
    var repeatEnabled by remember { mutableStateOf(false) }
    var repeatCount by remember { mutableIntStateOf(3) }
    var repeatGapMinutes by remember { mutableIntStateOf(2) }
    var soundId by remember(defaultSound) { mutableStateOf(defaultSound.id) }
    var customUri by remember(defaultCustomUri) { mutableStateOf(defaultCustomUri) }
    var customTitle by remember(defaultCustomTitle) { mutableStateOf(defaultCustomTitle) }
    var showSoundDialog by remember { mutableStateOf(false) }

    val configuredSeconds = (hours * 3600) + (minutes * 60) + seconds

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isQuickActive) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            TimerArcGauge(
                                progress = activeTimer.progress,
                                timeText = formatDurationMillis(activeTimer.remainingMillis),
                                phase = activeTimer.phase,
                                subtitle = activeTimer.title,
                                metaBadge = if (activeTimer.totalRepeats > 1) {
                                    "Repeat ${activeTimer.currentRepeat} of ${activeTimer.totalRepeats}"
                                } else {
                                    activeTimer.nextPhaseLabel
                                },
                                isRunning = activeTimer.isRunning,
                                isFinalCountdown = activeTimer.isRunning && activeTimer.remainingMillis in 1..3000L,
                                modifier = Modifier.fillMaxWidth(0.76f)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = onReset,
                                    modifier = Modifier.size(52.dp),
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Rounded.Replay, contentDescription = "Reset timer")
                                }

                                FilledIconButton(
                                    onClick = {
                                        when {
                                            activeTimer.isComplete -> onStop()
                                            activeTimer.isRunning -> onPause()
                                            else -> onResume()
                                        }
                                    },
                                    modifier = Modifier.size(72.dp).testTag("quick_play_pause_button"),
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (activeTimer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (activeTimer.isRunning) "Pause" else "Resume",
                                        modifier = Modifier.size(34.dp)
                                    )
                                }

                                FilledTonalIconButton(
                                    onClick = onStop,
                                    modifier = Modifier.size(52.dp).testTag("quick_stop_button"),
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop timer")
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Quick Countdown",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // H / M / S Steppers
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TimeUnitCard("HRS", hours, { hours = (hours - 1).coerceAtLeast(0) }, { hours = (hours + 1).coerceAtMost(23) }, Modifier.weight(1f))
                                TimeUnitCard("MIN", minutes, { minutes = (minutes - 1).coerceAtLeast(0) }, { minutes = (minutes + 1).coerceAtMost(59) }, Modifier.weight(1f))
                                TimeUnitCard("SEC", seconds, { seconds = (seconds - 5).coerceAtLeast(0) }, { seconds = (seconds + 5).coerceAtMost(55) }, Modifier.weight(1f))
                            }

                            // Quick chips
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val quickOptions = listOf(
                                    "30s" to 30,
                                    "45s" to 45,
                                    "1m" to 60,
                                    "2m" to 120,
                                    "3m" to 180,
                                    "5m" to 300,
                                    "10m" to 600,
                                    "15m" to 900
                                )
                                quickOptions.forEach { (chipLabel, totalSec) ->
                                    FilterChip(
                                        selected = configuredSeconds == totalSec,
                                        onClick = {
                                            hours = totalSec / 3600
                                            minutes = (totalSec % 3600) / 60
                                            seconds = totalSec % 60
                                        },
                                        label = { Text(chipLabel) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = label,
                                onValueChange = { label = it },
                                label = { Text("Label (optional)") },
                                placeholder = { Text("e.g., Plank Hold, Sauna, Rest") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Repeat Timer", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Ring X times with gap in minutes",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = repeatEnabled, onCheckedChange = { repeatEnabled = it })
                            }

                            if (repeatEnabled) {
                                NumberStepperRow(
                                    label = "Repeat count",
                                    valueText = "${repeatCount}×",
                                    onDecrement = { repeatCount = (repeatCount - 1).coerceAtLeast(2) },
                                    onIncrement = { repeatCount = (repeatCount + 1).coerceAtMost(50) }
                                )
                                NumberStepperRow(
                                    label = "Wait after each alarm",
                                    valueText = if (repeatGapMinutes == 0) "No gap" else "${repeatGapMinutes} min",
                                    onDecrement = { repeatGapMinutes = (repeatGapMinutes - 1).coerceAtLeast(0) },
                                    onIncrement = { repeatGapMinutes = (repeatGapMinutes + 1).coerceAtMost(60) }
                                )
                            }

                            SoundSelectorRow(
                                soundLabel = formatSoundDisplay(soundId, customTitle),
                                onClick = { showSoundDialog = true },
                                onPreviewClick = { onPreviewSound(soundId, customUri) }
                            )

                            Button(
                                onClick = {
                                    onStartQuickTimer(
                                        label.ifBlank { "${formatSecondsCompact(configuredSeconds)} Timer" },
                                        configuredSeconds.coerceAtLeast(5),
                                        if (repeatEnabled) repeatCount else 1,
                                        if (repeatEnabled) repeatGapMinutes else 0,
                                        soundId,
                                        customUri,
                                        customTitle,
                                        true
                                    )
                                },
                                enabled = configuredSeconds >= 5,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("start_quick_timer_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Start ${formatSecondsCompact(configuredSeconds.coerceAtLeast(0))}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (quickPresets.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent & Saved",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(quickPresets, key = { it.id }) { preset ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onStartQuickTimer(
                                    preset.label,
                                    preset.durationSeconds,
                                    preset.repeatCount,
                                    preset.repeatGapMinutes,
                                    preset.soundPreset,
                                    preset.customSoundUri,
                                    preset.customSoundTitle,
                                    false
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = buildString {
                                        append(formatSecondsCompact(preset.durationSeconds))
                                        if (preset.repeatCount > 1) {
                                            append(" • ${preset.repeatCount}×")
                                            if (preset.repeatGapMinutes > 0) append(" (${preset.repeatGapMinutes}m gap)")
                                        }
                                        append(" • ${formatSoundDisplay(preset.soundPreset, preset.customSoundTitle)}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeletePreset(preset) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete preset",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSoundDialog) {
        SoundPickerDialog(
            selectedPresetId = soundId,
            customSoundUri = customUri,
            customSoundTitle = customTitle,
            onPreview = onPreviewSound,
            onConfirm = { newId, newUri, newTitle ->
                soundId = newId
                customUri = newUri
                customTitle = newTitle
                showSoundDialog = false
            },
            onDismiss = { showSoundDialog = false }
        )
    }
}

@Composable
private fun TimeUnitCard(
    unit: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(onClick = onIncrement) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase $unit",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = String.format("%02d", value),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(onClick = onDecrement) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Decrease $unit",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
