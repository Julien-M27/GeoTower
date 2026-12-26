package fr.geotower.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.geotower.R
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppLocale
import fr.geotower.utils.AppConfig
import fr.geotower.utils.OperatorColorSpec
import fr.geotower.utils.OperatorColors

fun oneUiActionButtonShape(
    useOneUi: Boolean,
    defaultShape: Shape = RoundedCornerShape(12.dp)
): Shape = if (useOneUi) RoundedCornerShape(22.dp) else defaultShape

// ============================================================
// 1. LOGIQUE MATHÉMATIQUE DES BOUTONS ONE UI
// ============================================================

@Composable
fun OneUiRadioButton(
    selected: Boolean,
    onClick: () -> Unit
) {
    OneUiRadioButton(
        selected = selected,
        selectedColor = MaterialTheme.colorScheme.primary,
        onClick = onClick
    )
}

@Composable
fun OneUiRadioButton(
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val activeColor = selectedColor
    val color = if (selected) activeColor else MaterialTheme.colorScheme.outline

    Box(modifier = Modifier.size(sizing.component(24.dp)).clip(CircleShape).border(sizing.component(2.dp), color, CircleShape).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() }.padding(sizing.spacing(5.dp)), contentAlignment = Alignment.Center) {
        if (selected) Box(modifier = Modifier.fillMaxSize().clip(CircleShape).background(color))
    }
}

