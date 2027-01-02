package fr.geotower.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapUtils
import kotlin.math.cos
import kotlin.math.pow

/**
 * Espacement vertical uniforme entre les badges superposés sur les cartes
 * (légende, compteur de vitesse, échelle, attribution des sources).
 */
val GEO_TOWER_MAP_OVERLAY_SPACING = 6.dp

@Composable
fun MapScaleAndAttribution(
    zoom: Double,
    latitude: Double,
    effectiveProvider: Int,
    ignStyle: Int,
    showScale: Boolean = true,
    showAttribution: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!showScale && !showAttribution) return
    val sizing = LocalGeoTowerUiStyle.current.sizing

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(sizing.spacing(GEO_TOWER_MAP_OVERLAY_SPACING))
    ) {
        if (showScale) {
            GeoTowerMapScaleBar(zoom = zoom, latitude = latitude)
        }

        if (showAttribution) {
            GeoTowerMapAttributionBadge(
                attributionText = MapUtils.MapAttribution.text(effectiveProvider, ignStyle),
                attributionUrl = MapUtils.MapAttribution.url(effectiveProvider, ignStyle),
                showFrenchFlag = effectiveProvider == 0
            )
        }
    }
}

@Composable
fun GeoTowerMapAttributionBadge(
    attributionText: String,
    attributionUrl: String,
    showFrenchFlag: Boolean,
    clickable: Boolean = true,
    modifier: Modifier = Modifier
) {
    val uiStyle = LocalGeoTowerUiStyle.current
    val sizing = uiStyle.sizing
    val uriHandler = LocalUriHandler.current
    val linkColor = if (uiStyle.isDark) Color(0xFF69C0EE) else Color(0xFF005F88)

    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(percent = 50),
        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
        fallbackContentColor = linkColor,
        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
        useLiveBackdrop = true,
        glassContentColor = linkColor,
        glassShadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (clickable) Modifier.clickable { runCatching { uriHandler.openUri(attributionUrl) } }
                    else Modifier
                )
                .padding(
                    horizontal = sizing.spacing(8.dp),
                    vertical = sizing.spacing(4.dp)
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showFrenchFlag) {
                Row(
                    modifier = Modifier.size(
                        width = sizing.component(14.dp),
                        height = sizing.component(10.dp)
                    )
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF002395)))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color.White))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFED2939)))
                }
                Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
            }
            Text(
                text = attributionText,
                fontSize = sizing.text(11.sp),
                color = linkColor
            )
        }
    }
}

@Composable
fun GeoTowerMapScaleBar(
    zoom: Double,
    latitude: Double
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val density = LocalDensity.current
    val maxBarWidthDp = sizing.component(100.dp)
    val maxBarWidthPx = with(density) { maxBarWidthDp.toPx() }
    val rawMetersPerPx = 156543.03392 * cos(latitude.coerceIn(-85.0511, 85.0511) * Math.PI / 180.0) / 2.0.pow(zoom.coerceIn(0.0, 24.0))
    val metersPerPx = if (rawMetersPerPx.isFinite()) rawMetersPerPx.coerceAtLeast(1e-6) else 1.0

    val roundDistances = listOf(
        1, 2, 5, 10, 20, 50, 100, 200, 500,
        1000, 2000, 5000, 10000, 20000, 50000, 100000, 200000, 300000, 500000, 1000000
    )
    val chosenDistance = roundDistances.lastOrNull { (it / metersPerPx) <= maxBarWidthPx } ?: 1
    val actualBarWidthDp = with(density) { (chosenDistance / metersPerPx).toFloat().toDp() }
    val label = if (chosenDistance >= 1000) "${chosenDistance / 1000} km" else "$chosenDistance m"

    val inkColor = MaterialTheme.colorScheme.onSurface

    LiquidGlassSurface(
        shape = RoundedCornerShape(sizing.component(10.dp)),
        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
        fallbackContentColor = inkColor,
        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
        useLiveBackdrop = true,
        glassContentColor = inkColor,
        glassShadowElevation = 4.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(
                horizontal = sizing.spacing(8.dp),
                vertical = sizing.spacing(3.dp)
            )
        ) {
            Text(label, fontSize = sizing.text(10.sp), fontWeight = FontWeight.Bold, color = inkColor)
            Canvas(modifier = Modifier.width(actualBarWidthDp).height(sizing.component(6.dp))) {
                drawLine(inkColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2.dp.toPx())
                drawLine(inkColor, Offset(0f, size.height), Offset(0f, 0f), strokeWidth = 2.dp.toPx())
                drawLine(inkColor, Offset(size.width, size.height), Offset(size.width, 0f), strokeWidth = 2.dp.toPx())
            }
        }
    }
}
