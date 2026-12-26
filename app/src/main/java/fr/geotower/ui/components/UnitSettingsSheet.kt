package fr.geotower.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.geotower.R
import fr.geotower.services.LiveTrackingController
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitSettingsSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE) }

    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow

    var currentDistance by remember { mutableIntStateOf(AppConfig.distanceUnit.intValue) }
    var currentSpeed by remember { mutableIntStateOf(AppConfig.speedUnit.intValue) }
    val scrollState = rememberScrollState()

    // Fonction locale de sauvegarde propre à la feuille
    fun saveUnit(key: String, configState: MutableIntState, value: Int) {
        configState.intValue = value
        prefs.edit().putInt(key, value).apply()
        if (key == "distance_unit") {
            LiveTrackingController.refreshNotification(context)
        }

        // ✅ NOUVEAU : On force le rafraîchissement silencieux du widget en arrière-plan !
        // Dès que l'utilisateur change l'unité, le widget recalcule ses distances.
        val request = androidx.work.OneTimeWorkRequestBuilder<fr.geotower.widget.AntennaWidgetWorker>().build()
        androidx.work.WorkManager.getInstance(context).enqueueUniqueWork(
            "widget_unit_refresh",
            androidx.work.ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = sheetBgColor) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp))
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(24.dp)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text(text = stringResource(R.string.settings_units_title), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Spacer(Modifier.width(sizing.spacing(48.dp)))
            }

            Text(text = stringResource(R.string.appstrings_distance_label), style = sizing.textStyle(MaterialTheme.typography.titleMedium), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = sizing.spacing(8.dp), start = sizing.spacing(8.dp)))
            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                UnitOptionItem(stringResource(R.string.appstrings_unit_km), currentDistance == 0, useOneUi, bubbleColor) { currentDistance = 0; saveUnit("distance_unit", AppConfig.distanceUnit, 0) }
                UnitOptionItem(stringResource(R.string.appstrings_unit_mi), currentDistance == 1, useOneUi, bubbleColor) { currentDistance = 1; saveUnit("distance_unit", AppConfig.distanceUnit, 1) }
            }

            Spacer(Modifier.height(sizing.spacing(24.dp)))

            Text(text = stringResource(R.string.appstrings_speed_label), style = sizing.textStyle(MaterialTheme.typography.titleMedium), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = sizing.spacing(8.dp), start = sizing.spacing(8.dp)))
            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                UnitOptionItem(stringResource(R.string.appstrings_unit_kmh), currentSpeed == 0, useOneUi, bubbleColor) { currentSpeed = 0; saveUnit("speed_unit", AppConfig.speedUnit, 0) }
                UnitOptionItem(stringResource(R.string.appstrings_unit_mph), currentSpeed == 1, useOneUi, bubbleColor) { currentSpeed = 1; saveUnit("speed_unit", AppConfig.speedUnit, 1) }
            }
            Spacer(Modifier.height(sizing.spacing(16.dp)))
        }
    }
}

@Composable
internal fun UnitOptionItem(name: String, isSelected: Boolean, useOneUi: Boolean, bubbleColor: Color, onClick: () -> Unit) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val accentColor = MaterialTheme.colorScheme.primary
    val bgColor = if (isSelected) accentColor.copy(alpha = 0.1f) else if (useOneUi) bubbleColor else Color.Transparent
    val border = if (useOneUi) { if (isSelected) BorderStroke(sizing.component(2.dp), accentColor) else null } else { BorderStroke(sizing.component(if (isSelected) 2.dp else 1.dp), if (isSelected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) }
    val shape = if (useOneUi) RoundedCornerShape(sizing.component(22.dp)) else RoundedCornerShape(sizing.component(12.dp))

    Surface(shape = shape, border = border, color = bgColor, modifier = Modifier.fillMaxWidth().height(sizing.component(56.dp)).clickable { onClick() }) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Text(text = name, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
            if (useOneUi) { OneUiRadioButton(isSelected, onClick) } else { RadioButton(selected = isSelected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = accentColor)) }
        }
    }
}
