package com.trinhquyetchien.markdowntray.streak

import android.content.Context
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
 * App-owned historical snapshots live in filesDir/streak/history.json.
 * Only daily Markdown notes (yyyy-MM-dd.md) are eligible for streaks; calendar events are excluded.
 */
class StreakRepository(
    private val dailyDirectory: File,
    private val store: StreakStore
) {
    companion object {
        fun fromContext(context: Context): StreakRepository {
            val storage = StorageManager(context.applicationContext)
            return StreakRepository(
                File(storage.dailyNotesDir),
                StreakStore(File(context.applicationContext.filesDir, "streak/history.json"))
            )
        }
    }

    suspend fun refresh(today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): StreakOverview =
        withContext(Dispatchers.IO) { refreshBlocking(today, zone) }

    /** Designed for tests and non-UI callers. */
    fun refreshBlocking(today: LocalDate, zone: ZoneId): StreakOverview {
        val existing = store.read()
        val firstDate = sequenceOf(
            today,
            existing.days.keys.minOrNull(),
            dailyDirectory.listFiles()?.asSequence()?.mapNotNull { file ->
                if (file.isFile && file.name.matches(Regex("\\d{4}-\\d{2}-\\d{2}\\.md")))
                    runCatching { LocalDate.parse(file.name.removeSuffix(".md")) }.getOrNull()
                else null
            }?.minOrNull()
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
                    val tasks = tasksForDate(date)
                    days[date] = StreakDay(
                        date = date,
                        completed = tasks.count { it.completed },
                        total = tasks.size,
                        zoneId = old?.zoneId ?: zone.id,
                        finalized = date.isBefore(today)
                    )
                }
                date = date.plusDays(1)
            }
            current.copy(days = days)
        }
        return StreakCalculator.calculate(updated.days, today, zone.id)
    }

    suspend fun tasksOn(date: LocalDate): List<StreakTask> = withContext(Dispatchers.IO) {
        tasksForDate(date)
    }

    private fun tasksForDate(date: LocalDate): List<StreakTask> {
        val markdownFile = File(dailyDirectory, "$date.md")
        if (!markdownFile.exists()) return emptyList()
        return MarkdownParser.parse(markdownFile.readText(Charsets.UTF_8))
            .filterIsInstance<MarkdownNode.Task>()
            .map { node ->
                StreakTask(
                    key = "markdown:$date:${node.lineIndex}",
                    date = date,
                    title = node.text,
                    completed = node.isChecked,
                    lineIndex = node.lineIndex
                )
            }
    }
}
