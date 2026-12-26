package fr.geotower.ui.screens.changes

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.location.Geocoder
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.geotower.R
import fr.geotower.data.AnfrRepository
import fr.geotower.data.api.RetrofitClient
import fr.geotower.data.models.ChangeDetailItem
import fr.geotower.data.models.ChangeMapPoint
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.FrequencyStatusPalette
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.ScreenPageTarget
import fr.geotower.utils.TechFrequencyOrder
import fr.geotower.utils.TechFrequencyOrderHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangeDetailSheet(
    point: ChangeMapPoint,
    filterState: ChangesFilterState = ChangesFilterState(),
    onSheetHeightChanged: ((Int) -> Unit)? = null,
    onDismiss: () -> Unit,
    onOpenSupportDetail: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dragHandleExtraPx = with(density) { 48.dp.roundToPx() }
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density)

    val repository = remember { AnfrRepository(RetrofitClient.apiService, context.applicationContext) }
    var resolvedAddress by remember(point) { mutableStateOf(point.address) }

    LaunchedEffect(point) {
        if (resolvedAddress.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                val scopeId = point.supportId ?: point.changes.firstOrNull()?.stationId
                if (!scopeId.isNullOrBlank()) {
                    val rows = repository.getFavoriteScopeSiteRows(scopeId)
                    val fullAddr = rows.firstNotNullOfOrNull { row ->
                        val adr = row.adresse?.trim()?.takeIf { it.isNotBlank() }
                        val com = row.commune?.trim()?.takeIf { it.isNotBlank() }
                        when {
                            adr != null && com != null -> "$adr, $com"
                            adr != null -> adr
                            com != null -> com
                            else -> null
                        }
                    }
                    if (!fullAddr.isNullOrBlank()) {
                        resolvedAddress = fullAddr
                    }
                }

                // Si toujours non trouvé (ex. nouveau site récent), fallback Geocoder
                if (resolvedAddress.isNullOrBlank() && point.latitude != 0.0 && point.longitude != 0.0) {
                    try {
                        val geocoder = Geocoder(context, Locale.FRANCE)
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocation(point.latitude, point.longitude, 1)
                        val first = addresses?.firstOrNull()
                        if (first != null) {
                            val line = first.getAddressLine(0)
                            val locality = first.locality ?: first.subAdminArea
                            resolvedAddress = line ?: listOfNotNull(first.thoroughfare, locality).joinToString(", ")
                        }
                    } catch (_: Exception) {}
                }
            }
        }
    }

    fr.geotower.ui.components.GeoTowerModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { size ->
                    onSheetHeightChanged?.invoke(size.height + dragHandleExtraPx + navBarBottomPx)
                }
                .padding(horizontal = sizing.spacing(20.dp))
                .padding(bottom = sizing.spacing(28.dp))
                .verticalScroll(rememberScrollState())
        ) {
            // En-tête avec titre et bouton fermer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (!point.supportId.isNullOrBlank()) {
                            "Support n° ${point.supportId}"
                        } else {
                            "Site n° ${point.changes.firstOrNull()?.stationId ?: "ANFR"}"
                        },
                        style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!resolvedAddress.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(sizing.spacing(2.dp)))
                        Text(
                            text = resolvedAddress!!,
                            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val deptPrefix = point.department?.takeIf { it.isNotBlank() }?.let {
                        stringResource(R.string.changes_detail_dept_prefix, it)
                    }.orEmpty()
                    val locDesc = "$deptPrefix${String.format(Locale.US, "%.5f, %.5f", point.latitude, point.longitude)}"
                    Spacer(modifier = Modifier.height(sizing.spacing(2.dp)))
                    Text(
                        text = locDesc,
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(R.string.appstrings_close))
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(14.dp)))

            // Pastilles des opérateurs présents
            val operators = point.operators()
            if (operators.isNotEmpty()) {
                Text(
                    text = if (operators.size > 1) stringResource(R.string.changes_detail_operators_plural) else stringResource(R.string.changes_detail_operator_singular),
                    style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(sizing.spacing(6.dp)))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    operators.forEach { op ->
                        val key = OperatorColors.keyFor(op) ?: op
                        val spec = OperatorColors.specForKey(key)
                        val color = spec?.let { Color(it.colorArgb) } ?: Color(ChangesMarkerPainter.fallbackColorFor(op))
                        val label = spec?.label ?: op
                        val isOpMatching = filterState.isDefault || (
                            filterState.operators.contains(key) &&
                                point.changes.any { chg ->
                                    ChangesFilterHelper.changeIncludesOperator(chg, key) &&
                                        ChangesFilterHelper.matchesChange(chg, filterState)
                                }
                            )
                        val pillBg = if (isOpMatching) {
                            color.copy(alpha = 0.15f)
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                        }
                        val dotColor = if (isOpMatching) {
                            color
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        }
                        val textColor = if (isOpMatching) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = pillBg,
                            border = null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = sizing.spacing(10.dp), vertical = sizing.spacing(4.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(sizing.component(8.dp))
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                                Text(
                                    text = label,
                                    style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
            }

            // Liste de chaque changement (regroupés intelligemment par transition/opérateur pour éviter les doublons)
            val groupedChanges = groupChanges(point.changes, filterState)
            val headerText = if (groupedChanges.size == point.changes.size) {
                if (groupedChanges.size > 1) {
                    stringResource(R.string.changes_detail_recorded_plural, groupedChanges.size)
                } else {
                    stringResource(R.string.changes_detail_recorded_singular)
                }
            } else {
                val totalFreqs = groupedChanges.sumOf { it.systems.size.coerceAtLeast(1) }
                val freqSuffix = if (totalFreqs > 1) {
                    stringResource(R.string.changes_detail_freq_count_plural, totalFreqs)
                } else {
                    stringResource(R.string.changes_detail_freq_count_singular)
                }
                if (groupedChanges.size > 1) {
                    stringResource(R.string.changes_detail_recorded_with_freqs_plural, groupedChanges.size, freqSuffix)
                } else {
                    stringResource(R.string.changes_detail_recorded_with_freqs_singular, freqSuffix)
                }
            }

            Text(
                text = headerText,
                style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))

            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
                groupedChanges.forEach { change ->
                    ChangeItemCard(change = change, filterState = filterState)
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(20.dp)))

            // Boutons d'action : Copier coordonnées et ouvrir fiche si possible
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
            ) {
                OutlinedButton(
                    onClick = {
                        val coords = "${point.latitude},${point.longitude}"
                        val clip = ClipData.newPlainText("GPS", coords)
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(clip)
                        Toast.makeText(context, context.getString(R.string.changes_detail_coords_copied, coords), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(sizing.component(12.dp))
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(sizing.component(18.dp)))
                    Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                    Text(stringResource(R.string.car_coordinates), fontSize = sizing.text(13.sp))
                }

                if (!point.supportId.isNullOrBlank() && onOpenSupportDetail != null) {
                    Button(
                        onClick = {
                            onOpenSupportDetail(point.supportId)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(sizing.component(12.dp))
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(sizing.component(18.dp)))
                        Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                        Text(stringResource(R.string.changes_action_support_sheet), fontSize = sizing.text(13.sp))
                    }
                }
            }
        }
    }
}

