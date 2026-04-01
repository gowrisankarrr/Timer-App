package com.example.timerapp

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

object FirebaseLogger {
    private val db = FirebaseFirestore.getInstance()

    fun startSession(context: Context, taskName: String, workDuration: Long, breakDuration: Long) {
        val sessionId = UUID.randomUUID().toString()
        val prefs = context.getSharedPreferences("timer_prefs", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        
        prefs.edit()
            .putString("current_session_id", sessionId)
            .putString("current_task_name", taskName)
            .putLong("session_start_time", now)
            .putLong("last_state_change_time", now)
            .putString("current_state", "WORK")
            .putLong("total_work_ms", 0L)
            .putLong("total_break_ms", 0L)
            .putLong("total_idle_ms", 0L)
            .apply()

        val sessionData = hashMapOf(
            "sessionId" to sessionId,
            "taskName" to taskName,
            "workDuration" to workDuration,
            "breakDuration" to breakDuration,
            "startTime" to Calendar.getInstance().time,
            "status" to "IN_PROGRESS",
            "workMs" to 0L,
            "breakMs" to 0L,
            "idleMs" to 0L
        )

        db.collection("sessions").document(sessionId).set(sessionData)
    }

    fun updateState(context: Context, newState: String) {
        val prefs = context.getSharedPreferences("timer_prefs", Context.MODE_PRIVATE)
        val sessionId = prefs.getString("current_session_id", null) ?: return
        val lastState = prefs.getString("current_state", "IDLE") ?: "IDLE"
        val lastChangeTime = prefs.getLong("last_state_change_time", System.currentTimeMillis())
        val now = System.currentTimeMillis()
        val duration = now - lastChangeTime

        val key = when (lastState) {
            "WORK" -> "total_work_ms"
            "BREAK" -> "total_break_ms"
            else -> "total_idle_ms"
        }

        val currentTotal = prefs.getLong(key, 0L)
        prefs.edit()
            .putLong(key, currentTotal + duration)
            .putString("current_state", newState)
            .putLong("last_state_change_time", now)
            .apply()

        // Sync to Firestore
        val firestoreKey = when (lastState) {
            "WORK" -> "workMs"
            "BREAK" -> "breakMs"
            else -> "idleMs"
        }
        db.collection("sessions").document(sessionId).update(firestoreKey, currentTotal + duration)
    }

    fun logEvent(context: Context, event: String) {
        val prefs = context.getSharedPreferences("timer_prefs", Context.MODE_PRIVATE)
        val sessionId = prefs.getString("current_session_id", null) ?: return
        
        val log = hashMapOf(
            "event" to event,
            "timestamp" to Calendar.getInstance().time
        )
        
        db.collection("sessions").document(sessionId)
            .collection("logs").add(log)
            
        // Automatic state mapping for common events
        when (event) {
            "BREAK_TRIGGERED" -> updateState(context, "IDLE")
            "BREAK_ACCEPTED" -> updateState(context, "BREAK")
            "BREAK_COMPLETED" -> updateState(context, "IDLE")
            "RESTART_CLICKED" -> updateState(context, "WORK")
        }
    }

    fun logEvent(event: String) {
        val log = hashMapOf(
            "event" to event,
            "timestamp" to Calendar.getInstance().time
        )
        db.collection("user_logs").add(log)
    }

    fun endSession(context: Context, reason: String) {
        updateState(context, "ENDED") // Finalize the last state's time
        val prefs = context.getSharedPreferences("timer_prefs", Context.MODE_PRIVATE)
        val sessionId = prefs.getString("current_session_id", null) ?: return
        val startTimeMillis = prefs.getLong("session_start_time", 0L)
        val endTimeMillis = System.currentTimeMillis()
        val totalMinutes = if (startTimeMillis > 0) (endTimeMillis - startTimeMillis) / 60000 else 0L
        
        db.collection("sessions").document(sessionId)
            .update(
                "status", "COMPLETED",
                "endTime", Calendar.getInstance().time,
                "endReason", reason,
                "totalTimeMinutes", totalMinutes
            )
            
        logEvent(context, "SESSION_END: $reason")
    }
}
