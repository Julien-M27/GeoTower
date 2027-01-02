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
import androidx.compose.foundation.layout.widthIn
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


internal fun currentDisplayRotation(context: Context): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        context.display.rotation
    } else {
        @Suppress("DEPRECATION")
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.rotation
    }
}

internal fun azimuthFromRotationVector(values: FloatArray, displayRotation: Int): Float {
    val rotationMatrix = FloatArray(9)
    SensorManager.getRotationMatrixFromVector(rotationMatrix, values)

    val adjustedMatrix = remapRotationMatrixForDisplay(rotationMatrix, displayRotation)
    val orientation = FloatArray(3)
    SensorManager.getOrientation(adjustedMatrix, orientation)
    return Math.toDegrees(orientation[0].toDouble()).toFloat()
}

private fun remapRotationMatrixForDisplay(rotationMatrix: FloatArray, displayRotation: Int): FloatArray {
    val remappedMatrix = FloatArray(9)
    val remapped = when (displayRotation) {
        AndroidSurface.ROTATION_90 -> SensorManager.remapCoordinateSystem(
            rotationMatrix,
            SensorManager.AXIS_Y,
            SensorManager.AXIS_MINUS_X,
            remappedMatrix
        )
        AndroidSurface.ROTATION_180 -> SensorManager.remapCoordinateSystem(
            rotationMatrix,
            SensorManager.AXIS_MINUS_X,
            SensorManager.AXIS_MINUS_Y,
            remappedMatrix
        )
        AndroidSurface.ROTATION_270 -> SensorManager.remapCoordinateSystem(
            rotationMatrix,
            SensorManager.AXIS_MINUS_Y,
            SensorManager.AXIS_X,
            remappedMatrix
        )
        else -> false
    }

    return if (remapped) remappedMatrix else rotationMatrix
}

@Suppress("DEPRECATION")
internal fun isLegacyOrientationSensor(sensor: Sensor): Boolean {
    return sensor.type == Sensor.TYPE_ORIENTATION
}

internal fun correctLegacyAzimuthForDisplay(azimuth: Float, displayRotation: Int): Float {
    return when (displayRotation) {
        AndroidSurface.ROTATION_90 -> azimuth + 90f
        AndroidSurface.ROTATION_180 -> azimuth + 180f
        AndroidSurface.ROTATION_270 -> azimuth - 90f
        else -> azimuth
    }
}

