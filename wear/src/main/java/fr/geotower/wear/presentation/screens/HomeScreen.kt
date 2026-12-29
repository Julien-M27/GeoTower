package fr.geotower.wear.presentation.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import fr.geotower.wear.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.wear.compose.foundation.lazy.AutoCenteringParams
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import fr.geotower.wear.data.model.DataSourceMode
import fr.geotower.wear.data.model.GpsFixStatus
import fr.geotower.wear.data.model.WearScreen

/**
 * Page d'accueil principale de l'application Wear OS (menu en liste comme sur Garmin).
 * Contient les options dans l'ordre exact :
 * 1. Antennes à proximité
 * 2. Boussole
 * 3. Carte
 * 4. Paramètres
 */
@Composable
fun HomeScreen(
    towersCount: Int,
    gpsStatus: GpsFixStatus,
    dataSourceMode: DataSourceMode,
    onNavigate: (WearScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberScalingLazyListState()
    val context = LocalContext.current
    val appIconBitmap = remember(context) {
        try {
            val drawable = context.packageManager.getApplicationIcon(context.packageName)
            drawable.toBitmap(width = 48, height = 48)
        } catch (e: Exception) {
            null
        }
    }

    Scaffold(
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
        modifier = modifier.fillMaxSize().background(Color.Black)
    ) {
    ScalingLazyColumn(
        state = listState,
        autoCentering = AutoCenteringParams(itemIndex = 1),
        contentPadding = PaddingValues(start = 10.dp, top = 20.dp, end = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxSize().background(Color.Black)
    ) {
        // En-tête : Vrai Logo de l'application + Nom GeoTower + Statut rapide
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (appIconBitmap != null) {
                        Image(
                            bitmap = appIconBitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.wear_logo_cd),
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = "GeoTower",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.primary
                    )
                }
                Spacer(Modifier.height(2.dp))
                val sourceShortLabel = when (dataSourceMode) {
                    DataSourceMode.AUTO -> stringResource(R.string.wear_settings_source_auto_short)
                    DataSourceMode.PHONE_LOCAL -> stringResource(R.string.wear_settings_source_phone_short)
                    DataSourceMode.WEB_API -> stringResource(R.string.wear_settings_source_web_short)
                }
                Text(
                    text = when (gpsStatus) {
                        is GpsFixStatus.Fixed -> stringResource(R.string.wear_gps_ok, gpsStatus.accuracyMeters.toInt(), sourceShortLabel)
                        is GpsFixStatus.Searching -> stringResource(R.string.wear_gps_searching, sourceShortLabel)
                        is GpsFixStatus.Error -> stringResource(R.string.wear_gps_inactive, sourceShortLabel)
                    },
                    fontSize = 9.sp,
                    color = when (gpsStatus) {
                        is GpsFixStatus.Fixed -> Color(0xFF30D158)
                        is GpsFixStatus.Searching -> Color(0xFFFFB300)
                        is GpsFixStatus.Error -> Color(0xFFFF453A)
                    },
                    textAlign = TextAlign.Center
                )
            }
        }

        // 1. Antennes à proximité
        item {
            MenuNavigationCard(
                iconRes = R.drawable.ic_my_location,
                title = stringResource(R.string.wear_nav_nearby),
                onClick = { onNavigate(WearScreen.LIST) }
            )
        }

        // 2. Boussole
        item {
            MenuNavigationCard(
                iconRes = R.drawable.ic_explore,
                title = stringResource(R.string.wear_nav_compass),
                onClick = { onNavigate(WearScreen.RADAR) }
            )
        }

        // 3. Carte
        item {
            MenuNavigationCard(
                iconRes = R.drawable.ic_map,
                title = stringResource(R.string.wear_nav_map),
                onClick = { onNavigate(WearScreen.MAP) }
            )
        }

        // 4. Paramètres
        item {
            MenuNavigationCard(
                iconRes = R.drawable.ic_settings,
                title = stringResource(R.string.wear_nav_settings),
                onClick = { onNavigate(WearScreen.SETTINGS) }
            )
        }
    }
    }
}

@Composable
private fun MenuNavigationCard(
    iconRes: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Chip(
        onClick = onClick,
        icon = {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = title,
                tint = MaterialTheme.colors.primary,
                modifier = Modifier.size(20.dp)
            )
        },
        label = {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        },
        colors = ChipDefaults.secondaryChipColors(),
        modifier = modifier.fillMaxWidth()
    )
}
