package fr.geotower.ui.screens.onboarding

import android.os.Build
import fr.geotower.data.api.ApiServerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun progressIndicatorIsHiddenOnWelcomeStep() {
        assertNull(onboardingProgressIndicatorState(totalSteps = 5, currentStep = 0))
        assertNull(onboardingProgressIndicatorState(totalSteps = 13, currentStep = 0))
    }

    @Test
    fun progressIndicatorStartsFromSecondPageAndTracksRemainingSteps() {
        assertEquals(
            OnboardingProgressIndicatorState(totalSteps = 4, currentStep = 0),
            onboardingProgressIndicatorState(totalSteps = 5, currentStep = 1),
        )
        assertEquals(
            OnboardingProgressIndicatorState(totalSteps = 4, currentStep = 3),
            onboardingProgressIndicatorState(totalSteps = 5, currentStep = 4),
        )
        assertEquals(
            OnboardingProgressIndicatorState(totalSteps = 12, currentStep = 0),
            onboardingProgressIndicatorState(totalSteps = 13, currentStep = 1),
        )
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

    @Test
    fun offersTemporaryAutoModeImmediatelyWhenForcedServerIsSelectedOnline() {
        assertTrue(
            shouldOfferTemporaryAutoApiMode(
                isOnline = true,
                apiServerMode = ApiServerMode.FORCE_MIRROR,
                hasTemporaryAutoOverride = false,
            )
        )
        assertTrue(
            shouldOfferTemporaryAutoApiMode(
                isOnline = true,
                apiServerMode = ApiServerMode.FORCE_PRIMARY,
                hasTemporaryAutoOverride = false,
            )
        )
    }

    @Test
    fun hidesTemporaryAutoOfferWhenAutoOfflineOrAlreadyActive() {
        assertFalse(
            shouldOfferTemporaryAutoApiMode(
                isOnline = true,
                apiServerMode = ApiServerMode.AUTO,
                hasTemporaryAutoOverride = false,
            )
        )
        assertFalse(
            shouldOfferTemporaryAutoApiMode(
                isOnline = false,
                apiServerMode = ApiServerMode.FORCE_PRIMARY,
                hasTemporaryAutoOverride = false,
            )
        )
        assertFalse(
            shouldOfferTemporaryAutoApiMode(
                isOnline = true,
                apiServerMode = ApiServerMode.FORCE_MIRROR,
                hasTemporaryAutoOverride = true,
            )
        )
    }
}
