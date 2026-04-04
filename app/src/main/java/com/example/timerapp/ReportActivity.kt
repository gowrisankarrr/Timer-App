package com.example.timerapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.util.*

class ReportActivity : AppCompatActivity() {

    private lateinit var rvSessions: RecyclerView
    private lateinit var sessionAdapter: SessionAdapter
    private val db = FirebaseFirestore.getInstance()
    private val sessionsList = mutableListOf<SessionItem>()

    data class SessionItem(
        val id: String, 
        val name: String, 
        val work: Long, 
        val breakM: Long, 
        var status: String,
        val startDate: Date?,
        val totalTimeMinutes: Long
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report)

        rvSessions = findViewById(R.id.rvSessions)
        val btnRefresh = findViewById<Button>(R.id.btnRefresh)

        setupRecyclerView()
        fetchSessions()

        btnRefresh.setOnClickListener {
            fetchSessions()
        }
    }

    private fun setupRecyclerView() {
        sessionAdapter = SessionAdapter(sessionsList) { session ->
            val intent = Intent(this, SessionDetailActivity::class.java)
            intent.putExtra("SESSION_ID", session.id)
            intent.putExtra("TASK_NAME", session.name)
            startActivity(intent)
        }
        rvSessions.layoutManager = LinearLayoutManager(this)
        rvSessions.adapter = sessionAdapter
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
                    val startDate = doc.getTimestamp("startTime")?.toDate()
                    val totalTime = doc.getLong("totalTimeMinutes") ?: 0L
                    sessionsList.add(SessionItem(id, name, work, brk, status, startDate, totalTime))
                }
                sessionAdapter.updateData(sessionsList)
            }
    }
}
