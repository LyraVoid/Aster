package me.bmax.apatch.ui.screen

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.APModuleScreenDestination
import com.ramcosta.composedestinations.generated.destinations.AboutScreenDestination
import com.ramcosta.composedestinations.generated.destinations.InstallModeSelectScreenDestination
import com.ramcosta.composedestinations.generated.destinations.KPModuleScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PatchesDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.root.RootAccessProbeState
import me.bmax.apatch.root.RootDetailState
import me.bmax.apatch.root.RootLayerState
import me.bmax.apatch.root.RootMode
import me.bmax.apatch.root.isUsable
import me.bmax.apatch.ui.component.WarningCard
import me.bmax.apatch.ui.component.WarningCardTone
import me.bmax.apatch.ui.component.IndicatorSwitch
import me.bmax.apatch.ui.home.HomeConclusion
import me.bmax.apatch.ui.home.homeSceneLayout
import me.bmax.apatch.ui.home.HomeSceneQuote
import me.bmax.apatch.ui.home.HomeDeviceDensity
import me.bmax.apatch.ui.home.HomeDeviceEnvironment
import me.bmax.apatch.ui.home.HomeEvent
import me.bmax.apatch.ui.home.HomePrimaryAction
import me.bmax.apatch.ui.home.HomeSelinuxStatus
import me.bmax.apatch.ui.home.HomeUiState
import me.bmax.apatch.ui.home.HomeUpdateLayer
import me.bmax.apatch.ui.home.HomeUpdateState
import me.bmax.apatch.ui.home.HomeViewModel
import me.bmax.apatch.ui.home.HomeWallpaperCrop
import me.bmax.apatch.ui.home.HomeWallpaperEvent
import me.bmax.apatch.ui.home.HomeWallpaperImage
import me.bmax.apatch.ui.home.HomeWallpaperMaxZoom
import me.bmax.apatch.ui.home.HomeWallpaperMinZoom
import me.bmax.apatch.ui.home.HomeWallpaperPhase
import me.bmax.apatch.ui.home.HomeWallpaperSlot
import me.bmax.apatch.ui.home.HomeWallpaperSlotImage
import me.bmax.apatch.ui.home.HomeWallpaperState
import me.bmax.apatch.ui.shell.LocalAsterCapabilities
import me.bmax.apatch.ui.shell.LocalMainPagerState
import me.bmax.apatch.ui.shell.PrimaryDestination
import me.bmax.apatch.ui.shell.LocalPrimaryDestinations
import me.bmax.apatch.ui.home.HomeWallpaperViewModel
import me.bmax.apatch.ui.home.LocalHomeWallpaperViewModel
import me.bmax.apatch.ui.home.androidVersion
import me.bmax.apatch.ui.home.canUninstallAnything
import me.bmax.apatch.ui.home.canRemoveAndroidPatch
import me.bmax.apatch.ui.home.canUninstallKernelPatch
import me.bmax.apatch.ui.home.displayName
import me.bmax.apatch.ui.home.needsRootAccess
import me.bmax.apatch.ui.home.resolveUpdateLayer
import me.bmax.apatch.ui.home.resolveUpdateVersions
import me.bmax.apatch.ui.shell.GlobalLayout
import me.bmax.apatch.ui.shell.GlobalLayoutDialog
import me.bmax.apatch.ui.shell.HomeLayoutDialog
import me.bmax.apatch.ui.shell.HomeLayout
import me.bmax.apatch.ui.shell.LocalHomeSceneHostState
import me.bmax.apatch.ui.shell.rememberGlobalLayout
import me.bmax.apatch.ui.shell.rememberHomeLayout
import me.bmax.apatch.ui.theme.LocalThemeModeState
import me.bmax.apatch.ui.theme.WallpaperColorTheme
import me.bmax.apatch.ui.theme.miuixBackdropLayer
import me.bmax.apatch.ui.theme.miuixBarColor
import me.bmax.apatch.ui.theme.miuixBlur
import me.bmax.apatch.ui.theme.rememberMiuixBackdrop
import me.bmax.apatch.ui.theme.rememberWallpaperColorThemeState
import me.bmax.apatch.ui.viewmodel.PatchesViewModel
import me.bmax.apatch.util.Version
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.ExpandLess
import top.yukonga.miuix.kmp.icon.extended.ExpandMore
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.Help
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Import
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Layers
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.icon.extended.Remove
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Reset
import top.yukonga.miuix.kmp.icon.extended.Unlock
import top.yukonga.miuix.kmp.icon.extended.Update
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import top.yukonga.miuix.kmp.window.WindowDialog
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

