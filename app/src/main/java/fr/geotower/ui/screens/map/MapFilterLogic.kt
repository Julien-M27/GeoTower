package fr.geotower.ui.screens.map

import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.SiteHsEntity
import fr.geotower.data.models.isDeclaredActive
import fr.geotower.utils.AppConfig
import fr.geotower.utils.FrequencyFilterSelection
import fr.geotower.utils.MapFilterDefaults
import fr.geotower.utils.MobileTechnologyOnly
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.ScreenPageTarget
import fr.geotower.utils.TechFrequencyOrder
import fr.geotower.utils.TechFrequencyOrderHelper

internal const val HS_OPERATOR_WILDCARD = "*"
private const val MAP_ACTIVE_FILTER_LIST_LIMIT = 3

internal fun normalizedAnfrId(value: String): String {
    val trimmed = value.trim()
    return trimmed.toLongOrNull()?.toString() ?: trimmed
}

internal fun extractOperatorKeys(value: String?): List<String> {
    return OperatorColors.keysFor(value)
}

internal fun buildHsOperatorMap(sitesHs: List<SiteHsEntity>): Map<String, Set<String>> {
    val result = mutableMapOf<String, MutableSet<String>>()

    sitesHs.forEach { hs ->
        val id = normalizedAnfrId(hs.idAnfr)
        if (id.isBlank()) return@forEach

        val parsedOperators = extractOperatorKeys(hs.operateur)
        val operators = if (parsedOperators.isEmpty()) listOf(HS_OPERATOR_WILDCARD) else parsedOperators
        result.getOrPut(id) { mutableSetOf() }.addAll(operators)
    }

    return result
}

internal fun isOperatorSelected(
    operatorKey: String,
    selectedOperatorKeys: Set<String>
): Boolean {
    return operatorKey in selectedOperatorKeys
}

internal fun isOperatorDeclaredHs(
    antenna: LocalisationEntity,
    operatorKey: String,
    hsOperatorMap: Map<String, Set<String>>
): Boolean {
    val hsOperators = hsOperatorMap[normalizedAnfrId(antenna.idAnfr)] ?: return false
    return HS_OPERATOR_WILDCARD in hsOperators || operatorKey in hsOperators
}

internal fun visibleOperatorKeysForAntenna(
    antenna: LocalisationEntity,
    hsOperatorMap: Map<String, Set<String>>,
    showSitesInService: Boolean,
    showSitesOutOfService: Boolean,
    showProjectSites: Boolean,
    selectedOperatorKeys: Set<String>
): List<String> {
    val isProjectSite = !antenna.isDeclaredActive()
    return extractOperatorKeys(antenna.operateur).filter { operatorKey ->
        if (!isOperatorSelected(operatorKey, selectedOperatorKeys)) {
            false
        } else if (isProjectSite) {
            showProjectSites
        } else if (isOperatorDeclaredHs(antenna, operatorKey, hsOperatorMap)) {
            showSitesOutOfService
        } else {
            showSitesInService
        }
    }
}

/**
 * Retourne les opérateurs sélectionnés d'un cluster (`CLUSTER_*`).
 */
internal fun visibleOperatorKeysForCluster(
    antenna: LocalisationEntity,
    selectedOperatorKeys: Set<String>
): List<String> = extractOperatorKeys(antenna.operateur).filter { operatorKey ->
    isOperatorSelected(operatorKey, selectedOperatorKeys)
}

/**
 * Filtres d'affichage d'un site réel : opérateurs visibles, sous-sol, zone blanche, technologies.
 */
internal fun passesSiteDisplayFilters(
    antenna: LocalisationEntity,
    hsOperatorMap: Map<String, Set<String>>,
    selectedOperatorKeys: Set<String>,
    showSitesInService: Boolean,
    showSitesOutOfService: Boolean,
    showProjectSites: Boolean,
    hideUndergroundSites: Boolean,
    showOnlyZbSites: Boolean,
    frequencyFilter: FrequencyFilterSelection
): Boolean {
    val visibleOperators = visibleOperatorKeysForAntenna(
        antenna = antenna,
        hsOperatorMap = hsOperatorMap,
        showSitesInService = showSitesInService,
        showSitesOutOfService = showSitesOutOfService,
        showProjectSites = showProjectSites,
        selectedOperatorKeys = selectedOperatorKeys
    )
    if (visibleOperators.isEmpty()) return false
    if (hideUndergroundSites && antenna.hasUndergroundSupport == 1) return false
    if (showOnlyZbSites && antenna.isZb != 1) return false
    return frequencyFilter.matchesAntenna(antenna)
}

