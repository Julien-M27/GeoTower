@file:OptIn(ExperimentalMaterial3Api::class)
package fr.geotower.ui.screens.settings
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.provider.Settings
import android.widget.ImageView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import fr.geotower.MainActivity
import fr.geotower.utils.PreferenceProfileManager
import fr.geotower.utils.findActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import fr.geotower.ui.components.AppLogoImage
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import fr.geotower.R
import fr.geotower.data.AnfrRepository
import fr.geotower.data.api.ApiEndpoints
import fr.geotower.data.api.ApiServer
import fr.geotower.data.api.ApiServerMode
import fr.geotower.data.workers.DownloadNotificationCenter
import fr.geotower.data.workers.DatabaseBulkUpdate
import fr.geotower.data.workers.DatabaseDownloadWorker
import fr.geotower.data.workers.EnbDatabaseDownloadWorker
import fr.geotower.data.workers.RadioDatabaseDownloadWorker
import fr.geotower.data.workers.UpdateCheckScheduler
import fr.geotower.ui.screens.stats.DEPARTMENT_STATS_ROUTE
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLocale
import fr.geotower.utils.AppLogoDrawingResources
import fr.geotower.utils.AppUiMode
import fr.geotower.utils.AppIconManager
import fr.geotower.utils.HomePrefs
import fr.geotower.utils.LiveTrackingPrefs
import fr.geotower.utils.MapDisplayPrefs
import fr.geotower.utils.PageScrollPrefs
import fr.geotower.utils.PowerProfile
import fr.geotower.utils.PreferenceStores
import fr.geotower.data.build.LocalBuildCapability
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Place
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.community.CommunityDataPreferences
import fr.geotower.ui.navigation.ROOT_FALLBACK_ROUTE
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import fr.geotower.ui.components.ApiServerModeDialog
import fr.geotower.ui.components.ApiServerPingDialog
import fr.geotower.ui.components.apiServerModeLabelRes
import fr.geotower.ui.components.applyApiServerMode
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.GeoTowerPullToRefreshBox
import fr.geotower.ui.components.DatabaseRefreshState
import fr.geotower.ui.components.DatabaseRefreshTimeout
import fr.geotower.ui.components.DatabaseSectionRefreshButton
import fr.geotower.ui.components.rememberDatabaseRefreshIndicator
import fr.geotower.ui.components.rememberDatabaseRefreshState
import fr.geotower.ui.components.SafeClick
import fr.geotower.ui.components.colorPaletteFadingEdge
import fr.geotower.ui.components.DialogDestructiveButton
import fr.geotower.ui.components.DialogNeutralButton
import fr.geotower.ui.components.MiniMapViewMode
import fr.geotower.ui.components.appLogoDrawingChoiceDescription
import fr.geotower.ui.components.appLogoDrawingChoiceName
import fr.geotower.ui.components.appLogoDrawingFamilyName
import fr.geotower.ui.components.PageScrollEdgeButtons
import fr.geotower.ui.components.GeoTowerFadingEdgeHeight
import fr.geotower.ui.components.geoTowerFadingEdge
import fr.geotower.ui.components.isGeoTowerFadingEdgeActive
import fr.geotower.ui.components.oneUiActionButtonShape
import fr.geotower.ui.components.pageScrollbar
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.components.settingsPopupFadingEdge
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo
import fr.geotower.ui.adaptive.adaptiveReadableWidth
import fr.geotower.services.LiveTrackingController
import fr.geotower.utils.AppDistribution
import fr.geotower.utils.OperatorLogos
import fr.geotower.utils.SharePrefs
import fr.geotower.utils.SitePagePrefs
import fr.geotower.utils.SupportPagePrefs
import fr.geotower.utils.ThroughputPrefs
import fr.geotower.utils.WidgetPrefs
import fr.geotower.widget.WidgetUpdateScheduler
import kotlin.math.roundToInt


/**
 * Réinitialisation globale des réglages. Elle ne dépend d'aucune section : sur téléphone en page
 * unique elle clôt la liste, ailleurs elle vit à côté de la navigation (barre latérale des
 * tablettes, accueil par sections).
 */
