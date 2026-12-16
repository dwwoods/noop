package com.noop.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/** Manifest entry point for the NOOP Metrics widget — all rendering lives in [NoopMetricsWidget]. */
class NoopMetricsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NoopMetricsWidget()

    /** Drops the per-instance slot choice when a placed widget is removed. */
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { MetricsWidgetPrefs.clear(context, it) }
    }
}
