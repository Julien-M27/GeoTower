package fr.geotower.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.geotower.utils.AppConfig
import fr.geotower.utils.PowerProfile

/**
 * Shader AGSL (Android 13+) appliquant un véritable flou progressif vertical uniquement
 * dans les bandes haute/basse lorsqu'une liste défile sous les barres flottantes.
 * Le centre (~75-85 % de la hauteur) fait une sortie rapide à 1 seule lecture texture.
 */
private const val PROGRESSIVE_EDGE_BLUR_AGSL = """
    uniform shader uContent;
    uniform float uHeight;
    uniform float uFadeHeight;
    uniform float uTopStrength;
    uniform float uBottomStrength;

    half4 main(float2 fragCoord) {
        float y = fragCoord.y;
        float topT = clamp(1.0 - y / max(uFadeHeight, 1.0), 0.0, 1.0) * uTopStrength;
        float botT = clamp(1.0 - (uHeight - y) / max(uFadeHeight, 1.0), 0.0, 1.0) * uBottomStrength;
        float strength = max(topT, botT);

        // Sortie rapide pour le corps central parfaitement net
        if (strength <= 0.02) {
            return uContent.eval(fragCoord);
        }

        float maxY = max(uHeight - 1.0, 0.0);
        // Flou progressif doux (kernel 9 points pondéré) dont le rayon croît vers le bord
        float r = strength * strength * 14.0;
        half4 acc = uContent.eval(fragCoord) * 0.24;
        acc += uContent.eval(float2(fragCoord.x, clamp(y - r, 0.0, maxY))) * 0.12;
        acc += uContent.eval(float2(fragCoord.x, clamp(y + r, 0.0, maxY))) * 0.12;
        acc += uContent.eval(float2(fragCoord.x - r, y)) * 0.10;
        acc += uContent.eval(float2(fragCoord.x + r, y)) * 0.10;
        float d = r * 0.7;
        acc += uContent.eval(float2(fragCoord.x - d, clamp(y - d, 0.0, maxY))) * 0.08;
        acc += uContent.eval(float2(fragCoord.x + d, clamp(y - d, 0.0, maxY))) * 0.08;
        acc += uContent.eval(float2(fragCoord.x - d, clamp(y + d, 0.0, maxY))) * 0.08;
        acc += uContent.eval(float2(fragCoord.x + d, clamp(y + d, 0.0, maxY))) * 0.08;
        return acc;
    }
"""

private data class ProgressiveBlurCacheKey(
    val heightBucket: Int,
    val fadeBucket: Int,
    val qTop: Float,
    val qBot: Float
)

private val progressiveBlurCache = android.util.LruCache<ProgressiveBlurCacheKey, RenderEffect>(16)

private fun buildProgressiveEdgeBlurEffect(
    heightPx: Float,
    fadeHeightPx: Float,
    topStrength: Float,
    bottomStrength: Float
): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    if (!heightPx.isFinite() || !fadeHeightPx.isFinite() || heightPx < 2f || fadeHeightPx <= 0f) return null
    val qTop = ((topStrength.coerceIn(0f, 1f)) * 4f).toInt() / 4f
    val qBot = ((bottomStrength.coerceIn(0f, 1f)) * 4f).toInt() / 4f
    if (qTop <= 0f && qBot <= 0f) return null
    val key = ProgressiveBlurCacheKey(
        heightBucket = (heightPx / 32f).toInt(),
        fadeBucket = (fadeHeightPx / 8f).toInt(),
        qTop = qTop,
        qBot = qBot
    )
    progressiveBlurCache.get(key)?.let { return it }
    return try {
        val shader = RuntimeShader(PROGRESSIVE_EDGE_BLUR_AGSL)
        shader.setFloatUniform("uHeight", heightPx)
        shader.setFloatUniform("uFadeHeight", fadeHeightPx)
        shader.setFloatUniform("uTopStrength", qTop)
        shader.setFloatUniform("uBottomStrength", qBot)
        AndroidRenderEffect.createRuntimeShaderEffect(shader, "uContent").asComposeRenderEffect().also {
            progressiveBlurCache.put(key, it)
        }
    } catch (_: Throwable) {
        null
    }
}

/**
 * Hauteur estompée en haut et en bas d'une zone défilante quand le « flou au défilement » est
 * actif. Tout ce qui tombe dans cette bande est délavé : un défilement qui vise un élément précis
 * doit donc le poser SOUS cette bande, sinon son titre est illisible.
 */
val GeoTowerFadingEdgeHeight: Dp = 80.dp

