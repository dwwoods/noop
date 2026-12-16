package com.noop.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import com.noop.ui.NoopTheme
import kotlinx.coroutines.launch

/**
 * Configuration screen for a NOOP Metrics widget instance. The launcher opens it on placement (and on
 * reconfigure); the user picks one [WidgetMetric] per slot, and Save persists the choice for that
 * appWidgetId, redraws the widget and returns RESULT_OK so the launcher keeps the placement.
 *
 * Cancelling (back) leaves the result as RESULT_CANCELED, which makes the launcher discard a
 * not-yet-confirmed placement.
 */
class MetricsWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Default to CANCELED before anything else, so backing out never confirms a placement.
        setResult(RESULT_CANCELED, resultIntent())
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val initial = MetricsWidgetPrefs.slots(this, appWidgetId)
        setContent {
            NoopTheme {
                ConfigScreen(initial = initial, onSave = ::save)
            }
        }
    }

    private fun save(slots: List<WidgetMetric>) {
        MetricsWidgetPrefs.setSlots(this, appWidgetId, slots)
        lifecycleScope.launch {
            // Redraw this instance now; a failure here must not block confirming the placement.
            runCatching {
                val glanceId = GlanceAppWidgetManager(this@MetricsWidgetConfigActivity)
                    .getGlanceIdBy(appWidgetId)
                NoopMetricsWidget().update(this@MetricsWidgetConfigActivity, glanceId)
            }
            setResult(RESULT_OK, resultIntent())
            finish()
        }
    }

    private fun resultIntent(): Intent =
        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConfigScreen(
    initial: List<WidgetMetric>,
    onSave: (List<WidgetMetric>) -> Unit,
) {
    var selections by remember { mutableStateOf(initial) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(text = "Widget metrics", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(16.dp))
        selections.forEachIndexed { index, selected ->
            Text(text = "Slot ${index + 1}", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WidgetMetric.entries.forEach { metric ->
                    FilterChip(
                        selected = metric == selected,
                        onClick = {
                            selections = selections.toMutableList().also { it[index] = metric }
                        },
                        label = { Text(metric.displayName) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { selections = WidgetSlots.DEFAULT }) {
                Text("Reset to defaults")
            }
            Button(onClick = { onSave(selections) }) {
                Text("Save")
            }
        }
    }
}
