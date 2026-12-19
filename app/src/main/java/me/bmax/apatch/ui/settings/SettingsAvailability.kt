package me.bmax.apatch.ui.settings

import androidx.compose.runtime.Immutable

@Immutable
data class SettingsFeatureAvailability(
    val globalNamespace: Boolean,
    val selinuxBootMode: Boolean,
    val selinuxMode: Boolean,
    val webViewDebugging: Boolean,
    val resetSuPath: Boolean,
    val nightTheme: Boolean,
)

fun resolveSettingsFeatureAvailability(
    kPatchReady: Boolean,
    aPatchReady: Boolean,
    nightFollowSystem: Boolean,
): SettingsFeatureAvailability {
    val fullRootRuntime = kPatchReady && aPatchReady
    return SettingsFeatureAvailability(
        globalNamespace = fullRootRuntime,
        selinuxBootMode = fullRootRuntime,
        selinuxMode = fullRootRuntime,
        webViewDebugging = aPatchReady,
        resetSuPath = kPatchReady,
        nightTheme = !nightFollowSystem,
    )
}
