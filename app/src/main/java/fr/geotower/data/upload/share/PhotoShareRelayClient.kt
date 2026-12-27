package fr.geotower.data.upload.share

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import fr.geotower.data.api.SignalQuestClient
import fr.geotower.data.upload.SignalQuestInvalidPhotoException
import fr.geotower.data.upload.SignalQuestUploadFile
import fr.geotower.data.upload.SignalQuestUploadFileStatus
import fr.geotower.data.upload.SignalQuestUploadManifest
import fr.geotower.data.upload.SignalQuestUploadQueue
import fr.geotower.utils.AppLogger
import kotlinx.coroutines.CancellationException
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
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

enum class PhotoShareRelayStatus {
    IDLE,
    CONNECTING,
    RUNNING,
    WAITING,
    DONE,
    ERROR
}

data class PhotoShareRelayState(
    val status: PhotoShareRelayStatus = PhotoShareRelayStatus.IDLE,
    val hostLabel: String? = null,
    val currentFileName: String? = null,
    val uploadedCount: Int = 0,
    val failedCount: Int = 0,
    val hostUploadedCount: Int = 0,
    val hostTotalCount: Int = 0,
    val lastError: String? = null
)

object PhotoShareRelayClient {
    private const val TAG = "PhotoShareRelayClient"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val RELAY_DIR_PREFIX = "relay_"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val clientId = UUID.randomUUID().toString()
    private val clientName = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android"

    private var workerJob: Job? = null
    private var activeInvite: PhotoShareInvite? = null
    private var activeContext: Context? = null

    private val _state = MutableStateFlow(PhotoShareRelayState())
    val state: StateFlow<PhotoShareRelayState> = _state.asStateFlow()

    private val _dryRun = MutableStateFlow(false)
    val dryRun: StateFlow<Boolean> = _dryRun.asStateFlow()

    fun setDryRun(enabled: Boolean) {
        _dryRun.value = enabled
    }

    private val _pendingInvite = MutableStateFlow<String?>(null)
    val pendingInvite: StateFlow<String?> = _pendingInvite.asStateFlow()

    fun setPendingInvite(inviteRaw: String?) {
        val valid = PhotoShareInvite.decode(inviteRaw)?.encode()
        if (valid != null) {
            _pendingInvite.value = valid
        }
    }

    fun consumePendingInvite(): String? {
        val value = _pendingInvite.value
        _pendingInvite.value = null
        return value
    }

    @Synchronized
    fun start(context: Context, inviteRaw: String): Boolean {
        val invite = PhotoShareInvite.decode(inviteRaw)
        if (invite == null) {
            _state.value = PhotoShareRelayState(
                status = PhotoShareRelayStatus.ERROR,
                lastError = "invalid_invite"
            )
            return false
        }

        stop()
        val appContext = context.applicationContext
        activeInvite = invite
        activeContext = appContext
        _state.value = PhotoShareRelayState(
            status = PhotoShareRelayStatus.CONNECTING,
            hostLabel = "${invite.host}:${invite.port}"
        )

        workerJob = scope.launch {
            runRelayLoop(appContext, invite)
        }
        return true
    }

    @Synchronized
    fun stop() {
        val prevInvite = activeInvite
        val prevContext = activeContext
        activeInvite = null
        activeContext = null
        workerJob?.cancel()
        workerJob = null
        if (prevInvite != null && prevContext != null) {
            scope.launch {
                runCatching { sendLeave(prevContext, prevInvite, prevInvite.keyBytes()) }
            }
        }
        _state.value = PhotoShareRelayState(status = PhotoShareRelayStatus.IDLE)
    }

