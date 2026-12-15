package fr.geotower.ui.screens.car

import android.content.Intent
import android.net.Uri
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.model.Action
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import fr.geotower.R
import fr.geotower.utils.AppFileLog
import java.util.Locale

class CarSiteDetailScreen(
    carContext: CarContext,
    private val site: CarSiteListItem
) : Screen(carContext) {

    override fun onGetTemplate(): Template = carTemplateOrError(carContext, "CarSiteDetailScreen") {
        carLog("Rendu de la fiche site ${site.idAnfr}")
        val operatorCount = site.operators
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .size
        val operatorTitleRes = if (operatorCount <= 1) {
            R.string.car_technical_operator
        } else {
            R.string.car_technical_operators
        }
        val pane = Pane.Builder()
            .addRow(Row.Builder().setTitle(carContext.getString(operatorTitleRes)).addText(site.operators).build())
            .addRow(Row.Builder().setTitle(carContext.getString(R.string.car_distance)).addText(formatCarDistance(site.distanceMeters)).build())
            .addRow(Row.Builder().setTitle(carContext.getString(R.string.car_address)).addText(site.title).addText(site.subtitle).build())
            .addRow(Row.Builder().setTitle(carContext.getString(R.string.car_coordinates)).addText(formatCoordinates()).build())
            .addAction(
                Action.Builder()
                    .setTitle(carContext.getString(R.string.car_site_more_details))
                    .setOnClickListener {
                        carContext.getCarService(ScreenManager::class.java)
                            .push(CarSiteTechnicalDetailScreen(carContext, site))
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle(carContext.getString(R.string.car_navigate))
                    .setOnClickListener { startNavigation() }
                    .build()
            )
            .build()

        val screenTitle = when {
            site.supportIds.isNotEmpty() ->
                "${carContext.getString(R.string.car_technical_support)} n°${site.supportIds.first()}"
            site.anfrIds.size > 1 ->
                carContext.getString(R.string.appstrings_support_detail_title)
            site.idAnfr.startsWith("CA-", ignoreCase = true) ->
                carContext.getString(R.string.site_isde_title, site.idAnfr)
            else ->
                carContext.getString(R.string.site_anfr_title, site.idAnfr)
        }
        PaneTemplate.Builder(pane)
            .setTitle(screenTitle)
            .setHeaderAction(Action.BACK)
            .build()
    }

    private fun startNavigation() {
        val label = Uri.encode("GeoTower ${site.idAnfr}")
        val uriWithLabel = Uri.parse("geo:${site.latitude},${site.longitude}?q=${site.latitude},${site.longitude}($label)")
        val simpleUri = Uri.parse("geo:${site.latitude},${site.longitude}")
        carLog("Lancement navigation vers ${site.idAnfr} (${site.latitude}, ${site.longitude})")
        runCatching {
            carContext.startCarApp(Intent(CarContext.ACTION_NAVIGATE, uriWithLabel))
        }.recoverCatching {
            // Repli avec coordonnées directes si le host refuse le paramètre query
            carContext.startCarApp(Intent(CarContext.ACTION_NAVIGATE, simpleUri))
        }.onFailure {
            AppFileLog.e(CAR_LOG_TAG, "Echec du lancement de la navigation vers ${site.idAnfr}", it)
        }
    }

    private fun formatCoordinates(): String {
        return String.format(Locale.US, "%.5f, %.5f", site.latitude, site.longitude)
    }
}
