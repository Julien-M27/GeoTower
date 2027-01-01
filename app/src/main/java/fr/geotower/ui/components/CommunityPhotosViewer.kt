package fr.geotower.ui.screens.emitters

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Outbox
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.geotower.data.share.ShareHistoryStore
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import fr.geotower.data.community.CommunityDataPreferences
import fr.geotower.data.community.SignalQuestPhotoReporter
import fr.geotower.data.api.RetrofitClient
import fr.geotower.ui.components.LiquidGlassSurface
import fr.geotower.ui.components.LocalLiquidGlassBackdrop
import fr.geotower.ui.components.PhotoAsyncImage
import fr.geotower.ui.components.PhotoReportDialog
import fr.geotower.ui.components.SharedMiniMapCard
import fr.geotower.ui.components.FullScreenDialogWindow
import fr.geotower.ui.components.isLiveLiquidGlassActive
import fr.geotower.ui.components.liquidGlassBackdropSource
import fr.geotower.ui.components.rememberLiquidGlassBackdropState
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLogger
import fr.geotower.utils.LocalizedDateLabels
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.isNetworkAvailable
import fr.geotower.data.api.SignalQuestOperators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.abs
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.ui.res.painterResource // 🚨 Pour régler "painterResource"
import fr.geotower.R // 🚨 Pour régler "R" (le lien vers vos dossiers res/)
import androidx.compose.foundation.Image
import java.text.Normalizer
import java.text.NumberFormat
import java.util.Locale
import androidx.compose.ui.res.stringResource
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import kotlin.math.roundToInt

// Modèle de données unifié
data class CommunityPhoto(
    val url: String,
    val communityName: String,
    val author: String? = null,
    val date: String? = null,
    val exifMetadata: Map<String, Any?>? = null,
    val sourceId: String? = null,
    val stableId: String = url,
    val operatorKey: String? = null,
    val operatorLabel: String? = null,
    val duplicateOperatorLabels: List<String> = emptyList()
)

private val favoritePhotoColor = Color(0xFFE53935)
private const val TAG_PHOTO_EXPORT = "GeoTowerPhotos"
private const val PHOTO_EXPORT_MAX_BYTES = 50L * 1024L * 1024L
private const val PHOTO_VIEWER_MIN_SCALE = 1f
private const val PHOTO_VIEWER_MAX_SCALE = 5f
private const val PHOTO_VIEWER_DOUBLE_TAP_SCALE = 2.6f
private const val PHOTO_VIEWER_ZOOMED_THRESHOLD = 1.01f
private const val PHOTO_VIEWER_RESET_THRESHOLD = 1.03f
private const val PHOTO_CAROUSEL_VIRTUAL_TARGET_COUNT = 10_000

internal fun photoCarouselPageCount(itemCount: Int, infiniteLoop: Boolean): Int {
    if (itemCount <= 1 || !infiniteLoop) return itemCount.coerceAtLeast(0)
    val halfCycles = (PHOTO_CAROUSEL_VIRTUAL_TARGET_COUNT / (2 * itemCount)).coerceAtLeast(10)
    return (halfCycles * 2 + 1) * itemCount
}

internal fun photoCarouselRealIndex(page: Int, itemCount: Int, infiniteLoop: Boolean): Int {
    if (itemCount <= 0) return 0
    if (!infiniteLoop || itemCount == 1) return page.coerceIn(0, itemCount - 1)
    return ((page % itemCount) + itemCount) % itemCount
}

internal fun photoCarouselInitialPage(initialIndex: Int, itemCount: Int, infiniteLoop: Boolean): Int {
    if (itemCount <= 1) return 0
    val clamped = initialIndex.coerceIn(0, itemCount - 1)
    if (!infiniteLoop) return clamped
    val virtualCount = photoCarouselPageCount(itemCount, infiniteLoop = true)
    val middleStart = (virtualCount / 2) - ((virtualCount / 2) % itemCount)
    return middleStart + clamped
}

internal fun photoCarouselTargetPage(
    currentPage: Int,
    targetIndex: Int,
    itemCount: Int,
    infiniteLoop: Boolean
): Int {
    if (itemCount <= 1) return 0
    val clampedTarget = targetIndex.coerceIn(0, itemCount - 1)
    if (!infiniteLoop) return clampedTarget
    val currentIndex = photoCarouselRealIndex(currentPage, itemCount, infiniteLoop = true)
    var delta = clampedTarget - currentIndex
    val half = itemCount / 2
    if (delta > half) {
        delta -= itemCount
    } else if (delta < -half) {
        delta += itemCount
    }
    return (currentPage + delta).coerceAtLeast(0)
}
// Hauteur des voiles dégradés posés sur la photo, sous le titre et sous les commandes du bas.
// Le palier intermédiaire garde le voile assez couvrant sous le texte, la disparition se fait en fin de course.
private val PHOTO_VIEWER_TOP_SCRIM_HEIGHT = 140.dp
private val PHOTO_VIEWER_BOTTOM_SCRIM_HEIGHT = 152.dp

// Le voile reprend la couleur de fond du visionneur : sur les marges il se confond avec le fond
// (aucune couture visible) et sur la photo il ramène le contraste attendu par le thème.
private fun photoViewerTopScrimBrush(baseColor: Color) = Brush.verticalGradient(
    0f to baseColor.copy(alpha = 0.78f),
    0.6f to baseColor.copy(alpha = 0.60f),
    1f to baseColor.copy(alpha = 0f)
)

private fun photoViewerBottomScrimBrush(baseColor: Color) = Brush.verticalGradient(
    0f to baseColor.copy(alpha = 0f),
    0.4f to baseColor.copy(alpha = 0.60f),
    1f to baseColor.copy(alpha = 0.82f)
)

private fun CommunityPhoto.resolvedSourceId(): String? {
    return sourceId ?: CommunityDataPreferences.sourceIdForCommunityName(communityName)
}

/**
 * Identifiant SignalQuest de la photo, seul utilisable pour un signalement.
 *
 * `stableId` retombe sur l'URL quand le serveur n'a pas renvoyé d'identifiant : dans ce cas, et
 * pour toutes les autres sources (CellularFR, schéma embarqué), il n'y a rien à signaler.
 */
internal fun CommunityPhoto.signalQuestPhotoIdOrNull(): String? {
    if (resolvedSourceId() != CommunityDataPreferences.SOURCE_SIGNALQUEST) return null
    return stableId.takeIf { it.isNotBlank() && it != url }
}

private fun CommunityPhoto.favoriteBucketId(): String? {
    val resolvedSourceId = resolvedSourceId() ?: return null
    return if (resolvedSourceId == CommunityDataPreferences.SOURCE_SIGNALQUEST) {
        val key = operatorKey?.takeIf { it.isNotBlank() } ?: return resolvedSourceId
        "${CommunityDataPreferences.SOURCE_SIGNALQUEST}_$key"
    } else {
        resolvedSourceId
    }
}

fun visibleCommunityPhotosForShare(
    photos: List<CommunityPhoto>,
    prefs: SharedPreferences,
    operatorNames: List<String?>,
    favoriteScopeId: String?
): List<CommunityPhoto> {
    val dataOperators = operatorNames.ifEmpty { listOf(null) }
    val dataOperatorKeys = dataOperators
        .mapNotNull { CommunityDataPreferences.operatorKeyFor(it) }
        .distinct()
    val preferredKeys = CommunityDataPreferences
        .orderedOperators(AppConfig.defaultOperator.value)
        .map { it.key }
    val orderedOperatorKeys = preferredKeys.filter { it in dataOperatorKeys } +
        dataOperatorKeys.filterNot { it in preferredKeys }

    val showCellularFr = CommunityDataPreferences.isPhotoSourceEnabledForAny(
        prefs,
        dataOperators,
        CommunityDataPreferences.SOURCE_CELLULARFR
    )
    val showSignalQuest = CommunityDataPreferences.isPhotoSourceEnabledForAny(
        prefs,
        dataOperators,
        CommunityDataPreferences.SOURCE_SIGNALQUEST
    )
    val photoSourceOrder = CommunityDataPreferences.orderedPhotoSourceIdsForOperatorKeys(prefs, orderedOperatorKeys)
    val photoSourceRank = photoSourceOrder.withIndex().associate { (index, sourceId) -> sourceId to index }
    val signalQuestOperatorOrder = signalQuestOperatorOrder(AppConfig.defaultOperator.value)
    val canSelectFavoritePhoto = !favoriteScopeId.isNullOrBlank()

    val favoritesByBucket = if (canSelectFavoritePhoto) {
        photos
            .mapNotNull { photo -> photo.favoriteBucketId() }
            .distinct()
            .mapNotNull { bucketId ->
                CommunityDataPreferences.favoritePhotoIdForSource(prefs, favoriteScopeId, bucketId)
                    ?.let { favoritePhotoId -> bucketId to favoritePhotoId }
            }
            .toMap()
    } else {
        emptyMap()
    }
    val legacySignalQuestFavorite = if (canSelectFavoritePhoto) {
        CommunityDataPreferences.favoritePhotoIdForSource(
            prefs,
            favoriteScopeId,
            CommunityDataPreferences.SOURCE_SIGNALQUEST
        )
    } else {
        null
    }
    val legacySignalQuestBucket = legacySignalQuestFavorite?.let { favoritePhotoId ->
        photos.firstOrNull { photo ->
            photo.resolvedSourceId() == CommunityDataPreferences.SOURCE_SIGNALQUEST &&
                photo.stableId == favoritePhotoId
        }?.favoriteBucketId()
    }
    val favoritePhotoIdsByBucket = if (
        legacySignalQuestFavorite != null &&
        legacySignalQuestBucket != null &&
        legacySignalQuestBucket !in favoritesByBucket
    ) {
        favoritesByBucket + (legacySignalQuestBucket to legacySignalQuestFavorite)
    } else {
        favoritesByBucket
    }

    fun isFavoritePhoto(photo: CommunityPhoto): Boolean {
        val bucketId = photo.favoriteBucketId() ?: return false
        return favoritePhotoIdsByBucket[bucketId] == photo.stableId
    }

    val sourceEnabledById = mapOf(
        CommunityDataPreferences.SOURCE_CELLULARFR to showCellularFr,
        CommunityDataPreferences.SOURCE_SIGNALQUEST to showSignalQuest
    )
    val availablePhotoSourceIds = photos.mapNotNull { photo -> photo.resolvedSourceId() }.toSet()
    val fallbackOnlyBySource = photoSourceOrder.associateWith { sourceId ->
        CommunityDataPreferences.isPhotoSourceFallbackOnlyForOperatorKeys(prefs, orderedOperatorKeys, sourceId)
    }
    val visiblePhotoSourceIds = photoSourceOrder.filterIndexed { index, sourceId ->
        val isEnabled = sourceEnabledById[sourceId] ?: true
        if (!isEnabled) {
            false
        } else if (fallbackOnlyBySource[sourceId] == true) {
            val previousSourceHasPhotos = photoSourceOrder
                .take(index)
                .any { previousSourceId ->
                    sourceEnabledById[previousSourceId] == true &&
                        previousSourceId in availablePhotoSourceIds
                }
            !previousSourceHasPhotos
        } else {
            true
        }
    }.toSet()

    fun isPhotoEnabledForItsOperator(photo: CommunityPhoto): Boolean {
        val sourceId = photo.resolvedSourceId() ?: return true
        if (sourceId !in visiblePhotoSourceIds) return false

        val photoOperatorKey = photo.operatorKey?.takeIf { it.isNotBlank() } ?: return true
        if (photoOperatorKey !in orderedOperatorKeys) return false

        return CommunityDataPreferences.isEnabled(
            prefs = prefs,
            operatorKey = photoOperatorKey,
            featureId = CommunityDataPreferences.FEATURE_PHOTOS,
            sourceId = sourceId
        )
    }

    return photos.filter { photo ->
        isPhotoEnabledForItsOperator(photo)
    }.sortedWith(
        compareBy<CommunityPhoto>(
            { photo ->
                val sourceId = photo.resolvedSourceId()
                if (sourceId != null && canSelectFavoritePhoto && isFavoritePhoto(photo)) 0 else 1
            },
            { photo -> photoSourceRank[photo.resolvedSourceId()] ?: 99 },
            { photo ->
                if (photo.resolvedSourceId() == CommunityDataPreferences.SOURCE_SIGNALQUEST) {
                    signalQuestOperatorRank(photo.operatorKey, signalQuestOperatorOrder)
                } else {
                    0
                }
            }
        )
    )
}

