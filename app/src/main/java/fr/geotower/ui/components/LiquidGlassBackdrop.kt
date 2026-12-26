package fr.geotower.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.GlassEffectMode
import fr.geotower.utils.PowerProfile

/**
 * Retourne vrai si un effet de verre / flou (Dépoli ou Liquid Glass) est activé.
 */
fun isGlassEffectEnabled(): Boolean = AppConfig.glassEffectMode != GlassEffectMode.OFF

/**
 * Retourne vrai si le style visuel Liquid Glass (réfraction optique + reflets spéculaires)
 * est activé. Conservé avec le paramètre [useOneUi] pour compatibilité des appelants.
 */
@Suppress("UNUSED_PARAMETER")
fun isLiquidGlassEnabled(useOneUi: Boolean): Boolean =
    AppConfig.glassEffectMode == GlassEffectMode.LIQUID_GLASS

/**
 * Retourne vrai si l'appareil prend en charge le flou GPU temps réel (Android 12+).
 * La réfraction optique AGSL s'active en plus automatiquement sur Android 13+.
 */
fun isLiveLiquidGlassSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Retourne vrai si le rendu de verre temps réel (flou GPU Dépoli ou Liquid Glass avec
 * réfraction AGSL) est actuellement actif et pris en charge.
 * Découplé de la barre de navigation inférieure afin d'alimenter également les cartes
 * et la bannière d'upload globale.
 */
@Suppress("UNUSED_PARAMETER")
fun isLiveLiquidGlassActive(useOneUi: Boolean): Boolean =
    isLiveLiquidGlassSupported() &&
        isGlassEffectEnabled() &&
        !PowerProfile.isEcoPlus

/**
 * Facteur d'échelle adaptatif du rayon de flou GPU selon le profil énergétique [PowerProfile] :
 * - Normal : `1f` (flou complet)
 * - Éco (équilibré) : `0.65f` (coût GPU réduit)
 * - Éco+ (agressif) : `0f` (flou temps réel désactivé)
 */
fun adaptiveGlassBlurScale(): Float = when {
    PowerProfile.isEcoPlus -> 0f
    PowerProfile.isEco -> 0.65f
    else -> 1f
}

/**
 * Vérifie de manière sûre si le flou système inter-fenêtres (Android 12+) est autorisé
 * (ex. désactivé par l'option d'accessibilité « Réduire les effets de flou » ou l'économie
 * d'énergie constructeur). Retourne `true` en prévisualisation Compose ou si le service
 * système n'est pas disponible (ex. tests unitaires JVM).
 */
@Composable
internal fun isSystemCrossWindowBlurEnabled(): Boolean {
    if (LocalInspectionMode.current) return true
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val context = LocalContext.current
    return remember(context) {
        try {
            context.getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled ?: true
        } catch (_: Throwable) {
            true
        }
    }
}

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
    var isRecording: Boolean = false
}

val LocalLiquidGlassBackdrop = compositionLocalOf<LiquidGlassBackdropState?> { null }

@Composable
fun rememberLiquidGlassBackdropState(enabled: Boolean): LiquidGlassBackdropState {
    val layer = rememberGraphicsLayer()
    val state = remember(layer) { LiquidGlassBackdropState(layer) }
    SideEffect {
        state.isRecordingEnabled = enabled
        if (!enabled) {
            state.hasRecorded = false
        }
    }
    return state
}

/**
 * Enregistre le contenu dessiné par ce nœud dans [state] lorsque l'effet Liquid Glass
 * temps réel est actif. Ne coûte rien lorsqu'il est désactivé.
 */
