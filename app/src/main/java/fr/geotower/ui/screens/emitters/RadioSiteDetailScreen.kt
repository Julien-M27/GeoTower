@file:OptIn(ExperimentalMaterial3Api::class)
package fr.geotower.ui.screens.emitters
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import fr.geotower.data.api.getAllSitePhotos
import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.Text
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.geotower.data.share.ShareHistoryStore
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.work.WorkInfo
import androidx.work.WorkManager
import fr.geotower.R
import fr.geotower.data.AnfrRepository
import fr.geotower.data.RadioRepository
import fr.geotower.data.api.CellMapperLinks
import fr.geotower.data.api.CellMapperNetwork
import fr.geotower.data.api.CellularFrApi
import fr.geotower.data.api.SignalQuestOperators
import fr.geotower.data.api.SignalQuestSpeedtestSortMetric
import fr.geotower.data.api.fetchBestSignalQuestSpeedtest
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.ui.components.SecureScreenEffect
import fr.geotower.data.community.CommunityDataPreferences
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.physicalSiteKey
import fr.geotower.data.models.RadioBroadcastProgram
import fr.geotower.data.models.PhysiqueEntity
import fr.geotower.data.models.RadioMapMarker
import fr.geotower.data.models.RadioServiceMasks
import fr.geotower.data.models.RadioSystemMasks
import fr.geotower.data.models.TechniqueEntity
import fr.geotower.data.upload.SignalQuestUploadDraftStore
import fr.geotower.data.upload.SignalQuestUploadQueue
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.GeoTowerBreadcrumbItem
import fr.geotower.ui.components.GeoTowerLoadingMessage
import fr.geotower.ui.components.GeoTowerNavigationBreadcrumbBar
import fr.geotower.ui.components.GeoTowerPullToRefreshBox
import fr.geotower.ui.components.MiniMapViewMode
import fr.geotower.ui.components.RadioShareMenu
import fr.geotower.ui.components.RadioUsageIcon
import fr.geotower.ui.components.PageScrollEdgeButtons
import fr.geotower.ui.components.customizableBlock
import fr.geotower.ui.components.geoTowerFadingEdge
import fr.geotower.ui.components.pageScrollbar
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.components.oneUiActionButtonShape
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import fr.geotower.ui.screens.settings.CommunityDataSettingsSheet
import fr.geotower.ui.screens.settings.EmbeddedSiteBlocks
import fr.geotower.ui.screens.settings.MiniMapSettingsSheet
import fr.geotower.ui.screens.settings.SiteFreqFiltersSheet
import fr.geotower.ui.screens.settings.SitePhotosSettingsSheet
import fr.geotower.ui.screens.settings.SiteSpeedtestsPagePreferences
import fr.geotower.ui.screens.settings.SiteSpeedtestsSettingsSheet
import fr.geotower.ui.screens.settings.SiteSettingsSheet
import fr.geotower.ui.screens.settings.SiteStatusRowsSettingsSheet
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLogger
import fr.geotower.utils.activeOperatorKeysForSiteStatusFilter
import fr.geotower.utils.combineOperatorKeyFilters
import fr.geotower.utils.normalizedAnfrId
import fr.geotower.utils.resolveActiveOperatorKeys
import fr.geotower.utils.parseServiceDateInt
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.OperatorLogos
import fr.geotower.utils.PageScrollPrefs
import fr.geotower.utils.SitePagePrefs
import fr.geotower.utils.formatTechnologies
import fr.geotower.utils.formatSiteDistanceMeters
import fr.geotower.utils.isAnnouncedOnlyStation
import fr.geotower.utils.FrequencyAzimuths
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import fr.geotower.ui.components.SpeedtestCard
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RadioSiteDetailScreen(
    navController: NavController,
    radioRepository: RadioRepository,
    stationId: String,
    supportId: String,
    // Mode « inséré » : la station est dépliée dans la fiche du pylône (mode simplifié). Mêmes
    // règles que pour la fiche site — ni barre de titre, ni défilement propre, ni mini-carte.
    embedded: Boolean = false
) {
    val sizing = LocalGeoTowerUiSizing.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val themeMode by AppConfig.themeMode
    val useOneUi = AppConfig.useOneUiDesign
    val isSystemDark = isSystemInDarkTheme()
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemDark)
    val mainBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.background
    val cardBgColor = if (useOneUi && isDark) Color(0xFF212121) else MaterialTheme.colorScheme.surfaceVariant
    val blockShape = if (useOneUi) RoundedCornerShape(24.dp) else RoundedCornerShape(12.dp)
    val cardBorder = if (useOneUi) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    val buttonShape = oneUiActionButtonShape(useOneUi)
    val safeClick = rememberSafeClick()
    val safeBackNavigation = rememberSafeBackNavigation(navController, fallbackRoute = "emitters")
    val scrollState = rememberScrollState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var marker by remember { mutableStateOf<RadioMapMarker?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var userLocation by remember { mutableStateOf<Location?>(null) }
    var showNavigationSheet by remember { mutableStateOf(false) }
    var globalMapRef by remember { mutableStateOf<org.osmdroid.views.MapView?>(null) }
    var globalMapLibreRef by remember { mutableStateOf<org.maplibre.android.maps.MapLibreMap?>(null) }

    LaunchedEffect(stationId, supportId) {
        isLoading = true
        marker = withContext(Dispatchers.IO) {
            radioRepository.getMarkerForSite(stationId, supportId)
        }
        isLoading = false
    }

    DisposableEffect(Unit) {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val locationListener = object : android.location.LocationListener {
            override fun onLocationChanged(location: Location) { userLocation = location }
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
        }

        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            userLocation = getLocalLastKnownLocation(context)
            try {
                if (!fr.geotower.utils.PowerProfile.gpsBalanced) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000L, 5f, locationListener)
                }
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000L, 10f, locationListener)
            } catch (e: Exception) {
                AppLogger.w(TAG_SITE_DETAIL, "Radio detail location updates could not start", e)
            }
        }

        onDispose { locationManager.removeUpdates(locationListener) }
    }

    val distanceUnit = AppConfig.distanceUnit.intValue
    val locationData = remember(userLocation, marker, distanceUnit) {
        val site = marker
        if (userLocation != null && site != null) {
            val res = FloatArray(2)
            Location.distanceBetween(userLocation!!.latitude, userLocation!!.longitude, site.latitude, site.longitude, res)
            val distance = formatSiteDistanceMeters(res[0].toDouble(), distanceUnit)
            var bearing = res[1]
            if (bearing < 0) bearing += 360f
            Triple(distance, String.format(Locale.US, "%.1f%s", bearing, "\u00B0"), res[0])
        } else {
            Triple("--", "--", null as Float?)
        }
    }
    val distanceStr = locationData.first
    val bearingStr = locationData.second
    val distanceMeters = locationData.third

    fun openMapAt(site: RadioMapMarker) {
        context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putFloat("clicked_lat", site.latitude.toFloat())
            .putFloat("clicked_lon", site.longitude.toFloat())
            .putFloat("last_map_lat", site.latitude.toFloat())
            .putFloat("last_map_lon", site.longitude.toFloat())
            .putFloat("last_map_zoom", 18f)
            .apply()
        val route = "map?focusLat=${site.latitude}&focusLon=${site.longitude}"
        if (AppConfig.isBottomNavActive()) {
            val poppedToEmitters = runCatching {
                navController.popBackStack("emitters", inclusive = false)
            }.getOrDefault(false)
            if (poppedToEmitters) {
                navController.navigate(route) { launchSingleTop = true }
            } else {
                runCatching { navController.popBackStack("map", inclusive = false) }
                navController.navigate(route) { launchSingleTop = true }
            }
        } else {
            navController.navigate(route)
        }
    }

    SiteDetailScaffold(
        embedded = embedded,
        containerColor = mainBgColor,
        topBar = {
            GeoTowerBackTopBar(
                title = stringResource(R.string.appstrings_radio_detail_title),
                onBack = { safeBackNavigation.navigateBack() },
                backgroundColor = mainBgColor,
                backEnabled = !safeBackNavigation.isLocked
            )
        }
    ) { padding ->
        val isPlaceholder = isLoading || marker == null
        Box(
            modifier = when {
                // Inséré : hauteur bornée pour l'attente, un fillMaxSize se mesurerait à l'infini
                // dans le défilement de la fiche du pylône.
                embedded && isPlaceholder -> Modifier.fillMaxWidth().height(EMBEDDED_PLACEHOLDER_HEIGHT)
                embedded -> Modifier.fillMaxWidth()
                else -> Modifier
                    .padding(top = padding.calculateTopPadding())
                    .fillMaxSize()
                    .background(mainBgColor)
            }
        ) {
            val site = marker
            when {
                isLoading -> LoadingIndicator(modifier = Modifier.align(Alignment.Center))
                site == null -> Text(
                    text = stringResource(R.string.appstrings_no_data_found),
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurface
                )
                else -> Column(
                    modifier = (
                        if (embedded) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier
                                .fillMaxSize()
                                .geoTowerFadingEdge(scrollState)
                                .pageScrollbar(PageScrollPrefs.SITE, scrollState)
                                .verticalScroll(scrollState)
                        }
                        ).padding(
                            start = sizing.spacing(16.dp),
                            top = sizing.spacing(12.dp),
                            end = sizing.spacing(16.dp),
                            bottom = sizing.spacing(12.dp) + if (embedded) 0.dp else fr.geotower.ui.components.geoTowerBottomContentPadding()
                        ),
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
                ) {
                    // Inséré : la ligne dépliable de la carte « Autres usages » porte déjà la même
                    // icône, le même nom de réseau et le même résumé — l'en-tête ferait doublon.
                    if (!embedded) {
                        RadioSiteHeaderCard(site, cardBgColor, blockShape)
                    }

                    RadioSiteBearingHeightRow(
                        marker = site,
                        bearingStr = bearingStr,
                        cardBgColor = cardBgColor,
                        blockShape = blockShape
                    )

                    // Inséré : la fiche du pylône a déjà sa carte au-dessus, et une MapView par
                    // station dépliée coûterait cher pour montrer le même point.
                    if (!embedded) {
                        fr.geotower.ui.components.SharedMiniMapCard(
                            modifier = Modifier.fillMaxWidth(),
                            centerLat = site.latitude,
                            centerLon = site.longitude,
                            mappedAntennas = emptyList(),
                            radioMarkers = listOf(site),
                            sitesHs = emptyList(),
                            blockShape = blockShape,
                            cardBorder = cardBorder,
                            onMapReady = { globalMapRef = it },
                            onMapLibreReady = { globalMapLibreRef = it },
                            focusOperator = null,
                            userLocation = userLocation,
                            defaultViewMode = MiniMapViewMode.AntennaCentered,
                            showViewModeToggle = true
                        )
                    }

                    RadioSiteSupportDetailsCard(
                        marker = site,
                        distanceStr = distanceStr,
                        bearingStr = bearingStr,
                        cardBgColor = cardBgColor,
                        blockShape = blockShape
                    )

                    RadioSiteActionButtons(
                        buttonShape = buttonShape,
                        onOpenMap = { safeClick { openMapAt(site) } },
                        onNavigate = { safeClick { showNavigationSheet = true } },
                        shareButton = {
                            RadioShareMenu(
                                marker = site,
                                distanceStr = distanceStr,
                                bearingStr = bearingStr,
                                useOneUi = useOneUi,
                                buttonShape = buttonShape,
                                globalMapRef = globalMapRef,
                                globalMapLibreRef = globalMapLibreRef,
                                outlinedButton = true
                            )
                        }
                    )

                    RadioSiteIdentifiersCard(
                        marker = site,
                        cardBgColor = cardBgColor,
                        blockShape = blockShape
                    )

                    RadioSiteAddressCard(
                        marker = site,
                        distanceStr = distanceStr,
                        cardBgColor = cardBgColor,
                        blockShape = blockShape
                    )

                    RadioSiteInfoCard(
                        title = stringResource(R.string.appstrings_radio_share_radio_title),
                        icon = Icons.Default.Info,
                        cardBgColor = cardBgColor,
                        blockShape = blockShape,
                        leadingContent = {
                            RadioUsageIcon(
                                serviceMask = site.serviceMask,
                                systemMask = site.systemMask,
                                size = 22.dp
                            )
                        }
                    ) {
                        RadioSiteInfoLine(stringResource(R.string.appstrings_radio_share_categories), radioSiteUsageSummary(site))
                        RadioSiteInfoLine(stringResource(R.string.appstrings_radio_family), stringResource(RadioServiceMasks.labelRes(site.serviceMask)))
                        RadioSiteInfoLine(stringResource(R.string.appstrings_radio_share_network), site.networkName(context))
                        RadioSiteInfoLine(stringResource(R.string.appstrings_radio_share_systems), site.systemSummary)
                        RadioSiteInfoLine(stringResource(R.string.appstrings_frequencies_title), site.frequencySummary)
                        RadioSiteInfoLine(stringResource(R.string.appstrings_radio_share_emitters), site.emitterCount.takeIf { it > 0 }?.toString())
                        RadioSiteInfoLine(stringResource(R.string.appstrings_radio_share_antennas), site.antennaCount.takeIf { it > 0 }?.toString())
                    }

                    val broadcastPrograms = remember(site) { site.broadcastPrograms }
                    if (broadcastPrograms.isNotEmpty()) {
                        RadioSiteBroadcastProgramsCard(
                            marker = site,
                            programs = broadcastPrograms,
                            cardBgColor = cardBgColor,
                            blockShape = blockShape
                        )
                    }

                    if (site.antennaLines.isNotEmpty()) {
                        RadioSiteInfoCard(
                            title = stringResource(R.string.appstrings_radio_share_block_azimuths),
                            icon = Icons.Default.Navigation,
                            cardBgColor = cardBgColor,
                            blockShape = blockShape
                        ) {
                            site.antennaLines.forEach { line ->
                                RadioAntennaInfoLine(line)
                            }
                        }
                    }

                    val extraDetails = remember(site) { radioSiteExtraDetailLines(site) }
                    if (extraDetails.isNotEmpty()) {
                        RadioSiteInfoCard(
                            title = stringResource(R.string.appstrings_radio_share_block_extra),
                            icon = Icons.Default.Info,
                            cardBgColor = cardBgColor,
                            blockShape = blockShape
                        ) {
                            extraDetails.forEach { (label, value) ->
                                RadioSiteInfoLine(label, value)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(sizing.spacing(20.dp)))
                }
            }

            if (showNavigationSheet && site != null) {
                fr.geotower.ui.components.NavigationSheet(
                    latitude = site.latitude,
                    longitude = site.longitude,
                    onDismiss = { showNavigationSheet = false },
                    sheetState = sheetState,
                    useOneUi = useOneUi
                )
            }
            // Inséré : les boutons de bord appartiennent à la page hôte, qui porte le défilement.
            if (!embedded) {
                PageScrollEdgeButtons(PageScrollPrefs.SITE, scrollState)
            }
        }
    }
}