@Destination<RootGraph>
@Composable
fun HomeScreen(navigator: DestinationsNavigator) {
    val viewModel: HomeViewModel = viewModel()
    // The shell paints the scene backdrop from the same instance, so it is hoisted to the activity
    // store and provided through a composition local.
    val wallpaperViewModel: HomeWallpaperViewModel =
        LocalHomeWallpaperViewModel.current ?: viewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val wallpaperState by wallpaperViewModel.uiState.collectAsStateWithLifecycle()
    val globalLayout by rememberGlobalLayout()
    val homeLayout by rememberHomeLayout()
    val sceneMode = globalLayout == GlobalLayout.Panorama
    val mainPagerState = LocalMainPagerState.current
    val capabilities = LocalAsterCapabilities.current
    val visibleDestinations = LocalPrimaryDestinations.current.value
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val sceneHostState = LocalHomeSceneHostState.current

    var showMore by rememberSaveable { mutableStateOf(false) }
    var showReboot by rememberSaveable { mutableStateOf(false) }
    var showWallpaperSheet by rememberSaveable { mutableStateOf(false) }
    var showAdvancedDetails by rememberSaveable { mutableStateOf(false) }
    var showUninstallDialog by rememberSaveable { mutableStateOf(false) }
    var showUpdateDialog by rememberSaveable { mutableStateOf(false) }
    var showKpRebootConfirm by rememberSaveable { mutableStateOf(false) }
    var pendingDangerousReboot by rememberSaveable { mutableStateOf<String?>(null) }

    val jailbreakFailedMessage = stringResource(R.string.settings_jailbreak_failed)
    val jailbreakTriggeredMessage = stringResource(R.string.jailbreak_triggered)
    val wallpaperImportFailedMessage = stringResource(R.string.home_wallpaper_import_failed)
    val wallpaperChangeFailedMessage = stringResource(R.string.home_wallpaper_change_failed)
    // The picker is shared by both themes, so it is told which wallpaper it is picking for before
    // it opens.
    var wallpaperPickerSlot by remember { mutableStateOf(HomeWallpaperSlot.LIGHT) }
    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            wallpaperViewModel.importImage(uri, wallpaperPickerSlot)
        }
    }
    val launchWallpaperPicker: (HomeWallpaperSlot) -> Unit = { slot ->
        wallpaperPickerSlot = slot
        wallpaperPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    // The module counts come from the patches that are running, so they move while the user is on
    // another page. Home is recomposed on the way back, which is the moment to read them again.
    LaunchedEffect(viewModel) {
        viewModel.refreshCounts()
        viewModel.refreshEnvironment()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.JailbreakResult -> Toast.makeText(
                    context,
                    if (event.success) jailbreakTriggeredMessage else jailbreakFailedMessage,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    LaunchedEffect(wallpaperViewModel) {
        wallpaperViewModel.events.collect { event ->
            val message = when (event) {
                HomeWallpaperEvent.ImportFailed -> wallpaperImportFailedMessage
                HomeWallpaperEvent.ChangeFailed -> wallpaperChangeFailedMessage
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // Panorama mode owns the scene, so an image picked earlier while the mode was off must not
    // stay in the store's disabled state.
    LaunchedEffect(sceneMode, wallpaperState.phase) {
        if (sceneMode &&
            wallpaperState.hasImage &&
            wallpaperState.phase == HomeWallpaperPhase.DISABLED
        ) {
            wallpaperViewModel.setEnabled(true)
        }
    }

    DisposableEffect(sceneHostState) {
        sceneHostState?.openAppearance = { showWallpaperSheet = true }
        onDispose { sceneHostState?.openAppearance = null }
    }

    val onInstallClick = dropUnlessResumed {
        navigator.navigate(InstallModeSelectScreenDestination)
    }
    val onApmClick = dropUnlessResumed {
        if (mainPagerState != null && PrimaryDestination.AModule in visibleDestinations) {
            mainPagerState.animateToDestination(PrimaryDestination.AModule, visibleDestinations)
        } else {
            navigator.navigate(APModuleScreenDestination)
        }
    }
    val onKpmClick = dropUnlessResumed {
        if (mainPagerState != null && PrimaryDestination.KModule in visibleDestinations) {
            mainPagerState.animateToDestination(PrimaryDestination.KModule, visibleDestinations)
        } else {
            navigator.navigate(KPModuleScreenDestination)
        }
    }
    val onUninstallClick = {
        showMore = false
        showReboot = false
        showUninstallDialog = true
    }
    // The three-dot menu only offers uninstall when there is a layer to remove and a root session to
    // remove it with; otherwise the entry opened a dialog whose every action was disabled.
    val canUninstall = state.canUninstallAnything()

    val onMainCardClick = dropUnlessResumed {
        when (state.conclusion) {
            HomeConclusion.NOT_INSTALLED,
            HomeConclusion.NEED_UPDATE -> navigator.navigate(InstallModeSelectScreenDestination)

            HomeConclusion.NEED_REBOOT -> showKpRebootConfirm = true
            HomeConclusion.CHECK_FAILED -> viewModel.refreshCapabilities()
            else -> showUninstallDialog = true
        }
    }

    Scaffold(containerColor = Color.Transparent) {
    Box(Modifier.fillMaxSize()) {
        if (sceneMode) {
            HomeScenePanel(
                state = state,
                wallpaperState = wallpaperState,
                showMore = showMore,
                onShowMoreChange = { showMore = it },
                showReboot = showReboot,
                onShowRebootChange = { showReboot = it },
                onInstallClick = {
                    showMore = false
                    onInstallClick()
                },
                onFeedback = {
                    showMore = false
                    uriHandler.openUri("https://github.com/lyravoid/Aster/issues/new/choose")
                },
                onAbout = {
                    showMore = false
                    navigator.navigate(AboutScreenDestination)
                },
                onReboot = { reason ->
                    showReboot = false
                    viewModel.reboot(reason)
                },
                onDangerousReboot = { reason ->
                    showReboot = false
                    pendingDangerousReboot = reason
                },
                onApmClick = onApmClick,
                onKpmClick = onKpmClick,
                onRefresh = {
                    viewModel.refreshCapabilities()
                    Toast.makeText(context, R.string.home_refresh_requested, Toast.LENGTH_SHORT).show()
                },
                onUninstallClick = onUninstallClick,
                canUninstall = canUninstall,
                onInstallApatch = viewModel::installApatch,
                onDismissBackupWarning = viewModel::dismissBackupWarning,
                onUpdateClick = { showUpdateDialog = true },
                onLearnMore = { uriHandler.openUri("https://aster.mysqil.com") },
                onAppearance = { showWallpaperSheet = true },
            )
        } else {
            val scrollBehavior = MiuixScrollBehavior()
            val backdrop = rememberMiuixBackdrop()

            Scaffold(
                topBar = {
                    HomeTopBar(
                        backdrop = backdrop,
                        scrollBehavior = scrollBehavior,
                        canReboot = state.capability.rootAccess == RootAccessProbeState.AVAILABLE,
                        canUninstall = canUninstall,
                        showMore = showMore,
                        showReboot = showReboot,
                        onShowMoreChange = { showMore = it },
                        onShowRebootChange = { showReboot = it },
                        onUninstallClick = onUninstallClick,
                        onAppearance = { showWallpaperSheet = true },
                        onInstallClick = {
                            showMore = false
                            onInstallClick()
                        },
                        onFeedback = {
                            showMore = false
                            uriHandler.openUri("https://github.com/lyravoid/Aster/issues/new/choose")
                        },
                        onAbout = {
                            showMore = false
                            navigator.navigate(AboutScreenDestination)
                        },
                        onReboot = { reason ->
                            showReboot = false
                            viewModel.reboot(reason)
                        },
                        onDangerousReboot = { reason ->
                            showReboot = false
                            pendingDangerousReboot = reason
                        },
                    )
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .miuixBackdropLayer(backdrop)
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .verticalScroll(rememberScrollState())
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .padding(bottom = me.bmax.apatch.ui.shell.LocalFloatingNavigationInset.current),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.showBackupWarning) {
                        WarningCard(
                            message = stringResource(R.string.patch_warnning),
                            tone = WarningCardTone.Warning,
                            onClose = viewModel::dismissBackupWarning,
                        )
                    }

                    KStatusCard(
                        layout = homeLayout,
                        state = state,
                        onMainCardClick = onMainCardClick,
                        onApmClick = onApmClick,
                        onKpmClick = onKpmClick,
                    )

                    if (state.conclusion != HomeConclusion.NOT_INSTALLED &&
                        state.conclusion != HomeConclusion.CHECKING &&
                        state.capability.androidPatch != RootLayerState.AVAILABLE
                    ) {
                        AStatusCard(
                            state = state,
                            onInstall = viewModel::installApatch,
                            onUninstall = viewModel::uninstallApatch,
                        )
                    }

                    val availableUpdate = state.update as? HomeUpdateState.Available
                    if (availableUpdate != null) {
                        UpdateAvailableCard(
                            update = availableUpdate,
                            onClick = { showUpdateDialog = true },
                        )
                    }

                    DeviceInfoCard(state = state)

                    LearnMoreCard(onClick = { uriHandler.openUri("https://aster.mysqil.com") })
                    Spacer(Modifier.height(16.dp))
                }
            }
        }

        HomeWallpaperSheet(
            show = showWallpaperSheet,
            state = wallpaperState,
            homeLayoutFamily = globalLayout,
            homeLayout = homeLayout,
            onDismissRequest = { showWallpaperSheet = false },
            onNightEnabledChange = wallpaperViewModel::setNightEnabled,
            onChooseImage = launchWallpaperPicker,
            onRemoveImage = wallpaperViewModel::removeImage,
            onCropChange = { slot, crop -> wallpaperViewModel.saveCrop(crop, slot) },
            onRegenerateColor = wallpaperViewModel::regenerateColors,
        )

        if (showUninstallDialog) {
            UninstallDialog(
                show = true,
                state = state,
                onDismiss = { showUninstallDialog = false },
                onRemoveAndroidPatch = {
                    showUninstallDialog = false
                    viewModel.uninstallApatch()
                },
                onUninstallAll = {
                    showUninstallDialog = false
                    viewModel.uninstallApatch()
                    navigator.navigate(PatchesDestination(PatchesViewModel.PatchMode.UNPATCH))
                },
            )
        }

        if (showKpRebootConfirm) {
            KpRebootConfirmationDialog(
                show = true,
                onDismiss = { showKpRebootConfirm = false },
                onConfirm = {
                    showKpRebootConfirm = false
                    viewModel.reboot()
                },
            )
        }

        pendingDangerousReboot?.let { reason ->
            val download = reason == "download"
            RebootConfirmationDialog(
                show = true,
                download = download,
                onDismiss = { pendingDangerousReboot = null },
                onConfirm = {
                    pendingDangerousReboot = null
                    viewModel.reboot(reason)
                },
            )
        }

        // The card is only drawn while there is something to install, so the dialog it opens is
        // only shown then either; UpdateDialog itself handles every state the check can be in.
        val availableUpdate = state.update as? HomeUpdateState.Available
        UpdateDialog(
            show = showUpdateDialog && availableUpdate != null,
            update = state.update,
            onDismiss = { showUpdateDialog = false },
            onOpen = {
                showUpdateDialog = false
                uriHandler.openUri(it.downloadUrl)
            },
        )
    }
    }
}

@Composable
private fun HomeScenePanel(
    state: HomeUiState,
    wallpaperState: HomeWallpaperState,
    showMore: Boolean,
    onShowMoreChange: (Boolean) -> Unit,
    showReboot: Boolean,
    onShowRebootChange: (Boolean) -> Unit,
    onInstallClick: () -> Unit,
    onFeedback: () -> Unit,
    onAbout: () -> Unit,
    onReboot: (String) -> Unit,
    onDangerousReboot: (String) -> Unit,
    onApmClick: () -> Unit,
    onKpmClick: () -> Unit,
    onRefresh: () -> Unit,
    onUninstallClick: () -> Unit,
    canUninstall: Boolean,
    onInstallApatch: () -> Unit,
    onDismissBackupWarning: () -> Unit,
    onUpdateClick: () -> Unit,
    onLearnMore: () -> Unit,
    onAppearance: () -> Unit,
) {
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val canReboot = state.capability.rootAccess == RootAccessProbeState.AVAILABLE
    val primaryAction = {
        when (state.primaryAction) {
            HomePrimaryAction.INSTALL_KERNEL_PATCH,
            HomePrimaryAction.UPDATE_KERNEL_PATCH -> onInstallClick()
            HomePrimaryAction.INSTALL_APATCH,
            HomePrimaryAction.UPDATE_APATCH -> onInstallApatch()
            HomePrimaryAction.RETRY_CHECK -> onRefresh()
            HomePrimaryAction.REBOOT -> onShowRebootChange(true)
            // A framework restart, not one of the modes that need a confirmation: use the
            // same reason the reboot menu sends so the CLI takes the apd soft-reboot path.
            HomePrimaryAction.SOFT_REBOOT -> onReboot("soft_reboot")
            HomePrimaryAction.NONE -> Unit
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sceneProgress = me.bmax.apatch.ui.shell.LocalSceneProgress.current
        val sidebarExpanded by me.bmax.apatch.ui.shell.rememberVisualFlag("scene_sidebar_expanded", true)
        val toggleSidebar = { me.bmax.apatch.ui.shell.setVisualFlag("scene_sidebar_expanded", !sidebarExpanded) }
        val layout = homeSceneLayout(
            width = maxWidth,
            height = (maxHeight - topInset - bottomInset).coerceAtLeast(0.dp),
        )
        val scrollState = rememberScrollState()

        Box(
            Modifier
                .fillMaxSize()
                .padding(top = topInset, bottom = bottomInset)
                .clip(RoundedCornerShape(topStart = 26.dp * sceneProgress, bottomStart = 26.dp * sceneProgress))
                .background(MiuixTheme.colorScheme.background),
        ) {
            if (layout.across) {
                Row(Modifier.fillMaxSize()) {
                    SceneHero(
                        state = state,
                        wallpaperState = wallpaperState,
                        sidebarExpanded = sidebarExpanded,
                        onToggleSidebar = toggleSidebar,
                        onTools = { onShowMoreChange(true) },
                        onAppearance = onAppearance,
                        scrollState = scrollState,
                        scrollsWithPage = false,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .padding(start = 14.dp, end = 7.dp, top = 12.dp, bottom = 12.dp),
                    )
                    // The photo no longer scrolls away with the page, so the refresh gesture belongs
                    // to the page pane alone instead of opening across both of them.
                    PullToRefresh(
                        isRefreshing = state.conclusion == HomeConclusion.CHECKING,
                        onRefresh = onRefresh,
                        modifier = Modifier.weight(0.54f).fillMaxHeight(),
                        refreshTexts = listOf(stringResource(R.string.refresh_pulling), stringResource(R.string.refresh_release), stringResource(R.string.refresh_refreshing), stringResource(R.string.refresh_complete)),
                    ) {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(start = 7.dp, end = 14.dp, top = 16.dp),
                        ) {
                            SceneGreeting(state)
                            SceneInfoCards(
                                state = state,
                                onPrimaryAction = primaryAction,
                                onDismissBackupWarning = onDismissBackupWarning,
                                onUpdateClick = onUpdateClick,
                                onApmClick = onApmClick,
                                onKpmClick = onKpmClick,
                                onLearnMore = onLearnMore,
                                bottomInset = bottomInset,
                            )
                        }
                    }
                }
            } else {
                PullToRefresh(
                    isRefreshing = state.conclusion == HomeConclusion.CHECKING,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                    refreshTexts = listOf(stringResource(R.string.refresh_pulling), stringResource(R.string.refresh_release), stringResource(R.string.refresh_refreshing), stringResource(R.string.refresh_complete)),
                ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                ) {
                    Spacer(Modifier.height(12.dp))

                    SceneHero(
                        state = state,
                        wallpaperState = wallpaperState,
                        sidebarExpanded = sidebarExpanded,
                        onToggleSidebar = toggleSidebar,
                        onTools = { onShowMoreChange(true) },
                        onAppearance = onAppearance,
                        scrollState = scrollState,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        modifier = Modifier
                            .padding(horizontal = 14.dp)
                            .fillMaxWidth()
                            .height(layout.heroHeight),
                    )

                    SceneGreeting(
                        state = state,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = 18.dp),
                    )

                    SceneInfoCards(
                        state = state,
                        onPrimaryAction = primaryAction,
                        onDismissBackupWarning = onDismissBackupWarning,
                        onUpdateClick = onUpdateClick,
                        onApmClick = onApmClick,
                        onKpmClick = onKpmClick,
                        onLearnMore = onLearnMore,
                        bottomInset = bottomInset,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(top = 18.dp),
                    )
                }
                }
            }
        }

        HomeActionsSheet(
            showMore = showMore,
            showReboot = showReboot,
            onShowMoreChange = onShowMoreChange,
            onShowRebootChange = onShowRebootChange,
            canReboot = canReboot,
            canUninstall = canUninstall,
            onUninstallClick = onUninstallClick,
            onInstallClick = onInstallClick,
            onFeedback = onFeedback,
            onAbout = onAbout,
            onReboot = onReboot,
            onDangerousReboot = onDangerousReboot,
        )
    }
}

/**
 * The scene's photo, as one piece: the wallpaper with the wash that keeps its foot readable, the
 * way back into the wallpaper sheet, the expand affordance and the two status blocks that stand on
 * it. Only where it goes and how big it is differ between the window shapes, so the caller hands in
 * its size and its corners instead of the scene growing a copy per shape.
 *
 * The photo gives a share of the scroll back, so the scene drifts instead of sliding away with the
 * page. The extra height keeps the crop covered while it moves; the clip hides everything outside
 * the card.
 */
@Composable
private fun SceneHero(
    state: HomeUiState,
    wallpaperState: HomeWallpaperState,
    sidebarExpanded: Boolean,
    onToggleSidebar: () -> Unit,
    onTools: () -> Unit,
    onAppearance: () -> Unit,
    scrollState: ScrollState,
    shape: Shape,
    modifier: Modifier = Modifier,
    scrollsWithPage: Boolean = true,
) {
    Box(
        Modifier
            .then(modifier)
            .pointerInput(sidebarExpanded) {
                detectTapGestures(onDoubleTap = { onToggleSidebar() })
            }
            .clip(shape),
    ) {
        if (!wallpaperState.isReady) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MiuixTheme.colorScheme.primaryContainer,
                                MiuixTheme.colorScheme.secondaryContainer,
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(
                        if (wallpaperState.phase == HomeWallpaperPhase.LOADING) {
                            R.string.home_wallpaper_loading
                        } else {
                            R.string.home_wallpaper_empty
                        }
                    ),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
                // Without this the only way into the wallpaper sheet is the rail icon
                // at the very bottom of the scene, which is easy to miss while the
                // hero is still an empty placeholder.
                if (wallpaperState.phase != HomeWallpaperPhase.LOADING) {
                    Button(
                        onClick = onAppearance,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text(stringResource(R.string.home_wallpaper_choose))
                    }
                }
            }
        }
        HomeWallpaperImage(
            state = wallpaperState,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(SceneParallaxOverscan)
                .graphicsLayer {
                    translationY = (if (scrollsWithPage) scrollState.value * SceneParallaxRate else 0f)
                        .coerceAtMost(size.height * SceneParallaxRate / SceneParallaxOverscan)
                },
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        // Fade the photo into the panel colour instead of a black
                        // scrim, so the status strip stays readable on any wallpaper.
                        0f to Color.Transparent,
                        0.45f to Color.Transparent,
                        0.78f to MiuixTheme.colorScheme.background.copy(alpha = 0.88f),
                        0.90f to MiuixTheme.colorScheme.background,
                        1f to MiuixTheme.colorScheme.background,
                    )
                )
        )
        // As the hero slides under the page top it would otherwise show a sliced
        // photo edge. Wash its own top with the panel colour, in proportion to how
        // far it has scrolled, so it dissolves instead of being cut. At rest the
        // wash is fully transparent.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = if (scrollsWithPage) {
                        (scrollState.value / size.height).coerceIn(0f, 1f) * 0.95f
                    } else {
                        0f
                    }
                }
                .background(
                    Brush.verticalGradient(
                        0f to MiuixTheme.colorScheme.background,
                        0.42f to Color.Transparent,
                    )
                )
        )
        IconButton(
            onClick = onToggleSidebar,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(48.dp),
            backgroundColor = Color.Transparent,
        ) {
            Icon(
                painter = painterResource(if (sidebarExpanded) R.drawable.wallpaper_expand else R.drawable.wallpaper_collapse),
                contentDescription = stringResource(if (sidebarExpanded) R.string.scene_expand else R.string.scene_restore),
                modifier = Modifier.size(24.dp),
                tint = Color.Unspecified,
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SceneRootStatus(
                state = state,
                onTools = onTools,
            )
            SceneStatusStrip(state = state)
        }
    }
}

