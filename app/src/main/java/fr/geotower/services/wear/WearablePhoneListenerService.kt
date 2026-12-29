package fr.geotower.services.wear

import android.location.Location
import android.util.Log
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import fr.geotower.data.db.AppDatabase
import fr.geotower.data.models.WearNearbySiteRawRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max

/**
 * Service d'arrière-plan écoutant les requêtes provenant de la montre Wear OS.
 * Lorsque la montre demande les antennes à proximité en mode "Base locale téléphone",
 * ce service interroge la base Room (SQLite) ANFR et lui renvoie un JSON compact.
 */
class WearablePhoneListenerService : WearableListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        private const val TAG = "WearablePhoneListener"
        const val PATH_REQUEST_NEARBY = "/geotower/request_nearby"
        const val PATH_RESPONSE_NEARBY = "/geotower/response_nearby"
        const val PATH_PING_PHONE = "/geotower/ping_phone"
        const val PATH_PONG_PHONE = "/geotower/pong_phone"
        private const val KM_PER_LAT_DEGREE = 111.0
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        val senderNodeId = messageEvent.sourceNodeId

        if (messageEvent.path == PATH_PING_PHONE) {
            Log.d(TAG, "Ping reçu de la montre ($senderNodeId), réponse pong envoyée")
            serviceScope.launch {
                runCatching {
                    Wearable.getMessageClient(this@WearablePhoneListenerService)
                        .sendMessage(senderNodeId, PATH_PONG_PHONE, byteArrayOf(1))
                        .await()
                }
            }
            return
        }

        if (messageEvent.path != PATH_REQUEST_NEARBY) {
            super.onMessageReceived(messageEvent)
            return
        }

        val payload = String(messageEvent.data, Charsets.UTF_8)
        fr.geotower.utils.AppLogger.d(TAG, "Requête reçue de la montre (${payload.length} octets)")

        serviceScope.launch {
            try {
                val jsonReq = JSONObject(payload)
                val lat = jsonReq.getDouble("lat")
                val lon = jsonReq.getDouble("lon")
                if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                    throw IllegalArgumentException("Invalid coordinates")
                }
                val radiusKm = if (jsonReq.has("radiusKm") && !jsonReq.isNull("radiusKm")) {
                    val rawRadius = jsonReq.optDouble("radiusKm", Double.NaN)
                    if (rawRadius.isFinite() && rawRadius > 0.0) rawRadius.coerceAtLeast(0.1) else null
                } else {
                    null
                }
                val limit = jsonReq.optInt("limit", 15).coerceIn(1, 50)

                val resultsJson = queryNearbyTowers(lat, lon, radiusKm, limit)
                val responseBytes = resultsJson.toByteArray(Charsets.UTF_8)

                Wearable.getMessageClient(this@WearablePhoneListenerService)
                    .sendMessage(senderNodeId, PATH_RESPONSE_NEARBY, responseBytes)
                    .await()

                fr.geotower.utils.AppLogger.d(TAG, "Réponse envoyée à la montre : ${resultsJson.length} octets")
            } catch (e: Exception) {
                Log.e(TAG, "Erreur lors du traitement de la requête Wearable", e)
                try {
                    val errorJson = JSONObject().apply {
                        put("error", "Erreur interne")
                    }.toString()
                    Wearable.getMessageClient(this@WearablePhoneListenerService)
                        .sendMessage(senderNodeId, PATH_RESPONSE_NEARBY, errorJson.toByteArray(Charsets.UTF_8))
                        .await()
                } catch (sendErr: Exception) {
                    Log.e(TAG, "Échec de l'envoi du message d'erreur", sendErr)
                }
            }
        }
    }

    private suspend fun queryNearbyTowers(
        centerLat: Double,
        centerLon: Double,
        radiusKm: Double?,
        limit: Int
    ): String {
        val targetCountry = fr.geotower.data.db.DatabaseCountry.forCoordinates(centerLat, centerLon)
        val repo = (applicationContext as? fr.geotower.GeoTowerApp)?.repository
        val rawRows = if (
            repo != null &&
            fr.geotower.data.config.RemoteFeatureFlags.isFeatureEnabled(fr.geotower.data.config.RemoteFeatureFlags.Features.LIVE_API_FR_NEARBY) &&
            fr.geotower.data.api.LiveDatabaseStatus.isInUse(applicationContext, targetCountry)
        ) {
            val liveLimit = (limit * 6).coerceIn(25, 300)
            val liveSites = repo.getNearest(centerLat, centerLon, liveLimit)
            val ids = liveSites.map { it.idAnfr }.distinct()
            val techById = runCatching { repo.getTechniqueSummariesByIds(ids) }.getOrDefault(emptyMap())
            val physById = runCatching { repo.getPhysiqueSummariesByIds(ids) }.getOrDefault(emptyMap())
            val communeByCode = resolveCommuneNames(
                targetCountry,
                liveSites.mapNotNull { it.codeInsee?.trim() }.filter { it.isNotEmpty() }.distinct()
            )
            liveSites.map { site ->
                val tech = techById[site.idAnfr]
                val phys = physById[site.idAnfr]?.firstOrNull()
                val rawCode = site.codeInsee?.trim()
                val resolvedCommune = rawCode?.let { communeByCode[it] }
                    ?: if (targetCountry == fr.geotower.data.db.DatabaseCountry.CA) rawCode else null
                WearNearbySiteRawRow(
                    idAnfr = site.idAnfr,
                    idSupport = phys?.idSupport,
                    operateur = site.operateur,
                    latitude = site.latitude,
                    longitude = site.longitude,
                    azimuts = site.azimuts,
                    codeInsee = site.codeInsee,
                    commune = resolvedCommune,
                    adresse = tech?.adresse,
                    natureSupport = phys?.natureSupport,
                    hauteur = phys?.hauteur,
                    techMask = site.techMask,
                    bandMask = site.bandMask
                )
            }
        } else {
            val dao = AppDatabase.getDatabase(applicationContext, targetCountry).geoTowerDao()
            val safeCos = max(0.1, abs(cos(Math.toRadians(centerLat))))
            if (radiusKm != null) {
                val offsetLat = radiusKm / KM_PER_LAT_DEGREE
                val offsetLon = offsetLat / safeCos
                dao.getWearNearbySiteRows(
                    minLat = centerLat - offsetLat,
                    maxLat = centerLat + offsetLat,
                    minLon = centerLon - offsetLon,
                    maxLon = centerLon + offsetLon
                )
            } else {
                var found: List<WearNearbySiteRawRow> = emptyList()
                for (searchRadius in listOf(5.0, 20.0, 50.0, 200.0)) {
                    val offsetLat = searchRadius / KM_PER_LAT_DEGREE
                    val offsetLon = offsetLat / safeCos
                    val rows = dao.getWearNearbySiteRows(
                        minLat = centerLat - offsetLat,
                        maxLat = centerLat + offsetLat,
                        minLon = centerLon - offsetLon,
                        maxLon = centerLon + offsetLon
                    )
                    if (rows.isNotEmpty()) {
                        found = rows
                        break
                    }
                }
                if (found.isEmpty() && repo != null) {
                    val liveLimit = (limit * 6).coerceIn(25, 300)
                    val nearestSites = dao.getNearestActiveLocalisations(centerLat, centerLon, liveLimit)
                    val ids = nearestSites.map { it.idAnfr }.distinct()
                    val techById = runCatching { repo.getTechniqueSummariesByIds(ids) }.getOrDefault(emptyMap())
                    val physById = runCatching { repo.getPhysiqueSummariesByIds(ids) }.getOrDefault(emptyMap())
                    val communeByCode = resolveCommuneNames(
                        targetCountry,
                        nearestSites.mapNotNull { it.codeInsee?.trim() }.filter { it.isNotEmpty() }.distinct()
                    )
                    found = nearestSites.map { site ->
                        val tech = techById[site.idAnfr]
                        val phys = physById[site.idAnfr]?.firstOrNull()
                        val rawCode = site.codeInsee?.trim()
                        val resolvedCommune = rawCode?.let { communeByCode[it] }
                            ?: if (targetCountry == fr.geotower.data.db.DatabaseCountry.CA) rawCode else null
                        WearNearbySiteRawRow(
                            idAnfr = site.idAnfr,
                            idSupport = phys?.idSupport,
                            operateur = site.operateur,
                            latitude = site.latitude,
                            longitude = site.longitude,
                            azimuts = site.azimuts,
                            codeInsee = site.codeInsee,
                            commune = resolvedCommune,
                            adresse = tech?.adresse,
                            natureSupport = phys?.natureSupport,
                            hauteur = phys?.hauteur,
                            techMask = site.techMask,
                            bandMask = site.bandMask
                        )
                    }
                }
                found
            }
        }

        val hsAnfrIds = runCatching {
            (applicationContext as? fr.geotower.GeoTowerApp)?.repository?.getSitesHs()
                ?.map { it.idAnfr.trim().trimStart('0') }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                .orEmpty()
        }.getOrDefault(emptySet())

        val resultsArray = FloatArray(2)

        data class RowWithDistance(
            val row: WearNearbySiteRawRow,
            val distance: Float,
            val bearing: Float
        )

        val candidates = rawRows.mapNotNull { row ->
            val siteKey = "${Math.round(row.latitude * 10000.0)}_${Math.round(row.longitude * 10000.0)}"
            val opKeys = fr.geotower.data.hidden.HiddenSitesStore.operatorKeysFor(row.operateur)
            if (fr.geotower.data.hidden.HiddenSitesStore.isHidden(applicationContext, siteKey, opKeys)) {
                return@mapNotNull null
            }
            val lat = row.latitude
            val lon = row.longitude
            Location.distanceBetween(centerLat, centerLon, lat, lon, resultsArray)
            val distance = resultsArray[0]
            val bearing = (resultsArray[1] + 360f) % 360f
            if (radiusKm == null || distance <= radiusKm * 1000.0) {
                RowWithDistance(row, distance, bearing)
            } else {
                null
            }
        }

        // Regroupement par support physique :
        // 1. id_support si présent et non vide
        // 2. sinon regroupement géographique très fin par coordonnées arrondies (~11 mètres)
        val groupedSupports = candidates.groupBy { item ->
            val idSup = item.row.idSupport?.trim()
            if (!idSup.isNullOrEmpty()) {
                "SUP_$idSup"
            } else {
                val latRound = Math.round(item.row.latitude * 10000.0)
                val lonRound = Math.round(item.row.longitude * 10000.0)
                "GEO_${latRound}_${lonRound}"
            }
        }

        val supportItems = groupedSupports.values.map { group ->
            val first = group.first()
            val minDistance = group.minOf { it.distance }
            val bearing = first.bearing

            // Adresse réelle : technique.adresse et ref_commune.nom (jamais "Code Insee")
            val street = group.mapNotNull { it.row.adresse?.trim() }.firstOrNull { it.isNotBlank() }
            val city = group.mapNotNull { it.row.commune?.trim() }.firstOrNull { it.isNotBlank() }
            val resolvedAddress = when {
                street != null && city != null -> {
                    if (street.contains(city, ignoreCase = true)) street else "$street, $city"
                }
                street != null -> street
                city != null -> city
                else -> "Site télécom"
            }

            // Type de support physique réel (ref_nature)
            val resolvedNature = group.mapNotNull { it.row.natureSupport?.trim() }
                .firstOrNull { it.isNotBlank() && !it.startsWith("Code Nature") }
                ?: group.mapNotNull { it.row.natureSupport?.trim() }.firstOrNull { it.isNotBlank() }
                ?: "Pylône autostable"

            // Hauteur du support réel
            val resolvedHeight = group.mapNotNull { it.row.hauteur?.toInt() }.firstOrNull { it > 0 } ?: 30

            // Regroupement des opérateurs présents sur ce support
            val opGroups = group.groupBy { it.row.operateur?.trim() ?: "Inconnu" }
            val operatorsList = opGroups.map { (opName, opRows) ->
                var combinedTech = 0
                var combinedBands = 0
                val azimuthsSet = linkedSetOf<Int>()

                for (opRow in opRows) {
                    combinedTech = combinedTech or (opRow.row.techMask ?: 0)
                    combinedBands = combinedBands or (opRow.row.bandMask ?: 0)
                    opRow.row.azimuts?.split(",", ";")?.forEach { azStr ->
                        azStr.replace("°", "").trim().toIntOrNull()?.let { azimuthsSet.add(it) }
                    }
                }

                val liveOrder = fr.geotower.utils.AppConfig.resolveOrderForScreen(fr.geotower.utils.ScreenPageTarget.LIVE_MONITOR)
                val techString = fr.geotower.utils.BandFormatter.formatTechnologies(combinedTech, liveOrder)
                val bandsString = fr.geotower.utils.BandFormatter.formatBands(combinedBands, combinedTech, liveOrder)
                val azSorted = azimuthsSet.sorted()

                OperatorNearbyItem(
                    name = opName,
                    technologies = techString,
                    bands = if (bandsString.isNotBlank()) bandsString else "4G / 5G",
                    azimuths = azSorted,
                    techMask = combinedTech,
                    bandMask = combinedBands
                )
            }.sortedBy { getOperatorPriority(it.name) }

            val primaryOp = operatorsList.firstOrNull()?.name ?: "Inconnu"
            val allTechs = operatorsList.flatMap { it.technologies.split("/", ",") }
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(", ")
                .ifEmpty { "4G / 5G" }

            val supportId = group.mapNotNull { it.row.idSupport?.trim() }.firstOrNull { it.isNotBlank() }
                ?: first.row.idAnfr
            val hasOutage = group.any { it.row.idAnfr.trim().trimStart('0') in hsAnfrIds }

            TowerNearbyItem(
                id = supportId,
                operator = primaryOp,
                distanceMeters = minDistance.toInt(),
                bearingDegrees = bearing.toInt(),
                technologies = allTechs,
                address = resolvedAddress,
                latitude = first.row.latitude,
                longitude = first.row.longitude,
                supportType = resolvedNature,
                supportHeight = resolvedHeight,
                hasOutage = hasOutage,
                operators = operatorsList
            )
        }.sortedBy { it.distanceMeters }.take(limit)

        val jsonArray = JSONArray()
        for (item in supportItems) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("operator", item.operator)
                put("distanceMeters", item.distanceMeters)
                put("bearingDegrees", item.bearingDegrees)
                put("technologies", item.technologies)
                put("address", item.address)
                put("latitude", item.latitude)
                put("longitude", item.longitude)
                put("supportType", item.supportType)
                put("supportHeight", item.supportHeight)
                put("hs", item.hasOutage)

                val opsArr = JSONArray()
                for (op in item.operators) {
                    val opObj = JSONObject().apply {
                        put("name", op.name)
                        put("tech", op.technologies)
                        put("bands", op.bands)
                        put("tm", op.techMask)
                        put("bm", op.bandMask)
                        put("az", op.azimuths.joinToString(","))
                        val azArr = JSONArray()
                        op.azimuths.forEach { azArr.put(it) }
                        put("azimuths", azArr)
                    }
                    opsArr.put(opObj)
                }
                put("operators", opsArr)
            }
            jsonArray.put(obj)
        }

        return JSONObject().apply {
            put("source", "phone_db")
            put("towers", jsonArray)
        }.toString()
    }

    private fun resolveCommuneNames(
        country: fr.geotower.data.db.DatabaseCountry,
        codes: List<String>
    ): Map<String, String> {
        if (codes.isEmpty() || country == fr.geotower.data.db.DatabaseCountry.CA) return emptyMap()
        return runCatching {
            val db = AppDatabase.getDatabase(applicationContext, country).openHelper.readableDatabase
            val map = HashMap<String, String>()
            codes.chunked(200).forEach { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                db.query(
                    "SELECT code_insee, nom FROM ref_commune WHERE code_insee IN ($placeholders)",
                    chunk.toTypedArray()
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val code = cursor.getString(0)?.trim()
                        val nom = cursor.getString(1)?.trim()
                        if (!code.isNullOrEmpty() && !nom.isNullOrEmpty()) {
                            map[code] = nom
                        }
                    }
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun getOperatorPriority(name: String): Int {
        val key = fr.geotower.utils.OperatorColors.keyFor(name)
        val idx = if (key != null) fr.geotower.utils.OperatorColors.orderedKeys.indexOf(key) else -1
        return if (idx >= 0) idx + 1 else 99
    }

    private data class OperatorNearbyItem(
        val name: String,
        val technologies: String,
        val bands: String,
        val azimuths: List<Int>,
        val techMask: Int,
        val bandMask: Int
    )

    private data class TowerNearbyItem(
        val id: String,
        val operator: String,
        val distanceMeters: Int,
        val bearingDegrees: Int,
        val technologies: String,
        val address: String,
        val latitude: Double,
        val longitude: Double,
        val supportType: String,
        val supportHeight: Int?,
        val hasOutage: Boolean,
        val operators: List<OperatorNearbyItem>
    )
}
