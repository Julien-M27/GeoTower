package fr.geotower.ui.screens.help

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.PageScrollEdgeButtons
import fr.geotower.ui.components.geoTowerLazyListFadingEdge
import fr.geotower.ui.components.pageScrollbar
import fr.geotower.utils.PageScrollPrefs
import fr.geotower.ui.navigation.ROOT_FALLBACK_ROUTE
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.HelpDisplayText
import kotlinx.coroutines.launch
import java.text.Normalizer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.geotower.R

private data class HelpAction(
    val id: String,
    val title: String,
    val description: String
)

private data class HelpSection(
    val id: String,
    val title: String,
    val body: String,
    val actions: List<HelpAction> = emptyList(),
    val visual: HelpVisual? = null
)

private data class HelpTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String>,
    val sections: List<HelpSection>
)

private data class HelpSectionSpec(
    val id: String,
    val actionIds: List<String> = emptyList(),
    val visual: HelpVisual? = null
)

private data class HelpTopicSpec(
    val id: String,
    val keywords: List<String>,
    val sections: List<HelpSectionSpec>
)

private data class HelpUiStyle(
    val useOneUi: Boolean,
    val backgroundColor: Color,
    val cardShape: Shape,
    val softShape: Shape,
    val chipShape: Shape,
    val cardColor: Color,
    val secondaryCardColor: Color,
    val heroColor: Color,
    val cardBorder: BorderStroke?
)

@Composable
fun HelpScreen(navController: NavController) {
    val topics = helpTopics()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTopicId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastClickTime by remember { mutableLongStateOf(0L) }
    val safeBackNavigation = rememberSafeBackNavigation(navController, fallbackRoute = ROOT_FALLBACK_ROUTE)
    val themeMode by AppConfig.themeMode
    val isOled by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val useOneUi = AppConfig.useOneUiDesign
    val helpStyle = HelpUiStyle(
        useOneUi = useOneUi,
        backgroundColor = if (isDark && isOled) Color.Black else MaterialTheme.colorScheme.background,
        cardShape = if (useOneUi) RoundedCornerShape(28.dp) else RoundedCornerShape(18.dp),
        softShape = if (useOneUi) RoundedCornerShape(24.dp) else RoundedCornerShape(18.dp),
        chipShape = if (useOneUi) RoundedCornerShape(18.dp) else RoundedCornerShape(12.dp),
        cardColor = if (useOneUi) {
            if (isDark) Color(0xFF212121) else MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surface
        },
        secondaryCardColor = if (useOneUi) {
            if (isDark) Color(0xFF2B2B2B) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        heroColor = if (useOneUi) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.72f else 0.95f)
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        cardBorder = if (useOneUi) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
    )

    fun safeClick(action: () -> Unit) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastClickTime > 700L) {
            lastClickTime = currentTime
            action()
        }
    }

    fun navigateBack() {
        if (selectedTopicId != null) {
            selectedTopicId = null
        } else {
            safeBackNavigation.navigateBack()
        }
    }

    val selectedTopic = topics.firstOrNull { it.id == selectedTopicId }
    val filteredTopics = if (query.isBlank()) topics else topics.filter { it.matches(query) }

    BackHandler(enabled = !safeBackNavigation.isLocked) {
        safeClick { navigateBack() }
    }

    Scaffold(
        topBar = {
            HelpTopBar(
                onBack = { safeClick { navigateBack() } },
                backEnabled = !safeBackNavigation.isLocked,
                backgroundColor = helpStyle.backgroundColor
            )
        },
        containerColor = helpStyle.backgroundColor
    ) { padding ->
        if (selectedTopic == null) {
            HelpSummary(
                topics = filteredTopics,
                query = query,
                onQueryChange = { query = it },
                onClearQuery = { safeClick { query = "" } },
                onTopicClick = { topic -> selectedTopicId = topic.id },
                safeClick = ::safeClick,
                style = helpStyle,
                modifier = Modifier.padding(top = padding.calculateTopPadding())
            )
        } else {
            HelpTopicDetail(
                topic = selectedTopic,
                onBackToSummary = { safeClick { selectedTopicId = null } },
                safeClick = ::safeClick,
                style = helpStyle,
                modifier = Modifier.padding(top = padding.calculateTopPadding())
            )
        }
    }
}

