package fr.geotower.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntSize
import fr.geotower.utils.AppConfig
import fr.geotower.utils.PowerProfile

/**
 * Retourne vrai si l'appareil prend en charge le flou GPU temps réel (Android 12+).
 * La réfraction optique AGSL s'active en plus automatiquement sur Android 13+.
 */
fun isLiveLiquidGlassSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Retourne vrai si le rendu Liquid Glass temps réel (flou + réfraction AGSL) est
 * actuellement actif et pris en charge.
 */
fun isLiveLiquidGlassActive(useOneUi: Boolean): Boolean =
    isLiveLiquidGlassSupported() &&
        useOneUi &&
        AppConfig.bottomNavLiquidGlass.value &&
        AppConfig.isBottomNavActive() &&
        !PowerProfile.isEcoPlus

/**
 * État partagé capturant le contenu affiché derrière la barre flottante / le rail One UI
 * afin de lui appliquer un flou et une réfraction optique en temps réel.
 */
@Stable
class LiquidGlassBackdropState internal constructor(
    val layer: GraphicsLayer
) {
    var originInWindow: Offset by mutableStateOf(Offset.Zero)
    var isRecordingEnabled: Boolean by mutableStateOf(false)
    var hasRecorded: Boolean = false
}

val LocalLiquidGlassBackdrop = compositionLocalOf<LiquidGlassBackdropState?> { null }

@Composable
fun rememberLiquidGlassBackdropState(enabled: Boolean): LiquidGlassBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidGlassBackdropState(layer) }.also { state ->
        state.isRecordingEnabled = enabled
        if (!enabled) {
            state.hasRecorded = false
        }
    }
}

/**
 * Enregistre le contenu dessiné par ce nœud dans [state] lorsque l'effet Liquid Glass
 * temps réel est actif. Ne coûte rien lorsqu'il est désactivé.
 */
fun Modifier.liquidGlassBackdropSource(state: LiquidGlassBackdropState?): Modifier {
    if (state == null || !state.isRecordingEnabled) return this
    return this
        .onGloballyPositioned { coords ->
            val pos = coords.positionInWindow()
            if (pos != state.originInWindow) {
                state.originInWindow = pos
            }
        }
        .drawWithCache {
            onDrawWithContent {
                state.layer.record {
                    this@onDrawWithContent.drawContent()
                }
                state.hasRecorded = true
                drawLayer(state.layer)
            }
        }
}

/**
 * Dessine la tranche d'arrière-plan située exactement sous la capsule et lui applique
 * un flou GPU (Android 12+) combiné à une réfraction optique AGSL + légère dispersion
 * chromatique sur les bords courbes (Android 13+).
 */
@Composable
fun LiquidGlassBackdropLayer(
    backdrop: LiquidGlassBackdropState?,
    shape: Shape,
    blurRadiusPx: Float,
    modifier: Modifier = Modifier
) {
    if (backdrop == null || !backdrop.isRecordingEnabled || !isLiveLiquidGlassSupported()) return

    var capsuleOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var capsuleSize by remember { mutableStateOf(IntSize.Zero) }

    val renderEffect = remember(capsuleSize, blurRadiusPx) {
        buildLiquidGlassRenderEffect(
            size = capsuleSize,
            blurRadiusPx = blurRadiusPx
        )
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val pos = coords.positionInWindow()
                if (pos != capsuleOriginInWindow) {
                    capsuleOriginInWindow = pos
                }
                if (coords.size != capsuleSize) {
                    capsuleSize = coords.size
                }
            }
            .clip(shape)
            .graphicsLayer {
                this.renderEffect = renderEffect
                this.clip = true
            }
            .drawWithCache {
                onDrawWithContent {
                    if (backdrop.hasRecorded) {
                        val dx = backdrop.originInWindow.x - capsuleOriginInWindow.x
                        val dy = backdrop.originInWindow.y - capsuleOriginInWindow.y
                        withTransform({
                            translate(left = dx, top = dy)
                        }) {
                            drawLayer(backdrop.layer)
                        }
                    }
                }
            }
    )
}