@Composable
internal fun SettingsResetButton(shape: Shape, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    val sizing = LocalGeoTowerUiStyle.current.sizing
    var showResetDialog by remember { mutableStateOf(false) }

    TextButton(onClick = { showResetDialog = true }, modifier = modifier.fillMaxWidth()) {
        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.width(sizing.spacing(8.dp)))
        Text(text = stringResource(R.string.settings_reset), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
    }

    if (showResetDialog) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(text = stringResource(R.string.settings_reset_warning_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.settings_reset_warning_desc)) },
            shape = shape,
            containerColor = MaterialTheme.colorScheme.surface,
            dismissButton = {
                DialogDestructiveButton(text = stringResource(R.string.common_yes), onClick = {
                    showResetDialog = false
                    resetSettingsToDefaultsAndRestart(context, prefs)
                })
            },
            confirmButton = {
                DialogNeutralButton(text = stringResource(R.string.common_no), onClick = { showResetDialog = false })
            }
        )
    }
}

@Composable
fun SettingsOptionCard(label: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier, shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val paleBgColor = if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    val paleTextColor = if (isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer

    val finalColor = if (isSelected) paleBgColor else (if (useOneUi) bubbleColor else Color.Transparent)
    val contentColor = if (isSelected) paleTextColor else MaterialTheme.colorScheme.onSurface

    Surface(onClick = onClick, modifier = modifier.height(sizing.component(80.dp)), shape = shape, border = if (isSelected) null else border, color = finalColor) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(sizing.component(24.dp)))
            Spacer(Modifier.height(sizing.spacing(8.dp)))
            Text(label, style = sizing.textStyle(MaterialTheme.typography.labelMedium), color = contentColor)
        }
    }
}

@Composable
fun PreferenceSwitchCard(title: String, desc: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean, enabled: Boolean = true) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    // Toujours primary !
    val accentColor = MaterialTheme.colorScheme.primary
    val textAlpha = if (enabled) 1f else 0.38f

    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    Surface(shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp)), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha))
                Text(desc, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha))
            }
            // La colonne prend tout le reste de la largeur : sans cet écart, une description
            // longue (mode simplifié) se coupe au ras de la piste de l'interrupteur.
            Spacer(Modifier.width(sizing.spacing(12.dp)))
            fr.geotower.ui.components.GeoTowerSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                useOneUi = useOneUi,
                checkedColor = accentColor
            )
        }
    }
}

@Composable
fun PreferenceActionCard(
    title: String,
    desc: String,
    onClick: () -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick,
    icon: ImageVector? = null,
    containerColor: Color? = null,
    contentColor: Color? = null
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = containerColor ?: if (useOneUi) bubbleColor else Color.Transparent
    val defaultTextColor = contentColor ?: Color.Unspecified
    val secondaryTextColor = contentColor?.copy(alpha = 0.85f) ?: MaterialTheme.colorScheme.onSurfaceVariant
    val iconTint = contentColor ?: MaterialTheme.colorScheme.onSurfaceVariant
    Surface(onClick = { safeClick("preference_action_$title") { onClick() } }, shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {

            // ✅ LE TEXTE RESTE À GAUCHE (Prend toute la place dispo grâce au weight)
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    color = defaultTextColor
                )
                if (desc.isNotEmpty()) {
                    Text(
                        text = desc,
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = secondaryTextColor
                    )
                }
            }

            // ✅ AJOUT DE L'ICÔNE ICI (À droite du texte, avant la flèche)
            if (icon != null) {
                Spacer(modifier = Modifier.width(sizing.spacing(12.dp))) // Espace avec le texte
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(sizing.component(22.dp)) // Légèrement plus petite pour l'équilibre
                )
            }

            // ✅ LA FLÈCHE RESTE TOUT À DROITE
            Spacer(modifier = Modifier.width(sizing.spacing(8.dp))) // Espace avec l'icône
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = iconTint, modifier = Modifier.size(sizing.component(24.dp)))
        }
    }
}

@Composable
fun PreferenceOperatorCard(title: String, operator: String, onClick: () -> Unit, shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean, safeClick: SafeClick) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val logoRes = OperatorLogos.drawableRes(operator)
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    Surface(onClick = { safeClick("preference_operator_$title") { onClick() } }, shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(if (operator == "Aucun") stringResource(R.string.common_select) else stringResource(R.string.common_current_value, operator), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (logoRes != null) {
                    Image(painterResource(logoRes), contentDescription = null, modifier = Modifier.size(sizing.component(32.dp)).clip(RoundedCornerShape(sizing.component(6.dp))))
                    Spacer(Modifier.width(sizing.spacing(12.dp)))
                } else {
                    // ✅ AJOUT DE L'ICÔNE PAR DÉFAUT ICI (Si aucun opérateur n'est choisi)
                    Icon(
                        imageVector = Icons.Default.SimCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(sizing.component(24.dp))
                    )
                    Spacer(Modifier.width(sizing.spacing(12.dp)))
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(sizing.component(24.dp)))
            }
        }
    }
}

