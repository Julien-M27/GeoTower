package fr.geotower.utils

import android.content.SharedPreferences

data class BooleanPreference(
    val key: String,
    val defaultValue: Boolean = true
) {
    fun read(prefs: SharedPreferences): Boolean {
        return prefs.getBoolean(key, defaultValue)
    }

    fun write(editor: SharedPreferences.Editor, value: Boolean): SharedPreferences.Editor {
        return editor.putBoolean(key, value)
    }
}

data class StringPreference(
    val key: String,
    val defaultValue: String
) {
    fun read(prefs: SharedPreferences): String {
        return prefs.getString(key, defaultValue) ?: defaultValue
    }

    fun write(editor: SharedPreferences.Editor, value: String): SharedPreferences.Editor {
        return editor.putString(key, value)
    }
}

data class IntPreference(
    val key: String,
    val defaultValue: Int
) {
    fun read(prefs: SharedPreferences): Int {
        return prefs.getInt(key, defaultValue)
    }

    fun write(editor: SharedPreferences.Editor, value: Int): SharedPreferences.Editor {
        return editor.putInt(key, value)
    }
}

object PreferenceStores {
    const val APP = "GeoTowerPrefs"
    const val ANFR_SETTINGS = "settings"
    const val OSM_DROID = "osmdroid"
}

object MapDisplayPrefs {
    val defaultOperator = StringPreference("default_operator", "Aucun")
    val selectedOperatorKeys = StringPreference(AppConfig.PREF_SELECTED_OPERATORS, "")
    val showOrange = BooleanPreference("show_orange", true)
    val showSfr = BooleanPreference("show_sfr", true)
    val showBouygues = BooleanPreference("show_bouygues", true)
    val showFree = BooleanPreference("show_free", true)
    val showSpeedometer = BooleanPreference("show_speedometer", true)
    // Outil de mesure : au moment de supprimer un trait, faut-il reconnecter la chaîne
    // (recalcule avec le point d'avant) ou laisser les autres traits inchangés ?
    val measureReconnectOnDelete = BooleanPreference("measure_reconnect_on_delete", false)
    // Outil de mesure : forme des traits. 0 = trait direct (à vol d'oiseau), 1 = par la route
    // (réseau routier), 2 = par les chemins (réseau piéton). Cf. AppConfig.measureFollowRoadsMode.
    val measureFollowRoadsMode = IntPreference("measure_follow_roads_mode", 0)
    // Itinéraires : true = le plus court en distance, false = le plus rapide (défaut du service).
    // Mesure « par la route » et trajets planifiés. Cf. AppConfig.routeOptimization().
    val routePreferShortest = BooleanPreference("route_prefer_shortest", false)
    val showLocationMarker = BooleanPreference(AppConfig.PREF_SHOW_MAP_LOCATION_MARKER, true)
    val smoothLocation = BooleanPreference(AppConfig.PREF_SMOOTH_MAP_LOCATION, AppConfig.DEFAULT_SMOOTH_MAP_LOCATION)
    val locationZoom = IntPreference(AppConfig.PREF_MAP_LOCATION_ZOOM, AppConfig.DEFAULT_MAP_LOCATION_ZOOM)
    val mapClusterStrength = IntPreference(
        AppConfig.PREF_MAP_CLUSTER_STRENGTH,
        AppConfig.DEFAULT_MAP_CLUSTER_STRENGTH
    )
    val mapRotationEnabled = BooleanPreference(AppConfig.PREF_MAP_ROTATION_ENABLED, AppConfig.DEFAULT_MAP_ROTATION_ENABLED)
    val mapFollowOrientation = BooleanPreference(AppConfig.PREF_MAP_FOLLOW_ORIENTATION, AppConfig.DEFAULT_MAP_FOLLOW_ORIENTATION)
    val showRadioSites = BooleanPreference(AppConfig.PREF_SHOW_RADIO_SITES, false)
    val showAzimuthLines = BooleanPreference(AppConfig.PREF_SHOW_AZIMUTH_LINES, AppConfig.DEFAULT_SHOW_AZIMUTH_LINES)
    val showAzimuthCones = BooleanPreference(AppConfig.PREF_SHOW_AZIMUTH_CONES, AppConfig.DEFAULT_SHOW_AZIMUTH_CONES)
    val keepAzimuthsWhenZoomedOut = BooleanPreference(
        AppConfig.PREF_KEEP_AZIMUTHS_WHEN_ZOOMED_OUT,
        AppConfig.DEFAULT_KEEP_AZIMUTHS_WHEN_ZOOMED_OUT
    )
    val showSitesInService = BooleanPreference("show_sites_in_service", true)
    val showSitesOutOfService = BooleanPreference("show_sites_out_of_service", true)
    val hideUndergroundSites = BooleanPreference(AppConfig.PREF_HIDE_UNDERGROUND_SITES, false)
    val showOnlyZbSites = BooleanPreference(AppConfig.PREF_SHOW_ONLY_ZB_SITES, false)
    val showProjectSites = BooleanPreference(AppConfig.PREF_SHOW_PROJECT_SITES, true)
    val showTechno2G = BooleanPreference("show_techno_2g", true)
    val showTechno3G = BooleanPreference("show_techno_3g", true)
    val showTechno4G = BooleanPreference("show_techno_4g", true)
    val showTechno5G = BooleanPreference("show_techno_5g", true)
    val showTechnoFh = BooleanPreference("show_techno_fh", true)
    val mobileTechnologyOnly = StringPreference(
        AppConfig.PREF_MOBILE_TECHNOLOGY_ONLY,
        MobileTechnologyOnly.NONE.preferenceValue
    )
    val f2G900 = BooleanPreference("f2g_900", true)
    val f2G1800 = BooleanPreference("f2g_1800", true)
    val f3G900 = BooleanPreference("f3g_900", true)
    val f3G1900 = BooleanPreference("f3g_1900", true)
    val f3G2100 = BooleanPreference("f3g_2100", true)
    val f4G600 = BooleanPreference("f4g_600", true)
    val f4G700 = BooleanPreference("f4g_700", true)
    val f4G800 = BooleanPreference("f4g_800", true)
    val f4G900 = BooleanPreference("f4g_900", true)
    val f4G1800 = BooleanPreference("f4g_1800", true)
    val f4G2100 = BooleanPreference("f4g_2100", true)
    val f4G2300 = BooleanPreference("f4g_2300", true)
    val f4G2600 = BooleanPreference("f4g_2600", true)
    val f4G3500 = BooleanPreference("f4g_3500", true)
    val f5G600 = BooleanPreference("f5g_600", true)
    val f5G700 = BooleanPreference("f5g_700", true)
    val f5G850 = BooleanPreference("f5g_850", true)
    val f5G1400 = BooleanPreference("f5g_1400", true)
    val f5G1900 = BooleanPreference("f5g_1900", true)
    val f5G2000 = BooleanPreference("f5g_2000", true)
    val f5G2100 = BooleanPreference("f5g_2100", true)
    val f5G2600 = BooleanPreference("f5g_2600", true)
    val f5G3500 = BooleanPreference("f5g_3500", true)
    val f5G3800 = BooleanPreference("f5g_3800", true)
    val f5G4200 = BooleanPreference("f5g_4200", true)
    val f5G26000 = BooleanPreference("f5g_26000", true)
}

