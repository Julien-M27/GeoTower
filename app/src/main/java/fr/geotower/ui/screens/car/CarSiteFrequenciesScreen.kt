package fr.geotower.ui.screens.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import fr.geotower.R

private const val DEFAULT_FREQUENCIES_LIMIT = 6
private const val FREQUENCIES_SEPARATOR = " · "

class CarSiteFrequenciesScreen(
    carContext: CarContext,
    private val site: CarSiteListItem
) : Screen(carContext) {

    override fun onGetTemplate(): Template = carTemplateOrError(carContext, "CarSiteFrequenciesScreen") {
        val limit = runCatching {
            carContext.getCarService(ConstraintManager::class.java)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        }.getOrElse { DEFAULT_FREQUENCIES_LIMIT }.coerceAtLeast(1)

        val items = ItemList.Builder()
        var totalFreqCount = 0
        site.frequenciesByOperator.entries.take(limit).forEach { (rawOp, freqs) ->
            val cleanFreqs = freqs.map { it.trim() }.filter(String::isNotBlank).distinct()
            if (cleanFreqs.isNotEmpty()) {
                totalFreqCount += cleanFreqs.size
                val opLabel = formatCarOperatorName(rawOp).ifBlank { rawOp }
                items.addItem(
                    Row.Builder()
                        .setTitle(opLabel)
                        .addText(cleanFreqs.joinToString(FREQUENCIES_SEPARATOR))
                        .build()
                )
            }
        }

        val titleRes = if (totalFreqCount <= 1) {
            R.string.car_technical_frequency
        } else {
            R.string.car_technical_frequencies
        }
        ListTemplate.Builder()
            .setTitle(carContext.getString(titleRes))
            .setHeaderAction(Action.BACK)
            .setSingleList(items.build())
            .build()
    }
}
