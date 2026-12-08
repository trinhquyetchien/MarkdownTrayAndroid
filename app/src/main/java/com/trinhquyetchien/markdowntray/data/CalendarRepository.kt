package com.trinhquyetchien.markdowntray.data

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.json.JSONArray

object CalendarRepository {

    /** Null means an unreadable/incomplete file; an absent file is a valid empty calendar. */
    fun loadEventsOrNull(file: File): List<CalendarEvent>? {
        if (!file.exists()) return emptyList()
        return try {
            val content = file.readText(Charsets.UTF_8).trim()
            if (content.isEmpty()) return null
            val array = JSONArray(content)
            buildList {
                for (i in 0 until array.length()) {
                    array.optJSONObject(i)?.let { add(CalendarEvent.fromJsonObject(it)) }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun loadEvents(file: File): List<CalendarEvent> {
        return loadEventsOrNull(file) ?: emptyList()
    }

    fun saveEvents(file: File, events: List<CalendarEvent>): Boolean {
        var temporary: File? = null
        return try {
            file.parentFile?.mkdirs()
            val array = JSONArray()
            events.forEach { array.put(it.toJsonObject()) }
            temporary = File.createTempFile("calendar-", ".json", file.parentFile)
            temporary.writeText(array.toString(2), Charsets.UTF_8)
            try {
                Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE)
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            temporary?.delete()
        }
    }
}
