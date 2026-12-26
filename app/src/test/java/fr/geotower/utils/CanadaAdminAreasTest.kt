package fr.geotower.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CanadaAdminAreasTest {

    @Test
    fun matchesCodesAndBilingualNames() {
        val qcByCode = CanadaAdminAreas.match("QC")
        assertNotNull(qcByCode)
        assertEquals(FrenchAdminAreas.Kind.PROVINCE, qcByCode!!.kind)
        assertEquals("QC", qcByCode.code)
        assertEquals(listOf("QC"), qcByCode.departmentCodes)

        assertEquals("QC", CanadaAdminAreas.match("quebec")?.code)
        assertEquals("QC", CanadaAdminAreas.match("province:Québec")?.code)
        assertEquals("BC", CanadaAdminAreas.match("British Columbia")?.code)
        assertEquals("BC", CanadaAdminAreas.match("Colombie-Britannique")?.code)
        assertEquals("PE", CanadaAdminAreas.match("PEI")?.code)
        assertEquals("NT", CanadaAdminAreas.match("NWT")?.code)
        assertNull(CanadaAdminAreas.match("dept:QC"))
    }

    @Test
    fun suggestsProvincesAndReturnsReference() {
        assertTrue(CanadaAdminAreas.isProvinceCode("on"))
        assertFalse(CanadaAdminAreas.isProvinceCode("35"))

        val suggestions = CanadaAdminAreas.suggest("que", limit = 2)
        assertEquals(listOf("QC", "BC"), suggestions.map { it.code })

        val ref = CanadaAdminAreas.referenceFor("QC")
        assertNotNull(ref)
        assertEquals("Québec", ref!!.name)
        assertEquals("2024", ref.populationYear)
    }

    @Test
    fun inseeRangeIsolatesTwoLetterProvinceCode() {
        assertEquals("QC" to "QD", FrenchAdminAreas.inseeRange("QC"))
    }
}
