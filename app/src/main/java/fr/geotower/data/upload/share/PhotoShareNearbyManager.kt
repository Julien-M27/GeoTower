package fr.geotower.data.upload.share

import android.Manifest
import android.content.Context
import android.os.Build
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import com.google.gson.Gson
import fr.geotower.data.api.SignalQuestClient
import fr.geotower.data.upload.ExternalPhotoUploadHistoryStore
import fr.geotower.data.upload.SignalQuestInvalidPhotoException
import fr.geotower.data.upload.SignalQuestUploadFile
import fr.geotower.data.upload.SignalQuestUploadFileStatus
import fr.geotower.data.upload.SignalQuestUploadManifest
import fr.geotower.data.upload.SignalQuestUploadQueue
import fr.geotower.utils.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class NearbyShareMode {
    IDLE,
    HOST,
    RELAY
}

enum class NearbyShareStatus {
    IDLE,
    ADVERTISING,
    DISCOVERING,
    CONNECTED,
    UPLOADING,
    WAITING,
    DONE,
    ERROR
}

data class NearbyDiscoveredDevice(
    val endpointId: String,
    val name: String
)

data class NearbyPendingPairing(
    val endpointId: String,
    val name: String,
    val authDigits: String
)

data class PhotoShareNearbyState(
    val mode: NearbyShareMode = NearbyShareMode.IDLE,
    val status: NearbyShareStatus = NearbyShareStatus.IDLE,
    val connectedCount: Int = 0,
    val connectedDevices: List<NearbyDiscoveredDevice> = emptyList(),
    val discoveredDevices: List<NearbyDiscoveredDevice> = emptyList(),
    val pendingPairings: List<NearbyPendingPairing> = emptyList(),
    val hostName: String? = null,
    val uploadedCount: Int = 0,
    val hostUploadedCount: Int = 0,
    val hostTotalCount: Int = 0,
    val error: String? = null
)

private data class NearbyEnvelope(
    val kind: String,
    val clientId: String = "",
    val clientName: String = "",
    val claimResponse: ShareClaimResponse? = null,
    val uploadId: String? = null,
    val sourceFileName: String? = null,
    val filePayloadId: Long? = null,
    val status: String? = null,
    val remotePhotoId: String? = null,
    val remoteImageUrl: String? = null,
    val remoteUploadedAt: String? = null,
    val ackResponse: ShareAckResponse? = null
)

/**
 * Local multi-phone transport using Google Nearby Connections ([Strategy.P2P_STAR]).
 * Allows 2 to N phones to share pending photo uploads without a shared Wi-Fi network or hotspot.
 */
object PhotoShareNearbyManager {
    private const val TAG = "PhotoShareNearby"
    private const val SERVICE_ID = "fr.geotower.photo_share"

    private const val KIND_CLAIM_REQ = "claim_req"
    private const val KIND_CLAIM_RES = "claim_res"
    private const val KIND_DOWNLOAD_REQ = "download_req"
    private const val KIND_FILE_META = "file_meta"
    private const val KIND_ACK_REQ = "ack_req"
    private const val KIND_ACK_RES = "ack_res"
    private const val KIND_DISCONNECT = "disconnect"

    private val gson = Gson()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val coordinator = PhotoShareCoordinator()
    private val localClientId = UUID.randomUUID().toString()
    private val localDeviceName = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android"

    private val hostEndpoints = ConcurrentHashMap.newKeySet<String>()
    private val endpointNames = ConcurrentHashMap<String, String>()
    private val discoveredHosts = ConcurrentHashMap<String, NearbyDiscoveredDevice>()
    private val pendingPairingMap = ConcurrentHashMap<String, NearbyPendingPairing>()

    // Relay-side correlation state
    private var relayHostEndpointId: String? = null
    private var pendingTask: ShareTaskMetadata? = null
    private val incomingFilePayloads = ConcurrentHashMap<Long, Payload>()
    private val incomingFileCompleted = ConcurrentHashMap<Long, Boolean>()
    private val expectedFileMeta = ConcurrentHashMap<Long, Pair<String, String>>()

