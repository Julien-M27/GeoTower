package fr.geotower.utils

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.geotower.data.api.RouteApi
import fr.geotower.data.build.LocalBuildCapability
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.GeoTowerDatabaseValidator
import fr.geotower.data.models.RadioMapCategoryMasks
import fr.geotower.data.outages.OutageLocalConfig
import fr.geotower.data.outages.OutageSourceMode
import fr.geotower.data.workers.OutageBackgroundScheduler

enum class GlassEffectMode {
    OFF,
    FROSTED,
    LIQUID_GLASS
}

object AppConfig {
    const val PREF_COLOR_PALETTE = "color_palette"
    const val DEFAULT_COLOR_PALETTE = "dynamic"
    const val PREF_SELECTED_OPERATORS = "selected_operator_keys"
    const val PREF_UI_MODE = "ui_mode"
    const val PREF_UI_SCALE_PERCENT = "ui_scale_percent"
    const val PREF_LEGACY_MENU_SIZE = "menuSize"
    const val PREF_SHOW_MAP_LOCATION_MARKER = "show_map_location_marker"
    const val PREF_SMOOTH_MAP_LOCATION = "map_smooth_location"
    const val DEFAULT_SMOOTH_MAP_LOCATION = true
    // Niveau de zoom appliqué quand la carte se recentre sur la position (bouton de localisation
    // et tout premier centrage automatique). Borné : en dessous de 10 le repère se perd dans une
    // vue régionale, au-delà de 19 les fournisseurs de tuiles n'ont plus de rendu.
    const val PREF_MAP_LOCATION_ZOOM = "map_location_zoom"
    const val DEFAULT_MAP_LOCATION_ZOOM = 16
    const val MIN_MAP_LOCATION_ZOOM = 10
    const val MAX_MAP_LOCATION_ZOOM = 19
    const val PREF_MAP_CLUSTER_STRENGTH = "map_cluster_strength"
    const val DEFAULT_MAP_CLUSTER_STRENGTH = 100
    // Rotation de la carte. « enabled » = le pincement à deux doigts peut faire pivoter la carte
    // (sinon elle reste bloquée plein nord, comportement historique). « follow orientation » = la
    // carte s'aligne toute seule sur la boussole, comme en navigation.
    const val PREF_MAP_ROTATION_ENABLED = "map_rotation_enabled"
    const val PREF_MAP_FOLLOW_ORIENTATION = "map_follow_orientation"
    const val DEFAULT_MAP_ROTATION_ENABLED = true
    const val DEFAULT_MAP_FOLLOW_ORIENTATION = false
    const val PREF_USE_MAPLIBRE_2D = "use_maplibre_2d"
    const val PREF_MAPLIBRE_USE_VECTOR = "maplibre_use_vector"
    const val PREF_SHOW_AZIMUTH_LINES = "show_azimuths"
    const val PREF_SHOW_AZIMUTH_CONES = "show_azimuths_cone"
    const val PREF_KEEP_AZIMUTHS_WHEN_ZOOMED_OUT = "keep_azimuths_when_zoomed_out"
    const val DEFAULT_KEEP_AZIMUTHS_WHEN_ZOOMED_OUT = false
    const val PREF_SHOW_RADIO_SITES = "show_radio_sites"
    const val PREF_SHOW_RADIO_TV = "show_radio_tv"
    const val PREF_SHOW_RADIO_BROADCAST = "show_radio_broadcast"
    const val PREF_SHOW_RADIO_PRIVATE_MOBILE = "show_radio_private_mobile"
    const val PREF_SHOW_RADIO_FH = "show_radio_fh"
    const val PREF_SHOW_RADIO_OTHER = "show_radio_other"
    const val PREF_SHOW_SIGNALQUEST_COVERAGE_POINTS = "show_signalquest_coverage_points"
    const val PREF_SHOW_SPEEDTEST_MAP_MARKERS = "show_speedtest_map_markers"
    const val PREF_SHOW_SITE_PHOTO_MAP_MARKERS = "show_site_photo_map_markers"
    const val PREF_PHOTO_CAROUSEL_INFINITE_LOOP = "photo_carousel_infinite_loop"
    const val PREF_SIGNALQUEST_COVERAGE_OPERATOR_KEYS = "signalquest_coverage_operator_keys"
    const val PREF_HIDE_UNDERGROUND_SITES = "hide_underground_sites"
    const val PREF_SHOW_ONLY_ZB_SITES = "show_only_zb_sites"
    const val PREF_SHOW_PROJECT_SITES = "show_project_sites"
    const val PREF_MOBILE_TECHNOLOGY_ONLY = "mobile_technology_only"
    const val DEFAULT_SHOW_AZIMUTH_LINES = true
    const val DEFAULT_SHOW_AZIMUTH_CONES = false
    const val PREF_LOW_POWER_LEVEL = "low_power_level"
    const val PREF_LOW_POWER_FOLLOW_SYSTEM = "low_power_follow_system"
    // Activé par défaut : sans réglage explicite, l'app s'aligne sur l'économie d'énergie d'Android.
    // Les utilisateurs ayant décoché l'interrupteur gardent leur choix (la clé est alors écrite).
    const val DEFAULT_LOW_POWER_FOLLOW_SYSTEM = true

    // Suivi live : clé historique (« notifications live ») gardée pour ne pas réinitialiser le
    // réglage des utilisateurs. Elle ne pilote que le service de suivi, pas le droit de notifier.
    const val PREF_ENABLE_LIVE_TRACKING = "enable_live_notifications"

    // Mode « traitement local » : voir les 5 crans LOCAL_MODE_* plus bas.
    const val PREF_LOCAL_MODE_LEVEL = "local_mode_level"
    // Drapeau de migration de l'échelle : les 4 crans d'origine sont passés à 5 (insertion de
    // « base en local, pannes serveur » en 1). Sans lui, un ancien niveau serait mal relu.
    const val PREF_LOCAL_MODE_SCALE_V2 = "local_mode_level_scale_v2"

    /**
     * Crans du traitement local. Les deux traitements (base, sites en panne) sont indépendants :
     * l'échelle les combine au lieu de les empiler, sinon générer sa base imposerait de récupérer
     * aussi les pannes sur l'appareil (et l'état « base ici, pannes serveur » n'était affichable
     * nulle part — il retombait sur « Serveur », qui prétendait le contraire).
     */
    const val LOCAL_MODE_SERVER = 0
    const val LOCAL_MODE_DB = 1
    const val LOCAL_MODE_OUTAGES = 2
    const val LOCAL_MODE_BOTH = 3
    const val LOCAL_MODE_MAX = 4

    const val PREF_OUTAGE_SOURCE_MODE = "outage_source_mode"
    var outageSourceMode = mutableStateOf(OutageSourceMode.OPERATORS)

    // Mode simplifié : carte au lancement, tiroir latéral à la place de l'accueil, fiche
    // support et fiches opérateurs fusionnées. Un seul interrupteur pilote l'ensemble.
    const val PREF_SIMPLE_MODE = "simple_mode"

    // Mode de navigation global de l'app (0 = Accueil standard, 1 = Barre de sélection en bas avec 5 choix)
    const val PREF_APP_NAV_MODE = "app_navigation_mode"
    const val PREF_PREVIOUS_NAV_MODE = "previous_nav_mode"
    const val APP_NAV_MODE_STANDARD = 0
    const val APP_NAV_MODE_BOTTOM_BAR = 1

    // Onglets de la barre de navigation inférieure (max 4 onglets en plus de « Plus »)
    const val PREF_BOTTOM_NAV_TABS = "bottom_nav_tabs_order"
    const val DEFAULT_BOTTOM_NAV_TABS = "nearby,map,trips,stats"
    val bottomNavTabs = mutableStateOf<List<String>>(listOf("nearby", "map", "trips", "stats"))

    // Transparence et opacité de la barre de navigation inférieure (0 = transparent, 100 = opaque)
    const val PREF_BOTTOM_NAV_OPACITY = "bottom_nav_opacity"
    const val DEFAULT_BOTTOM_NAV_OPACITY = 100
    val bottomNavOpacity = mutableIntStateOf(DEFAULT_BOTTOM_NAV_OPACITY)

    // Style "Liquid Glass" optionnel pour la barre flottante et le rail latéral One UI
    const val PREF_BOTTOM_NAV_LIQUID_GLASS = "bottom_nav_liquid_glass"
    const val DEFAULT_BOTTOM_NAV_LIQUID_GLASS = false
    val bottomNavLiquidGlass = mutableStateOf(DEFAULT_BOTTOM_NAV_LIQUID_GLASS)

    /**
     * Niveau unifié d'effet de verre / flou :
     * - [GlassEffectMode.OFF] : surfaces opaques, aucun flou ni estompage.
     * - [GlassEffectMode.FROSTED] : flou GPU sobre (sans réfraction AGSL) + estompage des bords de listes.
     * - [GlassEffectMode.LIQUID_GLASS] : flou GPU + réfraction optique AGSL, dispersion chromatique et reflets spéculaires.
     *
     * S'appuie sur les deux clés historiques `is_blur_enabled` et `bottom_nav_liquid_glass`
     * pour rester 100 % compatible avec les préférences et profils existants.
     */
    val glassEffectMode: GlassEffectMode
        get() = when {
            bottomNavLiquidGlass.value -> GlassEffectMode.LIQUID_GLASS
            isBlurEnabled.value -> GlassEffectMode.FROSTED
            else -> GlassEffectMode.OFF
        }

    // Côté de la barre verticale sur grand écran (foldable déplié, tablette, bureau)
    const val PREF_NAV_RAIL_SIDE = "nav_rail_side"
    const val NAV_RAIL_SIDE_LEFT = 0
    const val NAV_RAIL_SIDE_RIGHT = 1
    const val DEFAULT_NAV_RAIL_SIDE = NAV_RAIL_SIDE_RIGHT
    val navRailSide = mutableIntStateOf(DEFAULT_NAV_RAIL_SIDE)

    /**
     * Progression d'opacité normalisée entre 0f et 1f pour les éléments flottants de l'UI.
     * N'est active que si le mode barre de navigation inférieure est activé. Sinon, 1f (opaque).
     */
    val floatingUiOpacityProgress: Float
        get() = if (isBottomNavActive()) {
            (bottomNavOpacity.intValue / 100f).coerceIn(0f, 1f)
        } else {
            1f
        }

    /**
     * Alpha effectif pour les éléments et boutons flottants (barre de navigation, boutons carte, boutons de défilement).
     * En mode classique (sans barre inférieure), l'interface reste totalement opaque (1f).
     * En mode barre inférieure, applique le réglage d'opacité avec un plancher minimal de 55%
     * pour garantir un contraste et une lisibilité parfaits.
     */
    val floatingUiAlpha: Float
        get() = if (isBottomNavActive()) {
            (0.55f + 0.45f * floatingUiOpacityProgress).coerceIn(0f, 1f)
        } else {
            1f
        }

    /**
     * Couleur de bordure contrastée pour les éléments flottants selon le thème clair / sombre.
     * En mode classique (sans barre inférieure), renvoie la bordure Material 3 standard [outlineVariant].
     * En mode barre inférieure, un blanc fin et lumineux délimite la forme face aux fonds sombres ou forêts,
     * et un noir/gris foncé fin assure la délimitation sur les fonds clairs ou routes.
     */
    @Composable
    fun floatingUiBorderColor(): Color {
        if (!isBottomNavActive()) {
            return MaterialTheme.colorScheme.outlineVariant
        }
        val mode = themeMode.intValue
        val isDark = mode == 2 || (mode == 0 && isSystemInDarkTheme())
        val progress = floatingUiOpacityProgress
        return if (isDark) {
            Color.White.copy(alpha = 0.28f + 0.14f * progress)
        } else {
            Color.Black.copy(alpha = 0.22f + 0.14f * progress)
        }
    }

