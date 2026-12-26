package fr.geotower.ui.screens.diagnostic

import org.junit.Assert.assertEquals
import org.junit.Test

class DiagnosticPermissionsSeverityTest {

    @Test
    fun locationGrantedWithLiveNotificationsIsOkEvenWithoutBackgroundPermission() {
        val severity = resolvePermissionsDiagnosticSeverity(
            hasLocation = true,
            liveNotificationsEnabled = true
        )
        assertEquals(DiagnosticSeverity.Ok, severity)
    }

    @Test
    fun locationGrantedWithoutLiveNotificationsIsOk() {
        val severity = resolvePermissionsDiagnosticSeverity(
            hasLocation = true,
            liveNotificationsEnabled = false
        )
        assertEquals(DiagnosticSeverity.Ok, severity)
    }

    @Test
    fun missingLocationWithLiveNotificationsIsError() {
        val severity = resolvePermissionsDiagnosticSeverity(
            hasLocation = false,
            liveNotificationsEnabled = true
        )
        assertEquals(DiagnosticSeverity.Error, severity)
    }

    @Test
    fun missingLocationWithoutLiveNotificationsIsWarning() {
        val severity = resolvePermissionsDiagnosticSeverity(
            hasLocation = false,
            liveNotificationsEnabled = false
        )
        assertEquals(DiagnosticSeverity.Warning, severity)
    }
}
