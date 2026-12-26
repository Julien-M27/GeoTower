package fr.geotower.ui.screens.map

import fr.geotower.data.models.LocalisationEntity
import fr.geotower.utils.AppConfig
import org.osmdroid.util.GeoPoint
import java.util.Locale
import kotlin.math.cos

/**
 * Un sommet de la chaîne de mesure : soit un point fixe posé sur la carte (ou une antenne),
 * soit la position courante de l'utilisateur (« ma position »), qui se recalcule en direct.
 */
sealed class MeasureVertex {
    data class Fixed(val point: GeoPoint) : MeasureVertex()
    object CurrentLocation : MeasureVertex()
}

/**
 * Un trait de la chaîne de mesure, une fois ses sommets résolus en coordonnées : de quoi le
 * dessiner, en calculer la longueur et lui demander un itinéraire, sans retoucher la chaîne.
 */
internal data class MeasureSegment(
    val startVertex: MeasureVertex,
    val endVertex: MeasureVertex,
    val start: GeoPoint,
    val end: GeoPoint,
    /** Index du sommet d'arrivée dans la chaîne ; -1 pour le trait de fermeture de la boucle. */
    val toIndex: Int
)

/**
 * Un itinéraire demandé pour un trait de mesure. Absent du cache = pas encore calculé (le trait
 * reste direct en attendant) ; [Unavailable] = calcul impossible, le trait direct est définitif.
 */
internal sealed interface MeasureRoute {
    object Unavailable : MeasureRoute
    data class Ready(val points: List<GeoPoint>, val distanceMeters: Double) : MeasureRoute
}

internal fun encodeMeasureVertices(vertices: List<MeasureVertex>): String? {
    return vertices.takeIf { it.isNotEmpty() }?.joinToString(";") { vertex ->
        when (vertex) {
            is MeasureVertex.CurrentLocation -> "L"
            is MeasureVertex.Fixed -> "${vertex.point.latitude},${vertex.point.longitude}"
        }
    }
}

internal fun decodeMeasureVertices(encoded: String?): List<MeasureVertex> {
    if (encoded.isNullOrBlank()) return emptyList()
    return encoded.split(";").mapNotNull { token ->
        if (token == "L") {
            MeasureVertex.CurrentLocation
        } else {
            val parts = token.split(",", limit = 2)
            val latitude = parts.getOrNull(0)?.toDoubleOrNull()
            val longitude = parts.getOrNull(1)?.toDoubleOrNull()
            if (latitude != null && longitude != null) {
                MeasureVertex.Fixed(GeoPoint(latitude, longitude))
            } else {
                null
            }
        }
    }
}

/**
 * La chaîne peut être refermée en boucle si c'est un chemin ouvert unique d'au moins 3 sommets
 * (tous reliés de proche en proche, sans trou).
 */
internal fun isMeasureChainClosable(vertices: List<MeasureVertex>, linkedToPrev: List<Boolean>): Boolean =
    vertices.size >= 3 && (1 until vertices.size).all { linkedToPrev.getOrNull(it) == true }

internal fun formatMeasureDistance(dist: Double): String {
    val isMi = AppConfig.distanceUnit.intValue == 1
    return if (isMi) {
        val distMiles = dist / 1609.34
        if (distMiles < 0.1) {
            "${(dist * 3.28084).toInt()} ft"
        } else {
            String.format(Locale.US, "%.2f mi", distMiles)
        }
    } else {
        if (dist >= 1000) {
            String.format(Locale.US, "%.3f km", dist / 1000)
        } else {
            "${dist.toInt()} m"
        }
    }
}

/**
 * Les traits de la chaîne, dans l'ordre : d'abord les segments reliant deux sommets consécutifs,
 * puis le trait de fermeture si la boucle est fermée. Un sommet « ma position » encore inconnu
 * (GPS pas prêt) fait simplement disparaître les traits qui le touchent.
 */
internal fun measureSegments(
    vertices: List<MeasureVertex>,
    linkedToPrev: List<Boolean>,
    loopClosed: Boolean,
    myLocation: GeoPoint?
): List<MeasureSegment> {
    fun resolve(vertex: MeasureVertex): GeoPoint? = when (vertex) {
        is MeasureVertex.Fixed -> vertex.point
        MeasureVertex.CurrentLocation -> myLocation
    }

    val segments = mutableListOf<MeasureSegment>()
    for (index in 1 until vertices.size) {
        if (linkedToPrev.getOrNull(index) != true) continue
        val startVertex = vertices[index - 1]
        val endVertex = vertices[index]
        val start = resolve(startVertex) ?: continue
        val end = resolve(endVertex) ?: continue
        segments += MeasureSegment(startVertex, endVertex, start, end, toIndex = index)
    }

    if (loopClosed && isMeasureChainClosable(vertices, linkedToPrev)) {
        val startVertex = vertices.last()
        val endVertex = vertices.first()
        val start = resolve(startVertex)
        val end = resolve(endVertex)
        if (start != null && end != null) {
            segments += MeasureSegment(startVertex, endVertex, start, end, toIndex = -1)
        }
    }
    return segments
}