@Composable
private fun HelpTopBar(
    onBack: () -> Unit,
    backEnabled: Boolean,
    backgroundColor: Color
) {
    GeoTowerBackTopBar(
        title = stringResource(R.string.appstrings_help_title),
        onBack = onBack,
        backgroundColor = backgroundColor,
        backEnabled = backEnabled
    )
}

@Composable
private fun HelpSummary(
    topics: List<HelpTopic>,
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onTopicClick: (HelpTopic) -> Unit,
    safeClick: (() -> Unit) -> Unit,
    style: HelpUiStyle,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val listState = rememberLazyListState()
    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .geoTowerLazyListFadingEdge(listState)
            .pageScrollbar(PageScrollPrefs.HELP, listState),
        contentPadding = PaddingValues(
            start = sizing.spacing(20.dp),
            top = sizing.spacing(20.dp),
            end = sizing.spacing(20.dp),
            bottom = sizing.spacing(20.dp) + fr.geotower.ui.components.geoTowerBottomContentPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(sizing.spacing(14.dp))
    ) {
        item {
            Surface(
                color = style.heroColor,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = style.cardShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(sizing.spacing(18.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.Help, contentDescription = null, modifier = Modifier.size(sizing.component(34.dp)))
                    Spacer(Modifier.width(sizing.spacing(14.dp)))
                    Column {
                        Text(
                            text = stringResource(R.string.appstrings_help_center_title),
                            style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.appstrings_help_center_intro),
                            style = sizing.textStyle(MaterialTheme.typography.bodyMedium)
                        )
                    }
                }
            }
        }

        item {
            HelpSearchField(
                query = query,
                onQueryChange = onQueryChange,
                onClearQuery = onClearQuery,
                style = style
            )
        }

        item {
            Text(
                text = if (query.isBlank()) stringResource(R.string.appstrings_help_contents) else stringResource(R.string.appstrings_help_results),
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold
            )
        }

        if (topics.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.appstrings_help_no_results),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(topics, key = { it.id }) { topic ->
                HelpTopicCard(
                    topic = topic,
                    onClick = { onTopicClick(topic) },
                    safeClick = safeClick,
                    style = style
                )
            }
        }
    }
    PageScrollEdgeButtons(PageScrollPrefs.HELP, listState)
    }
}

@Composable
private fun HelpSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    style: HelpUiStyle
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(sizing.component(62.dp)),
        singleLine = true,
        shape = style.softShape,
        textStyle = sizing.textStyle(MaterialTheme.typography.bodyLarge).copy(lineHeight = sizing.text(24.sp)),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = if (style.useOneUi) style.cardColor else Color.Transparent,
            unfocusedContainerColor = if (style.useOneUi) style.cardColor else Color.Transparent,
            focusedBorderColor = if (style.useOneUi) Color.Transparent else MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = if (style.useOneUi) Color.Transparent else MaterialTheme.colorScheme.outline,
            disabledBorderColor = Color.Transparent,
            cursorColor = MaterialTheme.colorScheme.primary
        ),
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = onClearQuery) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.appstrings_help_clear_search))
                }
            }
        },
        placeholder = { Text(stringResource(R.string.appstrings_help_search_placeholder), style = sizing.textStyle(MaterialTheme.typography.bodyLarge)) }
    )
}

@Composable
private fun HelpTopicCard(
    topic: HelpTopic,
    onClick: () -> Unit,
    safeClick: (() -> Unit) -> Unit,
    style: HelpUiStyle
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { safeClick { onClick() } },
        shape = style.cardShape,
        border = style.cardBorder,
        colors = CardDefaults.cardColors(containerColor = style.secondaryCardColor)
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
            Text(topic.title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
            Text(
                topic.subtitle,
                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            AssistChip(
                onClick = { safeClick { onClick() } },
                shape = style.chipShape,
                label = { Text(pluralStringResource(R.plurals.help_section_count, topic.sections.size, topic.sections.size)) }
            )
        }
    }
}