fun Modifier.liquidGlassBackdropSource(state: LiquidGlassBackdropState?): Modifier {
    if (state == null || !state.isRecordingEnabled) return this
    return this
        .onGloballyPositioned { coords ->
            if (!coords.isAttached) return@onGloballyPositioned
            val pos = coords.positionInWindow()
            if (pos != state.originInWindow) {
                state.originInWindow = pos
            }
        }
        .drawWithCache {
            onDrawWithContent {
                if (size.width <= 0f || size.height <= 0f || state.isRecording) {
                    drawContent()
                    return@onDrawWithContent
                }
                state.isRecording = true
                try {
                    state.layer.record {
                        this@onDrawWithContent.drawContent()
                    }
                    state.hasRecorded = true
                } finally {
                    state.isRecording = false
                }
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
    modifier: Modifier = Modifier,
    withRefraction: Boolean = true
) {
    if (backdrop == null || !backdrop.isRecordingEnabled || !isLiveLiquidGlassSupported() || !isSystemCrossWindowBlurEnabled()) return

    var capsuleOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var capsuleSize by remember { mutableStateOf(IntSize.Zero) }

    val renderEffect = remember(capsuleSize, blurRadiusPx, withRefraction) {
        buildLiquidGlassRenderEffect(
            size = capsuleSize,
            blurRadiusPx = blurRadiusPx,
            withRefraction = withRefraction
        )
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                if (!coords.isAttached) return@onGloballyPositioned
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
                    if (backdrop.hasRecorded && !backdrop.isRecording) {
                        // Coordonnées 1:1 conservées volontairement : un sous-échantillonnage 0.5x
                        // dans ce DrawScope réduirait le contenu par rapport à la capsule et
                        // décalerait l'alignement origine/clip ainsi que les shaders AGSL
                        // paramétrés en pixels locaux (uResolution). La réduction de coût GPU
                        // passe donc par adaptiveGlassBlurScale() sur le rayon de flou.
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
    blurRadiusPx: Float,
    withRefraction: Boolean = true
): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val safeBlur = if (blurRadiusPx.isFinite()) blurRadiusPx.coerceAtLeast(1f) else 1f
    val blurEffect = AndroidRenderEffect.createBlurEffect(
        safeBlur,
        safeBlur,
        Shader.TileMode.CLAMP
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && size.width > 0 && size.height > 0) {
        if (withRefraction) {
            val agslEffect = createAgslLiquidGlassEffect(
                width = size.width.toFloat(),
                height = size.height.toFloat(),
                blurEffect = blurEffect
            )
            if (agslEffect != null) {
                return agslEffect.asComposeRenderEffect()
            }
        } else {
            val grainEffect = createFrostedGrainEffect(blurEffect)
            if (grainEffect != null) {
                return grainEffect.asComposeRenderEffect()
            }
        }
    }
    return blurEffect.asComposeRenderEffect()
}

/**
 * Surface réutilisable prenant automatiquement l'aspect Liquid Glass (verre translucide,
 * reflet spéculaire, bordure lumineuse, ombre douce et suivi du curseur de transparence)
 * lorsque le mode One UI + Liquid Glass sont activés.
 *
 * [useLiveBackdrop] ne doit être activé que pour les éléments dessinés *hors* de la zone
 * enregistrée par [liquidGlassBackdropSource] (ex. barres de navigation, bannières globales).
 */
@Composable
fun LiquidGlassSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    fallbackColor: Color = MaterialTheme.colorScheme.surface,
    fallbackContentColor: Color = MaterialTheme.colorScheme.onSurface,
    fallbackBorder: BorderStroke? = null,
    fallbackShadowElevation: Dp = 0.dp,
    fallbackTonalElevation: Dp = 0.dp,
    glassContentColor: Color = fallbackContentColor,
    glassShadowElevation: Dp = 8.dp,
    useLiveBackdrop: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val uiStyle = LocalGeoTowerUiStyle.current
    val glassMode = AppConfig.glassEffectMode
    val isLiquidMode = glassMode == GlassEffectMode.LIQUID_GLASS
    val isFrostedMode = glassMode == GlassEffectMode.FROSTED
    if (glassMode == GlassEffectMode.OFF) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = fallbackColor,
            contentColor = fallbackContentColor,
            border = fallbackBorder,
            shadowElevation = fallbackShadowElevation,
            tonalElevation = fallbackTonalElevation
        ) {
            Box(content = content)
        }
        return
    }

    val isDark = uiStyle.isDark
    val isOled = uiStyle.isOled
    val opacity = AppConfig.floatingUiOpacityProgress
    val backdrop = if (useLiveBackdrop) LocalLiquidGlassBackdrop.current else null
    val systemBlurEnabled = isSystemCrossWindowBlurEnabled()
    val hasLiveBackdrop = useLiveBackdrop &&
        systemBlurEnabled &&
        backdrop != null &&
        backdrop.isRecordingEnabled &&
        isLiveLiquidGlassSupported()
    // En mode Dépoli sans flou temps réel derrière, conserver la Surface fallback standard
    // pour préserver une lisibilité sobre et ne pas imposer les reflets Liquid Glass.
    if (isFrostedMode && !hasLiveBackdrop) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = fallbackColor,
            contentColor = fallbackContentColor,
            border = fallbackBorder,
            shadowElevation = fallbackShadowElevation,
            tonalElevation = fallbackTonalElevation
        ) {
            Box(content = content)
        }
        return
    }
    // Sans flou temps réel derrière (éléments à l'intérieur de NavHost), on garde un fond
    // dépoli plus soutenu pour préserver la netteté et le contraste sur les cartes et listes.
    val glassAlphaScale = if (hasLiveBackdrop) {
        if (isFrostedMode) 0.34f + 0.66f * opacity else 0.14f + 0.86f * opacity
    } else {
        0.68f + 0.32f * opacity
    }
    val glassRimAlphaScale = if (hasLiveBackdrop) {
        if (isFrostedMode) 0.25f + 0.30f * opacity else 0.40f + 0.60f * opacity
    } else {
        0.55f + 0.45f * opacity
    }
    val glassSheenAlphaScale = if (hasLiveBackdrop) {
        if (isFrostedMode) 0f else 0.20f + 0.72f * opacity
    } else {
        0.35f + 0.40f * opacity
    }
    val baseBlurRadiusPx = with(LocalDensity.current) { uiStyle.sizing.component(16.dp).toPx() }
    val scaledBlurPx = baseBlurRadiusPx * adaptiveGlassBlurScale()
    val blurRadiusPx = if (scaledBlurPx.isFinite()) scaledBlurPx.coerceAtLeast(1f) else 1f
    val outerBrush = liquidGlassOuterBrush(
        isDark = isDark,
        isOled = isOled,
        alphaScale = glassAlphaScale,
        hasLiveBackdrop = hasLiveBackdrop
    )
    val rimBrush = liquidGlassOuterRimBrush(isDark = isDark, alphaScale = glassRimAlphaScale)
    val sheenBrush = liquidGlassInnerSheenBrush(isDark = isDark, isOled = isOled, alphaScale = glassSheenAlphaScale)
    val effectiveShadow = if (hasLiveBackdrop) glassShadowElevation else glassShadowElevation.coerceAtMost(4.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                // Pas de shadowElevation HWUI sur une surface vitrée translucide : l'ombre
                // matérielle Android traverse le verre et crée une tache grise sale au centre.
                this.shadowElevation = 0f
                this.shape = shape
                this.clip = true
            }
    ) {
        if (hasLiveBackdrop) {
            LiquidGlassBackdropLayer(
                backdrop = backdrop,
                shape = shape,
                blurRadiusPx = blurRadiusPx,
                withRefraction = isLiquidMode,
                modifier = Modifier.matchParentSize()
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(outerBrush)
                .then(if (isLiquidMode) Modifier.background(sheenBrush) else Modifier)
                .border(BorderStroke(0.85.dp, rimBrush), shape)
        )
        CompositionLocalProvider(LocalContentColor provides glassContentColor) {
            content()
        }
    }
}

