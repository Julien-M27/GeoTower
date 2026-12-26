package fr.geotower.ui.screens.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.geotower.R
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.ModalSheetSystemBars
import fr.geotower.ui.components.settingsPopupFadingEdge
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.RadioDatabaseValidator
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MobileTechnologyOnly
import fr.geotower.utils.MapDisplayPrefs
import fr.geotower.utils.OperatorColorSpec
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.OperatorZones
import fr.geotower.utils.PowerProfile
import fr.geotower.utils.FrequencyStatusPalette
import fr.geotower.utils.ScreenPageTarget
import fr.geotower.utils.TechFrequencyOrder
import fr.geotower.utils.TechFrequencyOrderHelper
import android.content.SharedPreferences
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.MutableState
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val OperatorFilterButtonHeight = 76.dp

/** Jaune/orange « projet », identique au statut affiché sur la fiche site (SiteStatusCard). */
internal val ProjectFilterColor = FrequencyStatusPalette.Approved
private const val PREF_OPERATOR_FILTER_METRO_EXPANDED = "map_operator_filter_metro_expanded"
private const val PREF_OPERATOR_FILTER_OVERSEAS_EXPANDED = "map_operator_filter_overseas_expanded"
private const val PREF_OPERATOR_FILTER_CANADA_EXPANDED = "map_operator_filter_canada_expanded"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MapSettingsSheet(
    onDismiss: () -> Unit,
    onOpenFhMap: (() -> Unit)? = null,
    mapCenterLat: Double? = null,
    mapCenterLon: Double? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val sizing = LocalGeoTowerUiStyle.current.sizing
    // Le même panneau s'affiche dans « Filtres par défaut », qui, lui, portait déjà le flou au
    // défilement : sans état hissé ici, les deux vues du même contenu ne se ressemblaient pas.
    val scrollState = rememberScrollState()
    fr.geotower.ui.components.GeoTowerModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Transparent,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        ModalSheetSystemBars()
        MapFiltersControls(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = sizing.spacing(24.dp))
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(64.dp)),
            onOpenFhMap = onOpenFhMap,
            mapCenterLat = mapCenterLat,
            mapCenterLon = mapCenterLon
        )
    }
}

/**
 * Version volet latéral du panneau de filtres de la carte pour les grands écrans
 * (tablettes et appareils pliables dépliés), affichée à droite de la carte.
 */
@Composable
fun MapFiltersSidePane(
    onDismiss: () -> Unit,
    onOpenFhMap: (() -> Unit)? = null,
    mapCenterLat: Double? = null,
    mapCenterLon: Double? = null,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val scrollState = rememberScrollState()
    Column(modifier = modifier.fillMaxSize()) {
        GeoTowerBackTopBar(
            title = stringResource(R.string.appstrings_filter),
            onBack = onDismiss,
            showBackButton = false,
            actions = {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.appstrings_close)
                    )
                }
            }
        )
        MapFiltersControls(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .navigationBarsPadding()
                .padding(horizontal = sizing.spacing(24.dp))
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(64.dp)),
            onOpenFhMap = onOpenFhMap,
            mapCenterLat = mapCenterLat,
            mapCenterLon = mapCenterLon
        )
    }
}

