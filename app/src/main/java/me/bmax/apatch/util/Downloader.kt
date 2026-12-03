package me.bmax.apatch.util

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Environment
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import me.bmax.apatch.apApp
import org.json.JSONObject

@SuppressLint("Range")
internal suspend fun downloadModule(
    context: Context,
    url: String,
    fileName: String,
    description: String,
    mimeType: String,
    onProgress: (Float?) -> Unit,
): Uri = withContext(Dispatchers.IO) {
    val manager = context.getSystemService(DownloadManager::class.java)
    val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
        .replace(Regex("[\\p{Cntrl}]"), "_").take(180).takeUnless { it.isBlank() || it == "." || it == ".." }
        ?: "module"
    val request = DownloadManager.Request(url.toUri())
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setMimeType(mimeType).setTitle(safeName).setDescription(description)
    try {
        request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
    } catch (_: SecurityException) {
        request.setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, safeName)
    }

    val id = manager.enqueue(request)
    var complete = false
    try {
        while (true) {
            val cursor = manager.query(DownloadManager.Query().setFilterById(id)) ?: error("Download status unavailable")
            val uri = cursor.use {
                check(cursor.moveToFirst()) { "Download no longer exists" }
                when (cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                    DownloadManager.STATUS_FAILED -> error("Download failed: ${cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))}")
                    DownloadManager.STATUS_SUCCESSFUL -> manager.readableUri(cursor, id) ?: error("Downloaded file is unavailable")
                    else -> {
                        val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        val bytes = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        onProgress(if (total > 0) (bytes.toFloat() / total).coerceIn(0f, 1f) else null)
                        null
                    }
                }
            }
            if (uri != null) {
                currentCoroutineContext().ensureActive()
                complete = true
                return@withContext uri
            }
            delay(250)
        }
        error("Unreachable")
    } finally {
        if (!complete) manager.remove(id)
    }
}

/**
 * The version a release announces.
 *
 * The tag is the version: the release workflow tags each build with the number it computed, so the
 * tag is read first and the title only stands in for it. Both are read strictly, a whole number or
 * nothing, and "nothing" comes back as no version at all — which the caller reports as a check that
 * failed, rather than as being up to date.
 *
 * This used to read the title alone. That worked only because the workflow happens to set the title
 * to that same number; a title edited to read "Aster 11408" would have thrown, been swallowed by
 * the caller's runCatching, and left every reader quietly told there was nothing to install.
 */
internal fun releaseVersionCode(json: JSONObject): Int =
    listOf("tag_name", "name")
        .firstNotNullOfOrNull { parseVersionNumber(json.optString(it)) }
        ?: -1

/** The number a release tag carries: "11408" and "v11408" mean 11408, "kp0.13.8" means nothing. */
internal fun parseVersionNumber(text: String?): Int? =
    text?.trim()
        ?.removePrefix("v")
        ?.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
        ?.toIntOrNull()

fun checkNewVersion(): LatestVersionInfo {
    val url = "https://api.github.com/repos/lyravoid/Aster/releases/latest"
    val defaultValue = LatestVersionInfo()
    runCatching {
        apApp.okhttpClient.newCall(okhttp3.Request.Builder().url(url).build()).execute()
            .use { response ->
                if (!response.isSuccessful) {
                    return defaultValue
                }
                val body = response.body.string()

                val json = org.json.JSONObject(body)
                val changelog = json.optString("body")
                val versionCode = releaseVersionCode(json)

                val assets = json.getJSONArray("assets")
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.getString("name")
                    if (!name.endsWith(".apk")) {
                        continue
                    }
                    val downloadUrl = asset.getString("browser_download_url")

                    return LatestVersionInfo(
                        versionCode, downloadUrl, changelog
                    )
                }
            }
    }
    return defaultValue
}

/**
 * A finished download belongs in the public Download folder, where the reader can find it too, and
 * on a current Android nothing but the download manager itself may read from there. The uri it
 * hands out for a download it made on our behalf is the readable one; the plain file path is what
 * older releases returned, and is kept as the fallback.
 */
@SuppressLint("Range")
private fun DownloadManager.readableUri(cursor: Cursor, id: Long): Uri? =
    getUriForDownloadedFile(id)
        ?: cursor.getString(cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI))?.toUri()