@Composable
internal fun ActiveMapFiltersBanner(
    summary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiSizing.current
    val bannerShape = RoundedCornerShape(18.dp)
    fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
        modifier = modifier,
        shape = bannerShape,
        fallbackColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = AppConfig.floatingUiAlpha),
        fallbackContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        fallbackShadowElevation = 4.dp,
        fallbackBorder = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.12f)
        ),
        glassContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        glassShadowElevation = 4.dp
    ) {
        Text(
            text = stringResource(R.string.appstrings_map_active_filters_message, summary),
            modifier = Modifier
                .clip(bannerShape)
                .clickable(onClick = onClick)
                .padding(horizontal = sizing.spacing(14.dp), vertical = sizing.spacing(8.dp)),
            fontSize = sizing.text(12.sp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MapPageSettingsSheets(
    showMapPageSettingsSheet: Boolean,
    onShowMapPageSettingsSheetChange: (Boolean) -> Unit,
    showMapFiltersDefaultsSheet: Boolean,
    onShowMapFiltersDefaultsSheetChange: (Boolean) -> Unit,
    prefs: android.content.SharedPreferences,
    showLocationBtn: Boolean,
    onShowLocationBtnChange: (Boolean) -> Unit,
    showLocationMarker: Boolean,
    showZoomBtns: Boolean,
    onShowZoomBtnsChange: (Boolean) -> Unit,
    showToolbox: Boolean,
    onShowToolboxChange: (Boolean) -> Unit,
    showCompass: Boolean,
    onShowCompassChange: (Boolean) -> Unit,
    mapRotationEnabled: Boolean,
    applyFollowOrientation: (Boolean) -> Unit,
    showScale: Boolean,
    onShowScaleChange: (Boolean) -> Unit,
    showAttribution: Boolean,
    onShowAttributionChange: (Boolean) -> Unit,
    pageSettingsSheetState: androidx.compose.material3.SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val safeClick = rememberSafeClick()
    if (showMapPageSettingsSheet) {
        fr.geotower.ui.screens.settings.MapSettingsSheet(
            showLocation = showLocationBtn,
            onLocationChange = {
                onShowLocationBtnChange(it)
                prefs.edit().putBoolean("show_map_location", it).apply()
            },
            showLocationMarker = showLocationMarker,
            onLocationMarkerChange = {
                AppConfig.showMapLocationMarker.value = it
                prefs.edit().putBoolean(AppConfig.PREF_SHOW_MAP_LOCATION_MARKER, it).apply()
            },
            showAzimuths = AppConfig.showAzimuths.value,
            onAzimuthsChange = {
                AppConfig.showAzimuths.value = it
                prefs.edit().putBoolean(AppConfig.PREF_SHOW_AZIMUTH_LINES, it).apply()
            },
            keepAzimuthsWhenZoomedOut = AppConfig.keepAzimuthsWhenZoomedOut.value,
            onKeepAzimuthsWhenZoomedOutChange = {
                AppConfig.keepAzimuthsWhenZoomedOut.value = it
                prefs.edit().putBoolean(AppConfig.PREF_KEEP_AZIMUTHS_WHEN_ZOOMED_OUT, it).apply()
            },
            showAzimuthsCone = AppConfig.showAzimuthsCone.value,
            onAzimuthsConeChange = {
                AppConfig.showAzimuthsCone.value = it
                prefs.edit().putBoolean(AppConfig.PREF_SHOW_AZIMUTH_CONES, it).apply()
            },
            showFhLinks = AppConfig.showFhLinks.value,
            onFhLinksChange = {
                AppConfig.showFhLinks.value = it
                prefs.edit().putBoolean("show_fh_links", it).apply()
            },
            showZoom = showZoomBtns,
            onZoomChange = {
                onShowZoomBtnsChange(it)
                prefs.edit().putBoolean("show_map_zoom", it).apply()
            },
            showToolbox = showToolbox,
            onToolboxChange = {
                onShowToolboxChange(it)
                prefs.edit().putBoolean("show_map_toolbox", it).apply()
            },
            showCompass = showCompass,
            onCompassChange = {
                onShowCompassChange(it)
                prefs.edit().putBoolean("show_map_compass", it).apply()
            },
            mapRotation = mapRotationEnabled,
            onMapRotationChange = {
                AppConfig.mapRotationEnabled.value = it
                prefs.edit().putBoolean(AppConfig.PREF_MAP_ROTATION_ENABLED, it).apply()
            },
            followOrientation = AppConfig.mapFollowOrientation.value,
            onFollowOrientationChange = applyFollowOrientation,
            showScale = showScale,
            onScaleChange = {
                onShowScaleChange(it)
                prefs.edit().putBoolean("show_map_scale", it).apply()
            },
            showAttribution = showAttribution,
            onAttributionChange = {
                onShowAttributionChange(it)
                prefs.edit().putBoolean("show_map_attribution", it).apply()
            },
            showSpeedometer = AppConfig.showSpeedometer.value,
            onSpeedometerChange = {
                AppConfig.showSpeedometer.value = it
                prefs.edit().putBoolean(MapDisplayPrefs.showSpeedometer.key, it).apply()
            },
            measureReconnectOnDelete = AppConfig.measureReconnectOnDelete.value,
            onMeasureReconnectChange = {
                AppConfig.measureReconnectOnDelete.value = it
                prefs.edit().putBoolean(MapDisplayPrefs.measureReconnectOnDelete.key, it).apply()
            },
            routePreferShortest = AppConfig.routePreferShortest.value,
            onRoutePreferShortestChange = {
                AppConfig.routePreferShortest.value = it
                prefs.edit().putBoolean(MapDisplayPrefs.routePreferShortest.key, it).apply()
            },
            onDismiss = { onShowMapPageSettingsSheetChange(false) },
            onBack = { onShowMapPageSettingsSheetChange(false) },
            onFiltersClick = {
                safeClick {
                    onShowMapPageSettingsSheetChange(false)
                    onShowMapFiltersDefaultsSheetChange(true)
                }
            },
            sheetState = pageSettingsSheetState,
            useOneUi = useOneUi,
            bubbleColor = bubbleColor
        )
    }
    if (showMapFiltersDefaultsSheet) {
        fr.geotower.ui.screens.settings.MapFiltersDefaultsSheet(
            onDismiss = { onShowMapFiltersDefaultsSheetChange(false) },
            sheetState = pageSettingsSheetState,
            onBack = {
                safeClick {
                    onShowMapFiltersDefaultsSheetChange(false)
                    onShowMapPageSettingsSheetChange(true)
                }
            }
        )
    }
}

@Composable
internal fun MapScreenOverlayDialogsAndSnackbar(
    showColorWarningDialog: Boolean,
    onShowColorWarningDialogChange: (Boolean) -> Unit,
    txtWarningTitle: String,
    txtLightColorWarning: String,
    txtDoNotShowAgain: String,
    txtUnderstood: String,
    dontShowAgainChecked: Boolean,
    onDontShowAgainCheckedChange: (Boolean) -> Unit,
    prefs: android.content.SharedPreferences,
    onHideColorWarningChange: (Boolean) -> Unit,
    showMeasureSearchBlockedDialog: Boolean,
    onShowMeasureSearchBlockedDialogChange: (Boolean) -> Unit,
    supportChoices: List<SupportChoice>,
    onSupportChoicesChange: (List<SupportChoice>) -> Unit,
    onOpenSupportDetail: (LocalisationEntity) -> Unit,
    hideSiteChoices: List<HiddenSiteRecord>,
    onHideSiteChoicesChange: (List<HiddenSiteRecord>) -> Unit,
    hideSiteAddress: String?,
    isMapLibreShown: Boolean,
    onIncrementMapLibreViewportReload: () -> Unit,
    hiddenSitesSnackbarHostState: SnackbarHostState,
    hiddenSitesConfirmation: String,
    hiddenSitesOpenSettings: String,
    onNavigateHiddenSites: () -> Unit,
    showCityStatsPopup: Boolean,
    onShowCityStatsPopupChange: (Boolean) -> Unit,
    statsLoading: Boolean,
    statsAntennas: List<LocalisationEntity>,
    adminAreaName: String?,
    showCityStatsDetail: Boolean,
    onShowCityStatsDetailChange: (Boolean) -> Unit,
    statsAntennasForDetail: List<LocalisationEntity>,
    restrictToMainCity: Boolean,
    viewModel: MapViewModel,
    splitRightFraction: Float,
    hasRightMapControls: Boolean = false,
    bottomLeftOverlayClearance: Dp = 0.dp
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiStyle = LocalGeoTowerUiStyle.current
    val sizing = uiStyle.sizing
    val bottomBarPadding = fr.geotower.ui.components.LocalGeoTowerBottomBarPadding.current
    val isBottomNavBarVisible = bottomBarPadding > 0.dp
    val cityStatsTechniques by viewModel.cityStatsTechniques.collectAsStateWithLifecycle()
    val isCityStatsTechniquesLoading by viewModel.isCityStatsTechniquesLoading.collectAsStateWithLifecycle()
    val cityStatsReference by viewModel.cityStatsReference.collectAsStateWithLifecycle()

    if (showColorWarningDialog) {
        LightColorWarningDialog(
            title = txtWarningTitle,
            message = txtLightColorWarning,
            doNotShowAgainLabel = txtDoNotShowAgain,
            understoodLabel = txtUnderstood,
            dontShowAgainChecked = dontShowAgainChecked,
            onDontShowAgainChange = onDontShowAgainCheckedChange,
            onConfirm = {
                if (dontShowAgainChecked) {
                    prefs.edit().putBoolean("hide_light_color_warning", true).apply()
                    onHideColorWarningChange(true)
                }
                onShowColorWarningDialogChange(false)
            },
            onDismiss = { onShowColorWarningDialogChange(false) }
        )
    }
    if (showMeasureSearchBlockedDialog) {
        MeasureSearchBlockedDialog(
            understoodLabel = txtUnderstood,
            onDismiss = { onShowMeasureSearchBlockedDialogChange(false) }
        )
    }
    if (supportChoices.isNotEmpty()) {
        fr.geotower.ui.components.SupportChoiceDialog(
            choices = supportChoices,
            supportIdOf = { it.supportId },
            operatorKeysOf = { it.operatorKeys },
            detailOf = { it.nature },
            onSelect = { choice ->
                onSupportChoicesChange(emptyList())
                onOpenSupportDetail(choice.representative)
            },
            onDismiss = { onSupportChoicesChange(emptyList()) }
        )
    }
    if (hideSiteChoices.isNotEmpty()) {
        HiddenSiteDialog(
            choices = hideSiteChoices,
            address = hideSiteAddress,
            onConfirm = { selected ->
                val hiddenCount = selected.count { HiddenSitesStore.hide(context, it) }
                onHideSiteChoicesChange(emptyList())
                if (hiddenCount > 0) {
                    if (isMapLibreShown) {
                        onIncrementMapLibreViewportReload()
                    }
                    scope.launch {
                        val result = hiddenSitesSnackbarHostState.showSnackbar(
                            message = hiddenSitesConfirmation,
                            actionLabel = hiddenSitesOpenSettings,
                            duration = SnackbarDuration.Long
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            onNavigateHiddenSites()
                        }
                    }
                }
            },
            onDismiss = { onHideSiteChoicesChange(emptyList()) }
        )
    }
    if (showCityStatsPopup) {
        CityStatsPopupDialog(
            statsLoading = statsLoading,
            statsAntennas = statsAntennas,
            adminAreaName = adminAreaName,
            onShowDetails = { onShowCityStatsDetailChange(true) },
            onDismiss = { onShowCityStatsPopupChange(false) }
        )
    }
    if (showCityStatsDetail) {
        fr.geotower.ui.components.CityStatsDetailSheet(
            antennas = statsAntennasForDetail,
            techniques = cityStatsTechniques,
            reference = cityStatsReference,
            isFrequencyStatusLoading = isCityStatsTechniquesLoading,
            // Un département couvre des centaines de communes : garder la commune dominante
            // n'y compterait qu'une fraction des sites, alors que le total en compte la totalité.
            restrictToMainCity = restrictToMainCity,
            onRequestFrequencyStatus = { idAnfrs ->
                viewModel.loadCityStatsTechniques(idAnfrs.toList())
            },
            onDismiss = { onShowCityStatsDetailChange(false) }
        )
    }

    val snackbarBaseBottomPadding = if (isBottomNavBarVisible) {
        bottomBarPadding + sizing.spacing(12.dp)
    } else {
        sizing.spacing(24.dp)
    }
    val snackbarEndClearance = if (hasRightMapControls) {
        mapControlButtonDiameter + sizing.spacing(12.dp)
    } else {
        0.dp
    }
    val snackbarShape = RoundedCornerShape(
        sizing.component(if (uiStyle.useOneUi) 22.dp else 12.dp)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth((1f - splitRightFraction).coerceIn(0.1f, 1f))
            .fillMaxHeight()
    ) {
        SnackbarHost(
            hostState = hiddenSitesSnackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(if (!isBottomNavBarVisible) Modifier.navigationBarsPadding() else Modifier)
                .padding(
                    start = sizing.spacing(16.dp),
                    end = sizing.spacing(16.dp) + snackbarEndClearance,
                    bottom = snackbarBaseBottomPadding + bottomLeftOverlayClearance
                )
                .widthIn(max = sizing.component(420.dp)),
            snackbar = { data ->
                fr.geotower.ui.components.LiquidGlassSurface(
                    useLiveBackdrop = true,
                    shape = snackbarShape,
                    fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
                    fallbackContentColor = MaterialTheme.colorScheme.onSurface,
                    fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
                    fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                    glassContentColor = MaterialTheme.colorScheme.onSurface,
                    glassShadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = sizing.spacing(16.dp),
                                vertical = sizing.spacing(12.dp)
                            )
                    ) {
                        Text(
                            text = data.visuals.message,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = sizing.text(14.sp),
                            lineHeight = sizing.text(19.sp),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        data.visuals.actionLabel?.let { label ->
                            Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { data.performAction() },
                                    shape = uiStyle.smallItemShape,
                                    contentPadding = PaddingValues(
                                        horizontal = sizing.spacing(10.dp),
                                        vertical = sizing.spacing(4.dp)
                                    )
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = sizing.text(13.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CityStatsPopupDialog(
    statsLoading: Boolean,
    statsAntennas: List<LocalisationEntity>,
    adminAreaName: String?,
    onShowDetails: () -> Unit,
    onDismiss: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    PaneScopedDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(8.dp)),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(sizing.spacing(24.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
            ) {
                val cityStats = if (statsLoading) null else declaredSiteStats(statsAntennas)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(4.dp))
                ) {
                    Text(
                        text = stringResource(R.string.appstrings_city_stats_title),
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    adminAreaName?.let { areaName ->
                        Text(
                            text = areaName,
                            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(sizing.spacing(20.dp)).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Smartphone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                            Text(
                                text = stringResource(R.string.appstrings_mobile_telephony),
                                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

                        if (statsLoading) {
                            LoadingIndicator(
                                modifier = Modifier.size(sizing.component(48.dp)),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        } else {
                            val stats = cityStats ?: DeclaredSiteStats(activeCount = 0, totalCount = 0)
                            val statsText = if (stats.totalCount == 0) "0" else "${stats.activeCount}/${stats.totalCount}"
                            val statsFontSize = sizing.text(
                                when {
                                    statsText.length >= 11 -> 36.sp
                                    statsText.length >= 9 -> 42.sp
                                    statsText.length >= 7 -> 46.sp
                                    else -> 52.sp
                                }
                            )

                            Text(
                                text = statsText,
                                modifier = Modifier.fillMaxWidth(),
                                fontSize = statsFontSize,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                                softWrap = false,
                                textAlign = TextAlign.Center
                            )
                            if (stats.totalCount > 0) {
                                Text(
                                    text = stringResource(R.string.appstrings_active_declared_sites_label),
                                    style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                                )
                            }
                        }

                        if ((cityStats?.totalCount ?: 0) > 0) {
                            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

                            Button(
                                onClick = onShowDetails,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text(stringResource(R.string.appstrings_details), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.appstrings_close), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun LightColorWarningDialog(
    title: String,
    message: String,
    doNotShowAgainLabel: String,
    understoodLabel: String,
    dontShowAgainChecked: Boolean,
    onDontShowAgainChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    PaneAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                style = sizing.textStyle(MaterialTheme.typography.titleLarge)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))) {
                Text(text = message)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onDontShowAgainChange(!dontShowAgainChecked) }
                        .padding(vertical = sizing.spacing(4.dp))
                ) {
                    Checkbox(
                        checked = dontShowAgainChecked,
                        onCheckedChange = onDontShowAgainChange,
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                    Text(text = doNotShowAgainLabel, style = sizing.textStyle(MaterialTheme.typography.bodyMedium))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(text = understoodLabel, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    )
}

@Composable
private fun MeasureSearchBlockedDialog(
    understoodLabel: String,
    onDismiss: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    PaneAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.appstrings_measure_search_blocked_title),
                fontWeight = FontWeight.Bold,
                style = sizing.textStyle(MaterialTheme.typography.titleLarge)
            )
        },
        text = { Text(text = stringResource(R.string.appstrings_measure_search_blocked_message)) },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(text = understoodLabel, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    )
}

@Composable
internal fun ActiveMapFiltersDialog(
    summary: String,
    onDisable: () -> Unit,
    onMakePermanent: () -> Unit,
    onDismiss: () -> Unit,
    usePaneScoped: Boolean = fr.geotower.ui.components.LocalPaneWidthFraction.current < 1f
) {
    val sizing = LocalGeoTowerUiSizing.current
    val titleContent: @Composable () -> Unit = {
        Text(
            text = stringResource(R.string.appstrings_map_active_filters_dialog_title),
            fontWeight = FontWeight.Bold,
            style = sizing.textStyle(MaterialTheme.typography.titleLarge)
        )
    }
    val textContent: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
            Text(
                text = stringResource(R.string.appstrings_map_active_filters_dialog_message),
                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = summary,
                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
    val confirmContent: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.End) {
            TextButton(onClick = onMakePermanent) {
                Text(stringResource(R.string.appstrings_map_active_filters_make_permanent))
            }
            Button(onClick = onDisable) {
                Text(stringResource(R.string.appstrings_map_active_filters_disable))
            }
        }
    }
    val dismissContent: @Composable () -> Unit = {
        TextButton(onClick = onDismiss) {
            Text(stringResource(R.string.appstrings_cancel))
        }
    }
    if (usePaneScoped) {
        PaneAlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surface,
            title = titleContent,
            text = textContent,
            confirmButton = confirmContent,
            dismissButton = dismissContent
        )
    } else {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surface,
            title = titleContent,
            text = textContent,
            confirmButton = confirmContent,
            dismissButton = dismissContent
        )
    }
}

/**
 * Rose des vents de la carte : appui court pour remettre le nord en haut, appui long pour que la
 * carte suive (ou non) l'orientation de l'appareil.
 *
 * La rose entière tourne avec la carte — c'est elle qui dit où est le nord — tandis que l'aiguille
 * garde son cap à l'écran. Carte au nord, l'ensemble est strictement identique à un compas figé.
 */
@Composable
internal fun MapCompassButton(
    azimuth: () -> Float,
    /**
     * Lu au moment de composer la couche graphique, et non dans le corps du composable : cette
     * valeur change à chaque image pendant une rotation, et la lire ici recomposerait tout l'écran
     * de la carte à la même cadence.
     */
    mapOrientation: () -> Float,
    followActive: Boolean,
    hasCompassSensor: Boolean = true,
    modifier: Modifier = Modifier,
    onToggleFollow: (() -> Unit)? = null,
    onReset: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    val haptic = LocalHapticFeedback.current
    val longPress: (() -> Unit)? = onToggleFollow?.let { toggle ->
        {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            toggle()
        }
    }
    val compassContainerModifier = modifier.combinedClickable(onClick = onReset, onLongClick = longPress)
    fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
        modifier = compassContainerModifier,
        shape = CircleShape,
        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(4.dp),
        fallbackBorder = if (followActive) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, AppConfig.floatingUiBorderColor())
        },
        glassShadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = mapOrientation() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "N",
                fontSize = sizing.text(10.sp),
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD32F2F),
                modifier = Modifier.align(Alignment.TopCenter),
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
            )
            Text(
                text = "S",
                fontSize = sizing.text(10.sp),
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.BottomCenter),
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
            )
            Text(
                text = "E",
                fontSize = sizing.text(10.sp),
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = sizing.spacing(5.dp))
            )
            Text(
                text = "O",
                fontSize = sizing.text(10.sp),
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = sizing.spacing(5.dp))
            )

            ComposeCanvas(
                modifier = Modifier
                    .size(sizing.component(30.dp))
                    // Avec boussole : la rose tourne déjà avec la carte, on l'annule ici pour que
                    // l'aiguille garde le cap de l'appareil à l'écran, comme un compas posé sur la carte.
                    // Sans boussole : l'aiguille reste solidaire de la rose et pointe vers le nord de la carte.
                    .graphicsLayer {
                        rotationZ = if (hasCompassSensor) -azimuth() - mapOrientation() else 0f
                    }
            ) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h / 2f)

                val padding = h * 0.12f
                val topTipY = padding
                val bottomTipY = h - padding

                val pathNorthLeft = Path().apply {
                    moveTo(w / 2f, topTipY)
                    lineTo(w / 2f, h / 2f)
                    lineTo(w / 4f, h / 2f)
                    close()
                }
                val pathNorthRight = Path().apply {
                    moveTo(w / 2f, topTipY)
                    lineTo(w * 3 / 4f, h / 2f)
                    lineTo(w / 2f, h / 2f)
                    close()
                }
                drawPath(pathNorthLeft, Color(0xFFD32F2F))
                drawPath(pathNorthRight, Color(0xFFF44336))

                val pathSouthLeft = Path().apply {
                    moveTo(w / 2f, bottomTipY)
                    lineTo(w / 2f, h / 2f)
                    lineTo(w / 4f, h / 2f)
                    close()
                }
                val pathSouthRight = Path().apply {
                    moveTo(w / 2f, bottomTipY)
                    lineTo(w * 3 / 4f, h / 2f)
                    lineTo(w / 2f, h / 2f)
                    close()
                }
                drawPath(pathSouthLeft, Color(0xFF9E9E9E))
                drawPath(pathSouthRight, Color(0xFFE0E0E0))

                drawCircle(Color.White, radius = w / 10f, center = center)
                drawCircle(
                    Color.Gray,
                    radius = w / 10f,
                    center = center,
                    style = Stroke(width = 1f)
                )
            }
        }
    }
}


