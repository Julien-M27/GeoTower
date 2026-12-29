package fr.geotower.ui.screens.stats

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import fr.geotower.data.AnfrRepository
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.ui.components.SecureScreenEffect
import fr.geotower.data.ActiveSupportRadioCounts
import fr.geotower.data.db.RadioStatRow
import fr.geotower.data.models.RadioFilterMasks
import fr.geotower.ui.components.GeoTowerBackTopBar
import androidx.compose.foundation.layout.Box
import fr.geotower.ui.components.PageScrollEdgeButtons
import fr.geotower.ui.components.geoTowerFadingEdge
import fr.geotower.ui.components.geoTowerLazyListFadingEdge
import fr.geotower.ui.components.pageScrollbar
import fr.geotower.utils.PageScrollPrefs
import fr.geotower.ui.navigation.ROOT_FALLBACK_ROUTE
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import fr.geotower.ui.screens.settings.StatsSettingsSheet
import fr.geotower.ui.screens.changes.ChangesMapEntryCard
import fr.geotower.ui.screens.changes.CHANGES_MAP_ROUTE
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.FrequencyFilterSelection
import fr.geotower.utils.MapFilterDefaults
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.OperatorRegion
import fr.geotower.utils.PowerProfile
import fr.geotower.utils.StatsDisplayMode
import fr.geotower.utils.StatsPreferences
import fr.geotower.utils.radioFrequencyLabel
import androidx.compose.ui.res.stringResource
import fr.geotower.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private const val STATS_FREQUENCIES_ROUTE = "stats/frequencies"
private const val CATEGORY_SUPPORT = "support"
private const val CATEGORY_TECH = "tech"
private const val CATEGORY_BAND = "band"
private const val ITEM_ALL = "ALL"

private data class StatisticsData(
    val supports: List<OperatorStatValue>,
    val supports2G: List<OperatorStatValue>,
    val supports3G: List<OperatorStatValue>,
    val supports4G: List<OperatorStatValue>,
    val supports5G: List<OperatorStatValue>
)

private data class FrequencyBandSpec(
    val frequencyId: String,
    val label: String,
    val mask: Int,
    val itemKey: String
)

private data class FrequencyBandStats(
    val frequencyId: String,
    val mask: Int,
    val title: String,
    @param:StringRes val descriptionRes: Int,
    val data: List<OperatorStatValue>
)

private data class OperatorStatsTarget(
    val id: String,
    val name: String,
    val colorKey: String,
    val queryNames: List<String>,
    @param:StringRes val regionSuffixRes: Int? = null,
    val allowLegacyFallback: Boolean = true
)

private data class StatsCardSpec(
    val blockId: String,
    val title: String,
    val description: String,
    val data: List<OperatorStatValue>,
    val techFilter: String? = null,
    val onClick: (() -> Unit)? = null
)

private data class StatCount(
    val totalCount: Int,
    val activeCount: Int
) {
    fun normalized(): StatCount = copy(activeCount = activeCount.coerceIn(0, totalCount.coerceAtLeast(0)))
}

private data class OperatorStatValue(
    val name: String,
    val colorKey: String,
    @param:StringRes val regionSuffixRes: Int? = null,
    val totalCount: Int,
    val activeCount: Int
)

internal object StatsCountryStore {
    val selectedCountry = mutableStateOf(fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value)
}

private object StatisticsScreenCache {
    var country: fr.geotower.data.db.DatabaseCountry? = null
    var data: StatisticsData? = null
}

private object FrequencyStatsScreenCache {
    var country: fr.geotower.data.db.DatabaseCountry? = null
    val dataByTech = mutableMapOf<String, List<FrequencyBandStats>>()
}

private fun statsFrequenciesRoute(tech: String): String = "$STATS_FREQUENCIES_ROUTE/$tech"

private fun normalizeTech(tech: String): String = tech.trim().uppercase(Locale.ROOT)

internal fun buildStatsMapFilterReference(
    operatorKey: String,
    tech: String?,
    bandMask: Int?,
    displayMode: StatsDisplayMode
): MapFilterDefaults.Reference {
    val factory = MapFilterDefaults.factoryReference()
    val normalizedTech = tech?.let(::normalizeTech)
    val baseFreq = factory.frequency

    val frequency = when (normalizedTech) {
        null -> baseFreq.copy(showFh = false)
        "2G" -> baseFreq.copy(
            show2G = true,
            show3G = false,
            show4G = false,
            show5G = false,
            showFh = false,
            f2G900 = bandMask == null || bandMask == RadioFilterMasks.BAND_2G_900,
            f2G1800 = bandMask == null || bandMask == RadioFilterMasks.BAND_2G_1800
        )
        "3G" -> baseFreq.copy(
            show2G = false,
            show3G = true,
            show4G = false,
            show5G = false,
            showFh = false,
            f3G900 = bandMask == null || bandMask == RadioFilterMasks.BAND_3G_900,
            f3G1900 = bandMask == null || bandMask == RadioFilterMasks.BAND_3G_1900,
            f3G2100 = bandMask == null || bandMask == RadioFilterMasks.BAND_3G_2100
        )
        "4G" -> baseFreq.copy(
            show2G = false,
            show3G = false,
            show4G = true,
            show5G = false,
            showFh = false,
            f4G600 = bandMask == null || bandMask == RadioFilterMasks.BAND_4G_600,
            f4G700 = bandMask == null || bandMask == RadioFilterMasks.BAND_4G_700,
            f4G800 = bandMask == null || bandMask == RadioFilterMasks.BAND_4G_800,
            f4G900 = bandMask == null || bandMask == RadioFilterMasks.BAND_4G_900,
            f4G1800 = bandMask == null || bandMask == RadioFilterMasks.BAND_4G_1800,
            f4G2100 = bandMask == null || bandMask == RadioFilterMasks.BAND_4G_2100,
            f4G2300 = bandMask == null || bandMask == RadioFilterMasks.BAND_4G_2300,
            f4G2600 = bandMask == null || bandMask == RadioFilterMasks.BAND_4G_2600,
            f4G3500 = bandMask == null || bandMask == RadioFilterMasks.BAND_4G_3500
        )
        "5G" -> baseFreq.copy(
            show2G = false,
            show3G = false,
            show4G = false,
            show5G = true,
            showFh = false,
            f5G600 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_600,
            f5G700 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_700,
            f5G850 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_850,
            f5G1400 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_1400,
            f5G1900 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_1900,
            f5G2000 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_2000,
            f5G2100 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_2100,
            f5G2600 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_2600,
            f5G3500 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_3500,
            f5G3800 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_3800,
            f5G4200 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_4200,
            f5G26000 = bandMask == null || bandMask == RadioFilterMasks.BAND_5G_26000
        )
        else -> baseFreq.copy(showFh = false)
    }

    return factory.copy(
        operatorKeys = setOf(operatorKey),
        frequency = frequency,
        showSitesInService = true,
        showSitesOutOfService = true,
        showProjectSites = displayMode != StatsDisplayMode.Active
    )
}

