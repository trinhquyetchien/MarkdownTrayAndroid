package com.trinhquyetchien.markdowntray.data

import com.trinhquyetchien.markdowntray.alarm.CalendarAlarmScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
            leadMinutes = 20,
            reminderIntervalMinutes = 5,
            reminderCount = 3,
            untilDue = true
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
        assertEquals(0, restored.leadMinutes)
        assertEquals(0, restored.reminderIntervalMinutes)
        assertEquals(1, restored.reminderCount)
        assertFalse(restored.untilDue)
        assertTrue(restored.isEnabled)
    }

    @Test
    fun deadlineReminderConfigRoundTrips() {
        val config = DeadlineReminderConfig(
            taskKey = "Submit quarterly report",
            executionDate = "2026-12-08",
            executionHour = 14,
            executionMinute = 45,
            reminderEnabled = true,
            reminderType = ReminderType.NOTIFICATION,
            leadMinutes = 60,
            reminderIntervalMinutes = 15,
            reminderCount = 5,
            untilDue = true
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
        assertEquals(0, restored.leadMinutes)
        assertEquals(0, restored.reminderIntervalMinutes)
        assertEquals(1, restored.reminderCount)
        assertFalse(restored.untilDue)
    }

    @Test
    fun computeSchedulePlanSupportsUntilDueAndFastForward() {
        val dueMs = 1_000_000_000L
        // Lead 60m, every 15m -> 5 attempts: -60m, -45m, -30m, -15m, 0m
        val planFromStart = CalendarAlarmScheduler.computeSchedulePlan(
            dueTimeMs = dueMs,
            nowMs = dueMs - 90 * 60_000L,
            leadMinutes = 60,
            intervalMinutes = 15,
            repeatCount = 1,
            untilDue = true
        )
        assertNotNull(planFromStart)
        assertEquals(dueMs - 60 * 60_000L, planFromStart!!.firstTriggerMs)
        assertEquals(1, planFromStart.initialAttempt)
        assertEquals(5, planFromStart.totalAttempts)

        // If now is 20m before due, -60m, -45m, -30m passed -> fast-forwards to -15m (attempt 4)
        val planMidway = CalendarAlarmScheduler.computeSchedulePlan(
            dueTimeMs = dueMs,
            nowMs = dueMs - 20 * 60_000L,
            leadMinutes = 60,
            intervalMinutes = 15,
            repeatCount = 1,
            untilDue = true
        )
        assertNotNull(planMidway)
        assertEquals(dueMs - 15 * 60_000L, planMidway!!.firstTriggerMs)
        assertEquals(4, planMidway.initialAttempt)
        assertEquals(5, planMidway.totalAttempts)

        // Past due -> null
        val planPast = CalendarAlarmScheduler.computeSchedulePlan(
            dueTimeMs = dueMs,
            nowMs = dueMs + 1_000L,
            leadMinutes = 60,
            intervalMinutes = 15,
            repeatCount = 1,
            untilDue = true
        )
        assertNull(planPast)
    }

    @Test
    fun intervalReminderStopsAtOrBeforeDueTime() {
        val dueMs = 1_000_000_000L
        val plan = CalendarAlarmScheduler.computeSchedulePlan(
            dueTimeMs = dueMs,
            nowMs = dueMs - 40 * 60_000L,
            leadMinutes = 30,
            intervalMinutes = 10,
            repeatCount = 99, // Legacy count must not extend the due-time boundary.
            untilDue = true
        )!!
        assertEquals(4, plan.totalAttempts)
        val finalTrigger = plan.firstTriggerMs + (plan.totalAttempts - 1) * 10 * 60_000L
        assertEquals(dueMs, finalTrigger)

        val sparsePlan = CalendarAlarmScheduler.computeSchedulePlan(
            dueTimeMs = dueMs,
            nowMs = dueMs - 40 * 60_000L,
            leadMinutes = 25,
            intervalMinutes = 10,
            repeatCount = 99,
            untilDue = true
        )!!
        assertEquals(3, sparsePlan.totalAttempts)
        assertEquals(dueMs - 5 * 60_000L,
            sparsePlan.firstTriggerMs + (sparsePlan.totalAttempts - 1) * 10 * 60_000L)
    }
}
