package fr.geotower.data.build

import android.content.Context
import com.google.android.gms.net.CronetProviderInstaller
import com.google.android.gms.tasks.Tasks
import fr.geotower.utils.AppLogger
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.chromium.net.CronetEngine
import org.chromium.net.CronetException
import org.chromium.net.UrlRequest
import org.chromium.net.UrlResponseInfo

/**
 * Telechargement via la pile reseau Chromium de Google Play Services (Cronet).
 *
 * Sert de transport pour les hotes officiels qui echouent sous la pile Conscrypt d'Android
 * (ex. `www.ic.gc.ca`, qui demande une renegociation TLS 1.2 avant de servir le ZIP ISDE Canada),
 * alors que Chrome sur le meme telephone le telecharge sans erreur.
 *
 * Aucun navigateur ouvert, aucun binaire OpenSSL embarque : reutilise le fournisseur Cronet deja
 * present dans Google Play Services.
 */
object CronetFileDownloader {

    private const val TAG = "CronetFileDownloader"
    private const val BUFFER_SIZE = 64 * 1024
    private const val TIMEOUT_MINUTES = 30L

    /**
     * Telecharge `url` vers `dest` en streaming via Cronet.
     * Renvoie `true` si le fichier a ete telecharge et verifie ; `false` si Cronet n'est pas
     * disponible sur l'appareil (l'appelant peut alors retomber sur OkHttp).
     * Lance une [IOException] en cas d'erreur HTTP ou reseau sur une requete Cronet demarree.
     */
    fun downloadToFile(
        context: Context,
        url: String,
        dest: File,
        maxBytes: Long,
        allowCustomHosts: Boolean = false,
        onProgress: ((copied: Long, total: Long) -> Unit)? = null,
        beforeRead: (() -> Unit)? = null,
    ): Boolean {
        require(OfficialSources.isAllowedUrl(url, allowCustomHosts)) { "Hote non autorise: $url" }

        val appContext = context.applicationContext
        val engine = try {
            Tasks.await(CronetProviderInstaller.installProvider(appContext), 30, TimeUnit.SECONDS)
            CronetEngine.Builder(appContext)
                .enableHttp2(true)
                .enableQuic(false)
                .build()
        } catch (e: Exception) {
            AppLogger.w(TAG, "Cronet unavailable, falling back to OkHttp", e)
            return false
        }

        val executor = Executors.newSingleThreadExecutor()
        val latch = CountDownLatch(1)
        val failure = AtomicReference<Throwable?>(null)
        var output: FileOutputStream? = null

        try {
            if (dest.exists()) dest.delete()
            var copied = 0L
            var expectedTotal = -1L

            val callback = object : UrlRequest.Callback() {
                override fun onRedirectReceived(
                    request: UrlRequest,
                    info: UrlResponseInfo,
                    newLocationUrl: String,
                ) {
                    if (!OfficialSources.isAllowedUrl(newLocationUrl, allowCustomHosts)) {
                        failure.set(IOException("Redirection vers un hote non autorise: $newLocationUrl"))
                        request.cancel()
                        latch.countDown()
                        return
                    }
                    request.followRedirect()
                }

                override fun onResponseStarted(request: UrlRequest, info: UrlResponseInfo) {
                    if (!OfficialSources.isAllowedUrl(info.url, allowCustomHosts)) {
                        failure.set(IOException("Redirection vers un hote non autorise: ${info.url}"))
                        request.cancel()
                        latch.countDown()
                        return
                    }
                    val code = info.httpStatusCode
                    if (code !in 200..299) {
                        failure.set(IOException("HTTP $code pour $url"))
                        request.cancel()
                        latch.countDown()
                        return
                    }
                    expectedTotal = info.allHeaders["content-length"]
                        ?.firstOrNull()
                        ?.toLongOrNull()
                        ?: info.allHeaders["Content-Length"]
                            ?.firstOrNull()
                            ?.toLongOrNull()
                        ?: -1L
                    try {
                        dest.parentFile?.mkdirs()
                        output = FileOutputStream(dest, false)
                        request.read(ByteBuffer.allocateDirect(BUFFER_SIZE))
                    } catch (e: Exception) {
                        failure.set(e)
                        request.cancel()
                        latch.countDown()
                    }
                }

                override fun onReadCompleted(
                    request: UrlRequest,
                    info: UrlResponseInfo,
                    byteBuffer: ByteBuffer,
                ) {
                    try {
                        beforeRead?.invoke()
                        byteBuffer.flip()
                        val remaining = byteBuffer.remaining()
                        if (remaining > 0) {
                            val bytes = ByteArray(remaining)
                            byteBuffer.get(bytes)
                            copied += remaining
                            if (copied > maxBytes) {
                                throw IOException("Source trop volumineuse (> $maxBytes octets): $url")
                            }
                            output?.write(bytes)
                            onProgress?.invoke(copied, expectedTotal)
                        }
                        byteBuffer.clear()
                        request.read(byteBuffer)
                    } catch (e: Exception) {
                        failure.set(e)
                        request.cancel()
                        latch.countDown()
                    }
                }

                override fun onSucceeded(request: UrlRequest, info: UrlResponseInfo) {
                    try {
                        output?.flush()
                        output?.close()
                        output = null
                        if (expectedTotal > 0 && copied != expectedTotal) {
                            failure.set(IOException("Telechargement incomplet: $copied/$expectedTotal octets ($url)"))
                        }
                    } catch (e: Exception) {
                        failure.set(e)
                    } finally {
                        latch.countDown()
                    }
                }

                override fun onFailed(
                    request: UrlRequest,
                    info: UrlResponseInfo?,
                    error: CronetException,
                ) {
                    failure.set(IOException("Cronet: ${error.message ?: error.javaClass.simpleName}", error))
                    latch.countDown()
                }

                override fun onCanceled(request: UrlRequest, info: UrlResponseInfo?) {
                    if (failure.get() == null) {
                        failure.set(IOException("Telechargement annule: $url"))
                    }
                    latch.countDown()
                }
            }

            val request = engine.newUrlRequestBuilder(url, callback, executor)
                .setHttpMethod("GET")
                .addHeader("Accept-Encoding", "identity")
                .addHeader("Accept", "*/*")
                .build()

            request.start()

            val finished = latch.await(TIMEOUT_MINUTES, TimeUnit.MINUTES)
            if (!finished) {
                request.cancel()
                throw IOException("Timeout Cronet apres ${TIMEOUT_MINUTES} min pour $url")
            }

            failure.get()?.let { error ->
                if (dest.exists()) dest.delete()
                if (error is IOException) throw error
                throw IOException(error.message ?: error.javaClass.simpleName, error)
            }
            return true
        } finally {
            runCatching { output?.close() }
            executor.shutdownNow()
            runCatching { engine.shutdown() }
        }
    }
}
