package fr.geotower.ui.screens.help

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.geotower.data.db.DatabaseCountry
import fr.geotower.data.db.DatabaseCountryStore
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.OperatorColorSpec
import fr.geotower.utils.OperatorColors

internal enum class HelpVisual(val id: String) {
    Home("home"),
    Nearby("nearby"),
    Map("map"),
    Support("support"),
    Site("site"),
    Elevation("elevation"),
    Throughput("throughput"),
    Photos("photos"),
    Share("share"),
    Stats("stats"),
    Trips("trips"),
    Speedtests("speedtests"),
    Settings("settings"),
    Data("data"),
    About("about")
}

internal fun helpVisualHeight(visual: HelpVisual, compact: Boolean): Dp {
    return when (visual) {
        HelpVisual.Home -> if (compact) 310.dp else 320.dp
        HelpVisual.Map -> if (compact) 250.dp else 270.dp
        else -> if (compact) 235.dp else 250.dp
    }
}

@Composable
internal fun HelpVisualMockupContent(
    visual: HelpVisual,
    useOneUi: Boolean,
    softShape: androidx.compose.ui.graphics.Shape
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val mockupBackground = if (useOneUi) {
        MaterialTheme.colorScheme.background.copy(alpha = 0.68f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompact = maxWidth < 420.dp
        val mockupHeight = sizing.component(helpVisualHeight(visual, isCompact))
        val mockupPadding = sizing.spacing(12.dp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(mockupHeight)
                .clip(softShape)
                .background(mockupBackground)
                .padding(mockupPadding)
        ) {
            when (visual) {
                HelpVisual.Home -> HomeVisual(isCompact)
                HelpVisual.Nearby -> NearbyVisual(isCompact)
                HelpVisual.Map -> MapVisual()
                HelpVisual.Support -> SupportVisual()
                HelpVisual.Site -> SiteVisual()
                HelpVisual.Elevation -> ElevationVisual()
                HelpVisual.Throughput -> ThroughputVisual()
                HelpVisual.Photos -> PhotosVisual()
                HelpVisual.Share -> ShareVisual()
                HelpVisual.Stats -> StatsVisual()
                HelpVisual.Trips -> TripsVisual()
                HelpVisual.Speedtests -> SpeedtestsVisual()
                HelpVisual.Settings -> SettingsVisual(isCompact)
                HelpVisual.Data -> DataVisual()
                HelpVisual.About -> AboutVisual(isCompact)
            }
        }
    }
}

@Composable
internal fun HelpVisualMarker(number: Int, modifier: Modifier = Modifier.size(24.dp), fontSize: Int = 12) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = number.toString(),
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = sizing.text(fontSize.sp),
                lineHeight = sizing.text(fontSize.sp),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = sizing.textStyle(MaterialTheme.typography.labelSmall).copy(
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
        }
    }
}

// --- Shared wireframe building blocks ---

@Composable
private fun MarkerBadge(number: Int, modifier: Modifier = Modifier) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    HelpVisualMarker(number = number, modifier = modifier.size(sizing.component(20.dp)), fontSize = 11)
}

@Composable
private fun WireLine(
    widthFraction: Float = 1f,
    height: Dp = 6.dp,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(color)
    )
}

@Composable
private fun MockupCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    corner: Dp = 12.dp,
    border: BorderStroke? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(corner),
        color = color,
        border = border
    ) {
        Box(modifier = Modifier.fillMaxSize(), content = content)
    }
}

@Composable
private fun MockupIconButton(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
    iconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    size: Dp = 28.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(size * 0.56f))
        }
    }
}

@Composable
private fun MockupChip(
    label: String? = null,
    icon: ImageVector? = null,
    selected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
    val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier.height(22.dp),
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
            }
            if (label != null) {
                Text(label, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = fg, lineHeight = 10.sp)
            }
        }
    }
}

@Composable
private fun MockupSearchBar(
    markerNumber: Int? = null,
    trailingIcon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(30.dp),
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(14.dp))
            Box(modifier = Modifier.weight(1f)) {
                WireLine(widthFraction = 0.65f, height = 6.dp, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.35f))
            }
            if (trailingIcon != null) {
                Icon(trailingIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(14.dp))
            }
            if (markerNumber != null) {
                MarkerBadge(markerNumber)
            }
        }
    }
}

