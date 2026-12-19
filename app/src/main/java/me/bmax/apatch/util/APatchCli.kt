package me.bmax.apatch.util

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import android.system.Os
import android.util.Log
import com.topjohnwu.superuser.NoShellException
import com.topjohnwu.superuser.CallbackList
import com.topjohnwu.superuser.Shell
import com.topjohnwu.superuser.ShellUtils
import com.topjohnwu.superuser.internal.MainShell
import com.topjohnwu.superuser.io.SuFile
import me.bmax.apatch.APApplication
import me.bmax.apatch.APApplication.Companion.SUPERCMD
import me.bmax.apatch.BuildConfig
import me.bmax.apatch.apApp
import me.bmax.apatch.ui.screen.MODULE_TYPE
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.util.Properties

private const val TAG = "APatchCli"

private fun getKPatchPath(): String {
    return apApp.applicationInfo.nativeLibraryDir + File.separator + "libkpatch.so"
}

class RootShellInitializer : Shell.Initializer() {
    override fun onInit(context: Context, shell: Shell): Boolean {
        shell.newJob().add("export PATH=\$PATH:/system_ext/bin:/vendor/bin").exec()
        return true
    }
}

@JvmOverloads
fun createRootShell(globalMnt: Boolean = false, requireRoot: Boolean = false): Shell {
    Shell.enableVerboseLogging = BuildConfig.DEBUG
    val builder = Shell.Builder.create().setInitializers(RootShellInitializer::class.java)
    val commands = listOf(
        arrayOf(SUPERCMD, APApplication.superKey, "-Z", APApplication.MAGISK_SCONTEXT),
        arrayOf(getKPatchPath(), APApplication.superKey, "su", "-Z", APApplication.MAGISK_SCONTEXT) +
            if (globalMnt) arrayOf("--mount-master") else emptyArray(),
        if (globalMnt) arrayOf("su", "-mm") else arrayOf("su"),
    )
    for (command in commands) {
        try {
            val shell = builder.build(*command)
            if (!requireRoot || (shell.isRoot && shell.isAlive)) return shell
            shell.close()
        } catch (error: Exception) {
            Log.w(TAG, "Root shell attempt failed", error)
        }
    }
    if (requireRoot) throw NoShellException("Root shell is not available")
    return builder.build("sh")
}

private fun clearMainShellRegistration() {
    val clazz = MainShell::class.java
    clazz.getDeclaredField("isInitMain").apply {
        isAccessible = true
        setBoolean(null, false)
        isAccessible = false
    }

    clazz.getDeclaredField("mainShell").apply {
        isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val arr = get(null) as Array<Any?>
        arr[0] = null
        isAccessible = false
    }

    clazz.getDeclaredField("mainBuilder").apply {
        isAccessible = true
        set(null, null)
        isAccessible = false
    }
}

private fun createMainRootShell(): Shell = synchronized(MainShell::class.java) {
    clearMainShellRegistration()

    val builder = Shell.Builder.create()
        .setInitializers(RootShellInitializer::class.java)

    // Register the builder before building. libsu rejects setBuilder() once it
    // has cached a main shell, and a concurrent Shell.get() can otherwise cache
    // its default shell while this custom shell is being built.
    MainShell.setBuilder(builder)

    try {
        builder.build(SUPERCMD, APApplication.superKey, "-Z", APApplication.MAGISK_SCONTEXT)
    } catch (e: Throwable) {
        Log.e(TAG, "su failed: ", e)
        builder.setCommands(getKPatchPath(), APApplication.superKey, "su", "-Z", APApplication.MAGISK_SCONTEXT)
        try {
            builder.build()
        } catch (e: Throwable) {
            Log.e(TAG, "retry kpatch su failed: ", e)
            builder.setCommands("su")
            try {
                builder.build()
            } catch (e: Throwable) {
                Log.e(TAG, "retry su failed: ", e)
                builder.setCommands("sh")
                builder.build()
            }
        }
    }
}

object APatchCli {
    @Volatile
    var SHELL: Shell = createMainRootShell()
    val GLOBAL_MNT_SHELL: Shell = createRootShell(true)

    // Serialized so a reader can never observe the half-reset MainShell (private
    // fields cleared via reflection) between the reset and the SHELL swap.
    @Synchronized
    fun refresh() {
        val tmp = SHELL
        SHELL = createMainRootShell()
        tmp.close()
    }
}

fun getRootShell(globalMnt: Boolean = false): Shell {

    return if (globalMnt) APatchCli.GLOBAL_MNT_SHELL else {
        APatchCli.SHELL
    }
}

inline fun <T> withNewRootShell(
    globalMnt: Boolean = false,
    block: Shell.() -> T
): T {
    return createRootShell(globalMnt).use(block)
}

