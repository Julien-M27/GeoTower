package fr.geotower.utils

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * Helpers défensifs contre le Path Traversal et les copies/décompressions non bornées.
 */
object SafeFilePaths {

    private val SAFE_ID_REGEX = Regex("^[A-Za-z0-9._-]{1,128}$")
    private val SAFE_EXT_REGEX = Regex("^[A-Za-z0-9]{1,10}$")

    /**
     * Retourne un fichier enfant direct dans [baseDir] pour [rawFileName], ou `null` si le nom
     * contient un séparateur de chemin, `..`, un octet nul ou sort de [baseDir] après canonisation.
     */
    fun safeChildFile(baseDir: File, rawFileName: String): File? {
        val trimmed = rawFileName.trim()
        if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") return null
        if (trimmed.indexOf('\u0000') >= 0) return null
        if (trimmed.contains('/') || trimmed.contains('\\') || trimmed.contains("..")) return null
        return runCatching {
            val canonicalBase = baseDir.canonicalFile
            val candidate = File(canonicalBase, trimmed).canonicalFile
            if (candidate.parentFile == canonicalBase) candidate else null
        }.getOrNull()
    }

    /**
     * Vérifie que [candidate] se situe strictement à l'intérieur de [baseDir] après canonisation.
     */
    fun isInsideDirectory(baseDir: File, candidate: File): Boolean {
        return runCatching {
            val canonicalBase = baseDir.canonicalPath
            val canonicalCandidate = candidate.canonicalPath
            val prefix = if (canonicalBase.endsWith(File.separator)) canonicalBase else canonicalBase + File.separator
            canonicalCandidate.startsWith(prefix)
        }.getOrDefault(false)
    }

    /**
     * Valide un identifiant utilisé comme nom de fichier (sans extension).
     */
    fun safeFileId(rawId: String): String? {
        val trimmed = rawId.trim()
        if (trimmed == "." || trimmed == ".." || trimmed.contains("..")) return null
        return trimmed.takeIf { SAFE_ID_REGEX.matches(it) }
    }

    /**
     * Extrait une extension sûre (alphanumérique courte) depuis un nom de fichier distant,
     * ou retourne [defaultExt] si aucune extension valide n'est trouvée.
     */
    fun safeExtensionFromName(rawFileName: String, defaultExt: String = "jpg"): String {
        val ext = rawFileName.substringAfterLast('.', missingDelimiterValue = "").trim().lowercase()
        return if (SAFE_EXT_REGEX.matches(ext)) ext else defaultExt
    }

    /**
     * Copie au plus [maxBytes] octets de [input] vers [output]. Lève une [IOException] si le flux
     * dépasse [maxBytes].
     */
    fun copyBounded(input: InputStream, output: OutputStream, maxBytes: Long): Long {
        require(maxBytes >= 0L) { "maxBytes must be >= 0" }
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) {
                throw IOException("Stream size limit exceeded ($maxBytes bytes)")
            }
            output.write(buffer, 0, read)
        }
        return total
    }

    /**
     * Lit au plus [maxBytes] octets depuis [input] en mémoire. Lève une [IOException] si le flux
     * dépasse [maxBytes].
     */
    fun readBytesBounded(input: InputStream, maxBytes: Long): ByteArray {
        require(maxBytes >= 0L) { "maxBytes must be >= 0" }
        val out = java.io.ByteArrayOutputStream()
        copyBounded(input, out, maxBytes)
        return out.toByteArray()
    }
}
