package me.bmax.apatch.util

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

object OtaDump {
    private val percentRegex = Regex("""\((\d+(?:\.\d+)?)%\)""")

    fun extract(
        kptoolsPath: String,
        workDir: File,
        url: String,
        onLog: (String) -> Unit,
        onProgress: (Float?, String) -> Unit,
        onProcess: (Process) -> Unit,
        isCancelled: () -> Boolean,
    ): String? {
        val boot = File(workDir, "boot.img")
        if (boot.exists()) boot.delete()

        val process = ProcessBuilder(
            kptoolsPath,
            "dump-ota",
            "-p",
            "boot",
            "-o",
            boot.absolutePath,
            "-t",
            "15",
            "--",
            url.trim(),
        ).directory(workDir).redirectErrorStream(true).start()
        onProcess(process)

        val failure = try {
            process.inputStream.use { drain(it, onLog, onProgress) }
        } finally {
            if (process.isAlive) process.destroy()
        }

        val exitCode = process.waitFor()
        if (isCancelled()) return "cancelled"
        if (exitCode == 0 && boot.isFile && boot.length() > 0L) return null
        return failure ?: "kptools dump-ota failed (exit code $exitCode)"
    }

    internal fun drain(
        input: InputStream,
        onLog: (String) -> Unit,
        onProgress: (Float?, String) -> Unit,
    ): String? {
        var lastError: String? = null
        var reportedDone = false

        val segment = ByteArrayOutputStream()
        val buffer = ByteArray(1024)
        var sawCr = false

        fun flush(fromCr: Boolean) {
            if (segment.size() == 0) return
            val line = segment.toString(Charsets.UTF_8.name()).trimEnd()
            segment.reset()
            if (line.isBlank()) return
            if (line.startsWith("[+] ")) {
                val text = line.removePrefix("[+] ").trim()
                val progress = percentRegex.find(text)?.groupValues?.get(1)
                    ?.toFloatOrNull()?.div(100f)
                onProgress(progress?.coerceIn(0f, 1f), text)
                if (!fromCr || (progress != null && progress >= 0.999f && !reportedDone)) {
                    onLog(line)
                    if (progress != null && progress >= 0.999f) reportedDone = true
                }
            } else {
                onLog(line)
                onProgress(null, line)
                if (line.startsWith("[E]") ||
                    line.contains("error", ignoreCase = true) ||
                    line.contains("invalid", ignoreCase = true) ||
                    line.contains("failed", ignoreCase = true)
                ) {
                    lastError = line
                }
            }
        }

        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            for (i in 0 until read) {
                when (buffer[i].toInt() and 0xFF) {
                    '\r'.code -> {
                        flush(true)
                        sawCr = true
                    }
                    '\n'.code -> {
                        flush(sawCr)
                        sawCr = false
                    }
                    else -> {
                        sawCr = false
                        segment.write(buffer[i].toInt())
                    }
                }
            }
        }
        flush(sawCr)

        return lastError
    }
}