private fun countryOperatorsForMockup(country: DatabaseCountry): List<OperatorColorSpec> {
    return when (country) {
        DatabaseCountry.FR -> OperatorColors.metro
        DatabaseCountry.CA -> OperatorColors.canada.take(4)
    }
}

private fun supportOperatorsForMockup(country: DatabaseCountry): List<OperatorColorSpec> {
    val ops = countryOperatorsForMockup(country)
    return when (country) {
        DatabaseCountry.FR -> listOfNotNull(
            ops.firstOrNull { it.key == OperatorColors.ORANGE_KEY },
            ops.firstOrNull { it.key == OperatorColors.FREE_KEY }
        ).ifEmpty { ops.take(2) }
        DatabaseCountry.CA -> ops.take(2)
    }
}

// --- 1. HOME ---

@Composable
private fun HomeVisual(compact: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val surfaceVar = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // 1: Status banner (base / réseau / serveur)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            shape = RoundedCornerShape(10.dp),
            color = primaryContainer.copy(alpha = 0.88f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(13.dp))
                Box(modifier = Modifier.weight(1f)) {
                    WireLine(0.68f, 5.dp, MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.45f))
                }
                MarkerBadge(1)
            }
        }

        val shortcuts = listOf(
            Icons.Default.MyLocation to true,
            Icons.Default.Map to false,
            Icons.Default.Explore to false,
            Icons.Default.BarChart to false,
            Icons.Default.Route to false,
            Icons.Default.Settings to false
        )

        if (compact) {
            // Smartphone layout: centered "GeoTower" title + stacked full-width buttons + bottom About + corner Help FAB
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "GeoTower",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(0.86f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        shortcuts.forEachIndexed { idx, (icon, highlight) ->
                            HomeShortcutPill(icon = icon, highlight = highlight, showMarker = idx == 0)
                        }
                    }

                    // About link + version at bottom center
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        WireLine(0.24f, 5.dp, primary.copy(alpha = 0.55f))
                        WireLine(0.16f, 4.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))
                    }
                }

                // 3: Floating Help button in corner
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    shape = RoundedCornerShape(12.dp),
                    color = primaryContainer.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Help, contentDescription = null, tint = primary, modifier = Modifier.size(13.dp))
                        MarkerBadge(3)
                    }
                }
            }
        } else {
            // Side-by-side layout on wide screens: left title/about/help, right 2-col grid of buttons
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(0.38f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("GeoTower", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = primary)
                    Spacer(Modifier.height(10.dp))
                    WireLine(0.55f, 5.dp, primary.copy(alpha = 0.5f))
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = primaryContainer.copy(alpha = 0.92f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Help, contentDescription = null, tint = primary, modifier = Modifier.size(13.dp))
                            MarkerBadge(3)
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(0.62f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    shortcuts.chunked(2).forEachIndexed { rowIdx, pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEachIndexed { colIdx, (icon, highlight) ->
                                Box(modifier = Modifier.weight(1f)) {
                                    HomeShortcutPill(icon = icon, highlight = highlight, showMarker = rowIdx == 0 && colIdx == 0)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeShortcutPill(icon: ImageVector, highlight: Boolean, showMarker: Boolean) {
    val bg = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val fg = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp),
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
            Box(modifier = Modifier.weight(1f)) {
                WireLine(0.55f, 5.dp, fg.copy(alpha = 0.45f))
            }
            if (showMarker) MarkerBadge(2)
        }
    }
}

// --- 2. NEARBY ---

@Composable
private fun NearbyVisual(compact: Boolean) {
    val activeCountry = DatabaseCountryStore.activeCountryState.value
    val sampleOp = countryOperatorsForMockup(activeCountry).firstOrNull()?.label ?: "Orange"

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            modifier = Modifier
                .weight(if (compact) 1f else 0.55f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1: Search bar
            MockupSearchBar(markerNumber = 1, trailingIcon = Icons.Default.Info, modifier = Modifier.fillMaxWidth())

            // 2: Quick suggestions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MockupChip("5G", selected = true)
                MockupChip(sampleOp)
                MockupChip("Pylône")
                Spacer(Modifier.weight(1f))
                MarkerBadge(2)
            }

            // 3: Result cards
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                repeat(3) { idx ->
                    MockupCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.CellTower, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                WireLine(0.7f, 6.dp)
                                WireLine(0.45f, 4.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                            }
                            if (idx == 0) MarkerBadge(3) else MockupChip("350 m")
                        }
                    }
                }
            }
        }

        // Split screen right preview on wide screens
        if (!compact) {
            MockupCard(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(26.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                    ) {
                        Box(Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                            WireLine(0.6f, 6.dp, MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f))
                        }
                    }
                    WireLine(0.85f, 6.dp)
                    WireLine(0.65f, 5.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MockupChip("4G", selected = true)
                        MockupChip("5G", selected = true)
                    }
                }
            }
        }
    }
}

