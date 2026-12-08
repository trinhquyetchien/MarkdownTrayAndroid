package com.trinhquyetchien.markdowntray.streak

import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StreakTest {
    @get:Rule val folder = TemporaryFolder()
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")

    private fun fixture(): Pair<StreakRepository, File> {
        val daily = folder.newFolder("daily")
        val store = StreakStore(File(folder.root, "history.json"))
        return StreakRepository(daily, store) to daily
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
        val (repository, daily) = fixture()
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

    @Test fun calendarFilesDoNotAffectNoteStreak() {
        val (repository, daily) = fixture()
        val today = LocalDate.parse("2026-12-08")
        File(daily, "$today.md").writeText("- [x] Note task\n")
        File(folder.root, "calendar.json").writeText("[{\"id\":\"1\",\"title\":\"Event\",\"start\":\"2026-12-08T09:00\",\"end\":\"2026-12-08T10:00\"}]")
        val overview = repository.refreshBlocking(today, zone)
        assertEquals(1, overview.today.total)
        assertEquals(1, overview.today.completed)
        assertTrue(overview.today.isComplete)
    }

    @Test fun zoneChangeKeepsCapturedDateAndZone() {
        val (repository, daily) = fixture()
        val today = LocalDate.parse("2026-12-08")
        File(daily, "$today.md").writeText("- [x] Work")
        repository.refreshBlocking(today, zone)
        val other = repository.refreshBlocking(today.plusDays(1), ZoneId.of("America/Los_Angeles"))
        assertEquals(zone.id, other.days.getValue(today).zoneId)
        assertEquals(1, other.days.getValue(today).completed)
    }

    @Test fun persistedHistorySurvivesRepositoryRecreation() {
        val (repository, daily) = fixture()
        val today = LocalDate.parse("2026-12-08")
        File(daily, "$today.md").writeText("- [x] Saved")
        assertEquals(1, repository.refreshBlocking(today, zone).today.completed)
        val recreated = StreakRepository(daily, StreakStore(File(folder.root, "history.json")))
        assertEquals(1, recreated.refreshBlocking(today.plusDays(1), zone).days.getValue(today).completed)
    }

    @Test fun schemaOneMigratesCleanlyToMarkdownOnly() {
        val (repository, daily) = fixture()
        val today = LocalDate.parse("2026-12-08")
        File(daily, "$today.md").writeText("- [x] Only note")
        File(folder.root, "history.json").writeText(
            """{"schema":1,"days":[{"date":"2026-12-08","completed":1,"total":3,"zoneId":"Asia/Ho_Chi_Minh","finalized":false,"calendarKeys":["a","b"]}],"completedCalendarKeys":[]}"""
        )
        val overview = repository.refreshBlocking(today, zone)
        assertEquals(1, overview.today.total)
        assertEquals(1, overview.today.completed)
    }

    @Test fun corruptStoreIsNeverOverwritten() {
        val (repository, _) = fixture()
        val today = LocalDate.parse("2026-12-08")
        val storeFile = File(folder.root, "history.json")
        storeFile.writeText("{broken")
        assertThrows(Exception::class.java) { repository.refreshBlocking(today, zone) }
        assertEquals("{broken", storeFile.readText())
    }
}
