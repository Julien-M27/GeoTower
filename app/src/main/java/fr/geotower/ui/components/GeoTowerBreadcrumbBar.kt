package fr.geotower.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.GlassEffectMode
import fr.geotower.utils.PowerProfile
import androidx.compose.ui.unit.sp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import fr.geotower.R

data class GeoTowerBreadcrumbItem(
    val label: String,
    val icon: ImageVector? = null,
    val onClick: (() -> Unit)? = null,
    val key: String? = null
)

@Composable
fun GeoTowerBreadcrumbBar(
    items: List<GeoTowerBreadcrumbItem>,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    separatorBeforeKeys: Set<String> = emptySet()
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    if (items.isEmpty()) return

    val scrollState = rememberScrollState()
    val currentItemKey = items.last().resolvedKey

    LaunchedEffect(items.size, currentItemKey, scrollState.maxValue) {
        if (scrollState.maxValue > 0) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    // Coins concentriques : la barre et ses pastilles sont des stades (rayon = moitie de la
    // hauteur), avec la meme marge tout autour.
    val pillShape = RoundedCornerShape(percent = 50)
    val pillMargin = sizing.spacing(7.dp)
    // La cible tactile minimale de Material 3 fixe la hauteur utile des segments. La marge est
    // ajoutee par la fenetre de clipping, pas par le Row defilant : elle reste ainsi symetrique.
    val pillMinHeight = 48.dp

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(6.dp)),
        shape = pillShape,
        fallbackColor = backgroundColor,
        fallbackContentColor = MaterialTheme.colorScheme.onSurface,
        fallbackTonalElevation = 2.dp,
        glassContentColor = MaterialTheme.colorScheme.onSurface,
        glassShadowElevation = 6.dp
    ) {
    // La fenêtre de défilement est elle-même une pastille, à l'intérieur de la pastille
        // extérieure. En mode Dépoli / Liquid Glass, les bords gauche/droit appliquent un flou
        // progressif horizontal (Android 13+), un fondu doux et un léger reflet optique de verre.
        val glassMode = AppConfig.glassEffectMode
        val isDark = LocalGeoTowerUiStyle.current.isDark
        val useGlassEdges = glassMode != GlassEffectMode.OFF && PowerProfile.richAnimations
        val isLiquidGlass = glassMode == GlassEffectMode.LIQUID_GLASS
        val edgeFadeWidth = sizing.spacing(28.dp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(pillMargin)
                .clip(pillShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (useGlassEdges) {
                            Modifier
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                    val fadePx = edgeFadeWidth.toPx()
                                    val leftStrength = (scrollState.value.toFloat() / fadePx).coerceIn(0f, 1f)
                                    val rightStrength = ((scrollState.maxValue - scrollState.value).toFloat() / fadePx).coerceIn(0f, 1f)
                                    renderEffect = buildHorizontalProgressiveBlurEffect(
                                        widthPx = size.width,
                                        fadeWidthPx = fadePx,
                                        leftStrength = leftStrength,
                                        rightStrength = rightStrength,
                                        withChroma = isLiquidGlass
                                    )
                                }
                                .drawWithContent {
                                    drawContent()
                                    val fadePx = edgeFadeWidth.toPx()
                                    val leftAlpha = (scrollState.value.toFloat() / fadePx).coerceIn(0f, 1f)
                                    if (leftAlpha > 0.01f) {
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color.Black.copy(alpha = 1f - leftAlpha * 0.85f),
                                                    Color.Black
                                                ),
                                                startX = 0f,
                                                endX = fadePx
                                            ),
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                                    val rightAlpha = ((scrollState.maxValue - scrollState.value).toFloat() / fadePx).coerceIn(0f, 1f)
                                    if (rightAlpha > 0.01f) {
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color.Black,
                                                    Color.Black.copy(alpha = 1f - rightAlpha * 0.85f)
                                                ),
                                                startX = size.width - fadePx,
                                                endX = size.width
                                            ),
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                                }
                        } else {
                            Modifier
                        }
                    )
                    .horizontalScroll(scrollState),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sizing.spacing(4.dp))
            ) {
                items.forEachIndexed { index, item ->
                    if (index > 0) {
                        if (item.resolvedKey in separatorBeforeKeys) {
                            Text(
                                text = "/",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                fontSize = sizing.text(18.sp),
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(sizing.component(16.dp))
                            )
                        }
                    }

                    val isCurrent = index == items.lastIndex || item.onClick == null
                    val segmentColor = when {
                        isCurrent && isLiquidGlass -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)
                        isCurrent -> MaterialTheme.colorScheme.primaryContainer
                        isLiquidGlass -> (if (isDark) Color.White else Color.White).copy(alpha = if (isDark) 0.12f else 0.56f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                    }
                    val segmentBorder = if (isLiquidGlass) {
                        BorderStroke(
                            0.75.dp,
                            liquidGlassPillRimBrush(
                                isDark = isDark,
                                alphaScale = if (isCurrent) 0.85f else 0.52f
                            )
                        )
                    } else {
                        null
                    }
                    val segmentContentColor = if (isCurrent) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val segmentModifier = Modifier.heightIn(min = pillMinHeight)

                    if (item.onClick != null) {
                        Surface(
                            onClick = item.onClick,
                            modifier = segmentModifier,
                            color = segmentColor,
                            contentColor = segmentContentColor,
                            shape = pillShape,
                            border = segmentBorder,
                            tonalElevation = if (isCurrent || isLiquidGlass) 0.dp else 1.dp
                        ) {
                            BreadcrumbContent(
                                item = item,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = sizing.spacing(11.dp), vertical = sizing.spacing(8.dp))
                            )
                        }
                    } else {
                        Surface(
                            modifier = segmentModifier,
                            color = segmentColor,
                            contentColor = segmentContentColor,
                            shape = pillShape,
                            border = segmentBorder,
                            tonalElevation = if (isCurrent || isLiquidGlass) 0.dp else 1.dp
                        ) {
                            BreadcrumbContent(
                                item = item,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = sizing.spacing(11.dp), vertical = sizing.spacing(8.dp))
                            )
                        }
                    }
                }
            }

            // Reflets spéculaires Liquid Glass sur les bords gauche/droit lors du défilement
            if (isLiquidGlass && useGlassEdges) {
                val leftEdgeAlpha = (scrollState.value.toFloat() / 64f).coerceIn(0f, 1f)
                val rightEdgeAlpha = ((scrollState.maxValue - scrollState.value).toFloat() / 64f).coerceIn(0f, 1f)
                val rimGlow = if (isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.72f)
                if (leftEdgeAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0f to rimGlow.copy(alpha = rimGlow.alpha * leftEdgeAlpha),
                                    0.08f to Color.Transparent
                                )
                            )
                    )
                }
                if (rightEdgeAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.92f to Color.Transparent,
                                    1f to rimGlow.copy(alpha = rimGlow.alpha * rightEdgeAlpha)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Suppress("RestrictedApi")
@Composable
fun GeoTowerNavigationBreadcrumbBar(
    navController: NavController,
    currentItem: GeoTowerBreadcrumbItem,
    currentRouteKeys: Set<String>,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    impliedParentItems: List<GeoTowerBreadcrumbItem> = emptyList(),
    onBackStackItemClick: () -> Unit = {}
) {
    val backStack by navController.currentBackStack.collectAsState()
    val labels = rememberGeoTowerBreadcrumbLabels()
    val rootTabKeys = setOf("emitters", "map", "trips", "stats", "more")
    val stackItems = backStack
        .mapNotNull { entry ->
            entry.toGeoTowerBreadcrumbItem(labels) {
                onBackStackItemClick()
                while (navController.currentBackStackEntry != null &&
                    navController.currentBackStackEntry?.id != entry.id
                ) {
                    if (!navController.popBackStack()) break
                }
            }
        }
        .filter { item ->
            if (AppConfig.isBottomNavActive() && item.key == "home") false else true
        }
        .let { items ->
            if (AppConfig.isBottomNavActive()) {
                val lastRootTabIndex = items.indexOfLast { it.resolvedKey in rootTabKeys }
                if (lastRootTabIndex > 0) items.subList(lastRootTabIndex, items.size) else items
            } else {
                items
            }
        }
        .toMutableList()

    while (stackItems.lastOrNull()?.resolvedKey in currentRouteKeys) {
        stackItems.removeAt(stackItems.lastIndex)
    }

    val current = currentItem.copy(onClick = null)
    val breadcrumbItems = if (impliedParentItems.isNotEmpty()) {
        impliedParentItems + current
    } else {
        if (stackItems.lastOrNull()?.resolvedKey != current.resolvedKey) {
            stackItems.add(current)
        }
        stackItems
    }

    GeoTowerBreadcrumbBar(
        items = breadcrumbItems,
        modifier = modifier,
        backgroundColor = backgroundColor
    )
}

/**
 * Fil d'ariane commun aux deux volets d'une vue fractionnée.
 *
 * Les éléments de [leftItems] décrivent le parcours du volet gauche, ceux de [rightItems] le
 * contenu du volet droit. Un séparateur « / » rend la frontière entre les deux volets explicite,
 * tout en conservant le comportement cliquable habituel de chaque étape.
 */
@Composable
fun GeoTowerSplitNavigationBreadcrumbBar(
    leftItems: List<GeoTowerBreadcrumbItem>,
    rightItems: List<GeoTowerBreadcrumbItem>,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainer
) {
    if (leftItems.isEmpty() || rightItems.isEmpty()) return

    val splitRightItems = rightItems.mapIndexed { index, item ->
        item.copy(
            onClick = if (index == rightItems.lastIndex) null else item.onClick,
            key = "split-right-$index-${item.resolvedKey}"
        )
    }
    val separatorKey = splitRightItems.first().resolvedKey

    GeoTowerBreadcrumbBar(
        items = leftItems + splitRightItems,
        modifier = modifier,
        backgroundColor = backgroundColor,
        separatorBeforeKeys = setOf(separatorKey)
    )
}

@Composable
private fun BreadcrumbContent(
    item: GeoTowerBreadcrumbItem,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.SemiBold
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        item.icon?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(sizing.component(16.dp))
            )
            Spacer(modifier = Modifier.width(sizing.spacing(5.dp)))
        }
        Text(
            text = item.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = sizing.text(13.sp),
            fontWeight = fontWeight
        )
    }
}

