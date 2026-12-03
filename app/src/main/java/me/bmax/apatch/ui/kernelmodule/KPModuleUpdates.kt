package me.bmax.apatch.ui.kernelmodule

import me.bmax.apatch.ui.repo.OnlineModule
import me.bmax.apatch.ui.viewmodel.safeKpmModuleId

internal fun findKpmUpdate(id: String, installedVersion: String, index: List<OnlineModule>): OnlineModule? {
    val candidate = index.singleOrNull { it.name.isNotBlank() && safeKpmModuleId(it.name) == id }
        ?: return null
    val installed = numericVersion(installedVersion) ?: return null
    val offered = numericVersion(candidate.version) ?: return null
    for (i in 0 until maxOf(installed.size, offered.size)) {
        val comparison = offered.getOrElse(i) { 0L }.compareTo(installed.getOrElse(i) { 0L })
        if (comparison != 0) return candidate.takeIf { comparison > 0 }
    }
    return null
}

private fun numericVersion(version: String): List<Long>? {
    val match = Regex("[vV]?([0-9]+(?:\\.[0-9]+)*)(?:-([0-9]+))?(?:\\+[A-Za-z0-9.-]+)?")
        .matchEntire(version.trim()) ?: return null
    val parts = match.groupValues[1].split('.') + listOfNotNull(match.groups[2]?.value)
    return parts.map { it.toLongOrNull() ?: return null }
}
