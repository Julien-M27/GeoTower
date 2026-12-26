package fr.geotower.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.geotower.R
import fr.geotower.data.api.RouteApi
import fr.geotower.data.trip.TripPlan
import fr.geotower.data.trip.TripPlanStore
import fr.geotower.data.trip.TripSharing
import fr.geotower.data.trip.formatTripDuration
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.GeoTowerDropdownMenu
import fr.geotower.ui.components.PageScrollEdgeButtons
import fr.geotower.ui.components.formatHistoryDateTime
import fr.geotower.ui.components.formatHistoryDay
import fr.geotower.ui.components.geoTowerLazyListFadingEdge
import fr.geotower.ui.components.pageScrollbar
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.screens.trips.TripSparkline
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.PageScrollPrefs
import fr.geotower.utils.formatSiteDistanceMeters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Filtres disponibles sur l'historique des trajets effectués. */
internal enum class TripHistoryFilter {
    ALL,
    COMPLETED,
    PARTIAL,
    CAR,
    PEDESTRIAN
}

internal fun filterPerformedTrips(
    plans: List<TripPlan>,
    filter: TripHistoryFilter
): List<TripPlan> = plans
    .filter { it.isPerformed() }
    .filter { plan ->
        when (filter) {
            TripHistoryFilter.ALL -> true
            TripHistoryFilter.COMPLETED -> plan.isCompleted()
            TripHistoryFilter.PARTIAL -> !plan.isCompleted()
            TripHistoryFilter.CAR -> plan.profile == RouteApi.PROFILE_CAR
            TripHistoryFilter.PEDESTRIAN -> plan.profile == RouteApi.PROFILE_PEDESTRIAN
        }
    }
    .sortedByDescending { it.completedAtMillis() }

/**
 * Raccourci vers l'historique des trajets effectués, avec son compteur : pendant de
 * [ShareHistoryShortcut] et [NotificationHistoryShortcut].
 */