// ============================================================
// 2. LOGIQUE MATHÉMATIQUE DU CURSEUR UNIVERSEL (CANVAS)
// ============================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomSliderCard(
    title: String,
    currentValue: Int,
    steps: List<Int>,
    labels: List<String>,
    onValueChange: (Int) -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    footerText: String? = null,
    enabled: Boolean = true
) {
    // Clé sur currentValue : le slider se resynchronise quand la valeur est imposée de l'extérieur
    // (ex. mode faible consommation qui déplace le curseur), pas seulement via l'interaction utilisateur.
    var currentIndex by remember(currentValue) { mutableFloatStateOf(steps.indexOf(currentValue).coerceAtLeast(0).toFloat()) }
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val accentColor = MaterialTheme.colorScheme.primary
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent

    Surface(shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp)).alpha(if (enabled) 1f else 0.5f)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                // `weight(1f, fill = false)` : un titre long se replie sur deux lignes au lieu de
                // pousser la valeur hors du cadre — il n'en prend pas plus que nécessaire quand il
                // est court.
                Text(
                    title,
                    modifier = Modifier.weight(1f, fill = false),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
                Text(labels[currentIndex.toInt()], style = sizing.textStyle(MaterialTheme.typography.titleMedium), color = accentColor, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))

            if (useOneUi) {
                Slider(
                    value = currentIndex,
                    enabled = enabled,
                    onValueChange = { currentIndex = it },
                    onValueChangeFinished = { onValueChange(steps[currentIndex.toInt()]) },
                    valueRange = 0f..(steps.size - 1).toFloat(),
                    steps = steps.size - 2,
                    thumb = {
                        Box(modifier = Modifier.size(sizing.component(24.dp)).background(MaterialTheme.colorScheme.surface, CircleShape).border(sizing.component(3.dp), MaterialTheme.colorScheme.primary, CircleShape))
                    },
                    track = { _ ->
                        Canvas(modifier = Modifier.fillMaxWidth().height(sizing.component(14.dp))) {
                            val trackColor = Color.Gray.copy(alpha = 0.3f)
                            val dotColor = Color.Gray.copy(alpha = 0.6f)

                            drawLine(color = trackColor, start = Offset(0f, size.height / 2), end = Offset(size.width, size.height / 2), strokeWidth = sizing.component(14.dp).toPx(), cap = StrokeCap.Round)

                            // Logique mathématique de calcul des espacements
                            val dotCount = steps.size
                            val stepWidth = size.width / (dotCount - 1)
                            for (i in 0 until dotCount) {
                                drawCircle(color = dotColor, radius = sizing.component(4.dp).toPx(), center = Offset(i * stepWidth, size.height / 2))
                            }
                        }
                    }
                )
            } else {
                Slider(
                    value = currentIndex, enabled = enabled, onValueChange = { currentIndex = it }, onValueChangeFinished = { onValueChange(steps[currentIndex.toInt()]) },
                    valueRange = 0f..(steps.size - 1).toFloat(), steps = steps.size - 2
                )
            }

            if (footerText != null) {
                Text(footerText, style = sizing.textStyle(MaterialTheme.typography.labelSmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ============================================================
// 3. AFFICHAGE DES FENÊTRES OPÉRATEUR ("CARTE") ET LANGUE
// ============================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OperatorSheet(current: String, onSelect: (String) -> Unit, onDismiss: () -> Unit, sheetState: SheetState, useOneUi: Boolean, bubbleColor: Color) {
    var tempOp by remember { mutableStateOf(current) }
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing

    fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = sheetBgColor) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .padding(start = sizing.spacing(24.dp), end = sizing.spacing(24.dp), bottom = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.settings_default_operator), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = sizing.spacing(24.dp)))
            val currentOpKey = OperatorColors.keyFor(current)
            var isMetroExpanded by remember(currentOpKey) { mutableStateOf(false) }
            var isOverseasExpanded by remember(currentOpKey) { mutableStateOf(false) }
            var isCanadaExpanded by remember(currentOpKey) { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .settingsPopupFadingEdge(scrollState)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
            ) {
                OperatorItem(stringResource(R.string.common_none), null, Color.Gray, tempOp == "Aucun", useOneUi, bubbleColor, showSimFallback = true) { tempOp = "Aucun" }

                OperatorSelectionGroup(
                    title = stringResource(R.string.operator_region_metro),
                    operators = OperatorColors.metro,
                    selectedOperatorName = tempOp,
                    isExpanded = isMetroExpanded,
                    onExpandedChange = { isMetroExpanded = it },
                    useOneUi = useOneUi,
                    bubbleColor = bubbleColor,
                    onSelectOperator = { tempOp = it }
                )

                OperatorSelectionGroup(
                    title = stringResource(R.string.operator_region_overseas),
                    operators = OperatorColors.overseas,
                    selectedOperatorName = tempOp,
                    isExpanded = isOverseasExpanded,
                    onExpandedChange = { isOverseasExpanded = it },
                    useOneUi = useOneUi,
                    bubbleColor = bubbleColor,
                    onSelectOperator = { tempOp = it }
                )

                OperatorSelectionGroup(
                    title = stringResource(R.string.country_name_ca),
                    operators = OperatorColors.canada,
                    selectedOperatorName = tempOp,
                    isExpanded = isCanadaExpanded,
                    onExpandedChange = { isCanadaExpanded = it },
                    useOneUi = useOneUi,
                    bubbleColor = bubbleColor,
                    onSelectOperator = { tempOp = it }
                )
            }

            Button(
                onClick = { onSelect(tempOp); onDismiss() },
                modifier = Modifier.padding(top = sizing.spacing(16.dp)).fillMaxWidth().height(sizing.component(56.dp)),
                shape = RoundedCornerShape(sizing.component(28.dp))
            ) { Text(stringResource(R.string.common_validate), style = sizing.textStyle(MaterialTheme.typography.labelLarge), fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun OperatorSelectionGroup(
    title: String,
    operators: List<OperatorColorSpec>,
    selectedOperatorName: String,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    useOneUi: Boolean,
    bubbleColor: Color,
    onSelectOperator: (String) -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val selectedKey = OperatorColors.keyFor(selectedOperatorName)
    val selectedInGroup = operators.firstOrNull { it.key == selectedKey }

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = { onExpandedChange(!isExpanded) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(sizing.component(12.dp)),
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
            border = BorderStroke(
                sizing.component(1.dp),
                if (selectedInGroup != null) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sizing.spacing(14.dp), vertical = sizing.spacing(12.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = selectedInGroup?.label ?: "${operators.size}",
                        style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                        color = if (selectedInGroup != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (selectedInGroup != null) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = sizing.spacing(10.dp))
            ) {
                operators.forEach { operator ->
                    OperatorItem(
                        name = operator.label,
                        logoRes = fr.geotower.utils.OperatorLogos.drawableRes(operator.key),
                        operatorColor = Color(operator.colorArgb),
                        isSelected = selectedKey == operator.key,
                        useOneUi = useOneUi,
                        bubbleColor = bubbleColor
                    ) { onSelectOperator(operator.label) }
                }
            }
        }
    }
}

@Composable
fun OperatorItem(
    name: String,
    logoRes: Int?,
    operatorColor: Color,
    isSelected: Boolean,
    useOneUi: Boolean,
    bubbleColor: Color,
    showSimFallback: Boolean = false,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val activeBg = operatorColor.copy(alpha = 0.1f)
    val bgColor = if (isSelected) activeBg else (if (useOneUi) bubbleColor else Color.Transparent)
    val border = if (useOneUi) { if (isSelected) BorderStroke(sizing.component(2.dp), operatorColor) else null } else { BorderStroke(sizing.component(if (isSelected) 2.dp else 1.dp), if (isSelected) operatorColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) }

    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth().height(sizing.component(64.dp)), color = bgColor, border = border, shape = if (useOneUi) RoundedCornerShape(sizing.component(22.dp)) else RoundedCornerShape(sizing.component(12.dp))) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            if (logoRes != null) Image(painterResource(logoRes), null, modifier = Modifier.size(sizing.component(40.dp)).clip(RoundedCornerShape(sizing.component(8.dp))))
            else Box(modifier = Modifier.size(sizing.component(40.dp)).background(operatorColor.copy(alpha = 0.14f), RoundedCornerShape(sizing.component(8.dp))), contentAlignment = Alignment.Center) {
                if (showSimFallback) {
                    Icon(
                        imageVector = Icons.Default.SimCard,
                        contentDescription = null,
                        tint = operatorColor,
                        modifier = Modifier.size(sizing.component(24.dp))
                    )
                } else {
                    Text(text = name.take(1).uppercase(), color = operatorColor, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.width(sizing.spacing(16.dp)))
            Text(text = name, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
            if (useOneUi) OneUiRadioButton(isSelected, selectedColor = operatorColor, onClick = onClick) else RadioButton(selected = isSelected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = operatorColor))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSheet(current: String, onSelect: (String) -> Unit, onDismiss: () -> Unit, sheetState: SheetState, useOneUi: Boolean, bubbleColor: Color) {
    var tempLang by remember(current) { mutableStateOf(current) }
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())

    // ✅ MODIFICATION : On utilise la couleur primaire vibrante
    val activeColor = MaterialTheme.colorScheme.primary
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val sizing = LocalGeoTowerUiStyle.current.sizing

    fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = sheetBgColor) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(start = sizing.spacing(24.dp), end = sizing.spacing(24.dp), bottom = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.settings_app_language), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = sizing.spacing(24.dp)))
            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))) {
                LanguageItem(AppLocale.getStringForDisplayLanguage(context, AppLocale.LANGUAGE_SYSTEM, R.string.language_system), AppLocale.languageFlag(AppLocale.LANGUAGE_SYSTEM), tempLang == AppLocale.LANGUAGE_SYSTEM, useOneUi, bubbleColor, activeColor) { tempLang = AppLocale.LANGUAGE_SYSTEM }
                LanguageItem(AppLocale.LANGUAGE_FRENCH, AppLocale.languageFlag(AppLocale.LANGUAGE_FRENCH), tempLang == AppLocale.LANGUAGE_FRENCH, useOneUi, bubbleColor, activeColor) { tempLang = AppLocale.LANGUAGE_FRENCH }
                LanguageItem(AppLocale.LANGUAGE_ENGLISH, AppLocale.languageFlag(AppLocale.LANGUAGE_ENGLISH), tempLang == AppLocale.LANGUAGE_ENGLISH, useOneUi, bubbleColor, activeColor) { tempLang = AppLocale.LANGUAGE_ENGLISH }
                LanguageItem(AppLocale.LANGUAGE_PORTUGUESE, AppLocale.languageFlag(AppLocale.LANGUAGE_PORTUGUESE), tempLang == AppLocale.LANGUAGE_PORTUGUESE, useOneUi, bubbleColor, activeColor) { tempLang = AppLocale.LANGUAGE_PORTUGUESE }
                LanguageItem(AppLocale.LANGUAGE_ITALIAN, AppLocale.languageFlag(AppLocale.LANGUAGE_ITALIAN), tempLang == AppLocale.LANGUAGE_ITALIAN, useOneUi, bubbleColor, activeColor) { tempLang = AppLocale.LANGUAGE_ITALIAN }
                LanguageItem(AppLocale.LANGUAGE_GERMAN, AppLocale.languageFlag(AppLocale.LANGUAGE_GERMAN), tempLang == AppLocale.LANGUAGE_GERMAN, useOneUi, bubbleColor, activeColor) { tempLang = AppLocale.LANGUAGE_GERMAN }
                LanguageItem(AppLocale.LANGUAGE_SPANISH, AppLocale.languageFlag(AppLocale.LANGUAGE_SPANISH), tempLang == AppLocale.LANGUAGE_SPANISH, useOneUi, bubbleColor, activeColor) { tempLang = AppLocale.LANGUAGE_SPANISH }

                Button(
                    onClick = { onSelect(tempLang); onDismiss() },
                    modifier = Modifier.padding(top = sizing.spacing(4.dp)).fillMaxWidth().height(sizing.component(56.dp)),
                    shape = RoundedCornerShape(sizing.component(28.dp)),
                    // ✅ MODIFICATION : On s'assure que le texte du bouton utilise "onPrimary" (généralement blanc) pour contraster avec la couleur vive
                    colors = ButtonDefaults.buttonColors(containerColor = activeColor, contentColor = MaterialTheme.colorScheme.onPrimary)
                ) { Text(AppLocale.getStringForDisplayLanguage(context, tempLang, R.string.common_validate), style = sizing.textStyle(MaterialTheme.typography.labelLarge), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun LanguageItem(name: String, flag: String, isSelected: Boolean, useOneUi: Boolean, bubbleColor: Color, accentColor: Color, onClick: () -> Unit) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val activeBg = accentColor.copy(alpha = 0.1f)
    val bgColor = if (isSelected) activeBg else (if (useOneUi) bubbleColor else Color.Transparent)
    val border = if (useOneUi) { if (isSelected) BorderStroke(sizing.component(2.dp), accentColor) else null } else { BorderStroke(sizing.component(if (isSelected) 2.dp else 1.dp), if (isSelected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) }

    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth().height(sizing.component(64.dp)), color = bgColor, border = border, shape = if (useOneUi) RoundedCornerShape(sizing.component(22.dp)) else RoundedCornerShape(sizing.component(12.dp))) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(sizing.component(32.dp)), contentAlignment = Alignment.Center) { Text(flag, fontSize = sizing.text(26.sp)) }
            Spacer(modifier = Modifier.width(sizing.spacing(16.dp)))
            Text(name, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
            if (useOneUi) OneUiRadioButton(isSelected, onClick) else RadioButton(selected = isSelected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = accentColor))
        }
    }
}
