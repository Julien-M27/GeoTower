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
import androidx.car.app.navigation.model.MapWithContentTemplate
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import fr.geotower.R
import fr.geotower.utils.AppFileLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.util.Locale

class CarSiteDetailScreen(
    carContext: CarContext,
    private val site: CarSiteListItem
) : Screen(carContext) {

    private val screenScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val surfaceController = CarMapSurfaceController(carContext, screenScope)

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                if (CarMapSurfaceController.supportsMapWithContent(carContext)) {
                    surfaceController.attach()
                    surfaceController.setSingleSite(site)
                }
            }

            override fun onStop(owner: LifecycleOwner) {
                surfaceController.pause()
            }

            override fun onDestroy(owner: LifecycleOwner) {
                surfaceController.destroy()
                screenScope.cancel()
            }
        })
    }

    override fun onGetTemplate(): Template = carTemplateOrError(carContext, "CarSiteDetailScreen") {
        carLog("Rendu de la fiche site ${site.idAnfr}")
        val pane = Pane.Builder()
            .addRow(Row.Builder().setTitle(carContext.getString(R.string.car_operators)).addText(site.operators).build())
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

        val titleRes = if (site.idAnfr.startsWith("CA-", ignoreCase = true)) {
            R.string.site_isde_title
        } else {
            R.string.site_anfr_title
        }
        val paneTemplate = PaneTemplate.Builder(pane)
            .setTitle(carContext.getString(titleRes, site.idAnfr))
            .setHeaderAction(Action.BACK)
            .build()

        if (CarMapSurfaceController.supportsMapWithContent(carContext)) {
            return@carTemplateOrError runCatching {
                surfaceController.setSingleSite(site)
                MapWithContentTemplate.Builder()
                    .setContentTemplate(paneTemplate)
                    .setActionStrip(surfaceController.buildViewModeActionStrip { invalidate() })
                    .build()
            }.onFailure {
                AppFileLog.e(CAR_LOG_TAG, "Echec MapWithContentTemplate fiche site, repli PaneTemplate", it)
            }.getOrElse {
                paneTemplate
            }
        }

        paneTemplate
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