object SitePagePrefs {
    const val ORDER = "page_site_order"
    const val NON_MOBILE_ORDER = "page_site_non_mobile_order"
    const val MINI_MAP_MODE = "page_site_mini_map_mode"

    /**
     * Suffixe des clés de visibilité propres aux sections opérateur du mode simplifié.
     *
     * Ces sections sont un résumé inséré dans la fiche du pylône, pas la fiche site autonome :
     * elles n'affichent pas les mêmes blocs, et régler l'une ne doit pas dérégler l'autre.
     */
    const val EMBEDDED_SUFFIX = "_simple"

    /**
     * Suffixe des clés de visibilité propres aux sites non mobiles (TV, radio FM/DAB+, PMR, FH…).
     *
     * Leur fiche réutilise `SiteDetailScreen`, mais avec son propre ordre et ses propres réglages
     * de visibilité (indépendants des sites mobiles).
     */
    const val NON_MOBILE_SUFFIX = "_non_mobile"

    /**
     * Blocs masqués **par défaut** dans une section opérateur du mode simplifié (l'utilisateur peut
     * les rétablir depuis « Personnaliser cette page », au pied de la section).
     *
     * Ce sont les blocs de détail ou d'outillage : la section sert à comparer les opérateurs d'un
     * pylône d'un coup d'œil, pas à tout déplier.
     */
    val embeddedHiddenByDefault = setOf(
        "status",
        "bearing",
        "height",
        "dates",
        "network_ids",
        "speedtest",
        "elevation_profile",
        "theoretical_coverage",
        "throughput_calculator"
    )
    const val DEFAULT_ORDER =
        "operator,bearing,height,map,support_details,elevation_profile,theoretical_coverage,throughput_calculator,open_map,photos,speedtest,nav,share,panel_heights,ids,network_ids,dates,address,status,freqs,links"
    const val DEFAULT_NON_MOBILE_ORDER =
        "operator,bearing,height,map,support_details,elevation_profile,open_map,nav,share,panel_heights,ids,dates,address,freqs,links"

    /** Bloc « Cap et hauteur » d'avant la scission : ne sert plus qu'à reprendre l'ancien réglage. */
    const val LEGACY_BEARING_HEIGHT = "bearing_height"

    val defaultOrder = DEFAULT_ORDER.split(",")
    val nonMobileDefaultOrder = DEFAULT_NON_MOBILE_ORDER.split(",")
    val operator = BooleanPreference("page_site_operator", true)
    // Le cap et la hauteur se réglaient d'un seul interrupteur : deux blocs distincts désormais,
    // pour pouvoir garder la hauteur sans le cap (ou l'inverse) et les placer séparément.
    val bearing = BooleanPreference("page_site_bearing", true)
    val height = BooleanPreference("page_site_height", true)
    /** Ancien interrupteur commun : plus jamais écrit, seulement relu par [read] et [readEmbedded]. */
    val bearingHeight = BooleanPreference("page_site_bearing_height", true)
    val map = BooleanPreference("page_site_map", true)
    val supportDetails = BooleanPreference("page_site_support_details", true)
    val photos = BooleanPreference("page_site_photos", true)
    val panelHeights = BooleanPreference("page_site_panel_heights", true)
    val ids = BooleanPreference("page_site_ids", true)
    val networkIds = BooleanPreference("page_site_network_ids", true)
    val openMap = BooleanPreference("page_site_open_map", true)
    val elevationProfile = BooleanPreference("page_site_elevation_profile", true)
    val elevationProfileStandard = BooleanPreference("page_site_elevation_profile_standard", true)
    val elevationProfileFh = BooleanPreference("page_site_elevation_profile_fh", true)
    val theoreticalCoverage = BooleanPreference("page_site_theoretical_coverage", true)
    val throughputCalculator = BooleanPreference("page_site_throughput_calculator", true)
    val nav = BooleanPreference("page_site_nav", true)
    val share = BooleanPreference("page_site_share", true)
    val dates = BooleanPreference("page_site_dates", true)
    val address = BooleanPreference("page_site_address", true)
    val statusVoice = BooleanPreference("page_site_status_voice", true)
    val statusData = BooleanPreference("page_site_status_data", true)
    val freqs = BooleanPreference("page_site_freqs", true)
    val links = BooleanPreference("page_site_links", true)

    /**
     * Ancienne clé d'un bloc issu d'une scission. Tant que la nouvelle n'a pas été écrite, chaque
     * moitié reprend le choix fait sur l'ancienne : sans ça, la mise à jour rallumerait le cap et la
     * hauteur chez ceux qui avaient masqué « Cap et hauteur ».
     */
    private val legacyPrefKeys: Map<String, String> by lazy {
        mapOf(
            bearing.key to bearingHeight.key,
            height.key to bearingHeight.key
        )
    }

