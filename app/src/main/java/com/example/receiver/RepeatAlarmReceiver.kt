package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.PulseTimerApp
import com.example.audio.WorkoutSoundEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RepeatAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as PulseTimerApp
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return

        when (intent.action) {
            ACTION_DISMISS -> {
                val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, alarmId.toInt() + 2000)
                app.notificationHelper.cancelNotification(notifId)
                app.soundEngine.stopPreview()
            }

            ACTION_SNOOZE -> {
                val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, alarmId.toInt() + 2000)
                app.notificationHelper.cancelNotification(notifId)
                app.soundEngine.stopPreview()
                val nextMillis = System.currentTimeMillis() + 60_000L
                app.alarmScheduler.scheduleAt(alarmId, nextMillis)
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val alarm = app.repository.getRepeatAlarmById(alarmId)
                        if (alarm != null) {
                            app.repository.updateRepeatAlarm(
                                alarm.copy(isEnabled = true, nextTriggerEpochMillis = nextMillis)
                            )
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }

            ACTION_TRIGGER -> {
                val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PulseTimer::AlarmTrigger")
                wl.acquire(15_000L)

                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val alarm = app.repository.getRepeatAlarmById(alarmId) ?: return@launch
                        if (!alarm.isEnabled) return@launch

                        val total = alarm.repeatCount.coerceAtLeast(1)
                        val firedNumber = if (alarm.isContinuous) {
                            0
                        } else {
                            (total - alarm.remainingRepeats + 1).coerceIn(1, total)
                        }

                        val newRemaining = if (alarm.isContinuous) {
                            alarm.remainingRepeats
                        } else {
                            (alarm.remainingRepeats - 1).coerceAtLeast(0)
                        }

                        val shouldRepeatAgain = alarm.isContinuous || newRemaining > 0
                        val nextTrigger = if (shouldRepeatAgain) {
                            System.currentTimeMillis() + (alarm.intervalTotalSeconds() * 1000L)
                        } else {
                            0L
                        }

                        val body = if (alarm.isContinuous) {
                            "Continuous alert • ${alarm.intervalSummary()}"
                        } else if (shouldRepeatAgain) {
                            "Ring $firedNumber of $total • Next in ${alarm.intervalSummary().removePrefix("Every ")}"
                        } else {
                            "Final ring ($firedNumber of $total) complete"
                        }

                        app.soundEngine.playSound(
                            presetId = alarm.soundPreset,
                            customUriString = alarm.customSoundUri,
                            useAlarmStream = app.repository.settings.value.useAlarmStream
                        )
                        if (alarm.vibrate && app.repository.settings.value.vibrateEnabled) {
                            app.soundEngine.vibrate(WorkoutSoundEngine.VibrationPattern.ALARM)
                        }
                        app.notificationHelper.showRepeatAlarmNotification(
                            alarmId = alarm.id,
                            label = alarm.label,
                            bodyText = body
                        )

                        app.repository.updateRepeatAlarm(
                            alarm.copy(
                                isEnabled = shouldRepeatAgain,
                                remainingRepeats = if (shouldRepeatAgain) newRemaining else alarm.repeatCount,
                                nextTriggerEpochMillis = nextTrigger
                            )
                        )

                        if (shouldRepeatAgain) {
                            app.alarmScheduler.scheduleAt(alarm.id, nextTrigger)
                        }
                    } finally {
                        runCatching { if (wl.isHeld) wl.release() }
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER = "com.example.pulsetimer.ALARM_TRIGGER"
        const val ACTION_DISMISS = "com.example.pulsetimer.ALARM_DISMISS"
        const val ACTION_SNOOZE = "com.example.pulsetimer.ALARM_SNOOZE"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
