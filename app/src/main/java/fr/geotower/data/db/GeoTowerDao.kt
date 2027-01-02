package fr.geotower.data.db

import androidx.room.Dao
import androidx.room.ColumnInfo
import androidx.room.Query
import androidx.room.RawQuery
import androidx.sqlite.db.SupportSQLiteQuery
import fr.geotower.data.models.AntenneDbEntity
import fr.geotower.data.models.CoverageSiteLocationEntity
import fr.geotower.data.models.DbCluster
import fr.geotower.data.models.FaisceauxEntity
import fr.geotower.data.models.FavoriteScopeSiteRow
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.OutageGeocodeSiteRow
import fr.geotower.data.models.PhysiqueEntity
import fr.geotower.data.models.RefOperateurDbEntity
import fr.geotower.data.models.RefTypeAntenneDbEntity
import fr.geotower.data.models.SiteSupportInfoRow
import fr.geotower.data.models.TechniqueEntity
import fr.geotower.data.models.WearNearbySiteRawRow

data class SupportRadioStatsRow(
    @ColumnInfo(name = "id_support") val idSupport: String,
    @ColumnInfo(name = "tech_mask") val techMask: Int,
    @ColumnInfo(name = "band_mask") val bandMask: Int,
    @ColumnInfo(name = "statut") val statut: String?,
    @ColumnInfo(name = "has_active") val hasActive: Int,
    @ColumnInfo(name = "details_frequences") val encodedDetailsFrequences: ByteArray?
)

data class TechniqueDbRow(
    @ColumnInfo(name = "id_anfr") val idAnfr: String,
    @ColumnInfo(name = "technologies") val technologies: String?,
    @ColumnInfo(name = "statut") val statut: String?,
    @ColumnInfo(name = "date_implantation") val dateImplantation: String?,
    @ColumnInfo(name = "date_service") val dateService: String?,
    @ColumnInfo(name = "date_modif") val dateModif: String?,
    @ColumnInfo(name = "details_frequences") val detailsFrequencesBlob: ByteArray?,
    @ColumnInfo(name = "adresse") val adresse: String?,
    @ColumnInfo(name = "details_azimuts_frequences") val detailsAzimutsFrequencesBlob: ByteArray? = null
) {
    fun toTechniqueEntity(): TechniqueEntity = TechniqueEntity(
        idAnfr = idAnfr,
        technologies = technologies,
        statut = statut,
        dateImplantation = dateImplantation,
        dateService = dateService,
        dateModif = dateModif,
        encodedDetailsFrequences = fr.geotower.data.models.FrequencyDetailsCodec.decodeBlob(detailsFrequencesBlob),
        adresse = adresse,
        detailsAzimutsFrequences = fr.geotower.data.models.FrequencyDetailsCodec.decodeBlob(detailsAzimutsFrequencesBlob)
    )
}

data class RadioStatRow(
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "item_key") val itemKey: String,
    @ColumnInfo(name = "label") val label: String?,
    @ColumnInfo(name = "total_count") val totalCount: Int,
    @ColumnInfo(name = "active_count") val activeCount: Int
)

data class WeeklyRadioStatRow(
    @ColumnInfo(name = "week_key") val weekKey: String,
    @ColumnInfo(name = "week_start") val weekStart: String?,
    @ColumnInfo(name = "source_date") val sourceDate: String?,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "item_key") val itemKey: String,
    @ColumnInfo(name = "label") val label: String?,
    @ColumnInfo(name = "total_count") val totalCount: Int,
    @ColumnInfo(name = "active_count") val activeCount: Int
)

/**
 * Une ligne de `dept_stat_current` : les compteurs ANFR du departement, ses donnees de cadrage
 * (superficie, population) et les ratios deja calcules par le serveur.
 *
 * `antennas` = panneaux physiques declares, hors faisceaux hertziens ; `stations` = stations ANFR.
 * Voir docs/spec-serveur-stats-departements-2026-08-04.md.
 */
data class DepartmentStatRow(
    @ColumnInfo(name = "dept_code") val deptCode: String,
    @ColumnInfo(name = "dept_name") val deptName: String?,
    @ColumnInfo(name = "area_km2") val areaKm2: Double?,
    @ColumnInfo(name = "population") val population: Int?,
    @ColumnInfo(name = "population_year") val populationYear: String?,
    @ColumnInfo(name = "supports") val supports: Int,
    @ColumnInfo(name = "supports_active") val supportsActive: Int,
    @ColumnInfo(name = "stations") val stations: Int,
    @ColumnInfo(name = "stations_active") val stationsActive: Int,
    @ColumnInfo(name = "antennas") val antennas: Int,
    @ColumnInfo(name = "antennas_active") val antennasActive: Int,
    @ColumnInfo(name = "antennas_fh") val antennasFh: Int,
    @ColumnInfo(name = "stations_per_support") val stationsPerSupport: Double?,
    @ColumnInfo(name = "antennas_per_station") val antennasPerStation: Double?,
    @ColumnInfo(name = "supports_per_km2") val supportsPerKm2: Double?,
    @ColumnInfo(name = "stations_per_km2") val stationsPerKm2: Double?,
    @ColumnInfo(name = "antennas_per_km2") val antennasPerKm2: Double?,
    @ColumnInfo(name = "supports_per_1k_hab") val supportsPer1kHab: Double?,
    @ColumnInfo(name = "stations_per_1k_hab") val stationsPer1kHab: Double?,
    @ColumnInfo(name = "antennas_per_1k_hab") val antennasPer1kHab: Double?,
    @ColumnInfo(name = "hab_per_support") val habPerSupport: Double?,
    @ColumnInfo(name = "hab_per_station") val habPerStation: Double?,
    @ColumnInfo(name = "hab_per_antenna") val habPerAntenna: Double?
)

/**
 * Une ligne de `dept_stat_operator_tech`. `tech` vaut 2G/3G/4G/5G ou `ALL`, `operatorName` porte
 * le libelle ANFR en majuscules ou `ALL`. Attention : sur les lignes `ALL`, les antennes sont
 * comptees en distinct, ce n'est donc PAS la somme des colonnes par technologie.
 */
data class DepartmentOperatorTechRow(
    @ColumnInfo(name = "dept_code") val deptCode: String,
    @ColumnInfo(name = "operator_name") val operatorName: String,
    @ColumnInfo(name = "tech") val tech: String,
    @ColumnInfo(name = "supports") val supports: Int,
    @ColumnInfo(name = "supports_active") val supportsActive: Int,
    @ColumnInfo(name = "stations") val stations: Int,
    @ColumnInfo(name = "stations_active") val stationsActive: Int,
    @ColumnInfo(name = "antennas") val antennas: Int,
    @ColumnInfo(name = "antennas_active") val antennasActive: Int
)

/**
 * Emprise et effectif des stations d'une plage de codes INSEE (un département).
 * Les bornes sont nulles quand la plage ne contient aucune station.
 */
data class InseeRangeBoundsRow(
    @ColumnInfo(name = "minLat") val minLat: Double?,
    @ColumnInfo(name = "maxLat") val maxLat: Double?,
    @ColumnInfo(name = "minLon") val minLon: Double?,
    @ColumnInfo(name = "maxLon") val maxLon: Double?,
    @ColumnInfo(name = "count") val count: Int
)

/**
 * Commune du referentiel `ref_commune`, pour les suggestions de la barre de recherche.
 *
 * [startsWith] dit si le nom **commence** par la saisie ou s'il la contient seulement : c'est le
 * critere de tri principal, et seul SQL peut le calculer, la comparaison etant un motif GLOB.
 */
data class CommuneNameRow(
    @ColumnInfo(name = "code_insee") val codeInsee: String,
    @ColumnInfo(name = "nom") val nom: String,
    @ColumnInfo(name = "starts_with") val startsWith: Boolean
)

