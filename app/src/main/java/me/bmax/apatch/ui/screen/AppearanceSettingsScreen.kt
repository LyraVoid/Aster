package me.bmax.apatch.ui.screen

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ThemeColorScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.ConfirmResult
import me.bmax.apatch.ui.component.IndicatorSwitchPreference
import me.bmax.apatch.ui.component.SwitchIndicator
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.ui.component.rememberLoadingDialog
import me.bmax.apatch.ui.settings.resolveSettingsFeatureAvailability
import me.bmax.apatch.ui.shell.GlobalLayout
import me.bmax.apatch.ui.shell.HomeLayout
import me.bmax.apatch.ui.shell.LocalAsterCapabilities
import me.bmax.apatch.ui.shell.LocalFloatingNavigationInset
import me.bmax.apatch.ui.shell.rememberGlobalLayout
import me.bmax.apatch.ui.shell.rememberHomeLayout
import me.bmax.apatch.ui.shell.setGlobalLayout
import me.bmax.apatch.ui.shell.setHomeLayout
import me.bmax.apatch.ui.theme.CustomFont
import me.bmax.apatch.ui.theme.SystemDynamicColorKey
import me.bmax.apatch.ui.theme.displayName
import me.bmax.apatch.ui.theme.label
import me.bmax.apatch.ui.theme.miuixBackdropLayer
import me.bmax.apatch.ui.theme.refreshTheme
import me.bmax.apatch.ui.theme.rememberMiuixBackdrop
import me.bmax.apatch.ui.theme.rememberThemeColorSchemeState
import me.bmax.apatch.ui.theme.rememberWallpaperColorThemeState
import me.bmax.apatch.ui.theme.themeColorSourceOf
import me.bmax.apatch.util.LauncherIconUtils
import me.bmax.apatch.util.ui.LocalSnackbarHost
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.HorizontalSplit
import top.yukonga.miuix.kmp.icon.extended.Layers
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.ScreenMirroring
import top.yukonga.miuix.kmp.icon.extended.Theme
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference
import top.yukonga.miuix.kmp.utils.overScrollVertical

/**
 * What the app looks like: which family Home is drawn in, the palette it is painted with, and the
 * night theme both of those are seen through.
 *
 * The colour itself is not chosen here. The row says where the colour comes from and opens the page
 * that holds the colour, so this page stays a list of subjects rather than a page of controls.
 */
