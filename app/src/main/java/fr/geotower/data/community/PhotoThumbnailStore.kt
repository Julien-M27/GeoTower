package fr.geotower.data.community

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import fr.geotower.data.api.RetrofitClient
import fr.geotower.utils.SafeFilePaths
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Stockage local compact des miniatures associées aux photos favorites et signalées, ainsi que
 * construction du lien profond GeoTower ouvrant le site correspondant.
 *
 * Les miniatures sont volontairement petites (JPEG 144 px, qualité 42, RGB_565) — mêmes règles que
 * [fr.geotower.data.upload.ExternalPhotoUploadHistoryStore] — pour rester légères dans le cache
 * local comme dans le fichier JSON de sauvegarde.
 */
object PhotoThumbnailStore {
    const val CATEGORY_FAVORITES = "favorite_photo_thumbs"
    const val CATEGORY_REPORTS = "photo_report_thumbs"

    private const val THUMB_MAX_DIMENSION_PX = 144
    private const val THUMB_QUALITY = 42
    private const val MAX_DOWNLOAD_BYTES = 10L * 1024L * 1024L
    private const val MAX_IMPORT_THUMB_BYTES = 5 * 1024 * 1024

    /**
     * Lien profond GeoTower ouvrant la fiche support correspondante, avec filtre opérateur optionnel.
     * Utilise le même schéma que les notifications, le widget et les partages QR de l'application.
     */
    fun siteDeepLink(siteId: String, operatorKey: String? = null): String? {
        val cleanSiteId = siteId.trim()
        if (cleanSiteId.isEmpty()) return null
        val encodedSite = Uri.encode(cleanSiteId)
        val cleanOp = operatorKey?.trim()?.takeIf { it.isNotEmpty() }
        return if (cleanOp != null) {
            "geotower://support/$encodedSite?operator=${Uri.encode(cleanOp)}"
        } else {
            "geotower://support/$encodedSite"
        }
    }

    /** Identifiant de fichier stable et sûr pour une photo favorite. */
    fun favoriteKey(siteId: String, bucketId: String, photoId: String): String =
        stableHashKey("${siteId.trim()}|${bucketId.trim()}|${photoId.trim()}")

    /** Identifiant de fichier stable et sûr pour un signalement de photo. */
    fun reportKey(reportId: String): String =
        SafeFilePaths.safeFileId(reportId.trim()) ?: stableHashKey(reportId.trim())

    fun thumbnailFile(context: Context, category: String, key: String): File? {
        val safeKey = SafeFilePaths.safeFileId(key) ?: return null
        val dir = categoryDir(context, category)
        return SafeFilePaths.safeChildFile(dir, "$safeKey.jpg")
    }

    fun existingThumbnailFile(context: Context, category: String, key: String): File? {
        val file = thumbnailFile(context, category, key) ?: return null
        val dir = categoryDir(context, category)
        return file.takeIf { it.isFile && SafeFilePaths.isInsideDirectory(dir, it) }
    }

    fun readBytes(context: Context, category: String, key: String): ByteArray? {
        val file = existingThumbnailFile(context, category, key) ?: return null
        return runCatching { file.readBytes() }.getOrNull()
    }

    fun writeBytes(context: Context, category: String, key: String, bytes: ByteArray): File? {
        if (bytes.isEmpty() || bytes.size > MAX_IMPORT_THUMB_BYTES) return null
        val safeKey = SafeFilePaths.safeFileId(key) ?: return null
        return runCatching {
            val dir = categoryDir(context, category).apply { mkdirs() }
            val target = SafeFilePaths.safeChildFile(dir, "$safeKey.jpg") ?: return@runCatching null
            target.writeBytes(bytes)
            target
        }.getOrNull()
    }

    fun delete(context: Context, category: String, key: String) {
        val file = existingThumbnailFile(context, category, key) ?: return
        runCatching { file.delete() }
    }

    fun clearCategory(context: Context, category: String) {
        runCatching { categoryDir(context, category).deleteRecursively() }
    }

    /**
     * Télécharge une image distante, la réduit en miniature compacte JPEG et la stocke sous
     * [category]/[key]. Ne fait rien si un fichier existe déjà pour cette clé.
     */
    fun downloadAndSaveThumbnail(
        context: Context,
        category: String,
        key: String,
        url: String
    ): ByteArray? {
        val existing = readBytes(context, category, key)
        if (existing != null) return existing
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            return null
        }
        val rawBytes = downloadImageBytesBounded(cleanUrl) ?: return null
        val thumbBytes = compressToThumbnailBytes(rawBytes) ?: return null
        writeBytes(context, category, key, thumbBytes)
        return thumbBytes
    }

    private fun downloadImageBytesBounded(url: String): ByteArray? = runCatching {
        val request = Request.Builder().url(url).build()
        RetrofitClient.currentClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@runCatching null
            val body = response.body ?: return@runCatching null
            val contentType = (body.contentType()?.toString() ?: response.header("Content-Type")).orEmpty()
            if (contentType.isNotBlank() && !contentType.startsWith("image/", ignoreCase = true)) {
                return@runCatching null
            }
            if (body.contentLength() > MAX_DOWNLOAD_BYTES) return@runCatching null
            body.byteStream().use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_DOWNLOAD_BYTES) return@runCatching null
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            }
        }
    }.getOrNull()

    internal fun compressToThumbnailBytes(sourceBytes: ByteArray): ByteArray? {
        if (sourceBytes.isEmpty()) return null
        var decoded: Bitmap? = null
        var scaled: Bitmap? = null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val options = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, THUMB_MAX_DIMENSION_PX)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            decoded = BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, options)
                ?: return@runCatching null
            scaled = scaleToMaxDimension(decoded, THUMB_MAX_DIMENSION_PX)
            val output = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, THUMB_QUALITY, output)
            output.toByteArray().takeIf { it.isNotEmpty() }
        }.getOrNull().also {
            if (scaled !== decoded) scaled?.recycle()
            decoded?.recycle()
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        var halfWidth = width / 2
        var halfHeight = height / 2
        while (halfWidth / inSampleSize >= maxDimension && halfHeight / inSampleSize >= maxDimension) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleToMaxDimension(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val largestSide = max(bitmap.width, bitmap.height)
        if (largestSide <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / largestSide.toFloat()
        val targetWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun stableHashKey(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { byte -> "%02x".format(byte) }
    }

    private fun categoryDir(context: Context, category: String): File =
        File(context.applicationContext.filesDir, category)
}