internal fun buildMeasure3DSegments(
    isMeasuringMode: Boolean,
    measuredVertices: List<MeasureVertex>,
    measuredLinkedToPrev: List<Boolean>,
    measuredLoopClosed: Boolean,
    measuredSites: Map<String, LocalisationEntity>,
    myLoc: GeoPoint?,
    profile: String?,
    routeOpt: String,
    measureRoutes: Map<String, MeasureRoute>
): List<Measure3DSegment> {
    if (!isMeasuringMode || (measuredVertices.size < 2 && measuredSites.isEmpty())) return emptyList()

    fun toSegment3D(seg: MeasureSegment, toIndex: Int): Measure3DSegment {
        val route = measureRouteAlignedOnSegment(
            seg,
            profile?.let { p -> measureRoutes[measureRouteCacheKey(seg, p, routeOpt)] } as? MeasureRoute.Ready
        )
        val pts: List<GeoPoint>
        val distMeters: Double
        if (route != null && route.points.size >= 2) {
            pts = buildList {
                add(seg.start)
                addAll(route.points)
                add(seg.end)
            }
            distMeters = route.distanceMeters
        } else {
            pts = listOf(seg.start, seg.end)
            distMeters = seg.start.distanceToAsDouble(seg.end)
        }
        val mid = pts[pts.size / 2]
        return Measure3DSegment(
            toIndex = toIndex,
            points = pts.map { it.latitude to it.longitude },
            label = formatMeasureDistance(distMeters),
            labelLat = mid.latitude,
            labelLon = mid.longitude
        )
    }

    val chainSegments = if (measuredVertices.size >= 2) {
        measureSegments(measuredVertices, measuredLinkedToPrev, measuredLoopClosed, myLoc).map { seg ->
            toSegment3D(seg, seg.toIndex)
        }
    } else {
        emptyList()
    }
    val siteSegments = if (myLoc != null && measuredSites.isNotEmpty()) {
        measuredSites.values.mapIndexed { idx, antenna ->
            val antLoc = GeoPoint(antenna.latitude, antenna.longitude)
            val seg = MeasureSegment(
                startVertex = MeasureVertex.CurrentLocation,
                endVertex = MeasureVertex.Fixed(antLoc),
                start = myLoc,
                end = antLoc,
                toIndex = -2 - idx
            )
            toSegment3D(seg, -2 - idx)
        }
    } else {
        emptyList()
    }
    return chainSegments + siteSegments
}

internal fun buildMeasure3DPoints(
    isMeasuringMode: Boolean,
    measuredVertices: List<MeasureVertex>,
    myLoc: GeoPoint?,
    anchorReady: Boolean
): List<Measure3DPoint> {
    if (!isMeasuringMode) return emptyList()
    return measuredVertices.mapIndexedNotNull { index, vertex ->
        val geo = when (vertex) {
            is MeasureVertex.Fixed -> vertex.point
            MeasureVertex.CurrentLocation -> myLoc
        } ?: return@mapIndexedNotNull null
        Measure3DPoint(
            index = index,
            latitude = geo.latitude,
            longitude = geo.longitude,
            isAnchor = index == 0 && anchorReady
        )
    }
}

/**
 * Identifie le trait dans le cache d'itinéraires (points fixes à pleine précision,
 * « ma position » réduite au marqueur `"L"`).
 */
internal fun measureRouteCacheKey(segment: MeasureSegment, profile: String, optimization: String): String {
    fun vertexKey(vertex: MeasureVertex, point: GeoPoint): String = when (vertex) {
        is MeasureVertex.Fixed -> String.format(Locale.US, "%.6f,%.6f", point.latitude, point.longitude)
        MeasureVertex.CurrentLocation -> "L"
    }
    return "$profile/$optimization|" +
        "${vertexKey(segment.startVertex, segment.start)}>${vertexKey(segment.endVertex, segment.end)}"
}

/**
 * Clé de cadence de requête : ajoute une grille d'environ 110 m autour de « ma position »
 * pour éviter de relancer une requête à chaque point GPS.
 */
internal fun measureRouteRequestKey(segment: MeasureSegment, profile: String, optimization: String): String {
    fun gridKey(vertex: MeasureVertex, point: GeoPoint): String = when (vertex) {
        is MeasureVertex.Fixed -> ""
        MeasureVertex.CurrentLocation -> String.format(Locale.US, "@%.3f,%.3f", point.latitude, point.longitude)
    }
    return measureRouteCacheKey(segment, profile, optimization) +
        gridKey(segment.startVertex, segment.start) +
        gridKey(segment.endVertex, segment.end)
}

