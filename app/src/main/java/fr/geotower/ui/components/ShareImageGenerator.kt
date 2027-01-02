package fr.geotower.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.core.content.FileProvider
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import fr.geotower.data.api.RetrofitClient
import fr.geotower.data.api.SignalQuestOperators
import fr.geotower.data.api.SignalQuestSpeedtestSortMetric
import fr.geotower.data.api.fetchBestSignalQuestSpeedtest
import fr.geotower.data.community.CommunityDataPreferences
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.RadioMapMarker
import fr.geotower.data.models.RadioReportSummaryFields
import fr.geotower.data.models.reportSummaryFields
import fr.geotower.data.models.PhysiqueEntity // ✅ NOUVEAU
import fr.geotower.data.models.TechniqueEntity // ✅ NOUVEAU
import fr.geotower.data.share.ShareHistoryStore
import fr.geotower.ui.screens.settings.SiteSpeedtestsPagePreferences
import fr.geotower.ui.screens.emitters.CommunityPhoto
import fr.geotower.ui.screens.emitters.DEFAULT_ELEVATION_PROFILE_FREQUENCY_MHZ
import fr.geotower.ui.screens.emitters.extractElevationProfileAntennaHeightsByFrequency
import fr.geotower.ui.screens.emitters.extractElevationProfileFrequencies
import fr.geotower.ui.screens.emitters.fetchIgnElevationProfileData
import fr.geotower.ui.screens.emitters.loadElevationProfileIncludeObstacles
import fr.geotower.ui.screens.emitters.visibleCommunityPhotosForShare
import fr.geotower.utils.formatDateToFrench
import fr.geotower.utils.formatTechnologies
import fr.geotower.ui.screens.emitters.getElevationProfileLastKnownLocation
import fr.geotower.ui.screens.emitters.getDetailLogoRes
import fr.geotower.ui.screens.emitters.ThroughputShareContent
import fr.geotower.ui.screens.emitters.encodeThroughputShareConfig
import fr.geotower.utils.AnfrDisplayText
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLogger
import fr.geotower.utils.FrequencyStatusType
import fr.geotower.utils.FrequencyAzimuths
import fr.geotower.utils.FrequencyStatusPalette
import fr.geotower.utils.FreqBand
import fr.geotower.utils.extractPhysicalAzimuth
import fr.geotower.utils.isActiveOnAzimuth
import fr.geotower.utils.sectorMarkerColor
import fr.geotower.utils.SharePrefs
import fr.geotower.utils.addMicrowaveFallbackBands
import fr.geotower.utils.classifyFrequencyStatus
import fr.geotower.utils.formatSpectrumDisplayDetails
import fr.geotower.utils.parseAndSortFrequencies
import fr.geotower.utils.radioBandCode
import fr.geotower.utils.radioTechnologyFrequencyLabel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import android.net.Uri
import fr.geotower.ui.components.SiteStatusCard
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.geotower.R
import fr.geotower.ui.theme.GeoTowerExportUiStyleProvider
import fr.geotower.ui.theme.LocalGeoTowerUiStyle

internal const val TAG_SHARE_IMAGE = "GeoTower"
/** Largeur d'une image de partage de station : la vue est composée en colonnes de cette largeur. */
private const val SITE_SHARE_COLUMN_WIDTH_DP = 400
/** À partir de ce nombre d'images de fréquences, le menu de partage propose le rapport PDF. */
private const val SITE_SHARE_PDF_HINT_MIN_PAGES = 3
internal const val SHARE_PHOTO_MAX_COUNT = 3
private const val SHARE_PHOTO_MAX_BYTES = 12L * 1024L * 1024L
/** Au-delà, le rapport PDF est généré sans les speedtests plutôt que de faire attendre l'utilisateur. */
private const val REPORT_SPEEDTEST_TIMEOUT_MS = 12_000L

enum class ShareImageDestination {
    Share,
    Clipboard,
    Pdf,
    PdfDownload
}

internal fun ShareImageDestination.isPdfExport(): Boolean {
    return this == ShareImageDestination.Pdf || this == ShareImageDestination.PdfDownload
}

/** Code stocké dans l'historique des partages : l'énumération elle-même n'est pas sérialisée. */
internal fun ShareImageDestination.historyKey(): String = when (this) {
    ShareImageDestination.Share -> ShareHistoryStore.DEST_SHARE
    ShareImageDestination.Clipboard -> ShareHistoryStore.DEST_CLIPBOARD
    ShareImageDestination.Pdf -> ShareHistoryStore.DEST_PDF
    ShareImageDestination.PdfDownload -> ShareHistoryStore.DEST_PDF_DOWNLOAD
}

internal fun shareOrCopyImageUris(
    context: Context,
    uris: List<Uri>,
    label: String,
    chooserTitle: String,
    destination: ShareImageDestination,
    copiedMessage: String
) {
    if (uris.isEmpty()) return
    val clipData = imageClipData(context, label, uris)
    when (destination) {
        ShareImageDestination.Share -> {
            val sendMultipleImages = uris.size > 1
            val intent = Intent(if (sendMultipleImages) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND).apply {
                type = "image/png"
                if (sendMultipleImages) {
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, java.util.ArrayList(uris))
                } else {
                    putExtra(Intent.EXTRA_STREAM, uris.first())
                }
                this.clipData = clipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            // FLAG_ACTIVITY_NEW_TASK requis : LocalContext.current est le contexte localisé (LocaleProvider),
            // pas une Activity → sans ce flag, startActivity() plante sur OnePlus/OxygenOS.
            context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        ShareImageDestination.Clipboard -> {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(clipData)
            Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
        }
        // L'export PDF est traité en amont par les appelants (shareBitmapsAsPdf) : rien à faire ici.
        ShareImageDestination.Pdf,
        ShareImageDestination.PdfDownload -> Unit
    }
}

private fun imageClipData(context: Context, label: String, uris: List<Uri>): ClipData {
    val clipData = ClipData.newUri(context.contentResolver, label, uris.first())
    for (i in 1 until uris.size) {
        clipData.addItem(ClipData.Item(uris[i]))
    }
    return clipData
}

private suspend fun loadSharePhotoBitmaps(photos: List<CommunityPhoto>): List<Bitmap> {
    if (photos.isEmpty()) return emptyList()
    return withContext(Dispatchers.IO) {
        photos.take(SHARE_PHOTO_MAX_COUNT).mapNotNull { photo ->
            runCatching { loadSharePhotoBitmap(photo.url) }
                .onFailure { AppLogger.w(TAG_SHARE_IMAGE, "Share photo load failed", it) }
                .getOrNull()
        }
    }
}

/**
 * Meilleur speedtest SignalQuest de chaque station du support, indexé par `id_anfr`. Les stations
 * sont interrogées en parallèle : un support mutualisé en compte plusieurs et chacune a son propre
 * relevé. Les opérateurs dont la source communautaire est coupée sont ignorés.
 */
private suspend fun loadBestSpeedtestsForReport(
    context: Context,
    antennas: List<LocalisationEntity>,
    prefs: android.content.SharedPreferences,
    supportId: String?
): Map<String, fr.geotower.data.api.SqSpeedtestData> {
    val eligible = antennas.filter { antenna ->
        antenna.idAnfr.isNotBlank() &&
            SignalQuestOperators.supportsSpeedtests(antenna.operateur) &&
            CommunityDataPreferences.isSignalQuestSpeedtestEnabled(prefs, antenna.operateur)
    }
    if (eligible.isEmpty()) return emptyMap()

    val metric = SignalQuestSpeedtestSortMetric.fromStorageKey(
        prefs.getString(
            SiteSpeedtestsPagePreferences.BEST_METRIC,
            SiteSpeedtestsPagePreferences.DEFAULT_BEST_METRIC
        )
    )
    return coroutineScope {
        eligible
            .map { antenna ->
                async {
                    val best = try {
                        val isCaSite = antenna.idAnfr.startsWith("CA-", ignoreCase = true)
                        val caRecordId = if (isCaSite) {
                            withContext(Dispatchers.IO) {
                                fr.geotower.data.CaIsedSiteDetailsRepository.loadForSite(context, antenna.idAnfr)
                            }?.recordId?.takeIf { it.isNotBlank() }
                        } else {
                            null
                        }
                        fetchBestSignalQuestSpeedtest(
                            operator = antenna.operateur,
                            supportId = caRecordId ?: supportId,
                            anfrCode = caRecordId ?: antenna.idAnfr,
                            metric = metric,
                            market = if (isCaSite) "CA" else "FR"
                        )
                    } catch (e: CancellationException) {
                        // Ne jamais avaler l'annulation : c'est elle qui arme le délai côté appelant.
                        throw e
                    } catch (e: Exception) {
                        AppLogger.w(TAG_SHARE_IMAGE, "Report speedtest load failed", e)
                        null
                    }
                    antenna.idAnfr to best
                }
            }
            .awaitAll()
            .mapNotNull { (idAnfr, best) -> best?.let { idAnfr to it } }
            .toMap()
    }
}

private fun loadSharePhotoBitmap(url: String): Bitmap? {
    if (url.isBlank()) return null
    val request = Request.Builder()
        .url(url)
        .get()
        .build()

    return RetrofitClient.currentClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@use null
        val body = response.body ?: return@use null
        val contentLength = body.contentLength()
        if (contentLength > SHARE_PHOTO_MAX_BYTES) return@use null

        val bytes = body.bytes()
        if (bytes.isEmpty() || bytes.size > SHARE_PHOTO_MAX_BYTES) return@use null
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOptions)
        var sampleSize = 1
        val maxDim = 1600
        while (boundsOptions.outWidth / sampleSize > maxDim || boundsOptions.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
    }
}