@Composable
private fun RadioSiteHeaderCard(
    marker: RadioMapMarker,
    cardBgColor: Color,
    blockShape: RoundedCornerShape
) {
    val sizing = LocalGeoTowerUiSizing.current
    val context = androidx.compose.ui.platform.LocalContext.current
    Card(
        shape = blockShape,
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(sizing.spacing(16.dp)).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val logoRes = fr.geotower.utils.OperatorLogos.drawableRes(marker.actorLabel)
            Box(
                modifier = Modifier
                    .size(sizing.component(72.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (logoRes != null) Color.Transparent
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.62f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (logoRes != null) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = logoRes),
                        contentDescription = marker.actorLabel,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    RadioUsageIcon(
                        serviceMask = marker.serviceMask,
                        systemMask = marker.systemMask,
                        size = 48.dp
                    )
                }
            }
            Spacer(modifier = Modifier.width(sizing.spacing(16.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = marker.networkName(context),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(sizing.spacing(3.dp)))
                Text(
                    text = marker.systemSummary ?: stringResource(RadioServiceMasks.labelRes(marker.serviceMask)),
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RadioSiteInfoCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    cardBgColor: Color,
    blockShape: RoundedCornerShape,
    leadingContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    Card(
        shape = blockShape,
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp)).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (leadingContent != null) {
                    leadingContent()
                } else {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                Text(text = title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = sizing.spacing(12.dp)),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            content()
        }
    }
}

@Composable
private fun RadioSiteBroadcastProgramsCard(
    marker: RadioMapMarker,
    programs: List<RadioBroadcastProgram>,
    cardBgColor: Color,
    blockShape: RoundedCornerShape
) {
    RadioSiteInfoCard(
        title = stringResource(R.string.appstrings_radio_share_block_programs),
        icon = Icons.Default.Info,
        cardBgColor = cardBgColor,
        blockShape = blockShape,
        leadingContent = {
            RadioUsageIcon(
                serviceMask = marker.serviceMask,
                systemMask = marker.systemMask,
                size = 22.dp
            )
        }
    ) {
        programs.forEach { program ->
            RadioSiteInfoLine(
                label = program.serviceName,
                value = program.detailLabel ?: stringResource(R.string.appstrings_radio_share_program_fallback)
            )
        }
    }
}

@Composable
private fun RadioSiteBearingHeightRow(
    marker: RadioMapMarker,
    bearingStr: String,
    cardBgColor: Color,
    blockShape: RoundedCornerShape
) {
    val sizing = LocalGeoTowerUiSizing.current
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
    ) {
        val rotation = bearingStr.removeSuffix("\u00B0").toFloatOrNull() ?: 0f
        Card(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            shape = blockShape,
            colors = CardDefaults.cardColors(containerColor = cardBgColor),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Column(
                modifier = Modifier.padding(sizing.spacing(16.dp)).fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.appstrings_radio_share_cap_measured_short), style = sizing.textStyle(MaterialTheme.typography.labelMedium), textAlign = TextAlign.Center)
                Spacer(Modifier.height(sizing.spacing(8.dp)))
                Icon(
                    Icons.Default.Navigation,
                    contentDescription = null,
                    modifier = Modifier.size(sizing.component(40.dp)).rotate(rotation),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(sizing.spacing(8.dp)))
                Text(bearingStr, fontWeight = FontWeight.Bold)
            }
        }

        Card(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            shape = blockShape,
            colors = CardDefaults.cardColors(containerColor = cardBgColor),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Column(
                modifier = Modifier.padding(sizing.spacing(16.dp)).fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.appstrings_radio_share_support_height_short), style = sizing.textStyle(MaterialTheme.typography.labelMedium), textAlign = TextAlign.Center)
                Spacer(Modifier.height(sizing.spacing(8.dp)))
                Icon(
                    Icons.Default.VerticalAlignTop,
                    contentDescription = null,
                    modifier = Modifier.size(sizing.component(40.dp)),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(sizing.spacing(8.dp)))
                Text(marker.supportHeightSummary ?: "--", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RadioSiteSupportDetailsCard(
    marker: RadioMapMarker,
    distanceStr: String,
    bearingStr: String,
    cardBgColor: Color,
    blockShape: RoundedCornerShape
) {
    RadioSiteInfoCard(
        title = stringResource(R.string.appstrings_radio_support_details_title),
        icon = Icons.Default.Info,
        cardBgColor = cardBgColor,
        blockShape = blockShape
    ) {
        RadioSiteInfoLine(stringResource(R.string.appstrings_support_nature), marker.supportNatureSummary)
        RadioSiteInfoLine(stringResource(R.string.appstrings_owner), marker.supportOwnerSummary)
        RadioSiteInfoLine(stringResource(R.string.appstrings_report_label_distance), "$distanceStr ${stringResource(R.string.appstrings_from_my_position)}")
        RadioSiteInfoLine(stringResource(R.string.appstrings_radio_share_cap_measured_short), bearingStr)
    }
}

@Composable
private fun RadioSiteActionButtons(
    buttonShape: androidx.compose.ui.graphics.Shape,
    onOpenMap: () -> Unit,
    onNavigate: () -> Unit,
    shareButton: @Composable () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
        Button(
            onClick = onOpenMap,
            modifier = Modifier.fillMaxWidth().height(sizing.component(56.dp)),
            shape = buttonShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(sizing.component(24.dp)))
                Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
                Text(stringResource(R.string.appstrings_open_map), fontWeight = FontWeight.Bold, fontSize = sizing.text(16.sp))
            }
        }

        Button(
            onClick = onNavigate,
            modifier = Modifier.fillMaxWidth().height(sizing.component(56.dp)),
            shape = buttonShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(sizing.component(24.dp)))
                Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
                Text(stringResource(R.string.appstrings_nav_to_site), fontWeight = FontWeight.Bold, fontSize = sizing.text(16.sp))
            }
        }

        shareButton()
    }
}

