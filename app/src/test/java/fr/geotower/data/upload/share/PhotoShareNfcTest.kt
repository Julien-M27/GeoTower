package fr.geotower.data.upload.share

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoShareNfcTest {

    @Test
    fun selectAidApduMatchesExpectedCommand() {
        val apdu = PhotoShareNfcProtocol.buildSelectAidApdu()
        assertTrue(PhotoShareNfcProtocol.isSelectAidCommand(apdu))
        assertFalse(PhotoShareNfcProtocol.isSelectAidCommand(byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, 0x02, 0x01, 0x02)))
        assertFalse(PhotoShareNfcProtocol.isSelectAidCommand(null))
    }

    @Test
    fun inviteResponseRoundTrip() {
        val invite = PhotoShareInvite(
            host = "192.168.43.1",
            port = 51234,
            token = PhotoShareProtocol.generateToken(),
            keyBase64 = PhotoShareProtocol.generateKeyBase64()
        ).encode()

        val response = PhotoShareNfcProtocol.buildInviteResponse(invite)
        assertEquals(invite, PhotoShareNfcProtocol.parseInviteResponse(response))
    }

    @Test
    fun emptyInviteReturnsNotFoundStatus() {
        val response = PhotoShareNfcProtocol.buildInviteResponse(null)
        assertArrayEquals(PhotoShareNfcProtocol.SW_NOT_FOUND, response)
        assertNull(PhotoShareNfcProtocol.parseInviteResponse(response))
    }

    @Test
    fun invalidPayloadReturnsNull() {
        val bogus = "not-a-geotower-invite".toByteArray(Charsets.UTF_8) + PhotoShareNfcProtocol.SW_OK
        assertNull(PhotoShareNfcProtocol.parseInviteResponse(bogus))
    }
}
