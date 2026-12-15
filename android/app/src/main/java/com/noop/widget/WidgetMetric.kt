package com.noop.widget

import java.util.Locale

/**
 * A metric a NOOP Metrics widget tile can show. [key] is the stable persisted id (never rename it:
 * it is written to SharedPreferences), [label] the overline shown on the tile, [displayName] the
 * name shown in the config picker.
 */
enum class WidgetMetric(val key: String, val label: String, val displayName: String) {
    CHARGE("charge", "CHARGE", "Charge"),
    CALORIES("calories", "CALORIES", "Calories"),
    STRAIN("strain", "STRAIN", "Strain"),
    REST("rest", "REST", "Rest"),
    HEART_RATE("hr", "HEART RATE", "Heart rate"),
    BATTERY("battery", "BATTERY", "Strap battery");

    /**
     * The tile's value text, honest-null: "—" while the underlying snapshot field is still null.
     * Strain is shown as a bare 0–100 number (no %), matching the app's Effort scale.
     */
    fun valueText(snap: WidgetSnapshot): String = when (this) {
        CHARGE -> snap.recoveryPct?.let { "$it%" } ?: NULL_VALUE
        REST -> snap.restPct?.let { "$it%" } ?: NULL_VALUE
        STRAIN -> snap.effortPct?.toString() ?: NULL_VALUE
        CALORIES -> snap.kcal?.let { String.format(Locale.US, "%,d", it) } ?: NULL_VALUE
        HEART_RATE -> snap.heartRate?.toString() ?: NULL_VALUE
        BATTERY -> snap.batteryPct?.let { "$it%" } ?: NULL_VALUE
    }

    /** The small unit line under the value, or null when the value already carries its unit. */
    fun unitText(): String? = when (this) {
        CALORIES -> "kcal"
        HEART_RATE -> "bpm"
        else -> null
    }

    companion object {
        /** Shown in place of a value whose source is still null. */
        const val NULL_VALUE = "—"
    }
}

/**
 * The three tile choices a NOOP Metrics widget instance holds, persisted as a comma-separated list of
 * [WidgetMetric.key]s. Always exactly [SLOT_COUNT] entries once decoded.
 */
object WidgetSlots {
    const val SLOT_COUNT = 3

    /** Charge · Calories · Strain, the out-of-the-box layout. */
    val DEFAULT: List<WidgetMetric> = listOf(WidgetMetric.CHARGE, WidgetMetric.CALORIES, WidgetMetric.STRAIN)

    fun encode(slots: List<WidgetMetric>): String = slots.joinToString(",") { it.key }

    /**
     * Parses a persisted slot list. Null or blank → [DEFAULT]. Otherwise each position is parsed
     * independently: an unknown or missing key falls back to the [DEFAULT] at that index, so a
     * corrupt entry never blanks the whole widget.
     */
    fun decode(raw: String?): List<WidgetMetric> {
        if (raw.isNullOrBlank()) return DEFAULT
        val parts = raw.split(",")
        return List(SLOT_COUNT) { index ->
            val metric = parts.getOrNull(index)?.trim()?.let { key ->
                WidgetMetric.entries.firstOrNull { it.key == key }
            }
            metric ?: DEFAULT[index]
        }
    }
}
