@file:OptIn(ExperimentalMaterial3Api::class)
package fr.geotower.ui.screens.onboarding
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.ImageView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import fr.geotower.R
import fr.geotower.data.AnfrRepository
import fr.geotower.data.api.ApiEndpoints
import fr.geotower.data.api.ApiServerMode
import fr.geotower.data.api.ServerReachability
import fr.geotower.data.api.ServerStatus
import fr.geotower.data.backup.AppBackupManager
import fr.geotower.data.backup.BackupImportPreview
import fr.geotower.data.backup.BackupImportResult
import fr.geotower.data.backup.BackupSection
import fr.geotower.data.build.LocalBuildCapability
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.GeoTowerDatabaseValidator
import fr.geotower.data.workers.DatabaseBulkUpdate
import fr.geotower.data.workers.LocalDbBuildWorker
import fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo
import fr.geotower.ui.components.AppLogoImage
import fr.geotower.ui.components.BottomNavTab
import fr.geotower.ui.components.SafeClick
import fr.geotower.ui.components.geoTowerFadingEdge
import fr.geotower.ui.components.rememberDatabaseRefreshState
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.components.rememberServerReachabilityState
import fr.geotower.utils.rememberNetworkConnectivityState
import fr.geotower.ui.screens.settings.BackupImportPreviewDialog
import fr.geotower.ui.screens.settings.BackupImportResultDialog
import fr.geotower.ui.screens.settings.LocalModeLevelControls
import fr.geotower.ui.screens.settings.PreferenceProfilesSheet
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.services.LiveTrackingController
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppIconManager
import fr.geotower.utils.AppLogoDrawingResources
import fr.geotower.utils.AppLocale
import fr.geotower.utils.AppUiMode
import fr.geotower.utils.OperatorLogos
import fr.geotower.utils.PreferenceProfileManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.collectAsState

/**
 * Étapes du premier lancement, dans leur ordre d'affichage.
 *
 * Tout le fichier raisonne désormais sur `steps[page]` et jamais sur un numéro de page : ajouter
 * une étape obligeait auparavant à retrouver les `page == 4`, `currentStep == 6` et `totalSteps - 1`
 * disséminés dans le pager, le bouton principal et les pop-ups — un oubli suffisait à faire finir
 * le tuto au milieu.
 *
 * L'ordre suit le coût du choix pour l'utilisateur : ce qui décide de la forme de l'app
 * ([DisplayMode]) et ce qui est bloquant ([Location], [Notifications]) d'abord, la décoration
 * ensuite, les données enfin — [LocalMode] juste avant [Database], puisque le cran choisi décide
 * de ce que cette page-là propose.
 */
internal enum class OnboardingStep {
    Welcome,
    ImportProfile,
    DisplayMode,
    NavigationMode,
    Location,
    Notifications,
    NearbyDevices,
    LiveTracking,
    Appearance,
    Mapping,
    LocalMode,
    Database,
    Preferences,
}

internal fun previousOnboardingStep(currentStep: Int): Int? =
    currentStep.takeIf { it > 0 }?.minus(1)

internal data class OnboardingProgressIndicatorState(
    val totalSteps: Int,
    val currentStep: Int,
)

internal fun onboardingProgressIndicatorState(
    totalSteps: Int,
    currentStep: Int,
): OnboardingProgressIndicatorState? {
    if (currentStep <= 0 || totalSteps <= 1) return null
    return OnboardingProgressIndicatorState(
        totalSteps = totalSteps - 1,
        currentStep = (currentStep - 1).coerceIn(0, totalSteps - 2),
    )
}

internal fun buildOnboardingSteps(
    quickSetup: Boolean,
    simpleModeEnabled: Boolean,
    localModeEnabled: Boolean,
    sdkInt: Int = Build.VERSION.SDK_INT,
): List<OnboardingStep> = buildList {
    add(OnboardingStep.Welcome)
    if (quickSetup) {
        add(OnboardingStep.Location)
        add(OnboardingStep.Notifications)
        if (sdkInt >= Build.VERSION_CODES.S) {
            add(OnboardingStep.NearbyDevices)
        }
        add(OnboardingStep.Database)
    } else {
        add(OnboardingStep.ImportProfile)
        if (simpleModeEnabled) {
            add(OnboardingStep.DisplayMode)
        }
        add(OnboardingStep.NavigationMode)
        add(OnboardingStep.Location)
        add(OnboardingStep.Notifications)
        if (sdkInt >= Build.VERSION_CODES.S) {
            add(OnboardingStep.NearbyDevices)
        }
        add(OnboardingStep.LiveTracking)
        add(OnboardingStep.Appearance)
        add(OnboardingStep.Mapping)
        if (localModeEnabled) {
            add(OnboardingStep.LocalMode)
        }
        add(OnboardingStep.Database)
        add(OnboardingStep.Preferences)
    }
}

/**
 * Liste des étapes réellement affichées, figée au premier affichage (hors bascule vers la
 * configuration rapide depuis l'écran d'accueil).
 *
 * Deux étapes dépendent d'un kill-switch distant : une page dont les choix ne feraient rien vaut
 * moins que pas de page du tout. Le `remember` est volontaire — les drapeaux se rafraîchissent en
 * tâche de fond, et le nombre de pages ne doit pas changer sous les doigts de l'utilisateur.
 */
@Composable
private fun rememberOnboardingSteps(isQuickSetup: Boolean): List<OnboardingStep> = remember(isQuickSetup) {
    buildOnboardingSteps(
        quickSetup = isQuickSetup,
        simpleModeEnabled = RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIMPLE_MODE_ENABLED),
        localModeEnabled = RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.LOCAL_MODE_ENABLED),
    )
}

internal fun shouldOfferTemporaryAutoApiMode(
    isOnline: Boolean,
    apiServerMode: ApiServerMode,
    hasTemporaryAutoOverride: Boolean,
): Boolean {
    if (hasTemporaryAutoOverride) return false
    if (!isOnline) return false
    return apiServerMode != ApiServerMode.AUTO
}