private fun signalQuestOperatorOrder(defaultOperator: String?): List<String> {
    val defaultSignalQuestKey = SignalQuestOperators.operatorParamFor(defaultOperator)
        ?.let { OperatorColors.keyFor(it) }
        ?: OperatorColors.keyFor(defaultOperator)

    return (listOfNotNull(defaultSignalQuestKey) + listOf(
        OperatorColors.ORANGE_KEY,
        OperatorColors.BOUYGUES_KEY,
        OperatorColors.SFR_KEY,
        OperatorColors.FREE_KEY
    )).distinct()
}

private fun signalQuestOperatorRank(operatorKey: String?, order: List<String>): Int {
    val key = operatorKey ?: return 99
    val index = order.indexOf(key)
    return if (index >= 0) index else 99
}

private fun communityPhotoSourceLabel(sourceId: String): String? {
    return when (sourceId) {
        CommunityDataPreferences.SOURCE_CELLULARFR -> "CellularFR"
        CommunityDataPreferences.SOURCE_SIGNALQUEST -> "Signal Quest"
        else -> null
    }
}

internal fun CommunityPhoto.operatorDisplayLabel(): String? {
    return operatorDisplayLabelForDuplicate()
}

private fun CommunityPhoto.displaySourceLabel(
    photoSourceOrder: List<String>,
    duplicateOperatorsTemplate: String? = null
): String {
    val resolvedSourceId = resolvedSourceId()
    val sourceLabel = resolvedSourceId
        ?.let(::communityPhotoSourceLabel)
        ?: communityName.takeIf { it.isNotBlank() }
        ?: communityPhotoSourcesLabel(listOf(this), photoSourceOrder)

    val baseLabel = if (resolvedSourceId == CommunityDataPreferences.SOURCE_SIGNALQUEST) {
        operatorDisplayLabel()?.let { label -> "$sourceLabel - $label" } ?: sourceLabel
    } else {
        sourceLabel
    }
    return if (duplicateOperatorsTemplate != null && duplicateOperatorLabels.isNotEmpty()) {
        duplicateOperatorsTemplate.format(baseLabel, duplicateOperatorLabels.joinToString(", "))
    } else {
        baseLabel
    }
}

private fun communityPhotoSourcesLabel(
    photos: List<CommunityPhoto>,
    photoSourceOrder: List<String>
): String {
    val sourceIds = photos
        .mapNotNull { photo -> photo.resolvedSourceId() }
        .distinct()
    val orderedSourceIds = photoSourceOrder.filter { sourceId -> sourceId in sourceIds } +
        sourceIds.filterNot { sourceId -> sourceId in photoSourceOrder }
    val sourceLabels = orderedSourceIds.mapNotNull(::communityPhotoSourceLabel)
    return sourceLabels
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" + ")
        ?: photos.firstOrNull()?.communityName.orEmpty()
}

private data class PhotoExifCoordinate(
    val latitude: Double,
    val longitude: Double
)

private data class PhotoExifDisplayItem(
    val key: String,
    val value: String
)

private val alwaysHiddenExifDisplayKeys = setOf(
    "takenMonth",
    "orientationDegrees"
)

private val exifPreferredDisplayOrder = listOf(
    "cameraModel",
    "distanceToSiteMeters",
    "takenDate",
    "takenDateLabel",
    "takenMonthLabel",
    "gpsImgDirectionDegrees",
    "gpsLatitude",
    "gpsLongitude",
    "latitude",
    "longitude",
    "lat",
    "lon",
    "lng"
)

private data class DisplayedPhotoFrame(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
}

private fun fittedPhotoFrame(containerSize: IntSize, sourceSize: IntSize?): DisplayedPhotoFrame {
    val containerWidth = containerSize.width.toFloat()
    val containerHeight = containerSize.height.toFloat()

    if (
        containerWidth <= 0f ||
        containerHeight <= 0f ||
        sourceSize == null ||
        sourceSize.width <= 0 ||
        sourceSize.height <= 0
    ) {
        return DisplayedPhotoFrame(0f, 0f, containerWidth, containerHeight)
    }

    val containerRatio = containerWidth / containerHeight
    val sourceRatio = sourceSize.width.toFloat() / sourceSize.height.toFloat()
    val fittedWidth: Float
    val fittedHeight: Float

    if (sourceRatio > containerRatio) {
        fittedWidth = containerWidth
        fittedHeight = containerWidth / sourceRatio
    } else {
        fittedHeight = containerHeight
        fittedWidth = containerHeight * sourceRatio
    }

    return DisplayedPhotoFrame(
        left = (containerWidth - fittedWidth) / 2f,
        top = (containerHeight - fittedHeight) / 2f,
        width = fittedWidth,
        height = fittedHeight
    )
}

private fun clampedPhotoOffset(
    offset: Offset,
    scale: Float,
    containerSize: IntSize,
    sourceSize: IntSize?
): Offset {
    if (
        scale <= PHOTO_VIEWER_ZOOMED_THRESHOLD ||
        containerSize.width <= 0 ||
        containerSize.height <= 0
    ) {
        return Offset.Zero
    }

    val frame = fittedPhotoFrame(containerSize, sourceSize)
    val maxX = maxOf(0f, (frame.width * scale - containerSize.width) / 2f)
    val maxY = maxOf(0f, (frame.height * scale - containerSize.height) / 2f)
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY)
    )
}

private fun normalizedSupportText(value: String?): String {
    if (value.isNullOrBlank()) return ""
    return Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .lowercase()
}

private fun isRteOwner(owner: String?): Boolean {
    val ownerTokens = normalizedSupportText(owner)
        .split(Regex("[^a-z0-9]+"))
        .filter { it.isNotBlank() }

    return "rte" in ownerTokens
}

private fun isTubularPylon(supportNature: String?): Boolean {
    val normalizedNature = normalizedSupportText(supportNature)
    return normalizedNature.contains("tubulaire")
}

fun formatPhotoDate(isoDate: String?): String {
    if (isoDate.isNullOrBlank() || isoDate == "null") return ""
    return try {
        val inputFormat = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
        val outputFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.FRANCE)
        val date = inputFormat.parse(isoDate)
        if (date != null) outputFormat.format(date) else ""
    } catch (e: Exception) {
        ""
    }
}

private fun CommunityPhoto.hasExifInfo(): Boolean {
    return exifDisplayKeys(exifMetadata).any { key -> exifMetadata?.get(key).hasVisibleExifValue() } ||
        exifCoordinate(exifMetadata) != null
}

private fun exifDisplayKeys(metadata: Map<String, Any?>?): List<String> {
    if (metadata.isNullOrEmpty()) return emptyList()
    val hiddenKeys = alwaysHiddenExifDisplayKeys + when {
        metadata.hasVisibleExifValue("takenDate") -> setOf("takenDateLabel", "takenMonthLabel")
        metadata.hasVisibleExifValue("takenDateLabel") -> setOf("takenMonthLabel")
        else -> emptySet()
    }
    return exifPreferredDisplayOrder
        .filter { it in metadata && it !in hiddenKeys } +
        metadata.keys
            .filterNot { it in exifPreferredDisplayOrder || it in hiddenKeys }
            .sorted()
}

private fun Map<String, Any?>.hasVisibleExifValue(key: String): Boolean {
    return this[key].hasVisibleExifValue()
}

private fun Any?.hasVisibleExifValue(): Boolean {
    val cleanValue = this?.toString()?.trim()
    return !cleanValue.isNullOrBlank() && cleanValue != "null"
}

@Composable
private fun exifDisplayItems(metadata: Map<String, Any?>?): List<PhotoExifDisplayItem> {
    if (metadata.isNullOrEmpty()) return emptyList()
    return exifDisplayKeys(metadata).mapNotNull { key ->
        val value = metadata[key]
        val formattedValue = formatExifValue(key, value) ?: return@mapNotNull null
        PhotoExifDisplayItem(key = key, value = formattedValue)
    }
}

