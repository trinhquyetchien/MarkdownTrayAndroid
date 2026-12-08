# Changelog

## [1.1.3] - 2026-12-08

- Redesigned Calendar **Danh sách** (`CalendarViewMode.DAY`) into a multi-day agenda list matching `Pasted image (7).png`: left date column with highlighted Today badge, vertical timeline spine, and compact flat event rows (`HH:mm` + colored dot + title).

## [1.1.2] - 2026-12-08

- Added **Báo thức / Thông báo** (`ReminderType.ALARM` vs `ReminderType.NOTIFICATION`) selector for Calendar events in both `CalendarScreen` (create/edit dialog) and `AlarmScreen` (calendar reminder edit dialog and card badge), wired through `CalendarEvent` JSON serialization and `CalendarAlarmScheduler`.

## [1.1.1] - 2026-12-08

- **Interactive 4-Widget Suite**:
  - **Note hôm nay** (`TodayTasksWidget`): Displays daily note tasks with checkboxes (`☐` / `☑`); tapping any row toggles its completion directly from the home screen widget.
  - **Lịch hôm nay** (`CalendarEventsWidget`): Displays only event time ranges (`HH:mm - HH:mm`) and titles; tapping opens the Calendar tab directly.
  - **Deadline** (`DeadlineTasksWidget`): Displays deadline task names, due date/time (`dd/MM HH:mm`), and checkboxes; tapping a row toggles completion and reschedules deadline reminders.
  - **Báo thức** (`AlarmsWidget`): New widget showing standalone alarms (`HH:mm · label` and `Bật` / `Tắt` status); tapping any row toggles the alarm ON/OFF and reschedules alarms.
  - Added deep-link tab routing (`MainActivity.EXTRA_TAB_INDEX`) so widget headers/actions open the exact corresponding tab (`Today`, `Calendar`, `Alarm`, `Deadline`).
- **Streak (Flame) Separation**:
  - Separated note tasks from calendar events in `StreakRepository` / `StreakModels` / `StreakScreen` so streaks count **only** daily Markdown note tasks (with automatic migration from schema `v1` to `v2`).

## [1.1.0] - 2026-12-08

- Added Productivity Streak screen (`StreakScreen`), redesigned widgets, preserved navigation state, atomic calendar saves, 1/3-day shared timeline scroll & long-press drag selection, System/Light/Dark themes, collapsible Settings paths, 24-color palette, date-range recurrence, and minute-based alarm/deadline intervals.
