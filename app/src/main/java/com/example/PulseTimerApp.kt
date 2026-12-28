package com.example

import android.app.Application
import com.example.audio.WorkoutSoundEngine
import com.example.data.PulseDatabase
import com.example.data.PulseRepository
import com.example.receiver.RepeatAlarmScheduler
import com.example.service.NotificationHelper
import com.example.service.TimerEngine
import com.example.service.TimerForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PulseTimerApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: PulseDatabase
        private set
    lateinit var repository: PulseRepository
        private set
    lateinit var soundEngine: WorkoutSoundEngine
        private set
    lateinit var notificationHelper: NotificationHelper
        private set
    lateinit var alarmScheduler: RepeatAlarmScheduler
        private set
    lateinit var timerEngine: TimerEngine
        private set

    override fun onCreate() {
        super.onCreate()
        database = PulseDatabase.getInstance(this)
        repository = PulseRepository(this, database.pulseDao())
        soundEngine = WorkoutSoundEngine(this)
        notificationHelper = NotificationHelper(this)
        alarmScheduler = RepeatAlarmScheduler(this)
        timerEngine = TimerEngine(soundEngine, repository, notificationHelper).apply {
            onServiceStateChanged = { shouldRun ->
                if (shouldRun) {
                    TimerForegroundService.start(this@PulseTimerApp)
                } else {
                    TimerForegroundService.stop(this@PulseTimerApp)
                }
            }
        }

        appScope.launch {
            repository.seedIfNeeded()
        }
    }
}