@Composable
fun TripHistoryShortcut(
    cardShape: Shape,
    cardColor: Color,
    onOpenHistory: () -> Unit
) {
    val context = LocalContext.current
    val safeClick = rememberSafeClick()
    var historyCount by remember { mutableIntStateOf(0) }
    val sizing = LocalGeoTowerUiStyle.current.sizing

    LaunchedEffect(Unit) {
        historyCount = withContext(Dispatchers.IO) {
            TripPlanStore.read(context).count { it.isPerformed() }
        }
    }

    Surface(
        onClick = { safeClick("trip_history_shortcut") { onOpenHistory() } },
        color = cardColor,
        shape = cardShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sizing.spacing(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Route,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.trip_history_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (historyCount == 0) {
                        stringResource(R.string.trip_history_none)
                    } else {
                        pluralStringResource(R.plurals.trip_history_recorded, historyCount, historyCount)
                    },
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Historique des trajets effectués (terminés ou avec au moins une étape visitée), regroupés par
 * jour de réalisation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripHistoryScreen(
    onNavigateBack: () -> Unit,
    onOpenTrip: (TripPlan) -> Unit
) {
    val context = LocalContext.current
    val safeClick = rememberSafeClick()
    val listState = rememberLazyListState()
    var reloadTick by remember { mutableIntStateOf(0) }
    var allPerformed by remember { mutableStateOf<List<TripPlan>?>(null) }
    var activeFilter by rememberSaveable { mutableStateOf(TripHistoryFilter.ALL) }
    var resettingPlan by remember { mutableStateOf<TripPlan?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    val settingsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    BackHandler { safeClick("trip_history_back") { onNavigateBack() } }

    LaunchedEffect(reloadTick) {
        allPerformed = withContext(Dispatchers.IO) {
            TripPlanStore.read(context)
                .filter { it.isPerformed() }
                .sortedByDescending { it.completedAtMillis() }
        }
    }

    val themeMode by AppConfig.themeMode
    val isOled by AppConfig.isOledMode
    val isDark = themeMode == 2 || (themeMode == 0 && isSystemInDarkTheme())
    val pageColor = if (isDark && isOled) Color.Black else MaterialTheme.colorScheme.background
    val cardColor = if (AppConfig.useOneUiDesign) {
        if (isDark) Color(0xFF212121) else MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    }
    val cardShape = if (AppConfig.useOneUiDesign) RoundedCornerShape(24.dp) else RoundedCornerShape(12.dp)
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val distanceUnit = AppConfig.distanceUnit.intValue
    val stepFallback = stringResource(R.string.trips_step_fallback_pattern)

    val loaded = allPerformed
    val visibleItems = remember(loaded, activeFilter) {
        filterPerformedTrips(loaded.orEmpty(), activeFilter)
    }

    Scaffold(
        containerColor = pageColor,
        topBar = {
            GeoTowerBackTopBar(
                title = stringResource(R.string.trip_history_title),
                onBack = { safeClick("trip_history_back") { onNavigateBack() } },
                backgroundColor = pageColor,
                actions = {
                    IconButton(onClick = { showSettingsSheet = true }) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = stringResource(R.string.appstrings_settings_title),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .geoTowerLazyListFadingEdge(listState)
                    .pageScrollbar(PageScrollPrefs.TRIP_HISTORY, listState),
                contentPadding = PaddingValues(
                    start = sizing.spacing(16.dp),
                    top = sizing.spacing(12.dp),
                    end = sizing.spacing(16.dp),
                    bottom = fr.geotower.ui.components.geoTowerBottomContentPadding(
                        defaultBottomPadding = sizing.spacing(16.dp),
                        bottomBarExtraPadding = sizing.spacing(16.dp)
                    )
                ),
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))
            ) {
                if (!loaded.isNullOrEmpty()) {
                    item(key = "header") {
                        Text(
                            text = pluralStringResource(
                                R.plurals.trip_history_recorded,
                                visibleItems.size,
                                visibleItems.size
                            ),
                            style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = sizing.spacing(6.dp))
                        )
                        TripHistoryFilterRow(
                            selected = activeFilter,
                            onSelect = { activeFilter = it }
                        )
                    }
                }

                when {
                    loaded == null -> Unit

                    loaded.isEmpty() -> {
                        item(key = "empty") {
                            TripHistoryEmptyCard(
                                cardColor = cardColor,
                                cardShape = cardShape,
                                title = stringResource(R.string.trip_history_none),
                                description = stringResource(R.string.trip_history_empty_desc)
                            )
                        }
                    }

                    visibleItems.isEmpty() -> {
                        item(key = "empty_filtered") {
                            TripHistoryEmptyCard(
                                cardColor = cardColor,
                                cardShape = cardShape,
                                title = stringResource(R.string.trip_history_empty_filtered),
                                description = null
                            )
                        }
                    }

                    else -> {
                        itemsIndexed(visibleItems, key = { _, item -> item.id }) { index, plan ->
                            val dayLabel = formatHistoryDay(context, plan.completedAtMillis())
                            val previousDayLabel = visibleItems.getOrNull(index - 1)
                                ?.let { formatHistoryDay(context, it.completedAtMillis()) }
                            if (dayLabel != previousDayLabel) {
                                Text(
                                    text = dayLabel,
                                    style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(
                                        top = if (index == 0) 0.dp else sizing.spacing(8.dp),
                                        bottom = sizing.spacing(2.dp)
                                    )
                                )
                            }
                            TripHistoryItemCard(
                                plan = plan,
                                cardColor = cardColor,
                                cardShape = cardShape,
                                distanceUnit = distanceUnit,
                                onOpen = { safeClick("trip_history_open_${plan.id}") { onOpenTrip(plan) } },
                                onExportGpx = {
                                    TripSharing.shareGpx(context, listOf(plan)) { stepIdx ->
                                        String.format(stepFallback, stepIdx + 1)
                                    }
                                },
                                onRequestReset = { resettingPlan = plan }
                            )
                        }
                    }
                }
            }

            PageScrollEdgeButtons(PageScrollPrefs.TRIP_HISTORY, listState)
        }
    }

    resettingPlan?.let { target ->
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { resettingPlan = null },
            title = { Text(stringResource(R.string.trip_history_reset_title)) },
            text = { Text(stringResource(R.string.trip_history_reset_desc)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        safeClick("trip_history_reset_confirm") {
                            TripPlanStore.save(context, target.resetProgress())
                            resettingPlan = null
                            reloadTick++
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.trip_history_reset_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { resettingPlan = null }) {
                    Text(stringResource(R.string.appstrings_cancel))
                }
            }
        )
    }

    if (showSettingsSheet) {
        HistoryPageSettingsSheet(
            title = stringResource(R.string.trip_history_settings_title),
            page = PageScrollPrefs.TRIP_HISTORY,
            options = emptyList(),
            onReset = {},
            onDismiss = { showSettingsSheet = false },
            onBack = { showSettingsSheet = false },
            sheetState = settingsSheetState,
            useOneUi = AppConfig.useOneUiDesign,
            bubbleColor = cardColor
        )
    }
}

@Composable
private fun TripHistoryFilterRow(
    selected: TripHistoryFilter,
    onSelect: (TripHistoryFilter) -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
    ) {
        TripHistoryFilter.entries.forEach { entry ->
            FilterChip(
                selected = selected == entry,
                onClick = { onSelect(entry) },
                label = {
                    Text(
                        text = stringResource(tripHistoryFilterLabel(entry)),
                        fontSize = sizing.text(13.sp)
                    )
                }
            )
        }
    }
}

private fun tripHistoryFilterLabel(filter: TripHistoryFilter): Int = when (filter) {
    TripHistoryFilter.ALL -> R.string.trip_history_filter_all
    TripHistoryFilter.COMPLETED -> R.string.trip_history_filter_completed
    TripHistoryFilter.PARTIAL -> R.string.trip_history_filter_partial
    TripHistoryFilter.CAR -> R.string.trip_history_filter_car
    TripHistoryFilter.PEDESTRIAN -> R.string.trip_history_filter_pedestrian
}

@Composable
private fun TripHistoryEmptyCard(
    cardColor: Color,
    cardShape: Shape,
    title: String,
    description: String?
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = cardShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sizing.spacing(20.dp)),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp))
        ) {
            Text(
                text = title,
                style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                fontWeight = FontWeight.SemiBold
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TripHistoryItemCard(
    plan: TripPlan,
    cardColor: Color,
    cardShape: Shape,
    distanceUnit: Int,
    onOpen: () -> Unit,
    onExportGpx: () -> Unit,
    onRequestReset: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    var menuOpen by remember { mutableStateOf(false) }
    val completed = plan.isCompleted()
    val photosSent = plan.photosSentTotal()

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = cardShape,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sizing.spacing(14.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (plan.steps.size >= 2) {
                TripSparkline(
                    plan = plan,
                    modifier = Modifier.size(sizing.component(56.dp))
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (plan.steps.size >= 2) sizing.spacing(12.dp) else 0.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (plan.profile == RouteApi.PROFILE_PEDESTRIAN) {
                            Icons.Default.DirectionsWalk
                        } else {
                            Icons.Default.DirectionsCar
                        },
                        contentDescription = null,
                        modifier = Modifier.size(sizing.component(18.dp)),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = plan.name.ifBlank { stringResource(R.string.trips_untitled) },
                        style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = sizing.spacing(6.dp))
                    )
                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.size(sizing.component(32.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.trips_actions)
                            )
                        }
                        GeoTowerDropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.trip_history_action_open_map)) },
                                leadingIcon = { Icon(Icons.Default.Route, contentDescription = null) },
                                onClick = { menuOpen = false; onOpen() }
                            )
                            if (plan.steps.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.trip_history_action_export_gpx)) },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    onClick = { menuOpen = false; onExportGpx() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.trip_history_action_reset)) },
                                leadingIcon = { Icon(Icons.Default.RestartAlt, contentDescription = null) },
                                onClick = { menuOpen = false; onRequestReset() }
                            )
                        }
                    }
                }

                Text(
                    text = formatTripHistorySummary(plan, distanceUnit),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = sizing.spacing(2.dp))
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp)),
                    modifier = Modifier.padding(top = sizing.spacing(6.dp))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(sizing.component(14.dp)),
                            tint = if (completed) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(modifier = Modifier.width(sizing.spacing(4.dp)))
                        Text(
                            text = if (completed) {
                                stringResource(R.string.trip_history_status_completed)
                            } else {
                                stringResource(R.string.trip_history_status_partial)
                            },
                            style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                            color = if (completed) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = formatHistoryDateTime(plan.completedAtMillis()),
                        style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (photosSent > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = sizing.spacing(4.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(sizing.component(13.dp)),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(sizing.spacing(4.dp)))
                        Text(
                            text = pluralStringResource(
                                R.plurals.trip_history_photos_sent,
                                photosSent,
                                photosSent
                            ),
                            style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun formatTripHistorySummary(plan: TripPlan, distanceUnit: Int): String {
    val parts = mutableListOf<String>()
    parts += stringResource(R.string.trips_progress, plan.visitedCount(), plan.relevantStepCount())
    val distance = plan.totalDistanceMeters()
    if (distance > 0.0) {
        parts += formatSiteDistanceMeters(distance, distanceUnit)
    }
    val duration = plan.totalDurationSeconds()
    if (duration > 0.0) {
        parts += formatTripDuration(
            seconds = duration,
            hourLabel = stringResource(R.string.trips_duration_hour_short),
            minuteLabel = stringResource(R.string.trips_duration_minute_short)
        )
    }
    return parts.joinToString(" • ")
}
