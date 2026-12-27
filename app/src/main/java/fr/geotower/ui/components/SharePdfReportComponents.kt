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


/** Invite à l'export PDF quand le partage en images d'une station en produirait trop. */
@Composable
internal fun SharePdfSuggestionCard(
    imageCount: Int,
    useOneUi: Boolean,
    onExportPdf: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val shape = if (useOneUi) {
        RoundedCornerShape(sizing.component(22.dp))
    } else {
        RoundedCornerShape(sizing.component(12.dp))
    }
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(sizing.component(20.dp))
                )
                Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                Text(
                    stringResource(R.string.appstrings_share_many_bands_pdf_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(sizing.spacing(6.dp)))
            Text(
                stringResource(R.string.appstrings_share_many_bands_pdf_desc, imageCount),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onExportPdf, modifier = Modifier.align(Alignment.End)) {
                Text(
                    stringResource(R.string.appstrings_radio_share_export_pdf),
                    style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
internal fun GeoTowerPdfAntennaReportContent(
    context: Context,
    info: LocalisationEntity,
    physique: PhysiqueEntity?,
    technique: TechniqueEntity?,
    hsDataMap: Map<String, fr.geotower.data.models.SiteHsEntity>,
    speedtestData: fr.geotower.data.api.SqSpeedtestData?,
    distanceStr: String,
    txtAddressLabel: String,
    txtNotSpecified: String,
    txtGpsLabel: String,
    txtSupportHeight: String,
    txtDistanceLabel: String,
    txtFromMyPosition: String,
    txtGeneratedBy: String,
    txtimplementation: String,
    txtLastModification: String,
    txtIdentifiers: String,
    txtIdNumber: String,
    txtAnfrStationNumber: String,
    txtDates: String,
    txtIdSupportLabel: String,
    txtSupportDetailsTitle: String,
    txtSupportNature: String,
    txtOwner: String,
    txtExploitant: String,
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
    tables: PdfReportTables,
    tableSlice: PdfReportTableSlice,
    pageLabel: String = "",
    bearingStr: String = "",
    txtBearingLabel: String = ""
) {
    val cardBgColor = Color(0xFFF4F0FA)
    val accentColor = Color(0xFF0EA2D7)
    val textMutedColor = Color(0xFF4F4A5A)
    val blockShape = RoundedCornerShape(12.dp)
    val includedBlocks = remember(shareOrder) { shareOrder.toSet() }
    val rawTechs = technique?.technologies?.takeIf { it.isNotBlank() } ?: info.frequences
    val techSummary = formatTechnologies(rawTechs, stringResource(R.string.appstrings_unknown))
    val qrUri = "geotower://site/${android.net.Uri.encode(info.idAnfr)}"
    val qrBitmap = remember(qrUri) { generateQrCodeBitmap(qrUri, 128) }

    fun hasBlock(block: String): Boolean = includedBlocks.contains(block)

    Column(
        modifier = Modifier
            .width(PDF_PAGE_WIDTH_DP.dp)
            .height(PDF_PAGE_HEIGHT_DP.dp)
            .background(Color.White)
            .padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        GeoTowerPdfHeader(
            info = info,
            techSummary = techSummary,
            accentColor = accentColor,
            cardBgColor = cardBgColor,
            pageLabel = pageLabel
        )

        // Page de suite : plus de colonne de gauche, les tableaux occupent toute la largeur.
        if (tableSlice.isContinuation) {
            GeoTowerPdfFrequenciesCard(
                tables = tables,
                slice = tableSlice,
                cardBgColor = cardBgColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            GeoTowerPdfFooter(
                qrBitmap = if (incQrCode) qrBitmap else null,
                txtGeneratedBy = txtGeneratedBy
            )
            return@Column
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.76f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (incMap && hasBlock("map") && mapBitmap != null) {
                    Image(
                        bitmap = mapBitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp)
                            .clip(blockShape),
                        contentScale = ContentScale.Crop
                    )
                }

                if (incSupport && hasBlock("support")) {
                    GeoTowerPdfCard(
                        title = txtSupportDetailsTitle,
                        icon = Icons.Default.Info,
                        cardBgColor = cardBgColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val isCanadaSite = info.idAnfr.startsWith("CA-", ignoreCase = true)
                        val nature = physique?.natureSupport?.takeIf { it.isNotBlank() } ?: txtNotSpecified
                        val supportHeight = physique?.hauteur?.let { formatSharePanelHeightMeters(it) } ?: txtNotSpecified
                        GeoTowerPdfInfoLine(txtSupportNature, nature, textMutedColor)
                        GeoTowerPdfInfoLine(txtSupportHeight, supportHeight, textMutedColor)
                        if (!isCanadaSite) {
                            val proprietaire = physique?.proprietaire?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.appstrings_unknown)
                            val exploitant = physique?.exploitant?.takeIf { it.isNotBlank() } ?: txtNotSpecified
                            GeoTowerPdfInfoLine(txtOwner, proprietaire, textMutedColor)
                            GeoTowerPdfInfoLine(txtExploitant, exploitant, textMutedColor)
                        } else {
                            physique?.exploitant?.takeIf { it.isNotBlank() }?.let { exploitant ->
                                GeoTowerPdfInfoLine(txtExploitant, exploitant, textMutedColor)
                            }
                        }
                    }
                }

                if (incIds && hasBlock("ids")) {
                    val isCanadaSite = info.idAnfr.startsWith("CA-", ignoreCase = true)
                    GeoTowerPdfCard(
                        title = txtIdentifiers,
                        icon = Icons.Default.Tag,
                        cardBgColor = cardBgColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isCanadaSite) {
                            GeoTowerPdfInfoLine(stringResource(R.string.appstrings_ca_ised_station_number_label), info.idAnfr, textMutedColor)
                        } else {
                            val idSupportValue = physique?.idSupport?.takeIf { it.isNotBlank() } ?: txtNotSpecified
                            val arcepNidtValue = info.arcepNidt?.takeIf { it.isNotBlank() } ?: txtNotSpecified
                            GeoTowerPdfInfoLine(txtIdSupportLabel, idSupportValue, textMutedColor)
                            GeoTowerPdfInfoLine(txtAnfrStationNumber, info.idAnfr, textMutedColor)
                            GeoTowerPdfInfoLine(stringResource(arcepIdentifierLabelResId(info.operateur)), arcepNidtValue, textMutedColor)
                        }
                    }
                }

                if (incDates && hasBlock("dates")) {
                    val isCanadaSite = info.idAnfr.startsWith("CA-", ignoreCase = true)
                    GeoTowerPdfCard(
                        title = txtDates,
                        icon = Icons.Default.DateRange,
                        cardBgColor = cardBgColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val dateImpStr = technique?.dateImplantation?.takeIf { it.isNotBlank() }
                            ?.let { formatDateToFrench(it) }
                        val dateSerStr = technique?.dateService?.takeIf { it.isNotBlank() }
                            ?.let { formatDateToFrench(it) }
                        val dateModStr = technique?.dateModif?.takeIf { it.isNotBlank() }
                            ?.let { formatDateToFrench(it) } ?: "-"
                        if (!isCanadaSite || dateImpStr != null) {
                            GeoTowerPdfInfoLine(txtimplementation, dateImpStr ?: "-", textMutedColor)
                        }
                        GeoTowerPdfInfoLine(txtLastModification, dateModStr, textMutedColor)
                        if (!isCanadaSite || dateSerStr != null) {
                            GeoTowerPdfInfoLine(stringResource(R.string.appstrings_activated_on), dateSerStr ?: "-", textMutedColor)
                        }
                    }
                }

                if (incAddress && hasBlock("address")) {
                    GeoTowerPdfCard(
                        title = txtAddressLabel.shareLabelText(),
                        icon = Icons.Default.Place,
                        cardBgColor = cardBgColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val fullAddress = technique?.adresse?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.appstrings_not_specified)
                        GeoTowerPdfInfoLine(txtAddressLabel, fullAddress, textMutedColor)
                        if (incConfidential) {
                            GeoTowerPdfInfoLine(
                                txtGpsLabel,
                                stringResource(R.string.appstrings_distance_hidden),
                                textMutedColor
                            )
                        } else {
                            GeoTowerPdfInfoLine(
                                txtGpsLabel,
                                String.format(Locale.US, "%.5f, %.5f", info.latitude, info.longitude),
                                textMutedColor
                            )
                            distanceStr.takeIf { it.isNotBlank() }?.let { distance ->
                                GeoTowerPdfInfoLine(
                                    txtDistanceLabel,
                                    "$distance $txtFromMyPosition",
                                    textMutedColor
                                )
                            }
                            bearingStr.takeIf { it.isNotBlank() && txtBearingLabel.isNotBlank() }?.let { bearing ->
                                GeoTowerPdfInfoLine(txtBearingLabel, bearing, textMutedColor)
                            }
                        }
                    }
                }

                if (incPhotos && hasBlock("photos") && photoBitmaps.isNotEmpty()) {
                    GeoTowerPdfPhotosCard(
                        photoBitmaps = photoBitmaps,
                        title = txtCommunityPhotosTitle,
                        cardBgColor = cardBgColor
                    )
                }

                if (incSpeedtest && hasBlock("speedtest") && speedtestData != null) {
                    GeoTowerPdfSpeedtestCard(
                        speedtestData = speedtestData,
                        cardBgColor = cardBgColor
                    )
                }

                if (incThroughput && hasBlock("throughput")) {
                    // Dernier bloc de la colonne, donc le seul flexible : `weight(fill = false)` le
                    // borne à la place restante (la page a une hauteur fixe et rogne le dépassement)
                    // et `heightIn` garde le gabarit habituel quand il y a de la marge.
                    ShareThroughputCalculatorBlock(
                        info = info,
                        technique = technique,
                        physique = physique,
                        prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE),
                        cardBgColor = cardBgColor,
                        blockShape = blockShape,
                        compact = true,
                        maxIncludedBands = Int.MAX_VALUE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 246.dp)
                            .weight(1f, fill = false)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1.24f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (incFreqs && hasBlock("freq")) {
                    GeoTowerPdfFrequenciesCard(
                        tables = tables,
                        slice = tableSlice,
                        cardBgColor = cardBgColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                if (AppConfig.shareSiteStatus.value && hasBlock("status")) {
                    GeoTowerPdfStatusCard(
                        info = info,
                        technique = technique,
                        hsDataMap = hsDataMap,
                        cardBgColor = cardBgColor,
                        blockShape = blockShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp)
                    )
                }
            }
        }

        GeoTowerPdfFooter(
            qrBitmap = if (incQrCode) qrBitmap else null,
            txtGeneratedBy = txtGeneratedBy
        )
    }
}