/**
 * The line the scene says to its reader: the greeting with the device it is running on, and the
 * quote of the day under it. It is chrome rather than data, so it is the same in both window
 * shapes and only its outer padding is the caller's to set.
 */
@Composable
private fun SceneGreeting(
    state: HomeUiState,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            text = listOfNotNull(
                sceneGreeting(),
                state.environment?.displayName()?.takeIf { it.isNotBlank() },
            ).joinToString(" · "),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = sceneQuote(),
            style = MiuixTheme.textStyles.title3,
        )
        Spacer(Modifier.height(18.dp))
    }
}

/**
 * Everything under the greeting: what the scene has to warn about, what it asks the reader to do,
 * the module counts, the device, and the way out to the project. The same page in both window
 * shapes, so the two cannot drift apart when a card is added.
 */
@Composable
private fun SceneInfoCards(
    state: HomeUiState,
    onPrimaryAction: () -> Unit,
    onDismissBackupWarning: () -> Unit,
    onUpdateClick: () -> Unit,
    onApmClick: () -> Unit,
    onKpmClick: () -> Unit,
    onLearnMore: () -> Unit,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.showBackupWarning) {
            WarningCard(
                message = stringResource(R.string.patch_warnning),
                tone = WarningCardTone.Warning,
                onClose = onDismissBackupWarning,
            )
        }

        if (state.primaryAction != HomePrimaryAction.NONE) {
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(stringResource(state.primaryAction.labelRes()))
            }
        }

        val availableUpdate = state.update as? HomeUpdateState.Available
        if (availableUpdate != null) {
            UpdateAvailableCard(
                update = availableUpdate,
                onClick = onUpdateClick,
            )
        }

        val showApm = state.capability.kernelPatch.isUsable() &&
            state.capability.androidPatch.isUsable()
        val showKpm = state.capability.kernelPatch.isUsable()
        if (showApm || showKpm) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (showApm) {
                    ModuleCountCard(
                        label = stringResource(R.string.apm),
                        count = state.apmCount,
                        onClick = onApmClick,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (showKpm) {
                    ModuleCountCard(
                        label = stringResource(R.string.kpm),
                        count = state.kpmCount,
                        onClick = onKpmClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        DeviceInfoCard(state = state)
        LearnMoreCard(onClick = onLearnMore)
        Spacer(Modifier.height(bottomInset + 24.dp))
    }
}

@Composable
private fun SceneStatusStrip(
    state: HomeUiState,
    modifier: Modifier = Modifier,
) {
    val managerVersion = remember { Version.getManagerVersion() }
    val installedKpatchVersion = remember(state.conclusion) {
        runCatching { Version.installedKPVString() }
            .getOrNull()
            ?.takeIf { it.isNotBlank() && it != "0" }
    }
    val updateLayer = resolveUpdateLayer(state.capability)
    val updateVersions = rememberUpdateVersions(state, updateLayer, managerVersion.second)
    val kpatchValue = when (state.conclusion) {
        HomeConclusion.FULL_APATCH,
        HomeConclusion.KERNEL_PATCH_ONLY -> installedKpatchVersion
            ?: stringResource(R.string.kpatch_version, managerVersion.first)

        // Only the kernel patch column may announce a kernel patch update; when the system patch is
        // the one behind, this column keeps reporting the version that is actually installed.
        HomeConclusion.NEED_UPDATE -> if (updateLayer == HomeUpdateLayer.KERNEL_PATCH) {
            updateVersions?.let { stringResource(R.string.kpatch_version_update, it.first, it.second) }
                ?: stringResource(R.string.home_layer_need_update)
        } else {
            installedKpatchVersion ?: stringResource(R.string.kpatch_version, managerVersion.first)
        }

        HomeConclusion.NOT_INSTALLED -> stringResource(R.string.home_not_installed)
        HomeConclusion.NEED_REBOOT -> stringResource(R.string.home_ap_cando_reboot)
        HomeConclusion.CHECKING -> stringResource(R.string.home_status_checking)
        else -> stringResource(R.string.home_click_to_install)
    }
    val apatchValue = if (updateLayer == HomeUpdateLayer.ANDROID_PATCH) {
        updateVersions?.let { stringResource(R.string.kpatch_version_update, it.first, it.second) }
            ?: stringResource(R.string.home_layer_need_update)
    } else {
        stringResource(state.capability.androidPatch.labelRes())
    }

    Row(
        modifier = modifier
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SceneStatusColumn(
            title = stringResource(R.string.kernel_patch),
            value = kpatchValue,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .padding(horizontal = 14.dp)
                .width(1.dp)
                .height(30.dp)
                .background(MiuixTheme.colorScheme.dividerLine)
        )
        SceneStatusColumn(
            title = stringResource(R.string.android_patch),
            value = apatchValue,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SceneStatusColumn(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            text = title.uppercase(),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SceneRootStatus(state: HomeUiState, onTools: () -> Unit) {
    val needsAccess = state.needsRootAccess()
    val statusColor = when {
        needsAccess || state.conclusion == HomeConclusion.CHECK_FAILED -> MiuixTheme.colorScheme.error
        state.conclusion == HomeConclusion.FULL_APATCH ||
            state.conclusion == HomeConclusion.KERNEL_PATCH_ONLY -> MiuixTheme.colorScheme.primary
        else -> MiuixTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(statusColor.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (needsAccess) MiuixIcons.Lock else state.conclusion.icon(),
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = statusColor,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(when {
                    needsAccess -> R.string.home_root_access_missing
                    state.conclusion == HomeConclusion.FULL_APATCH -> R.string.home_scene_working
                    else -> state.conclusion.titleRes()
                }),
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface,
            )
            // The two patch values below already explain the healthy state. Only exceptions
            // need a second paragraph; never substitute a detected patch for usable root.
            if (needsAccess || state.conclusion != HomeConclusion.FULL_APATCH) {
                Text(
                    text = stringResource(if (needsAccess) R.string.home_root_access_missing_summary else state.conclusion.summaryRes()),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        IconButton(onClick = onTools, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = MiuixIcons.More,
                contentDescription = stringResource(R.string.home_more),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

/** What the Home's working word wears when the classic emoji choice is on. */
private const val HomeClassicEmoji = "😋"

/**
 * The word the Home says while the root is working, with the face the classic emoji choice adds to
 * it. Only this word wears one - the states the app is complaining about keep saying what is wrong,
 * which is also how the reference draws it.
 */
@Composable
private fun homeWorkingWord(): String {
    val word = stringResource(R.string.home_working)
    val classicEmoji by me.bmax.apatch.ui.shell.rememberVisualFlag(
        me.bmax.apatch.ui.shell.HomeClassicEmojiFlag,
        false,
    )
    return if (classicEmoji) word + HomeClassicEmoji else word
}

// How much taller than the hero the photo is drawn, and how much of the scroll it absorbs.
private const val SceneParallaxOverscan = 1.35f
private const val SceneParallaxRate = 0.35f

@Composable
private fun sceneGreeting(): String {
    val hour = LocalTime.now().hour
    val res = when (hour) {
        in 5..11 -> R.string.home_scene_greeting_morning
        in 12..17 -> R.string.home_scene_greeting_afternoon
        in 18..22 -> R.string.home_scene_greeting_evening
        else -> R.string.home_scene_greeting_night
    }
    return stringResource(res)
}

@Composable
private fun sceneQuote(): String {
    // The reader's own lines when they have written any, and the set this app ships with when they
    // have not; see HomeSceneQuote for how the day turns them over.
    val builtIn = stringArrayResource(R.array.home_scene_quotes)
    val custom = APApplication.sharedPreferences
        .getString(APApplication.HOME_SCENE_QUOTE, null)
    val day = LocalDate.now().dayOfYear
    return remember(custom, builtIn, day) {
        HomeSceneQuote.resolve(custom, builtIn.toList(), day)
    }
}

@Composable
private fun rememberHomeTitle(): String {
    // The title is the brand the reader picked, not the package's own name. Presets live beside
    // their keys so the choice is stable across versions; anything unknown falls back to Aster.
    val titles = stringArrayResource(R.array.home_titles)
    val values = stringArrayResource(R.array.home_titles_values)
    val key = APApplication.sharedPreferences
        .getString(APApplication.HOME_TITLE, "aster") ?: "aster"
    return remember(key, titles) {
        titles.elementAtOrNull(values.indexOf(key)) ?: "Aster"
    }
}

@Composable
private fun HomeTopBar(
    backdrop: LayerBackdrop?,
    scrollBehavior: ScrollBehavior,
    canReboot: Boolean,
    canUninstall: Boolean,
    showMore: Boolean,
    showReboot: Boolean,
    onShowMoreChange: (Boolean) -> Unit,
    onShowRebootChange: (Boolean) -> Unit,
    onAppearance: () -> Unit,
    onUninstallClick: () -> Unit,
    onInstallClick: () -> Unit,
    onFeedback: () -> Unit,
    onAbout: () -> Unit,
    onReboot: (String) -> Unit,
    onDangerousReboot: (String) -> Unit,
) {
    val title = rememberHomeTitle()

    // How the page lays its head out does not reach the bar: every layout keeps the large title
    // that leaves as the page scrolls, and every layout is offered the same two actions.
    val actions: @Composable RowScope.() -> Unit = {
        IconButton(onClick = onAppearance) {
            Icon(
                imageVector = MiuixIcons.Photos,
                contentDescription = stringResource(R.string.home_appearance),
            )
        }

        Box {
            IconButton(onClick = { onShowMoreChange(true) }) {
                Icon(
                    imageVector = MiuixIcons.More,
                    contentDescription = stringResource(R.string.home_more),
                )
            }

            HomeActionsSheet(
                showMore = showMore,
                showReboot = showReboot,
                onShowMoreChange = onShowMoreChange,
                onShowRebootChange = onShowRebootChange,
                canReboot = canReboot,
                canUninstall = canUninstall,
                onUninstallClick = onUninstallClick,
                onInstallClick = onInstallClick,
                onFeedback = onFeedback,
                onAbout = onAbout,
                onReboot = onReboot,
                onDangerousReboot = onDangerousReboot,
            )
        }
    }

    TopAppBar(
        modifier = Modifier.miuixBlur(backdrop),
        color = miuixBarColor(backdrop),
        title = title,
        scrollBehavior = scrollBehavior,
        actions = actions,
    )
}

@Composable
private fun HomeActionsSheet(
    showMore: Boolean,
    showReboot: Boolean,
    onShowMoreChange: (Boolean) -> Unit,
    onShowRebootChange: (Boolean) -> Unit,
    canReboot: Boolean,
    canUninstall: Boolean,
    onUninstallClick: () -> Unit,
    onInstallClick: () -> Unit,
    onFeedback: () -> Unit,
    onAbout: () -> Unit,
    onReboot: (String) -> Unit,
    onDangerousReboot: (String) -> Unit,
) {
    val dismiss = {
        onShowMoreChange(false)
        onShowRebootChange(false)
    }
    WindowBottomSheet(
        show = showMore || showReboot,
        title = stringResource(if (showReboot) R.string.reboot else R.string.home_more),
        onDismissRequest = dismiss,
        startAction = if (showReboot) {
            {
                IconButton(onClick = {
                    onShowMoreChange(true)
                    onShowRebootChange(false)
                }) {
                    Icon(MiuixIcons.Back, stringResource(R.string.home_more))
                }
            }
        } else null,
    ) {
        AnimatedContent(
            targetState = showReboot,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "home_actions",
        ) { rebootPage ->
            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                if (rebootPage) {
                    HomeRebootOptions(onDismiss = dismiss, onReboot = onReboot, onDangerousReboot = onDangerousReboot)
                } else {
                    PopupMenuItem(
                        icon = MiuixIcons.Import,
                        text = stringResource(R.string.mode_select_page_title),
                        onClick = onInstallClick,
                    )
                    if (canReboot) {
                        PopupMenuItem(
                            icon = MiuixIcons.Reset,
                            text = stringResource(R.string.reboot),
                            onClick = { onShowRebootChange(true) },
                        )
                    }
                    Box(
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            .fillMaxWidth().height(1.dp)
                            .background(MiuixTheme.colorScheme.dividerLine)
                    )
                    PopupMenuItem(
                        icon = MiuixIcons.Help,
                        text = stringResource(R.string.home_more_menu_feedback_or_suggestion),
                        onClick = onFeedback,
                    )
                    PopupMenuItem(
                        icon = MiuixIcons.Info,
                        text = stringResource(R.string.home_more_menu_about),
                        onClick = onAbout,
                    )
                    if (canUninstall) {
                        PopupMenuItem(
                            icon = MiuixIcons.Delete,
                            text = stringResource(R.string.home_dialog_uninstall_title),
                            onClick = onUninstallClick,
                            destructive = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeRebootOptions(
    onDismiss: () -> Unit,
    onReboot: (String) -> Unit,
    onDangerousReboot: (String) -> Unit,
) {
    PopupMenuItem(
        icon = MiuixIcons.Reset,
        text = stringResource(R.string.reboot),
        onClick = {
            onDismiss()
            onReboot("")
        },
    )
    PopupMenuItem(
        icon = MiuixIcons.Refresh,
        text = stringResource(R.string.reboot_soft),
        onClick = {
            onDismiss()
            onReboot("soft_reboot")
        },
    )
    PopupMenuItem(
        icon = MiuixIcons.Reset,
        text = stringResource(R.string.reboot_recovery),
        onClick = {
            onDismiss()
            onReboot("recovery")
        },
    )
    PopupMenuItem(
        icon = MiuixIcons.Reset,
        text = stringResource(R.string.reboot_bootloader),
        onClick = {
            onDismiss()
            onReboot("bootloader")
        },
    )
    PopupMenuItem(
        icon = MiuixIcons.Download,
        text = stringResource(R.string.reboot_download),
        onClick = {
            onDismiss()
            onDangerousReboot("download")
        },
    )
    PopupMenuItem(
        icon = MiuixIcons.Import,
        text = stringResource(R.string.reboot_edl),
        onClick = {
            onDismiss()
            onDangerousReboot("edl")
        },
    )
}

@Composable
private fun PopupMenuItem(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val contentColor = if (!enabled) {
        MiuixTheme.colorScheme.disabledOnSurface
    } else if (destructive) {
        MiuixTheme.colorScheme.error
    } else {
        MiuixTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = contentColor,
        )
        Spacer(Modifier.width(12.dp))
        Text(text = text, color = contentColor)
    }
}

@Composable
private fun HomeWallpaperEnvironment(
    state: HomeWallpaperState,
    modifier: Modifier = Modifier,
) {
    val background = MiuixTheme.colorScheme.background
    Box(
        modifier = modifier
            .clipToBounds()
            .background(background),
    ) {
        HomeWallpaperImage(
            state = state,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface.copy(alpha = 0.08f))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.58f to Color.Transparent,
                        0.82f to background.copy(alpha = 0.92f),
                        1f to background,
                    )
                )
        )
    }
}

@Composable
private fun SceneSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MiuixTheme.textStyles.body1)
            Spacer(Modifier.height(2.dp))
            Text(
                text = summary,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.width(16.dp))
        IndicatorSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

/**
 * A row that names the current choice and opens the list of them, so a setting with more than two
 * values still reads like the switches around it.
 */
@Composable
private fun SceneChoiceRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MiuixTheme.textStyles.body1)
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.width(16.dp))
        Icon(
            imageVector = MiuixIcons.Basic.ArrowRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
        )
    }
}

@Composable
private fun HomeWallpaperSheet(
    show: Boolean,
    state: HomeWallpaperState,
    homeLayoutFamily: GlobalLayout,
    homeLayout: HomeLayout,
    onDismissRequest: () -> Unit,
    onNightEnabledChange: (Boolean) -> Unit,
    onChooseImage: (HomeWallpaperSlot) -> Unit,
    onRemoveImage: (HomeWallpaperSlot) -> Unit,
    onCropChange: (HomeWallpaperSlot, HomeWallpaperCrop) -> Unit,
    onRegenerateColor: () -> Unit,
) {
    // The sheet edits one wallpaper at a time. It opens on whichever theme is showing, and the
    // buttons below move to the other one when the user asks for it.
    var editingSlot by remember(show) { mutableStateOf(state.activeSlot) }
    // Flipping the dark-wallpaper switch moves the editor onto the picture it just turned on, so
    // that choice can be made without hunting for the slot buttons.
    LaunchedEffect(state.nightEnabled) {
        editingSlot = if (state.nightEnabled) HomeWallpaperSlot.NIGHT else HomeWallpaperSlot.LIGHT
    }
    val slotState = state.slot(editingSlot)
    val hasAnyWallpaper = state.light.hasImage || state.night.hasImage
    val busy = slotState.phase == HomeWallpaperPhase.LOADING
    val wallpaperColorTheme = rememberWallpaperColorThemeState()
    val useWallpaperColor = wallpaperColorTheme.enabled
    val wallpaperColorSeed = wallpaperColorTheme.seed
    var zoom by remember(show, editingSlot, slotState.imagePath, slotState.revision, slotState.crop) {
        mutableFloatStateOf(slotState.crop.zoom)
    }
    var biasX by remember(show, editingSlot, slotState.imagePath, slotState.revision, slotState.crop) {
        mutableFloatStateOf(slotState.crop.biasX)
    }
    var biasY by remember(show, editingSlot, slotState.imagePath, slotState.revision, slotState.crop) {
        mutableFloatStateOf(slotState.crop.biasY)
    }
    val draftCrop = HomeWallpaperCrop(
        zoom = zoom,
        biasX = biasX,
        biasY = biasY,
    )

    OverlayBottomSheet(
        show = show,
        title = stringResource(R.string.home_appearance),
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Which family Home is drawn in is one choice with as many answers as there are
            // families, so it is offered as a list rather than as a switch, and the same list the
            // Settings row opens.
            var choosingLayoutFamily by remember { mutableStateOf(false) }
            SceneChoiceRow(
                title = stringResource(R.string.global_layout_title),
                value = stringResource(homeLayoutFamily.label),
                onClick = { choosingLayoutFamily = true },
            )
            GlobalLayoutDialog(
                show = choosingLayoutFamily,
                selected = homeLayoutFamily,
                onDismissRequest = { choosingLayoutFamily = false },
            )

            // How the standard Home lays its head out is that Home's own choice, so its row
            // travels with the family it belongs to, the way the rail switches travel with the scene
            // they belong to.
            if (homeLayoutFamily == GlobalLayout.Standard) {
                var choosingLayout by remember { mutableStateOf(false) }
                SceneChoiceRow(
                    title = stringResource(R.string.home_layout_title),
                    value = stringResource(homeLayout.label),
                    onClick = { choosingLayout = true },
                )
                HomeLayoutDialog(
                    show = choosingLayout,
                    selected = homeLayout,
                    onDismissRequest = { choosingLayout = false },
                )
            }

            // The rail extras only exist in panorama mode, so their switches travel with the mode
            // they belong to.
            if (homeLayoutFamily == GlobalLayout.Panorama) {
                val showSceneClock by me.bmax.apatch.ui.shell.rememberVisualFlag(
                    me.bmax.apatch.ui.shell.SceneRailClockFlag,
                    true,
                )
                val showSceneLabels by me.bmax.apatch.ui.shell.rememberVisualFlag(
                    me.bmax.apatch.ui.shell.SceneRailLabelsFlag,
                    true,
                )
                SceneSwitchRow(
                    title = stringResource(R.string.home_scene_clock_switch),
                    summary = stringResource(R.string.home_scene_clock_switch_summary),
                    checked = showSceneClock,
                    onCheckedChange = {
                        me.bmax.apatch.ui.shell.setVisualFlag(
                            me.bmax.apatch.ui.shell.SceneRailClockFlag,
                            it,
                        )
                    },
                )
                // The shape of the clock only matters while the clock is there, so the choice
                // follows the switch the same way the rail options follow the mode they belong to.
                if (showSceneClock) {
                    val clockStyle by me.bmax.apatch.ui.shell.rememberVisualChoice(
                        me.bmax.apatch.ui.shell.SceneClockStyleFlag,
                        me.bmax.apatch.ui.shell.SceneClockStyle.Default.value,
                    )
                    var choosingClockStyle by remember { mutableStateOf(false) }
                    // A row that names the shape in use and opens the list of them, the way
                    // Settings offers every other either-or choice: four filled buttons would
                    // shout louder than the switches around them.
                    SceneChoiceRow(
                        title = stringResource(R.string.home_scene_clock_style),
                        value = stringResource(
                            me.bmax.apatch.ui.shell.SceneClockStyle.fromValue(clockStyle).label,
                        ),
                        onClick = { choosingClockStyle = true },
                    )
                    OverlayDialog(
                        show = choosingClockStyle,
                        title = stringResource(R.string.home_scene_clock_style),
                        onDismissRequest = { choosingClockStyle = false },
                    ) {
                        me.bmax.apatch.ui.shell.SceneClockStyle.entries.forEach { choice ->
                            RadioButtonPreference(
                                title = stringResource(choice.label),
                                summary = stringResource(choice.summary),
                                selected = choice.value == clockStyle,
                                onClick = {
                                    choosingClockStyle = false
                                    me.bmax.apatch.ui.shell.setVisualChoice(
                                        me.bmax.apatch.ui.shell.SceneClockStyleFlag,
                                        choice.value,
                                    )
                                },
                            )
                        }
                    }
                }
                SceneSwitchRow(
                    title = stringResource(R.string.home_scene_labels_switch),
                    summary = stringResource(R.string.home_scene_labels_switch_summary),
                    checked = showSceneLabels,
                    onCheckedChange = {
                        me.bmax.apatch.ui.shell.setVisualFlag(
                            me.bmax.apatch.ui.shell.SceneRailLabelsFlag,
                            it,
                        )
                    },
                )

                // The line under the greeting belongs to this scene alone, so it is offered here
                // rather than in the settings the other families share. The row names the line in
                // use, which is the reader's own words once they have written any, and one of the
                // built-in ones until then.
                var editingSceneQuote by remember { mutableStateOf(false) }
                SceneChoiceRow(
                    title = stringResource(R.string.home_scene_quote_title),
                    value = sceneQuote(),
                    onClick = { editingSceneQuote = true },
                )
                HomeSceneQuoteDialog(
                    show = editingSceneQuote,
                    onDismiss = { editingSceneQuote = false },
                    onApply = { written ->
                        APApplication.sharedPreferences.edit {
                            // Clearing the field is how the scene is put back on the built-in
                            // lines, so it is stored as nothing written rather than as blanks.
                            val lines = written.trim()
                            if (lines.isEmpty()) {
                                remove(APApplication.HOME_SCENE_QUOTE)
                            } else {
                                putString(APApplication.HOME_SCENE_QUOTE, lines)
                            }
                        }
                    },
                )
            }

            // The same choice is also offered in Settings; both read the same stored preference,
            // so whichever one is used first is reflected in the other straight away.
            SceneSwitchRow(
                title = stringResource(R.string.home_wallpaper_color_theme),
                summary = stringResource(
                    if (state.hasImage) {
                        R.string.home_wallpaper_color_theme_summary
                    } else {
                        R.string.settings_wallpaper_color_theme_no_wallpaper
                    }
                ),
                checked = useWallpaperColor,
                onCheckedChange = { WallpaperColorTheme.setEnabled(it) },
                enabled = hasAnyWallpaper,
            )

            // The reading happens on its own, so the only thing worth showing underneath is what it
            // came up with: the colour, or the fact that it could not find one and can try again.
            when {
                wallpaperColorSeed != 0 -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(wallpaperColorSeed))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.home_wallpaper_color_seed) + " · " +
                            String.format(Locale.ROOT, "#%06X", wallpaperColorSeed and 0xFFFFFF),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                wallpaperColorTheme.deriving -> Text(
                    text = stringResource(R.string.home_wallpaper_color_deriving),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )

                wallpaperColorTheme.failed && hasAnyWallpaper -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.home_wallpaper_color_failed),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        text = stringResource(R.string.home_wallpaper_color_retry),
                        onClick = onRegenerateColor,
                    )
                }
            }

            // The dark theme can carry a wallpaper of its own. Leaving this off is exactly what the
            // app has always done, so the light picture keeps serving both themes until a second one
            // is chosen.
            SceneSwitchRow(
                title = stringResource(R.string.home_wallpaper_night_switch),
                summary = stringResource(R.string.home_wallpaper_night_switch_summary),
                checked = state.nightEnabled,
                onCheckedChange = onNightEnabledChange,
                enabled = hasAnyWallpaper,
            )

            if (state.nightEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SceneChoiceButton(
                        label = stringResource(R.string.home_wallpaper_slot_light),
                        selected = editingSlot == HomeWallpaperSlot.LIGHT,
                        onClick = { editingSlot = HomeWallpaperSlot.LIGHT },
                        modifier = Modifier.weight(1f),
                    )
                    SceneChoiceButton(
                        label = stringResource(R.string.home_wallpaper_slot_night),
                        selected = editingSlot == HomeWallpaperSlot.NIGHT,
                        onClick = { editingSlot = HomeWallpaperSlot.NIGHT },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            when {
                busy -> {
                    Text(
                        text = stringResource(R.string.home_wallpaper_loading),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                // A slot that never held a picture is simply empty; only a picture that was recorded
                // and has since gone missing is worth this warning.
                slotState.phase == HomeWallpaperPhase.MISSING && slotState.imagePath != null -> {
                    Text(
                        text = stringResource(R.string.home_wallpaper_missing),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                slotState.phase == HomeWallpaperPhase.ERROR -> {
                    Text(
                        text = stringResource(R.string.home_wallpaper_error),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.error,
                    )
                }

                slotState.hasImage -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clipToBounds(),
                        ) {
                            HomeWallpaperSlotImage(
                                slot = slotState.copy(crop = draftCrop),
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            0.72f to Color.Transparent,
                                            1f to MiuixTheme.colorScheme.background,
                                        )
                                    )
                            )
                        }
                    }

                    WallpaperSlider(
                        label = stringResource(R.string.home_wallpaper_scale),
                        value = zoom,
                        valueRange = HomeWallpaperMinZoom..HomeWallpaperMaxZoom,
                        enabled = !busy,
                        onValueChange = { zoom = it },
                        onValueChangeFinished = { onCropChange(editingSlot, draftCrop) },
                    )
                    WallpaperSlider(
                        label = stringResource(R.string.home_wallpaper_horizontal),
                        value = biasX,
                        valueRange = -1f..1f,
                        enabled = !busy,
                        onValueChange = { biasX = it },
                        onValueChangeFinished = { onCropChange(editingSlot, draftCrop) },
                    )
                    WallpaperSlider(
                        label = stringResource(R.string.home_wallpaper_vertical),
                        value = biasY,
                        valueRange = -1f..1f,
                        enabled = !busy,
                        onValueChange = { biasY = it },
                        onValueChangeFinished = { onCropChange(editingSlot, draftCrop) },
                    )
                }

                else -> {
                    Text(
                        text = stringResource(
                            if (editingSlot == HomeWallpaperSlot.NIGHT) {
                                R.string.home_wallpaper_night_empty
                            } else {
                                R.string.home_wallpaper_empty
                            }
                        ),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onChooseImage(editingSlot) },
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                ) {
                    Text(
                        text = stringResource(
                            when {
                                slotState.hasImage -> R.string.home_wallpaper_change
                                editingSlot == HomeWallpaperSlot.NIGHT ->
                                    R.string.home_wallpaper_night_choose

                                else -> R.string.home_wallpaper_choose
                            }
                        ),
                        style = MiuixTheme.textStyles.button,
                    )
                }
                if (slotState.hasImage) {
                    TextButton(
                        text = stringResource(R.string.home_wallpaper_remove),
                        onClick = { onRemoveImage(editingSlot) },
                        modifier = Modifier.weight(1f),
                        enabled = !busy,
                    )
                }
            }
        }
    }
}

/** A pill for a small either/or choice in the appearance sheet. */
@Composable
private fun SceneChoiceButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = if (selected) {
            ButtonDefaults.buttonColorsPrimary()
        } else {
            ButtonDefaults.buttonColors(
                color = MiuixTheme.colorScheme.surfaceContainerHigh,
                contentColor = MiuixTheme.colorScheme.onSurface,
            )
        },
    ) {
        Text(text = label, style = MiuixTheme.textStyles.button)
    }
}

@Composable
private fun WallpaperSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(2.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            valueRange = valueRange,
            onValueChangeFinished = onValueChangeFinished,
        )
    }
}

