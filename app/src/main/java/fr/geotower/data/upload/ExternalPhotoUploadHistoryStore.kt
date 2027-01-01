package fr.geotower.data.upload

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.google.gson.Gson
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class ExternalPhotoUploadHistoryEntry(
    val id: String,
    val uploadId: String,
    val sourceName: String,
    val supportId: String,
    val operator: String,
    val createdAtMillis: Long,
    val thumbnailPath: String?,
    val status: String,
    val stripExifBeforeUpload: Boolean,
    val remotePhotoId: String? = null,
    val remoteImageUrl: String? = null,
    val remoteUploadedAt: String? = null,
    val lastValidationCheckAtMillis: Long? = null,
    val validationCheckCount: Int = 0
)

object ExternalPhotoUploadHistoryStore {
    const val SOURCE_SIGNALQUEST = "SignalQuest"
    const val STATUS_PENDING = "pending"
    const val STATUS_AWAITING_VALIDATION = "awaiting_validation"
    const val STATUS_SUCCESS = "success"
    const val STATUS_FAILED = "failed"
    const val STATUS_RETRY = "retry"
    const val STATUS_CANCELLED = "cancelled"

    private const val HISTORY_FILE_NAME = "external_photo_upload_history.json"
    private const val THUMB_DIR_NAME = "external_photo_upload_history_thumbs"
    private const val THUMB_MAX_DIMENSION_PX = 144
    private const val THUMB_QUALITY = 42

    private val gson = Gson()

    @Synchronized
    fun addPendingPhoto(
        context: Context,
        uploadId: String,
        sourceName: String,
        supportId: String,
        operator: String,
        createdAtMillis: Long,
        sourceFile: File,
        stripExifBeforeUpload: Boolean,
        userRotationDegrees: Int = 0
    ): String {
        val id = UUID.randomUUID().toString()
        val entry = ExternalPhotoUploadHistoryEntry(
            id = id,
            uploadId = uploadId,
            sourceName = sourceName,
            supportId = supportId,
            operator = operator,
            createdAtMillis = createdAtMillis,
            thumbnailPath = createThumbnail(context, sourceFile, id, userRotationDegrees),
            status = STATUS_PENDING,
            stripExifBeforeUpload = stripExifBeforeUpload
        )

        val nextEntries = (readInternal(context) + entry)
            .sortedByDescending { it.createdAtMillis }
        saveInternal(context, nextEntries)
        cleanupOrphanThumbnails(context, nextEntries)
        return id
    }

    @Synchronized
    fun updateStatus(context: Context, entryId: String?, status: String) {
        if (entryId.isNullOrBlank()) return
        val nextEntries = readInternal(context).map { entry ->
            if (entry.id == entryId) entry.copy(status = status) else entry
        }
        saveInternal(context, nextEntries)
    }

    @Synchronized
    fun updateUploadResult(
        context: Context,
        entryId: String?,
        status: String,
        remotePhotoId: String? = null,
        remoteImageUrl: String? = null,
        remoteUploadedAt: String? = null
    ) {
        if (entryId.isNullOrBlank()) return
        val nextEntries = readInternal(context).map { entry ->
            if (entry.id == entryId) {
                entry.copy(
                    status = status,
                    remotePhotoId = remotePhotoId ?: entry.remotePhotoId,
                    remoteImageUrl = remoteImageUrl ?: entry.remoteImageUrl,
                    remoteUploadedAt = remoteUploadedAt ?: entry.remoteUploadedAt,
                    lastValidationCheckAtMillis = if (status == STATUS_AWAITING_VALIDATION) null else entry.lastValidationCheckAtMillis,
                    validationCheckCount = if (status == STATUS_AWAITING_VALIDATION) 0 else entry.validationCheckCount
                )
            } else {
                entry
            }
        }
        saveInternal(context, nextEntries)
    }

    @Synchronized
    fun markValidated(
        context: Context,
        entryId: String,
        remotePhotoId: String? = null,
        remoteImageUrl: String? = null,
        remoteUploadedAt: String? = null
    ) {
        val nextEntries = readInternal(context).map { entry ->
            if (entry.id == entryId) {
                entry.copy(
                    status = STATUS_SUCCESS,
                    remotePhotoId = remotePhotoId ?: entry.remotePhotoId,
                    remoteImageUrl = remoteImageUrl ?: entry.remoteImageUrl,
                    remoteUploadedAt = remoteUploadedAt ?: entry.remoteUploadedAt,
                    lastValidationCheckAtMillis = System.currentTimeMillis()
                )
            } else {
                entry
            }
        }
        saveInternal(context, nextEntries)
    }

