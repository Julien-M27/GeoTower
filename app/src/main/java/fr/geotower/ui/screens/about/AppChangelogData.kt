package fr.geotower.ui.screens.about

import fr.geotower.R

enum class MilestoneBadge {
    NONE,
    CURRENT,
    PLAY_STORE,
    MAJOR,
    FOUNDATION
}

data class ChangelogMilestone(
    val versionName: String,
    val releaseDate: String,
    val isMajor: Boolean = false,
    val isCurrent: Boolean = false,
    val badge: MilestoneBadge = MilestoneBadge.NONE,
    val summary: String,
    val itemResIds: List<Int> = emptyList(),
    val directItems: List<String> = emptyList()
)

/**
 * Catalogue chronologique complet de l'évolution de GeoTower depuis ses débuts.
 */
object AppChangelogRepository {
    val milestones: List<ChangelogMilestone> by lazy {
        listOf(
        ChangelogMilestone(
            versionName = "2.2.20",
            releaseDate = "2027-01-02",
            isCurrent = true,
            badge = MilestoneBadge.CURRENT,
            summary = "Profil altimétrique FH plus fluide (préchargement des sites distants, affichage deux panneaux sur grand écran, obstacles activés par défaut), recherche par ID de support améliorée, liens externes adaptés aux sites non mobiles et rendu verre dépoli affiné",
            itemResIds = listOf(
                R.string.appstrings_release_v2220_fh_profile_refinements,
                R.string.appstrings_release_v2220_search_links_and_glass
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.19",
            releaseDate = "2027-01-02",
            summary = "Profil altimétrique FH dédié (sélection sur rose d'azimuts, hauteurs des paraboles, dégagement de la liaison), boutons séparés standard/FH et contraste satellite amélioré pour les clusters radio",
            itemResIds = listOf(
                R.string.appstrings_release_v2219_fh_elevation_profile,
                R.string.appstrings_release_v2219_radio_cluster_contrast
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.18",
            releaseDate = "2027-01-02",
            summary = "Filtre FH unifié, requête radio allégée, rendu mini-carte/MapLibre plus propre sans doublons d'azimuts FH ni superposition des marqueurs non mobiles",
            itemResIds = listOf(
                R.string.appstrings_release_v2218_fh_filters_and_perf,
                R.string.appstrings_release_v2218_minimap_and_maplibre
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.17",
            releaseDate = "2027-01-02",
            summary = "Personnalisation indépendante des fiches sites non mobiles et opérateurs sur les supports, GPS adaptatif en mode éco, rechargement Garmin et améliorations carte/Android Auto",
            itemResIds = listOf(
                R.string.appstrings_release_v2217_customization_non_mobile,
                R.string.appstrings_release_v2217_eco_gps_garmin_and_map
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.16",
            releaseDate = "2027-01-02",
            summary = "Rendu 3D des supports radio et faisceaux hertziens (FH) améliorés dans MapLibre, chargement atomique des fiches sites sans flash et suivi simultané des téléchargements multi-pays",
            itemResIds = listOf(
                R.string.appstrings_release_v2216_maplibre_3d_radio_and_fh,
                R.string.appstrings_release_v2216_detail_and_multicountry_sync
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.15",
            releaseDate = "2027-01-02",
            summary = "Base unifiée v11 (mobile + réseaux non mobiles), logos SNCF Réseau et EDF, masquage des sites non mobiles, profil d'élévation FH et politique serveur distante",
            itemResIds = listOf(
                R.string.appstrings_release_v2215_unified_db_and_non_mobile,
                R.string.appstrings_release_v2215_logos_fh_and_server_policy
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.14",
            releaseDate = "2027-01-01",
            summary = "Marqueurs et azimuts radio (FM, DAB+, TV, PMR) dans MapLibre, sauvegardes enrichies avec vignettes des photos favorites/signalées, affichage du serveur des bases de données et correctifs de stabilité",
            itemResIds = listOf(
                R.string.appstrings_release_v2214_maplibre_radio_and_backups,
                R.string.appstrings_release_v2214_db_server_and_stability
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.13",
            releaseDate = "2026-12-30",
            summary = "Fiabilité des téléchargements : suivi indépendant de l'ancienneté du manifeste par serveur lors des bascules",
            itemResIds = listOf(
                R.string.appstrings_release_v2213_manifest_per_server
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.12",
            releaseDate = "2026-12-29",
            summary = "Téléchargements et bases de données optimisés (mode auto temporaire au premier démarrage, schémas mis à jour), réponses vocales localisées, synchronisation Wear OS améliorée et réglages affinés",
            itemResIds = listOf(
                R.string.appstrings_release_v2212_db_and_onboarding,
                R.string.appstrings_release_v2212_voice_watch_and_ui
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.11",
            releaseDate = "2026-12-28",
            summary = "Renforcement de la sécurité (signatures, permissions, journaux), thème sombre noir pur unifié et nettoyage de l'écran de démarrage et des dépendances",
            itemResIds = listOf(
                R.string.appstrings_release_v2211_security_hardening,
                R.string.appstrings_release_v2211_dark_theme_and_cleanup
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.10",
            releaseDate = "2026-12-27",
            summary = "Optimisation majeure de la taille et des performances (images WebP, ProfileInstaller, stabilité Compose), recherche par province/territoire au Canada et boucle infinie du carrousel photo",
            itemResIds = listOf(
                R.string.appstrings_release_v2210_size_and_perf,
                R.string.appstrings_release_v2210_canada_carousel_ui
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.9",
            releaseDate = "2026-12-26",
            summary = "Boussole AR (filtrage des marqueurs masqués en arrière-plan), rendu OLED/Liquid Glass plus profond et correctifs sur l'écran de diagnostic",
            itemResIds = listOf(R.string.appstrings_release_v229_ar_oled_and_diag)
        ),
        ChangelogMilestone(
            versionName = "2.2.8",
            releaseDate = "2026-12-26",
            summary = "Simplification et fluidité des effets d'estompage et de verre dans la navigation, et ajustement des couleurs du logo au démarrage",
            itemResIds = listOf(R.string.appstrings_release_v228_glass_and_splash_polish)
        ),
        ChangelogMilestone(
            versionName = "2.2.7",
            releaseDate = "2026-12-26",
            summary = "Effet de verre et de flou unifié (Désactivé, Dépoli, Liquid Glass) dans toute l'interface, option pour masquer l'écran de démarrage et améliorations visuelles",
            itemResIds = listOf(
                R.string.appstrings_release_v227_glass_modes,
                R.string.appstrings_release_v227_splash_and_ui
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.6",
            releaseDate = "2026-12-26",
            summary = "Style Liquid Glass optionnel pour la barre flottante et le rail One UI, réorganisation améliorée des menus, suivi live multi-opérateurs et choix du mode de navigation au premier démarrage",
            itemResIds = listOf(
                R.string.appstrings_release_v226_liquid_glass_and_nav,
                R.string.appstrings_release_v226_live_tracking_and_onboarding
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.5",
            releaseDate = "2026-12-24",
            summary = "Android Auto : masquage automatique du bouton « Sur le tel » en conduite et sur Android Automotive OS",
            itemResIds = listOf(R.string.appstrings_release_v225_car_driving_safety)
        ),
        ChangelogMilestone(
            versionName = "2.2.4",
            releaseDate = "2026-12-24",
            summary = "Couverture théorique plus fiable (mode hors ligne et détection des calculs déjà effectués), mini-carte stabilisée, avertissement sans base locale au premier démarrage et fréquence de l'alerte base en ligne",
            itemResIds = listOf(
                R.string.appstrings_release_v224_coverage_and_minimap,
                R.string.appstrings_release_v224_onboarding_and_live_db
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.3",
            releaseDate = "2026-12-23",
            summary = "Cartes en mode écran scindé mieux intégrées (mode texture et découpe du panneau) et gestion de la flèche de boussole sur la carte des changements",
            itemResIds = listOf(R.string.appstrings_release_v223_split_maps_and_compass)
        ),
        ChangelogMilestone(
            versionName = "2.2.2",
            releaseDate = "2026-12-23",
            summary = "Compatibilité tablettes et grands écrans : orientation portrait optionnelle et suppression du verrouillage d'orientation du scanner QR code",
            itemResIds = listOf(R.string.appstrings_release_v222_large_screen_qr_compat)
        ),
        ChangelogMilestone(
            versionName = "2.2.1",
            releaseDate = "2026-12-23",
            summary = "Partage d'envoi de photos multi-appareils (Wi-Fi par QR/NFC/lien ou Nearby sans Wi-Fi), sélection par glissement dans les historiques et améliorations d'interface",
            itemResIds = listOf(
                R.string.appstrings_release_v221_photo_share,
                R.string.appstrings_release_v221_histories_and_ux
            )
        ),
        ChangelogMilestone(
            versionName = "2.2.0",
            releaseDate = "2026-12-22",
            summary = "File d'attente des envois de photos (bannière et écran dédié avec annulation), amélioration du rendu raster MapLibre et correctifs de stabilité",
            itemResIds = listOf(
                R.string.appstrings_release_v220_upload_queue,
                R.string.appstrings_release_v220_map_and_stability
            )
        ),
        ChangelogMilestone(
            versionName = "2.1.99",
            releaseDate = "2026-12-22",
            summary = "Activation par défaut du moteur de rendu MapLibre sur la carte (sur appareils compatibles) et ajout du fil d'Ariane sur le référentiel de fréquences",
            itemResIds = listOf(R.string.appstrings_release_v2199_maplibre_default_breadcrumb)
        ),
        ChangelogMilestone(
            versionName = "2.1.98",
            releaseDate = "2026-12-22",
            summary = "Maintien du rail latéral pendant le suivi de trajet, affichage dynamique de la flèche de direction sur la carte 3D et changement de langue sans redémarrage",
            itemResIds = listOf(R.string.appstrings_release_v2198_rail_trip_compass_locale)
        ),
        ChangelogMilestone(
            versionName = "2.1.97",
            releaseDate = "2026-12-22",
            summary = "Extension de l'écran scindé et de la barre latérale sur grand écran, déduplication des sites en panne et amélioration du filtrage des clusters",
            itemResIds = listOf(
                R.string.appstrings_release_v2197_split_screen_and_nav_rail,
                R.string.appstrings_release_v2197_outage_dedup_and_clusters
            )
        ),
        ChangelogMilestone(
            versionName = "2.1.96",
            releaseDate = "2026-12-21",
            summary = "Correctifs sur la sauvegarde des profils, le filtrage par fréquence des changements, l'espacement boussole AR / speedtests et la barre de navigation",
            itemResIds = listOf(R.string.appstrings_release_v2196_fixes_backup_changes_ui)
        ),
        ChangelogMilestone(
            versionName = "2.1.95",
            releaseDate = "2026-12-21",
            summary = "Barre de navigation latérale adaptative, transparence des éléments flottants, import de profil au premier démarrage et mode hors ligne sur la carte des changements",
            itemResIds = listOf(
                R.string.appstrings_release_v2195_adaptive_nav_rail,
                R.string.appstrings_release_v2195_onboarding_profile_and_changes
            )
        ),
        ChangelogMilestone(
            versionName = "2.1.94",
            releaseDate = "2026-12-21",
            summary = "Carte 2D/3D : correction de l'alignement des marqueurs d'antennes et du macaron lors de la rotation",
            itemResIds = listOf(R.string.appstrings_release_v2194_map_marker_rotation_fix)
        ),
        ChangelogMilestone(
            versionName = "2.1.93",
            releaseDate = "2026-12-20",
            summary = "Carte 3D : repère de position natif MapLibre pour éviter tout décalage lors des déplacements, zooms et rotations",
            itemResIds = listOf(R.string.appstrings_release_v2193_map3d_native_location_marker)
        ),
        ChangelogMilestone(
            versionName = "2.1.92",
            releaseDate = "2026-12-20",
            summary = "Optimisation native (couverture théorique, carte 3D et pannes), cache de terrain, améliorations Android Auto et indication du pays au premier démarrage",
            itemResIds = listOf(
                R.string.appstrings_release_v2192_coverage_and_native_perf,
                R.string.appstrings_release_v2192_car_and_onboarding
            )
        ),
        ChangelogMilestone(
            versionName = "2.1.91",
            releaseDate = "2026-12-16",
            summary = "Android Auto : moteur de carte MapLibre (avec bascule MapLibre / Canvas) et rafraîchissement en temps réel (1 s)",
            itemResIds = listOf(R.string.appstrings_release_v2191_car_maplibre_realtime)
        ),
        ChangelogMilestone(
            versionName = "2.1.90",
            releaseDate = "2026-12-16",
            summary = "Android Auto (calque OSM Satellite, rafraîchissement carte, ouverture sur le téléphone), gestion de la localisation et onboarding amélioré",
            itemResIds = listOf(
                R.string.appstrings_release_v2190_android_auto_updates,
                R.string.appstrings_release_v2190_location_and_onboarding
            )
        ),
        ChangelogMilestone(
            versionName = "2.1.88",
            releaseDate = "2026-12-15",
            summary = "Suivi de trajet sur la carte : bascule entre l'orientation au cap et le nord en haut depuis le bouton boussole",
            itemResIds = listOf(R.string.appstrings_release_v2188_summary_trip_follow_north_up_toggle)
        ),
        ChangelogMilestone(
            versionName = "2.1.87",
            releaseDate = "2026-12-15",
            summary = "Synchronisation téléphone ↔ Android Auto (panneau de contrôle, envoi de fiche vers la voiture et suivi de trajet) et filtre opérateurs regroupé par zones géographiques",
            itemResIds = listOf(R.string.appstrings_release_v2187_summary_car_phone_sync_and_operator_zones)
        ),
        ChangelogMilestone(
            versionName = "2.1.86",
            releaseDate = "2026-12-15",
            summary = "Android Auto : bouton d'actualisation manuelle de la position et de la carte, et suivi automatique de l'antenne la plus proche",
            itemResIds = listOf(R.string.appstrings_release_v2186_summary_android_auto_refresh_and_track_nearest)
        ),
        ChangelogMilestone(
            versionName = "2.1.85",
            releaseDate = "2026-12-15",
            summary = "Android Auto : suivi des trajets étape par étape, identifiants ARCEP dans les détails techniques, bannière active sur téléphone et synchronisation de la source des pannes",
            itemResIds = listOf(R.string.appstrings_release_v2185_summary_android_auto_trips_arcep_and_outage_source)
        ),
        ChangelogMilestone(
            versionName = "2.1.84",
            releaseDate = "2026-12-14",
            summary = "Android Auto : écran dédié aux fréquences longues et affichage instantané de la carte depuis le cache lors de la sélection",
            itemResIds = listOf(R.string.appstrings_release_v2184_summary_android_auto_freq_screen_and_fast_map)
        ),
        ChangelogMilestone(
            versionName = "2.1.83",
            releaseDate = "2026-12-14",
            summary = "Android Auto : fréquences triées par opérateur dans les détails techniques et contours contrastés des azimuts sur fond satellite",
            itemResIds = listOf(R.string.appstrings_release_v2183_summary_android_auto_freqs_and_satellite_contrast)
        ),
        ChangelogMilestone(
            versionName = "2.1.82",
            releaseDate = "2026-12-14",
            summary = "Android Auto : tuile Paramètres sur l'accueil, repère utilisateur aux couleurs du thème et rendu de carte plus fluide",
            itemResIds = listOf(R.string.appstrings_release_v2182_summary_android_auto_settings_and_accent)
        ),
        ChangelogMilestone(
            versionName = "2.1.81",
            releaseDate = "2026-12-14",
            summary = "Android Auto : nouvel écran Calques pour choisir le fond de carte et le thème (Auto, Clair, Sombre), avec pré-affichage immédiat",
            itemResIds = listOf(R.string.appstrings_release_v2181_summary_android_auto_layers_and_theme)
        ),
        ChangelogMilestone(
            versionName = "2.1.80",
            releaseDate = "2026-12-14",
            summary = "Android Auto : chargement complet des détails techniques des sites et libellé Opérateur adapté au singulier/pluriel",
            itemResIds = listOf(R.string.appstrings_release_v2180_summary_android_auto_details_and_operator_label)
        ),
        ChangelogMilestone(
            versionName = "2.1.79",
            releaseDate = "2026-12-14",
            summary = "Android Auto : actualisation automatique des antennes proches, statuts par opérateur et prise en compte de l'unité de distance",
            itemResIds = listOf(R.string.appstrings_release_v2179_summary_android_auto_live_refresh_and_units)
        ),
        ChangelogMilestone(
            versionName = "2.1.78",
            releaseDate = "2026-12-14",
            summary = "Android Auto : détails techniques regroupés par opérateur et bascule instantanée entre les modes de carte",
            itemResIds = listOf(R.string.appstrings_release_v2178_summary_android_auto_tech_details_and_map_cache)
        ),
        ChangelogMilestone(
            versionName = "2.1.77",
            releaseDate = "2026-12-14",
            summary = "Android Auto : sélection d'un site pour le cibler sur la carte (second clic pour la fiche) et stabilité accrue du rendu",
            itemResIds = listOf(R.string.appstrings_release_v2177_summary_android_auto_selection_and_stability)
        ),
        ChangelogMilestone(
            versionName = "2.1.76",
            releaseDate = "2026-12-14",
            summary = "Android Auto : carte personnalisée avec antennes proches, centrage sur le site et tracé vers l'antenne",
            itemResIds = listOf(R.string.appstrings_release_v2176_summary_android_auto_map_surface)
        ),
        ChangelogMilestone(
            versionName = "2.1.75",
            releaseDate = "2026-12-09",
            summary = "Masquage de la position et des mesures dans les captures confidentielles de carte, barre de navigation conservée dans les statistiques et accueil adapté en écran scindé",
            itemResIds = listOf(R.string.appstrings_release_v2175_summary_confidential_map_share_and_layout)
        ),
        ChangelogMilestone(
            versionName = "2.1.74",
            releaseDate = "2026-12-08",
            summary = "Amélioration de l'affichage de la montre Garmin active et bouton pour effacer le dernier crash affiché",
            itemResIds = listOf(R.string.appstrings_release_v2174_summary_garmin_card_layout_and_clear_crash)
        ),
        ChangelogMilestone(
            versionName = "2.1.73",
            releaseDate = "2026-12-08",
            summary = "Option Configuration rapide au premier démarrage et meilleur dégagement de la barre de navigation système",
            itemResIds = listOf(R.string.appstrings_release_v2173_summary_quick_onboarding_and_nav_insets)
        ),
        ChangelogMilestone(
            versionName = "2.1.72",
            releaseDate = "2026-12-08",
            summary = "Affichage de la source d'installation dans le diagnostic et lien de mise à jour adapté (Play Store ou APK)",
            itemResIds = listOf(R.string.appstrings_release_v2172_summary_install_source_and_update_link)
        ),
        ChangelogMilestone(
            versionName = "2.1.71",
            releaseDate = "2026-12-08",
            summary = "Inclusion du repère de position et d'orientation dans les captures de la carte 3D",
            itemResIds = listOf(R.string.appstrings_release_v2171_summary_3d_map_snapshot_location_marker)
        ),
        ChangelogMilestone(
            versionName = "2.1.70",
            releaseDate = "2026-12-04",
            summary = "Étalonnage de la boussole avec précision du capteur et correction manuelle d'azimut",
            itemResIds = listOf(R.string.appstrings_release_v2170_summary_compass_calibration_dialog)
        ),
        ChangelogMilestone(
            versionName = "2.1.69",
            releaseDate = "2026-12-04",
            summary = "Nouveau mode Viseur AR dans la Boussole pour repérer les antennes à la caméra",
            itemResIds = listOf(R.string.appstrings_release_v2169_summary_compass_ar_viewfinder)
        ),
        ChangelogMilestone(
            versionName = "2.1.68",
            releaseDate = "2026-12-03",
            summary = "Respect de l'ordre des technologies et fréquences dans le résumé des filtres de la carte",
            itemResIds = listOf(R.string.appstrings_release_v2168_summary_map_filter_summary_order)
        ),
        ChangelogMilestone(
            versionName = "2.1.67",
            releaseDate = "2026-12-03",
            summary = "Photos de sites sur la carte, historique des trajets, aide illustrée et nouveau serveur miroir",
            itemResIds = listOf(R.string.appstrings_release_v2167_summary_photos_trips_help_and_mirror)
        ),
        ChangelogMilestone(
            versionName = "2.1.66",
            releaseDate = "2026-12-02",
            summary = "Affichage des antennes par département sur la carte, sélecteur de support unifié et améliorations d'interface",
            itemResIds = listOf(R.string.appstrings_release_v2166_summary_department_map_and_ui_polish)
        ),
        ChangelogMilestone(
            versionName = "2.1.65",
            releaseDate = "2026-12-01",
            summary = "Maintien de l'orientation verticale du macaron opérateur sur les pylônes en 3D",
            itemResIds = listOf(R.string.appstrings_release_v2165_summary_3d_pylon_badge_orientation)
        ),
        ChangelogMilestone(
            versionName = "2.1.64",
            releaseDate = "2026-12-01",
            summary = "Action de désactivation dans la notification Garmin et préservation du réglage Suivi en direct",
            itemResIds = listOf(R.string.appstrings_release_v2164_summary_garmin_notification_and_live_tracking)
        ),
        ChangelogMilestone(
            versionName = "2.1.63",
            releaseDate = "2026-12-01",
            summary = "Permission Appareils à proximité pour la montre Garmin (démarrage et paramètres)",
            itemResIds = listOf(R.string.appstrings_release_v2163_summary_garmin_nearby_devices_permission)
        ),
        ChangelogMilestone(
            versionName = "2.1.62",
            releaseDate = "2026-12-01",
            summary = "Sélecteur photo unifié avec conservation EXIF, sélection 3D des pylônes et fiabilisation du service Garmin",
            itemResIds = listOf(R.string.appstrings_release_v2162_summary_media_exif_3d_tap_and_garmin)
        ),
        ChangelogMilestone(
            versionName = "2.1.61",
            releaseDate = "2026-12-01",
            summary = "Carte filtrée en écran partagé depuis les statistiques, rotation activée par défaut et améliorations multi-volets",
            itemResIds = listOf(R.string.appstrings_release_v2161_summary_split_stats_map_and_rotation)
        ),
        ChangelogMilestone(
            versionName = "2.1.60",
            releaseDate = "2026-11-30",
            summary = "Azimuts fluides en grand dézoom (LOD échantillonné) et ajustements des fiches site/support",
            itemResIds = listOf(R.string.appstrings_release_v2160_summary_zoomed_out_azimuths_and_details)
        ),
        ChangelogMilestone(
            versionName = "2.1.59",
            releaseDate = "2026-11-30",
            summary = "Centrage automatique sur la zone la plus dense depuis les statistiques et ajustements MapLibre",
            itemResIds = listOf(R.string.appstrings_release_v2159_summary_stats_densest_focus_and_maplibre)
        ),
        ChangelogMilestone(
            versionName = "2.1.58",
            releaseDate = "2026-11-30",
            summary = "Restauration automatique des filtres après aperçu statistique et synchronisation du pays",
            itemResIds = listOf(R.string.appstrings_release_v2158_summary_stats_temp_filter_and_country_sync)
        ),
        ChangelogMilestone(
            versionName = "2.1.57",
            releaseDate = "2026-11-30",
            summary = "Barres de statistiques cliquables vers la carte filtrée et zoom minimal de la mini-carte",
            itemResIds = listOf(R.string.appstrings_release_v2157_summary_stats_bars_and_minimap_zoom)
        ),
        ChangelogMilestone(
            versionName = "2.1.56",
            releaseDate = "2026-11-30",
            summary = "Partage d'images carte sous MapLibre 2D et améliorations des trajets planifiés",
            itemResIds = listOf(R.string.appstrings_release_v2156_summary_maplibre_share_and_trips)
        ),
        ChangelogMilestone(
            versionName = "2.1.55",
            releaseDate = "2026-11-29",
            summary = "Flèche d'orientation de position sur la carte des changements sous MapLibre 2D",
            itemResIds = listOf(R.string.appstrings_release_v2155_summary_changes_map_location_arrow)
        ),
        ChangelogMilestone(
            versionName = "2.1.54",
            releaseDate = "2026-11-29",
            summary = "Affichage des faisceaux hertziens sous MapLibre 2D et marges des panneaux inférieurs",
            itemResIds = listOf(R.string.appstrings_release_v2154_summary_fh_maplibre_and_bottom_sheets)
        ),
        ChangelogMilestone(
            versionName = "2.1.53",
            releaseDate = "2026-11-29",
            summary = "Extension du moteur MapLibre 2D aux cartes Changements, FH, Speedtests et SignalQuest",
            itemResIds = listOf(R.string.appstrings_release_v2153_summary_maplibre_secondary_maps)
        ),
        ChangelogMilestone(
            versionName = "2.1.52",
            releaseDate = "2026-11-29",
            summary = "Moteur MapLibre 2D (bêta), styles vectoriels OpenFreeMap et améliorations d'affichage multi-volets",
            itemResIds = listOf(R.string.appstrings_release_v2152_summary_maplibre_2d_and_pane_dialogs)
        ),
        ChangelogMilestone(
            versionName = "2.1.51",
            releaseDate = "2026-11-28",
            summary = "Optimisation des performances (carte 2D/3D, clustering, requêtes et suivi en direct)",
            itemResIds = listOf(R.string.appstrings_release_v2151_summary_map_3d_clustering_and_perf)
        ),
        ChangelogMilestone(
            versionName = "2.1.50",
            releaseDate = "2026-11-26",
            summary = "Génération locale Rust pour le Canada, améliorations du suivi de génération et diagnostics",
            itemResIds = listOf(R.string.appstrings_release_v2150_summary_rust_canada_and_local_build)
        ),
        ChangelogMilestone(
            versionName = "2.1.49",
            releaseDate = "2026-11-26",
            summary = "Fiabilisation du moteur natif Rust en version Release",
            itemResIds = listOf(R.string.appstrings_release_v2149_summary_rust_jni_release_fix)
        ),
        ChangelogMilestone(
            versionName = "2.1.48",
            releaseDate = "2026-11-26",
            summary = "Moteur expérimental Rust pour la génération locale des bases et fiabilisation du planificateur de mises à jour",
            itemResIds = listOf(R.string.appstrings_release_v2148_summary_rust_db_builder_and_update_scheduler)
        ),
        ChangelogMilestone(
            versionName = "2.1.47",
            releaseDate = "2026-11-25",
            summary = "OCR spatial des speedtests, dialogues de permissions unifiés, ajustements Garmin et traductions complètes",
            itemResIds = listOf(R.string.appstrings_release_v2147_summary_spatial_ocr_permissions_and_i18n)
        ),
        ChangelogMilestone(
            versionName = "2.1.46",
            releaseDate = "2026-11-25",
            summary = "Amélioration de l'OCR nPerf et sélection/ping de la montre Garmin active",
            itemResIds = listOf(R.string.appstrings_release_v2146_summary_nperf_ocr_and_garmin_watch)
        ),
        ChangelogMilestone(
            versionName = "2.1.45",
            releaseDate = "2026-11-25",
            summary = "Réglage du pays par défaut (onboarding et paramètres) et statistiques cliquables dans les Speedtests",
            itemResIds = listOf(R.string.appstrings_release_v2145_summary_default_country_and_speedtests_stats)
        ),
        ChangelogMilestone(
            versionName = "2.1.44",
            releaseDate = "2026-11-25",
            summary = "Miniatures des speedtests géolocalisés sur la carte, partage/copie OCR et traductions complètes de l'interface",
            itemResIds = listOf(R.string.appstrings_release_v2144_summary_speedtests_map_thumbnails_and_translations)
        ),
        ChangelogMilestone(
            versionName = "2.1.43",
            releaseDate = "2026-11-24",
            summary = "Double passe OCR à échelle réduite pour les grands chiffres et normalisation des décimales espacées",
            itemResIds = listOf(R.string.appstrings_release_v2143_summary_speedtests_ocr_dual_pass_and_decimals)
        ),
        ChangelogMilestone(
            versionName = "2.1.42",
            releaseDate = "2026-11-24",
            summary = "Priorité aux débits principaux sur les valeurs MAX en OCR et affichage du texte OCR brut dans les détails",
            itemResIds = listOf(R.string.appstrings_release_v2142_summary_speedtests_ocr_max_priority_and_raw_text)
        ),
        ChangelogMilestone(
            versionName = "2.1.41",
            releaseDate = "2026-11-24",
            summary = "Amélioration du parseur OCR des speedtests (unités sur ligne séparée, colonnes Ookla et cartes SignalQuest)",
            itemResIds = listOf(R.string.appstrings_release_v2141_summary_speedtests_ocr_parser_formats)
        ),
        ChangelogMilestone(
            versionName = "2.1.40",
            releaseDate = "2026-11-24",
            summary = "Conservation des coordonnées GPS EXIF lors de l'import de captures de speedtest",
            itemResIds = listOf(R.string.appstrings_release_v2140_summary_speedtests_exif_location_preservation)
        ),
        ChangelogMilestone(
            versionName = "2.1.39",
            releaseDate = "2026-11-24",
            summary = "Fiabilisation de l'OCR des captures de speedtest en version Release et gestion de l'orientation EXIF",
            itemResIds = listOf(R.string.appstrings_release_v2139_summary_speedtests_ocr_release_fix)
        ),
        ChangelogMilestone(
            versionName = "2.1.38",
            releaseDate = "2026-11-24",
            summary = "Correctif du plantage à l'ouverture de la carte en version Release et amélioration de la reconnaissance OCR des speedtests",
            itemResIds = listOf(
                R.string.appstrings_release_v2138_summary_map_release_crash_fix,
                R.string.appstrings_release_v2138_summary_speedtests_ocr_improvements
            )
        ),
        ChangelogMilestone(
            versionName = "2.1.37",
            releaseDate = "2026-11-23",
            isMajor = true,
            summary = "Journal des Speedtests avec import OCR, légende de carte et suppression groupée des historiques",
            itemResIds = listOf(R.string.appstrings_release_v2137_summary_speedtests_ocr_map_legend_and_batch_delete)
        ),
        ChangelogMilestone(
            versionName = "2.1.36",
            releaseDate = "2026-11-23",
            summary = "Identification et redirection exactes de la bannière d'accueil lors du téléchargement de la base Canada",
            itemResIds = listOf(R.string.appstrings_release_v2136_summary_home_banner_canada_download)
        ),
        ChangelogMilestone(
            versionName = "2.1.35",
            releaseDate = "2026-11-23",
            summary = "Fiabilisation de l'ouverture des fiches de support par repli sur les coordonnées du site",
            itemResIds = listOf(R.string.appstrings_release_v2135_summary_support_detail_coordinate_fallback)
        ),
        ChangelogMilestone(
            versionName = "2.1.34",
            releaseDate = "2026-11-23",
            summary = "Correctif des fiches détaillées Canada (ISED) en version Release",
            itemResIds = listOf(R.string.appstrings_release_v2134_summary_canada_ised_release_fix)
        ),
        ChangelogMilestone(
            versionName = "2.1.33",
            releaseDate = "2026-11-23",
            summary = "Prise en compte du pays sélectionné dans À proximité et fiabilisation du chargement des fiches sites Canada (ISED)",
            itemResIds = listOf(R.string.appstrings_release_v2133_summary_canada_nearby_country_and_detail_fix)
        ),
        ChangelogMilestone(
            versionName = "2.1.32",
            releaseDate = "2026-11-22",
            isMajor = true,
            badge = MilestoneBadge.MAJOR,
            summary = "Support complet du Canada (bases ISED, 14 opérateurs, fréquences, Android Auto) et bascule API sur Wear OS/Garmin",
            itemResIds = listOf(R.string.appstrings_release_v2132_summary_canada_support_and_watch_sync)
        ),
        ChangelogMilestone(
            versionName = "2.1.31",
            releaseDate = "2026-11-18",
            summary = "Filtres de distance et export sur la carte FH, alertes boussole/IGN, pagination du journal réseau et améliorations Wear OS",
            itemResIds = listOf(R.string.appstrings_release_v2131_summary_fh_filters_export_and_wear_improvements)
        ),
        ChangelogMilestone(
            versionName = "2.1.30",
            releaseDate = "2026-11-18",
            summary = "Limitation du dézoom minimal et des bornes géographiques sur la carte des faisceaux FH",
            itemResIds = listOf(R.string.appstrings_release_v2130_summary_fh_map_world_bounds_and_min_zoom)
        ),
        ChangelogMilestone(
            versionName = "2.1.29",
            releaseDate = "2026-11-18",
            summary = "Optimisation du rendu des faisceaux hertziens (FH) par lots et niveau de détail adaptatif au zoom",
            itemResIds = listOf(R.string.appstrings_release_v2129_summary_fh_map_rendering_optimization)
        ),
        ChangelogMilestone(
            versionName = "2.1.28",
            releaseDate = "2026-11-17",
            summary = "Recherche avancée par opérateur (carte et proximité) et personnalisation de l'onglet Faisceaux FH",
            itemResIds = listOf(R.string.appstrings_release_v2128_summary_operator_search_and_fh_nav_customization)
        ),
        ChangelogMilestone(
            versionName = "2.1.27",
            releaseDate = "2026-11-17",
            summary = "Filtrage par opérateur amélioré et fiabilisé pour les opérateurs d'Outre-mer et les libellés combinés",
            itemResIds = listOf(R.string.appstrings_release_v2127_summary_overseas_operator_filtering_fix)
        ),
        ChangelogMilestone(
            versionName = "2.1.26",
            releaseDate = "2026-11-17",
            summary = "Priorité à la base locale pour la carte des faisceaux FH et optimisation du rechargement au déplacement",
            itemResIds = listOf(R.string.appstrings_release_v2126_summary_fh_map_local_priority_and_viewport_opt)
        ),
        ChangelogMilestone(
            versionName = "2.1.25",
            releaseDate = "2026-11-17",
            summary = "Carte dédiée aux faisceaux hertziens (FH), comparateur de sites côte à côte et échelle sur la carte",
            itemResIds = listOf(R.string.appstrings_release_v2125_summary_fh_map_site_comparator_and_map_scale)
        ),
        ChangelogMilestone(
            versionName = "2.1.24",
            releaseDate = "2026-11-16",
            summary = "Ajout du lien data.gouv.fr pour les données hebdomadaires dans l'écran À propos",
            itemResIds = listOf(R.string.appstrings_release_v2124_summary_datagouv_weekly_source_link)
        ),
        ChangelogMilestone(
            versionName = "2.1.23",
            releaseDate = "2026-11-15",
            summary = "Correction d'un crash à l'ouverture de la carte en version Release et fiabilisation de l'affichage des liaisons FH",
            itemResIds = listOf(R.string.appstrings_release_v2123_summary_map_crash_fix_and_stability)
        ),
        ChangelogMilestone(
            versionName = "2.1.22",
            releaseDate = "2026-11-15",
            summary = "Affichage des liaisons FH (2D/3D) sur la carte et attribution RNC Mobile pour les identifiants Free Mobile",
            itemResIds = listOf(R.string.appstrings_release_v2122_summary_fh_links_and_rnc_mobile_attribution)
        ),
        ChangelogMilestone(
            versionName = "2.1.21",
            releaseDate = "2026-11-12",
            summary = "Compatibilité matérielle étendue (OpenGL ES 2.0) et ajustements de navigation et d'ergonomie sur la carte",
            itemResIds = listOf(R.string.appstrings_release_v2121_summary_compatibility_and_map_interface_optimizations)
        ),
        ChangelogMilestone(
            versionName = "2.1.20",
            releaseDate = "2026-11-11",
            summary = "Mode Carte 3D immersive (MapLibre), styles dédiés et optimisations du suivi de tournée",
            itemResIds = listOf(R.string.appstrings_release_v2120_summary_map_3d_mode_and_trip_planner_optimizations)
        ),
        ChangelogMilestone(
            versionName = "2.1.19",
            releaseDate = "2026-11-09",
            summary = "Carte interactive des changements ANFR (nouvelles antennes, évolutions et extinctions) et améliorations",
            itemResIds = listOf(R.string.appstrings_release_v2119_summary_changes_map_and_live_tracking_improvements)
        ),
        ChangelogMilestone(
            versionName = "2.1.18",
            releaseDate = "2026-11-07",
            summary = "Prise en charge intégrale des 20 opérateurs télécoms sur montres connectées et harmonisation",
            itemResIds = listOf(R.string.appstrings_release_v2118_summary_full_twenty_operators_web_api_and_watch_sync)
        ),
        ChangelogMilestone(
            versionName = "2.1.17",
            releaseDate = "2026-11-07",
            summary = "Prise en charge intégrale des 20 opérateurs télécoms sur montres connectées et harmonisation",
            itemResIds = listOf(R.string.appstrings_release_v2117_summary_twenty_operators_support_and_watch_enhancements)
        ),
        ChangelogMilestone(
            versionName = "2.1.16",
            releaseDate = "2026-11-07",
            summary = "Ordre personnalisable des technologies et fréquences (5G/2G) et réglages Wear OS",
            itemResIds = listOf(R.string.appstrings_release_v2116_summary_tech_frequency_order_and_wear_settings)
        ),
        ChangelogMilestone(
            versionName = "2.1.15",
            releaseDate = "2026-11-06",
            summary = "Format harmonisé des fréquences en MHz sur montres et alignement GPS boussole et carte",
            itemResIds = listOf(R.string.appstrings_release_v2115_summary_frequencies_format_and_gps_compass_harmonization)
        ),
        ChangelogMilestone(
            versionName = "2.1.14",
            releaseDate = "2026-11-06",
            summary = "Liaison Garmin en Live Notification, Wear OS : bouton carte, unités et sécurité de liaison",
            itemResIds = listOf(R.string.appstrings_release_v2114_summary_live_notif_wear_units_and_phone_guard)
        ),
        ChangelogMilestone(
            versionName = "2.1.13",
            releaseDate = "2026-11-06",
            summary = "Wear OS : adresses réelles, supports et hauteurs, multi-opérateurs et carte camemberts",
            itemResIds = listOf(R.string.appstrings_release_v2113_summary_wear_companion_details_and_multi_op)
        ),
        ChangelogMilestone(
            versionName = "2.1.12",
            releaseDate = "2026-11-06",
            summary = "Application compagnon et synchronisation hors-ligne pour montres Wear OS via Bluetooth",
            itemResIds = listOf(R.string.appstrings_release_v2112_summary_wear_os_companion_and_sync)
        ),
        ChangelogMilestone(
            versionName = "2.1.11",
            releaseDate = "2026-11-05",
            summary = "Affichage permanent du décompte et réinitialisation de durée pour liaison montre Garmin",
            itemResIds = listOf(R.string.appstrings_release_v2111_summary_garmin_timer_permanent_preview_and_timer_reset)
        ),
        ChangelogMilestone(
            versionName = "2.1.10",
            releaseDate = "2026-11-05",
            summary = "Sélecteur de durée et décompte en direct pour la liaison montre Garmin écran éteint",
            itemResIds = listOf(R.string.appstrings_release_v2110_summary_garmin_duration_selector_and_countdown)
        ),
        ChangelogMilestone(
            versionName = "2.1.9",
            releaseDate = "2026-11-05",
            summary = "Accès direct aux réglages Garmin depuis la notification et fonctionnement continu",
            itemResIds = listOf(R.string.appstrings_release_v219_summary_garmin_notification_access_and_continuous_mode)
        ),
        ChangelogMilestone(
            versionName = "2.1.8",
            releaseDate = "2026-11-05",
            summary = "Harmonisation visuelle de l'interrupteur liaison montre Garmin",
            itemResIds = listOf(R.string.appstrings_release_v218_summary_garmin_switch_ui_styling)
        ),
        ChangelogMilestone(
            versionName = "2.1.7",
            releaseDate = "2026-11-05",
            summary = "Service d'arrière-plan optionnel pour la liaison Bluetooth Garmin écran éteint",
            itemResIds = listOf(R.string.appstrings_release_v217_summary_garmin_background_foreground_service)
        ),
        ChangelogMilestone(
            versionName = "2.1.6",
            releaseDate = "2026-11-04",
            summary = "Reception directe et deduplication des requetes Bluetooth montres Garmin",
            itemResIds = listOf(R.string.appstrings_release_v216_summary_garmin_direct_broadcast_and_deduplication)
        ),
        ChangelogMilestone(
            versionName = "2.1.5",
            releaseDate = "2026-11-04",
            summary = "Reveil en arriere-plan et communication ecran eteint pour montres Garmin",
            itemResIds = listOf(R.string.appstrings_release_v215_summary_garmin_background_wake_and_screen_off_sync)
        ),
        ChangelogMilestone(
            versionName = "2.1.4",
            releaseDate = "2026-11-03",
            summary = "Stabilite Garmin en release R8/Proguard et logs persistants dans le diagnostic",
            itemResIds = listOf(R.string.appstrings_release_v214_summary_garmin_r8_proguard_and_persisted_diagnostics)
        ),
        ChangelogMilestone(
            versionName = "2.1.3",
            releaseDate = "2026-11-03",
            summary = "Dialogue de diagnostic Garmin dans Parametres, journal BLE en direct et anti-crash",
            itemResIds = listOf(R.string.appstrings_release_v213_summary_garmin_diagnostic_dialog_and_live_logs)
        ),
        ChangelogMilestone(
            versionName = "2.1.2",
            releaseDate = "2026-11-03",
            summary = "Reconnexion automatique et detection fiabilisee des montres Garmin",
            itemResIds = listOf(R.string.appstrings_release_v212_summary_garmin_connection_and_reconnect_reliability)
        ),
        ChangelogMilestone(
            versionName = "2.1.1",
            releaseDate = "2026-11-03",
            summary = "Fiabilisation des transferts Bluetooth et segmentation multi-trames pour montres Garmin",
            itemResIds = listOf(R.string.appstrings_release_v211_summary_garmin_ble_chunks_and_transfer_reliability)
        ),
        ChangelogMilestone(
            versionName = "2.1.0",
            releaseDate = "2026-11-03",
            isMajor = true,
            badge = MilestoneBadge.MAJOR,
            summary = "Application compagnon Garmin Connect IQ et journal des versions",
            itemResIds = listOf(R.string.appstrings_release_v210_summary_garmin_companion_and_changelog_history)
        ),
        ChangelogMilestone(
            versionName = "2.0.99",
            releaseDate = "2026-10-31",
            summary = "Securisation et atomicite du cache des antennes de la carte",
            itemResIds = listOf(R.string.appstrings_release_v2099_summary_antenna_cache_proguard_and_atomicity)
        ),
        ChangelogMilestone(
            versionName = "2.0.98",
            releaseDate = "2026-10-31",
            summary = "Rapprochement geographique des identifiants eNB / gNB",
            itemResIds = listOf(R.string.appstrings_release_v2098_summary_enb_proximity_fallback)
        ),
        ChangelogMilestone(
            versionName = "2.0.97",
            releaseDate = "2026-10-30",
            summary = "Logos diffuseurs TDF et Towercast et recherche directe par identifiant #",
            itemResIds = listOf(R.string.appstrings_release_v2097_summary_tdf_towercast_logos_and_hash_id_search)
        ),
        ChangelogMilestone(
            versionName = "2.0.96",
            releaseDate = "2026-10-30",
            summary = "Recherche des sites radio et non mobiles sur la carte et fermetures clavier",
            itemResIds = listOf(R.string.appstrings_release_v2096_summary_radio_database_search_and_keyboard_handling)
        ),
        ChangelogMilestone(
            versionName = "2.0.95",
            releaseDate = "2026-10-29",
            summary = "Affichage plein ecran immersif des visionneurs de photos",
            itemResIds = listOf(R.string.appstrings_release_v2095_summary_fullscreen_photo_viewers)
        ),
        ChangelogMilestone(
            versionName = "2.0.94",
            releaseDate = "2026-10-29",
            summary = "Amelioration des azimuts et du contraste satellite dans la mini-carte",
            itemResIds = listOf(R.string.appstrings_release_v2094_summary_mini_map_azimuth_and_contrast)
        ),
        ChangelogMilestone(
            versionName = "2.0.93",
            releaseDate = "2026-10-28",
            summary = "Animation elastique de la barre de navigation et finitions visuelles",
            itemResIds = listOf(R.string.appstrings_release_v2093_summary_nav_animation_and_visual_refinements)
        ),
        ChangelogMilestone(
            versionName = "2.0.92",
            releaseDate = "2026-10-27",
            summary = "Bandeaux d etat partages entre Accueil et Plus",
            itemResIds = listOf(R.string.appstrings_release_v2092_summary_home_status_banners_in_more_menu)
        ),
        ChangelogMilestone(
            versionName = "2.0.91",
            releaseDate = "2026-10-27",
            summary = "Tableau comparatif des versions API et cache des antennes de la carte",
            itemResIds = listOf(R.string.appstrings_release_v2091_summary_api_versions_table_and_antenna_cache)
        ),
        ChangelogMilestone(
            versionName = "2.0.90",
            releaseDate = "2026-10-27",
            summary = "Affichage en volet lateral des supports sur grand ecran",
            itemResIds = listOf(R.string.appstrings_release_v2090_summary_map_split_screen)
        ),
        ChangelogMilestone(
            versionName = "2.0.89",
            releaseDate = "2026-10-27",
            summary = "Cache memoire persistant des tuiles cartographiques",
            itemResIds = listOf(R.string.appstrings_release_v2089_summary_persistent_map_cache)
        ),
        ChangelogMilestone(
            versionName = "2.0.88",
            releaseDate = "2026-10-26",
            summary = "Filtrage optimise des operateurs en base et style classique ameliore",
            itemResIds = listOf(R.string.appstrings_release_v2088_summary_sql_operator_filters)
        ),
        ChangelogMilestone(
            versionName = "2.0.87",
            releaseDate = "2026-10-26",
            summary = "Transparence unifiee, fluidite des statistiques et menu Plus enrichi",
            itemResIds = listOf(R.string.appstrings_release_v2087_summary_floating_ui_and_stats)
        ),
        ChangelogMilestone(
            versionName = "2.0.86",
            releaseDate = "2026-10-26",
            summary = "Balayage interactif entre les pages et suivi tactile sur la barre",
            itemResIds = listOf(R.string.appstrings_release_v2086_summary_interactive_tab_swipe)
        ),
        ChangelogMilestone(
            versionName = "2.0.85",
            releaseDate = "2026-10-26",
            summary = "Gestes fluides et reglages d onglets sur la barre de navigation",
            itemResIds = listOf(R.string.appstrings_release_v2085_summary_bottom_nav_gestures)
        ),
        ChangelogMilestone(
            versionName = "2.0.84",
            releaseDate = "2026-10-25",
            summary = "Personnalisation de la barre de navigation et du menu Plus",
            itemResIds = listOf(R.string.appstrings_release_v2084_summary_bottom_nav_customization)
        ),
        ChangelogMilestone(
            versionName = "2.0.83",
            releaseDate = "2026-10-24",
            summary = "Ajustements de fluidité et réactivité du défilement avec la barre inférieure",
            directItems = listOf(
                "Fluidité accrue lors des transitions entre onglets de la barre de navigation",
                "Réglages fins de sensibilité du curseur temporel"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.82",
            releaseDate = "2026-10-24",
            summary = "Affinement des onglets de navigation inférieure et retour haptique",
            directItems = listOf(
                "Amélioration du comportement tactile sur la barre d'onglets inférieure",
                "Stabilité des filtres temporels sur la carte"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.81",
            releaseDate = "2026-10-24",
            summary = "Mode de navigation par barre inferieure et curseur temporel",
            itemResIds = listOf(R.string.appstrings_release_v2081_summary_bottom_navigation_bar)
        ),
        ChangelogMilestone(
            versionName = "2.0.80",
            releaseDate = "2026-10-21",
            summary = "Inspection des pannes dans le visualiseur et sources configurables",
            itemResIds = listOf(R.string.appstrings_release_v2080_summary_database_viewer_outages_and_sources)
        ),
        ChangelogMilestone(
            versionName = "2.0.79",
            releaseDate = "2026-10-20",
            summary = "Recherche dans les frequences, commande vocale Assistant et alertes de generation",
            itemResIds = listOf(R.string.appstrings_release_v2079_summary_frequency_search_and_voice_assistant)
        ),
        ChangelogMilestone(
            versionName = "2.0.78",
            releaseDate = "2026-10-19",
            summary = "Indicateur visuel de chargement sur la carte",
            itemResIds = listOf(R.string.appstrings_release_v2078_summary_map_loading_indicator)
        ),
        ChangelogMilestone(
            versionName = "2.0.77",
            releaseDate = "2026-10-19",
            summary = "Journal des requetes reseau et personnalisation du tiroir lateral",
            itemResIds = listOf(R.string.appstrings_release_v2077_summary_network_log_and_drawer_order)
        ),
        ChangelogMilestone(
            versionName = "2.0.76",
            releaseDate = "2026-10-19",
            summary = "Ergonomie et disposition du dialogue de test de latence des serveurs API",
            itemResIds = listOf(R.string.appstrings_release_v2076_summary_ping_dialog_ergonomics)
        ),
        ChangelogMilestone(
            versionName = "2.0.75",
            releaseDate = "2026-10-18",
            summary = "Diagnostic memoire et systeme enrichi, controle du ping et regroupement",
            itemResIds = listOf(R.string.appstrings_release_v2075_summary_diagnostics_and_clustering)
        ),
        ChangelogMilestone(
            versionName = "2.0.74",
            releaseDate = "2026-10-07",
            summary = "Optimisation des QR Codes et reinitialisation des reglages",
            itemResIds = listOf(R.string.appstrings_release_v2074_summary_preference_profiles_qr_optimization)
        ),
        ChangelogMilestone(
            versionName = "2.0.73",
            releaseDate = "2026-10-07",
            summary = "Partage par QR Code et comparaison des profils",
            itemResIds = listOf(R.string.appstrings_release_v2073_summary_preference_profiles_qr_and_diff)
        ),
        ChangelogMilestone(
            versionName = "2.0.72",
            releaseDate = "2026-10-07",
            summary = "Selection multiple et suppression dans les signalements",
            itemResIds = listOf(R.string.appstrings_release_v2072_summary_photo_reports_selection_clear)
        ),
        ChangelogMilestone(
            versionName = "2.0.71",
            releaseDate = "2026-10-06",
            summary = "Raccourci vers les signalements depuis les historiques",
            itemResIds = listOf(R.string.appstrings_release_v2071_summary_photo_reports_histories_shortcut)
        ),
        ChangelogMilestone(
            versionName = "2.0.70",
            releaseDate = "2026-10-06",
            summary = "Personnalisation de l affichage des signalements de photos",
            itemResIds = listOf(R.string.appstrings_release_v2070_summary_photo_reports_customization)
        ),
        ChangelogMilestone(
            versionName = "2.0.69",
            releaseDate = "2026-10-06",
            summary = "Ciblage precis de l operateur pour les signalements de photos",
            itemResIds = listOf(R.string.appstrings_release_v2069_summary_photo_report_operator)
        ),
        ChangelogMilestone(
            versionName = "2.0.68",
            releaseDate = "2026-10-06",
            summary = "Mise en valeur visuelle du site et acces aux signalements",
            itemResIds = listOf(R.string.appstrings_release_v2068_summary_site_highlight, R.string.appstrings_release_v2068_summary_photo_reports, R.string.appstrings_release_v2068_summary_cluster_slider)
        ),
        ChangelogMilestone(
            versionName = "2.0.67",
            releaseDate = "2026-10-06",
            summary = "Divulgation de localisation en arriere-plan pour les widgets",
            itemResIds = listOf(R.string.appstrings_release_v2067_widget_disclosure)
        ),
        ChangelogMilestone(
            versionName = "2.0.66",
            releaseDate = "2026-10-06",
            summary = "Choix de la source des pannes et filtres avances",
            itemResIds = listOf(R.string.appstrings_release_v2066_summary_outage_sources, R.string.appstrings_release_v2066_summary_filter_effects, R.string.appstrings_release_v2066_summary_nearby_and_maps)
        ),
        ChangelogMilestone(
            versionName = "2.0.65",
            releaseDate = "2026-10-05",
            summary = "Sources eNB par operateur et optimisation des bases",
            itemResIds = listOf(R.string.appstrings_release_v2065_summary_enb_sources, R.string.appstrings_release_v2065_summary_database_updates, R.string.appstrings_release_v2065_summary_split_coverage)
        ),
        ChangelogMilestone(
            versionName = "2.0.64",
            releaseDate = "2026-10-02",
            summary = "Azimuts actifs et notifications de bases",
            itemResIds = listOf(R.string.appstrings_release_v2064_summary_frequency_azimuths, R.string.appstrings_release_v2064_summary_database_notifications)
        ),
        ChangelogMilestone(
            versionName = "2.0.63",
            releaseDate = "2026-09-28",
            summary = "Retablissement du chargement des antennes",
            itemResIds = listOf(R.string.appstrings_release_v2063_summary_map_loading)
        ),
        ChangelogMilestone(
            versionName = "2.0.62",
            releaseDate = "2026-09-27",
            summary = "Reglage de la carte et des azimuts",
            itemResIds = listOf(R.string.appstrings_release_v2062_summary_cluster_strength, R.string.appstrings_release_v2062_summary_marker_readability)
        ),
        ChangelogMilestone(
            versionName = "2.0.61",
            releaseDate = "2026-09-27",
            summary = "Reglage du regroupement des antennes.",
            itemResIds = listOf(R.string.appstrings_release_v2061_summary_cluster_strength, R.string.appstrings_release_v2061_summary_marker_readability)
        ),
        ChangelogMilestone(
            versionName = "2.0.60",
            releaseDate = "2026-09-23",
            summary = "Visionneuse des bases et fiabilite des services.",
            itemResIds = listOf(R.string.appstrings_release_v2060_summary_database_viewer, R.string.appstrings_release_v2060_summary_local_build, R.string.appstrings_release_v2060_summary_live_photos)
        ),
        ChangelogMilestone(
            versionName = "2.0.59",
            releaseDate = "2026-09-19",
            summary = "Filtres de carte et mises a jour des bases.",
            itemResIds = listOf(R.string.appstrings_release_v2059_summary_map_filters, R.string.appstrings_release_v2059_summary_databases)
        ),
        ChangelogMilestone(
            versionName = "2.0.58",
            releaseDate = "2026-09-08",
            summary = "Estimateur de debit et logos personnalises.",
            itemResIds = listOf(R.string.appstrings_release_v2058_summary_throughput, R.string.appstrings_release_v2058_summary_logos)
        ),
        ChangelogMilestone(
            versionName = "2.0.57",
            releaseDate = "2026-09-05",
            summary = "Diagnostic des serveurs GeoTower.",
            itemResIds = listOf(R.string.appstrings_release_v2057_summary_ping, R.string.appstrings_release_v2057_summary_diagnostics)
        ),
        ChangelogMilestone(
            versionName = "2.0.56",
            releaseDate = "2026-09-04",
            summary = "Affichage Android Auto fiabilisé et rendu optimisé",
            directItems = listOf(
                "Affichage et cadrage de la carte optimisés pour les écrans de bord Android Auto",
                "Stabilité et robustesse accrues de la projection automobile"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.55",
            releaseDate = "2026-09-04",
            summary = "Cadrage Android Auto amélioré et centrage automatique",
            directItems = listOf(
                "Cadrage dynamique de la carte selon la vitesse sur Android Auto",
                "Recentrage automatique sur le véhicule lors de la navigation"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.54",
            releaseDate = "2026-09-04",
            summary = "Affichage Android Auto plus compatible avec les écrans larges",
            directItems = listOf(
                "Prise en charge optimisée des ratios d'écran panoramiques pour véhicules",
                "Adaptation des éléments d'interface embarquée"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.53",
            releaseDate = "2026-09-04",
            summary = "Stabilité du rendu cartographique sous Android Auto",
            directItems = listOf(
                "Optimisation du pipeline de rendu graphique pour console de bord",
                "Prévention des scintillements de tuiles en conduite"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.52",
            releaseDate = "2026-09-04",
            summary = "Rendu Android Auto plus robuste et économie mémoire",
            directItems = listOf(
                "Consommation mémoire réduite pendant la projection automobile",
                "Maintien de la réactivité des commandes au volant"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.51",
            releaseDate = "2026-09-01",
            summary = "Correction et ajustements de l'affichage Android Auto",
            directItems = listOf(
                "Correction des superpositions d'icônes sur l'écran véhicule",
                "Ajustement du contraste de nuit pour Android Auto"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.50",
            releaseDate = "2026-09-01",
            summary = "Carte Android Auto fiabilisée et localisation améliorée",
            directItems = listOf(
                "Interactivité et navigation sur la carte embarquée dans les véhicules",
                "Réglages et détails adaptés à l'expérience conducteur"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.49",
            releaseDate = "2026-09-01",
            summary = "Localisation et réglages améliorés pour Android Auto",
            directItems = listOf(
                "Précision accrue de la géolocalisation en mode conduite",
                "Synchronisation des préférences de carte avec le véhicule"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.48",
            releaseDate = "2026-09-01",
            summary = "Réglages et détails techniques sur écran Android Auto",
            directItems = listOf(
                "Affichage détaillé de la station active sur l'écran de bord",
                "Accès rapide aux options de visualisation automobile"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.47",
            releaseDate = "2026-09-01",
            summary = "Carte Android Auto interactive et navigation au toucher",
            directItems = listOf(
                "Interaction tactile directe sur la carte du tableau de bord",
                "Sélection d'émetteurs et zoom tactile fluide"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.46",
            releaseDate = "2026-09-01",
            summary = "Améliorations Android Auto et téléchargements de données",
            directItems = listOf(
                "Mise en cache anticipée des antennes le long de l'itinéraire",
                "Téléchargement en arrière-plan optimisé pour la conduite"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.45",
            releaseDate = "2026-09-01",
            summary = "Ajustements d'ergonomie et de stabilité Android Auto",
            directItems = listOf(
                "Transitions adoucies à l'ouverture de l'écran voiture",
                "Correction des anomalies d'orientation en projection"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.44",
            releaseDate = "2026-09-01",
            summary = "Intégration complète Android Auto et écran dédié",
            directItems = listOf(
                "Nouvel écran d'accueil dédié pour Android Auto avec carte temps réel",
                "Téléchargement et mise en cache des antennes optimisés pour la conduite"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.43",
            releaseDate = "2026-09-01",
            summary = "Stabilite Android Auto et bases.",
            itemResIds = listOf(R.string.appstrings_release_v2043_database, R.string.appstrings_release_v2043_android_auto)
        ),
        ChangelogMilestone(
            versionName = "2.0.42",
            releaseDate = "2026-08-31",
            summary = "Correctif du compteur de bases.",
            itemResIds = listOf(R.string.appstrings_release_v2042_database_count)
        ),
        ChangelogMilestone(
            versionName = "2.0.41",
            releaseDate = "2026-08-31",
            summary = "Lisibilite, bases et Android Auto.",
            itemResIds = listOf(R.string.appstrings_release_v2041_accessible_themes, R.string.appstrings_release_v2041_theme_colors, R.string.appstrings_release_v2041_database_banner, R.string.appstrings_release_v2041_android_auto)
        ),
        ChangelogMilestone(
            versionName = "2.0.40",
            releaseDate = "2026-08-31",
            summary = "Statistiques de zones, filtres et Android Auto.",
            itemResIds = listOf(R.string.appstrings_release_v2040_city_stats, R.string.appstrings_release_v2040_map_filters, R.string.appstrings_release_v2040_android_auto)
        ),
        ChangelogMilestone(
            versionName = "2.0.39",
            releaseDate = "2026-08-31",
            summary = "Amelioration d'Android Auto et des bases eNB.",
            itemResIds = listOf(R.string.appstrings_release_v2039_android_auto, R.string.appstrings_release_v2039_enb_operator_counts, R.string.appstrings_release_v2039_onboarding_database_download)
        ),
        ChangelogMilestone(
            versionName = "2.0.38",
            releaseDate = "2026-08-30",
            summary = "Referentiel des frequences et trajets.",
            itemResIds = listOf(R.string.appstrings_release_v2038_frequency_reference, R.string.appstrings_release_v2038_trip_import, R.string.appstrings_release_v2038_map_readability, R.string.appstrings_release_v2038_page_customization, R.string.appstrings_release_v2038_logo_theme)
        ),
        ChangelogMilestone(
            versionName = "2.0.37",
            releaseDate = "2026-08-29",
            summary = "Ajout des sites masques.",
            itemResIds = listOf(R.string.appstrings_release_v2037_hidden_sites, R.string.appstrings_release_v2037_hidden_sites_scope, R.string.appstrings_release_v2037_hidden_sites_backup)
        ),
        ChangelogMilestone(
            versionName = "2.0.36",
            releaseDate = "2026-08-28",
            summary = "Amelioration des statuts et du partage.",
            itemResIds = listOf(R.string.appstrings_release_v2036_frequency_grid, R.string.appstrings_release_v2036_database_banner, R.string.appstrings_release_v2036_status_details, R.string.appstrings_release_v2036_global_outages, R.string.appstrings_release_v2036_share_export)
        ),
        ChangelogMilestone(
            versionName = "2.0.35",
            releaseDate = "2026-08-28",
            summary = "Mise a jour des bases et statuts de site.",
            itemResIds = listOf(R.string.appstrings_release_v2035_database_queue, R.string.appstrings_release_v2035_database_servers, R.string.appstrings_release_v2035_site_status_lines, R.string.appstrings_release_v2035_status_uncertainty, R.string.appstrings_release_v2035_operation_pause)
        ),
        ChangelogMilestone(
            versionName = "2.0.34",
            releaseDate = "2026-08-26",
            summary = "Mise a jour des bases et generation locale detaillee.",
            itemResIds = listOf(R.string.appstrings_release_v2034_database_updates, R.string.appstrings_release_v2034_local_build_progress, R.string.appstrings_release_v2034_database_storage)
        ),
        ChangelogMilestone(
            versionName = "2.0.33",
            releaseDate = "2026-08-17",
            summary = "Sauvegarde des donnees et photos a l'arrivee d'une etape.",
            itemResIds = listOf(R.string.appstrings_release_v2033_backup, R.string.appstrings_release_v2033_backup_additive, R.string.appstrings_release_v2033_backup_preview, R.string.appstrings_release_v2033_trip_arrival)
        ),
        ChangelogMilestone(
            versionName = "2.0.32",
            releaseDate = "2026-08-13",
            summary = "Journal des notifications et choix d'itineraire.",
            itemResIds = listOf(R.string.appstrings_release_v2032_notification_history, R.string.appstrings_release_v2032_notification_not_shown, R.string.appstrings_release_v2032_routing_choice)
        ),
        ChangelogMilestone(
            versionName = "2.0.31",
            releaseDate = "2026-08-13",
            summary = "Suivi du site le plus proche filtre comme la carte.",
            itemResIds = listOf(R.string.appstrings_release_v2031_nearest_filters, R.string.appstrings_release_v2031_nearest_refresh, R.string.appstrings_release_v2031_measure_search)
        ),
        ChangelogMilestone(
            versionName = "2.0.30",
            releaseDate = "2026-08-13",
            summary = "Repere de suivi ancre sur les boutons de zoom.",
            itemResIds = listOf(R.string.appstrings_release_v2030_marker_anchor, R.string.appstrings_release_v2030_nav_zoom, R.string.appstrings_release_v2030_no_jump)
        ),
        ChangelogMilestone(
            versionName = "2.0.29",
            releaseDate = "2026-08-13",
            summary = "Temps restant sur le rythme reel et main rendue a la carte.",
            itemResIds = listOf(R.string.appstrings_release_v2029_eta_real_pace, R.string.appstrings_release_v2029_camera_release, R.string.appstrings_release_v2029_compass_hidden, R.string.appstrings_release_v2029_measure_hint)
        ),
        ChangelogMilestone(
            versionName = "2.0.28",
            releaseDate = "2026-08-13",
            summary = "Cadrage de navigation et trajet d'approche.",
            itemResIds = listOf(R.string.appstrings_release_v2028_nav_camera, R.string.appstrings_release_v2028_nav_no_spin, R.string.appstrings_release_v2028_approach_route, R.string.appstrings_release_v2028_measure_first_point)
        ),
        ChangelogMilestone(
            versionName = "2.0.27",
            releaseDate = "2026-08-13",
            summary = "Signalement des photos communautaires.",
            itemResIds = listOf(R.string.appstrings_release_v2027_photo_report, R.string.appstrings_release_v2027_photo_report_honest, R.string.appstrings_release_v2027_photo_reports_page, R.string.appstrings_release_v2027_trip_save_prompt)
        ),
        ChangelogMilestone(
            versionName = "2.0.26",
            releaseDate = "2026-08-12",
            isMajor = true,
            badge = MilestoneBadge.MAJOR,
            summary = "Planificateur de trajet.",
            itemResIds = listOf(R.string.appstrings_release_v2026_trip_planner, R.string.appstrings_release_v2026_trip_steps, R.string.appstrings_release_v2026_trip_follow, R.string.appstrings_release_v2026_trip_reminders, R.string.appstrings_release_v2026_trip_export)
        ),
        ChangelogMilestone(
            versionName = "2.0.25",
            releaseDate = "2026-08-11",
            summary = "Sites tout juste declares.",
            itemResIds = listOf(R.string.appstrings_release_v2025_announced_banner, R.string.appstrings_release_v2025_announced_frequencies)
        ),
        ChangelogMilestone(
            versionName = "2.0.24",
            releaseDate = "2026-08-11",
            summary = "Suggestions de recherche et case « ? » des services.",
            itemResIds = listOf(R.string.appstrings_release_v2024_search_suggestions, R.string.appstrings_release_v2024_search_accents, R.string.appstrings_release_v2024_admin_area_no_limit, R.string.appstrings_release_v2024_route_searching, R.string.appstrings_release_v2024_status_uncertain)
        ),
        ChangelogMilestone(
            versionName = "2.0.23",
            releaseDate = "2026-08-11",
            summary = "Finitions de la carte : boussole, mesure et zones.",
            itemResIds = listOf(R.string.appstrings_release_v2023_compass_recenter, R.string.appstrings_release_v2023_search_releases_tracking, R.string.appstrings_release_v2023_measure_drawer, R.string.appstrings_release_v2023_route_icon, R.string.appstrings_release_v2023_area_mask)
        ),
        ChangelogMilestone(
            versionName = "2.0.22",
            releaseDate = "2026-08-10",
            summary = "Mesure : distance totale et suivi des routes.",
            itemResIds = listOf(R.string.appstrings_release_v2022_measure_total, R.string.appstrings_release_v2022_measure_follow_roads)
        ),
        ChangelogMilestone(
            versionName = "2.0.21",
            releaseDate = "2026-08-10",
            summary = "Recherche par departement, zoom de localisation et sources de donnees.",
            itemResIds = listOf(R.string.appstrings_release_v2021_search_admin_areas, R.string.appstrings_release_v2021_location_zoom, R.string.appstrings_release_v2021_compass_follow, R.string.appstrings_release_v2021_about_sources)
        ),
        ChangelogMilestone(
            versionName = "2.0.20",
            releaseDate = "2026-08-09",
            summary = "Technologies hors service et historique de tout ce qui sort de l'app.",
            itemResIds = listOf(R.string.appstrings_release_v2020_outage_tech_table, R.string.appstrings_release_v2020_share_history_full, R.string.appstrings_release_v2020_share_history_filter)
        ),
        ChangelogMilestone(
            versionName = "2.0.19",
            releaseDate = "2026-08-09",
            summary = "Relevé des pannes a la demande et base en ligne detaillee.",
            itemResIds = listOf(R.string.appstrings_release_v2019_outage_rebuild, R.string.appstrings_release_v2019_live_db_about, R.string.appstrings_release_v2019_about_refresh, R.string.appstrings_release_v2019_local_mode_renamed)
        ),
        ChangelogMilestone(
            versionName = "2.0.18",
            releaseDate = "2026-08-09",
            summary = "Rotation manuelle des photos et rayon a proximite par paliers.",
            itemResIds = listOf(R.string.appstrings_release_v2018_photo_rotate, R.string.appstrings_release_v2018_nearby_radius, R.string.appstrings_release_v2018_about_scrolling)
        ),
        ChangelogMilestone(
            versionName = "2.0.17",
            releaseDate = "2026-08-09",
            summary = "Affichage fractionne decide sur la taille de la fenetre.",
            itemResIds = listOf(R.string.appstrings_release_v2017_split_auto, R.string.appstrings_release_v2017_split_all_devices, R.string.appstrings_release_v2017_nav_style_removed)
        ),
        ChangelogMilestone(
            versionName = "2.0.16",
            releaseDate = "2026-08-09",
            summary = "Partage d'une station pagine et photos toujours droites.",
            itemResIds = listOf(R.string.appstrings_release_v2016_share_frequency_pages, R.string.appstrings_release_v2016_share_many_bands_hint, R.string.appstrings_release_v2016_photo_orientation)
        ),
        ChangelogMilestone(
            versionName = "2.0.15",
            releaseDate = "2026-08-08",
            summary = "Historique des partages de carte et credits du fond.",
            itemResIds = listOf(R.string.appstrings_release_v2015_share_history_map, R.string.appstrings_release_v2015_share_history_reopen, R.string.appstrings_release_v2015_map_attribution, R.string.appstrings_release_v2015_nearby_no_radius, R.string.appstrings_release_v2015_low_power_follow, R.string.appstrings_release_v2015_outage_none_declared)
        ),
        ChangelogMilestone(
            versionName = "2.0.14",
            releaseDate = "2026-08-08",
            summary = "Section « Pages », repère GPS fluide et génération locale sur budgets mesurés.",
            itemResIds = listOf(R.string.appstrings_release_v2014_smooth_location, R.string.appstrings_release_v2014_announced_bands, R.string.appstrings_release_v2014_azimuth_placeholder, R.string.appstrings_release_v2014_pages_section, R.string.appstrings_release_v2014_pages_search, R.string.appstrings_release_v2014_local_build_budgets, R.string.appstrings_release_v2014_local_build_cost, R.string.appstrings_release_v2014_local_build_announced, R.string.appstrings_release_v2014_local_build_speed)
        ),
        ChangelogMilestone(
            versionName = "2.0.13",
            releaseDate = "2026-08-07",
            summary = "Stabilité du chargement et initialisation des services",
            directItems = listOf(
                "Sécurisation des vérifications de version de base au démarrage",
                "Stabilité accrue sur les appareils à ressources limitées"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.12",
            releaseDate = "2026-08-07",
            summary = "Correction du crash au demarrage.",
            itemResIds = listOf(R.string.appstrings_release_v2012_startup_crash)
        ),
        ChangelogMilestone(
            versionName = "2.0.11",
            releaseDate = "2026-08-07",
            summary = "Correctif d'initialisation de la base locale de secours",
            directItems = listOf(
                "Résolution des blocages lors de la première ouverture hors connexion",
                "Optimisation des requêtes SQLite au lancement"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.10",
            releaseDate = "2026-08-07",
            summary = "Ajustements de robustesse au démarrage",
            directItems = listOf(
                "Prévention des fermetures inopinées sur configurations spécifiques",
                "Fiabilisation de la lecture des préférences utilisateur"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.9",
            releaseDate = "2026-08-06",
            summary = "Ajustements de navigation sur fond satellite",
            directItems = listOf(
                "Fluidification des zooms rapides en vue satellite",
                "Amélioration de la netteté des tuiles aériennes"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.7",
            releaseDate = "2026-08-06",
            summary = "Stabilisation des fonds de carte et contrôles de pannes",
            directItems = listOf(
                "Gestion optimisée des erreurs de chargement réseau pour les tuiles",
                "Ajustement des compteurs de sites en panne sur la carte"
            )
        ),
        ChangelogMilestone(
            versionName = "2.0.6",
            releaseDate = "2026-08-04",
            summary = "Nouveau fond satellite et choix de mode à l'accueil",
            itemResIds = listOf(R.string.appstrings_release_v206_satellite, R.string.appstrings_release_v206_onboarding_display_mode, R.string.appstrings_release_v206_onboarding_local_mode, R.string.appstrings_release_v206_local_mode_coherence, R.string.appstrings_release_v206_max_autonomy_partial, R.string.appstrings_release_v206_outage_controls)
        ),
        ChangelogMilestone(
            versionName = "2.0.5",
            releaseDate = "2026-08-03",
            summary = "Compteurs d'antennes et régénération locale",
            itemResIds = listOf(R.string.appstrings_release_v205_db_row_counts, R.string.appstrings_release_v205_db_rebuild_offer, R.string.appstrings_release_v205_local_mode_db, R.string.appstrings_release_v205_home_long_press)
        ),
        ChangelogMilestone(
            versionName = "2.0.4",
            releaseDate = "2026-08-02",
            isMajor = true,
            badge = MilestoneBadge.MAJOR,
            summary = "Statistiques par département et technologies",
            itemResIds = listOf(R.string.appstrings_release_v204_department_stats, R.string.appstrings_release_v204_department_operators, R.string.appstrings_release_v204_department_current, R.string.appstrings_release_v204_department_source)
        ),
        ChangelogMilestone(
            versionName = "2.0.3",
            releaseDate = "2026-08-01",
            summary = "Cap et hauteur dissociés",
            itemResIds = listOf(R.string.appstrings_release_v203_bearing_height_split, R.string.appstrings_release_v203_bearing_height_migration)
        ),
        ChangelogMilestone(
            versionName = "2.0.2",
            releaseDate = "2026-07-31",
            summary = "Spectre et largeur de bande distingués",
            itemResIds = listOf(R.string.appstrings_release_v202_bandwidth_vs_spectrum, R.string.appstrings_release_v202_spectrum_column, R.string.appstrings_release_v202_bandwidth_warning, R.string.appstrings_release_v202_nonbreaking_frequencies, R.string.appstrings_release_v202_embedded_blocks_panel, R.string.appstrings_release_v202_share_spectrum)
        ),
        ChangelogMilestone(
            versionName = "2.0.0",
            releaseDate = "2026-07-29",
            isMajor = true,
            badge = MilestoneBadge.PLAY_STORE,
            summary = "Arrivée sur Google Play et bascule serveur miroir",
            itemResIds = listOf(R.string.appstrings_release_v20_play_store, R.string.appstrings_release_v20_api_mirror, R.string.appstrings_release_v20_api_choice, R.string.appstrings_release_v20_outage_card, R.string.appstrings_release_v20_outage_local_copy, R.string.appstrings_release_v20_outage_errors, R.string.appstrings_release_v20_db_generating_banner, R.string.appstrings_release_v20_debug_log, R.string.appstrings_release_v20_diagnostic_server, R.string.appstrings_release_v20_bg_location_disclosure)
        ),
        ChangelogMilestone(
            versionName = "1.9.9.6.6",
            releaseDate = "2026-07-28",
            isMajor = true,
            badge = MilestoneBadge.MAJOR,
            summary = "Identifiants réseau eNB/gNB et nouveau mode simplifié",
            itemResIds = listOf(R.string.appstrings_release_v1966_simple_mode, R.string.appstrings_release_v1966_simple_mode_banner, R.string.appstrings_release_v1966_notifications_master, R.string.appstrings_release_v1966_live_without_notif, R.string.appstrings_release_v1966_onboarding_notifications, R.string.appstrings_release_v1966_page_customization_discovery, R.string.appstrings_release_v1966_outage_source_merged, R.string.appstrings_release_v1966_operators_actions)
        ),
        ChangelogMilestone(
            versionName = "1.9.9.6.5",
            releaseDate = "2026-07-14",
            summary = "Génération locale des pannes réseau et écran source dédié",
            itemResIds = listOf(R.string.appstrings_release_v1965_outage_local_source, R.string.appstrings_release_v1965_outage_generation)
        ),
        ChangelogMilestone(
            versionName = "1.9.9.6.4",
            releaseDate = "2026-07-13",
            summary = "Filtres carte par défaut et durées de traitement des bases",
            itemResIds = listOf(R.string.appstrings_release_v1964_map_filters_defaults, R.string.appstrings_release_v1964_db_timings)
        ),
        ChangelogMilestone(
            versionName = "1.9.9.6.3",
            releaseDate = "2026-07-13",
            summary = "Catalogue embarqué des cartes hors-ligne et provenance des bases",
            itemResIds = listOf(R.string.appstrings_release_v1963_db_provenance, R.string.appstrings_release_v1963_offline_maps_catalog, R.string.appstrings_release_v1963_site_panel_table)
        ),
        ChangelogMilestone(
            versionName = "1.9.9.6.2",
            releaseDate = "2026-07-07",
            summary = "Photos favorites et notifications d'envoi enrichies",
            itemResIds = listOf(R.string.appstrings_release_v1962_favorite_photos_page, R.string.appstrings_release_v1962_favorite_star, R.string.appstrings_release_v1962_measure_delete_mode, R.string.appstrings_release_v1962_upload_notification)
        ),
        ChangelogMilestone(
            versionName = "1.9.9.6.1",
            releaseDate = "2026-07-06",
            summary = "Sélecteur de supports superposés et bannière de localisation",
            itemResIds = listOf(R.string.appstrings_release_v1961_location_banner, R.string.appstrings_release_v1961_support_picker, R.string.appstrings_release_v1961_upload_plurals, R.string.appstrings_release_v1961_upload_support_select)
        ),
        ChangelogMilestone(
            versionName = "1.9.9.6",
            releaseDate = "2026-07-03",
            summary = "Conditions d'utilisation, annulation et indexation SQLite",
            itemResIds = listOf(R.string.appstrings_release_v196_terms_screen, R.string.appstrings_release_v196_cancel_downloads, R.string.appstrings_release_v196_cancel_uploads, R.string.appstrings_release_v196_db_indexes, R.string.appstrings_release_v196_baseline_profile)
        ),
        ChangelogMilestone(
            versionName = "1.9.9.5.9",
            releaseDate = "2026-06-30",
            summary = "Profils de préférences, widgets et optimisations de carte",
            directItems = listOf(
                "Améliorations de l'interface et personnalisation avancée des réglages",
                "Stabilité des connexions et suivi cartographique"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.5.8",
            releaseDate = "2026-06-18",
            summary = "Profils de préférences, widgets et optimisations de carte",
            directItems = listOf(
                "Améliorations de l'interface et personnalisation avancée des réglages",
                "Stabilité des connexions et suivi cartographique"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.5.7",
            releaseDate = "2026-06-15",
            summary = "Profils de préférences, widgets et optimisations de carte",
            directItems = listOf(
                "Améliorations de l'interface et personnalisation avancée des réglages",
                "Stabilité des connexions et suivi cartographique"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.5.6",
            releaseDate = "2026-06-14",
            summary = "Profils de préférences, widgets et optimisations de carte",
            directItems = listOf(
                "Améliorations de l'interface et personnalisation avancée des réglages",
                "Stabilité des connexions et suivi cartographique"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.5.5",
            releaseDate = "2026-06-11",
            summary = "Profils de préférences, widgets et optimisations de carte",
            directItems = listOf(
                "Améliorations de l'interface et personnalisation avancée des réglages",
                "Stabilité des connexions et suivi cartographique"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.5.4",
            releaseDate = "2026-06-09",
            summary = "Profils de préférences, widgets et optimisations de carte",
            directItems = listOf(
                "Améliorations de l'interface et personnalisation avancée des réglages",
                "Stabilité des connexions et suivi cartographique"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.5.3",
            releaseDate = "2026-06-09",
            summary = "Profils de préférences, widgets et optimisations de carte",
            directItems = listOf(
                "Améliorations de l'interface et personnalisation avancée des réglages",
                "Stabilité des connexions et suivi cartographique"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.5.2",
            releaseDate = "2026-06-07",
            summary = "Profils de préférences, widgets et optimisations de carte",
            directItems = listOf(
                "Améliorations de l'interface et personnalisation avancée des réglages",
                "Stabilité des connexions et suivi cartographique"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.5.1",
            releaseDate = "2026-06-07",
            summary = "Profils de préférences, widgets et optimisations de carte",
            directItems = listOf(
                "Améliorations de l'interface et personnalisation avancée des réglages",
                "Stabilité des connexions et suivi cartographique"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.5",
            releaseDate = "2026-06-03",
            isMajor = true,
            badge = MilestoneBadge.MAJOR,
            summary = "Règle de mesure avancée sur la carte, identifiant panneau AER_ID et couverture Nominatim",
            directItems = listOf(
                "Mesure de distance enrichie avec segments successifs et cumul en mètres ou pieds",
                "Prise en charge de l'identifiant panneau d'antenne (AER_ID) avec copie en un clic",
                "Couverture officielle étendue pour la recherche géographique Nominatim"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.4.9",
            releaseDate = "2026-06-02",
            summary = "Manifeste de téléchargement ECDSA, zoom photos et speedtests",
            directItems = listOf(
                "Sécurisation des vérifications d'intégrité des bases",
                "Améliorations des visualisations photos et tests de débit"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.4.8",
            releaseDate = "2026-06-01",
            summary = "Manifeste de téléchargement ECDSA, zoom photos et speedtests",
            directItems = listOf(
                "Sécurisation des vérifications d'intégrité des bases",
                "Améliorations des visualisations photos et tests de débit"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.4.7",
            releaseDate = "2026-05-31",
            summary = "Manifeste de téléchargement ECDSA, zoom photos et speedtests",
            directItems = listOf(
                "Sécurisation des vérifications d'intégrité des bases",
                "Améliorations des visualisations photos et tests de débit"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.4.6",
            releaseDate = "2026-05-31",
            summary = "Manifeste de téléchargement ECDSA, zoom photos et speedtests",
            directItems = listOf(
                "Sécurisation des vérifications d'intégrité des bases",
                "Améliorations des visualisations photos et tests de débit"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.4.5",
            releaseDate = "2026-05-31",
            summary = "Manifeste de téléchargement ECDSA, zoom photos et speedtests",
            directItems = listOf(
                "Sécurisation des vérifications d'intégrité des bases",
                "Améliorations des visualisations photos et tests de débit"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.4.4",
            releaseDate = "2026-05-31",
            summary = "Manifeste de téléchargement ECDSA, zoom photos et speedtests",
            directItems = listOf(
                "Sécurisation des vérifications d'intégrité des bases",
                "Améliorations des visualisations photos et tests de débit"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.4.3",
            releaseDate = "2026-05-27",
            summary = "Manifeste de téléchargement ECDSA, zoom photos et speedtests",
            directItems = listOf(
                "Sécurisation des vérifications d'intégrité des bases",
                "Améliorations des visualisations photos et tests de débit"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.4.2",
            releaseDate = "2026-05-26",
            summary = "Ajout d’un manifeste de téléchargement signé ECDSA via DownloadManifestVerifier, utilisé pour la base ANFR et le catalogue des cartes offline. Vérification renforcée des téléchargements: URL officielle HTTPS, SHA-256 obligatoire, taille attendue, limite maximale, schéma/pays/nom de DB validés. Cartes offline: rejet des entrées sans hash, contrôle de dépassement de taille pendant le téléchargement, nettoyage en cas d’annulation. Sécurité externe: URLs de mise à jour app et d’annonces remote limitées aux domaines officiels. SignalQuest: ajout d’un token d’upload demandé avant l’envoi photo et transmis via header. Release: version 1.9.9.4.2, minification release activée, règles ProGuard ajoutées pour Retrofit/Gson/Room/Android Auto. Tests ajoutés/renforcés pour manifeste signé, DB downloader, URLs officielles, validation cartes et règles d’upload.",
            directItems = listOf(
                "Ajout d’un manifeste de téléchargement signé ECDSA via DownloadManifestVerifier, utilisé pour la base ANFR et le catalogue des cartes offline. Vérification renforcée des téléchargements: URL officielle HTTPS, SHA-256 obligatoire, taille attendue, limite maximale, schéma/pays/nom de DB validés. Cartes offline: rejet des entrées sans hash, contrôle de dépassement de taille pendant le téléchargement, nettoyage en cas d’annulation. Sécurité externe: URLs de mise à jour app et d’annonces remote limitées aux domaines officiels. SignalQuest: ajout d’un token d’upload demandé avant l’envoi photo et transmis via header. Release: version 1.9.9.4.2, minification release activée, règles ProGuard ajoutées pour Retrofit/Gson/Room/Android Auto. Tests ajoutés/renforcés pour manifeste signé, DB downloader, URLs officielles, validation cartes et règles d’upload."
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.4.1",
            releaseDate = "2026-05-26",
            summary = "Migration toolchain: Gradle 9.4.1, AGP 9.2.1, Kotlin 2.3.21, compileSdk/targetSdk 37, version app 1.9.9.4.1, dépendances déplacées/centralisées dans le version catalog.",
            directItems = listOf(
                "Migration toolchain: Gradle 9.4.1, AGP 9.2.1, Kotlin 2.3.21, compileSdk/targetSdk 37, version app 1.9.9.4.1, dépendances déplacées/centralisées dans le version catalog."
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.4",
            releaseDate = "2026-05-26",
            summary = "Sécurisation cryptographique ECDSA des manifestes et protection ProGuard",
            directItems = listOf(
                "Manifestes de téléchargement signés ECDSA pour les bases de données et les cartes hors-ligne",
                "Sécurisation des vérifications SHA-256 et isolation réseau",
                "Règles ProGuard et minification pour la variante release"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.3.9",
            releaseDate = "2026-05-25",
            summary = "Historique SignalQuest, logos d'application et multilingue",
            directItems = listOf(
                "Gestion des photos envoyées et affichage des métadonnées",
                "Traductions et personnalisation des icônes d'accueil"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.3.8",
            releaseDate = "2026-05-24",
            summary = "Historique SignalQuest, logos d'application et multilingue",
            directItems = listOf(
                "Gestion des photos envoyées et affichage des métadonnées",
                "Traductions et personnalisation des icônes d'accueil"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.3.7",
            releaseDate = "2026-05-20",
            summary = "Ajout des notes de version de la 1.9.9.3.7",
            directItems = listOf(
                "Ajout des notes de version de la 1.9.9.3.7"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.3.6",
            releaseDate = "2026-05-18",
            summary = "Historique SignalQuest, logos d'application et multilingue",
            directItems = listOf(
                "Gestion des photos envoyées et affichage des métadonnées",
                "Traductions et personnalisation des icônes d'accueil"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.3.5",
            releaseDate = "2026-05-18",
            summary = "Historique SignalQuest, logos d'application et multilingue",
            directItems = listOf(
                "Gestion des photos envoyées et affichage des métadonnées",
                "Traductions et personnalisation des icônes d'accueil"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.3.4",
            releaseDate = "2026-05-18",
            summary = "Historique SignalQuest, logos d'application et multilingue",
            directItems = listOf(
                "Gestion des photos envoyées et affichage des métadonnées",
                "Traductions et personnalisation des icônes d'accueil"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.3.3",
            releaseDate = "2026-05-17",
            summary = "Historique SignalQuest, logos d'application et multilingue",
            directItems = listOf(
                "Gestion des photos envoyées et affichage des métadonnées",
                "Traductions et personnalisation des icônes d'accueil"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.3.2",
            releaseDate = "2026-05-17",
            summary = "Historique SignalQuest, logos d'application et multilingue",
            directItems = listOf(
                "Gestion des photos envoyées et affichage des métadonnées",
                "Traductions et personnalisation des icônes d'accueil"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.3.1",
            releaseDate = "2026-05-16",
            summary = "Historique SignalQuest, logos d'application et multilingue",
            directItems = listOf(
                "Gestion des photos envoyées et affichage des métadonnées",
                "Traductions et personnalisation des icônes d'accueil"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.3",
            releaseDate = "2026-05-18",
            summary = "Support multilingue (italien, allemand, espagnol) et photos de site arrondies",
            directItems = listOf(
                "Ajout de l'italien, de l'allemand et de l'espagnol dans toute l'application",
                "Rendu avec coins arrondis pour les photos de site dans le suivi live"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.2.9",
            releaseDate = "2026-05-15",
            summary = "Chartes graphiques opérateurs et intégration Outre-mer",
            directItems = listOf(
                "Couleurs officielles des opérateurs métropolitains et ultramarins",
                "Optimisation des requêtes de base de données"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.2.8",
            releaseDate = "2026-05-15",
            summary = "Chartes graphiques opérateurs et intégration Outre-mer",
            directItems = listOf(
                "Couleurs officielles des opérateurs métropolitains et ultramarins",
                "Optimisation des requêtes de base de données"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.2.7",
            releaseDate = "2026-05-14",
            summary = "Chartes graphiques opérateurs et intégration Outre-mer",
            directItems = listOf(
                "Couleurs officielles des opérateurs métropolitains et ultramarins",
                "Optimisation des requêtes de base de données"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.2.6",
            releaseDate = "2026-05-13",
            summary = "Chartes graphiques opérateurs et intégration Outre-mer",
            directItems = listOf(
                "Couleurs officielles des opérateurs métropolitains et ultramarins",
                "Optimisation des requêtes de base de données"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.2.5",
            releaseDate = "2026-05-13",
            summary = "Chartes graphiques opérateurs et intégration Outre-mer",
            directItems = listOf(
                "Couleurs officielles des opérateurs métropolitains et ultramarins",
                "Optimisation des requêtes de base de données"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.2.4",
            releaseDate = "2026-05-12",
            summary = "Chartes graphiques opérateurs et intégration Outre-mer",
            directItems = listOf(
                "Couleurs officielles des opérateurs métropolitains et ultramarins",
                "Optimisation des requêtes de base de données"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.2.3",
            releaseDate = "2026-05-10",
            summary = "Chartes graphiques opérateurs et intégration Outre-mer",
            directItems = listOf(
                "Couleurs officielles des opérateurs métropolitains et ultramarins",
                "Optimisation des requêtes de base de données"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.2.2",
            releaseDate = "2026-05-10",
            summary = "Chartes graphiques opérateurs et intégration Outre-mer",
            directItems = listOf(
                "Couleurs officielles des opérateurs métropolitains et ultramarins",
                "Optimisation des requêtes de base de données"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.2.1",
            releaseDate = "2026-05-10",
            summary = "Chartes graphiques opérateurs et intégration Outre-mer",
            directItems = listOf(
                "Couleurs officielles des opérateurs métropolitains et ultramarins",
                "Optimisation des requêtes de base de données"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.2",
            releaseDate = "2026-05-10",
            summary = "Chartes graphiques opérateurs et intégration Outre-mer",
            directItems = listOf(
                "Couleurs officielles des opérateurs métropolitains et ultramarins",
                "Optimisation des requêtes de base de données"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.1.9",
            releaseDate = "2026-05-09",
            summary = "Refonte Material You 3 Expressive, Now Bar et notifications",
            directItems = listOf(
                "Design Expressive moderne et animations fluides",
                "Suivi actif dans la Now Bar et notifications promues"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.1.8",
            releaseDate = "2026-05-09",
            summary = "Refonte Material You 3 Expressive, Now Bar et notifications",
            directItems = listOf(
                "Design Expressive moderne et animations fluides",
                "Suivi actif dans la Now Bar et notifications promues"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.1.7",
            releaseDate = "2026-05-08",
            summary = "Refonte Material You 3 Expressive, Now Bar et notifications",
            directItems = listOf(
                "Design Expressive moderne et animations fluides",
                "Suivi actif dans la Now Bar et notifications promues"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.1.6",
            releaseDate = "2026-05-08",
            summary = "Refonte Material You 3 Expressive, Now Bar et notifications",
            directItems = listOf(
                "Design Expressive moderne et animations fluides",
                "Suivi actif dans la Now Bar et notifications promues"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.1.5",
            releaseDate = "2026-05-07",
            summary = "Refonte Material You 3 Expressive, Now Bar et notifications",
            directItems = listOf(
                "Design Expressive moderne et animations fluides",
                "Suivi actif dans la Now Bar et notifications promues"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.1.4",
            releaseDate = "2026-05-07",
            summary = "Refonte Material You 3 Expressive, Now Bar et notifications",
            directItems = listOf(
                "Design Expressive moderne et animations fluides",
                "Suivi actif dans la Now Bar et notifications promues"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.1.3",
            releaseDate = "2026-05-06",
            summary = "Refonte Material You 3 Expressive, Now Bar et notifications",
            directItems = listOf(
                "Design Expressive moderne et animations fluides",
                "Suivi actif dans la Now Bar et notifications promues"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.1.2",
            releaseDate = "2026-05-03",
            summary = "Refonte Material You 3 Expressive, Now Bar et notifications",
            directItems = listOf(
                "Design Expressive moderne et animations fluides",
                "Suivi actif dans la Now Bar et notifications promues"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.1.1",
            releaseDate = "2026-05-02",
            summary = "Refonte Material You 3 Expressive, Now Bar et notifications",
            directItems = listOf(
                "Design Expressive moderne et animations fluides",
                "Suivi actif dans la Now Bar et notifications promues"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9",
            releaseDate = "2026-04-29",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.9.0",
            releaseDate = "2026-05-15",
            summary = "Support des opérateurs d'Outre-mer et amélioration des statistiques",
            directItems = listOf(
                "Intégration de Free Caraïbe, Telco OI, SRR et Outremer Telecom",
                "Logos, couleurs et spectres adaptés aux territoires ultramarins"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.8.9",
            releaseDate = "2026-04-28",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.8.8",
            releaseDate = "2026-04-17",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.8.7",
            releaseDate = "2026-04-17",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.8.6",
            releaseDate = "2026-04-17",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.8.5",
            releaseDate = "2026-04-16",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.8.4",
            releaseDate = "2026-04-15",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.8.3",
            releaseDate = "2026-04-13",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.8.2",
            releaseDate = "2026-04-13",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.8.1",
            releaseDate = "2026-04-10",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.8",
            releaseDate = "2026-04-10",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.7.9",
            releaseDate = "2026-04-10",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.7.8",
            releaseDate = "2026-04-06",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.7.7",
            releaseDate = "2026-04-06",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.7.6",
            releaseDate = "2026-04-06",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.7.5",
            releaseDate = "2026-04-06",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.7.4",
            releaseDate = "2026-04-04",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.7.3",
            releaseDate = "2026-04-04",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.7.2",
            releaseDate = "2026-04-04",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.7.1",
            releaseDate = "2026-04-02",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.7",
            releaseDate = "2026-04-02",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.6.9",
            releaseDate = "2026-04-02",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.6.8",
            releaseDate = "2026-04-02",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.6.7",
            releaseDate = "2026-04-01",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.6.6",
            releaseDate = "2026-04-01",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.6.5",
            releaseDate = "2026-03-31",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.6.4",
            releaseDate = "2026-03-29",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.6.3",
            releaseDate = "2026-03-29",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.6.2",
            releaseDate = "2026-03-29",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.6.1",
            releaseDate = "2026-03-28",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.6",
            releaseDate = "2026-03-28",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.5",
            releaseDate = "2026-03-26",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.4",
            releaseDate = "2026-03-26",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.3",
            releaseDate = "2026-03-25",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.2",
            releaseDate = "2026-03-25",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.1",
            releaseDate = "2026-03-25",
            summary = "Fiches techniques des antennes et état opérationnel des émetteurs",
            directItems = listOf(
                "Visualisation des sites en service et en panne",
                "Affichage détaillé des fréquences et azimuts"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9.0",
            releaseDate = "2026-05-02",
            isMajor = true,
            badge = MilestoneBadge.MAJOR,
            summary = "Interface Material You 3 Expressive, suivi Samsung Now Bar et speedtests",
            directItems = listOf(
                "Nouveau design Material You 3 Expressive avec animations et thèmes dynamiques",
                "Intégration native dans la Now Bar des appareils Samsung One UI",
                "Affichage des records de débit Speedtest sur les fiches de sites"
            )
        ),
        ChangelogMilestone(
            versionName = "1.9",
            releaseDate = "2026-03-24",
            summary = "Mise à jour et améliorations de GeoTower 1.9",
            directItems = listOf(
                "Optimisations de performances et correctifs de stabilité"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.9",
            releaseDate = "2026-03-21",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.8.3",
            releaseDate = "2026-03-19",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.8.2",
            releaseDate = "2026-03-19",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.8.1",
            releaseDate = "2026-03-19",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.8",
            releaseDate = "2026-03-19",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.7.2",
            releaseDate = "2026-03-19",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.7.1",
            releaseDate = "2026-03-18",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.7",
            releaseDate = "2026-03-18",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.6",
            releaseDate = "2026-03-18",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.5",
            releaseDate = "2026-03-17",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.4",
            releaseDate = "2026-03-17",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.3",
            releaseDate = "2026-03-16",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.2",
            releaseDate = "2026-03-15",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8.1",
            releaseDate = "2026-03-15",
            summary = "Mesures de distance, modes satellites et calcul de couverture",
            directItems = listOf(
                "Outils de mesure géographique sur la carte",
                "Fonds satellites et calculs de portée d'antenne"
            )
        ),
        ChangelogMilestone(
            versionName = "1.8",
            releaseDate = "2026-03-15",
            summary = "Mise à jour et améliorations de GeoTower 1.8",
            directItems = listOf(
                "Optimisations de performances et correctifs de stabilité"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.9.9",
            releaseDate = "2026-03-15",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.9.8",
            releaseDate = "2026-03-13",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.9.7",
            releaseDate = "2026-03-13",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.9.6",
            releaseDate = "2026-03-13",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.9.5",
            releaseDate = "2026-03-12",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.9.4",
            releaseDate = "2026-03-12",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.9.3",
            releaseDate = "2026-03-11",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.9.2",
            releaseDate = "2026-03-11",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.9.1",
            releaseDate = "2026-03-10",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.9",
            releaseDate = "2026-03-10",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.8.9",
            releaseDate = "2026-03-10",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.8.8",
            releaseDate = "2026-03-09",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.8.7",
            releaseDate = "2026-03-09",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.8.6",
            releaseDate = "2026-03-09",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.8.5",
            releaseDate = "2026-03-09",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.8.4",
            releaseDate = "2026-03-08",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.8.3",
            releaseDate = "2026-03-08",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.8.2",
            releaseDate = "2026-03-07",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.8.1",
            releaseDate = "2026-03-07",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.8",
            releaseDate = "2026-03-07",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.7.9",
            releaseDate = "2026-03-07",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.7.8",
            releaseDate = "2026-03-07",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.7.7",
            releaseDate = "2026-03-05",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.7.6",
            releaseDate = "2026-03-04",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.7.5",
            releaseDate = "2026-03-04",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.7.4",
            releaseDate = "2026-03-01",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.7.3",
            releaseDate = "2026-03-01",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.7.2",
            releaseDate = "2026-02-27",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.7.1",
            releaseDate = "2026-02-27",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.7",
            releaseDate = "2026-02-26",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.6.2",
            releaseDate = "2026-02-26",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.6.1",
            releaseDate = "2026-02-25",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.6",
            releaseDate = "2026-02-25",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.5.1",
            releaseDate = "2026-02-24",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.5",
            releaseDate = "2026-02-23",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.4.3",
            releaseDate = "2026-02-22",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.4.2",
            releaseDate = "2026-02-22",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.4.1",
            releaseDate = "2026-02-22",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.4",
            releaseDate = "2026-02-22",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.3",
            releaseDate = "2026-02-21",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7.1",
            releaseDate = "2026-02-20",
            summary = "Recherche d'antennes relais, fiches supports et boussole d'orientation",
            directItems = listOf(
                "Localisation de l'antenne la plus proche en temps réel",
                "Orientation magnétique et détails techniques des émetteurs"
            )
        ),
        ChangelogMilestone(
            versionName = "1.7",
            releaseDate = "2026-02-19",
            summary = "Mise à jour et améliorations de GeoTower 1.7",
            directItems = listOf(
                "Optimisations de performances et correctifs de stabilité"
            )
        ),
        ChangelogMilestone(
            versionName = "1.6.1",
            releaseDate = "2026-02-19",
            summary = "Observatoire cartographique ANFR initial et navigation locale",
            directItems = listOf(
                "Première intégration des bases de données ANFR",
                "Affichage cartographique des stations relais mobiles"
            )
        ),
        ChangelogMilestone(
            versionName = "1.5.99",
            releaseDate = "2026-06-30",
            summary = "Points SignalQuest, couverture théorique et profils de préférences",
            itemResIds = listOf(R.string.appstrings_release_v1599_map_coverage_points, R.string.appstrings_release_v1599_map_theoretical_coverage, R.string.appstrings_release_v1599_map_history_slider, R.string.appstrings_release_v1599_settings_search, R.string.appstrings_release_v1599_settings_theme_button, R.string.appstrings_release_v1599_settings_diagnostic, R.string.appstrings_release_v1599_settings_battery_opt, R.string.appstrings_release_v1599_live_gps_accuracy, R.string.appstrings_release_v1599_profiles_rename, R.string.appstrings_release_v1599_profiles_import_preview, R.string.appstrings_release_v1599_profiles_export_selective, R.string.appstrings_release_v1599_profiles_changes_count, R.string.appstrings_release_v1599_elevation_obstacles, R.string.appstrings_release_v1599_share_radio_report, R.string.appstrings_release_v1599_share_site_pdf, R.string.appstrings_release_v1599_share_community_photos, R.string.appstrings_release_v1599_site_potential_outage, R.string.appstrings_release_v1599_site_cellmapper, R.string.appstrings_release_v1599_site_aer_id, R.string.appstrings_release_v1599_site_throughput_height)
        ),
        ChangelogMilestone(
            versionName = "1.5.2",
            releaseDate = "2026-02-19",
            summary = "Observatoire cartographique ANFR initial et navigation locale",
            directItems = listOf(
                "Première intégration des bases de données ANFR",
                "Affichage cartographique des stations relais mobiles"
            )
        ),
        ChangelogMilestone(
            versionName = "1.5.0",
            releaseDate = "2026-04-17",
            summary = "Statuts des sites (en service / en panne) et levée de limite de distance",
            directItems = listOf(
                "Visualisation en temps réel de l'état des émetteurs (en service, en panne)",
                "Suppression de la restriction de recherche limitée à 50 km"
            )
        ),
        ChangelogMilestone(
            versionName = "1.4",
            releaseDate = "2026-02-18",
            summary = "Observatoire cartographique ANFR initial et navigation locale",
            directItems = listOf(
                "Première intégration des bases de données ANFR",
                "Affichage cartographique des stations relais mobiles"
            )
        ),
        ChangelogMilestone(
            versionName = "1.3.1",
            releaseDate = "2026-02-16",
            summary = "Observatoire cartographique ANFR initial et navigation locale",
            directItems = listOf(
                "Première intégration des bases de données ANFR",
                "Affichage cartographique des stations relais mobiles"
            )
        ),
        ChangelogMilestone(
            versionName = "1.3",
            releaseDate = "2026-02-15",
            summary = "Observatoire cartographique ANFR initial et navigation locale",
            directItems = listOf(
                "Première intégration des bases de données ANFR",
                "Affichage cartographique des stations relais mobiles"
            )
        ),
        ChangelogMilestone(
            versionName = "1.2.0",
            releaseDate = "2026-04-13",
            summary = "Téléchargement et consultation des cartes hors-ligne",
            directItems = listOf(
                "Gestionnaire de packs cartographiques hors-ligne (IGN, OpenStreetMap)",
                "Navigation cartographique autonome sans connexion Internet"
            )
        ),
        ChangelogMilestone(
            versionName = "1.1.0",
            releaseDate = "2026-04-10",
            summary = "Notifications de suivi en direct et intégration système",
            directItems = listOf(
                "Service d'arrière-plan pour le suivi continu du pylône le plus proche",
                "Notification active permanente avec distance, azimut et détails de la station"
            )
        ),
        ChangelogMilestone(
            versionName = "1.0.0",
            releaseDate = "2026-04-06",
            isMajor = true,
            badge = MilestoneBadge.FOUNDATION,
            summary = "Lancement initial de GeoTower — Observatoire cartographique ANFR",
            directItems = listOf(
                "Carte interactive complète des stations relais mobiles de France métropolitaine",
                "Filtres par opérateur (Orange, SFR, Bouygues Telecom, Free Mobile)",
                "Fiches techniques des antennes et bandes de fréquences (2G, 3G, 4G, 5G)",
                "Boussole d'orientation vers l'émetteur le plus proche"
            )
        )
    )
    }
}
