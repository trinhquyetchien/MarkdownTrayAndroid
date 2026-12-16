package com.trinhquyetchien.markdowntray.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class MultiReminderTest {
    @Test
    fun calendarRulesRoundTripAndLegacyRuleMigrates() {
        val rules = listOf(
            ReminderRule(ReminderType.NOTIFICATION, 30),
            ReminderRule(ReminderType.ALARM, 5),
            ReminderRule(ReminderType.ALARM, 0)
        )
        val event = CalendarEvent("event", "Review", start = "2026-12-16T10:00", end = "2026-12-16T11:00",
            alarmEnabled = true, reminders = rules)
        assertEquals(rules, CalendarEvent.fromJsonObject(event.toJsonObject()).activeReminders())

        val old = JSONObject().put("id", "old").put("title", "Old")
            .put("start", "2026-12-16T10:00").put("end", "2026-12-16T11:00")
            .put("alarmEnabled", true).put("reminderType", "NOTIFICATION").put("alarmLeadMinutes", 15)
        assertEquals(listOf(ReminderRule(ReminderType.NOTIFICATION, 15)),
            CalendarEvent.fromJsonObject(old).activeReminders())
    }

    @Test
    fun deadlineRulesRoundTripAndLegacyRuleMigrates() {
        val rules = listOf(ReminderRule(ReminderType.ALARM, 60), ReminderRule(ReminderType.NOTIFICATION, 0))
        val config = DeadlineReminderConfig("Finish", "2026-12-16", reminderEnabled = true, reminders = rules)
        assertEquals(rules, DeadlineReminderConfig.fromJsonObject(config.toJsonObject()).activeReminders())

        val old = JSONObject().put("taskKey", "Old").put("executionDate", "2026-12-16")
            .put("reminderEnabled", true).put("reminderType", "ALARM").put("leadMinutes", 30)
        assertEquals(listOf(ReminderRule(ReminderType.ALARM, 30)),
            DeadlineReminderConfig.fromJsonObject(old).activeReminders())
    }
}
