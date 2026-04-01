package com.example.timerapp

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

object FirebaseLogger {
    private val db = FirebaseFirestore.getInstance()

    fun logEvent(event: String) {
        val log = hashMapOf(
            "event" to event,
            "timestamp" to Calendar.getInstance().time
        )
        db.collection("user_logs")
            .add(log)
            .addOnFailureListener { e ->
                // Log failure if needed
            }
    }

    fun logEvent(context: Context, event: String) {
        logEvent(event)
    }

    fun endSession(context: Context, reason: String) {
        logEvent("SESSION_END: $reason")
    }
}
