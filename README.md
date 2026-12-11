# Gut Suck Reminders

Android app that detects walking/jogging via Activity Recognition Transition API and plays TTS audio reminders to suck your gut in.

## Why native (not PWA/TWA)
Activity Recognition, foreground services, and reliable background audio require native Android APIs. PWAs/TWAs lack full access.

## Setup
1. Open in Android Studio
2. Sync Gradle
3. Grant ACTIVITY_RECOGNITION permission
4. Run on device (emulator support limited)

## Features
- Detects WALKING / RUNNING enter/exit
- Starts foreground service on activity
- Speaks "Suck it in" every 45 seconds via TTS
- Optional: log sessions to Health Connect (add later)

Google Fit APIs deprecate end of 2026. Prefer Health Connect for data.
