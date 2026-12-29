package fr.geotower.wear.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.geotower.wear.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import fr.geotower.wear.data.model.DataSourceMode

@Composable
fun SourceToggleChip(
    currentMode: DataSourceMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shortLabel = when (currentMode) {
        DataSourceMode.AUTO -> stringResource(R.string.wear_settings_source_auto_short)
        DataSourceMode.PHONE_LOCAL -> stringResource(R.string.wear_settings_source_phone_short)
        DataSourceMode.WEB_API -> stringResource(R.string.wear_settings_source_web_short)
    }
    Chip(
        onClick = onToggle,
        label = {
            Text(
                text = stringResource(R.string.wear_source_chip_label, shortLabel),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        secondaryLabel = {
            Text(
                text = when (currentMode) {
                    DataSourceMode.AUTO -> stringResource(R.string.wear_settings_source_auto_desc)
                    DataSourceMode.PHONE_LOCAL -> stringResource(R.string.wear_source_chip_phone_offline)
                    DataSourceMode.WEB_API -> stringResource(R.string.wear_source_chip_web_direct)
                },
                fontSize = 9.sp,
                color = MaterialTheme.colors.onSurfaceVariant
            )
        },
        colors = ChipDefaults.secondaryChipColors(),
        modifier = modifier.fillMaxWidth()
    )
}
