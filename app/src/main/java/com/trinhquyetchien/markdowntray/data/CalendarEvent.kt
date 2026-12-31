package com.trinhquyetchien.markdowntray.data

import org.json.JSONArray
import org.json.JSONObject

data class CalendarEvent(
    val id: String,
    val title: String,
    val note: String = "",
    val color: String = "#CAD77E",
    val start: String, // format "YYYY-MM-DDTHH:MM:SS" or "YYYY-MM-DDTHH:MM"
    val end: String,   // format "YYYY-MM-DDTHH:MM:SS" or "YYYY-MM-DDTHH:MM"
    val repeatDays: List<Int> = emptyList(), // 0=Sun, 1=Mon, ..., 6=Sat
    val exceptionDates: List<String> = emptyList(), // ["YYYY-MM-DD"]
    val untilDate: String? = null, // "YYYY-MM-DD"
    val alarmEnabled: Boolean = false,
    val alarmLeadMinutes: Int = 0, // 0..60 minutes before task start
    val reminderType: ReminderType = ReminderType.ALARM,
    val reminders: List<ReminderRule> = emptyList(),
    val notificationEnabled: Boolean = false,
    val notificationCount: Int = 1,
    val completed: Boolean = false
) {
    /** Mutually exclusive reminder mode: "ALARM", "NOTIFICATION", or "NONE". */
    fun resolvedReminderMode(): String = when {
        alarmEnabled && reminderType == ReminderType.ALARM -> "ALARM"
        notificationEnabled || (alarmEnabled && reminderType == ReminderType.NOTIFICATION) -> "NOTIFICATION"
        reminders.any { it.type == ReminderType.ALARM } && alarmEnabled -> "ALARM"
        reminders.any { it.type == ReminderType.NOTIFICATION } && alarmEnabled -> "NOTIFICATION"
        else -> "NONE"
    }

    fun activeReminders(): List<ReminderRule> = when (resolvedReminderMode()) {
        "ALARM" -> {
            val lead = (reminders.firstOrNull { it.type == ReminderType.ALARM }?.leadMinutes ?: alarmLeadMinutes)
                .coerceIn(0, 60)
            listOf(ReminderRule(ReminderType.ALARM, lead))
        }
        "NOTIFICATION" -> listOf(ReminderRule(ReminderType.NOTIFICATION, 0))
        else -> emptyList()
    }

    fun toJsonObject(): JSONObject {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("title", title)
        obj.put("note", note)
        obj.put("color", color)
        obj.put("start", start)
        obj.put("end", end)
        if (repeatDays.isNotEmpty()) {
            val rArray = JSONArray()
            repeatDays.forEach { rArray.put(it) }
            obj.put("repeatDays", rArray)
        }
        if (exceptionDates.isNotEmpty()) {
            val eArray = JSONArray()
            exceptionDates.forEach { eArray.put(it) }
            obj.put("exceptionDates", eArray)
        }
        if (!untilDate.isNullOrEmpty()) {
            obj.put("untilDate", untilDate)
        }
        obj.put("alarmEnabled", alarmEnabled)
        obj.put("alarmLeadMinutes", alarmLeadMinutes.coerceIn(0, 60))
        obj.put("reminderType", if (resolvedReminderMode() == "NONE") "NONE" else reminderType.name)
        obj.put("notificationEnabled", notificationEnabled)
        obj.put("notificationCount", notificationCount.coerceIn(1, 20))
        if (completed) {
            obj.put("completed", true)
        }
        obj.put("reminders", ReminderRule.toJsonArray(reminders))
        return obj
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): CalendarEvent {
            val rList = mutableListOf<Int>()
            val rArray = obj.optJSONArray("repeatDays")
            if (rArray != null) {
                for (i in 0 until rArray.length()) {
                    rList.add(rArray.getInt(i))
                }
            }

            val eList = mutableListOf<String>()
            val eArray = obj.optJSONArray("exceptionDates")
            if (eArray != null) {
                for (i in 0 until eArray.length()) {
                    eList.add(eArray.getString(i))
                }
            }

            val until = obj.optString("untilDate").takeIf { it.isNotBlank() }

            val rawReminderType = obj.optString("reminderType", "ALARM")
            val isExplicitNone = rawReminderType.equals("NONE", ignoreCase = true)
            val parsedType = if (isExplicitNone) ReminderType.ALARM else ReminderType.fromString(rawReminderType)
            val alarmOn = if (isExplicitNone) false else obj.optBoolean("alarmEnabled", false)
            val notifOn = if (isExplicitNone) false else (obj.optBoolean("notificationEnabled", false) ||
                (alarmOn && rawReminderType.equals("NOTIFICATION", ignoreCase = true)))
            val notifCount = obj.optInt("notificationCount", 1).coerceIn(1, 20)
            val lead = obj.optInt("alarmLeadMinutes", 0).coerceIn(0, 60)

            return CalendarEvent(
                id = obj.optString("id", System.currentTimeMillis().toString()),
                title = obj.optString("title", "Untitled"),
                note = obj.optString("note", ""),
                color = obj.optString("color", "#CAD77E").ifEmpty { "#CAD77E" },
                start = obj.optString("start", ""),
                end = obj.optString("end", ""),
                repeatDays = rList,
                exceptionDates = eList,
                untilDate = until,
                alarmEnabled = alarmOn && parsedType == ReminderType.ALARM,
                alarmLeadMinutes = lead,
                reminderType = parsedType,
                reminders = if (isExplicitNone) emptyList()
                    else if (obj.has("reminders")) ReminderRule.readAll(obj.optJSONArray("reminders"))
                    else if (alarmOn) listOf(ReminderRule(parsedType, if (parsedType == ReminderType.NOTIFICATION) 0 else lead))
                    else emptyList(),
                notificationEnabled = notifOn,
                notificationCount = notifCount,
                completed = obj.optBoolean("completed", false)
            )
        }
    }
}
