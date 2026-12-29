package fr.geotower.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetState
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import fr.geotower.ui.theme.LocalGeoTowerUiStyle

/**
 * Drop-in replacement pour [AlertDialog] compatible Liquid Glass :
 * - si One UI + Liquid Glass sont désactivés, délègue à l'[AlertDialog] Material 3 standard ;
 * - si Liquid Glass est activé, affiche la boîte de dialogue dans une [LiquidGlassSurface]
 *   translucide avec reflet spéculaire, bordure lumineuse et contraste préservé.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeoTowerAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties()
) {
    val uiStyle = LocalGeoTowerUiStyle.current
    if (!isLiquidGlassEnabled(uiStyle.useOneUi)) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = {
                ApplyWindowBlurBehind()
                confirmButton()
            },
            modifier = modifier,
            dismissButton = dismissButton,
            icon = icon,
            title = title,
            text = text,
            shape = shape,
            containerColor = containerColor,
            iconContentColor = iconContentColor,
            titleContentColor = titleContentColor,
            textContentColor = textContentColor,
            tonalElevation = tonalElevation,
            properties = properties
        )
        return
    }

    val sizing = uiStyle.sizing
    val glassShape = RoundedCornerShape(sizing.component(28.dp))
    val resolvedContentColor = MaterialTheme.colorScheme.onSurface
    val resolvedTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        ApplyWindowBlurBehind()
        LiquidGlassSurface(
            modifier = modifier
                .widthIn(min = sizing.component(280.dp), max = sizing.component(560.dp))
                .fillMaxWidth(),
            shape = glassShape,
            fallbackColor = containerColor,
            fallbackContentColor = resolvedContentColor,
            fallbackTonalElevation = tonalElevation,
            glassContentColor = resolvedContentColor,
            glassShadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(sizing.spacing(24.dp))
            ) {
                icon?.let {
                    CompositionLocalProvider(LocalContentColor provides iconContentColor) {
                        Box(
                            modifier = Modifier
                                .padding(bottom = sizing.spacing(16.dp))
                                .align(Alignment.CenterHorizontally)
                        ) {
                            it()
                        }
                    }
                }
                title?.let {
                    CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
                        ProvideTextStyle(sizing.textStyle(MaterialTheme.typography.headlineSmall)) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = sizing.spacing(16.dp))
                                    .align(if (icon == null) Alignment.Start else Alignment.CenterHorizontally)
                            ) {
                                it()
                            }
                        }
                    }
                }
                text?.let {
                    CompositionLocalProvider(LocalContentColor provides resolvedTextColor) {
                        ProvideTextStyle(sizing.textStyle(MaterialTheme.typography.bodyMedium)) {
                            Box(
                                modifier = Modifier
                                    .weight(weight = 1f, fill = false)
                                    .padding(bottom = sizing.spacing(24.dp))
                                    .align(Alignment.Start)
                            ) {
                                it()
                            }
                        }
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
 * Drop-in replacement pour [ModalBottomSheet] compatible Liquid Glass :
 * - si One UI + Liquid Glass sont désactivés, délègue à [ModalBottomSheet] Material 3 standard ;
 * - si Liquid Glass est activé, rend le panneau dans une [LiquidGlassSurface] translucide
 *   en conservant la poignée, le scrim et les marges système.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeoTowerModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    sheetGesturesEnabled: Boolean = true,
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = 0.dp,
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.windowInsets },
    properties: ModalBottomSheetProperties = ModalBottomSheetDefaults.properties,
    content: @Composable ColumnScope.() -> Unit
) {
    val uiStyle = LocalGeoTowerUiStyle.current
    if (!isLiquidGlassEnabled(uiStyle.useOneUi)) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            sheetMaxWidth = sheetMaxWidth,
            sheetGesturesEnabled = sheetGesturesEnabled,
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            tonalElevation = tonalElevation,
            scrimColor = scrimColor,
            dragHandle = dragHandle,
            contentWindowInsets = contentWindowInsets,
            properties = properties,
            content = {
                ApplyWindowBlurBehind()
                content()
            }
        )
        return
    }

    val sizing = uiStyle.sizing
    val glassShape = RoundedCornerShape(
        topStart = sizing.component(28.dp),
        topEnd = sizing.component(28.dp)
    )
    val resolvedContentColor = MaterialTheme.colorScheme.onSurface

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        sheetMaxWidth = sheetMaxWidth,
        sheetGesturesEnabled = sheetGesturesEnabled,
        shape = glassShape,
        containerColor = Color.Transparent,
        contentColor = resolvedContentColor,
        tonalElevation = 0.dp,
        scrimColor = scrimColor,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        properties = properties
    ) {
        ApplyWindowBlurBehind()
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = glassShape,
            fallbackColor = containerColor,
            fallbackContentColor = resolvedContentColor,
            glassContentColor = resolvedContentColor,
            glassShadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(contentWindowInsets())
            ) {
                if (dragHandle != null) {
                    Box(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        dragHandle()
                    }
                }
                content()
            }
        }
    }
}
