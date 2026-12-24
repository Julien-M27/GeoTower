package fr.geotower.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveDatabaseWarningTrackerTest {
    @Test
    fun showsOnEveryOpenWhenRepeatEveryIsOne() {
        assertTrue(LiveDatabaseWarningTracker.shouldShowForOpenCount(openCount = 1, repeatEvery = 1))
        assertTrue(LiveDatabaseWarningTracker.shouldShowForOpenCount(openCount = 2, repeatEvery = 1))
        assertTrue(LiveDatabaseWarningTracker.shouldShowForOpenCount(openCount = 15, repeatEvery = 1))
    }

    @Test
    fun showsOnFirstOpenAndEveryNOpensThereafter() {
        assertTrue(LiveDatabaseWarningTracker.shouldShowForOpenCount(openCount = 1, repeatEvery = 10))
        for (count in 2..10) {
            assertFalse(
                "Expected false for openCount=$count",
                LiveDatabaseWarningTracker.shouldShowForOpenCount(openCount = count, repeatEvery = 10)
            )
        }
        assertTrue(LiveDatabaseWarningTracker.shouldShowForOpenCount(openCount = 11, repeatEvery = 10))
        assertFalse(LiveDatabaseWarningTracker.shouldShowForOpenCount(openCount = 12, repeatEvery = 10))
        assertTrue(LiveDatabaseWarningTracker.shouldShowForOpenCount(openCount = 21, repeatEvery = 10))
    }

    @Test
    fun neverShowsWhenRepeatEveryIsZeroOrNegative() {
        assertFalse(LiveDatabaseWarningTracker.shouldShowForOpenCount(openCount = 1, repeatEvery = 0))
        assertFalse(LiveDatabaseWarningTracker.shouldShowForOpenCount(openCount = 1, repeatEvery = -5))
    }
}
