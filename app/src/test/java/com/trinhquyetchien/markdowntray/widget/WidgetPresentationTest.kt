package com.trinhquyetchien.markdowntray.widget

import com.trinhquyetchien.markdowntray.data.CalendarEvent
import com.trinhquyetchien.markdowntray.data.CalendarOccurrence
import com.trinhquyetchien.markdowntray.data.MarkdownNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPresentationTest {
    @Test
    fun taskRowsExcludeCompletedItemsAndKeepPendingOrder() {
        val nodes = listOf(
            MarkdownNode.Task(0, "Đã xong", true, 0),
            MarkdownNode.Task(1, "Việc A", false, 0),
            MarkdownNode.Task(2, "Việc B", false, 0)
        )
        val content = WidgetPresentation.tasks("Hôm nay", nodes, "Trống", "Hoàn tất")
        assertEquals(2, content.count)
        assertEquals(listOf("Việc A", "Việc B"), content.rows.map { it.title })
        assertEquals("Còn 2 việc cần làm", content.subtitle)
    }

    @Test
    fun completedAndEmptyStatesAreDistinct() {
        val completed = WidgetPresentation.tasks(
            "Hôm nay", listOf(MarkdownNode.Task(0, "Việc A", true, 0)), "Trống", "Hoàn tất"
        )
        val empty = WidgetPresentation.tasks("Hôm nay", emptyList(), "Trống", "Hoàn tất")
        assertEquals("Hoàn tất", completed.emptyMessage)
        assertEquals("Trống", empty.emptyMessage)
        assertTrue(completed.rows.isEmpty())
    }

    @Test
    fun rowCapacityGrowsWithHeightAndNeverDropsBelowOne() {
        assertEquals(1, WidgetPresentation.rowLimit(110))
        assertEquals(4, WidgetPresentation.rowLimit(220))
        assertEquals(7, WidgetPresentation.rowLimit(330))
        assertEquals(1, WidgetPresentation.rowLimit(0))
    }

    @Test
    fun calendarRowsKeepTimeAndEventColor() {
        val event = CalendarEvent(
            id = "a", title = "Họp", start = "2026-12-08T09:05", end = "2026-12-08T10:00", color = "#00AAFF"
        )
        val occurrence = CalendarOccurrence(event, "2026-12-08", 9, 5, 10, 0, false)
        val content = WidgetPresentation.calendar(listOf(occurrence))
        assertEquals(1, content.count)
        assertEquals("09:05", content.rows.single().detail)
        assertEquals("#00AAFF", content.rows.single().color)
    }
}
