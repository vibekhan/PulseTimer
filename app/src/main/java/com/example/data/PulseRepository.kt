package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.data.entity.IntervalPresetEntity
import com.example.data.entity.QuickTimerPresetEntity
import com.example.data.entity.RepeatAlarmEntity
import com.example.model.SoundPreset
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.HOLO_DARK,
    val defaultSound: SoundPreset = SoundPreset.GYM_BELL,
    val defaultCustomSoundUri: String? = null,
    val defaultCustomSoundTitle: String? = null,
    val useAlarmStream: Boolean = true,
    val keepScreenOn: Boolean = true,
    val countdownBeeps: Boolean = true,
    val vibrateEnabled: Boolean = true
)

class PulseRepository(
    context: Context,
    private val dao: PulseDao
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("pulsetimer_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val intervalPresets: Flow<List<IntervalPresetEntity>> = dao.observeIntervalPresets()
    val repeatAlarms: Flow<List<RepeatAlarmEntity>> = dao.observeRepeatAlarms()
    val quickTimerPresets: Flow<List<QuickTimerPresetEntity>> = dao.observeQuickTimerPresets()

    suspend fun seedIfNeeded() {
        if (dao.countIntervalPresets() == 0) {
            StarterSeeds.defaultIntervals.forEach { dao.upsertIntervalPreset(it) }
        }
        if (dao.countRepeatAlarms() == 0) {
            StarterSeeds.defaultRepeatAlarms.forEach { dao.upsertRepeatAlarm(it) }
        }
        if (dao.countQuickTimerPresets() == 0) {
            StarterSeeds.defaultQuickPresets.forEach { dao.upsertQuickTimerPreset(it) }
        }
    }

    suspend fun saveIntervalPreset(preset: IntervalPresetEntity): Long =
        dao.upsertIntervalPreset(preset)

    suspend fun deleteIntervalPreset(preset: IntervalPresetEntity) =
        dao.deleteIntervalPreset(preset)

    suspend fun saveRepeatAlarm(alarm: RepeatAlarmEntity): Long =
        dao.upsertRepeatAlarm(alarm)

    suspend fun updateRepeatAlarm(alarm: RepeatAlarmEntity) =
        dao.updateRepeatAlarm(alarm)

    suspend fun getRepeatAlarmById(id: Long): RepeatAlarmEntity? =
        dao.getRepeatAlarmById(id)

    suspend fun getEnabledRepeatAlarms(): List<RepeatAlarmEntity> =
        dao.getEnabledRepeatAlarms()

    suspend fun deleteRepeatAlarm(alarm: RepeatAlarmEntity) =
        dao.deleteRepeatAlarm(alarm)

    suspend fun saveQuickTimerPreset(preset: QuickTimerPresetEntity): Long =
        dao.upsertQuickTimerPreset(preset)

    suspend fun deleteQuickTimerPreset(preset: QuickTimerPresetEntity) =
        dao.deleteQuickTimerPreset(preset)

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.edit()
            .putString(KEY_THEME, updated.themeMode.name)
            .putString(KEY_SOUND, updated.defaultSound.id)
            .putString(KEY_CUSTOM_URI, updated.defaultCustomSoundUri)
            .putString(KEY_CUSTOM_TITLE, updated.defaultCustomSoundTitle)
            .putBoolean(KEY_ALARM_STREAM, updated.useAlarmStream)
            .putBoolean(KEY_KEEP_SCREEN_ON, updated.keepScreenOn)
            .putBoolean(KEY_COUNTDOWN_BEEPS, updated.countdownBeeps)
            .putBoolean(KEY_VIBRATE, updated.vibrateEnabled)
            .apply()
    }

    private fun loadSettings(): AppSettings {
        val themeName = prefs.getString(KEY_THEME, AppThemeMode.HOLO_DARK.name)
        val theme = AppThemeMode.entries.firstOrNull { it.name == themeName } ?: AppThemeMode.HOLO_DARK
        return AppSettings(
            themeMode = theme,
            defaultSound = SoundPreset.fromId(prefs.getString(KEY_SOUND, SoundPreset.GYM_BELL.id)),
            defaultCustomSoundUri = prefs.getString(KEY_CUSTOM_URI, null),
            defaultCustomSoundTitle = prefs.getString(KEY_CUSTOM_TITLE, null),
            useAlarmStream = prefs.getBoolean(KEY_ALARM_STREAM, true),
            keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true),
            countdownBeeps = prefs.getBoolean(KEY_COUNTDOWN_BEEPS, true),
            vibrateEnabled = prefs.getBoolean(KEY_VIBRATE, true)
        )
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_SOUND = "default_sound"
        private const val KEY_CUSTOM_URI = "default_custom_uri"
        private const val KEY_CUSTOM_TITLE = "default_custom_title"
        private const val KEY_ALARM_STREAM = "use_alarm_stream"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_COUNTDOWN_BEEPS = "countdown_beeps"
        private const val KEY_VIBRATE = "vibrate_enabled"
    }
}
