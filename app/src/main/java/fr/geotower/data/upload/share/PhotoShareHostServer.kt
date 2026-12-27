package fr.geotower.data.upload.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import fr.geotower.data.upload.ExternalPhotoUploadHistoryStore
import fr.geotower.data.upload.SignalQuestUploadFile
import fr.geotower.data.upload.SignalQuestUploadFileStatus
import fr.geotower.data.upload.SignalQuestUploadManifest
import fr.geotower.data.upload.SignalQuestUploadQueue
import fr.geotower.utils.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections

data class PhotoShareHostState(
    val isRunning: Boolean = false,
    val invite: PhotoShareInvite? = null,
    val inviteString: String? = null,
    val error: String? = null,
    val status: ShareStatusSnapshot = ShareStatusSnapshot()
)

object PhotoShareHostServer {
    private const val TAG = "PhotoShareHostServer"
    private const val SOCKET_TIMEOUT_MS = 30_000
    const val TEST_UPLOAD_PREFIX = "test_share_"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val coordinator = PhotoShareCoordinator()

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var refreshJob: Job? = null
    private var sessionToken: String? = null
    private var sessionKeyBytes: ByteArray? = null
    private var appContext: Context? = null

    private val _state = MutableStateFlow(PhotoShareHostState())
    val state: StateFlow<PhotoShareHostState> = _state.asStateFlow()

