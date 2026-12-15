package fr.geotower.ui.screens.car

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import androidx.car.app.CarContext
import androidx.core.content.ContextCompat
import fr.geotower.R
import fr.geotower.data.AnfrRepository
import fr.geotower.data.db.GeoTowerDatabaseValidator
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.RadioFilterMasks
import fr.geotower.data.models.isDeclaredActive
import fr.geotower.utils.AppConfig
import fr.geotower.utils.LocationHelper
import fr.geotower.utils.ScreenPageTarget
import fr.geotower.utils.parseAndSortFrequencies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val LOCATION_TIMEOUT_MS = 8_000L
private const val MAX_SITES = 25

/** Résultat commun aux vues « proximité » et « carte » d'Android Auto. */
internal sealed interface CarSitesLoadResult {
    data object Loading : CarSitesLoadResult
    data object MissingLocationPermission : CarSitesLoadResult
    data object Empty : CarSitesLoadResult
    data object DatabaseMissing : CarSitesLoadResult
    data class Error(val message: String) : CarSitesLoadResult
    data class Loaded(val sites: List<CarSiteListItem>) : CarSitesLoadResult
}

/** Charge les sites autour de la voiture et construit le modèle léger utilisé par les templates. */
internal class CarNearbySitesLoader(
    private val carContext: CarContext,
    private val repository: AnfrRepository
) {

    suspend fun load(): CarSitesLoadResult {
        if (!hasCarLocationPermission(carContext)) {
            carLog("Sites proches : permission de localisation absente")
            return CarSitesLoadResult.MissingLocationPermission
        }

        val location = getCarLocation()
            ?: return CarSitesLoadResult.Error(carContext.getString(R.string.car_location_unavailable))

        return loadAt(location)
    }

    suspend fun loadAt(location: Location): CarSitesLoadResult {
        val sites = withContext(Dispatchers.IO) {
            val rawNearest = repository.getNearest100(location.latitude, location.longitude)
            fr.geotower.data.hidden.HiddenSitesStore.filter(carContext, rawNearest)
                .toCarSiteListItems(location)
                .take(MAX_SITES)
        }

        carLog("Sites proches : ${sites.size} site(s) prêts à être affichés")
        return when {
            sites.isNotEmpty() -> CarSitesLoadResult.Loaded(sites)
            !hasUsableDatabase() -> CarSitesLoadResult.DatabaseMissing
            else -> CarSitesLoadResult.Empty
        }
    }

    private suspend fun hasUsableDatabase(): Boolean = withContext(Dispatchers.IO) {
        GeoTowerDatabaseValidator.getInstalledDatabaseStatus(carContext).state ==
            GeoTowerDatabaseValidator.LocalDatabaseState.VALID
    }

    /** Attend brièvement un point frais, puis utilise la dernière position connue si nécessaire. */
    @SuppressLint("MissingPermission")
    private suspend fun getCarLocation(): Location? {
        val startedAt = SystemClock.elapsedRealtime()
        val fresh = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            LocationHelper(carContext).getCurrentLocation()
        }
        if (fresh != null) return fresh

        carLog("Position : aucun point frais en ${SystemClock.elapsedRealtime() - startedAt} ms, repli sur la dernière connue")
        val known = withContext(Dispatchers.IO) { getLastKnownLocation() }
        if (known != null) {
            val ageMinutes = (System.currentTimeMillis() - known.time) / 60_000
            carLog("Position : dernière position connue retenue (ancienneté $ageMinutes min)")
        }
        return known
    }

    @SuppressLint("MissingPermission")
    private fun getLastKnownLocation(): Location? {
        val locationManager = carContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return locationManager.getProviders(true)
            .mapNotNull { provider -> locationManager.getLastKnownLocation(provider) }
            .maxByOrNull { it.time }
    }

    private suspend fun List<LocalisationEntity>.toCarSiteListItems(location: Location): List<CarSiteListItem> {
        val techniqueById = repository.getTechniqueDetailsByIds(map { it.idAnfr })
        val physiqueById = repository.getPhysiqueSummariesByIds(map { it.idAnfr })
        val siteAnfrLabel = carContext.getString(R.string.appstrings_site_anfr_label)
        return groupBy {
            "${java.lang.String.format(java.util.Locale.US, "%.4f", it.latitude)}_${java.lang.String.format(java.util.Locale.US, "%.4f", it.longitude)}"
        }
            .map { (_, antennas) ->
                val main = antennas.first()
                val distance = calculateCarDistance(
                    location.latitude,
                    location.longitude,
                    main.latitude,
                    main.longitude
                )
                val fullAddress = antennas.asSequence()
                    .mapNotNull { techniqueById[it.idAnfr]?.adresse?.trim()?.takeIf(String::isNotBlank) }
                    .firstOrNull()
                    ?: carContext.getString(R.string.appstrings_unknown_address)
                val addressParts = splitCarAddress(fullAddress, main.idAnfr, siteAnfrLabel)
                val techniques = antennas.mapNotNull { techniqueById[it.idAnfr] }
                val physiques = antennas.flatMap { physiqueById[it.idAnfr].orEmpty() }

                val rawAntennaOperators = antennas
                    .flatMap { it.operatorSummary(carContext).split(", ") }
                    .filter { it.isNotBlank() && it != carContext.getString(R.string.appstrings_operator_unknown) }
                    .distinct()
                val effectiveOperators = if (rawAntennaOperators.isNotEmpty()) {
                    rawAntennaOperators
                } else {
                    physiques.mapNotNull { it.proprietaire?.trim()?.takeIf(String::isNotBlank) ?: it.exploitant?.trim()?.takeIf(String::isNotBlank) }
                }
                val operators = effectiveOperators.distinct().joinToString(", ").takeIf { it.isNotBlank() }
                    ?: carContext.getString(R.string.appstrings_operator_unknown)
                val supportTypes = physiques
                    .mapNotNull { it.natureSupport?.trim()?.takeIf(String::isNotBlank) }
                    .distinct()
                val supportDetails = physiques
                    .map {
                        CarSupportInfo(
                            idSupport = it.idSupport,
                            nature = it.natureSupport?.trim()?.takeIf(String::isNotBlank),
                            owner = it.proprietaire?.trim()?.takeIf(String::isNotBlank),
                            operator = it.exploitant?.trim()?.takeIf(String::isNotBlank),
                            heightMeters = it.hauteur?.takeIf { height -> height > 0.0 },
                            azimuthsAndTypes = it.azimutsEtTypes?.trim()?.takeIf(String::isNotBlank)
                        )
                    }
                    .distinctBy {
                        listOf(it.idSupport, it.nature, it.owner, it.operator, it.heightMeters, it.azimuthsAndTypes)
                    }
                val anfrIds = antennas.map { it.idAnfr }.filter(String::isNotBlank).distinct()
                val supportIds = supportDetails.map { it.idSupport }.filter(String::isNotBlank).distinct()
                val technicalParts = antennas.flatMap {
                    listOfNotNull(
                        RadioFilterMasks.techMaskToString(it.techMask).takeIf(String::isNotBlank),
                        it.filtres,
                        it.frequences,
                        it.azimuts,
                        it.azimutsFh
                    )
                } + techniques.flatMap {
                    listOfNotNull(it.technologies, it.statut)
                }
                val technologies = extractCarTechnologies(technicalParts)
                val statusesByOperator = buildStatusesByOperator(antennas, techniqueById)
                val statuses = (antennas.mapNotNull { it.statut } +
                    techniques.mapNotNull { it.statut } +
                    statusesByOperator.values.flatten())
                    .map { it.trim() }
                    .filter(String::isNotBlank)
                    .distinct()
                val azimuths = (antennas.flatMap { listOfNotNull(it.azimuts, it.azimutsFh) } +
                    physiques.mapNotNull { it.azimutsEtTypes })
                    .map { it.trim() }
                    .filter(String::isNotBlank)
                    .distinct()
                val frequencyDetails = techniques.mapNotNull { it.detailsFrequences?.trim() }
                    .filter(String::isNotBlank)
                    .distinct()
                val frequenciesByOperator = buildFrequenciesByOperator(antennas, techniqueById)

                CarSiteListItem(
                    idAnfr = main.idAnfr,
                    title = addressParts.title,
                    subtitle = addressParts.subtitle,
                    operators = operators,
                    distanceMeters = distance,
                    latitude = main.latitude,
                    longitude = main.longitude,
                    userLatitude = location.latitude,
                    userLongitude = location.longitude,
                    antennas = antennas,
                    supportTypes = supportTypes,
                    supportDetails = supportDetails,
                    technologies = technologies,
                    statuses = statuses,
                    statusesByOperator = statusesByOperator,
                    anfrIds = anfrIds,
                    supportIds = supportIds,
                    azimuths = azimuths,
                    frequencyDetails = frequencyDetails,
                    frequenciesByOperator = frequenciesByOperator,
                    isZoneBlanche = antennas.any { it.isZb == 1 },
                    hasUndergroundSupport = antennas.any { it.hasUndergroundSupport == 1 },
                    isEntirelyProject = antennas.none { it.isDeclaredActive() }
                )
            }
            .sortedBy { it.distanceMeters }
    }

    private fun buildStatusesByOperator(
        antennas: List<LocalisationEntity>,
        techniqueById: Map<String, fr.geotower.data.models.TechniqueEntity>
    ): Map<String, List<String>> {
        val result = linkedMapOf<String, LinkedHashSet<String>>()
        val unknownOperator = carContext.getString(R.string.appstrings_operator_unknown)
        antennas.forEach { antenna ->
            val ops = antenna.operateur
                ?.split(Regex("[/,\\-]"))
                ?.map { it.trim().uppercase(java.util.Locale.ROOT) }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                ?.takeIf { it.isNotEmpty() }
                ?: listOf(unknownOperator)
            val technique = techniqueById[antenna.idAnfr]
            val freqStatuses = technique?.detailsFrequences
                ?.lineSequence()
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.mapNotNull { line -> line.split("|").getOrNull(1)?.trim()?.takeIf(String::isNotBlank) }
                ?.toList()
                .orEmpty()
            val antennaStatuses = buildList {
                addAll(freqStatuses)
                antenna.statut?.trim()?.takeIf(String::isNotBlank)?.let { add(it) }
                technique?.statut?.trim()?.takeIf(String::isNotBlank)?.let { add(it) }
            }
            if (antennaStatuses.isNotEmpty()) {
                ops.forEach { op ->
                    result.getOrPut(op) { linkedSetOf() }.addAll(antennaStatuses)
                }
            }
        }
        return result.mapValues { (_, values) ->
            values.sortedWith(compareBy<String>(
                { statusSortPriority(it) },
                { it }
            ))
        }
    }

    private fun statusSortPriority(status: String): Int {
        val lower = status.lowercase(java.util.Locale.ROOT)
        return when {
            lower.contains("en service") -> 0
            lower.contains("opérationnel") || lower.contains("operationnel") -> 1
            lower.contains("projet") -> 2
            else -> 3
        }
    }

    private fun buildFrequenciesByOperator(
        antennas: List<LocalisationEntity>,
        techniqueById: Map<String, fr.geotower.data.models.TechniqueEntity>
    ): Map<String, List<String>> {
        val rawByOperator = linkedMapOf<String, MutableList<String>>()
        val unknownOperator = carContext.getString(R.string.appstrings_operator_unknown)
        antennas.forEach { antenna ->
            val ops = antenna.operateur
                ?.split(Regex("[/,\\-]"))
                ?.map { it.trim().uppercase(java.util.Locale.ROOT) }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                ?.takeIf { it.isNotEmpty() }
                ?: listOf(unknownOperator)
            val technique = techniqueById[antenna.idAnfr]
            val freqSource = technique?.detailsFrequences?.takeIf(String::isNotBlank)
                ?: antenna.frequences?.takeIf(String::isNotBlank)
                ?: return@forEach
            ops.forEach { op ->
                rawByOperator.getOrPut(op) { mutableListOf() }.add(freqSource)
            }
        }
        val order = AppConfig.resolveOrderForScreen(ScreenPageTarget.SITE_DETAIL)
        return rawByOperator.mapValues { (_, chunks) ->
            val parsed = parseAndSortFrequencies(
                freqStr = chunks.joinToString("\n"),
                txtUnknown = "",
                txtAzimuthNotSpecified = "",
                order = order
            )
            parsed.mapNotNull { band ->
                when {
                    band.gen in 2..5 && band.value > 0 -> "${band.gen}G ${band.value}"
                    band.rawFreq.contains("FH", ignoreCase = true) ||
                        band.rawFreq.contains("FAISCEAU", ignoreCase = true) -> "FH"
                    else -> band.rawFreq.substringBefore(":").trim().takeIf(String::isNotBlank)
                }
            }.distinct()
        }.filterValues { it.isNotEmpty() }
    }

    /** Même découpe que NearEmittersScreen, avec repli sur le code postal si la virgule manque. */
    private fun splitCarAddress(fullAddress: String, idAnfr: String, siteAnfrLabel: String): CarAddressParts {
        val normalizedAddress = fullAddress.replace(Regex("\\s+"), " ").trim()
        val lastCommaIndex = normalizedAddress.lastIndexOf(',')
        if (lastCommaIndex < 0) {
            val postalMatch = Regex("\\b(?:\\d{5}|[A-Za-z]\\d[A-Za-z]\\s?\\d[A-Za-z]\\d)\\b").find(normalizedAddress)
            if (postalMatch != null && postalMatch.range.first > 0) {
                return CarAddressParts(
                    title = normalizedAddress.substring(0, postalMatch.range.first).trim(),
                    subtitle = normalizedAddress.substring(postalMatch.range.first).trim()
                )
            }
            return CarAddressParts(
                title = normalizedAddress,
                subtitle = "$siteAnfrLabel: $idAnfr"
            )
        }

        return CarAddressParts(
            title = normalizedAddress.substring(0, lastCommaIndex).trim().ifBlank { normalizedAddress },
            subtitle = normalizedAddress.substring(lastCommaIndex + 1).trim().ifBlank { "$siteAnfrLabel: $idAnfr" }
        )
    }

    private data class CarAddressParts(
        val title: String,
        val subtitle: String
    )
}

