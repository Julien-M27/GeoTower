package fr.geotower.utils

import fr.geotower.data.models.FrequencyDetailsCodec
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.RadioFilterMasks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BandServiceDatesTest {

    private fun testAntenna(dateService: String? = "01/04/2005") = LocalisationEntity(
        idAnfr = "123456",
        operateur = "ORANGE",
        latitude = 48.8566,
        longitude = 2.3522,
        azimuts = null,
        codeInsee = "75056",
        azimutsFh = null,
        techMask = RadioFilterMasks.TECH_2G or RadioFilterMasks.TECH_4G or RadioFilterMasks.TECH_5G or RadioFilterMasks.TECH_FH,
        bandMask = RadioFilterMasks.BAND_2G_900 or RadioFilterMasks.BAND_4G_1800 or RadioFilterMasks.BAND_5G_700 or RadioFilterMasks.BAND_5G_3500 or RadioFilterMasks.BAND_FH,
        dateService = dateService
    )

    private fun fullFilter() = FrequencyFilterSelection(
        show2G = true, show3G = true, show4G = true, show5G = true, showFh = true,
        f2G900 = true, f2G1800 = true,
        f3G900 = true, f3G2100 = true,
        f4G700 = true, f4G800 = true, f4G900 = true, f4G1800 = true, f4G2100 = true, f4G2600 = true,
        f5G700 = true, f5G1400 = true, f5G2100 = true, f5G3500 = true, f5G4200 = true, f5G26000 = true
    )

    private fun only5GFilter(f700: Boolean = true, f3500: Boolean = true) = fullFilter().copy(
        show2G = false, show3G = false, show4G = false, show5G = true, showFh = false,
        f5G600 = false, f5G700 = f700, f5G850 = false, f5G1400 = false,
        f5G1900 = false, f5G2000 = false, f5G2100 = false, f5G2600 = false,
        f5G3500 = f3500, f5G3800 = false, f5G4200 = false, f5G26000 = false
    )

    @Test
    fun parseBandServiceDatesFromText_extractsEarliestDatePerBand() {
        val text = """
            GSM 900 : 880-915 MHz | En service | 2005-04-01 | Azimut 0°
            GSM 900 : 925-960 MHz | En service | 12/06/2003 | Azimut 120°
            LTE 1800 : 1710-1785 MHz | En service | 2015-03-10 | Azimut 0°
            5G NR 700 : 703-733 MHz | En service | 2020-12-15 | Azimut 0°
            5G NR 3500 : 3490-3560 MHz | En service | 2021-06-20 | Azimut 0°
            5G NR 3500 : 3490-3560 MHz | En projet |  | Azimut 120°
            FH : 18.5-18.6 GHz | En service | 2012-08-20 | FH
        """.trimIndent()

        val dates = FrequencyDetailsCodec.parseBandServiceDatesFromText(text)
        assertEquals(20030612, dates[RadioFilterMasks.BAND_2G_900])
        assertEquals(20150310, dates[RadioFilterMasks.BAND_4G_1800])
        assertEquals(20201215, dates[RadioFilterMasks.BAND_5G_700])
        assertEquals(20210620, dates[RadioFilterMasks.BAND_5G_3500])
        assertEquals(20120820, dates[RadioFilterMasks.BAND_FH])
    }

    @Test
    fun parseBandServiceDatesFromText_fallsBackToSystemNameWhenNoRange() {
        val text = "5G NR 3500 :  | En service | 2022-01-05 | Azimut non specifie"
        val dates = FrequencyDetailsCodec.parseBandServiceDatesFromText(text)
        assertEquals(20220105, dates[RadioFilterMasks.BAND_5G_3500])
    }

    @Test
    fun earliestServiceDateForFilter_usesSiteDateWhenFilterFullyEnabled() {
        val antenna = testAntenna(dateService = "01/04/2005")
        val bandDates = mapOf(
            RadioFilterMasks.BAND_2G_900 to 20050401,
            RadioFilterMasks.BAND_5G_3500 to 20210620
        )
        assertEquals(20050401, earliestServiceDateForFilter(antenna, fullFilter(), bandDates))
    }

    @Test
    fun earliestServiceDateForFilter_usesMatchingBandDateFor5GFilter() {
        val antenna = testAntenna(dateService = "01/04/2005")
        val bandDates = mapOf(
            RadioFilterMasks.BAND_2G_900 to 20050401,
            RadioFilterMasks.BAND_5G_700 to 20201215,
            RadioFilterMasks.BAND_5G_3500 to 20210620
        )
        // Both 5G 700 and 5G 3500 selected -> earliest is 700 (2020-12-15)
        assertEquals(20201215, earliestServiceDateForFilter(antenna, only5GFilter(f700 = true, f3500 = true), bandDates))
        // Only 5G 3500 selected -> 2021-06-20
        assertEquals(20210620, earliestServiceDateForFilter(antenna, only5GFilter(f700 = false, f3500 = true), bandDates))
    }

    @Test
    fun earliestServiceDateForFilter_returnsNullWhenFilteredBandHasNoDateInDetails() {
        val antenna = testAntenna(dateService = "01/04/2005")
        val bandDates = mapOf(
            RadioFilterMasks.BAND_2G_900 to 20050401
        )
        assertNull(earliestServiceDateForFilter(antenna, only5GFilter(f700 = false, f3500 = true), bandDates))
    }

    @Test
    fun earliestServiceDateForFilter_fallsBackToSiteDateWhenNoBandDetailsLoaded() {
        val antenna = testAntenna(dateService = "01/04/2005")
        assertEquals(20050401, earliestServiceDateForFilter(antenna, only5GFilter(), null))
        assertEquals(20050401, earliestServiceDateForFilter(antenna, only5GFilter(), emptyMap()))
    }

    @Test
    fun earliestServiceDateForFilterPacked_matchesUnpackedBehavior() {
        val antenna = testAntenna(dateService = "01/04/2005")
        val packed = longArrayOf(
            FrequencyDetailsCodec.packBandServiceDate(RadioFilterMasks.BAND_2G_900, 20050401),
            FrequencyDetailsCodec.packBandServiceDate(RadioFilterMasks.BAND_5G_700, 20201215),
            FrequencyDetailsCodec.packBandServiceDate(RadioFilterMasks.BAND_5G_3500, 20210620)
        )
        assertEquals(20050401, earliestServiceDateForFilterPacked(antenna, fullFilter(), packed))
        assertEquals(20201215, earliestServiceDateForFilterPacked(antenna, only5GFilter(f700 = true, f3500 = true), packed))
        assertEquals(20210620, earliestServiceDateForFilterPacked(antenna, only5GFilter(f700 = false, f3500 = true), packed))
        assertNull(
            earliestServiceDateForFilterPacked(
                antenna,
                only5GFilter(f700 = false, f3500 = true),
                longArrayOf(FrequencyDetailsCodec.packBandServiceDate(RadioFilterMasks.BAND_2G_900, 20050401))
            )
        )
        assertEquals(20050401, earliestServiceDateForFilterPacked(antenna, only5GFilter(), null))
        assertEquals(20050401, earliestServiceDateForFilterPacked(antenna, only5GFilter(), LongArray(0)))
    }
}
