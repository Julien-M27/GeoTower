package fr.geotower.ui.components

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiSizing

@Composable
fun DialogDestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiSizing.current
    Button(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minWidth = sizing.component(84.dp), minHeight = sizing.component(44.dp)),
        shape = RoundedCornerShape(sizing.component(12.dp)),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Text(text = text, style = sizing.textStyle(MaterialTheme.typography.labelLarge), fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DialogNeutralButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiSizing.current
    Button(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minWidth = sizing.component(84.dp), minHeight = sizing.component(44.dp)),
        shape = RoundedCornerShape(sizing.component(12.dp)),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Text(text = text, style = sizing.textStyle(MaterialTheme.typography.labelLarge), fontWeight = FontWeight.Bold)
    }
}