/**
 * How much of the palette the work card takes in a dark theme, where the surface sits below the
 * palette and a card may be lifted out of it.
 */
private const val WorkCardTintDark = 0.28f

/**
 * The same in a light theme, where the surface is already as bright as the screen gets: there the
 * palette may only tint the card, or a palette whose colour is near-black - the monochrome one in a
 * light theme - would draw a grey card in a white app.
 */
private const val WorkCardTintLight = 0.12f

@Composable
private fun KStatusCard(
    layout: HomeLayout,
    state: HomeUiState,
    onMainCardClick: () -> Unit,
    onApmClick: () -> Unit,
    onKpmClick: () -> Unit,
) {
    // The card reports the kernel patch, so a system patch that is behind is not its business: that
    // one has its own card right below. Letting the shared conclusion through would make this card
    // claim an update for the other layer, and would offer to install it.
    val updateLayer = resolveUpdateLayer(state.capability)
    val conclusion = if (
        state.conclusion == HomeConclusion.NEED_UPDATE &&
        updateLayer == HomeUpdateLayer.ANDROID_PATCH
    ) {
        if (state.capability.androidPatch.isUsable()) {
            HomeConclusion.FULL_APATCH
        } else {
            HomeConclusion.KERNEL_PATCH_ONLY
        }
    } else {
        state.conclusion
    }

    val isWorking = conclusion == HomeConclusion.FULL_APATCH ||
        conclusion == HomeConclusion.KERNEL_PATCH_ONLY

    // Every state is painted with the palette, each in the colour its own meaning carries: the
    // working state speaks in the app's colour, the states that ask something of the reader keep
    // the role that asks for it, and the rest stay neutral. The colour is mixed into the card's own
    // surface rather than taken from a container: a container is a flat colour meant for a chip or
    // a badge, and a palette may well spell it in near-white - the monochrome one does - which a
    // card the size of this one cannot be.
    val cardAccent = when {
        isWorking -> MiuixTheme.colorScheme.primary
        conclusion == HomeConclusion.NEED_REBOOT -> MiuixTheme.colorScheme.error
        else -> MiuixTheme.colorScheme.secondary
    }
    val cardTint = if (LocalThemeModeState.current.isDark) WorkCardTintDark else WorkCardTintLight
    val cardBg = lerp(MiuixTheme.colorScheme.surfaceContainer, cardAccent, cardTint)

    val decoIconColor = when {
        isWorking -> MiuixTheme.colorScheme.primary.copy(alpha = 0.8f)
        conclusion == HomeConclusion.NEED_UPDATE -> MiuixTheme.colorScheme.secondary
        conclusion == HomeConclusion.NEED_REBOOT -> MiuixTheme.colorScheme.error
        else -> MiuixTheme.colorScheme.outline
    }

    val decoIcon = when {
        conclusion == HomeConclusion.NEED_UPDATE -> MiuixIcons.Update
        conclusion == HomeConclusion.NEED_REBOOT -> MiuixIcons.Reset
        conclusion == HomeConclusion.CHECKING -> MiuixIcons.Refresh
        else -> MiuixIcons.Help
    }

    // The working mode is a word of its own on the screens this page takes its shapes from, so it is
    // kept apart from the title and only the layouts that say it separately join it back. The words
    // follow KernelSU's LKM/GKI: a bare mode name, never a bracketed token.
    val workingMode = when (conclusion) {
        HomeConclusion.FULL_APATCH -> "Full"
        HomeConclusion.KERNEL_PATCH_ONLY -> "Half"
        else -> null
    }

    val title = when {
        isWorking -> homeWorkingWord()

        // Name the patch that is behind: the conclusion on its own only says that something is.
        conclusion == HomeConclusion.NEED_UPDATE && updateLayer != null ->
            stringResource(R.string.home_layer_update, stringResource(updateLayer.labelRes()))

        conclusion == HomeConclusion.NEED_UPDATE -> stringResource(R.string.home_need_update)
        conclusion == HomeConclusion.NEED_REBOOT -> stringResource(R.string.home_ap_cando_reboot)
        conclusion == HomeConclusion.CHECKING -> stringResource(R.string.home_status_checking)
        conclusion == HomeConclusion.CHECK_FAILED -> stringResource(R.string.home_status_check_failed)
        else -> stringResource(R.string.home_not_installed)
    }

    val managerVersion = remember { Version.getManagerVersion() }
    val updateVersions = rememberUpdateVersions(state, updateLayer, managerVersion.second)
    val subtitle = when (conclusion) {
        HomeConclusion.FULL_APATCH,
        HomeConclusion.KERNEL_PATCH_ONLY -> stringResource(R.string.kpatch_version, managerVersion.first)

        HomeConclusion.NEED_UPDATE -> updateVersions?.let {
            stringResource(R.string.kpatch_version_update, it.first, it.second)
        }

        HomeConclusion.NOT_INSTALLED -> stringResource(R.string.home_click_to_install)
        else -> null
    }

    val showApm = state.capability.kernelPatch.isUsable() &&
        state.capability.androidPatch.isUsable()
    val showKpm = state.capability.kernelPatch.isUsable()
    val isBusy = state.capability.kernelPatch == RootLayerState.BUSY

    // What the list layout's button offers is the same thing the card itself opens, said in the
    // words the state asks for.
    val mainActionRes = when (conclusion) {
        HomeConclusion.FULL_APATCH,
        HomeConclusion.KERNEL_PATCH_ONLY -> R.string.home_ap_cando_uninstall

        HomeConclusion.NEED_UPDATE -> R.string.home_ap_cando_update
        HomeConclusion.NEED_REBOOT -> R.string.home_ap_cando_reboot
        else -> R.string.home_ap_cando_install
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (layout == HomeLayout.Large) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    colors = CardDefaults.defaultColors(color = cardBg),
                    onClick = onMainCardClick,
                    showIndication = true,
                    pressFeedbackType = PressFeedbackType.Tilt,
                ) {
                    StatusCardLarge(
                        title = title,
                        subtitle = subtitle,
                        mode = workingMode,
                        isWorking = isWorking,
                        icon = decoIcon,
                        iconColor = decoIconColor,
                    )
                }

                if (showApm || showKpm) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (showApm) {
                            ModuleCountCard(
                                label = stringResource(R.string.apm),
                                count = state.apmCount,
                                onClick = onApmClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            )
                        }
                        if (showKpm) {
                            ModuleCountCard(
                                label = stringResource(R.string.kpm),
                                count = state.kpmCount,
                                onClick = onKpmClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            )
                        }
                    }
                }
            }
        } else {
            // The other two layouts give the state a line of its own, the way the screens they
            // come from do, and leave the counts to the tab that owns them.
            if (layout == HomeLayout.Compact) {
                StatusCardCompact(
                    title = if (isWorking) homeWorkingWord() else title,
                    subtitle = subtitle,
                    mode = workingMode,
                    isWorking = isWorking,
                    icon = decoIcon,
                    iconColor = decoIconColor,
                    cardColor = cardBg,
                    onClick = onMainCardClick,
                )
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.defaultColors(color = cardBg),
                    onClick = onMainCardClick,
                    showIndication = true,
                    pressFeedbackType = PressFeedbackType.Tilt,
                ) {
                    StatusCardListRow(
                        title = title,
                        subtitle = subtitle,
                        isWorking = isWorking,
                        icon = decoIcon,
                        iconColor = decoIconColor,
                        actionLabel = stringResource(mainActionRes),
                        actionEnabled = !isBusy,
                        onAction = onMainCardClick,
                    )
                }
            }

        }
    }
}