/**
 * Modèle regroupé pour présenter les évolutions de façon claire et sans doublons.
 */
data class GroupedChangeItem(
    val code: String,
    val category: String,
    val op: String?,
    val ops: List<String>?,
    val wasStatus: String?,
    val nowStatus: String?,
    val systems: List<String>,
    val movedMeters: Double?,
    val rawCount: Int,
    val distinctNowStatuses: List<String> = emptyList(),
    val distinctWasStatuses: List<String> = emptyList(),
    val matchesFilter: Boolean = true
)

private fun isActivationStatus(status: String?): Boolean {
    if (status == null) return false
    val s = status.lowercase()
    return s.contains("service") || s.contains("activ") || s.contains("opérat") || s.contains("operat") || s.contains("opǹrat")
}

private fun isDeactivationStatus(status: String?): Boolean {
    if (status == null) return false
    val s = status.lowercase()
    return s.contains("arrêt") || s.contains("arret") || s.contains("hors service") ||
        s.contains("supprim") || s.contains("désactiv") || s.contains("desactiv")
}

private fun detectChangeCategory(item: ChangeDetailItem): String {
    val isAct = (item.code == "STATUS_CHANGED" || item.code == "ACTIVATION") && isActivationStatus(item.nowStatus)
    val isDeact = (item.code == "STATUS_CHANGED" || item.code == "EXTINCTION") && isDeactivationStatus(item.nowStatus)
    return when {
        item.code == "SITE_ADDED" -> "SITE_ADDED"
        item.code == "SITE_REMOVED" -> "SITE_REMOVED"
        isAct -> "ACTIVATION"
        isDeact -> "DEACTIVATION"
        item.code == "SYSTEM_ADDED" -> "SYSTEM_ADDED"
        item.code == "SYSTEM_REMOVED" -> "SYSTEM_REMOVED"
        item.code == "OPERATOR_ADDED" -> "OPERATOR_ADDED"
        item.code == "OPERATOR_REMOVED" -> "OPERATOR_REMOVED"
        item.code == "MOVED" -> "MOVED|${item.movedMeters ?: 0.0}"
        else -> "${item.code}|${item.wasStatus.orEmpty()}|${item.nowStatus.orEmpty()}"
    }
}