internal fun hasVisibleHsOperator(
    antenna: LocalisationEntity,
    hsOperatorMap: Map<String, Set<String>>
): Boolean {
    val operators = extractOperatorKeys(antenna.operateur)
    return operators.any { operatorKey -> isOperatorDeclaredHs(antenna, operatorKey, hsOperatorMap) }
}

private fun compactActiveFilterValues(
    values: List<String>,
    moreLabel: (Int) -> String
): String {
    val cleanedValues = values.filter { it.isNotBlank() }
    if (cleanedValues.size <= MAP_ACTIVE_FILTER_LIST_LIMIT) {
        return cleanedValues.joinToString(", ")
    }

    return (cleanedValues.take(MAP_ACTIVE_FILTER_LIST_LIMIT) +
        moreLabel(cleanedValues.size - MAP_ACTIVE_FILTER_LIST_LIMIT))
        .joinToString(", ")
}

private fun summarizedActiveFilterSelection(
    selectedValues: List<String>,
    hiddenValues: List<String>,
    noneLabel: String,
    exceptLabel: (String) -> String,
    moreLabel: (Int) -> String
): String {
    if (selectedValues.isEmpty()) return noneLabel

    return if (hiddenValues.isNotEmpty() && hiddenValues.size < selectedValues.size) {
        exceptLabel(compactActiveFilterValues(hiddenValues, moreLabel))
    } else {
        compactActiveFilterValues(selectedValues, moreLabel)
    }
}