@Composable
internal fun ShareImageActionButtons(
    modifier: Modifier = Modifier,
    enabled: Boolean,
    txtCopyImage: String,
    txtGenerateImage: String,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit,
    onPdfClick: (() -> Unit)? = null,
    pdfContentDescription: String? = null,
    onPdfDownloadClick: (() -> Unit)? = null,
    pdfDownloadContentDescription: String? = null,
    showCopyIcon: Boolean = true,
    showShareIcon: Boolean = true
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val hasPdfAction = onPdfClick != null || onPdfDownloadClick != null
    val textButtonWeight = if (hasPdfAction) 1.18f else 1f
    val buttonTextPadding = if (hasPdfAction) sizing.spacing(18.dp) else sizing.spacing(28.dp)
    val buttonTextStyle = sizing.textStyle(
        if (hasPdfAction) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge
    )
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
                .padding(sizing.spacing(7.dp)),
            horizontalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onCopyClick,
                modifier = Modifier.weight(textButtonWeight).height(sizing.component(56.dp)),
                shape = CircleShape,
                enabled = enabled,
                contentPadding = if (showCopyIcon) ButtonDefaults.ContentPadding else PaddingValues(horizontal = sizing.spacing(12.dp)),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (showCopyIcon) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.align(Alignment.CenterStart).size(sizing.component(16.dp))
                        )
                    }
                    Text(
                        txtCopyImage,
                        modifier = if (showCopyIcon) Modifier.fillMaxWidth().padding(horizontal = buttonTextPadding) else Modifier,
                        style = buttonTextStyle,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onPdfClick != null) {
                FilledTonalButton(
                    onClick = onPdfClick,
                    modifier = Modifier
                        .height(sizing.component(56.dp))
                        .widthIn(min = sizing.component(50.dp)),
                    shape = CircleShape,
                    enabled = enabled,
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                ) {
                    Icon(
                        Icons.Default.PictureAsPdf,
                        contentDescription = pdfContentDescription,
                        modifier = Modifier.size(sizing.component(18.dp))
                    )
                }
            }
            if (onPdfDownloadClick != null) {
                FilledTonalButton(
                    onClick = onPdfDownloadClick,
                    modifier = Modifier
                        .height(sizing.component(56.dp))
                        .widthIn(min = sizing.component(50.dp)),
                    shape = CircleShape,
                    enabled = enabled,
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                ) {
                    Icon(
                        Icons.Default.Download,
                        contentDescription = pdfDownloadContentDescription,
                        modifier = Modifier.size(sizing.component(18.dp))
                    )
                }
            }
            Button(
                onClick = onShareClick,
                modifier = Modifier.weight(textButtonWeight).height(sizing.component(56.dp)),
                shape = CircleShape,
                enabled = enabled,
                contentPadding = if (showShareIcon) ButtonDefaults.ContentPadding else PaddingValues(horizontal = sizing.spacing(12.dp))
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (showShareIcon) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.align(Alignment.CenterStart).size(sizing.component(16.dp))
                        )
                    }
                    Text(
                        txtGenerateImage,
                        modifier = if (showShareIcon) Modifier.fillMaxWidth().padding(horizontal = buttonTextPadding) else Modifier,
                        style = buttonTextStyle,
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

internal fun Int.dpToPx(context: Context): Int = (this * context.resources.displayMetrics.density).toInt()

private fun formatShareHeightMeters(heightMeters: Double?): String {
    if (heightMeters == null) return "--"
    return if (AppConfig.distanceUnit.intValue == 1) {
        "${(heightMeters * 3.28084).roundToInt()} ft"
    } else {
        if (heightMeters % 1.0 == 0.0) "${heightMeters.toInt()} m" else String.format(Locale.US, "%.1f m", heightMeters)
    }
}

internal fun formatSharePanelHeightMeters(heightMeters: Double, distanceUnit: Int = AppConfig.distanceUnit.intValue): String {
    return if (distanceUnit == 1) {
        "${(heightMeters * 3.28084).roundToInt()} ft"
    } else {
        if (heightMeters % 1.0 == 0.0) "${heightMeters.toInt()} m" else String.format(Locale.US, "%.1f m", heightMeters)
    }
}

private fun isOnlyElevationProfileSelected(
    shareOrder: List<String>,
    incElevationProfile: Boolean,
    incMap: Boolean,
    incSupport: Boolean,
    incIds: Boolean,
    incDates: Boolean,
    incAddress: Boolean,
    incPhotos: Boolean,
    hasPhotos: Boolean,
    incFreqs: Boolean,
    incSpeedtest: Boolean,
    incThroughput: Boolean
): Boolean {
    if (!incElevationProfile || !shareOrder.contains("elevation_profile")) return false
    return shareOrder.none { block ->
        when (block) {
            "map" -> incMap
            "support" -> incSupport
            "ids" -> incIds
            "dates" -> incDates
            "address" -> incAddress
            "photos" -> incPhotos && hasPhotos
            "speedtest" -> incSpeedtest
            "throughput" -> incThroughput
            "status" -> AppConfig.shareSiteStatus.value
            "freq" -> incFreqs
            else -> false
        }
    }
}

private suspend fun shareElevationProfileBitmapOnly(
    context: Context,
    info: LocalisationEntity,
    bitmap: Bitmap,
    txtShareSiteVia: String,
    destination: ShareImageDestination = ShareImageDestination.Share,
    txtCopiedToClipboard: String = ""
) {
    val file = withContext(Dispatchers.IO) {
        val imagesDir = File(context.cacheDir, "images")
        imagesDir.mkdirs()
        val outFile = File(imagesDir, "Geotower_site_${info.idAnfr}_profil_altimetrique.png")
        FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        outFile
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    shareOrCopyImageUris(
        context = context,
        uris = listOf(uri),
        label = context.getString(R.string.appstrings_elevation_profile_button),
        chooserTitle = txtShareSiteVia,
        destination = destination,
        copiedMessage = txtCopiedToClipboard
    )
}

private fun Bitmap.trimTransparentBottom(): Bitmap {
    val row = IntArray(width)
    var bottom = height - 1

    while (bottom >= 0) {
        getPixels(row, 0, width, 0, bottom, width, 1)
        if (row.any { pixel -> (pixel ushr 24) != 0 }) break
        bottom--
    }

    if (bottom < 0 || bottom == height - 1) return this
    return Bitmap.createBitmap(this, 0, 0, width, bottom + 1)
}

private data class PendingShareBitmap(
    val bitmap: Bitmap,
    val file: File,
    val trimTransparentBottom: Boolean = false
)

/**
 * L'encodage PNG et le balayage des lignes transparentes sont des opérations CPU/IO. Ils ne
 * doivent pas s'exécuter dans le callback UI qui vient de mesurer et dessiner le ComposeView.
 */
private suspend fun writeShareBitmapFiles(
    context: Context,
    pendingBitmaps: List<PendingShareBitmap>
): List<Uri> = withContext(Dispatchers.IO) {
    pendingBitmaps.map { pending ->
        var trimmed: Bitmap? = null
        try {
            trimmed = if (pending.trimTransparentBottom) {
                pending.bitmap.trimTransparentBottom()
            } else {
                pending.bitmap
            }
            FileOutputStream(pending.file).use { output ->
                check(trimmed.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    "Unable to encode share image ${pending.file.name}"
                }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pending.file)
        } finally {
            if (trimmed != null && trimmed !== pending.bitmap && !trimmed.isRecycled) {
                trimmed.recycle()
            }
            if (!pending.bitmap.isRecycled) {
                pending.bitmap.recycle()
            }
        }
    }
}

internal fun captureShareMapBitmap(mapView: org.osmdroid.views.MapView?): Bitmap? {
    val map = mapView ?: return null
    if (map.width <= 0 || map.height <= 0) return null
    return runCatching {
        Bitmap.createBitmap(map.width, map.height, Bitmap.Config.ARGB_8888).also { bitmap ->
            map.draw(Canvas(bitmap))
        }
    }.getOrNull()
}

internal fun String.shareSafeFilePart(): String {
    return replace(Regex("[^A-Za-z0-9_.-]+"), "_")
        .trim('_')
        .take(80)
        .ifBlank { "radio" }
}

internal fun String.shareLabelText(): String {
    return trim().trimEnd(':').trim()
}



@Composable
internal fun ShareSiteFrequenciesBlock(
    info: LocalisationEntity,
    technique: TechniqueEntity?,
    forceGridDisplay: Boolean = false
) {
    SiteFrequenciesBlock(
        info = info,
        technique = technique,
        formattedAzimuths = "",
        cardBgColor = MaterialTheme.colorScheme.surfaceVariant,
        blockShape = RoundedCornerShape(12.dp),
        forceGridDisplay = forceGridDisplay
    )
}

/** Bandes publiables d'une station dans le partage, dans l'ordre où la carte les dessine. */
private fun shareSiteFrequencyBands(
    info: LocalisationEntity,
    technique: TechniqueEntity?,
    txtUnknown: String,
    txtAzimuthNotSpecified: String
): List<FreqBand> {
    val rawFreqs = technique?.detailsFrequences ?: info.frequences
    return parseAndSortFrequencies(
        rawFreqs,
        txtUnknown,
        txtAzimuthNotSpecified,
        FrequencyAzimuths.decode(technique?.detailsAzimutsFrequences),
    )
        .filter { pdfShouldDisplayFrequencyBand(it) }
}

/**
 * Carte « Fréquences » du partage d'une station : une entrée par bande, avec son spectre, sa
 * date et ses panneaux. Les images paginées n'en publient chacune qu'une tranche, d'où
 * [pageLabel] (« 2/3 ») qui dit au lecteur dans quel ordre les remettre.
 */
@Composable
private fun ShareSiteFrequencyDetailCard(
    bands: List<FreqBand>,
    txtFrequenciesTitle: String,
    txtBandsNotSpecified: String,
    txtInService: String,
    txtTechnically: String,
    txtProjectApproved: String,
    txtUnknownStatus: String,
    txtActivatedOn: String,
    txtDateNotSpecifiedAnfr: String,
    pageLabel: String? = null
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    Icons.Default.WifiTethering,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(txtFrequenciesTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (pageLabel != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        pageLabel,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            if (bands.isEmpty()) {
                Text(txtBandsNotSpecified, color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }

            bands.forEachIndexed { bandIndex, band ->
                if (bandIndex > 0) HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                )
                val statusType = classifyFrequencyStatus(band.status)
                val (statusColor, statusText) = when (statusType) {
                    FrequencyStatusType.InService -> Pair(FrequencyStatusPalette.InService, txtInService)
                    FrequencyStatusType.TechnicallyOperational -> Pair(FrequencyStatusPalette.TechnicallyOperational, txtTechnically)
                    FrequencyStatusType.Approved -> Pair(FrequencyStatusPalette.color(statusType), txtProjectApproved)
                    FrequencyStatusType.Unknown -> Pair(FrequencyStatusPalette.Unknown, txtUnknownStatus)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = band.rawFreq.substringBefore(":").trim(),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = statusText,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            Icons.Default.Circle,
                            null,
                            tint = statusColor,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    val preciseFreqs = band.rawFreq.substringAfter(":", "").trim()
                    if (preciseFreqs.isNotBlank() && preciseFreqs != band.rawFreq.trim()) {
                        val spectrumDisplay = formatSpectrumDisplayDetails(preciseFreqs)
                        val showSpectrum = AppConfig.siteShowSpectrumRanges.value
                        val showBandwidthPerRange =
                            AppConfig.siteShowBandwidth.value && AppConfig.siteShowBandwidthPerRange.value
                        val showBandwidthTotal =
                            AppConfig.siteShowBandwidth.value && AppConfig.siteShowBandwidthTotal.value && spectrumDisplay.hasTotal
                        if (showSpectrum || showBandwidthPerRange) {
                            val detailTitle = stringResource(
                                if (showSpectrum) R.string.appstrings_spectrum_title
                                else R.string.appstrings_bandwidth_by_range
                            )
                            Text(
                                text = "$detailTitle :\n\n${spectrumDisplay.detailedFrequencies(showSpectrum, showBandwidthPerRange)}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                lineHeight = 16.sp
                            )
                        }
                        if (showBandwidthTotal) {
                            if (showSpectrum || showBandwidthPerRange) {
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            Text(
                                text = "${stringResource(R.string.appstrings_bandwidth_total)} : ${spectrumDisplay.totalBandwidth} ${spectrumDisplay.totalUnit}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (showSpectrum || showBandwidthPerRange || showBandwidthTotal) {
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                    val dateFormatted = formatDateToFrench(band.date)
                    if (dateFormatted.isNotBlank() && dateFormatted != "-") {
                        Text(
                            "$txtActivatedOn$dateFormatted",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    } else {
                        Text(
                            txtDateNotSpecifiedAnfr,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    if (band.physDetails.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        band.physDetails.forEach { physDetail ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                band.sectorMarkerColor(
                                    extractPhysicalAzimuth(physDetail),
                                )?.let { markerColor ->
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(markerColor))
                                    Spacer(modifier = Modifier.width(5.dp))
                                }
                                Icon(
                                    Icons.Default.Explore,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val panelDimension = extractFrequencyPanelDimension(physDetail)
                                val detailWithoutDimension = removePanelDimensionTag(physDetail)
                                val typePart = detailWithoutDimension.substringBefore(" : ").trim()
                                val restPart = detailWithoutDimension.substringAfter(" : ", "").trim()
                                val translatedType = appendPanelDimensionToType(
                                    AnfrDisplayText.antennaType(typePart),
                                    panelDimension
                                )
                                Text(
                                    text = if (restPart.isNotEmpty()) "$translatedType : $restPart" else translatedType,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Nombre d'images de fréquences que produirait le partage avec les réglages en cours. */
@Composable
private fun rememberShareFrequencyPageCount(
    info: LocalisationEntity,
    technique: TechniqueEntity?,
    incFreqs: Boolean,
    incSplitImage: Boolean,
    incIds: Boolean,
    shareOrder: List<String>
): Int {
    val txtUnknown = stringResource(R.string.appstrings_unknown)
    val txtAzimuthNotSpecified = stringResource(R.string.appstrings_azimuth_not_specified)
    val useGrid = AppConfig.siteFreqGridDisplay.value
    val showSpectrumRanges = AppConfig.siteShowSpectrumRanges.value
    val showBandwidthPerRange =
        AppConfig.siteShowBandwidth.value && AppConfig.siteShowBandwidthPerRange.value
    val showBandwidthTotal =
        AppConfig.siteShowBandwidth.value && AppConfig.siteShowBandwidthTotal.value
    return remember(
        info.idAnfr,
        technique?.detailsFrequences,
        incFreqs,
        incSplitImage,
        incIds,
        shareOrder,
        useGrid,
        showSpectrumRanges,
        showBandwidthPerRange,
        showBandwidthTotal
    ) {
        if (!incFreqs || !incSplitImage || !shareOrder.contains("freq") || useGrid) {
            0
        } else {
            val bands = shareSiteFrequencyBands(info, technique, txtUnknown, txtAzimuthNotSpecified)
            planSiteShareFrequencyPages(
                bandHeightsDp = bands.map { band ->
                    siteShareBandHeightDp(
                        band = band,
                        showSpectrumRanges = showSpectrumRanges,
                        showBandwidthPerRange = showBandwidthPerRange,
                        showBandwidthTotal = showBandwidthTotal
                    )
                },
                firstPageSpaceDp = siteShareFirstPageSpaceDp(incIds && shareOrder.contains("ids")),
                nextPageSpaceDp = siteShareNextPageSpaceDp()
            ).size
        }
    }
}



fun shareFullAntennaCapture(
    context: Context,
    currentView: View,
    info: LocalisationEntity,
    physique: PhysiqueEntity?,
    technique: TechniqueEntity?,
    hsDataMap: Map<String, fr.geotower.data.models.SiteHsEntity>,
    speedtestData: fr.geotower.data.api.SqSpeedtestData?, // 🚨 NEW
    distanceStr: String,
    bearingStr: String,
    forceDarkTheme: Boolean,
    txtTitle: String,
    txtAddressLabel: String,
    txtNotSpecified: String,
    txtGpsLabel: String,
    txtSupportHeight: String,
    txtDistanceLabel: String,
    txtFromMyPosition: String,
    txtBearingLabel: String,
    txtGeneratedBy: String,
    txtShareSiteVia: String,
    txtimplementation: String,
    txtLastModification: String,
    txtIdentifiers: String,
    txtIdNumber: String,
    txtFrequenciesTitle: String,
    txtBandsNotSpecified: String,
    txtInService: String,
    txtTechnically: String,
    txtUnknownStatus: String,
    txtAnfrStationNumber: String,
    txtDates: String,
    txtError: String,
    txtProjectApproved: String,
    txtActivatedOn: String,
    txtDateNotSpecifiedAnfr: String,
    txtPanelHeightsTitle: String,
    txtAzimuths: String,
    txtIdSupportLabel: String,
    txtSupportDetailsTitle: String,
    txtSupportNature: String,
    txtOwner: String,
    txtExploitant: String,
    txtAntennaType: String,
    mapBitmap: Bitmap?,
    txtInitError: String,
    photoBitmaps: List<Bitmap>,
    txtCommunityPhotosTitle: String,
    incPhotos: Boolean,
    incMap: Boolean,
    incSupport: Boolean,
    incHeights: Boolean,
    incIds: Boolean,
    incDates: Boolean,
    incAddress: Boolean,
    incFreqs: Boolean,
    incSpeedtest: Boolean, // 🚨 NEW
    incThroughput: Boolean,
    incConfidential: Boolean,
    incQrCode: Boolean,
    incSplitImage: Boolean,
    shareOrder: List<String>,
    elevationProfileBitmap: Bitmap? = null,
    destination: ShareImageDestination = ShareImageDestination.Share,
    txtCopiedToClipboard: String = "",
    onComplete: (() -> Unit)? = null
) {
    // Le rapport PDF a son propre moteur multi-pages : il ne passe pas par la capture d'image.
    if (destination.isPdfExport()) {
        shareAntennaReportPdf(
            context = context,
            currentView = currentView,
            info = info,
            physique = physique,
            technique = technique,
            hsDataMap = hsDataMap,
            speedtestData = speedtestData,
            distanceStr = distanceStr,
            bearingStr = bearingStr,
            mapBitmap = mapBitmap,
            photoBitmaps = photoBitmaps,
            txtCommunityPhotosTitle = txtCommunityPhotosTitle,
            incPhotos = incPhotos,
            incMap = incMap,
            incSupport = incSupport,
            incIds = incIds,
            incDates = incDates,
            incAddress = incAddress,
            incFreqs = incFreqs,
            incSpeedtest = incSpeedtest,
            incThroughput = incThroughput,
            incConfidential = incConfidential,
            incQrCode = incQrCode,
            shareOrder = shareOrder,
            chooserTitle = txtShareSiteVia,
            txtInitError = txtInitError,
            destination = destination,
            onComplete = onComplete
        )
        return
    }

    // Bandes et découpage sont calculés hors composition : la capture a besoin du nombre
    // d'images pour mesurer la vue puis la découper colonne par colonne.
    val useGridFrequencies = AppConfig.siteFreqGridDisplay.value
    val shareBands = if (incFreqs && !useGridFrequencies) {
        shareSiteFrequencyBands(
            info = info,
            technique = technique,
            txtUnknown = context.getString(R.string.appstrings_unknown),
            txtAzimuthNotSpecified = context.getString(R.string.appstrings_azimuth_not_specified)
        )
    } else {
        emptyList()
    }
    val freqPages: List<SiteShareFreqPage> = when {
        // Partage non scindé : tout reste sur l'image principale, comme avant.
        !incSplitImage || !incFreqs || !shareOrder.contains("freq") -> emptyList()
        // La vue tableau garde son image unique : ses lignes sont regroupées par azimut.
        useGridFrequencies -> listOf(SiteShareFreqPage(0, 0))
        else -> planSiteShareFrequencyPages(
            bandHeightsDp = shareBands.map { band ->
                siteShareBandHeightDp(
                    band = band,
                    showSpectrumRanges = AppConfig.siteShowSpectrumRanges.value,
                    showBandwidthPerRange = AppConfig.siteShowBandwidth.value && AppConfig.siteShowBandwidthPerRange.value,
                    showBandwidthTotal = AppConfig.siteShowBandwidth.value && AppConfig.siteShowBandwidthTotal.value
                )
            },
            firstPageSpaceDp = siteShareFirstPageSpaceDp(incIds && shareOrder.contains("ids")),
            nextPageSpaceDp = siteShareNextPageSpaceDp()
        )
    }
    if (freqPages.size >= SITE_SHARE_MAX_FREQ_PAGES) {
        AppLogger.w(
            TAG_SHARE_IMAGE,
            "Site share: ${shareBands.size} bands packed into ${freqPages.size} images, the last one exceeds the height budget"
        )
    }

    val composeView = ComposeView(context).apply {
        setViewTreeLifecycleOwner(currentView.findViewTreeLifecycleOwner())
        setViewTreeSavedStateRegistryOwner(currentView.findViewTreeSavedStateRegistryOwner())
        setViewTreeViewModelStoreOwner(currentView.findViewTreeViewModelStoreOwner())
        setContent {
            MaterialTheme(colorScheme = if (forceDarkTheme) darkColorScheme() else lightColorScheme()) {
                GeoTowerExportUiStyleProvider {
                    Surface(color = Color.Transparent) { // ⚠️ TRÈS IMPORTANT : Fond transparent pour ne pas colorer le vide

                    val distanceUnit = AppConfig.distanceUnit.intValue
                    val formattedHeights = if (info.azimuts.isNullOrBlank()) ""
                    else {
                        val heights = info.azimuts.split(",")
                            .mapNotNull {
                                it.substringAfter("(", "").substringBefore("m", "").trim()
                                    .toFloatOrNull()
                            }
                            .filter { it > 0f }.distinct().sorted()
                        if (heights.isNotEmpty()) heights.joinToString(" - ") { formatSharePanelHeightMeters(it.toDouble(), distanceUnit) } else ""
                    }

                    // On génère le QR Code une seule fois pour l'utiliser sur toutes les images
                    val qrUri = "geotower://site/${android.net.Uri.encode(info.idAnfr)}"
                    val qrBitmap = remember(qrUri) { generateQrCodeBitmap(qrUri, 200) }

                    // ✅ ROW GLOBALE : 400 dp par image, découpée à la capture
                    Row(modifier = Modifier.wrapContentSize()) {

                        // ==========================================
                        // 📸 IMAGE 1 : Contenu principal
                        // ==========================================
                        Column(
                            modifier = Modifier
                                .width(400.dp)
                                .wrapContentHeight()
                                .background(MaterialTheme.colorScheme.background) // ✅ Le fond est appliqué ici
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                txtTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val logoRes = getDetailLogoRes(info.operateur ?: "")
                                    if (logoRes != null) {
                                        Image(
                                            painter = painterResource(id = logoRes),
                                            contentDescription = null,
                                            modifier = Modifier.size(60.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            info.operateur ?: stringResource(R.string.appstrings_unknown),
                                            fontWeight = FontWeight.Bold
                                        )
                                        val rawTechs =
                                            technique?.technologies?.takeIf { it.isNotBlank() }
                                                ?: info.frequences
                                        Text(
                                            formatTechnologies(rawTechs, stringResource(R.string.appstrings_unknown)),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (info.isZb == 1) {
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "ZB",
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            if (incSupport) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    if (!incConfidential) {
                                        val rotation =
                                            bearingStr.replace("°", "").toFloatOrNull() ?: 0f
                                        Card(
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp).fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    txtBearingLabel.replace(" : ", ""),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    textAlign = TextAlign.Center
                                                )
                                                Spacer(Modifier.height(8.dp))
                                                Icon(
                                                    Icons.Default.Navigation,
                                                    null,
                                                    Modifier.size(40.dp).rotate(rotation),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(Modifier.height(8.dp))
                                                Text(bearingStr, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Card(
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp).fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                txtSupportHeight.replace(" : ", ""),
                                                style = MaterialTheme.typography.labelMedium,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Icon(
                                                Icons.Default.VerticalAlignTop,
                                                null,
                                                Modifier.size(40.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                formatShareHeightMeters(physique?.hauteur),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // 🚨 ON FILTRE L'ORDRE POUR L'IMAGE 1 : Pas de bloc "freq" ni "ids" si l'image est scindée
                            val orderImage1 =
                                if (freqPages.isNotEmpty()) shareOrder.filter { it != "freq" && it != "ids" } else shareOrder

                            orderImage1.forEach { block ->
                                when (block) {
                                    "map" -> {
                                        if (incMap && mapBitmap != null) {
                                            Image(
                                                bitmap = mapBitmap.asImageBitmap(),
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxWidth().height(180.dp)
                                                    .clip(RoundedCornerShape(12.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }

                                    "support" -> {
                                        if (incSupport) {
                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(16.dp)
                                                        .fillMaxWidth()
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            Icons.Default.Info,
                                                            null,
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            txtSupportDetailsTitle,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    HorizontalDivider(
                                                        modifier = Modifier.padding(
                                                            vertical = 12.dp
                                                        ),
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(
                                                            alpha = 0.5f
                                                        )
                                                    )
                                                    val isCanadaSite = info.idAnfr.startsWith("CA-", ignoreCase = true)
                                                    val nature =
                                                        physique?.natureSupport?.takeIf { it.isNotBlank() }
                                                            ?: txtNotSpecified
                                                    Text(
                                                        "$txtSupportNature : $nature",
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (!isCanadaSite) {
                                                        val proprietaire =
                                                            physique?.proprietaire?.takeIf { it.isNotBlank() }
                                                                ?: stringResource(R.string.appstrings_unknown)
                                                        val exploitant =
                                                            physique?.exploitant?.takeIf { it.isNotBlank() }
                                                                ?: txtNotSpecified
                                                        Text(
                                                            "$txtOwner : $proprietaire",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        Text(
                                                            "$txtExploitant : $exploitant",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    } else {
                                                        physique?.exploitant?.takeIf { it.isNotBlank() }?.let { exploitant ->
                                                            Text(
                                                                "$txtExploitant : $exploitant",
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    "photos" -> {
                                        if (incPhotos && photoBitmaps.isNotEmpty()) {
                                            ShareCommunityPhotosBlock(
                                                photoBitmaps = photoBitmaps,
                                                title = txtCommunityPhotosTitle
                                            )
                                        }
                                    }

                                    "ids" -> {
                                        if (incIds) {
                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(16.dp)
                                                        .fillMaxWidth()
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            Icons.Default.Tag,
                                                            null,
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            txtIdentifiers,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    HorizontalDivider(
                                                        modifier = Modifier.padding(
                                                            vertical = 12.dp
                                                        ),
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(
                                                            alpha = 0.5f
                                                        )
                                                    )
                                                    val isCanadaSite = info.idAnfr.startsWith("CA-", ignoreCase = true)
                                                    if (isCanadaSite) {
                                                        Text(
                                                            "${stringResource(R.string.appstrings_ca_ised_station_number_label)} : ${info.idAnfr}",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    } else {
                                                        val idSupportValue =
                                                            physique?.idSupport?.takeIf { it.isNotBlank() }
                                                                ?: txtNotSpecified
                                                        Text(
                                                            "$txtIdSupportLabel $idSupportValue",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        Text(
                                                            "$txtAnfrStationNumber ${info.idAnfr}",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        val arcepNidtValue =
                                                            info.arcepNidt?.takeIf { it.isNotBlank() }
                                                                ?: txtNotSpecified
                                                        Text(
                                                            "${stringResource(arcepIdentifierLabelResId(info.operateur))}$arcepNidtValue",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    "dates" -> {
                                        if (incDates) {
                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(16.dp)
                                                        .fillMaxWidth()
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            Icons.Default.DateRange,
                                                            null,
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(txtDates, fontWeight = FontWeight.Bold)
                                                    }
                                                    HorizontalDivider(
                                                        modifier = Modifier.padding(
                                                            vertical = 12.dp
                                                        ),
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(
                                                            alpha = 0.5f
                                                        )
                                                    )
                                                    val isCanadaSite = info.idAnfr.startsWith("CA-", ignoreCase = true)
                                                    val dateImpStr =
                                                        technique?.dateImplantation?.takeIf { it.isNotBlank() }
                                                            ?.let { formatDateToFrench(it) }
                                                    val dateSerStr =
                                                        technique?.dateService?.takeIf { it.isNotBlank() }
                                                            ?.let { formatDateToFrench(it) }
                                                    val dateModStr =
                                                        technique?.dateModif?.takeIf { it.isNotBlank() }
                                                            ?.let { formatDateToFrench(it) } ?: "-"

                                                    if (!isCanadaSite || dateImpStr != null) {
                                                        Text(
                                                            "$txtimplementation ${dateImpStr ?: "-"}",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (!isCanadaSite || dateSerStr != null) {
                                                        Text(
                                                            "$txtActivatedOn ${dateSerStr ?: "-"}",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (dateModStr != "-") {
                                                        Text(
                                                            "$txtLastModification $dateModStr",
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    "address" -> {
                                        if (incAddress) {
                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(16.dp)
                                                        .fillMaxWidth()
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            Icons.Default.Place,
                                                            null,
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            txtAddressLabel.replace(" : ", ""),
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    HorizontalDivider(
                                                        modifier = Modifier.padding(
                                                            vertical = 12.dp
                                                        ),
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(
                                                            alpha = 0.5f
                                                        )
                                                    )
                                                    val fullAddress =
                                                        technique?.adresse?.takeIf { it.isNotBlank() }
                                                            ?: stringResource(R.string.appstrings_not_specified)
                                                    Text(
                                                        fullAddress,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        "$txtGpsLabel ${
                                                            String.format(
                                                                Locale.US,
                                                                "%.5f, %.5f",
                                                                info.latitude,
                                                                info.longitude
                                                            )
                                                        }",
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (incConfidential) {
                                                        Text(
                                                            stringResource(R.string.appstrings_distance_hidden),
                                                            fontSize = 12.sp,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    } else {
                                                        Text(
                                                            "$txtDistanceLabel $distanceStr $txtFromMyPosition",
                                                            fontSize = 12.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    "speedtest" -> {
                                        if (incSpeedtest && speedtestData != null) {
                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(16.dp)
                                                        .fillMaxWidth()
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            Icons.Default.Speed,
                                                            null,
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            stringResource(R.string.appstrings_speedtest_title),
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    HorizontalDivider(
                                                        modifier = Modifier.padding(
                                                            vertical = 12.dp
                                                        ),
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(
                                                            alpha = 0.5f
                                                        )
                                                    )

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceEvenly
                                                    ) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Icon(
                                                                Icons.Default.KeyboardArrowDown,
                                                                null,
                                                                tint = Color(0xFF4CAF50),
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                            Text(
                                                                if (speedtestData.downloadSpeed != null) String.format(
                                                                    Locale.US,
                                                                    "%.1f",
                                                                    speedtestData.downloadSpeed
                                                                ) else "--",
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 16.sp
                                                            )
                                                            Text(
                                                                "Mbps",
                                                                fontSize = 10.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Text(
                                                                stringResource(R.string.appstrings_speedtest_download),
                                                                fontSize = 10.sp
                                                            )
                                                        }
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Icon(
                                                                Icons.Default.KeyboardArrowUp,
                                                                null,
                                                                tint = Color(0xFF2196F3),
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                            Text(
                                                                if (speedtestData.uploadSpeed != null) String.format(
                                                                    Locale.US,
                                                                    "%.1f",
                                                                    speedtestData.uploadSpeed
                                                                ) else "--",
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 16.sp
                                                            )
                                                            Text(
                                                                "Mbps",
                                                                fontSize = 10.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Text(
                                                                stringResource(R.string.appstrings_speedtest_upload),
                                                                fontSize = 10.sp
                                                            )
                                                        }
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Icon(
                                                                Icons.Default.Timer,
                                                                null,
                                                                tint = Color(0xFFFF9800),
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                            Text(
                                                                if (speedtestData.ping != null) speedtestData.ping.toInt()
                                                                    .toString() else "--",
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 16.sp
                                                            )
                                                            Text(
                                                                "ms",
                                                                fontSize = 10.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Text(
                                                                stringResource(R.string.appstrings_speedtest_ping),
                                                                fontSize = 10.sp
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    "throughput" -> {
                                        if (incThroughput) {
                                            ShareThroughputCalculatorBlock(
                                                info = info,
                                                technique = technique,
                                                physique = physique,
                                                prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE),
                                                cardBgColor = MaterialTheme.colorScheme.surfaceVariant,
                                                blockShape = RoundedCornerShape(12.dp)
                                            )
                                        }
                                    }

                                    "status" -> {
                                        if (AppConfig.shareSiteStatus.value) {
                                            val hsEntity = hsDataMap[info.idAnfr]
                                            val isOutage = hsEntity != null
                                            val outageText =
                                                hsEntity?.let { formatOutageDetails(it) }

                                            val rawTechs =
                                                technique?.technologies?.takeIf { it.isNotBlank() }
                                                    ?: info.frequences ?: ""
                                            val has2G = rawTechs.contains("2G", ignoreCase = true)
                                            val has3G = rawTechs.contains("3G", ignoreCase = true)
                                            val has4G = rawTechs.contains("4G", ignoreCase = true)
                                            val has5G = rawTechs.contains("5G", ignoreCase = true)

                                            val detailsStr = technique?.detailsFrequences ?: ""
                                            val globalStatut = technique?.statut ?: ""
                                            val globalIsProject =
                                                globalStatut.contains("Projet", ignoreCase = true)

                                            fun isTechPlanned(keywords: List<String>): Boolean {
                                                if (detailsStr.isBlank()) return globalIsProject
                                                val lines = detailsStr.split("\n").filter { line ->
                                                    keywords.any { k ->
                                                        line.contains(
                                                            k,
                                                            ignoreCase = true
                                                        )
                                                    }
                                                }
                                                if (lines.isEmpty()) return globalIsProject
                                                return lines.all {
                                                    it.contains(
                                                        "Projet",
                                                        ignoreCase = true
                                                    )
                                                }
                                            }

                                            val is2gProject =
                                                has2G && isTechPlanned(listOf("GSM", "2G"))
                                            val is3gProject =
                                                has3G && isTechPlanned(listOf("UMTS", "3G"))
                                            val is4gProject =
                                                has4G && isTechPlanned(listOf("LTE", "4G"))
                                            val is5gProject =
                                                has5G && isTechPlanned(listOf("NR", "5G"))

                                            val totalTechs =
                                                listOf(has2G, has3G, has4G, has5G).count { it }
                                            val projectTechs = listOf(
                                                is2gProject,
                                                is3gProject,
                                                is4gProject,
                                                is5gProject
                                            ).count { it }
                                            val isEntirelyProject =
                                                totalTechs > 0 && totalTechs == projectTechs

                                            val realTechStatus = siteServiceStatusGrid(
                                                hsEntity = hsEntity,
                                                has2G = has2G,
                                                has3G = has3G,
                                                has4G = has4G,
                                                has5G = has5G,
                                                is2gProject = is2gProject,
                                                is3gProject = is3gProject,
                                                is4gProject = is4gProject,
                                                is5gProject = is5gProject
                                            )

                                            SiteStatusCard(
                                                isProjectSite = isEntirelyProject,
                                                isOutage = isOutage,
                                                outageText = outageText,
                                                outageStartDate = hsEntity?.dateDebut,
                                                outageExpectedRestorationDate = hsEntity?.dateFin,
                                                cardBgColor = MaterialTheme.colorScheme.surfaceVariant,
                                                blockShape = RoundedCornerShape(12.dp),
                                                techStatus = realTechStatus,
                                                outageDetails = hsEntity
                                            )
                                        }
                                    }

                                    "freq" -> {
                                        // Sur un partage scindé, « freq » est retiré de l'ordre de
                                        // cette image : les bandes partent sur leurs propres images.
                                        if (incFreqs) {
                                            if (AppConfig.siteFreqGridDisplay.value) {
                                                ShareSiteFrequenciesBlock(
                                                    info = info,
                                                    technique = technique
                                                )
                                            } else {
                                                ShareSiteFrequencyDetailCard(
                                                    bands = shareBands,
                                                    txtFrequenciesTitle = txtFrequenciesTitle,
                                                    txtBandsNotSpecified = txtBandsNotSpecified,
                                                    txtInService = txtInService,
                                                    txtTechnically = txtTechnically,
                                                    txtProjectApproved = txtProjectApproved,
                                                    txtUnknownStatus = txtUnknownStatus,
                                                    txtActivatedOn = txtActivatedOn,
                                                    txtDateNotSpecifiedAnfr = txtDateNotSpecifiedAnfr
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (incQrCode) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (qrBitmap != null) {
                                        Image(
                                            bitmap = qrBitmap.asImageBitmap(),
                                            contentDescription = stringResource(R.string.brand_qr_code),
                                            modifier = Modifier.size(56.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        ); Spacer(modifier = Modifier.width(16.dp))
                                    }
                                    Column(horizontalAlignment = Alignment.Start) {
                                        Text(
                                            text = stringResource(R.string.appstrings_scan_to_open),
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        ); Text(
                                        text = stringResource(R.string.appstrings_geo_tower_app),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    }
                                }
                            }
                            Text(
                                text = txtGeneratedBy,
                                fontSize = 12.sp,
                                color = Color.Gray,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }

                        // ==========================================
                        // 📸 IMAGES SUIVANTES : Identifiants & Fréquences (partage scindé)
                        // Une image par tranche de bandes : au-delà d'un certain rapport
                        // hauteur/largeur, les messageries redimensionnent et le texte devient
                        // illisible (cf. planSiteShareFrequencyPages).
                        // ==========================================
                        freqPages.forEachIndexed { pageIndex, freqPage ->
                            Column(
                                modifier = Modifier
                                    .width(400.dp)
                                    .wrapContentHeight()
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    txtTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val logoRes = getDetailLogoRes(info.operateur ?: "")
                                        if (logoRes != null) {
                                            Image(
                                                painter = painterResource(id = logoRes),
                                                contentDescription = null,
                                                modifier = Modifier.size(60.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                info.operateur ?: stringResource(R.string.appstrings_unknown),
                                                fontWeight = FontWeight.Bold
                                            )
                                            val rawTechs =
                                                technique?.technologies?.takeIf { it.isNotBlank() }
                                                    ?: info.frequences
                                            Text(
                                                formatTechnologies(rawTechs, stringResource(R.string.appstrings_unknown)),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (info.isZb == 1) {
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Surface(
                                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "ZB",
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                // Les identifiants ouvrent la série : les répéter sur chaque image
                                // coûterait une bande de fréquences par page.
                                if (pageIndex == 0 && incIds && shareOrder.contains("ids")) {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Default.Tag,
                                                    null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                ); Spacer(modifier = Modifier.width(8.dp)); Text(
                                                txtIdentifiers,
                                                fontWeight = FontWeight.Bold
                                            )
                                            }
                                            HorizontalDivider(
                                                modifier = Modifier.padding(vertical = 12.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(
                                                    alpha = 0.5f
                                                )
                                            )
                                            val isCanadaSite = info.idAnfr.startsWith("CA-", ignoreCase = true)
                                            if (isCanadaSite) {
                                                Text(
                                                    "${stringResource(R.string.appstrings_ca_ised_station_number_label)} : ${info.idAnfr}",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                val idSupportValue =
                                                    physique?.idSupport?.takeIf { it.isNotBlank() }
                                                        ?: txtNotSpecified
                                                Text(
                                                    "$txtIdSupportLabel $idSupportValue",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    "$txtAnfrStationNumber ${info.idAnfr}",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                val arcepNidtValue =
                                                    info.arcepNidt?.takeIf { it.isNotBlank() }
                                                        ?: txtNotSpecified
                                                Text(
                                                    "${stringResource(arcepIdentifierLabelResId(info.operateur))}$arcepNidtValue",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                if (incFreqs && shareOrder.contains("freq")) {
                                    if (AppConfig.siteFreqGridDisplay.value) {
                                        // La vue tableau n'est pas découpée : ses deux tableaux se
                                        // regroupent par azimut, une tranche par image casserait
                                        // le regroupement.
                                        ShareSiteFrequenciesBlock(
                                            info = info,
                                            technique = technique
                                        )
                                    } else {
                                        ShareSiteFrequencyDetailCard(
                                            bands = shareBands.subList(freqPage.from, freqPage.to),
                                            txtFrequenciesTitle = txtFrequenciesTitle,
                                            txtBandsNotSpecified = txtBandsNotSpecified,
                                            txtInService = txtInService,
                                            txtTechnically = txtTechnically,
                                            txtProjectApproved = txtProjectApproved,
                                            txtUnknownStatus = txtUnknownStatus,
                                            txtActivatedOn = txtActivatedOn,
                                            txtDateNotSpecifiedAnfr = txtDateNotSpecifiedAnfr,
                                            pageLabel = if (freqPages.size > 1) {
                                                stringResource(
                                                    R.string.appstrings_share_freq_page_indicator,
                                                    pageIndex + 1,
                                                    freqPages.size
                                                )
                                            } else {
                                                null
                                            }
                                        )
                                    }
                                }

                                if (incQrCode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (qrBitmap != null) {
                                            Image(
                                                bitmap = qrBitmap.asImageBitmap(),
                                                contentDescription = stringResource(R.string.brand_qr_code),
                                                modifier = Modifier.size(56.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            ); Spacer(modifier = Modifier.width(16.dp))
                                        }
                                        Column(horizontalAlignment = Alignment.Start) {
                                            Text(
                                                text = stringResource(R.string.appstrings_scan_to_open),
                                                fontSize = 11.sp,
                                                color = Color.Gray
                                            ); Text(
                                            text = stringResource(R.string.appstrings_geo_tower_app),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        }
                                    }
                                }
                                Text(
                                    text = txtGeneratedBy,
                                    fontSize = 12.sp,
                                    color = Color.Gray,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
    }

    val rootView = currentView.rootView as? ViewGroup ?: run {
        Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
        onComplete?.invoke()
        return
    }
    composeView.translationX = 10000f

    try {
        if (composeView.parent != null) {
            (composeView.parent as ViewGroup).removeView(composeView)
        }

        // ✅ La vue fait 400 dp par image : une colonne pour le contenu principal, puis une
        // colonne par tranche de fréquences.
        val expectedWidthDp = SITE_SHARE_COLUMN_WIDTH_DP * (1 + freqPages.size)
        rootView.addView(composeView, ViewGroup.LayoutParams(expectedWidthDp.dpToPx(context), ViewGroup.LayoutParams.WRAP_CONTENT))

    } catch (e: Exception) {
        AppLogger.w(TAG_SHARE_IMAGE, "Site share view setup failed", e)
        Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
        onComplete?.invoke()
        return
    }

    composeView.postDelayed({
        try {
            val columnCount = 1 + freqPages.size
            val expectedWidthDp = SITE_SHARE_COLUMN_WIDTH_DP * columnCount
            val widthSpec = View.MeasureSpec.makeMeasureSpec(expectedWidthDp.dpToPx(context), View.MeasureSpec.EXACTLY)
            val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            composeView.measure(widthSpec, heightSpec)
            composeView.layout(0, 0, composeView.measuredWidth, composeView.measuredHeight)

            if (composeView.measuredWidth > 0 && composeView.measuredHeight > 0) {
                val imagesDir = File(context.cacheDir, "images")
                imagesDir.mkdirs()

                val pendingBitmaps = ArrayList<PendingShareBitmap>()

                // Une image par colonne, dessinée à part : allouer la planche entière
                // (400 dp × nombre d'images) coûterait des dizaines de Mo sur une station chargée.
                val columnWidth = composeView.measuredWidth / columnCount
                for (columnIndex in 0 until columnCount) {
                    val columnBitmap = Bitmap.createBitmap(columnWidth, composeView.measuredHeight, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(columnBitmap)
                    canvas.translate(-(columnIndex * columnWidth).toFloat(), 0f)
                    composeView.draw(canvas)
                    pendingBitmaps += PendingShareBitmap(
                        bitmap = columnBitmap,
                        file = File(
                            imagesDir,
                            if (columnCount == 1) "Geotower_site_${info.idAnfr}.png"
                            else "Geotower_site_${info.idAnfr}_part${columnIndex + 1}.png"
                        ),
                        // Les colonnes n'ont pas la même hauteur : le vide sous la plus courte
                        // est transparent (le fond est peint par chaque colonne, pas par la Row).
                        trimTransparentBottom = true
                    )
                }
                rootView.removeView(composeView)

                elevationProfileBitmap?.let { profileBitmap ->
                    pendingBitmaps += PendingShareBitmap(
                        bitmap = profileBitmap,
                        file = File(imagesDir, "Geotower_site_${info.idAnfr}_profil_altimetrique.png")
                    )
                }

                val lifecycleOwner = currentView.findViewTreeLifecycleOwner()
                if (lifecycleOwner == null) {
                    pendingBitmaps.forEach { pending ->
                        if (!pending.bitmap.isRecycled) pending.bitmap.recycle()
                    }
                    Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                    onComplete?.invoke()
                    return@postDelayed
                }

                lifecycleOwner.lifecycleScope.launch {
                    try {
                        val urisToShare = writeShareBitmapFiles(context, pendingBitmaps)
                        shareOrCopyImageUris(
                            context = context,
                            uris = urisToShare,
                            label = "Capture",
                            chooserTitle = txtShareSiteVia,
                            destination = destination,
                            copiedMessage = txtCopiedToClipboard
                        )
                    } catch (e: Exception) {
                        AppLogger.w(TAG_SHARE_IMAGE, "Site share file export failed", e)
                        Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                    } finally {
                        pendingBitmaps.forEach { pending ->
                            if (!pending.bitmap.isRecycled) pending.bitmap.recycle()
                        }
                        onComplete?.invoke()
                    }
                }
            } else {
                rootView.removeView(composeView)
                Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                onComplete?.invoke()
            }
        } catch (e: Exception) {
            AppLogger.w(TAG_SHARE_IMAGE, "Site share capture failed", e)
            if (composeView.parent != null) rootView.removeView(composeView)
            Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
            onComplete?.invoke()
        }
    }, 500)
}

fun shareFullSiteCapture(
    context: Context,
    currentView: View,
    siteId: String,
    mainInfo: LocalisationEntity,
    antennas: List<LocalisationEntity>,
    physique: PhysiqueEntity?,
    techniquesMap: Map<String, TechniqueEntity>,
    hsDataMap: Map<String, fr.geotower.data.models.SiteHsEntity>, // 🚨 AJOUT
    distanceStr: String,
    bearingStr: String,
    forceDarkTheme: Boolean,
    txtTitle: String,
    txtAddressLabel: String,
    txtNotSpecified: String,
    txtGpsLabel: String,
    txtSupportHeight: String,
    txtDistanceLabel: String,
    txtFromMyPosition: String,
    txtBearingLabel: String,
    txtOperatorsTitle: String,
    txtGeneratedBy: String,
    txtShareSiteVia: String,
    txtIdNumber: String,
    txtInitError: String,
    txtSupportNature: String,
    txtOwner: String,
    mapBitmap: Bitmap?,
    photoBitmaps: List<Bitmap>,
    txtCommunityPhotosTitle: String,
    incMap: Boolean,
    incSupport: Boolean,
    incPhotos: Boolean,
    incOperators: Boolean,
    incConfidential: Boolean,
    incQrCode: Boolean,
    shareOrder: List<String>,
    radioMarkers: List<RadioMapMarker> = emptyList(),
    incRadioEntries: Boolean = radioMarkers.isNotEmpty(),
    destination: ShareImageDestination = ShareImageDestination.Share,
    txtCopiedToClipboard: String = "",
    onComplete: (() -> Unit)? = null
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
                                    .width(400.dp)
                                    .wrapContentHeight()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                            Text(text = txtTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)

                            shareOrder.forEach { block ->
                                when (block) {
                                    "map" -> {
                                        if (incMap && mapBitmap != null) {
                                            Image(
                                                bitmap = mapBitmap.asImageBitmap(),
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }
                                    "support" -> {
                                        if (incSupport) {
                                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                                                Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.primary)
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(stringResource(R.string.appstrings_support_details_title), fontWeight = FontWeight.Bold)
                                                    }
                                                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                                    // ✅ ON UTILISE LES VRAIES DONNÉES DU PYLÔNE
                                                    val isCanadaSite = mainInfo.idAnfr.startsWith("CA-", ignoreCase = true)
                                                    val technique = techniquesMap[mainInfo.idAnfr]
                                                    val fullAddress = technique?.adresse?.takeIf { it.isNotBlank() } ?: stringResource(R.string.appstrings_not_specified)
                                                    val nature = physique?.natureSupport?.takeIf { it.isNotBlank() } ?: txtNotSpecified
                                                    val proprietaire = physique?.proprietaire?.takeIf { it.isNotBlank() } ?: stringResource(R.string.appstrings_unknown)
                                                    val hauteur = formatShareHeightMeters(physique?.hauteur)
                                                    val idSupportValue = if (isCanadaSite) {
                                                        mainInfo.idAnfr
                                                    } else {
                                                        physique?.idSupport?.takeIf { it.isNotBlank() } ?: txtNotSpecified
                                                    }

                                                    Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append("$txtIdNumber ") }; withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(idSupportValue) } }, fontSize = 14.sp)
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append("$txtAddressLabel ") }; withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(fullAddress) } }, fontSize = 14.sp)
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append("$txtGpsLabel ") }; withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(String.format(Locale.US, "%.5f, %.5f", mainInfo.latitude, mainInfo.longitude)) } }, fontSize = 14.sp)
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append("$txtSupportNature : ") }; withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(nature) } }, fontSize = 14.sp)
                                                    if (!isCanadaSite) {
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append("$txtOwner : ") }; withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(proprietaire) } }, fontSize = 14.sp)
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append("$txtSupportHeight ") }; withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(hauteur) } }, fontSize = 14.sp)

                                                    if (incConfidential) {
                                                        Spacer(modifier = Modifier.height(8.dp))
                                                        Text(stringResource(R.string.appstrings_distance_hidden), fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                                    } else {
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append("$txtDistanceLabel ") }; withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append("$distanceStr $txtFromMyPosition") } }, fontSize = 14.sp)
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append("$txtBearingLabel ") }; withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(bearingStr) } }, fontSize = 14.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    "photos" -> {
                                        if (incPhotos && photoBitmaps.isNotEmpty()) {
                                            ShareCommunityPhotosBlock(
                                                photoBitmaps = photoBitmaps,
                                                title = txtCommunityPhotosTitle
                                            )
                                        }
                                    }
                                    "operators" -> {
                                        if (incOperators) {
                                            Column {
                                                Text(text = "$txtOperatorsTitle (${antennas.size})", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.height(8.dp))
                                                antennas.forEach { antenna ->
                                                    OperatorDetailItem(
                                                        antenna = antenna,
                                                        technique = techniquesMap[antenna.idAnfr],
                                                        hsEntity = hsDataMap[antenna.idAnfr], // 🚨 PASSAGE DE LA PANNE ICI
                                                        cardBgColor = Color.Transparent,
                                                        blockShape = RoundedCornerShape(0.dp),
                                                        useOneUi = false,
                                                        onClick = {}
                                                    )
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                                                }
                                            }
                                        }
                                    }
                                    SUPPORT_SHARE_RADIO_ENTRIES -> {
                                        if (incRadioEntries && radioMarkers.isNotEmpty()) {
                                            RadioShareSupportEntriesBlock(
                                                markers = radioMarkers,
                                                txtSupportEntriesTitle = stringResource(R.string.appstrings_radio_share_block_support_entries),
                                                txtOther = stringResource(R.string.appstrings_radio_share_other),
                                                txtElements = stringResource(R.string.appstrings_radio_share_elements),
                                                cardBgColor = MaterialTheme.colorScheme.surfaceVariant,
                                                blockShape = RoundedCornerShape(12.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // ✅ CORRECTION : On entoure avec if (incQrCode)
                            if (incQrCode) {
                                val qrUri = "geotower://support/${android.net.Uri.encode(siteId)}"
                                val qrBitmap = remember(qrUri) { generateQrCodeBitmap(qrUri, 200) }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (qrBitmap != null) {
                                        Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = stringResource(R.string.brand_qr_code), modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)))
                                        Spacer(modifier = Modifier.width(16.dp))
                                    }
                                    Column(horizontalAlignment = Alignment.Start) {
                                        Text(text = stringResource(R.string.appstrings_scan_to_open), fontSize = 11.sp, color = Color.Gray)
                                        Text(text = stringResource(R.string.appstrings_geo_tower_app), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }

                            Text(text = txtGeneratedBy, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.align(Alignment.CenterHorizontally))
                            }
                        }
                    }
                }
            }
        }

        val rootView = currentView.rootView as? ViewGroup ?: run {
            Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
            onComplete?.invoke()
            return
        }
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
                val safeId = (physique?.idSupport?.takeIf { it.isNotBlank() } ?: siteId)
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                val pending = PendingShareBitmap(
                    bitmap = bitmap,
                    file = File(cachePath, "Geotower_support_$safeId.png")
                )
                val lifecycleOwner = currentView.findViewTreeLifecycleOwner()
                if (lifecycleOwner == null) {
                    bitmap.recycle()
                    Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                    onComplete?.invoke()
                    return@post
                }

                lifecycleOwner.lifecycleScope.launch {
                    try {
                        val uri = writeShareBitmapFiles(context, listOf(pending)).single()
                        shareOrCopyImageUris(
                            context = context,
                            uris = listOf(uri),
                            label = "Capture",
                            chooserTitle = txtShareSiteVia,
                            destination = destination,
                            copiedMessage = txtCopiedToClipboard
                        )
                    } catch (e: Exception) {
                        AppLogger.w(TAG_SHARE_IMAGE, "Support share file export failed", e)
                        Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                    } finally {
                        if (!bitmap.isRecycled) bitmap.recycle()
                        onComplete?.invoke()
                    }
                }
            } catch (e: Exception) {
                AppLogger.w(TAG_SHARE_IMAGE, "Support share capture failed", e)
                Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                if (composeView.parent != null) rootView.removeView(composeView)
                onComplete?.invoke()
            }
        }
    } catch (e: Exception) {
        AppLogger.w(TAG_SHARE_IMAGE, "Support share initialization failed", e)
        Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
        onComplete?.invoke()
    }
}

/** « Orange · 1234567 » : station identifiée dans la notification de génération. */
private fun LocalisationEntity.reportStationLabel(): String {
    return listOf(operateur.orEmpty(), idAnfr)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
}

/** Une page du rapport PDF support : la station concernée et la tranche de tableaux à publier. */
private data class PdfSupportPagePlan(
    val info: LocalisationEntity,
    val technique: TechniqueEntity?,
    val tables: PdfReportTables,
    val slice: PdfReportTableSlice
)

/**
 * Génère un PDF multi-pages pour un support : toutes les stations de tous les opérateurs, dans
 * l'ordre des opérateurs. Chaque station ouvre une page reprenant la mise en page PDF mono-station
 * (GeoTowerPdfAntennaReportContent), suivie d'autant de pages de suite que ses tableaux le demandent
 * — aucune ligne n'est tronquée. Les pages sont écrites en PNG temporaires puis relues une par une
 * à l'écriture du PDF, pour ne pas garder tout le rapport en mémoire.
 */
fun shareSupportMultiOperatorPdf(
    context: Context,
    currentView: View,
    siteId: String,
    antennas: List<LocalisationEntity>,
    physique: PhysiqueEntity?,
    techniquesMap: Map<String, TechniqueEntity>,
    hsDataMap: Map<String, fr.geotower.data.models.SiteHsEntity>,
    distanceStr: String,
    mapBitmap: Bitmap?,
    incMap: Boolean,
    incConfidential: Boolean,
    incQrCode: Boolean,
    chooserTitle: String,
    txtInitError: String,
    bearingStr: String = "",
    photoBitmaps: List<Bitmap> = emptyList(),
    txtCommunityPhotosTitle: String = "",
    incSupport: Boolean = true,
    incPhotos: Boolean = false,
    /** Meilleur speedtest SignalQuest par station (clé = `id_anfr`), vide si l'option est coupée. */
    speedtestByStation: Map<String, fr.geotower.data.api.SqSpeedtestData> = emptyMap(),
    incSpeedtest: Boolean = false,
    incThroughput: Boolean = false,
    destination: ShareImageDestination = ShareImageDestination.Pdf,
    onComplete: (() -> Unit)? = null
) {
    // Toutes les stations, regroupées par opérateur : un support mutualisé en déclare plusieurs par
    // opérateur (technos séparées, faisceaux hertziens…) et chacune porte ses propres fréquences.
    val stations = antennas
        .groupBy { (it.operateur ?: "").trim() }
        .values
        .flatMap { group -> group.sortedBy { it.idAnfr } }

    if (stations.isEmpty()) {
        PdfReportNotifier.cancelProgress(context)
        onComplete?.invoke()
        return
    }

    val txtUnknown = context.getString(R.string.appstrings_unknown)
    val txtAzimuthNotSpecified = context.getString(R.string.appstrings_azimuth_not_specified)
    val firstPageSpaceDp = if (AppConfig.shareSiteStatus.value) {
        PDF_TABLE_SPACE_FIRST_PAGE_DP
    } else {
        PDF_TABLE_SPACE_FIRST_PAGE_NO_STATUS_DP
    }
    val pagePlans = stations.flatMap { station ->
        val technique = techniquesMap[station.idAnfr]
        val tables = buildPdfReportTables(station, technique, txtUnknown, txtAzimuthNotSpecified)
        planPdfReportTableSlices(
            tables = tables,
            includeTables = true,
            firstPageSpaceDp = firstPageSpaceDp
        ).map { slice -> PdfSupportPagePlan(station, technique, tables, slice) }
    }

    val safeId = (physique?.idSupport?.takeIf { it.isNotBlank() } ?: siteId).shareSafeFilePart()
    exportGeoTowerPdfPages(
        context = context,
        currentView = currentView,
        pageCount = pagePlans.size,
        fileName = "GeoTower_support_$safeId.pdf",
        chooserTitle = chooserTitle,
        txtInitError = txtInitError,
        destination = destination,
        onComplete = onComplete,
        pageDetail = { index -> pagePlans[index].info.reportStationLabel() }
    ) { index, pageLabel ->
        val plan = pagePlans[index]
        GeoTowerPdfAntennaReportContent(
            context = context,
            info = plan.info,
            physique = physique,
            technique = plan.technique,
            hsDataMap = hsDataMap,
            speedtestData = speedtestByStation[plan.info.idAnfr],
            distanceStr = distanceStr,
            txtAddressLabel = stringResource(R.string.appstrings_address_label),
            txtNotSpecified = stringResource(R.string.appstrings_not_specified),
            txtGpsLabel = stringResource(R.string.appstrings_gps_label),
            txtSupportHeight = stringResource(R.string.appstrings_support_height),
            txtDistanceLabel = stringResource(R.string.appstrings_distance_label),
            txtFromMyPosition = stringResource(R.string.appstrings_from_my_position),
            txtGeneratedBy = stringResource(R.string.appstrings_generated_by),
            txtimplementation = stringResource(R.string.appstrings_implementation),
            txtLastModification = stringResource(R.string.appstrings_last_modification),
            txtIdentifiers = stringResource(R.string.appstrings_identifiers),
            txtIdNumber = stringResource(R.string.appstrings_id_number),
            txtAnfrStationNumber = stringResource(R.string.appstrings_anfr_station_number),
            txtDates = stringResource(R.string.appstrings_dates),
            txtIdSupportLabel = stringResource(R.string.appstrings_id_support_label),
            txtSupportDetailsTitle = stringResource(R.string.appstrings_support_details_title),
            txtSupportNature = stringResource(R.string.appstrings_support_nature),
            txtOwner = stringResource(R.string.appstrings_owner),
            txtExploitant = stringResource(R.string.appstrings_exploitant),
            mapBitmap = mapBitmap,
            photoBitmaps = photoBitmaps,
            txtCommunityPhotosTitle = txtCommunityPhotosTitle,
            incPhotos = incPhotos && photoBitmaps.isNotEmpty(),
            incMap = incMap,
            incSupport = incSupport,
            incIds = true,
            incDates = true,
            incAddress = true,
            incFreqs = true,
            incSpeedtest = incSpeedtest,
            incThroughput = incThroughput,
            incConfidential = incConfidential,
            incQrCode = incQrCode,
            shareOrder = SUPPORT_PDF_BLOCKS,
            tables = plan.tables,
            tableSlice = plan.slice,
            pageLabel = pageLabel,
            bearingStr = bearingStr,
            txtBearingLabel = stringResource(R.string.appstrings_bearing_label)
        )
    }
}

/**
 * Rapport PDF d'une seule station (fiche antenne). Même moteur que le rapport support :
 * une page d'identité puis autant de pages de suite que les tableaux en réclament.
 */
private fun shareAntennaReportPdf(
    context: Context,
    currentView: View,
    info: LocalisationEntity,
    physique: PhysiqueEntity?,
    technique: TechniqueEntity?,
    hsDataMap: Map<String, fr.geotower.data.models.SiteHsEntity>,
    speedtestData: fr.geotower.data.api.SqSpeedtestData?,
    distanceStr: String,
    bearingStr: String,
    mapBitmap: Bitmap?,
    photoBitmaps: List<Bitmap>,
    txtCommunityPhotosTitle: String,
    incPhotos: Boolean,
    incMap: Boolean,
    incSupport: Boolean,
    incIds: Boolean,
    incDates: Boolean,
    incAddress: Boolean,
    incFreqs: Boolean,
    incSpeedtest: Boolean,
    incThroughput: Boolean,
    incConfidential: Boolean,
    incQrCode: Boolean,
    shareOrder: List<String>,
    chooserTitle: String,
    txtInitError: String,
    destination: ShareImageDestination,
    onComplete: (() -> Unit)? = null
) {
    val tables = buildPdfReportTables(
        info = info,
        technique = technique,
        txtUnknown = context.getString(R.string.appstrings_unknown),
        txtAzimuthNotSpecified = context.getString(R.string.appstrings_azimuth_not_specified)
    )
    // La colonne de droite partage sa hauteur avec la carte de statut quand celle-ci est affichée.
    val hasStatusCard = AppConfig.shareSiteStatus.value && shareOrder.contains("status")
    val slices = planPdfReportTableSlices(
        tables = tables,
        includeTables = incFreqs && shareOrder.contains("freq"),
        firstPageSpaceDp = if (hasStatusCard) {
            PDF_TABLE_SPACE_FIRST_PAGE_DP
        } else {
            PDF_TABLE_SPACE_FIRST_PAGE_NO_STATUS_DP
        }
    )

    exportGeoTowerPdfPages(
        context = context,
        currentView = currentView,
        pageCount = slices.size,
        fileName = "GeoTower_rapport_${info.idAnfr.shareSafeFilePart()}.pdf",
        chooserTitle = chooserTitle,
        txtInitError = txtInitError,
        destination = destination,
        onComplete = onComplete,
        pageDetail = { info.reportStationLabel() }
    ) { index, pageLabel ->
        GeoTowerPdfAntennaReportContent(
            context = context,
            info = info,
            physique = physique,
            technique = technique,
            hsDataMap = hsDataMap,
            speedtestData = speedtestData,
            distanceStr = distanceStr,
            txtAddressLabel = stringResource(R.string.appstrings_address_label),
            txtNotSpecified = stringResource(R.string.appstrings_not_specified),
            txtGpsLabel = stringResource(R.string.appstrings_gps_label),
            txtSupportHeight = stringResource(R.string.appstrings_support_height),
            txtDistanceLabel = stringResource(R.string.appstrings_distance_label),
            txtFromMyPosition = stringResource(R.string.appstrings_from_my_position),
            txtGeneratedBy = stringResource(R.string.appstrings_generated_by),
            txtimplementation = stringResource(R.string.appstrings_implementation),
            txtLastModification = stringResource(R.string.appstrings_last_modification),
            txtIdentifiers = stringResource(R.string.appstrings_identifiers),
            txtIdNumber = stringResource(R.string.appstrings_id_number),
            txtAnfrStationNumber = stringResource(R.string.appstrings_anfr_station_number),
            txtDates = stringResource(R.string.appstrings_dates),
            txtIdSupportLabel = stringResource(R.string.appstrings_id_support_label),
            txtSupportDetailsTitle = stringResource(R.string.appstrings_support_details_title),
            txtSupportNature = stringResource(R.string.appstrings_support_nature),
            txtOwner = stringResource(R.string.appstrings_owner),
            txtExploitant = stringResource(R.string.appstrings_exploitant),
            mapBitmap = mapBitmap,
            photoBitmaps = photoBitmaps,
            txtCommunityPhotosTitle = txtCommunityPhotosTitle,
            incPhotos = incPhotos,
            incMap = incMap,
            incSupport = incSupport,
            incIds = incIds,
            incDates = incDates,
            incAddress = incAddress,
            incFreqs = incFreqs,
            incSpeedtest = incSpeedtest,
            incThroughput = incThroughput,
            incConfidential = incConfidential,
            incQrCode = incQrCode,
            shareOrder = shareOrder,
            tables = tables,
            tableSlice = slices[index],
            pageLabel = pageLabel,
            bearingStr = bearingStr,
            txtBearingLabel = stringResource(R.string.appstrings_bearing_label)
        )
    }
}

/**
 * Rend séquentiellement les pages d'un rapport PDF hors écran (une page = un bitmap au gabarit A4),
 * spoole chacune en PNG temporaire, puis partage ou enregistre le document.
 */
private fun exportGeoTowerPdfPages(
    context: Context,
    currentView: View,
    pageCount: Int,
    fileName: String,
    chooserTitle: String,
    txtInitError: String,
    destination: ShareImageDestination,
    onComplete: (() -> Unit)?,
    /** Station rendue par la page, affichée dans la notification de progression. */
    pageDetail: (pageIndex: Int) -> String = { "" },
    pageContent: @Composable (pageIndex: Int, pageLabel: String) -> Unit
) {
    val rootView = currentView.rootView as? ViewGroup
    if (pageCount <= 0 || rootView == null) {
        PdfReportNotifier.cancelProgress(context)
        onComplete?.invoke()
        return
    }

    val spoolDir = File(context.cacheDir, "pdf_pages")
    val pageFiles = mutableListOf<File>()
    val targetWidthPx = PDF_PAGE_WIDTH_DP.toInt().dpToPx(context)
    runCatching {
        spoolDir.mkdirs()
        spoolDir.listFiles()?.forEach { it.delete() }
    }

    fun finishAndExport() {
        try {
            if (pageFiles.isEmpty()) {
                Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                return
            }
            val pages = GeoTowerReportPdfPages.Spooled(pageFiles.toList())
            if (destination == ShareImageDestination.PdfDownload) {
                val savedUri = downloadGeoTowerReportPdf(context, pages, fileName)
                if (savedUri != null) {
                    // Le rapport est enregistré : on propose de l'ouvrir plutôt qu'un simple toast.
                    PdfDownloadNotice.show(savedUri, fileName)
                    PdfReportNotifier.showDownloaded(context, savedUri, fileName)
                } else {
                    Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                }
            } else {
                shareGeoTowerReportPdf(
                    context = context,
                    pages = pages,
                    fileName = fileName,
                    chooserTitle = chooserTitle
                )
            }
        } catch (e: Exception) {
            AppLogger.w(TAG_SHARE_IMAGE, "Report PDF export failed", e)
            Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
        } finally {
            // Le PDF est écrit : les pages intermédiaires n'ont plus de raison d'occuper le cache.
            pageFiles.forEach { runCatching { it.delete() } }
            PdfReportNotifier.cancelProgress(context)
            onComplete?.invoke()
        }
    }

    fun renderPageAt(index: Int) {
        if (index >= pageCount) {
            finishAndExport()
            return
        }
        val pageLabel = context.getString(R.string.appstrings_pdf_page_indicator, index + 1, pageCount)
        PdfReportNotifier.showProgress(
            context = context,
            pageNumber = index + 1,
            pageCount = pageCount,
            detail = pageDetail(index)
        )
        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(currentView.findViewTreeLifecycleOwner())
            setViewTreeSavedStateRegistryOwner(currentView.findViewTreeSavedStateRegistryOwner())
            setViewTreeViewModelStoreOwner(currentView.findViewTreeViewModelStoreOwner())
            setContent {
                MaterialTheme(colorScheme = lightColorScheme()) {
                    GeoTowerExportUiStyleProvider {
                        Surface(color = Color.White) {
                            pageContent(index, pageLabel)
                        }
                    }
                }
            }
        }

        try {
            if (composeView.parent != null) (composeView.parent as ViewGroup).removeView(composeView)
            composeView.translationX = 10000f
            rootView.addView(composeView, ViewGroup.LayoutParams(targetWidthPx, ViewGroup.LayoutParams.WRAP_CONTENT))
        } catch (e: Exception) {
            AppLogger.w(TAG_SHARE_IMAGE, "Report PDF page setup failed", e)
            renderPageAt(index + 1)
            return
        }

        composeView.postDelayed({
            try {
                val widthSpec = View.MeasureSpec.makeMeasureSpec(targetWidthPx, View.MeasureSpec.EXACTLY)
                val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                composeView.measure(widthSpec, heightSpec)
                composeView.layout(0, 0, composeView.measuredWidth, composeView.measuredHeight)
                if (composeView.measuredWidth > 0 && composeView.measuredHeight > 0) {
                    val raw = Bitmap.createBitmap(composeView.measuredWidth, composeView.measuredHeight, Bitmap.Config.ARGB_8888)
                    composeView.draw(Canvas(raw))
                    val page = if (raw.width > PDF_PAGE_MAX_WIDTH_PX) {
                        val scaledHeight = (raw.height.toLong() * PDF_PAGE_MAX_WIDTH_PX / raw.width)
                            .toInt()
                            .coerceAtLeast(1)
                        Bitmap.createScaledBitmap(raw, PDF_PAGE_MAX_WIDTH_PX, scaledHeight, true)
                            .also { if (it != raw) raw.recycle() }
                    } else {
                        raw
                    }
                    // Spool immédiat : une seule page plein format vit en mémoire à la fois.
                    val pageFile = File(spoolDir, "page_${"%03d".format(pageFiles.size + 1)}.png")
                    if (composeView.parent != null) rootView.removeView(composeView)
                    CoroutineScope(Dispatchers.Main).launch {
                        try {
                            withContext(Dispatchers.IO) {
                                FileOutputStream(pageFile).use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
                            }
                            pageFiles.add(pageFile)
                        } catch (e: Exception) {
                            AppLogger.w(TAG_SHARE_IMAGE, "Report PDF page capture failed", e)
                        } finally {
                            page.recycle()
                            renderPageAt(index + 1)
                        }
                    }
                    return@postDelayed
                }
            } catch (e: Exception) {
                AppLogger.w(TAG_SHARE_IMAGE, "Report PDF page capture failed", e)
            }
            if (composeView.parent != null) rootView.removeView(composeView)
            renderPageAt(index + 1)
        }, 450)
    }

    renderPageAt(0)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ShareGenerationDialog(message: String) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(sizing.component(28.dp)),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = sizing.component(6.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = sizing.spacing(28.dp), vertical = sizing.spacing(26.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
            ) {
                CircularWavyProgressIndicator(modifier = Modifier.size(sizing.component(58.dp)))
                Text(
                    text = message,
                    style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ThemeOptionItem(
    iconVector: ImageVector? = null,
    iconRes: Int? = null,
    label: String,
    subLabel: String? = null,
    trailingIcon: ImageVector? = null,
    isSubItem: Boolean = false,
    useOneUi: Boolean,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(if (useOneUi) RoundedCornerShape(sizing.component(16.dp)) else RoundedCornerShape(sizing.component(12.dp)))
            .clickable(onClick = onClick)
            .padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(if (isSubItem) 8.dp else 12.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val iconSize = sizing.component(24.dp)
        if (iconRes != null) {
            Image(painter = painterResource(id = iconRes), contentDescription = null, modifier = Modifier.size(iconSize).clip(RoundedCornerShape(sizing.component(4.dp))))
        } else if (iconVector != null) {
            Icon(imageVector = iconVector, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(iconSize))
        }
        Spacer(modifier = Modifier.width(sizing.spacing(16.dp)))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, fontWeight = if (isSubItem) FontWeight.Medium else FontWeight.SemiBold, fontSize = sizing.text(if (isSubItem) 15.sp else 16.sp), color = MaterialTheme.colorScheme.onSurface)
            if (subLabel != null) { Text(text = subLabel, fontSize = sizing.text(13.sp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (trailingIcon != null) { Icon(trailingIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(sizing.component(24.dp))) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AntennaShareMenu(
    info: LocalisationEntity,
    physique: PhysiqueEntity?,
    technique: TechniqueEntity?,
    hsDataMap: Map<String, fr.geotower.data.models.SiteHsEntity>, // 🚨 AJOUT
    distanceStr: String,
    bearingStr: String,
    useOneUi: Boolean,
    buttonShape: Shape,
    globalMapRef: org.osmdroid.views.MapView?,
    communityPhotos: List<CommunityPhoto>,
    speedtestData: fr.geotower.data.api.SqSpeedtestData?, // 🚨 NEW
    globalMapLibreRef: org.maplibre.android.maps.MapLibreMap? = null,
    isNonMobileSite: Boolean = false,
    nonMobileServiceMask: Int = 0,
    nonMobileSystemMask: Int = 0,
    hasFhLink: Boolean = false
) {
    val context = LocalContext.current
    val currentView = LocalView.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val prefs = remember(context) { context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

    val safeClick = rememberSafeClick()

    var showShareSheet by remember { mutableStateOf(false) }
    var showSelectionSheet by remember { mutableStateOf(false) }
    var selectedShareTheme by remember { mutableStateOf(false) }
    var isGeneratingShare by remember { mutableStateOf(false) }
    var generationMessage by remember { mutableStateOf("") }
    val sharePhotoScopeId = physique?.idSupport ?: info.idAnfr
    val visibleSharePhotos = remember(communityPhotos, info.operateur, sharePhotoScopeId, showShareSheet) {
        visibleCommunityPhotosForShare(
            photos = communityPhotos,
            prefs = prefs,
            operatorNames = listOf(info.operateur),
            favoriteScopeId = sharePhotoScopeId
        )
    }
    val hasSharePhotos = visibleSharePhotos.isNotEmpty()

    var incMap by remember { mutableStateOf(SharePrefs.siteMapEnabled.read(prefs)) }
    var incElevationProfile by remember { mutableStateOf(SharePrefs.siteElevationProfileEnabled.read(prefs)) }
    var incSupport by remember { mutableStateOf(SharePrefs.siteSupportEnabled.read(prefs)) }
    var incHeights by remember { mutableStateOf(prefs.getBoolean("share_heights_enabled", true)) }
    var incIds by remember { mutableStateOf(SharePrefs.siteIdsEnabled.read(prefs)) }
    var incDates by remember { mutableStateOf(SharePrefs.siteDatesEnabled.read(prefs)) }
    var incAddress by remember { mutableStateOf(SharePrefs.siteAddressEnabled.read(prefs)) }
    var incPhotos by remember { mutableStateOf(SharePrefs.sitePhotosEnabled.read(prefs)) }
    var incSpeedtest by remember { mutableStateOf(SharePrefs.siteSpeedtestEnabled.read(prefs)) } // 🚨 NEW
    var incThroughput by remember { mutableStateOf(SharePrefs.siteThroughputEnabled.read(prefs)) }
    var incFreqs by remember { mutableStateOf(SharePrefs.siteFrequencyEnabled.read(prefs)) }
    var incConfidential by remember { mutableStateOf(SharePrefs.siteConfidentialEnabled.read(prefs)) }
    var incQrCode by remember { mutableStateOf(SharePrefs.siteQrEnabled.read(prefs)) }
    var incSplitImage by remember { mutableStateOf(SharePrefs.siteSplitImageEnabled.read(prefs)) } // ✅ NOUVELLE VARIABLE SCINDER
    var shareOrder by remember {
        mutableStateOf(
            SharePrefs.siteOrder(prefs)
        )
    }
    val effectiveIncElevationProfile = incElevationProfile && (!isNonMobileSite || hasFhLink)
    val effectiveIncPhotos = incPhotos && !isNonMobileSite
    val effectiveIncSpeedtest = incSpeedtest && !isNonMobileSite
    val effectiveIncThroughput = incThroughput && !isNonMobileSite
    val effectiveShareOrder = if (isNonMobileSite) {
        shareOrder.filterNot {
            it == "status" || it == "photos" || it == "speedtest" || it == "throughput" ||
                (it == "elevation_profile" && !hasFhLink)
        }
    } else {
        shareOrder
    }

    // ✅ FORCE LE RECHARGEMENT DES PARAMÈTRES PAR DÉFAUT À CHAQUE OUVERTURE
    LaunchedEffect(showShareSheet) {
        if (showShareSheet) {
            incMap = SharePrefs.siteMapEnabled.read(prefs)
            incElevationProfile = SharePrefs.siteElevationProfileEnabled.read(prefs)
            incSupport = SharePrefs.siteSupportEnabled.read(prefs)
            incIds = SharePrefs.siteIdsEnabled.read(prefs)
            incDates = SharePrefs.siteDatesEnabled.read(prefs)
            incAddress = SharePrefs.siteAddressEnabled.read(prefs)
            incPhotos = SharePrefs.sitePhotosEnabled.read(prefs)
            incSpeedtest = SharePrefs.siteSpeedtestEnabled.read(prefs) // 🚨 NEW
            incThroughput = SharePrefs.siteThroughputEnabled.read(prefs)
            incFreqs = SharePrefs.siteFrequencyEnabled.read(prefs)
            incConfidential = SharePrefs.siteConfidentialEnabled.read(prefs)
            incQrCode = SharePrefs.siteQrEnabled.read(prefs)
            incSplitImage = SharePrefs.siteSplitImageEnabled.read(prefs) // ✅ CHARGEMENT DE L'ÉTAT
            shareOrder = SharePrefs.siteOrder(prefs)
        }
    }

    val txtSiteDetailsTitle = stringResource(R.string.appstrings_site_detail_title)
    val txtAddressLabel = stringResource(R.string.appstrings_address_label)
    val txtNotSpecified = stringResource(R.string.appstrings_not_specified)
    val txtGpsLabel = stringResource(R.string.appstrings_gps_label)
    val txtSupportHeight = stringResource(R.string.appstrings_support_height)
    val txtDistanceLabel = stringResource(R.string.appstrings_distance_label)
    val txtFromMyPosition = stringResource(R.string.appstrings_from_my_position)
    val txtBearingLabel = stringResource(R.string.appstrings_bearing_label)
    val txtGeneratedBy = stringResource(R.string.appstrings_generated_by)
    val txtShareSiteVia = stringResource(R.string.appstrings_share_site_via)
    val txtimplementation = stringResource(R.string.appstrings_implementation)
    val txtLastModification = stringResource(R.string.appstrings_last_modification)
    val txtIdentifiers = stringResource(R.string.appstrings_identifiers)
    val txtIdNumber = stringResource(R.string.appstrings_id_number)
    val txtFrequenciesTitle = stringResource(R.string.appstrings_frequencies_title)
    val txtBandsNotSpecified = stringResource(R.string.appstrings_bands_not_specified)
    val txtInService = stringResource(R.string.appstrings_in_service)
    val txtTechnically = stringResource(R.string.appstrings_technically)
    val txtUnknownStatus = stringResource(R.string.appstrings_unknown_status)
    val txtAnfrStationNumber = stringResource(R.string.appstrings_anfr_station_number)
    val txtDates = stringResource(R.string.appstrings_dates)
    val txtError = stringResource(R.string.appstrings_error)
    val txtProjectApproved = stringResource(R.string.appstrings_project_approved)
    val txtActivatedOn = stringResource(R.string.appstrings_activated_on)
    val txtDateNotSpecifiedAnfr = stringResource(R.string.appstrings_date_not_specified_anfr)
    val txtPanelHeightsTitle = stringResource(R.string.appstrings_panel_heights_title)
    val txtAzimuths = stringResource(R.string.appstrings_azimuths_label)
    val txtIdSupportLabel = stringResource(R.string.appstrings_id_support_label)
    val txtSupportDetailsTitle = stringResource(R.string.appstrings_support_details_title)
    val txtSupportNature = stringResource(R.string.appstrings_support_nature)
    val txtOwner = stringResource(R.string.appstrings_owner)
    val txtExploitant = stringResource(R.string.appstrings_exploitant)
    val txtAntennaType = stringResource(R.string.appstrings_antenna_type)
    val txtCommunityPhotosTitle = stringResource(R.string.appstrings_share_photos_option)
    val txtThemeLight = stringResource(R.string.appstrings_theme_light)
    val txtLightModeDesc = stringResource(R.string.appstrings_light_mode_desc)
    val txtThemeDark = stringResource(R.string.appstrings_theme_dark)
    val txtDarkModeDesc = stringResource(R.string.appstrings_dark_mode_desc)
    val txtShareSite = stringResource(R.string.appstrings_share_site)
    val txtShareAs = stringResource(R.string.appstrings_share_as)
    val txtImageContent = stringResource(R.string.appstrings_image_content)
    val txtShareConfidentialOption = stringResource(R.string.appstrings_share_confidential_option)
    val txtShareConfidentialDesc = stringResource(R.string.appstrings_share_confidential_desc)
    val txtGenerateImage = stringResource(R.string.appstrings_share_action_share)
    val txtCopyImage = stringResource(R.string.appstrings_copy)
    val txtMove = stringResource(R.string.appstrings_move)
    val txtInitError = stringResource(R.string.appstrings_init_error)
    val txtUnknown = stringResource(R.string.appstrings_unknown)
    val txtShareImageGenerationInProgress = stringResource(R.string.appstrings_share_image_generation_in_progress)
    val txtShareImagePreparingInProgress = stringResource(R.string.appstrings_share_image_preparing_in_progress)
    val txtShareElevationProfileOnlyUnavailable = stringResource(R.string.appstrings_share_elevation_profile_only_unavailable)
    val txtPhotoCopiedToClipboard = stringResource(R.string.appstrings_photo_copied_to_clipboard)
    val txtElevationProfileTitle = stringResource(R.string.appstrings_elevation_profile_title)
    val txtElevationProfileLoading = stringResource(R.string.appstrings_elevation_profile_loading)
    val txtElevationProfileDistance = stringResource(R.string.appstrings_elevation_profile_distance)
    val txtElevationProfileSupportHeight = stringResource(R.string.appstrings_elevation_profile_support_height)
    val txtElevationProfileSupportHeightDetail = stringResource(R.string.appstrings_elevation_profile_support_height_detail)
    val txtElevationProfileStartAltitude = stringResource(R.string.appstrings_elevation_profile_start_altitude)
    val txtElevationProfileStartAltitudeDetail = stringResource(R.string.appstrings_elevation_profile_start_altitude_detail)
    val txtElevationProfileSiteAltitude = stringResource(R.string.appstrings_elevation_profile_site_altitude)
    val txtElevationProfileSiteAltitudeDetail = stringResource(R.string.appstrings_elevation_profile_site_altitude_detail)
    val txtElevationProfileFrequency = stringResource(R.string.appstrings_elevation_profile_frequency)
    val txtElevationProfileDirectLineLabel = stringResource(R.string.appstrings_elevation_profile_direct_line_label)
    val txtElevationProfileFresnelLabel = stringResource(R.string.appstrings_elevation_profile_fresnel_label)
    val txtElevationProfileLineClear = stringResource(R.string.appstrings_elevation_profile_line_clear)
    val txtElevationProfileLineBlocked = stringResource(R.string.appstrings_elevation_profile_line_blocked)
    val txtElevationProfileFresnelClear = stringResource(R.string.appstrings_elevation_profile_fresnel_clear)
    val txtElevationProfileFresnelBlocked = stringResource(R.string.appstrings_elevation_profile_fresnel_blocked)
    val txtElevationProfileFresnelExplanation = stringResource(R.string.appstrings_elevation_profile_fresnel_explanation)
    val txtElevationProfileIgnSource = stringResource(R.string.appstrings_elevation_profile_ign_source)

    Button(
        onClick = { safeClick { showShareSheet = true } },
        modifier = Modifier.fillMaxWidth().height(sizing.component(56.dp)),
        shape = buttonShape,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
    ) {
        Icon(Icons.Default.Share, null, modifier = Modifier.size(sizing.component(24.dp)))
        Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
        Text(txtShareSite, style = sizing.textStyle(MaterialTheme.typography.labelLarge), fontWeight = FontWeight.Bold)
    }

    if (isGeneratingShare) {
        ShareGenerationDialog(generationMessage.ifBlank { txtShareImageGenerationInProgress })
    }

    fun startAntennaImageExport(destination: ShareImageDestination) {
        if (isGeneratingShare) return
        isGeneratingShare = true
        generationMessage = txtShareImageGenerationInProgress
        showSelectionSheet = false
        val isPdfDestination = destination.isPdfExport()
        val shareOnlyElevationProfile = !isPdfDestination && isOnlyElevationProfileSelected(
            shareOrder = shareOrder,
            incElevationProfile = incElevationProfile,
            incMap = incMap,
            incSupport = incSupport,
            incIds = incIds,
            incDates = incDates,
            incAddress = incAddress,
            incPhotos = incPhotos,
            hasPhotos = hasSharePhotos,
            incFreqs = incFreqs,
            incSpeedtest = incSpeedtest,
            incThroughput = incThroughput
        )
        // Enregistré au clic, une fois le contenu connu : un partage « profil d'élévation
        // seul » ne doit pas se relire comme une fiche complète dans l'historique.
        ShareHistoryStore.record(
            context = context,
            kind = ShareHistoryStore.KIND_MOBILE_SITE,
            destination = destination.historyKey(),
            supportId = physique?.idSupport,
            stationId = info.idAnfr,
            label = info.operateur,
            address = technique?.adresse,
            latitude = info.latitude,
            longitude = info.longitude,
            contents = if (shareOnlyElevationProfile) {
                ShareHistoryStore.CONTENT_ELEVATION_PROFILE
            } else {
                ShareHistoryStore.contentsOf(
                    (incMap && effectiveShareOrder.contains("map")) to ShareHistoryStore.CONTENT_MAP,
                    (effectiveIncElevationProfile && effectiveShareOrder.contains("elevation_profile")) to ShareHistoryStore.CONTENT_ELEVATION_PROFILE,
                    (incSupport && effectiveShareOrder.contains("support")) to ShareHistoryStore.CONTENT_SUPPORT,
                    (effectiveIncPhotos && hasSharePhotos && effectiveShareOrder.contains("photos")) to ShareHistoryStore.CONTENT_PHOTOS,
                    (incIds && effectiveShareOrder.contains("ids")) to ShareHistoryStore.CONTENT_IDS,
                    (incDates && effectiveShareOrder.contains("dates")) to ShareHistoryStore.CONTENT_DATES,
                    (incAddress && effectiveShareOrder.contains("address")) to ShareHistoryStore.CONTENT_ADDRESS,
                    (effectiveIncSpeedtest && effectiveShareOrder.contains("speedtest")) to ShareHistoryStore.CONTENT_SPEEDTEST,
                    (effectiveIncThroughput && effectiveShareOrder.contains("throughput")) to ShareHistoryStore.CONTENT_THROUGHPUT,
                    (!isNonMobileSite && AppConfig.shareSiteStatus.value && effectiveShareOrder.contains("status")) to ShareHistoryStore.CONTENT_STATUS,
                    (incFreqs && effectiveShareOrder.contains("freq")) to ShareHistoryStore.CONTENT_FREQ,
                    incHeights to ShareHistoryStore.CONTENT_HEIGHTS,
                    incQrCode to ShareHistoryStore.CONTENT_QR_CODE,
                    incConfidential to ShareHistoryStore.CONTENT_CONFIDENTIAL,
                    (incSplitImage && !isPdfDestination) to ShareHistoryStore.CONTENT_SPLIT_IMAGE
                )
            },
            darkTheme = selectedShareTheme
        )
        val elevationProfileTexts = ElevationProfileShareTexts(
            title = txtElevationProfileTitle,
            distance = txtElevationProfileDistance,
            supportHeight = txtElevationProfileSupportHeight,
            supportHeightDetail = txtElevationProfileSupportHeightDetail,
            startAltitude = txtElevationProfileStartAltitude,
            startAltitudeDetail = txtElevationProfileStartAltitudeDetail,
            siteAltitude = txtElevationProfileSiteAltitude,
            siteAltitudeDetail = txtElevationProfileSiteAltitudeDetail,
            frequency = txtElevationProfileFrequency,
            directLine = txtElevationProfileDirectLineLabel,
            fresnelZone = txtElevationProfileFresnelLabel,
            lineClear = txtElevationProfileLineClear,
            lineBlocked = txtElevationProfileLineBlocked,
            fresnelClear = txtElevationProfileFresnelClear,
            fresnelBlocked = txtElevationProfileFresnelBlocked,
            fresnelExplanation = txtElevationProfileFresnelExplanation,
            ignSource = txtElevationProfileIgnSource,
            generatedBy = txtGeneratedBy,
            unknown = txtUnknown
        )

        scope.launch {
            val elevationProfileBitmap = if (
                !isPdfDestination &&
                incElevationProfile &&
                shareOrder.contains("elevation_profile") &&
                !incConfidential
            ) {
                generationMessage = txtElevationProfileLoading
                runCatching {
                    val userLocation = withContext(Dispatchers.IO) {
                        getElevationProfileLastKnownLocation(context)
                    } ?: return@runCatching null
                    val rawElevationProfileFrequencies = technique?.detailsFrequences?.takeIf { it.isNotBlank() } ?: info.frequences
                    val frequency = extractElevationProfileFrequencies(rawElevationProfileFrequencies).firstOrNull() ?: DEFAULT_ELEVATION_PROFILE_FREQUENCY_MHZ
                    val antennaHeight = extractElevationProfileAntennaHeightsByFrequency(rawElevationProfileFrequencies)[frequency]
                    val profile = withContext(Dispatchers.IO) {
                        fetchIgnElevationProfileData(
                            fromLatitude = userLocation.latitude,
                            fromLongitude = userLocation.longitude,
                            toLatitude = info.latitude,
                            toLongitude = info.longitude,
                            includeObstacles = loadElevationProfileIncludeObstacles(context)
                        )
                    }
                    createElevationProfileShareBitmap(
                        context = context,
                        info = info,
                        profile = profile,
                        supportHeightMeters = antennaHeight ?: physique?.hauteur,
                        frequencyMHz = frequency,
                        forceDarkTheme = selectedShareTheme,
                        texts = elevationProfileTexts,
                        operatorTechnologies = technique?.technologies?.takeIf { it.isNotBlank() } ?: info.frequences
                    )
                }.getOrNull()
            } else {
                null
            }

            if (shareOnlyElevationProfile && elevationProfileBitmap == null) {
                Toast.makeText(context, txtShareElevationProfileOnlyUnavailable, Toast.LENGTH_SHORT).show()
                isGeneratingShare = false
                return@launch
            }

            val sharePhotoBitmaps = if (effectiveIncPhotos && hasSharePhotos && effectiveShareOrder.contains("photos")) {
                loadSharePhotoBitmaps(visibleSharePhotos)
            } else {
                emptyList()
            }

            generationMessage = txtShareImagePreparingInProgress
            kotlinx.coroutines.delay(300L)
            try {
                    if (shareOnlyElevationProfile && elevationProfileBitmap != null) {
                        CoroutineScope(Dispatchers.Main).launch {
                            try {
                                shareElevationProfileBitmapOnly(
                                    context = context,
                                    info = info,
                                    bitmap = elevationProfileBitmap,
                                    txtShareSiteVia = txtShareSiteVia,
                                    destination = destination,
                                    txtCopiedToClipboard = txtPhotoCopiedToClipboard
                                )
                            } finally {
                                isGeneratingShare = false
                            }
                        }
                    } else {
                        val mapBmp = if (incMap) {
                            fr.geotower.utils.MapEngineConfig.captureMapBitmap(globalMapRef, globalMapLibreRef, confidential = incConfidential)
                        } else null
                        shareFullAntennaCapture(
                            context, currentView, info,
                            physique, technique,
                            hsDataMap,
                            speedtestData,
                            distanceStr, bearingStr, selectedShareTheme,
                            txtSiteDetailsTitle, txtAddressLabel, txtNotSpecified, txtGpsLabel, txtSupportHeight, txtDistanceLabel, txtFromMyPosition, txtBearingLabel, txtGeneratedBy, txtShareSiteVia, txtimplementation, txtLastModification, txtIdentifiers, txtIdNumber, txtFrequenciesTitle, txtBandsNotSpecified, txtInService, txtTechnically, txtUnknownStatus, txtAnfrStationNumber, txtDates, txtError, txtProjectApproved, txtActivatedOn, txtDateNotSpecifiedAnfr, txtPanelHeightsTitle, txtAzimuths, txtIdSupportLabel, txtSupportDetailsTitle, txtSupportNature, txtOwner, txtExploitant, txtAntennaType,
                            mapBmp, txtInitError, sharePhotoBitmaps, txtCommunityPhotosTitle,
                            effectiveIncPhotos,
                            incMap, incSupport, incHeights, incIds, incDates, incAddress, incFreqs, effectiveIncSpeedtest, effectiveIncThroughput, incConfidential, incQrCode,
                            incSplitImage,
                            effectiveShareOrder,
                            elevationProfileBitmap = elevationProfileBitmap,
                            destination = destination,
                            txtCopiedToClipboard = txtPhotoCopiedToClipboard,
                            onComplete = { isGeneratingShare = false }
                        )
                    }
                } catch (e: Exception) {
                    AppLogger.w(TAG_SHARE_IMAGE, "Site share generation failed", e)
                    isGeneratingShare = false
                }
        }
    }

    if (showShareSheet) {
        ShareThemeSelectionSheet(
            sheetState = sheetState,
            sheetBgColor = sheetBgColor,
            title = txtShareAs,
            lightLabel = txtThemeLight,
            lightDesc = txtLightModeDesc,
            darkLabel = txtThemeDark,
            darkDesc = txtDarkModeDesc,
            useOneUi = useOneUi,
            onDismiss = { showShareSheet = false },
            onSelectTheme = { isDarkTheme ->
                safeClick {
                    selectedShareTheme = isDarkTheme
                    showShareSheet = false
                    showSelectionSheet = true
                }
            }
        )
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
                ShareContentSheetHeader(
                    title = txtImageContent,
                    onBackClick = { safeClick { showSelectionSheet = false; showShareSheet = true } }
                )

                // Une station très chargée sort trop d'images pour rester confortable à envoyer :
                // le rapport PDF, lui, est paginé et tient dans un seul fichier.
                val freqPageCount = rememberShareFrequencyPageCount(
                    info = info,
                    technique = technique,
                    incFreqs = incFreqs,
                    incSplitImage = incSplitImage,
                    incIds = incIds,
                    shareOrder = shareOrder
                )
                if (freqPageCount >= SITE_SHARE_PDF_HINT_MIN_PAGES) {
                    SharePdfSuggestionCard(
                        imageCount = freqPageCount + 1,
                        useOneUi = useOneUi,
                        onExportPdf = { safeClick { startAntennaImageExport(ShareImageDestination.Pdf) } }
                    )
                    Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                }

                val itemHeight = sizing.component(48.dp)
                val reorderState = rememberReorderableDragState(
                    items = shareOrder,
                    itemHeight = itemHeight,
                    onOrderChange = { newOrder ->
                        shareOrder = newOrder
                        prefs.edit().putString(SharePrefs.SITE_ORDER, newOrder.joinToString(",")).apply()
                    }
                )

                Column(
                    modifier = Modifier.reorderableContainer(reorderState),
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(0.dp))
                ) {
                    shareOrder.forEach { blockId ->
                        key(blockId) {
                            // Dans AntennaShareMenu -> showSelectionSheet -> shareOrder.forEach
                            val (label, checked, onChecked) = when (blockId) {
                                // ✅ ON SUPPRIME prefs.edit() : les changements restent locaux au menu
                                "map" -> Triple(stringResource(R.string.appstrings_share_map_option), incMap, { it: Boolean -> incMap = it })
                                "elevation_profile" -> Triple(stringResource(R.string.appstrings_share_elevation_profile_option), incElevationProfile, { it: Boolean -> incElevationProfile = it })
                                "support" -> Triple(stringResource(R.string.appstrings_share_support_option), incSupport, { it: Boolean -> incSupport = it })
                                "photos" -> if (hasSharePhotos) Triple(stringResource(R.string.appstrings_share_photos_option), incPhotos, { it: Boolean -> incPhotos = it }) else Triple("", false, { _: Boolean -> })
                                "ids" -> Triple(stringResource(R.string.appstrings_share_ids_option), incIds, { it: Boolean -> incIds = it })
                                "dates" -> Triple(stringResource(R.string.appstrings_share_dates_option), incDates, { it: Boolean -> incDates = it })
                                "address" -> Triple(stringResource(R.string.appstrings_share_address_option), incAddress, { it: Boolean -> incAddress = it })
                                "speedtest" -> Triple(stringResource(R.string.appstrings_share_speedtest_option), incSpeedtest, { it: Boolean -> incSpeedtest = it })
                                "throughput" -> Triple(stringResource(R.string.appstrings_share_throughput_option), incThroughput, { it: Boolean -> incThroughput = it })
                                "status" -> Triple(stringResource(R.string.appstrings_share_status_option), AppConfig.shareSiteStatus.value, { it: Boolean -> AppConfig.shareSiteStatus.value = it })
                                "freq" -> Triple(stringResource(R.string.appstrings_share_freq_option), incFreqs, { it: Boolean -> incFreqs = it })
                                else -> Triple("", false, { _: Boolean -> })
                            }

                            if (label.isNotEmpty()) {
                                ShareReorderableBlockRow(
                                    reorderState = reorderState,
                                    blockId = blockId,
                                    label = label,
                                    checked = checked,
                                    onCheckedChange = onChecked,
                                    itemHeight = itemHeight,
                                    moveContentDescription = txtMove,
                                    useOneUi = useOneUi
                                )
                            }
                        }
                    }

                    // ✅ AJOUT DU BOUTON RÉINITIALISER
                    TextButton(
                        onClick = {
                            shareOrder = SharePrefs.DEFAULT_SITE_ORDER.split(",")
                            prefs.edit().putString(SharePrefs.SITE_ORDER, shareOrder.joinToString(",")).apply()
                            incMap = true; incElevationProfile = true; incSupport = true; incPhotos = true; incIds = true; incDates = true; incAddress = true; incSpeedtest = true; incThroughput = true; incFreqs = true; incQrCode = true; incSplitImage = true
                            AppConfig.shareSiteStatus.value = true
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(sizing.component(20.dp)))
                        Spacer(Modifier.width(sizing.spacing(8.dp)))
                        Text(stringResource(R.string.appstrings_reset_to_default), style = sizing.textStyle(MaterialTheme.typography.labelLarge), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // ✅ INTERRUPTEUR : SCINDER L'IMAGE
                    if (incFreqs) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp))) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.appstrings_split_share_image), style = sizing.textStyle(MaterialTheme.typography.bodyLarge), fontWeight = FontWeight.Bold, color = if(incSplitImage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                Text(stringResource(R.string.appstrings_split_share_image_desc), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            GeoTowerSwitch(
                                checked = incSplitImage,
                                onCheckedChange = { incSplitImage = it; prefs.edit().putBoolean(SharePrefs.siteSplitImageEnabled.key, it).apply() },
                                modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                                useOneUi = useOneUi
                            )
                        }
                    }

                    // ✅ INTERRUPTEUR : QR CODE
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp))) {
                        Text(stringResource(R.string.brand_qr_code), modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyLarge))
                        GeoTowerSwitch(
                            checked = incQrCode,
                            onCheckedChange = { incQrCode = it },
                            modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                            useOneUi = useOneUi
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp))) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(txtShareConfidentialOption, style = sizing.textStyle(MaterialTheme.typography.bodyLarge), fontWeight = FontWeight.Bold, color = if(incConfidential) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            Text(txtShareConfidentialDesc, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        GeoTowerSwitch(
                            checked = incConfidential,
                            onCheckedChange = { incConfidential = it },
                            modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                            useOneUi = useOneUi
                        )
                    }
                }
            }

            ShareImageActionButtons(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = sizing.spacing(24.dp),
                        end = sizing.spacing(24.dp),
                        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + sizing.spacing(16.dp)
                    )
                    .fillMaxWidth()
                    .widthIn(max = sizing.component(420.dp)),
                enabled = !isGeneratingShare,
                txtCopyImage = txtCopyImage,
                txtGenerateImage = txtGenerateImage,
                onCopyClick = { startAntennaImageExport(ShareImageDestination.Clipboard) },
                onShareClick = { startAntennaImageExport(ShareImageDestination.Share) },
                onPdfClick = { startAntennaImageExport(ShareImageDestination.Pdf) },
                pdfContentDescription = stringResource(R.string.appstrings_radio_share_export_pdf),
                onPdfDownloadClick = { startAntennaImageExport(ShareImageDestination.PdfDownload) },
                pdfDownloadContentDescription = stringResource(R.string.appstrings_pdf_download),
                showCopyIcon = false,
                showShareIcon = false
            )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportShareMenu(
    siteId: String,
    antennas: List<LocalisationEntity>,
    physique: PhysiqueEntity?,
    techniquesMap: Map<String, TechniqueEntity>,
    hsDataMap: Map<String, fr.geotower.data.models.SiteHsEntity>, // 🚨 AJOUT
    distanceStr: String,
    bearingStr: String,
    useOneUi: Boolean,
    buttonShape: Shape,
    globalMapRef: org.osmdroid.views.MapView?,
    communityPhotos: List<CommunityPhoto> = emptyList(),
    radioMarkers: List<RadioMapMarker> = emptyList(),
    // Compteur incrémenté par l'hôte pour lancer directement l'export PDF multi-opérateurs, sans
    // ouvrir les feuilles de partage (bouton « Partager tous les opérateurs » du mode simplifié).
    pdfExportRequest: Int = 0,
    globalMapLibreRef: org.maplibre.android.maps.MapLibreMap? = null
) {
    val context = LocalContext.current
    val currentView = LocalView.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val prefs = remember(context) { context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

    val safeClick = rememberSafeClick()

    var showShareSheet by remember { mutableStateOf(false) }
    var showSelectionSheet by remember { mutableStateOf(false) }
    var selectedShareTheme by remember { mutableStateOf(false) }
    var isGeneratingShare by remember { mutableStateOf(false) }
    var generationMessage by remember { mutableStateOf("") }
    val sharePhotoScopeId = physique?.idSupport ?: siteId
    val visibleSharePhotos = remember(communityPhotos, antennas, sharePhotoScopeId, showShareSheet) {
        visibleCommunityPhotosForShare(
            photos = communityPhotos,
            prefs = prefs,
            operatorNames = antennas.map { it.operateur },
            favoriteScopeId = sharePhotoScopeId
        )
    }
    val hasSharePhotos = visibleSharePhotos.isNotEmpty()

    var incMap by remember { mutableStateOf(SharePrefs.supportMapEnabled.read(prefs)) }
    var incSupport by remember { mutableStateOf(SharePrefs.supportDetailsEnabled.read(prefs)) }
    var incPhotos by remember { mutableStateOf(SharePrefs.supportPhotosEnabled.read(prefs)) }
    var incOperators by remember { mutableStateOf(SharePrefs.supportOperatorsEnabled.read(prefs)) }
    var incConfidential by remember { mutableStateOf(SharePrefs.supportConfidentialEnabled.read(prefs)) }
    val hasRadioEntries = radioMarkers.isNotEmpty()
    var incQrCode by remember { mutableStateOf(SharePrefs.supportQrEnabled.read(prefs)) } // ✅ NOUVELLE VARIABLE
    var incRadioEntries by remember(hasRadioEntries) { mutableStateOf(hasRadioEntries) }
    var shareOrder by remember(hasRadioEntries) {
        mutableStateOf(normalizeSupportShareOrder(SharePrefs.supportOrder(prefs), hasRadioEntries))
    }

    // Le PDF détaille chaque station : il reprend donc les préférences du rapport de site pour le
    // meilleur speedtest et le débit théorique, sous réserve des flags distants correspondants.
    val featureFlags by RemoteFeatureFlags.config
    val incReportSpeedtest = AppConfig.siteShowSpeedtest.value &&
        !AppConfig.blockCommunityAndUpdates() &&
        SharePrefs.siteSpeedtestEnabled.read(prefs) &&
        featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SITE_SPEEDTESTS) &&
        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SITE_SPEEDTESTS) &&
        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIGNALQUEST_SPEEDTESTS)
    val incReportThroughput = SharePrefs.siteThroughputEnabled.read(prefs) &&
        featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.THROUGHPUT_CALCULATOR) &&
        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SITE_THROUGHPUT_CALCULATOR)

    // ✅ FORCE LE RECHARGEMENT À CHAQUE OUVERTURE
    LaunchedEffect(showShareSheet) {
        if (showShareSheet) {
            incMap = SharePrefs.supportMapEnabled.read(prefs)
            incSupport = SharePrefs.supportDetailsEnabled.read(prefs)
            incPhotos = SharePrefs.supportPhotosEnabled.read(prefs)
            incOperators = SharePrefs.supportOperatorsEnabled.read(prefs)
            incConfidential = SharePrefs.supportConfidentialEnabled.read(prefs)
            incQrCode = SharePrefs.supportQrEnabled.read(prefs) // ✅ RECHARGEMENT
            incRadioEntries = hasRadioEntries
            shareOrder = normalizeSupportShareOrder(SharePrefs.supportOrder(prefs), hasRadioEntries)
        }
    }

    val txtSupportDetailTitle = stringResource(R.string.appstrings_support_detail_title)
    val txtAddressLabel = stringResource(R.string.appstrings_address_label)
    val txtNotSpecified = stringResource(R.string.appstrings_not_specified)
    val txtGpsLabel = stringResource(R.string.appstrings_gps_label)
    val txtSupportHeight = stringResource(R.string.appstrings_support_height)
    val txtDistanceLabel = stringResource(R.string.appstrings_distance_label)
    val txtFromMyPosition = stringResource(R.string.appstrings_from_my_position)
    val txtBearingLabel = stringResource(R.string.appstrings_bearing_label)
    val txtOperatorsTitle = stringResource(R.string.appstrings_operators_title)
    val txtCommunityPhotosTitle = stringResource(R.string.appstrings_share_photos_option)
    val txtGeneratedBy = stringResource(R.string.appstrings_generated_by)
    val txtShareSiteVia = stringResource(R.string.appstrings_share_site_via)
    val txtThemeLight = stringResource(R.string.appstrings_theme_light)
    val txtLightModeDesc = stringResource(R.string.appstrings_light_mode_desc)
    val txtThemeDark = stringResource(R.string.appstrings_theme_dark)
    val txtDarkModeDesc = stringResource(R.string.appstrings_dark_mode_desc)
    val txtIdNumber = stringResource(R.string.appstrings_id_number)
    val txtSupportNature = stringResource(R.string.appstrings_support_nature)
    val txtOwner = stringResource(R.string.appstrings_owner) // ✅ AJOUT DE LA TRADUCTION
    val txtShareSite = stringResource(R.string.appstrings_share_site)
    val txtShareAs = stringResource(R.string.appstrings_share_as)
    val txtImageContent = stringResource(R.string.appstrings_image_content)
    val txtShareConfidentialOption = stringResource(R.string.appstrings_share_confidential_option)
    val txtShareConfidentialDesc = stringResource(R.string.appstrings_share_confidential_desc)
    val txtGenerateImage = stringResource(R.string.appstrings_share_action_share)
    val txtCopyImage = stringResource(R.string.appstrings_copy)
    val txtShareImagePreparingInProgress = stringResource(R.string.appstrings_share_image_preparing_in_progress)
    val txtPhotoCopiedToClipboard = stringResource(R.string.appstrings_photo_copied_to_clipboard)
    val txtMove = stringResource(R.string.appstrings_move)
    val txtInitError = stringResource(R.string.appstrings_init_error)
    val txtRadioEntriesTitle = stringResource(R.string.appstrings_radio_share_block_support_entries)
    // Identifie le support dans la notification de génération.
    val supportReportLabel = physique?.idSupport?.takeIf { it.isNotBlank() } ?: siteId

    Button(
        onClick = { safeClick { showShareSheet = true } },
        modifier = Modifier.fillMaxWidth().height(sizing.component(56.dp)),
        shape = buttonShape,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(sizing.component(24.dp)))
            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
            Text(txtShareSite, style = sizing.textStyle(MaterialTheme.typography.labelLarge), fontWeight = FontWeight.Bold)
        }
    }

    if (isGeneratingShare) {
        ShareGenerationDialog(generationMessage.ifBlank { txtShareImagePreparingInProgress })
    }

    if (showShareSheet && antennas.isNotEmpty()) {
        ShareThemeSelectionSheet(
            sheetState = sheetState,
            sheetBgColor = sheetBgColor,
            title = txtShareAs,
            lightLabel = txtThemeLight,
            lightDesc = txtLightModeDesc,
            darkLabel = txtThemeDark,
            darkDesc = txtDarkModeDesc,
            useOneUi = useOneUi,
            onDismiss = { showShareSheet = false },
            onSelectTheme = { isDarkTheme ->
                safeClick {
                    selectedShareTheme = isDarkTheme
                    showShareSheet = false
                    showSelectionSheet = true
                }
            }
        )
    }

    // Hors de la feuille de sélection : l'export PDF multi-opérateurs est aussi déclenché depuis la
    // liste des opérateurs (mode simplifié), sans passer par le choix du thème — le PDF n'en a pas.
    fun recordSupportShare(destination: ShareImageDestination) {
        val anchor = antennas.firstOrNull() ?: return
        ShareHistoryStore.record(
            context = context,
            kind = ShareHistoryStore.KIND_MOBILE_SUPPORT,
            destination = destination.historyKey(),
            supportId = siteId,
            label = antennas.mapNotNull { it.operateur?.takeIf { name -> name.isNotBlank() } }
                .distinct()
                .joinToString(", "),
            address = techniquesMap[anchor.idAnfr]?.adresse,
            latitude = anchor.latitude,
            longitude = anchor.longitude,
            itemCount = antennas.size,
            contents = ShareHistoryStore.contentsOf(
                (incMap && shareOrder.contains("map")) to ShareHistoryStore.CONTENT_MAP,
                (incSupport && shareOrder.contains("support")) to ShareHistoryStore.CONTENT_SUPPORT,
                (incPhotos && hasSharePhotos && shareOrder.contains("photos")) to ShareHistoryStore.CONTENT_PHOTOS,
                (incOperators && shareOrder.contains("operators")) to ShareHistoryStore.CONTENT_OPERATORS,
                (incRadioEntries && hasRadioEntries && shareOrder.contains(SUPPORT_SHARE_RADIO_ENTRIES)) to ShareHistoryStore.CONTENT_RADIO_ENTRIES,
                // Le speedtest n'existe que dans le rapport PDF, pas dans l'image.
                (incReportSpeedtest && destination.isPdfExport()) to ShareHistoryStore.CONTENT_SPEEDTEST,
                incQrCode to ShareHistoryStore.CONTENT_QR_CODE,
                incConfidential to ShareHistoryStore.CONTENT_CONFIDENTIAL
            ),
            darkTheme = selectedShareTheme
        )
    }

    fun startSupportPdfExport(destination: ShareImageDestination) {
        if (antennas.isEmpty()) return
        if (isGeneratingShare) return
        isGeneratingShare = true
        generationMessage = txtShareImagePreparingInProgress
        showSelectionSheet = false
        recordSupportShare(destination)
        // La collecte des speedtests précède le rendu : on signale la génération dès maintenant.
        PdfReportNotifier.showPreparing(context, supportReportLabel)
        // Pas de recadrage avant la capture : le rapport reprend la mini-carte telle qu'elle est
        // affichée. Forcer un centrage sur le support au zoom 17.5 chassait le repère de position
        // hors du cadre en mode « ma position → antenne », et laissait la carte de la fiche zoomée
        // après coup. Le partage d'une fiche d'antenne ne recadre pas non plus.
        scope.launch {
            val sharePhotoBitmaps = if (incPhotos && hasSharePhotos && shareOrder.contains("photos")) {
                loadSharePhotoBitmaps(visibleSharePhotos)
            } else {
                emptyList()
            }
            // Une page de rapport = une station : on va chercher le meilleur speedtest de
            // chacune. Sur réseau lent, le PDF part sans les speedtests plutôt que d'attendre.
            val speedtestByStation = if (incReportSpeedtest) {
                withTimeoutOrNull(REPORT_SPEEDTEST_TIMEOUT_MS) {
                    loadBestSpeedtestsForReport(
                        context = context,
                        antennas = antennas,
                        prefs = prefs,
                        supportId = physique?.idSupport
                    )
                } ?: emptyMap()
            } else {
                emptyMap()
            }
            kotlinx.coroutines.delay(250L)
            try {
                val mapBmp = if (incMap) {
                    fr.geotower.utils.MapEngineConfig.captureMapBitmap(globalMapRef, globalMapLibreRef, confidential = incConfidential)
                } else null
                shareSupportMultiOperatorPdf(
                        context = context,
                        currentView = currentView,
                        siteId = siteId,
                        antennas = antennas,
                        physique = physique,
                        techniquesMap = techniquesMap,
                        hsDataMap = hsDataMap,
                        distanceStr = distanceStr,
                        mapBitmap = mapBmp,
                        incMap = incMap,
                        incConfidential = incConfidential,
                        incQrCode = incQrCode,
                        chooserTitle = txtShareSiteVia,
                        txtInitError = txtInitError,
                        bearingStr = bearingStr,
                        photoBitmaps = sharePhotoBitmaps,
                        txtCommunityPhotosTitle = txtCommunityPhotosTitle,
                        incSupport = incSupport,
                        incPhotos = incPhotos,
                        speedtestByStation = speedtestByStation,
                        incSpeedtest = incReportSpeedtest,
                        incThroughput = incReportThroughput,
                        destination = destination,
                        onComplete = { isGeneratingShare = false }
                    )
                } catch (e: Exception) {
                    AppLogger.w(TAG_SHARE_IMAGE, "Support PDF generation failed", e)
                    PdfReportNotifier.cancelProgress(context)
                    isGeneratingShare = false
                }
        }
    }

    // Demande venue de la liste des opérateurs : le compteur change, on lance l'export.
    // La valeur déjà traitée est mémorisée — sinon un simple retour en composition de ce menu
    // (réordonnancement des blocs, par exemple) relancerait un export que personne n'a demandé.
    var lastHandledPdfRequest by remember { mutableIntStateOf(pdfExportRequest) }
    LaunchedEffect(pdfExportRequest) {
        if (pdfExportRequest > 0 && pdfExportRequest != lastHandledPdfRequest) {
            lastHandledPdfRequest = pdfExportRequest
            startSupportPdfExport(ShareImageDestination.Pdf)
        }
    }

    if (showSelectionSheet && antennas.isNotEmpty()) {
        val mainInfo = antennas.first()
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
                ShareContentSheetHeader(
                    title = txtImageContent,
                    onBackClick = { safeClick { showSelectionSheet = false; showShareSheet = true } }
                )

                val itemHeight = sizing.component(48.dp)
                val reorderState = rememberReorderableDragState(
                    items = shareOrder,
                    itemHeight = itemHeight,
                    onOrderChange = { newOrder ->
                        val normalizedOrder = normalizeSupportShareOrder(newOrder, hasRadioEntries)
                        shareOrder = normalizedOrder
                        persistSupportShareOrder(prefs, normalizedOrder)
                    }
                )

                Column(
                    modifier = Modifier.reorderableContainer(reorderState),
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(0.dp))
                ) {
                    shareOrder.forEach { blockId ->
                        key(blockId) {
                            // Dans SupportShareMenu -> showSelectionSheet -> shareOrder.forEach
                            val (label, checked, onChecked) = when (blockId) {
                                "map" -> Triple(stringResource(R.string.appstrings_share_map_option), incMap, { it: Boolean -> incMap = it })
                                "support" -> Triple(stringResource(R.string.appstrings_share_support_option), incSupport, { it: Boolean -> incSupport = it })
                                "photos" -> if (hasSharePhotos) Triple(stringResource(R.string.appstrings_share_photos_option), incPhotos, { it: Boolean -> incPhotos = it }) else Triple("", false, { _: Boolean -> })
                                "operators" -> Triple(stringResource(R.string.appstrings_operators_title), incOperators, { it: Boolean -> incOperators = it })
                                SUPPORT_SHARE_RADIO_ENTRIES -> Triple(txtRadioEntriesTitle, incRadioEntries, { it: Boolean -> incRadioEntries = it })
                                else -> Triple("", false, { _: Boolean -> })
                            }

                            if (label.isNotEmpty()) {
                                ShareReorderableBlockRow(
                                    reorderState = reorderState,
                                    blockId = blockId,
                                    label = label,
                                    checked = checked,
                                    onCheckedChange = onChecked,
                                    itemHeight = itemHeight,
                                    moveContentDescription = txtMove,
                                    useOneUi = useOneUi
                                )
                            }
                        }
                    }

                    // ✅ AJOUT DU BOUTON RÉINITIALISER
                    TextButton(
                        onClick = {
                            val normalizedOrder = normalizeSupportShareOrder(listOf("map", "support", "photos", "operators"), hasRadioEntries)
                            shareOrder = normalizedOrder
                            persistSupportShareOrder(prefs, normalizedOrder)
                            incMap = true; incSupport = true; incPhotos = true; incOperators = true; incRadioEntries = hasRadioEntries; incQrCode = true
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(sizing.component(20.dp)))
                        Spacer(Modifier.width(sizing.spacing(8.dp)))
                        Text(stringResource(R.string.appstrings_reset_to_default), style = sizing.textStyle(MaterialTheme.typography.labelLarge), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // ✅ NOUVEAU BOUTON : INTERRUPTEUR QR CODE
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp))) {
                        Text(stringResource(R.string.brand_qr_code), modifier = Modifier.weight(1f), style = sizing.textStyle(MaterialTheme.typography.bodyLarge))
                        GeoTowerSwitch(
                            checked = incQrCode,
                            onCheckedChange = { incQrCode = it },
                            modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                            useOneUi = useOneUi
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(4.dp))) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(txtShareConfidentialOption, style = sizing.textStyle(MaterialTheme.typography.bodyLarge), fontWeight = FontWeight.Bold, color = if(incConfidential) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            Text(txtShareConfidentialDesc, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        GeoTowerSwitch(
                            checked = incConfidential,
                            onCheckedChange = { incConfidential = it },
                            modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                            useOneUi = useOneUi
                        )
                    }
                }
            }

            // L'historique retient l'identifiant de route du support (celui qui a ouvert la page),
            // pas `physique.idSupport` : c'est lui qui permet de rouvrir la fiche à l'identique.
            fun startSupportImageExport(destination: ShareImageDestination) {
                if (isGeneratingShare) return
                isGeneratingShare = true
                generationMessage = txtShareImagePreparingInProgress
                showSelectionSheet = false
                recordSupportShare(destination)
                // Même règle que l'export PDF ci-dessus : on capture le cadrage affiché, sans quoi
                // le repère de position disparaîtrait de l'image alors qu'il est visible à l'écran.
                scope.launch {
                    val sharePhotoBitmaps = if (incPhotos && hasSharePhotos && shareOrder.contains("photos")) {
                        loadSharePhotoBitmaps(visibleSharePhotos)
                    } else {
                        emptyList()
                    }
                    kotlinx.coroutines.delay(250L)
                    try {
                        val mapBmp = if (incMap) {
                            fr.geotower.utils.MapEngineConfig.captureMapBitmap(globalMapRef, globalMapLibreRef, confidential = incConfidential)
                        } else null
                        shareFullSiteCapture(
                                context, currentView, siteId, antennas.first(), antennas,
                                physique, techniquesMap,
                                hsDataMap,
                                distanceStr, bearingStr, selectedShareTheme,
                                txtSupportDetailTitle, txtAddressLabel, txtNotSpecified, txtGpsLabel, txtSupportHeight, txtDistanceLabel, txtFromMyPosition, txtBearingLabel, txtOperatorsTitle, txtGeneratedBy, txtShareSiteVia, txtIdNumber,
                                txtInitError, txtSupportNature, txtOwner, mapBmp,
                                sharePhotoBitmaps, txtCommunityPhotosTitle,
                                incMap, incSupport, incPhotos, incOperators, incConfidential, incQrCode, shareOrder,
                                radioMarkers = radioMarkers,
                                incRadioEntries = incRadioEntries,
                                destination = destination,
                                txtCopiedToClipboard = txtPhotoCopiedToClipboard,
                                onComplete = { isGeneratingShare = false }
                            )
                        } catch (e: Exception) {
                            AppLogger.w(TAG_SHARE_IMAGE, "Support share generation failed", e)
                            isGeneratingShare = false
                        }
                }
            }

            ShareImageActionButtons(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = sizing.spacing(24.dp),
                        end = sizing.spacing(24.dp),
                        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + sizing.spacing(16.dp)
                    )
                    .fillMaxWidth()
                    .widthIn(max = sizing.component(420.dp)),
                enabled = !isGeneratingShare,
                txtCopyImage = txtCopyImage,
                txtGenerateImage = txtGenerateImage,
                onCopyClick = { startSupportImageExport(ShareImageDestination.Clipboard) },
                onShareClick = { startSupportImageExport(ShareImageDestination.Share) },
                onPdfClick = { startSupportPdfExport(ShareImageDestination.Pdf) },
                pdfContentDescription = stringResource(R.string.appstrings_radio_share_export_pdf),
                onPdfDownloadClick = { startSupportPdfExport(ShareImageDestination.PdfDownload) },
                pdfDownloadContentDescription = stringResource(R.string.appstrings_pdf_download),
                showCopyIcon = false,
                showShareIcon = false
            )
            }
        }
    }

}

// ✅ NOUVEAU : Fonction pour générer le QR Code
fun generateQrCodeBitmap(text: String, size: Int): Bitmap? {
    return try {
        val hints = java.util.EnumMap<com.google.zxing.EncodeHintType, Any>(com.google.zxing.EncodeHintType::class.java)
        hints[com.google.zxing.EncodeHintType.MARGIN] = 2
        val bitMatrix = com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, size, size, hints)
        val width = bitMatrix.width
        val height = bitMatrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (bitMatrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        bitmap
    } catch (e: Exception) {
        AppLogger.w(TAG_SHARE_IMAGE, "QR code generation failed", e)
        null
    }
}

/**
 * Compact share entry point for the throughput calculator page: a share icon that opens a small
 * sheet (light/dark choice + copy/share), then renders the throughput estimate block to a PNG.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThroughputShareMenu(
    info: LocalisationEntity,
    physique: PhysiqueEntity?,
    technique: TechniqueEntity?,
    useOneUi: Boolean,
    coneMapView: org.osmdroid.views.MapView? = null,
    coneMapLibreView: org.maplibre.android.maps.MapLibreMap? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentView = LocalView.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val prefs = remember(context) { context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE) }
    val safeClick = rememberSafeClick()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shareCaptureScope = rememberCoroutineScope()
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

    var showSheet by remember { mutableStateOf(false) }
    var selectedShareTheme by remember { mutableStateOf(isDark) }
    var isGeneratingShare by remember { mutableStateOf(false) }

    val txtShareAs = stringResource(R.string.appstrings_share_as)
    val txtThemeLight = stringResource(R.string.appstrings_theme_light)
    val txtLightModeDesc = stringResource(R.string.appstrings_light_mode_desc)
    val txtThemeDark = stringResource(R.string.appstrings_theme_dark)
    val txtDarkModeDesc = stringResource(R.string.appstrings_dark_mode_desc)
    val txtShareSiteVia = stringResource(R.string.appstrings_share_site_via)
    val txtGeneratedBy = stringResource(R.string.appstrings_generated_by)
    val txtInitError = stringResource(R.string.appstrings_init_error)
    val txtPreparing = stringResource(R.string.appstrings_share_image_preparing_in_progress)
    val txtCopyImage = stringResource(R.string.appstrings_copy)
    val txtGenerateImage = stringResource(R.string.appstrings_share_action_share)
    val txtCopiedToClipboard = stringResource(R.string.appstrings_photo_copied_to_clipboard)
    val txtTitle = stringResource(R.string.appstrings_throughput_calculator_title)

    IconButton(onClick = { safeClick { showSheet = true } }, modifier = modifier) {
        Icon(Icons.Default.Share, contentDescription = txtGenerateImage, tint = MaterialTheme.colorScheme.onSurface)
    }

    if (isGeneratingShare) {
        ShareGenerationDialog(txtPreparing)
    }

    if (showSheet) {
        fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = { showSheet = false }, sheetState = sheetState, containerColor = sheetBgColor) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = sizing.spacing(24.dp),
                        end = sizing.spacing(24.dp),
                        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + sizing.spacing(24.dp)
                    )
            ) {
                Text(
                    text = txtShareAs,
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = sizing.spacing(20.dp))
                )
                ThemeOptionItem(
                    iconVector = Icons.Outlined.LightMode,
                    label = txtThemeLight,
                    subLabel = txtLightModeDesc,
                    trailingIcon = if (!selectedShareTheme) Icons.Default.Check else null,
                    useOneUi = useOneUi
                ) { safeClick { selectedShareTheme = false } }
                Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                ThemeOptionItem(
                    iconVector = Icons.Outlined.DarkMode,
                    label = txtThemeDark,
                    subLabel = txtDarkModeDesc,
                    trailingIcon = if (selectedShareTheme) Icons.Default.Check else null,
                    useOneUi = useOneUi
                ) { safeClick { selectedShareTheme = true } }

                Spacer(modifier = Modifier.height(sizing.spacing(20.dp)))

                fun startThroughputExport(destination: ShareImageDestination) {
                    if (isGeneratingShare) return
                    isGeneratingShare = true
                    showSheet = false
                    // Le débit théorique vise bien une station : même sorte que la fiche site, et
                    // c'est le contenu qui distingue les deux dans l'historique.
                    ShareHistoryStore.record(
                        context = context,
                        kind = ShareHistoryStore.KIND_MOBILE_SITE,
                        destination = destination.historyKey(),
                        supportId = physique?.idSupport,
                        stationId = info.idAnfr,
                        label = info.operateur,
                        address = technique?.adresse,
                        latitude = info.latitude,
                        longitude = info.longitude,
                        contents = ShareHistoryStore.CONTENT_THROUGHPUT,
                        darkTheme = selectedShareTheme
                    )
                    shareCaptureScope.launch {
                        kotlinx.coroutines.delay(250L)
                        val preCapturedConeMap = fr.geotower.utils.MapEngineConfig.captureMapBitmap(
                            coneMapView,
                            coneMapLibreView
                        )
                        shareThroughputCapture(
                            context = context,
                            currentView = currentView,
                            info = info,
                            physique = physique,
                            technique = technique,
                            prefs = prefs,
                            forceDarkTheme = selectedShareTheme,
                            txtTitle = txtTitle,
                            txtGeneratedBy = txtGeneratedBy,
                            txtShareSiteVia = txtShareSiteVia,
                            txtInitError = txtInitError,
                            mapView = coneMapView,
                            preCapturedMapBitmap = preCapturedConeMap,
                            destination = destination,
                            txtCopiedToClipboard = txtCopiedToClipboard,
                            onComplete = { isGeneratingShare = false }
                        )
                    }
                }

                ShareImageActionButtons(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth()
                        .widthIn(max = sizing.component(420.dp)),
                    enabled = !isGeneratingShare,
                    txtCopyImage = txtCopyImage,
                    txtGenerateImage = txtGenerateImage,
                    onCopyClick = { startThroughputExport(ShareImageDestination.Clipboard) },
                    onShareClick = { startThroughputExport(ShareImageDestination.Share) }
                )
            }
        }
    }
}

fun shareThroughputCapture(
    context: Context,
    currentView: View,
    info: LocalisationEntity,
    physique: PhysiqueEntity?,
    technique: TechniqueEntity?,
    prefs: android.content.SharedPreferences,
    forceDarkTheme: Boolean,
    txtTitle: String,
    txtGeneratedBy: String,
    txtShareSiteVia: String,
    txtInitError: String,
    mapView: org.osmdroid.views.MapView? = null,
    preCapturedMapBitmap: Bitmap? = null,
    destination: ShareImageDestination = ShareImageDestination.Share,
    txtCopiedToClipboard: String = "",
    onComplete: (() -> Unit)? = null
) {
    try {
        val deepLink = "geotower://throughput/${Uri.encode(info.idAnfr)}?cfg=${Uri.encode(encodeThroughputShareConfig(prefs))}"
        val coneMapBitmap = preCapturedMapBitmap ?: captureShareMapBitmap(mapView)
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
                                    .width(400.dp)
                                    .wrapContentHeight()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                            Text(text = txtTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            ThroughputShareContent(
                                site = info,
                                physique = physique,
                                technique = technique,
                                prefs = prefs,
                                cardBgColor = MaterialTheme.colorScheme.surfaceVariant,
                                blockShape = RoundedCornerShape(12.dp),
                                coneMapBitmap = coneMapBitmap
                            )
                            val qrBitmap = remember(deepLink) { generateQrCodeBitmap(deepLink, 220) }
                            if (qrBitmap != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = stringResource(R.string.brand_qr_code), modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)))
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(horizontalAlignment = Alignment.Start) {
                                        Text(text = stringResource(R.string.appstrings_scan_to_open), fontSize = 11.sp, color = Color.Gray)
                                        Text(text = stringResource(R.string.appstrings_geo_tower_app), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            Text(text = txtGeneratedBy, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.align(Alignment.CenterHorizontally))
                            }
                        }
                    }
                }
            }
        }

        val rootView = currentView.rootView as? ViewGroup ?: run {
            onComplete?.invoke()
            return
        }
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
                val safeId = info.idAnfr.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val file = File(cachePath, "Geotower_throughput_$safeId.png")
                CoroutineScope(Dispatchers.Main).launch {
                    try {
                        withContext(Dispatchers.IO) {
                            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        }

                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        shareOrCopyImageUris(
                            context = context,
                            uris = listOf(uri),
                            label = "Capture",
                            chooserTitle = txtShareSiteVia,
                            destination = destination,
                            copiedMessage = txtCopiedToClipboard
                        )
                        onComplete?.invoke()
                    } catch (e: Exception) {
                        AppLogger.w(TAG_SHARE_IMAGE, "Throughput share capture failed", e)
                        Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                        onComplete?.invoke()
                    } finally {
                        if (!bitmap.isRecycled) bitmap.recycle()
                    }
                }
            } catch (e: Exception) {
                AppLogger.w(TAG_SHARE_IMAGE, "Throughput share capture failed", e)
                Toast.makeText(context, txtInitError, Toast.LENGTH_SHORT).show()
                if (composeView.parent != null) rootView.removeView(composeView)
                onComplete?.invoke()
            }
        }
    } catch (e: Exception) {
        AppLogger.w(TAG_SHARE_IMAGE, "Throughput share initialization failed", e)
        onComplete?.invoke()
    }
}
