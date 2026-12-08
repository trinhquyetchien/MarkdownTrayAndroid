# Test Report — 2026-12-08

## Executed

- **Unit Tests** (`./gradlew testDebugUnitTest`): **31 tests, 0 failed, 0 skipped**
  - `CalendarTest`: 5 passed (absent/empty/truncated JSON, round-trip, year-boundary inclusive recurrence)
  - `MarkdownParserTest`: 3 passed
  - `ReminderModelTest`: 6 passed (interval presets, custom minutes, source eligibility, snooze/dismissal)
  - `StreakTest`: 10 passed (neutral days, gaps, immutable snapshots, recurrence exceptions, completion)
  - `ColorContrastTest`: 3 passed (Light & Dark semantic palette contrast)
  - `WidgetPresentationTest`: 4 passed (compact/expanded row limits, empty/done states)
- **Lint** (`./gradlew lintDebug`): **BUILD SUCCESSFUL — 0 errors** (88 informational/warning items: `UseKtx`, `UnusedResources`, `GradleDependency`, etc.; `abortOnError = false`).
- **Release Build & Signature Verification** (`./gradlew assembleRelease` + `apksigner verify --verbose`):
  - Built `app/build/outputs/apk/release/app-release.apk` (13 MB, `versionCode = 6`, `versionName = "1.1.0"`).
  - Verified with `apksigner verify --verbose`: `Verifies`, APK Signature Scheme v2 = `true`, 1 signer.

## Environmental Limitations / Pending on Physical Device

- **Emulator / ADB smoke test**: `Pixel_8_Pro` emulator started in headless mode (`/dev/kvm` available), but `adb devices` reported an empty list inside the sandbox, preventing automated `adb install` and `screencap` verification.
- On-device verification of touch gestures, home screen widget placement, and background alarm firing across Doze/reboot remains to be performed on physical hardware.