private fun techMaskForStatsTech(tech: String?): Int = when (tech?.let(::normalizeTech)) {
    "2G" -> 1
    "3G" -> 2
    "4G" -> 4
    "5G" -> 8
    else -> 0
}

private fun regionModeForStat(
    country: fr.geotower.data.db.DatabaseCountry,
    stat: OperatorStatValue
): Int {
    if (country != fr.geotower.data.db.DatabaseCountry.FR) return 0
    if (stat.regionSuffixRes != null) return 1
    return if (OperatorColors.specForKey(stat.colorKey)?.region == OperatorRegion.METRO) 2 else 1
}

private fun formatStatsDetailSummary(
    context: Context,
    stat: OperatorStatValue,
    scopeLabel: String,
    displayMode: StatsDisplayMode
): String {
    val operatorLabel = stat.regionSuffixRes?.let { suffixRes ->
        context.getString(
            R.string.appstrings_operator_display_with_region,
            stat.name,
            context.getString(suffixRes)
        )
    } ?: stat.name
    val countLabel = when (displayMode) {
        StatsDisplayMode.Sites -> stat.totalCount.toString()
        StatsDisplayMode.Active -> stat.activeCount.toString()
        StatsDisplayMode.Both -> if (stat.totalCount == 0) "0" else "${stat.activeCount.coerceIn(0, stat.totalCount)}/${stat.totalCount}"
    }
    return "$operatorLabel • $scopeLabel • $countLabel"
}

private suspend fun openMapForStat(
    context: Context,
    prefs: android.content.SharedPreferences,
    navController: NavController,
    repository: AnfrRepository,
    country: fr.geotower.data.db.DatabaseCountry,
    stat: OperatorStatValue,
    scopeLabel: String,
    tech: String?,
    bandMask: Int?,
    displayMode: StatsDisplayMode,
    onOpenStatsMap: ((String) -> Unit)? = null
) {
    fr.geotower.data.db.DatabaseCountryStore.setActive(context, country)
    val densestLocation = repository.getDensestOperatorLocation(
        operatorKey = stat.colorKey,
        techMask = techMaskForStatsTech(tech),
        bandMask = bandMask ?: 0,
        activeOnly = displayMode == StatsDisplayMode.Active,
        regionMode = regionModeForStat(country, stat)
    )
    val targetLat = densestLocation?.first ?: country.defaultMapLat
    val targetLon = densestLocation?.second ?: country.defaultMapLon
    val targetZoom = if (densestLocation != null) 8.5 else country.defaultMapZoom

    fr.geotower.data.db.DatabaseCountryStore.requestMapViewportForCountry(
        context = context,
        country = country,
        lat = targetLat,
        lon = targetLon,
        zoom = targetZoom
    )
    val reference = buildStatsMapFilterReference(
        operatorKey = stat.colorKey,
        tech = tech,
        bandMask = bandMask,
        displayMode = displayMode
    )
    val sessionId = java.util.UUID.randomUUID().toString()
    val summaryLabel = formatStatsDetailSummary(
        context = context,
        stat = stat,
        scopeLabel = scopeLabel,
        displayMode = displayMode
    )
    MapFilterDefaults.beginTemporarySession(sessionId, prefs, reference, label = summaryLabel)
    if (onOpenStatsMap != null) {
        onOpenStatsMap(sessionId)
    } else {
        navController.navigate("map?statsFilterId=${android.net.Uri.encode(sessionId)}") {
            launchSingleTop = true
        }
    }
}

private fun operatorDisplayOrder(defaultOp: String): List<String> {
    val displayOrder = mutableListOf<String>()
    OperatorColors.keyFor(defaultOp)?.let { displayOrder.add(it) }
    OperatorColors.orderedKeys.forEach { if (!displayOrder.contains(it)) displayOrder.add(it) }
    return displayOrder
}

private fun operatorQueryNames(operatorKey: String): List<String> {
    val spec = OperatorColors.specForKey(operatorKey) ?: return listOf(operatorKey)
    return (spec.aliases + spec.label + spec.key)
        .map { it.trim().uppercase(Locale.ROOT) }
        .filter { it.isNotBlank() }
        .distinct()
}

private fun overseasStatsOperatorName(operatorKey: String): String = "${operatorKey}_OVERSEAS"

private fun operatorStatsTargets(
    defaultOp: String,
    country: fr.geotower.data.db.DatabaseCountry = fr.geotower.data.db.DatabaseCountry.FR
): List<OperatorStatsTarget> {
    val isCanada = country == fr.geotower.data.db.DatabaseCountry.CA
    return operatorDisplayOrder(defaultOp).flatMap { operatorKey ->
        val spec = OperatorColors.specForKey(operatorKey) ?: return@flatMap emptyList()
        if (isCanada && spec.region != OperatorRegion.CANADA) return@flatMap emptyList()
        if (!isCanada && spec.region == OperatorRegion.CANADA) return@flatMap emptyList()
        val queryNames = operatorQueryNames(operatorKey)
        if (spec.region == OperatorRegion.METRO) {
            listOf(
                OperatorStatsTarget(
                    id = "${spec.key}_METRO",
                    name = spec.label,
                    colorKey = spec.key,
                    queryNames = queryNames
                ),
                OperatorStatsTarget(
                    id = "${spec.key}_OVERSEAS",
                    name = spec.label,
                    colorKey = spec.key,
                    queryNames = listOf(overseasStatsOperatorName(spec.key)),
                    regionSuffixRes = R.string.appstrings_operator_region_overseas,
                    allowLegacyFallback = false
                )
            )
        } else {
            listOf(
                OperatorStatsTarget(
                    id = spec.key,
                    name = spec.label,
                    colorKey = spec.key,
                    queryNames = queryNames,
                    allowLegacyFallback = !isCanada
                )
            )
        }
    }
}

