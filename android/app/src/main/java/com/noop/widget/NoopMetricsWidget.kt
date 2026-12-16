package com.noop.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.noop.R
import com.noop.ui.MainActivity
import java.text.DateFormat
import java.util.Date

/**
 * Home-screen widget showing three user-chosen metrics side by side (defaults: Charge · Calories ·
 * Strain). Like [NoopGlanceWidget] it renders purely from the [WidgetSnapshotStore] prefs snapshot, so
 * it costs nothing at runtime and survives process death. Each tile's slot is read per widget instance
 * from [MetricsWidgetPrefs]. Every value is honest-null ("—") until NOOP has produced it.
 *
 * Colours mirror the app palette, as in [NoopGlanceWidget]: Glance composes outside our theme, and the
 * widget is always drawn with the same dark/light scheme the app resolves to.
 */
class NoopMetricsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // A corrupt pref must degrade to the empty-state widget, not throw mid-provide.
        val snap = runCatching { WidgetSnapshotStore.load(context) }.getOrDefault(WidgetSnapshot())
        // Same theme resolution as NoopGlanceWidget: follow the app's Light/Dark/System setting, read
        // straight from noop_prefs because this runs in a separate process. Failure degrades to dark.
        val dark = runCatching {
            when (context.getSharedPreferences("noop_prefs", Context.MODE_PRIVATE)
                .getString("theme.appearance", "system")) {
                "light" -> false
                "dark" -> true
                else -> (context.resources.configuration.uiMode and
                    android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                    android.content.res.Configuration.UI_MODE_NIGHT_YES
            }
        }.getOrDefault(true)
        // Slots are per placed instance; an unreadable id falls back to the default trio.
        val slots = runCatching {
            val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
            MetricsWidgetPrefs.slots(context, appWidgetId)
        }.getOrDefault(WidgetSlots.DEFAULT)
        provideContent { MetricsContent(snap, slots, dark) }
    }

    /** Defence-in-depth, as in [NoopGlanceWidget]: swaps Glance's generic composition-error layout for
     *  our own. The widget heals on the next successful push. */
    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable,
    ) {
        runCatching {
            val rv = android.widget.RemoteViews(context.packageName, R.layout.noop_widget_error)
            android.appwidget.AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
        }
    }
}

// Per-scheme widget colours, duplicated from NoopGlanceWidget (the widget is a separate surface).
private fun widgetSurface(dark: Boolean) = ColorProvider(if (dark) Color(0xFF0A1322) else Color(0xFFF4F1EA))
private fun widgetTextPrimary(dark: Boolean) = ColorProvider(if (dark) Color(0xFFF4F6F8) else Color(0xFF1A2230))
private fun widgetTextSecondary(dark: Boolean) = ColorProvider(if (dark) Color(0xFF8A94A4) else Color(0xFF7C8696))

/** Recovery-band colour (67 / 34 cuts, as RecoveryScorer.band); deepened on light. */
private fun bandColor(recovery: Int, dark: Boolean): ColorProvider = ColorProvider(
    when {
        recovery >= 67 -> if (dark) Color(0xFFE8B84B) else Color(0xFFB07D17)
        recovery >= 34 -> if (dark) Color(0xFFD98A3D) else Color(0xFFC2792E)
        else -> if (dark) Color(0xFFE0662F) else Color(0xFFC84E1E)
    },
)

/** Strain tint (teal), matching the app's Effort colour. */
private fun strainColor(dark: Boolean): ColorProvider =
    ColorProvider(if (dark) Color(0xFF4FB6A8) else Color(0xFF2E7D74))

/** Calories tint (amber). */
private fun caloriesColor(dark: Boolean): ColorProvider =
    ColorProvider(if (dark) Color(0xFFD98A3D) else Color(0xFFC2792E))

/** Heart-rate tint (burnt orange). */
private fun heartRateColor(dark: Boolean): ColorProvider =
    ColorProvider(if (dark) Color(0xFFE0662F) else Color(0xFFC84E1E))

/**
 * The value colour for one tile. Null values fall back to the secondary text colour so an unscored
 * tile reads as a calm dash rather than a coloured zero.
 */
private fun metricColor(metric: WidgetMetric, snap: WidgetSnapshot, dark: Boolean, textPrimary: ColorProvider, textSecondary: ColorProvider): ColorProvider {
    val value: Int? = when (metric) {
        WidgetMetric.CHARGE -> snap.recoveryPct
        WidgetMetric.REST -> snap.restPct
        WidgetMetric.STRAIN -> snap.effortPct
        WidgetMetric.CALORIES -> snap.kcal
        WidgetMetric.HEART_RATE -> snap.heartRate
        WidgetMetric.BATTERY -> snap.batteryPct
    }
    if (value == null) return textSecondary
    return when (metric) {
        WidgetMetric.CHARGE, WidgetMetric.REST -> bandColor(value, dark)
        WidgetMetric.STRAIN -> strainColor(dark)
        WidgetMetric.CALORIES -> caloriesColor(dark)
        WidgetMetric.HEART_RATE -> heartRateColor(dark)
        WidgetMetric.BATTERY -> textPrimary
    }
}

@Composable
private fun MetricsContent(snap: WidgetSnapshot, slots: List<WidgetMetric>, dark: Boolean) {
    val surface = widgetSurface(dark)
    val textPrimary = widgetTextPrimary(dark)
    val textSecondary = widgetTextSecondary(dark)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(surface)
            .cornerRadius(16.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            slots.forEach { metric ->
                MetricTile(
                    metric = metric,
                    text = metric.valueText(snap),
                    color = metricColor(metric, snap, dark, textPrimary, textSecondary),
                    textSecondary = textSecondary,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = when {
                snap.connected -> "Connected"
                snap.updatedAtMs > 0L ->
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(snap.updatedAtMs))
                else -> "Open NOOP to connect"
            },
            style = TextStyle(color = textSecondary, fontSize = 11.sp),
        )
    }
}

/** One equal-width tile: a small overline label, the big value, and an optional unit line. */
@Composable
private fun MetricTile(
    metric: WidgetMetric,
    text: String,
    color: ColorProvider,
    textSecondary: ColorProvider,
    modifier: GlanceModifier = GlanceModifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = metric.label,
            style = TextStyle(color = textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium),
        )
        Text(
            text = text,
            style = TextStyle(color = color, fontSize = 24.sp, fontWeight = FontWeight.Bold),
        )
        metric.unitText()?.let { unit ->
            Text(
                text = unit,
                style = TextStyle(color = textSecondary, fontSize = 10.sp),
            )
        }
    }
}
