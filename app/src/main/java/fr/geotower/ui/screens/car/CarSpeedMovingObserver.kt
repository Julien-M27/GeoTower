package fr.geotower.ui.screens.car

import androidx.car.app.CarContext
import androidx.car.app.hardware.CarHardwareManager
import androidx.car.app.hardware.common.CarValue
import androidx.car.app.hardware.common.OnCarDataAvailableListener
import androidx.car.app.hardware.info.Speed
import androidx.car.app.versioning.CarAppApiLevels
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import fr.geotower.utils.AppFileLog

private const val MOVING_SPEED_THRESHOLD_MPS = 0.5f

/**
 * État de conduite partagé pour toute la session voiture, afin que la transition entre
 * [CarSiteDetailScreen] et [CarSiteTechnicalDetailScreen] conserve immédiatement la dernière
 * vitesse connue sans réafficher le bouton pendant une fraction de seconde.
 */
internal object CarDrivingState {
    @Volatile
    var isMoving: Boolean = false
        internal set

    internal fun reset() {
        isMoving = false
    }
}

/**
 * Observe la vitesse du véhicule via [CarHardwareManager] afin de masquer les actions
 * nécessitant le téléphone lorsque le véhicule roule.
 *
 * Filet de sécurité : l'action conserve aussi [androidx.car.app.model.ParkedOnlyOnClickListener]
 * si la permission n'est pas accordée ou si l'hôte ne fournit pas le capteur de vitesse.
 */
internal class CarSpeedMovingObserver(
    private val carContext: CarContext,
    private val onMovingChanged: (Boolean) -> Unit
) : DefaultLifecycleObserver {

    val isMoving: Boolean
        get() = CarDrivingState.isMoving

    private var registered = false

    private val speedListener = OnCarDataAvailableListener<Speed> { speed ->
        val raw = speed.rawSpeedMetersPerSecond
        val display = speed.displaySpeedMetersPerSecond
        val metersPerSecond = when {
            raw.status == CarValue.STATUS_SUCCESS -> raw.value
            display.status == CarValue.STATUS_SUCCESS -> display.value
            else -> null
        }
        val moving = metersPerSecond != null && metersPerSecond > MOVING_SPEED_THRESHOLD_MPS
        if (moving != CarDrivingState.isMoving) {
            CarDrivingState.isMoving = moving
            carLog("Vitesse véhicule: ${metersPerSecond ?: "-"} m/s -> isMoving=$moving")
            onMovingChanged(moving)
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        if (registered) return
        if (carContext.carAppApiLevel < CarAppApiLevels.LEVEL_3) return
        runCatching {
            val carInfo = carContext.getCarService(CarHardwareManager::class.java).carInfo
            carInfo.addSpeedListener(ContextCompat.getMainExecutor(carContext), speedListener)
            registered = true
        }.onFailure {
            AppFileLog.w(CAR_LOG_TAG, "Capteur de vitesse indisponible: ${it.message}")
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        if (!registered) return
        registered = false
        runCatching {
            val carInfo = carContext.getCarService(CarHardwareManager::class.java).carInfo
            carInfo.removeSpeedListener(speedListener)
        }
    }
}