private fun exifCoordinate(metadata: Map<String, Any?>?): PhotoExifCoordinate? {
    if (metadata.isNullOrEmpty()) return null

    fun nestedCoordinate(key: String): PhotoExifCoordinate? {
        val nested = metadata[key].asMapOrNull() ?: return null
        val lat = firstExifDouble(nested, "latitude", "lat", "gpsLatitude")
        val lon = firstExifDouble(nested, "longitude", "lng", "lon", "gpsLongitude")
        return validExifCoordinate(lat, lon)
    }

    nestedCoordinate("coordinates")?.let { return it }
    nestedCoordinate("gps")?.let { return it }
    nestedCoordinate("gpsCoordinates")?.let { return it }
    nestedCoordinate("location")?.let { return it }

    val lat = firstExifDouble(metadata, "gpsLatitude", "latitude", "lat")
    val lon = firstExifDouble(metadata, "gpsLongitude", "longitude", "lng", "lon")
    return validExifCoordinate(lat, lon)
}

private fun firstExifDouble(metadata: Map<*, *>, vararg keys: String): Double? {
    return keys.firstNotNullOfOrNull { key -> metadata[key].asDoubleOrNull() }
}

private fun validExifCoordinate(latitude: Double?, longitude: Double?): PhotoExifCoordinate? {
    val lat = latitude ?: return null
    val lon = longitude ?: return null
    return if (lat in -90.0..90.0 && lon in -180.0..180.0) {
        PhotoExifCoordinate(lat, lon)
    } else {
        null
    }
}

private fun Any?.asMapOrNull(): Map<*, *>? = this as? Map<*, *>

private fun Any?.asDoubleOrNull(): Double? {
    return when (this) {
        is Number -> toDouble()
        is String -> replace(',', '.').toDoubleOrNull()
        else -> null
    }
}

@Composable
private fun formatExifValue(key: String, value: Any?): String? {
    val context = LocalContext.current
    val cleanValue = value?.toString()?.trim()?.takeIf { it.isNotBlank() && it != "null" } ?: return null
    val number = value.asDoubleOrNull()
    return when (key) {
        "cameraModel" -> formatCameraModel(cleanValue)
        "takenDate",
        "takenDateLabel" -> LocalizedDateLabels.formatPhotoExifDate(context, cleanValue)
        "takenMonthLabel" -> LocalizedDateLabels.formatPhotoExifMonth(context, cleanValue)
        "distanceToSiteMeters" -> number?.let { formatExifDistanceMeters(it) } ?: cleanValue
        "gpsImgDirectionDegrees",
        "orientationDegrees" -> number?.let { "${formatDecimal(it, maximumFractionDigits = 0)} deg" } ?: cleanValue
        "gpsLatitude",
        "gpsLongitude",
        "latitude",
        "longitude",
        "lat",
        "lon",
        "lng" -> number?.let { formatDecimal(it, maximumFractionDigits = 6) } ?: cleanValue
        else -> cleanValue
    }
}

@Composable
private fun photoExifLabel(key: String): String = when (key) {
    "cameraModel" -> stringResource(R.string.photo_exif_label_camera_model)
    "distanceToSiteMeters" -> stringResource(R.string.photo_exif_label_distance_to_site)
    "takenDate", "takenDateLabel", "takenMonthLabel" -> stringResource(R.string.photo_exif_label_capture_date)
    "takenMonth" -> stringResource(R.string.photo_exif_label_month)
    "gpsImgDirectionDegrees" -> stringResource(R.string.photo_exif_label_gps_direction)
    "orientationDegrees" -> stringResource(R.string.photo_exif_label_orientation)
    "gpsLatitude", "latitude", "lat" -> stringResource(R.string.photo_exif_label_gps_latitude)
    "gpsLongitude", "longitude", "lng", "lon" -> stringResource(R.string.photo_exif_label_gps_longitude)
    else -> key.replace(Regex("(?<=[a-z])(?=[A-Z])"), " ").replaceFirstChar { it.uppercase() }
}

private fun formatCameraModel(value: String): String {
    return value
        .trim()
        .replace(Regex("\\s+"), " ")
        .split(" ")
        .joinToString(" ") { token -> formatCameraModelToken(token) }
}

private fun formatCameraModelToken(token: String): String {
    if (token.isBlank()) return token
    if (token.matches(Regex("\\d+g", RegexOption.IGNORE_CASE))) return token.uppercase(Locale.getDefault())
    return token.replaceFirstChar { first ->
        if (first.isLowerCase()) first.titlecase(Locale.getDefault()) else first.toString()
    }
}

private fun formatDecimal(value: Double, maximumFractionDigits: Int): String {
    return NumberFormat.getNumberInstance(Locale.FRANCE).apply {
        minimumFractionDigits = 0
        this.maximumFractionDigits = maximumFractionDigits
    }.format(value)
}

private fun formatExifDistanceMeters(valueMeters: Double): String {
    return if (AppConfig.distanceUnit.intValue == 1) {
        val miles = valueMeters / 1609.344
        if (miles >= 0.1) {
            String.format(Locale.US, "%.2f mi", miles)
        } else {
            "${(valueMeters * 3.28084).roundToInt()} ft"
        }
    } else {
        if (valueMeters >= 1000.0) {
            "${formatDecimal(valueMeters / 1000.0, maximumFractionDigits = 2)} km"
        } else {
            "${formatDecimal(valueMeters, maximumFractionDigits = 1)} m"
        }
    }
}

private data class PhotoExportFile(
    val file: File,
    val uri: Uri,
    val displayName: String,
    val mimeType: String
)

/**
 * Historise une photo sortie de l'app. Contrairement aux partages de fiche, l'entrée est écrite
 * APRÈS coup : l'export peut échouer (réseau, taille) et une photo qui n'est jamais sortie n'a rien
 * à faire dans l'historique. `scopeId` est le support d'où vient la photo, pour la réouverture.
 */
private fun recordPhotoExport(
    context: Context,
    photo: CommunityPhoto?,
    destination: String,
    scopeId: String?
) {
    ShareHistoryStore.record(
        context = context,
        kind = ShareHistoryStore.KIND_PHOTO,
        destination = destination,
        supportId = scopeId,
        label = photo?.communityName
    )
}

internal suspend fun copyCommunityPhotoToClipboard(context: Context, photo: CommunityPhoto, scopeId: String? = null) {
    val exportFile = withContext(Dispatchers.IO) {
        cacheRemotePhotoForExport(context, photo)
    }
    withContext(Dispatchers.Main) {
        copyPhotoUriToClipboard(context, exportFile.uri, exportFile.displayName)
        recordPhotoExport(context, photo, ShareHistoryStore.DEST_CLIPBOARD, scopeId)
    }
}

internal suspend fun saveCommunityPhotoToGallery(context: Context, photo: CommunityPhoto, scopeId: String? = null) {
    val exportFile = withContext(Dispatchers.IO) {
        cacheRemotePhotoForExport(context, photo)
    }
    withContext(Dispatchers.IO) {
        saveImageFileToGallery(context, exportFile.file, exportFile.displayName, exportFile.mimeType)
        recordPhotoExport(context, photo, ShareHistoryStore.DEST_GALLERY, scopeId)
    }
}

private suspend fun copyDrawablePhotoToClipboard(context: Context, drawableResId: Int, scopeId: String? = null) {
    val exportFile = withContext(Dispatchers.IO) {
        cacheDrawablePhotoForExport(context, drawableResId)
    }
    withContext(Dispatchers.Main) {
        copyPhotoUriToClipboard(context, exportFile.uri, exportFile.displayName)
        recordPhotoExport(context, null, ShareHistoryStore.DEST_CLIPBOARD, scopeId)
    }
}

private suspend fun saveDrawablePhotoToGallery(context: Context, drawableResId: Int, scopeId: String? = null) {
    val exportFile = withContext(Dispatchers.IO) {
        cacheDrawablePhotoForExport(context, drawableResId)
    }
    withContext(Dispatchers.IO) {
        saveImageFileToGallery(context, exportFile.file, exportFile.displayName, exportFile.mimeType)
        recordPhotoExport(context, null, ShareHistoryStore.DEST_GALLERY, scopeId)
    }
}

private fun copyPhotoUriToClipboard(context: Context, uri: Uri, label: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, label, uri))
}

private fun cacheRemotePhotoForExport(context: Context, photo: CommunityPhoto): PhotoExportFile {
    val request = Request.Builder()
        .url(photo.url)
        .build()

    RetrofitClient.currentClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
            throw IOException("Photo request failed: HTTP ${response.code}")
        }

        val body = response.body ?: throw IOException("Photo response is empty.")
        val mimeType = sanitizedImageMimeType(body.contentType()?.toString())
            ?: sanitizedImageMimeType(response.header("Content-Type"))
            ?: mimeTypeFromUrl(photo.url)
            ?: "image/jpeg"
        if (!mimeType.startsWith("image/")) {
            throw IOException("Unsupported photo MIME type: $mimeType")
        }

        val contentLength = body.contentLength()
        if (contentLength > PHOTO_EXPORT_MAX_BYTES) {
            throw IOException("Photo is too large to export.")
        }

        val extension = extensionForImage(mimeType, photo.url)
        val displayName = photoExportDisplayName(photo.resolvedSourceId(), extension)
        val file = File(photoExportCacheDir(context), displayName)

        body.byteStream().use { input ->
            FileOutputStream(file).use { output ->
                copyStreamWithLimit(input, output)
            }
        }

        return PhotoExportFile(
            file = file,
            uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file),
            displayName = displayName,
            mimeType = mimeType
        )
    }
}

private fun cacheDrawablePhotoForExport(context: Context, drawableResId: Int): PhotoExportFile {
    val bitmap = drawableToBitmap(context, drawableResId)
    val displayName = photoExportDisplayName("schema", "png")
    val file = File(photoExportCacheDir(context), displayName)
    FileOutputStream(file).use { output ->
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
            throw IOException("Drawable photo compression failed.")
        }
    }
    bitmap.recycle()

    return PhotoExportFile(
        file = file,
        uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file),
        displayName = displayName,
        mimeType = "image/png"
    )
}