    /** Visibilité d'un bloc sur la fiche site autonome, ancien réglage repris si besoin. */
    fun read(prefs: SharedPreferences, pref: BooleanPreference): Boolean {
        val legacyKey = legacyPrefKeys[pref.key] ?: return pref.read(prefs)
        return prefs.getBoolean(pref.key, prefs.getBoolean(legacyKey, pref.defaultValue))
    }

    /** Clé de visibilité d'un bloc dans une section opérateur du mode simplifié. */
    fun embeddedKey(prefKey: String): String = prefKey + EMBEDDED_SUFFIX

    /**
     * Visibilité d'un bloc dans une section opérateur, clé encore absente comprise : les blocs de
     * [embeddedHiddenByDefault] démarrent masqués, les autres reprennent le choix déjà fait sur la
     * fiche site autonome ([standaloneValue]). Un bloc issu d'une scission repasse d'abord par
     * l'ancienne clé, ici aussi.
     *
     * Vit ici plutôt que dans l'écran : la fiche site n'est plus la seule à lire ces clés depuis que
     * le panneau des sections opérateur s'ouvre aussi depuis la fiche du pylône et les réglages.
     */
    fun readEmbedded(
        prefs: SharedPreferences,
        blockId: String,
        prefKey: String,
        standaloneValue: Boolean
    ): Boolean {
        val default = if (blockId in embeddedHiddenByDefault) false else standaloneValue
        val legacyKey = legacyPrefKeys[prefKey]
        val fallback = if (legacyKey != null) prefs.getBoolean(embeddedKey(legacyKey), default) else default
        return prefs.getBoolean(embeddedKey(prefKey), fallback)
    }

    /** Clé de visibilité d'un bloc sur un site non mobile. */
    fun nonMobileKey(prefKey: String): String = prefKey + NON_MOBILE_SUFFIX

    /** Visibilité d'un bloc sur un site non mobile (repli sur [defaultValue] si jamais modifiée). */
    fun readNonMobile(
        prefs: SharedPreferences,
        nonMobilePrefKey: String,
        defaultValue: Boolean
    ): Boolean = prefs.getBoolean(nonMobilePrefKey, defaultValue)

    fun nonMobileOrder(prefs: SharedPreferences): List<String> {
        return normalizeNonMobileOrder(
            (prefs.getString(NON_MOBILE_ORDER, DEFAULT_NON_MOBILE_ORDER) ?: DEFAULT_NON_MOBILE_ORDER).split(",")
        )
    }

    fun normalizeNonMobileOrder(order: List<String>): List<String> {
        val allowed = nonMobileDefaultOrder.toSet()
        val result = order.filter { it in allowed }.distinct().toMutableList()
        nonMobileDefaultOrder.forEach { blockId ->
            if (blockId !in result) result.add(blockId)
        }
        return result
    }

    fun order(prefs: SharedPreferences): List<String> {
        return normalizeOrder((prefs.getString(ORDER, DEFAULT_ORDER) ?: DEFAULT_ORDER).split(","))
    }

    fun saveOrder(prefs: SharedPreferences, order: List<String>) {
        prefs.edit().putString(ORDER, normalizeOrder(order).joinToString(",")).apply()
    }

    fun normalizeOrder(order: List<String>): List<String> {
        val mutableOrder = order.filter { it.isNotBlank() }.toMutableList()
        // Scission de « Cap et hauteur » : un ordre déjà enregistré porte l'ancien identifiant. Les
        // deux blocs prennent sa place exacte, sinon ils atterriraient en fin de page.
        val legacyIndex = mutableOrder.indexOf(LEGACY_BEARING_HEIGHT)
        if (legacyIndex >= 0) {
            mutableOrder.removeAt(legacyIndex)
            mutableOrder.addAll(legacyIndex, listOf("bearing", "height").filterNot { mutableOrder.contains(it) })
        }
        if (!mutableOrder.contains("speedtest")) {
            val photosIndex = mutableOrder.indexOf("photos")
            if (photosIndex >= 0) mutableOrder.add(photosIndex + 1, "speedtest") else mutableOrder.add("speedtest")
        }
        if (!mutableOrder.contains("open_map")) {
            val elevationProfileIndex = mutableOrder.indexOf("elevation_profile")
            if (elevationProfileIndex >= 0) {
                mutableOrder.add(elevationProfileIndex + 1, "open_map")
            } else {
                val supportDetailsIndex = mutableOrder.indexOf("support_details")
                if (supportDetailsIndex >= 0) mutableOrder.add(supportDetailsIndex + 1, "open_map") else mutableOrder.add("open_map")
            }
        }
        if (!mutableOrder.contains("elevation_profile")) {
            val openMapIndex = mutableOrder.indexOf("open_map")
            if (openMapIndex >= 0) mutableOrder.add(openMapIndex, "elevation_profile") else mutableOrder.add("elevation_profile")
        }
        if (!mutableOrder.contains("throughput_calculator")) {
            val elevationProfileIndex = mutableOrder.indexOf("elevation_profile")
            val openMapIndex = mutableOrder.indexOf("open_map")
            when {
                elevationProfileIndex >= 0 -> mutableOrder.add(elevationProfileIndex + 1, "throughput_calculator")
                openMapIndex >= 0 -> mutableOrder.add(openMapIndex, "throughput_calculator")
                else -> mutableOrder.add("throughput_calculator")
            }
        }
        if (!mutableOrder.contains("theoretical_coverage")) {
            val elevationProfileIndex = mutableOrder.indexOf("elevation_profile")
            if (elevationProfileIndex >= 0) {
                mutableOrder.add(elevationProfileIndex + 1, "theoretical_coverage")
            } else {
                mutableOrder.add("theoretical_coverage")
            }
        }
        val openMapIndex = mutableOrder.indexOf("open_map")
        val elevationProfileIndex = mutableOrder.indexOf("elevation_profile")
        if (openMapIndex >= 0 && elevationProfileIndex >= 0 && openMapIndex < elevationProfileIndex) {
            mutableOrder.remove("elevation_profile")
            mutableOrder.remove("open_map")
            mutableOrder.add(openMapIndex, "elevation_profile")
            mutableOrder.add(openMapIndex + 1, "open_map")
        }
        // Sans cette reprise, un ordre enregistre avant l'arrivee du bloc ne le contiendrait pas et
        // l'utilisateur ne le verrait jamais. Calcule en dernier pour se placer dans la liste finale :
        // a cote des identifiants ANFR, sinon a cote des details du support, sinon en fin de page.
        if (!mutableOrder.contains("network_ids")) {
            val idsIndex = mutableOrder.indexOf("ids")
            val supportDetailsIndex = mutableOrder.indexOf("support_details")
            when {
                idsIndex >= 0 -> mutableOrder.add(idsIndex + 1, "network_ids")
                supportDetailsIndex >= 0 -> mutableOrder.add(supportDetailsIndex + 1, "network_ids")
                else -> mutableOrder.add("network_ids")
            }
        }
        // Filet pour un ordre qui ne porterait ni l'ancien bloc ni les nouveaux : à leur place
        // d'origine, juste après le bandeau opérateur, et la hauteur collée au cap.
        if (!mutableOrder.contains("bearing")) {
            val operatorIndex = mutableOrder.indexOf("operator")
            if (operatorIndex >= 0) mutableOrder.add(operatorIndex + 1, "bearing") else mutableOrder.add(0, "bearing")
        }
        if (!mutableOrder.contains("height")) {
            mutableOrder.add(mutableOrder.indexOf("bearing") + 1, "height")
        }
        return mutableOrder
    }
}

