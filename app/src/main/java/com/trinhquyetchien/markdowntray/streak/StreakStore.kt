package com.trinhquyetchien.markdowntray.streak

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

/** Separate app-owned history; never writes to the user's Markdown files. */
class StreakStore(private val file: File) {
    data class State(
        val days: Map<LocalDate, StreakDay> = emptyMap()
    )

    @Synchronized
    fun read(): State {
        if (!file.exists()) return State()
        val root = JSONObject(file.readText(Charsets.UTF_8))
        val schema = root.optInt("schema", 0)
        if (schema == 1) {
            // Migrate from v1 (mixed calendar + markdown) by recomputing from Markdown notes only.
            return State()
        }
        require(schema == 2) { "Unsupported streak schema" }
        val dayArray = root.getJSONArray("days")
        val days = buildMap {
            for (i in 0 until dayArray.length()) {
                val item = dayArray.getJSONObject(i)
                val date = LocalDate.parse(item.getString("date"))
                put(date, StreakDay(
                    date = date,
                    completed = item.getInt("completed"),
                    total = item.getInt("total"),
                    zoneId = item.getString("zoneId"),
                    finalized = item.getBoolean("finalized")
                ))
            }
        }
        return State(days)
    }

    @Synchronized
    fun update(transform: (State) -> State): State {
        val current = read()
        val updated = transform(current)
        if (updated != current) write(updated)
        return updated
    }

    private fun write(state: State) {
        val root = JSONObject().put("schema", 2)
        val days = JSONArray()
        state.days.toSortedMap().values.forEach { day ->
            days.put(JSONObject()
                .put("date", day.date.toString())
                .put("completed", day.completed)
                .put("total", day.total)
                .put("zoneId", day.zoneId)
                .put("finalized", day.finalized))
        }
        root.put("days", days)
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
