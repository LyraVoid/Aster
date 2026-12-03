package me.bmax.apatch.ui.theme

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.shader.isRenderEffectSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

// Blur only exists on API 33+ with a working RenderEffect, so every path here can fall back to a
// plain surface by returning null.
@Composable
internal fun rememberMiuixBackdrop(
    enabled: Boolean = true,
    surfaceColor: Color = MiuixTheme.colorScheme.surface,
): LayerBackdrop? {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !isRenderEffectSupported()) {
        return null
    }
    return rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }
}

internal fun Modifier.miuixBackdropLayer(backdrop: LayerBackdrop?): Modifier =
    backdrop?.let { layerBackdrop(it) } ?: this

// A bar that blurs has to stop painting its own fill, or the fill covers the blur.
@Composable
internal fun miuixBarColor(backdrop: LayerBackdrop?): Color =
    if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface

@Composable
internal fun Modifier.miuixBlur(
    backdrop: LayerBackdrop?,
    enabled: Boolean = true,
    blurRadius: Float = 30f,
    shape: Shape = RectangleShape,
    blendColor: Color = MiuixTheme.colorScheme.surface,
    blendAlpha: Float = 0.5f,
): Modifier {
    if (!enabled || backdrop == null) return this
    return this.then(
        Modifier.textureBlur(
            backdrop = backdrop,
            shape = shape,
            blurRadius = blurRadius,
            colors = BlurColors(
                blendColors = listOf(BlendColorEntry(color = blendColor.copy(alpha = blendAlpha))),
            ),
        ),
    )
}