/**
 * Regroupe les évolutions qui partagent la même catégorie d'action et le même opérateur sur le site.
 */
fun groupChanges(
    changes: List<ChangeDetailItem>,
    filterState: ChangesFilterState = ChangesFilterState()
): List<GroupedChangeItem> {
    val map = linkedMapOf<String, MutableList<ChangeDetailItem>>()
    changes.forEach { item ->
        val cat = detectChangeCategory(item)
        val opKey = item.op?.trim()?.takeIf { it.isNotBlank() }?.let {
            OperatorColors.keyFor(it) ?: it.uppercase()
        } ?: item.ops.orEmpty().mapNotNull { raw ->
            raw.trim().takeIf { it.isNotBlank() }?.let { OperatorColors.keyFor(it) ?: it.uppercase() }
        }.distinct().sorted().joinToString(",")
        val itemMatches = ChangesFilterHelper.matchesChange(item, filterState)
        val key = "$cat|$opKey|$itemMatches"
        map.getOrPut(key) { mutableListOf() }.add(item)
    }

    return map.values.map { list ->
        val first = list.first()
        val cat = detectChangeCategory(first)
        val itemMatches = ChangesFilterHelper.matchesChange(first, filterState)
        val distinctSystems = mutableListOf<String>()
        val distinctNowStatuses = mutableListOf<String>()
        val distinctWasStatuses = mutableListOf<String>()

        list.forEach { item ->
            item.system?.trim()?.takeIf { it.isNotBlank() }?.let { if (!distinctSystems.contains(it)) distinctSystems.add(it) }
            item.systems?.forEach { s ->
                val trimmed = s.trim()
                if (trimmed.isNotBlank() && !distinctSystems.contains(trimmed)) distinctSystems.add(trimmed)
            }
            item.nowStatus?.trim()?.takeIf { it.isNotBlank() }?.let { if (!distinctNowStatuses.contains(it)) distinctNowStatuses.add(it) }
            item.wasStatus?.trim()?.takeIf { it.isNotBlank() }?.let { if (!distinctWasStatuses.contains(it)) distinctWasStatuses.add(it) }
        }

        val sortedSystems = sortSystemsByConfig(distinctSystems)

        GroupedChangeItem(
            code = first.code,
            category = cat,
            op = first.op,
            ops = first.ops,
            wasStatus = first.wasStatus,
            nowStatus = first.nowStatus,
            systems = sortedSystems,
            movedMeters = first.movedMeters,
            rawCount = list.size,
            distinctNowStatuses = distinctNowStatuses,
            distinctWasStatuses = distinctWasStatuses,
            matchesFilter = itemMatches
        )
    }.sortedByDescending { it.matchesFilter }
}

