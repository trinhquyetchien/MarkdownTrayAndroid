# Changelog

## [1.1.0] - 2026-12-08

- Added Productivity Streak screen (`StreakScreen`) with flame visualization, current/longest/completed day counters, monthly completion calendar (`completed/total` ratios and flame icons for 100% days), and immutable historical snapshots (`filesDir/streak/history.json`), accessible from the Today top bar.
- Redesigned home screen widgets (`Today`, `Deadline`, `Calendar`) with compact/expanded layouts, light/dark surface support, and live `FileObserver` / preference sync.
- Refined navigation with `NavigationBar` / `NavigationRail` and preserved per-tab state via `rememberSaveableStateHolder`.
- Calendar JSON saves use atomic temp-file replacement; incomplete reads no longer wipe visible events.
- One-day and three-day timelines share time scale and scroll position when switching views.
- Added long-press drag selection with a dashed blue preview, 15-minute snapping, haptic feedback, and edge scrolling in one-day and three-day timelines; horizontal swipes navigate one or three days.
- Added persistent System, Light, and Dark theme choices with immediate switching across app and widgets.
- Moved advanced storage path controls into a collapsible Settings section.
- Added recurrence start/end date controls (inclusive UI end date, backward-compatible exclusive `untilDate`) and shared recurrence eligibility across calendar and alarms.
- Expanded the event color picker to 24 choices with a visible selected-color checkmark while preserving legacy custom colors.
- Separated alarm management into fixed alarms, calendar alarms, and deadline reminders; replaced reminder-count configuration with minute-based intervals (`5/10/15/30/60` min presets + custom).
- Reminders carry source identity and recheck eligibility before delivery; snooze survives reconciliation, dismissing repeating alarms preserves next occurrence, and schedules recalculate on boot/clock/time-zone/permission changes.
- Bumped version to `1.1.0` (`versionCode = 6`) with environment-configured release signing and removed `Locale` deprecation warnings.