open class CustomLocationOverlay(
    provider: org.osmdroid.views.overlay.mylocation.IMyLocationProvider,
    private val mapView: MapView,
    private val primaryColor: Int
) : MyLocationNewOverlay(provider, mapView) {

    var currentCompassAzimuth = 0f
    var showLocationMarker = true

    /**
     * true quand la couche fluide peint elle-même le repère au-dessus de la carte : ce calque doit
     * alors se taire, sinon les deux repères se superposeraient (l'un figé sur le dernier relevé).
     */
    var smoothRenderingActive = false

    /**
     * Prévient qu'un glissement du doigt vient de déplacer la carte : la poursuite doit rendre la
     * main, sinon le geste de l'utilisateur et le recentrage se battraient à chaque image.
     */
    var onUserPan: (() -> Unit)? = null

    private val touchSlopPx =
        android.view.ViewConfiguration.get(mapView.context).scaledTouchSlop.toFloat()

    /** Point d'appui du glissement en cours. NaN = aucun doigt suivi pour l'instant. */
    private var dragAnchorX = Float.NaN
    private var dragAnchorY = Float.NaN
    private var dragReported = false

    // --- On prépare les objets de dessin une seule fois pour éviter les allocations dans draw() ---
    private val pt = android.graphics.Point()
    private val painter = LocationMarkerPainter(
        mapView.context.resources.displayMetrics.density,
        primaryColor
    )

    override fun drawMyLocation(
        canvas: android.graphics.Canvas,
        projection: org.osmdroid.views.Projection,
        lastFix: android.location.Location
    ) {
        if (!showLocationMarker || smoothRenderingActive) return

        // On réutilise le point existant !
        projection.toPixels(org.osmdroid.util.GeoPoint(lastFix.latitude, lastFix.longitude), pt)

        painter.draw(
            canvas = canvas,
            x = pt.x.toFloat(),
            y = pt.y.toFloat(),
            rotationDegrees = if (PowerProfile.mapCompassRotation) currentCompassAzimuth else 0f,
            showDirection = AppConfig.hasCompass.value
        )
    }

    override fun onTouchEvent(
        event: android.view.MotionEvent,
        mapView: org.osmdroid.views.MapView
    ): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> anchorDrag(event.x, event.y)
            MotionEvent.ACTION_MOVE -> if (event.pointerCount == 1) {
                if (dragAnchorX.isNaN()) {
                    // Sans ACTION_DOWN vu passer (avalé par un autre calque, ou fin de pincement),
                    // ce relevé fait référence : au pire on ignore le tout premier déplacement.
                    anchorDrag(event.x, event.y)
                } else if (!dragReported &&
                    // Distance et non écart par axe : les calques reçoivent des coordonnées déjà
                    // remises « carte au nord », un seuil par axe dépendrait donc de la rotation.
                    hypot(event.x - dragAnchorX, event.y - dragAnchorY) > touchSlopPx
                ) {
                    // Le doigt déplace vraiment la carte : un simple appui (marqueur, mesure) ne doit
                    // pas couper la poursuite, d'où le seuil de glissement du système plutôt que le
                    // `setEnableAutoStop` d'osmdroid, qui coupe dès qu'un doigt se pose.
                    dragReported = true
                    // Avant `super` : tant que le suivi osmdroid est actif, il avale le glissement à
                    // un doigt et la carte resterait collée à la position.
                    if (isFollowLocationEnabled) disableFollowLocation()
                    onUserPan?.invoke()
                }
            }
            // Doigt posé ou levé : les indices de pointeur sont rebattus, mesurer l'écart avec le
            // point d'appui d'un autre doigt ferait passer un pincement pour un déplacement.
            else -> anchorDrag(Float.NaN, Float.NaN)
        }
        return super.onTouchEvent(event, mapView)
    }

    private fun anchorDrag(x: Float, y: Float) {
        dragAnchorX = x
        dragAnchorY = y
        dragReported = false
    }
}

