package com.trinhquyetchien.markdowntray.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

class CalendarEventsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetRenderer.update(context, appWidgetManager, WidgetKind.CALENDAR, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        WidgetRenderer.update(context, appWidgetManager, WidgetKind.CALENDAR, intArrayOf(appWidgetId))
    }

    override fun onDisabled(context: Context) {
        WidgetFileSync.stop(WidgetKind.CALENDAR)
    }
}
