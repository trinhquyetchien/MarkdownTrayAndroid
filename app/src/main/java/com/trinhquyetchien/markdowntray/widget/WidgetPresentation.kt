package com.trinhquyetchien.markdowntray.widget

import com.trinhquyetchien.markdowntray.data.CalendarOccurrence
import com.trinhquyetchien.markdowntray.data.MarkdownNode
import java.util.Locale

internal data class WidgetRow(val title: String, val detail: String = "", val color: String? = null)

internal data class WidgetContent(
    val title: String,
    val count: Int,
    val subtitle: String,
    val rows: List<WidgetRow>,
    val emptyMessage: String
)

internal object WidgetPresentation {
    fun rowLimit(heightDp: Int): Int = ((heightDp - 82) / 34).coerceIn(1, 8)

    fun tasks(title: String, nodes: List<MarkdownNode>, empty: String, done: String): WidgetContent {
        val all = nodes.filterIsInstance<MarkdownNode.Task>()
        val pending = all.filterNot { it.isChecked }
        val message = if (all.isNotEmpty()) done else empty
        return WidgetContent(
            title = title,
            count = pending.size,
            subtitle = if (pending.isEmpty()) "" else "Còn ${pending.size} việc cần làm",
            rows = pending.map { WidgetRow(it.text.ifBlank { "Công việc không có tên" }) },
            emptyMessage = message
        )
    }

    fun calendar(occurrences: List<CalendarOccurrence>): WidgetContent = WidgetContent(
        title = "Lịch hôm nay",
        count = occurrences.size,
        subtitle = if (occurrences.isEmpty()) "" else "${occurrences.size} sự kiện trong ngày",
        rows = occurrences.map { occurrence ->
            WidgetRow(
                title = occurrence.event.title.ifBlank { "Sự kiện không có tên" },
                detail = String.format(Locale.US, "%02d:%02d", occurrence.startHour, occurrence.startMinute),
                color = occurrence.event.color
            )
        },
        emptyMessage = "Hôm nay chưa có sự kiện"
    )
}
