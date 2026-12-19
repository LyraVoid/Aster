package me.bmax.apatch.ui.screen

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.KeyEventBlocker
import me.bmax.apatch.util.Downloads
import me.bmax.apatch.util.installModule
import me.bmax.apatch.util.reboot
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.FileDownloads
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties
import java.util.zip.ZipInputStream

enum class MODULE_TYPE {
    KPM, APM
}

@Composable
@Destination<RootGraph>
fun InstallScreen(navigator: DestinationsNavigator, uri: Uri, type: MODULE_TYPE, extraUris: String = "") {
    var text by rememberSaveable { mutableStateOf("") }
    val logContent = remember { StringBuilder() }
    var showRebootAction by rememberSaveable { mutableStateOf(false) }

    val clearScreenSequence = "\u001B[H\u001B[J"

    fun appendOutput(line: String) {
        logContent.append(line).append("\n")
        text = (text + line + "\n").takeLast(100_000)
    }

    fun appendLog(line: String) {
        if (line.startsWith(clearScreenSequence)) { // clear command
            text = ""
            line.removePrefix(clearScreenSequence)
                .takeIf { it.isNotEmpty() }
                ?.let(::appendOutput)
        } else {
            appendOutput(line)
        }
    }

    val context = LocalContext.current
    val snackBarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val logSavedLabel = stringResource(R.string.log_saved)
    val logSaveFailedLabel = stringResource(R.string.log_save_failed)
    // Saving the log is the only thing this screen does that reaches outside the app, so the
    // storage permission below Android 10 is asked for at that tap and not before.
    val withStoragePermission = rememberStoragePermissionForWrite()

    val pendingUris = remember {
        buildList {
            add(uri)
            extraUris.split('\n').filter { it.isNotBlank() }.forEach { add(Uri.parse(it)) }
        }
    }

    LaunchedEffect(Unit) {
        if (text.isNotEmpty()) {
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            pendingUris.forEachIndexed { index, targetUri ->
                if (pendingUris.size > 1) {
                    appendLog("[${index + 1}/${pendingUris.size}] ${targetUri.lastPathSegment.orEmpty()}")
                }
                installModule(targetUri, type, onFinish = { success ->
                    if (success) {
                        scope.launch {
                            showRebootAction = true
                        }
                    }
                }, onStdout = {
                    appendLog(it)
                }, onStderr = {
                    appendLog(it)
                })
            }
        }
    }

    Scaffold(topBar = {
        InstallTopBar(
            onBack = dropUnlessResumed {
                navigator.popBackStack()
            },
            onSave = {
                withStoragePermission {
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            val format = SimpleDateFormat(
                                "yyyy-MM-dd-HH-mm-ss",
                                Locale.getDefault(),
                            )
                            val date = format.format(Date())
                            Downloads.write(
                                context = context,
                                displayName = "Aster_install_${type}_log_${date}.log",
                                mimeType = "text/plain",
                            ) { stream -> stream.write(logContent.toString().toByteArray()) }
                        }
                        snackBarHost.showSnackbar(
                            message = if (saved != null) "$logSavedLabel: $saved"
                            else logSaveFailedLabel,
                        )
                    }
                }
            },
        )
    }, floatingActionButton = {
        if (showRebootAction) {
            InstallRebootAction(
                onClick = {
                    scope.launch(Dispatchers.IO) {
                        reboot()
                    }
                },
            )
        }
    }, snackbarHost = { SnackbarHost(snackBarHost) }) { innerPadding ->
        KeyEventBlocker {
            it.key == Key.VolumeDown || it.key == Key.VolumeUp
        }
        InstallLog(
            text = text,
            scrollState = scrollState,
            contentPadding = innerPadding,
        )
    }

}

@Composable
private fun InstallTopBar(
    onBack: () -> Unit,
    onSave: () -> Unit,
) {
    TopAppBar(
        title = stringResource(R.string.apm_install),
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = MiuixIcons.Back,
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        actions = {
            IconButton(onClick = onSave) {
                Icon(
                    imageVector = MiuixIcons.FileDownloads,
                    contentDescription = stringResource(R.string.save_log),
                )
            }
        },
    )
}

@Composable
private fun InstallRebootAction(onClick: () -> Unit) {
    val reboot = stringResource(R.string.reboot)
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColorsPrimary(),
    ) {
        Icon(
            imageVector = MiuixIcons.Refresh,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MiuixTheme.colorScheme.onPrimary,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = reboot,
            style = MiuixTheme.textStyles.button,
        )
    }
}

@Composable
private fun InstallLog(
    text: String,
    scrollState: ScrollState,
    contentPadding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(scrollState),
    ) {
        LaunchedEffect(text) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
        Text(
            modifier = Modifier.padding(12.dp),
            text = text,
            style = MiuixTheme.textStyles.body2.copy(
                fontFamily = FontFamily.Monospace,
            ),
        )
    }
}

fun isUriAccessible(context: Context, uri: Uri): Boolean {
    if (uri == Uri.EMPTY) return false

    return try {
        context.contentResolver.openInputStream(uri)?.use {} != null
    } catch (e: Exception) {
        Log.e("ModuleInstall", "URI is inaccessible: $uri", e)
        false
    }
}


fun extractModuleId(context: Context, uri: Uri): String? = readModuleProperties(context, uri)?.getProperty("id")

internal fun readModuleProperties(context: Context, uri: Uri): Properties? {
    if (uri == Uri.EMPTY) return null

    return context.contentResolver.openInputStream(uri)?.use(::readModuleProperties)
}

internal fun readModuleProperties(input: java.io.InputStream): Properties? {
    ZipInputStream(input).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: return null
            if (!entry.isDirectory && entry.name == "module.prop") {
                val bytes = ByteArray(64 * 1024 + 1)
                var size = 0
                while (size < bytes.size) {
                    val count = zip.read(bytes, size, bytes.size - size)
                    if (count < 0) break
                    size += count
                }
                if (size == bytes.size) return null
                val text = String(bytes, 0, size, Charsets.UTF_8).removePrefix("\uFEFF")
                return Properties().apply { load(text.reader()) }
            }
        }
    }
}

suspend fun getModuleIdFromUri(context: Context, uri: Uri): String? {
    return withContext(Dispatchers.IO) {
        try {
            if (uri == Uri.EMPTY) {
                return@withContext null
            }
            if (!isUriAccessible(context, uri)) {
                return@withContext null
            }
            extractModuleId(context, uri)
        } catch (_: Exception) {
            null
        }
    }
}
