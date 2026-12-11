package com.sergioshklr.gutsuck

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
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
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var etAnnouncements: EditText
    private lateinit var etInterval: EditText
    private lateinit var btnToggle: Button
    private lateinit var btnTest: Button
    private lateinit var btnPickChime: Button
    private lateinit var tvStatus: TextView
    private lateinit var tvChime: TextView

    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }
    private var monitoring = false
    private var tts: TextToSpeech? = null
    private var chimeUri: String? = null
    private var testIndex = 0

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) registerTransitions()
    }

    private val pickAudio = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            chimeUri = it.toString()
            prefs.edit().putString("chime_uri", chimeUri).apply()
            tvChime.text = "Custom chime selected"
            contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etAnnouncements = findViewById(R.id.etAnnouncements)
        etInterval = findViewById(R.id.etInterval)
        btnToggle = findViewById(R.id.btnToggle)
        btnTest = findViewById(R.id.btnTest)
        btnPickChime = findViewById(R.id.btnPickChime)
        tvStatus = findViewById(R.id.tvStatus)
        tvChime = findViewById(R.id.tvChime)

        etAnnouncements.setText(prefs.getString("announcements", "Suck it in\nTighten your core"))
        etInterval.setText(prefs.getInt("interval", 45).toString())
        chimeUri = prefs.getString("chime_uri", null)
        tvChime.text = if (chimeUri != null) "Custom chime selected" else "Using TTS"

        tts = TextToSpeech(this, this)

        btnToggle.setOnClickListener { toggleMonitoring() }
        btnTest.setOnClickListener { testPlay() }
        btnPickChime.setOnClickListener { pickAudio.launch("audio/*") }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            registerTransitions()
        }
    }

    private fun getAnnouncementLines(): List<String> {
        return etAnnouncements.text.toString()
            .split("\n", "\r\n", "\r")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    private fun testPlay() {
        val lines = getAnnouncementLines()
        if (lines.isEmpty()) return

        val text = lines[testIndex % lines.size]
        testIndex++

        if (chimeUri != null) {
            try {
                MediaPlayer.create(this, Uri.parse(chimeUri)).apply {
                    setOnCompletionListener { release() }
                    start()
                }
            } catch (e: Exception) {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
            }
        } else {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    private fun toggleMonitoring() {
        monitoring = !monitoring
        saveSettings()
        if (monitoring) {
            btnToggle.text = "Stop Monitoring"
            tvStatus.text = "Status: Monitoring (starts on walk/run)"
            startService(Intent(this, ReminderService::class.java).apply {
                putExtra("announcements", getAnnouncementLines().joinToString("\n"))
                putExtra("interval", etInterval.text.toString().toIntOrNull() ?: 45)
                putExtra("chime_uri", chimeUri)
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

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
