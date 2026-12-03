package me.bmax.apatch.ui.screen

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.Natives
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.ui.component.IndicatorSwitchPreference
import me.bmax.apatch.ui.component.MarkdownContent
import me.bmax.apatch.ui.home.HomeUpdateState
import me.bmax.apatch.ui.theme.CustomFont
import me.bmax.apatch.ui.theme.miuixBarColor
import me.bmax.apatch.ui.theme.miuixBlur
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.FileDownloads
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.icon.extended.Translate
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale

@Composable
internal fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SmallTitle(text = title)
        SettingsCard(content = content)
    }
}

/**
 * A card of preference rows with no name above it. A page that is cut by subject is already named
 * by its own bar, so naming the card again would only say what the bar just said.
 */
@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
    ) {
        content()
    }
}

/**
 * The bar every settings page wears: the subject it holds, the way back to the page that lists the
 * subjects, and the scroll that bar answers to.
 *
 * The name of the subject is written large and belongs to the page rather than to the bar: it
 * leaves with the content when the page is scrolled, and the bar keeps only the small name once the
 * large one is gone. Passing no navigator leaves the bar without a way back, which is what the page
 * that lists the subjects wants.
 */
@Composable
internal fun SettingsTopBar(
    @StringRes title: Int,
    scrollBehavior: ScrollBehavior,
    navigator: DestinationsNavigator? = null,
    backdrop: LayerBackdrop? = null,
) {
    TopAppBar(
        modifier = Modifier.miuixBlur(backdrop, blurRadius = 25f, blendAlpha = 0.8f),
        color = miuixBarColor(backdrop),
        title = stringResource(title),
        scrollBehavior = scrollBehavior,
        navigationIcon = {
            if (navigator != null) {
                IconButton(onClick = { navigator.popBackStack() }) {
                    Icon(
                        imageVector = MiuixIcons.Back,
                        contentDescription = stringResource(R.string.back),
                    )
                }
            }
        },
    )
}

@Composable
internal fun SettingsIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.padding(end = 6.dp),
        tint = MiuixTheme.colorScheme.onBackground,
    )
}

/**
 * The manager version, worn as a pill on the end of the row that leads to the page about it. It
 * says the same thing the page does before it is opened, so the row does not have to spell the
 * version out in its summary.
 */
@Composable
internal fun VersionBadge(version: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MiuixTheme.colorScheme.primary.copy(alpha = VersionBadgeAlpha))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(
            text = version,
            style = MiuixTheme.textStyles.footnote1,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.primary,
        )
    }
}

private const val VersionBadgeAlpha = 0.12f

internal data class APColor(
    val name: String,
    @param:StringRes val nameId: Int,
)

internal fun colorsList(): List<APColor> = listOf(
    APColor("amber", R.string.amber_theme),
    APColor("blue_grey", R.string.blue_grey_theme),
    APColor("blue", R.string.blue_theme),
    APColor("brown", R.string.brown_theme),
    APColor("cyan", R.string.cyan_theme),
    APColor("deep_orange", R.string.deep_orange_theme),
    APColor("deep_purple", R.string.deep_purple_theme),
    APColor("green", R.string.green_theme),
    APColor("indigo", R.string.indigo_theme),
    APColor("light_blue", R.string.light_blue_theme),
    APColor("light_green", R.string.light_green_theme),
    APColor("lime", R.string.lime_theme),
    APColor("orange", R.string.orange_theme),
    APColor("pink", R.string.pink_theme),
    APColor("purple", R.string.purple_theme),
    APColor("red", R.string.red_theme),
    APColor("sakura", R.string.sakura_theme),
    APColor("teal", R.string.teal_theme),
    APColor("yellow", R.string.yellow_theme),
)

@Composable
internal fun colorNameToString(colorName: String): Int =
    colorsList().firstOrNull { it.name == colorName }?.nameId ?: R.string.blue_theme

