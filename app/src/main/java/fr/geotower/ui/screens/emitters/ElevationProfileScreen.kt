package fr.geotower.ui.screens.emitters

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.filled.Settings
import fr.geotower.data.share.ShareHistoryStore
import fr.geotower.ui.screens.settings.ElevationProfileSettingsSheet
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.navigation.NavController
import fr.geotower.data.AnfrRepository
import fr.geotower.data.api.ElevationProfileApi
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.ui.components.SecureScreenEffect
import fr.geotower.data.models.AntenneDbEntity
import fr.geotower.data.models.FhLinkItem
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.PhysiqueEntity
import fr.geotower.data.models.TechniqueEntity
import fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo
import fr.geotower.ui.adaptive.adaptiveReadableWidth
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.ui.components.GeoTowerBreadcrumbItem
import fr.geotower.ui.components.GeoTowerNavigationBreadcrumbBar
import fr.geotower.ui.components.GeoTowerSwitch
import fr.geotower.ui.components.PageScrollEdgeButtons
import fr.geotower.ui.components.geoTowerFadingEdge
import fr.geotower.ui.components.pageScrollbar
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLogger
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.PageScrollPrefs
import fr.geotower.utils.OperatorLogos
import fr.geotower.utils.formatTechnologies
import fr.geotower.utils.isNetworkAvailable
import fr.geotower.utils.radioFrequencyLabel
import fr.geotower.utils.rememberNetworkAvailableState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.ui.res.stringResource
import fr.geotower.R