@Composable
fun PreferenceLanguageCard(title: String, language: String, onClick: () -> Unit, shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean, safeClick: SafeClick) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent

    val flag = AppLocale.languageFlag(language)
    val displayLanguage = stringResource(AppLocale.languageDisplayNameRes(language))

    Surface(onClick = { safeClick("preference_language_$title") { onClick() } }, shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.common_current_value, displayLanguage), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // L'EMOJI REMPLACE L'ICÔNE PLANÈTE
                Box(
                    modifier = Modifier.size(sizing.component(32.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = flag, fontSize = sizing.text(24.sp))
                }
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(sizing.component(24.dp)))
            }
        }
    }
}

private fun iconPreviewResource(iconRes: Int): Int {
    return when (iconRes) {
        R.mipmap.ic_launcher_georadio -> R.mipmap.ic_launcher_georadio_foreground
        R.mipmap.ic_launcher_funny -> R.mipmap.ic_launcher_funny_foreground
        else -> R.mipmap.ic_launcher_geotower_foreground
    }
}

@Composable
private fun LauncherIconPreview(iconRes: Int, modifier: Modifier = Modifier) {
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    DrawableImage(if (isDark) iconPreviewResource(iconRes) else iconRes, modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogoDrawingSheet(
    onDismiss: () -> Unit,
    currentChoice: String,
    activeIconRes: Int,
    isDark: Boolean,
    onSelect: (String) -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color,
    safeClick: SafeClick
) {
    val normalizedCurrent = AppLogoDrawingResources.normalize(currentChoice)
    val options = remember { AppLogoDrawingResources.choices }
    val scrollState = rememberScrollState()
    val sheetBgColor = if (useOneUi) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface
    val sizing = LocalGeoTowerUiStyle.current.sizing

    fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = sheetBgColor) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(start = sizing.spacing(24.dp), end = sizing.spacing(24.dp), bottom = sizing.spacing(40.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.appstrings_app_logo_drawing_title),
                style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = sizing.spacing(8.dp))
            )
            Text(
                stringResource(R.string.appstrings_app_logo_drawing_subtitle),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = sizing.spacing(20.dp))
            )

            options.forEach { choice ->
                val family = AppLogoDrawingResources.family(choice)
                val previousChoice = options.getOrNull(options.indexOf(choice) - 1)
                val previousFamily = previousChoice?.let { AppLogoDrawingResources.family(it) }
                if (family != null && family != previousFamily) {
                    Text(
                        text = appLogoDrawingFamilyName(family),
                        style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(12.dp), bottom = sizing.spacing(8.dp))
                    )
                }

                LogoDrawingOptionRow(
                    choice = choice,
                    activeIconRes = activeIconRes,
                    isDark = isDark,
                    isSelected = normalizedCurrent == choice,
                    useOneUi = useOneUi,
                    bubbleColor = bubbleColor,
                    onClick = {
                        safeClick("logo_drawing_$choice") {
                            onSelect(choice)
                        }
                    }
                )
                Spacer(Modifier.height(sizing.spacing(8.dp)))
            }
        }
    }
}

