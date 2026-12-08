package com.trinhquyetchien.markdowntray.streak

import com.trinhquyetchien.markdowntray.data.CalendarEvent
import com.trinhquyetchien.markdowntray.data.CalendarRepository
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StreakTest {
    @get:Rule val folder = TemporaryFolder()
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")

    private fun fixture(): Triple<StreakRepository, File, File> {
        val daily = folder.newFolder("daily")
        val calendar = File(folder.root, "calendar.json")
        val store = StreakStore(File(folder.root, "history.json"))
        return Triple(StreakRepository(daily, calendar, store), daily, calendar)
    }

    @Test fun neutralDaysDoNotIncreaseOrBreakStreak() {
        val today = LocalDate.parse("2026-12-08")
        val days = mapOf(
            today.minusDays(2) to StreakDay(today.minusDays(2), 1, 1, zone.id, true),
            today.minusDays(1) to StreakDay(today.minusDays(1), 0, 0, zone.id, true),
            today to StreakDay(today, 0, 1, zone.id, false)
        )
        val result = StreakCalculator.calculate(days, today, zone.id)
        assertEquals(1, result.current)
        assertEquals(1, result.longest)
        assertEquals(1, result.fullyCompletedDays)
    }

    @Test fun incompletePastDayAndUnknownGapBreakStreak() {
        val today = LocalDate.parse("2026-12-08")
        val completed = { date: LocalDate -> StreakDay(date, 1, 1, zone.id, true) }
        assertEquals(1, StreakCalculator.calculate(mapOf(
            today.minusDays(2) to completed(today.minusDays(2)),
            today.minusDays(1) to StreakDay(today.minusDays(1), 0, 1, zone.id, true),
            today to completed(today)
        ), today, zone.id).current)
        assertEquals(1, StreakCalculator.calculate(mapOf(
            today.minusDays(2) to completed(today.minusDays(2)),
            today to completed(today)
        ), today, zone.id).longest)
    }

    @Test fun markdownCompletionAndPastSnapshotRemainStableAfterEdits() {
        val (repository, daily, _) = fixture()
        val yesterday = LocalDate.parse("2026-12-07")
        val today = yesterday.plusDays(1)
        File(daily, "$yesterday.md").writeText("- [x] Finished\n- [x] Also finished\n")
        File(daily, "$today.md").writeText("- [ ] Today\n")
        val first = repository.refreshBlocking(today, zone)
        assertEquals(2, first.days.getValue(yesterday).completed)
        assertTrue(first.days.getValue(yesterday).finalized)
        assertEquals(1, first.current)

        File(daily, "$yesterday.md").writeText("- [ ] Changed after snapshot\n")
        val later = repository.refreshBlocking(today, zone)
        assertEquals(2, later.days.getValue(yesterday).completed)
        assertEquals(2, later.days.getValue(yesterday).total)
        assertEquals(1, later.current)
    }

    @Test fun recurrenceRangeExceptionsAndIndividualCompletion() = runBlocking {
        val (repository, _, calendar) = fixture()
        val event = CalendarEvent(
            id = "repeat", title = "Repeat", start = "2026-12-07T09:00",
            end = "2026-12-07T10:00", repeatDays = listOf(1, 2, 3),
            exceptionDates = listOf("2026-12-08"), untilDate = "2026-12-10"
        )
        assertTrue(CalendarRepository.saveEvents(calendar, listOf(event)))
        val today = LocalDate.parse("2026-12-09")
        val before = repository.refreshBlocking(today, zone)
        assertEquals(1, before.days.getValue(LocalDate.parse("2026-12-07")).total)
        assertEquals(0, before.days.getValue(LocalDate.parse("2026-12-08")).total)
        assertEquals(1, before.today.total)
        repository.setCalendarCompleted("repeat", today, true)
        val after = repository.refreshBlocking(today, zone)
        assertTrue(after.today.isComplete)
        assertEquals(1, after.current)
        assertFalse(after.days.getValue(LocalDate.parse("2026-12-07")).isComplete)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setCalendarCompleted("repeat", LocalDate.parse("2026-12-10"), true) }
        }
        Unit
    }

    @Test fun deletedAndRescheduledEventsDoNotRewriteHistoricalSnapshot() {
        val (repository, _, calendar) = fixture()
        val past = LocalDate.parse("2026-12-07")
        val today = past.plusDays(1)
        val event = CalendarEvent("one", "Task", start = "2026-12-07T09:00", end = "2026-12-07T10:00")
        assertTrue(CalendarRepository.saveEvents(calendar, listOf(event)))
        assertEquals(1, repository.refreshBlocking(today, zone).days.getValue(past).total)
        assertTrue(CalendarRepository.saveEvents(calendar, emptyList()))
        assertEquals(1, repository.refreshBlocking(today, zone).days.getValue(past).total)
    }

    @Test fun zoneChangeKeepsCapturedDateAndZone() {
        val (repository, daily, _) = fixture()
        val today = LocalDate.parse("2026-12-08")
        File(daily, "$today.md").writeText("- [x] Work")
        repository.refreshBlocking(today, zone)
        val other = repository.refreshBlocking(today.plusDays(1), ZoneId.of("America/Los_Angeles"))
        assertEquals(zone.id, other.days.getValue(today).zoneId)
        assertEquals(1, other.days.getValue(today).completed)
    }

    @Test fun completionAfterMidnightBeforeCaptureBelongsToScheduledDate() = runBlocking {
        val (repository, _, calendar) = fixture()
        val scheduled = LocalDate.parse("2026-12-07")
        val nextDay = scheduled.plusDays(1)
        assertTrue(CalendarRepository.saveEvents(calendar, listOf(
            CalendarEvent("late", "Late task", start = "2026-12-07T23:30",
                end = "2026-12-08T00:30")
        )))
        repository.setCalendarCompleted("late", scheduled, true)
        val result = repository.refreshBlocking(nextDay, zone)
        assertTrue(result.days.getValue(scheduled).isComplete)
        assertEquals(1, result.fullyCompletedDays)
    }

    @Test fun explicitCompletionAfterHistoricalCaptureUpdatesOnlyThatOccurrence() = runBlocking {
        val (repository, _, calendar) = fixture()
        val past = LocalDate.parse("2026-12-07")
        val today = past.plusDays(1)
        assertTrue(CalendarRepository.saveEvents(calendar, listOf(
            CalendarEvent("past", "Task", start = "2026-12-07T23:30",
                end = "2026-12-08T00:30")
        )))
        assertFalse(repository.refreshBlocking(today, zone).days.getValue(past).isComplete)
        repository.setCalendarCompleted("past", past, true)
        val updated = repository.refreshBlocking(today, zone)
        assertEquals(1, updated.days.getValue(past).total)
        assertEquals(1, updated.days.getValue(past).completed)
        repository.setCalendarCompleted("past", past, true)
        assertEquals(1, repository.refreshBlocking(today, zone).days.getValue(past).completed)
    }

    @Test fun persistedHistorySurvivesRepositoryRecreation() {
        val (repository, daily, calendar) = fixture()
        val today = LocalDate.parse("2026-12-08")
        File(daily, "$today.md").writeText("- [x] Saved")
        assertEquals(1, repository.refreshBlocking(today, zone).today.completed)
        val recreated = StreakRepository(daily, calendar, StreakStore(File(folder.root, "history.json")))
        assertEquals(1, recreated.refreshBlocking(today.plusDays(1), zone).days.getValue(today).completed)
    }

    @Test fun corruptStoreAndCalendarAreNeverOverwritten() {
        val (repository, _, calendar) = fixture()
        val today = LocalDate.parse("2026-12-08")
        calendar.writeText("{broken")
        assertThrows(IllegalStateException::class.java) { repository.refreshBlocking(today, zone) }
        assertEquals("{broken", calendar.readText())
        calendar.delete()
        val storeFile = File(folder.root, "history.json")
        storeFile.writeText("{broken")
        assertThrows(Exception::class.java) { repository.refreshBlocking(today, zone) }
        assertEquals("{broken", storeFile.readText())
    }
}
