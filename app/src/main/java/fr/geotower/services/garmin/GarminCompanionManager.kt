package fr.geotower.services.garmin

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.garmin.android.connectiq.ConnectIQ
import com.garmin.android.connectiq.ConnectIQ.ConnectIQListener
import com.garmin.android.connectiq.ConnectIQ.IQApplicationEventListener
import com.garmin.android.connectiq.ConnectIQ.IQConnectType
import com.garmin.android.connectiq.ConnectIQ.IQDeviceEventListener
import com.garmin.android.connectiq.ConnectIQ.IQMessageStatus
import com.garmin.android.connectiq.ConnectIQ.IQSdkErrorStatus
import com.garmin.android.connectiq.ConnectIQ.IQSendMessageListener
import com.garmin.android.connectiq.IQApp
import com.garmin.android.connectiq.IQDevice
import com.garmin.monkeybrains.serialization.Serializer
import fr.geotower.data.AnfrRepository
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.PhysiqueEntity
import fr.geotower.data.models.TechniqueEntity
import fr.geotower.utils.AppFileLog
import fr.geotower.utils.AppLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class GarminConnectedWatch(
    val id: Long,
    val name: String,
    val status: IQDevice.IQDeviceStatus,
    val isActive: Boolean = false
)

/**
 * Gestionnaire compagnon Garmin Connect IQ pour GeoTower.
 *
 * Établit la liaison BLE avec l'application GeoTower sur la montre Garmin
 * (Forerunner 965, Forerunner 55, etc.) via le service Garmin Connect Mobile.
 *
 * Permet à la montre de recevoir les antennes relais à proximité directement
 * depuis la base de données locale (Room) du téléphone en BLE, sans nécessiter
 * de connexion Internet ni de serveur distant.
 *
 * Supporte la segmentation multi-trames (chunking) pour acheminer jusqu'à
 * 50 sites de manière fluide sans saturer le buffer radio BLE (8 Ko max).
 */
object GarminCompanionManager {

    const val GARMIN_APP_UUID = "4d29f8a3-9b1c-4f76-8f3e-72bc31920e40"

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _lastReceivedPayload = MutableStateFlow<String?>(null)
    val lastReceivedPayload: StateFlow<String?> = _lastReceivedPayload.asStateFlow()