@Composable
private fun RadioSiteIdentifiersCard(
    marker: RadioMapMarker,
    cardBgColor: Color,
    blockShape: RoundedCornerShape
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current

    RadioSiteInfoCard(
        title = stringResource(R.string.appstrings_site_ids_option),
        icon = Icons.Default.Tag,
        cardBgColor = cardBgColor,
        blockShape = blockShape
    ) {
        RadioSiteInfoLine(
            label = stringResource(R.string.appstrings_id_support_copy),
            value = marker.supportId,
            onCopy = {
                copyRadioSiteValue(
                    context = context,
                    label = resources.getString(R.string.appstrings_id_support_copy),
                    value = marker.supportId,
                    toastMessage = resources.getString(R.string.appstrings_id_copied),
                    field = ShareHistoryStore.FIELD_ID_SUPPORT,
                    marker = marker
                )
            }
        )
        RadioSiteInfoLine(
            label = stringResource(R.string.appstrings_station_anfr_number),
            value = marker.stationId,
            onCopy = {
                copyRadioSiteValue(
                    context = context,
                    label = resources.getString(R.string.appstrings_station_anfr),
                    value = marker.stationId,
                    toastMessage = resources.getString(R.string.appstrings_id_copied),
                    field = ShareHistoryStore.FIELD_ID_ANFR,
                    marker = marker
                )
            }
        )
    }
}

