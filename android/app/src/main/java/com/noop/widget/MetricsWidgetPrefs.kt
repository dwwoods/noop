package com.noop.widget

import android.content.Context

/**
 * Per-instance slot choices for the NOOP Metrics widget, stored in their own SharedPreferences file
 * (keyed by appWidgetId) so each placed widget can show a different trio of metrics.
 */
object MetricsWidgetPrefs {
    private const val FILE = "noop_metrics_widget"

    private fun key(appWidgetId: Int) = "slots.$appWidgetId"

    /** The three metrics for [appWidgetId]; [WidgetSlots.DEFAULT] until the user has configured it. */
    fun slots(context: Context, appWidgetId: Int): List<WidgetMetric> =
        WidgetSlots.decode(
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(key(appWidgetId), null),
        )

    fun setSlots(context: Context, appWidgetId: Int, slots: List<WidgetMetric>) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(key(appWidgetId), WidgetSlots.encode(slots))
            .apply()
    }

    /** Forgets the choice for a widget that has been removed from the home screen. */
    fun clear(context: Context, appWidgetId: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .remove(key(appWidgetId))
            .apply()
    }
}
