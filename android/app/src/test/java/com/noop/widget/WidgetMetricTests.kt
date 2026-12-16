package com.noop.widget

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pins the NOOP Metrics widget's pure logic: slot persistence decoding (with honest fallback to the
 * default trio) and the per-tile value formatting (honest-null "—", grouped calories, bare strain).
 */
class WidgetMetricTests {

    private val full = WidgetSnapshot(
        recoveryPct = 67,
        restPct = 84,
        effortPct = 13,
        heartRate = 72,
        batteryPct = 58,
        kcal = 2140,
    )

    @Test
    fun decodeNullReturnsDefault() {
        assertEquals(WidgetSlots.DEFAULT, WidgetSlots.decode(null))
    }

    @Test
    fun decodeBlankReturnsDefault() {
        assertEquals(WidgetSlots.DEFAULT, WidgetSlots.decode("   "))
    }

    @Test
    fun decodeRoundTripsEncodedSlots() {
        val slots = listOf(WidgetMetric.REST, WidgetMetric.HEART_RATE, WidgetMetric.BATTERY)
        assertEquals("rest,hr,battery", WidgetSlots.encode(slots))
        assertEquals(slots, WidgetSlots.decode(WidgetSlots.encode(slots)))
    }

    @Test
    fun decodeFallsBackToDefaultPerUnknownSlot() {
        assertEquals(
            listOf(WidgetMetric.CHARGE, WidgetMetric.CALORIES, WidgetMetric.STRAIN),
            WidgetSlots.decode("charge,bogus"),
        )
    }

    @Test
    fun decodeAlwaysReturnsThreeSlotsForShortInput() {
        assertEquals(
            listOf(WidgetMetric.BATTERY, WidgetMetric.CALORIES, WidgetMetric.STRAIN),
            WidgetSlots.decode("battery"),
        )
    }

    @Test
    fun valueTextNullIsDash() {
        val empty = WidgetSnapshot()
        WidgetMetric.entries.forEach { assertEquals("—", it.valueText(empty)) }
    }

    @Test
    fun caloriesAreGroupedInteger() {
        assertEquals("2,140", WidgetMetric.CALORIES.valueText(full))
    }

    @Test
    fun strainIsBareNumber() {
        assertEquals("13", WidgetMetric.STRAIN.valueText(full))
    }

    @Test
    fun chargeCarriesPercent() {
        assertEquals("67%", WidgetMetric.CHARGE.valueText(full))
    }

    @Test
    fun unitTextOnlyForCaloriesAndHeartRate() {
        assertEquals("kcal", WidgetMetric.CALORIES.unitText())
        assertEquals("bpm", WidgetMetric.HEART_RATE.unitText())
        assertEquals(null, WidgetMetric.CHARGE.unitText())
    }
}
