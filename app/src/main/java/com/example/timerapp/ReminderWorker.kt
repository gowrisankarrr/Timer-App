package com.example.timerapp

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("timer_prefs", Context.MODE_PRIVATE)
        val isAcknowledged = prefs.getBoolean("is_acknowledged", false)

        if (!isAcknowledged) {
            val notificationHelper = NotificationHelper(applicationContext)
            notificationHelper.showBreakNotification()
        }

        return Result.success()
    }
}
