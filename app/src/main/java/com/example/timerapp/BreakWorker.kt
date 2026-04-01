package com.example.timerapp

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class BreakWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        FirebaseLogger.logEvent("BREAK_COMPLETED")

        val notificationHelper = NotificationHelper(applicationContext)
        notificationHelper.showRestartEndNotification()
        return Result.success()
    }
}