private fun statsKey(category: String, itemKey: String): String = "$category|$itemKey"

private fun formatOperatorData(map: Map<String, StatCount>, targets: List<OperatorStatsTarget>): List<OperatorStatValue> {
    val rows = targets.map { target ->
        val count = (map[target.id] ?: StatCount(0, 0)).normalized()
        OperatorStatValue(
            name = target.name,
            colorKey = target.colorKey,
            regionSuffixRes = target.regionSuffixRes,
            totalCount = count.totalCount,
            activeCount = count.activeCount
        )
    }
    return rows
        .filter { it.totalCount > 0 || it.activeCount > 0 }
        .ifEmpty { rows.filter { it.regionSuffixRes == null } }
}

private fun statCount(rows: List<RadioStatRow>, category: String, itemKey: String): StatCount {
    val row = rows.firstOrNull {
        it.category.equals(category, ignoreCase = true) &&
            it.itemKey.equals(itemKey, ignoreCase = true)
    }
    return StatCount(
        totalCount = row?.totalCount ?: 0,
        activeCount = row?.activeCount ?: 0
    ).normalized()
}

private fun frequencyBandsForTech(
    tech: String,
    isCanada: Boolean = false
): List<FrequencyBandSpec> {
    if (isCanada) {
        return when (normalizeTech(tech)) {
            "2G" -> listOf(
                FrequencyBandSpec("850", "850 MHz", RadioFilterMasks.BAND_2G_900, "2G|850"),
                FrequencyBandSpec("1900", "1900 MHz", RadioFilterMasks.BAND_2G_1800, "2G|1900")
            )
            "3G" -> listOf(
                FrequencyBandSpec("850", "850 MHz", RadioFilterMasks.BAND_3G_900, "3G|850"),
                FrequencyBandSpec("1900", "1900 MHz", RadioFilterMasks.BAND_3G_1900, "3G|1900"),
                FrequencyBandSpec("2100", "2100 MHz (AWS)", RadioFilterMasks.BAND_3G_2100, "3G|2100")
            )
            "4G" -> listOf(
                FrequencyBandSpec("600", "600 MHz", RadioFilterMasks.BAND_4G_600, "4G|600"),
                FrequencyBandSpec("700", "700 MHz", RadioFilterMasks.BAND_4G_700, "4G|700"),
                FrequencyBandSpec("850", "850 MHz", RadioFilterMasks.BAND_4G_800, "4G|850"),
                FrequencyBandSpec("1900", "1900 MHz (PCS)", RadioFilterMasks.BAND_4G_1800, "4G|1900"),
                FrequencyBandSpec("2100", "2100 MHz (AWS)", RadioFilterMasks.BAND_4G_2100, "4G|2100"),
                FrequencyBandSpec("2300", "2300 MHz (WCS)", RadioFilterMasks.BAND_4G_2300, "4G|2300"),
                FrequencyBandSpec("2600", "2600 MHz (BRS)", RadioFilterMasks.BAND_4G_2600, "4G|2600"),
                FrequencyBandSpec("3500", "3500 MHz", RadioFilterMasks.BAND_4G_3500, "4G|3500")
            )
            "5G" -> listOf(
                FrequencyBandSpec("600", "600 MHz", RadioFilterMasks.BAND_5G_600, "5G|600"),
                FrequencyBandSpec("700", "700 MHz", RadioFilterMasks.BAND_5G_700, "5G|700"),
                FrequencyBandSpec("850", "850 MHz", RadioFilterMasks.BAND_5G_850, "5G|850"),
                FrequencyBandSpec("1900", "1900 MHz (PCS)", RadioFilterMasks.BAND_5G_1900, "5G|1900"),
                FrequencyBandSpec("2000", "2000 MHz (AWS-4)", RadioFilterMasks.BAND_5G_2000, "5G|2000"),
                FrequencyBandSpec("2100", "2100 MHz (AWS)", RadioFilterMasks.BAND_5G_2100, "5G|2100"),
                FrequencyBandSpec("2600", "2600 MHz (BRS)", RadioFilterMasks.BAND_5G_2600, "5G|2600"),
                FrequencyBandSpec("3500", "3500 MHz", RadioFilterMasks.BAND_5G_3500, "5G|3500"),
                FrequencyBandSpec("3800", "3800 MHz", RadioFilterMasks.BAND_5G_3800, "5G|3800"),
                FrequencyBandSpec("26000", radioFrequencyLabel(26000), RadioFilterMasks.BAND_5G_26000, "5G|26000")
            )
            else -> emptyList()
        }
    }
    return when (normalizeTech(tech)) {
        "2G" -> listOf(
            FrequencyBandSpec("900", "900 MHz", RadioFilterMasks.BAND_2G_900, "2G|900"),
            FrequencyBandSpec("1800", "1800 MHz", RadioFilterMasks.BAND_2G_1800, "2G|1800")
        )
        "3G" -> listOf(
            FrequencyBandSpec("900", "900 MHz", RadioFilterMasks.BAND_3G_900, "3G|900"),
            FrequencyBandSpec("2100", "2100 MHz", RadioFilterMasks.BAND_3G_2100, "3G|2100")
        )
        "4G" -> listOf(
            FrequencyBandSpec("700", "700 MHz", RadioFilterMasks.BAND_4G_700, "4G|700"),
            FrequencyBandSpec("800", "800 MHz", RadioFilterMasks.BAND_4G_800, "4G|800"),
            FrequencyBandSpec("900", "900 MHz", RadioFilterMasks.BAND_4G_900, "4G|900"),
            FrequencyBandSpec("1800", "1800 MHz", RadioFilterMasks.BAND_4G_1800, "4G|1800"),
            FrequencyBandSpec("2100", "2100 MHz", RadioFilterMasks.BAND_4G_2100, "4G|2100"),
            FrequencyBandSpec("2600", "2600 MHz", RadioFilterMasks.BAND_4G_2600, "4G|2600")
        )
        "5G" -> listOf(
            FrequencyBandSpec("3500", "3500 MHz", RadioFilterMasks.BAND_5G_3500, "5G|3500"),
            FrequencyBandSpec("2100", "2100 MHz", RadioFilterMasks.BAND_5G_2100, "5G|2100"),
            FrequencyBandSpec("700", "700 MHz", RadioFilterMasks.BAND_5G_700, "5G|700"),
            FrequencyBandSpec("1400", radioFrequencyLabel(1400), RadioFilterMasks.BAND_5G_1400, "5G|1400"),
            FrequencyBandSpec("4200", radioFrequencyLabel(4200), RadioFilterMasks.BAND_5G_4200, "5G|4200"),
            FrequencyBandSpec("26000", radioFrequencyLabel(26000), RadioFilterMasks.BAND_5G_26000, "5G|26000")
        )
        else -> emptyList()
    }
}

