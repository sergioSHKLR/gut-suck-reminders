package com.sergioshklr.gutsuck

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.DetectedActivity
import android.app.PendingIntent

class MainActivity : AppCompatActivity() {

    private lateinit var etAnnouncements: EditText
    private lateinit var etInterval: EditText
    private lateinit var btnToggle: Button
    private lateinit var tvStatus: TextView

    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }
    private var monitoring = false

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) registerTransitions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etAnnouncements = findViewById(R.id.etAnnouncements)
        etInterval = findViewById(R.id.etInterval)
        btnToggle = findViewById(R.id.btnToggle)
        tvStatus = findViewById(R.id.tvStatus)

        etAnnouncements.setText(prefs.getString("announcements", "Suck it in\nTighten your core"))
        etInterval.setText(prefs.getInt("interval", 45).toString())

        btnToggle.setOnClickListener { toggleMonitoring() }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            registerTransitions()
        }
    }

    private fun toggleMonitoring() {
        monitoring = !monitoring
        saveSettings()
        if (monitoring) {
            btnToggle.text = "Stop Monitoring"
            tvStatus.text = "Status: Monitoring (starts on walk/run)"
            startService(Intent(this, ReminderService::class.java).apply {
                putExtra("announcements", etAnnouncements.text.toString())
                putExtra("interval", etInterval.text.toString().toIntOrNull() ?: 45)
            })
        } else {
            btnToggle.text = "Start Monitoring"
            tvStatus.text = "Status: Idle"
            stopService(Intent(this, ReminderService::class.java))
        }
    }

    private fun saveSettings() {
        prefs.edit()
            .putString("announcements", etAnnouncements.text.toString())
            .putInt("interval", etInterval.text.toString().toIntOrNull() ?: 45)
            .apply()
    }

    private fun registerTransitions() {
        val transitions = listOf(
            ActivityTransition.Builder().setActivityType(DetectedActivity.WALKING).setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER).build(),
            ActivityTransition.Builder().setActivityType(DetectedActivity.WALKING).setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_EXIT).build(),
            ActivityTransition.Builder().setActivityType(DetectedActivity.RUNNING).setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER).build(),
            ActivityTransition.Builder().setActivityType(DetectedActivity.RUNNING).setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_EXIT).build()
        )
        val request = ActivityTransitionRequest(transitions)
        val intent = Intent(this, ActivityTransitionReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
        ActivityRecognition.getClient(this).requestActivityTransitionUpdates(request, pendingIntent)
    }
}
