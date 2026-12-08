package com.trinhquyetchien.markdowntray.streak

import android.content.Context
import com.trinhquyetchien.markdowntray.data.CalendarEvent
import com.trinhquyetchien.markdowntray.data.CalendarRepository
import com.trinhquyetchien.markdowntray.data.CalendarUtils
import com.trinhquyetchien.markdowntray.data.MarkdownNode
import com.trinhquyetchien.markdowntray.data.MarkdownParser
import com.trinhquyetchien.markdowntray.data.StorageManager
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * App-owned historical snapshots live in filesDir/streak/history.json. Daily Markdown and
 * calendar.json are read-only here. Call [refresh] after task edits; once a day is finalized,
 * later source edits do not silently change its historical result.
 *
 * Integration limit: existing task edit flows do not call this repository yet. Historical
 * changes made before the first capture cannot be reconstructed from current source files.
 */
class StreakRepository(
    private val dailyDirectory: File,
    private val calendarFile: File,
    private val store: StreakStore
) {
    companion object {
        fun fromContext(context: Context): StreakRepository {
            val storage = StorageManager(context.applicationContext)
            return StreakRepository(
                File(storage.dailyNotesDir),
                storage.getCalendarFile(),
                StreakStore(File(context.applicationContext.filesDir, "streak/history.json"))
            )
        }
    }

    suspend fun refresh(today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): StreakOverview =
        withContext(Dispatchers.IO) { refreshBlocking(today, zone) }

    /** Designed for tests and non-UI callers. Throws on corrupt input; never overwrites it. */
    fun refreshBlocking(today: LocalDate, zone: ZoneId): StreakOverview {
        val events = CalendarRepository.loadEventsOrNull(calendarFile)
            ?: throw IllegalStateException("Calendar file is unreadable; streak history was not changed")
        val existing = store.read()
        val firstDate = sequenceOf(
            today,
            existing.days.keys.minOrNull(),
            dailyDirectory.listFiles()?.asSequence()?.mapNotNull { file ->
                if (file.isFile && file.name.matches(Regex("\\d{4}-\\d{2}-\\d{2}\\.md")))
                    runCatching { LocalDate.parse(file.name.removeSuffix(".md")) }.getOrNull()
                else null
            }?.minOrNull(),
            events.mapNotNull { runCatching { LocalDate.parse(it.start.take(10)) }.getOrNull() }.minOrNull()
        ).filterNotNull().minOrNull() ?: today
        require(ChronoUnit.DAYS.between(firstDate, today) <= 36_525) {
            "Streak history exceeds 100 years; refusing unbounded scan"
        }

        val updated = store.update { current ->
            val days = current.days.toMutableMap()
            var date = firstDate
            while (!date.isAfter(today)) {
                val old = days[date]
                if (old?.finalized != true) {
                    val tasks = tasksForDate(date, events, current.completedCalendarKeys)
                    days[date] = StreakDay(
                        date = date,
                        completed = tasks.count { it.completed },
                        total = tasks.size,
                        zoneId = old?.zoneId ?: zone.id,
                        finalized = date.isBefore(today),
                        calendarKeys = tasks.filter { it.source == StreakTaskSource.CALENDAR }
                            .mapTo(mutableSetOf()) { it.key }
                    )
                }
                date = date.plusDays(1)
            }
            current.copy(days = days)
        }
        return StreakCalculator.calculate(updated.days, today, zone.id)
    }

    /** Calendar completion is date-specific; completing one repeat never completes its series. */
    suspend fun setCalendarCompleted(eventId: String, date: LocalDate, completed: Boolean): Unit =
        withContext(Dispatchers.IO) {
            require(eventId.isNotBlank())
            val events = CalendarRepository.loadEventsOrNull(calendarFile)
                ?: throw IllegalStateException("Calendar file is unreadable")
            val event = events.firstOrNull { it.id == eventId }
                ?: throw IllegalArgumentException("Calendar event no longer exists")
            val weekday = date.dayOfWeek.value % 7
            val key = calendarKey(event, date)
            store.update { state ->
                val day = state.days[date]
                if (day?.finalized == true) {
                    require(key in day.calendarKeys) { "Occurrence was not part of the historical snapshot" }
                } else {
                    require(CalendarUtils.occursOnDate(event, date.toString(), weekday)) {
                        "Event does not occur on this date"
                    }
                }
                val wasCompleted = key in state.completedCalendarKeys
                val adjusted = if (day?.finalized == true && wasCompleted != completed) {
                    state.days + (date to day.copy(
                        completed = day.completed + if (completed) 1 else -1
                    ))
                } else state.days
                state.copy(completedCalendarKeys = state.completedCalendarKeys.toMutableSet().apply {
                    if (completed) add(key) else remove(key)
                }, days = adjusted)
            }
        }

    suspend fun tasksOn(date: LocalDate): List<StreakTask> = withContext(Dispatchers.IO) {
        val events = CalendarRepository.loadEventsOrNull(calendarFile)
            ?: throw IllegalStateException("Calendar file is unreadable")
        tasksForDate(date, events, store.read().completedCalendarKeys)
    }

    private fun tasksForDate(
        date: LocalDate,
        events: List<CalendarEvent>,
        completedCalendarKeys: Set<String>
    ): List<StreakTask> {
        val markdownFile = File(dailyDirectory, "$date.md")
        val markdown = if (markdownFile.exists()) {
            MarkdownParser.parse(markdownFile.readText(Charsets.UTF_8))
                .filterIsInstance<MarkdownNode.Task>()
                .map { node ->
                    StreakTask("markdown:$date:${node.lineIndex}", date, node.text,
                        node.isChecked, StreakTaskSource.MARKDOWN, node.lineIndex.toString())
                }
        } else emptyList()
        val weekday = date.dayOfWeek.value % 7
        val calendar = events.filter { CalendarUtils.occursOnDate(it, date.toString(), weekday) }
            .map { event ->
                val key = calendarKey(event, date)
                StreakTask(key, date, event.title, key in completedCalendarKeys,
                    StreakTaskSource.CALENDAR, event.id)
            }
        return markdown + calendar
    }

    private fun calendarKey(event: CalendarEvent, date: LocalDate): String =
        "calendar:${event.id}:$date"
}