// --- 3. MAP (Canvas with streets, azimuth sectors, clusters, FH link) ---

@Composable
private fun MapVisual() {
    val activeCountry = DatabaseCountryStore.activeCountryState.value
    val mapBg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
    val roadColor = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.14f)
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(mapBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle road network
            drawLine(roadColor, Offset(0f, h * 0.35f), Offset(w, h * 0.28f), strokeWidth = 5f)
            drawLine(roadColor, Offset(w * 0.18f, 0f), Offset(w * 0.44f, h), strokeWidth = 6f)
            drawLine(roadColor, Offset(w * 0.68f, 0f), Offset(w * 0.58f, h), strokeWidth = 4f)
            drawLine(roadColor, Offset(0f, h * 0.72f), Offset(w, h * 0.68f), strokeWidth = 5f)

            // FH microwave link (dashed line between 2 sites)
            val siteA = Offset(w * 0.32f, h * 0.56f)
            val siteB = Offset(w * 0.62f, h * 0.64f)
            drawLine(
                color = secondary.copy(alpha = 0.8f),
                start = siteA,
                end = siteB,
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )

            // Azimuth sectors on siteA
            val sectorRadius = 42f
            listOf(-30f, 90f, 210f).forEach { angle ->
                drawArc(
                    color = primary.copy(alpha = 0.26f),
                    startAngle = angle - 22f,
                    sweepAngle = 44f,
                    useCenter = true,
                    topLeft = Offset(siteA.x - sectorRadius, siteA.y - sectorRadius),
                    size = Size(sectorRadius * 2, sectorRadius * 2)
                )
            }
            drawCircle(primary, radius = 9f, center = siteA)
            drawCircle(Color.White, radius = 3.5f, center = siteA)

            // Site B marker
            drawCircle(tertiary, radius = 8f, center = siteB)
            drawCircle(Color.White, radius = 3f, center = siteB)

            // Cluster circle
            val clusterPos = Offset(w * 0.48f, h * 0.38f)
            drawCircle(primary.copy(alpha = 0.85f), radius = 14f, center = clusterPos)

            // User GPS position
            val gpsPos = Offset(w * 0.46f, h * 0.78f)
            drawCircle(primary.copy(alpha = 0.2f), radius = 16f, center = gpsPos)
            drawCircle(primary, radius = 6f, center = gpsPos)
        }

        // 1: Top header row (Back/Share on left, centered title pill, Compass + Tune/Toolbox on right)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MockupIconButton(Icons.Default.Share, size = 26.dp, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WireLine(0.28f, 6.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                MockupIconButton(Icons.Default.Explore, size = 26.dp, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                MockupIconButton(Icons.Default.Tune, size = 26.dp, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                MarkerBadge(1)
            }
        }

        // Top-left stacked circular buttons under header: Country (FR/CA) & 2D/3D
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 42.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(26.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(activeCountry.code, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = primary)
                }
            }
            Surface(
                modifier = Modifier.size(26.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("3D", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // 2: Marker badge near antenna sectors
        MarkerBadge(
            2,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 76.dp, y = (-6).dp)
        )

        // 3: Bottom-right controls (Zoom +, Zoom -, GPS)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.End
        ) {
            MockupIconButton(Icons.Default.Add, size = 24.dp, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
            MockupIconButton(Icons.Default.Remove, size = 24.dp, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MarkerBadge(3)
                MockupIconButton(Icons.Default.MyLocation, size = 26.dp, containerColor = MaterialTheme.colorScheme.primaryContainer, iconColor = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

// --- 4. SUPPORT ---

@Composable
private fun SupportVisual() {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Mini-map + physical summary at top
        Row(modifier = Modifier.fillMaxWidth().height(54.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f))
            ) {
                Icon(Icons.Default.CellTower, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.Center).size(18.dp))
            }

            // 1: Physical support summary card
            MockupCard(
                modifier = Modifier.weight(0.64f).fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WireLine(0.75f, 6.dp)
                        WireLine(0.55f, 4.dp)
                        MockupChip("32 m", selected = true)
                    }
                    MarkerBadge(1)
                }
            }
        }

        // 3: Full-width stacked action buttons (Open map, Navigate, Share)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f).height(26.dp),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Map, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    WireLine(0.45f, 4.dp, MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.5f))
                }
            }
            Surface(
                modifier = Modifier.weight(1f).height(26.dp),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Navigation, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    WireLine(0.45f, 4.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f))
                }
            }
            MockupIconButton(Icons.Default.Share, size = 26.dp)
            MarkerBadge(3)
        }

        // 2: Attached operators/sites cards
        val supportOperators = supportOperatorsForMockup(DatabaseCountryStore.activeCountryState.value)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            supportOperators.forEachIndexed { idx, opSpec ->
                MockupCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(opSpec.colorArgb)))
                        Text(opSpec.label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        MockupChip("4G")
                        MockupChip("5G")
                        Spacer(Modifier.weight(1f))
                        if (idx == 0) MarkerBadge(2)
                    }
                }
            }
        }
    }
}

