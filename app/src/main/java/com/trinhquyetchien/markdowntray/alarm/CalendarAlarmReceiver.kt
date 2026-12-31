package com.trinhquyetchien.markdowntray.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.trinhquyetchien.markdowntray.data.ReminderType
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.MainActivity
import com.trinhquyetchien.markdowntray.R

class CalendarAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action

        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        ) {
            val storageManager = StorageManager(context)
            CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
            return
        }

        val notificationId = intent.getIntExtra(EXTRA_ID, (System.currentTimeMillis() % 100000).toInt())
        val title = intent.getStringExtra(EXTRA_TITLE) ?: context.getString(R.string.alarm_default_title)
        val note = intent.getStringExtra(EXTRA_NOTE) ?: ""
        val sourceKey = intent.getStringExtra(EXTRA_SOURCE_KEY)
        val sourceRepeating = intent.getBooleanExtra(EXTRA_SOURCE_REPEATING, false)
        val storageManager = StorageManager(context)

        if (action == ACTION_DISMISS) {
            AlarmSoundService.stop(context)
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(notificationId)
            CalendarAlarmScheduler.cancelAlarm(context, notificationId)
            CalendarAlarmScheduler.clearSnooze(context, sourceKey)
            if (!sourceRepeating) {
                intent.getStringExtra(EXTRA_STANDALONE_ID)?.let {
                    storageManager.setStandaloneAlarmEnabled(it, false)
                }
            }
            CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
            if (!sourceRepeating) CalendarAlarmScheduler.cancelAlarm(context, notificationId)
            context.sendBroadcast(Intent(ACTION_ALARM_HANDLED).setPackage(context.packageName).putExtra(EXTRA_ID, notificationId))
            return
        }

        if (action == ACTION_SNOOZE) {
            AlarmSoundService.stop(context)
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(notificationId)
            context.sendBroadcast(Intent(ACTION_ALARM_HANDLED).setPackage(context.packageName).putExtra(EXTRA_ID, notificationId))

            val snoozeMs = System.currentTimeMillis() + 5 * 60 * 1000L
            if (sourceKey != null) {
                if (sourceKey.startsWith("standalone:")) {
                    val standaloneId = sourceKey.removePrefix("standalone:")
                    if (storageManager.loadStandaloneAlarms().none { it.id == standaloneId }) return
                    // A one-off alarm was disabled when it rang. Re-enable only
                    // while its explicit snooze is pending.
                    storageManager.setStandaloneAlarmEnabled(standaloneId, true)
                }
                if (!CalendarAlarmScheduler.isSourceEligible(storageManager, sourceKey)) return
                CalendarAlarmScheduler.setSnoozeUntil(context, sourceKey, snoozeMs)
                CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
                return
            }

            // Compatibility with notifications scheduled by older app versions.
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            if (alarmManager != null) {
                CalendarAlarmScheduler.setAlarm(
                    context,
                    alarmManager,
                    snoozeMs,
                    notificationId,
                    title,
                    context.getString(R.string.alarm_snooze_suffix, note),
                    reminderType = ReminderType.fromString(intent.getStringExtra(EXTRA_REMINDER_TYPE)),
                    sourceKey = sourceKey,
                    sourceRepeating = sourceRepeating
                )
            }
            return
        }

        val reminderType = ReminderType.fromString(intent.getStringExtra(EXTRA_REMINDER_TYPE))
        val intervalMinutes = intent.getIntExtra(EXTRA_INTERVAL_MINUTES, 0)
        val repeatCount = intent.getIntExtra(EXTRA_REPEAT_COUNT, 1).coerceAtLeast(1)
        val attempt = intent.getIntExtra(EXTRA_ATTEMPT, 1).coerceAtLeast(1)

        if (!CalendarAlarmScheduler.isSourceEligible(storageManager, sourceKey)) {
            CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
            return
        }
        if (intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)) {
            CalendarAlarmScheduler.clearSnooze(context, sourceKey)
        }

        if (reminderType == ReminderType.ALARM) {
            // Trigger Alarm: Start Alarm sound & vibration service
            AlarmSoundService.start(context)
        }

        val standaloneId = intent.getStringExtra(EXTRA_STANDALONE_ID)
        val standaloneRepeating = intent.getBooleanExtra(EXTRA_STANDALONE_REPEATING, false)
        if (standaloneId != null && !standaloneRepeating && attempt >= repeatCount) {
            // One-off alarms are disabled after their final attempt rings so reopening
            // the app does not unexpectedly schedule them again for tomorrow.
            storageManager.setStandaloneAlarmEnabled(standaloneId, false)
        }
        // Queue the next occurrence for repeating calendar/standalone alarms.
        if (sourceRepeating || standaloneRepeating) {
            CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
        }

        // Queue follow-up reminder if more attempts remain
        if (attempt < repeatCount && intervalMinutes > 0) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            if (alarmManager != null) {
                val nextTriggerMs = System.currentTimeMillis() + intervalMinutes * 60_000L
                CalendarAlarmScheduler.setAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    triggerAtMs = nextTriggerMs,
                    requestCode = notificationId,
                    title = title,
                    note = note,
                    standaloneId = standaloneId,
                    standaloneRepeating = standaloneRepeating,
                    reminderType = reminderType,
                    intervalMinutes = intervalMinutes,
                    repeatCount = repeatCount,
                    attempt = attempt + 1,
                    sourceKey = sourceKey,
                    sourceRepeating = sourceRepeating
                )
            }
        }

        // Make sure the notification channels are ready
        CalendarAlarmScheduler.createNotificationChannel(context)

        val attemptSuffix = if (repeatCount > 1)
            context.getString(R.string.alarm_attempt_suffix, attempt, repeatCount) else ""
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (reminderType == ReminderType.NOTIFICATION) {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CalendarAlarmScheduler.NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(context.getString(R.string.alarm_notification_title, title, attemptSuffix))
                .setContentText(note.ifEmpty { context.getString(R.string.alarm_fallback_notification) })
                .setStyle(NotificationCompat.BigTextStyle().bigText(note.ifEmpty { context.getString(R.string.alarm_fallback_notification) }))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(openAppPendingIntent)
                .build()
            notificationManager.notify(notificationId, notification)
            return
        }

        // Intent for Dismiss button
        val dismissIntent = Intent(context, CalendarAlarmReceiver::class.java).apply {
            this.action = ACTION_DISMISS
            data = Uri.parse("markdowntray://alarm/$notificationId/dismiss")
            putExtra(EXTRA_ID, notificationId)
            sourceKey?.let { putExtra(EXTRA_SOURCE_KEY, it) }
            putExtra(EXTRA_SOURCE_REPEATING, sourceRepeating)
            standaloneId?.let { putExtra(EXTRA_STANDALONE_ID, it) }
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 1,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Intent for Snooze 5m button
        val snoozeIntent = Intent(context, CalendarAlarmReceiver::class.java).apply {
            this.action = ACTION_SNOOZE
            data = Uri.parse("markdowntray://alarm/$notificationId/snooze")
            putExtra(EXTRA_ID, notificationId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTE, note)
            sourceKey?.let { putExtra(EXTRA_SOURCE_KEY, it) }
            putExtra(EXTRA_SOURCE_REPEATING, sourceRepeating)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmScreenIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_ID, notificationId)
            putExtra(EXTRA_TITLE, title + attemptSuffix)
            putExtra(EXTRA_NOTE, note)
            putExtra(AlarmActivity.EXTRA_DISMISS_INTENT, dismissPendingIntent)
            putExtra(AlarmActivity.EXTRA_SNOOZE_INTENT, snoozePendingIntent)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            alarmScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CalendarAlarmScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.alarm_fullscreen_title, title, attemptSuffix))
            .setContentText(note.ifEmpty { context.getString(R.string.alarm_fallback_ring) })
            .setStyle(NotificationCompat.BigTextStyle().bigText(note.ifEmpty { context.getString(R.string.alarm_fallback_ring) }))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(false)
            .setOngoing(true)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true) // Heads-up / Full-screen when screen off
            .addAction(0, context.getString(R.string.alarm_action_dismiss), dismissPendingIntent)
            .addAction(0, context.getString(R.string.alarm_action_snooze), snoozePendingIntent)
            .build()

        notificationManager.notify(notificationId, notification)
    }

    companion object {
        const val ACTION_DISMISS = "com.trinhquyetchien.markdowntray.ACTION_DISMISS_ALARM"
        const val ACTION_SNOOZE = "com.trinhquyetchien.markdowntray.ACTION_SNOOZE_ALARM"
        const val ACTION_ALARM_HANDLED = "com.trinhquyetchien.markdowntray.ACTION_ALARM_HANDLED"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_NOTE = "extra_note"
        const val EXTRA_ID = "extra_id"
        const val EXTRA_STANDALONE_ID = "extra_standalone_id"
        const val EXTRA_STANDALONE_REPEATING = "extra_standalone_repeating"
        const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
        const val EXTRA_INTERVAL_MINUTES = "extra_interval_minutes"
        const val EXTRA_REPEAT_COUNT = "extra_repeat_count"
        const val EXTRA_ATTEMPT = "extra_attempt"
        const val EXTRA_SOURCE_KEY = "extra_source_key"
        const val EXTRA_SOURCE_REPEATING = "extra_source_repeating"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    }
}