    fun log(tag: String, msg: String, tr: Throwable? = null) {
        val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.FRANCE).format(Date())
        val line = if (tr != null) {
            "[$time] [$tag] ⚠️ $msg : ${tr.message ?: tr::class.java.simpleName}\n${tr.stackTraceToString()}"
        } else {
            "[$time] [$tag] $msg"
        }
        if (tr != null) {
            _lastError.value = "[$time] $msg : ${tr.message ?: tr::class.java.simpleName}"
            AppFileLog.e(tag, msg, tr)
        } else {
            AppFileLog.i(tag, msg)
        }
        _logs.update { current ->
            (current + line).takeLast(60)
        }
    }

    fun clearLogs() {
        _logs.value = emptyList()
        _lastError.value = null
    }

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        log("GarminBridge", "Exception non capturée dans coroutine Garmin", throwable)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + coroutineExceptionHandler)
    private var appContext: Context? = null
    private var connectIQ: ConnectIQ? = null
    private var repository: AnfrRepository? = null
    private val iqApp = IQApp(GARMIN_APP_UUID)

    private val _isSdkReady = MutableStateFlow(false)
    val isSdkReady: StateFlow<Boolean> = _isSdkReady.asStateFlow()

    private val _connectedWatches = MutableStateFlow<List<GarminConnectedWatch>>(emptyList())
    val connectedWatches: StateFlow<List<GarminConnectedWatch>> = _connectedWatches.asStateFlow()

    private val _activeWatch = MutableStateFlow<GarminConnectedWatch?>(null)
    val activeWatch: StateFlow<GarminConnectedWatch?> = _activeWatch.asStateFlow()

    private val _preferredWatchId = MutableStateFlow<Long?>(null)
    val preferredWatchId: StateFlow<Long?> = _preferredWatchId.asStateFlow()

    const val PREF_GARMIN_PREFERRED_WATCH_ID = "garmin_preferred_watch_id"

    private val _lastSyncTimestamp = MutableStateFlow(0L)
    val lastSyncTimestamp: StateFlow<Long> = _lastSyncTimestamp.asStateFlow()

    private val _lastStatusMessage = MutableStateFlow<String?>(null)
    val lastStatusMessage: StateFlow<String?> = _lastStatusMessage.asStateFlow()

    const val PREF_GARMIN_BACKGROUND_SERVICE = "garmin_background_service_enabled"
    const val PREF_GARMIN_BACKGROUND_DURATION = "garmin_background_duration_ms"
    const val PREF_GARMIN_SERVICE_START_TIME = "garmin_service_start_time"

    val DURATION_CHOICES = listOf(
        0L to "Illimité",
        1 * 3600 * 1000L to "1h",
        2 * 3600 * 1000L to "2h",
        4 * 3600 * 1000L to "4h",
        8 * 3600 * 1000L to "8h"
    )

    private val _isBackgroundServiceEnabled = MutableStateFlow(false)
    val isBackgroundServiceEnabled: StateFlow<Boolean> = _isBackgroundServiceEnabled.asStateFlow()

    private val _backgroundDurationMs = MutableStateFlow(0L)
    val backgroundDurationMs: StateFlow<Long> = _backgroundDurationMs.asStateFlow()

    private val _serviceStartTimeMs = MutableStateFlow(0L)
    val serviceStartTimeMs: StateFlow<Long> = _serviceStartTimeMs.asStateFlow()

    fun hasNearbyDevicesPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
    }

    fun reloadPreferences(context: Context) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences("geotower_prefs", Context.MODE_PRIVATE)
        val savedPreferredId = if (prefs.contains(PREF_GARMIN_PREFERRED_WATCH_ID)) {
            val pid = prefs.getLong(PREF_GARMIN_PREFERRED_WATCH_ID, -1L)
            if (pid != -1L) pid else null
        } else null
        _preferredWatchId.value = savedPreferredId

        val bgEnabled = prefs.getBoolean(PREF_GARMIN_BACKGROUND_SERVICE, false)
        val durationMs = prefs.getLong(PREF_GARMIN_BACKGROUND_DURATION, 0L)
        var startTime = prefs.getLong(PREF_GARMIN_SERVICE_START_TIME, 0L)
        if (bgEnabled && startTime <= 0L) {
            startTime = System.currentTimeMillis()
            prefs.edit().putLong(PREF_GARMIN_SERVICE_START_TIME, startTime).apply()
        }
        _backgroundDurationMs.value = durationMs
        _serviceStartTimeMs.value = startTime

        val permissionOk = hasNearbyDevicesPermission(appCtx)
        val expired = bgEnabled && durationMs > 0L && startTime > 0L && (System.currentTimeMillis() - startTime) >= durationMs
        val effectiveEnabled = bgEnabled && permissionOk && !expired
        val wasEnabled = _isBackgroundServiceEnabled.value
        _isBackgroundServiceEnabled.value = effectiveEnabled

        if (!effectiveEnabled) {
            if (bgEnabled) {
                _serviceStartTimeMs.value = 0L
                prefs.edit()
                    .putBoolean(PREF_GARMIN_BACKGROUND_SERVICE, false)
                    .putLong(PREF_GARMIN_SERVICE_START_TIME, 0L)
                    .apply()
            }
            if (wasEnabled) {
                GarminCompanionService.stop(appCtx)
            }
        } else if (!wasEnabled || connectIQ != null) {
            GarminCompanionService.start(appCtx)
        }
    }

    fun setBackgroundServiceEnabled(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        val effectiveEnabled = enabled && hasNearbyDevicesPermission(appCtx)
        if (enabled && !effectiveEnabled) {
            log("GarminBridge", "Activation liaison montre refusée : autorisation Appareils à proximité manquante")
        }
        _isBackgroundServiceEnabled.value = effectiveEnabled
        val now = if (effectiveEnabled) System.currentTimeMillis() else 0L
        _serviceStartTimeMs.value = now
        val prefs = appCtx.getSharedPreferences("geotower_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(PREF_GARMIN_BACKGROUND_SERVICE, effectiveEnabled)
            .putLong(PREF_GARMIN_SERVICE_START_TIME, now)
            .apply()
        log("GarminBridge", "Liaison montre écran éteint configurée : $effectiveEnabled (start: $now)")
        if (effectiveEnabled) {
            GarminCompanionService.start(appCtx)
        } else {
            GarminCompanionService.stop(appCtx)
        }
    }

    fun setBackgroundDuration(context: Context, durationMs: Long) {
        val appCtx = context.applicationContext
        _backgroundDurationMs.value = durationMs
        val prefs = appCtx.getSharedPreferences("geotower_prefs", Context.MODE_PRIVATE)
        val editor = prefs.edit().putLong(PREF_GARMIN_BACKGROUND_DURATION, durationMs)
        if (_isBackgroundServiceEnabled.value) {
            val now = System.currentTimeMillis()
            _serviceStartTimeMs.value = now
            editor.putLong(PREF_GARMIN_SERVICE_START_TIME, now)
            editor.apply()
            log("GarminBridge", "Durée liaison montre mise à jour : $durationMs ms (nouveau départ: $now)")
            GarminCompanionService.start(appCtx)
        } else {
            editor.apply()
            log("GarminBridge", "Durée liaison montre configurée : $durationMs ms")
        }
    }

    private val deviceEventListener: IQDeviceEventListener = IQDeviceEventListener { device, newStatus ->
        runCatching {
            val name = device?.friendlyName ?: "Inconnue"
            log("GarminBridge", "Montre $name statut: $newStatus")
            if (device != null && newStatus == IQDevice.IQDeviceStatus.CONNECTED) {
                connectIQ?.let { ciq ->
                    try {
                        ciq.registerForEvents(device, deviceEventListener, iqApp, appEventListener)
                    } catch (e: Exception) {
                        log("GarminBridge", "Erreur auto-reconnect $name", e)
                    }
                }
            }
            refreshConnectedDevices()
        }.onFailure { e ->
            log("GarminBridge", "Erreur deviceEventListener", e)
        }
    }

    private val appEventListener: IQApplicationEventListener = IQApplicationEventListener { device, app, messageData, status ->
        runCatching {
            val name = device?.friendlyName ?: "Inconnue"
            if (status == IQMessageStatus.SUCCESS && messageData != null && device != null && app != null) {
                log("GarminBridge", "Message reçu de la montre $name : ${messageData.size} élément(s)")
                for (item in messageData) {
                    if (item is Map<*, *>) {
                        handleWatchMessage(device, app, item)
                    } else {
                        log("GarminBridge", "Élément message inattendu (non Map): ${item?.javaClass?.simpleName}")
                    }
                }
            } else {
                log("GarminBridge", "Statut réception message montre $name: $status")
            }
        }.onFailure { e ->
            log("GarminBridge", "Erreur appEventListener", e)
        }
    }

    fun isGarminConnectInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo("com.garmin.android.apps.connectmobile", 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun init(context: Context, anfrRepo: AnfrRepository) {
        init(context) { anfrRepo }
    }

    fun init(context: Context, anfrRepoProvider: () -> AnfrRepository) {
        val appCtx = context.applicationContext
        appContext = appCtx
        if (!isGarminConnectInstalled(appCtx)) {
            _isSdkReady.value = false
            _lastStatusMessage.value = appCtx.getString(fr.geotower.R.string.garmin_status_gcm_not_installed)
            log("GarminBridge", "Garmin Connect Mobile non détecté sur le téléphone")
            return
        }
        if (connectIQ != null) return
        repository = anfrRepoProvider()

        val prefs = appCtx.getSharedPreferences("geotower_prefs", Context.MODE_PRIVATE)
        val savedPreferredId = if (prefs.contains(PREF_GARMIN_PREFERRED_WATCH_ID)) {
            val pid = prefs.getLong(PREF_GARMIN_PREFERRED_WATCH_ID, -1L)
            if (pid != -1L) pid else null
        } else null
        _preferredWatchId.value = savedPreferredId
        val bgEnabled = prefs.getBoolean(PREF_GARMIN_BACKGROUND_SERVICE, false)
        val durationMs = prefs.getLong(PREF_GARMIN_BACKGROUND_DURATION, 0L)
        var startTime = prefs.getLong(PREF_GARMIN_SERVICE_START_TIME, 0L)
        if (bgEnabled && startTime <= 0L) {
            startTime = System.currentTimeMillis()
            prefs.edit().putLong(PREF_GARMIN_SERVICE_START_TIME, startTime).apply()
        }
        _backgroundDurationMs.value = durationMs
        _serviceStartTimeMs.value = startTime

        if (bgEnabled && !hasNearbyDevicesPermission(appCtx)) {
            _isBackgroundServiceEnabled.value = false
            _serviceStartTimeMs.value = 0L
            prefs.edit().putBoolean(PREF_GARMIN_BACKGROUND_SERVICE, false).putLong(PREF_GARMIN_SERVICE_START_TIME, 0L).apply()
            log("GarminBridge", "Liaison montre désactivée : autorisation Appareils à proximité manquante")
        } else if (bgEnabled && durationMs > 0L && startTime > 0L && (System.currentTimeMillis() - startTime) >= durationMs) {
            _isBackgroundServiceEnabled.value = false
            _serviceStartTimeMs.value = 0L
            prefs.edit().putBoolean(PREF_GARMIN_BACKGROUND_SERVICE, false).putLong(PREF_GARMIN_SERVICE_START_TIME, 0L).apply()
            log("GarminBridge", "Durée liaison expirée pendant l'arrêt de l'application")
        } else {
            _isBackgroundServiceEnabled.value = bgEnabled
            if (bgEnabled) {
                GarminCompanionService.start(appCtx)
            }
        }

        log("GarminBridge", "Initialisation du SDK Connect IQ...")

        try {
            val ciq = ConnectIQ.getInstance(appCtx, IQConnectType.WIRELESS)
            connectIQ = ciq
            ciq.initialize(appCtx, false, object : ConnectIQListener {
                override fun onSdkReady() {
                    _isSdkReady.value = true
                    _lastStatusMessage.value = appCtx.getString(fr.geotower.R.string.garmin_status_ready_gcm)
                    log("GarminBridge", "SDK Connect IQ prêt et opérationnel")

                    registerWithConnectedDevices()
                }

                override fun onInitializeError(errStatus: IQSdkErrorStatus) {
                    _isSdkReady.value = false
                    _lastStatusMessage.value = "Error: $errStatus"
                    log("GarminBridge", "Erreur initialisation SDK: $errStatus")
                }

                override fun onSdkShutDown() {
                    _isSdkReady.value = false
                    _lastStatusMessage.value = appCtx.getString(fr.geotower.R.string.garmin_status_sdk_stopped)
                    _connectedWatches.value = emptyList()
                    _activeWatch.value = null
                    log("GarminBridge", "SDK Connect IQ arrêté")
                }
            })

            // Récepteur direct BroadcastReceiver pour garantir la réception même si le SDK filtre
            try {
                val filter = IntentFilter("com.garmin.android.connectiq.INCOMING_MESSAGE")
                ContextCompat.registerReceiver(appCtx, rawBroadcastReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
                log("GarminBridge", "Récepteur broadcast direct enregistré")
            } catch (e: Exception) {
                log("GarminBridge", "Erreur enregistrement récepteur direct", e)
            }
        } catch (e: Exception) {
            _lastStatusMessage.value = "Exception: ${e.message}"
            log("GarminBridge", "Impossible d'initialiser ConnectIQ", e)
        }
    }

    private val rawBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val action = intent.action ?: return
            if (action == "com.garmin.android.connectiq.INCOMING_MESSAGE") {
                try {
                    val dev = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra("com.garmin.android.connectiq.EXTRA_REMOTE_DEVICE", IQDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra("com.garmin.android.connectiq.EXTRA_REMOTE_DEVICE")
                    }
                    val app = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra("com.garmin.android.connectiq.EXTRA_REMOTE_APPLICATION", IQApp::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra("com.garmin.android.connectiq.EXTRA_REMOTE_APPLICATION")
                    }
                    val payloadBytes = intent.getByteArrayExtra("com.garmin.android.connectiq.EXTRA_PAYLOAD")
                    if (dev != null && app != null && payloadBytes != null && payloadBytes.size <= 64 * 1024) {
                        val expectedUuid = GARMIN_APP_UUID.replace("-", "")
                        val actualUuid = app.applicationId?.replace("-", "")
                        if (!expectedUuid.equals(actualUuid, ignoreCase = true)) {
                            return
                        }
                        val ciq = connectIQ ?: return
                        val knownIds = buildSet {
                            runCatching { ciq.connectedDevices }.getOrNull()?.forEach { add(it.deviceIdentifier) }
                            runCatching { ciq.knownDevices }.getOrNull()?.forEach { add(it.deviceIdentifier) }
                        }
                        if (dev.deviceIdentifier !in knownIds) {
                            return
                        }
                        updateActiveWatchFromDevice(dev)
                        val deserialized = Serializer.deserialize(payloadBytes)
                        log("GarminBridge", "Broadcast direct reçu: ${deserialized.size} élément(s)")
                        for (item in deserialized) {
                            if (item is Map<*, *>) {
                                handleWatchMessage(dev, app, item)
                            }
                        }
                    }
                } catch (e: Throwable) {
                    log("GarminBridge", "Erreur traitement broadcast direct", e)
                }
            }
        }
    }

    private fun registerWithConnectedDevices() {
        val ciq = connectIQ ?: return
        try {
            val connected = runCatching { ciq.connectedDevices }.getOrNull() ?: emptyList()
            val known = runCatching { ciq.knownDevices }.getOrNull() ?: emptyList()
            val allDevices = (connected + known).distinctBy { it.deviceIdentifier }
            log("GarminBridge", "Montres détectées (${connected.size} connectée(s), ${known.size} connue(s))")

            for (dev in allDevices) {
                try {
                    ciq.registerForDeviceEvents(dev, deviceEventListener)
                    ciq.registerForAppEvents(dev, iqApp, appEventListener)
                    log("GarminBridge", "Enregistré pour événements sur: ${dev.friendlyName} (id=${dev.deviceIdentifier})")
                } catch (e: Exception) {
                    log("GarminBridge", "Impossible d'enregistrer ${dev.friendlyName}", e)
                }
            }

            refreshConnectedDevices()
        } catch (e: Exception) {
            log("GarminBridge", "Erreur lors de l'enregistrement des montres", e)
        }
    }

    private fun updateActiveWatchFromDevice(device: IQDevice) {
        val current = _activeWatch.value
        val isDifferent = current?.id != device.deviceIdentifier || current.status != IQDevice.IQDeviceStatus.CONNECTED
        if (isDifferent) {
            log("GarminBridge", "Montre active détectée en direct : ${device.friendlyName} (id=${device.deviceIdentifier})")
            val activeItem = GarminConnectedWatch(
                id = device.deviceIdentifier,
                name = device.friendlyName ?: "Montre Garmin",
                status = IQDevice.IQDeviceStatus.CONNECTED,
                isActive = true
            )
            _activeWatch.value = activeItem
            _connectedWatches.update { list ->
                if (list.any { it.id == device.deviceIdentifier }) {
                    list.map { w ->
                        if (w.id == device.deviceIdentifier) w.copy(status = IQDevice.IQDeviceStatus.CONNECTED, isActive = true)
                        else w.copy(isActive = false)
                    }
                } else {
                    listOf(activeItem) + list.map { it.copy(isActive = false) }
                }
            }
        }
    }

    fun selectActiveWatch(context: Context, deviceId: Long?) {
        val appCtx = context.applicationContext
        _preferredWatchId.value = deviceId
        val prefs = appCtx.getSharedPreferences("geotower_prefs", Context.MODE_PRIVATE)
        if (deviceId != null) {
            prefs.edit().putLong(PREF_GARMIN_PREFERRED_WATCH_ID, deviceId).apply()
            log("GarminBridge", "Montre active préférée sélectionnée (id=$deviceId)")
        } else {
            prefs.edit().remove(PREF_GARMIN_PREFERRED_WATCH_ID).apply()
            log("GarminBridge", "Sélection automatique de la montre active activée")
        }
        refreshConnectedDevices()
    }

    fun getActiveDevice(): IQDevice? {
        val ciq = connectIQ ?: return null
        val active = _activeWatch.value ?: return null
        val connected = runCatching { ciq.connectedDevices }.getOrNull() ?: emptyList()
        val known = runCatching { ciq.knownDevices }.getOrNull() ?: emptyList()
        return (connected + known).firstOrNull { it.deviceIdentifier == active.id }
    }

    fun refreshConnectedDevices() {
        val ciq = connectIQ ?: return
        if (!_isSdkReady.value) return
        try {
            val connected = runCatching { ciq.connectedDevices }.getOrNull() ?: emptyList()
            val known = runCatching { ciq.knownDevices }.getOrNull() ?: emptyList()
            val allDevices = (connected + known).distinctBy { it.deviceIdentifier }

            val preferredId = _preferredWatchId.value

            val watchesWithStatus = allDevices.map { dev ->
                val isDirectlyConnected = connected.any { it.deviceIdentifier == dev.deviceIdentifier }
                val status = if (isDirectlyConnected) {
                    IQDevice.IQDeviceStatus.CONNECTED
                } else {
                    val queried = runCatching { ciq.getDeviceStatus(dev) }.getOrNull()
                    queried ?: dev.status ?: IQDevice.IQDeviceStatus.NOT_CONNECTED
                }
                dev to status
            }

            val connectedList = watchesWithStatus.filter { it.second == IQDevice.IQDeviceStatus.CONNECTED }

            val activePair = when {
                preferredId != null && connectedList.any { it.first.deviceIdentifier == preferredId } -> {
                    connectedList.first { it.first.deviceIdentifier == preferredId }
                }
                connectedList.isNotEmpty() -> {
                    connectedList.first()
                }
                preferredId != null && watchesWithStatus.any { it.first.deviceIdentifier == preferredId } -> {
                    watchesWithStatus.first { it.first.deviceIdentifier == preferredId }
                }
                watchesWithStatus.isNotEmpty() -> {
                    watchesWithStatus.first()
                }
                else -> null
            }

            val list = watchesWithStatus.map { (dev, status) ->
                val isActive = (dev.deviceIdentifier == activePair?.first?.deviceIdentifier)
                GarminConnectedWatch(
                    id = dev.deviceIdentifier,
                    name = dev.friendlyName ?: "Montre Garmin",
                    status = status,
                    isActive = isActive
                )
            }

            _connectedWatches.value = list
            _activeWatch.value = list.firstOrNull { it.isActive }
        } catch (e: Exception) {
            log("GarminBridge", "Erreur rafraîchissement des montres", e)
        }
    }

    fun pingConnectedWatches() {
        val ciq = connectIQ
        if (ciq == null) {
            log("GarminBridge", "Ping impossible : ConnectIQ non initialisé")
            return
        }
        val target = getActiveDevice() ?: run {
            val connected = runCatching { ciq.connectedDevices }.getOrNull() ?: emptyList()
            val known = runCatching { ciq.knownDevices }.getOrNull() ?: emptyList()
            connected.firstOrNull() ?: known.firstOrNull()
        }

        if (target != null) {
            log("GarminBridge", "Ping vers la montre active ${target.friendlyName} (id=${target.deviceIdentifier})...")
            sendToWatch(target, iqApp, mapOf("cmd" to "ping", "time" to System.currentTimeMillis()))
        } else {
            log("GarminBridge", "Aucune montre Garmin détectée par ConnectIQ.")
        }
    }

    private var lastHandledPayload: String? = null
    private var lastHandledTimestamp: Long = 0L

    private fun handleWatchMessage(device: IQDevice, app: IQApp, data: Map<*, *>) {
        updateActiveWatchFromDevice(device)
        val payloadKey = "${device.deviceIdentifier}_$data"
        val now = System.currentTimeMillis()
        if (payloadKey == lastHandledPayload && now - lastHandledTimestamp < 1500L) {
            return
        }
        lastHandledPayload = payloadKey
        lastHandledTimestamp = now

        runCatching {
            val cmd = data["cmd"]?.toString() ?: ""
            _lastReceivedPayload.value = "Cmd '$cmd' de ${device.friendlyName} ($data)"
            log("GarminBridge", "Commande reçue: '$cmd' de ${device.friendlyName}")

            when (cmd) {
                "ping" -> {
                    log("GarminBridge", "Réponse 'pong' immédiate envoyée")
                    sendToWatch(device, app, mapOf("cmd" to "pong", "time" to System.currentTimeMillis()))
                }
                "nearby" -> {
                    val lat = (data["lat"] as? Number)?.toDouble()
                        ?: data["lat"]?.toString()?.toDoubleOrNull()
                    val lon = (data["lon"] as? Number)?.toDouble()
                        ?: data["lon"]?.toString()?.toDoubleOrNull()
                    val radiusKm = ((data["radius_km"] as? Number)?.toDouble()
                        ?: data["radius_km"]?.toString()?.toDoubleOrNull()
                        ?: 10.0).coerceIn(0.1, 50.0)
                    val limit = ((data["limit"] as? Number)?.toInt()
                        ?: data["limit"]?.toString()?.toIntOrNull()
                        ?: 10).coerceIn(1, 50)

                    if (lat == null || lon == null || !lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                        log("GarminBridge", "Coordonnées invalides reçues de la montre")
                        return
                    }

                    log("GarminBridge", "Requête 'nearby' : rayon=${radiusKm}km, max=$limit sites")
                    val powerManager = appContext?.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
                    val wakeLock = powerManager?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "geotower:garmin_bridge")
                    wakeLock?.acquire(15_000L)

                    scope.launch {
                        try {
                            processNearbyRequest(device, app, lat, lon, radiusKm, limit)
                        } catch (t: Throwable) {
                            log("GarminBridge", "Erreur critique dans processNearbyRequest", t)
                        } finally {
                            if (wakeLock?.isHeld == true) {
                                runCatching { wakeLock.release() }
                            }
                        }
                    }
                }
                else -> {
                    log("GarminBridge", "Commande non reconnue: '$cmd'")
                }
            }
        }.onFailure { e ->
            log("GarminBridge", "Erreur dans handleWatchMessage", e)
        }
    }

    private suspend fun processNearbyRequest(
        device: IQDevice,
        app: IQApp,
        lat: Double,
        lon: Double,
        radiusKm: Double,
        limit: Int
    ) {
        val repo = repository
        if (repo == null) {
            log("GarminBridge", "Erreur: AnfrRepository non injecté !")
            return
        }
        try {
            val effectiveLimit = limit.coerceIn(1, 50)
            val candidateCount = (effectiveLimit * 6).coerceIn(25, 300)
            log("GarminBridge", "Recherche des $candidateCount candidats les plus proches dans Room...")
            val rawAntennas = repo.getNearest(lat, lon, candidateCount)
            val antennas = appContext?.let { ctx ->
                fr.geotower.data.hidden.HiddenSitesStore.filter(ctx, rawAntennas)
            } ?: rawAntennas
            log("GarminBridge", "${antennas.size} antenne(s) brute(s) trouvée(s)")

            if (antennas.isEmpty()) {
                log("GarminBridge", "Aucune antenne trouvée dans le périmètre. Envoi liste vide.")
                sendToWatchAsync(
                    device,
                    app,
                    mapOf("sites" to emptyList<Map<String, Any>>(), "chunk" to 0, "total_chunks" to 1)
                )
                return
            }

            val anfrIds = antennas.map { it.idAnfr }.distinct()
            val techniqueById = runCatching { repo.getTechniqueSummariesByIds(anfrIds) }.getOrDefault(emptyMap())
            val physiqueById = runCatching { repo.getPhysiqueSummariesByIds(anfrIds) }.getOrDefault(emptyMap())
            val communeByCode = resolveCommuneNames(
                lat,
                lon,
                antennas.mapNotNull { it.codeInsee?.trim() }.filter { it.isNotEmpty() }.distinct()
            )
            val hsAnfrIds = runCatching {
                repo.getSitesHs()
                    .map { it.idAnfr.trim().trimStart('0') }
                    .filter { it.isNotEmpty() }
                    .toSet()
            }.getOrDefault(emptySet())

            // Regroupement par site physique réel (coordonnées arrondies à ~11 mètres)
            val groups = antennas.groupBy {
                String.format(Locale.US, "%.4f_%.4f", it.latitude, it.longitude)
            }
            log("GarminBridge", "${groups.size} site(s) physique(s) distinct(s) identifié(s)")

            val maxRadiusMeters = (radiusKm * 1000.0).roundToInt()
            val sitesList = mutableListOf<Map<String, Any>>()

            for ((_, group) in groups) {
                val main = group.first()
                val distMeters = calculateDistanceMeters(lat, lon, main.latitude, main.longitude)
                if (distMeters > maxRadiusMeters) continue

                val bearingDeg = calculateBearingDegrees(lat, lon, main.latitude, main.longitude)
                val physiques = group.flatMap { physiqueById[it.idAnfr].orEmpty() }
                val techniques = group.mapNotNull { techniqueById[it.idAnfr] }

                val supCode = getGarminSupportCode(physiques)
                val supName = physiques.firstOrNull { !it.natureSupport.isNullOrBlank() }?.natureSupport?.trim()
                    ?: "Pylône autostable"
                val height = physiques.mapNotNull { it.hauteur }.filter { it > 0.0 }.maxOrNull()?.roundToInt() ?: 0

                val fullAddress = techniques.firstOrNull { !it.adresse.isNullOrBlank() }?.adresse?.trim() ?: ""
                val isCanadaSite = main.idAnfr.startsWith("CA-", ignoreCase = true)
                val rawCode = main.codeInsee?.trim().orEmpty()
                val locationName = if (isCanadaSite) {
                    rawCode
                } else {
                    communeByCode[rawCode] ?: ""
                }
                val hasOutage = group.any { it.idAnfr.trim().trimStart('0') in hsAnfrIds }

                val ops = buildGarminOperators(group, techniques, physiques)
                if (ops.isEmpty()) continue

                val siteMap = HashMap<String, Any>()
                siteMap["id"] = main.idAnfr.toIntOrNull() ?: main.idAnfr.hashCode()
                siteMap["d"] = distMeters
                siteMap["az"] = bearingDeg
                siteMap["lat"] = main.latitude
                siteMap["lon"] = main.longitude
                siteMap["sup"] = supCode
                siteMap["support_name"] = supName.take(35)
                siteMap["h"] = height
                siteMap["loc"] = locationName.take(30)
                siteMap["addr"] = (if (fullAddress.isNotBlank()) fullAddress else locationName).take(45)
                siteMap["hs"] = hasOutage
                siteMap["ops"] = ops

                sitesList.add(siteMap)
            }

            // Trier par distance et limiter au nombre demandé (jusqu'à 50)
            sitesList.sortBy { (it["d"] as? Int) ?: 0 }
            val finalSites = sitesList.take(effectiveLimit)
            log("GarminBridge", "${finalSites.size} site(s) sélectionné(s) (limite=$effectiveLimit)")

            if (finalSites.isEmpty()) {
                log("GarminBridge", "Aucun site dans le rayon de ${radiusKm}km. Envoi liste vide.")
                sendToWatchAsync(
                    device,
                    app,
                    mapOf("sites" to emptyList<Map<String, Any>>(), "chunk" to 0, "total_chunks" to 1)
                )
                return
            }

            // Découpage en trames BLE sécurisées de 15 sites max (~5 Ko par trame)
            val chunkSize = 15
            val chunks = finalSites.chunked(chunkSize)
            log("GarminBridge", "Envoi BLE progressif de ${finalSites.size} site(s) en ${chunks.size} trame(s)")

            for ((index, chunk) in chunks.withIndex()) {
                val chunkPayload = mapOf(
                    "sites" to chunk,
                    "chunk" to index,
                    "total_chunks" to chunks.size
                )
                log("GarminBridge", "Envoi trame ${index + 1}/${chunks.size} (${chunk.size} sites)...")
                val success = sendToWatchAsync(device, app, chunkPayload)
                log("GarminBridge", "Trame ${index + 1}/${chunks.size} -> ${if (success) "Reçue par la montre (SUCCESS)" else "ÉCHEC / Timeout"}")
                if (!success) {
                    log("GarminBridge", "Arrêt envoi trames : échec de transmission à la trame ${index + 1}")
                    break
                }
                if (index < chunks.size - 1) {
                    delay(120L)
                }
            }

            _lastSyncTimestamp.value = System.currentTimeMillis()
        } catch (e: Exception) {
            log("GarminBridge", "Erreur lors du traitement nearby pour la montre", e)
            runCatching {
                sendToWatchAsync(
                    device,
                    app,
                    mapOf(
                        "sites" to emptyList<Map<String, Any>>(),
                        "chunk" to 0,
                        "total_chunks" to 1,
                        "error" to (e.message ?: "Erreur interne téléphone")
                    )
                )
            }
        }
    }

    private fun resolveCommuneNames(
        lat: Double,
        lon: Double,
        codes: List<String>
    ): Map<String, String> {
        val ctx = appContext ?: return emptyMap()
        if (codes.isEmpty()) return emptyMap()
        val country = fr.geotower.data.db.DatabaseCountry.forCoordinates(lat, lon)
        if (country == fr.geotower.data.db.DatabaseCountry.CA) return emptyMap()
        return runCatching {
            val db = fr.geotower.data.db.AppDatabase.getDatabase(ctx, country).openHelper.readableDatabase
            val map = HashMap<String, String>()
            codes.chunked(200).forEach { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                db.query(
                    "SELECT code_insee, nom FROM ref_commune WHERE code_insee IN ($placeholders)",
                    chunk.toTypedArray()
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val code = cursor.getString(0)?.trim()
                        val nom = cursor.getString(1)?.trim()
                        if (!code.isNullOrEmpty() && !nom.isNullOrEmpty()) {
                            map[code] = nom
                        }
                    }
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun buildGarminOperators(
        antennas: List<LocalisationEntity>,
        techniques: List<TechniqueEntity>,
        physiques: List<PhysiqueEntity>
    ): List<Map<String, Any>> {
        val byOperator = antennas.groupBy { it.operateur?.uppercase()?.trim() ?: "" }
        val result = mutableListOf<Map<String, Any>>()

        for ((rawOp, opAntennas) in byOperator) {
            val opKey = fr.geotower.utils.OperatorColors.keyFor(rawOp)
            val opId = when (opKey) {
                fr.geotower.utils.OperatorColors.ORANGE_KEY -> 1
                fr.geotower.utils.OperatorColors.SFR_KEY -> 2
                fr.geotower.utils.OperatorColors.BOUYGUES_KEY -> 3
                fr.geotower.utils.OperatorColors.FREE_KEY -> 4
                fr.geotower.utils.OperatorColors.DIGICEL_KEY -> 5
                fr.geotower.utils.OperatorColors.FREE_CARAIBE_KEY -> 6
                fr.geotower.utils.OperatorColors.OUTREMER_TELECOM_KEY -> 7
                fr.geotower.utils.OperatorColors.UTS_CARAIBE_KEY -> 8
                fr.geotower.utils.OperatorColors.DAUPHIN_TELECOM_KEY -> 9
                fr.geotower.utils.OperatorColors.SRR_KEY -> 10
                fr.geotower.utils.OperatorColors.TELCO_OI_KEY -> 11
                fr.geotower.utils.OperatorColors.ZEOP_KEY -> 12
                fr.geotower.utils.OperatorColors.MAORE_MOBILE_KEY -> 13
                fr.geotower.utils.OperatorColors.SPM_TELECOM_KEY -> 14
                fr.geotower.utils.OperatorColors.GLOBALTEL_KEY -> 15
                fr.geotower.utils.OperatorColors.OPT_NC_KEY -> 16
                fr.geotower.utils.OperatorColors.ONATI_KEY -> 17
                fr.geotower.utils.OperatorColors.PMT_VODAFONE_KEY -> 18
                fr.geotower.utils.OperatorColors.VITI_KEY -> 19
                fr.geotower.utils.OperatorColors.SPT_KEY -> 20
                fr.geotower.utils.OperatorColors.ROGERS_KEY -> 21
                fr.geotower.utils.OperatorColors.BELL_KEY -> 22
                fr.geotower.utils.OperatorColors.TELUS_KEY -> 23
                fr.geotower.utils.OperatorColors.VIDEOTRON_KEY -> 24
                fr.geotower.utils.OperatorColors.FREEDOM_MOBILE_KEY -> 25
                fr.geotower.utils.OperatorColors.SASKTEL_KEY -> 26
                fr.geotower.utils.OperatorColors.XPLORE_KEY -> 27
                fr.geotower.utils.OperatorColors.EASTLINK_KEY -> 28
                fr.geotower.utils.OperatorColors.TBAYTEL_KEY -> 29
                fr.geotower.utils.OperatorColors.SSI_MICRO_KEY -> 30
                fr.geotower.utils.OperatorColors.ECOTEL_KEY -> 31
                fr.geotower.utils.OperatorColors.COGECO_KEY -> 32
                fr.geotower.utils.OperatorColors.SOGETEL_KEY -> 33
                fr.geotower.utils.OperatorColors.ICE_WIRELESS_KEY -> 34
                else -> when {
                    rawOp.contains("ROGERS") -> 21
                    rawOp.contains("BELL") -> 22
                    rawOp.contains("TELUS") -> 23
                    rawOp.contains("VIDEOTRON") || rawOp.contains("VIDÉOTRON") -> 24
                    rawOp.contains("FREEDOM") -> 25
                    rawOp.contains("SASKTEL") -> 26
                    rawOp.contains("XPLORE") -> 27
                    rawOp.contains("EASTLINK") -> 28
                    rawOp.contains("TBAYTEL") -> 29
                    rawOp.contains("SSI") -> 30
                    rawOp.contains("ECOTEL") -> 31
                    rawOp.contains("COGECO") -> 32
                    rawOp.contains("SOGETEL") -> 33
                    rawOp.contains("ICE") -> 34
                    rawOp.contains("FREE CARAIB") || rawOp.contains("FREE CARAÏB") -> 6
                    rawOp.contains("ORANGE") -> 1
                    rawOp.contains("SFR") -> 2
                    rawOp.contains("BOUYGUES") || rawOp.contains("BYTEL") -> 3
                    rawOp.contains("FREE") -> 4
                    rawOp.contains("DIGICEL") -> 5
                    rawOp.contains("OUTREMER") || rawOp.contains("OMT") -> 7
                    rawOp.contains("UTS") -> 8
                    rawOp.contains("DAUPHIN") -> 9
                    rawOp.contains("SRR") -> 10
                    rawOp.contains("TELCO") || rawOp.contains("ONLY") -> 11
                    rawOp.contains("ZEOP") -> 12
                    rawOp.contains("MAORE") || rawOp.contains("MAORÉ") -> 13
                    rawOp.contains("SPM") -> 14
                    rawOp.contains("GLOBALTEL") -> 15
                    rawOp.contains("OPT") || rawOp.contains("CALEDONIE") || rawOp.contains("CALÉDONIE") -> 16
                    rawOp.contains("ONATI") || rawOp.contains("VINI") -> 17
                    rawOp.contains("VODAFONE") || rawOp.contains("PMT") -> 18
                    rawOp.contains("VITI") || rawOp.contains("ORA") -> 19
                    rawOp.contains("SPT") -> 20
                    else -> 0
                }
            }

            val techMask = opAntennas.fold(0) { acc, a -> acc or a.techMask }
            val bandMask = opAntennas.fold(0) { acc, a -> acc or a.bandMask }

            val liveOrder = fr.geotower.utils.AppConfig.resolveOrderForScreen(fr.geotower.utils.ScreenPageTarget.LIVE_MONITOR)
            val techStr = fr.geotower.utils.BandFormatter.formatTechnologies(techMask, liveOrder)
            val bandsStr = fr.geotower.utils.BandFormatter.formatBands(bandMask, techMask, liveOrder)
            val azimuths = opAntennas.flatMap { parseAzimuths(it.azimuts) }.distinct().sorted()

            val opMap = HashMap<String, Any>()
            opMap["id"] = opId
            val opLabel = fr.geotower.utils.OperatorColors.specForKey(opKey ?: "")?.label ?: rawOp
            if (opLabel.isNotBlank()) {
                opMap["name"] = opLabel
            }
            opMap["t"] = techStr
            opMap["bands"] = bandsStr.take(35)
            opMap["az"] = azimuths
            opMap["bm"] = bandMask
            opMap["tm"] = techMask
            result.add(opMap)
        }

        // Tri standard opérateurs (Orange, SFR, Bouygues, Free, Autres)
        result.sortBy { (it["id"] as? Int) ?: 99 }
        return result
    }

    private fun parseAzimuths(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.replace(";", ",").replace("-", ",").split(",")
            .mapNotNull { token ->
                token.trim().removeSuffix("°").toIntOrNull()?.let { (it % 360 + 360) % 360 }
            }
    }

    private fun getGarminSupportCode(physiques: List<PhysiqueEntity>): Int {
        for (p in physiques) {
            val s = p.natureSupport?.lowercase(Locale.ROOT) ?: continue
            if (s.contains("pylone") || s.contains("pylône") || s.contains("mât") || s.contains("mat") ||
                s.contains("tower") || s.contains("monopole") || s.contains("lattice") || s.contains("mast") || s.contains("pole")
            ) return 1
            if (s.contains("chateau d'eau") || s.contains("château d'eau") || s.contains("reservoir") || s.contains("réservoir") ||
                s.contains("water tank")
            ) return 2
            if (s.contains("terrasse") || s.contains("toit") || s.contains("immeuble") || s.contains("batiment") || s.contains("bâtiment") ||
                s.contains("rooftop") || s.contains("roof") || s.contains("building") || s.contains("indoor")
            ) return 3
            if (s.contains("clocher") || s.contains("eglise") || s.contains("église") || s.contains("cathedrale") || s.contains("cathédrale") ||
                s.contains("church") || s.contains("steeple")
            ) return 4
            if (s.contains("eolienne") || s.contains("éolienne") || s.contains("wind turbine")) return 5
        }
        return 1
    }

    private fun calculateDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val res = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, res)
        return res[0].roundToInt()
    }

    private fun calculateBearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val res = FloatArray(2)
        Location.distanceBetween(lat1, lon1, lat2, lon2, res)
        val bearing = res[1]
        return ((bearing % 360f + 360f) % 360f).roundToInt()
    }

    private suspend fun sendToWatchAsync(device: IQDevice?, app: IQApp?, payload: Any): Boolean {
        val ciq = connectIQ ?: return false
        if (device == null || app == null) return false
        return try {
            val deferred = CompletableDeferred<Boolean>()
            ciq.sendMessage(device, app, payload, object : IQSendMessageListener {
                override fun onMessageStatus(dev: IQDevice?, a: IQApp?, status: IQMessageStatus?) {
                    runCatching {
                        val name = dev?.friendlyName ?: "Montre"
                        AppFileLog.i("GarminBridge", "Statut envoi trame vers $name: $status")
                        deferred.complete(status == IQMessageStatus.SUCCESS)
                    }.onFailure {
                        deferred.complete(false)
                    }
                }
            })
            withTimeoutOrNull(3000L) { deferred.await() } ?: false
        } catch (t: Throwable) {
            AppFileLog.e("GarminBridge", "Exception sendToWatchAsync", t)
            false
        }
    }

    private fun sendToWatch(device: IQDevice?, app: IQApp?, payload: Any) {
        val ciq = connectIQ ?: return
        if (device == null || app == null) return
        try {
            ciq.sendMessage(device, app, payload, object : IQSendMessageListener {
                override fun onMessageStatus(dev: IQDevice?, a: IQApp?, status: IQMessageStatus?) {
                    runCatching {
                        val name = dev?.friendlyName ?: "Montre"
                        AppFileLog.i("GarminBridge", "Statut envoi message vers $name: $status")
                    }
                }
            })
        } catch (t: Throwable) {
            AppFileLog.e("GarminBridge", "Erreur lors de l'envoi du message à la montre", t)
        }
    }
}
