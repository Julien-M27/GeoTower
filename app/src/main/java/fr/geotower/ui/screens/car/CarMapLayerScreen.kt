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
import fr.geotower.services.CarPhoneSyncBridge
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapProviderRules
import fr.geotower.utils.PreferenceStores

private const val DEFAULT_LAYER_LIST_LIMIT = 6
internal const val CAR_PREF_MAP_THEME_MODE = "car_map_theme_mode"
internal const val CAR_THEME_AUTO = 0
internal const val CAR_THEME_LIGHT = 1
internal const val CAR_THEME_DARK = 2

internal fun getCarMapThemeMode(context: Context): Int {
    val value = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        .getInt(CAR_PREF_MAP_THEME_MODE, CAR_THEME_AUTO)
    return if (value in CAR_THEME_AUTO..CAR_THEME_DARK) value else CAR_THEME_AUTO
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

private data class CarMapLayerOption(
    val titleRes: Int,
    val provider: Int,
    val ignStyle: Int
)

class CarMapLayerScreen(carContext: CarContext) : Screen(carContext) {

    private val options = listOf(
        CarMapLayerOption(R.string.car_layer_osm, MapProviderRules.OSM, 0),
        CarMapLayerOption(R.string.car_layer_ign_plan, MapProviderRules.IGN, 0),
        CarMapLayerOption(R.string.car_layer_ign_satellite, MapProviderRules.IGN, 2),
        CarMapLayerOption(R.string.car_layer_opentopo, MapProviderRules.OPEN_TOPO, 0),
        CarMapLayerOption(R.string.car_layer_offline, MapProviderRules.OFFLINE, 0)
    )

    override fun onGetTemplate(): Template = carTemplateOrError(carContext, "CarMapLayerScreen") {
        CarPhoneSyncBridge.updateContext { it.copy(screen = CarActiveScreen.SETTINGS) }
        val currentProvider = MapProviderRules.sanitize(AppConfig.mapProvider.intValue)
        val currentStyle = AppConfig.ignStyle.intValue
        val themeMode = getCarMapThemeMode(carContext)
        val hostLimit = runCatching {
            carContext.getCarService(ConstraintManager::class.java)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        }.getOrElse { DEFAULT_LAYER_LIST_LIMIT }.coerceAtLeast(1)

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

        val remainingSlots = (hostLimit - 1).coerceAtLeast(0)
        options.take(remainingSlots).forEach { option ->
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
        carLog("Thème carte voiture changé: mode=$nextMode (isDarkMode=${carContext.isDarkMode})")
        invalidate()
    }

    private fun isOptionSelected(
        option: CarMapLayerOption,
        currentProvider: Int,
        currentStyle: Int
    ): Boolean {
        if (option.provider != currentProvider) return false
        return when (option.provider) {
            MapProviderRules.IGN -> (option.ignStyle == 2) == (currentStyle == 2)
            else -> true
        }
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
        carContext.getCarService(ScreenManager::class.java).pop()
    }
}