@Composable
private fun GeoTowerPdfFrequenciesCard(
    tables: PdfReportTables,
    slice: PdfReportTableSlice,
    cardBgColor: Color,
    modifier: Modifier = Modifier
) {
    val txtDateNotSpecifiedAnfr = stringResource(R.string.appstrings_date_not_specified_anfr)
    val txtInService = stringResource(R.string.appstrings_in_service)
    val txtTechnically = stringResource(R.string.appstrings_technically)
    val txtProjectApproved = stringResource(R.string.appstrings_project_approved)
    val txtUnknownStatus = stringResource(R.string.appstrings_unknown_status)
    val emitterBands = tables.bands.subList(slice.emitterFrom, slice.emitterTo)
    val antennaRows = tables.antennaRows.subList(slice.antennaFrom, slice.antennaTo)
    val antennaIdRows = tables.antennaIdRows.subList(slice.idFrom, slice.idTo)

    GeoTowerPdfCard(
        title = stringResource(R.string.appstrings_frequencies_title),
        icon = Icons.Default.WifiTethering,
        cardBgColor = cardBgColor,
        modifier = modifier
    ) {
        if (tables.bands.isEmpty()) {
            Text(
                stringResource(R.string.appstrings_bands_not_specified),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@GeoTowerPdfCard
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (emitterBands.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GeoTowerPdfTableTitle(
                        pdfTableTitle(R.string.appstrings_emitters_table_title, slice.emitterFrom > 0)
                    )
                    GeoTowerPdfEmitterHeader()
                    emitterBands.forEach { band ->
                        val statusType = classifyFrequencyStatus(band.status)
                        val statusText = when (statusType) {
                            FrequencyStatusType.InService -> txtInService
                            FrequencyStatusType.TechnicallyOperational -> txtTechnically
                            FrequencyStatusType.Approved -> txtProjectApproved
                            FrequencyStatusType.Unknown -> txtUnknownStatus
                        }
                        val statusColor = FrequencyStatusPalette.color(statusType)
                        val dateFormatted = formatDateToFrench(band.date)
                        val dateDisplay = if (dateFormatted.isNotBlank() && dateFormatted != "-") {
                            dateFormatted
                        } else {
                            txtDateNotSpecifiedAnfr
                        }
                        GeoTowerPdfEmitterRow(
                            label = pdfFrequencyBandLabel(band),
                            date = dateDisplay,
                            status = statusText,
                            statusColor = statusColor
                        )
                    }
                }
            }

            if (antennaRows.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GeoTowerPdfTableTitle(
                        pdfTableTitle(R.string.appstrings_antennas_table_title, slice.antennaFrom > 0)
                    )
                    GeoTowerPdfAntennaHeader()
                    antennaRows.forEach { row ->
                        GeoTowerPdfAntennaRow(row)
                    }
                }
            }

            if (antennaIdRows.isNotEmpty()) {
                GeoTowerPdfAntennaIdTable(rows = antennaIdRows, isContinued = slice.idFrom > 0)
            }

            if (slice.droppedRows > 0) {
                GeoTowerPdfOverflowLine("+ ${slice.droppedRows}")
            }
        }
    }
}

