package fr.geotower.utils

import android.content.SharedPreferences
import androidx.compose.runtime.MutableState
import java.util.concurrent.ConcurrentHashMap

/**
 * Snapshot des filtres carte « par défaut » choisis par l'utilisateur.
 *
 * Le bandeau « Filtres actifs » de la carte ne s'affiche que lorsque l'état courant
 * s'écarte de ce snapshot. Tant que l'utilisateur n'a rien configuré, chaque valeur
 * retombe sur le défaut d'usine → le bandeau se comporte exactement comme avant.
 *
 * Seuls les filtres qui pèsent sur le bandeau sont couverts (les azimuts et le
 * marqueur de localisation, qui n'y figurent jamais, sont volontairement exclus).
 *
 * Les valeurs sont persistées sous des clés préfixées [PREFIX] dans le même store que
 * les filtres courants ([PreferenceStores.APP]). Elles sont également suivies par
 * [PreferenceProfileManager] (préfixe visible) afin que chaque profil et chaque sauvegarde
 * conserve son propre jeu de filtres par défaut.
 */
object MapFilterDefaults {

    const val PREFIX = "filter_default_"

    // Clés « nues » des filtres booléens (technos + bandes) sans constante AppConfig dédiée.
    private const val KEY_TECHNO_2G = "show_techno_2g"
    private const val KEY_TECHNO_3G = "show_techno_3g"
    private const val KEY_TECHNO_4G = "show_techno_4g"
    private const val KEY_TECHNO_5G = "show_techno_5g"
    private const val KEY_TECHNO_FH = "show_techno_fh"
    private const val KEY_SITES_IN_SERVICE = "show_sites_in_service"
    private const val KEY_SITES_OUT_OF_SERVICE = "show_sites_out_of_service"
    private const val KEY_MOBILE_TECHNOLOGY_ONLY = AppConfig.PREF_MOBILE_TECHNOLOGY_ONLY

    private val KEY_OPERATORS = PREFIX + AppConfig.PREF_SELECTED_OPERATORS
    private val KEY_SQ_COVERAGE_OPERATORS = PREFIX + AppConfig.PREF_SIGNALQUEST_COVERAGE_OPERATOR_KEYS