/** Même normalisation compacte que l'écran téléphone, dans l'ordre configuré par l'utilisateur. */
internal fun extractCarTechnologies(values: List<String>): List<String> {
    val text = values.joinToString(" ").uppercase(java.util.Locale.ROOT)
    val detected = buildSet {
        listOf("5G", "4G", "3G", "2G").forEach { generation ->
            if (text.contains(generation)) add(generation)
        }
        if (Regex("\\bNR\\b").containsMatchIn(text)) add("5G")
        if (Regex("\\bLTE\\b").containsMatchIn(text)) add("4G")
        if (Regex("\\bUMTS\\b").containsMatchIn(text)) add("3G")
        if (Regex("\\bGSM\\b").containsMatchIn(text)) add("2G")
        if ("FH" in text || "FAISCEAU" in text) add("FH")
    }
    if (detected.isEmpty()) return emptyList()
    val configuredOrder = AppConfig.siteTechnoOrder.value
        .map { it.trim().uppercase(java.util.Locale.ROOT) }
        .filter { it.isNotEmpty() }
    val fallbackOrder = listOf("5G", "4G", "3G", "2G", "FH")
    val ordered = buildList {
        configuredOrder.forEach { tech ->
            if (tech in detected && tech !in this) add(tech)
        }
        fallbackOrder.forEach { tech ->
            if (tech in detected && tech !in this) add(tech)
        }
    }
    return ordered
}

internal fun hasCarLocationPermission(carContext: CarContext): Boolean {
    return ContextCompat.checkSelfPermission(carContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(carContext, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
}