private fun drawableToBitmap(context: Context, drawableResId: Int): Bitmap {
    val drawable = ContextCompat.getDrawable(context, drawableResId)
        ?: throw IOException("Drawable photo is unavailable.")
    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1024
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 1024
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}

private fun saveImageFileToGallery(
    context: Context,
    sourceFile: File,
    displayName: String,
    mimeType: String
): Uri {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Images.Media.MIME_TYPE, mimeType)
        put(MediaStore.Images.Media.DATE_ADDED, System.currentTimeMillis() / 1000L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/GeoTower")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        } else {
            val picturesDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "GeoTower"
            )
            picturesDir.mkdirs()
            put(MediaStore.Images.Media.DATA, File(picturesDir, displayName).absolutePath)
        }
    }

    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: throw IOException("Unable to create gallery photo.")

    try {
        sourceFile.inputStream().use { input ->
            resolver.openOutputStream(uri, "w")?.use { output ->
                input.copyTo(output)
            } ?: throw IOException("Unable to write gallery photo.")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val publishValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, publishValues, null, null)
        }
        return uri
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        throw e
    }
}

private fun copyStreamWithLimit(
    input: java.io.InputStream,
    output: java.io.OutputStream
) {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var totalBytes = 0L
    while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        totalBytes += read
        if (totalBytes > PHOTO_EXPORT_MAX_BYTES) {
            throw IOException("Photo is too large to export.")
        }
        output.write(buffer, 0, read)
    }
}

private fun photoExportCacheDir(context: Context): File {
    return File(context.cacheDir, "images").apply { mkdirs() }
}

private fun photoExportDisplayName(sourceId: String?, extension: String): String {
    val cleanSource = sourceId
        ?.lowercase(Locale.US)
        ?.replace(Regex("[^a-z0-9]+"), "_")
        ?.trim('_')
        ?.takeIf { it.isNotBlank() }
        ?: "photo"
    return "geotower_${cleanSource}_${System.currentTimeMillis()}.$extension"
}

private fun sanitizedImageMimeType(rawMimeType: String?): String? {
    return rawMimeType
        ?.substringBefore(';')
        ?.trim()
        ?.lowercase(Locale.US)
        ?.takeIf { it.startsWith("image/") }
}

private fun mimeTypeFromUrl(url: String): String? {
    val extension = MimeTypeMap.getFileExtensionFromUrl(url).takeIf { it.isNotBlank() } ?: return null
    return MimeTypeMap.getSingleton()
        .getMimeTypeFromExtension(extension.lowercase(Locale.US))
        ?.let(::sanitizedImageMimeType)
}

