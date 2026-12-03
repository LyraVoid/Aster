package me.bmax.apatch.ui.viewmodel

import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import me.bmax.apatch.APApplication
import me.bmax.apatch.Natives
import me.bmax.apatch.apApp
import me.bmax.apatch.ui.kernelmodule.findKpmUpdate
import me.bmax.apatch.ui.repo.ModuleRepoDefaults
import me.bmax.apatch.ui.repo.ModuleRepoPreferences
import me.bmax.apatch.ui.repo.ModuleSource
import me.bmax.apatch.ui.repo.OnlineModule
import me.bmax.apatch.ui.repo.parseOfficialModules
import me.bmax.apatch.util.FolkApiClient
import me.bmax.apatch.util.HanziToPinyin
import me.bmax.apatch.util.rootShellForResult
import org.ini4j.Ini
import java.io.StringReader
import java.text.Collator
import java.util.Locale

private const val TAG = "KPModuleViewModel"

/** Keep filesystem paths safe: no separators, shell metacharacters or traversal. */
fun safeKpmModuleId(name: String): String = name.trim()
    .replace(Regex("[^A-Za-z0-9._-]"), "_")
    .trim('.', '_', '-')
    .take(64)
    .ifEmpty { "kpm" }

private fun parseKpmInfo(raw: String, fallbackId: String = ""): KPModel.KPMInfo? = runCatching {
    val section = Ini(StringReader(raw))["kpm"] ?: return null
    val name = section["name"]?.toString()?.trim().orEmpty().ifEmpty { fallbackId }
    KPModel.KPMInfo(
        KPModel.ExtraType.KPM, name, section["load_event"]?.toString().orEmpty(),
        section["args"]?.toString().orEmpty(), section["version"]?.toString().orEmpty(),
        section["license"]?.toString().orEmpty(), section["author"]?.toString().orEmpty(),
        section["description"]?.toString().orEmpty(), safeKpmModuleId(name),
        section["load_source"]?.toString().orEmpty()
    )
}.getOrNull()

private fun parseKernelKpmInfo(raw: String, fallbackName: String): KPModel.KPMInfo? {
    val lines = raw.split('\n')
    if (lines.none { it.startsWith("name=") }) return null
    fun value(key: String) = lines.firstOrNull { it.startsWith("$key=") }
        ?.removePrefix("$key=") ?: ""
    val name = value("name").ifBlank { fallbackName }
    return KPModel.KPMInfo(
        KPModel.ExtraType.KPM,
        name,
        value("load_event"),
        value("args"),
        value("version"),
        value("license"),
        value("author"),
        value("description"),
        safeKpmModuleId(fallbackName),
        value("load_source")
    )
}

class KPModuleViewModel : ViewModel() {
    companion object {
        private var modules by mutableStateOf<List<KPModel.KPMInfo>>(emptyList())
        private var cachedLoadFailed by mutableStateOf(false)
    }

    var search by mutableStateOf("")
    var isRefreshing by mutableStateOf(false)
        private set
    internal var updates by mutableStateOf<Map<String, OnlineModule>>(emptyMap())
        private set
    private var updateCheck: Job? = null
    private var listRefresh: Job? = null

    val moduleList by derivedStateOf {
        val comparator = compareBy(Collator.getInstance(Locale.getDefault()), KPModel.KPMInfo::name)
        modules.filter {
            it.name.contains(search, true) || it.moduleId.contains(search, true) ||
                it.pinyin.contains(search, true)
        }.sortedWith(comparator)
    }

    val hasLoadError: Boolean
        get() = cachedLoadFailed

    fun updateModuleDisabled(moduleId: String, disabled: Boolean) {
        modules = modules.map { module ->
            if (module.moduleId == moduleId) module.copy(disabled = disabled) else module
        }
    }

    fun fetchModuleList() {
        val previous = listRefresh
        listRefresh = viewModelScope.launch {
            previous?.join()
            withContext(Dispatchers.IO) { refreshModules() }
        }
    }

