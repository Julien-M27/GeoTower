package fr.geotower.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.geotower.R
import fr.geotower.ui.screens.emitters.OperatorGrid
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import fr.geotower.utils.OperatorColors

/**
 * Boîte de dialogue de désambiguïsation affichée lorsque plusieurs supports physiques
 * distincts partagent les mêmes coordonnées sur la carte.
 */
@Composable
fun <T> SupportChoiceDialog(
    choices: List<T>,
    supportIdOf: (T) -> String,
    operatorKeysOf: (T) -> List<String>,
    detailOf: (T) -> String?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    PaneAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.appstrings_support_picker_title, choices.size),
                fontWeight = FontWeight.Bold,
                style = sizing.textStyle(MaterialTheme.typography.titleLarge)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp)),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.appstrings_support_picker_message),
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                choices.forEach { choice ->
                    SupportChoiceRow(
                        supportId = supportIdOf(choice),
                        operatorKeys = operatorKeysOf(choice),
                        detail = detailOf(choice),
                        onClick = { onSelect(choice) }
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.appstrings_cancel))
            }
        }
    )
}

@Composable
private fun SupportChoiceRow(
    supportId: String,
    operatorKeys: List<String>,
    detail: String?,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    val subtitle = buildString {
        append(stringResource(R.string.appstrings_support_prefix))
        append(' ')
        append(supportId)
        detail?.trim()?.takeIf { it.isNotEmpty() }?.let {
            append(" · ")
            append(it)
        }
    }
    val operatorLabel = operatorKeys
        .mapNotNull { key -> OperatorColors.specForKey(key)?.label ?: key.takeIf { it.isNotBlank() } }
        .distinct()
        .joinToString(" · ")
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(10.dp))
        ) {
            OperatorGrid(operators = operatorKeys)
            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
            Column(modifier = Modifier.weight(1f)) {
                if (operatorLabel.isNotBlank()) {
                    Text(
                        text = operatorLabel,
                        style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(sizing.spacing(3.dp)))
                }
                Text(
                    text = subtitle,
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
