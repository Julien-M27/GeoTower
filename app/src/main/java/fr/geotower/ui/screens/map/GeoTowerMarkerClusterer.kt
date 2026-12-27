package fr.geotower.ui.screens.map

import android.content.Context
import android.graphics.Canvas
import android.graphics.Point
import android.view.MotionEvent
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import kotlin.math.floor

/**
 * Groupe de marqueurs fusionnés à l'écran (remplacement léger de StaticCluster d'osmbonuspack).
 */
class GeoTowerStaticCluster(
    val position: GeoPoint
) {
    private val items = ArrayList<Marker>()
    var marker: Marker? = null

    val size: Int get() = items.size

    fun add(marker: Marker) {
        items.add(marker)
    }

    fun getItem(index: Int): Marker = items[index]
}

/**
 * Clusterer grille léger en pixels écran (remplacement direct de RadiusMarkerClusterer
 * d'osmbonuspack, sans dépendance externe).
 */
open class GeoTowerMarkerClusterer(
    protected val context: Context
) : Overlay() {

    val items: ArrayList<Marker> = ArrayList()
    private var radiusPx: Int = 100
    private var lastZoomLevel: Double = Double.NaN
    private var isInvalidated: Boolean = true
    private var clusters: List<GeoTowerStaticCluster> = emptyList()

    fun setRadius(radiusPx: Int) {
        val clamped = radiusPx.coerceAtLeast(1)
        if (this.radiusPx != clamped) {
            this.radiusPx = clamped
            isInvalidated = true
        }
    }

    fun invalidate() {
        isInvalidated = true
    }

    open fun buildClusterMarker(cluster: GeoTowerStaticCluster, mapView: MapView): Marker {
        return Marker(mapView).apply {
            position = cluster.position
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        }
    }

    private fun rebuildClustersIfNeeded(mapView: MapView) {
        val zoom = mapView.zoomLevelDouble
        if (!isInvalidated && zoom == lastZoomLevel) return
        lastZoomLevel = zoom
        isInvalidated = false

        if (items.isEmpty()) {
            clusters = emptyList()
            return
        }

        val projection = mapView.projection
        val cellSize = radiusPx.coerceAtLeast(1)
        val grid = HashMap<Long, GeoTowerStaticCluster>(items.size)
        val pt = Point()

        for (i in 0 until items.size) {
            val item = items[i]
            projection.toPixels(item.position, pt)
            val cellX = floor(pt.x.toDouble() / cellSize).toLong()
            val cellY = floor(pt.y.toDouble() / cellSize).toLong()
            val cellKey = (cellX shl 32) xor (cellY and 0xFFFFFFFFL)
            val cluster = grid.getOrPut(cellKey) {
                GeoTowerStaticCluster(GeoPoint(item.position.latitude, item.position.longitude))
            }
            cluster.add(item)
        }

        val result = ArrayList<GeoTowerStaticCluster>(grid.size)
        for (cluster in grid.values) {
            if (cluster.size == 1) {
                cluster.marker = cluster.getItem(0)
            } else {
                var latSum = 0.0
                var lonSum = 0.0
                for (i in 0 until cluster.size) {
                    val pos = cluster.getItem(i).position
                    latSum += pos.latitude
                    lonSum += pos.longitude
                }
                val centered = GeoTowerStaticCluster(
                    GeoPoint(latSum / cluster.size, lonSum / cluster.size)
                )
                for (i in 0 until cluster.size) {
                    centered.add(cluster.getItem(i))
                }
                centered.marker = buildClusterMarker(centered, mapView)
                result.add(centered)
                continue
            }
            result.add(cluster)
        }
        clusters = result
    }

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow) return
        rebuildClustersIfNeeded(mapView)
        for (i in 0 until clusters.size) {
            clusters[i].marker?.draw(canvas, mapView, false)
        }
    }

    override fun onSingleTapConfirmed(e: MotionEvent, mapView: MapView): Boolean {
        for (i in clusters.lastIndex downTo 0) {
            val m = clusters[i].marker ?: continue
            if (m.onSingleTapConfirmed(e, mapView)) return true
        }
        return false
    }

    override fun onLongPress(e: MotionEvent, mapView: MapView): Boolean {
        for (i in clusters.lastIndex downTo 0) {
            val m = clusters[i].marker ?: continue
            if (m.onLongPress(e, mapView)) return true
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent, mapView: MapView): Boolean {
        for (i in clusters.lastIndex downTo 0) {
            val m = clusters[i].marker ?: continue
            if (m.onTouchEvent(event, mapView)) return true
        }
        return false
    }
}