@Composable
private fun rememberGeoTowerBreadcrumbLabels(): GeoTowerBreadcrumbLabels {
    return GeoTowerBreadcrumbLabels(
        home = stringResource(R.string.help_topic_title_home),
        map = stringResource(R.string.nav_map),
        emitters = stringResource(R.string.nav_near_antennas),
        compass = stringResource(R.string.nav_compass),
        stats = stringResource(R.string.nav_statistics),
        statsMap = stringResource(R.string.nav_stats_map),
        settings = stringResource(R.string.nav_settings),
        about = stringResource(R.string.nav_about),
        diagnostic = stringResource(R.string.appstrings_diagnostic_title),
        support = stringResource(R.string.appstrings_support_detail_title),
        site = stringResource(R.string.appstrings_site_detail_title),
        elevationProfile = stringResource(R.string.appstrings_elevation_profile_title),
        throughputCalculator = stringResource(R.string.appstrings_throughput_calculator_title),
        theoreticalCoverage = stringResource(R.string.appstrings_coverage_button),
        frequencyReference = stringResource(R.string.appstrings_frequency_reference_title),
        speedtests = stringResource(R.string.appstrings_speedtests_all_title),
        uploadHistory = stringResource(R.string.appstrings_upload_history_title),
        shareHistory = stringResource(R.string.share_history_title),
        notificationHistory = stringResource(R.string.notification_history_title),
        histories = stringResource(R.string.histories_title),
        departmentStats = stringResource(R.string.department_stats_title),
        radio = stringResource(R.string.appstrings_radio_share_radio_title),
        trips = stringResource(R.string.bottom_nav_trips),
        more = stringResource(R.string.bottom_nav_more)
    )
}

