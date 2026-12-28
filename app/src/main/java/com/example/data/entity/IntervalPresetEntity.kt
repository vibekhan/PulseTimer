package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.SoundPreset

@Entity(tableName = "interval_presets")
data class IntervalPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val prepareSeconds: Int = 5,
    val workSeconds: Int = 40,
    val restSeconds: Int = 20,
    val rounds: Int = 6,
    val cycles: Int = 1,
    val cycleRestSeconds: Int = 60,
    val soundPreset: String = SoundPreset.GYM_BELL.id,
    val customSoundUri: String? = null,
    val customSoundTitle: String? = null,
    val vibrate: Boolean = true,
    val countdownBeeps: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun totalDurationSeconds(): Int {
        val singleCycle = prepareSeconds + (workSeconds * rounds) + (restSeconds * (rounds - 1).coerceAtLeast(0))
        val interCycleRest = cycleRestSeconds * (cycles - 1).coerceAtLeast(0)
        return (singleCycle * cycles) + interCycleRest
    }
}
