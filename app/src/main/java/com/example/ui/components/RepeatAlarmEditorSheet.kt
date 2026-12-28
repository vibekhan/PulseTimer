package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.data.entity.RepeatAlarmEntity
import com.example.model.SoundPreset
import com.example.model.formatSoundDisplay
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepeatAlarmEditorSheet(
    initialAlarm: RepeatAlarmEntity?,
    defaultSound: SoundPreset,
    defaultCustomUri: String?,
    defaultCustomTitle: String?,
    onPreviewSound: (presetId: String, customUri: String?) -> Unit,
    onSave: (alarm: RepeatAlarmEntity, enableNow: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nowCal = remember { Calendar.getInstance() }

    var label by remember { mutableStateOf(initialAlarm?.label ?: "") }
    var useScheduled by remember { mutableStateOf(initialAlarm?.useScheduledTime ?: false) }
    var scheduledHour by remember { mutableIntStateOf(initialAlarm?.scheduledHour ?: nowCal.get(Calendar.HOUR_OF_DAY)) }
    var scheduledMinute by remember { mutableIntStateOf(initialAlarm?.scheduledMinute ?: ((nowCal.get(Calendar.MINUTE) + 5) % 60)) }
    var intervalMinutes by remember { mutableIntStateOf(initialAlarm?.intervalMinutes ?: 5) }
    var intervalSeconds by remember { mutableIntStateOf(initialAlarm?.intervalSeconds ?: 0) }
    var repeatCount by remember { mutableIntStateOf(initialAlarm?.repeatCount ?: 5) }
    var isContinuous by remember { mutableStateOf(initialAlarm?.isContinuous ?: false) }
    var soundId by remember { mutableStateOf(initialAlarm?.soundPreset ?: defaultSound.id) }
    var customUri by remember { mutableStateOf(initialAlarm?.customSoundUri ?: defaultCustomUri) }
    var customTitle by remember { mutableStateOf(initialAlarm?.customSoundTitle ?: defaultCustomTitle) }
    var vibrate by remember { mutableStateOf(initialAlarm?.vibrate ?: true) }
    var showSoundDialog by remember { mutableStateOf(false) }

    val intervalLabel = when {
        intervalMinutes > 0 && intervalSeconds > 0 -> "${intervalMinutes}m ${intervalSeconds}s"
        intervalMinutes > 0 -> "${intervalMinutes} min"
        else -> "${intervalSeconds}s"
    }

    val totalSpanSeconds = if (isContinuous) 0 else ((intervalMinutes * 60 + intervalSeconds) * repeatCount)
    val summaryText = buildString {
        if (useScheduled) {
            append(String.format("Starts at %02d:%02d • ", scheduledHour, scheduledMinute))
        } else {
            append("Starts immediately • ")
        }
        if (isContinuous) {
            append("Repeats every $intervalLabel continuously")
        } else {
            val totalMin = totalSpanSeconds / 60
            append("Rings $repeatCount× every $intervalLabel")
            if (totalMin > 0) append(" (~${totalMin} min total)")
        }
    }

    fun buildEntity(): RepeatAlarmEntity {
        val safeSec = if (intervalMinutes == 0 && intervalSeconds < 10) 10 else intervalSeconds
        return RepeatAlarmEntity(
            id = initialAlarm?.id ?: 0L,
            label = label.ifBlank { "Workout Alarm" },
            intervalMinutes = intervalMinutes,
            intervalSeconds = safeSec,
            repeatCount = repeatCount.coerceIn(1, 99),
            remainingRepeats = repeatCount.coerceIn(1, 99),
            isContinuous = isContinuous,
            useScheduledTime = useScheduled,
            scheduledHour = scheduledHour,
            scheduledMinute = scheduledMinute,
            isEnabled = initialAlarm?.isEnabled ?: true,
            soundPreset = soundId,
            customSoundUri = customUri,
            customSoundTitle = customTitle,
            vibrate = vibrate,
            createdAt = initialAlarm?.createdAt ?: System.currentTimeMillis()
        )
    }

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
            Text(
                text = if (initialAlarm == null) "New Repeat Alarm" else "Edit Repeat Alarm",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Alarm Label") },
                placeholder = { Text("e.g., Next Set, Drink Water, Stretch") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("alarm_label_input")
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !useScheduled,
                    onClick = { useScheduled = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("alarm_mode_countdown")
                ) {
                    Text("Countdown Delay")
                }
                SegmentedButton(
                    selected = useScheduled,
                    onClick = { useScheduled = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("alarm_mode_scheduled")
                ) {
                    Text("Start Time")
                }
            }

            if (useScheduled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NumberStepperRow(
                        label = "Hour",
                        valueText = String.format("%02d", scheduledHour),
                        onDecrement = { scheduledHour = (scheduledHour + 23) % 24 },
                        onIncrement = { scheduledHour = (scheduledHour + 1) % 24 },
                        modifier = Modifier.weight(1f)
                    )
                    NumberStepperRow(
                        label = "Min",
                        valueText = String.format("%02d", scheduledMinute),
                        onDecrement = { scheduledMinute = (scheduledMinute + 59) % 60 },
                        onIncrement = { scheduledMinute = (scheduledMinute + 1) % 60 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                text = "Repeat After (Interval)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1, 2, 3, 5, 10, 15, 30).forEach { min ->
                    FilterChip(
                        selected = intervalMinutes == min && intervalSeconds == 0,
                        onClick = {
                            intervalMinutes = min
                            intervalSeconds = 0
                        },
                        label = { Text("${min}m") }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumberStepperRow(
                    label = "Minutes",
                    valueText = "${intervalMinutes}m",
                    onDecrement = { intervalMinutes = (intervalMinutes - 1).coerceAtLeast(0) },
                    onIncrement = { intervalMinutes = (intervalMinutes + 1).coerceAtMost(180) },
                    modifier = Modifier.weight(1f)
                )
                NumberStepperRow(
                    label = "Seconds",
                    valueText = "${intervalSeconds}s",
                    onDecrement = {
                        intervalSeconds = (intervalSeconds - 10).coerceAtLeast(if (intervalMinutes == 0) 10 else 0)
                    },
                    onIncrement = { intervalSeconds = (intervalSeconds + 10).coerceAtMost(50) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Repeat continuously until stopped", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = isContinuous, onCheckedChange = { isContinuous = it })
            }

            if (!isContinuous) {
                Text(
                    text = "Repeat Count (X times)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2, 3, 5, 8, 10, 12, 20).forEach { count ->
                        FilterChip(
                            selected = repeatCount == count,
                            onClick = { repeatCount = count },
                            label = { Text("${count}×") }
                        )
                    }
                }
                NumberStepperRow(
                    label = "Times to ring",
                    valueText = "${repeatCount}×",
                    onDecrement = { repeatCount = (repeatCount - 1).coerceAtLeast(1) },
                    onIncrement = { repeatCount = (repeatCount + 1).coerceAtMost(99) }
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
                Text("Vibrate on ring", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = vibrate, onCheckedChange = { vibrate = it })
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onSave(buildEntity(), false) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("save_alarm_paused_button")
                ) {
                    Text("Save Off")
                }
                Button(
                    onClick = { onSave(buildEntity(), true) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.6f).height(50.dp).testTag("save_start_alarm_button")
                ) {
                    Text("Save & Start", fontWeight = FontWeight.Bold)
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
