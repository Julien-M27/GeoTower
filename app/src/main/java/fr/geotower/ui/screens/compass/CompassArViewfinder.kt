package fr.geotower.ui.screens.compass

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Size
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import fr.geotower.ui.components.LiquidGlassSurface
import fr.geotower.ui.components.LocalLiquidGlassBackdrop
import fr.geotower.ui.components.isLiveLiquidGlassActive
import fr.geotower.ui.components.liquidGlassBackdropSource
import fr.geotower.ui.components.rememberLiquidGlassBackdropState
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.R
import fr.geotower.ui.components.geoTowerBottomContentPadding
import fr.geotower.utils.AppConfig
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.PowerProfile
import fr.geotower.utils.openAppLocationSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class ArSiteItem(
    val id: Long,
    val siteKey: String,
    val operateurs: List<String>,
    val distance: Float,
    val bearing: Float,
    val latitude: Double,
    val longitude: Double,
    val technologies: List<String>,
    val isActive: Boolean
)

data class ArCameraOrientation(
    val azimuthDeg: Float,
    val pitchDeg: Float
)

data class ArProjectedMarker(
    val site: ArSiteItem,
    val xPx: Float,
    val yPx: Float,
    val deltaAzimuthDeg: Float,
    val deltaPitchDeg: Float,
    val inHorizontalFov: Boolean
)

data class ArPlacedMarker(
    val marker: ArProjectedMarker,
    val leftPx: Float,
    val topPx: Float,
    val isAimed: Boolean
)

internal fun filterOccludedArMarkers(
    markers: List<ArProjectedMarker>,
    occlusionAngleDeg: Float = 8f,
    minDistanceRatio: Float = 1.5f,
    minDistanceGapM: Float = 500f
): List<ArProjectedMarker> {
    if (markers.size <= 1) return markers
    val kept = mutableListOf<ArProjectedMarker>()
    for (marker in markers.sortedBy { it.site.distance }) {
        val isOccluded = kept.any { closer ->
            val angleDiff = abs(shortestSignedAngleDelta(marker.site.bearing, closer.site.bearing))
            val distanceGap = marker.site.distance - closer.site.distance
            val isSignificantlyFurther =
                distanceGap >= minDistanceGapM ||
                    marker.site.distance >= closer.site.distance * minDistanceRatio
            angleDiff <= occlusionAngleDeg && isSignificantlyFurther
        }
        if (!isOccluded) {
            kept.add(marker)
        }
    }
    return kept
}

internal fun resolveArMarkerLayouts(
    visibleMarkers: List<ArProjectedMarker>,
    aimedSiteId: Long?,
    widthPx: Float,
    cardWidthPx: Float,
    cardHeightPx: Float,
    edgePadPx: Float,
    hGapPx: Float,
    vGapPx: Float,
    minTopPx: Float,
    maxTopPx: Float,
    maxCards: Int = 6
): List<ArPlacedMarker> {
    if (visibleMarkers.isEmpty() || widthPx <= 0f) return emptyList()
    val maxLeft = (widthPx - cardWidthPx - edgePadPx).coerceAtLeast(edgePadPx)
    val safeMaxTop = maxTopPx.coerceAtLeast(minTopPx)
    val placed = mutableListOf<ArPlacedMarker>()

    // Prioritise aimed site first, then closest sites
    val ordered = visibleMarkers
        .sortedWith(
            compareByDescending<ArProjectedMarker> { it.site.id == aimedSiteId }
                .thenBy { it.site.distance }
        )

    for (marker in ordered) {
        if (placed.size >= maxCards) break
        val left = (marker.xPx - cardWidthPx / 2f).coerceIn(edgePadPx, maxLeft)
        val top = (marker.yPx - cardHeightPx / 2f).coerceIn(minTopPx, safeMaxTop)

        val overlaps = placed.any { other ->
            abs(left - other.leftPx) < (cardWidthPx + hGapPx) &&
                abs(top - other.topPx) < (cardHeightPx + vGapPx)
        }
        if (!overlaps) {
            placed.add(
                ArPlacedMarker(
                    marker = marker,
                    leftPx = left,
                    topPx = top,
                    isAimed = marker.site.id == aimedSiteId
                )
            )
        }
    }
    return placed
}