// --- 5. SITE ---

@Composable
private fun SiteVisual() {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1: Operator banner & status
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                Box(modifier = Modifier.weight(1f)) {
                    WireLine(0.55f, 7.dp, MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.55f))
                }
                MockupChip("4G", selected = true)
                MockupChip("5G", selected = true)
                MarkerBadge(1)
            }
        }

        // 2: Frequencies, azimuths & eNB/gNB block
        MockupCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MockupChip("700 MHz")
                        MockupChip("3500 MHz", selected = true)
                    }
                    MarkerBadge(2)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    WireLine(0.45f, 5.dp)
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().height(22.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("eNB / gNB", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }

        // 3: Tools row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MockupIconButton(Icons.Default.Timeline)
            MockupIconButton(Icons.Default.Speed)
            MockupIconButton(Icons.Default.Share)
            MockupIconButton(Icons.Default.Settings)
            MarkerBadge(3)
        }
    }
}

// --- 6. ELEVATION (Canvas terrain + line of sight + Fresnel) ---

@Composable
private fun ElevationVisual() {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val terrainColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
    val terrainStroke = MaterialTheme.colorScheme.tertiary

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1: Route header
        MockupCard(
            modifier = Modifier.fillMaxWidth().height(30.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = null, tint = primary, modifier = Modifier.size(13.dp))
                Box(modifier = Modifier.weight(1f)) {
                    WireLine(0.75f, 4.dp, MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.4f))
                }
                Icon(Icons.Default.CellTower, contentDescription = null, tint = primary, modifier = Modifier.size(13.dp))
                MarkerBadge(1)
            }
        }

        // 2: Terrain + Fresnel graph
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val w = size.width
                val h = size.height

                val userPos = Offset(w * 0.06f, h * 0.62f)
                val towerBase = Offset(w * 0.92f, h * 0.56f)
                val towerTop = Offset(w * 0.92f, h * 0.24f)

                // Terrain profile curve
                val terrainPath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.65f)
                    cubicTo(w * 0.22f, h * 0.72f, w * 0.35f, h * 0.48f, w * 0.52f, h * 0.52f)
                    cubicTo(w * 0.70f, h * 0.56f, w * 0.80f, h * 0.75f, w, h * 0.55f)
                    lineTo(w, h)
                    close()
                }
                drawPath(terrainPath, color = terrainColor)

                val terrainLine = Path().apply {
                    moveTo(0f, h * 0.65f)
                    cubicTo(w * 0.22f, h * 0.72f, w * 0.35f, h * 0.48f, w * 0.52f, h * 0.52f)
                    cubicTo(w * 0.70f, h * 0.56f, w * 0.80f, h * 0.75f, w, h * 0.55f)
                }
                drawPath(terrainLine, color = terrainStroke, style = Stroke(width = 3f, cap = StrokeCap.Round))

                // Fresnel zone arc
                val fresnelPath = Path().apply {
                    moveTo(userPos.x, userPos.y)
                    quadraticTo(w * 0.5f, h * 0.14f, towerTop.x, towerTop.y)
                    quadraticTo(w * 0.5f, h * 0.68f, userPos.x, userPos.y)
                }
                drawPath(
                    fresnelPath,
                    color = secondary.copy(alpha = 0.55f),
                    style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                )

                // Direct line of sight
                drawLine(primary, userPos, towerTop, strokeWidth = 3f)

                // User dot & tower
                drawCircle(primary, radius = 6f, center = userPos)
                drawLine(primary, towerBase, towerTop, strokeWidth = 4f, cap = StrokeCap.Round)
                drawCircle(primary, radius = 5f, center = towerTop)
            }
            MarkerBadge(2, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
        }

        // 3: Recalculate / later buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f).height(28.dp),
                shape = RoundedCornerShape(999.dp),
                color = primary.copy(alpha = 0.85f)
            ) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    WireLine(0.4f, 5.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f))
                }
            }
            Surface(
                modifier = Modifier.weight(1f).height(28.dp),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    WireLine(0.55f, 5.dp)
                }
            }
            MarkerBadge(3)
        }
    }
}