object SupportPagePrefs {
    const val ORDER = "page_support_order"
    const val MINI_MAP_MODE = "page_support_mini_map_mode"
    const val DEFAULT_ORDER = "map,details,photos,open_map,nav,share,operators"

    val defaultOrder = DEFAULT_ORDER.split(",")
    val map = BooleanPreference("page_support_map", true)
    val details = BooleanPreference("page_support_details", true)
    val photos = BooleanPreference("page_support_photos", true)
    val openMap = BooleanPreference("page_support_open_map", true)
    val nav = BooleanPreference("page_support_nav", true)
    val share = BooleanPreference("page_support_share", true)
    val operators = BooleanPreference("page_support_operators", true)
    val operatorsMobile = BooleanPreference("page_support_operators_mobile", true)
    val operatorsNonMobile = BooleanPreference("page_support_operators_non_mobile", true)

    fun order(prefs: SharedPreferences): List<String> {
        return normalizeOrder((prefs.getString(ORDER, DEFAULT_ORDER) ?: DEFAULT_ORDER).split(","))
    }

    fun saveOrder(prefs: SharedPreferences, order: List<String>) {
        prefs.edit().putString(ORDER, normalizeOrder(order).joinToString(",")).apply()
    }

    fun normalizeOrder(order: List<String>): List<String> {
        val mutableOrder = order.filter { it.isNotBlank() }.toMutableList()
        mutableOrder.remove("open_map")
        val navIndex = mutableOrder.indexOf("nav")
        if (navIndex >= 0) mutableOrder.add(navIndex, "open_map") else mutableOrder.add("open_map")
        return mutableOrder
    }
}

object SharePrefs {
    const val SITE_ORDER = "share_order"
    const val SUPPORT_ORDER = "share_sup_order"
    const val DEFAULT_SITE_ORDER = "map,elevation_profile,support,photos,ids,dates,address,speedtest,throughput,status,freq"
    const val DEFAULT_SUPPORT_ORDER = "map,support,photos,operators"

    val siteMapEnabled = BooleanPreference("share_map_enabled", true)
    val siteElevationProfileEnabled = BooleanPreference("share_elevation_profile_enabled", true)
    val siteSupportEnabled = BooleanPreference("share_support_enabled", true)
    val siteIdsEnabled = BooleanPreference("share_ids_enabled", true)
    val siteDatesEnabled = BooleanPreference("share_dates_enabled", true)
    val siteAddressEnabled = BooleanPreference("share_address_enabled", true)
    val siteSpeedtestEnabled = BooleanPreference("share_speedtest_enabled", true)
    val siteThroughputEnabled = BooleanPreference("share_throughput_enabled", true)
    val siteFrequencyEnabled = BooleanPreference("share_freq_enabled", true)
    val siteConfidentialEnabled = BooleanPreference("share_confidential_enabled", false)
    val siteQrEnabled = BooleanPreference("share_site_qr_enabled", true)
    val siteSplitImageEnabled = BooleanPreference("share_split_image_enabled", true)
    val sitePhotosEnabled = BooleanPreference("share_photos_enabled", true)
    val supportMapEnabled = BooleanPreference("share_sup_map_enabled", true)
    val supportDetailsEnabled = BooleanPreference("share_sup_support_enabled", true)
    val supportPhotosEnabled = BooleanPreference("share_sup_photos_enabled", true)
    val supportOperatorsEnabled = BooleanPreference("share_sup_operators_enabled", true)
    val supportConfidentialEnabled = BooleanPreference("share_sup_confidential_enabled", false)
    val supportQrEnabled = BooleanPreference("share_sup_qr_enabled", true)
    val mapAzimuths = BooleanPreference("share_map_azimuths", true)
    val mapSpeedometer = BooleanPreference("share_map_speedometer", false)
    val mapScale = BooleanPreference("share_map_scale", true)
    val mapAttribution = BooleanPreference("share_map_attribution", true)
    val mapQrEnabled = BooleanPreference("share_map_qr_enabled", true)
    val mapConfidential = BooleanPreference("share_map_confidential", false)

    fun siteOrder(prefs: SharedPreferences): List<String> {
        return normalizeSiteOrder(prefs.getString(SITE_ORDER, DEFAULT_SITE_ORDER))
    }