internal fun normalizeAngleDegrees(deg: Float): Float {
    val mod = deg % 360f
    return if (mod < 0f) mod + 360f else mod
}

internal fun shortestSignedAngleDelta(targetDeg: Float, referenceDeg: Float): Float {
    var delta = (targetDeg - referenceDeg) % 360f
    if (delta > 180f) delta -= 360f
    if (delta <= -180f) delta += 360f
    return delta
}

internal fun smoothAzimuthDegrees(currentDeg: Float, targetDeg: Float, alpha: Float): Float {
    val delta = shortestSignedAngleDelta(targetDeg, currentDeg)
    return normalizeAngleDegrees(currentDeg + delta * alpha)
}

internal fun computeArCameraOrientation(
    rotationMatrix: FloatArray,
    displayRotation: Int,
    magneticDeclinationDeg: Float
): ArCameraOrientation {
    // Rear camera (-Z in device coordinates) in world (East, North, Up)
    val camEast = -rotationMatrix[2]
    val camNorth = -rotationMatrix[5]
    val camUp = (-rotationMatrix[8]).coerceIn(-1f, 1f)

    // Screen-top axis in device coordinates, mapped to world (East, North)
    val (topEast, topNorth) = when (displayRotation) {
        Surface.ROTATION_90 -> rotationMatrix[0] to rotationMatrix[3]
        Surface.ROTATION_180 -> -rotationMatrix[1] to -rotationMatrix[4]
        Surface.ROTATION_270 -> -rotationMatrix[0] to -rotationMatrix[3]
        else -> rotationMatrix[1] to rotationMatrix[4]
    }

    // Singularity-free horizontal forward vector:
    // When upright (camUp ~ 0) it uses the rear camera; when flat/steep (|camUp| ~ 1, e.g. emulator default)
    // it smoothly blends in the screen-top vector so azimuth never hits gimbal lock.
    val forwardEast = camEast - camUp * topEast
    val forwardNorth = camNorth - camUp * topNorth

    val rawAzimuth = Math.toDegrees(atan2(forwardEast.toDouble(), forwardNorth.toDouble())).toFloat()
    val trueAzimuth = normalizeAngleDegrees(rawAzimuth + magneticDeclinationDeg)
    val pitchDeg = Math.toDegrees(kotlin.math.asin(camUp.toDouble())).toFloat()
    return ArCameraOrientation(azimuthDeg = trueAzimuth, pitchDeg = pitchDeg)
}

internal fun projectSiteToArScreen(
    site: ArSiteItem,
    cameraAzimuthDeg: Float,
    cameraPitchDeg: Float,
    hfovDeg: Float,
    vfovDeg: Float,
    widthPx: Float,
    heightPx: Float
): ArProjectedMarker {
    val deltaAz = shortestSignedAngleDelta(site.bearing, cameraAzimuthDeg)
    // Slight upward elevation estimate assuming ~25m mast height above ground
    val estElevationDeg = Math.toDegrees(atan2(25.0, site.distance.coerceAtLeast(30f).toDouble())).toFloat()
    val deltaPitch = estElevationDeg - cameraPitchDeg
    val xPx = widthPx * (0.5f + deltaAz / hfovDeg.coerceAtLeast(20f))
    val yPx = heightPx * (0.5f - deltaPitch / vfovDeg.coerceAtLeast(20f))
    val inFov = abs(deltaAz) <= (hfovDeg * 0.52f)
    return ArProjectedMarker(
        site = site,
        xPx = xPx,
        yPx = yPx,
        deltaAzimuthDeg = deltaAz,
        deltaPitchDeg = deltaPitch,
        inHorizontalFov = inFov
    )
}