    /**
     * Élévation de l'ombre pour les surfaces flottantes.
     * En mode barre inférieure, l'élévation est à 0.dp pour éviter que les ombres ne transparaissent
     * à travers le verre dépoli. En mode classique opaque, l'élévation standard Material 3 est conservée.
     */
    fun floatingUiShadowElevation(classicElevation: Dp): Dp {
        return if (isBottomNavActive()) 0.dp else classicElevation
    }

    val allAvailableBottomNavTabs = listOf(
        "nearby",
        "map",
        "trips",
        "fh_map",
        "speedtests",
        "compass",
        "stats",
        "settings",
        "about",
        "help"
    )

    // Menu « Plus » pour le mode barre inférieure
    const val PREF_MORE_ORDER = "more_order"
    const val DEFAULT_MORE_ORDER = "nearby,map,trips,fh_map,compass,stats,settings,logo,about"
    val moreOrder = mutableStateOf<List<String>>(listOf("fh_map", "compass", "settings", "logo", "about"))

    const val PREF_MORE_SHOW_LOGO = "more_show_logo"
    const val PREF_MORE_SHOW_ABOUT = "more_show_about"
    const val PREF_MORE_SHOW_HELP = "more_show_help"
    const val PREF_MORE_SHOW_COMPASS = "more_show_compass"
    const val PREF_MORE_SHOW_NEARBY = "more_show_nearby"
    const val PREF_MORE_SHOW_MAP = "more_show_map"
    const val PREF_MORE_SHOW_TRIPS = "more_show_trips"
    const val PREF_MORE_SHOW_FH_MAP = "more_show_fh_map"
    const val PREF_MORE_SHOW_SPEEDTESTS = "more_show_speedtests"
    const val PREF_MORE_SHOW_STATS = "more_show_stats"
    const val PREF_MORE_LONG_PRESS_REORDER = "more_long_press_reorder"

    val moreShowLogo = mutableStateOf(true)
    val moreShowAbout = mutableStateOf(true)
    val moreShowHelp = mutableStateOf(true)
    val moreShowCompass = mutableStateOf(true)
    val moreShowNearby = mutableStateOf(true)
    val moreShowMap = mutableStateOf(true)
    val moreShowTrips = mutableStateOf(true)
    val moreShowFhMap = mutableStateOf(true)
    val moreShowSpeedtests = mutableStateOf(true)
    val moreShowStats = mutableStateOf(true)
    val moreLongPressReorder = mutableStateOf(true)

    val allAvailableMoreElements = listOf(
        "nearby",
        "map",
        "trips",
        "fh_map",
        "compass",
        "stats",
        "settings",
        "logo",
        "about"
    )

    // --- Apparence ---
    const val PREF_LOGO_MATERIAL_WAVES = "logo_material_waves"
    private const val PREF_LAST_SYNCED_SYSTEM_NIGHT_MODE = "last_synced_system_night_mode"
    fun defaultThemeMode(sdkInt: Int = Build.VERSION.SDK_INT): Int =
        if (sdkInt == 0 || sdkInt >= Build.VERSION_CODES.Q) 0 else 1
    var themeMode = mutableIntStateOf(0)
    var isBlurEnabled = mutableStateOf(true)
    var colorPalette = mutableStateOf(DEFAULT_COLOR_PALETTE)
    var appLogoDrawingChoice = mutableStateOf(AppLogoDrawingResources.AUTO)
    var isLogoMaterialWavesEnabled = mutableStateOf(true)

    // Style d'affichage des fiches : plein écran, ou fractionné (le contexte reste à gauche, le
    // détail s'ouvre à droite). Tant que l'utilisateur n'a rien choisi dans les réglages, on reste
    // sur AUTO, qui suit la taille de la fenêtre — cf. [splitDisplayEnabled].
    const val PREF_DISPLAY_STYLE = "display_style"
    const val DISPLAY_STYLE_AUTO = -1
    const val DISPLAY_STYLE_FULL_SCREEN = 0
    const val DISPLAY_STYLE_SPLIT = 1

    // Seuil « grand écran » de l'app, aligné sur celui des mises en page à deux volets
    // (ResponsiveDualPaneLayout, accueil, réglages).
    const val LARGE_SCREEN_MIN_DIMENSION_DP = 600

    var displayStyle = mutableIntStateOf(DISPLAY_STYLE_AUTO)

    // Taille de l'interface, en pourcentage (100 = rendu de reference "normal" historique).
    // Le facteur d'ecran est applique par-dessus dans GeoTowerUiStyle (dimensionnement adaptatif).
    var uiScalePercent = mutableIntStateOf(100)

    // État validé une fois au démarrage/onboarding, réutilisé par l'accueil pour éviter les faux bandeaux.
    var localDatabaseState = mutableStateOf<GeoTowerDatabaseValidator.LocalDatabaseState?>(null)

    // Interrupteur maître des notifications de l'app (voir AppNotifications) : séparé du suivi live,
    // il permet d'avoir les notifications sans le tracking.
    var enableAppNotifications = mutableStateOf(AppNotifications.DEFAULT_ENABLED)

    //Notification de téléchargement
    var enableUpdateNotifications = mutableStateOf(true) // Désactivé par défaut

    // Statut de l'antenne
    var siteShowStatus = mutableStateOf(true)
    var siteShowPhotos = mutableStateOf(true)
    var shareSiteStatus = mutableStateOf(true)
    var shareSiteSpeedtest = mutableStateOf(true) // 🚨 NEW

    // Langue globale de l'application (Système par défaut au 1er lancement)
    val appLanguage = mutableStateOf("Système")
    data class SystemLanguageChangeNotice(
        val previousLanguage: String,
        val newLanguage: String
    )
    val systemLanguageChangeNotice = mutableStateOf<SystemLanguageChangeNotice?>(null)

    // Suivi live (service GPS de premier plan). Le nom de la clé reste « enable_live_notifications »
    // pour ne pas perdre le réglage des utilisateurs, mais ce n'est PAS un droit de notifier :
    // celui-là appartient à AppNotifications.PREF_ENABLED, indépendant.
    var enableLiveTracking = mutableStateOf(false)

    // --- Mode faible consommation ---
    // 0 = Normal, 1 = Éco (équilibré), 2 = Éco+ (agressif). Le niveau effectif est calculé par PowerProfile.
    var lowPowerLevel = mutableIntStateOf(0)
    // Aligne le niveau sur l'économie d'énergie d'Android (force au moins Éco quand le système est en éco).
    var lowPowerFollowSystem = mutableStateOf(DEFAULT_LOW_POWER_FOLLOW_SYSTEM)

    // --- Mode « traitement local » (autonomie serveur) ---
    // Niveau choisi : 0 Serveur / 1 Sites HS local / 2 Base+sites local / 3 Autonomie max.
    var localModeLevel = mutableIntStateOf(0)
    // Éligibilité de l'appareil à la génération locale de la base (RAM/stockage), évaluée au runtime.
    var localBuildEligible = mutableStateOf(false)

    // --- Mode simplifié ---
    // Choix de l'utilisateur. Passer par [simpleModeActive] pour l'appliquer : le kill-switch
    // distant peut le neutraliser sans effacer la préférence.
    var simpleMode = mutableStateOf(false)

    // --- Mode de navigation ---
    // 0 = Accueil standard, 1 = Barre de sélection en bas avec 5 onglets.
    var appNavMode = mutableIntStateOf(APP_NAV_MODE_STANDARD)

    // --- UNITÉS DE MESURE ---
    // 0 = Kilomètres (km), 1 = Miles (mi)
    var distanceUnit = mutableIntStateOf(0)
    // 0 = km/h, 1 = mph
    var speedUnit = mutableIntStateOf(0)

    // --- Carte ---
    var mapProvider = mutableIntStateOf(0)
    var ignStyle = mutableIntStateOf(0)

    val signalQuestCoverageOperatorKeys = setOf(
        OperatorColors.ORANGE_KEY,
        OperatorColors.SFR_KEY,
        OperatorColors.BOUYGUES_KEY,
        OperatorColors.FREE_KEY
    ) + OperatorColors.canada.map { it.key }.toSet()
    // Un seul opérateur peut être affiché à la fois pour la couverture SignalQuest.
    val defaultSignalQuestCoverageOperatorKeys = setOf(OperatorColors.ORANGE_KEY)

    var showSpeedometer = mutableStateOf(true)
    // Outil de mesure : true = supprimer un trait reconnecte la chaîne (recalcule avec le point
    // précédent) ; false = les autres traits ne bougent pas (comportement par défaut).
    var measureReconnectOnDelete = mutableStateOf(false)
    // Outil de mesure : 0 = trait direct (à vol d'oiseau), 1 = par la route, 2 = par les chemins.
    // Les deux derniers demandent un itinéraire au service navigation IGN (RouteApi) et affichent
    // la distance réelle du trajet ; le trait direct ne consomme aucun réseau.
    var measureFollowRoadsMode = mutableIntStateOf(0)
    // Itinéraires : true = demander le trajet le plus court en distance, false = le plus rapide,
    // qui est le défaut du service et privilégie les grands axes. Vaut pour la mesure « par la
    // route » comme pour les trajets planifiés. Cf. routeOptimization().
    var routePreferShortest = mutableStateOf(false)
    var showMapLocationMarker = mutableStateOf(true)
    // Déplacement continu du repère de position entre deux points GPS (interpolation, extrapolation
    // et estime piétonne). Coupé d'office en mode faible consommation, cf. PowerProfile.
    var smoothMapLocation = mutableStateOf(DEFAULT_SMOOTH_MAP_LOCATION)
    // Rotation de la carte au doigt, et alignement automatique sur la boussole. Les deux sont
    // indépendants : on peut vouloir suivre son cap sans jamais tourner la carte à la main.
    var mapRotationEnabled = mutableStateOf(DEFAULT_MAP_ROTATION_ENABLED)
    var mapFollowOrientation = mutableStateOf(DEFAULT_MAP_FOLLOW_ORIENTATION)
    var mapLocationZoom = mutableIntStateOf(DEFAULT_MAP_LOCATION_ZOOM)
    var mapClusterStrength = mutableIntStateOf(DEFAULT_MAP_CLUSTER_STRENGTH)
    var showRadioSites = mutableStateOf(false)
    var showRadioTv = mutableStateOf(false)
    var showRadioBroadcast = mutableStateOf(false)
    var showRadioPrivateMobile = mutableStateOf(false)
    var showRadioFh = mutableStateOf(false)
    var showRadioOther = mutableStateOf(false)
    var showSignalQuestCoveragePoints = mutableStateOf(false)
    var showSpeedtestMapMarkers = mutableStateOf(false)
    var showSitePhotoMapMarkers = mutableStateOf(false)
    var selectedSignalQuestCoverageOperatorKeys = mutableStateOf(defaultSignalQuestCoverageOperatorKeys)

    // --- FILTRES : OPÉRATEURS ---
    var showOrange = mutableStateOf(true)
    var showSfr = mutableStateOf(true)
    var showBouygues = mutableStateOf(true)
    var showFree = mutableStateOf(true)
    var selectedOperatorKeys = mutableStateOf(OperatorColors.defaultVisibleKeys)

    // --- FILTRES : AZIMUTS ---
    var showAzimuths = mutableStateOf(DEFAULT_SHOW_AZIMUTH_LINES)

    var showAzimuthsCone = mutableStateOf(DEFAULT_SHOW_AZIMUTH_CONES)
    var keepAzimuthsWhenZoomedOut = mutableStateOf(DEFAULT_KEEP_AZIMUTHS_WHEN_ZOOMED_OUT)

    // --- FILTRES : AFFICHAGE DES SITES ---
    var showSitesInService = mutableStateOf(true)
    var showSitesOutOfService = mutableStateOf(true)

    // Troisieme statut, a cote de « En service » / « En Panne » : les sites « totalement en
    // projet », dont aucune emission n'est en service (has_active = 0 et statut non actif,
    // cf. LocalisationEntity.isDeclaredActive()). Un site qui n'a que quelques nouvelles
    // frequences en projet reste, lui, dans le statut « En service ».
    var showProjectSites = mutableStateOf(true)