    /**
     * Table de vérité (clé de préférence, état AppConfig courant, défaut d'usine) pour tous les
     * filtres booléens qui comptent pour le bandeau. Sert de source unique à la capture, au reset
     * et à la lecture de la référence.
     */
    private val booleanFilters: List<BooleanFilter> = listOf(
        BooleanFilter(KEY_TECHNO_2G, AppConfig.showTechno2G, factory = true),
        BooleanFilter(KEY_TECHNO_3G, AppConfig.showTechno3G, factory = true),
        BooleanFilter(KEY_TECHNO_4G, AppConfig.showTechno4G, factory = true),
        BooleanFilter(KEY_TECHNO_5G, AppConfig.showTechno5G, factory = true),
        BooleanFilter(KEY_TECHNO_FH, AppConfig.showTechnoFH, factory = true),
        BooleanFilter("f2g_900", AppConfig.f2G_900, factory = true),
        BooleanFilter("f2g_1800", AppConfig.f2G_1800, factory = true),
        BooleanFilter("f3g_900", AppConfig.f3G_900, factory = true),
        BooleanFilter("f3g_1900", AppConfig.f3G_1900, factory = true),
        BooleanFilter("f3g_2100", AppConfig.f3G_2100, factory = true),
        BooleanFilter("f4g_600", AppConfig.f4G_600, factory = true),
        BooleanFilter("f4g_700", AppConfig.f4G_700, factory = true),
        BooleanFilter("f4g_800", AppConfig.f4G_800, factory = true),
        BooleanFilter("f4g_900", AppConfig.f4G_900, factory = true),
        BooleanFilter("f4g_1800", AppConfig.f4G_1800, factory = true),
        BooleanFilter("f4g_2100", AppConfig.f4G_2100, factory = true),
        BooleanFilter("f4g_2300", AppConfig.f4G_2300, factory = true),
        BooleanFilter("f4g_2600", AppConfig.f4G_2600, factory = true),
        BooleanFilter("f4g_3500", AppConfig.f4G_3500, factory = true),
        BooleanFilter("f5g_600", AppConfig.f5G_600, factory = true),
        BooleanFilter("f5g_700", AppConfig.f5G_700, factory = true),
        BooleanFilter("f5g_850", AppConfig.f5G_850, factory = true),
        BooleanFilter("f5g_1400", AppConfig.f5G_1400, factory = true),
        BooleanFilter("f5g_1900", AppConfig.f5G_1900, factory = true),
        BooleanFilter("f5g_2000", AppConfig.f5G_2000, factory = true),
        BooleanFilter("f5g_2100", AppConfig.f5G_2100, factory = true),
        BooleanFilter("f5g_2600", AppConfig.f5G_2600, factory = true),
        BooleanFilter("f5g_3500", AppConfig.f5G_3500, factory = true),
        BooleanFilter("f5g_3800", AppConfig.f5G_3800, factory = true),
        BooleanFilter("f5g_4200", AppConfig.f5G_4200, factory = true),
        BooleanFilter("f5g_26000", AppConfig.f5G_26000, factory = true),
        BooleanFilter(KEY_SITES_IN_SERVICE, AppConfig.showSitesInService, factory = true),
        BooleanFilter(KEY_SITES_OUT_OF_SERVICE, AppConfig.showSitesOutOfService, factory = true),
        BooleanFilter(AppConfig.PREF_HIDE_UNDERGROUND_SITES, AppConfig.hideUndergroundSites, factory = false),
        BooleanFilter(AppConfig.PREF_SHOW_ONLY_ZB_SITES, AppConfig.showOnlyZbSites, factory = false),
        BooleanFilter(AppConfig.PREF_SHOW_PROJECT_SITES, AppConfig.showProjectSites, factory = true),
        BooleanFilter(AppConfig.PREF_SHOW_RADIO_TV, AppConfig.showRadioTv, factory = false),
        BooleanFilter(AppConfig.PREF_SHOW_RADIO_BROADCAST, AppConfig.showRadioBroadcast, factory = false),
        BooleanFilter(AppConfig.PREF_SHOW_RADIO_PRIVATE_MOBILE, AppConfig.showRadioPrivateMobile, factory = false),
        BooleanFilter(AppConfig.PREF_SHOW_RADIO_FH, AppConfig.showRadioFh, factory = false),
        BooleanFilter(AppConfig.PREF_SHOW_RADIO_OTHER, AppConfig.showRadioOther, factory = false),
        BooleanFilter(AppConfig.PREF_SHOW_SIGNALQUEST_COVERAGE_POINTS, AppConfig.showSignalQuestCoveragePoints, factory = false)
    )

    private val factoryByKey: Map<String, Boolean> = booleanFilters.associate { it.key to it.factory }

    /** Les valeurs de référence auxquelles le bandeau compare l'état courant de la carte. */
    data class Reference(
        val operatorKeys: Set<String>,
        val frequency: FrequencyFilterSelection,
        val showSitesInService: Boolean,
        val showSitesOutOfService: Boolean,
        val showProjectSites: Boolean,
        val hideUndergroundSites: Boolean,
        val showOnlyZbSites: Boolean,
        val showRadioTv: Boolean,
        val showRadioBroadcast: Boolean,
        val showRadioPrivateMobile: Boolean,
        val showRadioFh: Boolean,
        val showRadioOther: Boolean,
        val showSignalQuestCoveragePoints: Boolean,
        val signalQuestCoverageOperatorKeys: Set<String>
    )