@Composable
internal fun AppLanguagePreference() {
    val languages = stringArrayResource(R.array.languages)
    val tags = stringArrayResource(R.array.languages_values)
    val currentLocales = AppCompatDelegate.getApplicationLocales()
    val currentTag = currentLocales[0]?.toLanguageTag()
    val selectedIndex = if (currentTag == null) 0 else tags.indexOfFirst {
        Locale.forLanguageTag(it).toLanguageTag().equals(currentTag, ignoreCase = true)
    }

    WindowDropdownPreference(
        title = stringResource(R.string.settings_app_language),
        items = languages.toList(),
        selectedIndex = selectedIndex,
        summary = currentTag?.takeIf { selectedIndex == -1 },
        startAction = { SettingsIcon(MiuixIcons.Translate) },
        onSelectedIndexChange = { index ->
            val locales = if (index == 0) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(tags[index])
            }
            if (locales != currentLocales) AppCompatDelegate.setApplicationLocales(locales)
        },
    )
}

/**
 * The lines the panorama Home says under the greeting, one per line.
 *
 * An empty field is an answer rather than a mistake: it puts the scene back on the set the app
 * ships with. That is why there is no separate reset to find — clearing what is written is the way
 * back. Several lines take turns by the day, the same way the built-in set does.
 */