    @Synchronized
    fun startTestSession(context: Context, fileCount: Int = 20): PhotoShareHostState {
        val ctx = context.applicationContext
        appContext = ctx
        val uploadId = "$TEST_UPLOAD_PREFIX${java.util.UUID.randomUUID().toString().take(8)}"
        val uploadDir = File(ctx.noBackupFilesDir, "sq_upload/$uploadId").apply { mkdirs() }
        val files = mutableListOf<SignalQuestUploadFile>()
        val colors = listOf(Color.rgb(33, 150, 243), Color.rgb(76, 175, 80), Color.rgb(255, 152, 0))

        repeat(fileCount.coerceIn(1, 50)) { index ->
            val fileName = "test_photo_${index + 1}.jpg"
            val target = File(uploadDir, fileName)
            val bitmap = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(colors[index % colors.size])
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 48f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("TEST #${index + 1}", 200f, 165f, paint)
            java.io.FileOutputStream(target).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos)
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
            description = "GeoTower share test",
            createdAtMillis = System.currentTimeMillis(),
            files = files,
            stripExifBeforeUpload = true
        )
        SignalQuestUploadQueue.saveManifest(ctx, manifest)
        return start(ctx, listOf(uploadId))
    }

    @Synchronized
    fun start(context: Context, uploadIds: List<String>): PhotoShareHostState {
        val ctx = context.applicationContext
        appContext = ctx

        val manifests = loadManifests(ctx, uploadIds)
        if (manifests.isEmpty()) {
            val next = PhotoShareHostState(isRunning = false, error = "no_active_uploads")
            _state.value = next
            return next
        }

        val localIp = findLocalIpv4Address()
        if (localIp == null) {
            val next = PhotoShareHostState(isRunning = false, error = "no_local_ip")
            _state.value = next
            return next
        }

        stopInternal()
        coordinator.setManifests(manifests)

        return try {
            val bindAddress = java.net.InetAddress.getByName(localIp)
            val socket = ServerSocket(0, 16, bindAddress)
            val token = PhotoShareProtocol.generateToken()
            val keyBase64 = PhotoShareProtocol.generateKeyBase64()
            val keyBytes = PhotoShareProtocol.decodeBase64Url(keyBase64)
            val invite = PhotoShareInvite(
                host = localIp,
                port = socket.localPort,
                token = token,
                keyBase64 = keyBase64
            )

            serverSocket = socket
            sessionToken = token
            sessionKeyBytes = keyBytes

            val inviteString = invite.encode()
            PhotoShareNfcProtocol.setActiveInvite(inviteString)

            val initialState = PhotoShareHostState(
                isRunning = true,
                invite = invite,
                inviteString = inviteString,
                error = null,
                status = coordinator.snapshot()
            )
            _state.value = initialState

            val connectionLimiter = kotlinx.coroutines.sync.Semaphore(8)
            acceptJob = scope.launch {
                while (isActive && !socket.isClosed) {
                    val client = try {
                        socket.accept()
                    } catch (_: Exception) {
                        break
                    }
                    if (!connectionLimiter.tryAcquire()) {
                        runCatching { client.close() }
                        continue
                    }
                    launch {
                        try {
                            handleClient(ctx, client, token, keyBytes)
                        } finally {
                            connectionLimiter.release()
                        }
                    }
                }
            }

            refreshJob = scope.launch {
                while (isActive && serverSocket?.isClosed == false) {
                    delay(2_000L)
                    publishSnapshot()
                }
            }

            AppLogger.i(TAG, "Started host share server on $localIp:${socket.localPort}")
            initialState
        } catch (e: Exception) {
            AppLogger.w(TAG, "Failed to start host share server", e)
            stopInternal()
            val failed = PhotoShareHostState(isRunning = false, error = e.message ?: "start_failed")
            _state.value = failed
            failed
        }
    }

    @Synchronized
    fun syncManifests(context: Context, uploadIds: List<String>) {
        if (!_state.value.isRunning) return
        val manifests = loadManifests(context.applicationContext, uploadIds)
        coordinator.setManifests(manifests)
        publishSnapshot()
    }

    @Synchronized
    fun onLocalManifestUpdated(manifest: SignalQuestUploadManifest) {
        if (!_state.value.isRunning) return
        coordinator.syncManifest(manifest)
        publishSnapshot()
    }

    @Synchronized
    fun onLocalUploadRemoved(uploadId: String) {
        if (!_state.value.isRunning) return
        coordinator.removeManifest(uploadId)
        publishSnapshot()
    }

    fun hasActiveLease(uploadId: String, sourceFileName: String): Boolean {
        if (!_state.value.isRunning) return false
        return coordinator.hasActiveLease(uploadId, sourceFileName)
    }

    @Synchronized
    fun stop() {
        stopInternal()
        _state.value = PhotoShareHostState(isRunning = false)
    }

    private fun stopInternal() {
        acceptJob?.cancel()
        acceptJob = null
        refreshJob?.cancel()
        refreshJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        sessionToken = null
        sessionKeyBytes = null
        PhotoShareNfcProtocol.setActiveInvite(null)
        coordinator.clear()
    }

    private fun handleClient(
        context: Context,
        socket: Socket,
        expectedToken: String,
        keyBytes: ByteArray
    ) {
        socket.use { s ->
            runCatching { s.soTimeout = SOCKET_TIMEOUT_MS }
            val input = DataInputStream(BufferedInputStream(s.getInputStream()))
            val output = DataOutputStream(BufferedOutputStream(s.getOutputStream()))

            try {
                val request = PhotoShareCrypto.readJsonFrame(input, keyBytes, ShareRequest::class.java)
                if (request.token != expectedToken) {
                    PhotoShareCrypto.writeJsonFrame(
                        output,
                        keyBytes,
                        ShareAckResponse(ok = false, error = "invalid_token")
                    )
                    return
                }

                when (request.action) {
                    PhotoShareProtocol.ACTION_CLAIM -> {
                        val response = coordinator.claimNext(
                            clientId = request.clientId,
                            clientName = request.clientName
                        )
                        PhotoShareCrypto.writeJsonFrame(output, keyBytes, response)
                        publishSnapshot()
                    }

                    PhotoShareProtocol.ACTION_DOWNLOAD -> {
                        handleDownload(context, request, output, keyBytes)
                    }

                    PhotoShareProtocol.ACTION_ACK -> {
                        handleAck(context, request, output, keyBytes)
                    }

                    PhotoShareProtocol.ACTION_STATUS -> {
                        val snap = coordinator.snapshot(
                            clientId = request.clientId,
                            clientName = request.clientName
                        )
                        PhotoShareCrypto.writeJsonFrame(
                            output,
                            keyBytes,
                            ShareStatusResponse(ok = true, status = snap)
                        )
                        publishSnapshot()
                    }

                    PhotoShareProtocol.ACTION_LEAVE -> {
                        coordinator.removeClient(request.clientId)
                        PhotoShareCrypto.writeJsonFrame(
                            output,
                            keyBytes,
                            ShareAckResponse(ok = true)
                        )
                        publishSnapshot()
                    }

                    else -> {
                        PhotoShareCrypto.writeJsonFrame(
                            output,
                            keyBytes,
                            ShareAckResponse(ok = false, error = "unknown_action")
                        )
                    }
                }
            } catch (e: Exception) {
                AppLogger.w(TAG, "Client request failed", e)
            }
        }
    }

    private fun handleDownload(
        context: Context,
        request: ShareRequest,
        output: DataOutputStream,
        keyBytes: ByteArray
    ) {
        val uploadId = request.uploadId.orEmpty()
        val fileName = request.sourceFileName.orEmpty()
        if (uploadId.isBlank() || fileName.isBlank()) {
            writeStreamError(output, keyBytes, "missing_file_params")
            return
        }
        if (!coordinator.canDownload(request.clientId, uploadId, fileName)) {
            AppLogger.w(TAG, "Rejecting download for client=${request.clientId} file=$fileName (lease_required)")
            writeStreamError(output, keyBytes, "lease_required")
            return
        }

        val manifest = runCatching { SignalQuestUploadQueue.loadManifest(context, uploadId) }.getOrNull()
        val uploadFile = manifest?.files?.firstOrNull { it.sourceFileName == fileName }
        if (manifest == null || uploadFile == null) {
            writeStreamError(output, keyBytes, "file_not_found")
            return
        }

        val source = SignalQuestUploadQueue.sourceFile(context, uploadId, uploadFile)
        if (!source.isFile) {
            writeStreamError(output, keyBytes, "source_missing")
            return
        }

        val buffer = ByteArray(PhotoShareProtocol.CHUNK_SIZE_BYTES)
        FileInputStream(source).use { fis ->
            while (true) {
                val read = fis.read(buffer)
                if (read <= 0) break
                val packet = ByteArray(read + 1)
                packet[0] = PhotoShareProtocol.STREAM_DATA.toByte()
                System.arraycopy(buffer, 0, packet, 1, read)
                PhotoShareCrypto.writeFrame(output, keyBytes, packet)
            }
        }
        PhotoShareCrypto.writeFrame(
            output,
            keyBytes,
            byteArrayOf(PhotoShareProtocol.STREAM_END.toByte())
        )
    }

    private fun handleAck(
        context: Context,
        request: ShareRequest,
        output: DataOutputStream,
        keyBytes: ByteArray
    ) {
        val uploadId = request.uploadId.orEmpty()
        val fileName = request.sourceFileName.orEmpty()
        val status = request.status.orEmpty()
        if (uploadId.isBlank() || fileName.isBlank() || status.isBlank()) {
            PhotoShareCrypto.writeJsonFrame(
                output,
                keyBytes,
                ShareAckResponse(ok = false, error = "missing_ack_params")
            )
            return
        }

        val (response, updated) = coordinator.ack(
            clientId = request.clientId,
            clientName = request.clientName,
            uploadId = uploadId,
            sourceFileName = fileName,
            status = status,
            remotePhotoId = request.remotePhotoId,
            remoteImageUrl = request.remoteImageUrl,
            remoteUploadedAt = request.remoteUploadedAt
        )

        if (updated != null) {
            val (nextManifest, nextFile) = updated
            val persisted = SignalQuestUploadQueue.updateFileResult(
                context = context,
                manifest = nextManifest,
                uploadFile = nextFile,
                status = nextFile.status ?: SignalQuestUploadFileStatus.RETRY,
                remotePhotoId = nextFile.remotePhotoId,
                remoteImageUrl = nextFile.remoteImageUrl,
                remoteUploadedAt = nextFile.remoteUploadedAt
            )
            coordinator.syncManifest(persisted)

            if (!nextManifest.uploadId.startsWith(TEST_UPLOAD_PREFIX)) {
                val historyStatus = when (SignalQuestUploadFileStatus.normalized(nextFile.status)) {
                    SignalQuestUploadFileStatus.UPLOADED -> ExternalPhotoUploadHistoryStore.STATUS_SUCCESS
                    SignalQuestUploadFileStatus.AWAITING_VALIDATION -> ExternalPhotoUploadHistoryStore.STATUS_AWAITING_VALIDATION
                    SignalQuestUploadFileStatus.FAILED_PERMANENT -> ExternalPhotoUploadHistoryStore.STATUS_FAILED
                    else -> ExternalPhotoUploadHistoryStore.STATUS_RETRY
                }
                ExternalPhotoUploadHistoryStore.updateUploadResult(
                    context = context,
                    entryId = nextFile.historyEntryId,
                    status = historyStatus,
                    remotePhotoId = nextFile.remotePhotoId,
                    remoteImageUrl = nextFile.remoteImageUrl,
                    remoteUploadedAt = nextFile.remoteUploadedAt
                )
            }
        }

        PhotoShareCrypto.writeJsonFrame(output, keyBytes, response)
        publishSnapshot()
    }

    private fun writeStreamError(output: DataOutputStream, keyBytes: ByteArray, message: String) {
        val msgBytes = message.toByteArray(Charsets.UTF_8)
        val packet = ByteArray(msgBytes.size + 1)
        packet[0] = PhotoShareProtocol.STREAM_ERROR.toByte()
        System.arraycopy(msgBytes, 0, packet, 1, msgBytes.size)
        PhotoShareCrypto.writeFrame(output, keyBytes, packet)
    }

    private fun publishSnapshot() {
        val current = _state.value
        if (!current.isRunning) return
        _state.value = current.copy(status = coordinator.snapshot())
    }

    private fun loadManifests(context: Context, uploadIds: List<String>): List<SignalQuestUploadManifest> {
        return uploadIds.distinct().mapNotNull { id ->
            runCatching { SignalQuestUploadQueue.loadManifest(context, id) }.getOrNull()
                ?.takeIf { manifest ->
                    !SignalQuestUploadQueue.isUploadCancelled(context, manifest.uploadId) &&
                        manifest.files.any { SignalQuestUploadFileStatus.shouldUpload(it.status) }
                }
        }
    }

    internal fun findLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            val candidates = mutableListOf<Pair<Int, String>>()
            for (nif in interfaces) {
                if (!nif.isUp || nif.isLoopback || nif.isVirtual) continue
                val name = nif.name.orEmpty().lowercase()
                val priority = when {
                    name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan") -> 0
                    name.startsWith("eth") || name.startsWith("en") -> 1
                    name.startsWith("rndis") || name.startsWith("usb") -> 2
                    else -> 3
                }
                for (addr in Collections.list(nif.inetAddresses)) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        addr.hostAddress?.let { candidates += priority to it }
                    }
                }
            }
            candidates.minByOrNull { it.first }?.second
        }.getOrNull()
    }
}