/**
 * The state drawn as the tall card it has always been, with the mark of the state large behind the
 * words.
 */
@Composable
private fun StatusCardLarge(
    title: String,
    subtitle: String?,
    mode: String?,
    isWorking: Boolean,
    icon: ImageVector,
    iconColor: Color,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(38.dp, 45.dp),
            contentAlignment = Alignment.BottomEnd,
        ) {
            StatusCardIcon(
                isWorking = isWorking,
                icon = icon,
                iconColor = iconColor,
                size = 170.dp,
            )
        }

        // The working mode sits at the foot of the card the way it does on the KernelSU home: a
        // bare word of its own, so the title can say only that the patch is working.
        if (mode != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                Text(
                    text = mode,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            if (subtitle != null) {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = subtitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

/**
 * The same state read as a list row, which is the shape the rest of the page speaks in: the mark of
 * the state leads, the words follow it, and the action the state asks for ends the row.
 */
@Composable
private fun StatusCardListRow(
    title: String,
    subtitle: String?,
    isWorking: Boolean,
    icon: ImageVector,
    iconColor: Color,
    actionLabel: String,
    actionEnabled: Boolean,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusCardIcon(
            isWorking = isWorking,
            icon = icon,
            iconColor = iconColor,
            size = 28.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.SemiBold,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Button(
            enabled = actionEnabled,
            colors = ButtonDefaults.buttonColorsPrimary(),
            onClick = onAction,
        ) {
            Text(text = actionLabel)
        }
    }
}

/**
 * The state drawn the way the home screen of KernelSU draws it: one card across the page, the state
 * and its version in the top corner, the working mode at the foot, and the mark of the state large
 * in the corner it is turned towards. The card is sized by what it says rather than by a height of
 * its own, so it stays a card beside the ones below it instead of becoming a line.
 */
@Composable
private fun StatusCardCompact(
    title: String,
    subtitle: String?,
    mode: String?,
    isWorking: Boolean,
    icon: ImageVector,
    iconColor: Color,
    cardColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.defaultColors(color = cardColor),
            onClick = onClick,
            showIndication = true,
            pressFeedbackType = PressFeedbackType.Tilt,
        ) {
            Box {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(27.dp, 31.dp),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    StatusCardIcon(
                        isWorking = isWorking,
                        icon = icon,
                        iconColor = iconColor,
                        size = 110.dp,
                    )
                }

                if (mode != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        Text(
                            text = mode,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.TopStart,
                ) {
                    Column {
                        Text(
                            text = title,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(1.dp))
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                fontSize = 15.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The mark of the state at whichever size the shape of the header asks for. While the patch is
 * working it is the drawn circle, so the reader sees the patch itself rather than an icon that
 * stands for it.
 */
@Composable
private fun StatusCardIcon(
    isWorking: Boolean,
    icon: ImageVector,
    iconColor: Color,
    size: Dp,
) {
    if (isWorking) {
        Icon(
            modifier = Modifier.size(size),
            painter = painterResource(R.drawable.status_check_circle_outline),
            tint = iconColor,
            contentDescription = null,
        )
    } else {
        Icon(
            modifier = Modifier.size(size),
            imageVector = icon,
            tint = iconColor,
            contentDescription = null,
        )
    }
}

@Composable
private fun ModuleCountCard(
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        insideMargin = PaddingValues(16.dp),
        onClick = onClick,
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Tilt,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = label,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = count.toString(),
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun AStatusCard(
    state: HomeUiState,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
) {
    val apLayer = state.capability.androidPatch
    val isInstalled = apLayer == RootLayerState.AVAILABLE
    val needUpdate = apLayer == RootLayerState.NEED_UPDATE
    val isBusy = apLayer == RootLayerState.BUSY

    val icon = when {
        isInstalled -> MiuixIcons.Ok
        needUpdate -> MiuixIcons.Update
        isBusy -> MiuixIcons.Refresh
        else -> MiuixIcons.Close
    }

    val titleRes = when {
        isInstalled -> R.string.home_working
        needUpdate -> R.string.home_need_update
        isBusy -> R.string.home_layer_busy
        else -> R.string.home_not_installed
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = if (isInstalled) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.android_patch),
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (titleRes == R.string.home_working) homeWorkingWord() else stringResource(titleRes),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Button(
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColorsPrimary(),
                onClick = {
                    if (isInstalled) onUninstall() else onInstall()
                },
            ) {
                Text(
                    text = stringResource(
                        if (isInstalled) R.string.home_ap_cando_uninstall
                        else if (needUpdate) R.string.home_ap_cando_update
                        else R.string.home_ap_cando_install
                    ),
                )
            }
        }
    }
}

@Composable
private fun DeviceInfoCard(state: HomeUiState) {
    val env = state.environment
    // The manager names its own version in this card, beside the device it runs on - the place the
    // reference keeps it in. It comes from the package manager, so unlike the rows that follow it
    // needs no root probe to answer.
    val managerVersion = remember { Version.getManagerVersion() }
    val selinuxText = when (env?.selinuxStatus) {
        HomeSelinuxStatus.ENFORCING -> stringResource(R.string.home_selinux_status_enforcing)
        HomeSelinuxStatus.PERMISSIVE -> stringResource(R.string.home_selinux_status_permissive)
        HomeSelinuxStatus.DISABLED -> stringResource(R.string.home_selinux_status_disabled)
        else -> stringResource(R.string.home_selinux_status_unknown)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.capability.details.suPath != null) {
                InfoItem(
                    title = stringResource(R.string.home_su_path),
                    content = state.capability.details.suPath,
                )
            }
            if (env != null) {
                InfoItem(
                    title = stringResource(R.string.home_device_info),
                    content = "${env.brand.replaceFirstChar { it.uppercase() }} ${env.model}",
                )
                InfoItem(
                    title = stringResource(R.string.home_manager_version),
                    content = "${managerVersion.first} (${managerVersion.second})",
                )
                InfoItem(
                    title = stringResource(R.string.home_kernel),
                    content = env.kernelRelease,
                )
                InfoItem(
                    title = stringResource(R.string.home_system_version),
                    content = "${env.androidRelease} (API ${env.androidApi})",
                )
                InfoItem(
                    title = stringResource(R.string.home_fingerprint),
                    content = env.fingerprint,
                )
            }
            InfoItem(
                title = stringResource(R.string.home_selinux_status),
                content = selinuxText,
            )
        }
    }
}

@Composable
private fun InfoItem(title: String, content: String) {
    Column {
        Text(
            text = title,
            style = MiuixTheme.textStyles.body1,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = content,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}
@Composable
private fun HomeStatusCard(
    state: HomeUiState,
    onPrimaryAction: () -> Unit,
    onJailbreak: () -> Unit,
) {
    val colors = homeStatusColors(state.conclusion)
    val showJailbreak = state.conclusion == HomeConclusion.NOT_INSTALLED &&
        state.environment?.selinuxStatus == HomeSelinuxStatus.PERMISSIVE

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = colors,
        insideMargin = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = state.conclusion.icon(),
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(state.conclusion.titleRes()),
                    style = MiuixTheme.textStyles.title3,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(state.conclusion.summaryRes()),
                    style = MiuixTheme.textStyles.body2,
                    color = LocalContentColor.current.copy(alpha = 0.74f),
                )
            }
        }

        if (state.primaryAction != HomePrimaryAction.NONE) {
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(
                    text = stringResource(state.primaryAction.labelRes()),
                    style = MiuixTheme.textStyles.button,
                )
            }
        }

        if (showJailbreak) {
            Spacer(Modifier.height(8.dp))
            TextButton(
                text = stringResource(R.string.jailbreak),
                onClick = onJailbreak,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DeviceIdentityCard(
    environment: HomeDeviceEnvironment,
    density: HomeDeviceDensity,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = MiuixIcons.Home,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.home_device_info),
                style = MiuixTheme.textStyles.subtitle,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = environment.displayName(),
            style = MiuixTheme.textStyles.title4,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = environment.androidVersion(),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = environment.kernelRelease,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )

        if (density == HomeDeviceDensity.DIAGNOSTIC) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                CompactValue(
                    label = stringResource(R.string.home_kmi),
                    value = environment.kmi ?: stringResource(R.string.home_layer_unknown),
                    modifier = Modifier.weight(1f),
                )
                CompactValue(
                    label = stringResource(R.string.home_abi),
                    value = environment.primaryAbi.ifBlank {
                        stringResource(R.string.home_layer_unknown)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CompactValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = value,
            style = MiuixTheme.textStyles.body2,
        )
    }
}

@Composable
private fun UpdateAvailableCard(
    update: HomeUpdateState.Available,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.secondaryContainer,
            contentColor = MiuixTheme.colorScheme.onSecondaryContainer,
        ),
        insideMargin = PaddingValues(16.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MiuixIcons.Update,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.home_update_available_title,
                        update.versionCode,
                    ),
                    style = MiuixTheme.textStyles.subtitle,
                )
                Text(
                    text = stringResource(R.string.home_update_available_summary),
                    style = MiuixTheme.textStyles.body2,
                    color = LocalContentColor.current.copy(alpha = 0.74f),
                )
            }
        }
    }
}

