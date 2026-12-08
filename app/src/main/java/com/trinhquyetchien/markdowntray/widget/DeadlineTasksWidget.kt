package com.trinhquyetchien.markdowntray.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle

class DeadlineTasksWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (WidgetRenderer.handleAction(context, intent)) return
        super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetRenderer.update(context, appWidgetManager, WidgetKind.DEADLINE, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        WidgetRenderer.update(context, appWidgetManager, WidgetKind.DEADLINE, intArrayOf(appWidgetId))
    }

    override fun onDisabled(context: Context) {
        WidgetFileSync.stop(WidgetKind.DEADLINE)
    }
}