@Composable
private fun RadioSiteAddressCard(
    marker: RadioMapMarker,
    distanceStr: String,
    cardBgColor: Color,
    blockShape: RoundedCornerShape
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val gpsCoords = formatRadioSiteGps(marker.latitude, marker.longitude)
    val cleanGpsCoords = String.format(Locale.US, "%.5f, %.5f", marker.latitude, marker.longitude)

    RadioSiteInfoCard(
        title = stringResource(R.string.appstrings_address_copy),
        icon = Icons.Default.Info,
        cardBgColor = cardBgColor,
        blockShape = blockShape
    ) {
        RadioSiteInfoLine(
            label = stringResource(R.string.appstrings_address_copy),
            value = marker.addressSummary,
            onCopy = {
                copyRadioSiteValue(
                    context = context,
                    label = resources.getString(R.string.appstrings_address_copy),
                    value = marker.addressSummary,
                    toastMessage = resources.getString(R.string.appstrings_address_copied),
                    field = ShareHistoryStore.FIELD_ADDRESS,
                    marker = marker
                )
            }
        )
        RadioSiteInfoLine(
            label = "GPS",
            value = gpsCoords,
            onCopy = {
                copyRadioSiteValue(
                    context = context,
                    label = resources.getString(R.string.appstrings_gps_coords_copy),
                    value = cleanGpsCoords,
                    toastMessage = resources.getString(R.string.appstrings_coords_copied),
                    field = ShareHistoryStore.FIELD_GPS,
                    marker = marker
                )
            }
        )
        RadioSiteInfoLine(stringResource(R.string.appstrings_report_label_distance), "$distanceStr ${stringResource(R.string.appstrings_from_my_position)}")
    }
}

