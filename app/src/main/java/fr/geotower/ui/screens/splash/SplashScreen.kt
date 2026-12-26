package fr.geotower.ui.screens.splash

import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import fr.geotower.ui.components.AppLogoImage
import androidx.navigation.NavController
import fr.geotower.R
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppLogger
import fr.geotower.utils.AppIconManager
import fr.geotower.utils.AppLogoDrawingResources
import fr.geotower.utils.AppConfig
import kotlinx.coroutines.*

private const val TAG_SPLASH = "GeoTowerDb"

/**
 * Vérification de l'état de la base locale et d'une éventuelle mise à jour distante en tâche de fond.
 * Appelée depuis MainActivity.onCreate() pour tourner même lorsque SplashScreen est désactivé ou sauté.
 */
suspend fun runStartupDatabaseCheck(context: android.content.Context) = withContext(Dispatchers.IO) {
    try {
        val appContext = context.applicationContext
        val localStatus = fr.geotower.data.db.GeoTowerDatabaseValidator.getInstalledDatabaseStatus(appContext)
        withContext(Dispatchers.Main) {
            AppConfig.localDatabaseState.value = localStatus.state
        }

        val currentVersion = if (localStatus.state != fr.geotower.data.db.GeoTowerDatabaseValidator.LocalDatabaseState.MISSING) {
            fr.geotower.data.db.GeoTowerDatabaseValidator.getInstalledDatabaseVersion(appContext)
        } else {
            null
        }

        val latestVersion =
            if (RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.DATABASE_UPDATE_CHECK)) {
                fr.geotower.data.api.DatabaseDownloader.getLatestDatabaseVersion()
            } else {
                null
            }
        val updateAvailable = fr.geotower.data.db.DatabaseVersionPolicy.isRemoteNewer(latestVersion, currentVersion)
        withContext(Dispatchers.Main) {
            AppConfig.isDbUpdateAvailable.value = updateAvailable
        }
    } catch (e: Exception) {
        AppLogger.w(TAG_SPLASH, "Startup database update check failed", e)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SplashScreen(
    navController: NavController,
    nextDestination: String
) {
    val context = LocalContext.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val appTitle = stringResource(R.string.brand_geotower)
    val logoResId by AppIconManager.currentIconRes
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val appLogoDrawingChoice by AppConfig.appLogoDrawingChoice
    val displayLogoResId = AppLogoDrawingResources.resolve(appLogoDrawingChoice, logoResId, isDark)

    LaunchedEffect(Unit) {
        if (logoResId == 0) AppIconManager.getLogoResId(context)

        // Temps d'affichage pour laisser le LoadingIndicator s'animer (raccourci en mode faible conso).
        delay(if (fr.geotower.utils.PowerProfile.richAnimations) 2200L else 600L)

        runCatching {
            navController.navigate(nextDestination) {
                popUpTo("splash") { inclusive = true }
            }
        }.onFailure {
            runCatching {
                navController.navigate(fr.geotower.utils.AppConfig.homeRoute(context)) {
                    popUpTo("splash") { inclusive = true }
                }
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DrawableImage(
                resId = displayLogoResId,
                contentDescription = stringResource(R.string.common_logo),
                modifier = Modifier.size(sizing.component(150.dp))
            )

            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

            Text(
                text = appTitle,
                style = sizing.textStyle(MaterialTheme.typography.headlineLarge),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = sizing.text(32.sp)
            )

            Spacer(modifier = Modifier.height(sizing.spacing(60.dp)))

            // Loading Indicator Expressive M3 en temps normal, cercle simple en mode faible conso.
            if (fr.geotower.utils.PowerProfile.richAnimations) {
                LoadingIndicator(
                    modifier = Modifier.size(sizing.component(48.dp)),
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(sizing.component(48.dp)),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(24.dp)))

            Text(
                text = stringResource(R.string.loading_app),
                style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun DrawableImage(
    resId: Int,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    AppLogoImage(
        resId = resId,
        modifier = modifier,
        contentDescription = contentDescription
    )
}
