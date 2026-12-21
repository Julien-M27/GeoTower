package fr.geotower.ui.screens.changes

import fr.geotower.data.models.ChangeDetailItem
import fr.geotower.data.models.ChangeMapPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangesClusteringTest {

    private fun point(
        supportId: String,
        lat: Double,
        lon: Double,
        op: String
    ): ChangeMapPoint = ChangeMapPoint(
        supportId = supportId,
        latitude = lat,
        longitude = lon,
        department = "75",
        address = "1 Rue Test",
        changes = listOf(
            ChangeDetailItem(
                stationId = "STA_$supportId",
                code = "SYSTEM_ADDED",
                op = op
            )
        )
    )

    @Test
    fun `zoomed in groups co-located supports into one non-spatial item`() {
        val p1 = point("1001", 48.85660, 2.35220, "ORANGE")
        val p2 = point("1002", 48.85660, 2.35220, "FREE")

        val items = clusterChangePoints(listOf(p1, p2), zoom = 17.0)

        assertEquals(1, items.size)
        val item = items.single()
        assertFalse(item.isSpatialCluster())
        assertEquals(listOf("1001", "1002"), item.points.map { it.supportId })
        assertEquals(setOf("ORANGE", "FREE"), item.operators.toSet())
    }

    @Test
    fun `zoomed out treats co-located supports as single site rather than spatial cluster`() {
        val p1 = point("1001", 48.85660, 2.35220, "ORANGE")
        val p2 = point("1002", 48.85660, 2.35220, "SFR")

        val items = clusterChangePoints(listOf(p1, p2), zoom = 12.0)

        assertEquals(1, items.size)
        val item = items.single()
        assertFalse(item.isSpatialCluster())
        assertEquals(2, item.points.size)
    }

    @Test
    fun `zoomed out groups distant nearby sites into spatial cluster`() {
        val p1 = point("1001", 48.8566, 2.3522, "ORANGE")
        val p2 = point("1002", 48.8580, 2.3540, "BOUYGUES")

        val items = clusterChangePoints(listOf(p1, p2), zoom = 12.0)

        assertEquals(1, items.size)
        assertTrue(items.single().isSpatialCluster())
    }

    @Test
    fun `active operator filter hides non-matching operators on multi-operator site`() {
        val multiOpPoint = ChangeMapPoint(
            supportId = "2001",
            latitude = 48.8566,
            longitude = 2.3522,
            department = "75",
            address = "2 Rue Test",
            changes = listOf(
                ChangeDetailItem(stationId = "STA_O", code = "SYSTEM_ADDED", op = "ORANGE", system = "NR 3500"),
                ChangeDetailItem(stationId = "STA_S", code = "SYSTEM_ADDED", op = "SFR", system = "LTE 1800")
            )
        )
        val filter = ChangesFilterState(operators = setOf("ORANGE"))

        assertTrue(ChangesFilterHelper.matches(multiOpPoint, filter))
        assertEquals(listOf("ORANGE"), ChangesFilterHelper.matchingOperators(multiOpPoint, filter))

        val clustered = clusterChangePoints(listOf(multiOpPoint), zoom = 14.0, filter = filter)
        assertEquals(1, clustered.size)
        assertEquals(listOf("ORANGE"), clustered.single().operators)
        // Le point complet est conservé pour permettre l'affichage grisé dans la fiche
        assertEquals(2, clustered.single().points.single().changes.size)
    }

    @Test
    fun `groupChanges keeps non-matching changes after matching ones`() {
        val changes = listOf(
            ChangeDetailItem(stationId = "STA_S", code = "SYSTEM_ADDED", op = "SFR", system = "LTE 1800"),
            ChangeDetailItem(stationId = "STA_O", code = "SYSTEM_ADDED", op = "ORANGE", system = "NR 3500")
        )
        val filter = ChangesFilterState(operators = setOf("ORANGE"))

        val grouped = groupChanges(changes, filter)
        assertEquals(2, grouped.size)
        assertEquals("ORANGE", grouped[0].op)
        assertTrue(grouped[0].matchesFilter)
        assertEquals("SFR", grouped[1].op)
        assertFalse(grouped[1].matchesFilter)
    }
}
