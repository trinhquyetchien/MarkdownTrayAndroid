package com.trinhquyetchien.markdowntray.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class MultiReminderTest {
    @Test
    fun calendarRulesRoundTripAndLegacyRuleMigrates() {
        val alarmEvent = CalendarEvent(
            "event", "Review", start = "2026-12-16T10:00", end = "2026-12-16T11:00",
            alarmEnabled = true, alarmLeadMinutes = 90, reminderType = ReminderType.ALARM
        )
        val parsedAlarm = CalendarEvent.fromJsonObject(alarmEvent.toJsonObject())
        assertEquals("ALARM", parsedAlarm.resolvedReminderMode())
        assertEquals(listOf(ReminderRule(ReminderType.ALARM, 60)), parsedAlarm.activeReminders())

        val old = JSONObject().put("id", "old").put("title", "Old")
            .put("start", "2026-12-16T10:00").put("end", "2026-12-16T11:00")
            .put("alarmEnabled", true).put("reminderType", "NOTIFICATION").put("notificationCount", 3)
        val parsedNotif = CalendarEvent.fromJsonObject(old)
        assertEquals("NOTIFICATION", parsedNotif.resolvedReminderMode())
        assertEquals(3, parsedNotif.notificationCount)
        assertEquals(listOf(ReminderRule(ReminderType.NOTIFICATION, 0)), parsedNotif.activeReminders())

        val none = JSONObject().put("id", "none").put("title", "None")
            .put("start", "2026-12-16T10:00").put("end", "2026-12-16T11:00")
            .put("reminderType", "NONE")
        assertEquals("NONE", CalendarEvent.fromJsonObject(none).resolvedReminderMode())
        assertEquals(emptyList<ReminderRule>(), CalendarEvent.fromJsonObject(none).activeReminders())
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