@Composable
private fun RuntimeStackCard(state: HomeUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
    ) {
        Text(
            text = stringResource(R.string.home_runtime_stack),
            style = MiuixTheme.textStyles.subtitle,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(14.dp))
        RuntimeLayerRow(
            icon = MiuixIcons.Layers,
            title = stringResource(R.string.kernel_patch),
            state = state.capability.kernelPatch,
        )
        Spacer(Modifier.height(14.dp))
        RuntimeLayerRow(
            icon = MiuixIcons.GridView,
            title = stringResource(R.string.android_patch),
            state = state.capability.androidPatch,
        )
    }
}

@Composable
private fun RuntimeLayerRow(
    icon: ImageVector,
    title: String,
    state: RootLayerState,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = when (state) {
                RootLayerState.AVAILABLE -> MiuixTheme.colorScheme.primary
                RootLayerState.NEED_UPDATE,
                RootLayerState.NEED_REBOOT,
                -> MiuixTheme.colorScheme.secondaryVariant

                RootLayerState.ERROR,
                RootLayerState.BLOCKED,
                -> MiuixTheme.colorScheme.error

                else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
            },
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.body1,
        )
        Text(
            text = stringResource(state.labelRes()),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun AdvancedDetailsCard(
    state: HomeUiState,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onRemoveAndroidPatch: () -> Unit,
    onUninstallAll: () -> Unit,
) {
    val details = state.capability.details
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    role = Role.Button,
                    onClick = { onExpandedChange(!expanded) },
                )
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MiuixIcons.Info,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.home_advanced_details),
                modifier = Modifier.weight(1f),
                style = MiuixTheme.textStyles.body1,
            )
            Icon(
                imageVector = if (expanded) MiuixIcons.ExpandLess else MiuixIcons.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DetailRow(
                    label = stringResource(R.string.home_root_mode),
                    value = stringResource(state.rootModeLabelRes()),
                )
                DetailRow(
                    label = stringResource(R.string.home_selinux_status),
                    value = stringResource(
                        state.environment?.selinuxStatus?.labelRes()
                            ?: R.string.home_selinux_status_unknown
                    ),
                )
                DetailRow(
                    label = stringResource(R.string.home_su_path),
                    value = when (details.suPathState) {
                        RootDetailState.AVAILABLE -> details.suPath
                            ?: stringResource(R.string.home_layer_unknown)

                        RootDetailState.ERROR -> stringResource(R.string.home_layer_error)
                        RootDetailState.UNAVAILABLE -> stringResource(R.string.home_layer_unavailable)
                        RootDetailState.UNKNOWN -> stringResource(R.string.home_layer_unknown)
                    },
                )
                if (details.androidPatchVersionState != RootDetailState.UNKNOWN) {
                    DetailRow(
                        label = stringResource(R.string.home_apatch_version),
                        value = when (details.androidPatchVersionState) {
                            RootDetailState.AVAILABLE -> details.androidPatchVersion?.toString()
                                ?: stringResource(R.string.home_layer_unknown)

                            RootDetailState.ERROR -> stringResource(R.string.home_layer_error)
                            RootDetailState.UNAVAILABLE ->
                                stringResource(R.string.home_layer_unavailable)

                            RootDetailState.UNKNOWN -> stringResource(R.string.home_layer_unknown)
                        },
                    )
                }
                state.environment?.let { environment ->
                    DetailRow(
                        label = stringResource(R.string.home_manager_version),
                        value = "${environment.managerVersionName} (${environment.managerVersionCode})",
                    )
                    DetailRow(
                        label = stringResource(R.string.home_fingerprint),
                        value = environment.fingerprint,
                    )
                }

                UpdateCheckRow(
                    update = state.update,
                    onClick = onCheckUpdates,
                )

                if (state.canShowSecurityActions()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.home_security_actions),
                        style = MiuixTheme.textStyles.subtitle,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    if (state.canRemoveAndroidPatch()) {
                        TextButton(
                            text = stringResource(R.string.home_remove_android_patch),
                            onClick = onRemoveAndroidPatch,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColors(
                                color = MiuixTheme.colorScheme.surfaceContainerHigh,
                            ),
                        )
                    }
                    TextButton(
                        text = stringResource(R.string.home_dialog_uninstall_all),
                        onClick = onUninstallAll,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColors(
                            color = MiuixTheme.colorScheme.errorContainer,
                            textColor = MiuixTheme.colorScheme.onErrorContainer,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateCheckRow(
    update: HomeUpdateState,
    onClick: () -> Unit,
) {
    val label = when (update) {
        HomeUpdateState.Checking -> stringResource(R.string.home_update_checking)
        HomeUpdateState.Failed -> stringResource(R.string.home_update_failed)
        HomeUpdateState.UpToDate -> stringResource(R.string.home_update_up_to_date)
        HomeUpdateState.Disabled -> stringResource(R.string.home_update_check)
        HomeUpdateState.Idle,
        is HomeUpdateState.Available,
        -> stringResource(R.string.home_update_check)
    }
    TextButton(
        text = label,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        enabled = update !is HomeUpdateState.Checking,
        colors = ButtonDefaults.textButtonColors(
            color = MiuixTheme.colorScheme.surfaceContainerHigh,
        ),
    )
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MiuixTheme.textStyles.body2,
        )
    }
}

@Composable
private fun LearnMoreCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = MiuixIcons.Help,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_learn_apatch),
                    style = MiuixTheme.textStyles.body1,
                )
                Text(
                    text = stringResource(R.string.home_click_to_learn_apatch),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun UninstallDialog(
    show: Boolean,
    state: HomeUiState,
    onDismiss: () -> Unit,
    onRemoveAndroidPatch: () -> Unit,
    onUninstallAll: () -> Unit,
) {
    val hasRoot = state.capability.rootAccess == RootAccessProbeState.AVAILABLE
    val canRemoveAndroidPatch = state.canRemoveAndroidPatch()
    val canUninstallAll = state.canUninstallKernelPatch()

    // An option that cannot run is left out rather than shown greyed: the two rows are the whole
    // of the choice, and one that does nothing says less than its absence does.
    val options = buildList {
        if (canRemoveAndroidPatch) {
            add(
                UninstallOption(
                    icon = MiuixIcons.Remove,
                    title = R.string.home_dialog_uninstall_ap_only,
                    onClick = onRemoveAndroidPatch,
                ),
            )
        }
        if (canUninstallAll) {
            add(
                UninstallOption(
                    icon = MiuixIcons.Delete,
                    title = R.string.home_dialog_uninstall_all,
                    onClick = onUninstallAll,
                ),
            )
        }
    }

    WindowDialog(
        show = show,
        insideMargin = DpSize(0.dp, 0.dp),
        onDismissRequest = onDismiss,
        content = {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 12.dp),
                text = stringResource(R.string.home_dialog_uninstall_title),
                fontSize = MiuixTheme.textStyles.title4.fontSize,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = MiuixTheme.colorScheme.onSurface,
            )

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                if (options.isNotEmpty()) {
                    Card {
                        Column {
                            options.forEach { option ->
                                ArrowPreference(
                                    title = stringResource(option.title),
                                    onClick = option.onClick,
                                    startAction = {
                                        Icon(
                                            imageVector = option.icon,
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 12.dp),
                                            tint = MiuixTheme.colorScheme.primary,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }

                Text(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    text = stringResource(
                        when {
                            !hasRoot -> R.string.home_root_access_missing_summary
                            options.isEmpty() -> R.string.home_uninstall_unavailable
                            else -> R.string.home_dialog_uninstall_message
                        },
                    ),
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )

                TextButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 24.dp),
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                )
            }
        },
    )
}

private class UninstallOption(
    val icon: ImageVector,
    @StringRes val title: Int,
    val onClick: () -> Unit,
)

@Composable
private fun KpRebootConfirmationDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = stringResource(R.string.reboot),
        summary = stringResource(R.string.home_kp_reboot_confirm),
        onDismissRequest = onDismiss,
    ) {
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
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.error,
                    contentColor = MiuixTheme.colorScheme.onError,
                ),
            ) {
                Text(stringResource(R.string.reboot))
            }
        }
    }
}

