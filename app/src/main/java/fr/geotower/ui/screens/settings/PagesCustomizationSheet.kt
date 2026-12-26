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
import fr.geotower.utils.ThroughputDisplayText
import fr.geotower.utils.radioFrequencyLabel

object SiteSpeedtestsPagePreferences {
    const val FILTER_MAJOR_ENB = "page_speedtests_filter_major_enb"
    const val INCLUDE_MISSING_ENB = "page_speedtests_include_missing_enb"
    const val SHOW_COUNT = "page_speedtests_show_count"
    const val SHOW_RADIO = "page_speedtests_show_radio"
    const val SHOW_NETWORK = "page_speedtests_show_network"
    const val SHOW_COORDINATES = "page_speedtests_show_coordinates"
    const val BEST_METRIC = "page_speedtests_best_metric"
    const val SORT_METRIC = "page_speedtests_sort_metric"
    const val SORT_DESCENDING = "page_speedtests_sort_descending"

    const val SORT_AVERAGE = "average"
    const val SORT_MAX = "max"
    const val SORT_DOWNLOAD = "download"

    const val DEFAULT_FILTER_MAJOR_ENB = true
    const val DEFAULT_INCLUDE_MISSING_ENB = true
    const val DEFAULT_SHOW_COUNT = true
    const val DEFAULT_SHOW_RADIO = true
    const val DEFAULT_SHOW_NETWORK = true
    const val DEFAULT_SHOW_COORDINATES = true
    const val DEFAULT_BEST_METRIC = SORT_AVERAGE
    const val DEFAULT_SORT_METRIC = SORT_AVERAGE
    const val DEFAULT_SORT_DESCENDING = true

    fun putDefaults(editor: SharedPreferences.Editor): SharedPreferences.Editor {
        return editor
            .putBoolean(FILTER_MAJOR_ENB, DEFAULT_FILTER_MAJOR_ENB)
            .putBoolean(INCLUDE_MISSING_ENB, DEFAULT_INCLUDE_MISSING_ENB)
            .putBoolean(SHOW_COUNT, DEFAULT_SHOW_COUNT)
            .putBoolean(SHOW_RADIO, DEFAULT_SHOW_RADIO)
            .putBoolean(SHOW_NETWORK, DEFAULT_SHOW_NETWORK)
            .putBoolean(SHOW_COORDINATES, DEFAULT_SHOW_COORDINATES)
            .putString(BEST_METRIC, DEFAULT_BEST_METRIC)
            .putString(SORT_METRIC, DEFAULT_SORT_METRIC)
            .putBoolean(SORT_DESCENDING, DEFAULT_SORT_DESCENDING)
    }

    fun reset(prefs: SharedPreferences) {
        putDefaults(prefs.edit()).apply()
    }

    fun normalizeSortMetric(metric: String?): String {
        return when (metric) {
            SORT_MAX -> SORT_MAX
            SORT_DOWNLOAD -> SORT_DOWNLOAD
            else -> SORT_AVERAGE
        }
    }
}

/** Options d'affichage propres au référentiel des bandes de fréquences. */
object FrequencyReferencePagePreferences {
    const val SORT_ORDER = "page_frequency_reference_sort_order"
    const val SORT_SPECTRUM = "spectrum"
    const val SORT_BAND = "band"
    const val DEFAULT_SORT_ORDER = SORT_SPECTRUM

    const val TECHNOLOGY_ORDER = "page_frequency_reference_technology_order"
    const val TECHNOLOGY_2G_VISIBLE = "page_frequency_reference_2g_visible"
    const val TECHNOLOGY_3G_VISIBLE = "page_frequency_reference_3g_visible"
    const val TECHNOLOGY_4G_VISIBLE = "page_frequency_reference_4g_visible"
    const val TECHNOLOGY_5G_VISIBLE = "page_frequency_reference_5g_visible"
    val DEFAULT_TECHNOLOGY_ORDER = listOf("2G", "3G", "4G", "5G")
    val TECHNOLOGY_IDS = DEFAULT_TECHNOLOGY_ORDER

    fun normalizeSortOrder(value: String?): String = when (value) {
        SORT_BAND -> SORT_BAND
        else -> SORT_SPECTRUM
    }

    fun read(prefs: SharedPreferences): String =
        normalizeSortOrder(prefs.getString(SORT_ORDER, DEFAULT_SORT_ORDER))

    fun write(prefs: SharedPreferences, value: String) {
        prefs.edit().putString(SORT_ORDER, normalizeSortOrder(value)).apply()
    }

    fun reset(prefs: SharedPreferences) {
        prefs.edit()
            .putString(SORT_ORDER, DEFAULT_SORT_ORDER)
            .putString(TECHNOLOGY_ORDER, DEFAULT_TECHNOLOGY_ORDER.joinToString(","))
            .putBoolean(TECHNOLOGY_2G_VISIBLE, true)
            .putBoolean(TECHNOLOGY_3G_VISIBLE, true)
            .putBoolean(TECHNOLOGY_4G_VISIBLE, true)
            .putBoolean(TECHNOLOGY_5G_VISIBLE, true)
            .apply()
    }

    fun normalizeTechnologyOrder(values: List<String>): List<String> {
        val normalized = values
            .map { it.trim().uppercase() }
            .filter { it in TECHNOLOGY_IDS }
            .distinct()
        return normalized + TECHNOLOGY_IDS.filterNot { it in normalized }
    }

    fun readTechnologyOrder(prefs: SharedPreferences): List<String> {
        val stored = prefs.getString(TECHNOLOGY_ORDER, null)
            ?.split(",")
            ?: DEFAULT_TECHNOLOGY_ORDER
        return normalizeTechnologyOrder(stored)
    }

    fun writeTechnologyOrder(prefs: SharedPreferences, value: List<String>) {
        prefs.edit()
            .putString(TECHNOLOGY_ORDER, normalizeTechnologyOrder(value).joinToString(","))
            .apply()
    }

    fun technologyVisibilityKey(technologyId: String): String? = when (technologyId.uppercase()) {
        "2G" -> TECHNOLOGY_2G_VISIBLE
        "3G" -> TECHNOLOGY_3G_VISIBLE
        "4G" -> TECHNOLOGY_4G_VISIBLE
        "5G" -> TECHNOLOGY_5G_VISIBLE
        else -> null
    }

    fun readVisibleTechnologies(prefs: SharedPreferences): Set<String> =
        TECHNOLOGY_IDS.filter { technologyId ->
            prefs.getBoolean(requireNotNull(technologyVisibilityKey(technologyId)), true)
        }.toSet()

    fun writeTechnologyVisibility(prefs: SharedPreferences, technologyId: String, visible: Boolean) {
        technologyVisibilityKey(technologyId)?.let { key ->
            prefs.edit().putBoolean(key, visible).apply()
        }
    }
}

/**
 * Options d'affichage propres aux pages d'historiques, réglées depuis la roue dentée de leur barre
 * du haut. Les aides au défilement de ces pages restent gérées par [PageScrollPrefs].
 *
 * Tout est affiché par défaut : la roue dentée sert à retirer ce dont on ne veut pas, jamais à
 * découvrir une fonctionnalité cachée. Une remise à zéro globale (`prefs.clear()`) rend donc
 * naturellement l'affichage complet, sans avoir à réécrire ces clés.
 */
object HistoryPagePreferences {
    const val UPLOAD_THUMBNAILS = "page_upload_history_thumbnails"
    const val UPLOAD_DATE_BAR = "page_upload_history_date_bar"
    const val SHARE_COUNTER = "page_share_history_counter"
    const val SHARE_ADDRESS = "page_share_history_address"
    const val SHARE_CONTENTS = "page_share_history_contents"
    const val SHARE_DATE_BAR = "page_share_history_date_bar"
    const val NOTIF_COUNTER = "page_notification_history_counter"
    const val NOTIF_DETAIL = "page_notification_history_detail"
    const val NOTIF_DATE_BAR = "page_notification_history_date_bar"
    const val REPORT_COUNTER = "page_photo_reports_counter"
    const val REPORT_INTRO = "page_photo_reports_intro"
    const val REPORT_STATUS = "page_photo_reports_status"
    const val REPORT_ADDRESS = "page_photo_reports_address"
    const val REPORT_DETAILS = "page_photo_reports_details"

    const val DEFAULT_ENABLED = true

    fun read(prefs: SharedPreferences, key: String): Boolean = prefs.getBoolean(key, DEFAULT_ENABLED)

    fun write(prefs: SharedPreferences, key: String, enabled: Boolean) {
        prefs.edit().putBoolean(key, enabled).apply()
    }
}

