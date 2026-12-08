package com.trinhquyetchien.markdowntray.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews
import com.trinhquyetchien.markdowntray.MainActivity
import com.trinhquyetchien.markdowntray.R
import com.trinhquyetchien.markdowntray.alarm.CalendarAlarmScheduler
import com.trinhquyetchien.markdowntray.data.CalendarRepository
import com.trinhquyetchien.markdowntray.data.CalendarUtils
import com.trinhquyetchien.markdowntray.data.MarkdownParser
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.data.ThemeMode

internal enum class WidgetKind(val provider: Class<*>, val tabIndex: Int) {
    TODAY(TodayTasksWidget::class.java, 0),
    CALENDAR(CalendarEventsWidget::class.java, 1),
    ALARM(AlarmsWidget::class.java, 2),
    DEADLINE(DeadlineTasksWidget::class.java, 3)
}

internal object WidgetRenderer {
    const val ACTION_TOGGLE_TASK = "com.trinhquyetchien.markdowntray.widget.ACTION_TOGGLE_TASK"
    const val ACTION_TOGGLE_ALARM = "com.trinhquyetchien.markdowntray.widget.ACTION_TOGGLE_ALARM"
    const val EXTRA_WIDGET_KIND = "extra_widget_kind"
    const val EXTRA_LINE_INDEX = "extra_line_index"
    const val EXTRA_NEW_CHECKED = "extra_new_checked"
    const val EXTRA_ALARM_ID = "extra_alarm_id"

    fun handleAction(context: Context, intent: Intent?): Boolean {
        val action = intent?.action ?: return false
        val storage = StorageManager(context.applicationContext)
        when (action) {
            ACTION_TOGGLE_TASK -> {
                val kindName = intent.getStringExtra(EXTRA_WIDGET_KIND) ?: return false
                val kind = runCatching { WidgetKind.valueOf(kindName) }.getOrNull() ?: return false
                val lineIndex = intent.getIntExtra(EXTRA_LINE_INDEX, -1)
                if (lineIndex < 0) return false
                val newChecked = intent.getBooleanExtra(EXTRA_NEW_CHECKED, true)
                val targetFile = when (kind) {
                    WidgetKind.TODAY -> storage.getTodayFile()
                    WidgetKind.DEADLINE -> storage.getDeadlineFile()
                    else -> return false
                }
                if (storage.toggleTask(targetFile, lineIndex, newChecked)) {
                    if (kind == WidgetKind.DEADLINE) {
                        CalendarAlarmScheduler.scheduleUpcomingAlarms(context.applicationContext, storage)
                    }
                    updateAll(context.applicationContext, kind)
                }
                return true
            }
            ACTION_TOGGLE_ALARM -> {
                val alarmId = intent.getStringExtra(EXTRA_ALARM_ID) ?: return false
                val alarms = storage.loadStandaloneAlarms()
                val updated = alarms.map { alarm ->
                    if (alarm.id == alarmId) alarm.copy(isEnabled = !alarm.isEnabled) else alarm
                }
                if (storage.saveStandaloneAlarms(updated)) {
                    CalendarAlarmScheduler.scheduleUpcomingAlarms(context.applicationContext, storage)
                    updateAll(context.applicationContext, WidgetKind.ALARM)
                }
                return true
            }
            else -> return false
        }
    }

    fun update(context: Context, manager: AppWidgetManager, kind: WidgetKind, ids: IntArray) {
        if (ids.isEmpty()) return
        val storage = StorageManager(context)
        val file = when (kind) {
            WidgetKind.TODAY -> storage.getTodayFile()
            WidgetKind.DEADLINE -> storage.getDeadlineFile()
            WidgetKind.CALENDAR -> storage.getCalendarFile()
            WidgetKind.ALARM -> storage.getAlarmsFile()
        }
        WidgetFileSync.watch(context, kind, file)
        val content = when (kind) {
            WidgetKind.TODAY -> WidgetPresentation.todayNotes(
                MarkdownParser.parse(storage.readText(file))
            )
            WidgetKind.DEADLINE -> WidgetPresentation.deadlines(
                nodes = MarkdownParser.parse(storage.readText(file)),
                configs = storage.loadDeadlineReminders().associateBy { it.taskKey }
            )
            WidgetKind.CALENDAR -> {
                val events = CalendarRepository.loadEventsOrNull(file)
                if (events == null) {
                    WidgetContent("Lịch hôm nay", 0, "", emptyList(), "Không thể đọc lịch. Mở ứng dụng để kiểm tra.")
                } else {
                    WidgetPresentation.calendar(
                        CalendarUtils.getOccurrencesForDate(events, storage.getTodayDateString())
                    )
                }
            }
            WidgetKind.ALARM -> WidgetPresentation.alarms(storage.loadStandaloneAlarms())
        }
        val dark = when (storage.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        }
        for (id in ids) {
            val options = manager.getAppWidgetOptions(id)
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            manager.updateAppWidget(id, views(context, id, kind, content, dark, width, height))
        }
    }

