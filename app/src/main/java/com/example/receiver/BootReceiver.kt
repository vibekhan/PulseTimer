package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.PulseTimerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val app = context.applicationContext as PulseTimerApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                val enabled = app.repository.getEnabledRepeatAlarms()
                for (alarm in enabled) {
                    val trigger = if (alarm.nextTriggerEpochMillis > now + 2000L) {
                        alarm.nextTriggerEpochMillis
                    } else {
                        app.alarmScheduler.computeFirstTriggerMillis(alarm)
                    }
                    app.repository.updateRepeatAlarm(alarm.copy(nextTriggerEpochMillis = trigger))
                    app.alarmScheduler.scheduleAt(alarm.id, trigger)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
