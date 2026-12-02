package me.bmax.apatch.util

import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import me.bmax.apatch.APApplication
import me.bmax.apatch.BuildConfig
import me.bmax.apatch.Natives
import me.bmax.apatch.apApp
import me.bmax.apatch.util.shellForResult
import org.ini4j.Ini
import java.io.StringReader
import me.bmax.apatch.ui.viewmodel.KPModel
import com.topjohnwu.superuser.nio.ExtendedFile
import com.topjohnwu.superuser.nio.FileSystemManager
import com.topjohnwu.superuser.Shell
import androidx.compose.runtime.mutableStateOf
import java.io.File
import java.security.MessageDigest
import android.system.Os

internal sealed interface ApdVersionResult {
    data class Available(val version: Int) : ApdVersionResult

    data class Missing(val exitCode: Int) : ApdVersionResult

    data class Error(val exitCode: Int) : ApdVersionResult
}

private val APD_MISSING_PATTERN = Regex(
    pattern = "no such file|not found|does not exist",
    option = RegexOption.IGNORE_CASE,
)

internal fun mapApdVersionResult(
    exitCode: Int,
    out: List<String>,
    err: List<String>,
): ApdVersionResult {
    val output = out.joinToString("\n").trim()
    val error = err.joinToString("\n").trim()
    if (exitCode == 127 || APD_MISSING_PATTERN.containsMatchIn("$output\n$error")) {
        return ApdVersionResult.Missing(exitCode)
    }
    if (exitCode != 0) {
        return ApdVersionResult.Error(exitCode)
    }

    val version = Regex("\\d+").find(output)?.value?.toIntOrNull()
        ?: return ApdVersionResult.Error(exitCode)
    return if (version > 0) {
        ApdVersionResult.Available(version)
    } else {
        ApdVersionResult.Error(exitCode)
    }
}

/** How the system patch on disk compares with the one this manager ships. */
internal enum class InstalledApdState {
    NOT_INSTALLED,
    INSTALLED,
    NEED_UPDATE,
}

/**
 * Decide the system patch state by comparing the two patch binaries instead of version codes.
 *
 * The manager version code moves on every build, but the patch binary only moves when its own
 * sources do, so comparing codes reports a patch update for every new manager build and the home
 * card offers an update that would install a byte-identical binary. Comparing the binaries asks the
 * question that actually matters: is the patch on disk the one this manager ships?
 *
 * [installedVersion] is the version the installed patch answers with. It is only a fallback for the
 * case where the hash cannot be read at all, so that a manager which cannot hash never claims the
 * patch is missing.
 */
internal fun resolveInstalledApdState(
    bundledSha256: String,
    installedSha256: String,
    installedVersion: Int,
): InstalledApdState = when {
    installedSha256.isNotBlank() ->
        if (bundledSha256 == installedSha256) {
            InstalledApdState.INSTALLED
        } else {
            InstalledApdState.NEED_UPDATE
        }

    installedVersion > 0 -> InstalledApdState.INSTALLED
    else -> InstalledApdState.NOT_INSTALLED
}


/**
 * version string is like 0.9.0 or 0.9.0-dev
 * version uint is hex number like: 0x000900
 */
object Version {

    private fun string2UInt(ver: String): UInt {
        val v = ver.trim().split("-")[0]
        val vn = v.split('.')
        val vi = vn[0].toInt().shl(16) + vn[1].toInt().shl(8) + vn[2].toInt()
        return vi.toUInt()
    }

