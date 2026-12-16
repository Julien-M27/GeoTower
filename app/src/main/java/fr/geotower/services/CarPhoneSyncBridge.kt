package fr.geotower.services

import fr.geotower.ui.screens.car.CarSiteListItem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class CarActiveScreen {
    HOME,
    NEARBY,
    MAP,
    SITE_DETAIL,
    TRIPS,
    TRIP_FOLLOW,
    SETTINGS
}

data class CarLiveContext(
    val screen: CarActiveScreen = CarActiveScreen.HOME,
    val selectedSite: CarSiteListItem? = null,
    val nearbySiteCount: Int? = null,
    val activeTripId: String? = null,
    val activeTripName: String? = null,
    val activeTripStepNumber: Int? = null,
    val activeTripTotalSteps: Int? = null,
    val trackNearest: Boolean = true
)

sealed interface CarCommand {
    data class ShowSiteOnCar(val site: CarSiteListItem) : CarCommand
    data class StartTripOnCar(val tripId: String) : CarCommand
    data object RefreshCar : CarCommand
    data class SetTrackNearest(val enabled: Boolean) : CarCommand
    data object RefreshMapConfig : CarCommand
}

object CarPhoneSyncBridge {
    private val _liveContext = MutableStateFlow(CarLiveContext())
    val liveContext: StateFlow<CarLiveContext> = _liveContext.asStateFlow()

    private val _commands = MutableSharedFlow<CarCommand>(extraBufferCapacity = 16)
    val commands: SharedFlow<CarCommand> = _commands.asSharedFlow()

    private val _tripUpdates = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val tripUpdates: SharedFlow<String> = _tripUpdates.asSharedFlow()

    private val _phoneOpenRequests = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val phoneOpenRequests: SharedFlow<String> = _phoneOpenRequests.asSharedFlow()

    fun updateContext(transform: (CarLiveContext) -> CarLiveContext) {
        _liveContext.update(transform)
    }

    fun sendCommand(command: CarCommand) {
        _commands.tryEmit(command)
    }

    fun notifyTripUpdated(tripId: String) {
        _tripUpdates.tryEmit(tripId)
    }

    fun requestOpenOnPhone(route: String) {
        _phoneOpenRequests.tryEmit(route)
    }

    fun reset() {
        _liveContext.value = CarLiveContext()
    }
}
