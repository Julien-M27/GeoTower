@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package fr.geotower
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import fr.geotower.ui.components.liquidGlassBackdropSource
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.work.*
import fr.geotower.data.upload.SignalQuestUploadDraftStore
import fr.geotower.data.upload.SignalQuestUploadQueue
import fr.geotower.data.upload.SignalQuestUploadQueueException
import fr.geotower.data.upload.SignalQuestUploadTarget
import fr.geotower.data.upload.SignalQuestUploadTargets
import fr.geotower.data.workers.SignalQuestUploadScheduler
import fr.geotower.data.workers.UpdateCheckScheduler
import fr.geotower.utils.PowerProfile
import fr.geotower.widget.AntennaWidgetWorker
import android.content.Intent
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// --- DONNÉES ---
import fr.geotower.data.AnfrRepository
import fr.geotower.data.RadioRepository
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLocale
import fr.geotower.utils.AppUiMode
import fr.geotower.utils.GeoTowerLocaleProvider
import fr.geotower.utils.LocationReadiness
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.PreferenceStores
import fr.geotower.utils.locationReadiness
import fr.geotower.utils.rememberLocationReadinessState
import fr.geotower.data.api.RetrofitClient
import fr.geotower.data.api.SignalQuestOperators
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.services.LiveTrackingController


// --- ÉCRANS ---
import fr.geotower.ui.screens.onboarding.FirstStartScreen
import fr.geotower.ui.screens.home.HomeScreen
import fr.geotower.ui.screens.help.HelpScreen
import fr.geotower.ui.screens.settings.SettingsScreen
import fr.geotower.ui.screens.settings.DatabaseViewerScreen
import fr.geotower.ui.screens.settings.DatabaseViewerInfoScreen
import fr.geotower.ui.screens.settings.HiddenSitesScreen
import fr.geotower.ui.screens.settings.PhotosFavoritesScreen
import fr.geotower.ui.screens.settings.NotificationHistoryScreen
import fr.geotower.ui.screens.settings.ShareHistoryScreen
import fr.geotower.ui.screens.share.ShareRouterScreen
import fr.geotower.ui.screens.speedtests.SpeedtestDetailScreen
import fr.geotower.ui.screens.speedtests.SpeedtestsScreen
import fr.geotower.data.notifications.NotificationHistoryStore
import fr.geotower.data.share.ShareHistoryStore
import fr.geotower.ui.screens.coverage.TheoreticalCoverageScreen
import fr.geotower.ui.screens.emitters.ElevationProfileScreen
import fr.geotower.ui.screens.emitters.NearEmittersSupportWrapperScreen
import fr.geotower.ui.screens.emitters.SiteSpeedtestsScreen
import fr.geotower.ui.screens.emitters.SiteDetailToolWrapperScreen
import fr.geotower.ui.screens.emitters.FrequencyReferenceScreen
import fr.geotower.ui.screens.emitters.FREQUENCY_REFERENCE_ROUTE
import fr.geotower.ui.screens.emitters.RadioSiteDetailScreen
import fr.geotower.ui.screens.emitters.SiteComparatorScreen
import fr.geotower.ui.screens.emitters.ThroughputCalculatorScreen
import fr.geotower.ui.screens.stats.DEPARTMENT_STATS_ROUTE
import fr.geotower.ui.screens.stats.DEPARTMENT_STAT_DETAIL_ROUTE
import fr.geotower.ui.screens.stats.DepartmentStatDetailWrapperScreen
import fr.geotower.ui.screens.stats.DepartmentStatsWrapperScreen
import fr.geotower.ui.screens.stats.FrequencyStatsWrapperScreen
import fr.geotower.ui.screens.stats.StatisticsScreen
import fr.geotower.ui.screens.stats.StatisticsWrapperScreen
import fr.geotower.ui.screens.changes.ChangesMapScreen
import fr.geotower.ui.screens.changes.CHANGES_MAP_ROUTE
import fr.geotower.ui.screens.fh.FhMapScreen
import fr.geotower.ui.screens.fh.FH_MAP_ROUTE
import fr.geotower.ui.screens.about.AboutScreen
import fr.geotower.ui.screens.about.ChangelogHistoryScreen
import fr.geotower.ui.screens.about.PhotoUploadHistoryScreen
import fr.geotower.ui.screens.compass.CompassScreen
import fr.geotower.ui.screens.diagnostic.DiagnosticScreen
import fr.geotower.ui.screens.diagnostic.NetworkLogScreen
import fr.geotower.ui.screens.emitters.SignalQuestUploadScreen
import android.net.Uri

// --- IMPORT MAP ---
import fr.geotower.ui.screens.map.MapScreen
import fr.geotower.ui.screens.map.MapSupportWrapperScreen
import fr.geotower.ui.screens.map.MapViewModel
import fr.geotower.ui.screens.map.MapViewModelFactory
import fr.geotower.utils.SharedMapAntennaCacheHolder
import fr.geotower.ui.adaptive.GeoTowerAdaptiveInfoProvider
import fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo
import fr.geotower.ui.theme.AppColorPalette
import fr.geotower.ui.theme.GeoTowerUiStyleProvider
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.ui.theme.appAccessibleDarkColorScheme
import fr.geotower.ui.theme.appStaticColorScheme
import java.io.File
import androidx.compose.runtime.collectAsState
import androidx.navigation.navDeepLink
import org.mapsforge.map.android.graphics.AndroidGraphicFactory

// ✅ ÉTAPE 1 : État global pour afficher le popup de la BDD depuis n'importe où
object AppGlobalState {
    val showDbSuccessPopup = androidx.compose.runtime.mutableStateOf(false)
    val dbSuccessPopupName = androidx.compose.runtime.mutableStateOf<String?>(null)
    val dbSuccessPopupIsGeneration = androidx.compose.runtime.mutableStateOf(false)
    val pendingDbSuccessPopups = androidx.compose.runtime.mutableStateListOf<DbSuccessPopup>()
    private val queuedDbSuccessPopupWorkIds = mutableSetOf<String>()

    data class DbSuccessPopup(
        val workId: String,
        val databaseName: String,
        val isGeneration: Boolean = false,
    )

    fun enqueueDbSuccessPopup(workId: String, databaseName: String, isGeneration: Boolean = false) {
        if (queuedDbSuccessPopupWorkIds.add(workId)) {
            pendingDbSuccessPopups.add(DbSuccessPopup(workId, databaseName, isGeneration))
        }
    }

    fun dismissDbSuccessPopup(workId: String) {
        val index = pendingDbSuccessPopups.indexOfFirst { it.workId == workId }
        if (index >= 0) pendingDbSuccessPopups.removeAt(index)
    }

    val showUploadResultPopup = androidx.compose.runtime.mutableStateOf(false)
    val isPreparingUpload = androidx.compose.runtime.mutableStateOf(false)
    val preparingUploadOperator = androidx.compose.runtime.mutableStateOf<String?>(null)
    val preparingUploadSiteId = androidx.compose.runtime.mutableStateOf<String?>(null)
    val preparingUploadOperators = androidx.compose.runtime.mutableStateOf<Set<String>>(emptySet())
    val lastEnqueuedUploadWorkId = androidx.compose.runtime.mutableStateOf<java.util.UUID?>(null)
    val uploadResultPopupMessage = androidx.compose.runtime.mutableStateOf<String?>(null)
    val uploadResultPopupSuccessCount = androidx.compose.runtime.mutableIntStateOf(0)
    val uploadResultPopupTotal = androidx.compose.runtime.mutableIntStateOf(0)
    val uploadResultPopupHasErrors = androidx.compose.runtime.mutableStateOf(false)
    val uploadResultPopupUploadId = androidx.compose.runtime.mutableStateOf<String?>(null)

    const val EXTRA_SHOW_UPLOAD_RESULT_POPUP = "SHOW_SQ_UPLOAD_RESULT_POPUP"
    const val EXTRA_UPLOAD_RESULT_MESSAGE = "SQ_UPLOAD_RESULT_MESSAGE"
    const val EXTRA_UPLOAD_RESULT_SUCCESS_COUNT = "SQ_UPLOAD_RESULT_SUCCESS_COUNT"
    const val EXTRA_UPLOAD_RESULT_TOTAL = "SQ_UPLOAD_RESULT_TOTAL"
    const val EXTRA_UPLOAD_RESULT_HAS_ERRORS = "SQ_UPLOAD_RESULT_HAS_ERRORS"
    const val EXTRA_UPLOAD_RESULT_UPLOAD_ID = "SQ_UPLOAD_RESULT_UPLOAD_ID"
}

/**
 * Mode simplifié : la fiche site autonome n'existe plus, elle est dépliée sous son opérateur dans
 * la fiche support. Notifications, widget, liens profonds `geotower://site/{id}` et historiques
 * visent toujours `site_detail/{id}` — on résout ici le pylône porteur pour les y renvoyer.
 *
 * Si l'antenne n'a pas de pylône exploitable (donnée incomplète), on laisse l'ancienne fiche
 * s'ouvrir plutôt que de bloquer l'utilisateur sur un écran vide.
 */
@Composable
private fun SiteDetailSimpleModeRoute(
    navController: NavHostController,
    repository: AnfrRepository,
    antennaId: String,
    applyMapFilters: Boolean
) {
    // null = résolution en cours, "" = pas de pylône, sinon l'identifiant du support.
    var resolvedSupportId by remember(antennaId) { mutableStateOf<String?>(null) }

    LaunchedEffect(antennaId) {
        val supportId = withContext(Dispatchers.IO) {
            runCatching {
                repository.getPhysiqueByAnfr(antennaId)
                    .firstNotNullOfOrNull { physique -> physique.idSupport.takeIf { it.isNotBlank() } }
            }.getOrNull()
        }
        if (supportId != null) {
            navController.navigate(
                "support_detail/${Uri.encode(supportId)}?operator=&fromMap=$applyMapFilters" +
                    "&expand=${Uri.encode(antennaId)}"
            ) {
                // Le patron, pas la route remplie : popUpTo compare les destinations du graphe.
                popUpTo("site_detail/{id}") { inclusive = true }
                launchSingleTop = true
            }
        }
        resolvedSupportId = supportId.orEmpty()
    }

    when (resolvedSupportId) {
        // Pas de pylône exploitable : on garde l'ancienne fiche autonome plutôt qu'un écran vide.
        "" -> SiteDetailToolWrapperScreen(navController, repository, antennaId, applyMapFilters = applyMapFilters)
        // Résolution en cours, ou navigation déjà lancée : on occupe l'écran le temps du basculement.
        else -> Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            fr.geotower.ui.components.GeoTowerLoadingMessage(
                title = stringResource(R.string.appstrings_site_detail_loading_title),
                detail = stringResource(R.string.appstrings_site_detail_loading_desc)
            )
        }
    }
}

@Composable
private fun DisabledFeatureRoute(navController: NavHostController, message: String) {
    val context = LocalContext.current
    LaunchedEffect(message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        // En mode simplifié il n'y a pas d'accueil : le repli est la carte.
        // Si la route courante est déjà la route de repli (ex. carte désactivée), basculer sur settings pour éviter une boucle.
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        val homeFallback = AppConfig.homeRoute(context)
        val fallback = if (currentRoute == homeFallback || currentRoute?.startsWith("$homeFallback?") == true) {
            "settings"
        } else {
            homeFallback
        }
        navController.navigate(fallback) {
            launchSingleTop = true
            popUpTo(fallback) { inclusive = false }
        }
    }
}

// Les cibles sont encodees une seule fois pour l'URL : Navigation decode deja la valeur du
// parametre, et un second decodage reste sans effet sur des operateurs et des azimuts qui ne
// contiennent aucun « % ».
private fun decodeUploadTargets(raw: String?): List<SignalQuestUploadTarget> {
    return SignalQuestUploadTargets.decode(Uri.decode(raw.orEmpty()))
}

/**
 * Détecte les glissements horizontaux (swipe) sur les pages principales pour changer d'onglet
 * de façon réactive et fluide, sans interférer avec le défilement vertical du contenu.
 * Complètement désactivé sur la carte ("map") pour préserver le déplacement (pan / zoom).
 */
@Composable
private fun Modifier.rootTabSwipe(
    enabled: Boolean,
    isRtl: Boolean,
    rootTabsList: List<String>,
    currentRoute: String?,
    onNavigate: (String) -> Unit
): Modifier {
    if (!enabled) return this

    val currentOnNavigate by rememberUpdatedState(onNavigate)
    val currentTabsList by rememberUpdatedState(rootTabsList)
    val currentActiveRoute by rememberUpdatedState(currentRoute)
    val currentIsRtl by rememberUpdatedState(isRtl)
    val haptic = LocalHapticFeedback.current

    return this.pointerInput(enabled, isRtl, currentRoute, rootTabsList) {
        val touchSlop = viewConfiguration.touchSlop
        val minSwipeDistance = touchSlop * 2f
        val velocityTracker = VelocityTracker()

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            velocityTracker.resetTracking()
            velocityTracker.addPosition(down.uptimeMillis, down.position)

            var totalDx = 0f
            var totalDy = 0f
            var isHorizontal: Boolean? = null

            while (true) {
                val event = awaitPointerEvent()
                val pointer = event.changes.firstOrNull { it.id == down.id } ?: break

                velocityTracker.addPosition(pointer.uptimeMillis, pointer.position)

                if (!pointer.pressed) {
                    if (isHorizontal == true) {
                        val velocityX = velocityTracker.calculateVelocity().x
                        val absVelocityX = kotlin.math.abs(velocityX)
                        val absDx = kotlin.math.abs(totalDx)

                        val isFling = absVelocityX > 500f && absDx > touchSlop
                        val isDragThreshold = absDx >= minSwipeDistance

                        if (isFling || isDragThreshold) {
                            val moveRight = if (isFling) velocityX > 0 else totalDx > 0
                            val forward = if (currentIsRtl) moveRight else !moveRight

                            val currentIdx = currentTabsList.indexOf(currentActiveRoute)
                            if (currentIdx != -1) {
                                val targetIdx = if (forward) currentIdx + 1 else currentIdx - 1
                                if (targetIdx in currentTabsList.indices) {
                                    pointer.consume()
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnNavigate(currentTabsList[targetIdx])
                                }
                            }
                        }
                    }
                    break
                }

                val dx = pointer.position.x - pointer.previousPosition.x
                val dy = pointer.position.y - pointer.previousPosition.y
                totalDx += dx
                totalDy += dy

                val absX = kotlin.math.abs(totalDx)
                val absY = kotlin.math.abs(totalDy)

                if (isHorizontal == null) {
                    if (pointer.isConsumed) break
                    if (absX > touchSlop || absY > touchSlop) {
                        if (absX > absY) {
                            isHorizontal = true
                            pointer.consume()
                        } else {
                            isHorizontal = false
                            break
                        }
                    }
                } else if (isHorizontal == true) {
                    if (absX > touchSlop) {
                        pointer.consume()
                    }
                }
            }
        }
    }
}