    private suspend fun runRelayLoop(context: Context, invite: PhotoShareInvite) {
        val keyBytes = invite.keyBytes()
        var uploadedByMe = 0
        var failedByMe = 0
        var consecutiveErrors = 0

        try {
            while (scope.isActive) {
                val claim = try {
                    sendClaim(context, invite, keyBytes)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    consecutiveErrors++
                    AppLogger.w(TAG, "Relay claim failed", e)
                    if (consecutiveErrors >= 2) {
                        activeInvite = null
                        activeContext = null
                        _state.value = _state.value.copy(
                            status = PhotoShareRelayStatus.ERROR,
                            currentFileName = null,
                            lastError = e.message ?: "connection_failed"
                        )
                        return
                    }
                    delay(2_000L * consecutiveErrors)
                    continue
                }

                consecutiveErrors = 0
                if (!claim.ok) {
                    activeInvite = null
                    activeContext = null
                    _state.value = _state.value.copy(
                        status = PhotoShareRelayStatus.ERROR,
                        currentFileName = null,
                        lastError = claim.error ?: "claim_refused"
                    )
                    return
                }

                val task = claim.task
                if (task == null) {
                    if (claim.done) {
                        _state.value = PhotoShareRelayState(
                            status = PhotoShareRelayStatus.DONE,
                            hostLabel = "${invite.host}:${invite.port}",
                            uploadedCount = uploadedByMe,
                            failedCount = failedByMe,
                            hostUploadedCount = claim.uploadedCount,
                            hostTotalCount = claim.totalCount
                        )
                        return
                    }
                    _state.value = _state.value.copy(
                        status = PhotoShareRelayStatus.WAITING,
                        currentFileName = null,
                        uploadedCount = uploadedByMe,
                        failedCount = failedByMe,
                        hostUploadedCount = claim.uploadedCount,
                        hostTotalCount = claim.totalCount
                    )
                    delay(3_000L)
                    continue
                }

                _state.value = PhotoShareRelayState(
                    status = PhotoShareRelayStatus.RUNNING,
                    hostLabel = "${invite.host}:${invite.port}",
                    currentFileName = task.sourceFileName,
                    uploadedCount = uploadedByMe,
                    failedCount = failedByMe,
                    hostUploadedCount = claim.uploadedCount,
                    hostTotalCount = claim.totalCount
                )

                val result = processOneTask(context, invite, keyBytes, task)
                when (result.status) {
                    SignalQuestUploadFileStatus.UPLOADED,
                    SignalQuestUploadFileStatus.AWAITING_VALIDATION -> uploadedByMe++
                    SignalQuestUploadFileStatus.FAILED_PERMANENT -> failedByMe++
                }

                runCatching { sendAck(context, invite, keyBytes, task, result) }
                    .onFailure { AppLogger.w(TAG, "Relay ack failed for ${task.sourceFileName}", it) }

                if (result.status == SignalQuestUploadFileStatus.RETRY) {
                    delay(1_500L)
                }

                _state.value = _state.value.copy(
                    uploadedCount = uploadedByMe,
                    failedCount = failedByMe,
                    currentFileName = null
                )
            }
        } catch (_: CancellationException) {
            // Stopped cleanly by user.
        }
    }

    private data class RelayUploadResult(
        val status: String,
        val remotePhotoId: String? = null,
        val remoteImageUrl: String? = null,
        val remoteUploadedAt: String? = null
    )

