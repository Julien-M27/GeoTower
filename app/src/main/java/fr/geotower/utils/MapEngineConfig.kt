package fr.geotower.utils

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import org.maplibre.android.maps.Style
import kotlin.math.log2

/**
 * Configuration centrale du moteur de carte (Osmdroid vs MapLibre 2D/3D) partagée entre
 * la carte principale, les mini-cartes et les autres écrans cartographiques de l'application.
 */
object MapEngineConfig {

    const val PREF_MAP_3D_STYLE_ID = "map_3d_style_id"

    private val snapshotPostProcessors =
        java.util.Collections.synchronizedMap(java.util.WeakHashMap<org.maplibre.android.maps.MapLibreMap, (android.graphics.Bitmap) -> Unit>())

    fun registerSnapshotPostProcessor(
        map: org.maplibre.android.maps.MapLibreMap,
        processor: (android.graphics.Bitmap) -> Unit
    ) {
        snapshotPostProcessors[map] = processor
    }

    fun unregisterSnapshotPostProcessor(map: org.maplibre.android.maps.MapLibreMap) {
        snapshotPostProcessors.remove(map)
    }

    /**
     * Indique si le moteur MapLibre 2D doit être utilisé à la place d'Osmdroid
     * (requiert OpenGL ES 3, le réglage actif, et hors mode hors-ligne `.map` Mapsforge).
     */
    fun isMapLibre2DActive(effectiveProvider: Int): Boolean {
        return AppConfig.supports3DMap.value &&
            AppConfig.useMapLibre2D.value &&
            effectiveProvider != 4
    }

    /**
     * Décalage de niveau de zoom entre Osmdroid (tuiles 256px physiques) et MapLibre (tuiles 512dp).
     */
    fun zoomOffset(context: Context): Double {
        return 1.0 + log2(context.resources.displayMetrics.density.toDouble().coerceAtLeast(1.0))
    }

    fun osmZoomToMapLibre(osmZoom: Double, context: Context): Double {
        return (osmZoom - zoomOffset(context)).coerceIn(2.0, 20.0)
    }

    fun mapLibreZoomToOsm(mapLibreZoom: Double, context: Context): Double {
        return (mapLibreZoom + zoomOffset(context)).coerceIn(2.0, 21.0)
    }

    /**
     * Résout l'URI de style vectoriel OpenFreeMap selon la préférence utilisateur (`map_3d_style_id`)
     * ou le style clair/sombre courant.
     */
    fun resolveVectorStyleUri(prefs: SharedPreferences, ignStyle: Int): String {
        val styleId = prefs.getInt(PREF_MAP_3D_STYLE_ID, -1)
        return resolveVectorStyleUri(styleId, ignStyle)
    }

    fun resolveVectorStyleUri(styleId: Int, ignStyle: Int): String {
        val effectiveId = if (styleId != -1) styleId else if (ignStyle == 1) 1 else 0
        return when (effectiveId) {
            1 -> "https://tiles.openfreemap.org/styles/dark"
            2 -> "https://tiles.openfreemap.org/styles/positron"
            3 -> "https://tiles.openfreemap.org/styles/bright"
            else -> "https://tiles.openfreemap.org/styles/liberty"
        }
    }

    /**
     * Résout l'URI de style MapLibre (vectoriel OpenFreeMap ou raster OSM/IGN/Esri/OpenTopoMap)
     * en cohérence avec les réglages de la carte principale.
     */
    fun resolveMapLibreStyleUri(
        prefs: SharedPreferences,
        effectiveProvider: Int,
        ignStyle: Int,
        forceVector: Boolean = false
    ): String {
        if (forceVector || AppConfig.mapLibreUseVector.value) {
            return resolveVectorStyleUri(prefs, ignStyle)
        }
        return resolveRasterStyleUri(effectiveProvider, ignStyle)
    }

    fun resolveMapLibreStyleUri(
        styleId: Int,
        effectiveProvider: Int,
        ignStyle: Int,
        forceVector: Boolean = false
    ): String {
        if (forceVector || AppConfig.mapLibreUseVector.value) {
            return resolveVectorStyleUri(styleId, ignStyle)
        }
        return resolveRasterStyleUri(effectiveProvider, ignStyle)
    }

    internal fun resolveRasterStyleUri(effectiveProvider: Int, ignStyle: Int): String {
        return when {
            effectiveProvider == 0 && ignStyle == 2 ->
                "raster:https://data.geopf.fr/wmts?SERVICE=WMTS&VERSION=1.0.0&REQUEST=GetTile&LAYER=ORTHOIMAGERY.ORTHOPHOTOS&STYLE=normal&FORMAT=image/jpeg&TILEMATRIXSET=PM&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}"
            effectiveProvider == 0 ->
                "raster:https://data.geopf.fr/wmts?SERVICE=WMTS&VERSION=1.0.0&REQUEST=GetTile&LAYER=GEOGRAPHICALGRIDSYSTEMS.PLANIGNV2&STYLE=normal&FORMAT=image/png&TILEMATRIXSET=PM&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}"
            effectiveProvider == 1 && ignStyle == 2 ->
                "raster:https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"
            effectiveProvider == 1 && ignStyle == 1 ->
                "https://tiles.openfreemap.org/styles/dark"
            effectiveProvider == 3 ->
                "raster:https://tile.opentopomap.org/{z}/{x}/{y}.png"
            else ->
                "raster:https://tile.openstreetmap.org/{z}/{x}/{y}.png"
        }
    }

