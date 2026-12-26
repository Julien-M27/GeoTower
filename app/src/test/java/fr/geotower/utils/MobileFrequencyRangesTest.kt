package fr.geotower.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MobileFrequencyRangesTest {

    @Test
    fun normalizeToMhz_handlesUnitsAndCommas() {
        assertEquals(3500.0, MobileFrequencyRanges.normalizeToMhz("3,5", "GHz")!!, 0.001)
        assertEquals(700.5, MobileFrequencyRanges.normalizeToMhz("700.5", "MHz")!!, 0.001)
        assertEquals(0.9, MobileFrequencyRanges.normalizeToMhz("900", "kHz")!!, 0.001)
        assertEquals(1.0, MobileFrequencyRanges.normalizeToMhz("1000000", "Hz")!!, 0.001)
        assertEquals(2600.0, MobileFrequencyRanges.normalizeToMhz("2600", "")!!, 0.001)
        assertNull(MobileFrequencyRanges.normalizeToMhz("abc", "MHz"))
    }

    @Test
    fun valuesFromRanges_mapsFrenchAndCanadianBands() {
        assertEquals(setOf(3500), MobileFrequencyRanges.valuesFromRanges(5, "3490 - 3560 MHz"))
        assertEquals(setOf(3800), MobileFrequencyRanges.valuesFromRanges(5, "3750 - 3850 MHz"))
        assertEquals(setOf(26000), MobileFrequencyRanges.valuesFromRanges(5, "26,5 - 27,5 GHz"))
        assertEquals(setOf(700, 800), MobileFrequencyRanges.valuesFromRanges(4, "703-733 MHz, 791-821 MHz"))
        assertEquals(setOf(600), MobileFrequencyRanges.valuesFromRanges(4, "617-652 MHz"))
        assertEquals(setOf(850, 900, 2100), MobileFrequencyRanges.valuesFromRanges(3, "880-915 MHz / 1920-1980 MHz"))
        assertEquals(setOf(900, 2100), MobileFrequencyRanges.valuesFromRanges(3, "900-915 MHz / 1920-1980 MHz"))
        assertTrue(MobileFrequencyRanges.valuesFromRanges(9, "700-790 MHz").isEmpty())
    }

    @Test
    fun valuesForGeneration_returnsExpectedBands() {
        assertTrue(3500 in MobileFrequencyRanges.valuesForGeneration(5))
        assertTrue(3800 in MobileFrequencyRanges.valuesForGeneration(5))
        assertTrue(800 in MobileFrequencyRanges.valuesForGeneration(4))
        assertTrue(MobileFrequencyRanges.valuesForGeneration(0).isEmpty())
    }
}
