# Gut Suck Reminders

Android app that detects walking/jogging via Activity Recognition Transition API and plays TTS audio reminders to suck your gut in.

## Download APK

**[Download latest app-debug.apk](https://github.com/sergioSHKLR/gut-suck-reminders/releases/download/latest/app-debug.apk)**

(Direct APK from the latest GitHub Release. Rebuilt automatically on every push to main.)

## Screenshots

![Idle](screenshots/idle.png)
![Monitoring](screenshots/monitoring.png)

## Features
- Detects WALKING / RUNNING enter/exit
- Custom announcements (one per line, cycles staggered)
- Adjustable interval (seconds)
- English TTS
- Foreground service while active
- Settings saved

## Why native (not PWA/TWA)
Activity Recognition, foreground services, and reliable background audio require native Android APIs.

## Build yourself
GitHub Actions builds the APK on every push. See Actions tab.

Google Fit APIs deprecate end of 2026. Prefer Health Connect for data.