    private fun views(
        context: Context,
        id: Int,
        kind: WidgetKind,
        content: WidgetContent,
        dark: Boolean,
        width: Int,
        height: Int
    ): RemoteViews {
        val compact = width < 185 || height < 145
        val ink = Color.parseColor(if (dark) "#E4EBE4" else "#20352F")
        val muted = Color.parseColor(if (dark) "#B9C8BE" else "#4D5B54")
        val accent = Color.parseColor(if (dark) "#F28F80" else "#BF5649")
        val activeGreen = Color.parseColor(if (dark) "#9DD4C7" else "#176B63")
        val root = RemoteViews(context.packageName, R.layout.widget_panel)
        root.setInt(R.id.widget_root, "setBackgroundResource", if (dark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light)
        root.setTextViewText(R.id.widget_title, content.title)
        root.setTextViewText(R.id.widget_count, content.count.toString())
        root.setTextColor(R.id.widget_title, accent)
        root.setTextColor(R.id.widget_count, accent)
        root.setTextColor(R.id.widget_subtitle, muted)
        root.setTextColor(R.id.widget_empty, muted)
        root.setViewVisibility(R.id.widget_action, if (compact) View.GONE else View.VISIBLE)
        root.setViewVisibility(R.id.widget_subtitle, if (compact || content.subtitle.isEmpty()) View.GONE else View.VISIBLE)
        root.setTextViewText(R.id.widget_subtitle, content.subtitle)
        root.setViewVisibility(R.id.widget_empty, if (content.rows.isEmpty()) View.VISIBLE else View.GONE)
        root.setTextViewText(R.id.widget_empty, content.emptyMessage)
        root.removeAllViews(R.id.widget_rows)

        val launch = PendingIntent.getActivity(
            context,
            kind.ordinal * 100_000 + id,
            Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_TAB_INDEX, kind.tabIndex)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        root.setOnClickPendingIntent(R.id.widget_root, launch)
        root.setOnClickPendingIntent(R.id.widget_header, launch)
        root.setOnClickPendingIntent(R.id.widget_action, launch)

        val limit = WidgetPresentation.rowLimit(height + if (compact) 12 else 0)
        content.rows.take(limit).forEachIndexed { index, row ->
            val item = RemoteViews(context.packageName, R.layout.widget_row)
            item.setTextViewText(R.id.widget_row_title, row.title)
            item.setTextViewText(R.id.widget_row_meta, row.detail)

            val titleColor = if (row.checked && kind != WidgetKind.ALARM) muted else if (kind == WidgetKind.ALARM && !row.checked) muted else ink
            item.setTextColor(R.id.widget_row_title, titleColor)
            val strike = kind != WidgetKind.ALARM && row.checked
            item.setInt(
                R.id.widget_row_title,
                "setPaintFlags",
                if (strike) Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG else Paint.ANTI_ALIAS_FLAG
            )

            item.setTextColor(
                R.id.widget_row_meta,
                when {
                    kind == WidgetKind.ALARM -> if (row.checked) activeGreen else muted
                    else -> accent
                }
            )

            if (row.showCheckbox) {
                item.setViewVisibility(R.id.widget_row_mark, View.VISIBLE)
                val mark = when {
                    kind == WidgetKind.ALARM -> if (row.checked) "●" else "○"
                    row.checked -> "☑"
                    else -> "☐"
                }
                item.setTextViewText(R.id.widget_row_mark, mark)
                item.setTextColor(
                    R.id.widget_row_mark,
                    if (row.checked) activeGreen else muted
                )
            } else {
                item.setViewVisibility(R.id.widget_row_mark, View.GONE)
            }

            item.setViewVisibility(
                R.id.widget_row_meta,
                if (row.detail.isEmpty()) View.GONE else View.VISIBLE
            )

            val rowPendingIntent = when (val action = row.action) {
                is WidgetRowAction.ToggleTask -> PendingIntent.getBroadcast(
                    context,
                    kind.ordinal * 100_000 + id * 100 + index + 1,
                    Intent(context, kind.provider).apply {
                        this.action = ACTION_TOGGLE_TASK
                        putExtra(EXTRA_WIDGET_KIND, kind.name)
                        putExtra(EXTRA_LINE_INDEX, action.lineIndex)
                        putExtra(EXTRA_NEW_CHECKED, action.newChecked)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                is WidgetRowAction.ToggleAlarm -> PendingIntent.getBroadcast(
                    context,
                    kind.ordinal * 100_000 + id * 100 + index + 1,
                    Intent(context, kind.provider).apply {
                        this.action = ACTION_TOGGLE_ALARM
                        putExtra(EXTRA_ALARM_ID, action.alarmId)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                WidgetRowAction.OpenApp -> launch
            }
            item.setOnClickPendingIntent(R.id.widget_row_root, rowPendingIntent)
            root.addView(R.id.widget_rows, item)
        }
        return root
    }

    fun updateAll(context: Context, kind: WidgetKind) {
        val manager = AppWidgetManager.getInstance(context)
        update(context, manager, kind, manager.getAppWidgetIds(ComponentName(context, kind.provider)))
    }
}