@Composable
private fun RebootConfirmationDialog(
    show: Boolean,
    download: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = stringResource(
            if (download) R.string.reboot_download else R.string.reboot_edl
        ),
        summary = stringResource(
            if (download) R.string.reboot_download_confirm else R.string.reboot_edl_confirm
        ),
        onDismissRequest = onDismiss,
    ) {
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
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.error,
                    contentColor = MiuixTheme.colorScheme.onError,
                ),
            ) {
                Text(stringResource(R.string.reboot))
            }
        }
    }
}

@Composable
private fun homeStatusColors(conclusion: HomeConclusion): CardColors = when (conclusion) {
    HomeConclusion.FULL_APATCH -> CardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.primaryContainer,
        contentColor = MiuixTheme.colorScheme.onPrimaryContainer,
    )

    HomeConclusion.CHECK_FAILED -> CardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.errorContainer,
        contentColor = MiuixTheme.colorScheme.onErrorContainer,
    )

    HomeConclusion.NEED_UPDATE,
    HomeConclusion.NEED_REBOOT,
    -> CardDefaults.defaultColors(
        color = MiuixTheme.colorScheme.secondaryContainer,
        contentColor = MiuixTheme.colorScheme.onSecondaryContainer,
    )

    else -> CardDefaults.defaultColors()
}

