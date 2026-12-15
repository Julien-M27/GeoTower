package fr.geotower.ui.screens.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.constraints.ConstraintManager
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
private const val DETAIL_SEPARATOR = " · "

/** Détails techniques du même regroupement de site que celui présenté sur le téléphone. */
class CarSiteTechnicalDetailScreen(
    carContext: CarContext,
    private val site: CarSiteListItem
) : Screen(carContext) {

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
            operatorRow(operatorNames)?.toRow(),
            technologyRow(groupedAntennas)?.toRow(),
            supportRow()?.toRow(),
            anfrIdRow(groupedAntennas)?.toRow(),
            arcepIdRow(groupedAntennas)?.toRow(),
            azimuthRow(groupedAntennas)?.toRow(),
            statusRow(groupedAntennas)?.toRow(),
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

        ListTemplate.Builder()
            .setTitle(carContext.getString(R.string.car_site_more_details))
            .setHeaderAction(carHeaderAction())
            .setSingleList(items.build())
            .build()
    }

    private fun operatorRow(operatorNames: List<String>): Pair<String, String>? {
        val value = operatorNames.joinToString(DETAIL_SEPARATOR).take(MAX_DETAIL_TEXT_CHARS)
        if (value.isBlank()) return null
        val titleRes = if (operatorNames.size <= 1) R.string.car_technical_operator else R.string.car_technical_operators
        return carContext.getString(titleRes) to value
    }

    private fun technologyRow(grouped: Map<String, List<LocalisationEntity>>): Pair<String, String>? {
        val lines = mutableListOf<String>()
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
                lines.add("$operator : ${techs.joinToString(DETAIL_SEPARATOR)}")
            }
        }
        val text = if (lines.isNotEmpty()) {
            lines.joinToString("\n")
        } else {
            allTechs.addAll(site.technologies)
            site.technologies.joinToString(DETAIL_SEPARATOR)
        }.take(MAX_DETAIL_TEXT_CHARS)
        if (text.isBlank()) return null
        val titleRes = if (allTechs.size <= 1) R.string.car_technical_technology else R.string.car_technical_technologies
        return carContext.getString(titleRes) to text
    }

    private fun supportRow(): Pair<String, String>? {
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
        return carContext.getString(titleRes) to fallback.joinToString("\n").take(MAX_DETAIL_TEXT_CHARS)
    }

    private fun anfrIdRow(grouped: Map<String, List<LocalisationEntity>>): Pair<String, String>? {
        val isIsde = site.idAnfr.startsWith("CA-", ignoreCase = true)
        val lines = mutableListOf<String>()
        val allIds = linkedSetOf<String>()
        grouped.forEach { (operator, antennas) ->
            val ids = antennas.map { it.idAnfr.trim() }.filter(String::isNotBlank).distinct()
            if (ids.isNotEmpty()) {
                allIds.addAll(ids)
                lines.add("$operator : ${ids.joinToString(DETAIL_SEPARATOR)}")
            }
        }
        val text = if (lines.isNotEmpty()) {
            lines.joinToString("\n")
        } else {
            val fallbackIds = site.anfrIds.ifEmpty { listOf(site.idAnfr) }.filter(String::isNotBlank).distinct()
            allIds.addAll(fallbackIds)
            fallbackIds.joinToString(DETAIL_SEPARATOR)
        }.take(MAX_DETAIL_TEXT_CHARS)
        if (text.isBlank()) return null
        val titleRes = when {
            isIsde && allIds.size <= 1 -> R.string.car_technical_id_isde_singular
            isIsde -> R.string.car_technical_ids_isde
            allIds.size <= 1 -> R.string.car_technical_id_singular
            else -> R.string.car_technical_ids
        }
        return carContext.getString(titleRes) to text
    }

    private fun arcepIdRow(grouped: Map<String, List<LocalisationEntity>>): Pair<String, String>? {
        val lines = mutableListOf<String>()
        val allIds = linkedSetOf<String>()
        grouped.forEach { (operator, antennas) ->
            val ids = antennas.mapNotNull { it.arcepNidt?.trim()?.takeIf(String::isNotBlank) }.distinct()
            if (ids.isNotEmpty()) {
                allIds.addAll(ids)
                lines.add("$operator : ${ids.joinToString(DETAIL_SEPARATOR)}")
            }
        }
        val text = lines.joinToString("\n").take(MAX_DETAIL_TEXT_CHARS)
        if (text.isBlank()) return null
        val titleRes = if (allIds.size <= 1) {
            R.string.car_technical_arcep_id_singular
        } else {
            R.string.car_technical_arcep_ids
        }
        return carContext.getString(titleRes) to text
    }

    private fun azimuthRow(grouped: Map<String, List<LocalisationEntity>>): Pair<String, String>? {
        val lines = mutableListOf<String>()
        var totalAzimuthCount = 0
        grouped.forEach { (operator, antennas) ->
            val angles = antennas.flatMap { antenna ->
                listOfNotNull(antenna.azimuts, antenna.azimutsFh)
            }
                .flatMap { parseAzimuthTokens(it) }
                .distinct()
            if (angles.isNotEmpty()) {
                totalAzimuthCount += angles.size
                lines.add("$operator : ${angles.joinToString(DETAIL_SEPARATOR) { "$it°" }}")
            }
        }
        val text = if (lines.isNotEmpty()) {
            lines.joinToString("\n")
        } else {
            val fallbackAngles = site.azimuths.flatMap { parseAzimuthTokens(it) }.distinct()
            totalAzimuthCount = fallbackAngles.size
            fallbackAngles.joinToString(DETAIL_SEPARATOR) { "$it°" }
        }.take(MAX_DETAIL_TEXT_CHARS)
        if (text.isBlank()) return null
        val titleRes = if (totalAzimuthCount <= 1) R.string.car_technical_azimuth else R.string.car_technical_azimuths
        return carContext.getString(titleRes) to text
    }

    private fun statusRow(grouped: Map<String, List<LocalisationEntity>>): Pair<String, String>? {
        val lines = mutableListOf<String>()
        val allStatuses = linkedSetOf<String>()
        if (site.statusesByOperator.isNotEmpty()) {
            site.statusesByOperator.forEach { (rawOp, statuses) ->
                val cleanStatuses = statuses.map { it.trim() }.filter(String::isNotBlank).distinct()
                if (cleanStatuses.isNotEmpty()) {
                    allStatuses.addAll(cleanStatuses)
                    val opLabel = formatOperatorDisplayName(rawOp).ifBlank { rawOp }
                    lines.add("$opLabel : ${cleanStatuses.joinToString(DETAIL_SEPARATOR)}")
                }
            }
        } else {
            grouped.forEach { (operator, antennas) ->
                val statuses = antennas.mapNotNull { it.statut?.trim()?.takeIf(String::isNotBlank) }.distinct()
                if (statuses.isNotEmpty()) {
                    allStatuses.addAll(statuses)
                    lines.add("$operator : ${statuses.joinToString(DETAIL_SEPARATOR)}")
                }
            }
        }
        val text = if (lines.isNotEmpty()) {
            lines.joinToString("\n")
        } else {
            allStatuses.addAll(site.statuses)
            site.statuses.joinToString(DETAIL_SEPARATOR)
        }.take(MAX_DETAIL_TEXT_CHARS)
        if (text.isBlank()) return null
        val titleRes = if (allStatuses.size <= 1) R.string.car_technical_status_singular else R.string.car_technical_status
        return carContext.getString(titleRes) to text
    }

    private fun Pair<String, String>.toRow(): Row {
        return Row.Builder().setTitle(first).addText(second).build()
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
