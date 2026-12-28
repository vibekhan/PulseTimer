package com.example.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.PulseTimerApp

class TimerForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    private val app: PulseTimerApp
        get() = application as PulseTimerApp

    override fun onCreate() {
        super.onCreate()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PulseTimer::ActiveTimerWakeLock")
            .apply { setReferenceCounted(false) }

        app.timerEngine.onNotificationUpdate = { state ->
            if (state.isRunning || state.isPaused) {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                nm.notify(
                    NotificationHelper.ONGOING_NOTIFICATION_ID,
                    app.notificationHelper.buildOngoingNotification(state)
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                acquireWakeLock()
                startForegroundCompat()
            }
            ACTION_PAUSE -> {
                app.timerEngine.pause()
                releaseWakeLock()
            }
            ACTION_RESUME -> {
                acquireWakeLock()
                app.timerEngine.resume()
                startForegroundCompat()
            }
            ACTION_SKIP -> {
                app.timerEngine.skipStep()
            }
            ACTION_STOP -> {
                app.timerEngine.stop()
                stopSelfClean()
            }
            else -> {
                if (app.timerEngine.state.value.isRunning) {
                    acquireWakeLock()
                    startForegroundCompat()
                } else {
                    stopSelfClean()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundCompat() {
        val notification = app.notificationHelper.buildOngoingNotification(app.timerEngine.state.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.ONGOING_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.ONGOING_NOTIFICATION_ID, notification)
        }
    }

    private fun stopSelfClean() {
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == false) {
                // Safety timeout: 3 hours max continuous workout wake lock
                wakeLock?.acquire(3 * 60 * 60 * 1000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
    }

    override fun onDestroy() {
        app.timerEngine.onNotificationUpdate = null
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.pulsetimer.ACTION_START"
        const val ACTION_PAUSE = "com.example.pulsetimer.ACTION_PAUSE"
        const val ACTION_RESUME = "com.example.pulsetimer.ACTION_RESUME"
        const val ACTION_SKIP = "com.example.pulsetimer.ACTION_SKIP"
        const val ACTION_STOP = "com.example.pulsetimer.ACTION_STOP"

        fun start(context: Context) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.stopService(intent) }
        }
    }
}
