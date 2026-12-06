package com.trinhquyetchien.markdowntray.data

import org.json.JSONObject

data class DeadlineReminderConfig(
    val taskKey: String,
    val executionDate: String, // yyyy-MM-dd
    val executionHour: Int = 9,
    val executionMinute: Int = 0,
    val durationMinutes: Int = 0, // 0 = unspecified
    val reminderEnabled: Boolean = false,
    val reminderType: ReminderType = ReminderType.NOTIFICATION,
    val reminderIntervalMinutes: Int = 0,
    val reminderCount: Int = 1
) {
    fun toJsonObject(): JSONObject {
        val obj = JSONObject()
        obj.put("taskKey", taskKey)
        obj.put("executionDate", executionDate)
        obj.put("executionHour", executionHour)
        obj.put("executionMinute", executionMinute)
        obj.put("durationMinutes", durationMinutes)
        obj.put("reminderEnabled", reminderEnabled)
        obj.put("reminderType", reminderType.name)
        obj.put("reminderIntervalMinutes", reminderIntervalMinutes)
        obj.put("reminderCount", reminderCount)
        return obj
    }

    companion object {
        fun normalizeKey(rawText: String): String = rawText.trim()

        fun fromJsonObject(obj: JSONObject): DeadlineReminderConfig {
            return DeadlineReminderConfig(
                taskKey = obj.optString("taskKey", ""),
                executionDate = obj.optString("executionDate", ""),
                executionHour = obj.optInt("executionHour", 9).coerceIn(0, 23),
                executionMinute = obj.optInt("executionMinute", 0).coerceIn(0, 59),
                durationMinutes = obj.optInt("durationMinutes", 0).coerceAtLeast(0),
                reminderEnabled = obj.optBoolean("reminderEnabled", false),
                reminderType = ReminderType.fromString(obj.optString("reminderType", "NOTIFICATION")),
                reminderIntervalMinutes = obj.optInt("reminderIntervalMinutes", 0).coerceAtLeast(0),
                reminderCount = obj.optInt("reminderCount", 1).coerceAtLeast(1)
            )
        }
    }
}
