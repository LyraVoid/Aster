package me.bmax.apatch.ui.screen

import me.bmax.apatch.ui.shell.LocalMainPagerState
import android.app.Activity.RESULT_OK
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.util.Patterns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ramcosta.composedestinations.generated.destinations.HomeScreenDestination
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ExecuteAPMActionScreenDestination
import com.ramcosta.composedestinations.generated.destinations.InstallScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OnlineModuleScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.ui.WebUIActivity
import me.bmax.apatch.ui.component.ConfirmResult
import me.bmax.apatch.ui.component.MissingLayerNotice
import me.bmax.apatch.ui.component.rememberLoadingDialog
import me.bmax.apatch.ui.component.rememberWindowConfirmDialog
import me.bmax.apatch.ui.install.rememberModuleInstallConfirm
import me.bmax.apatch.ui.module.APModuleContentState
import me.bmax.apatch.ui.module.ModuleMountWarning
import me.bmax.apatch.ui.module.ModuleSortGroup
import me.bmax.apatch.ui.module.ModuleSortPriorityGroups
import me.bmax.apatch.ui.module.resolveAPModuleContentState
import me.bmax.apatch.ui.module.shouldScrollToTopAfterModuleLoad
import me.bmax.apatch.ui.viewmodel.APModuleViewModel
import me.bmax.apatch.ui.shell.LocalAsterCapabilities
import me.bmax.apatch.ui.shell.LocalFloatingNavigationInset
import me.bmax.apatch.ui.theme.miuixBackdropLayer
import me.bmax.apatch.ui.theme.miuixBarColor
import me.bmax.apatch.ui.theme.miuixBlur
import me.bmax.apatch.ui.theme.rememberMiuixBackdrop
import me.bmax.apatch.util.DownloadListener
import me.bmax.apatch.util.ModuleShortcut
import me.bmax.apatch.util.download
import me.bmax.apatch.util.isJailbreakMode
import me.bmax.apatch.util.reboot
import me.bmax.apatch.util.toggleModule
import me.bmax.apatch.util.ui.LocalSnackbarHost
import me.bmax.apatch.util.undoRemoveModule
import me.bmax.apatch.util.uninstallModule
import okhttp3.Request
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.SearchBarDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Destination<RootGraph>
@Composable
fun APModuleScreen(navigator: DestinationsNavigator) {
    val snackBarHost = LocalSnackbarHost.current
    val context = LocalContext.current
    val capabilities = LocalAsterCapabilities.current
    val mainPagerState = LocalMainPagerState.current
    if (!capabilities.kernelPatchReady) {
        MissingLayerNotice(
            title = stringResource(R.string.su_kernel_patch_required_title),
            description = stringResource(R.string.capability_kernel_patch_required_desc),
            onBackToHome = {
                if (mainPagerState != null) mainPagerState.animateToPage(0)
                else navigator.navigate(HomeScreenDestination)
            },
        )
        return
    }
    if (!capabilities.androidPatchReady) {
        MissingLayerNotice(
            title = stringResource(R.string.apm_not_installed),
            description = stringResource(R.string.capability_android_patch_required_desc),
            onBackToHome = {
                if (mainPagerState != null) mainPagerState.animateToPage(0)
                else navigator.navigate(HomeScreenDestination)
            },
        )
        return
    }

    val viewModel = viewModel<APModuleViewModel>()
    val modules = viewModel.moduleList
    val installScope = rememberCoroutineScope()
    val installConfirm = rememberModuleInstallConfirm()
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberMiuixBackdrop()
    val moduleListState = rememberLazyListState()
    var lastKnownModuleCount by rememberSaveable { mutableStateOf(-1) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var fabVisible by remember { mutableStateOf(true) }

    LaunchedEffect(moduleListState) {
        var lastIndex = 0
        var lastOffset = 0
        snapshotFlow {
            moduleListState.firstVisibleItemIndex to moduleListState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            fabVisible = !(index > lastIndex || (index == lastIndex && offset > lastOffset))
            lastIndex = index
            lastOffset = offset
        }
    }

    LaunchedEffect(viewModel.totalModuleCount) {
        if (
            shouldScrollToTopAfterModuleLoad(
                previousCount = lastKnownModuleCount,
                currentCount = viewModel.totalModuleCount,
            )
        ) {
            moduleListState.scrollToItem(0)
        }
        lastKnownModuleCount = viewModel.totalModuleCount
    }

    // Read on every visit: a module can be installed from the store, from the picker, or removed
    // by another app, and the list is the only place that shows the result.
    LaunchedEffect(Unit) {
        viewModel.fetchModuleList()
    }

    val webUILauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.fetchModuleList()
    }
    val selectZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult

        Log.i("ModuleScreen", "select zip result: $uri")
        installScope.launch {
            if (installConfirm.ask(uri)) {
                navigator.navigate(InstallScreenDestination(uri, MODULE_TYPE.APM))
            }
        }
    }
    val launchZipPicker = {
        selectZipLauncher.launch(
            Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "application/zip"
            },
        )
    }

    Scaffold(
        topBar = {
            APModuleTopBar(
                searchText = viewModel.search,
                searchExpanded = searchExpanded,
                onSearchTextChange = { viewModel.search = it },
                onSearchExpandedChange = { expanded ->
                    searchExpanded = expanded
                    if (!expanded) {
                        viewModel.search = ""
                    }
                },
                priorities = viewModel.sortPriorities,
                onSortPriorityChange = viewModel::setSortPriorities,
                onOpenStore = { navigator.navigate(OnlineModuleScreenDestination(MODULE_TYPE.APM)) },
                scrollBehavior = scrollBehavior,
                backdrop = backdrop,
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = !viewModel.isMagiskPresent && fabVisible,
                enter = scaleIn(initialScale = 0.6f, animationSpec = spring(0.75f, 420f)) + fadeIn(tween(120)),
                exit = scaleOut(targetScale = 0.9f, animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                    fadeOut(tween(280, easing = LinearOutSlowInEasing)),
            ) {
                FloatingActionButton(
                    modifier = Modifier.padding(bottom = LocalFloatingNavigationInset.current + 16.dp),
                    onClick = launchZipPicker,
                    containerColor = MiuixTheme.colorScheme.primary,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Add,
                        contentDescription = stringResource(R.string.apm_install),
                        tint = MiuixTheme.colorScheme.onPrimary,
                    )
                }
            }
        },
    ) { innerPadding ->
        if (viewModel.isMagiskPresent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.apm_magisk_conflict),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            APModuleList(
                viewModel = viewModel,
                modules = modules,
                listState = moduleListState,
                contentPadding = innerPadding,
                scrollBehavior = scrollBehavior,
                backdrop = backdrop,
                snackBarHost = snackBarHost,
                onInstallModule = {
                    installScope.launch {
                        if (installConfirm.ask(it)) {
                            navigator.navigate(InstallScreenDestination(it, MODULE_TYPE.APM))
                        }
                    }
                },
                onOpenWebUi = { id, name ->
                    webUILauncher.launch(
                        Intent(context, WebUIActivity::class.java)
                            .setData("apatch://webui/$id".toUri())
                            .putExtra("id", id)
                            .putExtra("name", name),
                    )
                },
                onOpenAction = { id ->
                    navigator.navigate(ExecuteAPMActionScreenDestination(id))
                },
            )
        }
    }
}

