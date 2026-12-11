package com.sergioshklr.gutsuck

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity

class ActivityTransitionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (ActivityTransitionResult.hasResult(intent)) {
            val result = ActivityTransitionResult.extractResult(intent) ?: return
            val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            val announcements = prefs.getString("announcements", "Gut in\nBack straight\nHead back") ?: "Gut in"
            val interval = prefs.getInt("interval", 45)
            val chimeUri = prefs.getString("chime_uri", null)

            for (event in result.transitionEvents) {
                val type = event.activityType
                val transition = event.transitionType
                if (type == DetectedActivity.WALKING || type == DetectedActivity.RUNNING) {
                    val serviceIntent = Intent(context, ReminderService::class.java).apply {
                        putExtra("announcements", announcements)
                        putExtra("interval", interval)
                        putExtra("chime_uri", chimeUri)
                    }
                    if (transition == com.google.android.gms.location.ActivityTransition.ACTIVITY_TRANSITION_ENTER) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.stopService(serviceIntent)
                    }
                }
            }
        }
    }
}
