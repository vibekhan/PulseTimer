package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.WorkoutSoundEngine
import com.example.data.AppSettings
import com.example.data.PulseRepository
import com.example.data.entity.IntervalPresetEntity
import com.example.data.entity.QuickTimerPresetEntity
import com.example.data.entity.RepeatAlarmEntity
import com.example.model.SoundPreset
import com.example.receiver.RepeatAlarmScheduler
import com.example.service.ActiveTimerUiState
import com.example.service.NotificationHelper
import com.example.service.TimerEngine
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PulseTimerViewModel(
    private val repository: PulseRepository,
    private val timerEngine: TimerEngine,
    private val soundEngine: WorkoutSoundEngine,
    private val alarmScheduler: RepeatAlarmScheduler,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settings

    val intervalPresets: StateFlow<List<IntervalPresetEntity>> = repository.intervalPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val repeatAlarms: StateFlow<List<RepeatAlarmEntity>> = repository.repeatAlarms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quickTimerPresets: StateFlow<List<QuickTimerPresetEntity>> = repository.quickTimerPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTimer: StateFlow<ActiveTimerUiState> = timerEngine.state

    private val _selectedIntervalId = MutableStateFlow<Long?>(null)
    val selectedIntervalId: StateFlow<Long?> = _selectedIntervalId.asStateFlow()

    fun selectInterval(id: Long) {
        _selectedIntervalId.value = id
    }

    fun startInterval(preset: IntervalPresetEntity) {
        _selectedIntervalId.value = preset.id
        timerEngine.startInterval(preset)
    }

    fun startQuickTimer(
        label: String,
        durationSeconds: Int,
        repeatCount: Int,
        repeatGapMinutes: Int,
        soundPresetId: String,
        customSoundUri: String?,
        customSoundTitle: String?,
        saveToHistory: Boolean = true
    ) {
        if (saveToHistory) {
            viewModelScope.launch {
                repository.saveQuickTimerPreset(
                    QuickTimerPresetEntity(
                        label = label.ifBlank { "Quick Timer" },
                        durationSeconds = durationSeconds,
                        repeatCount = repeatCount,
                        repeatGapMinutes = repeatGapMinutes,
                        soundPreset = soundPresetId,
                        customSoundUri = customSoundUri,
                        customSoundTitle = customSoundTitle,
                        lastUsedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        timerEngine.startQuickTimer(
            title = label.ifBlank { "Quick Timer" },
            durationSeconds = durationSeconds,
            repeatCount = repeatCount,
            repeatGapMinutes = repeatGapMinutes,
            soundPresetId = soundPresetId,
            customSoundUri = customSoundUri,
            vibrate = settings.value.vibrateEnabled
        )
    }

    fun pauseTimer() = timerEngine.pause()
    fun resumeTimer() = timerEngine.resume()
    fun skipStep() = timerEngine.skipStep()
    fun resetTimer() = timerEngine.resetCurrentSession()
    fun stopTimer() = timerEngine.stop()

    fun saveIntervalPreset(preset: IntervalPresetEntity) {
        viewModelScope.launch {
            val savedId = repository.saveIntervalPreset(preset)
            if (_selectedIntervalId.value == null) {
                _selectedIntervalId.value = savedId
            }
        }
    }

    fun deleteIntervalPreset(preset: IntervalPresetEntity) {
        viewModelScope.launch {
            repository.deleteIntervalPreset(preset)
            if (_selectedIntervalId.value == preset.id) {
                _selectedIntervalId.value = null
            }
        }
    }

    fun saveRepeatAlarm(alarm: RepeatAlarmEntity, enableNow: Boolean) {
        viewModelScope.launch {
            val prepared = if (enableNow) {
                val temp = alarm.copy(isEnabled = true, remainingRepeats = alarm.repeatCount)
                val trigger = alarmScheduler.computeFirstTriggerMillis(temp)
                temp.copy(nextTriggerEpochMillis = trigger)
            } else {
                alarm.copy(isEnabled = false, nextTriggerEpochMillis = 0L, remainingRepeats = alarm.repeatCount)
            }
            val id = repository.saveRepeatAlarm(prepared)
            if (enableNow) {
                alarmScheduler.scheduleAt(id, prepared.nextTriggerEpochMillis)
            } else if (alarm.id > 0L) {
                alarmScheduler.cancel(alarm.id)
            }
        }
    }

    fun toggleRepeatAlarm(alarm: RepeatAlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                val refreshed = alarm.copy(
                    isEnabled = true,
                    remainingRepeats = alarm.repeatCount.coerceAtLeast(1)
                )
                val trigger = alarmScheduler.computeFirstTriggerMillis(refreshed)
                repository.updateRepeatAlarm(refreshed.copy(nextTriggerEpochMillis = trigger))
                alarmScheduler.scheduleAt(alarm.id, trigger)
            } else {
                alarmScheduler.cancel(alarm.id)
                repository.updateRepeatAlarm(
                    alarm.copy(
                        isEnabled = false,
                        nextTriggerEpochMillis = 0L,
                        remainingRepeats = alarm.repeatCount.coerceAtLeast(1)
                    )
                )
            }
        }
    }

    fun deleteRepeatAlarm(alarm: RepeatAlarmEntity) {
        viewModelScope.launch {
            alarmScheduler.cancel(alarm.id)
            repository.deleteRepeatAlarm(alarm)
        }
    }

    fun deleteQuickPreset(preset: QuickTimerPresetEntity) {
        viewModelScope.launch {
            repository.deleteQuickTimerPreset(preset)
        }
    }

    fun previewSound(presetId: String, customUri: String? = null, vibrate: Boolean = false) {
        soundEngine.playSound(presetId, customUri, settings.value.useAlarmStream)
        if (vibrate && settings.value.vibrateEnabled) {
            soundEngine.vibrate(WorkoutSoundEngine.VibrationPattern.STANDARD)
        }
    }

    fun sendTestNotification() {
        val current = settings.value
        soundEngine.playSound(
            current.defaultSound.id,
            current.defaultCustomSoundUri,
            current.useAlarmStream
        )
        if (current.vibrateEnabled) {
            soundEngine.vibrate(WorkoutSoundEngine.VibrationPattern.ALARM)
        }
        notificationHelper.showTimerCompleteNotification(
            title = "PulseTimer Alert Test",
            message = "Custom sound (${current.defaultSound.displayName}) & background alerts are active."
        )
    }

    fun cycleThemeMode() {
        val next = when (settings.value.themeMode) {
            AppThemeMode.HOLO_DARK -> AppThemeMode.LIGHT
            AppThemeMode.LIGHT -> AppThemeMode.SYSTEM
            AppThemeMode.SYSTEM -> AppThemeMode.HOLO_DARK
        }
        setThemeMode(next)
    }

    fun setThemeMode(mode: AppThemeMode) {
        repository.updateSettings { it.copy(themeMode = mode) }
    }

    fun setDefaultSound(preset: SoundPreset, customUri: String? = null, customTitle: String? = null) {
        repository.updateSettings {
            it.copy(
                defaultSound = preset,
                defaultCustomSoundUri = if (preset == SoundPreset.CUSTOM_URI) customUri else it.defaultCustomSoundUri,
                defaultCustomSoundTitle = if (preset == SoundPreset.CUSTOM_URI) customTitle else it.defaultCustomSoundTitle
            )
        }
    }

    fun setUseAlarmStream(enabled: Boolean) {
        repository.updateSettings { it.copy(useAlarmStream = enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        repository.updateSettings { it.copy(keepScreenOn = enabled) }
    }

    fun setCountdownBeeps(enabled: Boolean) {
        repository.updateSettings { it.copy(countdownBeeps = enabled) }
    }

    fun setVibrateEnabled(enabled: Boolean) {
        repository.updateSettings { it.copy(vibrateEnabled = enabled) }
    }

    override fun onCleared() {
        soundEngine.stopPreview()
        super.onCleared()
    }

    class Factory(
        private val repository: PulseRepository,
        private val timerEngine: TimerEngine,
        private val soundEngine: WorkoutSoundEngine,
        private val alarmScheduler: RepeatAlarmScheduler,
        private val notificationHelper: NotificationHelper
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PulseTimerViewModel(
                repository,
                timerEngine,
                soundEngine,
                alarmScheduler,
                notificationHelper
            ) as T
        }
    }
}