/**
 * Contenu réutilisable du panneau de filtres de la carte (sans conteneur ni scroll, à
 * fournir par l'appelant via [modifier]). Lit et écrit directement AppConfig +
 * SharedPreferences ("GeoTowerPrefs") : tout changement s'applique immédiatement à la
 * carte. Réutilisé tel quel par l'éditeur « Filtres par défaut ».
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MapFiltersControls(
    modifier: Modifier = Modifier,
    onOpenFhMap: (() -> Unit)? = null,
    mapCenterLat: Double? = null,
    mapCenterLon: Double? = null
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, android.content.Context.MODE_PRIVATE)
    val featureFlags by RemoteFeatureFlags.config
    var hasRadioDatabase by remember(context) { mutableStateOf(false) }

    LaunchedEffect(context) {
        hasRadioDatabase = withContext(Dispatchers.IO) {
            val dbPath = context.getDatabasePath(RadioDatabaseValidator.DB_NAME)
            RadioDatabaseValidator.validateDatabaseFile(dbPath).isValid
        }
    }

    // Variables Opérateurs
    var selectedOperatorKeys by AppConfig.selectedOperatorKeys

    // Variables Azimuts
    var showAzimuths by AppConfig.showAzimuths
    var keepAzimuthsWhenZoomedOut by AppConfig.keepAzimuthsWhenZoomedOut
    var showMapLocationMarker by AppConfig.showMapLocationMarker
    var smoothMapLocation by AppConfig.smoothMapLocation
    var mapLocationZoom by AppConfig.mapLocationZoom
    var showRadioTv by AppConfig.showRadioTv
    var showRadioBroadcast by AppConfig.showRadioBroadcast
    var showRadioPrivateMobile by AppConfig.showRadioPrivateMobile
    var showRadioFh by AppConfig.showRadioFh
    var showRadioOther by AppConfig.showRadioOther
    var showSignalQuestCoveragePoints by AppConfig.showSignalQuestCoveragePoints
    var showSpeedtestMapMarkers by AppConfig.showSpeedtestMapMarkers
    var showSitePhotoMapMarkers by AppConfig.showSitePhotoMapMarkers
    var selectedSignalQuestCoverageOperatorKeys by AppConfig.selectedSignalQuestCoverageOperatorKeys

    // Variables Affichage des sites
    var showSitesInService by AppConfig.showSitesInService
    var showSitesOutOfService by AppConfig.showSitesOutOfService
    var hideUndergroundSites by AppConfig.hideUndergroundSites
    var showProjectSites by AppConfig.showProjectSites
    var showOnlyZbSites by AppConfig.showOnlyZbSites

    // Variables Technos
    var show2G by AppConfig.showTechno2G
    var show3G by AppConfig.showTechno3G
    var show4G by AppConfig.showTechno4G
    var show5G by AppConfig.showTechno5G
    var showFH by AppConfig.showTechnoFH
    var showFhLinks by AppConfig.showFhLinks
    var mobileTechnologyOnly by AppConfig.mobileTechnologyOnly

    // Variables Fréquences
    // 2G
    var f2G_900 by AppConfig.f2G_900
    var f2G_1800 by AppConfig.f2G_1800
    // 3G
    var f3G_900 by AppConfig.f3G_900
    var f3G_2100 by AppConfig.f3G_2100
    // 4G
    var f4G_700 by AppConfig.f4G_700
    var f4G_800 by AppConfig.f4G_800
    var f4G_900 by AppConfig.f4G_900
    var f4G_1800 by AppConfig.f4G_1800
    var f4G_2100 by AppConfig.f4G_2100
    var f4G_2600 by AppConfig.f4G_2600
    // 5G
    var f5G_700 by AppConfig.f5G_700
    var f5G_1400 by AppConfig.f5G_1400
    var f5G_2100 by AppConfig.f5G_2100
    var f5G_3500 by AppConfig.f5G_3500
    var f5G_4200 by AppConfig.f5G_4200
    var f5G_26000 by AppConfig.f5G_26000

    fun saveRadioCategory(prefKey: String, value: Boolean) {
        AppConfig.updateShowRadioSitesFromCategoryFilters()
        prefs.edit()
            .putBoolean(prefKey, value)
            .putBoolean(AppConfig.PREF_SHOW_RADIO_SITES, AppConfig.showRadioSites.value)
            .apply()
    }

        Column(
            modifier = modifier
        ) {

            val activeCountry by fr.geotower.data.db.DatabaseCountryStore.activeCountryState
            val isFranceSelected = activeCountry == fr.geotower.data.db.DatabaseCountry.FR

            // 1. OPÉRATEURS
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
                val activeOverseasZone = OperatorZones.detectOverseasZone(mapCenterLat, mapCenterLon)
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
                        else prefs.getBoolean(PREF_OPERATOR_FILTER_METRO_EXPANDED, defaultOperatorIsMetro)
                    )
                }
                var isOverseasExpanded by remember(defaultOperatorKey, activeOverseasZone?.id) {
                    mutableStateOf(
                        if (activeOverseasZone != null) false
                        else prefs.getBoolean(PREF_OPERATOR_FILTER_OVERSEAS_EXPANDED, defaultOperatorIsOverseas)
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
                                prefs.edit().putBoolean(PREF_OPERATOR_FILTER_METRO_EXPANDED, it).apply()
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
                                prefs.edit().putBoolean(PREF_OPERATOR_FILTER_OVERSEAS_EXPANDED, it).apply()
                            }
                        },
                        onSelectionChange = ::saveOperatorSelection,
                        groupedOperators = overseasGroupedOperators
                    )
                }
            } else {
                var isCanadaExpanded by remember {
                    mutableStateOf(prefs.getBoolean(PREF_OPERATOR_FILTER_CANADA_EXPANDED, true))
                }
                OperatorFilterGroup(
                    title = stringResource(R.string.country_name_ca),
                    operators = OperatorColors.canada,
                    selectedKeys = selectedOperatorKeys,
                    isExpanded = isCanadaExpanded,
                    onExpandedChange = {
                        isCanadaExpanded = it
                        prefs.edit().putBoolean(PREF_OPERATOR_FILTER_CANADA_EXPANDED, it).apply()
                    },
                    onSelectionChange = ::saveOperatorSelection
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))

            // ==========================================
            // 2. AZIMUTS
            // ==========================================
            SectionTitle(stringResource(R.string.appstrings_azimuths_title))

            // On récupère la nouvelle variable
            var showAzimuthsCone by AppConfig.showAzimuthsCone

            Row(horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                SelectableButton(
                    label = stringResource(R.string.appstrings_show_azimuths_label).replace(" (", "\n("),
                    isSelected = showAzimuths,
                    modifier = Modifier.weight(1f),
                    minHeight = 116.dp,
                    maxLines = 4
                ) {
                    showAzimuths = it
                    prefs.edit().putBoolean(AppConfig.PREF_SHOW_AZIMUTH_LINES, it).apply()
                }

                SelectableButton(
                    label = stringResource(R.string.appstrings_show_azimuths_cone_label).replace(" (", "\n("),
                    isSelected = showAzimuthsCone,
                    modifier = Modifier.weight(1f),
                    minHeight = 116.dp,
                    maxLines = 4
                ) {
                    showAzimuthsCone = it
                    prefs.edit().putBoolean(AppConfig.PREF_SHOW_AZIMUTH_CONES, it).apply()
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))

            // 2. TECHNOLOGIES
            val mapOrder = AppConfig.resolveOrderForScreen(ScreenPageTarget.MAP)
            val descending = mapOrder == TechFrequencyOrder.DESCENDING

            SectionTitle(stringResource(R.string.appstrings_technologies_title))
            Row(horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                TechFrequencyOrderHelper.technologiesOrder(mapOrder).forEach { techId ->
                    when (techId) {
                        "5G" -> SelectableButton("5G", show5G, Modifier.weight(1f)) {
                            show5G = it; prefs.edit().putBoolean("show_techno_5g", it).apply()
                        }
                        "4G" -> SelectableButton("4G", show4G, Modifier.weight(1f)) {
                            show4G = it; prefs.edit().putBoolean("show_techno_4g", it).apply()
                        }
                        "3G" -> SelectableButton("3G", show3G, Modifier.weight(1f)) {
                            show3G = it; prefs.edit().putBoolean("show_techno_3g", it).apply()
                        }
                        "2G" -> SelectableButton("2G", show2G, Modifier.weight(1f)) {
                            show2G = it; prefs.edit().putBoolean("show_techno_2g", it).apply()
                        }
                        "FH" -> if (isFranceSelected) {
                            SelectableButton("FH", showFH, Modifier.weight(1f)) {
                                showFH = it; prefs.edit().putBoolean("show_techno_fh", it).apply()
                            }
                        }
                    }
                }
            }

            if (isFranceSelected && showFH) {
                Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                SelectableButton("Liaisons FH (grands traits)", showFhLinks, Modifier.fillMaxWidth()) {
                    showFhLinks = it; prefs.edit().putBoolean("show_fh_links", it).apply()
                }
            }
            if (isFranceSelected && onOpenFhMap != null) {
                Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                OutlinedButton(
                    onClick = onOpenFhMap,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.fh_open_dedicated_map))
                }
            }
            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

            Text(
                text = stringResource(R.string.appstrings_map_technology_only_title),
                style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
            ) {
                val singleTechOptions = buildList {
                    add(MobileTechnologyOnly.NONE to R.string.appstrings_map_technology_only_none)
                    val techSpecificOptions = listOf(
                        MobileTechnologyOnly.TWO_G to R.string.appstrings_map_technology_only_2g,
                        MobileTechnologyOnly.THREE_G to R.string.appstrings_map_technology_only_3g,
                        MobileTechnologyOnly.FOUR_G to R.string.appstrings_map_technology_only_4g,
                        MobileTechnologyOnly.FIVE_G to R.string.appstrings_map_technology_only_5g
                    )
                    addAll(if (descending) techSpecificOptions.reversed() else techSpecificOptions)
                }
                singleTechOptions.forEach { (option, labelRes) ->
                    SelectableButton(
                        label = stringResource(labelRes),
                        isSelected = mobileTechnologyOnly == option,
                        modifier = Modifier.weight(1f),
                        minHeight = 48.dp,
                        maxLines = 2
                    ) {
                        mobileTechnologyOnly = option
                        MapDisplayPrefs.mobileTechnologyOnly.write(
                            prefs.edit(),
                            option.preferenceValue
                        ).apply()
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
            SelectableButton(
                label = stringResource(R.string.appstrings_keep_azimuths_visible_when_zoomed_out),
                isSelected = keepAzimuthsWhenZoomedOut,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 64.dp,
                maxLines = 2
            ) {
                keepAzimuthsWhenZoomedOut = it
                prefs.edit()
                    .putBoolean(AppConfig.PREF_KEEP_AZIMUTHS_WHEN_ZOOMED_OUT, it)
                    .apply()
            }

            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))

            // 3. FRÉQUENCES
            SectionTitle(stringResource(R.string.appstrings_frequencies_title))

            data class BandToggleSpec(val label: String, val prefKey: String, val state: MutableState<Boolean>)
            val bands5G = if (isFranceSelected) {
                listOf(
                    BandToggleSpec("700 MHz", "f5g_700", AppConfig.f5G_700),
                    BandToggleSpec("1400 MHz (exp)", "f5g_1400", AppConfig.f5G_1400),
                    BandToggleSpec("2100 MHz", "f5g_2100", AppConfig.f5G_2100),
                    BandToggleSpec("3500 MHz", "f5g_3500", AppConfig.f5G_3500),
                    BandToggleSpec("4200 MHz (exp)", "f5g_4200", AppConfig.f5G_4200),
                    BandToggleSpec("26 GHz (exp)", "f5g_26000", AppConfig.f5G_26000)
                )
            } else {
                listOf(
                    BandToggleSpec("600 MHz (n71)", "f5g_600", AppConfig.f5G_600),
                    BandToggleSpec("700 MHz (n12/n29)", "f5g_700", AppConfig.f5G_700),
                    BandToggleSpec("850 MHz (n5)", "f5g_850", AppConfig.f5G_850),
                    BandToggleSpec("1900 MHz (PCS)", "f5g_1900", AppConfig.f5G_1900),
                    BandToggleSpec("2000 MHz (AWS-4)", "f5g_2000", AppConfig.f5G_2000),
                    BandToggleSpec("2100 MHz (AWS)", "f5g_2100", AppConfig.f5G_2100),
                    BandToggleSpec("2600 MHz (BRS)", "f5g_2600", AppConfig.f5G_2600),
                    BandToggleSpec("3500 MHz (n78)", "f5g_3500", AppConfig.f5G_3500),
                    BandToggleSpec("3800 MHz (n77)", "f5g_3800", AppConfig.f5G_3800),
                    BandToggleSpec("26/28/38 GHz", "f5g_26000", AppConfig.f5G_26000)
                )
            }
            val bands4G = if (isFranceSelected) {
                listOf(
                    BandToggleSpec("700 MHz", "f4g_700", AppConfig.f4G_700),
                    BandToggleSpec("800 MHz", "f4g_800", AppConfig.f4G_800),
                    BandToggleSpec("900 MHz", "f4g_900", AppConfig.f4G_900),
                    BandToggleSpec("1800 MHz", "f4g_1800", AppConfig.f4G_1800),
                    BandToggleSpec("2100 MHz", "f4g_2100", AppConfig.f4G_2100),
                    BandToggleSpec("2600 MHz", "f4g_2600", AppConfig.f4G_2600)
                )
            } else {
                listOf(
                    BandToggleSpec("600 MHz (B71)", "f4g_600", AppConfig.f4G_600),
                    BandToggleSpec("700 MHz", "f4g_700", AppConfig.f4G_700),
                    BandToggleSpec("850 MHz", "f4g_800", AppConfig.f4G_800),
                    BandToggleSpec("1900 MHz (PCS)", "f4g_1800", AppConfig.f4G_1800),
                    BandToggleSpec("2100 MHz (AWS)", "f4g_2100", AppConfig.f4G_2100),
                    BandToggleSpec("2300 MHz (WCS)", "f4g_2300", AppConfig.f4G_2300),
                    BandToggleSpec("2600 MHz (BRS)", "f4g_2600", AppConfig.f4G_2600),
                    BandToggleSpec("3500 MHz", "f4g_3500", AppConfig.f4G_3500)
                )
            }
            val bands3G = if (isFranceSelected) {
                listOf(
                    BandToggleSpec("900 MHz", "f3g_900", AppConfig.f3G_900),
                    BandToggleSpec("2100 MHz", "f3g_2100", AppConfig.f3G_2100)
                )
            } else {
                listOf(
                    BandToggleSpec("850 MHz", "f3g_900", AppConfig.f3G_900),
                    BandToggleSpec("1900 MHz (PCS)", "f3g_1900", AppConfig.f3G_1900),
                    BandToggleSpec("2100 MHz (AWS)", "f3g_2100", AppConfig.f3G_2100)
                )
            }
            val bands2G = if (isFranceSelected) {
                listOf(
                    BandToggleSpec("900 MHz", "f2g_900", AppConfig.f2G_900),
                    BandToggleSpec("1800 MHz", "f2g_1800", AppConfig.f2G_1800)
                )
            } else {
                listOf(
                    BandToggleSpec("850 MHz", "f2g_900", AppConfig.f2G_900),
                    BandToggleSpec("1900 MHz (PCS)", "f2g_1800", AppConfig.f2G_1800)
                )
            }

            val techRows = listOf(
                Triple("5G", show5G, if (descending) bands5G.reversed() else bands5G),
                Triple("4G", show4G, if (descending) bands4G.reversed() else bands4G),
                Triple("3G", show3G, if (descending) bands3G.reversed() else bands3G),
                Triple("2G", show2G, if (descending) bands2G.reversed() else bands2G)
            ).let { rows -> if (descending) rows else rows.reversed() }

            val visibleTechRows = techRows.filter { it.second }
            techRows.forEach { (techTitle, isTechVisible, bandList) ->
                AnimatedVisibility(visible = isTechVisible) {
                    Column {
                        FreqRow(techTitle) {
                            bandList.forEach { spec ->
                                FilterToggleButton(spec.label, spec.prefKey, spec.state, prefs)
                            }
                        }
                        if (visibleTechRows.lastOrNull()?.first != techTitle) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))

            SectionTitle(stringResource(R.string.appstrings_map_location_section_title))
            SelectableButton(
                label = stringResource(R.string.appstrings_map_location_marker_option),
                isSelected = showMapLocationMarker,
                modifier = Modifier.fillMaxWidth()
            ) {
                showMapLocationMarker = it
                prefs.edit().putBoolean(AppConfig.PREF_SHOW_MAP_LOCATION_MARKER, it).apply()
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

            // Mode faible conso : le déplacement fluide est forcé OFF (redessin à chaque image +
            // accéléromètre) → on montre le bouton éteint et inactif, sans toucher au réglage.
            SelectableButton(
                label = stringResource(R.string.appstrings_map_smooth_location_option),
                isSelected = smoothMapLocation && !PowerProfile.isEco,
                modifier = Modifier.fillMaxWidth(),
                enabled = !PowerProfile.isEco
            ) {
                smoothMapLocation = it
                prefs.edit().putBoolean(AppConfig.PREF_SMOOTH_MAP_LOCATION, it).apply()
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

            // Le zoom du recentrage se règle aussi dans Réglages > Cartographie : c'est la même
            // préférence, posée ici parce que c'est depuis la carte qu'on appuie sur le bouton.
            Surface(
                shape = RoundedCornerShape(sizing.component(12.dp)),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            ) {
                fr.geotower.ui.components.MapLocationZoomSlider(
                    zoomLevel = mapLocationZoom,
                    onZoomLevelChange = {
                        mapLocationZoom = it
                        prefs.edit().putInt(AppConfig.PREF_MAP_LOCATION_ZOOM, it).apply()
                    },
                    useOneUi = LocalGeoTowerUiStyle.current.useOneUi,
                    showDescription = false,
                    modifier = Modifier.padding(sizing.spacing(16.dp))
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
            Surface(
                shape = RoundedCornerShape(sizing.component(12.dp)),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            ) {
                fr.geotower.ui.components.MapClusterStrengthSlider(
                    useOneUi = LocalGeoTowerUiStyle.current.useOneUi,
                    showDescription = false,
                    modifier = Modifier.padding(sizing.spacing(16.dp))
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))
            SectionTitle(stringResource(R.string.speedtests_title))
            SelectableButton(
                label = stringResource(R.string.map_filter_speedtests),
                isSelected = showSpeedtestMapMarkers,
                modifier = Modifier.fillMaxWidth()
            ) { enabled ->
                showSpeedtestMapMarkers = enabled
                prefs.edit()
                    .putBoolean(AppConfig.PREF_SHOW_SPEEDTEST_MAP_MARKERS, enabled)
                    .apply()
            }

            val canUseSignalQuestPhotos = featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIGNALQUEST_PHOTOS)
            val canUseCellularFrPhotos =
                featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.CELLULARFR_PHOTOS) &&
                    featureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.CELLULARFR)
            if (canUseSignalQuestPhotos || canUseCellularFrPhotos) {
                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))
                val sitePhotosSectionTitleRes = when {
                    canUseSignalQuestPhotos && canUseCellularFrPhotos -> R.string.appstrings_site_photos_map_title
                    canUseSignalQuestPhotos -> R.string.appstrings_signalquest_photos_map_title
                    else -> R.string.appstrings_cellularfr_photos_map_title
                }
                SectionTitle(stringResource(sitePhotosSectionTitleRes))
                SelectableButton(
                    label = stringResource(R.string.appstrings_map_filter_site_photos),
                    isSelected = showSitePhotoMapMarkers,
                    modifier = Modifier.fillMaxWidth(),
                    selectedColor = MaterialTheme.colorScheme.tertiary
                ) { enabled ->
                    showSitePhotoMapMarkers = enabled
                    prefs.edit()
                        .putBoolean(AppConfig.PREF_SHOW_SITE_PHOTO_MAP_MARKERS, enabled)
                        .apply()
                }
            }

            if (featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIGNALQUEST_COVERAGE)) {
                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))

                SectionTitle(stringResource(R.string.appstrings_signalquest_coverage_title))
                SelectableButton(
                    label = stringResource(R.string.appstrings_signalquest_coverage_points_label),
                    isSelected = showSignalQuestCoveragePoints,
                    modifier = Modifier.fillMaxWidth(),
                    selectedColor = MaterialTheme.colorScheme.tertiary
                ) { enabled ->
                    showSignalQuestCoveragePoints = enabled
                    prefs.edit()
                        .putBoolean(AppConfig.PREF_SHOW_SIGNALQUEST_COVERAGE_POINTS, enabled)
                        .apply()
                }

                AnimatedVisibility(visible = showSignalQuestCoveragePoints) {
                    val coverageOperators = if (isFranceSelected) {
                        listOfNotNull(
                            OperatorColors.specForKey(OperatorColors.ORANGE_KEY),
                            OperatorColors.specForKey(OperatorColors.SFR_KEY),
                            OperatorColors.specForKey(OperatorColors.BOUYGUES_KEY)?.copy(label = "Bouygues"),
                            OperatorColors.specForKey(OperatorColors.FREE_KEY)?.copy(label = "Free")
                        )
                    } else {
                        OperatorColors.canada
                    }
                    var isCoverageOperatorsExpanded by remember { mutableStateOf(true) }

                    Column(modifier = Modifier.padding(top = sizing.spacing(12.dp))) {
                        OperatorFilterGroup(
                            title = stringResource(R.string.appstrings_operators_title),
                            operators = coverageOperators,
                            selectedKeys = selectedSignalQuestCoverageOperatorKeys,
                            isExpanded = isCoverageOperatorsExpanded,
                            onExpandedChange = { isCoverageOperatorsExpanded = it },
                            onSelectionChange = { next ->
                                AppConfig.saveSelectedSignalQuestCoverageOperatorKeys(prefs, next)
                                selectedSignalQuestCoverageOperatorKeys =
                                    AppConfig.selectedSignalQuestCoverageOperatorKeys.value
                            },
                            singleSelection = true
                        )
                    }
                }
            }

            if (isFranceSelected) {

                if (hasRadioDatabase) {
                    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

                    SectionTitle(stringResource(R.string.appstrings_radio_filters_title))
                    Row(horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                        SelectableButton(
                            label = stringResource(R.string.appstrings_radio_category_tv),
                            isSelected = showRadioTv,
                            modifier = Modifier.weight(1f),
                            selectedColor = Color(0xFF8BC34A)
                        ) {
                            showRadioTv = it
                            saveRadioCategory(AppConfig.PREF_SHOW_RADIO_TV, it)
                        }
                        SelectableButton(
                            label = stringResource(R.string.appstrings_radio_category_radio),
                            isSelected = showRadioBroadcast,
                            modifier = Modifier.weight(1f),
                            selectedColor = Color(0xFFFDD835)
                        ) {
                            showRadioBroadcast = it
                            saveRadioCategory(AppConfig.PREF_SHOW_RADIO_BROADCAST, it)
                        }
                    }

                    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

                    Row(horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                        SelectableButton(
                            label = stringResource(R.string.appstrings_radio_category_private_mobile),
                            isSelected = showRadioPrivateMobile,
                            modifier = Modifier.weight(1f),
                            selectedColor = Color(0xFF006D77),
                            minHeight = 68.dp,
                            maxLines = 3
                        ) {
                            showRadioPrivateMobile = it
                            saveRadioCategory(AppConfig.PREF_SHOW_RADIO_PRIVATE_MOBILE, it)
                        }
                        SelectableButton(
                            label = stringResource(R.string.appstrings_radio_category_fh),
                            isSelected = showRadioFh,
                            modifier = Modifier.weight(1f),
                            selectedColor = Color(0xFF0D47A1),
                            minHeight = 68.dp,
                            maxLines = 3
                        ) {
                            showRadioFh = it
                            saveRadioCategory(AppConfig.PREF_SHOW_RADIO_FH, it)
                        }
                    }

                    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

                    SelectableButton(
                        label = stringResource(R.string.appstrings_radio_category_other),
                        isSelected = showRadioOther,
                        modifier = Modifier.fillMaxWidth(),
                        selectedColor = Color.Black
                    ) {
                        showRadioOther = it
                        saveRadioCategory(AppConfig.PREF_SHOW_RADIO_OTHER, it)
                    }
                }

                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))

                SectionTitle(stringResource(R.string.appstrings_site_display_title))
                Row(horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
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

                    // Sites dont AUCUNE émission n'est en service (pas ceux qui ont seulement
                    // quelques nouvelles fréquences en projet).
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

// --- COMPOSANTS UI ---

@Composable
fun SectionTitle(text: String) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Text(
        text = text,
        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = sizing.spacing(16.dp))
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OperatorFilterGroup(
    title: String,
    operators: List<OperatorColorSpec>,
    selectedKeys: Set<String>,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectionChange: (Set<String>) -> Unit,
    singleSelection: Boolean = false,
    groupedOperators: List<Pair<String, List<OperatorColorSpec>>>? = null
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val selectedCount = operators.count { it.key in selectedKeys }

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = { onExpandedChange(!isExpanded) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(sizing.component(12.dp)),
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
            border = BorderStroke(sizing.component(1.dp), MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sizing.spacing(14.dp), vertical = sizing.spacing(12.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$selectedCount/${operators.size}",
                        style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = sizing.spacing(12.dp))
            ) {
                val sections = groupedOperators ?: listOf(null to operators)
                sections.forEach { (sectionTitle, sectionOperators) ->
                    if (sectionTitle != null) {
                        Text(
                            text = sectionTitle,
                            style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = sizing.spacing(4.dp))
                        )
                    }
                    sectionOperators.chunked(2).forEach { rowOperators ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowOperators.forEach { operator ->
                                SelectableButton(
                                    label = operator.label,
                                    isSelected = operator.key in selectedKeys,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(sizing.component(OperatorFilterButtonHeight)),
                                    selectedColor = Color(operator.colorArgb)
                                ) { selected ->
                                    val next = if (singleSelection) {
                                        if (selected) setOf(operator.key) else emptySet()
                                    } else {
                                        if (selected) selectedKeys + operator.key else selectedKeys - operator.key
                                    }
                                    onSelectionChange(next)
                                }
                            }
                            if (rowOperators.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Contraste minimal exigé entre le liseré « activé » et le fond du panneau. Un trait de 1 dp
 * n'est pas du texte : inutile de viser les 4,5:1 des règles d'accessibilité, mais en dessous
 * de ce seuil il disparaît purement et simplement.
 */
