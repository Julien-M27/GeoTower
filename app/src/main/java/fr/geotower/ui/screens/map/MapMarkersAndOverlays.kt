package fr.geotower.ui.screens.map
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.view.MotionEvent
import android.view.Surface as AndroidSurface
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.LocationDisabled
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import fr.geotower.data.upload.SignalQuestUploadDraftStore
import fr.geotower.data.api.GeoTowerDataCoverage
import fr.geotower.data.api.NominatimApi
import fr.geotower.data.api.RouteApi
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.CommuneNameRow
import fr.geotower.ui.components.SecureScreenEffect
import fr.geotower.ui.components.liquidGlassBackdropSource
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.RadioMapMarker
import fr.geotower.data.models.RadioServiceMasks
import fr.geotower.data.AdminAreaExtent
import fr.geotower.data.models.SiteHsEntity
import fr.geotower.data.trip.TripFollowStatus
import fr.geotower.data.trip.TripOrderOptimizer
import fr.geotower.data.trip.TripPlan
import fr.geotower.data.trip.NAV_APPROACH_MIN_METERS
import fr.geotower.data.trip.NAV_APPROACH_REFRESH_METERS
import fr.geotower.data.trip.NAV_CAMERA_AHEAD_FRACTION
import fr.geotower.data.trip.NAV_CAMERA_MAX_AHEAD_FRACTION
import fr.geotower.data.trip.NAV_FOLLOW_ZOOM
import fr.geotower.data.trip.normalizeDegrees
import fr.geotower.data.trip.TripHeadingSmoother
import fr.geotower.data.trip.computeTripFollowStatus
import fr.geotower.data.trip.haversineMeters
import fr.geotower.data.trip.navigationCameraTarget
import fr.geotower.data.trip.routeHeadingAhead
import fr.geotower.data.trip.tripRouteErrorMessageRes
import fr.geotower.data.trip.TripRouteProgress
import fr.geotower.data.trip.headingAlignedToRoute
import fr.geotower.data.trip.remainingLegPoints
import fr.geotower.data.trip.tripRouteProgress
import fr.geotower.data.notifications.TripArrivalNotifier
import fr.geotower.data.upload.SignalQuestUploadTarget
import fr.geotower.data.upload.SignalQuestUploadTargets
import fr.geotower.data.upload.SupportSharedPhotoUploadOperator
import fr.geotower.data.upload.supportSharedPhotoUploadOperators
import fr.geotower.data.trip.TripArrow
import fr.geotower.data.trip.destinationPoint
import fr.geotower.data.trip.metersPerPixel
import fr.geotower.data.trip.tripBoundingBox
import fr.geotower.data.trip.tripDirectionArrows
import fr.geotower.data.trip.tripFlowTrack
import fr.geotower.data.trip.mapSwoopZoom
import fr.geotower.data.trip.tripFrameZoom
import fr.geotower.data.workers.TripReminderScheduler
import fr.geotower.ui.screens.trips.TripScheduleDialog
import fr.geotower.ui.screens.trips.withSchedule
import fr.geotower.data.trip.TripPlanStore
import fr.geotower.data.trip.TripRouteCalculator
import fr.geotower.data.trip.TripStep
import fr.geotower.data.models.isDeclaredActive
import fr.geotower.data.models.physicalSiteKey
import fr.geotower.data.hidden.HiddenSiteRecord
import fr.geotower.data.hidden.HiddenSitesStore
import fr.geotower.ui.components.LiveDatabaseUsageWarningDialog
import fr.geotower.ui.components.PaneAlertDialog
import fr.geotower.ui.components.PaneScopedDialog
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.navigation.ROOT_FALLBACK_ROUTE
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapClusterStrengthProfile
import fr.geotower.utils.PowerProfile
import fr.geotower.utils.AppLogger
import fr.geotower.utils.CommuneNameMatching
import fr.geotower.utils.FrenchAdminAreas
import fr.geotower.utils.FrequencyFilterSelection
import fr.geotower.utils.MapFilterDefaults
import fr.geotower.utils.MobileTechnologyOnly
import fr.geotower.ui.components.GeoTowerSwitch
import fr.geotower.ui.components.rememberLocationFixAction
import fr.geotower.utils.LocationReadiness
import fr.geotower.utils.locationReadiness
import fr.geotower.utils.openAppLocationSettings
import fr.geotower.utils.openLocationSourceSettings
import fr.geotower.utils.rememberLocationReadinessState
import fr.geotower.utils.MapDisplayPrefs
import fr.geotower.utils.MapUtils
import fr.geotower.utils.PersistentMapTileProvider
import fr.geotower.utils.MapProviderRules
import fr.geotower.ui.screens.emitters.OperatorGrid
import fr.geotower.utils.OperatorColorSpec
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.parseServiceDateInt
import fr.geotower.utils.filteredAzimuthsForFrequencySelection
import fr.geotower.utils.FrequencyAzimuths
import fr.geotower.utils.formatSiteDistanceMeters
import fr.geotower.utils.isNetworkAvailable
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.nativeCanvas
import android.os.SystemClock
import fr.geotower.utils.location.FusedMyLocationProvider
import fr.geotower.utils.location.PedestrianDeadReckoning
import fr.geotower.utils.location.RawFix
import fr.geotower.utils.location.SmoothLocationEngine
import org.osmdroid.mapsforge.MapsForgeTileProvider
import org.osmdroid.mapsforge.MapsForgeTileSource
import org.mapsforge.map.rendertheme.InternalRenderTheme
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.mapsforge.map.android.rendertheme.AssetsRenderTheme
import java.io.File
import java.text.Normalizer
import java.util.Locale
import android.os.Environment
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.geotower.R


internal fun siteHideLongPressTimeoutMillis(): Long = SITE_HIDE_LONG_PRESS_TIMEOUT_MS

