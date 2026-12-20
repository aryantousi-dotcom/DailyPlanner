# DailyPlanner

A Persian, right-to-left Android application for managing daily tasks, habits, and time. The Android application source is written in **Java**, and its user interface is built with **XML layouts**.

## Main features

- Create and manage daily tasks and activities
- Task dates, times, reminders, priorities, and categories
- Jalali (Persian) calendar
- Habit tracking
- Focus timer
- Music playback and application settings
- SQLite local data storage
- Persian RTL interface and theme support

## Technology

- Java (Android application source)
- Android SDK
- Android Views and XML
- SQLite
- Gradle

Note: files ending in .gradle.kts are Gradle build configuration scripts. The Android application source contains no Kotlin files.

## Open and build

1. Open the project root in Android Studio.
2. Allow Gradle Sync to finish.
3. Select an Android device or emulator.
4. Build a debug APK using Build > Build Bundle(s) / APK(s) > Build APK(s).

On Windows, run this command from the project root:

    .\gradlew.bat :app:assembleDebug

## Technical details

- Application ID: ir.dailyplanner.app
- Minimum SDK: API 23
- Compile SDK: 37
- Target SDK: 36

## Project structure

- app/src/main/java/ - Java application classes
- app/src/main/res/ - XML layouts, resources, and launcher assets
- app/src/main/assets/ - application assets
- docs/ - quality, release, and project history documentation

## Delivery files and signing security

The APK and demo video are kept in the local deliverables folder and are intentionally not part of the source Git repository. Never upload the release signing key (.jks) or signing credentials to GitHub.

## Git history

This repository preserves the actual commits available from development. See docs/PROJECT_HISTORY.md for the preserved commit record and its limitations.