private const val MIN_ACCENT_CONTRAST = 2.5f

/**
 * Certaines catégories de la base radio annexe portent une couleur très sombre (bleu nuit,
 * sarcelle, noir des « autres stations ») : telle quelle, le liseré du bouton activé était
 * invisible en thème sombre. On éclaircit (ou assombrit) juste ce qu'il faut pour que le trait
 * se voie, sans perdre le code couleur de la catégorie. Les couleurs déjà contrastées ne
 * bougent pas.
 */
@Composable
private fun readableAccent(color: Color): Color {
    val background = MaterialTheme.colorScheme.surface

    fun contrastWithBackground(candidate: Color): Float {
        val a = candidate.luminance() + 0.05f
        val b = background.luminance() + 0.05f
        return if (a > b) a / b else b / a
    }

    if (contrastWithBackground(color) >= MIN_ACCENT_CONTRAST) return color

    val target = if (background.luminance() < 0.5f) Color.White else Color.Black
    var adjusted = color
    var ratio = 0.15f
    while (ratio <= 0.9f) {
        adjusted = lerp(color, target, ratio)
        if (contrastWithBackground(adjusted) >= MIN_ACCENT_CONTRAST) return adjusted
        ratio += 0.15f
    }
    return adjusted
}

@Composable
fun SelectableButton(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    selectedColor: Color? = null,
    minHeight: Dp = 56.dp,
    maxLines: Int = 3,
    enabled: Boolean = true,
    onClick: (Boolean) -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val activeColor = readableAccent(selectedColor ?: MaterialTheme.colorScheme.primary)

    // Le fond reste légèrement teinté, mais le texte ne change plus de couleur
    val containerColor = if (isSelected) activeColor.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerHighest
    val contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f)
    val border = if (isSelected) BorderStroke(sizing.component(1.dp), activeColor) else null // Bordure plus fine

    Surface(
        enabled = enabled,
        onClick = { onClick(!isSelected) },
        // ✅ CORRECTION : heightIn(min = 56.dp) permet au bouton de s'agrandir s'il y a 2 lignes
        modifier = modifier.heightIn(min = sizing.component(minHeight)),
        shape = RoundedCornerShape(sizing.component(12.dp)),
        color = containerColor,
        contentColor = contentColor,
        border = border
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sizing.spacing(8.dp), vertical = sizing.spacing(8.dp))
        ) {
            val compactText = label.length >= 18
            Text(
                text = label,
                fontWeight = FontWeight.SemiBold,
                fontSize = sizing.text(if (compactText) 15.sp else 16.sp),
                maxLines = maxLines,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center, // ✅ CORRECTION : Centre le texte
                lineHeight = sizing.text(20.sp) // Rapproche joliment les deux lignes
            )
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreqRow(label: String, content: @Composable () -> Unit) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(12.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = sizing.text(18.sp),
            modifier = Modifier.width(sizing.component(50.dp))
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
            modifier = Modifier.weight(1f)
        ) { content() }
    }
}

