package fr.geotower.data.upload

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.google.gson.Gson
import fr.geotower.R
import fr.geotower.data.api.SignalQuestOperators
import fr.geotower.data.community.CommunityDataPreferences
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.lang.reflect.Modifier
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt

object SignalQuestUploadRules {
    // Plafonds imposes par SignalQuest (serveur). On ne touche a la photo que si elle les
    // depasse, jamais pour « optimiser » une image qui passe deja : aucune perte par defaut.
    const val MAX_OUTPUT_BYTES: Long = 20L * 1024L * 1024L
    const val MAX_DIMENSION_PX = 10_000
    const val MAX_OUTPUT_PIXELS = 50_000_000

    // Le fichier source peut depasser le plafond serveur : on l'accepte puis on le recompresse
    // juste ce qu'il faut pour repasser sous MAX_OUTPUT_BYTES (« pile 20 Mo »).
    const val MAX_SOURCE_BYTES: Long = 64L * 1024L * 1024L

    // Reencodage uniquement quand c'est inevitable (strip EXIF, format non-JPEG, source > 20 Mo).
    const val MAX_JPEG_QUALITY = 100
    const val MIN_JPEG_QUALITY = 60

    private val acceptedMimeTypes = setOf(
        "image/jpeg",
        "image/png",
        "image/heic",
        "image/heif",
        "image/webp"
    )

    fun isAcceptedMimeType(mimeType: String?): Boolean {
        return mimeType?.lowercase(Locale.US) in acceptedMimeTypes
    }

    fun isAcceptedSourceSize(sizeBytes: Long?): Boolean {
        return sizeBytes != null && sizeBytes in 1..MAX_SOURCE_BYTES
    }

    // Une photo dont l'orientation ne vit que dans l'EXIF part couchee des que le destinataire
    // reencode l'image sans lire le tag (c'est le cas de SignalQuest). Ces photos-la doivent donc
    // etre pivotees dans les pixels avant l'envoi, meme quand on conserve les metadonnees.
    fun needsOrientationBaking(exifOrientation: Int): Boolean {
        return exifOrientation != ExifInterface.ORIENTATION_NORMAL &&
            exifOrientation != ExifInterface.ORIENTATION_UNDEFINED
    }

    // Rotation demandee par l'utilisateur avant l'envoi, en degres dans le sens horaire. On ne
    // retient que les quarts de tour : c'est tout ce que l'ecran d'envoi propose, et une valeur
    // relue d'un manifeste altere ne doit pas produire de bitmap de travers.
    fun normalizeUserRotationDegrees(degrees: Int): Int {
        val positive = ((degrees % 360) + 360) % 360
        return (positive / 90) * 90
    }

    // La rotation choisie a la main s'ajoute a l'orientation EXIF : des qu'il y en a une, la photo
    // doit repasser par un reencodage, meme si le fichier source etait deja droit.
    fun needsRotationBaking(exifOrientation: Int, userRotationDegrees: Int): Boolean {
        return needsOrientationBaking(exifOrientation) ||
            normalizeUserRotationDegrees(userRotationDegrees) != 0
    }

    // Plus petit facteur (puissance de 2) qui ramene l'image sous les limites serveur en
    // dimension ET en nombre de pixels. Retourne 1 quand la photo tient deja : pas de downscale.
    fun calculateInSampleSize(
        width: Int,
        height: Int,
        maxDimension: Int = MAX_DIMENSION_PX,
        maxPixels: Int = MAX_OUTPUT_PIXELS
    ): Int {
        if (width <= 0 || height <= 0 || maxDimension <= 0 || maxPixels <= 0) return 1

        var sampleSize = 1
        while (sampleSize < (1 shl 16)) {
            val sampledWidth = width / sampleSize
            val sampledHeight = height / sampleSize
            val withinDimension = max(sampledWidth, sampledHeight) <= maxDimension
            val withinPixels = sampledWidth.toLong() * sampledHeight.toLong() <= maxPixels
            if (withinDimension && withinPixels) break
            sampleSize *= 2
        }
        return sampleSize
    }
}

data class SignalQuestUploadFile(
    val sourceFileName: String,
    val sourceMimeType: String,
    val sourceSizeBytes: Long,
    // Quart(s) de tour horaire(s) demande(s) sur l'ecran d'envoi, a graver en plus de l'EXIF.
    val userRotationDegrees: Int = 0,
    val historyEntryId: String? = null,
    val status: String? = SignalQuestUploadFileStatus.PENDING,
    val remotePhotoId: String? = null,
    val remoteImageUrl: String? = null,
    val remoteUploadedAt: String? = null
)

object SignalQuestUploadFileStatus {
    const val PENDING = "pending"
    const val UPLOADED = "uploaded"
    const val AWAITING_VALIDATION = "awaiting_validation"
    const val FAILED_PERMANENT = "failed_permanent"
    const val RETRY = "retry"

    fun normalized(status: String?): String {
        return when (status) {
            UPLOADED -> UPLOADED
            AWAITING_VALIDATION -> AWAITING_VALIDATION
            FAILED_PERMANENT -> FAILED_PERMANENT
            RETRY -> RETRY
            else -> PENDING
        }
    }

    fun shouldUpload(status: String?): Boolean {
        return normalized(status) == PENDING || normalized(status) == RETRY
    }

    fun countsAsUploaded(status: String?): Boolean {
        return normalized(status) == UPLOADED || normalized(status) == AWAITING_VALIDATION
    }

