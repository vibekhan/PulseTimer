package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.SoundPreset

@Entity(tableName = "quick_timer_presets")
data class QuickTimerPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val durationSeconds: Int,
    val repeatCount: Int = 1,
    val repeatGapMinutes: Int = 0,
    val soundPreset: String = SoundPreset.DIGITAL_BEEP.id,
    val customSoundUri: String? = null,
    val customSoundTitle: String? = null,
    val lastUsedAt: Long = System.currentTimeMillis()
)
