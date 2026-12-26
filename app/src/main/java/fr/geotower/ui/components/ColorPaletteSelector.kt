package fr.geotower.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.AppColorPalette
import fr.geotower.ui.theme.AppColorPaletteOptions
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.ui.theme.appPalettePreviewColors
import fr.geotower.utils.AppConfig
import androidx.compose.ui.res.stringResource
import fr.geotower.R

fun saveColorPalette(context: Context, palette: AppColorPalette) {
    AppConfig.colorPalette.value = palette.storageKey
    context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)
        .edit()
        .putString(AppConfig.PREF_COLOR_PALETTE, palette.storageKey)
        .apply()
}

@Composable
fun ColorPaletteTopBar(onBack: () -> Unit) {
    GeoTowerBackTopBar(
        title = stringResource(R.string.appstrings_color_palette_title),
        onBack = onBack,
        backgroundColor = MaterialTheme.colorScheme.background
    )
}

@Composable
fun ColorPaletteActionCard(
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val selectedPaletteKey by AppConfig.colorPalette
    val selectedPalette = AppColorPalette.fromKey(selectedPaletteKey)
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent

    Surface(
        onClick = onClick,
        shape = shape,
        border = border,
        color = cardBg,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sizing.spacing(16.dp)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.appstrings_color_palette_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.common_current_value, colorPaletteName(selectedPalette)),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorPaletteSwatches(
                    colors = previewColorsFor(selectedPalette),
                    dotSize = sizing.component(18.dp),
                    spacing = sizing.spacing(4.dp)
                )
                Spacer(Modifier.width(sizing.spacing(12.dp)))
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(sizing.component(22.dp))
                )
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(sizing.component(24.dp))
                )
            }
        }
    }
}

@Composable
fun ColorPalettePickerContent(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    showHeader: Boolean = true,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val selectedPaletteKey by AppConfig.colorPalette
    val selectedPalette = AppColorPalette.fromKey(selectedPaletteKey)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding)
    ) {
        if (showHeader) {
            Text(
                text = stringResource(R.string.appstrings_color_source_title),
                style = sizing.textStyle(MaterialTheme.typography.headlineSmall),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
            Text(
                text = stringResource(R.string.appstrings_color_source_desc),
                style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(sizing.spacing(24.dp)))
        }

        Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))) {
            AppColorPaletteOptions.forEach { palette ->
                ColorPaletteOptionCard(
                    palette = palette,
                    selected = selectedPalette == palette,
                    useOneUi = useOneUi,
                    bubbleColor = bubbleColor,
                    onClick = { saveColorPalette(context, palette) }
                )
            }
        }
    }
}

@Composable
private fun ColorPaletteOptionCard(
    palette: AppColorPalette,
    selected: Boolean,
    useOneUi: Boolean,
    bubbleColor: Color,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val shape = if (useOneUi) RoundedCornerShape(sizing.component(28.dp)) else RoundedCornerShape(sizing.component(12.dp))
    val selectedColor = MaterialTheme.colorScheme.primary
    val cardColor = when {
        selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (useOneUi) 0.24f else 0.34f)
        useOneUi -> bubbleColor
        else -> Color.Transparent
    }
    val cardBorder = when {
        selected -> BorderStroke(sizing.component(2.dp), selectedColor)
        useOneUi -> null
        else -> BorderStroke(sizing.component(1.dp), MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        shape = shape,
        color = cardColor,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sizing.spacing(16.dp))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) selectedColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(sizing.component(50.dp))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (palette == AppColorPalette.Dynamic) Icons.Filled.AutoAwesome else Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = if (selected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(sizing.component(25.dp))
                        )
                    }
                }

                Spacer(Modifier.width(sizing.spacing(16.dp)))

                Column(Modifier.weight(1f)) {
                    Text(
                        text = colorPaletteName(palette),
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = colorPaletteDescription(palette),
                        style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (selected) {
                    Spacer(Modifier.width(sizing.spacing(12.dp)))
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = selectedColor,
                        modifier = Modifier.size(sizing.component(28.dp))
                    )
                }
            }

            Spacer(Modifier.height(sizing.spacing(14.dp)))

            ColorPaletteSwatches(
                colors = previewColorsFor(palette),
                dotSize = sizing.component(24.dp),
                spacing = sizing.spacing(10.dp)
            )

        }
    }
}

@Composable
private fun colorPaletteName(palette: AppColorPalette): String = when (palette) {
    AppColorPalette.Dynamic -> stringResource(R.string.appstrings_color_palette_dynamic_title)
    AppColorPalette.Baseline -> stringResource(R.string.appstrings_color_palette_baseline_title)
    AppColorPalette.Red -> stringResource(R.string.appstrings_color_palette_red_title)
    AppColorPalette.Green -> stringResource(R.string.appstrings_color_palette_green_title)
    AppColorPalette.Blue -> stringResource(R.string.appstrings_color_palette_blue_title)
    AppColorPalette.Cyan -> stringResource(R.string.appstrings_color_palette_cyan_title)
    AppColorPalette.Teal -> stringResource(R.string.appstrings_color_palette_teal_title)
    AppColorPalette.Indigo -> stringResource(R.string.appstrings_color_palette_indigo_title)
    AppColorPalette.Rose -> stringResource(R.string.appstrings_color_palette_rose_title)
    AppColorPalette.Amber -> stringResource(R.string.appstrings_color_palette_amber_title)
    AppColorPalette.Graphite -> stringResource(R.string.appstrings_color_palette_graphite_title)
    AppColorPalette.Custom -> stringResource(R.string.appstrings_color_palette_custom_title)
}

@Composable
private fun colorPaletteDescription(palette: AppColorPalette): String = when (palette) {
    AppColorPalette.Dynamic -> stringResource(R.string.appstrings_color_palette_dynamic_desc)
    AppColorPalette.Baseline -> stringResource(R.string.appstrings_color_palette_baseline_desc)
    AppColorPalette.Red -> stringResource(R.string.appstrings_color_palette_red_desc)
    AppColorPalette.Green -> stringResource(R.string.appstrings_color_palette_green_desc)
    AppColorPalette.Blue -> stringResource(R.string.appstrings_color_palette_blue_desc)
    AppColorPalette.Cyan -> stringResource(R.string.appstrings_color_palette_cyan_desc)
    AppColorPalette.Teal -> stringResource(R.string.appstrings_color_palette_teal_desc)
    AppColorPalette.Indigo -> stringResource(R.string.appstrings_color_palette_indigo_desc)
    AppColorPalette.Rose -> stringResource(R.string.appstrings_color_palette_rose_desc)
    AppColorPalette.Amber -> stringResource(R.string.appstrings_color_palette_amber_desc)
    AppColorPalette.Graphite -> stringResource(R.string.appstrings_color_palette_graphite_desc)
    AppColorPalette.Custom -> stringResource(R.string.appstrings_color_palette_custom_desc)
}

@Composable
private fun previewColorsFor(palette: AppColorPalette): List<Color> {
    return if (palette == AppColorPalette.Dynamic) {
        // L'aperçu dynamique utilise la palette réellement active pour mieux refléter le téléphone.
        listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.surfaceVariant
        )
    } else {
        appPalettePreviewColors(palette)
    }
}

@Composable
private fun ColorPaletteSwatches(
    colors: List<Color>,
    dotSize: androidx.compose.ui.unit.Dp,
    spacing: androidx.compose.ui.unit.Dp
) {
    Row(horizontalArrangement = Arrangement.spacedBy(spacing), verticalAlignment = Alignment.CenterVertically) {
        colors.forEach { color ->
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f), CircleShape)
            )
        }
    }
}