/** Effectif des stations d'une commune, qui sert a classer les suggestions homonymes. */
data class CommuneSiteCountRow(
    @ColumnInfo(name = "code_insee") val codeInsee: String,
    @ColumnInfo(name = "count") val count: Int
)

data class OperatorDensestLocationRow(
    @ColumnInfo(name = "avg_lat") val avgLat: Double,
    @ColumnInfo(name = "avg_lon") val avgLon: Double,
    @ColumnInfo(name = "cnt") val count: Int
)

@Dao
interface GeoTowerDao {

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
    """)
    suspend fun getLocalisationsInBox(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            o.libelle AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 1) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            0 AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
    """)
    suspend fun getLocalisationsInBoxFast(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            o.libelle AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 1) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            0 AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (:stride <= 1 OR (l.rowid % :stride) = 0)
        LIMIT :limit
    """)
    suspend fun getLocalisationsInBoxSampled(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        stride: Int,
        limit: Int
    ): List<LocalisationEntity>

    @Query("SELECT id, libelle FROM ref_operateur")
    suspend fun getAllOperators(): List<RefOperateurDbEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 1) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND l.operateur_id IN (:operatorIds)
    """)
    suspend fun getLocalisationsInBoxForOperators(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        operatorIds: List<Int>
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 1) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            0 AS has_underground_support
        FROM localisation l
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND l.operateur_id IN (:operatorIds)
    """)
    suspend fun getLocalisationsInBoxFastForOperators(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        operatorIds: List<Int>
    ): List<LocalisationEntity>

    /**
     * Emprise d'un département, pour cadrer la carte sur une recherche « 35 » / « Ille-et-Vilaine ».
     *
     * Les bornes INSEE viennent de [fr.geotower.utils.FrenchAdminAreas.inseeRange] : c'est une
     * comparaison de plage et non un `LIKE '35%'`, seule forme qui utilise `idx_localisation_insee`
     * (SQLite n'indexe LIKE que sur une colonne en collation NOCASE).
     */
    @Query("""
        SELECT
            MIN(latitude) AS minLat,
            MAX(latitude) AS maxLat,
            MIN(longitude) AS minLon,
            MAX(longitude) AS maxLon,
            COUNT(*) AS count
        FROM localisation
        WHERE code_insee >= :inseeStart AND code_insee < :inseeEnd
    """)
    suspend fun getInseeRangeBounds(inseeStart: String, inseeEnd: String): InseeRangeBoundsRow?

    /**
     * Emprise des stations d'une seule commune, pour cadrer la carte sur une suggestion de recherche
     * sans réseau. Même projection que [getInseeRangeBounds], mais sur un code INSEE exact — égalité
     * et non plage, sinon `idx_localisation_insee` ne servirait à rien.
     */
    @Query("""
        SELECT
            MIN(latitude) AS minLat,
            MAX(latitude) AS maxLat,
            MIN(longitude) AS minLon,
            MAX(longitude) AS maxLon,
            COUNT(*) AS count
        FROM localisation
        WHERE code_insee = :codeInsee
    """)
    suspend fun getCommuneBounds(codeInsee: String): InseeRangeBoundsRow?

    /**
     * Communes dont le nom colle à la saisie, pour les suggestions de la barre de recherche.
     *
     * GLOB et non LIKE : `ref_commune.nom` est stocké en majuscules **accentuées**, que SQLite ne
     * sait pas ignorer. Les deux motifs sont construits par
     * [fr.geotower.utils.CommuneNameMatching], qui déplie chaque lettre de la saisie en la classe de
     * ses variantes ; `startsWithPattern` distingue « commence par » de « contient », pour que
     * « renn » sorte Rennes avant Saint-Renan. Balayage complet à chaque frappe assumé : la table
     * fait quelques dizaines de milliers de lignes de deux colonnes, et aucun index ne s'applique à
     * un motif. Le classement final revient à l'appelant, qui y ajoute la taille des communes.
     */
    @Query("""
        SELECT
            code_insee,
            nom,
            CASE WHEN nom GLOB :startsWithPattern THEN 1 ELSE 0 END AS starts_with
        FROM ref_commune
        WHERE nom GLOB :containsPattern
        ORDER BY starts_with DESC, LENGTH(nom), nom
        LIMIT :limit
    """)
    suspend fun searchCommunes(
        containsPattern: String,
        startsWithPattern: String,
        limit: Int
    ): List<CommuneNameRow>

    /**
     * Nombre de stations de chaque commune d'une courte liste, pour classer les suggestions.
     *
     * Sans ce comptage, « renn » sortirait Renno (Corse-du-Sud, 132 habitants) avant Rennes : à
     * défaut de population, la table ne porte que des noms, et le nombre de stations est le meilleur
     * indicateur de taille dont on dispose — accessoirement le plus pertinent ici. La liste passée
     * est celle des candidats déjà retenus, donc courte, et `code_insee` est indexé.
     */
    @Query("""
        SELECT code_insee, COUNT(*) AS count
        FROM localisation
        WHERE code_insee IN (:codesInsee)
        GROUP BY code_insee
    """)
    suspend fun countSitesByCommune(codesInsee: List<String>): List<CommuneSiteCountRow>

    /** Stations d'un département. Même projection que [getLocalisationsInBox], filtre INSEE au lieu de la bbox. */
    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.code_insee >= :inseeStart AND l.code_insee < :inseeEnd
    """)
    suspend fun getLocalisationsInInseeRange(inseeStart: String, inseeEnd: String): List<LocalisationEntity>

    /**
     * Sites « totalement en projet » d'une zone : aucune émission en service.
     * Même critère que [fr.geotower.data.models.isDeclaredActive] côté Kotlin, poussé en SQL
     * pour ne pas ramener toute la France quand le filtre « En projet uniquement » est actif
     * (le LIKE de SQLite est insensible à la casse sur l'ASCII).
     */
    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND COALESCE(t.has_active, 0) = 0
        AND COALESCE(st.libelle, '') NOT LIKE '%en service%'
        AND COALESCE(st.libelle, '') NOT LIKE '%techniquement%'
    """)
    suspend fun getProjectLocalisationsInBox(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<LocalisationEntity>

    // --- Géocodage des pannes générées localement (fr.geotower.data.outages) ---
    // Projections minimales, adossées aux index existants idx_localisation_insee et
    // idx_localisation_lat_lon (cf. GeoTowerDatabaseIndexes).

    @Query("""
        SELECT l.id_anfr, l.latitude, l.longitude, o.libelle AS operateur
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.code_insee = :codeInsee
    """)
    suspend fun getGeocodeSitesByInsee(codeInsee: String): List<OutageGeocodeSiteRow>

    @Query("""
        SELECT l.id_anfr, l.latitude, l.longitude, o.libelle AS operateur
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
    """)
    suspend fun getGeocodeSitesInBox(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<OutageGeocodeSiteRow>

    // Dates ANFR au format "JJ/MM/AAAA" -> on reconstruit "AAAAMMJJ" pour un MIN chronologique correct.
    @Query("""
        SELECT MIN(substr(v, 7, 4) || substr(v, 4, 2) || substr(v, 1, 2))
        FROM (
            SELECT COALESCE(NULLIF(date_service, ''), NULLIF(date_implantation, '')) AS v
            FROM technique
        )
        WHERE v IS NOT NULL AND length(v) >= 10
    """)
    suspend fun getOldestServiceDate(): String?

    data class BandDetailsRow(
        @ColumnInfo(name = "id_anfr") val idAnfr: String,
        @ColumnInfo(name = "details_frequences") val detailsFrequencesBlob: ByteArray?
    )

    @Query("""
        SELECT l.id_anfr, t.details_frequences
        FROM technique t
        INNER JOIN localisation l ON t.station_id = l.station_id
        WHERE l.id_anfr IN (:idAnfrs)
    """)
    suspend fun getDetailsFrequencesByIds(idAnfrs: List<String>): List<BandDetailsRow>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (
            (:selectedBandMask != 0 AND (l.band_mask & :selectedBandMask) != 0)
            OR (:detailBackedBandMask != 0 AND (l.tech_mask & 8) != 0)
            OR (:includeFh = 1 AND ((l.band_mask & 16384) != 0 OR COALESCE(l.azimuts_fh, '') != ''))
        )
    """)
    suspend fun getLocalisationsInBoxForRadioFilter(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        selectedBandMask: Int,
        detailBackedBandMask: Int,
        includeFh: Boolean
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            0 AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (
            (:selectedBandMask != 0 AND (l.band_mask & :selectedBandMask) != 0)
            OR (:detailBackedBandMask != 0 AND (l.tech_mask & 8) != 0)
            OR (:includeFh = 1 AND ((l.band_mask & 16384) != 0 OR COALESCE(l.azimuts_fh, '') != ''))
        )
    """)
    suspend fun getLocalisationsInBoxForRadioFilterFast(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        selectedBandMask: Int,
        detailBackedBandMask: Int,
        includeFh: Boolean
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (
            (:selectedBandMask != 0 AND (l.band_mask & :selectedBandMask) != 0)
            OR (:detailBackedBandMask != 0 AND (l.tech_mask & 8) != 0)
            OR (:includeFh = 1 AND ((l.band_mask & 16384) != 0 OR COALESCE(l.azimuts_fh, '') != ''))
        )
        AND l.operateur_id IN (:operatorIds)
    """)
    suspend fun getLocalisationsInBoxForRadioFilterForOperators(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        selectedBandMask: Int,
        detailBackedBandMask: Int,
        includeFh: Boolean,
        operatorIds: List<Int>
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            0 AS has_underground_support
        FROM localisation l
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (
            (:selectedBandMask != 0 AND (l.band_mask & :selectedBandMask) != 0)
            OR (:detailBackedBandMask != 0 AND (l.tech_mask & 8) != 0)
            OR (:includeFh = 1 AND ((l.band_mask & 16384) != 0 OR COALESCE(l.azimuts_fh, '') != ''))
        )
        AND l.operateur_id IN (:operatorIds)
    """)
    suspend fun getLocalisationsInBoxForRadioFilterFastForOperators(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        selectedBandMask: Int,
        detailBackedBandMask: Int,
        includeFh: Boolean,
        operatorIds: List<Int>
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.id_anfr IN (:idAnfrs)
        AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
    """)
    suspend fun getLocalisationsByIdsInBox(
        idAnfrs: List<String>,
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND UPPER(COALESCE(o.libelle, '')) LIKE '%' || UPPER(:operatorName) || '%'
        AND (
            COALESCE(st.libelle, '') IN ('En service', 'Techniquement opérationnel', 'Techniquement operationnel')
            OR COALESCE(t.has_active, 0) = 1
        )
    """)
    suspend fun getActiveLocalisationsInBoxByOperator(
        operatorName: String,
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND UPPER(COALESCE(o.libelle, '')) LIKE '%' || UPPER(:operatorName) || '%'
        AND (
            COALESCE(st.libelle, '') IN ('En service', 'Techniquement opérationnel', 'Techniquement operationnel')
            OR COALESCE(t.has_active, 0) = 1
        )
        ORDER BY (
            (l.latitude - :lat) * (l.latitude - :lat) +
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END) *
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END)
        ) ASC
        LIMIT :limit
    """)
    suspend fun getNearestActiveLocalisationsByOperator(
        operatorName: String,
        lat: Double,
        lon: Double,
        limit: Int
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (
            COALESCE(st.libelle, '') IN ('En service', 'Techniquement opérationnel', 'Techniquement operationnel')
            OR COALESCE(t.has_active, 0) = 1
        )
    """)
    suspend fun getActiveLocalisationsInBox(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            s.id_support,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            c.nom AS commune,
            t.adresse,
            COALESCE(n.libelle, CASE WHEN s.nat_id IS NULL THEN NULL ELSE 'Code Nature ' || CAST(s.nat_id AS TEXT) END) AS nature_support,
            s.hauteur,
            l.tech_mask,
            l.band_mask
        FROM localisation l
        LEFT JOIN support s ON l.station_id = s.station_id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_nature n ON s.nat_id = n.nat_id
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN ref_commune c ON l.code_insee = c.code_insee
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
          AND l.longitude BETWEEN :minLon AND :maxLon
          AND (
              COALESCE(st.libelle, '') IN ('En service', 'Techniquement opérationnel', 'Techniquement operationnel')
              OR COALESCE(t.has_active, 0) = 1
          )
    """)
    suspend fun getWearNearbySiteRows(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double
    ): List<WearNearbySiteRawRow>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND (
            COALESCE(st.libelle, '') IN ('En service', 'Techniquement opérationnel', 'Techniquement operationnel')
            OR COALESCE(t.has_active, 0) = 1
        )
        ORDER BY (
            (l.latitude - :lat) * (l.latitude - :lat) +
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END) *
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END)
        ) ASC
        LIMIT :limit
    """)
    suspend fun getNearestActiveLocalisations(
        lat: Double,
        lon: Double,
        limit: Int
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            NULL AS statut,
            0 AS has_active,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0
        ORDER BY (
            (l.latitude - :lat) * (l.latitude - :lat) +
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END) *
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END)
        ) ASC
        LIMIT 100
    """)
    suspend fun getNearest100(lat: Double, lon: Double): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            NULL AS statut,
            0 AS has_active,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0
        ORDER BY (
            (l.latitude - :lat) * (l.latitude - :lat) +
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END) *
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END)
        ) ASC
        LIMIT :limit
    """)
    suspend fun getNearest(
        lat: Double,
        lon: Double,
        limit: Int
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            NULL AS statut,
            0 AS has_active,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.operateur_id IN (:operatorIds)
        ORDER BY (
            (l.latitude - :lat) * (l.latitude - :lat) +
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END) *
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END)
        ) ASC
        LIMIT :limit
    """)
    suspend fun getNearestForOperators(
        lat: Double,
        lon: Double,
        operatorIds: List<Int>,
        limit: Int
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            NULL AS statut,
            0 AS has_active,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.is_zb = 1
        ORDER BY (
            (l.latitude - :lat) * (l.latitude - :lat) +
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END) *
            (CASE
                WHEN ABS(l.longitude - :lon) > 180 THEN 360 - ABS(l.longitude - :lon)
                ELSE ABS(l.longitude - :lon)
            END)
        ) ASC
        LIMIT :limit
    """)
    suspend fun getNearestZb(
        lat: Double,
        lon: Double,
        limit: Int
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            NULL AS statut,
            0 AS has_active,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND ((l.latitude - :lat) * (l.latitude - :lat) + (l.longitude - :lon) * (l.longitude - :lon)) <= :maxDistanceSquared
        ORDER BY ((l.latitude - :lat) * (l.latitude - :lat) + (l.longitude - :lon) * (l.longitude - :lon)) ASC
        LIMIT :limit
    """)
    suspend fun getNearestWithinRadius(
        lat: Double,
        lon: Double,
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        maxDistanceSquared: Double,
        limit: Int
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            NULL AS statut,
            0 AS has_active,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.operateur_id IN (:operatorIds)
        AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND ((l.latitude - :lat) * (l.latitude - :lat) + (l.longitude - :lon) * (l.longitude - :lon)) <= :maxDistanceSquared
        ORDER BY ((l.latitude - :lat) * (l.latitude - :lat) + (l.longitude - :lon) * (l.longitude - :lon)) ASC
        LIMIT :limit
    """)
    suspend fun getNearestForOperatorsWithinRadius(
        lat: Double,
        lon: Double,
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        maxDistanceSquared: Double,
        operatorIds: List<Int>,
        limit: Int
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            NULL AS statut,
            0 AS has_active,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.is_zb = 1
        AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND ((l.latitude - :lat) * (l.latitude - :lat) + (l.longitude - :lon) * (l.longitude - :lon)) <= :maxDistanceSquared
        ORDER BY ((l.latitude - :lat) * (l.latitude - :lat) + (l.longitude - :lon) * (l.longitude - :lon)) ASC
        LIMIT :limit
    """)
    suspend fun getNearestZbWithinRadius(
        lat: Double,
        lon: Double,
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        maxDistanceSquared: Double,
        limit: Int
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND ((l.latitude - :lat) * (l.latitude - :lat) + (l.longitude - :lon) * (l.longitude - :lon)) <= :maxDistanceSquared
        AND (
            COALESCE(st.libelle, '') IN ('En service', 'Techniquement opérationnel', 'Techniquement operationnel')
            OR COALESCE(t.has_active, 0) = 1
        )
        ORDER BY ((l.latitude - :lat) * (l.latitude - :lat) + (l.longitude - :lon) * (l.longitude - :lon)) ASC
        LIMIT :limit
    """)
    suspend fun getNearestActiveLocalisationsWithinRadius(
        lat: Double,
        lon: Double,
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        maxDistanceSquared: Double,
        limit: Int
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND UPPER(COALESCE(o.libelle, '')) LIKE '%' || UPPER(:operatorName) || '%'
        AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND ((l.latitude - :lat) * (l.latitude - :lat) + (l.longitude - :lon) * (l.longitude - :lon)) <= :maxDistanceSquared
        AND (
            COALESCE(st.libelle, '') IN ('En service', 'Techniquement opérationnel', 'Techniquement operationnel')
            OR COALESCE(t.has_active, 0) = 1
        )
        ORDER BY ((l.latitude - :lat) * (l.latitude - :lat) + (l.longitude - :lon) * (l.longitude - :lon)) ASC
        LIMIT :limit
    """)
    suspend fun getNearestActiveLocalisationsByOperatorWithinRadius(
        operatorName: String,
        lat: Double,
        lon: Double,
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        maxDistanceSquared: Double,
        limit: Int
    ): List<LocalisationEntity>

    @Query("""
        SELECT
            l.id_anfr,
            RTRIM(
                CASE WHEN (l.tech_mask & 1) != 0 THEN '2G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 2) != 0 THEN '3G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 4) != 0 THEN '4G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 8) != 0 THEN '5G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 16) != 0 THEN 'FH, ' ELSE '' END,
                ', '
            ) AS technologies,
            COALESCE(st.libelle, '') AS statut,
            t.date_implantation,
            t.date_service,
            t.date_modif,
            t.details_frequences AS details_frequences,
            t.adresse,
            t.details_azimuts_frequences AS details_azimuts_frequences
        FROM technique t
        INNER JOIN localisation l ON t.station_id = l.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE l.id_anfr = :idAnfr
    """)
    suspend fun getTechniqueDetailsRow(idAnfr: String): TechniqueDbRow?

    suspend fun getTechniqueDetails(idAnfr: String): TechniqueEntity? =
        getTechniqueDetailsRow(idAnfr)?.toTechniqueEntity()

    @Query("""
        SELECT
            l.id_anfr,
            s.id_support,
            COALESCE(n.libelle, CASE WHEN s.nat_id IS NULL THEN NULL ELSE 'Code Nature ' || CAST(s.nat_id AS TEXT) END) AS nature_support,
            COALESCE(p.libelle, 'Inconnu') AS proprietaire,
            COALESCE(e.libelle, CASE WHEN t.adm_id IS NULL THEN NULL ELSE 'Code Exploitant ' || CAST(t.adm_id AS TEXT) END) AS exploitant,
            s.hauteur,
            (
                SELECT GROUP_CONCAT(antenna_line, char(10))
                FROM (
                    SELECT DISTINCT
                        COALESCE(ta.libelle, 'Type inconnu (' || COALESCE(CAST(a.tae_id AS TEXT), '') || ')') ||
                        ' : ' || COALESCE(CAST(a.azimut AS TEXT), 'N/A') ||
                        '° (' || COALESCE(CAST(a.hauteur_bas AS TEXT), 'N/A') || 'm)' ||
                        ' [AER_ID: ' || a.aer_id || ']' AS antenna_line
                    FROM antenne a
                    LEFT JOIN ref_type_antenne ta ON a.tae_id = ta.tae_id
                    WHERE a.station_id = s.station_id
                    AND a.id_support = s.id_support
                    AND a.is_fh = 0
                    ORDER BY a.azimut
                )
            ) AS azimuts_et_types
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        LEFT JOIN technique t ON s.station_id = t.station_id
        LEFT JOIN ref_nature n ON s.nat_id = n.nat_id
        LEFT JOIN ref_proprietaire p ON s.tpo_id = p.tpo_id
        LEFT JOIN ref_exploitant e ON t.adm_id = e.adm_id
        WHERE l.id_anfr = :idAnfr
    """)
    suspend fun getPhysiqueDetails(idAnfr: String): List<PhysiqueEntity>

    @Query("""
        SELECT
            l.id_anfr,
            RTRIM(
                CASE WHEN (l.tech_mask & 1) != 0 THEN '2G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 2) != 0 THEN '3G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 4) != 0 THEN '4G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 8) != 0 THEN '5G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 16) != 0 THEN 'FH, ' ELSE '' END,
                ', '
            ) AS technologies,
            COALESCE(st.libelle, '') AS statut,
            t.date_implantation,
            t.date_service,
            t.date_modif,
            t.details_frequences AS details_frequences,
            t.adresse,
            t.details_azimuts_frequences AS details_azimuts_frequences
        FROM technique t
        INNER JOIN localisation l ON t.station_id = l.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE l.id_anfr IN (:idAnfrs)
    """)
    suspend fun getTechniqueDetailsRowsByIds(idAnfrs: List<String>): List<TechniqueDbRow>

    suspend fun getTechniqueDetailsByIds(idAnfrs: List<String>): List<TechniqueEntity> =
        getTechniqueDetailsRowsByIds(idAnfrs).map { it.toTechniqueEntity() }

    @Query("""
        SELECT
            l.id_anfr,
            RTRIM(
                CASE WHEN (l.tech_mask & 1) != 0 THEN '2G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 2) != 0 THEN '3G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 4) != 0 THEN '4G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 8) != 0 THEN '5G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 16) != 0 THEN 'FH, ' ELSE '' END,
                ', '
            ) AS technologies,
            COALESCE(st.libelle, '') AS statut,
            t.date_implantation,
            t.date_service,
            t.date_modif,
            NULL AS details_frequences,
            t.adresse,
            NULL AS details_azimuts_frequences
        FROM technique t
        INNER JOIN localisation l ON t.station_id = l.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE l.id_anfr IN (:idAnfrs)
    """)
    suspend fun getTechniqueSummariesByIds(idAnfrs: List<String>): List<TechniqueEntity>

    @Query("""
        SELECT
            l.id_anfr,
            s.id_support,
            COALESCE(n.libelle, CASE WHEN s.nat_id IS NULL THEN NULL ELSE 'Code Nature ' || CAST(s.nat_id AS TEXT) END) AS nature_support,
            COALESCE(p.libelle, 'Inconnu') AS proprietaire,
            COALESCE(e.libelle, CASE WHEN t.adm_id IS NULL THEN NULL ELSE 'Code Exploitant ' || CAST(t.adm_id AS TEXT) END) AS exploitant,
            s.hauteur,
            (
                SELECT GROUP_CONCAT(antenna_line, char(10))
                FROM (
                    SELECT DISTINCT
                        COALESCE(ta.libelle, 'Type inconnu (' || COALESCE(CAST(a.tae_id AS TEXT), '') || ')') ||
                        ' : ' || COALESCE(CAST(a.azimut AS TEXT), 'N/A') ||
                        '° (' || COALESCE(CAST(a.hauteur_bas AS TEXT), 'N/A') || 'm)' ||
                        ' [AER_ID: ' || a.aer_id || ']' AS antenna_line
                    FROM antenne a
                    LEFT JOIN ref_type_antenne ta ON a.tae_id = ta.tae_id
                    WHERE a.station_id = s.station_id
                    AND a.id_support = s.id_support
                    AND a.is_fh = 0
                    ORDER BY a.azimut
                )
            ) AS azimuts_et_types
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        LEFT JOIN technique t ON s.station_id = t.station_id
        LEFT JOIN ref_nature n ON s.nat_id = n.nat_id
        LEFT JOIN ref_proprietaire p ON s.tpo_id = p.tpo_id
        LEFT JOIN ref_exploitant e ON t.adm_id = e.adm_id
        WHERE l.id_anfr IN (:idAnfrs)
    """)
    suspend fun getPhysiqueDetailsByIds(idAnfrs: List<String>): List<PhysiqueEntity>

    @Query("""
        SELECT
            l.id_anfr,
            s.id_support,
            COALESCE(n.libelle, CASE WHEN s.nat_id IS NULL THEN NULL ELSE 'Code Nature ' || CAST(s.nat_id AS TEXT) END) AS nature_support,
            COALESCE(p.libelle, 'Inconnu') AS proprietaire,
            COALESCE(e.libelle, CASE WHEN t.adm_id IS NULL THEN NULL ELSE 'Code Exploitant ' || CAST(t.adm_id AS TEXT) END) AS exploitant,
            s.hauteur,
            NULL AS azimuts_et_types
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        LEFT JOIN technique t ON s.station_id = t.station_id
        LEFT JOIN ref_nature n ON s.nat_id = n.nat_id
        LEFT JOIN ref_proprietaire p ON s.tpo_id = p.tpo_id
        LEFT JOIN ref_exploitant e ON t.adm_id = e.adm_id
        WHERE l.id_anfr IN (:idAnfrs)
    """)
    suspend fun getPhysiqueSummariesByIds(idAnfrs: List<String>): List<PhysiqueEntity>

    @Query("""
        SELECT
            l.id_anfr,
            s.id_support,
            'Antenne à faisceau orientable' AS type_fh,
            (
                SELECT GROUP_CONCAT(antenna_line, char(10))
                FROM (
                    SELECT DISTINCT
                        COALESCE(ta.libelle, 'Type inconnu (' || COALESCE(CAST(a.tae_id AS TEXT), '') || ')') ||
                        ' : ' || COALESCE(CAST(a.azimut AS TEXT), 'N/A') ||
                        '° (' || COALESCE(CAST(a.hauteur_bas AS TEXT), 'N/A') || 'm)' ||
                        ' [AER_ID: ' || a.aer_id || ']' AS antenna_line
                    FROM antenne a
                    LEFT JOIN ref_type_antenne ta ON a.tae_id = ta.tae_id
                    WHERE a.station_id = s.station_id
                    AND a.id_support = s.id_support
                    AND a.is_fh = 1
                    ORDER BY a.azimut
                )
            ) AS azimuts_fh
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        WHERE l.id_anfr = :idAnfr
        AND EXISTS (
            SELECT 1 FROM antenne a
            WHERE a.station_id = s.station_id
            AND a.id_support = s.id_support
            AND a.is_fh = 1
        )
    """)
    suspend fun getFaisceauxDetails(idAnfr: String): List<FaisceauxEntity>

    /** Antennes brutes d'un site (toutes, FH compris — le filtrage is_fh se fait côté moteur de couverture). */
    @Query("SELECT a.* FROM antenne a INNER JOIN localisation l ON a.station_id = l.station_id WHERE l.id_anfr = :idAnfr")
    suspend fun getAntennesByIdAnfr(idAnfr: String): List<AntenneDbEntity>

    /** Masques service/système d'une station (mobile OU non-mobile). */
    @Query("""
        SELECT l.service_mask AS service_mask, l.system_mask AS system_mask
        FROM localisation l
        WHERE l.id_anfr = :idAnfr
           OR (:idAnfr != '' AND :idAnfr NOT GLOB '*[^0-9]*' AND l.id_anfr = printf('%010d', CAST(:idAnfr AS INTEGER)))
        LIMIT 1
    """)
    suspend fun getStationMasksByIdAnfr(idAnfr: String): StationMasksRow?

    /** Recherche stricte d'une station (mobile OU non-mobile) par id_anfr. */
    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, '') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE l.id_anfr = :exactId
           OR (:exactId != '' AND :exactId NOT GLOB '*[^0-9]*' AND l.id_anfr = printf('%010d', CAST(:exactId AS INTEGER)))
    """)
    suspend fun getAnyAntennasByExactId(exactId: String): List<LocalisationEntity>

    /** Libellés de type d'antenne (tae_id → libelle), pour classer omni / sectorielle. */
    @Query("SELECT * FROM ref_type_antenne")
    suspend fun getAntennaTypes(): List<RefTypeAntenneDbEntity>

    /** Position + opérateur d'un site, pour la couverture théorique. */
    @Query("""
        SELECT
            l.id_anfr AS id_anfr,
            l.latitude AS latitude,
            l.longitude AS longitude,
            o.libelle AS operateur,
            (SELECT MAX(sup.hauteur) FROM support sup WHERE sup.station_id = l.station_id) AS support_height
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.id_anfr = :idAnfr
        LIMIT 1
    """)
    suspend fun getCoverageSiteLocation(idAnfr: String): CoverageSiteLocationEntity?

    @Query("""
        SELECT
            l.id_anfr,
            s.hauteur AS hauteur,
            n.libelle AS nature
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        LEFT JOIN ref_nature n ON s.nat_id = n.nat_id
        WHERE l.id_anfr IN (:idAnfrs)
        ORDER BY s.hauteur DESC
    """)
    suspend fun getSupportInfoForAnfrIds(idAnfrs: List<String>): List<SiteSupportInfoRow>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (:showOnlyZbSites = 0 OR l.is_zb = 1)
        AND (:hideUndergroundSites = 0 OR l.station_id NOT IN (
            SELECT underground_support.station_id
            FROM support underground_support
            JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
            WHERE underground_nature.libelle = 'Intérieur sous-terrain'
        ))
        GROUP BY ROUND(l.latitude / 2.5), ROUND(l.longitude / 3.0)
    """)
    suspend fun getL1Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double, hideUndergroundSites: Boolean, showOnlyZbSites: Boolean): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (:showOnlyZbSites = 0 OR l.is_zb = 1)
        AND (:hideUndergroundSites = 0 OR l.station_id NOT IN (
            SELECT underground_support.station_id
            FROM support underground_support
            JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
            WHERE underground_nature.libelle = 'Intérieur sous-terrain'
        ))
        GROUP BY ROUND(l.latitude / 1.0), ROUND(l.longitude / 1.2)
    """)
    suspend fun getL2Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double, hideUndergroundSites: Boolean, showOnlyZbSites: Boolean): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (:showOnlyZbSites = 0 OR l.is_zb = 1)
        AND (:hideUndergroundSites = 0 OR l.station_id NOT IN (
            SELECT underground_support.station_id
            FROM support underground_support
            JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
            WHERE underground_nature.libelle = 'Intérieur sous-terrain'
        ))
        GROUP BY ROUND(l.latitude / 0.4), ROUND(l.longitude / 0.5)
    """)
    suspend fun getL3Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double, hideUndergroundSites: Boolean, showOnlyZbSites: Boolean): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (:showOnlyZbSites = 0 OR l.is_zb = 1)
        AND (:hideUndergroundSites = 0 OR l.station_id NOT IN (
            SELECT underground_support.station_id
            FROM support underground_support
            JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
            WHERE underground_nature.libelle = 'Intérieur sous-terrain'
        ))
        GROUP BY ROUND(l.latitude / 0.15), ROUND(l.longitude / 0.2)
    """)
    suspend fun getL4Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double, hideUndergroundSites: Boolean, showOnlyZbSites: Boolean): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (:showOnlyZbSites = 0 OR l.is_zb = 1)
        AND (:hideUndergroundSites = 0 OR l.station_id NOT IN (
            SELECT underground_support.station_id
            FROM support underground_support
            JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
            WHERE underground_nature.libelle = 'Intérieur sous-terrain'
        ))
        GROUP BY ROUND(l.latitude, 1), ROUND(l.longitude, 1)
    """)
    suspend fun getL5Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double, hideUndergroundSites: Boolean, showOnlyZbSites: Boolean): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (:showOnlyZbSites = 0 OR l.is_zb = 1)
        AND (:hideUndergroundSites = 0 OR l.station_id NOT IN (
            SELECT underground_support.station_id
            FROM support underground_support
            JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
            WHERE underground_nature.libelle = 'Intérieur sous-terrain'
        ))
        GROUP BY ROUND(l.latitude / 0.05), ROUND(l.longitude / 0.06)
    """)
    suspend fun getL6Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double, hideUndergroundSites: Boolean, showOnlyZbSites: Boolean): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        AND (:showOnlyZbSites = 0 OR l.is_zb = 1)
        AND (:hideUndergroundSites = 0 OR l.station_id NOT IN (
            SELECT underground_support.station_id
            FROM support underground_support
            JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
            WHERE underground_nature.libelle = 'Intérieur sous-terrain'
        ))
        GROUP BY ROUND(l.latitude / 0.02), ROUND(l.longitude / 0.025)
    """)
    suspend fun getL7Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double, hideUndergroundSites: Boolean, showOnlyZbSites: Boolean): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        GROUP BY ROUND(l.latitude / 2.5), ROUND(l.longitude / 3.0)
    """)
    suspend fun getFastL1Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        GROUP BY ROUND(l.latitude / 1.0), ROUND(l.longitude / 1.2)
    """)
    suspend fun getFastL2Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        GROUP BY ROUND(l.latitude / 0.4), ROUND(l.longitude / 0.5)
    """)
    suspend fun getFastL3Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        GROUP BY ROUND(l.latitude / 0.15), ROUND(l.longitude / 0.2)
    """)
    suspend fun getFastL4Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        GROUP BY ROUND(l.latitude, 1), ROUND(l.longitude, 1)
    """)
    suspend fun getFastL5Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        GROUP BY ROUND(l.latitude / 0.05), ROUND(l.longitude / 0.06)
    """)
    suspend fun getFastL6Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<DbCluster>

    @Query("""
        SELECT
            AVG(l.latitude) AS centerLat,
            AVG(l.longitude) AS centerLon,
            COUNT(l.id_anfr) AS count,
            GROUP_CONCAT(DISTINCT COALESCE(o.libelle, 'Inconnu')) AS operators,
            MIN(l.id_anfr) AS singleIdAnfr
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE (l.service_mask & 1) != 0 AND l.latitude BETWEEN :minLat AND :maxLat
        AND l.longitude BETWEEN :minLon AND :maxLon
        GROUP BY ROUND(l.latitude / 0.02), ROUND(l.longitude / 0.025)
    """)
    suspend fun getFastL7Clusters(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<DbCluster>

    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0
        AND (
            l.id_anfr = :query
            OR l.id_anfr LIKE :query || '%'
            OR UPPER(COALESCE(l.arcep_nidt, '')) LIKE UPPER(:query) || '%'
            OR (LENGTH(:query) >= 4 AND l.id_anfr LIKE '%' || :query || '%')
            OR (LENGTH(:query) >= 4 AND UPPER(COALESCE(l.arcep_nidt, '')) LIKE '%' || UPPER(:query) || '%')
            OR (LENGTH(:query) >= 4 AND l.station_id IN (SELECT station_id FROM support WHERE id_support LIKE '%' || :query || '%'))
        )
        LIMIT 50
    """)
    suspend fun searchAntennasById(query: String): List<LocalisationEntity>

    @Query("""
        SELECT DISTINCT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        LEFT JOIN support s ON l.station_id = s.station_id
        LEFT JOIN ref_nature n ON s.nat_id = n.nat_id
        LEFT JOIN ref_proprietaire p ON s.tpo_id = p.tpo_id
        LEFT JOIN ref_commune c ON l.code_insee = c.code_insee
        WHERE (l.service_mask & 1) != 0 AND l.id_anfr LIKE '%' || :query || '%'
           OR UPPER(COALESCE(o.libelle, '')) LIKE '%' || UPPER(:query) || '%'
           OR UPPER(COALESCE(l.arcep_nidt, '')) LIKE '%' || UPPER(:query) || '%'
           OR UPPER(COALESCE(l.code_insee, '')) LIKE '%' || UPPER(:query) || '%'
           OR UPPER(COALESCE(c.nom, '')) LIKE '%' || UPPER(:query) || '%'
           OR UPPER(COALESCE(t.adresse, '')) LIKE '%' || UPPER(:query) || '%'
           OR UPPER(COALESCE(s.id_support, '')) LIKE '%' || UPPER(:query) || '%'
           OR UPPER(COALESCE(n.libelle, '')) LIKE '%' || UPPER(:query) || '%'
           OR UPPER(COALESCE(p.libelle, '')) LIKE '%' || UPPER(:query) || '%'
           OR (UPPER(:query) LIKE '%2G%' AND (l.tech_mask & 1) != 0)
           OR (UPPER(:query) LIKE '%3G%' AND (l.tech_mask & 2) != 0)
           OR (UPPER(:query) LIKE '%4G%' AND (l.tech_mask & 4) != 0)
           OR (UPPER(:query) LIKE '%5G%' AND (l.tech_mask & 8) != 0)
           OR (UPPER(:query) LIKE '%FH%' AND (l.tech_mask & 16) != 0)
           OR (UPPER(:query) LIKE '%600%' AND (l.band_mask & 589824) != 0)
           OR (UPPER(:query) LIKE '%700%' AND (l.band_mask & 1040) != 0)
           OR (UPPER(:query) LIKE '%800%' AND (l.band_mask & 32) != 0)
           OR (UPPER(:query) LIKE '%850%' AND (l.band_mask & 1048576) != 0)
           OR (UPPER(:query) LIKE '%900%' AND (l.band_mask & 69) != 0)
           OR (UPPER(:query) LIKE '%1400%' AND (l.band_mask & 2097152) != 0)
           OR (UPPER(:query) LIKE '%1800%' AND (l.band_mask & 130) != 0)
           OR (UPPER(:query) LIKE '%1900%' AND (l.band_mask & 8421376) != 0)
           OR (UPPER(:query) LIKE '%2000%' AND (l.band_mask & 16777216) != 0)
           OR (UPPER(:query) LIKE '%2100%' AND (l.band_mask & 2312) != 0)
           OR (UPPER(:query) LIKE '%2300%' AND (l.band_mask & 131072) != 0)
           OR (UPPER(:query) LIKE '%2600%' AND (l.band_mask & 33554944) != 0)
           OR (UPPER(:query) LIKE '%3500%' AND (l.band_mask & 266240) != 0)
           OR (UPPER(:query) LIKE '%3800%' AND (l.band_mask & 67108864) != 0)
           OR (UPPER(:query) LIKE '%4200%' AND (l.band_mask & 4194304) != 0)
           OR ((UPPER(:query) LIKE '%26000%' OR UPPER(:query) LIKE '%26GHZ%' OR UPPER(:query) LIKE '%26 GHZ%') AND (l.band_mask & 8192) != 0)
           OR EXISTS (
                SELECT 1
                FROM antenne a
                LEFT JOIN ref_type_antenne ta ON a.tae_id = ta.tae_id
                WHERE a.station_id = l.station_id
                AND UPPER(COALESCE(ta.libelle, '')) LIKE '%' || UPPER(:query) || '%'
                LIMIT 1
           )
           OR UPPER(COALESCE(t.details_frequences, '')) LIKE '%' || UPPER(:query) || '%'
        LIMIT :limit
    """)
    suspend fun searchAntennasByText(query: String, limit: Int): List<LocalisationEntity>

    @Query("""
        SELECT DISTINCT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        INNER JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND UPPER(COALESCE(t.adresse, '')) LIKE '%' || UPPER(:query) || '%'
        LIMIT :limit
    """)
    suspend fun searchAntennasByAddress(query: String, limit: Int): List<LocalisationEntity>

    /**
     * Les trois comparaisons sur `id_support` portent sur des expressions **constantes** (elles ne
     * dépendent pas de la ligne) : SQLite peut donc utiliser `idx_support_id_support`. La forme
     * précédente, `CAST(id_support AS INTEGER) = CAST(:exactId AS INTEGER)`, obligeait à balayer
     * toute la table `support` à chaque ouverture de fiche. Les variantes couvrent les zéros de
     * tête côté paramètre (id_anfr complété sur 10 chiffres) comme côté base.
     */
    @Query("""
        SELECT
            l.id_anfr,
            COALESCE(o.libelle, 'Inconnu') AS operateur,
            l.latitude,
            l.longitude,
            l.azimuts,
            l.code_insee,
            l.azimuts_fh,
            l.tech_mask,
            l.band_mask,
            l.arcep_nidt,
            l.is_zb,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            CASE WHEN EXISTS (
                SELECT 1
                FROM support underground_support
                LEFT JOIN ref_nature underground_nature ON underground_support.nat_id = underground_nature.nat_id
                WHERE underground_support.station_id = l.station_id
                AND underground_nature.libelle = 'Intérieur sous-terrain'
            ) THEN 1 ELSE 0 END AS has_underground_support
        FROM localisation l
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.id_anfr = :exactId
        OR (
            :exactId != ''
            AND
            :exactId NOT GLOB '*[^0-9]*'
            AND l.id_anfr = printf('%010d', CAST(:exactId AS INTEGER))
        )
        OR l.station_id IN (
            SELECT station_id
            FROM support
            WHERE id_support = :exactId
            OR (
                :exactId != ''
                AND
                :exactId NOT GLOB '*[^0-9]*'
                AND id_support = CAST(CAST(:exactId AS INTEGER) AS TEXT)
            )
            OR (
                :exactId != ''
                AND
                :exactId NOT GLOB '*[^0-9]*'
                AND id_support = printf('%010d', CAST(:exactId AS INTEGER))
            )
        )
    """)
    suspend fun getAntennasByExactId(exactId: String): List<LocalisationEntity>

    @Query("""
        SELECT COUNT(DISTINCT s.id_support)
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE UPPER(TRIM(o.libelle)) IN (:operatorNames)
    """)
    suspend fun getUniqueSupportCountByOperator(operatorNames: List<String>): Int

    @Query("""
        SELECT COUNT(DISTINCT s.id_support)
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE UPPER(TRIM(o.libelle)) IN (:operatorNames)
        AND (
            COALESCE(t.has_active, 0) = 1
            OR COALESCE(st.libelle, '') IN ('En service', 'Techniquement opérationnel', 'Techniquement operationnel')
        )
    """)
    suspend fun getActiveUniqueSupportCountByOperator(operatorNames: List<String>): Int

    @Query("""
        SELECT COUNT(DISTINCT s.id_support)
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE UPPER(TRIM(o.libelle)) IN (:operatorNames)
        AND (l.tech_mask & 1) != 0
    """)
    suspend fun get2GSupportCountByOperator(operatorNames: List<String>): Int

    @Query("""
        SELECT COUNT(DISTINCT s.id_support)
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE UPPER(TRIM(o.libelle)) IN (:operatorNames)
        AND (l.tech_mask & 2) != 0
    """)
    suspend fun get3GSupportCountByOperator(operatorNames: List<String>): Int

    @Query("""
        SELECT COUNT(DISTINCT s.id_support)
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE UPPER(TRIM(o.libelle)) IN (:operatorNames)
        AND (l.tech_mask & 4) != 0
    """)
    suspend fun get4GSupportCountByOperator(operatorNames: List<String>): Int

    @Query("""
        SELECT COUNT(DISTINCT s.id_support)
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE UPPER(TRIM(o.libelle)) IN (:operatorNames)
        AND (l.tech_mask & 8) != 0
    """)
    suspend fun get5GSupportCountByOperator(operatorNames: List<String>): Int

    @Query("""
        SELECT COUNT(DISTINCT s.id_support)
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        WHERE UPPER(TRIM(o.libelle)) IN (:operatorNames)
        AND (l.band_mask & :bandMask) != 0
    """)
    suspend fun getSupportCountByOperatorAndBand(operatorNames: List<String>, bandMask: Int): Int

    @Query("""
        SELECT
            AVG(l.latitude) AS avg_lat,
            AVG(l.longitude) AS avg_lon,
            COUNT(*) AS cnt
        FROM localisation l
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE (l.service_mask & 1) != 0 AND l.operateur_id IN (:operatorIds)
        AND (:techMask = 0 OR (l.tech_mask & :techMask) != 0)
        AND (:bandMask = 0 OR (l.band_mask & :bandMask) != 0)
        AND (
            :activeOnly = 0
            OR COALESCE(t.has_active, 0) = 1
            OR COALESCE(st.libelle, '') IN ('En service', 'Techniquement opérationnel', 'Techniquement operationnel')
        )
        AND (
            :regionMode = 0
            OR (:regionMode = 1 AND (l.latitude < 41.0 OR l.latitude > 52.0 OR l.longitude < -6.0 OR l.longitude > 10.5))
            OR (:regionMode = 2 AND l.latitude BETWEEN 41.0 AND 52.0 AND l.longitude BETWEEN -6.0 AND 10.5)
        )
        GROUP BY CAST(ROUND(l.latitude) AS INTEGER), CAST(ROUND(l.longitude) AS INTEGER)
        ORDER BY cnt DESC
        LIMIT 1
    """)
    suspend fun getDensestOperatorLocation(
        operatorIds: List<Int>,
        techMask: Int,
        bandMask: Int,
        activeOnly: Int,
        regionMode: Int
    ): OperatorDensestLocationRow?

    @Query("""
        SELECT DISTINCT
            s.id_support,
            l.tech_mask,
            l.band_mask,
            COALESCE(st.libelle, '') AS statut,
            COALESCE(t.has_active, 0) AS has_active,
            COALESCE(NULLIF(t.date_service, ''), NULLIF(t.date_implantation, '')) AS date_service,
            t.details_frequences AS details_frequences
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        INNER JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN technique t ON l.station_id = t.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE UPPER(TRIM(o.libelle)) IN (:operatorNames)
    """)
    suspend fun getSupportRadioStatsRowsByOperator(operatorNames: List<String>): List<SupportRadioStatsRow>

    @Query("""
        SELECT
            category,
            item_key,
            COALESCE(MAX(label), '') AS label,
            CAST(SUM(total_count) AS INTEGER) AS total_count,
            CAST(SUM(active_count) AS INTEGER) AS active_count
        FROM radio_stat_current
        WHERE UPPER(operator_name) IN (:operatorNames)
        GROUP BY category, item_key
    """)
    suspend fun getCurrentRadioStatsByOperator(operatorNames: List<String>): List<RadioStatRow>

    @Query("""
        SELECT
            week_key,
            week_start,
            source_date,
            category,
            item_key,
            COALESCE(MAX(label), '') AS label,
            CAST(SUM(total_count) AS INTEGER) AS total_count,
            CAST(SUM(active_count) AS INTEGER) AS active_count
        FROM radio_stat_weekly
        WHERE operator_name IN (:operatorNames)
        GROUP BY week_key, week_start, source_date, category, item_key
        ORDER BY COALESCE(week_start, source_date, week_key) ASC, week_key ASC
    """)
    suspend fun getWeeklyRadioStatsByOperator(operatorNames: List<String>): List<WeeklyRadioStatRow>

    @Query("""
        SELECT
            l.id_anfr,
            s.id_support,
            COALESCE(n.libelle, CASE WHEN s.nat_id IS NULL THEN NULL ELSE 'Code Nature ' || CAST(s.nat_id AS TEXT) END) AS nature_support,
            COALESCE(p.libelle, 'Inconnu') AS proprietaire,
            COALESCE(e.libelle, CASE WHEN t.adm_id IS NULL THEN NULL ELSE 'Code Exploitant ' || CAST(t.adm_id AS TEXT) END) AS exploitant,
            s.hauteur,
            (
                SELECT GROUP_CONCAT(antenna_line, char(10))
                FROM (
                    SELECT DISTINCT
                        COALESCE(ta.libelle, 'Type inconnu (' || COALESCE(CAST(a.tae_id AS TEXT), '') || ')') ||
                        ' : ' || COALESCE(CAST(a.azimut AS TEXT), 'N/A') ||
                        '° (' || COALESCE(CAST(a.hauteur_bas AS TEXT), 'N/A') || 'm)' ||
                        ' [AER_ID: ' || a.aer_id || ']' AS antenna_line
                    FROM antenne a
                    LEFT JOIN ref_type_antenne ta ON a.tae_id = ta.tae_id
                    WHERE a.station_id = s.station_id
                    AND a.id_support = s.id_support
                    AND a.is_fh = 0
                    ORDER BY a.azimut
                )
            ) AS azimuts_et_types
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        LEFT JOIN technique t ON s.station_id = t.station_id
        LEFT JOIN ref_nature n ON s.nat_id = n.nat_id
        LEFT JOIN ref_proprietaire p ON s.tpo_id = p.tpo_id
        LEFT JOIN ref_exploitant e ON t.adm_id = e.adm_id
        WHERE l.id_anfr = :idAnfr
    """)
    suspend fun getPhysiqueByAnfr(idAnfr: String): List<PhysiqueEntity>

    @Query("""
        SELECT
            l.id_anfr,
            RTRIM(
                CASE WHEN (l.tech_mask & 1) != 0 THEN '2G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 2) != 0 THEN '3G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 4) != 0 THEN '4G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 8) != 0 THEN '5G, ' ELSE '' END ||
                CASE WHEN (l.tech_mask & 16) != 0 THEN 'FH, ' ELSE '' END,
                ', '
            ) AS technologies,
            COALESCE(st.libelle, '') AS statut,
            t.date_implantation,
            t.date_service,
            t.date_modif,
            t.details_frequences AS details_frequences,
            t.adresse,
            t.details_azimuts_frequences AS details_azimuts_frequences
        FROM technique t
        INNER JOIN localisation l ON t.station_id = l.station_id
        LEFT JOIN ref_statut st ON t.statut_id = st.id
        WHERE l.id_anfr = :idAnfr
    """)
    suspend fun getTechniqueRowsByAnfr(idAnfr: String): List<TechniqueDbRow>

    suspend fun getTechniqueByAnfr(idAnfr: String): List<TechniqueEntity> =
        getTechniqueRowsByAnfr(idAnfr).map { it.toTechniqueEntity() }

    @Query("""
        SELECT
            l.id_anfr AS id_anfr,
            s.id_support AS id_support,
            t.adresse AS adresse,
            o.libelle AS operateur,
            c.nom AS commune,
            l.latitude AS latitude,
            l.longitude AS longitude
        FROM support s
        INNER JOIN localisation l ON s.station_id = l.station_id
        LEFT JOIN technique t ON s.station_id = t.station_id
        LEFT JOIN ref_operateur o ON l.operateur_id = o.id
        LEFT JOIN ref_commune c ON l.code_insee = c.code_insee
        WHERE s.id_support = :scopeId OR l.id_anfr = :scopeId
        LIMIT 60
    """)
    suspend fun getFavoriteScopeSiteRows(scopeId: String): List<FavoriteScopeSiteRow>

    /**
     * Codes INSEE des stations les plus proches d'un point, du plus proche au plus lointain, pour
     * deviner le departement courant. La boite est passee par l'appelant : sans station dedans, la
     * liste est vide plutot que d'elargir la recherche a la France entiere.
     *
     * `lonScale` vaut cos(latitude) : sans lui, un degre de longitude (~73 km chez nous) pesant
     * autant qu'un degre de latitude (~111 km), la station « la plus proche » pouvait etre celle
     * d'a cote, de l'autre cote d'une limite departementale. L'appelant vote ensuite sur ces
     * quelques stations pour qu'une seule mal placee ne fasse pas basculer le resultat.
     */
    @Query("""
        SELECT code_insee
        FROM localisation
        WHERE latitude BETWEEN :minLat AND :maxLat
        AND longitude BETWEEN :minLon AND :maxLon
        AND code_insee IS NOT NULL
        ORDER BY (
            (latitude - :lat) * (latitude - :lat) +
            (longitude - :lon) * (longitude - :lon) * :lonScale * :lonScale
        )
        LIMIT :limit
    """)
    suspend fun getNearestCodesInsee(
        lat: Double,
        lon: Double,
        lonScale: Double,
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        limit: Int
    ): List<String>

    /**
     * Stats par departement. Ces deux tables sont ajoutees par le serveur (fr_dept_stats.py) et
     * volontairement absentes du schema Room : les declarer en entites changerait l'identity_hash
     * de la base preconstruite, donc imposerait un bump de schema et un retelechargement complet.
     *
     * D'ou [RawQuery], que Room ne verifie pas a la compilation. Si la table n'existe pas - base
     * telechargee avant cette fonctionnalite, ou base generee sur l'appareil, qui cree les tables
     * mais ne les remplit pas - la requete leve et l'appelant retombe sur une liste vide.
     */
    @RawQuery
    suspend fun getDepartmentStatsRaw(query: SupportSQLiteQuery): List<DepartmentStatRow>

    @RawQuery
    suspend fun getDepartmentOperatorTechStatsRaw(query: SupportSQLiteQuery): List<DepartmentOperatorTechRow>

    @RawQuery
    suspend fun countRaw(query: SupportSQLiteQuery): Int

    @RawQuery
    suspend fun getFhLinksRaw(query: SupportSQLiteQuery): List<FhLinkDbRow>
}

data class FhLinkDbRow(
    val id_anfr_a: String,
    val lat_a: Double,
    val lon_a: Double,
    val id_anfr_b: String,
    val lat_b: Double,
    val lon_b: Double,
    val operateur_id: Int?,
    val adm_id: Int?,
    val operator_label: String?,
    val azimut_ab: Double,
    val distance_m: Int,
)

data class StationMasksRow(
    @ColumnInfo(name = "service_mask") val serviceMask: Int,
    @ColumnInfo(name = "system_mask") val systemMask: Int,
)