    var hideUndergroundSites = mutableStateOf(false)
    var showOnlyZbSites = mutableStateOf(false)

    // --- SLIDER TEMPOREL (apparition des sites par date de mise en service) ---
    // Ephemere : non persiste (l'app ne doit pas rouvrir bloquee dans le passe).
    // Lu par le MapViewModel pour forcer le chargement detaille (pas de clustering) quand actif.
    var timeSliderActive = mutableStateOf(false)
    var timeSliderThreshold = mutableStateOf<Int?>(null)

    // --- FILTRES : TECHNOLOGIES ---
    var showTechno2G = mutableStateOf(true)
    var showTechno3G = mutableStateOf(true)
    var showTechno4G = mutableStateOf(true)
    var showTechno5G = mutableStateOf(true)
    var showTechnoFH = mutableStateOf(true)
    var showFhLinks = mutableStateOf(false)
    var mobileTechnologyOnly = mutableStateOf(MobileTechnologyOnly.NONE)

    // --- FILTRES : FRÉQUENCES ---

    // 2G GSM
    var f2G_900 = mutableStateOf(true)
    var f2G_1800 = mutableStateOf(true)

    // 3G UMTS
    var f3G_900 = mutableStateOf(true)
    var f3G_1900 = mutableStateOf(true)
    var f3G_2100 = mutableStateOf(true)

    // 4G LTE
    var f4G_600 = mutableStateOf(true)
    var f4G_700 = mutableStateOf(true)
    var f4G_800 = mutableStateOf(true)
    var f4G_900 = mutableStateOf(true)
    var f4G_1800 = mutableStateOf(true)
    var f4G_2100 = mutableStateOf(true)
    var f4G_2300 = mutableStateOf(true)
    var f4G_2600 = mutableStateOf(true)
    var f4G_3500 = mutableStateOf(true)

    // 5G NR
    var f5G_600 = mutableStateOf(true)
    var f5G_700 = mutableStateOf(true)
    var f5G_850 = mutableStateOf(true)
    var f5G_1400 = mutableStateOf(true)
    var f5G_1900 = mutableStateOf(true)
    var f5G_2000 = mutableStateOf(true)
    var f5G_2100 = mutableStateOf(true)
    var f5G_2600 = mutableStateOf(true)
    var f5G_3500 = mutableStateOf(true)
    var f5G_3800 = mutableStateOf(true)
    var f5G_4200 = mutableStateOf(true)
    var f5G_26000 = mutableStateOf(true)

    // --- FILTRES : FRÉQUENCES (DÉTAILS DU SITE) ---
    var siteShowTechno2G = mutableStateOf(true)
    var siteShowTechno3G = mutableStateOf(true)
    var siteShowTechno4G = mutableStateOf(true)
    var siteShowTechno5G = mutableStateOf(true)
    var siteShowTechnoFH = mutableStateOf(true)

    var siteF2G_900 = mutableStateOf(true)
    var siteF2G_1800 = mutableStateOf(true)
    var siteF3G_900 = mutableStateOf(true)
    var siteF3G_1900 = mutableStateOf(true)
    var siteF3G_2100 = mutableStateOf(true)
    var siteF4G_600 = mutableStateOf(true)
    var siteF4G_700 = mutableStateOf(true)
    var siteF4G_800 = mutableStateOf(true)
    var siteF4G_900 = mutableStateOf(true)
    var siteF4G_1800 = mutableStateOf(true)
    var siteF4G_2100 = mutableStateOf(true)
    var siteF4G_2300 = mutableStateOf(true)
    var siteF4G_2600 = mutableStateOf(true)
    var siteF4G_3500 = mutableStateOf(true)
    var siteF5G_600 = mutableStateOf(true)
    var siteF5G_700 = mutableStateOf(true)
    var siteF5G_850 = mutableStateOf(true)
    var siteF5G_1400 = mutableStateOf(true)
    var siteF5G_1900 = mutableStateOf(true)
    var siteF5G_2000 = mutableStateOf(true)
    var siteF5G_2100 = mutableStateOf(true)
    var siteF5G_2600 = mutableStateOf(true)
    var siteF5G_3500 = mutableStateOf(true)
    var siteF5G_3800 = mutableStateOf(true)
    var siteF5G_4200 = mutableStateOf(true)
    var siteF5G_26000 = mutableStateOf(true)

    var siteFreqGridDisplay = mutableStateOf(true)

    // --- FILTRES : LARGEUR DE BANDE ET SPECTRE (DÉTAILS DU SITE) ---
    // Les clés de préférences gardent leur nom historique « site_show_spectrum* » : ces trois
    // interrupteurs pilotent en réalité la largeur de bande (anciennement libellée « Spectre »).
    var siteShowBandwidth = mutableStateOf(true) // Switch principal maître
    var siteShowBandwidthPerRange = mutableStateOf(true)
    var siteShowBandwidthTotal = mutableStateOf(true)

    /** Spectre occupé (« 708-718 MHz ») : colonne du tableau des antennes et lignes de la fiche. */
    var siteShowSpectrumRanges = mutableStateOf(true)

    // --- ORDRE DES TECHNOLOGIES ET FRÉQUENCES (SITE) ---
    val globalTechOrder = mutableStateOf(TechFrequencyOrder.DESCENDING)

    val pageOrders: Map<ScreenPageTarget, MutableState<String>> = mapOf(
        ScreenPageTarget.SITE_DETAIL to mutableStateOf("global"),
        ScreenPageTarget.MAP to mutableStateOf("global"),
        ScreenPageTarget.SEARCH_LIST to mutableStateOf("global"),
        ScreenPageTarget.LIVE_MONITOR to mutableStateOf("global")
    )

    fun resolveOrderForScreen(target: ScreenPageTarget): TechFrequencyOrder {
        if (target == ScreenPageTarget.GLOBAL) return globalTechOrder.value
        val specific = pageOrders[target]?.value ?: "global"
        return if (specific == "global") {
            globalTechOrder.value
        } else {
            TechFrequencyOrder.fromId(specific)
        }
    }

    fun setGlobalTechOrder(context: Context, order: TechFrequencyOrder) {
        globalTechOrder.value = order
        context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putString(ScreenPageTarget.GLOBAL.prefKey, order.id)
            .apply()
        syncLegacyOrders(resolveOrderForScreen(ScreenPageTarget.SITE_DETAIL))
    }

    fun setScreenTechOrder(context: Context, target: ScreenPageTarget, value: String) {
        pageOrders[target]?.value = value
        context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putString(target.prefKey, value)
            .apply()
        if (target == ScreenPageTarget.SITE_DETAIL) {
            syncLegacyOrders(resolveOrderForScreen(ScreenPageTarget.SITE_DETAIL))
        }
    }

    fun syncLegacyOrders(order: TechFrequencyOrder) {
        siteTechnoOrder.value = TechFrequencyOrderHelper.technologiesOrder(order)
        siteFreqOrder5G.value = TechFrequencyOrderHelper.frequenciesOrder5G(order)
        siteFreqOrder4G.value = TechFrequencyOrderHelper.frequenciesOrder4G(order)
        siteFreqOrder3G.value = TechFrequencyOrderHelper.frequenciesOrder3G(order)
        siteFreqOrder2G.value = TechFrequencyOrderHelper.frequenciesOrder2G(order)
    }

    var siteTechnoOrder = mutableStateOf(listOf("5G", "4G", "3G", "2G", "FH"))

    var siteFreqOrder5G = mutableStateOf(listOf("26000", "4200", "3800", "3500", "2600", "2100", "2000", "1900", "1400", "850", "700", "600"))
    var siteFreqOrder4G = mutableStateOf(listOf("3500", "2600", "2300", "2100", "1800", "900", "800", "700", "600"))
    var siteFreqOrder3G = mutableStateOf(listOf("2100", "1900", "900"))
    var siteFreqOrder2G = mutableStateOf(listOf("1800", "900"))

    // --- PARTAGE PAR DÉFAUT (CARTE) ---
    var shareMapAzimuths = mutableStateOf(true)
    var shareMapSpeedometer = mutableStateOf(false)
    var shareMapScale = mutableStateOf(true)
    var shareMapAttribution = mutableStateOf(true)
    var shareMapConfidential = mutableStateOf(false)

    // Variable globale pour l'opérateur par défaut
    val defaultOperator = mutableStateOf("Aucun")

    // Mode de navigation des réglages sur GRAND ÉCRAN (0 = défilement continu, 1 = pages).
    // Défaut 1 : comme sur téléphone, on arrive sur l'accueil par sections. Inerte sur téléphone,
    // où c'est settingsSectionsMode qui décide.
    const val PREF_NAV_MODE = "nav_mode"
    const val DEFAULT_NAV_MODE = 1
    var navMode = mutableIntStateOf(DEFAULT_NAV_MODE)

    // Téléphone : accueil des réglages par sections (true) ou tout sur une seule page (false).
    // Le mode « pages » des grands écrans reste piloté par navMode (il a sa barre latérale).
    const val PREF_SETTINGS_SECTIONS_MODE = "settings_sections_mode"
    var settingsSectionsMode = mutableStateOf(true)

    // --- MODE D'AFFICHAGE ---
    var uiMode = mutableStateOf(AppUiMode.Auto)
    val useOneUiDesign: Boolean
        get() = uiMode.value.usesOneUi()

    //Masquer les boutons sur l'écran d'accueil

    val showNearbyPage = mutableStateOf(true)
    val showMapPage = mutableStateOf(true)
    // Éteinte par défaut, comme la préférence : la boussole s'ouvre depuis la boîte à outils.
    val showCompassPage = mutableStateOf(false)
    val showStatsPage = mutableStateOf(true)

    // Ordre des éléments de l'accueil (boutons + logo), miroir observable de `pages_order`.
    // Deux endroits l'écrivent — « Personnalisation des pages » et l'appui long sur la page
    // elle-même — et chacun doit voir tout de suite ce que l'autre a fait.
    val pagesOrder = mutableStateOf(HomePrefs.normalizeOrder(HomePrefs.DEFAULT_PAGES_ORDER.split(",")))

    // Déplacement des éléments de l'accueil par appui long, directement sur la page.
    const val PREF_HOME_LONG_PRESS_REORDER = "home_long_press_reorder"
    val homeLongPressReorder = mutableStateOf(true)

    // Coin du bouton « Aides ». Miroité pour la même raison que l'ordre : l'appui long le déplace
    // depuis la page, les quatre choix des réglages doivent suivre, et inversement.
    const val PREF_HOME_HELP_POSITION = "home_help_position"
    const val DEFAULT_HOME_HELP_POSITION = "bottom_end"
    val homeHelpPosition = mutableStateOf(DEFAULT_HOME_HELP_POSITION)

    const val PREF_HOME_SPEEDTEST_POSITION = "home_speedtest_position"
    const val DEFAULT_HOME_SPEEDTEST_POSITION = "bottom_start"
    val homeSpeedtestPosition = mutableStateOf(DEFAULT_HOME_SPEEDTEST_POSITION)

    const val PREF_HOME_UPLOAD_QUEUE_POSITION = "home_upload_queue_position"
    const val DEFAULT_HOME_UPLOAD_QUEUE_POSITION = "bottom_start"
    val homeUploadQueuePosition = mutableStateOf(DEFAULT_HOME_UPLOAD_QUEUE_POSITION)

    val homeShowQuitButton = mutableStateOf(true)

    // Volet latéral du mode simplifié : ordre des boutons et déplacement par appui long.
    val simpleDrawerOrder = mutableStateOf(SimpleDrawerPrefs.normalizeOrder(SimpleDrawerPrefs.DEFAULT_DRAWER_ORDER.split(",")))
    const val PREF_SIMPLE_DRAWER_LONG_PRESS_REORDER = "simple_drawer_long_press_reorder"
    val simpleDrawerLongPressReorder = mutableStateOf(true)