@Composable
private fun RadioSiteInfoLine(label: String, value: String?, onCopy: (() -> Unit)? = null) {
    val cleanValue = value?.takeIf { it.isNotBlank() } ?: return
    fr.geotower.ui.components.InfoLine(label = "$label : ", value = cleanValue, onCopy = onCopy)
}

@Composable
private fun RadioAntennaInfoLine(line: String) {
    val antennaFallback = stringResource(R.string.appstrings_antenna)
    val label = line.substringBefore(":", missingDelimiterValue = antennaFallback).trim()
    val value = line.substringAfter(":", missingDelimiterValue = line).trim()
    RadioSiteInfoLine(label.ifBlank { antennaFallback }, value)
}

private fun formatRadioSiteGps(latitude: Double, longitude: Double): String {
    return String.format(Locale.US, "%.5f%s, %.5f%s", latitude, "\u00B0", longitude, "\u00B0")
}

private fun copyRadioSiteValue(
    context: Context,
    label: String,
    value: String?,
    toastMessage: String,
    field: String,
    marker: RadioMapMarker
) {
    val cleanValue = value?.takeIf { it.isNotBlank() } ?: return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, cleanValue))
    ShareHistoryStore.recordFieldCopy(
        context = context,
        field = field,
        value = cleanValue,
        stationId = marker.stationId,
        supportId = marker.supportId,
        latitude = marker.latitude,
        longitude = marker.longitude,
        kind = ShareHistoryStore.KIND_RADIO_FIELD_COPY
    )
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