private data class GeoTowerBreadcrumbLabels(
    val home: String,
    val map: String,
    val emitters: String,
    val compass: String,
    val stats: String,
    val statsMap: String,
    val settings: String,
    val about: String,
    val diagnostic: String,
    val support: String,
    val site: String,
    val elevationProfile: String,
    val throughputCalculator: String,
    val theoreticalCoverage: String,
    val frequencyReference: String,
    val speedtests: String,
    val uploadHistory: String,
    val shareHistory: String,
    val notificationHistory: String,
    val histories: String,
    val departmentStats: String,
    val radio: String,
    val trips: String,
    val more: String
)

private val GeoTowerBreadcrumbItem.resolvedKey: String
    get() = key ?: label

private fun NavBackStackEntry.toGeoTowerBreadcrumbItem(
    labels: GeoTowerBreadcrumbLabels,
    onClick: () -> Unit
): GeoTowerBreadcrumbItem? {
    val route = destination.route ?: return null
    if (route.substringBefore('?') == "map") {
        val isStatsMap = !arguments?.getString("statsFilterId").isNullOrBlank() ||
            !arguments?.getString("adminArea").isNullOrBlank()
        return if (isStatsMap) {
            GeoTowerBreadcrumbItem(labels.statsMap, Icons.Default.BarChart, onClick, "map_stats")
        } else {
            GeoTowerBreadcrumbItem(labels.map, Icons.Default.Map, onClick, "map")
        }
    }
    return when (route) {
        "home" -> GeoTowerBreadcrumbItem(labels.home, Icons.Default.Home, onClick, "home")
        "emitters" -> GeoTowerBreadcrumbItem(labels.emitters, Icons.Default.MyLocation, onClick, "emitters")
        "trips" -> GeoTowerBreadcrumbItem(labels.trips, Icons.Default.Route, onClick, "trips")
        "more" -> GeoTowerBreadcrumbItem(labels.more, Icons.Default.MoreHoriz, onClick, "more")
        "compass" -> GeoTowerBreadcrumbItem(labels.compass, Icons.Default.Explore, onClick, "compass")
        "stats" -> GeoTowerBreadcrumbItem(labels.stats, Icons.Default.BarChart, onClick, "stats")
        "stats/frequencies/{tech}" -> {
            val tech = arguments?.getString("tech")?.takeIf { it.isNotBlank() }
            val label = if (tech != null) "${labels.stats} ($tech)" else labels.stats
            GeoTowerBreadcrumbItem(label, Icons.Default.BarChart, onClick, "stats/frequencies/$tech")
        }
        "stats/departments" -> GeoTowerBreadcrumbItem(labels.departmentStats, Icons.Default.BarChart, onClick, "stats/departments")
        "stats/departments/{deptCode}" -> GeoTowerBreadcrumbItem(
            arguments?.getString("deptCode")?.takeIf { it.isNotBlank() } ?: labels.departmentStats,
            Icons.Default.BarChart,
            onClick,
            "stats/departments/detail"
        )
        "settings?section={section}&target_map={targetMapFilename}" -> GeoTowerBreadcrumbItem(labels.settings, Icons.Default.Settings, onClick, "settings")
        "about" -> GeoTowerBreadcrumbItem(labels.about, Icons.Default.Home, onClick, "about")
        "diagnostic" -> GeoTowerBreadcrumbItem(labels.diagnostic, Icons.Default.Info, onClick, "diagnostic")
        "photo_upload_history" -> GeoTowerBreadcrumbItem(labels.uploadHistory, Icons.Default.History, onClick, "photo_upload_history")
        "share_history" -> GeoTowerBreadcrumbItem(labels.shareHistory, Icons.Default.History, onClick, "share_history")
        "notification_history" -> GeoTowerBreadcrumbItem(labels.notificationHistory, Icons.Default.History, onClick, "notification_history")
        "histories" -> GeoTowerBreadcrumbItem(labels.histories, Icons.Default.History, onClick, "histories")
        "support_detail/{id}?operator={operator}&fromMap={fromMap}&photoDraftId={photoDraftId}",
        "support_detail/{id}?operator={operator}&fromMap={fromMap}&photoDraftId={photoDraftId}&expand={expand}" ->
            GeoTowerBreadcrumbItem(labels.support, Icons.Default.VerticalAlignTop, onClick, "support_detail")
        "site_detail/{id}" -> GeoTowerBreadcrumbItem(labels.site, Icons.Default.Tag, onClick, "site_detail")
        "site_detail_from_map/{id}" -> GeoTowerBreadcrumbItem(labels.site, Icons.Default.Tag, onClick, "site_detail_from_map")
        "elevation_profile/{id}" -> GeoTowerBreadcrumbItem(labels.elevationProfile, Icons.Default.Terrain, onClick, "elevation_profile")
        "throughput_calculator/{id}",
        "throughput_calculator/{id}?cfg={cfg}" ->
            GeoTowerBreadcrumbItem(labels.throughputCalculator, Icons.Default.Speed, onClick, "throughput_calculator")
        "theoretical_coverage/{id}" -> GeoTowerBreadcrumbItem(labels.theoreticalCoverage, Icons.Default.Map, onClick, "theoretical_coverage")
        "frequency_reference" -> GeoTowerBreadcrumbItem(labels.frequencyReference, Icons.Default.WifiTethering, onClick, "frequency_reference")
        "site_speedtests?siteId={siteId}&anfrCode={anfrCode}&operator={operator}&market={market}&mcc={mcc}&mnc={mnc}" -> GeoTowerBreadcrumbItem(labels.speedtests, Icons.Default.Timer, onClick, "site_speedtests")
        "radio_site_detail/{stationId}/{supportId}" -> GeoTowerBreadcrumbItem(labels.radio, Icons.Default.VerticalAlignTop, onClick, "radio_site_detail")
        else -> null
    }
}

