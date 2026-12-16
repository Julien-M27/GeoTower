package fr.geotower.ui.screens.car

import android.content.Context
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import fr.geotower.R
import fr.geotower.services.CarActiveScreen
import fr.geotower.services.CarCommand
import fr.geotower.services.CarPhoneSyncBridge
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapProviderRules
import fr.geotower.utils.PreferenceStores

private const val DEFAULT_LAYER_LIST_LIMIT = 6
internal const val CAR_PREF_MAP_THEME_MODE = "car_map_theme_mode"
internal const val CAR_THEME_AUTO = 0
internal const val CAR_THEME_LIGHT = 1
internal const val CAR_THEME_DARK = 2

internal const val CAR_PREF_MAP_REFRESH_INTERVAL_SEC = "car_map_refresh_interval_sec"
internal const val DEFAULT_CAR_MAP_REFRESH_SEC = 5
private val CAR_REFRESH_OPTIONS_SEC = listOf(1, 2, 5, 10, 30, 0)
internal const val CAR_PREF_MAP_ENGINE_MAPLIBRE = "car_map_engine_maplibre"

internal fun getCarMapThemeMode(context: Context): Int {
    val value = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        .getInt(CAR_PREF_MAP_THEME_MODE, CAR_THEME_AUTO)
    return if (value in CAR_THEME_AUTO..CAR_THEME_DARK) value else CAR_THEME_AUTO
}

internal fun getCarMapRefreshIntervalSec(context: Context): Int {
    val value = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        .getInt(CAR_PREF_MAP_REFRESH_INTERVAL_SEC, DEFAULT_CAR_MAP_REFRESH_SEC)
    return if (value in CAR_REFRESH_OPTIONS_SEC) value else DEFAULT_CAR_MAP_REFRESH_SEC
}

internal fun isCarMapLibreEnabled(context: Context): Boolean {
    return context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        .getBoolean(CAR_PREF_MAP_ENGINE_MAPLIBRE, true)
}

internal fun resolveCarIgnStyle(carContext: CarContext): Int {
    val baseStyle = AppConfig.ignStyle.intValue
    if (baseStyle == 2) return 2 // Le calque Satellite reste toujours en satellite.
    return when (getCarMapThemeMode(carContext)) {
        CAR_THEME_LIGHT -> 0
        CAR_THEME_DARK -> 1
        else -> if (carContext.isDarkMode) 1 else 0
    }
}

internal fun isCarAppDarkTheme(carContext: CarContext): Boolean {
    return when (getCarMapThemeMode(carContext)) {
        CAR_THEME_LIGHT -> false
        CAR_THEME_DARK -> true
        else -> carContext.isDarkMode
    }
}

private data class CarMapLayerOption(
    val titleRes: Int,
    val provider: Int,
    val ignStyle: Int
)

private val carMapLayerOptions = listOf(
    CarMapLayerOption(R.string.car_layer_osm, MapProviderRules.OSM, 0),
    CarMapLayerOption(R.string.car_layer_osm_satellite, MapProviderRules.OSM, 2),
    CarMapLayerOption(R.string.car_layer_ign_plan, MapProviderRules.IGN, 0),
    CarMapLayerOption(R.string.car_layer_ign_satellite, MapProviderRules.IGN, 2),
    CarMapLayerOption(R.string.car_layer_opentopo, MapProviderRules.OPEN_TOPO, 0),
    CarMapLayerOption(R.string.car_layer_offline, MapProviderRules.OFFLINE, 0)
)

class CarMapLayerScreen(carContext: CarContext) : Screen(carContext) {

    override fun onGetTemplate(): Template = carTemplateOrError(carContext, "CarMapLayerScreen") {
        CarPhoneSyncBridge.updateContext { it.copy(screen = CarActiveScreen.SETTINGS) }
        val currentProvider = MapProviderRules.sanitize(AppConfig.mapProvider.intValue)
        val currentStyle = AppConfig.ignStyle.intValue
        val themeMode = getCarMapThemeMode(carContext)
        val refreshSec = getCarMapRefreshIntervalSec(carContext)
        val screenManager = carContext.getCarService(ScreenManager::class.java)

        val itemList = ItemList.Builder()

        val themeLabel = carContext.getString(
            when (themeMode) {
                CAR_THEME_LIGHT -> R.string.car_layer_theme_light
                CAR_THEME_DARK -> R.string.car_layer_theme_dark
                else -> R.string.car_layer_theme_auto
            }
        )
        itemList.addItem(
            Row.Builder()
                .setTitle(carContext.getString(R.string.car_layer_theme_title, themeLabel))
                .addText(carContext.getString(R.string.car_layer_theme_hint))
                .setOnClickListener { cycleThemeMode(themeMode) }
                .build()
        )

        val activeLayerOption = carMapLayerOptions.firstOrNull {
            isOptionSelected(it, currentProvider, currentStyle)
        }
        val activeLayerLabel = activeLayerOption?.let { carContext.getString(it.titleRes) } ?: "-"
        itemList.addItem(
            Row.Builder()
                .setTitle(carContext.getString(R.string.car_settings_map_layer_title))
                .addText(activeLayerLabel)
                .setBrowsable(true)
                .setOnClickListener {
                    screenManager.push(CarMapLayerSelectScreen(carContext))
                }
                .build()
        )

        val refreshLabel = when {
            refreshSec <= 0 -> carContext.getString(R.string.car_settings_refresh_manual)
            refreshSec == 1 -> carContext.getString(R.string.car_settings_refresh_realtime)
            else -> carContext.getString(R.string.car_settings_refresh_seconds, refreshSec)
        }
        itemList.addItem(
            Row.Builder()
                .setTitle(carContext.getString(R.string.car_settings_refresh_title, refreshLabel))
                .addText(carContext.getString(R.string.car_settings_refresh_hint))
                .setOnClickListener { cycleRefreshInterval(refreshSec) }
                .build()
        )

        if (AppConfig.supports3DMap.value) {
            val useMapLibre = isCarMapLibreEnabled(carContext)
            val engineLabel = carContext.getString(
                if (useMapLibre) R.string.car_settings_engine_maplibre else R.string.car_settings_engine_canvas
            )
            itemList.addItem(
                Row.Builder()
                    .setTitle(carContext.getString(R.string.car_settings_engine_title, engineLabel))
                    .addText(carContext.getString(R.string.car_settings_engine_hint))
                    .setOnClickListener { toggleMapEngine(useMapLibre) }
                    .build()
            )
        }

        ListTemplate.Builder()
            .setSingleList(itemList.build())
            .setTitle(carContext.getString(R.string.car_menu_settings))
            .setHeaderAction(carHeaderAction())
            .build()
    }

