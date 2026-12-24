package fr.geotower.ui.screens.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import fr.geotower.R
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.RadioFilterMasks
import fr.geotower.utils.AppConfig
import java.util.Locale
import kotlin.math.roundToInt

private const val DEFAULT_TECHNICAL_DETAIL_LIMIT = 6
private const val MAX_DETAIL_TEXT_CHARS = 240
private const val OVERFLOW_TEXT_THRESHOLD = 80
private const val DETAIL_SEPARATOR = " · "

/** Détails techniques du même regroupement de site que celui présenté sur le téléphone. */
class CarSiteTechnicalDetailScreen(
    carContext: CarContext,
    private val site: CarSiteListItem
) : Screen(carContext) {

    private val speedObserver = CarSpeedMovingObserver(carContext) { invalidate() }

    init {
        lifecycle.addObserver(speedObserver)
    }

    override fun onGetTemplate(): Template = carTemplateOrError(carContext, "CarSiteTechnicalDetailScreen") {
        val groupedAntennas = groupAntennasByOperator(site.antennas)
        val operatorNames = if (groupedAntennas.isNotEmpty()) {
            groupedAntennas.keys.toList()
        } else {
            site.operators.split(",")
                .map { formatOperatorDisplayName(it) }
                .filter { it.isNotBlank() }
                .distinct()
        }

        val rows: List<Row> = listOfNotNull(
            operatorRow(operatorNames),
            technologyRow(groupedAntennas),
            supportRow(),
            anfrIdRow(groupedAntennas),
            arcepIdRow(groupedAntennas),
            azimuthRow(groupedAntennas),
            statusRow(groupedAntennas),
            frequencyRow()
        )

        val limit = runCatching {
            carContext.getCarService(ConstraintManager::class.java)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        }.getOrElse { DEFAULT_TECHNICAL_DETAIL_LIMIT }.coerceAtLeast(1)
        val items = ItemList.Builder()
        rows.take(limit).forEach { row ->
            items.addItem(row)
        }

        val listTemplateBuilder = ListTemplate.Builder()
            .setTitle(carContext.getString(R.string.car_site_more_details))
            .setHeaderAction(carHeaderAction())
            .setSingleList(items.build())
        if (shouldShowContinueOnPhone(carContext)) {
            listTemplateBuilder.setActionStrip(
                ActionStrip.Builder()
                    .addAction(buildContinueOnPhoneAction(carContext, site))
                    .build()
            )
        }
        listTemplateBuilder.build()
    }

    private fun operatorRow(operatorNames: List<String>): Row? {
        val value = operatorNames.joinToString(DETAIL_SEPARATOR)
        if (value.isBlank()) return null
        val titleRes = if (operatorNames.size <= 1) R.string.car_technical_operator else R.string.car_technical_operators
        val entries = operatorNames.map { CarDetailListEntry(title = it) }
        return buildDetailRow(carContext.getString(titleRes), value, entries, lineCount = operatorNames.size)
    }

    private fun technologyRow(grouped: Map<String, List<LocalisationEntity>>): Row? {
        val lines = mutableListOf<String>()
        val entries = mutableListOf<CarDetailListEntry>()
        val allTechs = linkedSetOf<String>()
        grouped.forEach { (operator, antennas) ->
            val techs = extractCarTechnologies(
                antennas.flatMap {
                    listOfNotNull(
                        RadioFilterMasks.techMaskToString(it.techMask).takeIf(String::isNotBlank),
                        it.filtres,
                        it.frequences,
                        it.azimuts,
                        it.azimutsFh
                    )
                }
            )
            if (techs.isNotEmpty()) {
                allTechs.addAll(techs)
                val joined = techs.joinToString(DETAIL_SEPARATOR)
                lines.add("$operator : $joined")
                entries.add(CarDetailListEntry(title = operator, text = joined))
            }
        }
        val text = if (lines.isNotEmpty()) {
            lines.joinToString("\n")
        } else {
            allTechs.addAll(site.technologies)
            site.technologies.joinToString(DETAIL_SEPARATOR)
        }
        if (text.isBlank()) return null
        val titleRes = if (allTechs.size <= 1) R.string.car_technical_technology else R.string.car_technical_technologies
        return buildDetailRow(carContext.getString(titleRes), text, entries, lineCount = lines.size)
    }

    private fun supportRow(): Row? {
        val formatted = site.supportDetails.map { support ->
            buildList {
                if (support.idSupport.isNotBlank()) add("n°${support.idSupport}")
                support.nature?.let { add(it) }
                support.heightMeters?.let { add(formatSupportHeight(it)) }
                support.owner?.let { add(it) }
            }.joinToString(DETAIL_SEPARATOR)
        }.filter(String::isNotBlank).distinct()

        val fallback = if (formatted.isEmpty()) {
            site.supportIds.filter(String::isNotBlank).map { "n°$it" }.distinct()
        } else {
            formatted
        }
        if (fallback.isEmpty()) return null
        val titleRes = if (fallback.size <= 1) R.string.car_technical_support else R.string.car_technical_supports
        val entries = fallback.map { CarDetailListEntry(title = it) }
        return buildDetailRow(carContext.getString(titleRes), fallback.joinToString("\n"), entries, lineCount = fallback.size)
    }

    private fun anfrIdRow(grouped: Map<String, List<LocalisationEntity>>): Row? {
        val isIsde = site.idAnfr.startsWith("CA-", ignoreCase = true)
        val lines = mutableListOf<String>()
        val entries = mutableListOf<CarDetailListEntry>()
        val allIds = linkedSetOf<String>()
        grouped.forEach { (operator, antennas) ->
            val ids = antennas.map { it.idAnfr.trim() }.filter(String::isNotBlank).distinct()
            if (ids.isNotEmpty()) {
                allIds.addAll(ids)
                val joined = ids.joinToString(DETAIL_SEPARATOR)
                lines.add("$operator : $joined")
                entries.add(CarDetailListEntry(title = operator, text = joined))
            }
        }
        val text = if (lines.isNotEmpty()) {
            lines.joinToString("\n")
        } else {
            val fallbackIds = site.anfrIds.ifEmpty { listOf(site.idAnfr) }.filter(String::isNotBlank).distinct()
            allIds.addAll(fallbackIds)
            fallbackIds.joinToString(DETAIL_SEPARATOR)
        }
        if (text.isBlank()) return null
        val titleRes = when {
            isIsde && allIds.size <= 1 -> R.string.car_technical_id_isde_singular
            isIsde -> R.string.car_technical_ids_isde
            allIds.size <= 1 -> R.string.car_technical_id_singular
            else -> R.string.car_technical_ids
        }
        return buildDetailRow(carContext.getString(titleRes), text, entries, lineCount = lines.size)
    }

    private fun arcepIdRow(grouped: Map<String, List<LocalisationEntity>>): Row? {
        val lines = mutableListOf<String>()
        val entries = mutableListOf<CarDetailListEntry>()
        val allIds = linkedSetOf<String>()
        grouped.forEach { (operator, antennas) ->
            val ids = antennas.mapNotNull { it.arcepNidt?.trim()?.takeIf(String::isNotBlank) }.distinct()
            if (ids.isNotEmpty()) {
                allIds.addAll(ids)
                val joined = ids.joinToString(DETAIL_SEPARATOR)
                lines.add("$operator : $joined")
                entries.add(CarDetailListEntry(title = operator, text = joined))
            }
        }
        val text = lines.joinToString("\n")
        if (text.isBlank()) return null
        val titleRes = if (allIds.size <= 1) {
            R.string.car_technical_arcep_id_singular
        } else {
            R.string.car_technical_arcep_ids
        }
        return buildDetailRow(carContext.getString(titleRes), text, entries, lineCount = lines.size)
    }

    private fun azimuthRow(grouped: Map<String, List<LocalisationEntity>>): Row? {
        val lines = mutableListOf<String>()
        val entries = mutableListOf<CarDetailListEntry>()
        var totalAzimuthCount = 0
        grouped.forEach { (operator, antennas) ->
            val angles = antennas.flatMap { antenna ->
                listOfNotNull(antenna.azimuts, antenna.azimutsFh)
            }
                .flatMap { parseAzimuthTokens(it) }
                .distinct()
            if (angles.isNotEmpty()) {
                totalAzimuthCount += angles.size
                val joined = angles.joinToString(DETAIL_SEPARATOR) { "$it°" }
                lines.add("$operator : $joined")
                entries.add(CarDetailListEntry(title = operator, text = joined))
            }
        }
        val text = if (lines.isNotEmpty()) {
            lines.joinToString("\n")
        } else {
            val fallbackAngles = site.azimuths.flatMap { parseAzimuthTokens(it) }.distinct()
            totalAzimuthCount = fallbackAngles.size
            fallbackAngles.joinToString(DETAIL_SEPARATOR) { "$it°" }
        }
        if (text.isBlank()) return null
        val titleRes = if (totalAzimuthCount <= 1) R.string.car_technical_azimuth else R.string.car_technical_azimuths
        return buildDetailRow(carContext.getString(titleRes), text, entries, lineCount = lines.size)
    }

    private fun statusRow(grouped: Map<String, List<LocalisationEntity>>): Row? {
        val lines = mutableListOf<String>()
        val entries = mutableListOf<CarDetailListEntry>()
        val allStatuses = linkedSetOf<String>()
        if (site.statusesByOperator.isNotEmpty()) {
            site.statusesByOperator.forEach { (rawOp, statuses) ->
                val cleanStatuses = statuses.map { it.trim() }.filter(String::isNotBlank).distinct()
                if (cleanStatuses.isNotEmpty()) {
                    allStatuses.addAll(cleanStatuses)
                    val opLabel = formatOperatorDisplayName(rawOp).ifBlank { rawOp }
                    val joined = cleanStatuses.joinToString(DETAIL_SEPARATOR)
                    lines.add("$opLabel : $joined")
                    entries.add(CarDetailListEntry(title = opLabel, text = joined))
                }
            }
        } else {
            grouped.forEach { (operator, antennas) ->
                val statuses = antennas.mapNotNull { it.statut?.trim()?.takeIf(String::isNotBlank) }.distinct()
                if (statuses.isNotEmpty()) {
                    allStatuses.addAll(statuses)
                    val joined = statuses.joinToString(DETAIL_SEPARATOR)
                    lines.add("$operator : $joined")
                    entries.add(CarDetailListEntry(title = operator, text = joined))
                }
            }
        }
        val text = if (lines.isNotEmpty()) {
            lines.joinToString("\n")
        } else {
            allStatuses.addAll(site.statuses)
            site.statuses.joinToString(DETAIL_SEPARATOR)
        }
        if (text.isBlank()) return null
        val titleRes = if (allStatuses.size <= 1) R.string.car_technical_status_singular else R.string.car_technical_status
        return buildDetailRow(carContext.getString(titleRes), text, entries, lineCount = lines.size)
    }

    private fun buildDetailRow(
        title: String,
        text: String,
        entries: List<CarDetailListEntry>,
        lineCount: Int = entries.size
    ): Row {
        val builder = Row.Builder()
            .setTitle(title)
            .addText(text.take(MAX_DETAIL_TEXT_CHARS))
        if (entries.isNotEmpty() && (lineCount > 2 || text.length > OVERFLOW_TEXT_THRESHOLD)) {
            builder
                .setBrowsable(true)
                .setOnClickListener {
                    carContext.getCarService(ScreenManager::class.java)
                        .push(CarSiteDetailListScreen(carContext, title, entries))
                }
        }
        return builder.build()
    }

    private fun frequencyRow(): Row? {
        val lines = mutableListOf<String>()
        var totalFreqCount = 0
        if (site.frequenciesByOperator.isNotEmpty()) {
            site.frequenciesByOperator.forEach { (rawOp, freqs) ->
                val cleanFreqs = freqs.map { it.trim() }.filter(String::isNotBlank).distinct()
                if (cleanFreqs.isNotEmpty()) {
                    totalFreqCount += cleanFreqs.size
                    val opLabel = formatOperatorDisplayName(rawOp).ifBlank { rawOp }
                    lines.add("$opLabel : ${cleanFreqs.joinToString(DETAIL_SEPARATOR)}")
                }
            }
        }
        if (lines.isEmpty()) return null
        val fullText = lines.joinToString("\n")
        val titleRes = if (totalFreqCount <= 1) R.string.car_technical_frequency else R.string.car_technical_frequencies
        val builder = Row.Builder()
            .setTitle(carContext.getString(titleRes))
            .addText(fullText.take(MAX_DETAIL_TEXT_CHARS))
        if (lines.size > 1 || fullText.length > 80) {
            builder
                .setBrowsable(true)
                .setOnClickListener {
                    carContext.getCarService(ScreenManager::class.java)
                        .push(CarSiteFrequenciesScreen(carContext, site))
                }
        }
        return builder.build()
    }

    private fun groupAntennasByOperator(antennas: List<LocalisationEntity>): Map<String, List<LocalisationEntity>> {
        if (antennas.isEmpty()) return emptyMap()
        val map = linkedMapOf<String, MutableList<LocalisationEntity>>()
        antennas.forEach { antenna ->
            val rawOps = antenna.operateur
                ?.split(Regex("[/,\\-]"))
                ?.map { formatOperatorDisplayName(it) }
                ?.filter { it.isNotBlank() }
                ?.distinct()
                .orEmpty()
            val ops = if (rawOps.isNotEmpty()) {
                rawOps
            } else {
                listOf(carContext.getString(R.string.appstrings_operator_unknown))
            }
            ops.forEach { op ->
                map.getOrPut(op) { mutableListOf() }.add(antenna)
            }
        }
        return map
    }

    private fun formatOperatorDisplayName(raw: String): String = formatCarOperatorName(raw)

    private fun formatSupportHeight(heightMeters: Double): String {
        if (AppConfig.distanceUnit.intValue == 1) {
            val feet = (heightMeters * 3.28084).roundToInt()
            return "${feet}ft"
        }
        val rounded = (heightMeters * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) {
            "${rounded.toInt()}m"
        } else {
            "${rounded}m"
        }
    }

    private fun parseAzimuthTokens(raw: String): List<String> {
        return raw.split(Regex("[,;/\\s]+"))
            .map { it.trim().removeSuffix("°") }
            .filter { it.isNotBlank() && it.any(Char::isDigit) }
    }
}