/**
 * Trie les fréquences selon les préférences de l'utilisateur (Technologies et Fréquences : 5G -> 2G ou 2G -> 5G).
 */
fun sortSystemsByConfig(systems: List<String>): List<String> {
    val order = AppConfig.resolveOrderForScreen(ScreenPageTarget.MAP)
    val technoOrder = AppConfig.siteTechnoOrder.value.ifEmpty {
        TechFrequencyOrderHelper.technologiesOrder(order)
    }
    val freqOrder5G = AppConfig.siteFreqOrder5G.value.ifEmpty {
        TechFrequencyOrderHelper.frequenciesOrder5G(order)
    }
    val freqOrder4G = AppConfig.siteFreqOrder4G.value.ifEmpty {
        TechFrequencyOrderHelper.frequenciesOrder4G(order)
    }
    val freqOrder3G = AppConfig.siteFreqOrder3G.value.ifEmpty {
        TechFrequencyOrderHelper.frequenciesOrder3G(order)
    }
    val freqOrder2G = AppConfig.siteFreqOrder2G.value.ifEmpty {
        TechFrequencyOrderHelper.frequenciesOrder2G(order)
    }

    fun extractTech(sys: String): String {
        val upper = sys.uppercase()
        return when {
            upper.contains("5G") || upper.contains("NR") -> "5G"
            upper.contains("4G") || upper.contains("LTE") -> "4G"
            upper.contains("3G") || upper.contains("UMTS") -> "3G"
            upper.contains("2G") || upper.contains("GSM") -> "2G"
            else -> "FH"
        }
    }

    fun extractFreqNum(sys: String): Int {
        return ChangesFilterHelper.extractFreq(sys) ?: 0
    }

    return systems.sortedWith(
        compareBy(
            { sys ->
                val tech = extractTech(sys)
                val idx = technoOrder.indexOf(tech)
                if (idx != -1) idx else 999
            },
            { sys ->
                val tech = extractTech(sys)
                val freqDigits = ChangesFilterHelper.extractFreq(sys)?.toString().orEmpty()
                val orderList = when (tech) {
                    "5G" -> freqOrder5G
                    "4G" -> freqOrder4G
                    "3G" -> freqOrder3G
                    "2G" -> freqOrder2G
                    else -> emptyList()
                }
                val idx = orderList.indexOf(freqDigits)
                if (idx != -1) idx else 999
            },
            { sys ->
                val num = extractFreqNum(sys)
                if (order == TechFrequencyOrder.DESCENDING) -num else num
            },
            { sys -> sys }
        )
    )
}