/**
 * Shader AGSL (Android 13+) de flou progressif horizontal (avec légère dispersion chromatique
 * et courbure optique sur les bords en mode Liquid Glass) pour le fil d'Ariane.
 */
private const val HORIZONTAL_PROGRESSIVE_BLUR_AGSL = """
    uniform shader uContent;
    uniform float uWidth;
    uniform float uFadeWidth;
    uniform float uLeftStrength;
    uniform float uRightStrength;
    uniform float uChroma;

    half4 main(float2 fragCoord) {
        float x = fragCoord.x;
        float leftT = clamp(1.0 - x / max(uFadeWidth, 1.0), 0.0, 1.0) * uLeftStrength;
        float rightT = clamp(1.0 - (uWidth - x) / max(uFadeWidth, 1.0), 0.0, 1.0) * uRightStrength;
        float strength = max(leftT, rightT);

        // Sortie rapide pour le centre parfaitement net
        if (strength <= 0.02) {
            return uContent.eval(fragCoord);
        }

        float dir = leftT >= rightT ? -1.0 : 1.0;
        float bend = strength * strength;
        float r = bend * 10.0;
        float warp = dir * bend * uChroma * 4.5;
        float ca = dir * bend * uChroma * 1.4;

        float maxX = max(uWidth - 1.0, 0.0);
        float sx = clamp(x + warp, 0.0, maxX);
        float rx = clamp(sx + ca, 0.0, maxX);
        float bx = clamp(sx - ca, 0.0, maxX);

        half4 base = uContent.eval(float2(sx, fragCoord.y)) * 0.28;
        base += uContent.eval(float2(clamp(sx - r, 0.0, maxX), fragCoord.y)) * 0.16;
        base += uContent.eval(float2(clamp(sx + r, 0.0, maxX), fragCoord.y)) * 0.16;
        base += uContent.eval(float2(sx, fragCoord.y - r * 0.6)) * 0.10;
        base += uContent.eval(float2(sx, fragCoord.y + r * 0.6)) * 0.10;
        base += uContent.eval(float2(clamp(sx - r * 0.7, 0.0, maxX), fragCoord.y - r * 0.5)) * 0.05;
        base += uContent.eval(float2(clamp(sx + r * 0.7, 0.0, maxX), fragCoord.y - r * 0.5)) * 0.05;
        base += uContent.eval(float2(clamp(sx - r * 0.7, 0.0, maxX), fragCoord.y + r * 0.5)) * 0.05;
        base += uContent.eval(float2(clamp(sx + r * 0.7, 0.0, maxX), fragCoord.y + r * 0.5)) * 0.05;

        if (uChroma > 0.01) {
            half rCol = uContent.eval(float2(rx, fragCoord.y)).r;
            half bCol = uContent.eval(float2(bx, fragCoord.y)).b;
            base = half4(clamp(mix(base.r, rCol, 0.55), 0.0, base.a), base.g, clamp(mix(base.b, bCol, 0.55), 0.0, base.a), base.a);
        }
        return base;
    }
"""

