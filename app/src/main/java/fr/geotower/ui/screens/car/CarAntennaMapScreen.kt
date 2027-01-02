package fr.geotower.ui.screens.car

import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.text.Spannable
import android.text.SpannableString
import androidx.car.app.CarContext
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.CarLocation
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Distance
import androidx.car.app.model.DistanceSpan
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Metadata
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Place
import androidx.car.app.model.PlaceListMapTemplate
import androidx.car.app.model.PlaceMarker
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.MapWithContentTemplate
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import fr.geotower.R
import fr.geotower.data.AnfrRepository
import fr.geotower.services.CarActiveScreen
import fr.geotower.services.CarCommand
import fr.geotower.services.CarPhoneSyncBridge
import fr.geotower.utils.AppFileLog
import fr.geotower.utils.AppConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val DEFAULT_MAP_PLACE_LIMIT = 6

/** Carte Android Auto rendue par l'hôte, sans surface applicative. */
class CarAntennaMapScreen(
    carContext: CarContext,
    private val repository: AnfrRepository
) : Screen(carContext) {

    private val carExceptionHandler = CoroutineExceptionHandler { _, error ->
        AppFileLog.e(CAR_LOG_TAG, "Exception coroutine non interceptée dans CarAntennaMapScreen", error)
    }
    private val screenScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + carExceptionHandler)
    private val sitesLoader = CarNearbySitesLoader(carContext, repository)
    private val surfaceController = CarMapSurfaceController(carContext, screenScope)
    private var state: CarSitesLoadResult = CarSitesLoadResult.Loading
    private var selectedSiteId: String? = null
    private var trackNearest: Boolean = true
    private var forceScrollToTop: Boolean = false
    private var lastVisibleStartIndex: Int? = null
    private var refreshJob: Job? = null
    private var locationUpdateJob: Job? = null
    private var syncCommandJob: Job? = null
    private var lastLoadedLocation: Location? = null
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(carContext)
    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            onNewCarLocation(location)
        }
    }
    private val gpsLocationListener = LocationListener { location ->
        onNewCarLocation(location)
    }
    private var templateRequestCount = 0L
    private var lifecycleEventCount = 0L

    init {
        val useAppSurface = CarMapSurfaceController.supportsMapWithContent(carContext)
        carLog("Carte: création de CarAntennaMapScreen, renderer=${if (useAppSurface) "APP_SURFACE_MAP_WITH_CONTENT" else "HOST_PLACE_LIST_V3_OPERATOR_ICON"} (${mapDiagnosticState()})")
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                carLog("Carte: onStart #${++lifecycleEventCount} (${mapDiagnosticState()})")
                if (CarMapSurfaceController.supportsMapWithContent(carContext)) {
                    surfaceController.attach()
                    surfaceController.refreshThemeIfNeeded()
                }
                if (state == CarSitesLoadResult.MissingLocationPermission && hasCarLocationPermission(carContext)) {
                    carLog("Carte: permission retrouvée pendant onStart, rechargement des sites")
                    loadPreviewLocation()
        loadSites()
                }
                startLocationUpdates()
                startSyncCommandListener()
            }

            override fun onStop(owner: LifecycleOwner) {
                stopLocationUpdates()
                refreshJob?.cancel()
                refreshJob = null
                syncCommandJob?.cancel()
                syncCommandJob = null
                surfaceController.pause()
            }

            override fun onDestroy(owner: LifecycleOwner) {
                carLog("Carte: onDestroy #${++lifecycleEventCount} (${mapDiagnosticState()})")
                stopLocationUpdates()
                refreshJob?.cancel()
                locationUpdateJob?.cancel()
                surfaceController.destroy()
                screenScope.cancel()
            }
        })
        loadPreviewLocation()
        loadSites()
    }

    private fun startSyncCommandListener() {
        syncCommandJob?.cancel()
        syncCommandJob = screenScope.launch {
            CarPhoneSyncBridge.commands.collect { command ->
                when (command) {
                    CarCommand.RefreshCar -> manualRefreshLocationAndMap()
                    CarCommand.RefreshMapConfig -> {
                        surfaceController.refreshThemeIfNeeded()
                        stopLocationUpdates()
                        startLocationUpdates()
                        manualRefreshLocationAndMap()
                    }
                    is CarCommand.SetTrackNearest -> {
                        trackNearest = command.enabled
                        if (trackNearest) {
                            lastVisibleStartIndex = null
                            forceScrollToTop = true
                            (state as? CarSitesLoadResult.Loaded)?.sites?.firstOrNull()?.let { nearest ->
                                selectedSiteId = nearest.idAnfr
                                surfaceController.selectSite(nearest)
                            }
                        }
                        CarPhoneSyncBridge.updateContext { it.copy(trackNearest = trackNearest) }
                        invalidate()
                    }
                    else -> Unit
                }
            }
        }
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val refreshSec = getCarMapRefreshIntervalSec(carContext)
        if (refreshSec <= 0) {
            refreshJob?.cancel()
            refreshJob = null
            return
        }
        val intervalMs = refreshSec * 1_000L
        startPeriodicRefresh(intervalMs)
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

    private fun startPeriodicRefresh(intervalMs: Long) {
        refreshJob?.cancel()
        refreshJob = screenScope.launch {
            while (isActive) {
                delay(intervalMs)
                runCatching { sitesLoader.load() }.onSuccess { result ->
                    if (result is CarSitesLoadResult.Loaded) {
                        applyUpdatedSites(result, force = false)
                    }
                }
            }
        }
    }

    private fun stopLocationUpdates() {
        runCatching { fusedLocationClient.removeLocationUpdates(locationCallback) }
        runCatching {
            val lm = carContext.getSystemService(android.content.Context.LOCATION_SERVICE) as? LocationManager
            lm?.removeUpdates(gpsLocationListener)
        }
    }

    private fun onNewCarLocation(location: Location) {
        surfaceController.updateLiveLocation(location)
        val prev = lastLoadedLocation
        if (prev != null && prev.distanceTo(location) < 5f) return
        lastLoadedLocation = location
        locationUpdateJob?.cancel()
        locationUpdateJob = screenScope.launch {
            runCatching { sitesLoader.loadAt(location) }.onSuccess { result ->
                applyUpdatedSites(result)
            }
        }
    }

    private fun manualRefreshLocationAndMap() {
        carLog("Carte: actualisation manuelle de la position et de la carte")
        lastLoadedLocation = null
        locationUpdateJob?.cancel()
        locationUpdateJob = screenScope.launch {
            runCatching { sitesLoader.load() }.onSuccess { result ->
                if (result is CarSitesLoadResult.Loaded) {
                    applyUpdatedSites(result, force = true)
                } else {
                    state = result
                    invalidate()
                }
            }
        }
    }

    private fun applyUpdatedSites(result: CarSitesLoadResult, force: Boolean = false) {
        if (result !is CarSitesLoadResult.Loaded) return
        val current = (state as? CarSitesLoadResult.Loaded)?.sites.orEmpty()
        val validNew = result.sites.filter(::hasValidCoordinates)
        if (validNew.isEmpty()) return
        val first = validNew.first()
        lastLoadedLocation = Location("car").apply {
            latitude = first.userLatitude
            longitude = first.userLongitude
        }
        if (force || current.isEmpty() || hasSignificantCarSiteChanges(current, validNew)) {
            val listChanged = force || current.isEmpty() || hasSignificantCarListChanges(current, validNew)
            state = CarSitesLoadResult.Loaded(validNew)
            val shown = validNew.take(DEFAULT_MAP_PLACE_LIMIT)
            val active = if (trackNearest) {
                shown.firstOrNull()
            } else {
                shown.firstOrNull { it.idAnfr == selectedSiteId } ?: shown.firstOrNull()
            }
            val selectionChanged = active?.idAnfr != selectedSiteId
            selectedSiteId = active?.idAnfr
            surfaceController.setSites(shown, selectedSite = active)
            if (listChanged || selectionChanged) {
                invalidate()
            }
        }
    }

    override fun onGetTemplate(): Template = carTemplateOrError(carContext, "CarAntennaMapScreen") {
        surfaceController.refreshThemeIfNeeded()
        carLog(
            "Carte: onGetTemplate #${++templateRequestCount}, " +
                "état=${state.javaClass.simpleName}, ${mapDiagnosticState()}"
        )
        when (val currentState = state) {
            CarSitesLoadResult.Loading -> loadingTemplate()
            is CarSitesLoadResult.Loaded -> {
                val validSites = currentState.sites.filter(::hasValidCoordinates)
                carLog("Carte: données chargées=${currentState.sites.size}, coordonnées valides=${validSites.size}")
                if (validSites.isEmpty()) {
                    messageTemplate(
                        title = carContext.getString(R.string.car_map_title),
                        message = carContext.getString(R.string.car_no_sites_nearby),
                        actionTitle = carContext.getString(R.string.common_try_again),
                        action = ::loadSites
                    )
                } else {
                    loadedTemplate(validSites)
                }
            }
            CarSitesLoadResult.MissingLocationPermission -> missingPermissionTemplate()
            CarSitesLoadResult.Empty -> messageTemplate(
                title = carContext.getString(R.string.car_map_title),
                message = carContext.getString(R.string.car_no_sites_nearby),
                actionTitle = carContext.getString(R.string.common_try_again),
                action = ::loadSites
            )
            CarSitesLoadResult.DatabaseMissing -> messageTemplate(
                title = carContext.getString(R.string.car_map_title),
                message = carContext.getString(R.string.car_database_missing),
                actionTitle = carContext.getString(R.string.common_try_again),
                action = ::loadSites
            )
            is CarSitesLoadResult.Error -> messageTemplate(
                title = carContext.getString(R.string.car_map_title),
                message = currentState.message,
                actionTitle = carContext.getString(R.string.common_try_again),
                action = ::loadSites
            )
        }
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun loadPreviewLocation() {
        if (!hasCarLocationPermission(carContext)) return
        runCatching {
            val lm = carContext.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
                ?: return
            val lastKnown = lm.getProviders(true)
                .mapNotNull { provider -> lm.getLastKnownLocation(provider) }
                .maxByOrNull { it.time }
            if (lastKnown != null) {
                surfaceController.setPreviewLocation(lastKnown.latitude, lastKnown.longitude)
            }
        }
    }

    private fun loadSites() {
        val startedAt = android.os.SystemClock.elapsedRealtime()
        carLog("Carte: début chargement des sites (${mapDiagnosticState()})")
        state = CarSitesLoadResult.Loading
        invalidate()

        screenScope.launch {
            try {
                state = sitesLoader.load()
                carLog(
                    "Carte: fin chargement des sites en " +
                        "${android.os.SystemClock.elapsedRealtime() - startedAt} ms, " +
                        "résultat=${state.javaClass.simpleName}"
                )
                invalidate()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                AppFileLog.e(CAR_LOG_TAG, "Echec du chargement de la carte voiture", error)
                carLog(
                    "Carte: chargement en échec après " +
                        "${android.os.SystemClock.elapsedRealtime() - startedAt} ms, " +
                        "${error.javaClass.simpleName}"
                )
                state = CarSitesLoadResult.Error(
                    "${error.javaClass.simpleName} : ${error.message ?: "-"}".take(200)
                )
                invalidate()
            }
        }
    }

    private fun loadedTemplate(sites: List<CarSiteListItem>): Template {
        if (CarMapSurfaceController.supportsMapWithContent(carContext)) {
            return runCatching {
                mapWithContentTemplate(sites)
            }.onFailure {
                AppFileLog.e(CAR_LOG_TAG, "Echec MapWithContentTemplate, repli sur PlaceListMapTemplate", it)
            }.getOrElse {
                placeListMapTemplate(sites)
            }
        }
        carLog("Carte: renderer=HOST_PLACE_LIST_V3_OPERATOR_ICON, sites=${sites.size}, carte fournie par l'hôte")
        return placeListMapTemplate(sites)
    }

    private fun mapWithContentTemplate(sites: List<CarSiteListItem>): Template {
        val screenManager = carContext.getCarService(ScreenManager::class.java)
        val hostLimit = runCatching {
            carContext.getCarService(ConstraintManager::class.java)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        }.getOrElse { DEFAULT_MAP_PLACE_LIMIT }.coerceAtLeast(1)
        val shownSites = sites.take(hostLimit)
        val activeSite = if (trackNearest) {
            shownSites.firstOrNull()
        } else {
            shownSites.firstOrNull { it.idAnfr == selectedSiteId } ?: shownSites.firstOrNull()
        }
        selectedSiteId = activeSite?.idAnfr
        CarPhoneSyncBridge.updateContext {
            it.copy(
                screen = CarActiveScreen.MAP,
                selectedSite = activeSite ?: it.selectedSite,
                nearbySiteCount = sites.size,
                trackNearest = trackNearest
            )
        }
        surfaceController.setSites(shownSites, selectedSite = activeSite)

        val actionStrip = surfaceController.buildViewModeActionStrip(
            onRefresh = ::manualRefreshLocationAndMap,
            trackNearest = trackNearest,
            onToggleTrackNearest = {
                trackNearest = !trackNearest
                if (trackNearest) {
                    lastVisibleStartIndex = null
                    forceScrollToTop = true
                    shownSites.firstOrNull()?.let { nearest ->
                        selectedSiteId = nearest.idAnfr
                        surfaceController.selectSite(nearest)
                    }
                }
                invalidate()
            }
        ) { invalidate() }

        if (forceScrollToTop) {
            forceScrollToTop = false
            screenScope.launch {
                delay(60L)
                invalidate()
            }
            val resetList = ListTemplate.Builder()
                .setLoading(true)
                .setTitle(carContext.getString(R.string.car_map_title))
                .setHeaderAction(carHeaderAction())
                .build()
            return MapWithContentTemplate.Builder()
                .setContentTemplate(resetList)
                .setActionStrip(actionStrip)
                .build()
        }

        val itemList = ItemList.Builder()
            .setOnItemsVisibilityChangedListener { startIndex, _ ->
                val previousStart = lastVisibleStartIndex
                lastVisibleStartIndex = startIndex
                if (previousStart != null && previousStart != startIndex) {
                    val scrolledSite = shownSites.getOrNull(startIndex) ?: return@setOnItemsVisibilityChangedListener
                    if (scrolledSite.idAnfr != selectedSiteId) {
                        if (startIndex > 0) {
                            trackNearest = false
                        }
                        selectedSiteId = scrolledSite.idAnfr
                        surfaceController.selectSite(scrolledSite)
                        invalidate()
                    }
                }
            }
        shownSites.forEachIndexed { index, site ->
            val isSelected = site.idAnfr == selectedSiteId
            val rowTitle = if (isSelected) "▶ ${site.title}" else site.title
            itemList.addItem(
                Row.Builder()
                    .setImage(carOperatorGridIcon(carContext, site.operators), Row.IMAGE_TYPE_LARGE)
                    .setTitle(rowTitle)
                    .addText(formatCarDistance(site.distanceMeters))
                    .addText(carSiteDescriptionLine(site))
                    .setOnClickListener {
                        if (site.idAnfr != selectedSiteId) {
                            if (index > 0) {
                                trackNearest = false
                            }
                            selectedSiteId = site.idAnfr
                            surfaceController.selectSite(site)
                            invalidate()
                        } else {
                            screenManager.push(CarSiteDetailScreen(carContext, site))
                        }
                    }
                    .build()
            )
        }

        val listTemplate = ListTemplate.Builder()
            .setSingleList(itemList.build())
            .setTitle(carContext.getString(R.string.car_map_title))
            .setHeaderAction(carHeaderAction())
            .build()

        return MapWithContentTemplate.Builder()
            .setContentTemplate(listTemplate)
            .setActionStrip(actionStrip)
            .build()
    }

    /** L'hôte Android Auto dessine le fond et les marqueurs de ce template POI. */
    private fun placeListMapTemplate(sites: List<CarSiteListItem>): Template {
        val screenManager = carContext.getCarService(ScreenManager::class.java)
        val hostLimit = runCatching {
            carContext.getCarService(ConstraintManager::class.java)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_PLACE_LIST)
        }.getOrElse { DEFAULT_MAP_PLACE_LIMIT }.coerceAtLeast(1)
        val shownSites = sites.take(hostLimit)
        carLog(
            "Carte hôte: sites=${sites.size}, marqueurs=${shownSites.size}, limiteHôte=$hostLimit, " +
                "provider configuré=${AppConfig.mapProvider.intValue} (ignoré par PlaceListMapTemplate)"
        )

        val items = ItemList.Builder()
        shownSites.forEachIndexed { index, site ->
            // Le marqueur appartient au Place : l'hôte le rend sur la carte et dans la liste.
            // Une image d'opérateurs séparée n'est pas autorisée sur une Row de PlaceListMapTemplate.
            val place = Place.Builder(CarLocation.create(site.latitude, site.longitude))
                .setMarker(antennaPlaceMarker(site, index))
                .build()
            val row = Row.Builder()
                .setTitle(site.title)
                .addText(distanceLineWithSpan(site))
                .addText(carSiteDescriptionLine(site))
                .setMetadata(Metadata.Builder().setPlace(place).build())
                .setOnClickListener {
                    screenManager.push(CarSiteDetailScreen(carContext, site))
                }
            items.addItem(row.build())
        }

        return runCatching {
            PlaceListMapTemplate.Builder()
                .setTitle(carContext.getString(R.string.car_map_title))
                .setHeaderAction(carHeaderAction())
                // Le host peut reconstruire le template après un changement de permission. Ne
                // jamais activer cette option si l'autorisation a été retirée entre deux rendus.
                .setCurrentLocationEnabled(hasCarLocationPermission(carContext))
                .setItemList(items.build())
                .build()
        }.onFailure {
            AppFileLog.e(CAR_LOG_TAG, "Echec de construction du template carte", it)
        }.getOrElse {
            // Une ancienne version d'hôte ou une contrainte inattendue ne doit pas faire tomber
            // toute la session : la liste reste une représentation sûre des mêmes sites.
            fallbackListTemplate(shownSites)
        }
    }

    private fun mapDiagnosticState(): String {
        val apiLevel = runCatching { carContext.getCarAppApiLevel() }.getOrElse { -1 }
        fun permission(permission: String): String = runCatching {
            if (carContext.checkSelfPermission(permission) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                "accordée"
            } else {
                "refusée/non accordée"
            }
        }.getOrElse { "erreur:${it.javaClass.simpleName}" }

        return "api=$apiLevel, MAP_TEMPLATES=${permission("androidx.car.app.MAP_TEMPLATES")}, " +
            "localisation=${hasCarLocationPermission(carContext)}"
    }

    private fun fallbackListTemplate(sites: List<CarSiteListItem>): Template {
        val screenManager = carContext.getCarService(ScreenManager::class.java)
        val hostLimit = runCatching {
            carContext.getCarService(ConstraintManager::class.java)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        }.getOrElse { DEFAULT_MAP_PLACE_LIMIT }.coerceAtLeast(1)

        val items = ItemList.Builder()
        sites.take(hostLimit).forEach { site ->
            val row = Row.Builder()
                    .setImage(carOperatorGridIcon(carContext, site.operators), Row.IMAGE_TYPE_LARGE)
                    .setTitle(site.title)
                    .addText(formatCarDistance(site.distanceMeters))
                    .addText(carSiteDescriptionLine(site))
                    .setOnClickListener {
                        screenManager.push(CarSiteDetailScreen(carContext, site))
                    }
            items.addItem(row.build())
        }

        return ListTemplate.Builder()
            .setTitle(carContext.getString(R.string.car_map_title))
            .setHeaderAction(carHeaderAction())
            .setSingleList(items.build())
            .build()
    }

    private fun distanceLineWithSpan(site: CarSiteListItem): CharSequence {
        val distance = SpannableString(" ")
        distance.setSpan(
            DistanceSpan.create(distanceForTemplate(site.distanceMeters)),
            0,
            1,
            Spannable.SPAN_INCLUSIVE_INCLUSIVE
        )
        return distance
    }

    /** Marqueur opérateur pour la carte et la liste du volet Android Auto. */
    private fun antennaPlaceMarker(site: CarSiteListItem, index: Int): PlaceMarker {
        return runCatching {
            PlaceMarker.Builder()
                .setIcon(carOperatorGridIcon(carContext, site.operators), PlaceMarker.TYPE_IMAGE)
                .build()
        }.onFailure {
            AppFileLog.e(CAR_LOG_TAG, "Impossible de composer le marqueur opérateur pour ${site.idAnfr}", it)
        }.getOrElse {
            PlaceMarker.Builder().setLabel((index + 1).toString()).build()
        }
    }

    private fun distanceForTemplate(distanceMeters: Float): Distance {
        val meters = distanceMeters.toDouble().coerceAtLeast(0.0)
        return if (AppConfig.distanceUnit.intValue == 1) {
            val miles = meters / 1_609.344
            if (miles < 0.1) {
                Distance.create(meters * 3.28084, Distance.UNIT_FEET)
            } else {
                Distance.create(miles, Distance.UNIT_MILES)
            }
        } else if (meters >= 1_000.0) {
            Distance.create(meters / 1_000.0, Distance.UNIT_KILOMETERS)
        } else {
            Distance.create(meters, Distance.UNIT_METERS)
        }
    }

    private fun loadingTemplate(): Template {
        if (CarMapSurfaceController.supportsMapWithContent(carContext)) {
            val loadingList = ListTemplate.Builder()
                .setLoading(true)
                .setTitle(carContext.getString(R.string.car_map_title))
                .setHeaderAction(carHeaderAction())
                .build()
            return MapWithContentTemplate.Builder()
                .setContentTemplate(loadingList)
                .build()
        }
        return PlaceListMapTemplate.Builder()
            .setTitle(carContext.getString(R.string.car_map_title))
            .setHeaderAction(carHeaderAction())
            .setLoading(true)
            .build()
    }

    private fun missingPermissionTemplate(): Template {
        return MessageTemplate.Builder(carContext.getString(R.string.car_location_permission_message))
            .setTitle(carContext.getString(R.string.car_location_required))
            .setHeaderAction(carHeaderAction())
            .addAction(
                Action.Builder()
                    .setTitle(carContext.getString(R.string.car_grant_permission))
                    .setOnClickListener { requestLocationPermission() }
                    .build()
            )
            .build()
    }

    private fun requestLocationPermission() {
        runCatching {
            carContext.requestPermissions(CAR_LOCATION_PERMISSIONS) { granted, _ ->
                if (granted.isEmpty()) {
                    state = CarSitesLoadResult.MissingLocationPermission
                } else {
                    loadPreviewLocation()
        loadSites()
                }
                invalidate()
            }
        }.onFailure {
            AppFileLog.e(CAR_LOG_TAG, "Echec de la demande de localisation pour la carte", it)
            state = CarSitesLoadResult.Error(carContext.getString(R.string.car_permission_denied))
            invalidate()
        }
    }

    private fun hasValidCoordinates(site: CarSiteListItem): Boolean {
        return site.latitude.isFinite() &&
            site.longitude.isFinite() &&
            site.userLatitude.isFinite() &&
            site.userLongitude.isFinite() &&
            site.distanceMeters.isFinite() &&
            site.distanceMeters >= 0f &&
            site.latitude in -90.0..90.0 &&
            site.longitude in -180.0..180.0 &&
            site.userLatitude in -90.0..90.0 &&
            site.userLongitude in -180.0..180.0
    }

    private fun messageTemplate(
        title: String,
        message: String,
        actionTitle: String,
        action: () -> Unit
    ): Template {
        return MessageTemplate.Builder(message)
            .setTitle(title)
            .setHeaderAction(carHeaderAction())
            .addAction(
                Action.Builder()
                    .setTitle(actionTitle)
                    .setOnClickListener(action)
                    .build()
            )
            .build()
    }
}