// --- 7. THROUGHPUT ---

@Composable
private fun ThroughputVisual() {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1: Tech & profile chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MockupChip("4G", selected = true)
            MockupChip("5G", selected = true)
            MockupChip("Projets")
            Spacer(Modifier.weight(1f))
            MarkerBadge(1)
        }

        // 2: Bands list + 3: Optimal distance mini-map
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MockupCard(modifier = Modifier.weight(0.54f).fillMaxHeight()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("MIMO / QAM", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MarkerBadge(2)
                    }
                    listOf(0.85f, 0.6f, 0.4f).forEach { frac ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            WireLine(0.45f, 4.dp)
                            WireLine(frac, 7.dp, primary.copy(alpha = 0.72f))
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width * 0.5f, size.height * 0.52f)
                    val r = size.minDimension * 0.34f
                    drawCircle(primary.copy(alpha = 0.16f), radius = r, center = center)
                    drawCircle(primary, radius = r, center = center, style = Stroke(width = 2.5f))
                    drawCircle(secondary, radius = 6f, center = center)
                    drawCircle(primary, radius = 4f, center = Offset(center.x + r * 0.6f, center.y - r * 0.3f))
                }
                MarkerBadge(3, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp))
            }
        }
    }
}

// --- 8. PHOTOS ---

@Composable
private fun PhotosVisual() {
    val primary = MaterialTheme.colorScheme.primary
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1: Photo carousel preview
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Stylized tower silhouette in photo
                drawLine(primary.copy(alpha = 0.7f), Offset(w * 0.5f, h * 0.18f), Offset(w * 0.42f, h * 0.85f), strokeWidth = 5f)
                drawLine(primary.copy(alpha = 0.7f), Offset(w * 0.5f, h * 0.18f), Offset(w * 0.58f, h * 0.85f), strokeWidth = 5f)
                drawLine(primary.copy(alpha = 0.5f), Offset(w * 0.45f, h * 0.5f), Offset(w * 0.55f, h * 0.5f), strokeWidth = 4f)
                drawCircle(primary, radius = 8f, center = Offset(w * 0.5f, h * 0.18f))
            }
            MarkerBadge(1, modifier = Modifier.align(Alignment.TopStart).padding(8.dp))
        }

        // 2: Fullscreen + 3: Upload SignalQuest
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.height(30.dp),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Fullscreen, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    MarkerBadge(2)
                }
            }
            Surface(
                modifier = Modifier.weight(1f).height(30.dp),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
            ) {
                Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    WireLine(0.45f, 5.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                    Spacer(Modifier.width(6.dp))
                    MarkerBadge(3)
                }
            }
        }
    }
}

// --- 9. SHARE ---