@Composable
private fun ChangeItemCard(
    change: GroupedChangeItem,
    filterState: ChangesFilterState
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val isDimmed = !change.matchesFilter
    val opName = formatOpName(change.op)
    val opsNames = change.ops?.map { formatOpName(it) }?.joinToString(", ")

    val isActivation = change.category == "ACTIVATION" || (
        change.code == "STATUS_CHANGED" && isActivationStatus(change.nowStatus)
    )
    val isDeactivation = change.category == "DEACTIVATION" || (
        change.code == "STATUS_CHANGED" && isDeactivationStatus(change.nowStatus)
    )

    val defaultApproved = stringResource(R.string.changes_detail_status_approved_default)
    val defaultInService = stringResource(R.string.changes_detail_status_in_service_default)
    val statusTransitionText = remember(change, defaultApproved, defaultInService) {
        val wasText = if (change.distinctWasStatuses.isNotEmpty()) {
            change.distinctWasStatuses.joinToString(" / ")
        } else {
            change.wasStatus ?: defaultApproved
        }
        val nowText = if (change.distinctNowStatuses.isNotEmpty()) {
            change.distinctNowStatuses.joinToString(" / ")
        } else {
            change.nowStatus ?: defaultInService
        }
        "$wasText ➔ $nowText"
    }

    val (title, subtitle) = when {
        change.code == "SITE_ADDED" -> Pair(
            stringResource(R.string.changes_detail_site_added_title),
            opsNames ?: (if (opName.isNotBlank()) opName else stringResource(R.string.changes_detail_all_operators))
        )
        isActivation -> Pair(
            if (change.systems.size > 1) stringResource(R.string.changes_detail_activations_plural, change.systems.size) else stringResource(R.string.changes_detail_activation_singular),
            "$statusTransitionText${if (opName.isNotBlank()) " • $opName" else ""}"
        )
        isDeactivation -> Pair(
            if (change.systems.size > 1) stringResource(R.string.changes_detail_deactivations_plural, change.systems.size) else stringResource(R.string.changes_detail_deactivation_singular),
            "$statusTransitionText${if (opName.isNotBlank()) " • $opName" else ""}"
        )
        change.code == "STATUS_CHANGED" -> Pair(
            stringResource(R.string.changes_detail_status_changed_title),
            "$statusTransitionText${if (opName.isNotBlank()) " • $opName" else ""}"
        )
        change.code == "SYSTEM_ADDED" -> Pair(
            if (change.systems.size > 1) stringResource(R.string.changes_detail_systems_added_plural, change.systems.size) else stringResource(R.string.changes_detail_system_added_singular),
            if (opName.isNotBlank()) opName else if (change.systems.size > 1) stringResource(R.string.changes_detail_freqs_added) else stringResource(R.string.changes_detail_freq_added)
        )
        change.code == "OPERATOR_ADDED" -> Pair(
            if (change.ops != null && change.ops.size > 1) stringResource(R.string.changes_detail_operators_added) else stringResource(R.string.changes_detail_operator_added),
            if (opName.isNotBlank()) stringResource(R.string.changes_detail_op_on_support, opName) else if (change.ops != null && change.ops.size > 1) stringResource(R.string.changes_detail_ops_added_on_support) else stringResource(R.string.changes_detail_op_added_on_support)
        )
        change.code == "SITE_REMOVED" -> Pair(
            stringResource(R.string.changes_detail_site_removed_title),
            opsNames ?: (if (opName.isNotBlank()) opName else stringResource(R.string.changes_detail_removed_observatory))
        )
        change.code == "SYSTEM_REMOVED" -> Pair(
            if (change.systems.size > 1) stringResource(R.string.changes_detail_systems_removed_plural, change.systems.size) else stringResource(R.string.changes_detail_system_removed_singular),
            if (opName.isNotBlank()) opName else if (change.systems.size > 1) stringResource(R.string.changes_detail_freqs_removed) else stringResource(R.string.changes_detail_freq_removed)
        )
        change.code == "OPERATOR_REMOVED" -> Pair(
            if (change.ops != null && change.ops.size > 1) stringResource(R.string.changes_detail_operators_removed) else stringResource(R.string.changes_detail_operator_removed),
            if (opName.isNotBlank()) stringResource(R.string.changes_detail_op_no_longer_emits, opName) else if (change.ops != null && change.ops.size > 1) stringResource(R.string.changes_detail_ops_no_longer_emit) else stringResource(R.string.changes_detail_op_no_longer_emit_singular)
        )
        change.code == "MOVED" -> Pair(
            stringResource(R.string.changes_detail_moved_title),
            stringResource(R.string.changes_detail_moved_desc, change.movedMeters?.toInt() ?: 0)
        )
        else -> Pair(stringResource(R.string.changes_detail_other_title), change.code)
    }

    // Couleurs alignées avec celles de statut de la fiche site (FrequencyStatusPalette / SiteStatusCard)
    val titleColor = if (isDimmed) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
    } else when {
        isActivation -> FrequencyStatusPalette.InService // Vert (En service)
        isDeactivation || change.code == "SITE_REMOVED" || change.code == "SYSTEM_REMOVED" || change.code == "OPERATOR_REMOVED" -> Color(0xFFE53935) // Rouge (Suppression / Extinction / HS)
        change.code == "SITE_ADDED" || change.code == "SYSTEM_ADDED" || change.code == "OPERATOR_ADDED" -> FrequencyStatusPalette.Approved // Orange (Projet approuvé / Ajout)
        else -> MaterialTheme.colorScheme.onSurface
    }

    val iconRes = when {
        isActivation -> R.drawable.ic_change_activation
        isDeactivation || change.code == "SYSTEM_REMOVED" -> R.drawable.ic_change_deactivation
        change.code == "SITE_ADDED" || change.code == "SYSTEM_ADDED" -> R.drawable.ic_change_add
        change.code == "SITE_REMOVED" -> R.drawable.ic_change_remove
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDimmed) 0.25f else 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(12.dp))) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (iconRes != null) {
                    Box(
                        modifier = Modifier
                            .size(sizing.component(34.dp))
                            .clip(CircleShape)
                            .background(
                                if (isDimmed) {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = if (isDimmed) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            } else {
                                Color.Black
                            },
                            modifier = Modifier.size(sizing.component(20.dp))
                        )
                    }
                    Spacer(modifier = Modifier.width(sizing.spacing(10.dp)))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Spacer(modifier = Modifier.height(sizing.spacing(2.dp)))
                    Text(
                        text = subtitle,
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDimmed) 0.50f else 1f)
                    )
                }
            }

            // Fréquences concernées affichées sous forme de badges
            if (change.systems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                Text(
                    text = when {
                        isActivation -> if (change.systems.size > 1) stringResource(R.string.changes_detail_freqs_activated_label) else stringResource(R.string.changes_detail_freq_activated_label)
                        change.code == "SYSTEM_ADDED" -> if (change.systems.size > 1) stringResource(R.string.changes_detail_freqs_added_label) else stringResource(R.string.changes_detail_freq_added_label)
                        change.code == "SYSTEM_REMOVED" || isDeactivation -> if (change.systems.size > 1) stringResource(R.string.changes_detail_freqs_removed_label) else stringResource(R.string.changes_detail_freq_removed_label)
                        else -> if (change.systems.size > 1) stringResource(R.string.changes_detail_freqs_concerned_label) else stringResource(R.string.changes_detail_freq_concerned_label)
                    },
                    style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDimmed) 0.50f else 1f)
                )
                Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp)),
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    change.systems.forEach { sys ->
                        val sysDimmed = isDimmed || (!filterState.isDefault && !ChangesFilterHelper.matchesSystem(sys, filterState))
                        FrequencyBadge(sys = sys, op = change.op, isDimmed = sysDimmed)
                    }
                }
            }
        }
    }
}

@Composable
private fun FrequencyBadge(sys: String, op: String?, isDimmed: Boolean = false) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val key = OperatorColors.keyFor(op ?: "") ?: op ?: ""
    val spec = OperatorColors.specForKey(key)
    val color = spec?.let { Color(it.colorArgb) } ?: MaterialTheme.colorScheme.primary

    val bgColor = if (isDimmed) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    } else {
        color.copy(alpha = 0.12f)
    }
    val borderColor = if (isDimmed) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    } else {
        color.copy(alpha = 0.35f)
    }
    val textColor = if (isDimmed) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    } else {
        color
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = sys,
            style = sizing.textStyle(MaterialTheme.typography.labelSmall),
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = sizing.spacing(8.dp), vertical = sizing.spacing(3.dp))
        )
    }
}

private fun formatOpName(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val key = OperatorColors.keyFor(raw) ?: return raw
    return OperatorColors.specForKey(key)?.label ?: raw
}