    @Synchronized
    fun recordValidationCheck(context: Context, entryId: String) {
        val checkedAt = System.currentTimeMillis()
        val nextEntries = readInternal(context).map { entry ->
            if (entry.id == entryId) {
                entry.copy(
                    lastValidationCheckAtMillis = checkedAt,
                    validationCheckCount = entry.validationCheckCount + 1
                )
            } else {
                entry
            }
        }
        saveInternal(context, nextEntries)
    }

    @Synchronized
    fun hasAwaitingValidation(context: Context): Boolean {
        return readInternal(context).any { it.status == STATUS_AWAITING_VALIDATION }
    }

    // Passe en « annulé » uniquement les photos encore en attente/reprise pour cet uploadId,
    // sans jamais écraser une photo déjà envoyée, en attente de validation ou en échec définitif.
    @Synchronized
    fun markPendingEntriesCancelledForUpload(context: Context, uploadId: String): Int {
        if (uploadId.isBlank()) return 0
        var updatedCount = 0
        val nextEntries = readInternal(context).map { entry ->
            if (
                entry.uploadId == uploadId &&
                (entry.status == STATUS_PENDING || entry.status == STATUS_RETRY)
            ) {
                updatedCount++
                entry.copy(status = STATUS_CANCELLED)
            } else {
                entry
            }
        }
        if (updatedCount > 0) {
            saveInternal(context, nextEntries)
        }
        return updatedCount
    }

    @Synchronized
    fun removeUpload(context: Context, uploadId: String) {
        if (uploadId.isBlank()) return
        val entries = readInternal(context)
        val removedEntries = entries.filter { it.uploadId == uploadId }
        if (removedEntries.isEmpty()) return

        removedEntries.forEach { entry ->
            deleteSafeThumbnail(context, entry.thumbnailPath)
        }
        saveInternal(context, entries.filterNot { it.uploadId == uploadId })
    }

    @Synchronized
    fun removeEntries(context: Context, entryIds: Collection<String>) {
        val ids = entryIds.filter { it.isNotBlank() }.toSet()
        if (ids.isEmpty()) return

        val entries = readInternal(context)
        val removedEntries = entries.filter { it.id in ids }
        if (removedEntries.isEmpty()) return

        removedEntries.forEach { entry ->
            deleteSafeThumbnail(context, entry.thumbnailPath)
        }
        val nextEntries = entries.filterNot { it.id in ids }
        saveInternal(context, nextEntries)
        cleanupOrphanThumbnails(context, nextEntries)
    }

    fun estimatedFreedBytes(entries: List<ExternalPhotoUploadHistoryEntry>): Long {
        return entries.sumOf { entry ->
            val thumbnailBytes = entry.thumbnailPath
                ?.let(::File)
                ?.takeIf { it.isFile }
                ?.length()
                ?: 0L
            thumbnailBytes + gson.toJson(entry).toByteArray().size.toLong()
        }
    }

    @Synchronized
    fun read(context: Context): List<ExternalPhotoUploadHistoryEntry> {
        return readInternal(context).sortedByDescending { it.createdAtMillis }
    }

    @Synchronized
    fun clear(context: Context) {
        historyFile(context).delete()
        thumbnailDir(context).deleteRecursively()
    }

    /**
     * Ajoute les entrées d'une sauvegarde qui manquent ici, sur le même contrat que
     * [fr.geotower.data.share.ShareHistoryStore.mergeEntries]. Aucun plafond ici : tout ce qui
     * entre est conservé, donc le compte rendu vaut le nombre d'entrées ajoutées.
     *
     * Le statut d'une entrée déjà connue n'est jamais réécrit : c'est cet appareil-ci qui a suivi
     * l'envoi jusqu'au bout, la sauvegarde n'en sait pas plus que lui.
     */
    @Synchronized
    fun mergeEntries(context: Context, entries: List<ExternalPhotoUploadHistoryEntry>): Int {
        if (entries.isEmpty()) return 0

        val applicationContext = context.applicationContext
        val existing = readInternal(applicationContext)
        val knownIds = existing.mapTo(HashSet()) { it.id }
        val incoming = entries.filter { it.id.isNotBlank() && knownIds.add(it.id) }
        if (incoming.isEmpty()) return 0

        val nextEntries = (existing + incoming).sortedByDescending { it.createdAtMillis }
        saveInternal(applicationContext, nextEntries)
        return incoming.size
    }

    private fun deleteSafeThumbnail(context: Context, thumbnailPath: String?) {
        val path = thumbnailPath?.takeIf { it.isNotBlank() } ?: return
        val file = File(path)
        if (fr.geotower.utils.SafeFilePaths.isInsideDirectory(thumbnailDir(context.applicationContext), file)) {
            runCatching { file.delete() }
        }
    }