    private var appContext: Context? = null

    private val _state = MutableStateFlow(PhotoShareNearbyState())
    val state: StateFlow<PhotoShareNearbyState> = _state.asStateFlow()

    fun requiredPermissions(): Array<String> {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms += Manifest.permission.BLUETOOTH_SCAN
            perms += Manifest.permission.BLUETOOTH_ADVERTISE
            perms += Manifest.permission.BLUETOOTH_CONNECT
            perms += Manifest.permission.NEARBY_WIFI_DEVICES
            perms += Manifest.permission.ACCESS_FINE_LOCATION
            if (Build.VERSION.SDK_INT >= 37) {
                perms += "android.permission.ACCESS_LOCAL_NETWORK"
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms += Manifest.permission.BLUETOOTH_SCAN
            perms += Manifest.permission.BLUETOOTH_ADVERTISE
            perms += Manifest.permission.BLUETOOTH_CONNECT
            perms += Manifest.permission.ACCESS_FINE_LOCATION
        } else {
            perms += Manifest.permission.ACCESS_FINE_LOCATION
        }
        return perms.toTypedArray()
    }

    @Synchronized
    fun startTestHost(context: Context, fileCount: Int = 20) {
        val ctx = context.applicationContext
        val uploadId = "${PhotoShareHostServer.TEST_UPLOAD_PREFIX}${UUID.randomUUID().toString().take(8)}"
        val uploadDir = File(ctx.noBackupFilesDir, "sq_upload/$uploadId").apply { mkdirs() }
        val files = mutableListOf<SignalQuestUploadFile>()
        val colors = listOf(android.graphics.Color.rgb(33, 150, 243), android.graphics.Color.rgb(76, 175, 80), android.graphics.Color.rgb(255, 152, 0))

        repeat(fileCount.coerceIn(1, 50)) { index ->
            val fileName = "test_photo_${index + 1}.jpg"
            val target = File(uploadDir, fileName)
            val bitmap = android.graphics.Bitmap.createBitmap(400, 300, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            canvas.drawColor(colors[index % colors.size])
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = 48f
                textAlign = android.graphics.Paint.Align.CENTER
            }
            canvas.drawText("NEARBY #${index + 1}", 200f, 165f, paint)
            FileOutputStream(target).use { fos ->
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, fos)
            }
            bitmap.recycle()
            files += SignalQuestUploadFile(
                sourceFileName = fileName,
                sourceMimeType = "image/jpeg",
                sourceSizeBytes = target.length(),
                status = SignalQuestUploadFileStatus.PENDING
            )
        }
        val manifest = SignalQuestUploadManifest(
            uploadId = uploadId,
            siteId = "TEST",
            operator = "test",
            description = "GeoTower Nearby test",
            createdAtMillis = System.currentTimeMillis(),
            files = files,
            stripExifBeforeUpload = true
        )
        SignalQuestUploadQueue.saveManifest(ctx, manifest)
        startHost(ctx, listOf(uploadId))
    }

    @Synchronized
    fun startHost(context: Context, uploadIds: List<String>) {
        val ctx = context.applicationContext
        appContext = ctx

        val manifests = uploadIds.distinct().mapNotNull { id ->
            runCatching { SignalQuestUploadQueue.loadManifest(ctx, id) }.getOrNull()
                ?.takeIf { manifest ->
                    !SignalQuestUploadQueue.isUploadCancelled(ctx, manifest.uploadId) &&
                        manifest.files.any { SignalQuestUploadFileStatus.shouldUpload(it.status) }
                }
        }
        if (manifests.isEmpty()) {
            _state.value = PhotoShareNearbyState(
                mode = NearbyShareMode.IDLE,
                status = NearbyShareStatus.ERROR,
                error = "no_active_uploads"
            )
            return
        }

        if (_state.value.mode != NearbyShareMode.IDLE) {
            stop(ctx)
        }
        coordinator.setManifests(manifests)
        val snap = coordinator.snapshot()
        _state.value = PhotoShareNearbyState(
            mode = NearbyShareMode.HOST,
            status = NearbyShareStatus.ADVERTISING,
            connectedCount = 0,
            hostUploadedCount = snap.uploadedCount,
            hostTotalCount = snap.totalCount
        )

        val options = AdvertisingOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .build()

        Nearby.getConnectionsClient(ctx)
            .startAdvertising(localDeviceName, SERVICE_ID, hostConnectionCallback, options)
            .addOnSuccessListener {
                AppLogger.i(TAG, "Nearby advertising started as $localDeviceName")
            }
            .addOnFailureListener { e ->
                AppLogger.w(TAG, "Nearby advertising failed", e)
                _state.value = PhotoShareNearbyState(
                    mode = NearbyShareMode.IDLE,
                    status = NearbyShareStatus.ERROR,
                    error = e.message ?: "nearby_advertise_failed"
                )
            }
    }

    @Synchronized
    fun startRelay(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (_state.value.mode != NearbyShareMode.IDLE) {
            stop(ctx)
        }

        _state.value = PhotoShareNearbyState(
            mode = NearbyShareMode.RELAY,
            status = NearbyShareStatus.DISCOVERING
        )

        val options = DiscoveryOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .build()

        Nearby.getConnectionsClient(ctx)
            .startDiscovery(SERVICE_ID, relayDiscoveryCallback, options)
            .addOnSuccessListener {
                AppLogger.i(TAG, "Nearby discovery started")
            }
            .addOnFailureListener { e ->
                AppLogger.w(TAG, "Nearby discovery failed", e)
                _state.value = PhotoShareNearbyState(
                    mode = NearbyShareMode.IDLE,
                    status = NearbyShareStatus.ERROR,
                    error = e.message ?: "nearby_discover_failed"
                )
            }
    }

    fun hasActiveLease(uploadId: String, sourceFileName: String): Boolean {
        if (_state.value.mode != NearbyShareMode.HOST) return false
        return coordinator.hasActiveLease(uploadId, sourceFileName)
    }

    fun connectToHost(context: Context, endpointId: String) {
        val ctx = context.applicationContext
        if (relayHostEndpointId != null) return
        val device = discoveredHosts[endpointId]
        Nearby.getConnectionsClient(ctx)
            .requestConnection(localDeviceName, endpointId, relayConnectionCallback)
            .addOnSuccessListener {
                _state.value = _state.value.copy(
                    hostName = device?.name
                )
            }
            .addOnFailureListener { e ->
                AppLogger.w(TAG, "Nearby requestConnection failed", e)
                _state.value = _state.value.copy(
                    error = e.message ?: "connect_failed"
                )
            }
    }

    fun acceptPairing(context: Context, endpointId: String) {
        val ctx = context.applicationContext
        val callback = if (_state.value.mode == NearbyShareMode.HOST) hostPayloadCallback else relayPayloadCallback
        Nearby.getConnectionsClient(ctx).acceptConnection(endpointId, callback)
        pendingPairingMap.remove(endpointId)
        _state.value = _state.value.copy(pendingPairings = pendingPairingMap.values.toList())
    }

    fun rejectPairing(context: Context, endpointId: String) {
        val ctx = context.applicationContext
        Nearby.getConnectionsClient(ctx).rejectConnection(endpointId)
        endpointNames.remove(endpointId)
        pendingPairingMap.remove(endpointId)
        _state.value = _state.value.copy(pendingPairings = pendingPairingMap.values.toList())
    }

    @Synchronized
    fun stop(context: Context) {
        val ctx = context.applicationContext
        val client = Nearby.getConnectionsClient(ctx)
        val disconnectEnv = NearbyEnvelope(kind = KIND_DISCONNECT, clientId = localClientId)
        val targets = if (_state.value.mode == NearbyShareMode.HOST) {
            hostEndpoints.toList()
        } else {
            listOfNotNull(relayHostEndpointId)
        }
        targets.forEach { endpointId ->
            runCatching { sendEnvelope(ctx, endpointId, disconnectEnv) }
        }
        runCatching {
            client.stopAdvertising()
            client.stopDiscovery()
            client.stopAllEndpoints()
        }
        hostEndpoints.clear()
        endpointNames.clear()
        discoveredHosts.clear()
        pendingPairingMap.clear()
        relayHostEndpointId = null
        pendingTask = null
        incomingFilePayloads.clear()
        incomingFileCompleted.clear()
        expectedFileMeta.clear()
        coordinator.clear()
        _state.value = PhotoShareNearbyState()
    }

    private val hostConnectionCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            endpointNames[endpointId] = info.endpointName
            pendingPairingMap[endpointId] = NearbyPendingPairing(
                endpointId = endpointId,
                name = info.endpointName,
                authDigits = info.authenticationDigits
            )
            _state.value = _state.value.copy(pendingPairings = pendingPairingMap.values.toList())
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            pendingPairingMap.remove(endpointId)
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                hostEndpoints.add(endpointId)
                val snap = coordinator.snapshot()
                _state.value = _state.value.copy(
                    status = NearbyShareStatus.CONNECTED,
                    connectedCount = hostEndpoints.size,
                    connectedDevices = currentConnectedDevices(),
                    pendingPairings = pendingPairingMap.values.toList(),
                    hostUploadedCount = snap.uploadedCount,
                    hostTotalCount = snap.totalCount
                )
            } else {
                endpointNames.remove(endpointId)
                _state.value = _state.value.copy(
                    pendingPairings = pendingPairingMap.values.toList()
                )
            }
        }

        override fun onDisconnected(endpointId: String) {
            hostEndpoints.remove(endpointId)
            endpointNames.remove(endpointId)
            coordinator.removeClient(endpointId)
            if (_state.value.mode == NearbyShareMode.HOST) {
                _state.value = _state.value.copy(
                    connectedCount = hostEndpoints.size,
                    connectedDevices = currentConnectedDevices(),
                    status = if (hostEndpoints.isEmpty()) NearbyShareStatus.ADVERTISING else NearbyShareStatus.CONNECTED
                )
            }
        }
    }

    private val hostPayloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            val ctx = appContext ?: return
            if (payload.type != Payload.Type.BYTES) return
            val raw = payload.asBytes()?.toString(Charsets.UTF_8) ?: return
            val env = runCatching { gson.fromJson(raw, NearbyEnvelope::class.java) }.getOrNull() ?: return
            val clientName = endpointNames[endpointId] ?: env.clientName

            scope.launch {
                when (env.kind) {
                    KIND_CLAIM_REQ -> {
                        val claim = coordinator.claimNext(env.clientId.ifBlank { endpointId }, clientName)
                        sendEnvelope(
                            ctx,
                            endpointId,
                            NearbyEnvelope(kind = KIND_CLAIM_RES, claimResponse = claim)
                        )
                        publishHostCounts()
                    }

                    KIND_DOWNLOAD_REQ -> {
                        val uploadId = env.uploadId.orEmpty()
                        val fileName = env.sourceFileName.orEmpty()
                        if (!coordinator.canDownload(env.clientId.ifBlank { endpointId }, uploadId, fileName)) {
                            return@launch
                        }
                        val manifest = runCatching { SignalQuestUploadQueue.loadManifest(ctx, uploadId) }.getOrNull()
                            ?: return@launch
                        val uploadFile = manifest.files.firstOrNull { it.sourceFileName == fileName }
                            ?: return@launch
                        val source = SignalQuestUploadQueue.sourceFile(ctx, uploadId, uploadFile)
                        if (!source.isFile) return@launch

                        val filePayload = Payload.fromFile(source)
                        Nearby.getConnectionsClient(ctx).sendPayload(endpointId, filePayload)
                        sendEnvelope(
                            ctx,
                            endpointId,
                            NearbyEnvelope(
                                kind = KIND_FILE_META,
                                uploadId = uploadId,
                                sourceFileName = fileName,
                                filePayloadId = filePayload.id
                            )
                        )
                    }

                    KIND_DISCONNECT -> {
                        hostEndpoints.remove(endpointId)
                        endpointNames.remove(endpointId)
                        coordinator.removeClient(env.clientId.ifBlank { endpointId })
                        runCatching { Nearby.getConnectionsClient(ctx).disconnectFromEndpoint(endpointId) }
                        publishHostCounts()
                        if (_state.value.mode == NearbyShareMode.HOST && hostEndpoints.isEmpty()) {
                            _state.value = _state.value.copy(status = NearbyShareStatus.ADVERTISING)
                        }
                    }

                    KIND_ACK_REQ -> {
                        val uploadId = env.uploadId.orEmpty()
                        val fileName = env.sourceFileName.orEmpty()
                        val status = env.status.orEmpty()
                        val (ack, updated) = coordinator.ack(
                            clientId = env.clientId.ifBlank { endpointId },
                            clientName = clientName,
                            uploadId = uploadId,
                            sourceFileName = fileName,
                            status = status,
                            remotePhotoId = env.remotePhotoId,
                            remoteImageUrl = env.remoteImageUrl,
                            remoteUploadedAt = env.remoteUploadedAt
                        )
                        if (updated != null) {
                            val (nextManifest, nextFile) = updated
                            val persisted = SignalQuestUploadQueue.updateFileResult(
                                context = ctx,
                                manifest = nextManifest,
                                uploadFile = nextFile,
                                status = nextFile.status ?: SignalQuestUploadFileStatus.RETRY,
                                remotePhotoId = nextFile.remotePhotoId,
                                remoteImageUrl = nextFile.remoteImageUrl,
                                remoteUploadedAt = nextFile.remoteUploadedAt
                            )
                            coordinator.syncManifest(persisted)

                            val historyStatus = when (SignalQuestUploadFileStatus.normalized(nextFile.status)) {
                                SignalQuestUploadFileStatus.UPLOADED -> ExternalPhotoUploadHistoryStore.STATUS_SUCCESS
                                SignalQuestUploadFileStatus.AWAITING_VALIDATION -> ExternalPhotoUploadHistoryStore.STATUS_AWAITING_VALIDATION
                                SignalQuestUploadFileStatus.FAILED_PERMANENT -> ExternalPhotoUploadHistoryStore.STATUS_FAILED
                                else -> ExternalPhotoUploadHistoryStore.STATUS_RETRY
                            }
                            ExternalPhotoUploadHistoryStore.updateUploadResult(
                                context = ctx,
                                entryId = nextFile.historyEntryId,
                                status = historyStatus,
                                remotePhotoId = nextFile.remotePhotoId,
                                remoteImageUrl = nextFile.remoteImageUrl,
                                remoteUploadedAt = nextFile.remoteUploadedAt
                            )
                        }
                        sendEnvelope(
                            ctx,
                            endpointId,
                            NearbyEnvelope(kind = KIND_ACK_RES, ackResponse = ack)
                        )
                        publishHostCounts()
                    }
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) = Unit
    }

    private val relayDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            discoveredHosts[endpointId] = NearbyDiscoveredDevice(
                endpointId = endpointId,
                name = info.endpointName
            )
            _state.value = _state.value.copy(
                discoveredDevices = discoveredHosts.values.toList()
            )
        }

        override fun onEndpointLost(endpointId: String) {
            discoveredHosts.remove(endpointId)
            _state.value = _state.value.copy(
                discoveredDevices = discoveredHosts.values.toList()
            )
        }
    }

    private val relayConnectionCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            endpointNames[endpointId] = info.endpointName
            pendingPairingMap[endpointId] = NearbyPendingPairing(
                endpointId = endpointId,
                name = info.endpointName,
                authDigits = info.authenticationDigits
            )
            _state.value = _state.value.copy(pendingPairings = pendingPairingMap.values.toList())
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            val ctx = appContext ?: return
            pendingPairingMap.remove(endpointId)
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                relayHostEndpointId = endpointId
                runCatching { Nearby.getConnectionsClient(ctx).stopDiscovery() }
                discoveredHosts.clear()
                _state.value = _state.value.copy(
                    status = NearbyShareStatus.CONNECTED,
                    discoveredDevices = emptyList(),
                    pendingPairings = pendingPairingMap.values.toList(),
                    hostName = endpointNames[endpointId]
                )
                requestNextClaim(ctx, endpointId)
            } else {
                _state.value = _state.value.copy(
                    pendingPairings = pendingPairingMap.values.toList()
                )
            }
        }

        override fun onDisconnected(endpointId: String) {
            if (relayHostEndpointId == endpointId) {
                relayHostEndpointId = null
                if (_state.value.mode == NearbyShareMode.RELAY && _state.value.status != NearbyShareStatus.DONE) {
                    _state.value = _state.value.copy(
                        status = NearbyShareStatus.ERROR,
                        error = "disconnected"
                    )
                }
            }
        }
    }

    private val relayPayloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            val ctx = appContext ?: return
            when (payload.type) {
                Payload.Type.FILE -> {
                    incomingFilePayloads[payload.id] = payload
                    tryProcessCompletedFile(ctx, endpointId, payload.id)
                }

                Payload.Type.BYTES -> {
                    val raw = payload.asBytes()?.toString(Charsets.UTF_8) ?: return
                    val env = runCatching { gson.fromJson(raw, NearbyEnvelope::class.java) }.getOrNull() ?: return
                    when (env.kind) {
                        KIND_CLAIM_RES -> {
                            val claim = env.claimResponse ?: return
                            val task = claim.task
                            if (task == null) {
                                if (claim.done) {
                                    _state.value = _state.value.copy(
                                        status = NearbyShareStatus.DONE,
                                        hostUploadedCount = claim.uploadedCount,
                                        hostTotalCount = claim.totalCount
                                    )
                                } else {
                                    _state.value = _state.value.copy(
                                        status = NearbyShareStatus.WAITING,
                                        hostUploadedCount = claim.uploadedCount,
                                        hostTotalCount = claim.totalCount
                                    )
                                    scope.launch {
                                        delay(3_000L)
                                        relayHostEndpointId?.let { requestNextClaim(ctx, it) }
                                    }
                                }
                            } else {
                                pendingTask = task
                                _state.value = _state.value.copy(
                                    status = NearbyShareStatus.UPLOADING,
                                    hostUploadedCount = claim.uploadedCount,
                                    hostTotalCount = claim.totalCount
                                )
                                sendEnvelope(
                                    ctx,
                                    endpointId,
                                    NearbyEnvelope(
                                        kind = KIND_DOWNLOAD_REQ,
                                        clientId = localClientId,
                                        clientName = localDeviceName,
                                        uploadId = task.uploadId,
                                        sourceFileName = task.sourceFileName
                                    )
                                )
                            }
                        }

                        KIND_FILE_META -> {
                            val pid = env.filePayloadId ?: return
                            val uid = env.uploadId ?: return
                            val name = env.sourceFileName ?: return
                            expectedFileMeta[pid] = uid to name
                            tryProcessCompletedFile(ctx, endpointId, pid)
                        }

                        KIND_DISCONNECT -> {
                            relayHostEndpointId = null
                            pendingTask = null
                            runCatching { Nearby.getConnectionsClient(ctx).disconnectFromEndpoint(endpointId) }
                            _state.value = _state.value.copy(
                                status = NearbyShareStatus.ERROR,
                                error = "disconnected"
                            )
                        }

                        KIND_ACK_RES -> {
                            relayHostEndpointId?.let { requestNextClaim(ctx, it) }
                        }
                    }
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            val ctx = appContext ?: return
            if (update.status == PayloadTransferUpdate.Status.SUCCESS) {
                incomingFileCompleted[update.payloadId] = true
                tryProcessCompletedFile(ctx, endpointId, update.payloadId)
            }
        }
    }

    private fun tryProcessCompletedFile(context: Context, endpointId: String, payloadId: Long) {
        if (incomingFileCompleted[payloadId] != true) return
        val payload = incomingFilePayloads[payloadId] ?: return
        val meta = expectedFileMeta[payloadId] ?: return
        val task = pendingTask ?: return
        if (meta.first != task.uploadId || meta.second != task.sourceFileName) return

        incomingFileCompleted.remove(payloadId)
        incomingFilePayloads.remove(payloadId)
        expectedFileMeta.remove(payloadId)
        pendingTask = null

        scope.launch {
            val tempUploadId = "nearby_${UUID.randomUUID()}"
            val tempDir = File(context.noBackupFilesDir, "sq_upload/$tempUploadId").apply { mkdirs() }
            val safeExt = fr.geotower.utils.SafeFilePaths.safeExtensionFromName(task.sourceFileName, "jpg")
            val safeLocalFileName = "nearby_${UUID.randomUUID()}.$safeExt"
            val localFile = File(tempDir, safeLocalFileName)
            var preparedFile: File? = null

            val resultStatus = try {
                copyPayloadFile(payload, localFile)
                if (PhotoShareRelayClient.dryRun.value || task.uploadId.startsWith(PhotoShareHostServer.TEST_UPLOAD_PREFIX)) {
                    delay(400L)
                    AppLogger.i(TAG, "[DRY RUN] Simulated Nearby upload OK for ${safeLocalFileName} (${localFile.length()} bytes)")
                    Triple(
                        SignalQuestUploadFileStatus.UPLOADED,
                        "dryrun_${System.currentTimeMillis()}",
                        null as String?
                    ) to "dry-run"
                } else {
                    val fakeManifest = SignalQuestUploadManifest(
                    uploadId = tempUploadId,
                    siteId = task.siteId,
                    operator = task.operator,
                    description = task.description,
                    createdAtMillis = System.currentTimeMillis(),
                    files = listOf(
                        SignalQuestUploadFile(
                            sourceFileName = safeLocalFileName,
                            sourceMimeType = task.sourceMimeType,
                            sourceSizeBytes = localFile.length(),
                            userRotationDegrees = task.userRotationDegrees
                        )
                    ),
                    stripExifBeforeUpload = task.stripExifBeforeUpload,
                    anfrCode = task.anfrCode,
                    nationalSiteCode = task.nationalSiteCode,
                    sourceCode = task.sourceCode
                )
                val uploadFile = fakeManifest.files.first()
                val tokenResp = SignalQuestClient.api.createUploadToken(task.siteId)
                val uploadToken = if (tokenResp.isSuccessful) {
                    tokenResp.body()?.token?.trim()?.takeIf { it.isNotEmpty() }
                } else {
                    tokenResp.errorBody()?.close()
                    null
                }
                if (uploadToken == null) {
                    Triple(SignalQuestUploadFileStatus.RETRY, null as String?, null as String?) to null
                } else {
                    preparedFile = try {
                        SignalQuestUploadQueue.prepareJpegForUpload(context, fakeManifest, uploadFile)
                    } catch (e: SignalQuestInvalidPhotoException) {
                        AppLogger.w(TAG, "Nearby invalid photo", e)
                        null
                    }
                    if (preparedFile == null) {
                        Triple(SignalQuestUploadFileStatus.FAILED_PERMANENT, null as String?, null as String?) to null
                    } else {
                        val reqFile = preparedFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
                        val body = MultipartBody.Part.createFormData("file", preparedFile.name, reqFile)
                        val descBody = task.description.toRequestBody("text/plain".toMediaTypeOrNull())
                        val opBody = task.operator.toRequestBody("text/plain".toMediaTypeOrNull())
                        val stripExifBody = task.stripExifBeforeUpload.toString()
                            .toRequestBody("text/plain".toMediaTypeOrNull())
                        val exifBody = SignalQuestUploadQueue.exifMetadataJsonForUpload(context, fakeManifest, uploadFile)
                            ?.toRequestBody("application/json".toMediaTypeOrNull())

                        val resp = SignalQuestClient.api.uploadSitePhoto(
                            siteId = task.siteId,
                            uploadToken = uploadToken,
                            file = body,
                            description = descBody,
                            operator = opBody,
                            anfrCode = task.anfrCode.toTextPartBody(),
                            nationalSiteCode = task.nationalSiteCode.toTextPartBody(),
                            sourceCode = task.sourceCode.toTextPartBody(),
                            stripExifBeforeUpload = stripExifBody,
                            exifMetadata = exifBody
                        )
                        if (resp.isSuccessful) {
                            val data = resp.body()?.data
                            val status = if (data?.approved == true) {
                                SignalQuestUploadFileStatus.UPLOADED
                            } else {
                                SignalQuestUploadFileStatus.AWAITING_VALIDATION
                            }
                            Triple(status, data?.id, data?.imageUrl) to data?.uploadedAt
                        } else {
                            val code = resp.code()
                            resp.errorBody()?.close()
                            val retry = code == 408 || code == 429 || code in 500..599
                            Triple(
                                if (retry) SignalQuestUploadFileStatus.RETRY else SignalQuestUploadFileStatus.FAILED_PERMANENT,
                                null,
                                null
                            ) to null
                        }
                    }
                }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                AppLogger.w(TAG, "Nearby upload IO error", e)
                Triple(SignalQuestUploadFileStatus.RETRY, null as String?, null as String?) to null
            } catch (e: Exception) {
                AppLogger.w(TAG, "Nearby upload error", e)
                Triple(SignalQuestUploadFileStatus.RETRY, null as String?, null as String?) to null
            } finally {
                preparedFile?.delete()
                localFile.delete()
                runCatching { tempDir.deleteRecursively() }
            }

            val (triple, uploadedAt) = resultStatus
            val (finalStatus, remoteId, remoteUrl) = triple
            if (SignalQuestUploadFileStatus.countsAsUploaded(finalStatus)) {
                _state.value = _state.value.copy(uploadedCount = _state.value.uploadedCount + 1)
            }
            sendEnvelope(
                context,
                endpointId,
                NearbyEnvelope(
                    kind = KIND_ACK_REQ,
                    clientId = localClientId,
                    clientName = localDeviceName,
                    uploadId = task.uploadId,
                    sourceFileName = task.sourceFileName,
                    status = finalStatus,
                    remotePhotoId = remoteId,
                    remoteImageUrl = remoteUrl,
                    remoteUploadedAt = uploadedAt
                )
            )
        }
    }

    private fun copyPayloadFile(payload: Payload, destination: File) {
        val pFile = payload.asFile() ?: throw IOException("Missing Nearby file payload")
        val pfd = pFile.asParcelFileDescriptor()
        pfd.use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { input ->
                FileOutputStream(destination).use { output ->
                    fr.geotower.utils.SafeFilePaths.copyBounded(
                        input,
                        output,
                        fr.geotower.data.upload.SignalQuestUploadRules.MAX_SOURCE_BYTES
                    )
                }
            }
        }
    }

    private fun requestNextClaim(context: Context, endpointId: String) {
        sendEnvelope(
            context,
            endpointId,
            NearbyEnvelope(
                kind = KIND_CLAIM_REQ,
                clientId = localClientId,
                clientName = localDeviceName
            )
        )
    }

    private fun sendEnvelope(context: Context, endpointId: String, envelope: NearbyEnvelope) {
        val bytes = gson.toJson(envelope).toByteArray(Charsets.UTF_8)
        Nearby.getConnectionsClient(context).sendPayload(endpointId, Payload.fromBytes(bytes))
    }

    private fun currentConnectedDevices(): List<NearbyDiscoveredDevice> {
        return hostEndpoints.map { id ->
            NearbyDiscoveredDevice(id, endpointNames[id] ?: id.take(6))
        }
    }

    private fun publishHostCounts() {
        val snap = coordinator.snapshot()
        _state.value = _state.value.copy(
            connectedCount = hostEndpoints.size,
            connectedDevices = currentConnectedDevices(),
            hostUploadedCount = snap.uploadedCount,
            hostTotalCount = snap.totalCount
        )
    }

    private fun String?.toTextPartBody(): RequestBody? {
        val normalized = this?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return normalized.toRequestBody("text/plain".toMediaTypeOrNull())
    }
}