fun rootAvailable(): Boolean {
    val shell = getRootShell()
    return shell.isRoot
}

fun tryGetRootShell(): Shell {
    Shell.enableVerboseLogging = BuildConfig.DEBUG
    val builder = Shell.Builder.create()
    return try {
        builder.build(
            SUPERCMD, APApplication.superKey, "-Z", APApplication.MAGISK_SCONTEXT
        )
    } catch (e: Throwable) {
        Log.e(TAG, "su failed: ", e)
        return try {
            Log.e(TAG, "retry compat kpatch su")
            builder.build(
                getKPatchPath(), APApplication.superKey, "su", "-Z", APApplication.MAGISK_SCONTEXT
            )
        } catch (e: Throwable) {
            Log.e(TAG, "retry kpatch su failed: ", e)
            return try {
                Log.e(TAG, "retry su: ", e)
                builder.build("su")
            } catch (e: Throwable) {
                Log.e(TAG, "retry su failed: ", e)
                builder.build("sh")
            }
        }
    }
}

fun shellForResult(shell: Shell, vararg cmds: String): Shell.Result {
    val out = ArrayList<String>()
    val err = ArrayList<String>()
    return shell.newJob().add(*cmds).to(out, err).exec()
}

fun rootShellForResult(vararg cmds: String): Shell.Result {
    val out = ArrayList<String>()
    val err = ArrayList<String>()
    return getRootShell().newJob().add(*cmds).to(out, err).exec()
}

fun execApd(args: String, newShell: Boolean = false): Boolean {
    return if (newShell) {
        withNewRootShell {
            ShellUtils.fastCmdResult(this, "${APApplication.APD_PATH} $args")
        }
    } else {
        ShellUtils.fastCmdResult(getRootShell(), "${APApplication.APD_PATH} $args")
    }
}

fun listModules(): String {
    val shell = getRootShell()
    val out =
        shell.newJob().add("${APApplication.APD_PATH} module list").to(ArrayList(), null).exec().out
    return out.joinToString("\n").ifBlank { "[]" }
}

// Devices patched via PATCH_ONLY and flashed manually (e.g. fastboot) never go
// through the patch-completion handoff, so their stock boot backup is still in
// the app-private patch dir. Move it next to apd once root is available;
// idempotent and a no-op when nothing is pending.
fun migrateStockBootBackup() {
    val backup = File(apApp.filesDir.parentFile, "patch/ori.img")
    if (!backup.isFile) {
        return
    }
    withNewRootShell {
        newJob().add(
            "mkdir -p /data/adb/ap && cp /data/user/*/${BuildConfig.APPLICATION_ID}/patch/ori.img /data/adb/ap/ 2>/dev/null && rm -f /data/user/*/${BuildConfig.APPLICATION_ID}/patch/ori.img; true"
        ).exec()
    }
}

data class FolkMountStatus(
    val mode: String,
    val nextProvider: String?,
    val bootProvider: String?,
    val bootResult: String,
    val targetCount: Int?,
    val metamoduleId: String?,
    val metamoduleEnabled: Boolean,
)

internal val FOLK_MOUNT_MODES = listOf("auto", "builtin", "metamodule", "off")

private val folkMountRevision = MutableStateFlow(0)
internal val folkMountChanges = folkMountRevision.asStateFlow()

fun getFolkMountStatus(): FolkMountStatus? {
    val output = getRootShell().newJob()
        .add("${APApplication.APD_PATH} folk-mount status --json")
        .to(ArrayList(), null)
        .exec().out
        .joinToString("\n")
        .trim()
    if (output.isEmpty()) return null
    return runCatching<FolkMountStatus?> {
        val json = org.json.JSONObject(output)
        if (json.optInt("schema_version", 0) != 1) return@runCatching null
        FolkMountStatus(
            mode = json.optString("configured_mode", "auto").ifEmpty { "auto" },
            nextProvider = json.optString("next_provider").takeIf { it.isNotEmpty() },
            bootProvider = json.optString("boot_provider").takeIf { it.isNotEmpty() },
            bootResult = json.optString("boot_result", "unknown").ifEmpty { "unknown" },
            targetCount = if (json.isNull("target_count")) null else json.optInt("target_count"),
            metamoduleId = json.optString("metamodule_id").takeIf { it.isNotEmpty() },
            metamoduleEnabled = json.optBoolean("metamodule_enabled", false),
        )
    }.getOrNull()
}

fun setFolkMountMode(mode: String): Boolean {
    if (mode !in FOLK_MOUNT_MODES) return false
    val success = rootShellForResult(
        "${APApplication.APD_PATH} folk-mount set-mode $mode",
    ).isSuccess
    if (success) folkMountRevision.update { it + 1 }
    return success
}

