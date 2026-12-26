package fr.geotower.ui.screens.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import fr.geotower.data.config.RemoteFeatureFlagConfig
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.ui.screens.speedtests.SpeedtestMapOverlay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.Marker

/**
 * Calque OsmDroid affichant les miniatures des photos SignalQuest sur les sites de la carte.
 */
class SitePhotoMapOverlay : FolderOverlay() {

    private val iconCache = object : android.util.LruCache<String, BitmapDrawable>(4 * 1024) {
        override fun sizeOf(key: String, value: BitmapDrawable): Int =
            ((value.bitmap?.allocationByteCount ?: 0) / 1024).coerceAtLeast(1)
    }

    suspend fun updateMarkers(
        context: Context,
        mapView: MapView,
        markers: List<SitePhotoMapMarker>,
        onClickMarker: (SitePhotoMapMarker) -> Unit
    ) {
        if (markers.isEmpty()) {
            if (items.isNotEmpty()) {
                items.clear()
                mapView.invalidate()
            }
            return
        }

        val drawablesByKey = withContext(Dispatchers.IO) {
            val semaphore = Semaphore(6)
            coroutineScope {
                markers.map { marker ->
                    async {
                        val cacheKey = "${marker.physicalKey}|${marker.thumbnailUrl}"
                        val cached = iconCache.get(cacheKey)
                        if (cached != null) {
                            marker.physicalKey to cached
                        } else {
                            semaphore.withPermit {
                                val bmp = buildSitePhotoMarkerBitmap(context, marker.thumbnailUrl)
                                if (bmp != null) {
                                    val drawable = BitmapDrawable(context.resources, bmp)
                                    iconCache.put(cacheKey, drawable)
                                    marker.physicalKey to drawable
                                } else {
                                    null
                                }
                            }
                        }
                    }
                }.awaitAll().filterNotNull().toMap()
            }
        }

        items.clear()
        for (siteMarker in markers) {
            val drawable = drawablesByKey[siteMarker.physicalKey] ?: continue
            val marker = Marker(mapView).apply {
                position = GeoPoint(siteMarker.latitude, siteMarker.longitude)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = drawable
                setInfoWindow(null)
                setOnMarkerClickListener { _, _ ->
                    onClickMarker(siteMarker)
                    true
                }
            }
            add(marker)
        }
        mapView.invalidate()
    }

    companion object {
        suspend fun buildSitePhotoMarkerBitmap(
            context: Context,
            thumbnailUrl: String
        ): Bitmap? {
            val targetPx = SpeedtestMapOverlay.thumbnailTargetPx(context)
            return runCatching {
                val request = ImageRequest.Builder(context)
                    .data(thumbnailUrl)
                    .size(targetPx)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                val drawable = result.drawable ?: return@runCatching null
                val sourceBitmap = (drawable as? BitmapDrawable)?.bitmap
                    ?: drawable.toBitmap(targetPx, targetPx)
                // Coil owns the cached bitmap in its memory cache, so do not recycle it.
                SpeedtestMapOverlay.buildThumbnailCardBitmap(
                    context = context,
                    thumbBitmap = sourceBitmap,
                    recycleSource = false
                )
            }.getOrNull()
        }
    }
}

internal fun visibleSitePhotoMarkersForMap(
    featureFlags: RemoteFeatureFlagConfig,
    showSitePhotoMapMarkers: Boolean,
    filteredAntennas: List<LocalisationEntity>,
    sitePhotoMarkers: List<SitePhotoMapMarker>
): List<SitePhotoMapMarker> {
    if (!showSitePhotoMapMarkers) return emptyList()
    val allowSq = featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIGNALQUEST_PHOTOS)
    val allowCf = featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.CELLULARFR_PHOTOS) &&
        featureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.CELLULARFR)
    if (!allowSq && !allowCf) return emptyList()
    if (filteredAntennas.any { it.idAnfr.startsWith("CLUSTER_") }) return emptyList()
    return sitePhotoMarkers
}

@Composable
internal fun SitePhotoMapEffects(
    context: Context,
    viewModel: MapViewModel,
    sitePhotoOverlay: SitePhotoMapOverlay,
    mapViewRef: MapView?,
    enabled: Boolean,
    featureFlags: RemoteFeatureFlagConfig,
    filteredAntennas: List<LocalisationEntity>,
    sitePhotoMarkers: List<SitePhotoMapMarker>,
    onClickMarker: (SitePhotoMapMarker) -> Unit
) {
    val allowSignalQuest = featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIGNALQUEST_PHOTOS)
    val allowCellularFr = featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.CELLULARFR_PHOTOS) &&
        featureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.CELLULARFR)
    val hasClusters = filteredAntennas.any { it.idAnfr.startsWith("CLUSTER_") }
    val effectiveEnabled = enabled && !hasClusters && (allowSignalQuest || allowCellularFr)

    LaunchedEffect(effectiveEnabled, allowSignalQuest, allowCellularFr, filteredAntennas) {
        viewModel.updateSitePhotoMarkers(
            context = context,
            enabled = effectiveEnabled,
            antennas = filteredAntennas,
            allowSignalQuest = allowSignalQuest,
            allowCellularFr = allowCellularFr
        )
    }

    LaunchedEffect(effectiveEnabled, sitePhotoMarkers, mapViewRef) {
        val map = mapViewRef ?: return@LaunchedEffect
        sitePhotoOverlay.updateMarkers(
            context = context,
            mapView = map,
            markers = if (effectiveEnabled) sitePhotoMarkers else emptyList(),
            onClickMarker = onClickMarker
        )
    }
}
