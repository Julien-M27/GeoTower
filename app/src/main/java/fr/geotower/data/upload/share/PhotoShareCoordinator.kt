package fr.geotower.data.upload.share

import fr.geotower.data.upload.SignalQuestUploadFile
import fr.geotower.data.upload.SignalQuestUploadFileStatus
import fr.geotower.data.upload.SignalQuestUploadManifest

/**
 * Pure JVM pull-queue coordinator for distributing pending SignalQuest photo uploads across
 * multiple relay phones (2 to N) without duplicates.
 *
 * Each claimed photo is protected by a temporary lease so that if a relay phone disconnects or
 * stalls, the photo automatically becomes claimable again after [leaseDurationMs].
 */
class PhotoShareCoordinator(
    private val leaseDurationMs: Long = PhotoShareProtocol.DEFAULT_LEASE_MS
) {
    private data class FileKey(
        val uploadId: String,
        val sourceFileName: String
    )

    private data class Lease(
        val key: FileKey,
        val clientId: String,
        val clientName: String,
        val expiresAtMs: Long
    )

    private data class ClientStats(
        val clientId: String,
        var clientName: String,
        var lastSeenAtMs: Long,
        var uploadedCount: Int = 0,
        var failedCount: Int = 0
    )

    private val manifests = LinkedHashMap<String, SignalQuestUploadManifest>()
    private val leases = LinkedHashMap<FileKey, Lease>()
    private val clients = LinkedHashMap<String, ClientStats>()

    @Synchronized
    fun setManifests(newManifests: List<SignalQuestUploadManifest>) {
        if (newManifests.isEmpty()) return
        val activeIds = newManifests.map { it.uploadId }.toSet()
        manifests.keys.retainAll(activeIds)
        newManifests.forEach { manifests[it.uploadId] = it }
        leases.entries.removeAll { (key, _) ->
            val manifest = manifests[key.uploadId] ?: return@removeAll true
            val file = manifest.files.firstOrNull { it.sourceFileName == key.sourceFileName }
                ?: return@removeAll true
            !SignalQuestUploadFileStatus.shouldUpload(file.status)
        }
    }

    @Synchronized
    fun syncManifest(manifest: SignalQuestUploadManifest) {
        manifests[manifest.uploadId] = manifest
        leases.entries.removeAll { (key, _) ->
            if (key.uploadId != manifest.uploadId) return@removeAll false
            val file = manifest.files.firstOrNull { it.sourceFileName == key.sourceFileName }
                ?: return@removeAll true
            !SignalQuestUploadFileStatus.shouldUpload(file.status)
        }
    }

    @Synchronized
    fun removeManifest(uploadId: String) {
        manifests.remove(uploadId)
        leases.entries.removeAll { it.key.uploadId == uploadId }
    }

    @Synchronized
    fun claimNext(
        clientId: String,
        clientName: String,
        nowMs: Long = System.currentTimeMillis()
    ): ShareClaimResponse {
        pruneExpiredLeases(nowMs)
        touchClient(clientId, clientName, nowMs)

        // Check if this client already holds an active lease and return it idempotently.
        leases.values.firstOrNull { it.clientId == clientId }?.let { existingLease ->
            val manifest = manifests[existingLease.key.uploadId]
            val file = manifest?.files?.firstOrNull { it.sourceFileName == existingLease.key.sourceFileName }
            if (manifest != null && file != null && SignalQuestUploadFileStatus.shouldUpload(file.status)) {
                leases[existingLease.key] = existingLease.copy(expiresAtMs = nowMs + leaseDurationMs)
                return buildClaimResponse(manifest, file, nowMs)
            }
            leases.remove(existingLease.key)
        }

        for (manifest in manifests.values) {
            for (file in manifest.files.asReversed()) {
                if (!SignalQuestUploadFileStatus.shouldUpload(file.status)) continue
                val key = FileKey(manifest.uploadId, file.sourceFileName)
                if (leases.containsKey(key)) continue
                leases[key] = Lease(
                    key = key,
                    clientId = clientId,
                    clientName = clientName.ifBlank { clientId.take(6) },
                    expiresAtMs = nowMs + leaseDurationMs
                )
                return buildClaimResponse(manifest, file, nowMs)
            }
        }

        val counts = computeCounts(nowMs)
        val done = counts.pendingCount == 0 && counts.leasedCount == 0
        return ShareClaimResponse(
            ok = true,
            done = done,
            task = null,
            pendingCount = counts.pendingCount,
            uploadedCount = counts.uploadedCount,
            totalCount = counts.totalCount
        )
    }

    @Synchronized
    fun canDownload(
        clientId: String,
        uploadId: String,
        sourceFileName: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        pruneExpiredLeases(nowMs)
        val lease = leases[FileKey(uploadId, sourceFileName)] ?: return false
        if (lease.clientId != clientId) return false
        leases[lease.key] = lease.copy(expiresAtMs = nowMs + leaseDurationMs)
        return true
    }

    @Synchronized
    fun ack(
        clientId: String,
        clientName: String,
        uploadId: String,
        sourceFileName: String,
        status: String,
        remotePhotoId: String? = null,
        remoteImageUrl: String? = null,
        remoteUploadedAt: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<ShareAckResponse, Pair<SignalQuestUploadManifest, SignalQuestUploadFile>?> {
        pruneExpiredLeases(nowMs)
        val stats = touchClient(clientId, clientName, nowMs)
        val key = FileKey(uploadId, sourceFileName)
        val existingLease = leases[key]
        if (existingLease != null && existingLease.clientId != clientId) {
            return ShareAckResponse(ok = false, error = "lease_owned_by_other_client") to null
        }

        val manifest = manifests[uploadId]
            ?: return ShareAckResponse(ok = false, error = "manifest_not_found") to null
        val file = manifest.files.firstOrNull { it.sourceFileName == sourceFileName }
            ?: return ShareAckResponse(ok = false, error = "file_not_found") to null

        val normalizedStatus = SignalQuestUploadFileStatus.normalized(status)
        leases.remove(key)

        // If already finalized earlier, return idempotent success without double-counting.
        if (SignalQuestUploadFileStatus.countsAsFinished(file.status)) {
            return ShareAckResponse(ok = true) to null
        }

        val nextFile = file.copy(
            status = normalizedStatus,
            remotePhotoId = remotePhotoId ?: file.remotePhotoId,
            remoteImageUrl = remoteImageUrl ?: file.remoteImageUrl,
            remoteUploadedAt = remoteUploadedAt ?: file.remoteUploadedAt
        )
        val nextManifest = manifest.copy(
            files = manifest.files.map { if (it.sourceFileName == sourceFileName) nextFile else it }
        )
        manifests[uploadId] = nextManifest

        when {
            SignalQuestUploadFileStatus.countsAsUploaded(normalizedStatus) -> stats.uploadedCount++
            normalizedStatus == SignalQuestUploadFileStatus.FAILED_PERMANENT -> stats.failedCount++
        }

        return ShareAckResponse(ok = true) to (nextManifest to nextFile)
    }

    @Synchronized
    fun hasActiveLease(
        uploadId: String,
        sourceFileName: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        pruneExpiredLeases(nowMs)
        return leases.containsKey(FileKey(uploadId, sourceFileName))
    }

    @Synchronized
    fun snapshot(
        clientId: String? = null,
        clientName: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): ShareStatusSnapshot {
        pruneExpiredLeases(nowMs)
        if (!clientId.isNullOrBlank()) {
            touchClient(clientId, clientName.orEmpty(), nowMs)
        }
        return computeCounts(nowMs)
    }

    @Synchronized
    fun removeClient(clientId: String) {
        val safeId = clientId.trim()
        if (safeId.isBlank()) return
        leases.entries.removeAll { it.value.clientId == safeId }
        clients.remove(safeId)
    }

    @Synchronized
    fun clear() {
        manifests.clear()
        leases.clear()
        clients.clear()
    }

    private fun buildClaimResponse(
        manifest: SignalQuestUploadManifest,
        file: SignalQuestUploadFile,
        nowMs: Long
    ): ShareClaimResponse {
        val counts = computeCounts(nowMs)
        return ShareClaimResponse(
            ok = true,
            done = false,
            task = ShareTaskMetadata(
                uploadId = manifest.uploadId,
                siteId = manifest.siteId,
                operator = manifest.operator,
                description = manifest.description,
                stripExifBeforeUpload = manifest.stripExifBeforeUpload,
                anfrCode = manifest.anfrCode,
                nationalSiteCode = manifest.nationalSiteCode,
                sourceCode = manifest.sourceCode,
                sourceFileName = file.sourceFileName,
                sourceMimeType = file.sourceMimeType,
                sourceSizeBytes = file.sourceSizeBytes,
                userRotationDegrees = file.userRotationDegrees
            ),
            pendingCount = counts.pendingCount,
            uploadedCount = counts.uploadedCount,
            totalCount = counts.totalCount
        )
    }

    private fun touchClient(clientId: String, clientName: String, nowMs: Long): ClientStats {
        val safeId = clientId.trim().ifBlank { "unknown" }
        val existing = clients[safeId]
        return if (existing != null) {
            existing.lastSeenAtMs = nowMs
            if (clientName.isNotBlank()) existing.clientName = clientName.trim()
            existing
        } else {
            val created = ClientStats(
                clientId = safeId,
                clientName = clientName.trim().ifBlank { safeId.take(6) },
                lastSeenAtMs = nowMs
            )
            clients[safeId] = created
            created
        }
    }

    private fun pruneExpiredLeases(nowMs: Long) {
        leases.entries.removeAll { it.value.expiresAtMs <= nowMs }
    }

    private fun computeCounts(nowMs: Long): ShareStatusSnapshot {
        var total = 0
        var uploaded = 0
        var failed = 0
        var leased = 0
        var pending = 0

        manifests.values.forEach { manifest ->
            manifest.files.forEach { file ->
                total++
                when {
                    SignalQuestUploadFileStatus.countsAsUploaded(file.status) -> uploaded++
                    SignalQuestUploadFileStatus.normalized(file.status) == SignalQuestUploadFileStatus.FAILED_PERMANENT -> failed++
                    leases.containsKey(FileKey(manifest.uploadId, file.sourceFileName)) -> leased++
                    else -> pending++
                }
            }
        }

        val activeClients = clients.values
            .filter { nowMs - it.lastSeenAtMs <= PhotoShareProtocol.CLIENT_ACTIVE_TIMEOUT_MS }
            .sortedByDescending { it.lastSeenAtMs }
            .map { stats ->
                val activeFile = leases.values.firstOrNull { it.clientId == stats.clientId }?.key?.sourceFileName
                ShareClientSnapshot(
                    clientId = stats.clientId,
                    clientName = stats.clientName,
                    lastSeenAtMs = stats.lastSeenAtMs,
                    uploadedCount = stats.uploadedCount,
                    failedCount = stats.failedCount,
                    activeFileName = activeFile
                )
            }

        return ShareStatusSnapshot(
            activeClients = activeClients,
            pendingCount = pending,
            leasedCount = leased,
            uploadedCount = uploaded,
            failedCount = failed,
            totalCount = total
        )
    }
}
