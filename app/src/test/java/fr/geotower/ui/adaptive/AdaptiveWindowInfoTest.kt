package fr.geotower.ui.adaptive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveWindowInfoTest {
    @Test
    fun compactWidthUsesDefaultAndDoesNotSplit() {
        val info = computeAdaptiveInfo(
            isMediumOrLargerWidth = false,
            isExpandedWidth = false,
            foldingFeature = null,
            windowWidthPx = 1080,
            windowHeightPx = 2400
        )
        assertTrue(info.isCompactWidth)
        assertFalse(info.isMediumWidth)
        assertFalse(info.isExpandedWidth)
        assertFalse(info.supportsSplitPane)
        assertEquals(0.5f, info.preferredLeftPaneFraction(), 0.0001f)
    }

    @Test
    fun mediumWidthSupportsSplitPane() {
        val info = computeAdaptiveInfo(
            isMediumOrLargerWidth = true,
            isExpandedWidth = false,
            foldingFeature = null,
            windowWidthPx = 1800,
            windowHeightPx = 2200
        )
        assertFalse(info.isCompactWidth)
        assertTrue(info.isMediumWidth)
        assertFalse(info.isExpandedWidth)
        assertTrue(info.supportsSplitPane)
    }

    @Test
    fun expandedWidthSupportsSplitPaneAndClampsHingeFraction() {
        val info = GeoTowerAdaptiveInfo(
            isCompactWidth = false,
            isMediumWidth = false,
            isExpandedWidth = true,
            isBookPosture = true,
            isSeparatingFold = true,
            verticalHingeCenterFraction = 0.8f
        )
        assertTrue(info.supportsSplitPane)
        assertEquals(MAX_SPLIT_PANE_FRACTION, info.preferredLeftPaneFraction(), 0.0001f)

        val lowInfo = info.copy(verticalHingeCenterFraction = 0.1f)
        assertEquals(MIN_SPLIT_PANE_FRACTION, lowInfo.preferredLeftPaneFraction(), 0.0001f)
    }
}