@Composable
private fun ShareVisual() {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1: Checkboxes list
        MockupCard(modifier = Modifier.weight(0.42f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    WireLine(0.55f, 6.dp)
                    MarkerBadge(1)
                }
                repeat(4) { idx ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            modifier = Modifier.size(14.dp),
                            shape = RoundedCornerShape(4.dp),
                            color = if (idx < 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            if (idx < 3) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(2.dp))
                        }
                        WireLine(0.75f, 5.dp)
                    }
                }
            }
        }

        // 2: Generated preview + 3: Share/Copy/PDF actions
        Column(modifier = Modifier.weight(0.58f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MockupCard(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        WireLine(0.5f, 7.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                        MarkerBadge(2)
                    }
                    WireLine(0.8f, 5.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MockupChip("4G", selected = true)
                        MockupChip("5G", selected = true)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MockupIconButton(Icons.Default.ContentCopy)
                MockupIconButton(Icons.Default.PictureAsPdf)
                MockupIconButton(Icons.Default.Share, containerColor = MaterialTheme.colorScheme.primary, iconColor = MaterialTheme.colorScheme.onPrimary)
                MarkerBadge(3)
            }
        }
    }
}

// --- 10. STATS (NEW) ---

@Composable
private fun StatsVisual() {
    val activeCountry = DatabaseCountryStore.activeCountryState.value
    val statsOperators = countryOperatorsForMockup(activeCountry)
    val barFractions = listOf(0.90f, 0.72f, 0.64f, 0.55f)
    val primary = MaterialTheme.colorScheme.primary
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 2: Temporary filters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MockupChip(if (activeCountry == DatabaseCountry.CA) "QC / ON" else "Dept 75", selected = true)
            MockupChip("5G")
            Spacer(Modifier.weight(1f))
            MarkerBadge(2)
        }

        // 1: Clickable operator bars
        MockupCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.BarChart, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    MarkerBadge(1)
                }
                statsOperators.forEachIndexed { idx, opSpec ->
                    val frac = barFractions.getOrElse(idx) { 0.5f }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WireLine(0.18f, 5.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(opSpec.colorArgb).copy(alpha = 0.85f))
                        )
                    }
                }
            }
        }

        // 3: Open filtered map button
        Surface(
            modifier = Modifier.fillMaxWidth().height(28.dp),
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(Icons.Default.Map, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                WireLine(0.45f, 5.dp, MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.55f))
                Spacer(Modifier.width(6.dp))
                MarkerBadge(3)
            }
        }
    }
}

// --- 11. TRIPS (NEW) ---

@Composable
private fun TripsVisual() {
    val primary = MaterialTheme.colorScheme.primary
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1: Waypoints list connected by route line
        MockupCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val x = 14f
                    drawLine(primary.copy(alpha = 0.5f), Offset(x, 16f), Offset(x, size.height - 16f), strokeWidth = 4f)
                    listOf(0.18f, 0.50f, 0.82f).forEach { yf ->
                        drawCircle(primary, radius = 8f, center = Offset(x, size.height * yf))
                        drawCircle(Color.White, radius = 3.5f, center = Offset(x, size.height * yf))
                    }
                }
                Column(
                    modifier = Modifier.fillMaxSize().padding(start = 26.dp),
                    verticalArrangement = Arrangement.SpaceAround
                ) {
                    repeat(3) {
                        WireLine(0.7f, 6.dp)
                    }
                }
                MarkerBadge(1, modifier = Modifier.align(Alignment.TopEnd))
            }
        }

        // 2: Live tracking pace & remaining time
        Surface(
            modifier = Modifier.fillMaxWidth().height(28.dp),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Route, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(14.dp))
                Box(modifier = Modifier.weight(1f)) {
                    WireLine(0.6f, 6.dp, MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.45f))
                }
                MarkerBadge(2)
            }
        }

        // 3: Pause/Resume & arrival photo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MockupIconButton(Icons.Default.Pause, containerColor = MaterialTheme.colorScheme.primaryContainer, iconColor = MaterialTheme.colorScheme.onPrimaryContainer)
            Surface(
                modifier = Modifier.weight(1f).height(28.dp),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    WireLine(0.5f, 5.dp)
                }
            }
            MarkerBadge(3)
        }
    }
}

// --- 12. SPEEDTESTS (NEW) ---

