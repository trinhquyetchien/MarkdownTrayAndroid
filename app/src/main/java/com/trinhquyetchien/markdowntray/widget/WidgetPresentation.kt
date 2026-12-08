package com.trinhquyetchien.markdowntray.widget

import com.trinhquyetchien.markdowntray.data.CalendarOccurrence
import com.trinhquyetchien.markdowntray.data.DeadlineReminderConfig
import com.trinhquyetchien.markdowntray.data.MarkdownNode
import com.trinhquyetchien.markdowntray.data.StandaloneAlarm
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

internal object WidgetPresentation {
    fun rowLimit(heightDp: Int): Int = ((heightDp - 82) / 34).coerceIn(1, 8)

    fun todayNotes(nodes: List<MarkdownNode>): WidgetContent {
        val all = nodes.filterIsInstance<MarkdownNode.Task>()
        val pending = all.count { !it.isChecked }
        val ordered = all.sortedBy { it.isChecked }
        return WidgetContent(
            title = "Note hôm nay",
            count = pending,
            subtitle = when {
                all.isEmpty() -> ""
                pending == 0 -> "Mọi việc hôm nay đã xong ✨"
                else -> "Còn $pending/${all.size} việc cần làm"
            },
            rows = ordered.map { task ->
                WidgetRow(
                    title = task.text.ifBlank { "Công việc không có tên" },
                    checked = task.isChecked,
                    showCheckbox = true,
                    action = WidgetRowAction.ToggleTask(task.lineIndex, !task.isChecked)
                )
            },
            emptyMessage = "Chưa có công việc hôm nay"
        )
    }

    fun calendar(occurrences: List<CalendarOccurrence>): WidgetContent = WidgetContent(
        title = "Lịch hôm nay",
        count = occurrences.size,
        subtitle = if (occurrences.isEmpty()) "" else "${occurrences.size} sự kiện trong ngày",
        rows = occurrences.map { occurrence ->
            WidgetRow(
                title = occurrence.event.title.ifBlank { "Sự kiện không có tên" },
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
        emptyMessage = "Hôm nay chưa có sự kiện"
    )

    fun deadlines(
        nodes: List<MarkdownNode>,
        configs: Map<String, DeadlineReminderConfig>
    ): WidgetContent {
        val all = nodes.filterIsInstance<MarkdownNode.Task>()
        val pending = all.count { !it.isChecked }
        val ordered = all.sortedBy { it.isChecked }
        return WidgetContent(
            title = "Deadline",
            count = pending,
            subtitle = when {
                all.isEmpty() -> ""
                pending == 0 -> "Mọi hạn chót đã hoàn tất ✨"
                else -> "Còn $pending/${all.size} hạn chót"
            },
            rows = ordered.map { task ->
                val cfg = configs[DeadlineReminderConfig.normalizeKey(task.text)]
                val dueLabel = if (cfg != null && cfg.executionDate.length == 10) {
                    val ddMm = "${cfg.executionDate.substring(8, 10)}/${cfg.executionDate.substring(5, 7)}"
                    String.format(Locale.US, "%s %02d:%02d", ddMm, cfg.executionHour, cfg.executionMinute)
                } else ""
                WidgetRow(
                    title = task.text.ifBlank { "Hạn chót không có tên" },
                    detail = dueLabel,
                    checked = task.isChecked,
                    showCheckbox = true,
                    action = WidgetRowAction.ToggleTask(task.lineIndex, !task.isChecked)
                )
            },
            emptyMessage = "Chưa có hạn chót nào"
        )
    }

    fun alarms(alarms: List<StandaloneAlarm>): WidgetContent {
        val enabledCount = alarms.count { it.isEnabled }
        val ordered = alarms.sortedWith(compareBy({ it.hour }, { it.minute }))
        return WidgetContent(
            title = "Báo thức",
            count = enabledCount,
            subtitle = if (alarms.isEmpty()) "" else "$enabledCount/${alarms.size} báo thức đang bật",
            rows = ordered.map { alarm ->
                val timeStr = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute)
                val label = alarm.title.ifBlank { "Báo thức" }
                WidgetRow(
                    title = "$timeStr · $label",
                    detail = if (alarm.isEnabled) "Bật" else "Tắt",
                    checked = alarm.isEnabled,
                    showCheckbox = true,
                    action = WidgetRowAction.ToggleAlarm(alarm.id)
                )
            },
            emptyMessage = "Chưa có báo thức nào"
        )
    }
}
