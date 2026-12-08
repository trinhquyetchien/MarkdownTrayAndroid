package com.trinhquyetchien.markdowntray.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.trinhquyetchien.markdowntray.MainActivity
import com.trinhquyetchien.markdowntray.R
import com.trinhquyetchien.markdowntray.data.CalendarRepository
import com.trinhquyetchien.markdowntray.data.CalendarUtils
import com.trinhquyetchien.markdowntray.data.MarkdownParser
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.data.ThemeMode

internal enum class WidgetKind(val provider: Class<*>) {
    TODAY(TodayTasksWidget::class.java),
    DEADLINE(DeadlineTasksWidget::class.java),
    CALENDAR(CalendarEventsWidget::class.java)
}

internal object WidgetRenderer {
    fun update(context: Context, manager: AppWidgetManager, kind: WidgetKind, ids: IntArray) {
        if (ids.isEmpty()) return
        val storage = StorageManager(context)
        val file = when (kind) {
            WidgetKind.TODAY -> storage.getTodayFile()
            WidgetKind.DEADLINE -> storage.getDeadlineFile()
            WidgetKind.CALENDAR -> storage.getCalendarFile()
        }
        WidgetFileSync.watch(context, kind, file)
        val content = when (kind) {
            WidgetKind.TODAY -> WidgetPresentation.tasks(
                title = "Hôm nay",
                nodes = MarkdownParser.parse(storage.readText(file)),
                empty = "Chưa có công việc hôm nay",
                done = "Mọi việc hôm nay đã xong ✨"
            )
            WidgetKind.DEADLINE -> WidgetPresentation.tasks(
                title = "Hạn chót",
                nodes = MarkdownParser.parse(storage.readText(file)),
                empty = "Chưa có hạn chót nào",
                done = "Mọi hạn chót đã hoàn tất ✨"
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
        val limit = WidgetPresentation.rowLimit(height + if (compact) 12 else 0)
        for (row in content.rows.take(limit)) {
            val item = RemoteViews(context.packageName, R.layout.widget_row)
            item.setTextViewText(R.id.widget_row_title, row.title)
            item.setTextViewText(R.id.widget_row_meta, row.detail)
            item.setTextColor(R.id.widget_row_title, ink)
            item.setTextColor(R.id.widget_row_meta, accent)
            item.setTextColor(R.id.widget_row_mark, row.color?.let { runCatching { Color.parseColor(it) }.getOrNull() } ?: muted)
            item.setViewVisibility(R.id.widget_row_mark, if (compact) View.GONE else View.VISIBLE)
            item.setViewVisibility(R.id.widget_row_meta, if (compact || width < 260 || row.detail.isEmpty()) View.GONE else View.VISIBLE)
            root.addView(R.id.widget_rows, item)
        }
        val launch = PendingIntent.getActivity(
            context,
            kind.ordinal * 100_000 + id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        root.setOnClickPendingIntent(R.id.widget_root, launch)
        root.setOnClickPendingIntent(R.id.widget_action, launch)
        return root
    }

    fun updateAll(context: Context, kind: WidgetKind) {
        val manager = AppWidgetManager.getInstance(context)
        update(context, manager, kind, manager.getAppWidgetIds(ComponentName(context, kind.provider)))
    }
}
