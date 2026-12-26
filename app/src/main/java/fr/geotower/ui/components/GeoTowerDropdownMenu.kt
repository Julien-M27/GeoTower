package fr.geotower.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.GlassEffectMode

/**
 * Drop-in replacement pour [DropdownMenu] Material 3 compatible avec les modes d'effet de verre :
 * - [GlassEffectMode.OFF] : délègue directement à [DropdownMenu] standard ;
 * - [GlassEffectMode.FROSTED] : conteneur légèrement translucide avec bordure fine ;
 * - [GlassEffectMode.LIQUID_GLASS] : rendu verre translucide à fort contraste avec reflet de bordure
 *   (le menu étant affiché dans une fenêtre Popup sans backdrop temps réel, [ApplyWindowBlurBehind]
 *   est appelé de manière sûre et la transparence reste bornée pour la lisibilité).
 */
@Composable
fun GeoTowerDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    scrollState: ScrollState = rememberScrollState(),
    properties: PopupProperties = PopupProperties(focusable = true),
    shape: Shape = MenuDefaults.shape,
    containerColor: Color = MenuDefaults.containerColor,
    tonalElevation: Dp = MenuDefaults.TonalElevation,
    shadowElevation: Dp = MenuDefaults.ShadowElevation,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glassMode = AppConfig.glassEffectMode
    if (glassMode == GlassEffectMode.OFF) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            offset = offset,
            scrollState = scrollState,
            properties = properties,
            shape = shape,
            containerColor = containerColor,
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation,
            border = border,
            content = content
        )
        return
    }

    val uiStyle = LocalGeoTowerUiStyle.current
    val isDark = uiStyle.isDark
    val isOled = uiStyle.isOled
    val opacity = AppConfig.floatingUiOpacityProgress

    when (glassMode) {
        GlassEffectMode.LIQUID_GLASS -> {
            val resolvedShape = if (shape == MenuDefaults.shape) {
                RoundedCornerShape(uiStyle.sizing.component(20.dp))
            } else {
                shape
            }
            val baseColor = when {
                isDark && isOled -> Color(0xFF1A1920)
                isDark -> Color(0xFF26252F)
                else -> Color(0xFFF6F8FC)
            }
            val resolvedContainerColor = baseColor.copy(alpha = 0.78f + 0.18f * opacity)
            val resolvedBorder = border ?: BorderStroke(
                width = 1.dp,
                brush = liquidGlassOuterRimBrush(
                    isDark = isDark,
                    alphaScale = 0.55f + 0.45f * opacity
                )
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                offset = offset,
                scrollState = scrollState,
                properties = properties,
                shape = resolvedShape,
                containerColor = resolvedContainerColor,
                tonalElevation = 0.dp,
                shadowElevation = shadowElevation.coerceAtLeast(8.dp),
                border = resolvedBorder,
                content = content
            )
        }

        GlassEffectMode.FROSTED -> {
            val resolvedShape = if (shape == MenuDefaults.shape) {
                RoundedCornerShape(uiStyle.sizing.component(16.dp))
            } else {
                shape
            }
            val resolvedContainerColor = containerColor.copy(alpha = 0.88f + 0.10f * opacity)
            val resolvedBorder = border ?: BorderStroke(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.16f else 0.12f)
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                offset = offset,
                scrollState = scrollState,
                properties = properties,
                shape = resolvedShape,
                containerColor = resolvedContainerColor,
                tonalElevation = 0.dp,
                shadowElevation = shadowElevation,
                border = resolvedBorder,
                content = content
            )
        }

        GlassEffectMode.OFF -> Unit
    }
}