private fun extensionForImage(mimeType: String, url: String): String {
    val fromMime = MimeTypeMap.getSingleton()
        .getExtensionFromMimeType(mimeType)
        ?.lowercase(Locale.US)
        ?.takeIf { it.isNotBlank() }
    val fromUrl = MimeTypeMap.getFileExtensionFromUrl(url)
        ?.lowercase(Locale.US)
        ?.takeIf { it.isNotBlank() && it.length <= 5 }

    return when (fromMime ?: fromUrl) {
        "jpeg" -> "jpg"
        "png", "jpg", "webp", "gif", "heic", "heif" -> fromMime ?: fromUrl!!
        else -> "jpg"
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CommunityPhotosSectionShared(
    photos: List<CommunityPhoto>,
    operatorName: String?,
    operatorNames: List<String?> = listOf(operatorName),
    supportNature: String? = null, // 🚨 AJOUT DE LA NATURE DU SUPPORT
    supportOwner: String? = null,
    bgColor: Color,
    shape: Shape,
    onAddPhotoClick: (() -> Unit)? = null,
    favoriteScopeId: String? = null,
    favoriteSelectionEnabled: Boolean = false,
    // Identifiant de site SignalQuest : sans lui un signalement part quand même, mais on ne saura
    // pas re-lister les photos du site pour détecter le retrait de celle qui a été signalée.
    signalQuestSiteId: String? = null
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
    val featureFlags by RemoteFeatureFlags.config

    val dataOperators = operatorNames.ifEmpty { listOf(operatorName) }
    val dataOperatorKeys = remember(dataOperators, AppConfig.defaultOperator.value) {
        val availableKeys = dataOperators
            .mapNotNull { CommunityDataPreferences.operatorKeyFor(it) }
            .distinct()
        val preferredKeys = CommunityDataPreferences
            .orderedOperators(AppConfig.defaultOperator.value)
            .map { it.key }
        preferredKeys.filter { it in availableKeys } + availableKeys.filterNot { it in preferredKeys }
    }
    val showCellularFr = CommunityDataPreferences.isPhotoSourceEnabledForAny(
        prefs,
        dataOperators,
        CommunityDataPreferences.SOURCE_CELLULARFR
    )
    val showSignalQuest = CommunityDataPreferences.isPhotoSourceEnabledForAny(
        prefs,
        dataOperators,
        CommunityDataPreferences.SOURCE_SIGNALQUEST
    )
    val photoSourceOrder = CommunityDataPreferences.orderedPhotoSourceIdsForOperatorKeys(prefs, dataOperatorKeys)
    val photoSourceRank = photoSourceOrder.withIndex().associate { (index, sourceId) -> sourceId to index }
    val signalQuestOperatorOrder = signalQuestOperatorOrder(AppConfig.defaultOperator.value)
    val canSelectFavoritePhoto = favoriteSelectionEnabled && !favoriteScopeId.isNullOrBlank()
    fun loadFavoritePhotoIdsByBucket(): Map<String, String> {
        if (!canSelectFavoritePhoto) return emptyMap()
        val favoritesByBucket = photos
            .mapNotNull { photo -> photo.favoriteBucketId() }
            .distinct()
            .mapNotNull { bucketId ->
                CommunityDataPreferences.favoritePhotoIdForSource(prefs, favoriteScopeId, bucketId)
                    ?.let { favoritePhotoId -> bucketId to favoritePhotoId }
            }
            .toMap()

        val legacySignalQuestFavorite = CommunityDataPreferences.favoritePhotoIdForSource(
            prefs,
            favoriteScopeId,
            CommunityDataPreferences.SOURCE_SIGNALQUEST
        )
        val legacySignalQuestBucket = legacySignalQuestFavorite?.let { favoritePhotoId ->
            photos.firstOrNull { photo ->
                photo.resolvedSourceId() == CommunityDataPreferences.SOURCE_SIGNALQUEST &&
                    photo.stableId == favoritePhotoId
            }?.favoriteBucketId()
        }

        return if (
            legacySignalQuestFavorite != null &&
            legacySignalQuestBucket != null &&
            legacySignalQuestBucket !in favoritesByBucket
        ) {
            favoritesByBucket + (legacySignalQuestBucket to legacySignalQuestFavorite)
        } else {
            favoritesByBucket
        }
    }
    var favoritePhotoIdsByBucket by remember(favoriteScopeId, favoriteSelectionEnabled, photoSourceOrder, photos) {
        mutableStateOf(loadFavoritePhotoIdsByBucket())
    }
    LaunchedEffect(favoriteScopeId, favoriteSelectionEnabled, photoSourceOrder, photos) {
        favoritePhotoIdsByBucket = loadFavoritePhotoIdsByBucket()
    }
    fun isFavoritePhoto(photo: CommunityPhoto): Boolean {
        val bucketId = photo.favoriteBucketId() ?: return false
        return favoritePhotoIdsByBucket[bucketId] == photo.stableId
    }
    val favoriteThumbScope = rememberCoroutineScope()
    fun toggleFavoritePhoto(photo: CommunityPhoto) {
        val scopeId = favoriteScopeId?.trim()?.takeIf { it.isNotBlank() } ?: return
        val bucketId = photo.favoriteBucketId() ?: return
        val nextFavoriteId = if (favoritePhotoIdsByBucket[bucketId] == photo.stableId) null else photo.stableId

        CommunityDataPreferences.setFavoritePhotoIdForSource(
            prefs = prefs,
            siteId = scopeId,
            sourceId = bucketId,
            photoId = nextFavoriteId
        )
        val thumbKey = fr.geotower.data.community.PhotoThumbnailStore.favoriteKey(
            scopeId,
            bucketId,
            photo.stableId
        )
        val appContext = context.applicationContext
        if (nextFavoriteId == null) {
            favoritePhotoIdsByBucket = favoritePhotoIdsByBucket - bucketId
            favoriteThumbScope.launch(Dispatchers.IO) {
                fr.geotower.data.community.PhotoThumbnailStore.delete(
                    appContext,
                    fr.geotower.data.community.PhotoThumbnailStore.CATEGORY_FAVORITES,
                    thumbKey
                )
            }
        } else {
            favoritePhotoIdsByBucket = favoritePhotoIdsByBucket + (bucketId to nextFavoriteId)
            favoriteThumbScope.launch(Dispatchers.IO) {
                fr.geotower.data.community.PhotoThumbnailStore.downloadAndSaveThumbnail(
                    context = appContext,
                    category = fr.geotower.data.community.PhotoThumbnailStore.CATEGORY_FAVORITES,
                    key = thumbKey,
                    url = photo.url
                )
            }
        }
        fr.geotower.services.LiveTrackingController.refreshNotification(context)
    }
    val sourceEnabledById = mapOf(
        CommunityDataPreferences.SOURCE_CELLULARFR to showCellularFr,
        CommunityDataPreferences.SOURCE_SIGNALQUEST to showSignalQuest
    )
    val availablePhotoSourceIds = remember(photos) {
        photos.mapNotNull { photo -> photo.resolvedSourceId() }.toSet()
    }
    val fallbackOnlyBySource = photoSourceOrder.associateWith { sourceId ->
        CommunityDataPreferences.isPhotoSourceFallbackOnlyForOperatorKeys(prefs, dataOperatorKeys, sourceId)
    }
    val visiblePhotoSourceIds = photoSourceOrder.filterIndexed { index, sourceId ->
        val isEnabled = sourceEnabledById[sourceId] ?: true
        if (!isEnabled) {
            false
        } else if (fallbackOnlyBySource[sourceId] == true) {
            val previousSourceHasPhotos = photoSourceOrder
                .take(index)
                .any { previousSourceId ->
                    sourceEnabledById[previousSourceId] == true &&
                        previousSourceId in availablePhotoSourceIds
                }
            !previousSourceHasPhotos
        } else {
            true
        }
    }.toSet()

    fun isPhotoEnabledForItsOperator(photo: CommunityPhoto): Boolean {
        val sourceId = photo.resolvedSourceId() ?: return true
        if (sourceId !in visiblePhotoSourceIds) return false

        val photoOperatorKey = photo.operatorKey?.takeIf { it.isNotBlank() } ?: return true
        if (photoOperatorKey !in dataOperatorKeys) return false

        return CommunityDataPreferences.isEnabled(
            prefs = prefs,
            operatorKey = photoOperatorKey,
            featureId = CommunityDataPreferences.FEATURE_PHOTOS,
            sourceId = sourceId
        )
    }

    // FILTRAGE
    val filteredPhotos = remember(
        photos,
        visiblePhotoSourceIds,
        dataOperatorKeys,
        photoSourceOrder,
        favoritePhotoIdsByBucket,
        canSelectFavoritePhoto,
        signalQuestOperatorOrder
    ) {
        photos.filter { photo ->
            isPhotoEnabledForItsOperator(photo)
        }.sortedWith(
            compareBy<CommunityPhoto>(
                { photo ->
                    val sourceId = photo.resolvedSourceId()
                    if (sourceId != null && canSelectFavoritePhoto && isFavoritePhoto(photo)) 0 else 1
                },
                { photo ->
                    photoSourceRank[photo.resolvedSourceId()] ?: 99
                },
                { photo ->
                    if (photo.resolvedSourceId() == CommunityDataPreferences.SOURCE_SIGNALQUEST) {
                        signalQuestOperatorRank(photo.operatorKey, signalQuestOperatorOrder)
                    } else {
                        0
                    }
                }
            )
        )
    }

    val hideDuplicatePhotos = CommunityDataPreferences.hideDuplicatePhotos(prefs)
    val cachedPhotoHashes = remember(filteredPhotos, hideDuplicatePhotos) {
        if (hideDuplicatePhotos) {
            readCachedCommunityPhotoHashes(prefs, filteredPhotos)
        } else {
            emptyMap()
        }
    }
    var analyzedPhotos by remember(filteredPhotos, hideDuplicatePhotos, cachedPhotoHashes) {
        mutableStateOf<List<CommunityPhoto>?>(
            when {
                !hideDuplicatePhotos -> filteredPhotos
                cachedPhotoHashes.size == filteredPhotos.distinctBy { it.url }.size -> {
                    deduplicateCommunityPhotos(filteredPhotos, cachedPhotoHashes)
                }
                else -> null
            }
        )
    }
    LaunchedEffect(filteredPhotos, hideDuplicatePhotos) {
        analyzedPhotos = if (!hideDuplicatePhotos) {
            filteredPhotos
        } else {
            val hashes = loadCommunityPhotoHashes(context, filteredPhotos, prefs)
            deduplicateCommunityPhotos(filteredPhotos, hashes)
        }
    }
    val isAnalyzingPhotos = hideDuplicatePhotos && analyzedPhotos == null
    val displayPhotos = analyzedPhotos.orEmpty()

    // --- SÉCURITÉ : On vérifie bien la liste FILTRÉE ---
    // --- NOUVEAU : On vérifie si l'opérateur est supporté par SignalQuest ---
    // Fiche pylône : `operatorName` est nul et ce sont les opérateurs du support (`operatorNames`)
    // qui décident. Il suffit qu'un seul accepte SignalQuest pour offrir l'envoi — c'est la carte
    // de choix des opérateurs, côté écran, qui désignera ensuite la ou les cibles.
    val canUpload = featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIGNALQUEST_UPLOAD) &&
            dataOperators.any {
                SignalQuestOperators.supports(it) &&
                    CommunityDataPreferences.isSignalQuestPhotosEnabled(prefs, it)
            }

    // ✅ NOUVEAU : On vérifie si on est en ligne en réutilisant ta fonction MapScreen
    val isOnline = isNetworkAvailable(context)

    val isRteTubularPylon = isTubularPylon(supportNature) && isRteOwner(supportOwner)

    // 🚨 NOUVEAU : On choisit la bonne image générique en fonction du mot-clé !
    val placeholderRes = if (AppConfig.siteShowSchemes.value) {
        when {
            isRteTubularPylon -> R.drawable.ic_support_power_pylon
            supportNature != null && (supportNature.contains("chateau", true) || supportNature.contains("château", true)) -> R.drawable.ic_support_water_tower
            supportNature != null && supportNature.contains("autostable", true) -> R.drawable.ic_support_lattice_tower
            supportNature != null && supportNature.contains("tubulaire", true) -> R.drawable.ic_support_tubular_mast
            supportNature != null && (supportNature.contains("haubane", true) || supportNature.contains("haubané", true)) -> R.drawable.ic_support_guyed_mast
            supportNature != null && (supportNature.contains("immeuble", true) || supportNature.contains("bâtiment", true) || supportNature.contains("toit", true)) -> R.drawable.ic_support_building
            supportNature != null && (supportNature.contains("religieux", true) || supportNature.contains("eglise", true) || supportNature.contains("église", true) || supportNature.contains("clocher", true) || supportNature.contains("chapelle", true)) -> R.drawable.ic_support_religious_monument
            supportNature != null && supportNature.contains("phare", true) -> R.drawable.ic_support_lighthouse
            supportNature != null && (supportNature.contains("semaphore", true) || supportNature.contains("sémaphore", true)) -> R.drawable.ic_support_semaphore
            supportNature != null && supportNature.contains("silo", true) -> R.drawable.ic_support_silo
            supportNature != null && (supportNature.contains("terrasse", true) || supportNature.contains("toit-terrasse", true)) -> R.drawable.ic_support_building
            supportNature != null && supportNature.contains("pylône", true) -> R.drawable.ic_support_lattice_tower
            else -> null // Si aucun mot-clé ne correspond
        }
    } else null
    val themeMode by AppConfig.themeMode
    val useOneUi = AppConfig.useOneUiDesign
    val isSystemDark = isSystemInDarkTheme()
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemDark)

    val thumbnailShape = if (useOneUi) RoundedCornerShape(16.dp) else RoundedCornerShape(8.dp)
    val badgeShape = if (useOneUi) RoundedCornerShape(24.dp) else RoundedCornerShape(12.dp)
    val pillButtonShape = if (useOneUi) CircleShape else RoundedCornerShape(12.dp)

    val viewerBgBaseColor = if (isDark) Color.Black else Color.White
    val viewerContentColor = if (isDark) Color.White else Color.Black
    val overlayButtonBg = if (isDark) Color.Black.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.7f)

    var selectedPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var selectedPhotosSnapshot by remember { mutableStateOf<List<CommunityPhoto>>(emptyList()) }
    var exifDialogPhoto by remember { mutableStateOf<CommunityPhoto?>(null) }
    var reportDialogPhoto by remember { mutableStateOf<CommunityPhoto?>(null) }
    val showPhotoExif = AppConfig.siteShowPhotoExif.value
    LaunchedEffect(showPhotoExif) {
        if (!showPhotoExif) exifDialogPhoto = null
    }
    // 🚨 AJOUT : Variable pour afficher le château d'eau en grand
    var showPlaceholderFullScreen by remember { mutableStateOf(false) }

    // 🚨 NOUVEAU : On gère le titre dynamiquement
    val showSchemaTitle = !isAnalyzingPhotos && displayPhotos.isEmpty() && placeholderRes != null

    val sectionTitle = if (showSchemaTitle) {
        stringResource(R.string.appstrings_support_diagram)
    } else {
        stringResource(R.string.appstrings_site_photos_and_schemes_option)
    }

    // 🚨 NOUVEAU : Si on n'a ni photos, ni schéma, ET qu'on ne peut pas uploader, on masque TOUT !
    if (!isAnalyzingPhotos && displayPhotos.isEmpty() && placeholderRes == null && (!canUpload || onAddPhotoClick == null)) {
        return // On ne dessine absolument rien, le bloc disparaît !
    }

    val photoExportScope = rememberCoroutineScope()
    val txtPhotoCopy = stringResource(R.string.appstrings_photo_copy)
    val txtPhotoDownload = stringResource(R.string.appstrings_photo_download)
    val txtPhotoCopiedToClipboard = stringResource(R.string.appstrings_photo_copied_to_clipboard)
    val txtPhotoSavedToGallery = stringResource(R.string.appstrings_photo_saved_to_gallery)
    val txtPhotoExportFailed = stringResource(R.string.appstrings_photo_export_failed)
    val txtPhotoReport = stringResource(R.string.appstrings_photo_report_action)
    val canReportPhotos = SignalQuestPhotoReporter.canReport()
    var photoExportInProgress by remember { mutableStateOf(false) }
    val sizing = LocalGeoTowerUiSizing.current

    fun runPhotoExport(successMessage: String, action: suspend () -> Unit) {
        if (photoExportInProgress) return
        photoExportInProgress = true
        photoExportScope.launch {
            try {
                action()
                Toast.makeText(context, successMessage, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                AppLogger.w(TAG_PHOTO_EXPORT, "Photo export failed", e)
                Toast.makeText(context, txtPhotoExportFailed, Toast.LENGTH_SHORT).show()
            } finally {
                photoExportInProgress = false
            }
        }
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp)).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PhotoCamera, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                Text(sectionTitle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(12.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (!isOnline) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (placeholderRes != null) 16.dp else 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(sizing.component(48.dp))
                    )
                    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                    Text(
                        text = stringResource(R.string.appstrings_community_photos_offline),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium,
                        style = sizing.textStyle(MaterialTheme.typography.bodyMedium)
                    )
                }

                if (placeholderRes != null) {
                    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            Image(
                                painter = painterResource(id = placeholderRes),
                                contentDescription = stringResource(R.string.appstrings_support_image_desc),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(sizing.component(120.dp))
                                    .clip(thumbnailShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { showPlaceholderFullScreen = true }
                            )
                        }
                    }
                }
            } else {
                // 🌐 LOGIQUE EN LIGNE
                if (isAnalyzingPhotos) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(sizing.component(120.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        LoadingIndicator(
                            modifier = Modifier.size(sizing.component(32.dp)),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(sizing.spacing(10.dp)))
                        Text(
                            text = stringResource(R.string.appstrings_community_photos_duplicate_checking),
                            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else LazyRow(horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp)), modifier = Modifier.fillMaxWidth()) {

                    // 🚨 VÉRIFICATION : EST-CE QUE L'OPÉRATEUR EST FREE ?
                    if (operatorName != null && operatorName.contains("FREE", ignoreCase = true)) {

                        if (displayPhotos.isNotEmpty()) {
                            itemsIndexed(displayPhotos, key = { _, photo -> photo.url }) { index, photo ->
                                Box(
                                    modifier = Modifier
                                        .size(sizing.component(120.dp))
                                        .clip(thumbnailShape)
                                        .clickable {
                                            selectedPhotosSnapshot = displayPhotos
                                            selectedPhotoIndex = index
                                        }
                                ) {
                                    PhotoAsyncImage(
                                        model = photo.url,
                                        contentDescription = stringResource(R.string.appstrings_site_photo_desc),
                                        contentScale = ContentScale.Crop,
                                        fallback = painterResource(id = placeholderRes ?: R.drawable.ic_support_water_tower),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        if (displayPhotos.isNotEmpty() && placeholderRes != null) {
                            item {
                                Box(
                                    modifier = Modifier.height(sizing.component(120.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(sizing.component(2.dp))
                                            .height(sizing.component(80.dp))
                                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    )
                                }
                            }
                        }

                        // 1. POUR FREE : ON AFFICHE L'IMAGE (Si on en a trouvé une correspondante)
                        if (placeholderRes != null) {
                            item {
                                Image(
                                    painter = painterResource(id = placeholderRes), // 🪄 L'image s'adapte toute seule !
                                    contentDescription = stringResource(R.string.appstrings_support_image_desc),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(sizing.component(120.dp))
                                        .clip(thumbnailShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { showPlaceholderFullScreen = true }
                                )
                            }
                        }

                        if (canUpload && onAddPhotoClick != null) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .size(sizing.component(120.dp))
                                        .clip(thumbnailShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), thumbnailShape)
                                        .clickable { onAddPhotoClick() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Outbox,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(sizing.component(28.dp))
                                        )
                                        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                                        Text(
                                            text = stringResource(R.string.appstrings_upload_photos_prompt),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = sizing.spacing(8.dp))
                                        )
                                    }
                                }
                            }
                        }

                    } else {

                        // 2. POUR LES AUTRES OPÉRATEURS : ON AFFICHE D'ABORD LES VRAIES PHOTOS
                        if (displayPhotos.isNotEmpty()) {
                            itemsIndexed(displayPhotos, key = { _, photo -> photo.url }) { index, photo ->
                                Box(
                                    modifier = Modifier
                                        .size(sizing.component(120.dp))
                                        .clip(thumbnailShape)
                                        .clickable {
                                            selectedPhotosSnapshot = displayPhotos
                                            selectedPhotoIndex = index
                                        }
                                ) {
                                    PhotoAsyncImage(
                                        model = photo.url,
                                        contentDescription = stringResource(R.string.appstrings_site_photo_desc),
                                        contentScale = ContentScale.Crop,
                                        fallback = painterResource(id = placeholderRes ?: R.drawable.ic_support_water_tower),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        // 🚨 AJOUT : LA BARRE DE SÉPARATION VERTICALE
                        // Elle s'affiche uniquement si on a des vraies photos ET un schéma à montrer
                        if (displayPhotos.isNotEmpty() && placeholderRes != null) {
                            item {
                                Box(
                                    modifier = Modifier.height(sizing.component(120.dp)), // Même hauteur que le carrousel
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(sizing.component(2.dp)) // Épaisseur de la ligne
                                            .height(sizing.component(80.dp)) // Un peu plus petite que les photos pour faire élégant
                                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    )
                                }
                            }
                        }

                        // 3. ENSUITE, ON AFFICHE L'IMAGE GÉNÉRIQUE (Si on en a trouvé une correspondante)
                        if (placeholderRes != null) {
                            item {
                                Image(
                                    painter = painterResource(id = placeholderRes), // 🪄 L'image s'adapte toute seule !
                                    contentDescription = stringResource(R.string.appstrings_support_image_desc),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(sizing.component(120.dp))
                                        .clip(thumbnailShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { showPlaceholderFullScreen = true }
                                )
                            }
                        }

                        // 4. ENFIN, LE BOUTON D'UPLOAD (opérateur supporté par SignalQuest)
                        // Il se mettra en tout dernier
                        if (canUpload && onAddPhotoClick != null) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .size(sizing.component(120.dp))
                                        .clip(thumbnailShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), thumbnailShape)
                                        .clickable { onAddPhotoClick() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Outbox,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(sizing.component(28.dp))
                                        )
                                        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                                        Text(
                                            text = stringResource(R.string.appstrings_upload_photos_prompt),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = sizing.spacing(8.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 🚨 DIALOGUE PLEIN ÉCRAN POUR LE SUPPORT GÉNÉRIQUE
    // On l'affiche seulement si on a cliqué ET qu'on a bien une image à montrer
    if (showPlaceholderFullScreen && placeholderRes != null) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showPlaceholderFullScreen = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            FullScreenDialogWindow()
            val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            Surface(modifier = Modifier.fillMaxSize(), color = viewerBgBaseColor) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // L'image au centre
                    Image(
                        painter = painterResource(id = placeholderRes), // 🪄 L'image en plein écran s'adapte !
                        contentDescription = stringResource(R.string.appstrings_support_image_full_screen_desc),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { showPlaceholderFullScreen = false })
                            }
                    )

                    // La croix de fermeture
                    IconButton(
                        onClick = { showPlaceholderFullScreen = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = statusBarTopPadding + sizing.spacing(8.dp), end = sizing.spacing(4.dp))
                            .background(overlayButtonBg, shape = CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.appstrings_close), tint = viewerContentColor)
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(
                                start = sizing.spacing(16.dp),
                                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp
                            ),
                        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhotoViewerActionButton(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = txtPhotoCopy,
                            backgroundColor = overlayButtonBg,
                            contentColor = viewerContentColor,
                            enabled = !photoExportInProgress,
                            onClick = {
                                runPhotoExport(txtPhotoCopiedToClipboard) {
                                    copyDrawablePhotoToClipboard(context, placeholderRes, favoriteScopeId)
                                }
                            }
                        )
                        PhotoViewerActionButton(
                            imageVector = Icons.Default.Download,
                            contentDescription = txtPhotoDownload,
                            backgroundColor = overlayButtonBg,
                            contentColor = viewerContentColor,
                            enabled = !photoExportInProgress,
                            onClick = {
                                runPhotoExport(txtPhotoSavedToGallery) {
                                    saveDrawablePhotoToGallery(context, placeholderRes, favoriteScopeId)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (selectedPhotoIndex != null) {
        val viewerPhotos = selectedPhotosSnapshot.ifEmpty { displayPhotos }
        if (viewerPhotos.isEmpty()) {
            LaunchedEffect(Unit) {
                selectedPhotoIndex = null
                selectedPhotosSnapshot = emptyList()
            }
        } else {
        // --- On utilise filteredPhotos ---
        val infiniteLoop = AppConfig.photoCarouselInfiniteLoop.value && viewerPhotos.size > 1
        val initialPhotoIndex = selectedPhotoIndex!!.coerceIn(0, viewerPhotos.lastIndex)
        val pagerPageCount = photoCarouselPageCount(viewerPhotos.size, infiniteLoop)
        val initialPagerPage = photoCarouselInitialPage(initialPhotoIndex, viewerPhotos.size, infiniteLoop)
        val pagerState = rememberPagerState(initialPage = initialPagerPage, pageCount = { pagerPageCount })
        val currentPhotoIndex = photoCarouselRealIndex(pagerState.currentPage, viewerPhotos.size, infiniteLoop)
        val currentPhoto = viewerPhotos[currentPhotoIndex]
        val currentPhotoSourceId = currentPhoto.resolvedSourceId()
        val fullScreenTitle = stringResource(R.string.appstrings_community_photos_viewer_title)
        val canFavoriteCurrentPhoto = canSelectFavoritePhoto && currentPhotoSourceId != null
        val isCurrentPhotoFavorite = canSelectFavoritePhoto && isFavoritePhoto(currentPhoto)

        val dismissOffset = remember { Animatable(0f) }
        val coroutineScope = rememberCoroutineScope()
        var viewerContainerSize by remember { mutableStateOf(IntSize.Zero) }
        var photoSourceSizes by remember(viewerPhotos) { mutableStateOf<Map<Int, IntSize>>(emptyMap()) }
        var currentPhotoZoomed by remember { mutableStateOf(false) }

        Dialog(
            onDismissRequest = {
                selectedPhotoIndex = null
                selectedPhotosSnapshot = emptyList()
                coroutineScope.launch { dismissOffset.snapTo(0f) }
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            FullScreenDialogWindow()
            val bgAlpha = (1f - (abs(dismissOffset.value) / 800f)).coerceIn(0f, 1f)
            // L'habillage se cale sur le visionneur, pas sur les bords calculés de la photo : sinon il flotte
            // au milieu du fond dès que l'image ne remplit pas l'écran.
            val chromeSidePadding = sizing.spacing(16.dp)
            val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navigationBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val photoBottomPadding = navigationBottomPadding + 12.dp

            // --- VOILES DÉGRADÉS ---
            // Pleine largeur du visionneur, et non l'emprise de la photo : sinon le rectangle du voile
            // se voit sur les marges et l'habillage se retrouve moitié sur le voile, moitié sur le fond nu.
            val topScrimHeight = statusBarTopPadding + PHOTO_VIEWER_TOP_SCRIM_HEIGHT
            val bottomScrimHeight = photoBottomPadding + PHOTO_VIEWER_BOTTOM_SCRIM_HEIGHT
            val topScrimBrush = remember(viewerBgBaseColor) { photoViewerTopScrimBrush(viewerBgBaseColor) }
            val bottomScrimBrush = remember(viewerBgBaseColor) { photoViewerBottomScrimBrush(viewerBgBaseColor) }
            // Tout l'habillage haut/bas repose sur le voile : couleur du thème partout, sans pastille.
            val chromeContentColor = viewerContentColor
            val chromeButtonBg = Color.Transparent
            val useLiveViewerGlass = isLiveLiquidGlassActive(useOneUi = useOneUi)
            val photoBackdrop = rememberLiquidGlassBackdropState(enabled = useLiveViewerGlass)

            Surface(modifier = Modifier.fillMaxSize(), color = viewerBgBaseColor.copy(alpha = bgAlpha)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { viewerContainerSize = it }
                        .graphicsLayer { translationY = dismissOffset.value }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .liquidGlassBackdropSource(photoBackdrop)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            userScrollEnabled = !currentPhotoZoomed
                        ) { page ->
                        val realPage = photoCarouselRealIndex(page, viewerPhotos.size, infiniteLoop)
                        var scale by remember { mutableFloatStateOf(1f) }
                        var offset by remember { mutableStateOf(Offset.Zero) }
                        var containerSize by remember { mutableStateOf(IntSize.Zero) }

                        val isZoomed = scale > PHOTO_VIEWER_ZOOMED_THRESHOLD

                        fun setZoomState(nextScale: Float, nextOffset: Offset) {
                            scale = nextScale
                            offset = if (nextScale > PHOTO_VIEWER_ZOOMED_THRESHOLD) {
                                clampedPhotoOffset(nextOffset, nextScale, containerSize, photoSourceSizes[realPage])
                            } else {
                                Offset.Zero
                            }
                            if (pagerState.currentPage == page) {
                                currentPhotoZoomed = nextScale > PHOTO_VIEWER_ZOOMED_THRESHOLD
                            }
                        }

                        LaunchedEffect(pagerState.currentPage) {
                            if (pagerState.currentPage != page) {
                                setZoomState(PHOTO_VIEWER_MIN_SCALE, Offset.Zero)
                            } else {
                                currentPhotoZoomed = isZoomed
                            }
                        }

                        LaunchedEffect(containerSize, photoSourceSizes[realPage]) {
                            if (isZoomed) {
                                setZoomState(scale, offset)
                            }
                        }

                        val transformState = rememberTransformableState { centroid, zoomChange, panChange, _ ->
                            val previousScale = scale
                            val rawScale = (previousScale * zoomChange).coerceIn(
                                PHOTO_VIEWER_MIN_SCALE,
                                PHOTO_VIEWER_MAX_SCALE
                            )
                            val nextScale = if (rawScale < PHOTO_VIEWER_RESET_THRESHOLD) {
                                PHOTO_VIEWER_MIN_SCALE
                            } else {
                                rawScale
                            }

                            if (nextScale <= PHOTO_VIEWER_ZOOMED_THRESHOLD) {
                                setZoomState(PHOTO_VIEWER_MIN_SCALE, Offset.Zero)
                            } else {
                                val scaleRatio = nextScale / previousScale.coerceAtLeast(PHOTO_VIEWER_MIN_SCALE)
                                val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                                val centroidFromCenter = if (centroid == Offset.Unspecified) {
                                    Offset.Zero
                                } else {
                                    centroid - center
                                }
                                val transformedOffset =
                                    offset * scaleRatio + centroidFromCenter * (1f - scaleRatio) + panChange
                                setZoomState(nextScale, transformedOffset)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { containerSize = it }
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = { tapOffset ->
                                            if (scale > PHOTO_VIEWER_ZOOMED_THRESHOLD) {
                                                setZoomState(PHOTO_VIEWER_MIN_SCALE, Offset.Zero)
                                            } else {
                                                val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                                                val tapFromCenter = tapOffset - center
                                                val focusedOffset = tapFromCenter * (1f - PHOTO_VIEWER_DOUBLE_TAP_SCALE)
                                                setZoomState(PHOTO_VIEWER_DOUBLE_TAP_SCALE, focusedOffset)
                                            }
                                        }
                                    )
                                }
                                .pointerInput(isZoomed) {
                                    if (!isZoomed) {
                                        detectVerticalDragGestures(
                                            onDragEnd = {
                                                if (dismissOffset.value > 250f) {
                                                    selectedPhotoIndex = null
                                                    selectedPhotosSnapshot = emptyList()
                                                    coroutineScope.launch { dismissOffset.snapTo(0f) }
                                                } else {
                                                    coroutineScope.launch { dismissOffset.animateTo(0f) }
                                                }
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                coroutineScope.launch {
                                                    val newOffset = (dismissOffset.value + dragAmount).coerceAtLeast(0f)
                                                    dismissOffset.snapTo(newOffset)
                                                }
                                            }
                                        )
                                    }
                                }
                                .transformable(
                                    state = transformState,
                                    canPan = { scale > PHOTO_VIEWER_ZOOMED_THRESHOLD },
                                    lockRotationOnZoomPan = true
                                )
                        ) {
                            // --- On utilise filteredPhotos ---
                            PhotoAsyncImage(
                                model = viewerPhotos[realPage].url,
                                contentDescription = stringResource(R.string.appstrings_full_screen_photo_desc),
                                contentScale = ContentScale.Fit,
                                containerColor = Color.Transparent,
                                indicatorColor = viewerContentColor,
                                onSuccess = { state ->
                                    val drawable = state.result.drawable
                                    if (drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
                                        photoSourceSizes = photoSourceSizes + (realPage to IntSize(drawable.intrinsicWidth, drawable.intrinsicHeight))
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = scale,
                                        scaleY = scale,
                                        translationX = offset.x,
                                        translationY = offset.y
                                    )
                            )
                        }
                    }

                    // --- VOILES DÉGRADÉS (purement décoratifs : ils ne captent aucun geste) ---
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(topScrimHeight)
                            .alpha(bgAlpha)
                            .background(topScrimBrush)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(bottomScrimHeight)
                            .alpha(bgAlpha)
                            .background(bottomScrimBrush)
                    )
                    }

                    CompositionLocalProvider(LocalLiquidGlassBackdrop provides photoBackdrop) {
                    // --- FLÈCHE GAUCHE ---
                    if (infiniteLoop || pagerState.currentPage > 0) {
                        LiquidGlassSurface(
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = chromeSidePadding)
                                .size(sizing.component(28.dp)),
                            fallbackColor = overlayButtonBg,
                            fallbackContentColor = viewerContentColor,
                            glassContentColor = viewerContentColor,
                            glassShadowElevation = 6.dp,
                            useLiveBackdrop = true
                        ) {
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.appstrings_previous), tint = viewerContentColor, modifier = Modifier.size(sizing.component(20.dp)))
                            }
                        }
                    }

                    // --- FLÈCHE DROITE (On utilise filteredPhotos.size) ---
                    if (infiniteLoop || pagerState.currentPage < pagerPageCount - 1) {
                        LiquidGlassSurface(
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = chromeSidePadding)
                                .size(sizing.component(28.dp)),
                            fallbackColor = overlayButtonBg,
                            fallbackContentColor = viewerContentColor,
                            glassContentColor = viewerContentColor,
                            glassShadowElevation = 6.dp,
                            useLiveBackdrop = true
                        ) {
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(pagerPageCount - 1))
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.appstrings_next), tint = viewerContentColor, modifier = Modifier.size(sizing.component(20.dp)))
                            }
                        }
                    }

                    // --- TEXTES EN HAUT ---
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(
                                top = statusBarTopPadding + sizing.spacing(14.dp),
                                start = sizing.spacing(56.dp),
                                end = sizing.spacing(56.dp)
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = fullScreenTitle,
                            color = chromeContentColor,
                            style = sizing.textStyle(MaterialTheme.typography.titleLarge).copy(
                                // Halo de la couleur du fond : noir en sombre, blanc en clair.
                                shadow = androidx.compose.ui.graphics.Shadow(color = viewerBgBaseColor, blurRadius = 8f)
                            ),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(
                                top = statusBarTopPadding + sizing.spacing(14.dp),
                                start = sizing.spacing(12.dp)
                            ),
                        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canFavoriteCurrentPhoto) {
                            PhotoFavoriteButton(
                                isFavorite = isCurrentPhotoFavorite,
                                modifier = Modifier,
                                backgroundColor = chromeButtonBg,
                                contentColor = chromeContentColor,
                                onClick = { toggleFavoritePhoto(currentPhoto) }
                            )
                        }
                    }

                    LiquidGlassSurface(
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(
                                top = statusBarTopPadding + sizing.spacing(8.dp),
                                end = sizing.spacing(4.dp)
                            ),
                        fallbackColor = chromeButtonBg,
                        fallbackContentColor = chromeContentColor,
                        glassContentColor = chromeContentColor,
                        glassShadowElevation = 6.dp,
                        useLiveBackdrop = true
                    ) {
                        IconButton(
                            onClick = {
                                selectedPhotoIndex = null
                                selectedPhotosSnapshot = emptyList()
                                coroutineScope.launch { dismissOffset.snapTo(0f) }
                            }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.appstrings_close), tint = chromeContentColor)
                        }
                    }

                    // --- AUTEUR ET DATE ---
                    val hasCurrentPhotoCaption = !currentPhoto.author.isNullOrBlank() || !currentPhoto.date.isNullOrBlank()
                    val hasCurrentPhotoInfo = true
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(bottom = photoBottomPadding, start = chromeSidePadding),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasCurrentPhotoInfo) {
                                PhotoInfoButton(
                                    modifier = Modifier,
                                    backgroundColor = chromeButtonBg,
                                    contentColor = chromeContentColor,
                                    onClick = { exifDialogPhoto = currentPhoto }
                                )
                            }
                            PhotoViewerActionButton(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = txtPhotoCopy,
                                backgroundColor = chromeButtonBg,
                                contentColor = chromeContentColor,
                                enabled = !photoExportInProgress,
                                onClick = {
                                    runPhotoExport(txtPhotoCopiedToClipboard) {
                                        copyCommunityPhotoToClipboard(context, currentPhoto, favoriteScopeId)
                                    }
                                }
                            )
                            PhotoViewerActionButton(
                                imageVector = Icons.Default.Download,
                                contentDescription = txtPhotoDownload,
                                backgroundColor = chromeButtonBg,
                                contentColor = chromeContentColor,
                                enabled = !photoExportInProgress,
                                onClick = {
                                    runPhotoExport(txtPhotoSavedToGallery) {
                                        saveCommunityPhotoToGallery(context, currentPhoto, favoriteScopeId)
                                    }
                                }
                            )
                            // Seules les photos SignalQuest sont signalables : c'est la seule source
                            // dont l'API accepte un signalement, et le seul identifiant exploitable.
                            val reportablePhotoId = currentPhoto.signalQuestPhotoIdOrNull()
                            if (reportablePhotoId != null && canReportPhotos) {
                                PhotoViewerActionButton(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = txtPhotoReport,
                                    backgroundColor = chromeButtonBg,
                                    contentColor = chromeContentColor,
                                    enabled = true,
                                    onClick = { reportDialogPhoto = currentPhoto }
                                )
                            }
                        }
                        if (hasCurrentPhotoCaption) {
                            Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                            // Sur le voile la légende n'a plus besoin de pastille : elle s'aligne sur les boutons.
                            LiquidGlassSurface(
                                shape = badgeShape,
                                fallbackColor = chromeButtonBg,
                                fallbackContentColor = chromeContentColor,
                                glassContentColor = chromeContentColor,
                                glassShadowElevation = 6.dp,
                                useLiveBackdrop = true
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        horizontal = sizing.spacing(if (useLiveViewerGlass) 10.dp else 4.dp),
                                        vertical = sizing.spacing(if (useLiveViewerGlass) 4.dp else 0.dp)
                                    ),
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    if (!currentPhoto.author.isNullOrBlank() && currentPhoto.author != "null") {
                                        Text(text = stringResource(R.string.photo_by_author, currentPhoto.author), color = chromeContentColor, style = sizing.textStyle(MaterialTheme.typography.labelMedium), fontWeight = FontWeight.Bold)
                                    }
                                    val formattedDate = formatPhotoDate(currentPhoto.date)
                                    if (formattedDate.isNotEmpty()) {
                                        Text(text = stringResource(R.string.photo_on_date, formattedDate), color = chromeContentColor.copy(alpha = 0.8f), style = sizing.textStyle(MaterialTheme.typography.labelSmall))
                                    }
                                }
                            }
                        }
                    }

                    // --- COMPTEUR (On utilise filteredPhotos.size) ---
                    if (viewerPhotos.size > 1) {
                        LiquidGlassSurface(
                            shape = pillButtonShape,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(bottom = photoBottomPadding, end = chromeSidePadding),
                            fallbackColor = chromeButtonBg,
                            fallbackContentColor = chromeContentColor,
                            glassContentColor = chromeContentColor,
                            glassShadowElevation = 6.dp,
                            useLiveBackdrop = true
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(6.dp)),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(imageVector = Icons.Default.Collections, contentDescription = null, tint = chromeContentColor, modifier = Modifier.size(sizing.component(18.dp)))
                                Spacer(modifier = Modifier.height(sizing.spacing(2.dp)))
                                Text(text = "${currentPhotoIndex + 1} / ${viewerPhotos.size}", color = chromeContentColor, style = sizing.textStyle(MaterialTheme.typography.labelSmall), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // --- INDICATEURS "PILULE" (On utilise filteredPhotos.size) ---
                    if (viewerPhotos.size > 1) {
                        var containerWidth by remember { mutableStateOf(0) }

                        LiquidGlassSurface(
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = photoBottomPadding)
                                .onSizeChanged { containerWidth = it.width },
                            fallbackColor = chromeButtonBg,
                            fallbackContentColor = chromeContentColor,
                            glassContentColor = chromeContentColor,
                            glassShadowElevation = 6.dp,
                            useLiveBackdrop = true
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(6.dp))
                                    .pointerInput(viewerPhotos.size) {
                                        detectDragGestures { change, _ ->
                                            if (containerWidth > 0) {
                                                val positionX = change.position.x.coerceIn(0f, containerWidth.toFloat())
                                                val progress = positionX / containerWidth.toFloat()
                                                val targetIndex = (progress * (viewerPhotos.size - 1)).toInt()
                                                if (targetIndex != currentPhotoIndex) {
                                                    val targetPage = photoCarouselTargetPage(
                                                        currentPage = pagerState.currentPage,
                                                        targetIndex = targetIndex,
                                                        itemCount = viewerPhotos.size,
                                                        infiniteLoop = infiniteLoop
                                                    )
                                                    coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
                                                }
                                            }
                                            change.consume()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)), verticalAlignment = Alignment.CenterVertically) {
                                    val maxDots = 5
                                    val startDot = (currentPhotoIndex - maxDots / 2).coerceIn(0, maxOf(0, viewerPhotos.size - maxDots))
                                    val endDot = minOf(startDot + maxDots, viewerPhotos.size)

                                    (startDot until endDot).forEach { iteration ->
                                        val isActive = currentPhotoIndex == iteration
                                        val dotColor = if (isActive) {
                                            chromeContentColor
                                        } else {
                                            chromeContentColor.copy(alpha = 0.45f)
                                        }

                                        val animatedWidth by animateDpAsState(targetValue = if (isActive) 18.dp else 8.dp, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "pillWidth")

                                        Box(
                                            modifier = Modifier.height(sizing.component(24.dp)).width(sizing.component(if (isActive) 24.dp else 12.dp)).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                                                val targetPage = photoCarouselTargetPage(
                                                    currentPage = pagerState.currentPage,
                                                    targetIndex = iteration,
                                                    itemCount = viewerPhotos.size,
                                                    infiniteLoop = infiniteLoop
                                                )
                                                coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
                                            },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(modifier = Modifier.size(width = animatedWidth, height = 7.dp).clip(CircleShape).background(dotColor))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
    }

    exifDialogPhoto?.let { photo ->
        PhotoExifDialog(
            photo = photo,
            showExif = showPhotoExif,
            onDismiss = { exifDialogPhoto = null }
        )
    }

    reportDialogPhoto?.let { photo ->
        photo.signalQuestPhotoIdOrNull()?.let { photoId ->
            PhotoReportDialog(
                photoId = photoId,
                siteId = signalQuestSiteId,
                photoUrl = photo.url,
                operatorLabel = photo.operatorDisplayLabel(),
                onDismiss = { reportDialogPhoto = null },
                onReported = { message -> Toast.makeText(context, message, Toast.LENGTH_LONG).show() }
            )
        }
    }
}

@Composable
internal fun PhotoViewerActionButton(
    imageVector: ImageVector,
    contentDescription: String,
    backgroundColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(sizing.component(32.dp))
            .background(backgroundColor, CircleShape)
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = contentColor.copy(alpha = if (enabled) 1f else 0.38f),
            modifier = Modifier.size(sizing.component(18.dp))
        )
    }
}

