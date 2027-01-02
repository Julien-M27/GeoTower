package fr.geotower.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import androidx.compose.ui.zIndex
import fr.geotower.R
import fr.geotower.data.community.CommunityDataPreferences
import fr.geotower.utils.AppConfig
import fr.geotower.utils.PageCustomizationPrefs
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo
import fr.geotower.ui.components.GeoTowerFadingEdgeHeight
import fr.geotower.ui.components.isGeoTowerFadingEdgeActive
import fr.geotower.ui.components.SafeClick
import fr.geotower.ui.components.oneUiActionButtonShape
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.components.LocalSheetDragLock
import fr.geotower.ui.components.ReorderableItemSlot
import fr.geotower.ui.components.rememberReorderableDragState
import fr.geotower.ui.components.rememberSheetDragLock
import fr.geotower.ui.components.reorderableContainer
import fr.geotower.ui.components.settingsPopupFadingEdge
import fr.geotower.ui.components.MiniMapViewMode
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import kotlin.math.roundToInt
import androidx.compose.runtime.mutableIntStateOf
import fr.geotower.ui.screens.emitters.loadElevationProfileIncludeObstacles
import fr.geotower.ui.screens.emitters.saveElevationProfileIncludeObstacles
import fr.geotower.ui.screens.emitters.FrequencyReferenceTechnology
import fr.geotower.utils.AboutPagePrefs
import fr.geotower.utils.ChangelogPagePrefs
import fr.geotower.utils.DepartmentStatsPreferences
import fr.geotower.utils.HomePrefs
import fr.geotower.utils.SimpleDrawerPrefs
import fr.geotower.utils.PageScrollPrefs
import fr.geotower.utils.PreferenceStores
import fr.geotower.utils.StatsDisplayMode
import fr.geotower.utils.StatsPreferences
import fr.geotower.utils.SitePagePrefs
import fr.geotower.utils.SupportPagePrefs
import fr.geotower.utils.ThroughputPrefs
import fr.geotower.utils.TechFrequencyOrder
import fr.geotower.utils.TechFrequencyOrderHelper
import fr.geotower.utils.ThroughputDisplayText
import fr.geotower.utils.radioFrequencyLabel


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteSpeedtestsSettingsSheet(
    filterMajorEnb: Boolean,
    onFilterMajorEnbChange: (Boolean) -> Unit,
    includeMissingEnb: Boolean,
    onIncludeMissingEnbChange: (Boolean) -> Unit,
    showSpeedtestsCount: Boolean,
    onShowSpeedtestsCountChange: (Boolean) -> Unit,
    showRadioDetails: Boolean,
    onShowRadioDetailsChange: (Boolean) -> Unit,
    showNetworkDetails: Boolean,
    onShowNetworkDetailsChange: (Boolean) -> Unit,
    showCoordinates: Boolean,
    onShowCoordinatesChange: (Boolean) -> Unit,
    bestMetric: String,
    onBestMetricChange: (String) -> Unit,
    sortMetric: String,
    onSortMetricChange: (String) -> Unit,
    sortDescending: Boolean,
    onSortDescendingChange: (Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        BackHandler(onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(
                    text = stringResource(R.string.appstrings_speedtests_settings_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }

            val shape = oneUiActionButtonShape(useOneUi)
            val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                Text(
                    text = stringResource(R.string.appstrings_speedtests_best_metric_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                SettingsRadioItem(
                    stringResource(R.string.appstrings_speedtests_best_average),
                    bestMetric == SiteSpeedtestsPagePreferences.SORT_AVERAGE,
                    useOneUi,
                    bubbleColor
                ) { onBestMetricChange(SiteSpeedtestsPagePreferences.SORT_AVERAGE) }
                SettingsRadioItem(
                    stringResource(R.string.appstrings_speedtests_best_max),
                    bestMetric == SiteSpeedtestsPagePreferences.SORT_MAX,
                    useOneUi,
                    bubbleColor
                ) { onBestMetricChange(SiteSpeedtestsPagePreferences.SORT_MAX) }
                SettingsRadioItem(
                    stringResource(R.string.appstrings_speedtests_best_download),
                    bestMetric == SiteSpeedtestsPagePreferences.SORT_DOWNLOAD,
                    useOneUi,
                    bubbleColor
                ) { onBestMetricChange(SiteSpeedtestsPagePreferences.SORT_DOWNLOAD) }
                Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                Text(
                    text = stringResource(R.string.appstrings_speedtests_sort_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                SettingsRadioItem(
                    stringResource(R.string.appstrings_speedtests_sort_average),
                    sortMetric == SiteSpeedtestsPagePreferences.SORT_AVERAGE,
                    useOneUi,
                    bubbleColor
                ) { onSortMetricChange(SiteSpeedtestsPagePreferences.SORT_AVERAGE) }
                SettingsRadioItem(
                    stringResource(R.string.appstrings_speedtests_sort_max),
                    sortMetric == SiteSpeedtestsPagePreferences.SORT_MAX,
                    useOneUi,
                    bubbleColor
                ) { onSortMetricChange(SiteSpeedtestsPagePreferences.SORT_MAX) }
                SettingsRadioItem(
                    stringResource(R.string.appstrings_speedtests_sort_download),
                    sortMetric == SiteSpeedtestsPagePreferences.SORT_DOWNLOAD,
                    useOneUi,
                    bubbleColor
                ) { onSortMetricChange(SiteSpeedtestsPagePreferences.SORT_DOWNLOAD) }
                SimpleSwitchCard(stringResource(R.string.appstrings_speedtests_sort_descending), sortDescending, onSortDescendingChange, shape, border, bubbleColor, useOneUi)
                Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                Text(
                    text = stringResource(R.string.appstrings_speedtests_display_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                SimpleSwitchCard(stringResource(R.string.appstrings_speedtests_filter_major_enb), filterMajorEnb, onFilterMajorEnbChange, shape, border, bubbleColor, useOneUi)
                SimpleSwitchCard(stringResource(R.string.appstrings_speedtests_include_missing_enb), includeMissingEnb, onIncludeMissingEnbChange, shape, border, bubbleColor, useOneUi)
                SimpleSwitchCard(stringResource(R.string.appstrings_speedtests_show_count), showSpeedtestsCount, onShowSpeedtestsCountChange, shape, border, bubbleColor, useOneUi)
                SimpleSwitchCard(stringResource(R.string.appstrings_speedtests_show_radio_details), showRadioDetails, onShowRadioDetailsChange, shape, border, bubbleColor, useOneUi)
                SimpleSwitchCard(stringResource(R.string.appstrings_speedtests_show_network_details), showNetworkDetails, onShowNetworkDetailsChange, shape, border, bubbleColor, useOneUi)
                SimpleSwitchCard(stringResource(R.string.appstrings_speedtests_show_coordinates), showCoordinates, onShowCoordinatesChange, shape, border, bubbleColor, useOneUi)
                PageScrollAidsCards(PageScrollPrefs.SPEEDTESTS, shape, border, bubbleColor, useOneUi, spacing = 0.dp)
            }

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(onClick = onReset) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}

@Composable
private fun throughputBlockTitle(blockId: String): String {
    return ThroughputDisplayText.blockTitle(blockId)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThroughputCalculatorSettingsSheet(
    showThroughputCalculator: Boolean,
    onThroughputCalculatorChange: (Boolean) -> Unit,
    throughputOrder: List<String>,
    onThroughputOrderChange: (List<String>) -> Unit,
    showHeader: Boolean,
    onHeaderChange: (Boolean) -> Unit,
    showSummary: Boolean,
    onSummaryChange: (Boolean) -> Unit,
    showCone: Boolean,
    onConeChange: (Boolean) -> Unit,
    showControls: Boolean,
    onControlsChange: (Boolean) -> Unit,
    showBands: Boolean,
    onBandsChange: (Boolean) -> Unit,
    showAssumptions: Boolean,
    onAssumptionsChange: (Boolean) -> Unit,
    onOpenCalculationDefaults: () -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color,
    highlightBlockId: String? = null
) {
    ReorderableBlockSettingsSheet(
        title = stringResource(R.string.appstrings_throughput_calculator_title),
        order = ThroughputPrefs.normalizeBlockOrder(throughputOrder),
        blocks = listOf(
            ConfigurableBlock(ThroughputPrefs.BLOCK_HEADER, { throughputBlockTitle(ThroughputPrefs.BLOCK_HEADER) }, showHeader, onHeaderChange),
            ConfigurableBlock(ThroughputPrefs.BLOCK_SUMMARY, { throughputBlockTitle(ThroughputPrefs.BLOCK_SUMMARY) }, showSummary, onSummaryChange),
            ConfigurableBlock(ThroughputPrefs.BLOCK_CONE, { throughputBlockTitle(ThroughputPrefs.BLOCK_CONE) }, showCone, onConeChange),
            ConfigurableBlock(ThroughputPrefs.BLOCK_CONTROLS, { throughputBlockTitle(ThroughputPrefs.BLOCK_CONTROLS) }, showControls, onControlsChange, onSettingsClick = {
                onDismiss()
                onOpenCalculationDefaults()
            }),
            ConfigurableBlock(ThroughputPrefs.BLOCK_BANDS, { throughputBlockTitle(ThroughputPrefs.BLOCK_BANDS) }, showBands, onBandsChange),
            ConfigurableBlock(ThroughputPrefs.BLOCK_ASSUMPTIONS, { throughputBlockTitle(ThroughputPrefs.BLOCK_ASSUMPTIONS) }, showAssumptions, onAssumptionsChange)
        ),
        onOrderChange = onThroughputOrderChange,
        onReset = {
            onThroughputCalculatorChange(true)
            onThroughputOrderChange(ThroughputPrefs.defaultBlockOrder)
            onHeaderChange(true)
            onSummaryChange(true)
            onConeChange(true)
            onControlsChange(true)
            onBandsChange(true)
            onAssumptionsChange(true)
        },
        onDismiss = onDismiss,
        onBack = onBack,
        sheetState = sheetState,
        useOneUi = useOneUi,
        bubbleColor = bubbleColor,
        contentBeforeList = { shape, border ->
            val sizing = LocalGeoTowerUiStyle.current.sizing
            SimpleSwitchCard(
                title = stringResource(R.string.appstrings_site_throughput_calculator_option),
                showMapLocation = showThroughputCalculator,
                onLocationChange = onThroughputCalculatorChange,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )

            Spacer(modifier = Modifier.height(sizing.spacing(20.dp)))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        },
        contentAfterReset = { shape, border ->
            PageScrollAidsCards(PageScrollPrefs.THROUGHPUT_CALCULATOR, shape, border, bubbleColor, useOneUi)
        },
        highlightBlockId = highlightBlockId
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThroughputCalculationDefaultsSheet(
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val shape = oneUiActionButtonShape(useOneUi)
    val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null
    val scrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing

    var include4G by remember { mutableStateOf(ThroughputPrefs.include4G.read(prefs)) }
    var include5G by remember { mutableStateOf(ThroughputPrefs.include5G.read(prefs)) }
    var includePlanned by remember { mutableStateOf(ThroughputPrefs.includePlanned.read(prefs)) }
    var bandSelection by remember {
        mutableStateOf(
            throughputBandDefaults
                .flatMap { it.bands }
                .associate { band -> band.prefSuffix to prefs.getBoolean(ThroughputPrefs.bandVisiblePrefKey(band.prefSuffix), true) }
        )
    }

    fun saveBool(key: String, value: Boolean, update: (Boolean) -> Unit) {
        update(value)
        prefs.edit().putBoolean(key, value).apply()
    }

    fun saveBand(prefSuffix: String, value: Boolean) {
        bandSelection = bandSelection + (prefSuffix to value)
        prefs.edit().putBoolean(ThroughputPrefs.bandVisiblePrefKey(prefSuffix), value).apply()
    }

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        BackHandler(onBack = onBack)
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(20.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(
                    stringResource(R.string.appstrings_throughput_calculation_settings_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }

            SimpleSwitchCard(stringResource(R.string.appstrings_throughput_include4g), include4G, { saveBool(ThroughputPrefs.include4G.key, it) { value -> include4G = value } }, shape, border, bubbleColor, useOneUi)
            Spacer(Modifier.height(sizing.spacing(8.dp)))
            SimpleSwitchCard(stringResource(R.string.appstrings_throughput_include5g), include5G, { saveBool(ThroughputPrefs.include5G.key, it) { value -> include5G = value } }, shape, border, bubbleColor, useOneUi)
            Spacer(Modifier.height(sizing.spacing(8.dp)))
            SimpleSwitchCard(stringResource(R.string.appstrings_throughput_include_planned), includePlanned, { saveBool(ThroughputPrefs.includePlanned.key, it) { value -> includePlanned = value } }, shape, border, bubbleColor, useOneUi)

            Spacer(Modifier.height(sizing.spacing(20.dp)))
            Text(
                stringResource(R.string.appstrings_throughput_default_frequency_bands_title),
                style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp))
            )

            throughputBandDefaults.forEach { group ->
                Text(
                    text = group.title,
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(8.dp), bottom = sizing.spacing(6.dp))
                )
                group.bands.forEach { band ->
                    SimpleSwitchCard(
                        title = band.label,
                        showMapLocation = bandSelection[band.prefSuffix] != false,
                        onLocationChange = { saveBand(band.prefSuffix, it) },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                    Spacer(Modifier.height(sizing.spacing(8.dp)))
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
            TextButton(onClick = {
                include4G = true
                include5G = true
                includePlanned = false
                bandSelection = throughputBandDefaults.flatMap { it.bands }.associate { it.prefSuffix to true }
                val editor = prefs.edit()
                    .putString(ThroughputPrefs.DEFAULT_PRESET, ThroughputPrefs.DEFAULT_PRESET_VALUE)
                    .remove(ThroughputPrefs.BAND_OVERRIDES)
                    .remove(ThroughputPrefs.MAX_LTE_CA_COMPONENTS)
                    .remove(ThroughputPrefs.MAX_NR_CA_COMPONENTS)
                    .remove(ThroughputPrefs.CUSTOM_LTE_RSRP)
                    .remove(ThroughputPrefs.CUSTOM_LTE_SINR)
                    .remove(ThroughputPrefs.CUSTOM_NR_RSRP)
                    .remove(ThroughputPrefs.CUSTOM_NR_SINR)
                    .remove(ThroughputPrefs.CUSTOM_ENVIRONMENT)
                    .remove(ThroughputPrefs.CUSTOM_POSITION)
                    .remove(ThroughputPrefs.CUSTOM_NETWORK_LOAD)
                    .remove(ThroughputPrefs.CUSTOM_BACKHAUL)
                    .remove(ThroughputPrefs.CUSTOM_LTE_AGGREGATION)
                    .remove(ThroughputPrefs.CUSTOM_DEVICE)
                    .remove(ThroughputPrefs.CUSTOM_SELECTED_LAT)
                    .remove(ThroughputPrefs.CUSTOM_SELECTED_LON)
                    .remove(ThroughputPrefs.CUSTOM_RECEIVER_HEIGHT)
                    .putInt(ThroughputPrefs.CUSTOM_LTE_DOWN, 3)
                    .putInt(ThroughputPrefs.CUSTOM_LTE_UP, 2)
                    .putInt(ThroughputPrefs.CUSTOM_NR_DOWN, 3)
                    .putInt(ThroughputPrefs.CUSTOM_NR_UP, 2)
                    .putBoolean(ThroughputPrefs.include4G.key, true)
                    .putBoolean(ThroughputPrefs.include5G.key, true)
                    .putBoolean(ThroughputPrefs.includePlanned.key, false)
                throughputBandDefaults.flatMap { it.bands }.forEach { band ->
                    editor.putBoolean(ThroughputPrefs.bandVisiblePrefKey(band.prefSuffix), true)
                }
                editor.apply()
            }) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}

private data class ThroughputBandDefaultGroup(
    val title: String,
    val bands: List<ThroughputBandDefault>
)

private data class ThroughputBandDefault(
    val prefSuffix: String,
    val label: String
)

private val throughputBandDefaults = listOf(
    ThroughputBandDefaultGroup(
        title = "4G",
        bands = listOf(
            ThroughputBandDefault("4g_2600", "2600 MHz (B7)"),
            ThroughputBandDefault("4g_2100", "2100 MHz (B1)"),
            ThroughputBandDefault("4g_1800", "1800 MHz (B3)"),
            ThroughputBandDefault("4g_900", "900 MHz (B8)"),
            ThroughputBandDefault("4g_800", "800 MHz (B20)"),
            ThroughputBandDefault("4g_700", "700 MHz (B28)")
        )
    ),
    ThroughputBandDefaultGroup(
        title = "5G",
        bands = listOf(
            ThroughputBandDefault("5g_26000", "26 GHz (exp) (N258)"),
            ThroughputBandDefault("5g_4200", "4200 MHz (exp) (N77)"),
            ThroughputBandDefault("5g_3500", "3500 MHz (N78)"),
            ThroughputBandDefault("5g_2100", "2100 MHz (N1)"),
            ThroughputBandDefault("5g_1400", "1400 MHz (exp) (N75)"),
            ThroughputBandDefault("5g_700", "700 MHz (N28)")
        )
    )
)

data class ConfigurableBlock(
    val id: String,
    val title: @Composable () -> String,
    val visible: Boolean,
    val onVisibilityChange: (Boolean) -> Unit,
    val isAvailable: Boolean = true,
    val hideSwitch: Boolean = false,
    val onSettingsClick: (() -> Unit)? = null
)

/**
 * Défilement d'une feuille de réglages, tel que [ReorderableBlockList] en a besoin pour amener la
 * ligne visée par un appui long aussi haut que possible.
 *
 * [viewportModifier] se pose AVANT `verticalScroll` : ce nœud-là est le viewport, il ne bouge pas
 * avec le contenu, et sa position racine sert de référence à tous les calculs.
 */
@Stable
internal class SettingsSheetScroll(val state: ScrollState) {
    var viewportTop by mutableFloatStateOf(Float.NaN)
        private set

    val viewportModifier: Modifier = Modifier.onGloballyPositioned { viewportTop = it.positionInRoot().y }

    /**
     * Pose l'élément dont le haut est en [anchorRootY] (coordonnées racine) juste sous la bande
     * estompée, ou aussi haut que le contenu restant le permet. Rend `false` tant que les mesures
     * manquent ou qu'il n'y a rien à faire défiler : à l'appelant de se rabattre sur autre chose.
     */
    suspend fun alignToTop(anchorRootY: Float, fadeInsetPx: Float): Boolean {
        if (anchorRootY.isNaN() || viewportTop.isNaN() || state.maxValue <= 0) return false
        val target = (state.value + (anchorRootY - viewportTop - fadeInsetPx))
            .roundToInt()
            .coerceIn(0, state.maxValue)
        state.animateScrollTo(target)
        return true
    }
}

@Composable
internal fun rememberSettingsSheetScroll(): SettingsSheetScroll {
    val state = rememberScrollState()
    return remember(state) { SettingsSheetScroll(state) }
}

@Composable
internal fun ReorderableBlockList(
    order: List<String>,
    blocks: List<ConfigurableBlock>,
    onOrderChange: (List<String>) -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    cardHeight: Dp = 64.dp,
    spacing: Dp = 12.dp,
    highlightBlockId: String? = null,
    sheetScroll: SettingsSheetScroll? = null
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val scaledCardHeight = sizing.component(cardHeight)
    val scaledSpacing = sizing.spacing(spacing)
    val currentOrder by rememberUpdatedState(order)
    val reorderState = rememberReorderableDragState(currentOrder, scaledCardHeight, scaledSpacing, onOrderChange)
    val blocksById = blocks.associateBy { it.id }

    // Ligne désignée par un appui long sur la page : remontée aussi haut que la feuille le permet
    // puis teintée le temps que l'œil la trouve, avant de redevenir une ligne comme les autres.
    val highlightRequester = remember { BringIntoViewRequester() }
    var highlighted by remember(highlightBlockId) { mutableStateOf(highlightBlockId) }
    // La position de la ligne n'est PAS lue en composition (elle change à chaque frame de
    // défilement) : seul ce drapeau, qui ne bascule qu'une fois, sert de clé à l'effet.
    var highlightTop by remember(highlightBlockId) { mutableFloatStateOf(Float.NaN) }
    var highlightMeasured by remember(highlightBlockId) { mutableStateOf(false) }
    var hasAlignedHighlight by remember(highlightBlockId) { mutableStateOf(false) }
    // Le fondu du haut délave 80 dp (voir geoTowerFadingEdge) : viser le bord même du viewport
    // poserait la ligne en plein dedans, on s'arrête donc SOUS la bande.
    val fadeInsetPx = if (isGeoTowerFadingEdgeActive()) {
        with(LocalDensity.current) { GeoTowerFadingEdgeHeight.toPx() }
    } else {
        0f
    }

    LaunchedEffect(highlightBlockId) {
        if (highlightBlockId == null) return@LaunchedEffect
        delay(2500)
        highlighted = null
    }

    // La feuille arrive en s'animant : on aligne dès que la ligne est mesurée, puis une seconde
    // fois une fois l'animation posée. Un seul alignement par appui long, sinon toucher un
    // interrupteur — qui change la hauteur du contenu — ramènerait la liste ici.
    LaunchedEffect(highlightBlockId, sheetScroll?.state?.maxValue, highlightMeasured) {
        if (highlightBlockId == null || hasAlignedHighlight) return@LaunchedEffect
        // Pas de contexte de défilement, ou rien à faire défiler : au moins la rendre visible.
        if (sheetScroll == null || !sheetScroll.alignToTop(highlightTop, fadeInsetPx)) {
            highlightRequester.bringIntoView()
            return@LaunchedEffect
        }
        delay(220)
        sheetScroll.alignToTop(highlightTop, fadeInsetPx)
        hasAlignedHighlight = true
    }

    Column(
        modifier = Modifier.reorderableContainer(reorderState),
        verticalArrangement = Arrangement.spacedBy(scaledSpacing)
    ) {
        currentOrder.forEach { blockId ->
            val block = blocksById[blockId]
            if (block != null && block.isAvailable) {
                key(blockId) {
                    ReorderableItemSlot(state = reorderState, item = blockId, shape = shape) { isDragged ->
                        DraggableSwitchCard(
                            block.title(),
                            block.visible,
                            block.onVisibilityChange,
                            shape,
                            border,
                            bubbleColor,
                            useOneUi,
                            Modifier,
                            isDragged,
                            0f,
                            scaledCardHeight,
                            hideSwitch = block.hideSwitch,
                            onSettingsClick = block.onSettingsClick,
                            highlighted = highlighted == blockId,
                            anchorModifier = if (highlightBlockId == blockId) {
                                Modifier
                                    .bringIntoViewRequester(highlightRequester)
                                    .onGloballyPositioned {
                                        highlightTop = it.positionInRoot().y
                                        if (!highlightMeasured) highlightMeasured = true
                                    }
                            } else {
                                Modifier
                            },
                            useExternalSlot = true
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReorderableBlockSettingsSheet(
    title: String,
    order: List<String>,
    blocks: List<ConfigurableBlock>,
    onOrderChange: (List<String>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color,
    contentBeforeList: @Composable ColumnScope.(Shape, BorderStroke?) -> Unit = { _, _ -> },
    contentAfterReset: @Composable ColumnScope.(Shape, BorderStroke?) -> Unit = { _, _ -> },
    highlightBlockId: String? = null
) {
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val sheetScroll = rememberSettingsSheetScroll()
    val scrollState = sheetScroll.state
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val shape = oneUiActionButtonShape(useOneUi)
    val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BottomSheetDefaults.DragHandle(modifier = Modifier.padding(top = sizing.spacing(8.dp), bottom = sizing.spacing(4.dp)))
            }
        }
    ) {
        BackHandler(onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .then(sheetScroll.viewportModifier)
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(title, style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            contentBeforeList(shape, border)
            Text(stringResource(R.string.appstrings_drag_to_reorder_hint), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = sizing.spacing(24.dp)), textAlign = TextAlign.Center)

            ReorderableBlockList(
                order = order,
                blocks = blocks,
                onOrderChange = onOrderChange,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi,
                highlightBlockId = highlightBlockId,
                sheetScroll = sheetScroll
            )

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(onClick = onReset) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            contentAfterReset(shape, border)
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportSettingsSheet(
    supportOrder: List<String>, onOrderChange: (List<String>) -> Unit,
    showMap: Boolean, onMapChange: (Boolean) -> Unit,
    showDetails: Boolean, onDetailsChange: (Boolean) -> Unit,
    showPhotos: Boolean, onPhotosChange: (Boolean) -> Unit,
    showOpenMap: Boolean, onOpenMapChange: (Boolean) -> Unit,
    showNav: Boolean, onNavChange: (Boolean) -> Unit,
    showShare: Boolean, onShareChange: (Boolean) -> Unit,
    showOperators: Boolean, onOperatorsChange: (Boolean) -> Unit,
    onOpenMiniMapSettings: () -> Unit,
    onOpenPhotosSettings: () -> Unit,
    onOpenOperatorsSettings: () -> Unit,
    onDismiss: () -> Unit, onBack: () -> Unit,
    sheetState: SheetState, useOneUi: Boolean, bubbleColor: Color,
    highlightBlockId: String? = null
) {
    ReorderableBlockSettingsSheet(
        title = stringResource(R.string.appstrings_page_support_settings),
        order = supportOrder,
        blocks = listOf(
            ConfigurableBlock("map", { stringResource(R.string.appstrings_support_map_option) }, showMap, onMapChange, onSettingsClick = onOpenMiniMapSettings),
            ConfigurableBlock("details", { stringResource(R.string.appstrings_support_details_option) }, showDetails, onDetailsChange),
            ConfigurableBlock("photos", { stringResource(R.string.appstrings_support_photos_option) }, showPhotos, onPhotosChange, onSettingsClick = {
                onDismiss()
                onOpenPhotosSettings()
            }),
            ConfigurableBlock("open_map", { stringResource(R.string.appstrings_support_open_map_option) }, showOpenMap, onOpenMapChange),
            ConfigurableBlock("nav", { stringResource(R.string.appstrings_support_nav_option) }, showNav, onNavChange),
            ConfigurableBlock("share", { stringResource(R.string.appstrings_support_share_option) }, showShare, onShareChange),
            ConfigurableBlock("operators", { stringResource(R.string.appstrings_support_operators_option) }, showOperators, onOperatorsChange, onSettingsClick = {
                onDismiss()
                onOpenOperatorsSettings()
            })
        ),
        onOrderChange = onOrderChange,
        onReset = {
            onOrderChange(SupportPagePrefs.defaultOrder)
            onMapChange(true)
            onDetailsChange(true)
            onPhotosChange(true)
            onOpenMapChange(true)
            onNavChange(true)
            onShareChange(true)
            onOperatorsChange(true)
        },
        onDismiss = onDismiss,
        onBack = onBack,
        sheetState = sheetState,
        useOneUi = useOneUi,
        bubbleColor = bubbleColor,
        contentAfterReset = { shape, border ->
            PageScrollAidsCards(PageScrollPrefs.SUPPORT, shape, border, bubbleColor, useOneUi)
        },
        highlightBlockId = highlightBlockId
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteSettingsSheet(
    siteOrder: List<String>, onOrderChange: (List<String>) -> Unit,
    showOperator: Boolean, onOperatorChange: (Boolean) -> Unit,
    // Le cap et la hauteur formaient un seul bloc « Cap et hauteur » : deux lignes depuis, réglables
    // et déplaçables séparément (voir SitePagePrefs.LEGACY_BEARING_HEIGHT pour la reprise).
    showBearing: Boolean, onBearingChange: (Boolean) -> Unit,
    showHeight: Boolean, onHeightChange: (Boolean) -> Unit,
    showMap: Boolean, onMapChange: (Boolean) -> Unit,
    showSupportDetails: Boolean, onSupportDetailsChange: (Boolean) -> Unit,
    showPhotos: Boolean, onPhotosChange: (Boolean) -> Unit,
    showPanelHeights: Boolean, onPanelHeightsChange: (Boolean) -> Unit,
    showIds: Boolean, onIdsChange: (Boolean) -> Unit,
    showNetworkIds: Boolean, onNetworkIdsChange: (Boolean) -> Unit,
    showOpenMap: Boolean, onOpenMapChange: (Boolean) -> Unit,
    showElevationProfile: Boolean, onElevationProfileChange: (Boolean) -> Unit,
    showThroughputCalculator: Boolean, onThroughputCalculatorChange: (Boolean) -> Unit,
    // La couverture théorique n'avait pas d'interrupteur : son bloc était donc impossible à
    // masquer, alors que le mode simplifié le retire par défaut de ses sections opérateur.
    showTheoreticalCoverage: Boolean, onTheoreticalCoverageChange: (Boolean) -> Unit,
    showNav: Boolean, onNavChange: (Boolean) -> Unit,
    showShare: Boolean, onShareChange: (Boolean) -> Unit,
    showDates: Boolean, onDatesChange: (Boolean) -> Unit,
    showAddress: Boolean, onAddressChange: (Boolean) -> Unit,
    showStatus: Boolean, onStatusChange: (Boolean) -> Unit,
    showStatusVoice: Boolean, onStatusVoiceChange: (Boolean) -> Unit,
    showStatusData: Boolean, onStatusDataChange: (Boolean) -> Unit,
    showSpeedtest: Boolean, onSpeedtestChange: (Boolean) -> Unit,
    showFreqs: Boolean, onFreqsChange: (Boolean) -> Unit,
    showLinks: Boolean, onLinksChange: (Boolean) -> Unit,
    onOpenMiniMapSettings: () -> Unit,
    onOpenFrequencies: () -> Unit,
    onOpenPhotosSettings: () -> Unit,
    onOpenSpeedtestSettings: () -> Unit,
    onOpenStatusSettings: () -> Unit,
    onOpenElevationProfileSettings: () -> Unit = {},
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color,
    highlightBlockId: String? = null,
    // Les sections opérateur du mode simplifié réutilisent cette feuille avec leur propre titre :
    // ce sont les mêmes blocs, mais réglés séparément (cf. EmbeddedSiteBlocksSettingsSheet).
    title: String? = null,
    isCanadaSite: Boolean = fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value == fr.geotower.data.db.DatabaseCountry.CA,
    isNonMobileSite: Boolean = false
) {
    ReorderableBlockSettingsSheet(
        title = title ?: stringResource(R.string.appstrings_page_site_settings),
        order = siteOrder,
        blocks = listOf(
            ConfigurableBlock("operator", { stringResource(R.string.appstrings_site_operator_option) }, showOperator, onOperatorChange),
            ConfigurableBlock("bearing", { stringResource(R.string.appstrings_site_bearing_option) }, showBearing, onBearingChange, isAvailable = AppConfig.hasCompass.value),
            ConfigurableBlock("height", { stringResource(R.string.appstrings_site_height_option) }, showHeight, onHeightChange),
            ConfigurableBlock("map", { stringResource(R.string.appstrings_site_map_option) }, showMap, onMapChange, onSettingsClick = onOpenMiniMapSettings),
            ConfigurableBlock("support_details", { stringResource(R.string.appstrings_site_support_details_option) }, showSupportDetails, onSupportDetailsChange),
            ConfigurableBlock("photos", { stringResource(R.string.appstrings_site_photos_and_schemes_option) }, showPhotos, onPhotosChange, isAvailable = !isNonMobileSite, onSettingsClick = {
                onDismiss()
                onOpenPhotosSettings()
            }),
            ConfigurableBlock("ids", { stringResource(R.string.appstrings_site_ids_option) }, showIds, onIdsChange),
            ConfigurableBlock("network_ids", { stringResource(R.string.appstrings_site_network_ids_option) }, showNetworkIds, onNetworkIdsChange, isAvailable = !isCanadaSite && !isNonMobileSite),
            ConfigurableBlock("open_map", { stringResource(R.string.appstrings_site_open_map_option) }, showOpenMap, onOpenMapChange),
            ConfigurableBlock(
                "elevation_profile",
                { stringResource(R.string.appstrings_site_elevation_profile_option) },
                showElevationProfile,
                onElevationProfileChange,
                isAvailable = !isCanadaSite,
                onSettingsClick = if (isNonMobileSite) {
                    null
                } else {
                    {
                        onDismiss()
                        onOpenElevationProfileSettings()
                    }
                }
            ),
            ConfigurableBlock("throughput_calculator", { stringResource(R.string.appstrings_site_throughput_calculator_option) }, showThroughputCalculator, onThroughputCalculatorChange, isAvailable = !isNonMobileSite),
            ConfigurableBlock("theoretical_coverage", { stringResource(R.string.appstrings_coverage_button) }, showTheoreticalCoverage, onTheoreticalCoverageChange, isAvailable = !isCanadaSite && !isNonMobileSite),
            ConfigurableBlock("nav", { stringResource(R.string.appstrings_site_nav_option) }, showNav, onNavChange),
            ConfigurableBlock("share", { stringResource(R.string.appstrings_site_share_option) }, showShare, onShareChange),
            ConfigurableBlock("dates", { stringResource(R.string.appstrings_site_dates_option) }, showDates, onDatesChange),
            ConfigurableBlock("address", { stringResource(R.string.appstrings_site_address_option) }, showAddress, onAddressChange),
            ConfigurableBlock("status", { stringResource(R.string.appstrings_show_status_option) }, showStatus, onStatusChange, isAvailable = !isCanadaSite && !isNonMobileSite, onSettingsClick = {
                onDismiss()
                onOpenStatusSettings()
            }),
            ConfigurableBlock("speedtest", { stringResource(R.string.appstrings_show_speedtest_label) }, showSpeedtest, onSpeedtestChange, isAvailable = !isCanadaSite && !isNonMobileSite, onSettingsClick = {
                onDismiss()
                onOpenSpeedtestSettings()
            }),
            ConfigurableBlock(
                "freqs",
                { stringResource(R.string.appstrings_site_freqs_option) },
                showFreqs,
                onFreqsChange,
                onSettingsClick = if (isNonMobileSite) {
                    null
                } else {
                    {
                        onDismiss()
                        onOpenFrequencies()
                    }
                }
            ),
            ConfigurableBlock("links", { stringResource(R.string.appstrings_site_links_option) }, showLinks, onLinksChange, isAvailable = !isCanadaSite)
        ),
        onOrderChange = onOrderChange,
        onReset = {
            onOrderChange(if (isNonMobileSite) SitePagePrefs.nonMobileDefaultOrder else SitePagePrefs.defaultOrder)
            onOperatorChange(true)
            onBearingChange(true)
            onHeightChange(true)
            onMapChange(true)
            onSupportDetailsChange(true)
            onPhotosChange(true)
            onSpeedtestChange(true)
            onPanelHeightsChange(true)
            onIdsChange(true)
            onOpenMapChange(true)
            onElevationProfileChange(true)
            onThroughputCalculatorChange(true)
            onTheoreticalCoverageChange(true)
            onNavChange(true)
            onShareChange(true)
            onDatesChange(true)
            onAddressChange(true)
            onStatusChange(true)
            onStatusVoiceChange(true)
            onStatusDataChange(true)
            onFreqsChange(true)
            onLinksChange(true)
        },
        onDismiss = onDismiss,
        onBack = onBack,
        sheetState = sheetState,
        useOneUi = useOneUi,
        bubbleColor = bubbleColor,
        contentAfterReset = { shape, border ->
            PageScrollAidsCards(PageScrollPrefs.SITE, shape, border, bubbleColor, useOneUi)
        },
        highlightBlockId = highlightBlockId
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteElevationProfileButtonsSettingsSheet(
    showStandard: Boolean,
    onStandardChange: (Boolean) -> Unit,
    showFh: Boolean,
    onFhChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val shape = oneUiActionButtonShape(useOneUi)
    val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BottomSheetDefaults.DragHandle(modifier = Modifier.padding(top = sizing.spacing(8.dp), bottom = sizing.spacing(4.dp)))
            }
        }
    ) {
        BackHandler(onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(20.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(
                    stringResource(R.string.appstrings_site_elevation_profile_buttons_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Text(
                stringResource(R.string.appstrings_site_elevation_profile_buttons_description),
                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(16.dp)),
                textAlign = TextAlign.Center
            )
            SimpleSwitchCard(
                title = stringResource(R.string.appstrings_site_elevation_profile_standard_option),
                showMapLocation = showStandard,
                onLocationChange = onStandardChange,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
            SimpleSwitchCard(
                title = stringResource(R.string.appstrings_site_elevation_profile_fh_option),
                showMapLocation = showFh,
                onLocationChange = onFhChange,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )
            Spacer(Modifier.height(sizing.spacing(32.dp)))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteStatusRowsSettingsSheet(
    showVoice: Boolean,
    onVoiceChange: (Boolean) -> Unit,
    showData: Boolean,
    onDataChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val shape = oneUiActionButtonShape(useOneUi)
    val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BottomSheetDefaults.DragHandle(modifier = Modifier.padding(top = sizing.spacing(8.dp), bottom = sizing.spacing(4.dp)))
            }
        }
    ) {
        BackHandler(onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(20.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(
                    stringResource(R.string.appstrings_site_status_lines_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Text(
                stringResource(R.string.appstrings_site_status_lines_description),
                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(16.dp)),
                textAlign = TextAlign.Center
            )
            SimpleSwitchCard(
                title = stringResource(R.string.appstrings_site_status_voice_option),
                showMapLocation = showVoice,
                onLocationChange = onVoiceChange,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
            SimpleSwitchCard(
                title = stringResource(R.string.appstrings_site_status_data_option),
                showMapLocation = showData,
                onLocationChange = onDataChange,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )
            Spacer(Modifier.height(sizing.spacing(32.dp)))
        }
    }
}

// ===== Réglages par défaut « Couverture théorique » (centralisés ici) =====
const val COVERAGE_DEFAULTS_PREFS = "GeoTowerPrefs"
const val COVERAGE_PREF_QUALITY = "coverage_default_quality"
const val COVERAGE_PREF_OBSTACLES = "coverage_default_obstacles"
const val COVERAGE_PREF_TILT = "coverage_default_tilt"

/** Feuille de réglages par DÉFAUT de la couverture théorique (qualité, obstacles, down-tilt), persistés. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoverageSettingsSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    onBack: (() -> Unit)? = null
) {
    val sizing = LocalGeoTowerUiSizing.current
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(COVERAGE_DEFAULTS_PREFS, Context.MODE_PRIVATE)
    var quality by remember { mutableIntStateOf(prefs.getInt(COVERAGE_PREF_QUALITY, 1)) }
    var obstacles by remember { mutableStateOf(prefs.getBoolean(COVERAGE_PREF_OBSTACLES, true)) }
    var tilt by remember { mutableIntStateOf(prefs.getInt(COVERAGE_PREF_TILT, 5)) }

    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val bg = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bg,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        if (onBack != null) BackHandler(onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = sizing.spacing(24.dp), end = sizing.spacing(24.dp), bottom = sizing.spacing(48.dp)),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                } else {
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }
                Text(
                    stringResource(R.string.appstrings_coverage_settings_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Text("${stringResource(R.string.appstrings_coverage_quality)} (${quality + 1}/4)", fontWeight = FontWeight.Bold)
            OneUiDefaultSlider(
                value = quality.toFloat(),
                valueRange = 0f..3f,
                steps = 2,
                useOneUi = useOneUi,
                onValueChange = { quality = it.roundToInt() },
                onValueChangeFinished = { prefs.edit().putInt(COVERAGE_PREF_QUALITY, quality).apply() }
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                fr.geotower.ui.components.GeoTowerSwitch(
                    checked = obstacles,
                    onCheckedChange = { obstacles = it; prefs.edit().putBoolean(COVERAGE_PREF_OBSTACLES, it).apply() },
                    useOneUi = useOneUi
                )
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_coverage_obstacles))
            }
            Text("${stringResource(R.string.appstrings_coverage_tilt)} : $tilt°", fontWeight = FontWeight.Bold)
            OneUiDefaultSlider(
                value = tilt.toFloat(),
                valueRange = 0f..15f,
                steps = 14,
                useOneUi = useOneUi,
                onValueChange = { tilt = it.roundToInt() },
                onValueChangeFinished = { prefs.edit().putInt(COVERAGE_PREF_TILT, tilt).apply() }
            )
            ScrollAidSwitchRows(PageScrollPrefs.COVERAGE, prefs, useOneUi)
            TextButton(
                onClick = {
                    quality = 1
                    obstacles = true
                    tilt = 5
                    prefs.edit()
                        .putInt(COVERAGE_PREF_QUALITY, 1)
                        .putBoolean(COVERAGE_PREF_OBSTACLES, true)
                        .putInt(COVERAGE_PREF_TILT, 5)
                        .apply()
                    PageScrollPrefs.Aid.entries.forEach { aid ->
                        PageScrollPrefs.set(prefs, aid, PageScrollPrefs.COVERAGE, PageScrollPrefs.defaultEnabled(aid, PageScrollPrefs.COVERAGE))
                    }
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** Feuille de réglages par DÉFAUT du profil altimétrique : prise en compte des obstacles (bâtiments). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElevationProfileSettingsSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    onBack: (() -> Unit)? = null
) {
    val sizing = LocalGeoTowerUiSizing.current
    val context = LocalContext.current
    var obstacles by remember { mutableStateOf(loadElevationProfileIncludeObstacles(context)) }

    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val bg = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bg,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        if (onBack != null) BackHandler(onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = sizing.spacing(24.dp), end = sizing.spacing(24.dp), bottom = sizing.spacing(48.dp)),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                } else {
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }
                Text(
                    stringResource(R.string.appstrings_coverage_settings_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                fr.geotower.ui.components.GeoTowerSwitch(
                    checked = obstacles,
                    onCheckedChange = { obstacles = it; saveElevationProfileIncludeObstacles(context, it) },
                    useOneUi = useOneUi
                )
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_coverage_obstacles))
            }
            val scrollAidPrefs = remember(context) {
                context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            }
            ScrollAidSwitchRows(PageScrollPrefs.ELEVATION_PROFILE, scrollAidPrefs, useOneUi)
            TextButton(
                onClick = {
                    obstacles = false
                    saveElevationProfileIncludeObstacles(context, false)
                    PageScrollPrefs.Aid.entries.forEach { aid ->
                        PageScrollPrefs.set(scrollAidPrefs, aid, PageScrollPrefs.ELEVATION_PROFILE, PageScrollPrefs.defaultEnabled(aid, PageScrollPrefs.ELEVATION_PROFILE))
                    }
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** Feuille de réglages de la page Comparateur de sites : aides au défilement. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteComparatorSettingsSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiSizing.current
    val context = LocalContext.current
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val bg = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bg,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = sizing.spacing(24.dp), end = sizing.spacing(24.dp), bottom = sizing.spacing(48.dp)),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
        ) {
            Text(
                stringResource(R.string.site_comparator_title),
                style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            val scrollAidPrefs = remember(context) {
                context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            }
            ScrollAidSwitchRows(PageScrollPrefs.SITE_COMPARATOR, scrollAidPrefs, useOneUi)
        }
    }
}

/** Slider stylé OneUI (rail épais + pastilles + pouce cerclé) quand OneUI est actif, sinon Slider standard. */
@Composable
private fun OneUiDefaultSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    useOneUi: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    if (!useOneUi) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = steps
        )
        return
    }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val tickCount = steps.coerceAtLeast(0) + 2
    val inactiveTrack = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
    val activeTrack = MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
    val dotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        steps = steps,
        thumb = {
            Box(
                modifier = Modifier
                    .size(sizing.component(22.dp))
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
            )
        },
        track = {
            Canvas(modifier = Modifier.fillMaxWidth().height(sizing.component(12.dp))) {
                val centerY = size.height / 2
                drawLine(inactiveTrack, Offset(0f, centerY), Offset(size.width, centerY), 10.dp.toPx(), StrokeCap.Round)
                drawLine(activeTrack, Offset(0f, centerY), Offset(size.width * fraction, centerY), 10.dp.toPx(), StrokeCap.Round)
                val radius = if (tickCount > 52) 0.85.dp.toPx() else 1.15.dp.toPx()
                val lastIndex = (tickCount - 1).coerceAtLeast(1)
                for (i in 0 until tickCount) {
                    drawCircle(dotColor, radius, Offset(size.width * (i.toFloat() / lastIndex.toFloat()), centerY))
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiniMapSettingsSheet(
    selectedMode: MiniMapViewMode,
    onModeChange: (MiniMapViewMode) -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val shape = oneUiActionButtonShape(useOneUi)
    val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    val sizing = LocalGeoTowerUiStyle.current.sizing

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BottomSheetDefaults.DragHandle(modifier = Modifier.padding(top = sizing.spacing(8.dp), bottom = sizing.spacing(4.dp)))
            }
        }
    ) {
        BackHandler(onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(20.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(
                    stringResource(R.string.appstrings_mini_map_settings_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }

            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp)), modifier = Modifier.fillMaxWidth()) {
                MiniMapModeOption(
                    title = stringResource(R.string.appstrings_mini_map_antenna_centered),
                    selected = selectedMode == MiniMapViewMode.AntennaCentered,
                    shape = shape,
                    border = border,
                    cardBg = cardBg
                ) {
                    onModeChange(MiniMapViewMode.AntennaCentered)
                }
                MiniMapModeOption(
                    title = stringResource(R.string.appstrings_mini_map_user_to_antenna),
                    selected = selectedMode == MiniMapViewMode.UserToAntenna,
                    shape = shape,
                    border = border,
                    cardBg = cardBg
                ) {
                    onModeChange(MiniMapViewMode.UserToAntenna)
                }
            }
        }
    }
}

@Composable
private fun MiniMapModeOption(
    title: String,
    selected: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    border: BorderStroke?,
    cardBg: Color,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Surface(
        onClick = onClick,
        shape = shape,
        border = border,
        color = cardBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(14.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun statsSettingsBlockTitle(blockId: String): String {
    return when (blockId) {
        "supports" -> stringResource(R.string.appstrings_stats_supports_title)
        "5G" -> stringResource(R.string.appstrings_stats5_g_title)
        "4G" -> stringResource(R.string.appstrings_stats4_g_title)
        "3G" -> stringResource(R.string.appstrings_stats3_g_title)
        "2G" -> stringResource(R.string.appstrings_stats2_g_title)
        else -> blockId
    }
}

@Composable
private fun statsDisplayModeTitle(mode: StatsDisplayMode): String {
    return when (mode) {
        StatsDisplayMode.Sites -> stringResource(R.string.appstrings_declared_sites_label)
        StatsDisplayMode.Active -> stringResource(R.string.appstrings_active_sites_label)
        StatsDisplayMode.Both -> stringResource(R.string.appstrings_active_declared_sites_label)
    }
}

@Composable
private fun departmentStatsBlockTitle(blockId: String): String = when (blockId) {
    DepartmentStatsPreferences.BLOCK_AUTHORISATIONS -> stringResource(R.string.department_stats_authorisations_title)
    DepartmentStatsPreferences.BLOCK_OPERATORS -> stringResource(R.string.department_stats_matrix_title)
    else -> blockId
}

/**
 * Réglages de la page « Statistiques par département » : les deux blocs de la fiche se réordonnent
 * et se masquent, les trois options d'affichage pilotent la liste, et les aides au défilement
 * suivent le même mécanisme que les autres pages.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartmentStatsSettingsSheet(
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color,
    highlightBlockId: String? = null
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val shape = oneUiActionButtonShape(useOneUi)
    val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null
    val sheetScroll = rememberSettingsSheetScroll()
    val scrollState = sheetScroll.state
    val sizing = LocalGeoTowerUiStyle.current.sizing

    var blockOrder by remember { mutableStateOf(DepartmentStatsPreferences.blockOrder(prefs)) }
    val blockVisibility = remember {
        mutableStateMapOf<String, Boolean>().apply {
            DepartmentStatsPreferences.defaultBlockOrder.forEach { blockId ->
                put(blockId, DepartmentStatsPreferences.isBlockVisible(prefs, blockId))
            }
        }
    }
    val listOptions = remember {
        mutableStateMapOf<String, Boolean>().apply {
            DepartmentStatsPreferences.listOptionKeys.forEach { key ->
                put(key, DepartmentStatsPreferences.isOptionEnabled(prefs, key))
            }
        }
    }

    fun saveOrder(newOrder: List<String>) {
        val normalized = DepartmentStatsPreferences.normalizeBlockOrder(newOrder)
        blockOrder = normalized
        prefs.edit().putString(DepartmentStatsPreferences.PREF_ORDER, normalized.joinToString(",")).apply()
    }

    fun saveBlockVisibility(blockId: String, visible: Boolean) {
        blockVisibility[blockId] = visible
        prefs.edit().putBoolean(DepartmentStatsPreferences.blockVisiblePrefKey(blockId), visible).apply()
    }

    fun saveOption(key: String, enabled: Boolean) {
        listOptions[key] = enabled
        DepartmentStatsPreferences.setOptionEnabled(prefs, key, enabled)
    }

    fun resetSettings() {
        val editor = prefs.edit()
        blockOrder = DepartmentStatsPreferences.defaultBlockOrder
        editor.putString(
            DepartmentStatsPreferences.PREF_ORDER,
            DepartmentStatsPreferences.defaultBlockOrder.joinToString(",")
        )
        DepartmentStatsPreferences.defaultBlockOrder.forEach { blockId ->
            blockVisibility[blockId] = true
            editor.putBoolean(DepartmentStatsPreferences.blockVisiblePrefKey(blockId), true)
        }
        DepartmentStatsPreferences.listOptionKeys.forEach { key ->
            listOptions[key] = true
            editor.putBoolean(key, true)
        }
        editor.apply()
        PageScrollPrefs.Aid.entries.forEach { aid ->
            PageScrollPrefs.set(
                prefs,
                aid,
                PageScrollPrefs.DEPARTMENT_STATS,
                PageScrollPrefs.defaultEnabled(aid, PageScrollPrefs.DEPARTMENT_STATS)
            )
        }
    }

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        BackHandler(onBack = onBack)
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .then(sheetScroll.viewportModifier)
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(4.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(
                    text = stringResource(R.string.department_stats_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Text(
                text = stringResource(R.string.appstrings_drag_to_reorder_hint),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = sizing.spacing(16.dp)),
                textAlign = TextAlign.Center
            )

            ReorderableBlockList(
                order = blockOrder,
                blocks = DepartmentStatsPreferences.defaultBlockOrder.map { blockId ->
                    ConfigurableBlock(
                        id = blockId,
                        title = { departmentStatsBlockTitle(blockId) },
                        visible = blockVisibility[blockId] ?: true,
                        onVisibilityChange = { saveBlockVisibility(blockId, it) }
                    )
                },
                onOrderChange = ::saveOrder,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi,
                highlightBlockId = highlightBlockId,
                sheetScroll = sheetScroll
            )

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
            Text(
                text = stringResource(R.string.department_stats_list_options_title),
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(10.dp))
            )

            SimpleSwitchCard(
                title = stringResource(R.string.department_stats_option_search),
                showMapLocation = listOptions[DepartmentStatsPreferences.PREF_SHOW_SEARCH] ?: true,
                onLocationChange = { saveOption(DepartmentStatsPreferences.PREF_SHOW_SEARCH, it) },
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
            SimpleSwitchCard(
                title = stringResource(R.string.department_stats_option_current),
                showMapLocation = listOptions[DepartmentStatsPreferences.PREF_SHOW_CURRENT] ?: true,
                onLocationChange = { saveOption(DepartmentStatsPreferences.PREF_SHOW_CURRENT, it) },
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
            SimpleSwitchCard(
                title = stringResource(R.string.department_stats_option_summary),
                showMapLocation = listOptions[DepartmentStatsPreferences.PREF_SHOW_SUMMARY] ?: true,
                onLocationChange = { saveOption(DepartmentStatsPreferences.PREF_SHOW_SUMMARY, it) },
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
            PageScrollAidsCards(PageScrollPrefs.DEPARTMENT_STATS, shape, border, bubbleColor, useOneUi)

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(onClick = ::resetSettings) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(
                    stringResource(R.string.appstrings_reset_to_default),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsSettingsSheet(
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color,
    highlightBlockId: String? = null
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val shape = oneUiActionButtonShape(useOneUi)
    val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null
    val sheetScroll = rememberSettingsSheetScroll()
    val scrollState = sheetScroll.state
    val sizing = LocalGeoTowerUiStyle.current.sizing

    var selectedFrequencyTech by remember { mutableStateOf<String?>(null) }
    var displayMode by remember { mutableStateOf(StatsPreferences.displayMode(prefs)) }
    var statsOrder by remember { mutableStateOf(StatsPreferences.statsBlockOrder(prefs)) }
    var statsFreqOrder5G by remember { mutableStateOf(StatsPreferences.statsFrequencyOrder(prefs, "5G")) }
    var statsFreqOrder4G by remember { mutableStateOf(StatsPreferences.statsFrequencyOrder(prefs, "4G")) }
    var statsFreqOrder3G by remember { mutableStateOf(StatsPreferences.statsFrequencyOrder(prefs, "3G")) }
    var statsFreqOrder2G by remember { mutableStateOf(StatsPreferences.statsFrequencyOrder(prefs, "2G")) }

    val blockVisibility = remember {
        mutableStateMapOf<String, Boolean>().apply {
            StatsPreferences.defaultStatsBlockOrder.forEach { blockId ->
                put(blockId, StatsPreferences.isStatsBlockVisible(prefs, blockId))
            }
        }
    }
    val frequencyVisibility = remember {
        mutableStateMapOf<String, Boolean>().apply {
            StatsPreferences.defaultTechOrder.forEach { tech ->
                StatsPreferences.defaultFrequencyOrder(tech).forEach { frequencyId ->
                    put("$tech|$frequencyId", StatsPreferences.isStatsFrequencyVisible(prefs, tech, frequencyId))
                }
            }
        }
    }

    fun saveDisplayMode(newMode: StatsDisplayMode) {
        displayMode = newMode
        AppConfig.statsDisplayMode.value = newMode
        prefs.edit().putString(StatsPreferences.PREF_DISPLAY_MODE, newMode.storageKey).apply()
    }

    fun saveStatsOrder(newOrder: List<String>) {
        val normalized = StatsPreferences.normalizeStatsBlockOrder(newOrder)
        statsOrder = normalized
        prefs.edit().putString(StatsPreferences.PREF_STATS_ORDER, normalized.joinToString(",")).apply()
    }

    fun saveStatsBlockVisibility(blockId: String, visible: Boolean) {
        blockVisibility[blockId] = visible
        prefs.edit().putBoolean(StatsPreferences.statsBlockVisiblePrefKey(blockId), visible).apply()
    }

    fun frequencyOrderFor(tech: String): List<String> {
        return when (tech) {
            "5G" -> statsFreqOrder5G
            "4G" -> statsFreqOrder4G
            "3G" -> statsFreqOrder3G
            "2G" -> statsFreqOrder2G
            else -> emptyList()
        }
    }

    fun setFrequencyOrder(tech: String, newOrder: List<String>) {
        when (tech) {
            "5G" -> statsFreqOrder5G = newOrder
            "4G" -> statsFreqOrder4G = newOrder
            "3G" -> statsFreqOrder3G = newOrder
            "2G" -> statsFreqOrder2G = newOrder
        }
    }

    fun saveFrequencyOrder(tech: String, newOrder: List<String>) {
        val normalized = StatsPreferences.normalizeFrequencyOrder(tech, newOrder)
        setFrequencyOrder(tech, normalized)
        prefs.edit().putString(StatsPreferences.statsFrequencyOrderPrefKey(tech), normalized.joinToString(",")).apply()
    }

    fun saveFrequencyVisibility(tech: String, frequencyId: String, visible: Boolean) {
        frequencyVisibility["$tech|$frequencyId"] = visible
        prefs.edit().putBoolean(StatsPreferences.statsFrequencyVisiblePrefKey(tech, frequencyId), visible).apply()
    }

    fun resetFrequencySettings(tech: String) {
        val normalizedTech = StatsPreferences.normalizeTech(tech)
        val defaultOrder = StatsPreferences.defaultFrequencyOrder(normalizedTech)
        setFrequencyOrder(normalizedTech, defaultOrder)
        val editor = prefs.edit()
            .putString(StatsPreferences.statsFrequencyOrderPrefKey(normalizedTech), defaultOrder.joinToString(","))
        defaultOrder.forEach { frequencyId ->
            frequencyVisibility["$normalizedTech|$frequencyId"] = true
            editor.putBoolean(StatsPreferences.statsFrequencyVisiblePrefKey(normalizedTech, frequencyId), true)
        }
        editor.apply()
        PageScrollPrefs.Aid.entries.forEach { aid ->
            PageScrollPrefs.set(
                prefs,
                aid,
                PageScrollPrefs.STATS,
                PageScrollPrefs.defaultEnabled(aid, PageScrollPrefs.STATS)
            )
        }
    }

    fun resetStatsSettings() {
        val editor = prefs.edit()
            .putString(StatsPreferences.PREF_DISPLAY_MODE, StatsDisplayMode.Both.storageKey)
            .putString(StatsPreferences.PREF_STATS_ORDER, StatsPreferences.defaultStatsBlockOrder.joinToString(","))

        displayMode = StatsDisplayMode.Both
        AppConfig.statsDisplayMode.value = StatsDisplayMode.Both
        statsOrder = StatsPreferences.defaultStatsBlockOrder
        StatsPreferences.defaultStatsBlockOrder.forEach { blockId ->
            blockVisibility[blockId] = true
            editor.putBoolean(StatsPreferences.statsBlockVisiblePrefKey(blockId), true)
        }

        StatsPreferences.defaultTechOrder.forEach { tech ->
            val defaultOrder = StatsPreferences.defaultFrequencyOrder(tech)
            setFrequencyOrder(tech, defaultOrder)
            editor.putString(StatsPreferences.statsFrequencyOrderPrefKey(tech), defaultOrder.joinToString(","))
            defaultOrder.forEach { frequencyId ->
                frequencyVisibility["$tech|$frequencyId"] = true
                editor.putBoolean(StatsPreferences.statsFrequencyVisiblePrefKey(tech, frequencyId), true)
            }
        }
        editor.apply()
        PageScrollPrefs.Aid.entries.forEach { aid ->
            PageScrollPrefs.set(
                prefs,
                aid,
                PageScrollPrefs.STATS,
                PageScrollPrefs.defaultEnabled(aid, PageScrollPrefs.STATS)
            )
        }
    }

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        BackHandler {
            if (selectedFrequencyTech != null) {
                selectedFrequencyTech = null
            } else {
                onBack()
            }
        }
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .then(sheetScroll.viewportModifier)
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (selectedFrequencyTech != null) {
                            selectedFrequencyTech = null
                        } else {
                            onBack()
                        }
                    }
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(
                    text = selectedFrequencyTech?.let { "${stringResource(R.string.appstrings_frequencies_title)} $it" }
                        ?: stringResource(R.string.appstrings_stats_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }

            val frequencyTech = selectedFrequencyTech
            if (frequencyTech == null) {
                Text(
                    text = stringResource(R.string.appstrings_stats_display_mode_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(10.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                    StatsDisplayMode.values().forEach { mode ->
                        SettingsRadioItem(statsDisplayModeTitle(mode), displayMode == mode, useOneUi, bubbleColor) {
                            saveDisplayMode(mode)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                Text(stringResource(R.string.appstrings_drag_to_reorder_hint), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = sizing.spacing(16.dp)), textAlign = TextAlign.Center)

                ReorderableBlockList(
                    order = statsOrder,
                    blocks = StatsPreferences.defaultStatsBlockOrder.map { blockId ->
                        ConfigurableBlock(
                            id = blockId,
                            title = { statsSettingsBlockTitle(blockId) },
                            visible = blockVisibility[blockId] ?: true,
                            onVisibilityChange = { saveStatsBlockVisibility(blockId, it) },
                            onSettingsClick = if (blockId in StatsPreferences.defaultTechOrder) {
                                { selectedFrequencyTech = blockId }
                            } else {
                                null
                            }
                        )
                    },
                    onOrderChange = ::saveStatsOrder,
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi,
                    highlightBlockId = highlightBlockId,
                    sheetScroll = sheetScroll
                )

                Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                PageScrollAidsCards(PageScrollPrefs.STATS, shape, border, bubbleColor, useOneUi)

                Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
                TextButton(onClick = ::resetStatsSettings) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(sizing.spacing(8.dp)))
                    Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            } else {
                StatsFrequencySettingsContent(
                    tech = frequencyTech,
                    frequencyOrder = frequencyOrderFor(frequencyTech),
                    frequencyVisibility = frequencyVisibility,
                    useOneUi = useOneUi,
                    onOrderChange = { saveFrequencyOrder(frequencyTech, it) },
                    onVisibilityChange = { frequencyId, visible -> saveFrequencyVisibility(frequencyTech, frequencyId, visible) },
                    onReset = { resetFrequencySettings(frequencyTech) }
                )
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}

@Composable
private fun StatsFrequencySettingsContent(
    tech: String,
    frequencyOrder: List<String>,
    frequencyVisibility: Map<String, Boolean>,
    useOneUi: Boolean,
    onOrderChange: (List<String>) -> Unit,
    onVisibilityChange: (String, Boolean) -> Unit,
    onReset: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Text(
        text = stringResource(R.string.appstrings_drag_to_reorder_hint),
        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = sizing.spacing(16.dp)),
        textAlign = TextAlign.Center
    )

    val freqDragState = rememberReorderableDragState(
        items = frequencyOrder,
        itemHeight = sizing.component(48.dp),
        onOrderChange = onOrderChange
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .reorderableContainer(freqDragState)
                .padding(sizing.spacing(16.dp))
        ) {
            frequencyOrder.forEach { frequencyId ->
                key("$tech-$frequencyId") {
                    ReorderableItemSlot(
                        state = freqDragState,
                        item = frequencyId,
                        shape = RoundedCornerShape(sizing.component(8.dp))
                    ) { isDragged ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isDragged) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                                    RoundedCornerShape(sizing.component(8.dp))
                                )
                                .padding(vertical = sizing.spacing(4.dp), horizontal = sizing.spacing(4.dp))
                        ) {
                            Icon(
                                Icons.Default.DragHandle,
                                contentDescription = null,
                                modifier = Modifier.size(sizing.component(20.dp)),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Text(
                                text = StatsPreferences.frequencyLabel(frequencyId),
                                modifier = Modifier.weight(1f).padding(start = sizing.spacing(12.dp)),
                                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                                fontWeight = if (isDragged) FontWeight.Bold else FontWeight.Normal
                            )
                            fr.geotower.ui.components.GeoTowerSwitch(
                                checked = frequencyVisibility["$tech|$frequencyId"] ?: true,
                                onCheckedChange = { onVisibilityChange(frequencyId, it) },
                                modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                                useOneUi = useOneUi,
                                checkedColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
    TextButton(onClick = onReset) {
        Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(sizing.spacing(8.dp)))
        Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteFreqFiltersSheet(
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    isCanadaSite: Boolean = fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value == fr.geotower.data.db.DatabaseCountry.CA,
    allowCountrySwitch: Boolean = false
) {
    var selectedCanada by remember(isCanadaSite) { mutableStateOf(isCanadaSite) }
    val effectiveIsCanada = if (allowCountrySwitch) selectedCanada else isCanadaSite
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    val switchColor = MaterialTheme.colorScheme.primary
    val useOneUi = AppConfig.useOneUiDesign
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val technoDragState = rememberReorderableDragState(
        items = AppConfig.siteTechnoOrder.value,
        itemHeight = sizing.component(80.dp),
        onOrderChange = { newOrder ->
            AppConfig.siteTechnoOrder.value = newOrder
            prefs.edit().putString("site_techno_order", newOrder.joinToString(",")).apply()
        }
    )
    val emptyFreqOrderState = remember { mutableStateOf(emptyList<String>()) }
    var showTechOrderSheet by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    val txtMinOneTechno = stringResource(R.string.appstrings_min_one_techno_warning)
    val txtMinOneFreq = stringResource(R.string.appstrings_min_one_freq_warning)

    fun saveBool(key: String, state: MutableState<Boolean>, value: Boolean) {
        state.value = value
        prefs.edit().putBoolean(key, value).apply()
    }

    fun getActiveMobileTechnosCount(): Int {
        return listOf(
            AppConfig.siteShowTechno5G.value,
            AppConfig.siteShowTechno4G.value,
            AppConfig.siteShowTechno3G.value,
            AppConfig.siteShowTechno2G.value
        ).count { it }
    }
    fun getTotalActiveFrequenciesCount(): Int {
        return if (effectiveIsCanada) {
            listOf(
                AppConfig.siteF5G_26000.value, AppConfig.siteF5G_3800.value, AppConfig.siteF5G_3500.value,
                AppConfig.siteF5G_2600.value, AppConfig.siteF5G_2100.value, AppConfig.siteF5G_2000.value,
                AppConfig.siteF5G_1900.value, AppConfig.siteF5G_850.value, AppConfig.siteF5G_700.value, AppConfig.siteF5G_600.value,
                AppConfig.siteF4G_3500.value, AppConfig.siteF4G_2600.value, AppConfig.siteF4G_2300.value,
                AppConfig.siteF4G_2100.value, AppConfig.siteF4G_1800.value, AppConfig.siteF4G_800.value,
                AppConfig.siteF4G_700.value, AppConfig.siteF4G_600.value,
                AppConfig.siteF3G_2100.value, AppConfig.siteF3G_1900.value, AppConfig.siteF3G_900.value,
                AppConfig.siteF2G_1800.value, AppConfig.siteF2G_900.value
            ).count { it }
        } else {
            listOf(
                AppConfig.siteF5G_4200.value, AppConfig.siteF5G_3500.value, AppConfig.siteF5G_2100.value, AppConfig.siteF5G_1400.value, AppConfig.siteF5G_700.value,
                AppConfig.siteF4G_2600.value, AppConfig.siteF4G_2100.value, AppConfig.siteF4G_1800.value,
                AppConfig.siteF4G_900.value, AppConfig.siteF4G_800.value, AppConfig.siteF4G_700.value,
                AppConfig.siteF3G_2100.value, AppConfig.siteF3G_900.value,
                AppConfig.siteF2G_1800.value, AppConfig.siteF2G_900.value
            ).count { it }
        }
    }

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        val sizing = LocalGeoTowerUiSizing.current
        BackHandler(onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(horizontal = sizing.spacing(24.dp))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(16.dp), top = sizing.spacing(8.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
                Text(
                    text = stringResource(R.string.appstrings_site_freq_filters_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }

            if (allowCountrySwitch) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = sizing.spacing(12.dp)),
                    horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                ) {
                    FilterChip(
                        selected = !selectedCanada,
                        onClick = { selectedCanada = false },
                        label = { Text(stringResource(R.string.appstrings_frequency_reference_france_tab), maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedCanada,
                        onClick = { selectedCanada = true },
                        label = { Text(stringResource(R.string.country_name_ca), maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ✅ NOUVEAU : BOUTON AFFICHAGE EN GRILLE (uniquement hors Canada, où le tableau est unique)
            if (!effectiveIsCanada) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(sizing.component(20.dp)))
                        Spacer(Modifier.width(sizing.spacing(12.dp)))
                        Text(
                            text = stringResource(R.string.appstrings_freq_grid_display_option),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            fontSize = sizing.text(16.sp)
                        )

                        val onGridChange = { newValue: Boolean ->
                            saveBool("site_freq_grid_display", AppConfig.siteFreqGridDisplay, newValue)
                        }

                        fr.geotower.ui.components.GeoTowerSwitch(
                            checked = AppConfig.siteFreqGridDisplay.value,
                            onCheckedChange = onGridChange,
                            useOneUi = useOneUi,
                            checkedColor = switchColor
                        )
                    }
                }
            }

            // Sélecteur Ordre des technologies & fréquences
            Card(
                onClick = { showTechOrderSheet = true },
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(16.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(sizing.component(20.dp)))
                    Spacer(Modifier.width(sizing.spacing(12.dp)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_tech_order_title),
                            fontWeight = FontWeight.Bold,
                            fontSize = sizing.text(16.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val currentDetailOrder = AppConfig.resolveOrderForScreen(fr.geotower.utils.ScreenPageTarget.SITE_DETAIL)
                        val orderText = if (currentDetailOrder == fr.geotower.utils.TechFrequencyOrder.DESCENDING) "5G → 2G" else "2G → 5G"
                        Text(
                            text = "${stringResource(R.string.settings_tech_order_desc)} ($orderText)",
                            style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            val fallbackHeaderHeightPx = with(LocalDensity.current) { sizing.component(72.dp).toPx() }
            val technoCardPaddingPx = with(LocalDensity.current) { sizing.spacing(16.dp).toPx() }
            val technoHeaderHeights = remember { mutableStateMapOf<String, Float>() }
            Column(
                modifier = Modifier.reorderableContainer(technoDragState) { technoId, localPoint ->
                    val maxBottom = technoHeaderHeights[technoId] ?: fallbackHeaderHeightPx
                    localPoint.y in 0f..maxBottom
                },
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
            ) {
            AppConfig.siteTechnoOrder.value.forEach { technoId ->
                if (effectiveIsCanada && technoId == "FH") return@forEach
                key(technoId) {
                    val technoData = when (technoId) {
                        "5G" -> Triple("5G (NR)", AppConfig.siteShowTechno5G, "site_show_techno_5g") to (
                            if (effectiveIsCanada) {
                                listOf(
                                    "26000" to AppConfig.siteF5G_26000,
                                    "3800" to AppConfig.siteF5G_3800,
                                    "3500" to AppConfig.siteF5G_3500,
                                    "2600" to AppConfig.siteF5G_2600,
                                    "2100" to AppConfig.siteF5G_2100,
                                    "2000" to AppConfig.siteF5G_2000,
                                    "1900" to AppConfig.siteF5G_1900,
                                    "850" to AppConfig.siteF5G_850,
                                    "700" to AppConfig.siteF5G_700,
                                    "600" to AppConfig.siteF5G_600
                                )
                            } else {
                                listOf("26000" to AppConfig.siteF5G_26000, "4200" to AppConfig.siteF5G_4200, "3500" to AppConfig.siteF5G_3500, "2100" to AppConfig.siteF5G_2100, "1400" to AppConfig.siteF5G_1400, "700" to AppConfig.siteF5G_700)
                            } to AppConfig.siteFreqOrder5G
                        )
                        "4G" -> Triple("4G (LTE)", AppConfig.siteShowTechno4G, "site_show_techno_4g") to (
                            if (effectiveIsCanada) {
                                listOf(
                                    "3500" to AppConfig.siteF4G_3500,
                                    "2600" to AppConfig.siteF4G_2600,
                                    "2300" to AppConfig.siteF4G_2300,
                                    "2100" to AppConfig.siteF4G_2100,
                                    "1900" to AppConfig.siteF4G_1800,
                                    "850" to AppConfig.siteF4G_800,
                                    "700" to AppConfig.siteF4G_700,
                                    "600" to AppConfig.siteF4G_600
                                )
                            } else {
                                listOf("2600" to AppConfig.siteF4G_2600, "2100" to AppConfig.siteF4G_2100, "1800" to AppConfig.siteF4G_1800, "900" to AppConfig.siteF4G_900, "800" to AppConfig.siteF4G_800, "700" to AppConfig.siteF4G_700)
                            } to AppConfig.siteFreqOrder4G
                        )
                        "3G" -> Triple("3G (UMTS)", AppConfig.siteShowTechno3G, "site_show_techno_3g") to (
                            if (effectiveIsCanada) {
                                listOf(
                                    "2100" to AppConfig.siteF3G_2100,
                                    "1900" to AppConfig.siteF3G_1900,
                                    "850" to AppConfig.siteF3G_900
                                )
                            } else {
                                listOf("2100" to AppConfig.siteF3G_2100, "900" to AppConfig.siteF3G_900)
                            } to AppConfig.siteFreqOrder3G
                        )
                        "2G" -> Triple("2G (GSM)", AppConfig.siteShowTechno2G, "site_show_techno_2g") to (
                            if (effectiveIsCanada) {
                                listOf(
                                    "1900" to AppConfig.siteF2G_1800,
                                    "850" to AppConfig.siteF2G_900
                                )
                            } else {
                                listOf("1800" to AppConfig.siteF2G_1800, "900" to AppConfig.siteF2G_900)
                            } to AppConfig.siteFreqOrder2G
                        )
                        else -> Triple("FH", AppConfig.siteShowTechnoFH, "site_show_techno_fh") to (emptyList<Pair<String, MutableState<Boolean>>>() to emptyFreqOrderState)
                    }

                    @Suppress("UNCHECKED_CAST")
                    val title = technoData.first.first
                    @Suppress("UNCHECKED_CAST")
                    val technoState = technoData.first.second
                    @Suppress("UNCHECKED_CAST")
                    val technoKey = technoData.first.third
                    @Suppress("UNCHECKED_CAST")
                    val freqList = technoData.second.first
                    @Suppress("UNCHECKED_CAST")
                    val freqOrder = technoData.second.second

                    val headerHeightPx = with(LocalDensity.current) { sizing.component(72.dp).toPx() }
                    ReorderableItemSlot(
                        state = technoDragState,
                        item = technoId,
                        shape = CardDefaults.shape
                    ) { isTechnoDragged ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = CardDefaults.shape,
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = if (isTechnoDragged) sizing.component(8.dp) else 0.dp
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isTechnoDragged) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            }
                        )
                    ) {
                        Column(modifier = Modifier.padding(sizing.spacing(16.dp))) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        technoHeaderHeights[technoId] = technoCardPaddingPx + coords.size.height
                                    }
                            ) {
                                Icon(Icons.Default.DragHandle, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(sizing.spacing(8.dp)))
                                Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), fontSize = sizing.text(16.sp))
                                val onTechnoChange = { newValue: Boolean ->
                                    if (!newValue) {
                                        val remainingFreqs = getTotalActiveFrequenciesCount() - freqList.count { it.second.value }
                                        if (technoId != "FH" && getActiveMobileTechnosCount() <= 1) {
                                            android.widget.Toast.makeText(context, txtMinOneTechno, android.widget.Toast.LENGTH_SHORT).show()
                                        } else if (technoId != "FH" && remainingFreqs < 1) {
                                            android.widget.Toast.makeText(context, txtMinOneFreq, android.widget.Toast.LENGTH_SHORT).show()
                                        } else {
                                            saveBool(technoKey, technoState, false)
                                            freqList.forEach { saveBool("site_f${technoId.lowercase()}_${it.first}", it.second, false) }
                                        }
                                    } else {
                                        saveBool(technoKey, technoState, true)
                                        freqList.forEach { saveBool("site_f${technoId.lowercase()}_${it.first}", it.second, true) }
                                    }
                                }
                                fr.geotower.ui.components.GeoTowerSwitch(
                                    checked = technoState.value,
                                    onCheckedChange = onTechnoChange,
                                    useOneUi = useOneUi,
                                    checkedColor = switchColor
                                )
                            }
                            AnimatedVisibility(visible = technoState.value && freqList.isNotEmpty()) {
                                Column(modifier = Modifier.padding(top = sizing.spacing(8.dp))) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                    val displayedFreqOrder = remember(freqOrder.value, freqList) {
                                        val allowed = freqList.map { it.first }.toSet()
                                        val ordered = freqOrder.value.filter { it in allowed }
                                        val missing = freqList.map { it.first }.filterNot { it in ordered }
                                        ordered + missing
                                    }
                                    val freqDragState = rememberReorderableDragState(
                                        items = displayedFreqOrder,
                                        itemHeight = sizing.component(48.dp),
                                        onOrderChange = { newOrder ->
                                            freqOrder.value = newOrder
                                            prefs.edit().putString("site_freq_${technoId.lowercase()}_order", newOrder.joinToString(",")).apply()
                                        }
                                    )
                                    Column(modifier = Modifier.reorderableContainer(freqDragState)) {
                                    displayedFreqOrder.forEach { freqLabel ->
                                        key(freqLabel) {
                                            val freqStatePair = freqList.find { it.first == freqLabel }
                                            if (freqStatePair != null) {
                                                val freqState = freqStatePair.second
                                                val mappedKeySuffix = when {
                                                    effectiveIsCanada && technoId == "4G" && freqLabel == "1900" -> "1800"
                                                    effectiveIsCanada && technoId == "4G" && freqLabel == "850" -> "800"
                                                    effectiveIsCanada && technoId == "3G" && freqLabel == "850" -> "900"
                                                    effectiveIsCanada && technoId == "2G" && freqLabel == "1900" -> "1800"
                                                    effectiveIsCanada && technoId == "2G" && freqLabel == "850" -> "900"
                                                    else -> freqLabel
                                                }
                                                val freqPrefKey = "site_f${technoId.lowercase()}_${mappedKeySuffix}"
                                                ReorderableItemSlot(
                                                    state = freqDragState,
                                                    item = freqLabel,
                                                    shape = RoundedCornerShape(sizing.component(8.dp))
                                                ) { isFreqDragged ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.fillMaxWidth()
                                                        .background(if (isFreqDragged) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent, RoundedCornerShape(sizing.component(8.dp)))
                                                        .padding(vertical = sizing.spacing(4.dp), horizontal = sizing.spacing(4.dp))
                                                ) {
                                                    Icon(Icons.Default.DragHandle, null, modifier = Modifier.size(sizing.component(20.dp)), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.7f))
                                                    val displayFreqLabel = if (effectiveIsCanada) {
                                                        when (freqLabel) {
                                                            "26000" -> "26/28/38 GHz"
                                                            "2600" -> "2600 MHz (BRS)"
                                                            "2300" -> "2300 MHz (WCS)"
                                                            "2100" -> "2100 MHz (AWS)"
                                                            "2000" -> "2000 MHz (AWS-4)"
                                                            "1900" -> "1900 MHz (PCS)"
                                                            else -> "$freqLabel MHz"
                                                        }
                                                    } else {
                                                        freqLabel.toIntOrNull()?.let(::radioFrequencyLabel) ?: "$freqLabel MHz"
                                                    }
                                                    Text(displayFreqLabel, modifier = Modifier.weight(1f).padding(start = sizing.spacing(12.dp)), style = sizing.textStyle(MaterialTheme.typography.bodyMedium), fontWeight = if(isFreqDragged) FontWeight.Bold else FontWeight.Normal)
                                                    val onFreqChange = { newValue: Boolean ->
                                                        if (!newValue && getTotalActiveFrequenciesCount() <= 1) {
                                                            android.widget.Toast.makeText(context, txtMinOneFreq, android.widget.Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            saveBool(freqPrefKey, freqState, newValue)
                                                            if (!newValue && freqList.count { it.second.value } == 0) saveBool(technoKey, technoState, false)
                                                            else if (newValue && !technoState.value) saveBool(technoKey, technoState, true)
                                                        }
                                                    }
                                                    fr.geotower.ui.components.GeoTowerSwitch(
                                                        checked = freqState.value,
                                                        onCheckedChange = onFreqChange,
                                                        modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                                                        useOneUi = useOneUi,
                                                        checkedColor = switchColor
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
                    }
                    }
                }
            }
            }

            // Spectre : les plages de fréquences (« 708-718 MHz »), colonne du tableau des
            // antennes en grille et lignes de la fiche. Indépendant de la largeur de bande.
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.appstrings_spectrum_title), fontWeight = FontWeight.Bold, fontSize = sizing.text(16.sp), modifier = Modifier.weight(1f))
                    val onSpectrumRangesChange = { newValue: Boolean ->
                        saveBool("site_show_spectrum_ranges", AppConfig.siteShowSpectrumRanges, newValue)
                    }
                    fr.geotower.ui.components.GeoTowerSwitch(
                        checked = AppConfig.siteShowSpectrumRanges.value,
                        onCheckedChange = onSpectrumRangesChange,
                        useOneUi = useOneUi,
                        checkedColor = switchColor
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(sizing.spacing(16.dp))) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.appstrings_bandwidth_title), fontWeight = FontWeight.Bold, fontSize = sizing.text(16.sp), modifier = Modifier.weight(1f))
                        val onSpectrumChange = { newValue: Boolean ->
                            saveBool("site_show_spectrum", AppConfig.siteShowBandwidth, newValue)
                            saveBool("site_show_spectrum_band", AppConfig.siteShowBandwidthPerRange, newValue)
                            saveBool("site_show_spectrum_total", AppConfig.siteShowBandwidthTotal, newValue)
                        }
                        fr.geotower.ui.components.GeoTowerSwitch(
                            checked = AppConfig.siteShowBandwidth.value,
                            onCheckedChange = onSpectrumChange,
                            useOneUi = useOneUi,
                            checkedColor = switchColor
                        )
                    }
                    AnimatedVisibility(visible = AppConfig.siteShowBandwidth.value) {
                        Column {
                            HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.appstrings_bandwidth_by_range), modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyMedium))
                                val onBandChange = { newValue: Boolean ->
                                    saveBool("site_show_spectrum_band", AppConfig.siteShowBandwidthPerRange, newValue)
                                    if (!newValue && !AppConfig.siteShowBandwidthTotal.value) saveBool("site_show_spectrum", AppConfig.siteShowBandwidth, false)
                                    else if (newValue && !AppConfig.siteShowBandwidth.value) saveBool("site_show_spectrum", AppConfig.siteShowBandwidth, true)
                                }
                                fr.geotower.ui.components.GeoTowerSwitch(
                                    checked = AppConfig.siteShowBandwidthPerRange.value,
                                    onCheckedChange = onBandChange,
                                    modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                                    useOneUi = useOneUi,
                                    checkedColor = switchColor
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.appstrings_bandwidth_total), modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyMedium))
                                val onTotalChange = { newValue: Boolean ->
                                    saveBool("site_show_spectrum_total", AppConfig.siteShowBandwidthTotal, newValue)
                                    if (!newValue && !AppConfig.siteShowBandwidthPerRange.value) saveBool("site_show_spectrum", AppConfig.siteShowBandwidth, false)
                                    else if (newValue && !AppConfig.siteShowBandwidth.value) saveBool("site_show_spectrum", AppConfig.siteShowBandwidth, true)
                                }
                                fr.geotower.ui.components.GeoTowerSwitch(
                                    checked = AppConfig.siteShowBandwidthTotal.value,
                                    onCheckedChange = onTotalChange,
                                    modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                                    useOneUi = useOneUi,
                                    checkedColor = switchColor
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(
                onClick = {
                    val defaultTechnos = TechFrequencyOrderHelper.technologiesOrder(TechFrequencyOrder.DESCENDING)
                    val default5G = TechFrequencyOrderHelper.frequenciesOrder5G(TechFrequencyOrder.DESCENDING)
                    val default4G = TechFrequencyOrderHelper.frequenciesOrder4G(TechFrequencyOrder.DESCENDING)
                    val default3G = TechFrequencyOrderHelper.frequenciesOrder3G(TechFrequencyOrder.DESCENDING)
                    val default2G = TechFrequencyOrderHelper.frequenciesOrder2G(TechFrequencyOrder.DESCENDING)
                    AppConfig.siteTechnoOrder.value = defaultTechnos
                    AppConfig.siteFreqOrder5G.value = default5G
                    AppConfig.siteFreqOrder4G.value = default4G
                    AppConfig.siteFreqOrder3G.value = default3G
                    AppConfig.siteFreqOrder2G.value = default2G
                    prefs.edit()
                        .putString("site_techno_order", defaultTechnos.joinToString(","))
                        .putString("site_freq_5g_order", default5G.joinToString(","))
                        .putString("site_freq_4g_order", default4G.joinToString(","))
                        .putString("site_freq_3g_order", default3G.joinToString(","))
                        .putString("site_freq_2g_order", default2G.joinToString(","))
                        .apply()
                    saveBool("site_show_techno_5g", AppConfig.siteShowTechno5G, true)
                    saveBool("site_show_techno_4g", AppConfig.siteShowTechno4G, true)
                    saveBool("site_show_techno_3g", AppConfig.siteShowTechno3G, true)
                    saveBool("site_show_techno_2g", AppConfig.siteShowTechno2G, true)
                    saveBool("site_show_techno_fh", AppConfig.siteShowTechnoFH, true)
                    saveBool("site_f5g_3500", AppConfig.siteF5G_3500, true)
                    saveBool("site_f5g_3800", AppConfig.siteF5G_3800, true)
                    saveBool("site_f5g_4200", AppConfig.siteF5G_4200, true)
                    saveBool("site_f5g_2600", AppConfig.siteF5G_2600, true)
                    saveBool("site_f5g_2100", AppConfig.siteF5G_2100, true)
                    saveBool("site_f5g_2000", AppConfig.siteF5G_2000, true)
                    saveBool("site_f5g_1900", AppConfig.siteF5G_1900, true)
                    saveBool("site_f5g_1400", AppConfig.siteF5G_1400, true)
                    saveBool("site_f5g_850", AppConfig.siteF5G_850, true)
                    saveBool("site_f5g_700", AppConfig.siteF5G_700, true)
                    saveBool("site_f5g_600", AppConfig.siteF5G_600, true)
                    saveBool("site_f5g_26000", AppConfig.siteF5G_26000, true)
                    saveBool("site_f4g_3500", AppConfig.siteF4G_3500, true)
                    saveBool("site_f4g_2600", AppConfig.siteF4G_2600, true)
                    saveBool("site_f4g_2300", AppConfig.siteF4G_2300, true)
                    saveBool("site_f4g_2100", AppConfig.siteF4G_2100, true)
                    saveBool("site_f4g_1800", AppConfig.siteF4G_1800, true)
                    saveBool("site_f4g_900", AppConfig.siteF4G_900, true)
                    saveBool("site_f4g_800", AppConfig.siteF4G_800, true)
                    saveBool("site_f4g_700", AppConfig.siteF4G_700, true)
                    saveBool("site_f4g_600", AppConfig.siteF4G_600, true)
                    saveBool("site_f3g_2100", AppConfig.siteF3G_2100, true)
                    saveBool("site_f3g_1900", AppConfig.siteF3G_1900, true)
                    saveBool("site_f3g_900", AppConfig.siteF3G_900, true)
                    saveBool("site_f2g_1800", AppConfig.siteF2G_1800, true)
                    saveBool("site_f2g_900", AppConfig.siteF2G_900, true)
                    saveBool("site_show_spectrum", AppConfig.siteShowBandwidth, true)
                    saveBool("site_show_spectrum_band", AppConfig.siteShowBandwidthPerRange, true)
                    saveBool("site_show_spectrum_total", AppConfig.siteShowBandwidthTotal, true)
                    saveBool("site_show_spectrum_ranges", AppConfig.siteShowSpectrumRanges, true)
                    saveBool("site_freq_grid_display", AppConfig.siteFreqGridDisplay, true)
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }

        if (showTechOrderSheet) {
            TechOrderSettingsSheet(onDismiss = { showTechOrderSheet = false })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportOperatorsSettingsSheet(
    showOperators: Boolean,
    onOperatorsChange: (Boolean) -> Unit,
    showMobileOperators: Boolean,
    onMobileOperatorsChange: (Boolean) -> Unit,
    showNonMobileOperators: Boolean,
    onNonMobileOperatorsChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val switchColor = MaterialTheme.colorScheme.primary
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardColor = if (useOneUi) bubbleColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        BackHandler(onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = sizing.spacing(32.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(16.dp), top = sizing.spacing(8.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
                Text(
                    text = stringResource(R.string.appstrings_support_operators_settings_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardColor)
            ) {
                Column(modifier = Modifier.padding(sizing.spacing(16.dp))) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.appstrings_support_operators_option),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            fontSize = sizing.text(16.sp)
                        )
                        fr.geotower.ui.components.GeoTowerSwitch(
                            checked = showOperators,
                            onCheckedChange = onOperatorsChange,
                            useOneUi = useOneUi,
                            checkedColor = switchColor
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(visible = showOperators) {
                        Column {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = sizing.spacing(12.dp)),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.appstrings_support_operators_mobile_option),
                                    modifier = Modifier.weight(1f),
                                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium)
                                )
                                fr.geotower.ui.components.GeoTowerSwitch(
                                    checked = showMobileOperators,
                                    onCheckedChange = onMobileOperatorsChange,
                                    modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                                    useOneUi = useOneUi,
                                    checkedColor = switchColor
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.appstrings_support_operators_non_mobile_option),
                                    modifier = Modifier.weight(1f),
                                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium)
                                )
                                fr.geotower.ui.components.GeoTowerSwitch(
                                    checked = showNonMobileOperators,
                                    onCheckedChange = onNonMobileOperatorsChange,
                                    modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                                    useOneUi = useOneUi,
                                    checkedColor = switchColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SitePhotosSettingsSheet(
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    photosVisible: Boolean,
    onPhotosVisibilityChange: (Boolean) -> Unit,
    onOpenCommunityDataSettings: () -> Unit
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    val switchColor = MaterialTheme.colorScheme.primary
    val useOneUi = AppConfig.useOneUiDesign
    val scrollState = rememberScrollState()
    val featureFlags by RemoteFeatureFlags.config
    val sizing = LocalGeoTowerUiStyle.current.sizing
    var hideDuplicatePhotos by remember {
        mutableStateOf(CommunityDataPreferences.hideDuplicatePhotos(prefs))
    }

    fun saveBool(key: String, state: androidx.compose.runtime.MutableState<Boolean>, value: Boolean) {
        state.value = value
        prefs.edit().putBoolean(key, value).apply()
    }

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        BackHandler(onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(horizontal = sizing.spacing(24.dp))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(16.dp), top = sizing.spacing(8.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
                Text(
                    text = stringResource(R.string.appstrings_site_photos_settings_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }

            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(sizing.spacing(16.dp))) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.appstrings_site_photos_and_schemes_option), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), fontSize = sizing.text(16.sp))
                        val onMasterChange = { newValue: Boolean ->
                            onPhotosVisibilityChange(newValue)
                        }
                        fr.geotower.ui.components.GeoTowerSwitch(
                            checked = photosVisible,
                            onCheckedChange = onMasterChange,
                            useOneUi = useOneUi,
                            checkedColor = switchColor
                        )
                    }
                    
                    androidx.compose.animation.AnimatedVisibility(visible = photosVisible) {
                        Column {
                            HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(12.dp)), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            
                            // Schematics
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.appstrings_show_schemes_label), modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyMedium))
                                fr.geotower.ui.components.GeoTowerSwitch(
                                    checked = AppConfig.siteShowSchemes.value,
                                    onCheckedChange = { saveBool("site_show_schemes", AppConfig.siteShowSchemes, it) },
                                    modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                                    useOneUi = useOneUi,
                                    checkedColor = switchColor
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.appstrings_show_exif_label), modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyMedium))
                                fr.geotower.ui.components.GeoTowerSwitch(
                                    checked = AppConfig.siteShowPhotoExif.value,
                                    onCheckedChange = { saveBool("site_show_photo_exif", AppConfig.siteShowPhotoExif, it) },
                                    modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                                    useOneUi = useOneUi,
                                    checkedColor = switchColor
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.appstrings_photo_carousel_infinite_loop_label), modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyMedium))
                                fr.geotower.ui.components.GeoTowerSwitch(
                                    checked = AppConfig.photoCarouselInfiniteLoop.value,
                                    onCheckedChange = { saveBool(AppConfig.PREF_PHOTO_CAROUSEL_INFINITE_LOOP, AppConfig.photoCarouselInfiniteLoop, it) },
                                    modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                                    useOneUi = useOneUi,
                                    checkedColor = switchColor
                                )
                            }
                            Text(
                                text = stringResource(R.string.appstrings_photo_carousel_infinite_loop_desc),
                                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = sizing.spacing(2.dp), bottom = sizing.spacing(4.dp))
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.appstrings_community_data_hide_duplicate_photos),
                                    modifier = Modifier.weight(1f),
                                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium)
                                )
                                fr.geotower.ui.components.GeoTowerSwitch(
                                    checked = hideDuplicatePhotos,
                                    onCheckedChange = {
                                        hideDuplicatePhotos = it
                                        CommunityDataPreferences.setHideDuplicatePhotos(prefs, it)
                                    },
                                    modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                                    useOneUi = useOneUi,
                                    checkedColor = switchColor
                                )
                            }
                            Text(
                                text = stringResource(R.string.appstrings_community_data_hide_duplicate_photos_note),
                                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = sizing.spacing(2.dp))
                            )
                        }
                    }
                }
            }

            if (featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.COMMUNITY_DATA_SETTINGS)) {
                Card(
                    onClick = onOpenCommunityDataSettings,
                    modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.appstrings_photo_sources_settings_title),
                                fontWeight = FontWeight.Bold,
                                fontSize = sizing.text(16.sp)
                            )
                            Text(
                                text = stringResource(R.string.appstrings_photo_sources_settings_desc),
                                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = sizing.spacing(4.dp))
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = sizing.spacing(12.dp)).size(sizing.component(28.dp))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(
                onClick = {
                    onPhotosVisibilityChange(true)
                    saveBool("site_show_schemes", AppConfig.siteShowSchemes, true)
                    saveBool("site_show_photo_exif", AppConfig.siteShowPhotoExif, true)
                    saveBool(AppConfig.PREF_PHOTO_CAROUSEL_INFINITE_LOOP, AppConfig.photoCarouselInfiniteLoop, true)
                    hideDuplicatePhotos = true
                    CommunityDataPreferences.setHideDuplicatePhotos(prefs, true)
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}
