package fr.geotower.ui.screens.emitters

// NOUVEAUX IMPORTS POUR LA CARTE
import android.Manifest
import android.content.ClipDescription
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import android.net.Uri // 🚨 NOUVEAU
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Rotate90DegreesCcw
import androidx.compose.material.icons.filled.Add // 🚨 NOUVEAU
import androidx.compose.material.icons.filled.PhotoLibrary // 🚨 NOUVEAU
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton // 🚨 NOUVEAU
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
// The crucial imports that fix the delegation error:
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import fr.geotower.ui.components.FullScreenDialogWindow
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.GeoTowerSwitch
import fr.geotower.ui.components.isPointInsideShape
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.adaptive.adaptiveReadableWidth
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.ui.components.oneUiActionButtonShape
import fr.geotower.data.upload.SignalQuestUploadQueue
import fr.geotower.data.upload.SignalQuestUploadSource
import fr.geotower.data.upload.SignalQuestUploadTarget
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapUtils
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.isNetworkAvailable
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import fr.geotower.data.models.LocalisationEntity
import org.osmdroid.mapsforge.MapsForgeTileProvider
import org.osmdroid.mapsforge.MapsForgeTileSource
import org.mapsforge.map.rendertheme.InternalRenderTheme
import org.osmdroid.tileprovider.MapTileProviderBasic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.geotower.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignalQuestUploadScreen(
    imageUris: List<String>,
    siteId: String,
    operatorName: String,
    // Vide = un seul operateur, celui de la route, avec les azimuts de la route.
    operatorTargets: List<SignalQuestUploadTarget> = emptyList(),
    lat: Double,
    lon: Double,
    azimuts: String,
    onNavigateBack: () -> Unit,
    onStartUpload: (List<SignalQuestUploadSource>, String, Boolean, List<String>) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sizing = LocalGeoTowerUiStyle.current.sizing

    val safeClick = rememberSafeClick()
    var isBackNavigationLocked by remember { mutableStateOf(false) }

    fun handleBackNavigation() {
        if (isBackNavigationLocked) return
        isBackNavigationLocked = true
        val didNavigate = runCatching { onNavigateBack() }.isSuccess
        if (!didNavigate) {
            isBackNavigationLocked = false
        }
    }

    BackHandler(enabled = !isBackNavigationLocked) {
        handleBackNavigation()
    }

    // --- 1. ÉTATS ---
    val currentUris = remember { mutableStateListOf<String>().apply { addAll(imageUris) } }
    // Quarts de tour horaires demandes par photo. Absent = photo laissee telle quelle.
    val photoRotations = remember { mutableStateMapOf<String, Int>() }
    // Chaque cible garde ses propres azimuts : la confirmation doit montrer la station de TOUS les
    // operateurs coches, pas seulement celle du premier.
    val targetOperators = remember(operatorName, azimuts, operatorTargets) {
        operatorTargets
            .ifEmpty { listOf(SignalQuestUploadTarget(operatorName, azimuts)) }
            .map { target -> target.copy(operator = Uri.decode(target.operator).trim()) }
            .filter { it.operator.isNotBlank() }
            .distinctBy { it.operator }
    }
    val targetOperatorNames = remember(targetOperators) { targetOperators.map { it.operator } }
    val primaryTargetOperator = targetOperatorNames.firstOrNull() ?: operatorName
    val targetOperatorLabel = targetOperatorNames
        .joinToString(", ") { operatorDisplayLabel(it) }
        .ifBlank { operatorName }
    var description by rememberSaveable { mutableStateOf("") }
    var stripExifBeforeUpload by rememberSaveable { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showImageSourceDialog by remember { mutableStateOf(false) }
    // Photo ouverte en plein ecran, par son rang dans le carrousel. Null = visionneuse fermee.
    var fullScreenPhotoIndex by remember { mutableStateOf<Int?>(null) }

    fun addSelectedUris(uris: List<Uri>) {
        if (uris.isNotEmpty()) {
            val newUris = uris.map { it.toString() }.filter { !currentUris.contains(it) }
            currentUris.addAll(newUris)
        }
    }

    fun removePhoto(uri: String) {
        currentUris.remove(uri)
        photoRotations.remove(uri)
    }

    // Un quart de tour vers la gauche par appui, et retour a l'endroit au quatrieme.
    fun rotatePhotoLeft(uri: String) {
        val nextRotation = ((photoRotations[uri] ?: 0) + 270) % 360
        if (nextRotation == 0) {
            photoRotations.remove(uri)
        } else {
            photoRotations[uri] = nextRotation
        }
    }

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val photoCardWidth = 240.dp
    val photoCardHeight = 280.dp
    val photoSpacing = 12.dp
    val addPhotoCardWidth = 100.dp
    val photoCardWidthPx = with(density) { photoCardWidth.toPx() }
    val photoSpacingPx = with(density) { photoSpacing.toPx() }
    val addPhotoCardWidthPx = with(density) { addPhotoCardWidth.toPx() }
    val photoReorderStepPx = photoCardWidthPx + photoSpacingPx
    val addPhotoPullThresholdPx = with(density) { 72.dp.toPx() }
    val addPhotoPullMaxPx = with(density) { 120.dp.toPx() }
    var draggedPhotoUri by remember { mutableStateOf<String?>(null) }
    var draggedPhotoOffsetX by remember { mutableStateOf(0f) }
    var draggedPhotoStartViewportX by remember { mutableStateOf(0f) }
    var draggedPhotoStartScrollX by remember { mutableStateOf(0f) }
    var draggedPhotoStartIndex by remember { mutableIntStateOf(-1) }
    var draggedPhotoTargetIndex by remember { mutableIntStateOf(-1) }
    var draggedPhotoHasMoved by remember { mutableStateOf(false) }
    var dragAutoScrollVelocityPx by remember { mutableStateOf(0f) }
    var addPhotoPullPx by remember { mutableStateOf(0f) }
    val addPhotoPullProgress by animateFloatAsState(
        targetValue = if (showImageSourceDialog) {
            1f
        } else {
            (addPhotoPullPx / addPhotoPullThresholdPx).coerceIn(0f, 1f)
        },
        label = "add-photo-pull-progress"
    )
    val addPhotoExpandedWidth = 76.dp
    val addPhotoExpandedWidthPx = with(density) { addPhotoExpandedWidth.toPx() }
    val addPhotoPushPx = addPhotoPullProgress * addPhotoExpandedWidthPx

    fun resetAddPhotoPull() {
        addPhotoPullPx = 0f
    }

    fun openImageSourceFromPull() {
        addPhotoPullPx = addPhotoPullThresholdPx
        if (!showImageSourceDialog) {
            showImageSourceDialog = true
        }
    }

    fun updateDraggedPhotoTarget(currentScrollX: Float) {
        if (draggedPhotoStartIndex >= 0 && currentUris.size > 1) {
            val scrollDelta = currentScrollX - draggedPhotoStartScrollX
            draggedPhotoTargetIndex = (
                draggedPhotoStartIndex + ((draggedPhotoOffsetX + scrollDelta) / photoReorderStepPx).roundToInt()
            ).coerceIn(0, currentUris.lastIndex)
        }
    }

    fun clearPhotoDrag() {
        draggedPhotoUri = null
        draggedPhotoOffsetX = 0f
        draggedPhotoStartViewportX = 0f
        draggedPhotoStartScrollX = 0f
        draggedPhotoStartIndex = -1
        draggedPhotoTargetIndex = -1
        draggedPhotoHasMoved = false
        dragAutoScrollVelocityPx = 0f
    }

    fun finishPhotoDrag() {
        val uri = draggedPhotoUri
        val targetIndex = draggedPhotoTargetIndex
        if (uri != null && targetIndex >= 0) {
            val currentIndex = currentUris.indexOf(uri)
            if (currentIndex >= 0 && currentIndex != targetIndex) {
                val movedUri = currentUris.removeAt(currentIndex)
                currentUris.add(targetIndex.coerceIn(0, currentUris.size), movedUri)
            }
        }
        clearPhotoDrag()
    }

    // Pour la carte
    val ignStyle by AppConfig.ignStyle

    // ✅ NOUVEAU : Fournisseur effectif calculé une seule fois au chargement
    val isCanadaUploadSite = androidx.compose.runtime.remember(lat, lon) {
        if (lat != 0.0 || lon != 0.0) {
            fr.geotower.data.db.DatabaseCountry.forCoordinates(lat, lon) == fr.geotower.data.db.DatabaseCountry.CA
        } else {
            fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value == fr.geotower.data.db.DatabaseCountry.CA
        }
    }
    fun resolveEffectiveProvider(rawProvider: Int): Int {
        val sanitized = fr.geotower.utils.MapProviderRules.sanitize(rawProvider)
        return if (isCanadaUploadSite && sanitized == 0) 1 else sanitized
    }
    var effectiveProvider by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(resolveEffectiveProvider(AppConfig.mapProvider.intValue)) }
    var mapFiles by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(emptyArray<java.io.File>()) }

    androidx.compose.runtime.LaunchedEffect(AppConfig.mapProvider.intValue, isCanadaUploadSite) {
        effectiveProvider = resolveEffectiveProvider(AppConfig.mapProvider.intValue)
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        val offlineDir = java.io.File(context.getExternalFilesDir(null), "maps")
        val files = offlineDir.listFiles { file -> file.extension == "map" && file.length() > 0L } ?: emptyArray()
        mapFiles = files

        // Si hors-ligne ET présence de fichiers : on bascule.
        if (!isNetworkAvailable(context) && files.isNotEmpty()) {
            effectiveProvider = 4
        }
    }

    // --- 1.5 LANCEURS GALERIE ET CAMERA ---
    val launchGalleryPicker = fr.geotower.ui.components.rememberGalleryImagePickerLauncher { uris ->
        addSelectedUris(uris)
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        addSelectedUris(uris)
    }

    var currentCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = currentCameraUriString?.let(Uri::parse)
        if (capturedUri != null) {
            SignalQuestUploadQueue.completeCameraCapture(context, capturedUri, success)
            if (success) {
                currentUris.add(capturedUri.toString())
            }
        }
        currentCameraUriString = null
    }

    fun createCameraUri(): Uri {
        return SignalQuestUploadQueue.createCameraUri(context)
    }

    fun launchCameraCapture() {
        val uri = createCameraUri()
        currentCameraUriString = uri.toString()
        cameraLauncher.launch(uri)
    }

    val cameraPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val cameraGranted = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val storageGranted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ||
            grants[Manifest.permission.WRITE_EXTERNAL_STORAGE] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        if (cameraGranted && storageGranted) {
            launchCameraCapture()
        }
    }

    fun launchCameraCaptureWithStorageCheck() {
        val missingPermissions = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.CAMERA)
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        if (missingPermissions.isNotEmpty()) {
            cameraPermissionsLauncher.launch(missingPermissions.toTypedArray())
        } else {
            launchCameraCapture()
        }
    }

    // Thème et couleurs
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val useOneUi = AppConfig.useOneUiDesign
    val isDark = (themeMode == 2) || (themeMode == 0 && androidx.compose.foundation.isSystemInDarkTheme())

    // --- NOUVEAU : FORMES DYNAMIQUES SELON LE MODE ---
    val photoShape = if (useOneUi) RoundedCornerShape(32.dp) else RoundedCornerShape(24.dp)
    val blockShape = if (useOneUi) RoundedCornerShape(24.dp) else RoundedCornerShape(16.dp)
    val buttonShape = oneUiActionButtonShape(useOneUi, RoundedCornerShape(16.dp))
    val mapShape = if (useOneUi) RoundedCornerShape(24.dp) else RoundedCornerShape(12.dp)

    val effectiveOled = isOledMode && isDark
    val activeColor = MaterialTheme.colorScheme.primary
    val backgroundColor = when { effectiveOled -> Color.Black; isDark -> Color(0xFF141414); else -> MaterialTheme.colorScheme.background }
    val surfaceColor = when { effectiveOled -> Color(0xFF222222); isDark -> Color(0xFF2C2C2C); else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f) }
    val dialogContainerColor = when {
        effectiveOled -> Color(0xFF222222)
        isDark -> Color(0xFF2C2C2C)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val textColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface

    var isExternalDragHovering by remember { mutableStateOf(false) }
    val imageDropTarget = remember {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                isExternalDragHovering = true
            }

            override fun onExited(event: DragAndDropEvent) {
                isExternalDragHovering = false
            }

            override fun onEnded(event: DragAndDropEvent) {
                isExternalDragHovering = false
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                isExternalDragHovering = false
                val dragEvent = event.toAndroidDragEvent()
                val clipData = dragEvent.clipData ?: return false
                val droppedUris = buildList {
                    for (i in 0 until clipData.itemCount) {
                        clipData.getItemAt(i).uri?.let { add(it) }
                    }
                }
                if (droppedUris.isEmpty()) return false
                (context as? android.app.Activity)?.requestDragAndDropPermissions(dragEvent)
                addSelectedUris(droppedUris)
                return true
            }
        }
    }

    Scaffold(
        containerColor = backgroundColor,
        modifier = Modifier
            .dragAndDropTarget(
                shouldStartDragAndDrop = { event ->
                    event.mimeTypes().any { it.startsWith("image/") } ||
                        event.toAndroidDragEvent().clipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST) == true
                },
                target = imageDropTarget
            )
            .then(
                if (isExternalDragHovering) {
                    Modifier.border(
                        width = 3.dp,
                        color = activeColor,
                        shape = RoundedCornerShape(sizing.component(16.dp))
                    )
                } else {
                    Modifier
                }
            ),
        topBar = {
            GeoTowerBackTopBar(
                title = stringResource(R.string.appstrings_upload_sq_title),
                onBack = { handleBackNavigation() },
                backgroundColor = backgroundColor,
                contentColor = textColor,
                backEnabled = !isBackNavigationLocked
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .adaptiveReadableWidth()
                .padding(
                    start = sizing.spacing(20.dp),
                    top = sizing.spacing(20.dp),
                    end = sizing.spacing(20.dp),
                    bottom = fr.geotower.ui.components.geoTowerBottomContentPadding(
                        defaultBottomPadding = sizing.spacing(20.dp),
                        bottomBarExtraPadding = sizing.spacing(12.dp)
                    )
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- 2. CARROUSEL OU IMAGE CENTRÉE ---
            if (currentUris.isEmpty()) {
                Card(
                    modifier = Modifier
                        .size(width = 240.dp, height = 280.dp)
                        .clip(photoShape)
                        .clickable { safeClick { showImageSourceDialog = true } },
                    shape = photoShape,
                    colors = CardDefaults.cardColors(containerColor = surfaceColor.copy(alpha = 0.3f)),
                    border = BorderStroke(2.dp, activeColor.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(sizing.component(48.dp)), tint = activeColor)
                        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                        Text(
                            text = stringResource(R.string.appstrings_add_photos),
                            color = textColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                val carouselScrollState = rememberScrollState()
                val carouselContentWidth = with(density) {
                    val photoSlotsWidth = (photoCardWidthPx * currentUris.size) +
                        (photoSpacingPx * (currentUris.size - 1).coerceAtLeast(0))
                    val addSlotWidth = photoSpacingPx + addPhotoCardWidthPx
                    (photoSlotsWidth + addSlotWidth).toDp()
                }
                val addPhotoPullConnection = remember(carouselScrollState, currentUris.size) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            if (showImageSourceDialog) return Offset.Zero
                            if (source != NestedScrollSource.UserInput || addPhotoPullPx <= 0f) return Offset.Zero
                            if (available.x <= 0f) return Offset.Zero

                            val shrink = minOf(addPhotoPullPx, available.x)
                            addPhotoPullPx -= shrink
                            return Offset(x = shrink, y = 0f)
                        }

                        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                            if (showImageSourceDialog) {
                                addPhotoPullPx = addPhotoPullThresholdPx
                                return Offset.Zero
                            }
                            if (source != NestedScrollSource.UserInput) {
                                resetAddPhotoPull()
                                return Offset.Zero
                            }

                            val isAtEnd = carouselScrollState.value >= carouselScrollState.maxValue - 1
                            if (!isAtEnd && addPhotoPullPx <= 0f) {
                                return Offset.Zero
                            }

                            val leftPull = -available.x
                            return when {
                                leftPull > 0f -> {
                                    addPhotoPullPx = (addPhotoPullPx + leftPull).coerceIn(0f, addPhotoPullMaxPx)
                                    if (addPhotoPullPx >= addPhotoPullThresholdPx) {
                                        openImageSourceFromPull()
                                    }
                                    Offset(x = available.x, y = 0f)
                                }
                                available.x > 0f && addPhotoPullPx > 0f -> {
                                    val shrink = minOf(addPhotoPullPx, available.x)
                                    addPhotoPullPx -= shrink
                                    Offset(x = shrink, y = 0f)
                                }
                                else -> Offset.Zero
                            }
                        }

                        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                            if (showImageSourceDialog) {
                                addPhotoPullPx = addPhotoPullThresholdPx
                                return Velocity.Zero
                            }
                            if (addPhotoPullPx >= addPhotoPullThresholdPx * 0.45f) {
                                openImageSourceFromPull()
                            } else {
                                resetAddPhotoPull()
                            }
                            return Velocity.Zero
                        }
                    }
                }

                fun currentCarouselScrollX(): Float {
                    return carouselScrollState.value.toFloat()
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(photoCardHeight)
                        .nestedScroll(addPhotoPullConnection)
                ) {
                    val viewportWidthPx = with(density) { maxWidth.toPx() }
                    val autoScrollEdgePx = with(density) { 88.dp.toPx() }
                    val dragAutoScrollActivationPx = with(density) { 16.dp.toPx() }
                    val maxAutoScrollVelocityPx = with(density) { 7.dp.toPx() }

                    fun updateDragAutoScroll() {
                        if (draggedPhotoStartIndex < 0 || draggedPhotoUri == null || !draggedPhotoHasMoved) {
                            dragAutoScrollVelocityPx = 0f
                            return
                        }

                        val draggedLeftInViewport = draggedPhotoStartViewportX + draggedPhotoOffsetX
                        val draggedRightInViewport = draggedLeftInViewport + photoCardWidthPx
                        dragAutoScrollVelocityPx = when {
                            draggedRightInViewport > viewportWidthPx - autoScrollEdgePx -> {
                                val edgeProgress = (
                                    (draggedRightInViewport - (viewportWidthPx - autoScrollEdgePx)) /
                                        autoScrollEdgePx
                                ).coerceIn(0f, 1f)
                                edgeProgress * edgeProgress * maxAutoScrollVelocityPx
                            }
                            draggedLeftInViewport < autoScrollEdgePx -> {
                                val edgeProgress = ((autoScrollEdgePx - draggedLeftInViewport) / autoScrollEdgePx)
                                    .coerceIn(0f, 1f)
                                -edgeProgress * edgeProgress * maxAutoScrollVelocityPx
                            }
                            else -> 0f
                        }
                    }

                    LaunchedEffect(draggedPhotoUri) {
                        while (draggedPhotoUri != null) {
                            updateDragAutoScroll()
                            val velocity = dragAutoScrollVelocityPx
                            if (velocity != 0f) {
                                val consumedScroll = carouselScrollState.scrollBy(velocity)
                                if (abs(consumedScroll) < 0.5f) {
                                    dragAutoScrollVelocityPx = 0f
                                } else {
                                    updateDraggedPhotoTarget(currentCarouselScrollX())
                                }
                            }
                            delay(16L)
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize()
                            .horizontalScroll(carouselScrollState)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(carouselContentWidth)
                                .height(photoCardHeight)
                        ) {
                            currentUris.forEachIndexed { index, uri ->
                                val isDragging = draggedPhotoUri == uri
                                val targetShift = when {
                                    isDragging || draggedPhotoStartIndex < 0 || draggedPhotoTargetIndex < 0 -> 0f
                                    draggedPhotoTargetIndex > draggedPhotoStartIndex &&
                                        index > draggedPhotoStartIndex &&
                                        index <= draggedPhotoTargetIndex -> -photoReorderStepPx
                                    draggedPhotoTargetIndex < draggedPhotoStartIndex &&
                                        index >= draggedPhotoTargetIndex &&
                                        index < draggedPhotoStartIndex -> photoReorderStepPx
                                    else -> 0f
                                }
                                val animatedShift by animateFloatAsState(
                                    targetValue = targetShift,
                                    animationSpec = tween(durationMillis = 180),
                                    label = "photo-reorder-shift"
                                )

                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                x = ((index * photoReorderStepPx) + animatedShift - addPhotoPushPx).roundToInt(),
                                                y = 0
                                            )
                                        }
                                        .size(width = photoCardWidth, height = photoCardHeight)
                                        .graphicsLayer {
                                            alpha = if (isDragging) 0f else 1f
                                            shape = photoShape
                                            clip = true
                                        }
                                        .pointerInput(uri, currentUris.size, photoShape) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { startOffset ->
                                                    if (!isPointInsideShape(
                                                            point = startOffset,
                                                            size = size.toSize(),
                                                            shape = photoShape,
                                                            density = density,
                                                            layoutDirection = layoutDirection
                                                        )
                                                    ) {
                                                        return@detectDragGesturesAfterLongPress
                                                    }
                                                    val currentScroll = currentCarouselScrollX()
                                                    draggedPhotoUri = uri
                                                    draggedPhotoStartIndex = currentUris.indexOf(uri)
                                                    draggedPhotoTargetIndex = draggedPhotoStartIndex
                                                    draggedPhotoStartScrollX = currentScroll
                                                    draggedPhotoStartViewportX =
                                                        draggedPhotoStartIndex * photoReorderStepPx - currentScroll
                                                    draggedPhotoOffsetX = 0f
                                                    draggedPhotoHasMoved = false
                                                    dragAutoScrollVelocityPx = 0f
                                                },
                                                onDragEnd = { finishPhotoDrag() },
                                                onDragCancel = { clearPhotoDrag() },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    if (draggedPhotoStartIndex >= 0) {
                                                        draggedPhotoOffsetX += dragAmount.x
                                                        if (!draggedPhotoHasMoved && abs(draggedPhotoOffsetX) >= dragAutoScrollActivationPx) {
                                                            draggedPhotoHasMoved = true
                                                        }
                                                        updateDraggedPhotoTarget(currentCarouselScrollX())
                                                        updateDragAutoScroll()
                                                    }
                                                }
                                            )
                                        }
                                ) {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            // Un appui simple ouvre la photo en plein ecran ; l'appui long
                                            // reste pris par le glisser-deposer de reordonnancement, y compris
                                            // quand on releve le doigt sans avoir bouge la vignette.
                                            .clickable(
                                                onClickLabel = stringResource(R.string.appstrings_full_screen_photo_desc)
                                            ) {
                                                if (draggedPhotoUri == null) {
                                                    safeClick { fullScreenPhotoIndex = currentUris.indexOf(uri) }
                                                }
                                            },
                                        shape = photoShape,
                                        colors = CardDefaults.cardColors(containerColor = surfaceColor)
                                    ) {
                                        RotatedPhotoPreview(
                                            model = uri,
                                            rotationDegrees = photoRotations[uri] ?: 0,
                                            cardWidth = photoCardWidth,
                                            cardHeight = photoCardHeight
                                        )
                                    }
                                    // Rotation d'un quart de tour vers la gauche
                                    IconButton(
                                        onClick = { safeClick { rotatePhotoLeft(uri) } },
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(sizing.spacing(if (useOneUi) 16.dp else 8.dp))
                                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                            .size(sizing.component(32.dp))
                                    ) {
                                        Icon(
                                            Icons.Default.Rotate90DegreesCcw,
                                            contentDescription = stringResource(R.string.appstrings_upload_sq_rotate_left),
                                            tint = Color.White,
                                            modifier = Modifier.size(sizing.component(16.dp))
                                        )
                                    }
                                    // Bouton de suppression avec marge dynamique
                                    IconButton(
                                        onClick = { safeClick { removePhoto(uri) } },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            // NOUVEAU : 16.dp pour OneUI (radius 32), 8.dp pour Classique (radius 24)
                                            .padding(sizing.spacing(if (useOneUi) 16.dp else 8.dp))
                                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                            .size(sizing.component(32.dp))
                                    ) {
                                        Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(sizing.component(16.dp)))
                                    }
                                    PhotoPositionBadge(
                                        position = index + 1,
                                        total = currentUris.size,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(sizing.spacing(if (useOneUi) 16.dp else 8.dp))
                                    )
                                }
                            }

                            val addPhotoExtraWidth = addPhotoExpandedWidth * addPhotoPullProgress
                            val addPhotoIconScale = 1f + (addPhotoPullProgress * 0.25f)
                            val addPhotoBorderWidth = 2.dp + (2.dp * addPhotoPullProgress)
                            Card(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            x = ((currentUris.size * photoReorderStepPx) - addPhotoPushPx).roundToInt(),
                                            y = 0
                                        )
                                    }
                                    .size(width = addPhotoCardWidth + addPhotoExtraWidth, height = photoCardHeight)
                                    .clip(photoShape)
                                    .clickable { safeClick { showImageSourceDialog = true } },
                                shape = photoShape,
                                colors = CardDefaults.cardColors(containerColor = surfaceColor.copy(alpha = 0.3f)),
                                border = BorderStroke(addPhotoBorderWidth, activeColor.copy(alpha = 0.5f + (0.35f * addPhotoPullProgress)))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        null,
                                        modifier = Modifier
                                            .size(sizing.component(36.dp))
                                            .graphicsLayer {
                                                scaleX = addPhotoIconScale
                                                scaleY = addPhotoIconScale
                                            },
                                        tint = activeColor
                                    )
                                }
                            }
                        }
                    }

                    val draggedUri = draggedPhotoUri
                    if (draggedUri != null && draggedPhotoStartIndex >= 0) {
                        val draggedPosition = (
                            if (draggedPhotoTargetIndex >= 0) draggedPhotoTargetIndex else draggedPhotoStartIndex
                        ).coerceIn(0, currentUris.lastIndex) + 1
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (draggedPhotoStartViewportX + draggedPhotoOffsetX).roundToInt(),
                                        y = 0
                                    )
                                }
                                .size(width = photoCardWidth, height = photoCardHeight)
                                .zIndex(1f)
                                .graphicsLayer {
                                    shape = photoShape
                                    clip = true
                                    val dragScale = 1.03f
                                    scaleX = dragScale
                                    scaleY = dragScale
                                }
                        ) {
                            Card(
                                modifier = Modifier.fillMaxSize(),
                                shape = photoShape,
                                colors = CardDefaults.cardColors(containerColor = surfaceColor)
                            ) {
                                RotatedPhotoPreview(
                                    model = draggedUri,
                                    rotationDegrees = photoRotations[draggedUri] ?: 0,
                                    cardWidth = photoCardWidth,
                                    cardHeight = photoCardHeight
                                )
                            }
                            IconButton(
                                onClick = {},
                                enabled = false,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(sizing.spacing(if (useOneUi) 16.dp else 8.dp))
                                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                    .size(sizing.component(32.dp))
                            ) {
                                Icon(
                                    Icons.Default.Rotate90DegreesCcw,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(sizing.component(16.dp))
                                )
                            }
                            IconButton(
                                onClick = {},
                                enabled = false,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(sizing.spacing(if (useOneUi) 16.dp else 8.dp))
                                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                    .size(sizing.component(32.dp))
                            ) {
                                Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(sizing.component(16.dp)))
                            }
                            PhotoPositionBadge(
                                position = draggedPosition,
                                total = currentUris.size,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(sizing.spacing(if (useOneUi) 16.dp else 8.dp))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

            Surface(
                onClick = { stripExifBeforeUpload = !stripExifBeforeUpload },
                modifier = Modifier.fillMaxWidth(),
                shape = blockShape,
                border = BorderStroke(
                    1.dp,
                    if (stripExifBeforeUpload) activeColor.copy(alpha = 0.55f) else textColor.copy(alpha = 0.16f)
                ),
                color = if (stripExifBeforeUpload) activeColor.copy(alpha = 0.12f) else surfaceColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(14.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.DeleteSweep,
                        contentDescription = null,
                        tint = if (stripExifBeforeUpload) activeColor else textColor.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.width(sizing.spacing(16.dp)))
                    Text(
                        text = stringResource(R.string.appstrings_upload_sq_strip_exif),
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold,
                        color = textColor
                    )
                    GeoTowerSwitch(
                        checked = stripExifBeforeUpload,
                        onCheckedChange = { stripExifBeforeUpload = it },
                        useOneUi = useOneUi,
                        checkedColor = activeColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

            // --- 3. CHAMP DESCRIPTION ---
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.appstrings_upload_sq_desc_placeholder), color = textColor.copy(alpha = 0.5f)) },
                minLines = 3, shape = blockShape,
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = surfaceColor, focusedContainerColor = surfaceColor, unfocusedTextColor = textColor, focusedTextColor = textColor)
            )

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

            // Récapitulatif
            Card(modifier = Modifier.fillMaxWidth(), shape = blockShape, colors = CardDefaults.cardColors(containerColor = surfaceColor)) {
                Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, tint = activeColor)
                    Spacer(Modifier.width(sizing.spacing(16.dp)))
                    Column {
                        Text("${stringResource(R.string.appstrings_upload_sq_target_site)} $siteId", fontWeight = FontWeight.Bold, color = textColor)
                        Text(
                            "${stringResource(if (targetOperatorNames.size > 1) R.string.appstrings_upload_sq_target_operators else R.string.appstrings_upload_sq_target_operator)} $targetOperatorLabel",
                            fontSize = sizing.text(14.sp),
                            color = textColor.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

            // --- 4. BOUTON D'ENVOI ---
            Button(
                onClick = {
                    safeClick {
                        if (currentUris.isNotEmpty()) {
                            showConfirmDialog = true
                        }
                    }
                },
                enabled = currentUris.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(sizing.component(56.dp)),
                shape = buttonShape,
                colors = ButtonDefaults.buttonColors(containerColor = activeColor)
            ) {
                Icon(Icons.Default.CloudUpload, null)
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(pluralStringResource(R.plurals.upload_sq_button, currentUris.size, currentUris.size), fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
            Text(stringResource(R.string.appstrings_upload_sq_limit), fontSize = sizing.text(12.sp), color = textColor.copy(alpha = 0.5f))
        }
        }

        // --- 4bis. VISIONNEUSE PLEIN ECRAN ---
        val openedPhotoIndex = fullScreenPhotoIndex
        if (openedPhotoIndex != null && currentUris.isNotEmpty()) {
            SignalQuestPhotoViewer(
                uris = currentUris,
                rotations = photoRotations,
                initialIndex = openedPhotoIndex,
                onDismiss = { fullScreenPhotoIndex = null }
            )
        } else if (openedPhotoIndex != null) {
            LaunchedEffect(Unit) { fullScreenPhotoIndex = null }
        }

        if (showImageSourceDialog) {
            fr.geotower.ui.components.GeoTowerAlertDialog(
                onDismissRequest = {
                    showImageSourceDialog = false
                    resetAddPhotoPull()
                },
                shape = blockShape,
                containerColor = dialogContainerColor,
                title = { Text(stringResource(R.string.appstrings_add_photos), fontWeight = FontWeight.Bold, color = textColor) },
                text = {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))) {
                        Button(
                            onClick = {
                                safeClick {
                                    showImageSourceDialog = false
                                    resetAddPhotoPull()
                                    launchCameraCaptureWithStorageCheck()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(sizing.component(56.dp)),
                            shape = buttonShape,
                            colors = ButtonDefaults.buttonColors(containerColor = activeColor)
                        ) {
                            Icon(Icons.Default.PhotoCamera, null)
                            Spacer(Modifier.width(sizing.spacing(8.dp)))
                            Text(stringResource(R.string.appstrings_camera), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                safeClick {
                                    showImageSourceDialog = false
                                    resetAddPhotoPull()
                                    launchGalleryPicker()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(sizing.component(56.dp)),
                            shape = buttonShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = textColor),
                            border = BorderStroke(1.dp, textColor.copy(alpha = 0.3f))
                        ) {
                            Icon(Icons.Default.PhotoLibrary, null)
                            Spacer(Modifier.width(sizing.spacing(8.dp)))
                            Text(stringResource(R.string.appstrings_gallery), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                safeClick {
                                    showImageSourceDialog = false
                                    resetAddPhotoPull()
                                    documentPickerLauncher.launch(arrayOf("image/*"))
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(sizing.component(56.dp)),
                            shape = buttonShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = textColor),
                            border = BorderStroke(1.dp, textColor.copy(alpha = 0.3f))
                        ) {
                            Icon(Icons.Default.FolderOpen, null)
                            Spacer(Modifier.width(sizing.spacing(8.dp)))
                            Text(stringResource(R.string.appstrings_external_photo_files), fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {}
            )
        }

        // --- 5. POP-UP DE CONFIRMATION AVEC LA CARTE ---
        if (showConfirmDialog) {
            fr.geotower.ui.components.GeoTowerAlertDialog(
                onDismissRequest = { showConfirmDialog = false },
                shape = blockShape,
                title = { Text(text = stringResource(R.string.appstrings_upload_confirm_title), fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
                    ) {
                        Text(text = pluralStringResource(R.plurals.upload_confirm_message, currentUris.size, currentUris.size))

                        // La question porte sur TOUTES les cibles : un envoi part vers chacune, donc
                        // chacune est nommee ici (et tracee sur la carte juste en dessous).
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp))
                        ) {
                            Text(
                                text = stringResource(
                                    if (targetOperatorNames.size > 1) {
                                        R.string.appstrings_upload_sq_target_operators
                                    } else {
                                        R.string.appstrings_upload_sq_target_operator
                                    }
                                ),
                                fontSize = sizing.text(13.sp),
                                color = textColor.copy(alpha = 0.7f),
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                            targetOperatorNames.forEach { name ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    operatorDisplayColor(name)?.let { argb ->
                                        Box(
                                            modifier = Modifier
                                                .size(sizing.component(10.dp))
                                                .clip(CircleShape)
                                                .background(Color(argb))
                                        )
                                        Spacer(Modifier.width(sizing.spacing(8.dp)))
                                    }
                                    Text(
                                        text = operatorDisplayLabel(name),
                                        fontWeight = FontWeight.SemiBold,
                                        color = textColor
                                    )
                                }
                            }
                        }

                        // NOUVEAU : LA MINI-CARTE DANS LE POP-UP (montée après la première frame pour un affichage instantané)
                        var showMiniMap by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            delay(80L)
                            showMiniMap = true
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(sizing.component(160.dp))
                                .clip(mapShape)
                                .background(surfaceColor.copy(alpha = 0.5f))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), mapShape)
                        ) {
                            if (showMiniMap) {
                            // ✅ 1. On prépare l'antenne et les couleurs avant la carte
                            val rawPrimaryColor = MaterialTheme.colorScheme.primary.toArgb()
                            val isColorTooLight = androidx.core.graphics.ColorUtils.calculateLuminance(rawPrimaryColor) > 0.85
                            val safePrimaryColor = if (isColorTooLight) android.graphics.Color.parseColor("#2196F3") else rawPrimaryColor

                            // Une entree par operateur cible : le marqueur trace alors les azimuts de
                            // chaque station, chacun a la couleur de son operateur.
                            val mappedAntennas = remember(siteId, targetOperators, lat, lon) {
                                targetOperators.map { target ->
                                    LocalisationEntity(
                                        idAnfr = siteId,
                                        operateur = target.operator,
                                        latitude = lat,
                                        longitude = lon,
                                        azimuts = target.azimuts,
                                        codeInsee = null,
                                        azimutsFh = null,
                                        techMask = 0,
                                        bandMask = 0
                                    )
                                }
                            }

                            val useMapLibreMiniMap = fr.geotower.utils.MapEngineConfig.isMapLibre2DActive(effectiveProvider)
                            if (useMapLibreMiniMap) {
                                val miniStyleUri = fr.geotower.utils.MapEngineConfig.resolveMapLibreStyleUri(
                                    prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, android.content.Context.MODE_PRIVATE),
                                    effectiveProvider = effectiveProvider,
                                    ignStyle = ignStyle
                                )
                                fr.geotower.ui.screens.map.MapLibreMapView(
                                    centerLat = lat,
                                    centerLon = lon,
                                    zoom = fr.geotower.utils.MapEngineConfig.osmZoomToMapLibre(17.5, context),
                                    bearing = 0f,
                                    userLatitude = null,
                                    userLongitude = null,
                                    userHeading = 0f,
                                    primaryColorInt = safePrimaryColor,
                                    antennas = mappedAntennas,
                                    sitesHs = emptyList(),
                                    clusterStrength = AppConfig.mapClusterStrength.intValue,
                                    satelliteMarkerContrast = MapUtils.isSatelliteBasemap(effectiveProvider, ignStyle) || miniStyleUri.contains("dark"),
                                    styleUri = miniStyleUri,
                                    gesturesEnabled = false,
                                    rotationEnabled = false,
                                    isFlat2D = true,
                                    miniMapZoomScaling = true,
                                    onCameraChange = { _, _, _, _ -> },
                                    onViewportChanged = { _, _, _, _, _ -> },
                                    onSiteClick = {},
                                    useTextureMode = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    MapView(ctx).apply {
                                        setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                                        setMultiTouchControls(false)
                                        setOnTouchListener { _, _ -> true } // Bloque le tactile manuel
                                        zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
                                        controller.setZoom(17.5)
                                        controller.setCenter(GeoPoint(lat, lon))

                                        // ✅ 2. ON UTILISE TON SUPER MARQUEUR DÉDIÉ (Celui qui trace les lignes !)
                                        val marker = fr.geotower.ui.components.MiniMapAntennaMarker(
                                            this,
                                            mappedAntennas,
                                            safePrimaryColor,
                                            primaryTargetOperator
                                        ).apply {
                                            position = GeoPoint(lat, lon)
                                            setAnchor(org.osmdroid.views.overlay.Marker.ANCHOR_CENTER, org.osmdroid.views.overlay.Marker.ANCHOR_CENTER)
                                            infoWindow = null
                                            setOnMarkerClickListener { _, _ -> true }
                                        }
                                        overlays.add(marker)
                                    }
                                },
                                update = { map ->
                                    // 🗺️ LOGIQUE HORS-LIGNE
                                    if (effectiveProvider == 4) {
                                        if (mapFiles.isNotEmpty()) {
                                            if (map.tileProvider !is MapsForgeTileProvider) {
                                                runCatching {
                                                    val forgeSource = MapsForgeTileSource.createFromFiles(
                                                        mapFiles,
                                                        InternalRenderTheme.OSMARENDER,
                                                        "osmarender"
                                                    )
                                                    val forgeProvider = MapsForgeTileProvider(
                                                        org.osmdroid.tileprovider.util.SimpleRegisterReceiver(context),
                                                        forgeSource,
                                                        null
                                                    )
                                                    map.tileProvider = forgeProvider
                                                }.onFailure {
                                                    mapFiles = emptyArray()
                                                    effectiveProvider = 1
                                                    AppConfig.mapProvider.value = 1
                                                    if (map.tileProvider is MapsForgeTileProvider) {
                                                        map.tileProvider = MapTileProviderBasic(context)
                                                    }
                                                    runCatching { map.setTileSource(MapUtils.OSM_Source) }
                                                }
                                            }
                                        } else {
                                            AppConfig.mapProvider.value = 1
                                        }
                                    } else {
                                        // 🌐 LOGIQUE EN LIGNE
                                        if (map.tileProvider is MapsForgeTileProvider) {
                                            map.tileProvider = MapTileProviderBasic(context)
                                        }

                                        val newSource = when (effectiveProvider) {
                                            1 -> if (ignStyle == 2) MapUtils.EsriSource.SATELLITE else MapUtils.OSM_Source
                                            3 -> org.osmdroid.tileprovider.tilesource.TileSourceFactory.OpenTopo
                                            else -> if (ignStyle == 2) MapUtils.IgnSource.SATELLITE else MapUtils.IgnSource.PLAN_IGN
                                        }
                                        if (map.tileProvider.tileSource.name() != newSource.name()) {
                                            map.setTileSource(newSource)
                                        }
                                    }

                                    // L'inversion de couleurs si IGN sombre
                                    val shouldInvertColors = (effectiveProvider == 0 && ignStyle == 1)
                                    map.overlayManager.tilesOverlay.setColorFilter(if (shouldInvertColors) MapUtils.getInvertFilter() else null)

                                    // Sur orthophoto seulement, marqueur et azimuts sont cernés d'un liseré.
                                    val satelliteMarkerContrast = MapUtils.isSatelliteBasemap(effectiveProvider, ignStyle)

                                    // ✅ 3. ON MET À JOUR LE MARQUEUR PERSONNALISÉ
                                    val marker = map.overlays.filterIsInstance<fr.geotower.ui.components.MiniMapAntennaMarker>().firstOrNull()
                                    if (marker != null) {
                                        marker.satelliteContrast = satelliteMarkerContrast
                                        marker.icon = MapUtils.createAdaptiveMarker(
                                            context,
                                            mappedAntennas,
                                            true,
                                            primaryTargetOperator,
                                            satelliteContrast = satelliteMarkerContrast
                                        )
                                    }
                                    map.invalidate()
                                }
                            )
                            }
                            }
                        }
                    }
                },
                containerColor = dialogContainerColor,
                titleContentColor = textColor,
                textContentColor = textColor,
                confirmButton = {
                    Button(
                        onClick = {
                            safeClick {
                                showConfirmDialog = false
                                val sources = currentUris.map { uri ->
                                    SignalQuestUploadSource(
                                        uriString = uri,
                                        userRotationDegrees = photoRotations[uri] ?: 0
                                    )
                                }
                                onStartUpload(sources, description, stripExifBeforeUpload, targetOperatorNames)
                            }
                        },
                        shape = buttonShape,
                        colors = ButtonDefaults.buttonColors(containerColor = activeColor)
                    ) {
                        Text(stringResource(R.string.appstrings_validate), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { safeClick { showConfirmDialog = false } }) {
                        Text(stringResource(R.string.appstrings_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }
    }
}

// Les cibles portent le nom attendu par SignalQuest (« ORANGE », « SFR »...) : on affiche le libelle
// et la couleur de l'operateur, comme partout ailleurs dans l'app.
private fun operatorSpecFor(operatorName: String) =
    OperatorColors.keyFor(operatorName)?.let { OperatorColors.specForKey(it) }

private fun operatorDisplayLabel(operatorName: String): String {
    return operatorSpecFor(operatorName)?.label ?: operatorName
}

private fun operatorDisplayColor(operatorName: String): Long? {
    return operatorSpecFor(operatorName)?.colorArgb
}

// La photo est cadree dans la carte APRES rotation : sur un quart de tour, on la compose dans une
// boite aux dimensions inversees, sinon le recadrage laisserait des bandes vides sur les cotes.
@Composable
private fun RotatedPhotoPreview(
    model: Any?,
    rotationDegrees: Int,
    cardWidth: Dp,
    cardHeight: Dp,
    modifier: Modifier = Modifier
) {
    val isQuarterTurned = (rotationDegrees / 90) % 2 != 0
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = model,
            contentDescription = null,
            modifier = Modifier
                .size(
                    width = if (isQuarterTurned) cardHeight else cardWidth,
                    height = if (isQuarterTurned) cardWidth else cardHeight
                )
                .graphicsLayer { rotationZ = rotationDegrees.toFloat() },
            contentScale = ContentScale.Crop
        )
    }
}

private const val SQ_VIEWER_MIN_SCALE = 1f
private const val SQ_VIEWER_MAX_SCALE = 5f
private const val SQ_VIEWER_ZOOM_THRESHOLD = 1.05f
private const val SQ_VIEWER_DOUBLE_TAP_SCALE = 2.5f

// Visionneuse plein ecran des photos en attente d'envoi : on y voit le fichier local tel qu'il partira,
// quart de tour manuel compris, avec pincement et double appui pour zoomer.
@Composable
private fun SignalQuestPhotoViewer(
    uris: List<String>,
    rotations: Map<String, Int>,
    initialIndex: Int,
    onDismiss: () -> Unit
) {
    if (uris.isEmpty()) return
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val scope = rememberCoroutineScope()
    val infiniteLoop = AppConfig.photoCarouselInfiniteLoop.value && uris.size > 1
    val startIndex = initialIndex.coerceIn(0, uris.lastIndex)
    val pagerPageCount = photoCarouselPageCount(uris.size, infiniteLoop)
    val initialPagerPage = photoCarouselInitialPage(startIndex, uris.size, infiniteLoop)
    val pagerState = rememberPagerState(initialPage = initialPagerPage, pageCount = { pagerPageCount })
    val currentPhotoIndex = photoCarouselRealIndex(pagerState.currentPage, uris.size, infiniteLoop)

    var scale by remember { mutableFloatStateOf(SQ_VIEWER_MIN_SCALE) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var viewerSize by remember { mutableStateOf(IntSize.Zero) }

    // Le zoom repart de zero des qu'on change de photo.
    LaunchedEffect(pagerState.currentPage) {
        scale = SQ_VIEWER_MIN_SCALE
        offset = Offset.Zero
    }

    // Le deplacement reste borne a l'ecran : agrandie, la photo ne peut pas sortir du cadre.
    fun clampedOffset(rawOffset: Offset, atScale: Float): Offset {
        if (atScale <= SQ_VIEWER_ZOOM_THRESHOLD || viewerSize == IntSize.Zero) return Offset.Zero
        val maxX = (viewerSize.width * (atScale - 1f)) / 2f
        val maxY = (viewerSize.height * (atScale - 1f)) / 2f
        return Offset(rawOffset.x.coerceIn(-maxX, maxX), rawOffset.y.coerceIn(-maxY, maxY))
    }

    val overlayButtonBg = Color.Black.copy(alpha = 0.45f)
    val overlayContent = Color.White

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        FullScreenDialogWindow()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.97f))
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = scale <= SQ_VIEWER_ZOOM_THRESHOLD
            ) { page ->
                // Le pincement agrandit autour des doigts, pas autour du centre de l'ecran.
                val transformState = rememberTransformableState { centroid, zoomChange, panChange, _ ->
                    if (pagerState.currentPage != page) return@rememberTransformableState
                    val previousScale = scale
                    val rawScale = (previousScale * zoomChange).coerceIn(SQ_VIEWER_MIN_SCALE, SQ_VIEWER_MAX_SCALE)
                    val nextScale = if (rawScale < SQ_VIEWER_ZOOM_THRESHOLD) SQ_VIEWER_MIN_SCALE else rawScale
                    if (nextScale <= SQ_VIEWER_ZOOM_THRESHOLD) {
                        scale = SQ_VIEWER_MIN_SCALE
                        offset = Offset.Zero
                    } else {
                        val scaleRatio = nextScale / previousScale.coerceAtLeast(SQ_VIEWER_MIN_SCALE)
                        val center = Offset(viewerSize.width / 2f, viewerSize.height / 2f)
                        val centroidFromCenter = if (centroid == Offset.Unspecified) Offset.Zero else centroid - center
                        scale = nextScale
                        offset = clampedOffset(
                            offset * scaleRatio + centroidFromCenter * (1f - scaleRatio) + panChange,
                            nextScale
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { viewerSize = it }
                        .pointerInput(page) {
                            detectTapGestures(
                                onDoubleTap = { tapOffset ->
                                    if (scale > SQ_VIEWER_ZOOM_THRESHOLD) {
                                        scale = SQ_VIEWER_MIN_SCALE
                                        offset = Offset.Zero
                                    } else {
                                        val center = Offset(viewerSize.width / 2f, viewerSize.height / 2f)
                                        val tapFromCenter = tapOffset - center
                                        scale = SQ_VIEWER_DOUBLE_TAP_SCALE
                                        offset = clampedOffset(
                                            tapFromCenter * (1f - SQ_VIEWER_DOUBLE_TAP_SCALE),
                                            SQ_VIEWER_DOUBLE_TAP_SCALE
                                        )
                                    }
                                }
                            )
                        }
                        .transformable(
                            state = transformState,
                            canPan = { scale > SQ_VIEWER_ZOOM_THRESHOLD },
                            lockRotationOnZoomPan = true
                        )
                ) {
                    val pageUri = uris[photoCarouselRealIndex(page, uris.size, infiniteLoop)]
                    RotatedFullScreenPhoto(
                        model = pageUri,
                        rotationDegrees = rotations[pageUri] ?: 0,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (pagerState.currentPage == page) {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offset.x
                                    translationY = offset.y
                                }
                            }
                    )
                }
            }

            // Fermeture (haut-droite), alignee sur la croix des miniatures.
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(sizing.spacing(12.dp))
                    .size(sizing.component(32.dp))
                    .background(overlayButtonBg, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.appstrings_close),
                    tint = overlayContent,
                    modifier = Modifier.size(sizing.component(18.dp))
                )
            }

            // Fleche precedente.
            if ((infiniteLoop || pagerState.currentPage > 0) && scale <= SQ_VIEWER_ZOOM_THRESHOLD) {
                IconButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = sizing.spacing(8.dp))
                        .size(sizing.component(36.dp))
                        .background(overlayButtonBg, CircleShape)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.appstrings_previous),
                        tint = overlayContent
                    )
                }
            }
            // Fleche suivante.
            if ((infiniteLoop || pagerState.currentPage < pagerPageCount - 1) && scale <= SQ_VIEWER_ZOOM_THRESHOLD) {
                IconButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(pagerPageCount - 1)) } },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = sizing.spacing(8.dp))
                        .size(sizing.component(36.dp))
                        .background(overlayButtonBg, CircleShape)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.appstrings_next),
                        tint = overlayContent
                    )
                }
            }

            PhotoPositionBadge(
                position = currentPhotoIndex + 1,
                total = uris.size,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = sizing.spacing(20.dp))
            )
        }
    }
}

// Meme principe que la miniature : sur un quart de tour on cadre dans une boite aux dimensions
// inversees, sinon l'image pivotee deborderait de l'ecran.
@Composable
private fun RotatedFullScreenPhoto(
    model: Any?,
    rotationDegrees: Int,
    modifier: Modifier = Modifier
) {
    val isQuarterTurned = (rotationDegrees / 90) % 2 != 0
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = model,
            contentDescription = stringResource(R.string.appstrings_full_screen_photo_desc),
            modifier = Modifier
                .size(
                    width = if (isQuarterTurned) maxHeight else maxWidth,
                    height = if (isQuarterTurned) maxWidth else maxHeight
                )
                .graphicsLayer { rotationZ = rotationDegrees.toFloat() },
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun PhotoPositionBadge(
    position: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Text(
        text = "$position/$total",
        color = Color.White,
        fontSize = sizing.text(13.sp),
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(999.dp))
            .padding(horizontal = sizing.spacing(10.dp), vertical = sizing.spacing(5.dp))
    )
}
