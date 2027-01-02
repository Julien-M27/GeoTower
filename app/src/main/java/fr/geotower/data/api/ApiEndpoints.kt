package fr.geotower.data.api

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import fr.geotower.utils.AppLogger
import fr.geotower.utils.PreferenceStores
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URI

/**
 * Serveurs API GeoTower. Le miroir sert **le même code** (`docs/server/`) : mêmes routes
 * `/api/v2/...`, même manifeste signé par la même clé. C'est un second hébergement, pas une autre
 * API. Toute URL de l'app visant l'un ou l'autre est réécrite à la volée vers le serveur actif par
 * l'intercepteur de [RetrofitClient].
 */
enum class ApiServer(val host: String, val pathPrefix: String = "") {
    /** Serveur principal. */
    PRIMARY("api.geotower.fr"),

    /** Miroir de secours, utilisé quand le principal ne répond plus. */
    MIRROR("geotower.cajejuma.fr");

    val baseUrl: String get() = "https://$host$pathPrefix/"
}

/**
 * Une valeur et **le serveur qui l'a servie**. Indispensable pour les téléchargements vérifiés :
 * les deux serveurs peuvent servir des fichiers construits séparément, donc de SHA-256 différents.
 * Le manifeste lu sur un serveur n'engage que ce serveur — télécharger le fichier sur l'autre ferait
 * échouer le contrôle d'intégrité après 145 Mo.
 */
data class ServedFrom<T>(val value: T, val host: String)

/** Choix de l'utilisateur (page Diagnostic) : bascule automatique, ou serveur imposé. */
enum class ApiServerMode {
    /** Principal tant qu'il répond, miroir sinon, retour automatique au principal. */
    AUTO,

    /** Toujours `api.geotower.fr`, même injoignable (utile pour reproduire une panne). */
    FORCE_PRIMARY,

    /** Toujours `geotower.cajejuma.fr`. */
    FORCE_MIRROR
}

/**
 * Aiguillage principal / miroir : serveur actif, réglage utilisateur et date de dernière bascule.
 *
 * Les décisions réseau sont prises sur des champs `@Volatile` (l'intercepteur tourne sur un thread
 * d'E/S) ; les [State] Compose n'en sont qu'un reflet, publié sur le thread principal pour l'UI.
 * Volontairement sans dépendance à `AppConfig`, comme le reste de la couche réseau.
 */
object ApiEndpoints {
    private const val TAG = "GeoTowerApi"

    const val PREF_MODE = "api_server_mode"

    /**
     * En-tête interne : la requête vise **cet** hôte précis et ne doit être ni réécrite ni
     * rebasculée. Posé par la sonde [ServerReachability], retiré par l'intercepteur avant l'envoi.
     */
    const val PIN_HOST_HEADER = "X-GeoTower-Pin-Host"

    /** En mode AUTO, on retente le principal au bout de ce délai passé sur le miroir. */
    private const val PRIMARY_RETRY_INTERVAL_MS = 10 * 60 * 1000L

    @Volatile
    private var currentMode = ApiServerMode.AUTO

    /** Directive distante issue de `serverPolicy.mode` (null = laisser le réglage local). */
    @Volatile
    private var remoteOverrideMode: ApiServerMode? = null

    @Volatile
    private var autoServer = ApiServer.PRIMARY

    @Volatile
    private var mirrorSince = 0L

    private val modeState = mutableStateOf(ApiServerMode.AUTO)

    /** Réglage utilisateur courant. */
    val mode: State<ApiServerMode> get() = modeState

    private val remoteOverrideModeState = mutableStateOf<ApiServerMode?>(null)

    /** Serveur imposé à distance par l'interface admin, ou `null` si mode auto / non imposé. */
    val remoteOverride: State<ApiServerMode?> get() = remoteOverrideModeState

    private val activeServerState = mutableStateOf(ApiServer.PRIMARY)

    /** Serveur réellement utilisé par les requêtes (réglage + bascule automatique). */
    val activeServer: State<ApiServer> get() = activeServerState

    private val lastSwitchAtState = mutableStateOf(0L)

    /** Date (epoch ms) de la dernière bascule automatique, 0 si aucune depuis le lancement. */
    val lastSwitchAt: State<Long> get() = lastSwitchAtState

    /** À appeler tôt (Application.onCreate) : relit le réglage persisté. */
    fun init(context: Context) {
        val stored = context.applicationContext
            .getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .getString(PREF_MODE, null)
        currentMode = stored
            ?.let { name -> runCatching { ApiServerMode.valueOf(name) }.getOrNull() }
            ?: ApiServerMode.AUTO
        publishState()
    }

