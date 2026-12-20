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
- The local AAPT2 override is kept only in the developer's user-level Gradle properties and is not committed to the project. This keeps the repository portable; the override can be removed on machines where the standard Android Gradle Plugin AAPT2 artifact is available.
- The edge-to-edge layouts and predictive-back behavior should be visually exercised on multiple Android versions and screen sizes.

## Final cleanup — 2026-12-20

- Removed the unused duplicate APK copy from `deliverables` after verifying it was byte-for-byte identical to the retained APK.
- Removed the restricted full-screen-intent permission and its code path. Reminders remain high-priority notifications with tap-to-open and action buttons; exact-alarm scheduling remains separately supported.
- Restored access to the existing statistics screen through Settings; `StatsActivity` remains registered and its implementation is retained.
- Confirmed the app source set contains Java files only; Gradle Kotlin DSL files are build configuration, not app source.
- Built and installed the signed Release APK on the API 36 emulator. Its signing certificate matches the previously submitted APK; final APK SHA-256: `a09e27a8476600b39a52ac77e5c3c575ea3e8dd5697a2e21903f2bac1a8d5b2f`.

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


## Refactoring pass — 2026-12-19 (DailyPlanner 1.6)

- Created a point-in-time source backup before editing: `deliverables/refactor-backup-20261219-213008/`.
- Tightened exception handling in audio URI permission handling, receiver lifecycle cleanup, MediaPlayer state cleanup, and external-activity launch fallbacks. Expected platform failures are now caught with narrower exception types rather than silently swallowing arbitrary exceptions.
- Added an explicit notification-service availability guard in `FocusTimerReceiver` and documented why notification permission failures are non-fatal after timer state is persisted.
- Confirmed the source set contains Java application classes only; Gradle Kotlin DSL files (`*.gradle.kts`) are build scripts, not Kotlin application source.
- Debug compilation succeeded after the changes.
- Release compilation and packaging succeeded with `:app:assembleRelease -x lintVitalRelease`.
- Installed the refactor APK on the API 36 emulator successfully and launched the app with `monkey`; the inspected logcat window showed no `FATAL EXCEPTION`.
- Release APK signature SHA-256: `22f36307622fb1280153a56ebb95bd05a86c77935c71530a2a32a1dfcbbbc66c`.

### Verification limitations for this pass

- Android Lint could not execute because `com.android.tools.lint:lint-gradle:32.5.3` is not available from the configured repositories/cache. This is not a clean Lint result; `lintDebug` and the release lint-vital task remain unverified.
- Emulator installation and launch are smoke tests only. Reminder delivery, reboot restoration, audio playback/volume, database backup/restore, and all navigation flows still require a dedicated regression pass; physical-device behavior has not been verified in this pass.
- The current app still has several large Activity classes that mix view construction, persistence, and business rules. Splitting those into repositories/view helpers should be done incrementally with automated tests to avoid changing behavior. No broad class/API rename was applied because it would create unnecessary compatibility risk without a test suite.
