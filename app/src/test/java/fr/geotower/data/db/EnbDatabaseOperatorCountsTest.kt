package fr.geotower.data.db

import fr.geotower.data.db.EnbDatabaseOperatorCounts.EnbMncTechnologyCounts
import fr.geotower.data.db.EnbDatabaseOperatorCounts.EnbSourceOperatorRow
import org.junit.Assert.assertEquals
import org.junit.Test

class EnbDatabaseOperatorCountsTest {

    @Test
    fun combinesAllMncsOfAnOperatorAndKeepsTechnologiesSeparate() {
        val counts = EnbDatabaseOperatorCounts.aggregateOperatorCounts(
            sourceRows = listOf(
                EnbSourceOperatorRow(208, "FREE MOBILE", listOf(15, 16)),
                EnbSourceOperatorRow(208, "ORANGE", listOf(1)),
                EnbSourceOperatorRow(340, "ORANGE CARAÏBE", listOf(1)),
            ),
            countsByMccMnc = mapOf(
                (208 to 15) to EnbMncTechnologyCounts(enbCount = 10, gnbCount = 2),
                (208 to 16) to EnbMncTechnologyCounts(enbCount = 3, gnbCount = 1),
                (208 to 1) to EnbMncTechnologyCounts(enbCount = 20, gnbCount = 4),
                (340 to 1) to EnbMncTechnologyCounts(enbCount = 79, gnbCount = 0),
            ),
        )

        assertEquals(
            listOf(
                EnbOperatorCount("FREE MOBILE", enbCount = 13, gnbCount = 3),
                EnbOperatorCount("ORANGE", enbCount = 20, gnbCount = 4),
                EnbOperatorCount("ORANGE CARAÏBE", enbCount = 79, gnbCount = 0),
            ),
            counts,
        )
    }

    @Test
    fun mergesDuplicateSourceRowsWithoutDoubleCountingTheirMncs() {
        val counts = EnbDatabaseOperatorCounts.aggregateOperatorCounts(
            sourceRows = listOf(
                EnbSourceOperatorRow(208, "ORANGE", listOf(1, 2)),
                EnbSourceOperatorRow(208, "ORANGE", listOf(2)),
            ),
            countsByMccMnc = mapOf(
                (208 to 1) to EnbMncTechnologyCounts(enbCount = 5),
                (208 to 2) to EnbMncTechnologyCounts(gnbCount = 7),
            ),
        )

        assertEquals(listOf(EnbOperatorCount("ORANGE", 5, 7)), counts)
    }
}
