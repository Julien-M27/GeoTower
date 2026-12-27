package fr.geotower.utils

import fr.geotower.utils.PreferenceProfileManager.displayValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferenceProfileManagerTest {

    @Test
    fun diffValuesReturnsEmptyWhenValuesAreEqual() {
        val current = mapOf(
            "theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1),
            "is_blur_enabled" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "app_language" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "fr")
        )
        val target = mapOf(
            "theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1),
            "is_blur_enabled" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "app_language" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "fr")
        )

        val diff = PreferenceProfileManager.diffValues(current, target)
        assertTrue(diff.isEmpty())
    }

    @Test
    fun diffValuesIgnoresSettingsMatchingFactoryDefaultsWhenMissingFromBase() {
        // When base has no entries (clean install), but profile explicitly holds factory default values
        val base = emptyMap<String, PreferenceProfileValue>()
        val profile = mapOf(
            "map_provider" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1), // OpenStreetMap (default)
            "theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0), // Système (default)
            "app_language" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "system"), // Système (default)
            "is_blur_enabled" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true) // Activé (default)
        )

        val diff = PreferenceProfileManager.diffValues(base, profile)
        assertTrue("Factory defaults should not be flagged as differences", diff.isEmpty())
    }

    @Test
    fun diffValuesShowsConcreteFactoryDefaultWhenOverridden() {
        val base = emptyMap<String, PreferenceProfileValue>()
        val profile = mapOf(
            "map_provider" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 2), // Google Maps
            "default_operator" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "Orange")
        )

        val diff = PreferenceProfileManager.diffValues(base, profile)
        assertEquals(2, diff.size)

        val mapDiff = diff.firstOrNull { it.key == "map_provider" }
        assertNotNull(mapDiff)
        assertEquals("OpenStreetMap", mapDiff?.oldValue)
        assertEquals("Google Maps", mapDiff?.newValue)

        val opDiff = diff.firstOrNull { it.key == "default_operator" }
        assertNotNull(opDiff)
        assertEquals("Aucun", opDiff?.oldValue)
        assertEquals("Orange", opDiff?.newValue)
    }

    @Test
    fun diffValuesIdentifiesOnlyChangedPreferences() {
        val base = mapOf(
            "theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0),
            "is_blur_enabled" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "map_provider" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1),
            "nav_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0)
        )
        val profile = mapOf(
            "theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 2), // Changed
            "is_blur_enabled" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true), // Unchanged
            "map_provider" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 3), // Changed
            "nav_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0) // Unchanged
        )

        val diff = PreferenceProfileManager.diffValues(base, profile)
        assertEquals(2, diff.size)

        val themeDiff = diff.firstOrNull { it.key == "theme_mode" }
        assertNotNull(themeDiff)
        assertEquals("Système", themeDiff?.oldValue)
        assertEquals("Sombre", themeDiff?.newValue)

        val mapDiff = diff.firstOrNull { it.key == "map_provider" }
        assertNotNull(mapDiff)
        assertEquals("OpenStreetMap", mapDiff?.oldValue)
        assertEquals("IGN", mapDiff?.newValue)
    }

    @Test
    fun displayValueFormatsKnownPreferencesMeaningfully() {
        val darkVal = PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 2)
        val lightVal = PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1)
        val autoVal = PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0)
        val trueVal = PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true)
        val falseVal = PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false)
        val osmVal = PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1)
        val gmapsVal = PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 2)
        val ignVal = PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 3)

        assertEquals("Sombre", darkVal.displayValue("theme_mode"))
        assertEquals("Clair", lightVal.displayValue("theme_mode"))
        assertEquals("Système", autoVal.displayValue("theme_mode"))
        assertEquals("Activé", trueVal.displayValue("is_blur_enabled"))
        assertEquals("Désactivé", falseVal.displayValue("is_blur_enabled"))
        assertEquals("OpenStreetMap", osmVal.displayValue("map_provider"))
        assertEquals("Google Maps", gmapsVal.displayValue("map_provider"))
        assertEquals("IGN", ignVal.displayValue("map_provider"))
    }

    @Test
    fun base64UrlEncodeAndDecodeRoundTrip() {
        val testPayloads = listOf(
            byteArrayOf(),
            byteArrayOf(1),
            byteArrayOf(1, 2),
            byteArrayOf(1, 2, 3),
            byteArrayOf(1, 2, 3, 4),
            "Hello, GeoTower profiles and QR code sharing!".toByteArray(Charsets.UTF_8),
            ByteArray(256) { it.toByte() }
        )

        for (payload in testPayloads) {
            val encoded = PreferenceProfileManager.encodeBase64Url(payload)
            // Ensure URL-safe characters only
            assertTrue(encoded.none { it == '+' || it == '/' || it == '=' })
            val decoded = PreferenceProfileManager.decodeBase64Url(encoded)
            assertEquals(payload.toList(), decoded.toList())
        }
    }

    @Test
    fun gzipCompressAndDecompressRoundTrip() {
        val originalText = "{\"theme_mode\":{\"type\":\"int\",\"value\":2},\"name\":\"Mode Nuit\"}"
        val compressed = PreferenceProfileManager.compressGzip(originalText.toByteArray(Charsets.UTF_8))
        val decompressed = PreferenceProfileManager.decompressGzip(compressed)

        assertEquals(originalText, decompressed)
    }

    @Test
    fun qrProfileSerializationAndDeserializationRoundTripWithDiff() {
        val baseValues: Map<String, PreferenceProfileValue> = mapOf(
            "theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0),
            "is_blur_enabled" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            "map_provider" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1),
            "nav_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0),
            "app_language" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "system")
        )
        val baseProfile = PreferenceProfile(
            id = "default",
            name = "Par défaut",
            colorArgb = 0xFF2563EB.toInt(),
            icon = "star",
            createdAt = 1000L,
            updatedAt = 1000L,
            values = baseValues
        )

        val customProfileValues: Map<String, PreferenceProfileValue> = baseValues.toMutableMap().apply {
            put("theme_mode", PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 2)) // Changed
            put("is_blur_enabled", PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true)) // Changed
        }
        val customProfile = PreferenceProfile(
            id = "custom-1",
            name = "Randonnée Nuit",
            colorArgb = 0xFF10B981.toInt(),
            icon = "map",
            createdAt = 2000L,
            updatedAt = 2000L,
            values = customProfileValues
        )

        // 1. Generate QR string using baseProfile diff
        val qrData = PreferenceProfileManager.generateProfileQrData(customProfile, baseProfile)
        assertTrue(qrData.isNotBlank())

        // 2. Decode QR data merging with base values
        val decoded = PreferenceProfileManager.decodeProfileFromQrData(
            rawData = qrData,
            baseValues = baseValues,
            existingNames = listOf("Randonnée Nuit")
        )

        assertNotNull(decoded)
        // Name collision handled
        assertEquals("Randonnée Nuit 2", decoded?.name)
        assertEquals(customProfile.colorArgb, decoded?.colorArgb)
        assertEquals(customProfile.icon, decoded?.icon)

        // The decoded profile has both changed values and unmodified base values
        assertEquals(PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 2), decoded?.values?.get("theme_mode"))
        assertEquals(PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true), decoded?.values?.get("is_blur_enabled"))
        assertEquals(PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1), decoded?.values?.get("map_provider"))
        assertEquals(PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0), decoded?.values?.get("nav_mode"))
        assertEquals(PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "system"), decoded?.values?.get("app_language"))
    }

    @Test
    fun personalizedNameRegexMatchesOnlyAutoGeneratedNames() {
        val regex = PreferenceProfileManager.personalizedNameRegex
        assertTrue(regex.matches("Personnalisé"))
        assertTrue(regex.matches("Personnalisé 1"))
        assertTrue(regex.matches("Personnalisé 2"))
        assertTrue(regex.matches("Personnalisé1"))
        assertTrue(regex.matches("personnalisé 3"))

        org.junit.Assert.assertFalse(regex.matches("Par défaut"))
        org.junit.Assert.assertFalse(regex.matches("Profil"))
        org.junit.Assert.assertFalse(regex.matches("Profil 1"))
        org.junit.Assert.assertFalse(regex.matches("Randonnée"))
        org.junit.Assert.assertFalse(regex.matches("Mon Personnalisé"))
    }

    @Test
    fun profileWithZeroDiffsProducesEmptyList() {
        val baseDefaults = PreferenceProfileManager.factoryDefaultValues()
        // Simulated profile where values match factory defaults (like map_provider=1, theme_mode=0)
        val profileValues = mapOf(
            "map_provider" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1),
            "theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0),
            "app_language" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "system"),
            "site_show_status" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true)
        )

        val diff = PreferenceProfileManager.diffValues(baseDefaults, profileValues)
        assertTrue("A profile containing only default settings must have zero diffs", diff.isEmpty())
    }

    @Test
    fun profileWithModifiedSettingsProducesDiff() {
        val baseDefaults = PreferenceProfileManager.factoryDefaultValues()
        val profileValues = mapOf(
            "theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 2), // Dark
            "map_provider" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 3) // IGN
        )

        val diff = PreferenceProfileManager.diffValues(baseDefaults, profileValues)
        assertEquals(2, diff.size)
    }

    @Test
    fun qrCodeGeneratesAndEncodesEvenWithManyModifiedSettings() {
        val baseDefaults = PreferenceProfileManager.factoryDefaultValues()
        // Invert/modify all available factory default settings
        val modifiedValues = baseDefaults.mapValues { (key, value) ->
            when (value.type) {
                PreferenceProfileValue.TYPE_BOOLEAN -> PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, !(value.value as Boolean))
                PreferenceProfileValue.TYPE_INT -> PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, (value.value as Int) + 1)
                PreferenceProfileValue.TYPE_LONG -> PreferenceProfileValue(PreferenceProfileValue.TYPE_LONG, (value.value as Long) + 100L)
                PreferenceProfileValue.TYPE_FLOAT -> PreferenceProfileValue(PreferenceProfileValue.TYPE_FLOAT, (value.value as Float) + 0.5f)
                PreferenceProfileValue.TYPE_STRING -> PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "custom_${value.value}")
                PreferenceProfileValue.TYPE_STRING_SET -> PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING_SET, setOf("custom_item"))
                else -> value
            }
        }

        val baseProfile = PreferenceProfile(
            id = "default",
            name = "Par défaut",
            colorArgb = 0xFF2563EB.toInt(),
            icon = "star",
            createdAt = 1000L,
            updatedAt = 1000L,
            values = baseDefaults
        )

        val heavyProfile = PreferenceProfile(
            id = "heavy-custom",
            name = "Profil Très Personnalisé",
            colorArgb = 0xFFFF5722.toInt(),
            icon = "flash",
            createdAt = 2000L,
            updatedAt = 2000L,
            values = modifiedValues
        )

        // 1. Generate QR string
        val qrData = PreferenceProfileManager.generateProfileQrData(heavyProfile, baseProfile)
        assertTrue(qrData.isNotBlank())
        // The payload must be reasonably compact (typically under 1000 characters)
        assertTrue("QR payload length (${qrData.length}) must be compact to fit in QR Code", qrData.length < 1200)

        // 2. Deep link should encode into QR matrix via ZXing without throwing DataTooBigException
        val deepLink = "geotower://profile?data=$qrData"
        val hints = java.util.EnumMap<com.google.zxing.EncodeHintType, Any>(com.google.zxing.EncodeHintType::class.java).apply {
            put(com.google.zxing.EncodeHintType.MARGIN, 1)
            put(com.google.zxing.EncodeHintType.ERROR_CORRECTION, com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.M)
            put(com.google.zxing.EncodeHintType.CHARACTER_SET, "ISO-8859-1")
        }
        val bitMatrix = com.google.zxing.qrcode.QRCodeWriter().encode(
            deepLink,
            com.google.zxing.BarcodeFormat.QR_CODE,
            512,
            512,
            hints
        )
        assertNotNull(bitMatrix)
        assertTrue(bitMatrix.width > 0)

        // 3. Round-trip decode matches modified settings
        val decoded = PreferenceProfileManager.decodeProfileFromQrData(
            rawData = qrData,
            baseValues = baseDefaults,
            existingNames = emptyList()
        )
        assertNotNull(decoded)
        assertEquals(heavyProfile.name, decoded?.name)
        assertEquals(heavyProfile.colorArgb, decoded?.colorArgb)
        assertEquals(heavyProfile.icon, decoded?.icon)
        assertEquals(modifiedValues.size, decoded?.values?.size)
    }

    @Test
    fun isProfileQrSupportedReturnsTrueForStandardProfile() {
        val baseProfile = PreferenceProfile(
            id = "default",
            name = "Par défaut",
            colorArgb = 0xFF2563EB.toInt(),
            icon = "star",
            createdAt = 1000L,
            updatedAt = 1000L,
            values = mapOf("theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0))
        )
        val customProfile = PreferenceProfile(
            id = "custom",
            name = "Nuit",
            colorArgb = 0xFF10B981.toInt(),
            icon = "palette",
            createdAt = 2000L,
            updatedAt = 2000L,
            values = mapOf("theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 2))
        )
        assertTrue(PreferenceProfileManager.isProfileQrSupported(customProfile, baseProfile))
    }

    @Test
    fun isProfileQrSupportedReturnsFalseForExcessivelyLargeProfiles() {
        val baseProfile = PreferenceProfile(
            id = "default",
            name = "Par défaut",
            colorArgb = 0xFF2563EB.toInt(),
            icon = "star",
            createdAt = 1000L,
            updatedAt = 1000L,
            values = emptyMap()
        )
        // Construct a profile with incompressible random content exceeding QR limits (1200 chars)
        val random = java.util.Random(42)
        val randomBytes = ByteArray(1500).apply { random.nextBytes(this) }
        val randomString = randomBytes.joinToString("") { "%02x".format(it) }
        val oversizedProfile = PreferenceProfile(
            id = "oversized",
            name = "Profil Trop Gros",
            colorArgb = 0xFFFF0000.toInt(),
            icon = "settings",
            createdAt = 2000L,
            updatedAt = 2000L,
            values = mapOf(
                "link_cartoradio" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, randomString)
            )
        )
        org.junit.Assert.assertFalse(
            "An oversized profile must not be supported for QR code sharing",
            PreferenceProfileManager.isProfileQrSupported(oversizedProfile, baseProfile)
        )
    }

    @Test
    fun realAppFactoryDefaultsProduceZeroDiffs() {
        val baseDefaults = PreferenceProfileManager.factoryDefaultValues()
        val realDefaults = mapOf(
            "display_style" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, AppConfig.DISPLAY_STYLE_AUTO),
            AppConfig.PREF_SHOW_AZIMUTH_CONES to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, AppConfig.DEFAULT_SHOW_AZIMUTH_CONES),
            AppConfig.PREF_SHOW_RADIO_SITES to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            AppConfig.PREF_MAP_LOCATION_ZOOM to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, AppConfig.DEFAULT_MAP_LOCATION_ZOOM),
            AppConfig.PREF_MAP_CLUSTER_STRENGTH to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, AppConfig.DEFAULT_MAP_CLUSTER_STRENGTH),
            AppLogoDrawingResources.PREF_KEY to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, AppLogoDrawingResources.AUTO),
            "enable_live_notifications" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            AppConfig.PREF_HOME_HELP_POSITION to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, AppConfig.DEFAULT_HOME_HELP_POSITION),
            "home_logo_choice" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "app"),
            AppConfig.PREF_SELECTED_OPERATORS to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING_SET, OperatorColors.defaultVisibleKeys),
            AppConfig.PREF_MOBILE_TECHNOLOGY_ONLY to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, MobileTechnologyOnly.NONE.preferenceValue),
            "pages_order" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, HomePrefs.DEFAULT_PAGES_ORDER),
            "nearby_order" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "search,sites"),
            "compass_order" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "location,gps,accuracy"),
            "show_compass_page" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            "show_fh_map_page" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            "show_fh_links" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            AppConfig.PREF_LOGO_MATERIAL_WAVES to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "coverage_default_quality" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1),
            "coverage_default_obstacles" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "coverage_default_tilt" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 5),
            "scrollbar_page_home" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            "scroll_top_page_nearby" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "scroll_bottom_page_nearby" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "page_site_status_simple" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            "page_site_operator_simple" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            ScreenPageTarget.GLOBAL.prefKey to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, TechFrequencyOrder.DESCENDING.id),
            ScreenPageTarget.SITE_DETAIL.prefKey to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "global")
        )

        val diff = PreferenceProfileManager.diffValues(baseDefaults, realDefaults)
        assertTrue("Expected zero diffs for real app defaults, but got: $diff", diff.isEmpty())
    }

    @Test
    fun modifyingAndRevertingToDefaultProducesZeroDiffs() {
        val baseDefaults = PreferenceProfileManager.factoryDefaultValues()
        val modified = baseDefaults.toMutableMap().apply {
            put("theme_mode", PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 2))
            put(AppConfig.PREF_MAP_LOCATION_ZOOM, PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 12))
            put("show_compass_page", PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true))
        }
        assertEquals(3, PreferenceProfileManager.diffValues(baseDefaults, modified).size)

        val reverted = modified.toMutableMap().apply {
            put("theme_mode", PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0))
            put(AppConfig.PREF_MAP_LOCATION_ZOOM, PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, AppConfig.DEFAULT_MAP_LOCATION_ZOOM))
            put("show_compass_page", PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false))
        }
        assertTrue(
            "Reverting modified settings back to defaults must produce zero diffs",
            PreferenceProfileManager.diffValues(baseDefaults, reverted).isEmpty()
        )
    }

    @Test
    fun excludedInternalKeysAndHiddenSitesDoNotTriggerProfileDiff() {
        val baseDefaults = PreferenceProfileManager.factoryDefaultValues()
        val valuesWithInternalKeys = mapOf(
            "hidden_sites_v1" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "[{\"physicalSiteKey\":\"123\"}]"),
            AppConfig.PREF_PREVIOUS_NAV_MODE to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1),
            "page_customization_visits_nearby" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 5),
            "page_customization_hint_shown_nearby" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true)
        )
        assertTrue(
            "Internal keys and hidden_sites_v1 must not trigger profile diffs",
            PreferenceProfileManager.diffValues(baseDefaults, valuesWithInternalKeys).isEmpty()
        )
    }

    @Test
    fun extractProfilesArrayJsonAcceptsDirectExportAndFullBackupAndBom() {
        val directJson = """
            {
              "schemaVersion": 2,
              "profiles": [
                { "id": "p1", "name": "Terrain", "values": {} }
              ]
            }
        """.trimIndent()
        val directArray = PreferenceProfileManager.extractProfilesArrayJson("\uFEFF  $directJson")
        assertEquals(1, directArray.length())
        assertEquals("Terrain", directArray.getJSONObject(0).getString("name"))

        val backupJson = """
            {
              "format": "geotower.backup",
              "schemaVersion": 1,
              "sections": {
                "settings_profiles": {
                  "schemaVersion": 2,
                  "profiles": [
                    { "id": "p2", "name": "Nuit", "values": {} },
                    { "id": "p3", "name": "Auto", "values": {} }
                  ]
                }
              }
            }
        """.trimIndent()
        val backupArray = PreferenceProfileManager.extractProfilesArrayJson(backupJson)
        assertEquals(2, backupArray.length())
        assertEquals("Nuit", backupArray.getJSONObject(0).getString("name"))
        assertEquals("Auto", backupArray.getJSONObject(1).getString("name"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun extractProfilesArrayJsonRejectsBackupWithoutSettingsProfilesSection() {
        val backupJson = """
            {
              "format": "geotower.backup",
              "schemaVersion": 1,
              "sections": {}
            }
        """.trimIndent()
        PreferenceProfileManager.extractProfilesArrayJson(backupJson)
    }

    @Test
    fun pruneDefaultValuesStripsRevertedSettingsAndKeepsOnlyRealOverrides() {
        val mixed = mapOf(
            // Modifiés puis remis à leur valeur de base -> doivent être retirés
            "theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0),
            "network_log_retention_days" to PreferenceProfileValue(
                PreferenceProfileValue.TYPE_INT,
                fr.geotower.data.netlog.NetworkLogStore.DEFAULT_RETENTION_DAYS
            ),
            "home_corner_stack_order" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "help,speedtests,upload_queue"),
            "car_map_refresh_interval_sec" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 5),
            "car_map_engine_maplibre" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            AppIconManager.PREF_APP_ICON_INDEX to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 0),
            SitePagePrefs.MINI_MAP_MODE to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "antenna_centered"),
            SupportPagePrefs.MINI_MAP_MODE to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "antenna_centered"),
            "page_speedtests_sort_metric" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "average"),
            "page_frequency_reference_sort_order" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "spectrum"),
            "page_frequency_reference_technology_order" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "2G,3G,4G,5G"),
            "site_freq_grid_display" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            ThroughputPrefs.include4G.key to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            ThroughputPrefs.include5G.key to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            ThroughputPrefs.CUSTOM_LTE_DOWN to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 3),
            ThroughputPrefs.CUSTOM_ENVIRONMENT to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "outdoor"),
            ThroughputPrefs.MAX_LTE_CA_COMPONENTS to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 3),
            ThroughputPrefs.MAX_NR_CA_COMPONENTS to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 1),
            "throughput_band_4g_700" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "community_photos_hide_duplicates" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "community_orange_photos_enabled" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "community_orange_photos_signalquest_fallback" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            "community_orange_photos_source_order" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "cellularfr,signalquest"),
            "community_free_photos_source_order" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "signalquest"),
            "filter_default_show_techno_5g" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "filter_default_show_radio_tv" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            "filter_default_selected_operator_keys" to PreferenceProfileValue(
                PreferenceProfileValue.TYPE_STRING_SET,
                OperatorColors.defaultVisibleKeys
            ),
            fr.geotower.data.outages.OutageLocalConfig.KEY_BACKGROUND to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            fr.geotower.data.outages.OutageLocalConfig.KEY_SOURCE_MODE to PreferenceProfileValue(
                PreferenceProfileValue.TYPE_STRING,
                fr.geotower.data.outages.OutageSourceMode.OPERATORS.key
            ),
            fr.geotower.data.build.LocalBuildSourceStore.PREF_WEEKLY_PRESET to PreferenceProfileValue(
                PreferenceProfileValue.TYPE_STRING,
                fr.geotower.data.build.OfficialSources.WEEKLY_PRESET_DATAGOUV_ZIP
            ),
            fr.geotower.data.build.LocalBuildSourceStore.PREF_WEEKLY_CUSTOM_URL to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, ""),
            fr.geotower.services.garmin.GarminCompanionManager.PREF_GARMIN_BACKGROUND_SERVICE to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            fr.geotower.services.garmin.GarminCompanionManager.PREF_GARMIN_BACKGROUND_DURATION to PreferenceProfileValue(PreferenceProfileValue.TYPE_LONG, 0L),
            // Vraies modifications -> doivent être conservées
            "car_map_theme_mode" to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 2),
            "page_speedtests_best_metric" to PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, "max"),
            fr.geotower.data.outages.OutageLocalConfig.KEY_FREQUENCY_HOURS to PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, 12)
        )

        val pruned = PreferenceProfileManager.pruneDefaultValues(mixed)
        assertEquals(
            setOf(
                "car_map_theme_mode",
                "page_speedtests_best_metric",
                fr.geotower.data.outages.OutageLocalConfig.KEY_FREQUENCY_HOURS
            ),
            pruned.keys
        )
    }

    @Test
    fun pruneDefaultValuesPreservesEmbeddedTrueWhenStandaloneIsHidden() {
        val values = mapOf(
            "page_site_operator" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, false),
            "page_site_operator_simple" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "page_site_address" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true),
            "page_site_address_simple" to PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, true)
        )

        val pruned = PreferenceProfileManager.pruneDefaultValues(values)
        assertEquals(setOf("page_site_operator", "page_site_operator_simple"), pruned.keys)
    }

    @Test
    fun backupExtraPreferencesRecognizesFactoryDefaults() {
        assertTrue(
            fr.geotower.data.backup.AppBackupManager.isFactoryDefaultValue(
                fr.geotower.data.outages.OutageLocalConfig.KEY_FREQUENCY_HOURS,
                6
            )
        )
        org.junit.Assert.assertFalse(
            fr.geotower.data.backup.AppBackupManager.isFactoryDefaultValue(
                fr.geotower.data.outages.OutageLocalConfig.KEY_FREQUENCY_HOURS,
                12
            )
        )
        assertTrue(
            fr.geotower.data.backup.AppBackupManager.isFactoryDefaultValue(
                "filter_default_show_techno_4g",
                true
            )
        )
        org.junit.Assert.assertFalse(
            fr.geotower.data.backup.AppBackupManager.isFactoryDefaultValue(
                "filter_default_show_techno_4g",
                false
            )
        )
    }
}


