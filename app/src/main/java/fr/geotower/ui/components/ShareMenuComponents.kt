package fr.geotower.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiStyle

/**
 * Feuille modale de choix du thème d'export (clair / sombre), partagée entre les menus
 * de partage site mobile, support et radio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareThemeSelectionSheet(
    sheetState: SheetState,
    sheetBgColor: Color,
    title: String,
    lightLabel: String,
    lightDesc: String,
    darkLabel: String,
    darkDesc: String,
    useOneUi: Boolean,
    onDismiss: () -> Unit,
    onSelectTheme: (isDark: Boolean) -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    GeoTowerModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    bottom = sizing.spacing(48.dp),
                    start = sizing.spacing(16.dp),
                    end = sizing.spacing(16.dp)
                )
        ) {
            Text(
                text = title,
                style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = sizing.spacing(24.dp))
            )
            ThemeOptionItem(
                iconVector = Icons.Outlined.LightMode,
                label = lightLabel,
                subLabel = lightDesc,
                useOneUi = useOneUi
            ) { onSelectTheme(false) }
            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
            ThemeOptionItem(
                iconVector = Icons.Outlined.DarkMode,
                label = darkLabel,
                subLabel = darkDesc,
                useOneUi = useOneUi
            ) { onSelectTheme(true) }
        }
    }
}

/**
 * En-tête standard des feuilles de personnalisation de contenu d'image partagée.
 */
@Composable
internal fun ShareContentSheetHeader(
    title: String,
    onBackClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = sizing.spacing(16.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                modifier = Modifier.size(sizing.component(24.dp))
            )
        }
        Text(
            text = title,
            style = sizing.textStyle(MaterialTheme.typography.titleLarge),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.width(sizing.spacing(48.dp)))
    }
}

/**
 * Ligne réordonnable avec poignée de glisser-déposer et interrupteur dans les menus de partage.
 */
@Composable
internal fun ShareReorderableBlockRow(
    reorderState: ReorderableDragState<String>,
    blockId: String,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    itemHeight: Dp,
    moveContentDescription: String,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    ReorderableItemSlot(
        state = reorderState,
        item = blockId,
        shape = RoundedCornerShape(sizing.component(8.dp))
    ) { isDragged ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .background(
                    if (isDragged) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                    RoundedCornerShape(sizing.component(8.dp))
                )
                .padding(start = sizing.spacing(8.dp))
        ) {
            Icon(
                Icons.Default.DragHandle,
                contentDescription = moveContentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(sizing.component(20.dp))
            )
            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                color = MaterialTheme.colorScheme.onSurface
            )
            GeoTowerSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.scale(if (useOneUi) 0.85f else 0.8f),
                useOneUi = useOneUi
            )
        }
    }
}
