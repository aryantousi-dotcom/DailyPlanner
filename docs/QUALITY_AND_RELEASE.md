# DailyPlanner — Quality and Release Notes

## Current technical baseline

- Language: Java 11 source compatibility.
- UI: Android Views and XML layouts.
- Persistence: SQLite through `DatabaseHelper`.
- Minimum SDK: 23.
- Compile SDK: 37.
- Target SDK: 36 (Android 16 / Google Play current target requirement for new apps and updates from 31 August 2026).
- Application ID: `ir.dailyplanner.app`.

## Refactoring completed

- Centralized shared theme application and window-focus refresh in `BaseActivity`.
- Added an API-isolated Android 13+ back dispatcher bridge; the existing right-edge swipe remains available.
- Added a ViewHolder to `TaskAdapter`, stable item IDs, and safe checkbox listener rebinding for recycled rows.
- Made task-list refresh update the existing collection rather than replacing it.
- Added database close handling to activities that own a helper instance.
- Standardized names and added documentation to task/habit models, reminder scheduling, and boot restoration.
- Replaced the implicit deprecated Handler constructor with an explicit main-thread Looper.
- Replaced deprecated Locale constructors with BCP-47 language tags for Persian formatting and search.
- Updated notification actions to use typed Notification.Action objects and Icon resources.
- Routed foreground-service removal through the modern API on Android 7.0+ while retaining the Android 6 compatibility path.
- Preserved the existing SQLite schema version and incremental migrations; no destructive migration was introduced.
- Removed the restricted full-screen-intent permission and full-screen notification launch. Task reminders continue to use a high-priority notification, notification actions, and alarm audio; tapping the notification opens the reminder screen.

## Build and verification

Run on Windows from the project root:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:assembleDebug --offline
```

The Debug APK was built and installed on an Android 16 (API 36) emulator. The app launched and the checked logcat window contained no fatal AndroidRuntime exception. Java compilation was repeated with `-Xlint:deprecation` and completed without Java deprecation warnings.

## Known technical debt

- Android Lint could not run because Gradle could not resolve `com.android.tools.lint:lint-gradle:32.5.3` from the configured Google Maven and Maven Central repositories. This is a tooling/dependency issue, not a clean Lint result.
- A detailed Java compilation pass with `-Xlint:deprecation` now completes with zero deprecation warnings. Deprecated APIs that must remain for the minimum SDK 23 compatibility paths are narrowly isolated in documented methods (pre-Android 8 notifications/audio focus, Android 6 foreground-service removal, and legacy system-bar/Drawable contracts); modern API paths remain preferred. This is not a blanket project-wide warning suppression.
- File picking and backup/restore flows in `MusicActivity`, `TaskFormActivity`, and `SettingsActivity` still use the legacy Activity result flow and should be migrated after an AndroidX Activity dependency is available and verified.
- The project currently has no automated unit or instrumentation test source sets.
- The project uses several large Activity classes with UI construction, persistence, and business logic mixed together. Further separation into repository/service/helper classes should be incremental and protected by tests.
- `android.aapt2FromMavenOverride` points to a local SDK tool and causes an experimental-option warning. It is currently retained because the local offline build depends on the configured AAPT2 executable; remove it only after verifying a portable build with the normal Android Gradle Plugin toolchain.
- The edge-to-edge layouts and predictive-back behavior should be visually exercised on multiple Android versions and screen sizes.

## Google Play release checklist

- [ ] Create a signed Android App Bundle (AAB) using a protected upload key.
- [ ] Set a new, unique versionCode for each submitted release.
- [ ] Complete a full test pass on physical devices and supported Android versions.
- [ ] Verify notification permission denial, reminder delivery, reboot restoration, audio focus, and background playback.
- [ ] Verify backup/restore with real files and confirm user data is preserved.
- [ ] Publish a public privacy policy and complete the Play Console Data safety and App content declarations accurately.
- [ ] Provide store listing assets, app description, contact details, and content rating.
- [ ] Review all permissions and SDK behavior against current Play policies.
- [ ] Run Android Lint and resolve or document all remaining findings before release.

## Important release note

A successful Debug build and emulator launch do not guarantee Google Play approval. Store acceptance depends on the final signed bundle, policy declarations, permission eligibility, privacy disclosures, app behavior, and review outcome.
