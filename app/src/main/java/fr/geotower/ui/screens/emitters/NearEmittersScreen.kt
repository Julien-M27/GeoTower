package fr.geotower.ui.screens.emitters

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import androidx.core.app.ActivityCompat
import androidx.navigation.NavController
import fr.geotower.R
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.GeoTowerPullToRefreshBox
import fr.geotower.ui.components.LiveDatabaseUsageWarningDialog
import fr.geotower.ui.components.LocationUnavailableMessage
import fr.geotower.ui.components.PageScrollEdgeButtons
import fr.geotower.ui.components.geoTowerLazyListFadingEdge
import fr.geotower.ui.components.pageScrollbar
import fr.geotower.utils.PageScrollPrefs
import fr.geotower.data.AnfrRepository
import fr.geotower.data.api.NominatimApi
import fr.geotower.data.api.NominatimGeoPoint
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.ui.components.SecureScreenEffect
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.navigation.ROOT_FALLBACK_ROUTE
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import fr.geotower.ui.screens.map.ActiveMapFiltersBanner
import fr.geotower.ui.screens.map.ActiveMapFiltersDialog
import fr.geotower.ui.screens.map.FilterToggleButton
import fr.geotower.ui.screens.map.FreqRow
import fr.geotower.ui.screens.map.OperatorFilterGroup
import fr.geotower.ui.screens.map.ProjectFilterColor
import fr.geotower.ui.screens.map.SectionTitle
import fr.geotower.ui.screens.map.SelectableButton
import fr.geotower.ui.screens.map.buildActiveMapFilterSummary
import fr.geotower.ui.screens.map.extractExplicitOperatorQuery
import fr.geotower.ui.screens.map.parseOperatorSearchKeys
import fr.geotower.ui.screens.map.suggestOperatorsForExplicitQuery
import fr.geotower.ui.screens.settings.NearbySettingsSheet
import fr.geotower.utils.OperatorColorSpec
import fr.geotower.utils.OperatorZones
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AnfrDisplayText
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLogger
import fr.geotower.utils.FrequencyFilterSelection
import fr.geotower.utils.LocationHelper
import fr.geotower.ui.components.rememberLocationFixAction
import fr.geotower.utils.LocationReadiness
import fr.geotower.utils.MapFilterDefaults
import fr.geotower.utils.MobileTechnologyOnly
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.locationReadiness
import fr.geotower.utils.openAppLocationSettings
import fr.geotower.utils.openLocationSourceSettings
import fr.geotower.utils.rememberLocationReadinessState
import fr.geotower.utils.OperatorLogos
import fr.geotower.utils.formatNearbyDistanceLabel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.SiteHsEntity
import fr.geotower.data.models.isDeclaredActive
import fr.geotower.data.hidden.HiddenSitesStore
import androidx.compose.runtime.saveable.rememberSaveable
import java.text.Normalizer
import java.util.Locale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import fr.geotower.data.RadioRepository
import fr.geotower.data.models.RadioMapMarker
import fr.geotower.data.models.RadioServiceMasks
import kotlin.math.roundToInt

private const val TAG_NEAR_EMITTERS = "GeoTower"
private const val NEARBY_RELOAD_DISTANCE_METERS = 100f
private const val NEARBY_REMOTE_SEARCH_DEBOUNCE_MS = 450L
private const val NEARBY_ADDRESS_SEARCH_LIMIT = 1000
private const val NEARBY_GLOBAL_MAPPING_LIMIT = 800
private const val NEARBY_VISIBLE_PAGE_SIZE = 100

data class UiSupportInfo(
    val type: String,
    val height: Double? = null
)

data class UiSite(
    val id: Long,
    val idSupport: String?,
    val distance: Int,
    val address: String,
    val description: String,
    val operators: List<String>,
    val latitude: Double,
    val longitude: Double,
    val anfrIds: List<String> = emptyList(),
    val supportIds: List<String> = emptyList(),
    val supportTypes: List<String> = emptyList(),
    val supports: List<UiSupportInfo> = emptyList(),
    val technologies: List<String> = emptyList(),
    val postalCode: String? = null,
    val city: String? = null,
    val fullAddress: String = address,
    val allAddresses: List<String> = emptyList(),
    val technicalText: String = "",
    val supportText: String = "",
    val isZb: Boolean = false,
    val hasUnderground: Boolean = false,
    /** Aucune émission en service sur le site (statut ANFR entièrement « en projet »). */
    val isEntirelyProject: Boolean = false,
    val searchText: String = ""
)

private data class NearbySearchSuggestion(
    val label: String,
    val query: String
)

private enum class NearbySearchField {
    All,
    Operator,
    Technology,
    SupportType,
    SupportId,
    AnfrId,
    Address,
    City,
    PostalCode,
    Gps,
    Zb
}

private data class NearbySearchSpec(
    val field: NearbySearchField,
    val value: String,
    val latitude: Double? = null,
    val longitude: Double? = null
)

