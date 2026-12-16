package com.trinhquyetchien.markdowntray.data

import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Calendar projection of daily Markdown tasks. The Markdown line remains the only stored copy. */
object DailyTaskCalendarRepository {
    private val fileName = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}\\.md")
    private val taskLine = Regex("^(\\s*[-*]\\s*\\[[ xX]\\]\\s+)(.*)$")
    private val timeSuffix = Regex("\\s+⏰\\s+([01]\\d|2[0-3]):([0-5]\\d)-([01]\\d|2[0-3]):([0-5]\\d)$")
    private val idPattern = Regex("^daily:(\\d{4}-\\d{2}-\\d{2}):(\\d+)$")
    private val calendarMarker = Regex("\\s*<!-- calendar:([^>]+) -->$")

    fun isDailyTask(event: CalendarEvent): Boolean = idPattern.matches(event.id)

    fun load(dir: File, selectedDate: String): List<CalendarEvent> {
        val base = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(selectedDate)
        }.getOrNull() ?: return emptyList()
        val calendar = Calendar.getInstance().apply { time = base }
        // Covers the navigation week and the 14 days shown by the agenda.
        calendar.add(Calendar.DAY_OF_MONTH, -7)
        return buildList {
            repeat(21) {
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
                addAll(loadDate(File(dir, "$date.md"), date))
                calendar.add(Calendar.DAY_OF_MONTH, 1)
            }
        }
    }

    private fun loadDate(file: File, date: String): List<CalendarEvent> {
        if (!file.exists() || !fileName.matches(file.name)) return emptyList()
        val lines = runCatching { file.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
        return lines.mapIndexedNotNull { index, line ->
            val task = taskLine.matchEntire(line) ?: return@mapIndexedNotNull null
            val rawText = calendarMarker.replace(task.groupValues[2], "")
            val suffix = timeSuffix.find(rawText)
            val title = (suffix?.let { rawText.removeRange(it.range) } ?: rawText).trim()
            if (title.isEmpty()) return@mapIndexedNotNull null
            val start = suffix?.let { "${it.groupValues[1]}:${it.groupValues[2]}" } ?: "09:00"
            val end = suffix?.let { "${it.groupValues[3]}:${it.groupValues[4]}" } ?: "10:00"
            CalendarEvent(
                id = "daily:$date:$index",
                title = title,
                color = if (task.groupValues[1].contains(Regex("\\[[xX]\\]"))) "#64748b" else "#0F766E",
                start = "${date}T${start}:00",
                end = "${date}T${end}:00",
                note = calendarMarker.find(task.groupValues[2])?.groupValues?.get(1).orEmpty()
            )
        }
    }

    fun update(dir: File, original: CalendarEvent, changed: CalendarEvent): Boolean {
        val match = idPattern.matchEntire(original.id) ?: return false
        val date = match.groupValues[1]
        val lineIndex = match.groupValues[2].toIntOrNull() ?: return false
        val newDate = changed.start.take(10)
        val start = changed.start.getOrNull(11)?.let { changed.start.drop(11).take(5) } ?: return false
        val end = changed.end.getOrNull(11)?.let { changed.end.drop(11).take(5) } ?: return false
        if (newDate != date || changed.end.take(10) != date ||
            !Regex("(?:[01]\\d|2[0-3]):[0-5]\\d").matches(start) ||
            !Regex("(?:[01]\\d|2[0-3]):[0-5]\\d").matches(end) || end <= start ||
            changed.title.trim().isEmpty() || changed.title.contains('\n')) return false
        val source = File(dir, "$date.md")
        val lines = runCatching { source.readLines(Charsets.UTF_8).toMutableList() }.getOrNull() ?: return false
        val oldLine = lines.getOrNull(lineIndex) ?: return false
        val task = taskLine.matchEntire(oldLine) ?: return false
        val currentText = calendarMarker.replace(task.groupValues[2], "")
        val currentTitle = timeSuffix.replace(currentText, "").trim()
        val currentTime = timeSuffix.find(currentText)
        val currentStart = currentTime?.let { "${it.groupValues[1]}:${it.groupValues[2]}" } ?: "09:00"
        val currentEnd = currentTime?.let { "${it.groupValues[3]}:${it.groupValues[4]}" } ?: "10:00"
        if (currentTitle != original.title ||
            original.start.drop(11).take(5) != currentStart ||
            original.end.drop(11).take(5) != currentEnd) return false
        val marker = calendarMarker.find(task.groupValues[2])?.value.orEmpty()
        val newLine = task.groupValues[1] + changed.title.trim() + " ⏰ $start-$end" + marker
        lines[lineIndex] = newLine
        return runCatching { source.writeText(lines.joinToString("\n") + "\n", Charsets.UTF_8) }.isSuccess
    }

    fun delete(dir: File, event: CalendarEvent): Boolean {
        val match = idPattern.matchEntire(event.id) ?: return false
        val file = File(dir, "${match.groupValues[1]}.md")
        val lines = runCatching { file.readLines(Charsets.UTF_8).toMutableList() }.getOrNull() ?: return false
        val index = match.groupValues[2].toIntOrNull() ?: return false
        val task = lines.getOrNull(index)?.let(taskLine::matchEntire) ?: return false
        if (timeSuffix.replace(calendarMarker.replace(task.groupValues[2], ""), "").trim() != event.title) return false
        lines.removeAt(index)
        return runCatching { file.writeText(lines.joinToString("\n") + "\n", Charsets.UTF_8) }.isSuccess
    }

    fun attachTemplate(dir: File, event: CalendarEvent, templateId: String): Boolean {
        val match = idPattern.matchEntire(event.id) ?: return false
        val file = File(dir, "${match.groupValues[1]}.md")
        val lines = runCatching { file.readLines(Charsets.UTF_8).toMutableList() }.getOrNull() ?: return false
        val index = match.groupValues[2].toIntOrNull() ?: return false
        val line = lines.getOrNull(index) ?: return false
        if (taskLine.matchEntire(line) == null) return false
        lines[index] = calendarMarker.replace(line, "") + " <!-- calendar:$templateId -->"
        return runCatching { file.writeText(lines.joinToString("\n") + "\n", Charsets.UTF_8) }.isSuccess
    }

    /** Write occurrences to their daily files before projecting the calendar. Existing lines win. */
    fun materialize(dir: File, date: String, templates: List<CalendarEvent>): Boolean {
        val day = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(date) }.getOrNull()
            ?: return false
        val weekday = Calendar.getInstance().apply { time = day }.get(Calendar.DAY_OF_WEEK) - 1
        val matching = templates.filter { CalendarUtils.occursOnDate(it, date, weekday) }
        if (matching.isEmpty()) return true
        val file = File(dir, "$date.md")
        val old = runCatching { if (file.exists()) file.readText(Charsets.UTF_8) else "" }.getOrNull() ?: return false
        var content = old
        for (event in matching) {
            val marker = "<!-- calendar:${event.id} -->"
            if (content.contains(marker)) continue
            val start = event.start.drop(11).take(5)
            val end = event.end.drop(11).take(5)
            if (event.title.isBlank() || !Regex("[0-2]\\d:[0-5]\\d").matches(start) ||
                !Regex("[0-2]\\d:[0-5]\\d").matches(end)) continue
            val line = "- [ ] ${event.title} ⏰ $start-$end"
            // An existing manual task is already the day's source of truth.
            if (content.lines().any { it.trim() == line }) continue
            content += (if (content.isEmpty()) "# $date\n\n" else if (content.endsWith('\n')) "" else "\n") + "$line $marker\n"
        }
        if (content == old) return true
        return runCatching { file.parentFile?.mkdirs(); file.writeText(content, Charsets.UTF_8) }.isSuccess
    }
}
