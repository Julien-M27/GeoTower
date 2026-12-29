package fr.geotower.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import fr.geotower.ui.theme.LocalGeoTowerUiSizing

/**
 * Fraction de largeur occupée par le panneau courant (aligné à gauche).
 * Vaut `1f` en plein écran et `0.5f` lorsque le volet droit est ouvert en mode split.
 */
val LocalPaneWidthFraction = compositionLocalOf { 1f }

/**
 * Overlay modal confiné au conteneur parent (ex. la moitié carte en mode split sur Fold ou tablette),
 * au lieu d'une fenêtre `Dialog` système centrée sur tout l'écran et à cheval sur la pliure.
 */
@Composable
fun PaneScopedDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    BackHandler(enabled = dismissOnBackPress, onBack = onDismissRequest)
    val sizing = LocalGeoTowerUiSizing.current
    val paneWidthFraction = LocalPaneWidthFraction.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(paneWidthFraction)
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (dismissOnClickOutside) {
                        onDismissRequest()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = sizing.spacing(20.dp), vertical = sizing.spacing(24.dp))
                    .widthIn(max = 480.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                content = content
            )
        }
    }
}

/**
 * Équivalent d'`AlertDialog` Material 3 rendu dans le panneau courant via [PaneScopedDialog].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaneAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = RoundedCornerShape(28.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    titleContentColor: Color = MaterialTheme.colorScheme.onSurface,
    textContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val sizing = LocalGeoTowerUiSizing.current
    PaneScopedDialog(onDismissRequest = onDismissRequest) {
        LiquidGlassSurface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            fallbackColor = containerColor,
            fallbackContentColor = contentColorFor(containerColor),
            fallbackTonalElevation = 6.dp,
            fallbackShadowElevation = 8.dp,
            glassContentColor = titleContentColor,
            glassShadowElevation = 8.dp,
            useLiveBackdrop = false
        ) {
            Column(modifier = Modifier.padding(sizing.spacing(24.dp))) {
                if (title != null) {
                    Box(modifier = Modifier.padding(bottom = sizing.spacing(16.dp))) {
                        ProvideTextStyle(
                            value = sizing.textStyle(MaterialTheme.typography.headlineSmall).copy(color = titleContentColor),
                            content = title
                        )
                    }
                }
                if (text != null) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(bottom = sizing.spacing(24.dp))
                    ) {
                        ProvideTextStyle(
                            value = sizing.textStyle(MaterialTheme.typography.bodyMedium).copy(color = textContentColor),
                            content = text
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp), Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp)),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}

/**
 * Équivalent de `ModalBottomSheet` Material 3 confiné au conteneur parent (ex. la moitié carte
 * en mode split sur Fold ou tablette), sans créer de fenêtre plein écran à cheval sur la pliure.
 */
@Composable
fun PaneBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    BackHandler(onBack = onDismissRequest)
    val sizing = LocalGeoTowerUiSizing.current
    val paneWidthFraction = LocalPaneWidthFraction.current

    val bottomBarPadding = LocalGeoTowerBottomBarPadding.current
    val systemNavBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val effectiveBottomPadding = maxOf(systemNavBarBottom, bottomBarPadding)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f),
        contentAlignment = Alignment.BottomStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(paneWidthFraction)
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            LiquidGlassSurface(
                modifier = modifier
                    .statusBarsPadding()
                    .padding(top = 48.dp)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                fallbackColor = containerColor,
                fallbackContentColor = contentColorFor(containerColor),
                fallbackTonalElevation = 1.dp,
                fallbackShadowElevation = 8.dp,
                glassContentColor = contentColorFor(containerColor),
                glassShadowElevation = 8.dp,
                useLiveBackdrop = false
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = effectiveBottomPadding),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = sizing.spacing(12.dp), bottom = sizing.spacing(12.dp))
                            .width(sizing.component(32.dp))
                            .height(sizing.component(4.dp))
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                    )
                    content()
                }
            }
        }
    }
}
