package com.trinhquyetchien.markdowntray.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ReminderType {
    ALARM,
    NOTIFICATION;

    companion object {
        fun fromString(value: String?): ReminderType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ALARM
    }
}

data class StandaloneAlarm(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val note: String = "",
    val hour: Int = 8,
    val minute: Int = 0,
    val repeatDays: List<Int> = emptyList(), // 0=Sun, 1=Mon, ..., 6=Sat (matching JS weekday)
    val isEnabled: Boolean = true,
    val reminderType: ReminderType = ReminderType.ALARM,
    val leadMinutes: Int = 0,
    val reminderIntervalMinutes: Int = 0,
    val reminderCount: Int = 1,
    val untilDue: Boolean = false
) {
    fun toJsonObject(): JSONObject {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("title", title)
        obj.put("note", note)
        obj.put("hour", hour)
        obj.put("minute", minute)
        val arr = JSONArray()
        repeatDays.forEach { arr.put(it) }
        obj.put("repeatDays", arr)
        obj.put("isEnabled", isEnabled)
        obj.put("reminderType", reminderType.name)
        obj.put("leadMinutes", leadMinutes)
        obj.put("reminderIntervalMinutes", reminderIntervalMinutes)
        obj.put("reminderCount", reminderCount)
        obj.put("untilDue", untilDue)
        return obj
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): StandaloneAlarm {
            val repeatDays = mutableListOf<Int>()
            val arr = obj.optJSONArray("repeatDays")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    repeatDays.add(arr.getInt(i))
                }
            }
            return StandaloneAlarm(
                id = obj.optString("id", UUID.randomUUID().toString()),
                title = obj.optString("title", ""),
                note = obj.optString("note", ""),
                hour = obj.optInt("hour", 8),
                minute = obj.optInt("minute", 0),
                repeatDays = repeatDays,
                isEnabled = obj.optBoolean("isEnabled", true),
                reminderType = ReminderType.fromString(obj.optString("reminderType", "ALARM")),
                leadMinutes = obj.optInt("leadMinutes", 0).coerceAtLeast(0),
                reminderIntervalMinutes = obj.optInt("reminderIntervalMinutes", 0).coerceAtLeast(0),
                reminderCount = obj.optInt("reminderCount", 1).coerceAtLeast(1),
                untilDue = obj.optBoolean("untilDue", false)
            )
        }
    }
}