@Composable
private fun HelpTopicDetail(
    topic: HelpTopic,
    onBackToSummary: () -> Unit,
    safeClick: (() -> Unit) -> Unit,
    style: HelpUiStyle,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val firstSectionIndex = 2

    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .geoTowerLazyListFadingEdge(listState)
            .pageScrollbar(PageScrollPrefs.HELP, listState),
        contentPadding = PaddingValues(
            start = sizing.spacing(20.dp),
            top = sizing.spacing(20.dp),
            end = sizing.spacing(20.dp),
            bottom = sizing.spacing(20.dp) + fr.geotower.ui.components.geoTowerBottomContentPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                Text(topic.title, style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold)
                Text(topic.subtitle, style = sizing.textStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            Card(
                shape = style.cardShape,
                border = style.cardBorder,
                colors = CardDefaults.cardColors(containerColor = style.secondaryCardColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                    Text(stringResource(R.string.appstrings_help_local_contents), fontWeight = FontWeight.Bold)
                    topic.sections.forEachIndexed { index, section ->
                        TextButton(
                            onClick = {
                                safeClick {
                                    scope.launch { listState.animateScrollToItem(firstSectionIndex + index) }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${index + 1}. ${section.title}",
                                modifier = Modifier.fillMaxWidth(),
                                style = sizing.textStyle(MaterialTheme.typography.bodyMedium)
                            )
                        }
                    }
                }
            }
        }

        items(topic.sections, key = { it.id }) { section ->
            HelpSectionCard(section, style)
        }

        item {
            OutlinedButton(onClick = onBackToSummary, modifier = Modifier.fillMaxWidth(), shape = style.softShape) {
                Text(stringResource(R.string.appstrings_help_back_to_contents))
            }
        }
    }
    PageScrollEdgeButtons(PageScrollPrefs.HELP, listState)
    }
}

@Composable
private fun HelpSectionCard(section: HelpSection, style: HelpUiStyle) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = style.cardShape,
        border = style.cardBorder,
        colors = CardDefaults.cardColors(containerColor = style.cardColor)
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
            Text(section.title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
            Text(section.body, style = sizing.textStyle(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant)

            section.visual?.let { visual ->
                HelpVisualCard(visual = visual, style = style)
            }

            if (section.actions.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                section.actions.forEach { action ->
                    Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(2.dp))) {
                        Text(action.title, fontWeight = FontWeight.SemiBold)
                        Text(action.description, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpVisualCard(visual: HelpVisual, style: HelpUiStyle) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val visualBackground = if (style.useOneUi) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.48f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = style.softShape,
        color = visualBackground,
        border = if (style.useOneUi) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(sizing.spacing(14.dp)),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))
        ) {
            Text(
                text = HelpDisplayText.visualTitle(visual.id),
                style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                fontWeight = FontWeight.Bold
            )
            HelpVisualMockup(visual = visual, style = style)
            Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                (1..3).forEach { index ->
                    HelpVisualLegendRow(index, HelpDisplayText.visualLabel(visual.id, index))
                }
            }
        }
    }
}

@Composable
private fun HelpVisualMockup(visual: HelpVisual, style: HelpUiStyle) {
    HelpVisualMockupContent(
        visual = visual,
        useOneUi = style.useOneUi,
        softShape = style.softShape
    )
}