    fun saveSiteOrder(prefs: SharedPreferences, order: List<String>) {
        prefs.edit().putString(SITE_ORDER, normalizeSiteOrder(order.joinToString(",")).joinToString(",")).apply()
    }

    fun supportOrder(prefs: SharedPreferences): List<String> {
        return normalizeSupportOrder(prefs.getString(SUPPORT_ORDER, DEFAULT_SUPPORT_ORDER))
    }

    fun normalizeSupportOrder(rawOrder: String?): List<String> {
        return (rawOrder ?: DEFAULT_SUPPORT_ORDER)
            .split(",")
            .filter { it.isNotBlank() }
            .toMutableList()
            .apply {
                if (!contains("photos")) {
                    val supportIndex = indexOf("support")
                    if (supportIndex >= 0) add(supportIndex + 1, "photos") else add("photos")
                }
            }
            .distinct()
    }

    fun normalizeSiteOrder(rawOrder: String?): List<String> {
        return (rawOrder ?: DEFAULT_SITE_ORDER)
            .split(",")
            .filter { it.isNotBlank() }
            .toMutableList()
            .apply {
                if (!contains("elevation_profile")) {
                    val mapIndex = indexOf("map")
                    if (mapIndex >= 0) add(mapIndex + 1, "elevation_profile") else add("elevation_profile")
                }
                if (!contains("speedtest")) {
                    val addressIndex = indexOf("address")
                    if (addressIndex >= 0) add(addressIndex + 1, "speedtest") else add("speedtest")
                }
                if (!contains("throughput")) {
                    val speedtestIndex = indexOf("speedtest")
                    if (speedtestIndex >= 0) add(speedtestIndex + 1, "throughput") else add("throughput")
                }
                removeAll { it == "heights" }
            }
            .distinct()
    }
}

object ThroughputPrefs {
    const val DEFAULT_PRESET = "throughput_default_preset"
    const val DEFAULT_PRESET_VALUE = "conservative"
    const val CUSTOM_LTE_DOWN = "throughput_custom_lte_down"
    const val CUSTOM_LTE_UP = "throughput_custom_lte_up"
    const val CUSTOM_NR_DOWN = "throughput_custom_nr_down"
    const val CUSTOM_NR_UP = "throughput_custom_nr_up"
    const val CUSTOM_LTE_RSRP = "throughput_custom_lte_rsrp"
    const val CUSTOM_LTE_SINR = "throughput_custom_lte_sinr"
    const val CUSTOM_NR_RSRP = "throughput_custom_nr_rsrp"
    const val CUSTOM_NR_SINR = "throughput_custom_nr_sinr"
    const val CUSTOM_ENVIRONMENT = "throughput_custom_environment"
    const val CUSTOM_POSITION = "throughput_custom_position"
    const val CUSTOM_NETWORK_LOAD = "throughput_custom_network_load"
    const val CUSTOM_BACKHAUL = "throughput_custom_backhaul"
    const val CUSTOM_LTE_AGGREGATION = "throughput_custom_lte_aggregation"
    const val CUSTOM_DEVICE = "throughput_custom_device"
    const val CUSTOM_SELECTED_LAT = "throughput_custom_selected_lat"
    const val CUSTOM_SELECTED_LON = "throughput_custom_selected_lon"
    const val CUSTOM_RECEIVER_HEIGHT = "throughput_custom_receiver_height"
    const val BAND_OVERRIDES = "throughput_band_overrides_v1"
    const val MAX_LTE_CA_COMPONENTS = "throughput_max_lte_ca_components"
    const val MAX_NR_CA_COMPONENTS = "throughput_max_nr_ca_components"
    val include4G = BooleanPreference("throughput_include_4g", true)
    val include5G = BooleanPreference("throughput_include_5g", true)
    val includePlanned = BooleanPreference("throughput_include_planned", false)

    const val BLOCK_ORDER = "page_throughput_order"
    const val BLOCK_HEADER = "header"
    const val BLOCK_SUMMARY = "summary"
    const val BLOCK_CONE = "cone"
    const val BLOCK_CONTROLS = "controls"
    const val BLOCK_BANDS = "bands"
    const val BLOCK_ASSUMPTIONS = "assumptions"
    const val BLOCK_HEADER_VISIBLE = "page_throughput_header"
    const val BLOCK_SUMMARY_VISIBLE = "page_throughput_summary"
    const val BLOCK_CONE_VISIBLE = "page_throughput_cone"
    const val BLOCK_CONTROLS_VISIBLE = "page_throughput_controls"
    const val BLOCK_BANDS_VISIBLE = "page_throughput_bands"
    const val BLOCK_ASSUMPTIONS_VISIBLE = "page_throughput_assumptions"

    val defaultBlockOrder = listOf(
        BLOCK_HEADER,
        BLOCK_SUMMARY,
        BLOCK_CONE,
        BLOCK_CONTROLS,
        BLOCK_BANDS,
        BLOCK_ASSUMPTIONS
    )

    fun blockOrder(prefs: SharedPreferences): List<String> {
        return normalizeBlockOrder(
            prefs.getString(BLOCK_ORDER, defaultBlockOrder.joinToString(","))
                ?.split(",")
                .orEmpty()
        )
    }

    fun normalizeBlockOrder(order: List<String>): List<String> {
        val knownBlocks = defaultBlockOrder.toSet()
        val normalized = order.map { it.trim() }.filter { it in knownBlocks }.distinct().toMutableList()
        defaultBlockOrder.forEach { block ->
            if (!normalized.contains(block)) normalized.add(block)
        }
        return normalized
    }

    fun bandVisiblePrefKey(generationPrefix: String, bandValue: Int): String {
        return "throughput_band_${generationPrefix}_${bandValue}"
    }

    fun bandVisiblePrefKey(prefSuffix: String): String {
        return "throughput_band_$prefSuffix"
    }
}