private const val MEASURE_MAX_POINTS_PER_LINE = 2_000

/**
 * Découpe un tracé en morceaux dessinables en reprenant le dernier point du morceau précédent.
 */
internal fun measurePathChunks(path: List<GeoPoint>): List<List<GeoPoint>> {
    if (path.size <= MEASURE_MAX_POINTS_PER_LINE) return listOf(path)
    val chunks = mutableListOf<List<GeoPoint>>()
    var start = 0
    while (start < path.size - 1) {
        val end = minOf(start + MEASURE_MAX_POINTS_PER_LINE - 1, path.size - 1)
        chunks += path.subList(start, end + 1)
        start = end
    }
    return chunks
}

/** Longueur réelle d'une suite de points, segment par segment. */
internal fun measurePathLengthMeters(path: List<GeoPoint>): Double {
    var total = 0.0
    for (index in 1 until path.size) total += path[index - 1].distanceToAsDouble(path[index])
    return total
}

private data class MeasureRouteAnchor(val index: Int, val point: GeoPoint, val gapMeters: Double)

private fun measureProjectOnRoute(
    points: List<GeoPoint>,
    target: GeoPoint,
    fromIndex: Int
): MeasureRouteAnchor {
    var best = MeasureRouteAnchor(fromIndex, points[fromIndex], Double.MAX_VALUE)
    val longitudeScale = cos(Math.toRadians(target.latitude))
    for (index in fromIndex until points.size - 1) {
        val from = points[index]
        val to = points[index + 1]
        val fromX = (from.longitude - target.longitude) * longitudeScale
        val fromY = from.latitude - target.latitude
        val deltaX = (to.longitude - from.longitude) * longitudeScale
        val deltaY = to.latitude - from.latitude
        val lengthSquared = deltaX * deltaX + deltaY * deltaY
        val ratio = if (lengthSquared <= 0.0) {
            0.0
        } else {
            (-(fromX * deltaX + fromY * deltaY) / lengthSquared).coerceIn(0.0, 1.0)
        }
        val projected = GeoPoint(
            from.latitude + (to.latitude - from.latitude) * ratio,
            from.longitude + (to.longitude - from.longitude) * ratio
        )
        val gap = projected.distanceToAsDouble(target)
        if (gap < best.gapMeters) best = MeasureRouteAnchor(index, projected, gap)
    }
    return best
}

private const val MEASURE_ROUTE_REUSE_MAX_GAP_METERS = 20_000.0

/**
 * Recale un itinéraire du cache sur les extrémités vivantes du trait (position GPS en cours).
 */
internal fun measureRouteAlignedOnSegment(
    segment: MeasureSegment,
    route: MeasureRoute.Ready?
): MeasureRoute.Ready? {
    if (route == null) return null
    val liveStart = segment.startVertex == MeasureVertex.CurrentLocation
    val liveEnd = segment.endVertex == MeasureVertex.CurrentLocation
    if (!liveStart && !liveEnd) return route
    val points = route.points
    if (points.size < 2) return route

    val head = if (liveStart) measureProjectOnRoute(points, segment.start, 0) else null
    val tail = if (liveEnd) measureProjectOnRoute(points, segment.end, head?.index ?: 0) else null
    if (maxOf(head?.gapMeters ?: 0.0, tail?.gapMeters ?: 0.0) > MEASURE_ROUTE_REUSE_MAX_GAP_METERS) {
        return null
    }

    val firstKept = head?.let { it.index + 1 } ?: 0
    val lastKept = tail?.index ?: points.lastIndex
    val kept = buildList {
        head?.let { add(it.point) }
        if (firstKept <= lastKept) addAll(points.subList(firstKept, lastKept + 1))
        tail?.let { add(it.point) }
    }
    if (kept.size < 2) return null

    val path = buildList {
        add(segment.start)
        addAll(kept)
        add(segment.end)
    }
    return MeasureRoute.Ready(points = kept, distanceMeters = measurePathLengthMeters(path))
}

/**
 * Point situé à mi-longueur réelle du tracé : emplacement de l'étiquette de distance.
 */
internal fun measureLabelPosition(path: List<GeoPoint>): GeoPoint {
    if (path.size < 2) return path.first()
    val lengths = DoubleArray(path.size - 1) { path[it].distanceToAsDouble(path[it + 1]) }
    val half = lengths.sum() / 2.0
    var walked = 0.0
    for (index in lengths.indices) {
        val length = lengths[index]
        if (walked + length >= half) {
            val ratio = if (length <= 0.0) 0.0 else (half - walked) / length
            val from = path[index]
            val to = path[index + 1]
            return GeoPoint(
                from.latitude + (to.latitude - from.latitude) * ratio,
                from.longitude + (to.longitude - from.longitude) * ratio
            )
        }
        walked += length
    }
    return path[path.size / 2]
}
