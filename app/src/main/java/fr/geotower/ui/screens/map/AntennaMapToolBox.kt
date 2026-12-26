package fr.geotower.ui.screens.map

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import fr.geotower.R
import fr.geotower.ui.theme.LocalGeoTowerUiStyle

private val ToolboxButtonDiameter = 54.dp
private val ToolboxIconDiameter = 24.dp

@Composable
fun AntennaMapToolBox(
    isToolboxExpanded: Boolean,
    onToggleToolbox: () -> Unit,
    isSearchActive: Boolean,
    onToggleSearch: () -> Unit,
    isMeasuringMode: Boolean,
    onToggleMeasure: () -> Unit,
    isTimeSliderActive: Boolean,
    onToggleTimeSlider: () -> Unit,
    onOpenLayers: () -> Unit,
    onOpenSettings: () -> Unit,
    // Ouvre la liste des trajets. Ce n'est pas un mode qu'on bascule ici : on part sur un écran,
    // et c'est depuis cette liste qu'on ouvre un trajet en édition sur la carte.
    onOpenTrips: () -> Unit = {},
    // Ouvre la page Boussole. Elle a quitté l'accueil par défaut : c'est désormais son accès.
    onOpenCompassPage: () -> Unit = {},
    showSearch: Boolean = true,
    showMeasure: Boolean = true,
    showTrips: Boolean = true,
    showCompassPage: Boolean = true,
    showTimeSlider: Boolean = true,
    showLayers: Boolean = true,
    showSettings: Boolean = true,
    expandLeft: Boolean = false,
    maxExpandedWidth: Dp = Dp.Unspecified
) {
    // Les diametres suivent le reglage de taille d'interface (slider des parametres).
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val buttonDiameter = sizing.component(ToolboxButtonDiameter)
    val iconDiameter = sizing.component(ToolboxIconDiameter)

    // L'animation est gérée en interne par le composant !
    val toolboxRotation by animateFloatAsState(
        targetValue = if (isToolboxExpanded) 180f else 0f,
        animationSpec = tween(350),
        label = "toolboxRotation"
    )

    // Une fonction active alors que la toolbox est repliée : on met en avant le
    // bouton de la toolbox (comme les boutons internes) pour le signaler.
    val hasActiveFunction = isSearchActive || isMeasuringMode || isTimeSliderActive
    val highlightCollapsed = hasActiveFunction && !isToolboxExpanded
    val toolboxAlpha = fr.geotower.utils.AppConfig.floatingUiAlpha
    val toolboxProgress = fr.geotower.utils.AppConfig.floatingUiOpacityProgress

    if (expandLeft) {
        val widthLimitModifier = if (maxExpandedWidth != Dp.Unspecified) {
            Modifier.widthIn(max = maxExpandedWidth)
        } else {
            Modifier
        }
        fr.geotower.ui.components.LiquidGlassSurface(
            modifier = widthLimitModifier.height(buttonDiameter),
            shape = RoundedCornerShape(buttonDiameter / 2f),
            fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = toolboxAlpha),
            useLiveBackdrop = true,
            fallbackShadowElevation = fr.geotower.utils.AppConfig.floatingUiShadowElevation(6.dp),
            fallbackBorder = BorderStroke(1.dp, fr.geotower.utils.AppConfig.floatingUiBorderColor()),
            glassShadowElevation = 6.dp
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedVisibility(
                    visible = isToolboxExpanded,
                    modifier = Modifier.weight(1f, fill = false),
                    enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
                    exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut()
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        if (showSearch) {
                            IconButton(
                                onClick = onToggleSearch,
                                modifier = Modifier
                                    .size(buttonDiameter)
                                    .background(
                                        if (isSearchActive) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        CircleShape
                                    )
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = stringResource(R.string.appstrings_search),
                                    tint = if (isSearchActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconDiameter)
                                )
                            }
                        }
                        if (showMeasure) {
                            IconButton(
                                onClick = onToggleMeasure,
                                modifier = Modifier
                                    .size(buttonDiameter)
                                    .background(if (isMeasuringMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, CircleShape)
                            ) {
                                Icon(
                                    Icons.Default.Straighten,
                                    contentDescription = stringResource(R.string.appstrings_ruler),
                                    tint = if (isMeasuringMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconDiameter)
                                )
                            }
                        }
                        if (showTrips) {
                            IconButton(onClick = onOpenTrips, modifier = Modifier.size(buttonDiameter)) {
                                Icon(
                                    Icons.Default.Route,
                                    contentDescription = stringResource(R.string.trips_title),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconDiameter)
                                )
                            }
                        }
                        if (showCompassPage) {
                            IconButton(onClick = onOpenCompassPage, modifier = Modifier.size(buttonDiameter)) {
                                Icon(
                                    Icons.Default.Explore,
                                    contentDescription = stringResource(R.string.appstrings_compass_title),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconDiameter)
                                )
                            }
                        }
                        if (showTimeSlider) {
                            IconButton(
                                onClick = onToggleTimeSlider,
                                modifier = Modifier
                                    .size(buttonDiameter)
                                    .background(if (isTimeSliderActive) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, CircleShape)
                            ) {
                                Icon(
                                    Icons.Default.History,
                                    contentDescription = stringResource(R.string.appstrings_time_slider),
                                    tint = if (isTimeSliderActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconDiameter)
                                )
                            }
                        }
                        if (showLayers) {
                            IconButton(onClick = onOpenLayers, modifier = Modifier.size(buttonDiameter)) {
                                Icon(Icons.Default.Layers, contentDescription = stringResource(R.string.appstrings_layers), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(iconDiameter))
                            }
                        }
                        if (showSettings) {
                            IconButton(onClick = onOpenSettings, modifier = Modifier.size(buttonDiameter)) {
                                Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.appstrings_settings_title), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(iconDiameter))
                            }
                        }
                        VerticalDivider(
                            modifier = Modifier
                                .height(sizing.component(32.dp))
                                .padding(horizontal = sizing.spacing(4.dp)),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(buttonDiameter)
                        .background(
                            if (highlightCollapsed) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            CircleShape
                        )
                        .clickable { onToggleToolbox() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isToolboxExpanded) Icons.Default.Close else Icons.Default.Build,
                        contentDescription = stringResource(R.string.appstrings_tools),
                        tint = if (highlightCollapsed) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                        modifier = Modifier.size(iconDiameter).rotate(toolboxRotation)
                    )
                }
            }
        }
    } else {
    fr.geotower.ui.components.LiquidGlassSurface(
        modifier = Modifier.width(buttonDiameter),
        shape = RoundedCornerShape(buttonDiameter / 2f),
        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = toolboxAlpha),
        useLiveBackdrop = true,
        fallbackShadowElevation = fr.geotower.utils.AppConfig.floatingUiShadowElevation(6.dp),
        fallbackBorder = BorderStroke(1.dp, fr.geotower.utils.AppConfig.floatingUiBorderColor()),
        glassShadowElevation = 6.dp
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(visible = isToolboxExpanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
                ) {
                    if (showSearch) {
                        IconButton(
                            onClick = onToggleSearch,
                            modifier = Modifier
                                .size(buttonDiameter)
                                .background(
                                    if (isSearchActive) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                    CircleShape
                                )
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = stringResource(R.string.appstrings_search),
                                tint = if (isSearchActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(iconDiameter)
                            )
                        }
                    }
                    if (showMeasure) {
                        IconButton(
                            onClick = onToggleMeasure,
                            modifier = Modifier
                                .size(buttonDiameter)
                                .background(if (isMeasuringMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, CircleShape)
                        ) {
                            Icon(
                                Icons.Default.Straighten,
                                contentDescription = stringResource(R.string.appstrings_ruler),
                                tint = if (isMeasuringMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(iconDiameter)
                            )
                        }
                    }
                    if (showTrips) {
                        IconButton(onClick = onOpenTrips, modifier = Modifier.size(buttonDiameter)) {
                            Icon(
                                Icons.Default.Route,
                                contentDescription = stringResource(R.string.trips_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(iconDiameter)
                            )
                        }
                    }
                    if (showCompassPage) {
                        IconButton(onClick = onOpenCompassPage, modifier = Modifier.size(buttonDiameter)) {
                            Icon(
                                Icons.Default.Explore,
                                contentDescription = stringResource(R.string.appstrings_compass_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(iconDiameter)
                            )
                        }
                    }
                    if (showTimeSlider) {
                        IconButton(
                            onClick = onToggleTimeSlider,
                            modifier = Modifier
                                .size(buttonDiameter)
                                .background(if (isTimeSliderActive) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, CircleShape)
                        ) {
                            Icon(
                                Icons.Default.History,
                                contentDescription = stringResource(R.string.appstrings_time_slider),
                                tint = if (isTimeSliderActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(iconDiameter)
                            )
                        }
                    }
                    if (showLayers) {
                        IconButton(onClick = onOpenLayers, modifier = Modifier.size(buttonDiameter)) {
                            Icon(Icons.Default.Layers, contentDescription = stringResource(R.string.appstrings_layers), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(iconDiameter))
                        }
                    }
                    if (showSettings) {
                        IconButton(onClick = onOpenSettings, modifier = Modifier.size(buttonDiameter)) {
                            Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.appstrings_settings_title), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(iconDiameter))
                        }
                    }
                    HorizontalDivider(modifier = Modifier.width(sizing.component(32.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }
            Box(
                modifier = Modifier
                    .size(buttonDiameter)
                    .background(
                        if (highlightCollapsed) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        CircleShape
                    )
                    .clickable { onToggleToolbox() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isToolboxExpanded) Icons.Default.Close else Icons.Default.Build,
                    contentDescription = stringResource(R.string.appstrings_tools),
                    tint = if (highlightCollapsed) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                    modifier = Modifier.size(iconDiameter).rotate(toolboxRotation)
                )
            }
        }
    }
    }
}
