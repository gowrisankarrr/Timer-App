package com.example.timerapp

import android.app.AlertDialog
import android.os.Bundle
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.work.WorkManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

class ReportActivity : AppCompatActivity() {

    private lateinit var pieChartViewBehavior: PieChartView
    private lateinit var pieChartViewTime: PieChartView
    private lateinit var tvLegendBehavior: TextView
    private lateinit var tvLegendTime: TextView
    private lateinit var tvSessionInfo: TextView
    private lateinit var tvDistractions: TextView
    private lateinit var spinnerSessions: Spinner
    private lateinit var btnDeleteSession: ImageButton
    private lateinit var btnCompleteSession: ImageButton
    private val db = FirebaseFirestore.getInstance()
    private val sessionsList = mutableListOf<SessionItem>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    data class SessionItem(val id: String, val name: String, val work: Long, val breakM: Long, var status: String) {
        override fun toString(): String = name
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report)

        pieChartViewBehavior = findViewById(R.id.pieChartViewBehavior)
        pieChartViewTime = findViewById(R.id.pieChartViewTime)
        tvLegendBehavior = findViewById(R.id.tvLegendBehavior)
        tvLegendTime = findViewById(R.id.tvLegendTime)
        tvSessionInfo = findViewById(R.id.tvSessionInfo)
        tvDistractions = findViewById(R.id.tvDistractions)
        spinnerSessions = findViewById(R.id.spinnerSessions)
        btnDeleteSession = findViewById(R.id.btnDeleteSession)
        btnCompleteSession = findViewById(R.id.btnCompleteSession)
        val btnRefresh = findViewById<Button>(R.id.btnRefresh)

        fetchSessions()

        btnRefresh.setOnClickListener {
            fetchSessions()
        }

        btnDeleteSession.setOnClickListener {
            val position = spinnerSessions.selectedItemPosition
            if (position != AdapterView.INVALID_POSITION && sessionsList.isNotEmpty()) {
                val session = sessionsList[position]
                showDeleteConfirmation(session)
            }
        }

        btnCompleteSession.setOnClickListener {
            val position = spinnerSessions.selectedItemPosition
            if (position != AdapterView.INVALID_POSITION && sessionsList.isNotEmpty()) {
                val session = sessionsList[position]
                showCompletionDialog(session)
            }
        }

        spinnerSessions.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val session = sessionsList[position]
                btnCompleteSession.visibility = if (session.status == "IN_PROGRESS") View.VISIBLE else View.GONE
                fetchLogsForSession(session)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun showCompletionDialog(session: SessionItem) {
        val input = EditText(this)
        input.hint = "Any issues or distractions faced?"

        AlertDialog.Builder(this)
            .setTitle("Complete Session")
            .setMessage("Session: ${session.name}\nStatus: ${session.status}")
            .setView(input)
            .setPositiveButton("Finish") { _, _ ->
                val distractions = input.text.toString().trim()
                FirebaseLogger.markAsCompleted(this, session.id, distractions)

                // Cancel all ongoing work and notifications if this was the active session
                val prefs = getSharedPreferences("timer_prefs", MODE_PRIVATE)
                val currentSessionId = prefs.getString("current_session_id", null)

                if (session.id == currentSessionId) {
                    WorkManager.getInstance(this).cancelAllWork()
                    NotificationHelper(this).cancelNotification()
                    prefs.edit().clear().apply()
                }

                Toast.makeText(this, "Session marked as completed", Toast.LENGTH_SHORT).show()
                fetchSessions()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeleteConfirmation(session: SessionItem) {
        AlertDialog.Builder(this)
            .setTitle("Delete Session")
            .setMessage("Are you sure you want to delete '${session.name}'?")
            .setPositiveButton("Delete") { _, _ ->
                deleteSessionFromFirebase(session)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteSessionFromFirebase(session: SessionItem) {
        db.collection("sessions").document(session.id).collection("logs")
            .get()
            .addOnSuccessListener { result ->
                val batch = db.batch()
                for (doc in result) batch.delete(doc.reference)
                batch.delete(db.collection("sessions").document(session.id))
                batch.commit().addOnSuccessListener {
                    Toast.makeText(this, "Session deleted", Toast.LENGTH_SHORT).show()
                    fetchSessions()
                }
            }
    }

    private fun fetchSessions() {
        db.collection("sessions")
            .orderBy("startTime", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                sessionsList.clear()
                for (doc in result) {
                    val id = doc.id
                    val name = doc.getString("taskName") ?: "Unnamed"
                    val work = doc.getLong("workDuration") ?: 0L
                    val brk = doc.getLong("breakDuration") ?: 0L
                    val status = doc.getString("status") ?: "Unknown"
                    sessionsList.add(SessionItem(id, name, work, brk, status))
                }

                val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, sessionsList)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerSessions.adapter = adapter

                if (sessionsList.isEmpty()) {
                    tvSessionInfo.text = "No sessions found."
                    pieChartViewBehavior.setData(emptyMap())
                    pieChartViewTime.setData(emptyMap())
                    tvDistractions.text = ""
                    btnDeleteSession.visibility = View.GONE
                    btnCompleteSession.visibility = View.GONE
                } else {
                    btnDeleteSession.visibility = View.VISIBLE
                }
            }
    }

    private fun fetchLogsForSession(sessionItem: SessionItem) {
        tvLegendBehavior.text = "Fetching behavior data..."
        tvLegendTime.text = "Fetching time data..."

        db.collection("sessions").document(sessionItem.id).get().addOnSuccessListener { sessionDoc ->
            val totalMinutes = sessionDoc.getLong("totalTimeMinutes") ?: 0L
            val status = sessionDoc.getString("status") ?: "Unknown"
            val distractions = sessionDoc.getString("distractions") ?: ""
            
            val startTime = sessionDoc.getTimestamp("startTime")?.toDate()
            val endTime = sessionDoc.getTimestamp("endTime")?.toDate()

            val startStr = startTime?.let { timeFormat.format(it) } ?: "N/A"
            val endStr = endTime?.let { timeFormat.format(it) } ?: "N/A"

            val workMs = sessionDoc.getLong("workMs") ?: 0L
            val breakMs = sessionDoc.getLong("breakMs") ?: 0L
            val idleMs = sessionDoc.getLong("idleMs") ?: 0L

            val timeCounts = mapOf(
                "Work" to (workMs / 60000).toInt(),
                "Break" to (breakMs / 60000).toInt(),
                "Idle" to (idleMs / 60000).toInt()
            ).filter { it.value > 0 }

            tvSessionInfo.text = "Task: ${sessionItem.name}\n" +
                    "Planned: ${sessionItem.work}m Work / ${sessionItem.breakM}m Break\n" +
                    "Time: $startStr - $endStr ($totalMinutes min)\n" +
                    "Status: $status"

            tvDistractions.text = if (distractions.isNotEmpty()) "Distractions: $distractions" else ""

            if (timeCounts.isEmpty()) {
                tvLegendTime.text = "No time data recorded."
                pieChartViewTime.setData(emptyMap())
            } else {
                pieChartViewTime.setData(timeCounts)
                updateLegend(tvLegendTime, pieChartViewTime, timeCounts, "min")
            }

            db.collection("sessions").document(sessionItem.id).collection("logs")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener { result ->
                    tvLegendBehavior.text = ""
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