internal const val SITE_HIDE_LONG_PRESS_TIMEOUT_MS = 1_000L


@Composable
internal fun MapBottomLoadingBar(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiSizing.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(180)) + expandVertically(
            animationSpec = tween(180),
            expandFrom = Alignment.Bottom
        ),
        exit = fadeOut(animationSpec = tween(280)) + shrinkVertically(
            animationSpec = tween(280),
            shrinkTowards = Alignment.Bottom
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Léger dégradé d'ambiance vers le haut pour une visibilité optimale sur tous les fonds de carte
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sizing.component(12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            )
                        )
                    )
            )
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sizing.component(3.5.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            )
        }
    }
}

@Composable
internal fun MapLegendControl(
    visible: Boolean,
    activeMapCountry: fr.geotower.data.db.DatabaseCountry,
    showSignalQuestCoverageRuler: Boolean,
    shareButtonBottomPx: Float,
    isMeasuringMode: Boolean,
    hideMapControlsForSuggestions: Boolean,
    measureDrawerAnchoredTop: Boolean,
    measureDrawerBoundsInRoot: Rect?,
    measureInfoBottomPx: Float,
    measureInfoLeftPx: Float,
    onPillHeightChanged: (Float) -> Unit = {},
    onExpandedChange: (Boolean) -> Unit = {}
) {
    val sizing = LocalGeoTowerUiSizing.current
    val navRailStartPadding = fr.geotower.ui.components.LocalGeoTowerNavRailStartPadding.current
    val density = LocalDensity.current
    val safeClick = rememberSafeClick()
    var legendPillTopPx by remember { mutableFloatStateOf(0f) }
    var isLegendExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(isLegendExpanded) {
        onExpandedChange(isLegendExpanded)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
        ) {
            val legendMaxHeight = if (legendPillTopPx > 0f) {
                val legendPopupRightPx = with(density) {
                    (sizing.spacing(16.dp) + navRailStartPadding + sizing.component(244.dp)).toPx()
                }
                var topObstacleBottomPx = shareButtonBottomPx
                if (isMeasuringMode && !hideMapControlsForSuggestions) {
                    if (measureDrawerAnchoredTop) {
                        measureDrawerBoundsInRoot?.let { measureBounds ->
                            if (measureBounds.left < legendPopupRightPx &&
                                measureBounds.bottom < legendPillTopPx
                            ) {
                                topObstacleBottomPx = maxOf(topObstacleBottomPx, measureBounds.bottom)
                            }
                        }
                    }
                    if (measureInfoBottomPx > 0f &&
                        measureInfoLeftPx < legendPopupRightPx &&
                        measureInfoBottomPx < legendPillTopPx
                    ) {
                        topObstacleBottomPx = maxOf(topObstacleBottomPx, measureInfoBottomPx)
                    }
                }
                if (topObstacleBottomPx > 0f) {
                    val availableDp = with(density) { (legendPillTopPx - topObstacleBottomPx).toDp() } -
                        sizing.spacing(20.dp)
                    availableDp.coerceIn(sizing.component(96.dp), sizing.component(360.dp))
                } else {
                    sizing.component(360.dp)
                }
            } else {
                sizing.component(360.dp)
            }
            AnimatedVisibility(
                visible = isLegendExpanded,
                enter = fadeIn(animationSpec = tween(180)) +
                    expandVertically(animationSpec = tween(220), expandFrom = Alignment.Bottom),
                exit = fadeOut(animationSpec = tween(150)) +
                    shrinkVertically(animationSpec = tween(180), shrinkTowards = Alignment.Bottom)
            ) {
                Box(modifier = Modifier.padding(start = navRailStartPadding)) {
                    MapLegendPopup(
                        activeCountry = activeMapCountry,
                        showSignalQuestCoverageRuler = showSignalQuestCoverageRuler,
                        maxHeight = legendMaxHeight
                    )
                }
            }

            val legendPillModifier = Modifier.onGloballyPositioned {
                legendPillTopPx = it.positionInRoot().y
                if (it.size.height > 0) {
                    onPillHeightChanged(it.size.height.toFloat())
                }
            }
            val legendPillContentColor = if (isLegendExpanded) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            val legendPillContent: @Composable () -> Unit = {
                Text(
                    text = stringResource(R.string.map_legend_title),
                    style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                    fontWeight = FontWeight.SemiBold,
                    color = legendPillContentColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { safeClick("map_legend_toggle") { isLegendExpanded = !isLegendExpanded } }
                        .padding(
                            horizontal = sizing.spacing(14.dp),
                            vertical = sizing.spacing(8.dp)
                        )
                )
            }
            if (isLegendExpanded) {
                fr.geotower.ui.components.LiquidGlassSurface(
                    useLiveBackdrop = true,
                    modifier = legendPillModifier,
                    shape = RoundedCornerShape(50),
                    fallbackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = AppConfig.floatingUiAlpha),
                    fallbackContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
                    fallbackBorder = BorderStroke(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    ),
                    glassContentColor = legendPillContentColor,
                    glassShadowElevation = 6.dp
                ) {
                    legendPillContent()
                }
            } else {
                fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
                    modifier = legendPillModifier,
                    shape = RoundedCornerShape(50),
                    fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
                    fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
                    fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                    glassContentColor = legendPillContentColor,
                    glassShadowElevation = 4.dp
                ) {
                    legendPillContent()
                }
            }
        }
    }
}

@Composable
private fun MapLegendPopup(
    activeCountry: fr.geotower.data.db.DatabaseCountry,
    showSignalQuestCoverageRuler: Boolean,
    maxHeight: androidx.compose.ui.unit.Dp
) {
    val sizing = LocalGeoTowerUiSizing.current
    fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
        shape = RoundedCornerShape(16.dp),
        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
        glassShadowElevation = 6.dp,
        modifier = Modifier
            .width(sizing.component(244.dp))
            .heightIn(max = maxHeight)
    ) {
        Column(
            modifier = Modifier
                .padding(sizing.spacing(12.dp))
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.map_legend_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = "${activeCountry.code} · ${activeCountry.sourceLabel}",
                        style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = sizing.spacing(6.dp), vertical = sizing.spacing(2.dp))
                    )
                }
            }

            if (showSignalQuestCoverageRuler) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Text(
                    text = stringResource(R.string.map_legend_signalquest_title),
                    style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(3.dp))) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(sizing.component(10.dp))
                            .clip(RoundedCornerShape(5.dp))
                    ) {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFE53935)))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFB8C00)))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFDD835)))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF66BB6A)))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF1B7F2E)))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf("-115", "-105", "-95", "-80").forEach { threshold ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(sizing.component(4.dp))
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                                Text(
                                    text = threshold,
                                    style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                                    fontSize = sizing.text(9.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.appstrings_signalquest_coverage_quality_bad),
                            style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                            fontSize = sizing.text(10.sp),
                            color = Color(0xFFE53935),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.appstrings_signalquest_coverage_quality_excellent),
                            style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                            fontSize = sizing.text(10.sp),
                            color = Color(0xFF1B7F2E),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Text(
                text = stringResource(R.string.map_legend_operators_title),
                style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (activeCountry == fr.geotower.data.db.DatabaseCountry.CA) {
                MapLegendOperatorList(OperatorColors.canada)
            } else {
                Text(
                    text = stringResource(R.string.map_legend_metro_section),
                    style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MapLegendOperatorList(OperatorColors.metro)
                Text(
                    text = stringResource(R.string.map_legend_overseas_section),
                    style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = sizing.spacing(2.dp))
                )
                MapLegendOperatorList(OperatorColors.overseas)
            }
        }
    }
}

