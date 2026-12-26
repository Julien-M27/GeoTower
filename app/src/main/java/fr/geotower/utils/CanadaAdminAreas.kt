package fr.geotower.utils

import fr.geotower.data.api.GeoAreaReference
import java.text.Normalizer
import java.util.Locale

/**
 * Référentiel des provinces et territoires du Canada, pour la recherche de la carte et
 * l'ouverture depuis les statistiques par province (`P:QC`, `province:Québec`, `ON`, etc.).
 *
 * Les valeurs de superficie / population / millésime sont alignées sur `ca_province_ref`
 * (`rust/geotower_builder/src/canada.rs`) et `CA_PROVINCES_REF` (`build_ca_ised_db.py`).
 */
object CanadaAdminAreas {

    private data class ProvinceSpec(
        val code: String,
        val name: String,
        val areaKm2: Double,
        val population: Int,
        val populationYear: String,
        val aliases: List<String> = emptyList()
    )

    private val provinces: List<ProvinceSpec> = listOf(
        ProvinceSpec("ON", "Ontario", 1_076_395.0, 16_124_000, "2024"),
        ProvinceSpec("QC", "Québec", 1_542_056.0, 9_056_000, "2024", listOf("Quebec")),
        ProvinceSpec(
            "BC",
            "Colombie-Britannique",
            944_735.0,
            5_698_000,
            "2024",
            listOf("British Columbia")
        ),
        ProvinceSpec("AB", "Alberta", 661_848.0, 4_888_000, "2024"),
        ProvinceSpec("MB", "Manitoba", 647_797.0, 1_494_000, "2024"),
        ProvinceSpec("SK", "Saskatchewan", 651_036.0, 1_239_000, "2024"),
        ProvinceSpec(
            "NS",
            "Nouvelle-Écosse",
            55_284.0,
            1_076_000,
            "2024",
            listOf("Nova Scotia")
        ),
        ProvinceSpec(
            "NB",
            "Nouveau-Brunswick",
            72_908.0,
            854_000,
            "2024",
            listOf("New Brunswick")
        ),
        ProvinceSpec(
            "NL",
            "Terre-Neuve-et-Labrador",
            405_212.0,
            545_000,
            "2024",
            listOf("Newfoundland and Labrador", "Newfoundland")
        ),
        ProvinceSpec(
            "PE",
            "Île-du-Prince-Édouard",
            5_660.0,
            178_000,
            "2024",
            listOf("Prince Edward Island", "PEI")
        ),
        ProvinceSpec("YT", "Yukon", 482_443.0, 46_700, "2024"),
        ProvinceSpec(
            "NT",
            "Territoires du Nord-Ouest",
            1_346_106.0,
            44_700,
            "2024",
            listOf("Northwest Territories", "NWT")
        ),
        ProvinceSpec("NU", "Nunavut", 2_093_190.0, 41_100, "2024")
    )

    private val provinceByCode: Map<String, ProvinceSpec> by lazy {
        provinces.associateBy { it.code }
    }

    private val provinceAreaByNormalizedName: Map<String, FrenchAdminAreas.Area> by lazy {
        buildMap {
            provinces.forEach { spec ->
                val area = provinceArea(spec)
                (listOf(spec.name) + spec.aliases).forEach { label ->
                    val key = normalize(label)
                    if (key !in this) put(key, area)
                }
            }
        }
    }

    private val suggestionLabels: List<Pair<FrenchAdminAreas.Area, List<String>>> by lazy {
        provinces.map { spec ->
            provinceArea(spec) to (listOf(spec.name) + spec.aliases).map(::normalize)
        }
    }

    private val provinceQueryPrefixes = setOf("P", "PROV", "PROVINCE", "TERR", "TERRITOIRE", "TERRITORY")

    private val combiningMarksRegex = Regex("\\p{Mn}+")
    private val nonWordRegex = Regex("[^A-Z0-9]+")
    private val repeatedSpacesRegex = Regex("\\s+")

    private fun normalize(value: String): String {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(combiningMarksRegex, "")
            .uppercase(Locale.ROOT)
            .replace(nonWordRegex, " ")
            .trim()
            .replace(repeatedSpacesRegex, " ")
    }

    private fun provinceArea(spec: ProvinceSpec): FrenchAdminAreas.Area =
        FrenchAdminAreas.Area(
            kind = FrenchAdminAreas.Kind.PROVINCE,
            code = spec.code,
            name = spec.name,
            departmentCodes = listOf(spec.code)
        )

    fun isProvinceCode(code: String?): Boolean {
        val normalized = code?.trim()?.uppercase(Locale.ROOT) ?: return false
        return provinceByCode.containsKey(normalized)
    }

    fun provinceName(code: String?): String? {
        val normalized = code?.trim()?.uppercase(Locale.ROOT) ?: return null
        return provinceByCode[normalized]?.name
    }

    fun referenceFor(code: String?): GeoAreaReference? {
        val normalized = code?.trim()?.uppercase(Locale.ROOT) ?: return null
        val spec = provinceByCode[normalized] ?: return null
        return GeoAreaReference(
            codeInsee = spec.code,
            name = spec.name,
            areaKm2 = spec.areaKm2,
            population = spec.population,
            populationYear = spec.populationYear
        )
    }

    fun match(query: String): FrenchAdminAreas.Area? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return null

        val splitIndex = trimmed.indexOf(':')
        if (splitIndex > 0) {
            val prefix = normalize(trimmed.substring(0, splitIndex)).replace(" ", "")
            val value = trimmed.substring(splitIndex + 1).trim()
            if (value.isEmpty()) return null

            return if (prefix in provinceQueryPrefixes) matchProvince(value) else null
        }

        return matchProvince(trimmed)
    }

    private fun matchProvince(value: String): FrenchAdminAreas.Area? {
        val raw = value.trim().uppercase(Locale.ROOT)
        if (raw.length == 2) {
            provinceByCode[raw]?.let { return provinceArea(it) }
        }
        return provinceAreaByNormalizedName[normalize(value)]
    }

    fun suggest(query: String, limit: Int): List<FrenchAdminAreas.Area> {
        if (limit <= 0) return emptyList()
        val normalized = normalize(query)
        if (normalized.isBlank()) return emptyList()

        val results = LinkedHashMap<String, FrenchAdminAreas.Area>()
        fun keep(area: FrenchAdminAreas.Area) {
            val key = "${area.kind}:${area.code}"
            if (key !in results) results[key] = area
        }

        match(query)?.let(::keep)

        suggestionLabels.filter { (_, labels) -> labels.any { it.startsWith(normalized) } }
            .forEach { (area, _) -> keep(area) }
        provinces.filter { it.code.startsWith(normalized) }
            .forEach { keep(provinceArea(it)) }
        suggestionLabels.filter { (_, labels) -> labels.any { it.contains(normalized) } }
            .forEach { (area, _) -> keep(area) }

        return results.values.take(limit)
    }
}
