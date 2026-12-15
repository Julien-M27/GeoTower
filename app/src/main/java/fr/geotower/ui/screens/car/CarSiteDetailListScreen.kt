package fr.geotower.ui.screens.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template

private const val DEFAULT_DETAIL_LIST_LIMIT = 6

data class CarDetailListEntry(
    val title: String,
    val text: String? = null
)

class CarSiteDetailListScreen(
    carContext: CarContext,
    private val screenTitle: String,
    private val entries: List<CarDetailListEntry>
) : Screen(carContext) {

    override fun onGetTemplate(): Template = carTemplateOrError(carContext, "CarSiteDetailListScreen") {
        val limit = runCatching {
            carContext.getCarService(ConstraintManager::class.java)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        }.getOrElse { DEFAULT_DETAIL_LIST_LIMIT }.coerceAtLeast(1)

        val items = ItemList.Builder()
        entries.take(limit).forEach { entry ->
            val row = Row.Builder().setTitle(entry.title)
            entry.text?.takeIf(String::isNotBlank)?.let { row.addText(it) }
            items.addItem(row.build())
        }

        ListTemplate.Builder()
            .setTitle(screenTitle)
            .setHeaderAction(Action.BACK)
            .setSingleList(items.build())
            .build()
    }
}
