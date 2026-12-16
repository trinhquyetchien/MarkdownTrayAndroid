package com.trinhquyetchien.markdowntray.data

import org.json.JSONObject

data class DailyTaskReminder(
    val date: String,
    val title: String,
    val rules: List<ReminderRule>
) {
    fun toJsonObject(): JSONObject = JSONObject()
        .put("date", date)
        .put("title", title)
        .put("rules", ReminderRule.toJsonArray(rules))

    companion object {
        fun fromJsonObject(obj: JSONObject): DailyTaskReminder = DailyTaskReminder(
            obj.optString("date"), obj.optString("title"),
            ReminderRule.readAll(obj.optJSONArray("rules"))
        )
    }
}