    fun reference(prefs: SharedPreferences): Reference {
        fun ref(key: String): Boolean = prefs.getBoolean(PREFIX + key, factoryByKey.getValue(key))
        return Reference(
            operatorKeys = readOperatorKeys(prefs),
            frequency = FrequencyFilterSelection(
                show2G = ref(KEY_TECHNO_2G),
                show3G = ref(KEY_TECHNO_3G),
                show4G = ref(KEY_TECHNO_4G),
                show5G = ref(KEY_TECHNO_5G),
                showFh = ref(KEY_TECHNO_FH),
                f2G900 = ref("f2g_900"),
                f2G1800 = ref("f2g_1800"),
                f3G900 = ref("f3g_900"),
                f3G1900 = ref("f3g_1900"),
                f3G2100 = ref("f3g_2100"),
                f4G600 = ref("f4g_600"),
                f4G700 = ref("f4g_700"),
                f4G800 = ref("f4g_800"),
                f4G900 = ref("f4g_900"),
                f4G1800 = ref("f4g_1800"),
                f4G2100 = ref("f4g_2100"),
                f4G2300 = ref("f4g_2300"),
                f4G2600 = ref("f4g_2600"),
                f4G3500 = ref("f4g_3500"),
                f5G600 = ref("f5g_600"),
                f5G700 = ref("f5g_700"),
                f5G850 = ref("f5g_850"),
                f5G1400 = ref("f5g_1400"),
                f5G1900 = ref("f5g_1900"),
                f5G2000 = ref("f5g_2000"),
                f5G2100 = ref("f5g_2100"),
                f5G2600 = ref("f5g_2600"),
                f5G3500 = ref("f5g_3500"),
                f5G3800 = ref("f5g_3800"),
                f5G4200 = ref("f5g_4200"),
                f5G26000 = ref("f5g_26000"),
                mobileTechnologyOnly = MobileTechnologyOnly.fromPreferenceValue(
                    prefs.getString(PREFIX + KEY_MOBILE_TECHNOLOGY_ONLY, MobileTechnologyOnly.NONE.preferenceValue)
                )
            ),
            showSitesInService = ref(KEY_SITES_IN_SERVICE),
            showSitesOutOfService = ref(KEY_SITES_OUT_OF_SERVICE),
            showProjectSites = ref(AppConfig.PREF_SHOW_PROJECT_SITES),
            hideUndergroundSites = ref(AppConfig.PREF_HIDE_UNDERGROUND_SITES),
            showOnlyZbSites = ref(AppConfig.PREF_SHOW_ONLY_ZB_SITES),
            showRadioTv = ref(AppConfig.PREF_SHOW_RADIO_TV),
            showRadioBroadcast = ref(AppConfig.PREF_SHOW_RADIO_BROADCAST),
            showRadioPrivateMobile = ref(AppConfig.PREF_SHOW_RADIO_PRIVATE_MOBILE),
            showRadioFh = ref(AppConfig.PREF_SHOW_RADIO_FH),
            showRadioOther = ref(AppConfig.PREF_SHOW_RADIO_OTHER),
            showSignalQuestCoveragePoints = ref(AppConfig.PREF_SHOW_SIGNALQUEST_COVERAGE_POINTS),
            signalQuestCoverageOperatorKeys = readSignalQuestCoverageKeys(prefs)
        )
    }

    /**
     * Signature de l'état COURANT des filtres du bandeau. Sa valeur change dès qu'un filtre
     * est modifié : un `snapshotFlow { currentSignature() }` observe ainsi tout changement
     * (utilisé par l'éditeur « Filtres par défaut » pour recapturer le défaut au vol).
     */
    fun currentSignature(): List<Any?> = listOf(
        AppConfig.selectedOperatorKeys.value,
        FrequencyFilterSelection.fromMapConfig(),
        AppConfig.showSitesInService.value,
        AppConfig.showSitesOutOfService.value,
        AppConfig.showProjectSites.value,
        AppConfig.hideUndergroundSites.value,
        AppConfig.showOnlyZbSites.value,
        AppConfig.showRadioTv.value,
        AppConfig.showRadioBroadcast.value,
        AppConfig.showRadioPrivateMobile.value,
        AppConfig.showRadioFh.value,
        AppConfig.showRadioOther.value,
        AppConfig.showSignalQuestCoveragePoints.value,
        AppConfig.selectedSignalQuestCoverageOperatorKeys.value
    )

    /** Fige l'état courant des filtres (AppConfig) comme nouveau défaut de référence. */
    fun captureFromCurrent(prefs: SharedPreferences) {
        val editor = prefs.edit()
        booleanFilters.forEach { filter ->
            editor.putBoolean(PREFIX + filter.key, filter.state.value)
        }
        editor.putString(
            PREFIX + KEY_MOBILE_TECHNOLOGY_ONLY,
            AppConfig.mobileTechnologyOnly.value.preferenceValue
        )
        editor.putStringSet(KEY_OPERATORS, AppConfig.selectedOperatorKeys.value)
        editor.putStringSet(KEY_SQ_COVERAGE_OPERATORS, AppConfig.selectedSignalQuestCoverageOperatorKeys.value)
        editor.apply()
    }