    private suspend fun processOneTask(
        context: Context,
        invite: PhotoShareInvite,
        keyBytes: ByteArray,
        task: ShareTaskMetadata
    ): RelayUploadResult {
        val tempUploadId = "$RELAY_DIR_PREFIX${UUID.randomUUID()}"
        val tempDir = File(context.noBackupFilesDir, "sq_upload/$tempUploadId").apply { mkdirs() }
        val safeExt = fr.geotower.utils.SafeFilePaths.safeExtensionFromName(task.sourceFileName, "jpg")
        val safeLocalFileName = "relay_${UUID.randomUUID()}.$safeExt"
        val localFile = File(tempDir, safeLocalFileName)
        var preparedFile: File? = null

        return try {
            downloadFile(context, invite, keyBytes, task, localFile)

            if (_dryRun.value || task.uploadId.startsWith(PhotoShareHostServer.TEST_UPLOAD_PREFIX)) {
                delay(400L)
                AppLogger.i(TAG, "[DRY RUN] Simulated upload OK for ${safeLocalFileName} (${localFile.length()} bytes)")
                return RelayUploadResult(
                    status = SignalQuestUploadFileStatus.UPLOADED,
                    remotePhotoId = "dryrun_${System.currentTimeMillis()}",
                    remoteUploadedAt = "dry-run"
                )
            }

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

            val tokenResponse = SignalQuestClient.api.createUploadToken(task.siteId)
            val uploadToken = if (tokenResponse.isSuccessful) {
                tokenResponse.body()?.token?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                tokenResponse.errorBody()?.close()
                null
            }
            if (uploadToken == null) {
                return RelayUploadResult(SignalQuestUploadFileStatus.RETRY)
            }

            preparedFile = try {
                SignalQuestUploadQueue.prepareJpegForUpload(context, fakeManifest, uploadFile)
            } catch (e: SignalQuestInvalidPhotoException) {
                AppLogger.w(TAG, "Relay invalid photo", e)
                return RelayUploadResult(SignalQuestUploadFileStatus.FAILED_PERMANENT)
            }

            val requestFile = preparedFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
            val body = MultipartBody.Part.createFormData("file", preparedFile.name, requestFile)
            val descBody = task.description.toRequestBody("text/plain".toMediaTypeOrNull())
            val opBody = task.operator.toRequestBody("text/plain".toMediaTypeOrNull())
            val stripExifBody = task.stripExifBeforeUpload.toString()
                .toRequestBody("text/plain".toMediaTypeOrNull())
            val exifBody = SignalQuestUploadQueue.exifMetadataJsonForUpload(context, fakeManifest, uploadFile)
                ?.toRequestBody("application/json".toMediaTypeOrNull())

            val response = SignalQuestClient.api.uploadSitePhoto(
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

            if (response.isSuccessful) {
                val uploadedPhoto = response.body()?.data
                RelayUploadResult(
                    status = if (uploadedPhoto?.approved == true) {
                        SignalQuestUploadFileStatus.UPLOADED
                    } else {
                        SignalQuestUploadFileStatus.AWAITING_VALIDATION
                    },
                    remotePhotoId = uploadedPhoto?.id,
                    remoteImageUrl = uploadedPhoto?.imageUrl,
                    remoteUploadedAt = uploadedPhoto?.uploadedAt
                )
            } else {
                val code = response.code()
                response.errorBody()?.close()
                if (code == 408 || code == 429 || code in 500..599) {
                    RelayUploadResult(SignalQuestUploadFileStatus.RETRY)
                } else {
                    RelayUploadResult(SignalQuestUploadFileStatus.FAILED_PERMANENT)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            AppLogger.w(TAG, "Relay upload IO error", e)
            RelayUploadResult(SignalQuestUploadFileStatus.RETRY)
        } catch (e: Exception) {
            AppLogger.w(TAG, "Relay upload unexpected error", e)
            RelayUploadResult(SignalQuestUploadFileStatus.RETRY)
        } finally {
            preparedFile?.delete()
            localFile.delete()
            runCatching { tempDir.deleteRecursively() }
        }
    }

    private fun String?.toTextPartBody(): RequestBody? {
        val normalized = this?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return normalized.toRequestBody("text/plain".toMediaTypeOrNull())
    }

    private fun sendClaim(context: Context, invite: PhotoShareInvite, keyBytes: ByteArray): ShareClaimResponse {
        return openSocket(context, invite).use { socket ->
            val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
            val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
            val req = ShareRequest(
                action = PhotoShareProtocol.ACTION_CLAIM,
                token = invite.token,
                clientId = clientId,
                clientName = clientName
            )
            PhotoShareCrypto.writeJsonFrame(output, keyBytes, req)
            PhotoShareCrypto.readJsonFrame(input, keyBytes, ShareClaimResponse::class.java)
        }
    }

    private fun downloadFile(
        context: Context,
        invite: PhotoShareInvite,
        keyBytes: ByteArray,
        task: ShareTaskMetadata,
        target: File
    ) {
        openSocket(context, invite).use { socket ->
            val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
            val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
            val req = ShareRequest(
                action = PhotoShareProtocol.ACTION_DOWNLOAD,
                token = invite.token,
                clientId = clientId,
                clientName = clientName,
                uploadId = task.uploadId,
                sourceFileName = task.sourceFileName
            )
            PhotoShareCrypto.writeJsonFrame(output, keyBytes, req)

            var totalBytes = 0L
            val maxBytes = fr.geotower.data.upload.SignalQuestUploadRules.MAX_SOURCE_BYTES
            FileOutputStream(target).use { fos ->
                while (true) {
                    val frame = PhotoShareCrypto.readFrame(input, keyBytes)
                    if (frame.isEmpty()) throw IOException("Empty stream frame")
                    when (frame[0].toInt() and 0xFF) {
                        PhotoShareProtocol.STREAM_DATA -> {
                            val chunkLen = frame.size - 1
                            totalBytes += chunkLen
                            if (totalBytes > maxBytes) {
                                throw IOException("Downloaded photo exceeds size limit ($maxBytes bytes)")
                            }
                            fos.write(frame, 1, chunkLen)
                        }
                        PhotoShareProtocol.STREAM_END -> return
                        PhotoShareProtocol.STREAM_ERROR -> {
                            val err = frame.copyOfRange(1, frame.size).toString(Charsets.UTF_8)
                            throw IOException("Host stream error: $err")
                        }
                        else -> throw IOException("Unknown stream marker")
                    }
                }
            }
        }
    }

    private fun sendAck(
        context: Context,
        invite: PhotoShareInvite,
        keyBytes: ByteArray,
        task: ShareTaskMetadata,
        result: RelayUploadResult
    ): ShareAckResponse {
        return openSocket(context, invite).use { socket ->
            val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
            val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
            val req = ShareRequest(
                action = PhotoShareProtocol.ACTION_ACK,
                token = invite.token,
                clientId = clientId,
                clientName = clientName,
                uploadId = task.uploadId,
                sourceFileName = task.sourceFileName,
                status = result.status,
                remotePhotoId = result.remotePhotoId,
                remoteImageUrl = result.remoteImageUrl,
                remoteUploadedAt = result.remoteUploadedAt
            )
            PhotoShareCrypto.writeJsonFrame(output, keyBytes, req)
            PhotoShareCrypto.readJsonFrame(input, keyBytes, ShareAckResponse::class.java)
        }
    }

    private fun sendLeave(context: Context, invite: PhotoShareInvite, keyBytes: ByteArray) {
        openSocket(context, invite).use { socket ->
            val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
            val req = ShareRequest(
                action = PhotoShareProtocol.ACTION_LEAVE,
                token = invite.token,
                clientId = clientId,
                clientName = clientName
            )
            PhotoShareCrypto.writeJsonFrame(output, keyBytes, req)
        }
    }

    private fun openSocket(context: Context, invite: PhotoShareInvite): Socket {
        val wifiNetwork = findWifiNetwork(context)
        val localWifiIp = PhotoShareHostServer.findLocalIpv4Address()
        val socket = Socket()
        if (wifiNetwork != null) {
            runCatching { wifiNetwork.bindSocket(socket) }
                .onFailure { AppLogger.w(TAG, "bindSocket(wifi) failed", it) }
        }
        if (localWifiIp != null) {
            runCatching { socket.bind(InetSocketAddress(localWifiIp, 0)) }
                .onFailure { AppLogger.w(TAG, "bind($localWifiIp) failed", it) }
        }
        AppLogger.i(TAG, "Connecting to ${invite.host}:${invite.port} via ${if (wifiNetwork != null) "wifi" else "default"} (local=${localWifiIp ?: "auto"})")
        return socket.apply {
            connect(InetSocketAddress(invite.host, invite.port), CONNECT_TIMEOUT_MS)
            soTimeout = READ_TIMEOUT_MS
        }
    }

    @Suppress("DEPRECATION")
    private fun findWifiNetwork(context: Context): Network? {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return null
            cm.allNetworks.firstOrNull { network ->
                val caps = cm.getNetworkCapabilities(network) ?: return@firstOrNull false
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            }
        }.getOrNull()
    }
}