    fun countsAsFinished(status: String?): Boolean {
        return countsAsUploaded(status) || normalized(status) == FAILED_PERMANENT
    }
}

data class SignalQuestUploadManifest(
    val uploadId: String,
    val siteId: String,
    val operator: String,
    val description: String,
    val createdAtMillis: Long,
    val files: List<SignalQuestUploadFile>,
    val stripExifBeforeUpload: Boolean = true,
    val anfrCode: String? = null,
    val nationalSiteCode: String? = null,
    val sourceCode: String? = null,
    // Adresse postale du site (issue de la base ANFR), affichee dans la notification d'envoi.
    val address: String? = null
)

object SignalQuestUploadManifestCodec {
    private val gson = Gson()

    fun encode(manifest: SignalQuestUploadManifest): String = gson.toJson(manifest)

    fun decode(json: String): SignalQuestUploadManifest {
        return gson.fromJson(json, SignalQuestUploadManifest::class.java)
    }
}

// Photo telle que l'ecran d'envoi la remet a la file : son URI et la rotation que l'utilisateur a
// appliquee dans l'apercu. Les deux voyagent ensemble pour qu'aucun appelant ne puisse desynchroniser
// une liste de rotations d'une liste d'URI.
data class SignalQuestUploadSource(
    val uriString: String,
    val userRotationDegrees: Int = 0
)

// Cible d'un envoi : un operateur SignalQuest et les azimuts de SA station sur le support. Les deux
// voyagent ensemble dans un seul parametre de navigation pour qu'aucun appelant ne puisse
// desynchroniser une liste d'operateurs d'une liste d'azimuts : l'ecran de confirmation dessine un
// azimut par operateur cible.
data class SignalQuestUploadTarget(
    val operator: String,
    val azimuts: String = ""
)

object SignalQuestUploadTargets {
    private const val TARGET_SEPARATOR = '|'
    private const val FIELD_SEPARATOR = ':'
    private const val AZIMUT_SEPARATOR = ','
    // Les azimuts ANFR sont separes par des virgules : on les transporte avec un point-virgule pour
    // que la valeur reste lisible dans une route et survive a un decodage d'URL supplementaire.
    private const val ROUTE_AZIMUT_SEPARATOR = ';'

    fun encode(targets: List<SignalQuestUploadTarget>): String {
        return normalize(targets).joinToString(TARGET_SEPARATOR.toString()) { target ->
            val azimuts = target.azimuts.replace(AZIMUT_SEPARATOR, ROUTE_AZIMUT_SEPARATOR)
            if (azimuts.isBlank()) target.operator else "${target.operator}$FIELD_SEPARATOR$azimuts"
        }
    }

    fun decode(raw: String?): List<SignalQuestUploadTarget> {
        val entries = raw.orEmpty()
            .split(TARGET_SEPARATOR)
            .map { entry ->
                SignalQuestUploadTarget(
                    operator = entry.substringBefore(FIELD_SEPARATOR),
                    azimuts = entry.substringAfter(FIELD_SEPARATOR, missingDelimiterValue = "")
                        .replace(ROUTE_AZIMUT_SEPARATOR, AZIMUT_SEPARATOR)
                )
            }
        return normalize(entries)
    }

    // Deux cibles identiques enverraient deux fois la meme photo au meme operateur : on ne garde
    // qu'une occurrence. Les separateurs sont retires des valeurs pour que l'aller-retour soit sur.
    private fun normalize(targets: List<SignalQuestUploadTarget>): List<SignalQuestUploadTarget> {
        return targets
            .map { target ->
                SignalQuestUploadTarget(
                    operator = target.operator.filterNot(::isSeparator).trim(),
                    azimuts = target.azimuts.filterNot(::isSeparator).trim()
                )
            }
            .filter { it.operator.isNotBlank() }
            .distinctBy { it.operator.uppercase(Locale.US) }
    }

    private fun isSeparator(character: Char): Boolean {
        return character == TARGET_SEPARATOR || character == FIELD_SEPARATOR
    }

    // Un operateur peut avoir plusieurs stations sur un meme pylone, et deux operateurs locaux
    // peuvent viser la meme cible SignalQuest (SRR et SFR, Free Caraibe et Free) : leurs azimuts se
    // rejoignent alors sur une seule cible. Meme forme que la base (degres separes par des virgules,
    // dedoublonnes et ranges) pour que l'affichage ne trace pas deux fois le meme trait.
    fun mergeAzimuts(vararg values: String?): String {
        return values
            .asSequence()
            .filterNotNull()
            .flatMap { it.split(AZIMUT_SEPARATOR).asSequence() }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedBy { it.toIntOrNull() ?: 999 }
            .joinToString(AZIMUT_SEPARATOR.toString())
    }
}

object SignalQuestUploadDraftStore {
    private val drafts = ConcurrentHashMap<String, List<String>>()

    fun put(uriStrings: List<String>): String {
        val draftId = UUID.randomUUID().toString()
        drafts[draftId] = uriStrings
        return draftId
    }

    fun take(draftId: String): List<String> {
        return drafts.remove(draftId).orEmpty()
    }

    fun peek(draftId: String): List<String> {
        return drafts[draftId].orEmpty()
    }

    fun discard(draftId: String) {
        drafts.remove(draftId)
    }
}

class SignalQuestUploadQueueException(message: String, cause: Throwable? = null) : Exception(message, cause)
class SignalQuestInvalidPhotoException(message: String, cause: Throwable? = null) : Exception(message, cause)

