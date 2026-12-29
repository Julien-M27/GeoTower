package fr.geotower.wear.presentation.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import fr.geotower.wear.R
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.AutoCenteringParams
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import fr.geotower.wear.BuildConfig
import fr.geotower.wear.data.model.DataSourceMode
import fr.geotower.wear.data.model.DistanceUnit
import fr.geotower.wear.data.model.GpsFixStatus
import fr.geotower.wear.data.model.GpsRefreshInterval
import fr.geotower.wear.data.model.TechOrder
import fr.geotower.wear.data.model.WearApiServer
import fr.geotower.wear.data.model.WearLanguage
import fr.geotower.wear.data.model.WearMapTheme
import fr.geotower.wear.presentation.components.GpsStatusHeader

@Composable
fun SettingsScreen(
    currentSource: DataSourceMode,
    isPhoneAppInstalled: Boolean,
    gpsRefreshInterval: GpsRefreshInterval,
    gpsStatus: GpsFixStatus,
    mapTheme: WearMapTheme,
    currentLanguage: WearLanguage,
    distanceUnit: DistanceUnit,
    techOrder: TechOrder,
    apiServer: WearApiServer = WearApiServer.AUTO,
    onSourceChanged: (DataSourceMode) -> Unit,
    onApiServerChanged: (WearApiServer) -> Unit = {},
    onGpsRefreshIntervalChanged: (GpsRefreshInterval) -> Unit,
    onMapThemeChanged: (WearMapTheme) -> Unit,
    onLanguageChanged: (WearLanguage) -> Unit,
    onDistanceUnitChanged: (DistanceUnit) -> Unit,
    onTechOrderChanged: (TechOrder) -> Unit,
    onForceRefresh: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberScalingLazyListState()

    val sourceModes = listOf(
        DataSourceMode.AUTO to stringResource(R.string.wear_settings_source_auto_desc),
        DataSourceMode.PHONE_LOCAL to stringResource(R.string.wear_settings_source_phone_desc),
        DataSourceMode.WEB_API to stringResource(R.string.wear_settings_source_web_desc)
    )

    Scaffold(
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
        modifier = modifier.fillMaxSize().background(Color.Black)
    ) {
    ScalingLazyColumn(
        state = listState,
        autoCentering = AutoCenteringParams(itemIndex = 1),
        contentPadding = PaddingValues(start = 10.dp, top = 16.dp, end = 10.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxSize().background(Color.Black)
    ) {
        // En-tête compactée pour placer le bandeau de sélection directement au centre
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)
            ) {
                Text(
                    text = stringResource(R.string.wear_settings_title),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colors.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.wear_settings_section_source),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colors.onSurfaceVariant
                )
            }
        }

        // Section 1 : Source des données (avec Auto au centre de l'écran par défaut)
        items(sourceModes.size) { index ->
            val (mode, desc) = sourceModes[index]
            val isSelected = currentSource == mode
            val isAvailable = mode != DataSourceMode.PHONE_LOCAL || isPhoneAppInstalled
            val subtitle = if (mode == DataSourceMode.PHONE_LOCAL && !isPhoneAppInstalled) {
                stringResource(R.string.wear_settings_source_phone_unavailable)
            } else {
                desc
            }
            val modeLabel = when (mode) {
                DataSourceMode.AUTO -> stringResource(R.string.wear_settings_source_auto_label)
                DataSourceMode.PHONE_LOCAL -> stringResource(R.string.wear_settings_source_phone_label)
                DataSourceMode.WEB_API -> stringResource(R.string.wear_settings_source_web_label)
            }

            Chip(
                onClick = {
                    if (isAvailable) {
                        onSourceChanged(mode)
                    }
                },
                enabled = isAvailable,
                label = {
                    Text(
                        text = if (isSelected) "✓ $modeLabel" else modeLabel,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = when {
                            !isAvailable -> Color.Gray
                            isSelected -> Color.White
                            else -> MaterialTheme.colors.onSurfaceVariant
                        }
                    )
                },
                secondaryLabel = {
                    Text(
                        text = subtitle,
                        fontSize = 9.sp,
                        color = when {
                            !isAvailable -> Color(0xFFFF453A)
                            isSelected -> Color.White.copy(alpha = 0.85f)
                            else -> MaterialTheme.colors.onSurfaceVariant
                        }
                    )
                },
                colors = if (isSelected) ChipDefaults.primaryChipColors() else ChipDefaults.secondaryChipColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section 1b : Serveur API Web (Failover / Principal / Miroir)
        item {
            Text(
                text = stringResource(R.string.wear_settings_section_api_server),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }
        item {
            Chip(
                onClick = { onApiServerChanged(apiServer.next()) },
                label = {
                    Text(
                        text = when (apiServer) {
                            WearApiServer.AUTO -> stringResource(R.string.wear_api_server_auto)
                            WearApiServer.PRIMARY -> stringResource(R.string.wear_api_server_primary)
                            WearApiServer.MIRROR -> stringResource(R.string.wear_api_server_mirror)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                },
                secondaryLabel = {
                    Text(
                        text = apiServer.subtitle,
                        fontSize = 9.sp,
                        color = MaterialTheme.colors.onSurfaceVariant
                    )
                },
                colors = ChipDefaults.secondaryChipColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section 2 : Thème de la carte (Clair ou Sombre)
        item {
            Text(
                text = stringResource(R.string.wear_settings_section_map_theme),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val isLight = mapTheme == WearMapTheme.LIGHT
                CompactChip(
                    onClick = { onMapThemeChanged(WearMapTheme.LIGHT) },
                    label = {
                        val labelLight = stringResource(R.string.wear_map_theme_light)
                        Text(
                            text = if (isLight) "✓ $labelLight" else labelLight,
                            fontSize = 11.sp,
                            fontWeight = if (isLight) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    colors = if (isLight) ChipDefaults.primaryChipColors() else ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.weight(1f)
                )

                val isDark = mapTheme == WearMapTheme.DARK
                CompactChip(
                    onClick = { onMapThemeChanged(WearMapTheme.DARK) },
                    label = {
                        val labelDark = stringResource(R.string.wear_map_theme_dark)
                        Text(
                            text = if (isDark) "✓ $labelDark" else labelDark,
                            fontSize = 11.sp,
                            fontWeight = if (isDark) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    colors = if (isDark) ChipDefaults.primaryChipColors() else ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Section 3 : Unités de mesure (Métrique / Impérial)
        item {
            Text(
                text = stringResource(R.string.wear_settings_section_units),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val isMetric = distanceUnit == DistanceUnit.METRIC
                CompactChip(
                    onClick = { onDistanceUnitChanged(DistanceUnit.METRIC) },
                    label = {
                        val labelMetric = stringResource(R.string.wear_unit_metric)
                        Text(
                            text = if (isMetric) "✓ $labelMetric" else labelMetric,
                            fontSize = 11.sp,
                            fontWeight = if (isMetric) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    colors = if (isMetric) ChipDefaults.primaryChipColors() else ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.weight(1f)
                )

                val isImperial = distanceUnit == DistanceUnit.IMPERIAL
                CompactChip(
                    onClick = { onDistanceUnitChanged(DistanceUnit.IMPERIAL) },
                    label = {
                        val labelImperial = stringResource(R.string.wear_unit_imperial)
                        Text(
                            text = if (isImperial) "✓ $labelImperial" else labelImperial,
                            fontSize = 11.sp,
                            fontWeight = if (isImperial) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    colors = if (isImperial) ChipDefaults.primaryChipColors() else ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Section : Ordre d'affichage des techno & fréquences
        item {
            Text(
                text = stringResource(R.string.wear_settings_section_tech_order),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val isDesc = techOrder == TechOrder.DESCENDING
                CompactChip(
                    onClick = { onTechOrderChanged(TechOrder.DESCENDING) },
                    label = {
                        Text(
                            text = if (isDesc) "✓ 5G → 2G" else "5G → 2G",
                            fontSize = 11.sp,
                            fontWeight = if (isDesc) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    colors = if (isDesc) ChipDefaults.primaryChipColors() else ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.weight(1f)
                )

                val isAsc = techOrder == TechOrder.ASCENDING
                CompactChip(
                    onClick = { onTechOrderChanged(TechOrder.ASCENDING) },
                    label = {
                        Text(
                            text = if (isAsc) "✓ 2G → 5G" else "2G → 5G",
                            fontSize = 11.sp,
                            fontWeight = if (isAsc) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    colors = if (isAsc) ChipDefaults.primaryChipColors() else ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Section 4 : Langue de l'application (comme sur le smartphone)
        item {
            Text(
                text = stringResource(R.string.wear_settings_section_language),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        items(WearLanguage.values().size) { index ->
            val lang = WearLanguage.values()[index]
            val isSelected = currentLanguage == lang
            val langLabel = if (lang == WearLanguage.AUTO) stringResource(R.string.wear_lang_auto) else lang.label
            Chip(
                onClick = { onLanguageChanged(lang) },
                label = {
                    Text(
                        text = if (isSelected) "✓ $langLabel" else langLabel,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) Color.White else MaterialTheme.colors.onSurfaceVariant
                    )
                },
                colors = if (isSelected) ChipDefaults.primaryChipColors() else ChipDefaults.secondaryChipColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section 4 : Actualisation du GPS (comme sur Garmin)
        item {
            Text(
                text = stringResource(R.string.wear_settings_section_gps_refresh),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        item {
            Chip(
                onClick = { onGpsRefreshIntervalChanged(gpsRefreshInterval.next()) },
                label = {
                    Text(
                        text = when (gpsRefreshInterval) {
                            GpsRefreshInterval.ON_OPEN -> stringResource(R.string.wear_gps_refresh_on_open)
                            GpsRefreshInterval.EVERY_1_MIN -> stringResource(R.string.wear_gps_refresh_1min)
                            GpsRefreshInterval.CONTINUOUS -> stringResource(R.string.wear_gps_refresh_continuous)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                secondaryLabel = {
                    Text(
                        text = when (gpsRefreshInterval) {
                            GpsRefreshInterval.ON_OPEN -> stringResource(R.string.wear_gps_refresh_on_open_desc)
                            GpsRefreshInterval.EVERY_1_MIN -> stringResource(R.string.wear_gps_refresh_1min_desc)
                            GpsRefreshInterval.CONTINUOUS -> stringResource(R.string.wear_gps_refresh_continuous_desc)
                        },
                        fontSize = 9.sp,
                        color = MaterialTheme.colors.onSurfaceVariant
                    )
                },
                colors = ChipDefaults.secondaryChipColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section 3 : Statut GPS Matériel
        item {
            Text(
                text = stringResource(R.string.wear_settings_section_gps_hardware),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        item {
            GpsStatusHeader(gpsStatus = gpsStatus)
        }

        // Section 4 : À propos
        item {
            Chip(
                onClick = onOpenAbout,
                label = {
                    Text(
                        text = stringResource(R.string.wear_about_title),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                },
                secondaryLabel = {
                    Text(
                        text = stringResource(R.string.wear_about_subtitle, BuildConfig.VERSION_NAME),
                        fontSize = 9.sp,
                        color = MaterialTheme.colors.onSurfaceVariant
                    )
                },
                colors = ChipDefaults.secondaryChipColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Bouton Rafraîchir
        item {
            Spacer(Modifier.height(4.dp))
            CompactChip(
                onClick = onForceRefresh,
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_refresh),
                        contentDescription = stringResource(R.string.wear_action_refresh),
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.wear_action_force_refresh),
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    }
}