private fun visibleFrequencyStats(
    prefs: android.content.SharedPreferences,
    tech: String,
    stats: List<FrequencyBandStats>,
    isCanada: Boolean = false
): List<FrequencyBandStats> {
    if (isCanada) return stats
    val statsByFrequency = stats.associateBy { it.frequencyId }
    return StatsPreferences.statsFrequencyOrder(prefs, tech)
        .mapNotNull { frequencyId -> statsByFrequency[frequencyId] }
        .filter { band -> StatsPreferences.isStatsFrequencyVisible(prefs, tech, band.frequencyId) }
}

@Composable
private fun frequencyDetailTitle(tech: String): String {
    val normalizedTech = normalizeTech(tech)
    return if (frequencyBandsForTech(normalizedTech).isEmpty()) {
        stringResource(R.string.appstrings_stats_frequency_detail_title)
    } else {
        stringResource(R.string.appstrings_stats_frequency_detail_title_for, normalizedTech)
    }
}

private suspend fun loadStatisticsData(
    repository: AnfrRepository,
    defaultOp: String,
    country: fr.geotower.data.db.DatabaseCountry
): StatisticsData = withContext(Dispatchers.IO) {
    val totalMap = mutableMapOf<String, StatCount>()
    val counts2GMap = mutableMapOf<String, StatCount>()
    val counts3GMap = mutableMapOf<String, StatCount>()
    val counts4GMap = mutableMapOf<String, StatCount>()
    val counts5GMap = mutableMapOf<String, StatCount>()
    val targets = operatorStatsTargets(defaultOp, country)

    for (target in targets) {
        val currentStats = repository.getCurrentRadioStatsByOperator(target.queryNames, country)
        if (currentStats.isNotEmpty()) {
            totalMap[target.id] = statCount(currentStats, CATEGORY_SUPPORT, ITEM_ALL)
            counts2GMap[target.id] = statCount(currentStats, CATEGORY_TECH, "2G")
            counts3GMap[target.id] = statCount(currentStats, CATEGORY_TECH, "3G")
            counts4GMap[target.id] = statCount(currentStats, CATEGORY_TECH, "4G")
            counts5GMap[target.id] = statCount(currentStats, CATEGORY_TECH, "5G")
        } else if (target.allowLegacyFallback) {
            val activeCounts = repository.getActiveSupportRadioCountsByOperator(target.queryNames)
            totalMap[target.id] = StatCount(
                totalCount = repository.getUniqueSupportCountByOperator(target.queryNames),
                activeCount = repository.getActiveUniqueSupportCountByOperator(target.queryNames)
            )
            counts2GMap[target.id] = StatCount(
                totalCount = repository.get2GSupportCountByOperator(target.queryNames),
                activeCount = activeCounts.techCounts["2G"] ?: 0
            )
            counts3GMap[target.id] = StatCount(
                totalCount = repository.get3GSupportCountByOperator(target.queryNames),
                activeCount = activeCounts.techCounts["3G"] ?: 0
            )
            counts4GMap[target.id] = StatCount(
                totalCount = repository.get4GSupportCountByOperator(target.queryNames),
                activeCount = activeCounts.techCounts["4G"] ?: 0
            )
            counts5GMap[target.id] = StatCount(
                totalCount = repository.get5GSupportCountByOperator(target.queryNames),
                activeCount = activeCounts.techCounts["5G"] ?: 0
            )
        } else {
            totalMap[target.id] = StatCount(0, 0)
            counts2GMap[target.id] = StatCount(0, 0)
            counts3GMap[target.id] = StatCount(0, 0)
            counts4GMap[target.id] = StatCount(0, 0)
            counts5GMap[target.id] = StatCount(0, 0)
        }
    }

    StatisticsData(
        supports = formatOperatorData(totalMap, targets),
        supports2G = formatOperatorData(counts2GMap, targets),
        supports3G = formatOperatorData(counts3GMap, targets),
        supports4G = formatOperatorData(counts4GMap, targets),
        supports5G = formatOperatorData(counts5GMap, targets)
    )
}

