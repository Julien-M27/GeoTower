package fr.geotower.ui.screens.map

import fr.geotower.data.models.LocalisationEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapClusterFilterTest {

    private fun clusterEntity(operateur: String, count: Int = 250) = LocalisationEntity(
        idAnfr = "CLUSTER_$count",
        operateur = operateur,
        latitude = 48.8566,
        longitude = 2.3522,
        azimuts = null,
        codeInsee = null,
        azimutsFh = null,
        techMask = 0,
        bandMask = 0,
        isZb = 0,
        hasActive = 1
    )

    @Test
    fun `visibleOperatorKeysForCluster keeps selected operators when only outages are enabled`() {
        val cluster = clusterEntity(operateur = "ORANGE, SFR")

        val visible = visibleOperatorKeysForCluster(
            antenna = cluster,
            selectedOperatorKeys = setOf("ORANGE")
        )

        assertEquals(listOf("ORANGE"), visible)
    }

    @Test
    fun `visibleOperatorKeysForCluster returns empty when no cluster operator is selected`() {
        val cluster = clusterEntity(operateur = "ORANGE, SFR")

        val visible = visibleOperatorKeysForCluster(
            antenna = cluster,
            selectedOperatorKeys = setOf("FREE")
        )

        assertTrue(visible.isEmpty())
    }

    @Test
    fun `visibleOperatorKeysForAntenna still drops synthetic cluster when in-service is disabled`() {
        val cluster = clusterEntity(operateur = "ORANGE")

        val visible = visibleOperatorKeysForAntenna(
            antenna = cluster,
            hsOperatorMap = mapOf("12345" to setOf("ORANGE")),
            showSitesInService = false,
            showSitesOutOfService = true,
            showProjectSites = false,
            selectedOperatorKeys = setOf("ORANGE")
        )

        assertTrue(visible.isEmpty())
    }
}