@Composable
fun CompassArViewfinder(
    sites: List<ArSiteItem>,
    magneticDeclinationDeg: Float,
    manualAzimuthOffsetDeg: Float = 0f,
    onSensorAccuracyChanged: (Int) -> Unit = {},
    onSiteClick: (ArSiteItem) -> Unit,
    onExitAr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    if (!hasCameraPermission) {
        ArCameraPermissionPrompt(
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = { openAppLocationSettings(context) },
            onBackToCompass = onExitAr,
            modifier = modifier
        )
        return
    }

    var cameraAvailable by remember { mutableStateOf(true) }
    var hfovDeg by remember { mutableFloatStateOf(58f) }
    var vfovDeg by remember { mutableFloatStateOf(74f) }

    var cameraAzimuth by remember { mutableFloatStateOf(0f) }
    var cameraPitch by remember { mutableFloatStateOf(0f) }
    var hasInitializedSensor by remember { mutableStateOf(false) }

    val displayRotation = remember(context) { arDisplayRotation(context) }

    DisposableEffect(displayRotation, magneticDeclinationDeg, manualAzimuthOffsetDeg) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = if (rotationSensor == null) sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null
        val magSensor = if (rotationSensor == null) sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) else null

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasMag = false
        val rotMatrix = FloatArray(9)
        val inclMatrix = FloatArray(9)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                var orient: ArCameraOrientation? = null
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        orient = computeArCameraOrientation(
                            rotMatrix,
                            displayRotation,
                            magneticDeclinationDeg + manualAzimuthOffsetDeg
                        )
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasMag = true
                    }
                }
                if (orient == null && hasGravity && hasMag) {
                    if (SensorManager.getRotationMatrix(rotMatrix, inclMatrix, gravity, geomagnetic)) {
                        orient = computeArCameraOrientation(
                            rotMatrix,
                            displayRotation,
                            magneticDeclinationDeg + manualAzimuthOffsetDeg
                        )
                    }
                }
                orient?.let { measured ->
                    if (!hasInitializedSensor) {
                        cameraAzimuth = measured.azimuthDeg
                        cameraPitch = measured.pitchDeg
                        hasInitializedSensor = true
                    } else {
                        cameraAzimuth = smoothAzimuthDegrees(cameraAzimuth, measured.azimuthDeg, 0.22f)
                        cameraPitch += (measured.pitchDeg - cameraPitch) * 0.22f
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                    onSensorAccuracyChanged(accuracy)
                }
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, PowerProfile.compassSensorDelay)
        } else if (accelSensor != null && magSensor != null) {
            sensorManager.registerListener(listener, accelSensor, PowerProfile.compassSensorDelay)
            sensorManager.registerListener(listener, magSensor, PowerProfile.compassSensorDelay)
        }

        onDispose { sensorManager.unregisterListener(listener) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val sizing = LocalGeoTowerUiStyle.current.sizing
        val useLiveArGlass = isLiveLiquidGlassActive(useOneUi = LocalGeoTowerUiStyle.current.useOneUi)
        val arBackdrop = rememberLiquidGlassBackdropState(enabled = useLiveArGlass)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassBackdropSource(arBackdrop)
        ) {
        if (cameraAvailable) {
            Camera2PreviewSurface(
                onFovComputed = { h, v ->
                    hfovDeg = h
                    vfovDeg = v
                },
                onCameraUnavailable = { cameraAvailable = false },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF101318)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.compass_ar_camera_unavailable),
                    color = Color.White.copy(alpha = 0.8f),
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium)
                )
            }
        }
        }

        // Subtle vignette for HUD legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.48f),
                        0.22f to Color.Transparent,
                        0.75f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.58f)
                    )
                )
        )

        val density = LocalDensity.current
        var viewportSize by remember { mutableStateOf(IntSize.Zero) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { viewportSize = it }
        ) {
            if (viewportSize.width > 0 && viewportSize.height > 0) {
                val widthPx = viewportSize.width.toFloat()
                val heightPx = viewportSize.height.toFloat()

                val primaryColor = MaterialTheme.colorScheme.primary
                val surfaceColor = MaterialTheme.colorScheme.surface
                val onSurfaceColor = MaterialTheme.colorScheme.onSurface

                // Horizon line + center reticle
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val horizonY = (heightPx * (0.5f + cameraPitch / vfovDeg.coerceAtLeast(20f)))
                        .coerceIn(heightPx * 0.15f, heightPx * 0.85f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.28f),
                        start = Offset(0f, horizonY),
                        end = Offset(size.width, horizonY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                    )

                    val center = Offset(size.width / 2f, size.height / 2f)
                    val reticleRadius = 22.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.7f),
                        radius = reticleRadius,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 3.dp.toPx(),
                        center = center
                    )
                }

                val projected = sites.map { site ->
                    projectSiteToArScreen(
                        site = site,
                        cameraAzimuthDeg = cameraAzimuth,
                        cameraPitchDeg = cameraPitch,
                        hfovDeg = hfovDeg,
                        vfovDeg = vfovDeg,
                        widthPx = widthPx,
                        heightPx = heightPx
                    )
                }

                val visibleMarkers = projected.filter { it.inHorizontalFov }
                val unoccludedMarkers = filterOccludedArMarkers(visibleMarkers)
                val aimedMarker = unoccludedMarkers
                    .filter { abs(it.deltaAzimuthDeg) <= 7.5f }
                    .minByOrNull { abs(it.deltaAzimuthDeg) }

                val cardWidthPx = with(density) { 118.dp.toPx() }
                val cardHeightPx = with(density) { 46.dp.toPx() }
                val edgePadPx = with(density) { 8.dp.toPx() }
                val hGapPx = with(density) { 6.dp.toPx() }
                val vGapPx = with(density) { 8.dp.toPx() }
                val minTopPx = with(density) { 104.dp.toPx() }
                val bottomOverlayPadding = geoTowerBottomContentPadding(
                    defaultBottomPadding = 14.dp,
                    bottomBarExtraPadding = 14.dp
                )
                val maxTopPx = (heightPx - with(density) { (136.dp + bottomOverlayPadding).toPx() }).coerceAtLeast(minTopPx)

                val placedMarkers = resolveArMarkerLayouts(
                    visibleMarkers = unoccludedMarkers,
                    aimedSiteId = aimedMarker?.site?.id,
                    widthPx = widthPx,
                    cardWidthPx = cardWidthPx,
                    cardHeightPx = cardHeightPx,
                    edgePadPx = edgePadPx,
                    hGapPx = hGapPx,
                    vGapPx = vGapPx,
                    minTopPx = minTopPx,
                    maxTopPx = maxTopPx
                )

                placedMarkers.forEach { item ->
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalLiquidGlassBackdrop provides arBackdrop
                    ) {
                        ArSitePinCard(
                            site = item.marker.site,
                            isAimed = item.isAimed,
                            onClick = { onSiteClick(item.marker.site) },
                            modifier = Modifier
                                .zIndex(if (item.isAimed) 2f else 1f)
                                .offset {
                                    IntOffset(
                                        x = item.leftPx.roundToInt(),
                                        y = item.topPx.roundToInt()
                                    )
                                }
                        )
                    }
                }

                // Off-screen guidance arrows for closest site if nothing is in FOV
                if (visibleMarkers.isEmpty() && projected.isNotEmpty()) {
                    val closest = projected.minByOrNull { abs(it.deltaAzimuthDeg) }
                    closest?.let { target ->
                        val turnRight = target.deltaAzimuthDeg > 0f
                        androidx.compose.runtime.CompositionLocalProvider(
                            LocalLiquidGlassBackdrop provides arBackdrop
                        ) {
                        LiquidGlassSurface(
                            fallbackColor = surfaceColor.copy(alpha = 0.85f),
                            shape = CircleShape,
                            useLiveBackdrop = true,
                            glassShadowElevation = 4.dp,
                            modifier = Modifier
                                .align(if (turnRight) Alignment.CenterEnd else Alignment.CenterStart)
                                .padding(horizontal = 12.dp)
                                .clickable { onSiteClick(target.site) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!turnRight) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = primaryColor)
                                }
                                val isMi = AppConfig.distanceUnit.intValue == 1
                                Text(
                                    text = formatCompassDistance(target.site.distance, isMi),
                                    color = onSurfaceColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = sizing.text(13.sp)
                                )
                                if (turnRight) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = primaryColor)
                                }
                            }
                        }
                        }
                    }
                }

                // Top Azimuth Tape
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalLiquidGlassBackdrop provides arBackdrop
                ) {
                    ArCompassTape(
                        azimuthDeg = cameraAzimuth,
                        hfovDeg = hfovDeg,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                    )
                }

                // Aimed site card or empty/count status at bottom
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 14.dp,
                            bottom = bottomOverlayPadding
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    aimedMarker?.let { aimed ->
                        androidx.compose.runtime.CompositionLocalProvider(
                            LocalLiquidGlassBackdrop provides arBackdrop
                        ) {
                            ArAimedSiteBanner(
                                site = aimed.site,
                                onClick = { onSiteClick(aimed.site) }
                            )
                        }
                    }

                    if (sites.isEmpty()) {
                        androidx.compose.runtime.CompositionLocalProvider(
                            LocalLiquidGlassBackdrop provides arBackdrop
                        ) {
                        LiquidGlassSurface(
                            fallbackColor = surfaceColor.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(16.dp),
                            useLiveBackdrop = true,
                            glassShadowElevation = 4.dp
                        ) {
                            Text(
                                text = stringResource(R.string.compass_ar_no_sites),
                                color = onSurfaceColor,
                                fontSize = sizing.text(12.sp),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(6.dp))
                            )
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArSitePinCard(
    site: ArSiteItem,
    isAimed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val isMi = AppConfig.distanceUnit.intValue == 1
    val distText = formatCompassDistance(site.distance, isMi)
    val borderColor = if (isAimed) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    }
    val bgColor = if (isAimed) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
    }
    val titleColor = if (isAimed) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val metaColor = if (isAimed) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val pinShape = RoundedCornerShape(12.dp)
    LiquidGlassSurface(
        shape = pinShape,
        fallbackColor = bgColor,
        fallbackContentColor = titleColor,
        glassContentColor = titleColor,
        glassShadowElevation = 4.dp,
        useLiveBackdrop = true,
        modifier = modifier
            .width(118.dp)
            .clip(pinShape)
            .border(if (isAimed) 1.5.dp else 1.dp, borderColor, pinShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    site.operateurs.take(4).forEach { op ->
                        val opColor = Color(OperatorColors.colorArgbForKey(op))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(opColor)
                        )
                    }
                    if (site.operateurs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color.Gray)
                        )
                    }
                }
                Text(
                    text = distText,
                    color = titleColor,
                    fontSize = sizing.text(11.sp),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            val meta = buildList {
                if (site.technologies.isNotEmpty()) add(site.technologies.joinToString("/"))
                add("${site.bearing.roundToInt()}°")
            }.joinToString(" · ")
            Text(
                text = meta,
                color = metaColor,
                fontSize = sizing.text(10.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ArAimedSiteBanner(
    site: ArSiteItem,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val isMi = AppConfig.distanceUnit.intValue == 1
    val opsLabel = site.operateurs.joinToString(", ") { op ->
        OperatorColors.specForKey(op)?.label ?: op.lowercase().replaceFirstChar { it.titlecase() }
    }.ifBlank { stringResource(R.string.appstrings_unknown) }

    val bannerShape = RoundedCornerShape(16.dp)
    LiquidGlassSurface(
        shape = bannerShape,
        fallbackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
        fallbackContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        glassContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        glassShadowElevation = 6.dp,
        useLiveBackdrop = true,
        modifier = Modifier
            .fillMaxWidth()
            .clip(bannerShape)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f), bannerShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiniOperatorGrid(operateurs = site.operateurs)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${stringResource(R.string.compass_ar_aimed_site)} · $opsLabel",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                    fontSize = sizing.text(14.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusLabel = stringResource(
                    if (site.isActive) R.string.compass_ar_active else R.string.compass_ar_inactive
                )
                val techStr = site.technologies.joinToString(" / ").ifBlank { "-" }
                Text(
                    text = "${formatCompassDistance(site.distance, isMi)} · ${site.bearing.roundToInt()}° · $techStr · $statusLabel",
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                    fontSize = sizing.text(12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ArCompassTape(
    azimuthDeg: Float,
    hfovDeg: Float,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val roundedAz = normalizeAngleDegrees(azimuthDeg).roundToInt() % 360
    val cardinal = when (roundedAz) {
        in 338..360, in 0..22 -> "N"
        in 23..67 -> "NE"
        in 68..112 -> "E"
        in 113..157 -> "SE"
        in 158..202 -> "S"
        in 203..247 -> "SO"
        in 248..292 -> "O"
        else -> "NO"
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)

    LiquidGlassSurface(
        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
        shape = RoundedCornerShape(18.dp),
        useLiveBackdrop = true,
        glassShadowElevation = 4.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$roundedAz° $cardinal",
                color = primaryColor,
                fontWeight = FontWeight.Bold,
                fontSize = sizing.text(15.sp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                val centerX = size.width / 2f
                val pxPerDeg = size.width / hfovDeg.coerceAtLeast(30f)
                val startDeg = (azimuthDeg - hfovDeg / 2f).toInt() - 2
                val endDeg = (azimuthDeg + hfovDeg / 2f).toInt() + 2

                for (deg in startDeg..endDeg) {
                    if (deg % 5 != 0) continue
                    val norm = ((deg % 360) + 360) % 360
                    val delta = shortestSignedAngleDelta(norm.toFloat(), azimuthDeg)
                    val x = centerX + delta * pxPerDeg
                    if (x < 0f || x > size.width) continue

                    val isCardinal = norm % 45 == 0
                    val isMajor = norm % 15 == 0
                    val tickTop = when {
                        isCardinal -> 2.dp.toPx()
                        isMajor -> 6.dp.toPx()
                        else -> 11.dp.toPx()
                    }
                    drawLine(
                        color = if (isCardinal) primaryColor else tickColor,
                        start = Offset(x, tickTop),
                        end = Offset(x, size.height),
                        strokeWidth = if (isCardinal) 2.dp.toPx() else 1.dp.toPx()
                    )
                }

                // Center pointer
                drawLine(
                    color = primaryColor,
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, size.height),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
    }
}

@Composable
private fun ArCameraPermissionPrompt(
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackToCompass: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(sizing.spacing(24.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(14.dp))
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(sizing.component(56.dp))
            )
            Text(
                text = stringResource(R.string.compass_ar_permission_title),
                style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.compass_ar_permission_desc),
                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onRequestPermission) {
                Text(text = stringResource(R.string.compass_ar_grant_permission))
            }
            OutlinedButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.compass_ar_open_settings))
            }
            OutlinedButton(onClick = onBackToCompass) {
                Text(text = stringResource(R.string.compass_classic_mode))
            }
        }
    }
}