@Composable
private fun MapLegendOperatorList(operators: List<OperatorColorSpec>) {
    val sizing = LocalGeoTowerUiSizing.current
    Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(4.dp))) {
        operators.forEach { spec ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
            ) {
                Box(
                    modifier = Modifier
                        .size(sizing.component(10.dp))
                        .clip(CircleShape)
                        .background(Color(spec.colorArgb))
                )
                Text(
                    text = spec.label,
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatCoverageTimestamp(raw: String?): String? {
    val value = raw?.trim().orEmpty()
    if (value.isBlank()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss"
    )
    for (pattern in patterns) {
        try {
            val parser = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
            if (!pattern.endsWith("XXX")) {
                parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val date = parser.parse(value) ?: continue
            return java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(date)
        } catch (_: Exception) {
            // essaie le motif suivant
        }
    }
    return value
}

@Composable
private fun CoverageDetailRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
    val sizing = LocalGeoTowerUiSizing.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
        Text(
            text = value,
            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
            fontWeight = FontWeight.SemiBold,
            color = if (valueColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HiddenSiteDialog(
    choices: List<HiddenSiteRecord>,
    address: String?,
    onConfirm: (List<HiddenSiteRecord>) -> Unit,
    onDismiss: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    var selectedKeys by remember(choices) { mutableStateOf(emptySet<String>()) }
    val addressText = address?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.appstrings_unknown_address)

    PaneAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.hidden_sites_hide_title),
                fontWeight = FontWeight.Bold,
                style = sizing.textStyle(MaterialTheme.typography.titleLarge)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.hidden_sites_hide_message),
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.appstrings_address_label) + addressText,
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                choices.forEach { choice ->
                    val checked = choice.operatorKey in selectedKeys
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedKeys = if (checked) selectedKeys - choice.operatorKey
                                else selectedKeys + choice.operatorKey
                            }
                            .padding(vertical = sizing.spacing(2.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { value ->
                                selectedKeys = if (value) selectedKeys + choice.operatorKey
                                else selectedKeys - choice.operatorKey
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = choice.operatorLabel,
                                style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                                fontWeight = FontWeight.SemiBold
                            )
                            val idLabel = if (choice.idAnfr.startsWith("CA-", ignoreCase = true)) {
                                stringResource(R.string.appstrings_ca_ised_station_number_label)
                            } else {
                                stringResource(R.string.hidden_sites_anfr_id_label)
                            }
                            Text(
                                text = "$idLabel : ${choice.idAnfr}",
                                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(choices.filter { it.operatorKey in selectedKeys }) },
                enabled = selectedKeys.isNotEmpty()
            ) {
                Text(text = stringResource(R.string.hidden_sites_hide_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.appstrings_cancel))
            }
        }
    )
}

@Composable
internal fun CoveragePointDetailDialog(point: SignalQuestCoveragePoint, onDismiss: () -> Unit) {
    val sizing = LocalGeoTowerUiSizing.current
    PaneAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.appstrings_signalquest_coverage_detail_title),
                fontWeight = FontWeight.Bold,
                style = sizing.textStyle(MaterialTheme.typography.titleLarge)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp)),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                CoverageDetailRow(
                    stringResource(R.string.appstrings_signalquest_coverage_detail_operator),
                    point.operatorLabel
                )
                point.technology?.takeIf { it.isNotBlank() }?.let {
                    CoverageDetailRow(
                        stringResource(R.string.appstrings_signalquest_coverage_detail_technology),
                        it
                    )
                }
                point.networkType?.takeIf { it.isNotBlank() }?.let {
                    CoverageDetailRow(
                        stringResource(R.string.appstrings_signalquest_coverage_detail_network_type),
                        it
                    )
                }
                point.signalStrength?.let { signal ->
                    CoverageDetailRow(
                        label = stringResource(R.string.appstrings_signalquest_coverage_detail_signal),
                        value = "${signal.roundToInt()} dBm · ${stringResource(coverageQualityLabelRes(signal))}",
                        valueColor = Color(rsrpColor(signal))
                    )
                }
                point.rsrq?.let {
                    CoverageDetailRow(
                        stringResource(R.string.appstrings_signalquest_coverage_detail_rsrq),
                        "${it.roundToInt()} dB"
                    )
                }
                point.snr?.let {
                    CoverageDetailRow(
                        stringResource(R.string.appstrings_signalquest_coverage_detail_snr),
                        "${it.roundToInt()} dB"
                    )
                }
                if (point.mcc != null || point.mnc != null) {
                    val plmn = buildString {
                        point.mcc?.let { append(it) }
                        if (point.mcc != null && point.mnc != null) append(" / ")
                        point.mnc?.let { append(it.toString().padStart(2, '0')) }
                    }
                    CoverageDetailRow(
                        stringResource(R.string.appstrings_signalquest_coverage_detail_plmn),
                        plmn
                    )
                }
                point.cellId?.takeIf { it.isNotBlank() }?.let {
                    CoverageDetailRow(
                        stringResource(R.string.appstrings_signalquest_coverage_detail_cell_id),
                        it
                    )
                }
                point.pci?.let {
                    CoverageDetailRow(
                        stringResource(R.string.appstrings_signalquest_coverage_detail_pci),
                        it.toString()
                    )
                }
                point.enb?.takeIf { it.isNotBlank() }?.let {
                    CoverageDetailRow(
                        stringResource(R.string.appstrings_signalquest_coverage_detail_enb),
                        it
                    )
                }
                point.gnb?.takeIf { it.isNotBlank() }?.let {
                    CoverageDetailRow(
                        stringResource(R.string.appstrings_signalquest_coverage_detail_gnb),
                        it
                    )
                }
                CoverageDetailRow(
                    stringResource(R.string.appstrings_signalquest_coverage_detail_coordinates),
                    String.format(java.util.Locale.US, "%.5f, %.5f", point.latitude, point.longitude)
                )
                formatCoverageTimestamp(point.timestamp)?.let {
                    CoverageDetailRow(
                        stringResource(R.string.appstrings_signalquest_coverage_detail_measured_at),
                        it
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.appstrings_signalquest_coverage_detail_close))
            }
        }
    )
}

internal fun mapLocationKey(latitude: Double, longitude: Double): String {
    return "${(latitude * 1_000_000.0).roundToInt()}_${(longitude * 1_000_000.0).roundToInt()}"
}

private fun siteCellKey(lat: Double, lon: Double): Long {
    val cx = Math.round(lat * 10_000.0)
    val cy = Math.round(lon * 10_000.0)
    return (cx shl 32) or (cy and 0xFFFFFFFFL)
}

internal fun buildRadioCellIndex(
    radioMarkers: List<fr.geotower.data.models.RadioMapMarker>
): Map<Long, List<fr.geotower.data.models.RadioMapMarker>> {
    if (radioMarkers.isEmpty()) return emptyMap()
    val map = HashMap<Long, MutableList<fr.geotower.data.models.RadioMapMarker>>()
    radioMarkers.forEach { rm ->
        if (!rm.isCluster) {
            map.getOrPut(siteCellKey(rm.latitude, rm.longitude)) { ArrayList(2) }.add(rm)
        }
    }
    return map
}

internal fun radioRingColorsForSite(
    siteAntennas: List<LocalisationEntity>,
    radioByCell: Map<Long, List<fr.geotower.data.models.RadioMapMarker>>,
    categoryMask: Int
): List<Int> {
    if (categoryMask == 0 || radioByCell.isEmpty()) return emptyList()
    val colors = LinkedHashSet<Int>()
    siteAntennas.forEach { ant ->
        val cx0 = Math.round(ant.latitude * 10_000.0)
        val cy0 = Math.round(ant.longitude * 10_000.0)
        for (dx in -1L..1L) {
            for (dy in -1L..1L) {
                val bucket = radioByCell[((cx0 + dx) shl 32) or ((cy0 + dy) and 0xFFFFFFFFL)]
                    ?: continue
                bucket.forEach { rm ->
                    if (kotlin.math.abs(rm.latitude - ant.latitude) <= 0.00015 &&
                        kotlin.math.abs(rm.longitude - ant.longitude) <= 0.00022
                    ) {
                        colors.addAll(
                            MapUtils.radioMarkerColors(rm.serviceMask, rm.systemMask, categoryMask, actorLabel = rm.actorLabel)
                        )
                    }
                }
            }
        }
    }
    return colors.toList()
}

internal fun buildMobileCellIndex(
    antennas: List<LocalisationEntity>
): Map<Long, List<LocalisationEntity>> {
    if (antennas.isEmpty()) return emptyMap()
    val map = HashMap<Long, MutableList<LocalisationEntity>>()
    antennas.forEach { ant ->
        if (!ant.idAnfr.startsWith("CLUSTER_") && OperatorColors.keysFor(ant.operateur).isNotEmpty()) {
            map.getOrPut(siteCellKey(ant.latitude, ant.longitude)) { ArrayList(2) }.add(ant)
        }
    }
    return map
}

internal fun hasMobileOnSameSupport(
    item: fr.geotower.data.models.RadioMapMarker,
    mobileByCell: Map<Long, List<LocalisationEntity>>
): Boolean {
    if (item.isCluster || mobileByCell.isEmpty()) return false
    val cx0 = Math.round(item.latitude * 10_000.0)
    val cy0 = Math.round(item.longitude * 10_000.0)
    for (dx in -1L..1L) {
        for (dy in -1L..1L) {
            val bucket = mobileByCell[((cx0 + dx) shl 32) or ((cy0 + dy) and 0xFFFFFFFFL)]
                ?: continue
            for (ant in bucket) {
                if (kotlin.math.abs(item.latitude - ant.latitude) <= 0.00015 &&
                    kotlin.math.abs(item.longitude - ant.longitude) <= 0.00022
                ) {
                    return true
                }
            }
        }
    }
    return false
}

internal fun isPointInPolygon(lat: Double, lon: Double, polygon: List<GeoPoint>): Boolean {
    var isInside = false
    var j = polygon.size - 1
    for (i in polygon.indices) {
        if ((polygon[i].latitude > lat) != (polygon[j].latitude > lat) &&
            (lon < (polygon[j].longitude - polygon[i].longitude) * (lat - polygon[i].latitude) /
                    (polygon[j].latitude - polygon[i].latitude) + polygon[i].longitude)
        ) {
            isInside = !isInside
        }
        j = i
    }
    return isInside
}

