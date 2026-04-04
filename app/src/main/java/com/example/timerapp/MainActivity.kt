package com.example.timerapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.google.android.material.chip.ChipGroup
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private val launcher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        if (it) startWork() else Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val taskNameInput = findViewById<EditText>(R.id.etTaskName)
        val workInput = findViewById<EditText>(R.id.etWorkDuration)
        val breakInput = findViewById<EditText>(R.id.etBreakDuration)
        val cgWork = findViewById<ChipGroup>(R.id.cgWorkDuration)
        val cgBreak = findViewById<ChipGroup>(R.id.cgBreakDuration)
        val btnStart = findViewById<Button>(R.id.btnStart)
        val btnViewReport = findViewById<Button>(R.id.btnViewReport)
        
        btnViewReport.setOnClickListener {
            startActivity(Intent(this, ReportActivity::class.java))
        }

        cgWork.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val chipId = checkedIds[0]
                val duration = when (chipId) {
                    R.id.chipWork10 -> "10"
                    R.id.chipWork20 -> "20"
                    R.id.chipWork30 -> "30"
                    R.id.chipWork40 -> "40"
                    else -> ""
                }
                if (duration.isNotEmpty()) workInput.setText(duration)
            }
        }

        cgBreak.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val chipId = checkedIds[0]
                val duration = when (chipId) {
                    R.id.chipBreak5 -> "5"
                    R.id.chipBreak10 -> "10"
                    R.id.chipBreak15 -> "15"
                    else -> ""
                }
                if (duration.isNotEmpty()) breakInput.setText(duration)
            }
        }

        btnStart.setOnClickListener {
            val taskName = taskNameInput.text.toString().trim()
            if (taskName.isEmpty()) {
                Toast.makeText(this, "Please enter a task name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val work = workInput.text.toString().toLongOrNull() ?: 30L
            val brk = breakInput.text.toString().toLongOrNull() ?: 10L

            val prefs = getSharedPreferences("timer_prefs", MODE_PRIVATE)
            prefs.edit()
                .putString("current_task_name", taskName)
                .putLong("work_duration", work)
                .putLong("break_duration", brk)
                .putBoolean("is_acknowledged", false)
                .apply()

            FirebaseLogger.startSession(this, taskName, work, brk)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                startWork()
            }
        }
    }

    private fun startWork() {
        val prefs = getSharedPreferences("timer_prefs", MODE_PRIVATE)
        val work = prefs.getLong("work_duration", 30L)

        val wm = WorkManager.getInstance(this)
        wm.cancelAllWork()
        
        val req = OneTimeWorkRequestBuilder<WorkWorker>()
            .setInitialDelay(work, TimeUnit.MINUTES)
            .addTag("WORK_TASK")
            .build()

        wm.enqueue(req)

        Toast.makeText(this, "Work timer started for " + prefs.getString("current_task_name", "task"), Toast.LENGTH_SHORT).show()
    }
}