private fun HomeConclusion.icon(): ImageVector = when (this) {
    HomeConclusion.CHECKING -> MiuixIcons.Refresh
    HomeConclusion.CHECK_FAILED -> MiuixIcons.Info
    HomeConclusion.NOT_INSTALLED -> MiuixIcons.Lock
    HomeConclusion.KERNEL_PATCH_ONLY -> MiuixIcons.Layers
    HomeConclusion.FULL_APATCH -> MiuixIcons.Ok
    HomeConclusion.NEED_UPDATE -> MiuixIcons.Update
    HomeConclusion.NEED_REBOOT -> MiuixIcons.Reset
    HomeConclusion.BUSY -> MiuixIcons.Refresh
    HomeConclusion.JAILBREAK -> MiuixIcons.Unlock
    HomeConclusion.UNKNOWN -> MiuixIcons.Help
}

/**
 * The versions a pending update would move, read once per state.
 *
 * Reading the kernel patch version goes through the root supercall, so it is only asked for when a
 * layer is actually behind and something is going to print it.
 */
@Composable
private fun rememberUpdateVersions(
    state: HomeUiState,
    updateLayer: HomeUpdateLayer?,
    managerVersionCode: Long,
): Pair<String, String>? = remember(state.conclusion, updateLayer) {
    // Each layer is read on its own: the kernel patch version goes through the root supercall, so it
    // is only asked for when the kernel patch is the layer a caller is about to print.
    when (updateLayer) {
        HomeUpdateLayer.KERNEL_PATCH -> resolveUpdateVersions(
            layer = HomeUpdateLayer.KERNEL_PATCH,
            installedKernelPatch = Version.installedKPVString(),
            builtKernelPatch = Version.buildKPVString(),
            installedSystemPatch = "",
            managerVersionCode = managerVersionCode,
        )

        HomeUpdateLayer.ANDROID_PATCH -> resolveUpdateVersions(
            layer = HomeUpdateLayer.ANDROID_PATCH,
            installedKernelPatch = "",
            builtKernelPatch = "",
            installedSystemPatch = state.capability.details.androidPatchVersion?.toString()
                ?: Version.installedApdVString,
            managerVersionCode = managerVersionCode,
        )

        null -> null
    }
}

@StringRes
private fun HomeUpdateLayer.labelRes(): Int = when (this) {
    HomeUpdateLayer.KERNEL_PATCH -> R.string.kernel_patch
    HomeUpdateLayer.ANDROID_PATCH -> R.string.android_patch
}

@StringRes
private fun HomeConclusion.titleRes(): Int = when (this) {
    HomeConclusion.CHECKING -> R.string.home_status_checking
    HomeConclusion.CHECK_FAILED -> R.string.home_status_check_failed
    HomeConclusion.NOT_INSTALLED -> R.string.home_status_not_installed
    HomeConclusion.KERNEL_PATCH_ONLY -> R.string.home_status_kpatch_only
    HomeConclusion.FULL_APATCH -> R.string.home_status_full
    HomeConclusion.NEED_UPDATE -> R.string.home_status_need_update
    HomeConclusion.NEED_REBOOT -> R.string.home_status_need_reboot
    HomeConclusion.BUSY -> R.string.home_status_busy
    HomeConclusion.JAILBREAK -> R.string.home_status_jailbreak
    HomeConclusion.UNKNOWN -> R.string.home_status_unknown
}

@StringRes
private fun HomeConclusion.summaryRes(): Int = when (this) {
    HomeConclusion.CHECKING -> R.string.home_status_checking_summary
    HomeConclusion.CHECK_FAILED -> R.string.home_status_check_failed_summary
    HomeConclusion.NOT_INSTALLED -> R.string.home_status_not_installed_summary
    HomeConclusion.KERNEL_PATCH_ONLY -> R.string.home_status_kpatch_only_summary
    HomeConclusion.FULL_APATCH -> R.string.home_status_full_summary
    HomeConclusion.NEED_UPDATE -> R.string.home_status_need_update_summary
    HomeConclusion.NEED_REBOOT -> R.string.home_status_need_reboot_summary
    HomeConclusion.BUSY -> R.string.home_status_busy_summary
    HomeConclusion.JAILBREAK -> R.string.home_status_jailbreak_summary
    HomeConclusion.UNKNOWN -> R.string.home_status_unknown_summary
}

@StringRes
private fun HomePrimaryAction.labelRes(): Int = when (this) {
    HomePrimaryAction.NONE -> R.string.home_advanced_details
    HomePrimaryAction.RETRY_CHECK -> R.string.home_action_retry
                    HomePrimaryAction.INSTALL_KERNEL_PATCH -> R.string.home_install_kernel_patch
    HomePrimaryAction.UPDATE_KERNEL_PATCH -> R.string.home_update_kernel_patch
    HomePrimaryAction.INSTALL_APATCH -> R.string.home_install_android_patch
    HomePrimaryAction.UPDATE_APATCH -> R.string.home_update_android_patch
    HomePrimaryAction.REBOOT -> R.string.home_ap_cando_reboot
    HomePrimaryAction.SOFT_REBOOT -> R.string.reboot_soft
}

@StringRes
private fun RootLayerState.labelRes(): Int = when (this) {
    RootLayerState.UNKNOWN -> R.string.home_layer_unknown
    RootLayerState.CHECKING -> R.string.home_layer_checking
    RootLayerState.UNAVAILABLE -> R.string.home_layer_unavailable
    RootLayerState.AVAILABLE -> R.string.home_layer_ready
    RootLayerState.NEED_UPDATE -> R.string.home_layer_need_update
    RootLayerState.NEED_REBOOT -> R.string.home_layer_need_reboot
    RootLayerState.BUSY -> R.string.home_layer_busy
    RootLayerState.ERROR -> R.string.home_layer_error
    RootLayerState.BLOCKED -> R.string.home_layer_blocked
}

@StringRes
private fun HomeSelinuxStatus.labelRes(): Int = when (this) {
    HomeSelinuxStatus.UNKNOWN -> R.string.home_selinux_status_unknown
    HomeSelinuxStatus.ENFORCING -> R.string.home_selinux_status_enforcing
    HomeSelinuxStatus.PERMISSIVE -> R.string.home_selinux_status_permissive
    HomeSelinuxStatus.DISABLED -> R.string.home_selinux_status_disabled
}

private fun HomeUiState.rootModeLabelRes(): Int = when {
    environment?.jailbreakActive == true || capability.mode == RootMode.JAILBREAK ->
        R.string.home_mode_jailbreak

    capability.mode == RootMode.NONE -> R.string.home_mode_none
    capability.mode == RootMode.KERNEL_PATCH_ONLY -> R.string.home_mode_kpatch_only
    capability.mode == RootMode.FULL_APATCH -> R.string.home_mode_full
    else -> R.string.home_mode_unknown
}

private fun HomeUiState.canRemoveAndroidPatch(): Boolean = when (capability.androidPatch) {
    RootLayerState.AVAILABLE,
    RootLayerState.NEED_UPDATE,
    -> true

    else -> false
}

private fun HomeUiState.canShowSecurityActions(): Boolean = when (capability.kernelPatch) {
    RootLayerState.AVAILABLE,
    RootLayerState.NEED_UPDATE,
    RootLayerState.NEED_REBOOT,
    -> true

    else -> false
}
