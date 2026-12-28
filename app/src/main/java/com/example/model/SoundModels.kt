package com.example.model

enum class SoundPreset(
    val id: String,
    val displayName: String,
    val description: String
) {
    GYM_BELL("gym_bell", "Gym Bell", "Boxing ring metallic strike"),
    WHISTLE("whistle", "Ref Whistle", "Sharp modulated referee trill"),
    DIGITAL_BEEP("digital_beep", "Pulse Beep", "Crisp triple stopwatch chime"),
    POWER_HORN("power_horn", "Power Horn", "Bold dual-tone gym horn"),
    ZEN_CHIME("zen_chime", "Zen Chime", "Clean resonant cool-down tone"),
    CUSTOM_URI("custom_uri", "Custom Sound", "Device ringtone or audio file");

    companion object {
        fun fromId(id: String?): SoundPreset =
            entries.firstOrNull { it.id == id } ?: DIGITAL_BEEP
    }
}

enum class TimerPhase(val label: String) {
    IDLE("READY"),
    PREPARE("PREPARE"),
    WORK("WORK"),
    REST("REST"),
    CYCLE_REST("SET REST"),
    REPEAT_WAIT("NEXT ALARM"),
    COMPLETE("DONE")
}

enum class ActiveSessionType {
    NONE,
    INTERVAL,
    QUICK_TIMER
}

data class TimerStep(
    val phase: TimerPhase,
    val durationMillis: Long,
    val round: Int,
    val totalRounds: Int,
    val cycle: Int,
    val totalCycles: Int,
    val subtitle: String
)

fun formatDurationMillis(millis: Long): String {
    val safeMillis = millis.coerceAtLeast(0L)
    val totalSeconds = (safeMillis + 999L) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

fun formatSecondsCompact(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return buildString {
        if (h > 0) append("${h}h ")
        if (m > 0) append("${m}m ")
        if (sec > 0 || (h == 0 && m == 0)) append("${sec}s")
    }.trim()
}

fun formatSoundDisplay(presetId: String, customTitle: String?): String {
    val preset = SoundPreset.fromId(presetId)
    return if (preset == SoundPreset.CUSTOM_URI && !customTitle.isNullOrBlank()) {
        customTitle
    } else {
        preset.displayName
    }
}