/** Titre de tableau, suffixé « (suite) » quand la page reprend un tableau commencé plus haut. */
@Composable
private fun pdfTableTitle(@StringRes titleRes: Int, isContinued: Boolean): String {
    val title = stringResource(titleRes)
    return if (isContinued) stringResource(R.string.appstrings_pdf_table_continued, title) else title
}

@Composable
private fun GeoTowerPdfTableTitle(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GeoTowerPdfEmitterHeader() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_techno), Modifier.weight(1.2f))
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_service), Modifier.weight(0.9f))
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_state), Modifier.weight(1f))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    }
}

@Composable
private fun GeoTowerPdfEmitterRow(
    label: String,
    date: String,
    status: String,
    statusColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GeoTowerPdfBodyCell(label, Modifier.weight(1.2f), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        GeoTowerPdfBodyCell(date, Modifier.weight(0.9f))
        GeoTowerPdfBodyCell(status, Modifier.weight(1f), color = statusColor, fontWeight = FontWeight.SemiBold)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
}

@Composable
private fun GeoTowerPdfAntennaHeader() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_azimuth), Modifier.weight(0.7f))
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_height), Modifier.weight(0.65f))
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_panel_size), Modifier.weight(0.6f))
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_band), Modifier.weight(1.1f))
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_spectrum), Modifier.weight(1.45f))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    }
}

@Composable
private fun GeoTowerPdfAntennaRow(row: PdfAntennaSummaryRow) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GeoTowerPdfBodyCell(row.azimuth, Modifier.weight(0.7f), fontWeight = FontWeight.SemiBold)
        GeoTowerPdfBodyCell(row.height, Modifier.weight(0.65f))
        GeoTowerPdfBodyCell(row.panelSize, Modifier.weight(0.6f))
        Column(
            modifier = Modifier.weight(1.1f).padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = row.bands,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                lineHeight = 9.sp,
                textAlign = TextAlign.Center,
            )
            if (row.sectorMarkerAzimuths.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(row.sectorMarkerAzimuths.size) {
                        Box(
                            Modifier.size(6.dp).clip(CircleShape)
                                .background(FrequencyStatusPalette.color(row.statusType))
                        )
                    }
                }
            }
        }
        GeoTowerPdfBodyCell(row.frequencies, Modifier.weight(1.45f))
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
}

@Composable
private fun GeoTowerPdfAntennaIdTable(rows: List<PdfAntennaIdRow>, isContinued: Boolean = false) {
    if (rows.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Text(
            text = pdfTableTitle(R.string.appstrings_aer_id_title, isContinued),
            modifier = Modifier.fillMaxWidth(),
            fontSize = 8.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_azimuth), Modifier.weight(0.75f))
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_height), Modifier.weight(0.65f))
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_type), Modifier.weight(1f))
            GeoTowerPdfHeaderCell(stringResource(R.string.appstrings_col_id), Modifier.weight(1.35f))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        val groupedRows = rows.groupBy { it.azimuth }
        groupedRows.entries.forEachIndexed { groupIndex, (azimuth, entries) ->
            val groupHeight = (24 * entries.size).dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 1.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.75f)
                        .height(groupHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        azimuth,
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(modifier = Modifier.weight(3f)) {
                    entries.forEachIndexed { index, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GeoTowerPdfBodyCell(row.height, Modifier.weight(0.65f))
                            GeoTowerPdfBodyCell(
                                // La taille du panneau complète le type traduit, comme sur la fiche site.
                                appendPanelDimensionToType(pdfAntennaTypeLabel(row.type), row.dimension),
                                Modifier.weight(1f)
                            )
                            GeoTowerPdfBodyCell(row.ids, Modifier.weight(1.35f))
                        }
                        if (index < entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.18f))
                        }
                    }
                }
            }
            if (groupIndex < groupedRows.size - 1) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
            }
        }
    }
}

@Composable
private fun pdfAntennaTypeLabel(type: String): String {
    val normalizedType = type.lowercase(Locale.ROOT)
    return when {
        type == "-" -> "-"
        normalizedType.contains("tout en 1") || normalizedType.contains("tout en un") ->
            stringResource(R.string.appstrings_antenna_type_all_in_one_short)
        normalizedType.contains("parabol") ->
            stringResource(R.string.appstrings_antenna_type_dish_short)
        else -> AnfrDisplayText.antennaType(type)
    }
}

@Composable
private fun GeoTowerPdfHeaderCell(text: String, modifier: Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 2.dp),
        fontSize = 8.sp,
        lineHeight = 9.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun GeoTowerPdfBodyCell(
    text: String,
    modifier: Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    fontWeight: FontWeight = FontWeight.Normal
) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 2.dp),
        fontSize = 8.sp,
        lineHeight = 9.sp,
        color = color,
        fontWeight = fontWeight,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun GeoTowerPdfOverflowLine(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 3.dp),
        fontSize = 8.sp,
        lineHeight = 9.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End
    )
}

