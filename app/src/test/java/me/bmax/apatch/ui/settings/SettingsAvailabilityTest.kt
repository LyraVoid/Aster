package me.bmax.apatch.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsAvailabilityTest {

    @Test
    fun noRuntimeHidesAllRootSpecificFeatures() {
        assertEquals(
            SettingsFeatureAvailability(
                globalNamespace = false,
                selinuxBootMode = false,
                selinuxMode = false,
                webViewDebugging = false,
                resetSuPath = false,
                nightTheme = false,
            ),
            resolveSettingsFeatureAvailability(
                kPatchReady = false,
                aPatchReady = false,
                nightFollowSystem = true,
            ),
        )
    }

    @Test
    fun kernelPatchOnlyKeepsResetSuPath() {
        val result = resolveSettingsFeatureAvailability(
            kPatchReady = true,
            aPatchReady = false,
            nightFollowSystem = true,
        )

        assertEquals(false, result.globalNamespace)
        assertEquals(false, result.selinuxBootMode)
        assertEquals(false, result.selinuxMode)
        assertEquals(false, result.webViewDebugging)
        assertEquals(true, result.resetSuPath)
    }

    @Test
    fun androidPatchKeepsWebDebuggingEvenWithoutKernelPatchFlag() {
        val result = resolveSettingsFeatureAvailability(
            kPatchReady = false,
            aPatchReady = true,
            nightFollowSystem = true,
        )

        assertEquals(true, result.webViewDebugging)
        assertEquals(false, result.resetSuPath)
    }

    @Test
    fun fullRuntimeExposesAllCompatibilityFeatures() {
        val result = resolveSettingsFeatureAvailability(
            kPatchReady = true,
            aPatchReady = true,
            nightFollowSystem = true,
        )

        assertEquals(true, result.globalNamespace)
        assertEquals(true, result.selinuxBootMode)
        assertEquals(true, result.selinuxMode)
        assertEquals(true, result.webViewDebugging)
        assertEquals(true, result.resetSuPath)
    }

}
