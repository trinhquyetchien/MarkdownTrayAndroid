package com.trinhquyetchien.markdowntray.widget

import com.trinhquyetchien.markdowntray.data.CalendarOccurrence
import com.trinhquyetchien.markdowntray.data.DeadlineReminderConfig
import com.trinhquyetchien.markdowntray.data.MarkdownNode
import com.trinhquyetchien.markdowntray.data.StandaloneAlarm
import com.trinhquyetchien.markdowntray.R
import android.content.Context
import java.util.Locale

internal sealed interface WidgetRowAction {
    data class ToggleTask(val lineIndex: Int, val newChecked: Boolean) : WidgetRowAction
    data class ToggleAlarm(val alarmId: String) : WidgetRowAction
    data object OpenApp : WidgetRowAction
}

internal data class WidgetRow(
    val title: String,
    val detail: String = "",
    val color: String? = null,
    val checked: Boolean = false,
    val showCheckbox: Boolean = false,
    val action: WidgetRowAction = WidgetRowAction.OpenApp
)

internal data class WidgetContent(
    val title: String,
    val count: Int,
    val subtitle: String,
    val rows: List<WidgetRow>,
    val emptyMessage: String
)

internal data class WidgetStrings(
    val todayTitle: String,
    val todayDone: String,
    val todayRemaining: String,
    val unnamedTask: String,
    val todayEmpty: String,
    val calendarTitle: String,
    val calendarCount: String,
    val unnamedEvent: String,
    val calendarEmpty: String,
    val deadlineDone: String,
    val deadlineRemaining: String,
    val unnamedDeadline: String,
    val deadlineEmpty: String,
    val alarmTitle: String,
    val alarmCount: String,
    val unnamedAlarm: String,
    val alarmEnabled: String,
    val alarmDisabled: String,
    val alarmEmpty: String,
    val alarmRow: String
) {
    companion object {
        fun from(context: Context) = WidgetStrings(
            todayTitle = context.getString(R.string.widget_today_title),
            todayDone = context.getString(R.string.widget_today_done),
            todayRemaining = context.getString(R.string.widget_today_remaining),
            unnamedTask = context.getString(R.string.widget_unnamed_task),
            todayEmpty = context.getString(R.string.widget_today_empty),
            calendarTitle = context.getString(R.string.widget_calendar_title),
            calendarCount = context.getString(R.string.widget_calendar_count),
            unnamedEvent = context.getString(R.string.widget_unnamed_event),
            calendarEmpty = context.getString(R.string.widget_calendar_empty),
            deadlineDone = context.getString(R.string.widget_deadline_done),
            deadlineRemaining = context.getString(R.string.widget_deadline_remaining),
            unnamedDeadline = context.getString(R.string.widget_unnamed_deadline),
            deadlineEmpty = context.getString(R.string.widget_deadline_empty),
            alarmTitle = context.getString(R.string.widget_alarm_title),
            alarmCount = context.getString(R.string.widget_alarm_count),
            unnamedAlarm = context.getString(R.string.widget_unnamed_alarm),
            alarmEnabled = context.getString(R.string.widget_alarm_enabled),
            alarmDisabled = context.getString(R.string.widget_alarm_disabled),
            alarmEmpty = context.getString(R.string.widget_alarm_empty),
            alarmRow = context.getString(R.string.widget_alarm_row)
        )
    }
}

internal object WidgetPresentation {
    fun todayNotes(nodes: List<MarkdownNode>, strings: WidgetStrings): WidgetContent {
        val all = nodes.filterIsInstance<MarkdownNode.Task>()
        val pending = all.count { !it.isChecked }
        val ordered = all.sortedBy { it.isChecked }
        return WidgetContent(
            title = strings.todayTitle,
            count = pending,
            subtitle = when {
                all.isEmpty() -> ""
                pending == 0 -> strings.todayDone
                else -> String.format(Locale.getDefault(), strings.todayRemaining, pending, all.size)
            },
            rows = ordered.map { task ->
                WidgetRow(
                    title = task.text.ifBlank { strings.unnamedTask },
                    checked = task.isChecked,
                    showCheckbox = true,
                    action = WidgetRowAction.ToggleTask(task.lineIndex, !task.isChecked)
                )
            },
            emptyMessage = strings.todayEmpty
        )
    }

    fun calendar(occurrences: List<CalendarOccurrence>, strings: WidgetStrings): WidgetContent = WidgetContent(
        title = strings.calendarTitle,
        count = occurrences.size,
        subtitle = if (occurrences.isEmpty()) "" else String.format(Locale.getDefault(), strings.calendarCount, occurrences.size),
        rows = occurrences.map { occurrence ->
            WidgetRow(
                title = occurrence.event.title.ifBlank { strings.unnamedEvent },
                detail = String.format(
                    Locale.US,
                    "%02d:%02d - %02d:%02d",
                    occurrence.startHour,
                    occurrence.startMinute,
                    occurrence.endHour,
                    occurrence.endMinute
                ),
                color = occurrence.event.color,
                showCheckbox = false,
                action = WidgetRowAction.OpenApp
            )
        },
        emptyMessage = strings.calendarEmpty
    )

    fun deadlines(
        nodes: List<MarkdownNode>,
        configs: Map<String, DeadlineReminderConfig>,
        strings: WidgetStrings
    ): WidgetContent {
        val all = nodes.filterIsInstance<MarkdownNode.Task>()
        val pending = all.count { !it.isChecked }
        val ordered = all.sortedBy { it.isChecked }
        return WidgetContent(
            title = "Deadline",
            count = pending,
            subtitle = when {
                all.isEmpty() -> ""
                pending == 0 -> strings.deadlineDone
                else -> String.format(Locale.getDefault(), strings.deadlineRemaining, pending, all.size)
            },
            rows = ordered.map { task ->
                val cfg = configs[DeadlineReminderConfig.normalizeKey(task.text)]
                val dueLabel = if (cfg != null && cfg.executionDate.length == 10) {
                    val ddMm = "${cfg.executionDate.substring(8, 10)}/${cfg.executionDate.substring(5, 7)}"
                    String.format(Locale.US, "%s %02d:%02d", ddMm, cfg.executionHour, cfg.executionMinute)
                } else ""
                WidgetRow(
                    title = task.text.ifBlank { strings.unnamedDeadline },
                    detail = dueLabel,
                    checked = task.isChecked,
                    showCheckbox = true,
                    action = WidgetRowAction.ToggleTask(task.lineIndex, !task.isChecked)
                )
            },
            emptyMessage = strings.deadlineEmpty
        )
    }

    fun alarms(alarms: List<StandaloneAlarm>, strings: WidgetStrings): WidgetContent {
        val enabledCount = alarms.count { it.isEnabled }
        val ordered = alarms.sortedWith(compareBy({ it.hour }, { it.minute }))
        return WidgetContent(
            title = strings.alarmTitle,
            count = enabledCount,
            subtitle = if (alarms.isEmpty()) "" else String.format(Locale.getDefault(), strings.alarmCount, enabledCount, alarms.size),
            rows = ordered.map { alarm ->
                val timeStr = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute)
                val label = alarm.title.ifBlank { strings.unnamedAlarm }
                WidgetRow(
                    title = String.format(Locale.getDefault(), strings.alarmRow, timeStr, label),
                    detail = if (alarm.isEnabled) strings.alarmEnabled else strings.alarmDisabled,
                    checked = alarm.isEnabled,
                    showCheckbox = true,
                    action = WidgetRowAction.ToggleAlarm(alarm.id)
                )
            },
            emptyMessage = strings.alarmEmpty
        )
    }
}