@Composable
private fun APModuleTopBar(
    searchText: String,
    searchExpanded: Boolean,
    onSearchTextChange: (String) -> Unit,
    onSearchExpandedChange: (Boolean) -> Unit,
    priorities: Set<ModuleSortGroup>,
    onSortPriorityChange: (Set<ModuleSortGroup>) -> Unit,
    onOpenStore: () -> Unit,
    scrollBehavior: ScrollBehavior,
    backdrop: LayerBackdrop?,
) {
    TopAppBar(
        modifier = Modifier.miuixBlur(backdrop, blurRadius = 25f, blendAlpha = 0.8f),
        color = miuixBarColor(backdrop),
        title = stringResource(R.string.apm),
        scrollBehavior = scrollBehavior,
        actions = {
            IconButton(onClick = onOpenStore) {
                Icon(
                    imageVector = MiuixIcons.Download,
                    tint = MiuixTheme.colorScheme.onSurface,
                    contentDescription = stringResource(R.string.online_module_title),
                )
            }
            OverlayIconDropdownMenu(
                entry = DropdownEntry(items = ModuleSortPriorityGroups.map { group ->
                    DropdownItem(
                        text = stringResource(group.label),
                        selected = group in priorities,
                        onClick = {
                            onSortPriorityChange(if (group in priorities) priorities - group else priorities + group)
                        },
                    )
                }),
                collapseOnSelection = false,
            ) {
                Icon(
                    imageVector = MiuixIcons.Sort,
                    contentDescription = stringResource(R.string.apm_sort_priority),
                )
            }
        },
        bottomContent = {
            SearchBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                inputField = {
                    InputField(
                        query = searchText,
                        onQueryChange = onSearchTextChange,
                        onSearch = { onSearchExpandedChange(false) },
                        expanded = searchExpanded,
                        label = stringResource(R.string.search_modules),
                        onExpandedChange = onSearchExpandedChange,
                    )
                },
                expanded = searchExpanded,
                onExpandedChange = onSearchExpandedChange,
                content = {},
            )
        },
    )
}