internal fun buildActiveMapFilterSummary(
    selectedOperatorKeys: Set<String>,
    frequencyFilter: FrequencyFilterSelection,
    reference: MapFilterDefaults.Reference,
    showSitesInService: Boolean,
    showSitesOutOfService: Boolean,
    showProjectSites: Boolean,
    hideUndergroundSites: Boolean,
    showOnlyZbSites: Boolean,
    showRadioTv: Boolean,
    showRadioBroadcast: Boolean,
    showRadioPrivateMobile: Boolean,
    showRadioFh: Boolean,
    showRadioOther: Boolean,
    showSignalQuestCoveragePoints: Boolean,
    selectedSignalQuestCoverageOperatorKeys: Set<String>,
    operatorsLabel: String,
    technologiesLabel: String,
    frequenciesLabel: String,
    siteDisplayLabel: String,
    radioLabel: String,
    signalQuestCoverageLabel: String,
    technologyOnlyLabel: String,
    technologyOnlyValueLabel: (MobileTechnologyOnly) -> String,
    inServiceLabel: String,
    outOfServiceLabel: String,
    projectLabel: String,
    hideUndergroundLabel: String,
    onlyZbLabel: String,
    radioTvLabel: String,
    radioBroadcastLabel: String,
    radioPrivateMobileLabel: String,
    radioFhLabel: String,
    radioOtherLabel: String,
    noneLabel: String,
    exceptLabel: (String) -> String,
    moreLabel: (Int) -> String,
    techOrder: TechFrequencyOrder = AppConfig.resolveOrderForScreen(ScreenPageTarget.MAP)
): String? {
    val activeFilters = mutableListOf<String>()

    if (selectedOperatorKeys != reference.operatorKeys) {
        val selectedOperators = OperatorColors.all
            .filter { it.key in selectedOperatorKeys }
            .map { it.label }
        val hiddenOperators = OperatorColors.all
            .filter { it.key !in selectedOperatorKeys }
            .map { it.label }

        activeFilters += "$operatorsLabel: " + summarizedActiveFilterSelection(
            selectedValues = selectedOperators,
            hiddenValues = hiddenOperators,
            noneLabel = noneLabel,
            exceptLabel = exceptLabel,
            moreLabel = moreLabel
        )
    }

    if (frequencyFilter != reference.frequency) {
        val descending = techOrder == TechFrequencyOrder.DESCENDING
        val techFlags = mapOf(
            "2G" to (frequencyFilter.show2G to reference.frequency.show2G),
            "3G" to (frequencyFilter.show3G to reference.frequency.show3G),
            "4G" to (frequencyFilter.show4G to reference.frequency.show4G),
            "5G" to (frequencyFilter.show5G to reference.frequency.show5G),
            "FH" to (frequencyFilter.showFh to reference.frequency.showFh)
        )
        val orderedTechKeys = TechFrequencyOrderHelper.technologiesOrder(techOrder)
        val technologyFilters = orderedTechKeys.mapNotNull { key ->
            techFlags[key]?.let { (selected, _) -> key to selected }
        }
        val selectedTechnologies = technologyFilters.filter { it.second }.map { it.first }
        val hiddenTechnologies = technologyFilters.filterNot { it.second }.map { it.first }
        val referenceTechnologies = orderedTechKeys.mapNotNull { key ->
            techFlags[key]?.second
        }
        if (technologyFilters.map { it.second } != referenceTechnologies) {
            activeFilters += "$technologiesLabel: " + summarizedActiveFilterSelection(
                selectedValues = selectedTechnologies,
                hiddenValues = hiddenTechnologies,
                noneLabel = noneLabel,
                exceptLabel = exceptLabel,
                moreLabel = moreLabel
            )
        }

        if (frequencyFilter.mobileTechnologyOnly != reference.frequency.mobileTechnologyOnly) {
            activeFilters += "$technologyOnlyLabel: " +
                technologyOnlyValueLabel(frequencyFilter.mobileTechnologyOnly)
        }

        val frequencyBandFilters = mutableListOf<Pair<String, Boolean>>()
        var bandsDifferFromDefault = false
        fun addBands(showTechnology: Boolean, technology: String, bands: List<Triple<String, Boolean, Boolean>>) {
            if (showTechnology) {
                val orderedBands = if (descending) bands.reversed() else bands
                orderedBands.forEach { (label, isSelected, referenceSelected) ->
                    frequencyBandFilters += "$technology $label" to isSelected
                    if (isSelected != referenceSelected) bandsDifferFromDefault = true
                }
            }
        }

        val bandSpecsByTech = mapOf(
            "2G" to Triple(
                frequencyFilter.show2G,
                "2G",
                listOf(
                    Triple("900 MHz", frequencyFilter.f2G900, reference.frequency.f2G900),
                    Triple("1800 MHz", frequencyFilter.f2G1800, reference.frequency.f2G1800)
                )
            ),
            "3G" to Triple(
                frequencyFilter.show3G,
                "3G",
                listOf(
                    Triple("900 MHz", frequencyFilter.f3G900, reference.frequency.f3G900),
                    Triple("1900 MHz", frequencyFilter.f3G1900, reference.frequency.f3G1900),
                    Triple("2100 MHz", frequencyFilter.f3G2100, reference.frequency.f3G2100)
                )
            ),
            "4G" to Triple(
                frequencyFilter.show4G,
                "4G",
                listOf(
                    Triple("600 MHz", frequencyFilter.f4G600, reference.frequency.f4G600),
                    Triple("700 MHz", frequencyFilter.f4G700, reference.frequency.f4G700),
                    Triple("800 MHz", frequencyFilter.f4G800, reference.frequency.f4G800),
                    Triple("900 MHz", frequencyFilter.f4G900, reference.frequency.f4G900),
                    Triple("1800 MHz", frequencyFilter.f4G1800, reference.frequency.f4G1800),
                    Triple("2100 MHz", frequencyFilter.f4G2100, reference.frequency.f4G2100),
                    Triple("2300 MHz", frequencyFilter.f4G2300, reference.frequency.f4G2300),
                    Triple("2600 MHz", frequencyFilter.f4G2600, reference.frequency.f4G2600),
                    Triple("3500 MHz", frequencyFilter.f4G3500, reference.frequency.f4G3500)
                )
            ),
            "5G" to Triple(
                frequencyFilter.show5G,
                "5G",
                listOf(
                    Triple("600 MHz", frequencyFilter.f5G600, reference.frequency.f5G600),
                    Triple("700 MHz", frequencyFilter.f5G700, reference.frequency.f5G700),
                    Triple("850 MHz", frequencyFilter.f5G850, reference.frequency.f5G850),
                    Triple("1400 MHz", frequencyFilter.f5G1400, reference.frequency.f5G1400),
                    Triple("1900 MHz", frequencyFilter.f5G1900, reference.frequency.f5G1900),
                    Triple("2000 MHz", frequencyFilter.f5G2000, reference.frequency.f5G2000),
                    Triple("2100 MHz", frequencyFilter.f5G2100, reference.frequency.f5G2100),
                    Triple("2600 MHz", frequencyFilter.f5G2600, reference.frequency.f5G2600),
                    Triple("3500 MHz", frequencyFilter.f5G3500, reference.frequency.f5G3500),
                    Triple("3800 MHz", frequencyFilter.f5G3800, reference.frequency.f5G3800),
                    Triple("4200 MHz", frequencyFilter.f5G4200, reference.frequency.f5G4200),
                    Triple("26 GHz", frequencyFilter.f5G26000, reference.frequency.f5G26000)
                )
            )
        )
        orderedTechKeys.forEach { key ->
            bandSpecsByTech[key]?.let { (showTech, techLabel, bands) ->
                addBands(showTech, techLabel, bands)
            }
        }

        val selectedBands = frequencyBandFilters.filter { it.second }.map { it.first }
        val hiddenBands = frequencyBandFilters.filterNot { it.second }.map { it.first }
        if (frequencyBandFilters.isNotEmpty() && bandsDifferFromDefault) {
            activeFilters += "$frequenciesLabel: " + summarizedActiveFilterSelection(
                selectedValues = selectedBands,
                hiddenValues = hiddenBands,
                noneLabel = noneLabel,
                exceptLabel = exceptLabel,
                moreLabel = moreLabel
            )
        }
    }

    val radioFilters = listOfNotNull(
        radioTvLabel.takeIf { showRadioTv },
        radioBroadcastLabel.takeIf { showRadioBroadcast },
        radioPrivateMobileLabel.takeIf { showRadioPrivateMobile },
        radioFhLabel.takeIf { showRadioFh },
        radioOtherLabel.takeIf { showRadioOther }
    )
    val radioDiffersFromDefault = showRadioTv != reference.showRadioTv ||
        showRadioBroadcast != reference.showRadioBroadcast ||
        showRadioPrivateMobile != reference.showRadioPrivateMobile ||
        showRadioFh != reference.showRadioFh ||
        showRadioOther != reference.showRadioOther
    if (radioFilters.isNotEmpty() && radioDiffersFromDefault) {
        activeFilters += "$radioLabel: ${compactActiveFilterValues(radioFilters, moreLabel)}"
    }

    if (showSignalQuestCoveragePoints &&
        (!reference.showSignalQuestCoveragePoints ||
            selectedSignalQuestCoverageOperatorKeys != reference.signalQuestCoverageOperatorKeys)) {
        val coverageOperators = (OperatorColors.metro + OperatorColors.canada)
            .filter { it.key in AppConfig.signalQuestCoverageOperatorKeys }
        val selectedCoverageOperators = coverageOperators
            .filter { it.key in selectedSignalQuestCoverageOperatorKeys }
            .map { it.label }
        val hiddenCoverageOperators = coverageOperators
            .filter { it.key !in selectedSignalQuestCoverageOperatorKeys }
            .map { it.label }

        activeFilters += "$signalQuestCoverageLabel: " + summarizedActiveFilterSelection(
            selectedValues = selectedCoverageOperators,
            hiddenValues = hiddenCoverageOperators,
            noneLabel = noneLabel,
            exceptLabel = exceptLabel,
            moreLabel = moreLabel
        )
    }

    val siteFilters = mutableListOf<String>()
    if (showSitesInService != reference.showSitesInService ||
        showSitesOutOfService != reference.showSitesOutOfService ||
        showProjectSites != reference.showProjectSites) {
        val selectedStatuses = listOfNotNull(
            inServiceLabel.takeIf { showSitesInService },
            outOfServiceLabel.takeIf { showSitesOutOfService },
            projectLabel.takeIf { showProjectSites }
        )
        val hiddenStatuses = listOfNotNull(
            inServiceLabel.takeIf { !showSitesInService },
            outOfServiceLabel.takeIf { !showSitesOutOfService },
            projectLabel.takeIf { !showProjectSites }
        )
        siteFilters += summarizedActiveFilterSelection(
            selectedValues = selectedStatuses,
            hiddenValues = hiddenStatuses,
            noneLabel = noneLabel,
            exceptLabel = exceptLabel,
            moreLabel = moreLabel
        )
    }
    if (showOnlyZbSites && !reference.showOnlyZbSites) siteFilters += onlyZbLabel
    if (hideUndergroundSites && !reference.hideUndergroundSites) siteFilters += hideUndergroundLabel
    if (siteFilters.isNotEmpty()) {
        activeFilters += "$siteDisplayLabel: ${compactActiveFilterValues(siteFilters, moreLabel)}"
    }

    return activeFilters.takeIf { it.isNotEmpty() }?.joinToString(" | ")
}
