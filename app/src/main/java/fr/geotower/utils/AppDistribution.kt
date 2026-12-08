package fr.geotower.utils

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.ui.platform.UriHandler
import fr.geotower.data.api.AppUpdateState
import fr.geotower.data.config.RemoteFeatureFlags

/**
 * D'où vient l'installation courante de GeoTower.
 *
 * Google Play interdit à une application qu'il distribue de proposer son propre canal de mise à
 * jour (règle « Device and Network Abuse ») : pour ces installations, la vérification de version,
 * le bandeau du tiroir, la notification et le lien de téléchargement direct doivent disparaître —
 * c'est le Play Store qui met l'app à jour. Les installations chargées à la main (APK direct)
 * gardent le canal historique, sinon ces utilisateurs n'auraient plus aucun moyen d'être prévenus.
 *
 * Résolu une fois au démarrage du process ([GeoTowerApp]) : l'origine d'une installation ne change
 * pas à chaud, et [PackageManager.getInstallSourceInfo] est un appel binder qu'on ne veut pas sur
 * un chemin d'UI.
 */
object AppDistribution {

    const val PLAY_STORE_WEB_URL = "https://play.google.com/store/apps/details?id=fr.geotower"

    /** Installateurs considérés comme « c'est le Play Store qui gère les mises à jour ». */
    private val PLAY_INSTALLERS = setOf(
        "com.android.vending",
        // Ancien paquet utilisé par certains flux Play (partage d'app, images système anciennes).
        "com.google.android.feedback"
    )

    private var installed = false

    /**
     * Vrai si l'APK courant a été installé par le Play Store.
     *
     * Vaut `false` tant que [init] n'a pas tourné : le repli est le comportement historique
     * (canal de mise à jour actif), jamais l'inverse.
     */
    var isPlayInstall: Boolean = false
        private set

    /**
     * Nom du paquet qui a installé l'application (ex. `"com.android.vending"` pour le Play Store),
     * ou `null` si inconnu (ex. `adb install`).
     */
    var installerPackageName: String? = null
        private set

    fun init(context: Context) {
        if (installed) return
        installed = true
        val installer = resolveInstallerPackage(context.applicationContext)
        installerPackageName = installer
        isPlayInstall = installer in PLAY_INSTALLERS
    }

    /**
     * Ouvre la page de mise à jour adaptée à l'origine de l'installation :
     * - Play Store -> fiche Play Store
     * - APK manuel -> lien configuré dans la console admin (ou URL de la dernière release, sinon Play Store)
     */
    fun openUpdateLink(context: Context, uriHandler: UriHandler? = null) {
        if (isPlayInstall) {
            openPlayStore(context, uriHandler)
            return
        }
        val apkUrl = RemoteFeatureFlags.apkDownloadUrlOrNull()
            ?: AppUpdateState.newerRelease.value?.downloadUrl?.takeIf { it.startsWith("https://") }
        if (apkUrl != null) {
            if (!openExternalUrl(context, apkUrl, uriHandler)) {
                openPlayStore(context, uriHandler)
            }
        } else {
            openPlayStore(context, uriHandler)
        }
    }

    fun openPlayStore(context: Context, uriHandler: UriHandler? = null) {
        val packageName = context.packageName
        val marketUri = Uri.parse("market://details?id=$packageName")
        val intent = Intent(Intent.ACTION_VIEW, marketUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            openExternalUrl(context, PLAY_STORE_WEB_URL, uriHandler)
        }
    }

    private fun openExternalUrl(context: Context, url: String, uriHandler: UriHandler?): Boolean {
        return try {
            if (uriHandler != null) {
                uriHandler.openUri(url)
            } else {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            }
            true
        } catch (e: Exception) {
            AppLogger.w("GeoTower", "Failed to open update URL: $url", e)
            false
        }
    }

    private fun resolveInstallerPackage(context: Context): String? {
        val packageManager = context.packageManager
        val packageName = context.packageName
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                packageManager.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                packageManager.getInstallerPackageName(packageName)
            }
        }.getOrNull()
    }
}