class AntennaMarker(
    private val mapView: org.osmdroid.views.MapView,
    private val siteAntennas: List<LocalisationEntity>,
    private val primaryColor: Int,
    private val satelliteContrast: Boolean = false,
    private val clusterStrength: Int = AppConfig.DEFAULT_MAP_CLUSTER_STRENGTH,
    private val onLongClick: (() -> Unit)? = null
) : org.osmdroid.views.overlay.Marker(mapView) {

    private val density = mapView.context.resources.displayMetrics.density
    private val symbolScale = MapClusterStrengthProfile.iconScale(clusterStrength)
    private val ptCenter = android.graphics.Point()
    private val longPressHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val touchSlop = android.view.ViewConfiguration.get(mapView.context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var longPressTriggered = false
    private var touchStartedOnMarker = false
    private val longPressRunnable = Runnable {
        longPressTriggered = true
        onLongClick?.invoke()
        mapView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
    }

    // Débord du liseré de contraste, de part et d'autre du trait ou de la pastille (satellite only).
    private val outlineWidthPx = 1.2f * density * symbolScale
    private val thinOutlineWidthPx = 0.9f * density * symbolScale // pastilles FH et bords de cône : liseré plus fin

    // 🚨 NOUVEAU : On redéfinit la HitBox pour qu'elle ignore les faisceaux et soit 100% ronde
    override fun hitTest(event: android.view.MotionEvent, mapView: org.osmdroid.views.MapView): Boolean {
        val pj = mapView.projection
        val screenCoords = android.graphics.Point()
        pj.toPixels(position, screenCoords)

        val dx = event.x - screenCoords.x
        val dy = event.y - screenCoords.y

        // Rayon cliquable fixe de 22dp (englobe juste le rond central, ignore le carré transparent)
        val clickRadius = 22f * density
        return (dx * dx + dy * dy) <= (clickRadius * clickRadius)
    }

    override fun onTouchEvent(event: android.view.MotionEvent, mapView: org.osmdroid.views.MapView): Boolean {
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                // RadiusMarkerClusterer relaie l'événement à tous ses marqueurs. Sans ce test,
                // chacun armait son propre minuteur et le dernier callback écrasait le site choisi.
                if (!hitTest(event, mapView)) {
                    touchStartedOnMarker = false
                    longPressHandler.removeCallbacks(longPressRunnable)
                    return false
                }

                touchStartedOnMarker = true
                downX = event.x
                downY = event.y
                longPressTriggered = false
                longPressHandler.removeCallbacks(longPressRunnable)
                longPressHandler.postDelayed(
                    longPressRunnable,
                    siteHideLongPressTimeoutMillis()
                )
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                if (!touchStartedOnMarker) return false
                val dx = event.x - downX
                val dy = event.y - downY
                if (dx * dx + dy * dy > touchSlop * touchSlop) {
                    longPressHandler.removeCallbacks(longPressRunnable)
                    touchStartedOnMarker = false
                }
            }
            android.view.MotionEvent.ACTION_UP,
            android.view.MotionEvent.ACTION_CANCEL -> {
                if (!touchStartedOnMarker) return false
                longPressHandler.removeCallbacks(longPressRunnable)
                touchStartedOnMarker = false
                if (longPressTriggered) {
                    longPressTriggered = false
                    return true
                }
            }
        }
        return super.onTouchEvent(event, mapView)
    }

    override fun onDetach(mapView: org.osmdroid.views.MapView) {
        longPressHandler.removeCallbacks(longPressRunnable)
        touchStartedOnMarker = false
        super.onDetach(mapView)
    }

    // ✅ NOUVELLE STRUCTURE : On regroupe les couleurs par azimut !
    private class GroupedAzimuthData(
        val azimuth: Float,
        val cos: Float,
        val sin: Float,
        val linePaint: android.graphics.Paint,
        val conePaint: android.graphics.Paint?, // 🚨 NOUVEAU : Le pinceau translucide
        val coneEdgePaint: android.graphics.Paint?,
        val dotColors: List<Int>,
        val lineOutlinePaint: android.graphics.Paint? = null, // liseré de contraste (satellite)
        val coneEdgeOutlinePaint: android.graphics.Paint? = null
    ) {
        val firstConeEdgeCos = Math.cos(Math.toRadians(azimuth.toDouble() - 125.0)).toFloat()
        val firstConeEdgeSin = Math.sin(Math.toRadians(azimuth.toDouble() - 125.0)).toFloat()
        val secondConeEdgeCos = Math.cos(Math.toRadians(azimuth.toDouble() - 55.0)).toFloat()
        val secondConeEdgeSin = Math.sin(Math.toRadians(azimuth.toDouble() - 55.0)).toFloat()
    }

    private class AzimuthPathBatch(
        val entries: List<GroupedAzimuthData>,
        val paint: android.graphics.Paint,
        val outlinePaint: android.graphics.Paint?
    )

    private data class AzimuthDotEntry(
        val azimuth: GroupedAzimuthData,
        val colorIndex: Int
    )

    private class AzimuthDotPathBatch(
        val color: Int,
        val entries: List<AzimuthDotEntry>
    )

    private val precalculatedMobileAzimuths = mutableListOf<GroupedAzimuthData>()
    private val precalculatedFhAzimuths = mutableListOf<GroupedAzimuthData>()
    private var mobileLinePathBatches = emptyList<AzimuthPathBatch>()
    private var mobileConeEdgePathBatches = emptyList<AzimuthPathBatch>()
    private var mobileDotPathBatches = emptyList<AzimuthDotPathBatch>()
    private var fhLinePathBatches = emptyList<AzimuthPathBatch>()
    private var fhDotPathBatches = emptyList<AzimuthDotPathBatch>()
    private val azimuthPath = android.graphics.Path()
    private val coneBounds = android.graphics.RectF()
    private val azimuthBounds = android.graphics.RectF()
    private val canvasClipBounds = android.graphics.Rect()

    // Cache pour les pinceaux (pour éviter d'en recréer 60 fois par seconde)
    private val dotPaints = mutableMapOf<Int, android.graphics.Paint>()
    private fun getDotPaint(colorInt: Int): android.graphics.Paint {
        return dotPaints.getOrPut(colorInt) {
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = colorInt
            }
        }
    }

    private val dotOutlinePaints = mutableMapOf<Int, android.graphics.Paint>()
    private fun getDotOutlinePaint(colorInt: Int): android.graphics.Paint {
        return dotOutlinePaints.getOrPut(colorInt) {
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = MapUtils.contrastOutlineColor(colorInt)
            }
        }
    }

    private fun sortAzimuthOperatorKeys(
        operatorKeys: Set<String>,
        defaultOperatorKey: String?
    ): List<String> {
        val baseOrder = listOf(
            OperatorColors.ORANGE_KEY,
            OperatorColors.BOUYGUES_KEY,
            OperatorColors.SFR_KEY,
            OperatorColors.FREE_KEY
        )
        val ordered = mutableListOf<String>()
        if (defaultOperatorKey != null && defaultOperatorKey in operatorKeys) {
            ordered += defaultOperatorKey
        }
        baseOrder.forEach { key ->
            if (key in operatorKeys && key !in ordered) ordered += key
        }
        OperatorColors.orderedKeys.forEach { key ->
            if (key in operatorKeys && key !in ordered) ordered += key
        }
        return ordered.ifEmpty { operatorKeys.toList() }
    }

    init {
        // 1. On prépare des dictionnaires pour regrouper : Angle -> Liste de Couleurs (Opérateurs)
        val angleToOperatorsMobile = mutableMapOf<Float, MutableSet<String>>()
        val angleToOperatorsFh = mutableMapOf<Float, MutableSet<String>>()

        siteAntennas.forEach { antenna ->
            val operatorKeys = OperatorColors.keysFor(antenna.operateur)
            if (operatorKeys.isEmpty()) return@forEach

            if (!antenna.azimuts.isNullOrBlank()) {
                antenna.azimuts.split(",").mapNotNull { it.trim().toFloatOrNull() }.forEach { az ->
                    angleToOperatorsMobile.getOrPut(az) { mutableSetOf() }.addAll(operatorKeys)
                }
            }

            if (fr.geotower.utils.AppConfig.showTechnoFH.value && !antenna.azimutsFh.isNullOrBlank()) {
                antenna.azimutsFh.split(",").mapNotNull { it.trim().toFloatOrNull() }.forEach { az ->
                    angleToOperatorsFh.getOrPut(az) { mutableSetOf() }.addAll(operatorKeys)
                }
            }
        }

        // L'opérateur par défaut qu'il faut prioriser pour la couleur du trait
        val defaultOperatorKey = OperatorColors.keyFor(fr.geotower.utils.AppConfig.defaultOperator.value)

        // 2. On transforme ces groupes en données de dessin (Cos/Sin précalculés)
        angleToOperatorsMobile.forEach { (az, operatorKeys) ->
            val rad = Math.toRadians(az - 90.0)
            val cos = Math.cos(rad).toFloat()
            val sin = Math.sin(rad).toFloat()

            // On trie pour que la couleur de l'opérateur favori soit en premier (prioritaire)
            val sortedColors = sortAzimuthOperatorKeys(operatorKeys, defaultOperatorKey)
                .map { OperatorColors.colorIntForKey(it, fallback = primaryColor) }
            val mainColor = sortedColors.first()

            val linePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = mainColor
                strokeWidth = 3.5f * density * symbolScale
                strokeCap = android.graphics.Paint.Cap.ROUND
            }

            // Sur orthophoto, le trait est doublé d'un liseré peint dessous : sans lui, un azimut
            // Free (gris) se perd dans le bitume et les toitures (cf. MapUtils.contrastOutlineColor).
            val lineOutlinePaint = if (satelliteContrast) {
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.STROKE
                    color = MapUtils.contrastOutlineColor(mainColor)
                    strokeWidth = 3.5f * density * symbolScale + 2f * outlineWidthPx
                    strokeCap = android.graphics.Paint.Cap.ROUND
                }
            } else {
                null
            }

            // Le pinceau pour le cône (Alpha = 40/255, soit environ 15% d'opacité)
            val conePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = androidx.core.graphics.ColorUtils.setAlphaComponent(mainColor, 50)
            }

            val coneEdgePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = androidx.core.graphics.ColorUtils.setAlphaComponent(mainColor, 170)
                strokeWidth = 2.2f * density * symbolScale
                strokeCap = android.graphics.Paint.Cap.ROUND
            }

            // Le remplissage du cône reste tel quel (c'est un voile à 20 %, on ne peut pas le
            // cerner sans le déformer) : ce sont ses deux bords qu'on souligne.
            val coneEdgeOutlinePaint = if (satelliteContrast) {
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.STROKE
                    color = MapUtils.contrastOutlineColor(mainColor)
                    strokeWidth = 2.2f * density * symbolScale + 2f * thinOutlineWidthPx
                    strokeCap = android.graphics.Paint.Cap.ROUND
                }
            } else {
                null
            }

            precalculatedMobileAzimuths.add(
                GroupedAzimuthData(
                    az, cos, sin, linePaint, conePaint, coneEdgePaint, sortedColors,
                    lineOutlinePaint, coneEdgeOutlinePaint
                )
            )
        }

        // Pareil pour les faisceaux hertziens (FH)
        angleToOperatorsFh.forEach { (az, operatorKeys) ->
            val rad = Math.toRadians(az - 90.0)
            val cos = Math.cos(rad).toFloat()
            val sin = Math.sin(rad).toFloat()

            val sortedColors = sortAzimuthOperatorKeys(operatorKeys, defaultOperatorKey)
                .map { OperatorColors.colorIntForKey(it, fallback = primaryColor) }
            val mainColor = sortedColors.first()

            val dashedPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.argb(200, android.graphics.Color.red(mainColor), android.graphics.Color.green(mainColor), android.graphics.Color.blue(mainColor))
                strokeWidth = 3f * density * symbolScale
                strokeCap = android.graphics.Paint.Cap.ROUND
                pathEffect = android.graphics.DashPathEffect(
                    floatArrayOf(5f * density * symbolScale, 5f * density * symbolScale),
                    0f
                )
            }

            // Le liseré reprend le MÊME pointillé, sinon il apparaîtrait comme un trait plein
            // sous les tirets de couleur.
            val dashedOutlinePaint = if (satelliteContrast) {
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.STROKE
                    color = MapUtils.contrastOutlineColor(mainColor)
                    strokeWidth = 3f * density * symbolScale + 2f * outlineWidthPx
                    strokeCap = android.graphics.Paint.Cap.ROUND
                    pathEffect = android.graphics.DashPathEffect(
                        floatArrayOf(5f * density * symbolScale, 5f * density * symbolScale),
                        0f
                    )
                }
            } else {
                null
            }

            // On passe bien "az" et "null" (Pas de cône pour les FH)
            precalculatedFhAzimuths.add(
                GroupedAzimuthData(az, cos, sin, dashedPaint, null, null, sortedColors, dashedOutlinePaint)
            )
        }

        mobileLinePathBatches = createAzimuthPathBatches(
            precalculatedMobileAzimuths,
            paintSelector = { it.linePaint },
            outlineSelector = { it.lineOutlinePaint }
        )
        mobileConeEdgePathBatches = createAzimuthPathBatches(
            precalculatedMobileAzimuths,
            paintSelector = { it.coneEdgePaint },
            outlineSelector = { it.coneEdgeOutlinePaint }
        )
        mobileDotPathBatches = createAzimuthDotPathBatches(precalculatedMobileAzimuths)
        fhLinePathBatches = createAzimuthPathBatches(
            precalculatedFhAzimuths,
            paintSelector = { it.linePaint },
            outlineSelector = { it.lineOutlinePaint }
        )
        fhDotPathBatches = createAzimuthDotPathBatches(precalculatedFhAzimuths)
    }

    private fun createAzimuthPathBatches(
        azimuths: List<GroupedAzimuthData>,
        paintSelector: (GroupedAzimuthData) -> android.graphics.Paint?,
        outlineSelector: (GroupedAzimuthData) -> android.graphics.Paint?
    ): List<AzimuthPathBatch> {
        return azimuths.mapNotNull { data ->
            paintSelector(data)?.let { it.color to data }
        }.groupBy({ it.first }, { it.second }).values.map { entries ->
            AzimuthPathBatch(
                entries = entries,
                paint = paintSelector(entries.first())!!,
                outlinePaint = outlineSelector(entries.first())
            )
        }
    }

    private fun createAzimuthDotPathBatches(
        azimuths: List<GroupedAzimuthData>
    ): List<AzimuthDotPathBatch> {
        return azimuths.flatMap { data ->
            data.dotColors.indices.map { colorIndex -> AzimuthDotEntry(data, colorIndex) }
        }.groupBy { entry -> entry.azimuth.dotColors[entry.colorIndex] }
            .map { (color, entries) -> AzimuthDotPathBatch(color, entries) }
    }

    private fun getOpColorInt(name: String?): Int {
        return OperatorColors.colorInt(name, fallback = primaryColor)
    }

    override fun draw(canvas: android.graphics.Canvas, projection: org.osmdroid.views.Projection) {
        val zoom = mapView.zoomLevelDouble

        val keepAzimuthsWhenZoomedOut = AppConfig.keepAzimuthsWhenZoomedOut.value
        val showLines = AppConfig.showAzimuths.value && (zoom >= 14.0 || keepAzimuthsWhenZoomedOut)
        val showCones = PowerProfile.drawAzimuthCones && zoom >= 14.0
        val showFh = AppConfig.showTechnoFH.value && showLines
        if ((showLines && (precalculatedMobileAzimuths.isNotEmpty() || showFh && precalculatedFhAzimuths.isNotEmpty())) ||
            (showCones && precalculatedMobileAzimuths.isNotEmpty())
        ) {
            projection.toPixels(mPosition, ptCenter)

            val baseBeamLengthDp = when {
                zoom >= 18.0 -> 60f
                zoom >= 17.0 -> 50f
                zoom >= 16.0 -> 40f
                zoom >= 15.0 -> 30f
                else -> 25f
            }
            val scaledBeamLengthPx = baseBeamLengthDp * density * symbolScale

            val pointRadius = 3.5f * density * symbolScale
            val fhRadius = pointRadius * 0.7f

            val centerRadiusPx = MapClusterStrengthProfile.antennaCoreRadiusUnits(clusterStrength) *
                (105f * density * symbolScale / 230f)
            val scaledPreferredOffsetPx = 17f * density * symbolScale
            val circleOffsetPx = minOf(
                scaledPreferredOffsetPx,
                centerRadiusPx - 1.5f * density * symbolScale
            ).coerceAtLeast(0f)
            val totalRadiusPx = circleOffsetPx + scaledBeamLengthPx

            val gapMobile = pointRadius * 2.0f
            val gapFh = fhRadius * 2.0f

            var maxDotExtensionPx = 0f
            if (showLines) {
                precalculatedMobileAzimuths.forEach { data ->
                    maxDotExtensionPx = maxOf(
                        maxDotExtensionPx,
                        (data.dotColors.size - 1).coerceAtLeast(0) * gapMobile + pointRadius
                    )
                }
                if (showFh) {
                    precalculatedFhAzimuths.forEach { data ->
                        maxDotExtensionPx = maxOf(
                            maxDotExtensionPx,
                            (data.dotColors.size - 1).coerceAtLeast(0) * gapFh + fhRadius
                        )
                    }
                }
            }
            val outlineExtensionPx = if (satelliteContrast && showLines) {
                maxOf(outlineWidthPx, thinOutlineWidthPx)
            } else {
                0f
            }
            val coneEdgeExtensionPx = if (showCones) {
                1.1f * density * symbolScale + if (satelliteContrast) thinOutlineWidthPx else 0f
            } else {
                0f
            }
            val cullRadiusPx = totalRadiusPx + maxDotExtensionPx + maxOf(outlineExtensionPx, coneEdgeExtensionPx)
            azimuthBounds.set(
                ptCenter.x - cullRadiusPx,
                ptCenter.y - cullRadiusPx,
                ptCenter.x + cullRadiusPx,
                ptCenter.y + cullRadiusPx
            )

            // Le projecteur peut encore contenir des sites du viewport précédent pendant un zoom.
            // On évite alors de recalculer leurs tracés si toute leur zone est hors écran.
            if (canvas.isOutsideClip(azimuthBounds, canvasClipBounds)) {
                super.draw(canvas, projection)
                return
            }

            if (showCones) {
                coneBounds.set(
                    ptCenter.x - totalRadiusPx,
                    ptCenter.y - totalRadiusPx,
                    ptCenter.x + totalRadiusPx,
                    ptCenter.y + totalRadiusPx
                )
                precalculatedMobileAzimuths.forEach { data ->
                    data.conePaint?.let { paint ->
                        canvas.drawArc(coneBounds, data.azimuth - 125f, 70f, true, paint)
                    }
                }
                drawConeEdgePathBatches(canvas, 0f, totalRadiusPx)
            }

            if (showLines) {
                drawAzimuthLinePathBatches(canvas, mobileLinePathBatches, 0f, totalRadiusPx)
                drawAzimuthDotPathBatches(
                    canvas,
                    mobileDotPathBatches,
                    totalRadiusPx,
                    gapMobile,
                    pointRadius,
                    outlineWidthPx
                )
            }

            if (showFh) {
                drawAzimuthLinePathBatches(canvas, fhLinePathBatches, 0f, totalRadiusPx)
                drawAzimuthDotPathBatches(
                    canvas,
                    fhDotPathBatches,
                    totalRadiusPx,
                    gapFh,
                    fhRadius,
                    thinOutlineWidthPx
                )
            }
        }
        super.draw(canvas, projection)
    }

    private fun drawAzimuthLinePathBatches(
        canvas: android.graphics.Canvas,
        batches: List<AzimuthPathBatch>,
        startRadiusPx: Float,
        endRadiusPx: Float
    ) {
        batches.forEach { batch ->
            azimuthPath.reset()
            batch.entries.forEach { data ->
                val startX = ptCenter.x + startRadiusPx * data.cos
                val startY = ptCenter.y + startRadiusPx * data.sin
                val endX = ptCenter.x + endRadiusPx * data.cos
                val endY = ptCenter.y + endRadiusPx * data.sin
                azimuthPath.moveTo(startX, startY)
                azimuthPath.lineTo(endX, endY)
            }
            batch.outlinePaint?.let { canvas.drawPath(azimuthPath, it) }
            canvas.drawPath(azimuthPath, batch.paint)
        }
    }

    private fun drawConeEdgePathBatches(
        canvas: android.graphics.Canvas,
        startRadiusPx: Float,
        endRadiusPx: Float
    ) {
        mobileConeEdgePathBatches.forEach { batch ->
            azimuthPath.reset()
            batch.entries.forEach { data ->
                val firstStartX = ptCenter.x + startRadiusPx * data.firstConeEdgeCos
                val firstStartY = ptCenter.y + startRadiusPx * data.firstConeEdgeSin
                val firstEndX = ptCenter.x + endRadiusPx * data.firstConeEdgeCos
                val firstEndY = ptCenter.y + endRadiusPx * data.firstConeEdgeSin
                val secondStartX = ptCenter.x + startRadiusPx * data.secondConeEdgeCos
                val secondStartY = ptCenter.y + startRadiusPx * data.secondConeEdgeSin
                val secondEndX = ptCenter.x + endRadiusPx * data.secondConeEdgeCos
                val secondEndY = ptCenter.y + endRadiusPx * data.secondConeEdgeSin
                azimuthPath.moveTo(firstStartX, firstStartY)
                azimuthPath.lineTo(firstEndX, firstEndY)
                azimuthPath.moveTo(secondStartX, secondStartY)
                azimuthPath.lineTo(secondEndX, secondEndY)
            }
            batch.outlinePaint?.let { canvas.drawPath(azimuthPath, it) }
            canvas.drawPath(azimuthPath, batch.paint)
        }
    }

    private fun drawAzimuthDotPathBatches(
        canvas: android.graphics.Canvas,
        batches: List<AzimuthDotPathBatch>,
        endRadiusPx: Float,
        gapPx: Float,
        dotRadiusPx: Float,
        outlineWidthPx: Float
    ) {
        batches.forEach { batch ->
            azimuthPath.reset()
            batch.entries.forEach { entry ->
                val data = entry.azimuth
                val offsetPx = entry.colorIndex * gapPx
                val x = ptCenter.x + (endRadiusPx + offsetPx) * data.cos
                val y = ptCenter.y + (endRadiusPx + offsetPx) * data.sin
                azimuthPath.addCircle(x, y, dotRadiusPx, android.graphics.Path.Direction.CW)
            }
            if (satelliteContrast) {
                val outlinePaint = getDotOutlinePaint(batch.color).apply {
                    // Le trait centré élargit le disque vers l'extérieur ; le disque coloré
                    // recouvre ensuite sa moitié intérieure. Cela évite un second tracé mémorisé.
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = 2f * outlineWidthPx
                }
                canvas.drawPath(azimuthPath, outlinePaint)
            }
            canvas.drawPath(azimuthPath, getDotPaint(batch.color))
        }
    }
}

