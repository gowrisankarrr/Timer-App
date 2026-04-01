package com.example.timerapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val workManager = WorkManager.getInstance(context)
        val notificationHelper = NotificationHelper(context)
        val prefs = context.getSharedPreferences("timer_prefs", Context.MODE_PRIVATE)

        val workMin = prefs.getLong("work_duration", 30L)
        val breakMin = prefs.getLong("break_duration", 10L)

        // Any interaction cancels the auto-termination
        prefs.edit().putBoolean("is_interaction_pending", false).apply()
        workManager.cancelAllWorkByTag("TERMINATION_TASK")

        when (intent.action) {
            "ACTION_OK" -> {
                FirebaseLogger.logEvent(context, "BREAK_ACCEPTED")
                
                // Mark as acknowledged to stop reminders
                prefs.edit().putBoolean("is_acknowledged", true).apply()
                workManager.cancelAllWorkByTag("REMINDER_TASK")
                notificationHelper.cancelNotification()

                // Start dynamic break timer
                val breakRequest = OneTimeWorkRequestBuilder<BreakWorker>()
                    .setInitialDelay(breakMin, TimeUnit.MINUTES)
                    .addTag("BREAK_TASK")
                    .build()
                workManager.enqueue(breakRequest)
            }
            "ACTION_RESTART" -> {
                FirebaseLogger.logEvent(context, "RESTART_CLICKED")
                notificationHelper.cancelNotification()

                // Start dynamic work timer
                val workRequest = OneTimeWorkRequestBuilder<WorkWorker>()
                    .setInitialDelay(workMin, TimeUnit.MINUTES)
                    .addTag("WORK_TASK")
                    .build()
                workManager.enqueue(workRequest)
            }
            "ACTION_END" -> {
                FirebaseLogger.logEvent(context, "SESSION_ENDED")
                FirebaseLogger.endSession(context, "ENDED_BY_USER")
                notificationHelper.cancelNotification()
                // Stop all timers
                workManager.cancelAllWork()
                prefs.edit().clear().apply()
            }
        }
    }
}
