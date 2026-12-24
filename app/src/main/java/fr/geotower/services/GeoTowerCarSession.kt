package fr.geotower.services

import android.content.Intent
import androidx.car.app.Screen
import android.content.res.Configuration
import androidx.car.app.ScreenManager
import androidx.car.app.Session
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import fr.geotower.GeoTowerApp
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.ui.screens.car.CarDrivingState
import fr.geotower.ui.screens.car.CarErrorScreen
import fr.geotower.ui.screens.car.CarHomeScreen
import fr.geotower.ui.screens.car.CarSiteDetailScreen
import fr.geotower.ui.screens.car.CarSpeedMovingObserver
import fr.geotower.ui.screens.car.CarTripFollowScreen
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
    private var commandJob: Job? = null
    private var speedObserverRegistered = false

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                CarSessionStatus.setActive(true)
                if (!speedObserverRegistered) {
                    speedObserverRegistered = true
                    lifecycle.addObserver(CarSpeedMovingObserver(carContext) {
                        runCatching {
                            carContext.getCarService(ScreenManager::class.java).top.invalidate()
                        }
                    })
                }
                startCommandListener()
            }

            override fun onStop(owner: LifecycleOwner) {
                commandJob?.cancel()
                commandJob = null
            }

            override fun onDestroy(owner: LifecycleOwner) {
                commandJob?.cancel()
                commandJob = null
                CarSessionStatus.setActive(false)
                CarDrivingState.reset()
                CarPhoneSyncBridge.reset()
            }
        })
    }

    private fun startCommandListener() {
        commandJob?.cancel()
        commandJob = lifecycleScope.launch {
            CarPhoneSyncBridge.commands.collect { command ->
                val screenManager = runCatching {
                    carContext.getCarService(ScreenManager::class.java)
                }.getOrNull() ?: return@collect
                when (command) {
                    is CarCommand.ShowSiteOnCar -> {
                        runCatching {
                            screenManager.push(CarSiteDetailScreen(carContext, command.site))
                        }.onFailure {
                            AppFileLog.e(TAG, "Echec ouverture site depuis le téléphone", it)
                        }
                    }
                    is CarCommand.StartTripOnCar -> {
                        runCatching {
                            screenManager.push(CarTripFollowScreen(carContext, command.tripId))
                        }.onFailure {
                            AppFileLog.e(TAG, "Echec ouverture trajet depuis le téléphone", it)
                        }
                    }
                    CarCommand.RefreshCar,
                    is CarCommand.SetTrackNearest,
                    CarCommand.RefreshMapConfig -> Unit
                }
            }
        }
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
