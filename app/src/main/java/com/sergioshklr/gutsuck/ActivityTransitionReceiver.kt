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
            for (event in result.transitionEvents) {
                val type = event.activityType
                val transition = event.transitionType
                if (type == DetectedActivity.WALKING || type == DetectedActivity.RUNNING) {
                    val serviceIntent = Intent(context, ReminderService::class.java)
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
