package fr.geotower.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import androidx.compose.ui.unit.sp
import fr.geotower.data.community.CommunityDataPreferences
import fr.geotower.data.api.SignalQuestOperators
import fr.geotower.data.api.SqSpeedtestData
import fr.geotower.utils.AppConfig
import fr.geotower.utils.LocalizedDateLabels

import java.util.Locale
import androidx.compose.ui.res.stringResource
import fr.geotower.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SpeedtestCard(
    operatorName: String?,
    speedtestData: SqSpeedtestData?,
    isLoading: Boolean,
    shape: Shape,
    bgColor: Color,
    contentColor: Color,
    onClick: (() -> Unit)? = null
) {
    // 1. Vérification du paramètre utilisateur (Affichage activé ?)
    if (!AppConfig.siteShowSpeedtest.value) return

    // 2. Vérification de l'opérateur supporté par SignalQuest
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, android.content.Context.MODE_PRIVATE)
    }
    val isCompatible = remember(prefs, operatorName) {
        SignalQuestOperators.supports(operatorName) &&
            CommunityDataPreferences.isSignalQuestSpeedtestEnabled(prefs, operatorName)
    }

    // Si l'opérateur n'est pas supporté, on ne dessine rien et le bloc disparaît
    if (!isCompatible) return

    val cardModifier = Modifier.fillMaxWidth()
    val cardColors = CardDefaults.cardColors(containerColor = bgColor, contentColor = contentColor)
    val cardElevation = CardDefaults.cardElevation(0.dp)

    if (onClick != null) {
        Card(
            onClick = onClick,
            shape = shape,
            colors = cardColors,
            elevation = cardElevation,
            modifier = cardModifier
        ) {
            SpeedtestCardContent(speedtestData, isLoading, contentColor)
        }
    } else {
        Card(
            shape = shape,
            colors = cardColors,
            elevation = cardElevation,
            modifier = cardModifier
        ) {
            SpeedtestCardContent(speedtestData, isLoading, contentColor)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SpeedtestCardContent(
    speedtestData: SqSpeedtestData?,
    isLoading: Boolean,
    contentColor: Color
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current

    Column(modifier = Modifier.padding(sizing.spacing(16.dp)).fillMaxWidth()) {

            // Titre du bloc
            Text(
                text = stringResource(R.string.appstrings_speedtest_title),
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = sizing.spacing(16.dp))
            )

            // État 1 : En cours de chargement (Appel API)
            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(sizing.component(60.dp)), contentAlignment = Alignment.Center) {
                    LoadingIndicator(modifier = Modifier.size(sizing.component(32.dp)))
                }
            }
            // État 2 : Aucun test de débit trouvé
            else if (speedtestData == null) {
                Text(
                    text = stringResource(R.string.appstrings_speedtest_no_data),
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    color = contentColor.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = sizing.spacing(8.dp))
                )
            }
            // État 3 : Données reçues avec succès !
            else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Colonne : Débit Descendant
                    SpeedStatColumn(
                        icon = Icons.Default.KeyboardArrowDown,
                        label = stringResource(R.string.appstrings_speedtest_download),
                        value = if (speedtestData.downloadSpeed != null) String.format(Locale.US, "%.1f", speedtestData.downloadSpeed) else "--",
                        unit = "Mbps",
                        color = Color(0xFF4CAF50) // Vert
                    )

                    // Colonne : Débit Montant
                    SpeedStatColumn(
                        icon = Icons.Default.KeyboardArrowUp,
                        label = stringResource(R.string.appstrings_speedtest_upload),
                        value = if (speedtestData.uploadSpeed != null) String.format(Locale.US, "%.1f", speedtestData.uploadSpeed) else "--",
                        unit = "Mbps",
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Colonne : Ping (Latence)
                    SpeedStatColumn(
                        icon = Icons.Default.Timer,
                        label = stringResource(R.string.appstrings_speedtest_ping),
                        value = if (speedtestData.ping != null) speedtestData.ping.toInt().toString() else "--",
                        unit = "ms",
                        color = Color(0xFFFF9800) // Orange
                    )
                }

                // Optionnel : Afficher la date du test si l'API la fournit
                if (!speedtestData.timestamp.isNullOrBlank()) {
                    val dateStr = speedtestData.timestamp.take(10) // YYYY-MM-DD
                    val parts = dateStr.split("-")
                    if (parts.size == 3) {
                        val year = parts[0]
                        val month = parts[1]
                        val day = parts[2].toInt().toString() // "07" -> "7"
                        val monthName = LocalizedDateLabels.monthName(context, month)
                        
                        Text(
                            text = "$day $monthName $year",
                            fontSize = sizing.text(12.sp),
                            color = contentColor.copy(alpha = 0.5f),
                            modifier = Modifier.padding(top = sizing.spacing(12.dp)).align(Alignment.End)
                        )
                    }
                }
            }
        }
}

// Petit sous-composant privé pour éviter de dupliquer le code des 3 colonnes
@Composable
private fun SpeedStatColumn(icon: ImageVector, label: String, value: String, unit: String, color: Color) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(sizing.component(28.dp)))
        Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
        Text(text = value, fontWeight = FontWeight.Bold, fontSize = sizing.text(18.sp))
        Text(text = unit, fontSize = sizing.text(10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(sizing.spacing(2.dp)))
        Text(text = label, fontSize = sizing.text(11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