@Composable
internal fun HomeSceneQuoteDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit = {},
) {
    val controlParam = rememberTextFieldState()

    LaunchedEffect(show) {
        if (show) {
            val stored = APApplication.sharedPreferences
                .getString(APApplication.HOME_SCENE_QUOTE, null)
                .orEmpty()
            controlParam.edit { replace(0, length, stored) }
        }
    }

    OverlayDialog(
        show = show,
        title = stringResource(R.string.home_scene_quote_title),
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextField(
                state = controlParam,
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.home_scene_quote_hint),
                lineLimits = TextFieldLineLimits.MultiLine(
                    minHeightInLines = 3,
                    maxHeightInLines = 6,
                ),
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        val lines = controlParam.text.toString()
                        onDismiss()
                        onApply(lines)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

/**
 * What the app has to say about a version check, as one dialog.
 *
 * There used to be two of these — the card on Home and the check in Settings each built their own —
 * and they drifted far enough apart that a fix to one left the other showing raw release notes. The
 * states they are opened in differ only in what the title says and whether there is anything to
 * install, so they are one dialog.
 */
@Composable
internal fun UpdateDialog(
    show: Boolean,
    update: HomeUpdateState,
    onDismiss: () -> Unit,
    onOpen: (HomeUpdateState.Available) -> Unit = {},
) {
    val available = update as? HomeUpdateState.Available

    OverlayDialog(
        show = show,
        title = when (update) {
            HomeUpdateState.UpToDate -> stringResource(R.string.home_update_current)
            HomeUpdateState.Failed -> stringResource(R.string.home_update_failed)
            is HomeUpdateState.Available ->
                stringResource(R.string.home_update_available_title, update.versionCode)
            // Disabled, Idle and Checking: nothing has come back yet, which is what the dialog says
            // while a check is in flight.
            else -> stringResource(R.string.home_update_checking)
        },
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            if (available != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    // The notes are written in Markdown, the way the release page shows them.
                    // Handed to a plain Text they arrived as a wall of asterisks with the headings
                    // and the lists flattened into it; drawn as Markdown they keep their shape.
                    // The summary stands in only for a release published without notes at all.
                    if (available.changelog.isBlank()) {
                        Text(
                            text = stringResource(R.string.home_update_available_summary),
                            style = MiuixTheme.textStyles.body2,
                        )
                    } else {
                        MarkdownContent(content = available.changelog)
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                if (available != null) {
                    Button(
                        onClick = { onOpen(available) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.apm_update))
                    }
                }
            }
        }
    }
}

internal fun suPathChecked(path: String): Boolean =
    path.startsWith("/") && path.trim().length > 1
/**
 * The font the app is drawn in: whether it is the reader's own, which file it came from, and the two
 * ways to change either.
 *
 * The file picker and the confirmation for putting the font back belong to the appearance page,
 * which is where the picker, the confirmation and the snackbar that reports them already are.
 */
@Composable
internal fun FontDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onPickFont: () -> Unit,
    onResetFont: () -> Unit,
) {
    val context = LocalContext.current
    val font = CustomFont.state

    WindowDialog(
        show = show,
        title = stringResource(R.string.settings_font),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // A font cannot be turned on before there is one, so the switch says that by being
            // unusable until a file has been picked, rather than failing when it is tapped.
            IndicatorSwitchPreference(
                checked = font.enabled,
                onCheckedChange = { CustomFont.setEnabled(context, it) },
                title = stringResource(R.string.settings_font_custom),
                summary = font.title ?: stringResource(R.string.settings_font_custom_summary),
                enabled = font.picked,
            )
            TextButton(
                text = stringResource(R.string.settings_font_pick),
                onClick = onPickFont,
                modifier = Modifier.fillMaxWidth(),
            )
            if (font.picked) {
                TextButton(
                    text = stringResource(R.string.settings_font_reset),
                    onClick = onResetFont,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun ResetSUPathDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit,
) {
    val controlParam = rememberTextFieldState()

    LaunchedEffect(show) {
        if (show) {
            val path = withContext(Dispatchers.IO) {
                Natives.suPath()
            }
            controlParam.edit {
                replace(0, length, path)
            }
        }
    }

    WindowDialog(
        show = show,
        title = stringResource(R.string.setting_reset_su_path),
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextField(
                state = controlParam,
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.setting_reset_su_new_path),
                lineLimits = TextFieldLineLimits.SingleLine,
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        val path = controlParam.text.toString()
                        onDismiss()
                        onApply(path)
                    },
                    enabled = suPathChecked(controlParam.text.toString()),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

@Composable
internal fun SelinuxModeDialog(
    show: Boolean,
    currentMode: String,
    onDismiss: () -> Unit,
    onApply: (enforcing: Boolean) -> Unit,
) {
    var selectedMode by remember(show, currentMode) { mutableStateOf(currentMode) }
    var showConfirmation by remember(show) { mutableStateOf(false) }

    WindowDialog(
        show = show && !showConfirmation,
        title = stringResource(R.string.settings_selinux_mode),
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            RadioButtonPreference(
                title = stringResource(R.string.settings_selinux_mode_enforcing),
                summary = stringResource(R.string.settings_selinux_mode_enforcing_summary),
                selected = selectedMode == "Enforcing",
                onClick = { selectedMode = "Enforcing" },
            )
            RadioButtonPreference(
                title = stringResource(R.string.settings_selinux_mode_permissive),
                summary = stringResource(R.string.settings_selinux_mode_permissive_summary),
                selected = selectedMode == "Permissive",
                onClick = { selectedMode = "Permissive" },
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { showConfirmation = true },
                    enabled = selectedMode != currentMode && selectedMode != "Unknown",
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }

    WindowDialog(
        show = show && showConfirmation,
        title = stringResource(R.string.settings_selinux_mode),
        onDismissRequest = { showConfirmation = false },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(
                    if (selectedMode == "Permissive") {
                        R.string.msg_selinux_permissive_warning
                    } else {
                        R.string.msg_selinux_enforcing_confirm
                    },
                ),
                style = MiuixTheme.textStyles.body2,
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = { showConfirmation = false },
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        onDismiss()
                        onApply(selectedMode == "Enforcing")
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

@Composable
internal fun SelinuxHideWarningDialog(
    show: Boolean,
    kernelVersion: Int?,
    isGki: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    WindowDialog(
        show = show,
        title = stringResource(R.string.settings_selinux_hide_warning_title),
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if ((kernelVersion ?: 0) < 510) {
                Text(
                    text = stringResource(R.string.settings_selinux_hide_warning_below_5_10),
                    style = MiuixTheme.textStyles.body2,
                )
                Spacer(Modifier.height(10.dp))
            }
            if (!isGki) {
                Text(
                    text = stringResource(R.string.settings_selinux_hide_warning_non_gki),
                    style = MiuixTheme.textStyles.body2,
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

@Composable
internal fun SettingsLogSheet(
    show: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    OverlayBottomSheet(
        show = show,
        title = stringResource(R.string.send_log),
        onDismissRequest = onDismiss,
    ) {
        ArrowPreference(
            title = stringResource(R.string.save_log),
            startAction = {
                SettingsIcon(MiuixIcons.FileDownloads)
            },
            onClick = onSave,
        )
        ArrowPreference(
            title = stringResource(R.string.send_log),
            startAction = {
                SettingsIcon(MiuixIcons.Share)
            },
            onClick = onShare,
        )
    }
}
