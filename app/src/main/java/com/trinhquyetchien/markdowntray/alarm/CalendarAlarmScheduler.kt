package com.trinhquyetchien.markdowntray.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.trinhquyetchien.markdowntray.R
import android.os.Build
import com.trinhquyetchien.markdowntray.data.DeadlineReminderConfig
import com.trinhquyetchien.markdowntray.data.CalendarEvent
import com.trinhquyetchien.markdowntray.data.CalendarRepository
import com.trinhquyetchien.markdowntray.data.CalendarUtils
import com.trinhquyetchien.markdowntray.data.DailyTaskCalendarRepository
import com.trinhquyetchien.markdowntray.data.MarkdownNode
import com.trinhquyetchien.markdowntray.data.MarkdownParser
import com.trinhquyetchien.markdowntray.data.ReminderType
import com.trinhquyetchien.markdowntray.data.StandaloneAlarm
import com.trinhquyetchien.markdowntray.data.StorageManager
import java.text.SimpleDateFormat
import java.io.File
import java.util.Calendar
import java.util.Locale
import org.json.JSONArray

object CalendarAlarmScheduler {
    const val CHANNEL_ID = "full_alarm_channel"
    const val NOTIFICATION_CHANNEL_ID = "deadline_notification_channel"
    private const val LOOKAHEAD_DAYS = 366
    private const val ALARM_PREFS = "markdowntray_scheduled_alarms"
    private const val REQUEST_CODES_KEY = "request_codes"
    private const val SNOOZE_PREFIX = "snooze_"

    fun snoozeUntil(context: Context, sourceKey: String): Long =
        context.getSharedPreferences(ALARM_PREFS, Context.MODE_PRIVATE)
            .getLong(SNOOZE_PREFIX + sourceKey, 0L)

    fun setSnoozeUntil(context: Context, sourceKey: String, triggerMs: Long) {
        context.getSharedPreferences(ALARM_PREFS, Context.MODE_PRIVATE)
            .edit().putLong(SNOOZE_PREFIX + sourceKey, triggerMs).apply()
    }

