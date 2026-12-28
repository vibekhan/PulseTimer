package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.entity.IntervalPresetEntity
import com.example.data.entity.QuickTimerPresetEntity
import com.example.data.entity.RepeatAlarmEntity
import com.example.model.SoundPreset

@Database(
    entities = [
        IntervalPresetEntity::class,
        RepeatAlarmEntity::class,
        QuickTimerPresetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PulseDatabase : RoomDatabase() {
    abstract fun pulseDao(): PulseDao

    companion object {
        @Volatile
        private var INSTANCE: PulseDatabase? = null

        fun getInstance(context: Context): PulseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PulseDatabase::class.java,
                    "pulsetimer.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object StarterSeeds {
    val defaultIntervals = listOf(
        IntervalPresetEntity(
            name = "Tabata Burn",
            prepareSeconds = 10,
            workSeconds = 20,
            restSeconds = 10,
            rounds = 8,
            cycles = 1,
            cycleRestSeconds = 60,
            soundPreset = SoundPreset.GYM_BELL.id,
            vibrate = true,
            countdownBeeps = true
        ),
        IntervalPresetEntity(
            name = "HIIT Sprint",
            prepareSeconds = 5,
            workSeconds = 40,
            restSeconds = 20,
            rounds = 6,
            cycles = 2,
            cycleRestSeconds = 60,
            soundPreset = SoundPreset.WHISTLE.id,
            vibrate = true,
            countdownBeeps = true
        ),
        IntervalPresetEntity(
            name = "Strength Rest",
            prepareSeconds = 5,
            workSeconds = 45,
            restSeconds = 90,
            rounds = 4,
            cycles = 1,
            cycleRestSeconds = 60,
            soundPreset = SoundPreset.POWER_HORN.id,
            vibrate = true,
            countdownBeeps = true
        ),
        IntervalPresetEntity(
            name = "Core Circuit",
            prepareSeconds = 5,
            workSeconds = 35,
            restSeconds = 15,
            rounds = 5,
            cycles = 2,
            cycleRestSeconds = 45,
            soundPreset = SoundPreset.DIGITAL_BEEP.id,
            vibrate = true,
            countdownBeeps = true
        )
    )

    val defaultRepeatAlarms = listOf(
        RepeatAlarmEntity(
            label = "Hydration Check",
            intervalMinutes = 10,
            intervalSeconds = 0,
            repeatCount = 6,
            remainingRepeats = 6,
            isContinuous = false,
            isEnabled = false,
            soundPreset = SoundPreset.ZEN_CHIME.id,
            vibrate = true
        ),
        RepeatAlarmEntity(
            label = "EMOM Set Bell",
            intervalMinutes = 1,
            intervalSeconds = 0,
            repeatCount = 10,
            remainingRepeats = 10,
            isContinuous = false,
            isEnabled = false,
            soundPreset = SoundPreset.GYM_BELL.id,
            vibrate = true
        )
    )

    val defaultQuickPresets = listOf(
        QuickTimerPresetEntity(label = "Plank Hold", durationSeconds = 60, repeatCount = 1, repeatGapMinutes = 0, soundPreset = SoundPreset.GYM_BELL.id),
        QuickTimerPresetEntity(label = "Heavy Rest", durationSeconds = 180, repeatCount = 1, repeatGapMinutes = 0, soundPreset = SoundPreset.DIGITAL_BEEP.id),
        QuickTimerPresetEntity(label = "Stretch Set", durationSeconds = 45, repeatCount = 3, repeatGapMinutes = 1, soundPreset = SoundPreset.ZEN_CHIME.id)
    )
}
