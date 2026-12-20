package fr.geotower.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class RustNativeEngineTest {

    @Test
    fun decodeSitesHsBinary_parsesHeaderAndFields() {
        val out = ByteArrayOutputStream()
        fun writeInt(v: Int) {
            out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array())
        }
        fun writeDouble(v: Double) {
            out.write(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putDouble(v).array())
        }
        fun writeOptStr(s: String?) {
            if (s == null) {
                writeInt(-1)
            } else {
                val b = s.toByteArray(Charsets.UTF_8)
                writeInt(b.size)
                out.write(b)
            }
        }
        fun writeReqStr(s: String) {
            val b = s.toByteArray(Charsets.UTF_8)
            writeInt(b.size)
            out.write(b)
        }

        writeInt(0x4754_4853) // GTHS
        writeOptStr("2026-10-01T10:00:00Z")
        writeInt(1)
        writeDouble(48.8566)
        writeDouble(2.3522)
        writeInt(1)
        writeReqStr("0750001")
        writeReqStr("ORANGE")
        writeOptStr("Point")
        writeOptStr("75")
        writeOptStr("75001")
        writeOptStr("75101")
        writeOptStr("Paris")
        repeat(18) { writeOptStr(null) }

        val decoded = RustNativeEngine.decodeSitesHsBinary(
            bytes = out.toByteArray(),
            sourceLastUpdate = "2026-10-01",
            normalizeOperator = { it.lowercase() }
        )
        assertNotNull(decoded)
        val (sites, generatedAt) = decoded!!
        assertEquals("2026-10-01T10:00:00Z", generatedAt)
        assertEquals(1, sites.size)
        assertEquals("0750001", sites[0].idAnfr)
        assertEquals("orange", sites[0].operateur)
        assertEquals("Paris", sites[0].commune)
        assertEquals(1, sites[0].propre)
        assertEquals("2026-10-01", sites[0].sourceLastUpdate)
    }

    @Test
    fun decodeBuildingsBinary_parsesPolygonAndRoofAltitude() {
        val buf = ByteBuffer.allocate(1024).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(0x4754_4244) // GTBD
        buf.putInt(1)
        buf.putDouble(62.5)
        buf.putDouble(12.5)
        buf.putDouble(2.0)
        buf.putDouble(48.0)
        buf.putDouble(2.01)
        buf.putDouble(48.01)
        buf.putInt(1) // ringCount
        buf.putInt(3) // ptCount
        buf.putDouble(2.0); buf.putDouble(48.0)
        buf.putDouble(2.01); buf.putDouble(48.0)
        buf.putDouble(2.01); buf.putDouble(48.01)
        val bytes = ByteArray(buf.position())
        buf.flip()
        buf.get(bytes)

        val buildings = RustNativeEngine.decodeBuildingsBinary(bytes)
        assertNotNull(buildings)
        assertEquals(1, buildings!!.size)
        assertEquals(62.5, buildings[0].roofAltitudeAbsolute!!, 1e-9)
        assertEquals(12.5, buildings[0].heightMeters!!, 1e-9)
        assertEquals(1, buildings[0].exteriorRings.size)
        assertEquals(3, buildings[0].exteriorRings[0].size)
    }

    @Test
    fun decodeInvalidMagic_returnsNull() {
        assertNull(RustNativeEngine.decodeBuildingsBinary(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)))
        assertNull(RustNativeEngine.decodeSitesHsBinary(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12), null) { it })
    }
}