/** Le fondu de bord est-il réellement dessiné ? (réglage « flou » + profil d'énergie). */
@Composable
fun isGeoTowerFadingEdgeActive(): Boolean =
    AppConfig.isBlurEnabled.value && PowerProfile.richAnimations

fun Modifier.geoTowerFadingEdge(
    scrollState: ScrollState,
    fadeHeight: Dp = GeoTowerFadingEdgeHeight,
    requireScrollableContent: Boolean = false
): Modifier {
    if (!AppConfig.isBlurEnabled.value || !PowerProfile.richAnimations) return this

    return this
        .graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
            val hasScrollableContent = scrollState.value > 0 || scrollState.maxValue > 0 || scrollState.canScrollForward
            if (requireScrollableContent && !hasScrollableContent) {
                renderEffect = null
            } else {
                val heightPx = fadeHeight.toPx()
                val topAlpha = (scrollState.value.toFloat() / heightPx).coerceIn(0f, 1f)
                val remainingScroll = scrollState.maxValue - scrollState.value
                val bottomAlpha = (remainingScroll.toFloat() / heightPx).coerceIn(0f, 1f)
                renderEffect = buildProgressiveEdgeBlurEffect(
                    heightPx = size.height,
                    fadeHeightPx = heightPx,
                    topStrength = topAlpha,
                    bottomStrength = bottomAlpha
                )
            }
        }
        .drawWithContent {
            drawContent()

            val hasScrollableContent = scrollState.value > 0 || scrollState.maxValue > 0 || scrollState.canScrollForward
            if (requireScrollableContent && !hasScrollableContent) return@drawWithContent

            val heightPx = fadeHeight.toPx()
            val topAlpha = (scrollState.value.toFloat() / heightPx).coerceIn(0f, 1f)

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 1f - topAlpha),
                        Color.Black
                    ),
                    startY = 0f,
                    endY = heightPx
                ),
                blendMode = BlendMode.DstIn
            )

            val remainingScroll = scrollState.maxValue - scrollState.value
            val bottomAlpha = (remainingScroll.toFloat() / heightPx).coerceIn(0f, 1f)

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black,
                        Color.Black.copy(alpha = 1f - bottomAlpha)
                    ),
                    startY = size.height - heightPx,
                    endY = size.height
                ),
                blendMode = BlendMode.DstIn
            )
        }
}

fun Modifier.geoTowerLazyListFadingEdge(
    lazyListState: LazyListState,
    fadeHeight: Dp = GeoTowerFadingEdgeHeight
): Modifier {
    if (!AppConfig.isBlurEnabled.value || !PowerProfile.richAnimations) return this

    return this
        .graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
            val heightPx = fadeHeight.toPx()
            val isFirstItemVisible = lazyListState.firstVisibleItemIndex == 0
            val topAlpha = if (!isFirstItemVisible) {
                1f
            } else {
                (lazyListState.firstVisibleItemScrollOffset.toFloat() / heightPx).coerceIn(0f, 1f)
            }
            val bottomAlpha = if (lazyListState.canScrollForward) 1f else 0f
            renderEffect = buildProgressiveEdgeBlurEffect(
                heightPx = size.height,
                fadeHeightPx = heightPx,
                topStrength = topAlpha,
                bottomStrength = bottomAlpha
            )
        }
        .drawWithContent {
            drawContent()

            val heightPx = fadeHeight.toPx()
            val isFirstItemVisible = lazyListState.firstVisibleItemIndex == 0
            val topAlpha = if (!isFirstItemVisible) {
                1f
            } else {
                (lazyListState.firstVisibleItemScrollOffset.toFloat() / heightPx).coerceIn(0f, 1f)
            }

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 1f - topAlpha),
                        Color.Black
                    ),
                    startY = 0f,
                    endY = heightPx
                ),
                blendMode = BlendMode.DstIn
            )

            val bottomAlpha = if (lazyListState.canScrollForward) 1f else 0f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black,
                        Color.Black.copy(alpha = 1f - bottomAlpha)
                    ),
                    startY = size.height - heightPx,
                    endY = size.height
                ),
                blendMode = BlendMode.DstIn
            )
        }
}

fun Modifier.settingsPopupFadingEdge(scrollState: ScrollState): Modifier {
    return geoTowerFadingEdge(scrollState, requireScrollableContent = true)
}

/**
 * Fondu de la page qui porte la palette de couleurs (Réglages ▸ Apparence).
 *
 * Le premier lancement ne l'utilise plus : il applique [geoTowerFadingEdge] à toutes ses pages,
 * comme n'importe quel conteneur défilant de l'app.
 */
fun Modifier.colorPaletteFadingEdge(scrollState: ScrollState): Modifier {
    return geoTowerFadingEdge(scrollState)
}