@Composable
private fun GeoTowerPdfHeader(
    info: LocalisationEntity,
    techSummary: String,
    accentColor: Color,
    cardBgColor: Color,
    pageLabel: String = ""
) {
    Surface(
        color = cardBgColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(13.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (pageLabel.isBlank()) "GEOTOWER" else "GEOTOWER • $pageLabel",
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = (info.operateur ?: stringResource(R.string.appstrings_unknown)).uppercase(Locale.ROOT),
                    fontSize = 17.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = techSummary,
                    fontSize = 10.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.size(42.dp),
                contentAlignment = Alignment.Center
            ) {
                val logoRes = getDetailLogoRes(info.operateur ?: "")
                if (logoRes != null) {
                    Image(
                        painter = painterResource(id = logoRes),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .clip(RoundedCornerShape(7.dp)),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.WifiTethering,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeoTowerPdfCard(
    title: String,
    icon: ImageVector,
    cardBgColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = title.shareLabelText(),
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(top = 5.dp, bottom = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
            content()
        }
    }
}

@Composable
private fun GeoTowerPdfInfoLine(
    label: String,
    value: String,
    mutedColor: Color
) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)) {
                append(label.shareLabelText())
                append(" : ")
            }
            withStyle(SpanStyle(color = mutedColor)) {
                append(value)
            }
        },
        fontSize = 9.sp,
        lineHeight = 11.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(vertical = 1.dp)
    )
}

@Composable
private fun GeoTowerPdfPhotosCard(
    photoBitmaps: List<Bitmap>,
    title: String,
    cardBgColor: Color
) {
    GeoTowerPdfCard(
        title = title,
        icon = Icons.Default.PhotoCamera,
        cardBgColor = cardBgColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth()
        ) {
            photoBitmaps.take(3).forEach { bitmap ->
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(78.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            }
        }
    }
}

