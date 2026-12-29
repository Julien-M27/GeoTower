package fr.geotower.assistant

import android.content.Context
import android.location.Location
import fr.geotower.R
import fr.geotower.data.AnfrRepository
import fr.geotower.data.models.LocalisationEntity
import java.util.Locale
import kotlin.math.roundToInt

class AntennaVoiceQueryHandler(
    private val repository: AnfrRepository,
    private val locationHelper: DeviceLocationHelper,
    private val context: Context? = null
) {

    /**
     * Recherche les antennes les plus proches et prépare le texte parlé pour l'assistant vocal.
     */
    suspend fun queryNearestAntennas(
        operatorFilter: String? = null,
        limit: Int = 1
    ): Pair<List<AntennaQueryResult>, String> {
        val userLocation = locationHelper.getLastKnownLocation()
        if (userLocation == null) {
            val missingLocationMsg = context?.getString(R.string.voice_location_unavailable)
                ?: "Position géographique indisponible. Vérifiez que la localisation est activée."
            return emptyList<AntennaQueryResult>() to missingLocationMsg
        }

        val cleanedOp = cleanOperatorFilter(operatorFilter)
        val safeLimit = limit.coerceAtLeast(1)
        val entities = fetchSites(cleanedOp, userLocation.latitude, userLocation.longitude, safeLimit)

        if (entities.isEmpty()) {
            val emptyMsg = if (cleanedOp != null) {
                context?.getString(R.string.voice_no_antenna_operator, cleanedOp)
                    ?: "Aucune antenne $cleanedOp active trouvée à proximité dans la base locale GeoTower."
            } else {
                context?.getString(R.string.voice_no_antenna)
                    ?: "Aucune antenne active trouvée à proximité dans la base locale GeoTower."
            }
            return emptyList<AntennaQueryResult>() to emptyMsg
        }

        val results = entities.map { entity ->
            val distanceMeters = computeDistanceMeters(
                userLocation.latitude, userLocation.longitude,
                entity.latitude, entity.longitude
            )
            val bearing = computeBearing(
                userLocation.latitude, userLocation.longitude,
                entity.latitude, entity.longitude
            )
            val directionLabel = getCardinalDirection(bearing, context)
            val techs = extractTechnologies(entity.techMask)
            val unknownOperator = context?.getString(R.string.common_unknown_operator) ?: "Opérateur inconnu"
            val opName = entity.operateur?.ifBlank { unknownOperator } ?: unknownOperator

            val sentence = buildSpokenSentence(
                operatorName = opName,
                distanceMeters = distanceMeters,
                directionLabel = directionLabel,
                technologies = techs,
                context = context
            )

            AntennaQueryResult(
                idAnfr = entity.idAnfr,
                operator = opName,
                distanceMeters = distanceMeters,
                directionLabel = directionLabel,
                technologies = techs,
                latitude = entity.latitude,
                longitude = entity.longitude,
                spokenSentence = sentence
            )
        }

        val primaryResponse = results.first().spokenSentence
        return results to primaryResponse
    }

    private suspend fun fetchSites(
        operatorFilter: String?,
        lat: Double,
        lon: Double,
        limit: Int
    ): List<LocalisationEntity> {
        return if (!operatorFilter.isNullOrBlank()) {
            repository.getNearestActiveByOperator(
                operatorName = operatorFilter,
                lat = lat,
                lon = lon,
                limit = limit
            )
        } else {
            repository.getNearest(
                lat = lat,
                lon = lon,
                limit = limit
            )
        }
    }

    companion object {
        fun cleanOperatorFilter(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val lower = raw.trim().lowercase()
            return when {
                lower.contains("free cara") -> "Free Caraibe"
                lower.contains("free") -> "Free"
                lower.contains("orange") -> "Orange"
                lower.contains("sfr cara") -> "Outremer"
                lower.contains("sfr") -> "SFR"
                lower.contains("bouygues") || lower.contains("bytel") -> "Bouygues"
                lower.contains("digicel") -> "Digicel"
                lower.contains("outremer") || lower.contains("omt") -> "Outremer"
                lower.contains("uts") -> "UTS Caraibe"
                lower.contains("dauphin") -> "Dauphin"
                lower.contains("srr") -> "SRR"
                lower.contains("telco") || lower.contains("only") -> "Telco OI"
                lower.contains("zeop") -> "ZEOP"
                lower.contains("maore") || lower.contains("maoré") -> "Maore"
                lower.contains("spm") -> "SPM"
                lower.contains("globaltel") -> "Globaltel"
                lower.contains("opt") || lower.contains("caledon") || lower.contains("calédon") -> "OPT"
                lower.contains("onati") -> "ONATi"
                lower.contains("pmt") || lower.contains("vodafone") -> "PMT"
                lower.contains("viti") || lower.contains("ora") -> "Ora"
                lower.contains("spt") -> "SPT"
                else -> null
            }
        }

        fun computeDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
            val results = FloatArray(1)
            Location.distanceBetween(lat1, lon1, lat2, lon2, results)
            return results[0].roundToInt()
        }

        fun computeBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
            val loc1 = Location("").apply {
                latitude = lat1
                longitude = lon1
            }
            val loc2 = Location("").apply {
                latitude = lat2
                longitude = lon2
            }
            return loc1.bearingTo(loc2)
        }

        fun getCardinalDirection(bearingDegrees: Float, context: Context? = null): String {
            val normalized = (bearingDegrees % 360f + 360f) % 360f
            return when {
                normalized >= 337.5f || normalized < 22.5f -> context?.getString(R.string.voice_dir_north) ?: "au nord"
                normalized < 67.5f -> context?.getString(R.string.voice_dir_northeast) ?: "au nord-est"
                normalized < 112.5f -> context?.getString(R.string.voice_dir_east) ?: "à l'est"
                normalized < 157.5f -> context?.getString(R.string.voice_dir_southeast) ?: "au sud-est"
                normalized < 202.5f -> context?.getString(R.string.voice_dir_south) ?: "au sud"
                normalized < 247.5f -> context?.getString(R.string.voice_dir_southwest) ?: "au sud-ouest"
                normalized < 292.5f -> context?.getString(R.string.voice_dir_west) ?: "à l'ouest"
                else -> context?.getString(R.string.voice_dir_northwest) ?: "au nord-ouest"
            }
        }

        fun extractTechnologies(techMask: Int): List<String> = buildList {
            if ((techMask and 1) != 0) add("2G")
            if ((techMask and 2) != 0) add("3G")
            if ((techMask and 4) != 0) add("4G")
            if ((techMask and 8) != 0) add("5G")
        }

        fun buildSpokenSentence(
            operatorName: String,
            distanceMeters: Int,
            directionLabel: String,
            technologies: List<String>,
            context: Context? = null
        ): String {
            val distanceStr = if (distanceMeters < 1000) {
                context?.getString(R.string.voice_distance_meters, distanceMeters) ?: "$distanceMeters mètres"
            } else {
                val locale = context?.resources?.configuration?.locales?.get(0) ?: Locale.FRANCE
                val km = String.format(locale, "%.1f", distanceMeters / 1000.0)
                context?.getString(R.string.voice_distance_km, km) ?: "$km kilomètres"
            }

            val techStr = if (technologies.isNotEmpty()) {
                val joiner = context?.getString(R.string.voice_tech_join) ?: " et "
                val joined = technologies.joinToString(joiner)
                context?.getString(R.string.voice_tech_prefix, joined) ?: " en $joined"
            } else {
                ""
            }

            return context?.getString(R.string.voice_nearest_antenna, operatorName, distanceStr, directionLabel, techStr)
                ?: "L'antenne $operatorName la plus proche se trouve à $distanceStr $directionLabel$techStr."
        }
    }
}
