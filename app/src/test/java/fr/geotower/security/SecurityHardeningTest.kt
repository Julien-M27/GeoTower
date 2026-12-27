package fr.geotower.security

import fr.geotower.data.RustNativeEngine
import fr.geotower.data.build.OfficialSources
import fr.geotower.data.netlog.NetworkLogInterceptor
import fr.geotower.data.upload.share.PhotoShareInvite
import fr.geotower.data.upload.share.PhotoShareProtocol
import fr.geotower.utils.PreferenceProfileManager
import fr.geotower.utils.SafeFilePaths
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files

class SecurityHardeningTest {

    @Test
    fun safeChildFileRejectsTraversalAndAcceptsFlatNames() {
        val baseDir = Files.createTempDirectory("geotower_safe_paths").toFile()
        try {
            assertNotNull(SafeFilePaths.safeChildFile(baseDir, "photo_123.jpg"))
            assertNull(SafeFilePaths.safeChildFile(baseDir, "../secret.xml"))
            assertNull(SafeFilePaths.safeChildFile(baseDir, "../../shared_prefs/GeoTowerPrefs.xml"))
            assertNull(SafeFilePaths.safeChildFile(baseDir, "sub/file.jpg"))
            assertNull(SafeFilePaths.safeChildFile(baseDir, "sub\\file.jpg"))
            assertNull(SafeFilePaths.safeChildFile(baseDir, ".."))
            assertNull(SafeFilePaths.safeChildFile(baseDir, "."))
            assertNull(SafeFilePaths.safeChildFile(baseDir, "bad\u0000name.jpg"))
            assertNull(SafeFilePaths.safeChildFile(baseDir, "   "))
        } finally {
            baseDir.deleteRecursively()
        }
    }

    @Test
    fun isInsideDirectoryConfinesCanonicalPaths() {
        val baseDir = Files.createTempDirectory("geotower_dir_check").toFile()
        try {
            val inside = File(baseDir, "child.jpg")
            val outside = File(baseDir, "../outside.jpg")
            assertTrue(SafeFilePaths.isInsideDirectory(baseDir, inside))
            assertFalse(SafeFilePaths.isInsideDirectory(baseDir, outside))
            assertFalse(SafeFilePaths.isInsideDirectory(baseDir, baseDir))
        } finally {
            baseDir.deleteRecursively()
        }
    }

    @Test
    fun safeFileIdRejectsTraversalCharacters() {
        assertEquals("abc-123_XYZ.1", SafeFilePaths.safeFileId("abc-123_XYZ.1"))
        assertNull(SafeFilePaths.safeFileId("../etc"))
        assertNull(SafeFilePaths.safeFileId("a/b"))
        assertNull(SafeFilePaths.safeFileId("a..b"))
        assertNull(SafeFilePaths.safeFileId(""))
    }

    @Test
    fun copyBoundedEnforcesLimit() {
        val data = ByteArray(1024) { 0x41 }
        val okOut = ByteArrayOutputStream()
        val copied = SafeFilePaths.copyBounded(ByteArrayInputStream(data), okOut, 1024L)
        assertEquals(1024L, copied)

        val failOut = ByteArrayOutputStream()
        try {
            SafeFilePaths.copyBounded(ByteArrayInputStream(data), failOut, 512L)
            fail("Expected IOException when exceeding maxBytes")
        } catch (_: IOException) {
            // Expected
        }
    }

    @Test
    fun photoShareInviteAllowsOnlyPrivateLanIpv4() {
        val token = PhotoShareProtocol.generateToken()
        val key = PhotoShareProtocol.generateKeyBase64()

        assertNotNull(PhotoShareInvite.decode("geotower-share://1/192.168.1.42:54321/$token/$key"))
        assertNotNull(PhotoShareInvite.decode("geotower-share://1/10.0.0.5:8080/$token/$key"))
        assertNotNull(PhotoShareInvite.decode("geotower-share://1/172.16.4.12:9000/$token/$key"))
        assertNotNull(PhotoShareInvite.decode("geotower-share://1/169.254.1.2:9000/$token/$key"))

        assertNull(PhotoShareInvite.decode("geotower-share://1/8.8.8.8:443/$token/$key"))
        assertNull(PhotoShareInvite.decode("geotower-share://1/127.0.0.1:8080/$token/$key"))
        assertNull(PhotoShareInvite.decode("geotower-share://1/evil.example.com:443/$token/$key"))
        assertNull(PhotoShareInvite.decode("geotower-share://1/172.32.0.1:8080/$token/$key"))
    }

    @Test
    fun decompressGzipRejectsOversizedPayload() {
        val small = "hello geotower".toByteArray(Charsets.UTF_8)
        val smallCompressed = PreferenceProfileManager.compressGzip(small)
        assertEquals("hello geotower", PreferenceProfileManager.decompressGzip(smallCompressed))

        // 2 Mo de zeros -> compresse a quelques Ko (GZIP bomb > limite 1 Mo)
        val bombCompressed = PreferenceProfileManager.compressGzip(ByteArray(2 * 1024 * 1024))
        try {
            PreferenceProfileManager.decompressGzip(bombCompressed)
            fail("Expected IOException on oversized GZIP payload")
        } catch (_: IOException) {
            // Expected
        }
    }

    @Test
    fun networkLogSanitizerRedactsCoordinatesAndTokens() {
        val url = "https://api.geotower.fr/api/v2/live/nearby?lat=48.8566&lon=2.3522&radius=5&token=secret".toHttpUrl()
        val sanitized = NetworkLogInterceptor.sanitizeUrlForLog(url)
        assertFalse(sanitized.contains("48.8566"))
        assertFalse(sanitized.contains("2.3522"))
        assertFalse(sanitized.contains("secret"))
        assertTrue(sanitized.contains("radius=5"))
        assertTrue(sanitized.contains("REDACTED"))
    }

    @Test
    fun officialSourcesAllowCustomRejectsCleartextHttp() {
        assertTrue(OfficialSources.isAllowedUrl("https://custom.example.org/data.zip", allowCustom = true))
        assertFalse(OfficialSources.isAllowedUrl("http://custom.example.org/data.zip", allowCustom = true))
        assertFalse(OfficialSources.isAllowedUrl("https://user:pass@custom.example.org/data.zip", allowCustom = true))
    }

    @Test
    fun rustBinaryDecodersRejectCorruptedLengthsWithoutOom() {
        // Magic SITES_HS ("GTHS" LE = 0x53485447) + string length = 0x7FFFFFFF (tronque)
        val badSites = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0x53485447)
            .putInt(Int.MAX_VALUE)
            .putInt(1)
            .putInt(0)
            .array()
        val sitesResult = runCatching {
            RustNativeEngine.decodeSitesHsBinary(badSites, null) { it }
        }.getOrNull()
        assertNull(sitesResult)

        // Magic BUILDINGS ("GTBD" LE = 0x44425447) + count enorme (999_999)
        val badBuildings = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0x44425447)
            .putInt(999_999)
            .array()
        assertNull(RustNativeEngine.decodeBuildingsBinary(badBuildings))
    }
}