/**
 * Calcule la direction de glissement (-1 vers la gauche, 1 vers la droite) entre deux onglets
 * pour animer la transition de page comme un ruban continu qui se décale.
 */
private fun getTabSlideDirection(
    initial: NavBackStackEntry,
    target: NavBackStackEntry,
    tabs: List<String>,
    isRtl: Boolean
): Int? {
    val fromRoute = initial.destination.route?.substringBefore('?') ?: return null
    val toRoute = target.destination.route?.substringBefore('?') ?: return null
    val fromIdx = tabs.indexOf(fromRoute)
    val toIdx = tabs.indexOf(toRoute)
    if (fromIdx == -1 || toIdx == -1 || fromIdx == toIdx) return null
    val forward = toIdx > fromIdx
    return if (isRtl) {
        if (forward) -1 else 1
    } else {
        if (forward) 1 else -1
    }
}

class MainActivity : ComponentActivity() {
    private companion object {
        const val MAP_DEEP_LINK_MIN_ZOOM = 2.0
        const val MAP_DEEP_LINK_MAX_ZOOM = 22.0
    }

    override fun attachBaseContext(newBase: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ applique déjà LocaleManager.applicationLocales au contexte de base ;
            // ne pas le réécrire depuis SharedPreferences qui peut être obsolète si modifié dans les paramètres Android.
            super.attachBaseContext(newBase)
            return
        }
        // API < 33 ne propose pas de locale par application. Il faut donc appliquer la langue
        // avant la création de l'Activity, sinon les fenêtres des feuilles modales utilisent les
        // Resources par défaut même si le contenu Compose principal est déjà traduit.
        val preferences = newBase.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        val language = preferences.getString("app_language", AppLocale.LANGUAGE_SYSTEM)
            ?: AppLocale.LANGUAGE_SYSTEM
        super.attachBaseContext(AppLocale.localizedContext(newBase, language))
    }

    // 🌟 1. LE CANAL POUR LA NOTIFICATION
    private val navigateToSiteFlow = MutableSharedFlow<String>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST
    )

    private fun sharedPhotoMapRoute(intent: Intent?): String? {
        val draftId = sharedPhotoDraftId(intent) ?: return null
        return "share_router?draftId=${Uri.encode(draftId)}"
    }

    private fun sharedPhotoDraftId(intent: Intent?): String? {
        val uris = sharedImageUris(intent)
        if (uris.isEmpty()) return null

        uris.forEach { uri ->
            persistSharedImageReadPermission(intent, uri)
        }

        return SignalQuestUploadDraftStore.put(uris.map { it.toString() })
    }

    private fun resolveGeoTowerDeepLinkRoute(uri: Uri?): String? {
        if (uri == null || !uri.scheme.equals("geotower", ignoreCase = true)) return null
        return when (uri.host?.lowercase()) {
            "settings" -> {
                val section = uri.getQueryParameter("section")?.takeIf { it.isNotBlank() }
                val targetMap = uri.getQueryParameter("target_map")?.takeIf { it.isNotBlank() }
                val profileData = uri.getQueryParameter("profile_data")?.takeIf { it.isNotBlank() }
                val params = buildList {
                    if (section != null) add("section=${Uri.encode(section)}")
                    if (targetMap != null) add("target_map=${Uri.encode(targetMap)}")
                    if (profileData != null) add("profile_data=${Uri.encode(profileData)}")
                }
                if (params.isEmpty()) "settings" else "settings?${params.joinToString("&")}"
            }
            "profile" -> {
                val profileData = uri.getQueryParameter("data")?.takeIf { it.isNotBlank() }
                if (profileData != null) {
                    "settings?section=preference_profiles&profile_data=${Uri.encode(profileData)}"
                } else {
                    "settings?section=preference_profiles"
                }
            }
            "preference_profiles" -> "settings?section=preference_profiles"
            "trips" -> "trips"
            "local_mode", "outage_source" -> "local_mode"
            "photo_reports" -> "photo_reports"
            "changelogs" -> "changelogs"
            "diagnostic" -> "diagnostic"
            "network_log" -> "network_log"
            "backup" -> "backup"
            "hidden_sites" -> "hidden_sites"
            "support" -> {
                val supportId = uri.pathSegments.firstOrNull()?.takeIf { it.isNotBlank() } ?: return null
                val operator = uri.getQueryParameter("operator")?.takeIf { it.isNotBlank() }
                val opQuery = operator?.let { "?operator=${Uri.encode(it)}" }.orEmpty()
                "support_detail/${Uri.encode(supportId)}$opQuery"
            }
            "site" -> {
                val siteId = uri.pathSegments.firstOrNull()?.takeIf { it.isNotBlank() } ?: return null
                "site_detail/${Uri.encode(siteId)}"
            }
            "radio" -> {
                val stationId = uri.pathSegments.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return null
                val supportId = uri.pathSegments.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
                "radio_site_detail/${Uri.encode(stationId)}/${Uri.encode(supportId)}"
            }
            "elevation_profile" -> {
                val id = uri.pathSegments.firstOrNull()?.takeIf { it.isNotBlank() } ?: return null
                "elevation_profile/${Uri.encode(id)}"
            }
            "coverage" -> {
                val id = uri.pathSegments.firstOrNull()?.takeIf { it.isNotBlank() } ?: return null
                "theoretical_coverage/${Uri.encode(id)}"
            }
            "throughput" -> {
                val id = uri.pathSegments.firstOrNull()?.takeIf { it.isNotBlank() } ?: return null
                val cfg = uri.getQueryParameter("cfg")?.takeIf { it.isNotBlank() }
                val cfgQuery = cfg?.let { "?cfg=${Uri.encode(it)}" }.orEmpty()
                "throughput_calculator/${Uri.encode(id)}$cfgQuery"
            }
            else -> null
        }
    }

    private fun mapDeepLinkDestination(intent: Intent?): String? {
        val uri = intent?.data ?: return null
        if (uri.scheme != "geotower" || uri.host != "map") return null

        val lat = uri.getQueryParameter("lat")?.toDoubleOrNull() ?: return null
        val lon = uri.getQueryParameter("lon")?.toDoubleOrNull() ?: return null
        val zoom = uri.getQueryParameter("zoom")?.toDoubleOrNull() ?: return null
        if (!lat.isUsableMapNumber() || !lon.isUsableMapNumber() || !zoom.isUsableMapNumber()) return null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null

        getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putFloat("last_map_lat", lat.toFloat())
            .putFloat("last_map_lon", lon.toFloat())
            .putFloat("last_map_zoom", zoom.coerceIn(MAP_DEEP_LINK_MIN_ZOOM, MAP_DEEP_LINK_MAX_ZOOM).toFloat())
            .apply()

        return "map"
    }

    private fun Double.isUsableMapNumber(): Boolean {
        return !isNaN() && !isInfinite()
    }

    private fun persistSharedImageReadPermission(intent: Intent?, uri: Uri) {
        if (!uri.scheme.equals("content", ignoreCase = true)) return
        if (((intent?.flags ?: 0) and Intent.FLAG_GRANT_READ_URI_PERMISSION) == 0) return

        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun sharedImageUris(intent: Intent?): List<Uri> {
        if (intent == null) return emptyList()
        val action = intent.action
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) return emptyList()

        val fromStream = when (action) {
            Intent.ACTION_SEND -> listOfNotNull(intent.streamExtraUri())
            Intent.ACTION_SEND_MULTIPLE -> intent.streamExtraUris()
            else -> emptyList()
        }

        val fromClipData = intent.clipData?.let { clipData ->
            (0 until clipData.itemCount).mapNotNull { index -> clipData.getItemAt(index).uri }
        }.orEmpty()

        return (fromStream + fromClipData)
            .filter { uri -> isSafeExternalShareUri(uri) }
            .distinctBy { it.toString() }
    }

    private fun isSafeExternalShareUri(uri: Uri): Boolean {
        if (!uri.scheme.equals("content", ignoreCase = true)) return false
        val ownFileProvider = "$packageName.fileprovider"
        if (uri.authority.equals(ownFileProvider, ignoreCase = true)) return false
        return true
    }

    private fun Intent.streamExtraUri(): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    private fun Intent.streamExtraUris(): List<Uri> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            @Suppress("DEPRECATION")
            getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        }
    }
    // 🌟 2. ATTRAPER LE CLIC QUAND L'APP EST EN ARRIÈRE-PLAN
    override fun onResume() {
        super.onResume()
        AppLocale.syncApplicationLanguage(this)
        lifecycleScope.launch {
            RemoteFeatureFlags.refreshIfNeeded(this@MainActivity, force = true)
        }
        val prefs = getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("isFirstRun", true)) {
            LiveTrackingController.startOnAppLaunchIfEnabled(this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleGlobalPopupIntent(intent)
        if (handleVoiceAntennaIntent(intent)) {
            return
        }

        sharedPhotoMapRoute(intent)?.let { route ->
            navigateToSiteFlow.tryEmit(route)
            return
        }

        mapDeepLinkDestination(intent)?.let { route ->
            navigateToSiteFlow.tryEmit(route)
            return
        }

        intent.data?.let { uri ->
            if (uri.scheme == "geotower-share") {
                fr.geotower.data.upload.share.PhotoShareRelayClient.setPendingInvite(uri.toString())
                navigateToSiteFlow.tryEmit("photo_share")
                return
            }
            if (uri.scheme == "geotower") {
                // On récupère le navController depuis notre NavHost (via navigateToSiteFlow ou accès direct)
                navigateToSiteFlow.tryEmit(uri.toString())
                return
            }
        }

        // On garde la gestion des anciens Extras si jamais l'URL est absente
        val supportIdFromNotif = intent.getStringExtra("TARGET_SUPPORT_ID")
        val siteIdFromNotif = intent.getStringExtra("TARGET_SITE_ID")
        val operatorFromNotif = intent.getStringExtra("TARGET_OPERATOR")
        val widgetDest = intent.getStringExtra("widget_dest")
        val widgetSiteId = intent.getStringExtra("widget_site_id")
        val assistantFeature = intent.getStringExtra("app_feature")
        if (supportIdFromNotif != null && intent.data == null) {
            val op = operatorFromNotif?.let { "?operator=${Uri.encode(it)}" }.orEmpty()
            navigateToSiteFlow.tryEmit("support_detail/${Uri.encode(supportIdFromNotif)}$op")
        } else if (siteIdFromNotif != null && intent.data == null) {
            navigateToSiteFlow.tryEmit("site_detail/${Uri.encode(siteIdFromNotif)}")
        } else if (widgetDest == "detail" && widgetSiteId != null) {
            navigateToSiteFlow.tryEmit("support_detail/${Uri.encode(widgetSiteId)}")
        } else if (widgetDest == "map") {
            applyWidgetMapTarget(intent)
            navigateToSiteFlow.tryEmit("map")
        } else if (widgetDest == "nearby") {
            navigateToSiteFlow.tryEmit("emitters")
        } else if (widgetDest == "bg_location_disclosure" || intent.action == "ACTION_SHOW_BG_LOCATION_DISCLOSURE") {
            navigateToSiteFlow.tryEmit("settings?section=background_disclosure")
        } else if (widgetDest == "garmin" || intent.action == "ACTION_SHOW_GARMIN_SETTINGS" || intent.data?.getQueryParameter("section") == "garmin") {
            navigateToSiteFlow.tryEmit("settings?section=garmin")
        } else if (assistantFeature != null) {
            navigateToSiteFlow.tryEmit("map")
        }
    }

    private fun applyWidgetMapTarget(intent: Intent?) {
        val lat = intent?.getDoubleExtra("widget_lat", Double.NaN) ?: return
        val lon = intent.getDoubleExtra("widget_lon", Double.NaN)
        if (lat.isNaN() || lon.isNaN()) return

        getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putFloat("last_map_lat", lat.toFloat())
            .putFloat("last_map_lon", lon.toFloat())
            .putFloat("last_map_zoom", 15.5f)
            .apply()
    }

    private fun handleGlobalPopupIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.categories?.contains(Intent.CATEGORY_BROWSABLE) == true) return
        if (intent.component?.packageName != packageName) return

        if (intent.getBooleanExtra("SHOW_DB_SUCCESS_POPUP", false)) {
            AppGlobalState.dbSuccessPopupName.value =
                intent.getStringExtra(fr.geotower.data.workers.DownloadNotificationCenter.EXTRA_DATABASE_DISPLAY_NAME)
                    ?.take(120)
            AppGlobalState.dbSuccessPopupIsGeneration.value =
                intent.getBooleanExtra(fr.geotower.data.workers.DownloadNotificationCenter.EXTRA_IS_GENERATION, false)
            AppGlobalState.showDbSuccessPopup.value = true
        }

        if (intent.getBooleanExtra(AppGlobalState.EXTRA_SHOW_UPLOAD_RESULT_POPUP, false)) {
            AppGlobalState.uploadResultPopupMessage.value =
                intent.getStringExtra(AppGlobalState.EXTRA_UPLOAD_RESULT_MESSAGE)?.take(240)
            AppGlobalState.uploadResultPopupSuccessCount.intValue =
                intent.getIntExtra(AppGlobalState.EXTRA_UPLOAD_RESULT_SUCCESS_COUNT, 0).coerceAtLeast(0)
            AppGlobalState.uploadResultPopupTotal.intValue =
                intent.getIntExtra(AppGlobalState.EXTRA_UPLOAD_RESULT_TOTAL, 0).coerceAtLeast(0)
            AppGlobalState.uploadResultPopupHasErrors.value =
                intent.getBooleanExtra(AppGlobalState.EXTRA_UPLOAD_RESULT_HAS_ERRORS, false)
            AppGlobalState.uploadResultPopupUploadId.value =
                intent.getStringExtra(AppGlobalState.EXTRA_UPLOAD_RESULT_UPLOAD_ID)?.take(120)
            AppGlobalState.showUploadResultPopup.value = true
        }
    }

    private var voiceSpeaker: fr.geotower.assistant.VoiceSpeaker? = null

    private fun handleVoiceAntennaIntent(intent: Intent?): Boolean {
        if (intent == null) return false
        if (intent.categories?.contains(Intent.CATEGORY_BROWSABLE) == true) return false
        val uri = intent.data
        val isVoiceUri = uri != null && uri.scheme == "geotower" && uri.host == "voice"
        val isActionGetThing = intent.action == "actions.intent.GET_THING"

        if (!isVoiceUri && !isActionGetThing) return false

        val operatorQuery = uri?.getQueryParameter("operator_name")
            ?: intent.getStringExtra("operator_name")
            ?: intent.getStringExtra("thing.name")

        lifecycleScope.launch {
            val app = applicationContext as GeoTowerApp
            val locationHelper = fr.geotower.assistant.DeviceLocationHelper(applicationContext)
            val handler = fr.geotower.assistant.AntennaVoiceQueryHandler(app.repository, locationHelper, applicationContext)

            val (results, speechText) = handler.queryNearestAntennas(
                operatorFilter = operatorQuery,
                limit = 1
            )

            withContext(Dispatchers.Main) {
                Toast.makeText(this@MainActivity, speechText, Toast.LENGTH_LONG).show()

                if (voiceSpeaker == null) {
                    voiceSpeaker = fr.geotower.assistant.VoiceSpeaker(applicationContext)
                }
                voiceSpeaker?.speak(speechText)

                if (results.isNotEmpty()) {
                    val first = results.first()
                    getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
                        .edit()
                        .putFloat("last_map_lat", first.latitude.toFloat())
                        .putFloat("last_map_lon", first.longitude.toFloat())
                        .putFloat("last_map_zoom", 16.5f)
                        .apply()

                    navigateToSiteFlow.tryEmit("map")
                }
            }
        }
        return true
    }

    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>?,
        menu: Menu?,
        deviceId: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && data != null) {
            val group = KeyboardShortcutGroup(
                getString(R.string.app_name),
                listOf(
                    KeyboardShortcutInfo(getString(R.string.help_topic_title_home), KeyEvent.KEYCODE_H, KeyEvent.META_CTRL_ON),
                    KeyboardShortcutInfo(getString(R.string.nav_map), KeyEvent.KEYCODE_M, KeyEvent.META_CTRL_ON),
                    KeyboardShortcutInfo(getString(R.string.nav_near_antennas), KeyEvent.KEYCODE_E, KeyEvent.META_CTRL_ON),
                    KeyboardShortcutInfo(getString(R.string.help_topic_title_stats), KeyEvent.KEYCODE_S, KeyEvent.META_CTRL_ON),
                    KeyboardShortcutInfo(getString(R.string.nav_settings), KeyEvent.KEYCODE_COMMA, KeyEvent.META_CTRL_ON)
                )
            )
            data.add(group)
        }
        super.onProvideKeyboardShortcuts(data, menu, deviceId)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed) {
            val route = when (event.keyCode) {
                KeyEvent.KEYCODE_H -> AppConfig.homeRoute(this)
                KeyEvent.KEYCODE_M -> "map"
                KeyEvent.KEYCODE_E -> "emitters"
                KeyEvent.KEYCODE_S -> "stats"
                KeyEvent.KEYCODE_COMMA -> "settings"
                else -> null
            }
            if (route != null) {
                navigateToSiteFlow.tryEmit(route)
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        super.onDestroy()
        voiceSpeaker?.shutdown()
        voiceSpeaker = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setOnExitAnimationListener { splashScreenView ->
            splashScreenView.view.animate()
                .alpha(0f)
                .setDuration(180L)
                .withEndAction { splashScreenView.remove() }
                .start()
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 🏗️ INITIALISATION DU MOTEUR VECTORIEL (Mapsforge)
        // Indispensable pour que le téléphone sache "dessiner" les données du fichier .map
        AndroidGraphicFactory.createInstance(this.application)
        handleGlobalPopupIntent(intent)
        handleVoiceAntennaIntent(intent)

        // --- Réutilisation du Repository partagé de GeoTowerApp ---
        val repository = (application as GeoTowerApp).repository
        val radioRepository = RadioRepository(applicationContext)

        // Vérification premier lancement (CORRIGÉ : on utilise le fichier global)
        val sharedPref = getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        val isFirstRun = sharedPref.getBoolean("isFirstRun", true)

        // OSMDroid est déjà configuré dans GeoTowerApp.onCreate().
        // Chargement du cache disque des antennes et réconciliation WorkManager hors thread UI.
        lifecycleScope.launch(Dispatchers.IO) {
            SharedMapAntennaCacheHolder.initFromDisk(applicationContext)
            if (
                RemoteFeatureFlags.isPlatformEnabled(RemoteFeatureFlags.Platform.WIDGETS) &&
                RemoteFeatureFlags.isWorkerEnabled(RemoteFeatureFlags.Workers.WIDGET_UPDATE) &&
                fr.geotower.widget.WidgetUpdateScheduler.hasAnyWidget(applicationContext)
            ) {
                val updateWidgetRequest = OneTimeWorkRequestBuilder<AntennaWidgetWorker>().build()
                WorkManager.getInstance(applicationContext).enqueueUniqueWork(
                    "WidgetUpdateOnOpen",
                    ExistingWorkPolicy.REPLACE,
                    updateWidgetRequest
                )
            }
            // Vérification quotidienne de mise à jour de la base autour de 20 h.
            UpdateCheckScheduler.reconcile(applicationContext)
            // Suivi des photos signalées : ne planifie rien s'il n'y a aucun signalement en cours.
            fr.geotower.data.workers.PhotoReportCheckScheduler.reconcile(applicationContext)
        }

        val widgetDest = intent.getStringExtra("widget_dest")
        if (widgetDest == "map") {
            applyWidgetMapTarget(intent)
        }

        val widgetSiteId = intent.getStringExtra("widget_site_id")

        // 🌟 3. LECTURE DE L'ID SI L'APP ÉTAIT TOTALEMENT FERMÉE
        val notifSupportId = intent.getStringExtra("TARGET_SUPPORT_ID")
        val notifSiteId = intent.getStringExtra("TARGET_SITE_ID")
        val notifOperator = intent.getStringExtra("TARGET_OPERATOR")

        // 🌟 3. DÉTECTION DU LIEN (QR CODE OU NOTIFICATION)
        val deepLinkUri = intent.data
        val isPhotoShareDeepLink = deepLinkUri != null && deepLinkUri.scheme == "geotower-share"
        if (isPhotoShareDeepLink && !isFirstRun) {
            fr.geotower.data.upload.share.PhotoShareRelayClient.setPendingInvite(deepLinkUri.toString())
        }
        val resolvedDeepLinkRoute = if (isFirstRun) null else resolveGeoTowerDeepLinkRoute(deepLinkUri)
        val isDeepLink = deepLinkUri != null && (deepLinkUri.scheme == "geotower" || isPhotoShareDeepLink)
        val sharedPhotoRoute = if (isFirstRun) null else sharedPhotoMapRoute(intent)
        val mapDeepLinkRoute = if (isFirstRun) null else mapDeepLinkDestination(intent)

        // 🎙️ Lecture de la commande vocale de Google Assistant (Défini dans shortcuts.xml)
        val assistantFeature = intent.getStringExtra("app_feature")

        // --- NOUVEAU : Lecture de la page de démarrage choisie par l'utilisateur ---
        // Le mode simplifié et la barre inférieure n'ont pas d'accueil : ils démarrent sur la carte (ou page choisie),
        // qui devient la racine du backstack (le retour système quitte l'app, comme depuis l'accueil).
        val simpleModeAtLaunch = AppConfig.isSimpleModeActive(sharedPref)
        val bottomNavAtLaunch = AppConfig.isBottomNavActive(sharedPref)
        val isLocationReadyAtLaunch = locationReadiness(this) == LocationReadiness.Ready
        val simpleModeHomeRoute = "map"
        val bottomNavDefaultStartupRoute = if (isLocationReadyAtLaunch) "emitters" else "map"
        val savedStartupPage = if (simpleModeAtLaunch) {
            simpleModeHomeRoute
        } else if (bottomNavAtLaunch) {
            val configured = sharedPref.getString("startup_page", "nearby") ?: "nearby"
            if (configured == "home") "nearby" else configured
        } else {
            sharedPref.getString("startup_page", "home") ?: "home"
        }

        val startupRoute = when (savedStartupPage) {
            "home" -> "home"
            "nearby" -> if (isLocationReadyAtLaunch) "emitters" else if (bottomNavAtLaunch) "map" else "home"
            "map" -> "map"
            "trips" -> "trips"
            "compass" -> "compass"
            "stats" -> "stats"
            "more" -> "more"
            else -> when {
                simpleModeAtLaunch -> simpleModeHomeRoute
                bottomNavAtLaunch -> bottomNavDefaultStartupRoute
                else -> "home"
            }
        }

        // On détermine la destination finale en fonction de la demande
        val destinationApresSplash = if (isFirstRun) {
            "first_start"
        } else if (sharedPhotoRoute != null) {
            sharedPhotoRoute
        } else if (mapDeepLinkRoute != null) {
            mapDeepLinkRoute
        } else if (isPhotoShareDeepLink) {
            "photo_share"
        } else if (resolvedDeepLinkRoute != null) {
            resolvedDeepLinkRoute
        } else if (isDeepLink) {
            // ✅ On laisse le NavHost gérer la navigation profonde
            when {
                simpleModeAtLaunch -> simpleModeHomeRoute
                bottomNavAtLaunch -> bottomNavDefaultStartupRoute
                else -> "home"
            }
        } else if (notifSupportId != null) {
            val op = notifOperator?.let { "?operator=${Uri.encode(it)}" }.orEmpty()
            "support_detail/${Uri.encode(notifSupportId)}$op"
        } else if (notifSiteId != null) {
            "site_detail/${Uri.encode(notifSiteId)}" // 🌟 Ouvre le détail si on vient de la notif
        } else if (widgetDest == "nearby") {
            "emitters" // Ouvre la page NearEmittersScreen
        } else if (widgetDest == "detail" && widgetSiteId != null) {
            "support_detail/${Uri.encode(widgetSiteId)}" // Ouvre la page SupportDetailScreen du pylône sélectionné
        } else if (widgetDest == "map") {
            "map"
        } else if (widgetDest == "bg_location_disclosure" || intent.action == "ACTION_SHOW_BG_LOCATION_DISCLOSURE") {
            "settings?section=background_disclosure"
        } else if (widgetDest == "garmin" || intent.action == "ACTION_SHOW_GARMIN_SETTINGS" || intent.data?.getQueryParameter("section") == "garmin") {
            "settings?section=garmin"
        } else if (assistantFeature != null) {
            "map" // 🗺️ Téléportation directe sur la carte si demandé par la voix !
        } else {
            // Lancement normal : on utilise le choix de l'utilisateur
            startupRoute
        }

        // --- LECTURE ET DÉTECTION DE LA LANGUE DÈS LE LANCEMENT ---
        val appPrefs = getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        AppLocale.syncApplicationLanguage(this)

        val startRoute = destinationApresSplash
        // ========================================================

        // ========================================================
        // NOUVEAU : CHARGEMENT DE TOUS LES AUTRES PARAMÈTRES
        // ========================================================
        if (!appPrefs.contains("theme_mode")) {
            // Premier lancement : Auto (0) pour Android 10+, Clair (1) pour les plus anciens
            val defaultTheme = AppConfig.defaultThemeMode()
            appPrefs.edit().putInt("theme_mode", defaultTheme).apply()
            AppConfig.themeMode.intValue = defaultTheme
        } else {
            // Lancement classique : On charge ce que l'utilisateur avait choisi
            AppConfig.themeMode.intValue = appPrefs.getInt("theme_mode", AppConfig.defaultThemeMode())
        }
        AppConfig.syncSystemNightMode(this, appPrefs, AppConfig.themeMode.intValue)
        AppConfig.isBlurEnabled.value = appPrefs.getBoolean("is_blur_enabled", true)
        AppConfig.uiMode.value = AppUiMode.fromStorageKey(
            appPrefs.getString(AppConfig.PREF_UI_MODE, AppUiMode.Auto.storageKey)
        )
        AppConfig.colorPalette.value = appPrefs.getString(AppConfig.PREF_COLOR_PALETTE, AppConfig.DEFAULT_COLOR_PALETTE) ?: AppConfig.DEFAULT_COLOR_PALETTE
        val rawMapProvider = appPrefs.getInt("map_provider", 1)
        val mapProvider = fr.geotower.utils.MapProviderRules.sanitize(rawMapProvider)
        AppConfig.mapProvider.intValue = mapProvider
        if (rawMapProvider != mapProvider) {
            appPrefs.edit().putInt("map_provider", mapProvider).apply()
        }
        AppConfig.ignStyle.intValue = appPrefs.getInt("ign_style", 0)
        AppConfig.navMode.intValue = appPrefs.getInt(AppConfig.PREF_NAV_MODE, AppConfig.DEFAULT_NAV_MODE)
        AppConfig.settingsSectionsMode.value = appPrefs.getBoolean(AppConfig.PREF_SETTINGS_SECTIONS_MODE, true)
        AppConfig.defaultOperator.value = appPrefs.getString("default_operator", "Aucun") ?: "Aucun"
        AppConfig.loadSavedFilters(appPrefs)
        // ========================================================

        // --- VÉRIFICATION DU MAGNÉTOMÈTRE (BOUSSOLE) ---
        val sensorManager =
            getSystemService(Context.SENSOR_SERVICE) as android.hardware.SensorManager
        val magneticSensor =
            sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_MAGNETIC_FIELD)
        val rotationSensor =
            sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_ROTATION_VECTOR)

        // Si le téléphone n'a ni boussole magnétique, ni vecteur de rotation, on désactive la boussole
        if (magneticSensor == null && rotationSensor == null) {
            AppConfig.hasCompass.value = false
        }

        // Initialiser l'icône et vérifier la BDD en tâche de fond dès le lancement.
        if (fr.geotower.utils.AppIconManager.currentIconRes.intValue == 0) {
            fr.geotower.utils.AppIconManager.getLogoResId(this)
        }
        lifecycleScope.launch {
            fr.geotower.data.db.runStartupDatabaseCheck(applicationContext)
        }

        setContent {
            val themeMode by AppConfig.themeMode
            val selectedPaletteKey by AppConfig.colorPalette
            val context = LocalContext.current
            val featureFlags by RemoteFeatureFlags.config

            // Écoute la réussite des téléchargements (mobile, radio, eNB/gNB) et de la génération locale de base.
            val workManager = remember { androidx.work.WorkManager.getInstance(context) }
            val databaseDownloadWorkInfos by workManager
                .getWorkInfosByTagFlow(fr.geotower.data.workers.DownloadNotificationCenter.DATABASE_DOWNLOADS_WORK_TAG)
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val localBuildWorkInfos by workManager
                .getWorkInfosForUniqueWorkFlow(fr.geotower.data.workers.LocalDbBuildWorker.UNIQUE_WORK_NAME)
                .collectAsStateWithLifecycle(initialValue = emptyList())

            LaunchedEffect(databaseDownloadWorkInfos, localBuildWorkInfos) {
                val completedDownloads = databaseDownloadWorkInfos.filter { workInfo ->
                    workInfo.state == androidx.work.WorkInfo.State.SUCCEEDED &&
                        workInfo.outputData.getBoolean(
                            fr.geotower.data.workers.DownloadNotificationCenter.KEY_SUCCESSFUL_DATABASE_DOWNLOAD,
                            false
                        )
                }
                completedDownloads.forEach { workInfo ->
                    val databaseName = workInfo.outputData.getString(
                        fr.geotower.data.workers.DownloadNotificationCenter.KEY_DATABASE_DISPLAY_NAME
                    ) ?: return@forEach
                    val isGeneration = workInfo.outputData.getBoolean(
                        fr.geotower.data.workers.DownloadNotificationCenter.KEY_IS_GENERATION,
                        false
                    )
                    AppGlobalState.enqueueDbSuccessPopup(workInfo.id.toString(), databaseName, isGeneration)
                }

                val completedBuilds = localBuildWorkInfos.filter { workInfo ->
                    workInfo.state == androidx.work.WorkInfo.State.SUCCEEDED &&
                        workInfo.outputData.getBoolean(
                            fr.geotower.data.workers.DownloadNotificationCenter.KEY_SUCCESSFUL_DATABASE_DOWNLOAD,
                            false
                        )
                }
                completedBuilds.forEach { workInfo ->
                    val databaseName = workInfo.outputData.getString(
                        fr.geotower.data.workers.DownloadNotificationCenter.KEY_DATABASE_DISPLAY_NAME
                    ) ?: return@forEach
                    val isGeneration = workInfo.outputData.getBoolean(
                        fr.geotower.data.workers.DownloadNotificationCenter.KEY_IS_GENERATION,
                        true
                    )
                    AppGlobalState.enqueueDbSuccessPopup(workInfo.id.toString(), databaseName, isGeneration)
                }

                if (completedDownloads.isNotEmpty() || completedBuilds.isNotEmpty()) {
                    // Le flux partagé a d'abord copié tous les succès dans la file.
                    workManager.pruneWork()
                }
            }
            val isDark = when (themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }

            val selectedPalette = AppColorPalette.fromKey(selectedPaletteKey)
            val baseColorScheme = if (
                selectedPalette == AppColorPalette.Dynamic &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            ) {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                appStaticColorScheme(selectedPalette, isDark)
            }

            val accessibleColorScheme = appAccessibleDarkColorScheme(baseColorScheme, isDark)
            val colorScheme = if (isDark) {
                // Le thème sombre conserve l'accent choisi et utilise des fonds en noir pur.
                accessibleColorScheme.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceContainer = Color.Black,
                    surfaceContainerHigh = Color.Black,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            } else {
                accessibleColorScheme
            }

            GeoTowerLocaleProvider {
            val txtPhotoPrepareError = stringResource(R.string.signalquest_prepare_photos_failed)
            val txtUnavailable = stringResource(R.string.appstrings_unavailable)
            GeoTowerAdaptiveInfoProvider {
            MaterialTheme(
                colorScheme = colorScheme,
                motionScheme = MotionScheme.expressive()
            ) {
                GeoTowerUiStyleProvider {
                val navController = rememberNavController()

                // 🌟 4. ÉCOUTEUR : Naviguer instantanément (QR Code, Notif, Widget)
                LaunchedEffect(Unit) {
                    launch {
                        fr.geotower.services.CarPhoneSyncBridge.phoneOpenRequests.collect { route ->
                            runCatching {
                                navController.navigate(route) { launchSingleTop = true }
                            }
                        }
                    }
                    navigateToSiteFlow.collect { destination ->
                        runCatching {
                            if (destination.startsWith("geotower://")) {
                                val uri = Uri.parse(destination)
                                val resolvedRoute = resolveGeoTowerDeepLinkRoute(uri)
                                if (resolvedRoute != null) {
                                    navController.navigate(resolvedRoute) { launchSingleTop = true }
                                } else {
                                    navController.handleDeepLink(Intent(Intent.ACTION_VIEW, uri))
                                }
                            } else if (destination == "map") {
                                navController.navigate(destination) { launchSingleTop = true }
                            } else {
                                // ✅ C'est une route interne (Widget ou ancien code)
                                navController.navigate(destination) { launchSingleTop = true }
                            }
                        }.onFailure { error ->
                            fr.geotower.utils.AppLogger.w("MainActivity", "Navigation deep link failed for $destination", error)
                        }
                    }
                }

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route?.substringBefore('?')
                val locationReadiness by rememberLocationReadinessState()
                val isLocationReady = locationReadiness == LocationReadiness.Ready
                val isBottomNavActive = AppConfig.isBottomNavActive()
                val configuredTabs = remember(AppConfig.bottomNavTabs.value) {
                    AppConfig.bottomNavTabs.value.mapNotNull { fr.geotower.ui.components.BottomNavTab.fromId(it) }
                }
                val rootTabsList = remember(configuredTabs, isLocationReady) {
                    val base = if (configuredTabs.isEmpty()) {
                        listOf("emitters", "map", "trips", "stats", "more")
                    } else {
                        configuredTabs.map { it.route } + "more"
                    }
                    if (isLocationReady) base else base.filterNot { it == "emitters" }
                }
                val bottomNavTabs = remember(rootTabsList) { rootTabsList.toSet() }
                val isStatsFilterMapRoute = (currentRoute == "map" || currentRoute?.startsWith("map") == true) && (
                    !navBackStackEntry?.arguments?.getString("statsFilterId").isNullOrBlank() ||
                    !navBackStackEntry?.arguments?.getString("adminArea").isNullOrBlank()
                )
                val isStatsSubRoute = currentRoute == DEPARTMENT_STATS_ROUTE ||
                    currentRoute == DEPARTMENT_STAT_DETAIL_ROUTE ||
                    currentRoute == "stats/frequencies/{tech}" ||
                    currentRoute == CHANGES_MAP_ROUTE
                val isTripMapRoute = (currentRoute == "map" || currentRoute?.startsWith("map") == true) &&
                    !navBackStackEntry?.arguments?.getString("tripId").isNullOrBlank()
                val isMapSubFlow = (currentRoute == "map" || currentRoute?.startsWith("map") == true) && (
                    !navBackStackEntry?.arguments?.getString("tripId").isNullOrBlank() ||
                    !navBackStackEntry?.arguments?.getString("photoDraftId").isNullOrBlank()
                )
                val bottomNavEligibleRoutes = remember {
                    fr.geotower.ui.components.BottomNavTab.entries.map { it.route }.toSet()
                }
                val isNotificationHistoryRoute = currentRoute == "notification_history"
                val isDiagnosticRoute = currentRoute == "diagnostic"
                val isNonRailRoute = currentRoute == null ||
                    currentRoute == "first_start" ||
                    currentRoute == "home" ||
                    currentRoute == "share_router"
                val isMapRoute = currentRoute == "map" || currentRoute?.startsWith("map") == true || currentRoute == "fh_map" || currentRoute == CHANGES_MAP_ROUTE
                val isSwipeBetweenTabsEnabled = isBottomNavActive && currentRoute in bottomNavTabs && !isMapSubFlow && !isMapRoute
                val bottomNavStartRoute = if (destinationApresSplash in bottomNavTabs) destinationApresSplash else "map"
                val resolvedPopUpRoute = if (bottomNavStartRoute == "map") "map" else bottomNavStartRoute

                val tabFocusManager = androidx.compose.ui.platform.LocalFocusManager.current
                val tabKeyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

                val adaptiveInfo = LocalGeoTowerAdaptiveInfo.current
                val isNavBarRoute = isBottomNavActive && !isNonRailRoute && (!isMapSubFlow || isTripMapRoute)
                val useNavigationRail = adaptiveInfo.supportsSplitPane && isNavBarRoute
                val navBackStack by navController.currentBackStack.collectAsStateWithLifecycle()
                val activeRootNavRoute = when {
                    isTripMapRoute -> if ("trips" in bottomNavTabs) "trips" else "more"
                    isStatsFilterMapRoute || isStatsSubRoute -> if ("stats" in bottomNavTabs) "stats" else "more"
                    isNotificationHistoryRoute -> "more"
                    isDiagnosticRoute -> {
                        val prev = navController.previousBackStackEntry?.destination?.route?.substringBefore('?')
                        when {
                            prev in bottomNavTabs -> prev
                            else -> "more"
                        }
                    }
                    currentRoute in bottomNavTabs -> currentRoute
                    currentRoute in bottomNavEligibleRoutes -> "more"
                    else -> {
                        val ancestorRootRoute = navBackStack.asReversed()
                            .mapNotNull { it.destination.route?.substringBefore('?') }
                            .firstOrNull { it in bottomNavEligibleRoutes }
                        when {
                            ancestorRootRoute in bottomNavTabs -> ancestorRootRoute
                            ancestorRootRoute != null -> "more"
                            else -> currentRoute
                        }
                    }
                }

                val onNavigateTab: (String) -> Unit = remember(
                    navController,
                    resolvedPopUpRoute,
                    activeRootNavRoute,
                    tabFocusManager,
                    tabKeyboardController
                ) {
                    { targetRoute ->
                        tabFocusManager.clearFocus(force = true)
                        tabKeyboardController?.hide()

                        fun hasMapSubArguments(entry: androidx.navigation.NavBackStackEntry?): Boolean {
                            val args = entry?.arguments ?: return false
                            return !args.getString("statsFilterId").isNullOrBlank() ||
                                !args.getString("adminArea").isNullOrBlank() ||
                                !args.getString("tripId").isNullOrBlank() ||
                                !args.getString("photoDraftId").isNullOrBlank()
                        }

                        val currentEntry = navController.currentBackStackEntry
                        val currentDest = currentEntry?.destination?.route?.substringBefore('?')
                        val currentHasMapSubArgs = currentDest == "map" && hasMapSubArguments(currentEntry)
                        if (currentDest == targetRoute && !currentHasMapSubArgs) {
                            return@remember
                        }

                        val isSameTabRetap = targetRoute == activeRootNavRoute
                        val hasPlainTargetOnStack = navController.currentBackStack.value.any { entry ->
                            val route = entry.destination.route?.substringBefore('?')
                            route == targetRoute && (route != "map" || !hasMapSubArguments(entry))
                        }

                        // Re-clic sur l'onglet déjà actif (depuis une sous-page) :
                        // on dépile pour revenir à la page de base de cet onglet.
                        if (isSameTabRetap) {
                            if (hasPlainTargetOnStack) {
                                if (targetRoute == "map") {
                                    while (true) {
                                        val top = navController.currentBackStackEntry
                                        val topRoute = top?.destination?.route?.substringBefore('?')
                                        if (topRoute == "map" && !hasMapSubArguments(top)) break
                                        if (!navController.popBackStack()) break
                                    }
                                    return@remember
                                }
                                val popped = runCatching {
                                    navController.popBackStack(targetRoute, inclusive = false)
                                }.getOrDefault(false)
                                if (popped) {
                                    return@remember
                                }
                            }
                            try {
                                navController.navigate(targetRoute) {
                                    popUpTo(resolvedPopUpRoute) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = false
                                }
                            } catch (_: Exception) {
                                runCatching {
                                    navController.navigate(targetRoute) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                            return@remember
                        }

                        // Si on quitte une carte filtrée/trajet pour ouvrir la carte normale :
                        if (targetRoute == "map" && currentHasMapSubArgs) {
                            if (hasPlainTargetOnStack) {
                                while (true) {
                                    val top = navController.currentBackStackEntry
                                    val topRoute = top?.destination?.route?.substringBefore('?')
                                    if (topRoute == "map" && !hasMapSubArguments(top)) break
                                    if (!navController.popBackStack()) break
                                }
                                return@remember
                            }
                            try {
                                navController.navigate("map") {
                                    popUpTo(resolvedPopUpRoute) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            } catch (_: Exception) {
                                runCatching {
                                    navController.navigate("map") {
                                        launchSingleTop = true
                                    }
                                }
                            }
                            return@remember
                        }

                        // Changement d'onglet (clic ou glissement vers un autre onglet) :
                        // on sauvegarde l'onglet courant et on restaure la page qui était ouverte sur la cible.
                        // Si la restauration d'état échoue ou laisse sur la même route (ex. après un
                        // envoi/partage photo ou une pile corrompue), on retombe sur une navigation propre.
                        try {
                            navController.navigate(targetRoute) {
                                popUpTo(resolvedPopUpRoute) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        } catch (_: Exception) {
                            runCatching {
                                navController.navigate(targetRoute) {
                                    popUpTo(resolvedPopUpRoute) {
                                        saveState = false
                                    }
                                    launchSingleTop = true
                                    restoreState = false
                                }
                            }
                        }
                        val afterDest = navController.currentBackStackEntry?.destination?.route?.substringBefore('?')
                        if (afterDest == currentDest && currentDest != targetRoute) {
                            runCatching {
                                navController.navigate(targetRoute) {
                                    popUpTo(resolvedPopUpRoute) {
                                        saveState = false
                                    }
                                    launchSingleTop = true
                                    restoreState = false
                                }
                            }
                        }
                    }
                }

                var navDragPreviewTab by remember { mutableStateOf<fr.geotower.ui.components.BottomNavTab?>(null) }
                LaunchedEffect(isNavBarRoute) {
                    if (!isNavBarRoute) navDragPreviewTab = null
                }
                val rootUiStyle = LocalGeoTowerUiStyle.current
                val liquidGlassBackdrop = fr.geotower.ui.components.rememberLiquidGlassBackdropState(
                    enabled = fr.geotower.ui.components.isLiveLiquidGlassActive(useOneUi = rootUiStyle.useOneUi)
                )

                CompositionLocalProvider(
                    fr.geotower.ui.components.LocalLiquidGlassBackdrop provides liquidGlassBackdrop
                ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    ),
                    bottomBar = {
                        if (isNavBarRoute && !useNavigationRail) {
                            fr.geotower.ui.components.GeoTowerBottomNavBar(
                                currentRoute = activeRootNavRoute,
                                onNavigate = onNavigateTab,
                                onDragPreviewChange = { navDragPreviewTab = it }
                            )
                        }
                    }
                ) { innerPadding ->
                    val uiStyle = LocalGeoTowerUiStyle.current
                    val rootBottomPadding = 0.dp
                    val layoutDirection = LocalLayoutDirection.current
                    val isNavRailRight = AppConfig.navRailSide.intValue == AppConfig.NAV_RAIL_SIDE_RIGHT
                    val isRailHiddenForSplitPane by fr.geotower.ui.components.NavRailVisibilityState.hiddenForSplitPane
                    val isRailVisible = useNavigationRail && !isRailHiddenForSplitPane
                    val railReservedPadding = if (isRailVisible && uiStyle.useOneUi) {
                        uiStyle.sizing.component(68.dp) + uiStyle.sizing.spacing(24.dp)
                    } else {
                        0.dp
                    }
                    // On conserve la marge du rail sur screenPadding même pendant la transition vers
                    // un sous-flux carte (isMapSubFlow, ex. ouverture d'un trajet) qui n'utilise pas
                    // screenPadding : sans cela, la liste des trajets se décale d'un coup dans la
                    // zone de la barre de navigation pendant l'animation de sortie.
                    val screenPaddingRailReserved = if (
                        adaptiveInfo.supportsSplitPane && isBottomNavActive && !isNonRailRoute &&
                        !isRailHiddenForSplitPane && uiStyle.useOneUi
                    ) {
                        uiStyle.sizing.component(68.dp) + uiStyle.sizing.spacing(24.dp)
                    } else {
                        0.dp
                    }
                    val uploadBannerContext = androidx.compose.ui.platform.LocalContext.current
                    val uploadWorkInfos by remember(uploadBannerContext) {
                        androidx.work.WorkManager.getInstance(uploadBannerContext)
                            .getWorkInfosByTagFlow(fr.geotower.data.workers.SignalQuestUploadScheduler.GLOBAL_TAG)
                    }.collectAsStateWithLifecycle(initialValue = emptyList())
                    var uploadBannerBottomDp by remember { mutableStateOf(0.dp) }
                    val isUploadBannerRoute = currentRoute != "first_start" &&
                        currentRoute != "upload_queue"
                    val effectiveScreenTopPadding by androidx.compose.animation.core.animateDpAsState(
                        targetValue = if (isUploadBannerRoute && uploadBannerBottomDp > 0.dp) {
                            uploadBannerBottomDp + uiStyle.sizing.spacing(6.dp)
                        } else {
                            innerPadding.calculateTopPadding()
                        },
                        label = "uploadBannerScreenTopPadding"
                    )
                    val screenPadding = PaddingValues(
                        start = innerPadding.calculateStartPadding(layoutDirection) + if (!isNavRailRight) screenPaddingRailReserved else 0.dp,
                        top = effectiveScreenTopPadding,
                        end = innerPadding.calculateEndPadding(layoutDirection) + if (isNavRailRight) screenPaddingRailReserved else 0.dp,
                        bottom = 0.dp
                    )

                    val mapFactory = MapViewModelFactory(repository, radioRepository)
                    val sharedMapViewModel: MapViewModel = viewModel(factory = mapFactory)

                    val haptic = LocalHapticFeedback.current
                    val isRtl = layoutDirection == LayoutDirection.Rtl

                    val isFloatingRailOverlay = isRailVisible && uiStyle.useOneUi
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (isRailVisible && !isFloatingRailOverlay && !isNavRailRight) {
                            fr.geotower.ui.components.GeoTowerNavigationRail(
                                currentRoute = activeRootNavRoute,
                                onNavigate = onNavigateTab,
                                onDragPreviewChange = { navDragPreviewTab = it },
                                isEndSide = false
                            )
                        }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clipToBounds()
                            .rootTabSwipe(
                                enabled = isSwipeBetweenTabsEnabled && !useNavigationRail,
                                isRtl = isRtl,
                                rootTabsList = rootTabsList,
                                currentRoute = currentRoute,
                                onNavigate = onNavigateTab
                            )
                    ) {
                        val slideSpec = if (PowerProfile.isEcoPlus) snap<IntOffset>() else tween<IntOffset>(durationMillis = 300, easing = FastOutSlowInEasing)
                        val fadeSpec = if (PowerProfile.isEcoPlus) snap<Float>() else tween<Float>(durationMillis = 200)

                        CompositionLocalProvider(
                            fr.geotower.ui.components.LocalGeoTowerBottomBarPadding provides innerPadding.calculateBottomPadding(),
                            fr.geotower.ui.components.LocalGeoTowerNavRailStartPadding provides (
                                if (isFloatingRailOverlay && !isNavRailRight) railReservedPadding else 0.dp
                            ),
                            fr.geotower.ui.components.LocalGeoTowerNavRailEndPadding provides (
                                if (isFloatingRailOverlay && isNavRailRight) railReservedPadding else 0.dp
                            ),
                            fr.geotower.ui.components.LocalGeoTowerUploadBannerBottom provides uploadBannerBottomDp,
                            // Empêche tout composant interne au NavHost de référencer par erreur le backdrop parent
                            // (ce qui créerait un cycle RenderNode -> crash SIGSEGV dans libhwui.so).
                            fr.geotower.ui.components.LocalLiquidGlassBackdrop provides null
                        ) {
                        NavHost(
                            navController = navController,
                            startDestination = startRoute,
                            modifier = Modifier
                                .fillMaxSize()
                                .liquidGlassBackdropSource(liquidGlassBackdrop),
                            enterTransition = {
                                if (useNavigationRail) {
                                    fadeIn(fadeSpec)
                                } else {
                                    val dir = getTabSlideDirection(initialState, targetState, rootTabsList, isRtl)
                                    if (dir != null) {
                                        slideInHorizontally(slideSpec) { width -> width * dir }
                                    } else {
                                        fadeIn(fadeSpec)
                                    }
                                }
                            },
                            exitTransition = {
                                if (useNavigationRail) {
                                    fadeOut(fadeSpec)
                                } else {
                                    val dir = getTabSlideDirection(initialState, targetState, rootTabsList, isRtl)
                                    if (dir != null) {
                                        slideOutHorizontally(slideSpec) { width -> -width * dir }
                                    } else {
                                        fadeOut(fadeSpec)
                                    }
                                }
                            },
                            popEnterTransition = {
                                if (useNavigationRail) {
                                    fadeIn(fadeSpec)
                                } else {
                                    val dir = getTabSlideDirection(initialState, targetState, rootTabsList, isRtl)
                                    if (dir != null) {
                                        slideInHorizontally(slideSpec) { width -> width * dir }
                                    } else {
                                        fadeIn(fadeSpec)
                                    }
                                }
                            },
                            popExitTransition = {
                                if (useNavigationRail) {
                                    fadeOut(fadeSpec)
                                } else {
                                    val dir = getTabSlideDirection(initialState, targetState, rootTabsList, isRtl)
                                    if (dir != null) {
                                        slideOutHorizontally(slideSpec) { width -> -width * dir }
                                    } else {
                                        fadeOut(fadeSpec)
                                    }
                                }
                            }
                        ) {

                            // Tuto
                            composable("first_start") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.FIRST_START)) {
                                        FirstStartScreen(
                                            repository = repository,
                                            onFinished = {
                                                sharedPref.edit().putBoolean("isFirstRun", false)
                                                    .apply()
                                                // Le tuto propose le mode simplifié : on relit le
                                                // choix ici pour atterrir sur la bonne racine.
                                                navController.navigate(AppConfig.homeRoute(this@MainActivity)) {
                                                    popUpTo("first_start") { inclusive = true }
                                                }
                                            }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) {
                                            sharedPref.edit().putBoolean("isFirstRun", false).apply()
                                            navController.navigate(AppConfig.homeRoute(this@MainActivity)) {
                                                popUpTo("first_start") { inclusive = true }
                                            }
                                        }
                                    }
                                }
                            }

                            // Home
                            composable("home") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    HomeScreen(navController)
                                }
                            }

                            composable("help") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.HELP)) {
                                        HelpScreen(navController)
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // Carte
                            composable(
                                route = "map?photoDraftId={photoDraftId}&tripId={tripId}&tripMode={tripMode}&focusLat={focusLat}&focusLon={focusLon}&compareSlot={compareSlot}&statsFilterId={statsFilterId}&adminArea={adminArea}",
                                arguments = listOf(
                                    navArgument("photoDraftId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    // Non nul ⇒ la carte s'ouvre en mode planificateur sur ce trajet.
                                    navArgument("tripId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    // « view » (défaut), « edit » ou « follow ». Voir TripMapMode.
                                    navArgument("tripMode") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("focusLat") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("focusLon") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("compareSlot") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("statsFilterId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("adminArea") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { backStackEntry ->
                                val photoDraftId = backStackEntry.arguments?.getString("photoDraftId")
                                val plannedTripId = backStackEntry.arguments?.getString("tripId")
                                val plannedTripMode = backStackEntry.arguments?.getString("tripMode")
                                val focusLat = backStackEntry.arguments?.getString("focusLat")?.toDoubleOrNull()
                                val focusLon = backStackEntry.arguments?.getString("focusLon")?.toDoubleOrNull()
                                val compareSlot = backStackEntry.arguments?.getString("compareSlot")
                                val statsFilterId = backStackEntry.arguments?.getString("statsFilterId")
                                val adminArea = backStackEntry.arguments?.getString("adminArea")
                                Box(modifier = Modifier.padding(bottom = rootBottomPadding)) { // MapScreen edge-to-edge
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.MAP)) {
                                        // Mode simplifié : la carte est la racine, le tiroir remplace
                                        // l'accueil. Il n'enveloppe que cette destination.
                                        if (AppConfig.simpleModeActive()) {
                                            val drawerState = rememberDrawerState(DrawerValue.Closed)
                                            val drawerScope = rememberCoroutineScope()
                                            fr.geotower.ui.components.SimpleModeDrawer(
                                                navController = navController,
                                                drawerState = drawerState
                                            ) {
                                                MapSupportWrapperScreen(
                                                    navController = navController,
                                                    viewModel = sharedMapViewModel,
                                                    repository = repository,
                                                    radioRepository = radioRepository,
                                                    photoDraftId = photoDraftId,
                                                    plannedTripId = plannedTripId,
                                                    plannedTripMode = plannedTripMode,
                                                    focusLat = focusLat,
                                                    focusLon = focusLon,
                                                    compareSlot = compareSlot,
                                                    statsFilterId = statsFilterId,
                                                    adminArea = adminArea,
                                                    onOpenSimpleModeMenu = {
                                                        drawerScope.launch { drawerState.open() }
                                                    }
                                                )
                                            }
                                        } else {
                                            MapSupportWrapperScreen(
                                                navController = navController,
                                                viewModel = sharedMapViewModel,
                                                repository = repository,
                                                radioRepository = radioRepository,
                                                photoDraftId = photoDraftId,
                                                plannedTripId = plannedTripId,
                                                plannedTripMode = plannedTripMode,
                                                focusLat = focusLat,
                                                focusLon = focusLon,
                                                compareSlot = compareSlot,
                                                statsFilterId = statsFilterId,
                                                adminArea = adminArea
                                            )
                                        }
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // Trajets : la liste des tournées, ouverte depuis la boîte à outils de
                            // la carte. Créer ou ouvrir un trajet rouvre la carte en mode
                            // planificateur, parce que c'est elle qui porte les marqueurs, les
                            // filtres et la recherche dont l'édition a besoin.
                            composable(
                                route = "trips",
                                // Cible du clic sur un rappel de trajet.
                                deepLinks = listOf(navDeepLink { uriPattern = "geotower://trips" })
                            ) {
                                val tripsContext = androidx.compose.ui.platform.LocalContext.current
                                val tripsLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (!featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.TRIPS)) {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                        return@Box
                                    }
                                    fr.geotower.ui.screens.trips.TripsScreen(
                                        navController = navController,
                                        onCreateTrip = {
                                            val plan = fr.geotower.data.trip.TripPlanStore.newPlan(
                                                name = fr.geotower.ui.screens.trips.defaultTripName(
                                                    context = tripsContext,
                                                    millis = System.currentTimeMillis(),
                                                    locale = tripsLocale
                                                )
                                            )
                                            fr.geotower.data.trip.TripPlanStore.save(tripsContext, plan)
                                            // Un trajet qu'on vient de créer est vide : il s'ouvre
                                            // directement en édition, pas en consultation.
                                            navController.navigate(
                                                "map?tripId=${Uri.encode(plan.id)}&tripMode=edit"
                                            )
                                        },
                                        onOpenTrip = { id ->
                                            // Clic sur une tournée déjà tracée : on la regarde, et
                                            // deux boutons proposent de la suivre ou de la modifier.
                                            navController.navigate("map?tripId=${Uri.encode(id)}")
                                        },
                                        onFollowTrip = { id ->
                                            if (fr.geotower.services.CarSessionStatus.isActive.value) {
                                                fr.geotower.services.CarPhoneSyncBridge.sendCommand(
                                                    fr.geotower.services.CarCommand.StartTripOnCar(id)
                                                )
                                            }
                                            navController.navigate(
                                                "map?tripId=${Uri.encode(id)}&tripMode=follow"
                                            )
                                        }
                                    )
                                }
                            }

                            // Boussole
                            composable("compass") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.COMPASS)) {
                                        CompassScreen(
                                            navController = navController,
                                            viewModel = sharedMapViewModel
                                        )
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // Statistiques
                            composable("stats") {
                                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.STATS)) {
                                    Box(modifier = Modifier.padding(bottom = rootBottomPadding)) {
                                        // ✅ AJOUT DU REPOSITORY ICI 👇
                                        StatisticsWrapperScreen(
                                            navController = navController,
                                            repository = repository,
                                            radioRepository = radioRepository,
                                            mapViewModel = sharedMapViewModel,
                                            contentPadding = screenPadding
                                        )
                                    }
                                } else {
                                    Box(modifier = Modifier.padding(screenPadding)) {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // Carte des changements et nouveautés ANFR (plein écran / borderless)
                            composable(CHANGES_MAP_ROUTE) {
                                Box(modifier = Modifier.padding(bottom = rootBottomPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.MAP)) {
                                        ChangesMapScreen(
                                            navController = navController,
                                            onOpenSupportDetail = { supId ->
                                                navController.navigate("support_detail/$supId")
                                            }
                                        )
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // Carte dédiée aux faisceaux hertziens (FH) et sélection d'opérateurs
                            composable(FH_MAP_ROUTE) {
                                Box(modifier = Modifier.padding(bottom = rootBottomPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.MAP)) {
                                        FhMapScreen(
                                            navController = navController,
                                            repository = repository
                                        )
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // Statistiques par département (tables dept_stat_* de la base)
                            composable(DEPARTMENT_STATS_ROUTE) {
                                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.STATS)) {
                                    Box(modifier = Modifier.padding(bottom = rootBottomPadding)) {
                                        DepartmentStatsWrapperScreen(
                                            navController = navController,
                                            repository = repository,
                                            radioRepository = radioRepository,
                                            mapViewModel = sharedMapViewModel,
                                            contentPadding = screenPadding
                                        )
                                    }
                                } else {
                                    Box(modifier = Modifier.padding(screenPadding)) {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            composable(
                                route = DEPARTMENT_STAT_DETAIL_ROUTE,
                                arguments = listOf(navArgument("deptCode") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val deptCode = backStackEntry.arguments?.getString("deptCode").orEmpty()
                                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.STATS)) {
                                    Box(modifier = Modifier.padding(bottom = rootBottomPadding)) {
                                        DepartmentStatDetailWrapperScreen(
                                            navController = navController,
                                            repository = repository,
                                            radioRepository = radioRepository,
                                            mapViewModel = sharedMapViewModel,
                                            deptCode = deptCode,
                                            contentPadding = screenPadding
                                        )
                                    }
                                } else {
                                    Box(modifier = Modifier.padding(screenPadding)) {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // Paramètres
                            composable(
                                route = "settings?section={section}&target_map={targetMapFilename}&profile_data={profileData}",
                                arguments = listOf(
                                    navArgument("section") { type = NavType.StringType; nullable = true; defaultValue = null },
                                    navArgument("targetMapFilename") { type = NavType.StringType; nullable = true; defaultValue = null },
                                    navArgument("profileData") { type = NavType.StringType; nullable = true; defaultValue = null }
                                ),
                                deepLinks = listOf(
                                    navDeepLink { uriPattern = "geotower://settings?section={section}&target_map={targetMapFilename}&profile_data={profileData}" },
                                    navDeepLink { uriPattern = "geotower://settings?section={section}" },
                                    navDeepLink { uriPattern = "geotower://profile?data={profileData}" },
                                    navDeepLink { uriPattern = "geotower://profile" },
                                    navDeepLink { uriPattern = "geotower://preference_profiles" }
                                )
                            ) { backStackEntry ->
                                val section = backStackEntry.arguments?.getString("section")
                                val targetMapFilename = backStackEntry.arguments?.getString("targetMapFilename")
                                val profileData = backStackEntry.arguments?.getString("profileData")
                                @Suppress("DEPRECATION")
                                val matchedDeepLinkHost = backStackEntry.arguments
                                    ?.getParcelable<Intent>(androidx.navigation.NavController.KEY_DEEP_LINK_INTENT)
                                    ?.data
                                    ?.host
                                val effectiveSection = section ?: when {
                                    profileData != null -> "preference_profiles"
                                    matchedDeepLinkHost == "profile" || matchedDeepLinkHost == "preference_profiles" -> "preference_profiles"
                                    else -> null
                                }
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SETTINGS)) {
                                        SettingsScreen(
                                            navController = navController,
                                            repository = repository,
                                            initialSection = effectiveSection,
                                            targetOfflineMapFilename = targetMapFilename,
                                            initialProfileData = profileData
                                        )
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // Detail des frequences des statistiques
                            composable(
                                route = "stats/frequencies/{tech}",
                                arguments = listOf(navArgument("tech") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val tech = backStackEntry.arguments?.getString("tech").orEmpty()
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (
                                        featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.STATS) &&
                                        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.STATS_FREQUENCY_DETAILS)
                                    ) {
                                        FrequencyStatsWrapperScreen(
                                            navController = navController,
                                            repository = repository,
                                            radioRepository = radioRepository,
                                            mapViewModel = sharedMapViewModel,
                                            tech = tech
                                        )
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // Emetteurs
                            composable("emitters") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.NEARBY)) {
                                        NearEmittersSupportWrapperScreen(navController, repository, radioRepository)
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // À propos
                            composable("about") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.ABOUT)) {
                                        AboutScreen(navController)
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // Évolution de l'application et changelogs complets
                            composable(
                                route = "changelogs",
                                deepLinks = listOf(navDeepLink { uriPattern = "geotower://changelogs" })
                            ) {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    ChangelogHistoryScreen(navController)
                                }
                            }

                            // Plus (mode barre inférieure)
                            composable("more") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    fr.geotower.ui.screens.more.MoreScreen(navController)
                                }
                            }

                            // Conditions d'utilisation & confidentialité (toujours accessible, page légale)
                            composable("terms") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    fr.geotower.ui.screens.terms.TermsScreen(navController)
                                }
                            }

                            composable(
                                route = "diagnostic",
                                deepLinks = listOf(navDeepLink { uriPattern = "geotower://diagnostic" })
                            ) {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.DIAGNOSTIC)) {
                                        DiagnosticScreen(navController)
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            composable(
                                route = "network_log",
                                deepLinks = listOf(navDeepLink { uriPattern = "geotower://network_log" })
                            ) {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    NetworkLogScreen(navController)
                                }
                            }

                            // Explorateur read-only des trois bases SQLite locales.
                            composable("database_viewer") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    DatabaseViewerScreen(navController)
                                }
                            }

                            composable("database_viewer_info") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    DatabaseViewerInfoScreen(navController)
                                }
                            }

                            // Mes signalements (ouvert depuis Réglages ▸ Préférences, et cible du
                            // clic sur les notifications de signalement).
                            composable(
                                route = "photo_reports",
                                deepLinks = listOf(navDeepLink { uriPattern = "geotower://photo_reports" })
                            ) {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    fr.geotower.ui.screens.settings.PhotoReportsScreen(
                                        navController = navController,
                                        repository = repository
                                    )
                                }
                            }

                            // Sauvegarde et restauration des données personnelles (ouvert depuis
                            // les Réglages). L'import y est additif : voir AppBackupManager.
                            composable(
                                route = "backup",
                                deepLinks = listOf(navDeepLink { uriPattern = "geotower://backup" })
                            ) {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    fr.geotower.ui.screens.settings.BackupScreen(
                                        navController = navController
                                    )
                                }
                            }

                            // Sites/opérateurs masqués localement, restaurables indépendamment.
                            composable(
                                route = "hidden_sites",
                                deepLinks = listOf(navDeepLink { uriPattern = "geotower://hidden_sites" })
                            ) {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    HiddenSitesScreen(
                                        navController = navController,
                                        repository = repository
                                    )
                                }
                            }

                            // Photos favorites (ouvert depuis Réglages ▸ Préférences)
                            composable("photos_favorites") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    PhotosFavoritesScreen(
                                        navController = navController,
                                        repository = repository
                                    )
                                }
                            }

                            // Provenance des données (5 crans de traitement local), ouvert depuis Réglages.
                            // Les réglages des pannes y vivent désormais : le lien
                            // profond historique `geotower://outage_source`, encore porté par les
                            // notifications de récupération déjà postées, atterrit donc ici.
                            composable(
                                route = "local_mode",
                                deepLinks = listOf(
                                    navDeepLink { uriPattern = "geotower://local_mode" },
                                    navDeepLink { uriPattern = "geotower://outage_source" }
                                )
                            ) {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    fr.geotower.ui.screens.settings.LocalModeScreen(
                                        navController = navController,
                                        repository = repository
                                    )
                                }
                            }

                            // Aiguillage vers les journaux locaux (photos envoyées, signalements, partages, notifications).
                            composable(
                                route = "share_router?draftId={draftId}",
                                arguments = listOf(
                                    navArgument("draftId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { backStackEntry ->
                                val draftId = backStackEntry.arguments?.getString("draftId").orEmpty()
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    ShareRouterScreen(
                                        draftId = draftId,
                                        onSendToSitePhoto = { id ->
                                            navController.navigate("map?photoDraftId=${Uri.encode(id)}") {
                                                popUpTo("share_router?draftId={draftId}") { inclusive = true }
                                            }
                                        },
                                        onImportedToSpeedtests = {
                                            navController.navigate("speedtests") {
                                                popUpTo("share_router?draftId={draftId}") { inclusive = true }
                                            }
                                        },
                                        onCancel = {
                                            if (navController.previousBackStackEntry != null) {
                                                navController.popBackStack()
                                            } else {
                                                navController.navigate(startupRoute) {
                                                    popUpTo("share_router?draftId={draftId}") { inclusive = true }
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            composable("speedtests") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    SpeedtestsScreen(
                                        onBack = {
                                            if (navController.previousBackStackEntry != null) {
                                                navController.popBackStack()
                                            } else {
                                                navController.navigate(startupRoute) {
                                                    popUpTo("speedtests") { inclusive = true }
                                                }
                                            }
                                        },
                                        onOpenEntry = { entryId ->
                                            navController.navigate("speedtests/${Uri.encode(entryId)}") {
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                }
                            }

                            composable(
                                route = "speedtests/{entryId}",
                                arguments = listOf(navArgument("entryId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val entryId = backStackEntry.arguments?.getString("entryId").orEmpty()
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    SpeedtestDetailScreen(
                                        entryId = entryId,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }

                            val openPhotoUploadSite: (String, String) -> Unit = { supportId, operator ->
                                lifecycleScope.launch {
                                    val targetAntenna = withContext(Dispatchers.IO) {
                                        val operatorKey = OperatorColors.keyFor(operator)
                                        val antennas = repository.getAntennasByExactId(supportId)
                                        antennas.firstOrNull { antenna ->
                                            val antennaKeys = OperatorColors.keysFor(antenna.operateur)
                                            val signalQuestOperator = SignalQuestOperators.operatorParamFor(antenna.operateur)
                                            (operatorKey != null && operatorKey in antennaKeys) ||
                                                signalQuestOperator.equals(operator, ignoreCase = true)
                                        } ?: antennas.firstOrNull()
                                    }

                                    if (targetAntenna != null) {
                                        getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
                                            .edit()
                                            .putFloat("clicked_lat", targetAntenna.latitude.toFloat())
                                            .putFloat("clicked_lon", targetAntenna.longitude.toFloat())
                                            .apply()
                                        navController.navigate("site_detail/${Uri.encode(targetAntenna.idAnfr)}")
                                    } else {
                                        val operatorParam = OperatorColors.keyFor(operator)
                                            ?.let { "?operator=${Uri.encode(it)}" }
                                            .orEmpty()
                                        navController.navigate("support_detail/${Uri.encode(supportId)}$operatorParam")
                                    }
                                }
                            }

                            val openShareHistoryEntry: (fr.geotower.data.share.ShareHistoryEntry) -> Unit = { entry ->
                                val isMapEntry = entry.kind == ShareHistoryStore.KIND_MAP
                                if (!isMapEntry && entry.latitude != null && entry.longitude != null) {
                                    getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
                                        .edit()
                                        .putFloat("clicked_lat", entry.latitude.toFloat())
                                        .putFloat("clicked_lon", entry.longitude.toFloat())
                                        .apply()
                                }
                                if (isMapEntry && entry.latitude != null && entry.longitude != null) {
                                    val editor = getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
                                        .edit()
                                        .putFloat("last_map_lat", entry.latitude.toFloat())
                                        .putFloat("last_map_lon", entry.longitude.toFloat())
                                    entry.mapZoom?.let { zoom ->
                                        editor.putFloat(
                                            "last_map_zoom",
                                            zoom.coerceIn(MAP_DEEP_LINK_MIN_ZOOM, MAP_DEEP_LINK_MAX_ZOOM).toFloat()
                                        )
                                    }
                                    editor.apply()
                                }
                                val route = when (entry.kind) {
                                    ShareHistoryStore.KIND_MAP ->
                                        "map".takeIf { entry.latitude != null && entry.longitude != null }
                                    ShareHistoryStore.KIND_MOBILE_SITE,
                                    ShareHistoryStore.KIND_FIELD_COPY ->
                                        entry.stationId.takeIf { it.isNotBlank() }
                                            ?.let { "site_detail/${Uri.encode(it)}" }
                                            ?: entry.supportId.takeIf { it.isNotBlank() }
                                                ?.let { "support_detail/${Uri.encode(it)}" }
                                    ShareHistoryStore.KIND_RADIO_SITE,
                                    ShareHistoryStore.KIND_RADIO_FIELD_COPY ->
                                        entry.stationId.takeIf { it.isNotBlank() }
                                            ?.let { "radio_site_detail/${Uri.encode(it)}/${Uri.encode(entry.supportId)}" }
                                            ?: entry.supportId.takeIf { it.isNotBlank() }
                                                ?.let { "support_detail/${Uri.encode(it)}" }
                                    else ->
                                        entry.supportId.takeIf { it.isNotBlank() }
                                            ?.let { "support_detail/${Uri.encode(it)}" }
                                }
                                if (route != null) {
                                    navController.navigate(route)
                                } else {
                                    Toast.makeText(
                                        this@MainActivity,
                                        getString(R.string.share_history_open_unavailable),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }

                            val openNotificationHistoryEntry: (fr.geotower.data.notifications.NotificationHistoryEntry) -> Unit = { entry ->
                                val target = entry.target
                                val opened = when {
                                    target.isBlank() -> false

                                    target.startsWith("geotower://") -> {
                                        val uri = Uri.parse(target)
                                        val internalRoute = resolveGeoTowerDeepLinkRoute(uri)
                                        if (internalRoute != null) {
                                            runCatching { navController.navigate(internalRoute) { launchSingleTop = true } }.isSuccess
                                        } else {
                                            navController.handleDeepLink(Intent(Intent.ACTION_VIEW, uri))
                                        }
                                    }

                                    entry.type == NotificationHistoryStore.TYPE_PDF_REPORT ->
                                        runCatching {
                                            startActivity(
                                                Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(Uri.parse(target), "application/pdf")
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                            )
                                        }.isSuccess

                                    target.startsWith("http") ->
                                        runCatching {
                                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                                        }.isSuccess

                                    else -> runCatching { navController.navigate(target) }.isSuccess
                                }
                                if (!opened) {
                                    Toast.makeText(
                                        this@MainActivity,
                                        getString(R.string.notification_history_open_unavailable),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }

                            composable(
                                route = "histories?pane={pane}",
                                arguments = listOf(
                                    navArgument("pane") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { backStackEntry ->
                                val initialPane = backStackEntry.arguments?.getString("pane")
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    fr.geotower.ui.screens.settings.HistoriesScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onOpenPhotoUploadHistory = { navController.navigate("photo_upload_history") },
                                        onOpenPhotoReports = { navController.navigate("photo_reports") },
                                        onOpenShareHistory = { navController.navigate("share_history") },
                                        onOpenNotificationHistory = { navController.navigate("notification_history") },
                                        onOpenTripHistory = { navController.navigate("trip_history") },
                                        initialPane = initialPane,
                                        onCloseInitialPane = { navController.popBackStack() },
                                        splitPaneContent = { pane, onClose ->
                                            when (pane) {
                                                fr.geotower.ui.screens.settings.HistoriesPane.PHOTO_UPLOAD_HISTORY -> {
                                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.PHOTO_UPLOAD_HISTORY)) {
                                                        PhotoUploadHistoryScreen(
                                                            onNavigateBack = onClose,
                                                            onOpenUploadQueue = {
                                                                navController.navigate("photo_upload_history?openQueue=true") {
                                                                    launchSingleTop = true
                                                                }
                                                            },
                                                            onOpenSite = openPhotoUploadSite,
                                                            allowSplitPane = false
                                                        )
                                                    }
                                                }
                                                fr.geotower.ui.screens.settings.HistoriesPane.PHOTO_REPORTS -> {
                                                    fr.geotower.ui.screens.settings.PhotoReportsScreen(
                                                        navController = navController,
                                                        repository = repository,
                                                        isSplitScreen = true,
                                                        onCloseSplitScreen = onClose
                                                    )
                                                }
                                                fr.geotower.ui.screens.settings.HistoriesPane.SHARE_HISTORY -> {
                                                    ShareHistoryScreen(
                                                        onNavigateBack = onClose,
                                                        onOpenEntry = openShareHistoryEntry
                                                    )
                                                }
                                                fr.geotower.ui.screens.settings.HistoriesPane.NOTIFICATION_HISTORY -> {
                                                    NotificationHistoryScreen(
                                                        onNavigateBack = onClose,
                                                        onOpenEntry = openNotificationHistoryEntry
                                                    )
                                                }
                                                fr.geotower.ui.screens.settings.HistoriesPane.TRIP_HISTORY -> {
                                                    fr.geotower.ui.screens.settings.TripHistoryScreen(
                                                        onNavigateBack = onClose,
                                                        onOpenTrip = { plan ->
                                                            navController.navigate("map?tripId=${Uri.encode(plan.id)}")
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            composable("trip_history") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    fr.geotower.ui.screens.settings.TripHistoryScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onOpenTrip = { plan ->
                                            navController.navigate("map?tripId=${Uri.encode(plan.id)}")
                                        }
                                    )
                                }
                            }

                            // Historique des sites/supports partagés ou exportés (ouvert depuis Réglages).
                            composable("share_history") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    ShareHistoryScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onOpenEntry = openShareHistoryEntry
                                    )
                                }
                            }

                            // Journal des notifications de l'app (ouvert depuis l'accueil, les
                            // Réglages ou « Historiques »).
                            composable("notification_history") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    NotificationHistoryScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onOpenEntry = openNotificationHistoryEntry
                                    )
                                }
                            }

                            composable(
                                route = "photo_upload_history?openQueue={openQueue}",
                                arguments = listOf(
                                    navArgument("openQueue") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    }
                                )
                            ) { backStackEntry ->
                                val openQueue = backStackEntry.arguments?.getBoolean("openQueue") ?: false
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.PHOTO_UPLOAD_HISTORY)) {
                                        PhotoUploadHistoryScreen(
                                            onNavigateBack = { navController.popBackStack() },
                                            onOpenUploadQueue = {
                                                navController.navigate("upload_queue") {
                                                    launchSingleTop = true
                                                }
                                            },
                                            initialShowQueuePane = openQueue,
                                            onOpenSite = openPhotoUploadSite
                                        )
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // --- 1. DÉTAIL DU SUPPORT (Le Pylône) ---
                            composable(
                                route = "support_detail/{id}?operator={operator}&fromMap={fromMap}&photoDraftId={photoDraftId}&expand={expand}",
                                arguments = listOf(
                                    navArgument("id") { type = NavType.StringType },
                                    navArgument("operator") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("fromMap") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    },
                                    navArgument("photoDraftId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    // Mode simplifié : opérateur à déplier d'emblée sur la fiche.
                                    navArgument("expand") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                ),
                                deepLinks = listOf(
                                    navDeepLink { uriPattern = "geotower://support/{id}?operator={operator}" },
                                    navDeepLink { uriPattern = "geotower://support/{id}" }
                                )
                            ) { backStackEntry ->
                                val id = backStackEntry.arguments?.getString("id") ?: ""
                                val highlightedOperatorKey = backStackEntry.arguments?.getString("operator")
                                val applyMapFilters = backStackEntry.arguments?.getBoolean("fromMap") ?: false
                                val photoDraftId = backStackEntry.arguments?.getString("photoDraftId")
                                val expandAntennaId = backStackEntry.arguments?.getString("expand")
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SUPPORT_DETAIL)) {
                                        fr.geotower.ui.screens.emitters.SupportSiteWrapperScreen(
                                            navController,
                                            repository,
                                            radioRepository,
                                            id,
                                            highlightedOperatorKey = highlightedOperatorKey,
                                            applyMapFilters = applyMapFilters,
                                            photoDraftId = photoDraftId,
                                            expandAntennaId = expandAntennaId
                                        )
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }

                            // --- 2. DÉTAIL DU SITE (L'antenne spécifique d'un opérateur) ---
                            composable(
                                route = "site_detail/{id}",
                                arguments = listOf(navArgument("id") { type = NavType.StringType }), // ✅ String
                                deepLinks = listOf(navDeepLink { uriPattern = "geotower://site/{id}" })
                            ) { backStackEntry ->
                                val id = backStackEntry.arguments?.getString("id") ?: ""
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SITE_DETAIL)) {
                                        if (AppConfig.simpleModeActive()) {
                                            SiteDetailSimpleModeRoute(navController, repository, id, applyMapFilters = false)
                                        } else {
                                            SiteDetailToolWrapperScreen(navController, repository, id)
                                        }
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }
                            composable(
                                route = "site_detail_from_map/{id}",
                                arguments = listOf(navArgument("id") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val id = backStackEntry.arguments?.getString("id") ?: ""
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SITE_DETAIL)) {
                                        if (AppConfig.simpleModeActive()) {
                                            SiteDetailSimpleModeRoute(navController, repository, id, applyMapFilters = true)
                                        } else {
                                            SiteDetailToolWrapperScreen(navController, repository, id, applyMapFilters = true)
                                        }
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }
                            composable(FREQUENCY_REFERENCE_ROUTE) {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    FrequencyReferenceScreen(navController = navController)
                                }
                            }
                            composable(
                                route = "radio_site_detail/{stationId}/{supportId}",
                                arguments = listOf(
                                    navArgument("stationId") { type = NavType.StringType },
                                    navArgument("supportId") { type = NavType.StringType }
                                ),
                                deepLinks = listOf(navDeepLink { uriPattern = "geotower://radio/{stationId}/{supportId}" })
                            ) { backStackEntry ->
                                val stationId = backStackEntry.arguments?.getString("stationId") ?: ""
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SITE_DETAIL)) {
                                        fr.geotower.ui.screens.emitters.SiteDetailScreen(
                                            navController = navController,
                                            repository = repository,
                                            antennaId = stationId
                                        )
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }
                            composable(
                                route = "site_speedtests?siteId={siteId}&anfrCode={anfrCode}&operator={operator}&market={market}&mcc={mcc}&mnc={mnc}",
                                arguments = listOf(
                                    navArgument("siteId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("anfrCode") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("operator") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("market") {
                                        type = NavType.StringType
                                        defaultValue = "FR"
                                    },
                                    navArgument("mcc") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("mnc") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { backStackEntry ->
                                val siteId = backStackEntry.arguments?.getString("siteId")
                                val anfrCode = backStackEntry.arguments?.getString("anfrCode")
                                val operator = backStackEntry.arguments?.getString("operator")
                                val market = backStackEntry.arguments?.getString("market") ?: "FR"
                                val mcc = backStackEntry.arguments?.getString("mcc")?.toIntOrNull()
                                val mnc = backStackEntry.arguments?.getString("mnc")?.toIntOrNull()
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (
                                        featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SITE_SPEEDTESTS) &&
                                        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SITE_SPEEDTESTS) &&
                                        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIGNALQUEST_SPEEDTESTS)
                                    ) {
                                        SiteSpeedtestsScreen(
                                            navController = navController,
                                            siteId = siteId,
                                            anfrCode = anfrCode,
                                            operator = operator,
                                            market = market,
                                            mcc = mcc,
                                            mnc = mnc
                                        )
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }
                            composable(
                                route = "elevation_profile/{id}?peerId={peerId}&peerLat={peerLat}&peerLon={peerLon}",
                                arguments = listOf(
                                    navArgument("id") { type = NavType.StringType },
                                    navArgument("peerId") { type = NavType.StringType; nullable = true; defaultValue = null },
                                    navArgument("peerLat") { type = NavType.StringType; nullable = true; defaultValue = null },
                                    navArgument("peerLon") { type = NavType.StringType; nullable = true; defaultValue = null }
                                ),
                                deepLinks = listOf(navDeepLink { uriPattern = "geotower://elevation_profile/{id}" })
                            ) { backStackEntry ->
                                val id = backStackEntry.arguments?.getString("id") ?: ""
                                val peerId = backStackEntry.arguments?.getString("peerId")
                                val peerLat = backStackEntry.arguments?.getString("peerLat")?.toDoubleOrNull()
                                val peerLon = backStackEntry.arguments?.getString("peerLon")?.toDoubleOrNull()
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (
                                        featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.ELEVATION_PROFILE) &&
                                        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SITE_ELEVATION_PROFILE) &&
                                        featureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.ELEVATION_IGN)
                                    ) {
                                        ElevationProfileScreen(
                                            navController = navController,
                                            repository = repository,
                                            antennaId = id,
                                            peerLat = peerLat,
                                            peerLon = peerLon,
                                            peerId = peerId
                                        )
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }
                            composable(
                                route = "theoretical_coverage/{id}",
                                arguments = listOf(navArgument("id") { type = NavType.StringType }),
                                deepLinks = listOf(navDeepLink { uriPattern = "geotower://coverage/{id}" })
                            ) { backStackEntry ->
                                val id = backStackEntry.arguments?.getString("id") ?: ""
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (
                                        featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.THEORETICAL_COVERAGE) &&
                                        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SITE_THEORETICAL_COVERAGE) &&
                                        featureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.ELEVATION_IGN)
                                    ) {
                                        TheoreticalCoverageScreen(navController, repository, id)
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }
                            composable(
                                route = "throughput_calculator/{id}?cfg={cfg}",
                                arguments = listOf(
                                    navArgument("id") { type = NavType.StringType },
                                    navArgument("cfg") { type = NavType.StringType; defaultValue = "" }
                                ),
                                deepLinks = listOf(
                                    navDeepLink { uriPattern = "geotower://throughput/{id}?cfg={cfg}" },
                                    navDeepLink { uriPattern = "geotower://throughput/{id}" }
                                )
                            ) { backStackEntry ->
                                val id = backStackEntry.arguments?.getString("id") ?: ""
                                val cfg = backStackEntry.arguments?.getString("cfg").orEmpty()
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    if (
                                        featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.THROUGHPUT_CALCULATOR) &&
                                        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SITE_THROUGHPUT_CALCULATOR)
                                    ) {
                                        ThroughputCalculatorScreen(navController, repository, id, incomingConfig = cfg.ifBlank { null })
                                    } else {
                                        DisabledFeatureRoute(navController, txtUnavailable)
                                    }
                                }
                            }
                            composable(
                                route = "site_comparator?siteA={siteA}&siteB={siteB}",
                                arguments = listOf(
                                    navArgument("siteA") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("siteB") { type = NavType.StringType; defaultValue = "" }
                                )
                            ) { backStackEntry ->
                                val siteA = backStackEntry.arguments?.getString("siteA").orEmpty()
                                val siteB = backStackEntry.arguments?.getString("siteB").orEmpty()
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    SiteComparatorScreen(
                                        navController = navController,
                                        repository = repository,
                                        initialSiteAId = siteA.ifBlank { null },
                                        initialSiteBId = siteB.ifBlank { null }
                                    )
                                }
                            }

                            // --- 3. ÉCRAN D'ENVOI SIGNAL QUEST ---
                            composable(
                                // ✅ AJOUT DE &azimuts={azimuts} À LA FIN
                                // `tripId` / `tripStep` : d'où vient l'envoi quand il est lancé
                                // depuis l'arrivée sur une étape de tournée. Portés par la route et
                                // non par un objet en mémoire, pour survivre à la mort du processus
                                // pendant que l'appareil photo est ouvert.
                                route = "sq_upload/{siteId}/{operatorName}?draftId={draftId}&lat={lat}&lon={lon}&azimuts={azimuts}&operatorTargets={operatorTargets}&address={address}&keepDraft={keepDraft}&tripId={tripId}&tripStep={tripStep}",
                                arguments = listOf(
                                    navArgument("siteId") { type = NavType.StringType },
                                    navArgument("operatorName") { type = NavType.StringType },
                                    navArgument("draftId") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("lat") { type = NavType.StringType; defaultValue = "0.0" },
                                    navArgument("lon") { type = NavType.StringType; defaultValue = "0.0" },

                                    // ✅ NOUVEAU ARGUMENT
                                    navArgument("azimuts") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("operatorTargets") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("address") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("keepDraft") { type = NavType.BoolType; defaultValue = false },
                                    navArgument("tripId") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("tripStep") { type = NavType.IntType; defaultValue = -1 }
                                )
                            ) { backStackEntry ->
                                val siteId = backStackEntry.arguments?.getString("siteId") ?: ""
                                val operatorName = backStackEntry.arguments?.getString("operatorName") ?: ""
                                val draftId = backStackEntry.arguments?.getString("draftId") ?: ""
                                val lat = backStackEntry.arguments?.getString("lat")?.toDoubleOrNull() ?: 0.0
                                val lon = backStackEntry.arguments?.getString("lon")?.toDoubleOrNull() ?: 0.0

                                // ✅ NOUVEAU : On récupère et décode les azimuts
                                val azimutsStr = backStackEntry.arguments?.getString("azimuts") ?: ""
                                val decodedAzimuts = android.net.Uri.decode(azimutsStr)
                                val operatorTargetsRaw = backStackEntry.arguments?.getString("operatorTargets") ?: ""
                                val operatorTargets = decodeUploadTargets(operatorTargetsRaw)
                                    .ifEmpty { listOf(SignalQuestUploadTarget(operatorName, decodedAzimuts)) }
                                val uploadAddress = android.net.Uri.decode(backStackEntry.arguments?.getString("address") ?: "")
                                    .trim()
                                    .takeIf { it.isNotBlank() }
                                val keepDraft = backStackEntry.arguments?.getBoolean("keepDraft") ?: false
                                val uploadTripId = backStackEntry.arguments?.getString("tripId").orEmpty()
                                val uploadTripStep = backStackEntry.arguments?.getInt("tripStep") ?: -1

                                val uris = remember(draftId) {
                                    if (draftId.isBlank()) emptyList() else SignalQuestUploadDraftStore.peek(draftId)
                                }

                                Box(modifier = Modifier.padding(screenPadding)) {
                                    val canUploadSignalQuest =
                                        featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SIGNALQUEST_UPLOAD) &&
                                            featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIGNALQUEST_UPLOAD) &&
                                            featureFlags.isActionEnabled(RemoteFeatureFlags.Actions.START_SIGNALQUEST_UPLOAD) &&
                                            featureFlags.isWorkerEnabled(RemoteFeatureFlags.Workers.SIGNALQUEST_UPLOAD)
                                    if (!canUploadSignalQuest) {
                                        LaunchedEffect(Unit) {
                                            Toast.makeText(context, txtUnavailable, Toast.LENGTH_SHORT).show()
                                            navController.popBackStack()
                                        }
                                        return@Box
                                    }
                                    SignalQuestUploadScreen(
                                        imageUris = uris,
                                        siteId = siteId,
                                        operatorName = operatorName,
                                        operatorTargets = operatorTargets,
                                        lat = lat,
                                        lon = lon,
                                        azimuts = decodedAzimuts,
                                        onNavigateBack = { navController.popBackStack() },
                                        onStartUpload = { finalSources, description, stripExifBeforeUpload, targetOperators ->
                                            if (
                                                !RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIGNALQUEST_UPLOAD) ||
                                                !RemoteFeatureFlags.isActionEnabled(RemoteFeatureFlags.Actions.START_SIGNALQUEST_UPLOAD) ||
                                                !RemoteFeatureFlags.isWorkerEnabled(RemoteFeatureFlags.Workers.SIGNALQUEST_UPLOAD)
                                            ) {
                                                Toast.makeText(context, txtUnavailable, Toast.LENGTH_SHORT).show()
                                                return@SignalQuestUploadScreen
                                            }
                                            if (AppGlobalState.isPreparingUpload.value) {
                                                return@SignalQuestUploadScreen
                                            }
                                            val requestedOperators = targetOperators.ifEmpty { listOf(operatorName) }
                                            val firstTargetOperator = requestedOperators.firstOrNull() ?: operatorName
                                            AppGlobalState.lastEnqueuedUploadWorkId.value = null
                                            AppGlobalState.preparingUploadOperator.value = firstTargetOperator
                                            AppGlobalState.preparingUploadSiteId.value = siteId
                                            AppGlobalState.preparingUploadOperators.value = requestedOperators
                                                .mapNotNull { fr.geotower.data.api.SignalQuestOperators.operatorParamFor(it) ?: it.takeIf(String::isNotBlank) }
                                                .toSet()
                                            AppGlobalState.isPreparingUpload.value = true
                                            // Ferme l'écran d'envoi instantanément : la copie des photos et la mise
                                            // en file continuent en arrière-plan pendant que la pop-up affiche « Préparation… ».
                                            navController.popBackStack()
                                            lifecycleScope.launch {
                                                try {
                                                    // Un batchId commun a tous les operateurs de cet envoi permet a l'overlay
                                                    // d'attendre la fin du lot complet avant d'afficher le recapitulatif.
                                                    val batchId = java.util.UUID.randomUUID().toString()
                                                    var firstWorkId: java.util.UUID? = null
                                                    withContext(Dispatchers.IO) {
                                                        targetOperators.ifEmpty { listOf(operatorName) }.forEach { targetOperator ->
                                                            val manifest = SignalQuestUploadQueue.createUpload(
                                                                context = applicationContext,
                                                                siteId = siteId,
                                                                operator = targetOperator,
                                                                description = description,
                                                                sources = finalSources,
                                                                stripExifBeforeUpload = stripExifBeforeUpload,
                                                                address = uploadAddress
                                                            )

                                                            val workId = SignalQuestUploadScheduler.enqueue(applicationContext, manifest, batchId)
                                                            if (firstWorkId == null) {
                                                                firstWorkId = workId
                                                            }
                                                        }
                                                    }
                                                    AppGlobalState.lastEnqueuedUploadWorkId.value = firstWorkId

                                                    // Envoi lancé depuis l'arrivée sur une étape :
                                                    // la tournée en garde la trace, pour se relire
                                                    // ensuite comme un compte rendu de terrain.
                                                    // Compté une seule fois, pas une par opérateur :
                                                    // ce sont les mêmes photos.
                                                    if (uploadTripId.isNotBlank() && uploadTripStep >= 0) {
                                                        withContext(Dispatchers.IO) {
                                                            fr.geotower.data.trip.TripPlanStore.addPhotosSent(
                                                                context = applicationContext,
                                                                tripId = uploadTripId,
                                                                stepIndex = uploadTripStep,
                                                                count = finalSources.size
                                                            )
                                                        }
                                                    }

                                                    if (!keepDraft && draftId.isNotBlank()) {
                                                        SignalQuestUploadDraftStore.discard(draftId)
                                                    }
                                                } catch (e: SignalQuestUploadQueueException) {
                                                    Toast.makeText(
                                                        applicationContext,
                                                        e.message ?: txtPhotoPrepareError,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                } finally {
                                                    AppGlobalState.isPreparingUpload.value = false
                                                    AppGlobalState.preparingUploadOperator.value = null
                                                    AppGlobalState.preparingUploadSiteId.value = null
                                                    AppGlobalState.preparingUploadOperators.value = emptySet()
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            composable("upload_queue") {
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    fr.geotower.ui.screens.upload.UploadQueueScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onOpenUploadHistory = {
                                            if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.PHOTO_UPLOAD_HISTORY)) {
                                                navController.navigate("photo_upload_history") {
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        onOpenSharePage = {
                                            navController.navigate("photo_share") {
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                }
                            }

                            composable("photo_share") {
                                val activeUploadIds = remember(uploadWorkInfos) {
                                    uploadWorkInfos
                                        .filter { !it.state.isFinished }
                                        .mapNotNull {
                                            fr.geotower.data.workers.SignalQuestUploadScheduler.uploadIdFromTags(it.tags)
                                        }
                                        .distinct()
                                }
                                Box(modifier = Modifier.padding(screenPadding)) {
                                    fr.geotower.ui.screens.upload.PhotoShareScreen(
                                        activeUploadIds = activeUploadIds,
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                        }

                        fr.geotower.ui.components.UploadQueueBanner(
                            workInfos = uploadWorkInfos,
                            topInset = innerPadding.calculateTopPadding(),
                            startPadding = innerPadding.calculateStartPadding(layoutDirection) + if (!isNavRailRight) screenPaddingRailReserved else 0.dp,
                            endPadding = innerPadding.calculateEndPadding(layoutDirection) + if (isNavRailRight) screenPaddingRailReserved else 0.dp,
                            visible = currentRoute != "splash" &&
                                currentRoute != "first_start" &&
                                currentRoute != "upload_queue",
                            onClick = {
                                navController.navigate("upload_queue") {
                                    launchSingleTop = true
                                }
                            },
                            onBottomOffsetChanged = { uploadBannerBottomDp = it },
                            modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter)
                        )

                        fr.geotower.ui.components.GlobalUploadOverlay(
                            onOpenUploadHistory = {
                                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.PHOTO_UPLOAD_HISTORY)) {
                                    navController.navigate("photo_upload_history") {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onOpenUploadQueue = {
                                navController.navigate("upload_queue") {
                                    launchSingleTop = true
                                }
                            },
                            suppressProgressPopup = currentRoute == "share_router" ||
                                currentRoute == "upload_queue" ||
                                currentRoute?.startsWith("sq_upload") == true
                        )

                        // Rapport PDF enregistré : propose de l'ouvrir ou d'ouvrir les Téléchargements.
                        fr.geotower.ui.components.PdfDownloadResultDialog()

                        // ✅ NOUVEAU : On écoute la page sur laquelle se trouve l'utilisateur
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = navBackStackEntry?.destination?.route

                        // L'onboarding affiche lui-même la file afin de conserver son avancement.
                        val pendingDbSuccessPopup = AppGlobalState.pendingDbSuccessPopups.firstOrNull()
                        val isGeneration = pendingDbSuccessPopup?.isGeneration
                            ?: AppGlobalState.dbSuccessPopupIsGeneration.value
                        val dbSuccessPopupName = pendingDbSuccessPopup?.databaseName
                            ?: AppGlobalState.dbSuccessPopupName.value
                        val shouldShowDbSuccessPopup = pendingDbSuccessPopup != null ||
                            AppGlobalState.showDbSuccessPopup.value
                        if (shouldShowDbSuccessPopup && currentRoute != "splash" && currentRoute != "first_start") {
                            val popupContext = androidx.compose.ui.platform.LocalContext.current
                            val lastBuildDurationMs = remember(shouldShowDbSuccessPopup, dbSuccessPopupName, isGeneration) {
                                if (isGeneration) {
                                    val name = dbSuccessPopupName.orEmpty()
                                    val timingKey = when {
                                        name.contains("Canada", ignoreCase = true) ->
                                            fr.geotower.data.db.DbOperationTimings.localBuildMobileKey(
                                                fr.geotower.data.db.DatabaseCountry.CA
                                            )
                                        name.contains("radio", ignoreCase = true) && !name.contains("mobile", ignoreCase = true) ->
                                            fr.geotower.data.db.DbOperationTimings.LOCAL_BUILD_RADIO
                                        else ->
                                            fr.geotower.data.db.DbOperationTimings.localBuildMobileKey(
                                                fr.geotower.data.db.DatabaseCountry.FR
                                            )
                                    }
                                    fr.geotower.data.db.DbOperationTimings.readDurationMs(popupContext, timingKey)
                                        ?: fr.geotower.data.db.DbOperationTimings.readDurationMs(
                                            popupContext,
                                            fr.geotower.data.db.DbOperationTimings.LOCAL_BUILD
                                        )
                                } else null
                            }
                            val dbFileSizeText = remember(shouldShowDbSuccessPopup, dbSuccessPopupName, isGeneration) {
                                if (!isGeneration) return@remember null
                                val name = dbSuccessPopupName.orEmpty()
                                val targetFile = when {
                                    name.contains("Canada", ignoreCase = true) ->
                                        popupContext.getDatabasePath(fr.geotower.data.db.DatabaseCountry.CA.dbFileName)
                                    name.contains("radio", ignoreCase = true) && !name.contains("mobile", ignoreCase = true) ->
                                        popupContext.getDatabasePath(fr.geotower.data.db.RadioDatabaseValidator.DB_NAME)
                                    else ->
                                        popupContext.getDatabasePath(fr.geotower.data.db.DatabaseCountry.FR.dbFileName)
                                }
                                if (targetFile.isFile && targetFile.length() > 0L) {
                                    android.text.format.Formatter.formatShortFileSize(popupContext, targetFile.length())
                                } else null
                            }
                            AlertDialog(
                                onDismissRequest = {
                                    pendingDbSuccessPopup?.let {
                                        AppGlobalState.dismissDbSuccessPopup(it.workId)
                                    }
                                    AppGlobalState.showDbSuccessPopup.value = false
                                    AppGlobalState.dbSuccessPopupName.value = null
                                    AppGlobalState.dbSuccessPopupIsGeneration.value = false
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                },
                                title = {
                                    Text(
                                        text = stringResource(
                                            if (isGeneration) R.string.database_build_success_title
                                            else R.string.database_download_success_title
                                        ),
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                    )
                                },
                                text = {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isGeneration) {
                                                if (dbSuccessPopupName != null) {
                                                    stringResource(R.string.database_build_success_desc_named, dbSuccessPopupName)
                                                } else {
                                                    stringResource(R.string.database_build_success_desc)
                                                }
                                            } else {
                                                if (dbSuccessPopupName != null) {
                                                    stringResource(R.string.database_download_success_desc_named, dbSuccessPopupName)
                                                } else {
                                                    stringResource(R.string.database_download_success_desc)
                                                }
                                            }
                                        )
                                        val summaryParts = listOfNotNull(
                                            lastBuildDurationMs?.let { fr.geotower.data.db.DbOperationTimings.formatDuration(it) },
                                            dbFileSizeText
                                        )
                                        if (summaryParts.isNotEmpty()) {
                                            Text(
                                                text = summaryParts.joinToString(" · "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                dismissButton = if (isGeneration) {
                                    {
                                        TextButton(onClick = {
                                            pendingDbSuccessPopup?.let {
                                                AppGlobalState.dismissDbSuccessPopup(it.workId)
                                            }
                                            AppGlobalState.showDbSuccessPopup.value = false
                                            AppGlobalState.dbSuccessPopupName.value = null
                                            AppGlobalState.dbSuccessPopupIsGeneration.value = false
                                            navController.navigate("diagnostic") {
                                                launchSingleTop = true
                                            }
                                        }) {
                                            Text(stringResource(R.string.share_history_kind_diagnostic))
                                        }
                                    }
                                } else null,
                                confirmButton = {
                                    Button(onClick = {
                                        pendingDbSuccessPopup?.let {
                                            AppGlobalState.dismissDbSuccessPopup(it.workId)
                                        }
                                        AppGlobalState.showDbSuccessPopup.value = false
                                        AppGlobalState.dbSuccessPopupName.value = null
                                        AppGlobalState.dbSuccessPopupIsGeneration.value = false
                                    }) {
                                        Text(stringResource(R.string.common_finish))
                                    }
                                }
                            )
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isNavBarRoute && navDragPreviewTab != null,
                            enter = fadeIn(tween(110)),
                            exit = fadeOut(tween(160)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val previewTab = navDragPreviewTab
                            if (previewTab != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f)),
                                    contentAlignment = androidx.compose.ui.Alignment.Center
                                ) {
                                    AnimatedContent(
                                        targetState = previewTab,
                                        transitionSpec = {
                                            val fromIdx = fr.geotower.ui.components.BottomNavTab.entries.indexOf(initialState)
                                            val toIdx = fr.geotower.ui.components.BottomNavTab.entries.indexOf(targetState)
                                            val dir = if (toIdx >= fromIdx) 1 else -1
                                            if (useNavigationRail) {
                                                (fadeIn(tween(120)) +
                                                    slideInVertically(tween(150)) { it / 5 * dir } +
                                                    scaleIn(initialScale = 0.92f, animationSpec = tween(150))) togetherWith
                                                    (fadeOut(tween(90)) +
                                                        slideOutVertically(tween(120)) { -it / 5 * dir } +
                                                        scaleOut(targetScale = 0.92f, animationSpec = tween(120)))
                                            } else {
                                                val hDir = if (isRtl) -dir else dir
                                                (fadeIn(tween(120)) +
                                                    slideInHorizontally(tween(150)) { it / 5 * hDir } +
                                                    scaleIn(initialScale = 0.92f, animationSpec = tween(150))) togetherWith
                                                    (fadeOut(tween(90)) +
                                                        slideOutHorizontally(tween(120)) { -it / 5 * hDir } +
                                                        scaleOut(targetScale = 0.92f, animationSpec = tween(120)))
                                            }
                                        },
                                        label = "nav_drag_preview_content"
                                    ) { tab ->
                                        Column(
                                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            Surface(
                                                shape = androidx.compose.foundation.shape.CircleShape,
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                tonalElevation = 4.dp,
                                                modifier = Modifier.size(96.dp)
                                            ) {
                                                Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                                    Icon(
                                                        imageVector = tab.icon,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(44.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (isFloatingRailOverlay) {
                            fr.geotower.ui.components.GeoTowerNavigationRail(
                                currentRoute = activeRootNavRoute,
                                onNavigate = onNavigateTab,
                                onDragPreviewChange = { navDragPreviewTab = it },
                                isEndSide = isNavRailRight,
                                modifier = Modifier.align(
                                    if (isNavRailRight) androidx.compose.ui.Alignment.CenterEnd
                                    else androidx.compose.ui.Alignment.CenterStart
                                )
                            )
                        }
                    }
                        if (isRailVisible && !isFloatingRailOverlay && isNavRailRight) {
                            fr.geotower.ui.components.GeoTowerNavigationRail(
                                currentRoute = activeRootNavRoute,
                                onNavigate = onNavigateTab,
                                onDragPreviewChange = { navDragPreviewTab = it },
                                isEndSide = true
                            )
                        }
                    }
                }
                }
                }
            }
            }
            }
        }
    }
}