    /**
     * Rend la sélection actuelle permanente pour le bandeau des filtres actifs.
     *
     * Ce nom exprime l'action déclenchée depuis la boîte de dialogue de la carte tout en
     * conservant [captureFromCurrent] pour les écrans de réglages qui l'utilisent déjà.
     */
    fun persistCurrentAsDefault(prefs: SharedPreferences) {
        captureFromCurrent(prefs)
    }

    private val temporarySavedReferences = ConcurrentHashMap<String, Reference>()
    private val temporaryTargetReferences = ConcurrentHashMap<String, Reference>()
    private val temporarySessionLabels = ConcurrentHashMap<String, String>()

    /** Capture l'état courant des filtres (AppConfig) sous forme de [Reference]. */
    fun currentReference(): Reference = Reference(
        operatorKeys = AppConfig.selectedOperatorKeys.value.toSet(),
        frequency = FrequencyFilterSelection.fromMapConfig(),
        showSitesInService = AppConfig.showSitesInService.value,
        showSitesOutOfService = AppConfig.showSitesOutOfService.value,
        showProjectSites = AppConfig.showProjectSites.value,
        hideUndergroundSites = AppConfig.hideUndergroundSites.value,
        showOnlyZbSites = AppConfig.showOnlyZbSites.value,
        showRadioTv = AppConfig.showRadioTv.value,
        showRadioBroadcast = AppConfig.showRadioBroadcast.value,
        showRadioPrivateMobile = AppConfig.showRadioPrivateMobile.value,
        showRadioFh = AppConfig.showRadioFh.value,
        showRadioOther = AppConfig.showRadioOther.value,
        showSignalQuestCoveragePoints = AppConfig.showSignalQuestCoveragePoints.value,
        signalQuestCoverageOperatorKeys = AppConfig.selectedSignalQuestCoverageOperatorKeys.value.toSet()
    )

    /** Retourne la référence d'usine sans aucun filtre actif. */
    fun factoryReference(): Reference = Reference(
        operatorKeys = OperatorColors.defaultVisibleKeys,
        frequency = FrequencyFilterSelection(
            show2G = true,
            show3G = true,
            show4G = true,
            show5G = true,
            showFh = true,
            f2G900 = true,
            f2G1800 = true,
            f3G900 = true,
            f3G1900 = true,
            f3G2100 = true,
            f4G600 = true,
            f4G700 = true,
            f4G800 = true,
            f4G900 = true,
            f4G1800 = true,
            f4G2100 = true,
            f4G2300 = true,
            f4G2600 = true,
            f4G3500 = true,
            f5G600 = true,
            f5G700 = true,
            f5G850 = true,
            f5G1400 = true,
            f5G1900 = true,
            f5G2000 = true,
            f5G2100 = true,
            f5G2600 = true,
            f5G3500 = true,
            f5G3800 = true,
            f5G4200 = true,
            f5G26000 = true,
            mobileTechnologyOnly = MobileTechnologyOnly.NONE
        ),
        showSitesInService = true,
        showSitesOutOfService = true,
        showProjectSites = true,
        hideUndergroundSites = false,
        showOnlyZbSites = false,
        showRadioTv = false,
        showRadioBroadcast = false,
        showRadioPrivateMobile = false,
        showRadioFh = false,
        showRadioOther = false,
        showSignalQuestCoveragePoints = false,
        signalQuestCoverageOperatorKeys = AppConfig.defaultSignalQuestCoverageOperatorKeys
    )

    /**
     * Sauvegarde les filtres courants pour une session temporaire (photo partagée, aperçu stat)
     * et applique [targetReference] jusqu'à l'appel à [endTemporarySession].
     */
    fun beginTemporarySession(
        sessionId: String,
        prefs: SharedPreferences,
        targetReference: Reference,
        label: String? = null
    ) {
        if (sessionId.isBlank()) return
        temporaryTargetReferences[sessionId] = targetReference
        if (!label.isNullOrBlank()) {
            temporarySessionLabels[sessionId] = label
        }
        if (temporarySavedReferences.putIfAbsent(sessionId, currentReference()) == null) {
            applyReference(prefs, targetReference)
        }
    }