@Composable
private fun LogoDrawingOptionRow(
    choice: String,
    activeIconRes: Int,
    isDark: Boolean,
    isSelected: Boolean,
    useOneUi: Boolean,
    bubbleColor: Color,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val previewRes = AppLogoDrawingResources.resolve(choice, activeIconRes, isDark)
    val cardColor = if (useOneUi) bubbleColor else Color.Transparent
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(if (useOneUi) sizing.component(22.dp) else sizing.component(12.dp)),
        color = cardColor,
        border = BorderStroke(sizing.component(if (isSelected) 2.dp else 1.dp), borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(14.dp), vertical = sizing.spacing(10.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLogoImage(
                resId = previewRes,
                modifier = Modifier.size(sizing.component(52.dp))
            )
            Spacer(Modifier.width(sizing.spacing(14.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appLogoDrawingChoiceName(choice),
                    style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
                Text(
                    text = appLogoDrawingChoiceDescription(choice),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RadioButton(selected = isSelected, onClick = onClick)
        }
    }
}

@Composable
fun NavigationMenuItem(title: String, icon: ImageVector, isSelected: Boolean, isDark: Boolean, onClick: () -> Unit) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    // 1. On utilise le beau bleu dynamique pour l'élément sélectionné
    val activeColor = MaterialTheme.colorScheme.primary
    // 2. On utilise le gris par défaut d'Android pour les éléments inactifs
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    // 3. Fond légèrement bleuté (15% d'opacité) si sélectionné, sinon transparent
    val bgColor = if (isSelected) activeColor.copy(alpha = 0.15f) else Color.Transparent

    // 4. Couleur du texte et de l'icône
    val contentColor = if (isSelected) activeColor else inactiveColor

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(4.dp)),
        shape = RoundedCornerShape(sizing.component(12.dp)),
        color = bgColor
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(sizing.component(24.dp)))
            Spacer(Modifier.width(sizing.spacing(16.dp)))
            Text(
                text = title,
                style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

@Composable
internal fun NavigationModeOption(
    title: String,
    desc: String,
    isSelected: Boolean,
    useOneUi: Boolean,
    // ✅ NOUVEAU PARAMÈTRE : trailingIcon
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    // Option fermée sur cet appareil : ni cliquable, ni pastille réactive, et l'ensemble estompé.
    // Elle reste AFFICHÉE (et cochée si c'est le choix en cours) : la masquer laisserait croire
    // qu'elle n'existe pas, alors qu'elle est seulement hors de portée du matériel.
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val optionClick = if (enabled) onClick else ({ })
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        useOneUi -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    val border = if (!useOneUi && isSelected) BorderStroke(sizing.component(1.dp), MaterialTheme.colorScheme.primary) else null
    val optionShape = if (useOneUi) RoundedCornerShape(sizing.component(22.dp)) else RoundedCornerShape(sizing.component(12.dp))
    val selectedTextColor = if (useOneUi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer
    val selectedDescColor = if (useOneUi) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)

    Surface(
        onClick = optionClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = optionShape,
        color = bgColor,
        border = border
    ) {
        Row(
            modifier = Modifier
                .alpha(if (enabled) 1f else 0.38f)
                .padding(sizing.spacing(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold, color = if (isSelected) selectedTextColor else MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(sizing.spacing(2.dp)))
                Text(desc, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = if (isSelected) selectedDescColor else MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // ✅ NOUVELLE LOGIQUE : Affichage de l'icône descriptive
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    // Légèrement transparent si non sélectionné, coloré si sélectionné
                    tint = if (isSelected) selectedTextColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    // Espacement avant la coche si sélectionné, sinon aligné à droite
                    modifier = Modifier.padding(end = sizing.spacing(8.dp)).size(sizing.component(20.dp))
                )
            }

            if (useOneUi) {
                fr.geotower.ui.components.OneUiRadioButton(isSelected, optionClick)
            } else {
                RadioButton(
                    selected = isSelected,
                    onClick = optionClick,
                    enabled = enabled,
                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconSheet(
    onDismiss: () -> Unit,
    currentIconRes: Int,
    onToggle: (Int) -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    safeClick: SafeClick
) {
    // 1. On détermine l'index initial (0, 1 ou 2) en fonction de l'image actuellement active
    val initialIndex = when (currentIconRes) {
        R.mipmap.ic_launcher_georadio -> 1
        R.mipmap.ic_launcher_funny -> 2
        else -> 0
    }

    // 2. On crée une variable temporaire pour stocker le clic avant la validation
    var tempIconIndex by remember { mutableIntStateOf(initialIndex) }

    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing

    fun chooseIcon(index: Int) {
        safeClick("launcher_icon_$index") {
            tempIconIndex = index
            onToggle(index)
            onDismiss()
        }
    }

    fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = sheetBgColor) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.appstrings_app_icon), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = sizing.spacing(32.dp)))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {

                // --- LOGO 1 (Classique) : Index 0 ---
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(onClick = { chooseIcon(0) }, shape = RoundedCornerShape(sizing.component(22.dp)), color = Color.Transparent, modifier = Modifier.size(sizing.component(70.dp))) { LauncherIconPreview(R.mipmap.ic_launcher_geotower, Modifier.fillMaxSize()) }
                    Spacer(Modifier.height(sizing.spacing(12.dp)))
                    val isSelected = tempIconIndex == 0
                    if(useOneUi) fr.geotower.ui.components.OneUiRadioButton(isSelected) { chooseIcon(0) } else RadioButton(selected = isSelected, onClick = { chooseIcon(0) })
                }

                // --- LOGO 2 (Radio) : Index 1 ---
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(onClick = { chooseIcon(1) }, shape = RoundedCornerShape(sizing.component(22.dp)), color = Color.Transparent, modifier = Modifier.size(sizing.component(70.dp))) { LauncherIconPreview(R.mipmap.ic_launcher_georadio, Modifier.fillMaxSize()) }
                    Spacer(Modifier.height(sizing.spacing(12.dp)))
                    val isSelected = tempIconIndex == 1
                    if(useOneUi) fr.geotower.ui.components.OneUiRadioButton(isSelected) { chooseIcon(1) } else RadioButton(selected = isSelected, onClick = { chooseIcon(1) })
                }

                // --- LOGO 3 (Funny) : Index 2 ---
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(onClick = { chooseIcon(2) }, shape = RoundedCornerShape(sizing.component(22.dp)), color = Color.Transparent, modifier = Modifier.size(sizing.component(70.dp))) { LauncherIconPreview(R.mipmap.ic_launcher_funny, Modifier.fillMaxSize()) }
                    Spacer(Modifier.height(sizing.spacing(12.dp)))
                    val isSelected = tempIconIndex == 2
                    if(useOneUi) fr.geotower.ui.components.OneUiRadioButton(isSelected) { chooseIcon(2) } else RadioButton(selected = isSelected, onClick = { chooseIcon(2) })
                }
            }
        }
    }
}