class RadioMarker(
    private val mapView: org.osmdroid.views.MapView,
    private val radioMarker: RadioMapMarker,
    private val showCircle: Boolean,
    private val satelliteContrast: Boolean = false,
    private val onLongClick: (() -> Unit)? = null
) : org.osmdroid.views.overlay.Marker(mapView) {

    private val longPressHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val touchSlop = android.view.ViewConfiguration.get(mapView.context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var longPressTriggered = false
    private var touchStartedOnMarker = false
    private val longPressRunnable = Runnable {
        longPressTriggered = true
        onLongClick?.invoke()
        mapView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
    }

    override fun onTouchEvent(event: android.view.MotionEvent, mapView: org.osmdroid.views.MapView): Boolean {
        if (onLongClick == null || !showCircle) {
            return super.onTouchEvent(event, mapView)
        }
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                if (!hitTest(event, mapView)) {
                    touchStartedOnMarker = false
                    return false
                }
                touchStartedOnMarker = true
                downX = event.x
                downY = event.y
                longPressTriggered = false
                longPressHandler.removeCallbacks(longPressRunnable)
                longPressHandler.postDelayed(
                    longPressRunnable,
                    siteHideLongPressTimeoutMillis()
                )
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                if (!touchStartedOnMarker) return false
                val dx = event.x - downX
                val dy = event.y - downY
                if (dx * dx + dy * dy > touchSlop * touchSlop) {
                    longPressHandler.removeCallbacks(longPressRunnable)
                    touchStartedOnMarker = false
                }
            }
            android.view.MotionEvent.ACTION_UP,
            android.view.MotionEvent.ACTION_CANCEL -> {
                if (!touchStartedOnMarker) return false
                longPressHandler.removeCallbacks(longPressRunnable)
                touchStartedOnMarker = false
                if (longPressTriggered) {
                    longPressTriggered = false
                    return true
                }
            }
        }
        return super.onTouchEvent(event, mapView)
    }

    override fun onDetach(mapView: org.osmdroid.views.MapView) {
        longPressHandler.removeCallbacks(longPressRunnable)
        touchStartedOnMarker = false
        super.onDetach(mapView)
    }

    private data class RadioAzimuthLine(
        val cos: Float,
        val sin: Float
    )

    private val density = mapView.context.resources.displayMetrics.density
    private val ptCenter = android.graphics.Point()
    private val color = MapUtils.radioMarkerColor(radioMarker.serviceMask, radioMarker.systemMask, radioMarker.actorLabel)
    private val fhColor = MapUtils.radioFhColorForActor(radioMarker.actorLabel)
    private val azimuthLines = radioMarker.azimuths.map { azimuth ->
        val rad = Math.toRadians(azimuth - 90.0)
        RadioAzimuthLine(
            cos = Math.cos(rad).toFloat(),
            sin = Math.sin(rad).toFloat()
        )
    }
    private val fhAzimuthLines = radioMarker.fhAzimuths.map { azimuth ->
        val rad = Math.toRadians(azimuth - 90.0)
        RadioAzimuthLine(
            cos = Math.cos(rad).toFloat(),
            sin = Math.sin(rad).toFloat()
        )
    }
    private val fhLinePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        color = fhColor
        strokeWidth = 3.0f * density
        strokeCap = android.graphics.Paint.Cap.ROUND
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f * density, 5f * density), 0f)
    }
    private val fhDotPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
        color = fhColor
    }
    private val fhLineOutlinePaint = if (satelliteContrast) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            color = MapUtils.contrastOutlineColor(fhColor)
            strokeWidth = 3.0f * density + 2f * 1.2f * density
            strokeCap = android.graphics.Paint.Cap.ROUND
            pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f * density, 5f * density), 0f)
        }
    } else {
        null
    }
    private val fhDotOutlinePaint = if (satelliteContrast) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            color = MapUtils.contrastOutlineColor(fhColor)
        }
    } else {
        null
    }
    private val linePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        color = this@RadioMarker.color
        strokeWidth = 3.5f * density
        strokeCap = android.graphics.Paint.Cap.ROUND
    }
    private val dotPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
        color = this@RadioMarker.color
    }

    // Liseré de contraste sur fond satellite : les couleurs radio les plus sombres (FH bleu nuit,
    // « autres » quasi noir) se perdent dans les ombres de l'orthophoto.
    private val outlineWidthPx = 1.2f * density
    private val lineOutlinePaint = if (satelliteContrast) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            color = MapUtils.contrastOutlineColor(this@RadioMarker.color)
            strokeWidth = 3.5f * density + 2f * outlineWidthPx
            strokeCap = android.graphics.Paint.Cap.ROUND
        }
    } else {
        null
    }
    private val dotOutlinePaint = if (satelliteContrast) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            color = MapUtils.contrastOutlineColor(this@RadioMarker.color)
        }
    } else {
        null
    }
    private val azimuthLinePath = android.graphics.Path()
    private val azimuthDotPath = android.graphics.Path()
    private val azimuthBounds = android.graphics.RectF()
    private val canvasClipBounds = android.graphics.Rect()

    override fun hitTest(event: android.view.MotionEvent, mapView: org.osmdroid.views.MapView): Boolean {
        if (!showCircle) return false
        val pj = mapView.projection
        val screenCoords = android.graphics.Point()
        pj.toPixels(position, screenCoords)

        val dx = event.x - screenCoords.x
        val dy = event.y - screenCoords.y
        val clickRadius = 18f * density
        return (dx * dx + dy * dy) <= (clickRadius * clickRadius)
    }

    override fun draw(canvas: android.graphics.Canvas, projection: org.osmdroid.views.Projection) {
        val zoom = mapView.zoomLevelDouble
        val zoomOk = !radioMarker.isCluster && (zoom >= 14.0 || AppConfig.keepAzimuthsWhenZoomedOut.value)
        val drawStandard = zoomOk && AppConfig.showAzimuths.value && azimuthLines.isNotEmpty()
        val drawFh = zoomOk && AppConfig.showTechnoFH.value && fhAzimuthLines.isNotEmpty()
        if (drawStandard || drawFh) {
            projection.toPixels(mPosition, ptCenter)

            val beamLengthPx = when {
                zoom >= 18.0 -> 56f * density
                zoom >= 17.0 -> 47f * density
                zoom >= 16.0 -> 38f * density
                zoom >= 15.0 -> 29f * density
                else -> 23f * density
            }
            val circleOffsetPx = 17f * density
            val totalRadiusPx = circleOffsetPx + beamLengthPx
            val dotRadius = 3.5f * density
            val cullRadiusPx = totalRadiusPx + dotRadius + if (satelliteContrast) outlineWidthPx else 0f
            azimuthBounds.set(
                ptCenter.x - cullRadiusPx,
                ptCenter.y - cullRadiusPx,
                ptCenter.x + cullRadiusPx,
                ptCenter.y + cullRadiusPx
            )
            if (!canvas.isOutsideClip(azimuthBounds, canvasClipBounds)) {
                fun drawRaySet(
                    lines: List<RadioAzimuthLine>,
                    lp: android.graphics.Paint,
                    dp: android.graphics.Paint,
                    lOutline: android.graphics.Paint?,
                    dOutline: android.graphics.Paint?
                ) {
                    azimuthLinePath.reset()
                    azimuthDotPath.reset()
                    lines.forEach { data ->
                        val startX = ptCenter.x.toFloat()
                        val startY = ptCenter.y.toFloat()
                        val endX = ptCenter.x + totalRadiusPx * data.cos
                        val endY = ptCenter.y + totalRadiusPx * data.sin

                        azimuthLinePath.moveTo(startX, startY)
                        azimuthLinePath.lineTo(endX, endY)
                        azimuthDotPath.addCircle(endX, endY, dotRadius, android.graphics.Path.Direction.CW)
                    }

                    lOutline?.let { canvas.drawPath(azimuthLinePath, it) }
                    canvas.drawPath(azimuthLinePath, lp)
                    dOutline?.let {
                        it.strokeWidth = 2f * outlineWidthPx
                        canvas.drawPath(azimuthDotPath, it)
                    }
                    canvas.drawPath(azimuthDotPath, dp)
                }

                if (drawStandard) {
                    drawRaySet(azimuthLines, linePaint, dotPaint, lineOutlinePaint, dotOutlinePaint)
                }
                if (drawFh) {
                    drawRaySet(fhAzimuthLines, fhLinePaint, fhDotPaint, fhLineOutlinePaint, fhDotOutlinePaint)
                }
            }
        }
        super.draw(canvas, projection)
    }
}

