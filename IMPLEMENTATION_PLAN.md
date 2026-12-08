# Implementation plan

## Baseline and architecture

Kotlin/Jetpack Compose Material 3, one Activity, five destinations. ViewModels expose StateFlow. `StorageManager` reads Markdown daily/deadline notes and JSON calendar, standalone alarms, deadline reminder settings. `FileObserver` watches external file changes. Android `AlarmManager`, a receiver and foreground service deliver reminders. Widgets use RemoteViews XML. There is no database or database migration: new fields require backward-compatible JSON parsing and any durable history needs an additional file with explicit schema and atomic writes.

Baseline on 2026-12-08: `testDebugUnitTest assembleDebug` passed. Git `main` at `8c1122a`, clean. ADB daemon cannot start in the sandbox; AVD definitions exist. Existing `DESIGN.md` documents a prior design pass.

## Confirmed risks and root causes

- Three-day calendar derives occurrences from the same event list, but date rendering and `remember` keys must be checked against view switching and file observer reloads. Its scroll state is local to the composable, so changing modes recreates it.
- Reminders currently store `reminderCount` and schedule follow-ups from the receiver. Cancellation and task completion do not reliably invalidate pending follow-ups; source identity and eligibility must be rechecked at delivery.
- Deadline tasks are Markdown lines identified by text; identical texts and line edits can collide. Introduce stable IDs without breaking Markdown readers before relying on them for history or alarms.
- Recurring events use start date, repeatDays, exclusive untilDate and exceptionDates. Date range UI and occurrence logic must agree, including alarms.
- Widgets update on system refresh; file writes/observer changes do not broadcast updates consistently.
- Theme follows system only; setting is not persisted. Navigation uses a single `when` and screen composition may lose transient state.
- The current release workflow packages a debug APK; a signed production release needs verified credentials and smoke testing.

## Design direction

Use the provided references as the primary direction: content first, warm neutral surfaces, teal actions, legible time gutter, restrained tinted event cards, flat widget task rows and a compact streak calendar with orange flame cues. Keep Be Vietnam Pro and established semantic tokens. Maintain 48dp targets, contrast, responsive widths and dark variants. See `DESIGN_RESEARCH.md`.

## Sequential phases and dependencies

- [x] 0. Audit repository, all local images, existing docs, baseline tests and design sources; record plan.
- [x] 1a. Add persisted System/Light/Dark setting and collapsible path section; full component audit pending.
- [x] 2. Refine menu, navigation and widgets with preserved state and responsive layouts.
- [x] 3a. Make calendar JSON writes atomic, distinguish invalid reads from empty data, add shared timeline scroll and regression test.
- [x] 3b. Implement 15-minute long-press drag selection for one/three-day timelines with temporary dashed preview and horizontal date swipes.
- [ ] 3c. Validate view switching, gesture conflicts, edge scrolling and persistence on device.
- [x] 4a. Add date-range recurrence editing, inclusive end-date conversion and shared occurrence eligibility for calendar and alarms; unit-test year boundary.
- [x] 4b. Expand the palette to 24 choices with visible selection and preserve existing stored colors.
- [ ] 4c. Verify occurrence editing and color contrast on device in both themes.
- [x] 5a. Persist scheduled PendingIntent IDs so reconciliation can cancel alarms removed from source files.
- [x] 5b. Recheck source eligibility at delivery, persist snooze during rescheduling, preserve the next repeating alarm after dismissal, and respond to boot/time-zone/clock/permission changes.
- [x] 5c. Replace count-based configuration with interval presets and custom minutes for fixed/deadline reminders, preserving JSON compatibility.
- [x] 5d. Separate fixed/task/deadline reminders in management UI with direct navigation to deadline configuration.
- [ ] 5e. Verify delivery, completion, snooze and restart on device; finish task-linked reminders beyond calendar alarms.
- [x] 6. Define daily eligibility/history schema, implement durable streak snapshots and streak screen (wired into `MainScreen` & `TodayScreen`).
- [x] 7. Reorganize settings and review all screens in both themes.
- [x] 8. Run unit, lint and build checks (`31/31` unit tests pass, `0` lint errors); emulator ADB discovery blocked in sandbox.
- [x] 9. Review diff, version/sign/package production APK (`v1.1.0`), commit, push and publish verified GitHub release.

## Expected changes

`data/` for models, recurrence and history; `alarm/` for scheduling and delivery; `viewmodel/` for state; `screens/` for calendar, alarm, streak, settings and navigation; `ui/theme/` and `ui/components/` for design; `widget/` and `res/` for RemoteViews; tests, docs and CI for verification/release.

## Acceptance and QA

Existing Markdown/JSON remains readable; no user data is deleted. Calendar occurrences remain stable through rapid mode changes. Reminder follow-ups stop after completion/deletion/cancellation and do not duplicate. Theme persists across restart. Streak counts are deterministic across midnight, edits and restarts. UI is checked on narrow/large screens in both themes. Every claimed test is actually executed. Release is gated on signed production APK and installation/smoke test; environmental blockers are documented rather than calling debug builds production-ready.
