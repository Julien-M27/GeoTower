package fr.geotower.data.upload.share

import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import fr.geotower.utils.AppLogger
import java.util.concurrent.atomic.AtomicReference

/**
 * Holds the active host invite string so [PhotoShareHceService] can serve it when another
 * GeoTower phone taps via NFC reader mode.
 */
object PhotoShareNfcProtocol {
    // Proprietary AID: F0 + ASCII("GEOTOWER") + version 0x01
    val AID_BYTES = byteArrayOf(
        0xF0.toByte(), 0x47, 0x45, 0x4F, 0x54, 0x4F, 0x57, 0x45, 0x52, 0x01
    )

    val SW_OK = byteArrayOf(0x90.toByte(), 0x00)
    val SW_NOT_FOUND = byteArrayOf(0x6A.toByte(), 0x82.toByte())
    val SW_UNKNOWN = byteArrayOf(0x6D.toByte(), 0x00)

    private val activeInvite = AtomicReference<String?>(null)

    fun setActiveInvite(invite: String?) {
        activeInvite.set(invite?.takeIf { PhotoShareInvite.decode(it) != null })
    }

    fun getActiveInvite(): String? = activeInvite.get()

    fun buildSelectAidApdu(): ByteArray {
        return byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, AID_BYTES.size.toByte()) + AID_BYTES
    }

    fun isSelectAidCommand(commandApdu: ByteArray?): Boolean {
        if (commandApdu == null || commandApdu.size < 5 + AID_BYTES.size) return false
        if (commandApdu[0] != 0x00.toByte() ||
            commandApdu[1] != 0xA4.toByte() ||
            commandApdu[2] != 0x04.toByte() ||
            commandApdu[3] != 0x00.toByte()
        ) {
            return false
        }
        val length = commandApdu[4].toInt() and 0xFF
        if (length != AID_BYTES.size || commandApdu.size < 5 + length) return false
        for (i in AID_BYTES.indices) {
            if (commandApdu[5 + i] != AID_BYTES[i]) return false
        }
        return true
    }

    fun buildInviteResponse(invite: String?): ByteArray {
        if (invite.isNullOrBlank()) return SW_NOT_FOUND
        val payload = invite.toByteArray(Charsets.UTF_8)
        return payload + SW_OK
    }

    fun parseInviteResponse(responseApdu: ByteArray?): String? {
        if (responseApdu == null || responseApdu.size < 2) return null
        val sw1 = responseApdu[responseApdu.size - 2]
        val sw2 = responseApdu[responseApdu.size - 1]
        if (sw1 != SW_OK[0] || sw2 != SW_OK[1]) return null
        val payload = responseApdu.copyOfRange(0, responseApdu.size - 2)
        val text = payload.toString(Charsets.UTF_8)
        return text.takeIf { PhotoShareInvite.decode(it) != null }
    }
}

class PhotoShareHceService : HostApduService() {
    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        val hex = commandApdu?.joinToString("") { "%02X".format(it) } ?: "null"
        if (!PhotoShareNfcProtocol.isSelectAidCommand(commandApdu)) {
            AppLogger.w("PhotoShareNFC", "HCE unknown APDU: $hex")
            return PhotoShareNfcProtocol.SW_UNKNOWN
        }
        val invite = PhotoShareNfcProtocol.getActiveInvite()
        AppLogger.i("PhotoShareNFC", "HCE SELECT AID received (hasInvite=${invite != null})")
        return PhotoShareNfcProtocol.buildInviteResponse(invite)
    }

    override fun onDeactivated(reason: Int) {
        AppLogger.i("PhotoShareNFC", "HCE deactivated (reason=$reason)")
    }
}