fun hasMetaModule(): Boolean {
    return getMetaModuleImplement() != "None"
}

fun getMetaModuleImplement(): String {
    try {
        val metaModuleProp = SuFile.open("/data/adb/metamodule/module.prop")
        if (!metaModuleProp.isFile) {
            Log.i(TAG, "Meta module implement: None")
            return "None"
        }

        val prop = Properties()
        val text = metaModuleProp.newInputStream().bufferedReader(Charsets.UTF_8).use { it.readText() }
        prop.load(text.removePrefix("\uFEFF").reader())

        val name = prop.getProperty("name")
        Log.i(TAG, "Meta module implement: $name")
        return name
    } catch (t : Throwable) {
        Log.i(TAG, "Meta module implement: None")
        return "None"
    }
}

fun toggleModule(id: String, enable: Boolean): Boolean {
    val cmd = if (enable) {
        "module enable $id"
    } else {
        "module disable $id"
    }
    val result = execApd(cmd,true)
    Log.i(TAG, "$cmd result: $result")
    return result
}

fun uninstallModule(id: String): Boolean {
    val cmd = "module uninstall $id"
    val result = execApd(cmd,true)
    Log.i(TAG, "uninstall module $id result: $result")
    return result
}

fun undoRemoveModule(id: String): Boolean {
    val cmd = "module undo-uninstall $id"
    val result = execApd(cmd,true)
    Log.i(TAG, "undo-uninstall module $id result: $result")
    return result
}

fun installModule(
    uri: Uri, type: MODULE_TYPE, onFinish: (Boolean) -> Unit, onStdout: (String) -> Unit, onStderr: (String) -> Unit
): Boolean {
    val resolver = apApp.contentResolver
    val file = File(apApp.cacheDir, "module_$type.zip")
    resolver.openInputStream(uri)?.use { input ->
        file.outputStream().use { output ->
            input.copyTo(output)
        }
    } ?: run {
        onFinish(false)
        return false
    }

    val stdoutCallback: CallbackList<String?> = object : CallbackList<String?>() {
        override fun onAddElement(s: String?) {
            onStdout(s ?: "")
        }
    }

    val stderrCallback: CallbackList<String?> = object : CallbackList<String?>() {
        override fun onAddElement(s: String?) {
            onStderr(s ?: "")
        }
    }

    val shell = getRootShell()

    var result = false
    if(type == MODULE_TYPE.APM) {
        val cmd = "${APApplication.APD_PATH} module install ${file.absolutePath}"
        result = shell.newJob().add(cmd).to(stdoutCallback, stderrCallback)
                .exec().isSuccess
    } else {
//            ZipUtils.
    }

    Log.i(TAG, "install $type module $uri result: $result")

    file.delete()

    onFinish(result)
    return result
}

fun runAPModuleAction(
    moduleId: String, onStdout: (String) -> Unit, onStderr: (String) -> Unit
): Boolean {
    val stdoutCallback: CallbackList<String?> = object : CallbackList<String?>() {
        override fun onAddElement(s: String?) {
            onStdout(s ?: "")
        }
    }

    val stderrCallback: CallbackList<String?> = object : CallbackList<String?>() {
        override fun onAddElement(s: String?) {
            onStderr(s ?: "")
        }
    }

    val result = withNewRootShell{ 
        newJob().add("${APApplication.APD_PATH} module action $moduleId")
        .to(stdoutCallback, stderrCallback).exec()
    }
    Log.i(TAG, "APModule runAction result: $result")

    return result.isSuccess
}

fun reboot(reason: String = "") {
    if (reason == "soft_reboot") {
        softReboot()
        return
    }
    if (reason == "recovery") {
        // KEYCODE_POWER = 26, hide incorrect "Factory data reset" message
        getRootShell().newJob().add("/system/bin/input keyevent 26").exec()
    }
    getRootShell().newJob()
        .add("/system/bin/svc power reboot $reason || /system/bin/reboot $reason").exec()
}

/** Soft reboot: restart the Android framework while keeping runtime-loaded modules. */
fun softReboot() {
    getRootShell().newJob().add("${APApplication.APD_PATH} soft-reboot").exec()
}

/**
 * Detect the Kernel Module Interface (KMI) of the running kernel, e.g.
 * `android14-5.15`, from `uname -r` (same parsing as KernelSU).
 */
fun getKmi(): String? {
    val release = runCatching { Os.uname().release }.getOrNull() ?: return null
    val m = Regex("(.* )?(\\d+\\.\\d+)(\\S+)?(android\\d+)(.*)").find(release) ?: return null
    return "${m.groupValues[4]}-${m.groupValues[2]}"
}

/** Asset name of the KernelPatch ko matching this device's kernel (KMI). */
fun jailbreakAssetName(): String? {
    val kmi = getKmi() ?: return null
    return "${kmi}_kernelpatch.ko"
}