    private fun refreshModules() {
        isRefreshing = true
        cachedLoadFailed = false
        val start = SystemClock.elapsedRealtime()
        try {
            runCatching {
                val result = linkedMapOf<String, KPModel.KPMInfo>()
                val storedVersions = mutableMapOf<String, String>()
                val names = if (Natives.kernelPatchModuleNum() > 0) {
                    Natives.kernelPatchModuleList()
                } else {
                    ""
                }
                val loadedIds = names.split('\n')
                    .map(String::trim)
                    .filter(String::isNotBlank)
                    .toSet()
                names.split('\n').filter(String::isNotBlank).forEach { kernelName ->
                    val lines = Natives.kernelPatchModuleInfo(kernelName).split('\n')
                    val info = KPModel.KPMInfo(
                        KPModel.ExtraType.KPM,
                        lines.firstOrNull { it.startsWith("name=") }?.removePrefix("name=") ?: kernelName,
                        lines.firstOrNull { it.startsWith("load_event=") }?.removePrefix("load_event=") ?: "",
                        lines.firstOrNull { it.startsWith("args=") }?.removePrefix("args=") ?: "",
                        lines.firstOrNull { it.startsWith("version=") }?.removePrefix("version=") ?: "",
                        lines.firstOrNull { it.startsWith("license=") }?.removePrefix("license=") ?: "",
                        lines.firstOrNull { it.startsWith("author=") }?.removePrefix("author=") ?: "",
                        lines.firstOrNull { it.startsWith("description=") }?.removePrefix("description=") ?: "",
                        safeKpmModuleId(kernelName),
                        lines.firstOrNull { it.startsWith("load_source=") }?.removePrefix("load_source=") ?: ""
                    )
                    // load_source=file only describes where this instance was loaded from.
                    // It does not mean the KPM belongs to APatch's persistent install store.
                    // The installed flag is set only when the directory scan below finds
                    // /data/adb/ap/kpm/<id>/<id>.kpm.
                    result[info.moduleId] = info.copy(
                        installed = false,
                        disabled = false,
                        loaded = true,
                        pinyin = HanziToPinyin.getInstance().toPinyinString(info.name) ?: "",
                    )
                }
                val dirs = rootShellForResult("find ${APApplication.KPMS_DIR} -mindepth 1 -maxdepth 1 -type d -print").out
                dirs.map { it.trim().substringAfterLast('/') }.filter(String::isNotBlank).forEach { id ->
                    if (safeKpmModuleId(id) != id) return@forEach
                    val file = "${APApplication.KPMS_DIR}$id/$id.kpm"
                    val parsed = rootShellForResult("${APApplication.APATCH_FOLDER}bin/kptools -l -M '$file'")
                        .out.joinToString("\n").let { parseKpmInfo(it, id) } ?: return@forEach
                    storedVersions[id] = parsed.version
                    val key = safeKpmModuleId(id)
                    val old = result[key]
                    // Refresh the same live metadata exposed by `truncate su module info <name>`.
                    val live = if (id in loadedIds) {
                        parseKernelKpmInfo(Natives.kernelPatchModuleInfo(id), id)
                    } else {
                        null
                    }
                    val current = live ?: old
                    val disabled = rootShellForResult("[ -e '${APApplication.KPMS_DIR}$id/disable' ]").isSuccess
                    result[key] = current?.copy(
                        moduleId = id,
                        installed = true,
                        disabled = disabled,
                        loaded = live != null,
                        version = current.version.ifBlank { parsed.version },
                        license = current.license.ifBlank { parsed.license },
                        author = current.author.ifBlank { parsed.author },
                        description = current.description.ifBlank { parsed.description },
                        pinyin = HanziToPinyin.getInstance()
                            .toPinyinString(current.name) ?: "",
                    ) ?: parsed.copy(
                        moduleId = id,
                        installed = true,
                        disabled = disabled,
                        loaded = false,
                        loadSource = "",
                        pinyin = HanziToPinyin.getInstance()
                            .toPinyinString(parsed.name) ?: "",
                    )
                }
                val current = result.values.toList()
                modules = current
                checkUpdates(current, storedVersions)
            }.onFailure {
                Log.e(TAG, "fetchModuleList", it)
                cachedLoadFailed = true
            }
        } finally {
            isRefreshing = false
        }
        Log.i(TAG, "load cost: ${SystemClock.elapsedRealtime() - start}, modules: ${modules.size}")
    }

    private fun checkUpdates(current: List<KPModel.KPMInfo>, storedVersions: Map<String, String>) {
        updateCheck?.cancel()
        updates = emptyMap()
        if (storedVersions.isEmpty()) return
        val source = ModuleRepoPreferences.source(forKernelModules = true)
        val url = if (source == ModuleSource.Custom) {
            ModuleRepoPreferences.repositoryUrl(forKernelModules = true).ifBlank { return }
        } else ModuleRepoDefaults.KernelModulesUrl
        updateCheck = viewModelScope.launch(Dispatchers.IO) {
            val language = if (apApp.resources.configuration.locales[0].language == "zh") "zh" else "en"
            val indexUrl = url.toUri().buildUpon().appendQueryParameter("lang", language).appendQueryParameter("token", "").build().toString()
            val json = FolkApiClient.fetchJson(indexUrl, maxRetries = 0).getOrNull() ?: return@launch
            val index = runCatching { parseOfficialModules(json, language) }.getOrNull() ?: return@launch
            ensureActive()
            updates = current.mapNotNull { module ->
                if (module.loadSource == "embedded") return@mapNotNull null
                val stored = storedVersions[module.moduleId] ?: return@mapNotNull null
                findKpmUpdate(module.moduleId, stored, index)?.let { module.moduleId to it }
            }.toMap()
        }
    }
}