@Composable
private fun APModuleList(
    viewModel: APModuleViewModel,
    modules: List<APModuleViewModel.ModuleInfo>,
    listState: LazyListState,
    contentPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    backdrop: LayerBackdrop?,
    snackBarHost: SnackbarHostState,
    onInstallModule: (Uri) -> Unit,
    onOpenWebUi: (id: String, name: String) -> Unit,
    onOpenAction: (id: String) -> Unit,
) {
    val failedEnable = stringResource(R.string.apm_failed_to_enable)
    val failedDisable = stringResource(R.string.apm_failed_to_disable)
    val failedUninstall = stringResource(R.string.apm_uninstall_failed)
    val failedUndoUninstall = stringResource(R.string.apm_module_undo_uninstall_failed)
    val successUninstall = stringResource(R.string.apm_uninstall_success)
    val successUndoUninstall = stringResource(R.string.apm_module_undo_uninstall_success)
    val rebootMessage = stringResource(R.string.reboot)
    val rebootToApply = stringResource(R.string.apm_reboot_to_apply)
    val moduleTitle = stringResource(R.string.apm)
    val uninstall = stringResource(R.string.apm_remove)
    val cancel = stringResource(android.R.string.cancel)
    val moduleUninstallConfirm = stringResource(R.string.apm_uninstall_confirm)
    val metaModuleUninstallConfirm = stringResource(R.string.metamodule_uninstall_confirm)
    val updateText = stringResource(R.string.apm_update)
    val changelogText = stringResource(R.string.apm_changelog)
    val downloadingText = stringResource(R.string.apm_downloading)
    val startDownloadingText = stringResource(R.string.apm_start_downloading)
    val moduleMountWarningText = when (viewModel.moduleMountWarning) {
        ModuleMountWarning.NOT_INSTALLED -> stringResource(R.string.module_mount_unavailable)
        ModuleMountWarning.PENDING_REMOVAL -> stringResource(R.string.module_mount_meta_removing)
        ModuleMountWarning.DISABLED -> stringResource(R.string.module_mount_meta_disabled)
        null -> null
    }
    val contentState = resolveAPModuleContentState(
        isRefreshing = viewModel.isRefreshing,
        hasLoadError = viewModel.hasLoadError,
        moduleCount = modules.size,
        isSearching = viewModel.search.isNotBlank(),
    )

    val context = LocalContext.current
    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberWindowConfirmDialog()
    var warningDismissed by rememberSaveable(viewModel.moduleMountWarning) { mutableStateOf(false) }

    suspend fun onModuleUpdate(
        module: APModuleViewModel.ModuleInfo,
        changelogUrl: String,
        downloadUrl: String,
        fileName: String,
    ) {
        val changelog = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                runCatching {
                    if (Patterns.WEB_URL.matcher(changelogUrl).matches()) {
                        apApp.okhttpClient.newCall(
                            Request.Builder().url(changelogUrl).build(),
                        ).execute().use { it.body.string() }
                    } else {
                        changelogUrl
                    }
                }.getOrDefault("")
            }
        }

        if (changelog.isNotEmpty()) {
            val confirmResult = confirmDialog.awaitConfirm(
                changelogText,
                content = changelog,
                markdown = true,
                confirm = updateText,
            )
            if (confirmResult != ConfirmResult.Confirmed) {
                return
            }
        }

        withContext(Dispatchers.Main) {
            Toast.makeText(
                context,
                startDownloadingText.format(module.name),
                Toast.LENGTH_SHORT,
            ).show()
        }

        val downloading = downloadingText.format(module.name)
        withContext(Dispatchers.IO) {
            download(
                context,
                downloadUrl,
                fileName,
                downloading,
                onDownloaded = onInstallModule,
                onDownloading = {
                    launch(Dispatchers.Main) {
                        Toast.makeText(context, downloading, Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }
    }

    suspend fun onModuleUninstall(module: APModuleViewModel.ModuleInfo) {
        val formatter = if (module.metamodule) {
            metaModuleUninstallConfirm
        } else {
            moduleUninstallConfirm
        }
        val confirmResult = confirmDialog.awaitConfirm(
            moduleTitle,
            content = formatter.format(module.name),
            confirm = uninstall,
            dismiss = cancel,
        )
        if (confirmResult != ConfirmResult.Confirmed) {
            return
        }

        val success = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                uninstallModule(module.id)
            }
        }

        if (success) {
            // The module is on its way out: a shortcut left behind would only run a script that is
            // no longer there.
            ModuleShortcut.delete(context, module.id)
            viewModel.fetchModuleList()
        }
        val message = if (success) {
            successUninstall.format(module.name)
        } else {
            failedUninstall.format(module.name)
        }
        val result = snackBarHost.showSnackbar(
            message = message,
            actionLabel = if (success) rebootMessage else null,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
            reboot()
        }
    }

    suspend fun onUndoModuleUninstall(module: APModuleViewModel.ModuleInfo) {
        val success = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                undoRemoveModule(module.id)
            }
        }

        if (success) {
            viewModel.fetchModuleList()
        }
        val message = if (success) {
            successUndoUninstall.format(module.name)
        } else {
            failedUndoUninstall.format(module.name)
        }
        val result = snackBarHost.showSnackbar(
            message = message,
            actionLabel = if (success) rebootMessage else null,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
            reboot()
        }
    }

    val layoutDirection = LocalLayoutDirection.current
    val searchBarMargin = SearchBarDefaults.InsideMargin.width

    PullToRefresh(
        modifier = Modifier.fillMaxSize(),
        isRefreshing = viewModel.isRefreshing,
        onRefresh = viewModel::fetchModuleList,
        contentPadding = contentPadding,
        topAppBarScrollBehavior = scrollBehavior,
        refreshTexts = listOf(
            stringResource(R.string.refresh_pulling),
            stringResource(R.string.refresh_release),
            stringResource(R.string.refresh_refreshing),
            stringResource(R.string.refresh_complete),
        ),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .miuixBackdropLayer(backdrop)
                .overScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding() +
                    LocalFloatingNavigationInset.current + 16.dp,
                start = contentPadding.calculateStartPadding(layoutDirection) + searchBarMargin,
                end = contentPadding.calculateEndPadding(layoutDirection) + searchBarMargin,
            ),
        ) {
            item(key = "module-mount-warning") {
                AnimatedVisibility(
                    visible = moduleMountWarningText != null && !warningDismissed,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Box(Modifier.padding(top = 8.dp)) {
                        ModuleMountWarningCard(
                            text = moduleMountWarningText.orEmpty(),
                            onClosed = { warningDismissed = true },
                        )
                    }
                }
            }

            if (viewModel.hasLoadError && modules.isNotEmpty()) {
                item(key = "load-error") {
                    APModuleLoadErrorCard(onRetry = viewModel::fetchModuleList)
                }
            }

            if (viewModel.search.isNotEmpty()) {
                item(key = "search-count") {
                    Text(
                        text = stringResource(R.string.apm_search_count, modules.size),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            when (contentState) {
                APModuleContentState.LOADING -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!viewModel.isRefreshing) {
                                Text(text = stringResource(R.string.apm_loading), textAlign = TextAlign.Center)
                            }
                        }
                    }
                }

                APModuleContentState.ERROR -> {
                    item(key = "error") {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            APModuleLoadErrorCard(onRetry = viewModel::fetchModuleList)
                        }
                    }
                }

                APModuleContentState.EMPTY,
                APModuleContentState.EMPTY_SEARCH,
                -> {
                    item(key = "empty") {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!viewModel.isRefreshing) {
                                Text(text = stringResource(R.string.apm_empty), textAlign = TextAlign.Center)
                            }
                        }
                    }
                }

                APModuleContentState.CONTENT -> {
                    items(modules, key = { it.id }) { module ->
                        var isChecked by rememberSaveable(
                            module.id,
                            module.enabled,
                            module.remove,
                        ) {
                            mutableStateOf(module.enabled)
                        }
                        val scope = rememberCoroutineScope()

                        APModuleCard(
                            module = module,
                            checked = isChecked,
                            updateAvailable = module.updateInfo != null,
                            onCheckedChange = { checked ->
                                scope.launch {
                                    val success = loadingDialog.withLoading {
                                        withContext(Dispatchers.IO) {
                                            toggleModule(module.id, checked)
                                        }
                                    }
                                    if (success) {
                                        isChecked = checked
                                        viewModel.fetchModuleList()

                                        if (!withContext(Dispatchers.IO) { isJailbreakMode() }) {
                                            val result = snackBarHost.showSnackbar(
                                                message = rebootToApply,
                                                actionLabel = rebootMessage,
                                                duration = SnackbarDuration.Long,
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                reboot()
                                            }
                                        }
                                    } else {
                                        val message = if (isChecked) failedDisable else failedEnable
                                        snackBarHost.showSnackbar(message.format(module.name))
                                    }
                                }
                            },
                            onOpen = {
                                onOpenWebUi(module.id, module.name)
                            },
                            onUpdate = {
                                module.updateInfo?.let { updateInfo ->
                                    scope.launch {
                                        onModuleUpdate(
                                            module,
                                            updateInfo.changelog,
                                            updateInfo.zipUrl,
                                            "${module.name}-${updateInfo.version}.zip",
                                        )
                                    }
                                }
                            },
                            onAction = {
                                onOpenAction(module.id)
                            },
                            onUninstall = {
                                scope.launch { onModuleUninstall(module) }
                            },
                            onUndoUninstall = {
                                scope.launch { onUndoModuleUninstall(module) }
                            },
                        )
                        Spacer(Modifier.height(1.dp))
                    }
                }
            }
        }

        DownloadListener(context, onInstallModule)
    }
}
