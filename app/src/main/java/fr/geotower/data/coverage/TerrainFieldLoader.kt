package fr.geotower.data.coverage

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.cos
import kotlin.math.max

/**
 * Charge la grille radiale d'altitudes autour d'un site, **une seule fois** (mutualisée par toutes
 * les antennes du site). Le réseau est injecté ([getElevations], [fetchBuildings]) pour rester
 * testable hors Android.
 *
 * Budget réseau ≈ `ceil(nbRelèvements × nbÉchantillons / [maxPointsPerRequest])` requêtes batch
 * (GET, ~300 points/requête) + 1 requête WFS (si obstacles). Le calcul par antenne ensuite est gratuit (CPU).
 */
class TerrainFieldLoader(
    private val getElevations: suspend (List<DoubleArray>) -> List<Double>,
    private val fetchBuildings: suspend (minLat: Double, minLon: Double, maxLat: Double, maxLon: Double) -> List<BuildingObstacle>,
    private val maxPointsPerRequest: Int = 300,
    private val maxConcurrentRequests: Int = 4,
    private val minRequestIntervalMs: Long = 0L
) {
    suspend fun load(
        siteLat: Double,
        siteLon: Double,
        maxRadiusM: Double,
        angularStepDeg: Double,
        sampleStepM: Double,
        includeObstacles: Boolean,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): TerrainField {
        val step = max(1.0, sampleStepM)
        val angStep = max(0.1, angularStepDeg)

        // 1) Relèvements 0..360 + distances croissantes par rayon.
        val bearings = ArrayList<Double>()
        run {
            var b = 0.0
            while (b < 360.0 - 1e-9) {
                bearings.add(b)
                b += angStep
            }
        }
        val distancesPerRay = ArrayList<Double>()
        run {
            var d = step
            while (d <= maxRadiusM + 1e-6) {
                distancesPerRay.add(d)
                d += step
            }
        }

        // 2) Liste plate de tous les points en [lon, lat] : index 0 = site, puis chaque rayon.
        val allPoints = ArrayList<DoubleArray>(1 + bearings.size * distancesPerRay.size)
        allPoints.add(doubleArrayOf(siteLon, siteLat))
        for (bearing in bearings) {
            for (d in distancesPerRay) {
                val ll = CoverageGeo.destinationPoint(siteLat, siteLon, bearing, d) // [lat, lon]
                allPoints.add(doubleArrayOf(ll[1], ll[0]))
            }
        }

        // 3 & 4) Altitudes terrain en batch + obstacles bâtis en parallèle (services IGN distincts).
        val (fetch, index) = coroutineScope {
            val buildingsDeferred = if (includeObstacles) {
                async {
                    val buildings = runCatching {
                        fetchBuildingsWithCenterPriority(siteLat, siteLon, maxRadiusM)
                    }.getOrDefault(emptyList())
                    if (buildings.isEmpty()) null else BuildingIndex(buildings)
                }
            } else {
                null
            }
            val fetchResult = fetchElevationsChunked(allPoints, onProgress)
            val buildingIndex = buildingsDeferred?.await()
            fetchResult to buildingIndex
        }
        val z = fetch.z
        val validFraction = if (z.isEmpty()) 0.0 else z.count { !it.isNaN() }.toDouble() / z.size

        // 5) Assemblage des rayons : sol terrain (+ sous-échantillonnage fin des bâtiments BD TOPO).
        // Entre deux points altimétriques IGN (40–80 m), un bâtiment de 15–50 m peut passer entre les
        // mailles. Quand l'index BD TOPO est disponible, on sonde aussi tous les ~10 m (100 % CPU,
        // zéro requête réseau) et on insère tout point surélevé par un toit.
        val siteGround = z.getOrElse(0) { Double.NaN }
        val rays = ArrayList<TerrainRay>(bearings.size)
        val obstacleSubStepM = 10.0
        var cursor = 1
        for (bearing in bearings) {
            val n = distancesPerRay.size
            if (index == null || index.isEmpty) {
                val dist = DoubleArray(n)
                val ground = DoubleArray(n)
                for (i in 0 until n) {
                    val pIdx = cursor + i
                    dist[i] = distancesPerRay[i]
                    ground[i] = z.getOrElse(pIdx) { Double.NaN }
                }
                cursor += n
                rays.add(TerrainRay(bearing, dist, ground))
            } else {
                val distList = ArrayList<Double>(n * 2)
                val groundList = ArrayList<Double>(n * 2)
                var prevD = 0.0
                var prevTerrain = siteGround
                for (i in 0 until n) {
                    val pIdx = cursor + i
                    val d = distancesPerRay[i]
                    val lon = allPoints[pIdx][0]
                    val lat = allPoints[pIdx][1]
                    val terrain = z.getOrElse(pIdx) { Double.NaN }

                    // Sondage fin entre prevD et d uniquement si les deux altitudes terrain sont connues.
                    if (!prevTerrain.isNaN() && !terrain.isNaN() && d - prevD > obstacleSubStepM) {
                        var subD = prevD + obstacleSubStepM
                        while (subD < d - 1e-3) {
                            val t = (subD - prevD) / (d - prevD)
                            val interpTerrain = prevTerrain + (terrain - prevTerrain) * t
                            val ll = CoverageGeo.destinationPoint(siteLat, siteLon, bearing, subD)
                            val surface = index.surfaceAltitude(ll[1], ll[0], interpTerrain)
                            if (surface > interpTerrain) {
                                distList.add(subD)
                                groundList.add(surface)
                            }
                            subD += obstacleSubStepM
                        }
                    }

                    distList.add(d)
                    groundList.add(
                        if (terrain.isNaN()) terrain else index.surfaceAltitude(lon, lat, terrain)
                    )
                    prevD = d
                    prevTerrain = terrain
                }
                cursor += n
                rays.add(TerrainRay(bearing, distList.toDoubleArray(), groundList.toDoubleArray()))
            }
        }

        return TerrainField(
            siteLat = siteLat,
            siteLon = siteLon,
            siteGroundM = if (siteGround.isNaN()) 0.0 else siteGround,
            rays = rays,
            sampleStepM = step,
            maxRadiusM = maxRadiusM,
            obstaclesIncluded = includeObstacles && index != null && !index.isEmpty,
            validPointFraction = validFraction,
            failedChunks = fetch.failed,
            totalChunks = fetch.total,
            sampleError = fetch.sampleError
        )
    }

    private class FetchResult(
        val z: DoubleArray,
        val failed: Int,
        val total: Int,
        val sampleError: String?
    )

    private suspend fun fetchElevationsChunked(
        points: List<DoubleArray>,
        onProgress: (Int, Int) -> Unit
    ): FetchResult = coroutineScope {
        val chunkSize = maxPointsPerRequest.coerceAtLeast(1)
        val chunks = points.indices.chunked(chunkSize)
        val total = chunks.size
        val result = DoubleArray(points.size) { Double.NaN }
        val done = AtomicInteger(0)
        val failed = AtomicInteger(0)
        val sampleError = java.util.concurrent.atomic.AtomicReference<String?>(null)
        val sem = Semaphore(maxConcurrentRequests.coerceAtLeast(1))
        val paceMutex = Mutex()
        val nextSlotMs = AtomicLong(0L)
        val awaitSlot: suspend () -> Unit = {
            if (minRequestIntervalMs > 0L) {
                paceMutex.withLock {
                    val now = System.currentTimeMillis()
                    val waitMs = nextSlotMs.get() - now
                    if (waitMs > 0L) {
                        delay(waitMs)
                    }
                    nextSlotMs.set(System.currentTimeMillis() + minRequestIntervalMs)
                }
            }
        }
        onProgress(0, total)
        chunks.map { idxList ->
            async {
                sem.withPermit {
                    currentCoroutineContext().ensureActive()
                    val sub = idxList.map { points[it] }
                    val (zs, error) = fetchChunkWithRetry(sub, awaitSlot)
                    if (zs != null) {
                        for (k in idxList.indices) {
                            result[idxList[k]] = zs.getOrElse(k) { Double.NaN }
                        }
                    } else {
                        failed.incrementAndGet()
                        if (error != null) sampleError.compareAndSet(null, error)
                    }
                    onProgress(done.incrementAndGet(), total)
                }
            }
        }.awaitAll()
        FetchResult(result, failed.get(), total, sampleError.get())
    }

    /** Une requête d'altitudes, avec quelques tentatives + backoff. Renvoie (résultat?, dernier message d'erreur?). */
    private suspend fun fetchChunkWithRetry(
        sub: List<DoubleArray>,
        awaitSlot: suspend () -> Unit
    ): Pair<List<Double>?, String?> {
        var attempt = 0
        var lastError: String? = null
        while (attempt < MAX_ATTEMPTS) {
            currentCoroutineContext().ensureActive()
            awaitSlot()
            val outcome = runCatching { getElevations(sub) }
            outcome.getOrNull()?.let { return it to null }
            lastError = outcome.exceptionOrNull()?.let { "${it::class.simpleName}: ${it.message}" }
            attempt++
            if (attempt < MAX_ATTEMPTS) {
                // 429 = rate-limit IGN : backoff long pour laisser le quota se reconstituer.
                val rateLimited = lastError?.contains("429") == true
                delay(if (rateLimited) 1500L + attempt * 1000L else 300L * attempt)
            }
        }
        return null to lastError
    }

    /**
     * Charge en priorité un carré proche autour de l'antenne (≤ 1200 m) afin d'éviter que le
     * plafond WFS (5 000 bâtiments) ne masque les bâtiments juste devant le site en zone urbaine,
     * puis complète avec les 4 quadrants si le rayon dépasse 1 200 m.
     */
    private suspend fun fetchBuildingsWithCenterPriority(
        siteLat: Double,
        siteLon: Double,
        maxRadiusM: Double
    ): List<BuildingObstacle> = coroutineScope {
        val metersPerDegLon = 111_320.0 * cos(Math.toRadians(siteLat)).coerceAtLeast(1e-6)
        val latDelta = maxRadiusM / 111_320.0
        val lonDelta = maxRadiusM / metersPerDegLon
        if (maxRadiusM <= 1200.0) {
            return@coroutineScope runCatching {
                fetchBuildings(siteLat - latDelta, siteLon - lonDelta, siteLat + latDelta, siteLon + lonDelta)
            }.getOrDefault(emptyList())
        }
        val innerLat = 1200.0 / 111_320.0
        val innerLon = 1200.0 / metersPerDegLon
        val tasks = listOf(
            async { runCatching { fetchBuildings(siteLat - innerLat, siteLon - innerLon, siteLat + innerLat, siteLon + innerLon) }.getOrDefault(emptyList()) },
            async { runCatching { fetchBuildings(siteLat, siteLon - lonDelta, siteLat + latDelta, siteLon) }.getOrDefault(emptyList()) },
            async { runCatching { fetchBuildings(siteLat, siteLon, siteLat + latDelta, siteLon + lonDelta) }.getOrDefault(emptyList()) },
            async { runCatching { fetchBuildings(siteLat - latDelta, siteLon - lonDelta, siteLat, siteLon) }.getOrDefault(emptyList()) },
            async { runCatching { fetchBuildings(siteLat - latDelta, siteLon, siteLat, siteLon + lonDelta) }.getOrDefault(emptyList()) }
        )
        tasks.awaitAll().flatten()
    }

    private companion object {
        private const val MAX_ATTEMPTS = 5
    }
}
