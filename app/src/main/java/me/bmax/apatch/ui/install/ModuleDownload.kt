package me.bmax.apatch.ui.install

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.util.downloadModule
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.window.WindowDialog
import kotlin.math.roundToInt

internal class ModuleDownload(
    private val launch: (String, String, String, String, suspend (Uri) -> Unit) -> Unit,
) {
    fun start(url: String, name: String, description: String, mimeType: String = "application/zip", onReady: suspend (Uri) -> Unit) {
        launch(url, name, description, mimeType, onReady)
    }
}

@Composable
internal fun rememberModuleDownload(): ModuleDownload {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    var title by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<Float?>(null) }

    WindowDialog(show = title != null, title = title, onDismissRequest = { job?.cancel() }) {
        Column(Modifier.fillMaxWidth()) {
            val percent = progress
            if (percent == null) CircularProgressIndicator() else Text("${(percent * 100).roundToInt()}%")
            TextButton(
                text = stringResource(android.R.string.cancel),
                onClick = { job?.cancel() },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
        }
    }

    return ModuleDownload { url, name, description, mimeType, onReady ->
        if (job?.isActive != true && url.isNotBlank()) {
            title = description
            progress = null
            job = scope.launch {
                val uri = try {
                    downloadModule(context, url, name, description, mimeType) { progress = it }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Toast.makeText(context, R.string.module_download_failed, Toast.LENGTH_SHORT).show()
                    return@launch
                } finally {
                    title = null
                }
                onReady(uri)
            }
        }
    }
}