    fun getKpImg(): String {
        val patchDir: ExtendedFile = FileSystemManager.getLocal().getFile(apApp.filesDir.parent, "check")
        if (patchDir.exists() && !patchDir.deleteRecursively()) {
            // An earlier version created check/ as uid 0; clear it on a throwaway root thread.
            runCatching {
                RootIo.withRootBlocking {
                    File(apApp.filesDir.parent, "check").deleteRecursively()
                }
            }
        }
        patchDir.mkdirs()
        val execs = listOf(
            "libkptools.so",  "libbusybox.so"
        )

        val info = apApp.applicationInfo
        val libs = File(info.nativeLibraryDir).listFiles { _, name ->
            execs.contains(name)
        } ?: emptyArray()

        for (lib in libs) {
            val name = lib.name.substring(3, lib.name.length - 3)
            Os.symlink(lib.path, "$patchDir/$name")
        }

        for (script in listOf(
            "boot_patch.sh", "boot_unpatch.sh", "boot_extract.sh", "util_functions.sh", "kpimg"
        )) {
            val dest = File(patchDir, script)
            apApp.assets.open(script).writeTo(dest)
        }

        createRootShell().use { shell ->
            val result = shellForResult(
                shell, "cd $patchDir", "./kptools -l -k kpimg"
            )

            if (result.isSuccess) {
                val ini = Ini(StringReader(result.out.joinToString("\n")))
                val kpimg = ini["kpimg"]
                if (kpimg != null) {
                    return kpimg["compile_time"].toString()
                }
            }
        }

        return "unknown"
    }

    fun uInt2String(ver: UInt): String {
        return "%d.%d.%d".format(
            ver.and(0xff0000u).shr(16).toInt(),
            ver.and(0xff00u).shr(8).toInt(),
            ver.and(0xffu).toInt()
        )
    }
    
    fun installedKPTime(): String {
        val time = Natives.kernelPatchBuildTime()
        return if (time.startsWith("ERROR_")) "读取失败" else time
    }

    fun buildKPVUInt(): UInt {
        val buildVS = BuildConfig.buildKPV
        return string2UInt(buildVS)
    }

    fun buildKPVString(): String {
        return BuildConfig.buildKPV
    }

    /**
     * installed KernelPatch version (installed kpimg)
     */
    fun installedKPVUInt(): UInt {
        return Natives.kernelPatchVersion().toUInt()
    }

    fun installedKPVString(): String {
        return uInt2String(installedKPVUInt())
    }


    private fun installedKPatchVString(): String {
        val resultShell = rootShellForResult("${APApplication.APD_PATH} -V")
        val result = resultShell.out.toString()
        return result.trim().ifEmpty { "0" }
    }

    fun installedKPatchVUInt(): UInt {
        return installedKPatchVString().trim().toUInt(0x10)
    }

    internal fun probeInstalledApdVersion(): ApdVersionResult {
        val resultShell = rootShellForResult("${APApplication.APD_PATH} -V")
        Log.i(
            "APatch",
            "[probeInstalledApdVersion] code=${resultShell.code}, out=${resultShell.out}, err=${resultShell.err}",
        )
        return mapApdVersionResult(
            exitCode = resultShell.code,
            out = resultShell.out,
            err = resultShell.err,
        )
    }

    internal fun updateInstalledApdVersion(result: ApdVersionResult): Int {
        installedApdVInt = when (result) {
            is ApdVersionResult.Available -> result.version
            is ApdVersionResult.Missing,
            is ApdVersionResult.Error,
            -> 0
        }
        installedApdVString = installedApdVInt.toString()
        return installedApdVInt
    }

    fun installedApdVUInt(): Int = updateInstalledApdVersion(probeInstalledApdVersion())

    /**
     * SHA-256 of the system patch binary shipped inside this manager, empty when it cannot be read.
     */
    fun getBundledApdSha256(): String {
        val libapd = File(apApp.applicationInfo.nativeLibraryDir, "libapd.so")
        if (!libapd.isFile) {
            return ""
        }
        return computeSHA256(libapd)
    }

    /**
     * SHA-256 of the system patch binary on disk, empty when it is missing or unreadable.
     */
    fun getInstalledApdSha256(): String {
        val resultShell = rootShellForResult("sha256sum ${APApplication.APD_PATH}")
        if (!resultShell.isSuccess) {
            return ""
        }
        return resultShell.out.firstOrNull()?.split(Regex("\\s+"))?.firstOrNull().orEmpty()
    }

    private fun computeSHA256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) {
                    break
                }
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun getManagerVersion(): Pair<String, Long> {
        val packageInfo = apApp.packageManager.getPackageInfo(apApp.packageName, 0)!!
        val versionCode = PackageInfoCompat.getLongVersionCode(packageInfo)
        return Pair(packageInfo.versionName!!, versionCode)
    }

    var installedApdVInt: Int = 0
    var installedApdVString: String = "0"
}