/**
 * Styles partagés d'effet "Liquid Glass" (surface translucide, reflet spéculaire diagonal
 * et lentille active) pour l'ensemble de l'interface One UI.
 * Sur Android 12+ (flou GPU) et Android 13+ (réfraction AGSL), le fond s'éclaircit pour
 * laisser transparaître le contenu flouté en temps réel.
 */
internal fun liquidGlassOuterBrush(
    isDark: Boolean,
    isOled: Boolean,
    alphaScale: Float,
    hasLiveBackdrop: Boolean = false
): Brush {
    val t = alphaScale.coerceIn(0f, 1f)
    val baseTop = if (hasLiveBackdrop) {
        if (isDark) 0.56f else 0.68f
    } else {
        if (isDark) 0.68f else 0.80f
    }
    val baseBottom = if (hasLiveBackdrop) {
        if (isDark) 0.72f else 0.82f
    } else {
        if (isDark) 0.84f else 0.92f
    }
    // At 100% slider (t = 1f), reach full opacity (1f) like the opaque bars and buttons.
    val topAlpha = (if (t >= 0.999f) 1f else baseTop * t + (1f - baseTop) * (t * t)).coerceIn(0f, 1f)
    val bottomAlpha = (if (t >= 0.999f) 1f else baseBottom * t + (1f - baseBottom) * (t * t)).coerceIn(0f, 1f)
    return when {
        isDark && isOled -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF09090B).copy(alpha = (topAlpha * 1.12f).coerceAtMost(0.94f)),
                Color(0xFF000000).copy(alpha = (bottomAlpha * 1.15f).coerceAtMost(0.98f))
            )
        )
        isDark -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF34333E).copy(alpha = topAlpha),
                Color(0xFF1E1D25).copy(alpha = bottomAlpha)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFFFF).copy(alpha = topAlpha),
                Color(0xFFEEF1F7).copy(alpha = bottomAlpha)
            )
        )
    }
}