    fun ensureTemporarySessionApplied(sessionId: String?, prefs: SharedPreferences) {
        if (sessionId.isNullOrBlank()) return
        val target = temporaryTargetReferences[sessionId] ?: return
        if (temporarySavedReferences.putIfAbsent(sessionId, currentReference()) == null || currentReference() != target) {
            applyReference(prefs, target)
        }
    }

    fun endAllLabeledTemporarySessions(prefs: SharedPreferences) {
        val sessionIds = temporarySessionLabels.keys().toList()
        sessionIds.forEach { sessionId ->
            endTemporarySession(sessionId, prefs)
        }
    }

    fun getTemporarySessionLabel(sessionId: String?): String? {
        if (sessionId.isNullOrBlank()) return null
        return temporarySessionLabels[sessionId]
    }

    /** Restaure les filtres précédemment sauvegardés à la fin d'une session temporaire. */
    fun endTemporarySession(sessionId: String, prefs: SharedPreferences) {
        if (sessionId.isBlank()) return
        temporarySessionLabels.remove(sessionId)
        temporaryTargetReferences.remove(sessionId)
        val saved = temporarySavedReferences.remove(sessionId) ?: return
        applyReference(prefs, saved)
    }

    /**
     * Sauvegarde les filtres courants pour ce brouillon de photo partagée (une seule fois) et
     * réinitialise temporairement la carte sans aucun filtre.
     */
    fun beginSharedPhotoSession(draftId: String, prefs: SharedPreferences) {
        beginTemporarySession(draftId, prefs, factoryReference())
    }

    /** Restaure les filtres précédemment sauvegardés à la fin de la session de photo partagée. */
    fun endSharedPhotoSession(draftId: String, prefs: SharedPreferences) {
        endTemporarySession(draftId, prefs)
    }

    /**
     * Restaure l'état courant des filtres à la référence utilisée par le bandeau.
     * Le snapshot de défaut reste inchangé : seul l'écart temporaire est supprimé.
     */
    fun applyReference(prefs: SharedPreferences, reference: Reference) {
        val editor = prefs.edit()
        booleanFilters.forEach { filter ->
            val value = reference.booleanValue(filter.key)
            filter.state.value = value
            editor.putBoolean(filter.key, value)
        }
        AppConfig.mobileTechnologyOnly.value = reference.frequency.mobileTechnologyOnly
        editor.putString(
            AppConfig.PREF_MOBILE_TECHNOLOGY_ONLY,
            reference.frequency.mobileTechnologyOnly.preferenceValue
        )
        AppConfig.updateShowRadioSitesFromCategoryFilters()
        editor.putBoolean(AppConfig.PREF_SHOW_RADIO_SITES, AppConfig.showRadioSites.value)
        editor.apply()

        AppConfig.saveSelectedOperatorKeys(prefs, reference.operatorKeys)
        AppConfig.saveSelectedSignalQuestCoverageOperatorKeys(
            prefs,
            reference.signalQuestCoverageOperatorKeys
        )
    }

    /**
     * Remet les filtres courants (carte) ET le défaut de référence aux valeurs d'usine.
     * Après appel : la carte affiche tout, et le bandeau ne s'affiche plus.
     */
    fun resetToFactory(prefs: SharedPreferences) {
        // 1. Filtres booléens : état AppConfig + clé de préférence normale.
        val editor = prefs.edit()
        booleanFilters.forEach { filter ->
            filter.state.value = filter.factory
            editor.putBoolean(filter.key, filter.factory)
        }
        AppConfig.mobileTechnologyOnly.value = MobileTechnologyOnly.NONE
        editor.putString(
            AppConfig.PREF_MOBILE_TECHNOLOGY_ONLY,
            MobileTechnologyOnly.NONE.preferenceValue
        )
        // Agrégat radio dérivé (toutes les catégories reviennent à false → aucun site radio).
        AppConfig.updateShowRadioSitesFromCategoryFilters()
        editor.putBoolean(AppConfig.PREF_SHOW_RADIO_SITES, AppConfig.showRadioSites.value)
        // 2. Sélections d'opérateurs (state + clés miroir gérés par AppConfig).
        editor.apply()
        AppConfig.saveSelectedOperatorKeys(prefs, OperatorColors.defaultVisibleKeys)
        AppConfig.saveSelectedSignalQuestCoverageOperatorKeys(prefs, AppConfig.defaultSignalQuestCoverageOperatorKeys)
        // 3. Efface le snapshot de défaut : la référence redevient l'usine.
        clearSnapshot(prefs)
    }