object StatsPrefs {
    const val PREF_DISPLAY_MODE = StatsPreferences.PREF_DISPLAY_MODE
    const val PREF_STATS_ORDER = StatsPreferences.PREF_STATS_ORDER
    val defaultStatsBlockOrder = StatsPreferences.defaultStatsBlockOrder
    val defaultTechOrder = StatsPreferences.defaultTechOrder

    fun displayMode(prefs: SharedPreferences): StatsDisplayMode = StatsPreferences.displayMode(prefs)
    fun statsBlockOrder(prefs: SharedPreferences): List<String> = StatsPreferences.statsBlockOrder(prefs)
    fun isStatsBlockVisible(prefs: SharedPreferences, blockId: String): Boolean = StatsPreferences.isStatsBlockVisible(prefs, blockId)
    fun statsFrequencyOrder(prefs: SharedPreferences, tech: String): List<String> = StatsPreferences.statsFrequencyOrder(prefs, tech)
    fun isStatsFrequencyVisible(prefs: SharedPreferences, tech: String, frequencyId: String): Boolean = StatsPreferences.isStatsFrequencyVisible(prefs, tech, frequencyId)
    fun statsBlockVisiblePrefKey(blockId: String): String = StatsPreferences.statsBlockVisiblePrefKey(blockId)
    fun statsFrequencyOrderPrefKey(tech: String): String = StatsPreferences.statsFrequencyOrderPrefKey(tech)
    fun statsFrequencyVisiblePrefKey(tech: String, frequencyId: String): String = StatsPreferences.statsFrequencyVisiblePrefKey(tech, frequencyId)
    fun defaultFrequencyOrder(tech: String): List<String> = StatsPreferences.defaultFrequencyOrder(tech)
    fun normalizeStatsBlockOrder(order: List<String>): List<String> = StatsPreferences.normalizeStatsBlockOrder(order)
    fun normalizeFrequencyOrder(tech: String, order: List<String>): List<String> = StatsPreferences.normalizeFrequencyOrder(tech, order)
    fun normalizeTech(tech: String): String = StatsPreferences.normalizeTech(tech)
    fun frequencyLabel(frequencyId: String): String = StatsPreferences.frequencyLabel(frequencyId)
}

object HomePrefs {
    const val STARTUP_PAGE = "startup_page"
    const val DEFAULT_STARTUP_PAGE = "home"
    const val PAGES_ORDER = "pages_order"
    const val DEFAULT_PAGES_ORDER = "nearby,map,trips,fh_map,compass,stats,settings"
    val showNearbyPage = BooleanPreference("show_nearby_page", true)
    val showMapPage = BooleanPreference("show_map_page", true)
    // Éteinte par défaut : la boussole s'ouvre maintenant depuis la boîte à outils de la carte,
    // et l'accueil n'a pas à porter les deux entrées.
    val showCompassPage = BooleanPreference("show_compass_page", false)
    val showStatsPage = BooleanPreference("show_stats_page", true)
    val showTripsPage = BooleanPreference("show_trips_page", true)
    val showFhMapPage = BooleanPreference("show_fh_map_page", false)

    /**
     * Bouton « Quitter sans notification live » affiché en haut de l'accueil.
     */
    val showQuitButton = BooleanPreference("show_home_quit", true)

    /**
     * Lien « À propos » de l'accueil. C'est un élément de [PAGES_ORDER] comme les autres : il garde
     * son apparence de lien discret, mais se déplace et se masque comme un bouton du menu.
     */
    val showAboutLink = BooleanPreference("show_home_about", true)

    /** Éléments arrivés après coup : absents des ordres déjà enregistrés, ils prennent la fin. */
    private val lateElements = listOf("settings", "logo", "about")

    /**
     * « Trajets » est arrivé après coup, mais sa place est **avant la boussole**, pas en fin de
     * liste comme les autres retardataires : un ordre déjà enregistré doit le recevoir là.
     */
    private const val TRIPS_ELEMENT = "trips"
    private const val FH_MAP_ELEMENT = "fh_map"
    private const val TRIPS_ANCHOR = "compass"

    fun startupPage(prefs: SharedPreferences): String {
        return prefs.getString(STARTUP_PAGE, DEFAULT_STARTUP_PAGE) ?: DEFAULT_STARTUP_PAGE
    }

    fun pageOrder(prefs: SharedPreferences): List<String> {
        return (prefs.getString(PAGES_ORDER, DEFAULT_PAGES_ORDER) ?: DEFAULT_PAGES_ORDER)
            .split(",")
            .filter { it.isNotBlank() }
    }

    /** Ordre complet des éléments de l'accueil, tel que la page et les réglages doivent le voir. */
    fun normalizeOrder(order: List<String>): List<String> {
        val normalized = order.filter { it.isNotBlank() }.distinct().toMutableList()
        if (!normalized.contains(TRIPS_ELEMENT)) {
            val anchorIndex = normalized.indexOf(TRIPS_ANCHOR)
            if (anchorIndex >= 0) {
                normalized.add(anchorIndex, TRIPS_ELEMENT)
            } else {
                normalized.add(TRIPS_ELEMENT)
            }
        }
        if (!normalized.contains(FH_MAP_ELEMENT)) {
            val anchorIndex = normalized.indexOf(TRIPS_ANCHOR)
            if (anchorIndex >= 0) {
                normalized.add(anchorIndex, FH_MAP_ELEMENT)
            } else {
                normalized.add(FH_MAP_ELEMENT)
            }
        }
        lateElements.forEach { if (!normalized.contains(it)) normalized.add(it) }
        return normalized
    }

    fun normalizedPageOrder(prefs: SharedPreferences): List<String> = normalizeOrder(pageOrder(prefs))