/**
 * Entrées qui ne sont pas des réglages d'une section : deux journaux (photos favorites, historique
 * des partages), la sauvegarde des données, et un méta-réglage qui sauvegarde tous les autres
 * (profils). Rendues à l'identique sur l'accueil par sections et en fin de page unique ; la barre
 * latérale des tablettes a ses propres lignes.
 */
@Composable
internal fun SettingsDirectEntries(
    onPhotosFavorites: () -> Unit,
    onPhotoReports: () -> Unit,
    onHistories: () -> Unit,
    onBackup: () -> Unit,
    onHiddenSites: () -> Unit,
    onPreferenceProfiles: () -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(modifier = Modifier.fillMaxWidth()) {
        if (!AppConfig.blockCommunityAndUpdates()) {
            PreferenceActionCard(
                title = stringResource(R.string.photos_favorites_title),
                desc = stringResource(R.string.photos_favorites_desc),
                onClick = onPhotosFavorites,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi,
                safeClick = safeClick,
                icon = Icons.Default.PhotoLibrary
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
            PreferenceActionCard(
                title = stringResource(R.string.photo_reports_title),
                desc = stringResource(R.string.photo_reports_desc),
                onClick = onPhotoReports,
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi,
                safeClick = safeClick,
                icon = Icons.Default.Flag
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
        }
        // Un seul bouton pour les deux journaux locaux (envois de photos et partages) : la page
        // « Historiques » les propose côte à côte.
        PreferenceActionCard(
            title = stringResource(R.string.histories_title),
            desc = stringResource(R.string.histories_desc),
            onClick = onHistories,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Default.History
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        // Voisine des journaux, parce que c'est eux qu'elle emporte en premier.
        PreferenceActionCard(
            title = stringResource(R.string.backup_title),
            desc = stringResource(R.string.backup_settings_entry_desc),
            onClick = onBackup,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Outlined.Backup
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        PreferenceActionCard(
            title = stringResource(R.string.hidden_sites_title),
            desc = stringResource(R.string.hidden_sites_settings_desc),
            onClick = onHiddenSites,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Outlined.VisibilityOff
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        PreferenceActionCard(
            title = stringResource(R.string.preference_profiles_title),
            desc = stringResource(R.string.preference_profiles_card_desc),
            onClick = onPreferenceProfiles,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick
        )
    }
}

/**
 * Accueil des réglages sur téléphone : un bouton par section plutôt que la longue page unique.
 * La bascule « tout sur une page » est dans la barre du haut et au bas de cet accueil.
 */
@Composable
internal fun SettingsSectionsHome(
    sections: List<Triple<String, ImageVector, Int>>,
    onSectionClick: (Int) -> Unit,
    onShowAll: () -> Unit,
    onPhotosFavorites: () -> Unit,
    onPhotoReports: () -> Unit,
    onHistories: () -> Unit,
    onBackup: () -> Unit,
    onHiddenSites: () -> Unit,
    onPreferenceProfiles: () -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_sections_home_subtitle),
            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp))
        )
        sections.forEach { (title, icon, index) ->
            SettingsSectionsHomeCard(
                title = title,
                desc = settingsSectionDescription(index),
                icon = icon,
                onClick = { onSectionClick(index) },
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi,
                safeClick = safeClick
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
        }
        HorizontalDivider(
            modifier = Modifier.padding(vertical = sizing.spacing(4.dp)),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        SettingsDirectEntries(
            onPhotosFavorites = onPhotosFavorites,
            onPhotoReports = onPhotoReports,
            onHistories = onHistories,
            onBackup = onBackup,
            onHiddenSites = onHiddenSites,
            onPreferenceProfiles = onPreferenceProfiles,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick
        )
        Spacer(Modifier.height(sizing.spacing(8.dp)))
        TextButton(onClick = onShowAll, modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = Icons.Outlined.ViewAgenda,
                contentDescription = null,
                modifier = Modifier.size(sizing.component(20.dp))
            )
            Spacer(Modifier.width(sizing.spacing(8.dp)))
            Text(
                text = stringResource(R.string.settings_navigation_scroll_desc),
                style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                fontWeight = FontWeight.Bold
            )
        }
        SettingsResetButton(shape = shape)
    }
}

/** Résumé de ce que contient chaque section, affiché sous son nom sur l'accueil des réglages. */
@Composable
private fun settingsSectionDescription(section: Int): String = when (section) {
    SECTION_APPEARANCE -> stringResource(R.string.settings_hub_appearance_desc)
    SECTION_MAPPING -> stringResource(R.string.settings_hub_mapping_desc)
    SECTION_PREFERENCES -> stringResource(R.string.settings_hub_preferences_desc)
    SECTION_PAGES -> stringResource(R.string.settings_hub_pages_desc)
    SECTION_BACKGROUND -> stringResource(R.string.settings_hub_background_desc)
    SECTION_SYSTEM -> stringResource(R.string.settings_hub_system_desc)
    else -> stringResource(R.string.settings_hub_database_desc)
}

@Composable
private fun SettingsSectionsHomeCard(
    title: String,
    desc: String,
    icon: ImageVector,
    onClick: () -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    Surface(
        onClick = { safeClick("settings_section_$title") { onClick() } },
        shape = shape,
        border = border,
        color = cardBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(sizing.component(26.dp))
            )
            Spacer(Modifier.width(sizing.spacing(16.dp)))
            Column(Modifier.weight(1f)) {
                Text(title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(
                    text = desc,
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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

@Composable
fun DrawableImage(resId: Int, modifier: Modifier = Modifier) { AndroidView({ ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } }, modifier, { view -> view.setImageResource(resId) }) }

// ============================================================
// 🔎 RECHERCHE DE PARAMÈTRES
// ============================================================

/** Une entrée indexée pour la barre de recherche des réglages. */
internal class SettingsSearchEntry(
    val title: String,
    val keywords: String,
    val sectionLabel: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

/** Normalise une chaîne pour la recherche : minuscules + suppression des accents. */
internal fun normalizeForSearch(input: String): String {
    val decomposed = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{Mn}+"), "").lowercase()
}

@Composable
fun SettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = if (useOneUi) bubbleColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    Surface(shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(sizing.component(22.dp))
            )
            Spacer(Modifier.width(sizing.spacing(12.dp)))
            Box(modifier = Modifier.weight(1f).padding(vertical = sizing.spacing(16.dp))) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_search_placeholder),
                        style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = sizing.textStyle(MaterialTheme.typography.bodyLarge)
                        .copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AnimatedVisibility(visible = query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(sizing.component(36.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(sizing.component(20.dp))
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsSearchResults(
    query: String,
    entries: List<SettingsSearchEntry>,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val tokens = normalizeForSearch(query).split(' ').filter { it.isNotBlank() }
    val results = if (tokens.isEmpty()) {
        emptyList()
    } else {
        entries.filter { entry ->
            val haystack = normalizeForSearch("${entry.title} ${entry.keywords} ${entry.sectionLabel}")
            tokens.all { haystack.contains(it) }
        }
    }

    if (results.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(48.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(sizing.component(40.dp))
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
            Text(
                text = stringResource(R.string.settings_search_no_results),
                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            results.forEach { entry ->
                SettingsSearchResultRow(entry, shape, border, bubbleColor, useOneUi)
            }
        }
    }
}

@Composable
private fun SettingsSearchResultRow(
    entry: SettingsSearchEntry,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    Surface(onClick = entry.onClick, shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = entry.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(sizing.component(24.dp))
            )
            Spacer(Modifier.width(sizing.spacing(16.dp)))
            Column(Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = entry.sectionLabel,
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