/** Équivalent compatible avec minSdk 24 de Canvas.quickReject(RectF), ajouté en API 30. */
internal fun android.graphics.Canvas.isOutsideClip(
    bounds: android.graphics.RectF,
    clipBounds: android.graphics.Rect
): Boolean {
    if (!getClipBounds(clipBounds)) return true
    return !bounds.intersects(
        clipBounds.left.toFloat(),
        clipBounds.top.toFloat(),
        clipBounds.right.toFloat(),
        clipBounds.bottom.toFloat()
    )
}

/**
 * Rotation de la carte au pincement à deux doigts.
 *
 * osmdroid fournit bien un `RotationGestureOverlay`, mais il ne prévient pas quand l'utilisateur
 * tourne : on a besoin de le savoir pour couper l'alignement automatique sur la boussole, sans quoi
 * le doigt et le capteur se disputeraient la carte à chaque image.
 */
internal class MapRotationGestureOverlay(
    private val map: MapView,
    private val onRotated: (Float) -> Unit
) : Overlay() {

    /** Angle courant entre les deux doigts. NaN = aucune paire suivie pour l'instant. */
    private var lastFingerAngle = Float.NaN
    /** Rotation accumulée depuis la pose des doigts, tant que l'amorce n'est pas franchie. */
    private var rotationSinceTouch = 0f
    private var engaged = false

    override fun onTouchEvent(event: MotionEvent, mapView: MapView): Boolean {
        if (!isEnabled) {
            resetGesture()
            return false
        }
        if (event.actionMasked == MotionEvent.ACTION_MOVE) {
            onMove(event)
        } else {
            // Doigt posé ou levé : les indices de pointeur sont rebattus, et comparer l'ancien
            // angle au nouveau ferait sauter la carte d'un bloc. On repart d'une référence neuve.
            resetGesture()
        }
        // On ne consomme jamais : le pincement doit continuer à zoomer et le glissement à déplacer.
        return false
    }

    private fun onMove(event: MotionEvent) {
        if (event.pointerCount != 2) {
            resetGesture()
            return
        }

        val angle = fingerAngle(event)
        val previous = lastFingerAngle
        lastFingerAngle = angle
        if (previous.isNaN()) return // premier relevé du geste : rien à comparer

        val delta = shortestAngleDelta(previous, angle)
        if (!engaged) {
            rotationSinceTouch += delta
            if (abs(rotationSinceTouch) < MAP_ROTATION_GESTURE_THRESHOLD_DEG) return
            // Amorcé. On ne rattrape pas le seuil d'un coup : la carte repart d'où elle est, et
            // suivra le doigt au degré près à partir d'ici.
            engaged = true
            return
        }

        // Appliqué à chaque relevé, sans cadence bornée : la carte reste collée au doigt, et le
        // système ne repeint de toute façon qu'une fois par image, quel que soit le nombre
        // d'invalidations reçues entre deux.
        val orientation = normalizeMapOrientation(map.mapOrientation + delta)
        map.applyOrientation(orientation)
        onRotated(orientation)
    }

    private fun resetGesture() {
        lastFingerAngle = Float.NaN
        rotationSinceTouch = 0f
        engaged = false
    }

    /** Angle de la droite reliant les deux doigts, en degrés, sens horaire à l'écran. */
    private fun fingerAngle(event: MotionEvent): Float {
        val dx = (event.getX(1) - event.getX(0)).toDouble()
        val dy = (event.getY(1) - event.getY(0)).toDouble()
        return Math.toDegrees(atan2(dy, dx)).toFloat()
    }
}

