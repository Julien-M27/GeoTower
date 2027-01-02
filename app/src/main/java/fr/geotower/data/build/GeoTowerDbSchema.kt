package fr.geotower.data.build

/**
 * Schema exact de `geotower_fr.db` reproduit a l'identique depuis le builder serveur
 * (`create_schema` de docs/server/build_fr_anfr_db.py, `ensure_stats_tables` de
 * docs/server/fr_anfr_stats.py et `ensure_dept_stat_tables` de docs/server/fr_dept_stats.py),
 * plus les estampilles Room.
 *
 * La DDL est reproduite verbatim pour que la base construite localement soit acceptee
 * a la fois par [fr.geotower.data.db.GeoTowerDatabaseValidator] (structure) et par Room
 * (identity_hash + user_version). Ne pas s'ecarter de ces chaines sans mettre a jour le
 * builder serveur ET l'identity_hash du schema Room.
 */
object GeoTowerDbSchema {
    const val SCHEMA_VERSION = 11
    const val COUNTRY_CODE = "FR"
    const val COUNTRY_NAME = "France"
    const val SOURCE = "ANFR"

    /**
     * Identity hash du schema Room. Doit rester synchronise avec `ROOM_IDENTITY_HASH`
     * de build_fr_anfr_db.py et avec le schema des entites Room. S'il change, Room refuse
     * d'ouvrir la base.
     */
    const val ROOM_IDENTITY_HASH = "2bec00b398155955b222437f086726ef"

