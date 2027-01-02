package fr.geotower.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import fr.geotower.R
import fr.geotower.data.models.RadioMapMarker
import fr.geotower.data.models.TechniqueEntity
import fr.geotower.utils.AppConfig
import fr.geotower.utils.formatDateToFrench
import fr.geotower.utils.emitterHeightsMeters
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource

@Composable
fun SupportRadioPresenceCard(
    radioMarkers: List<RadioMapMarker>,
    cardBgColor: Color,
    blockShape: Shape,
    modifier: Modifier = Modifier,
    techniquesMap: Map<String, TechniqueEntity> = emptyMap(),
    // Mode simplifié : chaque station se déplie ici même, comme les opérateurs mobiles, au lieu
    // d'ouvrir un écran. Tout est replié à l'arrivée.
    expandable: Boolean = false,
    isNonMobileOnly: Boolean = false,
    onCustomizeBlock: ((String) -> Unit)? = null,
    expandedContent: @Composable (RadioMapMarker) -> Unit = {},
    onRadioClick: (RadioMapMarker) -> Unit = {}
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    if (radioMarkers.isEmpty()) return

    // Une station = un couple (station, support) : l'identifiant de station seul n'est pas unique
    // d'un support à l'autre.
    fun markerKey(marker: RadioMapMarker): String = "${marker.stationId}/${marker.supportId}"
    var expandedKeys by rememberSaveable(markerKey(radioMarkers.first())) {
        mutableStateOf(emptyList<String>())
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .customizableBlock("operators", onCustomizeBlock)
                .padding(horizontal = sizing.spacing(4.dp))
        ) {
            Icon(
                imageVector = Icons.Default.WifiTethering,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(sizing.component(20.dp))
            )
            Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
            Text(
                text = stringResource(R.string.appstrings_radio_other_usages),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = sizing.text(15.sp),
                modifier = Modifier.weight(1f)
            )
        }

        val categoryMask = AppConfig.radioMapCategoryMask()
        val isCategoryFiltered = categoryMask != fr.geotower.data.models.RadioMapCategoryMasks.ALL
        radioMarkers.forEach { marker ->
            val key = markerKey(marker)
            val isExpanded = expandable && key in expandedKeys
            val kinds = radioUsageKindsFor(marker.serviceMask, marker.systemMask)
            val isMuted = isCategoryFiltered && kinds.none { (categoryMask and radioCategoryMaskForKind(it)) != 0 }
            Surface(
                color = cardBgColor,
                shape = blockShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .customizableBlock("operators", onCustomizeBlock)
                    .clip(blockShape)
            ) {
                SupportRadioItem(
                    marker = marker,
                    technique = techniquesMap[marker.stationId],
                    expandable = expandable,
                    isExpanded = isExpanded,
                    isMuted = isMuted,
                    onClick = {
                        if (expandable) {
                            expandedKeys = if (isExpanded) expandedKeys - key else expandedKeys + key
                        } else {
                            onRadioClick(marker)
                        }
                    }
                )
            }
            // Pas d'AnimatedVisibility : animer la hauteur d'une fiche entière remesure
            // tout le sous-arbre à chaque image (même raison que pour les opérateurs).
            if (isExpanded) {
                expandedContent(marker)
            }
        }
    }
}