// ✅ NOUVEAU : Fonction pour vérifier si internet est disponible
// 🚨 DESSINE LE POINT D'EXCLAMATION DE PANNE AVEC UN CACHE
fun createHsBadge(
    context: Context,
    clusterStrength: Int = AppConfig.DEFAULT_MAP_CLUSTER_STRENGTH
): android.graphics.drawable.BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val badgeScale = MapClusterStrengthProfile.iconScale(clusterStrength) *
        (MapClusterStrengthProfile.antennaCoreRadiusUnits(clusterStrength) / 45f)

    // Le badge suit la taille du cœur coloré : il ne déborde pas sur un point basse consommation.
    val size = (32 * density * badgeScale).roundToInt().coerceAtLeast(1)
    hsBadgeDrawableCache.get(size)?.let { return it }
    val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)

    // 1. LE CACHE (Le fond pour effacer le logo de l'antenne)
    val maskPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#F5F5F5")
        style = android.graphics.Paint.Style.FILL
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, maskPaint)

    // 2. LE TEXTE (Le point d'exclamation)
    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#E53935") // Rouge vif
        textSize = size * (24f / 32f)
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    canvas.drawText("!", size / 2f, size / 2f - (textPaint.ascent() + textPaint.descent()) / 2f, textPaint)

    return android.graphics.drawable.BitmapDrawable(context.resources, bitmap).also { drawable ->
        hsBadgeDrawableCache.put(size, drawable)
    }
}

