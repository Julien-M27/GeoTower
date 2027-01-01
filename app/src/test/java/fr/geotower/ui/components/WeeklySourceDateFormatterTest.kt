package fr.geotower.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class WeeklySourceDateFormatterTest {

    @Test
    fun formatsSpaceSeparatedTimestampWithMicroseconds() {
        assertEquals("31/12/2026 - 15:15", formatWeeklySourceDate("2026-12-31 15:15:18.726520"))
    }

    @Test
    fun formatsIsoTimestampWithT() {
        assertEquals("31/12/2026 - 15:15", formatWeeklySourceDate("2026-12-31T15:15:18.726520"))
        assertEquals("31/12/2026 - 15:15", formatWeeklySourceDate("2026-12-31T15:15:00Z"))
    }

    @Test
    fun formatsDateOnlyAndCompactFormats() {
        assertEquals("31/12/2026", formatWeeklySourceDate("2026-12-31"))
        assertEquals("31/12/2026 - 15:15", formatWeeklySourceDate("20261231_1515"))
        assertEquals("31/12/2026", formatWeeklySourceDate("20261231"))
    }

    @Test
    fun handlesBlankAndUnknownValues() {
        assertEquals("", formatWeeklySourceDate(null))
        assertEquals("", formatWeeklySourceDate("   "))
        assertEquals("inconnue", formatWeeklySourceDate("inconnue"))
    }
}