/**
 * Running kernel version as a comparable integer, e.g. `4.19` -> 419,
 * `5.10` -> 510, `6.1` -> 601. Returns null if it can't be parsed.
 */
fun getKernelVersionCode(): Int? {
    val release = runCatching { Os.uname().release }.getOrNull() ?: return null
    val m = Regex("^(\\d+)\\.(\\d+)").find(release) ?: return null
    val major = m.groupValues[1].toIntOrNull() ?: return null
    val minor = m.groupValues[2].toIntOrNull() ?: return null
    return major * 100 + minor
}

/** Whether the running kernel is a GKI kernel (i.e. exposes `android<N>` in uname). */
fun isGkiKernel(): Boolean = getKmi() != null

/** Extract the bundled kernelpatch.ko for this device's kernel to the app files dir. */
fun extractJailbreakKo(): File? {
    val name = jailbreakAssetName() ?: return null
    val file = File(apApp.filesDir, "kernelpatch.ko")
    return runCatching {
        apApp.assets.open(name).use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        file
    }.getOrNull()
}

/**
 * Install jailbreak mode: extract the bundled kernelpatch.ko for this kernel to
 * the app files dir (no root needed), then trigger the magica chain via the
 * isolated app-zygote service. The apd then escalates to full root through adb
 * and runs `late-load` (loads the module, applies Magisk policy, marks jailbreak).
 */
fun installJailbreak(): Boolean {
    val ko = extractJailbreakKo() ?: return false
    if (!ko.exists() || ko.length() == 0L) {
        Log.e(TAG, "extracted jailbreak ko is missing or empty")
        return false
    }
    return try {
        val intent = Intent(apApp, me.bmax.apatch.magica.MagicaService::class.java)
        apApp.startService(intent)
        Log.i(TAG, "MagicaService started for jailbreak")
        true
    } catch (e: Throwable) {
        Log.e(TAG, "start MagicaService failed: $e")
        false
    }
}

/** Whether the SELinux mode is permissive (getenforce), the prerequisite for jailbreak. */
fun isSELinuxPermissive(): Boolean {
    Shell.Builder.create().build("sh").use { shell ->
        val out = ArrayList<String>()
        val result = shell.newJob().add("getenforce").to(out, ArrayList()).exec()
        return result.isSuccess &&
            out.firstOrNull()?.trim()?.equals("Permissive", ignoreCase = true) == true
    }
}

/** The current SELinux mode as the root shell sees it. */
fun getSELinuxMode(): String {
    val result = rootShellForResult("getenforce")
    if (!result.isSuccess) {
        return "Unknown"
    }
    return when (result.out.firstOrNull()?.trim()?.uppercase()) {
        "ENFORCING" -> "Enforcing"
        "PERMISSIVE" -> "Permissive"
        else -> "Unknown"
    }
}

/** Switch SELinux enforcement through the root shell. */
fun setSELinuxMode(enforcing: Boolean): Boolean {
    val command = "setenforce ${if (enforcing) "1" else "0"}"
    val success = rootShellForResult(command).isSuccess
    Log.i(TAG, "$command succeeded: $success")
    return success
}

/** Whether jailbreak mode is active (the ko has been loaded and a marker written). */
fun isJailbreakMode(): Boolean {
    return runCatching { SuFile(APApplication.JAILBREAK_FILE).exists() }.getOrDefault(false)
}

fun hasMagisk(): Boolean {
    return runCatching {
        val shell = getRootShell()
        val result = shell.newJob().add("nsenter --mount=/proc/1/ns/mnt which magisk").exec()
        Log.i(TAG, "has magisk: ${result.isSuccess}")
        result.isSuccess
    }.onFailure {
        Log.w(TAG, "Failed to probe Magisk", it)
    }.getOrDefault(false)
}

fun isGlobalNamespaceEnabled(): Boolean {
    val enabled = APConfig.isGlobalNamespaceEnabled()
    Log.i(TAG, "is global namespace enabled: $enabled")
    return enabled
}

fun setGlobalNamespaceEnabled(value: String) {
    val enabled = value.trim() == "1" || value.trim().equals("true", ignoreCase = true)
    val success = APConfig.setGlobalNamespaceEnabled(enabled)
    Log.i(TAG, "setGlobalNamespaceEnabled result: $success")
}

fun getFileNameFromUri(context: Context, uri: Uri): String? {
    var fileName: String? = null
    val contentResolver: ContentResolver = context.contentResolver
    val cursor: Cursor? = contentResolver.query(uri, null, null, null, null)
    cursor?.use {
        if (it.moveToFirst()) {
            fileName = it.getString(it.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
        }
    }
    return fileName
}
