package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.SoundPreset

@Entity(tableName = "repeat_alarms")
data class RepeatAlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val intervalMinutes: Int = 5,
    val intervalSeconds: Int = 0,
    val repeatCount: Int = 5,
    val remainingRepeats: Int = 5,
    val isContinuous: Boolean = false,
    val useScheduledTime: Boolean = false,
    val scheduledHour: Int = 9,
    val scheduledMinute: Int = 0,
    val startDelaySeconds: Int = 0,
    val isEnabled: Boolean = false,
    val nextTriggerEpochMillis: Long = 0L,
    val soundPreset: String = SoundPreset.POWER_HORN.id,
    val customSoundUri: String? = null,
    val customSoundTitle: String? = null,
    val vibrate: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun intervalTotalSeconds(): Int =
        ((intervalMinutes * 60) + intervalSeconds).coerceAtLeast(10)

    fun intervalSummary(): String {
        return when {
            intervalMinutes > 0 && intervalSeconds > 0 -> "Every ${intervalMinutes}m ${intervalSeconds}s"
            intervalMinutes > 0 -> "Every ${intervalMinutes} min"
            else -> "Every ${intervalSeconds}s"
        }
    }

    fun repeatSummary(): String {
        return if (isContinuous) {
            "Repeat continuously"
        } else {
            "Repeat $repeatCount×"
        }
    }
}
