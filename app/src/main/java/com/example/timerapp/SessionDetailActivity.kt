package com.example.timerapp

import android.app.AlertDialog
import android.os.Bundle
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.work.WorkManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

class SessionDetailActivity : AppCompatActivity() {

    private lateinit var pieChartViewBehavior: PieChartView
    private lateinit var pieChartViewTime: PieChartView
    private lateinit var tvLegendBehavior: TextView
    private lateinit var tvLegendTime: TextView
    private lateinit var tvSessionInfo: TextView
    private lateinit var tvDistractions: TextView
    private lateinit var tvTaskTitle: TextView
    private lateinit var btnDelete: ImageButton
    private lateinit var btnComplete: ImageButton

    private val db = FirebaseFirestore.getInstance()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private var sessionId: String? = null
    private var taskName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_session_detail)

        sessionId = intent.getStringExtra("SESSION_ID")
        taskName = intent.getStringExtra("TASK_NAME")

        pieChartViewBehavior = findViewById(R.id.pieChartViewBehaviorDetail)
        pieChartViewTime = findViewById(R.id.pieChartViewTimeDetail)
        tvLegendBehavior = findViewById(R.id.tvLegendBehaviorDetail)
        tvLegendTime = findViewById(R.id.tvLegendTimeDetail)
        tvSessionInfo = findViewById(R.id.tvSessionInfoDetail)
        tvDistractions = findViewById(R.id.tvDistractionsDetail)
        tvTaskTitle = findViewById(R.id.tvDetailTaskTitle)
        btnDelete = findViewById(R.id.btnDeleteSessionDetail)
        btnComplete = findViewById(R.id.btnCompleteSessionDetail)

        tvTaskTitle.text = taskName ?: "Session Details"

        sessionId?.let { fetchLogsForSession(it) }

        btnDelete.setOnClickListener {
            showDeleteConfirmation()
        }

        btnComplete.setOnClickListener {
            showCompletionDialog()
        }
    }

    private fun fetchLogsForSession(id: String) {
        db.collection("sessions").document(id).get().addOnSuccessListener { sessionDoc ->
            val status = sessionDoc.getString("status") ?: "Unknown"
            val totalMinutes = sessionDoc.getLong("totalTimeMinutes") ?: 0L
            val distractions = sessionDoc.getString("distractions") ?: ""
            val work = sessionDoc.getLong("workDuration") ?: 0L
            val brk = sessionDoc.getLong("breakDuration") ?: 0L
            
            val startTime = sessionDoc.getTimestamp("startTime")?.toDate()
            val endTime = sessionDoc.getTimestamp("endTime")?.toDate()
            val startStr = startTime?.let { timeFormat.format(it) } ?: "N/A"
            val endStr = endTime?.let { timeFormat.format(it) } ?: "N/A"

            btnComplete.visibility = if (status == "IN_PROGRESS") View.VISIBLE else View.GONE

            tvSessionInfo.text = "Planned: ${work}m Work / ${brk}m Break\n" +
                    "Time: $startStr - $endStr ($totalMinutes min)\n" +
                    "Status: $status"
            
            tvDistractions.text = if (distractions.isNotEmpty()) "Distractions: $distractions" else ""

            // Time Distribution
            val workMs = sessionDoc.getLong("workMs") ?: 0L
            val breakMs = sessionDoc.getLong("breakMs") ?: 0L
            val idleMs = sessionDoc.getLong("idleMs") ?: 0L
            val timeCounts = mapOf(
                "Work" to (workMs / 60000).toInt(),
                "Break" to (breakMs / 60000).toInt(),
                "Idle" to (idleMs / 60000).toInt()
            ).filter { it.value > 0 }

            if (timeCounts.isEmpty()) {
                tvLegendTime.text = "No time data."
                pieChartViewTime.setData(emptyMap())
            } else {
                pieChartViewTime.setData(timeCounts)
                updateLegend(tvLegendTime, pieChartViewTime, timeCounts, "min")
            }

            // Behavior Logs
            db.collection("sessions").document(id).collection("logs")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener { result ->
                    val behaviorCounts = mutableMapOf<String, Int>()
                    for (document in result) {
                        val event = document.getString("event") ?: "Unknown"
                        if (!event.startsWith("SESSION_END")) {
                            behaviorCounts[event] = behaviorCounts.getOrDefault(event, 0) + 1
                        }
                    }
                    if (behaviorCounts.isEmpty()) {
                        tvLegendBehavior.text = "No behavior data."
                        pieChartViewBehavior.setData(emptyMap())
                    } else {
                        pieChartViewBehavior.setData(behaviorCounts)
                        updateLegend(tvLegendBehavior, pieChartViewBehavior, behaviorCounts, "times")
                    }
                }
        }
    }

    private fun showCompletionDialog() {
        val input = EditText(this)
        input.hint = "Any issues or distractions faced?"
        AlertDialog.Builder(this)
            .setTitle("Complete Session")
            .setView(input)
            .setPositiveButton("Finish") { _, _ ->
                val distractions = input.text.toString().trim()
                sessionId?.let {
                    FirebaseLogger.markAsCompleted(this, it, distractions)
                    // Check if it's current
                    val currentId = getSharedPreferences("timer_prefs", MODE_PRIVATE).getString("current_session_id", null)
                    if (it == currentId) {
                        WorkManager.getInstance(this).cancelAllWork()
                        NotificationHelper(this).cancelNotification()
                        getSharedPreferences("timer_prefs", MODE_PRIVATE).edit().clear().apply()
                    }
                    fetchLogsForSession(it)
                }
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showDeleteConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Delete Session")
            .setMessage("Are you sure?")
            .setPositiveButton("Delete") { _, _ ->
                sessionId?.let { id ->
                    db.collection("sessions").document(id).collection("logs").get().addOnSuccessListener { result ->
                        val batch = db.batch()
                        for (doc in result) batch.delete(doc.reference)
                        batch.delete(db.collection("sessions").document(id))
                        batch.commit().addOnSuccessListener {
                            Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                }
            }.setNegativeButton("Cancel", null).show()
    }

    private fun updateLegend(textView: TextView, chartView: PieChartView, counts: Map<String, Int>, unit: String) {
        val total = counts.values.sum()
        var colorIndex = 0
        textView.text = ""
        counts.forEach { (label, count) ->
            val percentage = if (total > 0) (count.toFloat() / total * 100).toInt() else 0
            val text = "● $label: $count $unit ($percentage%)\n"
            val spannable = SpannableString(text)
            spannable.setSpan(ForegroundColorSpan(chartView.getColorForIndex(colorIndex)), 0, 1, SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE)
            textView.append(spannable)
            colorIndex++
        }
    }
}
