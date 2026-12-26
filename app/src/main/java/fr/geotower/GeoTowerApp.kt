package fr.geotower

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import fr.geotower.data.AnfrRepository
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.api.RetrofitClient
import fr.geotower.data.db.AppDatabase
import fr.geotower.data.upload.SignalQuestUploadQueue
import fr.geotower.utils.PreferenceProfileManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import java.io.File

class GeoTowerApp : Application(), ImageLoaderFactory {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val repositoryDelegate = lazy {
        AnfrRepository(
            api = RetrofitClient.apiService,
            context = applicationContext
        )
    }
    val repository: AnfrRepository by repositoryDelegate

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.12)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "image_cache"))
                    .maxSizeBytes(50L * 1024L * 1024L)
                    .build()
            }
            .okHttpClient { RetrofitClient.currentClient }
            .respectCacheHeaders(false)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        // Journal disque en premier : c'est le seul moyen de voir ce qui se passe là où logcat n'est
        // pas branchable (Android Auto), et le piège à exceptions doit couvrir tout le démarrage.
        fr.geotower.utils.AppFileLog.init(this)
        fr.geotower.utils.AppFileLog.installCrashHandler()
        RetrofitClient.init(applicationContext)
        fr.geotower.data.netlog.NetworkLogStore.init(this)
        // Choix principal / miroir : doit précéder la première requête, sinon un appareil réglé sur
        // le miroir repartirait sur le serveur principal le temps du démarrage.
        fr.geotower.data.api.ApiEndpoints.init(applicationContext)

        // Configuration unique d'OSMDroid (évite la double initialisation dans MainActivity)
        val osmdroidConfig = Configuration.getInstance()
        val osmPrefs = getSharedPreferences(fr.geotower.utils.PreferenceStores.OSM_DROID, Context.MODE_PRIVATE)
        osmdroidConfig.load(applicationContext, osmPrefs)
        osmdroidConfig.userAgentValue = "$packageName (GeoTower App; Android)"
        val osmdroidBasePath = File(cacheDir, "osmdroid")
        osmdroidConfig.osmdroidBasePath = osmdroidBasePath
        osmdroidConfig.osmdroidTileCache = File(osmdroidBasePath, "tiles")
        // Plafond disque explicite (120 Mo max / 90 Mo après purge au lieu des 600 Mo par défaut)
        osmdroidConfig.tileFileSystemCacheMaxBytes = 120L * 1024L * 1024L
        osmdroidConfig.tileFileSystemCacheTrimBytes = 90L * 1024L * 1024L
        val cores = Runtime.getRuntime().availableProcessors()
        osmdroidConfig.tileDownloadThreads = cores.coerceIn(2, 4).toShort()
        osmdroidConfig.tileFileSystemThreads = (cores / 2).coerceIn(1, 2).toShort()
        osmdroidConfig.cacheMapTileCount = 120.toShort()
        osmdroidConfig.cacheMapTileOvershoot = 40.toShort()
        osmdroidConfig.expirationExtendedDuration = 30L * 24 * 3600 * 1000L
        osmdroidConfig.expirationOverrideDuration = 30L * 24 * 3600 * 1000L

        val hasGlEs3 = fr.geotower.utils.DeviceProfile.supportsOpenGlEs3(applicationContext)
        fr.geotower.utils.AppConfig.supports3DMap.value = hasGlEs3
        if (hasGlEs3) {
            try {
                org.maplibre.android.MapLibre.getInstance(applicationContext)
                org.maplibre.android.offline.OfflineManager.getInstance(applicationContext)
                    .setMaximumAmbientCacheSize(30L * 1024L * 1024L, null)
            } catch (e: Exception) {
                fr.geotower.utils.AppLogger.w("GeoTowerApp", "MapLibre init error", e)
            }
        }
        RemoteFeatureFlags.loadCached(applicationContext)
        // Origine de l'installation : doit précéder AppUpdateState, qui s'en sert pour ne jamais
        // afficher de bandeau « nouvelle version » sur une installation venue du Play Store.
        fr.geotower.utils.AppDistribution.init(applicationContext)
        // Dernière version connue de l'app : le bandeau du tiroir doit être juste dès l'ouverture.
        fr.geotower.data.api.AppUpdateState.loadCached(applicationContext)
        PreferenceProfileManager.install(applicationContext)
        fr.geotower.utils.SystemPower.init(applicationContext)
        // Niveau faible conso chargé tôt (avant tout service/worker) → PowerProfile fiable même sans UI lancée.
        val ecoPrefs = getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, MODE_PRIVATE)
        fr.geotower.utils.AppConfig.lowPowerLevel.intValue = ecoPrefs.getInt(fr.geotower.utils.AppConfig.PREF_LOW_POWER_LEVEL, 0)
        fr.geotower.utils.AppConfig.lowPowerFollowSystem.value = ecoPrefs.getBoolean(
            fr.geotower.utils.AppConfig.PREF_LOW_POWER_FOLLOW_SYSTEM,
            fr.geotower.utils.AppConfig.DEFAULT_LOW_POWER_FOLLOW_SYSTEM
        )
        // Mode « traitement local » chargé tôt (avant tout worker) + éligibilité de génération DB.
        // Les deux migrations doivent précéder la lecture, et dans cet ordre : le décalage de
        // l'échelle (4 → 5 crans) raisonne sur l'ancienne, l'absorption de l'interrupteur
        // « pannes en local » sur la nouvelle.
        fr.geotower.utils.AppConfig.migrateLocalModeLevelScale(applicationContext)
        fr.geotower.utils.AppConfig.migrateLegacyOutageSourcePref(applicationContext)
        fr.geotower.utils.AppConfig.localModeLevel.intValue =
            ecoPrefs.getInt(fr.geotower.utils.AppConfig.PREF_LOCAL_MODE_LEVEL, fr.geotower.utils.AppConfig.LOCAL_MODE_SERVER)
                .coerceIn(fr.geotower.utils.AppConfig.LOCAL_MODE_SERVER, fr.geotower.utils.AppConfig.LOCAL_MODE_MAX)
        fr.geotower.utils.AppConfig.outageSourceMode.value =
            fr.geotower.data.outages.OutageSourceMode.fromKey(
                ecoPrefs.getString(
                    fr.geotower.utils.AppConfig.PREF_OUTAGE_SOURCE_MODE,
                    fr.geotower.data.outages.OutageSourceMode.OPERATORS.key
                )
            )
        // Dernier cran (« autonomie maximale ») : bloque les endpoints communautaires/MAJ/live du client partagé.
        RetrofitClient.communityEndpointBlocker = { fr.geotower.utils.AppConfig.blockCommunityAndUpdates() }
        appScope.launch {
            RemoteFeatureFlags.refreshIfNeeded(applicationContext, force = true)
        }
        appScope.launch(Dispatchers.IO) {
            // Évaluation stockage/RAM et nettoyage des fichiers obsolètes hors thread UI
            fr.geotower.utils.AppConfig.localBuildEligible.value =
                fr.geotower.data.build.LocalBuildCapability.evaluate(applicationContext).eligible
            SignalQuestUploadQueue.cleanupStaleFiles(applicationContext)
            cleanupStaleTempExportDirs(applicationContext)
            fr.geotower.widget.AntennaMapWidgetRenderer.pruneTileDiskCache(applicationContext)
            // Pont BLE Garmin initialisé hors thread UI, avec fournisseur paresseux pour repository
            fr.geotower.services.garmin.GarminCompanionManager.init(this@GeoTowerApp) { repository }
            // Pré-ouvre la base hors thread UI : crée au besoin les index de perf
            // (cf. GeoTowerDatabaseIndexes) et accélère la première requête carte.
            runCatching { AppDatabase.getDatabase(applicationContext) }
        }
    }

    private fun cleanupStaleTempExportDirs(context: Context) {
        val maxAgeMs = 48L * 3600L * 1000L
        val cutoff = System.currentTimeMillis() - maxAgeMs
        val dirs = listOf(
            "images",
            "backup_exports",
            "trip_exports",
            "profile_exports",
            "profile_shares",
            "fh_export"
        )
        for (dirName in dirs) {
            runCatching {
                val dir = File(context.cacheDir, dirName)
                if (!dir.isDirectory) return@runCatching
                dir.listFiles()?.forEach { child ->
                    if (child.isFile && child.lastModified() < cutoff) {
                        child.delete()
                    }
                }
            }
        }
    }

    private fun trimAllMemoryCaches() {
        fr.geotower.utils.SharedMapTileCacheHolder.clear()
        fr.geotower.utils.MapUtils.clearMemoryCaches()
        fr.geotower.ui.screens.map.clearMapLibreMemoryCaches()
        fr.geotower.utils.SharedMapAntennaCacheHolder.clearMemory()
        fr.geotower.widget.AntennaMapWidgetRenderer.clearMemoryCache()
        fr.geotower.data.coverage.TerrainFieldCache.shared.clear()
        AnfrRepository.clearMemoryCaches()
        if (repositoryDelegate.isInitialized()) {
            repository.clearMacroClusterCache()
        }
        fr.geotower.data.CaIsedSiteDetailsRepository.clearMemoryCache()
        fr.geotower.data.api.CommuneReferenceApi.clearMemoryCache()
        fr.geotower.data.api.AdministrativeAreaReferenceApi.clearMemoryCache()
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_MODERATE) {
            trimAllMemoryCaches()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        trimAllMemoryCaches()
    }
}
