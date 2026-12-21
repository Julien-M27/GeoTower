package fr.geotower.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class LocalizedDailyDateTest {

    private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int): Long =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, hour, minute, second)
        }.timeInMillis

    @Test
    fun formatsDailyDateInFrenchFormat() {
        assertEquals("20/10/2026", LocalizedDateLabels.formatVersionDate(rawValue = "2026-10-20", languagePreference = "fr"))
        assertEquals("20/10/2026", LocalizedDateLabels.formatVersionDate(rawValue = "20/10/2026", languagePreference = "fr"))
        assertEquals("20/10/2026", LocalizedDateLabels.formatVersionDate(rawValue = "2026-10-20T14:30:00Z", languagePreference = "fr"))
        assertEquals("20/10/2026", LocalizedDateLabels.formatVersionDate(rawValue = "2026-10-20 00:00:00", languagePreference = "fr"))
    }

    @Test
    fun formatsShortDateWithoutTimeInFrench() {
        val millis = utcMillis(2026, 10, 20, 14, 30, 0)
        // formatShortDate ne doit pas contenir l'heure
        val formatted = LocalizedDateLabels.formatShortDate(millis = millis, languagePreference = "fr")
        assertEquals(true, formatted.contains("2026"))
        assertEquals(false, formatted.contains(":"))
    }

    @Test
    fun formatsMonthlyVersionWithDateDetail() {
        val frenchCompact = LocalizedDateLabels.formatMonthlyVersionLabel(
            rawName = "20261130-export-etalab-data.zip",
            locale = Locale.FRANCE
        )
        assertEquals("Novembre 2026\n30/11/2026", frenchCompact)

        val frenchIso = LocalizedDateLabels.formatMonthlyVersionLabel(
            rawName = "2026-11-30",
            locale = Locale.FRANCE
        )
        assertEquals("Novembre 2026\n30/11/2026", frenchIso)

        val frenchDmy = LocalizedDateLabels.formatMonthlyVersionLabel(
            rawName = "30/11/2026",
            locale = Locale.FRANCE
        )
        assertEquals("Novembre 2026\n30/11/2026", frenchDmy)

        val invalidDay = LocalizedDateLabels.formatMonthlyVersionLabel(
            rawName = "20261199-export-etalab-data.zip",
            locale = Locale.FRANCE
        )
        assertEquals("Novembre 2026", invalidDay)

        val nonDateArchive = LocalizedDateLabels.formatMonthlyVersionLabel(
            rawName = "Site_Data_Extract_FX.zip",
            locale = Locale.FRANCE
        )
        assertEquals("Site_Data_Extract_FX.zip", nonDateArchive)
    }

    @Test
    fun formatsAboutDatabaseVersionWithoutParsingEnbDigestAsTime() {
        assertEquals(
            "21/12/2026",
            fr.geotower.ui.screens.about.formatAboutDatabaseVersion("20261221-8846ab", "à")
        )
        assertEquals(
            "21/12/2026",
            fr.geotower.ui.screens.about.formatAboutDatabaseVersion("20261221-123456", "à")
        )
        assertEquals(
            "21/12/2026\nà 12:46",
            fr.geotower.ui.screens.about.formatAboutDatabaseVersion("20261221_1246", "à")
        )
    }
}
