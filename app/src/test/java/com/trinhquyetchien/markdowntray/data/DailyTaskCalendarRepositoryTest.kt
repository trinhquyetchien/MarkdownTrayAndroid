package com.trinhquyetchien.markdowntray.data

import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyTaskCalendarRepositoryTest {
    @Test
    fun recurringTaskIsWrittenOnlyOnMatchingDayAndCanBeEdited() {
        val dir = Files.createTempDirectory("daily-repeat").toFile()
        try {
            val template = CalendarEvent(
                id = "repeat-1", title = "Weekly review",
                start = "2026-12-16T10:00:00", end = "2026-12-16T11:00:00",
                repeatDays = listOf(3)
            )
            assertTrue(DailyTaskCalendarRepository.materialize(dir, "2026-12-16", listOf(template)))
            assertTrue(DailyTaskCalendarRepository.materialize(dir, "2026-12-17", listOf(template)))
            assertFalse(dir.resolve("2026-12-17.md").exists())
            assertFalse(dir.resolve("2026-12-23.md").exists())
            // Only populate when the user explicitly creates the date-based Markdown file
            val file = dir.resolve("2026-12-23.md")
            file.writeText("# 2026-12-23\n")
            assertTrue(DailyTaskCalendarRepository.materialize(dir, "2026-12-23", listOf(template)))
            assertTrue(DailyTaskCalendarRepository.materialize(dir, "2026-12-23", listOf(template)))
            assertEquals(1, file.readLines().count { it.contains("Weekly review") })
            val occurrence = DailyTaskCalendarRepository.load(dir, "2026-12-23").first { it.start.startsWith("2026-12-23") }
            assertEquals("repeat-1", occurrence.note)
            assertTrue(DailyTaskCalendarRepository.update(dir, occurrence, occurrence.copy(title = "Updated review")))
            assertTrue(file.readText().contains("Updated review ⏰ 10:00-11:00 <!-- calendar:repeat-1 -->"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun tasksAppearOnTheirDateAndEditingTimeUpdatesMarkdown() {
        val dir = Files.createTempDirectory("daily-calendar").toFile()
        try {
            val file = dir.resolve("2026-12-16.md")
            file.writeText("# Today\n\n- [ ] Plan release\n- [x] Review ⏰ 14:30-15:15\n")
            val events = DailyTaskCalendarRepository.load(dir, "2026-12-16")
            assertEquals(2, events.size)
            assertEquals("2026-12-16T00:00:00", events[0].start)
            assertEquals("2026-12-16T01:00:00", events[0].end)
            assertEquals("2026-12-16T14:30:00", events[1].start)
            assertEquals("#64748b", events[1].color)

            assertTrue(DailyTaskCalendarRepository.update(
                dir, events[0], events[0].copy(start = "2026-12-16T11:00:00", end = "2026-12-16T12:00:00")
            ))
            assertTrue(file.readText().contains("- [ ] Plan release ⏰ 11:00-12:00"))
            assertEquals("2026-12-16T11:00:00", DailyTaskCalendarRepository.load(dir, "2026-12-16")[0].start)
            assertFalse(DailyTaskCalendarRepository.update(dir, events[0], events[0].copy(title = "Stale edit")))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun deletingTaskOnlyRemovesItsMarkdownLine() {
        val dir = Files.createTempDirectory("daily-calendar").toFile()
        try {
            val file = dir.resolve("2026-12-16.md")
            file.writeText("# Today\n- [ ] First\n- [ ] Second\n")
            val event = DailyTaskCalendarRepository.load(dir, "2026-12-16").first()
            assertTrue(DailyTaskCalendarRepository.delete(dir, event))
            assertEquals("# Today\n- [ ] Second\n", file.readText())
        } finally {
            dir.deleteRecursively()
        }
    }
}