data class CancelledUploadSummary(
    val uploadedCount: Int,
    val totalCount: Int
)

object SignalQuestUploadQueue {
    const val INPUT_UPLOAD_ID = "uploadId"

    private val gson = Gson()
    private const val UPLOAD_DIR_NAME = "sq_upload"
    private const val CAMERA_DIR_NAME = "sq_camera"
    private const val PUBLIC_CAMERA_DIR_NAME = "Camera"
    private const val PUBLIC_FALLBACK_PHOTOS_DIR_NAME = "GeoTower Photos"
    private const val MANIFEST_FILE_NAME = "manifest.json"
    private const val CANCELLED_MARKER_FILE_NAME = "cancelled.flag"
    private const val STALE_CACHE_MAX_AGE_MS = 48L * 60L * 60L * 1000L
    private val exifAttributeTags: List<String> by lazy { discoverExifAttributeTags() }
    private val transferableExifAttributeTags: Set<String> by lazy {
        exifAttributeTags.filterNot { tag -> tag in nonTransferableExifTags }.toSet()
    }
    private val nonTransferableExifTags = setOf(
        // Orientation et dimensions sont reecrites d'apres l'image reellement encodee : la photo
        // envoyee est deja droite (et parfois redimensionnee), recopier celles de la source la
        // ferait pivoter une seconde fois.
        ExifInterface.TAG_ORIENTATION,
        // "ThumbnailOrientation" correspond a ExifInterface.TAG_THUMBNAIL_ORIENTATION (@RestrictTo)
        "ThumbnailOrientation",
        ExifInterface.TAG_IMAGE_WIDTH,
        ExifInterface.TAG_IMAGE_LENGTH,
        ExifInterface.TAG_PIXEL_X_DIMENSION,
        ExifInterface.TAG_PIXEL_Y_DIMENSION,
        ExifInterface.TAG_STRIP_OFFSETS,
        ExifInterface.TAG_STRIP_BYTE_COUNTS,
        ExifInterface.TAG_JPEG_INTERCHANGE_FORMAT,
        ExifInterface.TAG_JPEG_INTERCHANGE_FORMAT_LENGTH,
        ExifInterface.TAG_ORF_THUMBNAIL_IMAGE,
        ExifInterface.TAG_ORF_PREVIEW_IMAGE_START,
        ExifInterface.TAG_ORF_PREVIEW_IMAGE_LENGTH,
        ExifInterface.TAG_RW2_JPG_FROM_RAW
    )

    fun createCameraUri(context: Context): Uri {
        cleanupStaleFiles(context)
        return createCacheCameraUri(context)
    }

    fun completeCameraCapture(context: Context, uri: Uri, success: Boolean) {
        if (success) {
            if (isMediaStoreUri(uri)) {
                publishPendingMediaStoreImage(context, uri)
            } else {
                publishCachedCameraImage(context, uri)
            }
        } else {
            deleteCameraCapture(context, uri)
        }
    }