    private fun clearSnapshot(prefs: SharedPreferences) {
        val editor = prefs.edit()
        prefs.all.keys
            .filter { it.startsWith(PREFIX) }
            .forEach { editor.remove(it) }
        editor.apply()
    }

    private fun readOperatorKeys(prefs: SharedPreferences): Set<String> {
        if (!prefs.contains(KEY_OPERATORS)) return OperatorColors.defaultVisibleKeys
        val stored = prefs.getStringSet(KEY_OPERATORS, null)
            ?.mapNotNull { OperatorColors.specForKey(it)?.key }
            ?.toSet()
        return stored ?: OperatorColors.defaultVisibleKeys
    }

    private fun readSignalQuestCoverageKeys(prefs: SharedPreferences): Set<String> {
        if (!prefs.contains(KEY_SQ_COVERAGE_OPERATORS)) return AppConfig.defaultSignalQuestCoverageOperatorKeys
        val stored = prefs.getStringSet(KEY_SQ_COVERAGE_OPERATORS, null)
            ?.mapNotNull { OperatorColors.specForKey(it)?.key }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
        return stored ?: AppConfig.defaultSignalQuestCoverageOperatorKeys
    }

    private fun Reference.booleanValue(key: String): Boolean = when (key) {
        KEY_TECHNO_2G -> frequency.show2G
        KEY_TECHNO_3G -> frequency.show3G
        KEY_TECHNO_4G -> frequency.show4G
        KEY_TECHNO_5G -> frequency.show5G
        KEY_TECHNO_FH -> frequency.showFh
        "f2g_900" -> frequency.f2G900
        "f2g_1800" -> frequency.f2G1800
        "f3g_900" -> frequency.f3G900
        "f3g_1900" -> frequency.f3G1900
        "f3g_2100" -> frequency.f3G2100
        "f4g_600" -> frequency.f4G600
        "f4g_700" -> frequency.f4G700
        "f4g_800" -> frequency.f4G800
        "f4g_900" -> frequency.f4G900
        "f4g_1800" -> frequency.f4G1800
        "f4g_2100" -> frequency.f4G2100
        "f4g_2300" -> frequency.f4G2300
        "f4g_2600" -> frequency.f4G2600
        "f4g_3500" -> frequency.f4G3500
        "f5g_600" -> frequency.f5G600
        "f5g_700" -> frequency.f5G700
        "f5g_850" -> frequency.f5G850
        "f5g_1400" -> frequency.f5G1400
        "f5g_1900" -> frequency.f5G1900
        "f5g_2000" -> frequency.f5G2000
        "f5g_2100" -> frequency.f5G2100
        "f5g_2600" -> frequency.f5G2600
        "f5g_3500" -> frequency.f5G3500
        "f5g_3800" -> frequency.f5G3800
        "f5g_4200" -> frequency.f5G4200
        "f5g_26000" -> frequency.f5G26000
        KEY_SITES_IN_SERVICE -> showSitesInService
        KEY_SITES_OUT_OF_SERVICE -> showSitesOutOfService
        AppConfig.PREF_HIDE_UNDERGROUND_SITES -> hideUndergroundSites
        AppConfig.PREF_SHOW_ONLY_ZB_SITES -> showOnlyZbSites
        AppConfig.PREF_SHOW_PROJECT_SITES -> showProjectSites
        AppConfig.PREF_SHOW_RADIO_TV -> showRadioTv
        AppConfig.PREF_SHOW_RADIO_BROADCAST -> showRadioBroadcast
        AppConfig.PREF_SHOW_RADIO_PRIVATE_MOBILE -> showRadioPrivateMobile
        AppConfig.PREF_SHOW_RADIO_FH -> showRadioFh
        AppConfig.PREF_SHOW_RADIO_OTHER -> showRadioOther
        AppConfig.PREF_SHOW_SIGNALQUEST_COVERAGE_POINTS -> showSignalQuestCoveragePoints
        else -> error("Unknown map filter key: $key")
    }

    private class BooleanFilter(
        val key: String,
        val state: MutableState<Boolean>,
        val factory: Boolean
    )
}