private const val TAG_ELEVATION_PROFILE = "GeoTowerLocation"

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ElevationProfileScreen(
    navController: NavController,
    repository: AnfrRepository,
    antennaId: String,
    isSplitScreen: Boolean = false,
    showBreadcrumb: Boolean = true,
    onCloseSplitScreen: () -> Unit = {},
    peerLat: Double? = null,
    peerLon: Double? = null,
    peerId: String? = null
) {
    val isFhPeerMode = peerLat != null && peerLon != null
    SecureScreenEffect(RemoteFeatureFlags.SecureScreens.ELEVATION_PROFILE)
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val themeMode by AppConfig.themeMode
    val useOneUi = AppConfig.useOneUiDesign
    val isSystemDark = isSystemInDarkTheme()
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemDark)
    val mainBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.background
    val cardBgColor = if (useOneUi) {
        if (isDark) Color(0xFF212121) else MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val blockShape = if (useOneUi) RoundedCornerShape(24.dp) else RoundedCornerShape(12.dp)

    var site by remember { mutableStateOf<LocalisationEntity?>(null) }
    var physique by remember { mutableStateOf<PhysiqueEntity?>(null) }
    var technique by remember { mutableStateOf<TechniqueEntity?>(null) }
    var stationMasks by remember { mutableStateOf<fr.geotower.data.db.StationMasksRow?>(null) }
    var localAntennes by remember(antennaId) { mutableStateOf<List<AntenneDbEntity>>(emptyList()) }
    var fhLinks by remember(antennaId) { mutableStateOf<List<FhLinkItem>>(emptyList()) }
    var selectedFhLinkIndex by remember(antennaId) { mutableStateOf(0) }
    var peerPhysique by remember { mutableStateOf<PhysiqueEntity?>(null) }
    var peerAntennes by remember { mutableStateOf<List<AntenneDbEntity>>(emptyList()) }
    var peerMetadataCache by remember(antennaId) { mutableStateOf<Map<String, Pair<PhysiqueEntity?, List<AntenneDbEntity>>>>(emptyMap()) }
    var isSiteLoading by remember { mutableStateOf(true) }
    var userLocation by remember { mutableStateOf<Location?>(null) }
    var profile by remember { mutableStateOf<ElevationProfileResult?>(null) }
    var isProfileLoading by remember { mutableStateOf(false) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var loadedProfileKey by remember { mutableStateOf<String?>(null) }
    var lastProfileRecalculationAtMillis by remember(antennaId) { mutableStateOf(0L) }
    var selectedFrequencyMHz by remember { mutableStateOf<Int?>(null) }
    var pendingProfilePoint by remember(antennaId) { mutableStateOf(loadPendingElevationProfilePoint(context, antennaId)) }
    var profileCalculationInfo by remember { mutableStateOf<ProfileCalculationInfo?>(null) }
    var savedProfilePrompt by remember { mutableStateOf<SavedElevationProfile?>(null) }
    var hasAnsweredSavedProfilePrompt by remember(antennaId) { mutableStateOf(false) }
    var isUsingSavedProfile by remember(antennaId) { mutableStateOf(false) }
    var includeObstacles by remember { mutableStateOf(loadElevationProfileIncludeObstacles(context)) }
    val safeBackNavigation = rememberSafeBackNavigation(navController, fallbackRoute = "site_detail/$antennaId")
    var showElevationSettings by remember { mutableStateOf(false) }
    val elevationSettingsSheetState = rememberModalBottomSheetState()

    fun handleBackNavigation() {
        if (isSplitScreen) {
            onCloseSplitScreen()
        } else {
            safeBackNavigation.navigateBack()
        }
    }

    BackHandler(enabled = isSplitScreen || !safeBackNavigation.isLocked) {
        handleBackNavigation()
    }

    val hasLocationPermission = remember {
        ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val isOnline = rememberNetworkAvailableState(context)

    LaunchedEffect(antennaId) {
        isSiteLoading = true
        val loaded = withContext(Dispatchers.IO) {
            loadProfileSite(context, repository, antennaId)
        }
        val loadedFhLinks = if (isFhPeerMode) {
            withContext(Dispatchers.IO) {
                repository.getFhLinksForStation(antennaId)
            }
        } else {
            emptyList()
        }
        val loadedLocalAntennes = if (isFhPeerMode) {
            withContext(Dispatchers.IO) {
                repository.getAntennesForCoverage(antennaId)
            }
        } else {
            emptyList()
        }
        site = loaded.site
        physique = loaded.physique
        technique = loaded.technique
        stationMasks = loaded.stationMasks
        localAntennes = loadedLocalAntennes
        fhLinks = loadedFhLinks
        if (loadedFhLinks.isNotEmpty()) {
            val matchedIndex = loadedFhLinks.indexOfFirst { link ->
                val target = resolveFhPeer(link, antennaId)
                when {
                    !peerId.isNullOrBlank() -> target.idAnfr.equals(peerId, ignoreCase = true)
                    peerLat != null && peerLon != null ->
                        abs(target.latitude - peerLat) < 0.0001 && abs(target.longitude - peerLon) < 0.0001
                    else -> false
                }
            }
            selectedFhLinkIndex = if (matchedIndex >= 0) matchedIndex else 0
        }
        isSiteLoading = false
    }

    val fhPeerTargets = remember(fhLinks, antennaId, isFhPeerMode, peerId, peerLat, peerLon) {
        if (!isFhPeerMode) {
            emptyList()
        } else if (fhLinks.isNotEmpty()) {
            fhLinks.map { link -> resolveFhPeer(link, antennaId) }
        } else {
            listOf(
                FhPeerTarget(
                    idAnfr = peerId.orEmpty(),
                    latitude = peerLat!!,
                    longitude = peerLon!!,
                    azimuthDeg = null,
                    distanceMeters = null,
                    operatorLabel = null
                )
            )
        }
    }
    val activeFhPeer = remember(fhPeerTargets, selectedFhLinkIndex) {
        fhPeerTargets.getOrNull(selectedFhLinkIndex) ?: fhPeerTargets.firstOrNull()
    }
    val savedProfileStorageKey = remember(antennaId, isFhPeerMode, activeFhPeer) {
        if (isFhPeerMode && !activeFhPeer?.idAnfr.isNullOrBlank()) {
            "${antennaId}_fh_${activeFhPeer!!.idAnfr}"
        } else {
            antennaId
        }
    }

    LaunchedEffect(isFhPeerMode, fhPeerTargets) {
        if (!isFhPeerMode || fhPeerTargets.isEmpty()) return@LaunchedEffect
        val missingIds = fhPeerTargets
            .map { it.idAnfr }
            .filter { it.isNotBlank() && it !in peerMetadataCache }
            .distinct()
        if (missingIds.isEmpty()) return@LaunchedEffect
        val fetched = withContext(Dispatchers.IO) {
            missingIds.associateWith { id ->
                repository.getPhysiqueByAnfr(id).firstOrNull() to
                    repository.getAntennesForCoverage(id)
            }
        }
        peerMetadataCache = peerMetadataCache + fetched
    }

    LaunchedEffect(isFhPeerMode, activeFhPeer?.idAnfr, peerMetadataCache) {
        val targetPeerId = activeFhPeer?.idAnfr?.takeIf { it.isNotBlank() }
        if (!isFhPeerMode || targetPeerId == null) {
            peerPhysique = null
            peerAntennes = emptyList()
            return@LaunchedEffect
        }
        val cached = peerMetadataCache[targetPeerId]
        if (cached != null) {
            peerPhysique = cached.first
            peerAntennes = cached.second
            return@LaunchedEffect
        }
        val (loadedPeerPhysique, loadedPeerAntennes) = withContext(Dispatchers.IO) {
            repository.getPhysiqueByAnfr(targetPeerId).firstOrNull() to
                repository.getAntennesForCoverage(targetPeerId)
        }
        peerPhysique = loadedPeerPhysique
        peerAntennes = loadedPeerAntennes
        peerMetadataCache = peerMetadataCache + (targetPeerId to (loadedPeerPhysique to loadedPeerAntennes))
    }

    val rawProfileFrequencies = remember(site, technique) {
        technique?.detailsFrequences?.takeIf { it.isNotBlank() } ?: site?.frequences
    }
    val availableFrequencies = remember(rawProfileFrequencies) {
        extractElevationProfileFrequencies(rawProfileFrequencies)
    }
    val antennaHeightsByFrequency = remember(rawProfileFrequencies) {
        extractElevationProfileAntennaHeightsByFrequency(rawProfileFrequencies)
    }

    LaunchedEffect(availableFrequencies) {
        if (selectedFrequencyMHz == null || selectedFrequencyMHz !in availableFrequencies) {
            selectedFrequencyMHz = availableFrequencies.firstOrNull()
        }
    }

    DisposableEffect(Unit) {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val locationListener = object : android.location.LocationListener {
            override fun onLocationChanged(location: Location) {
                userLocation = location
            }

            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
        }

        if (!isFhPeerMode && hasLocationPermission) {
            userLocation = getElevationLastKnownLocation(context)
            try {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, ELEVATION_PROFILE_RECALC_INTERVAL_MS, 2f, locationListener)
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, ELEVATION_PROFILE_RECALC_INTERVAL_MS, 2f, locationListener)
            } catch (e: Exception) {
                AppLogger.w(TAG_ELEVATION_PROFILE, "Elevation profile location updates could not start", e)
            }
        }

        onDispose {
            if (!isFhPeerMode) {
                locationManager.removeUpdates(locationListener)
            }
        }
    }

    LaunchedEffect(site, userLocation, isOnline, includeObstacles, activeFhPeer) {
        val currentSite = site ?: return@LaunchedEffect

        if (!isOnline) {
            isProfileLoading = false

            if (isUsingSavedProfile && profile != null) {
                return@LaunchedEffect
            }

            val savedProfile = loadSavedElevationProfile(context, savedProfileStorageKey)
            if (savedProfile != null && !hasAnsweredSavedProfilePrompt && savedProfilePrompt == null) {
                profile = null
                profileCalculationInfo = null
                profileError = null
                savedProfilePrompt = savedProfile
                return@LaunchedEffect
            }

            profile = null
            profileCalculationInfo = null
            profileError = if (pendingProfilePoint != null) PROFILE_ERROR_OFFLINE_PENDING else PROFILE_ERROR_OFFLINE
            return@LaunchedEffect
        }

        hasAnsweredSavedProfilePrompt = false
        savedProfilePrompt = null
        isUsingSavedProfile = false

        val pendingPoint = if (isFhPeerMode) null else pendingProfilePoint?.takeIf { it.antennaId == antennaId }
        val fromLatitude = if (isFhPeerMode) (activeFhPeer?.latitude ?: return@LaunchedEffect) else (pendingPoint?.fromLatitude ?: userLocation?.latitude ?: return@LaunchedEffect)
        val fromLongitude = if (isFhPeerMode) (activeFhPeer?.longitude ?: return@LaunchedEffect) else (pendingPoint?.fromLongitude ?: userLocation?.longitude ?: return@LaunchedEffect)
        val toLatitude = pendingPoint?.toLatitude ?: currentSite.latitude
        val toLongitude = pendingPoint?.toLongitude ?: currentSite.longitude

        val key = "${currentSite.idAnfr}:${(fromLatitude * 100000).roundToInt()}:${(fromLongitude * 100000).roundToInt()}:obs=$includeObstacles"
        if (loadedProfileKey == key) return@LaunchedEffect
        val now = System.currentTimeMillis()
        if (
            !isFhPeerMode &&
            pendingPoint == null &&
            lastProfileRecalculationAtMillis > 0L &&
            now - lastProfileRecalculationAtMillis < ELEVATION_PROFILE_RECALC_INTERVAL_MS
        ) {
            return@LaunchedEffect
        }

        loadedProfileKey = key
        lastProfileRecalculationAtMillis = now
        isProfileLoading = true
        profileError = null
        if (!isFhPeerMode) {
            profile = null
            profileCalculationInfo = null
        }

        if (isFhPeerMode) {
            delay(180L)
        }

        val result = withContext(Dispatchers.IO) {
            runCatching {
                fetchIgnElevationProfile(
                    fromLatitude = fromLatitude,
                    fromLongitude = fromLongitude,
                    toLatitude = toLatitude,
                    toLongitude = toLongitude,
                    includeObstacles = includeObstacles
                )
            }
        }

        result.onSuccess {
            profile = it
            val calculationInfo = ProfileCalculationInfo(
                calculatedAtMillis = System.currentTimeMillis(),
                fromLatitude = fromLatitude,
                fromLongitude = fromLongitude
            )
            profileCalculationInfo = calculationInfo
            saveElevationProfile(context, savedProfileStorageKey, it, calculationInfo)
            if (pendingPoint != null) {
                clearPendingElevationProfilePoint(context, antennaId)
                pendingProfilePoint = null
            }
        }.onFailure {
            profileError = if (isNetworkAvailable(context)) it.message ?: "" else PROFILE_ERROR_OFFLINE
        }
        isProfileLoading = false
    }

    val txtSiteDetailsTitle = stringResource(R.string.appstrings_site_detail_title)
    val txtElevationProfileTitle = stringResource(R.string.appstrings_elevation_profile_title)

    Scaffold(
        containerColor = mainBgColor,
        topBar = {
            Column(modifier = Modifier.background(mainBgColor)) {
                GeoTowerBackTopBar(
                    title = txtElevationProfileTitle,
                    onBack = { handleBackNavigation() },
                    backgroundColor = mainBgColor,
                    backEnabled = isSplitScreen || !safeBackNavigation.isLocked,
                    actions = {
                        fr.geotower.ui.components.PageCustomizationHint(
                            page = fr.geotower.utils.PageScrollPrefs.ELEVATION_PROFILE,
                            onOpenSettings = { showElevationSettings = true }
                        ) {
                            IconButton(onClick = { showElevationSettings = true }) {
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = stringResource(R.string.appstrings_coverage_settings_title)
                                )
                            }
                        }
                    }
                )
                if (showBreadcrumb) GeoTowerNavigationBreadcrumbBar(
                    navController = navController,
                    currentItem = GeoTowerBreadcrumbItem(
                        label = txtElevationProfileTitle,
                        icon = Icons.Default.Terrain,
                        key = "elevation_profile"
                    ),
                    currentRouteKeys = setOf("elevation_profile"),
                    impliedParentItems = if (isSplitScreen) {
                        listOf(
                            GeoTowerBreadcrumbItem(
                                label = txtSiteDetailsTitle,
                                icon = Icons.Default.Tag,
                                onClick = onCloseSplitScreen,
                                key = "site_detail"
                            )
                        )
                    } else {
                        emptyList()
                    },
                    onBackStackItemClick = {
                        if (isSplitScreen) onCloseSplitScreen()
                    },
                    backgroundColor = if (useOneUi) cardBgColor else MaterialTheme.colorScheme.surfaceContainer
                )
                if (showElevationSettings) {
                    ElevationProfileSettingsSheet(
                        onDismiss = { showElevationSettings = false },
                        sheetState = elevationSettingsSheetState,
                        useOneUi = useOneUi
                    )
                }
            }
        }
    ) { padding ->
        val scrollState = rememberScrollState()
        val bottomContentPadding = fr.geotower.ui.components.geoTowerBottomContentPadding()
        val contentModifier = Modifier
            .padding(top = padding.calculateTopPadding())
            .fillMaxSize()
            .background(mainBgColor)
            .padding(
                start = sizing.spacing(16.dp),
                top = sizing.spacing(16.dp),
                end = sizing.spacing(16.dp),
                bottom = sizing.spacing(16.dp) + bottomContentPadding
            )

        val isOfflineProfileError = profileError == PROFILE_ERROR_OFFLINE
        val isPendingProfileError = profileError == PROFILE_ERROR_OFFLINE_PENDING
        val canSaveProfileForLater = isOfflineProfileError && hasLocationPermission && userLocation != null && site != null

        when {
            isSiteLoading || (!isFhPeerMode && isProfileLoading) -> {
                ProfileLoadingCard(
                    message = stringResource(R.string.appstrings_elevation_profile_loading),
                    detail = if (isFhPeerMode) {
                        stringResource(R.string.appstrings_elevation_profile_fh_calculation_in_progress)
                    } else {
                        stringResource(R.string.appstrings_elevation_profile_calculation_in_progress)
                    },
                    bgColor = cardBgColor,
                    shape = blockShape,
                    modifier = contentModifier
                )
            }
            site == null -> {
                ProfileMessageCard(
                    message = stringResource(R.string.appstrings_elevation_profile_no_site),
                    bgColor = cardBgColor,
                    shape = blockShape,
                    modifier = contentModifier,
                    icon = Icons.Default.Terrain
                )
            }
            !isFhPeerMode && (isOfflineProfileError || isPendingProfileError) -> {
                ProfileMessageCard(
                    message = if (isPendingProfileError) stringResource(R.string.appstrings_elevation_profile_pending_saved_title) else stringResource(R.string.appstrings_elevation_profile_offline_title),
                    bgColor = cardBgColor,
                    shape = blockShape,
                    modifier = contentModifier,
                    detail = when {
                        isPendingProfileError -> stringResource(R.string.appstrings_elevation_profile_pending_saved_detail)
                        canSaveProfileForLater -> stringResource(R.string.appstrings_elevation_profile_offline_save_detail)
                        else -> stringResource(R.string.appstrings_elevation_profile_offline_detail)
                    },
                    icon = Icons.Default.CloudOff,
                    actionLabel = if (canSaveProfileForLater) stringResource(R.string.appstrings_elevation_profile_save_for_later) else null,
                    onActionClick = if (canSaveProfileForLater) {
                        {
                            val currentLocation = userLocation
                            val currentSite = site
                            if (currentLocation != null && currentSite != null) {
                                pendingProfilePoint = savePendingElevationProfilePoint(
                                    context = context,
                                    antennaId = antennaId,
                                    fromLocation = currentLocation,
                                    site = currentSite
                                )
                                profileError = PROFILE_ERROR_OFFLINE_PENDING
                            }
                        }
                    } else null
                )
            }
            !isFhPeerMode && (!hasLocationPermission || userLocation == null) -> {
                ProfileMessageCard(
                    message = stringResource(R.string.appstrings_elevation_profile_no_location),
                    bgColor = cardBgColor,
                    shape = blockShape,
                    modifier = contentModifier,
                    icon = Icons.Default.Terrain
                )
            }
            !isFhPeerMode && profileError != null -> {
                ProfileMessageCard(
                    message = stringResource(R.string.appstrings_elevation_profile_error),
                    bgColor = cardBgColor,
                    shape = blockShape,
                    modifier = contentModifier,
                    icon = Icons.Default.Terrain
                )
            }
            isFhPeerMode || profile != null -> {
                val adaptiveInfo = LocalGeoTowerAdaptiveInfo.current
                val density = LocalDensity.current
                BoxWithConstraints(modifier = contentModifier) {
                    val useTwoPane = isFhPeerMode && (
                        maxWidth >= 600.dp ||
                            ((adaptiveInfo.isBookPosture || adaptiveInfo.isSeparatingFold) && maxWidth >= 520.dp)
                        )
                    val currentProfile = profile
                    val frequency = selectedFrequencyMHz ?: DEFAULT_ELEVATION_PROFILE_FREQUENCY_MHZ
                    val selectedAntennaHeight = if (isFhPeerMode) null else antennaHeightsByFrequency[frequency]
                    val localFhAntennaHeight = remember(isFhPeerMode, localAntennes, activeFhPeer) {
                        if (isFhPeerMode) resolveFhAntennaHeight(localAntennes, activeFhPeer?.azimuthDeg) else null
                    }
                    val remoteFhAntennaHeight = remember(isFhPeerMode, peerAntennes, activeFhPeer) {
                        if (isFhPeerMode) {
                            val reverseAzimuth = activeFhPeer?.azimuthDeg?.let { (it + 180.0) % 360.0 }
                            resolveFhAntennaHeight(peerAntennes, reverseAzimuth)
                        } else {
                            null
                        }
                    }
                    val effectiveEndHeight = if (isFhPeerMode) {
                        localFhAntennaHeight ?: physique?.hauteur
                    } else {
                        selectedAntennaHeight ?: physique?.hauteur
                    }
                    val effectiveStartHeight = if (isFhPeerMode) {
                        remoteFhAntennaHeight ?: peerPhysique?.hauteur
                    } else {
                        null
                    }
                    val supportHeight = effectiveEndHeight ?: 0.0
                    val startHeightOffset = if (isFhPeerMode) (effectiveStartHeight ?: 0.0) else USER_EYE_HEIGHT_METERS
                    val obstruction = remember(currentProfile, supportHeight, startHeightOffset) {
                        currentProfile?.let { calculateLineObstruction(it, supportHeight, startHeightOffset) } ?: 0.0
                    }
                    val fresnelObstruction = remember(currentProfile, supportHeight, frequency, isFhPeerMode) {
                        if (isFhPeerMode || currentProfile == null) 0.0 else calculateFresnelObstruction(currentProfile, supportHeight, frequency)
                    }
                    val headerDistanceMeters = if (isFhPeerMode) {
                        activeFhPeer?.distanceMeters?.takeIf { it > 0 }?.toFloat() ?: currentProfile?.distanceMeters
                    } else {
                        currentProfile?.distanceMeters
                    }

                    @Composable
                    fun ChartContent() {
                        if (isProfileLoading) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        when {
                            isOfflineProfileError || isPendingProfileError -> {
                                ProfileMessageCard(
                                    message = if (isPendingProfileError) stringResource(R.string.appstrings_elevation_profile_pending_saved_title) else stringResource(R.string.appstrings_elevation_profile_offline_title),
                                    bgColor = cardBgColor,
                                    shape = blockShape,
                                    modifier = Modifier.fillMaxWidth(),
                                    detail = stringResource(R.string.appstrings_elevation_profile_offline_detail),
                                    icon = Icons.Default.CloudOff
                                )
                            }
                            profileError != null -> {
                                ProfileMessageCard(
                                    message = stringResource(R.string.appstrings_elevation_profile_error),
                                    bgColor = cardBgColor,
                                    shape = blockShape,
                                    modifier = Modifier.fillMaxWidth(),
                                    icon = Icons.Default.Terrain
                                )
                            }
                            currentProfile != null -> {
                                if (includeObstacles && !currentProfile.obstaclesIncluded) {
                                    Text(
                                        text = stringResource(R.string.appstrings_elevation_profile_obstacles_unavailable),
                                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                } else if (currentProfile.obstaclesIncluded) {
                                    Text(
                                        text = stringResource(R.string.appstrings_elevation_profile_obstacles_active),
                                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                ElevationProfileChart(
                                    profile = currentProfile,
                                    supportHeightMeters = supportHeight,
                                    frequencyMHz = frequency,
                                    startHeightOffsetMeters = startHeightOffset,
                                    showFresnel = !isFhPeerMode,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(sizing.component(260.dp))
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(sizing.component(260.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.appstrings_elevation_profile_loading),
                                        style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    @Composable
                    fun StatsContent() {
                        if (isFhPeerMode || (currentProfile != null && !isOfflineProfileError && !isPendingProfileError && profileError == null)) {
                            val readyProfile = if (!isOfflineProfileError && !isPendingProfileError && profileError == null) currentProfile else null
                            ProfileStatsCard(
                                profile = readyProfile,
                                calculationInfo = if (readyProfile != null) profileCalculationInfo else null,
                                supportHeight = effectiveEndHeight,
                                startSupportHeight = effectiveStartHeight,
                                endHeightIsAntenna = localFhAntennaHeight != null,
                                startHeightIsAntenna = remoteFhAntennaHeight != null,
                                isFhPeerMode = isFhPeerMode,
                                fhPeer = activeFhPeer,
                                obstructionMeters = if (readyProfile != null) obstruction else null,
                                fresnelObstructionMeters = fresnelObstruction,
                                frequencyMHz = frequency,
                                cardBgColor = cardBgColor,
                                blockShape = blockShape,
                                stationId = antennaId
                            )
                        }
                    }

                    if (useTwoPane) {
                        val leftFraction = if (adaptiveInfo.isBookPosture || adaptiveInfo.isSeparatingFold) {
                            adaptiveInfo.preferredLeftPaneFraction(0.46f)
                        } else {
                            0.46f
                        }
                        val rightFraction = (1f - leftFraction).coerceAtLeast(0.3f)
                        val hingeSpacer = with(density) { adaptiveInfo.hingeThicknessPx.coerceAtLeast(0).toDp() }
                        val leftScrollState = rememberScrollState()

                        Row(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .weight(leftFraction)
                                    .fillMaxHeight()
                                    .verticalScroll(leftScrollState),
                                verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
                            ) {
                                site?.let { currentSite ->
                                    ElevationProfileOperatorBanner(
                                        site = currentSite,
                                        technique = technique,
                                        stationMasks = stationMasks,
                                        bgColor = cardBgColor,
                                        shape = blockShape
                                    )
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = blockShape,
                                    colors = CardDefaults.cardColors(containerColor = cardBgColor)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(sizing.spacing(16.dp)),
                                        verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Terrain, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(sizing.spacing(12.dp)))
                                            Text(
                                                text = "${stringResource(R.string.appstrings_elevation_profile_distance)} ${headerDistanceMeters?.let { formatElevationProfileDistance(it) } ?: "--"}",
                                                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        FhLinkSelector(
                                            peers = fhPeerTargets,
                                            selectedIndex = selectedFhLinkIndex,
                                            onPeerSelected = { newIndex ->
                                                if (newIndex != selectedFhLinkIndex) {
                                                    selectedFhLinkIndex = newIndex
                                                    loadedProfileKey = null
                                                    lastProfileRecalculationAtMillis = 0L
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(maxOf(hingeSpacer, sizing.spacing(16.dp))))

                            Box(
                                modifier = Modifier
                                    .weight(rightFraction)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .geoTowerFadingEdge(scrollState)
                                        .pageScrollbar(PageScrollPrefs.ELEVATION_PROFILE, scrollState)
                                        .verticalScroll(scrollState),
                                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
                                ) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = blockShape,
                                        colors = CardDefaults.cardColors(containerColor = cardBgColor)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(sizing.spacing(16.dp)),
                                            verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
                                        ) {
                                            ObstaclesToggle(
                                                checked = includeObstacles,
                                                onCheckedChange = { newValue ->
                                                    includeObstacles = newValue
                                                    saveElevationProfileIncludeObstacles(context, newValue)
                                                    loadedProfileKey = null
                                                    lastProfileRecalculationAtMillis = 0L
                                                }
                                            )
                                            ChartContent()
                                        }
                                    }
                                    StatsContent()
                                    fr.geotower.ui.components.PageCustomizationFooter(onClick = { showElevationSettings = true })
                                }
                                PageScrollEdgeButtons(PageScrollPrefs.ELEVATION_PROFILE, scrollState)
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .adaptiveReadableWidth()
                                    .geoTowerFadingEdge(scrollState)
                                    .pageScrollbar(PageScrollPrefs.ELEVATION_PROFILE, scrollState)
                                    .verticalScroll(scrollState),
                                verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
                            ) {
                                site?.let { currentSite ->
                                    ElevationProfileOperatorBanner(
                                        site = currentSite,
                                        technique = technique,
                                        stationMasks = stationMasks,
                                        bgColor = cardBgColor,
                                        shape = blockShape
                                    )
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = blockShape,
                                    colors = CardDefaults.cardColors(containerColor = cardBgColor)
                                ) {
                                    Column(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Terrain, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(sizing.spacing(12.dp)))
                                            Text(
                                                text = "${stringResource(R.string.appstrings_elevation_profile_distance)} ${headerDistanceMeters?.let { formatElevationProfileDistance(it) } ?: "--"}",
                                                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (isFhPeerMode) {
                                            FhLinkSelector(
                                                peers = fhPeerTargets,
                                                selectedIndex = selectedFhLinkIndex,
                                                onPeerSelected = { newIndex ->
                                                    if (newIndex != selectedFhLinkIndex) {
                                                        selectedFhLinkIndex = newIndex
                                                        loadedProfileKey = null
                                                        lastProfileRecalculationAtMillis = 0L
                                                    }
                                                }
                                            )
                                        } else {
                                            FrequencySelector(
                                                frequencies = availableFrequencies,
                                                selectedFrequencyMHz = frequency,
                                                onFrequencySelected = { selectedFrequencyMHz = it }
                                            )
                                        }
                                        ObstaclesToggle(
                                            checked = includeObstacles,
                                            onCheckedChange = { newValue ->
                                                includeObstacles = newValue
                                                saveElevationProfileIncludeObstacles(context, newValue)
                                                // Force un recalcul immédiat malgré l'anti-rebond GPS.
                                                loadedProfileKey = null
                                                lastProfileRecalculationAtMillis = 0L
                                            }
                                        )
                                        ChartContent()
                                    }
                                }
                                StatsContent()
                                fr.geotower.ui.components.PageCustomizationFooter(onClick = { showElevationSettings = true })
                            }
                            PageScrollEdgeButtons(PageScrollPrefs.ELEVATION_PROFILE, scrollState)
                        }
                    }
                }
            }
            else -> {
                ProfileMessageCard(
                    message = stringResource(R.string.appstrings_elevation_profile_error),
                    bgColor = cardBgColor,
                    shape = blockShape,
                    modifier = contentModifier,
                    icon = Icons.Default.Terrain
                )
            }
        }
    }

    savedProfilePrompt?.let { savedProfile ->
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = {
                hasAnsweredSavedProfilePrompt = true
                savedProfilePrompt = null
                profile = null
                profileCalculationInfo = null
                profileError = if (pendingProfilePoint != null) PROFILE_ERROR_OFFLINE_PENDING else PROFILE_ERROR_OFFLINE
            },
            title = { Text(stringResource(R.string.appstrings_elevation_profile_saved_dialog_title)) },
            text = { Text(stringResource(R.string.appstrings_elevation_profile_saved_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        hasAnsweredSavedProfilePrompt = true
                        isUsingSavedProfile = true
                        profile = savedProfile.profile
                        profileCalculationInfo = savedProfile.calculationInfo
                        profileError = null
                        savedProfilePrompt = null
                    }
                ) {
                    Text(stringResource(R.string.appstrings_elevation_profile_saved_dialog_show))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        hasAnsweredSavedProfilePrompt = true
                        isUsingSavedProfile = false
                        profile = null
                        profileCalculationInfo = null
                        profileError = if (pendingProfilePoint != null) PROFILE_ERROR_OFFLINE_PENDING else PROFILE_ERROR_OFFLINE
                        savedProfilePrompt = null
                    }
                ) {
                    Text(stringResource(R.string.appstrings_elevation_profile_saved_dialog_hide))
                }
            }
        )
    }
}

@Composable
private fun ElevationProfileOperatorBanner(
    site: LocalisationEntity,
    technique: TechniqueEntity?,
    stationMasks: fr.geotower.data.db.StationMasksRow? = null,
    bgColor: Color,
    shape: RoundedCornerShape
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val unknown = stringResource(R.string.appstrings_unknown)
    val operatorName = site.operateur?.trim()?.takeIf { it.isNotEmpty() } ?: unknown
    val operatorColor = OperatorColors.keyFor(operatorName)
        ?.let { Color(OperatorColors.colorArgbForKey(it)) }
        ?: MaterialTheme.colorScheme.primary
    val logoRes = OperatorLogos.drawableRes(operatorName)
    val isNonMobileSite = stationMasks?.let { (it.serviceMask and 1) == 0 && (it.serviceMask and 1.inv()) != 0 } == true
    val nonMobileServiceMask = if (isNonMobileSite) ((stationMasks?.serviceMask ?: 0) ushr 1) else 0
    val technologies = formatTechnologies(
        technique?.technologies?.takeIf { it.isNotBlank() } ?: site.frequences,
        unknown
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sizing.spacing(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (logoRes != null) {
                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = null,
                    modifier = Modifier
                        .size(sizing.component(72.dp))
                        .clip(RoundedCornerShape(8.dp))
                )
            } else if (isNonMobileSite) {
                Box(
                    modifier = Modifier
                        .size(sizing.component(72.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.62f)),
                    contentAlignment = Alignment.Center
                ) {
                    fr.geotower.ui.components.RadioUsageIcon(
                        serviceMask = nonMobileServiceMask,
                        systemMask = stationMasks?.systemMask ?: 0,
                        size = 44.dp
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(sizing.component(72.dp))
                        .background(operatorColor, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = operatorName.take(1).uppercase().ifBlank { "?" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = sizing.text(26.sp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(sizing.spacing(16.dp)))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = operatorName,
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
                Text(
                    text = technologies,
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
                Text(
                    text = "ANFR ${site.idAnfr}",
                    style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                    color = operatorColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun ProfileLoadingCard(
    message: String,
    detail: String,
    bgColor: Color,
    shape: RoundedCornerShape,
    modifier: Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Card(
        modifier = modifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LoadingIndicator(modifier = Modifier.size(sizing.component(56.dp)))
            Spacer(Modifier.height(sizing.spacing(16.dp)))
            Text(
                message,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
            Text(
                detail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ProfileMessageCard(
    message: String,
    bgColor: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier.fillMaxWidth(),
    detail: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Card(
        modifier = modifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(sizing.component(48.dp))
                )
                Spacer(Modifier.height(sizing.spacing(16.dp)))
            }
            Text(
                message,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            if (!detail.isNullOrBlank()) {
                Spacer(Modifier.height(sizing.spacing(12.dp)))
                Text(
                    detail,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            if (actionLabel != null && onActionClick != null) {
                Spacer(Modifier.height(sizing.spacing(20.dp)))
                Button(onClick = onActionClick) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun ProfileStatsCard(
    profile: ElevationProfileResult?,
    calculationInfo: ProfileCalculationInfo?,
    supportHeight: Double?,
    startSupportHeight: Double? = null,
    endHeightIsAntenna: Boolean = false,
    startHeightIsAntenna: Boolean = false,
    isFhPeerMode: Boolean = false,
    fhPeer: FhPeerTarget? = null,
    obstructionMeters: Double?,
    fresnelObstructionMeters: Double,
    frequencyMHz: Int,
    cardBgColor: Color,
    blockShape: RoundedCornerShape,
    /** Station du profil : la copie des coordonnées doit pouvoir rouvrir sa fiche. */
    stationId: String? = null
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val gpsCopyLabel = stringResource(R.string.appstrings_gps_coords_copy)
    val coordsCopied = stringResource(R.string.appstrings_coords_copied)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = blockShape,
        colors = CardDefaults.cardColors(containerColor = cardBgColor)
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
            val startOffsetMeters = if (isFhPeerMode) (startSupportHeight ?: 0.0) else USER_EYE_HEIGHT_METERS
            val startHeightMeters = profile?.points?.firstOrNull()?.let { it.elevation + startOffsetMeters }
            val arrivalHeightMeters = supportHeight?.let { h -> profile?.points?.lastOrNull()?.let { it.elevation + h } }
            if (isFhPeerMode && fhPeer != null) {
                if (fhPeer.idAnfr.isNotBlank()) {
                    ProfileInfoRow(
                        label = stringResource(R.string.appstrings_elevation_profile_fh_peer_label),
                        value = "ANFR ${fhPeer.idAnfr}"
                    )
                }
                fhPeer.azimuthDeg?.let { az ->
                    ProfileInfoRow(
                        label = stringResource(R.string.appstrings_elevation_profile_fh_azimuth_label),
                        value = "${az.roundToInt()}°"
                    )
                }
                ProfileInfoRow(
                    label = stringResource(
                        if (startHeightIsAntenna) R.string.appstrings_elevation_profile_fh_start_antenna_height
                        else R.string.appstrings_elevation_profile_fh_start_support_height
                    ),
                    value = startSupportHeight?.let { "${it.roundToInt()} m" } ?: "--",
                    detail = stringResource(
                        if (startHeightIsAntenna) R.string.appstrings_elevation_profile_fh_start_antenna_height_detail
                        else R.string.appstrings_elevation_profile_fh_start_support_height_detail
                    )
                )
                ProfileInfoRow(
                    label = stringResource(
                        if (endHeightIsAntenna) R.string.appstrings_elevation_profile_fh_end_antenna_height
                        else R.string.appstrings_elevation_profile_fh_end_support_height
                    ),
                    value = supportHeight?.let { "${it.roundToInt()} m" } ?: "--",
                    detail = stringResource(
                        if (endHeightIsAntenna) R.string.appstrings_elevation_profile_fh_end_antenna_height_detail
                        else R.string.appstrings_elevation_profile_fh_end_support_height_detail
                    )
                )
                ProfileInfoRow(
                    label = stringResource(R.string.appstrings_elevation_profile_start_altitude),
                    value = startHeightMeters?.let { "${it.roundToInt()} m" } ?: "--",
                    detail = stringResource(R.string.appstrings_elevation_profile_fh_start_altitude_detail)
                )
                ProfileInfoRow(
                    label = stringResource(R.string.appstrings_elevation_profile_site_altitude),
                    value = arrivalHeightMeters?.let { "${it.roundToInt()} m" } ?: "--",
                    detail = stringResource(R.string.appstrings_elevation_profile_fh_site_altitude_detail)
                )
            } else {
                ProfileInfoRow(
                    label = stringResource(R.string.appstrings_elevation_profile_support_height),
                    value = supportHeight?.let { "${it.roundToInt()} m" } ?: "--",
                    detail = stringResource(R.string.appstrings_elevation_profile_support_height_detail)
                )
                ProfileInfoRow(
                    label = stringResource(R.string.appstrings_elevation_profile_start_altitude),
                    value = startHeightMeters?.let { "${it.roundToInt()} m" } ?: "--",
                    detail = stringResource(R.string.appstrings_elevation_profile_start_altitude_detail)
                )
                ProfileInfoRow(
                    label = stringResource(R.string.appstrings_elevation_profile_site_altitude),
                    value = arrivalHeightMeters?.let { "${it.roundToInt()} m" } ?: "--",
                    detail = stringResource(R.string.appstrings_elevation_profile_site_altitude_detail)
                )
                ProfileInfoRow(stringResource(R.string.appstrings_elevation_profile_frequency), radioFrequencyLabel(frequencyMHz))
            }
            calculationInfo?.let { info ->
                val gpsValue = formatProfileGps(info.fromLatitude, info.fromLongitude)
                ProfileInfoRow(stringResource(R.string.appstrings_elevation_profile_calculated_at), formatProfileCalculationTime(info.calculatedAtMillis))
                ProfileInfoColumn(
                    label = if (isFhPeerMode) {
                        stringResource(R.string.appstrings_elevation_profile_fh_peer_coords)
                    } else {
                        stringResource(R.string.appstrings_elevation_profile_used_gps)
                    },
                    value = gpsValue,
                    onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText(gpsCopyLabel, gpsValue))
                        // Ces coordonnées sont le point de départ du calcul, pas celles du site :
                        // on ne les repose donc pas comme position de l'entrée.
                        ShareHistoryStore.recordFieldCopy(
                            context = context,
                            field = ShareHistoryStore.FIELD_GPS,
                            value = gpsValue,
                            stationId = stationId
                        )
                        Toast.makeText(context, coordsCopied, Toast.LENGTH_SHORT).show()
                    }
                )
            }

            if (obstructionMeters != null) {
                val lineStatus = if (obstructionMeters <= 0.0) {
                    if (isFhPeerMode) {
                        stringResource(R.string.appstrings_elevation_profile_fh_line_clear)
                    } else {
                        stringResource(R.string.appstrings_elevation_profile_line_clear)
                    }
                } else {
                    "${stringResource(R.string.appstrings_elevation_profile_line_blocked)} (+${String.format(Locale.US, "%.1f", obstructionMeters)} m)"
                }
                ProfileInfoColumn(stringResource(R.string.appstrings_elevation_profile_direct_line_label), lineStatus)
            }

            if (!isFhPeerMode) {
                val fresnelStatus = if (fresnelObstructionMeters <= 0.0) {
                    stringResource(R.string.appstrings_elevation_profile_fresnel_clear)
                } else {
                    "${stringResource(R.string.appstrings_elevation_profile_fresnel_blocked)} (+${String.format(Locale.US, "%.1f", fresnelObstructionMeters)} m)"
                }
                ProfileInfoColumn(stringResource(R.string.appstrings_elevation_profile_fresnel_label), fresnelStatus)
            }
            Text(
                text = stringResource(R.string.appstrings_elevation_profile_ign_source),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = sizing.spacing(6.dp))
            )
            if (!isFhPeerMode) {
                Text(
                    text = stringResource(R.string.appstrings_elevation_profile_fresnel_explanation),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = sizing.spacing(2.dp))
                )
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String, detail: String? = null) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(sizing.spacing(3.dp))) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                modifier = Modifier.weight(1f),
                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End
            )
        }
        if (!detail.isNullOrBlank()) {
            Text(
                detail,
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun ProfileInfoColumn(label: String, value: String, onCopy: (() -> Unit)? = null) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(sizing.spacing(3.dp))) {
            Text(label, style = sizing.textStyle(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (onCopy != null) {
            IconButton(onClick = onCopy, modifier = Modifier.size(sizing.component(32.dp))) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = stringResource(R.string.appstrings_copy),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(sizing.component(18.dp))
                )
            }
        }
    }
}

@Composable
private fun FhLinkSelector(
    peers: List<FhPeerTarget>,
    selectedIndex: Int,
    onPeerSelected: (Int) -> Unit
) {
    if (peers.isEmpty()) return
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val hasAzimuths = remember(peers) { peers.any { it.azimuthDeg != null && it.azimuthDeg.isFinite() } }
    Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
        Text(
            text = stringResource(R.string.appstrings_elevation_profile_fh_select_link),
            style = sizing.textStyle(MaterialTheme.typography.labelLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (hasAzimuths) {
            FhAzimuthPickerDiagram(
                peers = peers,
                selectedIndex = selectedIndex,
                onPeerSelected = onPeerSelected,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sizing.component(280.dp))
            )
            Text(
                text = stringResource(R.string.appstrings_elevation_profile_fh_tap_azimuth_hint),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
        ) {
            peers.forEachIndexed { index, peer ->
                val parts = buildList {
                    if (peer.idAnfr.isNotBlank()) add(peer.idAnfr) else add("#${index + 1}")
                    peer.distanceMeters?.takeIf { it > 0 }?.let {
                        add(formatElevationProfileDistance(it.toFloat()))
                    }
                    peer.azimuthDeg?.let { add("${it.roundToInt()}°") }
                }
                FilterChip(
                    selected = index == selectedIndex,
                    onClick = { onPeerSelected(index) },
                    label = { Text(parts.joinToString(" · ")) }
                )
            }
        }
    }
}

@Composable
private fun FhAzimuthPickerDiagram(
    peers: List<FhPeerTarget>,
    selectedIndex: Int,
    onPeerSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
    val unselectedDotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val ringColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.40f)
    val tickColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val selectedTextColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(peers) {
                    detectTapGestures { tapOffset ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = (minOf(size.width, size.height) / 2f) - 42.dp.toPx()
                        if (maxRadius <= 0f) return@detectTapGestures
                        val hitThreshold = 42.dp.toPx()

                        var bestIndex: Int? = null
                        var bestDistance = Float.MAX_VALUE

                        peers.forEachIndexed { index, peer ->
                            val az = peer.azimuthDeg?.takeIf { it.isFinite() } ?: return@forEachIndexed
                            val rad = Math.toRadians(az - 90.0)
                            val end = Offset(
                                center.x + (cos(rad) * maxRadius).toFloat(),
                                center.y + (sin(rad) * maxRadius).toFloat()
                            )
                            val distToSegment = pointToSegmentDistance(tapOffset, center, end)
                            val distToEnd = hypot(tapOffset.x - end.x, tapOffset.y - end.y)
                            val score = minOf(distToSegment, distToEnd)
                            if (score < bestDistance && score <= hitThreshold) {
                                bestDistance = score
                                bestIndex = index
                            }
                        }

                        bestIndex?.let { onPeerSelected(it) }
                    }
                }
                .pointerInput(peers) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            findNearestPeerByAngle(startOffset, center, peers)?.let(onPeerSelected)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val center = Offset(size.width / 2f, size.height / 2f)
                            findNearestPeerByAngle(change.position, center, peers)?.let(onPeerSelected)
                        }
                    )
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = (minOf(size.width, size.height) / 2f) - 42.dp.toPx()
            if (maxRadius <= 0f) return@Canvas

            // Single outer circle (all FH nodes lie on this exact diameter)
            drawCircle(color = ringColor, radius = maxRadius, center = center, style = Stroke(width = 1.4.dp.toPx()))

            // Subtle crosshairs + 30° tick marks inside the ring
            drawLine(tickColor, Offset(center.x - maxRadius, center.y), Offset(center.x + maxRadius, center.y), strokeWidth = 1.dp.toPx())
            drawLine(tickColor, Offset(center.x, center.y - maxRadius), Offset(center.x, center.y + maxRadius), strokeWidth = 1.dp.toPx())
            for (deg in 0 until 360 step 30) {
                val rad = Math.toRadians(deg - 90.0)
                val inner = maxRadius - if (deg % 90 == 0) 8.dp.toPx() else 4.dp.toPx()
                drawLine(
                    color = ringColor,
                    start = Offset(center.x + (cos(rad) * inner).toFloat(), center.y + (sin(rad) * inner).toFloat()),
                    end = Offset(center.x + (cos(rad) * maxRadius).toFloat(), center.y + (sin(rad) * maxRadius).toFloat()),
                    strokeWidth = if (deg % 90 == 0) 1.5.dp.toPx() else 1.dp.toPx()
                )
            }

            // Cardinal labels cleanly tucked inside the ring so they never overlap azimuth labels
            val cardinalPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = labelColor.copy(alpha = 0.7f).toArgb()
                textSize = 10.dp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            val cardinalRadius = maxRadius - 18.dp.toPx()
            drawContext.canvas.nativeCanvas.drawText("N", center.x, center.y - cardinalRadius + 4.dp.toPx(), cardinalPaint)
            drawContext.canvas.nativeCanvas.drawText("180°", center.x, center.y + cardinalRadius + 4.dp.toPx(), cardinalPaint)
            drawContext.canvas.nativeCanvas.drawText("90°", center.x + cardinalRadius - 2.dp.toPx(), center.y + 4.dp.toPx(), cardinalPaint)
            drawContext.canvas.nativeCanvas.drawText("270°", center.x - cardinalRadius + 2.dp.toPx(), center.y + 4.dp.toPx(), cardinalPaint)

            // Draw unselected spokes first, then selected spoke on top
            val orderedIndices = peers.indices.sortedBy { if (it == selectedIndex) 1 else 0 }
            val azTextPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val placedLabelPositions = mutableListOf<Offset>()
            val minLabelSpacingPx = 28.dp.toPx()

            // Reserve selected label position first so it always renders clearly
            peers.getOrNull(selectedIndex)?.azimuthDeg?.takeIf { it.isFinite() }?.let { selAz ->
                val rad = Math.toRadians(selAz - 90.0)
                val labelR = maxRadius + 20.dp.toPx()
                placedLabelPositions += Offset(
                    center.x + (cos(rad) * labelR).toFloat(),
                    center.y + (sin(rad) * labelR).toFloat()
                )
            }

            orderedIndices.forEach { index ->
                val peer = peers[index]
                val az = peer.azimuthDeg?.takeIf { it.isFinite() } ?: return@forEach
                val isSelected = index == selectedIndex
                val rad = Math.toRadians(az - 90.0)
                val end = Offset(
                    center.x + (cos(rad) * maxRadius).toFloat(),
                    center.y + (sin(rad) * maxRadius).toFloat()
                )

                drawLine(
                    color = if (isSelected) primaryColor else unselectedColor,
                    start = center,
                    end = end,
                    strokeWidth = if (isSelected) 3.2.dp.toPx() else 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                if (isSelected) {
                    drawCircle(color = primaryColor.copy(alpha = 0.22f), radius = 13.dp.toPx(), center = end)
                    drawCircle(color = primaryColor, radius = 7.dp.toPx(), center = end)
                    drawCircle(color = onPrimaryColor, radius = 2.8.dp.toPx(), center = end)
                } else {
                    drawCircle(color = unselectedDotColor, radius = 4.5.dp.toPx(), center = end)
                }

                val labelR = maxRadius + if (isSelected) 20.dp.toPx() else 17.dp.toPx()
                val textPos = Offset(
                    center.x + (cos(rad) * labelR).toFloat(),
                    center.y + (sin(rad) * labelR).toFloat()
                )
                val canDrawLabel = isSelected || placedLabelPositions.none { existing ->
                    hypot(existing.x - textPos.x, existing.y - textPos.y) < minLabelSpacingPx
                }
                if (canDrawLabel) {
                    if (!isSelected) {
                        placedLabelPositions += textPos
                    }
                    azTextPaint.color = (if (isSelected) selectedTextColor else labelColor).toArgb()
                    azTextPaint.textSize = if (isSelected) 12.dp.toPx() else 10.dp.toPx()
                    azTextPaint.isFakeBoldText = isSelected
                    drawContext.canvas.nativeCanvas.drawText("${az.roundToInt()}°", textPos.x, textPos.y + 4.dp.toPx(), azTextPaint)
                }
            }

            // Center site dot
            drawCircle(color = onPrimaryColor, radius = 6.5.dp.toPx(), center = center)
            drawCircle(color = primaryColor, radius = 4.5.dp.toPx(), center = center)
        }
    }
}

private fun findNearestPeerByAngle(
    pointer: Offset,
    center: Offset,
    peers: List<FhPeerTarget>
): Int? {
    val dx = pointer.x - center.x
    val dy = pointer.y - center.y
    // Ignore tiny jitters right at the center dot
    if (hypot(dx, dy) < 12f) return null
    val rawDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0
    val pointerAz = ((rawDeg % 360.0) + 360.0) % 360.0

    var bestIndex: Int? = null
    var bestDiff = Double.MAX_VALUE
    peers.forEachIndexed { index, peer ->
        val az = peer.azimuthDeg?.takeIf { it.isFinite() } ?: return@forEachIndexed
        val normalizedAz = ((az % 360.0) + 360.0) % 360.0
        val diff = abs(normalizedAz - pointerAz)
        val circularDiff = minOf(diff, 360.0 - diff)
        if (circularDiff < bestDiff) {
            bestDiff = circularDiff
            bestIndex = index
        }
    }
    return bestIndex
}

private fun hypot(dx: Float, dy: Float): Float = sqrt(dx * dx + dy * dy)

private fun pointToSegmentDistance(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 0.0001f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * dx
    val projY = a.y + t * dy
    return hypot(p.x - projX, p.y - projY)
}

@Composable
private fun FrequencySelector(
    frequencies: List<Int>,
    selectedFrequencyMHz: Int,
    onFrequencySelected: (Int) -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
    ) {
        frequencies.forEach { frequency ->
            FilterChip(
                selected = frequency == selectedFrequencyMHz,
                onClick = { onFrequencySelected(frequency) },
                label = { Text(formatFrequencyLabel(frequency)) }
            )
        }
    }
}

@Composable
private fun ObstaclesToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(sizing.spacing(3.dp))) {
            Text(
                text = stringResource(R.string.appstrings_elevation_profile_obstacles_label),
                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.appstrings_elevation_profile_obstacles_detail),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(sizing.spacing(12.dp)))
        GeoTowerSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ElevationProfileChart(
    profile: ElevationProfileResult,
    supportHeightMeters: Double,
    frequencyMHz: Int,
    startHeightOffsetMeters: Double = USER_EYE_HEIGHT_METERS,
    showFresnel: Boolean = true,
    modifier: Modifier = Modifier
) {
    val terrainColor = MaterialTheme.colorScheme.primary
    val terrainFill = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    val directLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
    val fresnelFill = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Canvas(modifier = modifier) {
        if (profile.points.size < 2) return@Canvas

        val left = 46.dp.toPx()
        val top = 18.dp.toPx()
        val right = 12.dp.toPx()
        val bottom = 30.dp.toPx()
        val chartWidth = size.width - left - right
        val chartHeight = size.height - top - bottom
        if (chartWidth <= 0f || chartHeight <= 0f) return@Canvas

        val startLineHeight = profile.points.first().elevation + startHeightOffsetMeters
        val endLineHeight = profile.points.last().elevation + supportHeightMeters
        val totalDistance = profile.distanceMeters.coerceAtLeast(1f)
        val terrainMin = profile.points.minOf { it.elevation }
        val terrainMax = profile.points.maxOf { it.elevation }
        val fresnelBounds = if (showFresnel) {
            profile.points.map { point ->
                val lineHeight = lineHeightAt(
                    distanceMeters = point.distanceMeters.toDouble(),
                    totalDistanceMeters = totalDistance.toDouble(),
                    startHeightMeters = startLineHeight,
                    endHeightMeters = endLineHeight
                )
                val clearance = fresnelClearanceMeters(
                    distanceMeters = point.distanceMeters.toDouble(),
                    totalDistanceMeters = totalDistance.toDouble(),
                    frequencyMHz = frequencyMHz
                )
                lineHeight - clearance to lineHeight + clearance
            }
        } else {
            emptyList()
        }
        val rawMin = if (fresnelBounds.isNotEmpty()) {
            minOf(terrainMin, startLineHeight, endLineHeight, fresnelBounds.minOf { it.first })
        } else {
            minOf(terrainMin, startLineHeight, endLineHeight)
        }
        val rawMax = if (fresnelBounds.isNotEmpty()) {
            maxOf(terrainMax, startLineHeight, endLineHeight, fresnelBounds.maxOf { it.second })
        } else {
            maxOf(terrainMax, startLineHeight, endLineHeight)
        }
        val rawRange = max(rawMax - rawMin, 10.0)
        val yMin = floor((rawMin - rawRange * 0.12) / 5.0) * 5.0
        val yMax = floor((rawMax + rawRange * 0.18) / 5.0 + 1.0) * 5.0
        val yRange = max(yMax - yMin, 1.0)

        fun x(distanceMeters: Float): Float = left + (distanceMeters / totalDistance) * chartWidth
        fun y(elevation: Double): Float = top + ((yMax - elevation) / yRange).toFloat() * chartHeight

        val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor.toArgb()
            textSize = 11.dp.toPx()
            textAlign = android.graphics.Paint.Align.RIGHT
        }

        repeat(5) { index ->
            val fraction = index / 4f
            val gridY = top + chartHeight * fraction
            drawLine(gridColor, Offset(left, gridY), Offset(left + chartWidth, gridY), strokeWidth = 1.dp.toPx())
            val labelValue = yMax - yRange * fraction
            drawContext.canvas.nativeCanvas.drawText("${labelValue.roundToInt()}", left - 6.dp.toPx(), gridY + 4.dp.toPx(), textPaint)
        }

        repeat(5) { index ->
            val fraction = index / 4f
            val gridX = left + chartWidth * fraction
            drawLine(gridColor, Offset(gridX, top), Offset(gridX, top + chartHeight), strokeWidth = 1.dp.toPx())
        }

        if (showFresnel) {
            val fresnelPath = Path().apply {
                profile.points.forEachIndexed { index, point ->
                    val lineHeight = lineHeightAt(
                        distanceMeters = point.distanceMeters.toDouble(),
                        totalDistanceMeters = totalDistance.toDouble(),
                        startHeightMeters = startLineHeight,
                        endHeightMeters = endLineHeight
                    )
                    val clearance = fresnelClearanceMeters(
                        distanceMeters = point.distanceMeters.toDouble(),
                        totalDistanceMeters = totalDistance.toDouble(),
                        frequencyMHz = frequencyMHz
                    )
                    val px = x(point.distanceMeters)
                    val py = y(lineHeight + clearance)
                    if (index == 0) moveTo(px, py) else lineTo(px, py)
                }
                profile.points.asReversed().forEach { point ->
                    val lineHeight = lineHeightAt(
                        distanceMeters = point.distanceMeters.toDouble(),
                        totalDistanceMeters = totalDistance.toDouble(),
                        startHeightMeters = startLineHeight,
                        endHeightMeters = endLineHeight
                    )
                    val clearance = fresnelClearanceMeters(
                        distanceMeters = point.distanceMeters.toDouble(),
                        totalDistanceMeters = totalDistance.toDouble(),
                        frequencyMHz = frequencyMHz
                    )
                    lineTo(x(point.distanceMeters), y(lineHeight - clearance))
                }
                close()
            }
            drawPath(fresnelPath, color = fresnelFill)
        }

        val fillPath = Path().apply {
            moveTo(x(0f), y(yMin))
            profile.points.forEachIndexed { index, point ->
                val px = x(point.distanceMeters)
                val py = y(point.elevation)
                if (index == 0) lineTo(px, py) else lineTo(px, py)
            }
            lineTo(x(totalDistance), y(yMin))
            close()
        }
        drawPath(fillPath, color = terrainFill)

        val terrainPath = Path().apply {
            profile.points.forEachIndexed { index, point ->
                val px = x(point.distanceMeters)
                val py = y(point.elevation)
                if (index == 0) moveTo(px, py) else lineTo(px, py)
            }
        }
        drawPath(
            terrainPath,
            color = terrainColor,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )

        drawLine(
            color = directLineColor,
            start = Offset(x(0f), y(startLineHeight)),
            end = Offset(x(totalDistance), y(endLineHeight)),
            strokeWidth = 1.6.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 7.dp.toPx()))
        )

        drawCircle(terrainColor, radius = 4.5.dp.toPx(), center = Offset(x(0f), y(startLineHeight)))
        drawCircle(terrainColor, radius = 4.5.dp.toPx(), center = Offset(x(totalDistance), y(endLineHeight)))

        textPaint.textAlign = android.graphics.Paint.Align.LEFT
        drawContext.canvas.nativeCanvas.drawText("0", left, size.height - 8.dp.toPx(), textPaint)
        textPaint.textAlign = android.graphics.Paint.Align.RIGHT
        drawContext.canvas.nativeCanvas.drawText(formatElevationProfileDistance(totalDistance), left + chartWidth, size.height - 8.dp.toPx(), textPaint)
    }
}

private suspend fun loadProfileSite(
    context: Context,
    repository: AnfrRepository,
    antennaId: String
): ProfileSiteData {
    val prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
    val savedLat = prefs.getFloat("clicked_lat", 0f).toDouble()
    val savedLon = prefs.getFloat("clicked_lon", 0f).toDouble()
    val antennas = repository.getAnyAntennasByExactId(antennaId)
    val selected = when {
        antennas.isEmpty() -> null
        savedLat != 0.0 && savedLon != 0.0 -> antennas.minByOrNull {
            abs(it.latitude - savedLat) + abs(it.longitude - savedLon)
        }
        else -> antennas.first()
    }
    val physique = selected?.let { repository.getPhysiqueByAnfr(it.idAnfr).firstOrNull() }
    val technique = selected?.let { repository.getTechniqueByAnfr(it.idAnfr).firstOrNull() }
    val stationMasks = selected?.let { repository.getStationMasks(it.idAnfr) }
    return ProfileSiteData(site = selected, physique = physique, technique = technique, stationMasks = stationMasks)
}

private fun fetchIgnElevationProfile(
    fromLatitude: Double,
    fromLongitude: Double,
    toLatitude: Double,
    toLongitude: Double,
    includeObstacles: Boolean
): ElevationProfileResult {
    val profile = ElevationProfileApi.getProfile(
        fromLatitude = fromLatitude,
        fromLongitude = fromLongitude,
        toLatitude = toLatitude,
        toLongitude = toLongitude,
        includeObstacles = includeObstacles
    )
    return ElevationProfileResult(
        points = profile.points.map { point ->
            ElevationProfilePoint(
                latitude = point.latitude,
                longitude = point.longitude,
                elevation = point.elevation,
                distanceMeters = point.distanceMeters
            )
        },
        distanceMeters = profile.distanceMeters,
        obstaclesIncluded = profile.obstaclesIncluded
    )
}

private fun calculateLineObstruction(
    profile: ElevationProfileResult,
    supportHeightMeters: Double,
    startHeightOffsetMeters: Double = USER_EYE_HEIGHT_METERS
): Double {
    val total = profile.distanceMeters.coerceAtLeast(1f).toDouble()
    val startHeight = profile.points.first().elevation + startHeightOffsetMeters
    val endHeight = profile.points.last().elevation + supportHeightMeters
    return profile.points.maxOf { point ->
        val fraction = point.distanceMeters / total
        val lineHeight = startHeight + (endHeight - startHeight) * fraction
        point.elevation - lineHeight
    }
}

private fun resolveFhAntennaHeight(
    antennes: List<AntenneDbEntity>,
    targetAzimuthDeg: Double?
): Double? {
    val candidates = antennes.filter { it.isFh == 1 && (it.hauteurBas ?: 0.0) > 0.0 }
    if (candidates.isEmpty()) return null
    if (targetAzimuthDeg != null && targetAzimuthDeg.isFinite()) {
        val normalizedTarget = ((targetAzimuthDeg % 360.0) + 360.0) % 360.0
        val matched = candidates
            .filter { it.azimut != null }
            .minByOrNull { antenna ->
                val az = ((antenna.azimut!!.toDouble() % 360.0) + 360.0) % 360.0
                val diff = abs(az - normalizedTarget)
                minOf(diff, 360.0 - diff)
            }
        if (matched != null) {
            val az = ((matched.azimut!!.toDouble() % 360.0) + 360.0) % 360.0
            val diff = minOf(abs(az - normalizedTarget), 360.0 - abs(az - normalizedTarget))
            if (diff <= 25.0) {
                return matched.hauteurBas
            }
        }
    }
    return null
}

private fun resolveFhPeer(link: FhLinkItem, currentIdAnfr: String): FhPeerTarget {
    val isA = link.idAnfrA.equals(currentIdAnfr, ignoreCase = true)
    return if (isA) {
        FhPeerTarget(
            idAnfr = link.idAnfrB,
            latitude = link.latB,
            longitude = link.lonB,
            azimuthDeg = link.azimutAb.takeIf { it.isFinite() },
            distanceMeters = link.distanceM.takeIf { it > 0 },
            operatorLabel = link.operatorLabel
        )
    } else {
        FhPeerTarget(
            idAnfr = link.idAnfrA,
            latitude = link.latA,
            longitude = link.lonA,
            azimuthDeg = link.azimutAb.takeIf { it.isFinite() }?.let { (it + 180.0) % 360.0 },
            distanceMeters = link.distanceM.takeIf { it > 0 },
            operatorLabel = link.operatorLabel
        )
    }
}

private data class FhPeerTarget(
    val idAnfr: String,
    val latitude: Double,
    val longitude: Double,
    val azimuthDeg: Double?,
    val distanceMeters: Int?,
    val operatorLabel: String?
)

private fun calculateFresnelObstruction(
    profile: ElevationProfileResult,
    supportHeightMeters: Double,
    frequencyMHz: Int
): Double {
    val total = profile.distanceMeters.coerceAtLeast(1f).toDouble()
    val startHeight = profile.points.first().elevation + USER_EYE_HEIGHT_METERS
    val endHeight = profile.points.last().elevation + supportHeightMeters
    return profile.points.maxOf { point ->
        val lineHeight = lineHeightAt(
            distanceMeters = point.distanceMeters.toDouble(),
            totalDistanceMeters = total,
            startHeightMeters = startHeight,
            endHeightMeters = endHeight
        )
        val clearance = fresnelClearanceMeters(
            distanceMeters = point.distanceMeters.toDouble(),
            totalDistanceMeters = total,
            frequencyMHz = frequencyMHz
        )
        point.elevation - (lineHeight - clearance)
    }
}

private fun lineHeightAt(
    distanceMeters: Double,
    totalDistanceMeters: Double,
    startHeightMeters: Double,
    endHeightMeters: Double
): Double {
    val fraction = (distanceMeters / totalDistanceMeters.coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
    return startHeightMeters + (endHeightMeters - startHeightMeters) * fraction
}

private fun fresnelClearanceMeters(
    distanceMeters: Double,
    totalDistanceMeters: Double,
    frequencyMHz: Int
): Double {
    val d1Km = distanceMeters / 1000.0
    val d2Km = (totalDistanceMeters - distanceMeters) / 1000.0
    val totalKm = totalDistanceMeters / 1000.0
    val frequencyGHz = frequencyMHz / 1000.0
    if (d1Km <= 0.0 || d2Km <= 0.0 || totalKm <= 0.0 || frequencyGHz <= 0.0) return 0.0
    return 0.6 * 17.32 * sqrt((d1Km * d2Km) / (frequencyGHz * totalKm))
}

private fun formatFrequencyLabel(frequencyMHz: Int): String {
    return radioFrequencyLabel(frequencyMHz)
}

private fun formatProfileCalculationTime(timestampMillis: Long): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampMillis))
}

private fun formatProfileGps(latitude: Double, longitude: Double): String {
    return String.format(Locale.US, "%.6f, %.6f", latitude, longitude)
}

@SuppressLint("MissingPermission")
private fun getElevationLastKnownLocation(context: Context): Location? {
    val locManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return try {
        locManager.getProviders(true)
            .mapNotNull { locManager.getLastKnownLocation(it) }
            .maxByOrNull { it.time }
    } catch (e: Exception) {
        null
    }
}

private fun savePendingElevationProfilePoint(
    context: Context,
    antennaId: String,
    fromLocation: Location,
    site: LocalisationEntity
): PendingElevationProfilePoint {
    val point = PendingElevationProfilePoint(
        antennaId = antennaId,
        fromLatitude = fromLocation.latitude,
        fromLongitude = fromLocation.longitude,
        toLatitude = site.latitude,
        toLongitude = site.longitude
    )
    context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
        .edit()
        .putString(PENDING_PROFILE_ANTENNA_ID, point.antennaId)
        .putDouble(PENDING_PROFILE_FROM_LAT, point.fromLatitude)
        .putDouble(PENDING_PROFILE_FROM_LON, point.fromLongitude)
        .putDouble(PENDING_PROFILE_TO_LAT, point.toLatitude)
        .putDouble(PENDING_PROFILE_TO_LON, point.toLongitude)
        .apply()
    return point
}

private fun loadPendingElevationProfilePoint(context: Context, antennaId: String): PendingElevationProfilePoint? {
    val prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
    if (prefs.getString(PENDING_PROFILE_ANTENNA_ID, null) != antennaId) return null
    if (
        !prefs.contains(PENDING_PROFILE_FROM_LAT) ||
        !prefs.contains(PENDING_PROFILE_FROM_LON) ||
        !prefs.contains(PENDING_PROFILE_TO_LAT) ||
        !prefs.contains(PENDING_PROFILE_TO_LON)
    ) return null

    return PendingElevationProfilePoint(
        antennaId = antennaId,
        fromLatitude = prefs.getDouble(PENDING_PROFILE_FROM_LAT, 0.0),
        fromLongitude = prefs.getDouble(PENDING_PROFILE_FROM_LON, 0.0),
        toLatitude = prefs.getDouble(PENDING_PROFILE_TO_LAT, 0.0),
        toLongitude = prefs.getDouble(PENDING_PROFILE_TO_LON, 0.0)
    )
}

private fun clearPendingElevationProfilePoint(context: Context, antennaId: String) {
    val prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
    if (prefs.getString(PENDING_PROFILE_ANTENNA_ID, null) != antennaId) return

    prefs.edit()
        .remove(PENDING_PROFILE_ANTENNA_ID)
        .remove(PENDING_PROFILE_FROM_LAT)
        .remove(PENDING_PROFILE_FROM_LON)
        .remove(PENDING_PROFILE_TO_LAT)
        .remove(PENDING_PROFILE_TO_LON)
        .apply()
}

private fun saveElevationProfile(
    context: Context,
    antennaId: String,
    profile: ElevationProfileResult,
    calculationInfo: ProfileCalculationInfo
) {
    val points = JSONArray()
    profile.points.forEach { point ->
        points.put(
            JSONObject()
                .put("lat", point.latitude)
                .put("lon", point.longitude)
                .put("elevation", point.elevation)
                .put("distanceMeters", point.distanceMeters.toDouble())
        )
    }

    val json = JSONObject()
        .put("antennaId", antennaId)
        .put("calculatedAtMillis", calculationInfo.calculatedAtMillis)
        .put("fromLatitude", calculationInfo.fromLatitude)
        .put("fromLongitude", calculationInfo.fromLongitude)
        .put("distanceMeters", profile.distanceMeters.toDouble())
        .put("obstaclesIncluded", profile.obstaclesIncluded)
        .put("points", points)

    context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
        .edit()
        .putString(savedElevationProfileKey(antennaId), json.toString())
        .apply()
}

private fun loadSavedElevationProfile(context: Context, antennaId: String): SavedElevationProfile? {
    val raw = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
        .getString(savedElevationProfileKey(antennaId), null)
        ?: return null

    return runCatching {
        val json = JSONObject(raw)
        if (json.optString("antennaId") != antennaId) return@runCatching null

        val array = json.getJSONArray("points")
        val points = mutableListOf<ElevationProfilePoint>()
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            points.add(
                ElevationProfilePoint(
                    latitude = item.getDouble("lat"),
                    longitude = item.getDouble("lon"),
                    elevation = item.getDouble("elevation"),
                    distanceMeters = item.getDouble("distanceMeters").toFloat()
                )
            )
        }
        if (points.size < 2) return@runCatching null

        SavedElevationProfile(
            profile = ElevationProfileResult(
                points = points,
                distanceMeters = json.optDouble("distanceMeters", points.last().distanceMeters.toDouble()).toFloat(),
                obstaclesIncluded = json.optBoolean("obstaclesIncluded", false)
            ),
            calculationInfo = ProfileCalculationInfo(
                calculatedAtMillis = json.getLong("calculatedAtMillis"),
                fromLatitude = json.getDouble("fromLatitude"),
                fromLongitude = json.getDouble("fromLongitude")
            )
        )
    }.getOrNull()
}

private fun savedElevationProfileKey(antennaId: String): String = "$SAVED_PROFILE_KEY_PREFIX$antennaId"

private fun android.content.SharedPreferences.Editor.putDouble(key: String, value: Double): android.content.SharedPreferences.Editor {
    return putLong(key, java.lang.Double.doubleToRawLongBits(value))
}

private fun android.content.SharedPreferences.getDouble(key: String, defaultValue: Double): Double {
    return if (contains(key)) java.lang.Double.longBitsToDouble(getLong(key, java.lang.Double.doubleToRawLongBits(defaultValue))) else defaultValue
}

private data class ElevationProfilePoint(
    val latitude: Double,
    val longitude: Double,
    val elevation: Double,
    val distanceMeters: Float
)

private data class ElevationProfileResult(
    val points: List<ElevationProfilePoint>,
    val distanceMeters: Float,
    /** true si le profil inclut les obstacles (MNS LiDAR HD), false pour le sol nu (MNT). */
    val obstaclesIncluded: Boolean = false
)

private data class ProfileSiteData(
    val site: LocalisationEntity?,
    val physique: PhysiqueEntity?,
    val technique: TechniqueEntity?,
    val stationMasks: fr.geotower.data.db.StationMasksRow? = null
)

private data class PendingElevationProfilePoint(
    val antennaId: String,
    val fromLatitude: Double,
    val fromLongitude: Double,
    val toLatitude: Double,
    val toLongitude: Double
)

private data class ProfileCalculationInfo(
    val calculatedAtMillis: Long,
    val fromLatitude: Double,
    val fromLongitude: Double
)

private data class SavedElevationProfile(
    val profile: ElevationProfileResult,
    val calculationInfo: ProfileCalculationInfo
)

private const val USER_EYE_HEIGHT_METERS = 1.5
private const val ELEVATION_PROFILE_RECALC_INTERVAL_MS = 60_000L
private const val PROFILE_ERROR_OFFLINE = "offline"
private const val PROFILE_ERROR_OFFLINE_PENDING = "offline_pending"
private const val SAVED_PROFILE_KEY_PREFIX = "saved_elevation_profile_"
private const val PENDING_PROFILE_ANTENNA_ID = "pending_elevation_profile_antenna_id"
private const val PENDING_PROFILE_FROM_LAT = "pending_elevation_profile_from_lat"
private const val PENDING_PROFILE_FROM_LON = "pending_elevation_profile_from_lon"
private const val PENDING_PROFILE_TO_LAT = "pending_elevation_profile_to_lat"
private const val PENDING_PROFILE_TO_LON = "pending_elevation_profile_to_lon"