    /**
     * Construit le `Style.Builder` MapLibre pour un style vectoriel ou une source raster (`raster:...`).
     */
    fun buildStyleBuilder(styleUri: String): Style.Builder {
        if (!styleUri.startsWith("raster:")) {
            return Style.Builder().fromUri(styleUri)
        }
        val tileUrl = styleUri.removePrefix("raster:")
        val escapedUrl = JSONObject.quote(tileUrl)
        val isSatellite = tileUrl.contains("ORTHOIMAGERY", ignoreCase = true) ||
            tileUrl.contains("World_Imagery", ignoreCase = true)
        val backgroundColor = if (isSatellite) "#1D241E" else "#F2EFE9"
        val rasterJson = """
            {
              "version": 8,
              "name": "GeoTower Raster",
              "sources": {
                "geotower-raster": {
                  "type": "raster",
                  "tiles": [$escapedUrl],
                  "tileSize": 256,
                  "maxzoom": 19
                }
              },
              "layers": [
                {
                  "id": "geotower-raster-background",
                  "type": "background",
                  "paint": {
                    "background-color": "$backgroundColor"
                  }
                },
                {
                  "id": "geotower-raster-layer",
                  "type": "raster",
                  "source": "geotower-raster",
                  "minzoom": 0,
                  "maxzoom": 22,
                  "paint": {
                    "raster-fade-duration": 150
                  }
                }
              ]
            }
        """.trimIndent()
        return Style.Builder().fromJson(rasterJson)
    }

    /**
     * Capture le rendu courant de la carte active (MapLibre via `snapshot()` ou Osmdroid via `draw()`).
     * Lorsque [confidential] est actif, masque les calques de position utilisateur et de mesure.
     */
    suspend fun captureMapBitmap(
        osmdroidMap: org.osmdroid.views.MapView?,
        mapLibreMap: org.maplibre.android.maps.MapLibreMap?,
        confidential: Boolean = false
    ): android.graphics.Bitmap? {
        if (mapLibreMap != null) {
            return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                val hiddenLayers = mutableListOf<Pair<org.maplibre.android.style.layers.Layer, String>>()
                if (confidential) {
                    val style = mapLibreMap.style
                    if (style != null && style.isFullyLoaded) {
                        val confidentialLayerIds = listOf(
                            "geotower-user-arrow-layer",
                            "geotower-mini-user-dot-outer-layer",
                            "geotower-mini-user-dot-inner-layer",
                            "geotower-mini-user-path-casing-layer",
                            "geotower-mini-user-path-layer",
                            "geotower-measure-lines-layer",
                            "geotower-measure-points-layer",
                            "geotower-measure-labels-layer"
                        )
                        confidentialLayerIds.forEach { layerId ->
                            val layer = style.getLayer(layerId)
                            if (layer != null) {
                                val prevVis = layer.visibility.value
                                if (prevVis != org.maplibre.android.style.layers.Property.NONE) {
                                    hiddenLayers.add(layer to prevVis)
                                    layer.setProperties(
                                        org.maplibre.android.style.layers.PropertyFactory.visibility(
                                            org.maplibre.android.style.layers.Property.NONE
                                        )
                                    )
                                }
                            }
                        }
                        if (hiddenLayers.isNotEmpty()) {
                            mapLibreMap.triggerRepaint()
                            kotlinx.coroutines.delay(50L)
                        }
                    }
                }
                try {
                    kotlinx.coroutines.withTimeoutOrNull(4000L) {
                        kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                            try {
                                mapLibreMap.snapshot { bitmap ->
                                    val postProcessor = if (confidential) null else snapshotPostProcessors[mapLibreMap]
                                    val finalBitmap = if (postProcessor != null) {
                                        val mutable = if (bitmap.isMutable) {
                                            bitmap
                                        } else {
                                            bitmap.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
                                        }
                                        try {
                                            postProcessor(mutable)
                                        } catch (_: Exception) {
                                        }
                                        mutable
                                    } else {
                                        bitmap
                                    }
                                    if (cont.isActive) {
                                        cont.resume(finalBitmap, onCancellation = null)
                                    }
                                }
                            } catch (_: Exception) {
                                if (cont.isActive) {
                                    cont.resume(null, onCancellation = null)
                                }
                            }
                        }
                    }
                } finally {
                    hiddenLayers.forEach { (layer, prevVis) ->
                        try {
                            layer.setProperties(
                                org.maplibre.android.style.layers.PropertyFactory.visibility(prevVis)
                            )
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }
        val map = osmdroidMap ?: return null
        if (map.width <= 0 || map.height <= 0) return null
        return try {
            android.graphics.Bitmap.createBitmap(
                map.width,
                map.height,
                android.graphics.Bitmap.Config.ARGB_8888
            ).also { bmp ->
                map.draw(android.graphics.Canvas(bmp))
            }
        } catch (_: Exception) {
            null
        }
    }
}
