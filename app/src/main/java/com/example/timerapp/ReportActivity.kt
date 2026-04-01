package com.example.timerapp

import android.os.Bundle
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class ReportActivity : AppCompatActivity() {

    private lateinit var pieChartView: PieChartView
    private lateinit var tvLegend: TextView
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report)

        pieChartView = findViewById(R.id.pieChartView)
        tvLegend = findViewById(R.id.tvLegend)
        val btnRefresh = findViewById<Button>(R.id.btnRefresh)

        fetchReportData()

        btnRefresh.setOnClickListener {
            fetchReportData()
        }
    }

    private fun fetchReportData() {
        tvLegend.text = "Fetching data..."
        db.collection("user_logs")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                tvLegend.text = "" // Clear the loading text
                if (result.isEmpty) {
                    tvLegend.text = "No logs found."
                    pieChartView.setData(emptyMap())
                    return@addOnSuccessListener
                }

                val counts = mutableMapOf<String, Int>()
                for (document in result) {
                    val event = document.getString("event") ?: "Unknown"
                    counts[event] = counts.getOrDefault(event, 0) + 1
                }

                pieChartView.setData(counts)
                updateLegend(counts)
            }
            .addOnFailureListener { e ->
                tvLegend.text = "Error fetching data: ${e.message}"
            }
    }

    private fun updateLegend(counts: Map<String, Int>) {
        val total = counts.values.sum()
        var colorIndex = 0
        
        tvLegend.text = "" // Clear before updating
        
        counts.forEach { (event, count) ->
            val percentage = (count.toFloat() / total * 100).toInt()
            val text = "● $event: $count ($percentage%)\n"
            
            val spannable = SpannableString(text)
            spannable.setSpan(
                ForegroundColorSpan(pieChartView.getColorForIndex(colorIndex)),
                0, 1, // Color only the dot
                SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            
            tvLegend.append(spannable)
            colorIndex++
        }
    }
}
