package fr.geotower.ui.screens.stats

import fr.geotower.data.models.RadioFilterMasks
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.StatsDisplayMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatisticsFilterReferenceTest {

    @Test
    fun `orange 2G 1800 isolates operator technology and single band`() {
        val ref = buildStatsMapFilterReference(
            operatorKey = OperatorColors.ORANGE_KEY,
            tech = "2G",
            bandMask = RadioFilterMasks.BAND_2G_1800,
            displayMode = StatsDisplayMode.Both
        )

        assertEquals(setOf(OperatorColors.ORANGE_KEY), ref.operatorKeys)
        assertTrue(ref.frequency.show2G)
        assertFalse(ref.frequency.show3G)
        assertFalse(ref.frequency.show4G)
        assertFalse(ref.frequency.show5G)
        assertFalse(ref.frequency.showFh)
        assertFalse(ref.frequency.f2G900)
        assertTrue(ref.frequency.f2G1800)
        assertTrue(ref.showSitesInService)
        assertTrue(ref.showProjectSites)
    }

    @Test
    fun `free 5G 3500 active mode hides project sites`() {
        val ref = buildStatsMapFilterReference(
            operatorKey = OperatorColors.FREE_KEY,
            tech = "5G",
            bandMask = RadioFilterMasks.BAND_5G_3500,
            displayMode = StatsDisplayMode.Active
        )

        assertEquals(setOf(OperatorColors.FREE_KEY), ref.operatorKeys)
        assertFalse(ref.frequency.show2G)
        assertFalse(ref.frequency.show3G)
        assertFalse(ref.frequency.show4G)
        assertTrue(ref.frequency.show5G)
        assertFalse(ref.frequency.showFh)
        assertTrue(ref.frequency.f5G3500)
        assertFalse(ref.frequency.f5G700)
        assertFalse(ref.frequency.f5G2100)
        assertTrue(ref.showSitesInService)
        assertFalse(ref.showProjectSites)
    }

    @Test
    fun `bouygues 4G tech card enables all 4G bands`() {
        val ref = buildStatsMapFilterReference(
            operatorKey = OperatorColors.BOUYGUES_KEY,
            tech = "4G",
            bandMask = null,
            displayMode = StatsDisplayMode.Sites
        )

        assertEquals(setOf(OperatorColors.BOUYGUES_KEY), ref.operatorKeys)
        assertFalse(ref.frequency.show2G)
        assertFalse(ref.frequency.show3G)
        assertTrue(ref.frequency.show4G)
        assertFalse(ref.frequency.show5G)
        assertFalse(ref.frequency.showFh)
        assertTrue(ref.frequency.f4G700)
        assertTrue(ref.frequency.f4G800)
        assertTrue(ref.frequency.f4G1800)
        assertTrue(ref.frequency.f4G2100)
        assertTrue(ref.frequency.f4G2600)
        assertTrue(ref.showProjectSites)
    }

    @Test
    fun `sfr supports card enables all mobile technologies without fh`() {
        val ref = buildStatsMapFilterReference(
            operatorKey = OperatorColors.SFR_KEY,
            tech = null,
            bandMask = null,
            displayMode = StatsDisplayMode.Both
        )

        assertEquals(setOf(OperatorColors.SFR_KEY), ref.operatorKeys)
        assertTrue(ref.frequency.show2G)
        assertTrue(ref.frequency.show3G)
        assertTrue(ref.frequency.show4G)
        assertTrue(ref.frequency.show5G)
        assertFalse(ref.frequency.showFh)
        assertTrue(ref.showProjectSites)
    }
}
