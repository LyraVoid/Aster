package me.bmax.apatch.ui.shell

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.core.content.edit
import me.bmax.apatch.APApplication

private const val PageScaleKey = "page_scale"
private const val LegacyDensityKey = "app_density"
internal val PageScaleRange = 0.8f..1.1f

internal fun pageScaleFromDensity(density: Int, systemDensity: Int): Float =
    if (density <= 0 || systemDensity <= 0) 1f else (density.toFloat() / systemDensity).coerceIn(PageScaleRange)

internal fun migratePageScale(systemDensity: Int) {
    val prefs = APApplication.sharedPreferences
    if (!prefs.contains(PageScaleKey) && prefs.contains(LegacyDensityKey)) {
        setPageScale(pageScaleFromDensity(prefs.getInt(LegacyDensityKey, -1), systemDensity))
    }
}

@Composable
internal fun rememberPageScale(): State<Float> {
    val prefs = APApplication.sharedPreferences
    val state = remember(prefs) {
        mutableFloatStateOf(prefs.getFloat(PageScaleKey, 1f).coerceIn(PageScaleRange))
    }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == PageScaleKey || key == null) {
                state.floatValue = prefs.getFloat(PageScaleKey, 1f).coerceIn(PageScaleRange)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        state.floatValue = prefs.getFloat(PageScaleKey, 1f).coerceIn(PageScaleRange)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

internal fun setPageScale(scale: Float) {
    APApplication.sharedPreferences.edit { putFloat(PageScaleKey, scale.coerceIn(PageScaleRange)) }
}
