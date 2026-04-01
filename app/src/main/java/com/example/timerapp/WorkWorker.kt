package com.example.timerapp

import android.content.Context
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class WorkWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        FirebaseLogger.logEvent(applicationContext, "BREAK_TRIGGERED")

        val notificationHelper = NotificationHelper(applicationContext)
        notificationHelper.showBreakNotification()

        // Reset acknowledgment status in SharedPreferences
        val prefs = applicationContext.getSharedPreferences("timer_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_acknowledged", false).apply()

        // Schedule ReminderWorker in case user doesn't click OK
        val reminderRequest = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(1, TimeUnit.MINUTES)
            .addTag("REMINDER_TASK")
            .build()

        WorkManager.getInstance(applicationContext).enqueue(reminderRequest)

        return Result.success()
    }
}
