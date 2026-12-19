package me.bmax.apatch.ui.webui.pm

import android.webkit.JavascriptInterface
import me.bmax.apatch.ui.webui.WebUiPackageSnapshot
import me.bmax.apatch.ui.webui.webUiPackageSnapshots
import org.json.JSONArray
import org.json.JSONObject

object KsuPm {
    private const val KSU_PM_VERSION = 1

    @JavascriptInterface
    fun version(): Int = KSU_PM_VERSION

    @JavascriptInterface
    fun listPackages(type: String): String {
        val packageNames = webUiPackageSnapshots()
            .filter { appInfo ->
                when (type.lowercase()) {
                    "system" -> appInfo.isSystem == true
                    "user" -> appInfo.isSystem != true
                    else -> true
                }
            }
            .map { it.packageName }
            .distinct()
            .sorted()

        val jsonArray = JSONArray()
        for (pkgName in packageNames) {
            jsonArray.put(pkgName)
        }
        return jsonArray.toString()
    }

    @JavascriptInterface
    fun getPackagesInfo(packageNamesJson: String): String {
        val packageNames = JSONArray(packageNamesJson)
        val appsByPackage = webUiPackageSnapshots().groupBy { it.packageName }
        val jsonArray = JSONArray()
        for (i in 0 until packageNames.length()) {
            val pkgName = packageNames.getString(i)
            val matches = appsByPackage[pkgName]
            if (matches.isNullOrEmpty()) {
                val error = JSONObject()
                error.put("packageName", pkgName)
                error.put("error", "Package not found or inaccessible")
                jsonArray.put(error)
                continue
            }
            for (appInfo in matches.sortedBy { it.uid ?: Int.MAX_VALUE }) {
                jsonArray.put(appInfo.toKsuPmJson())
            }
        }
        return jsonArray.toString()
    }

    private fun WebUiPackageSnapshot.toKsuPmJson(): JSONObject = JSONObject().apply {
        put("packageName", packageName)
        put("versionName", versionName ?: "")
        put("versionCode", versionCode)
        put("appLabel", appLabel)
        put("isSystem", isSystem ?: JSONObject.NULL)
        put("uid", uid ?: JSONObject.NULL)
        put("userId", uid?.let { it / 100000 } ?: JSONObject.NULL)
    }
}