@Composable
fun FirstStartScreen(
    repository: AnfrRepository,
    onFinished: () -> Unit
) {
    val safeClick = rememberSafeClick()
    val context = LocalContext.current

    var isQuickSetup by rememberSaveable { mutableStateOf(false) }
    val steps = rememberOnboardingSteps(isQuickSetup)
    val totalSteps = steps.size

    // 1. La mémoire : Quelle est la page maximale atteinte ?
    var maxUnlockedStep by rememberSaveable { mutableIntStateOf(0) }
    var initialRestoredPage by rememberSaveable { mutableIntStateOf(0) }
    var showSkipAfterProfileDialog by rememberSaveable { mutableStateOf(false) }
    // Si une sauvegarde ou un profil impose un serveur API/DB précis qui s'avère bloqué à
    // l'étape Base de données, on peut basculer temporairement en AUTO le temps du setup puis
    // rétablir ce mode à la fin.
    var savedApiServerModeName by rememberSaveable { mutableStateOf<String?>(null) }
    val savedApiServerMode = savedApiServerModeName?.let { name ->
        runCatching { ApiServerMode.valueOf(name) }.getOrNull()
    }

    fun finishOnboarding() {
        savedApiServerMode?.let { originalMode ->
            ApiEndpoints.setMode(context, originalMode)
        }
        savedApiServerModeName = null
        onFinished()
    }

    // 2. Le Pager : Il s'adapte au nombre de pages débloquées.
    val pagerState = rememberPagerState(
        initialPage = initialRestoredPage.coerceIn(0, maxUnlockedStep.coerceAtMost(totalSteps - 1).coerceAtLeast(0)),
        pageCount = { (maxUnlockedStep + 1).coerceAtMost(totalSteps) }
    )

    LaunchedEffect(pagerState.currentPage) {
        initialRestoredPage = pagerState.currentPage
    }

    // 3. Un CoroutineScope pour animer le Pager lors du clic sur le bouton
    val coroutineScope = rememberCoroutineScope()
    var pendingStep by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(maxUnlockedStep, pendingStep) {
        val targetStep = pendingStep
        if (targetStep != null && maxUnlockedStep >= targetStep) {
            pagerState.animateScrollToPage(targetStep)
            pendingStep = null
        }
    }

    // 4. On garde une variable "currentStep" dérivée du pager pour le reste de ton code (Boutons, Indicateurs)
    val currentStep = pagerState.currentPage

    fun goToStep(step: Int) {
        val targetStep = step.coerceIn(0, totalSteps - 1)
        if (maxUnlockedStep < targetStep) {
            maxUnlockedStep = targetStep
            pendingStep = targetStep
        } else {
            coroutineScope.launch { pagerState.animateScrollToPage(targetStep) }
        }
    }

    fun goToNextStep() {
        if (currentStep < totalSteps - 1) {
            goToStep(currentStep + 1)
        } else {
            finishOnboarding()
        }
    }

    val previousStep = previousOnboardingStep(currentStep)
    BackHandler(enabled = previousStep != null) {
        previousStep?.let(::goToStep)
    }

    var showLocationPermissionDialog by remember { mutableStateOf(false) }
    var showNotificationPermissionDialog by remember { mutableStateOf(false) }
    var showNearbyDevicesPermissionDialog by remember { mutableStateOf(false) }
    var isLocationPermissionHandled by remember { mutableStateOf(false) }
    var isNotificationPermissionHandled by remember { mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) }
    var isNearbyDevicesPermissionHandled by remember { mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.S) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val isLocationGranted =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (isLocationGranted) {
            isLocationPermissionHandled = true
            if (steps.getOrNull(currentStep) == OnboardingStep.Location) {
                goToNextStep()
            }
        } else {
            showLocationPermissionDialog = true
        }
    }

    // Étape 2 : cette permission ne concerne QUE l'affichage des notifications (téléchargements,
    // mises à jour, rapports…). Un refus ici ne coupe plus le suivi live de l'étape 3, qui a sa
    // propre demande et ne dépend que de la localisation.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            isNotificationPermissionHandled = true
            if (steps.getOrNull(currentStep) == OnboardingStep.Notifications) {
                goToNextStep()
            }
        } else {
            showNotificationPermissionDialog = true
        }
    }

    val nearbyDevicesPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            isNearbyDevicesPermissionHandled = true
            if (steps.getOrNull(currentStep) == OnboardingStep.NearbyDevices) {
                goToNextStep()
            }
        } else {
            showNearbyDevicesPermissionDialog = true
        }
    }

    val activity = LocalActivity.current
    val prefs = remember { context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE) }
    val defaultOperator by AppConfig.defaultOperator // Récupération de l'opérateur actuel

    LaunchedEffect(Unit) {
        AppConfig.localDatabaseState.value = withContext(Dispatchers.IO) {
            GeoTowerDatabaseValidator.getInstalledDatabaseStatus(context).state
        }
    }

    val useOneUi = AppConfig.useOneUiDesign
    var showOperatorSheet by remember { mutableStateOf(false) }
    var showWarningDialog by remember { mutableStateOf(false) } // État du pop-up d'avertissement
    var showNoDatabaseWarningDialog by remember { mutableStateOf(false) }
    var showUnitSheet by remember { mutableStateOf(false) }
    var showDefaultCountrySheet by remember { mutableStateOf(false) }
    var showPreferenceProfilesSheet by remember { mutableStateOf(false) }
    var backupImportPreview by remember { mutableStateOf<BackupImportPreview?>(null) }
    var backupImportSections by remember { mutableStateOf<Set<String>>(emptySet()) }
    var backupImportResult by remember { mutableStateOf<BackupImportResult?>(null) }
    var backupImportError by remember { mutableStateOf<String?>(null) }
    var backupHasProfilesToChoose by rememberSaveable { mutableStateOf(false) }
    var isBackupBusy by remember { mutableStateOf(false) }
    var profileRefreshTick by remember { mutableIntStateOf(0) }
    val resources = androidx.compose.ui.platform.LocalResources.current

    val backupPickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null || isBackupBusy) return@rememberLauncherForActivityResult
        isBackupBusy = true
        coroutineScope.launch {
            val previewResult = withContext(Dispatchers.IO) {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes().toString(Charsets.UTF_8)
                    } ?: error("fichier illisible")
                    AppBackupManager.preview(context, text)
                }
            }
            isBackupBusy = false
            previewResult.onSuccess { preview ->
                backupImportPreview = preview
                backupImportSections = preview.sections.filter { it.hasChanges }.map { it.section }.toSet()
            }.onFailure {
                backupImportError = resources.getString(R.string.backup_import_failed)
            }
        }
    }

    fun skipCustomizationToPermissions() {
        showSkipAfterProfileDialog = false
        showPreferenceProfilesSheet = false
        isQuickSetup = true
        maxUnlockedStep = 1
        pendingStep = 1
        coroutineScope.launch { pagerState.animateScrollToPage(1) }
    }

    // ✅ NOUVEAU : Variables pour gérer le pop-up de succès de fin de téléchargement
    var showSuccessDialog by remember { mutableStateOf(false) }
    var wasBuilding by remember { mutableStateOf(false) }

    val workManager = remember { androidx.work.WorkManager.getInstance(context) }
    // La base peut aussi arriver par génération locale (étape 6) : on surveille les deux chemins,
    // sinon le pop-up de succès ne s'afficherait jamais pour un utilisateur qui génère au lieu de
    // télécharger.
    val buildInfos by workManager.getWorkInfosForUniqueWorkFlow(LocalDbBuildWorker.UNIQUE_WORK_NAME).collectAsStateWithLifecycle(initialValue = emptyList())
    val currentBuild = buildInfos.firstOrNull()
    val isBuilding = currentBuild?.state == androidx.work.WorkInfo.State.RUNNING || currentBuild?.state == androidx.work.WorkInfo.State.ENQUEUED
    // La génération locale conserve son dialogue propre; les téléchargements utilisent la file
    // globale avec le nom de chaque base réellement réussie.
    LaunchedEffect(isBuilding) {
        if (wasBuilding && !isBuilding) {
            val dbState = withContext(Dispatchers.IO) {
                GeoTowerDatabaseValidator.getInstalledDatabaseStatus(context).state
            }
            AppConfig.localDatabaseState.value = dbState
            if (dbState == GeoTowerDatabaseValidator.LocalDatabaseState.VALID) {
                showSuccessDialog = true
            }
        }
        wasBuilding = isBuilding
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val appLanguage by AppConfig.appLanguage
    var showLanguageSheet by remember { mutableStateOf(false) }

    // --- LECTURE RÉACTIVE DU THÈME ---
    val themeMode by AppConfig.themeMode
    val isSystemDark = isSystemInDarkTheme()
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemDark)
    val sizing = LocalGeoTowerUiStyle.current.sizing

    val cardShape = if (useOneUi) RoundedCornerShape(28.dp) else RoundedCornerShape(12.dp)
    val cardBorder = if (useOneUi) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    val bubbleColor = if (useOneUi) {
        if (isDark) Color(0xFF212121) else MaterialTheme.colorScheme.surfaceVariant
    } else {
        Color.Transparent
    }
    val mainBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.background

    Scaffold(
        containerColor = mainBgColor,

    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(
                    horizontal = sizing.spacing(24.dp),
                    vertical = sizing.spacing(16.dp)
                ),
        ) {

            val progressIndicator = onboardingProgressIndicatorState(
                totalSteps = totalSteps,
                currentStep = currentStep,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sizing.component(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (progressIndicator != null) {
                    PagerIndicator(
                        totalSteps = progressIndicator.totalSteps,
                        currentStep = progressIndicator.currentStep,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    // Permet un espace entre les pages lors du swipe pour un meilleur rendu
                    pageSpacing = sizing.spacing(16.dp),
                    // Rend le swipe inactif vers l'avant si la page n'est pas débloquée
                    userScrollEnabled = true,
                    verticalAlignment = Alignment.Top
                ) { page ->
                    val pageScrollState = rememberScrollState()
                    val step = steps[page]
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            // Flou au défilement sur TOUTES les pages : c'est la convention de
                            // l'app pour un conteneur défilant, et le tuto n'y dérogeait que par
                            // accident — seule la page apparence l'avait, parce qu'elle avait
                            // grandi la première (palette de couleurs). Posé AVANT verticalScroll
                            // pour délaver la bande haute/basse du hublot, pas le contenu défilé.
                            // `requireScrollableContent` laisse intactes les pages qui tiennent à
                            // l'écran : rien à délaver quand rien ne dépasse.
                            .geoTowerFadingEdge(
                                pageScrollState,
                                fadeHeight = sizing.component(72.dp),
                                requireScrollableContent = true
                            )
                            .verticalScroll(pageScrollState),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when (step) {
                            OnboardingStep.Welcome -> StepWelcomeDesign(
                                useOneUi = useOneUi,
                                cardShape = cardShape,
                                cardBorder = cardBorder,
                                bubbleColor = bubbleColor,
                                onOpenLanguageSheet = { showLanguageSheet = true },
                                onSafeClick = safeClick
                            )
                            OnboardingStep.ImportProfile -> StepImportProfileDesign(
                                useOneUi = useOneUi,
                                cardShape = cardShape,
                                cardBorder = cardBorder,
                                bubbleColor = bubbleColor,
                                profileRefreshTick = profileRefreshTick,
                                onOpenPreferenceProfilesSheet = { showPreferenceProfilesSheet = true },
                                onImportBackupClick = { backupPickLauncher.launch(arrayOf(AppBackupManager.MIME_TYPE, "*/*")) },
                                onSafeClick = safeClick
                            )
                            OnboardingStep.DisplayMode -> StepDisplayModeDesign(useOneUi = useOneUi)
                            OnboardingStep.NavigationMode -> StepNavigationModeDesign(useOneUi = useOneUi)
                            OnboardingStep.Location -> StepLocationPermissionDesign()
                            OnboardingStep.Notifications -> StepNotificationsPermissionDesign()
                            OnboardingStep.NearbyDevices -> StepNearbyDevicesPermissionDesign()
                            // Le suivi live ne nécessite ni opérateur ni permission de notification :
                            // il vient après l'étape des notifications, mais n'en dépend pas.
                            OnboardingStep.LiveTracking -> StepLiveTrackingDesign(
                                shape = cardShape,
                                border = cardBorder,
                                bubbleColor = bubbleColor,
                                useOneUi = useOneUi,
                                defaultOperator = defaultOperator
                            )
                            OnboardingStep.Appearance -> StepThemeDesign(useOneUi, cardShape, cardBorder, bubbleColor, onSafeClick = safeClick)
                            OnboardingStep.Mapping -> StepMapDesign(useOneUi, bubbleColor, onSafeClick = safeClick)
                            OnboardingStep.LocalMode -> StepLocalModeDesign(useOneUi = useOneUi)
                            OnboardingStep.Database -> StepDatabaseDesign(
                                useOneUi = useOneUi,
                                cardShape = cardShape,
                                cardBorder = cardBorder,
                                bubbleColor = bubbleColor,
                                onSafeClick = safeClick,
                                isActive = steps.getOrNull(currentStep) == OnboardingStep.Database,
                                savedApiServerMode = savedApiServerMode,
                                onEnableTemporaryAutoApiMode = { currentMode ->
                                    if (currentMode != ApiServerMode.AUTO) {
                                        savedApiServerModeName = currentMode.name
                                        ApiEndpoints.setMode(context, ApiServerMode.AUTO)
                                    }
                                },
                                onRestoreSavedApiServerMode = {
                                    savedApiServerMode?.let { originalMode ->
                                        ApiEndpoints.setMode(context, originalMode)
                                    }
                                    savedApiServerModeName = null
                                }
                            )
                            OnboardingStep.Preferences -> StepPreferencesDesign(
                                useOneUi = useOneUi,
                                cardShape = cardShape,
                                cardBorder = cardBorder,
                                bubbleColor = bubbleColor,
                                onOpenOperatorSheet = { showOperatorSheet = true },
                                onOpenDefaultCountrySheet = { showDefaultCountrySheet = true },
                                onOpenUnitSheet = { showUnitSheet = true },
                                onSafeClick = safeClick
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

            val hasLocationPermission =
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val isLocationStepReady = hasLocationPermission || isLocationPermissionHandled
            val hasNotificationPermission =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            val isNotificationStepReady = hasNotificationPermission || isNotificationPermissionHandled
            val hasNearbyDevicesPermission =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            val isNearbyDevicesStepReady = hasNearbyDevicesPermission || isNearbyDevicesPermissionHandled

            val currentStepKind = steps[currentStep]
            val isLastStep = currentStep == steps.lastIndex
            // Une étape de permission « pas encore réglée » : le bouton demande l'autorisation au
            // lieu d'avancer.
            val awaitsLocation = currentStepKind == OnboardingStep.Location && !isLocationStepReady
            val awaitsNotifications = currentStepKind == OnboardingStep.Notifications && !isNotificationStepReady
            val awaitsNearbyDevices = currentStepKind == OnboardingStep.NearbyDevices && !isNearbyDevicesStepReady

            val buttonText = when {
                currentStep == 0 -> stringResource(R.string.onboarding_start_configuration)
                awaitsLocation || awaitsNotifications || awaitsNearbyDevices -> stringResource(R.string.common_authorize)
                isLastStep -> stringResource(R.string.onboarding_lets_go)
                else -> stringResource(R.string.common_next)
            }
            Button(
                onClick = {
                    safeClick("onboarding_primary_${currentStepKind.name}") {
                        when {
                            awaitsLocation -> locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )

                            awaitsNotifications ->
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)

                            awaitsNearbyDevices ->
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    nearbyDevicesPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                }

                            isLastStep -> {
                                // FIN DE L'ONBOARDING : Vérification de la base de données (ignorée si un téléchargement/génération est en cours) puis de l'opérateur
                                coroutineScope.launch {
                                    val (dbState, isDbTransferRunning) = withContext(Dispatchers.IO) {
                                        val state = GeoTowerDatabaseValidator.getInstalledDatabaseStatus(context).state
                                        val transferRunning =
                                            workManager.getWorkInfosByTag(
                                                fr.geotower.data.workers.DownloadNotificationCenter.DATABASE_DOWNLOADS_WORK_TAG
                                            ).get().any { !it.state.isFinished } ||
                                                workManager.getWorkInfosForUniqueWork(
                                                    DatabaseBulkUpdate.UNIQUE_WORK_NAME
                                                ).get().any { !it.state.isFinished } ||
                                                workManager.getWorkInfosForUniqueWork(
                                                    LocalDbBuildWorker.UNIQUE_WORK_NAME
                                                ).get().any { !it.state.isFinished }
                                        state to transferRunning
                                    }
                                    AppConfig.localDatabaseState.value = dbState
                                    when {
                                        dbState != GeoTowerDatabaseValidator.LocalDatabaseState.VALID && !isDbTransferRunning ->
                                            showNoDatabaseWarningDialog = true
                                        !isQuickSetup && defaultOperator == "Aucun" ->
                                            showWarningDialog = true
                                        else -> finishOnboarding()
                                    }
                                }
                            }

                            else -> {
                                if (currentStep == 0 && isQuickSetup) {
                                    isQuickSetup = false
                                    maxUnlockedStep = 0
                                }
                                if (currentStepKind == OnboardingStep.Database && AppConfig.localDatabaseState.value == null) {
                                    coroutineScope.launch {
                                        val dbState = withContext(Dispatchers.IO) {
                                            GeoTowerDatabaseValidator.getInstalledDatabaseStatus(context).state
                                        }
                                        AppConfig.localDatabaseState.value = dbState
                                    }
                                }
                                goToNextStep()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sizing.component(56.dp)),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text(text = buttonText, fontSize = sizing.text(18.sp))
                Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                if (isLastStep) {
                    Icon(Icons.Default.Check, contentDescription = null)
                } else if (currentStep > 0) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }

            if (currentStep == 0) {
                Spacer(modifier = Modifier.height(sizing.spacing(10.dp)))
                OutlinedButton(
                    onClick = {
                        safeClick("onboarding_quick_configuration") {
                            if (!isQuickSetup) {
                                isQuickSetup = true
                                maxUnlockedStep = 0
                            }
                            goToStep(1)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = sizing.component(52.dp)),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_quick_configuration),
                        fontSize = sizing.text(16.sp),
                        fontWeight = FontWeight.Medium
                    )
                }
            } else if (currentStepKind == OnboardingStep.ImportProfile) {
                Spacer(modifier = Modifier.height(sizing.spacing(10.dp)))
                OutlinedButton(
                    onClick = {
                        safeClick("onboarding_skip_customization") {
                            skipCustomizationToPermissions()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = sizing.component(52.dp)),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_import_profile_skip_action),
                        fontSize = sizing.text(16.sp),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    // --- POP-UP D'AVERTISSEMENT SI UNE AUTORISATION EST REFUSÉE ---
    if (showLocationPermissionDialog) {
        OnboardingPermissionDeniedDialog(
            title = { Text(text = stringResource(R.string.onboarding_location_denied_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.onboarding_location_denied_desc)) },
            shape = cardShape,
            onContinue = {
                showLocationPermissionDialog = false
                isLocationPermissionHandled = true
            },
            onRetry = {
                showLocationPermissionDialog = false
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        )
    }

    if (showNotificationPermissionDialog) {
        OnboardingPermissionDeniedDialog(
            title = { Text(text = stringResource(R.string.onboarding_notifications_denied_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.onboarding_notifications_denied_desc)) },
            shape = cardShape,
            onContinue = {
                showNotificationPermissionDialog = false
                isNotificationPermissionHandled = true
            },
            onRetry = {
                showNotificationPermissionDialog = false
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        )
    }

    if (showNearbyDevicesPermissionDialog) {
        OnboardingPermissionDeniedDialog(
            title = { Text(text = stringResource(R.string.onboarding_nearby_devices_denied_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.onboarding_nearby_devices_denied_desc)) },
            shape = cardShape,
            onContinue = {
                showNearbyDevicesPermissionDialog = false
                isNearbyDevicesPermissionHandled = true
            },
            onRetry = {
                showNearbyDevicesPermissionDialog = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    nearbyDevicesPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                }
            }
        )
    }

    if (showNoDatabaseWarningDialog) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { showNoDatabaseWarningDialog = false },
            title = { Text(text = stringResource(R.string.onboarding_warning_no_database_title), fontWeight = FontWeight.Bold) },
            text = {
                Text(stringResource(R.string.onboarding_warning_no_database_desc))
            },
            shape = cardShape,
            containerColor = MaterialTheme.colorScheme.surface,
            confirmButton = {
                TextButton(
                    onClick = {
                        showNoDatabaseWarningDialog = false
                        if (!isQuickSetup && defaultOperator == "Aucun") {
                            showWarningDialog = true
                        } else {
                            finishOnboarding()
                        }
                    }
                ) {
                    Text(stringResource(R.string.common_continue_anyway), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        showNoDatabaseWarningDialog = false
                        val databaseStepIndex = steps.indexOf(OnboardingStep.Database)
                        if (databaseStepIndex >= 0 && currentStep != databaseStepIndex) {
                            goToStep(databaseStepIndex)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(stringResource(R.string.onboarding_download_database), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showWarningDialog) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { showWarningDialog = false },
            title = { Text(text = stringResource(R.string.onboarding_warning_no_operator_title), fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(stringResource(R.string.onboarding_warning_no_operator_desc))
                }
            },
            shape = cardShape,
            containerColor = MaterialTheme.colorScheme.surface,
            confirmButton = {
                TextButton(
                    onClick = {
                        showWarningDialog = false
                        finishOnboarding() // L'utilisateur force la continuation
                    }
                ) {
                    Text(stringResource(R.string.common_continue_anyway), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        showWarningDialog = false
                        showOperatorSheet = true // Ouvre la sélection
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(stringResource(R.string.onboarding_choose_operator), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Les téléchargements aboutis sont montrés un par un, même si plusieurs bases ont fini
    // pendant une mise à jour groupée.
    val pendingDbSuccessPopup = fr.geotower.AppGlobalState.pendingDbSuccessPopups.firstOrNull()
    if (pendingDbSuccessPopup != null) {
        val isGeneration = pendingDbSuccessPopup.isGeneration
        val mobileDbLabel = stringResource(R.string.notification_history_type_db_mobile)
        fun dismissDownloadedDatabasePopup() {
            showSuccessDialog = false
            fr.geotower.AppGlobalState.dismissDbSuccessPopup(pendingDbSuccessPopup.workId)
            fr.geotower.AppGlobalState.showDbSuccessPopup.value = false
            fr.geotower.AppGlobalState.dbSuccessPopupName.value = null
            fr.geotower.AppGlobalState.dbSuccessPopupIsGeneration.value = false
            if (
                pendingDbSuccessPopup.databaseName.contains(mobileDbLabel) &&
                steps.getOrNull(currentStep) == OnboardingStep.Database
            ) {
                goToNextStep()
            }
        }

        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = ::dismissDownloadedDatabasePopup,
            title = {
                Text(
                    text = stringResource(
                        if (isGeneration) R.string.database_build_success_title
                        else R.string.database_download_success_title
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Text(
                    stringResource(
                        if (isGeneration) R.string.database_build_success_desc_named
                        else R.string.database_download_success_desc_named,
                        pendingDbSuccessPopup.databaseName
                    )
                )
            },
            shape = cardShape,
            containerColor = MaterialTheme.colorScheme.surface,
            confirmButton = {
                Button(onClick = ::dismissDownloadedDatabasePopup) {
                    Text(stringResource(R.string.common_continue), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // --- POP-UP DE SUCCÈS DE GÉNÉRATION LOCALE ---
    if (showSuccessDialog && pendingDbSuccessPopup == null) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                // ✅ NOUVEAU : On désactive aussi le pop-up global si l'utilisateur clique à côté
                fr.geotower.AppGlobalState.showDbSuccessPopup.value = false
            },
            title = { Text(text = stringResource(R.string.onboarding_database_success_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
            text = { Text(stringResource(R.string.onboarding_database_success_desc)) },
            shape = cardShape,
            containerColor = MaterialTheme.colorScheme.surface,
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        // ✅ NOUVEAU : On désactive le pop-up global pour qu'il n'apparaisse pas sur l'accueil
                        fr.geotower.AppGlobalState.showDbSuccessPopup.value = false

                        // On n'avance automatiquement que si l'utilisateur est encore sur l'étape de
                        // téléchargement. Le téléchargement tourne en arrière-plan : s'il se termine
                        // alors que l'utilisateur a déjà glissé plus loin (ex. dernière étape), appeler
                        // goToNextStep() finirait l'onboarding et renverrait vers l'accueil sans attendre.
                        // Dans ce cas on se contente de fermer le pop-up.
                        if (steps.getOrNull(currentStep) == OnboardingStep.Database) {
                            goToNextStep()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(stringResource(R.string.common_continue), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
    // --- BOTTOM SHEET DE SÉLECTION OPÉRATEUR ---
    if (showOperatorSheet) {
        fr.geotower.ui.components.OperatorSheet(
            current = defaultOperator,
            onSelect = { selectedOperator ->
                AppConfig.defaultOperator.value = selectedOperator
                prefs.edit().putString("default_operator", selectedOperator).apply()
                // Le suivi se relance pour viser le nouvel opérateur — ou l'antenne la plus proche
                // si « Aucun », il n'exige plus d'opérateur. On n'ouvre SURTOUT PAS l'écran système
                // des notifications promues ici : tant que l'app-op n'est pas accordé, la condition
                // reste vraie, et cette feuille est atteinte à la fin du tuto (carte « Opérateur »
                // et dialogue « C'est parti » sans opérateur) — l'écran système se rouvrait à chaque
                // choix. Il appartient au moment où l'on allume le suivi, pas à ce moment-ci.
                if (AppConfig.enableLiveTracking.value) {
                    LiveTrackingController.startIfEligible(context)
                }
            },
            onDismiss = { showOperatorSheet = false },
            sheetState = sheetState,
            useOneUi = useOneUi,
            bubbleColor = bubbleColor
        )
    }

    // --- BOTTOM SHEET DE SÉLECTION LANGUE ---
    if (showLanguageSheet) {
        fr.geotower.ui.components.LanguageSheet(
            current = appLanguage,
            onSelect = { nouvelleLangue ->
                AppLocale.setUserSelectedLanguage(activity ?: context, nouvelleLangue)
            },
            onDismiss = { showLanguageSheet = false },
            sheetState = sheetState,
            useOneUi = useOneUi,
            bubbleColor = bubbleColor
        )
    }
    if (showUnitSheet) {
        fr.geotower.ui.components.UnitSettingsSheet(
            onDismiss = { showUnitSheet = false },
            sheetState = sheetState,
            useOneUi = useOneUi,
            bubbleColor = bubbleColor
        )
    }
    if (showDefaultCountrySheet) {
        fr.geotower.ui.components.DefaultCountrySettingsSheet(
            onDismiss = { showDefaultCountrySheet = false },
            sheetState = sheetState,
            useOneUi = useOneUi,
            bubbleColor = bubbleColor
        )
    }
    if (showPreferenceProfilesSheet) {
        PreferenceProfilesSheet(
            onDismiss = { showPreferenceProfilesSheet = false },
            sheetState = sheetState,
            useOneUi = useOneUi,
            showCreateAction = false,
            recreateOnApply = false,
            onProfileApplied = {
                profileRefreshTick++
                if (steps.getOrNull(currentStep) == OnboardingStep.ImportProfile) {
                    showPreferenceProfilesSheet = false
                    showSkipAfterProfileDialog = true
                }
            }
        )
    }
    backupImportPreview?.let { preview ->
        BackupImportPreviewDialog(
            context = context,
            preview = preview,
            selectedSections = backupImportSections,
            onToggleSection = { section, checked ->
                backupImportSections = if (checked) backupImportSections + section else backupImportSections - section
            },
            onDismiss = { backupImportPreview = null },
            onConfirm = {
                if (isBackupBusy) return@BackupImportPreviewDialog
                val selectedSections = backupImportSections
                val selectedProfilesSection = BackupSection.SETTINGS_PROFILES in selectedSections
                val onImportStep = steps.getOrNull(currentStep) == OnboardingStep.ImportProfile
                backupImportPreview = null
                isBackupBusy = true
                coroutineScope.launch {
                    val (result, hasProfiles) = withContext(Dispatchers.IO) {
                        val importResult = AppBackupManager.importBackup(
                            context = context,
                            preview = preview,
                            sections = selectedSections,
                            autoApplyActiveProfile = false
                        )
                        val customProfilesExist = onImportStep &&
                            selectedProfilesSection &&
                            PreferenceProfileManager.profiles(context).any { !it.isDefault }
                        importResult to customProfilesExist
                    }
                    isBackupBusy = false
                    backupImportResult = result
                    profileRefreshTick++
                    backupHasProfilesToChoose = hasProfiles
                }
            }
        )
    }

    if (isBackupBusy) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.backup_import_title)) },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = sizing.spacing(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            },
            shape = cardShape,
            containerColor = MaterialTheme.colorScheme.surface,
            confirmButton = {}
        )
    }

    backupImportResult?.let { result ->
        BackupImportResultDialog(
            result = result,
            onDismiss = {
                backupImportResult = null
                if (steps.getOrNull(currentStep) == OnboardingStep.ImportProfile && backupHasProfilesToChoose) {
                    backupHasProfilesToChoose = false
                    showPreferenceProfilesSheet = true
                } else {
                    backupHasProfilesToChoose = false
                }
            }
        )
    }

    backupImportError?.let { message ->
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { backupImportError = null },
            title = { Text(stringResource(R.string.backup_import_title)) },
            text = { Text(message) },
            shape = cardShape,
            containerColor = MaterialTheme.colorScheme.surface,
            confirmButton = {
                TextButton(onClick = { backupImportError = null }) {
                    Text(stringResource(R.string.appstrings_close))
                }
            }
        )
    }

    if (showSkipAfterProfileDialog) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { showSkipAfterProfileDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.onboarding_import_profile_applied_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(stringResource(R.string.onboarding_import_profile_applied_desc))
            },
            shape = cardShape,
            containerColor = MaterialTheme.colorScheme.surface,
            confirmButton = {
                Button(
                    onClick = { skipCustomizationToPermissions() }
                ) {
                    Text(stringResource(R.string.onboarding_import_profile_skip_action), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSkipAfterProfileDialog = false
                    }
                ) {
                    Text(stringResource(R.string.common_continue), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

// ==========================================
// --- ÉTAPE IMPORT PROFIL DE PRÉFÉRENCES ---
// ==========================================
@Composable
fun StepImportProfileDesign(
    useOneUi: Boolean,
    cardShape: Shape,
    cardBorder: BorderStroke?,
    bubbleColor: Color,
    profileRefreshTick: Int = 0,
    onOpenPreferenceProfilesSheet: () -> Unit,
    onImportBackupClick: () -> Unit,
    onSafeClick: SafeClick
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val activeProfile = remember(profileRefreshTick) { PreferenceProfileManager.activeProfile(context) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        Icon(
            imageVector = Icons.Default.FileUpload,
            contentDescription = null,
            modifier = Modifier.size(sizing.component(80.dp)),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(
            text = stringResource(R.string.onboarding_import_profile_title),
            style = sizing.textStyle(MaterialTheme.typography.headlineMedium),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(
            text = stringResource(R.string.onboarding_import_profile_desc),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(sizing.spacing(28.dp)))

        Surface(
            onClick = { onSafeClick("onboarding_import_profile_open_sheet") { onOpenPreferenceProfilesSheet() } },
            color = if (useOneUi) bubbleColor else Color.Transparent,
            border = cardBorder,
            shape = cardShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.preference_profiles_title),
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.onboarding_import_profile_active_label, activeProfile.name),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

        Surface(
            onClick = { onSafeClick("onboarding_import_backup_pick") { onImportBackupClick() } },
            color = if (useOneUi) bubbleColor else Color.Transparent,
            border = cardBorder,
            shape = cardShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.backup_title),
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.backup_import_desc),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        PermissionDetailItem(
            icon = Icons.Default.Check,
            title = stringResource(R.string.onboarding_import_profile_note_title),
            description = stringResource(R.string.onboarding_import_profile_note_desc)
        )
    }
}

// ==========================================
// --- ÉTAPE PRÉFÉRENCES (DESIGN PARAMÈTRES) ---
// ==========================================
@Composable
fun StepPreferencesDesign(
    useOneUi: Boolean,
    cardShape: Shape,
    cardBorder: BorderStroke?,
    bubbleColor: Color,
    onOpenOperatorSheet: () -> Unit,
    onOpenDefaultCountrySheet: () -> Unit,
    onOpenUnitSheet: () -> Unit,
    onSafeClick: SafeClick
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val defaultCountry by remember {
        fr.geotower.data.db.DatabaseCountryStore.getDefault(context)
        fr.geotower.data.db.DatabaseCountryStore.defaultCountryState
    }

    val defaultOperator by AppConfig.defaultOperator

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        Icon(Icons.Outlined.Tune, null, modifier = Modifier.size(sizing.component(80.dp)), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(stringResource(R.string.settings_section_preferences), style = sizing.textStyle(MaterialTheme.typography.headlineMedium), fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(stringResource(R.string.onboarding_preferences_desc), textAlign = TextAlign.Center, style = sizing.textStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))

        Surface(onClick = { onSafeClick("onboarding_operator") { onOpenOperatorSheet() } }, color = if (useOneUi) bubbleColor else Color.Transparent, border = cardBorder, shape = cardShape, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_default_operator), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                    Text(if (defaultOperator == "Aucun") stringResource(R.string.common_select) else stringResource(R.string.common_current_value, defaultOperator), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val operatorLogoRes = OperatorLogos.drawableRes(defaultOperator)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (operatorLogoRes != null) { Image(painter = painterResource(id = operatorLogoRes), contentDescription = null, modifier = Modifier.size(sizing.component(32.dp)).clip(RoundedCornerShape(6.dp))); Spacer(modifier = Modifier.width(sizing.spacing(12.dp))) }
                    Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.common_select), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

        fr.geotower.ui.components.DefaultCountryPreferenceCard(
            defaultCountry = defaultCountry,
            onClick = onOpenDefaultCountrySheet,
            shape = cardShape,
            border = cardBorder,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = onSafeClick,
            clickId = "onboarding_default_country"
        )

        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        // --- CARTE UNITÉS ---
        Surface(onClick = { onSafeClick("onboarding_unit") { onOpenUnitSheet() } }, color = if (useOneUi) bubbleColor else Color.Transparent, border = cardBorder, shape = cardShape, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp)), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_units_title), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                    val unitDesc = if(AppConfig.distanceUnit.intValue == 0) "km, km/h" else "mi, mph"
                    Text(unitDesc, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(sizing.component(32.dp)), contentAlignment = Alignment.Center) { Text(text = "📏", fontSize = sizing.text(24.sp)) }
                    Spacer(Modifier.width(sizing.spacing(8.dp)))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        // Le mode simplifié était un interrupteur de plus en bas de cette page, alors qu'il décide
        // de la forme de toute l'app : il a désormais sa propre étape ([StepDisplayModeDesign]),
        // juste après l'accueil.
    }
}

// ==========================================
// --- ÉTAPE MODE D'AFFICHAGE (SIMPLIFIÉ / COMPLET) ---
// ==========================================
/**
 * Étape « comment voulez-vous utiliser GeoTower ? », posée juste après l'accueil.
 *
 * Le mode simplifié n'est pas un réglage de confort : il change la racine de la navigation (carte
 * au lancement), remplace l'accueil par un tiroir latéral et fusionne les fiches. Le proposer comme
 * un interrupteur discret en fin de tuto revenait à le réserver à ceux qui n'en ont pas besoin —
 * ceux qui découvrent le domaine ne descendaient jamais jusque-là.
 *
 * D'où deux cartes côte à côte ([DisplayModeCard]) : une comparaison, pas un interrupteur à
 * subir. La description longue du mode retenu s'affiche dessous et change au toucher, et le bloc
 * de détails rappelle ensuite ce que le mode simplifié modifie concrètement — dont le fait qu'on
 * peut en changer plus tard.
 */
@Composable
fun StepDisplayModeDesign(useOneUi: Boolean) {
    val context = LocalContext.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val simpleMode by AppConfig.simpleMode

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        Icon(Icons.Outlined.ViewAgenda, null, modifier = Modifier.size(sizing.component(80.dp)), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(stringResource(R.string.onboarding_display_mode_title), style = sizing.textStyle(MaterialTheme.typography.headlineMedium), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(
            text = stringResource(R.string.onboarding_display_mode_desc),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        // Les deux modes côte à côte, visibles sans défiler : la comparaison se fait d'un coup
        // d'œil, et l'écran annonce d'emblée qu'il y a deux chemins. `IntrinsicSize.Min` aligne
        // leurs hauteurs — deux cartes de tailles différentes désigneraient un gagnant.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            DisplayModeCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Map,
                title = stringResource(R.string.settings_simple_mode_title),
                tagline = stringResource(R.string.onboarding_display_mode_simple_tagline),
                isSelected = simpleMode,
                useOneUi = useOneUi,
                onClick = { AppConfig.setSimpleMode(context, true) }
            )
            DisplayModeCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Dashboard,
                title = stringResource(R.string.onboarding_display_mode_full_title),
                tagline = stringResource(R.string.onboarding_display_mode_full_tagline),
                isSelected = !simpleMode,
                useOneUi = useOneUi,
                onClick = { AppConfig.setSimpleMode(context, false) }
            )
        }

        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

        // La phrase complète du mode retenu, sous les deux cartes : une carte étroite ne peut
        // porter qu'une accroche, et taper sur l'autre mode doit expliquer, pas seulement cocher.
        Text(
            text = if (simpleMode) {
                stringResource(R.string.onboarding_display_mode_simple_desc)
            } else {
                stringResource(R.string.onboarding_display_mode_full_desc)
            },
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(
            text = stringResource(R.string.onboarding_display_mode_details_title),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.titleMedium),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            PermissionDetailItem(
                icon = Icons.Default.Map,
                title = stringResource(R.string.onboarding_display_mode_start_title),
                description = stringResource(R.string.onboarding_display_mode_start_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.Menu,
                title = stringResource(R.string.onboarding_display_mode_menu_title),
                description = stringResource(R.string.onboarding_display_mode_menu_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.Check,
                title = stringResource(R.string.onboarding_display_mode_reversible_title),
                description = stringResource(R.string.onboarding_display_mode_reversible_desc)
            )
        }
    }
}

// ==========================================
// --- ÉTAPE MODE DE NAVIGATION (ACCUEIL / BARRE) ---
// ==========================================
/**
 * Étape « comment voulez-vous naviguer ? », posée juste après le mode d'affichage.
 *
 * Permet de choisir entre l'accueil classique et la barre de navigation (en bas sur téléphone,
 * sur le côté sur grand écran), en expliquant concrètement ce que change chaque option.
 */
@Composable
fun StepNavigationModeDesign(useOneUi: Boolean) {
    val context = LocalContext.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val appNavMode by AppConfig.appNavMode
    val isBottomNav = appNavMode == AppConfig.APP_NAV_MODE_BOTTOM_BAR
    val simpleMode by AppConfig.simpleMode
    val bottomNavTabs by AppConfig.bottomNavTabs
    val useSideNavLabel = LocalGeoTowerAdaptiveInfo.current.supportsSplitPane

    val actualNavTabs = remember(bottomNavTabs) {
        val configured = bottomNavTabs.mapNotNull { BottomNavTab.fromId(it) }
        if (configured.isEmpty()) {
            listOf(
                BottomNavTab.NEARBY,
                BottomNavTab.MAP,
                BottomNavTab.TRIPS,
                BottomNavTab.STATS,
                BottomNavTab.MORE
            )
        } else {
            configured + BottomNavTab.MORE
        }
    }
    val actualNavTabLabels = actualNavTabs.map { stringResource(it.labelRes) }.joinToString(", ")

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        Icon(Icons.Default.Menu, null, modifier = Modifier.size(sizing.component(80.dp)), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(
            text = stringResource(R.string.onboarding_nav_mode_title),
            style = sizing.textStyle(MaterialTheme.typography.headlineMedium),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(
            text = stringResource(R.string.onboarding_nav_mode_desc),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            DisplayModeCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Dashboard,
                title = stringResource(R.string.settings_nav_mode_standard),
                tagline = stringResource(R.string.onboarding_nav_mode_standard_tagline),
                isSelected = !isBottomNav,
                useOneUi = useOneUi,
                onClick = { AppConfig.setAppNavMode(context, AppConfig.APP_NAV_MODE_STANDARD) }
            )
            DisplayModeCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.ViewAgenda,
                title = stringResource(
                    if (useSideNavLabel) R.string.settings_nav_mode_side_bar
                    else R.string.settings_nav_mode_bottom_bar
                ),
                tagline = stringResource(
                    if (useSideNavLabel) R.string.onboarding_nav_mode_side_bar_tagline
                    else R.string.onboarding_nav_mode_bottom_bar_tagline
                ),
                isSelected = isBottomNav,
                useOneUi = useOneUi,
                onClick = { AppConfig.setAppNavMode(context, AppConfig.APP_NAV_MODE_BOTTOM_BAR) }
            )
        }

        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

        Text(
            text = if (isBottomNav) {
                stringResource(
                    if (useSideNavLabel) R.string.settings_nav_mode_side_bar_desc_dynamic
                    else R.string.settings_nav_mode_bottom_bar_desc_dynamic,
                    actualNavTabs.size,
                    actualNavTabLabels
                )
            } else {
                stringResource(R.string.settings_nav_mode_standard_desc)
            },
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )

        if (simpleMode) {
            Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
            Text(
                text = stringResource(R.string.onboarding_nav_mode_simple_mode_note),
                textAlign = TextAlign.Center,
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(
            text = stringResource(R.string.onboarding_nav_mode_details_title),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.titleMedium),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            PermissionDetailItem(
                icon = Icons.Outlined.Dashboard,
                title = stringResource(R.string.settings_nav_mode_standard),
                description = stringResource(R.string.onboarding_nav_mode_standard_detail)
            )
            PermissionDetailItem(
                icon = Icons.Outlined.ViewAgenda,
                title = stringResource(
                    if (useSideNavLabel) R.string.settings_nav_mode_side_bar
                    else R.string.settings_nav_mode_bottom_bar
                ),
                description = stringResource(R.string.onboarding_nav_mode_bar_detail, actualNavTabLabels)
            )
            PermissionDetailItem(
                icon = Icons.Default.Check,
                title = stringResource(R.string.onboarding_nav_mode_reversible_title),
                description = stringResource(R.string.onboarding_nav_mode_reversible_desc)
            )
        }
    }
}

/**
 * Une des deux cartes « mode d'affichage », prévue pour vivre à côté de sa jumelle : contenu
 * centré, hauteur imposée par la [Row] parente, et un état sélectionné qui se voit sans lire
 * (fond, contour, pastille cochée) — pas seulement une nuance de gris.
 */
@Composable
private fun DisplayModeCard(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    tagline: String,
    isSelected: Boolean,
    useOneUi: Boolean,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val shape = RoundedCornerShape(sizing.component(if (useOneUi) 22.dp else 12.dp))
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        shape = shape,
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sizing.spacing(16.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(sizing.component(36.dp))
            )
            Spacer(Modifier.height(sizing.spacing(8.dp)))
            Text(
                text = title,
                textAlign = TextAlign.Center,
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Spacer(Modifier.height(sizing.spacing(4.dp)))
            Text(
                text = tagline,
                textAlign = TextAlign.Center,
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = if (isSelected) contentColor.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isSelected) {
                Spacer(Modifier.height(sizing.spacing(8.dp)))
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(sizing.component(20.dp))
                )
            }
        }
    }
}

// ==========================================
// --- ÉTAPE TRAITEMENT LOCAL DES DONNÉES ---
// ==========================================
/**
 * Étape « provenance des données », posée juste AVANT la base de données.
 *
 * L'ordre n'est pas cosmétique : le cran choisi ici décide de ce que la page suivante propose
 * (télécharger la base ou la générer sur l'appareil, cf. [AppConfig.dbForcedLocal]). Placée après,
 * elle aurait contredit un téléchargement déjà lancé.
 *
 * La liste des crans vient de [LocalModeLevelControls], le panneau que les Réglages utilisent :
 * même vocabulaire, mêmes garde-fous (kill-switch distant, appareil inéligible).
 */
@Composable
fun StepLocalModeDesign(useOneUi: Boolean) {
    val sizing = LocalGeoTowerUiStyle.current.sizing

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        Icon(Icons.Outlined.Storage, null, modifier = Modifier.size(sizing.component(80.dp)), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(stringResource(R.string.local_mode_settings_title), style = sizing.textStyle(MaterialTheme.typography.headlineMedium), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(
            text = stringResource(R.string.onboarding_local_mode_desc),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

        // Rassurer avant la liste : au premier lancement, « Serveur » est un choix, pas un défaut
        // subi — et c'est celui qui ne demande rien.
        Text(
            text = stringResource(R.string.onboarding_local_mode_hint),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

        LocalModeLevelControls(useOneUi = useOneUi, showIntro = false)
    }
}

@Composable
private fun OnboardingPermissionDeniedDialog(
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    shape: Shape,
    onContinue: () -> Unit,
    onRetry: () -> Unit
) {
    fr.geotower.ui.components.GeoTowerAlertDialog(
        onDismissRequest = { },
        title = title,
        text = text,
        shape = shape,
        containerColor = MaterialTheme.colorScheme.surface,
        confirmButton = {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(stringResource(R.string.common_try_again), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onContinue) {
                Text(stringResource(R.string.common_continue_anyway), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun StepWelcomeDesign(
    useOneUi: Boolean,
    cardShape: Shape,
    cardBorder: BorderStroke?,
    bubbleColor: Color,
    onOpenLanguageSheet: () -> Unit,
    onSafeClick: SafeClick
) {
    val context = LocalContext.current
    val logoResId by AppIconManager.currentIconRes
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val appLogoDrawingChoice by AppConfig.appLogoDrawingChoice
    val activeLauncherIcon = if (logoResId != 0) logoResId else AppIconManager.getLogoResId(context)
    val displayLogoResId = AppLogoDrawingResources.resolve(appLogoDrawingChoice, activeLauncherIcon, isDark)

    val appLanguage by AppConfig.appLanguage
    val sizing = LocalGeoTowerUiStyle.current.sizing

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

        AppLogoImage(
            resId = displayLogoResId,
            modifier = Modifier.size(sizing.component(150.dp)),
            contentDescription = stringResource(R.string.common_logo)
        )

        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(stringResource(R.string.brand_geotower), style = sizing.textStyle(MaterialTheme.typography.headlineMedium), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(
            text = stringResource(R.string.onboarding_welcome_desc),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

        // --- CARTE LANGUE (déplacée ici pour le choix dès le 1er écran) ---
        val flag = AppLocale.languageFlag(appLanguage)
        val displayLanguage = stringResource(AppLocale.languageDisplayNameRes(appLanguage))
        Surface(onClick = { onSafeClick("onboarding_language") { onOpenLanguageSheet() } }, color = if (useOneUi) bubbleColor else Color.Transparent, border = cardBorder, shape = cardShape, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp)), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_app_language), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.common_current_value, displayLanguage), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(sizing.component(32.dp)), contentAlignment = Alignment.Center) { Text(text = flag, fontSize = sizing.text(24.sp)) }
                    Spacer(Modifier.width(sizing.spacing(8.dp)))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            PermissionDetailItem(
                icon = Icons.Default.LocationOn,
                title = stringResource(R.string.onboarding_welcome_nearby_title),
                description = stringResource(R.string.onboarding_welcome_nearby_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.Map,
                title = stringResource(R.string.onboarding_welcome_map_title),
                description = stringResource(R.string.onboarding_welcome_map_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.Check,
                title = stringResource(R.string.onboarding_welcome_tools_title),
                description = stringResource(R.string.onboarding_welcome_tools_desc)
            )
        }
    }
}

@Composable
fun StepLocationPermissionDesign() {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        Icon(Icons.Default.LocationOn, null, modifier = Modifier.size(sizing.component(80.dp)), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(stringResource(R.string.onboarding_location_title), style = sizing.textStyle(MaterialTheme.typography.headlineMedium), fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(
            text = stringResource(R.string.onboarding_location_desc),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            PermissionDetailItem(
                icon = Icons.Default.LocationOn,
                title = stringResource(R.string.onboarding_location_nearby_title),
                description = stringResource(R.string.onboarding_location_nearby_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.Map,
                title = stringResource(R.string.onboarding_location_map_title),
                description = stringResource(R.string.onboarding_location_map_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.Check,
                title = stringResource(R.string.onboarding_location_privacy_title),
                description = stringResource(R.string.onboarding_location_privacy_desc)
            )
        }
    }
}

@Composable
fun StepNotificationsPermissionDesign() {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        Icon(Icons.Default.Notifications, null, modifier = Modifier.size(sizing.component(80.dp)), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(stringResource(R.string.onboarding_notifications_title), style = sizing.textStyle(MaterialTheme.typography.headlineMedium), fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(
            text = stringResource(R.string.onboarding_notifications_desc),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            PermissionDetailItem(
                icon = Icons.Default.Notifications,
                title = stringResource(R.string.onboarding_notifications_download_title),
                description = stringResource(R.string.onboarding_notifications_download_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.Map,
                title = stringResource(R.string.onboarding_notifications_update_title),
                description = stringResource(R.string.onboarding_notifications_update_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.Check,
                title = stringResource(R.string.onboarding_notifications_control_title),
                description = stringResource(R.string.onboarding_notifications_control_desc)
            )
        }
    }
}

@Composable
fun StepNearbyDevicesPermissionDesign() {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        Icon(Icons.Default.Bluetooth, null, modifier = Modifier.size(sizing.component(80.dp)), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(stringResource(R.string.onboarding_nearby_devices_title), style = sizing.textStyle(MaterialTheme.typography.headlineMedium), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(
            text = stringResource(R.string.onboarding_nearby_devices_desc),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            PermissionDetailItem(
                icon = Icons.Default.Watch,
                title = stringResource(R.string.onboarding_nearby_devices_watch_title),
                description = stringResource(R.string.onboarding_nearby_devices_watch_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.Bluetooth,
                title = stringResource(R.string.onboarding_nearby_devices_bg_title),
                description = stringResource(R.string.onboarding_nearby_devices_bg_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.Check,
                title = stringResource(R.string.onboarding_nearby_devices_optional_title),
                description = stringResource(R.string.onboarding_nearby_devices_optional_desc)
            )
        }
    }
}

/**
 * Étape « suivi live » : elle allume le service de suivi GPS, pas les notifications de l'app.
 *
 * Les deux permissions y jouent des rôles distincts, d'où deux launchers :
 *  - la localisation précise **conditionne** le suivi (sans elle, il n'y a rien à suivre) ;
 *  - POST_NOTIFICATIONS ne décide que de la **visibilité** de la notification live. La refuser
 *    (à l'étape précédente ou ici) n'empêche plus le suivi de tourner.
 */
@Composable
fun StepLiveTrackingDesign(
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    // L'opérateur ne se choisit PAS ici (la feuille de sélection appartient à l'étape des
    // préférences) : il n'est lu que pour dire ce que le suivi va viser.
    defaultOperator: String
) {
    val context = LocalContext.current
    val liveTrackingEnabled by AppConfig.enableLiveTracking
    val hasOperator = defaultOperator != "Aucun"
    val sizing = LocalGeoTowerUiStyle.current.sizing

    var notificationPermissionMissing by remember {
        mutableStateOf(LiveTrackingController.notificationPermissionMissing(context))
    }
    var locationRefused by remember { mutableStateOf(false) }

    // Launchers plutôt qu'un cast de LocalContext en Activity : le contexte fourni ici est le
    // contexte localisé (GeoTowerLocaleProvider), le cast serait null.
    fun enableTracking() {
        val result = LiveTrackingController.setEnabled(context, true)
        locationRefused = result == LiveTrackingController.StartResult.MissingPreciseLocation
        if (
            result == LiveTrackingController.StartResult.Started &&
            LiveTrackingController.shouldOpenPromotedNotificationSettings(context)
        ) {
            LiveTrackingController.openPromotedNotificationSettings(context)
        }
    }

    // Accordée ou non, le suivi démarre : cette permission ne pilote que l'affichage.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        notificationPermissionMissing = !isGranted
        enableTracking()
    }

    fun offerNotificationThenEnable() {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            LiveTrackingController.notificationPermissionMissing(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            enableTracking()
        }
    }

    // La localisation, elle, est bloquante : refusée à l'étape 1, on la redemande ici plutôt que
    // de laisser l'interrupteur retomber tout seul sans explication.
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            locationRefused = false
            offerNotificationThenEnable()
        } else {
            locationRefused = true
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        // Icône de position et non de notification : l'étape précédente portait les notifications,
        // celle-ci porte le suivi. Deux écrans identiques donnaient deux fois « les notifications ».
        Icon(Icons.Default.MyLocation, null, modifier = Modifier.size(sizing.component(80.dp)), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(stringResource(R.string.onboarding_live_notifications_title), style = sizing.textStyle(MaterialTheme.typography.headlineMedium), fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(
            text = stringResource(R.string.onboarding_live_notifications_desc),
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(sizing.spacing(24.dp)))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            PermissionDetailItem(
                icon = Icons.Default.MyLocation,
                title = stringResource(R.string.onboarding_live_notifications_operator_title),
                description = stringResource(R.string.onboarding_live_notifications_operator_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.LocationOn,
                title = stringResource(R.string.onboarding_live_notifications_nearest_title),
                description = stringResource(R.string.onboarding_live_notifications_nearest_desc)
            )
            PermissionDetailItem(
                icon = Icons.Default.Check,
                title = stringResource(R.string.onboarding_live_notifications_control_title),
                description = stringResource(R.string.onboarding_live_notifications_control_desc)
            )
        }

        Spacer(Modifier.height(sizing.spacing(16.dp)))

        fr.geotower.ui.components.LiveNotificationCard(
            title = stringResource(R.string.onboarding_live_notifications_title),
            desc = if (hasOperator) {
                stringResource(R.string.onboarding_live_notifications_selected_operator, defaultOperator)
            } else {
                stringResource(R.string.onboarding_live_notifications_nearest_mode)
            },
            checked = liveTrackingEnabled,
            onCheckedChange = { isChecked ->
                if (!isChecked) {
                    LiveTrackingController.setEnabled(context, false)
                    locationRefused = false
                } else if (LiveTrackingController.hasPreciseLocationPermission(context)) {
                    offerNotificationThenEnable()
                } else {
                    // Localisation refusée à l'étape 1 : on la redemande, c'est elle qui manque.
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            enabled = true,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi
        )

        // Deux messages distincts, pour deux causes distinctes.
        if (locationRefused) {
            Spacer(Modifier.height(sizing.spacing(8.dp)))
            Text(
                text = stringResource(R.string.onboarding_live_tracking_needs_location),
                textAlign = TextAlign.Center,
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.error
            )
        } else if (liveTrackingEnabled && notificationPermissionMissing) {
            Spacer(Modifier.height(sizing.spacing(8.dp)))
            Text(
                text = stringResource(R.string.onboarding_live_tracking_notification_hidden),
                textAlign = TextAlign.Center,
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StepThemeDesign(useOneUi: Boolean, cardShape: Shape, cardBorder: BorderStroke?, bubbleColor: Color, onSafeClick: SafeClick) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)

    var themeMode by AppConfig.themeMode
    var isBlurEnabled by AppConfig.isBlurEnabled
    val uiScalePercent by AppConfig.uiScalePercent
    val sizing = LocalGeoTowerUiStyle.current.sizing

    fun updateOneUi(enabled: Boolean) {
        val mode = AppUiMode.fromOneUiEnabled(enabled)
        AppConfig.uiMode.value = mode
        prefs.edit().putString(AppConfig.PREF_UI_MODE, mode.storageKey).apply()
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        Icon(Icons.Outlined.Smartphone, null, modifier = Modifier.size(sizing.component(80.dp)), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(stringResource(R.string.settings_section_appearance), style = sizing.textStyle(MaterialTheme.typography.headlineMedium), fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(stringResource(R.string.onboarding_theme_desc), textAlign = TextAlign.Center, style = sizing.textStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))

        val liquidGlassEnabled by AppConfig.bottomNavLiquidGlass
        val glassEffectMode = AppConfig.glassEffectMode
        // --- APPEL AU COMPOSANT CENTRALISÉ ---
        fr.geotower.ui.components.AppearanceOptionsBlock(
            themeMode = themeMode, onThemeChange = {
                themeMode = it
                prefs.edit().putInt("theme_mode", it).apply()
                AppConfig.syncSystemNightMode(context, prefs, it)
            },
            useOneUi = useOneUi, onOneUiChange = ::updateOneUi,
            liquidGlassEnabled = liquidGlassEnabled,
            onLiquidGlassChange = { AppConfig.setBottomNavLiquidGlass(prefs, it) },
            isBlur = isBlurEnabled, onBlurChange = { isBlurEnabled = it; prefs.edit().putBoolean("is_blur_enabled", it).apply() },
            glassEffectMode = glassEffectMode,
            onGlassEffectModeChange = { AppConfig.setGlassEffectMode(prefs, it) },
            uiScalePercent = uiScalePercent,
            onUiScalePercentChange = { newPercent ->
                AppConfig.uiScalePercent.intValue = newPercent
                prefs.edit().putInt(AppConfig.PREF_UI_SCALE_PERCENT, newPercent).apply()
            },
            appIconRes = null, // Pas de sélecteur d'icône au 1er lancement
            onAppIconClick = null,
            shape = cardShape, border = cardBorder, bubbleColor = bubbleColor, safeClick = onSafeClick
        )

        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        fr.geotower.ui.components.ColorPalettePickerContent(
            useOneUi = useOneUi,
            bubbleColor = bubbleColor
        )

        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
    }
}

@Composable
fun StepMapDesign(useOneUi: Boolean, bubbleColor: Color, onSafeClick: SafeClick) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)

    var mapProvider by AppConfig.mapProvider
    var ignStyle by AppConfig.ignStyle
    val sizing = LocalGeoTowerUiStyle.current.sizing

    val cardShape = if (useOneUi) RoundedCornerShape(28.dp) else RoundedCornerShape(12.dp)
    val cardBorder = if (useOneUi) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        Icon(Icons.Default.Map, null, modifier = Modifier.size(sizing.component(80.dp)), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(stringResource(R.string.settings_section_mapping), style = sizing.textStyle(MaterialTheme.typography.headlineMedium), fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(stringResource(R.string.onboarding_mapping_desc), textAlign = TextAlign.Center, style = sizing.textStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))

        // --- APPEL AU COMPOSANT CENTRALISÉ ---
        fr.geotower.ui.components.MappingOptionsBlock(
            mapProvider = mapProvider,
            onMapProviderChange = { mapProvider = it; prefs.edit().putInt("map_provider", it).apply() },
            ignStyle = ignStyle,
            onIgnStyleChange = { ignStyle = it; prefs.edit().putInt("ign_style", it).apply() },
            shape = cardShape,
            border = cardBorder,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = onSafeClick
        )
    }
}
// ==========================================
// --- NOUVELLE ÉTAPE : BASE DE DONNÉES ---
// ==========================================
@Composable
fun StepDatabaseDesign(
    useOneUi: Boolean,
    cardShape: Shape,
    cardBorder: BorderStroke?,
    bubbleColor: Color,
    onSafeClick: SafeClick,
    isActive: Boolean = true,
    savedApiServerMode: ApiServerMode? = null,
    onEnableTemporaryAutoApiMode: (ApiServerMode) -> Unit = {},
    onRestoreSavedApiServerMode: () -> Unit = {},
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val workManager = remember { androidx.work.WorkManager.getInstance(context) }
    val bulkWorkInfos by workManager
        .getWorkInfosForUniqueWorkFlow(DatabaseBulkUpdate.UNIQUE_WORK_NAME)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val isBulkUpdateRunning = bulkWorkInfos.any { workInfo -> !workInfo.state.isFinished }
    var isCheckingBulkUpdates by remember { mutableStateOf(false) }
    var bulkCheckIncomplete by remember { mutableStateOf(false) }
    val databaseRefreshState = rememberDatabaseRefreshState()
    val isOnline by rememberNetworkConnectivityState()
    val apiServerMode by ApiEndpoints.mode
    val serverStatus by rememberServerReachabilityState(isOnline)

    LaunchedEffect(isActive, isOnline, apiServerMode) {
        if (isActive && isOnline && apiServerMode != ApiServerMode.AUTO) {
            ServerReachability.refresh(force = true)
        }
    }

    val showTempAutoOffer = shouldOfferTemporaryAutoApiMode(
        isOnline = isOnline,
        apiServerMode = apiServerMode,
        hasTemporaryAutoOverride = savedApiServerMode != null,
    )
    val isForcedSourceBlocked = serverStatus == ServerStatus.UNREACHABLE || bulkCheckIncomplete
    // Les cartes individuelles vérifient chacune leur propre version distante. Elles doivent
    // rester actionnables pendant que la vérification groupée termine, sinon une base déjà
    // identifiée par sa carte resterait inutilement bloquée.
    val disableIndividualDownloads = isBulkUpdateRunning
    // Génération locale : réservée aux appareils éligibles (RAM/stockage). Dès le 1er lancement, un
    // message « non disponible sur cet appareil » n'apporterait rien : on masque la carte.
    val buildEligibility = remember { LocalBuildCapability.evaluate(context) }
    // ... et réservée au cran de traitement local qui la prévoit, choisi à l'étape précédente —
    // comme dans les Réglages. Sans cette condition, la page proposerait de générer la base juste
    // après que l'utilisateur a répondu « Serveur », et les deux cartes se contrediraient.
    val buildsDbLocally = AppConfig.levelBuildsDbLocally(AppConfig.effectiveLocalModeLevel())
    // Cette page ne montre QUE ce que le cran choisi juste avant rend possible. C'est un parcours
    // guidé, pas le tableau de bord des Réglages : une carte dont le bouton est mort n'y est pas
    // une information, c'est une impasse. Deux conséquences, qui se composent :
    //  - la base est générée ici (cran « base en local » + appareil éligible) → les cartes de
    //    téléchargement mobile et radio n'ont plus rien à proposer ;
    //  - cran maximal → la base eNB/gNB est coupée pour tout le monde (elle n'est pas générable,
    //    cf. [AppConfig.blockServerDatabase]), sa carte n'a plus lieu d'être.
    // Un appareil INÉLIGIBLE au cran maximal garde donc mobile + radio (téléchargées, sinon
    // l'application n'aurait aucune donnée) et perd la eNB : exactement ce que la page affiche.
    val generatesInstead = AppConfig.dbForcedLocal()
    val serverDataCutOff = AppConfig.blockCommunityAndUpdates()
    val activeCountry by remember {
        fr.geotower.data.db.DatabaseCountryStore.getActive(context)
        fr.geotower.data.db.DatabaseCountryStore.activeCountryState
    }
    val isFrance = activeCountry == fr.geotower.data.db.DatabaseCountry.FR
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        Icon(
            painter = painterResource(R.drawable.ic_material_database),
            contentDescription = null,
            modifier = Modifier.size(sizing.component(80.dp)),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

        Text(stringResource(R.string.settings_section_database), style = sizing.textStyle(MaterialTheme.typography.headlineMedium), fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
        Text(
            // « Téléchargez toute la base… » n'a plus de sens quand l'appareil la construit :
            // la page dirait le contraire de ce qu'elle propose.
            text = if (generatesInstead) {
                stringResource(R.string.onboarding_offline_desc_local_build)
            } else {
                stringResource(R.string.onboarding_offline_desc)
            },
            textAlign = TextAlign.Center,
            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))

        if (!generatesInstead && showTempAutoOffer) {
            val forcedHost = fr.geotower.ui.components.apiServerModeHosts(apiServerMode)
            val containerColor = if (isForcedSourceBlocked) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
            val contentColor = if (isForcedSourceBlocked) {
                MaterialTheme.colorScheme.onTertiaryContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            }
            val accentColor = if (isForcedSourceBlocked) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.secondary
            }
            val onAccentColor = if (isForcedSourceBlocked) {
                MaterialTheme.colorScheme.onTertiary
            } else {
                MaterialTheme.colorScheme.onSecondary
            }
            Surface(
                shape = cardShape,
                color = containerColor,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(sizing.spacing(16.dp)),
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))
                    ) {
                        Icon(
                            imageVector = if (isForcedSourceBlocked) Icons.Default.CloudOff else Icons.Outlined.Storage,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(sizing.component(22.dp))
                        )
                        Text(
                            text = stringResource(
                                if (isForcedSourceBlocked) {
                                    R.string.onboarding_database_forced_source_blocked_title
                                } else {
                                    R.string.onboarding_database_forced_source_active_title
                                }
                            ),
                            style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                    }
                    Text(
                        text = stringResource(
                            if (isForcedSourceBlocked) {
                                R.string.onboarding_database_forced_source_blocked_desc
                            } else {
                                R.string.onboarding_database_forced_source_active_desc
                            },
                            forcedHost
                        ),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = contentColor
                    )
                    Button(
                        onClick = {
                            onSafeClick("onboarding_database_switch_temp_auto") {
                                val modeToSave = apiServerMode
                                onEnableTemporaryAutoApiMode(modeToSave)
                                bulkCheckIncomplete = false
                                coroutineScope.launch {
                                    ServerReachability.refresh(force = true)
                                    databaseRefreshState.refresh()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = onAccentColor
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_database_forced_source_switch_auto),
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        } else if (!generatesInstead && savedApiServerMode != null) {
            val savedHost = fr.geotower.ui.components.apiServerModeHosts(savedApiServerMode)
            Surface(
                shape = cardShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(sizing.spacing(14.dp)),
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp))
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_database_temp_auto_active_title),
                        style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = stringResource(R.string.onboarding_database_temp_auto_active_desc, savedHost),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                onSafeClick("onboarding_database_restore_saved_source") {
                                    onRestoreSavedApiServerMode()
                                    bulkCheckIncomplete = false
                                    coroutineScope.launch {
                                        ServerReachability.refresh(force = true)
                                        databaseRefreshState.refresh()
                                    }
                                }
                            }
                        ) {
                            Text(stringResource(R.string.onboarding_database_temp_auto_restore))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
        }

        if (!generatesInstead) {
            Button(
                onClick = {
                    onSafeClick("onboarding_database_download_all") {
                        isCheckingBulkUpdates = true
                        coroutineScope.launch {
                            val result = DatabaseBulkUpdate.checkAvailableUpdates(context, workManager)
                            bulkCheckIncomplete = !result.isComplete
                            if (result.targetActions.isNotEmpty()) {
                                DatabaseBulkUpdate.enqueueDetailed(workManager, result.targetActions)
                            }
                            isCheckingBulkUpdates = false
                        }
                    }
                },
                enabled = !isCheckingBulkUpdates && !isBulkUpdateRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    // Le libellé peut occuper deux lignes lorsque la taille de police système ou
                    // celle de l'interface est augmentée. Une hauteur fixe coupait alors la ligne
                    // inférieure ; 56 dp reste la hauteur minimale du bouton, qui peut désormais
                    // grandir pour contenir tout son contenu.
                    .heightIn(min = sizing.component(56.dp)),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null)
                Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                Text(
                    text = when {
                        isCheckingBulkUpdates -> stringResource(R.string.database_update_all_checking)
                        isBulkUpdateRunning -> stringResource(R.string.database_update_all_running)
                        else -> stringResource(R.string.database_download_all_action)
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = sizing.text(18.sp),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
            Text(
                text = stringResource(
                    R.string.onboarding_download_all_country_hint,
                    "${activeCountry.flagEmoji} ${activeCountry.displayName}"
                ),
                textAlign = TextAlign.Center,
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

            if (isFrance) {
                fr.geotower.ui.components.DatabaseDownloadCard(
                    useOneUi = useOneUi,
                    shape = cardShape,
                    border = cardBorder,
                    bubbleColor = bubbleColor,
                    title = "${stringResource(R.string.settings_database_online_title)} (France — ANFR)",
                    onSafeClick = onSafeClick,
                    refreshState = databaseRefreshState,
                    disableDownloadAction = disableIndividualDownloads,
                    country = fr.geotower.data.db.DatabaseCountry.FR
                )

                Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

                fr.geotower.ui.components.RadioDatabaseDownloadCard(
                    useOneUi = useOneUi,
                    shape = cardShape,
                    border = cardBorder,
                    bubbleColor = bubbleColor,
                    onSafeClick = onSafeClick,
                    refreshState = databaseRefreshState,
                    disableDownloadAction = disableIndividualDownloads
                )
            } else {
                fr.geotower.ui.components.DatabaseDownloadCard(
                    useOneUi = useOneUi,
                    shape = cardShape,
                    border = cardBorder,
                    bubbleColor = bubbleColor,
                    title = "${stringResource(R.string.settings_database_online_title)} (Canada — ISDE)",
                    onSafeClick = onSafeClick,
                    refreshState = databaseRefreshState,
                    disableDownloadAction = disableIndividualDownloads,
                    country = fr.geotower.data.db.DatabaseCountry.CA
                )
            }
        }

        val showLocalBuildCard = buildEligibility.eligible && buildsDbLocally
        val showEnbCard = isFrance && !serverDataCutOff

        if (showLocalBuildCard) {
            if (!generatesInstead) {
                Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
            }

            fr.geotower.ui.components.LocalDbBuildCard(
                useOneUi = useOneUi,
                shape = cardShape,
                border = cardBorder,
                bubbleColor = bubbleColor,
                onSafeClick = onSafeClick
            )
        }

        // Identifiants eNB/gNB : donnée du partenaire eNB-Analytics (pas de l'ANFR), d'où
        // l'attribution cliquable portée par la carte elle-même. Absente au cran maximal, qui la
        // coupe pour tous les appareils, et réservée à la France.
        if (showEnbCard) {
            if (!generatesInstead || showLocalBuildCard) {
                Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
            }
            fr.geotower.ui.components.EnbDatabaseDownloadCard(
                useOneUi = useOneUi,
                shape = cardShape,
                border = cardBorder,
                bubbleColor = bubbleColor,
                onSafeClick = onSafeClick,
                refreshState = databaseRefreshState,
                disableDownloadAction = disableIndividualDownloads
            )
        }

        // Une carte qui disparaît sans un mot ressemble à un bug. Le cran précédent l'annonce
        // déjà dans sa description ; ici on le rappelle là où le manque se voit.
        if (isFrance && serverDataCutOff) {
            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
            Text(
                text = stringResource(R.string.onboarding_database_enb_cut_by_level),
                textAlign = TextAlign.Center,
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
// --- COMPOSANTS UTILITAIRES ---

@Composable
fun PermissionDetailItem(icon: ImageVector, title: String, description: String) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sizing.spacing(14.dp)),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(sizing.component(40.dp))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(sizing.component(20.dp))
                    )
                }
            }
            Spacer(modifier = Modifier.width(sizing.spacing(14.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = sizing.textStyle(MaterialTheme.typography.titleSmall), fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(sizing.spacing(2.dp)))
                Text(text = description, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun PagerIndicator(totalSteps: Int, currentStep: Int) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        repeat(totalSteps) { index ->
            val isActive = index == currentStep
            val color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            val width = if (isActive) sizing.component(32.dp) else sizing.component(12.dp)
            Box(modifier = Modifier.padding(horizontal = sizing.spacing(4.dp)).height(sizing.component(8.dp)).width(width).clip(RoundedCornerShape(4.dp)).background(color))
        }
    }
}

@Composable
fun DrawableImage(resId: Int, modifier: Modifier = Modifier) {
    AppLogoImage(resId = resId, modifier = modifier)
}
