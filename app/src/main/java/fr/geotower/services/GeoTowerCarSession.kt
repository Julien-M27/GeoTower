package fr.geotower.services

import android.content.Intent
import androidx.car.app.Screen
import android.content.res.Configuration
import androidx.car.app.ScreenManager
import androidx.car.app.Session
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import fr.geotower.GeoTowerApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.ui.screens.car.CarErrorScreen
import fr.geotower.ui.screens.car.CarHomeScreen
import fr.geotower.ui.screens.car.CarUnavailableScreen
import fr.geotower.utils.AppFileLog
import fr.geotower.utils.AppLogger

object CarSessionStatus {
    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    internal fun setActive(active: Boolean) {
        _isActive.value = active
    }
}

class GeoTowerCarSession : Session() {
    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                CarSessionStatus.setActive(true)
            }

            override fun onDestroy(owner: LifecycleOwner) {
                CarSessionStatus.setActive(false)
            }
        })
    }
    /** L'accueil voiture propose les deux parcours adaptés à Android Auto. */
    override fun onCreateScreen(intent: Intent): Screen {
        CarSessionStatus.setActive(true)
        AppLogger.i(TAG, "Creating car root screen")
        AppFileLog.i(TAG, "Création de l'écran racine (action=${intent.action ?: "-"})")
        return try {
            if (!RemoteFeatureFlags.isPlatformEnabled(RemoteFeatureFlags.Platform.ANDROID_AUTO)) {
                AppFileLog.i(TAG, "Plateforme voiture désactivée par le kill-switch distant")
                return CarUnavailableScreen(carContext)
            }
            val repository = (carContext.applicationContext as GeoTowerApp).repository
            CarHomeScreen(carContext, repository)
        } catch (error: Throwable) {
            AppFileLog.e(TAG, "Echec de la création de l'écran racine", error)
            CarErrorScreen(carContext, "onCreateScreen", error)
        }
    }

    override fun onCarConfigurationChanged(newConfiguration: Configuration) {
        super.onCarConfigurationChanged(newConfiguration)
        runCatching {
            carContext.getCarService(ScreenManager::class.java).top.invalidate()
        }
    }

    private companion object {
        private const val TAG = "GeoTowerCar"
    }
}