@Composable
private fun HelpVisualLegendRow(index: Int, label: String) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
    ) {
        HelpVisualMarker(index, modifier = Modifier.size(sizing.component(20.dp)), fontSize = 11)
        Text(
            text = label,
            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun HelpTopic.matches(query: String): Boolean {
    val needle = query.helpSearchKey()
    val haystack = buildString {
        append(title).append(' ')
        append(subtitle).append(' ')
        keywords.forEach { append(it).append(' ') }
        sections.forEach { section ->
            append(section.title).append(' ')
            append(section.body).append(' ')
            section.actions.forEach {
                append(it.title).append(' ')
                append(it.description).append(' ')
            }
        }
    }.helpSearchKey()
    return haystack.contains(needle)
}

private fun String.helpSearchKey(): String {
    return Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .lowercase()
}

@Composable
private fun helpTopics(): List<HelpTopic> {
    return helpTopicSpecs().map { topicSpec ->
        HelpTopic(
            id = topicSpec.id,
            title = HelpDisplayText.topicTitle(topicSpec.id),
            subtitle = HelpDisplayText.topicSubtitle(topicSpec.id),
            keywords = topicSpec.keywords,
            sections = topicSpec.sections.map { sectionSpec ->
                HelpSection(
                    id = sectionSpec.id,
                    title = HelpDisplayText.sectionTitle(sectionSpec.id),
                    body = HelpDisplayText.sectionBody(sectionSpec.id),
                    actions = sectionSpec.actionIds.map { actionId ->
                        HelpAction(
                            id = actionId,
                            title = HelpDisplayText.actionTitle(actionId),
                            description = HelpDisplayText.actionDescription(actionId)
                        )
                    },
                    visual = sectionSpec.visual
                )
            }
        )
    }
}

private fun helpTopicSpecs(): List<HelpTopicSpec> {
    return listOf(
        HelpTopicSpec(
            id = "start",
            keywords = listOf("debut", "configuration", "base", "gps", "operateur", "pays", "france", "canada", "anfr", "ised"),
            sections = listOf(
                HelpSectionSpec("start_prepare"),
                HelpSectionSpec("start_search"),
                HelpSectionSpec("start_cards")
            )
        ),
        HelpTopicSpec(
            id = "home",
            keywords = listOf("home", "accueil", "aides", "download", "stats", "trajets", "fh", "speedtests", "notifications", "serveur", "hors ligne"),
            sections = listOf(
                HelpSectionSpec(
                    "home_buttons",
                    listOf("home_nearby", "home_map", "home_compass", "home_stats", "home_trips", "home_fh", "home_speedtests", "home_settings", "home_about", "home_help"),
                    visual = HelpVisual.Home
                ),
                HelpSectionSpec("home_banners")
            )
        ),
        HelpTopicSpec(
            id = "nearby",
            keywords = listOf("nearby", "recherche", "ville", "adresse", "cp", "dept", "departement", "gps", "anfr", "ised", "support", "tech", "comparateur", "frequences"),
            sections = listOf(
                HelpSectionSpec("nearby_search", listOf("search_field", "clear", "quick_suggestions", "info"), visual = HelpVisual.Nearby),
                HelpSectionSpec("nearby_codes"),
                HelpSectionSpec("nearby_list", listOf("load_more", "expand_area"))
            )
        ),
        HelpTopicSpec(
            id = "map",
            keywords = listOf("map", "carte", "gps", "zoom", "filtre", "offline", "hors ligne", "toolbox", "3d", "maplibre", "fh", "faisceaux", "changements", "azimut", "projet", "panne", "mesure", "departement", "speedtests"),
            sections = listOf(
                HelpSectionSpec("map_controls", listOf("location", "zoom", "map_compass", "scale"), visual = HelpVisual.Map),
                HelpSectionSpec("map_filters"),
                HelpSectionSpec("map_3d_layers"),
                HelpSectionSpec("map_offline")
            )
        ),
        HelpTopicSpec(
            id = "compass",
            keywords = listOf("boussole", "compass", "orientation", "azimut", "cap", "suivi", "montre"),
            sections = listOf(
                HelpSectionSpec("compass_use"),
                HelpSectionSpec("buttons", listOf("live_search", "quit"))
            )
        ),
        HelpTopicSpec(
            id = "support",
            keywords = listOf("support", "pylone", "toit", "operateurs", "split", "comparer", "masquer"),
            sections = listOf(
                HelpSectionSpec("support_understand", visual = HelpVisual.Support),
                HelpSectionSpec("actions", listOf("open_map", "navigate", "share", "photos", "operator_site"))
            )
        ),
        HelpTopicSpec(
            id = "site",
            keywords = listOf("site", "frequences", "azimut", "hauteur", "debit", "profil", "speedtest", "enb", "gnb", "reseau", "panne", "comparateur", "referentiel"),
            sections = listOf(
                HelpSectionSpec("site_info", visual = HelpVisual.Site),
                HelpSectionSpec("site_tools", listOf("open_map", "navigate", "share", "elevation_profile", "throughput", "settings_gear"))
            )
        ),
        HelpTopicSpec(
            id = "elevation",
            keywords = listOf("profil", "altimetrique", "fresnel", "relief", "recalcul", "copie"),
            sections = listOf(
                HelpSectionSpec("elevation_use", visual = HelpVisual.Elevation),
                HelpSectionSpec("buttons", listOf("recalculate", "calculate_later"))
            )
        ),
        HelpTopicSpec(
            id = "throughput",
            keywords = listOf("debit", "throughput", "qam", "mimo", "4g", "5g", "distance", "cone", "profil"),
            sections = listOf(
                HelpSectionSpec("throughput_assumptions", visual = HelpVisual.Throughput),
                HelpSectionSpec("throughput_controls", listOf("optimal_distance", "mini_map"))
            )
        ),
        HelpTopicSpec(
            id = "photos",
            keywords = listOf("photos", "signalquest", "upload", "carousel", "plein ecran", "rotation", "signalement", "favoris", "exif"),
            sections = listOf(
                HelpSectionSpec("photos_view", visual = HelpVisual.Photos),
                HelpSectionSpec("photos_upload")
            )
        ),
        HelpTopicSpec(
            id = "share",
            keywords = listOf("partage", "share", "image", "pdf", "copier", "presse-papiers", "qr", "historique", "speedtest", "frequences"),
            sections = listOf(
                HelpSectionSpec("share_create", visual = HelpVisual.Share),
                HelpSectionSpec("share_options")
            )
        ),
        HelpTopicSpec(
            id = "stats",
            keywords = listOf("statistiques", "stats", "departement", "zone", "dense", "filtre", "split", "carte"),
            sections = listOf(
                HelpSectionSpec("stats_overview", visual = HelpVisual.Stats),
                HelpSectionSpec("stats_map")
            )
        ),
        HelpTopicSpec(
            id = "trips",
            keywords = listOf("trajet", "trajets", "trips", "planificateur", "etape", "itineraire", "suivi", "tournee", "approche"),
            sections = listOf(
                HelpSectionSpec("trips_plan", visual = HelpVisual.Trips),
                HelpSectionSpec("trips_live")
            )
        ),
        HelpTopicSpec(
            id = "speedtests",
            keywords = listOf("speedtest", "speedtests", "ocr", "nperf", "debit", "exif", "journal", "miniature"),
            sections = listOf(
                HelpSectionSpec("speedtests_ocr", visual = HelpVisual.Speedtests),
                HelpSectionSpec("speedtests_journal")
            )
        ),
        HelpTopicSpec(
            id = "ecosystem",
            keywords = listOf("montre", "wear os", "garmin", "android auto", "voiture", "assistant", "vocal", "widget"),
            sections = listOf(
                HelpSectionSpec("ecosystem_watches"),
                HelpSectionSpec("ecosystem_car"),
                HelpSectionSpec("ecosystem_voice_widgets")
            )
        ),
        HelpTopicSpec(
            id = "settings",
            keywords = listOf("parametres", "settings", "one ui", "imperial", "split", "personnalisation", "sections", "defilement", "scrollbar", "profil", "sauvegarde", "masque", "historique", "pays"),
            sections = listOf(
                HelpSectionSpec("settings_general", visual = HelpVisual.Settings),
                HelpSectionSpec("settings_split"),
                HelpSectionSpec("settings_pages"),
                HelpSectionSpec("settings_profiles_histories")
            )
        ),
        HelpTopicSpec(
            id = "data",
            keywords = listOf("base", "database", "telechargement", "hors ligne", "offline", "notification", "radio", "enb", "gnb", "visionneuse", "local", "rust", "pannes", "autonomie", "canada"),
            sections = listOf(
                HelpSectionSpec("data_database", visual = HelpVisual.Data),
                HelpSectionSpec("data_local_mode"),
                HelpSectionSpec("data_maps")
            )
        ),
        HelpTopicSpec(
            id = "about",
            keywords = listOf("about", "version", "sources", "developpement", "diagnostic", "ping", "latence", "reseau", "memoire"),
            sections = listOf(
                HelpSectionSpec("about_sections", visual = HelpVisual.About),
                HelpSectionSpec("about_loops"),
                HelpSectionSpec("about_diagnostic")
            )
        ),
        HelpTopicSpec(
            id = "glossary",
            keywords = listOf("glossaire", "icone", "bug", "gps", "erreur", "depannage", "serveur", "garmin", "ocr", "batterie"),
            sections = listOf(
                HelpSectionSpec("glossary_icons", listOf("back_arrow", "magnifier", "x_icon", "gear", "location", "share_icon", "download", "refresh")),
                HelpSectionSpec("glossary_issues")
            )
        )
    )
}