    fun setMode(context: Context, newMode: ApiServerMode) {
        currentMode = newMode
        context.applicationContext
            .getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_MODE, newMode.name)
            .apply()
        // Changer de réglage repart d'une ardoise propre : on ne traîne pas une bascule décidée
        // sous l'ancien mode.
        if (newMode != ApiServerMode.AUTO) {
            autoServer = ApiServer.PRIMARY
            mirrorSince = 0L
        }
        publishState()
    }

    /**
     * Applique (ou retire avec `null`) une directive serveur distante reçue dans `features.json`.
     * Ne modifie jamais la préférence locale de l'utilisateur afin de la retrouver dès que
     * l'admin repasse en mode automatique.
     */
    fun setRemoteOverride(newMode: ApiServerMode?) {
        val normalized = newMode?.takeIf { it != ApiServerMode.AUTO }
        if (remoteOverrideMode == normalized) return
        runCatching {
            AppLogger.i(TAG, "Remote API server override: ${remoteOverrideMode?.name ?: "none"} -> ${normalized?.name ?: "none"}")
        }
        remoteOverrideMode = normalized
        publishState()
    }

    /** Mode effectivement appliqué : la directive distante prime sur le réglage local. */
    fun effectiveMode(): ApiServerMode = remoteOverrideMode ?: currentMode

    /** Serveur à utiliser pour la prochaine requête. */
    fun active(): ApiServer = when (effectiveMode()) {
        ApiServerMode.FORCE_PRIMARY -> ApiServer.PRIMARY
        ApiServerMode.FORCE_MIRROR -> ApiServer.MIRROR
        ApiServerMode.AUTO -> autoServer
    }

    /** Vrai uniquement quand l'application est autorisée à arbitrer entre les deux serveurs. */
    fun isAutomaticMode(): Boolean = effectiveMode() == ApiServerMode.AUTO

    /** Hôte connu de l'API GeoTower (principal ou miroir) : sert aussi aux contrôles de sécurité. */
    fun isOfficialApiHost(host: String?): Boolean = serverForHost(host) != null

    fun serverForHost(host: String?): ApiServer? {
        val normalized = host?.trim().orEmpty()
        return ApiServer.entries.firstOrNull { normalized.equals(it.host, ignoreCase = true) }
    }

    /** Vérifie qu'une URL HTTPS officielle vise exactement [expectedPath] sur l'un des serveurs. */
    fun isOfficialApiUrl(url: String, expectedPath: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.userInfo != null) return false
        val server = serverForHost(uri.host) ?: return false
        return uri.path == "${server.pathPrefix}$expectedPath"
    }

    /**
     * Réécrit [url] vers [target] en adaptant l'hôte et le préfixe de chemin (`pathPrefix`).
     */
    fun retargetHttpUrl(url: HttpUrl, target: ApiServer): HttpUrl {
        val source = serverForHost(url.host)
        val hasTargetPrefix = target.pathPrefix.isEmpty() ||
            url.encodedPath == target.pathPrefix ||
            url.encodedPath.startsWith("${target.pathPrefix}/")
        if (url.host.equals(target.host, ignoreCase = true) && hasTargetPrefix) {
            return url
        }
        val strippedPath = if (source != null && source.pathPrefix.isNotEmpty() &&
            (url.encodedPath == source.pathPrefix || url.encodedPath.startsWith("${source.pathPrefix}/"))
        ) {
            url.encodedPath.removePrefix(source.pathPrefix).ifEmpty { "/" }
        } else {
            url.encodedPath
        }
        val newPath = if (target.pathPrefix.isEmpty()) {
            strippedPath
        } else {
            val normalized = if (strippedPath.startsWith("/")) strippedPath else "/$strippedPath"
            "${target.pathPrefix}$normalized"
        }
        return url.newBuilder()
            .host(target.host)
            .encodedPath(newPath)
            .build()
    }

    /**
     * Même URL, mais sur [host]. Utilisé pour épingler un téléchargement au serveur qui a servi son
     * manifeste (à poser avec [PIN_HOST_HEADER], qui interdit en plus tout rejeu sur l'autre serveur).
     */
    fun urlOnHost(url: String, host: String): String {
        val parsed = url.toHttpUrlOrNull() ?: return url
        val target = serverForHost(host)
        if (target != null) {
            return retargetHttpUrl(parsed, target).toString()
        }
        if (parsed.host.equals(host, ignoreCase = true)) return url
        return parsed.newBuilder().host(host).build().toString()
    }

    /** L'autre serveur, ou `null` si la bascule est interdite (mode forcé). */
    fun failoverTarget(server: ApiServer): ApiServer? {
        if (effectiveMode() != ApiServerMode.AUTO) return null
        return if (server == ApiServer.PRIMARY) ApiServer.MIRROR else ApiServer.PRIMARY
    }

    /** true si, après un moment passé sur le miroir, il est temps de retenter le principal. */
    fun shouldRetryPrimary(): Boolean {
        if (effectiveMode() != ApiServerMode.AUTO) return false
        if (autoServer != ApiServer.MIRROR) return false
        return System.currentTimeMillis() - mirrorSince >= PRIMARY_RETRY_INTERVAL_MS
    }

    /**
     * Bascule sur [server], qui vient de répondre. Sans effet en mode forcé, ou si c'est déjà le
     * serveur actif. Un échec ne bascule jamais tout seul : l'appelant doit d'abord constater que
     * l'autre serveur répond, sinon l'app tournerait entre deux serveurs morts.
     */
    fun switchTo(server: ApiServer) {
        if (effectiveMode() != ApiServerMode.AUTO || autoServer == server) return
        AppLogger.i(TAG, "API server switch: ${autoServer.host} -> ${server.host}")
        autoServer = server
        mirrorSince = if (server == ApiServer.MIRROR) System.currentTimeMillis() else 0L
        publishState(switchedAt = System.currentTimeMillis())
    }

    private fun publishState(switchedAt: Long? = null) {
        val resolvedMode = currentMode
        val resolvedRemote = remoteOverrideMode
        val resolvedServer = active()
        val publish = Runnable {
            modeState.value = resolvedMode
            remoteOverrideModeState.value = resolvedRemote
            activeServerState.value = resolvedServer
            switchedAt?.let { lastSwitchAtState.value = it }
        }
        val mainLooper = runCatching { Looper.getMainLooper() }.getOrNull()
        if (mainLooper == null || Looper.myLooper() == mainLooper) {
            publish.run()
        } else {
            Handler(mainLooper).post(publish)
        }
    }
}
