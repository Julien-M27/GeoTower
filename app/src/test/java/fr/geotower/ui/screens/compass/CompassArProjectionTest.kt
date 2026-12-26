package fr.geotower.ui.screens.compass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompassArProjectionTest {

    @Test
    fun normalizeAngleDegrees_wrapsNegativeAndOverflowValues() {
        assertEquals(0f, normalizeAngleDegrees(0f), 0.001f)
        assertEquals(0f, normalizeAngleDegrees(360f), 0.001f)
        assertEquals(350f, normalizeAngleDegrees(-10f), 0.001f)
        assertEquals(45f, normalizeAngleDegrees(405f), 0.001f)
    }

    @Test
    fun shortestSignedAngleDelta_handlesWrapAroundNorth() {
        assertEquals(20f, shortestSignedAngleDelta(10f, 350f), 0.001f)
        assertEquals(-20f, shortestSignedAngleDelta(350f, 10f), 0.001f)
        assertEquals(180f, shortestSignedAngleDelta(180f, 0f), 0.001f)
    }

    @Test
    fun smoothAzimuthDegrees_interpolatesAcrossZeroDegrees() {
        val smoothed = smoothAzimuthDegrees(currentDeg = 355f, targetDeg = 5f, alpha = 0.5f)
        assertEquals(0f, smoothed, 0.001f)
    }

    @Test
    fun projectSiteToArScreen_centersAlignedTargetAndMarksOffAxisOutOfFov() {
        val siteAhead = ArSiteItem(
            id = 1L,
            siteKey = "12345",
            operateurs = listOf("ORANGE"),
            distance = 500f,
            bearing = 90f,
            latitude = 48.85,
            longitude = 2.35,
            technologies = listOf("5G", "4G"),
            isActive = true
        )
        val centered = projectSiteToArScreen(
            site = siteAhead,
            cameraAzimuthDeg = 90f,
            cameraPitchDeg = 0f,
            hfovDeg = 60f,
            vfovDeg = 80f,
            widthPx = 1000f,
            heightPx = 2000f
        )
        assertTrue(centered.inHorizontalFov)
        assertEquals(500f, centered.xPx, 0.5f)
        assertEquals(0f, centered.deltaAzimuthDeg, 0.001f)

        val behind = projectSiteToArScreen(
            site = siteAhead,
            cameraAzimuthDeg = 270f,
            cameraPitchDeg = 0f,
            hfovDeg = 60f,
            vfovDeg = 80f,
            widthPx = 1000f,
            heightPx = 2000f
        )
        assertFalse(behind.inHorizontalFov)
    }

    @Test
    fun computeArCameraOrientation_remainsStableWhenPhoneIsFlat() {
        // Identity rotation matrix = phone lying flat facing North (emulator default pose)
        val identity = floatArrayOf(
            1f, 0f, 0f,
            0f, 1f, 0f,
            0f, 0f, 1f
        )
        val orient = computeArCameraOrientation(
            rotationMatrix = identity,
            displayRotation = 0,
            magneticDeclinationDeg = 0f
        )
        assertEquals(0f, orient.azimuthDeg, 0.1f)
        assertEquals(-90f, orient.pitchDeg, 0.1f)

        // Tiny noise in X/Z should not cause wild azimuth jumps
        val noisyFlat = floatArrayOf(
            1f, 0f, 0.002f,
            0f, 1f, -0.002f,
            -0.002f, 0.002f, 1f
        )
        val noisyOrient = computeArCameraOrientation(
            rotationMatrix = noisyFlat,
            displayRotation = 0,
            magneticDeclinationDeg = 0f
        )
        assertEquals(0f, shortestSignedAngleDelta(noisyOrient.azimuthDeg, orient.azimuthDeg), 1f)
    }

    @Test
    fun resolveArMarkerLayouts_neverOverlapsCardsAtSamePosition() {
        val mkSite = { id: Long, dist: Float ->
            ArSiteItem(
                id = id,
                siteKey = "$id",
                operateurs = listOf("ORANGE"),
                distance = dist,
                bearing = 180f,
                latitude = 48.85,
                longitude = 2.35,
                technologies = listOf("5G"),
                isActive = true
            )
        }
        val markers = listOf(
            ArProjectedMarker(mkSite(1L, 300f), xPx = 500f, yPx = -200f, deltaAzimuthDeg = 0f, deltaPitchDeg = 0f, inHorizontalFov = true),
            ArProjectedMarker(mkSite(2L, 600f), xPx = 510f, yPx = -200f, deltaAzimuthDeg = 1f, deltaPitchDeg = 0f, inHorizontalFov = true),
            ArProjectedMarker(mkSite(3L, 900f), xPx = 520f, yPx = -200f, deltaAzimuthDeg = 2f, deltaPitchDeg = 0f, inHorizontalFov = true)
        )

        val placed = resolveArMarkerLayouts(
            visibleMarkers = markers,
            aimedSiteId = 1L,
            widthPx = 1080f,
            cardWidthPx = 300f,
            cardHeightPx = 120f,
            edgePadPx = 20f,
            hGapPx = 16f,
            vGapPx = 20f,
            minTopPx = 250f,
            maxTopPx = 1400f
        )

        assertEquals(1, placed.size)
        assertEquals(1L, placed.first().marker.site.id)
    }

    @Test
    fun filterOccludedArMarkers_hidesDistantSiteInSameDirectionEvenWhenVerticallySeparated() {
        val mkMarker = { id: Long, dist: Float, bearing: Float, yPx: Float ->
            ArProjectedMarker(
                site = ArSiteItem(
                    id = id,
                    siteKey = "$id",
                    operateurs = listOf("ORANGE"),
                    distance = dist,
                    bearing = bearing,
                    latitude = 48.85,
                    longitude = 2.35,
                    technologies = listOf("5G"),
                    isActive = true
                ),
                xPx = 500f,
                yPx = yPx,
                deltaAzimuthDeg = 0f,
                deltaPitchDeg = 0f,
                inHorizontalFov = true
            )
        }

        val filtered = filterOccludedArMarkers(
            listOf(
                mkMarker(1L, 3000f, 182f, 1000f), // distant, almost same direction
                mkMarker(2L, 250f, 180f, 400f),   // close foreground
                mkMarker(3L, 2800f, 200f, 1000f), // distant, clearly different direction
                mkMarker(4L, 320f, 183f, 550f)    // close neighbor (not occluded)
            )
        )

        assertEquals(listOf(2L, 4L, 3L), filtered.map { it.site.id })
    }

    @Test
    fun filterOccludedArMarkers_handlesNorthWrapAroundAndDistanceGap() {
        val mkMarker = { id: Long, dist: Float, bearing: Float ->
            ArProjectedMarker(
                site = ArSiteItem(
                    id = id,
                    siteKey = "$id",
                    operateurs = listOf("FREE"),
                    distance = dist,
                    bearing = bearing,
                    latitude = 48.85,
                    longitude = 2.35,
                    technologies = listOf("4G"),
                    isActive = true
                ),
                xPx = 500f,
                yPx = 800f,
                deltaAzimuthDeg = 0f,
                deltaPitchDeg = 0f,
                inHorizontalFov = true
            )
        }

        val filtered = filterOccludedArMarkers(
            listOf(
                mkMarker(1L, 3000f, 358f),
                mkMarker(2L, 4000f, 3f) // 5° away across North, 1000m further
            )
        )

        assertEquals(listOf(1L), filtered.map { it.site.id })
    }
}