private fun buildLiquidGlassRenderEffect(
    size: IntSize,
    blurRadiusPx: Float
): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val safeBlur = blurRadiusPx.coerceAtLeast(1f)
    val blurEffect = AndroidRenderEffect.createBlurEffect(
        safeBlur,
        safeBlur,
        Shader.TileMode.CLAMP
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && size.width > 0 && size.height > 0) {
        val agslEffect = createAgslLiquidGlassEffect(
            width = size.width.toFloat(),
            height = size.height.toFloat(),
            blurEffect = blurEffect
        )
        if (agslEffect != null) {
            return agslEffect.asComposeRenderEffect()
        }
    }
    return blurEffect.asComposeRenderEffect()
}

/**
 * Shader AGSL (Android 13+) reproduisant la réfraction d'une lentille capsule arrondie
 * avec légère dispersion chromatique sur le biseau.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createAgslLiquidGlassEffect(
    width: Float,
    height: Float,
    blurEffect: AndroidRenderEffect
): AndroidRenderEffect? {
    return try {
        val shader = RuntimeShader(LIQUID_GLASS_AGSL_SHADER)
        val minDim = minOf(width, height)
        val cornerRadius = minDim * 0.5f
        val bevelWidth = (minDim * 0.18f).coerceAtLeast(8f)
        val refractionPx = (minDim * 0.032f).coerceIn(2f, 7f)

        shader.setFloatUniform("uResolution", width, height)
        shader.setFloatUniform("uCornerRadius", cornerRadius)
        shader.setFloatUniform("uBevelWidth", bevelWidth)
        shader.setFloatUniform("uRefractionStrength", refractionPx)
        shader.setFloatUniform("uAberration", 0.55f)

        val refractionEffect = AndroidRenderEffect.createRuntimeShaderEffect(shader, "uContent")
        AndroidRenderEffect.createChainEffect(refractionEffect, blurEffect)
    } catch (_: Throwable) {
        null
    }
}

private const val LIQUID_GLASS_AGSL_SHADER = """
    uniform shader uContent;
    uniform float2 uResolution;
    uniform float uCornerRadius;
    uniform float uBevelWidth;
    uniform float uRefractionStrength;
    uniform float uAberration;

    half4 main(float2 fragCoord) {
        float2 halfSize = uResolution * 0.5;
        float2 p = fragCoord - halfSize;
        float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
        float2 q = abs(p) - halfSize + float2(uCornerRadius);
        float2 qMax = max(q, float2(0.0));
        float qLen = length(qMax);
        float d = min(max(q.x, q.y), 0.0) + qLen - uCornerRadius;

        // Sortie rapide pour le centre plat (~75% des pixels) : 1 seule lecture texture
        float t = clamp(1.0 + d / max(uBevelWidth, 1.0), 0.0, 1.0);
        if (t <= 0.001) {
            return uContent.eval(fragCoord);
        }

        // Normale analytique (sans échantillonnage SDF multiple)
        float2 nLocal = qLen > 0.0001
            ? (qMax / qLen)
            : (q.x > q.y ? float2(1.0, 0.0) : float2(0.0, 1.0));
        float2 n = nLocal * s;

        float bend = t * t * (3.0 - 2.0 * t);
        float2 offset = -n * (bend * uRefractionStrength);
        float2 chroma = n * (bend * uAberration);

        float2 maxCoord = uResolution - float2(1.0);
        float2 sampleBase = clamp(fragCoord + offset, float2(0.0), maxCoord);
        float2 sampleR = clamp(sampleBase + chroma, float2(0.0), maxCoord);
        float2 sampleB = clamp(sampleBase - chroma, float2(0.0), maxCoord);

        half r = uContent.eval(sampleR).r;
        half4 g = uContent.eval(sampleBase);
        half b = uContent.eval(sampleB).b;

        float rimGlow = bend * bend * clamp(-n.y * 0.5 + 0.5, 0.0, 1.0) * 0.10;
        return half4(clamp(r + rimGlow, 0.0, 1.0), clamp(g.g + rimGlow, 0.0, 1.0), clamp(b + rimGlow, 0.0, 1.0), g.a);
    }
"""