    val simpleDrawerShowEmitters = mutableStateOf(true)
    val simpleDrawerShowMap = mutableStateOf(true)
    val simpleDrawerShowTrips = mutableStateOf(true)
    val simpleDrawerShowStats = mutableStateOf(true)
    val simpleDrawerShowChangesMap = mutableStateOf(true)
    val simpleDrawerShowFhMap = mutableStateOf(true)
    val simpleDrawerShowNotifications = mutableStateOf(true)
    val simpleDrawerShowHelp = mutableStateOf(true)
    val simpleDrawerShowQuit = mutableStateOf(true)

    var statsDisplayMode = mutableStateOf(StatsDisplayMode.Both)

    // --- Capteurs matériels ---
    var hasCompass = mutableStateOf(true) // Vrai par défaut, vérifié au lancement
    var supports3DMap = mutableStateOf(true) // Déterminé au démarrage selon le support OpenGL ES 3.0
    var useMapLibre2D = mutableStateOf(true) // Moteur MapLibre en 2D (actif par défaut si OpenGL ES 3.0 est supporté ; osmdroid reste actif pour le hors-ligne .map)
    var mapLibreUseVector = mutableStateOf(false) // En MapLibre 2D : false = calques raster (OSM/IGN/Esri), true = style vectoriel OpenFreeMap

    // --- AFFICHAGE DES SPEEDTESTS
    var siteShowSpeedtest = mutableStateOf(true)

    // --- FILTRES : PHOTOS & SCHÉMAS ---
    var siteShowCellularFrPhotos = mutableStateOf(true)
    var siteShowSignalQuestPhotos = mutableStateOf(true)
    var siteShowSchemes = mutableStateOf(true)
    var siteShowPhotoExif = mutableStateOf(true)
    var photoCarouselInfiniteLoop = mutableStateOf(true)

    fun loadMapDisplayPreferences(prefs: SharedPreferences) {
        defaultOperator.value = MapDisplayPrefs.defaultOperator.read(prefs)

        showOrange.value = MapDisplayPrefs.showOrange.read(prefs)
        showSfr.value = MapDisplayPrefs.showSfr.read(prefs)
        showBouygues.value = MapDisplayPrefs.showBouygues.read(prefs)
        showFree.value = MapDisplayPrefs.showFree.read(prefs)
        setSelectedOperatorKeys(loadSelectedOperatorKeys(prefs))

        showAzimuths.value = MapDisplayPrefs.showAzimuthLines.read(prefs)
        showAzimuthsCone.value = MapDisplayPrefs.showAzimuthCones.read(prefs)
        keepAzimuthsWhenZoomedOut.value = MapDisplayPrefs.keepAzimuthsWhenZoomedOut.read(prefs)
        showMapLocationMarker.value = MapDisplayPrefs.showLocationMarker.read(prefs)
        smoothMapLocation.value = MapDisplayPrefs.smoothLocation.read(prefs)
        mapRotationEnabled.value = MapDisplayPrefs.mapRotationEnabled.read(prefs)
        mapFollowOrientation.value = MapDisplayPrefs.mapFollowOrientation.read(prefs)
        useMapLibre2D.value = prefs.getBoolean(PREF_USE_MAPLIBRE_2D, supports3DMap.value)
        mapLibreUseVector.value = prefs.getBoolean(PREF_MAPLIBRE_USE_VECTOR, false)
        mapLocationZoom.intValue = MapDisplayPrefs.locationZoom.read(prefs)
            .coerceIn(MIN_MAP_LOCATION_ZOOM, MAX_MAP_LOCATION_ZOOM)
        mapClusterStrength.intValue = MapDisplayPrefs.mapClusterStrength.read(prefs).coerceIn(10, 100)
            .coerceIn(0, 100)
        val legacyShowRadioSites = MapDisplayPrefs.showRadioSites.read(prefs)
        showRadioTv.value = prefs.getBoolean(PREF_SHOW_RADIO_TV, legacyShowRadioSites)
        showRadioBroadcast.value = prefs.getBoolean(PREF_SHOW_RADIO_BROADCAST, legacyShowRadioSites)
        showRadioPrivateMobile.value = prefs.getBoolean(PREF_SHOW_RADIO_PRIVATE_MOBILE, legacyShowRadioSites)
        showRadioFh.value = prefs.getBoolean(PREF_SHOW_RADIO_FH, legacyShowRadioSites)
        showRadioOther.value = prefs.getBoolean(PREF_SHOW_RADIO_OTHER, legacyShowRadioSites)
        updateShowRadioSitesFromCategoryFilters()
        showSignalQuestCoveragePoints.value = prefs.getBoolean(PREF_SHOW_SIGNALQUEST_COVERAGE_POINTS, false)
        showSpeedtestMapMarkers.value = prefs.getBoolean(PREF_SHOW_SPEEDTEST_MAP_MARKERS, false)
        showSitePhotoMapMarkers.value = prefs.getBoolean(PREF_SHOW_SITE_PHOTO_MAP_MARKERS, false)
        selectedSignalQuestCoverageOperatorKeys.value = loadSignalQuestCoverageOperatorKeys(prefs)
        showSpeedometer.value = MapDisplayPrefs.showSpeedometer.read(prefs)
        measureReconnectOnDelete.value = MapDisplayPrefs.measureReconnectOnDelete.read(prefs)
        measureFollowRoadsMode.intValue = MapDisplayPrefs.measureFollowRoadsMode.read(prefs)
        routePreferShortest.value = MapDisplayPrefs.routePreferShortest.read(prefs)

        showSitesInService.value = MapDisplayPrefs.showSitesInService.read(prefs)
        showSitesOutOfService.value = MapDisplayPrefs.showSitesOutOfService.read(prefs)
        hideUndergroundSites.value = MapDisplayPrefs.hideUndergroundSites.read(prefs)
        showOnlyZbSites.value = MapDisplayPrefs.showOnlyZbSites.read(prefs)
        showProjectSites.value = MapDisplayPrefs.showProjectSites.read(prefs)

        showTechno2G.value = MapDisplayPrefs.showTechno2G.read(prefs)
        showTechno3G.value = MapDisplayPrefs.showTechno3G.read(prefs)
        showTechno4G.value = MapDisplayPrefs.showTechno4G.read(prefs)
        showTechno5G.value = MapDisplayPrefs.showTechno5G.read(prefs)
        showTechnoFH.value = MapDisplayPrefs.showTechnoFh.read(prefs)
        showFhLinks.value = prefs.getBoolean("show_fh_links", false)
        mobileTechnologyOnly.value = MobileTechnologyOnly.fromPreferenceValue(
            MapDisplayPrefs.mobileTechnologyOnly.read(prefs)
        )

        f2G_900.value = MapDisplayPrefs.f2G900.read(prefs)
        f2G_1800.value = MapDisplayPrefs.f2G1800.read(prefs)

        f3G_900.value = MapDisplayPrefs.f3G900.read(prefs)
        f3G_1900.value = MapDisplayPrefs.f3G1900.read(prefs)
        f3G_2100.value = MapDisplayPrefs.f3G2100.read(prefs)

        f4G_600.value = MapDisplayPrefs.f4G600.read(prefs)
        f4G_700.value = MapDisplayPrefs.f4G700.read(prefs)
        f4G_800.value = MapDisplayPrefs.f4G800.read(prefs)
        f4G_900.value = MapDisplayPrefs.f4G900.read(prefs)
        f4G_1800.value = MapDisplayPrefs.f4G1800.read(prefs)
        f4G_2100.value = MapDisplayPrefs.f4G2100.read(prefs)
        f4G_2300.value = MapDisplayPrefs.f4G2300.read(prefs)
        f4G_2600.value = MapDisplayPrefs.f4G2600.read(prefs)
        f4G_3500.value = MapDisplayPrefs.f4G3500.read(prefs)

        f5G_600.value = MapDisplayPrefs.f5G600.read(prefs)
        f5G_700.value = MapDisplayPrefs.f5G700.read(prefs)
        f5G_850.value = MapDisplayPrefs.f5G850.read(prefs)
        f5G_1400.value = MapDisplayPrefs.f5G1400.read(prefs)
        f5G_1900.value = MapDisplayPrefs.f5G1900.read(prefs)
        f5G_2000.value = MapDisplayPrefs.f5G2000.read(prefs)
        f5G_2100.value = MapDisplayPrefs.f5G2100.read(prefs)
        f5G_2600.value = MapDisplayPrefs.f5G2600.read(prefs)
        f5G_3500.value = MapDisplayPrefs.f5G3500.read(prefs)
        f5G_3800.value = MapDisplayPrefs.f5G3800.read(prefs)
        f5G_4200.value = MapDisplayPrefs.f5G4200.read(prefs)
        f5G_26000.value = MapDisplayPrefs.f5G26000.read(prefs)
    }

    /**
     * Le mode d'optimisation à demander au service d'itinéraire, d'après [routePreferShortest].
     * Source unique pour les trois endroits qui calculent une route : la mesure « par la route »,
     * les segments d'un trajet planifié et son trajet d'approche.
     */
    fun routeOptimization(): String =
        if (routePreferShortest.value) RouteApi.OPTIMIZATION_SHORTEST else RouteApi.OPTIMIZATION_FASTEST

