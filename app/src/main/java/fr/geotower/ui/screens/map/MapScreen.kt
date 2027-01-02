package fr.geotower.ui.screens.map
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.view.MotionEvent
import android.view.Surface as AndroidSurface
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.LocationDisabled
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import fr.geotower.data.upload.SignalQuestUploadDraftStore
import fr.geotower.data.api.GeoTowerDataCoverage
import fr.geotower.data.api.NominatimApi
import fr.geotower.data.api.RouteApi
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.CommuneNameRow
import fr.geotower.ui.components.SecureScreenEffect
import fr.geotower.ui.components.liquidGlassBackdropSource
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.RadioMapMarker
import fr.geotower.data.models.RadioServiceMasks
import fr.geotower.data.AdminAreaExtent
import fr.geotower.data.models.SiteHsEntity
import fr.geotower.data.trip.TripFollowStatus
import fr.geotower.data.trip.TripOrderOptimizer
import fr.geotower.data.trip.TripPlan
import fr.geotower.data.trip.NAV_APPROACH_MIN_METERS
import fr.geotower.data.trip.NAV_APPROACH_REFRESH_METERS
import fr.geotower.data.trip.NAV_CAMERA_AHEAD_FRACTION
import fr.geotower.data.trip.NAV_CAMERA_MAX_AHEAD_FRACTION
import fr.geotower.data.trip.NAV_FOLLOW_ZOOM
import fr.geotower.data.trip.normalizeDegrees
import fr.geotower.data.trip.TripHeadingSmoother
import fr.geotower.data.trip.computeTripFollowStatus
import fr.geotower.data.trip.haversineMeters
import fr.geotower.data.trip.navigationCameraTarget
import fr.geotower.data.trip.routeHeadingAhead
import fr.geotower.data.trip.tripRouteErrorMessageRes
import fr.geotower.data.trip.TripRouteProgress
import fr.geotower.data.trip.headingAlignedToRoute
import fr.geotower.data.trip.remainingLegPoints
import fr.geotower.data.trip.tripRouteProgress
import fr.geotower.data.notifications.TripArrivalNotifier
import fr.geotower.data.upload.SignalQuestUploadTarget
import fr.geotower.data.upload.SignalQuestUploadTargets
import fr.geotower.data.upload.SupportSharedPhotoUploadOperator
import fr.geotower.data.upload.supportSharedPhotoUploadOperators
import fr.geotower.data.trip.TripArrow
import fr.geotower.data.trip.destinationPoint
import fr.geotower.data.trip.metersPerPixel
import fr.geotower.data.trip.tripBoundingBox
import fr.geotower.data.trip.tripDirectionArrows
import fr.geotower.data.trip.tripFlowTrack
import fr.geotower.data.trip.mapSwoopZoom
import fr.geotower.data.trip.tripFrameZoom
import fr.geotower.data.workers.TripReminderScheduler
import fr.geotower.ui.screens.trips.TripScheduleDialog
import fr.geotower.ui.screens.trips.withSchedule
import fr.geotower.data.trip.TripPlanStore
import fr.geotower.data.trip.TripRouteCalculator
import fr.geotower.data.trip.TripStep
import fr.geotower.data.models.isDeclaredActive
import fr.geotower.data.models.physicalSiteKey
import fr.geotower.data.hidden.HiddenSiteRecord
import fr.geotower.data.hidden.HiddenSitesStore
import fr.geotower.data.hidden.physicalSiteKey
import fr.geotower.ui.components.LiveDatabaseUsageWarningDialog
import fr.geotower.ui.components.PaneAlertDialog
import fr.geotower.ui.components.PaneScopedDialog
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.navigation.ROOT_FALLBACK_ROUTE
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapClusterStrengthProfile
import fr.geotower.utils.PowerProfile
import fr.geotower.utils.AppLogger
import fr.geotower.utils.CommuneNameMatching
import fr.geotower.utils.FrenchAdminAreas
import fr.geotower.utils.FrequencyFilterSelection
import fr.geotower.utils.MapFilterDefaults
import fr.geotower.utils.MobileTechnologyOnly
import fr.geotower.ui.components.GeoTowerSwitch
import fr.geotower.ui.components.rememberLocationFixAction
import fr.geotower.utils.LocationReadiness
import fr.geotower.utils.locationReadiness
import fr.geotower.utils.openAppLocationSettings
import fr.geotower.utils.openLocationSourceSettings
import fr.geotower.utils.rememberLocationReadinessState
import fr.geotower.utils.MapDisplayPrefs
import fr.geotower.utils.MapUtils
import fr.geotower.utils.PersistentMapTileProvider
import fr.geotower.utils.MapProviderRules
import fr.geotower.ui.screens.emitters.OperatorGrid
import fr.geotower.utils.OperatorColorSpec
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.earliestServiceDateForFilterPacked
import fr.geotower.utils.parseServiceDateInt
import fr.geotower.utils.filteredAzimuthsForFrequencySelection
import fr.geotower.utils.FrequencyAzimuths
import fr.geotower.utils.formatSiteDistanceMeters
import fr.geotower.utils.isNetworkAvailable
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.nativeCanvas
import android.os.SystemClock
import fr.geotower.utils.location.FusedMyLocationProvider
import fr.geotower.utils.location.PedestrianDeadReckoning
import fr.geotower.utils.location.RawFix
import fr.geotower.utils.location.SmoothLocationEngine
import org.osmdroid.mapsforge.MapsForgeTileProvider
import org.osmdroid.mapsforge.MapsForgeTileSource
import org.mapsforge.map.rendertheme.InternalRenderTheme
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.mapsforge.map.android.rendertheme.AssetsRenderTheme
import java.io.File
import java.text.Normalizer
import java.util.Locale
import android.os.Environment
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.geotower.R

/** Marge autour du tracé au cadrage d'ouverture : de l'air, sans reculer inutilement. */
private const val TRIP_FRAME_BORDER_DP = 28f

/** Un segment dessiné, gardé pour pouvoir le raccourcir sans reconstruire tout le calque. */
private class TripLegDrawing(
    val ordinal: Int,
    val points: List<DoubleArray>,
    /** Faux tracé direct affiché en pointillés : il ne doit pas alimenter le suivi GPS. */
    val isRouted: Boolean,
    val polyline: Polyline
)

/** Une flèche de sens, avec sa place le long de son segment : c'est elle qui dit si on l'a dépassée. */
private class TripArrowMarker(
    val ordinal: Int,
    val distanceIntoLegMeters: Double,
    val marker: Marker
)

/** Durée totale du survol, recul et plongeon compris. */
internal const val MAP_SWOOP_DURATION_MS = 1600L

/**
 * Part du survol passée à reculer ; le reste sert à replonger.
 *
 * Moins de la moitié : on prend du champ franchement, puis on redescend posément. L'inverse donne
 * l'impression que la carte tombe.
 */
internal const val MAP_SWOOP_OUT_FRACTION = 0.42

/**
 * Adoucissement : vitesse nulle aux deux bouts, maximale au milieu.
 *
 * C'est ce qui manquait au survol en deux animations enchaînées. `animateTo` d'osmdroid ne pose
 * aucun interpolateur, donc chacune de ses animations décélère jusqu'à l'arrêt avant que la suivante
 * ne réaccélère : le raccord se lisait comme un temps mort au milieu du vol.
 */
internal fun mapSwoopEase(t: Double): Double {
    val clamped = t.coerceIn(0.0, 1.0)
    return clamped * clamped * (3.0 - 2.0 * clamped)
}

/**
 * Temps mis par le fil pour avancer d'un intervalle entre deux flèches. Au bout, chaque flèche
 * occupe la place de la suivante : la boucle se referme sans que l'œil la voie.
 */
internal const val TRIP_FLOW_CYCLE_MS = 3200

/**
 * Un point du rail sur [TRIP_FLOW_STRIDE] porte une flèche. Le rail comptant
 * [fr.geotower.data.trip.TRIP_FLOW_SAMPLES] points, cela fait une vingtaine de chevrons bien
 * espacés : le sens se lit sans que les flèches masquent le tracé qu'elles décorent.
 *
 * Il commande aussi la vitesse : un intervalle est parcouru par cycle, donc espacer les flèches
 * sans allonger [TRIP_FLOW_CYCLE_MS] les ferait défiler d'autant plus vite.
 */
internal const val TRIP_FLOW_STRIDE = 28

/**
 * Chevron du fil de sens, peint au-dessus de la carte. Deux traits — un sombre en dessous,
 * un clair par-dessus — pour rester lisible sur un fond de carte clair comme sombre.
 */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTripFlowChevron(
    centerX: Float,
    centerY: Float,
    angleDegrees: Float,
    alpha: Float
) {
    // `DrawScope` porte lui-même la densité : la prendre en paramètre invitait à lui passer le
    // `Density` du composable, qui n'est pas un Float.
    val halfWidth = 4.5f * density
    val halfHeight = 4f * density
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(centerX - halfWidth, centerY + halfHeight)
        lineTo(centerX, centerY - halfHeight)
        lineTo(centerX + halfWidth, centerY + halfHeight)
    }

    rotate(degrees = angleDegrees, pivot = androidx.compose.ui.geometry.Offset(centerX, centerY)) {
        drawPath(
            path = path,
            color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.35f * alpha),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 3.4f * density,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )
        drawPath(
            path = path,
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = alpha),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 1.8f * density,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )
    }
}

/** Part de l'écart de cap rattrapée par image pendant le suivi : la carte tourne, elle ne saute pas. */
private const val NAV_ORIENTATION_EASING = 0.12f

/** En deçà, on laisse la carte tranquille : redresser un dixième de degré ne se voit pas. */
private const val NAV_ORIENTATION_DEAD_ZONE_DEG = 0.2f

private const val MAP_AZIMUTH_DETAIL_LIMIT = 6000
private const val RADIO_MAP_MARKER_LIMIT = 4500
private const val MAP_RELOAD_DEBOUNCE_MS = 180L
private const val MAP_MARKER_REDRAW_DEBOUNCE_MS = 40L
private const val MAP_COMPASS_UPDATE_INTERVAL_MS = 80L
/**
 * Distance parcourue au-delà de laquelle le suivi du site le plus proche relit son voisinage en
 * base. Le plus petit palier de lecture couvre déjà ~1,5 km : on ne redemande donc rien tant qu'on
 * n'a pas entamé cette marge, la cible étant recalculée sur la position réelle à chaque tour.
 */
private const val TRACKING_NEARBY_REFRESH_METERS = 400.0
/** Repos de la boucle de rendu fluide quand il n'y a rien à animer (immobile ou sans position). */
private const val SMOOTH_LOCATION_IDLE_POLL_MS = 50L

/** Orientation de la carte au moment où on l'a quittée, pour la retrouver telle quelle. */
private const val PREF_LAST_MAP_ORIENTATION = "last_map_orientation"

/**
 * Alignement de la carte sur le cap de l'appareil.
 *
 * La carte rejoint la cible par un fondu : à chaque image, elle couvre une part de l'écart restant,
 * et au bout de cette durée elle en a couvert environ 63 %. Appliquer le cap tel quel ferait
 * trembler la carte au moindre frémissement du capteur, et l'appliquer par paliers la ferait sauter
 * d'un bloc — c'est bien un pas régulier, et non un gros pas rare, qui se lit comme une rotation
 * fluide.
 *
 * Le pas se calcule sur le temps écoulé et non sur le nombre d'images : la carte met le même temps à
 * rejoindre le cap que l'écran soit à 60 ou à 120 Hz, et une image sautée sur une vue chargée ne
 * fait pas prendre du retard à la rotation.
 */
internal const val MAP_FOLLOW_ORIENTATION_TIME_CONSTANT_MS = 70f
/** Reprise après un cap stable : aucune image précédente à mesurer, on part d'une image « type ». */
internal const val MAP_FOLLOW_ORIENTATION_REFERENCE_FRAME_MS = 16f
/** En deçà de cet écart, la carte est arrivée : on ne repeint pas pour du bruit de capteur. */
internal const val MAP_FOLLOW_ORIENTATION_DEAD_ZONE_DEG = 0.2f
/** Cap stable : on rend la boucle d'images et on se contente de surveiller le capteur. */
internal const val MAP_FOLLOW_ORIENTATION_IDLE_POLL_MS = 60L
/**
 * Amorce du geste : tant que les deux doigts n'ont pas tourné d'au moins autant, la carte ne bouge
 * pas. Écarter deux doigts pour zoomer fait toujours pivoter un peu la main — sans ce seuil, un
 * simple zoom fait tourner la carte de plusieurs dizaines de degrés sans qu'on l'ait demandé.
 */
internal const val MAP_ROTATION_GESTURE_THRESHOLD_DEG = 18f

internal val hsBadgeDrawableCache = android.util.LruCache<Int, BitmapDrawable>(4)
internal val hsMarkerIconCache = android.util.LruCache<String, BitmapDrawable>(500)

// Tailles de reference (a 100 %) des controles flottants de la carte.
internal val MapControlButtonDiameter = 54.dp
private val MapSearchBarHeight = 54.dp

// Versions mises a l'echelle du slider de taille d'interface : c'est ce que doivent utiliser
// tous les composables (boutons flottants, zoom, barre de recherche), sinon ils restent figes.
internal val mapControlButtonDiameter: Dp
    @Composable get() = LocalGeoTowerUiSizing.current.component(MapControlButtonDiameter)

private val mapSearchBarHeight: Dp
    @Composable get() = LocalGeoTowerUiSizing.current.component(MapSearchBarHeight)

/** Nombre de suggestions ouvertes sous la barre de recherche. */
private const val MAP_SEARCH_SUGGESTION_COUNT = 3

/**
 * En paysage court, la barre est en bas et la liste s'ouvre au-dessus d'elle : trois lignes
 * arrivent à ras du bord haut de l'écran, et débordent sur un téléphone plus petit.
 */
private const val MAP_SEARCH_SUGGESTION_COMPACT_COUNT = 2

/** Repli du seuil de déclenchement quand le serveur ne dit rien (`mapSearchMinQueryLength`). */
private const val MAP_SEARCH_SUGGESTION_MIN_QUERY_LENGTH = 2

/** Temporisation entre la frappe et l'interrogation de la base. */
private const val MAP_SEARCH_SUGGESTION_DEBOUNCE_MS = 220L

/**
 * Une ligne de la liste ouverte sous la barre de recherche de la carte.
 *
 * Les quatre formes couvrent ce que la barre sait déjà résoudre à la validation : la suggestion
 * n'ouvre pas un chemin à part, elle donne juste le résultat à l'avance et sans ambiguïté.
 */
private sealed interface MapSearchSuggestion {

    /**
     * Commune du référentiel local. [name] est le nom présentable, pas celui stocké en majuscules ;
     * [departmentName] est le nom nu du département, pour lever l'ambiguïté des homonymes auprès du
     * géocodeur — l'affichage y ajoute le code.
     */
    data class Commune(
        val codeInsee: String,
        val name: String,
        val departmentCode: String?,
        val departmentName: String?
    ) : MapSearchSuggestion

    data class AdminArea(val area: FrenchAdminAreas.Area) : MapSearchSuggestion

    data class Site(val site: LocalisationEntity) : MapSearchSuggestion

    data class RadioSite(val marker: RadioMapMarker) : MapSearchSuggestion

    data class Operator(val spec: OperatorColorSpec) : MapSearchSuggestion
}

/**
 * Suggestions d'une saisie, dans l'ordre où [performSearch] les résoudrait à la validation : appuyer
 * sur une ligne doit donner exactement ce que la touche Entrée aurait donné, en levant juste
 * l'ambiguïté (quelle commune, quelle station) que la validation aurait tranchée toute seule.
 *
 * Tout est local — référentiel des communes en base, départements figés dans l'app — sauf le
 * cadrage final d'une commune, qui reste au géocodeur comme aujourd'hui.
 */
private suspend fun buildMapSearchSuggestions(
    viewModel: MapViewModel,
    query: String
): List<MapSearchSuggestion> {
    // Recherche explicite « op: … » : la barre filtre alors la carte au lieu de la déplacer, il n'y
    // a rien d'autre à proposer.
    if (extractExplicitOperatorQuery(query) != null) {
        return suggestOperatorsForExplicitQuery(query)
            .map(MapSearchSuggestion::Operator)
    }

    if (query.trim().startsWith("#")) {
        val idQuery = query.trim().removePrefix("#").trim()
        val sites = if (idQuery.isNotEmpty()) {
            viewModel.searchSiteSuggestions(idQuery, limit = 4).map(MapSearchSuggestion::Site)
        } else {
            emptyList()
        }
        val radioSites = if (idQuery.isNotEmpty()) {
            viewModel.searchRadioSiteSuggestions(idQuery, limit = 4).map(MapSearchSuggestion::RadioSite)
        } else {
            emptyList()
        }
        return (sites + radioSites).distinctBy { suggestion ->
            when (suggestion) {
                is MapSearchSuggestion.Site -> "site:${suggestion.site.idAnfr}"
                is MapSearchSuggestion.RadioSite -> "radio:${suggestion.marker.stationId}_${suggestion.marker.supportId}"
                else -> ""
            }
        }
    }

    val exactOperators = matchOperatorSuggestions(query, exactOnly = true)
        .map(MapSearchSuggestion::Operator)
    val adminAreas = when (fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value) {
        fr.geotower.data.db.DatabaseCountry.FR ->
            FrenchAdminAreas.suggest(query, limit = 2).map(MapSearchSuggestion::AdminArea)
        fr.geotower.data.db.DatabaseCountry.CA ->
            fr.geotower.utils.CanadaAdminAreas.suggest(query, limit = 2).map(MapSearchSuggestion::AdminArea)
    }

    // Même garde que la recherche d'identifiant à la validation : sans chiffre, aucune station ne
    // peut correspondre, et on s'épargne un balayage de la table.
    val sites = if (query.any { it.isDigit() } && query.length >= 3) {
        viewModel.searchSiteSuggestions(query, limit = 2).map(MapSearchSuggestion::Site)
    } else {
        emptyList()
    }

    val radioSites = if (query.length >= 2) {
        viewModel.searchRadioSiteSuggestions(query, limit = 2).map(MapSearchSuggestion::RadioSite)
    } else {
        emptyList()
    }

    val communes = viewModel
        .searchCommuneSuggestions(query, limit = MAP_SEARCH_SUGGESTION_COUNT)
        .map(::toCommuneSuggestion)
    val looseOperators = matchOperatorSuggestions(query, exactOnly = false)
        .map(MapSearchSuggestion::Operator)

    return (exactOperators + adminAreas + sites + radioSites + communes + looseOperators)
        .distinctBy { suggestion ->
            when (suggestion) {
                is MapSearchSuggestion.Commune -> "commune:${suggestion.codeInsee}"
                is MapSearchSuggestion.AdminArea -> "area:${suggestion.area.kind}:${suggestion.area.code}"
                is MapSearchSuggestion.Site -> "site:${suggestion.site.idAnfr}"
                is MapSearchSuggestion.RadioSite -> "radio:${suggestion.marker.stationId}_${suggestion.marker.supportId}"
                is MapSearchSuggestion.Operator -> "operator:${suggestion.spec.key}"
            }
        }
        .take(MAP_SEARCH_SUGGESTION_COUNT)
}

private fun toCommuneSuggestion(row: CommuneNameRow): MapSearchSuggestion.Commune {
    val departmentCode = FrenchAdminAreas.departmentCodeForInsee(row.codeInsee)
    return MapSearchSuggestion.Commune(
        codeInsee = row.codeInsee,
        name = CommuneNameMatching.displayName(row.nom),
        departmentCode = departmentCode,
        departmentName = departmentCode?.let(FrenchAdminAreas::departmentName)
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MapScreen(
    navController: NavController,
    viewModel: MapViewModel,
    photoDraftId: String? = null,
    // Non nul ⇒ la carte s'ouvre en mode planificateur sur ce trajet (depuis la liste des trajets).
    plannedTripId: String? = null,
    // Comment on ouvre ce trajet : consultation (défaut), édition ou suivi. Voir [TripMapMode].
    plannedTripMode: String? = null,
    // Cible de centrage / mise en valeur visuelle animée demandée à l'ouverture (ex: clic "Ouvrir la carte" depuis fiche)
    focusLat: Double? = null,
    focusLon: Double? = null,
    compareSlot: String? = null,
    statsFilterId: String? = null,
    adminArea: String? = null,
    // Mode simplifié : fourni par l'hôte qui porte le tiroir. Non nul ⇒ le bouton en haut à
    // gauche ouvre le menu au lieu de revenir en arrière (la carte est la racine du backstack).
    onOpenSimpleModeMenu: (() -> Unit)? = null,
    // Grand écran (tablette / pliable) : interception du clic pour afficher la fiche dans un volet latéral.
    onSupportClick: ((supportId: String, operatorKey: String?, lat: Double, lon: Double) -> Boolean)? = null,
    // Grand écran (tablette / pliable) : interception du clic sur les filtres pour ouvrir un volet latéral.
    onFilterClick: (() -> Boolean)? = null,
    onPageSettingsClick: (() -> Boolean)? = null,
    splitRightFraction: Float = 0f,
    targetSplitRightFraction: Float = splitRightFraction,
    onCloseSplitScreen: (() -> Unit)? = null
) {
    SecureScreenEffect(RemoteFeatureFlags.SecureScreens.MAP)
    val context = LocalContext.current
    val activity = LocalActivity.current
    val resources = LocalResources.current
    val screenRotation = currentDisplayRotation(context)

    // --- DISPONIBILITÉ DE LA LOCALISATION (permission + GPS) pour le bouton de recentrage ---
    val locationReadinessState = rememberLocationReadinessState()
    val readiness by locationReadinessState
    val isLocationReady = readiness == LocationReadiness.Ready
    val onFixLocation = rememberLocationFixAction(locationReadinessState)
    val currentScreenRotation by androidx.compose.runtime.rememberUpdatedState(screenRotation)
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current // ✅ AJOUT
    val isUltraCompact = configuration.screenWidthDp < 300 || configuration.screenHeightDp < 350 // ✅ AJOUT
    val scope = rememberCoroutineScope()
    val hiddenSitesSnackbarHostState = remember { SnackbarHostState() }
    val hiddenSitesConfirmation = stringResource(R.string.hidden_sites_hide_confirmation)
    val hiddenSitesOpenSettings = stringResource(R.string.hidden_sites_open_settings)
    val uriHandler = LocalUriHandler.current
    val density = LocalDensity.current
    val antennas by viewModel.antennas.collectAsStateWithLifecycle()
    val hiddenSites by HiddenSitesStore.flow(context).collectAsStateWithLifecycle()
    val oldestServiceDate by viewModel.oldestServiceDate.collectAsStateWithLifecycle()
    val bandServiceDatesVersion by viewModel.bandServiceDatesVersion.collectAsStateWithLifecycle()
    val radioMarkers by viewModel.radioMarkers.collectAsStateWithLifecycle()
    val signalQuestCoveragePoints by viewModel.signalQuestCoveragePoints.collectAsStateWithLifecycle()
    val isSignalQuestCoverageLoading by viewModel.isSignalQuestCoverageLoading.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val sitesHs by viewModel.sitesHs.collectAsStateWithLifecycle()
    val cityStatsTechniques by viewModel.cityStatsTechniques.collectAsStateWithLifecycle()
    val isCityStatsTechniquesLoading by viewModel.isCityStatsTechniquesLoading.collectAsStateWithLifecycle()
    val cityStatsReference by viewModel.cityStatsReference.collectAsStateWithLifecycle()
    val adminAreaOutline by viewModel.adminAreaOutline.collectAsStateWithLifecycle()
    val adminAreaStatsAntennas by viewModel.adminAreaStatsAntennas.collectAsStateWithLifecycle()
    val isAdminAreaStatsLoading by viewModel.isAdminAreaStatsLoading.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val featureFlags by RemoteFeatureFlags.config
    val canUseSignalQuestCoverage by androidx.compose.runtime.rememberUpdatedState(
        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIGNALQUEST_COVERAGE)
    )

    LiveDatabaseUsageWarningDialog(RemoteFeatureFlags.Features.LIVE_API_FR_BBOX)

    val rawPrimaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val isColorTooLight = ColorUtils.calculateLuminance(rawPrimaryColor) > 0.85
    val safePrimaryColor = remember(rawPrimaryColor, isColorTooLight) {
        if (isColorTooLight) android.graphics.Color.parseColor("#2196F3") else rawPrimaryColor
    }

    // Mémorise les tracés de la ville sélectionnée pour le filtrage
    var currentCityPolygonsEncoded by rememberSaveable { mutableStateOf<String?>(null) }
    var currentCityPolygons by remember { mutableStateOf(decodeGeoPointPolygons(currentCityPolygonsEncoded)) }
    var currentSearchAreaBoundsEncoded by rememberSaveable { mutableStateOf<String?>(null) }
    var currentSearchAreaBounds by remember { mutableStateOf(decodeSearchAreaBounds(currentSearchAreaBoundsEncoded)) }
    var currentCityInseeCode by rememberSaveable { mutableStateOf<String?>(null) }
    var loadedCitySearchKey by remember { mutableStateOf<String?>(null) }
    // Recherche par département / région : seul le code est mémorisé, le référentiel étant figé
    // dans l'app. L'emprise, elle, réutilise `currentSearchAreaBounds` — les deux recherches de
    // zone s'excluent, il n'y en a jamais qu'une active.
    var currentAdminAreaCode by rememberSaveable { mutableStateOf<String?>(null) }
    var loadedAdminAreaKey by remember { mutableStateOf<String?>(null) }
    val currentAdminArea = remember(currentAdminAreaCode) { decodeAdminArea(currentAdminAreaCode) }

    fun setCurrentCitySearch(
        bounds: SearchAreaBounds?,
        polygons: List<List<GeoPoint>>?,
        inseeCode: String? = null
    ) {
        currentSearchAreaBounds = bounds
        currentSearchAreaBoundsEncoded = encodeSearchAreaBounds(bounds)
        currentCityPolygons = polygons
        currentCityPolygonsEncoded = encodeGeoPointPolygons(polygons)
        currentCityInseeCode = inseeCode
        currentAdminAreaCode = null
        loadedAdminAreaKey = null
        if (bounds == null || polygons.isNullOrEmpty()) {
            loadedCitySearchKey = null
        }
    }

    fun setCurrentAdminAreaSearch(area: FrenchAdminAreas.Area, bounds: SearchAreaBounds) {
        setCurrentCitySearch(bounds, null, null)
        currentAdminAreaCode = encodeAdminArea(area)
    }

    fun loadCurrentCitySearchIfNeeded(force: Boolean = false) {
        val bounds = currentSearchAreaBounds ?: return
        val polygons = currentCityPolygons?.takeIf { it.isNotEmpty() } ?: return
        val searchKey = "${currentSearchAreaBoundsEncoded.orEmpty()}|${currentCityPolygonsEncoded.orEmpty()}"
        if (!force && loadedCitySearchKey == searchKey) return

        loadedCitySearchKey = searchKey
        viewModel.loadAntennasForCity(
            latNorth = bounds.latNorth,
            lonEast = bounds.lonEast,
            latSouth = bounds.latSouth,
            lonWest = bounds.lonWest,
            polygons = polygons
        )
    }

    /**
     * (Ré)applique le filtre de zone au chargement de la carte. Appelé aussi quand le contour
     * arrive du réseau : c'est lui qui permet de trier les regroupements, que le code INSEE ne
     * peut pas atteindre.
     */
    fun applyCurrentAdminAreaFilter(outlinePolygons: List<List<GeoPoint>>?): Boolean {
        val area = currentAdminArea
        val areaCode = currentAdminAreaCode
        if (area == null || areaCode == null) {
            viewModel.clearAdminAreaFilter()
            loadedAdminAreaKey = null
            return false
        }

        val filterKey = "$areaCode|${outlinePolygons?.size ?: 0}"
        if (loadedAdminAreaKey == filterKey) return false
        loadedAdminAreaKey = filterKey

        viewModel.setAdminAreaFilter(area.departmentCodes, outlinePolygons)
        viewModel.loadAdminAreaStats(
            areaKey = areaCode,
            departmentCodes = area.departmentCodes,
            fallbackExtent = currentSearchAreaBounds?.let { bounds ->
                AdminAreaExtent(
                    latNorth = bounds.latNorth,
                    lonEast = bounds.lonEast,
                    latSouth = bounds.latSouth,
                    lonWest = bounds.lonWest
                )
            }
        )
        return true
    }

    val prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
    val uiStyle = LocalGeoTowerUiStyle.current
    val sizing = uiStyle.sizing
    val pendingSharedPhotoDraftId = photoDraftId?.takeIf { it.isNotBlank() }
    val pendingSharedPhotoCount = remember(pendingSharedPhotoDraftId) {
        pendingSharedPhotoDraftId?.let { SignalQuestUploadDraftStore.peek(it).size } ?: 0
    }
    val isSharedPhotoSelectionMode = pendingSharedPhotoDraftId != null && pendingSharedPhotoCount > 0
    val isComparatorSelectionMode = !compareSlot.isNullOrBlank()
    val isStatsFilterMode = !statsFilterId.isNullOrBlank()
    val isAdminAreaStatsMode = !adminArea.isNullOrBlank()

    fun isMapProviderEnabled(providerId: Int): Boolean {
        return when (providerId) {
            0 -> featureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.MAP_IGN)
            1 -> featureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.MAP_OSM)
            2 -> false
            3 -> featureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.MAP_OPEN_TOPO)
            4 -> featureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.MAP_OFFLINE)
            else -> true
        }
    }

    fun fallbackMapProvider(): Int {
        return listOf(1, 0, 3, 4).firstOrNull(::isMapProviderEnabled) ?: 1
    }

    val canUseMapSearch =
        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.MAP_SEARCH_NOMINATIM) &&
            featureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.SEARCH_NOMINATIM)
    val canUseMapMeasure = featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.MAP_MEASURE)
    val canUseTrips = featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.TRIPS)
    // Envoi de photos depuis une étape : exactement les mêmes verrous que la fiche support — écran,
    // fonction, action et travailleur. Un seul coupé côté serveur et la proposition disparaît,
    // plutôt que d'ouvrir un écran d'envoi qui refuserait ensuite de partir.
    val canUploadTripPhotos =
        featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SIGNALQUEST_UPLOAD) &&
            featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SITE_PHOTO_UPLOAD) &&
            featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIGNALQUEST_UPLOAD) &&
            featureFlags.isActionEnabled(RemoteFeatureFlags.Actions.START_SIGNALQUEST_UPLOAD) &&
            featureFlags.isWorkerEnabled(RemoteFeatureFlags.Workers.SIGNALQUEST_UPLOAD)
    // Sans magnétomètre, la page Boussole n'a rien à montrer : même garde que l'accueil.
    val canUseCompassPage = AppConfig.hasCompass.value &&
        featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.COMPASS)
    val canUseMapLocation = featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.MAP_LOCATION)
    val is3DSupported = AppConfig.supports3DMap.value
    var is3DMode by rememberSaveable { mutableStateOf(false) }
    val useMapLibre2D by AppConfig.useMapLibre2D
    if (!is3DSupported && is3DMode) {
        is3DMode = false
    }
    val canUseLayerSelector = (is3DSupported && is3DMode) || listOf(0, 1, 3, 4).any(::isMapProviderEnabled)

    LaunchedEffect(Unit) {
        AppConfig.loadMapDisplayPreferences(prefs)
    }

    val safeClick = rememberSafeClick()

    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showActiveFiltersDialog by rememberSaveable { mutableStateOf(false) }
    var showMapPageSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showMapFiltersDefaultsSheet by rememberSaveable { mutableStateOf(false) }
    var showLayerSheet by rememberSaveable { mutableStateOf(false) }
    val pageSettingsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var mapLibreMapRef by remember { mutableStateOf<org.maplibre.android.maps.MapLibreMap?>(null) }
    var lastStableMapCenter by remember { mutableStateOf<GeoPoint?>(null) }
    var locationOverlayRef by remember { mutableStateOf<MyLocationNewOverlay?>(null) }
    var rotationOverlayRef by remember { mutableStateOf<MapRotationGestureOverlay?>(null) }
    val mapViewUsable = remember { java.util.concurrent.atomic.AtomicBoolean(false) }

    // Supports superposés (mêmes coordonnées GPS) en attente de choix par l'utilisateur.
    var supportChoices by remember { mutableStateOf<List<SupportChoice>>(emptyList()) }
    // Opérateurs proposés après un appui long sur un marqueur de site.
    var hideSiteChoices by remember { mutableStateOf<List<HiddenSiteRecord>>(emptyList()) }
    var hideSiteAddress by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(hideSiteChoices) {
        hideSiteAddress = null
        if (hideSiteChoices.isEmpty()) return@LaunchedEffect

        val techniqueById = try {
            viewModel.getMapTechniqueSummaries(hideSiteChoices.map { it.idAnfr })
        } catch (cancellation: kotlinx.coroutines.CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            emptyMap()
        }
        hideSiteAddress = hideSiteChoices.asSequence()
            .mapNotNull { choice -> techniqueById[choice.idAnfr]?.adresse?.trim() }
            .firstOrNull { it.isNotBlank() }
    }

    val initialDefaultCountry = remember { fr.geotower.data.db.DatabaseCountryStore.getDefault(context) }
    val mapLibreZoomOffset = remember(context) {
        fr.geotower.utils.MapEngineConfig.zoomOffset(context)
    }
    val initialMapLat = remember {
        focusLat ?: prefs.getFloat("last_map_lat", initialDefaultCountry.defaultMapLat.toFloat()).toDouble()
    }
    val initialMapLon = remember {
        focusLon ?: prefs.getFloat("last_map_lon", initialDefaultCountry.defaultMapLon.toFloat()).toDouble()
    }
    val initialMapOsmZoom = remember {
        if (focusLat != null && focusLon != null) {
            17.0
        } else {
            prefs.getFloat("last_map_zoom", initialDefaultCountry.defaultMapZoom.toFloat()).toDouble()
        }
    }
    var currentZoom by rememberSaveable { mutableStateOf(initialMapOsmZoom) }
    var currentLat by rememberSaveable { mutableStateOf(initialMapLat) }
    var map3dLat by rememberSaveable { mutableDoubleStateOf(initialMapLat) }
    var map3dLon by rememberSaveable { mutableDoubleStateOf(initialMapLon) }
    var map3dZoom by rememberSaveable { mutableDoubleStateOf((initialMapOsmZoom - mapLibreZoomOffset).coerceIn(2.0, 20.0)) }
    var map3dBearing by rememberSaveable {
        mutableFloatStateOf(-normalizeMapOrientation(prefs.getFloat(PREF_LAST_MAP_ORIENTATION, 0f)))
    }
    var map3dRecenterTrigger by remember { mutableLongStateOf(0L) }
    var map3dPanTrigger by remember { mutableLongStateOf(0L) }
    var map3dViewportReloadTrigger by remember { mutableLongStateOf(0L) }
    var map3dFrameBounds by remember { mutableStateOf<DoubleArray?>(null) }
    var map3dFrameBoundsTrigger by remember { mutableLongStateOf(0L) }
    var isMeasuringMode by rememberSaveable { mutableStateOf(false) }
    var trackNearestAll by rememberSaveable { mutableStateOf(false) }
    var trackNearestFav by rememberSaveable { mutableStateOf(false) }
    // Recherche demandée alors que le mode d'emploi de la mesure occupe la barre du haut : on
    // explique quoi faire au lieu d'empiler les deux (cf. `showMeasureFirstPointHint`).
    var showMeasureSearchBlockedDialog by remember { mutableStateOf(false) }
    // Chaîne de mesure : suite ordonnée de sommets (point carte, antenne ou « ma position »),
    // reliés deux à deux. measuredLinkedToPrev[i] = true si un trait relie le sommet i au i-1.
    // Le premier sommet n'est jamais relié (measuredLinkedToPrev[0] toujours false).
    var measuredVerticesEncoded by rememberSaveable { mutableStateOf<String?>(null) }
    var measuredLinkedToPrevEncoded by rememberSaveable { mutableStateOf<String?>(null) }
    val measuredSites = remember { mutableStateMapOf<String, LocalisationEntity>() }
    val measuredVertices = remember {
        mutableStateListOf<MeasureVertex>().apply {
            addAll(decodeMeasureVertices(measuredVerticesEncoded))
        }
    }
    val measuredLinkedToPrev = remember {
        mutableStateListOf<Boolean>().apply {
            val decoded = decodeBooleanList(measuredLinkedToPrevEncoded).toMutableList()
            // On garde les deux listes synchronisées et le premier sommet toujours détaché.
            while (decoded.size < measuredVertices.size) decoded.add(true)
            if (decoded.isNotEmpty()) decoded[0] = false
            addAll(decoded.take(measuredVertices.size))
        }
    }
    // Boucle fermée : un trait supplémentaire relie le dernier sommet au premier (chaîne unique
    // d'au moins 3 sommets, sans trou). Persisté séparément (booléen rememberSaveable).
    var measuredLoopClosed by rememberSaveable { mutableStateOf(false) }

    var isClosestSiteExpanded by rememberSaveable { mutableStateOf(true) }
    var isClosestFavSiteExpanded by rememberSaveable { mutableStateOf(true) }
    var isMeasureRouteExpanded by rememberSaveable { mutableStateOf(true) }

    // « Suivre les routes » : le dernier itinéraire connu de chaque trait (clé = measureRouteCacheKey).
    // Il n'est remplacé que par un calcul qui aboutit — jamais effacé par un échec, sans quoi la
    // moindre coupure réseau rendrait le trait à la ligne droite. Une clé absente = rien de calculé
    // encore ; Unavailable = rien n'a jamais abouti (hors couverture BD TOPO, service coupé), le trait
    // reste alors direct — jusqu'à un calcul qui passe, qui prend la place.
    val measureRoutes = remember { mutableStateMapOf<String, MeasureRoute>() }
    // Requêtes déjà lancées (clé = measureRouteRequestKey, qui grille « ma position » à ~110 m) : de
    // quoi ne pas redemander le même itinéraire à chaque point GPS. Pas un état observable — rien ne
    // s'affiche à partir de là, et un échec s'y retire pour laisser une seconde chance.
    val measureRouteRequests = remember { mutableSetOf<String>() }
    // Le service itinéraire IGN peut être coupé à distance ; le trait direct, lui, reste toujours
    // disponible puisqu'il ne demande rien au réseau.
    val canUseMeasureRouting = canUseMapMeasure &&
        featureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.ROUTING_IGN)
    // Profil d'itinéraire courant, ou null pour le trait direct (aucune requête réseau).
    fun measureRouteProfile(): String? {
        if (!canUseMeasureRouting) return null
        return when (AppConfig.measureFollowRoadsMode.intValue) {
            1 -> RouteApi.PROFILE_CAR
            2 -> RouteApi.PROFILE_PEDESTRIAN
            else -> null
        }
    }

    fun saveMeasureSelections() {
        measuredVerticesEncoded = encodeMeasureVertices(measuredVertices)
        measuredLinkedToPrevEncoded = encodeBooleanList(measuredLinkedToPrev)
    }

    fun clearMeasureSelections() {
        measuredSites.clear()
        measuredVertices.clear()
        measuredLinkedToPrev.clear()
        measuredLoopClosed = false
        // Les itinéraires gardés en cache peuvent peser plusieurs centaines de points chacun : plus
        // de traits, plus de raison de les garder.
        measureRoutes.clear()
        measureRouteRequests.clear()
        saveMeasureSelections()
    }

    // Ajoute un sommet à la fin de la chaîne. Le tout premier sommet n'est relié à rien : le trait
    // n'apparaît donc qu'à partir du 2e point (qui rejoint automatiquement le précédent). Ajouter un
    // point rouvre la boucle : on prolonge le chemin, l'utilisateur pourra la refermer ensuite.
    fun addMeasureVertex(vertex: MeasureVertex) {
        val isFirst = measuredVertices.isEmpty()
        measuredVertices.add(vertex)
        measuredLinkedToPrev.add(!isFirst)
        measuredLoopClosed = false
        saveMeasureSelections()
    }

    // Retire le sommet `index`. reconnect = true : les voisins se rejoignent (recalcule avec le
    // point d'avant). reconnect = false : on conserve le trou, les autres traits ne bougent pas.
    fun removeMeasureVertex(index: Int, reconnect: Boolean) {
        if (index !in measuredVertices.indices) return
        measuredVertices.removeAt(index)
        if (index in measuredLinkedToPrev.indices) measuredLinkedToPrev.removeAt(index)
        // Sans reconnexion, le sommet qui a glissé à `index` ne doit pas se raccrocher au précédent.
        if (!reconnect && index in measuredLinkedToPrev.indices) {
            measuredLinkedToPrev[index] = false
        }
        if (measuredLinkedToPrev.isNotEmpty()) measuredLinkedToPrev[0] = false
        saveMeasureSelections()
    }

    fun isMeasureLoopClosable(): Boolean = isMeasureChainClosable(measuredVertices, measuredLinkedToPrev)

    fun toggleMeasureLoop() {
        measuredLoopClosed = if (measuredLoopClosed) false else isMeasureLoopClosable()
    }

    // Retire les sommets devenus orphelins (plus aucun trait ne les touche) après une suppression,
    // afin de ne pas laisser un point isolé au bout d'un trait supprimé. Appelée uniquement après
    // une suppression : le tout premier point posé (isolé volontairement, avant le 2e tap) n'est
    // donc jamais concerné.
    fun pruneOrphanMeasureVertices() {
        var i = measuredVertices.size - 1
        while (i >= 0) {
            val hasIncoming = measuredLinkedToPrev.getOrNull(i) == true
            val hasOutgoing = measuredLinkedToPrev.getOrNull(i + 1) == true
            if (!hasIncoming && !hasOutgoing) {
                measuredVertices.removeAt(i)
                if (i in measuredLinkedToPrev.indices) measuredLinkedToPrev.removeAt(i)
            }
            i--
        }
        if (measuredLinkedToPrev.isNotEmpty()) measuredLinkedToPrev[0] = false
        // Une boucle n'a plus de sens si le chemin n'est plus une chaîne unique fermable.
        if (measuredLoopClosed && !isMeasureLoopClosable()) measuredLoopClosed = false
        saveMeasureSelections()
    }

    // Supprime le trait qui arrive sur le sommet `toIndex` (segment entre toIndex-1 et toIndex),
    // en respectant le réglage (indépendant vs reconnexion), puis retire les extrémités orphelines.
    fun deleteMeasureSegment(toIndex: Int) {
        // Cas boucle fermée : couper une arête « déplie » la boucle en un chemin ouvert qui conserve
        // toutes les autres arêtes (y compris l'ancienne arête de fermeture).
        if (measuredLoopClosed && isMeasureLoopClosable() && toIndex in 1 until measuredVertices.size) {
            val n = measuredVertices.size
            val rotatedVertices = (0 until n).map { measuredVertices[(toIndex + it) % n] }
            measuredVertices.clear()
            measuredVertices.addAll(rotatedVertices)
            measuredLinkedToPrev.clear()
            measuredLinkedToPrev.addAll(List(n) { it != 0 })
            measuredLoopClosed = false
            saveMeasureSelections()
            return
        }
        if (AppConfig.measureReconnectOnDelete.value) {
            removeMeasureVertex(toIndex, reconnect = true)
        } else if (toIndex in measuredLinkedToPrev.indices) {
            measuredLinkedToPrev[toIndex] = false
            saveMeasureSelections()
        }
        pruneOrphanMeasureVertices()
    }

    // Rétablit l'auto-ouverture à l'activation du mode mesure
    LaunchedEffect(isMeasuringMode, canUseMapMeasure) {
        if (!canUseMapMeasure && isMeasuringMode) {
            isMeasuringMode = false
            clearMeasureSelections()
        }
        if (isMeasuringMode) {
            isClosestSiteExpanded = true
            isClosestFavSiteExpanded = true
            isMeasureRouteExpanded = true
        }
    }

    // ================= PLANIFICATEUR DE TRAJET =================
    // Ouvert depuis la liste des trajets : la carte devient l'éditeur de la tournée, avec ses
    // marqueurs, ses filtres et sa recherche -- c'est tout l'intérêt d'en faire un mode plutôt
    // qu'un écran à part. Chaque geste écrit dans le trajet : pas de bouton « enregistrer » qu'on
    // puisse oublier en plein terrain.
    var plannerPlan by remember { mutableStateOf<TripPlan?>(null) }
    var plannerBusy by remember { mutableStateOf(false) }
    // Étape dont le menu d'actions est ouvert, et point d'insertion armé : tant qu'il est posé, le
    // prochain point atterrit APRÈS cette étape au lieu d'aller en fin de tournée.
    var plannerStepMenuIndex by remember { mutableStateOf<Int?>(null) }
    var plannerInsertAfterIndex by remember { mutableStateOf<Int?>(null) }
    // Consultation, édition ou suivi. Comme `plannerPlan`, c'est un délégué d'état : le lire dans
    // une lambda mémorisée rend bien la valeur du moment (cf. l'avertissement sur isPlannerMode).
    // Pas de booléen dérivé (`val following = tripMode == ...`) : il serait figé à la composition
    // et les lambdas mémorisées le captureraient périmé. On compare `tripMode` sur place.
    var tripMode by rememberSaveable { mutableStateOf(tripMapModeOrDefault(plannedTripMode)) }
    var plannerFollowStatus by remember { mutableStateOf<TripFollowStatus?>(null) }

    // Cap de navigation : tiré du déplacement, pas de la boussole. Voir TripHeadingSmoother.
    val tripHeadingSmoother = remember { TripHeadingSmoother() }
    var navHeadingDegrees by remember { mutableStateOf<Double?>(null) }

    /**
     * La caméra de suivi colle-t-elle à la position ?
     *
     * Elle lâche prise dès qu'on déplace la carte au doigt — on veut pouvoir regarder la suite du
     * trajet — et se rattache au bouton de recentrage, comme dans les applis de guidage. Sans ça,
     * chaque relevé GPS ramènerait la vue et le geste serait impossible.
     */
    var navCameraLocked by remember { mutableStateOf(true) }
    /** En suivi de trajet, `true` force la carte nord en haut au lieu de l'orienter au cap. */
    var navNorthUp by remember { mutableStateOf(false) }

    /**
     * Un survol est en cours : la caméra appartient à l'animation, pas à la boucle d'images ni aux
     * effets. Sans ce verrou, le premier recalage écraserait le vol dès l'image suivante.
     */
    var mapSwoopActive by remember { mutableStateOf(false) }

    /**
     * Jeton du survol en cours. Deux appuis rapprochés sur le bouton lancent deux vols : sans lui,
     * la fin du premier relâcherait la caméra en plein milieu du second.
     */
    var mapSwoopToken by remember { mutableIntStateOf(0) }
    var reloadOsmdroidViewport by remember { mutableStateOf<(() -> Unit)?>(null) }

    /**
     * Le suivi vient d'être lancé et attend sa première position pour survoler jusqu'à elle.
     *
     * Consommé une fois : au démarrage il n'y a pas encore de relevé, et poser la caméra sans
     * position n'aurait rien à viser.
     */
    var navSwoopPending by remember { mutableStateOf(false) }

    /**
     * Hauteur à l'écran où poser le repère de position pendant le suivi, mesurée sur la colonne des
     * boutons de zoom plutôt que devinée : le repère se retrouve ainsi à leur niveau, quel que soit
     * l'écran, la taille d'interface ou la hauteur de la barre du bas.
     */
    var navAnchorYPx by remember { mutableIntStateOf(0) }

    /** Haut de la MapView dans la composition, pour ramener [navAnchorYPx] dans son repère. */
    var mapTopInRootPx by remember { mutableIntStateOf(0) }

    /** Flèches du tracé, dans l'ordre de la tournée : support de l'animation de sens. */
    var tripFlowArrows by remember { mutableStateOf<List<TripArrow>>(emptyList()) }

    /**
     * Où l'on en est sur le tracé, recalculé à chaque position pendant un suivi.
     *
     * C'est de lui que dépend le trait effacé derrière soi. Rien n'est consommé définitivement :
     * faire demi-tour fait reculer la progression et le chemin réapparaît.
     */
    var tripProgress by remember { mutableStateOf<TripRouteProgress?>(null) }

    /**
     * Les traits et les flèches déjà posés sur la carte, gardés pour pouvoir les raccourcir sans
     * tout reconstruire : refaire les pastilles d'étapes à chaque relevé GPS recréerait leurs
     * images une fois par seconde.
     */
    val tripLegDrawings = remember { mutableListOf<TripLegDrawing>() }
    val tripArrowMarkers = remember { mutableListOf<TripArrowMarker>() }

    /** L'ancre exprimée dans la MapView, ou `null` tant qu'elle n'a pas été mesurée. */
    fun navAnchorInMapOrNull(mapHeight: Int): Int? {
        if (navAnchorYPx <= 0 || mapHeight <= 0) return null
        val inMap = navAnchorYPx - mapTopInRootPx
        // Une ancre hors de la carte ne veut rien dire : on laisse l'appelant reprendre son défaut.
        return inMap.takeIf { it in 1 until mapHeight }
    }

    // Trajet d'approche : la route entre là où l'on se trouve et l'étape à rejoindre, quand on
    // démarre le suivi loin du départ. Transitoire, donc jamais enregistré dans la tournée.
    var plannerApproachPoints by remember { mutableStateOf<List<DoubleArray>?>(null) }
    var plannerApproachRouted by remember { mutableStateOf(false) }
    var plannerApproachForStep by remember { mutableStateOf<Int?>(null) }
    var plannerApproachAnchor by remember { mutableStateOf<DoubleArray?>(null) }
    // Mode d'optimisation du trajet d'approche affiché : changer le réglage en cours de suivi doit
    // le refaire, sans quoi il resterait le seul tracé de l'écran calculé dans l'ancien mode.
    var plannerApproachOptimization by remember { mutableStateOf<String?>(null) }
    // Arrivée sur une étape : l'index concerné, et les supports trouvés autour. `null` = aucune
    // feuille à l'écran. Ce n'est pas dérivé du trajet : on veut pouvoir fermer la feuille sans que
    // le cochage de l'étape la rouvre aussitôt.
    var tripArrivalStepIndex by remember { mutableStateOf<Int?>(null) }
    var tripArrivalSupports by remember { mutableStateOf<List<TripArrivalSupport>>(emptyList()) }
    var tripArrivalLoading by remember { mutableStateOf(false) }
    // Calcul transitoire de la route entre la position courante et la prochaine étape. Un trait
    // direct peut rester affiché en pointillés pendant ou après un échec, mais il ne doit jamais
    // commander l'orientation du curseur.
    var plannerApproachLoading by remember { mutableStateOf(false) }
    // La note se saisit en mémoire et n'est écrite qu'en fermant la feuille : `savePlan` réécrit le
    // fichier de TOUS les trajets, et le faire à chaque frappe se sentirait au clavier.
    var tripArrivalNote by rememberSaveable { mutableStateOf("") }
    // Étapes déjà annoncées pendant ce suivi : repasser devant un pylône ne doit pas relancer la
    // proposition en boucle, et une étape décochée à la main peut au contraire la mériter à nouveau.
    val tripAnnouncedSteps = remember { mutableSetOf<Int>() }
    // Hauteur réellement mesurée de la barre du trajet : les trois barres (consultation, édition,
    // suivi) n'ont pas la même, et c'est elle qui dit de combien remonter ce qui vit en bas.
    var tripBarHeightPx by remember { mutableIntStateOf(0) }
    // Erreur éventuelle lors du calcul des segments d'itinéraire (serveur indisponible, réseau...)
    var plannerRouteErrorRes by remember { mutableStateOf<Int?>(null) }
    var plannerRouteRetryTrigger by remember { mutableIntStateOf(0) }
    // Sortie de l'édition : on demande s'il faut enregistrer, et on nomme/date la tournée si oui.
    var plannerAskToSave by remember { mutableStateOf(false) }
    var plannerSaving by remember { mutableStateOf(false) }

    /**
     * La tournée telle qu'elle était en entrant en édition.
     *
     * L'édition écrit au fil des gestes — il le faut, ne serait-ce que pour garder les segments
     * calculés et survivre à une rotation d'écran. Répondre « ne pas enregistrer » consiste donc à
     * **réécrire cet instantané**, pas à s'abstenir d'écrire. Pour une tournée qui vient d'être
     * créée, l'instantané est le brouillon vide : le restaurer revient bien à ne rien garder,
     * puisque la liste écarte les brouillons sans étape.
     */
    var plannerEditSnapshot by remember { mutableStateOf<TripPlan?>(null) }
    // Le trajet lui-même arrive par une lecture disque (LaunchedEffect), donc une image plus tard.
    // Faire dépendre l'INTERFACE de `plannerPlan` affichait donc une première image en « carte des
    // antennes » — bouton de partage présent, boussole à sa place habituelle — avant que tout ne se
    // reconfigure sous les yeux de l'utilisateur, ce qui se lit comme un bug.
    //
    // On décide donc à partir de l'argument de navigation, connu dès la première composition. Si le
    // trajet s'avère introuvable (supprimé entre-temps), on rend son interface normale à la carte
    // plutôt que de la laisser amputée sans barre.
    var plannerPlanMissing by remember { mutableStateOf(false) }
    val isPlannerMode = !plannedTripId.isNullOrBlank() && !plannerPlanMissing

    // ATTENTION : `isPlannerMode` et `tripMode` conviennent à l'interface, qui se recompose, mais
    // surtout PAS aux lambdas mémorisées -- calque de tap, écouteurs de marqueurs -- qui
    // captureraient la valeur de la toute première composition. Là-bas, on lit `plannerPlan` et
    // `tripMode` directement : ce sont des délégués d'état, donc la lecture rend la valeur du
    // moment. Ne pas « simplifier » en réutilisant un booléen dérivé dans une lambda.
    val tripOverlay = remember { FolderOverlay() }

    LaunchedEffect(plannedTripId) {
        val loaded = plannedTripId?.takeIf { it.isNotBlank() }?.let { id ->
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                TripPlanStore.readOne(context, id)
            }
        }
        plannerPlan = loaded
        // Identifiant fourni mais trajet absent : on relâche le mode trajet, sinon la carte reste
        // sans son interface et sans barre.
        plannerPlanMissing = !plannedTripId.isNullOrBlank() && loaded == null
        // Les deux modes posent des points : on n'entre pas dans le planificateur en laissant la
        // mesure active.
        if (plannerPlan != null) isMeasuringMode = false
    }

    // Capture l'état d'avant dès qu'on entre en édition, et le relâche en sortant.
    LaunchedEffect(tripMode, plannerPlan?.id) {
        if (tripMode == TRIP_MODE_EDIT) {
            if (plannerEditSnapshot == null) plannerEditSnapshot = plannerPlan
        } else {
            plannerEditSnapshot = null
        }
    }

    fun savePlan(next: TripPlan) {
        plannerPlan = next
        TripPlanStore.save(context, next)
    }

    fun addTripStep(
        latitude: Double,
        longitude: Double,
        label: String,
        kind: String,
        supportId: String? = null
    ) {
        val current = plannerPlan ?: return
        val step = TripStep(
            latitude = latitude,
            longitude = longitude,
            label = label,
            kind = kind,
            supportId = supportId,
            visitedAtMillis = null,
            note = null,
            profileToNext = null
        )
        val insertAt = plannerInsertAfterIndex?.let { (it + 1).coerceIn(0, current.steps.size) }
        plannerInsertAfterIndex = null

        if (insertAt == null) {
            // Ajout en fin de tournée : les segments déjà calculés gardent leurs indices.
            savePlan(current.copy(steps = current.steps + step))
        } else {
            // Insertion au milieu : tous les indices suivants glissent, les segments enregistrés ne
            // désignent plus les bonnes étapes. On repart d'un calcul propre.
            val steps = current.steps.toMutableList().apply { add(insertAt, step) }
            savePlan(current.copy(steps = steps, legs = emptyList()))
        }
    }

    /** Réordonne, supprime ou coche une étape. Tout remaniement d'ordre périme les segments. */
    fun mutateTripSteps(transform: (MutableList<TripStep>) -> Unit) {
        val current = plannerPlan ?: return
        val steps = current.steps.toMutableList().apply(transform)
        savePlan(current.copy(steps = steps, legs = emptyList()))
    }

    /**
     * Efface le tracé derrière soi, et rallume ce qu'un demi-tour remet devant.
     *
     * Appliqué sur les traits déjà posés plutôt qu'en reconstruisant le calque : la progression
     * change à chaque relevé GPS, et refaire les pastilles d'étapes une fois par seconde recréerait
     * leurs images pour rien.
     */
    fun applyTripRouteTrim(map: MapView) {
        val progress = tripProgress
        tripLegDrawings.forEach { drawing ->
            val remaining = when {
                progress == null -> drawing.points
                drawing.ordinal < progress.legOrdinal -> emptyList()
                drawing.ordinal > progress.legOrdinal -> drawing.points
                else -> remainingLegPoints(drawing.points, progress.distanceIntoLegMeters)
            }
            drawing.polyline.isEnabled = remaining.size >= 2
            if (remaining.size >= 2) {
                drawing.polyline.setPoints(remaining.map { GeoPoint(it[0], it[1]) })
            }
        }
        tripArrowMarkers.forEach { arrow ->
            arrow.marker.isEnabled = progress == null ||
                arrow.ordinal > progress.legOrdinal ||
                (arrow.ordinal == progress.legOrdinal &&
                    arrow.distanceIntoLegMeters > progress.distanceIntoLegMeters)
        }
        map.invalidate()
    }

    fun refreshTripLayers(map: MapView) {
        tripOverlay.items.clear()
        tripLegDrawings.clear()
        tripArrowMarkers.clear()
        val plan = plannerPlan
        if (plan == null) {
            tripFlowArrows = emptyList()
            map.invalidate()
            return
        }

        // Trajet d'approche d'abord, sous la tournée : c'est le chemin pour aller la prendre, pas
        // la tournée elle-même, d'où sa couleur distincte.
        plannerApproachPoints?.takeIf { it.size >= 2 }?.let { approach ->
            tripOverlay.add(
                Polyline(map).apply {
                    outlinePaint.color = TRIP_APPROACH_COLOR
                    outlinePaint.strokeWidth = 7f
                    if (!plannerApproachRouted) {
                        outlinePaint.pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
                    }
                    setPoints(approach.map { GeoPoint(it[0], it[1]) })
                }
            )
        }

        plan.legPairs().forEachIndexed { ordinal, (fromIndex, toIndex) ->
            val computed = plan.legBetween(fromIndex, toIndex)?.points()?.takeIf { it.size >= 2 }
            // Segment pas encore calculé : trait direct en pointillés. Dire « je ne connais pas
            // encore la route » vaut mieux que d'en dessiner une fausse.
            val legPoints = computed ?: listOf(
                doubleArrayOf(plan.steps[fromIndex].latitude, plan.steps[fromIndex].longitude),
                doubleArrayOf(plan.steps[toIndex].latitude, plan.steps[toIndex].longitude)
            )

            val polyline = Polyline(map).apply {
                outlinePaint.color = TRIP_STEP_COLOR
                outlinePaint.strokeWidth = 8f
                if (computed == null) {
                    outlinePaint.pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
                }
                setPoints(legPoints.map { GeoPoint(it[0], it[1]) })
            }
            tripOverlay.add(polyline)
            tripLegDrawings += TripLegDrawing(
                ordinal = ordinal,
                points = legPoints,
                isRouted = computed != null,
                polyline = polyline
            )

            // Flèches de sens fixes, posées par-dessus le trait mais sous les pastilles d'étapes.
            // Réservées au suivi : ailleurs, c'est le fil animé qui porte le sens, et superposer
            // les deux jeux de flèches ne ferait que charger le tracé.
            val staticArrows = if (tripMode == TRIP_MODE_FOLLOW) {
                tripDirectionArrows(legPoints)
            } else {
                emptyList()
            }
            staticArrows.forEach { arrow ->
                val marker = Marker(map).apply {
                    position = GeoPoint(arrow.latitude, arrow.longitude)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = createTripArrowIcon(context, arrow.bearingDegrees)
                    // « À plat » : la flèche tourne avec la carte, donc elle continue de
                    // désigner la bonne direction quand on oriente au cap.
                    isFlat = true
                    // `false` = clic non consommé : toucher une flèche doit rester un toucher
                    // de carte, qui ajoute une étape en édition.
                    setOnMarkerClickListener { _, _ -> false }
                }
                tripOverlay.add(marker)
                tripArrowMarkers += TripArrowMarker(ordinal, arrow.distanceAlongMeters, marker)
            }
        }

        plan.steps.forEachIndexed { index, step ->
            val marker = Marker(map).apply {
                position = GeoPoint(step.latitude, step.longitude)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = createTripStepIcon(context, index + 1, step.visitedAtMillis != null)
                title = step.label
                // Toucher une pastille ouvre ses actions (déplacer, insérer, supprimer, cocher),
                // jamais une bulle osmdroid.
                setOnMarkerClickListener { _, _ ->
                    // En consultation on ne propose pas d'actions : ce mode ne modifie rien.
                    if (tripMode != TRIP_MODE_VIEW) plannerStepMenuIndex = index
                    true
                }
            }
            tripOverlay.add(marker)
        }

        // Rail du fil animé : le tracé entier à pas constant, recalculé seulement ici.
        tripFlowArrows = tripFlowTrack(plan)

        // Le calque vient d'être refait : il ignore où l'on en est. On le lui réapplique, sans quoi
        // le chemin déjà parcouru réapparaîtrait à chaque étape cochée.
        applyTripRouteTrim(map)
    }

    // Recalcul des segments manquants. La signature ne retient que ce qui invalide un tracé : les
    // positions des étapes, leur ordre, le profil, la fermeture de la boucle — et le choix « le plus
    // rapide / le plus court », qui périme les segments calculés dans l'autre mode.
    val tripRouteOptimization = AppConfig.routeOptimization()
    val tripRouteSignature = plannerPlan?.let { plan ->
        buildString {
            append(plan.id).append('|').append(plan.profile).append('|').append(plan.returnToStart)
            append('|').append(tripRouteOptimization)
            plan.steps.forEach { append('|').append(it.latitude).append(',').append(it.longitude) }
        }
    }
    LaunchedEffect(tripRouteSignature, plannerRouteRetryTrigger) {
        val current = plannerPlan ?: return@LaunchedEffect
        if (current.steps.size < 2) {
            plannerRouteErrorRes = null
            mapViewRef?.let { refreshTripLayers(it) }
            return@LaunchedEffect
        }
        plannerBusy = true
        val force = plannerRouteRetryTrigger > 0 && !current.isRouteComplete()
        val outcome = runCatching {
            TripRouteCalculator.computeRoute(current, force = force, optimization = tripRouteOptimization)
        }.getOrNull()
        plannerBusy = false
        if (outcome != null) {
            plannerRouteErrorRes = if (outcome.hasFailures) {
                tripRouteErrorMessageRes(outcome.lastError)
            } else {
                null
            }
            if (outcome.plan.legs != current.legs) {
                savePlan(outcome.plan)
            }
        } else {
            plannerRouteErrorRes = R.string.trips_route_error_server
        }
        mapViewRef?.let { refreshTripLayers(it) }
    }

    // Le suivi et la consultation ne portent pas le même jeu de flèches : ici le fil animé, là des
    // flèches fixes. Le changement de mode ne touche pas au trajet, donc rien d'autre ne redessine.
    LaunchedEffect(tripMode) {
        mapViewRef?.let { refreshTripLayers(it) }
    }

    val measureOverlay = remember { FolderOverlay() }
    val searchBoundaryOverlay = remember { FolderOverlay() }
    // ✅ LE CALQUE MACRO POUR LA VUE DÉZOOMÉE
    val macroOverlay = remember { FolderOverlay() }
    val fhLinksOverlay = remember { FolderOverlay() }
    val fhUnclusteredOverlay = remember { FolderOverlay() }
    val fhLinks by viewModel.fhLinks.collectAsStateWithLifecycle()
    val fhLinkedSiteIds = remember(fhLinks, AppConfig.showTechnoFH.value, AppConfig.showFhLinks.value) {
        if (!AppConfig.showTechnoFH.value || !AppConfig.showFhLinks.value || fhLinks.isEmpty()) {
            emptySet<String>()
        } else {
            buildSet<String> {
                fhLinks.forEach { link ->
                    add(link.idAnfrA)
                    add(link.idAnfrB)
                }
            }
        }
    }
    var selectedFhLink by remember { mutableStateOf<fr.geotower.data.models.FhLinkItem?>(null) }

    selectedFhLink?.let { link ->
        val opLabel = OperatorColors.keyFor(link.operatorLabel)
            ?.let { OperatorColors.specForKey(it)?.label }
            ?: link.operatorLabel?.takeIf { it.isNotBlank() && !it.startsWith("adm_") && !it.startsWith("op_") }
            ?: stringResource(R.string.common_unknown_operator)
        val currentLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: java.util.Locale.ROOT
        val distText = if (link.distanceM >= 1000) {
            String.format(currentLocale, "%.2f km", link.distanceM / 1000.0)
        } else {
            "${link.distanceM} m"
        }
        PaneAlertDialog(
            onDismissRequest = { selectedFhLink = null },
            title = { Text(stringResource(R.string.fh_dialog_title, opLabel)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.fh_dialog_distance, distText))
                    Text(stringResource(R.string.fh_dialog_azimuth, kotlin.math.round(link.azimutAb).toInt()))
                    Text(stringResource(R.string.fh_dialog_site_a, link.idAnfrA))
                    Text(stringResource(R.string.fh_dialog_site_b, link.idAnfrB))
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedFhLink = null }) {
                    Text(stringResource(R.string.appstrings_close))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            if (is3DMode || (is3DSupported && useMapLibre2D && mapViewRef?.tileProvider !is MapsForgeTileProvider)) {
                                map3dLat = link.latA
                                map3dLon = link.lonA
                                map3dRecenterTrigger++
                            } else {
                                mapViewRef?.let { map ->
                                    map.controller.setCenter(GeoPoint(link.latA, link.lonA))
                                    if (map.zoomLevelDouble < 13.0) {
                                        map.controller.setZoom(13.0)
                                    }
                                }
                            }
                            selectedFhLink = null
                        }
                    ) {
                        Text(stringResource(R.string.fh_dialog_view_a))
                    }
                    TextButton(
                        onClick = {
                            if (is3DMode || (is3DSupported && useMapLibre2D && mapViewRef?.tileProvider !is MapsForgeTileProvider)) {
                                map3dLat = link.latB
                                map3dLon = link.lonB
                                map3dRecenterTrigger++
                            } else {
                                mapViewRef?.controller?.animateTo(GeoPoint(link.latB, link.lonB))
                            }
                            selectedFhLink = null
                        }
                    ) {
                        Text(stringResource(R.string.fh_dialog_view_b))
                    }
                }
            }
        )
    }

    LaunchedEffect(mapViewRef, AppConfig.showTechnoFH.value, AppConfig.showFhLinks.value) {
        val map = mapViewRef ?: return@LaunchedEffect
        val bbox = map.boundingBox
        viewModel.refreshFhLinks(
            zoom = map.zoomLevelDouble,
            latNorth = bbox.latNorth,
            lonEast = bbox.lonEast,
            latSouth = bbox.latSouth,
            lonWest = bbox.lonWest
        )
    }

    FhLinksMapEffect(
        context = context,
        mapViewRef = mapViewRef,
        fhLinksOverlay = fhLinksOverlay,
        fhLinks = fhLinks,
        showTechnoFh = AppConfig.showTechnoFH.value,
        showFhLinks = AppConfig.showFhLinks.value,
        selectedOperatorKeys = AppConfig.selectedOperatorKeys.value,
        onSelectLink = { link -> selectedFhLink = link }
    )
    val signalQuestCoverageOverlay = remember { SignalQuestCoverageOverlay(context) }
    val speedtestOverlay = remember { fr.geotower.ui.screens.speedtests.SpeedtestMapOverlay() }
    val showSpeedtestMapMarkers by AppConfig.showSpeedtestMapMarkers
    val sitePhotoOverlay = remember { SitePhotoMapOverlay() }
    val showSitePhotoMapMarkers by AppConfig.showSitePhotoMapMarkers
    val sitePhotoMarkers by viewModel.sitePhotoMapMarkers.collectAsStateWithLifecycle()
    val speedtestEntries by remember { fr.geotower.data.speedtest.SpeedtestRepository.observeAll(context) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var selectedCoveragePoint by remember { mutableStateOf<SignalQuestCoveragePoint?>(null) }
    signalQuestCoverageOverlay.onPointClick = { selectedCoveragePoint = it }
    selectedCoveragePoint?.let { coveragePoint ->
        CoveragePointDetailDialog(
            point = coveragePoint,
            onDismiss = { selectedCoveragePoint = null }
        )
    }
    val radioOverlay = remember { FolderOverlay() }

    fun refreshSearchBoundaryOverlay(map: MapView, polygons: List<List<GeoPoint>>?) {
        searchBoundaryOverlay.items.clear()
        val boundaryPolygons = polygons
            ?.map { polygon -> polygon.map { point -> GeoPoint(point.latitude, point.longitude) } }
            ?.filter { it.size >= 3 }
            .orEmpty()

        if (boundaryPolygons.isEmpty()) {
            map.invalidate()
            return
        }

        val worldMask = object : org.osmdroid.views.overlay.Overlay() {
            private val path = android.graphics.Path()

            override fun draw(canvas: android.graphics.Canvas, projection: org.osmdroid.views.Projection) {
                path.reset()
                boundaryPolygons.forEach { geoPoints ->
                    var first = true
                    geoPoints.forEach { pt ->
                        val px = projection.toPixels(pt, null)
                        if (first) {
                            path.moveTo(px.x.toFloat(), px.y.toFloat())
                            first = false
                        } else {
                            path.lineTo(px.x.toFloat(), px.y.toFloat())
                        }
                    }
                    path.close()
                }

                canvas.save()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    canvas.clipOutPath(path)
                } else {
                    @Suppress("DEPRECATION")
                    canvas.clipPath(path, android.graphics.Region.Op.DIFFERENCE)
                }

                canvas.drawColor(android.graphics.Color.parseColor("#66000000"))
                canvas.restore()
            }
        }

        val outlinesOverlay = org.osmdroid.views.overlay.FolderOverlay()
        boundaryPolygons.forEach { polygon ->
            val outline = Polyline(map).apply {
                setPoints(polygon)
                outlinePaint.color = android.graphics.Color.RED
                outlinePaint.strokeWidth = 4f
                // Trait plein : l'extérieur est déjà assombri par le masque, donc les pointillés
                // n'apportaient rien et faisaient passer une limite exacte pour un tracé approximatif.
                outlinePaint.pathEffect = null
                outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
            }
            outlinesOverlay.add(outline)
        }

        searchBoundaryOverlay.add(worldMask)
        searchBoundaryOverlay.add(outlinesOverlay)
        map.invalidate()
    }

    var showLocationBtn by remember { mutableStateOf(prefs.getBoolean("show_map_location", true)) }
    var showZoomBtns by remember { mutableStateOf(prefs.getBoolean("show_map_zoom", true)) }
    var showToolbox by remember { mutableStateOf(prefs.getBoolean("show_map_toolbox", true)) }
    var showCompass by remember { mutableStateOf(prefs.getBoolean("show_map_compass", true)) }
    var showScale by remember { mutableStateOf(prefs.getBoolean("show_map_scale", true)) }
    var showAttribution by remember { mutableStateOf(prefs.getBoolean("show_map_attribution", true)) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                "show_map_location" -> showLocationBtn = prefs.getBoolean("show_map_location", true)
                "show_map_zoom" -> showZoomBtns = prefs.getBoolean("show_map_zoom", true)
                "show_map_toolbox" -> showToolbox = prefs.getBoolean("show_map_toolbox", true)
                "show_map_compass" -> showCompass = prefs.getBoolean("show_map_compass", true)
                "show_map_scale" -> showScale = prefs.getBoolean("show_map_scale", true)
                "show_map_attribution" -> showAttribution = prefs.getBoolean("show_map_attribution", true)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val showLocationMarker by AppConfig.showMapLocationMarker

    // --- Orientation de la carte ---------------------------------------------------------------
    // Deux réglages distincts : le droit de tourner la carte à deux doigts, et l'alignement
    // automatique sur la boussole. Ce dernier se coupe aussi depuis la carte (appui long sur la
    // boussole) et dès qu'un doigt reprend la main sur la rotation.
    val mapRotationEnabled by AppConfig.mapRotationEnabled
    val followOrientation = PowerProfile.mapFollowOrientation && AppConfig.hasCompass.value
    val setFollowOrientation: (Boolean) -> Unit = remember(prefs) {
        { enabled ->
            AppConfig.mapFollowOrientation.value = enabled
            prefs.edit().putBoolean(AppConfig.PREF_MAP_FOLLOW_ORIENTATION, enabled).apply()
        }
    }
    // Orientation courante, reflétée dans la composition : la MapView n'est pas observable, or la
    // rose des vents du bouton boussole doit tourner avec la carte. Écrite à la cadence des images
    // pendant une rotation : ses lecteurs doivent la lire au dessin (rose des vents) ou dans une
    // couche graphique, jamais dans le corps d'un composable — sans quoi tourner la carte
    // recomposerait tout l'écran, image après image.
    val mapOrientationState = remember {
        mutableFloatStateOf(normalizeMapOrientation(prefs.getFloat(PREF_LAST_MAP_ORIENTATION, 0f)))
    }
    // Appui court sur la rose des vents : nord en haut, et on lâche le cap de l'appareil — sans quoi
    // le capteur reprendrait la main dans la foulée.
    val resetMapOrientation: () -> Unit = {
        if (AppConfig.mapFollowOrientation.value) setFollowOrientation(false)
        if (tripMode == TRIP_MODE_FOLLOW) {
            navNorthUp = true
        }
        if (is3DMode || (is3DSupported && useMapLibre2D && mapViewRef?.tileProvider !is MapsForgeTileProvider)) {
            map3dBearing = 0f
            map3dRecenterTrigger++
        } else {
            mapViewRef?.applyOrientation(0f)
        }
        mapOrientationState.floatValue = 0f
    }

    var myCurrentLoc by remember { mutableStateOf<GeoPoint?>(null) }
    var currentSpeedKmH by remember { mutableIntStateOf(0) }

    // Suivi de tournée : à chaque position reçue, on recalcule où on en est et on coche ce qu'on
    // vient d'atteindre. Placé ici et non dans le bloc du planificateur, parce que `myCurrentLoc`
    // n'est déclarée que maintenant.
    LaunchedEffect(myCurrentLoc, tripMode, plannerPlan?.steps?.size, tripRouteOptimization) {
        val plan = plannerPlan
        val location = myCurrentLoc
        if (tripMode != TRIP_MODE_FOLLOW || plan == null || location == null) {
            plannerApproachLoading = false
            plannerFollowStatus = null
            // Hors suivi, le tracé se montre entier : on ne rejoue pas une tournée en consultation.
            if (tripProgress != null) {
                tripProgress = null
                mapViewRef?.let { applyTripRouteTrim(it) }
            }
            return@LaunchedEffect
        }

        val status = computeTripFollowStatus(plan, location.latitude, location.longitude)
        plannerFollowStatus = status

        // Si l'utilisateur est déjà sur l'itinéraire (sur un tronçon menant à une étape précise),
        // et que cette étape n'est pas encore la première non visitée, on prend en compte sa position
        // et on recalcule pour optimiser la suite de la tournée à partir de cette étape.
        val currentLeg = status.currentLeg
        if (currentLeg != null && currentLeg.toStepIndex in plan.steps.indices) {
            val toIndex = currentLeg.toStepIndex
            val firstUnvisited = plan.steps.indexOfFirst { it.visitedAtMillis == null }
            if (plan.steps[toIndex].visitedAtMillis == null && firstUnvisited >= 0 && toIndex != firstUnvisited) {
                val outcome = TripOrderOptimizer.optimizeRemainingSteps(plan, toIndex)
                if (outcome.changed) {
                    savePlan(outcome.plan)
                    mapViewRef?.let { refreshTripLayers(it) }
                    return@LaunchedEffect
                }
            }
        }

        // Où l'on en est sur le tracé : c'est ce qui l'efface derrière nous. On repart des points
        // déjà décodés pour le calque plutôt que de redécoder toutes les géométries à chaque relevé.
        tripProgress = tripRouteProgress(
            // Les lignes directes en pointillés ne sont que des indicateurs d'itinéraire manquant.
            // Les inclure ferait croire au GPS qu'il suit une route qui n'a jamais été calculée.
            legs = tripLegDrawings.map { drawing ->
                drawing.points.takeIf { drawing.isRouted }.orEmpty()
            },
            latitude = location.latitude,
            longitude = location.longitude,
            previousDistanceFromStartMeters = tripProgress?.distanceFromStartMeters
        )
        mapViewRef?.let { applyTripRouteTrim(it) }

        // Trajet d'approche : démarrer le suivi loin de l'étape à rejoindre est le cas normal --
        // on est chez soi, la tournée commence ailleurs. On calcule donc la route qui y mène depuis
        // là où l'on est, recalculée seulement si l'étape change ou si l'on s'est notablement
        // déplacé, pour ne pas solliciter le service à chaque position reçue.
        // Si l'on est déjà sur le tronçon menant à la prochaine étape, le tracé de la tournée suffit.
        val nextIndex = status.nextStepIndex
        val nextStep = nextIndex?.let { plan.steps.getOrNull(it) }
        val isOnLegToNext = currentLeg != null && currentLeg.toStepIndex == nextIndex
        if (nextStep == null || (status.distanceToNextMeters ?: 0.0) <= NAV_APPROACH_MIN_METERS || isOnLegToNext) {
            plannerApproachLoading = false
            if (plannerApproachPoints != null) {
                plannerApproachPoints = null
                plannerApproachForStep = null
                plannerApproachAnchor = null
                plannerApproachOptimization = null
                mapViewRef?.let { refreshTripLayers(it) }
            }
        } else {
            val anchor = plannerApproachAnchor
            val movedFar = anchor == null || haversineMeters(
                anchor[0], anchor[1], location.latitude, location.longitude
            ) > NAV_APPROACH_REFRESH_METERS
            val optimization = AppConfig.routeOptimization()

            if (plannerApproachForStep != nextIndex || movedFar ||
                plannerApproachOptimization != optimization
            ) {
                plannerApproachForStep = nextIndex
                plannerApproachAnchor = doubleArrayOf(location.latitude, location.longitude)
                plannerApproachOptimization = optimization
                val direct = listOf(
                    doubleArrayOf(location.latitude, location.longitude),
                    doubleArrayOf(nextStep.latitude, nextStep.longitude)
                )
                plannerApproachLoading = true
                val routed = try {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        RouteApi.getRoutePortions(direct, plan.profile, optimization)
                    }
                } catch (cancellation: kotlinx.coroutines.CancellationException) {
                    throw cancellation
                } catch (_: Throwable) {
                    null
                } finally {
                    plannerApproachLoading = false
                }?.firstOrNull()?.points

                // Comme pour un segment de tournée : faute de route connue, trait direct en
                // pointillés plutôt qu'une route inventée.
                plannerApproachRouted = routed != null
                plannerApproachPoints = routed ?: direct
                mapViewRef?.let { refreshTripLayers(it) }
            }
        }

        if (status.reachedStepIndices.isNotEmpty()) {
            val reachedAt = System.currentTimeMillis()
            val steps = plan.steps.mapIndexed { index, step ->
                if (index in status.reachedStepIndices) step.copy(visitedAtMillis = reachedAt) else step
            }
            // Cocher ne change pas l'ordre : les segments calculés restent valables.
            savePlan(plan.withUpdatedStepVisits(steps))
            mapViewRef?.let { refreshTripLayers(it) }

            // On ne s'est pas déplacé jusqu'à un pylône pour le cocher, mais pour le photographier :
            // c'est ici que la tournée sert à quelque chose. La proposition n'est faite qu'UNE fois
            // par étape et par suivi — repasser devant en revenant ne doit pas la relancer.
            val arrival = status.reachedStepIndices
                .filterNot { it in tripAnnouncedSteps }
                .minOrNull()
            if (arrival != null) {
                tripAnnouncedSteps += arrival
                tripArrivalStepIndex = arrival
                // Téléphone en poche ou écran éteint : la feuille s'ouvre quand même, mais personne
                // ne la voit. La notification ne fait que ramener l'application dessus.
                if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    TripArrivalNotifier.notifyArrival(
                        context = context,
                        tripId = plan.id,
                        stepIndex = arrival,
                        stepLabel = plan.steps.getOrNull(arrival)?.label?.takeIf { it.isNotBlank() }
                            ?: resources.getString(R.string.trips_step_fallback_pattern, arrival + 1)
                    )
                }
            }
        }
    }

    // Résolution du support sous l'étape atteinte. Séparée du cochage : elle lit la base, et la
    // feuille doit s'ouvrir tout de suite plutôt qu'après la requête.
    LaunchedEffect(tripArrivalStepIndex, plannerPlan?.id) {
        val index = tripArrivalStepIndex
        val step = index?.let { plannerPlan?.steps?.getOrNull(it) }
        if (step == null) {
            tripArrivalSupports = emptyList()
            tripArrivalLoading = false
            return@LaunchedEffect
        }
        tripArrivalNote = step.note.orEmpty()
        tripArrivalLoading = true
        tripArrivalSupports = runCatching {
            viewModel.loadTripStepSupports(step.latitude, step.longitude).map { details ->
                TripArrivalSupport(
                    supportId = details.support.supportId,
                    latitude = details.support.latitude,
                    longitude = details.support.longitude,
                    distanceMeters = details.support.distanceMeters,
                    address = details.address,
                    operators = supportSharedPhotoUploadOperators(details.antennas, prefs)
                )
            }.filter { it.operators.isNotEmpty() }
        }.getOrDefault(emptyList())
        tripArrivalLoading = false
    }


    // --- Déplacement continu du repère de position -------------------------------------------
    // Le GPS ne donne qu'un point par seconde : sans lissage le repère se téléporte. Le moteur
    // interpole, extrapole sur la vitesse et le cap du dernier relevé, et laisse l'estime piétonne
    // prendre le relais quand le signal se tait. Coupé d'office en mode faible consommation.
    val smoothDeadReckoning = remember { PedestrianDeadReckoning() }
    val smoothEngine = remember { SmoothLocationEngine(smoothDeadReckoning) }
    val smoothWakeChannel = remember { kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED) }
    // Compteur d'images : le lire depuis la phase de dessin force le repère à se redessiner avec la
    // projection de l'image courante (cf. la couche fluide, plus bas).
    var smoothFrameTick by remember { mutableIntStateOf(0) }
    var mapViewportTick by remember { mutableIntStateOf(0) }
    // Le suivi de tournée impose le rendu fluide, même si le réglage est coupé ou que le mode
    // économie l'a désactivé : la caméra de navigation a besoin d'une position à chaque image, et
    // le repère doit venir de la MÊME source qu'elle — sinon la carte glisse en continu pendant
    // que le repère saute d'un relevé à l'autre, et rien ne paraît verrouillé. Le surcoût est
    // marginal ici, l'écran étant de toute façon maintenu allumé pendant le suivi.
    val smoothLocationEnabled = canUseMapLocation &&
        (PowerProfile.smoothLocation || tripMode == TRIP_MODE_FOLLOW)
    // Pinceau partagé par la couche fluide (à l'écran) et par la capture de partage : quand le
    // lissage est actif, le calque osmdroid se tait, donc un map.draw() ne contient PAS le repère.
    // Sans ce second usage, l'image partagée ou copiée sortirait sans point de localisation.
    val locationMarkerPainter = remember(safePrimaryColor) {
        LocationMarkerPainter(context.resources.displayMetrics.density, safePrimaryColor)
    }
    var isToolboxExpanded by rememberSaveable { mutableStateOf(false) }
    var isTimeSliderVisible by rememberSaveable { mutableStateOf(false) }
    var timeSliderThreshold by rememberSaveable { mutableStateOf<Int?>(null) }
    var timeSliderStats by remember { mutableStateOf(TimeSliderStats(emptyMap(), 0)) }
    var timeSliderBarHeightPx by remember { mutableIntStateOf(0) }

    SideEffect {
        AppConfig.timeSliderActive.value = isTimeSliderVisible
        AppConfig.timeSliderThreshold.value = if (isTimeSliderVisible) timeSliderThreshold else null
    }

    LaunchedEffect(isTimeSliderVisible) {
        if (isTimeSliderVisible) {
            viewModel.ensureOldestServiceDateLoaded()
        }
    }

    // La barre du trajet occupe le bas de l'écran : sans ce relèvement, la colonne d'infos et les
    // boutons de zoom sont dessinés par-dessus, puisqu'ils viennent après dans le Box.
    //
    // Le calcul part de la hauteur mesurée de la barre, moins l'offset inférieur déjà appliqué par
    // ces éléments (`bottomBarPadding + 12 dp` quand la barre de navigation est présente, ou
    // `barre système + 32 dp` sinon), plus un jeu de 8 dp. Résultat : ils se posent JUSTE
    // au-dessus de la barre, quelle que soit celle des trois qui est affichée -- sans double-compter
    // `bottomBarPadding` et sans flotter très haut.
    val plannerBottomBarPadding = fr.geotower.ui.components.LocalGeoTowerBottomBarPadding.current
    val plannerLift = when {
        !isPlannerMode -> 0.dp

        tripBarHeightPx > 0 -> {
            val barHeight = with(androidx.compose.ui.platform.LocalDensity.current) {
                tripBarHeightPx.toDp()
            }
            val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val controlsBaseBottom = if (plannerBottomBarPadding > 0.dp) {
                plannerBottomBarPadding + sizing.spacing(12.dp)
            } else {
                systemBottom + sizing.spacing(32.dp)
            }
            (barHeight - controlsBaseBottom + sizing.spacing(8.dp))
                .coerceAtLeast(0.dp)
        }

        // Barre pas encore mesurée (première image) : on part d'une hauteur plausible plutôt que de
        // zéro, sinon les crédits et les boutons de zoom sautent visiblement à son apparition.
        else -> sizing.component(96.dp)
    }
    val todayDateInt = remember {
        val c = java.util.Calendar.getInstance()
        c.get(java.util.Calendar.YEAR) * 10000 + (c.get(java.util.Calendar.MONTH) + 1) * 100 + c.get(java.util.Calendar.DAY_OF_MONTH)
    }
    // Le slider temporel n'a de sens qu'avec la base ANFR locale (dates par site).
    // L'API live (fallback sans base) ne fournit pas les dates -> on masque le bouton.
    val timeSliderAvailable = fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value ==
        fr.geotower.data.db.DatabaseCountry.FR &&
        AppConfig.localDatabaseState.value ==
        fr.geotower.data.db.GeoTowerDatabaseValidator.LocalDatabaseState.VALID
    val safeBackNavigation = rememberSafeBackNavigation(navController, fallbackRoute = ROOT_FALLBACK_ROUTE)
    var operatorSearchPreviousOperatorKeys by rememberSaveable { mutableStateOf<List<String>?>(null) }

    fun applyOperatorSearchSelection(operatorKeys: Set<String>) {
        if (operatorSearchPreviousOperatorKeys == null) {
            operatorSearchPreviousOperatorKeys = AppConfig.selectedOperatorKeys.value.toList()
        }
        AppConfig.setSelectedOperatorKeys(operatorKeys)
    }

    fun restoreOperatorSearchSelection() {
        val previousOperatorKeys = operatorSearchPreviousOperatorKeys ?: return
        AppConfig.setSelectedOperatorKeys(previousOperatorKeys.toSet())
        operatorSearchPreviousOperatorKeys = null
    }

    fun cancelSharedPhotoSelection() {
        pendingSharedPhotoDraftId?.let { draftId ->
            SignalQuestUploadDraftStore.discard(draftId)
            MapFilterDefaults.endSharedPhotoSession(draftId, prefs)
        }
        restoreOperatorSearchSelection()
        if (navController.previousBackStackEntry != null) {
            safeBackNavigation.navigateBack()
        } else {
            val fallbackRoute = if (AppConfig.isBottomNavActive()) "map" else AppConfig.homeRoute()
            navController.navigate(fallbackRoute) {
                popUpTo(0)
                launchSingleTop = true
            }
        }
    }

    val adminAreaSessionId = adminArea?.takeIf { it.isNotBlank() && statsFilterId.isNullOrBlank() }?.let { "admin_area:$it" }
    MapScreenFilterSessionEffects(
        isSharedPhotoSelectionMode = isSharedPhotoSelectionMode,
        pendingSharedPhotoDraftId = pendingSharedPhotoDraftId,
        adminArea = adminArea,
        adminAreaSessionId = adminAreaSessionId,
        statsFilterId = statsFilterId,
        onCloseSplitScreen = onCloseSplitScreen,
        navController = navController,
        prefs = prefs
    )

    // ✅ CORRECTION : Gère le geste "Retour" physique du téléphone
    /**
     * Quitter l'édition d'une tournée : on demande s'il faut l'enregistrer.
     *
     * La question ne se pose que si quelque chose a bougé depuis l'entrée en édition — sinon on
     * sort directement, plutôt que de faire confirmer un travail qui n'a pas eu lieu.
     */
    val leaveTripEditing: () -> Unit = {
        val plan = plannerPlan
        val snapshot = plannerEditSnapshot
        val changed = plan != null && (snapshot == null || !plan.hasSameContentAs(snapshot))
        if (tripMode == TRIP_MODE_EDIT && changed) {
            plannerAskToSave = true
        } else {
            safeBackNavigation.navigateBack()
        }
    }

    /** Renonce aux modifications : on repose l'état d'avant, puis on sort. */
    val discardTripEditing: () -> Unit = {
        plannerEditSnapshot?.let { snapshot ->
            TripPlanStore.save(context, snapshot)
            plannerPlan = snapshot
        }
        plannerAskToSave = false
        safeBackNavigation.navigateBack()
    }

    var searchJob by remember { mutableStateOf<Job?>(null) }
    val mapProvider by AppConfig.mapProvider

    // ✅ NOUVEAU : Fournisseur effectif calculé une seule fois au chargement
    var effectiveProvider by remember { mutableIntStateOf(AppConfig.mapProvider.intValue) }
    var mapFiles by remember { mutableStateOf(emptyArray<java.io.File>()) }

    val activeMapCountry by fr.geotower.data.db.DatabaseCountryStore.activeCountryState

    // Synchronisation si l'utilisateur change la carte dans les paramètres
    LaunchedEffect(AppConfig.mapProvider.intValue, featureFlags, activeMapCountry) {
        val requestedProvider = MapProviderRules.sanitize(AppConfig.mapProvider.intValue)
        val offlineDir = java.io.File(context.getExternalFilesDir(null), "maps")
        val availableFiles = offlineDir.listFiles { file -> file.extension == "map" && file.length() > 0L } ?: emptyArray()
        mapFiles = availableFiles

        val baseProvider = if (requestedProvider == 4 && availableFiles.isEmpty()) {
            fallbackMapProvider()
        } else if (isMapProviderEnabled(requestedProvider)) {
            requestedProvider
        } else {
            fallbackMapProvider()
        }
        val nextProvider = if (baseProvider == 0 && activeMapCountry == fr.geotower.data.db.DatabaseCountry.CA) {
            1
        } else {
            baseProvider
        }
        val providerChanged = effectiveProvider != nextProvider
        effectiveProvider = nextProvider
        if (baseProvider != requestedProvider) {
            AppConfig.mapProvider.value = baseProvider
            prefs.edit().putInt("map_provider", baseProvider).apply()
        }
        if (providerChanged) {
            mapViewRef?.let { map ->
                map.loadVisibleAntennas(viewModel)
                map.invalidate()
            }
        }
    }

    // Vérification réseau + fichiers au premier affichage
    LaunchedEffect(featureFlags) {
        val offlineDir = java.io.File(context.getExternalFilesDir(null), "maps")
        val files = offlineDir.listFiles { file -> file.extension == "map" && file.length() > 0L } ?: emptyArray()
        mapFiles = files

        // Si on est hors ligne ET qu'on a bien téléchargé une carte
        if (!isNetworkAvailable(context) && files.isNotEmpty() && isMapProviderEnabled(4)) {
            effectiveProvider = 4 // On bascule silencieusement sur le hors-ligne
        }
    }

    val ignStyle by AppConfig.ignStyle
    var map3dStyleId by rememberSaveable {
        mutableIntStateOf(prefs.getInt(fr.geotower.utils.MapEngineConfig.PREF_MAP_3D_STYLE_ID, -1))
    }
    val current3dStyleUri = fr.geotower.utils.MapEngineConfig.resolveVectorStyleUri(map3dStyleId, ignStyle)
    val is3dDark = current3dStyleUri.contains("dark")
    val shouldInvertColors = ((mapProvider == 0 || mapProvider == 1) && ignStyle == 1)
    // Sur orthophoto seulement, les marqueurs sont cernés d'un liseré de contraste (cf. MapUtils).
    val satelliteMarkerContrast = MapUtils.isSatelliteBasemap(effectiveProvider, ignStyle)
    val isMapLibre2DActive = fr.geotower.utils.MapEngineConfig.isMapLibre2DActive(effectiveProvider)
    val isMapLibreShown = is3DMode || isMapLibre2DActive
    val mapLibreUseVector by AppConfig.mapLibreUseVector
    val effectiveMapLibreStyleUri = fr.geotower.utils.MapEngineConfig.resolveMapLibreStyleUri(
        styleId = map3dStyleId,
        effectiveProvider = effectiveProvider,
        ignStyle = ignStyle,
        forceVector = is3DMode
    )
    val latestSatelliteMarkerContrast = androidx.compose.runtime.rememberUpdatedState(satelliteMarkerContrast)
    val latestIsMapLibreShown by androidx.compose.runtime.rememberUpdatedState(isMapLibreShown)

    val clusterStrength = AppConfig.mapClusterStrength.intValue
    val keepAzimuthsWhenZoomedOut = AppConfig.keepAzimuthsWhenZoomedOut.value
    val markersOverlay = remember {
        object : GeoTowerMarkerClusterer(context) {
            override fun buildClusterMarker(cluster: GeoTowerStaticCluster, mapView: MapView): Marker {
                // 🚨 MODIFICATION : On écrase la zone de clic pour la forcer à être ronde !
                val m = object : Marker(mapView) {
                    override fun hitTest(event: android.view.MotionEvent, mapView: MapView): Boolean {
                        val pj = mapView.projection
                        val screenCoords = android.graphics.Point()
                        pj.toPixels(position, screenCoords)

                        val dx = event.x - screenCoords.x
                        val dy = event.y - screenCoords.y

                        // Rayon de clic mathématique de 22dp (parfait pour le doigt)
                        val clickRadius = 22f * mapView.context.resources.displayMetrics.density
                        return (dx * dx + dy * dy) <= (clickRadius * clickRadius)
                    }
                }

                m.position = GeoPoint(cluster.position.latitude, cluster.position.longitude)
                m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                val allOperators = mutableListOf<String>()
                for (i in 0 until cluster.size) {
                    val item = cluster.getItem(i)
                    @Suppress("UNCHECKED_CAST")
                    (item.relatedObject as? List<String>)?.let { allOperators.addAll(it) }
                }

                val osmCatMask = AppConfig.radioMapCategoryMask()
                val osmRadioColors = if (osmCatMask != 0 && radioMarkers.isNotEmpty()) {
                    radioMarkers
                        .asSequence()
                        .filter {
                            kotlin.math.abs(it.latitude - m.position.latitude) < 0.03 &&
                                kotlin.math.abs(it.longitude - m.position.longitude) < 0.04
                        }
                        .flatMap { MapUtils.radioMarkerColors(it.serviceMask, it.systemMask, osmCatMask, actorLabel = it.actorLabel).asSequence() }
                        .distinct()
                        .toList()
                } else {
                    emptyList()
                }
                m.icon = MapUtils.createClusterIcon(
                    context,
                    allOperators.distinct(),
                    cluster.size,
                    AppConfig.defaultOperator.value,
                    latestSatelliteMarkerContrast.value,
                    clusterStrength = AppConfig.mapClusterStrength.intValue,
                    radioRingColors = osmRadioColors
                )

                m.setOnMarkerClickListener { clickedMarker, map ->
                    // 1. On fige les coordonnées exactes AVANT toute autre action
                    val targetPoint = org.osmdroid.util.GeoPoint(
                        clickedMarker.position.latitude,
                        clickedMarker.position.longitude
                    )
                    // 2. On calcule le zoom souhaité (+1.5 est un bon compromis, modifiable !)
                    val targetZoom = map.zoomLevelDouble + 1.5

                    map.post {
                        // 3. ON TUE TOUTE ANIMATION EN COURS
                        map.controller.stopAnimation(false)

                        // 4. On utilise les setters purs (0% d'animation garantie)
                        map.controller.setZoom(targetZoom)
                        map.controller.setCenter(targetPoint)
                    }
                    true
                }
                return m
            }
        }.apply {
            val normalizedStrength = MapClusterStrengthProfile.normalize(clusterStrength)
            setRadius(if (normalizedStrength == 100) 250 else Math.round(250f * normalizedStrength / 100f))
        }
    }

    var hasAppliedClusterStrength by remember { mutableStateOf(false) }
    LaunchedEffect(clusterStrength, mapViewRef) {
        val map = mapViewRef ?: return@LaunchedEffect
        val isInitialApplication = !hasAppliedClusterStrength
        hasAppliedClusterStrength = true
        val targetRadius = if (isInitialApplication && clusterStrength == AppConfig.DEFAULT_MAP_CLUSTER_STRENGTH) {
            250
        } else {
            MapClusterStrengthProfile.nearbyRadiusPx(
                zoom = map.zoomLevelDouble,
                strength = clusterStrength
            )
        }
        markersOverlay.setRadius(targetRadius)
        markersOverlay.invalidate()
        map.invalidate()

        if (isInitialApplication) return@LaunchedEffect

        delay(PowerProfile.mapReloadDebounceMs)
        if (AppConfig.mapClusterStrength.intValue != clusterStrength) return@LaunchedEffect
        if (isMapLibreShown) {
            map3dViewportReloadTrigger++
        }
        map.loadVisibleAntennas(viewModel)
    }

    var focusHighlightTarget by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var focusHighlightTrigger by remember { mutableLongStateOf(0L) }

    fun triggerSiteFocusAnimation(target: GeoPoint) {
        focusHighlightTarget = target.latitude to target.longitude
        focusHighlightTrigger++
        if (isMapLibreShown) {
            map3dLat = target.latitude
            map3dLon = target.longitude
            map3dZoom = (18.0 - mapLibreZoomOffset).coerceIn(2.0, 20.0)
            currentZoom = 18.0
            currentLat = target.latitude
            map3dRecenterTrigger++
            map3dViewportReloadTrigger++
        }
        val map = mapViewRef ?: return
        lastStableMapCenter = target
        map.controller.stopAnimation(false)
        map.controller.setCenter(target)
        map.controller.setZoom(18.0)
        currentZoom = 18.0
        currentLat = target.latitude

        map.overlays.removeAll { it is SiteFocusHighlightOverlay }
        val overlay = SiteFocusHighlightOverlay(map, target, safePrimaryColor)
        val markerIndex = map.overlays.indexOf(markersOverlay)
        val insertIndex = if (markerIndex >= 0) markerIndex else map.overlays.size
        map.overlays.add(insertIndex, overlay)
        map.loadVisibleAntennas(viewModel)
        map.postInvalidateOnAnimation()
    }

    var lastAnimatedFocusTarget by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    LaunchedEffect(mapViewRef, isMapLibreShown, focusLat, focusLon) {
        if (focusLat == null || focusLon == null) return@LaunchedEffect
        if (mapViewRef == null && !isMapLibreShown) return@LaunchedEffect
        val key = Pair(focusLat, focusLon)
        if (lastAnimatedFocusTarget == key) return@LaunchedEffect
        lastAnimatedFocusTarget = key

        triggerSiteFocusAnimation(GeoPoint(focusLat, focusLon))
    }

    val azimuthState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(locationOverlayRef) {
        val overlay = locationOverlayRef as? CustomLocationOverlay ?: return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { azimuthState.floatValue }.collect { az ->
            overlay.currentCompassAzimuth = az
        }
    }
    val continuousAzimuth = remember { floatArrayOf(0f) }

    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    // Ouverture de la barre en attente de focus. Volontairement `remember` et non
    // `rememberSaveable` : après une rotation la barre est toujours ouverte, mais relever le
    // clavier tout seul serait intrusif — on ne le lève qu'à l'appui sur le bouton.
    var searchAutoFocusPending by remember { mutableStateOf(false) }

    // Suggestions ouvertes sous la barre pendant la frappe. `submittedSearchQuery` retient la
    // dernière saisie déjà lancée : sans elle, la liste se rouvrirait aussitôt sur le texte resté
    // dans la barre après une recherche, et masquerait le résultat qu'on vient de cadrer.
    var searchSuggestions by remember { mutableStateOf<List<MapSearchSuggestion>>(emptyList()) }
    var submittedSearchQuery by rememberSaveable { mutableStateOf<String?>(null) }
    val showSearchSuggestions = isSearchActive &&
        searchSuggestions.isNotEmpty() &&
        searchQuery.trim() != submittedSearchQuery

    val searchSuggestionMinLength = featureFlags.limitOrDefault(
        RemoteFeatureFlags.Limits.MAP_SEARCH_MIN_QUERY_LENGTH,
        MAP_SEARCH_SUGGESTION_MIN_QUERY_LENGTH
    )
    LaunchedEffect(searchQuery, isSearchActive, canUseMapSearch, searchSuggestionMinLength) {
        val cleanQuery = searchQuery.trim()
        val hasExplicitOperatorPrefix = extractExplicitOperatorQuery(cleanQuery) != null
        if (!isSearchActive || !canUseMapSearch || (!hasExplicitOperatorPrefix && cleanQuery.length < searchSuggestionMinLength)) {
            searchSuggestions = emptyList()
            return@LaunchedEffect
        }
        // Saisie déjà lancée : la barre porte l'intitulé du résultat affiché, rien à proposer
        // dessus. Sans cette garde, choisir une suggestion relancerait aussitôt la recherche
        // complète pour une liste qui resterait fermée.
        if (cleanQuery == submittedSearchQuery) return@LaunchedEffect
        // Une frappe fait repartir cet effet : la temporisation évite d'interroger la base à chaque
        // lettre, et l'annulation de la coroutine se charge d'abandonner la requête précédente.
        delay(MAP_SEARCH_SUGGESTION_DEBOUNCE_MS)
        searchSuggestions = buildMapSearchSuggestions(viewModel, cleanQuery)
    }

    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var showCityStatsPopup by rememberSaveable { mutableStateOf(false) }
    var showCityStatsDetail by rememberSaveable { mutableStateOf(false) }
    var isTrackingActive by rememberSaveable { mutableStateOf(false) }

    fun closeSearchAndReload() {
        isSearchActive = false
        searchAutoFocusPending = false
        focusManager.clearFocus()
        restoreOperatorSearchSelection()
        searchQuery = ""
        submittedSearchQuery = null
        searchSuggestions = emptyList()
        setCurrentCitySearch(null, null)
        searchBoundaryOverlay.items.clear()

        if (isMapLibreShown) {
            viewModel.clearCityFilter()
            map3dViewportReloadTrigger++
        } else {
            mapViewRef?.let { map ->
                map.clearCityFilterAndReloadVisible(viewModel)
            }
            mapViewRef?.invalidate()
        }
    }

    fun centerMapForSearch(
        lat: Double,
        lon: Double,
        osmZoom: Double,
        highlightSite: Boolean = false
    ) {
        if (highlightSite) {
            triggerSiteFocusAnimation(GeoPoint(lat, lon))
            return
        }
        if (isMapLibreShown) {
            map3dLat = lat
            map3dLon = lon
            map3dZoom = (osmZoom - mapLibreZoomOffset).coerceIn(2.0, 20.0)
            map3dRecenterTrigger++
        } else {
            mapViewRef?.let { map ->
                map.controller.setZoom(osmZoom)
                map.controller.setCenter(GeoPoint(lat, lon))
                map.invalidate()
            }
        }
    }

    fun frameMapForSearch(latNorth: Double, lonEast: Double, latSouth: Double, lonWest: Double) {
        if (isMapLibreShown) {
            map3dFrameBounds = doubleArrayOf(latNorth, lonEast, latSouth, lonWest)
            map3dFrameBoundsTrigger++
        } else {
            mapViewRef?.let { map ->
                val bbox = org.osmdroid.util.BoundingBox(latNorth, lonEast, latSouth, lonWest)
                if (map.width > 0 && map.height > 0) {
                    map.zoomToBoundingBox(bbox, true, 100)
                    map.invalidate()
                } else {
                    map.post {
                        map.zoomToBoundingBox(bbox, true, 100)
                        map.invalidate()
                    }
                }
            }
        }
    }

    androidx.activity.compose.BackHandler {
        if (isMeasuringMode) {
            isMeasuringMode = false
            clearMeasureSelections()
        } else if (tripMode == TRIP_MODE_EDIT && plannerPlan != null) {
            leaveTripEditing()
        } else if (isSharedPhotoSelectionMode) {
            cancelSharedPhotoSelection()
        } else if (isSearchActive) {
            closeSearchAndReload()
        } else if (onCloseSplitScreen != null) {
            restoreOperatorSearchSelection()
            onCloseSplitScreen()
        } else {
            restoreOperatorSearchSelection()
            safeBackNavigation.navigateBack()
        }
    }

    val toggle3DMode: () -> Unit = {
        if (is3DSupported) {
            if (isMapLibre2DActive) {
                is3DMode = !is3DMode
            } else if (!is3DMode) {
            val center = mapViewRef?.mapCenter ?: GeoPoint(currentLat, map3dLon)
            map3dLat = center.latitude
            map3dLon = center.longitude
            map3dZoom = ((mapViewRef?.zoomLevelDouble ?: currentZoom) - mapLibreZoomOffset).coerceIn(2.0, 20.0)
            map3dBearing = -(mapViewRef?.mapOrientation ?: 0f)
            isTrackingActive = false
            navCameraLocked = false
            mapViewRef?.onPause()
            if (showLocationMarker) {
                locationOverlayRef?.enableMyLocation()
            }
            is3DMode = true
        } else {
            is3DMode = false
            mapViewRef?.let { map ->
                map.onResume()
                map.controller.setCenter(GeoPoint(map3dLat, map3dLon))
                val osmZoom = (map3dZoom + mapLibreZoomOffset).coerceIn(2.0, 21.0)
                map.controller.setZoom(osmZoom)
                map.mapOrientation = -map3dBearing
                currentLat = map3dLat
                currentZoom = osmZoom
                mapOrientationState.floatValue = map3dBearing
                map.invalidate()
                map.loadVisibleAntennas(viewModel)
            }
        }
        }
    }

    // ================= CAMÉRA DE SUIVI DE TOURNÉE =================
    // Posé ici, après `isTrackingActive` : la poursuite d'osmdroid recentre la position au milieu
    // de l'écran à chaque image, et annulerait le cadrage « utilisateur en bas » posé plus bas.
    val currentView = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(tripMode) {
        val following = tripMode == TRIP_MODE_FOLLOW
        // Une tournée se suit la carte sous les yeux : un écran qui s'éteint toutes les trente
        // secondes rend le suivi inutilisable.
        currentView.keepScreenOn = following

        // Pendant le suivi, l'orientation vient du DÉPLACEMENT et non de la boussole : on coupe
        // donc le suivi de cap magnétique, qui se battrait avec elle -- puis on rend son réglage à
        // l'utilisateur, suivre une tournée une fois ne devant pas changer durablement sa carte.
        val hadFollowOrientation = AppConfig.mapFollowOrientation.value
        if (following && hadFollowOrientation) setFollowOrientation(false)
        if (following) {
            isTrackingActive = false
            locationOverlayRef?.disableFollowLocation()
            navCameraLocked = true
            navNorthUp = false
            // Pas de `setZoom` ici : la carte cadre encore toute la tournée, et sauter au zoom de
            // navigation d'un coup ferait perdre l'échelle qu'on quitte. C'est le survol qui
            // l'emmène, dès la première position connue.
            navSwoopPending = true

            // Départ à l'arrêt : aucun cap de déplacement n'est encore fiable, donc la boucle
            // d'images ne toucherait pas à l'orientation et la carte resterait sur l'angle qu'elle
            // traînait — reste d'alignement boussole ou rotation à deux doigts. On repart donc du
            // nord en haut, état déterminé, et le cap de marche prend le relais au premier mètre.
            tripHeadingSmoother.reset()
            navHeadingDegrees = null
            navNorthUp = false
            mapViewRef?.applyOrientation(0f)
            mapOrientationState.floatValue = 0f
        }

        onDispose {
            currentView.keepScreenOn = false
            if (following && hadFollowOrientation) setFollowOrientation(true)
            tripHeadingSmoother.reset()
            navHeadingDegrees = null
            navNorthUp = false
            // Un nouveau suivi reproposera les photos : on refait la tournée, on la rephotographie.
            tripAnnouncedSteps.clear()
            tripArrivalStepIndex = null
            navSwoopPending = false
        }
    }

    /**
     * Amène la carte sur un point en la faisant **reculer puis replonger**.
     *
     * Un saut de caméra laisse chercher où l'on a atterri ; le survol, lui, montre le trajet
     * parcouru et l'échelle qu'on quitte. C'est ce que font les applis de cartographie quand on se
     * recentre, et ce qui rend un lancement de tournée lisible.
     *
     * @return `true` si le survol a été lancé, `false` s'il n'y avait pas de quoi bouger —
     *   l'appelant pose alors la caméra directement.
     */
    fun swoopMapTo(map: MapView, latitude: Double, longitude: Double, targetZoom: Double): Boolean {
        if (map.width <= 0 || map.height <= 0) return false
        val center = map.mapCenter
        val outZoom = mapSwoopZoom(
            fromLatitude = center.latitude,
            fromLongitude = center.longitude,
            toLatitude = latitude,
            toLongitude = longitude,
            currentZoom = map.zoomLevelDouble,
            targetZoom = targetZoom,
            viewportWidthPixels = map.width,
            viewportHeightPixels = map.height,
            borderPixels = (TRIP_FRAME_BORDER_DP * context.resources.displayMetrics.density).toInt()
        )
        val startZoom = map.zoomLevelDouble
        val gentleOutZoom = maxOf(outZoom, minOf(startZoom, targetZoom) - 2.5)
        if (targetZoom - gentleOutZoom < 0.1 && startZoom - gentleOutZoom < 0.1) return false

        mapSwoopToken++
        val token = mapSwoopToken
        mapSwoopActive = true
        map.controller.stopAnimation(false)

        val startLatitude = center.latitude
        val startLongitude = center.longitude

        // Vol piloté image par image plutôt que confié à deux `animateTo` enchaînés. Ce que fait
        // osmdroid à chaque image est exactement ce qu'on fait ici — zoom, centre, invalidation —
        // mais en le tenant soi-même, le mouvement est d'un seul tenant et l'adoucissement nous
        // appartient. Le dézoom maximal est borné pour éviter de charger une dizaine de niveaux
        // de tuiles en plein vol.
        scope.launch {
            val beganAtNs = withFrameNanos { it }
            while (true) {
                val nowNs = withFrameNanos { it }
                // Survol remplacé ou annulé entre deux images : celui-ci n'a plus la main.
                if (mapSwoopToken != token) return@launch

                val elapsed = (nowNs - beganAtNs) / 1_000_000.0 / MAP_SWOOP_DURATION_MS
                val progress = elapsed.coerceIn(0.0, 1.0)

                // Le déplacement, lui, est adouci sur TOUTE la durée : la carte glisse sans jamais
                // s'arrêter, y compris au sommet de l'arc où le zoom, lui, marque le pas.
                val glide = mapSwoopEase(progress)
                val zoom = if (progress <= MAP_SWOOP_OUT_FRACTION) {
                    val phase = mapSwoopEase(progress / MAP_SWOOP_OUT_FRACTION)
                    startZoom + (gentleOutZoom - startZoom) * phase
                } else {
                    val phase = mapSwoopEase(
                        (progress - MAP_SWOOP_OUT_FRACTION) / (1.0 - MAP_SWOOP_OUT_FRACTION)
                    )
                    gentleOutZoom + (targetZoom - gentleOutZoom) * phase
                }

                map.controller.setZoom(zoom)
                // Instance neuve : osmdroid GARDE la référence comme centre courant, lui passer un
                // point réutilisable le ferait muter dans son dos.
                map.controller.setCenter(
                    GeoPoint(
                        startLatitude + (latitude - startLatitude) * glide,
                        startLongitude + (longitude - startLongitude) * glide
                    )
                )
                map.invalidate()
                if (progress >= 1.0) break
            }
            // Rendre la main à la caméra ordinaire une fois posé, et déclencher immédiatement un
            // unique rechargement du viewport final (setCenter/setZoom à l'identique ne relance
            // pas toujours onScroll/onZoom dans osmdroid).
            if (mapSwoopToken == token) {
                mapSwoopActive = false
                map.controller.setZoom(targetZoom)
                map.controller.setCenter(GeoPoint(latitude, longitude))
                reloadOsmdroidViewport?.invoke()
            }
        }
        return true
    }

    /** Le doigt gagne toujours : un glissement pendant un survol l'interrompt sur place. */
    fun cancelMapSwoop() {
        if (!mapSwoopActive) return
        mapSwoopToken++
        mapSwoopActive = false
        mapViewRef?.controller?.stopAnimation(false)
        reloadOsmdroidViewport?.invoke()
    }

    /**
     * Le cap à suivre quand le GPS n'en donne pas : à l'arrêt, et donc au démarrage du suivi.
     *
     * Sans lui la carte reste au nord et le trajet à parcourir barre l'écran en travers — ce n'est
     * pas ce que montre une appli de guidage à l'arrêt. On lit donc la direction du **tracé** :
     * d'abord celle de l'approche réellement calculée, qui part exactement d'où l'on est ; à défaut
     * celle du segment déjà calculé qui mène à l'étape suivante. Une ligne directe en pointillés ne
     * sert qu'à montrer ce qui reste à calculer : elle ne doit pas orienter le curseur.
     */
    fun navRouteHeadingOrNull(): Double? {
        if (plannerApproachLoading) return null
        plannerApproachPoints?.let { approach ->
            if (!plannerApproachRouted) return null
            routeHeadingAhead(approach)?.let { return it }
            return null
        }

        val plan = plannerPlan ?: return null
        val nextIndex = plannerFollowStatus?.nextStepIndex ?: return null
        plan.legBetween(nextIndex - 1, nextIndex)?.points()?.takeIf { it.size >= 2 }
            ?.let { leg -> routeHeadingAhead(leg)?.let { return it } }

        // Pas de cap de repli à vol d'oiseau : une ligne droite pointillée n'est pas un itinéraire.
        return null
    }

    /**
     * Le cap qui commande la carte et la flèche pendant un suivi.
     *
     * Tant que le déplacement mesuré va dans le sens du tracé, c'est **le tracé** qui fait foi : la
     * flèche suit la ligne au lieu de frétiller au gré du GPS sur une route parfaitement droite. Dès
     * qu'on s'en écarte franchement — virage, demi-tour, sortie de route — la mesure reprend la main.
     */
    fun navEffectiveHeading(): Double? =
        headingAlignedToRoute(navHeadingDegrees, tripProgress?.bearingDegrees)
            ?: navRouteHeadingOrNull()

    /**
     * Pose la caméra du suivi : cap de marche en haut, repère à la hauteur des boutons de zoom.
     *
     * Une seule implémentation, partagée par la boucle d'images et par le bouton de recentrage. Ce
     * dernier ne peut pas se contenter de rattacher la caméra : la boucle d'images s'endort dès
     * qu'on est immobile, si bien que le bouton ne ferait alors que zoomer là où l'on avait fait
     * glisser la carte — c'est-à-dire n'importe où.
     *
     * @param snapOrientation pose le cap d'un coup au lieu de l'amener en douceur. C'est ce qu'on
     *   veut d'un recentrage volontaire ou d'une pose à l'arrêt ; la boucle d'images, elle, lisse.
     * @param recenter à `false` quand la vue est déjà cadrée au pixel près : inutile de redessiner.
     * @param zoom zoom à atteindre, ou `null` pour garder celui de la carte.
     * @param swoop amène la carte par un survol au lieu de la poser sèchement.
     */
    fun applyNavigationCamera(
        map: MapView,
        latitude: Double,
        longitude: Double,
        snapOrientation: Boolean,
        recenter: Boolean = true,
        zoom: Double? = null,
        swoop: Boolean = false
    ) {
        val heading = if (navNorthUp) null else navEffectiveHeading()
        if (navNorthUp) {
            if (map.mapOrientation % 360f != 0f) {
                map.applyOrientation(0f)
                mapOrientationState.floatValue = 0f
            }
        } else if (heading != null) {
            val wanted = normalizeMapOrientation(-heading.toFloat())
            val next = if (snapOrientation) {
                wanted
            } else {
                val turn = shortestAngleDelta(map.mapOrientation, wanted)
                if (abs(turn) <= NAV_ORIENTATION_DEAD_ZONE_DEG) {
                    map.mapOrientation
                } else {
                    normalizeMapOrientation(map.mapOrientation + turn * NAV_ORIENTATION_EASING)
                }
            }
            if (next != map.mapOrientation) {
                map.applyOrientation(next)
                mapOrientationState.floatValue = next
            }
        }
        if (!recenter) return

        // Où poser le repère à l'écran : à la hauteur des boutons de zoom, mesurée et non devinée.
        val anchorY = navAnchorInMapOrNull(map.height)
        val aheadFraction = if (anchorY != null) {
            (anchorY.toDouble() / map.height - 0.5).coerceIn(0.0, NAV_CAMERA_MAX_AHEAD_FRACTION)
        } else {
            NAV_CAMERA_AHEAD_FRACTION
        }

        // Le décalage « utilisateur en bas » se mesure en mètres : il dépend donc du zoom d'ARRIVÉE,
        // pas de celui d'où l'on part. Le calculer sur le zoom courant ferait atterrir le repère à
        // côté de son ancrage à la fin d'un survol.
        val finalZoom = zoom ?: map.zoomLevelDouble
        val target = navigationCameraTarget(
            latitude = latitude,
            longitude = longitude,
            // Toujours viser dans l'axe RÉEL de la carte (après rotation lissée ou immédiate) :
            // utiliser le cap cible pendant une rotation en cours décalerait le repère sur le côté.
            headingDegrees = normalizeDegrees(-map.mapOrientation.toDouble()),
            zoom = finalZoom,
            screenHeightPixels = map.height,
            aheadFraction = aheadFraction
        )
        if (swoop && swoopMapTo(map, target[0], target[1], finalZoom)) return

        if (zoom != null) map.controller.setZoom(zoom)
        // Instance neuve : osmdroid GARDE la référence comme centre courant, lui passer un point
        // réutilisable le ferait muter dans son dos.
        map.controller.setCenter(GeoPoint(target[0], target[1]))
    }

    /** Écrit la note de terrain dans l'étape, si elle a changé. Une seule écriture, à la fermeture. */
    fun commitTripArrivalNote(stepIndex: Int) {
        val plan = plannerPlan ?: return
        val step = plan.steps.getOrNull(stepIndex) ?: return
        val next = tripArrivalNote.trim().takeIf { it.isNotBlank() }
        if (next == step.note) return
        savePlan(
            plan.copy(
                steps = plan.steps.toMutableList().apply {
                    set(stepIndex, step.copy(note = next))
                }
            )
        )
    }

    /**
     * Passe la main à l'écran d'envoi SignalQuest, sans photo : c'est lui qui ouvre l'appareil
     * photo, la galerie ou les fichiers.
     *
     * Rien n'est refait ici — ni sélecteur, ni file d'attente, ni notification de progression. On se
     * contente de lui donner la cible : le support, ses opérateurs avec LEURS azimuts (deux
     * opérateurs d'un pylône mutualisé n'ont pas les mêmes), l'adresse, et de quoi recréditer
     * l'étape une fois l'envoi lancé.
     */
    fun openTripPhotoUpload(
        tripId: String,
        stepIndex: Int,
        support: TripArrivalSupport,
        operators: List<SupportSharedPhotoUploadOperator>
    ) {
        val first = operators.firstOrNull() ?: return
        // Deux opérateurs locaux peuvent viser la même cible SignalQuest (SRR et SFR…) : une seule
        // cible, mais tous leurs azimuts.
        val targetsByOperator = linkedMapOf<String, SignalQuestUploadTarget>()
        operators.forEach { operator ->
            val known = targetsByOperator[operator.uploadOperator]
            targetsByOperator[operator.uploadOperator] = SignalQuestUploadTarget(
                operator = operator.uploadOperator,
                azimuts = SignalQuestUploadTargets.mergeAzimuts(known?.azimuts, operator.azimuts)
            )
        }
        val encodedTargets = Uri.encode(
            SignalQuestUploadTargets.encode(targetsByOperator.values.toList())
        )
        fun navigateWithSiteId(resolvedSiteId: String) {
            navController.navigate(
                "sq_upload/${Uri.encode(resolvedSiteId)}/${Uri.encode(first.uploadOperator)}" +
                    "?lat=${support.latitude}" +
                    "&lon=${support.longitude}" +
                    "&azimuts=${Uri.encode(first.azimuts)}" +
                    "&operatorTargets=$encodedTargets" +
                    "&address=${Uri.encode(support.address)}" +
                    "&tripId=${Uri.encode(tripId)}" +
                    "&tripStep=$stepIndex"
            )
        }
        if (support.supportId.startsWith("CA-", ignoreCase = true)) {
            scope.launch {
                val caRecordId = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    fr.geotower.data.CaIsedSiteDetailsRepository.loadForSite(context, support.supportId)
                }?.recordId?.takeIf { it.isNotBlank() }
                navigateWithSiteId(caRecordId ?: support.supportId)
            }
        } else {
            navigateWithSiteId(support.supportId)
        }
    }

    /**
     * Zoomer à la main pendant le suivi rend la main à l'utilisateur, exactement comme un glissement
     * du doigt.
     *
     * Sans cela le repère resterait peint à son point d'ancrage alors que le cadrage, lui, est
     * calculé pour le zoom du suivi : en dézoomant, il continuait d'occuper le même pixel sans plus
     * désigner l'endroit où l'on se trouve. Détaché, il retrouve sa vraie place ; le bouton de
     * recentrage rattache le tout.
     */
    fun releaseNavCameraForManualZoom() {
        if (tripMode == TRIP_MODE_FOLLOW) navCameraLocked = false
        // Zoomer pendant un survol, c'est vouloir autre chose que ce qu'il allait montrer.
        cancelMapSwoop()
    }

    // À l'arrêt, la boucle d'images dort : plus rien ne tiendrait la caméra. C'est donc ici que la
    // carte se pose et s'oriente quand on ne bouge pas — au démarrage du suivi, à un feu, ou juste
    // après avoir rattaché la caméra. Le cap vient alors du tracé, pas du GPS qui se tait.
    LaunchedEffect(
        myCurrentLoc, navHeadingDegrees, plannerApproachPoints,
        plannerFollowStatus?.nextStepIndex, tripMode, navCameraLocked,
        navNorthUp, mapViewRef, mapSwoopActive
    ) {
        if (tripMode != TRIP_MODE_FOLLOW || !navCameraLocked) return@LaunchedEffect
        val map = mapViewRef ?: return@LaunchedEffect
        val location = myCurrentLoc ?: return@LaunchedEffect
        if (mapSwoopActive) return@LaunchedEffect

        // Première position depuis le lancement du suivi : c'est le moment du survol, la carte
        // cadrant encore la tournée entière.
        val launching = navSwoopPending
        if (launching) navSwoopPending = false
        // En mouvement, c'est la boucle d'images qui commande : deux poursuites sur la même carte se
        // battraient. On ne prend la main que là où elle s'arrête — sauf pour le survol de
        // lancement, qui doit partir même si l'on roule déjà.
        if (!launching && !smoothEngine.isIdle(SystemClock.elapsedRealtime())) return@LaunchedEffect

        applyNavigationCamera(
            map = map,
            latitude = location.latitude,
            longitude = location.longitude,
            snapOrientation = true,
            zoom = if (launching) NAV_FOLLOW_ZOOM else null,
            swoop = launching
        )
    }

    /**
     * Cadrage d'ouverture : en arrivant sur un trajet, on montre la tournée **entière** plutôt que
     * la portion de carte où l'on se trouvait. Une seule fois par trajet — refaire le cadrage à
     * chaque recomposition rendrait la carte impossible à déplacer.
     */
    var tripFramedForId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tripMode, plannerPlan?.id) {
        val plan = plannerPlan ?: return@LaunchedEffect
        // Le suivi et l'édition ont leur propre logique de vue : seule la consultation cadre.
        if (tripMode != TRIP_MODE_VIEW || tripFramedForId == plan.id) return@LaunchedEffect
        val map = mapViewRef ?: return@LaunchedEffect
        val box = tripBoundingBox(plan) ?: return@LaunchedEffect
        tripFramedForId = plan.id

        // `post` : à la première composition la MapView n'est pas encore mesurée, et un cadrage
        // demandé sur une vue de taille nulle ne fait rien du tout.
        map.post {
            if (map.width <= 0 || map.height <= 0) return@post
            // Le cadrage d'osmdroid raisonne carte au nord : une carte restée tournée par un suivi
            // précédent verrait son tracé rogné.
            map.applyOrientation(0f)
            mapOrientationState.floatValue = 0f

            // Marge uniforme majorée d'une demi-hauteur de barre, puis contenu remonté d'autant :
            // il reste la marge voulue en haut, et la barre du bas ne recouvre plus le tracé.
            val lift = tripBarHeightPx / 2
            val border =
                (TRIP_FRAME_BORDER_DP * context.resources.displayMetrics.density).toInt() + lift

            val zoom = tripFrameZoom(box, map.width, map.height, border)
            val centerLat = (box[0] + box[2]) / 2.0
            val centerLon = (box[1] + box[3]) / 2.0
            map.controller.setZoom(zoom)

            // Décalage calculé, pas relu dans la projection : après un changement de zoom, celle-ci
            // n'est à jour qu'à la passe de dessin suivante. Viser un point plus au SUD fait monter
            // le contenu à l'écran, ce qui dégage la barre du bas.
            val center = if (lift > 0) {
                destinationPoint(
                    latitude = centerLat,
                    longitude = centerLon,
                    bearingDegrees = 180.0,
                    distanceMeters = lift * metersPerPixel(centerLat, zoom)
                )
            } else {
                doubleArrayOf(centerLat, centerLon)
            }
            map.controller.setCenter(GeoPoint(center[0], center[1]))
        }
    }

    // Appui long sur la rose des vents. Aligner la carte sur son cap depuis l'autre bout de la
    // France n'aurait aucun sens : en allumant le suivi, on ramène la carte sur la position, au
    // même cadrage que le bouton de localisation (zoom du réglage « Zoom du bouton GPS »).
    val applyFollowOrientation: (Boolean) -> Unit = { enabled ->
        setFollowOrientation(enabled)
        val map = mapViewRef
        if (enabled && map != null && isLocationReady && canUseMapLocation) {
            val locationOverlay = locationOverlayRef

            fun centerOn(location: GeoPoint) {
                val zoom = preferredLocationZoom()
                map.controller.stopAnimation(false)
                map.controller.setZoom(zoom)
                map.controller.setCenter(location)
                currentZoom = zoom
                currentLat = location.latitude
            }

            val known = locationOverlay?.myLocation ?: myCurrentLoc
            if (known != null) {
                centerOn(known)
            } else if (locationOverlay != null) {
                // Pas encore de relevé : on recentre au premier qui tombe plutôt que de ne rien faire.
                locationOverlay.enableMyLocation()
                locationOverlay.runOnFirstFix {
                    locationOverlay.myLocation?.let { first -> map.post { centerOn(first) } }
                }
            }
        }
    }
    val toggleFollowOrientation: () -> Unit = {
        if (tripMode == TRIP_MODE_FOLLOW) {
            navNorthUp = toggleTripFollowOrientation(
                currentNorthUp = navNorthUp,
                map = mapViewRef,
                navCameraLocked = navCameraLocked,
                location = myCurrentLoc ?: locationOverlayRef?.myLocation,
                effectiveHeading = navEffectiveHeading(),
                mapOrientationState = mapOrientationState,
                applyNavCamera = { map, lat, lon ->
                    applyNavigationCamera(
                        map = map,
                        latitude = lat,
                        longitude = lon,
                        snapOrientation = true
                    )
                }
            )
        } else {
            applyFollowOrientation(!AppConfig.mapFollowOrientation.value)
        }
    }

    /**
     * À appeler avant de cadrer la carte sur un résultat de recherche.
     *
     * La poursuite GPS recentre la carte à chaque image et avale le glissement à un doigt : sans
     * cette main levée, la ville ou le département cherché serait cadré puis aussitôt ramené sur la
     * position, et la recherche paraîtrait sans effet.
     */
    val releaseLocationFollowForSearch: () -> Unit = {
        if (isTrackingActive) {
            isTrackingActive = false
            locationOverlayRef?.disableFollowLocation()
        }
    }

    var appliedInitialAdminArea by rememberSaveable(adminArea) { mutableStateOf<String?>(null) }
    LaunchedEffect(adminArea, mapViewRef, isMapLibreShown) {
        val code = adminArea?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (appliedInitialAdminArea == code) return@LaunchedEffect
        if (!isMapLibreShown && mapViewRef == null) return@LaunchedEffect
        val area = decodeAdminArea(code) ?: return@LaunchedEffect
        val extent = viewModel.findAdminAreaExtent(area.departmentCodes) ?: return@LaunchedEffect
        appliedInitialAdminArea = code
        searchBoundaryOverlay.items.clear()
        setCurrentAdminAreaSearch(
            area,
            SearchAreaBounds(
                latNorth = extent.latNorth,
                lonEast = extent.lonEast,
                latSouth = extent.latSouth,
                lonWest = extent.lonWest
            )
        )
        releaseLocationFollowForSearch()
        frameMapForSearch(
            latNorth = extent.latNorth,
            lonEast = extent.lonEast,
            latSouth = extent.latSouth,
            lonWest = extent.lonWest
        )
    }

    DisposableEffect(adminArea) {
        onDispose {
            if (!adminArea.isNullOrBlank()) {
                viewModel.clearAdminAreaFilter()
                viewModel.clearAdminAreaOutline()
            }
        }
    }

    val txtMapTitle = stringResource(R.string.appstrings_map_title)
    val txtTripMapTitle = stringResource(R.string.trips_map_header)
    val txtSearchCityOrId = stringResource(R.string.appstrings_search_city_or_id)
    val txtLocationNotFound = stringResource(R.string.appstrings_location_not_found)
    val txtNetworkErrorSearch = stringResource(R.string.appstrings_network_error_search)
    val txtSearchDataUnavailable = stringResource(R.string.appstrings_search_data_unavailable)
    val txtDeleteTraces = stringResource(R.string.appstrings_delete_traces)
    val txtClosestSite = stringResource(R.string.appstrings_closest_site)
    val txtFilter = stringResource(R.string.appstrings_filter)
    val txtMapIgnLayer = stringResource(R.string.appstrings_map_ign_layer)
    val txtMapOsmLayer = stringResource(R.string.appstrings_map_osm_layer)
    val txtMapLight = stringResource(R.string.appstrings_map_light)
    val txtMapDark = stringResource(R.string.appstrings_map_dark)
    val txtMapSatellite = stringResource(R.string.appstrings_map_satellite)
    val txtMapTopo = stringResource(R.string.appstrings_map_topo)
    val txtMapOfflineLayer = stringResource(R.string.appstrings_map_offline_layer)

    val txtOperatorsTitle = stringResource(R.string.appstrings_operators_title)
    val txtTechnologiesTitle = stringResource(R.string.appstrings_technologies_title)
    val txtTechnologyOnlyTitle = stringResource(R.string.appstrings_map_technology_only_title)
    val technologyOnlyLabels = mapOf(
        MobileTechnologyOnly.NONE to stringResource(R.string.appstrings_map_technology_only_none),
        MobileTechnologyOnly.TWO_G to stringResource(R.string.appstrings_map_technology_only_2g),
        MobileTechnologyOnly.THREE_G to stringResource(R.string.appstrings_map_technology_only_3g),
        MobileTechnologyOnly.FOUR_G to stringResource(R.string.appstrings_map_technology_only_4g),
        MobileTechnologyOnly.FIVE_G to stringResource(R.string.appstrings_map_technology_only_5g)
    )
    val txtFrequenciesTitle = stringResource(R.string.appstrings_frequencies_title)
    val txtSiteDisplayTitle = stringResource(R.string.appstrings_site_display_title)
    val txtRadioTitle = stringResource(R.string.appstrings_radio_share_radio_title)
    val txtInService = stringResource(R.string.appstrings_sites_in_service_label)
    val txtOutOfService = stringResource(R.string.appstrings_sites_out_of_service_label)
    val txtHideUndergroundSites = stringResource(R.string.appstrings_hide_underground_sites_label)
    val txtOnlyZbSites = stringResource(R.string.appstrings_show_only_zb_sites_label)
    val txtProjectSites = stringResource(R.string.appstrings_sites_project_label)
    val txtRadioTv = stringResource(R.string.appstrings_radio_category_tv)
    val txtRadioBroadcast = stringResource(R.string.appstrings_radio_category_radio)
    val txtRadioPrivateMobile = stringResource(R.string.appstrings_radio_category_private_mobile)
    val txtRadioFh = stringResource(R.string.appstrings_radio_category_fh)
    val txtRadioOther = stringResource(R.string.appstrings_radio_category_other)
    val txtSignalQuestCoverage = stringResource(R.string.appstrings_signalquest_coverage_title)
    val txtNoActiveFilterValue = stringResource(R.string.appstrings_map_active_filters_none)
    val activeMapFilterSummary = buildCurrentActiveMapFilterSummary(
        prefs = prefs,
        resources = resources,
        canUseSignalQuestCoverage = canUseSignalQuestCoverage
    )

    val txtWarningTitle = stringResource(R.string.appstrings_warning_title)
    val txtLightColorWarning = stringResource(R.string.appstrings_light_color_warning)
    val txtDoNotShowAgain = stringResource(R.string.appstrings_do_not_show_again)
    val txtUnderstood = stringResource(R.string.appstrings_understood)

    var hideColorWarning by remember { mutableStateOf(prefs.getBoolean("hide_light_color_warning", false)) }
    var showColorWarningDialog by rememberSaveable { mutableStateOf(false) }
    var dontShowAgainChecked by rememberSaveable { mutableStateOf(false) }
    val lastTilesColorFilterMap = remember { arrayOfNulls<MapView>(1) }
    val lastTilesColorFilterInverted = remember { arrayOfNulls<Boolean>(1) }

    LaunchedEffect(Unit) {
        Configuration.getInstance().userAgentValue = context.packageName
    }

    DisposableEffect(lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        @Suppress("DEPRECATION")
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ORIENTATION)
        var lastAzimuthUiUpdateMs = 0L

        val sensorEventListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                var rawAzimuth = when {
                    event.sensor.type == Sensor.TYPE_ROTATION_VECTOR -> {
                        azimuthFromRotationVector(event.values, currentScreenRotation)
                    }
                    isLegacyOrientationSensor(event.sensor) -> {
                        correctLegacyAzimuthForDisplay(event.values[0], currentScreenRotation)
                    }
                    else -> return
                }

                rawAzimuth = (rawAzimuth + 360) % 360

                var delta = rawAzimuth - (continuousAzimuth[0] % 360f)
                if (delta < -180f) delta += 360f
                else if (delta > 180f) delta -= 360f

                val smoothedAzimuth = continuousAzimuth[0] + delta * 0.15f
                continuousAzimuth[0] = smoothedAzimuth
                // L'estime piétonne oriente chaque pas sur ce cap : on lui donne la valeur lissée
                // complète, sans passer par l'état d'interface qui, lui, est bridé en cadence.
                smoothDeadReckoning.setHeading(smoothedAzimuth)

                val now = System.currentTimeMillis()
                if (abs(smoothedAzimuth - azimuthState.floatValue) > 0.75f &&
                    now - lastAzimuthUiUpdateMs >= MAP_COMPASS_UPDATE_INTERVAL_MS
                ) {
                    lastAzimuthUiUpdateMs = now
                    azimuthState.floatValue = smoothedAzimuth
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        fun persistLastMapPosition() {
            // En mode trajet (consultation, édition ou suivi), la caméra suit la tournée et ne
            // doit pas écraser la dernière position libre de l'onglet Carte.
            if (!plannedTripId.isNullOrBlank()) return
            val targetPrefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
            if (latestIsMapLibreShown) {
                val osmZoom = map3dZoom + mapLibreZoomOffset
                targetPrefs.edit()
                    .putFloat("last_map_lat", map3dLat.toFloat())
                    .putFloat("last_map_lon", map3dLon.toFloat())
                    .putFloat("last_map_zoom", osmZoom.toFloat())
                    .putFloat(PREF_LAST_MAP_ORIENTATION, normalizeMapOrientation(-map3dBearing))
                    .apply()
            } else {
                mapViewRef?.let { map ->
                    targetPrefs.edit()
                        .putFloat("last_map_lat", map.mapCenter.latitude.toFloat())
                        .putFloat("last_map_lon", map.mapCenter.longitude.toFloat())
                        .putFloat("last_map_zoom", map.zoomLevelDouble.toFloat())
                        .putFloat(PREF_LAST_MAP_ORIENTATION, map.mapOrientation)
                        .apply()
                }
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (!latestIsMapLibreShown) {
                        mapViewRef?.onResume()
                    }
                    locationOverlayRef?.enableMyLocation()
                    if (rotationSensor != null) {
                        sensorManager?.registerListener(sensorEventListener, rotationSensor, PowerProfile.compassSensorDelay)
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    persistLastMapPosition()

                    mapViewRef?.onPause()
                    locationOverlayRef?.disableMyLocation()
                    sensorManager?.unregisterListener(sensorEventListener)
                    // Sans relevé pendant la mise en veille, l'ancre du lissage devient périmée :
                    // on repart d'une page blanche plutôt que de faire glisser le repère au retour.
                    smoothEngine.reset()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            persistLastMapPosition()
            smoothEngine.reset()
            restoreOperatorSearchSelection()
            viewModel.resetCityLock()
            lifecycleOwner.lifecycle.removeObserver(observer)
            searchJob?.cancel()
            searchJob = null
            sensorManager?.unregisterListener(sensorEventListener)
            mapViewUsable.set(false)
            locationOverlayRef?.disableMyLocation()
            mapViewRef?.onPause()
            mapViewRef?.onDetach()
            locationOverlayRef = null
            mapViewRef = null
        }
    }

    // Accéléromètre : uniquement pour compter les pas quand le GPS décroche (estime piétonne).
    // Capteur à faible consommation, mais on ne l'allume que si le lissage est réellement actif.
    DisposableEffect(lifecycleOwner, smoothLocationEnabled) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = if (smoothLocationEnabled) {
            sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        } else {
            null
        }

        if (sensorManager == null || accelerometer == null) {
            smoothDeadReckoning.reset()
            return@DisposableEffect onDispose { }
        }

        val stepListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Horloge volontairement identique à celle des relevés GPS : les pas et les points
                // sont comparés entre eux, la base de temps des capteurs ne l'est pas partout.
                smoothDeadReckoning.onAccelerometerSample(
                    SystemClock.elapsedRealtime(),
                    event.values[0],
                    event.values[1],
                    event.values[2]
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME ->
                    sensorManager.registerListener(stepListener, accelerometer, SensorManager.SENSOR_DELAY_UI)
                Lifecycle.Event.ON_PAUSE -> {
                    sensorManager.unregisterListener(stepListener)
                    smoothDeadReckoning.reset()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager.unregisterListener(stepListener)
            smoothDeadReckoning.reset()
        }
    }

    // ✅ 1. On déclare la liste filtrée comme une variable d'état
    var filteredAntennas by remember { mutableStateOf<List<LocalisationEntity>>(emptyList()) }
    var filteredAdminAreaAntennas by remember { mutableStateOf<List<LocalisationEntity>>(emptyList()) }
    // Les paliers de clustering (AnfrRepository.clusterBucketForZoom) ne changent qu'à 6.5, 8.0, 9.5, 10.5, 11.5, 12.5, 14.0.
    // On n'invalide donc le re-clustering que lorsqu'un palier réel change (plus le réglage de force).
    val effectiveZoomFilterKey = if (!isTimeSliderVisible) {
        -1
    } else if (keepAzimuthsWhenZoomedOut) {
        -2
    } else {
        val aggregationZoom = MapClusterStrengthProfile.aggregationZoom(
            mapZoom = currentZoom,
            strength = clusterStrength
        )
        when {
            aggregationZoom < 6.5 -> 0
            aggregationZoom < 8.0 -> 1
            aggregationZoom < 9.5 -> 2
            aggregationZoom < 10.5 -> 3
            aggregationZoom < 11.5 -> 4
            aggregationZoom < 12.5 -> 5
            aggregationZoom < 14.0 -> 6
            else -> 7
        }
    }

    // Cache des résultats de filtres d'affichage (indépendant du slider temporel) :
    // déplacer le curseur ne réexécute plus les filtres sur des dizaines de milliers de sites.
    var displayFilteredCache by remember {
        mutableStateOf<Triple<List<LocalisationEntity>, List<LocalisationEntity>, Boolean>>(
            Triple(emptyList(), emptyList(), false)
        )
    }

    LaunchedEffect(
        antennas, AppConfig.selectedOperatorKeys.value,
        AppConfig.showTechnoFH.value, AppConfig.showTechno2G.value, AppConfig.showTechno3G.value, AppConfig.showTechno4G.value, AppConfig.showTechno5G.value,
        AppConfig.mobileTechnologyOnly.value,
        AppConfig.f2G_900.value, AppConfig.f2G_1800.value, AppConfig.f3G_900.value, AppConfig.f3G_1900.value, AppConfig.f3G_2100.value,
        AppConfig.f4G_600.value, AppConfig.f4G_700.value, AppConfig.f4G_800.value, AppConfig.f4G_900.value, AppConfig.f4G_1800.value, AppConfig.f4G_2100.value, AppConfig.f4G_2300.value, AppConfig.f4G_2600.value, AppConfig.f4G_3500.value,
        AppConfig.f5G_600.value, AppConfig.f5G_700.value, AppConfig.f5G_850.value, AppConfig.f5G_1400.value, AppConfig.f5G_1900.value, AppConfig.f5G_2000.value, AppConfig.f5G_2100.value, AppConfig.f5G_2600.value, AppConfig.f5G_3500.value, AppConfig.f5G_3800.value, AppConfig.f5G_4200.value, AppConfig.f5G_26000.value,
        AppConfig.showSitesInService.value, AppConfig.showSitesOutOfService.value, AppConfig.hideUndergroundSites.value, AppConfig.showOnlyZbSites.value,
        AppConfig.showProjectSites.value, sitesHs, currentCityPolygons, adminAreaStatsAntennas, hiddenSites
    ) {
        val computedBase = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val selectedOperators = AppConfig.selectedOperatorKeys.value
            val showSitesInService = AppConfig.showSitesInService.value
            val showSitesOutOfService = AppConfig.showSitesOutOfService.value
            val hideUndergroundSites = AppConfig.hideUndergroundSites.value
            val showOnlyZbSites = AppConfig.showOnlyZbSites.value
            val showProjectSites = AppConfig.showProjectSites.value
            val frequencyFilter = FrequencyFilterSelection.fromMapConfig()
            val hsOperatorMap = buildHsOperatorMap(sitesHs)

            fun applyDisplayFilters(source: List<LocalisationEntity>) = source.filter { antenna ->
                // ✅ 1. ON VÉRIFIE LES OPÉRATEURS TOUT DE SUITE
                // 🚨 2. LA CORRECTION : Si c'est un cluster, on vérifie au moins l'opérateur !
                if (antenna.idAnfr.startsWith("CLUSTER_")) {
                    if (!showSitesInService && !showSitesOutOfService && !showProjectSites) {
                        return@filter false
                    }
                    val visibleOperators = visibleOperatorKeysForCluster(
                        antenna = antenna,
                        selectedOperatorKeys = selectedOperators
                    )
                    return@filter visibleOperators.isNotEmpty() &&
                        (!showOnlyZbSites || antenna.isZb == 1)
                }

                // --- 3. POUR LES VRAIES ANTENNES, ON CONTINUE AVEC LE RESTE DES FILTRES ---
                val isInCityBounds = currentCityPolygons.isNullOrEmpty() || currentCityPolygons!!.any { poly -> isPointInPolygon(antenna.latitude, antenna.longitude, poly) }

                isInCityBounds && !HiddenSitesStore.isHidden(context, antenna) && passesSiteDisplayFilters(
                    antenna = antenna,
                    hsOperatorMap = hsOperatorMap,
                    selectedOperatorKeys = selectedOperators,
                    showSitesInService = showSitesInService,
                    showSitesOutOfService = showSitesOutOfService,
                    showProjectSites = showProjectSites,
                    hideUndergroundSites = hideUndergroundSites,
                    showOnlyZbSites = showOnlyZbSites,
                    frequencyFilter = frequencyFilter
                )
            }

            val base = applyDisplayFilters(antennas)
            // Les compteurs d'une zone administrative portent sur toute la zone, pas sur ce qui est
            // à l'écran : mêmes filtres d'affichage, autre source.
            val areaStats = applyDisplayFilters(adminAreaStatsAntennas)
            val hasAnyDateInSource = antennas.any {
                !it.idAnfr.startsWith("CLUSTER_") && parseServiceDateInt(it.dateService) != null
            }
            Triple(base, areaStats, hasAnyDateInSource)
        }
        displayFilteredCache = computedBase
        filteredAdminAreaAntennas = computedBase.second
    }

    // ✅ 2. LaunchedEffect dédié au slider temporel + re-clustering en arrière-plan
    LaunchedEffect(
        displayFilteredCache,
        isTimeSliderVisible, timeSliderThreshold, bandServiceDatesVersion,
        effectiveZoomFilterKey, clusterStrength, fhLinkedSiteIds,
        AppConfig.showTechnoFH.value, AppConfig.showTechno2G.value, AppConfig.showTechno3G.value, AppConfig.showTechno4G.value, AppConfig.showTechno5G.value,
        AppConfig.mobileTechnologyOnly.value,
        AppConfig.f2G_900.value, AppConfig.f2G_1800.value, AppConfig.f3G_900.value, AppConfig.f3G_1900.value, AppConfig.f3G_2100.value,
        AppConfig.f4G_600.value, AppConfig.f4G_700.value, AppConfig.f4G_800.value, AppConfig.f4G_900.value, AppConfig.f4G_1800.value, AppConfig.f4G_2100.value, AppConfig.f4G_2300.value, AppConfig.f4G_2600.value, AppConfig.f4G_3500.value,
        AppConfig.f5G_600.value, AppConfig.f5G_700.value, AppConfig.f5G_850.value, AppConfig.f5G_1400.value, AppConfig.f5G_1900.value, AppConfig.f5G_2000.value, AppConfig.f5G_2100.value, AppConfig.f5G_2600.value, AppConfig.f5G_3500.value, AppConfig.f5G_3800.value, AppConfig.f5G_4200.value, AppConfig.f5G_26000.value
    ) {
        val (base, _, hasAnyDateInSource) = displayFilteredCache
        if (!isTimeSliderVisible) {
            filteredAntennas = base
            return@LaunchedEffect
        }
        val computed = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val frequencyFilter = FrequencyFilterSelection.fromMapConfig()
            val threshold = timeSliderThreshold
            if (threshold != null && !frequencyFilter.isFullyEnabled) {
                val baseIds = base.mapNotNull { it.idAnfr.takeUnless { id -> id.startsWith("CLUSTER_") } }
                if (baseIds.isNotEmpty()) {
                    viewModel.ensureBandServiceDatesLoaded(baseIds)
                }
            }
            val counts = HashMap<String, Int>()
            var undated = 0
            var datedTotal = 0
            val visible = ArrayList<LocalisationEntity>(base.size)
            base.forEach { antenna ->
                if (antenna.idAnfr.startsWith("CLUSTER_")) {
                    visible.add(antenna)
                    return@forEach
                }
                val serviceInt = earliestServiceDateForFilterPacked(
                    antenna = antenna,
                    frequencyFilter = frequencyFilter,
                    packedBandDates = viewModel.bandServiceDatesFor(antenna.idAnfr)
                )
                if (serviceInt == null) {
                    undated++
                    if (threshold == null) visible.add(antenna)
                    return@forEach
                }
                datedTotal++
                if (threshold == null || serviceInt <= threshold) {
                    visible.add(antenna)
                    OperatorColors.keyFor(antenna.operateur)?.let { key ->
                        counts[key] = (counts[key] ?: 0) + 1
                    }
                }
            }
            // Aucune date exploitable dans la zone (typiquement la base live qui ne renvoie pas
            // les dates) : on n'efface pas la carte, le slider reste sans effet ici.
            val finalVisible = if (!hasAnyDateInSource && datedTotal == 0) base else visible
            val effectiveZoom = if (isMapLibreShown) currentZoom else (mapViewRef?.zoomLevelDouble ?: currentZoom)
            val (fhLinkedAntennas, clusterableAntennas) = if (fhLinkedSiteIds.isNotEmpty()) {
                finalVisible.partition { it.idAnfr in fhLinkedSiteIds }
            } else {
                emptyList<LocalisationEntity>() to finalVisible
            }
            val displayAntennas = if (effectiveZoom < 14.0 && !keepAzimuthsWhenZoomedOut && clusterableAntennas.size > 200) {
                val aggregationZoom = MapClusterStrengthProfile.aggregationZoom(
                    mapZoom = effectiveZoom,
                    strength = clusterStrength
                )
                val clusters = viewModel.clusterDetailedAntennas(clusterableAntennas, aggregationZoom)
                val clusterIsZb = if (AppConfig.showOnlyZbSites.value) 1 else 0
                clusters.map { cluster ->
                    LocalisationEntity(
                        idAnfr = "CLUSTER_${cluster.count}",
                        operateur = OperatorColors.keysFor(cluster.operators).joinToString(", "),
                        latitude = cluster.centerLat,
                        longitude = cluster.centerLon,
                        azimuts = null, codeInsee = null, azimutsFh = null,
                        techMask = 0,
                        bandMask = 0,
                        isZb = clusterIsZb,
                        hasActive = 1
                    )
                } + fhLinkedAntennas
            } else {
                finalVisible
            }
            displayAntennas to TimeSliderStats(counts, undated)
        }
        filteredAntennas = computed.first
        timeSliderStats = computed.second
    }

    fun createDistanceLabel(text: String): BitmapDrawable {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 34f
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val width = (paint.measureText(text) + 40).toInt()
        val bitmap = Bitmap.createBitmap(width, 70, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rectPaint = Paint().apply { color = android.graphics.Color.parseColor("#3B5998"); style = Paint.Style.FILL }
        canvas.drawRoundRect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat(), 20f, 20f, rectPaint)
        canvas.drawText(text, bitmap.width / 2f, bitmap.height / 2f - (paint.ascent() + paint.descent()) / 2f, paint)
        return BitmapDrawable(context.resources, bitmap)
    }

    // Pastille bleue cerclée de blanc pour matérialiser un sommet posé par l'utilisateur.
    // highlight = true : sommet de départ d'une chaîne fermable, dessiné en « cible » creuse et
    // agrandie pour inviter à cliquer dessus afin de fermer la boucle.
    // Le bitmap est plus grand que le disque visible (marge transparente) : la zone tactile — donc
    // le clic sur le sommet — reste généreuse alors que le point affiché reste petit.
    fun createMeasurePointIcon(highlight: Boolean = false): BitmapDrawable {
        val density = context.resources.displayMetrics.density
        val visibleDiameter = (if (highlight) 24f else 15f) * density
        val touchDiameter = (if (highlight) 44f else 34f) * density
        val sizePx = touchDiameter.toInt().coerceAtLeast(24)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val center = sizePx / 2f
        val ringWidth = visibleDiameter / 6f
        val radius = visibleDiameter / 2f - ringWidth
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#3B5998")
            style = Paint.Style.FILL
        }
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = ringWidth
        }
        canvas.drawCircle(center, center, radius, fillPaint)
        if (highlight) {
            // Trou blanc central -> aspect anneau/cible qui distingue le point de départ.
            val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawCircle(center, center, radius * 0.42f, holePaint)
        }
        canvas.drawCircle(center, center, radius, ringPaint)
        return BitmapDrawable(context.resources, bitmap)
    }

    fun refreshMeasureLayers(map: MapView) {
        measureOverlay.items.clear()
        val myLoc = myCurrentLoc ?: locationOverlayRef?.myLocation
        val measurePointIcon = createMeasurePointIcon(highlight = false)
        val measureLoopAnchorIcon = createMeasurePointIcon(highlight = true)

        // route = itinéraire calculé pour ce trait (mode « par la route / par les chemins ») ; null
        // ⇒ trait direct, à vol d'oiseau, et distance à vol d'oiseau.
        fun addMeasureSegment(
            startPoint: GeoPoint,
            endPoint: GeoPoint,
            route: MeasureRoute.Ready?,
            onRemove: () -> Unit
        ) {
            // Le moteur d'itinéraire part du point du réseau le plus proche, pas du point posé : on
            // raccorde les extrémités réelles pour que le trait touche bien les deux pastilles.
            val path = if (route != null) {
                buildList {
                    add(startPoint)
                    addAll(route.points)
                    add(endPoint)
                }
            } else {
                listOf(startPoint, endPoint)
            }
            // Un itinéraire long compte des dizaines de milliers de points, et un chemin aussi
            // complexe finit par être rogné au dessin (le rendu matériel abandonne au-delà d'une
            // certaine taille) : c'est le trait qui manque par endroits. On le découpe donc en
            // tronçons qui se partagent leur point de jonction — raccord invisible, les bouts étant
            // ronds — pour que chaque chemin dessiné reste simple.
            measurePathChunks(path).forEach { chunk ->
                val line = Polyline(map).apply {
                    setPoints(chunk)
                    outlinePaint.color = android.graphics.Color.parseColor("#3B5998")
                    outlinePaint.strokeWidth = 10f
                    // Un itinéraire enchaîne des centaines de courts segments, et osmdroid ne touche
                    // ni aux jointures ni aux bouts de son Paint : restent les valeurs par défaut,
                    // jointure en pointe et bout coupé net. Passé la limite d'onglet, une pointe est
                    // rabattue en biseau — d'où ces angles coupés et ces creux dans les virages
                    // serrés. En rond, les segments se raccordent sans manque et la courbe est lisse.
                    outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                    outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                }
                line.setOnClickListener { _, _, _ ->
                    onRemove()
                    refreshMeasureLayers(map)
                    true
                }
                measureOverlay.add(line)
            }

            val labelMarker = Marker(map).apply {
                position = measureLabelPosition(path)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = createDistanceLabel(
                    formatMeasureDistance(route?.distanceMeters ?: startPoint.distanceToAsDouble(endPoint))
                )
                infoWindow = null
            }
            labelMarker.setOnMarkerClickListener { _, _ ->
                onRemove()
                refreshMeasureLayers(map)
                true
            }
            measureOverlay.add(labelMarker)
        }

        // Pastille cliquable matérialisant un sommet. highlight = point de départ d'une chaîne
        // fermable (affiché en cible). onTap gère le clic (fermeture de boucle ou suppression).
        fun addMeasurePointMarker(point: GeoPoint, highlight: Boolean, onTap: () -> Unit) {
            val marker = Marker(map).apply {
                position = point
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = if (highlight) measureLoopAnchorIcon else measurePointIcon
                infoWindow = null
            }
            marker.setOnMarkerClickListener { _, _ ->
                onTap()
                refreshMeasureLayers(map)
                true
            }
            measureOverlay.add(marker)
        }

        fun resolveVertex(vertex: MeasureVertex): GeoPoint? = when (vertex) {
            is MeasureVertex.Fixed -> vertex.point
            MeasureVertex.CurrentLocation -> myLoc
        }

        // 1) et 2) Un trait + une étiquette de distance par segment de la chaîne, trait de fermeture
        //    de la boucle compris (toIndex = -1). Le trait épouse le réseau routier dès que son
        //    itinéraire est arrivé, sinon il reste direct.
        val routeProfile = measureRouteProfile()
        // Lus ici et non capturés à la composition : cette fonction est appelée depuis des lambdas
        // mémorisées, où une valeur figée resterait celle du premier passage.
        val routeOptimization = AppConfig.routeOptimization()
        measureSegments(
            vertices = measuredVertices,
            linkedToPrev = measuredLinkedToPrev,
            loopClosed = measuredLoopClosed,
            myLocation = myLoc
        ).forEach { segment ->
            val route = measureRouteAlignedOnSegment(
                segment,
                routeProfile
                    ?.let { profile -> measureRoutes[measureRouteCacheKey(segment, profile, routeOptimization)] }
                    ?.let { it as? MeasureRoute.Ready }
            )
            addMeasureSegment(segment.start, segment.end, route) {
                if (segment.toIndex >= 0) deleteMeasureSegment(segment.toIndex) else measuredLoopClosed = false
            }
        }

        // 3) Pastilles des sommets, ajoutées EN DERNIER pour être AU-DESSUS des traits : un tap sur un
        //    point atteint ainsi la pastille et non le trait qui passe dessous. Le tout premier point
        //    est compris (y compris « ma position »), ce qui montre que le tap a été pris en compte.
        //    Cliquer le point de départ ferme (ou rouvre) la boucle ; sinon un tap supprime le point.
        measuredVertices.forEachIndexed { index, vertex ->
            val point = resolveVertex(vertex) ?: return@forEachIndexed
            val isLoopAnchor = index == 0 && !measuredLoopClosed && isMeasureLoopClosable()
            addMeasurePointMarker(point, highlight = isLoopAnchor) {
                if (index == 0 && (measuredLoopClosed || isMeasureLoopClosable())) {
                    toggleMeasureLoop()
                } else {
                    removeMeasureVertex(index, reconnect = AppConfig.measureReconnectOnDelete.value)
                    pruneOrphanMeasureVertices()
                }
            }
        }

        measuredSites.values.forEach { antenna ->
            if (myLoc == null) return@forEach
            val antLoc = GeoPoint(antenna.latitude, antenna.longitude)
            val siteSeg = MeasureSegment(
                startVertex = MeasureVertex.CurrentLocation,
                endVertex = MeasureVertex.Fixed(antLoc),
                start = myLoc,
                end = antLoc,
                toIndex = -2
            )
            val siteRoute = routeProfile?.let { profile ->
                measureRoutes[measureRouteCacheKey(siteSeg, profile, routeOptimization)]
                    ?.let { it as? MeasureRoute.Ready }
                    ?.let { ready -> measureRouteAlignedOnSegment(siteSeg, ready) }
            }
            val sitePath = if (siteRoute != null && siteRoute.points.size >= 2) {
                buildList {
                    add(myLoc)
                    addAll(siteRoute.points)
                    add(antLoc)
                }
            } else {
                listOf(myLoc, antLoc)
            }

            measurePathChunks(sitePath).forEach { chunk ->
                val line = Polyline(map).apply {
                    setPoints(chunk)
                    outlinePaint.color = android.graphics.Color.parseColor("#3B5998")
                    outlinePaint.strokeWidth = 10f
                    // Même finition que les traits de la chaîne, pour que les deux se ressemblent.
                    outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                    outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                }
                line.setOnClickListener { _, _, _ ->
                    measuredSites.remove(antenna.idAnfr)
                    refreshMeasureLayers(map)
                    true
                }
                measureOverlay.add(line)
            }

            val dist = siteRoute?.distanceMeters ?: myLoc.distanceToAsDouble(antLoc)

            // ✅ LECTURE DES PARAMÈTRES (0 = km, 1 = miles)
            val isMi = AppConfig.distanceUnit.intValue == 1

            // ✅ CONVERSION SELON LE CHOIX
            val distStr = if (isMi) {
                val distMiles = dist / 1609.34f
                if (distMiles < 0.1f) {
                    // Pour les très courtes distances en miles, on affiche en pieds (ft)
                    "${(dist * 3.28084f).toInt()} ft"
                } else {
                    String.format(java.util.Locale.US, "%.2f mi", distMiles)
                }
            } else {
                // Système métrique classique (m / km)
                if (dist >= 1000) String.format("%.3f km", dist / 1000) else "${dist.toInt()} m"
            }

            val labelMarker = Marker(map).apply {
                position = GeoPoint((myLoc.latitude + antLoc.latitude) / 2, (myLoc.longitude + antLoc.longitude) / 2)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = createDistanceLabel(distStr)
                infoWindow = null
            }
            labelMarker.setOnMarkerClickListener { _, _ ->
                measuredSites.remove(antenna.idAnfr)
                refreshMeasureLayers(map)
                true
            }
            measureOverlay.add(labelMarker)
        }
        map.invalidate()
    }

    val measureTapOverlay = remember {
        MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                // Le planificateur passe avant la mesure : les deux posent des points, mais on
                // n'entre pas dans l'un en laissant l'autre actif.
                // En suivi, toucher la carte ne pose plus rien : la tournée est arrêtée, on la
                // parcourt.
                if (plannerPlan != null && tripMode == TRIP_MODE_EDIT) {
                    val map = mapViewRef ?: return true
                    addTripStep(p.latitude, p.longitude, "", TripStep.KIND_MANUAL)
                    refreshTripLayers(map)
                    return true
                }
                if (!isMeasuringMode) return false
                val map = mapViewRef ?: return true

                // Si le tap tombe sur (ou tout près de) la position de l'utilisateur, on ajoute un
                // sommet « ma position » qui se recalcule en direct ; sinon un point fixe sur la carte.
                val myLoc = myCurrentLoc ?: locationOverlayRef?.myLocation
                val tappedOnMyLocation = myLoc != null && run {
                    val projection = map.projection
                    val tapPixel = projection.toPixels(p, null)
                    val locationPixel = projection.toPixels(myLoc, null)
                    val dx = (tapPixel.x - locationPixel.x).toDouble()
                    val dy = (tapPixel.y - locationPixel.y).toDouble()
                    val thresholdPx = 28f * context.resources.displayMetrics.density
                    dx * dx + dy * dy <= thresholdPx * thresholdPx
                }

                if (tappedOnMyLocation) {
                    addMeasureVertex(MeasureVertex.CurrentLocation)
                } else {
                    addMeasureVertex(MeasureVertex.Fixed(GeoPoint(p.latitude, p.longitude)))
                }
                refreshMeasureLayers(map)
                return true
            }

            override fun longPressHelper(p: GeoPoint): Boolean = false
        })
    }

    // ✅ AJOUT DU PARAMÈTRE sitesHsList
    fun openSupportDetailFromMap(map: MapView?, antenna: LocalisationEntity) {
        val supportId = antenna.idAnfr.takeIf { it.isNotBlank() }
        if (supportId == null) {
            AppLogger.w("GeoTowerMap", "Cannot open support detail for blank idAnfr")
            return
        }

        prefs.edit()
            .putFloat("clicked_lat", antenna.latitude.toFloat())
            .putFloat("clicked_lon", antenna.longitude.toFloat())
            .apply()

        val targetPoint = GeoPoint(antenna.latitude, antenna.longitude)
        lastStableMapCenter = targetPoint

        val runOnUi: (() -> Unit) -> Unit = { action ->
            if (map != null) map.post(action) else action()
        }

        if (isComparatorSelectionMode) {
            runOnUi {
                navController.previousBackStackEntry?.savedStateHandle?.set("comparator_picked_slot", compareSlot)
                navController.previousBackStackEntry?.savedStateHandle?.set("comparator_picked_site_id", supportId)
                navController.popBackStack()
            }
            return
        }

        // On n'impose pas d'opérateur ciblé depuis un clic carte : les opérateurs filtrés sont déjà
        // résolus via applyMapFilters (comme dans la navigation standard avec operator=).
        if (onSupportClick?.invoke(supportId, null, antenna.latitude, antenna.longitude) == true) {
            if (isMapLibreShown) {
                map3dLat = targetPoint.latitude
                map3dLon = targetPoint.longitude
                map3dPanTrigger++
            }
            map?.post {
                map.controller.animateTo(targetPoint, map.zoomLevelDouble, 400L)
            }
            return
        }

        runOnUi {
            try {
                val isIdSearch = submittedSearchQuery?.let { q -> q.startsWith("#") || (q.isNotBlank() && q.all { it.isDigit() }) } == true
                val fromMapParam = if (isIdSearch) "false" else "true"
                val photoDraftParam = pendingSharedPhotoDraftId
                    ?.let { "&photoDraftId=${Uri.encode(it)}" }
                    .orEmpty()
                navController.navigate("support_detail/${Uri.encode(supportId)}?operator=&fromMap=$fromMapParam$photoDraftParam") {
                    launchSingleTop = true
                }
            } catch (e: Exception) {
                AppLogger.w("GeoTowerMap", "Map marker navigation failed for idAnfr=${antenna.idAnfr}", e)
            }
        }
    }

    // Décide, au clic sur un marqueur, s'il faut ouvrir directement le support ou
    // demander lequel regarder quand plusieurs supports physiques distincts partagent
    // exactement les mêmes coordonnées (erreurs de saisie ANFR).
    fun handleSupportTapFromMap(map: MapView?, siteAntennas: List<LocalisationEntity>) {
        val distinct = siteAntennas.distinctBy { it.idAnfr }
        val firstAntenna = distinct.firstOrNull() ?: return
        // Un seul id_anfr => aucune ambiguïté possible, on évite toute requête.
        if (distinct.size == 1) {
            openSupportDetailFromMap(map, firstAntenna)
            return
        }
        scope.launch {
            val choices = try {
                viewModel.resolveSupportChoices(distinct)
            } catch (e: Exception) {
                AppLogger.w("GeoTowerMap", "Support choice resolution failed", e)
                emptyList()
            }
            // <=1 support physique => plusieurs opérateurs sur le même support : ouverture directe.
            if (choices.size <= 1) {
                openSupportDetailFromMap(map, firstAntenna)
            } else {
                supportChoices = choices
            }
        }
    }

    fun openRadioSupportDetailFromMap(map: MapView?, marker: RadioMapMarker) {
        if (marker.supportId.isBlank()) {
            AppLogger.w("GeoTowerMap", "Cannot open radio support detail for marker=${marker.id}")
            return
        }
        if (isSharedPhotoSelectionMode) {
            Toast.makeText(context, R.string.shared_photo_support_no_operator, Toast.LENGTH_SHORT).show()
            return
        }
        val targetPoint = GeoPoint(marker.latitude, marker.longitude)
        lastStableMapCenter = targetPoint
        val handled = handleRadioSupportNavigation(
            map = map,
            marker = marker,
            prefs = prefs,
            plannedTripId = plannedTripId,
            isMapLibreShown = isMapLibreShown,
            submittedSearchQuery = submittedSearchQuery,
            pendingSharedPhotoDraftId = null,
            navController = navController,
            onSupportClick = onSupportClick
        )
        if (handled && isMapLibreShown) {
            map3dLat = targetPoint.latitude
            map3dLon = targetPoint.longitude
            map3dPanTrigger++
        }
    }

    fun updateRadioMarkers(map: MapView, markers: List<RadioMapMarker>, invalidateAfter: Boolean = true) {
        updateRadioMarkersOverlay(
            context = context,
            map = map,
            radioOverlay = radioOverlay,
            markers = markers,
            filteredAntennas = filteredAntennas,
            satelliteMarkerContrast = satelliteMarkerContrast,
            invalidateAfter = invalidateAfter,
            onLongClickMembers = { members ->
                if (plannerPlan == null && !isMeasuringMode) {
                    hideSiteChoices = HiddenSitesStore.recordsForRadio(context, members)
                }
            },
            onMarkerClick = { item, mapView ->
                if (plannerPlan != null && tripMode == TRIP_MODE_EDIT) {
                    addTripStep(
                        latitude = item.latitude,
                        longitude = item.longitude,
                        label = item.title(context),
                        kind = TripStep.KIND_SITE
                    )
                    refreshTripLayers(map)
                } else if (isMeasuringMode) {
                    addMeasureVertex(MeasureVertex.Fixed(GeoPoint(item.latitude, item.longitude)))
                    refreshMeasureLayers(map)
                } else if (item.isCluster) {
                    val targetPoint = GeoPoint(item.latitude, item.longitude)
                    mapView.post {
                        mapView.controller.stopAnimation(false)
                        mapView.controller.setZoom(mapView.zoomLevelDouble + 1.5)
                        mapView.controller.setCenter(targetPoint)
                    }
                } else {
                    openRadioSupportDetailFromMap(map, item)
                }
            }
        )
    }

    val zoomedOutAzimuthsOverlay = remember {
        ZoomedOutAzimuthsCanvasOverlay(
            density = context.resources.displayMetrics.density,
            onSiteTap = { siteAntennas ->
                val map = mapViewRef ?: return@ZoomedOutAzimuthsCanvasOverlay
                if (plannerPlan == null && !isMeasuringMode) {
                    handleSupportTapFromMap(map, siteAntennas)
                }
            }
        )
    }

    suspend fun updateMarkers(map: MapView, antennasList: List<LocalisationEntity>, sitesHsList: List<SiteHsEntity> = emptyList()) {
        val currentZoomForLod = map.zoomLevelDouble
        val selectedOperators = AppConfig.selectedOperatorKeys.value
        val showSitesInService = AppConfig.showSitesInService.value
        val showSitesOutOfService = AppConfig.showSitesOutOfService.value
        val showProjectSites = AppConfig.showProjectSites.value
        val frequencyFilter = FrequencyFilterSelection.fromMapConfig()
        val isLikelyZoomedOutAzimuthLod = currentZoomForLod < 14.0 &&
            AppConfig.showAzimuths.value &&
            AppConfig.keepAzimuthsWhenZoomedOut.value &&
            antennasList.size > ZoomedOutAzimuthLod.FULL_MARKER_THRESHOLD
        val shouldFilterAzimuthsByFrequency =
            !isLikelyZoomedOutAzimuthLod &&
            !frequencyFilter.isFullyEnabled && (AppConfig.showAzimuths.value || AppConfig.showAzimuthsCone.value)
        val missingAzimuthIds = if (!isLikelyZoomedOutAzimuthLod && (AppConfig.showAzimuths.value || AppConfig.showAzimuthsCone.value)) {
            antennasList.asSequence()
                .filterNot { it.idAnfr.startsWith("CLUSTER_") }
                .filter { it.azimuts.isNullOrBlank() }
                .map { it.idAnfr }
                .distinct()
                .take(MAP_AZIMUTH_DETAIL_LIMIT)
                .toList()
        } else emptyList()

        val azimuthTechniquesById = if (shouldFilterAzimuthsByFrequency || missingAzimuthIds.isNotEmpty()) {
            val detailIds = if (shouldFilterAzimuthsByFrequency) {
                antennasList.asSequence()
                    .filterNot { it.idAnfr.startsWith("CLUSTER_") }
                    .filter { !it.azimuts.isNullOrBlank() }
                    .map { it.idAnfr }
                    .distinct()
                    .take(MAP_AZIMUTH_DETAIL_LIMIT)
                    .toList()
            } else emptyList()
            viewModel.getMapAzimuthTechniqueDetails((detailIds + missingAzimuthIds).distinct().take(MAP_AZIMUTH_DETAIL_LIMIT))
        } else {
            emptyMap()
        }
        fun ensureMapNotDisposed() {
            if (!mapViewUsable.get()) {
                throw java.util.concurrent.CancellationException("MapView disposed during marker refresh")
            }
        }

        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            currentCoroutineContext().ensureActive()
            ensureMapNotDisposed()

            if (antennasList.isEmpty()) {
                currentCoroutineContext().ensureActive()
                ensureMapNotDisposed()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    if (!mapViewUsable.get() || mapViewRef !== map) return@withContext
                    macroOverlay.items.clear()
                    fhUnclusteredOverlay.items.clear()
                    markersOverlay.items.clear()
                    markersOverlay.invalidate()
                    zoomedOutAzimuthsOverlay.clear()
                    map.invalidate()
                }
                return@withContext
            }

            // Table de correspondance ANFR -> operateurs declares HS (sert au filtre de visibilité).
            val hsOperatorMap = buildHsOperatorMap(sitesHsList)
            // Propagation « zone blanche » : uniquement pour la COULEUR du marqueur (pas le filtre).
            // On ajoute les opérateurs ZB déduits HS parce qu'un voisin du même site est déclaré HS.
            val zbPotentialHs = fr.geotower.utils.zbPotentialOutages(antennasList, sitesHsList)
            val hsColorOperatorMap = if (zbPotentialHs.isEmpty()) {
                hsOperatorMap
            } else {
                buildHsOperatorMap(sitesHsList + zbPotentialHs)
            }

            fun visibleAntennaForMap(
                antenna: LocalisationEntity,
                activeOperatorKeys: List<String>
            ): LocalisationEntity {
                val tech = azimuthTechniquesById[antenna.idAnfr]
                val filteredAzimuths = if (shouldFilterAzimuthsByFrequency) {
                    filteredAzimuthsForFrequencySelection(
                        detailsFrequences = tech?.detailsFrequences,
                        filter = frequencyFilter,
                        detailsAzimutsFrequences = tech?.detailsAzimutsFrequences
                    )
                } else {
                    null
                }

                val resolvedAzimuths = if (filteredAzimuths != null) {
                    filteredAzimuths
                } else if (!antenna.azimuts.isNullOrBlank()) {
                    antenna.azimuts
                } else {
                    tech?.detailsAzimutsFrequences?.let {
                        FrequencyAzimuths.decode(it).values.flatten().distinct().sorted().joinToString(",").takeIf { s -> s.isNotBlank() }
                    }
                }

                return antenna.copy(
                    operateur = activeOperatorKeys.joinToString(", "),
                    azimuts = resolvedAzimuths
                )
            }

            val osmRadioCatMask = AppConfig.radioMapCategoryMask()
            val osmRadioByCell = if (osmRadioCatMask != 0) buildRadioCellIndex(radioMarkers) else emptyMap()

            fun buildAntennaMarkers(antennas: List<LocalisationEntity>): List<AntennaMarker> {
                // Les lignes ANFR d'un même pylône peuvent avoir de très légères différences
                // de coordonnées selon l'opérateur. Utiliser la même clé physique que le
                // masquage évite de superposer plusieurs marqueurs et de faire ouvrir le
                // maintien sur un opérateur différent de celui visible autour du point.
                val groupedSites = antennas.groupBy { it.physicalSiteKey() }.values.take(PowerProfile.mapMarkerCap)

                return groupedSites.mapNotNull { siteAntennas ->
                    val filteredSiteAntennas = siteAntennas.mapNotNull { antenna ->
                        val activeOps = visibleOperatorKeysForAntenna(
                            antenna = antenna,
                            hsOperatorMap = hsOperatorMap,
                            showSitesInService = showSitesInService,
                            showSitesOutOfService = showSitesOutOfService,
                            showProjectSites = showProjectSites,
                            selectedOperatorKeys = selectedOperators
                        )

                        val notHiddenOps = activeOps.filterNot { operatorKey ->
                            HiddenSitesStore.isHidden(context, antenna.physicalSiteKey(), operatorKey)
                        }
                        if (notHiddenOps.isEmpty()) null else visibleAntennaForMap(antenna, notHiddenOps)
                    }
                    if (filteredSiteAntennas.isEmpty()) return@mapNotNull null

                    val mainAntenna = filteredSiteAntennas.first()
                    val isHs = filteredSiteAntennas.any { antenna ->
                        hasVisibleHsOperator(antenna, hsColorOperatorMap)
                    }

                    ensureMapNotDisposed()
                    AntennaMarker(
                        map,
                        filteredSiteAntennas,
                        safePrimaryColor,
                        satelliteMarkerContrast,
                        clusterStrength = clusterStrength,
                        onLongClick = {
                            if (plannerPlan == null && !isMeasuringMode) {
                                val siteKey = mainAntenna.physicalSiteKey()
                                val coLocatedRadio = radioMarkers.filter {
                                    !it.isCluster && it.physicalSiteKey() == siteKey
                                }
                                hideSiteChoices = (HiddenSitesStore.recordsFor(filteredSiteAntennas) +
                                    HiddenSitesStore.recordsForRadio(context, coLocatedRadio))
                                    .distinctBy { "${it.physicalSiteKey}|${it.operatorKey}" }
                            }
                        }
                    ).apply {
                        position = GeoPoint(mainAntenna.latitude, mainAntenna.longitude)
                        setAnchor(org.osmdroid.views.overlay.Marker.ANCHOR_CENTER, org.osmdroid.views.overlay.Marker.ANCHOR_CENTER)

                        infoWindow = null // Pas de bulle grise par defaut

                        val operatorsOnSite = filteredSiteAntennas.mapNotNull { it.operateur }
                            .flatMap { OperatorColors.keysFor(it) }
                            .distinct()
                        relatedObject = operatorsOnSite

                        val baseIcon = MapUtils.createAdaptiveMarker(
                            context,
                            filteredSiteAntennas,
                            false,
                            AppConfig.defaultOperator.value,
                            satelliteContrast = satelliteMarkerContrast,
                            clusterStrength = clusterStrength,
                            radioRingColors = radioRingColorsForSite(siteAntennas, osmRadioByCell, osmRadioCatMask)
                        )

                        if (isHs) {
                            icon = createHsMarkerIcon(context, baseIcon, clusterStrength)
                        } else {
                            icon = baseIcon
                        }

                        setOnMarkerClickListener { _, _ ->
                            if (plannerPlan != null && tripMode == TRIP_MODE_EDIT) {
                                addTripStep(
                                    latitude = mainAntenna.latitude,
                                    longitude = mainAntenna.longitude,
                                    label = mainAntenna.operateur.orEmpty(),
                                    kind = TripStep.KIND_SITE
                                )
                                refreshTripLayers(map)
                            } else if (isMeasuringMode) {
                                addMeasureVertex(MeasureVertex.Fixed(GeoPoint(mainAntenna.latitude, mainAntenna.longitude)))
                                refreshMeasureLayers(map)
                            } else {
                                handleSupportTapFromMap(map, filteredSiteAntennas)
                            }
                            true
                        }
                    }
                }
            }

            val clusterAntennas = antennasList.filter { it.idAnfr.startsWith("CLUSTER_") }
            val directAntennas = antennasList.filterNot { it.idAnfr.startsWith("CLUSTER_") }

            if (clusterAntennas.isNotEmpty()) {
                // ... (Ton code actuel MACRO reste identique)
                val clusterMarkers = clusterAntennas.map { fakeAntenna ->
                    val count = fakeAntenna.idAnfr.removePrefix("CLUSTER_").toIntOrNull() ?: 1
                    ensureMapNotDisposed()
                    object : org.osmdroid.views.overlay.Marker(map) {
                        override fun hitTest(event: android.view.MotionEvent, mapView: MapView): Boolean {
                            val screenCoords = android.graphics.Point()
                            mapView.projection.toPixels(position, screenCoords)
                            val dx = event.x - screenCoords.x
                            val dy = event.y - screenCoords.y
                            val clickRadius = 22f * mapView.context.resources.displayMetrics.density
                            return (dx * dx + dy * dy) <= (clickRadius * clickRadius)
                        }
                    }.apply {
                        position = GeoPoint(fakeAntenna.latitude, fakeAntenna.longitude)
                        setAnchor(org.osmdroid.views.overlay.Marker.ANCHOR_CENTER, org.osmdroid.views.overlay.Marker.ANCHOR_CENTER)
                        val activeOps = visibleOperatorKeysForCluster(
                            antenna = fakeAntenna,
                            selectedOperatorKeys = selectedOperators
                        )
                        val macroCatMask = AppConfig.radioMapCategoryMask()
                        val macroRadioColors = if (macroCatMask != 0 && radioMarkers.isNotEmpty()) {
                            radioMarkers
                                .asSequence()
                                .filter {
                                    kotlin.math.abs(it.latitude - fakeAntenna.latitude) < 0.15 &&
                                        kotlin.math.abs(it.longitude - fakeAntenna.longitude) < 0.2
                                }
                                .flatMap { MapUtils.radioMarkerColors(it.serviceMask, it.systemMask, macroCatMask, actorLabel = it.actorLabel).asSequence() }
                                .distinct()
                                .toList()
                        } else {
                            emptyList()
                        }
                        icon = MapUtils.createClusterIcon(
                            context,
                            activeOps,
                            count,
                            AppConfig.defaultOperator.value,
                            satelliteMarkerContrast,
                            clusterStrength = clusterStrength,
                            radioRingColors = macroRadioColors
                        )
                        setOnMarkerClickListener { clickedMarker, m ->
                            val targetPoint = org.osmdroid.util.GeoPoint(clickedMarker.position.latitude, clickedMarker.position.longitude)
                            m.post { m.controller.stopAnimation(false); m.controller.setZoom(m.zoomLevelDouble + 1.5); m.controller.setCenter(targetPoint) }
                            true
                        }
                    }
                }
                val (fhDirectAntennas, otherDirectAntennas) = if (fhLinkedSiteIds.isNotEmpty()) {
                    directAntennas.partition { it.idAnfr in fhLinkedSiteIds }
                } else {
                    emptyList<LocalisationEntity>() to directAntennas
                }
                val fhDirectMarkers = buildAntennaMarkers(fhDirectAntennas)
                val directMarkers = buildAntennaMarkers(otherDirectAntennas)
                currentCoroutineContext().ensureActive()
                ensureMapNotDisposed()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    if (!mapViewUsable.get() || mapViewRef !== map) return@withContext
                    fhUnclusteredOverlay.items.clear()
                    fhUnclusteredOverlay.items.addAll(fhDirectMarkers)
                    markersOverlay.items.clear()
                    markersOverlay.items.addAll(directMarkers)
                    markersOverlay.invalidate()
                    macroOverlay.items.clear()
                    macroOverlay.items.addAll(clusterMarkers)
                    zoomedOutAzimuthsOverlay.clear()
                    updateRadioMarkers(map, radioMarkers, invalidateAfter = false)
                    map.invalidate()
                }
            } else {
                // 🔍 MODE MICRO
                // Même regroupement dans le mode micro : un site partagé doit rester un seul
                // marqueur, y compris lorsque les coordonnées diffèrent de quelques mètres.
                val allGroupedSites = antennasList.groupBy { it.physicalSiteKey() }.values.toList()
                val useZoomedOutAzimuthLod = currentZoomForLod < 14.0 &&
                    AppConfig.showAzimuths.value &&
                    AppConfig.keepAzimuthsWhenZoomedOut.value &&
                    allGroupedSites.size > ZoomedOutAzimuthLod.FULL_MARKER_THRESHOLD

                if (useZoomedOutAzimuthLod) {
                    val maxSites = ZoomedOutAzimuthLod.maxSitesForZoom(currentZoomForLod, PowerProfile.isEco)
                    val sampledSites = ZoomedOutAzimuthLod.sampleSpatially(
                        items = allGroupedSites,
                        maxSites = maxSites,
                        latOf = { it.first().latitude },
                        lonOf = { it.first().longitude },
                        hasPriority = { site ->
                            site.any { !it.azimuts.isNullOrBlank() || !it.azimutsFh.isNullOrBlank() }
                        }
                    )
                    val defaultOperatorKey = OperatorColors.keyFor(AppConfig.defaultOperator.value)
                    val includeFh = AppConfig.showTechnoFH.value
                    val lodSites = ArrayList<ZoomedOutAzimuthSite>(sampledSites.size)
                    sampledSites.forEach { siteAntennas ->
                        val filteredSiteAntennas = siteAntennas.mapNotNull { antenna ->
                            val activeOps = visibleOperatorKeysForAntenna(
                                antenna = antenna,
                                hsOperatorMap = hsOperatorMap,
                                showSitesInService = showSitesInService,
                                showSitesOutOfService = showSitesOutOfService,
                                showProjectSites = showProjectSites,
                                selectedOperatorKeys = selectedOperators
                            )
                            val notHiddenOps = activeOps.filterNot { operatorKey ->
                                HiddenSitesStore.isHidden(context, antenna.physicalSiteKey(), operatorKey)
                            }
                            if (notHiddenOps.isEmpty()) null else visibleAntennaForMap(antenna, notHiddenOps)
                        }
                        if (filteredSiteAntennas.isEmpty()) return@forEach
                        val isHs = filteredSiteAntennas.any { antenna ->
                            hasVisibleHsOperator(antenna, hsColorOperatorMap)
                        }
                        ensureMapNotDisposed()
                        lodSites.add(
                            ZoomedOutAzimuthsCanvasOverlay.buildSite(
                                filteredSiteAntennas = filteredSiteAntennas,
                                isHs = isHs,
                                defaultOperatorKey = defaultOperatorKey,
                                primaryColor = safePrimaryColor,
                                includeFh = includeFh
                            )
                        )
                    }

                    currentCoroutineContext().ensureActive()
                    ensureMapNotDisposed()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        if (!mapViewUsable.get() || mapViewRef !== map) return@withContext
                        macroOverlay.items.clear()
                        fhUnclusteredOverlay.items.clear()
                        markersOverlay.items.clear()
                        markersOverlay.invalidate()
                        zoomedOutAzimuthsOverlay.setSites(lodSites)
                        updateRadioMarkers(map, radioMarkers, invalidateAfter = false)
                        map.invalidate()
                    }
                    return@withContext
                }

                val groupedSites = allGroupedSites.take(PowerProfile.mapMarkerCap)

                // ✅ RETOUR À map : 1 seul marqueur définitif par pylône
                val clusteredMarkers = ArrayList<org.osmdroid.views.overlay.Marker>(groupedSites.size)
                val fhUnclusteredMarkers = ArrayList<org.osmdroid.views.overlay.Marker>()
                groupedSites.forEach { siteAntennas ->
                    val filteredSiteAntennas = siteAntennas.mapNotNull { antenna ->
                        val activeOps = visibleOperatorKeysForAntenna(
                            antenna = antenna,
                            hsOperatorMap = hsOperatorMap,
                            showSitesInService = showSitesInService,
                            showSitesOutOfService = showSitesOutOfService,
                            showProjectSites = showProjectSites,
                            selectedOperatorKeys = selectedOperators
                        )

                        val notHiddenOps = activeOps.filterNot { operatorKey ->
                            HiddenSitesStore.isHidden(context, antenna.physicalSiteKey(), operatorKey)
                        }
                        if (notHiddenOps.isEmpty()) null else visibleAntennaForMap(antenna, notHiddenOps)
                    }
                    if (filteredSiteAntennas.isEmpty()) return@forEach

                    val mainAntenna = filteredSiteAntennas.first()
                    val isHs = filteredSiteAntennas.any { antenna ->
                        hasVisibleHsOperator(antenna, hsColorOperatorMap)
                    }

                    // Le marqueur UNIQUE (L'antenne)
                    ensureMapNotDisposed()
                    val marker = AntennaMarker(
                        map,
                        filteredSiteAntennas,
                        safePrimaryColor,
                        satelliteMarkerContrast,
                        clusterStrength = clusterStrength,
                        onLongClick = {
                            if (plannerPlan == null && !isMeasuringMode) {
                                val siteKey = mainAntenna.physicalSiteKey()
                                val coLocatedRadio = radioMarkers.filter {
                                    !it.isCluster && it.physicalSiteKey() == siteKey
                                }
                                hideSiteChoices = (HiddenSitesStore.recordsFor(filteredSiteAntennas) +
                                    HiddenSitesStore.recordsForRadio(context, coLocatedRadio))
                                    .distinctBy { "${it.physicalSiteKey}|${it.operatorKey}" }
                            }
                        }
                    ).apply {
                        position = GeoPoint(mainAntenna.latitude, mainAntenna.longitude)
                        setAnchor(org.osmdroid.views.overlay.Marker.ANCHOR_CENTER, org.osmdroid.views.overlay.Marker.ANCHOR_CENTER)

                        infoWindow = null // Pas de bulle grise par défaut

                        val operatorsOnSite = filteredSiteAntennas.mapNotNull { it.operateur }
                            .flatMap { OperatorColors.keysFor(it) }
                            .distinct()
                        relatedObject = operatorsOnSite

                        // 1. On génère l'icône de base (avec la bordure de couleur de l'opérateur)
                        val baseIcon = MapUtils.createAdaptiveMarker(
                            context,
                            filteredSiteAntennas,
                            false,
                            AppConfig.defaultOperator.value,
                            satelliteContrast = satelliteMarkerContrast,
                            clusterStrength = clusterStrength,
                            radioRingColors = radioRingColorsForSite(siteAntennas, osmRadioByCell, osmRadioCatMask)
                        )

                        // 2. LOGIQUE DE FUSION : On vérifie TOUTES les antennes du pylône partagé !
                        if (isHs) {

                            val cachedHsIcon = createHsMarkerIcon(context, baseIcon, clusterStrength)

                            // A. Création d'une "toile" vide de la taille de l'icône de base
                            icon = cachedHsIcon

                            // B. On dessine l'icône colorée de l'opérateur au fond
                            // C. On dessine le point d'exclamation parfaitement centré par-dessus
                            // D. On applique l'image fusionnée au marqueur
                        } else {
                            // Si pas en panne, on applique l'icône normale
                            icon = baseIcon
                        }

                        // L'action de clic reste unique et propre !
                        setOnMarkerClickListener { _, _ ->
                            if (plannerPlan != null && tripMode == TRIP_MODE_EDIT) {
                                addTripStep(
                                    latitude = mainAntenna.latitude,
                                    longitude = mainAntenna.longitude,
                                    label = mainAntenna.operateur.orEmpty(),
                                    kind = TripStep.KIND_SITE
                                )
                                refreshTripLayers(map)
                            } else if (isMeasuringMode) {
                                addMeasureVertex(MeasureVertex.Fixed(GeoPoint(mainAntenna.latitude, mainAntenna.longitude)))
                                refreshMeasureLayers(map)
                            } else {
                                handleSupportTapFromMap(map, filteredSiteAntennas)
                            }
                            true
                        }
                    } // Fin du apply (retourne 1 seul marqueur)
                    if (fhLinkedSiteIds.isNotEmpty() && siteAntennas.any { it.idAnfr in fhLinkedSiteIds }) {
                        fhUnclusteredMarkers.add(marker)
                    } else {
                        clusteredMarkers.add(marker)
                    }
                }

                currentCoroutineContext().ensureActive()
                ensureMapNotDisposed()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    if (!mapViewUsable.get() || mapViewRef !== map) return@withContext
                    macroOverlay.items.clear()
                    fhUnclusteredOverlay.items.clear()
                    fhUnclusteredOverlay.items.addAll(fhUnclusteredMarkers)
                    markersOverlay.items.clear()
                    markersOverlay.items.addAll(clusteredMarkers)
                    markersOverlay.invalidate()
                    zoomedOutAzimuthsOverlay.clear()
                    updateRadioMarkers(map, radioMarkers, invalidateAfter = false)
                    map.invalidate()
                }
            }
        }
    }

    val mapMarkerRedrawKey = rememberMapMarkerRedrawKey(
        fhLinkedSiteIds = fhLinkedSiteIds,
        hiddenSites = hiddenSites,
        sitesHs = sitesHs,
        isMeasuringMode = isMeasuringMode,
        safePrimaryColor = safePrimaryColor,
        satelliteMarkerContrast = satelliteMarkerContrast,
        clusterStrength = clusterStrength
    )
    LaunchedEffect(
        mapViewRef,
        filteredAntennas,
        radioMarkers,
        mapMarkerRedrawKey
    ) {
        delay(MAP_MARKER_REDRAW_DEBOUNCE_MS)
        mapViewRef?.let { map ->
            updateMarkers(map, filteredAntennas, sitesHs)
        }
    }

    var previousAzimuthDetailMode by remember { mutableStateOf<Pair<Boolean, Boolean>?>(null) }
    LaunchedEffect(mapViewRef, AppConfig.showAzimuths.value, keepAzimuthsWhenZoomedOut) {
        val map = mapViewRef ?: return@LaunchedEffect
        val currentMode = AppConfig.showAzimuths.value to keepAzimuthsWhenZoomedOut
        val previousMode = previousAzimuthDetailMode
        previousAzimuthDetailMode = currentMode
        if (previousMode == null || previousMode == currentMode) return@LaunchedEffect

        map.invalidate()
        val previouslyLoadedWithAzimuthDetails = previousMode.first && previousMode.second
        val shouldLoadWithAzimuthDetails = currentMode.first && currentMode.second
        if (
            map.zoomLevelDouble < 14.0 &&
            previouslyLoadedWithAzimuthDetails != shouldLoadWithAzimuthDetails
        ) {
            delay(PowerProfile.mapReloadDebounceMs)
            if (isMapLibreShown) {
                map3dViewportReloadTrigger++
            }
            mapViewRef?.loadVisibleAntennas(viewModel)
        }
    }

    SignalQuestAndSpeedtestMapEffects(
        context = context,
        mapViewRef = mapViewRef,
        signalQuestCoverageOverlay = signalQuestCoverageOverlay,
        signalQuestCoveragePoints = signalQuestCoveragePoints,
        speedtestOverlay = speedtestOverlay,
        showSpeedtestMapMarkers = showSpeedtestMapMarkers,
        speedtestEntries = speedtestEntries,
        onOpenSpeedtest = { id ->
            navController.navigate("speedtests/${android.net.Uri.encode(id)}") {
                launchSingleTop = true
            }
        }
    )

    SitePhotoMapEffects(
        context = context,
        viewModel = viewModel,
        sitePhotoOverlay = sitePhotoOverlay,
        mapViewRef = mapViewRef,
        enabled = showSitePhotoMapMarkers,
        featureFlags = featureFlags,
        filteredAntennas = filteredAntennas,
        sitePhotoMarkers = sitePhotoMarkers,
        onClickMarker = { marker ->
            handleSupportTapFromMap(mapViewRef, marker.siteAntennas)
        }
    )

    MapLayerReloadEffects(
        canUseSignalQuestCoverage = canUseSignalQuestCoverage,
        isMapLibreShown = isMapLibreShown,
        mapViewRef = mapViewRef,
        viewModel = viewModel,
        onReloadViewport = { map3dViewportReloadTrigger++ },
        showCityStatsDetail = showCityStatsDetail,
        currentCityInseeCode = currentCityInseeCode,
        currentAdminArea = currentAdminArea,
        currentAdminAreaCode = currentAdminAreaCode,
        statsAntennasForDetail = if (currentAdminArea != null) adminAreaStatsAntennas else antennas
    )

    // Le contour d'un département vient du réseau : il arrive après les sites, et seulement si la
    // zone dessinée est bien celle qui est sélectionnée.
    val searchBoundaryPolygons = currentCityPolygons
        ?: adminAreaOutline?.takeIf { it.areaCode == currentAdminAreaCode }?.polygons

    // Les compteurs d'une zone administrative ne peuvent pas venir de la carte : à cette échelle
    // elle n'affiche que des regroupements, qui ne se comptent pas.
    val statsAntennas = if (currentAdminArea != null) filteredAdminAreaAntennas else filteredAntennas
    val statsLoading = if (currentAdminArea != null) isAdminAreaStatsLoading else isLoading
    // La fiche détaillée doit rester indépendante des filtres d'affichage de la carte : elle
    // représente toute la commune sélectionnée, comme la fiche d'un département.
    val statsAntennasForDetail = if (currentAdminArea != null) adminAreaStatsAntennas else antennas

    SearchBoundaryAndMeasureEffects(
        mapViewRef = mapViewRef,
        currentSearchAreaBoundsEncoded = currentSearchAreaBoundsEncoded,
        currentCityPolygonsEncoded = currentCityPolygonsEncoded,
        currentAdminAreaCode = currentAdminAreaCode,
        searchBoundaryPolygons = searchBoundaryPolygons,
        adminAreaOutlinePolygons = adminAreaOutline?.takeIf { it.areaCode == currentAdminAreaCode }?.polygons,
        isMapLibreShown = isMapLibreShown,
        isMeasuringMode = isMeasuringMode,
        myCurrentLoc = myCurrentLoc,
        hasMeasuredItems = measuredSites.isNotEmpty() || measuredVertices.isNotEmpty(),
        measuredVerticesSize = measuredVertices.size,
        measuredLinkedToPrevSize = measuredLinkedToPrev.size,
        measuredLoopClosed = measuredLoopClosed,
        onRefreshSearchBoundary = ::refreshSearchBoundaryOverlay,
        onLoadCurrentCitySearch = ::loadCurrentCitySearchIfNeeded,
        onApplyAdminAreaFilter = ::applyCurrentAdminAreaFilter,
        onReloadViewport = { map3dViewportReloadTrigger++ },
        onLoadVisibleAntennas = { map -> map.loadVisibleAntennas(viewModel) },
        onRefreshMeasureLayers = ::refreshMeasureLayers
    )

    AntennaFilterReloadEffect(
        sitesHs = sitesHs,
        hiddenSites = hiddenSites,
        isMapLibreShown = isMapLibreShown,
        mapViewRef = mapViewRef,
        onReloadViewport = { map3dViewportReloadTrigger++ },
        onLoadVisibleAntennas = { map -> map.loadVisibleAntennas(viewModel) }
    )

    // Traits de la chaîne, extrémités résolues. Recalculé à chaque changement de sommet et à chaque
    // déplacement de « ma position », qui est un sommet mouvant.
    val currentMeasureSegments by remember {
        derivedStateOf {
            measureSegments(
                vertices = measuredVertices,
                linkedToPrev = measuredLinkedToPrev,
                loopClosed = measuredLoopClosed,
                myLocation = myCurrentLoc
            )
        }
    }
    val measureRouteProfileValue = measureRouteProfile()
    // Lecture d'état : changer « le plus rapide / le plus court » dans les réglages recompose ici,
    // change la signature ci-dessous, et les itinéraires se redemandent d'eux-mêmes.
    val measureRouteOptimizationValue = AppConfig.routeOptimization()
    // Signature des itinéraires à obtenir. On relance les requêtes là-dessus et non sur les segments
    // eux-mêmes : la clé arrondit « ma position » (cf. measureRouteRequestKey), donc marcher quelques
    // mètres ne repart pas de zéro et n'interrompt pas un calcul en cours.
    val measureRouteSignature = measureRouteProfileValue?.let { profile ->
        val chainSig = currentMeasureSegments.joinToString("|") {
            measureRouteRequestKey(it, profile, measureRouteOptimizationValue)
        }
        val myLoc = myCurrentLoc
        val sitesSig = if (myLoc != null && measuredSites.isNotEmpty()) {
            measuredSites.values.joinToString("|") { ant ->
                val antLoc = GeoPoint(ant.latitude, ant.longitude)
                measureRouteRequestKey(
                    MeasureSegment(
                        startVertex = MeasureVertex.CurrentLocation,
                        endVertex = MeasureVertex.Fixed(antLoc),
                        start = myLoc,
                        end = antLoc,
                        toIndex = -2
                    ),
                    profile,
                    measureRouteOptimizationValue
                )
            }
        } else {
            ""
        }
        "$chainSig#$sitesSig"
    }
    // Un seul avertissement par activation : un itinéraire qui échoue échoue souvent pour tous les
    // traits (hors de France, réseau coupé), et autant de toasts serait insupportable.
    var measureRouteWarningShown by remember { mutableStateOf(false) }

    val measureFollowRoadsMode = AppConfig.measureFollowRoadsMode.intValue
    val measureFollowRoadsLabel = when (measureFollowRoadsMode) {
        1 -> stringResource(R.string.appstrings_measure_follow_roads_car)
        2 -> stringResource(R.string.appstrings_measure_follow_roads_walk)
        else -> stringResource(R.string.appstrings_measure_follow_roads_straight)
    }

    fun setMeasureFollowRoadsMode(mode: Int) {
        AppConfig.measureFollowRoadsMode.intValue = mode
        prefs.edit().putInt(MapDisplayPrefs.measureFollowRoadsMode.key, mode).apply()
        // Nouvelle tentative : on redonne le droit d'avertir si les itinéraires échouent encore.
        measureRouteWarningShown = false
        mapViewRef?.let { refreshMeasureLayers(it) }
    }

    // Mode « par la route / par les chemins » : on demande son itinéraire à chaque trait, un par un
    // — le service de la Géoplateforme est public et sans clé, on ne le sollicite pas en rafale. Le
    // trait reste direct tant qu'aucune réponse n'est arrivée ; ensuite l'itinéraire obtenu tient
    // jusqu'au suivant, réseau perdu compris.
    LaunchedEffect(isMeasuringMode, measureRouteProfileValue, measureRouteSignature) {
        val profile = measureRouteProfileValue ?: return@LaunchedEffect
        if (!isMeasuringMode) return@LaunchedEffect
        val optimization = measureRouteOptimizationValue
        val myLoc = myCurrentLoc
        val allSegmentsToRoute = buildList {
            addAll(currentMeasureSegments)
            if (myLoc != null && measuredSites.isNotEmpty()) {
                measuredSites.values.forEachIndexed { idx, ant ->
                    val antLoc = GeoPoint(ant.latitude, ant.longitude)
                    add(
                        MeasureSegment(
                            startVertex = MeasureVertex.CurrentLocation,
                            endVertex = MeasureVertex.Fixed(antLoc),
                            start = myLoc,
                            end = antLoc,
                            toIndex = -2 - idx
                        )
                    )
                }
            }
        }
        allSegmentsToRoute.forEach { segment ->
            val requestKey = measureRouteRequestKey(segment, profile, optimization)
            if (!measureRouteRequests.add(requestKey)) return@forEach
            val cacheKey = measureRouteCacheKey(segment, profile, optimization)
            // Trait hors de portée d'un réseau routier commun : inutile d'appeler le service, mais
            // le trait direct qui subsiste est annoncé comme les autres échecs (toast plus bas).
            val tooFarToRoute =
                segment.start.distanceToAsDouble(segment.end) > RouteApi.MAX_ROUTABLE_DISTANCE_METERS
            val route = if (tooFarToRoute) null else try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    RouteApi.getRoute(
                        fromLatitude = segment.start.latitude,
                        fromLongitude = segment.start.longitude,
                        toLatitude = segment.end.latitude,
                        toLongitude = segment.end.longitude,
                        profile = profile,
                        optimization = optimization
                    )
                }
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                // Chaîne modifiée en cours de route : on rend la clé pour un nouvel essai.
                measureRouteRequests.remove(requestKey)
                throw cancellation
            } catch (error: Throwable) {
                AppLogger.w("GeoTowerMap", "Measure route unavailable", error)
                null
            }

            if (route != null) {
                measureRoutes[cacheKey] = MeasureRoute.Ready(
                    points = route.points.map { GeoPoint(it[0], it[1]) },
                    distanceMeters = route.distanceMeters
                )
            } else {
                // Échec : le dernier itinéraire connu reste affiché, recalé sur la position — sortir
                // d'un tunnel ou traverser une zone blanche ne doit pas ramener la ligne droite. Et
                // on rend la clé, pour retenter dès que la chaîne ou la position bouge.
                measureRouteRequests.remove(requestKey)
                if (measureRoutes[cacheKey] !is MeasureRoute.Ready) {
                    // Là, rien n'a jamais abouti : le trait direct est ce qu'on affiche, et c'est le
                    // seul cas qui mérite d'être annoncé.
                    measureRoutes[cacheKey] = MeasureRoute.Unavailable
                    if (!measureRouteWarningShown) {
                        measureRouteWarningShown = true
                        Toast.makeText(
                            context,
                            resources.getString(R.string.appstrings_measure_route_unavailable),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            mapViewRef?.let { refreshMeasureLayers(it) }
        }
    }

    val currentFilteredAntennas by androidx.compose.runtime.rememberUpdatedState(filteredAntennas)
    val currentLoc by androidx.compose.runtime.rememberUpdatedState(myCurrentLoc)
    val currentSitesHs by androidx.compose.runtime.rememberUpdatedState(sitesHs)

    // Filtres d'affichage appliqués aux sites relus en base pour le suivi : la cible doit être un
    // site que la carte montrerait si on la ramenait dessus, ni plus ni moins.
    fun trackingDisplayFilter(): (LocalisationEntity) -> Boolean {
        val hsOperatorMap = buildHsOperatorMap(currentSitesHs)
        val selectedOperators = AppConfig.selectedOperatorKeys.value
        val showSitesInService = AppConfig.showSitesInService.value
        val showSitesOutOfService = AppConfig.showSitesOutOfService.value
        val showProjectSites = AppConfig.showProjectSites.value
        val hideUndergroundSites = AppConfig.hideUndergroundSites.value
        val showOnlyZbSites = AppConfig.showOnlyZbSites.value
        val frequencyFilter = FrequencyFilterSelection.fromMapConfig()
        return { antenna ->
            passesSiteDisplayFilters(
                antenna = antenna,
                hsOperatorMap = hsOperatorMap,
                selectedOperatorKeys = selectedOperators,
                showSitesInService = showSitesInService,
                showSitesOutOfService = showSitesOutOfService,
                showProjectSites = showProjectSites,
                hideUndergroundSites = hideUndergroundSites,
                showOnlyZbSites = showOnlyZbSites,
                frequencyFilter = frequencyFilter
            )
        }
    }

    // Signature des filtres : le voisinage est trié avec au moment de la lecture, il est donc à
    // relire dès qu'elle change — sinon un opérateur décoché resterait suivi jusqu'au prochain
    // déplacement.
    fun trackingFilterKey(): String = listOf(
        AppConfig.selectedOperatorKeys.value.sorted().joinToString(","),
        AppConfig.showSitesInService.value,
        AppConfig.showSitesOutOfService.value,
        AppConfig.showProjectSites.value,
        AppConfig.hideUndergroundSites.value,
        AppConfig.showOnlyZbSites.value,
        FrequencyFilterSelection.fromMapConfig(),
        currentSitesHs.size
    ).joinToString("|")

    // =====================================================================
    // ✅ CORRECTION : MOTEUR DE SUIVI SANS "TRAITS FANTÔMES"
    // =====================================================================
    var lastTrackedAllId by remember { mutableStateOf<String?>(null) }
    var lastTrackedFavId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(trackNearestAll, trackNearestFav) {
        if (!trackNearestAll && !trackNearestFav) {
            if (lastTrackedAllId != null || lastTrackedFavId != null) {
                lastTrackedAllId?.let { measuredSites.remove(it) }
                lastTrackedFavId?.let { measuredSites.remove(it) }
                lastTrackedAllId = null
                lastTrackedFavId = null
                mapViewRef?.let { refreshMeasureLayers(it) }
            }
            return@LaunchedEffect
        }

        // Voisinage relu en base autour de la position. Le suivi ne peut pas se contenter de la
        // liste affichée : la carte peut regarder ailleurs, être dézoomée (elle ne porte alors que
        // des regroupements) ou verrouillée sur une commune, et la cible n'y serait pas. Relu
        // seulement quand on s'est éloigné du point de lecture ou quand les filtres changent —
        // c'est une requête, pas un calcul.
        var nearbySites = emptyList<LocalisationEntity>()
        var nearbyFavSites = emptyList<LocalisationEntity>()
        var nearbyCenter: GeoPoint? = null
        var nearbyFilterKey: String? = null

        while (true) {
            // On lit l'état actuel des boutons en temps réel à l'intérieur de la boucle
            val isAllActive = trackNearestAll
            val isFavActive = trackNearestFav

            if (isAllActive || isFavActive) {
                val myLoc = currentLoc ?: locationOverlayRef?.myLocation

                if (myLoc != null) {
                    // Réseau préféré décoché dans les filtres de la carte : aucun de ses sites ne
                    // passerait, inutile de faire monter les paliers jusqu'au plus large pour rien.
                    val favOperatorKey = OperatorColors.keyFor(AppConfig.defaultOperator.value)
                        ?.takeIf { it in AppConfig.selectedOperatorKeys.value }
                    val filterKey = listOf(
                        trackingFilterKey(), isAllActive, isFavActive, favOperatorKey
                    ).joinToString("|")
                    val movedMeters = nearbyCenter?.distanceToAsDouble(myLoc) ?: Double.MAX_VALUE
                    if (nearbyFilterKey != filterKey || movedMeters > TRACKING_NEARBY_REFRESH_METERS) {
                        val displayFilter = trackingDisplayFilter()
                        nearbySites = if (isAllActive) {
                            viewModel.loadSitesAround(myLoc.latitude, myLoc.longitude, displayFilter)
                        } else {
                            emptyList()
                        }
                        // Le réseau préféré a besoin de sa propre montée en paliers : une boîte qui
                        // s'arrête sur le premier voisin venu, d'un autre opérateur, laisserait ce
                        // suivi-là sans cible alors que le site cherché est un peu plus loin.
                        nearbyFavSites = if (isFavActive && favOperatorKey != null) {
                            viewModel.loadSitesAround(myLoc.latitude, myLoc.longitude) { antenna ->
                                displayFilter(antenna) &&
                                    OperatorColors.keysFor(antenna.operateur).contains(favOperatorKey)
                            }
                        } else {
                            emptyList()
                        }
                        nearbyCenter = myLoc
                        nearbyFilterKey = filterKey
                    }

                    // La carte est ajoutée en appoint : elle peut porter des sites que les paliers
                    // n'ont pas atteints, jamais l'inverse. Les regroupements en sont écartés — ce
                    // sont des compteurs, pas des sites vers lesquels tirer un trait.
                    val candidates = (
                        nearbySites + nearbyFavSites +
                            currentFilteredAntennas.filterNot { it.idAnfr.startsWith("CLUSTER_") }
                        ).distinctBy { it.idAnfr }

                    var needsRefresh = false

                    // --- SUIVI 1 : LE PLUS PROCHE GLOBAL ---
                    if (isAllActive) {
                        val nearestAll = candidates.minByOrNull {
                            myLoc.distanceToAsDouble(GeoPoint(it.latitude, it.longitude))
                        }
                        val targetId = nearestAll?.idAnfr

                        // Si la cible a changé
                        if (targetId != lastTrackedAllId) {
                            // On efface l'ancienne cible (SEULEMENT si l'autre suivi ne l'utilise pas !)
                            if (lastTrackedAllId != null && lastTrackedAllId != lastTrackedFavId) {
                                measuredSites.remove(lastTrackedAllId)
                            }
                            // On ajoute la nouvelle cible
                            nearestAll?.let { measuredSites[it.idAnfr] = it }
                            lastTrackedAllId = targetId
                            needsRefresh = true
                        }
                    } else if (lastTrackedAllId != null) {
                        // Si on vient de désactiver le suivi Global
                        if (lastTrackedAllId != lastTrackedFavId) {
                            measuredSites.remove(lastTrackedAllId)
                        }
                        lastTrackedAllId = null
                        needsRefresh = true
                    }

                    // --- SUIVI 2 : LE PLUS PROCHE OPÉRATEUR PRÉFÉRÉ ---
                    if (isFavActive) {
                        val nearestFav = candidates
                            .filter { favOperatorKey != null && OperatorColors.keysFor(it.operateur).contains(favOperatorKey) }
                            .minByOrNull { myLoc.distanceToAsDouble(GeoPoint(it.latitude, it.longitude)) }

                        val targetId = nearestFav?.idAnfr

                        // Si la cible a changé
                        if (targetId != lastTrackedFavId) {
                            if (lastTrackedFavId != null && lastTrackedFavId != lastTrackedAllId) {
                                measuredSites.remove(lastTrackedFavId)
                            }
                            // On ajoute la nouvelle cible
                            nearestFav?.let { measuredSites[it.idAnfr] = it }
                            lastTrackedFavId = targetId
                            needsRefresh = true
                        }
                    } else if (lastTrackedFavId != null) {
                        // Si on vient de désactiver le suivi Fav
                        if (lastTrackedFavId != lastTrackedAllId) {
                            measuredSites.remove(lastTrackedFavId)
                        }
                        lastTrackedFavId = null
                        needsRefresh = true
                    }

                    // Si quelque chose a changé, on redessine !
                    if (needsRefresh) {
                        mapViewRef?.let { refreshMeasureLayers(it) }
                    }
                }
            } else {
                // --- NETTOYAGE COMPLET SI ON ÉTEINT TOUT ---
                if (lastTrackedAllId != null || lastTrackedFavId != null) {
                    if (lastTrackedAllId != null) measuredSites.remove(lastTrackedAllId)
                    if (lastTrackedFavId != null) measuredSites.remove(lastTrackedFavId)
                    lastTrackedAllId = null
                    lastTrackedFavId = null
                    mapViewRef?.let { refreshMeasureLayers(it) }
                }
            }
            delay(1000L) // Mise à jour toutes les secondes
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val rawPrimaryColor = MaterialTheme.colorScheme.primary.toArgb()
        val isColorTooLight = ColorUtils.calculateLuminance(rawPrimaryColor) > 0.85

        val safePrimaryColor = if (isColorTooLight) {
            android.graphics.Color.parseColor("#2196F3")
        } else {
            rawPrimaryColor
        }

        LaunchedEffect(isColorTooLight) {
            if (isColorTooLight && !hideColorWarning) {
                showColorWarningDialog = true
            }
        }

        var osmdroidWidthPx by remember { mutableIntStateOf(0) }
        LaunchedEffect(mapViewRef, splitRightFraction, osmdroidWidthPx) {
            val map = mapViewRef ?: return@LaunchedEffect
            val widthPx = if (osmdroidWidthPx > 0) osmdroidWidthPx else map.width
            val offsetX = -(widthPx * splitRightFraction * 0.5f).roundToInt()
            map.setMapCenterOffset(offsetX, 0)
            map.invalidate()
        }

        val useLiveMapGlass = fr.geotower.ui.components.isLiveLiquidGlassActive(useOneUi = LocalGeoTowerUiStyle.current.useOneUi)
        val mapLocalBackdrop = fr.geotower.ui.components.rememberLiquidGlassBackdropState(enabled = useLiveMapGlass)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassBackdropSource(mapLocalBackdrop)
        ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isMapLibreShown) Modifier.alpha(0f) else Modifier)
                // Origine de la MapView dans la composition : l'ancre du repère de suivi est
                // mesurée sur les boutons de zoom, en coordonnées racine. Sans ce décalage, on
                // diviserait une hauteur mesurée depuis le haut de l'écran par la hauteur de la
                // carte — deux repères différents, donc un repère posé trop bas.
                .onGloballyPositioned {
                    mapTopInRootPx = it.positionInRoot().y.toInt()
                    osmdroidWidthPx = it.size.width
                },
            factory = { ctx ->
                val initialTileSource = when (effectiveProvider) {
                    1 -> if (ignStyle == 2) MapUtils.EsriSource.SATELLITE else MapUtils.OSM_Source
                    3 -> org.osmdroid.tileprovider.tilesource.TileSourceFactory.OpenTopo
                    else -> if (ignStyle == 2) MapUtils.IgnSource.SATELLITE else MapUtils.IgnSource.PLAN_IGN
                }
                val initialProvider = if (effectiveProvider != 4) {
                    PersistentMapTileProvider(ctx, initialTileSource)
                } else null

                (if (initialProvider != null) MapView(ctx, initialProvider) else MapView(ctx)).apply {
                    mapViewUsable.set(true)
                    addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                        override fun onViewAttachedToWindow(v: View) {
                            mapViewUsable.set(true)
                        }

                        override fun onViewDetachedFromWindow(v: View) {
                            mapViewUsable.set(false)
                        }
                    })

                    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
                        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                    }

                    setMultiTouchControls(true)
                    enableMouseWheelZoom(onUserZoom = ::releaseNavCameraForManualZoom)
                    applyWorldMapBounds()
                    addOnLayoutChangeListener { view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
                        val newWidth = right - left
                        val oldWidth = oldRight - oldLeft
                        val newHeight = bottom - top
                        val oldHeight = oldBottom - oldTop
                        if (newWidth != oldWidth || newHeight != oldHeight) {
                            val map = view as? MapView
                            map?.applyWorldMapBounds()
                            if (oldWidth > 0 && oldHeight > 0 && newWidth > 0 && newHeight > 0) {
                                lastStableMapCenter?.let { stableCenter ->
                                    map?.controller?.setCenter(stableCenter)
                                }
                            }
                        }
                    }
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    val prefs = ctx.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
                    val hasSavedPosition = hasSavedMapPosition(prefs)

                    if (focusLat != null && focusLon != null) {
                        val initialCenter = GeoPoint(focusLat, focusLon)
                        controller.setCenter(initialCenter)
                        controller.setZoom(18.0)
                        currentZoom = 18.0
                        currentLat = focusLat
                        lastStableMapCenter = initialCenter
                    } else {
                        val defaultCountry = fr.geotower.data.db.DatabaseCountryStore.getDefault(ctx)
                        val lastLat = if (hasSavedPosition) {
                            prefs.getFloat("last_map_lat", defaultCountry.defaultMapLat.toFloat()).toDouble()
                        } else {
                            defaultCountry.defaultMapLat
                        }
                        val lastLon = if (hasSavedPosition) {
                            prefs.getFloat("last_map_lon", defaultCountry.defaultMapLon.toFloat()).toDouble()
                        } else {
                            defaultCountry.defaultMapLon
                        }
                        val lastZoom = if (hasSavedPosition) {
                            prefs.getFloat("last_map_zoom", defaultCountry.defaultMapZoom.toFloat()).toDouble()
                        } else {
                            defaultCountry.defaultMapZoom
                        }
                        val initialCenter = GeoPoint(lastLat, lastLon)
                        controller.setCenter(initialCenter)
                        controller.setZoom(lastZoom)
                        currentZoom = lastZoom
                        currentLat = lastLat
                        lastStableMapCenter = initialCenter
                    }
                    // On retrouve la carte comme on l'a laissée, sauf si la rotation a été coupée
                    // entre-temps : le `update` remettra alors le nord en haut.
                    mapOrientation = normalizeMapOrientation(prefs.getFloat(PREF_LAST_MAP_ORIENTATION, 0f))

                    val locationOverlay = object : CustomLocationOverlay(FusedMyLocationProvider(ctx), this, safePrimaryColor) {
                        override fun onLocationChanged(location: android.location.Location?, source: org.osmdroid.views.overlay.mylocation.IMyLocationProvider?) {
                            super.onLocationChanged(location, source)
                            if (location != null) {
                                myCurrentLoc = GeoPoint(location.latitude, location.longitude)
                                if (location.hasSpeed()) {
                                    currentSpeedKmH = (location.speed * 3.6f).toInt()
                                } else {
                                    currentSpeedKmH = 0
                                }
                                // Cap du suivi de tournée : le déplacement dit la direction bien
                                // mieux que le magnétomètre, faussé par un support métallique ou un
                                // moteur. Le lissage vit dans TripHeadingSmoother.
                                navHeadingDegrees = tripHeadingSmoother.update(
                                    bearingDegrees = if (location.hasBearing()) {
                                        location.bearing.toDouble()
                                    } else {
                                        null
                                    },
                                    speedMetersPerSecond = if (location.hasSpeed()) {
                                        location.speed.toDouble()
                                    } else {
                                        null
                                    }
                                )
                                smoothEngine.onFix(
                                    RawFix(
                                        latitude = location.latitude,
                                        longitude = location.longitude,
                                        // Horloge monotone : l'heure système peut sauter en arrière,
                                        // ce qui ferait diverger l'extrapolation.
                                        timeMs = location.elapsedRealtimeNanos / 1_000_000L,
                                        speedMps = if (location.hasSpeed()) location.speed else null,
                                        bearingDeg = if (location.hasBearing()) location.bearing else null,
                                        accuracyM = if (location.hasAccuracy()) location.accuracy else null
                                    )
                                )
                                smoothWakeChannel.trySend(Unit)
                            }
                        }
                    }
                    locationOverlay.setEnableAutoStop(false)
                    // Se déplacer à la main sur la carte rend la main : la poursuite s'arrête au
                    // lieu de ramener la vue sur la position à l'image suivante.
                    locationOverlay.onUserPan = {
                        isTrackingActive = false
                        // Même règle pour la caméra de suivi de tournée : le doigt reprend la main.
                        navCameraLocked = false
                        // Et un survol en cours s'arrête net : voir la carte continuer de voler
                        // sous un doigt qui la retient serait le contraire d'un contrôle direct.
                        cancelMapSwoop()
                    }
                    locationOverlay.showLocationMarker = AppConfig.showMapLocationMarker.value
                    locationOverlay.enableMyLocation()

                    locationOverlay.runOnFirstFix {
                        val initialLoc = locationOverlay.myLocation
                        if (initialLoc != null) {
                            post {
                                myCurrentLoc = initialLoc
                                if (!hasSavedPosition && focusLat == null && plannedTripId.isNullOrBlank()) {
                                    val initialZoom = preferredLocationZoom()
                                    controller.stopAnimation(false)
                                    controller.setZoom(initialZoom)
                                    controller.setCenter(initialLoc)
                                    currentZoom = initialZoom
                                    currentLat = initialLoc.latitude

                                    prefs.edit()
                                        .putFloat("last_map_lat", initialLoc.latitude.toFloat())
                                        .putFloat("last_map_lon", initialLoc.longitude.toFloat())
                                        .putFloat("last_map_zoom", initialZoom.toFloat())
                                        .apply()
                                    if (isMapLibreShown) {
                                        map3dLat = initialLoc.latitude
                                        map3dLon = initialLoc.longitude
                                        map3dZoom = (initialZoom - mapLibreZoomOffset).coerceIn(2.0, 20.0)
                                        map3dRecenterTrigger++
                                    }
                                }
                            }
                        }
                    }

                    // ✅ ORDONNANCEMENT DES CALQUES
                    overlays.add(measureTapOverlay)
                    overlays.add(measureOverlay)
                    overlays.add(tripOverlay)
                    overlays.add(searchBoundaryOverlay)
                    overlays.add(macroOverlay) // <-- Calque macro au fond
                    overlays.add(signalQuestCoverageOverlay)
                    overlays.add(fhLinksOverlay)
                    overlays.add(radioOverlay)
                    overlays.add(zoomedOutAzimuthsOverlay) // <-- Azimuts batchés avec LOD en dézoom
                    overlays.add(markersOverlay) // <-- Calque micro au milieu
                    overlays.add(fhUnclusteredOverlay) // <-- Antennes liées par FH non clusterisées
                    overlays.add(sitePhotoOverlay) // <-- Miniatures des photos SignalQuest des sites
                    overlays.add(speedtestOverlay) // <-- Miniatures des speedtests géolocalisés
                    overlays.add(locationOverlay) // <-- Curseur devant

                    // Ajouté en dernier : les calques reçoivent les gestes dans l'ordre inverse du
                    // dessin, la rotation voit donc le pincement avant que quiconque puisse l'avaler.
                    val rotationOverlay = MapRotationGestureOverlay(this) { orientation ->
                        mapOrientationState.floatValue = orientation
                        // Le doigt reprend la main : l'alignement automatique se coupe, sinon le
                        // capteur ramènerait la carte sur le cap à l'image suivante.
                        if (AppConfig.mapFollowOrientation.value) {
                            AppConfig.mapFollowOrientation.value = false
                            prefs.edit().putBoolean(AppConfig.PREF_MAP_FOLLOW_ORIENTATION, false).apply()
                        }
                    }
                    rotationOverlay.isEnabled = AppConfig.mapRotationEnabled.value
                    overlays.add(rotationOverlay)

                    locationOverlayRef = locationOverlay
                    rotationOverlayRef = rotationOverlay

                    var lastRadius = 250
                    var lastLoadedViewport: MapViewportSnapshot? = null
                    fun performViewportReload() {
                        val snapshot = visibleViewportSnapshot()
                        currentZoom = snapshot.zoom
                        currentLat = snapshot.centerLat

                        val targetRadius = MapClusterStrengthProfile.nearbyRadiusPx(
                            zoom = snapshot.zoom,
                            strength = AppConfig.mapClusterStrength.intValue
                        )
                        if (targetRadius != lastRadius) {
                            lastRadius = targetRadius
                            markersOverlay.setRadius(targetRadius)
                            markersOverlay.invalidate()
                            mapViewRef?.invalidate()
                        }

                        if (lastLoadedViewport?.isCloseTo(snapshot) == true) {
                            return
                        }
                        lastLoadedViewport = snapshot
                        this@apply.loadVisibleAntennas(viewModel)
                        this@apply.loadVisibleSignalQuestCoverage(viewModel, canUseSignalQuestCoverage)
                    }
                    reloadOsmdroidViewport = {
                        if (!latestIsMapLibreShown) {
                            searchJob?.cancel()
                            performViewportReload()
                        }
                    }
                    addMapListener(object : MapListener {
                        override fun onScroll(event: ScrollEvent?): Boolean {
                            mapViewportTick++
                            // La poursuite GPS garde le controle pendant les scrolls generes par le suivi.
                            val center = mapCenter
                            if (center != null) {
                                lastStableMapCenter = GeoPoint(center.latitude, center.longitude)
                            }
                            updateInfo()
                            return true
                        }
                        override fun onZoom(event: ZoomEvent?): Boolean {
                            mapViewportTick++
                            val center = mapCenter
                            if (center != null) {
                                lastStableMapCenter = GeoPoint(center.latitude, center.longitude)
                            }
                            updateInfo(isZoom = true)
                            return true
                        }
                        private fun updateInfo(isZoom: Boolean = false) {
                            // Ne pas relancer de rechargement d'antennes pendant un survol caméra
                            // ni quand la vue osmdroid est masquée derrière MapLibre.
                            if (mapSwoopActive || latestIsMapLibreShown) return
                            // ✅ 1. MISE À JOUR INSTANTANÉE POUR L'ÉCHELLE (Avant le delay !)
                            // ✅ 2. LE RESTE DU CALCUL AVEC SON PETIT DÉLAI ANTI-LAG
                            searchJob?.cancel()
                            searchJob = scope.launch {
                                val debounceMs = if (isZoom) 240L.coerceAtLeast(PowerProfile.mapReloadDebounceMs) else PowerProfile.mapReloadDebounceMs
                                delay(debounceMs)
                                performViewportReload()
                            }
                        }
                    })
                    post {
                        val snapshot = visibleViewportSnapshot()
                        lastLoadedViewport = snapshot
                        currentZoom = snapshot.zoom
                        currentLat = snapshot.centerLat
                        this@apply.loadVisibleAntennas(viewModel)
                        this@apply.loadVisibleSignalQuestCoverage(viewModel, canUseSignalQuestCoverage)
                    }
                    mapViewRef = this
                }
            },
            update = { map ->
                var shouldInvalidateMap = false

                // Mode faible conso (Éco+) : coupe le téléchargement de tuiles (rendu cache/offline uniquement).
                map.setUseDataConnection(!PowerProfile.mapTilesOfflineOnly)

                // Mise à jour de la boussole assurée hors composition via LaunchedEffect(locationOverlayRef)
                (locationOverlayRef as? CustomLocationOverlay)?.let { overlay ->
                    if (overlay.showLocationMarker != showLocationMarker) {
                        overlay.showLocationMarker = showLocationMarker
                        shouldInvalidateMap = true
                    }
                    // Quand le lissage prend la main, le calque se tait : c'est la couche fluide qui
                    // peint le repère, et le suivi de position est piloté image par image.
                    if (overlay.smoothRenderingActive != smoothLocationEnabled) {
                        overlay.smoothRenderingActive = smoothLocationEnabled
                        shouldInvalidateMap = true
                    }
                }

                // --- Orientation de la carte ---------------------------------------------------
                // L'alignement sur le cap est piloté image par image, hors composition (voir plus
                // bas) : le suivre ici reviendrait à ne tourner la carte qu'aux recompositions,
                // donc par paliers.
                rotationOverlayRef?.isEnabled = mapRotationEnabled
                if (tripMode != TRIP_MODE_FOLLOW &&
                    !followOrientation &&
                    !mapRotationEnabled &&
                    map.mapOrientation % 360f != 0f
                ) {
                    // Hors suivi de trajet, plus aucun moyen de la redresser à la main : on remet
                    // le nord en haut. Le suivi de trajet possède sa propre rotation de navigation.
                    map.applyOrientation(0f)
                    mapOrientationState.floatValue = 0f
                }

                // 🗺️ LOGIQUE HORS-LIGNE
                if (effectiveProvider == 4) {
                    if (mapFiles.isNotEmpty()) {
                        if (map.tileProvider !is MapsForgeTileProvider) {

                            // On tente de charger le magnifique thème Elevate
                            runCatching {
                                val renderTheme = try {
                                AssetsRenderTheme(context.assets, "themes/", "freizeitkarte-v5.xml")
                            } catch (e: Exception) {
                                // S'il manque, on repasse sur le thème par défaut pour ne pas planter
                                InternalRenderTheme.OSMARENDER
                            }

                            val forgeSource = MapsForgeTileSource.createFromFiles(
                                mapFiles,
                                renderTheme,
                                "geotower_internal_theme"
                            )
                            val forgeProvider = MapsForgeTileProvider(
                                org.osmdroid.tileprovider.util.SimpleRegisterReceiver(context),
                                forgeSource,
                                null
                            )
                                map.tileProvider = forgeProvider
                                shouldInvalidateMap = true
                            }.onFailure {
                                mapFiles = emptyArray()
                                effectiveProvider = 1
                                AppConfig.mapProvider.value = 1
                                prefs.edit().putInt("map_provider", 1).apply()
                                if (map.tileProvider is MapsForgeTileProvider) {
                                    runCatching { (map.tileProvider as? MapsForgeTileProvider)?.detach() }
                                    map.tileProvider = PersistentMapTileProvider(context, MapUtils.OSM_Source)
                                    shouldInvalidateMap = true
                                }
                                runCatching {
                                    map.setTileSource(MapUtils.OSM_Source)
                                    shouldInvalidateMap = true
                                }
                                map.loadVisibleAntennas(viewModel)
                            }
                        }
                    } else {
                        effectiveProvider = 1
                        AppConfig.mapProvider.value = 1
                        prefs.edit().putInt("map_provider", 1).apply()
                        if (map.tileProvider is MapsForgeTileProvider) {
                            runCatching { (map.tileProvider as? MapsForgeTileProvider)?.detach() }
                            val newSource = if (ignStyle == 2) MapUtils.EsriSource.SATELLITE else MapUtils.OSM_Source
                            map.tileProvider = PersistentMapTileProvider(context, newSource)
                            map.setTileSource(newSource)
                            shouldInvalidateMap = true
                        }
                        map.loadVisibleAntennas(viewModel)
                    }
                } else {
                    // 🌐 LOGIQUE EN LIGNE
                    // ⚠️ ATTENTION : on utilise bien "effectiveProvider" ici !
                    val newSource = when (effectiveProvider) {
                        1 -> if (ignStyle == 2) MapUtils.EsriSource.SATELLITE else MapUtils.OSM_Source
                        3 -> org.osmdroid.tileprovider.tilesource.TileSourceFactory.OpenTopo
                        else -> if (ignStyle == 2) MapUtils.IgnSource.SATELLITE else MapUtils.IgnSource.PLAN_IGN
                    }

                    if (map.tileProvider is MapsForgeTileProvider) {
                        runCatching { (map.tileProvider as? MapsForgeTileProvider)?.detach() }
                        map.tileProvider = PersistentMapTileProvider(context, newSource)
                        shouldInvalidateMap = true
                    }

                    if (map.tileProvider.tileSource.name() != newSource.name()) {
                        map.setTileSource(newSource)
                        shouldInvalidateMap = true
                    }
                }

                if (lastTilesColorFilterMap[0] !== map || lastTilesColorFilterInverted[0] != shouldInvertColors) {
                    map.overlayManager.tilesOverlay.setColorFilter(if (shouldInvertColors) MapUtils.getInvertFilter() else null)
                    lastTilesColorFilterMap[0] = map
                    lastTilesColorFilterInverted[0] = shouldInvertColors
                    shouldInvalidateMap = true
                }

                if (shouldInvalidateMap) {
                    map.invalidate()
                }
            }
        )

        // --- Vue carte MapLibre (3D ou 2D hybride) ---
        if (isMapLibreShown) {
            val userLoc = myCurrentLoc ?: locationOverlayRef?.myLocation
            val showUserOnMap = showLocationMarker || tripMode == TRIP_MODE_FOLLOW
            MapLibreMapView(
                centerLat = map3dLat,
                centerLon = map3dLon,
                zoom = map3dZoom,
                bearing = map3dBearing,
                userLatitude = if (showUserOnMap) userLoc?.latitude else null,
                userLongitude = if (showUserOnMap) userLoc?.longitude else null,
                userHeading = { azimuthState.floatValue },
                primaryColorInt = safePrimaryColor,
                antennas = filteredAntennas,
                sitesHs = sitesHs,
                clusterStrength = clusterStrength,
                satelliteMarkerContrast = satelliteMarkerContrast || is3dDark,
                radioMarkers = radioMarkers,
                fhLinks = fhLinks,
                signalQuestCoveragePoints = signalQuestCoveragePoints,
                speedtestEntries = if (showSpeedtestMapMarkers) speedtestEntries else emptyList(),
                sitePhotoMarkers = remember(featureFlags, showSitePhotoMapMarkers, filteredAntennas, sitePhotoMarkers) {
                    visibleSitePhotoMarkersForMap(featureFlags, showSitePhotoMapMarkers, filteredAntennas, sitePhotoMarkers)
                },
                recenterTrigger = map3dRecenterTrigger,
                panTrigger = map3dPanTrigger,
                viewportReloadTrigger = map3dViewportReloadTrigger,
                styleUri = effectiveMapLibreStyleUri,
                tripPlan = plannerPlan,
                tripApproachPoints = plannerApproachPoints,
                tripApproachRouted = plannerApproachRouted,
                tripProgress = tripProgress,
                tripMode = tripMode,
                navCameraLocked = navCameraLocked,
                followUserLocation = isTrackingActive,
                rotationEnabled = mapRotationEnabled,
                followOrientation = followOrientation,
                isFlat2D = !is3DMode,
                smoothLocationEngine = if (smoothLocationEnabled) smoothEngine else null,
                smoothWakeChannel = if (smoothLocationEnabled) smoothWakeChannel else null,
                searchBoundaryPolygons = remember(searchBoundaryPolygons) {
                    searchBoundaryPolygons.orEmpty().map { poly -> poly.map { pt -> pt.latitude to pt.longitude } }
                },
                frameBounds = map3dFrameBounds,
                frameBoundsTrigger = map3dFrameBoundsTrigger,
                focusHighlightTarget = focusHighlightTarget,
                focusHighlightTrigger = focusHighlightTrigger,
                isMeasuringMode = isMeasuringMode,
                measureSegments = remember(
                    isMeasuringMode,
                    measuredVertices,
                    measuredLinkedToPrev,
                    measuredLoopClosed,
                    measuredSites,
                    myCurrentLoc,
                    measureRoutes
                ) {
                    buildMeasure3DSegments(
                        isMeasuringMode = isMeasuringMode,
                        measuredVertices = measuredVertices,
                        measuredLinkedToPrev = measuredLinkedToPrev,
                        measuredLoopClosed = measuredLoopClosed,
                        measuredSites = measuredSites,
                        myLoc = myCurrentLoc ?: locationOverlayRef?.myLocation,
                        profile = measureRouteProfile(),
                        routeOpt = AppConfig.routeOptimization(),
                        measureRoutes = measureRoutes
                    )
                },
                measurePoints = remember(
                    isMeasuringMode,
                    measuredVertices,
                    myCurrentLoc,
                    measuredLoopClosed
                ) {
                    buildMeasure3DPoints(
                        isMeasuringMode = isMeasuringMode,
                        measuredVertices = measuredVertices,
                        myLoc = myCurrentLoc ?: locationOverlayRef?.myLocation,
                        anchorReady = !measuredLoopClosed && isMeasureLoopClosable()
                    )
                },
                onMeasurePointClick = { index ->
                    if (index == 0 && !measuredLoopClosed && isMeasureLoopClosable()) {
                        toggleMeasureLoop()
                    } else {
                        removeMeasureVertex(index, AppConfig.measureReconnectOnDelete.value)
                    }
                    mapViewRef?.let { refreshMeasureLayers(it) }
                },
                onMeasureSegmentClick = { toIndex ->
                    when {
                        toIndex >= 0 -> deleteMeasureSegment(toIndex)
                        toIndex == -1 -> measuredLoopClosed = false
                        else -> measuredSites.keys.elementAtOrNull(-2 - toIndex)?.let { measuredSites.remove(it) }
                    }
                    mapViewRef?.let { refreshMeasureLayers(it) }
                },
                onStepClick = { stepIndex ->
                    if (tripMode != TRIP_MODE_VIEW) {
                        plannerStepMenuIndex = stepIndex
                    }
                },
                onFhLinkClick = { link ->
                    selectedFhLink = link
                },
                onSignalQuestCoverageClick = { pt ->
                    selectedCoveragePoint = pt
                },
                onSpeedtestClick = { entry ->
                    navController.navigate("speedtests/${android.net.Uri.encode(entry.id)}") {
                        launchSingleTop = true
                    }
                },
                onSitePhotoClick = { marker ->
                    handleSupportTapFromMap(mapViewRef, marker.siteAntennas)
                },
                onMapClick = { lat, lon ->
                    if (plannerPlan != null && tripMode == TRIP_MODE_EDIT) {
                        addTripStep(lat, lon, "", TripStep.KIND_MANUAL)
                        mapViewRef?.let { refreshTripLayers(it) }
                    } else if (isMeasuringMode) {
                        val myLoc = myCurrentLoc ?: locationOverlayRef?.myLocation
                        val tappedOnMyLocation = myLoc != null &&
                            GeoPoint(lat, lon).distanceToAsDouble(myLoc) <= 25.0
                        if (tappedOnMyLocation) {
                            addMeasureVertex(MeasureVertex.CurrentLocation)
                        } else {
                            addMeasureVertex(MeasureVertex.Fixed(GeoPoint(lat, lon)))
                        }
                        mapViewRef?.let { refreshMeasureLayers(it) }
                    }
                },
                onUserInteraction = {
                    isTrackingActive = false
                    if (tripMode == TRIP_MODE_FOLLOW) {
                        navCameraLocked = false
                    }
                },
                onRotationGesture = {
                    if (AppConfig.mapFollowOrientation.value) {
                        setFollowOrientation(false)
                    }
                },
                onCameraChange = { lat, lon, zoom, bearing ->
                    map3dLat = lat
                    map3dLon = lon
                    map3dZoom = zoom
                    map3dBearing = bearing
                    val osmZoom = zoom + mapLibreZoomOffset
                    currentLat = lat
                    currentZoom = osmZoom
                    mapOrientationState.floatValue = bearing
                },
                onViewportChanged = { zoom, latNorth, lonEast, latSouth, lonWest ->
                    if (plannedTripId.isNullOrBlank()) {
                        prefs.edit()
                            .putFloat("last_map_lat", map3dLat.toFloat())
                            .putFloat("last_map_lon", map3dLon.toFloat())
                            .putFloat("last_map_zoom", zoom.toFloat())
                            .apply()
                    }
                    viewModel.loadAntennasInBox(
                        zoom = zoom,
                        latNorth = latNorth,
                        lonEast = lonEast,
                        latSouth = latSouth,
                        lonWest = lonWest
                    )
                    if (canUseSignalQuestCoverage) {
                        viewModel.loadSignalQuestCoveragePointsInBox(
                            zoom = zoom,
                            latNorth = latNorth,
                            lonEast = lonEast,
                            latSouth = latSouth,
                            lonWest = lonWest
                        )
                    }
                },
                onSiteClick = { site ->
                    if (plannerPlan != null && tripMode == TRIP_MODE_EDIT) {
                        addTripStep(
                            latitude = site.latitude,
                            longitude = site.longitude,
                            label = site.operateur.orEmpty(),
                            kind = TripStep.KIND_SITE,
                            supportId = site.idAnfr
                        )
                        mapViewRef?.let { refreshTripLayers(it) }
                    } else if (isMeasuringMode) {
                        addMeasureVertex(MeasureVertex.Fixed(GeoPoint(site.latitude, site.longitude)))
                        mapViewRef?.let { refreshMeasureLayers(it) }
                    } else {
                        val siteAntennas = filteredAntennas.filter {
                            !it.idAnfr.startsWith("CLUSTER_") && it.physicalSiteKey() == site.physicalSiteKey()
                        }.ifEmpty { listOf(site) }
                        handleSupportTapFromMap(mapViewRef, siteAntennas)
                    }
                },
                onSiteLongClick = { site ->
                    if (plannerPlan == null && !isMeasuringMode) {
                        val siteKey = site.physicalSiteKey()
                        val siteAntennas = filteredAntennas.filter {
                            !it.idAnfr.startsWith("CLUSTER_") && it.physicalSiteKey() == siteKey
                        }
                        val coLocatedRadio = radioMarkers.filter {
                            !it.isCluster && it.physicalSiteKey() == siteKey
                        }
                        val choices = (HiddenSitesStore.recordsFor(siteAntennas) +
                            HiddenSitesStore.recordsForRadio(context, coLocatedRadio))
                            .distinctBy { "${it.physicalSiteKey}|${it.operatorKey}" }
                        if (choices.isNotEmpty()) {
                            hideSiteChoices = choices
                        }
                    }
                },
                onRadioSiteClick = { marker ->
                    handleRadioSiteClick(
                        marker = marker,
                        context = context,
                        isEditingTrip = plannerPlan != null && tripMode == TRIP_MODE_EDIT,
                        isMeasuringMode = isMeasuringMode,
                        mapViewRef = mapViewRef,
                        onAddTripStep = { lat, lon, label ->
                            addTripStep(latitude = lat, longitude = lon, label = label, kind = TripStep.KIND_SITE)
                            mapViewRef?.let { refreshTripLayers(it) }
                        },
                        onAddMeasureVertex = { lat, lon ->
                            addMeasureVertex(MeasureVertex.Fixed(GeoPoint(lat, lon)))
                            mapViewRef?.let { refreshMeasureLayers(it) }
                        },
                        onOpenDetail = { openRadioSupportDetailFromMap(mapViewRef, marker) }
                    )
                },
                onRadioSiteLongClick = { marker ->
                    if (plannerPlan == null && !isMeasuringMode && !marker.isCluster) {
                        val matchingRadio = radioMarkers.filter { candidate ->
                            !candidate.isCluster && if (marker.supportId.isNotBlank()) {
                                candidate.supportId == marker.supportId
                            } else {
                                candidate.physicalSiteKey() == marker.physicalSiteKey()
                            }
                        }.ifEmpty { listOf(marker) }
                        val choices = HiddenSitesStore.recordsForRadio(context, matchingRadio)
                        if (choices.isNotEmpty()) {
                            hideSiteChoices = choices
                        }
                    }
                },
                onMapLibreReady = { mapLibreMapRef = it },
                useTextureMode = onCloseSplitScreen != null,
                splitRightFraction = splitRightFraction,
                targetSplitRightFraction = targetSplitRightFraction,
                modifier = Modifier.fillMaxSize()
            )
        }
        }

        androidx.compose.runtime.CompositionLocalProvider(
            fr.geotower.ui.components.LocalLiquidGlassBackdrop provides mapLocalBackdrop
        ) {
        // --- Alignement de la carte sur le cap de l'appareil ------------------------------------
        // Piloté image par image, et à partir du cap déjà lissé du capteur plutôt que de l'état
        // d'interface : ce dernier est bridé en cadence pour ne pas rejouer l'écran à chaque
        // relevé, et faire tourner la carte à ce rythme la faisait avancer par paliers.
        MapFollowOrientationEffect(
            followOrientation = followOrientation,
            mapViewRef = mapViewRef,
            continuousAzimuth = continuousAzimuth,
            mapOrientationState = mapOrientationState
        )

        if (isPlannerMode && tripMode != TRIP_MODE_FOLLOW && tripFlowArrows.isNotEmpty()) {
            TripFlowChevronsOverlay(
                isMapLibreShown = isMapLibreShown,
                mapViewRef = mapViewRef,
                mapOrientation = { mapOrientationState.floatValue },
                mapViewportTick = { mapViewportTick },
                tripFlowArrows = tripFlowArrows
            )
        }

        // --- Couche de rendu fluide du repère de position ---------------------------------------
        // Le repère est peint ICI, au-dessus de la MapView, et non dans un calque osmdroid : un
        // calque imposerait de réinvalider toute la carte — donc de redessiner les milliers de
        // marqueurs d'antennes — à chaque image, alors que cette couche ne repeint qu'un rond.
        if (smoothLocationEnabled && !isMapLibreShown) {
            SmoothLocationMarkerOverlay(
                markerPainter = locationMarkerPainter,
                smoothFrameTick = { smoothFrameTick },
                onIncrementSmoothFrameTick = { smoothFrameTick++ },
                mapOrientation = { mapOrientationState.floatValue },
                mapViewportTick = { mapViewportTick },
                tripMode = tripMode,
                showLocationMarker = showLocationMarker,
                mapViewRef = mapViewRef,
                smoothEngine = smoothEngine,
                navCameraLocked = navCameraLocked,
                mapSwoopActive = mapSwoopActive,
                navAnchorInMapOrNull = { navAnchorInMapOrNull(it) },
                navEffectiveHeading = { navEffectiveHeading() },
                azimuth = { azimuthState.floatValue },
                smoothWakeChannel = smoothWakeChannel,
                applyNavigationCamera = { map, lat, lon, snap, recenter ->
                    applyNavigationCamera(
                        map = map,
                        latitude = lat,
                        longitude = lon,
                        snapOrientation = snap,
                        recenter = recenter
                    )
                },
                isTrackingActive = isTrackingActive
            )
        }

        /**
         * Cadre la carte sur un département / une région et n'y laisse que ses sites. Le filtre
         * lui-même est posé par [applyCurrentAdminAreaFilter], que le changement d'état déclenche —
         * de la plus petite collectivité à la plus grande région, sans plafond : c'est le
         * chargement par zone visible qui borne le travail, plus la taille de la zone.
         */
        fun applyAdminAreaSearch(area: FrenchAdminAreas.Area, extent: AdminAreaExtent) {
            searchBoundaryOverlay.items.clear()

            setCurrentAdminAreaSearch(
                area,
                SearchAreaBounds(
                    latNorth = extent.latNorth,
                    lonEast = extent.lonEast,
                    latSouth = extent.latSouth,
                    lonWest = extent.lonWest
                )
            )
            showCityStatsPopup = true

            releaseLocationFollowForSearch()
            frameMapForSearch(
                latNorth = extent.latNorth,
                lonEast = extent.lonEast,
                latSouth = extent.latSouth,
                lonWest = extent.lonWest
            )
        }

        /**
         * Cadre la carte sur une zone géocodée (ville, adresse, département nommé) et pose son
         * contour, comme la validation au clavier l'a toujours fait.
         *
         * [fallbackInseeCode] est le repli d'une suggestion de commune : quand le géocodeur ne
         * répond pas — pas de réseau, fournisseur coupé — on cadre sur l'emprise de ses stations,
         * connue en base. Sans contour, donc sans découpe des sites ni encart de statistiques, mais
         * la carte va au bon endroit au lieu de ne rien faire.
         */
        suspend fun frameGeocodedArea(
            locationQuery: String,
            fallbackInseeCode: String? = null,
            fallbackAdminArea: FrenchAdminAreas.Area? = null
        ) {
            val nominatimArea = NominatimApi.searchArea(locationQuery)
            if (nominatimArea != null) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    mapViewRef?.let { map ->
                        val searchBounds = SearchAreaBounds(
                            latNorth = nominatimArea.latNorth,
                            lonEast = nominatimArea.lonEast,
                            latSouth = nominatimArea.latSouth,
                            lonWest = nominatimArea.lonWest
                        )
                        val searchPolygons = nominatimArea.polygons.map { polygon ->
                            polygon.map { point -> GeoPoint(point.latitude, point.longitude) }
                        }

                        if (fallbackAdminArea != null) {
                            setCurrentAdminAreaSearch(fallbackAdminArea, searchBounds)
                            mapViewRef?.let { refreshSearchBoundaryOverlay(it, searchPolygons.takeIf { p -> p.isNotEmpty() }) }
                            showCityStatsPopup = true
                        } else if (searchPolygons.isNotEmpty()) {
                            setCurrentCitySearch(searchBounds, searchPolygons, fallbackInseeCode)
                            mapViewRef?.let { refreshSearchBoundaryOverlay(it, searchPolygons) }
                            loadCurrentCitySearchIfNeeded(force = true)
                            showCityStatsPopup = true
                        } else {
                            setCurrentCitySearch(null, null)
                            mapViewRef?.let { refreshSearchBoundaryOverlay(it, null) }
                        }

                        releaseLocationFollowForSearch()
                        frameMapForSearch(
                            latNorth = nominatimArea.latNorth,
                            lonEast = nominatimArea.lonEast,
                            latSouth = nominatimArea.latSouth,
                            lonWest = nominatimArea.lonWest
                        )
                    }
                }
                return
            }

            val communeExtent = fallbackInseeCode?.let { viewModel.findCommuneExtent(it) }
            if (communeExtent != null) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    setCurrentCitySearch(null, null, fallbackInseeCode)
                    mapViewRef?.let { refreshSearchBoundaryOverlay(it, null) }
                    releaseLocationFollowForSearch()
                    frameMapForSearch(
                        latNorth = communeExtent.latNorth,
                        lonEast = communeExtent.lonEast,
                        latSouth = communeExtent.latSouth,
                        lonWest = communeExtent.lonWest
                    )
                }
                return
            }

            try {
                val geocoder = android.location.Geocoder(context)
                @Suppress("DEPRECATION")
                val results = geocoder.getFromLocationName(locationQuery, 1)

                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    if (!results.isNullOrEmpty()) {
                        val addr = results[0]
                        if (GeoTowerDataCoverage.isKnownUnsupportedCountryCode(addr.countryCode)) {
                            Toast.makeText(context, txtSearchDataUnavailable, Toast.LENGTH_LONG).show()
                            return@withContext
                        }
                        setCurrentCitySearch(null, null, null)
                        searchBoundaryOverlay.items.clear()
                        releaseLocationFollowForSearch()
                        centerMapForSearch(addr.latitude, addr.longitude, 15.0)
                    } else {
                        Toast.makeText(context, txtLocationNotFound, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    Toast.makeText(context, txtNetworkErrorSearch, Toast.LENGTH_SHORT).show()
                }
            }
        }

        fun performSearch(query: String) {
            val cleanQuery = query.trim()
            val isHashSearch = cleanQuery.startsWith("#")
            val idSearchQuery = if (isHashSearch) cleanQuery.removePrefix("#").trim() else cleanQuery
            // Saisie validée : la liste de suggestions se referme et ne se rouvrira pas sur ce
            // texte, sans quoi elle recouvrirait le résultat qu'on vient de cadrer.
            submittedSearchQuery = cleanQuery
            searchSuggestions = emptyList()
            if (cleanQuery.isBlank()) {
                restoreOperatorSearchSelection()
                return
            }

            if (isHashSearch) {
                restoreOperatorSearchSelection()
                val foundSite = antennas.find { it.idAnfr == idSearchQuery }
                if (foundSite != null) {
                    releaseLocationFollowForSearch()
                    centerMapForSearch(foundSite.latitude, foundSite.longitude, 18.0, highlightSite = true)
                    return
                }

                scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    val globalSite = if (idSearchQuery.isNotEmpty()) viewModel.searchSiteById(idSearchQuery) else null
                    val radioSite = if (globalSite == null && idSearchQuery.isNotEmpty()) viewModel.searchRadioSiteById(idSearchQuery) else null

                    if (globalSite != null) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            releaseLocationFollowForSearch()
                            centerMapForSearch(globalSite.latitude, globalSite.longitude, 18.0, highlightSite = true)
                        }
                    } else if (radioSite != null) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            releaseLocationFollowForSearch()
                            centerMapForSearch(radioSite.latitude, radioSite.longitude, 18.0, highlightSite = true)
                        }
                    } else {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            Toast.makeText(context, resources.getString(R.string.map_site_not_in_area, cleanQuery), Toast.LENGTH_LONG).show()
                        }
                    }
                }
                return
            }

            val searchedOperatorKeys = parseOperatorSearchKeys(cleanQuery)
            if (searchedOperatorKeys.isNotEmpty()) {
                applyOperatorSearchSelection(searchedOperatorKeys.toSet())
                return
            }
            restoreOperatorSearchSelection()

            // 1. Recherche Rapide Locale (si l'antenne est déjà affichée à l'écran)
            val foundSite = antennas.find { it.idAnfr == cleanQuery }
            if (foundSite != null) {
                releaseLocationFollowForSearch()
                centerMapForSearch(foundSite.latitude, foundSite.longitude, 18.0, highlightSite = true)
                return
            }

            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                // 2. Département / région / province (« 35 », « Ille-et-Vilaine », « region:Occitanie », « QC ») :
                // avant la recherche d'ID, sinon un code d'outre-mer comme « 974 » partirait en
                // « id_anfr LIKE %974% » et tomberait sur un site quelconque.
                val isCanadaDb = fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value == fr.geotower.data.db.DatabaseCountry.CA
                val adminArea = if (isCanadaDb) {
                    fr.geotower.utils.CanadaAdminAreas.match(cleanQuery)
                } else {
                    FrenchAdminAreas.match(cleanQuery)
                }
                if (adminArea != null) {
                    val extent = viewModel.findAdminAreaExtent(adminArea.departmentCodes)
                    if (extent != null) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            applyAdminAreaSearch(adminArea, extent)
                        }
                        return@launch
                    }
                }

                // Sans base locale (repli API live), la zone reste cadrable en ligne : on y va avec
                // son nom complet, un code nu comme « 35 » ne voudrait rien dire pour un géocodeur.
                val locationQuery = adminArea?.let {
                    val countryLabel = if (it.kind == FrenchAdminAreas.Kind.PROVINCE) "Canada" else "France"
                    "${it.name}, $countryLabel"
                } ?: cleanQuery

                // 3. ✅ Recherche Globale d'ID ou Site (Base mobile ou base radio annexe)
                val hasDigits = cleanQuery.any { it.isDigit() }
                if (adminArea == null && (hasDigits || cleanQuery.length >= 3)) {
                    val globalSite = if (hasDigits && cleanQuery.length >= 3) viewModel.searchSiteById(cleanQuery) else null
                    val radioSite = if (globalSite == null && cleanQuery.length >= 2) viewModel.searchRadioSiteById(cleanQuery) else null

                    if (globalSite != null) {
                        // On a trouvé le site mobile ! On déplace la caméra.
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            releaseLocationFollowForSearch()
                            centerMapForSearch(globalSite.latitude, globalSite.longitude, 18.0, highlightSite = true)
                        }
                        return@launch // On arrête ici, pas besoin de chercher une ville

                    } else if (radioSite != null) {
                        // On a trouvé le site radio annexe ! On déplace la caméra.
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            releaseLocationFollowForSearch()
                            centerMapForSearch(radioSite.latitude, radioSite.longitude, 18.0, highlightSite = true)
                        }
                        return@launch

                    } else if (cleanQuery.all { it.isDigit() }) {
                        // Si l'utilisateur n'a tapé QUE des chiffres et qu'on n'a rien trouvé en base,
                        // inutile d'aller chercher sur internet (Nominatim).
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            Toast.makeText(context, resources.getString(R.string.map_site_not_in_area, cleanQuery), Toast.LENGTH_LONG).show()
                        }
                        return@launch
                    }
                }

                // 4. Recherche de Ville / Adresse via internet (Nominatim), puis géocodeur système.
                val typedCommune = if (adminArea == null && !cleanQuery.contains(",")) {
                    viewModel.searchCommuneSuggestions(cleanQuery, limit = 1).firstOrNull()
                } else {
                    null
                }
                frameGeocodedArea(
                    locationQuery,
                    fallbackInseeCode = typedCommune?.codeInsee,
                    fallbackAdminArea = adminArea
                )
            }
        }

        /**
         * Applique une suggestion choisie sous la barre de recherche.
         *
         * Chaque forme rejoue exactement ce que [performSearch] aurait fait de cette saisie — le
         * gain est de sauter l'ambiguïté, pas d'ouvrir un autre chemin. La barre est mise à jour
         * avec l'intitulé retenu, et cette valeur est retenue comme « déjà cherchée » pour que la
         * liste ne se rouvre pas par-dessus le résultat.
         */
        fun applySearchSuggestion(suggestion: MapSearchSuggestion) {
            focusManager.clearFocus()
            searchSuggestions = emptyList()

            fun submit(query: String) {
                searchQuery = query
                submittedSearchQuery = query
            }

            when (suggestion) {
                is MapSearchSuggestion.Operator -> {
                    submit(suggestion.spec.label)
                    applyOperatorSearchSelection(setOf(suggestion.spec.key))
                }

                is MapSearchSuggestion.Site -> {
                    submit(suggestion.site.idAnfr)
                    restoreOperatorSearchSelection()
                    releaseLocationFollowForSearch()
                    centerMapForSearch(suggestion.site.latitude, suggestion.site.longitude, 18.0, highlightSite = true)
                }

                is MapSearchSuggestion.RadioSite -> {
                    submit(suggestion.marker.actorLabel?.takeIf { it.isNotBlank() }
                        ?: suggestion.marker.stationId.takeIf { it.isNotBlank() }
                        ?: suggestion.marker.supportId)
                    restoreOperatorSearchSelection()
                    releaseLocationFollowForSearch()
                    centerMapForSearch(suggestion.marker.latitude, suggestion.marker.longitude, 18.0, highlightSite = true)
                }

                is MapSearchSuggestion.AdminArea -> {
                    submit(suggestion.area.name)
                    restoreOperatorSearchSelection()
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        val extent = viewModel.findAdminAreaExtent(suggestion.area.departmentCodes)
                        if (extent != null) {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                applyAdminAreaSearch(suggestion.area, extent)
                            }
                        } else {
                            // Sans base locale (repli API live), la zone reste cadrable en ligne.
                            frameGeocodedArea(
                                "${suggestion.area.name}, France",
                                fallbackAdminArea = suggestion.area
                            )
                        }
                    }
                }

                is MapSearchSuggestion.Commune -> {
                    submit(suggestion.name)
                    restoreOperatorSearchSelection()
                    // Le département lève l'ambiguïté des homonymes, nombreux en France : sans lui,
                    // le géocodeur choisirait pour nous une autre commune que celle proposée.
                    val locationQuery = listOfNotNull(
                        suggestion.name,
                        suggestion.departmentName,
                        "France"
                    ).joinToString(", ")
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        frameGeocodedArea(locationQuery, fallbackInseeCode = suggestion.codeInsee)
                    }
                }
            }
        }

        var boxTopInRootPx by remember { mutableStateOf<Float?>(null) }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth((1f - splitRightFraction).coerceIn(0.1f, 1f))
                .fillMaxHeight()
                .onGloballyPositioned { boxTopInRootPx = it.positionInRoot().y }
        ) {
        val containerMaxWidth = maxWidth
        val containerMaxHeight = maxHeight
        // ✅ 1. OUVRE LA CONDITION ICI POUR PROTÉGER TA VRAIE INTERFACE
        val isLandscapeLayout = containerMaxWidth > containerMaxHeight ||
            configuration.screenWidthDp > configuration.screenHeightDp

        // Dès que la hauteur disponible est inférieure à 640dp (paysage téléphone ou fenêtre
        // scindée), une toolbox verticale dépliée ne tient pas sans recouvrir le filtre haut-droit
        // ni pousser la boussole compacte hors de l'écran : on déplie donc vers la gauche.
        val toolboxExpandsLeft = containerMaxHeight < 640.dp

        var toolboxBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
        var searchBarBandTopPx by remember { mutableStateOf<Float?>(null) }
        var searchBarBandBottomPx by remember { mutableStateOf<Float?>(null) }
        val uploadBannerBottom = fr.geotower.ui.components.LocalGeoTowerUploadBannerBottom.current
        val mapHeaderBaseTop = sizing.spacing(48.dp)
        val uploadBannerShift by animateDpAsState(
            targetValue = if (uploadBannerBottom > 0.dp) {
                (uploadBannerBottom + sizing.spacing(16.dp) - mapHeaderBaseTop).coerceAtLeast(0.dp)
            } else {
                0.dp
            },
            label = "uploadBannerShift"
        )

        if (!isUltraCompact) {
            // Repère permanent de la bande verticale de la barre de recherche : on évite ainsi
            // de mesurer la barre elle-même (qui ne s'affiche qu'à l'ouverture) et on évite toute
            // oscillation quand on réduit sa largeur pour laisser la place à la toolbox.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = sizing.spacing(110.dp) + uploadBannerShift)
                    .width(0.dp)
                    .height(mapSearchBarHeight)
                    .onGloballyPositioned { coordinates ->
                        val top = coordinates.positionInRoot().y
                        searchBarBandTopPx = top
                        searchBarBandBottomPx = top + coordinates.size.height
                    }
            )
            val toolboxOverlapsSearchBand = showToolbox &&
                !toolboxExpandsLeft &&
                !isPlannerMode &&
                !isComparatorSelectionMode &&
                searchBarBandTopPx != null &&
                searchBarBandBottomPx != null &&
                toolboxBoundsInRoot != null &&
                toolboxBoundsInRoot!!.top < searchBarBandBottomPx!! &&
                toolboxBoundsInRoot!!.bottom > searchBarBandTopPx!!
            val defaultSearchBarTopPadding = sizing.spacing(110.dp) + uploadBannerShift
            val toolboxTopInBoxDp = if (toolboxOverlapsSearchBand && boxTopInRootPx != null) {
                with(density) { (toolboxBoundsInRoot!!.top - boxTopInRootPx!!).coerceAtLeast(0f).toDp() }
            } else {
                defaultSearchBarTopPadding
            }
            val searchBarTopPadding by animateDpAsState(
                targetValue = if (toolboxOverlapsSearchBand) toolboxTopInBoxDp else defaultSearchBarTopPadding,
                label = "searchBarTopPadding"
            )
            val suggestionListEndPadding by animateDpAsState(
                targetValue = if (toolboxOverlapsSearchBand) {
                    sizing.spacing(16.dp) + mapControlButtonDiameter + sizing.spacing(10.dp)
                } else {
                    sizing.spacing(16.dp)
                },
                label = "suggestionListEndPadding"
            )

            AnimatedVisibility(
                visible = isSearchActive && !toolboxExpandsLeft,
                enter = fadeIn() + expandHorizontally(expandFrom = Alignment.End),
                exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.End),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                .padding(start = sizing.spacing(16.dp), end = sizing.spacing(16.dp), top = searchBarTopPadding)
        ) {
            MapSearchBar(
                query = searchQuery,
                placeholder = txtSearchCityOrId,
                onQueryChange = { searchQuery = it },
                onSearch = {
                    performSearch(searchQuery)
                    focusManager.clearFocus()
                },
                modifier = Modifier.fillMaxWidth(),
                autoFocus = searchAutoFocusPending,
                onAutoFocusHandled = { searchAutoFocusPending = false },
                showTrailingSearchButton = !toolboxOverlapsSearchBand,
                trailingReservedWidth = if (toolboxOverlapsSearchBand) {
                    mapControlButtonDiameter + sizing.spacing(8.dp)
                } else {
                    0.dp
                }
            )
        }

        // La liste descend sous la barre, pile là où vivent la boussole, le bouton de partage et le
        // tiroir de mesure : on les efface tant qu'elle est ouverte plutôt que de passer devant eux.
        // En paysage court, la barre est en bas avec la toolbox, la liste s'ouvre alors avec elle.
        val hideMapControlsForSuggestions = showSearchSuggestions && !toolboxExpandsLeft

        // En mode planificateur, l'interface de la carte des antennes s'efface au profit de celle
        // du trajet : ne restent que le zoom, le dézoom et le recentrage, plus la barre du bas.
        // L'attribution du fond de carte, elle, reste — c'est une obligation de licence, pas un
        // élément d'interface qu'on peut retirer par confort.
        val hideMapChrome = hideMapControlsForSuggestions || isPlannerMode

        // Mesure ouverte, chaîne encore vide : rien à l'écran ne dit qu'il faut toucher la carte
        // pour choisir d'où l'on part, ni que toucher son propre repère fait démarrer la mesure de
        // là. Le mode d'emploi reste dans l'en-tête, mais ne doit retirer le bouton Partager que
        // s'il le recouvre réellement.
        val showMeasureFirstPointHint = isMeasuringMode && measuredVertices.isEmpty() &&
            !trackNearestAll && !trackNearestFav &&
            !hideMapControlsForSuggestions

        var shareBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
        var measureHintBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
        var measureDrawerBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
        val measureUiCoversShare = if (isMeasuringMode) {
            listOfNotNull(
                measureHintBoundsInRoot.takeIf { showMeasureFirstPointHint },
                measureDrawerBoundsInRoot
            ).any { measureBounds ->
                shareBoundsInRoot?.let { shareBounds ->
                    measureBounds.left < shareBounds.right &&
                        measureBounds.right > shareBounds.left &&
                        measureBounds.top < shareBounds.bottom &&
                        measureBounds.bottom > shareBounds.top
                } == true
            }
        } else {
            false
        }
        val showShareButton = !hideMapChrome && !measureUiCoversShare

        AnimatedVisibility(
            visible = hideMapControlsForSuggestions,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
            modifier = Modifier
                .align(Alignment.TopEnd)
                // Au-dessus du reste des calques de la carte : la liste est déclarée avant eux, et
                // la boussole passerait devant sans ça, même effacée en cours d'animation.
                .zIndex(2f)
                .padding(
                    start = sizing.spacing(16.dp),
                    end = suggestionListEndPadding,
                    top = searchBarTopPadding + mapSearchBarHeight + sizing.spacing(8.dp)
                )
        ) {
            MapSearchSuggestionList(
                suggestions = searchSuggestions,
                onSelect = { suggestion -> safeClick { applySearchSuggestion(suggestion) } },
                modifier = Modifier.fillMaxWidth()
            )
        }

        val compassTopPadding by animateDpAsState(
            targetValue = if (isSearchActive && !toolboxExpandsLeft) {
                searchBarTopPadding + mapSearchBarHeight + sizing.spacing(8.dp)
            } else {
                sizing.spacing(112.dp) + uploadBannerShift
            },
            label = "compassAnim"
        )
        val toolsTopPadding by animateDpAsState(
            targetValue = if (isSearchActive && !toolboxExpandsLeft) {
                searchBarTopPadding + mapSearchBarHeight + sizing.spacing(72.dp)
            } else {
                sizing.spacing(if (isSearchActive) 250.dp else 176.dp) + uploadBannerShift
            },
            label = "toolsAnim"
        )
        // On ne descend la boussole compacte dans la colonne bas-droite que sous 420dp : au-dessus,
        // la toolbox se dépliant à gauche (< 640dp), la boussole reste proprement sous le filtre.
        val useCompactCompassPlacement = containerMaxHeight < 420.dp
        val hasCompassSensor by AppConfig.hasCompass
        val isMapRotated by remember {
            derivedStateOf {
                abs(shortestAngleDelta(0f, mapOrientationState.floatValue)) > 0.5f
            }
        }
        // Sans capteur de boussole, on n'affiche la rose des vents que si la carte est tournée :
        // un clic la redresse au nord et la fait disparaître.
        val shouldShowCompass = (showCompass && hasCompassSensor) || (!hasCompassSensor && isMapRotated)
        val showCompassInMapHeader = shouldShowCompass &&
            (isStatsFilterMode || isAdminAreaStatsMode || (isLandscapeLayout && !isPlannerMode))
        val navRailEndPadding = fr.geotower.ui.components.LocalGeoTowerNavRailEndPadding.current
        val plannerNavRailEndPadding = if (isPlannerMode) navRailEndPadding else 0.dp
        val placeToolboxLeftOfLocation = navRailEndPadding > 0.dp
        val compassEndPadding by animateDpAsState(
            targetValue = if (isLandscapeLayout && !useCompactCompassPlacement) {
                (maxWidth * 0.12f).coerceIn(sizing.spacing(144.dp), sizing.spacing(320.dp))
            } else {
                sizing.spacing(16.dp)
            },
            label = "compassEndAnim"
        )
        val showCompactCompass = shouldShowCompass &&
            useCompactCompassPlacement && !showCompassInMapHeader && !isPlannerMode

        // La toolbox et la boussole changent de place selon l'orientation et la taille de l'écran.
        // On garde donc leurs emprises réelles plutôt que de masquer la boussole dès que la
        // toolbox est ouverte : elle ne doit disparaître que si la toolbox la recouvre vraiment.
        var compassBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
        val toolboxCoversCompass = compassBoundsInRoot?.let { compassBounds ->
            toolboxBoundsInRoot?.let { toolboxBounds ->
                compassBounds.left < toolboxBounds.right &&
                    compassBounds.right > toolboxBounds.left &&
                    compassBounds.top < toolboxBounds.bottom &&
                    compassBounds.bottom > toolboxBounds.top
            }
        } ?: false
        val hideCompassForToolbox = showToolbox && isToolboxExpanded &&
            toolboxCoversCompass && !isPlannerMode && !isSharedPhotoSelectionMode && !isComparatorSelectionMode

        val measureHintTopPadding by animateDpAsState(
            targetValue = if (isSearchActive && !toolboxExpandsLeft) {
                searchBarTopPadding + mapSearchBarHeight + sizing.spacing(8.dp)
            } else {
                sizing.spacing(110.dp) + uploadBannerShift
            },
            label = "measureHintTopPadding"
        )
        val toolboxOverlapsMeasureHint = showToolbox &&
            !toolboxExpandsLeft &&
            !isPlannerMode &&
            !isComparatorSelectionMode &&
            toolboxBoundsInRoot != null &&
            measureHintBoundsInRoot != null &&
            toolboxBoundsInRoot!!.top < measureHintBoundsInRoot!!.bottom &&
            toolboxBoundsInRoot!!.bottom > measureHintBoundsInRoot!!.top
        val topRightCompassVisible = shouldShowCompass &&
            !useCompactCompassPlacement &&
            !showCompassInMapHeader &&
            !hideMapChrome &&
            !isComparatorSelectionMode &&
            !hideCompassForToolbox
        val measureHintEndPadding by animateDpAsState(
            targetValue = maxOf(
                if (toolboxOverlapsMeasureHint) {
                    sizing.spacing(16.dp) + mapControlButtonDiameter + sizing.spacing(10.dp)
                } else {
                    sizing.spacing(16.dp)
                },
                if (topRightCompassVisible) {
                    compassEndPadding + mapControlButtonDiameter + sizing.spacing(10.dp)
                } else {
                    sizing.spacing(16.dp)
                }
            ),
            label = "measureHintEndPadding"
        )
        AnimatedVisibility(
            visible = showMeasureFirstPointHint,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(
                    start = sizing.spacing(16.dp) + mapControlButtonDiameter + sizing.spacing(10.dp),
                    end = measureHintEndPadding,
                    top = measureHintTopPadding
                )
        ) {
            // Le repère de position n'est proposé que s'il est réellement affiché et localisé :
            // sinon on désignerait quelque chose d'invisible.
            val canStartFromMyLocation = myCurrentLoc != null && showLocationMarker
            fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        val position = it.positionInRoot()
                        measureHintBoundsInRoot = Rect(
                            left = position.x,
                            top = position.y,
                            right = position.x + it.size.width,
                            bottom = position.y + it.size.height
                        )
                    },
                shape = RoundedCornerShape(24.dp),
                fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
                fallbackShadowElevation = sizing.component(2.dp + 3.dp * AppConfig.floatingUiOpacityProgress),
                fallbackBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f + 0.20f * AppConfig.floatingUiOpacityProgress)),
                glassShadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = sizing.spacing(16.dp),
                        vertical = sizing.spacing(10.dp)
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.TouchApp,
                        null,
                        tint = Color(0xFF3B5998),
                        modifier = Modifier.size(sizing.component(20.dp))
                    )
                    Spacer(Modifier.width(sizing.spacing(10.dp)))
                    Column {
                        Text(
                            text = stringResource(R.string.appstrings_measure_first_point_title),
                            fontSize = sizing.text(13.sp),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(
                                if (canStartFromMyLocation) {
                                    R.string.appstrings_measure_first_point_hint_location
                                } else {
                                    R.string.appstrings_measure_first_point_hint
                                }
                            ),
                            fontSize = sizing.text(11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        val recordCompassBounds = Modifier.onGloballyPositioned { coordinates ->
            val position = coordinates.positionInRoot()
            compassBoundsInRoot = Rect(
                left = position.x,
                top = position.y,
                right = position.x + coordinates.size.width,
                bottom = position.y + coordinates.size.height
            )
        }
        val recordToolboxBounds = Modifier.onGloballyPositioned { coordinates ->
            val position = coordinates.positionInRoot()
            toolboxBoundsInRoot = Rect(
                left = position.x,
                top = position.y,
                right = position.x + coordinates.size.width,
                bottom = position.y + coordinates.size.height
            )
        }

        /**
         * Écran trajet : en édition (`TRIP_MODE_EDIT`), la boussole se place sous le bouton de
         * filtres ; dans les autres modes (consultation, suivi), le bouton de filtres est absent
         * et la boussole prend sa place en haut à droite dans la barre d'en-tête.
         */
        val showCompassInPlannerHeader = isPlannerMode && tripMode != TRIP_MODE_EDIT && shouldShowCompass
        val showPlannerEditCompassUnderFilter = isPlannerMode && tripMode == TRIP_MODE_EDIT && !hideMapControlsForSuggestions
        val zoomControlsHeight = if (showZoomBtns) sizing.component(117.dp) else 0.dp
        val defaultOp by AppConfig.defaultOperator
        // Mêmes pilules en portrait et en paysage : la hauteur ne suit plus celle des boutons
        // ronds de la carte, sinon le tiroir de suivi grossit d'un coup en tournant l'écran.
        val trackingButtonHeight = sizing.component(40.dp)
        val trackingButtonSpacing = sizing.spacing(8.dp)
        // Lignes du tiroir de mesure : suivi global, suivi de l'opérateur préféré, forme des traits.
        val trackingRowCount = 1 +
            (if (defaultOp != "Aucun") 1 else 0) +
            (if (canUseMeasureRouting) 1 else 0)
        val trackingDrawerHeight = (trackingButtonHeight * trackingRowCount.toFloat()) +
            (trackingButtonSpacing * (trackingRowCount - 1).toFloat())
        val bottomBarPadding = fr.geotower.ui.components.LocalGeoTowerBottomBarPadding.current
        val isBottomNavBarVisible = bottomBarPadding > 0.dp

        val mapBottomControlsBasePadding = if (isBottomNavBarVisible) {
            bottomBarPadding + sizing.spacing(12.dp)
        } else {
            sizing.spacing(32.dp)
        }
        val applyNavBarsPadding = !isBottomNavBarVisible

        val zoomBottomPadding = mapBottomControlsBasePadding +
            if (showLocationBtn && canUseMapLocation) {
                mapControlButtonDiameter + sizing.spacing(16.dp)
            } else {
                0.dp
            }
        val trackingDrawerLandscapeBottomPadding = zoomBottomPadding +
            ((zoomControlsHeight - trackingDrawerHeight) / 2f).coerceAtLeast(0.dp)
        // Sur tablette en paysage, le tiroir de suivi (« site le plus proche »)
        // est déporté en haut à gauche, dans la zone dégagée sous les boutons
        // retour/partage, pour ne pas chevaucher la toolbox et le menu à droite.
        val trackingDrawerTopLeft = isLandscapeLayout && maxHeight >= 600.dp
        // En portrait, quand la toolbox est dépliée elle occupe tout le côté droit :
        // on renvoie alors le tiroir de mesure en haut à GAUCHE (sous le partage)
        // au lieu de le laisser chevaucher la boussole faute de place.
        val measureDrawerPortraitLeft = !useCompactCompassPlacement &&
            !trackingDrawerTopLeft && showToolbox && isToolboxExpanded
        val measureDrawerCoversShare = if (isMeasuringMode && !hideMapControlsForSuggestions) {
            measureDrawerBoundsInRoot?.let { measureBounds ->
                shareBoundsInRoot?.let { shareBounds ->
                    measureBounds.left < shareBounds.right &&
                        measureBounds.right > shareBounds.left &&
                        measureBounds.top < shareBounds.bottom &&
                        measureBounds.bottom > shareBounds.top
                }
            } == true
        } else {
            false
        }
        // Si le tiroir arrive sur Partager, il prend directement sa place. Au prochain passage de
        // layout, son emprise est alors stable à cet endroit et Partager reste masqué sans laisser
        // un espace vide entre le bouton Retour et les contrôles de mesure.
        val showFloatingShareButton = showShareButton && !isComparatorSelectionMode &&
            (!AppConfig.isBottomNavRootTab("map") || isSharedPhotoSelectionMode || isPlannerMode || isStatsFilterMode || isAdminAreaStatsMode)
        val topLeftExtraButtonsCount = (if (is3DSupported) 1 else 0) + (if (showFloatingShareButton) 1 else 0)
        val topLeftButtonsHeight = mapControlButtonDiameter +
            (mapControlButtonDiameter + sizing.spacing(8.dp)) * topLeftExtraButtonsCount
        val measureDrawerUsesShareSlot = isMeasuringMode && measureDrawerCoversShare
        val measureDrawerOnLeft = trackingDrawerTopLeft || measureDrawerPortraitLeft ||
            measureDrawerUsesShareSlot
        val measureDrawerModifier = if (measureDrawerUsesShareSlot) {
            Modifier
                .align(Alignment.TopStart)
                .padding(start = sizing.spacing(16.dp), top = compassTopPadding)
        } else if (measureDrawerOnLeft) {
            // Tablette paysage OU portrait toolbox dépliée : en haut à gauche,
            // dans la zone dégagée sous le sélecteur de pays et le bouton de partage.
            Modifier
                .align(Alignment.TopStart)
                .padding(start = sizing.spacing(16.dp), top = compassTopPadding + topLeftButtonsHeight + sizing.spacing(16.dp))
        } else if (!useCompactCompassPlacement) {
            // Portrait, toolbox repliée : place libre en haut à droite, sous la boussole.
            val compassShownTopRight = shouldShowCompass &&
                !showCompassInMapHeader
            Modifier
                .align(Alignment.TopEnd)
                .padding(
                    end = sizing.spacing(16.dp),
                    top = if (compassShownTopRight) {
                        compassTopPadding + mapControlButtonDiameter + sizing.spacing(16.dp)
                    } else {
                        compassTopPadding
                    }
                )
        } else if (isLandscapeLayout && showZoomBtns) {
            Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = sizing.spacing(16.dp) + mapControlButtonDiameter + sizing.spacing(12.dp),
                    bottom = trackingDrawerLandscapeBottomPadding
                )
                .then(if (applyNavBarsPadding) Modifier.navigationBarsPadding() else Modifier)
        } else {
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = sizing.spacing(16.dp), top = toolsTopPadding)
        }
        // Seul le tiroir compact en paysage est ancré EN BAS : ailleurs il occupe le haut de l'écran,
        // là où s'affichent le total et le bouton « supprimer les tracés ».
        val measureDrawerAnchoredTop = measureDrawerOnLeft ||
            !(useCompactCompassPlacement && isLandscapeLayout && showZoomBtns)

        // Positions mesurées (px, repère racine) du bas du bouton partage et du haut
        // de la colonne d'infos, pour détecter en paysage un vrai chevauchement.
        var shareButtonBottomPx by remember { mutableFloatStateOf(0f) }
        var infoColumnTopPx by remember { mutableFloatStateOf(0f) }
        var infoColumnBottomPx by remember { mutableFloatStateOf(0f) }
        var infoColumnRightPx by remember { mutableFloatStateOf(0f) }
        var scaleAndAttrTopPx by remember { mutableFloatStateOf(0f) }
        var legendHeightPx by remember { mutableFloatStateOf(0f) }
        var isLegendExpandedInMap by remember { mutableStateOf(false) }
        var speedometerHeightPx by remember { mutableFloatStateOf(0f) }
        // Place naturelle du tiroir de mesure et emprise du bloc « total + supprimer les tracés » :
        // de quoi faire descendre le tiroir sous ce bloc quand il lui passe devant (cf. plus bas).
        var measureDrawerAnchorTopPx by remember { mutableFloatStateOf(0f) }
        var measureDrawerLeftPx by remember { mutableFloatStateOf(0f) }
        var measureDrawerRightPx by remember { mutableFloatStateOf(0f) }
        var measureInfoBottomPx by remember { mutableFloatStateOf(0f) }
        var measureInfoLeftPx by remember { mutableFloatStateOf(0f) }
        var measureInfoRightPx by remember { mutableFloatStateOf(0f) }

        // Le tiroir descend juste sous le total et le bouton de suppression quand les deux blocs se
        // croisent vraiment (emprises comparées, pas de seuil deviné). Les positions mesurées ici ne
        // dépendent pas de ce décalage — le repère du tiroir est son conteneur, qui ne bouge pas —
        // donc pas de mesure qui se mord la queue.
        val measureDrawerDrop by animateDpAsState(
            targetValue = run {
                if (!measureDrawerAnchoredTop) return@run 0.dp
                val infoDrop = if (measureDrawerLeftPx < measureInfoRightPx &&
                    measureDrawerRightPx > measureInfoLeftPx
                ) {
                    val overlapPx = measureInfoBottomPx - measureDrawerAnchorTopPx
                    if (overlapPx <= 0f) 0.dp else with(density) { overlapPx.toDp() } + sizing.spacing(12.dp)
                } else {
                    0.dp
                }
                val hintDrop = if (showMeasureFirstPointHint) {
                    measureHintBoundsInRoot?.let { hintBounds ->
                        if (measureDrawerLeftPx < hintBounds.right &&
                            measureDrawerRightPx > hintBounds.left
                        ) {
                            val overlapPx = hintBounds.bottom - measureDrawerAnchorTopPx
                            if (overlapPx <= 0f) 0.dp else with(density) { overlapPx.toDp() } + sizing.spacing(12.dp)
                        } else {
                            0.dp
                        }
                    } ?: 0.dp
                } else {
                    0.dp
                }
                maxOf(infoDrop, hintDrop)
            },
            label = "measureDrawerDropAnim"
        )

        // Emplacement sous le bouton retour désactivé : sur l'écran trajet, la boussole est en haut à droite.

        val isMi = fr.geotower.utils.AppConfig.distanceUnit.intValue == 1
        val speedText = if (isMi) "${(currentSpeedKmH / 1.60934).toInt()} mph" else "$currentSpeedKmH km/h"

        // En rendu fluide le repère de position vit dans une couche Compose au-dessus de la
        // MapView : la capture, qui ne dessine que la MapView, doit donc le repeindre elle-même
        // avec la même projection, sinon l'image partagée n'a pas de point de localisation.
        val drawLocationMarker: ((android.graphics.Canvas) -> Unit)? =
            if (smoothLocationEnabled && showLocationMarker) {
                { canvas ->
                    paintSmoothLocationMarkerOnCanvas(
                        canvas = canvas,
                        map = mapViewRef,
                        smoothEngine = smoothEngine,
                        locationMarkerPainter = locationMarkerPainter,
                        azimuth = azimuthState.floatValue,
                        useCompassRotation = PowerProfile.mapCompassRotation,
                        hasCompass = AppConfig.hasCompass.value
                    )
                }
            } else {
                null
            }

        val activeMapCountry by fr.geotower.data.db.DatabaseCountryStore.activeCountryState
        val pendingCountryViewport by fr.geotower.data.db.DatabaseCountryStore.pendingMapCountryViewport
        var manualMapCountry by remember { mutableStateOf<fr.geotower.data.db.DatabaseCountry?>(null) }
        var isMapUsingOnlineDb by remember { mutableStateOf(false) }
        var mapSwitchCheckTrigger by remember { mutableIntStateOf(0) }
        var showMapSwitchToast by remember { mutableStateOf(false) }

        LaunchedEffect(mapViewRef, mapLibreMapRef, pendingCountryViewport) {
            val targetViewport = pendingCountryViewport ?: return@LaunchedEffect
            if (mapViewRef == null && mapLibreMapRef == null) return@LaunchedEffect
            fr.geotower.data.db.DatabaseCountryStore.consumePendingMapCountryViewport()
            manualMapCountry = null
            val targetZoom = targetViewport.zoom
            currentLat = targetViewport.lat
            currentZoom = targetZoom
            lastStableMapCenter = GeoPoint(targetViewport.lat, targetViewport.lon)
            map3dLat = targetViewport.lat
            map3dLon = targetViewport.lon
            map3dZoom = (targetZoom - mapLibreZoomOffset).coerceAtLeast(1.0)
            applyPendingCountryViewportToMaps(
                map = mapViewRef,
                mapLibre = mapLibreMapRef,
                lat = targetViewport.lat,
                lon = targetViewport.lon,
                zoom = targetZoom,
                map3dZoom = map3dZoom,
                viewModel = viewModel
            )
            if (mapLibreMapRef != null) {
                map3dViewportReloadTrigger++
            }
        }

        LaunchedEffect(isMapLibreShown, currentLat, map3dLat, map3dLon, manualMapCountry) {
            val targetCountry = manualMapCountry ?: run {
                val centerLat = if (isMapLibreShown) map3dLat else currentLat
                val centerLon = if (isMapLibreShown) map3dLon else (mapViewRef?.mapCenter?.longitude ?: map3dLon)
                fr.geotower.data.db.DatabaseCountry.forCoordinates(centerLat, centerLon)
            }
            if (targetCountry != activeMapCountry) {
                fr.geotower.data.db.DatabaseCountryStore.setActive(context, targetCountry)
            }
        }

        LaunchedEffect(activeMapCountry, mapSwitchCheckTrigger) {
            if (isMapLibreShown) {
                map3dViewportReloadTrigger++
            } else {
                mapViewRef?.loadVisibleAntennas(viewModel)
            }
            val online = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                fr.geotower.data.api.LiveDatabaseStatus.isInUse(context, activeMapCountry)
            }
            isMapUsingOnlineDb = online
            if (showMapSwitchToast) {
                showMapSwitchToast = false
                Toast.makeText(
                    context,
                    resources.getString(
                        if (online) R.string.country_db_source_status_online else R.string.country_db_source_status_local,
                        activeMapCountry.code
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        LaunchedEffect(activeMapCountry) {
            if (isMapLibreShown) {
                map3dViewportReloadTrigger++
            }
            mapViewRef?.loadVisibleAntennas(viewModel)
        }

        // Longueur totale de la chaîne : la somme des traits affichés (distance de l'itinéraire
        // quand il est arrivé, à vol d'oiseau sinon). Les traits de suivi vers le site le plus
        // proche n'y entrent pas : ils mesurent une portée radio, pas un parcours.
        val measureTotalDistanceMeters = currentMeasureSegments.sumOf { segment ->
            // Même recalage que le tracé, sinon le total et les étiquettes se contrediraient.
            val route = measureRouteAlignedOnSegment(
                segment,
                measureRouteProfileValue
                    ?.let { profile ->
                        measureRoutes[measureRouteCacheKey(segment, profile, measureRouteOptimizationValue)]
                    }
                    ?.let { it as? MeasureRoute.Ready }
            )
            route?.distanceMeters ?: segment.start.distanceToAsDouble(segment.end)
        }
        val measureDistanceLabel = if (currentMeasureSegments.isNotEmpty()) {
            stringResource(
                R.string.appstrings_measure_total_distance,
                formatSiteDistanceMeters(measureTotalDistanceMeters)
            )
        } else {
            null
        }

        // Bouton de bascule FR / CA en haut à gauche + Bouton de Partage juste en dessous (affiché
        // uniquement hors mode barre de navigation, car en mode barre le bouton partager remplace
        // directement le bouton retour dans l'en-tête).
        var sharedPhotoBannerHeightPx by remember { mutableIntStateOf(0) }
        val sharedPhotoBannerOffset = if (sharedPhotoBannerHeightPx > 0) {
            with(density) { sharedPhotoBannerHeightPx.toDp() } + sizing.spacing(12.dp)
        } else {
            sizing.spacing(108.dp)
        }
        val topLeftSwitchTopPadding = when {
            isSharedPhotoSelectionMode -> compassTopPadding + sharedPhotoBannerOffset
            isComparatorSelectionMode -> compassTopPadding + sizing.spacing(84.dp)
            else -> compassTopPadding
        }
        AnimatedVisibility(
            visible = !hideMapChrome || showFloatingShareButton,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = sizing.spacing(16.dp), top = topLeftSwitchTopPadding)
                .onGloballyPositioned {
                    val position = it.positionInRoot()
                    shareBoundsInRoot = Rect(
                        left = position.x,
                        top = position.y,
                        right = position.x + it.size.width,
                        bottom = position.y + it.size.height
                    )
                    shareButtonBottomPx = position.y + it.size.height
                }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showFloatingShareButton) {
                    fr.geotower.ui.components.MapShareMenu(
                        useOneUi = fr.geotower.utils.AppConfig.useOneUiDesign,
                        globalMapRef = mapViewRef,
                        currentSpeed = speedText,
                        currentZoom = currentZoom,
                        currentLat = currentLat,
                        azimuth = { azimuthState.floatValue },
                        measureOverlay = measureOverlay,
                        measureDistanceLabel = measureDistanceLabel,
                        timeSliderDateLabel = if (isTimeSliderVisible) timeSliderThreshold?.let { timeSliderMonthLabel(it) } else null,
                        drawLocationMarker = drawLocationMarker,
                        globalMapLibreRef = if (isMapLibreShown) mapLibreMapRef else null,
                        centerLat = map3dLat,
                        centerLon = map3dLon
                    )
                }
                if (!hideMapChrome) {
                    val countryClick = {
                        safeClick("map_country_switch") {
                            manualMapCountry = when (manualMapCountry) {
                                null -> fr.geotower.data.db.DatabaseCountry.FR
                                fr.geotower.data.db.DatabaseCountry.FR -> fr.geotower.data.db.DatabaseCountry.CA
                                fr.geotower.data.db.DatabaseCountry.CA -> null
                            }
                            showMapSwitchToast = true
                            mapSwitchCheckTrigger++
                            manualMapCountry?.let { chosen ->
                                if (chosen != activeMapCountry) {
                                    fr.geotower.data.db.DatabaseCountryStore.setActive(context, chosen)
                                }
                            }
                        }
                    }
                    fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
                        modifier = Modifier.size(sizing.component(54.dp)),
                        shape = CircleShape,
                        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
                        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(4.dp),
                        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                        glassShadowElevation = 6.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .clickable(onClick = countryClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = activeMapCountry.code,
                                    style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (manualMapCountry == null) {
                                        if (isMapUsingOnlineDb) "AUTO·LIVE" else "AUTO"
                                    } else {
                                        stringResource(
                                            if (isMapUsingOnlineDb) R.string.country_db_source_online else R.string.country_db_source_local
                                        )
                                    },
                                    style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                                    fontSize = sizing.text(7.sp),
                                    color = if (isMapUsingOnlineDb) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    // --- Bouton circulaire de bascule 2D / 3D ---
                    if (is3DSupported) {
                        val toggle3DContent: @Composable () -> Unit = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .clickable { safeClick { toggle3DMode() } },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (is3DMode) stringResource(R.string.appstrings_map_mode_2d) else stringResource(R.string.appstrings_map_mode_3d),
                                    style = sizing.textStyle(MaterialTheme.typography.labelLarge).copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = sizing.text(14.sp)
                                    ),
                                    color = if (is3DMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if (is3DMode) {
                            fr.geotower.ui.components.LiquidGlassSurface(
                                useLiveBackdrop = true,
                                shape = CircleShape,
                                fallbackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = AppConfig.floatingUiAlpha),
                                fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
                                fallbackBorder = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                glassContentColor = MaterialTheme.colorScheme.primary,
                                glassShadowElevation = 6.dp,
                                modifier = Modifier.size(mapControlButtonDiameter)
                            ) {
                                toggle3DContent()
                            }
                        } else {
                            fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
                                shape = CircleShape,
                                fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
                                fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
                                fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                                glassShadowElevation = 6.dp,
                                modifier = Modifier.size(mapControlButtonDiameter)
                            ) {
                                toggle3DContent()
                            }
                        }
                    }
                }
            }
        }

        if (((!useCompactCompassPlacement && !showCompassInMapHeader && !hideMapChrome) || showPlannerEditCompassUnderFilter) &&
            !isComparatorSelectionMode
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(
                        end = (if (showPlannerEditCompassUnderFilter) sizing.spacing(16.dp) else compassEndPadding) + plannerNavRailEndPadding,
                        top = if (isSharedPhotoSelectionMode) {
                            compassTopPadding + sharedPhotoBannerOffset
                        } else {
                            compassTopPadding
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .size(mapControlButtonDiameter)
                        .then(if (shouldShowCompass) recordCompassBounds else Modifier)
                ) {
                    AnimatedVisibility(
                        visible = shouldShowCompass && !hideCompassForToolbox,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        MapCompassButton(
                            azimuth = { azimuthState.floatValue },
                            mapOrientation = { mapOrientationState.floatValue },
                            followActive = if (tripMode == TRIP_MODE_FOLLOW) !navNorthUp else followOrientation,
                            hasCompassSensor = hasCompassSensor,
                            onToggleFollow = if (PowerProfile.isEco || (!hasCompassSensor && tripMode != TRIP_MODE_FOLLOW)) null else toggleFollowOrientation,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            safeClick { resetMapOrientation() }
                        }
                    }
                }
            }
        }

        val darkMaterialColor = Color(0xFF37474F)
        // Même bleu que les traits de mesure dessinés sur la carte (cf. refreshMeasureLayers).
        val measureLineColor = Color(0xFF3B5998)
        val opColor = OperatorColors.keyFor(defaultOp)
            ?.let { Color(OperatorColors.colorArgbForKey(it)) }
            ?: MaterialTheme.colorScheme.primary

        // --- LES BOUTONS DE SUIVI (MODE MESURE) ---
        // --- LES BOUTONS DE SUIVI "A TIROIR" (MODE MESURE) ---
        // Repère invisible (taille nulle) posé à la place naturelle du tiroir : il donne l'origine du
        // décalage et ne bouge jamais, puisque le décalage n'est appliqué qu'au tiroir lui-même.
        Box(
            modifier = measureDrawerModifier.onGloballyPositioned {
                measureDrawerAnchorTopPx = it.positionInRoot().y
            }
        )
        AnimatedVisibility(
            // Le tiroir occupe le haut de l'écran, sous la boussole : la liste de suggestions
            // l'efface avec le reste des contrôles le temps de la frappe.
            visible = isMeasuringMode && !hideMapControlsForSuggestions,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { if (measureDrawerOnLeft) -it else it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { if (measureDrawerOnLeft) -it else it }),
            modifier = measureDrawerModifier
                .padding(top = measureDrawerDrop)
                .onGloballyPositioned {
                    val position = it.positionInRoot()
                    measureDrawerBoundsInRoot = Rect(
                        left = position.x,
                        top = position.y,
                        right = position.x + it.size.width,
                        bottom = position.y + it.size.height
                    )
                    measureDrawerLeftPx = position.x
                    measureDrawerRightPx = position.x + it.size.width
                }
        ) {
            Column(
                horizontalAlignment = if (measureDrawerOnLeft) Alignment.Start else Alignment.End,
                verticalArrangement = Arrangement.spacedBy(trackingButtonSpacing)
            ) {
                // ========================================================
                // 1. TIROIR SUIVI GLOBAL
                // ========================================================
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // La petite barre verticale cliquable (le toggle / poignée)
                    val handle: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier
                                .height(trackingButtonHeight).width(sizing.component(12.dp))
                                // ✅ Bords arrondis de tous les côtés pour la poignée
                                .background(darkMaterialColor, RoundedCornerShape(6.dp))
                                .clickable { safeClick { isClosestSiteExpanded = !isClosestSiteExpanded } }
                        )
                    }

                    // Le contenu du tiroir (le bouton)
                    val pill: @Composable () -> Unit = {
                        AnimatedVisibility(
                            visible = isClosestSiteExpanded,
                            enter = expandHorizontally(expandFrom = if (measureDrawerOnLeft) Alignment.Start else Alignment.End) + fadeIn(),
                            exit = shrinkHorizontally(shrinkTowards = if (measureDrawerOnLeft) Alignment.Start else Alignment.End) + fadeOut()
                        ) {
                            Button(
                                onClick = { safeClick { trackNearestAll = !trackNearestAll } },
                                modifier = Modifier.height(trackingButtonHeight).width(sizing.component(210.dp)),
                                contentPadding = PaddingValues(horizontal = sizing.spacing(14.dp)),
                                // ✅ NOUVEAU : Forme de pilule parfaite
                                shape = RoundedCornerShape(trackingButtonHeight / 2f),
                                colors = ButtonDefaults.buttonColors(containerColor = darkMaterialColor, contentColor = Color.White)
                            ) {
                                Icon(Icons.Default.NearMe, null, modifier = Modifier.size(sizing.component(18.dp)))
                                Spacer(Modifier.width(sizing.spacing(8.dp)))
                                Text(
                                    text = if (trackNearestAll) stringResource(R.string.appstrings_track_global_active) else txtClosestSite,
                                    fontSize = sizing.text(11.sp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Tiroir à gauche (tablette ou toolbox dépliée) : bouton collé au bord, poignée à
                    // l'intérieur. Ailleurs : poignée d'abord, bouton vers le bord droit.
                    if (measureDrawerOnLeft) {
                        pill()
                        Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                        handle()
                    } else {
                        handle()
                        Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                        pill()
                    }
                }

                // ========================================================
                // 2. TIROIR SUIVI OPÉRATEUR PRÉFÉRÉ
                // ========================================================
                if (defaultOp != "Aucun") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // La petite barre verticale cliquable (le toggle / poignée)
                        val handle: @Composable () -> Unit = {
                            Box(
                                modifier = Modifier
                                    .height(trackingButtonHeight).width(sizing.component(12.dp))
                                    // ✅ Bords arrondis de tous les côtés
                                    .background(opColor, RoundedCornerShape(6.dp))
                                    .clickable { safeClick { isClosestFavSiteExpanded = !isClosestFavSiteExpanded } }
                            )
                        }

                        // Le contenu du tiroir (le bouton)
                        val pill: @Composable () -> Unit = {
                            AnimatedVisibility(
                                visible = isClosestFavSiteExpanded,
                                enter = expandHorizontally(expandFrom = if (measureDrawerOnLeft) Alignment.Start else Alignment.End) + fadeIn(),
                                exit = shrinkHorizontally(shrinkTowards = if (measureDrawerOnLeft) Alignment.Start else Alignment.End) + fadeOut()
                            ) {
                                Button(
                                    onClick = { safeClick { trackNearestFav = !trackNearestFav } },
                                    modifier = Modifier.height(trackingButtonHeight).width(sizing.component(210.dp)),
                                    contentPadding = PaddingValues(horizontal = sizing.spacing(14.dp)),
                                    // ✅ NOUVEAU : Forme de pilule parfaite
                                    shape = RoundedCornerShape(trackingButtonHeight / 2f),
                                    colors = ButtonDefaults.buttonColors(containerColor = opColor, contentColor = Color.White)
                                ) {
                                    Icon(Icons.Default.WifiTethering, null, modifier = Modifier.size(sizing.component(18.dp)))
                                    Spacer(Modifier.width(sizing.spacing(8.dp)))
                                    Text(
                                        text = if (trackNearestFav) stringResource(R.string.track_operator_active, defaultOp) else "$txtClosestSite $defaultOp",
                                        fontSize = sizing.text(11.sp),
                                        fontWeight = FontWeight.Bold
                                    )                            }
                            }
                        }

                        // Tiroir à gauche (tablette ou toolbox dépliée) : bouton collé au bord, poignée à
                        // l'intérieur. Ailleurs : poignée d'abord, bouton vers le bord droit.
                        if (measureDrawerOnLeft) {
                            pill()
                            Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                            handle()
                        } else {
                            handle()
                            Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                            pill()
                        }
                    }
                }

                // ========================================================
                // 3. TIROIR « FORME DES TRAITS » : direct, par la route, par les chemins
                // ========================================================
                if (canUseMeasureRouting) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Actif : la couleur des traits de mesure, pour relier le bouton à ce qu'il change.
                        val routeColor = if (measureFollowRoadsMode == 0) darkMaterialColor else measureLineColor
                        val handle: @Composable () -> Unit = {
                            Box(
                                modifier = Modifier
                                    .height(trackingButtonHeight).width(sizing.component(12.dp))
                                    .background(routeColor, RoundedCornerShape(6.dp))
                                    .clickable { safeClick { isMeasureRouteExpanded = !isMeasureRouteExpanded } }
                            )
                        }

                        val pill: @Composable () -> Unit = {
                            AnimatedVisibility(
                                visible = isMeasureRouteExpanded,
                                enter = expandHorizontally(expandFrom = if (measureDrawerOnLeft) Alignment.Start else Alignment.End) + fadeIn(),
                                exit = shrinkHorizontally(shrinkTowards = if (measureDrawerOnLeft) Alignment.Start else Alignment.End) + fadeOut()
                            ) {
                                Button(
                                    // Un seul bouton pour les trois formes : chaque appui passe à la
                                    // suivante, le libellé et l'icône disent laquelle est en cours.
                                    onClick = { safeClick { setMeasureFollowRoadsMode((measureFollowRoadsMode + 1) % 3) } },
                                    modifier = Modifier.height(trackingButtonHeight).width(sizing.component(210.dp)),
                                    contentPadding = PaddingValues(horizontal = sizing.spacing(14.dp)),
                                    shape = RoundedCornerShape(trackingButtonHeight / 2f),
                                    colors = ButtonDefaults.buttonColors(containerColor = routeColor, contentColor = Color.White)
                                ) {
                                    Icon(
                                        when (measureFollowRoadsMode) {
                                            1 -> Icons.Default.DirectionsCar
                                            2 -> Icons.AutoMirrored.Filled.DirectionsWalk
                                            else -> Icons.Default.Timeline
                                        },
                                        null,
                                        modifier = Modifier.size(sizing.component(18.dp))
                                    )
                                    Spacer(Modifier.width(sizing.spacing(8.dp)))
                                    Text(
                                        text = measureFollowRoadsLabel,
                                        fontSize = sizing.text(11.sp),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (measureDrawerOnLeft) {
                            pill()
                            Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                            handle()
                        } else {
                            handle()
                            Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                            pill()
                        }
                    }
                }
            }
        }


        Column(modifier = Modifier.fillMaxWidth().padding(top = mapHeaderBaseTop + uploadBannerShift), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(16.dp))) {
                // En mode simplifié la carte est la racine : le retour n'a plus de sens, le bouton
                // ouvre le tiroir. La sélection de photo partagée garde en revanche son « annuler ».
                val showSimpleModeMenuButton = onOpenSimpleModeMenu != null && onCloseSplitScreen == null && !isSharedPhotoSelectionMode && !isPlannerMode && !isComparatorSelectionMode && !isStatsFilterMode && !isAdminAreaStatsMode
                val showBackButton = onCloseSplitScreen != null || !AppConfig.isBottomNavRootTab("map") || isSharedPhotoSelectionMode || isPlannerMode || isComparatorSelectionMode || isStatsFilterMode || isAdminAreaStatsMode
                if (showSimpleModeMenuButton || showBackButton) {
                    SmallFloatingButton(
                        icon = if (showSimpleModeMenuButton) Icons.Default.Menu else Icons.AutoMirrored.Filled.ArrowBack,
                        desc = if (showSimpleModeMenuButton) {
                            stringResource(R.string.simple_mode_open_menu)
                        } else {
                            stringResource(R.string.appstrings_back)
                        },
                        modifier = Modifier.align(Alignment.CenterStart)
                    ) {
                        if (isSharedPhotoSelectionMode) {
                            cancelSharedPhotoSelection()
                        } else if (showSimpleModeMenuButton) {
                            safeClick { onOpenSimpleModeMenu.invoke() }
                        } else if (onCloseSplitScreen != null) {
                            restoreOperatorSearchSelection()
                            onCloseSplitScreen()
                        } else {
                            restoreOperatorSearchSelection()
                            safeBackNavigation.navigateBack()
                        }
                    }
                } else if (AppConfig.isBottomNavRootTab("map") && showShareButton) {
                    // En mode de navigation avec barres, le bouton Partager remplace le bouton retour dans l'en-tête
                    fr.geotower.ui.components.MapShareMenu(
                        useOneUi = fr.geotower.utils.AppConfig.useOneUiDesign,
                        globalMapRef = mapViewRef,
                        currentSpeed = speedText,
                        currentZoom = currentZoom,
                        currentLat = currentLat,
                        azimuth = { azimuthState.floatValue },
                        measureOverlay = measureOverlay,
                        measureDistanceLabel = measureDistanceLabel,
                        timeSliderDateLabel = if (isTimeSliderVisible) timeSliderThreshold?.let { timeSliderMonthLabel(it) } else null,
                        drawLocationMarker = drawLocationMarker,
                        globalMapLibreRef = if (isMapLibreShown) mapLibreMapRef else null,
                        centerLat = map3dLat,
                        centerLon = map3dLon,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                }
                if (!isComparatorSelectionMode) {
                    fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
                        modifier = Modifier.align(Alignment.Center),
                        shape = RoundedCornerShape(32.dp),
                        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
                        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(4.dp),
                        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                        glassShadowElevation = 6.dp
                    ) {
                        // Avec un trajet ouvert, la carte n'est plus « la carte des antennes » : elle
                        // sert la tournée, et son en-tête doit le dire.
                        Text(
                            text = when {
                                isStatsFilterMode || isAdminAreaStatsMode -> stringResource(R.string.nav_stats_map)
                                isPlannerMode -> txtTripMapTitle
                                else -> txtMapTitle
                            },
                            style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = sizing.spacing(24.dp), vertical = sizing.spacing(12.dp))
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = plannerNavRailEndPadding),
                        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showCompassInMapHeader || showCompassInPlannerHeader) {
                            Box(
                                modifier = Modifier
                                    .size(mapControlButtonDiameter)
                                    .then(recordCompassBounds)
                            ) {
                                if (!hideCompassForToolbox) {
                                    MapCompassButton(
                                        azimuth = { azimuthState.floatValue },
                                        mapOrientation = { mapOrientationState.floatValue },
                                        followActive = if (tripMode == TRIP_MODE_FOLLOW) !navNorthUp else followOrientation,
                                        hasCompassSensor = hasCompassSensor,
                                        onToggleFollow = if (PowerProfile.isEco || (!hasCompassSensor && tripMode != TRIP_MODE_FOLLOW)) null else toggleFollowOrientation,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        safeClick { resetMapOrientation() }
                                    }
                                }
                            }
                        }

                        // « Réglages/filtres » : icône Tune et non Menu, sinon deux hamburgers
                        // identiques encadrent la barre en mode simplifié.
                        //
                        // Avec un trajet ouvert, le bouton ne survit qu'en ÉDITION : c'est là qu'on
                        // clique des marqueurs d'antennes pour poser des étapes, donc là que choisir
                        // lesquelles voir a un sens. En consultation et en suivi, on ne clique plus
                        // d'antennes et le panneau n'aurait rien à régler d'utile.
                        if (!isStatsFilterMode && !isAdminAreaStatsMode && (!isPlannerMode || tripMode == TRIP_MODE_EDIT)) {
                            SmallFloatingButton(
                                icon = Icons.Default.Tune,
                                desc = txtFilter
                            ) {
                                safeClick {
                                    if (onFilterClick?.invoke() != true) {
                                        showSettingsSheet = true
                                    }
                                }
                            }
                        }
                    }
                }
            } // fin de la barre du haut habituelle

            val statsFilterSummary = remember(statsFilterId) {
                MapFilterDefaults.getTemporarySessionLabel(statsFilterId)
            }
            AnimatedVisibility(
                visible = isStatsFilterMode && !statsFilterSummary.isNullOrBlank(),
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
            ) {
                fr.geotower.ui.components.LiquidGlassSurface(
                    useLiveBackdrop = true,
                    modifier = Modifier.padding(start = sizing.spacing(88.dp), top = sizing.spacing(10.dp), end = sizing.spacing(88.dp)),
                    shape = RoundedCornerShape(18.dp),
                    fallbackColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = AppConfig.floatingUiAlpha),
                    fallbackContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    fallbackShadowElevation = 4.dp,
                    fallbackBorder = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.12f)
                    ),
                    glassContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    glassShadowElevation = 4.dp
                ) {
                    Text(
                        text = statsFilterSummary.orEmpty(),
                        modifier = Modifier.padding(horizontal = sizing.spacing(14.dp), vertical = sizing.spacing(8.dp)),
                        fontSize = sizing.text(12.sp),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AnimatedVisibility(
                visible = currentAdminArea != null && !isSearchActive && !isStatsFilterMode,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
            ) {
                currentAdminArea?.let { area ->
                    fr.geotower.ui.components.LiquidGlassSurface(
                        useLiveBackdrop = true,
                        modifier = Modifier.padding(start = sizing.spacing(88.dp), top = sizing.spacing(10.dp), end = sizing.spacing(88.dp)),
                        shape = RoundedCornerShape(18.dp),
                        fallbackColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = AppConfig.floatingUiAlpha),
                        fallbackContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        fallbackShadowElevation = 4.dp,
                        fallbackBorder = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.12f)
                        ),
                        glassContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        glassShadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                start = sizing.spacing(14.dp),
                                end = sizing.spacing(8.dp),
                                top = sizing.spacing(6.dp),
                                bottom = sizing.spacing(6.dp)
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp))
                        ) {
                            Text(
                                text = "${area.name} (${area.code})",
                                fontSize = sizing.text(12.sp),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.department_stats_map_filter_clear),
                                modifier = Modifier
                                    .size(sizing.component(18.dp))
                                    .clickable {
                                        setCurrentCitySearch(null, null)
                                        searchBoundaryOverlay.items.clear()
                                        if (!adminArea.isNullOrBlank()) {
                                            viewModel.clearCityFilter()
                                            restoreOperatorSearchSelection()
                                            if (onCloseSplitScreen != null) {
                                                onCloseSplitScreen()
                                            } else {
                                                safeBackNavigation.navigateBack()
                                            }
                                        } else if (isMapLibreShown) {
                                            viewModel.clearCityFilter()
                                            map3dViewportReloadTrigger++
                                        } else {
                                            mapViewRef?.let { map ->
                                                map.clearCityFilterAndReloadVisible(viewModel)
                                                map.invalidate()
                                            }
                                        }
                                    }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                // Même règle que le bouton Filtres : annoncer des filtres actifs là où on ne peut
                // pas les régler serait une impasse.
                visible = activeMapFilterSummary != null && !isSearchActive && !isStatsFilterMode && !isAdminAreaStatsMode &&
                    !isSharedPhotoSelectionMode && !isComparatorSelectionMode && (!isPlannerMode || tripMode == TRIP_MODE_EDIT),
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
            ) {
                ActiveMapFiltersBanner(
                    summary = activeMapFilterSummary.orEmpty(),
                    onClick = { showActiveFiltersDialog = true },
                    modifier = Modifier
                        .padding(start = sizing.spacing(88.dp), top = sizing.spacing(10.dp), end = sizing.spacing(88.dp))
                        .fillMaxWidth()
                )
            }

            val deleteButtonSpacer by animateDpAsState(
                targetValue = if (isSearchActive && !toolboxExpandsLeft) {
                    (searchBarTopPadding + mapSearchBarHeight + sizing.spacing(12.dp) -
                        (sizing.spacing(48.dp) + mapControlButtonDiameter)).coerceAtLeast(sizing.spacing(12.dp))
                } else {
                    sizing.spacing(19.dp)
                },
                label = "deleteButtonAnim"
            )
            Spacer(modifier = Modifier.height(deleteButtonSpacer))

            // Itinéraires encore attendus : la clé n'est pas dans le cache. Le total affiché est
            // alors encore celui des traits directs, et la pilule le dit (animation + ligne d'état).
            val measureRoutesPending = measureRouteProfileValue?.let { profile ->
                currentMeasureSegments.any {
                    !measureRoutes.containsKey(measureRouteCacheKey(it, profile, measureRouteOptimizationValue))
                }
            } == true

            // Total et suppression restent à leur place ; c'est le tiroir de mesure qui s'écarte.
            // Ce bloc mesure donc son emprise (largeur réelle et base) pour lui dire jusqu'où
            // descendre : quand rien n'est affiché, il est vide et le tiroir remonte tout seul.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.onGloballyPositioned {
                    val position = it.positionInRoot()
                    measureInfoLeftPx = position.x
                    measureInfoRightPx = position.x + it.size.width
                    measureInfoBottomPx = position.y + it.size.height
                }
            ) {
                AnimatedVisibility(
                    visible = currentMeasureSegments.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
                        modifier = Modifier.padding(bottom = sizing.spacing(10.dp)),
                        shape = RoundedCornerShape(32.dp),
                        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
                        fallbackShadowElevation = sizing.component(2.dp + 3.dp * AppConfig.floatingUiOpacityProgress),
                        fallbackBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f + 0.20f * AppConfig.floatingUiOpacityProgress)),
                        glassShadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .animateContentSize()
                                .padding(
                                    horizontal = sizing.spacing(16.dp),
                                    vertical = sizing.spacing(10.dp)
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Pendant le calcul, l'icône du mode cède la place à l'animation
                            // d'attente : le total affiché n'est pas encore le bon. Sinon l'icône
                            // suit ce qui est réellement tracé (et non le réglage) : si le service
                            // d'itinéraire est coupé, les traits restent directs.
                            if (measureRoutesPending) {
                                LoadingIndicator(
                                    modifier = Modifier.size(sizing.component(18.dp)),
                                    color = measureLineColor
                                )
                            } else {
                                Icon(
                                    when (measureRouteProfileValue) {
                                        RouteApi.PROFILE_CAR -> Icons.Default.DirectionsCar
                                        RouteApi.PROFILE_PEDESTRIAN -> Icons.AutoMirrored.Filled.DirectionsWalk
                                        else -> Icons.Default.Straighten
                                    },
                                    null,
                                    tint = measureLineColor,
                                    modifier = Modifier.size(sizing.component(18.dp))
                                )
                            }
                            Spacer(Modifier.width(sizing.spacing(8.dp)))
                            Column {
                                Text(
                                    text = measureDistanceLabel.orEmpty(),
                                    fontSize = sizing.text(13.sp),
                                    fontWeight = FontWeight.Bold
                                )
                                if (measureRoutesPending) {
                                    Text(
                                        text = stringResource(R.string.appstrings_measure_route_searching),
                                        fontSize = sizing.text(11.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = measuredSites.isNotEmpty() || measuredVertices.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Button(
                        onClick = {
                            // ✅ CORRECTION : On coupe tout !
                            trackNearestAll = false
                            trackNearestFav = false
                            clearMeasureSelections()
                            mapViewRef?.let { refreshMeasureLayers(it) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(32.dp),
                        modifier = Modifier.height(sizing.component(44.dp))
                    ) {
                        Icon(Icons.Default.DeleteSweep, null, modifier = Modifier.size(sizing.component(18.dp)))
                        Spacer(Modifier.width(sizing.spacing(8.dp)))
                        Text(txtDeleteTraces, fontSize = sizing.text(13.sp), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (isSharedPhotoSelectionMode) {
            fr.geotower.ui.components.LiquidGlassSurface(
                useLiveBackdrop = true,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(start = sizing.spacing(16.dp), end = sizing.spacing(16.dp), top = sizing.spacing(112.dp) + uploadBannerShift)
                    .fillMaxWidth()
                    .onGloballyPositioned { sharedPhotoBannerHeightPx = it.size.height },
                shape = RoundedCornerShape(20.dp),
                fallbackColor = MaterialTheme.colorScheme.primaryContainer,
                fallbackContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                fallbackShadowElevation = 6.dp,
                fallbackBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                glassContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                glassShadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(12.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.shared_photo_map_title),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = pluralStringResource(R.plurals.shared_photo_map_ready, pendingSharedPhotoCount, pendingSharedPhotoCount),
                            fontSize = sizing.text(13.sp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                    }
                    IconButton(onClick = { safeClick { cancelSharedPhotoSelection() } }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.appstrings_cancel),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        if (isComparatorSelectionMode) {
            fr.geotower.ui.components.LiquidGlassSurface(
                useLiveBackdrop = true,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(start = sizing.spacing(16.dp), end = sizing.spacing(16.dp), top = sizing.spacing(112.dp) + uploadBannerShift)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                fallbackColor = MaterialTheme.colorScheme.primaryContainer,
                fallbackContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                fallbackShadowElevation = 6.dp,
                fallbackBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                glassContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                glassShadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(12.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CellTower,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.site_comparator_pick_site, compareSlot),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = stringResource(R.string.map_comparator_tap_site),
                            fontSize = sizing.text(13.sp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                    }
                    IconButton(onClick = { safeClick { navController.popBackStack() } }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.appstrings_cancel),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        val canShowToolbox = showToolbox && !isPlannerMode && !isComparatorSelectionMode && !isSharedPhotoSelectionMode && !isStatsFilterMode && !isAdminAreaStatsMode
        val toolboxContent: @Composable () -> Unit = {
                    val toolboxOverlapsTopLeft = toolboxExpandsLeft &&
                        shareBoundsInRoot != null &&
                        toolboxBoundsInRoot != null &&
                        toolboxBoundsInRoot!!.top < shareBoundsInRoot!!.bottom
                    val availableBeforeTopLeft = if (toolboxOverlapsTopLeft) {
                        containerMaxWidth - sizing.spacing(16.dp) - mapControlButtonDiameter - sizing.spacing(28.dp)
                    } else {
                        containerMaxWidth - sizing.spacing(32.dp)
                    }
                    Box(modifier = recordToolboxBounds) {
                        AntennaMapToolBox(
                            isToolboxExpanded = isToolboxExpanded,
                            onToggleToolbox = {
                        // On se contente de replier/déplier la toolbox : les éléments
                        // actifs (recherche, filtre ville, mesure, suivi, time slider…)
                        // restent ouverts. Leur fermeture propre passe désormais
                        // uniquement par leurs boutons respectifs.
                        isToolboxExpanded = !isToolboxExpanded
                            },
                            isSearchActive = isSearchActive,
                            onToggleSearch = {
                        if (canUseMapSearch) {
                            if (isSearchActive) {
                                closeSearchAndReload()
                            } else {
                                isSearchActive = true
                                if (toolboxExpandsLeft && containerMaxWidth < 560.dp) {
                                    isToolboxExpanded = false
                                }
                                // Ouvrir la barre pose le curseur dans le champ et lève le clavier.
                                searchAutoFocusPending = true
                            }
                        }
                    },
                            isMeasuringMode = isMeasuringMode,
                            onToggleMeasure = {
                        if (canUseMapMeasure) {
                            isMeasuringMode = !isMeasuringMode
                            if (isMeasuringMode && toolboxExpandsLeft) {
                                isToolboxExpanded = false
                            }
                            if (!isMeasuringMode) {
                                trackNearestAll = false
                                trackNearestFav = false
                                clearMeasureSelections()
                                mapViewRef?.let { refreshMeasureLayers(it) }
                            }
                        }
                    },
                            isTimeSliderActive = isTimeSliderVisible,
                            onToggleTimeSlider = {
                        isTimeSliderVisible = !isTimeSliderVisible
                        if (isTimeSliderVisible && toolboxExpandsLeft) {
                            isToolboxExpanded = false
                        }
                        AppConfig.timeSliderActive.value = isTimeSliderVisible
                        if (isTimeSliderVisible) {
                            viewModel.ensureOldestServiceDateLoaded()
                        } else {
                            timeSliderThreshold = null
                        }
                        AppConfig.timeSliderThreshold.value = if (isTimeSliderVisible) timeSliderThreshold else null
                        if (isMapLibreShown) {
                            map3dViewportReloadTrigger++
                        } else {
                            mapViewRef?.loadVisibleAntennas(viewModel)
                        }
                    },
                            onOpenLayers = { safeClick { if (canUseLayerSelector) showLayerSheet = true } },
                            onOpenSettings = {
                                safeClick {
                                    if (onPageSettingsClick?.invoke() != true) {
                                        showMapPageSettingsSheet = true
                                    }
                                }
                            },
                            onOpenTrips = { safeClick { if (canUseTrips) navController.navigate("trips") } },
                            onOpenCompassPage = { safeClick { if (canUseCompassPage) navController.navigate("compass") } },
                            showSearch = canUseMapSearch,
                    // La mesure disparaît pendant l'édition d'un trajet : les deux posent des
                    // points, et le planificateur passe devant dans le gestionnaire de tap. Laisser
                    // le bouton donnerait un mode qui s'allume sans rien faire.
                            showMeasure = canUseMapMeasure && !isPlannerMode,
                            showTrips = canUseTrips,
                            showCompassPage = canUseCompassPage,
                            showTimeSlider = timeSliderAvailable && !isPlannerMode,
                            showLayers = canUseLayerSelector,
                            expandLeft = toolboxExpandsLeft,
                            maxExpandedWidth = availableBeforeTopLeft
                                .coerceAtLeast(mapControlButtonDiameter)
                        )
                    }
                }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Même raison que la colonne d'infos : la barre du planificateur tient toute la
                // largeur du bas, ces boutons passeraient dessous.
                .padding(bottom = mapBottomControlsBasePadding + plannerLift, end = sizing.spacing(16.dp) + plannerNavRailEndPadding)
                .then(if (applyNavBarsPadding) Modifier.navigationBarsPadding() else Modifier)
                // Sert d'ancre au repère de position pendant le suivi : il se pose à la hauteur de
                // ces boutons plutôt qu'à une fraction d'écran choisie au hasard.
                .onGloballyPositioned {
                    navAnchorYPx = (it.positionInRoot().y + it.size.height / 2f).toInt()
                },
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(if (containerMaxHeight < 440.dp) 12.dp else 16.dp))
        ) {
            if (showCompactCompass && !isComparatorSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(mapControlButtonDiameter)
                        .then(recordCompassBounds)
                ) {
                    if (!hideCompassForToolbox) {
                        MapCompassButton(
                            azimuth = { azimuthState.floatValue },
                            mapOrientation = { mapOrientationState.floatValue },
                            followActive = if (tripMode == TRIP_MODE_FOLLOW) !navNorthUp else followOrientation,
                            hasCompassSensor = hasCompassSensor,
                            onToggleFollow = if (PowerProfile.isEco || (!hasCompassSensor && tripMode != TRIP_MODE_FOLLOW)) null else toggleFollowOrientation,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            safeClick { resetMapOrientation() }
                        }
                    }
                }
            }


                if (canShowToolbox && !placeToolboxLeftOfLocation) {
                    if (toolboxExpandsLeft && isSearchActive && !(isToolboxExpanded && containerMaxWidth < 560.dp)) {
                    // Paysage court : la barre vit en bas, mais la liste s'ouvre SOUS elle comme
                    // partout ailleurs. Les deux tiennent dans une colonne à elles, sans
                    // espacement propre et avec l'écart porté par la liste : une fois celle-ci
                    // repliée, plus rien ne décolle la barre du bas de l'écran.
                    val searchBarStartPadding = if (
                        shareBoundsInRoot != null &&
                        toolboxBoundsInRoot != null &&
                        toolboxBoundsInRoot!!.top < shareBoundsInRoot!!.bottom
                    ) {
                        sizing.spacing(16.dp) + mapControlButtonDiameter + sizing.spacing(12.dp)
                    } else {
                        sizing.spacing(16.dp)
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = searchBarStartPadding),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MapSearchBar(
                                query = searchQuery,
                                placeholder = txtSearchCityOrId,
                                onQueryChange = { searchQuery = it },
                                onSearch = {
                                    performSearch(searchQuery)
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier.weight(1f),
                                autoFocus = searchAutoFocusPending,
                                onAutoFocusHandled = { searchAutoFocusPending = false }
                            )
                            Spacer(modifier = Modifier.width(sizing.spacing(10.dp)))
                            toolboxContent()
                        }

                        AnimatedVisibility(
                            visible = showSearchSuggestions,
                            enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
                        ) {
                            val compactSuggestions = if (extractExplicitOperatorQuery(searchQuery) != null) {
                                searchSuggestions
                            } else {
                                searchSuggestions.take(MAP_SEARCH_SUGGESTION_COMPACT_COUNT)
                            }
                            MapSearchSuggestionList(
                                suggestions = compactSuggestions,
                                onSelect = { suggestion -> safeClick { applySearchSuggestion(suggestion) } },
                                maxHeight = 140.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = searchBarStartPadding, top = sizing.spacing(8.dp))
                            )
                        }
                    }
                } else if (!placeToolboxLeftOfLocation) {
                    toolboxContent()
                }
                }

            if (showZoomBtns) {
                val zoomControlShape = RoundedCornerShape(mapControlButtonDiameter / 2f)
                fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
                    modifier = Modifier.width(mapControlButtonDiameter),
                    shape = zoomControlShape,
                    fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
                    fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
                    fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                    glassShadowElevation = 8.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(zoomControlShape)
                    ) {
                        ZoomControlSegmentButton(
                            icon = Icons.Default.Add,
                            shape = RoundedCornerShape(
                                topStart = mapControlButtonDiameter / 2f,
                                topEnd = mapControlButtonDiameter / 2f,
                                bottomStart = 10.dp,
                                bottomEnd = 10.dp
                            ),
                            onClick = {
                                releaseNavCameraForManualZoom()
                                if (isMapLibreShown) {
                                    map3dZoom = (map3dZoom + 1.0).coerceAtMost(20.0)
                                    map3dRecenterTrigger++
                                } else {
                                    mapViewRef?.let { map ->
                                        val focusX = (map.width * (1f - splitRightFraction) * 0.5f).roundToInt()
                                        val focusY = map.height / 2
                                        map.controller.zoomInFixing(focusX, focusY)
                                    }
                                }
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.width(sizing.component(32.dp)),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                        ZoomControlSegmentButton(
                            icon = Icons.Default.Remove,
                            shape = RoundedCornerShape(
                                topStart = 10.dp,
                                topEnd = 10.dp,
                                bottomStart = mapControlButtonDiameter / 2f,
                                bottomEnd = mapControlButtonDiameter / 2f
                            ),
                            onClick = {
                                releaseNavCameraForManualZoom()
                                if (isMapLibreShown) {
                                    map3dZoom = (map3dZoom - 1.0).coerceAtLeast(2.0)
                                    map3dRecenterTrigger++
                                } else {
                                    mapViewRef?.let { map ->
                                        val focusX = (map.width * (1f - splitRightFraction) * 0.5f).roundToInt()
                                        val focusY = map.height / 2
                                        map.controller.zoomOutFixing(focusX, focusY)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            val showLocateControl = showLocationBtn && canUseMapLocation
            if (showLocateControl) {
                    val isLocTracking = isTrackingActive || (tripMode == TRIP_MODE_FOLLOW && navCameraLocked)
                    fr.geotower.ui.components.LiquidGlassSurface(
                        useLiveBackdrop = true,
                        shape = CircleShape,
                        fallbackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = AppConfig.floatingUiAlpha),
                        fallbackContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
                        fallbackBorder = BorderStroke(
                            width = if (isLocTracking) 2.dp else 1.dp,
                            color = if (isLocTracking) MaterialTheme.colorScheme.primary else AppConfig.floatingUiBorderColor()
                        ),
                        glassContentColor = if (isLocTracking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                        glassShadowElevation = 6.dp,
                        modifier = Modifier.size(mapControlButtonDiameter)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .clickable {
                                    safeClick {
                                // Localisation indisponible (permission coupée OU GPS éteint) : au lieu de tenter
                                // un recentrage qui échouerait en silence, on invite à la réactiver.
                                if (!isLocationReady) {
                                    onFixLocation()
                                    return@safeClick
                                }

                                if (isMapLibreShown) {
                                    locationOverlayRef?.setEnableAutoStop(false)
                                    locationOverlayRef?.enableMyLocation()
                                    val known = myCurrentLoc ?: locationOverlayRef?.myLocation
                                    if (tripMode == TRIP_MODE_FOLLOW) {
                                        navCameraLocked = true
            navNorthUp = false
                                        if (known != null) {
                                            map3dLat = known.latitude
                                            map3dLon = known.longitude
                                            map3dZoom = (NAV_FOLLOW_ZOOM - mapLibreZoomOffset).coerceIn(2.0, 20.0)
                                            map3dRecenterTrigger++
                                        }
                                    } else {
                                        isTrackingActive = true
                                        if (known != null) {
                                            map3dLat = known.latitude
                                            map3dLon = known.longitude
                                            map3dZoom = (preferredLocationZoom() - mapLibreZoomOffset).coerceIn(2.0, 20.0)
                                            map3dRecenterTrigger++
                                        } else {
                                            Toast.makeText(context, txtLocationNotFound, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    return@safeClick
                                }

                                val map = mapViewRef
                                val locationOverlay = locationOverlayRef

                                if (map == null || locationOverlay == null) {
                                    Toast.makeText(context, txtLocationNotFound, Toast.LENGTH_SHORT).show()
                                    return@safeClick
                                }

                                fun centerOnLocation(location: GeoPoint) {
                                    val zoom = preferredLocationZoom()
                                    currentZoom = zoom
                                    currentLat = location.latitude
                                    // Survol plutôt que saut : on voit d'où l'on vient, et l'appui sur
                                    // le bouton se lit même quand on est déjà à peu près au bon endroit.
                                    if (swoopMapTo(map, location.latitude, location.longitude, zoom)) {
                                        return
                                    }
                                    map.controller.stopAnimation(false)
                                    map.controller.animateTo(location, zoom, 450L)
                                }

                                // Suivi de tournée : c'est notre caméra qui tient la vue (cap de marche
                                // en haut, position en bas). Le bouton se contente de la rattacher —
                                // lancer en plus la poursuite d'osmdroid recentrerait au milieu de
                                // l'écran et écraserait ce cadrage.
                                if (tripMode == TRIP_MODE_FOLLOW) {
                                    navCameraLocked = true
            navNorthUp = false
                                    // Poser la caméra ICI, tout de suite. Se contenter de la rattacher
                                    // laissait la vue là où le doigt l'avait emmenée quand la boucle
                                    // d'images dort — c'est-à-dire dès qu'on est à l'arrêt. Le survol
                                    // ramène en montrant le chemin, au lieu de téléporter.
                                    val known = myCurrentLoc ?: locationOverlay.myLocation
                                    if (known != null) {
                                        applyNavigationCamera(
                                            map = map,
                                            latitude = known.latitude,
                                            longitude = known.longitude,
                                            snapOrientation = true,
                                            zoom = NAV_FOLLOW_ZOOM,
                                            swoop = true
                                        )
                                    } else {
                                        map.controller.setZoom(NAV_FOLLOW_ZOOM)
                                    }
                                    return@safeClick
                                }

                                // Un seul effet : le bouton lance la poursuite, il ne l'arrête jamais.
                                // C'est le glissement du doigt sur la carte qui rend la main (cf.
                                // `onUserPan`) : on n'est plus bloqué sur sa position jusqu'à un second
                                // appui. Rappuyer pendant la poursuite se contente donc de recadrer.
                                isTrackingActive = true
                                locationOverlay.setEnableAutoStop(false)
                                locationOverlay.enableMyLocation()
                                // En mode fluide, le recentrage est piloté image par image par la couche
                                // de rendu : laisser en plus osmdroid animer la carte à chaque relevé
                                // ferait tourner deux poursuites concurrentes.
                                if (!smoothLocationEnabled) {
                                    locationOverlay.enableFollowLocation()
                                }

                                val known = locationOverlay.myLocation ?: myCurrentLoc
                                if (known != null) {
                                    centerOnLocation(known)
                                } else {
                                    // Pas encore de relevé : on cadre au premier qui tombe plutôt que de
                                    // laisser l'appui sans effet visible.
                                    locationOverlay.runOnFirstFix {
                                        locationOverlay.myLocation?.let { firstLocation ->
                                            map.post { centerOnLocation(firstLocation) }
                                        }
                                    }
                                }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val locationIcon = when {
                                !isLocationReady -> Icons.Default.LocationDisabled // Localisation coupée : icône barrée
                                isLocTracking -> Icons.Default.MyLocation
                                else -> Icons.Outlined.MyLocation
                            }
                            Icon(
                                imageVector = locationIcon,
                                contentDescription = stringResource(R.string.appstrings_locate),
                                tint = if (isLocTracking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(sizing.component(24.dp))
                            )
                        }
                    }
            }
        }

        if (canShowToolbox && placeToolboxLeftOfLocation) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        bottom = mapBottomControlsBasePadding + plannerLift,
                        end = sizing.spacing(16.dp) + plannerNavRailEndPadding + mapControlButtonDiameter + sizing.spacing(12.dp)
                    )
                    .then(if (applyNavBarsPadding) Modifier.navigationBarsPadding() else Modifier)
            ) {
                toolboxContent()
            }
        }

        val mapBottomSliderPadding = if (isBottomNavBarVisible) {
            bottomBarPadding + sizing.spacing(12.dp)
        } else {
            0.dp
        }

        // Le slider temporel s'efface pendant l'édition d'un trajet : les deux barres occupent le
        // même bas d'écran, et le planificateur est un mode focalisé.
        if (isTimeSliderVisible && !isPlannerMode) {
            MapTimeSliderBar(
                oldestDateInt = oldestServiceDate?.toIntOrNull()?.coerceAtLeast(19910101) ?: 19910101,
                newestDateInt = todayDateInt,
                thresholdInt = timeSliderThreshold,
                countsByOperator = timeSliderStats.countsByOperator,
                undatedCount = timeSliderStats.undated,
                onThresholdChange = {
                    timeSliderThreshold = it
                    AppConfig.timeSliderThreshold.value = it
                },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        start = sizing.spacing(12.dp),
                        end = mapControlButtonDiameter + sizing.spacing(24.dp),
                        bottom = mapBottomSliderPadding
                    )
                    .then(if (applyNavBarsPadding) Modifier.navigationBarsPadding() else Modifier)
                    .onGloballyPositioned { timeSliderBarHeightPx = it.size.height }
            )
        }

        plannerPlan?.let { plan ->
            MapScreenTripOverlay(
                plan = plan,
                tripMode = tripMode,
                onTripModeChange = { tripMode = it },
                plannerFollowStatus = plannerFollowStatus,
                plannerApproachLoading = plannerApproachLoading,
                plannerBusy = plannerBusy,
                plannerRouteErrorRes = plannerRouteErrorRes,
                onRetryRoute = { plannerRouteRetryTrigger++ },
                savePlan = { savePlan(it) },
                mapViewRef = mapViewRef,
                refreshTripLayers = { refreshTripLayers(it) },
                onLeaveTripEditing = leaveTripEditing,
                plannerInsertAfterIndex = plannerInsertAfterIndex,
                onPlannerInsertAfterIndexChange = { plannerInsertAfterIndex = it },
                onTripBarHeightChange = { tripBarHeightPx = it },
                plannerAskToSave = plannerAskToSave,
                onPlannerAskToSaveChange = { plannerAskToSave = it },
                plannerSaving = plannerSaving,
                onPlannerSavingChange = { plannerSaving = it },
                context = context,
                locale = configuration.locales[0],
                onDiscardTripEditing = discardTripEditing,
                onNavigateBackAfterSave = { safeBackNavigation.navigateBack() },
                plannerStepMenuIndex = plannerStepMenuIndex,
                onPlannerStepMenuIndexChange = { plannerStepMenuIndex = it },
                mutateTripSteps = { mutateTripSteps(it) },
                tripArrivalStepIndex = tripArrivalStepIndex,
                onTripArrivalStepIndexChange = { tripArrivalStepIndex = it },
                tripArrivalSupports = tripArrivalSupports,
                tripArrivalLoading = tripArrivalLoading,
                tripArrivalNote = tripArrivalNote,
                onTripArrivalNoteChange = { tripArrivalNote = it },
                canUploadTripPhotos = canUploadTripPhotos,
                commitTripArrivalNote = { commitTripArrivalNote(it) },
                openTripPhotoUpload = { id, idx, sup, ops -> openTripPhotoUpload(id, idx, sup, ops) }
            )
        }

        // Sur écran court ou en paysage, la colonne bas-gauche peut remonter jusqu'aux boutons
        // haut-gauche (Partage / FR / 3D) ou chevaucher la toolbox dépliée à l'horizontale :
        // on masque d'abord la légende, puis le compteur, en gardant l'échelle et l'attribution
        // visibles autant que possible.
        val checkTopLeftOverlap = (isLandscapeLayout || containerMaxHeight < 600.dp) &&
            shareButtonBottomPx > 0f &&
            scaleAndAttrTopPx > 0f
        val hideLegendForTopLeft = !isLegendExpandedInMap &&
            checkTopLeftOverlap &&
            (scaleAndAttrTopPx - speedometerHeightPx - legendHeightPx) < shareButtonBottomPx
        val hideSpeedometerForTopLeft = checkTopLeftOverlap &&
            (scaleAndAttrTopPx - speedometerHeightPx) < shareButtonBottomPx
        val infoColumnMasksShare = checkTopLeftOverlap &&
            scaleAndAttrTopPx < shareButtonBottomPx
        val toolboxOverlapsInfoColumn = toolboxExpandsLeft &&
            isToolboxExpanded &&
            toolboxBoundsInRoot != null &&
            infoColumnTopPx > 0f &&
            infoColumnBottomPx > 0f &&
            toolboxBoundsInRoot!!.top < infoColumnBottomPx &&
            toolboxBoundsInRoot!!.bottom > infoColumnTopPx &&
            toolboxBoundsInRoot!!.left < infoColumnRightPx
        val infoColumnAlpha by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (infoColumnMasksShare || toolboxOverlapsInfoColumn) 0f else 1f,
            label = "infoColumnAlpha"
        )

        val timeSliderLift = when {
            !isTimeSliderVisible || isPlannerMode -> 0.dp
            timeSliderBarHeightPx > 0 -> {
                val measuredHeight = with(androidx.compose.ui.platform.LocalDensity.current) {
                    timeSliderBarHeightPx.toDp()
                }
                (mapBottomSliderPadding + measuredHeight + sizing.spacing(8.dp) - mapBottomControlsBasePadding)
                    .coerceAtLeast(0.dp)
            }
            else -> sizing.component(140.dp)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = sizing.spacing(16.dp),
                    bottom = mapBottomControlsBasePadding + timeSliderLift + plannerLift
                )
                .then(if (applyNavBarsPadding) Modifier.navigationBarsPadding() else Modifier)
                .onGloballyPositioned {
                    val pos = it.positionInRoot()
                    infoColumnTopPx = pos.y
                    infoColumnBottomPx = pos.y + it.size.height
                    infoColumnRightPx = pos.x + it.size.width
                }
                .alpha(infoColumnAlpha),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(fr.geotower.ui.components.GEO_TOWER_MAP_OVERLAY_SPACING))
        ) {
            // Pilule de légende au-dessus du compteur de vitesse (descend si compteur/échelle/crédits sont masqués)
            MapLegendControl(
                visible = !hideMapChrome && !isComparatorSelectionMode && !hideLegendForTopLeft,
                activeMapCountry = activeMapCountry,
                showSignalQuestCoverageRuler = canUseSignalQuestCoverage && AppConfig.showSignalQuestCoveragePoints.value,
                shareButtonBottomPx = shareButtonBottomPx,
                isMeasuringMode = isMeasuringMode,
                hideMapControlsForSuggestions = hideMapControlsForSuggestions,
                measureDrawerAnchoredTop = measureDrawerAnchoredTop,
                measureDrawerBoundsInRoot = measureDrawerBoundsInRoot,
                measureInfoBottomPx = measureInfoBottomPx,
                measureInfoLeftPx = measureInfoLeftPx,
                onPillHeightChanged = { legendHeightPx = it },
                onExpandedChange = { isLegendExpandedInMap = it }
            )

            // Le compteur reste pendant le suivi : c'est une information de conduite, comme sur les
            // applis de guidage. Il ne disparaît qu'en consultation et en édition.
            if (AppConfig.showSpeedometer.value && (!isPlannerMode || tripMode == TRIP_MODE_FOLLOW) && !hideSpeedometerForTopLeft) {
                Box(
                    modifier = Modifier.onGloballyPositioned {
                        if (it.size.height > 0) {
                            speedometerHeightPx = it.size.height.toFloat()
                        }
                    }
                ) {
                    fr.geotower.ui.components.MapSpeedometer(speedKmH = currentSpeedKmH)
                }
            }

            Column(
                modifier = Modifier.onGloballyPositioned {
                    scaleAndAttrTopPx = it.positionInRoot().y
                },
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(fr.geotower.ui.components.GEO_TOWER_MAP_OVERLAY_SPACING))
            ) {
            if (showScale && !isPlannerMode) {
                fr.geotower.ui.components.GeoTowerMapScaleBar(zoom = currentZoom, latitude = currentLat)
            }

            if (showAttribution) {
                // On crédite le fond RÉELLEMENT affiché (effectiveProvider) : la bascule
                // silencieuse en hors-ligne change les tuiles sans toucher à mapProvider.
                val usesOpenFreeMapVector = is3DMode || (isMapLibre2DActive && mapLibreUseVector)
                val attributionText = if (usesOpenFreeMapVector) "© OpenFreeMap © OpenStreetMap" else MapUtils.MapAttribution.text(effectiveProvider, ignStyle)
                val attributionUrl = if (usesOpenFreeMapVector) "https://openfreemap.org" else MapUtils.MapAttribution.url(effectiveProvider, ignStyle)

                fr.geotower.ui.components.GeoTowerMapAttributionBadge(
                    attributionText = attributionText,
                    attributionUrl = attributionUrl,
                    showFrenchFlag = effectiveProvider == 0 && !is3DMode,
                    clickable = !(infoColumnMasksShare || toolboxOverlapsInfoColumn)
                )
            }
            }
        }

        // Barre de chargement animée collée tout en bas de l'écran, signalant la recherche des sites
        MapBottomLoadingBar(
            visible = isLoading || isAdminAreaStatsLoading || isSignalQuestCoverageLoading,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(10f)
        )
        }

        }
    }


        if (showLayerSheet && canUseLayerSelector) {
            val isOnline = remember(showLayerSheet) { isNetworkAvailable(context) }
            val hasOfflineMaps = remember(showLayerSheet) {
                val offlineDir = java.io.File(context.getExternalFilesDir(null), "maps")
                val files = offlineDir.listFiles { file -> file.extension == "map" && file.length() > 0L }
                !files.isNullOrEmpty()
            }

            LaunchedEffect(showLayerSheet) {
                if (showLayerSheet) {
                    val offlineDir = java.io.File(context.getExternalFilesDir(null), "maps")
                    mapFiles = offlineDir.listFiles { file -> file.extension == "map" && file.length() > 0L } ?: emptyArray()
                }
            }

            val txtOfflineMessage = stringResource(R.string.appstrings_offline_message)

            fr.geotower.ui.components.GeoTowerModalBottomSheet(
                onDismissRequest = { showLayerSheet = false },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = sizing.spacing(24.dp)).padding(bottom = sizing.spacing(24.dp))
                ) {
                    if (is3DMode || (isMapLibre2DActive && mapLibreUseVector)) {
                        val selected3d = if (map3dStyleId != -1) map3dStyleId else if (ignStyle == 1) 1 else 0
                        Text(
                            text = stringResource(R.string.appstrings_map_3d_style_title),
                            style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = sizing.spacing(12.dp))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
                                MapLayerButton(stringResource(R.string.appstrings_map_3d_style_liberty), selected3d == 0, Modifier.weight(1f)) {
                                    map3dStyleId = 0
                                    prefs.edit().putInt("map_3d_style_id", 0).apply()
                                    AppConfig.ignStyle.value = 0
                                    prefs.edit().putInt("ign_style", 0).apply()
                                }
                                MapLayerButton(stringResource(R.string.appstrings_map_3d_style_dark), selected3d == 1, Modifier.weight(1f)) {
                                    map3dStyleId = 1
                                    prefs.edit().putInt("map_3d_style_id", 1).apply()
                                    AppConfig.ignStyle.value = 1
                                    prefs.edit().putInt("ign_style", 1).apply()
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
                                MapLayerButton(stringResource(R.string.appstrings_map_3d_style_positron), selected3d == 2, Modifier.weight(1f)) {
                                    map3dStyleId = 2
                                    prefs.edit().putInt("map_3d_style_id", 2).apply()
                                }
                                MapLayerButton(stringResource(R.string.appstrings_map_3d_style_bright), selected3d == 3, Modifier.weight(1f)) {
                                    map3dStyleId = 3
                                    prefs.edit().putInt("map_3d_style_id", 3).apply()
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))
                        ) {
                            if (isOnline) {
                                val isIgnAvailableHere = isMapProviderEnabled(0) &&
                                    activeMapCountry != fr.geotower.data.db.DatabaseCountry.CA
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
                                    if (isMapProviderEnabled(1)) {
                                        MapLayerButton(txtMapOsmLayer, effectiveProvider == 1, Modifier.weight(1f)) {
                                            AppConfig.mapProvider.value = 1
                                            prefs.edit().putInt("map_provider", 1).apply()
                                            effectiveProvider = 1
                                            mapViewRef?.loadVisibleAntennas(viewModel)
                                        }
                                    }
                                    if (isIgnAvailableHere) {
                                        MapLayerButton(txtMapIgnLayer, effectiveProvider == 0, Modifier.weight(1f)) {
                                            AppConfig.mapProvider.value = 0
                                            prefs.edit().putInt("map_provider", 0).apply()
                                            effectiveProvider = 0
                                            mapViewRef?.loadVisibleAntennas(viewModel)
                                        }
                                    } else if (isMapProviderEnabled(3)) {
                                        MapLayerButton(txtMapTopo, effectiveProvider == 3, Modifier.weight(1f)) {
                                            AppConfig.mapProvider.value = 3
                                            prefs.edit().putInt("map_provider", 3).apply()
                                            effectiveProvider = 3
                                            mapViewRef?.loadVisibleAntennas(viewModel)
                                        }
                                    }
                                }
                                if (isIgnAvailableHere && isMapProviderEnabled(3)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
                                        MapLayerButton(txtMapTopo, effectiveProvider == 3, Modifier.weight(1f)) {
                                            AppConfig.mapProvider.value = 3
                                            prefs.edit().putInt("map_provider", 3).apply()
                                            effectiveProvider = 3
                                            mapViewRef?.loadVisibleAntennas(viewModel)
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = sizing.spacing(16.dp),
                                            vertical = sizing.spacing(14.dp)
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(sizing.component(40.dp))
                                                .background(
                                                    MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.WifiOff,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(sizing.component(22.dp))
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(sizing.spacing(14.dp)))
                                        Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(2.dp))) {
                                            Text(
                                                text = txtOfflineMessage,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Bold,
                                                style = sizing.textStyle(MaterialTheme.typography.titleSmall)
                                            )
                                            if (!(hasOfflineMaps && isMapProviderEnabled(4))) {
                                                Text(
                                                    text = stringResource(R.string.appstrings_no_offline_maps_installed)
                                                        .removePrefix("(")
                                                        .removeSuffix(")"),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (hasOfflineMaps && isMapProviderEnabled(4)) {
                                MapLayerButton(txtMapOfflineLayer, mapProvider == 4, Modifier.fillMaxWidth()) {
                                    AppConfig.mapProvider.value = 4
                                    prefs.edit().putInt("map_provider", 4).apply()
                                    effectiveProvider = 4
                                    mapViewRef?.loadVisibleAntennas(viewModel)
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isOnline && (effectiveProvider == 0 || effectiveProvider == 1),
                            enter = fadeIn() + slideInHorizontally(initialOffsetX = { it }) + expandVertically(expandFrom = Alignment.Top),
                            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it }) + shrinkVertically(shrinkTowards = Alignment.Top)
                        ) {
                            Column {
                                Spacer(Modifier.height(sizing.spacing(12.dp)))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
                                    MapLayerButton(txtMapLight, ignStyle == 0, Modifier.weight(1f)) {
                                        AppConfig.ignStyle.value = 0; prefs.edit().putInt("ign_style", 0).apply()
                                    }
                                    MapLayerButton(txtMapDark, ignStyle == 1, Modifier.weight(1f)) {
                                        AppConfig.ignStyle.value = 1; prefs.edit().putInt("ign_style", 1).apply()
                                    }
                                    if (mapProvider == 0 || mapProvider == 1) {
                                        MapLayerButton(txtMapSatellite, ignStyle == 2, Modifier.weight(1f)) {
                                            AppConfig.ignStyle.value = 2; prefs.edit().putInt("ign_style", 2).apply()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!is3DMode && is3DSupported && isOnline && effectiveProvider != 4) {
                        Spacer(Modifier.height(sizing.spacing(16.dp)))
                        HorizontalDivider()
                        Spacer(Modifier.height(sizing.spacing(12.dp)))
                        val onToggleMapLibre2D: (Boolean) -> Unit = { next ->
                            if (next) {
                                val center = mapViewRef?.mapCenter ?: GeoPoint(currentLat, map3dLon)
                                map3dLat = center.latitude
                                map3dLon = center.longitude
                                map3dZoom = ((mapViewRef?.zoomLevelDouble ?: currentZoom) - mapLibreZoomOffset).coerceIn(2.0, 20.0)
                                map3dBearing = -(mapViewRef?.mapOrientation ?: 0f)
                                mapViewRef?.onPause()
                                if (showLocationMarker) {
                                    locationOverlayRef?.enableMyLocation()
                                }
                            } else {
                                mapViewRef?.let { map ->
                                    map.onResume()
                                    map.controller.setCenter(GeoPoint(map3dLat, map3dLon))
                                    val osmZoom = (map3dZoom + mapLibreZoomOffset).coerceIn(2.0, 21.0)
                                    map.controller.setZoom(osmZoom)
                                    map.mapOrientation = -map3dBearing
                                    currentLat = map3dLat
                                    currentZoom = osmZoom
                                    mapOrientationState.floatValue = map3dBearing
                                    map.invalidate()
                                    map.loadVisibleAntennas(viewModel)
                                }
                            }
                            AppConfig.useMapLibre2D.value = next
                            prefs.edit().putBoolean(AppConfig.PREF_USE_MAPLIBRE_2D, next).apply()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleMapLibre2D(!useMapLibre2D) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = sizing.spacing(12.dp))) {
                                Text(
                                    text = stringResource(R.string.maplibre_2d_engine_title),
                                    style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.maplibre_2d_engine_desc),
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            GeoTowerSwitch(
                                checked = useMapLibre2D,
                                onCheckedChange = onToggleMapLibre2D
                            )
                        }
                        if (useMapLibre2D) {
                            Spacer(Modifier.height(sizing.spacing(12.dp)))
                            HorizontalDivider()
                            Spacer(Modifier.height(sizing.spacing(12.dp)))
                            val onToggleVector: (Boolean) -> Unit = { nextVector ->
                                AppConfig.mapLibreUseVector.value = nextVector
                                prefs.edit().putBoolean(AppConfig.PREF_MAPLIBRE_USE_VECTOR, nextVector).apply()
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleVector(!mapLibreUseVector) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = sizing.spacing(12.dp))) {
                                    Text(
                                        text = stringResource(R.string.maplibre_vector_style_title),
                                        style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.maplibre_vector_style_desc),
                                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                GeoTowerSwitch(
                                    checked = mapLibreUseVector,
                                    onCheckedChange = onToggleVector
                                )
                            }
                        }
                    }
                }
            }
        }
        if (showSettingsSheet) {
            val currentCenter = if (isMapLibreShown) {
                map3dLat to map3dLon
            } else {
                val center = mapViewRef?.mapCenter ?: lastStableMapCenter
                if (center != null) {
                    center.latitude to center.longitude
                } else {
                    viewModel.viewportCenter.value
                }
            }
            MapSettingsSheet(
                onDismiss = { showSettingsSheet = false },
                onOpenFhMap = {
                    showSettingsSheet = false
                    navController.navigate(fr.geotower.ui.screens.fh.FH_MAP_ROUTE) {
                        launchSingleTop = true
                    }
                },
                mapCenterLat = currentCenter?.first,
                mapCenterLon = currentCenter?.second
            )
        }
        if (showActiveFiltersDialog) {
            ActiveMapFiltersDialog(
                summary = activeMapFilterSummary.orEmpty(),
                onDisable = {
                    MapFilterDefaults.applyReference(
                        prefs = prefs,
                        reference = MapFilterDefaults.reference(prefs)
                    )
                    showActiveFiltersDialog = false
                },
                onMakePermanent = {
                    MapFilterDefaults.persistCurrentAsDefault(prefs)
                    showActiveFiltersDialog = false
                },
                onDismiss = { showActiveFiltersDialog = false }
            )
        }
        MapPageSettingsSheets(
            showMapPageSettingsSheet = showMapPageSettingsSheet,
            onShowMapPageSettingsSheetChange = { showMapPageSettingsSheet = it },
            showMapFiltersDefaultsSheet = showMapFiltersDefaultsSheet,
            onShowMapFiltersDefaultsSheetChange = { showMapFiltersDefaultsSheet = it },
            prefs = prefs,
            showLocationBtn = showLocationBtn,
            onShowLocationBtnChange = { showLocationBtn = it },
            showLocationMarker = showLocationMarker,
            showZoomBtns = showZoomBtns,
            onShowZoomBtnsChange = { showZoomBtns = it },
            showToolbox = showToolbox,
            onShowToolboxChange = { showToolbox = it },
            showCompass = showCompass,
            onShowCompassChange = { showCompass = it },
            mapRotationEnabled = mapRotationEnabled,
            applyFollowOrientation = applyFollowOrientation,
            showScale = showScale,
            onShowScaleChange = { showScale = it },
            showAttribution = showAttribution,
            onShowAttributionChange = { showAttribution = it },
            pageSettingsSheetState = pageSettingsSheetState,
            useOneUi = uiStyle.useOneUi,
            bubbleColor = uiStyle.bubbleColor
        )
    }
    MapScreenOverlayDialogsAndSnackbar(
        showColorWarningDialog = showColorWarningDialog,
        onShowColorWarningDialogChange = { showColorWarningDialog = it },
        txtWarningTitle = txtWarningTitle,
        txtLightColorWarning = txtLightColorWarning,
        txtDoNotShowAgain = txtDoNotShowAgain,
        txtUnderstood = txtUnderstood,
        dontShowAgainChecked = dontShowAgainChecked,
        onDontShowAgainCheckedChange = { dontShowAgainChecked = it },
        prefs = prefs,
        onHideColorWarningChange = { hideColorWarning = it },
        showMeasureSearchBlockedDialog = showMeasureSearchBlockedDialog,
        onShowMeasureSearchBlockedDialogChange = { showMeasureSearchBlockedDialog = it },
        supportChoices = supportChoices,
        onSupportChoicesChange = { supportChoices = it },
        onOpenSupportDetail = { rep -> openSupportDetailFromMap(mapViewRef, rep) },
        hideSiteChoices = hideSiteChoices,
        onHideSiteChoicesChange = { hideSiteChoices = it },
        hideSiteAddress = hideSiteAddress,
        isMapLibreShown = isMapLibreShown,
        onIncrementMapLibreViewportReload = { map3dViewportReloadTrigger++ },
        hiddenSitesSnackbarHostState = hiddenSitesSnackbarHostState,
        hiddenSitesConfirmation = hiddenSitesConfirmation,
        hiddenSitesOpenSettings = hiddenSitesOpenSettings,
        onNavigateHiddenSites = {
            navController.navigate("hidden_sites") {
                launchSingleTop = true
            }
        },
        showCityStatsPopup = showCityStatsPopup,
        onShowCityStatsPopupChange = { showCityStatsPopup = it },
        statsLoading = statsLoading,
        statsAntennas = statsAntennas,
        adminAreaName = currentAdminArea?.name,
        showCityStatsDetail = showCityStatsDetail,
        onShowCityStatsDetailChange = { showCityStatsDetail = it },
        statsAntennasForDetail = statsAntennasForDetail,
        restrictToMainCity = currentAdminArea == null,
        viewModel = viewModel,
        splitRightFraction = splitRightFraction,
        hasRightMapControls = showZoomBtns || (showLocationBtn && canUseMapLocation) || showToolbox,
        bottomLeftOverlayClearance = run {
            val scaleHeight = if (showScale && !isPlannerMode) sizing.component(36.dp) else 0.dp
            val attributionHeight = if (showAttribution) sizing.component(28.dp) else 0.dp
            val gapBetween = if (showScale && !isPlannerMode && showAttribution) sizing.spacing(fr.geotower.ui.components.GEO_TOWER_MAP_OVERLAY_SPACING) else 0.dp
            val total = scaleHeight + attributionHeight + gapBetween
            if (total > 0.dp) total + sizing.spacing(12.dp) else 0.dp
        }
    )
}

@Composable
private fun MapLayerButton(text: String, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(onClick = onClick, modifier = modifier.height(sizing.component(56.dp)), shape = RoundedCornerShape(sizing.component(14.dp)), color = bgColor) {
        Box(contentAlignment = Alignment.Center) { Text(text = text, color = textColor, fontWeight = FontWeight.SemiBold, fontSize = sizing.text(14.sp)) }
    }
}

@Composable
private fun MapSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
    onAutoFocusHandled: () -> Unit = {},
    showTrailingSearchButton: Boolean = true,
    trailingReservedWidth: Dp = 0.dp
) {
    val sizing = LocalGeoTowerUiSizing.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(autoFocus) {
        if (!autoFocus) return@LaunchedEffect
        // La barre entre en fondu : sans attendre la première image, le nœud de focus n'est pas
        // encore posé et la demande partirait dans le vide.
        withFrameNanos { }
        focusRequester.requestFocus()
        // Le focus suffit d'ordinaire à lever le clavier, mais pas quand la vue vient d'apparaître :
        // on le demande explicitement.
        keyboardController?.show()
        onAutoFocusHandled()
    }

    fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
        modifier = modifier.height(mapSearchBarHeight),
        shape = RoundedCornerShape(mapSearchBarHeight / 2f),
        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
        fallbackShadowElevation = sizing.component(3.dp + 5.dp * AppConfig.floatingUiOpacityProgress),
        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
        glassShadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onSearch,
                modifier = Modifier
                    .padding(start = sizing.spacing(4.dp))
                    .size(sizing.component(44.dp))
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = stringResource(R.string.appstrings_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = sizing.text(16.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = sizing.text(16.sp)
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSearch = { onSearch() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }

            if (showTrailingSearchButton) {
                IconButton(
                    onClick = onSearch,
                    modifier = Modifier
                        .size(mapControlButtonDiameter)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = stringResource(R.string.appstrings_search),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(sizing.component(26.dp))
                    )
                }
            } else if (trailingReservedWidth > 0.dp) {
                Spacer(modifier = Modifier.width(trailingReservedWidth))
            }
        }
    }
}

/**
 * Liste des suggestions, ouverte sous la barre de recherche.
 *
 * Volontairement courte : elle se pose sur la boussole, le bouton de partage et le tiroir de mesure,
 * que la carte efface le temps qu'elle est ouverte plutôt que de les laisser derrière.
 */
@Composable
private fun MapSearchSuggestionList(
    suggestions: List<MapSearchSuggestion>,
    onSelect: (MapSearchSuggestion) -> Unit,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 280.dp
) {
    val sizing = LocalGeoTowerUiSizing.current
    fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
        modifier = modifier,
        shape = RoundedCornerShape(sizing.component(20.dp)),
        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
        fallbackShadowElevation = sizing.component(3.dp + 5.dp * AppConfig.floatingUiOpacityProgress),
        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
        glassShadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = sizing.component(maxHeight))
                .verticalScroll(rememberScrollState())
                .padding(vertical = sizing.spacing(6.dp))
        ) {
            suggestions.forEachIndexed { index, suggestion ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = sizing.spacing(16.dp)),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        thickness = sizing.component(0.5.dp)
                    )
                }
                MapSearchSuggestionRow(suggestion = suggestion) { onSelect(suggestion) }
            }
        }
    }
}

@Composable
private fun MapSearchSuggestionRow(suggestion: MapSearchSuggestion, onClick: () -> Unit) {
    val sizing = LocalGeoTowerUiSizing.current

    val context = androidx.compose.ui.platform.LocalContext.current
    val title = when (suggestion) {
        is MapSearchSuggestion.Commune -> suggestion.name
        is MapSearchSuggestion.AdminArea -> suggestion.area.name
        is MapSearchSuggestion.Site -> suggestion.site.idAnfr
        is MapSearchSuggestion.RadioSite -> suggestion.marker.actorLabel?.takeIf { it.isNotBlank() }
            ?: suggestion.marker.stationId.takeIf { it.isNotBlank() }
            ?: suggestion.marker.supportId
        is MapSearchSuggestion.Operator -> suggestion.spec.label
    }
    val subtitle = when (suggestion) {
        is MapSearchSuggestion.Commune -> when {
            suggestion.departmentName == null -> null
            suggestion.departmentCode == null -> suggestion.departmentName
            else -> "${suggestion.departmentName} (${suggestion.departmentCode})"
        }
        is MapSearchSuggestion.AdminArea -> stringResource(
            when (suggestion.area.kind) {
                FrenchAdminAreas.Kind.DEPARTMENT -> R.string.map_search_suggestion_department
                FrenchAdminAreas.Kind.REGION -> R.string.map_search_suggestion_region
                FrenchAdminAreas.Kind.PROVINCE -> R.string.map_search_suggestion_province
            }
        )
        is MapSearchSuggestion.Site -> suggestion.site.operateur
        is MapSearchSuggestion.RadioSite -> {
            val parts = listOfNotNull(
                suggestion.marker.stationId.takeIf { it.isNotBlank() }?.let { "Station $it" },
                suggestion.marker.supportId.takeIf { it.isNotBlank() }?.let { "Support $it" },
                RadioServiceMasks.labelFor(context, suggestion.marker.serviceMask)
            )
            parts.joinToString(" • ")
        }
        is MapSearchSuggestion.Operator -> stringResource(R.string.map_search_suggestion_operator)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(10.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val iconSize = sizing.component(22.dp)
        if (suggestion is MapSearchSuggestion.Operator) {
            // Pastille aux couleurs de l'opérateur, comme partout ailleurs dans l'app : c'est le
            // repère le plus lisible, une icône générique ne dirait pas lequel.
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .background(Color(suggestion.spec.colorArgb), CircleShape)
            )
        } else {
            Icon(
                imageVector = when (suggestion) {
                    is MapSearchSuggestion.Commune -> Icons.Default.LocationCity
                    is MapSearchSuggestion.AdminArea -> Icons.Default.Flag
                    is MapSearchSuggestion.RadioSite -> Icons.Default.Radio
                    else -> Icons.Default.CellTower
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(iconSize)
            )
        }

        Spacer(modifier = Modifier.width(sizing.spacing(14.dp)))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = sizing.text(15.sp),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = sizing.text(12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SmallFloatingButton(icon: ImageVector, desc: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val sizing = LocalGeoTowerUiSizing.current
    fr.geotower.ui.components.LiquidGlassSurface(
        useLiveBackdrop = true,
        shape = CircleShape,
        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(4.dp),
        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
        glassShadowElevation = 8.dp,
        modifier = modifier.size(mapControlButtonDiameter)
    ) {
        // Taille explicite : sans ca l'icone garde le 24.dp par defaut de Material et ne suit
        // pas le bouton quand le slider grossit.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, desc, modifier = Modifier.size(sizing.component(24.dp)))
        }
    }
}

@Composable
private fun ZoomControlSegmentButton(
    icon: ImageVector,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(mapControlButtonDiameter)
            .clip(shape),
        shape = shape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(sizing.component(26.dp)))
        }
    }
}

private fun handleRadioSupportNavigation(
    map: MapView?,
    marker: RadioMapMarker,
    prefs: android.content.SharedPreferences,
    plannedTripId: String?,
    isMapLibreShown: Boolean,
    submittedSearchQuery: String?,
    pendingSharedPhotoDraftId: String?,
    navController: NavController,
    onSupportClick: ((supportId: String, operator: String?, latitude: Double, longitude: Double) -> Boolean)?
): Boolean {
    prefs.edit().apply {
        putFloat("clicked_lat", marker.latitude.toFloat())
        putFloat("clicked_lon", marker.longitude.toFloat())
        if (plannedTripId.isNullOrBlank()) {
            putFloat("last_map_lat", marker.latitude.toFloat())
            putFloat("last_map_lon", marker.longitude.toFloat())
            putFloat("last_map_zoom", 18f)
        }
        apply()
    }

    val targetPoint = GeoPoint(marker.latitude, marker.longitude)
    if (onSupportClick?.invoke(marker.supportId, null, marker.latitude, marker.longitude) == true) {
        map?.post {
            map.controller.animateTo(targetPoint, map.zoomLevelDouble, 400L)
        }
        return true
    }

    val navigateAction = {
        try {
            val isIdSearch = submittedSearchQuery?.let { q -> q.startsWith("#") || (q.isNotBlank() && q.all { it.isDigit() }) } == true
            val fromMapParam = if (isIdSearch) "false" else "true"
            val photoDraftParam = pendingSharedPhotoDraftId
                ?.let { "&photoDraftId=${Uri.encode(it)}" }
                .orEmpty()
            navController.navigate("support_detail/${Uri.encode(marker.supportId)}?operator=&fromMap=$fromMapParam$photoDraftParam") {
                launchSingleTop = true
            }
        } catch (e: Exception) {
            AppLogger.w("GeoTowerMap", "Radio marker navigation failed for marker=${marker.id}", e)
        }
    }
    if (map != null) {
        map.post { navigateAction() }
    } else {
        navigateAction()
    }
    return false
}

@Composable
private fun MapLayerReloadEffects(
    canUseSignalQuestCoverage: Boolean,
    isMapLibreShown: Boolean,
    mapViewRef: MapView?,
    viewModel: MapViewModel,
    onReloadViewport: () -> Unit,
    showCityStatsDetail: Boolean,
    currentCityInseeCode: String?,
    currentAdminArea: FrenchAdminAreas.Area?,
    currentAdminAreaCode: String?,
    statsAntennasForDetail: List<LocalisationEntity>
) {
    LaunchedEffect(
        canUseSignalQuestCoverage,
        AppConfig.showSignalQuestCoveragePoints.value,
        AppConfig.selectedSignalQuestCoverageOperatorKeys.value
    ) {
        if (isMapLibreShown) {
            if (!canUseSignalQuestCoverage) {
                viewModel.clearSignalQuestCoveragePoints()
            } else {
                onReloadViewport()
            }
        }
        mapViewRef?.loadVisibleSignalQuestCoverage(viewModel, canUseSignalQuestCoverage)
    }
    LaunchedEffect(AppConfig.radioMapCategoryMask()) {
        if (isMapLibreShown) {
            onReloadViewport()
        }
        mapViewRef?.loadVisibleAntennas(viewModel)
    }
    LaunchedEffect(
        showCityStatsDetail,
        currentCityInseeCode,
        currentAdminArea?.let { "${it.kind.name}:${it.code}" },
        statsAntennasForDetail
    ) {
        if (showCityStatsDetail) {
            viewModel.loadCityStatsTechniques(statsAntennasForDetail.map { it.idAnfr }.distinct())
            if (currentAdminArea == null) {
                viewModel.loadCityStatsReference(currentCityInseeCode)
            } else {
                viewModel.loadAdminAreaStatsReference(currentAdminArea)
            }
        } else {
            viewModel.clearCityStatsTechniques()
            viewModel.clearCityStatsReference()
        }
    }
    LaunchedEffect(currentAdminAreaCode) {
        val area = currentAdminArea
        val areaCode = currentAdminAreaCode
        if (area == null || areaCode == null) {
            viewModel.clearAdminAreaOutline()
        } else {
            val isCanada = area.kind == FrenchAdminAreas.Kind.PROVINCE
            viewModel.loadAdminAreaOutline(
                areaCode = areaCode,
                areaName = area.name,
                isRegion = area.kind != FrenchAdminAreas.Kind.DEPARTMENT,
                countryName = if (isCanada) "Canada" else "France",
                countryCode = if (isCanada) "CA" else "FR"
            )
        }
    }
}

@Composable
private fun SignalQuestAndSpeedtestMapEffects(
    context: android.content.Context,
    mapViewRef: MapView?,
    signalQuestCoverageOverlay: SignalQuestCoverageOverlay,
    signalQuestCoveragePoints: List<SignalQuestCoveragePoint>,
    speedtestOverlay: fr.geotower.ui.screens.speedtests.SpeedtestMapOverlay,
    showSpeedtestMapMarkers: Boolean,
    speedtestEntries: List<fr.geotower.data.speedtest.SpeedtestEntryEntity>,
    onOpenSpeedtest: (String) -> Unit
) {
    LaunchedEffect(signalQuestCoveragePoints) {
        signalQuestCoverageOverlay.setPoints(signalQuestCoveragePoints)
        mapViewRef?.invalidate()
    }
    LaunchedEffect(showSpeedtestMapMarkers, speedtestEntries, mapViewRef) {
        val map = mapViewRef ?: return@LaunchedEffect
        speedtestOverlay.updateEntries(
            context = context,
            mapView = map,
            entries = if (showSpeedtestMapMarkers) speedtestEntries else emptyList(),
            onClickEntry = { entry -> onOpenSpeedtest(entry.id) }
        )
    }
}

private fun buildCurrentActiveMapFilterSummary(
    prefs: android.content.SharedPreferences,
    resources: android.content.res.Resources,
    canUseSignalQuestCoverage: Boolean
) = buildActiveMapFilterSummary(
    selectedOperatorKeys = AppConfig.selectedOperatorKeys.value,
    frequencyFilter = FrequencyFilterSelection.fromMapConfig(),
    reference = MapFilterDefaults.reference(prefs),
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
    showSignalQuestCoveragePoints = canUseSignalQuestCoverage && AppConfig.showSignalQuestCoveragePoints.value,
    selectedSignalQuestCoverageOperatorKeys = AppConfig.selectedSignalQuestCoverageOperatorKeys.value,
    operatorsLabel = resources.getString(R.string.appstrings_operators_title),
    technologiesLabel = resources.getString(R.string.appstrings_technologies_title),
    frequenciesLabel = resources.getString(R.string.appstrings_frequencies_title),
    siteDisplayLabel = resources.getString(R.string.appstrings_site_display_title),
    radioLabel = resources.getString(R.string.appstrings_radio_share_radio_title),
    signalQuestCoverageLabel = resources.getString(R.string.appstrings_signalquest_coverage_title),
    technologyOnlyLabel = resources.getString(R.string.appstrings_map_technology_only_title),
    technologyOnlyValueLabel = { technologyOnly ->
        when (technologyOnly) {
            MobileTechnologyOnly.NONE -> resources.getString(R.string.appstrings_map_technology_only_none)
            MobileTechnologyOnly.TWO_G -> resources.getString(R.string.appstrings_map_technology_only_2g)
            MobileTechnologyOnly.THREE_G -> resources.getString(R.string.appstrings_map_technology_only_3g)
            MobileTechnologyOnly.FOUR_G -> resources.getString(R.string.appstrings_map_technology_only_4g)
            MobileTechnologyOnly.FIVE_G -> resources.getString(R.string.appstrings_map_technology_only_5g)
        }
    },
    inServiceLabel = resources.getString(R.string.appstrings_sites_in_service_label),
    outOfServiceLabel = resources.getString(R.string.appstrings_sites_out_of_service_label),
    projectLabel = resources.getString(R.string.appstrings_sites_project_label),
    hideUndergroundLabel = resources.getString(R.string.appstrings_hide_underground_sites_label),
    onlyZbLabel = resources.getString(R.string.appstrings_show_only_zb_sites_label),
    radioTvLabel = resources.getString(R.string.appstrings_radio_category_tv),
    radioBroadcastLabel = resources.getString(R.string.appstrings_radio_category_radio),
    radioPrivateMobileLabel = resources.getString(R.string.appstrings_radio_category_private_mobile),
    radioFhLabel = resources.getString(R.string.appstrings_radio_category_fh),
    radioOtherLabel = resources.getString(R.string.appstrings_radio_category_other),
    noneLabel = resources.getString(R.string.appstrings_map_active_filters_none),
    exceptLabel = { value -> resources.getString(R.string.appstrings_map_active_filters_except, value) },
    moreLabel = { count -> resources.getString(R.string.appstrings_map_active_filters_more, count) }
)

private fun updateRadioMarkersOverlay(
    context: android.content.Context,
    map: MapView,
    radioOverlay: FolderOverlay,
    markers: List<RadioMapMarker>,
    filteredAntennas: List<LocalisationEntity>,
    satelliteMarkerContrast: Boolean,
    invalidateAfter: Boolean,
    onLongClickMembers: (List<RadioMapMarker>) -> Unit,
    onMarkerClick: (RadioMapMarker, MapView) -> Unit
) {
    radioOverlay.items.clear()

    val visibleMarkers = HiddenSitesStore.filterRadio(context, markers)
    if (AppConfig.radioMapCategoryMask() == 0 || visibleMarkers.isEmpty()) {
        if (invalidateAfter) map.invalidate()
        return
    }

    val mobileByCell = buildMobileCellIndex(filteredAntennas)

    fun radioSupportGroupKey(marker: RadioMapMarker): String {
        return marker.supportId
            .takeIf { it.isNotBlank() }
            ?.let { "support:$it" }
            ?: "location:${mapLocationKey(marker.latitude, marker.longitude)}"
    }

    fun aggregateRadioSupportMarkers(group: List<RadioMapMarker>): RadioMapMarker {
        val primary = group.maxWithOrNull(
            compareBy<RadioMapMarker> { it.emitterCount }
                .thenBy { it.antennaCount }
        ) ?: group.first()
        val actorLabels = group.mapNotNull { it.actorLabel?.takeIf { label -> label.isNotBlank() } }.distinct()
        return primary.copy(
            id = "RADIO_SUPPORT_${primary.supportId.ifBlank { mapLocationKey(primary.latitude, primary.longitude) }}",
            serviceMask = group.fold(0) { acc, marker -> acc or marker.serviceMask },
            systemMask = group.fold(0) { acc, marker -> acc or marker.systemMask },
            actorLabel = actorLabels.singleOrNull(),
            emitterCount = group.sumOf { it.emitterCount },
            antennaCount = group.sumOf { it.antennaCount },
            minFreqKhz = group.mapNotNull { it.minFreqKhz }.minOrNull(),
            maxFreqKhz = group.mapNotNull { it.maxFreqKhz }.maxOrNull(),
            clusterCount = 1,
            detailText = null
        )
    }

    fun addRadioAzimuthMarker(item: RadioMapMarker) {
        if (item.isCluster || (item.azimuths.isEmpty() && item.fhAzimuths.isEmpty())) return
        val azimuthMarker = RadioMarker(map, item, showCircle = false, satelliteContrast = satelliteMarkerContrast).apply {
            position = GeoPoint(item.latitude, item.longitude)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = MapUtils.createTransparentMarkerIcon(context)
            infoWindow = null
        }
        radioOverlay.add(azimuthMarker)
    }

    val displayEntries: List<Pair<RadioMapMarker, List<RadioMapMarker>>> = buildList {
        val limitedMarkers = visibleMarkers.take(RADIO_MAP_MARKER_LIMIT)
        limitedMarkers
            .filterNot { it.isCluster }
            .groupBy(::radioSupportGroupKey)
            .values
            .forEach { group -> add(aggregateRadioSupportMarkers(group) to group) }
    }

    displayEntries.forEach { (item, members) ->
        val hasMobile = hasMobileOnSameSupport(item, mobileByCell)
        val showRadioCircle = item.isCluster || !hasMobile
        val hasRadioAzimuths = members.any { it.azimuths.isNotEmpty() || it.fhAzimuths.isNotEmpty() }
        if (!showRadioCircle && !hasRadioAzimuths) return@forEach

        members.forEach(::addRadioAzimuthMarker)
        if (!showRadioCircle) return@forEach

        val marker = RadioMarker(
            mapView = map,
            radioMarker = item,
            showCircle = showRadioCircle,
            satelliteContrast = satelliteMarkerContrast,
            onLongClick = if (!item.isCluster) {
                { onLongClickMembers(members) }
            } else {
                null
            }
        ).apply {
            position = GeoPoint(item.latitude, item.longitude)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = MapUtils.createRadioMarkerIcon(
                context = context,
                serviceMask = item.serviceMask,
                systemMask = item.systemMask,
                count = item.clusterCount,
                clusterStrength = AppConfig.mapClusterStrength.intValue,
                actorLabel = item.actorLabel,
                satelliteContrast = satelliteMarkerContrast,
                categoryMask = AppConfig.radioMapCategoryMask()
            )
            title = item.title(context)
            snippet = item.subtitle(context)
            setOnMarkerClickListener { _, mapView ->
                onMarkerClick(item, mapView)
                true
            }
        }
        radioOverlay.add(marker)
    }

    if (invalidateAfter) map.invalidate()
}

@Composable
private fun rememberMapMarkerRedrawKey(
    fhLinkedSiteIds: Set<String>,
    hiddenSites: Any,
    sitesHs: Any,
    isMeasuringMode: Boolean,
    safePrimaryColor: Int,
    satelliteMarkerContrast: Boolean,
    clusterStrength: Int
): Int {
    var hash = AppConfig.radioMapCategoryMask()
    hash = 31 * hash + fhLinkedSiteIds.hashCode()
    hash = 31 * hash + hiddenSites.hashCode()
    hash = 31 * hash + sitesHs.hashCode()
    hash = 31 * hash + isMeasuringMode.hashCode()
    hash = 31 * hash + safePrimaryColor.hashCode()
    hash = 31 * hash + satelliteMarkerContrast.hashCode()
    hash = 31 * hash + clusterStrength
    hash = 31 * hash + AppConfig.showAzimuths.value.hashCode()
    hash = 31 * hash + AppConfig.showAzimuthsCone.value.hashCode()
    hash = 31 * hash + PowerProfile.level.hashCode()
    hash = 31 * hash + AppConfig.selectedOperatorKeys.value.hashCode()
    hash = 31 * hash + AppConfig.showSitesInService.value.hashCode()
    hash = 31 * hash + AppConfig.showSitesOutOfService.value.hashCode()
    hash = 31 * hash + AppConfig.hideUndergroundSites.value.hashCode()
    hash = 31 * hash + AppConfig.showOnlyZbSites.value.hashCode()
    hash = 31 * hash + AppConfig.showProjectSites.value.hashCode()
    hash = 31 * hash + AppConfig.showTechnoFH.value.hashCode()
    hash = 31 * hash + AppConfig.showTechno2G.value.hashCode()
    hash = 31 * hash + AppConfig.showTechno3G.value.hashCode()
    hash = 31 * hash + AppConfig.showTechno4G.value.hashCode()
    hash = 31 * hash + AppConfig.showTechno5G.value.hashCode()
    hash = 31 * hash + AppConfig.mobileTechnologyOnly.value.hashCode()
    hash = 31 * hash + AppConfig.f2G_900.value.hashCode()
    hash = 31 * hash + AppConfig.f2G_1800.value.hashCode()
    hash = 31 * hash + AppConfig.f3G_900.value.hashCode()
    hash = 31 * hash + AppConfig.f3G_1900.value.hashCode()
    hash = 31 * hash + AppConfig.f3G_2100.value.hashCode()
    hash = 31 * hash + AppConfig.f4G_600.value.hashCode()
    hash = 31 * hash + AppConfig.f4G_700.value.hashCode()
    hash = 31 * hash + AppConfig.f4G_800.value.hashCode()
    hash = 31 * hash + AppConfig.f4G_900.value.hashCode()
    hash = 31 * hash + AppConfig.f4G_1800.value.hashCode()
    hash = 31 * hash + AppConfig.f4G_2100.value.hashCode()
    hash = 31 * hash + AppConfig.f4G_2300.value.hashCode()
    hash = 31 * hash + AppConfig.f4G_2600.value.hashCode()
    hash = 31 * hash + AppConfig.f4G_3500.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_600.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_700.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_850.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_1400.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_1900.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_2000.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_2100.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_2600.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_3500.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_3800.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_4200.value.hashCode()
    hash = 31 * hash + AppConfig.f5G_26000.value.hashCode()
    return hash
}

@Composable
private fun FhLinksMapEffect(
    context: android.content.Context,
    mapViewRef: MapView?,
    fhLinksOverlay: FolderOverlay,
    fhLinks: List<fr.geotower.data.models.FhLinkItem>,
    showTechnoFh: Boolean,
    showFhLinks: Boolean,
    selectedOperatorKeys: Set<String>,
    onSelectLink: (fr.geotower.data.models.FhLinkItem) -> Unit
) {
    LaunchedEffect(mapViewRef, fhLinks, showTechnoFh, showFhLinks, selectedOperatorKeys) {
        val map = mapViewRef ?: return@LaunchedEffect
        if (!showTechnoFh || !showFhLinks || fhLinks.isEmpty()) {
            fhLinksOverlay.items.clear()
            map.invalidate()
            return@LaunchedEffect
        }
        val density = context.resources.displayMetrics.density
        val preparedLinks = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            fhLinks.mapNotNull { link ->
                val opKeys = OperatorColors.keysFor(link.operatorLabel)
                val visibleKey = if (selectedOperatorKeys.isEmpty()) {
                    opKeys.firstOrNull()
                } else {
                    if (opKeys.isNotEmpty() && opKeys.none { it in selectedOperatorKeys }) return@mapNotNull null
                    opKeys.firstOrNull { it in selectedOperatorKeys }
                }
                val baseColor = visibleKey?.let { OperatorColors.colorIntForKey(it, fallback = android.graphics.Color.GRAY) }
                    ?: OperatorColors.colorInt(link.operatorLabel, fallback = android.graphics.Color.GRAY)
                link to androidx.core.graphics.ColorUtils.setAlphaComponent(baseColor, 210)
            }
        }
        val polylines = preparedLinks.map { (link, lineColor) ->
            Polyline(map).apply {
                setPoints(
                    listOf(
                        GeoPoint(link.latA, link.lonA),
                        GeoPoint(link.latB, link.lonB),
                    ),
                )
                isGeodesic = true
                outlinePaint.color = lineColor
                outlinePaint.strokeWidth = 2.5f * density
                outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                infoWindow = null
                setOnClickListener { _, _, _ ->
                    onSelectLink(link)
                    true
                }
            }
        }
        fhLinksOverlay.items.clear()
        fhLinksOverlay.items.addAll(polylines)
        map.invalidate()
    }
}

@Composable
private fun RadioMapEffects(
    mapViewRef: MapView?,
    radioMarkers: List<RadioMapMarker>,
    filteredAntennas: List<LocalisationEntity>,
    categoryMask: Int,
    isMeasuringMode: Boolean,
    satelliteMarkerContrast: Boolean,
    onUpdate: (MapView, List<RadioMapMarker>) -> Unit
) {
    LaunchedEffect(radioMarkers, filteredAntennas, categoryMask, isMeasuringMode, satelliteMarkerContrast) {
        mapViewRef?.let { map -> onUpdate(map, radioMarkers) }
    }
}

@Composable
private fun SearchBoundaryAndMeasureEffects(
    mapViewRef: MapView?,
    currentSearchAreaBoundsEncoded: String?,
    currentCityPolygonsEncoded: String?,
    currentAdminAreaCode: String?,
    searchBoundaryPolygons: List<List<GeoPoint>>?,
    adminAreaOutlinePolygons: List<List<GeoPoint>>?,
    isMapLibreShown: Boolean,
    isMeasuringMode: Boolean,
    myCurrentLoc: GeoPoint?,
    hasMeasuredItems: Boolean,
    measuredVerticesSize: Int,
    measuredLinkedToPrevSize: Int,
    measuredLoopClosed: Boolean,
    onRefreshSearchBoundary: (MapView, List<List<GeoPoint>>?) -> Unit,
    onLoadCurrentCitySearch: () -> Unit,
    onApplyAdminAreaFilter: (List<List<GeoPoint>>?) -> Boolean,
    onReloadViewport: () -> Unit,
    onLoadVisibleAntennas: (MapView) -> Unit,
    onRefreshMeasureLayers: (MapView) -> Unit
) {
    LaunchedEffect(
        mapViewRef,
        currentSearchAreaBoundsEncoded,
        currentCityPolygonsEncoded,
        currentAdminAreaCode,
        searchBoundaryPolygons
    ) {
        mapViewRef?.let { map ->
            onRefreshSearchBoundary(map, searchBoundaryPolygons)
            onLoadCurrentCitySearch()
        }
        val areaFilterChanged = onApplyAdminAreaFilter(adminAreaOutlinePolygons)
        if (areaFilterChanged) {
            if (isMapLibreShown) {
                onReloadViewport()
            } else {
                mapViewRef?.let(onLoadVisibleAntennas)
            }
        }
    }

    LaunchedEffect(myCurrentLoc) {
        if (isMeasuringMode && hasMeasuredItems) {
            mapViewRef?.let(onRefreshMeasureLayers)
        }
    }

    LaunchedEffect(isMeasuringMode, measuredVerticesSize, measuredLinkedToPrevSize, measuredLoopClosed, mapViewRef) {
        if (isMeasuringMode && measuredVerticesSize > 0) {
            mapViewRef?.let(onRefreshMeasureLayers)
        }
    }
}

@Composable
private fun AntennaFilterReloadEffect(
    sitesHs: List<*>,
    hiddenSites: List<*>,
    isMapLibreShown: Boolean,
    mapViewRef: MapView?,
    onReloadViewport: () -> Unit,
    onLoadVisibleAntennas: (MapView) -> Unit
) {
    LaunchedEffect(
        sitesHs,
        hiddenSites,
        AppConfig.selectedOperatorKeys.value,
        AppConfig.showSitesInService.value,
        AppConfig.showSitesOutOfService.value,
        AppConfig.hideUndergroundSites.value,
        AppConfig.showOnlyZbSites.value,
        AppConfig.showProjectSites.value,
        AppConfig.showTechnoFH.value,
        AppConfig.showTechno2G.value,
        AppConfig.showTechno3G.value,
        AppConfig.showTechno4G.value,
        AppConfig.showTechno5G.value,
        AppConfig.mobileTechnologyOnly.value,
        AppConfig.f2G_900.value,
        AppConfig.f2G_1800.value,
        AppConfig.f3G_900.value,
        AppConfig.f3G_1900.value,
        AppConfig.f3G_2100.value,
        AppConfig.f4G_600.value,
        AppConfig.f4G_700.value,
        AppConfig.f4G_800.value,
        AppConfig.f4G_900.value,
        AppConfig.f4G_1800.value,
        AppConfig.f4G_2100.value,
        AppConfig.f4G_2300.value,
        AppConfig.f4G_2600.value,
        AppConfig.f4G_3500.value,
        AppConfig.f5G_600.value,
        AppConfig.f5G_700.value,
        AppConfig.f5G_850.value,
        AppConfig.f5G_1400.value,
        AppConfig.f5G_1900.value,
        AppConfig.f5G_2000.value,
        AppConfig.f5G_2100.value,
        AppConfig.f5G_2600.value,
        AppConfig.f5G_3500.value,
        AppConfig.f5G_3800.value,
        AppConfig.f5G_4200.value,
        AppConfig.f5G_26000.value
    ) {
        if (isMapLibreShown) {
            onReloadViewport()
        }
        mapViewRef?.let(onLoadVisibleAntennas)
    }
}

private fun handleRadioSiteClick(
    marker: RadioMapMarker,
    context: android.content.Context,
    isEditingTrip: Boolean,
    isMeasuringMode: Boolean,
    mapViewRef: MapView?,
    onAddTripStep: (Double, Double, String) -> Unit,
    onAddMeasureVertex: (Double, Double) -> Unit,
    onOpenDetail: () -> Unit
) {
    when {
        isEditingTrip -> onAddTripStep(marker.latitude, marker.longitude, marker.title(context))
        isMeasuringMode -> onAddMeasureVertex(marker.latitude, marker.longitude)
        else -> onOpenDetail()
    }
}

