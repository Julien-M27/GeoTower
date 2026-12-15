package fr.geotower.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OperatorZonesTest {

    @Test
    fun detectsEachOverseasTerritoryAndItsPresentOperators() {
        val guadeloupe = OperatorZones.detectOverseasZone(16.2415, -61.5331)
        assertNotNull(guadeloupe)
        assertEquals(OverseasZoneId.GUADELOUPE, guadeloupe?.id)
        assertEquals(
            listOf(
                OperatorColors.ORANGE_KEY,
                OperatorColors.DIGICEL_KEY,
                OperatorColors.FREE_CARAIBE_KEY,
                OperatorColors.OUTREMER_TELECOM_KEY
            ),
            guadeloupe?.operatorKeys
        )

        val martinique = OperatorZones.detectOverseasZone(14.6161, -61.0588)
        assertEquals(OverseasZoneId.MARTINIQUE, martinique?.id)

        val guyane = OperatorZones.detectOverseasZone(4.9224, -52.3135)
        assertEquals(OverseasZoneId.GUYANE, guyane?.id)

        val saintMartin = OperatorZones.detectOverseasZone(18.0675, -63.0825)
        assertEquals(OverseasZoneId.SAINT_MARTIN_BARTHELEMY, saintMartin?.id)
        assertTrue(OperatorColors.DAUPHIN_TELECOM_KEY in saintMartin!!.operatorKeys)
        assertTrue(OperatorColors.UTS_CARAIBE_KEY in saintMartin.operatorKeys)

        val reunion = OperatorZones.detectOverseasZone(-20.8823, 55.4504)
        assertEquals(OverseasZoneId.REUNION, reunion?.id)
        assertEquals(
            listOf(
                OperatorColors.ORANGE_KEY,
                OperatorColors.SRR_KEY,
                OperatorColors.TELCO_OI_KEY,
                OperatorColors.ZEOP_KEY
            ),
            reunion?.operatorKeys
        )

        val mayotte = OperatorZones.detectOverseasZone(-12.7806, 45.2278)
        assertEquals(OverseasZoneId.MAYOTTE, mayotte?.id)
        assertEquals(
            listOf(
                OperatorColors.ORANGE_KEY,
                OperatorColors.SRR_KEY,
                OperatorColors.TELCO_OI_KEY,
                OperatorColors.MAORE_MOBILE_KEY
            ),
            mayotte?.operatorKeys
        )

        val spm = OperatorZones.detectOverseasZone(46.7738, -56.1763)
        assertEquals(OverseasZoneId.SAINT_PIERRE_MIQUELON, spm?.id)
        assertEquals(
            listOf(OperatorColors.SPM_TELECOM_KEY, OperatorColors.GLOBALTEL_KEY),
            spm?.operatorKeys
        )

        val nc = OperatorZones.detectOverseasZone(-22.2758, 166.4580)
        assertEquals(OverseasZoneId.NOUVELLE_CALEDONIE, nc?.id)
        assertEquals(listOf(OperatorColors.OPT_NC_KEY), nc?.operatorKeys)

        val pf = OperatorZones.detectOverseasZone(-17.5516, -149.5585)
        assertEquals(OverseasZoneId.POLYNESIE_FRANCAISE, pf?.id)
        assertEquals(
            listOf(
                OperatorColors.ONATI_KEY,
                OperatorColors.PMT_VODAFONE_KEY,
                OperatorColors.VITI_KEY
            ),
            pf?.operatorKeys
        )

        val wf = OperatorZones.detectOverseasZone(-13.2833, -176.1833)
        assertEquals(OverseasZoneId.WALLIS_FUTUNA, wf?.id)
        assertEquals(listOf(OperatorColors.SPT_KEY), wf?.operatorKeys)
    }

    @Test
    fun returnsNullForMetropoleAndInvalidCoordinates() {
        assertNull(OperatorZones.detectOverseasZone(48.8566, 2.3522))
        assertNull(OperatorZones.detectOverseasZone(null, 2.3522))
        assertNull(OperatorZones.detectOverseasZone(48.8566, null))
        assertNull(OperatorZones.detectOverseasZone(Double.NaN, 2.3522))
    }

    @Test
    fun overseasGroupsCoverAllOverseasOperatorsWithoutDuplicates() {
        val groupedKeys = OperatorZones.overseasGroups.flatMap { it.operatorKeys }
        val expectedKeys = OperatorColors.overseas.map { it.key }
        assertEquals(expectedKeys.size, groupedKeys.size)
        assertEquals(expectedKeys.toSet(), groupedKeys.toSet())
    }
}