private suspend fun loadFrequencyStatsData(
    repository: AnfrRepository,
    defaultOp: String,
    tech: String,
    country: fr.geotower.data.db.DatabaseCountry
): List<FrequencyBandStats> = withContext(Dispatchers.IO) {
    val normalizedTech = normalizeTech(tech)
    val isCanada = country == fr.geotower.data.db.DatabaseCountry.CA
    val targets = operatorStatsTargets(defaultOp, country)
    val bands = frequencyBandsForTech(normalizedTech, isCanada = isCanada)
    val currentRowsByTarget = mutableMapOf<String, List<RadioStatRow>>()
    val activeCountsByTarget = mutableMapOf<String, ActiveSupportRadioCounts>()

    for (target in targets) {
        val currentStats = repository.getCurrentRadioStatsByOperator(target.queryNames, country)
        currentRowsByTarget[target.id] = currentStats
        if (currentStats.isEmpty() && target.allowLegacyFallback) {
            activeCountsByTarget[target.id] = repository.getActiveSupportRadioCountsByOperator(target.queryNames)
        }
    }

    val stats = bands.map { band ->
        val countsMap = mutableMapOf<String, StatCount>()

        for (target in targets) {
            val currentStats = currentRowsByTarget[target.id].orEmpty()
            countsMap[target.id] = if (currentStats.isNotEmpty()) {
                statCount(currentStats, CATEGORY_BAND, band.itemKey)
            } else if (!target.allowLegacyFallback) {
                StatCount(0, 0)
            } else {
                val activeCounts = activeCountsByTarget[target.id] ?: ActiveSupportRadioCounts(emptyMap(), emptyMap())
                StatCount(
                    totalCount = repository.getSupportCountByOperatorAndBand(target.queryNames, band.mask),
                    activeCount = activeCounts.bandCounts[band.itemKey] ?: 0
                )
            }
        }

        FrequencyBandStats(
            frequencyId = band.frequencyId,
            mask = band.mask,
            title = "$normalizedTech ${band.label}",
            descriptionRes = R.string.appstrings_stats_frequency_supports_desc,
            data = formatOperatorData(countsMap, targets)
        )
    }

    stats.filter { band -> band.data.any { it.totalCount > 0 || it.activeCount > 0 } }.ifEmpty { stats }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatisticsScreen(
    navController: NavController,
    repository: AnfrRepository,
    onOpenChangesMap: (() -> Unit)? = null,
    isChangesMapOpen: Boolean = false,
    onOpenStatsMap: ((String) -> Unit)? = null,
    onOpenDepartmentStats: (() -> Unit)? = null,
    isDepartmentStatsOpen: Boolean = false
) {
    SecureScreenEffect(RemoteFeatureFlags.SecureScreens.STATS)
    val themeMode by AppConfig.themeMode
    val isSystemDark = isSystemInDarkTheme()
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemDark)
    val defaultOp = AppConfig.defaultOperator.value
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE) }
    val coroutineScope = rememberCoroutineScope()
    val uiStyle = LocalGeoTowerUiStyle.current
    val sizing = uiStyle.sizing

    val mainBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.background
    val cardBgColor = MaterialTheme.colorScheme.surfaceVariant
    val selectedCountry by StatsCountryStore.selectedCountry
    val isCanadaStats = selectedCountry == fr.geotower.data.db.DatabaseCountry.CA
    val cachedStats = if (StatisticsScreenCache.country == selectedCountry) StatisticsScreenCache.data else null
    var displayMode by AppConfig.statsDisplayMode
    val effectiveDisplayMode = if (isCanadaStats) StatsDisplayMode.Active else displayMode
    var showStatsSettingsSheet by remember { mutableStateOf(false) }
    // Bloc visé par un appui long : le panneau défile jusqu'à sa ligne et la met en surbrillance.
    var settingsHighlightBlock by remember { mutableStateOf<String?>(null) }
    val onCustomizeBlock: (String) -> Unit = { blockId ->
        settingsHighlightBlock = blockId
        showStatsSettingsSheet = true
    }
    val statsSettingsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // --- ÉTAT DES DONNÉES ---
    var supportCounts by remember(selectedCountry) { mutableStateOf(cachedStats?.supports ?: emptyList()) }
    var support2GCounts by remember(selectedCountry) { mutableStateOf(cachedStats?.supports2G ?: emptyList()) }
    var support3GCounts by remember(selectedCountry) { mutableStateOf(cachedStats?.supports3G ?: emptyList()) }
    var support4GCounts by remember(selectedCountry) { mutableStateOf(cachedStats?.supports4G ?: emptyList()) }
    var support5GCounts by remember(selectedCountry) { mutableStateOf(cachedStats?.supports5G ?: emptyList()) }
    var isLoading by remember(selectedCountry) { mutableStateOf(cachedStats == null) }
    val safeBackNavigation = rememberSafeBackNavigation(navController, fallbackRoute = ROOT_FALLBACK_ROUTE)
    val lazyListState = rememberLazyListState()

    BackHandler(enabled = !isChangesMapOpen && !safeBackNavigation.isLocked) {
        safeBackNavigation.navigateBack()
    }

    LaunchedEffect(defaultOp, selectedCountry) {
        if (StatisticsScreenCache.country != selectedCountry || StatisticsScreenCache.data == null) {
            isLoading = true
        }

        val refreshedStats = loadStatisticsData(repository, defaultOp, selectedCountry)
        StatisticsScreenCache.country = selectedCountry
        StatisticsScreenCache.data = refreshedStats
        supportCounts = refreshedStats.supports
        support2GCounts = refreshedStats.supports2G
        support3GCounts = refreshedStats.supports3G
        support4GCounts = refreshedStats.supports4G
        support5GCounts = refreshedStats.supports5G
        isLoading = false
    }

    Scaffold(
        containerColor = mainBgColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GeoTowerBackTopBar(
                title = stringResource(R.string.appstrings_stats_title),
                onBack = { safeBackNavigation.navigateBack() },
                backgroundColor = mainBgColor,
                backEnabled = !safeBackNavigation.isLocked,
                showBackButton = !AppConfig.isBottomNavRootTab("stats"),
                actions = {
                    fr.geotower.ui.components.PageCustomizationHint(
                        page = fr.geotower.utils.PageScrollPrefs.STATS,
                        onOpenSettings = { settingsHighlightBlock = null; showStatsSettingsSheet = true }
                    ) {
                        IconButton(onClick = { settingsHighlightBlock = null; showStatsSettingsSheet = true }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = stringResource(R.string.appstrings_settings_title)
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        val cards = listOf(
            StatsCardSpec(
                blockId = "supports",
                title = stringResource(R.string.appstrings_stats_supports_title),
                description = stringResource(R.string.appstrings_stats_supports_desc),
                data = supportCounts,
                techFilter = null
            ),
            StatsCardSpec(
                blockId = "5G",
                title = stringResource(R.string.appstrings_stats5_g_title),
                description = stringResource(R.string.appstrings_stats5_g_desc),
                data = support5GCounts,
                techFilter = "5G",
                onClick = { navController.navigate(statsFrequenciesRoute("5G")) }
            ),
            StatsCardSpec(
                blockId = "4G",
                title = stringResource(R.string.appstrings_stats4_g_title),
                description = stringResource(R.string.appstrings_stats4_g_desc),
                data = support4GCounts,
                techFilter = "4G",
                onClick = { navController.navigate(statsFrequenciesRoute("4G")) }
            ),
            StatsCardSpec(
                blockId = "3G",
                title = stringResource(R.string.appstrings_stats3_g_title),
                description = stringResource(R.string.appstrings_stats3_g_desc),
                data = support3GCounts,
                techFilter = "3G",
                onClick = { navController.navigate(statsFrequenciesRoute("3G")) }
            ),
            StatsCardSpec(
                blockId = "2G",
                title = stringResource(R.string.appstrings_stats2_g_title),
                description = stringResource(R.string.appstrings_stats2_g_desc),
                data = support2GCounts,
                techFilter = "2G",
                onClick = { navController.navigate(statsFrequenciesRoute("2G")) }
            )
        ).associateBy { it.blockId }

        val visibleCards = StatsPreferences.statsBlockOrder(prefs)
            .mapNotNull { blockId -> cards[blockId] }
            .filter { card -> StatsPreferences.isStatsBlockVisible(prefs, card.blockId) }

        Box(modifier = Modifier.fillMaxSize().padding(padding).background(mainBgColor)) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .geoTowerLazyListFadingEdge(lazyListState)
                    .pageScrollbar(PageScrollPrefs.STATS, lazyListState)
            ) {
                item(key = "header_space") {
                    Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                }

                item(key = "country_selector") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = sizing.spacing(16.dp))
                            .padding(bottom = sizing.spacing(12.dp)),
                        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                    ) {
                        fr.geotower.data.db.DatabaseCountry.entries.forEach { countryOption ->
                            val isSelected = selectedCountry == countryOption
                            val label = when (countryOption) {
                                fr.geotower.data.db.DatabaseCountry.FR -> "France"
                                fr.geotower.data.db.DatabaseCountry.CA -> "Canada"
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (!isSelected) {
                                        StatsCountryStore.selectedCountry.value = countryOption
                                        fr.geotower.data.db.DatabaseCountryStore.requestMapViewportForCountry(context, countryOption)
                                    }
                                },
                                label = { Text(text = label, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (!isCanadaStats) {
                    item(key = "display_mode_selector") {
                        StatsDisplayModeSelector(
                            displayMode = displayMode,
                            onDisplayModeChange = { newMode ->
                                displayMode = newMode
                                prefs.edit().putString(StatsPreferences.PREF_DISPLAY_MODE, newMode.storageKey).apply()
                            },
                            bgColor = cardBgColor
                        )
                    }

                    if (!AppConfig.blockCommunityAndUpdates()) {
                        item(key = "changes_map_entry") {
                            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                            ChangesMapEntryCard(
                                bgColor = cardBgColor,
                                onClick = {
                                    if (onOpenChangesMap != null) {
                                        onOpenChangesMap()
                                    } else {
                                        navController.navigate(CHANGES_MAP_ROUTE)
                                    }
                                },
                                isSelected = isChangesMapOpen
                            )
                        }
                    }
                }

                item(key = "department_stats_entry") {
                    Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                    DepartmentStatsEntryCard(
                        bgColor = cardBgColor,
                        isCanada = isCanadaStats,
                        isSelected = isDepartmentStatsOpen,
                        onClick = {
                            if (onOpenDepartmentStats != null) {
                                onOpenDepartmentStats()
                            } else {
                                navController.navigate(DEPARTMENT_STATS_ROUTE)
                            }
                        }
                    )
                }

                items(
                    items = visibleCards,
                    key = { it.blockId }
                ) { card ->
                    fr.geotower.ui.components.CustomizableBlock(card.blockId, onCustomizeBlock, spacing = 0.dp) {
                        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                        StatCard(
                            title = card.title,
                            desc = card.description,
                            data = card.data,
                            isLoading = isLoading,
                            bgColor = cardBgColor,
                            displayMode = effectiveDisplayMode,
                            onClick = card.onClick,
                            onBarClick = { stat ->
                                coroutineScope.launch {
                                    openMapForStat(
                                        context = context,
                                        prefs = prefs,
                                        navController = navController,
                                        repository = repository,
                                        country = selectedCountry,
                                        stat = stat,
                                        scopeLabel = card.techFilter ?: card.title,
                                        tech = card.techFilter,
                                        bandMask = null,
                                        displayMode = effectiveDisplayMode,
                                        onOpenStatsMap = onOpenStatsMap
                                    )
                                }
                            }
                        )
                    }
                }

                item(key = "customization_footer") {
                    Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                    fr.geotower.ui.components.PageCustomizationFooter(
                        onClick = {
                            settingsHighlightBlock = null
                            showStatsSettingsSheet = true
                        },
                        modifier = Modifier.padding(horizontal = sizing.spacing(16.dp))
                    )
                }

                item(key = "bottom_space") {
                    val bottomSpace = fr.geotower.ui.components.geoTowerBottomContentPadding(
                        defaultBottomPadding = sizing.spacing(32.dp),
                        bottomBarExtraPadding = sizing.spacing(24.dp)
                    )
                    Spacer(modifier = Modifier.height(bottomSpace))
                }
            }
            PageScrollEdgeButtons(PageScrollPrefs.STATS, lazyListState)
        }
    }

    if (showStatsSettingsSheet) {
        StatsSettingsSheet(
            onDismiss = { showStatsSettingsSheet = false; settingsHighlightBlock = null },
            onBack = { showStatsSettingsSheet = false; settingsHighlightBlock = null },
            sheetState = statsSettingsSheetState,
            useOneUi = uiStyle.useOneUi,
            bubbleColor = uiStyle.bubbleColor,
            highlightBlockId = settingsHighlightBlock
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FrequencyStatsDetailScreen(
    navController: NavController,
    repository: AnfrRepository,
    tech: String,
    onOpenStatsMap: ((String) -> Unit)? = null
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val themeMode by AppConfig.themeMode
    val isSystemDark = isSystemInDarkTheme()
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemDark)
    val defaultOp = AppConfig.defaultOperator.value
    val normalizedTech = remember(tech) { normalizeTech(tech) }
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE) }
    val coroutineScope = rememberCoroutineScope()

    val mainBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.background
    val cardBgColor = MaterialTheme.colorScheme.surfaceVariant
    val selectedCountry by StatsCountryStore.selectedCountry
    val isCanadaStats = selectedCountry == fr.geotower.data.db.DatabaseCountry.CA
    val cachedStats = if (FrequencyStatsScreenCache.country == selectedCountry) {
        FrequencyStatsScreenCache.dataByTech[normalizedTech]
    } else {
        null
    }

    var displayMode by AppConfig.statsDisplayMode
    val effectiveDisplayMode = if (isCanadaStats) StatsDisplayMode.Active else displayMode
    var frequencyStats by remember(normalizedTech, selectedCountry) { mutableStateOf(cachedStats ?: emptyList()) }
    var isLoading by remember(normalizedTech, selectedCountry) { mutableStateOf(cachedStats == null) }
    val safeBackNavigation = rememberSafeBackNavigation(navController, fallbackRoute = "stats")
    val lazyListState = rememberLazyListState()

    BackHandler(enabled = !safeBackNavigation.isLocked) {
        safeBackNavigation.navigateBack()
    }

    LaunchedEffect(defaultOp, normalizedTech, selectedCountry) {
        if (FrequencyStatsScreenCache.country != selectedCountry) {
            FrequencyStatsScreenCache.country = selectedCountry
            FrequencyStatsScreenCache.dataByTech.clear()
        }
        if (FrequencyStatsScreenCache.dataByTech[normalizedTech] == null) {
            isLoading = true
        }

        val refreshedStats = loadFrequencyStatsData(repository, defaultOp, normalizedTech, selectedCountry)
        if (refreshedStats != FrequencyStatsScreenCache.dataByTech[normalizedTech]) {
            FrequencyStatsScreenCache.dataByTech[normalizedTech] = refreshedStats
            frequencyStats = refreshedStats
        }
        isLoading = false
    }

    fun updateDisplayMode(newMode: StatsDisplayMode) {
        displayMode = newMode
        prefs.edit().putString(StatsPreferences.PREF_DISPLAY_MODE, newMode.storageKey).apply()
    }

    Scaffold(
        containerColor = mainBgColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GeoTowerBackTopBar(
                title = frequencyDetailTitle(normalizedTech),
                onBack = { safeBackNavigation.navigateBack() },
                backgroundColor = mainBgColor,
                backEnabled = !safeBackNavigation.isLocked
            )
        }
    ) { padding ->
        val orderedFrequencyStats = visibleFrequencyStats(prefs, normalizedTech, frequencyStats, isCanada = isCanadaStats)

        Box(modifier = Modifier.fillMaxSize().padding(padding).background(mainBgColor)) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .geoTowerLazyListFadingEdge(lazyListState)
                    .pageScrollbar(PageScrollPrefs.STATS, lazyListState)
            ) {
                item(key = "header_space") {
                    Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                }

                if (!isCanadaStats) {
                    item(key = "display_mode_selector") {
                        StatsDisplayModeSelector(
                            displayMode = displayMode,
                            onDisplayModeChange = ::updateDisplayMode,
                            bgColor = cardBgColor
                        )
                    }
                }

                when {
                    isLoading && frequencyStats.isEmpty() -> {
                        item(key = "loading_card") {
                            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                            StatCard(
                                title = frequencyDetailTitle(normalizedTech),
                                desc = stringResource(R.string.appstrings_stats_frequency_detail_loading_desc),
                                data = emptyList(),
                                isLoading = true,
                                bgColor = cardBgColor,
                                displayMode = effectiveDisplayMode
                            )
                        }
                    }
                    orderedFrequencyStats.isEmpty() -> {
                        item(key = "empty_card") {
                            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = cardBgColor.copy(alpha = 0.58f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = sizing.spacing(16.dp))
                            ) {
                                Text(
                                    text = stringResource(R.string.appstrings_stats_no_frequency_available_for, normalizedTech),
                                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                                    modifier = Modifier.padding(sizing.spacing(16.dp)),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    else -> {
                        items(
                            items = orderedFrequencyStats,
                            key = { it.frequencyId }
                        ) { band ->
                            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                            StatCard(
                                title = band.title,
                                desc = stringResource(band.descriptionRes),
                                data = band.data,
                                isLoading = false,
                                bgColor = cardBgColor,
                                displayMode = effectiveDisplayMode,
                                onBarClick = { stat ->
                                    coroutineScope.launch {
                                        openMapForStat(
                                            context = context,
                                            prefs = prefs,
                                            navController = navController,
                                            repository = repository,
                                            country = selectedCountry,
                                            stat = stat,
                                            scopeLabel = band.title,
                                            tech = normalizedTech,
                                            bandMask = band.mask,
                                            displayMode = effectiveDisplayMode,
                                            onOpenStatsMap = onOpenStatsMap
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                item(key = "bottom_space") {
                    Spacer(
                        modifier = Modifier.height(
                            fr.geotower.ui.components.geoTowerBottomContentPadding(
                                defaultBottomPadding = sizing.spacing(32.dp)
                            )
                        )
                    )
                }
            }
            PageScrollEdgeButtons(PageScrollPrefs.STATS, lazyListState)
        }
    }
}

@Composable
private fun statsDisplayModeLabel(mode: StatsDisplayMode): String {
    return when (mode) {
        StatsDisplayMode.Sites -> stringResource(R.string.appstrings_declared_sites_label)
        StatsDisplayMode.Active -> stringResource(R.string.appstrings_active_sites_label)
        StatsDisplayMode.Both -> stringResource(R.string.appstrings_active_declared_sites_label)
    }
}

@Composable
private fun StatsDisplayModeSelector(
    displayMode: StatsDisplayMode,
    onDisplayModeChange: (StatsDisplayMode) -> Unit,
    bgColor: Color
) {
    val chipScrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor.copy(alpha = 0.58f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sizing.spacing(16.dp))
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp))) {
            Text(
                text = stringResource(R.string.appstrings_stats_display_mode_title),
                style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(chipScrollState)
                    .padding(top = sizing.spacing(10.dp)),
                horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
            ) {
                StatsDisplayMode.values().forEach { mode ->
                    StatsDisplayModeChip(
                        label = statsDisplayModeLabel(mode),
                        selected = displayMode == mode,
                        onClick = { onDisplayModeChange(mode) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsDisplayModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    }
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.22f)
    }
    val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.clip(shape)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = sizing.spacing(14.dp), vertical = sizing.spacing(8.dp)),
            style = sizing.textStyle(MaterialTheme.typography.labelLarge),
            fontWeight = FontWeight.Bold,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatCard(
    title: String,
    desc: String,
    data: List<OperatorStatValue>,
    isLoading: Boolean,
    bgColor: Color,
    displayMode: StatsDisplayMode,
    onClick: (() -> Unit)? = null,
    onBarClick: ((OperatorStatValue) -> Unit)? = null
) {
    val cardShape = RoundedCornerShape(20.dp)
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = sizing.spacing(16.dp))
    val cardColors = CardDefaults.cardColors(containerColor = bgColor.copy(alpha = 0.58f))
    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp))) {
            Text(text = title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
            Text(text = desc, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(sizing.spacing(18.dp)))
            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(sizing.component(220.dp)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LoadingIndicator(
                            modifier = Modifier.size(sizing.component(48.dp)),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                        Text(
                            text = stringResource(R.string.appstrings_stats_loading_title),
                            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                SupportBarChart(data = data, displayMode = displayMode, onBarClick = onBarClick)
            }
        }
    }

    val clickAction = onClick
    if (clickAction != null && !isLoading) {
        Card(
            onClick = clickAction,
            shape = cardShape,
            colors = cardColors,
            modifier = cardModifier
        ) {
            content()
        }
    } else {
        Card(
            shape = cardShape,
            colors = cardColors,
            modifier = cardModifier
        ) {
            content()
        }
    }
}

@Composable
private fun SupportBarChart(
    data: List<OperatorStatValue>,
    displayMode: StatsDisplayMode,
    onBarClick: ((OperatorStatValue) -> Unit)? = null
) {
    fun displayCount(stat: OperatorStatValue): Int {
        return when (displayMode) {
            StatsDisplayMode.Sites -> stat.totalCount
            StatsDisplayMode.Active -> stat.activeCount
            StatsDisplayMode.Both -> stat.totalCount
        }
    }

    val maxCount = remember(data, displayMode) {
        (data.maxOfOrNull(::displayCount) ?: 0).coerceAtLeast(1)
    }
    val rows = remember(data, displayMode) {
        data.sortedWith(compareByDescending<OperatorStatValue> { displayCount(it) }.thenBy { it.name }.thenBy { it.regionSuffixRes ?: 0 })
    }
    val chartScrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(chartScrollState)
            .padding(top = sizing.spacing(4.dp), bottom = sizing.spacing(2.dp)),
        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(14.dp)),
        verticalAlignment = Alignment.Bottom
    ) {
        rows.forEach { stat ->
            val barColor = Color(OperatorColors.colorArgbForKey(stat.colorKey))
            val targetFraction = (displayCount(stat).toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
            val operatorName = stat.regionSuffixRes?.let { suffixRes ->
                stringResource(
                    R.string.appstrings_operator_display_with_region,
                    stat.name,
                    stringResource(suffixRes)
                )
            } ?: stat.name

            OperatorStatBar(
                operatorName = operatorName,
                totalCount = stat.totalCount,
                activeCount = stat.activeCount,
                fraction = targetFraction,
                color = barColor,
                displayMode = displayMode,
                onClick = onBarClick?.let { callback -> { callback(stat) } }
            )
        }
    }
}

@Composable
private fun OperatorStatBar(
    operatorName: String,
    totalCount: Int,
    activeCount: Int,
    fraction: Float,
    color: Color,
    displayMode: StatsDisplayMode,
    onClick: (() -> Unit)? = null
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val chartHeight = sizing.component(174.dp)
    val primaryCount = when (displayMode) {
        StatsDisplayMode.Sites -> totalCount
        StatsDisplayMode.Active -> activeCount
        StatsDisplayMode.Both -> totalCount
    }
    val primaryBarHeight = when {
        primaryCount <= 0 -> 0.dp
        else -> (chartHeight * fraction).coerceAtLeast(sizing.component(8.dp))
    }
    val activeFraction = if (totalCount > 0) {
        activeCount.toFloat().coerceAtLeast(0f) / totalCount.toFloat()
    } else {
        0f
    }.coerceIn(0f, 1f)
    val activeBarHeight = primaryBarHeight * activeFraction
    val countText = when (displayMode) {
        StatsDisplayMode.Sites -> totalCount.toString()
        StatsDisplayMode.Active -> activeCount.toString()
        StatsDisplayMode.Both -> if (totalCount == 0) "0" else "${activeCount.coerceIn(0, totalCount)}/$totalCount"
    }

    val animatedScale by animateFloatAsState(
        targetValue = if (primaryCount > 0) 1f else 0f,
        animationSpec = if (PowerProfile.isEcoPlus) snap() else tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "statsBarScale"
    )

    Column(
        modifier = Modifier
            .width(sizing.component(176.dp))
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .height(chartHeight)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .width(sizing.component(46.dp))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f))
            )
            Box(
                modifier = Modifier
                    .width(sizing.component(46.dp))
                    .height(primaryBarHeight)
                    .graphicsLayer {
                        scaleY = animatedScale
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                    .background(if (displayMode == StatsDisplayMode.Active) color else color.copy(alpha = 0.36f))
            )
            if (displayMode == StatsDisplayMode.Both) {
                Box(
                    modifier = Modifier
                        .width(sizing.component(46.dp))
                        .height(activeBarHeight)
                        .graphicsLayer {
                            scaleY = animatedScale
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        }
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                        .background(color)
                )
            }
        }

        Spacer(modifier = Modifier.height(sizing.spacing(10.dp)))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.64f),
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth().heightIn(min = sizing.component(if (displayMode == StatsDisplayMode.Both) 70.dp else 52.dp))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = sizing.spacing(10.dp), vertical = sizing.spacing(8.dp)),
                horizontalAlignment = Alignment.Start
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(sizing.component(10.dp))
                            .clip(RoundedCornerShape(3.dp))
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                    Text(
                        text = operatorName,
                        modifier = Modifier.weight(1f),
                        style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (displayMode == StatsDisplayMode.Both) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (displayMode != StatsDisplayMode.Both) {
                        Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                        StatCountBadge(countText = countText, color = color)
                    }
                }

                if (displayMode == StatsDisplayMode.Both) {
                    Spacer(modifier = Modifier.height(sizing.spacing(6.dp)))
                    StatCountBadge(
                        countText = countText,
                        color = color,
                        modifier = Modifier.padding(start = sizing.spacing(18.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCountBadge(
    countText: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        contentColor = color,
        modifier = modifier
    ) {
        Text(
            text = countText,
            modifier = Modifier.padding(horizontal = sizing.spacing(8.dp), vertical = sizing.spacing(3.dp)),
            style = sizing.textStyle(MaterialTheme.typography.labelMedium),
            fontWeight = FontWeight.Black,
            softWrap = false
        )
    }
}