internal fun createHsMarkerIcon(
    context: Context,
    baseIcon: BitmapDrawable,
    clusterStrength: Int
): BitmapDrawable {
    val badgeIcon = createHsBadge(context, clusterStrength)
    val cacheKey = "${System.identityHashCode(baseIcon)}_${baseIcon.intrinsicWidth}x${baseIcon.intrinsicHeight}_${badgeIcon.intrinsicWidth}"
    hsMarkerIconCache.get(cacheKey)?.let { return it }

    val combinedBitmap = android.graphics.Bitmap.createBitmap(
        baseIcon.intrinsicWidth,
        baseIcon.intrinsicHeight,
        android.graphics.Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(combinedBitmap)

    baseIcon.setBounds(0, 0, canvas.width, canvas.height)
    baseIcon.draw(canvas)

    val offsetX = (canvas.width - badgeIcon.intrinsicWidth) / 2
    val offsetY = (canvas.height - badgeIcon.intrinsicHeight) / 2
    badgeIcon.setBounds(offsetX, offsetY, offsetX + badgeIcon.intrinsicWidth, offsetY + badgeIcon.intrinsicHeight)
    badgeIcon.draw(canvas)

    return android.graphics.drawable.BitmapDrawable(context.resources, combinedBitmap).also { drawable ->
        hsMarkerIconCache.put(cacheKey, drawable)
    }
}

internal fun toggleTripFollowOrientation(
    currentNorthUp: Boolean,
    map: org.osmdroid.views.MapView?,
    navCameraLocked: Boolean,
    location: org.osmdroid.util.GeoPoint?,
    effectiveHeading: Double?,
    mapOrientationState: androidx.compose.runtime.MutableFloatState,
    applyNavCamera: (org.osmdroid.views.MapView, Double, Double) -> Unit
): Boolean {
    val nextNorthUp = !currentNorthUp
    if (map != null) {
        if (navCameraLocked && location != null) {
            applyNavCamera(map, location.latitude, location.longitude)
        } else {
            val targetOrientation = if (nextNorthUp) {
                0f
            } else {
                effectiveHeading?.let { normalizeMapOrientation(-it.toFloat()) } ?: 0f
            }
            map.applyOrientation(targetOrientation)
            mapOrientationState.floatValue = targetOrientation
        }
    }
    return nextNorthUp
}

internal fun paintSmoothLocationMarkerOnCanvas(
    canvas: android.graphics.Canvas,
    map: org.osmdroid.views.MapView?,
    smoothEngine: SmoothLocationEngine,
    locationMarkerPainter: LocationMarkerPainter,
    azimuth: Float,
    useCompassRotation: Boolean,
    hasCompass: Boolean
) {
    val position = smoothEngine.sample(SystemClock.elapsedRealtime())
    if (map != null && position != null) {
        val pixel = android.graphics.Point()
        map.projection.toPixels(
            GeoPoint(position.latitude, position.longitude),
            pixel
        )
        map.projectedPointToScreen(pixel)
        locationMarkerPainter.draw(
            canvas = canvas,
            x = pixel.x.toFloat(),
            y = pixel.y.toFloat(),
            rotationDegrees = map.screenAngleOf(if (useCompassRotation) azimuth else 0f),
            showDirection = hasCompass
        )
    }
}

internal fun applyPendingCountryViewportToMaps(
    map: org.osmdroid.views.MapView?,
    mapLibre: org.maplibre.android.maps.MapLibreMap?,
    lat: Double,
    lon: Double,
    zoom: Double,
    map3dZoom: Double,
    viewModel: MapViewModel
) {
    map?.let { osm ->
        osm.controller.stopAnimation(false)
        osm.controller.setCenter(GeoPoint(lat, lon))
        osm.controller.setZoom(zoom)
        osm.loadVisibleAntennas(viewModel)
        osm.postInvalidateOnAnimation()
    }
    mapLibre?.let { ml ->
        val cameraPosition = org.maplibre.android.camera.CameraPosition.Builder()
            .target(org.maplibre.android.geometry.LatLng(lat, lon))
            .zoom(map3dZoom)
            .build()
        ml.moveCamera(org.maplibre.android.camera.CameraUpdateFactory.newCameraPosition(cameraPosition))
    }
}

@Composable
private fun TripSaveAndScheduleDialogs(
    plannerAskToSave: Boolean,
    plannerSaving: Boolean,
    plan: TripPlan,
    context: Context,
    locale: java.util.Locale,
    onDismissAskToSave: () -> Unit,
    onConfirmSavePrompt: () -> Unit,
    onDiscardEditing: () -> Unit,
    onDismissSaving: () -> Unit,
    onSaveAndFinish: (TripPlan) -> Unit
) {
    if (plannerAskToSave) {
        PaneAlertDialog(
            // Fermer sans choisir ramène à la carte : ni enregistrement ni perte.
            onDismissRequest = onDismissAskToSave,
            title = { Text(stringResource(R.string.trips_save_prompt_title)) },
            text = { Text(stringResource(R.string.trips_save_prompt_message)) },
            confirmButton = {
                TextButton(onClick = onConfirmSavePrompt) {
                    Text(stringResource(R.string.trips_save_prompt_save))
                }
            },
            dismissButton = {
                TextButton(onClick = onDiscardEditing) {
                    Text(stringResource(R.string.trips_save_prompt_discard))
                }
            }
        )
    }

    if (plannerSaving) {
        TripScheduleDialog(
            plan = plan,
            // Nom, date et heure d'un seul geste : c'est le moment où l'on décide ce que
            // devient la tournée.
            editableName = true,
            onDismiss = onDismissSaving,
            onConfirm = { name, plannedAtMillis, reminderOffsets, stopMinutes ->
                val next = plan.withSchedule(
                    context = context,
                    plannedAtMillis = plannedAtMillis,
                    reminderOffsetsMinutes = reminderOffsets,
                    stopDurationMinutes = stopMinutes,
                    locale = locale,
                    editedName = name
                )
                onSaveAndFinish(next)
            }
        )
    }
}

@Composable
internal fun MapScreenFilterSessionEffects(
    isSharedPhotoSelectionMode: Boolean,
    pendingSharedPhotoDraftId: String?,
    adminArea: String?,
    adminAreaSessionId: String?,
    statsFilterId: String?,
    onCloseSplitScreen: (() -> Unit)?,
    navController: NavController,
    prefs: android.content.SharedPreferences
) {
    LaunchedEffect(isSharedPhotoSelectionMode, pendingSharedPhotoDraftId) {
        val draftId = pendingSharedPhotoDraftId ?: return@LaunchedEffect
        if (isSharedPhotoSelectionMode) {
            MapFilterDefaults.beginSharedPhotoSession(draftId, prefs)
        } else {
            MapFilterDefaults.endSharedPhotoSession(draftId, prefs)
        }
    }

    DisposableEffect(pendingSharedPhotoDraftId) {
        onDispose {
            val draftId = pendingSharedPhotoDraftId ?: return@onDispose
            if (SignalQuestUploadDraftStore.peek(draftId).isEmpty()) {
                MapFilterDefaults.endSharedPhotoSession(draftId, prefs)
            }
        }
    }

    LaunchedEffect(adminAreaSessionId) {
        val sessionId = adminAreaSessionId ?: return@LaunchedEffect
        MapFilterDefaults.beginTemporarySession(sessionId, prefs, MapFilterDefaults.factoryReference())
    }

    @Suppress("RestrictedApi")
    DisposableEffect(adminAreaSessionId, onCloseSplitScreen) {
        onDispose {
            val sessionId = adminAreaSessionId ?: return@onDispose
            if (onCloseSplitScreen != null) {
                MapFilterDefaults.endTemporarySession(sessionId, prefs)
            } else {
                val stillInBackStack = navController.currentBackStack.value.any { entry ->
                    entry.arguments?.getString("adminArea") == adminArea
                }
                if (!stillInBackStack) {
                    MapFilterDefaults.endTemporarySession(sessionId, prefs)
                }
            }
        }
    }

    LaunchedEffect(statsFilterId) {
        if (statsFilterId.isNullOrBlank()) {
            MapFilterDefaults.endAllLabeledTemporarySessions(prefs)
        } else {
            MapFilterDefaults.ensureTemporarySessionApplied(statsFilterId, prefs)
        }
    }

    @Suppress("RestrictedApi")
    DisposableEffect(statsFilterId, onCloseSplitScreen) {
        onDispose {
            val sessionId = statsFilterId ?: return@onDispose
            if (onCloseSplitScreen != null) {
                MapFilterDefaults.endTemporarySession(sessionId, prefs)
            } else {
                val stillInBackStack = navController.currentBackStack.value.any { entry ->
                    entry.arguments?.getString("statsFilterId") == sessionId
                }
                if (!stillInBackStack) {
                    MapFilterDefaults.endTemporarySession(sessionId, prefs)
                }
            }
        }
    }
}

@Composable
internal fun androidx.compose.foundation.layout.BoxScope.MapScreenTripOverlay(
    plan: TripPlan,
    tripMode: String,
    onTripModeChange: (String) -> Unit,
    plannerFollowStatus: TripFollowStatus?,
    plannerApproachLoading: Boolean,
    plannerBusy: Boolean,
    plannerRouteErrorRes: Int?,
    onRetryRoute: () -> Unit,
    savePlan: (TripPlan) -> Unit,
    mapViewRef: org.osmdroid.views.MapView?,
    refreshTripLayers: (org.osmdroid.views.MapView) -> Unit,
    onLeaveTripEditing: () -> Unit,
    plannerInsertAfterIndex: Int?,
    onPlannerInsertAfterIndexChange: (Int?) -> Unit,
    onTripBarHeightChange: (Int) -> Unit,
    plannerAskToSave: Boolean,
    onPlannerAskToSaveChange: (Boolean) -> Unit,
    plannerSaving: Boolean,
    onPlannerSavingChange: (Boolean) -> Unit,
    context: Context,
    locale: java.util.Locale,
    onDiscardTripEditing: () -> Unit,
    onNavigateBackAfterSave: () -> Unit,
    plannerStepMenuIndex: Int?,
    onPlannerStepMenuIndexChange: (Int?) -> Unit,
    mutateTripSteps: ((MutableList<TripStep>) -> Unit) -> Unit,
    tripArrivalStepIndex: Int?,
    onTripArrivalStepIndexChange: (Int?) -> Unit,
    tripArrivalSupports: List<TripArrivalSupport>,
    tripArrivalLoading: Boolean,
    tripArrivalNote: String,
    onTripArrivalNoteChange: (String) -> Unit,
    canUploadTripPhotos: Boolean,
    commitTripArrivalNote: (Int) -> Unit,
    openTripPhotoUpload: (String, Int, TripArrivalSupport, List<SupportSharedPhotoUploadOperator>) -> Unit
) {
    when (tripMode) {
        TRIP_MODE_FOLLOW -> TripFollowBar(
            plan = plan,
            status = plannerFollowStatus,
            routeLoading = plannerApproachLoading || plannerBusy,
            distanceUnit = AppConfig.distanceUnit.intValue,
            routeErrorRes = plannerRouteErrorRes,
            onRetryRoute = onRetryRoute,
            onCheckNext = {
                val index = plannerFollowStatus?.nextStepIndex
                if (index != null && index in plan.steps.indices) {
                    savePlan(
                        plan.withUpdatedStepVisits(
                            plan.steps.toMutableList().apply {
                                set(index, this[index].copy(visitedAtMillis = System.currentTimeMillis()))
                            }
                        )
                    )
                    mapViewRef?.let { refreshTripLayers(it) }
                }
            },
            onStop = { onTripModeChange(TRIP_MODE_VIEW) },
            onOptimizeRemaining = {
                val nextIdx = plannerFollowStatus?.nextStepIndex
                if (nextIdx != null && nextIdx in plan.steps.indices) {
                    val outcome = TripOrderOptimizer.optimizeRemainingSteps(plan, nextIdx)
                    if (outcome.changed) {
                        savePlan(outcome.plan)
                        mapViewRef?.let { refreshTripLayers(it) }
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onGloballyPositioned { onTripBarHeightChange(it.size.height) }
        )

        TRIP_MODE_VIEW -> TripViewBar(
            plan = plan,
            distanceUnit = AppConfig.distanceUnit.intValue,
            routeErrorRes = plannerRouteErrorRes,
            onRetryRoute = onRetryRoute,
            onFollow = {
                if (fr.geotower.services.CarSessionStatus.isActive.value) {
                    fr.geotower.services.CarPhoneSyncBridge.sendCommand(
                        fr.geotower.services.CarCommand.StartTripOnCar(plan.id)
                    )
                }
                onTripModeChange(TRIP_MODE_FOLLOW)
            },
            onEdit = { onTripModeChange(TRIP_MODE_EDIT) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onGloballyPositioned { onTripBarHeightChange(it.size.height) }
        )

        else -> TripPlannerBar(
            plan = plan,
            busy = plannerBusy,
            distanceUnit = AppConfig.distanceUnit.intValue,
            routeErrorRes = plannerRouteErrorRes,
            onRetryRoute = onRetryRoute,
            onToggleProfile = {
                val next = if (plan.profile == RouteApi.PROFILE_PEDESTRIAN) {
                    RouteApi.PROFILE_CAR
                } else {
                    RouteApi.PROFILE_PEDESTRIAN
                }
                savePlan(plan.copy(profile = next, legs = emptyList()))
            },
            onToggleReturnToStart = { savePlan(plan.copy(returnToStart = !plan.returnToStart)) },
            onOptimize = {
                val outcome = TripOrderOptimizer.optimize(plan)
                if (outcome.changed) savePlan(outcome.plan)
                mapViewRef?.let { refreshTripLayers(it) }
            },
            onUndo = {
                val remaining = plan.steps.dropLast(1)
                savePlan(
                    plan.copy(
                        steps = remaining,
                        legs = plan.legs.filter { it.isWithin(remaining.size) }
                    )
                )
                mapViewRef?.let { refreshTripLayers(it) }
            },
            onFinish = onLeaveTripEditing,
            insertAfterNumber = plannerInsertAfterIndex?.plus(2),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onGloballyPositioned { onTripBarHeightChange(it.size.height) }
        )
    }

    TripSaveAndScheduleDialogs(
        plannerAskToSave = plannerAskToSave,
        plannerSaving = plannerSaving,
        plan = plan,
        context = context,
        locale = locale,
        onDismissAskToSave = { onPlannerAskToSaveChange(false) },
        onConfirmSavePrompt = {
            onPlannerAskToSaveChange(false)
            onPlannerSavingChange(true)
        },
        onDiscardEditing = onDiscardTripEditing,
        onDismissSaving = { onPlannerSavingChange(false) },
        onSaveAndFinish = { next ->
            savePlan(next)
            TripReminderScheduler.reschedule(context, next)
            onPlannerSavingChange(false)
            onNavigateBackAfterSave()
        }
    )

    plannerStepMenuIndex?.let { index ->
        val step = plan.steps.getOrNull(index)
        if (step == null) {
            onPlannerStepMenuIndexChange(null)
        } else {
            TripStepActionsDialog(
                stepNumber = index + 1,
                label = step.label,
                visited = step.visitedAtMillis != null,
                photosSentCount = step.photosSentCount,
                note = step.note.orEmpty(),
                canMoveUp = index > 0,
                canMoveDown = index < plan.steps.lastIndex,
                onMoveUp = {
                    mutateTripSteps { it.add(index - 1, it.removeAt(index)) }
                    onPlannerStepMenuIndexChange(null)
                    mapViewRef?.let { refreshTripLayers(it) }
                },
                onMoveDown = {
                    mutateTripSteps { it.add(index + 1, it.removeAt(index)) }
                    onPlannerStepMenuIndexChange(null)
                    mapViewRef?.let { refreshTripLayers(it) }
                },
                onInsertAfter = {
                    onPlannerInsertAfterIndexChange(index)
                    onPlannerStepMenuIndexChange(null)
                },
                onToggleVisited = {
                    val visitedAt = if (step.visitedAtMillis == null) {
                        System.currentTimeMillis()
                    } else {
                        null
                    }
                    savePlan(
                        plan.withUpdatedStepVisits(
                            plan.steps.toMutableList().apply {
                                set(index, step.copy(visitedAtMillis = visitedAt))
                            }
                        )
                    )
                    onPlannerStepMenuIndexChange(null)
                    mapViewRef?.let { refreshTripLayers(it) }
                },
                onDelete = {
                    mutateTripSteps { it.removeAt(index) }
                    onPlannerStepMenuIndexChange(null)
                    mapViewRef?.let { refreshTripLayers(it) }
                },
                onDismiss = { onPlannerStepMenuIndexChange(null) }
            )
        }
    }

    tripArrivalStepIndex?.let { index ->
        val step = plan.steps.getOrNull(index)
        if (step == null) {
            onTripArrivalStepIndexChange(null)
        } else {
            TripArrivalSheet(
                stepNumber = index + 1,
                stepLabel = step.label,
                supports = tripArrivalSupports,
                loading = tripArrivalLoading,
                note = tripArrivalNote,
                photosSentCount = step.photosSentCount,
                distanceUnit = AppConfig.distanceUnit.intValue,
                canUploadPhotos = canUploadTripPhotos,
                onNoteChange = onTripArrivalNoteChange,
                onSendPhotos = { support, operators ->
                    commitTripArrivalNote(index)
                    onTripArrivalStepIndexChange(null)
                    openTripPhotoUpload(plan.id, index, support, operators)
                },
                onDismiss = {
                    commitTripArrivalNote(index)
                    onTripArrivalStepIndexChange(null)
                }
            )
        }
    }
}

@Composable
internal fun SmoothLocationMarkerOverlay(
    markerPainter: LocationMarkerPainter,
    smoothFrameTick: () -> Int,
    onIncrementSmoothFrameTick: () -> Unit,
    mapOrientation: () -> Float,
    mapViewportTick: () -> Int,
    tripMode: String,
    showLocationMarker: Boolean,
    mapViewRef: org.osmdroid.views.MapView?,
    smoothEngine: SmoothLocationEngine,
    navCameraLocked: Boolean,
    mapSwoopActive: Boolean,
    navAnchorInMapOrNull: (Int) -> Int?,
    navEffectiveHeading: () -> Double?,
    azimuth: () -> Float,
    smoothWakeChannel: kotlinx.coroutines.channels.Channel<Unit>,
    applyNavigationCamera: (org.osmdroid.views.MapView, Double, Double, Boolean, Boolean) -> Unit,
    isTrackingActive: Boolean
) {
    val drawPixel = remember { android.graphics.Point() }
    val drawPoint = remember { GeoPoint(0.0, 0.0) }

    ComposeCanvas(modifier = Modifier.fillMaxSize()) {
        // Lus uniquement dans la phase de dessin : évite de recomposer tout MapScreen
        // à chaque frame de rotation, de déplacement ou de suivi fluide.
        @Suppress("UNUSED_EXPRESSION")
        smoothFrameTick()
        @Suppress("UNUSED_EXPRESSION")
        mapOrientation()
        @Suppress("UNUSED_EXPRESSION")
        mapViewportTick()
        val following = tripMode == TRIP_MODE_FOLLOW
        if (!showLocationMarker && !following) return@ComposeCanvas
        val map = mapViewRef ?: return@ComposeCanvas
        val position = smoothEngine.sample(SystemClock.elapsedRealtime())
            ?: return@ComposeCanvas

        drawPoint.setCoords(position.latitude, position.longitude)
        map.projection.toPixels(drawPoint, drawPixel)
        map.projectedPointToScreen(drawPixel)

        if (following && navCameraLocked && !mapSwoopActive) {
            val anchorY = navAnchorInMapOrNull(map.height)
                ?: (map.height * (0.5 + NAV_CAMERA_AHEAD_FRACTION)).toInt()
            val centerX = map.width / 2f
            val screenHeading = navEffectiveHeading()?.let {
                shortestAngleDelta(0f, map.screenAngleOf(it.toFloat()))
            } ?: 0f
            if (abs(drawPixel.x - centerX) <= 2f &&
                abs(drawPixel.y - anchorY) <= 2f &&
                abs(screenHeading) <= 1f
            ) {
                markerPainter.draw(
                    canvas = drawContext.canvas.nativeCanvas,
                    x = centerX,
                    y = anchorY.toFloat(),
                    rotationDegrees = 0f,
                    showDirection = true
                )
                return@ComposeCanvas
            }
        }
        markerPainter.draw(
            canvas = drawContext.canvas.nativeCanvas,
            x = drawPixel.x.toFloat(),
            y = drawPixel.y.toFloat(),
            rotationDegrees = map.screenAngleOf(
                when {
                    following -> navEffectiveHeading()?.toFloat() ?: 0f
                    PowerProfile.mapCompassRotation -> azimuth()
                    else -> 0f
                }
            ),
            showDirection = following || AppConfig.hasCompass.value
        )
    }

    LaunchedEffect(mapViewRef, mapSwoopActive) {
        if (mapViewRef != null && (mapSwoopActive || !smoothEngine.isIdle(SystemClock.elapsedRealtime()))) {
            smoothWakeChannel.trySend(Unit)
        }
    }

    LaunchedEffect(Unit) {
        val projected = android.graphics.Point()
        val target = GeoPoint(0.0, 0.0)
        var lastX = Int.MIN_VALUE
        var lastY = Int.MIN_VALUE
        var lastCameraUpdateMs = 0L

        while (true) {
            val map = mapViewRef
            if (map == null ||
                (smoothEngine.isIdle(SystemClock.elapsedRealtime()) && !mapSwoopActive)
            ) {
                smoothWakeChannel.receive()
                continue
            }

            withFrameNanos { }
            val now = SystemClock.elapsedRealtime()
            val position = smoothEngine.sample(now) ?: continue

            target.setCoords(position.latitude, position.longitude)
            map.projection.toPixels(target, projected)
            map.projectedPointToScreen(projected)

            if (mapSwoopActive) {
            } else if (now - lastCameraUpdateMs >= 66L) {
                if (tripMode == TRIP_MODE_FOLLOW && navCameraLocked) {
                    val anchorY = navAnchorInMapOrNull(map.height)
                        ?: (map.height * (0.5 + NAV_CAMERA_AHEAD_FRACTION)).toInt()
                    val centerX = map.width / 2
                    val needsRecenter = abs(projected.x - centerX) >= 4 ||
                        abs(projected.y - anchorY) >= 4
                    if (needsRecenter) {
                        lastCameraUpdateMs = now
                    }
                    applyNavigationCamera(
                        map,
                        position.latitude,
                        position.longitude,
                        false,
                        needsRecenter
                    )
                } else if (isTrackingActive) {
                    val centerX = map.width / 2
                    val centerY = map.height / 2
                    if (abs(projected.x - centerX) >= 4 || abs(projected.y - centerY) >= 4) {
                        lastCameraUpdateMs = now
                        map.controller.setCenter(GeoPoint(position.latitude, position.longitude))
                    }
                }
            }

            if (projected.x != lastX || projected.y != lastY) {
                lastX = projected.x
                lastY = projected.y
                onIncrementSmoothFrameTick()
            }
        }
    }
}

@Composable
internal fun MapFollowOrientationEffect(
    followOrientation: Boolean,
    mapViewRef: org.osmdroid.views.MapView?,
    continuousAzimuth: FloatArray,
    mapOrientationState: androidx.compose.runtime.MutableFloatState
) {
    LaunchedEffect(followOrientation) {
        if (!followOrientation) return@LaunchedEffect
        var lastFrameNs = 0L
        while (PowerProfile.mapFollowOrientation && AppConfig.hasCompass.value) {
            val map = mapViewRef
            val delta = if (map == null) {
                0f
            } else {
                shortestAngleDelta(map.mapOrientation, normalizeMapOrientation(-continuousAzimuth[0]))
            }
            if (map == null || abs(delta) < MAP_FOLLOW_ORIENTATION_DEAD_ZONE_DEG) {
                lastFrameNs = 0L
                delay(MAP_FOLLOW_ORIENTATION_IDLE_POLL_MS)
                continue
            }

            val frameNs = withFrameNanos { it }
            val elapsedMs = if (lastFrameNs == 0L) {
                MAP_FOLLOW_ORIENTATION_REFERENCE_FRAME_MS
            } else {
                ((frameNs - lastFrameNs) / 1_000_000L).toFloat().coerceIn(1f, 100f)
            }
            lastFrameNs = frameNs

            val easing = 1f - exp(-elapsedMs / MAP_FOLLOW_ORIENTATION_TIME_CONSTANT_MS)
            val next = normalizeMapOrientation(map.mapOrientation + delta * easing)
            map.applyOrientation(next)
            mapOrientationState.floatValue = next
        }
    }
}

@Composable
internal fun TripFlowChevronsOverlay(
    isMapLibreShown: Boolean,
    mapViewRef: org.osmdroid.views.MapView?,
    mapOrientation: () -> Float,
    mapViewportTick: () -> Int,
    tripFlowArrows: List<TripArrow>
) {
    val flowTransition = rememberInfiniteTransition(label = "tripFlow")
    val flowCursor by flowTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(TRIP_FLOW_CYCLE_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tripFlowCursor"
    )
    val flowPixel = remember { android.graphics.Point() }
    val flowPoint = remember { GeoPoint(0.0, 0.0) }

    ComposeCanvas(modifier = Modifier.fillMaxSize()) {
        if (isMapLibreShown) return@ComposeCanvas
        val map = mapViewRef ?: return@ComposeCanvas
        // Lus uniquement dans la phase de dessin pour ne pas recomposer tout MapScreen.
        @Suppress("UNUSED_EXPRESSION")
        mapOrientation()
        @Suppress("UNUSED_EXPRESSION")
        mapViewportTick()

        val track = tripFlowArrows
        if (track.size < 2) return@ComposeCanvas

        val advance = flowCursor * TRIP_FLOW_STRIDE
        val ratio = advance - advance.toInt()
        val lastIndex = track.size - 1
        val fadeSpan = TRIP_FLOW_STRIDE.toFloat()

        var position = advance
        while (position < lastIndex) {
            val base = position.toInt()
            val from = track[base]
            val to = track[base + 1]
            flowPoint.setCoords(
                from.latitude + (to.latitude - from.latitude) * ratio,
                from.longitude + (to.longitude - from.longitude) * ratio
            )
            map.projection.toPixels(flowPoint, flowPixel)
            map.projectedPointToScreen(flowPixel)
            val x = flowPixel.x.toFloat()
            val y = flowPixel.y.toFloat()
            val onScreen = x > -60f && y > -60f &&
                x < this.size.width + 60f && y < this.size.height + 60f
            if (onScreen) {
                drawTripFlowChevron(
                    centerX = x,
                    centerY = y,
                    angleDegrees = map.screenAngleOf(from.bearingDegrees.toFloat()),
                    alpha = minOf(
                        1f,
                        position / fadeSpan,
                        (lastIndex - position) / fadeSpan
                    ).coerceAtLeast(0f)
                )
            }
            position += TRIP_FLOW_STRIDE
        }
    }
}