    /**
     * Réinjecte l'ordre des éléments **visibles** dans l'ordre complet.
     *
     * L'accueil ne montre que les éléments activés (et la boussole seulement si l'appareil en a
     * une) : les déplacer sur la page ne dit donc rien des autres. Chaque élément masqué reste
     * accroché au voisin visible qui le précédait, pour retrouver sa place le jour où il réapparaît
     * — l'envoyer en fin de liste serait une surprise au moment de le réactiver.
     */
    fun reorderVisible(fullOrder: List<String>, visibleOrder: List<String>): List<String> {
        val visible = visibleOrder.toSet()
        val leading = mutableListOf<String>()
        val trailing = mutableMapOf<String, MutableList<String>>()
        var anchor: String? = null
        fullOrder.filter { it.isNotBlank() }.distinct().forEach { id ->
            if (id in visible) {
                anchor = id
            } else {
                val current = anchor
                if (current == null) leading.add(id) else trailing.getOrPut(current) { mutableListOf() }.add(id)
            }
        }

        val merged = mutableListOf<String>()
        merged.addAll(leading)
        visibleOrder.forEach { id ->
            merged.add(id)
            trailing[id]?.let { merged.addAll(it) }
        }
        return normalizeOrder(merged)
    }
}

/**
 * Boutons du volet latéral en mode simplifié, personnalisables et réorganisables.
 */
object SimpleDrawerPrefs {
    const val DRAWER_ORDER = "simple_drawer_order"
    const val DEFAULT_DRAWER_ORDER = "emitters,map,trips,stats,changes_map,fh_map,notifications,settings,help,simple_mode_disable,quit"
    const val LONG_PRESS_REORDER = "simple_drawer_long_press_reorder"
    const val DEFAULT_LONG_PRESS_REORDER = true

    val showEmitters = BooleanPreference("simple_drawer_show_emitters", true)
    val showMap = BooleanPreference("simple_drawer_show_map", true)
    val showTrips = BooleanPreference("simple_drawer_show_trips", true)
    val showStats = BooleanPreference("simple_drawer_show_stats", true)
    val showChangesMap = BooleanPreference("simple_drawer_show_changes_map", true)
    val showFhMap = BooleanPreference("simple_drawer_show_fh_map", true)
    val showNotifications = BooleanPreference("simple_drawer_show_notifications", true)
    val showHelp = BooleanPreference("simple_drawer_show_help", true)
    val showQuit = BooleanPreference("simple_drawer_show_quit", true)

    val indispensableElements = setOf("settings", "simple_mode_disable")

    val allDrawerElements = listOf(
        "emitters",
        "map",
        "trips",
        "stats",
        "changes_map",
        "fh_map",
        "notifications",
        "settings",
        "help",
        "simple_mode_disable",
        "quit"
    )

    fun isElementEnabled(prefs: SharedPreferences, id: String): Boolean = when (id) {
        "emitters" -> showEmitters.read(prefs)
        "map" -> showMap.read(prefs)
        "trips" -> showTrips.read(prefs)
        "stats" -> showStats.read(prefs)
        "changes_map" -> showChangesMap.read(prefs)
        "fh_map" -> showFhMap.read(prefs)
        "notifications" -> showNotifications.read(prefs)
        "help" -> showHelp.read(prefs)
        "quit" -> showQuit.read(prefs)
        else -> true
    }

    fun setElementEnabled(editor: SharedPreferences.Editor, id: String, enabled: Boolean) {
        when (id) {
            "emitters" -> showEmitters.write(editor, enabled)
            "map" -> showMap.write(editor, enabled)
            "trips" -> showTrips.write(editor, enabled)
            "stats" -> showStats.write(editor, enabled)
            "changes_map" -> showChangesMap.write(editor, enabled)
            "fh_map" -> showFhMap.write(editor, enabled)
            "notifications" -> showNotifications.write(editor, enabled)
            "help" -> showHelp.write(editor, enabled)
            "quit" -> showQuit.write(editor, enabled)
        }
    }

    fun defaultDrawerOrder(): List<String> = allDrawerElements

    fun drawerOrder(prefs: SharedPreferences): List<String> {
        return (prefs.getString(DRAWER_ORDER, DEFAULT_DRAWER_ORDER) ?: DEFAULT_DRAWER_ORDER)
            .split(",")
            .filter { it.isNotBlank() }
    }

    fun normalizeOrder(order: List<String>): List<String> {
        val mapped = order.map { if (it == "compass") "trips" else it }
        val normalized = mapped.filter { it.isNotBlank() && it in allDrawerElements }.distinct().toMutableList()
        allDrawerElements.forEach { if (!normalized.contains(it)) normalized.add(it) }
        return normalized
    }

    fun normalizedDrawerOrder(prefs: SharedPreferences): List<String> = normalizeOrder(drawerOrder(prefs))

    fun reorderVisible(fullOrder: List<String>, visibleOrder: List<String>): List<String> {
        val visible = visibleOrder.toSet()
        val leading = mutableListOf<String>()
        val trailing = mutableMapOf<String, MutableList<String>>()
        var anchor: String? = null
        fullOrder.filter { it.isNotBlank() }.distinct().forEach { id ->
            if (id in visible) {
                anchor = id
            } else {
                val current = anchor
                if (current == null) leading.add(id) else trailing.getOrPut(current) { mutableListOf() }.add(id)
            }
        }

        val merged = mutableListOf<String>()
        merged.addAll(leading)
        visibleOrder.forEach { id ->
            merged.add(id)
            trailing[id]?.let { merged.addAll(it) }
        }
        return normalizeOrder(merged)
    }
}

/**
 * Parties de la page « À propos », activables une par une depuis « Personnalisation des pages ».
 *
 * Ce sont exactement les six entrées du menu latéral de la page : masquer une partie la retire donc
 * aussi de ce menu, sinon on proposerait d'aller à une section qui n'existe plus. Tout est affiché
 * par défaut — le réglage sert à retirer ce dont on ne veut pas, pas à découvrir la page.
 */
object AboutPagePrefs {
    val presentation = BooleanPreference("page_about_presentation", true)
    val news = BooleanPreference("page_about_news", true)
    val privacy = BooleanPreference("page_about_privacy", true)
    val sources = BooleanPreference("page_about_sources", true)
    val versions = BooleanPreference("page_about_versions", true)
    val development = BooleanPreference("page_about_development", true)

    /** Les six parties, dans l'ordre de la page : l'indice est celui utilisé par l'écran. */
    val sections = listOf(presentation, news, privacy, sources, versions, development)