    @Throws(SignalQuestUploadQueueException::class)
    fun createUpload(
        context: Context,
        siteId: String,
        operator: String,
        description: String,
        sources: List<SignalQuestUploadSource>,
        stripExifBeforeUpload: Boolean = true,
        address: String? = null
    ): SignalQuestUploadManifest {
        cleanupStaleFiles(context)

        val normalizedSiteId = siteId.trim()
        if (normalizedSiteId.isBlank()) {
            throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_invalid_site))
        }
        if (sources.isEmpty()) {
            throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_photo_required))
        }
        // Pas de limite de nombre cote app : le serveur recoit et traite les photos une par une.
        val signalQuestOperator = SignalQuestOperators.operatorParamFor(operator)
            ?: throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_unsupported_operator))
        val prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
        if (!CommunityDataPreferences.isSignalQuestPhotosEnabled(prefs, operator)) {
            throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_upload_disabled_for_operator))
        }

        val uploadId = UUID.randomUUID().toString()
        val createdAtMillis = System.currentTimeMillis()
        val uploadDir = uploadDir(context, uploadId).apply { mkdirs() }
        val files = mutableListOf<SignalQuestUploadFile>()

        try {
            sources.forEachIndexed { index, source ->
                val uri = Uri.parse(source.uriString)
                val userRotationDegrees = SignalQuestUploadRules
                    .normalizeUserRotationDegrees(source.userRotationDegrees)
                val mimeType = resolveMimeType(context, uri)
                if (!SignalQuestUploadRules.isAcceptedMimeType(mimeType)) {
                    throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_unsupported_photo_format))
                }

                val sourceSize = querySourceSize(context, uri)
                if (sourceSize != null && sourceSize > SignalQuestUploadRules.MAX_SOURCE_BYTES) {
                    throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_photo_too_large))
                }

                val extension = extensionForMimeType(mimeType!!)
                val targetFile = File.createTempFile("source_${index}_", ".$extension", uploadDir)
                val copiedBytes = copyUriToInternalFile(context, uri, targetFile)
                if (!SignalQuestUploadRules.isAcceptedSourceSize(copiedBytes)) {
                    targetFile.delete()
                    throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_photo_too_large))
                }

                val historyEntryId = ExternalPhotoUploadHistoryStore.addPendingPhoto(
                    context = context,
                    uploadId = uploadId,
                    sourceName = ExternalPhotoUploadHistoryStore.SOURCE_SIGNALQUEST,
                    supportId = normalizedSiteId,
                    operator = signalQuestOperator,
                    createdAtMillis = createdAtMillis,
                    sourceFile = targetFile,
                    stripExifBeforeUpload = stripExifBeforeUpload,
                    userRotationDegrees = userRotationDegrees
                )

                files += SignalQuestUploadFile(
                    sourceFileName = targetFile.name,
                    sourceMimeType = mimeType.lowercase(Locale.US),
                    sourceSizeBytes = copiedBytes,
                    userRotationDegrees = userRotationDegrees,
                    historyEntryId = historyEntryId
                )
            }

            val operatorRegion = fr.geotower.utils.OperatorColors.keyFor(operator)
                ?.let { fr.geotower.utils.OperatorColors.specForKey(it)?.region }
            val isCanadaSite = normalizedSiteId.startsWith("CA-", ignoreCase = true) ||
                operatorRegion == fr.geotower.utils.OperatorRegion.CANADA
            val manifest = SignalQuestUploadManifest(
                uploadId = uploadId,
                siteId = normalizedSiteId,
                operator = signalQuestOperator,
                description = description,
                createdAtMillis = createdAtMillis,
                files = files,
                anfrCode = null,
                nationalSiteCode = if (isCanadaSite) normalizedSiteId else null,
                sourceCode = if (isCanadaSite) "ISED" else null,
                stripExifBeforeUpload = stripExifBeforeUpload,
                address = address?.trim()?.takeIf { it.isNotBlank() }
            )
            manifestFile(uploadDir).writeText(SignalQuestUploadManifestCodec.encode(manifest))
            return manifest
        } catch (e: SignalQuestUploadQueueException) {
            ExternalPhotoUploadHistoryStore.removeUpload(context, uploadId)
            deleteInsideRoot(uploadRoot(context), uploadDir)
            throw e
        } catch (e: Exception) {
            ExternalPhotoUploadHistoryStore.removeUpload(context, uploadId)
            deleteInsideRoot(uploadRoot(context), uploadDir)
            throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_prepare_photos_failed), e)
        }
    }

    @Throws(SignalQuestUploadQueueException::class)
    fun loadManifest(context: Context, uploadId: String): SignalQuestUploadManifest {
        val uploadDir = uploadDir(context, uploadId)
        val file = manifestFile(uploadDir)
        if (!file.isFile) {
            throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_manifest_missing))
        }
        return try {
            SignalQuestUploadManifestCodec.decode(file.readText())
        } catch (e: Exception) {
            throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_manifest_invalid), e)
        }
    }

    @Synchronized
    fun saveManifest(context: Context, manifest: SignalQuestUploadManifest) {
        val uploadDir = uploadDir(context, manifest.uploadId).apply { mkdirs() }
        manifestFile(uploadDir).writeText(SignalQuestUploadManifestCodec.encode(manifest))
    }

    fun filesInUploadOrder(files: List<SignalQuestUploadFile>): List<SignalQuestUploadFile> {
        return files.asReversed()
    }

    @Synchronized
    fun updateFileResult(
        context: Context,
        manifest: SignalQuestUploadManifest,
        uploadFile: SignalQuestUploadFile,
        status: String,
        remotePhotoId: String? = null,
        remoteImageUrl: String? = null,
        remoteUploadedAt: String? = null
    ): SignalQuestUploadManifest {
        val nextFiles = manifest.files.map { file ->
            if (file.sourceFileName == uploadFile.sourceFileName) {
                file.copy(
                    status = SignalQuestUploadFileStatus.normalized(status),
                    remotePhotoId = remotePhotoId ?: file.remotePhotoId,
                    remoteImageUrl = remoteImageUrl ?: file.remoteImageUrl,
                    remoteUploadedAt = remoteUploadedAt ?: file.remoteUploadedAt
                )
            } else {
                file
            }
        }
        val nextManifest = manifest.copy(files = nextFiles)
        saveManifest(context, nextManifest)
        return nextManifest
    }

    fun sourceFile(context: Context, uploadId: String, uploadFile: SignalQuestUploadFile): File {
        return File(uploadDir(context, uploadId), uploadFile.sourceFileName)
    }

    fun cleanupUpload(context: Context, uploadId: String) {
        deleteInsideRoot(uploadRoot(context), File(uploadRoot(context), uploadId))
        deleteInsideRoot(legacyCacheUploadRoot(context), File(legacyCacheUploadRoot(context), uploadId))
    }

    // Marque un envoi individuel comme annule sans supprimer son dossier immediatement :
    // le worker s'arretera proprement et retournera Result.success(cancelled=true) afin de
    // ne pas annuler les envois suivants chaines par APPEND_OR_REPLACE dans WorkManager.
    @Synchronized
    fun markUploadCancelled(context: Context, uploadId: String): Boolean {
        if (uploadId.isBlank()) return false
        val dir = uploadDir(context, uploadId)
        if (!dir.isDirectory) return false
        val marker = cancelledMarkerFile(dir)
        runCatching {
            if (!marker.exists()) marker.createNewFile()
        }
        ExternalPhotoUploadHistoryStore.markPendingEntriesCancelledForUpload(context, uploadId)
        return true
    }

    fun isUploadCancelled(context: Context, uploadId: String): Boolean {
        if (uploadId.isBlank()) return false
        return cancelledMarkerFile(uploadDir(context, uploadId)).isFile
    }

    // Finalise un upload annule par l'utilisateur : les photos pas encore envoyees passent en
    // « annulee » dans l'historique et le dossier de travail est supprime. Le manifeste sert de
    // verrou d'idempotence : une fois le dossier supprime, les appels suivants retournent null
    // (l'annulation peut etre traitee en parallele par le worker et par l'overlay UI).
    @Synchronized
    fun finalizeCancelledUpload(context: Context, uploadId: String): CancelledUploadSummary? {
        if (uploadId.isBlank()) return null
        val manifest = runCatching { loadManifest(context, uploadId) }.getOrNull()
        if (manifest == null) {
            // Même si le manifeste a disparu, on nettoie les entrées encore bloquées « En cours ».
            ExternalPhotoUploadHistoryStore.markPendingEntriesCancelledForUpload(context, uploadId)
            cleanupUpload(context, uploadId)
            return null
        }

        manifest.files.forEach { uploadFile ->
            if (SignalQuestUploadFileStatus.shouldUpload(uploadFile.status)) {
                ExternalPhotoUploadHistoryStore.updateUploadResult(
                    context = context,
                    entryId = uploadFile.historyEntryId,
                    status = ExternalPhotoUploadHistoryStore.STATUS_CANCELLED
                )
            }
        }
        // Filet de sécurité si une ligne de l'historique est restée en pending/retry malgré le manifeste.
        ExternalPhotoUploadHistoryStore.markPendingEntriesCancelledForUpload(context, uploadId)
        cleanupUpload(context, uploadId)

        return CancelledUploadSummary(
            uploadedCount = manifest.files.count { SignalQuestUploadFileStatus.countsAsUploaded(it.status) },
            totalCount = manifest.files.size
        )
    }

    fun cleanupStaleFiles(context: Context, maxAgeMillis: Long = STALE_CACHE_MAX_AGE_MS) {
        cleanupOldUploadChildren(uploadRoot(context), maxAgeMillis)
        cleanupOldUploadChildren(legacyCacheUploadRoot(context), maxAgeMillis)
        cleanupOldChildren(cameraRoot(context), maxAgeMillis)
    }

    fun exifMetadataJsonForUpload(
        context: Context,
        manifest: SignalQuestUploadManifest,
        uploadFile: SignalQuestUploadFile
    ): String? {
        if (manifest.stripExifBeforeUpload) return null

        val source = sourceFile(context, manifest.uploadId, uploadFile)
        if (!source.isFile) return null

        return runCatching {
            readExifAttributes(source)
                .takeIf { it.isNotEmpty() }
                // Les pixels envoyes sont toujours droits : annoncer l'orientation d'origine
                // inviterait le destinataire a pivoter la photo une seconde fois.
                ?.plus(ExifInterface.TAG_ORIENTATION to ExifInterface.ORIENTATION_NORMAL.toString())
                ?.let { attributes -> gson.toJson(attributes) }
        }.getOrNull()
    }

    @Throws(SignalQuestInvalidPhotoException::class)
    fun prepareJpegForUpload(context: Context, manifest: SignalQuestUploadManifest, uploadFile: SignalQuestUploadFile): File {
        if (!SignalQuestUploadRules.isAcceptedMimeType(uploadFile.sourceMimeType)) {
            throw SignalQuestInvalidPhotoException(context.getString(R.string.signalquest_mime_refused))
        }

        val source = sourceFile(context, manifest.uploadId, uploadFile)
        if (!source.isFile || !SignalQuestUploadRules.isAcceptedSourceSize(source.length())) {
            throw SignalQuestInvalidPhotoException(context.getString(R.string.signalquest_invalid_source_file))
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw SignalQuestInvalidPhotoException(context.getString(R.string.signalquest_unreadable_image))
        }

        val sourceOrientation = readExifOrientation(source)
        val userRotation = SignalQuestUploadRules.normalizeUserRotationDegrees(uploadFile.userRotationDegrees)

        // Chemin sans aucune perte : JPEG d'origine qui tient deja sous la limite serveur et dont
        // on conserve les metadonnees. Reserve aux photos deja droites : si l'orientation vit dans
        // l'EXIF, elle disparait au reencodage du destinataire et la photo s'affiche couchee. Une
        // rotation choisie a la main disqualifie aussi ce raccourci : elle n'existe nulle part dans
        // le fichier source.
        if (
            !manifest.stripExifBeforeUpload &&
            !SignalQuestUploadRules.needsRotationBaking(sourceOrientation, userRotation) &&
            canUploadOriginalJpeg(uploadFile, source, bounds)
        ) {
            return source
        }

        val uploadDir = uploadDir(context, manifest.uploadId)
        val preparedFile = File(uploadDir, "prepared_${source.nameWithoutExtension}.jpg")
        if (preparedFile.isFile) preparedFile.delete()

        var bitmap: Bitmap? = null
        try {
            // Pleine resolution + ARGB_8888 : on ne sous-echantillonne que pour respecter les
            // limites serveur (10000 px / 50 Mpx), sinon l'envoi serait refuse (HTTP 413).
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = SignalQuestUploadRules.calculateInSampleSize(bounds.outWidth, bounds.outHeight)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            var working = BitmapFactory.decodeFile(source.absolutePath, decodeOptions)
                ?: throw SignalQuestInvalidPhotoException(context.getString(R.string.signalquest_unreadable_image))
            bitmap = working

            // L'orientation est toujours gravee dans les pixels, EXIF conserve ou non : le tag ne
            // survit pas au traitement du destinataire, la photo partirait couchee. La rotation
            // manuelle vient par-dessus, dans la meme matrice : deux createBitmap successifs
            // doubleraient le pic memoire sur une photo pleine resolution.
            val oriented = applyOrientation(sourceOrientation, userRotation, working)
            if (oriented !== working) {
                working.recycle()
                working = oriented
                bitmap = oriented
            }

            val clamped = scaleToMaxDimension(working, SignalQuestUploadRules.MAX_DIMENSION_PX)
            if (clamped !== working) {
                working.recycle()
                working = clamped
                bitmap = clamped
            }

            val encoded = working
            encodeWithinBudget(context, encoded, preparedFile) {
                if (!manifest.stripExifBeforeUpload) {
                    copyExifAttributes(source, preparedFile, encoded.width, encoded.height)
                }
            }
            return preparedFile
        } catch (e: SignalQuestInvalidPhotoException) {
            preparedFile.delete()
            throw e
        } catch (e: OutOfMemoryError) {
            preparedFile.delete()
            throw SignalQuestInvalidPhotoException(context.getString(R.string.signalquest_image_too_large_prepare), e)
        } catch (e: Exception) {
            preparedFile.delete()
            throw SignalQuestInvalidPhotoException(context.getString(R.string.signalquest_image_prepare_failed), e)
        } finally {
            bitmap?.recycle()
        }
    }

    // Stockage persistant non sauvegardé (noBackupFilesDir) pour que Android n'évince jamais
    // une photo en attente d'envoi comme il peut le faire avec cacheDir sous pression disque.
    private fun uploadRoot(context: Context): File = File(context.noBackupFilesDir, UPLOAD_DIR_NAME)

    private fun legacyCacheUploadRoot(context: Context): File = File(context.cacheDir, UPLOAD_DIR_NAME)

    private fun cameraRoot(context: Context): File = File(context.cacheDir, CAMERA_DIR_NAME)

    private fun uploadDir(context: Context, uploadId: String): File {
        val persistentDir = File(uploadRoot(context), uploadId)
        if (persistentDir.exists()) return persistentDir
        val legacyDir = File(legacyCacheUploadRoot(context), uploadId)
        return if (legacyDir.exists()) legacyDir else persistentDir
    }

    private fun manifestFile(uploadDir: File): File = File(uploadDir, MANIFEST_FILE_NAME)

    private fun cancelledMarkerFile(uploadDir: File): File = File(uploadDir, CANCELLED_MARKER_FILE_NAME)

    private fun createCacheCameraUri(context: Context): Uri {
        val cameraDir = cameraRoot(context).apply { mkdirs() }
        val tempFile = File.createTempFile("sq_camera_", ".jpg", cameraDir)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
    }

    private fun createPublicCameraUri(context: Context): Uri? {
        val displayName = createCameraDisplayName()
        val publicDirName = publicPhotoDirectoryName()
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.DATE_TAKEN, System.currentTimeMillis())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, publicPhotoRelativePath(publicDirName))
                put(MediaStore.Images.Media.IS_PENDING, 1)
            } else {
                val photoDir = publicPhotoDirectory(publicDirName)
                if (publicDirName != PUBLIC_CAMERA_DIR_NAME) {
                    photoDir.mkdirs()
                }
                put(MediaStore.Images.Media.DATA, File(photoDir, displayName).absolutePath)
            }
        }

        return runCatching {
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        }.getOrNull()
    }

    private fun publishPendingMediaStoreImage(context: Context, uri: Uri) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.IS_PENDING, 0)
        }
        runCatching {
            context.contentResolver.update(uri, values, null, null)
        }
    }

    private fun publishCachedCameraImage(context: Context, sourceUri: Uri) {
        val targetUri = createPublicCameraUri(context) ?: return
        runCatching {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                context.contentResolver.openOutputStream(targetUri, "w")?.use { output ->
                    input.copyTo(output)
                } ?: throw IOException("Destination camera inaccessible.")
            } ?: throw IOException("Photo camera inaccessible.")

            publishPendingMediaStoreImage(context, targetUri)
        }.onFailure {
            deleteCameraCapture(context, targetUri)
        }
    }

    private fun deleteCameraCapture(context: Context, uri: Uri) {
        runCatching {
            context.contentResolver.delete(uri, null, null)
        }
    }

    private fun isMediaStoreUri(uri: Uri): Boolean {
        return uri.scheme == "content" && uri.authority == MediaStore.AUTHORITY
    }

    private fun publicPhotoDirectoryName(): String {
        return if (publicPhotoDirectory(PUBLIC_CAMERA_DIR_NAME).isDirectory) {
            PUBLIC_CAMERA_DIR_NAME
        } else {
            PUBLIC_FALLBACK_PHOTOS_DIR_NAME
        }
    }

    private fun publicPhotoDirectory(dirName: String): File {
        return File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
            dirName
        )
    }

    private fun publicPhotoRelativePath(dirName: String): String {
        return "${Environment.DIRECTORY_DCIM}${File.separator}$dirName"
    }

    private fun createCameraDisplayName(): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return "GeoTower_$timestamp.jpg"
    }

    private fun resolveMimeType(context: Context, uri: Uri): String? {
        val resolverMime = normalizeMimeType(context.contentResolver.getType(uri))
        if (SignalQuestUploadRules.isAcceptedMimeType(resolverMime)) return resolverMime

        val extension = resolveFileExtension(context, uri)
        val extensionMimeType = mimeTypeForExtension(extension)
        if (extensionMimeType != null && (resolverMime == null || isGenericMimeType(resolverMime))) {
            return extensionMimeType
        }
        return resolverMime ?: extensionMimeType
    }

    private fun normalizeMimeType(mimeType: String?): String? {
        return when (val normalized = mimeType?.lowercase(Locale.US)) {
            "image/jpg" -> "image/jpeg"
            else -> normalized
        }
    }

    private fun isGenericMimeType(mimeType: String): Boolean {
        return mimeType == "application/octet-stream" || mimeType == "image/*" || mimeType == "*/*"
    }

    private fun resolveFileExtension(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst() && !cursor.isNull(nameIndex)) {
                val displayName = cursor.getString(nameIndex)
                val displayExtension = displayName.substringAfterLast('.', missingDelimiterValue = "")
                    .lowercase(Locale.US)
                    .takeIf { it.isNotBlank() }
                if (displayExtension != null) return displayExtension
            }
        }

        return MimeTypeMap.getFileExtensionFromUrl(uri.toString())?.lowercase(Locale.US)
    }

    private fun mimeTypeForExtension(extension: String?): String? {
        return when (extension) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "heic" -> "image/heic"
            "heif" -> "image/heif"
            "webp" -> "image/webp"
            else -> extension?.let { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }
        }
    }

    private fun extensionForMimeType(mimeType: String): String {
        return when (mimeType.lowercase(Locale.US)) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/heic" -> "heic"
            "image/heif" -> "heif"
            "image/webp" -> "webp"
            else -> "img"
        }
    }

    private fun querySourceSize(context: Context, uri: Uri): Long? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (sizeIndex >= 0 && cursor.moveToFirst() && !cursor.isNull(sizeIndex)) {
                return cursor.getLong(sizeIndex)
            }
        }

        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { descriptor ->
            if (descriptor.length > 0L) return descriptor.length
        }

        if (uri.scheme == "file") {
            val path = uri.path
            if (path != null) return File(path).length()
        }

        return null
    }

    private fun resolveOriginalMediaUri(context: Context, uri: Uri): Uri {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return uri
        return runCatching {
            MediaStore.setRequireOriginal(uri)
        }.getOrDefault(uri)
    }

    @Throws(IOException::class, SignalQuestUploadQueueException::class)
    private fun copyUriToInternalFile(context: Context, uri: Uri, targetFile: File): Long {
        val effectiveUri = resolveOriginalMediaUri(context, uri)
        val input = runCatching {
            context.contentResolver.openInputStream(effectiveUri)
        }.getOrNull() ?: if (effectiveUri != uri) {
            context.contentResolver.openInputStream(uri)
        } else {
            null
        } ?: throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_photo_inaccessible))

        var copiedBytes = 0L
        input.use { source ->
            FileOutputStream(targetFile).use { target ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val read = source.read(buffer)
                    if (read == -1) break
                    copiedBytes += read
                    if (copiedBytes > SignalQuestUploadRules.MAX_SOURCE_BYTES) {
                        throw SignalQuestUploadQueueException(context.getString(R.string.signalquest_photo_too_large))
                    }
                    target.write(buffer, 0, read)
                }
            }
        }
        return copiedBytes
    }

    // Un JPEG d'origine est envoyable tel quel (octets bruts, zero perte) tant qu'il respecte TOUS
    // les plafonds serveur : taille <= 20 Mo, plus grand cote <= 10000 px et <= 50 Mpx. Au-dela, le
    // serveur le refuserait (HTTP 413) : on bascule alors sur un reencodage qui le ramene dans les
    // clous. La resolution n'est donc bornee que par la limite serveur, jamais en dessous.
    private fun canUploadOriginalJpeg(
        uploadFile: SignalQuestUploadFile,
        source: File,
        bounds: BitmapFactory.Options
    ): Boolean {
        return uploadFile.sourceMimeType.equals("image/jpeg", ignoreCase = true) &&
            source.length() in 1..SignalQuestUploadRules.MAX_OUTPUT_BYTES &&
            max(bounds.outWidth, bounds.outHeight) <= SignalQuestUploadRules.MAX_DIMENSION_PX &&
            bounds.outWidth.toLong() * bounds.outHeight.toLong() <= SignalQuestUploadRules.MAX_OUTPUT_PIXELS
    }

    private fun readExifOrientation(source: File): Int {
        return runCatching {
            ExifInterface(source.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun applyOrientation(orientation: Int, userRotationDegrees: Int, bitmap: Bitmap): Bitmap {
        val matrix = orientationMatrix(orientation, userRotationDegrees)
        if (matrix.isIdentity) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    // L'utilisateur pivote ce qu'il voit dans l'apercu, c'est-a-dire la photo deja redressee par son
    // EXIF : sa rotation se compose donc APRES celle du tag (postRotate), jamais avant.
    private fun orientationMatrix(orientation: Int, userRotationDegrees: Int): Matrix {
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
        return matrix
    }

    private fun scaleToMaxDimension(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val largestSide = max(bitmap.width, bitmap.height)
        if (largestSide <= maxDimension) return bitmap

        val ratio = maxDimension.toFloat() / largestSide.toFloat()
        val targetWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    // Recompresse au plus pres de la limite serveur : on garde la meilleure qualite qui tient sous
    // MAX_OUTPUT_BYTES. Si la qualite 100 passe deja, on l'utilise (reencodage visuellement neutre).
    @Throws(SignalQuestInvalidPhotoException::class)
    private fun encodeWithinBudget(context: Context, bitmap: Bitmap, targetFile: File, afterWrite: () -> Unit) {
        var quality = highestQualityWithinBudget(bitmap, SignalQuestUploadRules.MAX_OUTPUT_BYTES)
        while (quality >= SignalQuestUploadRules.MIN_JPEG_QUALITY) {
            FileOutputStream(targetFile).use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)) {
                    throw SignalQuestInvalidPhotoException(context.getString(R.string.signalquest_jpeg_compression_failed))
                }
            }

            // afterWrite() peut reinjecter l'EXIF : on revalide la taille finale du fichier ecrit.
            afterWrite()
            if (targetFile.length() in 1..SignalQuestUploadRules.MAX_OUTPUT_BYTES) {
                return
            }
            quality -= 4
        }
        targetFile.delete()
        throw SignalQuestInvalidPhotoException(context.getString(R.string.signalquest_compressed_photo_too_large))
    }

    // Recherche dichotomique de la qualite JPEG la plus haute dont la taille reste <= maxBytes.
    private fun highestQualityWithinBudget(bitmap: Bitmap, maxBytes: Long): Int {
        if (compressedSize(bitmap, SignalQuestUploadRules.MAX_JPEG_QUALITY) <= maxBytes) {
            return SignalQuestUploadRules.MAX_JPEG_QUALITY
        }
        var low = SignalQuestUploadRules.MIN_JPEG_QUALITY
        var high = SignalQuestUploadRules.MAX_JPEG_QUALITY - 1
        var best = SignalQuestUploadRules.MIN_JPEG_QUALITY
        while (low <= high) {
            val mid = (low + high) / 2
            if (compressedSize(bitmap, mid) <= maxBytes) {
                best = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return best
    }

    private fun compressedSize(bitmap: Bitmap, quality: Int): Long {
        ByteArrayOutputStream().use { buffer ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, buffer)
            return buffer.size().toLong()
        }
    }

    @Throws(IOException::class)
    private fun copyExifAttributes(source: File, target: File, targetWidth: Int, targetHeight: Int) {
        val targetExif = ExifInterface(target.absolutePath)
        var hasCopiedAttribute = false

        readExifAttributes(source)
            .filterKeys { tag -> tag in transferableExifAttributeTags }
            .forEach { (tag, value) ->
                targetExif.setAttribute(tag, value)
                hasCopiedAttribute = true
            }

        if (!hasCopiedAttribute) return

        // Le fichier ecrit contient des pixels deja droits, aux dimensions de l'image encodee :
        // on decrit celle-ci, pas la source.
        targetExif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
        targetExif.setAttribute(ExifInterface.TAG_IMAGE_WIDTH, targetWidth.toString())
        targetExif.setAttribute(ExifInterface.TAG_IMAGE_LENGTH, targetHeight.toString())
        targetExif.setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, targetWidth.toString())
        targetExif.setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, targetHeight.toString())
        targetExif.saveAttributes()
    }

    private fun readExifAttributes(source: File): Map<String, String> {
        val sourceExif = ExifInterface(source.absolutePath)
        return exifAttributeTags
            .mapNotNull { tag -> sourceExif.getAttribute(tag)?.let { value -> tag to value } }
            .toMap()
    }

    private fun discoverExifAttributeTags(): List<String> {
        return ExifInterface::class.java.fields
            .asSequence()
            .filter { field ->
                Modifier.isStatic(field.modifiers) &&
                    field.type == String::class.java &&
                    field.name.startsWith("TAG_")
            }
            .mapNotNull { field -> runCatching { field.get(null) as? String }.getOrNull() }
            .distinct()
            .toList()
    }

    private fun cleanupOldChildren(root: File, maxAgeMillis: Long) {
        if (!root.exists()) return
        val cutoff = System.currentTimeMillis() - maxAgeMillis
        root.listFiles().orEmpty().forEach { child ->
            if (child.lastModified() < cutoff) {
                deleteInsideRoot(root, child)
            }
        }
    }

    private fun cleanupOldUploadChildren(root: File, maxAgeMillis: Long) {
        if (!root.exists()) return
        val cutoff = System.currentTimeMillis() - maxAgeMillis
        root.listFiles().orEmpty().forEach { child ->
            if (child.lastModified() < cutoff && !hasUploadWaitingForRetry(child)) {
                deleteInsideRoot(root, child)
            }
        }
    }

    private fun hasUploadWaitingForRetry(uploadDir: File): Boolean {
        val file = manifestFile(uploadDir)
        if (!file.isFile) return false
        return runCatching {
            SignalQuestUploadManifestCodec.decode(file.readText())
                .files
                .any { uploadFile -> SignalQuestUploadFileStatus.shouldUpload(uploadFile.status) }
        }.getOrDefault(false)
    }

    private fun deleteInsideRoot(root: File, target: File) {
        runCatching {
            val canonicalRoot = root.canonicalFile
            val canonicalTarget = target.canonicalFile
            val rootPath = canonicalRoot.path
            val targetPath = canonicalTarget.path
            if (targetPath == rootPath || targetPath.startsWith(rootPath + File.separator)) {
                canonicalTarget.deleteRecursively()
            }
        }
    }
}
