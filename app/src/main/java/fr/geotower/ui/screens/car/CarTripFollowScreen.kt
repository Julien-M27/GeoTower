package fr.geotower.ui.screens.car

import android.annotation.SuppressLint
import android.content.Intent
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Looper
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.model.Action
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.MapWithContentTemplate
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import fr.geotower.R
import fr.geotower.data.trip.TripFollowStatus
import fr.geotower.data.trip.TripPlan
import fr.geotower.data.trip.TripPlanStore
import fr.geotower.data.trip.TripStep
import fr.geotower.data.trip.computeTripFollowStatus
import fr.geotower.services.CarActiveScreen
import fr.geotower.services.CarCommand
import fr.geotower.services.CarPhoneSyncBridge
import fr.geotower.utils.AppFileLog
import fr.geotower.utils.LocationHelper
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

class CarTripFollowScreen(
    carContext: CarContext,
    private val tripId: String
) : Screen(carContext) {

    private val exceptionHandler = CoroutineExceptionHandler { _, error ->
        AppFileLog.e(CAR_LOG_TAG, "Exception coroutine CarTripFollowScreen", error)
    }
    private val screenScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)
    private val surfaceController = CarMapSurfaceController(carContext, screenScope)
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(carContext)

    private var plan: TripPlan? = TripPlanStore.readOne(carContext, tripId)
    private var currentLocation: Location? = initialKnownLocation()
    private var followStatus: TripFollowStatus? = null
    private var manualRefreshJob: Job? = null
    private var syncJob: Job? = null

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let(::onNewLocation)
        }
    }
    private val gpsLocationListener = LocationListener { location ->
        onNewLocation(location)
    }

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                plan = TripPlanStore.readOne(carContext, tripId)
                if (CarMapSurfaceController.supportsMapWithContent(carContext)) {
                    surfaceController.attach()
                    surfaceController.refreshThemeIfNeeded()
                }
                startLocationUpdates()
                startSyncListeners()
                recomputeFollowStatus(invalidateUi = true)
            }

            override fun onStop(owner: LifecycleOwner) {
                stopLocationUpdates()
                syncJob?.cancel()
                syncJob = null
                surfaceController.pause()
            }

            override fun onDestroy(owner: LifecycleOwner) {
                stopLocationUpdates()
                surfaceController.destroy()
                screenScope.cancel()
            }
        })
        recomputeFollowStatus(invalidateUi = false)
    }

    private fun startSyncListeners() {
        syncJob?.cancel()
        syncJob = screenScope.launch {
            launch {
                CarPhoneSyncBridge.tripUpdates.collect { updatedTripId ->
                    if (updatedTripId == tripId) {
                        plan = TripPlanStore.readOne(carContext, tripId)
                        recomputeFollowStatus(invalidateUi = true)
                    }
                }
            }
            launch {
                CarPhoneSyncBridge.commands.collect { command ->
                    when (command) {
                        CarCommand.RefreshCar -> {
                            plan = TripPlanStore.readOne(carContext, tripId)
                            recomputeFollowStatus(invalidateUi = true)
                        }
                        CarCommand.RefreshMapConfig -> {
                            surfaceController.refreshThemeIfNeeded()
                            recomputeFollowStatus(invalidateUi = true)
                        }
                        else -> Unit
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun initialKnownLocation(): Location? {
        if (!hasCarLocationPermission(carContext)) return null
        return runCatching {
            val lm = carContext.getSystemService(android.content.Context.LOCATION_SERVICE) as? LocationManager
            lm?.getProviders(true)
                ?.mapNotNull { lm.getLastKnownLocation(it) }
                ?.maxByOrNull { it.time }
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (!hasCarLocationPermission(carContext)) return
        val startGpsFallback = {
            runCatching {
                val lm = carContext.getSystemService(android.content.Context.LOCATION_SERVICE) as? LocationManager
                if (lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true) {
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1_000L, 0f, gpsLocationListener, Looper.getMainLooper())
                }
            }
        }
        val fusedStarted = runCatching {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
                .setMinUpdateIntervalMillis(1_000L)
                .setMinUpdateDistanceMeters(0f)
                .build()
            fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
                .addOnFailureListener { startGpsFallback() }
            true
        }.getOrDefault(false)
        if (!fusedStarted) startGpsFallback()
    }

    private fun stopLocationUpdates() {
        runCatching { fusedLocationClient.removeLocationUpdates(locationCallback) }
        runCatching {
            val lm = carContext.getSystemService(android.content.Context.LOCATION_SERVICE) as? LocationManager
            lm?.removeUpdates(gpsLocationListener)
        }
    }

    private fun onNewLocation(location: Location) {
        surfaceController.updateLiveLocation(location)
        val prev = currentLocation
        if (prev != null && prev.distanceTo(location) < 5f) return
        currentLocation = location
        recomputeFollowStatus(invalidateUi = true)
    }

    private fun recomputeFollowStatus(invalidateUi: Boolean) {
        val currentPlan = plan ?: return
        val loc = currentLocation
        if (loc != null) {
            val status = computeTripFollowStatus(currentPlan, loc.latitude, loc.longitude)
            if (status.reachedStepIndices.isNotEmpty()) {
                val now = System.currentTimeMillis()
                val updatedSteps = currentPlan.steps.mapIndexed { idx, step ->
                    if (idx in status.reachedStepIndices && step.visitedAtMillis == null) {
                        step.copy(visitedAtMillis = now)
                    } else {
                        step
                    }
                }
                val updatedPlan = currentPlan.withUpdatedStepVisits(updatedSteps)
                TripPlanStore.save(carContext, updatedPlan, updatedAtMillis = now)
                plan = updatedPlan
                followStatus = computeTripFollowStatus(updatedPlan, loc.latitude, loc.longitude)
            } else {
                followStatus = status
            }
        }
        val activePlan = plan ?: return
        val nextIdx = followStatus?.nextStepIndex
            ?: activePlan.steps.indexOfFirst { it.visitedAtMillis == null }.takeIf { it >= 0 }
        val userLat = loc?.latitude ?: activePlan.steps.firstOrNull()?.latitude ?: 0.0
        val userLon = loc?.longitude ?: activePlan.steps.firstOrNull()?.longitude ?: 0.0
        surfaceController.setTripRoute(activePlan, userLat, userLon, nextIdx)
        if (invalidateUi) {
            invalidate()
        }
    }

    override fun onGetTemplate(): Template = carTemplateOrError(carContext, "CarTripFollowScreen") {
        surfaceController.refreshThemeIfNeeded()
        val currentPlan = plan
        if (currentPlan == null || currentPlan.steps.isEmpty()) {
            return@carTemplateOrError MessageTemplate.Builder(carContext.getString(R.string.car_trips_empty))
                .setTitle(carContext.getString(R.string.car_menu_trips))
                .setHeaderAction(Action.BACK)
                .build()
        }

        val nextIdx = followStatus?.nextStepIndex
            ?: currentPlan.steps.indexOfFirst { it.visitedAtMillis == null }.takeIf { it >= 0 }
        CarPhoneSyncBridge.updateContext {
            it.copy(
                screen = CarActiveScreen.TRIP_FOLLOW,
                activeTripId = currentPlan.id,
                activeTripName = currentPlan.name,
                activeTripStepNumber = nextIdx?.plus(1),
                activeTripTotalSteps = currentPlan.steps.size
            )
        }
        val nextStep = nextIdx?.let { currentPlan.steps.getOrNull(it) }
        val paneBuilder = Pane.Builder()

        if (nextStep != null && nextIdx != null) {
            val rawLabel = nextStep.label.trim()
            val stepLabel = when {
                rawLabel.isBlank() -> carContext.getString(R.string.car_trip_step_fallback, nextIdx + 1)
                rawLabel.equals("BOUYGUES", ignoreCase = true) ||
                    rawLabel.equals("BOUYGUES TELECOM", ignoreCase = true) ||
                    rawLabel.equals("ORANGE", ignoreCase = true) ||
                    rawLabel.equals("SFR", ignoreCase = true) ||
                    rawLabel.equals("FREE", ignoreCase = true) ||
                    rawLabel.equals("FREE MOBILE", ignoreCase = true) -> formatCarOperatorName(rawLabel)
                rawLabel.any(Char::isLetter) && rawLabel == rawLabel.uppercase(java.util.Locale.ROOT) ->
                    rawLabel.lowercase(java.util.Locale.ROOT).replaceFirstChar { it.titlecase(java.util.Locale.ROOT) }
                else -> rawLabel
            }
            paneBuilder.addRow(
                Row.Builder()
                    .setTitle(carContext.getString(R.string.car_trip_step_progress, nextIdx + 1, currentPlan.steps.size))
                    .addText(stepLabel)
                    .build()
            )
            val distText = followStatus?.distanceToNextMeters?.let { formatCarDistance(it.toFloat()) } ?: "-"
            val remDist = followStatus?.remainingDistanceMeters?.let { formatCarDistance(it.toFloat()) }
            val remDur = followStatus?.remainingDurationSeconds?.let(::formatDuration)
            val remainingSummary = listOfNotNull(remDist, remDur).joinToString(" · ")
            paneBuilder.addRow(
                Row.Builder()
                    .setTitle(carContext.getString(R.string.car_distance))
                    .addText(
                        if (remainingSummary.isNotBlank()) {
                            "$distText (${carContext.getString(R.string.car_trip_remaining)} : $remainingSummary)"
                        } else {
                            distText
                        }
                    )
                    .build()
            )
            paneBuilder.addAction(
                Action.Builder()
                    .setTitle(carContext.getString(R.string.car_trip_validate_step))
                    .setOnClickListener { validateStep(nextIdx) }
                    .build()
            )
            paneBuilder.addAction(
                Action.Builder()
                    .setTitle(carContext.getString(R.string.car_navigate))
                    .setOnClickListener { navigateToStep(nextStep) }
                    .build()
            )
        } else {
            paneBuilder.addRow(
                Row.Builder()
                    .setTitle(carContext.getString(R.string.car_trip_completed))
                    .addText(
                        carContext.getString(
                            R.string.car_trip_step_progress,
                            currentPlan.visitedCount(),
                            currentPlan.steps.size
                        )
                    )
                    .build()
            )
        }

        val paneTemplate = PaneTemplate.Builder(paneBuilder.build())
            .setTitle(currentPlan.name.ifBlank { carContext.getString(R.string.car_menu_trips) })
            .setHeaderAction(Action.BACK)
            .build()

        if (CarMapSurfaceController.supportsMapWithContent(carContext)) {
            return@carTemplateOrError runCatching {
                MapWithContentTemplate.Builder()
                    .setContentTemplate(paneTemplate)
                    .setActionStrip(surfaceController.buildRefreshActionStrip(::manualRefreshLocationAndMap))
                    .build()
            }.onFailure {
                AppFileLog.e(CAR_LOG_TAG, "Echec MapWithContentTemplate trajet, repli PaneTemplate", it)
            }.getOrElse {
                paneTemplate
            }
        }
        paneTemplate
    }

    private fun manualRefreshLocationAndMap() {
        if (!hasCarLocationPermission(carContext)) {
            surfaceController.forceRefresh()
            return
        }
        manualRefreshJob?.cancel()
        manualRefreshJob = screenScope.launch {
            val fresh = withTimeoutOrNull(4_000L) {
                LocationHelper(carContext).getCurrentLocation()
            } ?: initialKnownLocation()
            if (fresh != null) {
                currentLocation = fresh
            }
            recomputeFollowStatus(invalidateUi = true)
        }
    }

    private fun validateStep(stepIndex: Int) {
        val currentPlan = plan ?: return
        val now = System.currentTimeMillis()
        val updatedSteps = currentPlan.steps.mapIndexed { idx, step ->
            if (idx == stepIndex && step.visitedAtMillis == null) {
                step.copy(visitedAtMillis = now)
            } else {
                step
            }
        }
        val updatedPlan = currentPlan.withUpdatedStepVisits(updatedSteps)
        TripPlanStore.save(carContext, updatedPlan, updatedAtMillis = now)
        plan = updatedPlan
        recomputeFollowStatus(invalidateUi = true)
    }

    private fun navigateToStep(step: TripStep) {
        val label = Uri.encode(step.label.ifBlank { "GeoTower" })
        val uriWithLabel = Uri.parse("geo:${step.latitude},${step.longitude}?q=${step.latitude},${step.longitude}($label)")
        val simpleUri = Uri.parse("geo:${step.latitude},${step.longitude}")
        runCatching {
            carContext.startCarApp(Intent(CarContext.ACTION_NAVIGATE, uriWithLabel))
        }.recoverCatching {
            carContext.startCarApp(Intent(CarContext.ACTION_NAVIGATE, simpleUri))
        }.onFailure {
            AppFileLog.e(CAR_LOG_TAG, "Echec navigation vers l'étape ${step.label}", it)
        }
    }

    private fun formatDuration(seconds: Double): String {
        val totalMinutes = (seconds / 60.0).roundToInt().coerceAtLeast(1)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (hours > 0) "${hours}h${minutes.toString().padStart(2, '0')}" else "$totalMinutes min"
    }
}