    /**
     * Page défilante (défaut) : les parties se suivent d'un bloc. Sinon, sur grand écran, une seule
     * partie occupe la page et le menu latéral en change.
     *
     * Volontairement à part du mode de navigation des réglages (`nav_mode`) : la page « À propos »
     * décide pour elle-même. Sans barre latérale (téléphone), il n'y a pas de quoi passer d'une
     * partie à l'autre : la page y défile toujours, comme avant.
     */
    val scrolling = BooleanPreference("page_about_scrolling", true)

    /** Indices des parties affichées, dans l'ordre de la page. Vide si tout est masqué. */
    fun visibleSections(prefs: SharedPreferences): List<Int> =
        sections.indices.filter { sections[it].read(prefs) }

    fun putDefaults(editor: SharedPreferences.Editor): SharedPreferences.Editor {
        sections.forEach { editor.putBoolean(it.key, it.defaultValue) }
        editor.putBoolean(scrolling.key, scrolling.defaultValue)
        return editor
    }
}

/**
 * Réglages d'affichage propres à la page d'historique des versions et changelogs.
 */
object ChangelogPagePrefs {
    val showHeaderStats = BooleanPreference("page_changelogs_show_header_stats", true)
    val expandAllByDefault = BooleanPreference("page_changelogs_expand_all_by_default", false)
    val showDates = BooleanPreference("page_changelogs_show_dates", true)
    val showBadges = BooleanPreference("page_changelogs_show_badges", true)

    fun putDefaults(editor: SharedPreferences.Editor): SharedPreferences.Editor {
        editor.putBoolean(showHeaderStats.key, showHeaderStats.defaultValue)
        editor.putBoolean(expandAllByDefault.key, expandAllByDefault.defaultValue)
        editor.putBoolean(showDates.key, showDates.defaultValue)
        editor.putBoolean(showBadges.key, showBadges.defaultValue)
        return editor
    }
}

object WidgetPrefs {
    const val SYNC_FREQUENCY_MINUTES = "widget_sync_freq"
    const val DEFAULT_SYNC_MINUTES = 60
    const val MIN_SYNC_MINUTES = 30
    const val LAST_UPDATE = "widget_last_update"
    const val DATA_API = "widget_data_api"
    const val MAP_IMAGE_PATH = "widget_map_image_path"
    const val MAP_IMAGE_WIDE_PATH = "widget_map_image_wide_path"
    const val MAP_IMAGE_SQUARE_PATH = "widget_map_image_square_path"
    const val MAP_IMAGE_WIDE_EXPANDED_PATH = "widget_map_image_wide_expanded_path"
    const val MAP_IMAGE_SQUARE_EXPANDED_PATH = "widget_map_image_square_expanded_path"
    const val MAP_SITE_COUNT = "widget_map_site_count"
    const val MAP_CENTER_LAT = "widget_map_center_lat"
    const val MAP_CENTER_LON = "widget_map_center_lon"

    fun syncFrequencyMinutes(prefs: SharedPreferences): Int {
        return prefs.getInt(SYNC_FREQUENCY_MINUTES, DEFAULT_SYNC_MINUTES).coerceAtLeast(MIN_SYNC_MINUTES)
    }
}

object LiveTrackingPrefs {
    const val LOCATION_UPDATE_INTERVAL_SECONDS = "live_tracking_location_update_interval_seconds"
    const val DEFAULT_LOCATION_UPDATE_INTERVAL_SECONDS = 5
    val LOCATION_UPDATE_INTERVAL_OPTIONS_SECONDS = listOf(5, 10, 15, 20)

    fun locationUpdateIntervalSeconds(prefs: SharedPreferences): Int {
        val rawValue = try {
            prefs.getInt(LOCATION_UPDATE_INTERVAL_SECONDS, DEFAULT_LOCATION_UPDATE_INTERVAL_SECONDS)
        } catch (_: ClassCastException) {
            DEFAULT_LOCATION_UPDATE_INTERVAL_SECONDS
        }
        return normalizeLocationUpdateIntervalSeconds(rawValue)
    }

    fun normalizeLocationUpdateIntervalSeconds(value: Int): Int {
        return if (value in LOCATION_UPDATE_INTERVAL_OPTIONS_SECONDS) {
            value
        } else {
            DEFAULT_LOCATION_UPDATE_INTERVAL_SECONDS
        }
    }

    // Précision GPS : valeurs alignées sur com.google.android.gms.location.Priority
    // pour pouvoir être passées directement au LocationRequest.Builder.
    const val LOCATION_PRIORITY = "live_tracking_location_priority"
    const val PRIORITY_HIGH_ACCURACY = 100 // Priority.PRIORITY_HIGH_ACCURACY
    const val PRIORITY_BALANCED_POWER_ACCURACY = 102 // Priority.PRIORITY_BALANCED_POWER_ACCURACY
    const val PRIORITY_LOW_POWER = 104 // Priority.PRIORITY_LOW_POWER
    const val DEFAULT_LOCATION_PRIORITY = PRIORITY_HIGH_ACCURACY
    // Ordre du curseur : de la plus économe (gauche) à la meilleure précision (droite).
    val LOCATION_PRIORITY_OPTIONS = listOf(
        PRIORITY_LOW_POWER,
        PRIORITY_BALANCED_POWER_ACCURACY,
        PRIORITY_HIGH_ACCURACY
    )

    fun locationPriority(prefs: SharedPreferences): Int {
        val rawValue = try {
            prefs.getInt(LOCATION_PRIORITY, DEFAULT_LOCATION_PRIORITY)
        } catch (_: ClassCastException) {
            DEFAULT_LOCATION_PRIORITY
        }
        return normalizeLocationPriority(rawValue)
    }

    fun normalizeLocationPriority(value: Int): Int {
        return if (value in LOCATION_PRIORITY_OPTIONS) {
            value
        } else {
            DEFAULT_LOCATION_PRIORITY
        }
    }
}
