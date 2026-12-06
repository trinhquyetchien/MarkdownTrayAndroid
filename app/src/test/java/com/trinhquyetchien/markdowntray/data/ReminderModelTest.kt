package com.trinhquyetchien.markdowntray.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderModelTest {

    @Test
    fun standaloneAlarmSerializesReminderFields() {
        val original = StandaloneAlarm(
            id = "alarm-1",
            title = "Morning Standup",
            note = "Prepare sprint demo",
            hour = 8,
            minute = 30,
            repeatDays = listOf(1, 3, 5),
            isEnabled = true,
            reminderType = ReminderType.NOTIFICATION,
            reminderIntervalMinutes = 10,
            reminderCount = 3
        )

        val restored = StandaloneAlarm.fromJsonObject(original.toJsonObject())
        assertEquals(original, restored)
    }

    @Test
    fun standaloneAlarmDefaultsToAlarmSingleAttempt() {
        val obj = org.json.JSONObject().apply {
            put("id", "alarm-legacy")
            put("hour", 7)
            put("minute", 0)
        }

        val restored = StandaloneAlarm.fromJsonObject(obj)
        assertEquals(ReminderType.ALARM, restored.reminderType)
        assertEquals(0, restored.reminderIntervalMinutes)
        assertEquals(1, restored.reminderCount)
        assertTrue(restored.isEnabled)
    }

    @Test
    fun deadlineReminderConfigRoundTrips() {
        val config = DeadlineReminderConfig(
            taskKey = "Submit quarterly report",
            executionDate = "2026-12-08",
            executionHour = 14,
            executionMinute = 45,
            durationMinutes = 60,
            reminderEnabled = true,
            reminderType = ReminderType.ALARM,
            reminderIntervalMinutes = 15,
            reminderCount = 5
        )

        val restored = DeadlineReminderConfig.fromJsonObject(config.toJsonObject())
        assertEquals(config, restored)
    }

    @Test
    fun deadlineReminderDefaultsAreSafe() {
        val obj = org.json.JSONObject().apply {
            put("taskKey", "Simple task")
            put("executionDate", "2026-12-08")
        }

        val restored = DeadlineReminderConfig.fromJsonObject(obj)
        assertFalse(restored.reminderEnabled)
        assertEquals(ReminderType.NOTIFICATION, restored.reminderType)
        assertEquals(0, restored.reminderIntervalMinutes)
        assertEquals(1, restored.reminderCount)
    }
}
