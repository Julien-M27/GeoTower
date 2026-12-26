package fr.geotower.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import fr.geotower.R
import fr.geotower.services.CarActiveScreen
import fr.geotower.services.CarCommand
import fr.geotower.services.CarLiveContext
import fr.geotower.services.CarPhoneSyncBridge
import fr.geotower.ui.screens.car.CAR_PREF_MAP_THEME_MODE
import fr.geotower.ui.screens.car.CAR_THEME_AUTO
import fr.geotower.ui.screens.car.CAR_THEME_DARK
import fr.geotower.ui.screens.car.CAR_THEME_LIGHT
import fr.geotower.ui.screens.car.formatCarDistance
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapProviderRules
import fr.geotower.utils.PreferenceStores

@Composable
internal fun formatCarLiveSubtitle(context: Context, liveContext: CarLiveContext): String {
    val screenLabel = when (liveContext.screen) {
        CarActiveScreen.HOME -> context.getString(R.string.car_menu_title)
        CarActiveScreen.NEARBY -> context.getString(R.string.car_sites_around_me)
        CarActiveScreen.MAP -> context.getString(R.string.car_menu_map)
        CarActiveScreen.SITE_DETAIL -> context.getString(R.string.car_technical_support)
        CarActiveScreen.TRIPS -> context.getString(R.string.car_menu_trips)
        CarActiveScreen.TRIP_FOLLOW -> context.getString(R.string.car_menu_trips)
        CarActiveScreen.SETTINGS -> context.getString(R.string.car_menu_settings)
    }
    return when (liveContext.screen) {
        CarActiveScreen.TRIP_FOLLOW -> {
            val stepNum = liveContext.activeTripStepNumber
            val total = liveContext.activeTripTotalSteps
            val tripName = liveContext.activeTripName?.takeIf { it.isNotBlank() }
            if (stepNum != null && total != null) {
                val stepSummary = context.getString(R.string.car_trip_step_progress, stepNum, total)
                listOfNotNull(tripName ?: screenLabel, stepSummary).joinToString(" · ")
            } else {
                tripName ?: screenLabel
            }
        }
        CarActiveScreen.MAP,
        CarActiveScreen.SITE_DETAIL -> {
            val site = liveContext.selectedSite
            if (site != null) {
                val supportOrTitle = site.supportIds.firstOrNull()?.let {
                    "${context.getString(R.string.car_technical_support)} n°$it"
                } ?: site.title
                "$screenLabel · $supportOrTitle · ${formatCarDistance(site.distanceMeters)}"
            } else {
                screenLabel
            }
        }
        CarActiveScreen.NEARBY -> {
            val count = liveContext.nearbySiteCount
            if (count != null) "$screenLabel · $count" else screenLabel
        }
        else -> screenLabel
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CarControlSheet(
    navController: NavController,
    liveContext: CarLiveContext,
    onDismiss: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }
    var currentProvider by remember { mutableIntStateOf(MapProviderRules.sanitize(AppConfig.mapProvider.intValue)) }
    var currentIgnStyle by remember { mutableIntStateOf(AppConfig.ignStyle.intValue) }
    var carThemeMode by remember {
        mutableIntStateOf(prefs.getInt(CAR_PREF_MAP_THEME_MODE, CAR_THEME_AUTO))
    }

    fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = sizing.spacing(20.dp))
                .padding(bottom = sizing.spacing(28.dp)),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(sizing.component(24.dp))
                )
                Spacer(modifier = Modifier.width(sizing.spacing(10.dp)))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.car_control_sheet_title),
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatCarLiveSubtitle(context, liveContext),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val selectedSite = liveContext.selectedSite
            if (selectedSite != null) {
                val supportId = selectedSite.supportIds.firstOrNull()
                val detailRoute = if (!supportId.isNullOrBlank()) {
                    "support_detail/${Uri.encode(supportId)}?operator=&fromMap=false"
                } else {
                    "site_detail/${Uri.encode(selectedSite.idAnfr)}"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                ) {
                    Button(
                        onClick = {
                            onDismiss()
                            navController.navigate(detailRoute)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(sizing.component(18.dp)))
                        Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                        Text(stringResource(R.string.car_control_open_site))
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            navController.navigate(detailRoute)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(sizing.component(18.dp)))
                        Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                        Text(stringResource(R.string.car_control_add_photo))
                    }
                }
            }

            val activeTripId = liveContext.activeTripId
            if (!activeTripId.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        navController.navigate("map?tripId=${Uri.encode(activeTripId)}&tripMode=follow")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Route, contentDescription = null, modifier = Modifier.size(sizing.component(18.dp)))
                    Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                    Text(stringResource(R.string.car_control_follow_trip_phone))
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.car_control_track_nearest),
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    fontWeight = FontWeight.Medium
                )
                Switch(
                    checked = liveContext.trackNearest,
                    onCheckedChange = { enabled ->
                        CarPhoneSyncBridge.sendCommand(CarCommand.SetTrackNearest(enabled))
                    }
                )
            }

            Text(
                text = stringResource(R.string.car_control_map_layer),
                style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val layers = listOf(
                Triple(R.string.car_layer_osm, MapProviderRules.OSM, 0),
                Triple(R.string.car_layer_osm_satellite, MapProviderRules.OSM, 2),
                Triple(R.string.car_layer_ign_plan, MapProviderRules.IGN, 0),
                Triple(R.string.car_layer_ign_satellite, MapProviderRules.IGN, 2),
                Triple(R.string.car_layer_opentopo, MapProviderRules.OPEN_TOPO, 0),
                Triple(R.string.car_layer_offline, MapProviderRules.OFFLINE, 0)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(4.dp))
            ) {
                layers.forEach { (labelRes, provider, ignStyle) ->
                    val selected = if (provider == MapProviderRules.IGN || provider == MapProviderRules.OSM) {
                        currentProvider == provider &&
                            (if (ignStyle == 2) currentIgnStyle == 2 else currentIgnStyle != 2)
                    } else {
                        currentProvider == provider
                    }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            currentProvider = provider
                            AppConfig.mapProvider.intValue = provider
                            if (provider == MapProviderRules.IGN || provider == MapProviderRules.OSM) {
                                currentIgnStyle = ignStyle
                                AppConfig.ignStyle.intValue = ignStyle
                            }
                            prefs.edit()
                                .putInt("map_provider", provider)
                                .apply {
                                    if (provider == MapProviderRules.IGN || provider == MapProviderRules.OSM) {
                                        putInt("ign_style", ignStyle)
                                    }
                                }
                                .apply()
                            CarPhoneSyncBridge.sendCommand(CarCommand.RefreshMapConfig)
                        },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }

            Text(
                text = stringResource(R.string.car_control_car_theme),
                style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val themes = listOf(
                CAR_THEME_AUTO to R.string.car_layer_theme_auto,
                CAR_THEME_LIGHT to R.string.car_layer_theme_light,
                CAR_THEME_DARK to R.string.car_layer_theme_dark
            )
            Row(horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                themes.forEach { (mode, labelRes) ->
                    FilterChip(
                        selected = carThemeMode == mode,
                        onClick = {
                            carThemeMode = mode
                            prefs.edit().putInt(CAR_PREF_MAP_THEME_MODE, mode).apply()
                            CarPhoneSyncBridge.sendCommand(CarCommand.RefreshMapConfig)
                        },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
            OutlinedButton(
                onClick = { CarPhoneSyncBridge.sendCommand(CarCommand.RefreshCar) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(sizing.component(18.dp)))
                Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.car_control_refresh_car))
            }
        }
    }
}
