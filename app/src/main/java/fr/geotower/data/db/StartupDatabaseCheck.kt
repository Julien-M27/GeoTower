package fr.geotower.data.db

import android.content.Context
import fr.geotower.data.api.DatabaseDownloader
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG_STARTUP_DB = "GeoTowerDb"

/**
 * Vérification de l'état de la base locale et d'une éventuelle mise à jour distante en tâche de fond
 * au lancement de l'application.
 */
suspend fun runStartupDatabaseCheck(context: Context) = withContext(Dispatchers.IO) {
    try {
        val appContext = context.applicationContext
        val localStatus = GeoTowerDatabaseValidator.getInstalledDatabaseStatus(appContext)
        withContext(Dispatchers.Main) {
            AppConfig.localDatabaseState.value = localStatus.state
        }

        val currentVersion = if (localStatus.state != GeoTowerDatabaseValidator.LocalDatabaseState.MISSING) {
            GeoTowerDatabaseValidator.getInstalledDatabaseVersion(appContext)
        } else {
            null
        }

        val latestVersion =
            if (RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.DATABASE_UPDATE_CHECK)) {
                DatabaseDownloader.getLatestDatabaseVersion()
            } else {
                null
            }
        val updateAvailable = DatabaseVersionPolicy.isRemoteNewer(latestVersion, currentVersion)
        withContext(Dispatchers.Main) {
            AppConfig.isDbUpdateAvailable.value = updateAvailable
        }
    } catch (e: Exception) {
        AppLogger.w(TAG_STARTUP_DB, "Startup database update check failed", e)
    }
}