    // --- Mode « traitement local » : niveau effectif + dérivés ---
    /** Niveau effectif : le kill-switch distant [RemoteFeatureFlags.Features.LOCAL_MODE_ENABLED] peut forcer 0. */
    fun effectiveLocalModeLevel(): Int =
        if (RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.LOCAL_MODE_ENABLED)) {
            localModeLevel.intValue
        } else {
            0
        }

    /**
     * Le cran [level] emporte-t-il la génération locale de la base ? Vrai pour [LOCAL_MODE_DB]
     * (base seule) et à partir de [LOCAL_MODE_BOTH]. Indépendant de l'éligibilité de l'appareil :
     * les écrans s'en servent pour afficher leurs réglages même sur un appareil non éligible.
     */
    fun levelBuildsDbLocally(level: Int): Boolean = level == LOCAL_MODE_DB || level >= LOCAL_MODE_BOTH

    /** Le cran [level] emporte-t-il la récupération des pannes sur l'appareil ? */
    fun levelFetchesOutagesLocally(level: Int): Boolean = level >= LOCAL_MODE_OUTAGES

    /**
     * Les sites en panne sont récupérés/localisés sur l'appareil.
     *
     * SEULE vérité sur la source des pannes : il n'existe plus de réglage concurrent. Tout ce qui
     * décide « local ou serveur » (repository, planification en fond, worker, écrans) doit passer
     * par ici, sinon on retombe sur l'incohérence d'avant (un planificateur qui lance un worker
     * qui refuse de travailler).
     */
    fun outagesLocal(): Boolean = levelFetchesOutagesLocally(effectiveLocalModeLevel())

    /** Cran « base en local » ET appareil éligible : la base est générée ici (bloque le téléchargement serveur). */
    fun dbForcedLocal(): Boolean =
        levelBuildsDbLocally(effectiveLocalModeLevel()) && localBuildEligible.value

    /** [LOCAL_MODE_MAX] : coupe SignalQuest (photos + envoi), la vérif de mise à jour et l'API live. */
    fun blockCommunityAndUpdates(): Boolean = effectiveLocalModeLevel() >= LOCAL_MODE_MAX

    /**
     * [LOCAL_MODE_MAX] coupe aussi le manifeste des bases **générables** (mobile, radio) —
     * versions ET téléchargement — mais seulement si l'appareil sait justement les générer.
     *
     * Sans cette condition, un appareil inéligible (RAM/stockage) au cran maximal n'avait plus
     * AUCUNE donnée : pas de génération locale (matériel insuffisant) et pas de téléchargement
     * (manifeste coupé) — donc une application vide, ce que personne ne choisit sciemment en
     * cochant « autonomie maximale ». Sur ces appareils, l'autonomie est appliquée à tout le reste
     * (photos communautaires, mise à jour de l'app, API live) et les bases principales continuent
     * d'être téléchargées. Les écrans le disent explicitement, la promesse du cran doit rester
     * exacte.
     *
     * La règle est « au cran maximal, on dispose exactement de ce qu'un appareil éligible saurait
     * construire » : ce prédicat ne vaut donc QUE pour les bases que le build local produit. La
     * base eNB/gNB (fichier partenaire, non reconstructible) reste coupée pour tout le monde via
     * [blockCommunityAndUpdates] — sinon le téléphone le plus capable en aurait moins que l'autre.
     */
    fun blockServerDatabase(): Boolean =
        blocksServerDatabase(effectiveLocalModeLevel(), localBuildEligible.value)

    /** Décision pure derrière [blockServerDatabase], isolée pour être testable sans Android. */
    fun blocksServerDatabase(level: Int, localBuildEligible: Boolean): Boolean =
        level >= LOCAL_MODE_MAX && localBuildEligible

    /** Applique un niveau : persiste, recalcule l'éligibilité et réconcilie la planif des pannes. */
    fun setOutageSourceMode(context: Context, mode: OutageSourceMode) {
        outageSourceMode.value = mode
        context.applicationContext
            .getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_OUTAGE_SOURCE_MODE, mode.key)
            .apply()
        context.applicationContext
            .getSharedPreferences(PreferenceStores.ANFR_SETTINGS, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_OUTAGE_SOURCE_MODE, mode.key)
            .putString(fr.geotower.data.outages.OutageLocalConfig.KEY_SOURCE_MODE, mode.key)
            .apply()
    }

    fun setLocalModeLevel(context: Context, level: Int) {
        val clamped = level.coerceIn(LOCAL_MODE_SERVER, LOCAL_MODE_MAX)
        localModeLevel.intValue = clamped
        context.applicationContext
            .getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putInt(PREF_LOCAL_MODE_LEVEL, clamped)
            .apply()
        localBuildEligible.value = LocalBuildCapability.evaluate(context).eligible
        OutageBackgroundScheduler.reconcile(context)
    }

    /**
     * Aligne le cran sur ce qui vient de se produire : une base **générée sur l'appareil** est
     * exactement l'état que « Serveur » nie. Appelé après chaque installation réussie d'une base
     * construite localement (cf. `LocalDbBuildPipeline`).
     *
     * Ce n'est pas une décision prise à la place de l'utilisateur : la génération est toujours une
     * action explicite de sa part. C'est surtout la seule façon de tenir la promesse — c'est
     * [dbForcedLocal] qui empêche le téléchargement d'écraser la base construite, et il ne regarde
     * que le cran. Rester à « Serveur » revenait à laisser la prochaine mise à jour automatique
     * défaire le travail que l'appareil venait de fournir.
     *
     * Sans effet si le cran génère déjà la base. Sans effet non plus si l'appareil n'est pas
     * éligible : un build « forcé » sous les budgets mesurés ne doit pas sélectionner un cran que
     * l'écran affiche grisé et que [dbForcedLocal] ignorerait de toute façon — ce cas-là reste
     * signalé par la ligne « votre base a été générée ici » du panneau des crans.
     */
    fun alignLocalModeLevelAfterLocalBuild(context: Context) {
        if (!LocalBuildCapability.evaluate(context).eligible) return
        // Relu dans les préférences plutôt que dans l'état mémoire : le cran est écrit par les
        // écrans, cette méthode est appelée depuis un worker.
        val current = context.applicationContext
            .getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .getInt(PREF_LOCAL_MODE_LEVEL, LOCAL_MODE_SERVER)
        val target = levelAfterLocalDbBuild(current)
        if (target != current) setLocalModeLevel(context, target)
    }

    /**
     * Cran équivalent une fois la base générée ici, **à réglage des pannes constant** :
     * [LOCAL_MODE_SERVER] → [LOCAL_MODE_DB], [LOCAL_MODE_OUTAGES] → [LOCAL_MODE_BOTH]. Les crans qui
     * génèrent déjà la base ne bougent pas. Les deux axes étant indépendants, générer sa base ne
     * doit jamais rapatrier les pannes sur l'appareil au passage. Décision pure, testable sans
     * Android.
     */
    fun levelAfterLocalDbBuild(level: Int): Int = when {
        levelBuildsDbLocally(level) -> level
        levelFetchesOutagesLocally(level) -> LOCAL_MODE_BOTH
        else -> LOCAL_MODE_DB
    }

    /**
     * Migration ponctuelle : l'échelle est passée de 4 à 5 crans. L'ancien 1 (« sites en panne en
     * local ») valait ce qui est aujourd'hui [LOCAL_MODE_OUTAGES] ; tout ce qui était ≥ 1 glisse
     * donc d'un cran, la place libérée en 1 revenant à la base seule. Sans ce décalage, un ancien
     * « autonomie maximale » se réveillerait en « base + pannes », photos et mises à jour
     * rallumées dans son dos.
     *
     * Idempotent (drapeau [PREF_LOCAL_MODE_SCALE_V2]), à appeler AVANT toute lecture du niveau et
     * AVANT [migrateLegacyOutageSourcePref], qui raisonne, lui, sur la nouvelle échelle.
     */
    fun migrateLocalModeLevelScale(context: Context) {
        val prefs = context.applicationContext
            .getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        if (prefs.getBoolean(PREF_LOCAL_MODE_SCALE_V2, false)) return
        prefs.edit()
            .putInt(
                PREF_LOCAL_MODE_LEVEL,
                migratedLocalModeLevel(prefs.getInt(PREF_LOCAL_MODE_LEVEL, LOCAL_MODE_SERVER)),
            )
            .putBoolean(PREF_LOCAL_MODE_SCALE_V2, true)
            .apply()
    }

    /**
     * Décalage pur de l'échelle, extrait pour être testable : tout ancien cran ≥ 1 glisse d'un
     * rang (1 pannes → [LOCAL_MODE_OUTAGES], 2 base + pannes → [LOCAL_MODE_BOTH], 3 autonomie max
     * → [LOCAL_MODE_MAX]), le 0 ne bouge pas.
     */
    fun migratedLocalModeLevel(legacyLevel: Int): Int =
        if (legacyLevel <= LOCAL_MODE_SERVER) {
            LOCAL_MODE_SERVER
        } else {
            (legacyLevel + 1).coerceAtMost(LOCAL_MODE_MAX)
        }

    /**
     * Migration ponctuelle : l'ancien interrupteur « Récupérer les pannes sur l'appareil »
     * (clé `outages_source` du store "settings") a été absorbé par le niveau de traitement local.
     * Un ancien « local » devient [LOCAL_MODE_OUTAGES] — ou [LOCAL_MODE_BOTH] si la base est déjà
     * en local — puis la clé est supprimée pour ne plus jamais être relue. Idempotent, et à
     * appeler AVANT la lecture de [PREF_LOCAL_MODE_LEVEL].
     */
    fun migrateLegacyOutageSourcePref(context: Context) {
        val appContext = context.applicationContext
        val outagePrefs = appContext
            .getSharedPreferences(OutageLocalConfig.PREFS_NAME, Context.MODE_PRIVATE)
        val legacy = outagePrefs.getString(OutageLocalConfig.LEGACY_KEY_SOURCE, null) ?: return
        outagePrefs.edit().remove(OutageLocalConfig.LEGACY_KEY_SOURCE).apply()
        if (legacy != OutageLocalConfig.LEGACY_SOURCE_LOCAL) return

        // On ne rétrograde jamais un utilisateur qui récupère déjà ses pannes ici, et on ne lui
        // retire pas sa base locale au passage.
        val appPrefs = appContext.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        val current = appPrefs.getInt(PREF_LOCAL_MODE_LEVEL, LOCAL_MODE_SERVER)
        if (levelFetchesOutagesLocally(current)) return
        val target = if (levelBuildsDbLocally(current)) LOCAL_MODE_BOTH else LOCAL_MODE_OUTAGES
        appPrefs.edit().putInt(PREF_LOCAL_MODE_LEVEL, target).apply()
    }

    // --- Mode simplifié : état effectif + application ---
    /**
     * SEULE vérité pour appliquer le mode simplifié : le choix de l'utilisateur ET le kill-switch
     * distant. Tout ce qui change de comportement (démarrage, tiroir, fusion des fiches) doit
     * passer par ici, sinon un kill-switch ne coupe qu'une partie du mode et l'app devient bancale.
     */
    fun simpleModeActive(): Boolean =
        simpleMode.value &&
            RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIMPLE_MODE_ENABLED)

    /**
     * Même réponse que [simpleModeActive], mais lisible avant que [loadSavedFilters] ait tourné :
     * MainActivity choisit sa destination de démarrage avant de charger les préférences.
     */
    fun isSimpleModeActive(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(PREF_SIMPLE_MODE, false) &&
            RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIMPLE_MODE_ENABLED)

    /**
     * Style d'affichage effectif. Le mode simplifié impose le plein écran : les fiches y sont déjà
     * fusionnées, garder en plus le volet fractionné ferait un troisième comportement à maintenir.
     */
    fun effectiveDisplayStyle(): Int =
        if (simpleModeActive()) DISPLAY_STYLE_FULL_SCREEN else displayStyle.intValue

    /** Fold déplié, tablette : la fenêtre est assez grande pour une mise en page à deux volets. */
    fun isLargeScreenDimension(smallestDimensionDp: Int): Boolean =
        smallestDimensionDp >= LARGE_SCREEN_MIN_DIMENSION_DP

    /**
     * Deux volets réellement applicables, à ne PAS confondre avec le réglage : le fractionné suppose
     * de la place. Sur une fenêtre étroite — téléphone, écran de couverture d'un fold replié,
     * multi-fenêtre — deux colonnes à 50 % seraient illisibles, donc on reste en plein écran quoi
     * qu'ait choisi l'utilisateur (le réglage n'est d'ailleurs proposé que sur grand écran).
     *
     * [smallestDimensionDp] est la plus petite dimension de la fenêtre : la rotation ne doit rien
     * changer, seul le pliage ou le redimensionnement compte.
     */
    fun splitDisplayEnabled(style: Int, smallestDimensionDp: Int): Boolean =
        style != DISPLAY_STYLE_FULL_SCREEN && isLargeScreenDimension(smallestDimensionDp)

    /** Applique un choix de mode simplifié : état en mémoire + persistance. */
    fun setSimpleMode(context: Context, enabled: Boolean) {
        val prefs = context.applicationContext
            .getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        val wasSimpleMode = prefs.getBoolean(PREF_SIMPLE_MODE, false)
        simpleMode.value = enabled
        if (enabled) {
            val editor = prefs.edit()
                .putBoolean(PREF_SIMPLE_MODE, true)
                .putInt(PREF_APP_NAV_MODE, APP_NAV_MODE_STANDARD)
            if (!wasSimpleMode) {
                editor.putInt(PREF_PREVIOUS_NAV_MODE, appNavMode.intValue)
            }
            editor.apply()
            appNavMode.intValue = APP_NAV_MODE_STANDARD
        } else {
            val restoredMode = prefs.getInt(PREF_PREVIOUS_NAV_MODE, APP_NAV_MODE_STANDARD)
            appNavMode.intValue = restoredMode
            prefs.edit()
                .putBoolean(PREF_SIMPLE_MODE, false)
                .putInt(PREF_APP_NAV_MODE, restoredMode)
                .apply()
        }
    }

    fun isBottomNavActive(): Boolean = appNavMode.intValue == APP_NAV_MODE_BOTTOM_BAR

    fun isBottomNavActive(prefs: SharedPreferences): Boolean =
        prefs.getInt(PREF_APP_NAV_MODE, APP_NAV_MODE_STANDARD) == APP_NAV_MODE_BOTTOM_BAR

    /**
     * Indique si [tabId] est actuellement affiché comme onglet racine dans la barre de navigation
     * inférieure. Si l'utilisateur l'a retiré de la barre (donc déplacé dans « Plus »), renvoie
     * `false` afin que l'écran affiche son bouton retour et n'ajoute pas de marge pour la barre.
     */
    fun isBottomNavRootTab(tabId: String): Boolean =
        isBottomNavActive() && tabId in bottomNavTabs.value

    fun setAppNavMode(context: Context, mode: Int) {
        appNavMode.intValue = mode
        simpleMode.value = false
        context.applicationContext
            .getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putInt(PREF_APP_NAV_MODE, mode)
            .putInt(PREF_PREVIOUS_NAV_MODE, mode)
            .putBoolean(PREF_SIMPLE_MODE, false)
            .apply()
    }

    fun normalizeBottomNavTabs(tabs: List<String>): List<String> {
        val valid = tabs.filter { it in allAvailableBottomNavTabs }.distinct().take(4)
        return if (valid.isEmpty()) listOf("nearby", "map", "trips", "stats") else valid
    }

    fun setBottomNavTabs(prefs: SharedPreferences, tabs: List<String>) {
        val normalized = normalizeBottomNavTabs(tabs)
        bottomNavTabs.value = normalized
        prefs.edit().putString(PREF_BOTTOM_NAV_TABS, normalized.joinToString(",")).apply()

        // Synchronise automatiquement la page Plus : les menus retirés de la barre y sont ajoutés
        val syncedMoreOrder = normalizeMoreOrder(moreOrder.value)
        moreOrder.value = syncedMoreOrder
        prefs.edit().putString(PREF_MORE_ORDER, syncedMoreOrder.joinToString(",")).apply()
    }

    fun setBottomNavOpacity(prefs: SharedPreferences, opacity: Int) {
        val clamped = opacity.coerceIn(0, 100)
        bottomNavOpacity.intValue = clamped
        prefs.edit().putInt(PREF_BOTTOM_NAV_OPACITY, clamped).apply()
    }

    fun setBottomNavLiquidGlass(prefs: SharedPreferences, enabled: Boolean) {
        bottomNavLiquidGlass.value = enabled
        prefs.edit().putBoolean(PREF_BOTTOM_NAV_LIQUID_GLASS, enabled).apply()
    }

    fun setGlassEffectMode(prefs: SharedPreferences, mode: GlassEffectMode) {
        val blurOn = mode != GlassEffectMode.OFF
        val liquidOn = mode == GlassEffectMode.LIQUID_GLASS
        isBlurEnabled.value = blurOn
        bottomNavLiquidGlass.value = liquidOn
        prefs.edit()
            .putBoolean("is_blur_enabled", blurOn)
            .putBoolean(PREF_BOTTOM_NAV_LIQUID_GLASS, liquidOn)
            .apply()
    }

    fun setNavRailSide(prefs: SharedPreferences, side: Int) {
        val normalized = if (side == NAV_RAIL_SIDE_RIGHT) NAV_RAIL_SIDE_RIGHT else NAV_RAIL_SIDE_LEFT
        navRailSide.intValue = normalized
        prefs.edit().putInt(PREF_NAV_RAIL_SIDE, normalized).apply()
    }

    fun normalizeMoreOrder(order: List<String>): List<String> {
        val currentTabs = bottomNavTabs.value
        val allowedElements = allAvailableMoreElements.filter { it == "logo" || it !in currentTabs }
        val filtered = order.filter { it in allowedElements }.distinct().toMutableList()

        allowedElements.forEach { item ->
            if (!filtered.contains(item)) {
                val targetIndex = allowedElements.indexOf(item)
                val insertIndex = filtered.indexOfFirst {
                    allowedElements.indexOf(it) > targetIndex
                }
                if (insertIndex >= 0) {
                    filtered.add(insertIndex, item)
                } else {
                    val aboutIndexPos = filtered.indexOf("about")
                    if (aboutIndexPos >= 0) filtered.add(aboutIndexPos, item) else filtered.add(item)
                }
            }
        }
        return filtered
    }

    fun setMoreOrder(prefs: SharedPreferences, order: List<String>) {
        val normalized = normalizeMoreOrder(order)
        moreOrder.value = normalized
        prefs.edit().putString(PREF_MORE_ORDER, normalized.joinToString(",")).apply()
    }

    fun setMoreShowLogo(prefs: SharedPreferences, enabled: Boolean) {
        moreShowLogo.value = enabled
        prefs.edit().putBoolean(PREF_MORE_SHOW_LOGO, enabled).apply()
    }

    fun setMoreShowAbout(prefs: SharedPreferences, enabled: Boolean) {
        moreShowAbout.value = enabled
        prefs.edit().putBoolean(PREF_MORE_SHOW_ABOUT, enabled).apply()
    }

    fun setMoreShowHelp(prefs: SharedPreferences, enabled: Boolean) {
        moreShowHelp.value = enabled
        prefs.edit().putBoolean(PREF_MORE_SHOW_HELP, enabled).apply()
    }

    fun setMoreShowCompass(prefs: SharedPreferences, enabled: Boolean) {
        moreShowCompass.value = enabled
        prefs.edit().putBoolean(PREF_MORE_SHOW_COMPASS, enabled).apply()
    }

    fun setMoreShowNearby(prefs: SharedPreferences, enabled: Boolean) {
        moreShowNearby.value = enabled
        prefs.edit().putBoolean(PREF_MORE_SHOW_NEARBY, enabled).apply()
    }

    fun setMoreShowMap(prefs: SharedPreferences, enabled: Boolean) {
        moreShowMap.value = enabled
        prefs.edit().putBoolean(PREF_MORE_SHOW_MAP, enabled).apply()
    }

    fun setMoreShowTrips(prefs: SharedPreferences, enabled: Boolean) {
        moreShowTrips.value = enabled
        prefs.edit().putBoolean(PREF_MORE_SHOW_TRIPS, enabled).apply()
    }

    fun setMoreShowFhMap(prefs: SharedPreferences, enabled: Boolean) {
        moreShowFhMap.value = enabled
        prefs.edit().putBoolean(PREF_MORE_SHOW_FH_MAP, enabled).apply()
    }

    fun setMoreShowSpeedtests(prefs: SharedPreferences, enabled: Boolean) {
        moreShowSpeedtests.value = enabled
        prefs.edit().putBoolean(PREF_MORE_SHOW_SPEEDTESTS, enabled).apply()
    }

    fun setMoreShowStats(prefs: SharedPreferences, enabled: Boolean) {
        moreShowStats.value = enabled
        prefs.edit().putBoolean(PREF_MORE_SHOW_STATS, enabled).apply()
    }

    fun setMoreLongPressReorder(prefs: SharedPreferences, enabled: Boolean) {
        moreLongPressReorder.value = enabled
        prefs.edit().putBoolean(PREF_MORE_LONG_PRESS_REORDER, enabled).apply()
    }

    /** Route d'accueil : en mode barre inférieure, la page d'accueil par défaut est la liste des émetteurs à proximité (ou la carte si la localisation est indisponible). */
    fun homeRoute(context: Context? = null): String = when {
        isBottomNavActive() -> {
            val isLocationReady = context == null || locationReadiness(context) == LocationReadiness.Ready
            if (isLocationReady) "emitters" else "map"
        }
        simpleModeActive() -> "map"
        else -> "home"
    }

    /** Nouvel ordre des éléments de l'accueil (réglages ou appui long sur la page). */
    fun setPagesOrder(prefs: SharedPreferences, order: List<String>) {
        val normalized = HomePrefs.normalizeOrder(order)
        pagesOrder.value = normalized
        prefs.edit().putString(HomePrefs.PAGES_ORDER, normalized.joinToString(",")).apply()
    }

    fun setHomeLongPressReorder(prefs: SharedPreferences, enabled: Boolean) {
        homeLongPressReorder.value = enabled
        prefs.edit().putBoolean(PREF_HOME_LONG_PRESS_REORDER, enabled).apply()
    }

    fun setSimpleDrawerOrder(prefs: SharedPreferences, order: List<String>) {
        val normalized = SimpleDrawerPrefs.normalizeOrder(order)
        simpleDrawerOrder.value = normalized
        prefs.edit().putString(SimpleDrawerPrefs.DRAWER_ORDER, normalized.joinToString(",")).apply()
    }

    fun setSimpleDrawerLongPressReorder(prefs: SharedPreferences, enabled: Boolean) {
        simpleDrawerLongPressReorder.value = enabled
        prefs.edit().putBoolean(PREF_SIMPLE_DRAWER_LONG_PRESS_REORDER, enabled).apply()
    }

    fun simpleDrawerElementEnabled(id: String): Boolean = when (id) {
        "emitters" -> simpleDrawerShowEmitters.value
        "map" -> simpleDrawerShowMap.value
        "trips" -> simpleDrawerShowTrips.value
        "stats" -> simpleDrawerShowStats.value
        "changes_map" -> simpleDrawerShowChangesMap.value
        "fh_map" -> simpleDrawerShowFhMap.value
        "notifications" -> simpleDrawerShowNotifications.value
        "help" -> simpleDrawerShowHelp.value
        "quit" -> simpleDrawerShowQuit.value
        else -> true
    }

    fun setSimpleDrawerElementEnabled(prefs: SharedPreferences, id: String, enabled: Boolean) {
        when (id) {
            "emitters" -> simpleDrawerShowEmitters.value = enabled
            "map" -> simpleDrawerShowMap.value = enabled
            "trips" -> simpleDrawerShowTrips.value = enabled
            "stats" -> simpleDrawerShowStats.value = enabled
            "changes_map" -> simpleDrawerShowChangesMap.value = enabled
            "fh_map" -> simpleDrawerShowFhMap.value = enabled
            "notifications" -> simpleDrawerShowNotifications.value = enabled
            "help" -> simpleDrawerShowHelp.value = enabled
            "quit" -> simpleDrawerShowQuit.value = enabled
        }
        val editor = prefs.edit()
        SimpleDrawerPrefs.setElementEnabled(editor, id, enabled)
        editor.apply()
    }

    fun setHomeShowQuitButton(prefs: SharedPreferences, enabled: Boolean) {
        homeShowQuitButton.value = enabled
        HomePrefs.showQuitButton.write(prefs.edit(), enabled).apply()
    }

    /** Nouveau coin du bouton « Aides » (réglages ou glissé sur la page). */
    fun setHomeHelpPosition(prefs: SharedPreferences, position: String) {
        homeHelpPosition.value = position
        prefs.edit().putString(PREF_HOME_HELP_POSITION, position).apply()
    }

    fun setHomeSpeedtestPosition(prefs: SharedPreferences, position: String) {
        homeSpeedtestPosition.value = position
        prefs.edit().putString(PREF_HOME_SPEEDTEST_POSITION, position).apply()
    }

    fun setHomeUploadQueuePosition(prefs: SharedPreferences, position: String) {
        homeUploadQueuePosition.value = position
        prefs.edit().putString(PREF_HOME_UPLOAD_QUEUE_POSITION, position).apply()
    }

    fun setLogoMaterialWaves(prefs: SharedPreferences, enabled: Boolean) {
        isLogoMaterialWavesEnabled.value = enabled
        prefs.edit().putBoolean(PREF_LOGO_MATERIAL_WAVES, enabled).apply()
    }

    /**
     * Synchronise le choix Clair / Sombre / Auto avec le système (Android 12+) afin que le
     * splash screen système du prochain lancement utilise la bonne variante values / values-night.
     */
    fun syncSystemNightMode(context: Context, prefs: SharedPreferences, mode: Int = themeMode.intValue) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val targetNightMode = when (mode) {
            1 -> android.app.UiModeManager.MODE_NIGHT_NO
            2 -> android.app.UiModeManager.MODE_NIGHT_YES
            else -> android.app.UiModeManager.MODE_NIGHT_AUTO
        }
        val lastSynced = prefs.getInt(PREF_LAST_SYNCED_SYSTEM_NIGHT_MODE, Int.MIN_VALUE)
        if (lastSynced == targetNightMode) return
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? android.app.UiModeManager
            ?: return
        runCatching {
            uiModeManager.setApplicationNightMode(targetNightMode)
            prefs.edit().putInt(PREF_LAST_SYNCED_SYSTEM_NIGHT_MODE, targetNightMode).apply()
        }
    }

    // --- FONCTION POUR CHARGER LA MÉMOIRE AU DÉMARRAGE ---
    fun loadSavedFilters(prefs: android.content.SharedPreferences) {

        // Interrupteur maître des notifications (indépendant du suivi live).
        enableAppNotifications.value = AppNotifications.enabled(prefs)

        //Notification de téléchargement
        enableUpdateNotifications.value = prefs.getBoolean("enable_update_notifications", true)
        colorPalette.value = prefs.getString(PREF_COLOR_PALETTE, DEFAULT_COLOR_PALETTE) ?: DEFAULT_COLOR_PALETTE
        appLogoDrawingChoice.value = AppLogoDrawingResources.normalize(
            prefs.getString(AppLogoDrawingResources.PREF_KEY, AppLogoDrawingResources.AUTO)
        )
        isLogoMaterialWavesEnabled.value = prefs.getBoolean(PREF_LOGO_MATERIAL_WAVES, true)
        //Statut
        shareSiteStatus.value = prefs.getBoolean("share_site_status", true)
        shareSiteSpeedtest.value = prefs.getBoolean("share_site_speedtest", true) // 🚨 NEW

        // Suivi live (clé historique conservée)
        enableLiveTracking.value = prefs.getBoolean(PREF_ENABLE_LIVE_TRACKING, false)

        // Mode faible consommation (0 Normal / 1 Éco / 2 Éco+)
        lowPowerLevel.intValue = prefs.getInt(PREF_LOW_POWER_LEVEL, 0)
        lowPowerFollowSystem.value =
            prefs.getBoolean(PREF_LOW_POWER_FOLLOW_SYSTEM, DEFAULT_LOW_POWER_FOLLOW_SYSTEM)

        // Mode « traitement local » (crans LOCAL_MODE_*, échelle migrée au démarrage du process).
        outageSourceMode.value = OutageSourceMode.fromKey(
            prefs.getString(PREF_OUTAGE_SOURCE_MODE, OutageSourceMode.OPERATORS.key)
        )
        localModeLevel.intValue = prefs.getInt(PREF_LOCAL_MODE_LEVEL, LOCAL_MODE_SERVER)
            .coerceIn(LOCAL_MODE_SERVER, LOCAL_MODE_MAX)

        // Mode simplifié (carte au lancement, tiroir latéral, fiches fusionnées).
        simpleMode.value = prefs.getBoolean(PREF_SIMPLE_MODE, false)

        // Mode de navigation global de l'app (accueil standard ou barre inférieure).
        appNavMode.intValue = prefs.getInt(PREF_APP_NAV_MODE, APP_NAV_MODE_STANDARD)

        // Onglets personnalisés de la barre inférieure
        val savedNavTabs = prefs.getString(PREF_BOTTOM_NAV_TABS, DEFAULT_BOTTOM_NAV_TABS) ?: DEFAULT_BOTTOM_NAV_TABS
        bottomNavTabs.value = normalizeBottomNavTabs(savedNavTabs.split(",").filter { it.isNotBlank() })
        bottomNavOpacity.intValue = prefs.getInt(PREF_BOTTOM_NAV_OPACITY, DEFAULT_BOTTOM_NAV_OPACITY).coerceIn(0, 100)
        bottomNavLiquidGlass.value = prefs.getBoolean(PREF_BOTTOM_NAV_LIQUID_GLASS, DEFAULT_BOTTOM_NAV_LIQUID_GLASS)
        navRailSide.intValue = if (prefs.getInt(PREF_NAV_RAIL_SIDE, DEFAULT_NAV_RAIL_SIDE) == NAV_RAIL_SIDE_RIGHT) {
            NAV_RAIL_SIDE_RIGHT
        } else {
            NAV_RAIL_SIDE_LEFT
        }

        // Menu « Plus » pour le mode barre inférieure
        val rawSavedMoreOrder = prefs.getString(PREF_MORE_ORDER, null)
        val savedMoreOrder = if (
            rawSavedMoreOrder == null ||
            rawSavedMoreOrder == "nearby,map,trips,compass,stats,settings,about,help,logo" ||
            rawSavedMoreOrder == "compass,settings,about,help,logo"
        ) {
            DEFAULT_MORE_ORDER
        } else {
            rawSavedMoreOrder
        }
        moreOrder.value = normalizeMoreOrder(savedMoreOrder.split(",").filter { it.isNotBlank() })
        moreShowLogo.value = prefs.getBoolean(PREF_MORE_SHOW_LOGO, true)
        moreShowAbout.value = prefs.getBoolean(PREF_MORE_SHOW_ABOUT, true)
        moreShowHelp.value = prefs.getBoolean(PREF_MORE_SHOW_HELP, true)
        moreShowCompass.value = prefs.getBoolean(PREF_MORE_SHOW_COMPASS, true)
        moreShowNearby.value = prefs.getBoolean(PREF_MORE_SHOW_NEARBY, true)
        moreShowMap.value = prefs.getBoolean(PREF_MORE_SHOW_MAP, true)
        moreShowTrips.value = prefs.getBoolean(PREF_MORE_SHOW_TRIPS, true)
        moreShowFhMap.value = prefs.getBoolean(PREF_MORE_SHOW_FH_MAP, true)
        moreShowSpeedtests.value = prefs.getBoolean(PREF_MORE_SHOW_SPEEDTESTS, true)
        moreShowStats.value = prefs.getBoolean(PREF_MORE_SHOW_STATS, true)
        moreLongPressReorder.value = prefs.getBoolean(PREF_MORE_LONG_PRESS_REORDER, true)

        // Style d'affichage : on ne relit QUE le choix explicite. Sans choix, on reste sur AUTO, et
        // c'est [splitDisplayEnabled] qui tranche à l'affichage — fractionné dès que la fenêtre est
        // assez grande (fold déplié, tablette), plein écran sinon. Cette valeur n'est donc plus liée
        // à un modèle d'appareil, et elle suit le pliage sans redémarrage.
        displayStyle.intValue = prefs.getInt(PREF_DISPLAY_STYLE, DISPLAY_STYLE_AUTO)

        // --- CHARGEMENT DES UNITÉS ---
        distanceUnit.intValue = prefs.getInt("distance_unit", 0)
        speedUnit.intValue = prefs.getInt("speed_unit", 0)

        loadMapDisplayPreferences(prefs)
        statsDisplayMode.value = StatsPreferences.displayMode(prefs)

        showNearbyPage.value = HomePrefs.showNearbyPage.read(prefs)
        showMapPage.value = HomePrefs.showMapPage.read(prefs)
        showCompassPage.value = HomePrefs.showCompassPage.read(prefs)
        showStatsPage.value = HomePrefs.showStatsPage.read(prefs)

        // Accueil : ordre des éléments et déplacement par appui long sur la page.
        pagesOrder.value = HomePrefs.normalizedPageOrder(prefs)
        homeLongPressReorder.value = prefs.getBoolean(PREF_HOME_LONG_PRESS_REORDER, true)
        homeHelpPosition.value = prefs.getString(PREF_HOME_HELP_POSITION, DEFAULT_HOME_HELP_POSITION)
            ?: DEFAULT_HOME_HELP_POSITION
        homeSpeedtestPosition.value = prefs.getString(PREF_HOME_SPEEDTEST_POSITION, DEFAULT_HOME_SPEEDTEST_POSITION)
            ?: DEFAULT_HOME_SPEEDTEST_POSITION
        homeUploadQueuePosition.value = prefs.getString(PREF_HOME_UPLOAD_QUEUE_POSITION, DEFAULT_HOME_UPLOAD_QUEUE_POSITION)
            ?: DEFAULT_HOME_UPLOAD_QUEUE_POSITION

        homeShowQuitButton.value = HomePrefs.showQuitButton.read(prefs)

        // Volet latéral du mode simplifié : ordre des boutons et déplacement par appui long.
        simpleDrawerOrder.value = SimpleDrawerPrefs.normalizedDrawerOrder(prefs)
        simpleDrawerLongPressReorder.value = prefs.getBoolean(PREF_SIMPLE_DRAWER_LONG_PRESS_REORDER, true)
        simpleDrawerShowEmitters.value = SimpleDrawerPrefs.showEmitters.read(prefs)
        simpleDrawerShowMap.value = SimpleDrawerPrefs.showMap.read(prefs)
        simpleDrawerShowTrips.value = SimpleDrawerPrefs.showTrips.read(prefs)
        simpleDrawerShowStats.value = SimpleDrawerPrefs.showStats.read(prefs)
        simpleDrawerShowChangesMap.value = SimpleDrawerPrefs.showChangesMap.read(prefs)
        simpleDrawerShowFhMap.value = SimpleDrawerPrefs.showFhMap.read(prefs)
        simpleDrawerShowNotifications.value = SimpleDrawerPrefs.showNotifications.read(prefs)
        simpleDrawerShowHelp.value = SimpleDrawerPrefs.showHelp.read(prefs)
        simpleDrawerShowQuit.value = SimpleDrawerPrefs.showQuit.read(prefs)

        // Barre latérale de défilement, activable page par page.
        PageScrollPrefs.load(prefs)

        // Relais de découverte de « Personnalisation des pages » (bulles + rappel de bas de page).
        PageCustomizationPrefs.load(prefs)

        siteShowTechno2G.value = prefs.getBoolean("site_show_techno_2g", true)
        siteShowTechno3G.value = prefs.getBoolean("site_show_techno_3g", true)
        siteShowTechno4G.value = prefs.getBoolean("site_show_techno_4g", true)
        siteShowTechno5G.value = prefs.getBoolean("site_show_techno_5g", true)
        siteShowTechnoFH.value = prefs.getBoolean("site_show_techno_fh", true)

        siteF2G_900.value = prefs.getBoolean("site_f2g_900", true)
        siteF2G_1800.value = prefs.getBoolean("site_f2g_1800", true)
        siteF3G_900.value = prefs.getBoolean("site_f3g_900", true)
        siteF3G_1900.value = prefs.getBoolean("site_f3g_1900", true)
        siteF3G_2100.value = prefs.getBoolean("site_f3g_2100", true)
        siteF4G_600.value = prefs.getBoolean("site_f4g_600", true)
        siteF4G_700.value = prefs.getBoolean("site_f4g_700", true)
        siteF4G_800.value = prefs.getBoolean("site_f4g_800", true)
        siteF4G_900.value = prefs.getBoolean("site_f4g_900", true)
        siteF4G_1800.value = prefs.getBoolean("site_f4g_1800", true)
        siteF4G_2100.value = prefs.getBoolean("site_f4g_2100", true)
        siteF4G_2300.value = prefs.getBoolean("site_f4g_2300", true)
        siteF4G_2600.value = prefs.getBoolean("site_f4g_2600", true)
        siteF4G_3500.value = prefs.getBoolean("site_f4g_3500", true)
        siteF5G_600.value = prefs.getBoolean("site_f5g_600", true)
        siteF5G_700.value = prefs.getBoolean("site_f5g_700", true)
        siteF5G_850.value = prefs.getBoolean("site_f5g_850", true)
        siteF5G_1400.value = prefs.getBoolean("site_f5g_1400", true)
        siteF5G_1900.value = prefs.getBoolean("site_f5g_1900", true)
        siteF5G_2000.value = prefs.getBoolean("site_f5g_2000", true)
        siteF5G_2100.value = prefs.getBoolean("site_f5g_2100", true)
        siteF5G_2600.value = prefs.getBoolean("site_f5g_2600", true)
        siteF5G_3500.value = prefs.getBoolean("site_f5g_3500", true)
        siteF5G_3800.value = prefs.getBoolean("site_f5g_3800", true)
        siteF5G_4200.value = prefs.getBoolean("site_f5g_4200", true)
        siteF5G_26000.value = prefs.getBoolean("site_f5g_26000", true)

        //AFFICHAGE DES FREQUENCES EN GRILLE
        siteFreqGridDisplay.value = prefs.getBoolean("site_freq_grid_display", true)

        // --- CHARGEMENT LARGEUR DE BANDE (clés historiques « site_show_spectrum* ») ---
        siteShowBandwidth.value = prefs.getBoolean("site_show_spectrum", true)
        siteShowBandwidthPerRange.value = prefs.getBoolean("site_show_spectrum_band", true)
        siteShowBandwidthTotal.value = prefs.getBoolean("site_show_spectrum_total", true)

        // --- CHARGEMENT SPECTRE (plages de fréquences) ---
        siteShowSpectrumRanges.value = prefs.getBoolean("site_show_spectrum_ranges", true)

        // AFFICHAGE DU STATUT
        siteShowStatus.value = prefs.getBoolean("site_show_status", true)
        siteShowPhotos.value = prefs.getBoolean("page_site_photos", true)

        // --- AFFICHAGE DES SPEEDTESTS
        siteShowSpeedtest.value = prefs.getBoolean("site_show_speedtest", true)

        // --- AFFICHAGE DES PHOTOS & SCHÉMAS ---
        siteShowCellularFrPhotos.value = prefs.getBoolean("site_show_cellularfr_photos", true)
        siteShowSignalQuestPhotos.value = prefs.getBoolean("site_show_signalquest_photos", true)
        siteShowSchemes.value = prefs.getBoolean("site_show_schemes", true)
        siteShowPhotoExif.value = prefs.getBoolean("site_show_photo_exif", true)
        photoCarouselInfiniteLoop.value = prefs.getBoolean(PREF_PHOTO_CAROUSEL_INFINITE_LOOP, true)

        // --- CHARGEMENT DE L'ORDRE DES TECHNOLOGIES ET FRÉQUENCES ---
        val globalOrderStr = prefs.getString(ScreenPageTarget.GLOBAL.prefKey, TechFrequencyOrder.DESCENDING.id)
        globalTechOrder.value = TechFrequencyOrder.fromId(globalOrderStr)

        ScreenPageTarget.entries.filter { it != ScreenPageTarget.GLOBAL }.forEach { target ->
            val pageVal = prefs.getString(target.prefKey, "global") ?: "global"
            pageOrders[target]?.value = pageVal
        }

        val resolvedDetailOrder = resolveOrderForScreen(ScreenPageTarget.SITE_DETAIL)
        val defaultTechnoOrder = TechFrequencyOrderHelper.technologiesOrder(resolvedDetailOrder).joinToString(",")
        val tOrder = prefs.getString("site_techno_order", defaultTechnoOrder)
        siteTechnoOrder.value = tOrder?.split(",") ?: TechFrequencyOrderHelper.technologiesOrder(resolvedDetailOrder)

        val f5gDefaultOrder = TechFrequencyOrderHelper.frequenciesOrder5G(resolvedDetailOrder)
        val f5gOrder = prefs.getString("site_freq_5g_order", f5gDefaultOrder.joinToString(","))
        siteFreqOrder5G.value = normalizeSavedOrder(f5gOrder?.split(",") ?: f5gDefaultOrder, f5gDefaultOrder)

        val f4gDefaultOrder = TechFrequencyOrderHelper.frequenciesOrder4G(resolvedDetailOrder)
        val f4gOrder = prefs.getString("site_freq_4g_order", f4gDefaultOrder.joinToString(","))
        siteFreqOrder4G.value = normalizeSavedOrder(f4gOrder?.split(",") ?: f4gDefaultOrder, f4gDefaultOrder)

        val f3gDefaultOrder = TechFrequencyOrderHelper.frequenciesOrder3G(resolvedDetailOrder)
        val f3gOrder = prefs.getString("site_freq_3g_order", f3gDefaultOrder.joinToString(","))
        siteFreqOrder3G.value = normalizeSavedOrder(f3gOrder?.split(",") ?: f3gDefaultOrder, f3gDefaultOrder)

        val f2gDefaultOrder = TechFrequencyOrderHelper.frequenciesOrder2G(resolvedDetailOrder)
        val f2gOrder = prefs.getString("site_freq_2g_order", f2gDefaultOrder.joinToString(","))
        siteFreqOrder2G.value = normalizeSavedOrder(f2gOrder?.split(",") ?: f2gDefaultOrder, f2gDefaultOrder)

        // --- CHARGEMENT PARTAGE DE LA CARTE ---
        shareMapAzimuths.value = prefs.getBoolean("share_map_azimuths", true)
        shareMapSpeedometer.value = prefs.getBoolean("share_map_speedometer", false)
        shareMapScale.value = prefs.getBoolean("share_map_scale", true)
        shareMapAttribution.value = prefs.getBoolean("share_map_attribution", true)
        shareMapConfidential.value = prefs.getBoolean("share_map_confidential", false)
    }

    // --- TAILLE DE L'INTERFACE ---
    /**
     * Convertit l'ancien reglage menuSize (petit/normal/large) en pourcentage de taille d'UI.
     * L'ancien "normal" (x0.925) devient la reference 100% : petit = 0.85/0.925 ~= 92, large = 1.0/0.925 ~= 108.
     */
    fun menuSizeLegacyToPercent(menuSize: String?): Int = when (menuSize) {
        "petit" -> 92
        "large" -> 108
        else -> 100
    }

    /** Lit le pourcentage de taille d'UI, avec migration transparente depuis l'ancien menuSize. */
    fun readUiScalePercent(prefs: SharedPreferences): Int {
        if (prefs.contains(PREF_UI_SCALE_PERCENT)) {
            return prefs.getInt(PREF_UI_SCALE_PERCENT, 100)
        }
        return menuSizeLegacyToPercent(prefs.getString(PREF_LEGACY_MENU_SIZE, null))
    }

    // --- MISE À JOUR BASE DE DONNÉES ---
    var isDbUpdateAvailable = mutableStateOf(false)

    fun setSelectedOperatorKeys(keys: Set<String>): Set<String> {
        val normalizedKeys = keys
            .mapNotNull { OperatorColors.specForKey(it)?.key }
            .toSet()

        selectedOperatorKeys.value = normalizedKeys
        showOrange.value = OperatorColors.ORANGE_KEY in normalizedKeys
        showSfr.value = OperatorColors.SFR_KEY in normalizedKeys
        showBouygues.value = OperatorColors.BOUYGUES_KEY in normalizedKeys
        showFree.value = OperatorColors.FREE_KEY in normalizedKeys

        return normalizedKeys
    }

    private const val PREF_CANADA_OPERATORS_INITIALIZED = "canada_operators_initialized_v1"

    fun saveSelectedOperatorKeys(prefs: SharedPreferences, keys: Set<String>) {
        val normalizedKeys = setSelectedOperatorKeys(keys)

        prefs.edit()
            .putStringSet(PREF_SELECTED_OPERATORS, normalizedKeys)
            .putBoolean(PREF_CANADA_OPERATORS_INITIALIZED, true)
            .putBoolean("show_orange", showOrange.value)
            .putBoolean("show_sfr", showSfr.value)
            .putBoolean("show_bouygues", showBouygues.value)
            .putBoolean("show_free", showFree.value)
            .apply()
        if (fr.geotower.services.CarSessionStatus.isActive.value) {
            fr.geotower.services.CarPhoneSyncBridge.sendCommand(fr.geotower.services.CarCommand.RefreshMapConfig)
        }
    }

    fun saveSelectedSignalQuestCoverageOperatorKeys(prefs: SharedPreferences, keys: Set<String>) {
        val normalizedKeys = normalizeSignalQuestCoverageOperatorKeys(keys)
        selectedSignalQuestCoverageOperatorKeys.value = normalizedKeys
        prefs.edit()
            .putStringSet(PREF_SIGNALQUEST_COVERAGE_OPERATOR_KEYS, normalizedKeys)
            .apply()
    }

    fun radioMapCategoryMask(): Int {
        var mask = 0
        if (showRadioTv.value) mask = mask or RadioMapCategoryMasks.TV
        if (showRadioBroadcast.value) mask = mask or RadioMapCategoryMasks.RADIO
        if (showRadioPrivateMobile.value) mask = mask or RadioMapCategoryMasks.PRIVATE_MOBILE
        if (showTechnoFH.value) mask = mask or RadioMapCategoryMasks.FH
        if (showRadioOther.value) mask = mask or RadioMapCategoryMasks.OTHER
        return mask
    }

    fun updateShowRadioSitesFromCategoryFilters() {
        showRadioSites.value = radioMapCategoryMask() != 0
    }

    private fun loadSelectedOperatorKeys(prefs: android.content.SharedPreferences): Set<String> {
        val canadaKeys = OperatorColors.canada.map { it.key }.toSet()
        if (prefs.contains(PREF_SELECTED_OPERATORS)) {
            val stored = prefs.getStringSet(PREF_SELECTED_OPERATORS, emptySet())
                .orEmpty()
                .mapNotNull { OperatorColors.specForKey(it)?.key }
                .toSet()
            if (!prefs.getBoolean(PREF_CANADA_OPERATORS_INITIALIZED, false)) {
                val migrated = if (stored.none { it in canadaKeys }) stored + canadaKeys else stored
                prefs.edit()
                    .putStringSet(PREF_SELECTED_OPERATORS, migrated)
                    .putBoolean(PREF_CANADA_OPERATORS_INITIALIZED, true)
                    .apply()
                return migrated
            }
            return stored
        }

        return buildSet {
            if (showOrange.value) add(OperatorColors.ORANGE_KEY)
            if (showSfr.value) add(OperatorColors.SFR_KEY)
            if (showBouygues.value) add(OperatorColors.BOUYGUES_KEY)
            if (showFree.value) add(OperatorColors.FREE_KEY)
            addAll(OperatorColors.overseas.map { it.key })
            addAll(canadaKeys)
        }
    }

    private fun loadSignalQuestCoverageOperatorKeys(prefs: android.content.SharedPreferences): Set<String> {
        if (!prefs.contains(PREF_SIGNALQUEST_COVERAGE_OPERATOR_KEYS)) {
            return defaultSignalQuestCoverageOperatorKeys
        }
        return normalizeSignalQuestCoverageOperatorKeys(
            prefs.getStringSet(PREF_SIGNALQUEST_COVERAGE_OPERATOR_KEYS, defaultSignalQuestCoverageOperatorKeys)
                .orEmpty()
        )
    }

    private fun normalizeSignalQuestCoverageOperatorKeys(keys: Set<String>): Set<String> {
        val valid = keys
            .mapNotNull { OperatorColors.specForKey(it)?.key }
            .filter { it in signalQuestCoverageOperatorKeys }
        // Un seul opérateur à la fois : on garde une clé unique (ordre déterministe si legacy multi).
        val chosen = OperatorColors.orderedKeys.firstOrNull { it in valid } ?: valid.firstOrNull()
        return chosen?.let { setOf(it) } ?: emptySet()
    }

    private fun normalizeSavedOrder(savedOrder: List<String>, defaultOrder: List<String>): List<String> {
        val known = defaultOrder.toSet()
        val normalized = savedOrder
            .map { it.trim() }
            .filter { it in known }
            .distinct()
            .toMutableList()

        val is5GOrder = known == setOf("26000", "4200", "3500", "2100", "1400", "700")
        if (is5GOrder && normalized in legacy5GFrequencyOrders) {
            return defaultOrder
        }

        defaultOrder.forEach { item ->
            if (!normalized.contains(item)) normalized.add(item)
        }

        return normalized
    }

    private val legacy5GFrequencyOrders = setOf(
        listOf("4200", "3500", "2100", "1400", "700", "26000"),
        listOf("3500", "2100", "1400", "700", "26000"),
        listOf("3500", "2100", "700")
    )

}
