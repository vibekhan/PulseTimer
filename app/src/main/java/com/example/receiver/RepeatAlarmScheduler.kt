package com.example.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.entity.RepeatAlarmEntity
import java.util.Calendar

class RepeatAlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun computeFirstTriggerMillis(alarm: RepeatAlarmEntity): Long {
        val now = System.currentTimeMillis()
        return if (alarm.useScheduledTime) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, alarm.scheduledHour)
                set(Calendar.MINUTE, alarm.scheduledMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now + 1000L) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            cal.timeInMillis
        } else {
            val delayMs = if (alarm.startDelaySeconds > 0) {
                alarm.startDelaySeconds * 1000L
            } else {
                alarm.intervalTotalSeconds() * 1000L
            }
            now + delayMs
        }
    }

    fun scheduleAt(alarmId: Long, triggerEpochMillis: Long) {
        val intent = Intent(context, RepeatAlarmReceiver::class.java).apply {
            action = RepeatAlarmReceiver.ACTION_TRIGGER
            putExtra(RepeatAlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canUseExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerEpochMillis,
                    pendingIntent
                )
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerEpochMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerEpochMillis,
                pendingIntent
            )
        }
    }

    fun cancel(alarmId: Long) {
        val intent = Intent(context, RepeatAlarmReceiver::class.java).apply {
            action = RepeatAlarmReceiver.ACTION_TRIGGER
            putExtra(RepeatAlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
