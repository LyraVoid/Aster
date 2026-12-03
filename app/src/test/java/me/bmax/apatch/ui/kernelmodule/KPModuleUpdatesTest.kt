package me.bmax.apatch.ui.kernelmodule

import me.bmax.apatch.ui.repo.OnlineModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KPModuleUpdatesTest {
    @Test fun onlyOffersUnambiguousNewerVersionsOfTheInstalledModule() {
        val release = OnlineModule("example", "v1.10.0", "https://example.org/module.kpm", "")
        assertEquals(release, findKpmUpdate("example", "1.9", listOf(release)))
        assertNull(findKpmUpdate("example", "1.10", listOf(release)))
        assertNull(findKpmUpdate("example", "2.0", listOf(release)))
        assertNull(findKpmUpdate("example", "snapshot", listOf(release)))
        assertNull(findKpmUpdate("example", "1.9", listOf(release, release)))
        assertNull(findKpmUpdate("different", "1.9", listOf(release)))
    }
}