@Composable
private fun Camera2PreviewSurface(
    onFovComputed: (hfovDeg: Float, vfovDeg: Float) -> Unit,
    onCameraUnavailable: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    val controller = remember(context) {
        ArCameraController(
            context = context,
            onFovComputed = onFovComputed,
            onCameraUnavailable = onCameraUnavailable
        )
    }

    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> textureViewRef?.let { controller.startIfReady(it) }
                Lifecycle.Event.ON_PAUSE -> controller.close()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.close()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                textureViewRef = this
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        controller.openCamera(this@apply, width, height)
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        controller.configureTransform(this@apply, width, height)
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        controller.close()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                }
            }
        }
    )
}

private class ArCameraController(
    private val context: Context,
    private val onFovComputed: (Float, Float) -> Unit,
    private val onCameraUnavailable: () -> Unit
) {
    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var previewSize: Size? = null
    private var sensorOrientation: Int = 90
    private var lensFacing: Int = CameraCharacteristics.LENS_FACING_BACK
    private var isOpening = false

    fun startIfReady(textureView: TextureView) {
        if (textureView.isAvailable && cameraDevice == null && !isOpening) {
            openCamera(textureView, textureView.width, textureView.height)
        }
    }

    @SuppressLint("MissingPermission")
    fun openCamera(textureView: TextureView, viewWidth: Int, viewHeight: Int) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        if (cameraDevice != null || isOpening) return
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: run {
            onCameraUnavailable()
            return
        }
        val cameraId = findBackCameraId(manager) ?: run {
            onCameraUnavailable()
            return
        }

        val characteristics = runCatching { manager.getCameraCharacteristics(cameraId) }.getOrNull() ?: run {
            onCameraUnavailable()
            return
        }
        sensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
        lensFacing = characteristics.get(CameraCharacteristics.LENS_FACING) ?: CameraCharacteristics.LENS_FACING_BACK
        computeAndReportFov(characteristics, viewWidth, viewHeight)
        previewSize = chooseBestPreviewSize(characteristics, viewWidth, viewHeight)
        configureTransform(textureView, viewWidth, viewHeight)

        startThread()
        isOpening = true
        runCatching {
            manager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        isOpening = false
                        cameraDevice = camera
                        createPreviewSession(camera, textureView)
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        isOpening = false
                        camera.close()
                        cameraDevice = null
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        isOpening = false
                        camera.close()
                        cameraDevice = null
                        onCameraUnavailable()
                    }
                },
                cameraHandler
            )
        }.onFailure {
            isOpening = false
            onCameraUnavailable()
        }
    }

    private fun createPreviewSession(camera: CameraDevice, textureView: TextureView) {
        val surfaceTexture = textureView.surfaceTexture ?: return
        val size = previewSize ?: Size(1280, 720)
        surfaceTexture.setDefaultBufferSize(size.width, size.height)
        val previewSurface = Surface(surfaceTexture)

        runCatching {
            val requestBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(previewSurface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
            }
            @Suppress("DEPRECATION")
            camera.createCaptureSession(
                listOf(previewSurface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        if (cameraDevice == null) return
                        captureSession = session
                        runCatching {
                            session.setRepeatingRequest(requestBuilder.build(), null, cameraHandler)
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {}
                },
                cameraHandler
            )
        }
    }

    fun configureTransform(textureView: TextureView, viewWidth: Int, viewHeight: Int) {
        val size = previewSize ?: return
        if (viewWidth == 0 || viewHeight == 0) return

        val rotation = arDisplayRotation(context)
        val displayRotationDegrees = when (rotation) {
            Surface.ROTATION_0 -> 0
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
        val relativeRotation = if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
            (sensorOrientation + displayRotationDegrees) % 360
        } else {
            (sensorOrientation - displayRotationDegrees + 360) % 360
        }
        val swapDimensions = relativeRotation == 90 || relativeRotation == 270
        val bufferW = (if (swapDimensions) size.height else size.width).toFloat()
        val bufferH = (if (swapDimensions) size.width else size.height).toFloat()

        val matrix = Matrix()
        val viewRect = android.graphics.RectF(0f, 0f, viewWidth.toFloat(), viewHeight.toFloat())
        val bufferRect = android.graphics.RectF(0f, 0f, bufferW, bufferH)
        val centerX = viewRect.centerX()
        val centerY = viewRect.centerY()

        val viewAspect = viewWidth.toFloat() / viewHeight.toFloat()
        val bufferAspect = bufferW / bufferH
        if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) {
            bufferRect.offset(centerX - bufferRect.centerX(), centerY - bufferRect.centerY())
            matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL)
            val scale = maxOf(
                viewHeight.toFloat() / bufferH,
                viewWidth.toFloat() / bufferW
            )
            matrix.postScale(scale, scale, centerX, centerY)
            val sensorDelta = if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
                (90 - sensorOrientation + 360) % 360
            } else {
                (sensorOrientation - 90 + 360) % 360
            }
            val extraRotate = (90 * (rotation - 2) + sensorDelta) % 360
            matrix.postRotate(extraRotate.toFloat(), centerX, centerY)
        } else {
            val scaleX: Float
            val scaleY: Float
            if (viewAspect > bufferAspect) {
                scaleX = 1f
                scaleY = viewAspect / bufferAspect
            } else {
                scaleX = bufferAspect / viewAspect
                scaleY = 1f
            }
            matrix.setScale(scaleX, scaleY, centerX, centerY)
            val sensorDelta = if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
                (90 - sensorOrientation + 360) % 360
            } else {
                (sensorOrientation - 90 + 360) % 360
            }
            val baseRotate = if (rotation == Surface.ROTATION_180) 180 else 0
            val totalRotate = (baseRotate + sensorDelta) % 360
            if (totalRotate != 0) {
                matrix.postRotate(totalRotate.toFloat(), centerX, centerY)
            }
        }
        textureView.setTransform(matrix)
    }

    fun close() {
        isOpening = false
        runCatching { captureSession?.close() }
        captureSession = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        stopThread()
    }

    private fun startThread() {
        if (cameraThread == null) {
            cameraThread = HandlerThread("GeoTowerArCamera").apply { start() }
            cameraHandler = Handler(cameraThread!!.looper)
        }
    }

    private fun stopThread() {
        cameraThread?.quitSafely()
        runCatching { cameraThread?.join(200) }
        cameraThread = null
        cameraHandler = null
    }

    private fun findBackCameraId(manager: CameraManager): String? {
        return manager.cameraIdList.firstOrNull { id ->
            val chars = manager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: manager.cameraIdList.firstOrNull()
    }

    private fun chooseBestPreviewSize(
        characteristics: CameraCharacteristics,
        viewWidth: Int,
        viewHeight: Int
    ): Size {
        val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            ?: return Size(1280, 720)
        val choices = map.getOutputSizes(SurfaceTexture::class.java) ?: return Size(1280, 720)
        val targetAspect = maxOf(viewWidth, viewHeight).toFloat() / minOf(viewWidth, viewHeight).coerceAtLeast(1)
        return choices
            .filter { it.width <= 1920 && it.height <= 1080 }
            .minByOrNull { size ->
                val aspect = size.width.toFloat() / size.height.coerceAtLeast(1)
                abs(aspect - targetAspect) + (abs(size.width - 1280) / 4000f)
            } ?: choices.firstOrNull() ?: Size(1280, 720)
    }

    private fun computeAndReportFov(
        characteristics: CameraCharacteristics,
        viewWidth: Int,
        viewHeight: Int
    ) {
        val sensorSize = characteristics.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
        val focalLengths = characteristics.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
        if (sensorSize != null && focalLengths != null && focalLengths.isNotEmpty() && focalLengths[0] > 0f) {
            val focal = focalLengths[0]
            val sensorLongFov = (2.0 * atan((sensorSize.width / (2f * focal)).toDouble()) * 180.0 / PI).toFloat()
            val sensorShortFov = (2.0 * atan((sensorSize.height / (2f * focal)).toDouble()) * 180.0 / PI).toFloat()
            val isPortrait = viewHeight >= viewWidth
            if (isPortrait) {
                onFovComputed(sensorShortFov.coerceIn(35f, 85f), sensorLongFov.coerceIn(45f, 100f))
            } else {
                onFovComputed(sensorLongFov.coerceIn(45f, 100f), sensorShortFov.coerceIn(35f, 85f))
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun arDisplayRotation(context: Context): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display?.rotation }.getOrNull() ?: Surface.ROTATION_0
    } else {
        (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
    }
}