    fun clearSnooze(context: Context, sourceKey: String?) {
        if (sourceKey == null) return
        context.getSharedPreferences(ALARM_PREFS, Context.MODE_PRIVATE)
            .edit().remove(SNOOZE_PREFIX + sourceKey).apply()
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()

            val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val alarmChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.alarm_channel_description)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 1000, 500, 1000, 500, 1000)
                setSound(alarmSoundUri, audioAttributes)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }

            val notifSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val notifAudioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()
            val notifChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                enableVibration(true)
                setSound(notifSoundUri, notifAudioAttributes)
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(alarmChannel)
            manager.createNotificationChannel(notifChannel)
        }
    }

    fun scheduleUpcomingAlarms(context: Context, storageManager: StorageManager) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // The source files may already have removed an alarm. Keep the previously
        // scheduled IDs independently so deleted alarms can still be cancelled.
        val previousCodes = context.getSharedPreferences(ALARM_PREFS, Context.MODE_PRIVATE)
            .getStringSet(REQUEST_CODES_KEY, emptySet()).orEmpty()
        previousCodes.mapNotNull(String::toIntOrNull).forEach { cancelAlarm(context, alarmManager, it) }
        // Reconcile the alarms that belong to the current files before adding the
        // next occurrences. This prevents a disabled alarm from firing with an
        // old PendingIntent after the user edits it.
        cancelKnownAlarms(context, alarmManager, storageManager)
        scheduleCalendarAlarms(context, alarmManager, storageManager)
        scheduleStandaloneAlarms(context, alarmManager, storageManager)
        scheduleDeadlineReminders(context, alarmManager, storageManager)
        scheduleDailyTaskReminders(context, alarmManager, storageManager)
    }

    private fun cancelKnownAlarms(
        context: Context,
        alarmManager: AlarmManager,
        storageManager: StorageManager
    ) {
        CalendarRepositoryIds.readCalendarIds(storageManager.getCalendarFile()).forEach { id ->
            cancelAlarm(context, alarmManager, requestCodeForCalendar(id))
        }
        storageManager.loadStandaloneAlarms().forEach { alarm ->
            cancelAlarm(context, alarmManager, requestCodeForStandalone(alarm.id))
        }
        storageManager.loadDeadlineReminders().forEach { cfg ->
            cancelAlarm(context, alarmManager, requestCodeForDeadline(cfg.taskKey))
        }
    }

    private fun scheduleCalendarAlarms(context: Context, alarmManager: AlarmManager, storageManager: StorageManager) {
        val file = storageManager.getCalendarFile()
        if (!file.exists()) return

        val now = Calendar.getInstance()

        try {
            val content = file.readText(Charsets.UTF_8).trim()
            if (content.isEmpty()) return
            val array = JSONArray(content)

            for (i in 0 until array.length()) {
                val ev = array.optJSONObject(i) ?: continue
                val evStart = ev.optString("start")
                if (evStart.length < 16) continue

                val calendarEvent = CalendarEvent.fromJsonObject(ev)
                val mode = calendarEvent.resolvedReminderMode()
                if (mode == "NONE") continue
                val title = ev.optString("title", context.getString(R.string.calendar_default_title))
                val note = ev.optString("note", "")
                if (mode == "ALARM") {
                    val lead = calendarEvent.activeReminders().firstOrNull()?.leadMinutes?.coerceIn(0, 60)
                        ?: calendarEvent.alarmLeadMinutes.coerceIn(0, 60)
                    val sourceKey = "calendar:${calendarEvent.id}|ALARM:$lead"
                    val snoozedMs = snoozeUntil(context, sourceKey).takeIf { it > now.timeInMillis }
                    val targetMs = snoozedMs ?: findNextCalendarAlarm(ev, now, lead)?.timeInMillis ?: continue
                    val leadText = if (lead > 0)
                        context.getString(R.string.calendar_lead_suffix, lead) else ""
                    setAlarm(
                        context, alarmManager, targetMs, requestCodeForCalendar(sourceKey),
                        context.getString(R.string.alarm_calendar_prefix, title, leadText), note,
                        sourceKey = sourceKey,
                        sourceRepeating = calendarEvent.repeatDays.isNotEmpty(),
                        reminderType = ReminderType.ALARM,
                        isSnooze = snoozedMs != null
                    )
                } else {
                    val count = calendarEvent.notificationCount.coerceIn(1, 20)
                    val sourceKey = "calendar:${calendarEvent.id}|NOTIFICATION:0"
                    val targetMs = findNextCalendarAlarm(ev, now, 0)?.timeInMillis ?: continue
                    for (occ in 0 until count) {
                        val occKey = if (occ == 0) sourceKey else "$sourceKey#$occ"
                        val occMs = targetMs + occ * 10_000L
                        if (occMs <= now.timeInMillis) continue
                        setAlarm(
                            context, alarmManager, occMs, requestCodeForCalendar(occKey),
                            context.getString(R.string.alarm_calendar_prefix, title, ""), note,
                            sourceKey = sourceKey,
                            sourceRepeating = calendarEvent.repeatDays.isNotEmpty(),
                            reminderType = ReminderType.NOTIFICATION,
                            isSnooze = false
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun findNextCalendarAlarm(event: org.json.JSONObject, now: Calendar, leadMinutes: Int): Calendar? {
        val start = event.optString("start")
        if (start.length < 16) return null

        val anchorDate = start.substring(0, 10)
        val timeParts = start.substring(11, 16).split(":")
        val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = timeParts.getOrNull(1)?.toIntOrNull() ?: return null
        val calendarEvent = CalendarEvent.fromJsonObject(event)

        if (calendarEvent.repeatDays.isEmpty()) {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(anchorDate) ?: return null
            return Calendar.getInstance().apply {
                time = date
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, -leadMinutes)
            }.takeIf { it.timeInMillis > now.timeInMillis }
        }

        for (offset in 0..LOOKAHEAD_DAYS) {
            val candidate = now.clone() as Calendar
            candidate.add(Calendar.DAY_OF_YEAR, offset)
            val candidateDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(candidate.time)
            if (calendarEvent.untilDate != null && candidateDate >= calendarEvent.untilDate) break
            if (!CalendarUtils.occursOnDate(calendarEvent, candidateDate, candidate.get(Calendar.DAY_OF_WEEK) - 1)) continue

            candidate.set(Calendar.HOUR_OF_DAY, hour)
            candidate.set(Calendar.MINUTE, minute)
            candidate.set(Calendar.SECOND, 0)
            candidate.set(Calendar.MILLISECOND, 0)
            candidate.add(Calendar.MINUTE, -leadMinutes)
            if (candidate.timeInMillis > now.timeInMillis) return candidate
        }
        return null
    }

    data class ReminderSchedulePlan(
        val firstTriggerMs: Long,
        val initialAttempt: Int,
        val totalAttempts: Int
    )

    fun computeSchedulePlan(
        dueTimeMs: Long,
        nowMs: Long,
        leadMinutes: Int,
        intervalMinutes: Int,
        repeatCount: Int,
        untilDue: Boolean
    ): ReminderSchedulePlan? {
        val safeLead = leadMinutes.coerceAtLeast(0)
        val safeInterval = intervalMinutes.coerceAtLeast(0)
        val totalAttempts = when {
            untilDue && safeLead > 0 && safeInterval > 0 -> (safeLead / safeInterval) + 1
            safeInterval > 0 -> repeatCount.coerceAtLeast(1)
            else -> 1
        }
        var triggerMs = dueTimeMs - safeLead * 60_000L
        var attempt = 1
        if (safeInterval > 0 && totalAttempts > 1) {
            val stepMs = safeInterval * 60_000L
            while (triggerMs <= nowMs && attempt < totalAttempts) {
                triggerMs += stepMs
                attempt++
            }
        }
        return if (triggerMs > nowMs) {
            ReminderSchedulePlan(triggerMs, attempt, totalAttempts)
        } else {
            null
        }
    }

    private fun scheduleStandaloneAlarms(context: Context, alarmManager: AlarmManager, storageManager: StorageManager) {
        val standaloneAlarms = storageManager.loadStandaloneAlarms()
        val now = Calendar.getInstance()
        val nowMs = now.timeInMillis

        for (alarm in standaloneAlarms) {
            val sourceKey = "standalone:${alarm.id}"
            if (!alarm.isEnabled) {
                clearSnooze(context, sourceKey)
                continue
            }

            // Determine next trigger time
            val snoozedMs = snoozeUntil(context, sourceKey).takeIf { it > nowMs }
            val plan = if (snoozedMs != null) ReminderSchedulePlan(snoozedMs, 1, 1) else {
                val nextCal = getNextAlarmCalendar(alarm, now)
                computeSchedulePlan(
                    dueTimeMs = nextCal.timeInMillis,
                    nowMs = nowMs,
                    leadMinutes = alarm.leadMinutes,
                    intervalMinutes = alarm.reminderIntervalMinutes,
                    repeatCount = alarm.reminderCount,
                    untilDue = alarm.untilDue
                )
            } ?: continue

            val title = if (alarm.title.isNotBlank()) alarm.title else context.getString(R.string.alarm_default_title)
            val requestCode = requestCodeForStandalone(alarm.id)
            val timeStr = String.format(Locale.getDefault(), "%02d:%02d", alarm.hour, alarm.minute)
            val leadStr = if (alarm.leadMinutes > 0)
                context.getString(R.string.alarm_lead_suffix, alarm.leadMinutes) else ""
            val note = if (alarm.note.isNotBlank()) "$timeStr$leadStr · ${alarm.note}" else "$timeStr$leadStr"

            setAlarm(
                context,
                alarmManager,
                plan.firstTriggerMs,
                requestCode,
                title,
                note,
                standaloneId = alarm.id,
                standaloneRepeating = alarm.repeatDays.isNotEmpty(),
                sourceKey = sourceKey,
                sourceRepeating = alarm.repeatDays.isNotEmpty(),
                isSnooze = snoozedMs != null,
                reminderType = alarm.reminderType,
                intervalMinutes = alarm.reminderIntervalMinutes,
                repeatCount = plan.totalAttempts,
                attempt = plan.initialAttempt
            )
        }
    }

    private fun scheduleDeadlineReminders(context: Context, alarmManager: AlarmManager, storageManager: StorageManager) {
        val configs = storageManager.loadDeadlineReminders()
        if (configs.isEmpty()) return

        val deadlineFile = storageManager.getDeadlineFile()
        val uncheckedTasks = if (deadlineFile.exists()) {
            MarkdownParser.parse(storageManager.readText(deadlineFile))
                .filterIsInstance<MarkdownNode.Task>()
                .filter { !it.isChecked }
                .map { DeadlineReminderConfig.normalizeKey(it.text) }
                .toSet()
        } else {
            emptySet()
        }

        val nowMs = System.currentTimeMillis()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        for (cfg in configs) {
            val sourceKey = "deadline:${cfg.taskKey}"
            if (!cfg.reminderEnabled || cfg.taskKey !in uncheckedTasks) {
                clearSnooze(context, sourceKey)
                continue
            }
            val parsedDate = try {
                dateFormat.parse(cfg.executionDate)
            } catch (_: Exception) {
                null
            } ?: continue

            val targetCal = Calendar.getInstance().apply {
                time = parsedDate
                set(Calendar.HOUR_OF_DAY, cfg.executionHour)
                set(Calendar.MINUTE, cfg.executionMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val timeLabel = String.format(
                Locale.getDefault(),
                "%02d:%02d %s",
                cfg.executionHour,
                cfg.executionMinute,
                cfg.executionDate
            )
            for (rule in cfg.activeReminders()) {
                val ruleKey = "$sourceKey|${rule.type.name}:${rule.leadMinutes}"
                val snoozedMs = snoozeUntil(context, ruleKey).takeIf { it > nowMs }
                val interval = if (cfg.reminders.size <= 1) cfg.reminderIntervalMinutes else 0
                val plan = if (snoozedMs != null) ReminderSchedulePlan(snoozedMs, 1, 1) else
                    computeSchedulePlan(targetCal.timeInMillis, nowMs, rule.leadMinutes,
                        interval, cfg.reminderCount, cfg.untilDue && interval > 0) ?: continue
                setAlarm(
                    context, alarmManager, plan.firstTriggerMs,
                    requestCodeForDeadline(ruleKey),
                    context.getString(R.string.alarm_deadline_prefix, cfg.taskKey),
                    context.getString(R.string.alarm_deadline_time_note, timeLabel),
                    sourceKey = ruleKey,
                    isSnooze = snoozedMs != null,
                    reminderType = rule.type,
                    intervalMinutes = interval,
                    repeatCount = plan.totalAttempts,
                    attempt = plan.initialAttempt
                )
            }
        }
    }

    private fun scheduleDailyTaskReminders(context: Context, alarmManager: AlarmManager, storageManager: StorageManager) {
        val now = System.currentTimeMillis()
        val dir = File(storageManager.dailyNotesDir)
        for (config in storageManager.loadDailyTaskReminders()) {
            val event = DailyTaskCalendarRepository.load(dir, config.date)
                .firstOrNull { it.start.startsWith(config.date) && it.title == config.title && !it.completed }
                ?: continue
            val due = runCatching {
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(event.start)?.time
            }.getOrNull() ?: continue
            for (rule in config.rules) {
                val sourceKey = "daily:${config.date}:${config.title}|${rule.type.name}:${rule.leadMinutes}"
                val snoozed = snoozeUntil(context, sourceKey).takeIf { it > now }
                val trigger = snoozed ?: due - rule.leadMinutes * 60_000L
                if (trigger <= now) continue
                setAlarm(context, alarmManager, trigger, (sourceKey.hashCode() and 0x7FFFFFFF),
                    "[Task] ${config.title}", "${config.date} ${event.start.drop(11).take(5)}",
                    sourceKey = sourceKey, reminderType = rule.type, isSnooze = snoozed != null)
            }
        }
    }

    /** Recheck mutable source data when an AlarmManager broadcast actually arrives. */
    fun isSourceEligible(storageManager: StorageManager, sourceKey: String?): Boolean {
        if (sourceKey == null) return true // PendingIntents from older app versions.
        return when {
            sourceKey.startsWith("calendar:") -> {
                val events = CalendarRepository.loadEventsOrNull(storageManager.getCalendarFile())
                val id = sourceKey.removePrefix("calendar:").substringBefore('|')
                events?.any { it.id == id && it.resolvedReminderMode() != "NONE" } == true
            }
            sourceKey.startsWith("standalone:") -> {
                storageManager.loadStandaloneAlarms().any {
                    it.id == sourceKey.removePrefix("standalone:") && it.isEnabled
                }
            }
            sourceKey.startsWith("deadline:") -> {
                val taskKey = sourceKey.removePrefix("deadline:").substringBefore('|')
                val configEnabled = storageManager.loadDeadlineReminders().any {
                    it.taskKey == taskKey && it.reminderEnabled
                }
                val file = storageManager.getDeadlineFile()
                configEnabled && file.exists() && MarkdownParser.parse(storageManager.readText(file))
                    .filterIsInstance<MarkdownNode.Task>()
                    .any { !it.isChecked && DeadlineReminderConfig.normalizeKey(it.text) == taskKey }
            }
            sourceKey.startsWith("daily:") -> {
                val key = sourceKey.removePrefix("daily:").substringBefore('|')
                val date = key.take(10)
                val title = key.drop(11)
                storageManager.loadDailyTaskReminders().any { it.date == date && it.title == title && it.rules.isNotEmpty() } &&
                    DailyTaskCalendarRepository.load(File(storageManager.dailyNotesDir), date)
                        .any { it.start.startsWith(date) && it.title == title && !it.completed }
            }
            else -> false
        }
    }

    private fun getNextAlarmCalendar(alarm: StandaloneAlarm, now: Calendar): Calendar {
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (alarm.repeatDays.isEmpty()) {
            // A one-off alarm has no date field, so a time that has already
            // passed today is interpreted as tomorrow.
            if (target.timeInMillis <= now.timeInMillis) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target
        }

        // Repeating days
        for (i in 0..7) {
            val checkCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, i)
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val weekday = (checkCal.get(Calendar.DAY_OF_WEEK) - 1)
            if (alarm.repeatDays.contains(weekday) && checkCal.timeInMillis > now.timeInMillis) {
                return checkCal
            }
        }

        return target
    }

    fun setAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMs: Long,
        requestCode: Int,
        title: String,
        note: String,
        standaloneId: String? = null,
        standaloneRepeating: Boolean = false,
        reminderType: ReminderType = ReminderType.ALARM,
        intervalMinutes: Int = 0,
        repeatCount: Int = 1,
        attempt: Int = 1,
        sourceKey: String? = null,
        sourceRepeating: Boolean = false,
        isSnooze: Boolean = false
    ) {
        val intent = Intent(context, CalendarAlarmReceiver::class.java).apply {
            putExtra(CalendarAlarmReceiver.EXTRA_TITLE, title)
            putExtra(CalendarAlarmReceiver.EXTRA_NOTE, note)
            putExtra(CalendarAlarmReceiver.EXTRA_ID, requestCode)
            standaloneId?.let { putExtra(CalendarAlarmReceiver.EXTRA_STANDALONE_ID, it) }
            putExtra(CalendarAlarmReceiver.EXTRA_STANDALONE_REPEATING, standaloneRepeating)
            putExtra(CalendarAlarmReceiver.EXTRA_REMINDER_TYPE, reminderType.name)
            putExtra(CalendarAlarmReceiver.EXTRA_INTERVAL_MINUTES, intervalMinutes)
            putExtra(CalendarAlarmReceiver.EXTRA_REPEAT_COUNT, repeatCount)
            putExtra(CalendarAlarmReceiver.EXTRA_ATTEMPT, attempt)
            sourceKey?.let { putExtra(CalendarAlarmReceiver.EXTRA_SOURCE_KEY, it) }
            putExtra(CalendarAlarmReceiver.EXTRA_SOURCE_REPEATING, sourceRepeating)
            putExtra(CalendarAlarmReceiver.EXTRA_IS_SNOOZE, isSnooze)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMs,
                        pendingIntent
                    )
                } else {
                    alarmManager.setWindow(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMs,
                        60_000L,
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
            }
            val prefs = context.getSharedPreferences(ALARM_PREFS, Context.MODE_PRIVATE)
            prefs.edit().putStringSet(
                REQUEST_CODES_KEY,
                prefs.getStringSet(REQUEST_CODES_KEY, emptySet()).orEmpty() + requestCode.toString()
            ).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelAlarm(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelAlarm(context, alarmManager, requestCode)
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, CalendarAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        val prefs = context.getSharedPreferences(ALARM_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(
            REQUEST_CODES_KEY,
            prefs.getStringSet(REQUEST_CODES_KEY, emptySet()).orEmpty() - requestCode.toString()
        ).apply()
    }

    private fun requestCodeForCalendar(id: String): Int = (id.hashCode() and 0x7FFFFFFF)

    private fun requestCodeForStandalone(id: String): Int = (("standalone_$id").hashCode() and 0x7FFFFFFF)

    private fun requestCodeForDeadline(taskKey: String): Int = (("deadline_$taskKey").hashCode() and 0x7FFFFFFF)

    private object CalendarRepositoryIds {
        fun readCalendarIds(file: java.io.File): List<String> {
            return try {
                if (!file.exists()) return emptyList()
                val array = JSONArray(file.readText(Charsets.UTF_8).trim())
                buildList {
                    for (index in 0 until array.length()) {
                        array.optJSONObject(index)?.optString("id")?.takeIf { it.isNotEmpty() }?.let(::add)
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
