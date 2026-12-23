package fr.geotower.data.upload.share

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

class PhotoShareProtocolTest {

    @Test
    fun inviteEncodeDecodeRoundTrip() {
        val invite = PhotoShareInvite(
            host = "192.168.1.42",
            port = 45678,
            token = PhotoShareProtocol.generateToken(),
            keyBase64 = PhotoShareProtocol.generateKeyBase64()
        )

        val encoded = invite.encode()
        val decoded = PhotoShareInvite.decode(encoded)

        assertNotNull(decoded)
        assertEquals(invite, decoded)
        assertEquals(32, decoded!!.keyBytes().size)
    }

    @Test
    fun inviteDecodeRejectsInvalidInputs() {
        assertNull(PhotoShareInvite.decode(null))
        assertNull(PhotoShareInvite.decode(""))
        assertNull(PhotoShareInvite.decode("http://192.168.1.1:8080/abc/def"))
        assertNull(PhotoShareInvite.decode("geotower-share://2/192.168.1.1:8080/0123456789abcdef/AAAA"))
        assertNull(PhotoShareInvite.decode("geotower-share://1/192.168.1.1:99999/0123456789abcdef/${PhotoShareProtocol.generateKeyBase64()}"))
        assertNull(PhotoShareInvite.decode("geotower-share://1/192.168.1.1:8080/short/${PhotoShareProtocol.generateKeyBase64()}"))
    }

    @Test
    fun cryptoEncryptDecryptRoundTrip() {
        val key = PhotoShareProtocol.decodeBase64Url(PhotoShareProtocol.generateKeyBase64())
        val plaintext = "GeoTower photo share test payload".toByteArray(Charsets.UTF_8)

        val encrypted = PhotoShareCrypto.encrypt(key, plaintext)
        val decrypted = PhotoShareCrypto.decrypt(key, encrypted)

        assertArrayEquals(plaintext, decrypted)
    }

    @Test(expected = Exception::class)
    fun cryptoDecryptFailsWithWrongKey() {
        val keyA = PhotoShareProtocol.decodeBase64Url(PhotoShareProtocol.generateKeyBase64())
        val keyB = PhotoShareProtocol.decodeBase64Url(PhotoShareProtocol.generateKeyBase64())
        val encrypted = PhotoShareCrypto.encrypt(keyA, "secret".toByteArray(Charsets.UTF_8))

        PhotoShareCrypto.decrypt(keyB, encrypted)
    }

    @Test
    fun framedJsonRoundTrip() {
        val key = PhotoShareProtocol.decodeBase64Url(PhotoShareProtocol.generateKeyBase64())
        val request = ShareRequest(
            action = PhotoShareProtocol.ACTION_CLAIM,
            token = PhotoShareProtocol.generateToken(),
            clientId = "relay-1",
            clientName = "Pixel 9"
        )

        val baos = ByteArrayOutputStream()
        PhotoShareCrypto.writeJsonFrame(DataOutputStream(baos), key, request)

        val decoded = PhotoShareCrypto.readJsonFrame(
            DataInputStream(ByteArrayInputStream(baos.toByteArray())),
            key,
            ShareRequest::class.java
        )
        assertEquals(request, decoded)
    }

    @Test(expected = IOException::class)
    fun framedReadRejectsCorruptedData() {
        val key = PhotoShareProtocol.decodeBase64Url(PhotoShareProtocol.generateKeyBase64())
        val baos = ByteArrayOutputStream()
        PhotoShareCrypto.writeFrame(DataOutputStream(baos), key, "hello".toByteArray())
        val bytes = baos.toByteArray()
        bytes[bytes.lastIndex] = (bytes[bytes.lastIndex].toInt() xor 0xFF).toByte()

        PhotoShareCrypto.readFrame(DataInputStream(ByteArrayInputStream(bytes)), key)
    }
}
