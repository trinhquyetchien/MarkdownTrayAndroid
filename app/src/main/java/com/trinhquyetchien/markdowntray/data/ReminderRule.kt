package com.trinhquyetchien.markdowntray.data

import org.json.JSONArray
import org.json.JSONObject

/** One independent notification or ringing alarm relative to a task's due time. */
data class ReminderRule(val type: ReminderType, val leadMinutes: Int) {
    fun toJsonObject(): JSONObject = JSONObject()
        .put("type", type.name)
        .put("leadMinutes", leadMinutes)

    companion object {
        fun readAll(array: JSONArray?): List<ReminderRule> {
            if (array == null) return emptyList()
            return (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val type = ReminderType.entries.firstOrNull {
                    it.name.equals(obj.optString("type"), ignoreCase = true)
                } ?: return@mapNotNull null
                ReminderRule(type, obj.optInt("leadMinutes", 0).coerceAtLeast(0))
            }.distinct()
        }

        fun toJsonArray(rules: List<ReminderRule>): JSONArray = JSONArray().also { array ->
            rules.distinct().forEach { array.put(it.toJsonObject()) }
        }
    }
}
