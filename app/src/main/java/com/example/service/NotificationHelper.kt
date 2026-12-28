package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.model.ActiveSessionType
import com.example.model.TimerPhase
import com.example.model.formatDurationMillis
import com.example.receiver.RepeatAlarmReceiver

class NotificationHelper(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createChannels()
    }

    fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ongoingChannel = NotificationChannel(
                CHANNEL_ONGOING,
                "Active Workout Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows the live countdown while a workout or timer runs in the background."
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }

            val alarmChannel = NotificationChannel(
                CHANNEL_ALARM,
                "Workout Alarms & Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority alerts for repeating workout alarms and completed timers."
                enableVibration(true)
                // Custom sound is played directly by WorkoutSoundEngine for exact preset/URI control
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            notificationManager.createNotificationChannel(ongoingChannel)
            notificationManager.createNotificationChannel(alarmChannel)
        }
    }

    fun buildOngoingNotification(state: ActiveTimerUiState): Notification {
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleActionIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, TimerForegroundService::class.java).apply {
                action = if (state.isRunning) TimerForegroundService.ACTION_PAUSE
                else TimerForegroundService.ACTION_RESUME
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            context,
            2,
            Intent(context, TimerForegroundService::class.java).apply {
                action = TimerForegroundService.ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeText = formatDurationMillis(state.remainingMillis)
        val title = when (state.sessionType) {
            ActiveSessionType.INTERVAL -> "${state.phase.label} • ${state.title}"
            ActiveSessionType.QUICK_TIMER -> if (state.phase == TimerPhase.REPEAT_WAIT) {
                "Waiting for next alarm • ${state.title}"
            } else {
                state.title
            }
            ActiveSessionType.NONE -> "PulseTimer"
        }

        val subtitle = buildString {
            append(timeText)
            if (state.totalRounds > 1 && state.sessionType == ActiveSessionType.INTERVAL) {
                append("  •  Round ${state.currentRound}/${state.totalRounds}")
            } else if (state.totalRepeats > 1 && state.sessionType == ActiveSessionType.QUICK_TIMER) {
                append("  •  ${state.currentRepeat}/${state.totalRepeats}")
            }
            if (state.isPaused) append(" (Paused)")
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_notif_timer)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .addAction(
                0,
                if (state.isRunning) "Pause" else "Resume",
                toggleActionIntent
            )

        if (state.sessionType == ActiveSessionType.INTERVAL && state.totalSteps > 1) {
            val skipIntent = PendingIntent.getService(
                context,
                3,
                Intent(context, TimerForegroundService::class.java).apply {
                    action = TimerForegroundService.ACTION_SKIP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Skip", skipIntent)
        }

        builder.addAction(0, "Stop", stopIntent)
        return builder.build()
    }

    fun showRepeatAlarmNotification(
        alarmId: Long,
        label: String,
        bodyText: String,
        notificationId: Int = (alarmId.toInt() + 2000)
    ) {
        val openIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_TAB, 1)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 10000,
            Intent(context, RepeatAlarmReceiver::class.java).apply {
                action = RepeatAlarmReceiver.ACTION_DISMISS
                putExtra(RepeatAlarmReceiver.EXTRA_ALARM_ID, alarmId)
                putExtra(RepeatAlarmReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 20000,
            Intent(context, RepeatAlarmReceiver::class.java).apply {
                action = RepeatAlarmReceiver.ACTION_SNOOZE
                putExtra(RepeatAlarmReceiver.EXTRA_ALARM_ID, alarmId)
                putExtra(RepeatAlarmReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_notif_timer)
            .setContentTitle(label)
            .setContentText(bodyText)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, "Snooze 1m", snoozeIntent)
            .addAction(0, "Dismiss", dismissIntent)
            .build()

        notificationManager.notify(notificationId, notification)
    }

    fun showTimerCompleteNotification(title: String, message: String) {
        val openIntent = PendingIntent.getActivity(
            context,
            901,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_notif_timer)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        notificationManager.notify(COMPLETE_NOTIFICATION_ID, notification)
    }

    fun cancelNotification(notificationId: Int) {
        notificationManager.cancel(notificationId)
    }

    companion object {
        const val CHANNEL_ONGOING = "pulse_timer_ongoing"
        const val CHANNEL_ALARM = "pulse_alarm_alert"
        const val ONGOING_NOTIFICATION_ID = 1001
        const val COMPLETE_NOTIFICATION_ID = 1002
    }
}
