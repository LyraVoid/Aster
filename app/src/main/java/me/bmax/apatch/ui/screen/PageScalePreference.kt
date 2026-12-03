package me.bmax.apatch.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import me.bmax.apatch.R
import me.bmax.apatch.ui.shell.PageScaleRange
import me.bmax.apatch.ui.shell.rememberPageScale
import me.bmax.apatch.ui.shell.setPageScale
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ZoomOut
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
import kotlin.math.roundToInt

@Composable
internal fun PageScalePreference() {
    val scale by rememberPageScale()
    var draft by remember(scale) { mutableFloatStateOf(scale) }
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(R.string.settings_page_scale)

    SliderPreference(
        title = title,
        summary = stringResource(R.string.settings_page_scale_summary),
        startAction = { SettingsIcon(MiuixIcons.ZoomOut) },
        value = draft,
        valueText = stringResource(R.string.settings_page_scale_percent, (draft * 100).roundToInt()),
        valueRange = PageScaleRange,
        keyPoints = listOf(0.8f, 0.9f, 1f, 1.1f),
        onValueChange = { draft = it },
        onValueChangeFinished = { setPageScale((draft * 100).roundToInt() / 100f) },
        onClick = { showDialog = true },
    )

    if (showDialog) {
        val min = (PageScaleRange.start * 100).roundToInt()
        val max = (PageScaleRange.endInclusive * 100).roundToInt()
        var text by rememberSaveable { mutableStateOf((scale * 100).roundToInt().toString()) }
        val percent = text.toIntOrNull()

        WindowDialog(
            show = true,
            title = title,
            summary = stringResource(R.string.settings_page_scale_range, min, max),
            onDismissRequest = { showDialog = false },
        ) {
            Column(Modifier.fillMaxWidth()) {
                TextField(
                    modifier = Modifier.padding(bottom = 16.dp),
                    value = text,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    trailingIcon = {
                        Text(
                            text = "%",
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        )
                    },
                    onValueChange = { input ->
                        if (input.length <= 3 && input.all { it.isDigit() }) text = input
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    TextButton(
                        text = stringResource(android.R.string.cancel),
                        onClick = { showDialog = false },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = stringResource(android.R.string.ok),
                        onClick = {
                            if (percent != null) setPageScale(percent.coerceIn(min, max) / 100f)
                            showDialog = false
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
}