internal class SignalQuestCoverageOverlay(context: Context) : org.osmdroid.views.overlay.Overlay() {
    private val density = context.resources.displayMetrics.density
    private val point = android.graphics.Point()
    private val fillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
    }
    private var points: List<SignalQuestCoveragePoint> = emptyList()

    /** Callback déclenché au tap sur un point. Affecté depuis la composition. */
    var onPointClick: ((SignalQuestCoveragePoint) -> Unit)? = null

    fun setPoints(nextPoints: List<SignalQuestCoveragePoint>) {
        points = nextPoints
    }

    override fun draw(canvas: android.graphics.Canvas, projection: org.osmdroid.views.Projection) {
        if (points.isEmpty()) return

        val radius = 3.6f * density
        // Culling viewport : on ne rasterise (drawCircle) que les points à l'écran (+ marge). Sur un
        // zoom serré, l'écrasante majorité des ~5000 points est hors cadre → autant d'appels évités.
        val margin = radius + 1f
        // Carte tournée : le canevas l'est aussi, et le cadre visible déborde alors du rectangle de
        // la vue dans le repère de dessin. On l'élargit à la diagonale, sinon les points des coins
        // seraient écartés à tort. Carte au nord, le cadre reste au plus juste.
        val halfWidth = canvas.width / 2f
        val halfHeight = canvas.height / 2f
        val halfSpan = if (projection.orientation % 360f == 0f) {
            null
        } else {
            hypot(halfWidth, halfHeight)
        }
        val minX = if (halfSpan == null) -margin else halfWidth - halfSpan - margin
        val minY = if (halfSpan == null) -margin else halfHeight - halfSpan - margin
        val maxX = if (halfSpan == null) canvas.width + margin else halfWidth + halfSpan + margin
        val maxY = if (halfSpan == null) canvas.height + margin else halfHeight + halfSpan + margin
        points.forEach { coveragePoint ->
            projection.toPixels(GeoPoint(coveragePoint.latitude, coveragePoint.longitude), point)
            val px = point.x
            val py = point.y
            if (px < minX || px > maxX || py < minY || py > maxY) return@forEach
            fillPaint.color = rsrpColor(coveragePoint.signalStrength)
            canvas.drawCircle(px.toFloat(), py.toFloat(), radius, fillPaint)
        }
    }

    override fun onSingleTapConfirmed(e: android.view.MotionEvent, mapView: org.osmdroid.views.MapView): Boolean {
        val handler = onPointClick ?: return false
        if (points.isEmpty()) return false

        val projection = mapView.projection
        val touchRadiusPx = 18f * density
        val touchRadiusSq = touchRadiusPx * touchRadiusPx
        var best: SignalQuestCoveragePoint? = null
        var bestDistanceSq = Float.MAX_VALUE

        points.forEach { coveragePoint ->
            projection.toPixels(GeoPoint(coveragePoint.latitude, coveragePoint.longitude), point)
            val dx = e.x - point.x
            val dy = e.y - point.y
            val distanceSq = dx * dx + dy * dy
            if (distanceSq <= touchRadiusSq && distanceSq < bestDistanceSq) {
                bestDistanceSq = distanceSq
                best = coveragePoint
            }
        }

        val tapped = best ?: return false
        handler(tapped)
        return true
    }
}

/** Couleur d'un point de couverture selon le RSRP (dBm), du vert (bon) au rouge (mauvais). */
internal fun rsrpColor(signalStrength: Float?): Int {
    val rsrp = signalStrength ?: return android.graphics.Color.GRAY
    return when {
        rsrp >= -80f -> android.graphics.Color.parseColor("#1B7F2E")  // vert foncé
        rsrp >= -95f -> android.graphics.Color.parseColor("#66BB6A")  // vert clair
        rsrp >= -105f -> android.graphics.Color.parseColor("#FDD835") // jaune
        rsrp >= -115f -> android.graphics.Color.parseColor("#FB8C00") // orange
        else -> android.graphics.Color.parseColor("#E53935")          // rouge
    }
}

internal fun coverageQualityLabelRes(signalStrength: Float): Int = when {
    signalStrength >= -80f -> R.string.appstrings_signalquest_coverage_quality_excellent
    signalStrength >= -95f -> R.string.appstrings_signalquest_coverage_quality_good
    signalStrength >= -105f -> R.string.appstrings_signalquest_coverage_quality_fair
    signalStrength >= -115f -> R.string.appstrings_signalquest_coverage_quality_poor
    else -> R.string.appstrings_signalquest_coverage_quality_bad
}