    /** DDL des tables, dans l'ordre du builder serveur. */
    val CREATE_TABLE_STATEMENTS: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `localisation` (`station_id` INTEGER NOT NULL, `id_anfr` TEXT NOT NULL, `operateur_id` INTEGER, `latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `azimuts` TEXT, `code_insee` TEXT, `azimuts_fh` TEXT, `tech_mask` INTEGER NOT NULL, `band_mask` INTEGER NOT NULL, `arcep_nidt` TEXT, `is_zb` INTEGER NOT NULL, `service_mask` INTEGER NOT NULL, `system_mask` INTEGER NOT NULL, PRIMARY KEY(`station_id`))",
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_localisation_id_anfr` ON `localisation` (`id_anfr`)",
        "CREATE TABLE IF NOT EXISTS `technique` (`station_id` INTEGER NOT NULL, `adm_id` INTEGER, `statut_id` INTEGER, `date_implantation` TEXT, `date_service` TEXT, `date_modif` TEXT, `details_frequences` BLOB, `adresse` TEXT, `has_active` INTEGER NOT NULL, `details_azimuts_frequences` BLOB, PRIMARY KEY(`station_id`))",
        "CREATE TABLE IF NOT EXISTS `support` (`station_id` INTEGER NOT NULL, `id_support` TEXT NOT NULL, `nat_id` INTEGER, `tpo_id` INTEGER, `hauteur` REAL, PRIMARY KEY(`station_id`, `id_support`))",
        "CREATE TABLE IF NOT EXISTS `antenne` (`aer_id` TEXT NOT NULL, `station_id` INTEGER NOT NULL, `id_support` TEXT, `tae_id` INTEGER, `azimut` INTEGER, `hauteur_bas` REAL, `is_fh` INTEGER NOT NULL, PRIMARY KEY(`aer_id`))",
        "CREATE TABLE IF NOT EXISTS `ref_operateur` (`id` INTEGER NOT NULL, `libelle` TEXT NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `ref_nature` (`nat_id` INTEGER NOT NULL, `libelle` TEXT NOT NULL, PRIMARY KEY(`nat_id`))",
        "CREATE TABLE IF NOT EXISTS `ref_proprietaire` (`tpo_id` INTEGER NOT NULL, `libelle` TEXT NOT NULL, PRIMARY KEY(`tpo_id`))",
        "CREATE TABLE IF NOT EXISTS `ref_exploitant` (`adm_id` INTEGER NOT NULL, `libelle` TEXT NOT NULL, PRIMARY KEY(`adm_id`))",
        "CREATE TABLE IF NOT EXISTS `ref_type_antenne` (`tae_id` INTEGER NOT NULL, `libelle` TEXT NOT NULL, PRIMARY KEY(`tae_id`))",
        "CREATE TABLE IF NOT EXISTS `ref_systeme` (`id` INTEGER NOT NULL, `libelle` TEXT NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `ref_statut` (`id` INTEGER NOT NULL, `libelle` TEXT NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `ref_commune` (`code_insee` TEXT NOT NULL, `nom` TEXT NOT NULL, PRIMARY KEY(`code_insee`))",
        "CREATE TABLE IF NOT EXISTS `metadata` (`version` TEXT NOT NULL, `schema_version` INTEGER NOT NULL, `country_code` TEXT NOT NULL, `country_name` TEXT, `source` TEXT NOT NULL, `date_maj_anfr` TEXT, `zip_version` TEXT, PRIMARY KEY(`version`))",
        "CREATE TABLE IF NOT EXISTS `source_versions` (`source_key` TEXT NOT NULL, `source_value` TEXT NOT NULL, PRIMARY KEY(`source_key`))",
        "CREATE TABLE IF NOT EXISTS radio_stat_current (operator_name TEXT NOT NULL, category TEXT NOT NULL, item_key TEXT NOT NULL, label TEXT, total_count INTEGER NOT NULL, active_count INTEGER NOT NULL, PRIMARY KEY (operator_name, category, item_key))",
        "CREATE TABLE IF NOT EXISTS radio_stat_weekly (week_key TEXT NOT NULL, week_start TEXT, source_date TEXT, operator_name TEXT NOT NULL, category TEXT NOT NULL, item_key TEXT NOT NULL, label TEXT, total_count INTEGER NOT NULL, active_count INTEGER NOT NULL, PRIMARY KEY (week_key, operator_name, category, item_key))",
        // Stats par departement (docs/server/fr_dept_stats.py). Le builder embarque cree les
        // tables pour que le schema reste identique a celui du serveur, mais ne les remplit
        // pas : superficie et population viennent d'un referentiel en ligne. Une base generee
        // sur l'appareil a donc ces deux tables vides, et l'app doit le supporter.
        "CREATE TABLE IF NOT EXISTS dept_stat_current (dept_code TEXT NOT NULL, dept_name TEXT, region_code TEXT, area_km2 REAL, population INTEGER, population_year TEXT, supports INTEGER NOT NULL, supports_active INTEGER NOT NULL, stations INTEGER NOT NULL, stations_active INTEGER NOT NULL, antennas INTEGER NOT NULL, antennas_active INTEGER NOT NULL, antennas_fh INTEGER NOT NULL, stations_per_support REAL, antennas_per_station REAL, supports_per_km2 REAL, stations_per_km2 REAL, antennas_per_km2 REAL, supports_per_1k_hab REAL, stations_per_1k_hab REAL, antennas_per_1k_hab REAL, hab_per_support REAL, hab_per_station REAL, hab_per_antenna REAL, PRIMARY KEY (dept_code))",
        "CREATE TABLE IF NOT EXISTS dept_stat_operator_tech (dept_code TEXT NOT NULL, operator_name TEXT NOT NULL, tech TEXT NOT NULL, supports INTEGER NOT NULL, supports_active INTEGER NOT NULL, stations INTEGER NOT NULL, stations_active INTEGER NOT NULL, antennas INTEGER NOT NULL, antennas_active INTEGER NOT NULL, PRIMARY KEY (dept_code, operator_name, tech))",
        "CREATE TABLE IF NOT EXISTS fh_link (station_id_a INTEGER NOT NULL, station_id_b INTEGER NOT NULL, operateur_id INTEGER NOT NULL DEFAULT 0, adm_id INTEGER, azimut_ab REAL NOT NULL, distance_m INTEGER NOT NULL, min_lat REAL NOT NULL, max_lat REAL NOT NULL, min_lon REAL NOT NULL, max_lon REAL NOT NULL, PRIMARY KEY (station_id_a, station_id_b, operateur_id)) WITHOUT ROWID"
    )

    const val CREATE_FH_LINK_INDEX =
        "CREATE INDEX IF NOT EXISTS ix_fh_link_bbox ON fh_link (min_lat, max_lat, min_lon, max_lon)"

    /** Table technique de Room portant l'identity_hash. */
    const val CREATE_ROOM_MASTER_TABLE =
        "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)"

    /** Insertion de l'identity_hash attendu par Room. */
    const val INSERT_ROOM_IDENTITY =
        "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$ROOM_IDENTITY_HASH')"

    /**
     * A executer en tout dernier (apres commit / eventuel VACUUM). Room lit
     * `PRAGMA user_version` a l'ouverture et exige qu'il vaille [SCHEMA_VERSION] ;
     * sinon il tente une migration introuvable et refuse d'ouvrir la base.
     */
    const val SET_USER_VERSION = "PRAGMA user_version = $SCHEMA_VERSION"
}