@Composable
private fun PhotoFavoriteButton(
    isFavorite: Boolean,
    modifier: Modifier,
    backgroundColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(sizing.component(32.dp))
            .background(backgroundColor, CircleShape)
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = stringResource(
                if (isFavorite) {
                    R.string.appstrings_photo_favorite_remove_desc
                } else {
                    R.string.appstrings_photo_favorite_set_desc
                }
            ),
            tint = if (isFavorite) favoritePhotoColor else contentColor,
            modifier = Modifier.size(sizing.component(18.dp))
        )
    }
}

@Composable
private fun PhotoInfoButton(
    modifier: Modifier,
    backgroundColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(sizing.component(32.dp))
            .background(backgroundColor, CircleShape)
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = stringResource(R.string.appstrings_photo_exif_info_desc),
            tint = contentColor,
            modifier = Modifier.size(sizing.component(18.dp))
        )
    }
}

@Composable
internal fun PhotoExifDialog(
    photo: CommunityPhoto,
    showExif: Boolean = true,
    onDismiss: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val items = if (showExif) exifDisplayItems(photo.exifMetadata) else emptyList()
    val coordinate = remember(photo.exifMetadata, showExif) {
        if (showExif) exifCoordinate(photo.exifMetadata) else null
    }
    val dialogShape = RoundedCornerShape(sizing.component(18.dp))
    val mapShape = RoundedCornerShape(sizing.component(12.dp))

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = dialogShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = sizing.component(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = sizing.component(640.dp))
                    .padding(sizing.spacing(20.dp))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.appstrings_community_photo_info_title),
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.appstrings_close), modifier = Modifier.size(sizing.component(24.dp)))
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                    Text(
                        text = stringResource(R.string.appstrings_about_sources),
                        style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = photo.communityName,
                        style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    photo.operatorDisplayLabelForDuplicate()?.let { operator ->
                        Spacer(modifier = Modifier.height(sizing.spacing(10.dp)))
                        Text(
                            text = stringResource(R.string.appstrings_signalquest_coverage_detail_operator),
                            style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = operator,
                            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (photo.duplicateOperatorLabels.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(sizing.spacing(10.dp)))
                        Text(
                            text = stringResource(R.string.appstrings_community_photo_hidden_operators),
                            style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = photo.duplicateOperatorLabels.joinToString(", "),
                            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    coordinate?.let { point ->
                        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                        Text(
                            text = stringResource(R.string.appstrings_photo_exif_gps_position),
                            style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                        SharedMiniMapCard(
                            modifier = Modifier.fillMaxWidth(),
                            centerLat = point.latitude,
                            centerLon = point.longitude,
                            mappedAntennas = emptyList(),
                            blockShape = mapShape,
                            cardBorder = BorderStroke(sizing.component(1.dp), MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            onMapReady = {},
                            initialZoom = 17.0,
                            allowGestures = true
                        )
                    }

                    if (items.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                        Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
                            items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = photoExifLabel(item.key),
                                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(sizing.spacing(16.dp)))
                                    Text(
                                        text = item.value,
                                        style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
