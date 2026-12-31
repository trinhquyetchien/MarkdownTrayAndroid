package com.trinhquyetchien.markdowntray.widget

import com.trinhquyetchien.markdowntray.data.CalendarEvent
import com.trinhquyetchien.markdowntray.data.CalendarOccurrence
import com.trinhquyetchien.markdowntray.data.DeadlineReminderConfig
import com.trinhquyetchien.markdowntray.data.MarkdownNode
import com.trinhquyetchien.markdowntray.data.StandaloneAlarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPresentationTest {
    private val strings = WidgetStrings(
        todayTitle = "Note hôm nay", todayDone = "Mọi việc hôm nay đã xong ✨",
        todayRemaining = "Còn %1\$d/%2\$d việc cần làm", unnamedTask = "Công việc không có tên",
        todayEmpty = "Chưa có công việc hôm nay", calendarTitle = "Lịch hôm nay",
        calendarCount = "%1\$d sự kiện trong ngày", unnamedEvent = "Sự kiện không có tên",
        calendarEmpty = "Hôm nay chưa có sự kiện", deadlineDone = "Mọi hạn chót đã hoàn tất ✨",
        deadlineRemaining = "Còn %1\$d/%2\$d hạn chót", unnamedDeadline = "Hạn chót không có tên",
        deadlineEmpty = "Chưa có hạn chót nào", alarmTitle = "Báo thức",
        alarmCount = "%1\$d/%2\$d báo thức đang bật", unnamedAlarm = "Báo thức",
        alarmEnabled = "Bật", alarmDisabled = "Tắt", alarmEmpty = "Chưa có báo thức nào",
        alarmRow = "%1\$s · %2\$s"
    )
    @Test
    fun todayNotesKeepAllTasksWithPendingFirstAndToggleAction() {
        val nodes = listOf(
            MarkdownNode.Task(0, "Đã xong", true, 0),
            MarkdownNode.Task(1, "Việc A", false, 0),
            MarkdownNode.Task(2, "Việc B", false, 0)
        )
        val content = WidgetPresentation.todayNotes(nodes, strings)
        assertEquals(2, content.count)
        assertEquals(listOf("Việc A", "Việc B", "Đã xong"), content.rows.map { it.title })
        assertTrue(content.rows.all { it.showCheckbox })
        assertEquals(WidgetRowAction.ToggleTask(1, true), content.rows[0].action)
        assertEquals(WidgetRowAction.ToggleTask(0, false), content.rows[2].action)
        assertEquals("Còn 2/3 việc cần làm", content.subtitle)
    }

    @Test
    fun calendarRowsShowOnlyTimeAndTitleWithoutCheckbox() {
        val event = CalendarEvent(
            id = "a", title = "Họp", start = "2026-12-08T09:05", end = "2026-12-08T10:00", color = "#00AAFF"
        )
        val occurrence = CalendarOccurrence(event, "2026-12-08", 9, 5, 10, 0, false)
        val content = WidgetPresentation.calendar(listOf(occurrence), strings)
        assertEquals(1, content.count)
        assertEquals("09:05 - 10:00", content.rows.single().detail)
        assertFalse(content.rows.single().showCheckbox)
        assertEquals(WidgetRowAction.OpenApp, content.rows.single().action)
    }

    @Test
    fun deadlineRowsIncludeDueDateTimeAndToggleAction() {
        val nodes = listOf(MarkdownNode.Task(3, "Nộp báo cáo", false, 0))
        val cfg = DeadlineReminderConfig(
            taskKey = "Nộp báo cáo",
            executionDate = "2026-12-09",
            executionHour = 18,
            executionMinute = 30
        )
        val content = WidgetPresentation.deadlines(nodes, mapOf(cfg.taskKey to cfg), strings)
        assertEquals(1, content.count)
        assertEquals("09/12 18:30", content.rows.single().detail)
        assertTrue(content.rows.single().showCheckbox)
        assertEquals(WidgetRowAction.ToggleTask(3, true), content.rows.single().action)
    }

    @Test
    fun alarmRowsShowTimeLabelAndToggleAction() {
        val alarms = listOf(
            StandaloneAlarm(id = "a1", title = "Thức dậy", hour = 6, minute = 30, isEnabled = true),
            StandaloneAlarm(id = "a2", title = "Nghỉ trưa", hour = 12, minute = 0, isEnabled = false)
        )
        val content = WidgetPresentation.alarms(alarms, strings)
        assertEquals(1, content.count)
        assertEquals("06:30 · Thức dậy", content.rows[0].title)
        assertEquals("Bật", content.rows[0].detail)
        assertEquals(WidgetRowAction.ToggleAlarm("a1"), content.rows[0].action)
        assertEquals("Tắt", content.rows[1].detail)
        assertEquals(WidgetRowAction.ToggleAlarm("a2"), content.rows[1].action)
    }

}
