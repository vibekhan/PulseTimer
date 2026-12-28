package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entity.IntervalPresetEntity
import com.example.data.entity.QuickTimerPresetEntity
import com.example.data.entity.RepeatAlarmEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PulseDao {
    // Interval Presets
    @Query("SELECT * FROM interval_presets ORDER BY createdAt ASC")
    fun observeIntervalPresets(): Flow<List<IntervalPresetEntity>>

    @Query("SELECT COUNT(*) FROM interval_presets")
    suspend fun countIntervalPresets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIntervalPreset(preset: IntervalPresetEntity): Long

    @Delete
    suspend fun deleteIntervalPreset(preset: IntervalPresetEntity)

    // Repeat Alarms
    @Query("SELECT * FROM repeat_alarms ORDER BY isEnabled DESC, createdAt DESC")
    fun observeRepeatAlarms(): Flow<List<RepeatAlarmEntity>>

    @Query("SELECT * FROM repeat_alarms WHERE isEnabled = 1")
    suspend fun getEnabledRepeatAlarms(): List<RepeatAlarmEntity>

    @Query("SELECT * FROM repeat_alarms WHERE id = :id LIMIT 1")
    suspend fun getRepeatAlarmById(id: Long): RepeatAlarmEntity?

    @Query("SELECT COUNT(*) FROM repeat_alarms")
    suspend fun countRepeatAlarms(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRepeatAlarm(alarm: RepeatAlarmEntity): Long

    @Update
    suspend fun updateRepeatAlarm(alarm: RepeatAlarmEntity)

    @Delete
    suspend fun deleteRepeatAlarm(alarm: RepeatAlarmEntity)

    // Quick Timer Presets
    @Query("SELECT * FROM quick_timer_presets ORDER BY lastUsedAt DESC LIMIT 12")
    fun observeQuickTimerPresets(): Flow<List<QuickTimerPresetEntity>>

    @Query("SELECT COUNT(*) FROM quick_timer_presets")
    suspend fun countQuickTimerPresets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuickTimerPreset(preset: QuickTimerPresetEntity): Long

    @Delete
    suspend fun deleteQuickTimerPreset(preset: QuickTimerPresetEntity)
}