@Destination<RootGraph>
@Composable
fun AppearanceSettingsScreen(navigator: DestinationsNavigator) {
    val capabilities = LocalAsterCapabilities.current
    val prefs = APApplication.sharedPreferences
    val context = LocalContext.current
    val globalLayout by rememberGlobalLayout()
    val homeLayout by rememberHomeLayout()
    // Only the source of the colour is shown here; the colour itself, and how it is spread over
    // the scheme, are picked on the page this row opens.
    val wallpaperColorTheme = rememberWallpaperColorThemeState()
    val themeColorScheme = rememberThemeColorSchemeState()
    var nightFollowSystem by rememberSaveable {
        mutableStateOf(prefs.getBoolean("night_mode_follow_sys", true))
    }
    var nightThemeEnabled by rememberSaveable {
        mutableStateOf(prefs.getBoolean("night_mode_enabled", false))
    }
    var switchIndicator by rememberSaveable { mutableStateOf(SwitchIndicator.enabled) }
    var useAltIcon by rememberSaveable {
        mutableStateOf(prefs.getBoolean(LauncherIconUtils.USE_ALT_ICON, false))
    }
    var useAppIconColors by rememberSaveable {
        mutableStateOf(prefs.getBoolean(LauncherIconUtils.FOLLOW_APP_COLORS, false))
    }
    var showFontDialog by rememberSaveable { mutableStateOf(false) }
    val font = CustomFont.state
    val snackBarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberConfirmDialog()
    val fontSavedMessage = stringResource(R.string.settings_font_imported)
    val fontFailedMessage = stringResource(R.string.settings_font_import_failed)
    val fontResetMessage = stringResource(R.string.settings_font_reset_done)
    val fontResetTitle = stringResource(R.string.settings_font_reset)
    val fontResetConfirm = stringResource(R.string.settings_font_reset_confirm)

    // The picked file is read, checked and copied by CustomFont; what is left here is saying how it
    // went, which is the one thing that needs a screen.
    val pickFontLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val imported = loadingDialog.withLoading { CustomFont.importFont(context, uri) }
            snackBarHost.showSnackbar(
                message = if (imported) fontSavedMessage else fontFailedMessage,
                duration = SnackbarDuration.Short,
            )
        }
    }

    val availability = resolveSettingsFeatureAvailability(
        kPatchReady = capabilities.kernelPatchReady,
        aPatchReady = capabilities.androidPatchReady,
        nightFollowSystem = nightFollowSystem,
    )
    // The wallpaper is only a source while the panoramic home is the one in use, so the row says
    // whichever source is really in charge after that is taken into account.
    val colorSource = themeColorSourceOf(
        panoramaHome = globalLayout == GlobalLayout.Panorama,
        wallpaperEnabled = wallpaperColorTheme.enabled,
        systemDynamicEnabled = prefs.getBoolean(SystemDynamicColorKey, true),
        dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    ).label

    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberMiuixBackdrop()

    Scaffold(
        topBar = {
            SettingsTopBar(
                title = R.string.settings_section_appearance,
                scrollBehavior = scrollBehavior,
                backdrop = backdrop,
                navigator = navigator,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .miuixBackdropLayer(backdrop)
                .overScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() +
                    LocalFloatingNavigationInset.current + 32.dp,
            ),
        ) {
            item(key = "theme") {
                SettingsCard {
                    // Where the colour comes from, how it is spread over the scheme and which spec
                    // it is built to are one decision, so they are read on one page. The row says
                    // the two that describe the palette; the spec is left to the page, which is
                    // also where it is said when the one picked has no form of its own.
                    ArrowPreference(
                        title = stringResource(R.string.theme_color_title),
                        summary = stringResource(colorSource) +
                            " · " + themeColorScheme.style.displayName,
                        startAction = {
                            SettingsIcon(MiuixIcons.Layers)
                        },
                        onClick = { navigator.navigate(ThemeColorScreenDestination) },
                    )
                    IndicatorSwitchPreference(
                        checked = nightFollowSystem,
                        onCheckedChange = { enabled ->
                            prefs.edit { putBoolean("night_mode_follow_sys", enabled) }
                            nightFollowSystem = enabled
                            refreshTheme.value = true
                        },
                        title = stringResource(R.string.settings_night_mode_follow_sys),
                        summary = stringResource(R.string.settings_night_mode_follow_sys_summary),
                        startAction = { SettingsIcon(MiuixIcons.Refresh) },
                    )
                    if (availability.nightTheme) {
                        IndicatorSwitchPreference(
                            checked = nightThemeEnabled,
                            onCheckedChange = { enabled ->
                                prefs.edit { putBoolean("night_mode_enabled", enabled) }
                                nightThemeEnabled = enabled
                                refreshTheme.value = true
                            },
                            title = stringResource(R.string.settings_night_theme_enabled),
                            startAction = { SettingsIcon(MiuixIcons.Theme) },
                        )
                    }
                }
            }

            item(key = "home") {
                SettingsCard {
                    WindowDropdownPreference(
                        title = stringResource(R.string.global_layout_title),
                        entry = DropdownEntry(GlobalLayout.entries.map { layout ->
                            DropdownItem(
                                text = stringResource(layout.label),
                                summary = stringResource(layout.summary),
                                selected = globalLayout == layout,
                                onClick = { setGlobalLayout(layout) },
                            )
                        }),
                        startAction = { SettingsIcon(MiuixIcons.ScreenMirroring) },
                    )
                    if (globalLayout == GlobalLayout.Standard) {
                        WindowDropdownPreference(
                            title = stringResource(R.string.home_layout_title),
                            entry = DropdownEntry(HomeLayout.entries.map { layout ->
                                DropdownItem(
                                    text = stringResource(layout.label),
                                    summary = stringResource(layout.summary),
                                    selected = homeLayout == layout,
                                    onClick = { setHomeLayout(layout) },
                                )
                            }),
                            startAction = { SettingsIcon(MiuixIcons.HorizontalSplit) },
                        )
                        val homeTitles = stringArrayResource(R.array.home_titles)
                        val homeTitleTags = stringArrayResource(R.array.home_titles_values)
                        var homeTitle by rememberSaveable {
                            mutableStateOf(prefs.getString(APApplication.HOME_TITLE, "aster"))
                        }
                        WindowDropdownPreference(
                            title = stringResource(R.string.settings_home_title),
                            items = homeTitles.toList(),
                            selectedIndex = homeTitleTags.indexOf(homeTitle).coerceAtLeast(0),
                            startAction = { SettingsIcon(MiuixIcons.Notes) },
                            onSelectedIndexChange = { index ->
                                val tag = homeTitleTags[index]
                                prefs.edit { putString(APApplication.HOME_TITLE, tag) }
                                homeTitle = tag
                            },
                        )

                        // The status line wears the face only in the standard Home, so the switch
                        // is inside this block rather than beside the scene's own switches: while
                        // the panorama Home is the one in use there is nothing here to change.
                        val classicEmoji by me.bmax.apatch.ui.shell.rememberVisualFlag(
                            me.bmax.apatch.ui.shell.HomeClassicEmojiFlag,
                            false,
                        )
                        IndicatorSwitchPreference(
                            checked = classicEmoji,
                            onCheckedChange = {
                                me.bmax.apatch.ui.shell.setVisualFlag(
                                    me.bmax.apatch.ui.shell.HomeClassicEmojiFlag,
                                    it,
                                )
                            },
                            title = stringResource(R.string.home_classic_emoji),
                            summary = stringResource(R.string.home_classic_emoji_summary),
                            startAction = { SettingsIcon(MiuixIcons.Tune) },
                        )
                    }
                }
            }

            // How the app is marked on the desktop is a choice between its own letter and the
            // APatch mark it came from, so it stands on its own rather than inside the card about
            // Home, which is about what the app draws rather than what the system draws for it.
            //
            // Which mark it is and what colour it wears are the two halves of the same question, so
            // they are asked together: the second one decides whether the icon is painted by the
            // platform palette or by whichever colour the app is currently painted with.
            item(key = "launcher_icon") {
                SettingsCard {
                    IndicatorSwitchPreference(
                        checked = useAltIcon,
                        onCheckedChange = { enabled ->
                            prefs.edit { putBoolean(LauncherIconUtils.USE_ALT_ICON, enabled) }
                            LauncherIconUtils.updateLauncherState(context)
                            useAltIcon = enabled
                        },
                        title = stringResource(R.string.settings_launcher_icon),
                        summary = stringResource(R.string.settings_launcher_icon_summary),
                        startAction = { SettingsIcon(MiuixIcons.GridView) },
                    )

                    IndicatorSwitchPreference(
                        checked = useAppIconColors,
                        onCheckedChange = { enabled ->
                            prefs.edit {
                                putBoolean(LauncherIconUtils.FOLLOW_APP_COLORS, enabled)
                            }
                            LauncherIconUtils.updateLauncherState(context)
                            useAppIconColors = enabled
                        },
                        title = stringResource(R.string.settings_launcher_icon_app_colors),
                        summary = stringResource(
                            R.string.settings_launcher_icon_app_colors_summary,
                        ),
                        startAction = { SettingsIcon(MiuixIcons.Theme) },
                    )
                }
            }

            // How large the app draws itself is the app's own business, so the two rows that decide
            // it stand together: leaving the size to the device, and the slider that says what the
            // app was given instead. Neither touches the system, and both cost the Activity in use
            // one rebuild, which is the only way a Context can be exchanged under a window.
            item(key = "display") {
                SettingsCard {
                    ArrowPreference(
                        title = stringResource(R.string.settings_font),
                        summary = font.title ?: stringResource(R.string.system_default),
                        startAction = { SettingsIcon(MiuixIcons.Notes) },
                        onClick = { showFontDialog = true },
                    )
                    IndicatorSwitchPreference(
                        checked = switchIndicator,
                        onCheckedChange = { enabled ->
                            SwitchIndicator.update(enabled)
                            switchIndicator = enabled
                        },
                        title = stringResource(R.string.settings_switch_indicator),
                        summary = stringResource(R.string.settings_switch_indicator_summary),
                        startAction = {
                            SettingsIcon(MiuixIcons.Ok)
                        },
                    )
                    PageScalePreference()
                }
            }
        }

        FontDialog(
            show = showFontDialog,
            onDismiss = { showFontDialog = false },
            onPickFont = {
                // Fonts are asked for as any file: plenty of pickers do not know a font when they
                // see one, and the file is checked here anyway.
                pickFontLauncher.launch("*/*")
            },
            onResetFont = {
                scope.launch {
                    val answer = confirmDialog.awaitConfirm(
                        title = fontResetTitle,
                        content = fontResetConfirm,
                    )
                    if (answer != ConfirmResult.Confirmed) return@launch
                    CustomFont.clear(context)
                    snackBarHost.showSnackbar(message = fontResetMessage, duration = SnackbarDuration.Short)
                }
            },
        )
    }
}
