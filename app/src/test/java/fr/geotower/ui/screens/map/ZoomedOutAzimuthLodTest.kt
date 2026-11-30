package fr.geotower.ui.screens.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomedOutAzimuthLodTest {

    private data class FakeSite(
        val id: Int,
        val lat: Double,
        val lon: Double,
        val hasAzimuth: Boolean
    )

    @Test
    fun `maxSitesForZoom scales with zoom and eco mode`() {
        val lowZoom = ZoomedOutAzimuthLod.maxSitesForZoom(6.0, isEco = false)
        val midZoom = ZoomedOutAzimuthLod.maxSitesForZoom(9.5, isEco = false)
        val highZoom = ZoomedOutAzimuthLod.maxSitesForZoom(12.5, isEco = false)
        val ecoLowZoom = ZoomedOutAzimuthLod.maxSitesForZoom(6.0, isEco = true)

        assertTrue(lowZoom < midZoom)
        assertTrue(midZoom < highZoom)
        assertTrue(ecoLowZoom < lowZoom)
    }

    @Test
    fun `sampleSpatially keeps all items when below budget`() {
        val sites = List(10) { FakeSite(it, 48.0 + it * 0.01, 2.0 + it * 0.01, hasAzimuth = true) }
        val sampled = ZoomedOutAzimuthLod.sampleSpatially(
            items = sites,
            maxSites = 50,
            latOf = { it.lat },
            lonOf = { it.lon },
            hasPriority = { it.hasAzimuth }
        )
        assertEquals(sites, sampled)
    }

    @Test
    fun `sampleSpatially preserves geographic spread and prioritizes sites with azimuths`() {
        // 100 sites in North-West, 100 sites in South-East, only 10 in South-East have azimuths
        val nwSites = List(100) { i ->
            FakeSite(i, 48.5 + (i % 10) * 0.05, -2.0 + (i / 10) * 0.05, hasAzimuth = true)
        }
        val seSites = List(100) { i ->
            FakeSite(100 + i, 43.5 + (i % 10) * 0.05, 5.0 + (i / 10) * 0.05, hasAzimuth = i < 10)
        }
        val allSites = nwSites + seSites

        val sampled = ZoomedOutAzimuthLod.sampleSpatially(
            items = allSites,
            maxSites = 40,
            latOf = { it.lat },
            lonOf = { it.lon },
            hasPriority = { it.hasAzimuth }
        )

        assertEquals(40, sampled.size)
        val hasNw = sampled.any { it.lat > 47.0 }
        val hasSe = sampled.any { it.lat < 45.0 }
        assertTrue("Expected North-West coverage", hasNw)
        assertTrue("Expected South-East coverage", hasSe)
        assertTrue("Expected prioritized SE azimuth sites to be kept", sampled.count { it.id in 100..109 } > 0)
    }
}
