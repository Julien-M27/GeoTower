package fr.geotower.ui.screens.map

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Point
import android.view.MotionEvent
import androidx.core.graphics.ColorUtils
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.ui.screens.fh.FhOperatorResolver
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapClusterStrengthProfile
import fr.geotower.utils.OperatorColors
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.Projection
import org.osmdroid.views.overlay.Overlay
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Rayon d'azimut précalculé pour le rendu batché en dézoom.
 */
internal data class ZoomedOutAzimuthRay(
    val dx: Float,
    val dy: Float,
    val colorInt: Int,
    val isFh: Boolean
)

/**
 * Site échantillonné pour l'overlay d'azimuts en dézoom.
 */
internal data class ZoomedOutAzimuthSite(
    val lat: Double,
    val lon: Double,
    val mx: Double,
    val my: Double,
    val dotColorInt: Int,
    val isHs: Boolean,
    val rays: List<ZoomedOutAzimuthRay>,
    val antennas: List<LocalisationEntity>
)

/**
 * Paramètres de budget et d'échantillonnage spatial pour le rendu d'azimuts en dézoom.
 */
internal object ZoomedOutAzimuthLod {
    const val FULL_MARKER_THRESHOLD = 250

    fun maxSitesForZoom(zoom: Double, isEco: Boolean): Int {
        val base = when {
            zoom < 7.0 -> 250
            zoom < 8.5 -> 450
            zoom < 10.5 -> 750
            else -> 1_100
        }
        return if (isEco) (base * 0.55).roundToInt().coerceAtLeast(150) else base
    }

    /**
     * Échantillonne une liste de sites (déjà filtrés) sur une grille Mercator 2D pour conserver
     * une couverture géographique homogène sur tout le viewport sans dépasser [maxSites].
     */
    fun <T> sampleSpatially(
        items: List<T>,
        maxSites: Int,
        latOf: (T) -> Double,
        lonOf: (T) -> Double,
        hasPriority: (T) -> Boolean
    ): List<T> {
        if (items.size <= maxSites || maxSites <= 0) return items

        var minMx = Double.POSITIVE_INFINITY
        var maxMx = Double.NEGATIVE_INFINITY
        var minMy = Double.POSITIVE_INFINITY
        var maxMy = Double.NEGATIVE_INFINITY

        val coords = ArrayList<Pair<Double, Double>>(items.size)
        for (i in items.indices) {
            val item = items[i]
            val mx = FhOperatorResolver.mercatorX(lonOf(item))
            val my = FhOperatorResolver.mercatorY(latOf(item))
            coords.add(mx to my)
            if (mx < minMx) minMx = mx
            if (mx > maxMx) maxMx = mx
            if (my < minMy) minMy = my
            if (my > maxMy) maxMy = my
        }

        val spanX = (maxMx - minMx).coerceAtLeast(1e-7)
        val spanY = (maxMy - minMy).coerceAtLeast(1e-7)
        val aspect = (spanX / spanY).coerceIn(0.25, 4.0)
        val gridCols = sqrt(maxSites * aspect).roundToInt().coerceAtLeast(1)
        val gridRows = (maxSites.toDouble() / gridCols).roundToInt().coerceAtLeast(1)
        val totalCells = gridCols * gridRows

        // On trie d'abord pour privilégier les sites qui ont des azimuts à afficher.
        val orderedIndices = ArrayList<Int>(items.size)
        for (i in items.indices) {
            if (hasPriority(items[i])) orderedIndices.add(i)
        }
        for (i in items.indices) {
            if (!hasPriority(items[i])) orderedIndices.add(i)
        }

        val cellCounts = IntArray(totalCells)
        val picked = BooleanArray(items.size)
        val result = ArrayList<T>(maxSites)

        var maxPerCell = 1
        while (result.size < maxSites && maxPerCell <= 2) {
            var addedInPass = 0
            for (idx in orderedIndices) {
                if (result.size >= maxSites) break
                if (picked[idx]) continue
                val (mx, my) = coords[idx]
                val cx = (((mx - minMx) / spanX) * gridCols).toInt().coerceIn(0, gridCols - 1)
                val cy = (((my - minMy) / spanY) * gridRows).toInt().coerceIn(0, gridRows - 1)
                val cell = cy * gridCols + cx
                if (cellCounts[cell] < maxPerCell) {
                    cellCounts[cell]++
                    picked[idx] = true
                    result.add(items[idx])
                    addedInPass++
                }
            }
            if (addedInPass == 0) break
            maxPerCell++
        }

        if (result.size < maxSites) {
            val remaining = orderedIndices.filter { !picked[it] }
            val needed = maxSites - result.size
            if (remaining.size <= needed) {
                for (idx in remaining) {
                    result.add(items[idx])
                }
            } else {
                val step = remaining.size.toDouble() / needed
                var cursor = 0.0
                while (result.size < maxSites && cursor < remaining.size) {
                    result.add(items[remaining[cursor.toInt()]])
                    cursor += step
                }
            }
        }

        return result
    }
}