private fun radioSiteUsageSummary(marker: RadioMapMarker): String {
    return buildList {
        if ((marker.systemMask and RadioSystemMasks.TV) != 0) add("TV")
        if ((marker.systemMask and RadioSystemMasks.RADIO) != 0) add("Radio")
        if ((marker.serviceMask and (RadioServiceMasks.PRIVATE or RadioServiceMasks.RAIL or RadioServiceMasks.TRANSPORT)) != 0) {
            add("Reseaux mobiles prives")
        }
        if ((marker.serviceMask and RadioServiceMasks.FH) != 0) add("Faisceaux hertziens")
        if ((marker.serviceMask and (RadioServiceMasks.SATELLITE or RadioServiceMasks.RADAR or RadioServiceMasks.OTHER)) != 0 || isEmpty()) {
            add("Autres stations")
        }
    }.distinct().joinToString(", ")
}

private fun radioSiteExtraDetailLines(marker: RadioMapMarker): List<Pair<String, String>> {
    val alreadyDisplayed = setOf("adresse", "support", "systemes", "frequences", "programmes", "antennes")
    return marker.detailText
        ?.lineSequence()
        ?.mapNotNull { rawLine ->
            val label = rawLine.substringBefore(":", missingDelimiterValue = "").trim()
            val value = rawLine.substringAfter(":", missingDelimiterValue = "").trim()
            if (label.isBlank() || value.isBlank() || label.lowercase(Locale.ROOT) in alreadyDisplayed) {
                null
            } else {
                label to value
            }
        }
        ?.distinct()
        ?.toList()
        .orEmpty()
}