@Composable
private fun GeoTowerPdfSpeedtestCard(
    speedtestData: fr.geotower.data.api.SqSpeedtestData,
    cardBgColor: Color
) {
    GeoTowerPdfCard(
        title = stringResource(R.string.appstrings_speedtest_title),
        icon = Icons.Default.Speed,
        cardBgColor = cardBgColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            GeoTowerPdfSpeedMetric(
                icon = Icons.Default.KeyboardArrowDown,
                color = Color(0xFF4CAF50),
                value = speedtestData.downloadSpeed?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                unit = "Mbps",
                label = stringResource(R.string.appstrings_speedtest_download)
            )
            GeoTowerPdfSpeedMetric(
                icon = Icons.Default.KeyboardArrowUp,
                color = Color(0xFF2196F3),
                value = speedtestData.uploadSpeed?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                unit = "Mbps",
                label = stringResource(R.string.appstrings_speedtest_upload)
            )
            GeoTowerPdfSpeedMetric(
                icon = Icons.Default.Timer,
                color = Color(0xFFFF9800),
                value = speedtestData.ping?.toInt()?.toString() ?: "--",
                unit = "ms",
                label = stringResource(R.string.appstrings_speedtest_ping)
            )
        }
        // Un relevé sans date n'est pas interprétable dans un rapport archivé.
        speedtestData.timestamp?.take(10)?.takeIf { it.isNotBlank() }?.let { rawDate ->
            val date = formatDateToFrench(rawDate)
            if (date.isNotBlank() && date != "-") {
                Text(
                    text = date,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp),
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun GeoTowerPdfSpeedMetric(
    icon: ImageVector,
    color: Color,
    value: String,
    unit: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(value, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 17.sp)
        Text(unit, fontSize = 9.sp, lineHeight = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, fontSize = 9.sp, lineHeight = 10.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun GeoTowerPdfStatusCard(
    info: LocalisationEntity,
    technique: TechniqueEntity?,
    hsDataMap: Map<String, fr.geotower.data.models.SiteHsEntity>,
    cardBgColor: Color,
    blockShape: Shape,
    modifier: Modifier = Modifier
) {
    val hsEntity = hsDataMap[info.idAnfr]
    val isOutage = hsEntity != null
    val outageText = hsEntity?.let { formatOutageDetails(it) }
    val rawTechs = technique?.technologies?.takeIf { it.isNotBlank() } ?: info.frequences ?: ""
    val has2G = rawTechs.contains("2G", ignoreCase = true)
    val has3G = rawTechs.contains("3G", ignoreCase = true)
    val has4G = rawTechs.contains("4G", ignoreCase = true)
    val has5G = rawTechs.contains("5G", ignoreCase = true)
    val detailsStr = technique?.detailsFrequences ?: ""
    val globalStatut = technique?.statut ?: ""
    val globalIsProject = globalStatut.contains("Projet", ignoreCase = true)

    fun isTechPlanned(keywords: List<String>): Boolean {
        if (detailsStr.isBlank()) return globalIsProject
        val lines = detailsStr.split("\n").filter { line ->
            keywords.any { keyword -> line.contains(keyword, ignoreCase = true) }
        }
        if (lines.isEmpty()) return globalIsProject
        return lines.all { it.contains("Projet", ignoreCase = true) }
    }

    val is2gProject = has2G && isTechPlanned(listOf("GSM", "2G"))
    val is3gProject = has3G && isTechPlanned(listOf("UMTS", "3G"))
    val is4gProject = has4G && isTechPlanned(listOf("LTE", "4G"))
    val is5gProject = has5G && isTechPlanned(listOf("NR", "5G"))
    val totalTechs = listOf(has2G, has3G, has4G, has5G).count { it }
    val projectTechs = listOf(is2gProject, is3gProject, is4gProject, is5gProject).count { it }
    val isEntirelyProject = totalTechs > 0 && totalTechs == projectTechs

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

    val colorOk = Color(0xFF4CAF50)
    val colorKo = Color(0xFFE53935)
    val colorProject = FrequencyStatusPalette.Approved
    val colorNeutral = Color.Gray.copy(alpha = 0.55f)
    // Les cases « ? » comptent comme la fiche site : une panne déclarée sans détail par génération
    // reste une panne, sinon l'en-tête du rapport dirait « fonctionnel ».
    val displayIsOutage = isOutage && realTechStatus.values.any {
        (it.isVoixOk == false && !it.isProject && !it.isVoixProject) ||
            (it.isInternetOk == false && !it.isProject && !it.isInternetProject) ||
            (it.isVoixUncertain && !it.isProject && !it.isVoixProject) ||
            (it.isInternetUncertain && !it.isProject && !it.isInternetProject)
    }
    val globalStatusText = when {
        isEntirelyProject -> stringResource(R.string.appstrings_status_project)
        displayIsOutage -> stringResource(R.string.appstrings_status_outage)
        else -> stringResource(R.string.appstrings_status_functional)
    }
    val globalStatusColor = when {
        isEntirelyProject -> colorProject
        displayIsOutage -> colorKo
        else -> colorOk
    }
    val technologies = listOf("2G", "3G", "4G", "5G")

    Card(
        modifier = modifier,
        shape = blockShape,
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.appstrings_status_title),
                    fontSize = 12.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = globalStatusText,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = globalStatusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            outageText?.takeIf { displayIsOutage && it.isNotBlank() }?.let {
                Text(
                    text = it,
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    color = colorKo,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            GeoTowerPdfServiceStatusHeader(technologies)
            GeoTowerPdfServiceStatusRow(
                label = stringResource(R.string.appstrings_service_voice),
                technologies = technologies,
                techStatus = realTechStatus,
                statusSelector = { _, status -> status.isVoixOk },
                projectSelector = { _, status -> status.isProject || status.isVoixProject },
                uncertainSelector = { _, status -> status.isVoixUncertain },
                uncertainGreenSelector = { _, status -> status.isVoixUncertainGreen },
                colorOk = colorOk,
                colorKo = colorKo,
                colorProject = colorProject,
                colorNeutral = colorNeutral
            )
            GeoTowerPdfServiceStatusRow(
                label = stringResource(R.string.appstrings_outage_data),
                technologies = technologies,
                techStatus = realTechStatus,
                statusSelector = { tech, status -> if (tech == "2G") null else status.isInternetOk },
                projectSelector = { tech, status -> tech != "2G" && (status.isProject || status.isInternetProject) },
                uncertainSelector = { tech, status -> tech != "2G" && status.isInternetUncertain },
                uncertainGreenSelector = { tech, status -> tech != "2G" && status.isInternetUncertainGreen },
                colorOk = colorOk,
                colorKo = colorKo,
                colorProject = colorProject,
                colorNeutral = colorNeutral
            )
        }
    }
}

@Composable
private fun GeoTowerPdfServiceStatusHeader(technologies: List<String>) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Spacer(modifier = Modifier.weight(1.15f))
        technologies.forEach { tech ->
            Text(
                text = tech,
                modifier = Modifier.weight(1f),
                fontSize = 8.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GeoTowerPdfServiceStatusRow(
    label: String,
    technologies: List<String>,
    techStatus: Map<String, ServiceStatus>,
    statusSelector: (String, ServiceStatus) -> Boolean?,
    projectSelector: (String, ServiceStatus) -> Boolean,
    uncertainSelector: (String, ServiceStatus) -> Boolean,
    uncertainGreenSelector: (String, ServiceStatus) -> Boolean,
    colorOk: Color,
    colorKo: Color,
    colorProject: Color,
    colorNeutral: Color
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            modifier = Modifier.weight(1.15f),
            fontSize = 8.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        technologies.forEach { tech ->
            val status = techStatus[tech]
            val value = status?.let { statusSelector(tech, it) }
            val isProject = status?.let { projectSelector(tech, it) } == true
            val isUncertain = status?.let { uncertainSelector(tech, it) } == true
            val isUncertainGreen = status?.let { uncertainGreenSelector(tech, it) } == true
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                when {
                    isProject -> Text("~", color = colorProject, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 12.sp)
                    value == true -> Icon(Icons.Default.Check, contentDescription = null, tint = colorOk, modifier = Modifier.size(10.dp))
                    value == false -> Icon(Icons.Default.Close, contentDescription = null, tint = colorKo, modifier = Modifier.size(10.dp))
                    // Même lecture que la fiche site : panne déclarée, service non détaillé.
                    isUncertain -> Text(
                        "?",
                        color = if (isUncertainGreen) colorOk else colorKo,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        lineHeight = 11.sp
                    )
                    else -> Icon(Icons.Default.Remove, contentDescription = null, tint = colorNeutral, modifier = Modifier.size(10.dp))
                }
            }
        }
    }
}

@Composable
private fun GeoTowerPdfFooter(
    qrBitmap: Bitmap?,
    txtGeneratedBy: String
) {
    val generatedAt = remember { Date() }
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: Locale.ROOT
    val generatedDate = remember(generatedAt, locale) {
        SimpleDateFormat("d MMMM yyyy", locale).format(generatedAt)
    }
    val generatedTime = remember(generatedAt, locale) {
        formatGeoTowerPdfFooterTime(generatedAt, locale)
    }
    val generatedDateTime = stringResource(
        R.string.appstrings_share_generated_datetime,
        generatedDate,
        generatedTime
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.weight(1f)
        ) {
            Text(generatedDateTime, fontSize = 8.sp, lineHeight = 9.sp, color = Color(0xFF4F4A5A))
            if (qrBitmap != null) {
                Text(
                    text = stringResource(R.string.appstrings_scan_to_open) + " " + stringResource(R.string.appstrings_geo_tower_app),
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    color = Color(0xFF4F4A5A)
                )
                Spacer(modifier = Modifier.height(1.dp))
            }
            Text(txtGeneratedBy, fontSize = 8.sp, lineHeight = 9.sp, color = Color(0xFF4F4A5A))
        }
        if (qrBitmap != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.brand_qr_code),
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

private fun formatGeoTowerPdfFooterTime(date: Date, locale: Locale): String {
    val time = SimpleDateFormat("HH:mm", locale).format(date)
    return if (locale.language.equals("fr", ignoreCase = true)) {
        time.replace(":", "H")
    } else {
        time
    }
}

/** Tableaux du rapport PDF d'une station, calculés une seule fois puis découpés en pages. */
internal data class PdfReportTables(
    val bands: List<FreqBand>,
    val antennaRows: List<PdfAntennaSummaryRow>,
    val antennaIdRows: List<PdfAntennaIdRow>
)

/**
 * Portion de tableaux rendue sur une page. Le flux est ordonné (émetteurs, puis antennes,
 * puis identifiants) : une page reprend exactement là où la précédente s'est arrêtée.
 */
internal data class PdfReportTableSlice(
    val emitterFrom: Int = 0,
    val emitterTo: Int = 0,
    val antennaFrom: Int = 0,
    val antennaTo: Int = 0,
    val idFrom: Int = 0,
    val idTo: Int = 0,
    /** Page de suite : en-tête + tableaux pleine largeur, sans les cartes de gauche ni le statut. */
    val isContinuation: Boolean = false,
    /** Lignes abandonnées faute de pages (plafond de sécurité), signalées par « + N ». */
    val droppedRows: Int = 0
)

// Gabarit de la page PDF (ratio A4 : 800 / 1135 ≈ 595 / 842).
internal const val PDF_PAGE_WIDTH_DP = 800f
private const val PDF_PAGE_HEIGHT_DP = 1135f
/** Résolution de rendu d'une page : ~170 dpi sur A4, compromis lisibilité / mémoire. */
internal const val PDF_PAGE_MAX_WIDTH_PX = 1400

/** Blocs affichés sur une page du rapport support (l'ordre de rendu est fixé par la maquette). */
internal val SUPPORT_PDF_BLOCKS =
    listOf("map", "support", "ids", "dates", "address", "photos", "speedtest", "throughput", "freq", "status")

// Hauteurs relevées sur la maquette PDF, volontairement majorées : la carte des fréquences
// a une hauteur fixe et rogne ce qui dépasse, mieux vaut une page de plus qu'un tableau coupé.
private const val PDF_TABLE_SECTION_COST_DP = 50f
private const val PDF_TABLE_ROW_DP = 32f
private const val PDF_ID_SECTION_COST_DP = 40f
/** 24 dp de ligne + le liseré et la marge du groupe d'azimut quand la ligne est seule. */
private const val PDF_ID_ROW_DP = 27f
/** Place disponible pour les tableaux sur la première page (colonne de droite, carte de statut incluse). */
internal const val PDF_TABLE_SPACE_FIRST_PAGE_DP = 838f
internal const val PDF_TABLE_SPACE_FIRST_PAGE_NO_STATUS_DP = 973f
/** Place disponible sur une page de suite : toute la hauteur utile, toute la largeur. */
private const val PDF_TABLE_SPACE_CONTINUATION_DP = 973f
private const val PDF_MAX_PAGES_PER_STATION = 12

internal fun buildPdfReportTables(
    info: LocalisationEntity,
    technique: TechniqueEntity?,
    txtUnknown: String,
    txtAzimuthNotSpecified: String
): PdfReportTables {
    val rawFreqs = technique?.detailsFrequences ?: info.frequences
    val bands = addMicrowaveFallbackBands(
        bands = parseAndSortFrequencies(
            rawFreqs,
            txtUnknown,
            txtAzimuthNotSpecified,
            FrequencyAzimuths.decode(technique?.detailsAzimutsFrequences),
        ),
        info = info,
        technique = technique,
        rawFreqs = rawFreqs,
        txtUnknown = txtUnknown
    ).filter { pdfShouldDisplayFrequencyBand(it) }
    return PdfReportTables(
        bands = bands,
        antennaRows = buildPdfAntennaSummaryRows(bands),
        antennaIdRows = buildPdfAntennaIdRows(bands)
    )
}

internal fun planPdfReportTableSlices(
    tables: PdfReportTables,
    includeTables: Boolean,
    firstPageSpaceDp: Float
): List<PdfReportTableSlice> = planPdfReportTableSlices(
    emitterCount = if (includeTables) tables.bands.size else 0,
    antennaCount = if (includeTables) tables.antennaRows.size else 0,
    idCount = if (includeTables) tables.antennaIdRows.size else 0,
    firstPageSpaceDp = firstPageSpaceDp
)

/**
 * Découpe les tableaux d'une station en pages A4. La première page garde la mise en page
 * historique (cartes à gauche, tableaux à droite) ; les suivantes n'affichent que la suite
 * des tableaux, pleine largeur, jusqu'à ce que tout soit publié.
 */
internal fun planPdfReportTableSlices(
    emitterCount: Int,
    antennaCount: Int,
    idCount: Int,
    firstPageSpaceDp: Float = PDF_TABLE_SPACE_FIRST_PAGE_DP
): List<PdfReportTableSlice> {
    if (emitterCount + antennaCount + idCount == 0) return listOf(PdfReportTableSlice())

    val slices = mutableListOf<PdfReportTableSlice>()
    var emitter = 0
    var antenna = 0
    var id = 0
    while (slices.size < PDF_MAX_PAGES_PER_STATION) {
        val isContinuation = slices.isNotEmpty()
        var space = if (isContinuation) PDF_TABLE_SPACE_CONTINUATION_DP else firstPageSpaceDp
        var emitterEnd = emitter
        var antennaEnd = antenna
        var idEnd = id

        if (emitter < emitterCount && space >= PDF_TABLE_SECTION_COST_DP + PDF_TABLE_ROW_DP) {
            val rows = minOf(
                emitterCount - emitter,
                ((space - PDF_TABLE_SECTION_COST_DP) / PDF_TABLE_ROW_DP).toInt()
            )
            emitterEnd = emitter + rows
            space -= PDF_TABLE_SECTION_COST_DP + rows * PDF_TABLE_ROW_DP
        }
        if (emitterEnd >= emitterCount && antenna < antennaCount &&
            space >= PDF_TABLE_SECTION_COST_DP + PDF_TABLE_ROW_DP
        ) {
            val rows = minOf(
                antennaCount - antenna,
                ((space - PDF_TABLE_SECTION_COST_DP) / PDF_TABLE_ROW_DP).toInt()
            )
            antennaEnd = antenna + rows
            space -= PDF_TABLE_SECTION_COST_DP + rows * PDF_TABLE_ROW_DP
        }
        if (antennaEnd >= antennaCount && id < idCount &&
            space >= PDF_ID_SECTION_COST_DP + PDF_ID_ROW_DP
        ) {
            val rows = minOf(
                idCount - id,
                ((space - PDF_ID_SECTION_COST_DP) / PDF_ID_ROW_DP).toInt()
            )
            idEnd = id + rows
        }

        val placedNothing = emitterEnd == emitter && antennaEnd == antenna && idEnd == id
        if (placedNothing && isContinuation) break

        slices += PdfReportTableSlice(
            emitterFrom = emitter,
            emitterTo = emitterEnd,
            antennaFrom = antenna,
            antennaTo = antennaEnd,
            idFrom = id,
            idTo = idEnd,
            isContinuation = isContinuation
        )
        emitter = emitterEnd
        antenna = antennaEnd
        id = idEnd
        if (emitter >= emitterCount && antenna >= antennaCount && id >= idCount) break
    }

    val dropped = (emitterCount - emitter) + (antennaCount - antenna) + (idCount - id)
    if (dropped > 0 && slices.isNotEmpty()) {
        slices[slices.lastIndex] = slices.last().copy(droppedRows = dropped)
        AppLogger.w(TAG_SHARE_IMAGE, "Report PDF truncated: $dropped table rows dropped after ${slices.size} pages")
    }
    return slices.ifEmpty { listOf(PdfReportTableSlice()) }
}

internal data class PdfAntennaSummaryRow(
    val azimuth: String,
    val height: String,
    /** Taille des panneaux (tag `[DIM: ...]`) de la bande, déjà formatée dans l'unité utilisateur. */
    val panelSize: String,
    val bands: String,
    val frequencies: String,
    val sectorMarkerAzimuths: List<Int>,
    val statusType: FrequencyStatusType
)

private data class PdfAntennaPosition(
    val azimuth: String,
    val height: String,
    val id: String?,
    val type: String = "-",
    /** Dimension du panneau, séparée du type pour ne pas casser la traduction ANFR. */
    val dimension: String? = null
)

internal data class PdfAntennaIdRow(
    val azimuth: String,
    val height: String,
    val type: String,
    val dimension: String?,
    val ids: String
)

private data class PdfAntennaIdKey(
    val azimuth: String,
    val height: String,
    val type: String,
    val dimension: String?
)

private val pdfAntennaIdRegex = Regex("""\[(?:AER_)?ID\s*:\s*([^\]]+)]""", RegexOption.IGNORE_CASE)
private val pdfBracketTagRegex = Regex("""\[[^\]]+]""")
private val pdfParenthesizedValueRegex = Regex("""\(([^)]*)\)""")
private val pdfNumericValueRegex = Regex("""-?\d+(?:[,.]\d+)?""")

internal fun buildPdfAntennaSummaryRows(bands: List<FreqBand>): List<PdfAntennaSummaryRow> {
    return bands.map { band ->
        val details = band.physDetails.takeIf { it.isNotEmpty() } ?: listOf("-")
        val positions = details.map { pdfExtractShareAntennaPosition(it) }
        val azimuths = if (band.physDetails.isEmpty() && !band.activeAzimuths.isNullOrEmpty()) {
            band.activeAzimuths.sorted().joinToString(", ") { "$it°" }
        } else {
            positions
                .map { it.azimuth }
                .filter { it != "-" }
                .distinct()
                .joinToString(", ")
                .ifBlank { "-" }
        }
        val heights = positions
            .map { it.height }
            .filter { it != "-" }
            .distinct()
            .joinToString(", ")
            .ifBlank { "-" }
        // Taille de panneau : seule colonne qui couvre aussi les panneaux sans AER_ID
        // (le tableau des identifiants, lui, ne liste que les panneaux identifiés).
        val panelSizes = positions
            .mapNotNull { it.dimension }
            .distinct()
            .joinToString(", ")
            .ifBlank { "-" }
        PdfAntennaSummaryRow(
            azimuth = azimuths,
            height = heights,
            panelSize = panelSizes,
            bands = pdfFrequencyBandLabel(band).replace("\n", " "),
            frequencies = pdfCompactFrequencyText(band),
            // Keep one marker per antenna row, including same-angle panels at different heights/IDs.
            sectorMarkerAzimuths = if (band.physDetails.isEmpty() && !band.activeAzimuths.isNullOrEmpty()) {
                band.activeAzimuths.sorted()
            } else {
                details.mapNotNull { detail ->
                    extractPhysicalAzimuth(detail)?.takeIf(band::isActiveOnAzimuth)
                }
            },
            statusType = classifyFrequencyStatus(band.status)
        )
    }
}

private fun buildPdfAntennaIdRows(bands: List<FreqBand>): List<PdfAntennaIdRow> {
    val idsByPosition = linkedMapOf<PdfAntennaIdKey, MutableSet<String>>()
    bands.flatMap { it.physDetails }.forEach { detail ->
        val position = pdfExtractShareAntennaPosition(detail)
        val id = position.id ?: return@forEach
        if (position.azimuth == "-") return@forEach
        idsByPosition.getOrPut(
            PdfAntennaIdKey(
                azimuth = position.azimuth,
                height = position.height,
                type = position.type,
                dimension = position.dimension
            )
        ) { linkedSetOf() }.add(id)
    }
    return idsByPosition.entries
        .sortedWith(
            compareBy<Map.Entry<PdfAntennaIdKey, MutableSet<String>>> {
                pdfAzimuthSortKey(it.key.azimuth)
            }.thenByDescending {
                pdfHeightSortValue(it.key.height)
            }
        )
        .map { (position, ids) ->
            PdfAntennaIdRow(
                azimuth = position.azimuth,
                height = position.height,
                type = position.type,
                dimension = position.dimension,
                ids = ids.joinToString(", ")
            )
        }
}

private fun pdfExtractShareAntennaPosition(detail: String): PdfAntennaPosition {
    if (detail == "-") return PdfAntennaPosition("-", "-", null)
    val normalized = detail
        .replace("Ã‚Â°", "\u00B0")
        .replace("Â°", "\u00B0")
    val withoutTags = pdfBracketTagRegex.replace(normalized, "").trim()
    val body = pdfExtractAntennaGeometryBody(withoutTags)
    val rawAzimuth = body.substringBefore("(").trim()
    return PdfAntennaPosition(
        azimuth = pdfFormatAzimuths(rawAzimuth),
        height = pdfExtractAntennaHeight(body),
        id = pdfAntennaIdRegex.find(normalized)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() },
        // Type gardé pur : la dimension collée ici ferait échouer la traduction AnfrDisplayText.
        type = pdfExtractAntennaType(withoutTags, body),
        // `withoutTags` a déjà perdu le tag [DIM: ...] : la dimension se relit sur la chaîne brute.
        dimension = pdfExtractAntennaDimension(normalized)
    )
}

/** Dimension du panneau pour les tableaux PDF, dans l'unité et le format des autres hauteurs. */
private fun pdfExtractAntennaDimension(detail: String): String? {
    val meters = extractRawPanelDimension(detail)?.let { pdfParseMeters(it) } ?: return null
    return formatSharePanelHeightMeters(meters)
}

private fun pdfExtractAntennaGeometryBody(value: String): String {
    val parts = value.split(':').map { it.trim() }.filter { it.isNotBlank() }
    if (parts.size <= 1) return value
    return parts.asReversed().firstOrNull { pdfLooksLikeAntennaGeometry(it) } ?: parts.last()
}

private fun pdfLooksLikeAntennaGeometry(value: String): Boolean {
    return value.contains("\u00B0") ||
        value.contains("deg", ignoreCase = true) ||
        pdfParenthesizedValueRegex.findAll(value).any { pdfParseMeters(it.groupValues[1]) != null }
}

private fun pdfExtractAntennaType(value: String, body: String): String {
    val prefix = value.substringBefore(body, missingDelimiterValue = "")
        .trim()
        .trimEnd(':')
        .trim()
    return pdfNormalizeAntennaType(prefix).ifBlank { "-" }
}

private fun pdfNormalizeAntennaType(type: String): String {
    val cleanType = type
        .replace(Regex("""\s+"""), " ")
        .trim()
        .trimEnd(':')
        .trim()
    if (cleanType.isBlank()) return "-"
    val lowercaseType = cleanType.lowercase(Locale.ROOT)
    return when {
        lowercaseType.contains("tout en 1") || lowercaseType.contains("tout en un") ->
            "Tout en 1(panneau-faisceau orientable)"
        lowercaseType.contains("parabol") -> "Antenne parabolique"
        else -> cleanType
    }
}

private fun pdfFormatAzimuths(rawAzimuth: String): String {
    if (rawAzimuth.isBlank() || rawAzimuth.lowercase(Locale.ROOT).contains("tout en")) return "-"
    val azimuths = pdfNumericValueRegex.findAll(
        rawAzimuth
            .replace("\u00B0", " ")
            .replace("deg", " ", ignoreCase = true)
    )
        .map { pdfFormatAzimuthNumber(it.value) }
        .filter { it.isNotBlank() }
        .distinct()
        .toList()
    return azimuths.joinToString(", ") { "$it\u00B0" }.ifBlank { "-" }
}

private fun pdfFormatAzimuthNumber(value: String): String {
    val number = value.replace(',', '.').toDoubleOrNull() ?: return ""
    return if (number % 1.0 == 0.0) {
        number.toInt().toString()
    } else {
        "%.1f".format(Locale.US, number).trimEnd('0').trimEnd('.')
    }
}

private fun pdfExtractAntennaHeight(body: String): String {
    val heightMeters = pdfParenthesizedValueRegex.findAll(body)
        .mapNotNull { pdfParseMeters(it.groupValues[1]) }
        .firstOrNull()
    return heightMeters?.let { formatSharePanelHeightMeters(it) } ?: "-"
}

private fun pdfParseMeters(value: String): Double? {
    return value
        .replace("m", "", ignoreCase = true)
        .trim()
        .replace(',', '.')
        .toDoubleOrNull()
}

private fun pdfAzimuthSortKey(azimuth: String): Int {
    return pdfNumericValueRegex.find(azimuth)?.value?.replace(',', '.')?.toDoubleOrNull()?.roundToInt() ?: 9999
}

private fun pdfHeightSortValue(height: String): Float {
    return height
        .replace("m", "", ignoreCase = true)
        .replace(',', '.')
        .replace(Regex("[^0-9.-]"), "")
        .toFloatOrNull() ?: -1f
}

private fun pdfCompactFrequencyText(band: FreqBand): String {
    val text = band.spectrumLines
        .ifEmpty { listOf(band.rawFreq.substringAfter(":", "").trim()) }
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("\n")
        .replace(Regex("""\s*,\s*"""), ", ")
        .replace(Regex("""[ \t]+"""), " ")
        .trim()
    return text.ifBlank { "-" }
}

private fun pdfFrequencyBandLabel(band: FreqBand): String {
    if (band.gen in 2..5 && band.value > 0) {
        val base = radioTechnologyFrequencyLabel(band.gen, band.value)
        return radioBandCode(band.gen, band.value)?.let { "$base\n($it)" } ?: base
    }
    return band.rawFreq.substringBefore(":").trim().ifBlank { band.rawFreq }
}

internal fun pdfShouldDisplayFrequencyBand(band: FreqBand): Boolean {
    return when (band.gen) {
        5 -> AppConfig.siteShowTechno5G.value && when (band.value) {
            700 -> AppConfig.siteF5G_700.value
            1400 -> AppConfig.siteF5G_1400.value
            2100 -> AppConfig.siteF5G_2100.value
            3500 -> AppConfig.siteF5G_3500.value
            4200 -> AppConfig.siteF5G_4200.value
            26000 -> AppConfig.siteF5G_26000.value
            else -> true
        }
        4 -> AppConfig.siteShowTechno4G.value && when (band.value) {
            700 -> AppConfig.siteF4G_700.value
            800 -> AppConfig.siteF4G_800.value
            900 -> AppConfig.siteF4G_900.value
            1800 -> AppConfig.siteF4G_1800.value
            2100 -> AppConfig.siteF4G_2100.value
            2600 -> AppConfig.siteF4G_2600.value
            else -> true
        }
        3 -> AppConfig.siteShowTechno3G.value && when (band.value) {
            900 -> AppConfig.siteF3G_900.value
            2100 -> AppConfig.siteF3G_2100.value
            else -> true
        }
        2 -> AppConfig.siteShowTechno2G.value && when (band.value) {
            900 -> AppConfig.siteF2G_900.value
            1800 -> AppConfig.siteF2G_1800.value
            else -> true
        }
        else -> AppConfig.siteShowTechnoFH.value
    }
}
