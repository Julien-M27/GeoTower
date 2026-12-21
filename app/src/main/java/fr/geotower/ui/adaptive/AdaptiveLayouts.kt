package fr.geotower.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Largeur lisible recommandée sur tablettes / mode bureau pour éviter l'étirement des formulaires. */
val AdaptiveReadableMaxWidth: Dp = 840.dp

/**
 * Limite la largeur maximale d'un contenu sur grand écran (tablette, foldable déplié, bureau)
 * afin d'éviter des lignes de texte ou champs de saisie excessivement larges (critère Tier 2).
 */
fun Modifier.adaptiveReadableWidth(maxWidth: Dp = AdaptiveReadableMaxWidth): Modifier =
    this.widthIn(max = maxWidth)

/** Curseur main au survol souris / trackpad pour les éléments interactifs personnalisés. */
fun Modifier.desktopPointerCursor(): Modifier = this.pointerHoverIcon(PointerIcon.Hand)

/**
 * Mise en page adaptée à la posture chevalet (*tabletop*) sur appareils pliables :
 * place [topContent] au-dessus de la charnière horizontale et [bottomContent] en dessous,
 * en respectant l'épaisseur physique de la charnière ([GeoTowerAdaptiveInfo.hingeThicknessPx]).
 */
@Composable
fun GeoTowerTabletopLayout(
    topContent: @Composable () -> Unit,
    bottomContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    adaptiveInfo: GeoTowerAdaptiveInfo = LocalGeoTowerAdaptiveInfo.current
) {
    val density = LocalDensity.current
    val topWeight = (adaptiveInfo.horizontalHingeCenterFraction ?: 0.5f)
        .coerceIn(MIN_SPLIT_PANE_FRACTION, MAX_SPLIT_PANE_FRACTION)
    val bottomWeight = (1f - topWeight).coerceIn(MIN_SPLIT_PANE_FRACTION, MAX_SPLIT_PANE_FRACTION)
    val hingeSpacer = with(density) { adaptiveInfo.hingeThicknessPx.coerceAtLeast(0).toDp() }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(topWeight)
        ) {
            topContent()
        }
        if (hingeSpacer > 0.dp) {
            Spacer(modifier = Modifier.height(hingeSpacer))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(bottomWeight)
        ) {
            bottomContent()
        }
    }
}
