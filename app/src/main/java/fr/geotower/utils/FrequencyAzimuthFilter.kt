package fr.geotower.utils

import java.util.Locale
import kotlin.math.roundToInt

private data class RadioBandKey(
    val gen: Int,
    val value: Int
)

fun filteredAzimuthsForFrequencySelection(
    detailsFrequences: String?,
    filter: FrequencyFilterSelection,
    detailsAzimutsFrequences: String? = null
): String? {
    if (detailsFrequences.isNullOrBlank() || filter.isFullyEnabled) return null

    val selectedAzimuths = linkedSetOf<Int>()
    var hasSelectedFrequencyLine = false
    val azimuthsBySystem = detailsAzimutsFrequences?.let { FrequencyAzimuths.decode(it) }.orEmpty()
    detailsFrequences.lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .forEach { line ->
            val parts = line.split("|").map { it.trim() }
            val rawFrequency = parts.getOrNull(0).orEmpty()
            val physDetails = parts.getOrNull(3).orEmpty()
            if (rawFrequency.isBlank()) return@forEach

            val matchesSelectedBand = radioBandKeysFromRawDetails(rawFrequency)
                .any { key -> filter.matchesBand(key.gen, key.value) }
            if (!matchesSelectedBand) return@forEach

            hasSelectedFrequencyLine = true
            val mobileAzimuths = extractMobileAzimuths(physDetails)
            if (mobileAzimuths.isNotEmpty()) {
                selectedAzimuths.addAll(mobileAzimuths)
            } else if (azimuthsBySystem.isNotEmpty()) {
                val sysName = FrequencyAzimuths.normalizeSystem(rawFrequency.substringBefore(":").trim())
                azimuthsBySystem.entries
                    .filter { FrequencyAzimuths.normalizeSystem(it.key) == sysName }
                    .forEach { selectedAzimuths.addAll(it.value) }
            }
        }

    return selectedAzimuths
        .takeIf { it.isNotEmpty() }
        ?.sorted()
        ?.joinToString(",")
        ?: if (hasSelectedFrequencyLine) "" else null
}

private fun radioBandKeysFromRawDetails(rawFrequency: String): Set<RadioBandKey> {
    val systemName = rawFrequency.substringBefore(":").trim().uppercase(Locale.ROOT)
    val gen = when {
        systemName.contains("5G") || systemName.contains("NR") -> 5
        systemName.contains("4G") || systemName.contains("LTE") -> 4
        systemName.contains("3G") || systemName.contains("UMTS") -> 3
        systemName.contains("2G") || systemName.contains("GSM") -> 2
        else -> 0
    }
    if (gen !in 2..5) return emptySet()

    val knownValues = MobileFrequencyRanges.valuesForGeneration(gen)
    val systemNumbers = numberRegex.findAll(systemName)
        .mapNotNull { it.value.toIntOrNull() }
        .toList()
    val systemValue = systemNumbers
        .filter { it in knownValues }
        .maxOrNull()
        ?: if (gen == 5 && systemNumbers.contains(26)) 26000 else null

    if (systemValue != null) return setOf(RadioBandKey(gen, systemValue))

    return MobileFrequencyRanges.valuesFromRanges(gen, rawFrequency.substringAfter(":", ""))
        .map { value -> RadioBandKey(gen, value) }
        .toSet()
}

private fun extractMobileAzimuths(physDetails: String): Set<Int> {
    val explicitMatches = azimuthWithUnitRegex.findAll(physDetails)
        .mapNotNull { match -> normalizeAzimuth(match.groupValues.getOrNull(1)) }
        .toSet()
    if (explicitMatches.isNotEmpty()) return explicitMatches

    val valueNearTypeSeparator = physDetails
        .substringAfter(":", "")
        .substringBefore("(")
        .trim()
        .takeIf { it.isNotBlank() }
        ?: return emptySet()

    return numberRegex.findAll(valueNearTypeSeparator)
        .mapNotNull { match -> normalizeAzimuth(match.value) }
        .toSet()
}

private fun normalizeAzimuth(rawValue: String?): Int? {
    val value = rawValue
        ?.replace(',', '.')
        ?.toDoubleOrNull()
        ?.roundToInt()
        ?: return null
    if (value !in 0..360) return null
    return if (value == 360) 0 else value
}

private val numberRegex = Regex("""[0-9]+(?:[.,][0-9]+)?""")
private val azimuthWithUnitRegex = Regex(
    "([0-9]{1,3}(?:[.,][0-9]+)?)\\s*(?:\\u00B0|\\u00C2\\u00B0|deg(?:res|ree|rees)?|degrees?)",
    RegexOption.IGNORE_CASE
)
