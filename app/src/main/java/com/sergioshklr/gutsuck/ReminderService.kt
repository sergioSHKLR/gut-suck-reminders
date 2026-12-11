package com.sergioshklr.gutsuck

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import java.util.Locale

class ReminderService : Service(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private val handler = Handler(Looper.getMainLooper())
    private var intervalMs = 45_000L
    private var announcements = listOf("Gut in", "Back straight", "Head back")
    private var index = 0
    private var running = false
    private var chimeUri: String? = null

    private val reminderRunnable = object : Runnable {
        override fun run() {
            if (running && announcements.isNotEmpty()) {
                if (chimeUri != null) {
                    try {
                        MediaPlayer.create(this@ReminderService, Uri.parse(chimeUri)).apply {
                            setOnCompletionListener { release() }
                            start()
                        }
                    } catch (e: Exception) {
                        speakNext()
                    }
                } else {
                    speakNext()
                }
                handler.postDelayed(this, intervalMs)
            }
        }
    }

    private fun speakNext() {
        if (announcements.isEmpty()) return
        val msg = announcements[index % announcements.size]
        tts.speak(msg, TextToSpeech.QUEUE_FLUSH, null, null)
        index++
    }

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.getStringExtra("announcements")?.let { raw ->
            announcements = raw.split("\n", "\r\n", "\r")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (announcements.isEmpty()) announcements = listOf("Gut in", "Back straight", "Head back")
        }
        intent?.getIntExtra("interval", 45)?.let {
            intervalMs = (it * 1000L).coerceAtLeast(5_000L)
        }
        chimeUri = intent?.getStringExtra("chime_uri")

        startForeground(1, buildNotification())
        running = true
        index = 0
        handler.removeCallbacks(reminderRunnable)
        handler.post(reminderRunnable)
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(reminderRunnable)
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.US
        }
    }

    private fun buildNotification(): Notification {
        val mode = if (chimeUri != null) "Chime" else "TTS"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Gut reminders active")
            .setContentText("$mode every ${intervalMs / 1000}s (${announcements.size} lines)")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Reminders", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "gut_reminders"
    }
}
