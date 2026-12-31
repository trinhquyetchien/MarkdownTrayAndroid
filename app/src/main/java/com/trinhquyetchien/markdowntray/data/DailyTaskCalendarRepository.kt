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

    fun load(dir: File, selectedDate: String, defaultColor: String = "#CAD77E"): List<CalendarEvent> {
        val base = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(selectedDate)
        }.getOrNull() ?: return emptyList()
        val calendar = Calendar.getInstance().apply { time = base }
        // Covers the navigation week and the 14 days shown by the agenda.
        calendar.add(Calendar.DAY_OF_MONTH, -7)
        return buildList {
            repeat(21) {
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
                addAll(loadDate(File(dir, "$date.md"), date, defaultColor))
                calendar.add(Calendar.DAY_OF_MONTH, 1)
            }
        }
    }

    private fun toMinutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    private fun formatMinutes(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 23 * 60 + 59)
        return String.format(Locale.US, "%02d:%02d", clamped / 60, clamped % 60)
    }

    private fun overlaps(startM: Int, endM: Int, occupied: List<IntRange>): Boolean =
        occupied.any { startM <= it.last && endM > it.first && startM < it.last + 1 }

    private fun loadDate(file: File, date: String, defaultColor: String = "#CAD77E"): List<CalendarEvent> {
        if (!file.exists() || !fileName.matches(file.name)) return emptyList()
        val lines = runCatching { file.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())

        data class RawTask(
            val index: Int,
            val title: String,
            val checked: Boolean,
            val explicitStart: String?,
            val explicitEnd: String?,
            val marker: String
        )

        val rawTasks = lines.mapIndexedNotNull { index, line ->
            val task = taskLine.matchEntire(line) ?: return@mapIndexedNotNull null
            val rawText = calendarMarker.replace(task.groupValues[2], "")
            val suffix = timeSuffix.find(rawText)
            val title = (suffix?.let { rawText.removeRange(it.range) } ?: rawText).trim()
            if (title.isEmpty()) return@mapIndexedNotNull null
            RawTask(
                index = index,
                title = title,
                checked = task.groupValues[1].contains(Regex("\\[[xX]\\]")),
                explicitStart = suffix?.let { "${it.groupValues[1]}:${it.groupValues[2]}" },
                explicitEnd = suffix?.let { "${it.groupValues[3]}:${it.groupValues[4]}" },
                marker = calendarMarker.find(task.groupValues[2])?.groupValues?.get(1).orEmpty()
            )
        }

        // Preserve explicit intervals first
        val occupied = mutableListOf<IntRange>()
        rawTasks.forEach { t ->
            if (t.explicitStart != null && t.explicitEnd != null) {
                val s = toMinutes(t.explicitStart)
                val e = toMinutes(t.explicitEnd).let { if (it <= s) (s + 60).coerceAtMost(24 * 60) else it }
                occupied += s until e
            }
        }

        // Sequentially assign 1-hour slots starting at 00:00 for untimed tasks
        var cursor = 0
        return rawTasks.map { t ->
            val (start, end) = if (t.explicitStart != null && t.explicitEnd != null) {
                t.explicitStart to t.explicitEnd
            } else {
                var slotStart = -1
                var slotEnd = -1
                while (cursor + 60 <= 24 * 60) {
                    val candidate = cursor until (cursor + 60)
                    val conflict = occupied.any { candidate.first < (it.last + 1) && (candidate.last + 1) > it.first }
                    if (!conflict) {
                        slotStart = cursor
                        slotEnd = cursor + 60
                        occupied += slotStart until slotEnd
                        cursor = slotEnd
                        break
                    }
                    cursor += 60
                }
                if (slotStart == -1) {
                    "23:00" to "23:59"
                } else {
                    formatMinutes(slotStart) to if (slotEnd >= 24 * 60) "23:59" else formatMinutes(slotEnd)
                }
            }
            CalendarEvent(
                id = "daily:$date:${t.index}",
                title = t.title,
                color = if (t.checked) "#64748b" else defaultColor,
                start = "${date}T${start}:00",
                end = "${date}T${end}:00",
                note = t.marker,
                completed = t.checked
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
        if (changed.end.take(10) != newDate ||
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
        if (currentTitle != original.title) return false
        if (currentTime != null) {
            val currentStart = "${currentTime.groupValues[1]}:${currentTime.groupValues[2]}"
            val currentEnd = "${currentTime.groupValues[3]}:${currentTime.groupValues[4]}"
            if (original.start.drop(11).take(5) != currentStart ||
                original.end.drop(11).take(5) != currentEnd) return false
        }
        val marker = calendarMarker.find(task.groupValues[2])?.value.orEmpty()
        val newLine = task.groupValues[1] + changed.title.trim() + " ⏰ $start-$end" + marker
        if (newDate != date) {
            // Move across days: remove from source date file, append to destination date file
            lines.removeAt(lineIndex)
            val dest = File(dir, "$newDate.md")
            val destLines = if (dest.exists()) {
                runCatching { dest.readLines(Charsets.UTF_8).toMutableList() }.getOrNull() ?: return false
            } else {
                mutableListOf("# $newDate", "")
            }
            destLines.add(newLine)
            return runCatching {
                source.writeText(lines.joinToString("\n") + if (lines.isNotEmpty()) "\n" else "", Charsets.UTF_8)
                dest.parentFile?.mkdirs()
                dest.writeText(destLines.joinToString("\n") + "\n", Charsets.UTF_8)
            }.isSuccess
        }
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
        lines[index] = if (templateId.isBlank()) calendarMarker.replace(line, "")
            else calendarMarker.replace(line, "") + " <!-- calendar:$templateId -->"
        return runCatching { file.writeText(lines.joinToString("\n") + "\n", Charsets.UTF_8) }.isSuccess
    }

    /** Only synchronize recurring occurrences into a daily file if that file already exists. */
    fun materialize(dir: File, date: String, templates: List<CalendarEvent>): Boolean {
        val file = File(dir, "$date.md")
        if (!file.exists()) return true
        val day = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(date) }.getOrNull()
            ?: return false
        val weekday = Calendar.getInstance().apply { time = day }.get(Calendar.DAY_OF_WEEK) - 1
        val matching = templates.filter { CalendarUtils.occursOnDate(it, date, weekday) }
        if (matching.isEmpty()) return true
        val old = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return false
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
            if (content.lines().any { it.trim() == line || (it.contains(event.title.trim()) && it.contains("[$start-$end]")) }) continue
            content += (if (content.isEmpty()) "# $date\n\n" else if (content.endsWith('\n')) "" else "\n") + "$line $marker\n"
        }
        if (content == old) return true
        return runCatching { file.writeText(content, Charsets.UTF_8) }.isSuccess
    }
}
