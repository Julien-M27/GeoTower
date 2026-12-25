package fr.geotower.ui.screens.onboarding

import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FirstStartScreenTest {

    @Test
    fun backFromAnIntermediateStepTargetsThePreviousStep() {
        assertEquals(2, previousOnboardingStep(3))
    }

    @Test
    fun backFromTheFirstStepHasNoPreviousStep() {
        assertNull(previousOnboardingStep(0))
    }

    @Test
    fun quickSetupIncludesWelcomePermissionsAndDatabaseOnAndroid12AndAbove() {
        val steps = buildOnboardingSteps(
            quickSetup = true,
            simpleModeEnabled = true,
            localModeEnabled = true,
            sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
        )

        assertEquals(
            listOf(
                OnboardingStep.Welcome,
                OnboardingStep.Location,
                OnboardingStep.Notifications,
                OnboardingStep.NearbyDevices,
                OnboardingStep.Database,
            ),
            steps,
        )
    }

    @Test
    fun quickSetupOmitsNearbyDevicesBeforeAndroid12() {
        val steps = buildOnboardingSteps(
            quickSetup = true,
            simpleModeEnabled = true,
            localModeEnabled = true,
            sdkInt = Build.VERSION_CODES.R,
        )

        assertEquals(
            listOf(
                OnboardingStep.Welcome,
                OnboardingStep.Location,
                OnboardingStep.Notifications,
                OnboardingStep.Database,
            ),
            steps,
        )
    }

    @Test
    fun fullSetupIncludesAllEnabledSteps() {
        val steps = buildOnboardingSteps(
            quickSetup = false,
            simpleModeEnabled = true,
            localModeEnabled = true,
            sdkInt = Build.VERSION_CODES.S,
        )

        assertEquals(
            listOf(
                OnboardingStep.Welcome,
                OnboardingStep.ImportProfile,
                OnboardingStep.DisplayMode,
                OnboardingStep.NavigationMode,
                OnboardingStep.Location,
                OnboardingStep.Notifications,
                OnboardingStep.NearbyDevices,
                OnboardingStep.LiveTracking,
                OnboardingStep.Appearance,
                OnboardingStep.Mapping,
                OnboardingStep.LocalMode,
                OnboardingStep.Database,
                OnboardingStep.Preferences,
            ),
            steps,
        )
    }
}