internal fun liquidGlassInnerSheenBrush(
    isDark: Boolean,
    isOled: Boolean = false,
    alphaScale: Float = 1f
): Brush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = (if (isDark && isOled) 0.06f else if (isDark) 0.14f else 0.45f) * alphaScale),
    0.38f to Color.White.copy(alpha = (if (isDark && isOled) 0.0f else if (isDark) 0.02f else 0.08f) * alphaScale),
    1f to Color.Transparent
)

internal fun liquidGlassOuterRimBrush(isDark: Boolean, alphaScale: Float): Brush = Brush.linearGradient(
    colors = if (isDark) {
        listOf(
            Color.White.copy(alpha = 0.46f * alphaScale),
            Color.White.copy(alpha = 0.10f * alphaScale),
            Color.White.copy(alpha = 0.08f * alphaScale),
            Color.White.copy(alpha = 0.28f * alphaScale)
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.92f * alphaScale),
            Color(0xFFCFD6E4).copy(alpha = 0.45f * alphaScale),
            Color(0xFFBFC8DA).copy(alpha = 0.35f * alphaScale),
            Color.White.copy(alpha = 0.78f * alphaScale)
        )
    }
)

internal fun liquidGlassPillBrush(
    isDark: Boolean,
    alphaScale: Float,
    isOled: Boolean = false
): Brush = if (isDark && isOled) {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.16f * alphaScale),
            Color.White.copy(alpha = 0.08f * alphaScale),
            Color.White.copy(alpha = 0.04f * alphaScale)
        )
    )
} else if (isDark) {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.34f * alphaScale),
            Color.White.copy(alpha = 0.18f * alphaScale),
            Color.White.copy(alpha = 0.12f * alphaScale)
        )
    )
} else {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.96f * alphaScale),
            Color(0xFFF3F6FC).copy(alpha = 0.80f * alphaScale),
            Color(0xFFE5EAF4).copy(alpha = 0.72f * alphaScale)
        )
    )
}

internal fun liquidGlassPillRimBrush(
    isDark: Boolean,
    alphaScale: Float = 1f
): Brush = Brush.verticalGradient(
    colors = if (isDark) {
        listOf(
            Color.White.copy(alpha = 0.68f * alphaScale),
            Color.White.copy(alpha = 0.16f * alphaScale),
            Color.White.copy(alpha = 0.34f * alphaScale)
        )
    } else {
        listOf(
            Color.White.copy(alpha = 1f * alphaScale),
            Color(0xFFD7DEEC).copy(alpha = 0.45f * alphaScale),
            Color.White.copy(alpha = 0.84f * alphaScale)
        )
    }
)

/**
 * Construit un effet de lentille optique AGSL (Android 13+) fidèle au comportement Liquid Glass :
 * le centre reste parfaitement net et plat, seule la couronne périphérique (biseau) réfracte
 * et sépare légèrement les couleurs (dispersion chromatique) lorsque le texte passe sur le bord.
 */
fun buildLiquidGlassLensRenderEffect(
    size: IntSize
): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    if (size.width <= 0 || size.height <= 0) return null
    return try {
        val shader = RuntimeShader(LIQUID_GLASS_LENS_SHADER)
        val width = size.width.toFloat()
        val height = size.height.toFloat()
        val minDim = minOf(width, height)
        shader.setFloatUniform("uResolution", width, height)
        shader.setFloatUniform("uCornerRadius", minDim * 0.5f)
        shader.setFloatUniform("uBevelWidth", (minDim * 0.14f).coerceIn(8f, 20f))
        shader.setFloatUniform("uWarpStrength", (minDim * 0.07f).coerceIn(3f, 9f))
        shader.setFloatUniform("uAberration", 0.75f)
        AndroidRenderEffect.createRuntimeShaderEffect(shader, "uContent").asComposeRenderEffect()
    } catch (_: Throwable) {
        null
    }
}