@Composable
private fun SupportRadioItem(
    marker: RadioMapMarker,
    technique: TechniqueEntity? = null,
    expandable: Boolean = false,
    isExpanded: Boolean = false,
    isMuted: Boolean = false,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(sizing.spacing(16.dp))
            .alpha(if (isMuted) 0.42f else 1f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val logoRes = fr.geotower.utils.OperatorLogos.drawableRes(marker.actorLabel)
            Box(
                modifier = Modifier
                    .size(sizing.component(54.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (logoRes != null) Color.Transparent
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.62f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (logoRes != null) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = logoRes),
                        contentDescription = marker.actorLabel,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    RadioUsageIcon(
                        serviceMask = marker.serviceMask,
                        systemMask = marker.systemMask,
                        size = 34.dp
                    )
                }
            }
            Spacer(modifier = Modifier.width(sizing.spacing(14.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = marker.networkName(context),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                    color = if (isMuted) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                    fontSize = sizing.text(16.sp)
                )
                val usageLabels = radioUsageBadgeLabels(context, marker.serviceMask, marker.systemMask)
                val subtitleText = marker.systemSummary?.takeIf { it.isNotBlank() }
                    ?: if (usageLabels.isNotEmpty()) {
                        usageLabels.joinToString(" / ")
                    } else {
                        marker.broadcastProgramSummary ?: marker.subtitle(context)
                    }
                Text(
                    text = subtitleText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isMuted) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = sizing.text(13.sp),
                    fontWeight = FontWeight.SemiBold
                )
            }
            Icon(
                imageVector = when {
                    !expandable -> Icons.AutoMirrored.Filled.KeyboardArrowRight
                    isExpanded -> Icons.Default.ExpandLess
                    else -> Icons.Default.ExpandMore
                },
                contentDescription = null,
                tint = if (isMuted) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(sizing.component(26.dp))
            )
        }

        if (technique != null) {
            val dateImp = formatDateToFrench(technique.dateImplantation)
            val dateSer = formatDateToFrench(technique.dateService)
            val dateMod = formatDateToFrench(technique.dateModif)
            val heights = emitterHeightsMeters(technique.detailsFrequences)
            if (dateImp != "-" || dateSer != "-" || dateMod != "-" || heights.isNotEmpty()) {
                Spacer(modifier = Modifier.height(sizing.spacing(10.dp)))
                if (dateImp != "-") {
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
                            append(stringResource(R.string.appstrings_implementation))
                            pop()
                            append(" ")
                            append(dateImp)
                        },
                        fontSize = sizing.text(12.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (dateSer != "-") {
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
                            append(stringResource(R.string.appstrings_activated_on))
                            pop()
                            append(" ")
                            append(dateSer)
                        },
                        fontSize = sizing.text(12.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (dateMod != "-") {
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
                            append(stringResource(R.string.appstrings_last_modification))
                            pop()
                            append(" ")
                            append(dateMod)
                        },
                        fontSize = sizing.text(12.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (heights.isNotEmpty()) {
                    val distanceUnit = AppConfig.distanceUnit.intValue
                    val locale = LocalConfiguration.current.locales[0]
                    val formatted = heights.map { formatPanelHeightForUnit(it, distanceUnit, locale) }
                    val heightsLabel = if (formatted.size == 1) {
                        formatted.first()
                    } else {
                        stringResource(
                            R.string.appstrings_list_and,
                            formatted.dropLast(1).joinToString(", "),
                            formatted.last()
                        )
                    }
                    Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
                    val fullHeightsText = pluralStringResource(R.plurals.emitter_heights, formatted.size, heightsLabel)
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            append(fullHeightsText)
                            formatted.forEach { h ->
                                val idx = fullHeightsText.indexOf(h)
                                if (idx >= 0) {
                                    addStyle(
                                        androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold),
                                        idx,
                                        idx + h.length
                                    )
                                }
                            }
                        },
                        fontSize = sizing.text(12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

internal fun radioUsageBadgeLabels(context: android.content.Context, serviceMask: Int, systemMask: Int): List<String> {
    val labels = mutableListOf<String>()
    val s = fr.geotower.data.models.RadioSystemMasks
    if ((systemMask and s.FM) != 0) labels += "FM"
    if ((systemMask and s.DAB) != 0) labels += "DAB+"
    if ((systemMask and s.DVB_T) != 0) labels += "DVB-T"
    if ((systemMask and s.AM) != 0) labels += "AM"
    if ((systemMask and s.BROADCAST_5G) != 0) labels += "5G Broadcast"
    if ((systemMask and s.FH) != 0) labels += "FH"
    if ((systemMask and s.GSM_R) != 0) labels += "GSM-R"
    if ((systemMask and s.PMR) != 0) labels += "PMR"
    if ((systemMask and s.TETRA) != 0) labels += "TETRA"
    if ((systemMask and s.POCSAG) != 0) labels += "POCSAG"
    if ((systemMask and s.COM_TER) != 0) labels += "COM TER"
    if ((systemMask and s.COM_MAR) != 0) labels += "COM MAR"
    if ((systemMask and s.AIS) != 0) labels += "AIS"
    if ((systemMask and s.SAT) != 0) labels += "Satellite"
    if ((systemMask and s.RADAR) != 0) labels += "Radar"
    if ((systemMask and s.BLR) != 0) labels += "BLR"
    if ((systemMask and s.LTE_PRIVATE) != 0) labels += context.getString(R.string.radio_presence_lte_private)
    if ((systemMask and s.METEO_RS) != 0) labels += context.getString(R.string.radio_presence_meteo)
    if ((systemMask and s.TELEMETRY) != 0) labels += context.getString(R.string.radio_presence_telemetry)
    if (labels.isEmpty()) {
        if ((serviceMask and fr.geotower.data.models.RadioServiceMasks.FH) != 0) labels += "FH"
        if ((serviceMask and fr.geotower.data.models.RadioServiceMasks.RAIL) != 0) labels += "Rail"
        if ((serviceMask and fr.geotower.data.models.RadioServiceMasks.TRANSPORT) != 0) labels += "Transport"
        if ((serviceMask and fr.geotower.data.models.RadioServiceMasks.SATELLITE) != 0) labels += "Satellite"
        if ((serviceMask and fr.geotower.data.models.RadioServiceMasks.RADAR) != 0) labels += "Radar"
        if ((serviceMask and fr.geotower.data.models.RadioServiceMasks.PRIVATE) != 0) labels += context.getString(R.string.radio_presence_private)
        if ((serviceMask and fr.geotower.data.models.RadioServiceMasks.BROADCAST) != 0) labels += "Radio / TV"
    }
    return labels
}