@Composable
private fun SpeedtestsVisual() {
    val primary = MaterialTheme.colorScheme.primary
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1: OCR screenshot import
        Surface(
            modifier = Modifier.fillMaxWidth().height(30.dp),
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("OCR", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(6.dp))
                WireLine(0.45f, 5.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f))
                Spacer(Modifier.width(6.dp))
                MarkerBadge(1)
            }
        }

        // 2: Extracted speeds + EXIF GPS
        MockupCard(modifier = Modifier.weight(0.55f).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                    MockupChip("EXIF GPS", selected = true)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                    Text("DL / UL / Ping", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    WireLine(0.35f, 6.dp, primary.copy(alpha = 0.7f))
                }
                MarkerBadge(2)
            }
        }

        // 3: Map thumbnails & journal
        Row(modifier = Modifier.weight(0.45f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MockupCard(
                modifier = Modifier.weight(0.45f).fillMaxHeight(),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(primary.copy(alpha = 0.8f), topLeft = Offset(18f, 16f), size = Size(22f, 22f), cornerRadius = CornerRadius(6f, 6f))
                    drawRoundRect(primary.copy(alpha = 0.6f), topLeft = Offset(size.width * 0.58f, size.height * 0.42f), size = Size(20f, 20f), cornerRadius = CornerRadius(6f, 6f))
                }
            }
            MockupCard(modifier = Modifier.weight(0.55f).fillMaxHeight()) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        WireLine(0.8f, 5.dp)
                        WireLine(0.6f, 5.dp)
                    }
                    MarkerBadge(3)
                }
            }
        }
    }
}

// --- 13. SETTINGS ---

@Composable
private fun SettingsVisual(compact: Boolean) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!compact) {
            // 1: Lateral sections rail on wide screen
            MockupCard(modifier = Modifier.weight(0.30f).fillMaxHeight(), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        WireLine(0.5f, 6.dp)
                        MarkerBadge(1)
                    }
                    repeat(4) { idx ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(20.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = if (idx == 0) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        ) {
                            Box(Modifier.padding(horizontal = 6.dp), contentAlignment = Alignment.CenterStart) {
                                WireLine(0.75f, 5.dp)
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(if (compact) 1f else 0.70f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (compact) {
                MockupSearchBar(markerNumber = 1, modifier = Modifier.fillMaxWidth())
            }
            // 2: Section cards / quick preferences
            MockupCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WireLine(0.6f, 6.dp)
                        WireLine(0.4f, 4.dp)
                    }
                    Surface(modifier = Modifier.width(28.dp).height(16.dp), shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primary) {}
                    MarkerBadge(2)
                }
            }

            // 3: Pages customization
            MockupCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WireLine(0.7f, 6.dp)
                        WireLine(0.5f, 4.dp)
                    }
                    MarkerBadge(3)
                }
            }
        }
    }
}

// --- 14. DATA ---

@Composable
private fun DataVisual() {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1: Database download card with progress bar
        MockupCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Box(Modifier.weight(1f)) { WireLine(0.6f, 6.dp) }
                    MarkerBadge(1)
                }
                WireLine(0.75f, 6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.78f))
            }
        }

        // 2: Offline maps card
        MockupCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Map, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    WireLine(0.55f, 6.dp)
                    WireLine(0.35f, 4.dp)
                }
                MarkerBadge(2)
            }
        }

        // 3: Notification linking to section
        Surface(
            modifier = Modifier.fillMaxWidth().height(30.dp),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(14.dp))
                Box(Modifier.weight(1f)) { WireLine(0.65f, 5.dp, MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f)) }
                MarkerBadge(3)
            }
        }
    }
}

// --- 15. ABOUT ---

@Composable
private fun AboutVisual(compact: Boolean) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!compact) {
            // 1: Section navigation panel
            MockupCard(modifier = Modifier.weight(0.30f).fillMaxHeight(), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MarkerBadge(1)
                    repeat(3) { WireLine(0.8f, 6.dp) }
                }
            }
        }

        Column(modifier = Modifier.weight(if (compact) 1f else 0.70f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (compact) {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(28.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                ) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        WireLine(0.45f, 6.dp, MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.55f))
                        MarkerBadge(1)
                    }
                }
            }

            // 2: App version & data card
            MockupCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CellTower, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WireLine(0.55f, 6.dp)
                        WireLine(0.4f, 4.dp)
                    }
                    MarkerBadge(2)
                }
            }

            // 3: Sources, development & diagnostics
            MockupCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        WireLine(0.7f, 6.dp)
                        WireLine(0.45f, 4.dp)
                    }
                    MarkerBadge(3)
                }
            }
        }
    }
}
