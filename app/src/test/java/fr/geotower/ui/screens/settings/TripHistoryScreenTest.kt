package fr.geotower.ui.screens.settings

import fr.geotower.data.api.RouteApi
import fr.geotower.data.trip.TripPlan
import fr.geotower.data.trip.ladder
import fr.geotower.data.trip.plan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripHistoryScreenTest {
    @Test
    fun marksTripDoneOnlyWhenAllStepsAreVisited() {
        val initial = plan(ladder(2)).copy(status = TripPlan.STATUS_PLANNED, plannedAtMillis = 10_000L)

        val partial = initial.withUpdatedStepVisits(
            listOf(
                initial.steps[0].copy(visitedAtMillis = 1_000L),
                initial.steps[1]
            )
        )
        assertEquals(TripPlan.STATUS_PLANNED, partial.status)
        assertTrue(partial.isPerformed())
        assertFalse(partial.isCompleted())

        val done = partial.withUpdatedStepVisits(
            listOf(
                partial.steps[0],
                partial.steps[1].copy(visitedAtMillis = 2_000L)
            )
        )
        assertEquals(TripPlan.STATUS_DONE, done.status)
        assertTrue(done.isPerformed())
        assertTrue(done.isCompleted())
        assertEquals(2_000L, done.completedAtMillis())

        val reverted = done.withUpdatedStepVisits(
            listOf(
                done.steps[0],
                done.steps[1].copy(visitedAtMillis = null)
            )
        )
        assertEquals(TripPlan.STATUS_PLANNED, reverted.status)
        assertFalse(reverted.isCompleted())
    }

    @Test
    fun preservesArchivedStatusWhenUpdatingStepVisits() {
        val archived = plan(ladder(1)).copy(status = TripPlan.STATUS_ARCHIVED)
        val updated = archived.withUpdatedStepVisits(listOf(archived.steps[0].copy(visitedAtMillis = 5_000L)))

        assertEquals(TripPlan.STATUS_ARCHIVED, updated.status)
        assertTrue(updated.isPerformed())
    }

    @Test
    fun resetsProgressWithoutDeletingRoute() {
        val done = plan(ladder(2)).copy(
            status = TripPlan.STATUS_DONE,
            plannedAtMillis = 50_000L,
            steps = ladder(2).map { it.copy(visitedAtMillis = 3_000L) }
        )

        val reset = done.resetProgress()

        assertEquals(TripPlan.STATUS_PLANNED, reset.status)
        assertEquals(2, reset.steps.size)
        assertFalse(reset.isPerformed())
    }

    @Test
    fun filtersAndSortsPerformedTripsByMostRecentVisit() {
        val unvisited = plan(ladder(2)).copy(id = "unvisited", updatedAtMillis = 9_000L)
        val partialWalk = plan(ladder(2), profile = RouteApi.PROFILE_PEDESTRIAN).copy(
            id = "partial_walk",
            updatedAtMillis = 1_000L,
            steps = listOf(
                ladder(2)[0].copy(visitedAtMillis = 5_000L),
                ladder(2)[1]
            )
        )
        val completedCar = plan(ladder(2), profile = RouteApi.PROFILE_CAR).copy(
            id = "completed_car",
            status = TripPlan.STATUS_DONE,
            updatedAtMillis = 2_000L,
            steps = listOf(
                ladder(2)[0].copy(visitedAtMillis = 3_000L),
                ladder(2)[1].copy(visitedAtMillis = 4_000L)
            )
        )

        val all = filterPerformedTrips(listOf(unvisited, completedCar, partialWalk), TripHistoryFilter.ALL)
        assertEquals(listOf("partial_walk", "completed_car"), all.map { it.id })

        val completedOnly = filterPerformedTrips(all, TripHistoryFilter.COMPLETED)
        assertEquals(listOf("completed_car"), completedOnly.map { it.id })

        val partialOnly = filterPerformedTrips(all, TripHistoryFilter.PARTIAL)
        assertEquals(listOf("partial_walk"), partialOnly.map { it.id })

        val walkOnly = filterPerformedTrips(all, TripHistoryFilter.PEDESTRIAN)
        assertEquals(listOf("partial_walk"), walkOnly.map { it.id })
    }
}
