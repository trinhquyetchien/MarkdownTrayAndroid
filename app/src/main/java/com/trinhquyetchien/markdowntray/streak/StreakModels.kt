package com.trinhquyetchien.markdowntray.streak

import java.time.LocalDate

/** A note task belongs to its scheduled local date. */
data class StreakTask(
    val key: String,
    val date: LocalDate,
    val title: String,
    val completed: Boolean,
    val lineIndex: Int
)

/** A captured day is immutable once its local date has passed. Empty days are neutral. */
data class StreakDay(
    val date: LocalDate,
    val completed: Int,
    val total: Int,
    val zoneId: String,
    val finalized: Boolean
) {
    init {
        require(completed >= 0 && total >= 0 && completed <= total)
    }

    val isComplete: Boolean get() = total > 0 && completed == total
    val isNeutral: Boolean get() = total == 0
}

data class StreakOverview(
    val current: Int,
    val longest: Int,
    val fullyCompletedDays: Int,
    val today: StreakDay,
    val days: Map<LocalDate, StreakDay>
)

/**
 * Rules:
 * - Only Markdown checkbox tasks in daily notes (yyyy-MM-dd.md) are eligible.
 * - Calendar events are intentionally excluded from streak calculations.
 * - A day with no note tasks is neutral: it neither adds to nor breaks a streak.
 * - An incomplete eligible day breaks a streak. Today's incomplete day is still in progress.
 * - Missing snapshots are unknown, not neutral, and break a streak. Historical snapshots
 *   are frozen after their date passes; later edits/deletions do not rewrite them.
 */
object StreakCalculator {
    fun calculate(days: Map<LocalDate, StreakDay>, today: LocalDate, zoneId: String): StreakOverview {
        val todayDay = days[today] ?: StreakDay(today, 0, 0, zoneId, finalized = false)
        val historical = days.filterKeys { !it.isAfter(today) }.toSortedMap()
        var longest = 0
        var run = 0
        var previous: LocalDate? = null
        for ((date, day) in historical) {
            if (previous != null && date != previous.plusDays(1)) run = 0
            when {
                day.isComplete -> { run++; longest = maxOf(longest, run) }
                !day.isNeutral -> run = 0
            }
            previous = date
        }

        var current = 0
        var cursor = today
        while (true) {
            val day = days[cursor] ?: break
            if (day.isComplete) current++
            else if (!day.isNeutral && cursor != today) break
            cursor = cursor.minusDays(1)
            if (cursor < historical.firstKeyOrNull()) break
        }
        return StreakOverview(current, longest, historical.values.count { it.isComplete }, todayDay, historical)
    }

    private fun <K : Comparable<K>, V> java.util.SortedMap<K, V>.firstKeyOrNull(): K? =
        if (isEmpty()) null else firstKey()
}
