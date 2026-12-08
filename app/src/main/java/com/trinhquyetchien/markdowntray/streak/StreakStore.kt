package com.trinhquyetchien.markdowntray.streak

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

/** Separate app-owned history; never writes to the user's Markdown or calendar files. */
class StreakStore(private val file: File) {
    data class State(
        val days: Map<LocalDate, StreakDay> = emptyMap(),
        val completedCalendarKeys: Set<String> = emptySet()
    )

    @Synchronized
    fun read(): State {
        if (!file.exists()) return State()
        val root = JSONObject(file.readText(Charsets.UTF_8))
        require(root.optInt("schema", 0) == 1) { "Unsupported streak schema" }
        val dayArray = root.getJSONArray("days")
        val days = buildMap {
            for (i in 0 until dayArray.length()) {
                val item = dayArray.getJSONObject(i)
                val date = LocalDate.parse(item.getString("date"))
                val calendarKeys = item.optJSONArray("calendarKeys")
                put(date, StreakDay(
                    date = date,
                    completed = item.getInt("completed"),
                    total = item.getInt("total"),
                    zoneId = item.getString("zoneId"),
                    finalized = item.getBoolean("finalized"),
                    calendarKeys = buildSet {
                        if (calendarKeys != null) for (j in 0 until calendarKeys.length()) {
                            add(calendarKeys.getString(j))
                        }
                    }
                ))
            }
        }
        val keysArray = root.getJSONArray("completedCalendarKeys")
        val keys = buildSet {
            for (i in 0 until keysArray.length()) add(keysArray.getString(i))
        }
        return State(days, keys)
    }

    @Synchronized
    fun update(transform: (State) -> State): State {
        val current = read()
        val updated = transform(current)
        if (updated != current) write(updated)
        return updated
    }

    private fun write(state: State) {
        val root = JSONObject().put("schema", 1)
        val days = JSONArray()
        state.days.toSortedMap().values.forEach { day ->
            days.put(JSONObject()
                .put("date", day.date.toString())
                .put("completed", day.completed)
                .put("total", day.total)
                .put("zoneId", day.zoneId)
                .put("finalized", day.finalized)
                .put("calendarKeys", JSONArray(day.calendarKeys.sorted())))
        }
        root.put("days", days)
        root.put("completedCalendarKeys", JSONArray(state.completedCalendarKeys.sorted()))
        file.parentFile?.mkdirs()
        val temp = File.createTempFile("streak-", ".json", file.parentFile)
        try {
            temp.writeText(root.toString(), Charsets.UTF_8)
            try {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING)
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            temp.delete()
        }
    }
}