/** Une option d'affichage telle que la roue dentée d'une page d'historique la présente. */
data class HistoryPageOption(
    val title: String,
    val checked: Boolean,
    val onCheckedChange: (Boolean) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsDragLockSheet(
    onDismissRequest: () -> Unit,
    containerColor: Color,
    sheetState: SheetState? = null,
    dragHandle: @Composable (() -> Unit)? = { SettingsSheetDragHandle() },
    content: @Composable ColumnScope.() -> Unit
) {
    val dragLock = rememberSheetDragLock()
    CompositionLocalProvider(LocalSheetDragLock provides dragLock) {
        if (sheetState != null) {
            fr.geotower.ui.components.GeoTowerModalBottomSheet(
                onDismissRequest = onDismissRequest,
                sheetState = sheetState,
                containerColor = containerColor,
                sheetGesturesEnabled = !dragLock.isLocked,
                dragHandle = dragHandle,
                content = content
            )
        } else {
            fr.geotower.ui.components.GeoTowerModalBottomSheet(
                onDismissRequest = onDismissRequest,
                containerColor = containerColor,
                sheetGesturesEnabled = !dragLock.isLocked,
                dragHandle = dragHandle,
                content = content
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheetDragHandle() {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BottomSheetDefaults.DragHandle(
            modifier = Modifier.padding(top = sizing.spacing(8.dp), bottom = sizing.spacing(4.dp))
        )
    }
}

/**
 * Feuille de réglages des pages d'historiques : les options d'affichage propres à la page, puis
 * les trois aides au défilement communes (barre latérale, bouton haut, bouton bas). Le bouton de
 * remise à zéro remet les deux d'un coup.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryPageSettingsSheet(
    title: String,
    page: String,
    options: List<HistoryPageOption>,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }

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
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(16.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(
                    text = title,
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }

            val shape = oneUiActionButtonShape(useOneUi)
            val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

            options.forEachIndexed { index, option ->
                if (index > 0) Spacer(Modifier.height(sizing.spacing(12.dp)))
                SimpleSwitchCard(
                    title = option.title,
                    showMapLocation = option.checked,
                    onLocationChange = option.onCheckedChange,
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )
            }

            if (options.isNotEmpty()) Spacer(Modifier.height(sizing.spacing(12.dp)))
            PageScrollAidsCards(page, shape, border, bubbleColor, useOneUi)

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(
                onClick = {
                    PageScrollPrefs.Aid.entries.forEach { aid ->
                        PageScrollPrefs.set(prefs, aid, page, PageScrollPrefs.defaultEnabled(aid, page))
                    }
                    onReset()
                }
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(
                    text = stringResource(R.string.appstrings_reset_to_default),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}

/** Feuille de réglages du référentiel des bandes : ordre des lignes et aides au défilement. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrequencyReferenceSettingsSheet(
    sortOrder: String,
    onSortOrderChange: (String) -> Unit,
    onReset: () -> Unit,
    technologyOrder: List<String>,
    visibleTechnologies: Set<String>,
    onTechnologyOrderChange: (List<String>) -> Unit,
    onTechnologyVisibilityChange: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }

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
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sizing.spacing(24.dp))
                    .padding(bottom = sizing.spacing(12.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(
                    text = stringResource(R.string.appstrings_frequency_reference_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsPopupFadingEdge(scrollState)
                    .verticalScroll(scrollState)
                    .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val shape = oneUiActionButtonShape(useOneUi)
            val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

            Text(
                text = stringResource(R.string.appstrings_frequency_reference_sort_title),
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(sizing.spacing(8.dp)))
            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                SettingsRadioItem(
                    name = stringResource(R.string.appstrings_frequency_reference_sort_spectrum),
                    isSelected = sortOrder == FrequencyReferencePagePreferences.SORT_SPECTRUM,
                    useOneUi = useOneUi,
                    bubbleColor = bubbleColor,
                    onClick = { onSortOrderChange(FrequencyReferencePagePreferences.SORT_SPECTRUM) }
                )
                SettingsRadioItem(
                    name = stringResource(R.string.appstrings_frequency_reference_sort_band),
                    isSelected = sortOrder == FrequencyReferencePagePreferences.SORT_BAND,
                    useOneUi = useOneUi,
                    bubbleColor = bubbleColor,
                    onClick = { onSortOrderChange(FrequencyReferencePagePreferences.SORT_BAND) }
                )
            }
            Text(
                text = stringResource(R.string.appstrings_frequency_reference_sort_desc),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(8.dp))
            )

            Spacer(Modifier.height(sizing.spacing(20.dp)))
            Text(
                text = stringResource(R.string.appstrings_frequency_reference_technology_order),
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.appstrings_drag_to_reorder_hint),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(4.dp)),
                textAlign = TextAlign.Center
            )

            val technologyDragState = rememberReorderableDragState(
                items = technologyOrder,
                itemHeight = sizing.component(52.dp),
                onOrderChange = onTechnologyOrderChange
            )
            Spacer(Modifier.height(sizing.spacing(8.dp)))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .reorderableContainer(technologyDragState)
                        .padding(sizing.spacing(12.dp))
                ) {
                    technologyOrder.forEach { technologyId ->
                        val technology = FrequencyReferenceTechnology.entries.firstOrNull { it.id == technologyId }
                            ?: return@forEach
                        key(technologyId) {
                            ReorderableItemSlot(
                                state = technologyDragState,
                                item = technologyId,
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
                                        contentDescription = stringResource(R.string.appstrings_move),
                                        modifier = Modifier.size(sizing.component(20.dp)),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                    Text(
                                        text = stringResource(technology.titleRes),
                                        modifier = Modifier.weight(1f).padding(start = sizing.spacing(12.dp)),
                                        style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                                        fontWeight = if (isDragged) FontWeight.Bold else FontWeight.Normal
                                    )
                                    fr.geotower.ui.components.GeoTowerSwitch(
                                        checked = technologyId in visibleTechnologies,
                                        onCheckedChange = { onTechnologyVisibilityChange(technologyId, it) },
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

            Spacer(Modifier.height(sizing.spacing(16.dp)))
            PageScrollAidsCards(
                page = PageScrollPrefs.FREQUENCY_REFERENCE,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(
                onClick = {
                    PageScrollPrefs.Aid.entries.forEach { aid ->
                        PageScrollPrefs.set(
                            prefs,
                            aid,
                            PageScrollPrefs.FREQUENCY_REFERENCE,
                            PageScrollPrefs.defaultEnabled(aid, PageScrollPrefs.FREQUENCY_REFERENCE)
                        )
                    }
                    onReset()
                }
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(
                    stringResource(R.string.appstrings_reset_to_default),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))
            }
        }
    }
}


/**
 * Les destinations de la section « Pages », rassemblées en un seul objet plutôt qu'en quinze
 * paramètres : la section est rendue à deux endroits (sa page dédiée et le mode « tout sur une
 * page »), et chacun devrait sinon recopier la même liasse de lambdas.
 */
class PagesSectionActions(
    val onStartupPage: () -> Unit = {},
    val onHome: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onBottomNav: () -> Unit = {},
    val onSimpleDrawer: () -> Unit = {},
    val onNearby: () -> Unit = {},
    val onMap: () -> Unit = {},
    val onCompass: () -> Unit = {},
    val onStats: () -> Unit = {},
    val onDepartmentStats: () -> Unit = {},
    val onAbout: () -> Unit = {},
    val onChangelogs: () -> Unit = {},
    val onSupport: () -> Unit = {},
    val onSite: () -> Unit = {},
    val onFrequencyReference: () -> Unit = {},
    val onSpeedtests: () -> Unit = {},
    val onTheoreticalCoverage: () -> Unit = {},
    val onElevationProfile: () -> Unit = {},
    val onThroughputCalculator: () -> Unit = {}
)

/** Intitulé d'une famille de pages, à l'intérieur de la section. */
@Composable
private fun PagesGroupTitle(title: String) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Text(
        text = title,
        style = sizing.textStyle(MaterialTheme.typography.labelLarge),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = sizing.spacing(4.dp), bottom = sizing.spacing(8.dp))
    )
}

/** Un bouton de page : même carte que partout ailleurs dans les réglages, espacement compris. */
@Composable
private fun PageSettingsCard(
    title: String,
    desc: String,
    icon: ImageVector,
    onClick: () -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    PreferenceActionCard(
        title = title,
        desc = desc,
        onClick = onClick,
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi,
        safeClick = safeClick,
        icon = icon
    )
    Spacer(Modifier.height(sizing.spacing(12.dp)))
}

/**
 * Section « Personnalisation des pages » : un bouton par page réglable, groupés par famille.
 *
 * Remplace l'ancienne feuille modale, qui devait se FERMER pour ouvrir celle d'une page. Les
 * feuilles de chaque page s'ouvrent désormais par-dessus cette section, qui reste affichée
 * dessous : leur bouton retour n'a plus rien à réafficher.
 */
@Composable
fun SectionPages(
    actions: PagesSectionActions,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val featureFlags by RemoteFeatureFlags.config
    // Mode simplifié : l'app démarre sur la carte et n'a plus d'accueil — ces deux réglages
    // n'auraient rien à piloter.
    val simpleMode = AppConfig.simpleModeActive()

    val hasNearby = featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.NEARBY)
    val hasMap = featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.MAP)
    val hasCompass = AppConfig.hasCompass.value && featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.COMPASS)
    val hasStats = featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.STATS)
    val hasAbout = featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.ABOUT)
    val hasSupport = featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SUPPORT_DETAIL)
    val hasSite = featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SITE_DETAIL)
    val hasFrequencyReference = featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SITE_FREQUENCIES)
    val hasCoverage = featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.THEORETICAL_COVERAGE)
    val hasElevation = featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.ELEVATION_PROFILE)
    val hasThroughput = featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.THROUGHPUT_CALCULATOR)

    SectionTitle(stringResource(R.string.settings_pages_customization_title))
    // Seule section des réglages à porter un sous-titre : les autres alignent des interrupteurs
    // qui se lisent seuls, celle-ci n'est qu'un aiguillage vers quinze autres écrans.
    Text(
        text = stringResource(R.string.settings_pages_customization_desc),
        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(16.dp))
    )

    // Les intitulés de famille ne s'affichent que si la famille a survécu aux drapeaux distants :
    // un titre seul, sans carte dessous, se lirait comme un bug.
    if (!simpleMode || hasNearby || hasMap || hasCompass || hasStats || hasAbout) {
        PagesGroupTitle(stringResource(R.string.settings_pages_group_main))
        if (!simpleMode) {
            PageSettingsCard(
                title = stringResource(R.string.appstrings_startup_page_settings),
                desc = stringResource(R.string.settings_page_startup_desc),
                icon = Icons.AutoMirrored.Filled.Launch,
                onClick = actions.onStartupPage,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
            if (!AppConfig.isBottomNavActive()) {
                PageSettingsCard(
                    title = stringResource(R.string.appstrings_page_home_settings),
                    desc = stringResource(R.string.settings_page_home_desc),
                    icon = Icons.Default.Home,
                    onClick = actions.onHome,
                    shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
                )
            } else {
                PageSettingsCard(
                    title = stringResource(R.string.settings_page_more_title),
                    desc = stringResource(R.string.settings_page_more_desc),
                    icon = Icons.Default.MoreHoriz,
                    onClick = actions.onMore,
                    shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
                )
                PageSettingsCard(
                    title = stringResource(R.string.settings_page_bottom_nav_title),
                    desc = stringResource(R.string.settings_page_bottom_nav_desc),
                    icon = Icons.Default.ViewColumn,
                    onClick = actions.onBottomNav,
                    shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
                )
            }
        } else {
            PageSettingsCard(
                title = stringResource(R.string.settings_page_simple_drawer_title),
                desc = stringResource(R.string.settings_page_simple_drawer_desc),
                icon = Icons.Default.Menu,
                onClick = actions.onSimpleDrawer,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
        if (hasNearby) {
            PageSettingsCard(
                title = stringResource(R.string.appstrings_page_nearby_settings),
                desc = stringResource(R.string.settings_page_nearby_desc),
                icon = Icons.Default.NearMe,
                onClick = actions.onNearby,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
        if (hasMap) {
            PageSettingsCard(
                title = stringResource(R.string.appstrings_page_map_settings),
                desc = stringResource(R.string.settings_page_map_desc),
                icon = Icons.Default.Map,
                onClick = actions.onMap,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
        if (hasCompass) {
            PageSettingsCard(
                title = stringResource(R.string.appstrings_page_compass_settings),
                desc = stringResource(R.string.settings_page_compass_desc),
                icon = Icons.Default.Explore,
                onClick = actions.onCompass,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
        if (hasStats) {
            PageSettingsCard(
                title = stringResource(R.string.appstrings_stats_title),
                desc = stringResource(R.string.settings_page_stats_desc),
                icon = Icons.Default.BarChart,
                onClick = actions.onStats,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
            PageSettingsCard(
                title = stringResource(R.string.department_stats_title),
                desc = stringResource(R.string.settings_page_department_stats_desc),
                icon = Icons.Default.PieChart,
                onClick = actions.onDepartmentStats,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
        // « À propos » est un élément déplaçable du menu d'accueil : il appartient à cette famille.
        if (hasAbout) {
            PageSettingsCard(
                title = stringResource(R.string.appstrings_about),
                desc = stringResource(R.string.settings_page_about_desc),
                icon = Icons.Default.Info,
                onClick = actions.onAbout,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
            PageSettingsCard(
                title = stringResource(R.string.appstrings_changelogs_history_title),
                desc = stringResource(R.string.settings_page_changelogs_desc),
                icon = Icons.Outlined.History,
                onClick = actions.onChangelogs,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
    }

    if (hasSupport || hasSite || hasFrequencyReference) {
        PagesGroupTitle(stringResource(R.string.settings_pages_group_details))
        if (hasSupport) {
            PageSettingsCard(
                title = stringResource(R.string.appstrings_page_support_settings),
                desc = stringResource(R.string.settings_page_support_desc),
                icon = Icons.Default.VerticalAlignTop,
                onClick = actions.onSupport,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
        if (hasSite) {
            // En mode simplifié la fiche site autonome n'est plus atteignable : ces blocs ne
            // s'affichent que dépliés sous leur opérateur, et c'est ce que règle cette ligne.
            val siteSettingsTitle = if (simpleMode) {
                stringResource(R.string.appstrings_page_site_embedded_settings)
            } else {
                stringResource(R.string.appstrings_page_site_settings)
            }
            PageSettingsCard(
                title = siteSettingsTitle,
                desc = stringResource(R.string.settings_page_site_desc),
                icon = Icons.Default.WifiTethering,
                onClick = actions.onSite,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
            PageSettingsCard(
                title = stringResource(R.string.appstrings_page_speedtests_settings),
                desc = stringResource(R.string.settings_page_speedtests_desc),
                icon = Icons.Default.Speed,
                onClick = actions.onSpeedtests,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
        if (hasFrequencyReference) {
            PageSettingsCard(
                title = stringResource(R.string.appstrings_frequency_reference_title),
                desc = stringResource(R.string.settings_page_frequency_reference_desc),
                icon = Icons.Default.WifiTethering,
                onClick = actions.onFrequencyReference,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
    }

    if (hasCoverage || hasElevation || hasThroughput) {
        PagesGroupTitle(stringResource(R.string.settings_pages_group_tools))
        if (hasCoverage) {
            PageSettingsCard(
                title = stringResource(R.string.appstrings_coverage_button),
                desc = stringResource(R.string.settings_page_coverage_desc),
                icon = Icons.Default.Map,
                onClick = actions.onTheoreticalCoverage,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
        if (hasElevation) {
            PageSettingsCard(
                title = stringResource(R.string.appstrings_elevation_profile_title),
                desc = stringResource(R.string.settings_page_elevation_desc),
                icon = Icons.Default.VerticalAlignTop,
                onClick = actions.onElevationProfile,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
        if (hasThroughput) {
            PageSettingsCard(
                title = stringResource(R.string.appstrings_throughput_calculator_title),
                desc = stringResource(R.string.settings_page_throughput_desc),
                icon = Icons.Default.Speed,
                onClick = actions.onThroughputCalculator,
                shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, safeClick = safeClick
            )
        }
    }

    // Réglages transverses : comment cette section-ci se fait découvrir depuis le reste de
    // l'application, puis les aides au défilement communes à toutes les pages.
    PagesGroupTitle(stringResource(R.string.settings_pages_group_all))
    PageCustomizationDiscoveryCard(
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi
    )
    Spacer(Modifier.height(sizing.spacing(12.dp)))
    AllPagesScrollAidsCard(
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi
    )
}

// === LE SOUS-MENU POUR CHOISIR LA PAGE DE DÉMARRAGE ===
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartupPageSelectionSheet(
    currentStartupPage: String,
    onPageSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit, // <-- NOUVEAU
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val featureFlags by RemoteFeatureFlags.config
    val isBottomNav = AppConfig.isBottomNavActive()
    val safeStartupPage = remember(currentStartupPage, featureFlags, isBottomNav) {
        when {
            currentStartupPage == "nearby" && featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.NEARBY) -> currentStartupPage
            currentStartupPage == "map" && featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.MAP) -> currentStartupPage
            currentStartupPage == "trips" && featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.TRIPS) -> currentStartupPage
            currentStartupPage == "compass" && featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.COMPASS) -> currentStartupPage
            currentStartupPage == "stats" && featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.STATS) -> currentStartupPage
            isBottomNav && currentStartupPage == "more" -> currentStartupPage
            !isBottomNav && currentStartupPage == "home" -> currentStartupPage
            isBottomNav -> "nearby"
            else -> "home"
        }
    }
    var tempPage by remember(safeStartupPage) { mutableStateOf(safeStartupPage) }
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
                Text(stringResource(R.string.appstrings_startup_page_settings), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Spacer(Modifier.height(sizing.spacing(24.dp)))

            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                if (!isBottomNav) {
                    SettingsRadioItem(stringResource(R.string.appstrings_page_home_settings), tempPage == "home", useOneUi, bubbleColor) { tempPage = "home" }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.NEARBY)) {
                    SettingsRadioItem(stringResource(R.string.appstrings_page_nearby_settings), tempPage == "nearby", useOneUi, bubbleColor) { tempPage = "nearby" }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.MAP)) {
                    SettingsRadioItem(stringResource(R.string.appstrings_page_map_settings), tempPage == "map", useOneUi, bubbleColor) { tempPage = "map" }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.TRIPS)) {
                    SettingsRadioItem(stringResource(R.string.trips_title), tempPage == "trips", useOneUi, bubbleColor) { tempPage = "trips" }
                }
                if (AppConfig.hasCompass.value && featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.COMPASS)) {
                    SettingsRadioItem(stringResource(R.string.appstrings_page_compass_settings), tempPage == "compass", useOneUi, bubbleColor) { tempPage = "compass" }
                }

                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.STATS)) {
                    SettingsRadioItem(stringResource(R.string.appstrings_stats_title), tempPage == "stats", useOneUi, bubbleColor) { tempPage = "stats" }
                }

                if (isBottomNav) {
                    SettingsRadioItem(stringResource(R.string.bottom_nav_more), tempPage == "more", useOneUi, bubbleColor) { tempPage = "more" }
                }

                // --- NOUVEAU BOUTON RÉINITIALISER ---
                Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                TextButton(
                    onClick = {
                        val defaultPage = if (isBottomNav) "nearby" else "home"
                        onPageSelected(defaultPage)
                        onDismiss()
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(sizing.spacing(8.dp)))
                    Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())

                // Bouton Valider classique
                Button(
                    onClick = { onPageSelected(tempPage); onDismiss() },
                    modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(8.dp)).height(sizing.component(50.dp)),
                    shape = oneUiActionButtonShape(useOneUi, RoundedCornerShape(sizing.component(25.dp)))
                ) {
                    Text(stringResource(R.string.appstrings_validate), style = sizing.textStyle(MaterialTheme.typography.labelLarge), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// Petit composant esthétique pour les sélections
@Composable
fun SettingsRadioItem(name: String, isSelected: Boolean, useOneUi: Boolean, bubbleColor: Color, onClick: () -> Unit) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val accentColor = MaterialTheme.colorScheme.primary
    val activeBg = accentColor.copy(alpha = 0.1f)
    val inactiveBg = if (useOneUi) bubbleColor else Color.Transparent
    val bgColor = if (isSelected) activeBg else inactiveBg
    val border = if (useOneUi) { if (isSelected) BorderStroke(sizing.component(2.dp), accentColor) else null } else { BorderStroke(sizing.component(if (isSelected) 2.dp else 1.dp), if (isSelected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) }
    val shape = oneUiActionButtonShape(useOneUi)

    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth().height(sizing.component(60.dp)), color = bgColor, border = border, shape = shape) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Text(text = name, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
            if (useOneUi) {
                Box(modifier = Modifier.size(sizing.component(24.dp)).border(sizing.component(2.dp), if (isSelected) accentColor else MaterialTheme.colorScheme.outline, CircleShape).padding(sizing.spacing(5.dp)), contentAlignment = Alignment.Center) {
                    if (isSelected) Box(modifier = Modifier.fillMaxSize().background(accentColor, CircleShape))
                }
            } else {
                RadioButton(selected = isSelected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = accentColor))
            }
        }
    }
}
// === LE SOUS-MENU POUR LA PAGE D'ACCUEIL ===
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeSettingsSheet(
    pagesOrder: List<String>, onOrderChange: (List<String>) -> Unit,
    showNearby: Boolean, onNearbyChange: (Boolean) -> Unit,
    showMap: Boolean, onMapChange: (Boolean) -> Unit,
    showCompass: Boolean, onCompassChange: (Boolean) -> Unit,
    showStats: Boolean, onStatsChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit, // <-- NOUVEAU
    sheetState: SheetState, useOneUi: Boolean, bubbleColor: Color
) {
    // ---> 1. LECTURE DE LA PRÉFÉRENCE DU LOGO <---
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    var showLogo by remember { mutableStateOf(prefs.getBoolean("show_home_logo", true)) }
    var showHelpButton by remember { mutableStateOf(prefs.getBoolean("show_home_help", true)) }
    var showSpeedtestButton by remember { mutableStateOf(prefs.getBoolean("show_home_speedtests", true)) }
    var showUploadQueueButton by remember { mutableStateOf(prefs.getBoolean("show_home_upload_queue", true)) }
    var showAboutLink by remember { mutableStateOf(HomePrefs.showAboutLink.read(prefs)) }
    var showTripsPage by remember { mutableStateOf(HomePrefs.showTripsPage.read(prefs)) }
    var showFhMapPage by remember { mutableStateOf(HomePrefs.showFhMapPage.read(prefs)) }
    var showQuitButton by remember { mutableStateOf(HomePrefs.showQuitButton.read(prefs)) }
    val longPressReorder by AppConfig.homeLongPressReorder
    // Partagé avec l'accueil, qui déplace aussi ce bouton par appui long : l'un doit voir l'autre.
    val helpButtonPosition by AppConfig.homeHelpPosition
    val speedtestButtonPosition by AppConfig.homeSpeedtestPosition
    val uploadQueueButtonPosition by AppConfig.homeUploadQueuePosition
    var showLogoSettings by remember { mutableStateOf(false) }
    var logoSelectorResetKey by remember { mutableStateOf(0) }
    var showHelpPositionSettings by remember { mutableStateOf(false) }
    var showSpeedtestPositionSettings by remember { mutableStateOf(false) }
    var showUploadQueuePositionSettings by remember { mutableStateOf(false) }
    val safeClick = rememberSafeClick()
    val featureFlags by RemoteFeatureFlags.config
    val sizing = LocalGeoTowerUiStyle.current.sizing
    // ---> 2. SÉCURITÉ ET RÉACTIVITÉ : Assure que le logo est dans la liste <---
    val safeOrder = remember(pagesOrder, featureFlags) {
        val withLogo = if (!pagesOrder.contains("logo")) pagesOrder + listOf("logo") else pagesOrder
        withLogo.filter { pageId ->
            when (pageId) {
                "nearby" -> featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.NEARBY)
                "map" -> featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.MAP)
                "compass" -> featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.COMPASS)
                "stats" -> featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.STATS)
                "about" -> featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.ABOUT)
                else -> true
            }
        }
    }
    // On mémorise la liste sécurisée en temps réel pour le glisser-déposer
    val currentOrder by rememberUpdatedState(safeOrder)

    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        BackHandler {
            when {
                showLogoSettings -> showLogoSettings = false
                showHelpPositionSettings -> showHelpPositionSettings = false
                showSpeedtestPositionSettings -> showSpeedtestPositionSettings = false
                showUploadQueuePositionSettings -> showUploadQueuePositionSettings = false
                else -> onBack()
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showLogoSettings) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showLogoSettings = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    Text(stringResource(R.string.appstrings_page_home_logo_settings), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }

                key(logoSelectorResetKey) {
                    fr.geotower.ui.components.HomeLogoSelectorBlock(
                        safeClick = safeClick
                    )
                }

                Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
                TextButton(
                    onClick = {
                        prefs.edit().putString("home_logo_choice", "app").apply()
                        logoSelectorResetKey++
                    }
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(sizing.spacing(8.dp)))
                    Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }

                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
            } else if (showHelpPositionSettings) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showHelpPositionSettings = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    Text(stringResource(R.string.appstrings_home_help_position_settings), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }

                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    val savePosition = { position: String ->
                        AppConfig.setHomeHelpPosition(prefs, position)
                    }

                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_left), helpButtonPosition == "top_start", useOneUi, bubbleColor) { savePosition("top_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_right), helpButtonPosition == "top_end", useOneUi, bubbleColor) { savePosition("top_end") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_left), helpButtonPosition == "bottom_start", useOneUi, bubbleColor) { savePosition("bottom_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_right), helpButtonPosition == "bottom_end", useOneUi, bubbleColor) { savePosition("bottom_end") }
                }

                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
            } else if (showSpeedtestPositionSettings) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showSpeedtestPositionSettings = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    Text(stringResource(R.string.speedtests_title), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }

                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    val savePosition = { position: String ->
                        AppConfig.setHomeSpeedtestPosition(prefs, position)
                    }

                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_left), speedtestButtonPosition == "top_start", useOneUi, bubbleColor) { savePosition("top_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_right), speedtestButtonPosition == "top_end", useOneUi, bubbleColor) { savePosition("top_end") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_left), speedtestButtonPosition == "bottom_start", useOneUi, bubbleColor) { savePosition("bottom_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_right), speedtestButtonPosition == "bottom_end", useOneUi, bubbleColor) { savePosition("bottom_end") }
                }

                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
            } else if (showUploadQueuePositionSettings) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showUploadQueuePositionSettings = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    Text(stringResource(R.string.upload_queue_title), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }

                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    val savePosition = { position: String ->
                        AppConfig.setHomeUploadQueuePosition(prefs, position)
                    }

                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_left), uploadQueueButtonPosition == "top_start", useOneUi, bubbleColor) { savePosition("top_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_right), uploadQueueButtonPosition == "top_end", useOneUi, bubbleColor) { savePosition("top_end") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_left), uploadQueueButtonPosition == "bottom_start", useOneUi, bubbleColor) { savePosition("bottom_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_right), uploadQueueButtonPosition == "bottom_end", useOneUi, bubbleColor) { savePosition("bottom_end") }
                }

                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
            } else {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    Text(stringResource(R.string.appstrings_page_home_settings), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }
                Text(stringResource(R.string.appstrings_drag_to_reorder_hint), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = sizing.spacing(24.dp)), textAlign = TextAlign.Center)

                val cardHeight = sizing.component(64.dp)
                val spacing = sizing.spacing(12.dp)
                val reorderState = rememberReorderableDragState(currentOrder, cardHeight, spacing, onOrderChange)

                val shape = oneUiActionButtonShape(useOneUi)
                val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

                Column(
                    modifier = Modifier.reorderableContainer(reorderState),
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                // --- MODIFICATION : On utilise 'currentOrder' au lieu de 'pagesOrder' partout ici ---
                currentOrder.forEach { pageId ->
                    if (pageId == "compass" && !AppConfig.hasCompass.value) return@forEach
                    key(pageId) {
                        ReorderableItemSlot(state = reorderState, item = pageId, shape = shape) { isDragged ->
                            when (pageId) {
                                // ---> 3. AJOUT DU BLOC LOGO <---
                                "logo" -> DraggableSwitchCard(
                                    stringResource(R.string.appstrings_page_home_logo_settings), showLogo,
                                    { showLogo = it; prefs.edit().putBoolean("show_home_logo", it).apply() },
                                    shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                    onSettingsClick = { showLogoSettings = true },
                                    useExternalSlot = true
                                )
                                "nearby" -> DraggableSwitchCard(stringResource(R.string.appstrings_page_nearby_settings), showNearby, onNearbyChange, shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight, useExternalSlot = true)
                                "map" -> DraggableSwitchCard(stringResource(R.string.appstrings_page_map_settings), showMap, onMapChange, shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight, useExternalSlot = true)
                                "compass" -> DraggableSwitchCard(
                                    stringResource(R.string.appstrings_page_compass_settings), showCompass, onCompassChange,
                                    shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                    useExternalSlot = true
                                )
                                "stats" -> DraggableSwitchCard(stringResource(R.string.appstrings_stats_group_title), showStats, onStatsChange, shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight, useExternalSlot = true)

                                // Trajets : la liste reste atteignable depuis la boîte à outils de la
                                // carte même masquée ici, comme les autres pages.
                                "trips" -> DraggableSwitchCard(
                                    stringResource(R.string.trips_title), showTripsPage,
                                    {
                                        showTripsPage = it
                                        HomePrefs.showTripsPage.write(prefs.edit(), it).apply()
                                    },
                                    shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                    useExternalSlot = true
                                )
                                "fh_map" -> DraggableSwitchCard(
                                    "Carte des faisceaux FH", showFhMapPage,
                                    {
                                        showFhMapPage = it
                                        HomePrefs.showFhMapPage.write(prefs.edit(), it).apply()
                                    },
                                    shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                    useExternalSlot = true
                                )

                                // --- NOUVEAU : AJOUT DE LA CARTE PARAMÈTRES ---
                                "settings" -> DraggableSwitchCard(stringResource(R.string.appstrings_settings_title), true, {}, shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight, hideSwitch = true, useExternalSlot = true)

                                // Le lien « À propos » : un élément du menu comme les autres, même s'il
                                // reste rendu en lien discret sur la page (voir HomeAboutLink).
                                "about" -> DraggableSwitchCard(
                                    stringResource(R.string.nav_about), showAboutLink,
                                    {
                                        showAboutLink = it
                                        HomePrefs.showAboutLink.write(prefs.edit(), it).apply()
                                    },
                                    shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                    useExternalSlot = true
                                )
                            }
                        }
                    }
                }
                    HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    // Le même déplacement, mais sur la page d'accueil elle-même : l'appui long y
                    // saisit l'élément. Réglable ici parce que le geste peut gêner qui ne le
                    // cherche pas — l'ordre reste modifiable au-dessus dans tous les cas.
                    SimpleSwitchCard(
                        title = stringResource(R.string.appstrings_home_long_press_reorder),
                        showMapLocation = longPressReorder,
                        onLocationChange = { AppConfig.setHomeLongPressReorder(prefs, it) },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                    ConfigurableSwitchCard(
                        title = stringResource(R.string.appstrings_home_help_settings),
                        checked = showHelpButton,
                        onCheckedChange = {
                            showHelpButton = it
                            prefs.edit().putBoolean("show_home_help", it).apply()
                        },
                        onSettingsClick = { showHelpPositionSettings = true },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                    ConfigurableSwitchCard(
                        title = stringResource(R.string.speedtests_title),
                        checked = showSpeedtestButton,
                        onCheckedChange = {
                            showSpeedtestButton = it
                            prefs.edit().putBoolean("show_home_speedtests", it).apply()
                        },
                        onSettingsClick = { showSpeedtestPositionSettings = true },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                    ConfigurableSwitchCard(
                        title = stringResource(R.string.upload_queue_title),
                        checked = showUploadQueueButton,
                        onCheckedChange = {
                            showUploadQueueButton = it
                            prefs.edit().putBoolean("show_home_upload_queue", it).apply()
                        },
                        onSettingsClick = { showUploadQueuePositionSettings = true },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                    SimpleSwitchCard(
                        title = stringResource(R.string.appstrings_home_quit_app),
                        showMapLocation = showQuitButton,
                        onLocationChange = {
                            showQuitButton = it
                            AppConfig.setHomeShowQuitButton(prefs, it)
                        },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                    PageScrollAidsCards(PageScrollPrefs.HOME, shape, border, bubbleColor, useOneUi, spacing = 0.dp)
            }

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(onClick = {
                val defaultHomeOrder = listOf("nearby", "map", "trips", "fh_map", "compass", "stats", "settings", "logo", "about")

                onOrderChange(defaultHomeOrder)
                onNearbyChange(true)
                onMapChange(true)
                onCompassChange(false)
                onStatsChange(true)

                // Réinitialise le logo
                showLogo = true
                showHelpButton = true
                showSpeedtestButton = true
                showUploadQueueButton = true
                showQuitButton = true
                showFhMapPage = HomePrefs.showFhMapPage.defaultValue
                showAboutLink = HomePrefs.showAboutLink.defaultValue
                AppConfig.setHomeLongPressReorder(prefs, true)
                AppConfig.setHomeHelpPosition(prefs, AppConfig.DEFAULT_HOME_HELP_POSITION)
                AppConfig.setHomeSpeedtestPosition(prefs, AppConfig.DEFAULT_HOME_SPEEDTEST_POSITION)
                AppConfig.setHomeUploadQueuePosition(prefs, AppConfig.DEFAULT_HOME_UPLOAD_QUEUE_POSITION)
                AppConfig.setHomeShowQuitButton(prefs, true)
                HomePrefs.showFhMapPage.write(prefs.edit(), HomePrefs.showFhMapPage.defaultValue).apply()
                HomePrefs.showAboutLink.write(
                    prefs.edit()
                        .putBoolean("show_home_logo", true)
                        .putBoolean("show_home_help", true)
                        .putBoolean("show_home_speedtests", true)
                        .putBoolean("show_home_upload_queue", true)
                        .putString("home_logo_choice", "app"),
                    HomePrefs.showAboutLink.defaultValue
                ).apply()
            }) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}
}

// === LE SOUS-MENU POUR LE MENU PLUS (MODE BARRE DE NAVIGATION) ===
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreSettingsSheet(
    moreOrder: List<String>,
    onOrderChange: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    var showLogo by remember { mutableStateOf(AppConfig.moreShowLogo.value) }
    var showAbout by remember { mutableStateOf(AppConfig.moreShowAbout.value) }
    var showHelp by remember { mutableStateOf(AppConfig.moreShowHelp.value) }
    var showCompass by remember { mutableStateOf(AppConfig.moreShowCompass.value) }
    var showNearby by remember { mutableStateOf(AppConfig.moreShowNearby.value) }
    var showMap by remember { mutableStateOf(AppConfig.moreShowMap.value) }
    var showTrips by remember { mutableStateOf(AppConfig.moreShowTrips.value) }
    var showFhMap by remember { mutableStateOf(AppConfig.moreShowFhMap.value) }
    var showSpeedtestButton by remember { mutableStateOf(prefs.getBoolean("show_home_speedtests", true)) }
    var showUploadQueueButton by remember { mutableStateOf(prefs.getBoolean("show_home_upload_queue", true)) }
    var showStats by remember { mutableStateOf(AppConfig.moreShowStats.value) }
    var longPressReorder by remember { mutableStateOf(AppConfig.moreLongPressReorder.value) }

    var showLogoSettings by remember { mutableStateOf(false) }
    var showHelpPositionSettings by remember { mutableStateOf(false) }
    var showSpeedtestPositionSettings by remember { mutableStateOf(false) }
    var showUploadQueuePositionSettings by remember { mutableStateOf(false) }
    val helpButtonPosition by AppConfig.homeHelpPosition
    val speedtestButtonPosition by AppConfig.homeSpeedtestPosition
    val uploadQueueButtonPosition by AppConfig.homeUploadQueuePosition
    var showQuitButton by remember { mutableStateOf(AppConfig.homeShowQuitButton.value) }
    var logoSelectorResetKey by remember { mutableStateOf(0) }
    val safeClick = rememberSafeClick()
    val sizing = LocalGeoTowerUiStyle.current.sizing

    val safeOrder = remember(moreOrder) {
        AppConfig.normalizeMoreOrder(moreOrder)
    }
    val currentOrder by rememberUpdatedState(safeOrder)

    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        BackHandler {
            when {
                showLogoSettings -> showLogoSettings = false
                showHelpPositionSettings -> showHelpPositionSettings = false
                showSpeedtestPositionSettings -> showSpeedtestPositionSettings = false
                showUploadQueuePositionSettings -> showUploadQueuePositionSettings = false
                else -> onBack()
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showLogoSettings) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showLogoSettings = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    Text(stringResource(R.string.appstrings_page_home_logo_settings), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }

                key(logoSelectorResetKey) {
                    fr.geotower.ui.components.HomeLogoSelectorBlock(
                        safeClick = safeClick
                    )
                }

                Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
                TextButton(
                    onClick = {
                        prefs.edit().putString("home_logo_choice", "app").apply()
                        logoSelectorResetKey++
                    }
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(sizing.spacing(8.dp)))
                    Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }

                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
            } else if (showHelpPositionSettings) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showHelpPositionSettings = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    Text(stringResource(R.string.appstrings_home_help_position_settings), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }

                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    val savePosition = { position: String ->
                        AppConfig.setHomeHelpPosition(prefs, position)
                    }

                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_left), helpButtonPosition == "top_start", useOneUi, bubbleColor) { savePosition("top_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_right), helpButtonPosition == "top_end", useOneUi, bubbleColor) { savePosition("top_end") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_left), helpButtonPosition == "bottom_start", useOneUi, bubbleColor) { savePosition("bottom_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_right), helpButtonPosition == "bottom_end", useOneUi, bubbleColor) { savePosition("bottom_end") }
                }

                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
            } else if (showSpeedtestPositionSettings) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showSpeedtestPositionSettings = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    Text(stringResource(R.string.speedtests_title), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }

                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    val savePosition = { position: String ->
                        AppConfig.setHomeSpeedtestPosition(prefs, position)
                    }

                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_left), speedtestButtonPosition == "top_start", useOneUi, bubbleColor) { savePosition("top_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_right), speedtestButtonPosition == "top_end", useOneUi, bubbleColor) { savePosition("top_end") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_left), speedtestButtonPosition == "bottom_start", useOneUi, bubbleColor) { savePosition("bottom_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_right), speedtestButtonPosition == "bottom_end", useOneUi, bubbleColor) { savePosition("bottom_end") }
                }

                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
            } else if (showUploadQueuePositionSettings) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showUploadQueuePositionSettings = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    Text(stringResource(R.string.upload_queue_title), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }

                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    val savePosition = { position: String ->
                        AppConfig.setHomeUploadQueuePosition(prefs, position)
                    }

                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_left), uploadQueueButtonPosition == "top_start", useOneUi, bubbleColor) { savePosition("top_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_top_right), uploadQueueButtonPosition == "top_end", useOneUi, bubbleColor) { savePosition("top_end") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_left), uploadQueueButtonPosition == "bottom_start", useOneUi, bubbleColor) { savePosition("bottom_start") }
                    SettingsRadioItem(stringResource(R.string.appstrings_position_bottom_right), uploadQueueButtonPosition == "bottom_end", useOneUi, bubbleColor) { savePosition("bottom_end") }
                }

                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
            } else {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    Text(stringResource(R.string.settings_page_more_title), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(sizing.spacing(48.dp)))
                }
                Text(stringResource(R.string.appstrings_drag_to_reorder_hint), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = sizing.spacing(24.dp)), textAlign = TextAlign.Center)

                val cardHeight = sizing.component(64.dp)
                val spacing = sizing.spacing(12.dp)
                val reorderState = rememberReorderableDragState(currentOrder, cardHeight, spacing, onOrderChange)

                val shape = oneUiActionButtonShape(useOneUi)
                val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

                Column(
                    modifier = Modifier.reorderableContainer(reorderState),
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    currentOrder.forEach { itemId ->
                        if (itemId == "compass" && !AppConfig.hasCompass.value) return@forEach
                        key(itemId) {
                            ReorderableItemSlot(state = reorderState, item = itemId, shape = shape) { isDragged ->
                                when (itemId) {
                                    "logo" -> DraggableSwitchCard(
                                        stringResource(R.string.appstrings_page_home_logo_settings), showLogo,
                                        {
                                            showLogo = it
                                            AppConfig.setMoreShowLogo(prefs, it)
                                        },
                                        shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                        onSettingsClick = { showLogoSettings = true },
                                        useExternalSlot = true
                                    )
                                    "settings" -> DraggableSwitchCard(
                                        stringResource(R.string.appstrings_settings_title), true, {},
                                        shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                        hideSwitch = true,
                                        useExternalSlot = true
                                    )
                                    "about" -> DraggableSwitchCard(
                                        stringResource(R.string.nav_about), showAbout,
                                        {
                                            showAbout = it
                                            AppConfig.setMoreShowAbout(prefs, it)
                                        },
                                        shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                        useExternalSlot = true
                                    )
                                    "compass" -> DraggableSwitchCard(
                                        stringResource(R.string.nav_compass), showCompass,
                                        {
                                            showCompass = it
                                            AppConfig.setMoreShowCompass(prefs, it)
                                        },
                                        shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                        useExternalSlot = true
                                    )
                                    "nearby" -> DraggableSwitchCard(
                                        stringResource(R.string.bottom_nav_nearby), showNearby,
                                        {
                                            showNearby = it
                                            AppConfig.setMoreShowNearby(prefs, it)
                                        },
                                        shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                        useExternalSlot = true
                                    )
                                    "map" -> DraggableSwitchCard(
                                        stringResource(R.string.bottom_nav_map), showMap,
                                        {
                                            showMap = it
                                            AppConfig.setMoreShowMap(prefs, it)
                                        },
                                        shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                        useExternalSlot = true
                                    )
                                    "trips" -> DraggableSwitchCard(
                                        stringResource(R.string.bottom_nav_trips), showTrips,
                                        {
                                            showTrips = it
                                            AppConfig.setMoreShowTrips(prefs, it)
                                        },
                                        shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                        useExternalSlot = true
                                    )
                                    "fh_map" -> DraggableSwitchCard(
                                        stringResource(R.string.fh_map_title), showFhMap,
                                        {
                                            showFhMap = it
                                            AppConfig.setMoreShowFhMap(prefs, it)
                                        },
                                        shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                        useExternalSlot = true
                                    )
                                    "stats" -> DraggableSwitchCard(
                                        stringResource(R.string.bottom_nav_stats), showStats,
                                        {
                                            showStats = it
                                            AppConfig.setMoreShowStats(prefs, it)
                                        },
                                        shape, border, bubbleColor, useOneUi, Modifier, isDragged, 0f, cardHeight,
                                        useExternalSlot = true
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SimpleSwitchCard(
                        title = stringResource(R.string.appstrings_more_long_press_reorder),
                        showMapLocation = longPressReorder,
                        onLocationChange = {
                            longPressReorder = it
                            AppConfig.setMoreLongPressReorder(prefs, it)
                        },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                    ConfigurableSwitchCard(
                        title = stringResource(R.string.appstrings_home_help_settings),
                        checked = showHelp,
                        onCheckedChange = {
                            showHelp = it
                            AppConfig.setMoreShowHelp(prefs, it)
                        },
                        onSettingsClick = { showHelpPositionSettings = true },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                    ConfigurableSwitchCard(
                        title = stringResource(R.string.speedtests_title),
                        checked = showSpeedtestButton,
                        onCheckedChange = {
                            showSpeedtestButton = it
                            prefs.edit().putBoolean("show_home_speedtests", it).apply()
                        },
                        onSettingsClick = { showSpeedtestPositionSettings = true },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                    ConfigurableSwitchCard(
                        title = stringResource(R.string.upload_queue_title),
                        checked = showUploadQueueButton,
                        onCheckedChange = {
                            showUploadQueueButton = it
                            prefs.edit().putBoolean("show_home_upload_queue", it).apply()
                        },
                        onSettingsClick = { showUploadQueuePositionSettings = true },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                    SimpleSwitchCard(
                        title = stringResource(R.string.appstrings_home_quit_app),
                        showMapLocation = showQuitButton,
                        onLocationChange = {
                            showQuitButton = it
                            AppConfig.setHomeShowQuitButton(prefs, it)
                        },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                }

                Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
                TextButton(onClick = {
                    val currentTabs = AppConfig.bottomNavTabs.value
                    val defaultOrder = AppConfig.allAvailableMoreElements.filter { it == "logo" || it !in currentTabs }
                    onOrderChange(defaultOrder)
                    showLogo = true
                    showAbout = true
                    showHelp = true
                    showCompass = true
                    showNearby = true
                    showMap = true
                    showTrips = true
                    showFhMap = true
                    showSpeedtestButton = true
                    showUploadQueueButton = true
                    showStats = true
                    longPressReorder = true
                    showQuitButton = true
                    AppConfig.setMoreShowLogo(prefs, true)
                    AppConfig.setMoreShowAbout(prefs, true)
                    AppConfig.setMoreShowHelp(prefs, true)
                    AppConfig.setMoreShowCompass(prefs, true)
                    AppConfig.setMoreShowNearby(prefs, true)
                    AppConfig.setMoreShowMap(prefs, true)
                    AppConfig.setMoreShowTrips(prefs, true)
                    AppConfig.setMoreShowFhMap(prefs, true)
                    AppConfig.setMoreShowSpeedtests(prefs, true)
                    AppConfig.setMoreShowStats(prefs, true)
                    AppConfig.setMoreLongPressReorder(prefs, true)
                    AppConfig.setHomeHelpPosition(prefs, AppConfig.DEFAULT_HOME_HELP_POSITION)
                    AppConfig.setHomeSpeedtestPosition(prefs, AppConfig.DEFAULT_HOME_SPEEDTEST_POSITION)
                    AppConfig.setHomeUploadQueuePosition(prefs, AppConfig.DEFAULT_HOME_UPLOAD_QUEUE_POSITION)
                    AppConfig.setHomeShowQuitButton(prefs, true)
                    prefs.edit()
                        .putBoolean("show_home_speedtests", true)
                        .putBoolean("show_home_upload_queue", true)
                        .putString("home_logo_choice", "app")
                        .apply()
                    logoSelectorResetKey++
                }) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(sizing.spacing(8.dp)))
                    Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
            }
        }
    }
}

// === LE SOUS-MENU POUR LA BARRE DE NAVIGATION INFÉRIEURE ===
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomNavSettingsSheet(
    tabs: List<String>,
    onTabsChange: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }
    val sizing = LocalGeoTowerUiStyle.current.sizing

    val safeTabs = remember(tabs) {
        AppConfig.normalizeBottomNavTabs(tabs)
    }
    val currentTabs by rememberUpdatedState(safeTabs)

    val availableToAdd = remember(currentTabs) {
        AppConfig.allAvailableBottomNavTabs.filter { tabId ->
            tabId !in currentTabs && (tabId != "compass" || AppConfig.hasCompass.value)
        }
    }

    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        BackHandler { onBack() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(stringResource(R.string.settings_page_bottom_nav_title), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Text(
                stringResource(R.string.settings_page_bottom_nav_desc),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = sizing.spacing(24.dp)),
                textAlign = TextAlign.Center
            )

            val cardHeight = sizing.component(60.dp)
            val spacing = sizing.spacing(12.dp)
            val reorderState = rememberReorderableDragState(currentTabs, cardHeight, spacing, onTabsChange)

            val shape = oneUiActionButtonShape(useOneUi)
            val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

            // Liste des onglets actifs
            Column(
                modifier = Modifier.reorderableContainer(reorderState),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                currentTabs.forEach { tabId ->
                    key(tabId) {
                        val tabInfo = getBottomNavTabInfo(tabId)
                        ReorderableItemSlot(state = reorderState, item = tabId, shape = shape) { isDragged ->
                            DraggableRemovableTabCard(
                                title = stringResource(tabInfo.titleRes),
                                icon = tabInfo.icon,
                                canDelete = currentTabs.size > 1,
                                onDelete = {
                                    val updated = currentTabs.filter { it != tabId }
                                    onTabsChange(updated)
                                },
                                shape = shape,
                                border = border,
                                bubbleColor = bubbleColor,
                                useOneUi = useOneUi,
                                dragModifier = Modifier,
                                isDragged = isDragged,
                                dragOffset = 0f,
                                cardHeight = cardHeight,
                                useExternalSlot = true
                            )
                        }
                    }
                }

                // Onglet « Plus » fixe à la fin
                Surface(
                    modifier = Modifier.fillMaxWidth().height(cardHeight),
                    shape = shape,
                    border = border,
                    color = if (useOneUi) bubbleColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = sizing.spacing(16.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(sizing.component(20.dp)).padding(end = sizing.spacing(4.dp))
                        )
                        Spacer(Modifier.width(sizing.spacing(8.dp)))
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(sizing.component(22.dp))
                        )
                        Spacer(Modifier.width(sizing.spacing(12.dp)))
                        Text(
                            text = stringResource(R.string.bottom_nav_more),
                            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

            // Section Ajouter un onglet
            if (currentTabs.size < 4 && availableToAdd.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Text(
                    text = stringResource(R.string.appstrings_bottom_nav_add_tab),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp))
                )

                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                    availableToAdd.forEach { tabId ->
                        val tabInfo = getBottomNavTabInfo(tabId)
                        Surface(
                            onClick = {
                                if (currentTabs.size < 4) {
                                    onTabsChange(currentTabs + tabId)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(sizing.component(52.dp)),
                            shape = shape,
                            border = border,
                            color = if (useOneUi) bubbleColor else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = sizing.spacing(16.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = tabInfo.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(sizing.component(20.dp))
                                )
                                Spacer(Modifier.width(sizing.spacing(12.dp)))
                                Text(
                                    text = stringResource(tabInfo.titleRes),
                                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(sizing.component(22.dp))
                                )
                            }
                        }
                    }
                }
            } else if (currentTabs.size >= 4) {
                Text(
                    text = stringResource(R.string.appstrings_bottom_nav_max_reached),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = sizing.spacing(8.dp))
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
            HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            fr.geotower.ui.components.BottomNavOpacityCard(
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )

            val supportsNavRail = LocalGeoTowerAdaptiveInfo.current.supportsSplitPane
            if (supportsNavRail) {
                Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                val currentSide by AppConfig.navRailSide
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    border = border,
                    color = if (useOneUi) bubbleColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(sizing.spacing(16.dp)),
                        verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))
                    ) {
                        Text(
                            text = stringResource(R.string.settings_nav_rail_side_title),
                            style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.settings_nav_rail_side_desc),
                            style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                        ) {
                            val isLeft = currentSide != AppConfig.NAV_RAIL_SIDE_RIGHT
                            FilterChip(
                                selected = isLeft,
                                onClick = { AppConfig.setNavRailSide(prefs, AppConfig.NAV_RAIL_SIDE_LEFT) },
                                label = {
                                    Text(
                                        text = stringResource(R.string.settings_nav_rail_side_left),
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = !isLeft,
                                onClick = { AppConfig.setNavRailSide(prefs, AppConfig.NAV_RAIL_SIDE_RIGHT) },
                                label = {
                                    Text(
                                        text = stringResource(R.string.settings_nav_rail_side_right),
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(onClick = {
                val defaultTabs = listOf("nearby", "map", "trips", "stats")
                onTabsChange(defaultTabs)
                AppConfig.setBottomNavOpacity(prefs, AppConfig.DEFAULT_BOTTOM_NAV_OPACITY)
                if (supportsNavRail) {
                    AppConfig.setNavRailSide(prefs, AppConfig.NAV_RAIL_SIDE_LEFT)
                }
            }) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}

private data class BottomNavTabInfo(
    val id: String,
    val titleRes: Int,
    val icon: ImageVector
)

private fun getBottomNavTabInfo(id: String): BottomNavTabInfo = when (id) {
    "nearby" -> BottomNavTabInfo("nearby", R.string.bottom_nav_nearby, Icons.Default.MyLocation)
    "map" -> BottomNavTabInfo("map", R.string.bottom_nav_map, Icons.Default.Map)
    "trips" -> BottomNavTabInfo("trips", R.string.bottom_nav_trips, Icons.Default.Route)
    "fh_map" -> BottomNavTabInfo("fh_map", R.string.bottom_nav_fh_map, Icons.Default.Timeline)
    "speedtests" -> BottomNavTabInfo("speedtests", R.string.speedtests_title, Icons.Default.Speed)
    "compass" -> BottomNavTabInfo("compass", R.string.nav_compass, Icons.Default.Explore)
    "stats" -> BottomNavTabInfo("stats", R.string.bottom_nav_stats, Icons.Default.BarChart)
    "settings" -> BottomNavTabInfo("settings", R.string.nav_settings, Icons.Default.Settings)
    "about" -> BottomNavTabInfo("about", R.string.nav_about, Icons.Default.Info)
    "help" -> BottomNavTabInfo("help", R.string.appstrings_help_title, Icons.AutoMirrored.Filled.Help)
    else -> BottomNavTabInfo(id, R.string.bottom_nav_more, Icons.Default.MoreHoriz)
}

@Composable
private fun DraggableRemovableTabCard(
    title: String,
    icon: ImageVector,
    canDelete: Boolean,
    onDelete: () -> Unit,
    shape: androidx.compose.ui.graphics.Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    dragModifier: Modifier,
    isDragged: Boolean,
    dragOffset: Float,
    cardHeight: androidx.compose.ui.unit.Dp,
    useExternalSlot: Boolean = false
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val containerColor = if (useOneUi) bubbleColor else MaterialTheme.colorScheme.surfaceVariant
    val elevation = if (isDragged) 8.dp else 0.dp

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .let { base ->
                if (useExternalSlot) base else base.graphicsLayer {
                    translationY = dragOffset
                    scaleX = if (isDragged) 1.03f else 1f
                    scaleY = if (isDragged) 1.03f else 1f
                    shadowElevation = if (isDragged) 16f else 0f
                    this.shape = shape
                    clip = true
                }
            },
        shape = shape,
        border = border,
        color = containerColor,
        shadowElevation = elevation
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = sizing.spacing(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = (if (useExternalSlot) Modifier else Modifier.then(dragModifier))
                    .padding(end = sizing.spacing(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(sizing.component(24.dp))
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(sizing.component(22.dp))
            )
            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
            Text(
                text = title,
                style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (canDelete) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

// === LE SOUS-MENU POUR LE VOLET LATÉRAL (MODE SIMPLIFIÉ) ===
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleDrawerSettingsSheet(
    drawerOrder: List<String>,
    onOrderChange: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    val longPressReorder by AppConfig.simpleDrawerLongPressReorder
    val featureFlags by RemoteFeatureFlags.config
    val sizing = LocalGeoTowerUiStyle.current.sizing

    val safeOrder = remember(drawerOrder, featureFlags) {
        SimpleDrawerPrefs.normalizeOrder(drawerOrder).filter { id ->
            when (id) {
                "emitters" -> featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.NEARBY)
                "map" -> featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.MAP)
                "trips" -> featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.TRIPS)
                "stats" -> featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.STATS)
                "settings" -> featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SETTINGS)
                "help" -> featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.HELP)
                "simple_mode_disable" -> true
                "quit" -> true
                else -> true
            }
        }
    }

    val currentOrder by rememberUpdatedState(safeOrder)

    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        BackHandler { onBack() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(
                    stringResource(R.string.appstrings_page_simple_drawer_settings),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Text(
                stringResource(R.string.appstrings_drag_to_reorder_hint),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = sizing.spacing(24.dp)),
                textAlign = TextAlign.Center
            )

            val cardHeight = sizing.component(64.dp)
            val spacing = sizing.spacing(12.dp)
            val reorderState = rememberReorderableDragState(currentOrder, cardHeight, spacing, onOrderChange)

            val shape = oneUiActionButtonShape(useOneUi)
            val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

            Column(
                modifier = Modifier.reorderableContainer(reorderState),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                currentOrder.forEach { itemId ->
                    key(itemId) {
                        val title = when (itemId) {
                            "emitters" -> stringResource(R.string.nav_near_antennas)
                            "map" -> stringResource(R.string.nav_map)
                            "trips" -> stringResource(R.string.trips_title)
                            "stats" -> stringResource(R.string.nav_statistics)
                            "settings" -> stringResource(R.string.nav_settings)
                            "help" -> stringResource(R.string.nav_help)
                            "simple_mode_disable" -> stringResource(R.string.simple_mode_disable)
                            "quit" -> stringResource(R.string.appstrings_home_quit_app)
                            else -> itemId
                        }

                        val isIndispensable = itemId in SimpleDrawerPrefs.indispensableElements
                        val checked = if (isIndispensable) true else AppConfig.simpleDrawerElementEnabled(itemId)
                        val onCheckedChange: (Boolean) -> Unit = if (isIndispensable) {
                            {}
                        } else {
                            { AppConfig.setSimpleDrawerElementEnabled(prefs, itemId, it) }
                        }

                        ReorderableItemSlot(state = reorderState, item = itemId, shape = shape) { isDragged ->
                            DraggableSwitchCard(
                                title = title,
                                checked = checked,
                                onCheckedChange = onCheckedChange,
                                shape = shape,
                                border = border,
                                bubbleColor = bubbleColor,
                                useOneUi = useOneUi,
                                dragModifier = Modifier,
                                isDragged = isDragged,
                                dragOffset = 0f,
                                height = cardHeight,
                                hideSwitch = isIndispensable,
                                useExternalSlot = true
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                SimpleSwitchCard(
                    title = stringResource(R.string.appstrings_home_long_press_reorder),
                    showMapLocation = longPressReorder,
                    onLocationChange = { AppConfig.setSimpleDrawerLongPressReorder(prefs, it) },
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(onClick = {
                val defaultOrder = SimpleDrawerPrefs.defaultDrawerOrder()
                onOrderChange(defaultOrder)
                AppConfig.setSimpleDrawerLongPressReorder(prefs, true)
                listOf("emitters", "map", "trips", "stats", "help", "quit").forEach {
                    AppConfig.setSimpleDrawerElementEnabled(prefs, it, true)
                }
            }) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}

// === LE SOUS-MENU POUR LA PAGE À PROPOS ===
/**
 * La façon de parcourir la page « À propos », puis ses six parties à afficher ou masquer une par
 * une.
 *
 * Pas de glisser-déposer ici : l'ordre des parties est aussi celui du menu latéral de la page sur
 * grand écran, et il suit le fil de lecture (ce qu'est l'app, ce qui a changé, ce qu'elle fait de
 * vos données, d'où viennent les données, ce qui est installé, qui la développe).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutPageSettingsSheet(
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }

    // Une entrée par partie : le libellé est celui du menu de la page, pour qu'on reconnaisse tout
    // de suite ce qu'on éteint.
    val sectionTitles = listOf(
        R.string.appstrings_about_presentation,
        R.string.appstrings_about_new,
        R.string.appstrings_privacy_category,
        R.string.appstrings_about_sources,
        R.string.appstrings_about_versions_title,
        R.string.appstrings_about_dev
    )
    var sectionsVisible by remember {
        mutableStateOf(AboutPagePrefs.sections.map { it.read(prefs) })
    }
    var scrollingPage by remember { mutableStateOf(AboutPagePrefs.scrolling.read(prefs)) }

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
                    text = stringResource(R.string.appstrings_about),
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
                // En tête, parce que ce choix décide de ce qu'on voit des parties réglées en
                // dessous : tout à la suite, ou une seule à la fois via le menu latéral.
                SimpleSwitchCardWithDesc(
                    title = stringResource(R.string.appstrings_about_scrolling_title),
                    desc = stringResource(R.string.appstrings_about_scrolling_desc),
                    checked = scrollingPage,
                    onCheckedChange = { enabled ->
                        scrollingPage = enabled
                        AboutPagePrefs.scrolling.write(prefs.edit(), enabled).apply()
                    },
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )
                AboutPagePrefs.sections.forEachIndexed { index, section ->
                    SimpleSwitchCard(
                        title = stringResource(sectionTitles[index]),
                        showMapLocation = sectionsVisible[index],
                        onLocationChange = { enabled ->
                            sectionsVisible = sectionsVisible.toMutableList().also { it[index] = enabled }
                            section.write(prefs.edit(), enabled).apply()
                        },
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        useOneUi = useOneUi
                    )
                }
                PageScrollAidsCards(PageScrollPrefs.ABOUT, shape, border, bubbleColor, useOneUi, spacing = 0.dp)
            }

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(
                onClick = {
                    AboutPagePrefs.putDefaults(prefs.edit()).apply()
                    sectionsVisible = AboutPagePrefs.sections.map { it.defaultValue }
                    scrollingPage = AboutPagePrefs.scrolling.defaultValue
                    PageScrollPrefs.Aid.entries.forEach { aid ->
                        PageScrollPrefs.set(prefs, aid, PageScrollPrefs.ABOUT, PageScrollPrefs.defaultEnabled(aid, PageScrollPrefs.ABOUT))
                    }
                }
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangelogPageSettingsSheet(
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }

    var showHeaderStats by remember { mutableStateOf(ChangelogPagePrefs.showHeaderStats.read(prefs)) }
    var expandAllByDefault by remember { mutableStateOf(ChangelogPagePrefs.expandAllByDefault.read(prefs)) }
    var showDates by remember { mutableStateOf(ChangelogPagePrefs.showDates.read(prefs)) }
    var showBadges by remember { mutableStateOf(ChangelogPagePrefs.showBadges.read(prefs)) }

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
                    text = stringResource(R.string.appstrings_changelogs_history_title),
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
                SimpleSwitchCard(
                    title = stringResource(R.string.changelogs_option_show_stats),
                    showMapLocation = showHeaderStats,
                    onLocationChange = { enabled ->
                        showHeaderStats = enabled
                        ChangelogPagePrefs.showHeaderStats.write(prefs.edit(), enabled).apply()
                    },
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )
                SimpleSwitchCard(
                    title = stringResource(R.string.changelogs_option_expand_all),
                    showMapLocation = expandAllByDefault,
                    onLocationChange = { enabled ->
                        expandAllByDefault = enabled
                        ChangelogPagePrefs.expandAllByDefault.write(prefs.edit(), enabled).apply()
                    },
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )
                SimpleSwitchCard(
                    title = stringResource(R.string.changelogs_option_show_dates),
                    showMapLocation = showDates,
                    onLocationChange = { enabled ->
                        showDates = enabled
                        ChangelogPagePrefs.showDates.write(prefs.edit(), enabled).apply()
                    },
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )
                SimpleSwitchCard(
                    title = stringResource(R.string.changelogs_option_show_badges),
                    showMapLocation = showBadges,
                    onLocationChange = { enabled ->
                        showBadges = enabled
                        ChangelogPagePrefs.showBadges.write(prefs.edit(), enabled).apply()
                    },
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )

                PageScrollAidsCards(PageScrollPrefs.CHANGELOGS, shape, border, bubbleColor, useOneUi, spacing = 0.dp)
            }

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(
                onClick = {
                    ChangelogPagePrefs.putDefaults(prefs.edit()).apply()
                    showHeaderStats = ChangelogPagePrefs.showHeaderStats.defaultValue
                    expandAllByDefault = ChangelogPagePrefs.expandAllByDefault.defaultValue
                    showDates = ChangelogPagePrefs.showDates.defaultValue
                    showBadges = ChangelogPagePrefs.showBadges.defaultValue
                    PageScrollPrefs.Aid.entries.forEach { aid ->
                        PageScrollPrefs.set(prefs, aid, PageScrollPrefs.CHANGELOGS, PageScrollPrefs.defaultEnabled(aid, PageScrollPrefs.CHANGELOGS))
                    }
                }
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}

// === COMPOSANT UTILITAIRE POUR TOUS LES GLISSER-DÉPOSER ===
@Composable
fun DraggableSwitchCard(
    title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit,
    shape: androidx.compose.ui.graphics.Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean,
    dragModifier: Modifier, isDragged: Boolean, dragOffset: Float, height: Dp,
    hideSwitch: Boolean = false,
    onSettingsClick: (() -> Unit)? = null,
    highlighted: Boolean = false,
    anchorModifier: Modifier = Modifier,
    useExternalSlot: Boolean = false
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val switchColor = MaterialTheme.colorScheme.primary
    val paleBgColor = if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    val restingColor = if (isDragged) MaterialTheme.colorScheme.surfaceVariant else cardBg
    val highlightColor = MaterialTheme.colorScheme.primaryContainer
    val surfaceColor by animateColorAsState(
        targetValue = if (highlighted) highlightColor else restingColor,
        label = "blockHighlight"
    )

    Surface(
        shape = shape,
        border = border,
        color = surfaceColor,
        shadowElevation = if (useExternalSlot && isDragged) sizing.component(8.dp) else 0.dp,
        modifier = anchorModifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = height)
            .let { base ->
                if (useExternalSlot) base else base
                    .zIndex(if (isDragged) 10f else 0f)
                    .graphicsLayer {
                        translationY = if (isDragged) dragOffset else 0f
                        scaleX = if (isDragged) 1.05f else 1f
                        scaleY = if (isDragged) 1.05f else 1f
                        shadowElevation = if (isDragged) sizing.component(8.dp).toPx() else 0f
                        this.shape = shape
                        clip = true
                    }
                    .then(dragModifier)
            }
    ) {
        Row(modifier = Modifier.padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(8.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.DragHandle, contentDescription = stringResource(R.string.appstrings_move), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(sizing.component(24.dp)))
            Spacer(modifier = Modifier.width(sizing.spacing(16.dp)))
            Text(
                text = title,
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )

            // ✅ AJOUT DE L'ENGRENAGE (S'affiche si on passe une action)
            if (onSettingsClick != null) {
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.appstrings_settings_title),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(sizing.component(20.dp))
                    )
                }
            }

            // --- NOUVEAU : GESTION DU CADENAS VS SWITCH ---
            if (hideSwitch) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(sizing.component(20.dp))
                )
            } else {
                fr.geotower.ui.components.GeoTowerSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    useOneUi = useOneUi,
                    checkedColor = switchColor
                )
            }
        }
    }
}

@Composable
fun ConfigurableSwitchCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onSettingsClick: () -> Unit,
    shape: androidx.compose.ui.graphics.Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val switchColor = MaterialTheme.colorScheme.primary
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent

    Surface(shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(sizing.component(56.dp))
                .padding(start = sizing.spacing(16.dp), end = sizing.spacing(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(sizing.component(40.dp)),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.appstrings_settings_title),
                    modifier = Modifier.size(sizing.component(22.dp))
                )
            }
            Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
            fr.geotower.ui.components.GeoTowerSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                useOneUi = useOneUi,
                checkedColor = switchColor
            )
        }
    }
}
// === LE SOUS-MENU POUR LA PAGE ANTENNES À PROXIMITÉ ===
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbySettingsSheet(
    nearbyOrder: List<String>, onOrderChange: (List<String>) -> Unit,
    showSearch: Boolean, onSearchChange: (Boolean) -> Unit,
    showSuggestions: Boolean, onSuggestionsChange: (Boolean) -> Unit,
    showSites: Boolean, onSitesChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit, // <-- NOUVEAU
    sheetState: SheetState, useOneUi: Boolean, bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(stringResource(R.string.appstrings_page_nearby_settings), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Text(stringResource(R.string.appstrings_drag_to_reorder_hint), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = sizing.spacing(24.dp)), textAlign = TextAlign.Center)

            val shape = oneUiActionButtonShape(useOneUi)
            val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

            // --- 1. LES BLOCS GLISSER/DÉPOSER ---
            ReorderableBlockList(
                order = nearbyOrder,
                blocks = listOf(
                    ConfigurableBlock("search", { stringResource(R.string.appstrings_nearby_search_option) }, showSearch, onSearchChange),
                    ConfigurableBlock("sites", { stringResource(R.string.appstrings_nearby_sites_option) }, showSites, onSitesChange)
                ),
                onOrderChange = onOrderChange,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
            SimpleSwitchCard(
                title = stringResource(R.string.appstrings_nearby_search_suggestions_option),
                showMapLocation = showSuggestions,
                onLocationChange = onSuggestionsChange,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )
            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
            PageScrollAidsCards(PageScrollPrefs.NEARBY, shape, border, bubbleColor, useOneUi)
            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            // --- NOUVEAU : BOUTON RÉINITIALISER L'ORDRE ---
            TextButton(
                onClick = {
                    onOrderChange(listOf("search", "sites"))
                    onSearchChange(true)
                    onSuggestionsChange(true)
                    onSitesChange(true)
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(
                    text = stringResource(R.string.appstrings_reset_to_default),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}

// === LE SOUS-MENU POUR LA PAGE BOUSSOLE ===
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompassSettingsSheet(
    compassOrder: List<String>, onOrderChange: (List<String>) -> Unit,
    showLocation: Boolean, onLocationChange: (Boolean) -> Unit,
    showGps: Boolean, onGpsChange: (Boolean) -> Unit,
    showAccuracy: Boolean, onAccuracyChange: (Boolean) -> Unit,
    onDismiss: () -> Unit, onBack: () -> Unit,
    sheetState: SheetState, useOneUi: Boolean, bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(4.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(stringResource(R.string.appstrings_page_compass_settings), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Text(stringResource(R.string.appstrings_drag_to_reorder_hint), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = sizing.spacing(24.dp)), textAlign = TextAlign.Center)

            val shape = oneUiActionButtonShape(useOneUi)
            val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

            ReorderableBlockList(
                order = compassOrder,
                blocks = listOf(
                    ConfigurableBlock("location", { stringResource(R.string.appstrings_compass_location_option) }, showLocation, onLocationChange),
                    ConfigurableBlock("gps", { stringResource(R.string.appstrings_compass_gps_option) }, showGps, onGpsChange),
                    ConfigurableBlock("accuracy", { stringResource(R.string.appstrings_compass_accuracy_option) }, showAccuracy, onAccuracyChange)
                ),
                onOrderChange = onOrderChange,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi
            )

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
            PageScrollAidsCards(PageScrollPrefs.COMPASS, shape, border, bubbleColor, useOneUi)

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(onClick = {
                onOrderChange(listOf("location", "gps", "accuracy"))
                onLocationChange(true)
                onGpsChange(true)
                onAccuracyChange(true)
            }) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
    }
}
// === LE SOUS-MENU POUR LA CARTE DES ANTENNES ===
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapSettingsSheet(
    showLocation: Boolean, onLocationChange: (Boolean) -> Unit,
    showLocationMarker: Boolean, onLocationMarkerChange: (Boolean) -> Unit,
    showAzimuths: Boolean, onAzimuthsChange: (Boolean) -> Unit,
    keepAzimuthsWhenZoomedOut: Boolean, onKeepAzimuthsWhenZoomedOutChange: (Boolean) -> Unit,
    showAzimuthsCone: Boolean, onAzimuthsConeChange: (Boolean) -> Unit,
    showFhLinks: Boolean = AppConfig.showFhLinks.value,
    onFhLinksChange: (Boolean) -> Unit = { AppConfig.showFhLinks.value = it },
    showZoom: Boolean, onZoomChange: (Boolean) -> Unit,
    showToolbox: Boolean, onToolboxChange: (Boolean) -> Unit,
    showCompass: Boolean, onCompassChange: (Boolean) -> Unit,
    mapRotation: Boolean, onMapRotationChange: (Boolean) -> Unit,
    followOrientation: Boolean, onFollowOrientationChange: (Boolean) -> Unit,
    showScale: Boolean, onScaleChange: (Boolean) -> Unit,
    showAttribution: Boolean, onAttributionChange: (Boolean) -> Unit,
    showSpeedometer: Boolean, onSpeedometerChange: (Boolean) -> Unit,
    measureReconnectOnDelete: Boolean, onMeasureReconnectChange: (Boolean) -> Unit,
    routePreferShortest: Boolean, onRoutePreferShortestChange: (Boolean) -> Unit,
    onDismiss: () -> Unit, onBack: () -> Unit,
    onFiltersClick: (() -> Unit)? = null,
    sheetState: SheetState, useOneUi: Boolean, bubbleColor: Color
) {
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

    SettingsDragLockSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        dragHandle = { SettingsSheetDragHandle() }
    ) {
        MapSettingsContent(
            showLocation = showLocation,
            onLocationChange = onLocationChange,
            showLocationMarker = showLocationMarker,
            onLocationMarkerChange = onLocationMarkerChange,
            showAzimuths = showAzimuths,
            onAzimuthsChange = onAzimuthsChange,
            keepAzimuthsWhenZoomedOut = keepAzimuthsWhenZoomedOut,
            onKeepAzimuthsWhenZoomedOutChange = onKeepAzimuthsWhenZoomedOutChange,
            showAzimuthsCone = showAzimuthsCone,
            onAzimuthsConeChange = onAzimuthsConeChange,
            showFhLinks = showFhLinks,
            onFhLinksChange = onFhLinksChange,
            showZoom = showZoom,
            onZoomChange = onZoomChange,
            showToolbox = showToolbox,
            onToolboxChange = onToolboxChange,
            showCompass = showCompass,
            onCompassChange = onCompassChange,
            mapRotation = mapRotation,
            onMapRotationChange = onMapRotationChange,
            followOrientation = followOrientation,
            onFollowOrientationChange = onFollowOrientationChange,
            showScale = showScale,
            onScaleChange = onScaleChange,
            showAttribution = showAttribution,
            onAttributionChange = onAttributionChange,
            showSpeedometer = showSpeedometer,
            onSpeedometerChange = onSpeedometerChange,
            measureReconnectOnDelete = measureReconnectOnDelete,
            onMeasureReconnectChange = onMeasureReconnectChange,
            routePreferShortest = routePreferShortest,
            onRoutePreferShortestChange = onRoutePreferShortestChange,
            onBack = onBack,
            onFiltersClick = onFiltersClick,
            useOneUi = useOneUi,
            bubbleColor = bubbleColor,
            isSidePane = false
        )
    }
}

@Composable
fun MapSettingsContent(
    showLocation: Boolean, onLocationChange: (Boolean) -> Unit,
    showLocationMarker: Boolean, onLocationMarkerChange: (Boolean) -> Unit,
    showAzimuths: Boolean, onAzimuthsChange: (Boolean) -> Unit,
    keepAzimuthsWhenZoomedOut: Boolean, onKeepAzimuthsWhenZoomedOutChange: (Boolean) -> Unit,
    showAzimuthsCone: Boolean, onAzimuthsConeChange: (Boolean) -> Unit,
    showFhLinks: Boolean = AppConfig.showFhLinks.value,
    onFhLinksChange: (Boolean) -> Unit = { AppConfig.showFhLinks.value = it },
    showZoom: Boolean, onZoomChange: (Boolean) -> Unit,
    showToolbox: Boolean, onToolboxChange: (Boolean) -> Unit,
    showCompass: Boolean, onCompassChange: (Boolean) -> Unit,
    mapRotation: Boolean, onMapRotationChange: (Boolean) -> Unit,
    followOrientation: Boolean, onFollowOrientationChange: (Boolean) -> Unit,
    showScale: Boolean, onScaleChange: (Boolean) -> Unit,
    showAttribution: Boolean, onAttributionChange: (Boolean) -> Unit,
    showSpeedometer: Boolean, onSpeedometerChange: (Boolean) -> Unit,
    measureReconnectOnDelete: Boolean, onMeasureReconnectChange: (Boolean) -> Unit,
    routePreferShortest: Boolean, onRoutePreferShortestChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onFiltersClick: (() -> Unit)? = null,
    useOneUi: Boolean,
    bubbleColor: Color,
    isSidePane: Boolean = false
) {
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val showAnyAzimuths = showAzimuths || showAzimuthsCone
    var showAzimuthSettings by remember { mutableStateOf(false) }
    var showCompassSettings by remember { mutableStateOf(false) }

    fun setAzimuthsVisible(visible: Boolean) {
        if (visible) {
            if (!showAzimuths && !showAzimuthsCone) onAzimuthsChange(true)
        } else {
            onAzimuthsChange(false)
            onAzimuthsConeChange(false)
        }
    }
    val scrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing

    BackHandler {
        when {
            showAzimuthSettings -> showAzimuthSettings = false
            showCompassSettings -> showCompassSettings = false
            else -> onBack()
        }
    }
    Column(
        modifier = Modifier
            .navigationBarsPadding()
            .settingsPopupFadingEdge(scrollState)
            .verticalScroll(scrollState)
            .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
            if (!isSidePane || showAzimuthSettings || showCompassSettings) {
                IconButton(onClick = {
                    when {
                        showAzimuthSettings -> showAzimuthSettings = false
                        showCompassSettings -> showCompassSettings = false
                        else -> onBack()
                    }
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                }
            } else {
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
            Text(
                when {
                    showAzimuthSettings -> stringResource(R.string.appstrings_map_azimuths_option)
                    showCompassSettings -> stringResource(R.string.appstrings_map_compass_option)
                    else -> stringResource(R.string.appstrings_page_map_settings)
                },
                style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            if (isSidePane && !showAzimuthSettings && !showCompassSettings) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.appstrings_close))
                }
            } else {
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }
        }

            val shape = oneUiActionButtonShape(useOneUi)
            val border = if (!useOneUi) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null

            if (showAzimuthSettings) {
                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    SimpleSwitchCard(stringResource(R.string.appstrings_map_azimuth_lines_option), showMapLocation = showAzimuths, onLocationChange = onAzimuthsChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    SimpleSwitchCard(stringResource(R.string.appstrings_keep_azimuths_visible_when_zoomed_out), showMapLocation = keepAzimuthsWhenZoomedOut, onLocationChange = onKeepAzimuthsWhenZoomedOutChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    // Mode faible conso : les cônes sont forcés OFF → on montre le toggle éteint et grisé.
                    SimpleSwitchCard(stringResource(R.string.appstrings_map_azimuth_cones_option), showMapLocation = showAzimuthsCone && !fr.geotower.utils.PowerProfile.isEco, onLocationChange = onAzimuthsConeChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, enabled = !fr.geotower.utils.PowerProfile.isEco)
                }
            } else if (showCompassSettings) {
                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    SimpleSwitchCard(stringResource(R.string.appstrings_map_compass_option), showMapLocation = showCompass, onLocationChange = onCompassChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    SimpleSwitchCard(stringResource(R.string.appstrings_map_compass_rotation_option), showMapLocation = mapRotation, onLocationChange = onMapRotationChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    // Chaque pas de rotation repose toute la carte : le suivi est forcé OFF en mode
                    // faible conso → toggle éteint et grisé, comme pour les cônes d'azimut.
                    SimpleSwitchCard(stringResource(R.string.appstrings_map_compass_follow_option), showMapLocation = followOrientation && !fr.geotower.utils.PowerProfile.isEco, onLocationChange = onFollowOrientationChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi, enabled = !fr.geotower.utils.PowerProfile.isEco)
                }
                if (!fr.geotower.utils.PowerProfile.isEco) {
                    Text(
                        text = stringResource(R.string.appstrings_map_compass_follow_hint),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(12.dp))
                    )
                }
            } else {
                // Accès à l'éditeur des filtres carte par défaut — affiché uniquement quand ce panneau
                // est ouvert depuis les réglages (depuis la carte, les filtres sont déjà via le Menu).
                val onFilters = onFiltersClick
                if (onFilters != null) {
                    NavigationMenuItem(
                        title = stringResource(R.string.appstrings_map_filters_defaults_menu),
                        icon = Icons.Default.FilterList,
                        isSelected = false,
                        isDark = isDark
                    ) { onFilters() }
                    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                }
                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    SimpleSwitchCard(stringResource(R.string.appstrings_map_location_option), showMapLocation = showLocation, onLocationChange = onLocationChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    SimpleSwitchCard(stringResource(R.string.appstrings_map_location_marker_option), showMapLocation = showLocationMarker, onLocationChange = onLocationMarkerChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    ConfigurableSwitchCard(stringResource(R.string.appstrings_map_azimuths_option), showAnyAzimuths, ::setAzimuthsVisible, { showAzimuthSettings = true }, shape, border, bubbleColor, useOneUi)
                    SimpleSwitchCard("Liaisons FH", showMapLocation = showFhLinks, onLocationChange = onFhLinksChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    SimpleSwitchCard(stringResource(R.string.appstrings_map_zoom_option), showMapLocation = showZoom, onLocationChange = onZoomChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    SimpleSwitchCard(stringResource(R.string.appstrings_map_toolbox_option), showMapLocation = showToolbox, onLocationChange = onToolboxChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    if (AppConfig.hasCompass.value) {
                        // L'interrupteur ne pilote que l'affichage du bouton ; la roue dentée ouvre
                        // l'orientation de la carte elle-même (rotation au doigt, suivi du cap).
                        ConfigurableSwitchCard(stringResource(R.string.appstrings_map_compass_option), showCompass, onCompassChange, { showCompassSettings = true }, shape, border, bubbleColor, useOneUi)
                    } else {
                        // Sans capteur de cap, il n'y a ni boussole ni suivi à régler — mais tourner
                        // la carte au doigt reste possible, et le réglage doit rester atteignable.
                        SimpleSwitchCard(stringResource(R.string.appstrings_map_compass_rotation_option), showMapLocation = mapRotation, onLocationChange = onMapRotationChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    }
                    SimpleSwitchCard(stringResource(R.string.appstrings_show_speedometer), showMapLocation = showSpeedometer, onLocationChange = onSpeedometerChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    SimpleSwitchCard(stringResource(R.string.appstrings_map_scale_option), showMapLocation = showScale, onLocationChange = onScaleChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                    SimpleSwitchCard(stringResource(R.string.appstrings_map_attribution_option), showMapLocation = showAttribution, onLocationChange = onAttributionChange, shape = shape, border = border, bubbleColor = bubbleColor, useOneUi = useOneUi)
                }

                Spacer(modifier = Modifier.height(sizing.spacing(20.dp)))
                fr.geotower.ui.components.MapClusterStrengthCard(
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )

                // --- OUTIL DE MESURE : comportement à la suppression d'un trait ---
                Spacer(modifier = Modifier.height(sizing.spacing(20.dp)))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                Text(
                    text = stringResource(R.string.appstrings_measure_tool_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.appstrings_measure_delete_mode_desc),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(4.dp), bottom = sizing.spacing(12.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    SettingsRadioItem(
                        stringResource(R.string.appstrings_measure_delete_independent),
                        !measureReconnectOnDelete,
                        useOneUi,
                        bubbleColor
                    ) { onMeasureReconnectChange(false) }
                    SettingsRadioItem(
                        stringResource(R.string.appstrings_measure_delete_reconnect),
                        measureReconnectOnDelete,
                        useOneUi,
                        bubbleColor
                    ) { onMeasureReconnectChange(true) }
                }

                // --- ITINÉRAIRES : le plus rapide ou le plus court ---
                // Ce choix sert à la mesure « par la route » comme aux trajets planifiés, d'où une
                // section à part de l'outil de mesure. Sans effet à pied : le service y rend le même
                // tracé dans les deux modes.
                Spacer(modifier = Modifier.height(sizing.spacing(20.dp)))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                Text(
                    text = stringResource(R.string.appstrings_routing_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.appstrings_routing_desc),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(4.dp), bottom = sizing.spacing(12.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                    SettingsRadioItem(
                        stringResource(R.string.appstrings_routing_fastest),
                        !routePreferShortest,
                        useOneUi,
                        bubbleColor
                    ) { onRoutePreferShortestChange(false) }
                    SettingsRadioItem(
                        stringResource(R.string.appstrings_routing_shortest),
                        routePreferShortest,
                        useOneUi,
                        bubbleColor
                    ) { onRoutePreferShortestChange(true) }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))
            TextButton(onClick = {
                if (showAzimuthSettings) {
                    onAzimuthsChange(AppConfig.DEFAULT_SHOW_AZIMUTH_LINES)
                    onKeepAzimuthsWhenZoomedOutChange(AppConfig.DEFAULT_KEEP_AZIMUTHS_WHEN_ZOOMED_OUT)
                    onAzimuthsConeChange(AppConfig.DEFAULT_SHOW_AZIMUTH_CONES)
                } else if (showCompassSettings) {
                    onCompassChange(true)
                    onMapRotationChange(AppConfig.DEFAULT_MAP_ROTATION_ENABLED)
                    onFollowOrientationChange(AppConfig.DEFAULT_MAP_FOLLOW_ORIENTATION)
                } else {
                    onLocationChange(true)
                    onLocationMarkerChange(true)
                    onAzimuthsChange(AppConfig.DEFAULT_SHOW_AZIMUTH_LINES)
                    onKeepAzimuthsWhenZoomedOutChange(AppConfig.DEFAULT_KEEP_AZIMUTHS_WHEN_ZOOMED_OUT)
                    onAzimuthsConeChange(AppConfig.DEFAULT_SHOW_AZIMUTH_CONES)
                    onZoomChange(true)
                    onToolboxChange(true)
                    onCompassChange(true)
                    onMapRotationChange(AppConfig.DEFAULT_MAP_ROTATION_ENABLED)
                    onFollowOrientationChange(AppConfig.DEFAULT_MAP_FOLLOW_ORIENTATION)
                    onSpeedometerChange(true)
                    onScaleChange(true)
                    onAttributionChange(true)
                    onMeasureReconnectChange(false)
                    onRoutePreferShortestChange(false)
                }
            }) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_reset_to_default), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(32.dp)).navigationBarsPadding())
        }
}

@Composable
fun SimpleSwitchCard(title: String, showMapLocation: Boolean, onLocationChange: (Boolean) -> Unit, shape: androidx.compose.ui.graphics.Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean, enabled: Boolean = true) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val switchColor = MaterialTheme.colorScheme.primary
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent

    Surface(shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(12.dp)), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            fr.geotower.ui.components.GeoTowerSwitch(
                checked = showMapLocation,
                onCheckedChange = onLocationChange,
                useOneUi = useOneUi,
                enabled = enabled,
                checkedColor = switchColor
            )
        }
    }
}

/** Libellé d'une aide au défilement dans les réglages d'une page. */
@Composable
fun scrollAidOptionLabel(aid: PageScrollPrefs.Aid): String = stringResource(
    when (aid) {
        PageScrollPrefs.Aid.BAR -> R.string.appstrings_page_scrollbar_option
        PageScrollPrefs.Aid.TOP -> R.string.appstrings_page_scroll_top_option
        PageScrollPrefs.Aid.BOTTOM -> R.string.appstrings_page_scroll_bottom_option
    }
)

/** Libellé de l'interrupteur global d'une aide au défilement. */
@Composable
private fun scrollAidAllPagesLabel(aid: PageScrollPrefs.Aid): String = stringResource(
    when (aid) {
        PageScrollPrefs.Aid.BAR -> R.string.appstrings_pages_scrollbar_all_option
        PageScrollPrefs.Aid.TOP -> R.string.appstrings_pages_scroll_top_all_option
        PageScrollPrefs.Aid.BOTTOM -> R.string.appstrings_pages_scroll_bottom_all_option
    }
)

/**
 * Les trois interrupteurs « aides au défilement » d'une page : barre latérale, bouton haut de
 * page, bouton bas de page (voir [PageScrollPrefs]). Les boutons sont indépendants : on peut
 * n'en garder qu'un des deux.
 * À poser dans le menu de réglages de chaque page défilante.
 */
@Composable
fun PageScrollAidsCards(
    page: String,
    shape: androidx.compose.ui.graphics.Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    // 0.dp quand la colonne parente applique déjà un `Arrangement.spacedBy`.
    spacing: Dp = 12.dp
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }
    PageScrollPrefs.Aid.entries.forEachIndexed { index, aid ->
        if (index > 0 && spacing.value > 0f) Spacer(Modifier.height(sizing.spacing(spacing)))
        SimpleSwitchCard(
            title = scrollAidOptionLabel(aid),
            showMapLocation = PageScrollPrefs.isEnabled(aid, page),
            onLocationChange = { PageScrollPrefs.set(prefs, aid, page, it) },
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi
        )
    }
}

/**
 * Même chose que [PageScrollAidsCards], mais au format « interrupteur + libellé » des feuilles
 * qui n'utilisent pas de cartes (couverture théorique, profil altimétrique).
 */
@Composable
fun ScrollAidSwitchRows(
    page: String,
    prefs: SharedPreferences,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    PageScrollPrefs.Aid.entries.forEach { aid ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            fr.geotower.ui.components.GeoTowerSwitch(
                checked = PageScrollPrefs.isEnabled(aid, page),
                onCheckedChange = { PageScrollPrefs.set(prefs, aid, page, it) },
                useOneUi = useOneUi
            )
            Spacer(Modifier.width(sizing.spacing(8.dp)))
            Text(scrollAidOptionLabel(aid))
        }
    }
}

/**
 * Interrupteurs globaux : chacun est coché quand TOUTES les pages ont l'aide correspondante.
 * Les basculer écrit toutes les pages d'un coup, y compris celles qui n'ont pas de réglage
 * dédié ici (Réglages, Aide, Diagnostic, CGU, Photos favorites).
 */
@Composable
fun AllPagesScrollAidsCard(
    shape: androidx.compose.ui.graphics.Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }
    PageScrollPrefs.Aid.entries.forEachIndexed { index, aid ->
        if (index > 0) Spacer(Modifier.height(sizing.spacing(12.dp)))
        SimpleSwitchCard(
            title = scrollAidAllPagesLabel(aid),
            showMapLocation = PageScrollPrefs.allEnabled(aid),
            onLocationChange = { PageScrollPrefs.setAll(prefs, aid, it) },
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi
        )
    }
    Text(
        text = stringResource(R.string.appstrings_pages_scroll_aids_all_desc),
        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = sizing.spacing(6.dp), start = sizing.spacing(4.dp), end = sizing.spacing(4.dp)),
        textAlign = TextAlign.Center
    )
}

/**
 * Les deux relais de découverte réglables : la bulle qui explique la roue dentée d'une page, et le
 * rappel en bas des pages. L'appui long sur un bloc n'a pas d'interrupteur : c'est un geste, il ne
 * s'affiche pas et ne dérange donc personne.
 */
@Composable
fun PageCustomizationDiscoveryCard(
    shape: androidx.compose.ui.graphics.Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }

    SimpleSwitchCard(
        title = stringResource(R.string.page_customization_hints_option),
        showMapLocation = PageCustomizationPrefs.hintsEnabled.value,
        onLocationChange = { PageCustomizationPrefs.setHintsEnabled(prefs, it) },
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi
    )
    Text(
        text = stringResource(R.string.page_customization_hints_option_desc),
        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = sizing.spacing(6.dp), start = sizing.spacing(4.dp), end = sizing.spacing(4.dp)),
        textAlign = TextAlign.Center
    )

    if (PageCustomizationPrefs.hintsEnabled.value && PageCustomizationPrefs.hasSeenHints()) {
        TextButton(onClick = { PageCustomizationPrefs.resetHints(prefs) }) {
            Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(sizing.spacing(8.dp)))
            Text(
                text = stringResource(R.string.page_customization_reset_hints),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    } else {
        Spacer(Modifier.height(sizing.spacing(12.dp)))
    }

    SimpleSwitchCard(
        title = stringResource(R.string.page_customization_footer_option),
        showMapLocation = PageCustomizationPrefs.footerEnabled.value,
        onLocationChange = { PageCustomizationPrefs.setFooterEnabled(prefs, it) },
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi
    )
    Text(
        text = stringResource(R.string.page_customization_footer_option_desc),
        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = sizing.spacing(6.dp), start = sizing.spacing(4.dp), end = sizing.spacing(4.dp)),
        textAlign = TextAlign.Center
    )
}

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
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
private class SettingsSheetScroll(val state: ScrollState) {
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
private fun rememberSettingsSheetScroll(): SettingsSheetScroll {
    val state = rememberScrollState()
    return remember(state) { SettingsSheetScroll(state) }
}

@Composable
private fun ReorderableBlockList(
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
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
            ConfigurableBlock("operators", { stringResource(R.string.appstrings_support_operators_option) }, showOperators, onOperatorsChange)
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
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color,
    highlightBlockId: String? = null,
    // Les sections opérateur du mode simplifié réutilisent cette feuille avec leur propre titre :
    // ce sont les mêmes blocs, mais réglés séparément (cf. EmbeddedSiteBlocksSettingsSheet).
    title: String? = null,
    isCanadaSite: Boolean = fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value == fr.geotower.data.db.DatabaseCountry.CA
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
            ConfigurableBlock("photos", { stringResource(R.string.appstrings_site_photos_and_schemes_option) }, showPhotos, onPhotosChange, onSettingsClick = {
                onDismiss()
                onOpenPhotosSettings()
            }),
            ConfigurableBlock("ids", { stringResource(R.string.appstrings_site_ids_option) }, showIds, onIdsChange),
            ConfigurableBlock("network_ids", { stringResource(R.string.appstrings_site_network_ids_option) }, showNetworkIds, onNetworkIdsChange, isAvailable = !isCanadaSite),
            ConfigurableBlock("open_map", { stringResource(R.string.appstrings_site_open_map_option) }, showOpenMap, onOpenMapChange),
            ConfigurableBlock("elevation_profile", { stringResource(R.string.appstrings_site_elevation_profile_option) }, showElevationProfile, onElevationProfileChange, isAvailable = !isCanadaSite),
            ConfigurableBlock("throughput_calculator", { stringResource(R.string.appstrings_site_throughput_calculator_option) }, showThroughputCalculator, onThroughputCalculatorChange),
            ConfigurableBlock("theoretical_coverage", { stringResource(R.string.appstrings_coverage_button) }, showTheoreticalCoverage, onTheoreticalCoverageChange, isAvailable = !isCanadaSite),
            ConfigurableBlock("nav", { stringResource(R.string.appstrings_site_nav_option) }, showNav, onNavChange),
            ConfigurableBlock("share", { stringResource(R.string.appstrings_site_share_option) }, showShare, onShareChange),
            ConfigurableBlock("dates", { stringResource(R.string.appstrings_site_dates_option) }, showDates, onDatesChange),
            ConfigurableBlock("address", { stringResource(R.string.appstrings_site_address_option) }, showAddress, onAddressChange),
            ConfigurableBlock("status", { stringResource(R.string.appstrings_show_status_option) }, showStatus, onStatusChange, isAvailable = !isCanadaSite, onSettingsClick = {
                onDismiss()
                onOpenStatusSettings()
            }),
            ConfigurableBlock("speedtest", { stringResource(R.string.appstrings_show_speedtest_label) }, showSpeedtest, onSpeedtestChange, isAvailable = !isCanadaSite, onSettingsClick = {
                onDismiss()
                onOpenSpeedtestSettings()
            }),
            ConfigurableBlock("freqs", { stringResource(R.string.appstrings_site_freqs_option) }, showFreqs, onFreqsChange, onSettingsClick = {
                onDismiss()
                onOpenFrequencies()
            }),
            ConfigurableBlock("links", { stringResource(R.string.appstrings_site_links_option) }, showLinks, onLinksChange, isAvailable = !isCanadaSite)
        ),
        onOrderChange = onOrderChange,
        onReset = {
            onOrderChange(SitePagePrefs.defaultOrder)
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
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val bg = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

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
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val bg = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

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
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val bg = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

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
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
                    AppConfig.siteTechnoOrder.value = listOf("5G", "4G", "3G", "2G", "FH")
                    AppConfig.siteFreqOrder5G.value = listOf("26000", "4200", "3500", "2100", "1400", "700")
                    AppConfig.siteFreqOrder4G.value = listOf("2600", "2100", "1800", "900", "800", "700")
                    AppConfig.siteFreqOrder3G.value = listOf("2100", "900")
                    AppConfig.siteFreqOrder2G.value = listOf("1800", "900")
                    prefs.edit()
                        .putString("site_techno_order", "5G,4G,3G,2G,FH")
                        .putString("site_freq_5g_order", "26000,4200,3500,2100,1400,700")
                        .putString("site_freq_4g_order", "2600,2100,1800,900,800,700")
                        .putString("site_freq_3g_order", "2100,900")
                        .putString("site_freq_2g_order", "1800,900")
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
                    saveBool(AppConfig.PREF_PHOTO_CAROUSEL_INFINITE_LOOP, AppConfig.photoCarouselInfiniteLoop, false)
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