private const val LIQUID_GLASS_LENS_SHADER = """
    uniform shader uContent;
    uniform float2 uResolution;
    uniform float uCornerRadius;
    uniform float uBevelWidth;
    uniform float uWarpStrength;
    uniform float uAberration;

    half4 main(float2 fragCoord) {
        float2 halfSize = uResolution * 0.5;
        float2 p = fragCoord - halfSize;
        float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
        float2 q = abs(p) - halfSize + float2(uCornerRadius);
        float2 qMax = max(q, float2(0.0));
        float qLen = length(qMax);
        float d = min(max(q.x, q.y), 0.0) + qLen - uCornerRadius;

        // Centre plat et parfaitement net : 0 déformation, 1 seule lecture texture
        float t = clamp(1.0 + d / max(uBevelWidth, 1.0), 0.0, 1.0);
        if (t <= 0.001) {
            return uContent.eval(fragCoord);
        }

        // Normale analytique dirigée vers l'extérieur du biseau
        float2 nLocal = qLen > 0.0001
            ? (qMax / qLen)
            : (q.x > q.y ? float2(1.0, 0.0) : float2(0.0, 1.0));
        float2 n = nLocal * s;

        // Courbe de ménisque lisse concentrée strictement sur le bord
        float bend = t * t * (3.0 - 2.0 * t);
        float2 warp = -n * (bend * uWarpStrength);
        float2 chroma = n * (bend * uAberration);

        float2 maxCoord = max(uResolution - float2(1.0), float2(0.0));
        float2 sampleBase = clamp(fragCoord + warp, float2(0.0), maxCoord);
        float2 sampleR = clamp(sampleBase + chroma, float2(0.0), maxCoord);
        float2 sampleB = clamp(sampleBase - chroma, float2(0.0), maxCoord);

        half4 baseCol = uContent.eval(sampleBase);
        half r = clamp(uContent.eval(sampleR).r, 0.0, baseCol.a);
        half b = clamp(uContent.eval(sampleB).b, 0.0, baseCol.a);
        return half4(r, baseCol.g, b, baseCol.a);
    }
"""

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

        float2 maxCoord = max(uResolution - float2(1.0), float2(0.0));
        float2 sampleBase = clamp(fragCoord + offset, float2(0.0), maxCoord);
        float2 sampleR = clamp(sampleBase + chroma, float2(0.0), maxCoord);
        float2 sampleB = clamp(sampleBase - chroma, float2(0.0), maxCoord);

        half r = uContent.eval(sampleR).r;
        half4 g = uContent.eval(sampleBase);
        half b = uContent.eval(sampleB).b;

        float rimGlow = bend * bend * clamp(-n.y * 0.5 + 0.5, 0.0, 1.0) * 0.10;
        // Grain anti-banding très subtil (~2%) prémultiplié par alpha
        float noise = (fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5) * 0.022;
        float delta = (rimGlow + noise) * g.a;
        return half4(
            clamp(r + delta, 0.0, g.a),
            clamp(g.g + delta, 0.0, g.a),
            clamp(b + delta, 0.0, g.a),
            g.a
        );
    }
"""

/**
 * Shader AGSL léger (Android 13+) ajoutant un grain anti-banding subtil par-dessus un flou
 * dépoli pur (sans réfraction optique ni dispersion chromatique).
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createFrostedGrainEffect(
    blurEffect: AndroidRenderEffect
): AndroidRenderEffect? {
    return try {
        val shader = RuntimeShader(FROSTED_GRAIN_AGSL_SHADER)
        val grainEffect = AndroidRenderEffect.createRuntimeShaderEffect(shader, "uContent")
        AndroidRenderEffect.createChainEffect(grainEffect, blurEffect)
    } catch (_: Throwable) {
        null
    }
}

private const val FROSTED_GRAIN_AGSL_SHADER = """
    uniform shader uContent;

    half4 main(float2 fragCoord) {
        half4 c = uContent.eval(fragCoord);
        float noise = (fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5) * 0.022 * c.a;
        return half4(
            clamp(c.r + noise, 0.0, c.a),
            clamp(c.g + noise, 0.0, c.a),
            clamp(c.b + noise, 0.0, c.a),
            c.a
        );
    }
"""
