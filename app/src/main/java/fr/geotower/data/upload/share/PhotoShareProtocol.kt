package fr.geotower.data.upload.share

import com.google.gson.Gson
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object PhotoShareProtocol {
    const val VERSION = 1
    const val SCHEME = "geotower-share"
    const val DEFAULT_LEASE_MS = 120_000L
    const val CHUNK_SIZE_BYTES = 256 * 1024
    const val MAX_FRAME_BYTES = 16 * 1024 * 1024
    const val CLIENT_ACTIVE_TIMEOUT_MS = 180_000L

    const val ACTION_CLAIM = "claim"
    const val ACTION_DOWNLOAD = "download"
    const val ACTION_ACK = "ack"
    const val ACTION_STATUS = "status"
    const val ACTION_LEAVE = "leave"

    const val STREAM_DATA = 1
    const val STREAM_END = 2
    const val STREAM_ERROR = 3

    internal val gson = Gson()
    internal val secureRandom = SecureRandom()

    fun generateToken(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun generateKeyBase64(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return encodeBase64Url(bytes)
    }

    private const val BASE64_URL_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    internal fun encodeBase64Url(bytes: ByteArray): String {
        val out = StringBuilder((bytes.size * 4 + 2) / 3)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else 0
            out.append(BASE64_URL_ALPHABET[b0 ushr 2])
            out.append(BASE64_URL_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (i + 1 < bytes.size) {
                out.append(BASE64_URL_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            }
            if (i + 2 < bytes.size) {
                out.append(BASE64_URL_ALPHABET[b2 and 0x3F])
            }
            i += 3
        }
        return out.toString()
    }

    internal fun decodeBase64Url(value: String): ByteArray {
        val clean = value.trimEnd('=')
        val out = ByteArray((clean.length * 3) / 4)
        var outIndex = 0
        var i = 0
        while (i < clean.length) {
            val c0 = BASE64_URL_ALPHABET.indexOf(clean[i])
            val c1 = if (i + 1 < clean.length) BASE64_URL_ALPHABET.indexOf(clean[i + 1]) else -1
            val c2 = if (i + 2 < clean.length) BASE64_URL_ALPHABET.indexOf(clean[i + 2]) else -1
            val c3 = if (i + 3 < clean.length) BASE64_URL_ALPHABET.indexOf(clean[i + 3]) else -1
            if (c0 < 0 || c1 < 0) throw IllegalArgumentException("Invalid Base64URL character")
            out[outIndex++] = ((c0 shl 2) or (c1 ushr 4)).toByte()
            if (c2 >= 0) {
                out[outIndex++] = (((c1 and 0x0F) shl 4) or (c2 ushr 2)).toByte()
                if (c3 >= 0) {
                    out[outIndex++] = (((c2 and 0x03) shl 6) or c3).toByte()
                }
            }
            i += 4
        }
        return out.copyOf(outIndex)
    }
}

data class PhotoShareInvite(
    val version: Int = PhotoShareProtocol.VERSION,
    val host: String,
    val port: Int,
    val token: String,
    val keyBase64: String
) {
    fun encode(): String {
        return "${PhotoShareProtocol.SCHEME}://$version/$host:$port/$token/$keyBase64"
    }

    fun keyBytes(): ByteArray = PhotoShareProtocol.decodeBase64Url(keyBase64)

    companion object {
        fun decode(raw: String?): PhotoShareInvite? {
            val trimmed = raw?.trim().orEmpty()
            val prefix = "${PhotoShareProtocol.SCHEME}://"
            if (!trimmed.startsWith(prefix, ignoreCase = true)) return null
            val parts = trimmed.substring(prefix.length).split('/')
            if (parts.size != 4) return null

            val version = parts[0].toIntOrNull() ?: return null
            if (version != PhotoShareProtocol.VERSION) return null

            val hostPort = parts[1]
            val colonIndex = hostPort.lastIndexOf(':')
            if (colonIndex <= 0 || colonIndex >= hostPort.lastIndex) return null
            val host = hostPort.substring(0, colonIndex).trim('[', ']', ' ')
            val port = hostPort.substring(colonIndex + 1).toIntOrNull() ?: return null
            if (!isPrivateLanIpv4(host) || port !in 1..65535) return null

            val token = parts[2].trim()
            val keyBase64 = parts[3].trim()
            if (token.length < 16 || keyBase64.isBlank()) return null

            val keyBytes = runCatching { PhotoShareProtocol.decodeBase64Url(keyBase64) }.getOrNull()
                ?: return null
            if (keyBytes.size != 32) return null

            return PhotoShareInvite(
                version = version,
                host = host,
                port = port,
                token = token,
                keyBase64 = keyBase64
            )
        }

        /** N'autorise que les adresses IPv4 privees RFC1918 ou link-local (169.254.x.x). */
        fun isPrivateLanIpv4(host: String): Boolean {
            val octets = host.split('.')
            if (octets.size != 4) return false
            val nums = octets.map { it.toIntOrNull() ?: return false }
            if (nums.any { it !in 0..255 }) return false
            val (a, b) = nums[0] to nums[1]
            return a == 10 ||
                (a == 172 && b in 16..31) ||
                (a == 192 && b == 168) ||
                (a == 169 && b == 254)
        }
    }
}

object PhotoShareCrypto {
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH_BYTES = 12
    private const val TAG_LENGTH_BITS = 128
    const val MAX_CONTROL_FRAME_BYTES = 256 * 1024

    fun encrypt(keyBytes: ByteArray, plaintext: ByteArray): ByteArray {
        val iv = ByteArray(IV_LENGTH_BYTES)
        PhotoShareProtocol.secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)
        val result = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, result, 0, iv.size)
        System.arraycopy(ciphertext, 0, result, iv.size, ciphertext.size)
        return result
    }

    fun decrypt(keyBytes: ByteArray, encrypted: ByteArray): ByteArray {
        if (encrypted.size <= IV_LENGTH_BYTES) {
            throw IOException("Encrypted frame too short")
        }
        val iv = encrypted.copyOfRange(0, IV_LENGTH_BYTES)
        val ciphertext = encrypted.copyOfRange(IV_LENGTH_BYTES, encrypted.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    @Throws(IOException::class)
    fun writeFrame(output: DataOutputStream, keyBytes: ByteArray, payload: ByteArray) {
        val encrypted = encrypt(keyBytes, payload)
        if (encrypted.size > PhotoShareProtocol.MAX_FRAME_BYTES) {
            throw IOException("Frame exceeds maximum allowed size")
        }
        output.writeInt(encrypted.size)
        output.write(encrypted)
        output.flush()
    }

    @Throws(IOException::class)
    fun readFrame(
        input: DataInputStream,
        keyBytes: ByteArray,
        maxFrameBytes: Int = PhotoShareProtocol.MAX_FRAME_BYTES
    ): ByteArray {
        val size = try {
            input.readInt()
        } catch (e: EOFException) {
            throw e
        }
        val effectiveMax = maxFrameBytes.coerceIn(1, PhotoShareProtocol.MAX_FRAME_BYTES)
        if (size <= 0 || size > effectiveMax) {
            throw IOException("Invalid frame size: $size")
        }
        val encrypted = ByteArray(size)
        input.readFully(encrypted)
        return try {
            decrypt(keyBytes, encrypted)
        } catch (e: Exception) {
            throw IOException("Failed to decrypt frame", e)
        }
    }

    @Throws(IOException::class)
    fun writeJsonFrame(output: DataOutputStream, keyBytes: ByteArray, value: Any) {
        val bytes = PhotoShareProtocol.gson.toJson(value).toByteArray(Charsets.UTF_8)
        writeFrame(output, keyBytes, bytes)
    }

    @Throws(IOException::class)
    fun <T> readJsonFrame(input: DataInputStream, keyBytes: ByteArray, clazz: Class<T>): T {
        val bytes = readFrame(input, keyBytes, MAX_CONTROL_FRAME_BYTES)
        return PhotoShareProtocol.gson.fromJson(bytes.toString(Charsets.UTF_8), clazz)
    }
}

data class ShareRequest(
    val action: String,
    val token: String,
    val clientId: String,
    val clientName: String,
    val uploadId: String? = null,
    val sourceFileName: String? = null,
    val status: String? = null,
    val remotePhotoId: String? = null,
    val remoteImageUrl: String? = null,
    val remoteUploadedAt: String? = null
)

data class ShareTaskMetadata(
    val uploadId: String,
    val siteId: String,
    val operator: String,
    val description: String,
    val stripExifBeforeUpload: Boolean,
    val anfrCode: String?,
    val nationalSiteCode: String?,
    val sourceCode: String?,
    val sourceFileName: String,
    val sourceMimeType: String,
    val sourceSizeBytes: Long,
    val userRotationDegrees: Int
)

data class ShareClaimResponse(
    val ok: Boolean,
    val error: String? = null,
    val done: Boolean = false,
    val task: ShareTaskMetadata? = null,
    val pendingCount: Int = 0,
    val uploadedCount: Int = 0,
    val totalCount: Int = 0
)

data class ShareAckResponse(
    val ok: Boolean,
    val error: String? = null
)

data class ShareClientSnapshot(
    val clientId: String,
    val clientName: String,
    val lastSeenAtMs: Long,
    val uploadedCount: Int,
    val failedCount: Int,
    val activeFileName: String? = null
)

data class ShareStatusSnapshot(
    val activeClients: List<ShareClientSnapshot> = emptyList(),
    val pendingCount: Int = 0,
    val leasedCount: Int = 0,
    val uploadedCount: Int = 0,
    val failedCount: Int = 0,
    val totalCount: Int = 0
)

data class ShareStatusResponse(
    val ok: Boolean,
    val error: String? = null,
    val status: ShareStatusSnapshot? = null
)
