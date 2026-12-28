package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.entity.IntervalPresetEntity
import com.example.model.SoundPreset
import com.example.model.formatSecondsCompact
import com.example.model.formatSoundDisplay
import com.example.ui.theme.LocalPulsePhaseColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntervalEditorSheet(
    initialPreset: IntervalPresetEntity?,
    defaultSound: SoundPreset,
    defaultCustomUri: String?,
    defaultCustomTitle: String?,
    onPreviewSound: (presetId: String, customUri: String?) -> Unit,
    onSave: (IntervalPresetEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val phaseColors = LocalPulsePhaseColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(initialPreset?.name ?: "") }
    var prepareSec by remember { mutableIntStateOf(initialPreset?.prepareSeconds ?: 5) }
    var workSec by remember { mutableIntStateOf(initialPreset?.workSeconds ?: 40) }
    var restSec by remember { mutableIntStateOf(initialPreset?.restSeconds ?: 20) }
    var rounds by remember { mutableIntStateOf(initialPreset?.rounds ?: 6) }
    var cycles by remember { mutableIntStateOf(initialPreset?.cycles ?: 1) }
    var cycleRestSec by remember { mutableIntStateOf(initialPreset?.cycleRestSeconds ?: 60) }
    var soundId by remember { mutableStateOf(initialPreset?.soundPreset ?: defaultSound.id) }
    var customUri by remember { mutableStateOf(initialPreset?.customSoundUri ?: defaultCustomUri) }
    var customTitle by remember { mutableStateOf(initialPreset?.customSoundTitle ?: defaultCustomTitle) }
    var vibrate by remember { mutableStateOf(initialPreset?.vibrate ?: true) }
    var countdownBeeps by remember { mutableStateOf(initialPreset?.countdownBeeps ?: true) }
    var showSoundDialog by remember { mutableStateOf(false) }

    val previewEntity = IntervalPresetEntity(
        id = initialPreset?.id ?: 0L,
        name = name.ifBlank { "Custom Interval" },
        prepareSeconds = prepareSec,
        workSeconds = workSec,
        restSeconds = restSec,
        rounds = rounds,
        cycles = cycles,
        cycleRestSeconds = cycleRestSec,
        soundPreset = soundId,
        customSoundUri = customUri,
        customSoundTitle = customTitle,
        vibrate = vibrate,
        countdownBeeps = countdownBeeps,
        createdAt = initialPreset?.createdAt ?: System.currentTimeMillis()
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialPreset == null) "New Interval Workout" else "Edit Interval",
                    style = MaterialTheme.typography.headlineSmall
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Total ${formatSecondsCompact(previewEntity.totalDurationSeconds())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Workout Name") },
                placeholder = { Text("e.g., Kettlebell EMOM") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("interval_name_input")
            )

            NumberStepperRow(
                label = "Prepare",
                valueText = "${prepareSec}s",
                accentColor = phaseColors.prepare,
                onDecrement = { prepareSec = (prepareSec - 5).coerceAtLeast(0) },
                onIncrement = { prepareSec = (prepareSec + 5).coerceAtMost(120) }
            )

            NumberStepperRow(
                label = "Work",
                valueText = formatSecondsCompact(workSec),
                accentColor = phaseColors.work,
                onDecrement = { workSec = (workSec - 5).coerceAtLeast(5) },
                onIncrement = { workSec = (workSec + 5).coerceAtMost(600) }
            )

            NumberStepperRow(
                label = "Rest",
                valueText = formatSecondsCompact(restSec),
                accentColor = phaseColors.rest,
                onDecrement = { restSec = (restSec - 5).coerceAtLeast(0) },
                onIncrement = { restSec = (restSec + 5).coerceAtMost(600) }
            )

            NumberStepperRow(
                label = "Rounds",
                valueText = "${rounds}×",
                accentColor = MaterialTheme.colorScheme.primary,
                onDecrement = { rounds = (rounds - 1).coerceAtLeast(1) },
                onIncrement = { rounds = (rounds + 1).coerceAtMost(50) }
            )

            NumberStepperRow(
                label = "Cycles (Sets)",
                valueText = "${cycles}×",
                accentColor = MaterialTheme.colorScheme.primary,
                onDecrement = { cycles = (cycles - 1).coerceAtLeast(1) },
                onIncrement = { cycles = (cycles + 1).coerceAtMost(12) }
            )

            if (cycles > 1) {
                NumberStepperRow(
                    label = "Rest Between Cycles",
                    valueText = formatSecondsCompact(cycleRestSec),
                    accentColor = phaseColors.rest,
                    onDecrement = { cycleRestSec = (cycleRestSec - 10).coerceAtLeast(0) },
                    onIncrement = { cycleRestSec = (cycleRestSec + 10).coerceAtMost(600) }
                )
            }

            SoundSelectorRow(
                soundLabel = formatSoundDisplay(soundId, customTitle),
                onClick = { showSoundDialog = true },
                onPreviewClick = { onPreviewSound(soundId, customUri) }
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("3-2-1 countdown beeps", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = countdownBeeps, onCheckedChange = { countdownBeeps = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Vibrate on phase change", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = vibrate, onCheckedChange = { vibrate = it })
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onSave(previewEntity) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(50.dp)
                        .testTag("save_interval_button")
                ) {
                    Text("Save Workout", fontWeight = FontWeight.Bold)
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