/**
 * Overlay Canvas haute performance pour afficher les traits d'azimut en mode dézoomé
 * (équivalent du LOD de la carte FH) : transformation affine Mercator -> écran et
 * rendu batché par couleur d'opérateur via [Canvas.drawLines].
 */
internal class ZoomedOutAzimuthsCanvasOverlay(
    private val density: Float,
    private val onSiteTap: (List<LocalisationEntity>) -> Unit
) : Overlay() {

    private data class RayRef(
        val site: ZoomedOutAzimuthSite,
        val dx: Float,
        val dy: Float
    )

    private data class ColorBatch(
        val colorInt: Int,
        val mobileRays: List<RayRef>,
        val fhRays: List<RayRef>,
        val dotSites: List<ZoomedOutAzimuthSite>
    )

    private var sites: List<ZoomedOutAzimuthSite> = emptyList()
    private var batches: List<ColorBatch> = emptyList()

    private val geoRef = GeoPoint(0.0, 0.0)
    private val pt0 = Point()
    private val ptX = Point()
    private val ptY = Point()
    private val tapPt = Point()

    private var lineBuffer = FloatArray(DRAW_CHUNK_FLOATS)
    private var dotBuffer = FloatArray(DRAW_CHUNK_POINTS)

    private val mobileLinePaint = Paint().apply {
        style = Paint.Style.STROKE
        isAntiAlias = true
        strokeCap = Paint.Cap.ROUND
    }

    private val fhLinePaint = Paint().apply {
        style = Paint.Style.STROKE
        isAntiAlias = true
        strokeCap = Paint.Cap.BUTT
    }

    private val dotPaint = Paint().apply {
        style = Paint.Style.STROKE
        isAntiAlias = true
        strokeCap = Paint.Cap.ROUND
    }

    private val hsRingPaint = Paint().apply {
        style = Paint.Style.STROKE
        isAntiAlias = true
        color = Color.parseColor("#E53935")
    }

    fun clear() {
        if (sites.isEmpty()) return
        sites = emptyList()
        batches = emptyList()
    }

    fun setSites(newSites: List<ZoomedOutAzimuthSite>) {
        if (sites === newSites) return
        sites = newSites
        if (newSites.isEmpty()) {
            batches = emptyList()
            return
        }

        val mobileByColor = HashMap<Int, MutableList<RayRef>>()
        val fhByColor = HashMap<Int, MutableList<RayRef>>()
        val dotsByColor = HashMap<Int, MutableList<ZoomedOutAzimuthSite>>()

        for (site in newSites) {
            dotsByColor.getOrPut(site.dotColorInt) { ArrayList() }.add(site)
            for (ray in site.rays) {
                val target = if (ray.isFh) fhByColor else mobileByColor
                target.getOrPut(ray.colorInt) { ArrayList() }.add(RayRef(site, ray.dx, ray.dy))
            }
        }

        val allColors = HashSet<Int>(mobileByColor.size + fhByColor.size + dotsByColor.size)
        allColors.addAll(mobileByColor.keys)
        allColors.addAll(fhByColor.keys)
        allColors.addAll(dotsByColor.keys)

        batches = allColors.map { color ->
            ColorBatch(
                colorInt = color,
                mobileRays = mobileByColor[color].orEmpty(),
                fhRays = fhByColor[color].orEmpty(),
                dotSites = dotsByColor[color].orEmpty()
            )
        }
    }

    override fun draw(canvas: Canvas, projection: Projection) {
        val currentBatches = batches
        if (currentBatches.isEmpty()) return

        val zoom = projection.zoomLevel
        if (!AppConfig.showAzimuths.value || (zoom < 14.0 && !AppConfig.keepAzimuthsWhenZoomedOut.value)) {
            return
        }

        val bb = projection.boundingBox
        val pad = if (zoom < 7.0) 1.0 else 0.25
        val viewMinLat = bb.latSouth - pad
        val viewMaxLat = bb.latNorth + pad
        val viewMinLon = bb.lonWest - pad
        val viewMaxLon = bb.lonEast + pad

        val cLat = bb.centerLatitude
        val cLon = bb.centerLongitude
        val dLon = ((bb.lonEast - bb.lonWest) * 0.25).coerceAtLeast(1e-5)
        val dLat = ((bb.latNorth - bb.latSouth) * 0.25).coerceAtLeast(1e-5)

        val mx0 = FhOperatorResolver.mercatorX(cLon)
        val my0 = FhOperatorResolver.mercatorY(cLat)
        val dMx = FhOperatorResolver.mercatorX(cLon + dLon) - mx0
        val dMy = FhOperatorResolver.mercatorY((cLat + dLat).coerceAtMost(85.0)) - my0
        if (dMx == 0.0 || dMy == 0.0) return

        geoRef.setCoords(cLat, cLon)
        projection.toPixels(geoRef, pt0)
        geoRef.setCoords(cLat, cLon + dLon)
        projection.toPixels(geoRef, ptX)
        geoRef.setCoords((cLat + dLat).coerceAtMost(85.0), cLon)
        projection.toPixels(geoRef, ptY)

        val ox = pt0.x.toDouble()
        val oy = pt0.y.toDouble()
        val ax = (ptX.x - pt0.x) / dMx
        val ay = (ptX.y - pt0.y) / dMx
        val bx = (ptY.x - pt0.x) / dMy
        val by = (ptY.y - pt0.y) / dMy

        val symbolScale = MapClusterStrengthProfile.iconScale(AppConfig.mapClusterStrength.intValue)
            .coerceIn(0.6f, 1.8f)
        val rayLengthPx = when {
            zoom < 7.5 -> 9f
            zoom < 9.5 -> 12f
            zoom < 11.5 -> 16f
            else -> 21f
        } * density * symbolScale

        val strokePx = when {
            zoom < 7.5 -> 1.3f
            zoom < 10.0 -> 1.8f
            else -> 2.4f
        } * density * symbolScale

        val baseAlpha = when {
            zoom < 7.5 -> 175
            zoom < 10.0 -> 205
            else -> 235
        }

        val dotDiameterPx = when {
            zoom < 7.5 -> 3.0f
            zoom < 10.0 -> 4.0f
            else -> 5.2f
        } * density * symbolScale

        mobileLinePaint.strokeWidth = strokePx
        mobileLinePaint.isAntiAlias = zoom >= 9.0
        mobileLinePaint.strokeCap = if (zoom >= 9.0) Paint.Cap.ROUND else Paint.Cap.BUTT

        fhLinePaint.strokeWidth = (strokePx * 0.72f).coerceAtLeast(1f)
        fhLinePaint.isAntiAlias = zoom >= 9.5

        dotPaint.strokeWidth = dotDiameterPx
        dotPaint.isAntiAlias = zoom >= 8.5

        val showFh = AppConfig.showTechnoFH.value
        val hsRadiusPx = dotDiameterPx * 0.85f
        hsRingPaint.strokeWidth = 1.4f * density

        for (b in currentBatches.indices) {
            val batch = currentBatches[b]

            // 1. Traits FH (plus discrets, en arrière-plan)
            if (showFh && batch.fhRays.isNotEmpty()) {
                fhLinePaint.color = ColorUtils.setAlphaComponent(batch.colorInt, (baseAlpha * 0.65f).roundToInt())
                val fhLen = rayLengthPx * 0.82f
                drawRaysBatch(canvas, batch.fhRays, fhLen, fhLinePaint, viewMinLat, viewMaxLat, viewMinLon, viewMaxLon, mx0, my0, ox, oy, ax, ay, bx, by)
            }

            // 2. Traits d'azimuts mobiles
            if (batch.mobileRays.isNotEmpty()) {
                mobileLinePaint.color = ColorUtils.setAlphaComponent(batch.colorInt, baseAlpha)
                drawRaysBatch(canvas, batch.mobileRays, rayLengthPx, mobileLinePaint, viewMinLat, viewMaxLat, viewMinLon, viewMaxLon, mx0, my0, ox, oy, ax, ay, bx, by)
            }

            // 3. Points d'ancrage des sites
            if (batch.dotSites.isNotEmpty()) {
                dotPaint.color = ColorUtils.setAlphaComponent(batch.colorInt, 240)
                var pointCount = 0
                val dotSites = batch.dotSites
                for (i in dotSites.indices) {
                    val site = dotSites[i]
                    if (site.lat < viewMinLat || site.lat > viewMaxLat ||
                        site.lon < viewMinLon || site.lon > viewMaxLon
                    ) {
                        continue
                    }
                    val dx = site.mx - mx0
                    val dy = site.my - my0
                    val x = (ox + dx * ax + dy * bx).toFloat()
                    val y = (oy + dx * ay + dy * by).toFloat()

                    dotBuffer[pointCount++] = x
                    dotBuffer[pointCount++] = y
                    if (pointCount >= DRAW_CHUNK_POINTS) {
                        canvas.drawPoints(dotBuffer, 0, pointCount, dotPaint)
                        pointCount = 0
                    }

                    if (site.isHs) {
                        canvas.drawCircle(x, y, hsRadiusPx, hsRingPaint)
                    }
                }
                if (pointCount > 0) {
                    canvas.drawPoints(dotBuffer, 0, pointCount, dotPaint)
                }
            }
        }
    }

    @Suppress("LongParameterList")
    private fun drawRaysBatch(
        canvas: Canvas,
        rays: List<RayRef>,
        rayLen: Float,
        paint: Paint,
        viewMinLat: Double,
        viewMaxLat: Double,
        viewMinLon: Double,
        viewMaxLon: Double,
        mx0: Double,
        my0: Double,
        ox: Double,
        oy: Double,
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double
    ) {
        var count = 0
        for (i in rays.indices) {
            val ray = rays[i]
            val site = ray.site
            if (site.lat < viewMinLat || site.lat > viewMaxLat ||
                site.lon < viewMinLon || site.lon > viewMaxLon
            ) {
                continue
            }
            val dx = site.mx - mx0
            val dy = site.my - my0
            val sx = (ox + dx * ax + dy * bx).toFloat()
            val sy = (oy + dx * ay + dy * by).toFloat()

            lineBuffer[count++] = sx
            lineBuffer[count++] = sy
            lineBuffer[count++] = sx + ray.dx * rayLen
            lineBuffer[count++] = sy + ray.dy * rayLen

            if (count >= DRAW_CHUNK_FLOATS) {
                canvas.drawLines(lineBuffer, 0, count, paint)
                count = 0
            }
        }
        if (count > 0) {
            canvas.drawLines(lineBuffer, 0, count, paint)
        }
    }

    override fun onSingleTapConfirmed(e: MotionEvent, mapView: MapView): Boolean {
        val currentSites = sites
        if (currentSites.isEmpty()) return false
        val zoom = mapView.zoomLevelDouble
        if (!AppConfig.showAzimuths.value || (zoom < 14.0 && !AppConfig.keepAzimuthsWhenZoomedOut.value)) {
            return false
        }

        val tapX = e.x
        val tapY = e.y
        val maxTapDistPx = 22f * density
        val projection = mapView.projection ?: return false

        var bestSite: ZoomedOutAzimuthSite? = null
        var bestDist = maxTapDistPx
        for (i in currentSites.indices) {
            val site = currentSites[i]
            geoRef.setCoords(site.lat, site.lon)
            projection.toPixels(geoRef, tapPt)
            val dist = hypot((tapPt.x - tapX).toDouble(), (tapPt.y - tapY).toDouble()).toFloat()
            if (dist < bestDist) {
                bestDist = dist
                bestSite = site
            }
        }

        if (bestSite != null) {
            onSiteTap(bestSite.antennas)
            return true
        }
        return false
    }

    companion object {
        private const val DRAW_CHUNK_FLOATS = 4096
        private const val DRAW_CHUNK_POINTS = 2048

        fun buildSite(
            filteredSiteAntennas: List<LocalisationEntity>,
            isHs: Boolean,
            defaultOperatorKey: String?,
            primaryColor: Int,
            includeFh: Boolean
        ): ZoomedOutAzimuthSite {
            val mainAntenna = filteredSiteAntennas.first()
            val angleToOperatorsMobile = HashMap<Float, MutableSet<String>>()
            val angleToOperatorsFh = HashMap<Float, MutableSet<String>>()
            val allOpKeys = LinkedHashSet<String>()

            for (antenna in filteredSiteAntennas) {
                val opKeys = OperatorColors.keysFor(antenna.operateur)
                if (opKeys.isEmpty()) continue
                allOpKeys.addAll(opKeys)

                if (!antenna.azimuts.isNullOrBlank()) {
                    antenna.azimuts.split(",").forEach { token ->
                        token.trim().toFloatOrNull()?.let { az ->
                            angleToOperatorsMobile.getOrPut(az) { HashSet() }.addAll(opKeys)
                        }
                    }
                }
                if (includeFh && !antenna.azimutsFh.isNullOrBlank()) {
                    antenna.azimutsFh.split(",").forEach { token ->
                        token.trim().toFloatOrNull()?.let { az ->
                            angleToOperatorsFh.getOrPut(az) { HashSet() }.addAll(opKeys)
                        }
                    }
                }
            }

            fun pickMainColor(keys: Set<String>): Int {
                if (defaultOperatorKey != null && defaultOperatorKey in keys) {
                    return OperatorColors.colorIntForKey(defaultOperatorKey, fallback = primaryColor)
                }
                val first = OperatorColors.orderedKeys.firstOrNull { it in keys } ?: keys.firstOrNull()
                return if (first != null) {
                    OperatorColors.colorIntForKey(first, fallback = primaryColor)
                } else {
                    primaryColor
                }
            }

            val rays = ArrayList<ZoomedOutAzimuthRay>(angleToOperatorsMobile.size + angleToOperatorsFh.size)
            angleToOperatorsMobile.forEach { (az, opKeys) ->
                val rad = Math.toRadians(az - 90.0)
                rays.add(
                    ZoomedOutAzimuthRay(
                        dx = cos(rad).toFloat(),
                        dy = sin(rad).toFloat(),
                        colorInt = pickMainColor(opKeys),
                        isFh = false
                    )
                )
            }
            angleToOperatorsFh.forEach { (az, opKeys) ->
                val rad = Math.toRadians(az - 90.0)
                rays.add(
                    ZoomedOutAzimuthRay(
                        dx = cos(rad).toFloat(),
                        dy = sin(rad).toFloat(),
                        colorInt = pickMainColor(opKeys),
                        isFh = true
                    )
                )
            }

            return ZoomedOutAzimuthSite(
                lat = mainAntenna.latitude,
                lon = mainAntenna.longitude,
                mx = FhOperatorResolver.mercatorX(mainAntenna.longitude),
                my = FhOperatorResolver.mercatorY(mainAntenna.latitude),
                dotColorInt = pickMainColor(allOpKeys),
                isHs = isHs,
                rays = rays,
                antennas = filteredSiteAntennas
            )
        }
    }
}
