# Test Report — 2026-12-08 (v1.1.1)

## Executed

- **Unit Tests** (`./gradlew testDebugUnitTest`): **30 tests, 0 failed, 0 skipped**
  - `CalendarTest`: 5 passed
  - `MarkdownParserTest`: 3 passed
  - `ReminderModelTest`: 6 passed
  - `StreakTest`: 8 passed (Markdown-only streak rules, neutral days, gaps, immutable snapshots, schema v1->v2 migration, corrupt store guard)
  - `ColorContrastTest`: 3 passed
  - `WidgetPresentationTest`: 5 passed (Today Notes toggle, Calendar time-only, Deadline date/time + toggle, Alarms ON/OFF toggle, responsive row limits)
- **Lint** (`./gradlew lintDebug`): **BUILD SUCCESSFUL — 0 errors**.
- **Release Build & Signature Verification** (`./gradlew assembleRelease` + `apksigner verify --verbose`):
  - Built `app/build/outputs/apk/release/app-release.apk` (`versionCode = 7`, `versionName = "1.1.1"`).
  - Verified with `apksigner verify --verbose`: `Verifies`, APK Signature Scheme v2 = `true`, 1 signer.

## Environmental Limitations

- Emulator `adb devices` discovery is unavailable inside the sandbox; on-device interactive widget click and touch verification remains to be checked on physical hardware.
