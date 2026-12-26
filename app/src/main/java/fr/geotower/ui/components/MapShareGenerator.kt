package fr.geotower.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import fr.geotower.data.share.ShareHistoryStore
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLogger
import fr.geotower.utils.MapUtils
import fr.geotower.utils.SharePrefs
import java.io.File
import java.io.FileOutputStream
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import fr.geotower.R
import fr.geotower.ui.theme.GeoTowerExportUiStyleProvider
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG_MAP_SHARE = "GeoTowerMap"

private enum class MapShareDestination {
    Share,
    Clipboard
}

private fun shareOrCopyMapImageUri(
    context: Context,
    uri: Uri,
    label: String,
    chooserTitle: String,
    destination: MapShareDestination,
    copiedMessage: String
) {
    val clipData = ClipData.newUri(context.contentResolver, label, uri)
    when (destination) {
        MapShareDestination.Share -> {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_STREAM, uri)
                type = "image/png"
                this.clipData = clipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            // FLAG_ACTIVITY_NEW_TASK requis : contexte localisé (LocaleProvider), pas une Activity → sinon crash OnePlus.
            context.startActivity(Intent.createChooser(shareIntent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        MapShareDestination.Clipboard -> {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(clipData)
            Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun MapShareActionButtons(
    modifier: Modifier = Modifier,
    txtCopyImage: String,
    txtGenerateImage: String,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = sizing.component(6.dp),
        shadowElevation = sizing.component(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sizing.spacing(8.dp)),
            horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onCopyClick,
                modifier = Modifier
                    .weight(1f)
                    .height(sizing.component(56.dp)),
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.CenterStart).size(sizing.component(18.dp))
                    )
                    Text(
                        txtCopyImage,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(28.dp)),
                        style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = onShareClick,
                modifier = Modifier
                    .weight(1f)
                    .height(sizing.component(56.dp)),
                shape = CircleShape
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.CenterStart).size(sizing.component(18.dp))
                    )
                    Text(
                        txtGenerateImage,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(28.dp)),
                        style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun buildMapDeepLink(lat: Double, lon: Double, zoom: Double): String? {
    if (!lat.isUsableMapNumber() || !lon.isUsableMapNumber() || !zoom.isUsableMapNumber()) return null
    if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null

    return Uri.Builder()
        .scheme("geotower")
        .authority("map")
        .appendQueryParameter("lat", formatMapDeepLinkNumber(lat, 6))
        .appendQueryParameter("lon", formatMapDeepLinkNumber(lon, 6))
        .appendQueryParameter("zoom", formatMapDeepLinkNumber(zoom, 2))
        .build()
        .toString()
}

private fun formatMapDeepLinkNumber(value: Double, decimals: Int): String {
    return String.format(Locale.US, "%.${decimals}f", value)
        .trimEnd('0')
        .trimEnd('.')
}

private fun Double.isUsableMapNumber(): Boolean {
    return !isNaN() && !isInfinite()
}

private fun shareFullMapCapture(
    context: Context,
    currentView: View,
    mapBitmap: Bitmap?,
    forceDarkTheme: Boolean,
    txtTitle: String,
    txtGeneratedBy: String,
    txtShareSiteVia: String,
    incAttribution: Boolean,
    txtAttribution: String,
    incSpeedometer: Boolean,
    currentSpeed: String,
    incScale: Boolean, // ✅ AJOUT
    currentZoom: Double, // ✅ AJOUT
    currentLat: Double, // ✅ AJOUT
    incQrCode: Boolean,
    qrUri: String?,
    txtInitError: String,
    destination: MapShareDestination = MapShareDestination.Share,
    txtCopiedToClipboard: String = "",
    txtTimeSliderDate: String? = null,
    txtMeasureDistance: String? = null
) {
    try {
        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(currentView.findViewTreeLifecycleOwner())
            setViewTreeSavedStateRegistryOwner(currentView.findViewTreeSavedStateRegistryOwner())
            setViewTreeViewModelStoreOwner(currentView.findViewTreeViewModelStoreOwner())

            setContent {
                val colors = if (forceDarkTheme) darkColorScheme() else lightColorScheme()
                MaterialTheme(colorScheme = colors) {
                    GeoTowerExportUiStyleProvider {
                        Surface(color = MaterialTheme.colorScheme.background) {
                            Column(
                                modifier = Modifier
                                    .width(540.dp) // ✅ Un peu plus grand pour une meilleure résolution d'image
                                    .wrapContentHeight()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                            Text(text = txtTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)

                            // ✅ 1. ON CALCULE LES PROPORTIONS EXACTES DE TA CARTE
                            val mapRatio = if (mapBitmap != null) mapBitmap.width.toFloat() / mapBitmap.height.toFloat() else 1f

                            // ✅ 2. ON REMPLACE LA HAUTEUR FIXE PAR LE BON RATIO (aspectRatio)
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(mapRatio).clip(RoundedCornerShape(12.dp)).border(1.dp, Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(12.dp))) {
                                if (mapBitmap != null) {
                                    Image(
                                        bitmap = mapBitmap.asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }

                                // Superposition du compteur de vitesse et de la distance mesurée (haut gauche)
                                val showSpeedBadge = incSpeedometer && currentSpeed.isNotEmpty()
                                if (showSpeedBadge || txtMeasureDistance != null) {
                                    Column(
                                        modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (showSpeedBadge) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color.White.copy(alpha = 0.8f)
                                            ) {
                                                Text(
                                                    text = currentSpeed,
                                                    color = Color.Black,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                )
                                            }
                                        }
                                        if (txtMeasureDistance != null) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color.White.copy(alpha = 0.85f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Straighten,
                                                        contentDescription = null,
                                                        tint = Color(0xFF3B5998),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = txtMeasureDistance,
                                                        color = Color.Black,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Superposition de la date du slider temporel (mois + année)
                                if (txtTimeSliderDate != null) {
                                    Surface(
                                        modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White.copy(alpha = 0.85f)
                                    ) {
                                        Text(text = txtTimeSliderDate, color = Color.Black, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    }
                                }

                                // Superposition de l'échelle
                                if (incScale) {
                                    // ✅ On passe le bottom padding de 24.dp à 40.dp pour bien la remonter
                                    CaptureScaleBar(zoom = currentZoom, latitude = currentLat, modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 40.dp))
                                }

                                // Superposition de l'attribution / Copyright
                                if (incAttribution && txtAttribution.isNotBlank()) {
                                    Surface(
                                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                                        color = Color.White.copy(alpha = 0.8f)
                                    ) {
                                        Text(
                                            text = txtAttribution,
                                            color = Color.Black,
                                            fontSize = 9.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(2.dp)
                                        )
                                    }
                                }
                            }

                            if (incQrCode && qrUri != null) {
                                MapShareQrBlock(qrUri)
                            }

                            Text(text = txtGeneratedBy, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.align(Alignment.CenterHorizontally))
                            }
                        }
                    }
                }
            }
        }

        val rootView = currentView.rootView as? ViewGroup ?: return
        composeView.translationX = 10000f
        rootView.addView(composeView)

        composeView.post {
            try {
                val displayMetrics = context.resources.displayMetrics
                val widthMeasureSpec = View.MeasureSpec.makeMeasureSpec(displayMetrics.widthPixels, View.MeasureSpec.EXACTLY)
                val heightMeasureSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)

                composeView.measure(widthMeasureSpec, heightMeasureSpec)
                composeView.layout(0, 0, composeView.measuredWidth, composeView.measuredHeight)

                val bitmap = Bitmap.createBitmap(composeView.measuredWidth, composeView.measuredHeight, Bitmap.Config.ARGB_8888)
                composeView.draw(Canvas(bitmap))
                rootView.removeView(composeView)

                val cachePath = File(context.cacheDir, "images")
                cachePath.mkdirs()
                val file = File(cachePath, "Geotower_map_capture.png")
                CoroutineScope(Dispatchers.Main).launch {
                    try {
                        withContext(Dispatchers.IO) {
                            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        }
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        shareOrCopyMapImageUri(
                            context = context,
                            uri = uri,
                            label = "Capture",
                            chooserTitle = txtShareSiteVia,
                            destination = destination,
                            copiedMessage = txtCopiedToClipboard
                        )
                    } catch (e: Exception) {
                        AppLogger.w(TAG_MAP_SHARE, "Map share capture failed", e)
                        Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                AppLogger.w(TAG_MAP_SHARE, "Map share capture failed", e)
                Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                rootView.removeView(composeView)
            }
        }
    } catch (e: Exception) { AppLogger.w(TAG_MAP_SHARE, "Map share initialization failed", e) }
}

@Composable
private fun MapShareQrBlock(qrUri: String) {
    val qrBitmap = remember(qrUri) { generateQrCodeBitmap(qrUri, 200) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (qrBitmap != null) {
            Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.brand_qr_code),
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(16.dp))
        }
        Column(horizontalAlignment = Alignment.Start) {
            Text(text = stringResource(R.string.appstrings_scan_to_open), fontSize = 11.sp, color = Color.Gray)
            Text(
                text = stringResource(R.string.appstrings_geo_tower_app),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapShareMenu(
    useOneUi: Boolean,
    globalMapRef: org.osmdroid.views.MapView?,
    currentSpeed: String,
    currentZoom: Double,
    currentLat: Double,
    azimuth: Float,
    measureOverlay: org.osmdroid.views.overlay.FolderOverlay? = null, // ✅ AJOUT : Le calque des mesures
    measureDistanceLabel: String? = null,
    timeSliderDateLabel: String? = null,
    /**
     * Repeint le repère « ma position » sur le canvas de la capture. Non nul uniquement quand le
     * rendu fluide est actif : dans ce mode le calque osmdroid ne dessine plus rien (le repère est
     * peint au-dessus de la carte), donc map.draw() rendrait une image sans point de localisation.
     */
    drawLocationMarker: ((Canvas) -> Unit)? = null,
    globalMapLibreRef: org.maplibre.android.maps.MapLibreMap? = null,
    centerLat: Double? = null,
    centerLon: Double? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentView = LocalView.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shareCaptureScope = rememberCoroutineScope()

    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

    val safeClick = rememberSafeClick()

    var showShareSheet by remember { mutableStateOf(false) }
    var showSelectionSheet by remember { mutableStateOf(false) }
    var selectedShareTheme by remember { mutableStateOf(false) }

    var incAzimuths by remember { mutableStateOf(SharePrefs.mapAzimuths.read(prefs)) }
    var incSpeedometer by remember { mutableStateOf(SharePrefs.mapSpeedometer.read(prefs)) }
    var incScale by remember { mutableStateOf(SharePrefs.mapScale.read(prefs)) }
    var incAttribution by remember { mutableStateOf(SharePrefs.mapAttribution.read(prefs)) }
    var incQrCode by remember { mutableStateOf(SharePrefs.mapQrEnabled.read(prefs)) }
    var incConfidential by remember { mutableStateOf(SharePrefs.mapConfidential.read(prefs)) }

    LaunchedEffect(showShareSheet) {
        if (showShareSheet) {
            incAzimuths = SharePrefs.mapAzimuths.read(prefs)
            incSpeedometer = SharePrefs.mapSpeedometer.read(prefs)
            incScale = SharePrefs.mapScale.read(prefs)
            incAttribution = SharePrefs.mapAttribution.read(prefs)
            incQrCode = SharePrefs.mapQrEnabled.read(prefs)
            incConfidential = SharePrefs.mapConfidential.read(prefs)
        }
    }

    val txtTitle = stringResource(R.string.appstrings_map_title)
    val txtGeneratedBy = stringResource(R.string.appstrings_generated_by)
    val txtShareSiteVia = stringResource(R.string.appstrings_share_site_via)
    val txtThemeLight = stringResource(R.string.appstrings_theme_light)
    val txtLightModeDesc = stringResource(R.string.appstrings_light_mode_desc)
    val txtThemeDark = stringResource(R.string.appstrings_theme_dark)
    val txtDarkModeDesc = stringResource(R.string.appstrings_dark_mode_desc)
    val txtShareAs = stringResource(R.string.appstrings_share_as)
    val txtImageContent = stringResource(R.string.appstrings_image_content)
    val txtShareConfidentialOption = stringResource(R.string.appstrings_share_confidential_option)
    val txtShareConfidentialDesc = stringResource(R.string.appstrings_share_confidential_desc)
    val txtGenerateImage = stringResource(R.string.appstrings_share_action_share)
    val txtCopyImage = stringResource(R.string.appstrings_copy)
    val txtPhotoCopiedToClipboard = stringResource(R.string.appstrings_photo_copied_to_clipboard)
    val txtInitError = stringResource(R.string.appstrings_init_error)

    val txtAzimuths = stringResource(R.string.appstrings_share_map_azimuths_option)
    val txtSpeedometer = stringResource(R.string.appstrings_share_map_speedometer_option)
    val txtScale = stringResource(R.string.appstrings_share_map_scale_option)
    val txtAttributionOption = stringResource(R.string.appstrings_share_map_attribution_option)
    val txtQrCode = stringResource(R.string.brand_qr_code)

    // Mêmes crédits que le coin bas gauche de la carte : une seule source de vérité,
    // sinon l'image partagée finit par citer un fournisseur qui n'a pas servi les tuiles.
    val activeCountry by fr.geotower.data.db.DatabaseCountryStore.activeCountryState
    val effectiveProvider = if (activeCountry == fr.geotower.data.db.DatabaseCountry.CA && AppConfig.mapProvider.intValue == 0) {
        1
    } else {
        AppConfig.mapProvider.intValue
    }
    val txtAttributionDesc = MapUtils.MapAttribution.text(
        effectiveProvider,
        AppConfig.ignStyle.intValue
    )

    // Le bouton doit rester géométriquement identique aux autres boutons de la carte
    // (boussole, position, zoom), qui dérivent tous de MapControlButtonDiameter = 54.dp.
    // Ce diamètre suit désormais le slider de taille d'interface (mapControlButtonDiameter
    // dans MapScreen), donc ce bouton-ci doit être scalé avec la même base 54.dp :
    // le laisser en dp bruts le désalignerait dès que le slider quitte 100 %.
    LiquidGlassSurface(
        useLiveBackdrop = true,
        shape = CircleShape,
        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(4.dp),
        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
        glassShadowElevation = 6.dp,
        modifier = modifier.size(sizing.component(54.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable { safeClick { showShareSheet = true } },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(sizing.component(24.dp)))
        }
    }

    if (showShareSheet) {
        fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = { showShareSheet = false }, sheetState = sheetState, containerColor = sheetBgColor) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(16.dp), end = sizing.spacing(16.dp))) {
                Text(txtShareAs, style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = sizing.spacing(24.dp)))
                fr.geotower.ui.components.ThemeOptionItem(iconVector = Icons.Outlined.LightMode, label = txtThemeLight, subLabel = txtLightModeDesc, useOneUi = useOneUi) { safeClick { selectedShareTheme = false; showShareSheet = false; showSelectionSheet = true } }
                Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                fr.geotower.ui.components.ThemeOptionItem(iconVector = Icons.Outlined.DarkMode, label = txtThemeDark, subLabel = txtDarkModeDesc, useOneUi = useOneUi) { safeClick { selectedShareTheme = true; showShareSheet = false; showSelectionSheet = true } }
            }
        }
    }

    if (showSelectionSheet) {
        fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = { showSelectionSheet = false }, sheetState = sheetState, containerColor = sheetBgColor) {
            Box(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = sizing.spacing(24.dp),
                            end = sizing.spacing(24.dp),
                            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + sizing.spacing(112.dp)
                        )
                ) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { safeClick { showSelectionSheet = false; showShareSheet = true } }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(sizing.component(24.dp))) }
                    Text(text = txtImageContent, style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.width(sizing.spacing(48.dp)))
                }

                Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                    // Azimuts
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp))) {
                        Text(txtAzimuths, modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyLarge))
                        GeoTowerSwitch(checked = incAzimuths, onCheckedChange = { incAzimuths = it }, useOneUi = useOneUi)
                    }
                    // Compteur de vitesse
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp))) {
                        Text(txtSpeedometer, modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyLarge))
                        GeoTowerSwitch(checked = incSpeedometer, onCheckedChange = { incSpeedometer = it }, useOneUi = useOneUi)
                    }
                    // Échelle
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp))) {
                        Text(txtScale, modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyLarge))
                        GeoTowerSwitch(checked = incScale, onCheckedChange = { incScale = it }, useOneUi = useOneUi)
                    }
                    // Crédits (Attribution)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp))) {
                        Text(txtAttributionOption, modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyLarge))
                        GeoTowerSwitch(checked = incAttribution, onCheckedChange = { incAttribution = it }, useOneUi = useOneUi)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp))) {
                        Text(txtQrCode, modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyLarge))
                        GeoTowerSwitch(checked = incQrCode, onCheckedChange = { incQrCode = it }, useOneUi = useOneUi)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Bouton Confidentiel
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp))) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(txtShareConfidentialOption, style = sizing.textStyle(MaterialTheme.typography.bodyLarge), fontWeight = FontWeight.Bold, color = if(incConfidential) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            Text(txtShareConfidentialDesc, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        GeoTowerSwitch(checked = incConfidential, onCheckedChange = { incConfidential = it }, useOneUi = useOneUi)
                    }
                }
            }

            fun startMapImageExport(destination: MapShareDestination) {
                showSelectionSheet = false

                // Le cadrage est lu au clic, avant que la capture ne déplace quoi que ce soit :
                // c'est lui qui permettra de rouvrir la carte au même endroit depuis l'historique.
                ShareHistoryStore.record(
                    context = context,
                    kind = ShareHistoryStore.KIND_MAP,
                    destination = when (destination) {
                        MapShareDestination.Clipboard -> ShareHistoryStore.DEST_CLIPBOARD
                        MapShareDestination.Share -> ShareHistoryStore.DEST_SHARE
                    },
                    latitude = if (globalMapLibreRef != null) {
                        centerLat ?: globalMapLibreRef.cameraPosition.target?.latitude ?: currentLat
                    } else {
                        globalMapRef?.mapCenter?.latitude
                    },
                    longitude = if (globalMapLibreRef != null) {
                        centerLon ?: globalMapLibreRef.cameraPosition.target?.longitude
                    } else {
                        globalMapRef?.mapCenter?.longitude
                    },
                    contents = ShareHistoryStore.contentsOf(
                        incAzimuths to ShareHistoryStore.CONTENT_AZIMUTHS,
                        incSpeedometer to ShareHistoryStore.CONTENT_SPEEDOMETER,
                        incScale to ShareHistoryStore.CONTENT_SCALE,
                        incAttribution to ShareHistoryStore.CONTENT_ATTRIBUTION,
                        incQrCode to ShareHistoryStore.CONTENT_QR_CODE,
                        incConfidential to ShareHistoryStore.CONTENT_CONFIDENTIAL
                    ),
                    darkTheme = selectedShareTheme,
                    mapZoom = if (globalMapLibreRef != null) currentZoom else globalMapRef?.zoomLevelDouble
                )

                val originalStates = mutableMapOf<org.osmdroid.views.overlay.Overlay, Boolean>()
                val originalAzimuthState = AppConfig.showAzimuths.value
                if (!incAzimuths) {
                    AppConfig.showAzimuths.value = false
                }

                measureOverlay?.let { overlay ->
                    originalStates[overlay] = overlay.isEnabled
                    if (incConfidential) overlay.isEnabled = false
                }

                globalMapRef?.overlays?.forEach { overlay ->
                    if (overlay is org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay) {
                        originalStates[overlay] = overlay.isEnabled
                        overlay.isEnabled = !incConfidential
                    }
                }
                globalMapRef?.invalidate()

                shareCaptureScope.launch {
                    kotlinx.coroutines.delay(150L)
                    val mapBmp = if (globalMapLibreRef != null) {
                        fr.geotower.utils.MapEngineConfig.captureMapBitmap(null, globalMapLibreRef, confidential = incConfidential)
                    } else {
                        try {
                            globalMapRef?.let { map ->
                                val bmp = Bitmap.createBitmap(map.width, map.height, Bitmap.Config.ARGB_8888)
                                val mapCanvas = Canvas(bmp)
                                map.draw(mapCanvas)
                                // Le repère de position est peint par-dessus la carte en rendu fluide :
                                // il faut le rejouer ici, avec le même respect du mode confidentiel que
                                // le calque osmdroid désactivé juste au-dessus.
                                if (!incConfidential) drawLocationMarker?.invoke(mapCanvas)
                                bmp
                            }
                        } catch (e: Exception) { null }
                    }
                    val mapDeepLink = if (globalMapLibreRef != null) {
                        val target = globalMapLibreRef.cameraPosition.target
                        val lat = centerLat ?: target?.latitude ?: currentLat
                        val lon = centerLon ?: target?.longitude
                        if (lon != null) buildMapDeepLink(lat = lat, lon = lon, zoom = currentZoom) else null
                    } else {
                        globalMapRef?.let { map ->
                            buildMapDeepLink(
                                lat = map.mapCenter.latitude,
                                lon = map.mapCenter.longitude,
                                zoom = map.zoomLevelDouble
                            )
                        }
                    }

                    if (!incAzimuths) {
                        AppConfig.showAzimuths.value = originalAzimuthState
                    }
                    originalStates.forEach { (overlay, state) ->
                        overlay.isEnabled = state
                    }
                    globalMapRef?.invalidate()

                    shareFullMapCapture(
                        context = context,
                        currentView = currentView,
                        mapBitmap = mapBmp,
                        forceDarkTheme = selectedShareTheme,
                        txtTitle = txtTitle,
                        txtGeneratedBy = txtGeneratedBy,
                        txtShareSiteVia = txtShareSiteVia,
                        incAttribution = incAttribution,
                        txtAttribution = txtAttributionDesc,
                        incSpeedometer = incSpeedometer,
                        currentSpeed = currentSpeed,
                        incScale = incScale,
                        currentZoom = currentZoom,
                        currentLat = currentLat,
                        incQrCode = incQrCode,
                        qrUri = mapDeepLink,
                        txtInitError = txtInitError,
                        destination = destination,
                        txtCopiedToClipboard = txtPhotoCopiedToClipboard,
                        txtTimeSliderDate = timeSliderDateLabel,
                        txtMeasureDistance = if (incConfidential) null else measureDistanceLabel
                    )
                }
            }

            MapShareActionButtons(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = sizing.spacing(24.dp),
                        end = sizing.spacing(24.dp),
                        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + sizing.spacing(16.dp)
                    )
                    .fillMaxWidth()
                    .widthIn(max = sizing.component(420.dp)),
                txtCopyImage = txtCopyImage,
                txtGenerateImage = txtGenerateImage,
                onCopyClick = { safeClick { startMapImageExport(MapShareDestination.Clipboard) } },
                onShareClick = { safeClick { startMapImageExport(MapShareDestination.Share) } }
            )

            /*
            Button(
                        onClick = {
                            showSelectionSheet = false

                            val originalStates = mutableMapOf<org.osmdroid.views.overlay.Overlay, Boolean>()

                            // ✅ 1. GESTION DES AZIMUTS : On sauvegarde et on masque si nécessaire
                            val originalAzimuthState = AppConfig.showAzimuths.value
                            if (!incAzimuths) {
                                AppConfig.showAzimuths.value = false
                            }

                            // ✅ 2. On masque le calque des mesures si on est en confidentiel
                            measureOverlay?.let { overlay ->
                                originalStates[overlay] = overlay.isEnabled
                                if (incConfidential) overlay.isEnabled = false
                            }

                            globalMapRef?.overlays?.forEach { overlay ->
                                if (overlay is org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay) {
                                    originalStates[overlay] = overlay.isEnabled
                                    overlay.isEnabled = !incConfidential
                                }
                            }
                            globalMapRef?.invalidate()

                            shareCaptureScope.launch {
                                kotlinx.coroutines.delay(150L)
                                val mapBmp = if (globalMapLibreRef != null) {
                                    fr.geotower.utils.MapEngineConfig.captureMapBitmap(null, globalMapLibreRef, confidential = incConfidential)
                                } else {
                                    try {
                                        globalMapRef?.let { map ->
                                            val bmp = Bitmap.createBitmap(map.width, map.height, Bitmap.Config.ARGB_8888)
                                            map.draw(Canvas(bmp))
                                            bmp
                                        }
                                    } catch (e: Exception) { null }
                                }
                                val mapDeepLink = if (globalMapLibreRef != null) {
                                    val target = globalMapLibreRef.cameraPosition.target
                                    val lat = centerLat ?: target?.latitude ?: currentLat
                                    val lon = centerLon ?: target?.longitude
                                    if (lon != null) buildMapDeepLink(lat = lat, lon = lon, zoom = currentZoom) else null
                                } else {
                                    globalMapRef?.let { map ->
                                        buildMapDeepLink(
                                            lat = map.mapCenter.latitude,
                                            lon = map.mapCenter.longitude,
                                            zoom = map.zoomLevelDouble
                                        )
                                    }
                                }

                                // ✅ 3. RESTAURATION : On remet les azimuts et les calques comme avant !
                                if (!incAzimuths) {
                                    AppConfig.showAzimuths.value = originalAzimuthState
                                }
                                originalStates.forEach { (overlay, state) ->
                                    overlay.isEnabled = state
                                }
                                globalMapRef?.invalidate()

                                shareFullMapCapture(
                                    context = context,
                                    currentView = currentView,
                                    mapBitmap = mapBmp,
                                    forceDarkTheme = selectedShareTheme,
                                    txtTitle = txtTitle,
                                    txtGeneratedBy = txtGeneratedBy,
                                    txtShareSiteVia = txtShareSiteVia,
                                    incAttribution = incAttribution,
                                    txtAttribution = txtAttributionDesc,
                                    incSpeedometer = incSpeedometer,
                                    currentSpeed = currentSpeed,
                                    incScale = incScale,
                                    currentZoom = currentZoom,
                                    currentLat = currentLat,
                                    incQrCode = incQrCode,
                                    qrUri = mapDeepLink,
                                    txtInitError = txtInitError,
                                    txtMeasureDistance = if (incConfidential) null else measureDistanceLabel
                                )
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 24.dp,
                                end = 24.dp,
                                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
                            )
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .height(56.dp),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(txtGenerateImage, fontWeight = FontWeight.Bold)
                    }
            */
            }
        }
    }
}
@Composable
fun CaptureScaleBar(zoom: Double, latitude: Double, modifier: Modifier = Modifier) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxBarWidthPx = with(density) { 100.dp.toPx() }
    val metersPerPx = 156543.03392 * Math.cos(latitude * Math.PI / 180.0) / Math.pow(2.0, zoom)
    val roundDistances = listOf(1, 2, 5, 10, 20, 50, 100, 200, 500, 1000, 2000, 5000, 10000, 20000, 50000, 100000, 200000, 300000, 500000, 1000000)
    val chosenDistance = roundDistances.lastOrNull { (it / metersPerPx) <= maxBarWidthPx } ?: 1
    val actualBarWidthDp = with(density) { (chosenDistance / metersPerPx).toFloat().toDp() }
    val label = if (chosenDistance >= 1000) "${chosenDistance / 1000} km" else "$chosenDistance m"

    Surface(color = Color.White.copy(alpha = 0.8f), shape = RoundedCornerShape(2.dp), modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            androidx.compose.foundation.Canvas(modifier = Modifier.width(actualBarWidthDp).height(6.dp)) {
                drawLine(Color.Black, androidx.compose.ui.geometry.Offset(0f, size.height), androidx.compose.ui.geometry.Offset(size.width, size.height), strokeWidth = 2.dp.toPx())
                drawLine(Color.Black, androidx.compose.ui.geometry.Offset(0f, size.height), androidx.compose.ui.geometry.Offset(0f, 0f), strokeWidth = 2.dp.toPx())
                drawLine(Color.Black, androidx.compose.ui.geometry.Offset(size.width, size.height), androidx.compose.ui.geometry.Offset(size.width, 0f), strokeWidth = 2.dp.toPx())
            }
        }
    }
}
