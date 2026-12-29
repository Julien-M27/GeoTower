package fr.geotower.data.api

import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream

/**
 * Copie le corps HTTP d'une base SQLite vers [tempFile] avec support transparent de
 * `Content-Encoding: gzip` :
 * - quand le serveur sert `<db>.gz`, la progression reflète les octets compressés reçus
 *   (précise contre `Content-Length`) ;
 * - le fichier écrit sur disque est toujours le SQLite décompressé, plafonné à [maxAllowedBytes] ;
 * - la validation SHA-256 et taille finale se fait ensuite sur le `.db` décompressé.
 */
internal object DatabaseDownloadStream {

    private class CountingInputStream(input: InputStream) : FilterInputStream(input) {
        @Volatile
        var bytesRead: Long = 0L
            private set

        override fun read(): Int {
            val b = super.read()
            if (b >= 0) bytesRead++
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = super.read(b, off, len)
            if (n > 0) bytesRead += n
            return n
        }
    }

    /**
     * Retourne la `contentLength` attendue pour la vérification de taille du fichier décompressé
     * (`-1L` quand la réponse était compressée en gzip, car `Content-Length` porte sur le flux gzip).
     */
    suspend fun copyResponseToFile(
        response: Response,
        tempFile: File,
        expectedSizeBytes: Long,
        maxAllowedBytes: Long,
        tooLargeErrorCode: String,
        checkActive: () -> Unit,
        onProgress: suspend (Int) -> Unit,
        onLimitExceeded: () -> Unit
    ): Long {
        val body = response.body ?: throw IllegalStateException("empty_response_body")
        val isGzip = response.header("Content-Encoding")?.trim()?.equals("gzip", ignoreCase = true) == true
        val rawContentLength = body.contentLength()
        if (!isGzip && rawContentLength > maxAllowedBytes) {
            onLimitExceeded()
            throw IllegalStateException(tooLargeErrorCode)
        }
        val progressLength = rawContentLength.takeIf { it > 0L } ?: expectedSizeBytes

        val counting = CountingInputStream(body.byteStream())
        val sourceStream: InputStream = if (isGzip) GZIPInputStream(counting, 64 * 1024) else counting
        sourceStream.use { inputStream ->
            FileOutputStream(tempFile).use { outputStream ->
                val buffer = ByteArray(64 * 1024)
                var uncompressedBytes = 0L
                var bytes = inputStream.read(buffer)
                var lastProgress = 0

                while (bytes >= 0) {
                    checkActive()
                    uncompressedBytes += bytes
                    if (uncompressedBytes > maxAllowedBytes) {
                        onLimitExceeded()
                        throw IllegalStateException(tooLargeErrorCode)
                    }
                    outputStream.write(buffer, 0, bytes)

                    if (progressLength > 0L) {
                        val numerator = if (isGzip) counting.bytesRead else uncompressedBytes
                        val progress = ((numerator * 100L) / progressLength).toInt().coerceIn(0, 100)
                        if (progress > lastProgress) {
                            lastProgress = progress
                            onProgress(progress)
                        }
                    }

                    bytes = inputStream.read(buffer)
                }
            }
        }
        return if (isGzip) -1L else rawContentLength
    }
}