@Composable
fun FreqButton(
    label: String,
    isSelected: Boolean,
    selectedColor: Color? = null,
    onClick: (Boolean) -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val activeColor = readableAccent(selectedColor ?: MaterialTheme.colorScheme.primary)

    // Même rendu « activé » que les technologies (SelectableButton) : fond à peine teinté,
    // liseré de la couleur active et texte de couleur constante.
    val containerColor = if (isSelected) activeColor.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerHighest
    val contentColor = MaterialTheme.colorScheme.onSurface
    val border = if (isSelected) BorderStroke(sizing.component(1.dp), activeColor) else null

    Surface(
        onClick = { onClick(!isSelected) },
        shape = RoundedCornerShape(sizing.component(8.dp)),
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = Modifier.size(width = sizing.component(if (label.length >= 12) 112.dp else 86.dp), height = sizing.component(44.dp))
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = sizing.spacing(4.dp))
        ) {
            Text(
                text = label,
                fontWeight = FontWeight.Medium,
                fontSize = sizing.text(if (label.length >= 12) 12.sp else 13.sp),
                textAlign = TextAlign.Center,
                lineHeight = sizing.text(14.sp),
                maxLines = 2
            )
        }
    }
}

@Composable
fun FilterToggleButton(
    label: String,
    prefKey: String,
    state: MutableState<Boolean>,
    prefs: SharedPreferences,
    selectedColor: Color? = null
) {
    // On utilise ton design de bouton existant
    FreqButton(
        label = label,
        isSelected = state.value,
        selectedColor = selectedColor,
        onClick = { newState ->
            state.value = newState
            prefs.edit().putBoolean(prefKey, newState).apply()
        }
    )
}