    /** Chemin de la vignette d'une entrée importée, ou `null` si l'écriture échoue. */
    fun writeThumbnail(context: Context, entryId: String, bytes: ByteArray): String? {
        val safeId = fr.geotower.utils.SafeFilePaths.safeFileId(entryId) ?: return null
        if (bytes.isEmpty() || bytes.size > 5 * 1024 * 1024) return null
        return runCatching {
            val baseDir = thumbnailDir(context.applicationContext).apply { mkdirs() }
            val targetFile = fr.geotower.utils.SafeFilePaths.safeChildFile(baseDir, "$safeId.jpg")
                ?: return@runCatching null
            targetFile.writeBytes(bytes)
            targetFile.absolutePath
        }.getOrNull()
    }

    /** Contenu de la vignette d'une entrée, pour la joindre à une sauvegarde. */
    fun readThumbnailBytes(context: Context, entry: ExternalPhotoUploadHistoryEntry): ByteArray? {
        val file = entry.thumbnailPath?.let(::File)?.takeIf { it.isFile } ?: return null
        if (!fr.geotower.utils.SafeFilePaths.isInsideDirectory(thumbnailDir(context.applicationContext), file)) {
            return null
        }
        return runCatching { file.readBytes() }.getOrNull()
    }

    private fun createThumbnail(
        context: Context,
        sourceFile: File,
        id: String,
        userRotationDegrees: Int
    ): String? {
        if (!sourceFile.isFile) return null

        var decoded: Bitmap? = null
        var oriented: Bitmap? = null
        var scaled: Bitmap? = null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val options = BitmapFactory.Options().apply {
                inSampleSize = SignalQuestUploadRules.calculateInSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    THUMB_MAX_DIMENSION_PX
                )
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, options) ?: return@runCatching null
            val orientedBitmap = applyOrientation(sourceFile, userRotationDegrees, decoded)
            if (orientedBitmap !== decoded) {
                oriented = orientedBitmap
            }
            scaled = scaleToMaxDimension(orientedBitmap, THUMB_MAX_DIMENSION_PX)

            val targetFile = File(thumbnailDir(context).apply { mkdirs() }, "$id.jpg")
            FileOutputStream(targetFile).use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, THUMB_QUALITY, output)
            }
            targetFile.absolutePath
        }.getOrNull().also {
            if (scaled !== decoded && scaled !== oriented) scaled?.recycle()
            oriented?.recycle()
            decoded?.recycle()
        }
    }

    // La vignette doit montrer la photo telle qu'elle partira : orientation EXIF gravee, puis la
    // rotation choisie sur l'ecran d'envoi.
    private fun applyOrientation(source: File, userRotationDegrees: Int, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(source.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
        }

        val normalizedUserRotation = SignalQuestUploadRules.normalizeUserRotationDegrees(userRotationDegrees)
        if (normalizedUserRotation != 0) {
            matrix.postRotate(normalizedUserRotation.toFloat())
        }

        if (matrix.isIdentity) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleToMaxDimension(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val largestSide = max(bitmap.width, bitmap.height)
        if (largestSide <= maxDimension) return bitmap

        val ratio = maxDimension.toFloat() / largestSide.toFloat()
        val targetWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun readInternal(context: Context): List<ExternalPhotoUploadHistoryEntry> {
        val file = historyFile(context)
        if (!file.isFile) return emptyList()
        return runCatching {
            gson.fromJson(file.readText(), Array<ExternalPhotoUploadHistoryEntry>::class.java)
                ?.mapNotNull { entry -> if (entry != null) sanitizeEntry(entry) else null }
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    private fun sanitizeEntry(entry: ExternalPhotoUploadHistoryEntry): ExternalPhotoUploadHistoryEntry? {
        val id = (entry.id as String?)?.takeIf { it.isNotBlank() } ?: return null
        val status = (entry.status as String?)?.takeIf { it.isNotBlank() } ?: return null
        return entry.copy(
            id = id,
            uploadId = (entry.uploadId as String?).orEmpty(),
            sourceName = (entry.sourceName as String?).orEmpty(),
            supportId = (entry.supportId as String?).orEmpty(),
            operator = (entry.operator as String?).orEmpty(),
            status = status
        )
    }

    private fun saveInternal(context: Context, entries: List<ExternalPhotoUploadHistoryEntry>) {
        historyFile(context).writeText(gson.toJson(entries))
    }

    private fun cleanupOrphanThumbnails(context: Context, entries: List<ExternalPhotoUploadHistoryEntry>) {
        val keepNames = entries.mapNotNull { entry ->
            entry.thumbnailPath?.let { File(it).name }
        }.toSet()
        thumbnailDir(context).listFiles()?.forEach { file ->
            if (file.name !in keepNames) file.delete()
        }
    }

    private fun historyFile(context: Context): File = File(context.filesDir, HISTORY_FILE_NAME)

    private fun thumbnailDir(context: Context): File = File(context.filesDir, THUMB_DIR_NAME)
}
