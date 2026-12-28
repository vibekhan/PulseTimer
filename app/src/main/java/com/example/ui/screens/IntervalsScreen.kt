package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.entity.IntervalPresetEntity
import com.example.model.ActiveSessionType
import com.example.model.SoundPreset
import com.example.model.TimerPhase
import com.example.model.formatDurationMillis
import com.example.model.formatSecondsCompact
import com.example.model.formatSoundDisplay
import com.example.service.ActiveTimerUiState
import com.example.ui.components.TimerArcGauge
import com.example.ui.theme.LocalPulsePhaseColors

@Composable
fun IntervalsScreen(
    presets: List<IntervalPresetEntity>,
    selectedPresetId: Long?,
    activeTimer: ActiveTimerUiState,
    defaultSound: SoundPreset,
    defaultCustomUri: String?,
    defaultCustomTitle: String?,
    onSelectPreset: (Long) -> Unit,
    onStartPreset: (IntervalPresetEntity) -> Unit,
    onSaveQuickWorkout: (IntervalPresetEntity) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onSkip: () -> Unit,
    onReset: () -> Unit,
    onStop: () -> Unit,
    onEditPreset: (IntervalPresetEntity) -> Unit,
    onDeletePreset: (IntervalPresetEntity) -> Unit,
    onPreviewSound: (presetId: String, customUri: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val phaseColors = LocalPulsePhaseColors.current
    val isIntervalActive = activeTimer.sessionType == ActiveSessionType.INTERVAL
    val selectedPreset = presets.firstOrNull { it.id == selectedPresetId } ?: presets.firstOrNull()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                val gaugeTime = when {
                    isIntervalActive -> formatDurationMillis(activeTimer.remainingMillis)
                    selectedPreset != null -> formatDurationMillis(selectedPreset.workSeconds * 1000L)
                    else -> "00:00"
                }
                val gaugePhase = if (isIntervalActive) activeTimer.phase else TimerPhase.IDLE
                val gaugeProgress = if (isIntervalActive) activeTimer.progress else 0f
                val gaugeSubtitle = when {
                    isIntervalActive -> activeTimer.title
                    selectedPreset != null -> selectedPreset.name
                    else -> "Add a workout below"
                }
                val metaBadge = when {
                    isIntervalActive && !activeTimer.isComplete -> {
                        val roundPart = "R ${activeTimer.currentRound}/${activeTimer.totalRounds}"
                        val cyclePart = if (activeTimer.totalCycles > 1) " • S ${activeTimer.currentCycle}/${activeTimer.totalCycles}" else ""
                        "$roundPart$cyclePart • ${activeTimer.nextPhaseLabel}"
                    }
                    isIntervalActive && activeTimer.isComplete -> "Session Complete"
                    selectedPreset != null -> "${selectedPreset.rounds} rounds • Total ${formatSecondsCompact(selectedPreset.totalDurationSeconds())}"
                    else -> null
                }
                val isFinalCountdown = isIntervalActive && activeTimer.isRunning &&
                    activeTimer.remainingMillis in 1..3000L && activeTimer.stepDurationMillis >= 4000L

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.surfaceContainer,
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            TimerArcGauge(
                                progress = gaugeProgress,
                                timeText = gaugeTime,
                                phase = gaugePhase,
                                subtitle = gaugeSubtitle,
                                metaBadge = metaBadge,
                                isRunning = isIntervalActive && activeTimer.isRunning,
                                isFinalCountdown = isFinalCountdown,
                                modifier = Modifier.fillMaxWidth(0.76f)
                            )

                            // Selected Workout Phase Preview Strip
                            if (selectedPreset != null && !isIntervalActive) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PhaseStatPill("PREP", "${selectedPreset.prepareSeconds}s", phaseColors.prepare, Modifier.weight(1f))
                                    PhaseStatPill("WORK", formatSecondsCompact(selectedPreset.workSeconds), phaseColors.work, Modifier.weight(1f))
                                    PhaseStatPill("REST", formatSecondsCompact(selectedPreset.restSeconds), phaseColors.rest, Modifier.weight(1f))
                                    PhaseStatPill("SETS", "${selectedPreset.rounds * selectedPreset.cycles}×", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                }
                            }

                            // Total Remaining indicator when running
                            AnimatedVisibility(visible = isIntervalActive && !activeTimer.isComplete) {
                                Text(
                                    text = "Remaining total: ${formatDurationMillis(activeTimer.totalRemainingMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Transport Controls
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                if (isIntervalActive) {
                                    FilledTonalIconButton(
                                        onClick = onReset,
                                        modifier = Modifier.size(52.dp).testTag("interval_reset_button"),
                                        shape = CircleShape
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Replay,
                                            contentDescription = "Reset interval"
                                        )
                                    }

                                    FilledIconButton(
                                        onClick = {
                                            when {
                                                activeTimer.isComplete && selectedPreset != null -> onStartPreset(selectedPreset)
                                                activeTimer.isRunning -> onPause()
                                                else -> onResume()
                                            }
                                        },
                                        modifier = Modifier.size(72.dp).testTag("interval_play_pause_button"),
                                        shape = CircleShape,
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Icon(
                                            imageVector = if (activeTimer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (activeTimer.isRunning) "Pause timer" else "Resume timer",
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }

                                    FilledTonalIconButton(
                                        onClick = if (activeTimer.isComplete) onStop else onSkip,
                                        modifier = Modifier.size(52.dp).testTag("interval_skip_button"),
                                        shape = CircleShape
                                    ) {
                                        Icon(
                                            imageVector = if (activeTimer.isComplete) Icons.Rounded.Stop else Icons.Rounded.SkipNext,
                                            contentDescription = if (activeTimer.isComplete) "Clear timer" else "Skip phase"
                                        )
                                    }

                                    if (!activeTimer.isComplete) {
                                        FilledTonalIconButton(
                                            onClick = onStop,
                                            modifier = Modifier.size(48.dp).testTag("interval_stop_button"),
                                            shape = CircleShape,
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Stop,
                                                contentDescription = "Stop workout",
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                } else {
                                    FilledIconButton(
                                        onClick = { selectedPreset?.let(onStartPreset) },
                                        enabled = selectedPreset != null,
                                        modifier = Modifier.size(72.dp).testTag("interval_start_button"),
                                        shape = CircleShape,
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Start workout",
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Simple Quick Create Workout selector card (keeps full editor & presets list untouched)
            item {
                QuickCreateWorkoutCard(
                    defaultSound = defaultSound,
                    defaultCustomUri = defaultCustomUri,
                    defaultCustomTitle = defaultCustomTitle,
                    onStart = onStartPreset,
                    onSave = onSaveQuickWorkout
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Interval Workouts",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${presets.size} presets",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (presets.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text("No interval workouts yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Use Quick Create above or tap + to build a custom workout.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(presets, key = { it.id }) { preset ->
                    val isSelected = selectedPreset?.id == preset.id
                    IntervalPresetCard(
                        preset = preset,
                        isSelected = isSelected,
                        onClick = { onSelectPreset(preset.id) },
                        onStart = { onStartPreset(preset) },
                        onEdit = { onEditPreset(preset) },
                        onDelete = { onDeletePreset(preset) },
                        onPreviewSound = { onPreviewSound(preset.soundPreset, preset.customSoundUri) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCreateWorkoutCard(
    defaultSound: SoundPreset,
    defaultCustomUri: String?,
    defaultCustomTitle: String?,
    onStart: (IntervalPresetEntity) -> Unit,
    onSave: (IntervalPresetEntity) -> Unit
) {
    val phaseColors = LocalPulsePhaseColors.current

    var workSeconds by remember { mutableIntStateOf(30) }
    var restSeconds by remember { mutableIntStateOf(15) }
    var rounds by remember { mutableIntStateOf(6) }
    var cycles by remember { mutableIntStateOf(1) }

    val quickPreset = IntervalPresetEntity(
        name = "Quick ${formatSecondsCompact(workSeconds)} × $rounds${if (cycles > 1) " ($cycles sets)" else ""}",
        prepareSeconds = 5,
        workSeconds = workSeconds,
        restSeconds = restSeconds,
        rounds = rounds,
        cycles = cycles,
        cycleRestSeconds = 45,
        soundPreset = defaultSound.id,
        customSoundUri = defaultCustomUri,
        customSoundTitle = defaultCustomTitle,
        vibrate = true,
        countdownBeeps = true
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_create_workout_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Quick Create Workout",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Total ${formatSecondsCompact(quickPreset.totalDurationSeconds())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            SelectorChipRow(
                label = "Work",
                accent = phaseColors.work,
                options = listOf(20, 30, 40, 45, 60, 90),
                selectedValue = workSeconds,
                formatOption = { formatSecondsCompact(it) },
                onSelect = { workSeconds = it },
                tagPrefix = "quick_work"
            )

            SelectorChipRow(
                label = "Rest",
                accent = phaseColors.rest,
                options = listOf(0, 10, 15, 20, 30, 60),
                selectedValue = restSeconds,
                formatOption = { if (it == 0) "Off" else formatSecondsCompact(it) },
                onSelect = { restSeconds = it },
                tagPrefix = "quick_rest"
            )

            SelectorChipRow(
                label = "Rounds",
                accent = MaterialTheme.colorScheme.primary,
                options = listOf(3, 4, 5, 6, 8, 10, 12),
                selectedValue = rounds,
                formatOption = { "${it}×" },
                onSelect = { rounds = it },
                tagPrefix = "quick_rounds"
            )

            SelectorChipRow(
                label = "Cycle",
                accent = phaseColors.prepare,
                options = listOf(1, 2, 3, 4, 5),
                selectedValue = cycles,
                formatOption = { "${it}×" },
                onSelect = { cycles = it },
                tagPrefix = "quick_cycle"
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onSave(quickPreset) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_create_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save", fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = { onStart(quickPreset) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("quick_create_start_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start Now", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SelectorChipRow(
    label: String,
    accent: Color,
    options: List<Int>,
    selectedValue: Int,
    formatOption: (Int) -> String,
    onSelect: (Int) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(56.dp)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { value ->
                val selected = value == selectedValue
                FilterChip(
                    selected = selected,
                    onClick = { onSelect(value) },
                    label = {
                        Text(
                            text = formatOption(value),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.20f),
                        selectedLabelColor = accent
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = accent
                    ),
                    modifier = Modifier.testTag("${tagPrefix}_$value")
                )
            }
        }
    }
}

@Composable
private fun PhaseStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun IntervalPresetCard(
    preset: IntervalPresetEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPreviewSound: () -> Unit
) {
    val phaseColors = LocalPulsePhaseColors.current
    Surface(
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("interval_card_${preset.id}")
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${formatSecondsCompact(preset.workSeconds)} work • ${formatSecondsCompact(preset.restSeconds)} rest • ${preset.rounds}×${if (preset.cycles > 1) " (${preset.cycles} sets)" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalIconButton(
                    onClick = onStart,
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Start ${preset.name}"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = phaseColors.work.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "Total ${formatSecondsCompact(preset.totalDurationSeconds())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onPreviewSound)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Preview sound",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = formatSoundDisplay(preset.soundPreset, preset.customSoundTitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${preset.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${preset.name}",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