    private fun cycleThemeMode(currentMode: Int) {
        val nextMode = (currentMode + 1) % 3
        carContext.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putInt(CAR_PREF_MAP_THEME_MODE, nextMode)
            .apply()
        carLog("Thème carte/app voiture changé: mode=$nextMode (isDarkMode=${carContext.isDarkMode})")
        CarPhoneSyncBridge.sendCommand(CarCommand.RefreshMapConfig)
        invalidate()
    }

    private fun cycleRefreshInterval(currentSec: Int) {
        val currentIdx = CAR_REFRESH_OPTIONS_SEC.indexOf(currentSec)
        val nextSec = CAR_REFRESH_OPTIONS_SEC[(currentIdx + 1) % CAR_REFRESH_OPTIONS_SEC.size]
        carContext.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putInt(CAR_PREF_MAP_REFRESH_INTERVAL_SEC, nextSec)
            .apply()
        carLog("Fréquence de rafraîchissement carte voiture changée: ${nextSec}s")
        CarPhoneSyncBridge.sendCommand(CarCommand.RefreshMapConfig)
        invalidate()
    }

    private fun toggleMapEngine(currentUseMapLibre: Boolean) {
        val next = !currentUseMapLibre
        carContext.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(CAR_PREF_MAP_ENGINE_MAPLIBRE, next)
            .apply()
        carLog("Moteur carte voiture changé: mapLibre=$next")
        CarPhoneSyncBridge.sendCommand(CarCommand.RefreshMapConfig)
        invalidate()
    }
}

class CarMapLayerSelectScreen(carContext: CarContext) : Screen(carContext) {

    override fun onGetTemplate(): Template = carTemplateOrError(carContext, "CarMapLayerSelectScreen") {
        val currentProvider = MapProviderRules.sanitize(AppConfig.mapProvider.intValue)
        val currentStyle = AppConfig.ignStyle.intValue
        val hostLimit = runCatching {
            carContext.getCarService(ConstraintManager::class.java)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        }.getOrElse { DEFAULT_LAYER_LIST_LIMIT }.coerceAtLeast(1)

        val itemList = ItemList.Builder()
        carMapLayerOptions.take(hostLimit).forEach { option ->
            val isSelected = isOptionSelected(option, currentProvider, currentStyle)
            val label = carContext.getString(option.titleRes)
            val rowBuilder = Row.Builder()
                .setTitle(if (isSelected) "✓ $label" else label)
                .setOnClickListener { selectLayer(option) }
            if (isSelected) {
                rowBuilder.addText(carContext.getString(R.string.car_layer_selected))
            }
            itemList.addItem(rowBuilder.build())
        }

        ListTemplate.Builder()
            .setSingleList(itemList.build())
            .setTitle(carContext.getString(R.string.car_settings_map_layer_title))
            .setHeaderAction(carHeaderAction())
            .build()
    }

    private fun selectLayer(option: CarMapLayerOption) {
        AppConfig.mapProvider.intValue = option.provider
        AppConfig.ignStyle.intValue = option.ignStyle
        carContext.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
            .edit()
            .putInt("map_provider", option.provider)
            .putInt("ign_style", option.ignStyle)
            .apply()
        carLog("Calque sélectionné: provider=${option.provider}, ignStyle=${option.ignStyle}")
        CarPhoneSyncBridge.sendCommand(CarCommand.RefreshMapConfig)
        carContext.getCarService(ScreenManager::class.java).pop()
    }
}

private fun isOptionSelected(
    option: CarMapLayerOption,
    currentProvider: Int,
    currentStyle: Int
): Boolean {
    if (option.provider != currentProvider) return false
    return when (option.provider) {
        MapProviderRules.IGN,
        MapProviderRules.OSM -> (option.ignStyle == 2) == (currentStyle == 2)
        else -> true
    }
}
