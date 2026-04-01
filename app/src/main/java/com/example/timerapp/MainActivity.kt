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

        val workInput = findViewById<EditText>(R.id.etWorkDuration)
        val breakInput = findViewById<EditText>(R.id.etBreakDuration)
        val btnStart = findViewById<Button>(R.id.btnStart)
        val btnViewReport = findViewById<Button>(R.id.btnViewReport)
        btnViewReport.setOnClickListener {
            startActivity(Intent(this, ReportActivity::class.java))
        }
        btnStart.setOnClickListener {
            val work = workInput.text.toString().toLongOrNull() ?: 1L
            val brk = breakInput.text.toString().toLongOrNull() ?: 1L

            val prefs = getSharedPreferences("timer_prefs", MODE_PRIVATE)
            prefs.edit()
                .putLong("work_duration", work)
                .putLong("break_duration", brk)
                .putBoolean("is_acknowledged", false)
                .apply()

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
        val work = prefs.getLong("work_duration", 1L)

        val wm = WorkManager.getInstance(this)
        wm.cancelAllWork()
        WorkManager.getInstance(this).cancelAllWorkByTag("WORK_TASK")
        val req = OneTimeWorkRequestBuilder<WorkWorker>()
            .setInitialDelay(work, TimeUnit.MINUTES)
            .addTag("WORK_TASK")
            .build()

        wm.enqueue(req)

        Toast.makeText(this, "Work started", Toast.LENGTH_SHORT).show()
    }
}