private fun mapRadioMarkerToUiSite(
    marker: RadioMapMarker,
    referenceLocation: Location?,
    context: Context
): UiSite {
    val distance = if (referenceLocation != null) {
        calculateDistance(referenceLocation.latitude, referenceLocation.longitude, marker.latitude, marker.longitude).roundToInt()
    } else {
        0
    }
    val actor = marker.actorLabel?.takeIf { it.isNotBlank() } ?: RadioServiceMasks.labelFor(context, marker.serviceMask)
    val supportIdStr = marker.supportId.takeIf { it.isNotBlank() } ?: marker.stationId
    val fakeId = (marker.latitude * 100000 + marker.longitude * 1000).toLong().let { if (it == 0L) 1L else kotlin.math.abs(it) }

    val heightDm = Regex("""hauteur_dm=(\d+)""")
        .find(marker.supportSummary.orEmpty())
        ?.groupValues
        ?.getOrNull(1)
        ?.toIntOrNull()
    val radioSupportHeight = heightDm?.let { it / 10.0 }
    val radioNature = marker.supportNatureSummary?.takeIf { it.isNotBlank() }
        ?: RadioServiceMasks.labelFor(context, marker.serviceMask)
    val radioSupports = listOf(UiSupportInfo(type = radioNature, height = radioSupportHeight))

    return UiSite(
        id = fakeId,
        idSupport = supportIdStr,
        distance = distance,
        address = actor,
        description = RadioServiceMasks.labelFor(context, marker.serviceMask),
        operators = listOf(actor),
        latitude = marker.latitude,
        longitude = marker.longitude,
        anfrIds = listOfNotNull(marker.stationId.takeIf { it.isNotBlank() }),
        supportIds = listOfNotNull(marker.supportId.takeIf { it.isNotBlank() }),
        supportTypes = listOf(radioNature),
        supports = radioSupports,
        technologies = listOfNotNull(marker.systemSummary),
        technicalText = marker.frequencySummary ?: "",
        supportText = marker.antennaSummary ?: "",
        searchText = "${marker.stationId} ${marker.supportId} ${marker.actorLabel.orEmpty()} ${RadioServiceMasks.labelFor(context, marker.serviceMask)}"
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NearEmittersScreen(
    navController: NavController,
    repository: AnfrRepository,
    radioRepository: RadioRepository = remember { RadioRepository(navController.context.applicationContext) },
    onSupportClick: ((UiSite, String?) -> Unit)? = null
) {
    val sizing = LocalGeoTowerUiSizing.current
    SecureScreenEffect(RemoteFeatureFlags.SecureScreens.NEARBY)
    val context = LocalContext.current
    val activity = LocalActivity.current
    val hiddenSites by HiddenSitesStore.flow(context).collectAsState()

    // --- DÉTECTION RÉACTIVE DE LA DISPONIBILITÉ DE LA LOCALISATION ---
    // Réévaluée à chaque retour sur l'écran (et en temps réel pour le GPS) : si l'accès à la position
    // est coupé (permission OU services système), on ne peut pas chercher les antennes à proximité
    // → on affiche une alerte centrale plutôt qu'un spinner infini.
    val locationReadinessState = rememberLocationReadinessState()
    val readiness by locationReadinessState
    val isLocationReady = readiness == LocationReadiness.Ready
    val onFixLocation = rememberLocationFixAction(locationReadinessState)

    // --- LECTURE RÉACTIVE DU THÈME D'ABORD ---
    val useOneUi = AppConfig.useOneUiDesign
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isSystemDark = isSystemInDarkTheme()
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemDark)

    val isOled = isOledMode

    val cardShape = if (useOneUi) RoundedCornerShape(28.dp) else RoundedCornerShape(12.dp)
    val mainBgColor = if (isDark && isOled) Color.Black else MaterialTheme.colorScheme.background
    val cardColor = if (useOneUi) {
        if (isDark) Color(0xFF212121) else MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val uiStyle = LocalGeoTowerUiStyle.current
    val cardBorder = if (!useOneUi && isDark) uiStyle.cardBorder else null

    val safeClick = rememberSafeClick()

    val safeBackNavigation = rememberSafeBackNavigation(navController, fallbackRoute = ROOT_FALLBACK_ROUTE)

    BackHandler(enabled = !safeBackNavigation.isLocked) {
        safeBackNavigation.navigateBack()
    }

    LiveDatabaseUsageWarningDialog(RemoteFeatureFlags.Features.LIVE_API_FR_NEARBY)

    var userLocation by remember { mutableStateOf<Location?>(null) }
    var searchCenter by remember { mutableStateOf<Location?>(null) }
    var isResolvingInitialLocation by remember { mutableStateOf(hasNearbyLocationPermission(context)) }
    var isLoading by remember { mutableStateOf(true) }
    var hasCompletedInitialLoad by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var sites by remember { mutableStateOf<List<UiSite>>(emptyList()) }
    var hasMoreNearbySites by remember { mutableStateOf(false) }
    var remoteSearchQuery by rememberSaveable { mutableStateOf("") }
    var remoteSearchSites by remember { mutableStateOf<List<UiSite>>(emptyList()) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var maxItemsToShow by rememberSaveable { mutableIntStateOf(100) }
    var isSearchingRemote by remember { mutableStateOf(false) }
    val unknownAddressText = stringResource(R.string.appstrings_unknown_address)
    val siteAnfrLabel = stringResource(R.string.appstrings_site_anfr_label)

    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    DisposableEffect(Unit) {
        onDispose {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    val prefs = context.getSharedPreferences("GeoTowerPrefs", Context.MODE_PRIVATE)
    var showSearchBar by remember { mutableStateOf(prefs.getBoolean("show_search_bar", true)) }
    var showSearchSuggestions by remember { mutableStateOf(prefs.getBoolean("show_search_suggestions", true)) }
    var showNearbySites by remember { mutableStateOf(prefs.getBoolean("show_nearby_sites", true)) }
    var nearbyOrder by remember { mutableStateOf(prefs.getString("nearby_order", "search,sites")!!.split(",")) }
    var showNearbyFrequencyFiltersSheet by remember { mutableStateOf(false) }
    var showActiveFiltersDialog by remember { mutableStateOf(false) }
    var activeFilterDefaultsVersion by remember { mutableIntStateOf(0) }
    var showNearbySettingsSheet by remember { mutableStateOf(false) }
    val frequencyFiltersSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val settingsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val currentSearchSpec = remember(searchQuery) {
        parseNearbySearchQuery(searchQuery)
    }
    val nearbyFrequencyFilter = FrequencyFilterSelection.fromMapConfig()
    val isZbNearbySearch = currentSearchSpec.field == NearbySearchField.Zb

    // Filtres partagés avec la carte (opérateurs, technos/fréquences, statut, zone blanche, souterrains)
    val selectedOperatorKeys by AppConfig.selectedOperatorKeys
    val showSitesInService by AppConfig.showSitesInService
    val showSitesOutOfService by AppConfig.showSitesOutOfService
    val showProjectSites by AppConfig.showProjectSites
    val showOnlyZbSites by AppConfig.showOnlyZbSites
    val hideUndergroundSites by AppConfig.hideUndergroundSites

    val resources = androidx.compose.ui.platform.LocalResources.current
    val txtOperatorsTitle = stringResource(R.string.appstrings_operators_title)
    val txtTechnologiesTitle = stringResource(R.string.appstrings_technologies_title)
    val txtTechnologyOnlyTitle = stringResource(R.string.appstrings_map_technology_only_title)
    val technologyOnlyLabels = mapOf(
        MobileTechnologyOnly.NONE to stringResource(R.string.appstrings_map_technology_only_none),
        MobileTechnologyOnly.TWO_G to stringResource(R.string.appstrings_map_technology_only_2g),
        MobileTechnologyOnly.THREE_G to stringResource(R.string.appstrings_map_technology_only_3g),
        MobileTechnologyOnly.FOUR_G to stringResource(R.string.appstrings_map_technology_only_4g),
        MobileTechnologyOnly.FIVE_G to stringResource(R.string.appstrings_map_technology_only_5g)
    )
    val txtFrequenciesTitle = stringResource(R.string.appstrings_frequencies_title)
    val txtSiteDisplayTitle = stringResource(R.string.appstrings_site_display_title)
    val txtInService = stringResource(R.string.appstrings_sites_in_service_label)
    val txtOutOfService = stringResource(R.string.appstrings_sites_out_of_service_label)
    val txtProjectSites = stringResource(R.string.appstrings_sites_project_label)
    val txtHideUndergroundSites = stringResource(R.string.appstrings_hide_underground_sites_label)
    val txtOnlyZbSites = stringResource(R.string.appstrings_show_only_zb_sites_label)
    val txtNoActiveFilterValue = stringResource(R.string.appstrings_map_active_filters_none)
    val activeFilterReference = remember(activeFilterDefaultsVersion) {
        MapFilterDefaults.reference(prefs)
    }
    val activeFilterSummary = buildActiveMapFilterSummary(
        selectedOperatorKeys = selectedOperatorKeys,
        frequencyFilter = nearbyFrequencyFilter,
        reference = activeFilterReference,
        showSitesInService = showSitesInService,
        showSitesOutOfService = showSitesOutOfService,
        showProjectSites = showProjectSites,
        hideUndergroundSites = hideUndergroundSites,
        showOnlyZbSites = showOnlyZbSites,
        showRadioTv = activeFilterReference.showRadioTv,
        showRadioBroadcast = activeFilterReference.showRadioBroadcast,
        showRadioPrivateMobile = activeFilterReference.showRadioPrivateMobile,
        showRadioFh = activeFilterReference.showRadioFh,
        showRadioOther = activeFilterReference.showRadioOther,
        showSignalQuestCoveragePoints = false,
        selectedSignalQuestCoverageOperatorKeys = activeFilterReference.signalQuestCoverageOperatorKeys,
        operatorsLabel = txtOperatorsTitle,
        technologiesLabel = txtTechnologiesTitle,
        frequenciesLabel = txtFrequenciesTitle,
        siteDisplayLabel = txtSiteDisplayTitle,
        radioLabel = "",
        signalQuestCoverageLabel = "",
        technologyOnlyLabel = txtTechnologyOnlyTitle,
        technologyOnlyValueLabel = { technologyOnly -> technologyOnlyLabels.getValue(technologyOnly) },
        inServiceLabel = txtInService,
        outOfServiceLabel = txtOutOfService,
        projectLabel = txtProjectSites,
        hideUndergroundLabel = txtHideUndergroundSites,
        onlyZbLabel = txtOnlyZbSites,
        radioTvLabel = "",
        radioBroadcastLabel = "",
        radioPrivateMobileLabel = "",
        radioFhLabel = "",
        radioOtherLabel = "",
        noneLabel = txtNoActiveFilterValue,
        exceptLabel = { value -> resources.getString(R.string.appstrings_map_active_filters_except, value) },
        moreLabel = { count -> resources.getString(R.string.appstrings_map_active_filters_more, count) }
    )

    // Base des sites hors service (HS), comme la carte, pour le filtre « En service / Hors service »
    var sitesHs by remember { mutableStateOf<List<SiteHsEntity>>(emptyList()) }
    LaunchedEffect(Unit) {
        sitesHs = withContext(Dispatchers.IO) {
            runCatching { repository.getSitesHs() }.getOrDefault(emptyList())
        }
    }
    val hsOperatorMap = remember(sitesHs) { buildNearbyHsOperatorMap(sitesHs) }
    val showOnlyOutOfServiceSites = showSitesOutOfService && !showSitesInService
    val searchedOperatorKey = remember(searchQuery) {
        if (currentSearchSpec.field == NearbySearchField.Operator) {
            parseOperatorSearchKeys("op:${currentSearchSpec.value}").singleOrNull()
                ?: OperatorColors.keyFor(currentSearchSpec.value)
        } else {
            null
        }
    }

    LaunchedEffect(isLocationReady) {
        if (!isLocationReady) {
            isResolvingInitialLocation = false
            return@LaunchedEffect
        }

        // La localisation vient (re)devenir disponible (permission accordée / GPS rallumé) : on relance la résolution.
        isResolvingInitialLocation = true
        try {
            val locationHelper = LocationHelper(context)
            val cachedLocation = locationHelper.getLastLocation()
                ?: withContext(Dispatchers.IO) { getLastKnownLocation(context) }
            if (cachedLocation != null) {
                userLocation = cachedLocation
            }

            val freshLocation = withTimeoutOrNull(2_500L) {
                locationHelper.getCurrentLocation()
            }
            if (freshLocation != null) {
                userLocation = freshLocation
            }
        } finally {
            isResolvingInitialLocation = false
        }
    }

    // --- GESTION DU GPS ---
    DisposableEffect(isLocationReady) {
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

        val hasFineLocation = ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarseLocation = ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFineLocation || hasCoarseLocation) {
            try {
                if (hasFineLocation) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 5f, locationListener)
                }
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 5f, locationListener)
            } catch (e: Exception) { AppLogger.w(TAG_NEAR_EMITTERS, "Location updates could not start", e) }
        }
        onDispose { locationManager.removeUpdates(locationListener) }
    }

    val activeCountry by fr.geotower.data.db.DatabaseCountryStore.activeCountryState
    var manualCountry by remember { mutableStateOf<fr.geotower.data.db.DatabaseCountry?>(null) }
    var lastLoadedCountry by remember { mutableStateOf(activeCountry) }
    var isNearbyUsingOnlineDb by remember { mutableStateOf(false) }
    var nearbySwitchCheckTrigger by remember { mutableIntStateOf(0) }
    var showNearbySwitchToast by remember { mutableStateOf(false) }

    LaunchedEffect(activeCountry) {
        if (activeCountry != lastLoadedCountry) {
            lastLoadedCountry = activeCountry
            sites = emptyList()
            remoteSearchSites = emptyList()
            hasMoreNearbySites = false
            isRefreshing = false
            isLoading = true
        }
    }

    // --- 1 & 2. CHARGEMENT ET TRAITEMENT (Fusionnés pour un chargement fluide) ---
    LaunchedEffect(userLocation) {
        val location = userLocation ?: return@LaunchedEffect
        if (shouldRefreshNearbySearchCenter(searchCenter, location)) {
            searchCenter = Location(location)
        }
    }

    LaunchedEffect(searchCenter, manualCountry) {
        val loc = searchCenter ?: return@LaunchedEffect
        val targetCountry = manualCountry
            ?: fr.geotower.data.db.DatabaseCountry.forCoordinates(loc.latitude, loc.longitude)
        if (targetCountry != activeCountry) {
            fr.geotower.data.db.DatabaseCountryStore.setActive(context, targetCountry)
            refreshTrigger++
        }
    }

    LaunchedEffect(activeCountry, nearbySwitchCheckTrigger) {
        val online = withContext(Dispatchers.IO) {
            fr.geotower.data.api.LiveDatabaseStatus.isInUse(context, activeCountry)
        }
        isNearbyUsingOnlineDb = online
        if (showNearbySwitchToast) {
            showNearbySwitchToast = false
            android.widget.Toast.makeText(
                context,
                resources.getString(
                    if (online) R.string.country_db_source_status_online else R.string.country_db_source_status_local,
                    activeCountry.code
                ),
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    val hsSitesKey = if (showOnlyOutOfServiceSites) sitesHs else Unit
    LaunchedEffect(searchCenter, activeCountry, maxItemsToShow, isZbNearbySearch, nearbyFrequencyFilter, showOnlyOutOfServiceSites, hsSitesKey, refreshTrigger) {
        val currentLoc = searchCenter ?: return@LaunchedEffect

        if (!isRefreshing) {
            isLoading = true
        }

        try {
            withContext(Dispatchers.IO) {
                // A. RÉCUPÉRATION DES DONNÉES
                val loadedSiteLimit = maxItemsToShow + NEARBY_VISIBLE_PAGE_SIZE
                val queryLimit = nearbyFrequencyQueryLimit(
                    visibleLimit = loadedSiteLimit,
                    frequencyFilter = nearbyFrequencyFilter,
                    maxQueryLimit = Int.MAX_VALUE
                )
                val detailBackedBandMask = nearbyFrequencyFilter.detailBackedBandMaskForEnrichment()
                val newAntennas = when {
                    // « Hors service uniquement » : on cible directement les sites HS proches (comme la carte),
                    // sinon le filtre vide souvent la liste des N sites les plus proches.
                    showOnlyOutOfServiceSites -> getNearestHsAntennas(
                        repository = repository,
                        sitesHs = sitesHs,
                        center = currentLoc,
                        limit = queryLimit,
                        detailBackedBandMask = detailBackedBandMask
                    )
                    isZbNearbySearch -> repository.getNearestZb(
                        lat = currentLoc.latitude,
                        lon = currentLoc.longitude,
                        limit = queryLimit,
                        detailBackedBandMask = detailBackedBandMask,
                        countryOverride = activeCountry
                    )
                    else -> repository.getNearest(
                        lat = currentLoc.latitude,
                        lon = currentLoc.longitude,
                        limit = queryLimit,
                        detailBackedBandMask = detailBackedBandMask,
                        countryOverride = activeCountry
                    )
                }
                // Pas de rayon de recherche : on garde les sites les plus proches quelle que soit
                // leur distance, et c'est maxItemsToShow (100 par défaut) qui borne la liste.
                val frequencyFilteredAntennas = filterNearbyAntennasByFrequency(newAntennas, nearbyFrequencyFilter)

                // B. TRAITEMENT ET FORMATAGE
                val finalSites = if (frequencyFilteredAntennas.isNotEmpty()) {
                    mapAntennasToUiSites(
                        repository = repository,
                        antennas = frequencyFilteredAntennas,
                        referenceLocation = currentLoc,
                        unknownAddressText = unknownAddressText,
                        siteAnfrLabel = siteAnfrLabel,
                        siteLimit = loadedSiteLimit
                    ).sortedBy { it.distance }
                } else {
                    emptyList()
                }

                // C. APPLICATION ATOMIQUE DES RÉSULTATS ET FIN DE CHARGEMENT
                withContext(Dispatchers.Main) {
                    sites = finalSites
                    hasMoreNearbySites = finalSites.size > maxItemsToShow ||
                        frequencyFilteredAntennas.size >= queryLimit
                    hasCompletedInitialLoad = true
                    isLoading = false
                    isRefreshing = false
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG_NEAR_EMITTERS, "Nearby search refresh failed", e)
            withContext(Dispatchers.Main) {
                hasCompletedInitialLoad = true
                isLoading = false
                isRefreshing = false
            }
        }
    }

    // ✅ 3. RECHERCHE LOCALE ET GLOBALE (Base de données, Coordonnées, Ville, Adresse, Code Postal)
    // Recherche locale instantanee; les resultats globaux arrivent ensuite depuis un cache separe.
    val filteredSites = remember(
        sites, searchQuery, maxItemsToShow, remoteSearchQuery, remoteSearchSites,
        selectedOperatorKeys, showSitesInService, showSitesOutOfService, showProjectSites, showOnlyZbSites, hideUndergroundSites,
        hsOperatorMap, hiddenSites
    ) {
        val query = searchQuery.trim()
        val visibleSites = sites.applyHiddenSiteOperators(context)
        val visibleRemoteSites = remoteSearchSites.applyHiddenSiteOperators(context)
        if (query.isEmpty()) {
            return@remember visibleSites
                .applyNearbyDisplayFilters(selectedOperatorKeys, showSitesInService, showSitesOutOfService, showProjectSites, showOnlyZbSites, hideUndergroundSites, hsOperatorMap)
                .take(maxItemsToShow)
        }

        val searchSpec = parseNearbySearchQuery(query)
        val localMatches = visibleSites.filter { siteMatchesSearch(it, searchSpec) }
        val matchingRemoteSites = if (remoteSearchQuery == query) visibleRemoteSites else emptyList()
        (localMatches + matchingRemoteSites)
            .distinctBy { it.idSupport ?: "${it.id}_${it.latitude}_${it.longitude}" }
            .applyNearbyDisplayFilters(selectedOperatorKeys, showSitesInService, showSitesOutOfService, showProjectSites, showOnlyZbSites, hideUndergroundSites, hsOperatorMap)
            .sortedBy { it.distance }
            .take(maxItemsToShow)
    }

    // Recherche globale différée (base de données, coordonnées, ville, adresse, code postal).
    LaunchedEffect(searchCenter, searchQuery, nearbyFrequencyFilter, refreshTrigger) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            remoteSearchQuery = ""
            remoteSearchSites = emptyList()
            isSearchingRemote = false
            return@LaunchedEffect
        }

        remoteSearchQuery = ""
        remoteSearchSites = emptyList()

        // A. RECHERCHE LOCALE (Rapide, filtre immédiat de ce qui est autour de l'utilisateur)
        val searchSpec = parseNearbySearchQuery(query)
        val searchValue = searchSpec.value.trim()

        // On affiche immédiatement ce qu'on a trouvé localement pour éviter un écran vide

        // B. RECHERCHE DISTANTE INTELLIGENTE
        // On vérifie si c'est juste un filtre sur la zone courante (techno/type) ou une recherche globale (dont op:)
        val hasOperatorSearch = searchSpec.field == NearbySearchField.Operator && searchValue.isNotBlank()
        val fieldSearchesCurrentArea = searchSpec.field in setOf(
            NearbySearchField.Technology,
            NearbySearchField.SupportType
        )
        val shouldSearchRemote = !fieldSearchesCurrentArea && (
            hasOperatorSearch ||
                searchSpec.latitude != null ||
                searchSpec.field in setOf(
                    NearbySearchField.AnfrId,
                    NearbySearchField.SupportId,
                    NearbySearchField.Address,
                    NearbySearchField.City,
                    NearbySearchField.PostalCode,
                    NearbySearchField.Gps
                ) ||
                (searchSpec.field == NearbySearchField.All && searchValue.length >= 2) ||
                (searchValue.length >= 2 && radioRepository.isAvailable())
            )

        // On ne lance le scan distant que si ce n'est pas un opérateur ET qu'il y a au moins 3 caractères
        if (shouldSearchRemote) {
            isSearchingRemote = true
            delay(NEARBY_REMOTE_SEARCH_DEBOUNCE_MS) // Petit delai pour ne pas spammer la recherche pendant la frappe

            val referenceLocation = searchCenter ?: userLocation
            withContext(Dispatchers.IO) {
                try {
                    val globalAntennas = mutableListOf<LocalisationEntity>()
                    val detailBackedBandMask = nearbyFrequencyFilter.detailBackedBandMaskForEnrichment()
                    val nearbySearchLimit = nearbyFrequencyQueryLimit(NEARBY_GLOBAL_MAPPING_LIMIT, nearbyFrequencyFilter)
                    var targetLat: Double? = null
                    var targetLon: Double? = null
                    var resultSortLat: Double? = referenceLocation?.latitude
                    var resultSortLon: Double? = referenceLocation?.longitude

                    val isNumeric = searchValue.all { it.isDigit() }
                    val isPostalCode = searchSpec.field == NearbySearchField.PostalCode || (isNumeric && searchValue.length == 5)
                    val isGps = searchSpec.latitude != null && searchSpec.longitude != null
                    val filtersOnWholeAddress = shouldFilterOnWholeAddress(searchSpec, searchValue, isPostalCode)
                    val cityAreaIds = mutableSetOf<String>()
                    var hasCityAreaSearch = false

                    // --- 1. RECHERCHE PAR ID (Base de données) ---
                    // ⚠️ CORRECTION ICI : On ne cherche un ID que si ce n'est PAS un code postal,
                    // PAS un GPS, et que la requête fait au moins 5 caractères (les vrais ID sont longs).
                    if (
                        searchSpec.field == NearbySearchField.AnfrId ||
                        searchSpec.field == NearbySearchField.SupportId ||
                        (!isPostalCode && !isGps && searchValue.any { it.isDigit() } && searchValue.length >= 5)
                    ) {
                        val idResults = repository.searchAntennasById(searchValue)
                        globalAntennas.addAll(idResults)
                    }

                    if (searchSpec.field == NearbySearchField.Address && searchValue.length >= 2 && !isGps) {
                        nearbyDatabaseSearchVariants(searchValue).forEach { variant ->
                            globalAntennas.addAll(
                                repository.searchAntennasByAddress(
                                    query = variant,
                                    limit = NEARBY_ADDRESS_SEARCH_LIMIT
                                )
                            )
                        }
                    }

                    // --- 2. RECHERCHE GÉOGRAPHIQUE (GPS, Ville, Code Postal) ---
                    if (isGps) {
                        targetLat = searchSpec.latitude
                        targetLon = searchSpec.longitude
                    } else if (searchSpec.field in setOf(NearbySearchField.All, NearbySearchField.Address, NearbySearchField.City, NearbySearchField.PostalCode)) {
                        val nominatimArea = if (shouldUseNearbyNominatimCitySearch(searchSpec, searchValue, isPostalCode)) {
                            NominatimApi.searchArea(searchValue)
                        } else {
                            null
                        }

                        if (nominatimArea != null) {
                            hasCityAreaSearch = true
                            resultSortLat = (nominatimArea.latNorth + nominatimArea.latSouth) / 2.0
                            resultSortLon = (nominatimArea.lonEast + nominatimArea.lonWest) / 2.0
                            val boxResults = repository.getAntennasInBox(
                                latNorth = nominatimArea.latNorth,
                                lonEast = nominatimArea.lonEast,
                                latSouth = nominatimArea.latSouth,
                                lonWest = nominatimArea.lonWest,
                                detailBackedBandMask = detailBackedBandMask
                            )
                            val cityResults = if (nominatimArea.polygons.isNotEmpty()) {
                                boxResults.filter { isNearbyPointInPolygons(it.latitude, it.longitude, nominatimArea.polygons) }
                            } else {
                                boxResults
                            }
                            cityAreaIds.addAll(cityResults.map { it.idAnfr })
                            globalAntennas.addAll(cityResults)
                        }
                        // On interroge Google/OSM seulement si c'est un code postal ou si ça contient des lettres (ville/rue)
                        if (!hasCityAreaSearch && (isPostalCode || searchValue.any { it.isLetter() })) {
                            val geocoder = android.location.Geocoder(context, java.util.Locale.getDefault())
                            val countrySuffix = if (fr.geotower.data.db.DatabaseCountryStore.getActive(context) == fr.geotower.data.db.DatabaseCountry.CA) {
                                "Canada"
                            } else {
                                "France"
                            }
                            val geoQuery = if (isPostalCode) "$searchValue $countrySuffix" else searchValue

                            @Suppress("DEPRECATION")
                            val addresses = geocoder.getFromLocationName(geoQuery, 1)
                            if (!addresses.isNullOrEmpty()) {
                                targetLat = addresses[0].latitude
                                targetLon = addresses[0].longitude
                                resultSortLat = targetLat
                                resultSortLon = targetLon
                            }
                        }
                    }

                    // Si on a trouvé des coordonnées, on récupère le bloc d'antennes autour
                    if (hasOperatorSearch) {
                        val matchedOperatorKeys = parseOperatorSearchKeys("op:$searchValue").toSet()
                        if (matchedOperatorKeys.isNotEmpty()) {
                            val defaultLat = if (activeCountry == fr.geotower.data.db.DatabaseCountry.CA) 56.1304 else 46.603354
                            val defaultLon = if (activeCountry == fr.geotower.data.db.DatabaseCountry.CA) -106.3468 else 1.888334
                            val refLat = referenceLocation?.latitude ?: defaultLat
                            val refLon = referenceLocation?.longitude ?: defaultLon
                            globalAntennas.addAll(
                                repository.getNearestByOperatorKeys(
                                    lat = refLat,
                                    lon = refLon,
                                    operatorKeys = matchedOperatorKeys,
                                    limit = nearbySearchLimit,
                                    detailBackedBandMask = detailBackedBandMask,
                                    countryOverride = activeCountry
                                )
                            )
                        }
                    }

                    if (fieldSearchesCurrentArea && referenceLocation != null) {
                        globalAntennas.addAll(
                            repository.getNearest(
                                lat = referenceLocation.latitude,
                                lon = referenceLocation.longitude,
                                limit = nearbySearchLimit,
                                detailBackedBandMask = detailBackedBandMask,
                                countryOverride = activeCountry
                            )
                        )
                    }

                    if (targetLat != null && targetLon != null) {
                        resultSortLat = targetLat
                        resultSortLon = targetLon
                        val nearestResults = repository.getNearest(
                            lat = targetLat,
                            lon = targetLon,
                            limit = nearbySearchLimit,
                            detailBackedBandMask = detailBackedBandMask,
                            countryOverride = activeCountry
                        )
                        globalAntennas.addAll(nearestResults)
                    }

                    // --- 3. RECHERCHE DANS LA BASE ANNEXE (RADIO) ---
                    val radioSites = if (radioRepository.isAvailable() && (
                        searchSpec.field in setOf(NearbySearchField.AnfrId, NearbySearchField.SupportId, NearbySearchField.Operator, NearbySearchField.All) ||
                        searchValue.length >= 2
                    )) {
                        radioRepository.searchSites(searchValue, limit = NEARBY_GLOBAL_MAPPING_LIMIT).map { marker ->
                            mapRadioMarkerToUiSite(marker, referenceLocation, context)
                        }
                    } else {
                        emptyList()
                    }

                    // On supprime les doublons éventuels
                    val uniqueGlobalAntennas = globalAntennas
                        .distinctBy { it.idAnfr }
                        .let { antennas ->
                            val sortLat = resultSortLat
                            val sortLon = resultSortLon
                            if (antennas.size > NEARBY_GLOBAL_MAPPING_LIMIT && sortLat != null && sortLon != null) {
                                antennas
                                    .sortedBy { calculateDistance(sortLat, sortLon, it.latitude, it.longitude) }
                                    .take(NEARBY_GLOBAL_MAPPING_LIMIT)
                            } else {
                                antennas.take(NEARBY_GLOBAL_MAPPING_LIMIT)
                            }
                        }

                    // --- FORMATAGE DES RÉSULTATS POUR L'UI ---
                    val frequencyFilteredGlobalAntennas =
                        filterNearbyAntennasByFrequency(uniqueGlobalAntennas, nearbyFrequencyFilter)

                    if (frequencyFilteredGlobalAntennas.isNotEmpty() || radioSites.isNotEmpty()) {
                        val mappedGlobal = if (frequencyFilteredGlobalAntennas.isNotEmpty()) {
                            mapAntennasToUiSites(
                                repository = repository,
                                antennas = frequencyFilteredGlobalAntennas,
                                referenceLocation = referenceLocation,
                                unknownAddressText = unknownAddressText,
                                siteAnfrLabel = siteAnfrLabel
                            )
                        } else {
                            emptyList()
                        }

                        val keepsGeoAreaResults = targetLat != null && targetLon != null &&
                                !filtersOnWholeAddress &&
                                searchSpec.field in setOf(
                                    NearbySearchField.All,
                                    NearbySearchField.Address,
                                    NearbySearchField.City,
                                    NearbySearchField.PostalCode,
                                    NearbySearchField.Gps
                                )

                        val filteredGlobal = if (keepsGeoAreaResults) {
                            mappedGlobal
                        } else if (hasCityAreaSearch) {
                            mappedGlobal.filter { site ->
                                site.anfrIds.any { it in cityAreaIds } || siteAddressMatchesSearch(site, searchValue)
                            }
                        } else if (filtersOnWholeAddress) {
                            mappedGlobal.filter { siteAddressMatchesSearch(it, searchValue) }
                        } else {
                            mappedGlobal.filter { siteMatchesSearch(it, searchSpec) }
                        }

                        val combinedResults = (filteredGlobal + radioSites)
                            .distinctBy { it.idSupport ?: "${it.id}_${it.latitude}_${it.longitude}" }
                            .sortedBy { it.distance }

                        // ✅ On combine les antennes locales filtrées AVEC les antennes lointaines trouvées,
                        // on retire les doublons et on trie tout ça par distance !
                        withContext(Dispatchers.Main) {
                            remoteSearchSites = combinedResults
                            remoteSearchQuery = query
                            hasCompletedInitialLoad = true
                            isSearchingRemote = false
                        }
                    } else {
                        // Rien trouvé à distance, on se contente des résultats locaux
                        withContext(Dispatchers.Main) {
                            remoteSearchSites = emptyList()
                            remoteSearchQuery = query
                            hasCompletedInitialLoad = true
                            isSearchingRemote = false
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.w(TAG_NEAR_EMITTERS, "Remote nearby search failed", e)
                    withContext(Dispatchers.Main) {
                        remoteSearchSites = emptyList()
                        remoteSearchQuery = query
                        hasCompletedInitialLoad = true
                        isSearchingRemote = false
                    }
                }
            }
        } else {
            // Si la requête est trop courte ou que c'est un opérateur, on coupe le logo de chargement
            isSearchingRemote = false
        }
    }

    // ✅ NOUVEAU : On déclare le state ici
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope() // Si pas déjà déclaré plus haut

    // ✅ CORRECTION : On écoute UNIQUEMENT la barre de recherche, pas le GPS !
    LaunchedEffect(searchQuery) {
        // On remonte en haut seulement si l'utilisateur est en train de faire une recherche manuelle
        if (searchQuery.isNotEmpty() && filteredSites.isNotEmpty() && lazyListState.firstVisibleItemIndex > 0) {
            coroutineScope.launch {
                lazyListState.animateScrollToItem(0)
            }
        }
    }

    Scaffold(
        containerColor = mainBgColor,
        topBar = {
            GeoTowerBackTopBar(
                title = stringResource(R.string.appstrings_near_emitters_title),
                onBack = { safeBackNavigation.navigateBack() },
                backgroundColor = mainBgColor,
                backEnabled = !safeBackNavigation.isLocked,
                showBackButton = !AppConfig.isBottomNavRootTab("nearby"),
                actionsWidth = 48.dp,
                actions = {
                    fr.geotower.ui.components.PageCustomizationHint(
                        page = fr.geotower.utils.PageScrollPrefs.NEARBY,
                        onOpenSettings = { safeClick { showNearbySettingsSheet = true } }
                    ) {
                        IconButton(onClick = { safeClick { showNearbySettingsSheet = true } }) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = stringResource(R.string.appstrings_settings_title),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        // 🚨 CORRECTION : On applique uniquement le padding du haut pour glisser sous les boutons
        Column(modifier = Modifier.padding(top = padding.calculateTopPadding()).fillMaxSize()) {
            nearbyOrder.forEach { block ->
                when (block) {
                    "search" -> {
                        if (showSearchBar) {
                            Column(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp))) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = {
                                        searchQuery = it
                                        maxItemsToShow = 100
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(16.dp)),
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.appstrings_search_city_or_id),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Default.Search, null) },
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                        imeAction = androidx.compose.ui.text.input.ImeAction.Search
                                    ),
                                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                        onSearch = { focusManager.clearFocus() }
                                    ),
                                    trailingIcon = {
                                        if (isSearchingRemote) {
                                            LoadingIndicator(modifier = Modifier.size(sizing.component(20.dp)), color = MaterialTheme.colorScheme.primary)
                                        } else if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Close, stringResource(R.string.appstrings_clear)) }
                                        }
                                    },
                                    singleLine = true,
                                    shape = if (useOneUi) RoundedCornerShape(28.dp) else RoundedCornerShape(24.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedContainerColor = if (useOneUi) cardColor else Color.Transparent,
                                        focusedContainerColor = if (useOneUi) cardColor else Color.Transparent
                                    )
                                )

                                val explicitOperatorSuggestions = remember(searchQuery) {
                                    if (extractExplicitOperatorQuery(searchQuery) != null) {
                                        suggestOperatorsForExplicitQuery(searchQuery)
                                    } else {
                                        emptyList()
                                    }
                                }
                                if (explicitOperatorSuggestions.isNotEmpty()) {
                                    NearbyOperatorSuggestionsRow(
                                        operators = explicitOperatorSuggestions,
                                        useOneUi = useOneUi,
                                        onOperatorClick = { spec ->
                                            searchQuery = "op:${spec.label}"
                                            maxItemsToShow = 100
                                            focusManager.clearFocus()
                                        }
                                    )
                                } else if (showSearchSuggestions) {
                                    NearbyQuickSearchSuggestions(
                                        useOneUi = useOneUi,
                                        onSuggestionClick = { suggestion ->
                                            searchQuery = suggestion
                                            maxItemsToShow = 100
                                        }
                                    )
                                }

                                if (!isLoading) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = sizing.spacing(32.dp), end = sizing.spacing(8.dp), top = sizing.spacing(8.dp)),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (filteredSites.isNotEmpty()) {
                                            Text(
                                                text = pluralStringResource(R.plurals.sites_found, filteredSites.size, filteredSites.size),
                                                style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                                        }
                                        androidx.compose.material3.Surface(
                                            onClick = {
                                                safeClick("nearby_country_switch") {
                                                    manualCountry = when (manualCountry) {
                                                        null -> fr.geotower.data.db.DatabaseCountry.FR
                                                        fr.geotower.data.db.DatabaseCountry.FR -> fr.geotower.data.db.DatabaseCountry.CA
                                                        fr.geotower.data.db.DatabaseCountry.CA -> null
                                                    }
                                                    showNearbySwitchToast = true
                                                    nearbySwitchCheckTrigger++
                                                    manualCountry?.let { chosen ->
                                                        if (chosen != activeCountry) {
                                                            fr.geotower.data.db.DatabaseCountryStore.setActive(context, chosen)
                                                            refreshTrigger++
                                                        }
                                                    }
                                                }
                                            },
                                            shape = CircleShape,
                                            color = if (isNearbyUsingOnlineDb) {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            }
                                        ) {
                                            val countryPrefix = if (manualCountry == null) "Auto·${activeCountry.code}" else activeCountry.code
                                            val sourceLabel = stringResource(
                                                if (isNearbyUsingOnlineDb) R.string.country_db_source_online else R.string.country_db_source_local
                                            )
                                            Text(
                                                text = "$countryPrefix · $sourceLabel",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isNearbyUsingOnlineDb) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        IconButton(onClick = { safeClick { showNearbyFrequencyFiltersSheet = true } }) {
                                            Box {
                                                Icon(
                                                    Icons.Default.FilterList,
                                                    contentDescription = stringResource(R.string.appstrings_filter),
                                                    tint = if (activeFilterSummary != null) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                                if (activeFilterSummary != null) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primary)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "sites" -> {
                        if (activeFilterSummary != null) {
                            ActiveMapFiltersBanner(
                                summary = activeFilterSummary,
                                onClick = { safeClick { showActiveFiltersDialog = true } },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = sizing.spacing(16.dp),
                                        vertical = sizing.spacing(4.dp)
                                    )
                            )
                        }
                        if (showNearbySites) {
                            GeoTowerPullToRefreshBox(
                                isRefreshing = isRefreshing,
                                onRefresh = {
                                    if (!isRefreshing && searchCenter != null) {
                                        isRefreshing = true
                                        refreshTrigger++
                                    }
                                },
                                enabled = searchCenter != null && !isLoading && searchQuery.isBlank() && filteredSites.isNotEmpty(),
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                when {
                                    // Localisation indisponible (permission coupée OU GPS éteint) : impossible de
                                    // chercher les antennes à proximité. Une recherche par ville/adresse reste
                                    // possible → on laisse passer ses résultats.
                                    !isLocationReady && filteredSites.isEmpty() && !isSearchingRemote -> {
                                        LocationUnavailableMessage(
                                            readiness = readiness,
                                            onFixClick = onFixLocation,
                                            modifier = Modifier.align(Alignment.Center)
                                        )
                                    }
                                    searchCenter == null && filteredSites.isEmpty() && !isSearchingRemote -> {
                                        Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                                            LoadingIndicator()
                                            Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                                            Text(stringResource(R.string.appstrings_search_gps), style = sizing.textStyle(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                    filteredSites.isEmpty() && (isLoading || isSearchingRemote || isResolvingInitialLocation || (!hasCompletedInitialLoad && searchQuery.isBlank())) -> {
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .padding(horizontal = sizing.spacing(32.dp)),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            LoadingIndicator()
                                            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                                            Text(
                                                text = stringResource(R.string.appstrings_nearby_loading_title),
                                                style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
                                            Text(
                                                text = stringResource(R.string.appstrings_nearby_loading_desc),
                                                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    filteredSites.isEmpty() -> {
                                        Text(stringResource(R.string.appstrings_no_sites_found), modifier = Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.secondary)
                                    }
                                    else -> {
                                        LazyColumn(
                                            state = lazyListState,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .geoTowerLazyListFadingEdge(lazyListState)
                                                .pageScrollbar(PageScrollPrefs.NEARBY, lazyListState),
                                            // 🚨 CORRECTION : On ajoute l'espacement de la barre de navigation à la fin
                                            contentPadding = PaddingValues(
                                                start = sizing.spacing(16.dp),
                                                top = sizing.spacing(16.dp),
                                                end = sizing.spacing(16.dp),
                                                bottom = sizing.spacing(16.dp) + (if (AppConfig.isBottomNavRootTab("nearby")) sizing.component(88.dp) else 0.dp) +
                                                    androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                                            ),
                                            verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
                                        ) {
                                            items(filteredSites, key = { it.idSupport ?: "${it.id}_${it.latitude}_${it.longitude}" }) { site ->
                                                EmitterCard(
                                                    site = site,
                                                    useOneUi = useOneUi,
                                                    cardShape = cardShape,
                                                    cardColor = cardColor,
                                                    cardBorder = cardBorder,
                                                    priorityOperatorKey = searchedOperatorKey
                                                ) {
                                                    val prefs = context.getSharedPreferences("GeoTowerPrefs", Context.MODE_PRIVATE)
                                                    prefs.edit()
                                                        .putFloat("clicked_lat", site.latitude.toFloat())
                                                        .putFloat("clicked_lon", site.longitude.toFloat())
                                                        .apply()

                                                    if (onSupportClick != null) {
                                                        onSupportClick(site, searchedOperatorKey)
                                                    } else {
                                                        val highlightedOperatorParam = searchedOperatorKey?.let { "?operator=$it" }.orEmpty()
                                                        val supportId = site.idSupport?.takeIf { it.isNotBlank() }
                                                            ?: site.anfrIds.firstOrNull()?.takeIf { it.isNotBlank() }
                                                            ?: site.id.toString()
                                                        navController.navigate("support_detail/${Uri.encode(supportId)}$highlightedOperatorParam")
                                                    }
                                                }
                                            }

                                            item {
                                                val canShowMoreSites = hasMoreNearbySites ||
                                                    filteredSites.size >= maxItemsToShow ||
                                                    remoteSearchSites.size >= maxItemsToShow
                                                if (canShowMoreSites) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            safeClick("nearby_load_more_sites") {
                                                                maxItemsToShow += NEARBY_VISIBLE_PAGE_SIZE
                                                            }
                                                        },
                                                        modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(8.dp), bottom = sizing.spacing(24.dp)),
                                                        shape = RoundedCornerShape(16.dp),
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Search,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(sizing.component(18.dp))
                                                        )
                                                        Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                                                        Text(stringResource(R.string.appstrings_load_more_sites), fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }

                                        // Pastille « haut / bas de page » : les deux boutons sont
                                        // désormais réglables séparément (Perso. des pages).
                                        val isBottomNavActive = AppConfig.isBottomNavRootTab("nearby")
                                        val rawBottomNavPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                                        val scrollButtonsBottomPadding = when {
                                            isBottomNavActive && uiStyle.useOneUi -> {
                                                val oneUiBottomInset = if (rawBottomNavPadding > 24.dp) {
                                                    // Navigation système par barre (3 boutons / Android 7) : aligner sur GeoTowerBottomNavBar.
                                                    rawBottomNavPadding
                                                } else {
                                                    (rawBottomNavPadding * 0.15f).coerceAtMost(4.dp)
                                                }
                                                sizing.component(58.dp) + sizing.spacing(28.dp) + oneUiBottomInset
                                            }
                                            isBottomNavActive -> {
                                                sizing.component(64.dp) + rawBottomNavPadding + sizing.spacing(16.dp)
                                            }
                                            else -> {
                                                sizing.spacing(24.dp) + rawBottomNavPadding
                                            }
                                        }

                                        PageScrollEdgeButtons(
                                            page = PageScrollPrefs.NEARBY,
                                            listState = lazyListState,
                                            bottomPadding = scrollButtonsBottomPadding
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

    if (showNearbyFrequencyFiltersSheet) {
        NearbyFrequencyFilterSheet(
            prefs = prefs,
            sheetState = frequencyFiltersSheetState,
            referenceLat = (searchCenter ?: userLocation)?.latitude,
            referenceLon = (searchCenter ?: userLocation)?.longitude,
            onDismiss = { showNearbyFrequencyFiltersSheet = false }
        )
    }

    if (showActiveFiltersDialog && activeFilterSummary != null) {
        ActiveMapFiltersDialog(
            summary = activeFilterSummary,
            onDisable = {
                MapFilterDefaults.applyReference(
                    prefs = prefs,
                    reference = MapFilterDefaults.reference(prefs)
                )
                activeFilterDefaultsVersion++
                showActiveFiltersDialog = false
            },
            onMakePermanent = {
                MapFilterDefaults.persistCurrentAsDefault(prefs)
                activeFilterDefaultsVersion++
                showActiveFiltersDialog = false
            },
            onDismiss = { showActiveFiltersDialog = false },
            usePaneScoped = false
        )
    }

    if (showNearbySettingsSheet) {
        NearbySettingsSheet(
            nearbyOrder = nearbyOrder,
            onOrderChange = { newOrder ->
                nearbyOrder = newOrder
                prefs.edit().putString("nearby_order", newOrder.joinToString(",")).apply()
            },
            showSearch = showSearchBar,
            onSearchChange = {
                showSearchBar = it
                prefs.edit().putBoolean("show_search_bar", it).apply()
            },
            showSuggestions = showSearchSuggestions,
            onSuggestionsChange = {
                showSearchSuggestions = it
                prefs.edit().putBoolean("show_search_suggestions", it).apply()
            },
            showSites = showNearbySites,
            onSitesChange = {
                showNearbySites = it
                prefs.edit().putBoolean("show_nearby_sites", it).apply()
            },
            onDismiss = { showNearbySettingsSheet = false },
            onBack = { showNearbySettingsSheet = false },
            sheetState = settingsSheetState,
            useOneUi = uiStyle.useOneUi,
            bubbleColor = uiStyle.bubbleColor
        )
    }
}

private const val PREF_NEARBY_OPERATOR_FILTER_METRO_EXPANDED = "map_operator_filter_metro_expanded"
private const val PREF_NEARBY_OPERATOR_FILTER_OVERSEAS_EXPANDED = "map_operator_filter_overseas_expanded"
private const val PREF_NEARBY_OPERATOR_FILTER_CANADA_EXPANDED = "map_operator_filter_canada_expanded"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NearbyFrequencyFilterSheet(
    prefs: SharedPreferences,
    sheetState: SheetState,
    referenceLat: Double?,
    referenceLon: Double?,
    onDismiss: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    var selectedOperatorKeys by AppConfig.selectedOperatorKeys
    var show2G by AppConfig.showTechno2G
    var show3G by AppConfig.showTechno3G
    var show4G by AppConfig.showTechno4G
    var show5G by AppConfig.showTechno5G
    var showFH by AppConfig.showTechnoFH

    var showSitesInService by AppConfig.showSitesInService
    var showSitesOutOfService by AppConfig.showSitesOutOfService
    var showProjectSites by AppConfig.showProjectSites
    var showOnlyZbSites by AppConfig.showOnlyZbSites
    var hideUndergroundSites by AppConfig.hideUndergroundSites

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = sizing.spacing(24.dp))
                .padding(bottom = sizing.spacing(48.dp))
        ) {
            val activeCountry by fr.geotower.data.db.DatabaseCountryStore.activeCountryState
            val isFranceSelected = activeCountry == fr.geotower.data.db.DatabaseCountry.FR

            SectionTitle(stringResource(R.string.appstrings_operators_title))
            fun saveOperatorSelection(next: Set<String>) {
                AppConfig.saveSelectedOperatorKeys(prefs, next)
                selectedOperatorKeys = AppConfig.selectedOperatorKeys.value
            }
            if (isFranceSelected) {
                val metroOperators = listOfNotNull(
                    OperatorColors.specForKey(OperatorColors.ORANGE_KEY),
                    OperatorColors.specForKey(OperatorColors.SFR_KEY),
                    OperatorColors.specForKey(OperatorColors.BOUYGUES_KEY)?.copy(label = "Bouygues"),
                    OperatorColors.specForKey(OperatorColors.FREE_KEY)?.copy(label = "Free")
                )
                val activeOverseasZone = if (referenceLat != null && referenceLon != null) {
                    OperatorZones.detectOverseasZone(referenceLat, referenceLon)
                } else {
                    null
                }
                val overseasGroupedOperators = OperatorZones.overseasGroups.map { group ->
                    stringResource(group.labelResId) to group.operators()
                }
                val defaultOperatorKey = OperatorColors.keyFor(AppConfig.defaultOperator.value)
                val defaultOperatorIsMetro = metroOperators.any { it.key == defaultOperatorKey }
                val defaultOperatorIsOverseas = OperatorColors.overseas.any { it.key == defaultOperatorKey }
                var isCurrentZoneExpanded by remember(activeOverseasZone?.id) {
                    mutableStateOf(true)
                }
                var isMetroExpanded by remember(defaultOperatorKey, activeOverseasZone?.id) {
                    mutableStateOf(
                        if (activeOverseasZone != null) false
                        else prefs.getBoolean(PREF_NEARBY_OPERATOR_FILTER_METRO_EXPANDED, defaultOperatorIsMetro)
                    )
                }
                var isOverseasExpanded by remember(defaultOperatorKey, activeOverseasZone?.id) {
                    mutableStateOf(
                        if (activeOverseasZone != null) false
                        else prefs.getBoolean(PREF_NEARBY_OPERATOR_FILTER_OVERSEAS_EXPANDED, defaultOperatorIsOverseas)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    if (activeOverseasZone != null) {
                        OperatorFilterGroup(
                            title = "${stringResource(activeOverseasZone.labelResId)} · ${stringResource(R.string.operator_zone_current)}",
                            operators = activeOverseasZone.operators(),
                            selectedKeys = selectedOperatorKeys,
                            isExpanded = isCurrentZoneExpanded,
                            onExpandedChange = { isCurrentZoneExpanded = it },
                            onSelectionChange = ::saveOperatorSelection
                        )
                    }
                    OperatorFilterGroup(
                        title = stringResource(R.string.operator_region_metro),
                        operators = metroOperators,
                        selectedKeys = selectedOperatorKeys,
                        isExpanded = isMetroExpanded,
                        onExpandedChange = {
                            isMetroExpanded = it
                            if (activeOverseasZone == null) {
                                prefs.edit().putBoolean(PREF_NEARBY_OPERATOR_FILTER_METRO_EXPANDED, it).apply()
                            }
                        },
                        onSelectionChange = ::saveOperatorSelection
                    )
                    OperatorFilterGroup(
                        title = stringResource(R.string.operator_region_overseas),
                        operators = OperatorColors.overseas,
                        selectedKeys = selectedOperatorKeys,
                        isExpanded = isOverseasExpanded,
                        onExpandedChange = {
                            isOverseasExpanded = it
                            if (activeOverseasZone == null) {
                                prefs.edit().putBoolean(PREF_NEARBY_OPERATOR_FILTER_OVERSEAS_EXPANDED, it).apply()
                            }
                        },
                        onSelectionChange = ::saveOperatorSelection,
                        groupedOperators = overseasGroupedOperators
                    )
                }
            } else {
                var isCanadaExpanded by remember {
                    mutableStateOf(prefs.getBoolean(PREF_NEARBY_OPERATOR_FILTER_CANADA_EXPANDED, true))
                }
                OperatorFilterGroup(
                    title = stringResource(R.string.country_name_ca),
                    operators = OperatorColors.canada,
                    selectedKeys = selectedOperatorKeys,
                    isExpanded = isCanadaExpanded,
                    onExpandedChange = {
                        isCanadaExpanded = it
                        prefs.edit().putBoolean(PREF_NEARBY_OPERATOR_FILTER_CANADA_EXPANDED, it).apply()
                    },
                    onSelectionChange = ::saveOperatorSelection
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(28.dp)))
            SectionTitle(stringResource(R.string.appstrings_technologies_title))
            Row(horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)), modifier = Modifier.fillMaxWidth()) {
                SelectableButton("5G", show5G, Modifier.weight(1f)) {
                    show5G = it
                    prefs.edit().putBoolean("show_techno_5g", it).apply()
                }
                SelectableButton("4G", show4G, Modifier.weight(1f)) {
                    show4G = it
                    prefs.edit().putBoolean("show_techno_4g", it).apply()
                }
                SelectableButton("3G", show3G, Modifier.weight(1f)) {
                    show3G = it
                    prefs.edit().putBoolean("show_techno_3g", it).apply()
                }
                SelectableButton("2G", show2G, Modifier.weight(1f)) {
                    show2G = it
                    prefs.edit().putBoolean("show_techno_2g", it).apply()
                }
                if (fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value != fr.geotower.data.db.DatabaseCountry.CA) {
                    SelectableButton("FH", showFH, Modifier.weight(1f)) {
                        showFH = it
                        prefs.edit().putBoolean("show_techno_fh", it).apply()
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(28.dp)))
            SectionTitle(stringResource(R.string.appstrings_frequencies_title))
            val isCanadaActive = fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value == fr.geotower.data.db.DatabaseCountry.CA
            androidx.compose.animation.AnimatedVisibility(visible = show5G) {
                Column {
                    FreqRow("5G") {
                        if (isCanadaActive) {
                            FilterToggleButton("600 MHz", "f5g_600", AppConfig.f5G_600, prefs)
                            FilterToggleButton("700 MHz", "f5g_700", AppConfig.f5G_700, prefs)
                            FilterToggleButton("850 MHz", "f5g_850", AppConfig.f5G_850, prefs)
                            FilterToggleButton("1900 MHz (PCS)", "f5g_1900", AppConfig.f5G_1900, prefs)
                            FilterToggleButton("2000 MHz (AWS-4)", "f5g_2000", AppConfig.f5G_2000, prefs)
                            FilterToggleButton("2100 MHz (AWS)", "f5g_2100", AppConfig.f5G_2100, prefs)
                            FilterToggleButton("2600 MHz (BRS)", "f5g_2600", AppConfig.f5G_2600, prefs)
                            FilterToggleButton("3500 MHz", "f5g_3500", AppConfig.f5G_3500, prefs)
                            FilterToggleButton("3800 MHz", "f5g_3800", AppConfig.f5G_3800, prefs)
                            FilterToggleButton("26/28/38 GHz", "f5g_26000", AppConfig.f5G_26000, prefs)
                        } else {
                            FilterToggleButton("700 MHz", "f5g_700", AppConfig.f5G_700, prefs)
                            FilterToggleButton("1400 MHz (exp)", "f5g_1400", AppConfig.f5G_1400, prefs)
                            FilterToggleButton("2100 MHz", "f5g_2100", AppConfig.f5G_2100, prefs)
                            FilterToggleButton("3500 MHz", "f5g_3500", AppConfig.f5G_3500, prefs)
                            FilterToggleButton("4200 MHz (exp)", "f5g_4200", AppConfig.f5G_4200, prefs)
                            FilterToggleButton("26 GHz (exp)", "f5g_26000", AppConfig.f5G_26000, prefs)
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(visible = show4G) {
                Column {
                    FreqRow("4G") {
                        if (isCanadaActive) {
                            FilterToggleButton("600 MHz", "f4g_600", AppConfig.f4G_600, prefs)
                            FilterToggleButton("700 MHz", "f4g_700", AppConfig.f4G_700, prefs)
                            FilterToggleButton("850 MHz", "f4g_800", AppConfig.f4G_800, prefs)
                            FilterToggleButton("1900 MHz (PCS)", "f4g_1800", AppConfig.f4G_1800, prefs)
                            FilterToggleButton("2100 MHz (AWS)", "f4g_2100", AppConfig.f4G_2100, prefs)
                            FilterToggleButton("2300 MHz (WCS)", "f4g_2300", AppConfig.f4G_2300, prefs)
                            FilterToggleButton("2600 MHz (BRS)", "f4g_2600", AppConfig.f4G_2600, prefs)
                            FilterToggleButton("3500 MHz", "f4g_3500", AppConfig.f4G_3500, prefs)
                        } else {
                            FilterToggleButton("700 MHz", "f4g_700", AppConfig.f4G_700, prefs)
                            FilterToggleButton("800 MHz", "f4g_800", AppConfig.f4G_800, prefs)
                            FilterToggleButton("900 MHz", "f4g_900", AppConfig.f4G_900, prefs)
                            FilterToggleButton("1800 MHz", "f4g_1800", AppConfig.f4G_1800, prefs)
                            FilterToggleButton("2100 MHz", "f4g_2100", AppConfig.f4G_2100, prefs)
                            FilterToggleButton("2600 MHz", "f4g_2600", AppConfig.f4G_2600, prefs)
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(visible = show3G) {
                Column {
                    FreqRow("3G") {
                        if (isCanadaActive) {
                            FilterToggleButton("850 MHz", "f3g_900", AppConfig.f3G_900, prefs)
                            FilterToggleButton("1900 MHz (PCS)", "f3g_1900", AppConfig.f3G_1900, prefs)
                            FilterToggleButton("2100 MHz (AWS)", "f3g_2100", AppConfig.f3G_2100, prefs)
                        } else {
                            FilterToggleButton("900 MHz", "f3g_900", AppConfig.f3G_900, prefs)
                            FilterToggleButton("2100 MHz", "f3g_2100", AppConfig.f3G_2100, prefs)
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(visible = show2G) {
                Column {
                    FreqRow("2G") {
                        if (isCanadaActive) {
                            FilterToggleButton("850 MHz", "f2g_900", AppConfig.f2G_900, prefs)
                            FilterToggleButton("1900 MHz (PCS)", "f2g_1800", AppConfig.f2G_1800, prefs)
                        } else {
                            FilterToggleButton("900 MHz", "f2g_900", AppConfig.f2G_900, prefs)
                            FilterToggleButton("1800 MHz", "f2g_1800", AppConfig.f2G_1800, prefs)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(28.dp)))
            SectionTitle(stringResource(R.string.appstrings_site_display_title))
            Row(horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp)), modifier = Modifier.fillMaxWidth()) {
                SelectableButton(
                    label = stringResource(R.string.appstrings_sites_in_service_label),
                    isSelected = showSitesInService,
                    modifier = Modifier.weight(1f)
                ) {
                    showSitesInService = it
                    prefs.edit().putBoolean("show_sites_in_service", it).apply()
                }

                SelectableButton(
                    label = stringResource(R.string.appstrings_sites_out_of_service_label),
                    isSelected = showSitesOutOfService,
                    modifier = Modifier.weight(1f),
                    selectedColor = MaterialTheme.colorScheme.error
                ) {
                    showSitesOutOfService = it
                    prefs.edit().putBoolean("show_sites_out_of_service", it).apply()
                }

                SelectableButton(
                    label = stringResource(R.string.appstrings_sites_project_label),
                    isSelected = showProjectSites,
                    modifier = Modifier.weight(1f),
                    selectedColor = ProjectFilterColor
                ) {
                    showProjectSites = it
                    prefs.edit().putBoolean(AppConfig.PREF_SHOW_PROJECT_SITES, it).apply()
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

            SelectableButton(
                label = stringResource(R.string.appstrings_show_only_zb_sites_label),
                isSelected = showOnlyZbSites,
                modifier = Modifier.fillMaxWidth(),
                selectedColor = MaterialTheme.colorScheme.tertiary
            ) {
                showOnlyZbSites = it
                prefs.edit().putBoolean(AppConfig.PREF_SHOW_ONLY_ZB_SITES, it).apply()
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

            SelectableButton(
                label = stringResource(R.string.appstrings_hide_underground_sites_label),
                isSelected = hideUndergroundSites,
                modifier = Modifier.fillMaxWidth()
            ) {
                hideUndergroundSites = it
                prefs.edit().putBoolean(AppConfig.PREF_HIDE_UNDERGROUND_SITES, it).apply()
            }
        }
    }
}


@Composable
private fun NearbyQuickSearchSuggestions(
    useOneUi: Boolean,
    onSuggestionClick: (String) -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    var showSearchHelp by remember { mutableStateOf(false) }
    val suggestions = listOf(
        NearbySearchSuggestion(stringResource(R.string.appstrings_nearby_search_suggestion_city), "ville:"),
        NearbySearchSuggestion(stringResource(R.string.appstrings_nearby_search_suggestion_pylon), "type:pylone"),
        NearbySearchSuggestion(stringResource(R.string.appstrings_nearby_search_suggestion_roof), "type:toit"),
        NearbySearchSuggestion("ID ANFR", "anfr:"),
        NearbySearchSuggestion("Support", "support:"),
        NearbySearchSuggestion(stringResource(R.string.appstrings_nearby_search_suggestion_postal_code), "cp:"),
        NearbySearchSuggestion("GPS", "gps:")
    )

    if (showSearchHelp) {
        NearbySearchHelpDialog(onDismiss = { showSearchHelp = false })
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = sizing.spacing(16.dp), top = sizing.spacing(8.dp), end = sizing.spacing(16.dp)),
        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = { showSearchHelp = true },
            shape = if (useOneUi) RoundedCornerShape(50) else RoundedCornerShape(sizing.component(16.dp)),
            contentPadding = PaddingValues(horizontal = sizing.spacing(10.dp), vertical = sizing.spacing(6.dp)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.secondary
            )
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = stringResource(R.string.appstrings_nearby_search_help_content_description),
                modifier = Modifier.size(sizing.component(16.dp))
            )
        }

        suggestions.forEach { suggestion ->
            OutlinedButton(
                onClick = { onSuggestionClick(suggestion.query) },
                shape = if (useOneUi) RoundedCornerShape(50) else RoundedCornerShape(sizing.component(16.dp)),
                contentPadding = PaddingValues(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(6.dp)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = suggestion.label,
                    style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NearbyOperatorSuggestionsRow(
    operators: List<OperatorColorSpec>,
    useOneUi: Boolean,
    onOperatorClick: (OperatorColorSpec) -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = sizing.spacing(16.dp), top = sizing.spacing(8.dp), end = sizing.spacing(16.dp)),
        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        operators.forEach { spec ->
            OutlinedButton(
                onClick = { onOperatorClick(spec) },
                shape = if (useOneUi) RoundedCornerShape(50) else RoundedCornerShape(sizing.component(16.dp)),
                contentPadding = PaddingValues(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(6.dp)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Box(
                    modifier = Modifier
                        .size(sizing.component(10.dp))
                        .background(Color(spec.colorArgb), CircleShape)
                )
                Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                Text(
                    text = spec.label,
                    style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NearbySearchHelpDialog(onDismiss: () -> Unit) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                modifier = Modifier.size(sizing.component(24.dp))
            )
        },
        title = {
            Text(
                text = stringResource(R.string.appstrings_nearby_search_help_title),
                style = sizing.textStyle(MaterialTheme.typography.headlineSmall),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                NearbySearchHelpLine("ville:Lyon", stringResource(R.string.appstrings_nearby_search_help_city_desc))
                NearbySearchHelpLine("adresse:rue de Paris", stringResource(R.string.appstrings_nearby_search_help_address_desc))
                NearbySearchHelpLine("cp:75001", stringResource(R.string.appstrings_nearby_search_help_postal_desc))
                NearbySearchHelpLine("gps:48.8566,2.3522", stringResource(R.string.appstrings_nearby_search_help_gps_desc))
                NearbySearchHelpLine("anfr:123456", stringResource(R.string.appstrings_nearby_search_help_anfr_desc))
                NearbySearchHelpLine("support:123456", stringResource(R.string.appstrings_nearby_search_help_support_desc))
                NearbySearchHelpLine("op:Orange", stringResource(R.string.appstrings_nearby_search_help_operator_desc))
                NearbySearchHelpLine("zb", stringResource(R.string.appstrings_nearby_search_help_zb_desc))
                NearbySearchHelpLine("tech:5G", stringResource(R.string.appstrings_nearby_search_help_tech_desc))
                NearbySearchHelpLine("type:pylone", stringResource(R.string.appstrings_nearby_search_help_type_desc))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.appstrings_nearby_search_help_ok), style = sizing.textStyle(MaterialTheme.typography.labelLarge))
            }
        }
    )
}

@Composable
private fun NearbySearchHelpLine(
    code: String,
    description: String
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(2.dp))) {
        Text(
            text = code,
            style = sizing.textStyle(MaterialTheme.typography.labelLarge),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = description,
            style = sizing.textStyle(MaterialTheme.typography.bodySmall),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatNearbySupportHeight(heightMeters: Double?, isMi: Boolean): String? {
    if (heightMeters == null || heightMeters <= 0.0) return null
    return if (isMi) {
        val feet = (heightMeters * 3.28084).roundToInt()
        if (feet > 0) "$feet ft" else null
    } else {
        if (heightMeters % 1.0 == 0.0) "${heightMeters.toInt()} m"
        else String.format(Locale.US, "%.1f m", heightMeters)
    }
}

@Composable
fun EmitterCard(
    site: UiSite,
    useOneUi: Boolean,
    cardShape: Shape,
    cardColor: Color,
    cardBorder: BorderStroke? = null,
    priorityOperatorKey: String? = null,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    val isMi = AppConfig.distanceUnit.intValue == 1
    val distanceLabel = formatNearbyDistanceLabel(site.distance, isMi)

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(if (useOneUi) 0.dp else 2.dp)
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(12.dp)), verticalAlignment = Alignment.CenterVertically) {

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(sizing.component(64.dp))) {
                Box(
                    modifier = Modifier
                        .size(sizing.component(42.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(sizing.component(24.dp))
                    )
                }
                Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))

                Text(
                    text = distanceLabel.primaryText,
                    style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
                distanceLabel.secondaryText?.let { secondaryText ->
                    Text(
                        text = secondaryText,
                        style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))

            OperatorGrid(operators = site.operators, priorityOperatorKey = priorityOperatorKey)

            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = site.address, style = sizing.textStyle(MaterialTheme.typography.bodyMedium), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                // Nature du support entre l'adresse et la ville (traduite comme sur la fiche site).
                val supportItems = site.supports.ifEmpty {
                    site.supportTypes.map { UiSupportInfo(type = it, height = null) }
                }
                val supportTypeLabel = supportItems
                    .filter { it.type.isNotBlank() }
                    .map { support ->
                        val translatedNature = AnfrDisplayText.nature(support.type)
                        val formattedHeight = formatNearbySupportHeight(support.height, isMi)
                        if (formattedHeight != null) {
                            "$translatedNature ($formattedHeight)"
                        } else {
                            translatedNature
                        }
                    }
                    .distinct()
                    .joinToString(" • ")
                if (supportTypeLabel.isNotBlank()) {
                    Text(
                        text = supportTypeLabel,
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(text = site.description, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun OperatorGrid(operators: List<String>, priorityOperatorKey: String? = null) {
    val sizing = LocalGeoTowerUiSizing.current
    val defaultOp = AppConfig.defaultOperator.value.uppercase()
    val baseOrder = OperatorColors.orderedKeys
    val priorityList = mutableListOf<String>()
    fun addPriorityOperator(key: String?) {
        if (key != null && key !in priorityList) priorityList.add(key)
    }

    addPriorityOperator(priorityOperatorKey)
    addPriorityOperator(OperatorColors.keyFor(defaultOp))
    baseOrder.forEach { if (!priorityList.contains(it)) priorityList.add(it) }

    val parsedOperators = operators.flatMap { op ->
        val keys = OperatorColors.keysFor(op)
        if (keys.isNotEmpty()) keys else listOf(op)
    }.filter { it.isNotBlank() }.distinct()
    val sortedOperators = priorityList.filter { priorityOp ->
        priorityOp in parsedOperators
    } + parsedOperators.filter { it !in priorityList }
    val displayOps = sortedOperators.take(4)

    Column(
        modifier = Modifier
            .size(sizing.component(56.dp))
            .clip(RoundedCornerShape(6.dp))
    ) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            GridCell(opName = displayOps.getOrNull(0), modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(sizing.spacing(2.dp)))
            GridCell(opName = displayOps.getOrNull(1), modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(sizing.spacing(2.dp)))
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            GridCell(opName = displayOps.getOrNull(2), modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(sizing.spacing(2.dp)))
            GridCell(opName = displayOps.getOrNull(3), modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun GridCell(opName: String?, modifier: Modifier = Modifier) {
    val iconRes = OperatorLogos.drawableRes(opName)
    val spec = OperatorColors.specForKey(opName)

    val cornerShape = RoundedCornerShape(6.dp)
    val fallbackColor = spec?.let { Color(it.colorArgb) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(cornerShape)
            .background(
                when {
                    iconRes != null -> Color.Transparent
                    fallbackColor != null -> fallbackColor.copy(alpha = 0.14f)
                    else -> Color.Gray.copy(alpha = 0.1f)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (iconRes != null) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(cornerShape)
            )
        } else if (spec != null && fallbackColor != null) {
            Text(
                text = spec.label.take(1).uppercase(),
                color = fallbackColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
    val res = FloatArray(1)
    Location.distanceBetween(lat1, lon1, lat2, lon2, res)
    return res[0]
}

private fun shouldRefreshNearbySearchCenter(current: Location?, next: Location): Boolean {
    if (current == null) return true
    return calculateDistance(
        current.latitude,
        current.longitude,
        next.latitude,
        next.longitude
    ) >= NEARBY_RELOAD_DISTANCE_METERS
}

private fun filterNearbyAntennasByFrequency(
    antennas: List<LocalisationEntity>,
    frequencyFilter: FrequencyFilterSelection
): List<LocalisationEntity> {
    if (frequencyFilter.isFullyEnabled) return antennas
    return antennas.filter { antenna -> frequencyFilter.matchesAntenna(antenna) }
}

// Une antenne = une ligne (opérateur/ANFR). Plusieurs lignes au même point se regroupent en
// UN site affiché. On sur-échantillonne donc pour qu'il reste assez de sites après regroupement.
private const val NEARBY_ANTENNAS_PER_SITE = 4

private fun nearbyFrequencyQueryLimit(
    visibleLimit: Int,
    frequencyFilter: FrequencyFilterSelection,
    maxQueryLimit: Int = NEARBY_GLOBAL_MAPPING_LIMIT
): Int {
    val safe = visibleLimit.coerceAtLeast(1)
    // 1) Compense le regroupement par site (plusieurs opérateurs sur un même pylône).
    val forGrouping = safe.toLong() * NEARBY_ANTENNAS_PER_SITE
    // 2) Le filtre fréquence retire encore des antennes : on élargit davantage.
    val withFrequency = if (frequencyFilter.isFullyEnabled) forGrouping else forGrouping * 5
    return withFrequency
        .coerceAtMost(maxQueryLimit.toLong())
        .coerceAtLeast(safe.toLong())
        .coerceAtMost(Int.MAX_VALUE.toLong())
        .toInt()
}

private suspend fun mapAntennasToUiSites(
    repository: AnfrRepository,
    antennas: List<LocalisationEntity>,
    referenceLocation: Location?,
    unknownAddressText: String,
    siteAnfrLabel: String,
    siteLimit: Int? = null
): List<UiSite> {
    val groupedSites = antennas.groupBy {
        "${String.format(Locale.US, "%.4f", it.latitude)}_${String.format(Locale.US, "%.4f", it.longitude)}"
    }

    // On regroupe d'abord (cheap), puis on ne garde que les N sites les plus proches AVANT
    // l'enrichissement : inutile d'enrichir les centaines d'antennes sur-échantillonnées.
    val selectedGroups = if (siteLimit != null && referenceLocation != null) {
        groupedSites.values
            .sortedBy { group ->
                val main = group.first()
                calculateDistance(referenceLocation.latitude, referenceLocation.longitude, main.latitude, main.longitude)
            }
            .take(siteLimit.coerceAtLeast(1))
    } else {
        groupedSites.values.toList()
    }

    val idAnfrs = selectedGroups.flatten().map { it.idAnfr }.filter { it.isNotBlank() }.distinct()
    val techniquesById = repository.getTechniqueSummariesByIds(idAnfrs)
    val physiquesById = repository.getPhysiqueSummariesByIds(idAnfrs)

    return selectedGroups.map { list ->
        val main = list.first()
        val dist = referenceLocation?.let {
            calculateDistance(it.latitude, it.longitude, main.latitude, main.longitude)
        } ?: 0f

        val techniques = list.mapNotNull { techniquesById[it.idAnfr] }
        val physiques = list.flatMap { physiquesById[it.idAnfr].orEmpty() }

        val rawOperators = list.mapNotNull { it.operateur }.filter { it.isNotBlank() }
        val effectiveOperators = if (rawOperators.isNotEmpty()) {
            rawOperators
        } else {
            physiques.mapNotNull { it.proprietaire?.takeIf(String::isNotBlank) ?: it.exploitant?.takeIf(String::isNotBlank) }
        }
        val operators = effectiveOperators
            .flatMap { op ->
                val keys = OperatorColors.keysFor(op)
                if (keys.isNotEmpty()) keys else listOf(op)
            }
            .distinct()
        val isZb = list.any { it.isZb == 1 }
        val hasUnderground = list.any { it.hasUndergroundSupport == 1 }
        val isEntirelyProject = list.none { it.isDeclaredActive() }

        val allAddresses = techniques.mapNotNull { it.adresse?.takeIf(String::isNotBlank) }.distinct()
        val fullAddress = allAddresses.firstOrNull()
            ?: unknownAddressText
        val addressParts = splitNearbyAddress(fullAddress, main.idAnfr, siteAnfrLabel)
        val anfrIds = list.map { it.idAnfr }.filter { it.isNotBlank() }.distinct()
        val supportIds = physiques.map { it.idSupport }.filter { it.isNotBlank() }.distinct()
        val supports = physiques
            .groupBy { it.idSupport.ifBlank { it.natureSupport.orEmpty() } }
            .values
            .mapNotNull { entries ->
                val nature = entries.mapNotNull { it.natureSupport?.takeIf(String::isNotBlank) }.firstOrNull()
                    ?: return@mapNotNull null
                val height = entries.mapNotNull { it.hauteur?.takeIf { h -> h > 0.0 } }.maxOrNull()
                UiSupportInfo(type = nature, height = height)
            }
            .distinct()
        val supportTypes = supports.map { it.type }.distinct().ifEmpty {
            physiques.mapNotNull { it.natureSupport?.takeIf(String::isNotBlank) }.distinct()
        }
        val supportText = physiques.flatMap {
            listOfNotNull(it.idSupport, it.natureSupport, it.proprietaire, it.azimutsEtTypes)
        }.joinToString(" ")
        val technicalParts = list.flatMap {
            listOfNotNull(it.filtres, it.frequences, it.azimuts, it.azimutsFh)
        } + techniques.flatMap {
            listOfNotNull(it.technologies, it.statut)
        }
        val technologies = extractNearbyTechnologies(technicalParts)
        val technicalText = (technicalParts + technologies).joinToString(" ")
        val postalCode = extractNearbyPostalCode(fullAddress)
        val city = extractNearbyCity(fullAddress)
        val operatorSearchText = operators.flatMap { key ->
            val spec = OperatorColors.specForKey(key)
            listOfNotNull(key, spec?.label) + spec?.aliases.orEmpty()
        }.joinToString(" ")

        val searchText = listOf(
            fullAddress,
            allAddresses.joinToString(" "),
            addressParts.title,
            addressParts.subtitle,
            postalCode,
            city,
            main.idAnfr,
            main.latitude.toString(),
            main.longitude.toString(),
            operatorSearchText,
            anfrIds.joinToString(" "),
            supportIds.joinToString(" "),
            supportTypes.joinToString(" "),
            supportText,
            technicalText,
            if (isZb) "ZB zone blanche" else null
        ).filterNotNull().joinToString(" ")

        UiSite(
            id = main.idAnfr.toLongOrNull() ?: main.idAnfr.hashCode().toLong(),
            idSupport = supportIds.firstOrNull(),
            distance = dist.toInt(),
            address = addressParts.title,
            description = addressParts.subtitle,
            operators = operators,
            latitude = main.latitude,
            longitude = main.longitude,
            anfrIds = anfrIds,
            supportIds = supportIds,
            supportTypes = supportTypes,
            supports = supports,
            technologies = technologies,
            postalCode = postalCode,
            city = city,
            fullAddress = fullAddress,
            allAddresses = allAddresses,
            technicalText = technicalText,
            supportText = supportText,
            isZb = isZb,
            hasUnderground = hasUnderground,
            isEntirelyProject = isEntirelyProject,
            searchText = searchText
        )
    }
}

private const val NEARBY_HS_OPERATOR_WILDCARD = "*"

private fun normalizeNearbyAnfrId(value: String): String {
    val trimmed = value.trim()
    return trimmed.toLongOrNull()?.toString() ?: trimmed
}

/** Construit la table ANFR -> opérateurs déclarés hors service, à partir de la base HS (comme la carte). */
private fun buildNearbyHsOperatorMap(sitesHs: List<SiteHsEntity>): Map<String, Set<String>> {
    val result = mutableMapOf<String, MutableSet<String>>()
    sitesHs.forEach { hs ->
        val id = normalizeNearbyAnfrId(hs.idAnfr)
        if (id.isBlank()) return@forEach
        val parsedOperators = OperatorColors.keysFor(hs.operateur)
        val operators = if (parsedOperators.isEmpty()) listOf(NEARBY_HS_OPERATOR_WILDCARD) else parsedOperators
        result.getOrPut(id) { mutableSetOf() }.addAll(operators)
    }
    return result
}

/**
 * Récupère les antennes des sites HS les plus proches du centre de recherche.
 * On part des coordonnées de la base HS pour trouver les ANFR proches, puis on charge
 * leurs vraies localisations via [AnfrRepository.getAntennasByIdsInBox] (comme la carte).
 */
private suspend fun getNearestHsAntennas(
    repository: AnfrRepository,
    sitesHs: List<SiteHsEntity>,
    center: Location,
    limit: Int,
    detailBackedBandMask: Int
): List<LocalisationEntity> {
    val nearestHs = sitesHs
        .asSequence()
        .filter { it.idAnfr.isNotBlank() && it.latitude != 0.0 && it.longitude != 0.0 }
        .distinctBy { normalizeNearbyAnfrId(it.idAnfr) }
        .sortedBy { calculateDistance(center.latitude, center.longitude, it.latitude, it.longitude) }
        .take(limit.coerceAtLeast(1))
        .toList()
    if (nearestHs.isEmpty()) return emptyList()

    val ids = nearestHs.map { it.idAnfr }
    // Boîte englobant les sites HS retenus (petite marge pour absorber les écarts de coordonnées).
    val margin = 0.02
    return repository.getAntennasByIdsInBox(
        idAnfrs = ids,
        latNorth = nearestHs.maxOf { it.latitude } + margin,
        lonEast = nearestHs.maxOf { it.longitude } + margin,
        latSouth = nearestHs.minOf { it.latitude } - margin,
        lonWest = nearestHs.minOf { it.longitude } - margin,
        detailBackedBandMask = detailBackedBandMask
    )
}

/** Opérateurs du site déclarés hors service dans la base HS (le joker couvre tous les opérateurs du site). */
private fun nearbyHsOperatorsForSite(site: UiSite, hsOperatorMap: Map<String, Set<String>>): Set<String> {
    if (hsOperatorMap.isEmpty()) return emptySet()
    val matched = site.anfrIds.mapNotNull { hsOperatorMap[normalizeNearbyAnfrId(it)] }
    if (matched.isEmpty()) return emptySet()
    if (matched.any { NEARBY_HS_OPERATOR_WILDCARD in it }) return site.operators.toSet()
    return matched.flatten().toSet()
}

private fun List<UiSite>.applyNearbyDisplayFilters(
    selectedOperatorKeys: Set<String>,
    showInService: Boolean,
    showOutOfService: Boolean,
    showProject: Boolean,
    showOnlyZb: Boolean,
    hideUnderground: Boolean,
    hsOperatorMap: Map<String, Set<String>>
): List<UiSite> {
    val hasOperatorFilter = !selectedOperatorKeys.containsAll(OperatorColors.defaultVisibleKeys)
    return mapNotNull { site ->
        val visibleOperators = if (!hasOperatorFilter) {
            site.operators
        } else {
            site.operators.filter { operator ->
                operator in selectedOperatorKeys ||
                    OperatorColors.keysFor(operator).any { it in selectedOperatorKeys }
            }
        }
        if (hasOperatorFilter && visibleOperators.isEmpty()) return@mapNotNull null

        // Statuts exclusifs, comme sur la carte : un site sans aucune émission en service
        // relève de « En projet », pas de « En service ».
        val statusOk = if (site.isEntirelyProject) {
            showProject
        } else when {
            showInService && showOutOfService -> true
            !showInService && !showOutOfService -> false
            else -> {
                val hsOperators = nearbyHsOperatorsForSite(site, hsOperatorMap)
                val hasInServiceOperator = visibleOperators.any { it !in hsOperators }
                val hasOutOfServiceOperator = visibleOperators.any { it in hsOperators }
                if (showInService) hasInServiceOperator else hasOutOfServiceOperator
            }
        }
        val matches = statusOk &&
            (!showOnlyZb || site.isZb) &&
            (!hideUnderground || !site.hasUnderground)
        if (matches) {
            if (hasOperatorFilter) site.copy(operators = visibleOperators) else site
        } else {
            null
        }
    }
}

/** Retire uniquement les opérateurs masqués : un site partagé reste visible si l'autre opérateur
 * est encore présent. */
private fun List<UiSite>.applyHiddenSiteOperators(context: Context): List<UiSite> {
    if (!HiddenSitesStore.hasAny(context)) return this
    return mapNotNull { site ->
        val siteKey = "${Math.round(site.latitude * 10000.0)}_${Math.round(site.longitude * 10000.0)}"
        val visibleOperators = site.operators.filterNot { operator ->
            val key = OperatorColors.keyFor(operator) ?: operator
            HiddenSitesStore.isHidden(context, siteKey, key)
        }
        if (visibleOperators.isEmpty()) null else site.copy(operators = visibleOperators)
    }
}

private data class NearbyAddressParts(
    val title: String,
    val subtitle: String
)

private fun splitNearbyAddress(fullAddress: String, idAnfr: String, siteAnfrLabel: String): NearbyAddressParts {
    val lastCommaIndex = fullAddress.lastIndexOf(",")
    val title = if (lastCommaIndex != -1) fullAddress.substring(0, lastCommaIndex).trim() else fullAddress
    val subtitle = if (lastCommaIndex != -1) {
        fullAddress.substring(lastCommaIndex + 1).trim()
    } else {
        "$siteAnfrLabel: $idAnfr"
    }
    return NearbyAddressParts(title = title, subtitle = subtitle)
}

private fun parseNearbySearchQuery(raw: String): NearbySearchSpec {
    val trimmed = raw.trim()
    val isHashSearch = trimmed.startsWith("#")
    val strippedTrimmed = if (isHashSearch) trimmed.removePrefix("#").trim() else trimmed
    val splitIndex = strippedTrimmed.indexOf(':')
    val prefix = if (splitIndex > 0) normalizeNearbySearchCompact(strippedTrimmed.substring(0, splitIndex)) else ""
    val rawValue = if (splitIndex > 0) strippedTrimmed.substring(splitIndex + 1).trim() else strippedTrimmed
    val value = rawValue.removePrefix("#").trim()

    val explicitField = when (prefix) {
        "op", "operateur", "operator", "o" -> NearbySearchField.Operator
        "tech", "technologie", "technology", "reseau", "network", "t" -> NearbySearchField.Technology
        "type", "nature" -> NearbySearchField.SupportType
        "support", "idsupport", "s" -> NearbySearchField.SupportId
        "anfr", "idanfr", "site", "id" -> NearbySearchField.AnfrId
        "cp", "postal", "codepostal", "zip" -> NearbySearchField.PostalCode
        "ville", "city", "commune" -> NearbySearchField.City
        "adresse", "address", "addr" -> NearbySearchField.Address
        "gps", "coord", "coords", "latlon", "latlng" -> NearbySearchField.Gps
        "zb", "zoneblanche" -> NearbySearchField.Zb
        else -> if (isHashSearch) NearbySearchField.SupportId else null
    }

    val coordinateMatch = nearbyCoordinateRegex.find(value)
    val lat = coordinateMatch?.groupValues?.getOrNull(1)?.replace(',', '.')?.toDoubleOrNull()
    val lon = coordinateMatch?.groupValues?.getOrNull(2)?.replace(',', '.')?.toDoubleOrNull()
    if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
        return NearbySearchSpec(NearbySearchField.Gps, value, lat, lon)
    }

    val inferredField = explicitField ?: inferNearbySearchField(value)
    return NearbySearchSpec(inferredField, value)
}

private val nearbyCoordinateRegex =
    Regex("""^\s*([-+]?\d{1,2}(?:[.,]\d+)?)\s*[,;\s]\s*([-+]?\d{1,3}(?:[.,]\d+)?)\s*$""")

private fun inferNearbySearchField(value: String): NearbySearchField {
    val normalized = normalizeNearbySearchCompact(value)
    return when {
        OperatorColors.all.any { operator ->
            normalized == normalizeNearbySearchCompact(operator.key) ||
                normalized == normalizeNearbySearchCompact(operator.label) ||
                operator.aliases.any { alias -> normalized == normalizeNearbySearchCompact(alias) }
        } -> NearbySearchField.Operator
        normalized in setOf("zb", "zoneblanche") -> NearbySearchField.Zb
        normalized in setOf("2g", "3g", "4g", "5g", "gsm", "umts", "lte", "nr") -> NearbySearchField.Technology
        else -> NearbySearchField.All
    }
}

private fun siteMatchesSearch(site: UiSite, spec: NearbySearchSpec): Boolean {
    val needle = normalizeNearbySearch(spec.value)
    val compactNeedle = normalizeNearbySearchCompact(spec.value)
    if (spec.field == NearbySearchField.Zb) return site.isZb
    if (needle.isBlank()) return true

    fun containsNeedle(values: Iterable<String?>): Boolean {
        return values.any { value -> nearbyTextMatches(value.orEmpty(), needle, compactNeedle) }
    }

    return when (spec.field) {
        NearbySearchField.All -> nearbyTextMatches(site.searchText, needle, compactNeedle)
        NearbySearchField.Operator -> nearbySiteMatchesOperatorQuery(site.operators, spec.value)
        NearbySearchField.Technology -> containsNeedle(site.technologies + site.technicalText)
        NearbySearchField.SupportType -> containsNeedle(site.supportTypes + site.supportText)
        NearbySearchField.SupportId -> containsNeedle(site.supportIds + site.idSupport + site.anfrIds + site.id.toString())
        NearbySearchField.AnfrId -> containsNeedle(site.anfrIds + site.id.toString() + site.supportIds + site.idSupport)
        NearbySearchField.Address -> containsNeedle(site.allAddresses + listOf(site.fullAddress, site.address, site.description))
        NearbySearchField.City -> containsNeedle(site.allAddresses + listOf(site.city, site.description, site.fullAddress))
        NearbySearchField.PostalCode -> containsNeedle(site.allAddresses + listOf(site.postalCode, site.description, site.fullAddress))
        NearbySearchField.Zb -> site.isZb
        NearbySearchField.Gps -> containsNeedle(
            listOf(
                site.latitude.toString(),
                site.longitude.toString(),
                String.format(Locale.US, "%.6f,%.6f", site.latitude, site.longitude)
            )
        )
    }
}

internal fun nearbySiteMatchesOperatorQuery(siteOperators: List<String>, rawOperatorValue: String): Boolean {
    val cleanValue = rawOperatorValue.trim()
    if (cleanValue.isBlank()) return true

    val matchedKeys = parseOperatorSearchKeys("op:$cleanValue").toSet()
    if (matchedKeys.isNotEmpty() && siteOperators.any { op ->
            op in matchedKeys || OperatorColors.keysFor(op).any { it in matchedKeys }
        }
    ) {
        return true
    }

    val needle = normalizeNearbySearch(cleanValue)
    val compactNeedle = normalizeNearbySearchCompact(cleanValue)
    if (needle.isBlank()) return true

    return siteOperators.any { op ->
        val candidates = listOf(op) + OperatorColors.searchLabelsFor(op)
        candidates.any { candidate -> nearbyTextMatches(candidate, needle, compactNeedle) }
    }
}

private fun shouldFilterOnWholeAddress(
    spec: NearbySearchSpec,
    value: String,
    isPostalCode: Boolean
): Boolean {
    return when (spec.field) {
        NearbySearchField.Address,
        NearbySearchField.City,
        NearbySearchField.PostalCode -> true
        NearbySearchField.All -> !isPostalCode && value.any(Char::isLetter) && value.none(Char::isDigit)
        else -> false
    }
}

private fun siteAddressMatchesSearch(site: UiSite, value: String): Boolean {
    val needle = normalizeNearbySearch(value)
    val compactNeedle = normalizeNearbySearchCompact(value)
    if (needle.isBlank()) return true

    return nearbyTextMatches(
        value = listOf(site.fullAddress, site.address, site.description, site.postalCode, site.city)
            .plus(site.allAddresses)
            .filterNotNull()
            .joinToString(" "),
        needle = needle,
        compactNeedle = compactNeedle
    )
}

private fun shouldUseNearbyNominatimCitySearch(
    spec: NearbySearchSpec,
    value: String,
    isPostalCode: Boolean
): Boolean {
    if (isPostalCode || value.isBlank()) return false
    return when (spec.field) {
        NearbySearchField.City -> true
        NearbySearchField.All -> value.any(Char::isLetter) && value.none(Char::isDigit)
        else -> false
    }
}

private fun isNearbyPointInPolygons(
    lat: Double,
    lon: Double,
    polygons: List<List<NominatimGeoPoint>>
): Boolean {
    var isInside = false
    for (polygon in polygons) {
        var j = polygon.size - 1
        var polyInside = false
        for (i in polygon.indices) {
            val pi = polygon[i]
            val pj = polygon[j]
            if (((pi.longitude > lon) != (pj.longitude > lon)) &&
                (lat < (pj.latitude - pi.latitude) * (lon - pi.longitude) / (pj.longitude - pi.longitude) + pi.latitude)
            ) {
                polyInside = !polyInside
            }
            j = i
        }
        if (polyInside) isInside = true
    }
    return isInside
}

private fun nearbyDatabaseSearchVariants(value: String): List<String> {
    val trimmed = value.trim()
    if (trimmed.isBlank()) return emptyList()

    val separatorFriendly = trimmed
        .replace(Regex("""[-_'.’]+"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
    val hyphenFriendly = separatorFriendly.replace(" ", "-")
    val accentFriendly = trimmed
        .replace("pylone", "pylône", ignoreCase = true)
        .replace("chateau", "château", ignoreCase = true)
        .replace("batiment", "bâtiment", ignoreCase = true)
        .replace("eglise", "église", ignoreCase = true)
        .replace("aerien", "aérien", ignoreCase = true)

    return listOf(trimmed, separatorFriendly, hyphenFriendly, accentFriendly)
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
}

private fun nearbyTextMatches(value: String, needle: String, compactNeedle: String): Boolean {
    val normalized = normalizeNearbySearch(value)
    if (normalized.contains(needle)) return true
    return compactNeedle.isNotBlank() && normalizeNearbySearchCompact(value).contains(compactNeedle)
}

private fun normalizeNearbySearch(value: String): String {
    val withoutAccents = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
    return withoutAccents
        .replace(Regex("[^a-z0-9\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

private fun normalizeNearbySearchCompact(value: String): String {
    val withoutAccents = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
    return withoutAccents.replace(Regex("[^a-z0-9]"), "")
}

private val NEARBY_POSTAL_CODE_REGEX = Regex("""\b(?:\d{5}|[A-Za-z]\d[A-Za-z][ -]?\d[A-Za-z]\d)\b""")

private fun extractNearbyPostalCode(fullAddress: String): String? {
    return NEARBY_POSTAL_CODE_REGEX.find(fullAddress)?.value?.uppercase(Locale.ROOT)
}

private fun extractNearbyCity(fullAddress: String): String? {
    val candidate = fullAddress.split(",")
        .map { it.trim() }
        .lastOrNull { it.any(Char::isLetter) }
        ?: return null
    return candidate
        .replace(NEARBY_POSTAL_CODE_REGEX, "")
        .trim(' ', ',', '-', ';')
        .takeIf { it.isNotBlank() }
}

private fun extractNearbyTechnologies(
    values: List<String>,
    order: fr.geotower.utils.TechFrequencyOrder = fr.geotower.utils.AppConfig.resolveOrderForScreen(fr.geotower.utils.ScreenPageTarget.SEARCH_LIST)
): List<String> {
    val text = values.joinToString(" ").uppercase(Locale.ROOT)
    val found = mutableSetOf<String>()
    listOf("5G", "4G", "3G", "2G").forEach { generation ->
        if (text.contains(generation)) found.add(generation)
    }
    if (Regex("""\bNR\b""").containsMatchIn(text)) found.add("5G")
    if (Regex("""\bLTE\b""").containsMatchIn(text)) found.add("4G")
    if (Regex("""\bUMTS\b""").containsMatchIn(text)) found.add("3G")
    if (Regex("""\bGSM\b""").containsMatchIn(text)) found.add("2G")

    val techOrder = fr.geotower.utils.TechFrequencyOrderHelper.technologiesOrder(order)
    return techOrder.filter { it in found }
}

@SuppressLint("MissingPermission")
private fun getLastKnownLocation(context: Context): Location? {
    val locManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return try {
        locManager.getProviders(true)
            .mapNotNull { provider -> runCatching { locManager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }
    } catch (e: Exception) {
        AppLogger.w(TAG_NEAR_EMITTERS, "Last known location unavailable", e)
        null
    }
}

private fun hasNearbyLocationPermission(context: Context): Boolean {
    return ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
}
