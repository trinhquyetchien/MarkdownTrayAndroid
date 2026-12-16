package com.trinhquyetchien.markdowntray.data

import org.json.JSONObject

data class DeadlineReminderConfig(
    val taskKey: String,
    val executionDate: String, // yyyy-MM-dd
    val executionHour: Int = 9,
    val executionMinute: Int = 0,
    val reminderEnabled: Boolean = false,
    val reminderType: ReminderType = ReminderType.NOTIFICATION,
    val leadMinutes: Int = 0,
    val reminderIntervalMinutes: Int = 0,
    val reminderCount: Int = 1,
    val untilDue: Boolean = false,
    val reminders: List<ReminderRule> = emptyList()
) {
    fun activeReminders(): List<ReminderRule> = if (!reminderEnabled) emptyList()
        else reminders.ifEmpty { listOf(ReminderRule(reminderType, leadMinutes)) }

    fun toJsonObject(): JSONObject {
        val obj = JSONObject()
        obj.put("taskKey", taskKey)
        obj.put("executionDate", executionDate)
        obj.put("executionHour", executionHour)
        obj.put("executionMinute", executionMinute)
        obj.put("reminderEnabled", reminderEnabled)
        obj.put("reminderType", reminderType.name)
        obj.put("leadMinutes", leadMinutes)
        obj.put("reminderIntervalMinutes", reminderIntervalMinutes)
        obj.put("reminderCount", reminderCount)
        obj.put("untilDue", untilDue)
        obj.put("reminders", ReminderRule.toJsonArray(reminders))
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
                reminderEnabled = obj.optBoolean("reminderEnabled", false),
                reminderType = ReminderType.fromString(obj.optString("reminderType", "NOTIFICATION")),
                leadMinutes = obj.optInt("leadMinutes", 0).coerceAtLeast(0),
                reminderIntervalMinutes = obj.optInt("reminderIntervalMinutes", 0).coerceAtLeast(0),
                reminderCount = obj.optInt("reminderCount", 1).coerceAtLeast(1),
                untilDue = obj.optBoolean("untilDue", false),
                reminders = if (obj.has("reminders")) ReminderRule.readAll(obj.optJSONArray("reminders"))
                    else if (obj.optBoolean("reminderEnabled", false)) listOf(ReminderRule(
                        ReminderType.fromString(obj.optString("reminderType", "NOTIFICATION")),
                        obj.optInt("leadMinutes", 0).coerceAtLeast(0)
                    )) else emptyList()
            )
        }
    }
}
