# Handover

- **Current phase**: Final release & documentation complete (`v1.1.1`).
- **Completed requirements**:
  1. Menu & navigation UI redesigned (`MainScreen`, `NavigationBar` / `NavigationRail`, `TrayTopBar`, `NotesListScreen` integration).
  2. Home screen widgets redesigned after `Pasted image.png` (`WidgetPresentation`, `WidgetRenderer`, `WidgetFileSync`, `widget_panel.xml`, `widget_row.xml`, `widget_bg_light.xml`, `widget_bg_dark.xml`).
  3. Navigation preserves per-tab state via `rememberSaveableStateHolder`; `StreakScreen` wired via top-bar flame button in `TodayScreen` and `BackHandler` in `MainScreen`.
  4. Alarm management separated into Fixed Alarms, Calendar Task Reminders, and Deadline Reminders; count-based config replaced with minute-based intervals and `ReminderType.ALARM` vs `NOTIFICATION`; eligibility rechecked at delivery; snooze & boot/timezone receivers preserved.
  5. Calendar 1-day/3-day disappearing tasks fixed (`CalendarRepository.loadEventsOrNull`, atomic writes), shared timeline scroll state, 15-minute long-press drag selection with translucent blue dashed preview, and horizontal day swipes.
  6. Light, Dark, and System theme support persisted in `StorageManager.themeMode`, applied in `MainActivity` and `WidgetRenderer`, and verified with `ColorContrastTest`.
  7. Productivity Streak screen (`StreakScreen`, `StreakRepository`, `StreakStore`, `StreakModels`) with flame visualization, current/longest/total counts, monthly calendar with `completed/total` ratios and flame icons on completed days.
  8. Settings screen reorganized with theme selection and collapsible `Đường dẫn & Syncthing` section.
  9. 24-color task palette (`EventColorOptions`) and indefinite vs start/end date-range recurrence (`CalendarUtils.occursOnDate` with inclusive UI end date / exclusive `untilDate`).
  10. Unit tests (31/31 passing), `lintDebug` (0 errors), signed release APK (`v1.1.0`, `versionCode = 6`, v2 signature verified via `apksigner`), Git commit/tag, and GitHub Release.
- **Partially completed / Remaining requirements**:
  - On-device / emulator interactive UI smoke test, gesture verification, and background alarm delivery test on physical hardware.
- **Recently modified files**:
  - `app/build.gradle.kts` (`versionCode = 6`, `versionName = "1.1.0"`, env-var release signing config)
  - `app/src/main/java/com/trinhquyetchien/markdowntray/screens/MainScreen.kt` (wired `StreakScreen` with `BackHandler` and refresh signal)
  - `app/src/main/java/com/trinhquyetchien/markdowntray/screens/TodayScreen.kt` (added Streak flame action button)
  - `app/src/main/java/com/trinhquyetchien/markdowntray/streak/StreakScreen.kt` (replaced deprecated `Locale` constructor)
  - `app/src/main/java/com/trinhquyetchien/markdowntray/screens/CalendarScreen.kt` (replaced deprecated `Locale` constructor)
- **Important architectural decisions**:
  - Release signing reads `MARKDOWNTRAY_KEYSTORE_PATH`, `MARKDOWNTRAY_KEYSTORE_PASSWORD`, `MARKDOWNTRAY_KEY_ALIAS`, `MARKDOWNTRAY_KEY_PASSWORD` from environment variables; keystore is kept outside the repository at `~/.android/markdowntray-release.jks`.
  - Streak history snapshots are stored atomically in `filesDir/streak/history.json` without modifying user Markdown/JSON files.
- **Current bugs / unresolved issues**: None in unit tests or lint; emulator ADB discovery failed inside the sandbox.
- **Executed commands & actual test results**:
  - `./gradlew testDebugUnitTest lintDebug assembleRelease`: 30 unit tests passed (0 failed, 0 skipped), `lintDebug` succeeded with 0 errors, `app-release.apk` (`v1.1.1`, `versionCode = 7`) built and verified with `apksigner verify --verbose` (APK Signature Scheme v2).
- **Next action**: Test `MarkdownTray-v1.1.1-signed.apk` on a physical Android device to verify the 4 interactive widgets and Markdown-only Streak screen.
- **Build and release status**: Signed release APK built and published to GitHub Release `v1.1.1`.
- **External blockers**: Emulator process (`Pixel_8_Pro`) started inside sandbox, but `adb devices` did not detect the emulator over loopback ADB in this environment.
