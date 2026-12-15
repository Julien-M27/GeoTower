package fr.geotower.ui.screens.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import fr.geotower.R
import fr.geotower.data.trip.TripPlan
import fr.geotower.data.trip.TripPlanStore
import fr.geotower.services.CarActiveScreen
import fr.geotower.services.CarPhoneSyncBridge

private const val DEFAULT_TRIPS_LIST_LIMIT = 6

class CarTripsScreen(carContext: CarContext) : Screen(carContext) {

    private var plans: List<TripPlan> = emptyList()

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                reloadPlans()
            }
        })
        reloadPlans()
    }

    private fun reloadPlans() {
        val loaded = TripPlanStore.purgeEmptyDrafts(carContext)
            .filter { it.status != TripPlan.STATUS_ARCHIVED && it.steps.isNotEmpty() }
            .sortedWith(
                compareBy<TripPlan>(
                    { it.isCompleted() },
                    { -(it.plannedAtMillis ?: it.updatedAtMillis) }
                )
            )
        plans = loaded
        invalidate()
    }

    override fun onGetTemplate(): Template = carTemplateOrError(carContext, "CarTripsScreen") {
        CarPhoneSyncBridge.updateContext { it.copy(screen = CarActiveScreen.TRIPS) }
        if (plans.isEmpty()) {
            return@carTemplateOrError MessageTemplate.Builder(carContext.getString(R.string.car_trips_empty))
                .setTitle(carContext.getString(R.string.car_menu_trips))
                .setHeaderAction(carHeaderAction())
                .build()
        }

        val hostLimit = runCatching {
            carContext.getCarService(ConstraintManager::class.java)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        }.getOrElse { DEFAULT_TRIPS_LIST_LIMIT }.coerceAtLeast(1)

        val screenManager = carContext.getCarService(ScreenManager::class.java)
        val itemList = ItemList.Builder()
        plans.take(hostLimit).forEach { plan ->
            val totalSteps = plan.relevantStepCount()
            val visited = plan.visitedCount()
            val progressText = if (plan.isCompleted()) {
                carContext.getString(R.string.car_trip_completed)
            } else {
                carContext.getString(R.string.car_trip_step_progress, visited, totalSteps)
            }
            val distance = plan.totalDistanceMeters()
            val subtitle = if (distance > 0.0) {
                "$progressText · ${formatCarDistance(distance.toFloat())}"
            } else {
                progressText
            }
            itemList.addItem(
                Row.Builder()
                    .setTitle(plan.name.ifBlank { carContext.getString(R.string.car_menu_trips) })
                    .addText(subtitle)
                    .setBrowsable(true)
                    .setOnClickListener {
                        screenManager.push(CarTripFollowScreen(carContext, plan.id))
                    }
                    .build()
            )
        }

        ListTemplate.Builder()
            .setSingleList(itemList.build())
            .setTitle(carContext.getString(R.string.car_menu_trips))
            .setHeaderAction(Action.BACK)
            .build()
    }
}
