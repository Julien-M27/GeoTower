package fr.geotower.ui.adaptive

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo

/**
 * État adaptatif officiel de la fenêtre (WindowSizeClass + FoldingFeature / postures).
 *
 * Fourni à la racine par [GeoTowerAdaptiveInfoProvider] afin que tous les écrans puissent
 * réagir de façon cohérente aux téléphones, tablettes, mode bureau, écran scindé et
 * appareils pliables (mode livre / chevalet, charnière physique).
 */
@Immutable
data class GeoTowerAdaptiveInfo(
    val isCompactWidth: Boolean = true,
    val isMediumWidth: Boolean = false,
    val isExpandedWidth: Boolean = false,
    val isBookPosture: Boolean = false,
    val isTabletopPosture: Boolean = false,
    val isSeparatingFold: Boolean = false,
    val verticalHingeCenterFraction: Float? = null,
    val horizontalHingeCenterFraction: Float? = null,
    val hingeThicknessPx: Int = 0
) {
    /**
     * Vrai si la fenêtre dispose d'une largeur au moins Medium (>= 600 dp) ou si
     * l'appareil est en posture livre (deux volets séparés par une charnière verticale).
     */
    val supportsSplitPane: Boolean
        get() = !isCompactWidth || isBookPosture

    /**
     * Fraction recommandée pour le volet de gauche lors d'un affichage scindé.
     * En posture livre (ou pli vertical séparant), on s'aligne sur la charnière physique ;
     * sinon on reste sur 0.5f.
     */
    fun preferredLeftPaneFraction(defaultFraction: Float = 0.5f): Float {
        return verticalHingeCenterFraction?.coerceIn(
            MIN_SPLIT_PANE_FRACTION,
            MAX_SPLIT_PANE_FRACTION
        ) ?: defaultFraction
    }
}

internal const val MIN_SPLIT_PANE_FRACTION = 0.35f
internal const val MAX_SPLIT_PANE_FRACTION = 0.65f

val LocalGeoTowerAdaptiveInfo = compositionLocalOf { GeoTowerAdaptiveInfo() }

internal fun computeAdaptiveInfo(
    isMediumOrLargerWidth: Boolean,
    isExpandedWidth: Boolean,
    foldingFeature: FoldingFeature?,
    windowWidthPx: Int,
    windowHeightPx: Int
): GeoTowerAdaptiveInfo {
    val isBookPosture = foldingFeature != null &&
        foldingFeature.state == FoldingFeature.State.HALF_OPENED &&
        foldingFeature.orientation == FoldingFeature.Orientation.VERTICAL
    val isTabletopPosture = foldingFeature != null &&
        foldingFeature.state == FoldingFeature.State.HALF_OPENED &&
        foldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL
    val isSeparating = foldingFeature?.isSeparating == true

    val verticalHingeFraction = if (
        foldingFeature != null &&
        foldingFeature.orientation == FoldingFeature.Orientation.VERTICAL &&
        isSeparating &&
        windowWidthPx > 0
    ) {
        val center = foldingFeature.bounds.centerX().toFloat()
        (center / windowWidthPx.toFloat()).coerceIn(MIN_SPLIT_PANE_FRACTION, MAX_SPLIT_PANE_FRACTION)
    } else {
        null
    }

    val horizontalHingeFraction = if (
        foldingFeature != null &&
        foldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL &&
        isSeparating &&
        windowHeightPx > 0
    ) {
        val center = foldingFeature.bounds.centerY().toFloat()
        (center / windowHeightPx.toFloat()).coerceIn(MIN_SPLIT_PANE_FRACTION, MAX_SPLIT_PANE_FRACTION)
    } else {
        null
    }

    val hingeThicknessPx = if (foldingFeature != null && isSeparating) {
        if (foldingFeature.orientation == FoldingFeature.Orientation.VERTICAL) {
            foldingFeature.bounds.width()
        } else {
            foldingFeature.bounds.height()
        }
    } else {
        0
    }

    return GeoTowerAdaptiveInfo(
        isCompactWidth = !isMediumOrLargerWidth,
        isMediumWidth = isMediumOrLargerWidth && !isExpandedWidth,
        isExpandedWidth = isExpandedWidth,
        isBookPosture = isBookPosture,
        isTabletopPosture = isTabletopPosture,
        isSeparatingFold = isSeparating,
        verticalHingeCenterFraction = verticalHingeFraction,
        horizontalHingeCenterFraction = horizontalHingeFraction,
        hingeThicknessPx = hingeThicknessPx
    )
}

@Composable
fun GeoTowerAdaptiveInfoProvider(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val windowAdaptiveInfo = currentWindowAdaptiveInfo()
    val sizeClass = windowAdaptiveInfo.windowSizeClass
    val containerSize = LocalWindowInfo.current.containerSize

    val windowLayoutInfo: WindowLayoutInfo? = if (activity != null) {
        val flow = remember(activity) {
            WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity)
        }
        val state by flow.collectAsStateWithLifecycle(initialValue = null)
        state
    } else {
        null
    }

    val foldingFeature = remember(windowLayoutInfo) {
        windowLayoutInfo?.displayFeatures
            ?.filterIsInstance<FoldingFeature>()
            ?.firstOrNull()
    }

    val isMediumOrLarger = sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val isExpanded = sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)

    val adaptiveInfo = remember(
        isMediumOrLarger,
        isExpanded,
        foldingFeature,
        containerSize.width,
        containerSize.height
    ) {
        computeAdaptiveInfo(
            isMediumOrLargerWidth = isMediumOrLarger,
            isExpandedWidth = isExpanded,
            foldingFeature = foldingFeature,
            windowWidthPx = containerSize.width,
            windowHeightPx = containerSize.height
        )
    }

    CompositionLocalProvider(LocalGeoTowerAdaptiveInfo provides adaptiveInfo) {
        content()
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
