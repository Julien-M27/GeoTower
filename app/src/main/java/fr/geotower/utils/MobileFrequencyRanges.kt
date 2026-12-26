package fr.geotower.utils

import java.util.Locale

/**
 * Référentiel unique des bandes de fréquences mobiles (2G/3G/4G/5G, France & Canada)
 * et utilitaires de normalisation/correspondance de plages spectrales (ex. "3490-3560 MHz").
 */
object MobileFrequencyRanges {

    val spectrumRangeRegex: Regex = Regex(
        """([0-9]+(?:[.,][0-9]+)?)\s*-\s*([0-9]+(?:[.,][0-9]+)?)\s*([a-zA-Z]*Hz)?""",
        RegexOption.IGNORE_CASE
    )

    private data class BandRange(val bandMhz: Int, val lowMhz: Double, val highMhz: Double)

    private val bandRangesByGeneration: Map<Int, List<BandRange>> = mapOf(
        5 to listOf(
            BandRange(600, 600.0, 699.0),
            BandRange(700, 700.0, 790.0),
            BandRange(850, 824.0, 894.0),
            BandRange(1400, 1427.0, 1518.0),
            BandRange(1900, 1850.0, 1919.0),
            BandRange(2000, 2000.0, 2020.0),
            BandRange(2100, 1920.0, 2180.0),
            BandRange(2600, 2500.0, 2690.0),
            BandRange(3500, 3300.0, 3700.0),
            BandRange(3800, 3700.1, 3980.0),
            BandRange(4200, 3980.1, 4200.0),
            BandRange(26000, 24000.0, 27500.0)
        ),
        4 to listOf(
            BandRange(600, 600.0, 699.0),
            BandRange(700, 700.0, 790.0),
            BandRange(800, 791.0, 862.0),
            BandRange(850, 824.0, 894.0),
            BandRange(900, 880.0, 960.0),
            BandRange(1800, 1710.0, 1880.0),
            BandRange(1900, 1850.0, 1919.0),
            BandRange(2100, 1920.0, 2170.0),
            BandRange(2300, 2300.0, 2400.0),
            BandRange(2600, 2500.0, 2690.0),
            BandRange(3500, 3400.0, 3700.0)
        ),
        3 to listOf(
            BandRange(850, 824.0, 894.0),
            BandRange(900, 880.0, 960.0),
            BandRange(1900, 1850.0, 1919.0),
            BandRange(2100, 1920.0, 2170.0)
        ),
        2 to listOf(
            BandRange(850, 824.0, 894.0),
            BandRange(900, 880.0, 960.0),
            BandRange(1800, 1710.0, 1880.0),
            BandRange(1900, 1850.0, 1990.0)
        )
    )

    private val bandValuesByGeneration: Map<Int, Set<Int>> =
        bandRangesByGeneration.mapValues { (_, ranges) -> ranges.mapTo(LinkedHashSet()) { it.bandMhz } }

    fun valuesForGeneration(gen: Int): Set<Int> = bandValuesByGeneration[gen] ?: emptySet()

    fun valuesFromRanges(gen: Int, rawRanges: String): Set<Int> {
        if (rawRanges.isBlank()) return emptySet()
        return spectrumRangeRegex.findAll(rawRanges)
            .flatMap { match ->
                val start = normalizeToMhz(match.groupValues[1], match.groupValues[3])
                val end = normalizeToMhz(match.groupValues[2], match.groupValues[3])
                valuesForRange(gen, start, end).asSequence()
            }
            .toSet()
    }

    fun normalizeToMhz(value: String, unit: String): Double? {
        val number = value.replace(',', '.').toDoubleOrNull() ?: return null
        val normalizedUnit = unit.lowercase(Locale.ROOT)
        return when {
            normalizedUnit.contains("ghz") -> number * 1000.0
            normalizedUnit.contains("khz") -> number / 1000.0
            normalizedUnit.contains("hz") && !normalizedUnit.contains("mhz") -> number / 1_000_000.0
            else -> number
        }
    }

    fun valuesForRange(gen: Int, start: Double?, end: Double?): Set<Int> {
        if (start == null || end == null) return emptySet()
        val ranges = bandRangesByGeneration[gen] ?: return emptySet()
        val min = minOf(start, end)
        val max = maxOf(start, end)
        return buildSet {
            for (band in ranges) {
                if (min <= band.highMhz && max >= band.lowMhz) {
                    add(band.bandMhz)
                }
            }
        }
    }

    fun rangeOverlaps(start: Double, end: Double, low: Double, high: Double): Boolean {
        val min = minOf(start, end)
        val max = maxOf(start, end)
        return min <= high && max >= low
    }
}