private data class HorizontalBlurCacheKey(
    val widthBucket: Int,
    val fadeBucket: Int,
    val qLeft: Float,
    val qRight: Float,
    val withChroma: Boolean
)

private val horizontalBlurCache = android.util.LruCache<HorizontalBlurCacheKey, RenderEffect>(16)

private fun buildHorizontalProgressiveBlurEffect(
    widthPx: Float,
    fadeWidthPx: Float,
    leftStrength: Float,
    rightStrength: Float,
    withChroma: Boolean
): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    if (!widthPx.isFinite() || !fadeWidthPx.isFinite() || widthPx < 2f || fadeWidthPx <= 0f) return null
    val qLeft = ((leftStrength.coerceIn(0f, 1f)) * 4f).toInt() / 4f
    val qRight = ((rightStrength.coerceIn(0f, 1f)) * 4f).toInt() / 4f
    if (qLeft <= 0f && qRight <= 0f) return null
    val key = HorizontalBlurCacheKey(
        widthBucket = (widthPx / 32f).toInt(),
        fadeBucket = (fadeWidthPx / 8f).toInt(),
        qLeft = qLeft,
        qRight = qRight,
        withChroma = withChroma
    )
    horizontalBlurCache.get(key)?.let { return it }
    return try {
        val shader = RuntimeShader(HORIZONTAL_PROGRESSIVE_BLUR_AGSL)
        shader.setFloatUniform("uWidth", widthPx)
        shader.setFloatUniform("uFadeWidth", fadeWidthPx)
        shader.setFloatUniform("uLeftStrength", qLeft)
        shader.setFloatUniform("uRightStrength", qRight)
        shader.setFloatUniform("uChroma", if (withChroma) 1f else 0f)
        AndroidRenderEffect.createRuntimeShaderEffect(shader, "uContent").asComposeRenderEffect().also {
            horizontalBlurCache.put(key, it)
        }
    } catch (_: Throwable) {
        null
    }
}
